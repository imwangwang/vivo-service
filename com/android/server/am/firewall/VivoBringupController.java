package com.android.server.am.firewall;

import android.R;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.IIntentReceiver;
import android.content.IIntentSender;
import android.content.Intent;
import android.content.pm.ComponentInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.os.UserHandle;
import android.text.TextUtils;
import android.view.ContextThemeWrapper;
import com.android.server.am.PendingIntentRecord;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Set;
import vivo.util.VSlog;
import vivo.util.VivoThemeUtil;

/* loaded from: classes.dex */
public class VivoBringupController {
    private static final int COUNTER_MAX = 8;
    private static final int MSG_NOTIFY_CLIENT = 1;
    private static final String TAG = "VivoFirewall";
    private static final int TIME_INTERVAL = 1000;
    private static volatile boolean mIsFgDialogShowing = false;
    private Handler mAppBringControllerHandler;
    private Context mContext;
    protected VivoIqooSecureConnector mIqooSecureConnector;
    VivoFirewall mVivoFirewall;
    private Set<String> mSpecialCtsPkgs = new HashSet();
    private LinkedList<BringupItemRecord> mRecentRecords = new LinkedList<>();

    class AppBringControllerHandler extends Handler {
        public AppBringControllerHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    VivoBringupController.this.mIqooSecureConnector.bringupIqooService(msg);
                    break;
            }
        }
    }

    public VivoBringupController(Context context, VivoFirewall firewall, Looper lopper) {
        this.mContext = context;
        this.mVivoFirewall = firewall;
        this.mIqooSecureConnector = new VivoIqooSecureConnector(context, lopper);
        this.mAppBringControllerHandler = new AppBringControllerHandler(lopper);
    }

    public void start() {
        this.mIqooSecureConnector.registerBroadcast();
    }

    public void systemReady() {
        Message msg = this.mAppBringControllerHandler.obtainMessage(1);
        this.mAppBringControllerHandler.sendMessage(msg);
    }

    public boolean shouldPreventStartProcess(String callerPackage, ComponentInfo bringupSide, String type, int callerPid, int callerUid) {
        return shouldPreventStartProcess(callerPackage, bringupSide, type, callerPid, callerUid, -1);
    }

    public boolean shouldPreventStartProcess(String callerPackage, ComponentInfo bringupSide, String type, int callerPid, int callerUid, int realCallerUid) {
        boolean isServiceRestart;
        String callerPackage2;
        int callerUid2;
        String callerPackage3 = callerPackage;
        int callerUid3 = callerUid;
        if (bringupSide != null && this.mIqooSecureConnector.isEnable()) {
            log("callerPackage=" + callerPackage3 + ",bringupSide=" + bringupSide + ", type=" + type + ", callerPid=" + callerPid + ", callerUid=" + callerUid3 + ", realCallerUid=" + realCallerUid);
            if ((VivoFirewall.TYPE_SYSTEM_JOB.equals(type) || VivoFirewall.TYPE_SYSTEM_SYNC.equals(type) || VivoFirewall.TYPE_SYSTEM_ACCO.equals(type) || VivoFirewall.TYPE_SYSTEM_NOTI.equals(type)) && !this.mIqooSecureConnector.isSysTypeOn(type)) {
                log("Sys type " + type + " not enable,allow to bringup");
                return false;
            }
            if (callerPackage3 == null && VivoFirewall.TYPE_PROVIDER.equals(type) && !this.mIqooSecureConnector.isAllProviderTypeOn()) {
                log("allow bringup provider not all type on");
                return false;
            }
            if (!this.mIqooSecureConnector.isInRightScreenState()) {
                return false;
            }
            if (VivoFirewall.TYPE_INSTRUMENT.equals(type) && !this.mIqooSecureConnector.getStartInstrumentSwitch()) {
                log("start instrument not enable, allow to bring up");
                return false;
            }
            if (callerUid3 != -1) {
                isServiceRestart = false;
            } else {
                callerUid3 = bringupSide.applicationInfo.uid;
                isServiceRestart = true;
            }
            boolean isServiceRestart2 = isSystemInternalWhiteList(bringupSide, callerPid, callerUid3, callerPackage3);
            if (isServiceRestart2) {
                return false;
            }
            if ("service".equals(type) && isServiceRestart && callerPackage3 == null) {
                HashMap<String, VivoAppRuleItem> map = this.mIqooSecureConnector.getWhiteStartupData();
                String pkgName = bringupSide.applicationInfo.packageName;
                VivoAppRuleItem item = map.get(pkgName);
                if (this.mIqooSecureConnector.isCallerNullTypeOn() && ((item == null || !item.isAllowToBeBringedupBySystem()) && !this.mVivoFirewall.mWidgetAppController.isAccessibliktyPkg(pkgName) && !this.mIqooSecureConnector.checkDefaultIMEPackage(pkgName))) {
                    log("callerNullType on:" + pkgName + ", type:" + type + ": XXXX SS");
                    return true;
                }
            }
            long beginTime = SystemClock.uptimeMillis();
            if (this.mVivoFirewall.isUidRunning(bringupSide.applicationInfo.uid)) {
                log("package " + bringupSide.applicationInfo.packageName + " running,allow to start.");
                VivoFirewall.checkTime(beginTime, "isUidRunning");
                return false;
            }
            VivoFirewall.checkTime(beginTime, "isUidRunning");
            if (VivoFirewall.TYPE_ACTIVITY.equals(type)) {
                if (callerPackage3 == null) {
                    String nonSystemPackageName = VivoFirewallUtils.getNonSystemPackageName(callerUid3);
                    callerPackage3 = nonSystemPackageName;
                    if (nonSystemPackageName == null) {
                        return false;
                    }
                }
                if (!this.mIqooSecureConnector.isAllActivityTypeOn()) {
                    log(type + " type not enable,allow to bringup");
                    return false;
                }
                ComponentName topAppComponentName = this.mVivoFirewall.getTopAppComponentName();
                if (topAppComponentName == null) {
                    log("topAppComponentName is null.");
                    return false;
                }
                String topPackageName = topAppComponentName.getPackageName();
                if (TextUtils.isEmpty(topPackageName) || isInActivityScreenState()) {
                    return false;
                }
                if (!topPackageName.equals(callerPackage3) && !"com.android.systemui/com.android.systemui.chooser.ChooserActivity".equals(topAppComponentName.flattenToString()) && (UserHandle.getAppId(realCallerUid) != 1000 || !topPackageName.equals(VivoPermissionUtils.OS_PKG))) {
                    return false;
                }
                if (this.mIqooSecureConnector.checkActivityComponentState(callerPackage3, topAppComponentName.flattenToString(), bringupSide.packageName + "/" + bringupSide.name)) {
                    log("callerPackage " + callerPackage3 + " is top but " + bringupSide.packageName + "/" + bringupSide.name + " ctled.");
                    return true;
                }
                log("callerPackage " + callerPackage3 + " is top.");
                return false;
            }
            if (callerUid3 == bringupSide.applicationInfo.uid && callerPackage3 == null && this.mIqooSecureConnector.getSpecialStartupData().contains(bringupSide.applicationInfo.packageName)) {
                log("S List:" + bringupSide.applicationInfo.packageName + ": XXXX SS");
                return true;
            }
            if (callerPackage3 != null) {
                callerPackage2 = callerPackage3;
            } else {
                String callerPackage4 = VivoFirewallUtils.getNonSystemPackageName(callerUid3);
                if (callerPackage4 != null) {
                    callerPackage2 = callerPackage4;
                } else {
                    return false;
                }
            }
            if (!VivoFirewall.TYPE_SYSTEM_JOB.equals(type)) {
                callerUid2 = callerUid3;
            } else {
                log("callerUid " + callerUid3 + " is start " + bringupSide.applicationInfo.uid + "'s job");
                callerUid2 = 1000;
            }
            if (this.mVivoFirewall.isLastMode()) {
                log("not allow start in last mode " + bringupSide.packageName);
                return true;
            }
            if (this.mVivoFirewall.mWidgetAppController.isSpsForbidStartApp(bringupSide.packageName)) {
                log("not allow start in sps mode, " + bringupSide.packageName);
                return true;
            }
            if (shouldBringupApp(callerPackage2, bringupSide, type, callerPid, callerUid2)) {
                return false;
            }
            return true;
        }
        return false;
    }

    /* JADX WARN: Can't wrap try/catch for region: R(3:(4:155|116|(1:163)(2:118|(2:120|164)(2:121|(1:168)(2:128|162)))|129)|114|157) */
    /* JADX WARN: Code restructure failed: missing block: B:141:0x03a9, code lost:
    
        r0 = th;
     */
    /* JADX WARN: Removed duplicated region for block: B:151:0x02fe A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean shouldBringupApp(java.lang.String r21, android.content.pm.ComponentInfo r22, java.lang.String r23, int r24, int r25) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 955
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.firewall.VivoBringupController.shouldBringupApp(java.lang.String, android.content.pm.ComponentInfo, java.lang.String, int, int):boolean");
    }

    public boolean shouldValidateSyncType(String syncType) {
        return this.mIqooSecureConnector.isForbiddenSyncType(syncType);
    }

    public boolean isSystemAppControled(String packageName) {
        return this.mIqooSecureConnector.isSystemAppControled(packageName);
    }

    public int getBringupContinuousSwitch() {
        return this.mIqooSecureConnector.getBringupContinuousSwitch();
    }

    public int checkFgActivityCtrlState(String callerPackage, int callerUid, ComponentInfo bringupComponent) {
        if (TextUtils.isEmpty(callerPackage)) {
            callerPackage = VivoFirewallUtils.getNonSystemPackageName(callerUid);
            if (TextUtils.isEmpty(callerPackage)) {
                log(" callerPackage is null, callerUid:" + callerUid);
                return 0;
            }
        }
        if (callerPackage.equals(bringupComponent.packageName)) {
            return 0;
        }
        VivoSpecialRuleItem callerRuleItem = this.mIqooSecureConnector.getFgActivityCtrlMap().get(callerPackage);
        VivoSpecialRuleItem calledRuleItem = this.mIqooSecureConnector.getFgActivityWhiteMap().get(bringupComponent.packageName);
        if ((calledRuleItem == null || (calledRuleItem != null && ((calledRuleItem.isWhiteListEmpty() || (!calledRuleItem.isWhiteListEmpty() && !calledRuleItem.isWhiteListContains(callerPackage))) && calledRuleItem.isBlackListContains(callerPackage)))) && callerRuleItem != null) {
            if (callerRuleItem.isBlackListContains(bringupComponent.packageName)) {
                return 401;
            }
            if (callerRuleItem.isWhiteListContains(bringupComponent.packageName)) {
                return 402;
            }
        }
        return 0;
    }

    public void showFgActivityDialog(String callerPackage, String calledPackage, IIntentSender positiveSender, IIntentSender negativeSender, Handler uiHandler, int userId, IBinder token, String resultWho, int requestCode, String resolvedType) {
        if (!mIsFgDialogShowing) {
            mIsFgDialogShowing = true;
            uiHandler.post(new ShowFgDialogRunnable(this.mContext, callerPackage, calledPackage, positiveSender, negativeSender, userId, token, resultWho, requestCode, resolvedType));
        }
    }

    private boolean isInActivityScreenState() {
        if (this.mIqooSecureConnector.getActivityScreenSwitch() && this.mVivoFirewall.isScreenOff()) {
            return true;
        }
        return false;
    }

    private static class ShowFgDialogRunnable implements Runnable, DialogInterface.OnClickListener {
        private String calledPackage;
        private String callerPackage;
        private Context context;
        private IIntentSender negativeSender;
        private IIntentSender positiveSender;
        private int requestCode;
        private String resolvedType;
        private String resultWho;
        private IBinder token;
        private int userId;

        ShowFgDialogRunnable(Context context, String callerPackage, String calledPackage, IIntentSender positiveSender, IIntentSender negativeSender, int userId, IBinder token, String resultWho, int requestCode, String resolvedType) {
            this.context = new ContextThemeWrapper(context, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT));
            this.callerPackage = callerPackage;
            this.calledPackage = calledPackage;
            this.positiveSender = positiveSender;
            this.negativeSender = negativeSender;
            this.userId = userId;
            this.token = token;
            this.resultWho = resultWho;
            this.requestCode = requestCode;
            this.resolvedType = resolvedType;
        }

        @Override // java.lang.Runnable
        public void run() {
            String contentStr = String.format(this.context.getString(51250207), VivoBringupController.getAppName(this.context, this.callerPackage, this.userId), VivoBringupController.getAppName(this.context, this.calledPackage, this.userId));
            AlertDialog alertDialog = new AlertDialog.Builder(this.context, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT)).setMessage(contentStr).setPositiveButton(51249551, this).setNegativeButton(R.string.cancel, this).create();
            alertDialog.getWindow().setType(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE);
            alertDialog.setCancelable(false);
            alertDialog.show();
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialogInterface, int i) {
            PendingIntentRecord pir;
            VivoBringupController.log("ShowFgDialogRunnable onClick:" + i);
            if (-1 == i) {
                PendingIntentRecord pir2 = (PendingIntentRecord) this.positiveSender;
                pir = pir2;
            } else if (-2 != i) {
                pir = null;
            } else {
                PendingIntentRecord pir3 = this.negativeSender;
                pir = pir3;
            }
            if (pir != null) {
                try {
                    pir.sendInner(0, (Intent) null, this.resolvedType, (IBinder) null, (IIntentReceiver) null, (String) null, this.token, this.resultWho, this.requestCode, 0, 0, (Bundle) null);
                } catch (Exception e) {
                    VSlog.e("VivoFirewall", "Unable to launch supplied IntentSender for FG Activity.");
                }
            }
            VivoBringupController.mIsFgDialogShowing = false;
        }
    }

    private static class BringupItemRecord {
        private String mCallerPackageName;
        private String mPackageName;
        private long mTime;

        BringupItemRecord(String packageName, String callerPackageName, long time) {
            this.mPackageName = packageName;
            this.mCallerPackageName = callerPackageName;
            this.mTime = time;
        }
    }

    private boolean isSystemInternalWhiteList(ComponentInfo componentInfo, int callerPid, int callerUid, String callerPackage) {
        if ((callerUid < 10000 && callerUid != 1000) || componentInfo.applicationInfo.uid < 10000 || VivoFirewallUtils.isCtsPackage(this.mContext, componentInfo.applicationInfo.packageName) || (callerPackage != null && VivoFirewallUtils.isCtsPackage(this.mContext, callerPackage))) {
            return true;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String getAppName(Context context, String packageName, int userId) {
        try {
            PackageInfo pi = context.getPackageManager().getPackageInfoAsUser(packageName, 64, userId);
            return pi.applicationInfo.loadLabel(context.getPackageManager()).toString();
        } catch (PackageManager.NameNotFoundException e) {
            log("Can't get calling app package info");
            return packageName;
        }
    }

    private boolean isSettingsRunningTop() {
        ComponentName topcomp = this.mVivoFirewall.getTopAppComponentName();
        log("top component:" + topcomp);
        if (topcomp == null) {
            return false;
        }
        String packageName = topcomp.getPackageName();
        if (!"com.android.settings".equals(packageName)) {
            return false;
        }
        return true;
    }

    private boolean isUidRunning(int uid) {
        long origId = Binder.clearCallingIdentity();
        boolean isRunning = this.mVivoFirewall.isUidProcessAliveUnsafe(uid, VivoPermissionUtils.OS_PKG);
        Binder.restoreCallingIdentity(origId);
        return isRunning;
    }

    private void sendInterceptInfo(String callerPackageName, ComponentInfo bringupSide, String type, boolean resule, int callerPid, int callerUid, boolean overshoot) {
        Bundle bundle = new Bundle();
        bundle.putString("PACKAGE_NAME", bringupSide.packageName);
        bundle.putString("COMPONENT_NAME", bringupSide.name);
        bundle.putString("COMPONENT_TYPE", type);
        bundle.putBoolean("RESULT", resule);
        bundle.putBoolean("OVERSHOOT", overshoot);
        bundle.putLong("TIME", System.currentTimeMillis());
        bundle.putInt("CALLER_PID", callerPid);
        bundle.putInt("CALLER_UID", callerUid);
        bundle.putString("CALLER_PACKAGE_NAME", callerPackageName);
        log("Firewall: " + callerPackageName + "(callerPid:" + callerPid + " ,callerUid:" + callerUid + ") bring up " + bringupSide.packageName + "/" + bringupSide.name + " is allowed? " + resule);
        Message msg = this.mAppBringControllerHandler.obtainMessage(1);
        msg.setData(bundle);
        this.mAppBringControllerHandler.sendMessage(msg);
    }

    public void dumpCachedInfo(FileDescriptor fd, PrintWriter pw, String[] args, int opti) {
        this.mIqooSecureConnector.dumpCachedInfo(fd, pw, args, opti);
        Iterator<BringupItemRecord> it = this.mRecentRecords.iterator();
        while (it.hasNext()) {
            BringupItemRecord item = it.next();
            pw.println("time:" + item.mTime + ",callee:" + item.mPackageName + "|caller:" + item.mCallerPackageName);
        }
        pw.println("Special List:");
        Iterator<String> it2 = this.mIqooSecureConnector.getSpecialStartupData().iterator();
        while (it2.hasNext()) {
            String item2 = it2.next();
            pw.println("---item:" + item2);
        }
        pw.println("System List:");
        Iterator<String> it3 = this.mIqooSecureConnector.getSytemAppBlackList().iterator();
        while (it3.hasNext()) {
            String item3 = it3.next();
            pw.println("---item:" + item3);
        }
        pw.println("Other List:");
        for (String key : this.mIqooSecureConnector.getActivityComponentMap().keySet()) {
            pw.println("---" + this.mIqooSecureConnector.getActivityComponentMap().get(key));
        }
        for (String key2 : this.mIqooSecureConnector.getFgActivityCtrlMap().keySet()) {
            pw.println("---" + this.mIqooSecureConnector.getFgActivityCtrlMap().get(key2));
        }
        for (String key3 : this.mIqooSecureConnector.getFgActivityWhiteMap().keySet()) {
            pw.println("---" + this.mIqooSecureConnector.getFgActivityWhiteMap().get(key3));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void log(String msg) {
        VSlog.d("VivoFirewall", msg);
    }
}
