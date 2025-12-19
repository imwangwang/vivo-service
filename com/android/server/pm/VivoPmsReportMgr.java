package com.android.server.pm;

import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.ArrayMap;
import com.android.server.wm.VCD_FF_1;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import java.util.ArrayList;
import java.util.List;
import vivo.app.epm.ExceptionPolicyManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class VivoPmsReportMgr {
    public static final int EXCEPTION_TYPE_GET_INSTALL_PACKAGE_LIST = 13;
    public static final int EXCEPTION_TYPE_INSTALLED_APP_LOST = 15;
    public static final int EXCEPTION_TYPE_PKMS_LOG_REPORT = 39;
    public static final int EXCEPTION_TYPE_UNINSTALL = 14;
    private static final int MSG_GET_LABEL = 103;
    private static final int MSG_INSTALL_APK_FAILED = 100;
    private static final int MSG_SCAN_APK_FAILED = 101;
    private static final int MSG_SCHEDULE_REPORT = 102;
    public static final String PKMS_LOG_REPORT_SUBTYPE_DISABLE = "39_1";
    public static final String PKMS_LOG_REPORT_SUBTYPE_GET_LABEL = "39_2";
    public static final String TAG = "pkmsReportMgr";
    private static volatile VivoPmsReportMgr sInstance;
    private static volatile WorkHandler sWorkHandler;
    private Context mContext;
    private boolean mSwitch = true;
    private ArrayMap<String, GetLabelInfo> mGetLabelMap = new ArrayMap<>();

    private VivoPmsReportMgr() {
        VSlog.i(TAG, "pkmsReportMgr init.");
    }

    public static final VivoPmsReportMgr getInstance() {
        if (sInstance == null) {
            synchronized (VivoPmsReportMgr.class) {
                if (sInstance == null) {
                    sInstance = new VivoPmsReportMgr();
                }
            }
        }
        return sInstance;
    }

    public void init(Context context, Looper looper) {
        if (sWorkHandler == null) {
            synchronized (VivoPmsReportMgr.class) {
                if (sWorkHandler == null) {
                    sWorkHandler = new WorkHandler(looper);
                }
            }
            this.mContext = context;
        }
    }

    public void systemReady() {
    }

    public void scheduleReportScanFailedException(String packageName, int returnCode, String errorMsg) {
    }

    public void scheduleReportInstallFailedException(InstallReportInfo reportInfo) {
        Message msg = sWorkHandler.obtainMessage(100);
        msg.obj = reportInfo;
        sWorkHandler.sendMessage(msg);
    }

    class WorkHandler extends Handler {
        public WorkHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 100:
                    VivoPmsReportMgr.this.handlerReportApkFailed((InstallReportInfo) msg.obj);
                    break;
                case 101:
                    VivoPmsReportMgr.this.handleScanApkFailedException((ScanFailedInfo) msg.obj);
                    break;
                case 102:
                    VivoPmsReportMgr.this.handlerReport(msg.arg1, msg.obj);
                    break;
                case 103:
                    VivoPmsReportMgr.this.checkGetLabel();
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleScanApkFailedException(ScanFailedInfo info) {
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlerReportApkFailed(InstallReportInfo rf) {
        if (rf == null) {
            return;
        }
        reportInstallFailedExceptionToVivoEpm(rf.ipN, rf.ipCN, rf.ipVN, rf.pN, rf.pNVN, rf.update, rf.subt, rf.returnCode, rf.errorMsg, rf.versionName);
    }

    private void reportInstallFailedExceptionToVivoEpm(String ipN, String ipCN, String ipVN, String pN, String pNVN, int update, int subt, int returnCode, String errorMsg, String versionName) {
        ContentValues cv;
        try {
            cv = new ContentValues();
            try {
                cv.put(VivoMediaMetricsHWContent.EPM_EventData.DATA1, ipN);
                try {
                    cv.put("data2", ipCN);
                    try {
                        cv.put("data3", ipVN);
                    } catch (Exception e) {
                        e = e;
                        VSlog.w(TAG, "report to epm catch exception" + e.toString());
                    }
                } catch (Exception e2) {
                    e = e2;
                    VSlog.w(TAG, "report to epm catch exception" + e.toString());
                }
            } catch (Exception e3) {
                e = e3;
                VSlog.w(TAG, "report to epm catch exception" + e.toString());
            }
        } catch (Exception e4) {
            e = e4;
        }
        try {
            cv.put(VivoMediaMetricsHWContent.EPM_EventData.EXPOSE, pN);
            try {
                cv.put("data4", pNVN);
                cv.put("data5", Integer.valueOf(update));
                try {
                    cv.put("data6", versionName);
                    cv.put(VivoMediaMetricsHWContent.EPM_EventData.SUBTYPE, Integer.valueOf(subt));
                    cv.put("infokey", Integer.valueOf(returnCode));
                    try {
                        cv.put("reason", buildErrorMsg(returnCode, errorMsg));
                        cv.put("level", (Integer) 3);
                        VSlog.i(TAG, "reportInfo " + cv);
                        ExceptionPolicyManager.getInstance().reportEvent(1, System.currentTimeMillis(), cv);
                    } catch (Exception e5) {
                        e = e5;
                        VSlog.w(TAG, "report to epm catch exception" + e.toString());
                    }
                } catch (Exception e6) {
                    e = e6;
                }
            } catch (Exception e7) {
                e = e7;
                VSlog.w(TAG, "report to epm catch exception" + e.toString());
            }
        } catch (Exception e8) {
            e = e8;
            VSlog.w(TAG, "report to epm catch exception" + e.toString());
        }
    }

    private String buildErrorMsg(int returnCode, String errorMsg) {
        if (!TextUtils.isEmpty(errorMsg)) {
            return errorMsg;
        }
        String msg = PackageManager.installStatusToString(returnCode);
        return msg;
    }

    static class ScanFailedInfo {
        String errorMsg;
        String packageName;
        int returnCode;

        public ScanFailedInfo(String packageName, int returnCode, String errorMsg) {
            this.packageName = packageName;
            this.returnCode = returnCode;
            this.errorMsg = errorMsg;
        }
    }

    static class InstallReportInfo {
        String errorMsg;
        String ipCN;
        String ipN;
        String ipVN;
        String pN;
        String pNVN;
        int returnCode;
        int subt;
        int update;
        String versionName;

        public InstallReportInfo(String ipN, String ipCN, String ipVN, String pN, String pNVN, int update, int subt, int returnCode, String errorMsg) {
            this.ipN = ipN;
            this.ipCN = ipCN;
            this.ipVN = ipVN;
            this.pN = pN;
            this.pNVN = pNVN;
            this.update = update;
            this.subt = subt;
            this.returnCode = returnCode;
            this.errorMsg = errorMsg;
        }
    }

    public static class UninstallReportInfo {
        String pn;
        int returnCode;

        public UninstallReportInfo(String pn, int returnCode) {
            this.pn = pn;
            this.returnCode = returnCode;
        }
    }

    public static class InstalledAppLostReportInfo {
        String APPstate;
        String codePath;
        String dexoptState;
        String pn;
        String primaryCpuAbi;
        String versionCode;

        public InstalledAppLostReportInfo(String pn, String codePath, String primaryCpuAbi, String versionCode, String dexoptState, String APPstate) {
            this.pn = pn;
            this.codePath = codePath;
            this.primaryCpuAbi = primaryCpuAbi;
            this.versionCode = versionCode;
            this.dexoptState = dexoptState;
            this.APPstate = APPstate;
        }
    }

    public static class GetInstalledPackagesFailReportInfo {
        int callinguid;
        int flags;
        int size;

        public GetInstalledPackagesFailReportInfo(int callinguid, int flags, int size) {
            this.callinguid = callinguid;
            this.flags = flags;
            this.size = size;
        }
    }

    public void scheduleReport(int type, Bundle reportInfo) {
        Message msg = sWorkHandler.obtainMessage(102);
        msg.arg1 = type;
        msg.obj = reportInfo;
        sWorkHandler.sendMessage(msg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlerReport(int type, Object object) {
        if (object == null) {
            return;
        }
        try {
            Bundle reportInfo = (Bundle) object;
            ContentValues cv = new ContentValues();
            switch (type) {
                case 13:
                    cv.put("infokey", Integer.valueOf(reportInfo.getInt("callinguid", -1)));
                    cv.put("infokey", Integer.valueOf(reportInfo.getInt("flags", -1)));
                    cv.put(VivoMediaMetricsHWContent.EPM_EventData.DATA1, Integer.valueOf(reportInfo.getInt(VCD_FF_1.KEY_SIZE, -1)));
                    cv.put("level", (Integer) 3);
                    break;
                case 14:
                    cv.put("expsrc", reportInfo.getString("pn", ""));
                    cv.put("reason", Integer.valueOf(reportInfo.getInt("returnCode", -1)));
                    cv.put("level", (Integer) 3);
                    break;
                case 15:
                    cv.put(VivoMediaMetricsHWContent.EPM_EventData.EXPOSE, reportInfo.getString("pn", ""));
                    cv.put("infokey", reportInfo.getString("codePath", ""));
                    cv.put(VivoMediaMetricsHWContent.EPM_EventData.DATA1, reportInfo.getString("primaryCpuAbi", ""));
                    cv.put("data2", reportInfo.getString("versionCode", ""));
                    cv.put("data3", reportInfo.getString("dexoptState", ""));
                    cv.put("data4", reportInfo.getString("APPstate", ""));
                    cv.put("level", (Integer) 2);
                    break;
                case 39:
                    handlePkmsLogReport(reportInfo, cv);
                    return;
            }
            if (PackageManagerService.DEBUG) {
                VSlog.i(TAG, "handlerReport reportInfo " + cv);
            }
            ExceptionPolicyManager.getInstance().recordEvent(type, System.currentTimeMillis(), cv);
        } catch (Exception e) {
            VSlog.w(TAG, "report to epm catch exception" + e.toString());
        }
    }

    private class GetLabelInfo {
        static final long MAX_COUNT_TIME = 5000;
        static final int MIN_COUNT_REPORT = 5;
        long mFirstTime;
        int mFrequency;

        private GetLabelInfo() {
            this.mFirstTime = 0L;
            this.mFrequency = 0;
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:11:0x0027  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void handlePkmsLogReport(android.os.Bundle r9, android.content.ContentValues r10) {
        /*
            r8 = this;
            java.lang.String r0 = "subtype"
            java.lang.String r1 = ""
            java.lang.String r0 = r9.getString(r0, r1)
            int r1 = r0.hashCode()
            r2 = 1
            r3 = -1
            switch(r1) {
                case 1577112: goto L1d;
                case 1577113: goto L13;
                default: goto L12;
            }
        L12:
            goto L27
        L13:
            java.lang.String r1 = "39_2"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L12
            r1 = r2
            goto L28
        L1d:
            java.lang.String r1 = "39_1"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L12
            r1 = 0
            goto L28
        L27:
            r1 = r3
        L28:
            switch(r1) {
                case 0: goto L79;
                case 1: goto L2d;
                default: goto L2b;
            }
        L2b:
            goto Lda
        L2d:
            java.lang.String r1 = "expsrc"
            java.lang.String r3 = ""
            java.lang.String r1 = r9.getString(r1, r3)
            if (r1 == 0) goto Lda
            boolean r3 = r1.isEmpty()
            if (r3 != 0) goto Lda
            android.util.ArrayMap<java.lang.String, com.android.server.pm.VivoPmsReportMgr$GetLabelInfo> r3 = r8.mGetLabelMap
            monitor-enter(r3)
            android.util.ArrayMap<java.lang.String, com.android.server.pm.VivoPmsReportMgr$GetLabelInfo> r4 = r8.mGetLabelMap     // Catch: java.lang.Throwable -> L76
            boolean r4 = r4.containsKey(r1)     // Catch: java.lang.Throwable -> L76
            if (r4 != 0) goto L67
            com.android.server.pm.VivoPmsReportMgr$GetLabelInfo r4 = new com.android.server.pm.VivoPmsReportMgr$GetLabelInfo     // Catch: java.lang.Throwable -> L76
            r5 = 0
            r4.<init>()     // Catch: java.lang.Throwable -> L76
            long r5 = android.os.SystemClock.elapsedRealtime()     // Catch: java.lang.Throwable -> L76
            r4.mFirstTime = r5     // Catch: java.lang.Throwable -> L76
            r4.mFrequency = r2     // Catch: java.lang.Throwable -> L76
            android.util.ArrayMap<java.lang.String, com.android.server.pm.VivoPmsReportMgr$GetLabelInfo> r2 = r8.mGetLabelMap     // Catch: java.lang.Throwable -> L76
            r2.put(r1, r4)     // Catch: java.lang.Throwable -> L76
            com.android.server.pm.VivoPmsReportMgr$WorkHandler r2 = com.android.server.pm.VivoPmsReportMgr.sWorkHandler     // Catch: java.lang.Throwable -> L76
            r5 = 103(0x67, float:1.44E-43)
            r6 = 5000(0x1388, double:2.4703E-320)
            r2.sendEmptyMessageDelayed(r5, r6)     // Catch: java.lang.Throwable -> L76
            goto L74
        L67:
            android.util.ArrayMap<java.lang.String, com.android.server.pm.VivoPmsReportMgr$GetLabelInfo> r4 = r8.mGetLabelMap     // Catch: java.lang.Throwable -> L76
            java.lang.Object r4 = r4.get(r1)     // Catch: java.lang.Throwable -> L76
            com.android.server.pm.VivoPmsReportMgr$GetLabelInfo r4 = (com.android.server.pm.VivoPmsReportMgr.GetLabelInfo) r4     // Catch: java.lang.Throwable -> L76
            int r5 = r4.mFrequency     // Catch: java.lang.Throwable -> L76
            int r5 = r5 + r2
            r4.mFrequency = r5     // Catch: java.lang.Throwable -> L76
        L74:
            monitor-exit(r3)     // Catch: java.lang.Throwable -> L76
            goto Lda
        L76:
            r2 = move-exception
            monitor-exit(r3)     // Catch: java.lang.Throwable -> L76
            throw r2
        L79:
            java.lang.String r1 = "subtype"
            java.lang.String r2 = "39_1"
            r10.put(r1, r2)
            java.lang.String r1 = "expose"
            java.lang.String r2 = "expose"
            java.lang.String r4 = ""
            java.lang.String r2 = r9.getString(r2, r4)
            r10.put(r1, r2)
            java.lang.String r1 = "expsrc"
            java.lang.String r2 = "expsrc"
            java.lang.String r4 = ""
            java.lang.String r2 = r9.getString(r2, r4)
            r10.put(r1, r2)
            java.lang.String r1 = "infokey"
            java.lang.String r2 = "infokey"
            int r2 = r9.getInt(r2, r3)
            java.lang.Integer r2 = java.lang.Integer.valueOf(r2)
            r10.put(r1, r2)
            java.lang.String r1 = "infovalue"
            java.lang.String r2 = "infovalue"
            int r2 = r9.getInt(r2, r3)
            java.lang.Integer r2 = java.lang.Integer.valueOf(r2)
            r10.put(r1, r2)
            java.lang.String r1 = "level"
            r2 = 5
            java.lang.Integer r2 = java.lang.Integer.valueOf(r2)
            r10.put(r1, r2)
            vivo.app.epm.ExceptionPolicyManager r1 = vivo.app.epm.ExceptionPolicyManager.getInstance()
            r2 = 39
            long r3 = java.lang.System.currentTimeMillis()
            r1.recordEvent(r2, r3, r10)
        Lda:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.pm.VivoPmsReportMgr.handlePkmsLogReport(android.os.Bundle, android.content.ContentValues):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkGetLabel() {
        synchronized (this.mGetLabelMap) {
            if (this.mGetLabelMap.size() != 0) {
                List<String> needRemove = new ArrayList<>();
                for (String pkgName : this.mGetLabelMap.keySet()) {
                    GetLabelInfo getLabelInfo = this.mGetLabelMap.get(pkgName);
                    long times = SystemClock.elapsedRealtime() - getLabelInfo.mFirstTime;
                    if (getLabelInfo != null && times >= VivoBackupCommonUtil.RETRY_BIND_INTERVAL) {
                        if (getLabelInfo.mFrequency >= 5) {
                            ContentValues cv = new ContentValues();
                            cv.put(VivoMediaMetricsHWContent.EPM_EventData.SUBTYPE, PKMS_LOG_REPORT_SUBTYPE_GET_LABEL);
                            cv.put("expsrc", pkgName);
                            cv.put("infokey", Integer.valueOf(getLabelInfo.mFrequency));
                            cv.put("infovalue", Long.valueOf(times));
                            cv.put("level", (Integer) 5);
                            if (PackageManagerService.DEBUG) {
                                VSlog.i(TAG, "getlabel: " + cv);
                            }
                            ExceptionPolicyManager.getInstance().recordEvent(39, System.currentTimeMillis(), cv);
                        }
                        needRemove.add(pkgName);
                    }
                }
                this.mGetLabelMap.removeAll(needRemove);
            }
        }
    }
}
