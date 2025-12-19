package com.vivo.services.freezer;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.util.ArraySet;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.services.freezer.FreezerHandle;
import com.vivo.services.rms.ProcessInfo;
import java.io.PrintWriter;
import java.util.Iterator;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FreezerManager {
    public static final boolean CHECK_SERVICE_EXECUTING = false;
    public static final boolean DEBUG = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    public static final boolean DEBUG_PERF = DEBUG;
    public static final String KEY_FROZEN_UIDS = "sys.vivo.frozen.uids";
    public static final String TAG = "FreezerManager";
    private volatile FreezeRecord mFreezingOrThawingRecord;
    private final FreezeRecordList mFrozenList;
    private final H mHandler;
    private final ArraySet<FreezeStateListener> mListeners;
    private final Object mLock;
    private final FreezerHandle.Params mTmpParams;

    private FreezerManager() {
        this.mListeners = new ArraySet<>();
        this.mLock = new Object();
        this.mTmpParams = new FreezerHandle.Params();
        this.mFrozenList = new FreezeRecordList();
        this.mFreezingOrThawingRecord = null;
        HandlerThread ht = new HandlerThread(TAG);
        ht.start();
        this.mHandler = new H(ht.getLooper());
        SystemProperties.set(KEY_FROZEN_UIDS, "");
    }

    private static final class Instance {
        private static final FreezerManager INSTANCE = new FreezerManager();

        private Instance() {
        }
    }

    public static FreezerManager getInstance() {
        return Instance.INSTANCE;
    }

    protected boolean freeze(FreezerHandle.Owner owner, FreezerHandle.Params params, int uid, String pkgName, long duration, int resFlags) {
        boolean ret;
        synchronized (this.mLock) {
            FreezeRecord record = this.mFrozenList.get(uid, pkgName);
            if (record == null) {
                record = new FreezeRecord(uid, pkgName);
                this.mFrozenList.put(uid, record);
            }
            this.mFreezingOrThawingRecord = record;
            ret = record.doFreezeIfNeeded(owner, params, duration, resFlags);
            this.mFreezingOrThawingRecord = null;
        }
        if (duration > 0) {
            scheduleTimeout(uid, pkgName, duration);
        }
        return ret;
    }

    protected boolean forceFreeze(FreezerHandle.Owner owner, FreezerHandle.Params params, int uid, String pkgName, long duration) {
        boolean ret;
        synchronized (this.mLock) {
            FreezeRecord record = this.mFrozenList.get(uid, pkgName);
            if (record == null) {
                record = new FreezeRecord(uid, pkgName);
                this.mFrozenList.put(uid, record);
            }
            this.mFreezingOrThawingRecord = record;
            ret = record.forceFreeze(owner, params, duration);
            this.mFreezingOrThawingRecord = null;
        }
        if (duration > 0) {
            scheduleTimeout(uid, pkgName, duration);
        }
        return ret;
    }

    protected boolean thaw(FreezerHandle.Owner owner, int uid, String pkgName) {
        synchronized (this.mLock) {
            FreezeRecord record = this.mFrozenList.get(uid, pkgName);
            if (record == null) {
                if (DEBUG) {
                    VSlog.d(TAG, "thaw check for " + pkgName + " return null");
                }
                return true;
            }
            this.mFreezingOrThawingRecord = record;
            boolean ret = record.doThawIfNeeded(owner);
            this.mFreezingOrThawingRecord = null;
            return ret;
        }
    }

    protected boolean thaw(FreezerHandle.Owner owner, int uid, String pkgName, String thawReason) {
        synchronized (this.mLock) {
            FreezeRecord record = this.mFrozenList.get(uid, pkgName);
            if (record == null) {
                if (DEBUG) {
                    VSlog.d(TAG, "thaw check for " + pkgName + " return null");
                }
                return true;
            }
            this.mFreezingOrThawingRecord = record;
            record.thawReason = thawReason;
            boolean ret = record.doThawIfNeeded(owner);
            this.mFreezingOrThawingRecord = null;
            return ret;
        }
    }

    protected boolean forceThaw(FreezerHandle.Owner owner, int uid, String pkgName, int reasonCode, String thawReason) {
        synchronized (this.mLock) {
            FreezeRecord record = this.mFrozenList.get(uid, pkgName);
            if (record == null) {
                if (DEBUG) {
                    VSlog.d(TAG, "force thaw check for " + pkgName + " return null");
                }
                return true;
            }
            this.mFreezingOrThawingRecord = record;
            record.thawReason = thawReason;
            record.reasonCode = reasonCode;
            boolean ret = record.forceThaw(owner);
            this.mFreezingOrThawingRecord = null;
            return ret;
        }
    }

    protected boolean isPackageFrozen(int uid, String pkgName) {
        if (this.mFreezingOrThawingRecord == null || (this.mFreezingOrThawingRecord != null && isTheSameFreezingorThawingRecord(uid, pkgName))) {
            synchronized (this.mLock) {
                FreezeRecord record = this.mFrozenList.get(uid, pkgName);
                if (record == null) {
                    return false;
                }
                return record.isFrozen;
            }
        }
        FreezeRecord record2 = this.mFrozenList.get(uid, pkgName);
        if (record2 == null) {
            return false;
        }
        return record2.isFrozen;
    }

    public boolean isPackageFrozenByFlag(int flag, int uid, String pkgName) {
        boolean z = true;
        if (this.mFreezingOrThawingRecord == null || (this.mFreezingOrThawingRecord != null && isTheSameFreezingorThawingRecord(uid, pkgName))) {
            synchronized (this.mLock) {
                FreezeRecord record = this.mFrozenList.get(uid, pkgName);
                if (record == null) {
                    return false;
                }
                if (!record.isFrozen || (record.curOwnerFlag & flag) == 0) {
                    z = false;
                }
                return z;
            }
        }
        FreezeRecord record2 = this.mFrozenList.get(uid, pkgName);
        if (record2 == null) {
            return false;
        }
        return record2.isFrozen && (record2.curOwnerFlag & flag) != 0;
    }

    private boolean isTheSameFreezingorThawingRecord(int uid, String pkgName) {
        FreezeRecord freezeRecord = this.mFreezingOrThawingRecord;
        if (freezeRecord != null && pkgName != null && freezeRecord.uid == uid && pkgName.equals(freezeRecord.pkgName)) {
            return true;
        }
        return false;
    }

    public boolean isPackageByLongFrozen(int uid, String pkgName) {
        synchronized (this.mLock) {
            boolean z = true;
            if (this.mFreezingOrThawingRecord != null && (this.mFreezingOrThawingRecord == null || !isTheSameFreezingorThawingRecord(uid, pkgName))) {
                FreezeRecord record = this.mFrozenList.get(uid, pkgName);
                if (record == null) {
                    return false;
                }
                if (!record.isFrozen || (record.frozenFlag & 58) == 0) {
                    z = false;
                }
                return z;
            }
            FreezeRecord record2 = this.mFrozenList.get(uid, pkgName);
            if (record2 == null) {
                return false;
            }
            if (!record2.isFrozen || (record2.frozenFlag & 58) == 0) {
                z = false;
            }
            return z;
        }
    }

    public List<FreezeRecord> getAllFrozenPackages() {
        List<FreezeRecord> allFrozenPackages;
        synchronized (this.mLock) {
            allFrozenPackages = this.mFrozenList.getAllFrozenPackages();
        }
        return allFrozenPackages;
    }

    protected int checkPackageFrozenOwner(int uid, String pkgName) {
        synchronized (this.mLock) {
            FreezeRecord record = this.mFrozenList.get(uid, pkgName);
            if (record == null) {
                return 0;
            }
            return record.curOwnerFlag;
        }
    }

    protected boolean isCareUid(int uid) {
        return UserHandle.isApp(uid);
    }

    protected boolean isExecutingService(ProcessInfo proc) {
        return proc.mCurProcState == 10;
    }

    protected boolean isReceivingBroadcast(ProcessInfo proc) {
        return proc.mCurProcState == 11;
    }

    protected boolean isPerceptible(FreezerHandle.Params params, ProcessInfo proc) {
        if (proc.isVisible()) {
            return true;
        }
        if (proc.mAdj > 100) {
            return false;
        }
        if (params.freezeOnServiceExecuting && isExecutingService(proc)) {
            return false;
        }
        return !(params.freezeOnBroadcastReceiving && isReceivingBroadcast(proc)) && proc.mCurProcState <= 11;
    }

    protected boolean finalCheckForThaw(FreezerHandle.Params base, ProcessInfo proc) {
        synchronized (this.mLock) {
            FreezeRecord record = this.mFrozenList.get(proc.mUid, proc.mPkgName);
            if (record == null) {
                return true;
            }
            boolean freezeOnBroadcastReceiving = true;
            boolean freezeOnServiceExecuting = true;
            boolean freezeOnScreenOff = true;
            for (FreezeRequest request : record.mRequestList) {
                if (request.isActive()) {
                    freezeOnBroadcastReceiving &= request.mParams.freezeOnBroadcastReceiving;
                    freezeOnServiceExecuting &= request.mParams.freezeOnServiceExecuting;
                    freezeOnScreenOff &= request.mParams.freezeOnScreenOff;
                }
            }
            this.mTmpParams.freezeOnBroadcastReceiving = freezeOnBroadcastReceiving;
            this.mTmpParams.freezeOnServiceExecuting = freezeOnServiceExecuting;
            this.mTmpParams.freezeOnScreenOff = freezeOnScreenOff;
            return isPerceptible(this.mTmpParams, proc);
        }
    }

    protected void onFreezeStateChange(FreezeRecord newRecord) {
        this.mHandler.obtainMessage(2, newRecord).sendToTarget();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleFreezeStateChange(FreezeRecord record) {
        synchronized (this.mListeners) {
            Iterator<FreezeStateListener> it = this.mListeners.iterator();
            while (it.hasNext()) {
                FreezeStateListener l = it.next();
                l.onFreezeStateChanged(record);
            }
        }
    }

    protected void setHandleParams(FreezerHandle.Params params) {
        if (params != null && params.listener != null) {
            synchronized (this.mListeners) {
                this.mListeners.add(params.listener);
            }
        }
    }

    public void addListener(FreezeStateListener listener) {
        if (listener != null) {
            synchronized (this.mListeners) {
                this.mListeners.add(listener);
            }
        }
    }

    private void scheduleTimeout(int uid, String pkgName, long delay) {
        this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(1, uid, 0, pkgName), delay);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleScheduleTimeout(int uid, String pkgName) {
        synchronized (this.mLock) {
            FreezeRecord record = this.mFrozenList.get(uid, pkgName);
            if (record != null) {
                record.thawIfTimeout();
            }
        }
    }

    private class H extends Handler {
        private static final int MSG_DURATION_TIMEOUT = 1;
        private static final int MSG_ON_FREEZE_STATE_CHANGED = 2;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    FreezerManager.this.handleScheduleTimeout(msg.arg1, (String) msg.obj);
                    break;
                case 2:
                    FreezerManager.this.handleFreezeStateChange((FreezeRecord) msg.obj);
                    break;
            }
        }
    }

    private void dumpHelp(PrintWriter pw) {
        pw.append("Help:").append("\n");
        pw.append("dumpsys rms --freezer records").append("\n");
        pw.append("dumpsys rms --freezer freeze [--force] <package_name> [userId] [timeout(s)]").append("\n");
        pw.append("dumpsys rms --freezer thaw <package_name> [userId]").append("\n");
    }

    public void dump(Context context, PrintWriter pw, String[] args) throws NumberFormatException {
        if (SystemProperties.getBoolean("persist.rms.allow_dump", false)) {
            if (args.length >= 1 && args[0].equals("records")) {
                synchronized (this.mLock) {
                    this.mFrozenList.dump(pw);
                }
                return;
            }
            if (args.length >= 2 && "freeze".equals(args[0])) {
                try {
                    boolean force = "--force".equals(args[1]);
                    int forceOffset = force ? 1 : 0;
                    String pkgName = args[forceOffset + 1];
                    int userId = 0;
                    long timeout = -1;
                    if (args.length >= forceOffset + 4) {
                        userId = Integer.parseInt(args[forceOffset + 2]);
                        timeout = Long.parseLong(args[forceOffset + 3]) * 1000;
                    } else if (args.length >= forceOffset + 3) {
                        userId = Integer.parseInt(args[forceOffset + 2]);
                    }
                    int uid = Utils.getUidForPackage(context, pkgName, userId);
                    if (uid > 0) {
                        if (force) {
                            new FreezerHandle.Builder(FreezerHandle.Owner.TEST).build().forceFreeze(uid, pkgName, timeout);
                            return;
                        } else {
                            new FreezerHandle.Builder(FreezerHandle.Owner.TEST).build().freeze(uid, pkgName, timeout);
                            return;
                        }
                    }
                    return;
                } catch (Exception e) {
                    return;
                }
            }
            if (args.length >= 2 && "thaw".equals(args[0])) {
                try {
                    String pkgName2 = args[1];
                    int userId2 = 0;
                    if (args.length >= 3) {
                        userId2 = Integer.parseInt(args[2]);
                    }
                    int uid2 = Utils.getUidForPackage(context, pkgName2, userId2);
                    if (uid2 > 0) {
                        new FreezerHandle.Builder(FreezerHandle.Owner.TEST).build().thaw(uid2, pkgName2, "from test_freezer");
                        return;
                    }
                    return;
                } catch (Exception e2) {
                    return;
                }
            }
            dumpHelp(pw);
        }
    }
}
