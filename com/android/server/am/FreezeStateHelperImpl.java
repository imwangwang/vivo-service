package com.android.server.am;

import android.app.ActivityManager;
import android.app.AppGlobals;
import android.app.ContentProviderHolder;
import android.app.IApplicationThread;
import android.app.IUserSwitchObserver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManagerInternal;
import android.hardware.graphics.common.V1_0.BufferUsage;
import android.os.Binder;
import android.os.RemoteCallbackList;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.ArraySet;
import android.view.KeyEvent;
import com.android.server.IFreezeStateHelper;
import com.android.server.LocalServices;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.am.frozen.FrozenConfig;
import com.android.server.am.frozen.FrozenUtils;
import com.android.server.am.frozen.policy.FrozenQuicker;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.content.SyncOperation;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.WindowProcessController;
import com.vivo.common.utils.VLog;
import com.vivo.services.freezer.FreezeStateSupervisor;
import com.vivo.services.freezer.FreezerHandle;
import com.vivo.services.freezer.FreezerManager;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.proxy.VivoBinderProxy;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FreezeStateHelperImpl implements IFreezeStateHelper {
    private static final boolean IS_OVERSEAS = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private static final String PKG_ABE = "com.vivo.abe";
    private static final String PKG_PEM = "com.vivo.pem";
    private static final String PKG_SPS = "com.vivo.sps";
    private static final String TAG = "VFPS";
    private FreezerHandle mPemFreezerHandle;
    private FreezerHandle mRmsFreezerHandle;
    private FreezerHandle mTestFreezerHandle;
    private boolean mSystemReady = false;
    private final FreezeStateSupervisor mFreezeStateSupervisor = FreezeStateSupervisor.getInstance();
    private Context mContext = null;
    private ActivityManagerService mAms = null;
    private PackageManagerInternal mPackageManagerInt = null;
    private boolean mEnableFunction = false;
    private final List<String> mCallerWhiteList = new ArrayList();
    private final List<String> mBeCalledWhiteList = new ArrayList();
    private final List<String> mInterfaceWhiteList = new ArrayList<String>() { // from class: com.android.server.am.FreezeStateHelperImpl.1
        {
            add("com.vivo.pem.test");
            add("com.vivo.test.dut");
        }
    };

    public static FreezeStateHelperImpl getInstance() {
        return Instance.INSTANCE;
    }

    private static class Instance {
        private static final FreezeStateHelperImpl INSTANCE = new FreezeStateHelperImpl();

        private Instance() {
        }
    }

    private boolean checkSystem() {
        return this.mSystemReady && this.mEnableFunction;
    }

    public boolean isEnableFunction() {
        return this.mEnableFunction;
    }

    public void systemReady() {
        this.mSystemReady = true;
        this.mRmsFreezerHandle = new FreezerHandle.Builder(FreezerHandle.Owner.RMS).freezeOnServiceExecuting(false).freezeOnBroadcastReceiving(false).build();
        this.mPemFreezerHandle = new FreezerHandle.Builder(FreezerHandle.Owner.PEM).freezeOnServiceExecuting(false).freezeOnBroadcastReceiving(false).build();
        this.mTestFreezerHandle = new FreezerHandle.Builder(FreezerHandle.Owner.TEST).freezeOnServiceExecuting(false).freezeOnBroadcastReceiving(false).build();
    }

    public void init(ActivityManagerService ams, Context context) {
        this.mAms = ams;
        this.mContext = context;
    }

    public void requestFrozen(String packageName, boolean isFrozen) {
        requestFrozen(packageName, isFrozen, -1);
    }

    public void requestFrozen(String packageName, boolean isFrozen, int flag) {
        requestFrozenWithFlag(packageName, isFrozen, flag, -1);
    }

    public void requestFrozen(String packageName, boolean isFrozen, int flag, int uid) {
        requestFrozenWithUid(packageName, isFrozen, flag, uid, -1);
    }

    public void requestFrozenWithFlag(String packageName, boolean isFrozen, int flag, int reqFrom) {
        requestFrozen(-1, packageName, isFrozen, flag, reqFrom);
    }

    public void requestFrozenWithUid(String packageName, boolean isFrozen, int flag, int uid, int reqFrom) {
        requestFrozen(uid, packageName, isFrozen, flag, reqFrom);
    }

    private void requestFrozen(int desUid, String packageName, boolean isFrozen, int resFlags, int reqFrom) {
        int uid;
        ProcessInfo procInfo;
        if (!checkSystem()) {
            return;
        }
        VSlog.i(TAG, "request " + (isFrozen ? "freeze " : "unfreeze ") + "pkgName[" + packageName + "], resFlags = " + resFlags + " calluid = " + Binder.getCallingUid() + " checkInterfaceCaller = " + checkInterfaceCaller());
        if (isFrozen && !checkInterfaceCaller()) {
            return;
        }
        if (TextUtils.isEmpty(packageName)) {
            VSlog.e(TAG, "packageName is empty!");
            return;
        }
        if (desUid > 0) {
            uid = desUid;
        } else {
            long token = Binder.clearCallingIdentity();
            try {
                uid = AppGlobals.getPackageManager().getPackageUid(packageName, BufferUsage.CAMERA_OUTPUT, ActivityManager.getCurrentUser());
            } catch (Exception e) {
                uid = -1;
            } catch (Throwable th) {
                Binder.restoreCallingIdentity(token);
                throw th;
            }
            Binder.restoreCallingIdentity(token);
        }
        int callingPid = Binder.getCallingPid();
        if (callingPid > 0 && (procInfo = AppManager.getInstance().getProcessInfo(callingPid)) != null) {
            String callingPkg = procInfo.mPkgName;
            VSlog.i(TAG, "request " + (isFrozen ? "freeze " : "unfreeze ") + "pkgName[" + packageName + "], uid[" + uid + "] from " + callingPkg + ", resFlags = " + resFlags);
            if (isFrozen) {
                if (this.mPemFreezerHandle.isPackageByLongFrozen(uid, packageName)) {
                    VSlog.i(TAG, "return for has frozen packageName" + packageName + " uid " + uid);
                    return;
                }
                if (uid == 1000) {
                    VSlog.i(TAG, "request to freeze system app: " + packageName + " from " + callingPkg);
                    return;
                }
                if (SystemState.getInstance().isCurrentInputMethod(packageName) || SystemState.getInstance().isWallpaperService(packageName)) {
                    VSlog.i(TAG, "request to freeze input or wallpaper app: " + packageName + " from " + callingPkg);
                    return;
                }
                if ("com.vivo.pem".equals(callingPkg)) {
                    this.mPemFreezerHandle.freezeWithFlag(uid, packageName, resFlags);
                    return;
                } else if ("com.vivo.sps".equals(callingPkg) || PKG_ABE.equals(callingPkg)) {
                    this.mRmsFreezerHandle.freeze(uid, packageName);
                    return;
                } else {
                    this.mTestFreezerHandle.freeze(uid, packageName);
                    return;
                }
            }
            ProcessRecord proc = procInfo.mParent;
            boolean hasPermission = (checkInterfaceCaller() || (proc != null && proc.isSystemApp)) && !TextUtils.isEmpty(callingPkg);
            if (hasPermission) {
                if (!this.mPemFreezerHandle.isPackageFrozen(uid, packageName)) {
                    FrozenQuicker.getInstance().keepFreezeAwayFor(packageName, uid, 32);
                } else {
                    doUnfreezeBySupervisor(packageName, uid, -1, callingPkg + " called");
                }
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:33:0x00bb  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean isKeepFrozenBroadcast(java.lang.Object r21, com.android.server.am.ProcessRecord r22, boolean r23, java.lang.String r24) {
        /*
            Method dump skipped, instructions count: 436
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.FreezeStateHelperImpl.isKeepFrozenBroadcast(java.lang.Object, com.android.server.am.ProcessRecord, boolean, java.lang.String):boolean");
    }

    public boolean isKeepFrozenJob(String packageName, int uid, String reason) {
        return isKeepFrozen(packageName, uid, null, -1, 100, true, reason);
    }

    public boolean isKeepFrozen(IApplicationThread caller, String packageName, int userId, int type, String reason) throws Throwable {
        int uid = -1;
        long token = Binder.clearCallingIdentity();
        try {
        } catch (Exception e) {
            e = e;
        } catch (Throwable th) {
            th = th;
            Binder.restoreCallingIdentity(token);
            throw th;
        }
        try {
            try {
                uid = AppGlobals.getPackageManager().getPackageUid(packageName, BufferUsage.CAMERA_OUTPUT, userId);
            } catch (Throwable th2) {
                th = th2;
                Binder.restoreCallingIdentity(token);
                throw th;
            }
        } catch (Exception e2) {
            e = e2;
            e.printStackTrace();
            Binder.restoreCallingIdentity(token);
            return isKeepFrozen(packageName, uid, null, -1, type, false, reason);
        }
        Binder.restoreCallingIdentity(token);
        return isKeepFrozen(packageName, uid, null, -1, type, false, reason);
    }

    public boolean isKeepFrozen(ActivityRecord r, WindowProcessController callerApp, boolean forceUnfreeze, String reason) {
        if (r != null) {
            try {
                if (r.info != null && r.info.packageName != null && callerApp != null && callerApp.mInfo != null && callerApp.mInfo.packageName != null) {
                    int uid = (r.app == null || r.app.mInfo == null) ? -1 : r.app.mInfo.uid;
                    return isKeepFrozen(r.info.packageName, uid, callerApp.mInfo.packageName, callerApp.mUid, 100, forceUnfreeze, reason);
                }
                return false;
            } catch (Exception e) {
                VLog.w(TAG, "Exception: " + e);
                return false;
            }
        }
        return false;
    }

    public void isKeepFrozen(int pid, boolean forceUnfreeze, String reason) {
        ProcessInfo app = AppManager.getInstance().getProcessInfo(pid);
        ProcessRecord proc = app != null ? app.mParent : null;
        ApplicationInfo info = proc != null ? proc.info : null;
        if (info != null) {
            isKeepFrozen(info.packageName, info.uid, null, -1, 100, forceUnfreeze, reason);
        }
    }

    public void registerObserver(RemoteCallbackList<IUserSwitchObserver> userSwitchObservers, IUserSwitchObserver observer, int pid) {
        if (userSwitchObservers == null || observer == null) {
            return;
        }
        userSwitchObservers.register(observer, Integer.valueOf(pid));
    }

    public boolean isKeepFrozen(String packageName, int uid, String callerPackage, int callerUid, int type, boolean forceUnfreeze, String reason) {
        if (!checkSystem() || TextUtils.isEmpty(packageName)) {
            return false;
        }
        if (uid == -1) {
            long token = Binder.clearCallingIdentity();
            try {
                try {
                    uid = AppGlobals.getPackageManager().getPackageUid(packageName, BufferUsage.CAMERA_OUTPUT, ActivityManager.getCurrentUser());
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }
        if (!this.mFreezeStateSupervisor.isFrozenPackage(packageName, uid)) {
            return false;
        }
        if (callerUid == 1000 && "com.vivo.ai.gptagent".equals(callerPackage)) {
            VSlog.w(TAG, "force unfreeze " + packageName + " for gpt agent");
            forceUnfreeze = true;
        }
        try {
            if (forceUnfreeze) {
                VSlog.d(TAG, "Force unfreeze Package: " + packageName + " for " + reason);
                doUnfreezeBySupervisor(packageName, uid, type, reason);
                return false;
            }
            if ("com.bbk.launcher2".equals(callerPackage)) {
                VSlog.d(TAG, "widget unfreeze Package: " + packageName + " for " + reason);
                doUnfreezeBySupervisor(packageName, uid, type, reason);
                return false;
            }
            if (type == 2) {
                if (callerUid == 1000 && VivoPermissionUtils.OS_PKG.equals(callerPackage)) {
                    VSlog.d(TAG, "unfreeze " + packageName + " for " + reason + " by " + callerPackage + " " + callerUid);
                    doUnfreezeBySupervisor(packageName, uid, type, reason);
                    return false;
                }
                if (isInCallerWhiteList(callerPackage)) {
                    VSlog.d(TAG, "caller white " + callerPackage + " unfreeze Package: " + packageName + " for " + reason);
                    doUnfreezeBySupervisor(packageName, uid, type, reason);
                    return false;
                }
                if (isInBeCalledWhiteList(packageName)) {
                    VSlog.d(TAG, "becalled white unfreeze Package: " + packageName + " for " + reason);
                    doUnfreezeBySupervisor(packageName, uid, type, reason);
                    return false;
                }
            } else if (type == 3) {
                if (isSystemUI(callerPackage)) {
                    VSlog.d(TAG, "Caller white " + callerPackage + " unfreeze Package: " + packageName + " for " + reason);
                    doUnfreezeBySupervisor(packageName, uid, type, reason);
                    return false;
                }
            } else if (type == 5 && (isInAlarmAppList(packageName) || IS_OVERSEAS)) {
                VSlog.d(TAG, "Unfreeze Package: " + packageName + " for " + reason + ", app type is alarm.");
                doUnfreezeBySupervisor(packageName, uid, type, reason);
                return false;
            }
            VSlog.i(TAG, "Forbid unfreeze " + packageName + " for " + reason + " by " + callerPackage + " " + callerUid);
            return true;
        } catch (Exception e2) {
            e2.printStackTrace();
            return true;
        }
    }

    public boolean isKeepFrozen(WindowProcessController app, boolean forceUnfreeze, String reason) {
        if (app == null || app.mInfo == null || app.mInfo.packageName == null) {
            return false;
        }
        return isKeepFrozen(app.mInfo.packageName, app.mInfo.uid, null, -1, 100, forceUnfreeze, reason);
    }

    private boolean isSystemUI(String packageName) {
        return "com.android.systemui".equals(packageName) || "android.uid.systemui".equals(packageName);
    }

    public boolean isKeepFrozenProcess(ProcessRecord app, boolean forceUnfreeze, String reason) {
        if (app != null && app.info != null && app.info.packageName != null) {
            return isKeepFrozen(app.info.packageName, app.info.uid, null, -1, 100, forceUnfreeze, reason);
        }
        return false;
    }

    public boolean isKeepFrozenService(ServiceRecord r, boolean forceUnfreeze, String reason) {
        if (r != null && r.appInfo != null && r.appInfo.packageName != null) {
            boolean forceUnfreeze2 = IS_OVERSEAS || forceUnfreeze;
            try {
                if (isKeepFrozen(r.appInfo.packageName, r.appInfo.uid, null, -1, 2, forceUnfreeze2, reason)) {
                    return true;
                }
            } catch (Exception e) {
                VSlog.e(TAG, "Exception: " + e);
            }
        }
        return false;
    }

    /* JADX WARN: Removed duplicated region for block: B:25:0x003b A[Catch: Exception -> 0x0053, TRY_LEAVE, TryCatch #6 {Exception -> 0x0053, blocks: (B:23:0x0037, B:25:0x003b), top: B:80:0x0037 }] */
    /* JADX WARN: Removed duplicated region for block: B:31:0x004e  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean isKeepFrozenStartingService(com.android.server.am.ServiceRecord r20, android.content.Intent r21, com.android.server.am.ProcessRecord r22, java.lang.String r23, int r24, boolean r25, java.lang.String r26) {
        /*
            Method dump skipped, instructions count: 287
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.FreezeStateHelperImpl.isKeepFrozenStartingService(com.android.server.am.ServiceRecord, android.content.Intent, com.android.server.am.ProcessRecord, java.lang.String, int, boolean, java.lang.String):boolean");
    }

    /* JADX WARN: Removed duplicated region for block: B:31:0x004e A[Catch: Exception -> 0x0015, TryCatch #0 {Exception -> 0x0015, blocks: (B:4:0x000c, B:6:0x0010, B:12:0x001c, B:18:0x0028, B:27:0x0044, B:29:0x0048, B:31:0x004e, B:33:0x0055, B:36:0x0063, B:38:0x006b, B:42:0x0093, B:44:0x00a1, B:46:0x00ca, B:50:0x00d4, B:57:0x00e2, B:22:0x0034), top: B:63:0x000c }] */
    /* JADX WARN: Removed duplicated region for block: B:32:0x0054  */
    /* JADX WARN: Removed duplicated region for block: B:45:0x00c8  */
    /* JADX WARN: Removed duplicated region for block: B:48:0x00d1  */
    /* JADX WARN: Removed duplicated region for block: B:49:0x00d3  */
    /* JADX WARN: Removed duplicated region for block: B:56:0x00e1  */
    /* JADX WARN: Removed duplicated region for block: B:59:0x00f1 A[RETURN] */
    /* JADX WARN: Removed duplicated region for block: B:9:0x0018  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean isKeepFrozenProvider(com.android.server.am.ContentProviderRecord r20, com.android.server.am.ProcessRecord r21, int r22) {
        /*
            Method dump skipped, instructions count: 267
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.FreezeStateHelperImpl.isKeepFrozenProvider(com.android.server.am.ContentProviderRecord, com.android.server.am.ProcessRecord, int):boolean");
    }

    public boolean isKeepFrozenProvider(ContentProviderHolder holder, int callingUid, int userId) {
        if (holder != null && holder.info != null && holder.info.packageName != null) {
            int uid = -1;
            try {
                uid = AppGlobals.getPackageManager().getPackageUid(holder.info.packageName, BufferUsage.CAMERA_OUTPUT, userId);
            } catch (Exception e) {
                e.printStackTrace();
            }
            if (isKeepFrozen(holder.info.packageName, uid, null, callingUid, 4, true, "get provider type")) {
                VLog.d(TAG, "get content provider type is intercepted by vivo frozen");
                return true;
            }
            return false;
        }
        return false;
    }

    public void iskeepFrozenMediaSeesion(String sessionPackageName, int uid, KeyEvent keyEvent) {
        if (keyEvent != null) {
            int keyCode = keyEvent.getKeyCode();
            if (sessionPackageName != null) {
                if (keyCode == 79 || keyCode == 126 || keyCode == 88 || keyCode == 87 || keyCode == 91 || keyCode == 164 || keyCode == 85) {
                    if (!this.mFreezeStateSupervisor.isFrozenPackage(sessionPackageName, uid)) {
                        VSlog.i(TAG, "MediaSeesion: " + sessionPackageName + " is not frozen, keyCode = " + keyCode);
                        FrozenQuicker.getInstance().keepFreezeAwayFor(sessionPackageName, uid, 7);
                    } else {
                        isKeepFrozen(sessionPackageName, uid, null, -1, 100, true, FrozenUtils.UNFREEZE_REASON_MEDIA_KEYCODE_CONTROL);
                    }
                }
            }
        }
    }

    public boolean isKeepFrozen(ActivityRecord r, boolean forceUnfreeze, String reason) {
        if (!this.mAms.mWindowManager.mPowerManager.isInteractive() || r == null) {
            return false;
        }
        int uid = (r.app == null || r.app.mInfo == null) ? -1 : r.app.mInfo.uid;
        return isKeepFrozen(r.packageName, uid, null, -1, 100, forceUnfreeze, reason);
    }

    public boolean setBeCalledWhiteList(List<String> pkgNames) {
        if (!checkSystem() || !checkInterfaceCaller() || pkgNames == null || pkgNames.size() == 0) {
            return false;
        }
        synchronized (this.mBeCalledWhiteList) {
            this.mBeCalledWhiteList.clear();
            this.mBeCalledWhiteList.addAll(pkgNames);
        }
        return true;
    }

    public boolean shutDown(int timeout) {
        if (timeout == 0) {
            unfrozenAllPackages();
            return true;
        }
        return false;
    }

    public void setVmrEnable(boolean enable) {
    }

    public void isKeepFrozenObject(Object cookie) {
        if (cookie instanceof Integer) {
            int pid = ((Integer) cookie).intValue();
            ProcessInfo app = AppManager.getInstance().getProcessInfo(pid);
            ProcessRecord proc = app != null ? app.mParent : null;
            ApplicationInfo info = proc != null ? proc.info : null;
            if (info != null) {
                isKeepFrozen(info.packageName, info.uid, null, -1, 100, true, "bluetooth state change");
            }
        }
    }

    public boolean isFrozenPackageSync(SyncOperation op) {
        if (op != null && op.owningPackage != null) {
            return this.mFreezeStateSupervisor.isFrozenPackage(op.owningPackage, op.owningUid);
        }
        return false;
    }

    public void setFrozenEnable(boolean frozenEnable) {
        this.mEnableFunction = frozenEnable;
    }

    public boolean isFrozenPackage(String packageName, int uid) {
        if (uid == -1) {
            long token = Binder.clearCallingIdentity();
            try {
                try {
                    uid = AppGlobals.getPackageManager().getPackageUid(packageName, BufferUsage.CAMERA_OUTPUT, ActivityManager.getCurrentUser());
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }
        return this.mFreezeStateSupervisor.isFrozenPackage(packageName, uid);
    }

    public boolean isFrozenPackageByLong(String packageName, int uid) {
        if (uid <= 0) {
            long token = Binder.clearCallingIdentity();
            try {
                try {
                    uid = AppGlobals.getPackageManager().getPackageUid(packageName, BufferUsage.CAMERA_OUTPUT, ActivityManager.getCurrentUser());
                } catch (Exception e) {
                    VSlog.e(TAG, "isFrozenPackageByLong happened exception : " + e);
                }
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }
        return FreezerManager.getInstance().isPackageByLongFrozen(uid, packageName);
    }

    public boolean isFrozenPackageObject(Object cookie) {
        if (cookie == null) {
            return false;
        }
        try {
            Integer callingPid = (Integer) cookie;
            if (callingPid.intValue() > 0) {
                if (this.mFreezeStateSupervisor.isFrozenProcess(callingPid.intValue())) {
                    return true;
                }
            }
        } catch (Exception e) {
        }
        return false;
    }

    public boolean isFrozenProcess(ProcessRecord app, PrintWriter pw) {
        if (app != null && app.isFrozen()) {
            if (pw != null) {
                pw.println("\n** this package: " + app.processName + " has been frozen **");
                return true;
            }
            return true;
        }
        return false;
    }

    public boolean isFrozenProcess(WindowProcessController app, PrintWriter pw) {
        if (app != null && app.isFrozen()) {
            if (pw != null) {
                pw.println("\n** this package: " + app.mInfo.packageName + " has been frozen **");
                return true;
            }
            return true;
        }
        return false;
    }

    private boolean isInBeCalledWhiteList(String packageName) {
        boolean zContains;
        if (TextUtils.isEmpty(packageName)) {
            return false;
        }
        synchronized (this.mBeCalledWhiteList) {
            zContains = this.mBeCalledWhiteList.contains(packageName);
        }
        return zContains;
    }

    public boolean setCallerWhiteList(List<String> pkgNames) {
        if (!checkSystem() || !checkInterfaceCaller() || pkgNames == null || pkgNames.size() == 0) {
            return false;
        }
        synchronized (this.mCallerWhiteList) {
            this.mCallerWhiteList.clear();
            this.mCallerWhiteList.addAll(pkgNames);
        }
        return true;
    }

    private boolean isInCallerWhiteList(String packageName) {
        boolean z;
        if (TextUtils.isEmpty(packageName)) {
            return false;
        }
        synchronized (this.mCallerWhiteList) {
            z = this.mCallerWhiteList.contains(packageName) || isSystemUI(packageName) || "com.google.android.wearable.app.cn".equals(packageName);
        }
        return z;
    }

    private void setServiceUnFreezeDelayTime(String packageName, int uid, String callerPackageName, Intent intent) {
        boolean isInCallerWhiteList;
        if (TextUtils.isEmpty(packageName) || TextUtils.isEmpty(callerPackageName)) {
            return;
        }
        synchronized (this.mCallerWhiteList) {
            isInCallerWhiteList = this.mCallerWhiteList.contains(callerPackageName);
        }
        if (isInCallerWhiteList && intent != null) {
            ProcessInfo info = AppManager.getInstance().getProcessInfo(uid, packageName);
            int delayTime = intent.getIntExtra("vpush_wakeup", 0);
            if (info != null && info.mRecord != null) {
                VSlog.e(TAG, "setServiceUnFreezeDelayTime: delayTime = " + delayTime + " pkgName = " + info.mProcName);
                info.mRecord.unfreezeDelayTime = delayTime;
            }
        }
    }

    public boolean setInterfaceWhiteList(List<String> pkgNames) {
        if (!checkSystem() || !checkInterfaceCaller() || pkgNames == null || pkgNames.size() == 0) {
            return false;
        }
        synchronized (this.mInterfaceWhiteList) {
            this.mInterfaceWhiteList.addAll(pkgNames);
        }
        return true;
    }

    public void reportAppExitInfo(String tag, int pid, int uid, Integer status) {
        this.mFreezeStateSupervisor.reportAppExitInfo(tag, pid, uid, status);
    }

    private boolean checkInterfaceCaller() {
        return Binder.getCallingUid() == 1000;
    }

    public boolean isInAlarmAppList(String pkgName) {
        if (TextUtils.isEmpty(pkgName)) {
            return false;
        }
        return FrozenConfig.getInstance().isInConfigList(FrozenConfig.PACKAGE_LIST_TYPE_ALARM_APP, pkgName);
    }

    public boolean isInJobAppList(String pkgName) {
        if (TextUtils.isEmpty(pkgName)) {
            return false;
        }
        return FrozenConfig.getInstance().isInConfigList(FrozenConfig.PACKAGE_LIST_TYPE_JOB_APP, pkgName);
    }

    public void unfrozenAllPackages() {
        if (!this.mSystemReady) {
            return;
        }
        FreezeStateSupervisor.getInstance().thawAllPackages();
    }

    public void doUnfreezeBySupervisor(String packageName, int uid, int reasonCode, String reason) {
        FreezeStateSupervisor.getInstance().thawFromVFPS(packageName, uid, reasonCode, reason);
    }

    public void skipBroadcastForFrozenPackage(String packageName, int uid) {
        if (TextUtils.isEmpty(packageName)) {
            return;
        }
        ActivityManagerService activityManagerService = this.mAms;
        ActivityManagerService.boostPriorityForLockedSection();
        synchronized (activityManagerService) {
            try {
                UidRecord uidRecord = this.mAms.mProcessList.getUidRecordLOSP(uid);
                if (uidRecord != null && uidRecord.mProcRecords != null) {
                    Iterator it = uidRecord.mProcRecords.iterator();
                    while (it.hasNext()) {
                        ProcessRecord proc = (ProcessRecord) it.next();
                        if (proc != null && proc.info != null && packageName.equals(proc.info.packageName)) {
                            this.mAms.mHandler.removeMessages(12, proc);
                            QoSInjectorImpl.getInstance().notifyExecService(proc.getPid(), false, proc, false);
                        }
                    }
                }
            } catch (Throwable th) {
                ActivityManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        ActivityManagerService.resetPriorityAfterLockedSection();
    }

    public boolean checkAllProcessesFrozenForUid(int uid) {
        ActivityManagerService activityManagerService = this.mAms;
        ActivityManagerService.boostPriorityForLockedSection();
        synchronized (activityManagerService) {
            try {
                UidRecord uidRecord = this.mAms.mProcessList.getUidRecordLOSP(uid);
                ArraySet<ProcessRecord> procRecords = uidRecord != null ? uidRecord.mProcRecords : null;
                if (procRecords != null) {
                    Iterator<ProcessRecord> it = procRecords.iterator();
                    while (it.hasNext()) {
                        ProcessRecord proc = it.next();
                        if (proc != null && !proc.isFrozen()) {
                            VSlog.i(TAG, "checkAllProcessesFrozenForUid: [" + proc.processName + ", " + proc.mPid + ", " + uid + "] is not frozen.");
                            ActivityManagerService.resetPriorityAfterLockedSection();
                            return false;
                        }
                    }
                }
                ActivityManagerService.resetPriorityAfterLockedSection();
                return true;
            } catch (Throwable th) {
                ActivityManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public void reportUnfreezeAppToBinderProxy(int[] thawPids) {
        if (thawPids != null && thawPids.length > 0) {
            ArrayList<ProcessRecord> apps = new ArrayList<>();
            for (int pid : thawPids) {
                ProcessInfo info = AppManager.getInstance().getProcessInfo(pid);
                ProcessRecord app = info != null ? info.mParent : null;
                if (app != null) {
                    apps.add(app);
                }
            }
            if (!apps.isEmpty()) {
                VivoBinderProxy.getInstance().reportUnfreezeApp(apps);
            }
        }
    }

    private PackageManagerInternal getPackageManagerInternal() {
        if (this.mPackageManagerInt == null) {
            this.mPackageManagerInt = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
        }
        return this.mPackageManagerInt;
    }

    public void forceStopPackage(String packageName, int userId, String reason) {
        if (this.mAms != null) {
            this.mAms.forceStopPackageWithMode(packageName, userId, 1);
        }
    }

    public void forceStopPackage(String processName, int uid) {
        if (this.mAms != null) {
            VSlog.i(TAG, "FrozenIm kill process: [" + processName + "+ , " + uid + "]");
            this.mAms.killApplicationProcess(processName, uid);
        }
    }

    public void forceStopPackageAndRemoveTask(String packageName, int userId, String reason) {
        boolean isInRecentTask = false;
        if (this.mAms != null) {
            ActivityManagerService activityManagerService = this.mAms;
            ActivityManagerService.boostPriorityForLockedSection();
            synchronized (activityManagerService) {
                try {
                    List<ActivityManager.RecentTaskInfo> recentTasks = this.mAms.getRecentTasks(100, 1, userId).getList();
                    if (recentTasks != null) {
                        Iterator<ActivityManager.RecentTaskInfo> it = recentTasks.iterator();
                        while (true) {
                            if (!it.hasNext()) {
                                break;
                            }
                            ActivityManager.RecentTaskInfo recentTaskInfo = it.next();
                            if (recentTaskInfo.realActivity != null && packageName.equals(recentTaskInfo.realActivity.getPackageName())) {
                                boolean removeResult = this.mAms.removeTask(recentTaskInfo.persistentId);
                                VSlog.i(TAG, "handleSupperPowerStateChange removeResult: [" + packageName + "+ , " + removeResult + "]");
                                this.mAms.forceStopPackage(packageName, userId, 0, reason);
                                isInRecentTask = true;
                                break;
                            }
                        }
                    }
                } catch (Throwable th) {
                    ActivityManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            ActivityManagerService.resetPriorityAfterLockedSection();
            if (!isInRecentTask) {
                this.mAms.forceStopPackage(packageName, userId, 0, reason);
            }
        }
    }

    public static void writeEvent(boolean frozen, int userId, int uid, String pkgName, String reason) {
        if (frozen) {
            EventLogTags.writeAmAppFrozen(userId, uid, pkgName, reason);
        } else {
            EventLogTags.writeAmAppUnfrozen(userId, uid, pkgName, reason);
        }
    }

    public Map<Integer, String> getForegroundApp() {
        return this.mAms.getForegroundApp();
    }

    public boolean isCtsPackage(String pkgName) {
        return VivoFirewall.getInstance(this.mContext).isCtsPackage(pkgName);
    }

    public void dumpMsg(int pid) {
        FreezeStateSupervisor.getInstance().dumpMsg(pid);
    }

    public void unfreezeBinder(ProcessRecord app, int reason) {
        if (this.mAms != null) {
            this.mAms.mOomAdjuster.mCachedAppOptimizer.forceUnfreezeTemporarily(app, reason);
        }
    }

    public boolean unFrozenByBroadcast(Object bro, ProcessRecord app, String reason) {
        BroadcastRecord br = null;
        if (bro instanceof BroadcastRecord) {
            br = (BroadcastRecord) bro;
        }
        if (br == null) {
            return false;
        }
        String packageName = (app == null || app.info == null) ? null : app.info.packageName;
        String action = br.intent.getAction();
        int uid = app.uid;
        if (TextUtils.isEmpty(packageName) || TextUtils.isEmpty(action) || !checkSystem() || !FrozenConfig.getInstance().isInUnfrozenInitiativeBroadcastList(br.callerPackage, packageName, action, app)) {
            return false;
        }
        VSlog.d(TAG, "white list broadcast[" + action + "] to frozen app[" + app.processName + ", " + uid + ", " + app.getPid() + "].");
        if (uid == -1) {
            long token = Binder.clearCallingIdentity();
            try {
                try {
                    uid = AppGlobals.getPackageManager().getPackageUid(packageName, BufferUsage.CAMERA_OUTPUT, ActivityManager.getCurrentUser());
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }
        if (!this.mFreezeStateSupervisor.isFrozenPackage(packageName, uid)) {
            return true;
        }
        VSlog.d(TAG, "Force unfreeze Package: " + packageName + " for " + reason);
        doUnfreezeBySupervisor(packageName, uid, 3, reason);
        return true;
    }

    public void isKeepFrozenInput(String reason) {
        isKeepFrozen(SystemState.getInstance().getInputMethod(), -1, VivoPermissionUtils.OS_PKG, 1000, 100, true, reason);
    }

    public void freezeAppByAosp(ProcessRecord app, long delayTime) {
        if (this.mAms != null) {
            this.mAms.mOomAdjuster.mCachedAppOptimizer.freezeAppByVivoFrozen(app, delayTime);
        }
    }
}
