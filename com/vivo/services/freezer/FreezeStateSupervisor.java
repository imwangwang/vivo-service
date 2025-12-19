package com.vivo.services.freezer;

import android.app.IApplicationThread;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.util.ArrayMap;
import com.android.server.am.FreezeStateHelperImpl;
import com.android.server.am.ProcessRecord;
import com.android.server.am.frozen.policy.FrozenQuicker;
import com.android.server.am.frozen.state.SystemState;
import com.vivo.services.freezer.EventPoller;
import com.vivo.services.freezer.FreezerHandle;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.rms.PackageInfo;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.cgrp.CgrpUtils;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FreezeStateSupervisor implements FreezeStateListener, EventPoller.EventListener {
    private static FreezerHandle.Params BASE_PARAMS = new FreezerHandle.Params();
    private static final String BINDER_BLOCKED_CMD = "BBL";
    private static final String BINDER_FULL_CMD = "BFL";
    private static final String CMD_BBL_START = "BBL#START";
    private static final String CMD_BFL_SET_ASYNC_BINDER_FREE_BUF_THRESHOLD = "BFL#SET_ASYNC_BINDER_FREE_BUF_THRESHOLD";
    private static final String CMD_BFL_SET_ENABLE_LARGE_ASYNC_BINDER_CHECK = "BFL#SET_ENABLE_LARGE_ASYNC_BINDER_CHECK";
    private static final String CMD_BFL_SET_LARGE_ASYNC_BINDER_CHECK_MULTIPLE = "BFL#SET_LARGE_ASYNC_BINDER_CHECK_MULTIPLE";
    private static final String CMD_BF_START = "BFL#START";
    private static final String CMD_PATH = "/sys/rsc//binder_cmd";
    private static final int IMPORTANT_BINDER_BLOCKED = 26;
    private static final int IMPORTANT_BINDER_FULL = 16;
    private static final int IMPORTANT_CODE_ACTIVITY_STARTED = 23;
    private static final int IMPORTANT_CODE_BROADCAST_DELIVER = 28;
    private static final int IMPORTANT_CODE_EXECUTING_SYNC_BINDER = 30;
    private static final int IMPORTANT_CODE_PACKAGED_DIED = 4;
    private static final int IMPORTANT_CODE_STATE_CHANGED = 24;
    private static final int IMPORTANT_CODE_UNFREEZE_ALL = 29;
    private static final String PATH = "/sys/rsc/binder_event";
    private static final long TWO_MINS = 120000;
    private static final int UID_MEDIA_CODEC = 1046;
    private Function<Integer, Boolean> mBinderBlockedChecker;
    private final EventPoller mBinderEventPoller;
    private final H mH;
    private final FreezerHandle mHandle;
    private final FreezerManager mMgr;
    private final ArrayMap<String, SyncBinderChecker> mSyncBinderCheckers;

    private FreezeStateSupervisor() {
        this.mBinderBlockedChecker = null;
        this.mSyncBinderCheckers = new ArrayMap<>();
        this.mMgr = FreezerManager.getInstance();
        this.mHandle = new FreezerHandle.Builder(FreezerHandle.Owner.SUPERVISOR).setListener(this).build();
        HandlerThread ht = new HandlerThread("FreezerManager_supervisor");
        ht.start();
        this.mH = new H(ht.getLooper());
        this.mBinderEventPoller = new EventPoller(PATH);
        startEventPolling();
        QoSInjectorImpl.getInstance().setQoS(String.format(Locale.US, "%d %d %d %d", Integer.valueOf(ht.getThreadId()), 32, 1, 0));
    }

    public void registerBinderStateFunction(Function<Integer, Boolean> function) {
        this.mBinderBlockedChecker = function;
    }

    private static final class Instance {
        private static final FreezeStateSupervisor INSTANCE = new FreezeStateSupervisor();

        private Instance() {
        }
    }

    public static FreezeStateSupervisor getInstance() {
        return Instance.INSTANCE;
    }

    private class H extends Handler {
        private static final int WHAT_BECOME_IMPORTANT = 1;
        private static final int WHAT_BINDER_FULL = 3;
        private static final int WHAT_NEED_DOUBLE_CHECK = 2;
        private static final int WHAT_THAW_ALL_PACKAGES = 4;

        public H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    FreezeStateSupervisor.this.handleBecomeImportant(msg.arg1, (String) msg.obj, msg.arg2);
                    break;
                case 2:
                    FreezeStateSupervisor.this.handleDoubleCheck((ProcessInfo) msg.obj, msg.arg1);
                    break;
                case 3:
                    FreezeStateSupervisor.this.handleBinderFull(msg.arg1, (String) msg.obj, msg.arg2);
                    break;
                case 4:
                    FreezeStateSupervisor.this.handleThawAllPackages();
                    break;
            }
        }
    }

    @Override // com.vivo.services.freezer.FreezeStateListener
    public void onFreezeStateChanged(FreezeRecord record) {
        if ((record.isSystemApp || hasVirtualDisplay(record)) && record.isFrozen) {
            new SyncBinderChecker(record.pkgName, record.uid, record.getFrozenPids()).run();
        }
    }

    private boolean hasVirtualDisplay(FreezeRecord record) {
        int[] frozenPids = record.getFrozenPids();
        if (frozenPids != null) {
            for (int pid : frozenPids) {
                ProcessInfo proc = AppManager.getInstance().getProcessInfo(pid);
                if (proc != null && proc.mUid == record.uid && proc.mRecord != null && proc.mRecord.hasVirtualDisplay()) {
                    if (SystemState.DEBUG) {
                        VSlog.d(FreezerManager.TAG, "check binder for vd, pkg: " + record.pkgName + " uid: " + record.uid);
                        return true;
                    }
                    return true;
                }
            }
        }
        return false;
    }

    private final class SyncBinderChecker implements Runnable {
        private final int[] mFrozenPids;
        private final String mPkgName;
        private final int mUid;

        private SyncBinderChecker(String pkgName, int uid, int[] frozenPids) {
            this.mPkgName = pkgName;
            this.mUid = uid;
            this.mFrozenPids = frozenPids;
        }

        @Override // java.lang.Runnable
        public void run() {
            executingSyncBinder();
        }

        private void executingSyncBinder() {
            if (this.mFrozenPids != null && this.mFrozenPids.length > 0) {
                for (int pid : this.mFrozenPids) {
                    ProcessInfo proc = AppManager.getInstance().getProcessInfo(pid);
                    if (proc != null && proc.mUid == this.mUid && FreezeStateSupervisor.this.mBinderBlockedChecker != null && ((Boolean) FreezeStateSupervisor.this.mBinderBlockedChecker.apply(Integer.valueOf(pid))).booleanValue() && FreezeStateSupervisor.this.mMgr.isPackageFrozen(this.mUid, this.mPkgName)) {
                        FreezeStateSupervisor.this.mMgr.forceThaw(FreezeStateSupervisor.this.mHandle.mOwner, this.mUid, this.mPkgName, 30, FreezeStateSupervisor.importantCodeToString(30));
                    }
                }
            }
        }
    }

    private void startEventPolling() {
        this.mH.post(new Runnable() { // from class: com.vivo.services.freezer.FreezeStateSupervisor.1
            @Override // java.lang.Runnable
            public void run() throws Exception {
                FreezeStateSupervisor.this.mBinderEventPoller.setEventListener(FreezeStateSupervisor.this);
                FreezeStateSupervisor.this.mBinderEventPoller.start();
                Utils.writePath(FreezeStateSupervisor.CMD_PATH, FreezeStateSupervisor.CMD_BBL_START);
            }
        });
    }

    private void setBinderEventDriverParam(final String cmd) {
        this.mH.post(new Runnable() { // from class: com.vivo.services.freezer.FreezeStateSupervisor.2
            @Override // java.lang.Runnable
            public void run() throws Exception {
                VSlog.i(FreezerManager.TAG, cmd);
                Utils.writePath(FreezeStateSupervisor.CMD_PATH, cmd);
            }
        });
    }

    public void setAsyncBinderFreeBufThreshold(String value) {
        setBinderEventDriverParam("BFL#SET_ASYNC_BINDER_FREE_BUF_THRESHOLD " + value);
    }

    public void setEnableLargeAsyncBinderCheck(String value) {
        setBinderEventDriverParam("BFL#SET_ENABLE_LARGE_ASYNC_BINDER_CHECK " + value);
    }

    public void setLargeAsyncBinderCheckMultiple(String value) {
        setBinderEventDriverParam("BFL#SET_LARGE_ASYNC_BINDER_CHECK_MULTIPLE " + value);
    }

    @Override // com.vivo.services.freezer.EventPoller.EventListener
    public void onEvent(String cmd, int version, int seq, String[] args) throws NumberFormatException {
        VSlog.e(FreezerManager.TAG, "Binder event received, cmd=" + cmd + ", version=" + version + ", seq=" + seq + " args=" + Arrays.toString(args));
        if (BINDER_BLOCKED_CMD.equals(cmd)) {
            if (args == null || args.length < 4) {
                VSlog.e(FreezerManager.TAG, "error event for cmd=[" + cmd + "], version=[" + version + "], seq=[" + seq + "], args=" + Arrays.toString(args));
                return;
            }
            try {
                int srcUid = Integer.parseInt(args[0]);
                int srcPid = Integer.parseInt(args[1]);
                int targetUid = Integer.parseInt(args[2]);
                int targetPid = Integer.parseInt(args[3]);
                if (skipBinderBlockedIfNeeded(srcUid, srcPid)) {
                    return;
                }
                notifyBinderBlocked(srcUid, srcPid, targetUid, targetPid);
                return;
            } catch (Exception e) {
                VSlog.e(FreezerManager.TAG, "error event for cmd=[" + cmd + "], version=[" + version + "], seq=[" + seq + "], args=" + Arrays.toString(args));
                return;
            }
        }
        if (BINDER_FULL_CMD.equals(cmd)) {
            if (args == null || args.length < 4) {
                VSlog.e(FreezerManager.TAG, "error event for cmd=[" + cmd + "], version=[" + version + "], seq=[" + seq + "], args=" + Arrays.toString(args));
                return;
            }
            try {
                int srcUid2 = Integer.parseInt(args[0]);
                int srcPid2 = Integer.parseInt(args[1]);
                int targetUid2 = Integer.parseInt(args[2]);
                int targetPid2 = Integer.parseInt(args[3]);
                notifyBinderFull(srcUid2, srcPid2, targetUid2, targetPid2);
            } catch (Exception e2) {
                VSlog.e(FreezerManager.TAG, "error event for cmd=[" + cmd + "], version=[" + version + "], seq=[" + seq + "], args=" + Arrays.toString(args));
            }
        }
    }

    private void scheduleBecomeImportant(int uid, String pkgName, int reasonCode) {
        this.mH.obtainMessage(1, uid, reasonCode, pkgName).sendToTarget();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleBecomeImportant(int uid, String pkgName, int reasonCode) {
        if (this.mMgr.isPackageFrozen(uid, pkgName)) {
            if (SystemState.DEBUG) {
                VSlog.d(FreezerManager.TAG, "force thaw " + pkgName + "(" + uid + ") for " + importantCodeToString(reasonCode));
            }
            this.mMgr.forceThaw(this.mHandle.mOwner, uid, pkgName, reasonCode, importantCodeToString(reasonCode));
        }
    }

    private void scheduleDoubleCheck(ProcessInfo proc, int reasonCode) {
        if (proc == null) {
            return;
        }
        this.mH.obtainMessage(2, reasonCode, 0, proc).sendToTarget();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleDoubleCheck(ProcessInfo proc, int reasonCode) {
        if (this.mMgr.isPackageFrozenByFlag(68, proc.mUid, proc.mPkgName)) {
            boolean ret = this.mMgr.finalCheckForThaw(BASE_PARAMS, proc);
            if (SystemState.DEBUG) {
                VSlog.d(FreezerManager.TAG, "double check, is still perceptible:" + ret + " proc:" + proc);
            }
            if (ret) {
                if (SystemState.DEBUG) {
                    VSlog.d(FreezerManager.TAG, "force thaw " + proc.mPkgName + "(" + proc.mUid + ") for " + importantCodeToString(reasonCode));
                }
                this.mMgr.forceThaw(this.mHandle.mOwner, proc.mUid, proc.mPkgName, reasonCode, importantCodeToString(reasonCode));
            }
        }
    }

    private void scheduleBinderFull(int uid, String pkgName, int reasonCode) {
        this.mH.obtainMessage(3, uid, reasonCode, pkgName).sendToTarget();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleBinderFull(int uid, String pkgName, int reasonCode) {
        VSlog.d(FreezerManager.TAG, "handleBinderFull " + pkgName + "(" + uid + ") for " + importantCodeToString(reasonCode));
        if (this.mMgr.isPackageFrozen(uid, pkgName)) {
            FrozenQuicker.getInstance().handleBinderFull(uid, pkgName, importantCodeToString(reasonCode));
        }
    }

    public void onProcessAdjChanged(ProcessInfo proc, int newAdj) {
    }

    public void onProcessStateChanged(ProcessInfo proc, int newState) {
        if (this.mMgr.isCareUid(proc.mUid) && this.mMgr.isPerceptible(BASE_PARAMS, proc)) {
            scheduleDoubleCheck(proc, 24);
        }
    }

    public void onProcessAdd(ProcessInfo proc) {
        if (this.mMgr.isCareUid(proc.mUid) && this.mMgr.isPerceptible(BASE_PARAMS, proc)) {
            scheduleDoubleCheck(proc, 24);
        }
    }

    public void onProcessDied(ProcessInfo proc) {
    }

    public void onPackageDied(PackageInfo pkg) {
        scheduleBecomeImportant(pkg.mUid, pkg.mPkgName, 4);
        FreezeResourceManager.getInstance().reportPackageDiedAsync(pkg.mPkgName, pkg.mUid);
    }

    public void thawFromVFPS(String pkgName, int uid, int reasonCode, String reason) {
        if (this.mMgr.isPackageFrozen(uid, pkgName)) {
            if (SystemState.DEBUG) {
                VSlog.d(FreezerManager.TAG, "force thaw " + pkgName + "(" + uid + ") for " + reason);
            }
            this.mMgr.forceThaw(this.mHandle.mOwner, uid, pkgName, reasonCode, reason);
        }
    }

    public void thawAllPackages() {
        this.mH.sendEmptyMessage(4);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleThawAllPackages() {
        List<FreezeRecord> records = this.mMgr.getAllFrozenPackages();
        if (records != null) {
            for (FreezeRecord record : records) {
                if (record != null) {
                    this.mMgr.forceThaw(this.mHandle.mOwner, record.uid, record.pkgName, 29, importantCodeToString(29));
                }
            }
        }
    }

    public boolean isFrozenPackage(String pkgName, int uid) {
        return this.mMgr.isPackageFrozen(uid, pkgName);
    }

    public boolean isFrozenProcess(int pid) {
        ProcessInfo proc = AppManager.getInstance().getProcessInfo(pid);
        if (proc == null) {
            return false;
        }
        return this.mMgr.isPackageFrozen(proc.mUid, proc.mPkgName);
    }

    public void onActivityStart(int displayId, int callingUid, int callingPid, int requestUid, int requestPid, String requestPkgName, String requestProcName, boolean finished) {
        if (!this.mMgr.isCareUid(requestUid) || displayId != 0) {
            return;
        }
        scheduleBecomeImportant(requestUid, requestPkgName, 23);
    }

    public void notifyBinderBlocked(int srcUid, int srcPid, int targetUid, int targetPid) {
        ProcessInfo proc = AppManager.getInstance().getProcessInfo(targetPid);
        if (proc != null && proc.mUid == targetUid) {
            this.mH.post(new NonOnewayBinderCallRunnable(proc.mPkgName, targetUid, getCallerInfo(srcUid, srcPid)));
            ProcessRecord app = proc.mParent;
            if (app != null) {
                FreezeStateHelperImpl.getInstance().unfreezeBinder(app, 18);
            }
        }
    }

    public void notifyBinderFull(int srcUid, int srcPid, int targetUid, int targetPid) {
        ProcessInfo proc = AppManager.getInstance().getProcessInfo(targetPid);
        if (proc != null && proc.mUid == targetUid) {
            scheduleBinderFull(targetUid, proc.mPkgName, 16);
            ProcessRecord app = proc.mParent;
            if (app != null) {
                FreezeStateHelperImpl.getInstance().unfreezeBinder(app, 18);
            }
        }
    }

    private boolean skipBinderBlockedIfNeeded(int srcUid, int srcPid) {
        if (srcUid == UID_MEDIA_CODEC) {
            return true;
        }
        return false;
    }

    private String getCallerInfo(int srcUid, int srcPid) throws IOException {
        BufferedReader bufferedReader = null;
        try {
            try {
                bufferedReader = new BufferedReader(new FileReader("proc/" + srcPid + "/comm"));
                String str = "(" + bufferedReader.readLine() + ", " + srcPid + ", " + srcUid + ")";
                try {
                    bufferedReader.close();
                } catch (Exception e) {
                    e.printStackTrace();
                }
                return str;
            } catch (Exception e2) {
                e2.printStackTrace();
                if (bufferedReader == null) {
                    return null;
                }
                try {
                    bufferedReader.close();
                    return null;
                } catch (Exception e3) {
                    e3.printStackTrace();
                    return null;
                }
            }
        } catch (Throwable th) {
            if (bufferedReader != null) {
                try {
                    bufferedReader.close();
                } catch (Exception e4) {
                    e4.printStackTrace();
                }
            }
            throw th;
        }
    }

    private final class NonOnewayBinderCallRunnable implements Runnable {
        private final String mCallerInfo;
        private final String mPkgName;
        private final int mUid;

        private NonOnewayBinderCallRunnable(String pkgName, int uid, String callerInfo) {
            this.mPkgName = pkgName;
            this.mUid = uid;
            this.mCallerInfo = callerInfo;
        }

        @Override // java.lang.Runnable
        public void run() {
            if (FreezeStateSupervisor.this.mMgr.isPackageFrozen(this.mUid, this.mPkgName)) {
                String reason = FreezeStateSupervisor.importantCodeToString(26) + (this.mCallerInfo != null ? " from " + this.mCallerInfo : "");
                FreezeStateSupervisor.this.mMgr.forceThaw(FreezeStateSupervisor.this.mHandle.mOwner, this.mUid, this.mPkgName, 26, reason);
            }
        }
    }

    private final class AppExitInfoRunnable implements Runnable {
        private final boolean mCanRetry;
        private final int mPid;
        private final String mTag;
        private final int mUid;

        private AppExitInfoRunnable(String tag, int pid, int uid, boolean canRetry) {
            this.mTag = tag;
            this.mPid = pid;
            this.mUid = uid;
            this.mCanRetry = canRetry;
        }

        @Override // java.lang.Runnable
        public void run() {
            FreezeStateSupervisor.this.handleAppExitInfo(this.mTag, this.mPid, this.mUid, this.mCanRetry);
        }
    }

    public void reportAppExitInfo(String tag, int pid, int uid, Integer status) {
        if (pid == Process.myPid() || !this.mMgr.isCareUid(uid) || !"lmkd".equals(tag)) {
            return;
        }
        scheduleAppExitInfo(tag, pid, uid, 1000L, true);
    }

    private void scheduleAppExitInfo(String tag, int pid, int uid, long delayMillis, boolean canRetry) {
        this.mH.postDelayed(new AppExitInfoRunnable(tag, pid, uid, canRetry), delayMillis);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleAppExitInfo(String tag, int pid, int uid, boolean canRetry) {
        int[] cgroupPids;
        VSlog.i(FreezerManager.TAG, "handleAppExitInfo: tag = " + tag + ", pid = " + pid + ", uid = " + uid);
        ProcessInfo info = AppManager.getInstance().getProcessInfo(pid);
        ProcessRecord app = info != null ? info.mParent : null;
        if (app != null && app.getPid() == pid && app.uid == uid && app.isFrozen() && (cgroupPids = Utils.readPids(CgrpUtils.getCgroupProcsPath(uid, pid))) != null && cgroupPids.length > 0) {
            boolean realDied = true;
            int i = 0;
            while (true) {
                if (i >= cgroupPids.length) {
                    break;
                }
                if (pid == cgroupPids[i]) {
                    VSlog.e(FreezerManager.TAG, "handleAppExitInfo: [" + app.processName + ", " + pid + ", " + uid + "] exist!");
                    if (canRetry) {
                        scheduleAppExitInfo(tag, pid, uid, 3000L, false);
                    }
                    realDied = false;
                } else {
                    i++;
                }
            }
            if (realDied) {
                VSlog.i(FreezerManager.TAG, "handleAppExitInfo: killProcessGroup for [" + app.processName + ", " + pid + ", " + uid + "]");
                Process.killProcessGroup(uid, pid);
            }
        }
    }

    public void dumpMsg(int pid) {
        dumpBinderMsg(pid);
        dumpHandleMsg(pid);
    }

    private void dumpBinderMsg(int pid) throws IOException {
        boolean dumpBinderMsg = false;
        boolean canAppend = false;
        String path = "dev/binderfs/binder_logs/proc/" + pid;
        BufferedReader reader = null;
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("\n").append("proc: ").append(pid);
        try {
            try {
                try {
                    reader = new BufferedReader(new FileReader(path));
                    while (true) {
                        String line = reader.readLine();
                        if (line == null) {
                            break;
                        }
                        String line2 = line.trim();
                        if (line2.startsWith("context binder")) {
                            canAppend = true;
                        }
                        if (!line2.startsWith("node") && !line2.startsWith("ref") && !line2.startsWith("thread") && !line2.startsWith("buffer") && canAppend) {
                            stringBuilder.append("\n").append(line2);
                            dumpBinderMsg = true;
                        }
                    }
                    reader.close();
                } catch (Throwable th) {
                    if (reader != null) {
                        try {
                            reader.close();
                        } catch (Exception e) {
                            VSlog.e(FreezerManager.TAG, e.getMessage());
                        }
                    }
                    throw th;
                }
            } catch (Exception e2) {
                VSlog.e(FreezerManager.TAG, e2.getMessage());
                if (reader != null) {
                    reader.close();
                }
            }
        } catch (Exception e3) {
            VSlog.e(FreezerManager.TAG, e3.getMessage());
        }
        if (dumpBinderMsg) {
            VSlog.i(FreezerManager.TAG, "executingBinder: " + stringBuilder.toString());
        }
    }

    private void dumpHandleMsg(int pid) {
        IApplicationThread thread;
        ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(pid);
        VSlog.d(FreezerManager.TAG, "dumpHandleMsg pid = " + pid + " processInfo = " + processInfo);
        if (processInfo != null && processInfo.mParent != null && (thread = processInfo.mParent.getThread()) != null) {
            try {
                thread.dumpHandlerMsg("MainThreadHungCheck");
            } catch (Exception e) {
                VSlog.d(FreezerManager.TAG, "dumpHandleMsg e = " + e.toString());
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String importantCodeToString(int code) {
        switch (code) {
            case 4:
                return "package died";
            case 16:
                return "binder full";
            case 23:
                return "activity started";
            case 24:
                return "state changed";
            case 26:
                return "sync-binder call";
            case 28:
                return "broadcast deliver";
            case 29:
                return "unfreeze all";
            case 30:
                return "executing sync-binder";
            default:
                return "unknown";
        }
    }
}
