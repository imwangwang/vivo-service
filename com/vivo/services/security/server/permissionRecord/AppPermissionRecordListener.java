package com.vivo.services.security.server.permissionRecord;

import android.app.AppOpsManager;
import android.app.AppOpsManagerInternal;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Binder;
import android.os.FtBuild;
import android.os.Handler;
import android.os.UserHandle;
import com.android.internal.util.function.pooled.PooledLambda;
import com.android.server.LocalServices;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.vivo.services.security.client.permissionRecord.PermissionRecordInfo;
import com.vivo.services.security.server.VivoPermissionService;
import com.vivo.services.security.server.VivoPermissionWhitelist;
import com.vivo.services.security.server.permissionRecord.database.PermissionRecordDataBaseOperation;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/* loaded from: classes.dex */
public class AppPermissionRecordListener implements AppOpsManager.OnOpNotedInternalListener, AppOpsManager.OnOpStartedListener {
    private static final int OP_AUTO_START = 202;
    private static final int OP_VISIT_LAN = 201;
    public static final HashMap<Integer, Integer> sOpRecordMap;
    public static final HashMap<Integer, Integer> sOpRecordOverseasMap;
    private AppOpsManagerInternal mAppOpsManagerInternal;
    private Context mContext;
    private Handler mHandler;
    private HashMap<Integer, Integer> mOpRecordMap;
    private PermissionRecordDataBaseOperation mOperation;
    private PackageManager mPackageManager;
    private PackageOpInfoPool mPackageOpInfoPool;
    private VivoPermissionService mVPS;
    private static final boolean sOverseas = FtBuild.isOverSeas();
    private static final List<Integer> RESTRICTED_RECORD_OPS = new ArrayList();
    private boolean mRecordSystemApp = true;
    private Object mLock = new Object();
    private final Set<PackageOpInfo> mIsPackageSyncsScheduled = ConcurrentHashMap.newKeySet();
    private final ConcurrentHashMap<String, Boolean> systemAppCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ConcurrentHashMap<Integer, Integer>> mPackageOpsMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<PackageOpInfo, Long> mSingleUploadTimeMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<PackageOpInfo, Integer> mPackageOpTimesMap = new ConcurrentHashMap<>();

    static {
        RESTRICTED_RECORD_OPS.add(2);
        RESTRICTED_RECORD_OPS.add(0);
        RESTRICTED_RECORD_OPS.add(1);
        RESTRICTED_RECORD_OPS.add(77);
        RESTRICTED_RECORD_OPS.add(111);
        RESTRICTED_RECORD_OPS.add(114);
        RESTRICTED_RECORD_OPS.add(112);
        RESTRICTED_RECORD_OPS.add(116);
        RESTRICTED_RECORD_OPS.add(79);
        sOpRecordMap = new HashMap<>();
        sOpRecordMap.put(2, 12);
        sOpRecordMap.put(0, 12);
        sOpRecordMap.put(1, 12);
        sOpRecordMap.put(42, 12);
        sOpRecordMap.put(10001, 12);
        sOpRecordMap.put(27, 16);
        sOpRecordMap.put(26, 14);
        sOpRecordMap.put(50, 25);
        sOpRecordMap.put(62, 32);
        sOpRecordMap.put(4, 8);
        sOpRecordMap.put(5, 9);
        sOpRecordMap.put(6, 10);
        sOpRecordMap.put(7, 11);
        sOpRecordMap.put(8, 26);
        sOpRecordMap.put(9, 27);
        sOpRecordMap.put(13, 2);
        sOpRecordMap.put(14, 4);
        sOpRecordMap.put(15, 5);
        sOpRecordMap.put(20, 0);
        sOpRecordMap.put(51, 13);
        sOpRecordMap.put(16, 4);
        sOpRecordMap.put(18, 4);
        sOpRecordMap.put(85, 40);
        sOpRecordMap.put(81, 39);
        sOpRecordMap.put(83, 41);
        sOpRecordMap.put(201, 36);
        sOpRecordMap.put(30, 33);
        sOpRecordMap.put(29, 34);
        sOpRecordMap.put(77, 38);
        sOpRecordMap.put(111, 38);
        sOpRecordMap.put(114, 38);
        sOpRecordMap.put(112, 38);
        sOpRecordMap.put(116, 38);
        sOpRecordMap.put(Integer.valueOf(OP_AUTO_START), 43);
        sOpRecordMap.put(79, 31);
        sOpRecordMap.put(56, 35);
        sOpRecordOverseasMap = new HashMap<>();
        sOpRecordOverseasMap.put(2, 12);
        sOpRecordOverseasMap.put(0, 12);
        sOpRecordOverseasMap.put(1, 12);
        sOpRecordOverseasMap.put(42, 12);
        sOpRecordOverseasMap.put(27, 16);
        sOpRecordOverseasMap.put(26, 14);
        sOpRecordOverseasMap.put(62, 32);
        sOpRecordOverseasMap.put(4, 8);
        sOpRecordOverseasMap.put(5, 9);
        sOpRecordOverseasMap.put(6, 10);
        sOpRecordOverseasMap.put(7, 11);
        sOpRecordOverseasMap.put(8, 26);
        sOpRecordOverseasMap.put(9, 27);
        sOpRecordOverseasMap.put(13, 2);
        sOpRecordOverseasMap.put(14, 4);
        sOpRecordOverseasMap.put(15, 5);
        sOpRecordOverseasMap.put(20, 0);
        sOpRecordOverseasMap.put(51, 13);
        sOpRecordOverseasMap.put(16, 4);
        sOpRecordOverseasMap.put(18, 4);
        sOpRecordOverseasMap.put(59, 22);
        sOpRecordOverseasMap.put(60, 22);
        sOpRecordOverseasMap.put(85, 40);
        sOpRecordOverseasMap.put(81, 39);
        sOpRecordOverseasMap.put(83, 41);
        sOpRecordOverseasMap.put(77, 38);
        sOpRecordOverseasMap.put(111, 38);
        sOpRecordOverseasMap.put(114, 38);
        sOpRecordOverseasMap.put(112, 38);
        sOpRecordOverseasMap.put(116, 38);
        sOpRecordOverseasMap.put(79, 31);
        sOpRecordOverseasMap.put(56, 35);
        sOpRecordOverseasMap.put(126, 49);
    }

    public AppPermissionRecordListener(Context context, Handler handler, VivoPermissionService vps) {
        this.mVPS = null;
        this.mPackageManager = null;
        this.mAppOpsManagerInternal = null;
        this.mPackageOpInfoPool = null;
        this.mOpRecordMap = null;
        this.mContext = context;
        this.mHandler = handler;
        this.mVPS = vps;
        this.mOperation = PermissionRecordDataBaseOperation.getInstance(this.mContext, handler);
        this.mPackageManager = this.mContext.getPackageManager();
        this.mAppOpsManagerInternal = (AppOpsManagerInternal) LocalServices.getService(AppOpsManagerInternal.class);
        this.mPackageOpInfoPool = PackageOpInfoPool.getInstance();
        if (sOverseas) {
            this.mOpRecordMap = sOpRecordOverseasMap;
        } else {
            this.mOpRecordMap = sOpRecordMap;
        }
    }

    public void onOpNoted(int code, int uid, String packageName, String attributionTag, int flags, int result) throws Throwable {
        int result2;
        int uidState;
        Object obj;
        if (packageName == null) {
            return;
        }
        if (!sOverseas && (isSystemApp(packageName) || UserHandle.getAppId(uid) < 10000)) {
            if (!this.mRecordSystemApp) {
                VivoPermissionService.printfQuatitiesLog("onOpStarted, op: " + code + ", package: " + packageName + " is system app");
                return;
            }
            if (UserHandle.getAppId(uid) < 10000) {
                VivoPermissionService.printfQuatitiesLog("onOpStarted, op: " + code + ", uid: " + uid + " < 10000 then return");
                return;
            }
            if ("com.google.android.gms".equals(packageName)) {
                VivoPermissionService.printfQuatitiesLog("onOpStarted, op: " + code + ", pkg: " + packageName + " then return");
                return;
            } else if (checkNeedRecordByFlag(code, uid, packageName)) {
                VivoPermissionService.printfQuatitiesLog("onOpNoted, op: " + code + ", pkg: " + packageName + "system fixed or policy fixed, then return");
                return;
            } else if (VivoPermissionWhitelist.mPermissionRecordWhitePkgs.contains(packageName)) {
                VivoPermissionService.printfQuatitiesLog("onOpNoted, op: " + code + ", pkg: " + packageName + "whitelist , then return");
                return;
            }
        }
        if (this.mVPS.isAppRecordPermissionAllow(packageName, uid)) {
            VivoPermissionService.printfQuatitiesLog("onOpNoted, op: " + code + ", pkg: " + packageName + " is denied by user application then return");
            return;
        }
        int userId = UserHandle.getUserId(uid);
        HashMap<Integer, Integer> permissionConfigMap = this.mVPS.m5753getPermissionConfig(userId);
        if (this.mOpRecordMap.get(Integer.valueOf(code)) == null) {
            VivoPermissionService.printfQuatitiesLog("onOpNoted, code: " + code + ", pkg: " + packageName + " not supported permission record then return");
            return;
        }
        if (!sOverseas && permissionConfigMap != null && permissionConfigMap.get(this.mOpRecordMap.get(Integer.valueOf(code))) != null && permissionConfigMap.get(this.mOpRecordMap.get(Integer.valueOf(code))).intValue() != 0) {
            VivoPermissionService.printfQuatitiesLog("onOpNoted, op: " + code + ", pkg: " + packageName + " is denied by user permission config then return");
            return;
        }
        if (!sOverseas && !this.mVPS.getLauncherPackages().contains(packageName)) {
            VivoPermissionService.printfQuatitiesLog("onOpNoted, op: " + code + ", pkg: " + packageName + " is denied by no launcher icon");
            return;
        }
        if (!checkRequestPermission(code, uid, packageName)) {
            VivoPermissionService.printfQuatitiesLog("onOpNoted, op: " + code + ", pkg: " + packageName + " is denied by no request permission");
            return;
        }
        if (!checkNeedRecordByReviewRequired(code, uid, packageName)) {
            result2 = result;
        } else {
            VivoPermissionService.printfInfo("onOpNoted, op: " + code + ", pkg: " + packageName + " review required, then return");
            result2 = 1;
        }
        Object obj2 = this.mLock;
        synchronized (obj2) {
            try {
            } catch (Throwable th) {
                th = th;
            }
            try {
                long time = System.currentTimeMillis();
                PackageOpInfo packageOpInfo = this.mPackageOpInfoPool.acquirePackageOpInfo(code, uid, packageName);
                if (this.mSingleUploadTimeMap.containsKey(packageOpInfo) && this.mPackageOpTimesMap.containsKey(packageOpInfo)) {
                    long value = this.mSingleUploadTimeMap.get(packageOpInfo).longValue();
                    if (time - value <= 60000) {
                        if (RESTRICTED_RECORD_OPS.contains(Integer.valueOf(code))) {
                            return;
                        }
                        int times = this.mPackageOpTimesMap.get(packageOpInfo).intValue();
                        this.mPackageOpTimesMap.put(packageOpInfo, Integer.valueOf(times + 1));
                    } else {
                        this.mSingleUploadTimeMap.put(packageOpInfo, Long.valueOf(time));
                        this.mPackageOpTimesMap.put(packageOpInfo, 1);
                    }
                } else {
                    this.mSingleUploadTimeMap.put(packageOpInfo, Long.valueOf(time));
                    this.mPackageOpTimesMap.put(packageOpInfo, 1);
                }
                if (this.mAppOpsManagerInternal == null) {
                    uidState = 0;
                } else {
                    int uidState2 = this.mAppOpsManagerInternal.getUidState(uid);
                    uidState = uidState2;
                }
                VivoPermissionService.printfQuatitiesLog("onOpNoted, code: " + code + ", uid: " + uid + ", pkg: " + packageName + ", result: " + result2 + ", time: " + time + ", value: " + this.mSingleUploadTimeMap.get(packageOpInfo) + ", times: " + this.mPackageOpTimesMap.get(packageOpInfo) + ", uidState: " + uidState);
                if (this.mIsPackageSyncsScheduled.add(packageOpInfo)) {
                    obj = obj2;
                    this.mHandler.sendMessageDelayed(PooledLambda.obtainMessage(new AppPermissionRecordListener$$ExternalSyntheticLambda0(), this, Integer.valueOf(code), Integer.valueOf(uid), packageName, Integer.valueOf(result2), Long.valueOf(time), Integer.valueOf(uidState <= 500 ? 1 : 2)), VivoNetEvolve.RETRY_INTERVAL_UNIT);
                } else {
                    obj = obj2;
                }
            } catch (Throwable th2) {
                th = th2;
                throw th;
            }
        }
    }

    public void onOpStarted(int op, int uid, String packageName, String attributionTag, int flags, int result) throws Throwable {
        int result2;
        int uidState;
        Object obj;
        if (packageName == null) {
            return;
        }
        if (!sOverseas && (isSystemApp(packageName) || UserHandle.getAppId(uid) < 10000)) {
            if (!this.mRecordSystemApp) {
                VivoPermissionService.printfQuatitiesLog("onOpStarted, op: " + AppOpsManager.getOpStrs()[op] + ", package: " + packageName + " is system app");
                return;
            }
            if (UserHandle.getAppId(uid) < 10000) {
                VivoPermissionService.printfQuatitiesLog("onOpStarted, op: " + AppOpsManager.getOpStrs()[op] + ", uid: " + uid + " < 10000 then return");
                return;
            }
            if ("com.google.android.gms".equals(packageName)) {
                VivoPermissionService.printfQuatitiesLog("onOpStarted, op: " + AppOpsManager.getOpStrs()[op] + ", pkg: " + packageName + " then return");
                return;
            } else if (checkNeedRecordByFlag(op, uid, packageName)) {
                VivoPermissionService.printfQuatitiesLog("onOpStarted, op: " + AppOpsManager.getOpStrs()[op] + ", pkg: " + packageName + "system fixed or policy fixed, then return");
                return;
            } else if (VivoPermissionWhitelist.mPermissionRecordWhitePkgs.contains(packageName)) {
                VivoPermissionService.printfQuatitiesLog("onOpStarted, op: " + op + ", pkg: " + packageName + "whitelist , then return");
                return;
            }
        }
        if (this.mVPS.isAppRecordPermissionAllow(packageName, uid)) {
            VivoPermissionService.printfQuatitiesLog("onOpStarted, op: " + op + ", pkg: " + packageName + " is denied by user then return");
            return;
        }
        int userId = UserHandle.getUserId(uid);
        HashMap<Integer, Integer> permissionConfigMap = this.mVPS.m5753getPermissionConfig(userId);
        if (this.mOpRecordMap.get(Integer.valueOf(op)) == null) {
            VivoPermissionService.printfQuatitiesLog("onOpStarted, op: " + op + ", pkg: " + packageName + " not supported permission record then return");
            return;
        }
        if (!sOverseas && permissionConfigMap != null && permissionConfigMap.get(this.mOpRecordMap.get(Integer.valueOf(op))) != null && permissionConfigMap.get(this.mOpRecordMap.get(Integer.valueOf(op))).intValue() != 0) {
            VivoPermissionService.printfQuatitiesLog("onOpStarted, op: " + op + ", pkg: " + packageName + " is denied by user permission config then return");
            return;
        }
        if (!sOverseas && !this.mVPS.getLauncherPackages().contains(packageName)) {
            VivoPermissionService.printfQuatitiesLog("onOpStarted, op: " + op + ", pkg: " + packageName + " is denied by no launcher icon");
            return;
        }
        if (!checkRequestPermission(op, uid, packageName)) {
            VivoPermissionService.printfQuatitiesLog("onOpStarted, op: " + op + ", pkg: " + packageName + " is denied by no request permission");
            return;
        }
        if (!checkNeedRecordByReviewRequired(op, uid, packageName)) {
            result2 = result;
        } else {
            VivoPermissionService.printfInfo("onOpNoted, op: " + op + ", pkg: " + packageName + " review required, then return");
            result2 = 1;
        }
        Object obj2 = this.mLock;
        synchronized (obj2) {
            try {
            } catch (Throwable th) {
                th = th;
            }
            try {
                long time = System.currentTimeMillis();
                PackageOpInfo packageOpInfo = this.mPackageOpInfoPool.acquirePackageOpInfo(op, uid, packageName);
                if (this.mSingleUploadTimeMap.containsKey(packageOpInfo) && this.mPackageOpTimesMap.containsKey(packageOpInfo)) {
                    long value = this.mSingleUploadTimeMap.get(packageOpInfo).longValue();
                    if (time - value <= 60000) {
                        if (RESTRICTED_RECORD_OPS.contains(Integer.valueOf(op))) {
                            return;
                        }
                        int times = this.mPackageOpTimesMap.get(packageOpInfo).intValue();
                        this.mPackageOpTimesMap.put(packageOpInfo, Integer.valueOf(times + 1));
                    } else {
                        this.mSingleUploadTimeMap.put(packageOpInfo, Long.valueOf(time));
                        this.mPackageOpTimesMap.put(packageOpInfo, 1);
                    }
                } else {
                    this.mSingleUploadTimeMap.put(packageOpInfo, Long.valueOf(time));
                    this.mPackageOpTimesMap.put(packageOpInfo, 1);
                }
                if (this.mAppOpsManagerInternal == null) {
                    uidState = 0;
                } else {
                    int uidState2 = this.mAppOpsManagerInternal.getUidState(uid);
                    uidState = uidState2;
                }
                VivoPermissionService.printfQuatitiesLog("onOpStarted, code: " + AppOpsManager.getOpStrs()[op] + ", uid: " + uid + ", pkg: " + packageName + ", result: " + result2 + ", time: " + time + ", value: " + this.mSingleUploadTimeMap.get(packageOpInfo) + ", times: " + this.mPackageOpTimesMap.get(packageOpInfo) + ", uidState: " + uidState);
                if (this.mIsPackageSyncsScheduled.add(packageOpInfo)) {
                    obj = obj2;
                    this.mHandler.sendMessageDelayed(PooledLambda.obtainMessage(new AppPermissionRecordListener$$ExternalSyntheticLambda0(), this, Integer.valueOf(op), Integer.valueOf(uid), packageName, Integer.valueOf(result2), Long.valueOf(time), Integer.valueOf(uidState <= 500 ? 1 : 2)), VivoNetEvolve.RETRY_INTERVAL_UNIT);
                } else {
                    obj = obj2;
                }
            } catch (Throwable th2) {
                th = th2;
                throw th;
            }
        }
    }

    public List<PermissionRecordInfo> queryByUid(int uid, String pkgName, long startTime, int limit, int offset) {
        return this.mOperation.queryByUid(uid, pkgName, startTime, limit, offset);
    }

    public List<PermissionRecordInfo> queryLimit(long startTime, int limit, int offset) {
        return this.mOperation.queryLimit(startTime, limit, offset);
    }

    public List<PermissionRecordInfo> queryByOps(int[] ops, long startTime, int limit, int offset) {
        return this.mOperation.queryByOps(ops, startTime, limit, offset);
    }

    public void deletePermissionRecordForUid(int uid) {
        this.mOperation.delete(uid);
    }

    public void deleteForOldData() {
        this.mOperation.deleteForOldData();
    }

    public void deletePermissionRecordForPackageName(String packageName) {
        this.mOperation.delete(packageName);
    }

    public int countByUid(int uid, String pkgName, long startTime) {
        return this.mOperation.countByUid(uid, pkgName, startTime);
    }

    public void deleteRecord(int op, String packageName, int userId) {
        if (op == -1 && packageName == null) {
            return;
        }
        if (op == -1) {
            this.mOperation.deleteRecord(op, packageName, userId);
            return;
        }
        Iterator<Integer> it = this.mOpRecordMap.keySet().iterator();
        while (it.hasNext()) {
            int getKey = it.next().intValue();
            if (this.mOpRecordMap.get(Integer.valueOf(getKey)).intValue() == op) {
                this.mOperation.deleteRecord(getKey, packageName, userId);
            }
        }
    }

    private boolean isSystemApp(String pkgName) throws PackageManager.NameNotFoundException {
        try {
            if (this.systemAppCache.containsKey(pkgName)) {
                return this.systemAppCache.get(pkgName) != null ? this.systemAppCache.get(pkgName).booleanValue() : true;
            }
            ApplicationInfo ai = this.mContext.getPackageManager().getApplicationInfo(pkgName, 1048576);
            if (ai == null) {
                return false;
            }
            if (!ai.isSystemApp()) {
                this.systemAppCache.put(pkgName, false);
                return false;
            }
            this.systemAppCache.put(pkgName, true);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void doSave(int op, int uid, String packageName, int result, long time, int uidState) throws Throwable {
        synchronized (this.mLock) {
            try {
                try {
                    if (this.mVPS.isAppRecordPermissionAllow(packageName, uid)) {
                        return;
                    }
                    PackageOpInfo packageOpInfo = this.mPackageOpInfoPool.acquirePackageOpInfo(op, uid, packageName);
                    int times = this.mPackageOpTimesMap.get(packageOpInfo).intValue();
                    int userId = UserHandle.getUserId(uid);
                    PermissionRecordInfo info = new PermissionRecordInfo(op, result, time, uid, packageName, times, userId, uidState, this.mOpRecordMap.get(Integer.valueOf(op)).intValue(), this.mVPS.isLauncherIconApp(packageName), this.mVPS.isKeyguardLocked());
                    this.mOperation.save(info);
                    this.mPackageOpTimesMap.put(packageOpInfo, 0);
                    this.mIsPackageSyncsScheduled.remove(packageOpInfo);
                } catch (Throwable th) {
                    th = th;
                    throw th;
                }
            } catch (Throwable th2) {
                th = th2;
                throw th;
            }
        }
    }

    private boolean checkNeedRecordByFlag(int op, int uid, String packageName) {
        String permission;
        if (this.mPackageOpsMap.containsKey(packageName) && this.mPackageOpsMap.get(packageName).containsKey(Integer.valueOf(op))) {
            return ((this.mPackageOpsMap.get(packageName).get(Integer.valueOf(op)).intValue() & 16) == 0 && (this.mPackageOpsMap.get(packageName).get(Integer.valueOf(op)).intValue() & 4) == 0) ? false : true;
        }
        int userId = UserHandle.getUserId(uid);
        if (op == 10001) {
            permission = "android.permission.ACCESS_COARSE_LOCATION";
        } else {
            permission = AppOpsManager.opToPermission(op);
        }
        int permissionFlag = 0;
        long identity = Binder.clearCallingIdentity();
        if (permission != null && packageName != null) {
            try {
                if (this.mPackageManager != null) {
                    permissionFlag = this.mPackageManager.getPermissionFlags(permission, packageName, UserHandle.of(userId));
                }
            } catch (Throwable th) {
                Binder.restoreCallingIdentity(identity);
                throw th;
            }
        }
        Binder.restoreCallingIdentity(identity);
        ConcurrentHashMap<Integer, Integer> opsMap = new ConcurrentHashMap<>();
        if (this.mPackageOpsMap.containsKey(packageName)) {
            this.mPackageOpsMap.get(packageName).put(Integer.valueOf(op), Integer.valueOf(permissionFlag));
        } else {
            this.mPackageOpsMap.put(packageName, opsMap);
            this.mPackageOpsMap.get(packageName).put(Integer.valueOf(op), Integer.valueOf(permissionFlag));
        }
        return ((permissionFlag & 16) == 0 && (permissionFlag & 4) == 0) ? false : true;
    }

    private boolean checkRequestPermission(int op, int uid, String packageName) {
        int userId = UserHandle.getUserId(uid);
        PackageInfo packageInfo = getPackageInfo(packageName, userId);
        if (packageInfo == null || packageInfo.applicationInfo == null || packageInfo.requestedPermissions == null) {
            return false;
        }
        String needCheckPermission = null;
        switch (op) {
            case 2:
                needCheckPermission = "android.permission.ACCESS_COARSE_LOCATION";
                break;
            case 15:
                needCheckPermission = "android.permission.WRITE_SMS";
                break;
            case 29:
            case 30:
            case 50:
            case 126:
                return true;
            case 42:
                needCheckPermission = "android.permission.ACCESS_COARSE_LOCATION";
                break;
            case 201:
                needCheckPermission = "android.permission.INTERNET";
                break;
            case OP_AUTO_START /* 202 */:
                return getPackageInfoReceiver(packageInfo);
            case 10001:
                needCheckPermission = "android.permission.ACCESS_COARSE_LOCATION";
                break;
        }
        if (needCheckPermission != null) {
            return Arrays.asList(packageInfo.requestedPermissions).contains(needCheckPermission);
        }
        String needCheckPermission2 = AppOpsManager.opToPermission(op);
        if (needCheckPermission2 == null) {
            return false;
        }
        return Arrays.asList(packageInfo.requestedPermissions).contains(needCheckPermission2);
    }

    public PackageInfo getPackageInfo(String packageName, int userId) {
        try {
            return this.mPackageManager.getPackageInfoAsUser(packageName, 4098, userId);
        } catch (PackageManager.NameNotFoundException e) {
            VivoPermissionService.printfError("No package: " + packageName + "  error = " + e);
            return null;
        }
    }

    public boolean getPackageInfoReceiver(PackageInfo pkgInfo) {
        if (pkgInfo == null || pkgInfo.receivers == null || pkgInfo.receivers.length <= 0) {
            return false;
        }
        return true;
    }

    private boolean isNearbyDevicePermission(int code) {
        if (code == 77 || code == 111 || code == 114 || code == 112 || code == 116) {
            return true;
        }
        return false;
    }

    private boolean checkNeedRecordByReviewRequired(int op, int uid, String packageName) {
        int userId = UserHandle.getUserId(uid);
        String permission = null;
        if (op == 10001) {
            permission = "android.permission.ACCESS_COARSE_LOCATION";
        } else if (op != 201 && op != OP_AUTO_START) {
            permission = AppOpsManager.opToPermission(op);
        }
        int permissionFlag = 0;
        long identity = Binder.clearCallingIdentity();
        if (permission != null && packageName != null) {
            try {
                if (this.mPackageManager != null) {
                    permissionFlag = this.mPackageManager.getPermissionFlags(permission, packageName, UserHandle.of(userId));
                }
            } catch (Throwable th) {
                Binder.restoreCallingIdentity(identity);
                throw th;
            }
        }
        Binder.restoreCallingIdentity(identity);
        return (permissionFlag & 64) != 0;
    }
}
