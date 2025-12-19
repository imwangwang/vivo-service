package com.android.server.wm;

import android.app.AppGlobals;
import android.app.ProfilerInfo;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentProvider;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ParceledListSlice;
import android.content.pm.ResolveInfo;
import android.hardware.graphics.common.V1_0.BufferUsage;
import android.net.Uri;
import android.os.Binder;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.UserManager;
import android.text.TextUtils;
import com.vivo.common.doubleinstance.DoubleInstanceConfig;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.services.vboost.VBoostConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import vivo.util.CloneUserUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoCloneAppManagerServiceImpl implements IVivoCloneAppManagerService {
    private static final String ACTION_SHOW_SHARE_BOX = "android.intent.action.CHOOSER_DOUBLE_APP";
    private static final String ACTION_WEIBO_SDK_REQ = "com.sina.weibo.sdk.action.ACTION_SDK_REQ_ACTIVITY";
    private static final int CLONE_USER_ID = 999;
    private static final String CROP_ACTION = "com.android.camera.action.CROP";
    private static final String EXTRA_CACHED_USERID = "android.intent.extra.clone_cached_userId";
    private static final String EXTRA_CALLING_RELATION = "calling_relation";
    private static final String EXTRA_CROSS_USER_STATE = "clone_cross_state";
    private static final String EXTRA_IS_FROM_SHARE_BOX = "android.intent.extra.from_share_box";
    private static final String EXTRA_IS_SHARE_BOX_AGAIN = "android.intent.extra.show_share_box_again";
    private static final ArrayList<String> FIX_URI_BLACK_LIST;
    private static final boolean IS_ABOVE_OS4_1;
    private static final boolean IS_OVERSEAS = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, "unknown").toLowerCase().trim().equals("yes");
    private static final int MAX_CACHE_SIZE = 50;
    private static final String PACKAGE_ALIPAY = "com.eg.android.AlipayGphone";
    public static final ArrayList<String> REQUIRED_BASIC_APPS;
    private static final String RESOLVER_PKG_NAME = "com.android.intentresolver";
    private static final String SELECT_BOX_CLASS_NAME = "com.vivo.doubleinstance.DoubleAppResolverActivity";
    private static final String SELECT_BOX_PKG_NAME = "com.vivo.doubleinstance";
    private static final ArrayList<String> SHARE_ACTION_LIST;
    private static final String TAG = "VivoCloneAppManagerServiceImpl";
    private static final String XSPACE_LAUNCHER_ACTIVITY;
    private static final String XSPACE_LAUNCHER_PKG;
    private static IntentFilter mSkipCloneUserIntentFilter;
    private static VivoCloneAppManagerServiceImpl mVivoCloneAppManagerServiceImpl;
    private static ArrayList<String> notRecordCalledPkgList;
    private static ArrayList<String> notRecordCallingPkgList;
    private static final HashMap<String, Integer> sCallbackUserMapCache;
    private Context mContext;
    private DoubleInstanceConfig mDoubleInstanceConfig;
    private UserManager mUserManager;
    private ArrayList<String> mInstalledClonePkgList = new ArrayList<>();
    private volatile List<String> mLikeLauncherPkgNames = new ArrayList();
    private final PackageChangedListener mPackageChangedListener = new PackageChangedListener();
    private CopyOnWriteArrayList<String> mSupportedAppPackageName = new CopyOnWriteArrayList<>();
    private CopyOnWriteArrayList<String> mBlackAppPackageName = new CopyOnWriteArrayList<>();
    private CopyOnWriteArrayList<String> mPackageWithoutChooser = new CopyOnWriteArrayList<>();
    private final DoubleInstanceConfig.ConfigChange sConfigChange = new DoubleInstanceConfig.ConfigChange() { // from class: com.android.server.wm.VivoCloneAppManagerServiceImpl.1
        public void updateData() {
            VivoCloneAppManagerServiceImpl.this.getDoubleInstanceConfigData();
        }
    };

    static {
        IS_ABOVE_OS4_1 = Float.parseFloat(SystemProperties.get("ro.vivo.os.version", "unknown")) > 14.0f;
        XSPACE_LAUNCHER_PKG = IS_ABOVE_OS4_1 ? "com.vivo.privacylauncher" : "com.bbk.launcher2";
        XSPACE_LAUNCHER_ACTIVITY = IS_ABOVE_OS4_1 ? "com.vivo.privacylauncher.VirtualSystemLauncher" : "com.bbk.virtualsystem.VirtualSystemLauncher";
        REQUIRED_BASIC_APPS = CloneUserUtils.REQUIRED_APPS_PACKAGE_LIST;
        FIX_URI_BLACK_LIST = CloneUserUtils.CLONE_NOT_AUTHORITY_LIST;
        SHARE_ACTION_LIST = new ArrayList<>();
        sCallbackUserMapCache = new HashMap<>();
        notRecordCallingPkgList = new ArrayList<>();
        notRecordCalledPkgList = new ArrayList<>();
        mSkipCloneUserIntentFilter = new IntentFilter();
        SHARE_ACTION_LIST.add("android.intent.action.SEND");
        SHARE_ACTION_LIST.add("android.intent.action.SEND_MULTIPLE");
        notRecordCallingPkgList.add("com.tencent.mm");
        notRecordCallingPkgList.add("com.tencent.mobileqq");
        notRecordCallingPkgList.add("com.vivo.sdkplugin");
        notRecordCalledPkgList.add("com.vivo.sdkplugin");
        mSkipCloneUserIntentFilter.addAction("android.settings.LOCATION_SOURCE_SETTINGS");
    }

    private class PackageChangedListener extends BroadcastReceiver {
        private PackageChangedListener() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            int userId = intent.getIntExtra("android.intent.extra.user_handle", ProcessList.INVALID_ADJ);
            if (userId != 999) {
                VSlog.w(VivoCloneAppManagerServiceImpl.TAG, "PackageChangedListener onReceive userId :" + userId);
                return;
            }
            String action = intent.getAction();
            Uri uri = intent.getData();
            String packageName = uri != null ? uri.getSchemeSpecificPart() : null;
            if (TextUtils.isEmpty(packageName) || !VivoCloneAppManagerServiceImpl.this.isSupportedPkg(packageName)) {
                VSlog.w(VivoCloneAppManagerServiceImpl.TAG, "PackageChangedListener onReceive skip packageName:" + packageName);
                return;
            }
            if (intent.hasExtra("android.intent.extra.REPLACING")) {
                VSlog.w(VivoCloneAppManagerServiceImpl.TAG, "package changed from update, packageName = " + packageName + ", action = " + action);
                return;
            }
            if ("android.intent.action.PACKAGE_ADDED".equals(action)) {
                if (VivoCloneAppManagerServiceImpl.IS_OVERSEAS || !VivoCloneAppManagerServiceImpl.this.isSystemApp(packageName)) {
                    VivoCloneAppManagerServiceImpl.this.addInstalledClonePkg(packageName);
                }
            } else if ("android.intent.action.PACKAGE_REMOVED_INTERNAL".equals(action)) {
                VivoCloneAppManagerServiceImpl.this.removeInstalledClonePkg(packageName);
            }
            synchronized (VivoCloneAppManagerServiceImpl.sCallbackUserMapCache) {
                if (!VivoCloneAppManagerServiceImpl.sCallbackUserMapCache.isEmpty()) {
                    VSlog.w(VivoCloneAppManagerServiceImpl.TAG, "PackageChangedListener clear sCallbackUserMapCache size  = " + VivoCloneAppManagerServiceImpl.sCallbackUserMapCache.size());
                    VivoCloneAppManagerServiceImpl.sCallbackUserMapCache.clear();
                }
            }
        }
    }

    public static VivoCloneAppManagerServiceImpl getInstance() {
        if (mVivoCloneAppManagerServiceImpl == null) {
            synchronized (VivoCloneAppManagerServiceImpl.class) {
                if (mVivoCloneAppManagerServiceImpl == null) {
                    mVivoCloneAppManagerServiceImpl = new VivoCloneAppManagerServiceImpl();
                }
            }
        }
        return mVivoCloneAppManagerServiceImpl;
    }

    private VivoCloneAppManagerServiceImpl() {
        this.mDoubleInstanceConfig = DoubleInstanceConfig.getInstance();
        VSlog.w(TAG, TAG);
        this.mDoubleInstanceConfig = DoubleInstanceConfig.getInstance();
        getDoubleInstanceConfigData();
        this.mDoubleInstanceConfig.registerConfigChangeListener(this.sConfigChange);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getDoubleInstanceConfigData() {
        ArrayList<String> doubleAppPkgNamesBlackList;
        ArrayList<String> doubleAppPkgNamesWhiteList = this.mDoubleInstanceConfig.getSupportedAppPackageName();
        if (doubleAppPkgNamesWhiteList != null && !doubleAppPkgNamesWhiteList.isEmpty()) {
            this.mSupportedAppPackageName.clear();
            this.mSupportedAppPackageName.addAll(doubleAppPkgNamesWhiteList);
            VSlog.w(TAG, "getDoubleInstanceConfigData mSupportedAppPackageName size = " + this.mSupportedAppPackageName.size());
        }
        if (!IS_OVERSEAS && (doubleAppPkgNamesBlackList = this.mDoubleInstanceConfig.getBlackAppPackageName()) != null && !doubleAppPkgNamesBlackList.isEmpty()) {
            this.mBlackAppPackageName.clear();
            this.mBlackAppPackageName.addAll(doubleAppPkgNamesBlackList);
            VSlog.w(TAG, "getDoubleInstanceConfigData mBlackAppPackageName size = " + this.mBlackAppPackageName.size());
        }
        ArrayList<String> doubleAppPackageWithoutChooserList = this.mDoubleInstanceConfig.getPackageWithoutChooser();
        if (doubleAppPackageWithoutChooserList != null && !doubleAppPackageWithoutChooserList.isEmpty()) {
            this.mPackageWithoutChooser.clear();
            this.mPackageWithoutChooser.addAll(doubleAppPackageWithoutChooserList);
            VSlog.w(TAG, "getDoubleInstanceConfigData mPackageWithoutChooser size = " + this.mPackageWithoutChooser.size());
        }
    }

    public void init(Context context) {
        this.mContext = context;
        initCloneAppList();
        this.mLikeLauncherPkgNames = getAllLauncherPkgs();
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.intent.action.PACKAGE_ADDED");
        filter.addAction("android.intent.action.PACKAGE_REMOVED_INTERNAL");
        filter.addDataScheme("package");
        this.mContext.registerReceiverAsUser(this.mPackageChangedListener, UserHandle.of(999), filter, null, null, 4);
        this.mUserManager = UserManager.get(this.mContext);
    }

    public boolean isCloneActive(int userId) {
        if (!isDoubleInstanceEnable() || this.mUserManager == null || !this.mUserManager.isDoubleAppUserExist()) {
            return false;
        }
        if (999 == userId || userId == 0) {
            return true;
        }
        return false;
    }

    private boolean isCrossUser(int callingUserId, int userId) {
        if (callingUserId != 0 || userId != 999) {
            if (callingUserId == 999 && userId == 0) {
                return true;
            }
            return false;
        }
        return true;
    }

    private void initCloneAppList() {
        List<PackageInfo> pkgInfoList = null;
        try {
            ParceledListSlice<PackageInfo> parceledList = AppGlobals.getPackageManager().getInstalledPackages(0L, 999);
            if (parceledList != null) {
                pkgInfoList = parceledList.getList();
            }
        } catch (RemoteException e) {
            VSlog.e(TAG, "initCloneAppList getInstalledPackages exception: " + e);
        }
        if (pkgInfoList != null) {
            for (PackageInfo packageInfo : pkgInfoList) {
                if (isSystemApp(packageInfo.applicationInfo) || REQUIRED_BASIC_APPS.contains(packageInfo.packageName)) {
                    VSlog.w(TAG, "initCloneAppList installed pkg not add mInstalledClonePkgList = " + packageInfo.packageName);
                } else {
                    VSlog.w(TAG, "initCloneAppList addInstalledClonePkg packageName = " + packageInfo.packageName);
                    addInstalledClonePkg(packageInfo.packageName);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isSystemApp(String packageName) {
        try {
            ApplicationInfo appInfo = AppGlobals.getPackageManager().getApplicationInfo(packageName, 0L, 999);
            return isSystemApp(appInfo);
        } catch (RemoteException e) {
            VSlog.e(TAG, "isSystemApp getApplicationInfo exception: " + e);
            return false;
        }
    }

    private boolean isSystemApp(ApplicationInfo appInfo) {
        return (appInfo == null || ((appInfo.flags & 1) == 0 && (appInfo.flags & 128) == 0 && appInfo.uid >= 10000)) ? false : true;
    }

    private boolean isInInstalledClonePkgList(String pkg, int callingUserId) {
        boolean isInstalledPkg = false;
        synchronized (this.mInstalledClonePkgList) {
            if (isSupportedPkg(pkg)) {
                isInstalledPkg = this.mInstalledClonePkgList.contains(pkg);
                if (!isInstalledPkg) {
                    isInstalledPkg = isDoubleAppPackageHiddenInVirtualSystem(pkg, callingUserId);
                    VSlog.i(TAG, "supportedAppList:" + pkg + " isInstalledInVirtualSystem:" + isInstalledPkg);
                }
                VSlog.i(TAG, "supportedAppList:" + pkg + " isInstalled:" + isInstalledPkg);
            } else {
                VSlog.i(TAG, "not in supportedAppList:" + pkg);
            }
        }
        return isInstalledPkg;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isSupportedPkg(String pkg) {
        return IS_OVERSEAS ? this.mSupportedAppPackageName != null && this.mSupportedAppPackageName.contains(pkg) : (this.mBlackAppPackageName == null || this.mBlackAppPackageName.contains(pkg) || REQUIRED_BASIC_APPS.contains(pkg)) ? false : true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addInstalledClonePkg(String pkg) {
        synchronized (this.mInstalledClonePkgList) {
            if (!this.mInstalledClonePkgList.contains(pkg)) {
                this.mInstalledClonePkgList.add(pkg);
                VSlog.i(TAG, "add installed pkg " + pkg);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeInstalledClonePkg(String pkg) {
        synchronized (this.mInstalledClonePkgList) {
            if (this.mInstalledClonePkgList.contains(pkg)) {
                this.mInstalledClonePkgList.remove(pkg);
                VSlog.i(TAG, "remove installed pkg " + pkg);
            }
        }
    }

    private String getPkgFromIntent(Intent intent) {
        ComponentName componentName;
        String targetPkg = intent.getPackage();
        if (targetPkg == null && (componentName = intent.getComponent()) != null) {
            return componentName.getPackageName();
        }
        return targetPkg;
    }

    private boolean isAppSelfCalling(String callingPackage, String targetPackage) {
        if (TextUtils.isEmpty(callingPackage)) {
            return true;
        }
        VSlog.d(TAG, "isAppSelfCalling callingPackage : " + callingPackage + " targetPackage: " + targetPackage);
        return TextUtils.equals(callingPackage, targetPackage) && !RESOLVER_PKG_NAME.equals(targetPackage);
    }

    private String getTargetPackage(Intent intent, ActivityInfo aInfo) {
        if (aInfo != null) {
            String targetPackage = aInfo.packageName;
            return targetPackage;
        }
        String targetPackage2 = getPkgFromIntent(intent);
        return targetPackage2;
    }

    public boolean isCloneHomeIntent(Intent intent, int callingUserId) {
        if (intent == null || callingUserId != 999) {
            return false;
        }
        VSlog.i(TAG, "isCloneHomeIntent " + intent);
        if (!"android.intent.action.MAIN".equals(intent.getAction()) || !intent.hasCategory("android.intent.category.HOME")) {
            return false;
        }
        return true;
    }

    private Intent getResolverActivity(Intent intent, int requestCode, String targetPackage) {
        Intent resolverActivityIntent = new Intent(ACTION_SHOW_SHARE_BOX);
        if (requestCode < 0) {
            if ((intent.getFlags() & 33554432) != 0) {
                resolverActivityIntent.addFlags(33554432);
            }
        } else {
            intent.addFlags(33554432);
        }
        intent.putExtra(EXTRA_IS_FROM_SHARE_BOX, true);
        try {
            resolverActivityIntent.putExtra("android.intent.extra.INTENT", intent);
        } catch (Throwable th) {
            VSlog.d(TAG, "pop doubleAppResolverActivity error when put EXTRA_INTENT");
        }
        resolverActivityIntent.setClassName(SELECT_BOX_PKG_NAME, SELECT_BOX_CLASS_NAME);
        if (this.mSupportedAppPackageName != null && this.mSupportedAppPackageName.contains(targetPackage)) {
            resolverActivityIntent.putExtra(VBoostConstants.BUNDLE_KEY_PKG_NAME, targetPackage);
        }
        resolverActivityIntent.putExtra(EXTRA_IS_SHARE_BOX_AGAIN, true);
        return resolverActivityIntent;
    }

    private boolean isNeedShowBox(Intent intent, String callingPackage, String targetPackage, int userId) {
        if (userId == intent.getTargetUserId()) {
            VSlog.w(TAG, "isShowDoubleAppResolver direct user = " + userId + " intent = " + intent);
            return false;
        }
        if (this.mPackageWithoutChooser.contains(callingPackage) && !RESOLVER_PKG_NAME.equals(callingPackage) && !SHARE_ACTION_LIST.contains(intent.getAction())) {
            VSlog.w(TAG, "mPackageWithoutChooser callingPackage = " + callingPackage + " intent = " + intent);
            return false;
        }
        if (!PACKAGE_ALIPAY.equals(targetPackage) && !TextUtils.equals(ACTION_WEIBO_SDK_REQ, intent.getAction())) {
            return true;
        }
        VSlog.w(TAG, "PACKAGE_ALIPAY/ACTION_WEIBO_SDK_REQ not show box");
        intent.putExtra(EXTRA_CACHED_USERID, userId);
        intent.putExtra(EXTRA_CALLING_RELATION, true);
        return false;
    }

    private boolean shouldShowBoxAgain(Intent intent) {
        if (intent != null && intent.hasExtra(EXTRA_IS_SHARE_BOX_AGAIN)) {
            intent.removeExtra(EXTRA_IS_SHARE_BOX_AGAIN);
            return true;
        }
        return false;
    }

    public Intent replaceIntentForClone(ActivityInfo aInfo, Intent intent, int requestCode, int userId, String callingPackage, int callingUserId) {
        String targetPackage = getTargetPackage(intent, aInfo);
        if (isAppSelfCalling(callingPackage, targetPackage)) {
            return intent;
        }
        String action = intent.getAction();
        VSlog.w(TAG, "replaceIntentForClone, from:" + callingPackage + ", to:" + targetPackage + ", with act:" + action + ", callingUserId:" + callingUserId + ", toUserId:" + userId);
        if ((intent.getFlags() & 1048576) != 0) {
            VSlog.w(TAG, "replaceIntentForClone startActivityFromRecents return");
            return intent;
        }
        if (callingUserId != 0 && callingUserId != 999 && callingUserId != 666) {
            return intent;
        }
        if (callingUserId == 0 && userId == 0 && !isInInstalledClonePkgList(targetPackage, ProcessList.INVALID_ADJ) && !isInInstalledClonePkgList(callingPackage, ProcessList.INVALID_ADJ)) {
            return intent;
        }
        if (isLauncherPkg(intent, callingPackage)) {
            VSlog.w(TAG, "isLauncherPkg direct return:" + callingPackage);
            return intent;
        }
        if (userId == 999 && REQUIRED_BASIC_APPS.contains(targetPackage) && !mSkipCloneUserIntentFilter.matchAction(action)) {
            VSlog.w(TAG, "replaceIntentForClone mSystemAppInDoubleUser targetPackage = " + targetPackage + " callingPackage = " + callingPackage);
            if (RESOLVER_PKG_NAME.equals(targetPackage) && aInfo != null && aInfo.applicationInfo != null && UserHandle.getUserId(aInfo.applicationInfo.uid) == 0) {
                aInfo.applicationInfo.uid = UserHandle.getUid(userId, UserHandle.getAppId(aInfo.applicationInfo.uid));
                VSlog.w(TAG, "replaceIntentForClone change intentresolver uid = " + aInfo.applicationInfo.uid);
            }
            return intent;
        }
        if (intent.hasExtra(EXTRA_IS_FROM_SHARE_BOX)) {
            VSlog.w(TAG, "from DoubleAppResolverActivity callingPackage --> targetPackage:" + callingPackage + "/" + callingUserId + " --> " + targetPackage + "/" + userId);
            intent.removeExtra(EXTRA_IS_SHARE_BOX_AGAIN);
            if (isCrossUser(callingUserId, userId) && (callingUserId == 0 || isNeedPrepareToLeaveUser(intent))) {
                intent.prepareToLeaveUser(callingUserId);
            }
            if (isNeedRecordCallingRelation(callingPackage, targetPackage, intent)) {
                storeCallingRelation(callingPackage, targetPackage, callingUserId);
            }
        } else {
            int cachedToUserId = getCallingRelation(callingPackage, targetPackage, true);
            if (cachedToUserId != -10000) {
                VSlog.w(TAG, "using cached calling relation cachedToUserId:" + cachedToUserId);
                intent.putExtra(EXTRA_CROSS_USER_STATE, isCrossUser(callingUserId, cachedToUserId));
                intent.putExtra(EXTRA_CACHED_USERID, cachedToUserId);
            } else {
                if (isInInstalledClonePkgList(targetPackage, ProcessList.INVALID_ADJ)) {
                    VSlog.i(TAG, "isInInstalledClonePkgList targetPackage: " + targetPackage);
                    if (aInfo != null && isNeedShowBox(intent, callingPackage, targetPackage, userId)) {
                        VSlog.w(TAG, "isNeedShowBox true DoubleAppResolverActivity");
                        return getResolverActivity(intent, requestCode, targetPackage);
                    }
                    return intent;
                }
                if (isInInstalledClonePkgList(callingPackage, callingUserId) || (REQUIRED_BASIC_APPS.contains(callingPackage) && userId == 999)) {
                    VSlog.w(TAG, "Jump to the application under the main user");
                    if (userId == 999) {
                        if (callingUserId != 0 && isNeedPrepareToLeaveUser(intent)) {
                            intent.prepareToLeaveUser(callingUserId);
                        }
                        intent.putExtra("userId", userId);
                        intent.putExtra(EXTRA_CROSS_USER_STATE, true);
                    }
                    intent.putExtra(EXTRA_CACHED_USERID, 0);
                    if (isNeedRecordCallingRelation(callingPackage, targetPackage, intent)) {
                        intent.putExtra(EXTRA_CALLING_RELATION, true);
                    }
                }
            }
        }
        return intent;
    }

    public ActivityInfo resolveCloneIntent(ActivityInfo aInfo, Intent intent, ActivityTaskSupervisor supervisor, ProfilerInfo profilerInfo, String resolvedType, int startFlags, int userId, String callingPackage, int callingUserId) {
        boolean z;
        ActivityInfo activityInfo = aInfo;
        if ((userId != 0 && userId != 999 && userId != 666) || isAppSelfCalling(callingPackage, getPkgFromIntent(intent))) {
            return activityInfo;
        }
        if (shouldShowBoxAgain(intent)) {
            activityInfo = supervisor.resolveActivity(intent, resolvedType, startFlags, profilerInfo, 0, Binder.getCallingUid(), 0);
            VSlog.i(TAG, "shouldShowBoxAgain activityInfo = " + activityInfo + " userId = " + userId);
        }
        int cachedUserId = getCachedUserId(intent);
        if (cachedUserId != -10000) {
            if (!intent.hasExtra(EXTRA_CROSS_USER_STATE)) {
                z = false;
            } else {
                VSlog.i(TAG, "resolveCloneIntent hasExtra EXTRA_CROSS_USER_STATE");
                if (!intent.getBooleanExtra(EXTRA_CROSS_USER_STATE, false)) {
                    z = false;
                } else {
                    z = false;
                    activityInfo = supervisor.resolveActivity(intent, resolvedType, startFlags, profilerInfo, cachedUserId, Binder.getCallingUid(), 0);
                    VSlog.i(TAG, "resolveCloneIntent new activityInfo = " + activityInfo + " cachedUserId = " + cachedUserId);
                }
                intent.removeExtra(EXTRA_CROSS_USER_STATE);
            }
            if (intent.hasExtra(EXTRA_CALLING_RELATION)) {
                VSlog.i(TAG, "resolveCloneIntent hasExtra EXTRA_CALLING_RELATION");
                if (intent.getBooleanExtra(EXTRA_CALLING_RELATION, z) && activityInfo != null) {
                    storeCallingRelation(callingPackage, activityInfo.packageName, callingUserId);
                }
                intent.removeExtra(EXTRA_CALLING_RELATION);
            }
        }
        return activityInfo;
    }

    private int getCachedUserId(Intent intent) {
        if (intent == null || !intent.hasExtra(EXTRA_CACHED_USERID)) {
            return ProcessList.INVALID_ADJ;
        }
        int cachedUserId = intent.getIntExtra(EXTRA_CACHED_USERID, ProcessList.INVALID_ADJ);
        intent.removeExtra(EXTRA_CACHED_USERID);
        return cachedUserId;
    }

    private boolean isLauncherPkg(Intent intent, String pkgName) {
        if ("android.intent.action.MAIN".equals(intent.getAction()) && intent.hasCategory("android.intent.category.LAUNCHER")) {
            if (VivoPermissionUtils.OS_PKG.equals(pkgName)) {
                VSlog.i(TAG, "start from hidden app activity as user");
                return true;
            }
            VSlog.d(TAG, "isLauncherPkg intent : " + intent + " pkgName :" + pkgName);
            if (this.mLikeLauncherPkgNames.contains(pkgName)) {
                return true;
            }
            this.mLikeLauncherPkgNames.clear();
            this.mLikeLauncherPkgNames = getAllLauncherPkgs();
            return this.mLikeLauncherPkgNames.contains(pkgName);
        }
        return false;
    }

    private List<String> getAllLauncherPkgs() {
        List<String> names = new ArrayList<>();
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.addCategory("android.intent.category.HOME");
        long callingUid = Binder.clearCallingIdentity();
        try {
            List<ResolveInfo> resolveInfo = AppGlobals.getPackageManager().queryIntentActivities(intent, intent.resolveTypeIfNeeded(this.mContext.getContentResolver()), BufferUsage.VIDEO_ENCODER, 0).getList();
            Binder.restoreCallingIdentity(callingUid);
            for (ResolveInfo ri : resolveInfo) {
                if (!names.contains(ri.activityInfo.packageName)) {
                    names.add(ri.activityInfo.packageName);
                }
            }
        } catch (Exception e) {
            VSlog.d(TAG, "RemoteException when invoke queryIntentActivities");
            Binder.restoreCallingIdentity(callingUid);
            e.printStackTrace();
        }
        VSlog.d(TAG, "getLauncherPkgs: " + names.toString());
        return names;
    }

    public boolean isNeedPrepareToLeaveUser(Intent intent) {
        Uri uri;
        if (intent.getData() != null && FIX_URI_BLACK_LIST.contains(intent.getData().getAuthority())) {
            return false;
        }
        if (intent.getClipData() != null) {
            ArrayList<Uri> uriList = new ArrayList<>();
            intent.getClipData().collectUris(uriList);
            Iterator<Uri> it = uriList.iterator();
            while (it.hasNext()) {
                if (FIX_URI_BLACK_LIST.contains(it.next().getAuthority())) {
                    return false;
                }
            }
        }
        if (CROP_ACTION.equals(intent.getAction()) && (uri = (Uri) intent.getParcelableExtra("output")) != null && !FIX_URI_BLACK_LIST.contains(uri.getAuthority())) {
            intent.putExtra("output", ContentProvider.maybeAddUserId(uri, 999));
            VSlog.d(TAG, "isNeedPrepareToLeaveUser CROP_ACTION intent:" + intent);
            return true;
        }
        return true;
    }

    private boolean isDoubleAppPackageHiddenInVirtualSystem(String packageName, int callingUserId) {
        boolean isInstalled = false;
        long callingUid = Binder.clearCallingIdentity();
        try {
            Intent homeIntent = new Intent("android.intent.action.MAIN");
            homeIntent.addCategory("android.intent.category.DEFAULT");
            homeIntent.addCategory("android.intent.category.HOME");
            PackageManager packageManager = this.mContext.getPackageManager();
            ResolveInfo resolveInfo = packageManager.resolveActivity(homeIntent, 65536);
            if (resolveInfo != null && resolveInfo.activityInfo != null && XSPACE_LAUNCHER_PKG.equals(resolveInfo.activityInfo.packageName) && XSPACE_LAUNCHER_ACTIVITY.equals(resolveInfo.activityInfo.name) && (isInstalled = packageManager.isHasDoubleApp(packageName))) {
                packageManager.setVHiddenApplicaiton(packageName, 4, 999);
            }
            if (IS_OVERSEAS && callingUserId == 999) {
                isInstalled = packageManager.isHasDoubleApp(packageName);
                VSlog.w(TAG, "IS_OVERSEAS clone app hide packageName = " + packageName + " isInstalled = " + isInstalled);
            }
            Binder.restoreCallingIdentity(callingUid);
        } catch (Exception e) {
            VSlog.d(TAG, "isVirtualSystemDoubleAppPackageExist error:" + e.toString());
            Binder.restoreCallingIdentity(callingUid);
            e.printStackTrace();
        }
        VSlog.w(TAG, "isVirtualSystemLauncher packageName = " + packageName + "isInstalled = " + isInstalled);
        return isInstalled;
    }

    public void storeCallingRelation(String callingPkg, String calledPkg, int userId) {
        String key = callingPkg + "@" + calledPkg;
        synchronized (sCallbackUserMapCache) {
            if (sCallbackUserMapCache.size() > 50) {
                VSlog.d(TAG, "size limit, clear hash map");
                sCallbackUserMapCache.clear();
            }
            VSlog.d(TAG, "storeCallingRelation put key : " + key + ", value: " + userId);
            sCallbackUserMapCache.put(key, Integer.valueOf(userId));
        }
    }

    public int getCallingRelation(String callingPkg, String calledPkg, boolean needRemove) {
        int userId = ProcessList.INVALID_ADJ;
        String key = calledPkg + "@" + callingPkg;
        synchronized (sCallbackUserMapCache) {
            Integer backedUserId = sCallbackUserMapCache.get(key);
            if (backedUserId != null) {
                userId = backedUserId.intValue();
                if (needRemove) {
                    sCallbackUserMapCache.remove(key);
                }
                VSlog.d(TAG, "getCallingRelation key : " + key + ", value: " + userId + ", needRemove: " + needRemove);
            }
        }
        return userId;
    }

    private boolean isNeedRecordCallingRelation(String callingPkg, String calledPkg, Intent intent) {
        if (IS_OVERSEAS) {
            return false;
        }
        if (notRecordCallingPkgList.contains(callingPkg) && !notRecordCallingPkgList.contains(calledPkg)) {
            VSlog.d(TAG, "isNeedRecordCallingRelation notRecordCallingPkgList callingPkg : " + callingPkg + " calledPkg : " + calledPkg);
            return false;
        }
        if (notRecordCalledPkgList.contains(calledPkg)) {
            VSlog.d(TAG, "isNeedRecordCallingRelation notRecordCalledPkgList callingPkg : " + callingPkg + " calledPkg : " + calledPkg);
            return false;
        }
        return true;
    }

    public boolean isDoubleInstanceEnable() {
        return CloneUserUtils.isFeatureEnable();
    }
}
