package com.vivo.services.rms.freezer;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.util.SparseArray;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.services.freezer.FreezeRecord;
import com.vivo.services.freezer.FreezeRequest;
import com.vivo.services.freezer.FreezeStateListener;
import com.vivo.services.freezer.FreezerHandle;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AppQuickFreezer implements FreezeStateListener {
    private static final int FREEZE_REASON_CODE_START_ACTIVITY = 1;
    private static final int FREEZE_REASON_CODE_UNKOWN = 0;
    private static final String FREEZE_REASON_START_ACTIVITY = "Activity-starting";
    private static final String FREEZE_REASON_UNKOWN = "Unkown";
    private static final String KEY_PKGS = "pkgs";
    private static final String KEY_REASON = "reason";
    private static final String KEY_UIDS = "uids";
    public static final int QF_SERVER_VERSION = 0;
    private static final String TAG = "QuickFreezer";
    private static final String THAW_REASON_BECOME_IMPORTANT = "Become-important";
    private static final int THAW_REASON_CODE_BECOME_IMPORTANT = 2;
    private static final int THAW_REASON_CODE_SERVER_TIMEOUT = 4;
    private static final int THAW_REASON_CODE_TIMEOUT = 3;
    private static final String THAW_REASON_SERVER_TIMEOUT = "Server-timeout";
    private static final String THAW_REASON_TIMEOUT = "Timeout";
    private Context mContext;
    private final FreezerHandle mFreezerHandle;
    private final SparseArray<List<QFRecord>> mFrozenApps;
    private final H mHandler;
    private static final long FREEZE_SERVER_TIMEOUT = SystemProperties.getInt("persist.rms.qf.server_timeout", 5000);
    private static boolean DEBUG = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");

    private static final class Instance {
        private static final AppQuickFreezer INSTANCE = new AppQuickFreezer();

        private Instance() {
        }
    }

    public static AppQuickFreezer getInstance() {
        return Instance.INSTANCE;
    }

    private AppQuickFreezer() {
        this.mFrozenApps = new SparseArray<>(128);
        HandlerThread ht = new HandlerThread("QuickFreezer");
        ht.start();
        this.mHandler = new H(ht.getLooper());
        this.mFreezerHandle = new FreezerHandle.Builder(FreezerHandle.Owner.QUICK).setListener(this).freezeOnServiceExecuting(true).freezeOnBroadcastReceiving(true).build();
        QfWorkingStateListener.getInstance().init();
    }

    public void publish(Context context) {
        this.mContext = context;
    }

    private class H extends Handler {
        private static final int WHAT_FREEZE_ONE = 1;
        private static final int WHAT_FREEZE_SOME = 3;
        private static final int WHAT_THAW_ONE = 2;
        private static final int WHAT_THAW_SOME = 4;

        public H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    AppQuickFreezer.this.handleFreeze(msg.arg1, (String) msg.obj, msg.arg2);
                    break;
                case 2:
                    AppQuickFreezer.this.handleThaw(msg.arg1, (String) msg.obj, msg.arg2);
                    break;
                case 3:
                    Bundle b = msg.getData();
                    AppQuickFreezer.this.handleFreeze(b.getIntArray(AppQuickFreezer.KEY_UIDS), b.getStringArray(AppQuickFreezer.KEY_PKGS), b.getInt("reason"));
                    break;
                case 4:
                    Bundle b2 = msg.getData();
                    AppQuickFreezer.this.handleThaw(b2.getIntArray(AppQuickFreezer.KEY_UIDS), b2.getStringArray(AppQuickFreezer.KEY_PKGS), b2.getInt("reason"));
                    break;
            }
        }
    }

    private void scheduleFreeze(int uid, String pkgName, String reason) {
        this.mHandler.obtainMessage(1, uid, reasonStringToCode(reason), pkgName).sendToTarget();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleFreeze(int uid, String pkgName, int reasonCode) {
        if (isFrozen(uid, pkgName)) {
            return;
        }
        if (DEBUG) {
            VSlog.d("QuickFreezer", "Freeze " + pkgName + "(" + uid + ") for " + reasonCodeToString(reasonCode));
        }
        recordFreeze(uid, pkgName, reasonCode);
        this.mFreezerHandle.freeze(uid, pkgName, FREEZE_SERVER_TIMEOUT);
    }

    private void scheduleFreeze(int[] uids, String[] pkgNames, String reason) {
        Message msg = this.mHandler.obtainMessage(3);
        Bundle b = msg.getData();
        b.putIntArray(KEY_UIDS, uids);
        b.putStringArray(KEY_PKGS, pkgNames);
        b.putInt("reason", reasonStringToCode(reason));
        msg.setData(b);
        this.mHandler.sendMessage(msg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleFreeze(int[] uids, String[] pkgNames, int reasonCode) {
        int size = uids != null ? uids.length : 0;
        if (size <= 0 || pkgNames == null || pkgNames.length != size) {
            return;
        }
        ArrayList<Integer> needUids = new ArrayList<>(size);
        ArrayList<String> needPkgs = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            boolean isWorkingState = QfWorkingStateListener.getInstance().isOnState(uids[i]);
            if (isWorkingState) {
                VSlog.w("QuickFreezer", "Damn it, why there is a working state app uid=" + uids[i] + ", pkg=" + pkgNames[i]);
            }
            if (!isFrozen(uids[i], pkgNames[i]) && !isWorkingState) {
                needUids.add(Integer.valueOf(uids[i]));
                needPkgs.add(pkgNames[i]);
            }
        }
        int i2 = needUids.size();
        if (i2 > 0) {
            if (DEBUG) {
                VSlog.d("QuickFreezer", "Freeze [" + needPkgs.toString() + "] (" + needUids.toString() + ") for " + reasonCodeToString(reasonCode));
            }
            recordFreeze(needUids, needPkgs, reasonCode);
            this.mFreezerHandle.freeze(needUids, needPkgs, FREEZE_SERVER_TIMEOUT);
        }
    }

    private void scheduleThaw(int uid, String pkgName, String reason) {
        this.mHandler.obtainMessage(2, uid, reasonStringToCode(reason), pkgName).sendToTarget();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleThaw(int uid, String pkgName, int reasonCode) {
        if (isFrozen(uid, pkgName)) {
            if (DEBUG) {
                VSlog.d("QuickFreezer", "Thaw " + pkgName + "(" + uid + ") for " + reasonCodeToString(reasonCode));
            }
            recordThaw(uid, pkgName, reasonCode);
            this.mFreezerHandle.thaw(uid, pkgName);
        }
    }

    private void scheduleThaw(int[] uids, String[] pkgNames, String reason) {
        Message msg = this.mHandler.obtainMessage(4);
        Bundle b = msg.getData();
        b.putIntArray(KEY_UIDS, uids);
        b.putStringArray(KEY_PKGS, pkgNames);
        b.putInt("reason", reasonStringToCode(reason));
        msg.setData(b);
        this.mHandler.sendMessage(msg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleThaw(int[] uids, String[] pkgNames, int reasonCode) {
        int size = uids != null ? uids.length : 0;
        if (size <= 0 || pkgNames == null || pkgNames.length != size) {
            return;
        }
        ArrayList<Integer> needUids = new ArrayList<>(size);
        ArrayList<String> needPkgs = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            if (isFrozen(uids[i], pkgNames[i])) {
                needUids.add(Integer.valueOf(uids[i]));
                needPkgs.add(pkgNames[i]);
            }
        }
        int i2 = needUids.size();
        if (i2 > 0) {
            if (DEBUG) {
                VSlog.d("QuickFreezer", "Thaw [" + needPkgs.toString() + "] (" + needUids.toString() + ") for " + reasonCodeToString(reasonCode));
            }
            recordThaw(needUids, needPkgs, reasonCode);
            this.mFreezerHandle.thaw(needUids, needPkgs);
        }
    }

    public boolean requestFreeze(int[] uids, String[] pkgNames, String reason) {
        int size = uids != null ? uids.length : 0;
        if (size <= 0 || pkgNames == null || pkgNames.length != size) {
            return false;
        }
        scheduleFreeze(uids, pkgNames, reason);
        return true;
    }

    public boolean requestFreeze(int uid, String pkgName, String reason) {
        scheduleFreeze(uid, pkgName, reason);
        return true;
    }

    public boolean requestThaw(int[] uids, String[] pkgNames, String reason) {
        int size = uids != null ? uids.length : 0;
        if (size <= 0 || pkgNames == null || pkgNames.length != size) {
            return false;
        }
        scheduleThaw(uids, pkgNames, reason);
        return true;
    }

    public boolean requestThaw(int uid, String pkgName, String reason) {
        scheduleThaw(uid, pkgName, reason);
        return true;
    }

    public int checkFronzenOwner(int uid, String pkgName) {
        return this.mFreezerHandle.checkPackageFrozenOwner(uid, pkgName);
    }

    @Override // com.vivo.services.freezer.FreezeStateListener
    public void onFreezeStateChanged(FreezeRecord record) {
        FreezeRequest curRequest = record.getCurRequest();
        long duration = curRequest == null ? -1L : curRequest.getDuration();
        if (!record.isFrozen) {
            if (isFrozen(record.uid, record.pkgName)) {
                scheduleThaw(record.uid, record.pkgName, THAW_REASON_SERVER_TIMEOUT);
            }
            FreezeStateNotifier.getInstance().notifyPackageThawed(record.pkgName, record.uid, record.getThawedPids(), record.curOwnerFlag, record.lastOwnerFlag, record.lastThawTime, duration, record.thawReason);
            return;
        }
        FreezeStateNotifier.getInstance().notifyPackageFrozen(record.pkgName, record.uid, record.getFrozenPids(), record.curOwnerFlag, record.lastOwnerFlag, record.lastFreezeTime, duration, null);
    }

    private boolean isFrozen(int uid, String pkgName) {
        boolean z;
        synchronized (this.mFrozenApps) {
            QFRecord record = getRecordLocked(uid, pkgName);
            z = record != null && record.isFrozen;
        }
        return z;
    }

    private QFRecord getRecordLocked(int uid, String pkgName) {
        List<QFRecord> records = this.mFrozenApps.get(uid);
        if (records != null) {
            for (QFRecord record : records) {
                if (record.pkg.equals(pkgName)) {
                    return record;
                }
            }
            return null;
        }
        return null;
    }

    private void recordFreeze(int uid, String pkgName, int reasonCode) {
        synchronized (this.mFrozenApps) {
            recordFreezeLocked(uid, pkgName, reasonCode);
        }
    }

    private void recordFreeze(ArrayList<Integer> uids, ArrayList<String> pkgNames, int reasonCode) {
        synchronized (this.mFrozenApps) {
            int size = uids.size();
            for (int i = 0; i < size; i++) {
                recordFreezeLocked(uids.get(i).intValue(), pkgNames.get(i), reasonCode);
            }
        }
    }

    private void recordFreezeLocked(int uid, String pkgName, int reasonCode) {
        List<QFRecord> records = this.mFrozenApps.get(uid);
        if (records == null) {
            records = new ArrayList(1);
        }
        QFRecord record = getRecordLocked(uid, pkgName);
        if (record == null) {
            record = new QFRecord(uid, pkgName);
        }
        record.reasonCode = reasonCode;
        record.lastFreezeTime = SystemClock.uptimeMillis();
        record.isFrozen = true;
        records.add(record);
        this.mFrozenApps.put(uid, records);
    }

    private void recordThaw(int uid, String pkgName, int reasonCode) {
        synchronized (this.mFrozenApps) {
            recordThawLocked(uid, pkgName, reasonCode);
        }
    }

    private void recordThaw(ArrayList<Integer> uids, ArrayList<String> pkgNames, int reasonCode) {
        synchronized (this.mFrozenApps) {
            int size = uids.size();
            for (int i = 0; i < size; i++) {
                recordThawLocked(uids.get(i).intValue(), pkgNames.get(i), reasonCode);
            }
        }
    }

    private void recordThawLocked(int uid, String pkgName, int reasonCode) {
        QFRecord record = getRecordLocked(uid, pkgName);
        if (record != null) {
            record.isFrozen = false;
        }
    }

    public static class QFRecord {
        public boolean isFrozen;
        public long lastFreezeTime;
        public final String pkg;
        public int reasonCode;
        public final int uid;

        public QFRecord(int uid, String pkg) {
            this.uid = uid;
            this.pkg = pkg;
        }
    }

    private static String reasonCodeToString(int code) {
        switch (code) {
            case 1:
                return FREEZE_REASON_START_ACTIVITY;
            case 2:
                return THAW_REASON_BECOME_IMPORTANT;
            case 3:
                return THAW_REASON_TIMEOUT;
            case 4:
                return THAW_REASON_SERVER_TIMEOUT;
            default:
                return FREEZE_REASON_UNKOWN;
        }
    }

    private static int reasonStringToCode(String reason) {
        if (FREEZE_REASON_START_ACTIVITY.equals(reason)) {
            return 1;
        }
        if (THAW_REASON_BECOME_IMPORTANT.equals(reason)) {
            return 2;
        }
        if (THAW_REASON_TIMEOUT.equals(reason)) {
            return 3;
        }
        if (THAW_REASON_SERVER_TIMEOUT.equals(reason)) {
            return 4;
        }
        return 0;
    }

    private void dumpHelp(PrintWriter pw) {
        pw.append("Help:").append("\n");
        pw.append("dumpsys rms --quickfreezer freeze <uid> <pid>").append("\n");
        pw.append("dumpsys rms --quickfreezer thaw <uid> <pid>").append("\n");
        pw.append("dumpsys rms --quickfreezer freeze <package_name> [userId]").append("\n");
        pw.append("dumpsys rms --quickfreezer thaw <package_name> [userId]").append("\n");
    }

    private void showFronzeApps(PrintWriter pw) {
        synchronized (this.mFrozenApps) {
            int size = this.mFrozenApps.size();
            long now = SystemClock.uptimeMillis();
            pw.append((CharSequence) ("Current Frozen Size: " + size)).append("\n");
            for (int i = 0; i < size; i++) {
                List<QFRecord> records = this.mFrozenApps.valueAt(i);
                int recordsSize = records.size();
                for (int j = 0; j < recordsSize; j++) {
                    pw.append((CharSequence) ("\t[" + i + LcmContext.LCM_JSON_DELIMITER_OBJ + j + "]:")).append((CharSequence) ("uid:" + records.get(j).uid)).append(" pkg:").append((CharSequence) records.get(j).pkg).append((CharSequence) (" last:" + ((now - records.get(j).lastFreezeTime) / 1000) + "s")).append("\n");
                }
            }
        }
    }

    public void dump(PrintWriter pw, String[] args) {
        if (SystemProperties.getBoolean("persist.rms.allow_dump", false)) {
            if (args.length >= 2 && "freeze".equals(args[0])) {
                if (args.length == 3) {
                    try {
                        int uid = Integer.parseInt(args[1]);
                        int pid = Integer.parseInt(args[2]);
                        Process.setProcessFrozen(pid, uid, true);
                        return;
                    } catch (Exception e) {
                    }
                }
                try {
                    String pkgName = args[1];
                    int userId = 0;
                    if (args.length >= 3) {
                        userId = Integer.parseInt(args[2]);
                    }
                    int uid2 = Utils.getUidForPackage(this.mContext, pkgName, userId);
                    if (uid2 > 0) {
                        List<ProcessInfo> procs = AppManager.getInstance().getProcessInfoList(uid2, pkgName);
                        if (procs != null) {
                            for (ProcessInfo proc : procs) {
                                Process.setProcessFrozen(proc.mPid, uid2, true);
                            }
                            return;
                        }
                        pw.append("Package is not running...");
                        return;
                    }
                    return;
                } catch (Exception e2) {
                    return;
                }
            }
            if (args.length >= 2 && "thaw".equals(args[0])) {
                if (args.length == 3) {
                    try {
                        int uid3 = Integer.parseInt(args[1]);
                        int pid2 = Integer.parseInt(args[2]);
                        Process.setProcessFrozen(pid2, uid3, false);
                        return;
                    } catch (Exception e3) {
                    }
                }
                try {
                    String pkgName2 = args[1];
                    int userId2 = 0;
                    if (args.length >= 3) {
                        userId2 = Integer.parseInt(args[2]);
                    }
                    int uid4 = Utils.getUidForPackage(this.mContext, pkgName2, userId2);
                    if (uid4 > 0) {
                        List<ProcessInfo> procs2 = AppManager.getInstance().getProcessInfoList(uid4, pkgName2);
                        if (procs2 != null) {
                            for (ProcessInfo proc2 : procs2) {
                                Process.setProcessFrozen(proc2.mPid, uid4, false);
                            }
                            return;
                        }
                        pw.append("Package is not running...");
                        return;
                    }
                    return;
                } catch (Exception e4) {
                    return;
                }
            }
            if (args.length >= 1 && "show".equals(args[0])) {
                showFronzeApps(pw);
            } else {
                dumpHelp(pw);
            }
        }
    }
}
