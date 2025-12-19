package com.vivo.services.security.server;

import android.app.ActivityManager;
import android.app.AppOpsManager;
import android.app.AppOpsManagerInternal;
import android.app.UiModeManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PermissionInfo;
import android.database.sqlite.SQLiteException;
import android.graphics.Color;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.permission.PermissionManager;
import android.provider.Settings;
import android.util.ArraySet;
import android.util.Slog;
import android.util.SparseArray;
import com.android.internal.util.ArrayUtils;
import com.android.server.LocalServices;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.pm.UserManagerInternal;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.framework.security.VivoPermissionManager;
import com.vivo.services.security.client.VivoPermissionInfo;
import com.vivo.services.security.client.VivoPermissionType;
import com.vivo.services.security.client.permissionRecord.PermissionRecordInfo;
import com.vivo.services.security.server.SensorPrivacyRecord.db.SensorPrivacyRecordDatabase;
import com.vivo.services.security.server.db.VivoPermissionDataBase;
import com.vivo.services.security.server.permissionRecord.AppPermissionRecordListener;
import com.vivo.services.security.server.permissionRecord.database.PermissionConfigDatabase;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import vivo.app.VivoFrameworkFactory;
import vivo.app.themeicon.AbsThemeIconManager;
import vivo.app.themeicon.SystemColorWheelListener;

/* loaded from: classes.dex */
public class VivoPermissionConfig {
    public static final String ACCESS_WIFI_STATE_PERMISSION = "ACCESS_WIFI_STATE";
    private static final int AUDIO_UID = 1041;
    private static final int CAEMRA_UID = 1047;
    private static final int DEBUG_CTS_TEST = SystemProperties.getInt("persist.debug.c_test", 0);
    private static final boolean DEBUG_CTS_TEST_23;
    private static final String FLAG_JUSTSY = "2";
    private static final String FLAG_TONGCHENG = "4";
    private static final String GN_SUPPORT;
    private static final String INSTALL_PERM = "com.android.permission.GET_INSTALLED_APPS";
    public static final boolean IS_25T30_LITE;
    private static final String PLATFORM_PACKAGE_NAME = "android";
    private static final String TAG = "VPS_VPC";
    private static final ArraySet<Integer> mBlankPermissionTypeId;
    private static SparseArray<Integer> mDataBaseStates;
    private static byte[] mVPILock;
    private AppOpsManager mAppopsManager;
    private ContentResolver mContentResolver;
    private Context mContext;
    private Handler mHandler;
    private boolean mInstallPermission;
    private PackageManager mPackageManager;
    private PermissionConfigDatabase mPermissionConfigDB;
    private volatile PermissionManager mPermissionManager;
    private AppPermissionRecordListener mPermissionRecordListener;
    private SensorPrivacyRecordDatabase mSensorPrivacyDB;
    private VivoPermissionService mVPS;
    private SparseArray<SparseArray<ArrayList<VivoPermissionInfo>>> mPermissionLists = new SparseArray<>();
    private SparseArray<List<VivoPermissionInfo>> mTrustedAppLists = new SparseArray<>();
    private SparseArray<List<VivoPermissionInfo>> mMonitorAppLists = new SparseArray<>();
    private SparseArray<HashMap<String, VivoPermissionInfo>> mPermissionMaps = new SparseArray<>();
    private SparseArray<VivoPermissionDataBase> mVPDBs = new SparseArray<>();
    private SparseArray<HashMap<String, String>> mBuiltInThirdPartMaps = new SparseArray<>();
    private SparseArray<ArrayList<VivoPermissionInfo>> mRemovedAppLists = new SparseArray<>();
    private final int REMOVED_APP_LIST_MAX_NUM = 10;
    private SparseArray<ArrayList<String>> mAppWhiteLists = new SparseArray<>();
    private boolean mIsConfigFinished = false;
    private UserManagerInternal mUserManagerInternal = null;
    private AppOpsManagerInternal mAppOpsManagerInternal = null;
    private final HashMap<Integer, HashMap<Integer, Integer>> mPermissionConfigsMap = new HashMap<>();
    private AbsThemeIconManager mThemeIconManager = null;
    private ConcurrentHashMap<Integer, ConcurrentHashMap> mSystemColorMap = new ConcurrentHashMap<>();
    private ConcurrentHashMap<Integer, SystemColorWheelListener> mSystemColorWheelListenerMap = new ConcurrentHashMap<>();
    private int[] watchStartOps = {42, 2, 0, 1, 27, 26, 50};
    private int[] watchNoteOps = {42, 2, 0, 1, 62, 4, 5, 6, 7, 8, 9, 13, 14, 15, 16, 18, 20, 51, 59, 60, 85, 81, 83, 50, 77, 111, 114, 112, 116, 79, 56, 126};

    static {
        DEBUG_CTS_TEST_23 = "1".equals(SystemProperties.get("ro.build.g_test", "0")) || "1".equals(SystemProperties.get("ro.build.aia", "0"));
        GN_SUPPORT = SystemProperties.get(VivoNetEvolveConstants.VIVO_SCT_GN, "0");
        mVPILock = new byte[0];
        mDataBaseStates = new SparseArray<>();
        IS_25T30_LITE = "Funtouch OS_3.0 Lite".equals(SystemProperties.get("ro.vivo.os.build.display.id", "0"));
        mBlankPermissionTypeId = new ArraySet<>();
        mBlankPermissionTypeId.add(4);
        mBlankPermissionTypeId.add(8);
        mBlankPermissionTypeId.add(10);
        mBlankPermissionTypeId.add(26);
    }

    public VivoPermissionConfig(VivoPermissionService vps, Context context, Handler handler) {
        this.mVPS = null;
        this.mContext = null;
        this.mPackageManager = null;
        this.mAppopsManager = null;
        this.mPermissionRecordListener = null;
        this.mSensorPrivacyDB = null;
        this.mPermissionConfigDB = null;
        this.mVPS = vps;
        this.mContext = context;
        this.mPackageManager = this.mContext.getPackageManager();
        this.mAppopsManager = (AppOpsManager) this.mContext.getSystemService(AppOpsManager.class);
        this.mHandler = handler;
        this.mPermissionRecordListener = new AppPermissionRecordListener(this.mContext, this.mHandler, this.mVPS);
        this.mPermissionConfigDB = new PermissionConfigDatabase(context);
        this.mSensorPrivacyDB = new SensorPrivacyRecordDatabase(context);
        this.mContentResolver = this.mContext.getContentResolver();
        this.mInstallPermission = this.mContext.getPackageManager().hasSystemFeature("com.vivo.software.support.permission.std2065.1");
        initThemeIconManager();
        for (int userId : getUserManagerInternal().getUserIds()) {
            doForUserInit(userId);
        }
    }

    private UserManagerInternal getUserManagerInternal() {
        if (this.mUserManagerInternal == null) {
            this.mUserManagerInternal = (UserManagerInternal) LocalServices.getService(UserManagerInternal.class);
        }
        return this.mUserManagerInternal;
    }

    private AppOpsManagerInternal getAppOpsManagerInternal() {
        if (this.mAppOpsManagerInternal == null) {
            this.mAppOpsManagerInternal = (AppOpsManagerInternal) LocalServices.getService(AppOpsManagerInternal.class);
        }
        return this.mAppOpsManagerInternal;
    }

    private boolean isValidUserId(int userId) {
        if (userId != -1 && userId < 0) {
            VivoPermissionService.printfError("Invalid userId:" + userId);
            return false;
        }
        return true;
    }

    public void doForUserInit(int userId) {
        if (isValidUserId(userId)) {
            VivoPermissionService.printfDebug("doForUserAdd userId = " + userId);
            for (int index = 0; index < 51; index++) {
                getPermissionList(userId).put(index, new ArrayList<>());
            }
            getAppWhiteList(userId).add("com.vivo.PCTools");
            if ("2".equals(GN_SUPPORT)) {
                VivoPermissionService.printfQuatitiesLog("list add just mdm");
                getAppWhiteList(userId).add("com.justsy.mdm");
            } else if ("4".equals(GN_SUPPORT)) {
                VivoPermissionService.printfQuatitiesLog("list add tongchen");
                getAppWhiteList(userId).add("com.tcshopapp");
                getAppWhiteList(userId).add("com.tongcheng.android");
            }
            setUserPermissionConfig(userId);
            startDefaultPermissionConfigAsync(userId);
            setUserSensorPrivacy(userId);
            if (this.mInstallPermission) {
                Settings.Secure.putStringForUser(this.mContentResolver, "oem_installed_apps_runtime_permission_enable", "1", userId);
            }
        }
    }

    public void doForUserRemoved(int userId) {
        if (isValidUserId(userId)) {
            VivoPermissionService.printfDebug("doForUserRemoved userId = " + userId);
            this.mPermissionLists.delete(userId);
            this.mTrustedAppLists.delete(userId);
            this.mMonitorAppLists.delete(userId);
            this.mPermissionMaps.delete(userId);
            VivoPermissionDataBase vpdb = this.mVPDBs.get(userId);
            if (vpdb != null) {
                vpdb.removeDb();
            }
            this.mVPDBs.delete(userId);
            this.mBuiltInThirdPartMaps.delete(userId);
            this.mRemovedAppLists.delete(userId);
            this.mAppWhiteLists.delete(userId);
            removeUserPermissionConfig(userId);
            mDataBaseStates.delete(userId);
            removeUserSensorPrivacy(userId);
            unregisterSystemColorWheelChangeObserver(userId);
            this.mSystemColorWheelListenerMap.remove(Integer.valueOf(userId));
            this.mSystemColorMap.remove(Integer.valueOf(userId));
        }
    }

    private void startDefaultPermissionConfigAsync(final int userId) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionConfig.1
            @Override // java.lang.Runnable
            public void run() {
                synchronized (VivoPermissionConfig.mVPILock) {
                    VivoPermissionService.printfQuatitiesLog("Start:startDefaultPermissionConfig userId = " + userId);
                    VivoPermissionConfig.this.startDefaultPermissionConfig(userId);
                    VivoPermissionService.printfQuatitiesLog("Finish:startDefaultPermissionConfig mDataBaseState=" + VivoPermissionConfig.mDataBaseStates.get(userId));
                    VivoPermissionConfig.this.mIsConfigFinished = true;
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startDefaultPermissionConfig(int userId) throws Throwable {
        List<VivoPermissionInfo> allVPIs = null;
        try {
            allVPIs = getVPDB(userId).findAllVPIs();
        } catch (SQLiteException e) {
            e.printStackTrace();
        }
        if (allVPIs == null || allVPIs.size() == 0) {
            buildDefaultPermissionsDB(userId);
            SystemProperties.set("persist.vivo.perm.init", "true");
            List<VivoPermissionInfo> allNewVPIs = null;
            try {
                allNewVPIs = getVPDB(userId).findAllVPIs();
            } catch (SQLiteException e2) {
                e2.printStackTrace();
            }
            configAllPermissions(allNewVPIs, userId);
            return;
        }
        String projectName = VivoPermissionManager.getInstance().getProjectName();
        if (projectName != null && projectName.equals("PD1421")) {
            if (true == checkIfAPKNoLongerNeedMonitor(allVPIs, userId)) {
                List<VivoPermissionInfo> allVPIs_temp = null;
                try {
                    allVPIs_temp = getVPDB(userId).findAllVPIs();
                } catch (SQLiteException e3) {
                    e3.printStackTrace();
                }
                configAllPermissions(allVPIs_temp, userId);
                return;
            }
            configAllPermissions(allVPIs, userId);
            return;
        }
        VivoPermissionService.printfQuatitiesLog("not need checkIfMonitorAPKRemoved");
        configAllPermissions(allVPIs, userId);
    }

    private boolean checkIfAPKNoLongerNeedMonitor(List<VivoPermissionInfo> allVPIs, int userId) {
        VivoPermissionService.printfQuatitiesLog("checkIfAPKNoLongerNeedMonitor begin");
        boolean hasApkRemove = false;
        if (allVPIs == null || allVPIs.size() == 0) {
            return false;
        }
        int allVPIsSize = allVPIs.size();
        for (int index = 0; index < allVPIsSize; index++) {
            VivoPermissionInfo vpi = allVPIs.get(index);
            if (vpi == null) {
                VivoPermissionService.printfQuatitiesLog("checkIfAPKNoLongerNeedMonitor vpi is null index=" + index + " allVPIsSize=" + allVPIsSize);
            } else if (true == checkIfAPKNoLongerNeedMonitor(vpi.getPackageName(), userId)) {
                VivoPermissionService.printfQuatitiesLog("checkIfAPKNoLongerNeedMonitor true app:" + vpi.getPackageName());
                hasApkRemove = true;
                removeVPIFromDB(vpi.getPackageName(), true, userId);
            }
        }
        VivoPermissionService.printfQuatitiesLog("checkIfAPKNoLongerNeedMonitor end hasApkRemove=" + hasApkRemove);
        return hasApkRemove;
    }

    private boolean checkIfAPKNoLongerNeedMonitor(String packageName, int userId) {
        if (packageName == null) {
            return false;
        }
        long identity = Binder.clearCallingIdentity();
        try {
            try {
                PackageInfo pi = this.mPackageManager.getPackageInfoAsUser(packageName, 4352, userId);
                Binder.restoreCallingIdentity(identity);
                boolean isMonitorSystemApp = VivoPermissionManager.getInstance().needMonitorSystemApp();
                boolean isSystemApp = !this.mVPS.needCheckPkg(pi);
                if (isSystemApp && !isMonitorSystemApp) {
                    VivoPermissionService.printfQuatitiesLog("checkIfAPKNoLongerNeedMonitor apk is move to system app");
                    return true;
                }
                if (!getAppWhiteList(userId).contains(pi.packageName)) {
                    return false;
                }
                VivoPermissionService.printfQuatitiesLog("checkIfAPKNoLongerNeedMonitor apk is in WhiteList");
                return true;
            } catch (PackageManager.NameNotFoundException e) {
                e.printStackTrace();
                VivoPermissionService.printfError("checkIfAPKNoLongerNeedMonitor cannot find this apk:" + packageName);
                Binder.restoreCallingIdentity(identity);
                return false;
            }
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(identity);
            throw th;
        }
    }

    private void buildDefaultPermissionsDB(int userId) {
        List<PackageInfo> piList = this.mPackageManager.getInstalledPackagesAsUser(4096, userId);
        int size = piList.size();
        for (int index = 0; index < size; index++) {
            PackageInfo pi = piList.get(index);
            VivoPermissionInfo parseVPI = parseDefaultPackagePermission(pi, false, userId);
            if (parseVPI != null) {
                saveVPIToDB(parseVPI, false, userId);
            }
        }
    }

    private VivoPermissionInfo parseDefaultPackagePermission(String packageName, boolean grantPermissions, int userId) {
        long identity = Binder.clearCallingIdentity();
        try {
            try {
                PackageInfo pi = this.mPackageManager.getPackageInfoAsUser(packageName, 4352, userId);
                Binder.restoreCallingIdentity(identity);
                return parseDefaultPackagePermission(pi, grantPermissions, userId);
            } catch (PackageManager.NameNotFoundException e) {
                VivoPermissionService.printfError("getPackageInfoAsUser throw NameNotFoundException!, pkg: " + packageName + ", userId: " + userId);
                Binder.restoreCallingIdentity(identity);
                return null;
            }
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(identity);
            throw th;
        }
    }

    private VivoPermissionInfo parseDefaultPackagePermission(PackageInfo pi, boolean grantPermissions, int userId) {
        VivoPermissionInfo vpi;
        if (pi == null) {
            return null;
        }
        boolean isMonitorSystemApp = VivoPermissionManager.getInstance().needMonitorSystemApp();
        try {
            int packageUid = this.mPackageManager.getPackageUidAsUser(pi.packageName, userId);
            if (pi.requestedPermissions == null) {
                VivoPermissionService.printfQuatitiesLog(pi.packageName + " requestedPermissions is null uid=" + packageUid);
                return null;
            }
            if (packageUid <= 10000) {
                VivoPermissionService.printfInfo("parseDefaultPackagePermission -------->SystemApp " + pi.packageName + " uid:" + packageUid + " requestedPermissionsNull=false");
                if (isMonitorSystemApp) {
                    if (1000 == packageUid || 1001 == packageUid) {
                        vpi = new VivoPermissionInfo(pi.packageName);
                        for (int index = 0; index < 51; index++) {
                            VivoPermissionType type = VivoPermissionType.getVPType(index);
                            int typeId = type.getVPTypeId();
                            if (typeId != VivoPermissionType.LAST.getVPTypeId()) {
                                if (type.getVPCategory() == VivoPermissionType.VivoPermissionCategory.OTHERS) {
                                    vpi.setPermissionResult(index, 1);
                                } else {
                                    vpi.setPermissionResult(index, 3);
                                    vpi.setDeniedMode(index, 48);
                                    vpi.setDeniedDialogMode(index, 512);
                                }
                                configDefaultBlankPermissionResults(vpi, typeId);
                            }
                        }
                    } else {
                        vpi = new VivoPermissionInfo(pi.packageName);
                        int size = pi.requestedPermissions.length;
                        for (int index2 = 0; index2 < size; index2++) {
                            configDefaultPermissionResults(vpi, pi.requestedPermissions[index2]);
                        }
                        for (int index3 = 0; index3 < 51; index3++) {
                            int result = vpi.getPermissionResult(index3);
                            if (result == 4) {
                                vpi.setPermissionResult(index3, 3);
                            }
                            if (result != 0) {
                                vpi.setDeniedMode(index3, 48);
                                vpi.setDeniedDialogMode(index3, 512);
                            }
                        }
                    }
                } else {
                    vpi = new VivoPermissionInfo(pi.packageName);
                    int size2 = pi.requestedPermissions.length;
                    boolean hasInstalledPermission = false;
                    for (int index4 = 0; index4 < size2; index4++) {
                        configDefaultPermissionResults(vpi, pi.requestedPermissions[index4]);
                        if (pi.requestedPermissions[index4].equals(INSTALL_PERM)) {
                            hasInstalledPermission = true;
                        }
                    }
                    if (!hasInstalledPermission) {
                        VivoPermissionType type2 = VivoPermissionType.getVPType(INSTALL_PERM);
                        int typeId2 = type2.getVPTypeId();
                        if (typeId2 != VivoPermissionType.LAST.getVPTypeId()) {
                            vpi.setPermissionResult(typeId2, 0);
                        }
                    }
                    configDefaultPermissionResults(vpi, "android.permission.RECORD_PERMISSION");
                    for (int index5 = 0; index5 < 51; index5++) {
                        int result2 = vpi.getPermissionResult(index5);
                        if (result2 == 4) {
                            vpi.setPermissionResult(index5, 1);
                        }
                        if (result2 != 0) {
                            vpi.setDeniedMode(index5, 32);
                            vpi.setDeniedDialogMode(index5, 768);
                        }
                    }
                }
            } else {
                VivoPermissionService.printfInfo("parseDefaultPackagePermission -------->ThirdParty " + pi.packageName + " uid:" + packageUid + " requestedPermissionsNull=false");
                vpi = new VivoPermissionInfo(pi.packageName);
                int size3 = pi.requestedPermissions.length;
                boolean hasInstalledPermission2 = false;
                for (int index6 = 0; index6 < size3; index6++) {
                    configDefaultPermissionResults(vpi, pi.requestedPermissions[index6]);
                    if (pi.requestedPermissions[index6].equals(INSTALL_PERM)) {
                        hasInstalledPermission2 = true;
                    }
                }
                if (!hasInstalledPermission2) {
                    VivoPermissionType type3 = VivoPermissionType.getVPType(INSTALL_PERM);
                    int typeId3 = type3.getVPTypeId();
                    if (typeId3 != VivoPermissionType.LAST.getVPTypeId()) {
                        vpi.setPermissionResult(typeId3, 0);
                    }
                }
                configDefaultPermissionResults(vpi, "com.vivo.permission.clipboard.CLIPBOARD_WRITE");
                configDefaultPermissionResults(vpi, "com.vivo.permission.clipboard.CLIPBOARD_READ");
                configDefaultPermissionResults(vpi, "android.permission.RECORD_PERMISSION");
                configDefaultPermissionResults(vpi, "com.vivo.permission.CUSTOM_ACCESS_SENSOR");
                if (needDefaultTrustThirdPartApp(pi, userId)) {
                    vpi.grantAllPermissions();
                } else {
                    boolean isSpecialPkg = "jp.co.hit_point.tabikaeru.st".equals(pi.packageName);
                    int index7 = 0;
                    for (int i = 51; index7 < i; i = 51) {
                        if (vpi.getPermissionResult(index7) == 4) {
                            if (grantPermissions) {
                                vpi.setPermissionResult(index7, 1);
                                vpi.setDeniedMode(index7, 32);
                                vpi.setDeniedDialogMode(index7, 768);
                            } else {
                                vpi.setPermissionResult(index7, 3);
                            }
                        }
                        if (isSpecialPkg && index7 == 22) {
                            doForRuntimePermission(pi.packageName, index7, 1, userId);
                        }
                        index7++;
                    }
                    if (1 == DEBUG_CTS_TEST) {
                        vpi.grantAllPermissions();
                        VivoPermissionService.printfQuatitiesLog("DEBUG_TCS_TEST so set all permission GRANTED");
                    }
                    if (VivoPermissionManager.getInstance().isOverSeas()) {
                        vpi.grantAllPermissions();
                    }
                }
            }
            return vpi;
        } catch (Exception e) {
            VivoPermissionService.printfError("fatal error:getPackageUid(" + pi.packageName + ") fail uid = -1");
            e.printStackTrace();
            return null;
        }
    }

    private boolean needDefaultTrustThirdPartApp(PackageInfo pi, int userId) {
        return !VivoPermissionManager.getInstance().needMonitorBuildInApps() && checkBuildInThirdPartApp(pi, userId);
    }

    private boolean checkBuildInThirdPartApp(PackageInfo pi, int userId) {
        if (pi == null || pi.applicationInfo == null) {
            return false;
        }
        boolean result = false;
        try {
            String pkgPath = pi.applicationInfo.sourceDir;
            result = pkgPath.startsWith("/system/vivo-apps") || pkgPath.startsWith("/data/vivo-apps");
            VivoPermissionService.printfQuatitiesLog("checkBuildInThirdPartApp-->pkgPath=" + pkgPath + ";result=" + result);
            return result;
        } catch (Exception e) {
            e.printStackTrace();
            return result;
        }
    }

    private void configDefaultCustomPermissionResults(VivoPermissionInfo vpi, int typeId) {
        int customTypeId = -1;
        if (typeId == VivoPermissionType.CHANGE_NETWORK_STATE.getVPTypeId()) {
            if ("com.android.camera".equals(vpi.getPackageName())) {
                return;
            } else {
                customTypeId = VivoPermissionType.SEND_MMS.getVPTypeId();
            }
        }
        if (customTypeId == -1) {
            return;
        }
        vpi.setPermissionResult(customTypeId, 4);
    }

    private void configDefaultPermissionResults(VivoPermissionInfo vpi, String permission) {
        VivoPermissionType type = VivoPermissionType.getVPType(permission);
        int typeId = type.getVPTypeId();
        if (typeId != VivoPermissionType.LAST.getVPTypeId()) {
            VivoPermissionService.printfInfo(vpi.getPackageName() + " has permission: " + permission);
            if (type.getVPCategory() == VivoPermissionType.VivoPermissionCategory.OTHERS || permission.contains("com.vivo.permission.clipboard.CLIPBOARD_WRITE") || permission.contains("com.vivo.permission.clipboard.CLIPBOARD_READ") || permission.contains("android.permission.RECORD_PERMISSION")) {
                vpi.setPermissionResult(typeId, 1);
            } else if (permission.contains(INSTALL_PERM)) {
                int result = vpi.getPermissionResult(45);
                if (result == 0) {
                    vpi.setPermissionResult(typeId, 3);
                }
            } else if (permission.contains("com.vivo.permission.CUSTOM_ACCESS_SENSOR")) {
                vpi.setPermissionResult(typeId, 1);
            } else if (permission.contains(ACCESS_WIFI_STATE_PERMISSION)) {
                return;
            } else {
                vpi.setPermissionResult(typeId, 4);
            }
            if (permission.contains("android.permission.INTERNET")) {
                vpi.setPermissionResult(36, 1);
            }
            configDefaultCustomPermissionResults(vpi, typeId);
            configDefaultBlankPermissionResults(vpi, typeId);
        }
    }

    private void saveVPIToDB(final VivoPermissionInfo vpi, final boolean isAsync, final int userId) {
        if (vpi == null) {
            return;
        }
        if (isAsync) {
            this.mHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionConfig.2
                @Override // java.lang.Runnable
                public void run() {
                    VivoPermissionService.printfQuatitiesLog("mVPDB is saving, isAsync: " + isAsync + ", userId: " + userId + ", vpi :" + vpi);
                    try {
                        VivoPermissionConfig.this.getVPDB(userId).save(vpi);
                    } catch (SQLiteException e) {
                        e.printStackTrace();
                    }
                }
            });
            return;
        }
        try {
            getVPDB(userId).save(vpi);
        } catch (SQLiteException e) {
            e.printStackTrace();
        }
    }

    private void removeVPIFromDB(final String packageName, boolean isAsync, final int userId) {
        if (isAsync) {
            this.mHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionConfig.3
                @Override // java.lang.Runnable
                public void run() {
                    try {
                        int result = VivoPermissionConfig.this.getVPDB(userId).delete(packageName);
                        VivoPermissionService.printfQuatitiesLog("mVPDB deleted result = " + result + ", packageName = " + packageName + ", userId = " + userId);
                    } catch (SQLiteException e) {
                        e.printStackTrace();
                    }
                }
            });
            return;
        }
        try {
            getVPDB(userId).delete(packageName);
        } catch (SQLiteException e) {
            e.printStackTrace();
        }
    }

    private void addVPIToSpecPermissionList(VivoPermissionInfo vpi, int type, int userId) {
        if (!VivoPermissionType.isValidTypeId(type)) {
            VivoPermissionService.printfError("addAPIToSpecifiedPermPkgList!!! Invalid VivoPermissionType ID!!!");
            return;
        }
        List<VivoPermissionInfo> vpiList = getPermissionList(userId).get(type);
        if (vpiList == null) {
            VivoPermissionService.printfError("addAPIToSpecifiedPermPkgList!!! vpiList null!!!, userid " + userId);
            return;
        }
        boolean hasAdded = false;
        int size = vpiList.size();
        int index = size - 1;
        while (true) {
            if (index < 0) {
                break;
            }
            VivoPermissionInfo currVPI = vpiList.get(index);
            if (!currVPI.getPackageName().equals(vpi.getPackageName())) {
                index--;
            } else {
                hasAdded = true;
                break;
            }
        }
        if (!hasAdded) {
            vpiList.add(vpi);
        }
    }

    private void addVPIToPermissionList(VivoPermissionInfo vpi, int userId) {
        if (vpi == null) {
            return;
        }
        for (int index = 0; index < 51; index++) {
            if (vpi.getPermissionResult(index) != 0) {
                addVPIToSpecPermissionList(vpi, index, userId);
            }
        }
    }

    private void addVPIToPermissionMap(VivoPermissionInfo vpi, int userId) {
        if (vpi != null && vpi.getPackageName() != null && !getPermissionMap(userId).containsKey(vpi.getPackageName())) {
            getPermissionMap(userId).put(vpi.getPackageName(), vpi);
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:29:0x007f  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void configAllPermissions(java.util.List<com.vivo.services.security.client.VivoPermissionInfo> r8, int r9) throws java.lang.Throwable {
        /*
            r7 = this;
            if (r8 == 0) goto L8e
            int r0 = r8.size()
            if (r0 != 0) goto La
            goto L8e
        La:
            int r0 = r8.size()
            r1 = 0
        Lf:
            if (r1 >= r0) goto L8d
            java.lang.Object r2 = r8.get(r1)
            com.vivo.services.security.client.VivoPermissionInfo r2 = (com.vivo.services.security.client.VivoPermissionInfo) r2
            boolean r3 = r7.isNeedDisplay(r2)
            if (r3 != 0) goto L1e
            goto L8a
        L1e:
            r7.addVPIToPermissionList(r2, r9)
            r7.addVPIToPermissionMap(r2, r9)
            boolean r3 = r2.isWhiteListApp()
            if (r3 == 0) goto L32
            java.util.List r3 = r7.getTrustedList(r9)
            r3.add(r2)
            goto L39
        L32:
            java.util.List r3 = r7.getMonitorList(r9)
            r3.add(r2)
        L39:
            r3 = 0
            java.lang.String r4 = r2.getPackageName()     // Catch: java.lang.Exception -> L67
            android.content.pm.PackageInfo r4 = r7.getPackageInfo(r4, r9)     // Catch: java.lang.Exception -> L67
            if (r4 == 0) goto L66
            android.content.pm.ApplicationInfo r5 = r4.applicationInfo     // Catch: java.lang.Exception -> L67
            if (r5 == 0) goto L66
            java.lang.String r5 = r2.getPackageName()     // Catch: java.lang.Exception -> L67
            android.content.pm.ApplicationInfo r6 = r4.applicationInfo     // Catch: java.lang.Exception -> L67
            boolean r6 = r6.isSystemApp()     // Catch: java.lang.Exception -> L67
            if (r6 == 0) goto L66
            android.content.pm.ApplicationInfo r6 = r4.applicationInfo     // Catch: java.lang.Exception -> L67
            boolean r6 = r6.isUpdatedSystemApp()     // Catch: java.lang.Exception -> L67
            if (r6 != 0) goto L66
            r7.updateForPackageRemoved(r5, r9)     // Catch: java.lang.Exception -> L67
            r7.updateForPackageAdded(r5, r3, r9)     // Catch: java.lang.Exception -> L67
            r7.updateForPackageReplaced(r5, r9)     // Catch: java.lang.Exception -> L67
            goto L8a
        L66:
            goto L7f
        L67:
            r4 = move-exception
            java.lang.StringBuilder r5 = new java.lang.StringBuilder
            r5.<init>()
            java.lang.String r6 = "config all permissions throws exception exception: "
            java.lang.StringBuilder r5 = r5.append(r6)
            java.lang.StringBuilder r5 = r5.append(r4)
            java.lang.String r5 = r5.toString()
            com.vivo.services.security.server.VivoPermissionService.printfError(r5)
        L7f:
            java.lang.String r4 = r2.getPackageName()
            r7.handleRuntimePermission(r4, r3, r9)
            r3 = 1
            r7.saveVPIToDB(r2, r3, r9)
        L8a:
            int r1 = r1 + 1
            goto Lf
        L8d:
            return
        L8e:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.security.server.VivoPermissionConfig.configAllPermissions(java.util.List, int):void");
    }

    protected boolean isNeedDisplay(VivoPermissionInfo vpi) {
        if (vpi == null) {
            return false;
        }
        for (int index = 0; index < 51; index++) {
            VivoPermissionType vpType = VivoPermissionType.getVPType(index);
            VivoPermissionType.VivoPermissionCategory vpc = vpType.getVPCategory();
            int result = vpi.getPermissionResult(index);
            if (result != 0 && vpc != VivoPermissionType.VivoPermissionCategory.OTHERS) {
                return true;
            }
        }
        return false;
    }

    public List<VivoPermissionInfo> getSpecifiedPermAppList(int vpTypeId, int userId) {
        ArrayList<VivoPermissionInfo> arrayList;
        if (!VivoPermissionType.isValidTypeId(vpTypeId)) {
            VivoPermissionService.printfError("getSpecifiedPermPkgList:failed!!! Invalid VivoPermissionType ID!!!");
            return null;
        }
        synchronized (mVPILock) {
            arrayList = getPermissionList(userId).get(vpTypeId);
        }
        return arrayList;
    }

    public List<VivoPermissionInfo> getTrustedAppList(int userId) {
        List<VivoPermissionInfo> trustedList;
        synchronized (mVPILock) {
            trustedList = getTrustedList(userId);
        }
        return trustedList;
    }

    public List<VivoPermissionInfo> getMonitorAppList(int userId) {
        List<VivoPermissionInfo> monitorList;
        synchronized (mVPILock) {
            handleVpiList(getMonitorList(userId), false, userId);
            monitorList = getMonitorList(userId);
        }
        return monitorList;
    }

    public Map<String, VivoPermissionInfo> getPermissionMap() {
        if (!this.mIsConfigFinished) {
            VivoPermissionService.printfQuatitiesLog("getPermissionMap mIsConfigFinished=false, return null!");
            return null;
        }
        int userId = UserHandle.getUserId(Binder.getCallingUid());
        return getPermissionMap(this.mVPS.verifyIncomingUserId(userId));
    }

    /* JADX WARN: Removed duplicated region for block: B:100:0x01c2  */
    /* JADX WARN: Removed duplicated region for block: B:124:0x0207  */
    /* JADX WARN: Removed duplicated region for block: B:99:0x01c0  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void handleRuntimePermission(java.lang.String r30, boolean r31, int r32) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 736
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.security.server.VivoPermissionConfig.handleRuntimePermission(java.lang.String, boolean, int):void");
    }

    private boolean checkLocationOnetime(String packageName, int userId, PackageInfo packageInfo) {
        boolean fineOnetime = false;
        boolean coarseOnetime = false;
        boolean fineIsGranted = false;
        boolean coarseIsGranted = false;
        long identity = Binder.clearCallingIdentity();
        try {
            if (Arrays.asList(packageInfo.requestedPermissions).contains("android.permission.ACCESS_FINE_LOCATION")) {
                int permissionFlag = this.mPackageManager.getPermissionFlags("android.permission.ACCESS_FINE_LOCATION", packageName, UserHandle.of(userId));
                fineOnetime = (permissionFlag & 65536) != 0;
                fineIsGranted = getPermissionManager().checkPackageNamePermission("android.permission.ACCESS_FINE_LOCATION", packageName, this.mContext.getDeviceId(), userId) == 0;
            }
            if (Arrays.asList(packageInfo.requestedPermissions).contains("android.permission.ACCESS_COARSE_LOCATION")) {
                int permissionFlag2 = this.mPackageManager.getPermissionFlags("android.permission.ACCESS_COARSE_LOCATION", packageName, UserHandle.of(userId));
                coarseOnetime = (permissionFlag2 & 65536) != 0;
                coarseIsGranted = getPermissionManager().checkPackageNamePermission("android.permission.ACCESS_COARSE_LOCATION", packageName, this.mContext.getDeviceId(), userId) == 0;
            }
            if (fineIsGranted && coarseIsGranted) {
                return fineOnetime && coarseOnetime;
            }
            if (fineIsGranted && !coarseIsGranted) {
                return fineOnetime;
            }
            if (fineIsGranted || !coarseIsGranted) {
                return fineOnetime || coarseOnetime;
            }
            return coarseOnetime;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    private boolean checkLocationFineOrCoasePermission(String requestedPermission, String packageName, int userId) {
        long identity;
        if (requestedPermission.equals("android.permission.ACCESS_FINE_LOCATION")) {
            identity = Binder.clearCallingIdentity();
            try {
                int permissionFlag = this.mPackageManager.getPermissionFlags("android.permission.ACCESS_COARSE_LOCATION", packageName, UserHandle.of(userId));
                Binder.restoreCallingIdentity(identity);
                return (524288 & permissionFlag) != 0;
            } finally {
            }
        }
        if (!requestedPermission.equals("android.permission.ACCESS_COARSE_LOCATION")) {
            return false;
        }
        identity = Binder.clearCallingIdentity();
        try {
            int permissionFlag2 = this.mPackageManager.getPermissionFlags("android.permission.ACCESS_FINE_LOCATION", packageName, UserHandle.of(userId));
            Binder.restoreCallingIdentity(identity);
            return (permissionFlag2 & 524288) != 0;
        } finally {
        }
    }

    private void handleLegacyAppopsToVivoPermissionInfo(String packageName, PackageInfo packageInfo, String requestedPermission, int userId) {
        if (packageName == null || packageInfo == null || requestedPermission == null) {
            return;
        }
        int typeId = VivoPermissionType.getVPType(requestedPermission).getVPTypeId();
        if ((isRuntimePermission(requestedPermission) || typeId == VivoPermissionType.WRITE_SMS.getVPTypeId()) && VivoPermissionType.isValidTypeId(typeId)) {
            String appOp = AppOpsManager.permissionToOp(requestedPermission);
            requestedPermission.equals("android.permission.WRITE_SMS");
            VivoPermissionService.printfQuatitiesLog("handleRuntimePermission checkOnePermission appOp=" + appOp + ", packageName: " + packageName + ", requestedPermission: " + requestedPermission + ", userId: " + userId);
            int permissionFlags = this.mPackageManager.getPermissionFlags(requestedPermission, packageName, UserHandle.of(userId));
            boolean reviewRequire = (permissionFlags & 64) != 0;
            if (reviewRequire) {
                setVivoPermissionInfo(packageName, typeId, 3, userId);
                return;
            }
            if (this.mAppopsManager != null && appOp != null) {
                int appOpsMode = this.mAppopsManager.unsafeCheckOpRaw(appOp, packageInfo.applicationInfo.uid, packageInfo.packageName);
                VivoPermissionInfo vpi = getPermissionMap(userId).get(packageName);
                switch (appOpsMode) {
                    case 0:
                        if (vpi != null && vpi.getPermissionResult(typeId) == 7) {
                            setVivoPermissionInfo(packageName, typeId, 7, userId);
                            break;
                        } else {
                            setVivoPermissionInfo(packageName, typeId, 1, userId);
                            break;
                        }
                        break;
                    case 1:
                        if (vpi != null && vpi.getPermissionResult(typeId) != 3 && vpi.getPermissionResult(typeId) != 2) {
                            if (vpi != null && vpi.getPermissionResult(typeId) == 7) {
                                setVivoPermissionInfo(packageName, typeId, 7, userId);
                                break;
                            } else {
                                setVivoPermissionInfo(packageName, typeId, 3, userId);
                                break;
                            }
                        }
                        break;
                    case 4:
                        if (vpi != null && vpi.getPermissionResult(typeId) == 7) {
                            setVivoPermissionInfo(packageName, typeId, 7, userId);
                            break;
                        } else {
                            setVivoPermissionInfo(packageName, typeId, 5, userId);
                            break;
                        }
                        break;
                }
            }
        }
    }

    public VivoPermissionInfo getAppPermission(String packageName, int userId) {
        VivoPermissionInfo vpi = null;
        synchronized (mVPILock) {
            if (!getPermissionMap(userId).containsKey(packageName)) {
                updateForPackageAdded_l(packageName, false, userId);
                if (getPermissionMap(userId).containsKey(packageName)) {
                    vpi = getPermissionMap(userId).get(packageName);
                } else {
                    VivoPermissionService.printfQuatitiesLog("getAppPermission(" + packageName + ") is null !");
                }
            } else {
                vpi = getPermissionMap(userId).get(packageName);
            }
        }
        VivoPermissionService.printfQuatitiesLog("getAppPermission(" + packageName + ", userId: " + userId + ") return vpi: " + vpi);
        return vpi;
    }

    public VivoPermissionInfo getAppRecordPermission(String packageName, int userId) {
        synchronized (mVPILock) {
            if (!getPermissionMap(userId).containsKey(packageName)) {
                return null;
            }
            VivoPermissionInfo vpi = getPermissionMap(userId).get(packageName);
            return vpi;
        }
    }

    private void updateTrustedAndMonitorAppList_l(VivoPermissionInfo vpi, int userId) {
        if (vpi == null) {
            return;
        }
        if (vpi.isWhiteListApp()) {
            if (getMonitorList(userId).contains(vpi)) {
                getMonitorList(userId).remove(vpi);
            }
            if (!getTrustedList(userId).contains(vpi)) {
                getTrustedList(userId).add(0, vpi);
                return;
            }
            return;
        }
        if (getTrustedList(userId).contains(vpi)) {
            getTrustedList(userId).remove(vpi);
        }
        if (!getMonitorList(userId).contains(vpi)) {
            getMonitorList(userId).add(0, vpi);
        }
    }

    public void setWhiteListApp(String packageName, boolean enable, int userId) {
        synchronized (mVPILock) {
            VivoPermissionInfo vpi = getPermissionMap(userId).get(packageName);
            if (vpi == null) {
                return;
            }
            vpi.setWhiteListApp(enable);
            updateTrustedAndMonitorAppList_l(vpi, userId);
            VivoPermissionService.printfQuatitiesLog("setWhiteListApp-->start saveVPIToDB");
            saveVPIToDB(vpi, true, userId);
        }
    }

    public void setBlackListApp(String packageName, boolean enable, int userId) {
        synchronized (mVPILock) {
            VivoPermissionInfo vpi = getPermissionMap(userId).get(packageName);
            if (vpi == null) {
                return;
            }
            vpi.setBlackListApp(enable);
            updateTrustedAndMonitorAppList_l(vpi, userId);
            VivoPermissionService.printfQuatitiesLog("setBlackListApp-->start saveVPIToDB");
            saveVPIToDB(vpi, true, userId);
        }
    }

    public boolean isBuildInThirdPartApp(String packageName, int userId) {
        if (packageName == null) {
            return false;
        }
        long identity = Binder.clearCallingIdentity();
        try {
            try {
                PackageInfo pi = this.mPackageManager.getPackageInfoAsUser(packageName, 4352, userId);
                Binder.restoreCallingIdentity(identity);
                return checkBuildInThirdPartApp(pi, userId);
            } catch (PackageManager.NameNotFoundException e) {
                e.printStackTrace();
                VivoPermissionService.printfError("isBuildInThirdPartApp cannot find this apk:" + packageName);
                Binder.restoreCallingIdentity(identity);
                return false;
            }
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(identity);
            throw th;
        }
    }

    public int getDataBaseState(int userId) {
        if (mDataBaseStates.get(userId) == null) {
            mDataBaseStates.put(userId, 1);
            return 1;
        }
        return mDataBaseStates.get(userId).intValue();
    }

    public static void setDataBaseState(int state, int userId) {
        mDataBaseStates.put(userId, Integer.valueOf(state));
    }

    private VivoPermissionInfo setVivoPermissionInfo(String packageName, int vpTypeId, int result, int userId) {
        synchronized (mVPILock) {
            VivoPermissionInfo vpi = getPermissionMap(userId).get(packageName);
            if (vpi == null) {
                return vpi;
            }
            vpi.setPermissionResult(vpTypeId, result);
            float osVer = VivoPermissionManager.getInstance().getOSVersion();
            if (osVer >= 3.0f && result != 1 && result != 5 && vpi.isWhiteListApp()) {
                vpi.setWhiteListApp(false);
            }
            updateTrustedAndMonitorAppList_l(vpi, userId);
            return vpi;
        }
    }

    public void setOptionMode(String packageName, int vpTypeId, int userId) {
        synchronized (mVPILock) {
            VivoPermissionInfo vpi = getPermissionMap(userId).get(packageName);
            if (vpi == null) {
                return;
            }
            vpi.setIsFirst(true, vpTypeId);
        }
    }

    public void saveAppPermission(String packageName, int vpTypeId, int result, int userId) {
        VivoPermissionInfo vpi = setVivoPermissionInfo(packageName, vpTypeId, result, userId);
        if (vpi != null) {
            saveVPIToDB(vpi, true, userId);
        }
    }

    public void saveAppPermission(VivoPermissionInfo paramVPI, int userId) {
        if (paramVPI == null || paramVPI.getPackageName() == null) {
            return;
        }
        synchronized (mVPILock) {
            VivoPermissionInfo vpi = getPermissionMap(userId).get(paramVPI.getPackageName());
            if (vpi == null) {
                return;
            }
            vpi.copyFrom(paramVPI);
            updateTrustedAndMonitorAppList_l(vpi, userId);
            VivoPermissionService.printfQuatitiesLog("saveAppPermission all(" + vpi.getPackageName() + ")-->start saveVPIToDB");
            saveVPIToDB(vpi, true, userId);
        }
    }

    private void updatePackagePermission(VivoPermissionInfo oldVpi, VivoPermissionInfo newVpi) {
        String OldPkg;
        if (oldVpi == null || newVpi == null || (OldPkg = oldVpi.getPackageName()) == null || !OldPkg.equals(newVpi.getPackageName())) {
            return;
        }
        newVpi.updateFrom(oldVpi);
    }

    private void updateForPackageReplaced_l(String packageName, int userId) {
        if (packageName == null) {
            return;
        }
        int totalRemovedAppNum = getRemovedAppList(userId).size();
        int replacedIndex = -1;
        int index = 0;
        while (true) {
            if (index >= totalRemovedAppNum) {
                break;
            }
            VivoPermissionInfo removedVpi = getRemovedAppList(userId).get(index);
            if (!packageName.equals(removedVpi.getPackageName())) {
                index++;
            } else {
                replacedIndex = index;
                break;
            }
        }
        if (-1 == replacedIndex) {
            VivoPermissionService.printfQuatitiesLog("updateForPackageReplaced_l but mRemovedAppList not have this package:" + packageName);
            return;
        }
        VivoPermissionInfo vpiReplaced = getRemovedAppList(userId).get(replacedIndex);
        getRemovedAppList(userId).remove(replacedIndex);
        VivoPermissionInfo vpi = getPermissionMap(userId).get(packageName);
        if (vpi == null) {
            return;
        }
        removePackageFromList(packageName, userId);
        updatePackagePermission(vpiReplaced, vpi);
        addPackageToList(vpi, userId);
        VivoPermissionService.printfQuatitiesLog("updateForPackageReplaced_l end (" + packageName + ")-->start saveVPIToDB");
        saveVPIToDB(vpi, true, userId);
    }

    public void updateForPackageReplaced(String packageName, int userId) {
        synchronized (mVPILock) {
            updateForPackageReplaced_l(packageName, userId);
        }
    }

    private void addPackageToList(VivoPermissionInfo vpi, int userId) {
        if (vpi == null) {
            return;
        }
        addVPIToPermissionList(vpi, userId);
        addVPIToPermissionMap(vpi, userId);
        if (vpi.isWhiteListApp()) {
            getTrustedList(userId).add(0, vpi);
        } else {
            getMonitorList(userId).add(0, vpi);
        }
    }

    private void updateForPackageAdded_l(String packageName, boolean grantPermissions, int userId) throws Throwable {
        if (getPermissionMap(userId).containsKey(packageName)) {
            VivoPermissionService.printfQuatitiesLog("updateForPackageAdded(" + packageName + ") is already in mPermissionMap,skip it");
            return;
        }
        VivoPermissionInfo vpi = parseDefaultPackagePermission(packageName, grantPermissions, userId);
        if (vpi == null) {
            VivoPermissionService.printfQuatitiesLog("updateForPackageAdded_ls failed! " + packageName);
        } else {
            if (!isNeedDisplay(vpi)) {
                return;
            }
            addPackageToList(vpi, userId);
            VivoPermissionService.printfQuatitiesLog("updateForPackageAdded(" + packageName + ")-->start saveVPIToDB");
            handleRuntimePermission(packageName, false, userId);
            saveVPIToDB(vpi, true, userId);
        }
    }

    public void updateForPackageAdded(String packageName, boolean grantPermissions, int userId) {
        synchronized (mVPILock) {
            updateForPackageAdded_l(packageName, grantPermissions, userId);
        }
    }

    private void removePackageFromList(String packageName, int userId) {
        VivoPermissionInfo vpi;
        if (packageName == null || (vpi = getPermissionMap(userId).get(packageName)) == null) {
            return;
        }
        getPermissionMap(userId).remove(packageName);
        for (int index = 0; index < 51; index++) {
            List<VivoPermissionInfo> vpiList = getPermissionList(userId).get(index);
            if (vpiList != null && vpiList.contains(vpi)) {
                vpiList.remove(vpi);
            }
        }
        if (vpi.isWhiteListApp()) {
            getTrustedList(userId).remove(vpi);
        } else {
            getMonitorList(userId).remove(vpi);
        }
    }

    public void updateForPackageRemoved(String packageName, int userId) {
        synchronized (mVPILock) {
            VivoPermissionInfo vpi = getPermissionMap(userId).get(packageName);
            if (vpi == null) {
                return;
            }
            if (getRemovedAppList(userId).size() >= 10) {
                for (int index = 9; index >= 5; index--) {
                    getRemovedAppList(userId).remove(index);
                }
            }
            getRemovedAppList(userId).add(0, vpi);
            removePackageFromList(packageName, userId);
            VivoPermissionService.printfQuatitiesLog("updateForPackageRemoved(" + packageName + ", userId: " + userId + ")-->start removeVPIFromDB");
            removeVPIFromDB(packageName, true, userId);
        }
    }

    public int checkConfigPermission(String packageName, String permName, int userId) {
        VivoPermissionService.printfInfo("checkConfigPermission(" + packageName + VivoWmsFoldUiUtil.COMMA_SEPARATOR + permName + ", userId: " + userId);
        if (!this.mIsConfigFinished) {
            VivoPermissionService.printfQuatitiesLog("mIsConfigFinished=false, just GRANTED!");
            return 1;
        }
        if (getAppWhiteList(userId).contains(packageName)) {
            return 1;
        }
        PackageInfo pkgInfo = getPackageInfo(packageName, userId);
        if (pkgInfo == null || pkgInfo.applicationInfo == null) {
            return 2;
        }
        int i = pkgInfo.applicationInfo.uid;
        if (permName.equals(INSTALL_PERM) && pkgInfo != null && this.mContext.getPackageManager().hasSystemFeature("com.vivo.software.support.permission.std2065.1") && ArrayUtils.contains(pkgInfo.requestedPermissions, INSTALL_PERM)) {
            if (this.mContext.checkPermission(INSTALL_PERM, Binder.getCallingPid(), Binder.getCallingUid()) != 0) {
                Slog.d(TAG, "caller pkg " + pkgInfo.packageName + " request but don't have permission com.android.permission.GET_INSTALLED_APPS");
                return 2;
            }
            Slog.d(TAG, "caller pkg " + pkgInfo.packageName + " has permission com.android.permission.GET_INSTALLED_APPS");
            return 1;
        }
        AppOpsManager.permissionToOp(permName);
        long identity = Binder.clearCallingIdentity();
        try {
            handleLegacyAppopsToVivoPermissionInfo(packageName, pkgInfo, permName, userId);
            Binder.restoreCallingIdentity(identity);
            int typeId = VivoPermissionType.getVPType(permName).getVPTypeId();
            VivoPermissionInfo vpi = getAppPermission(packageName, userId);
            if (vpi != null) {
                int result = vpi.getPermissionResult(typeId);
                if (result == 2 && permName.contains(ACCESS_WIFI_STATE_PERMISSION) && packageName.toLowerCase().contains("wifi")) {
                    result = 1;
                }
                if (typeId == 19) {
                    if (DEBUG_CTS_TEST_23) {
                        return 1;
                    }
                    return 3;
                }
                if (typeId == 18 && DEBUG_CTS_TEST_23) {
                    return 1;
                }
                return result;
            }
            try {
                this.mPackageManager.getPackageUidAsUser(packageName, userId);
                return 0;
            } catch (Exception e) {
                VivoPermissionService.printfError("getPackageUid(" + packageName + ") fail uid = -1");
                e.printStackTrace();
                return 0;
            }
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(identity);
            throw th;
        }
    }

    public int checkConfigDeniedMode(String packageName, String permName, int userId) {
        int typeId = VivoPermissionType.getVPType(permName).getVPTypeId();
        VivoPermissionInfo vpi = getAppPermission(packageName, userId);
        if (vpi != null) {
            int result = vpi.getDeniedMode(typeId);
            return result;
        }
        int packageUid = -1;
        try {
            packageUid = this.mPackageManager.getPackageUidAsUser(packageName, userId);
        } catch (Exception e) {
            VivoPermissionService.printfError("getPackageUid(" + packageName + ") fail uid = -1");
            e.printStackTrace();
        }
        VivoPermissionService.printfQuatitiesLog("checkConfigDeniedMode(" + packageName + VivoWmsFoldUiUtil.COMMA_SEPARATOR + permName + ") is VivoPermissionInfo.ZERO_TIMES uid =" + packageUid);
        return 32;
    }

    public void setConfigDeniedMode(String packageName, String permName, int deniedMode, int userId) {
        int typeId = VivoPermissionType.getVPType(permName).getVPTypeId();
        synchronized (mVPILock) {
            VivoPermissionInfo vpi = getPermissionMap(userId).get(packageName);
            if (vpi == null) {
                return;
            }
            vpi.setDeniedMode(typeId, deniedMode);
            saveVPIToDB(vpi, true, userId);
        }
    }

    public int checkConfigDeniedDialogMode(String packageName, String permName, int userId) {
        int typeId = VivoPermissionType.getVPType(permName).getVPTypeId();
        VivoPermissionInfo vpi = getAppPermission(packageName, userId);
        if (vpi != null) {
            int result = vpi.getDeniedDialogMode(typeId);
            return result;
        }
        int packageUid = -1;
        try {
            packageUid = this.mPackageManager.getPackageUidAsUser(packageName, userId);
        } catch (Exception e) {
            VivoPermissionService.printfError("getPackageUid(" + packageName + ") fail uid = -1");
            e.printStackTrace();
        }
        VivoPermissionService.printfQuatitiesLog("checkConfigDeniedDialogMode(" + packageName + VivoWmsFoldUiUtil.COMMA_SEPARATOR + permName + ") is DENIED_DIALOG_MODE_NO_COUNTDOWN_SETTING uid =" + packageUid);
        return 256;
    }

    public void doForUpdate(final int userId) {
        boolean needDo = "false".equals(SystemProperties.get("persist.vivo.perm.init", "false"));
        VivoPermissionService.printfQuatitiesLog("do for update + " + needDo);
        if (needDo) {
            this.mHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionConfig.4
                @Override // java.lang.Runnable
                public void run() {
                    try {
                        List<VivoPermissionInfo> allVPIs = VivoPermissionConfig.this.getVPDB(userId).findAllVPIs();
                        if (allVPIs != null) {
                            for (VivoPermissionInfo vpi : allVPIs) {
                                VivoPermissionConfig.this.setNewAppPermission(vpi, userId);
                            }
                            SystemProperties.set("persist.vivo.perm.init", "true");
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setNewAppPermission(VivoPermissionInfo vpi, int userId) {
        PackageInfo packageInfo;
        String pkgName = vpi.getPackageName();
        if (pkgName == null || (packageInfo = getPackageInfo(pkgName, userId)) == null || packageInfo.applicationInfo == null || packageInfo.requestedPermissions == null) {
            return;
        }
        boolean supportsRuntimePermissions = packageInfo.applicationInfo.targetSdkVersion > 22;
        if (this.mVPS.needCheckPkg(packageInfo)) {
            for (int index = 0; index < 51; index++) {
                VivoPermissionType type = VivoPermissionType.getVPType(index);
                if (type.getVPCategory() != VivoPermissionType.VivoPermissionCategory.OTHERS && type.getVPGroup() != VivoPermissionType.VivoPermissionGroup.CUSTOM) {
                    setNewAppPermission(packageInfo, index, vpi.getAllPermission(index), supportsRuntimePermissions);
                }
            }
        }
    }

    public boolean isRuntimePermission(String permission) {
        PermissionInfo info;
        if (permission == null || (info = getPermissionInfo(permission)) == null || info.packageName == null) {
            return false;
        }
        return ("android".equals(info.packageName) || ("com.android.permissioncontroller".equals(info.packageName) && permission.equals(INSTALL_PERM))) && (info.protectionLevel & 15) == 1;
    }

    public boolean isRuntimePermission(PermissionInfo info) {
        if (info == null || info.packageName == null) {
            return false;
        }
        return ("android".equals(info.packageName) || ("com.android.permissioncontroller".equals(info.packageName) && info.name.equals(INSTALL_PERM))) && (info.protectionLevel & 15) == 1;
    }

    public PermissionInfo getPermissionInfo(String permission) {
        if (permission != null) {
            try {
                return this.mPackageManager.getPermissionInfo(permission, 0);
            } catch (PackageManager.NameNotFoundException e) {
                return null;
            }
        }
        return null;
    }

    public PackageInfo getPackageInfo(String packageName, int userId) {
        try {
            return this.mPackageManager.getPackageInfoAsUser(packageName, 4352, userId);
        } catch (PackageManager.NameNotFoundException e) {
            VivoPermissionService.printfError("No package: " + packageName + "  error = " + e);
            return null;
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    public boolean setOnePermission(String str, String str2, int i, boolean z) {
        int userId = UserHandle.getUserId(i);
        PackageInfo packageInfo = getPackageInfo(str, userId);
        if (packageInfo == null || packageInfo.applicationInfo == null || !isRuntimePermission(str2)) {
            return false;
        }
        if ((packageInfo.applicationInfo.targetSdkVersion > 22) == true) {
            return true;
        }
        int vPTypeId = VivoPermissionType.getVPType(str2).getVPTypeId();
        String strPermissionToOp = AppOpsManager.permissionToOp(str2);
        int i2 = !z ? 1 : 0;
        if (VivoPermissionType.isValidTypeId(vPTypeId) && VivoPermissionType.getVPType(str2).getVPCategory() != VivoPermissionType.VivoPermissionCategory.OTHERS) {
            saveAppPermission(str, vPTypeId, z ? 1 : 3, userId);
            i2 = 0;
        }
        if (this.mAppopsManager == null) {
            return false;
        }
        if (strPermissionToOp != null) {
            if (this.mAppopsManager.unsafeCheckOpRaw(strPermissionToOp, i, str) == i2) {
                return false;
            }
            this.mAppopsManager.setUidMode(strPermissionToOp, i, i2);
            return true;
        }
        if (vPTypeId != VivoPermissionType.CHANGE_WIFI_STATE.getVPTypeId()) {
            return false;
        }
        this.mAppopsManager.setMode(71, i, str, i2);
        return true;
    }

    public boolean setOnePermissionExt(String packageName, String perm, int uid, int result) {
        int userId = UserHandle.getUserId(uid);
        PackageInfo packageInfo = getPackageInfo(packageName, UserHandle.getUserId(uid));
        if (packageInfo == null || packageInfo.applicationInfo == null || !isRuntimePermission(perm)) {
            return false;
        }
        String appOp = AppOpsManager.permissionToOp(perm);
        int uidMode = getUidMode(result);
        boolean supportsRuntimePermissions = packageInfo.applicationInfo.targetSdkVersion > 22;
        int typeId = VivoPermissionType.getVPType(perm).getVPTypeId();
        if (!supportsRuntimePermissions && VivoPermissionType.isValidTypeId(typeId)) {
            saveAppPermission(packageName, typeId, result, userId);
        }
        if (this.mAppopsManager == null) {
            return false;
        }
        if (appOp != null) {
            int currentMode = this.mAppopsManager.unsafeCheckOpRaw(appOp, uid, packageName);
            if (currentMode == uidMode) {
                return false;
            }
            this.mAppopsManager.setUidMode(appOp, uid, uidMode);
            return true;
        }
        if (typeId != VivoPermissionType.CHANGE_WIFI_STATE.getVPTypeId()) {
            return false;
        }
        this.mAppopsManager.setMode(71, uid, packageName, uidMode);
        return true;
    }

    private int getUidMode(int result) {
        switch (result & 15) {
        }
        return 0;
    }

    public int checkOnePermission(String packageName, String perm, int uid) {
        boolean isFixed;
        VivoPermissionService.printfQuatitiesLog("checkOnePermission  packageName=" + packageName + " perm=" + perm + " uid=" + uid);
        PackageInfo packageInfo = getPackageInfo(packageName, UserHandle.getUserId(uid));
        if (packageInfo == null || packageInfo.applicationInfo == null || packageInfo.requestedPermissions == null || !isRuntimePermission(perm)) {
            return 1;
        }
        boolean supportsRuntimePermissions = packageInfo.applicationInfo.targetSdkVersion > 22;
        VivoPermissionService.printfQuatitiesLog("checkOnePermission  supportsRuntimePermissions=" + supportsRuntimePermissions);
        if (supportsRuntimePermissions) {
            int permissionCount = packageInfo.requestedPermissions.length;
            for (int i = 0; i < permissionCount; i++) {
                String requestedPermission = packageInfo.requestedPermissions[i];
                if (requestedPermission.equals(perm)) {
                    boolean granted = (packageInfo.requestedPermissionsFlags[i] & 2) != 0;
                    int permissionFlags = this.mPackageManager.getPermissionFlags(requestedPermission, packageName, UserHandle.getUserHandleForUid(uid));
                    isFixed = (permissionFlags & 2) != 0;
                    VivoPermissionService.printfQuatitiesLog("checkOnePermission  granted=" + granted + " permissionFlags=" + permissionFlags + " isFixed=" + isFixed);
                    if (granted) {
                        return 1;
                    }
                    return isFixed ? 2 : 3;
                }
            }
            return 1;
        }
        String appOp = AppOpsManager.permissionToOp(perm);
        boolean appOpAllowed = false;
        boolean appOpForgound = false;
        if (this.mAppopsManager != null && appOp != null) {
            int appOpsMode = this.mAppopsManager.unsafeCheckOpRaw(appOp, packageInfo.applicationInfo.uid, packageInfo.packageName);
            appOpAllowed = appOpsMode == 0;
            isFixed = appOpsMode == 4;
            appOpForgound = isFixed;
            VivoPermissionService.printfQuatitiesLog("checkOnePermission appOp=" + appOp + ", appOpsMode=" + appOpsMode);
        }
        if (appOpAllowed) {
            return 1;
        }
        return appOpForgound ? 5 : 3;
    }

    public boolean doForRuntimePermission(String packageName, int vpTypeId, int result, int userId) {
        PackageInfo packageInfo;
        if (packageName == null || (packageInfo = getPackageInfo(packageName, userId)) == null || packageInfo.applicationInfo == null || packageInfo.requestedPermissions == null) {
            return false;
        }
        boolean supportsRuntimePermissions = packageInfo.applicationInfo.targetSdkVersion > 22;
        VivoPermissionService.printfQuatitiesLog("doForRuntimePermission packageName=" + packageInfo.packageName + " supportsRuntimePermissions=" + supportsRuntimePermissions);
        return setNewAppPermission(packageInfo, vpTypeId, result, supportsRuntimePermissions);
    }

    public void handleGroupPermission(String packageName, VivoPermissionType.VivoPermissionGroup vpg, int result, int userId) {
        if (packageName != null && vpg != VivoPermissionType.VivoPermissionGroup.CUSTOM) {
            PackageInfo packageInfo = getPackageInfo(packageName, userId);
            if (packageInfo != null && packageInfo.applicationInfo != null && packageInfo.requestedPermissions != null) {
                boolean supportsRuntimePermissions = packageInfo.applicationInfo.targetSdkVersion > 22;
                VivoPermissionService.printfQuatitiesLog("handleGroupPermission packageName=" + packageInfo.packageName + " supportsRuntimePermissions=" + supportsRuntimePermissions);
                int permissionCount = packageInfo.requestedPermissions.length;
                for (int i = 0; i < permissionCount; i++) {
                    String requestedPermission = packageInfo.requestedPermissions[i];
                    if (VivoPermissionService.needHandleGroup(requestedPermission)) {
                        VivoPermissionService.printfQuatitiesLog("handleGroupPermission  requestedPermission =" + requestedPermission + " vpg=" + vpg);
                        if (requestedPermission != null && VivoPermissionUtils.getGroupOfPlatformPermission(requestedPermission) != null && vpg.getValue().equals(VivoPermissionUtils.getGroupOfPlatformPermission(requestedPermission))) {
                            VivoPermissionService.printfQuatitiesLog("handleGroupPermission group = " + VivoPermissionUtils.getGroupOfPlatformPermission(requestedPermission) + "  requestedPermission =" + requestedPermission);
                            if (supportsRuntimePermissions) {
                                setRuntimePermission(packageInfo, packageInfo.requestedPermissionsFlags[i], requestedPermission, result);
                            } else {
                                boolean granted = result == 1;
                                String appOp = AppOpsManager.permissionToOp(requestedPermission);
                                if (this.mAppopsManager != null && appOp != null) {
                                    this.mAppopsManager.setUidMode(appOp, packageInfo.applicationInfo.uid, granted ? 0 : 1);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean setNewAppPermission(PackageInfo packageInfo, int vpTypeId, int result, boolean supportRT) {
        VivoPermissionType.VivoPermissionGroup vpg;
        VivoPermissionConfig vivoPermissionConfig = this;
        int i = vpTypeId;
        int i2 = result;
        boolean isDone = false;
        VivoPermissionType.VivoPermissionGroup vpg2 = VivoPermissionType.getVPType(vpTypeId).getVPGroup();
        VivoPermissionService.printfQuatitiesLog("setNewAppPermission packageName=" + packageInfo.packageName + " vpTypeId=" + i + " vpg=" + vpg2 + " result=" + i2);
        int permissionCount = packageInfo.requestedPermissions.length;
        int targetSDK = packageInfo.applicationInfo.targetSdkVersion;
        int i3 = 0;
        while (i3 < permissionCount) {
            String requestedPermission = packageInfo.requestedPermissions[i3];
            PermissionInfo permInfo = vivoPermissionConfig.getPermissionInfo(requestedPermission);
            VivoPermissionService.printfQuatitiesLog("setNewAppPermission requestedPermission=" + requestedPermission + " permInfo=" + permInfo);
            int typeId = VivoPermissionType.getVPType(requestedPermission).getVPTypeId();
            if (vivoPermissionConfig.isRuntimePermission(permInfo)) {
                VivoPermissionService.printfQuatitiesLog("setNewAppPermission typeId = " + typeId + " permInfo.group=" + VivoPermissionUtils.getGroupOfPermission(permInfo) + " supportRT=" + supportRT);
                if (VivoPermissionService.needHandleGroup(requestedPermission) && vpg2.getValue().equals(VivoPermissionUtils.getGroupOfPermission(permInfo))) {
                    if (supportRT) {
                        vivoPermissionConfig.setRuntimePermission(packageInfo, packageInfo.requestedPermissionsFlags[i3], requestedPermission, i2);
                        vpg = vpg2;
                    } else {
                        vivoPermissionConfig.setOldAppPermission(packageInfo, requestedPermission, i2, true);
                        vpg = vpg2;
                    }
                } else if (i == typeId) {
                    if (i == 38) {
                        if (targetSDK >= 31 && supportRT) {
                            vivoPermissionConfig.setRuntimePermission(packageInfo, packageInfo.requestedPermissionsFlags[i3], requestedPermission, i2);
                            vpg = vpg2;
                        } else {
                            int userId = ActivityManager.getCurrentUser();
                            vpg = vpg2;
                            if (getPermissionManager().checkPackageNamePermission(requestedPermission, packageInfo.packageName, vivoPermissionConfig.mContext.getDeviceId(), userId) != 0) {
                                vivoPermissionConfig.setRuntimePermission(packageInfo, packageInfo.requestedPermissionsFlags[i3], requestedPermission, i2);
                            }
                            vivoPermissionConfig.setOldAppPermission(packageInfo, requestedPermission, i2, true);
                        }
                    } else {
                        vpg = vpg2;
                        if (supportRT) {
                            vivoPermissionConfig.setRuntimePermission(packageInfo, packageInfo.requestedPermissionsFlags[i3], requestedPermission, i2);
                            isDone = true;
                        } else {
                            vivoPermissionConfig.setOldAppPermission(packageInfo, requestedPermission, i2, true);
                        }
                    }
                } else {
                    vpg = vpg2;
                    if ((i == 12 && requestedPermission.equals("android.permission.ACCESS_BACKGROUND_LOCATION")) || (i == 35 && requestedPermission.equals("android.permission.BODY_SENSORS_BACKGROUND"))) {
                        if (supportRT) {
                            vivoPermissionConfig.setRuntimePermission(packageInfo, packageInfo.requestedPermissionsFlags[i3], requestedPermission, (i2 & 15) == 1 ? 1 : 3);
                            isDone = true;
                        } else {
                            vivoPermissionConfig.setOldAppPermission(packageInfo, requestedPermission, i2, true);
                        }
                    } else if (i == 12 && requestedPermission.equals("android.permission.ACCESS_COARSE_LOCATION")) {
                        if (supportRT) {
                            vivoPermissionConfig.setRuntimePermission(packageInfo, packageInfo.requestedPermissionsFlags[i3], requestedPermission, i2);
                            isDone = true;
                        } else {
                            vivoPermissionConfig.setOldAppPermission(packageInfo, requestedPermission, i2, true);
                        }
                    }
                }
            } else {
                vpg = vpg2;
                if (i == typeId) {
                    String appOp = AppOpsManager.permissionToOp(requestedPermission);
                    boolean granted = (i2 & 15) == 1;
                    VivoPermissionService.printfQuatitiesLog("begin to setappops perm: " + requestedPermission + ", appops: " + appOp);
                    int uid = packageInfo.applicationInfo.uid;
                    int uidMode = granted ? 0 : 1;
                    if (vivoPermissionConfig.mAppopsManager != null) {
                        if (appOp != null) {
                            int curMode = vivoPermissionConfig.mAppopsManager.checkOpNoThrow(appOp, uid, packageInfo.packageName);
                            if (curMode != uidMode) {
                                vivoPermissionConfig.mAppopsManager.setUidMode(appOp, uid, 0);
                            }
                        } else if (typeId == VivoPermissionType.CHANGE_WIFI_STATE.getVPTypeId()) {
                            vivoPermissionConfig.mAppopsManager.setMode(71, uid, packageInfo.packageName, uidMode);
                        } else {
                            VivoPermissionType.WRITE_SMS.getVPTypeId();
                        }
                    }
                }
            }
            i3++;
            vivoPermissionConfig = this;
            i = vpTypeId;
            i2 = result;
            vpg2 = vpg;
        }
        return isDone;
    }

    /* JADX WARN: Removed duplicated region for block: B:94:0x0247  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void setRuntimePermission(android.content.pm.PackageInfo r23, int r24, java.lang.String r25, int r26) {
        /*
            Method dump skipped, instructions count: 764
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.security.server.VivoPermissionConfig.setRuntimePermission(android.content.pm.PackageInfo, int, java.lang.String, int):void");
    }

    public void grantAllRuntimePermissions(String packageName, boolean enable, int userId) {
        if (packageName != null && enable) {
            PackageInfo packageInfo = getPackageInfo(packageName, userId);
            if (packageInfo != null && packageInfo.applicationInfo != null && packageInfo.requestedPermissions != null) {
                boolean supportsRuntimePermissions = packageInfo.applicationInfo.targetSdkVersion > 22;
                VivoPermissionService.printfQuatitiesLog("grantAllRuntimePermissions packageName=" + packageInfo.packageName + " supportsRuntimePermissions=" + supportsRuntimePermissions);
                if (supportsRuntimePermissions) {
                    int permissionCount = packageInfo.requestedPermissions.length;
                    for (int i = 0; i < permissionCount; i++) {
                        String requestedPermission = packageInfo.requestedPermissions[i];
                        if (isRuntimePermission(requestedPermission)) {
                            if (isPermissionRestricted(requestedPermission)) {
                                this.mPackageManager.updatePermissionFlags(requestedPermission, packageName, 8192, 8192, UserHandle.of(0));
                            }
                            setRuntimePermission(packageInfo, packageInfo.requestedPermissionsFlags[i], requestedPermission, 1);
                        }
                    }
                    return;
                }
                int permissionCount2 = packageInfo.requestedPermissions.length;
                int uid = packageInfo.applicationInfo.uid;
                for (int i2 = 0; i2 < permissionCount2; i2++) {
                    String requestedPermission2 = packageInfo.requestedPermissions[i2];
                    if (isRuntimePermission(requestedPermission2)) {
                        String appOp = AppOpsManager.permissionToOp(requestedPermission2);
                        int permissionFlag = this.mPackageManager.getPermissionFlags(requestedPermission2, packageInfo.packageName, UserHandle.getUserHandleForUid(uid));
                        boolean reviewRequire = (permissionFlag & 64) != 0;
                        if (this.mAppopsManager != null && appOp != null) {
                            boolean appOpAllowed = this.mAppopsManager.unsafeCheckOpNoThrow(appOp, uid, packageInfo.packageName) == 0;
                            if (!appOpAllowed) {
                                this.mAppopsManager.setUidMode(appOp, uid, 0);
                            }
                        }
                        if (reviewRequire) {
                            this.mPackageManager.updatePermissionFlags(requestedPermission2, packageInfo.packageName, 64, 0, UserHandle.getUserHandleForUid(uid));
                        }
                    }
                }
            }
        }
    }

    public void setOldAppPermission(PackageInfo packageInfo, String perm, int result, boolean nedGrant) {
        Object obj;
        Object obj2;
        String appOp = AppOpsManager.permissionToOp(perm);
        int uid = packageInfo.applicationInfo.uid;
        int permissionFlag = this.mPackageManager.getPermissionFlags(perm, packageInfo.packageName, UserHandle.getUserHandleForUid(uid));
        boolean reviewRequire = (permissionFlag & 64) != 0;
        boolean shouldRevokeCompat = (permissionFlag & 8) != 0;
        boolean granted = (result & 15) == 1 || (result & 15) == 7;
        boolean onlyForground = (result & 15) == 5;
        VivoPermissionService.printfQuatitiesLog("setOldAppPermission appOp=" + appOp + "result: " + result + ", reviewRequire: " + reviewRequire + ", perm: " + perm);
        if (reviewRequire) {
            obj = "android.permission.READ_EXTERNAL_STORAGE";
            obj2 = "android.permission.WRITE_EXTERNAL_STORAGE";
            this.mPackageManager.updatePermissionFlags(perm, packageInfo.packageName, 64, 0, UserHandle.getUserHandleForUid(uid));
            if (obj.equals(perm) || obj2.equals(perm)) {
                this.mPackageManager.updatePermissionFlags("android.permission.READ_MEDIA_AUDIO", packageInfo.packageName, 64, 0, UserHandle.getUserHandleForUid(uid));
                this.mPackageManager.updatePermissionFlags("android.permission.READ_MEDIA_VIDEO", packageInfo.packageName, 64, 0, UserHandle.getUserHandleForUid(uid));
                this.mPackageManager.updatePermissionFlags("android.permission.READ_MEDIA_IMAGES", packageInfo.packageName, 64, 0, UserHandle.getUserHandleForUid(uid));
            }
        } else {
            obj = "android.permission.READ_EXTERNAL_STORAGE";
            obj2 = "android.permission.WRITE_EXTERNAL_STORAGE";
        }
        if (this.mAppopsManager != null && appOp != null) {
            boolean appOpAllowed = this.mAppopsManager.checkOpNoThrow(appOp, uid, packageInfo.packageName) == 0;
            boolean appOpForground = this.mAppopsManager.unsafeCheckOpRaw(appOp, uid, packageInfo.packageName) == 4;
            if (granted) {
                if (!appOpAllowed) {
                    this.mAppopsManager.setUidMode(appOp, uid, 0);
                    if (obj.equals(perm) || obj2.equals(perm)) {
                        this.mAppopsManager.setUidMode(81, uid, 0);
                        this.mAppopsManager.setUidMode(83, uid, 0);
                        this.mAppopsManager.setUidMode(85, uid, 0);
                    }
                }
                if (shouldRevokeCompat) {
                    this.mPackageManager.updatePermissionFlags(perm, packageInfo.packageName, 8, 0, UserHandle.getUserHandleForUid(uid));
                    if (obj.equals(perm) || obj2.equals(perm)) {
                        this.mPackageManager.updatePermissionFlags("android.permission.READ_MEDIA_AUDIO", packageInfo.packageName, 8, 0, UserHandle.getUserHandleForUid(uid));
                        this.mPackageManager.updatePermissionFlags("android.permission.READ_MEDIA_VIDEO", packageInfo.packageName, 8, 0, UserHandle.getUserHandleForUid(uid));
                        this.mPackageManager.updatePermissionFlags("android.permission.READ_MEDIA_IMAGES", packageInfo.packageName, 8, 0, UserHandle.getUserHandleForUid(uid));
                        return;
                    }
                    return;
                }
                return;
            }
            if (onlyForground) {
                int typeId = VivoPermissionType.getVPType(perm).getVPTypeId();
                if (typeId != 12 && typeId != 37) {
                    VivoPermissionService.printfQuatitiesLog("GRANTED_FG is used for location permission, but not others");
                    return;
                }
                if (!appOpForground) {
                    VivoPermissionService.printfQuatitiesLog("begin to set foreground, uid: " + uid + ", appops: " + appOp);
                    this.mAppopsManager.setUidMode(appOp, uid, 4);
                }
                if (shouldRevokeCompat) {
                    this.mPackageManager.updatePermissionFlags(perm, packageInfo.packageName, 8, 0, UserHandle.getUserHandleForUid(uid));
                    return;
                }
                return;
            }
            if ((appOpAllowed || appOpForground) && nedGrant) {
                this.mAppopsManager.setUidMode(appOp, uid, 1);
                if (obj.equals(perm) || obj2.equals(perm)) {
                    this.mAppopsManager.setUidMode(81, uid, 1);
                    this.mAppopsManager.setUidMode(83, uid, 1);
                    this.mAppopsManager.setUidMode(85, uid, 1);
                }
            }
            if (!shouldRevokeCompat) {
                this.mPackageManager.updatePermissionFlags(perm, packageInfo.packageName, 8, 8, UserHandle.getUserHandleForUid(uid));
                if (obj.equals(perm) || obj2.equals(perm)) {
                    this.mPackageManager.updatePermissionFlags("android.permission.READ_MEDIA_AUDIO", packageInfo.packageName, 8, 8, UserHandle.getUserHandleForUid(uid));
                    this.mPackageManager.updatePermissionFlags("android.permission.READ_MEDIA_VIDEO", packageInfo.packageName, 8, 8, UserHandle.getUserHandleForUid(uid));
                    this.mPackageManager.updatePermissionFlags("android.permission.READ_MEDIA_IMAGES", packageInfo.packageName, 8, 8, UserHandle.getUserHandleForUid(uid));
                    return;
                }
                return;
            }
            return;
        }
        if ("android.permission.ACCESS_BACKGROUND_LOCATION".equals(perm) || "android.permission.BODY_SENSORS_BACKGROUND".equals(perm)) {
            if (granted) {
                if (shouldRevokeCompat) {
                    this.mPackageManager.updatePermissionFlags(perm, packageInfo.packageName, 8, 0, UserHandle.getUserHandleForUid(uid));
                }
            } else if (!shouldRevokeCompat) {
                this.mPackageManager.updatePermissionFlags(perm, packageInfo.packageName, 8, 8, UserHandle.getUserHandleForUid(uid));
            }
        }
    }

    private void handleVpiList(List<VivoPermissionInfo> vpis, boolean nedfixed, int userId) {
        if (vpis == null) {
            return;
        }
        for (VivoPermissionInfo vpi : vpis) {
            long identity = Binder.clearCallingIdentity();
            try {
                handleRuntimePermission(vpi.getPackageName(), nedfixed, userId);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }
    }

    private boolean isPermissionRestricted(String name) {
        try {
            return this.mPackageManager.getPermissionInfo(name, 0).isRestricted();
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private SparseArray<ArrayList<VivoPermissionInfo>> getPermissionList(int userId) {
        synchronized (this.mPermissionLists) {
            if (this.mPermissionLists.get(userId) == null) {
                SparseArray<ArrayList<VivoPermissionInfo>> permissionList = new SparseArray<>(51);
                this.mPermissionLists.put(userId, permissionList);
                return permissionList;
            }
            return this.mPermissionLists.get(userId);
        }
    }

    private List<VivoPermissionInfo> getTrustedList(int userId) {
        synchronized (this.mTrustedAppLists) {
            if (this.mTrustedAppLists.get(userId) == null) {
                List<VivoPermissionInfo> list = new ArrayList<>();
                this.mTrustedAppLists.put(userId, list);
                return list;
            }
            return this.mTrustedAppLists.get(userId);
        }
    }

    private List<VivoPermissionInfo> getMonitorList(int userId) {
        synchronized (this.mMonitorAppLists) {
            if (this.mMonitorAppLists.get(userId) == null) {
                List<VivoPermissionInfo> list = new ArrayList<>();
                this.mMonitorAppLists.put(userId, list);
                return list;
            }
            return this.mMonitorAppLists.get(userId);
        }
    }

    private HashMap<String, VivoPermissionInfo> getPermissionMap(int userId) {
        synchronized (this.mPermissionMaps) {
            if (this.mPermissionMaps.get(userId) == null) {
                HashMap<String, VivoPermissionInfo> map = new HashMap<>();
                this.mPermissionMaps.put(userId, map);
                return map;
            }
            return this.mPermissionMaps.get(userId);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public VivoPermissionDataBase getVPDB(int userId) {
        synchronized (this.mVPDBs) {
            if (this.mVPDBs.get(userId) == null) {
                VivoPermissionDataBase vpdb = new VivoPermissionDataBase(this.mContext, userId);
                this.mVPDBs.put(userId, vpdb);
                return vpdb;
            }
            return this.mVPDBs.get(userId);
        }
    }

    private HashMap<String, String> getBuiltInThirdPartMap(int userId) {
        synchronized (this.mBuiltInThirdPartMaps) {
            if (this.mBuiltInThirdPartMaps.get(userId) == null) {
                HashMap<String, String> map = new HashMap<>();
                this.mBuiltInThirdPartMaps.put(userId, map);
                return map;
            }
            return this.mBuiltInThirdPartMaps.get(userId);
        }
    }

    private ArrayList<VivoPermissionInfo> getRemovedAppList(int userId) {
        synchronized (this.mRemovedAppLists) {
            if (this.mRemovedAppLists.get(userId) == null) {
                ArrayList<VivoPermissionInfo> list = new ArrayList<>();
                this.mRemovedAppLists.put(userId, list);
                return list;
            }
            return this.mRemovedAppLists.get(userId);
        }
    }

    private ArrayList<String> getAppWhiteList(int userId) {
        synchronized (this.mAppWhiteLists) {
            if (this.mAppWhiteLists.get(userId) == null) {
                ArrayList<String> list = new ArrayList<>();
                this.mAppWhiteLists.put(userId, list);
                return list;
            }
            return this.mAppWhiteLists.get(userId);
        }
    }

    public void startWatchingOpStarted() {
        VivoPermissionService.printfQuatitiesLog("start listen");
        if (this.mPermissionRecordListener == null) {
            this.mPermissionRecordListener = new AppPermissionRecordListener(this.mContext, this.mHandler, this.mVPS);
        }
        this.mAppopsManager.startWatchingStarted(this.watchStartOps, this.mPermissionRecordListener);
    }

    public void stopWatchingOpStarted() {
        VivoPermissionService.printfQuatitiesLog("stop listen");
        this.mAppopsManager.stopWatchingStarted(this.mPermissionRecordListener);
    }

    public void startWatchingNote() {
        VivoPermissionService.printfQuatitiesLog("start note listen");
        this.mAppopsManager.startWatchingNoted(this.watchNoteOps, this.mPermissionRecordListener);
    }

    public void stoptWatchingNote() {
        VivoPermissionService.printfQuatitiesLog("stop note listen");
        if (this.mPermissionRecordListener == null) {
            return;
        }
        this.mAppopsManager.stopWatchingNoted(this.mPermissionRecordListener);
    }

    public List<PermissionRecordInfo> queryByUid(int uid, String pkgName, long startTime, int limit, int offset) {
        return this.mPermissionRecordListener.queryByUid(uid, pkgName, startTime, limit, offset);
    }

    public List<PermissionRecordInfo> queryLimit(long startTime, int limit, int offset) {
        return this.mPermissionRecordListener.queryLimit(startTime, limit, offset);
    }

    public List<PermissionRecordInfo> queryByOps(int[] ops, long startTime, int limit, int offset) {
        return this.mPermissionRecordListener.queryByOps(ops, startTime, limit, offset);
    }

    public void deletePermissionRecordForUid(int uid) {
        this.mPermissionRecordListener.deletePermissionRecordForUid(uid);
    }

    public void deleteForOldData() {
        this.mPermissionRecordListener.deleteForOldData();
    }

    public void deleteRecord(int op, String packageName, int userId) {
        this.mPermissionRecordListener.deleteRecord(op, packageName, userId);
    }

    public void deletePermissionRecordForPackageName(String packageName) {
        this.mPermissionRecordListener.deletePermissionRecordForPackageName(packageName);
    }

    public int countByUid(int uid, String pkgName, long startTime) {
        return this.mPermissionRecordListener.countByUid(uid, pkgName, startTime);
    }

    public void noteScreenShot(int uid, String packageName, int result) {
        this.mPermissionRecordListener.onOpNoted(50, uid, packageName, null, 0, result);
    }

    public void notePermissionRecord(int uid, String packageName, int result, int code) {
        this.mPermissionRecordListener.onOpNoted(code, uid, packageName, null, 0, result);
    }

    public void setPermissionConfig(final int op, final int result, final int userId) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionConfig.5
            @Override // java.lang.Runnable
            public void run() {
                try {
                    VivoPermissionConfig.this.mPermissionConfigDB.savePermissionConfig(op, result, userId);
                    synchronized (VivoPermissionConfig.this.mPermissionConfigsMap) {
                        if (VivoPermissionConfig.this.mPermissionConfigsMap.get(Integer.valueOf(userId)) != null) {
                            ((HashMap) VivoPermissionConfig.this.mPermissionConfigsMap.get(Integer.valueOf(userId))).put(Integer.valueOf(op), Integer.valueOf(result));
                        }
                    }
                } catch (SQLiteException e) {
                    e.printStackTrace();
                }
            }
        });
    }

    public HashMap<Integer, Integer> getPermissionConfig(int userId) {
        HashMap<Integer, Integer> permissionConfig;
        new HashMap();
        synchronized (this.mPermissionConfigsMap) {
            permissionConfig = this.mPermissionConfigsMap.get(Integer.valueOf(userId));
        }
        return permissionConfig;
    }

    public void setIsOnetime(String packageName, boolean isOnetime, int userId, int vpTypeId) {
        synchronized (mVPILock) {
            VivoPermissionInfo vpi = getPermissionMap(userId).get(packageName);
            if (vpi == null) {
                return;
            }
            vpi.setIsOnetime(isOnetime, vpTypeId);
        }
    }

    public void removeOneTimePermission(String packageName, int uid, int typeId, int userId) {
        int result = 0;
        synchronized (mVPILock) {
            VivoPermissionInfo vpi = getPermissionMap(userId).get(packageName);
            if (vpi != null) {
                result = vpi.getPermissionResult(typeId);
            }
            boolean isOneTime = 6 == result;
            if (isOneTime) {
                if (vpi == null) {
                } else {
                    vpi.setIsOnetime(false, typeId);
                }
            }
        }
    }

    public boolean checkIsOneTime(String packageName, String permission, int userId) {
        synchronized (mVPILock) {
            VivoPermissionInfo vpi = getPermissionMap(userId).get(packageName);
            if (vpi == null) {
                return false;
            }
            boolean isOneTime = vpi.getIsOnetime(VivoPermissionType.getVPType(permission).getVPTypeId());
            return isOneTime;
        }
    }

    public void setXspacePrivacy(final String func, final boolean enable) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionConfig.6
            @Override // java.lang.Runnable
            public void run() {
                try {
                    int userId = UserHandle.getUserId(Binder.getCallingUid());
                    VivoPermissionConfig.this.mSensorPrivacyDB.setXspacePrivacy(func, String.valueOf(enable), userId);
                } catch (SQLiteException e) {
                    e.printStackTrace();
                }
            }
        });
    }

    public void setMainSpacePrivacy(final String func, final boolean enable) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionConfig.7
            @Override // java.lang.Runnable
            public void run() {
                try {
                    int userId = UserHandle.getUserId(Binder.getCallingUid());
                    VivoPermissionConfig.this.mSensorPrivacyDB.setMainSpacePrivacy(func, String.valueOf(enable), userId);
                } catch (SQLiteException e) {
                    e.printStackTrace();
                }
            }
        });
    }

    public boolean isSensorPrivacyEnabled(int uid, String packageName) {
        boolean xEnabled;
        boolean mainEnabled;
        int serverUid = Binder.getCallingUid();
        int userId = UserHandle.getUserId(uid);
        VivoPermissionService.printfQuatitiesLog("isSensorPrivacyEnabled serverUid = " + serverUid + " uid = " + uid + " packageName = " + packageName);
        boolean isSensorPrivacyEnabled = true;
        long identity = Binder.clearCallingIdentity();
        try {
            try {
                int systemUserId = ActivityManager.getCurrentUser();
                switch (serverUid) {
                    case AUDIO_UID /* 1041 */:
                        xEnabled = this.mSensorPrivacyDB.isXspaceSensorPrivacyEnabled("audio", systemUserId);
                        boolean mainEnabled2 = this.mSensorPrivacyDB.isMainSpaceSensorPrivacyEnabled("audio", systemUserId);
                        mainEnabled = mainEnabled2;
                        break;
                    case CAEMRA_UID /* 1047 */:
                        xEnabled = this.mSensorPrivacyDB.isXspaceSensorPrivacyEnabled("camera", systemUserId);
                        boolean mainEnabled3 = this.mSensorPrivacyDB.isMainSpaceSensorPrivacyEnabled("camera", systemUserId);
                        mainEnabled = mainEnabled3;
                        break;
                    default:
                        xEnabled = this.mSensorPrivacyDB.isXspaceSensorPrivacyEnabled("location", systemUserId);
                        mainEnabled = this.mSensorPrivacyDB.isMainSpaceSensorPrivacyEnabled("location", systemUserId);
                        break;
                }
                boolean z = true;
                if (this.mPackageManager.getVHiddenApplicaiton(packageName, userId) == 1 && userId != 666) {
                    z = false;
                }
                boolean isHiddenApp = z;
                VivoPermissionService.printfQuatitiesLog("xEnabled = " + xEnabled + " mainEnabled = " + mainEnabled + " isHiddenApp = " + isHiddenApp);
                if (!xEnabled && isHiddenApp && mainEnabled) {
                    isSensorPrivacyEnabled = false;
                } else {
                    isSensorPrivacyEnabled = true;
                }
                VivoPermissionService.printfQuatitiesLog("isSensorPrivacyEnabled = " + isSensorPrivacyEnabled);
                if (!isSensorPrivacyEnabled) {
                    this.mVPS.NotifyNotification(packageName, serverUid, xEnabled, mainEnabled);
                }
            } catch (IllegalArgumentException e) {
                VivoPermissionService.printfError("error " + e);
            }
            return isSensorPrivacyEnabled;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    private void setUserSensorPrivacy(final int userId) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionConfig.8
            @Override // java.lang.Runnable
            public void run() {
                try {
                    VivoPermissionConfig.this.mSensorPrivacyDB.setUserSensorPrivacy(userId);
                } catch (SQLiteException e) {
                    e.printStackTrace();
                }
            }
        });
    }

    private void setUserPermissionConfig(final int userId) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionConfig.9
            @Override // java.lang.Runnable
            public void run() {
                try {
                    VivoPermissionConfig.this.mPermissionConfigDB.setUserPermissionConfig(userId);
                    HashMap<Integer, Integer> permissionConfigMap = VivoPermissionConfig.this.mPermissionConfigDB.getUserPermissionConfig(userId);
                    synchronized (VivoPermissionConfig.this.mPermissionConfigsMap) {
                        VivoPermissionConfig.this.mPermissionConfigsMap.put(Integer.valueOf(userId), permissionConfigMap);
                    }
                } catch (SQLiteException e) {
                    e.printStackTrace();
                }
            }
        });
    }

    private void removeUserSensorPrivacy(final int userId) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionConfig.10
            @Override // java.lang.Runnable
            public void run() {
                try {
                    VivoPermissionConfig.this.mSensorPrivacyDB.removeUserSensorPrivacy(userId);
                } catch (SQLiteException e) {
                    e.printStackTrace();
                }
            }
        });
    }

    private void removeUserPermissionConfig(final int userId) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionConfig.11
            @Override // java.lang.Runnable
            public void run() {
                try {
                    VivoPermissionConfig.this.mPermissionConfigDB.removeUserPermissionConfig(userId);
                    synchronized (VivoPermissionConfig.this.mPermissionConfigsMap) {
                        VivoPermissionConfig.this.mPermissionConfigsMap.remove(Integer.valueOf(userId));
                    }
                } catch (SQLiteException e) {
                    e.printStackTrace();
                }
            }
        });
    }

    private static boolean checkXspaceEnable(Context context) {
        int isEnable = 0;
        try {
            Bundle bundle = context.getContentResolver().call(Uri.parse("content://com.vivo.xspace.dataprovider"), "method_xspace_func_enable", (String) null, (Bundle) null);
            if (bundle != null) {
                isEnable = bundle.getInt("xspace_state_func_enable", 0);
            }
            if (isEnable == 0) {
                return false;
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isXspaceSensorPrivacyEnabled(String func) {
        int uid = Binder.getCallingUid();
        int userId = UserHandle.getUserId(uid);
        return this.mSensorPrivacyDB.isXspaceSensorPrivacyEnabled(func, userId);
    }

    public boolean isMainSpaceSensorPrivacyEnabled(String func) {
        int uid = Binder.getCallingUid();
        int userId = UserHandle.getUserId(uid);
        return this.mSensorPrivacyDB.isMainSpaceSensorPrivacyEnabled(func, userId);
    }

    private void initThemeIconManager() {
        VivoFrameworkFactory vivoFrameworkFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
        if (vivoFrameworkFactory != null) {
            this.mThemeIconManager = vivoFrameworkFactory.getThemeIconManager();
        }
    }

    private void registerSystemColorWheelChangeObserver(int userId) {
        try {
            if (this.mThemeIconManager != null) {
                this.mThemeIconManager.registerSystemColorWheelChangeListener(this.mSystemColorWheelListenerMap.get(Integer.valueOf(userId)));
            }
        } catch (Exception e) {
            String str = "registerSystemColorWheelChangeObserver " + e;
        }
    }

    private void unregisterSystemColorWheelChangeObserver(int userId) {
        try {
            if (this.mThemeIconManager != null) {
                this.mThemeIconManager.unregisterSystemColorWheelChangeListener(this.mSystemColorWheelListenerMap.get(Integer.valueOf(userId)));
            }
        } catch (Exception e) {
            String str = "unregisterSystemColorWheelChangeObserver " + e;
        }
    }

    public int getSystemColorMode(boolean isNightMode) {
        int userId = ActivityManager.getCurrentUser();
        if (this.mSystemColorMap.containsKey(Integer.valueOf(userId))) {
            ConcurrentHashMap<Integer, Integer> systemColorMap = this.mSystemColorMap.get(Integer.valueOf(userId));
            if (isNightMode) {
                if (systemColorMap.containsKey(1)) {
                    return systemColorMap.get(1).intValue();
                }
                int[] colorWheel = this.mThemeIconManager.getSystemColorWheelIntArray();
                return colorWheel[1];
            }
            if (systemColorMap.containsKey(2)) {
                return systemColorMap.get(2).intValue();
            }
            int[] colorWheel2 = this.mThemeIconManager.getSystemColorWheelIntArray();
            return colorWheel2[2];
        }
        boolean isEnable = this.mThemeIconManager.isEnableSystemColorMode();
        if (isEnable) {
            if (isNightMode) {
                int[] colorWheel3 = this.mThemeIconManager.getSystemColorWheelIntArray();
                return colorWheel3[1];
            }
            int[] colorWheel4 = this.mThemeIconManager.getSystemColorWheelIntArray();
            return colorWheel4[2];
        }
        return Color.parseColor("#ff579CF8");
    }

    public void systemColorWheelChangeObserverInit(final int userId) {
        if (isValidUserId(userId)) {
            SystemColorWheelListener systemColorWheelListener = new SystemColorWheelListener() { // from class: com.vivo.services.security.server.VivoPermissionConfig.12
                public void onSystemColorWheelChanged(final int mode, final int[] colorWheel) throws RemoteException {
                    Handler handler = new Handler(Looper.getMainLooper());
                    handler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionConfig.12.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoPermissionService.printfInfo("System Color Wheel Changed, mode: " + mode + ", userId: " + userId);
                            ConcurrentHashMap<Integer, Integer> systemColorMap = new ConcurrentHashMap<>();
                            UiModeManager uiModeManager = (UiModeManager) VivoPermissionConfig.this.mContext.getSystemService("uimode");
                            if (mode != -1 && mode != 0) {
                                if (uiModeManager != null && uiModeManager.getNightMode() == 2) {
                                    systemColorMap.put(1, Integer.valueOf(colorWheel[1]));
                                } else {
                                    systemColorMap.put(2, Integer.valueOf(colorWheel[2]));
                                }
                            } else {
                                systemColorMap.put(1, Integer.valueOf(Color.parseColor("#ff579CF8")));
                                systemColorMap.put(2, Integer.valueOf(Color.parseColor("#ff579CF8")));
                            }
                            VivoPermissionConfig.this.mSystemColorMap.put(Integer.valueOf(userId), systemColorMap);
                        }
                    });
                }
            };
            this.mSystemColorWheelListenerMap.put(Integer.valueOf(userId), systemColorWheelListener);
            registerSystemColorWheelChangeObserver(userId);
        }
    }

    private PermissionManager getPermissionManager() {
        if (this.mPermissionManager == null) {
            this.mPermissionManager = (PermissionManager) this.mContext.getSystemService(PermissionManager.class);
        }
        return this.mPermissionManager;
    }

    public void updateForPackageDataCleared(String packageName, int userId) {
        synchronized (mVPILock) {
            VivoPermissionInfo vpi = parseDefaultPackagePermission(packageName, false, userId);
            removePackageFromList(packageName, userId);
            addPackageToList(vpi, userId);
            handleRuntimePermission(packageName, false, userId);
            saveVPIToDB(vpi, true, userId);
        }
    }

    public int getBlankPermissionMode(String packageName, String permName, int userId) {
        int typeId = VivoPermissionType.getVPType(permName).getVPTypeId();
        int result = 2097152;
        VivoPermissionInfo vpi = getAppPermission(packageName, userId);
        if (vpi != null) {
            result = vpi.getBlankPermissionMode(typeId);
        }
        VivoPermissionService.printfDebug("get blank permission mode, packageName: " + packageName + ", permName: " + permName + ", userId: " + userId + ", result: " + result);
        return result;
    }

    public void saveBlankPermission(String packageName, int vpTypeId, int result, int userId) {
        VivoPermissionInfo vpi = getAppPermission(packageName, userId);
        if (vpi != null) {
            synchronized (mVPILock) {
                vpi.setBlankPermissionMode(vpTypeId, result);
            }
            saveVPIToDB(vpi, true, userId);
        }
    }

    private void configDefaultBlankPermissionResults(VivoPermissionInfo vpi, int typeId) {
        if (mBlankPermissionTypeId.contains(Integer.valueOf(typeId)) && VivoPermissionManager.getInstance().isSupportNewBlankPermission()) {
            vpi.setBlankPermissionMode(typeId, 2097152);
        }
    }
}
