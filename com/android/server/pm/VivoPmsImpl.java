package com.android.server.pm;

import android.app.ActivityManager;
import android.app.ActivityTaskManager;
import android.app.IVivoProcessObserver;
import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.IIntentReceiver;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.ComponentInfo;
import android.content.pm.IPackageDeleteObserver;
import android.content.pm.IPackageDeleteObserver2;
import android.content.pm.IPackageInstallObserver2;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.PackageParser;
import android.content.pm.ParceledListSlice;
import android.content.pm.ResolveInfo;
import android.content.pm.SigningDetails;
import android.content.res.Resources;
import android.hardware.graphics.common.V1_0.BufferUsage;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.FileUtils;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.ArraySet;
import android.util.FtDeviceInfo;
import android.util.Pair;
import android.util.SparseArray;
import android.util.Xml;
import com.android.internal.pm.parsing.PackageParser2;
import com.android.internal.pm.parsing.pkg.ParsedPackage;
import com.android.internal.util.ArrayUtils;
import com.android.server.LocalServices;
import com.android.server.SystemConfig;
import com.android.server.SystemServerInitThreadPool;
import com.android.server.Watchdog;
import com.android.server.am.AppCrashRescueUtil;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.audio.VivoAudioServiceImpl;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.pm.ApexManager;
import com.android.server.pm.VivoPmsDatabaseUtils;
import com.android.server.pm.VivoPmsUtils;
import com.android.server.pm.VivoPmsUtils.VivoBlacklistApps;
import com.android.server.pm.VivoPmsVgcUtils;
import com.android.server.pm.dex.RMPms;
import com.android.server.pm.parsing.PackageInfoUtils;
import com.android.server.pm.parsing.pkg.AndroidPackageUtils;
import com.android.server.pm.permission.Permission;
import com.android.server.pm.permission.PermissionManagerServiceInternal;
import com.android.server.pm.pkg.AndroidPackage;
import com.android.server.pm.pkg.PackageStateInternal;
import com.android.server.pm.pkg.PackageUserStateUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.android.server.wm.WindowManagerInternal;
import com.vivo.common.utils.VLog;
import com.vivo.dmgen.Dmgen;
import com.vivo.framework.vperf.VPerfControl;
import com.vivo.services.artkeeper.VivoArtKeeperService;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.ods.OdsZygoteSecondary;
import com.vivo.services.profileinstaller.ProfileInstallerService;
import com.vivo.services.proxcali.GameSdkInfoListener;
import com.vivo.services.proxy.ProxyConfigs;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.security.server.VivoPermissionService;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.services.vpivot.utils.PivotConstant;
import com.vivo.sp.IVspService;
import com.vivo.vcodetransbase.EventTransfer;
import dalvik.system.VMRuntime;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import vivo.app.VivoFrameworkFactory;
import vivo.app.phonelock.AbsVivoPhoneLockManager;
import vivo.app.vgc.AbsVivoVgcManager;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.CloneUserUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoPmsImpl implements IVivoPms {
    private static final Map<String, String> BUILDIN_DIRS;
    private static final Map<String, String> BUILDIN_PKGS;
    private static final List<String> CN_GMS_APPS;
    public static final ArrayList<String> CN_INSTALL_BLACK_LIST;
    private static final int DELETE_VIVO_SYS_APP = 1048576;
    private static final int[] EMPTY_INT_ARRAY;
    private static ArrayList<String> GAME_APPS = null;
    private static final String[] GMS_LAUNCHERS;
    public static final ArrayList<String> INSTALL_BLACK_LIST;
    private static final int INSTALL_FROM_VIVO_CUSTOM_SYS_APP = 8;
    private static final String INSTALL_PERM = "com.android.permission.GET_INSTALLED_APPS";
    private static final List<String> INTERCEPT_CLEAR_APP_DATA;
    static final int MSG_FORCE_REPLACE_COTA_APK = 4;
    private static final int MSG_OPERATE_APK = 2;
    static final int MSG_RECOVERY_CUSTOM_SYSTEM_APP = 1;
    static final int MSG_SCAN_VGC_COTA_APK = 3;
    private static final int MSG_SEND_FIRST_BACK_TO_HIDE_BROADCAST = 1004;
    static final int MSG_SET_APP_BACK_TO_HIDE = 1003;
    private static final int MSG_UPDATE_FEATURE = 5;
    static final String PARTIAL_VHIDDEN_APPS_FILE = "/data/system/partialVHiddenApps.list";
    private static final String PERSIST_SCANED_OPERATOR = "persist.vivo.scanedOperator";
    private static final String PROP_DEBUG_APP_UID = "persist.log.debug-app.uid";
    private static final String PROP_UID_DELIMITER = "[";
    private static final int PROP_UID_MAX_LEN = 80;
    private static final String PROP_UID_REGEX = "\\[";
    public static final String[] RUSSIA_IMSI;
    static final int SCAN_GOG_FRAMEWORK_APPS = 2333;
    public static final String[] SINGAPOR_IMSI;
    static final String SPLIT_SPACE = " ";
    static final String TAG = "VivoPmsImpl";
    public static final int UNKNOWN_UID = -200;
    private static final String[] VIVO_LAUNCHERS;
    private static final List<String> VIVO_NOT_UNINSTALLABLE_APP;
    private static final List<String> VIVO_PROTECTED_BROADCAST;
    private static ScheduledExecutorService mScheduledService;
    public static ArrayList<String> mSpecialDeletedSysPkgs;
    boolean isOemScaned;
    private App32CompatibleHelper mApp32CompatibleHelper;
    private List<String> mAutoStartBlackList;
    private Context mContext;
    private String mCountryCode;
    private VivoCustomAppsHelper mCustomAppsHelper;
    private ArrayList<String> mDeletedBuiltIn3PartAppList;
    public ArrayList<String> mDeletedSysAppList;
    private DevicePolicyManager mDevicePolicyManager;
    private List<String> mFakeSystemFlagList;
    private Intent mHomeIntent;
    boolean mIsDemoMode;
    public final boolean mIsOverseas;
    private VivoPmsUtils.VivoBlacklistApps mNfcBlackapps;
    private List<String> mNotUninstallableList;
    private final PermissionManagerServiceInternal mPermissionManager;
    private PackageManagerService mPms;
    private String mScanedOperator;
    public String[] mScanedOperatorArray;
    private boolean mSupportInstalled;
    final boolean mSuptOem;
    private boolean mSystemReady;
    private ArrayList<VivoPmsVgcUtils.VgcBlackWhitelistApps> mVgcBlackListApps;
    private final List<String> mVgcKeepSysAppsList;
    private final List<String> mVgcSysUninstallableList;
    private ArrayList<VivoPmsVgcUtils.VgcBlackWhitelistApps> mVgcWhiteListApps;
    private VivoAppsRestriction mVivoAppsRestriction;
    private VivoPmsCommonUtils mVivoPmsCommonUtils;
    private VivoPmsDatabaseUtils mVivoPmsDatabaseUtils;
    public VivoPmsImplHandler mVivoPmsImplHandler;
    private HandlerThread mVivoPmsImplHandlerThread;
    private VivoPmsUtils mVivoPmsUtils;
    private VivoUninstallMgr mVivoUninstallMgr;
    private AbsVivoVgcManager mVivoVgcManager;
    private SimStateReceiver simStateReceiver;
    static final boolean IS_SUPPORT_SYS_APP_UNINSTALL = SystemProperties.get("ro.vivo.uninstall", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static final boolean isGmsBuidIn = !"".equals(SystemProperties.get("ro.com.google.gmsversion", ""));
    private static final Set<String> GMS_PKGS = new ArraySet();
    private boolean isUserSetupComplete = false;
    public final HashMap<String, String> mSysCustomAppMap = new HashMap<>();
    private final HashMap<String, String> mSuportUninstallSysAppABPathMap = new HashMap<>();
    private final HashMap<String, VivoPmsUtils.VSysAppInstallParam> mPendingVCustomAppInstallMap = new HashMap<>();
    private boolean isBattleModeOn = false;
    private int battleAppUid = -1;
    private final HashMap<String, String> mDoubleAppInstallMap = new HashMap<>();
    private final ArrayMap<String, String> mVgcKeepSysAppsMap = new ArrayMap<>();
    private final ArrayMap<String, String> mCallingUninstallerMap = new ArrayMap<>();
    private final ArrayList<String> mDeletedVgcAppsList = new ArrayList<>();
    private final ArrayList<String> mSupportUninstallVgcAppsList = new ArrayList<>();
    private final boolean isInFactoryMode = "yes".equals(SystemProperties.get(LcmProperty.FACTORY_MODE, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private final HashMap<Integer, ScheduledFuture<?>> mScheduledJobMap = new HashMap<>();
    private final List<String> mInstallPackagesToChildSpaceList = new ArrayList();
    private ArrayMap<String, PackageInfo> mHybridPackageInfo = new ArrayMap<>();
    private ArrayMap<String, Hybridrules> mHybridrulesMap = new ArrayMap<>();
    private ComponentName bbkLauncher = new ComponentName("com.bbk.launcher2", "com.bbk.launcher2.Launcher");
    private String mEnabledHomeActivity = "";
    private boolean shouldInstallPJA = false;
    boolean mIsRecentsView = false;
    private IVivoProcessObserver mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.android.server.pm.VivoPmsImpl.5
        public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) throws Throwable {
            int pkgHideState = VivoPmsImpl.this.getVHiddenApplicaiton(packageName, UserHandle.getUserId(uid));
            if (PackageManagerService.DEBUG_FOR_ALL) {
                VSlog.d(VivoPmsImpl.TAG, "PKMS onForegroundActivitiesChanged: pid=" + pid + ", uid=" + uid + ", foregroundActivities=" + foregroundActivities + " pkgname=" + packageName + " pkgHideState:" + pkgHideState);
            }
            String topPackage = cpn != null ? cpn.getPackageName() : "";
            if ("com.android.launcher3".equals(topPackage)) {
                VivoPmsImpl.this.mIsRecentsView = VivoPmsImpl.this.isRecentsView();
            } else {
                VivoPmsImpl.this.mIsRecentsView = false;
            }
            VivoPmsImpl.this.handleProcessChanged(uid, packageName, pkgHideState, foregroundActivities, topPackage, VivoPmsImpl.this.mIsRecentsView);
            VivoPmsImpl.this.updatePartialVHiddenAppsIfNeed(UserHandle.getUserId(uid), packageName, foregroundActivities, topPackage, VivoPmsImpl.this.mIsRecentsView);
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
        }

        public void onProcessDied(int pid, int uid, String packageName, String processName) {
        }

        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
        }
    };
    ArrayMap<String, ArrayList<Integer>> mPartialVHiddenApps = new ArrayMap<>();
    final Object mPartialVHiddenLock = new Object();
    public ArrayList<String> mAllScanedOperatorApplist = new ArrayList<>();
    public ArrayMap<String, ArrayList<String>> imsiForOperatorMap = new ArrayMap<>();
    public ArrayMap<String, String> imsiForOperatorNameMap = new ArrayMap<>();
    public ArrayMap<String, String[]> contryForImsiMap = new ArrayMap<>();
    public ArrayList<String> allOperatorApkList = new ArrayList<>();

    static {
        GMS_PKGS.add("com.android.vending");
        GMS_PKGS.add("com.google.android.gms");
        GMS_PKGS.add("com.google.android.googlequicksearchbox");
        BUILDIN_DIRS = new ArrayMap();
        BUILDIN_DIRS.put("GoogleServicesFramework", Environment.getProductDirectory() + "/priv-app/GoogleServicesFramework");
        BUILDIN_DIRS.put("GooglePartnerSetup", Environment.getProductDirectory() + "/priv-app/GooglePartnerSetup");
        BUILDIN_DIRS.put("GoogleContactsSyncAdapter", Environment.getProductDirectory() + "/app/GoogleContactsSyncAdapter");
        BUILDIN_DIRS.put("GoogleCalendarSyncAdapter", Environment.getProductDirectory() + "/app/GoogleCalendarSyncAdapter");
        BUILDIN_DIRS.put("GoogleLocationHistory", Environment.getProductDirectory() + "/app/GoogleRestore");
        BUILDIN_DIRS.put("AndroidPlatformServices", Environment.getProductDirectory() + "/priv-app/AndroidPlatformServices");
        BUILDIN_PKGS = new ArrayMap();
        BUILDIN_PKGS.put("com.google.android.gsf", "GoogleServicesFramework");
        BUILDIN_PKGS.put("com.google.android.partnersetup", "GooglePartnerSetup");
        BUILDIN_PKGS.put("com.google.android.syncadapters.contacts", "GoogleContactsSyncAdapter");
        BUILDIN_PKGS.put("com.google.android.syncadapters.calendar", "GoogleCalendarSyncAdapter");
        BUILDIN_PKGS.put("com.google.android.gms.location.history", "GoogleLocationHistory");
        BUILDIN_PKGS.put("com.google.android.gms.policy_sidecar_aps", "AndroidPlatformServices");
        EMPTY_INT_ARRAY = new int[0];
        VIVO_NOT_UNINSTALLABLE_APP = new ArrayList();
        VIVO_NOT_UNINSTALLABLE_APP.add("com.android.settings");
        VIVO_NOT_UNINSTALLABLE_APP.add("com.android.systemui");
        VIVO_NOT_UNINSTALLABLE_APP.add("com.android.location.fused");
        VIVO_NOT_UNINSTALLABLE_APP.add("com.vivo.customtool");
        VIVO_NOT_UNINSTALLABLE_APP.add("com.vivo.cota");
        VIVO_NOT_UNINSTALLABLE_APP.add("com.vivo.pushservice");
        VIVO_NOT_UNINSTALLABLE_APP.add("com.vivo.daemonService");
        VIVO_NOT_UNINSTALLABLE_APP.add("co.sitic.pp");
        VIVO_NOT_UNINSTALLABLE_APP.add("com.rjio.slc");
        VIVO_NOT_UNINSTALLABLE_APP.add("com.google.android.gms");
        VIVO_NOT_UNINSTALLABLE_APP.add("com.android.providers.telephony");
        VIVO_NOT_UNINSTALLABLE_APP.add("com.android.carrierconfig");
        VIVO_NOT_UNINSTALLABLE_APP.add(QoSConfigConstants.TAG_MTK_IMS);
        VIVO_NOT_UNINSTALLABLE_APP.add("com.qti.dpmserviceapp");
        VIVO_NOT_UNINSTALLABLE_APP.add("com.qualcomm.qti.cne");
        VIVO_NOT_UNINSTALLABLE_APP.add("com.qualcomm.qti.telephonyservice");
        VIVO_NOT_UNINSTALLABLE_APP.add(QoSConfigConstants.TAG_QC_IMS);
        VIVO_NOT_UNINSTALLABLE_APP.add("com.shannon.qualifiednetworksservice");
        VIVO_NOT_UNINSTALLABLE_APP.add("com.shannon.dataservice");
        VIVO_NOT_UNINSTALLABLE_APP.add("com.shannon.imsservice");
        VIVO_NOT_UNINSTALLABLE_APP.add("com.google.android.gsf");
        VIVO_PROTECTED_BROADCAST = new ArrayList();
        VIVO_PROTECTED_BROADCAST.add("vivo.intent.action.CLEAR_PACKAGE_DATA");
        VIVO_PROTECTED_BROADCAST.add("com.vivo.abe.unifiedconfig.update.broadcast.acion");
        VIVO_PROTECTED_BROADCAST.add("com.vivo.daemonService.unifiedconfig.update_finish_broadcast");
        VIVO_PROTECTED_BROADCAST.add("EPM.EXCEPTION_NOTIFY");
        mScheduledService = Executors.newScheduledThreadPool(1);
        VIVO_LAUNCHERS = new String[]{"com.bbk.launcher2", "com.vivo.childrenmode", "com.android.settings", "com.bbk.scene.launcher.theme", "com.bbk.scene.tech", "com.vivo.simplelauncher", "com.android.launcher3", "com.bbk.SuperPowerSave", "com.vivo.privacylauncher"};
        GMS_LAUNCHERS = new String[]{"com.android.cts.deviceowner", "android.server.wm.app", "com.android.cts.deviceandprofileowner", "android.packageinstaller.admin.cts", "android.packageinstaller.uninstall.cts", "android.virtualdevice.streamedtestapp"};
        CN_GMS_APPS = new ArrayList();
        CN_GMS_APPS.add("com.google.android.gms");
        CN_GMS_APPS.add("com.google.android.syncadapters.contacts");
        CN_GMS_APPS.add("com.google.android.ext.shared");
        CN_GMS_APPS.add("com.google.android.onetimeinitializer");
        CN_GMS_APPS.add("com.google.android.printservice.recommendation");
        CN_GMS_APPS.add("com.google.android.gsf");
        CN_GMS_APPS.add("com.google.android.configupdater");
        CN_GMS_APPS.add("com.google.android.syncadapters.calendar");
        CN_GMS_APPS.add("com.google.android.gms.policy_sidecar_aps");
        CN_GMS_APPS.add("com.google.android.gms.location.history");
        INTERCEPT_CLEAR_APP_DATA = new ArrayList();
        INTERCEPT_CLEAR_APP_DATA.add("com.vivo.cipherchain");
        INTERCEPT_CLEAR_APP_DATA.add("com.vivo.familycare.local");
        INTERCEPT_CLEAR_APP_DATA.add("com.vivo.childrenmode");
        INTERCEPT_CLEAR_APP_DATA.add("com.android.settings");
        INTERCEPT_CLEAR_APP_DATA.add(PivotConstant.PKG_AI_COPILOT);
        INTERCEPT_CLEAR_APP_DATA.add("co.sitic.pp");
        INSTALL_BLACK_LIST = new ArrayList<String>() { // from class: com.android.server.pm.VivoPmsImpl.2
            {
                add("com.android.systemui");
                add("com.vivo.upslide");
                add("com.vivo.customtool");
                add("com.rjio.slc");
                add("com.vivo.cota");
                add("com.vivo.sdk.test");
                add("com.bbk.updater");
                add("com.android.bbkmusic");
                add("com.vivo.gamecube");
                add("com.vivo.voicewakeup");
                add(QoSConstants.PKG_SMART_ANSWER);
                add("com.android.wifisettings");
                add(VivoAudioServiceImpl.FOS_PKG_NAME);
                add("com.bbk.launcher2");
                add(VivoFirewall.APP_FILTER_PKG);
                add(VivoPermissionService.INTENT_PERMISSION_MANAGER);
                add("com.android.packageinstaller");
                add("com.google.android.gsf.login");
                add("com.baidu.input_bbk.service");
                add("com.iqoo.engineermode");
                add("com.vivo.networkset");
                add("com.android.wifi.resources");
                add("com.android.connectivity.resources");
                add("com.google.android.connectivity.resources");
                add("com.android.networkstack.tethering.inprocess");
                add("com.android.networkstack.inprocess");
                add("com.android.wifi.dialog");
            }
        };
        CN_INSTALL_BLACK_LIST = new ArrayList<String>() { // from class: com.android.server.pm.VivoPmsImpl.3
            {
                add("com.google.android.ext.shared");
                add("com.google.android.networkstack.tethering");
            }
        };
        mSpecialDeletedSysPkgs = new ArrayList<>();
        mSpecialDeletedSysPkgs.add(QoSConstants.PKG_VIVO_GAME);
        mSpecialDeletedSysPkgs.add("com.chaozh.iReader");
        GAME_APPS = new ArrayList<>();
        GAME_APPS.add(PivotConstant.PKG_KING_HONOR);
        GAME_APPS.add("com.tencent.tmgp.sgamece");
        GAME_APPS.add(GameSdkInfoListener.GAME_PUBG_PKG);
        SINGAPOR_IMSI = new String[]{"52501", "52502", "52503", "52504", "52505"};
        RUSSIA_IMSI = new String[]{"25001"};
    }

    class Hybridrules {
        String mAction;
        String mCallingPkgname;
        Bundle mExtras;
        String mPlatfromPkgname;
        String mRealActitityname;
        String mXcxPkgname;

        Hybridrules(String mCallingPkgname, String mPlatfromPkgname, String mXcxPkgname, String mRealActitityname) {
            this.mAction = null;
            this.mExtras = null;
            this.mCallingPkgname = mCallingPkgname;
            this.mPlatfromPkgname = mPlatfromPkgname;
            this.mXcxPkgname = mXcxPkgname;
            this.mRealActitityname = mRealActitityname;
        }

        Hybridrules(String mCallingPkgname, String mPlatfromPkgname, String mXcxPkgname, String mRealActitityname, String action, Bundle extras) {
            this.mAction = null;
            this.mExtras = null;
            this.mCallingPkgname = mCallingPkgname;
            this.mPlatfromPkgname = mPlatfromPkgname;
            this.mXcxPkgname = mXcxPkgname;
            this.mRealActitityname = mRealActitityname;
            this.mAction = action;
            this.mExtras = extras;
        }
    }

    public VivoPmsImpl(PackageManagerService pms, Context context, PermissionManagerServiceInternal permissionManager) throws Exception {
        this.mDeletedBuiltIn3PartAppList = new ArrayList<>();
        this.mDeletedSysAppList = new ArrayList<>();
        this.mNotUninstallableList = new ArrayList();
        this.mVivoVgcManager = null;
        if (pms == null) {
            VSlog.i(TAG, "container is " + pms);
        }
        this.mPms = pms;
        this.mContext = context;
        this.mPermissionManager = permissionManager;
        this.mVivoPmsImplHandlerThread = new HandlerThread("VivoPmsImplHandlerThread");
        this.mVivoPmsImplHandlerThread.start();
        this.mVivoPmsImplHandler = new VivoPmsImplHandler(this.mVivoPmsImplHandlerThread.getLooper());
        this.mVivoPmsDatabaseUtils = new VivoPmsDatabaseUtils(this.mPms, this.mContext);
        this.mVivoPmsUtils = new VivoPmsUtils(this.mContext, this.mPms, this.mVivoPmsDatabaseUtils);
        this.mVivoUninstallMgr = VivoUninstallMgr.getInstance();
        this.mDeletedBuiltIn3PartAppList = VivoIoUtils.readFileLineList("data/system/v_deleted_built_in_app.xml", PackageManagerService.DEBUG_FOR_ALL, "deletedBuilin3rd");
        this.mIsOverseas = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
        this.mSuptOem = "yes".equals(SystemProperties.get("ro.vivo.oem.support", LcmProperty.DEFAULT_SYS_LOG_CTRL));
        this.isOemScaned = "yes".equals(SystemProperties.get("persist.vivo.oem.scaned", LcmProperty.DEFAULT_SYS_LOG_CTRL)) || isGmsBuidIn;
        initDemoModeVideoProp();
        this.mDeletedSysAppList = VivoIoUtils.readFileLineList("data/system/v_deleted_sys_app.xml", PackageManagerService.DEBUG_FOR_ALL, "DeletedSysApps");
        updateDeletedSysAppList();
        SystemProperties.set("persist.vivo.supDowngrade", "yes");
        this.mNotUninstallableList = VivoPmsVgcUtils.getNotUninstallableList();
        VivoPmsVgcUtils.getDeletedVgcAppsList(this.mDeletedVgcAppsList);
        this.mVgcBlackListApps = VivoPmsVgcUtils.getVgcBlackListApps();
        this.mVgcWhiteListApps = VivoPmsVgcUtils.getVgcWhiteListApps();
        this.mAutoStartBlackList = VivoPmsVgcUtils.getAutoStartBlackList();
        if (VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
            this.mVivoVgcManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoVgcManager();
        }
        String nfcType = SystemProperties.get("persist.vendor.vivo.nfc.chip.type", "");
        String projectName = SystemProperties.get("ro.vivo.product.model", "");
        if (("S3NSN4V".equals(nfcType) && "PD2314".equals(projectName)) || ("GSN22".equals(nfcType) && ("PD2364".equals(projectName) || "PD2429".equals(projectName)))) {
            VivoPmsUtils vivoPmsUtils = this.mVivoPmsUtils;
            Objects.requireNonNull(vivoPmsUtils);
            this.mNfcBlackapps = vivoPmsUtils.new VivoBlacklistApps("/system/app", "NfcNci");
        } else if ("SN220".equals(nfcType) || "SN110".equals(nfcType)) {
            if ("PD2314".equals(projectName)) {
                VivoPmsUtils vivoPmsUtils2 = this.mVivoPmsUtils;
                Objects.requireNonNull(vivoPmsUtils2);
                this.mNfcBlackapps = vivoPmsUtils2.new VivoBlacklistApps("/system/app", "NfcSec");
            } else if ("PD2364".equals(projectName) || "PD2429".equals(projectName)) {
                VivoPmsUtils vivoPmsUtils3 = this.mVivoPmsUtils;
                Objects.requireNonNull(vivoPmsUtils3);
                this.mNfcBlackapps = vivoPmsUtils3.new VivoBlacklistApps("/system/app", "goodixNfcNci");
            }
        }
        this.mFakeSystemFlagList = VivoPmsVgcUtils.getFakeSystemFlagList();
        this.mVgcSysUninstallableList = VivoPmsVgcUtils.getVivoUninstallSysApps();
        this.mVgcKeepSysAppsList = VivoPmsVgcUtils.getKeepSysAppslist();
        initCountryForOperator();
        if (!this.mIsOverseas) {
            this.mVivoAppsRestriction = new VivoAppsRestriction(context, pms, this.mVivoPmsImplHandler);
        }
        if (!this.mIsOverseas && VivoCustomAppsHelper.UNINSTALL_FEATURE_ENABLE) {
            this.mCustomAppsHelper = new VivoCustomAppsHelper(this.mPms, this.mVivoPmsUtils, this.mVivoPmsImplHandler);
        }
        checkPJAEnable();
    }

    private void updateDeletedSysAppList() throws Exception {
        if (this.mDeletedSysAppList.contains(QoSConstants.PKG_AGENT) && SystemProperties.getInt("persist.vivo.jovi_in_copilot", 0) > 0 && !this.mIsOverseas && FtBuild.getRomVersion() >= 15.0f) {
            VSlog.d(TAG, "remove dsal: v.agent");
            this.mDeletedSysAppList.remove(QoSConstants.PKG_AGENT);
            VivoIoUtils.writePackageNameListToFile("data/system/v_deleted_sys_app.xml", this.mDeletedSysAppList, QoSConstants.PKG_AGENT, false);
        }
    }

    private void checkPJAEnable() {
        long startTime = SystemClock.elapsedRealtime();
        if (!this.mIsOverseas) {
            return;
        }
        AbsVivoPhoneLockManager manager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPhoneLockManager();
        if (manager != null) {
            byte[] pjaEnable = manager.getPhoneLockByte("PJAEnable", (byte[]) null);
            boolean z = false;
            if (pjaEnable != null && pjaEnable.length > 0 && pjaEnable[0] == 1) {
                z = true;
            }
            this.shouldInstallPJA = z;
        }
        VivoIoUtils.warnIfTooLong(SystemClock.elapsedRealtime() - startTime, "checkPJAEnable");
    }

    private void initDemoModeVideoProp() {
        String value = SystemProperties.get(LcmProperty.VIVO_DEMO_MODEL, "0");
        try {
            this.mIsDemoMode = Integer.parseInt(value) > 0;
        } catch (NumberFormatException e) {
            VSlog.i(TAG, "ro.device.demo " + value + " e:" + e);
        }
    }

    class VivoPmsImplHandler extends Handler {
        public VivoPmsImplHandler(Looper looper) {
            super(looper);
        }

        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        /* JADX WARN: Removed duplicated region for block: B:45:0x013f  */
        @Override // android.os.Handler
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void handleMessage(android.os.Message r12) {
            /*
                Method dump skipped, instructions count: 620
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.pm.VivoPmsImpl.VivoPmsImplHandler.handleMessage(android.os.Message):void");
        }
    }

    public void dummy() {
    }

    public void systemReady() throws Exception {
        this.mSystemReady = true;
        this.mVivoPmsDatabaseUtils.systemReady();
        this.mVivoPmsUtils.systemReady();
        this.mVivoUninstallMgr.systemReady(this.mSysCustomAppMap);
        if (this.mIsOverseas) {
            new VivoAreaPreinstallHelper(this.mPms, this.mVivoPmsImplHandler);
        }
        registerReceivers();
        if (!this.mIsOverseas) {
            IntentFilter userSwitchFilter = new IntentFilter("android.intent.action.USER_SWITCHED");
            this.mContext.registerReceiver(new AnonymousClass1(), userSwitchFilter, 4);
        }
        if (!this.mIsOverseas && this.mVivoAppsRestriction != null) {
            this.mVivoAppsRestriction.systemReady();
        }
        resetVHiddenApplicaiton();
        registerReceiverInPms();
        this.mDevicePolicyManager = (DevicePolicyManager) this.mContext.getSystemService("device_policy");
        setEmmPackageCacheIfNeed();
        this.mSupportInstalled = getInstalledMetaData();
        updateBuiltIn3PartApkNameList();
        if ("vos".equalsIgnoreCase(FtBuild.getOsName())) {
            this.bbkLauncher = new ComponentName("com.android.launcher3", "com.android.launcher3.Launcher");
        }
        disableHotQuestionIfNeed(0);
        RMPms.getInstance().initialize();
        disableCnGmsAppsIfNeed();
        disableSetupWizardIfNeed();
        installSubUserAppsAfterUpgrade();
        try {
            try {
                Watchdog.getInstance().pauseWatchingCurrentThread("installFixedAppsIfNeed");
                Future<?> future = SystemServerInitThreadPool.submit(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda3
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$systemReady$0();
                    }
                }, "installFixedAppsIfNeed");
                future.get(20L, TimeUnit.SECONDS);
            } catch (Exception e) {
                VSlog.e(TAG, "installFixedAppsIfNeed e:" + e.getMessage());
            }
            readPartialVHiddenApps();
            VivoArtKeeperService.getInstance(this.mContext).systemReady(this.mPms.isDeviceUpgrading(), this.mPms.isFirstBoot());
            if (Build.SUPPORTED_32_BIT_ABIS.length <= 0 || Build.MTK_HBT_ON_64BIT_ONLY_CHIP) {
                return;
            }
            OdsZygoteSecondary.getInstance().initialize(this.mContext);
        } finally {
            Watchdog.getInstance().resumeWatchingCurrentThread("installFixedAppsIfNeed");
        }
    }

    /* renamed from: com.android.server.pm.VivoPmsImpl$1, reason: invalid class name */
    class AnonymousClass1 extends BroadcastReceiver {
        AnonymousClass1() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReceive$0() {
            VivoPmsImpl.this.mVivoPmsDatabaseUtils.updatemLockSystemHomeState(VivoPmsImpl.this.mContext);
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            VivoPmsImpl.this.mVivoPmsImplHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onReceive$0();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: installFixedAppsIfNeed, reason: merged with bridge method [inline-methods] */
    public void lambda$systemReady$0() {
        File appDir = new File("/data/vivo-others/installapps");
        if (appDir.exists()) {
            try {
                File[] listFile = appDir.listFiles();
                ArrayList<String> needInstall = new ArrayList<>();
                if (!ArrayUtils.isEmpty(listFile)) {
                    for (File file : listFile) {
                        if (PackageParser.isApkFile(file)) {
                            VSlog.d(TAG, "install:" + file.getName());
                            needInstall.add(file.getCanonicalPath());
                        }
                    }
                    if (!ArrayUtils.isEmpty(needInstall)) {
                        VivoPackageInstallerUtils installerUtils = new VivoPackageInstallerUtils(this.mPms);
                        installerUtils.runInstall(needInstall);
                    }
                    FileUtils.deleteContents(appDir);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "installFixedApps ex:" + e.getMessage());
            }
        }
    }

    private void disableSetupWizardIfNeed() {
        if (!this.mPms.isFirstBoot() && this.mPms.mSettings.mIsPackagesXmlBroken) {
            try {
                ComponentName setupWizardCn = this.mIsOverseas ? new ComponentName("com.google.android.setupwizard", "com.google.android.setupwizard.SetupWizardActivity") : new ComponentName("com.vivo.setupwizard", "com.vivo.setupwizard.LaunchActivity");
                this.mPms.mIPackageManager.setComponentEnabledSetting(setupWizardCn, 2, 0, 0, VivoPermissionUtils.OS_PKG);
            } catch (Exception e) {
                VSlog.e(TAG, "disable setupwizard failed:" + e.getMessage());
            }
        }
    }

    private void disableCnGmsAppsIfNeed() {
        if (isDisableCngmsSupport()) {
            SystemProperties.set("persist.vivo.disable.cngms", "yes");
            if (this.mPms.isFirstBoot() || !"1".equals(SystemProperties.get("persist.sys.device_provisioned", "0"))) {
                setCnGmsAppsEnabledSetting(3, 0, 0);
            }
        }
    }

    public List<String> getCnGmsApps() {
        if (isDisableCngmsSupport()) {
            return CN_GMS_APPS;
        }
        return null;
    }

    public void setCnGmsAppsEnabledSetting(int newState, int flags, int userId) {
        if (isDisableCngmsSupport()) {
            for (String app : CN_GMS_APPS) {
                try {
                    this.mPms.mIPackageManager.setApplicationEnabledSetting(app, newState, flags, userId, VivoPermissionUtils.OS_PKG);
                } catch (Exception e) {
                    VSlog.e(TAG, "disabel gms app failed:" + e.getMessage());
                }
            }
        }
    }

    public void handleCnGmsAppsEnabledSetting(int newState, int flags, int userId, String callingPackage) {
        if (isDisableCngmsSupport()) {
            for (String app : CN_GMS_APPS) {
                try {
                    if (!"com.google.android.gms".equals(app)) {
                        this.mPms.mIPackageManager.setApplicationEnabledSetting(app, newState, flags, userId, callingPackage);
                    }
                } catch (Exception e) {
                    VSlog.e(TAG, "disabel gms app failed:" + e.getMessage());
                }
            }
        }
    }

    private boolean isDisableCngmsSupport() {
        boolean z = false;
        if (this.mIsOverseas) {
            return false;
        }
        PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
        PackageManagerService.boostPriorityForLockedSection();
        synchronized (packageManagerTracedLock) {
            try {
                AndroidPackage pkg = (AndroidPackage) this.mPms.mPackages.get("com.google.android.gms");
                if (pkg != null && pkg.isSystem()) {
                    z = true;
                }
            } catch (Throwable th) {
                PackageManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        PackageManagerService.resetPriorityAfterLockedSection();
        return z;
    }

    public void installSubUserAppsAfterUpgrade() {
        this.mVivoPmsUtils.installSubUserAppsAfterUpgrade();
    }

    private void updateBuiltIn3PartApkNameList() {
        ArrayList<String> builtIn3PartAppList = new ArrayList<>();
        builtIn3PartAppList.addAll(this.mVivoPmsUtils.getBuiltIn3PartAppPkgNameList());
        builtIn3PartAppList.addAll(this.mSupportUninstallVgcAppsList);
        this.mPms.mSettings.setBuiltIn3PartApkNameList(builtIn3PartAppList);
    }

    public void setWakelockWhiteList(AndroidPackage pkg) {
    }

    public boolean getHomeRestrictionEnabled() {
        return this.mVivoPmsDatabaseUtils.getHomeRestrictionEnabled();
    }

    public void scheduleReportEPM(int type, Bundle reportInfo) {
        if (FtBuild.getTierLevel() == 0) {
            switch (type) {
                case 14:
                    int returnCode = reportInfo.getInt("returnCode", 1);
                    if (returnCode != 1) {
                        VivoPmsReportMgr.getInstance().scheduleReport(type, reportInfo);
                        break;
                    }
                    break;
                case 39:
                    VivoPmsReportMgr.getInstance().scheduleReport(type, reportInfo);
                    break;
            }
        }
    }

    public boolean interceptUninstall(int callingUid, String packageName, IPackageDeleteObserver2 observer, int flag, int userId) {
        if (interceptUninstallWhiteBlackList(packageName, observer, userId)) {
            return true;
        }
        PackageSetting ps = (PackageSetting) this.mPms.mSettings.mPackages.get(packageName);
        if (ps != null && ps.isSystem() && isNotUninstallable(packageName, userId, callingUid)) {
            if (observer != null) {
                try {
                    observer.onPackageDeleted(packageName, -3, (String) null);
                } catch (RemoteException e) {
                    VSlog.i(TAG, "Observer no longer exists.");
                }
            }
            VSlog.w(TAG, "delete " + packageName + " not alllow!");
            return true;
        }
        if (callingUid == 0 || observer == null) {
            return false;
        }
        if (Arrays.asList(VivoPmsUtils.CANNOT_UNINSTALL_APPS).contains(packageName)) {
            try {
                String callerPkg = this.mPms.mIPackageManager.getNameForUid(callingUid);
                if ("com.google.android.packageinstaller".equals(callerPkg)) {
                    observer.onPackageDeleted(packageName, -3, (String) null);
                    VSlog.w(TAG, "interceptUninstall delete " + packageName + " not alllow! If delete, the data will lost.");
                    return true;
                }
            } catch (RemoteException e2) {
                VSlog.i(TAG, "Observer no longer exists.");
            }
        }
        if (this.mIsOverseas || ps == null || ps.getPkgState().isUpdatedSystemApp() || this.mVivoAppsRestriction == null || !this.mVivoAppsRestriction.isUninstallRestriction(userId) || this.mVivoAppsRestriction.isUninstallWhiteListApp(callingUid)) {
            return false;
        }
        this.mVivoAppsRestriction.notifyUninstallBehavior(packageName, flag, userId, observer);
        return true;
    }

    public boolean isNotUninstallable(String packageName, int userId, int callingUid) {
        if (callingUid == 2000) {
            if (isVgcPreloadApps(packageName)) {
                return true;
            }
            return userId == 0 && (this.mNotUninstallableList.contains(packageName) || VIVO_NOT_UNINSTALLABLE_APP.contains(packageName) || this.mVivoPmsUtils.isNotSupportAdbUninstall(packageName));
        }
        if (callingUid != 0) {
            return this.shouldInstallPJA && "com.payjoy.access".equals(packageName);
        }
        return false;
    }

    public boolean interceptClearAppDataIfNeed(String packageName) {
        return Binder.getCallingUid() == 2000 && INTERCEPT_CLEAR_APP_DATA.contains(packageName);
    }

    private boolean isVgcPreloadApps(String packageName) {
        if ("1".equals(SystemProperties.get("persist.sys.adb.install.debug", "0"))) {
            VSlog.w(TAG, "adb install debug ,ignore vgc not uninstall!");
            return false;
        }
        PackageSetting ps = this.mPms.mSettings.getPackageLPr(packageName);
        if (ps != null && ps.isUpdatedSystemApp()) {
            PackageSetting ps2 = this.mPms.mSettings.getDisabledSystemPkgLPr(packageName);
            if (ps2 != null) {
                return VivoPmsVgcUtils.isCodePathInVGC(ps2.getPathString()) || VivoPmsVgcUtils.isCodePathInCota(ps2.getPathString());
            }
            return false;
        }
        if (ps == null || !ps.isSystem()) {
            return false;
        }
        return VivoPmsVgcUtils.isCodePathInVGC(ps.getPathString()) || VivoPmsVgcUtils.isCodePathInCota(ps.getPathString());
    }

    private boolean isBroadCastControl(boolean update, boolean IsInstallSilence, InstallSource installSource, String install_resource) {
        return IsInstallSilence && !update && this.mVivoPmsUtils.isInstallBroadcastControl(this.mContext) && !((installSource != null && (installSource.vInstallFlags & 1) != 0) || "com.android.packageinstaller".equals(install_resource) || "com.android.shell".equals(install_resource) || "android.content.cts".equals(install_resource) || VivoPermissionUtils.OS_PKG.equals(install_resource));
    }

    private String getInstallPackageName(String installPackage, InstallSource source) {
        if (source != null && !TextUtils.isEmpty(source.mInitiatingPackageName)) {
            return source.mInitiatingPackageName;
        }
        return installPackage;
    }

    /* JADX WARN: Removed duplicated region for block: B:108:0x027b A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:64:0x017c  */
    /* JADX WARN: Removed duplicated region for block: B:65:0x0182  */
    /* JADX WARN: Removed duplicated region for block: B:68:0x0204  */
    /* JADX WARN: Removed duplicated region for block: B:69:0x023e  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void vcdInstallResource(java.lang.String r31, final com.android.server.pm.InstallRequest r32, java.lang.String r33, boolean r34, android.os.Bundle r35, boolean r36, boolean r37, boolean r38, int r39, int[] r40, int[] r41, int r42) throws java.lang.NumberFormatException {
        /*
            Method dump skipped, instructions count: 886
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.pm.VivoPmsImpl.vcdInstallResource(java.lang.String, com.android.server.pm.InstallRequest, java.lang.String, boolean, android.os.Bundle, boolean, boolean, boolean, int, int[], int[], int):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$vcdInstallResource$1(InstallRequest request) {
        this.mCustomAppsHelper.disableBaseAppIfFullAppInstalled(request.getPkg());
    }

    public void disableBaseAppIfFullAppInstalled(final AndroidPackage pkg) {
        if (this.mCustomAppsHelper != null) {
            this.mVivoPmsImplHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda16
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$disableBaseAppIfFullAppInstalled$2(pkg);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$disableBaseAppIfFullAppInstalled$2(AndroidPackage pkg) {
        this.mCustomAppsHelper.disableBaseAppIfFullAppInstalled(pkg);
    }

    private long getAppApkSize(String codePath) {
        File[] files;
        File codefile = new File(codePath);
        if (codefile.exists()) {
            if (codefile.isFile() && codefile.getName().toLowerCase().endsWith(Dmgen.APK_FILE_EXTENSION)) {
                return codefile.length();
            }
            if (codefile.isDirectory() && (files = codefile.listFiles()) != null) {
                long apksSize = 0;
                for (int i = 0; i < files.length; i++) {
                    if (files[i].getName().toLowerCase().endsWith(Dmgen.APK_FILE_EXTENSION)) {
                        apksSize += files[i].length();
                    }
                }
                return apksSize;
            }
            return 0L;
        }
        return 0L;
    }

    public void sendPackageAddedForNewUsers(final String packageName, boolean sendBootCompleted, final boolean includeStopped, int appId, Bundle extras, final int[] userIds, int[] instantUserIds, int dataLoaderType) {
        if (ArrayUtils.isEmpty(userIds) && ArrayUtils.isEmpty(instantUserIds)) {
            return;
        }
        Bundle finalExtras = new Bundle(extras);
        int uid = UserHandle.getUid(ArrayUtils.isEmpty(userIds) ? instantUserIds[0] : userIds[0], appId);
        finalExtras.putInt("android.intent.extra.UID", uid);
        finalExtras.putInt("android.content.pm.extra.DATA_LOADER_TYPE", dataLoaderType);
        this.mPms.sendPackageBroadcast("android.intent.action.PACKAGE_ADDED", packageName, finalExtras, 0, (String) null, (IIntentReceiver) null, userIds, instantUserIds, this.mPms.getVisibilityAllowListForSystem(packageName, userIds), (Bundle) null);
        if (sendBootCompleted && !ArrayUtils.isEmpty(userIds)) {
            this.mPms.mHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda19
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$sendPackageAddedForNewUsers$3(userIds, packageName, includeStopped);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendPackageAddedForNewUsers$3(int[] userIds, String packageName, boolean includeStopped) {
        for (int userId : userIds) {
            this.mPms.sendVivoBootCompletedBroadcastToSystemApp(packageName, includeStopped, userId);
        }
    }

    public void vcdUninstallResource(int mDoubleAppUserId, final String packageName, PackageStateInternal ps, IPackageDeleteObserver2 observer, final int userId, int returnCode, int uid) throws NumberFormatException {
        String version;
        long firstInstallTime;
        long lastUpdateTime;
        String codePathTemp;
        int mDoubleAppUserId2;
        String uninstallResource;
        int i;
        int i2;
        String codePathTemp2;
        String codePathTemp3;
        if (ps == null || ps.getPkg() == null) {
            version = "-1";
            firstInstallTime = -1;
            lastUpdateTime = -1;
            codePathTemp = null;
        } else {
            String version2 = ps.getPkg().getVersionName();
            long firstInstallTime2 = ps.getUserStateOrDefault(userId).getFirstInstallTimeMillis();
            long lastUpdateTime2 = ps.getLastUpdateTime();
            String codePathTemp4 = ps.getPkg().getPath();
            version = version2;
            firstInstallTime = firstInstallTime2;
            lastUpdateTime = lastUpdateTime2;
            codePathTemp = codePathTemp4;
        }
        VivoPmsUtils.DeviceBootInfo deviceBootInfo = VivoPmsUtils.parserDeviceBootInfoFromProp();
        if (mDoubleAppUserId != -10000) {
            mDoubleAppUserId2 = mDoubleAppUserId;
        } else {
            mDoubleAppUserId2 = getDoubleAppUserid();
        }
        boolean isDoubleApp = isDoubleInstanceEnable() && userId == mDoubleAppUserId2;
        switch (uid) {
            case 0:
                uninstallResource = "root";
                break;
            case 1000:
                uninstallResource = "com.android.settings";
                break;
            case 2000:
                uninstallResource = "shell";
                break;
            default:
                String[] callingPackages = this.mPms.mIPackageManager.getPackagesForUid(uid);
                if (callingPackages != null && callingPackages.length > 0) {
                    String uninstallResource2 = callingPackages[0];
                    uninstallResource = uninstallResource2;
                    break;
                } else {
                    uninstallResource = null;
                    break;
                }
                break;
        }
        if (FtBuild.getTierLevel() == 0) {
            if ("com.android.packageinstaller".equals(uninstallResource)) {
                codePathTemp2 = codePathTemp;
            } else {
                HashMap<String, String> vcdInfoMapUninstall = new HashMap<>();
                vcdInfoMapUninstall.put("p_r", uninstallResource);
                vcdInfoMapUninstall.put("p_c", isDoubleApp ? "1" : "0");
                vcdInfoMapUninstall.put("p_d", packageName);
                vcdInfoMapUninstall.put("p_v", version);
                vcdInfoMapUninstall.put("p_u", "0");
                vcdInfoMapUninstall.put("p_rc", "" + returnCode);
                codePathTemp2 = codePathTemp;
                vcdInfoMapUninstall.put("b_t", "" + deviceBootInfo.bootElapsedTime);
                vcdInfoMapUninstall.put("b_c", "" + deviceBootInfo.bootCount);
                try {
                    EventTransfer.getInstance().singleEvent("F292", "F292|10002", System.currentTimeMillis(), 0L, vcdInfoMapUninstall);
                } catch (IllegalArgumentException e) {
                    e.printStackTrace();
                }
                if (PackageManagerService.DEBUG_REMOVE) {
                    VSlog.d(TAG, "uninstallcollect p_d: " + packageName + " p_c:" + String.valueOf(isDoubleApp) + " p_r: " + uninstallResource + " p_v:" + version);
                }
            }
            StringBuilder sb = new StringBuilder();
            if (codePathTemp2 == null) {
                codePathTemp3 = codePathTemp2;
            } else {
                codePathTemp3 = codePathTemp2;
                if (codePathTemp3.contains("data/vivo-apps")) {
                    sb.append("builtInApp=true\t");
                } else {
                    sb.append("builtInApp=false\t");
                }
                if (codePathTemp3.contains("system/custom")) {
                    sb.append("sysCustomApp=true\t");
                } else {
                    sb.append("sysCustomApp=false\t");
                }
            }
            String extra = sb.toString();
            String str = uninstallResource;
            String uninstallResource3 = version;
            i2 = 1;
            i = returnCode;
            this.mVivoPmsUtils.sendApkUnInstalledBroadcast(str, packageName, uninstallResource3, firstInstallTime, lastUpdateTime, returnCode, extra, deviceBootInfo);
        } else {
            i = returnCode;
            i2 = 1;
        }
        if (i == i2 && this.mCustomAppsHelper != null) {
            this.mVivoPmsImplHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$vcdUninstallResource$4(packageName, userId);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$vcdUninstallResource$4(String packageName, int userId) {
        this.mCustomAppsHelper.enableBaseAppIfFullAppDeleted(packageName, userId);
    }

    public ResolveInfo getDefaultSetingOptimization(Intent intent, String resolvedType, long flags, List<ResolveInfo> query, int userId) {
        if (PackageManagerService.DEBUG_PREFERRED) {
            VSlog.i(TAG, "chooseBestActivity_ check  intent:" + intent + " resolvedType:" + resolvedType + " flags:" + flags);
        }
        if (!this.mIsOverseas && this.mVivoPmsUtils.isNeedIngnoreResolveActivity(intent, resolvedType)) {
            ResolveInfo info = this.mVivoPmsUtils.findSetPreferredActivityOrSystemActivity(intent, resolvedType, flags, query, userId);
            VSlog.i(TAG, "check preferrOrSystem app.  " + info);
            if (info != null) {
                return info;
            }
            return null;
        }
        if (PackageManagerService.DEBUG_PREFERRED) {
            VSlog.d(TAG, "Donot filter " + intent);
            return null;
        }
        return null;
    }

    public boolean IsInVivoBlackapplist(File scanDir, File file) {
        ArrayList<VivoPmsUtils.VivoBlacklistApps> vivoBlackApplist;
        if (scanDir.getPath() != null && file.getName() != null && (vivoBlackApplist = this.mVivoPmsUtils.getVivoBlackAppList()) != null) {
            Iterator<VivoPmsUtils.VivoBlacklistApps> it = vivoBlackApplist.iterator();
            while (it.hasNext()) {
                VivoPmsUtils.VivoBlacklistApps tempBlackApp = it.next();
                if (scanDir.getPath().equals(tempBlackApp.mBlacklistAppDir) && file.getName().equals(tempBlackApp.mInnerFileName)) {
                    VSlog.i(TAG, "It is in blackapp.list, We do not need to scan:" + scanDir.getPath() + " filename:" + file.getName());
                    return true;
                }
            }
            return false;
        }
        return false;
    }

    public boolean isNeedSkipScanDemoVideoApp(File file) {
        String filePathString = file.getPath().toString();
        if (filePathString.contains("/system/app/vivoDemoVideo") && !this.mIsDemoMode) {
            VSlog.i(TAG, "skip mIsOverseas :" + this.mIsOverseas + ", filePathString:" + file.getName());
            return true;
        }
        return false;
    }

    private boolean isNeedSkipScanFingerprintUiApp(File file) {
        String filePathString = file.getPath().toString();
        if (!filePathString.contains("/system/app/FingerprintUI") || this.mPms.hasSystemFeature("android.hardware.fingerprint", 0)) {
            return false;
        }
        VSlog.i(TAG, "skip fingerprintUI.apk due to not support fingerprint !");
        return true;
    }

    public boolean isNeedSkipScan(File scanDir, File file) {
        if ((IsInVivoBlackapplist(scanDir, file) && !isNeedForVgc(scanDir, file)) || interceptInsertSimScanAPK(file)) {
            return true;
        }
        if (!this.mIsOverseas && this.mSuptOem && !this.isOemScaned) {
            this.isOemScaned |= this.mPms.mSettings.mPackages.containsKey("com.google.android.gms");
            if (!this.isOemScaned) {
                for (String s : BUILDIN_DIRS.keySet()) {
                    if (file.getName().contains(s)) {
                        BUILDIN_DIRS.put(s, file.getAbsolutePath());
                        return true;
                    }
                }
            } else {
                SystemProperties.set("persist.vivo.oem.scaned", "yes");
            }
        }
        return isNeedIgnoreForVgc(scanDir, file) || isNeedSkipForNfcCompatible(scanDir, file) || isNeedSkipForAccessCard(scanDir, file) || file.getPath().startsWith("/oem/app/JakartaBaca") || isNeedSkipScanDemoVideoApp(file) || isNeedSkipScanFingerprintUiApp(file);
    }

    private boolean isNeedSkipForNfcCompatible(File scanDir, File file) {
        String projectName = SystemProperties.get("ro.vivo.product.model", "");
        if (("PD2314".equals(projectName) || "PD2364".equals(projectName) || "PD2429".equals(projectName)) && this.mNfcBlackapps != null && scanDir.getPath() != null && file.getName() != null && scanDir.getPath().equals(this.mNfcBlackapps.mBlacklistAppDir) && file.getName().equals(this.mNfcBlackapps.mInnerFileName)) {
            VSlog.i(TAG, "It is in nfc black list, We do not need to scan:" + scanDir.getPath() + " filename:" + file.getName());
            return true;
        }
        return false;
    }

    private boolean isNeedSkipForAccessCard(File scanDir, File file) {
        if (!this.mIsOverseas || !scanDir.getPath().equals("/system/app") || !file.getName().equals("AccessCard")) {
            return false;
        }
        String msg = "";
        int sdkVersion = Build.VERSION.SDK_INT;
        try {
            if ("0".equals(SystemProperties.get("vendor.vivo.nfc.boot", "1"))) {
                msg = "skip, no nfc";
                return true;
            }
            if ("false".equals(SystemProperties.get("ro.vivo.software.nfc", "true"))) {
                msg = "skip, not support nfc";
                return true;
            }
            String[] supportRegionArray = {"BD", "TW", "HK", "PK", "VN", "PH", "ID", "MY", "TH", "KZ", "IN", "RU", "SA", "MA", "PSA", "SG", "NP", "LK", "KH", "MM", "BT", "MEA", "MDE", "AFR", "AE", "EG", "KE", "TZ", "YE", "IQ", "NG", "JO", "AO", "GH", "CI", "TN", "DZ", "CSA", "UZ", "UA"};
            String region = SystemProperties.get("ro.product.country.region", "").toUpperCase();
            if (TextUtils.isEmpty(region)) {
                msg = "skip, region is empty";
                return true;
            }
            for (String supportRegion : supportRegionArray) {
                if (supportRegion.equals(region)) {
                    msg = "success, package for " + region;
                    return false;
                }
            }
            msg = "skip, not support for " + region;
            return true;
        } catch (Exception e) {
            msg = "skip, error: " + e;
            return true;
        } finally {
            VSlog.i(TAG, "AccessCard process result: " + msg + ", sdkVersion = " + sdkVersion);
        }
    }

    /* JADX INFO: Thrown type has an unknown type hierarchy: com.android.server.pm.PackageManagerException */
    public void skipScanDeletedBuiltIn3PartApp(ParsedPackage pkg) throws PackageManagerException {
        if (!this.mSystemReady) {
            String pkgPath = pkg.getPath();
            ArrayList<String> builtIn3PartAppPkgNameList = this.mVivoPmsUtils.getBuiltIn3PartAppPkgNameList();
            if (builtIn3PartAppPkgNameList != null && builtIn3PartAppPkgNameList.size() > 0 && builtIn3PartAppPkgNameList.contains(pkg.getPackageName())) {
                VSlog.i(TAG, "scan_chekc " + pkg + " path:" + pkgPath);
                if (pkgPath != null && isBuildInThirdAppPath(pkgPath)) {
                    VSlog.i(TAG, "systemReady...  DeletedList " + this.mDeletedBuiltIn3PartAppList + " apkList:" + builtIn3PartAppPkgNameList);
                    if (this.mDeletedBuiltIn3PartAppList.contains(pkg.getPackageName())) {
                        throw new PackageManagerException(UNKNOWN_UID, pkg.getPackageName() + ", This app has uninstalled from data/vivo-apps, so not install! ####");
                    }
                }
            }
        }
    }

    private boolean isBuildInThirdAppPath(String pkgPath) {
        return pkgPath.contains("/data/vivo-apps") || pkgPath.contains("/data/preload");
    }

    public void addDeletedBuiltIn3PartApp(int returnCode, String packageName, int userId) {
        ArrayList<String> builtIn3PartAppPkgNameList;
        if (returnCode == 1 && !isAnyInstalled(packageName, userId) && (builtIn3PartAppPkgNameList = this.mVivoPmsUtils.getBuiltIn3PartAppPkgNameList()) != null && builtIn3PartAppPkgNameList.size() > 0 && builtIn3PartAppPkgNameList.contains(packageName)) {
            VSlog.i(TAG, "DelList " + this.mDeletedBuiltIn3PartAppList + " apkList:" + builtIn3PartAppPkgNameList);
            addDeletedBuiltIn3PartAppInternal(packageName);
        }
    }

    private void addDeletedBuiltIn3PartAppInternal(String packageName) {
        synchronized (this.mDeletedBuiltIn3PartAppList) {
            if (!this.mDeletedBuiltIn3PartAppList.contains(packageName)) {
                this.mDeletedBuiltIn3PartAppList.add(packageName);
                VivoIoUtils.writePackageNameListToFile("data/system/v_deleted_built_in_app.xml", this.mDeletedBuiltIn3PartAppList, packageName, false);
            }
        }
    }

    private void initOperatorAppsUpdate() throws Exception {
        if (this.mIsOverseas && this.mPms.isDeviceUpgrading()) {
            String country = SystemProperties.get("persist.sys.vivo.product.cust.preinstall", "");
            if (!TextUtils.isEmpty(country)) {
                String preinstalPath = SystemProperties.get("ro.preinstall.path", "");
                File countryDir = new File(preinstalPath, country);
                if (!countryDir.exists() || !countryDir.isDirectory()) {
                    countryDir = new File(preinstalPath, "DEFAULT");
                }
                List<String> uninstallList = getUninstallList(countryDir);
                if (uninstallList != null) {
                    boolean deletedListChanged = false;
                    for (String pkg : uninstallList) {
                        if (!this.mDeletedBuiltIn3PartAppList.contains(pkg)) {
                            this.mDeletedBuiltIn3PartAppList.add(pkg);
                            VSlog.i(TAG, "add deleted: " + pkg);
                            deletedListChanged = true;
                        }
                    }
                    if (deletedListChanged) {
                        VivoIoUtils.writePackageNameListToFile("data/system/v_deleted_built_in_app.xml", this.mDeletedBuiltIn3PartAppList, "", false);
                    }
                }
            }
        }
    }

    public boolean checkDeviceInstallShouldBeSilent(InstallingSession activeInstallSession, boolean isEng) {
        return this.mVivoPmsUtils.checkDeviceInstallShouldBeSilent(activeInstallSession, isEng, this.mIsOverseas);
    }

    /* JADX INFO: Thrown type has an unknown type hierarchy: com.android.server.pm.PrepareFailure */
    public void checkInstallingApkIsShouldBeForbid(String pkgName, boolean systemApp, boolean replace, InstallArgs args, ParsedPackage pkg) throws PrepareFailure {
        if (!this.mIsOverseas) {
            try {
                if (this.mVivoPmsUtils.checkInstallingApkIsShouldBeForbid(pkgName, systemApp, replace, args, pkg)) {
                    VerificationInfo vInfo = args.mInstallSource.verificationInfo;
                    VSlog.i(TAG, "checkInstallingApkIsShouldBeForbid " + pkgName + " from " + (vInfo != null ? Integer.valueOf(vInfo.mInstallerUid) : "-1"));
                    throw new PrepareFailure(-201, pkgName + " install failed.");
                }
            } catch (Exception e) {
                VSlog.w(TAG, "check installing apk, catch exception, " + e.toString());
            }
        }
    }

    public void scanVivoSystemCustom(int scanFlags, PackageParser2 packageParser, ExecutorService executorService) {
        scanSystemCustomApps(scanFlags, packageParser, executorService);
        scanDirTrancedLIforOem(scanFlags, packageParser, executorService);
        scanDirForVgcSystem(scanFlags, packageParser, executorService);
        scanDirTrancedLIforFactory(scanFlags, packageParser, executorService);
        scanDirForLogsys(scanFlags, packageParser, executorService);
    }

    private void scanDirTrancedLIforOem(int scanFlags, PackageParser2 packageParser, ExecutorService executorService) {
        if (this.mPms.mSuptOem) {
            File gOemFile = new File("/oem/priv-app");
            try {
                if (PackageManagerService.DEBUG) {
                    VSlog.d(TAG, "gOemFile" + gOemFile + SPLIT_SPACE + gOemFile.exists());
                }
                if (gOemFile.exists()) {
                    this.mPms.mInitAppsHelper.scanDirTracedLI(gOemFile, 16, 65536 | scanFlags | 131072, packageParser, executorService, (ApexManager.ActiveApexInfo) null);
                }
            } catch (Exception e) {
            }
        }
    }

    private void scanDirTrancedLIforFactory(int scanFlags, PackageParser2 packageParser, ExecutorService executorService) {
        if (this.mPms.mSuptOem) {
            File factoryFile = new File("/factory/app/");
            try {
                if (PackageManagerService.DEBUG) {
                    VSlog.d(TAG, "factoryFile" + factoryFile + SPLIT_SPACE + factoryFile.exists());
                }
                if (factoryFile.exists()) {
                    this.mPms.mInitAppsHelper.scanDirTracedLI(factoryFile, 16, scanFlags | 65536, packageParser, executorService, (ApexManager.ActiveApexInfo) null);
                }
            } catch (Exception e) {
            }
        }
    }

    private void scanDirForLogsys(int scanFlags, PackageParser2 packageParser, ExecutorService executorService) {
        File logsysFile = new File("/logsys/app/");
        if (PackageManagerService.DEBUG) {
            VSlog.d(TAG, "scanDirForLogsys file exists : " + logsysFile.exists());
        }
        if (!logsysFile.exists()) {
            return;
        }
        try {
            this.mPms.mInitAppsHelper.scanDirTracedLI(logsysFile, 16, scanFlags | 65536, packageParser, executorService, (ApexManager.ActiveApexInfo) null);
        } catch (Exception e) {
            VSlog.e(TAG, "install logsys apps fail", e);
        }
    }

    public void scanSystemCustomApps(int scanFlags, PackageParser2 packageParser, ExecutorService executorService) {
        if (IS_SUPPORT_SYS_APP_UNINSTALL) {
            File sysCustomPriAppDir = new File(Environment.getRootDirectory(), "custom/priv-app");
            this.mPms.mInitAppsHelper.scanDirTracedLI(sysCustomPriAppDir, this.mPms.getDefParseFlags() | 16, scanFlags | 65536 | 131072, packageParser, executorService, (ApexManager.ActiveApexInfo) null);
            File sysCustomAppDir = new File(Environment.getRootDirectory(), "custom/app");
            this.mPms.mInitAppsHelper.scanDirTracedLI(sysCustomAppDir, this.mPms.getDefParseFlags() | 16, scanFlags | 65536, packageParser, executorService, (ApexManager.ActiveApexInfo) null);
        }
    }

    public void addFlagsForSystemCustomApp(ParsedPackage pkg, PackageSetting ps) {
        String originPath;
        if (IS_SUPPORT_SYS_APP_UNINSTALL) {
            PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
            PackageManagerService.boostPriorityForLockedSection();
            synchronized (packageManagerTracedLock) {
                try {
                    String codePathTemp = pkg.getPath();
                    if (PackageManagerService.DEBUG_FOR_ALL) {
                        VSlog.i(TAG, "##scan01 " + codePathTemp + SPLIT_SPACE + pkg.getPackageName() + " systemCustomMap: " + this.mSysCustomAppMap + " DeletedSysApp:" + this.mDeletedSysAppList);
                    }
                    if (this.mSysCustomAppMap.containsKey(pkg.getPackageName()) && codePathTemp != null && codePathTemp.contains("data/app") && VivoIoUtils.isSystemSignedLPr(this.mPms, pkg.getSigningDetails())) {
                        PackageSetting disabledPs = this.mPms.mSettings.getDisabledSystemPkgLPr(pkg.getPackageName());
                        VSlog.i(TAG, "check pkg " + pkg.getPackageName() + " disabledPs:" + disabledPs);
                        if (disabledPs == null) {
                            String pkgPath = this.mSysCustomAppMap.get(pkg.getPackageName());
                            addSystemFlag(pkg, ps, pkgPath);
                        }
                    }
                } catch (Throwable th) {
                    PackageManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            PackageManagerService.resetPriorityAfterLockedSection();
        }
        if (this.mDeletedSysAppList.contains(pkg.getPackageName()) && this.mVgcKeepSysAppsMap.get(pkg.getPackageName()) != null && (originPath = this.mVgcKeepSysAppsMap.get(pkg.getPackageName())) != null && VivoIoUtils.isSignaturesMatch(originPath, pkg.getSigningDetails(), this.mPms.mPackageParserCallback)) {
            addSystemFlag(pkg, ps, originPath);
        }
    }

    private void addSystemFlag(ParsedPackage pkg, PackageSetting ps, String pkgPath) {
        if (!pkg.isSystem()) {
            VSlog.w(TAG, "add flag for " + pkg.getPackageName());
            pkg.setSystem(true);
            if (ps != null) {
                ps.setFlags(ps.getFlags() | 1);
            }
            if (pkgPath != null && pkgPath.contains("priv-app")) {
                VSlog.w(TAG, "add priv-flag for " + pkg.getPackageName());
                pkg.setPrivileged(true);
                if (ps != null) {
                    ps.setPrivateFlags(ps.getPrivateFlags() | 8);
                }
            }
        }
    }

    public void enableBaseAppIfNeed(int userHandle) {
        if (this.mCustomAppsHelper != null && userHandle != 0 && userHandle != getDoubleAppUserid()) {
            this.mCustomAppsHelper.enableBaseAppIfNeed(userHandle);
        }
    }

    public boolean dealWithSpecialPackageInstall(InstallingSession installParams) {
        if (installSystemCustomApp(installParams)) {
            return true;
        }
        return interceptPackageInstall(installParams);
    }

    private boolean interceptPackageInstall(InstallingSession installParams) {
        int originatingUid;
        String packageName = installParams.mPackageLite != null ? installParams.mPackageLite.getPackageName() : "";
        String installerPackageName = installParams.mInstallSource.mInstallerPackageName;
        IPackageInstallObserver2 observer = installParams.mObserver;
        VerificationInfo vInfo = installParams.mInstallSource.verificationInfo;
        int originatingUid2 = vInfo != null ? vInfo.mOriginatingUid : -1;
        if (originatingUid2 != -1) {
            originatingUid = originatingUid2;
        } else {
            originatingUid = -200;
        }
        UserHandle user = installParams.getUser();
        int installerUid = vInfo != null ? vInfo.mInstallerUid : -1;
        boolean fromAdb = (installParams.mInstallFlags & 32) != 0;
        if (interceptPackageInstallWithBlackList(packageName, installerPackageName, observer, installerUid, originatingUid)) {
            return true;
        }
        return interceptPackageInstallWithTrustedAPPStore(packageName, installerPackageName, observer, user.getIdentifier(), installerUid, originatingUid, fromAdb) || interceptInstallWithVivoCustomWhiteBlackList(packageName, installerPackageName, observer, user.getIdentifier());
    }

    private boolean interceptPackageInstallWithBlackList(String packageName, String installerPackageName, IPackageInstallObserver2 observer, int callingUid, int originatingUid) {
        if ("com.iqoo.engineermode".equals(packageName)) {
            VSlog.e(TAG, " can not be installed " + packageName + " installerPackageName:" + installerPackageName + " callingUid:" + callingUid + " originatingUid:" + originatingUid);
            return true;
        }
        if (callingUid == 0 || callingUid == 1000) {
            return false;
        }
        if (ProxyConfigs.CTRL_MODULE_PEM.equals(packageName)) {
            callOnPackageInstalled(packageName, installerPackageName, observer, callingUid, -127, "INSTALL_FAILED_BAD_PERMISSION_GROUP");
            return true;
        }
        if (!this.mIsOverseas && "com.bbk.appstore".equals(installerPackageName)) {
            return false;
        }
        if (this.mIsOverseas && "com.vivo.appstore".equals(installerPackageName)) {
            return false;
        }
        int vMessageUid = this.mPms.mIPackageManager.getPackageUid("com.sie.mp", 0L, UserHandle.getUserId(originatingUid));
        if (vMessageUid == originatingUid || "com.sie.mp".equals(installerPackageName)) {
            return false;
        }
        int packageNameUid = this.mPms.mIPackageManager.getPackageUid(packageName, 0L, UserHandle.getUserId(originatingUid));
        VSlog.e(TAG, " check bl packageName:" + packageName + " installerPackageName:" + installerPackageName + " originatingUid:" + originatingUid + " packageNameUid:" + packageNameUid);
        if (packageNameUid == originatingUid || (packageName != null && packageName.equals(installerPackageName))) {
            return false;
        }
        ArrayList<String> mServerInstallBlackList = this.mVivoPmsUtils.getServerInstallBlackList();
        if (mServerInstallBlackList != null && !mServerInstallBlackList.isEmpty()) {
            if (mServerInstallBlackList.contains(packageName)) {
                callOnPackageInstalled(packageName, installerPackageName, observer, callingUid, -904, "INSTALL_FAILED_IN_ABE_SERVER_BLACK_LIST");
                return true;
            }
        } else if (INSTALL_BLACK_LIST.contains(packageName) || (!this.mIsOverseas && CN_INSTALL_BLACK_LIST.contains(packageName))) {
            callOnPackageInstalled(packageName, installerPackageName, observer, callingUid, -903, "INSTALL_BLACK_LIST");
            return true;
        }
        return false;
    }

    private void callOnPackageInstalled(String packageName, String installerPackageName, IPackageInstallObserver2 observer, int callingUid, int interceptReason, String msg) {
        if (observer != null) {
            try {
                observer.onPackageInstalled(packageName, interceptReason, msg, (Bundle) null);
            } catch (Exception e) {
                VSlog.e(TAG, " callOnPackageInstalled failed!!!" + e);
            }
        }
        VSlog.i(TAG, "This install is be intercepted!!!  packageName :" + packageName + " installerPackageName:" + installerPackageName + " interceptReason:" + interceptReason + " callingUid:" + callingUid);
    }

    private boolean installSystemCustomApp(InstallingSession installParams) {
        String packageName;
        if (installParams.mPackageLite == null) {
            packageName = "";
        } else {
            String packageName2 = installParams.mPackageLite.getPackageName();
            packageName = packageName2;
        }
        IPackageInstallObserver2 observer = installParams.mObserver;
        VerificationInfo vInfo = installParams.mInstallSource.verificationInfo;
        int i = vInfo != null ? vInfo.mInstallerUid : -1;
        if (IS_SUPPORT_SYS_APP_UNINSTALL && this.mSysCustomAppMap.containsKey(packageName) && (installParams.mInstallFlags & 8) != 0) {
            Message msg = this.mVivoPmsImplHandler.obtainMessage(1);
            VivoPmsUtils.VSysAppInstallParam vParams = new VivoPmsUtils.VSysAppInstallParam(packageName, observer, installParams.mInstallFlags, -100, vInfo, installParams.getUser().getIdentifier());
            msg.obj = vParams;
            this.mVivoPmsImplHandler.sendMessage(msg);
            VSlog.i(TAG, "recovery " + packageName + " from originatingUri:" + (vInfo != null ? vInfo.mOriginatingUri : null) + " installFlags:" + installParams.mInstallFlags);
            return true;
        }
        if (FtBuild.getTierLevel() == 0) {
            PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
            PackageManagerService.boostPriorityForLockedSection();
            synchronized (packageManagerTracedLock) {
                try {
                    if (this.mIsOverseas || !this.mSuptOem || this.mPms.mPackages.containsKey(packageName) || !BUILDIN_PKGS.containsKey(packageName) || this.isOemScaned) {
                        int i2 = SCAN_GOG_FRAMEWORK_APPS;
                        if (!this.mIsOverseas && this.mSuptOem && !this.mPms.mPackages.containsKey(packageName) && (("com.google.android.gms".equals(packageName) || "com.google.android.gm".equals(packageName) || "com.android.vending".equals(packageName)) && !this.isOemScaned)) {
                            this.mVivoPmsImplHandler.sendEmptyMessage(i2);
                        }
                        PackageManagerService.resetPriorityAfterLockedSection();
                    } else {
                        File file = new File(BUILDIN_DIRS.get(BUILDIN_PKGS.get(packageName)), BUILDIN_PKGS.get(packageName) + Dmgen.APK_FILE_EXTENSION);
                        if (!file.exists()) {
                            PackageManagerService.resetPriorityAfterLockedSection();
                            return false;
                        }
                        Message msg2 = this.mVivoPmsImplHandler.obtainMessage(SCAN_GOG_FRAMEWORK_APPS);
                        VivoPmsUtils.VSysAppInstallParam vParams2 = new VivoPmsUtils.VSysAppInstallParam(packageName, observer, installParams.mInstallFlags, -100, vInfo, installParams.getUser().getIdentifier());
                        msg2.obj = vParams2;
                        msg2.arg1 = SCAN_GOG_FRAMEWORK_APPS;
                        this.mVivoPmsImplHandler.sendMessage(msg2);
                        PackageManagerService.resetPriorityAfterLockedSection();
                        return true;
                    }
                } catch (Throwable th) {
                    PackageManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        }
        return false;
    }

    /* JADX WARN: Can't wrap try/catch for region: R(13:5|92|(6:102|7|8|96|13|(2:15|16)(2:18|19))(3:96|13|(0)(0))|17|(1:88)|(1:(1:27)(1:28))(4:29|(1:36)(2:34|35)|(3:100|38|(2:40|(1:(1:46)(1:45))(5:47|48|49|(1:53)|54))(1:57))(0)|85)|(5:59|94|60|61|(1:66))|(3:69|98|70)|75|76|90|77|85) */
    /* JADX WARN: Removed duplicated region for block: B:15:0x003e A[Catch: all -> 0x0052, Exception -> 0x0059, TRY_LEAVE, TryCatch #2 {all -> 0x0052, blocks: (B:13:0x0034, B:15:0x003e, B:23:0x005a), top: B:92:0x0023 }] */
    /* JADX WARN: Removed duplicated region for block: B:18:0x004c  */
    /* JADX WARN: Removed duplicated region for block: B:26:0x0075  */
    /* JADX WARN: Removed duplicated region for block: B:29:0x0088 A[Catch: Exception -> 0x01c4, TryCatch #8 {Exception -> 0x01c4, blocks: (B:27:0x0077, B:29:0x0088, B:31:0x0091, B:34:0x009a, B:43:0x00f5), top: B:88:0x0073 }] */
    /* JADX WARN: Removed duplicated region for block: B:57:0x011b A[Catch: Exception -> 0x01c0, TRY_LEAVE, TryCatch #0 {Exception -> 0x01c0, blocks: (B:66:0x0151, B:64:0x012f, B:70:0x0175, B:75:0x017c, B:49:0x0108, B:51:0x010e, B:57:0x011b, B:60:0x0126), top: B:88:0x0073, inners: #3 }] */
    /* JADX WARN: Removed duplicated region for block: B:59:0x0125  */
    /* JADX WARN: Removed duplicated region for block: B:68:0x0170 A[ADDED_TO_REGION] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean interceptPackageInstallWithTrustedAPPStore(java.lang.String r17, java.lang.String r18, android.content.pm.IPackageInstallObserver2 r19, int r20, int r21, int r22, boolean r23) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 462
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.pm.VivoPmsImpl.interceptPackageInstallWithTrustedAPPStore(java.lang.String, java.lang.String, android.content.pm.IPackageInstallObserver2, int, int, int, boolean):boolean");
    }

    /* JADX WARN: Unreachable blocks removed: 2, instructions: 2 */
    private boolean interceptInstallWithVivoCustomWhiteBlackList(String packageName, String installerPackageName, IPackageInstallObserver2 observer, int userId) {
        if (isNormalType()) {
            return false;
        }
        VSlog.i(TAG, "check vcustom packageName=" + packageName + " userId=" + userId + " getCustomType()=" + this.mDevicePolicyManager.getCustomType());
        boolean goOn = true;
        int policy = -1;
        List<String> blist = null;
        List<String> wlist = null;
        int userId2 = userId == -1 ? ActivityManager.getCurrentUser() : userId;
        long callingId = Binder.clearCallingIdentity();
        try {
            if (userId2 == -1) {
                try {
                    userId2 = ActivityManager.getCurrentUser();
                } catch (Exception e) {
                    VSlog.e(TAG, "interceptInstallWithVivoCustomWhiteBlackList2 dpm :" + e);
                }
            }
            policy = this.mDevicePolicyManager.getRestrictionPolicy(null, 102, userId2);
            blist = this.mDevicePolicyManager.getRestrictionInfoList(null, 1101, userId2);
            wlist = this.mDevicePolicyManager.getRestrictionInfoList(null, 1102, userId2);
            Binder.restoreCallingIdentity(callingId);
            VSlog.i(TAG, " interceptInstallWithVivoCustomWhiteBlackList packageName=" + packageName + " policy=" + policy + " blist=" + blist + " wlist=" + wlist);
            try {
                switch (policy) {
                    case 3:
                        if (blist != null) {
                            if (blist.contains(packageName)) {
                                goOn = false;
                            }
                            break;
                        }
                        break;
                    case 4:
                        if (wlist != null) {
                            if (wlist != null) {
                                if (!wlist.contains(packageName)) {
                                    goOn = false;
                                }
                                break;
                            }
                        } else {
                            goOn = false;
                            break;
                        }
                        break;
                }
            } catch (Exception e2) {
            }
            if (!goOn) {
                boolean result = false;
                try {
                    result = isSystemPackageAndAlreadyInstalled(packageName, userId2);
                } catch (Exception e3) {
                    VSlog.e(TAG, "check " + packageName + " catch exception " + e3);
                }
                if (result) {
                    goOn = true;
                    VSlog.i(TAG, "" + packageName + " is sys app, InstallWhiteBlackList do not intercept.");
                }
            }
            if (goOn) {
                return false;
            }
            if (observer == null) {
                return true;
            }
            try {
                observer.onPackageInstalled(installerPackageName, -902, "INSTALL_FAILED_VIVO_CUSTOM_NOT_ALLOWED", (Bundle) null);
                return true;
            } catch (RemoteException e4) {
                return true;
            }
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(callingId);
            throw th;
        }
    }

    private boolean interceptUninstallWhiteBlackList(String packageName, IPackageDeleteObserver2 observer, int userId) {
        if (isNormalType()) {
            return false;
        }
        boolean goOn = true;
        int policy = -1;
        List<String> blist = null;
        List<String> wlist = null;
        long callingId = Binder.clearCallingIdentity();
        try {
            try {
                policy = this.mDevicePolicyManager.getRestrictionPolicy(null, 104, userId);
                blist = this.mDevicePolicyManager.getRestrictionInfoList(null, 1103, userId);
                wlist = this.mDevicePolicyManager.getRestrictionInfoList(null, 1104, userId);
            } catch (Exception e) {
                VSlog.e(TAG, "interceptUninstallWhiteBlackList2 dpm :" + e);
            }
            try {
                switch (policy) {
                    case 3:
                        if (blist != null && blist.contains(packageName)) {
                            goOn = false;
                            break;
                        }
                        break;
                    case 4:
                        if (wlist != null && !wlist.contains(packageName)) {
                            goOn = false;
                            break;
                        }
                        break;
                }
                if (!goOn) {
                    VSlog.i(TAG, "interceptUninstallWhiteBlackList delete " + packageName + " not alllow!");
                    if (observer == null) {
                        return true;
                    }
                    observer.onPackageDeleted(packageName, -3, (String) null);
                    return true;
                }
            } catch (RemoteException e2) {
                VSlog.i(TAG, "Observer no longer exists.");
            }
            return false;
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    private boolean isSystemPackageAndAlreadyInstalled(String packageName, int userId) {
        if (!TextUtils.isEmpty(packageName)) {
            long ident = Binder.clearCallingIdentity();
            try {
                PackageInfo packageInfo = this.mPms.mIPackageManager.getPackageInfo(packageName, 16384L, userId);
                if (packageInfo != null) {
                    ApplicationInfo appInfo = packageInfo.applicationInfo;
                    if (appInfo != null) {
                        boolean isSystemApp = false;
                        if ((appInfo.flags & 1) != 0) {
                            isSystemApp = true;
                        }
                        return isSystemApp;
                    }
                } else {
                    VSlog.i(TAG, "   " + packageName + " is not exist ");
                }
                return false;
            } finally {
                Binder.restoreCallingIdentity(ident);
            }
        }
        return false;
    }

    public void setEmmPackageCacheIfNeed() {
        if (this.mVivoPmsUtils.emmPackageCacheList != null && this.mVivoPmsUtils.emmPackageCacheList.size() > 0) {
            try {
                Iterator<VivoPmsUtils.EmmPackage> it = this.mVivoPmsUtils.emmPackageCacheList.iterator();
                while (it.hasNext()) {
                    VivoPmsUtils.EmmPackage emmPackage = it.next();
                    this.mDevicePolicyManager.setEmmPackage(emmPackage.packageName, emmPackage.info, emmPackage.add, emmPackage.userHandle);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "setEmmPackageCacheIfNeed dpm :" + e);
            }
        }
    }

    public boolean checkClearApplicationUserDataAllowed(String packageName, int userId) {
        if (isNormalType()) {
            return false;
        }
        long callingId = Binder.clearCallingIdentity();
        try {
            try {
                List<String> disallowedClearDataList = this.mDevicePolicyManager.getRestrictionInfoList(null, 1504, userId);
                if (disallowedClearDataList != null && disallowedClearDataList.contains(packageName)) {
                    VSlog.i(TAG, "Can not clear data for a disallowedClearData package: " + packageName);
                    Binder.restoreCallingIdentity(callingId);
                    return true;
                }
            } catch (Exception e) {
                VSlog.e(TAG, "checkClearApplicationUserDataAllowed2 dpm :" + e);
            }
            return false;
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    private boolean isNormalType() {
        return this.mDevicePolicyManager == null || this.mDevicePolicyManager.getCustomType() <= 0;
    }

    public int modifyDeleteFlags(int deleteFlags, int uid, String packageName) {
        String originPkg;
        int deleteFlagsTemp = deleteFlags;
        if (IS_SUPPORT_SYS_APP_UNINSTALL || this.mVgcSysUninstallableList != null) {
            if ((this.mSysCustomAppMap == null || !this.mSysCustomAppMap.containsKey(packageName)) && (this.mVgcSysUninstallableList == null || !this.mVgcSysUninstallableList.contains(packageName))) {
                deleteFlagsTemp &= -1048577;
            }
            if ((deleteFlagsTemp & DELETE_VIVO_SYS_APP) != 0) {
                String[] callingPgks = this.mPms.mIPackageManager.getPackagesForUid(uid);
                if (callingPgks != null) {
                    boolean find = false;
                    int length = callingPgks.length;
                    int i = 0;
                    while (true) {
                        if (i >= length) {
                            break;
                        }
                        String pkgTemp = callingPgks[i];
                        if (!VivoAppsRestriction.mDeleteFlagsWhitelist.contains(pkgTemp)) {
                            i++;
                        } else {
                            find = true;
                            VSlog.i(TAG, "Find " + pkgTemp + SPLIT_SPACE + uid);
                            break;
                        }
                    }
                    if (!find) {
                        deleteFlagsTemp &= -1048577;
                        VSlog.w(TAG, uid + " want uninstall " + packageName + ", but this is not allow!  ");
                    }
                }
            } else {
                String callingPkg = this.mPms.mIPackageManager.getNameForUid(uid);
                if (this.mVgcSysUninstallableList != null && this.mVgcSysUninstallableList.contains(packageName) && this.mPms.mRequiredUninstallerPackage.equals(callingPkg) && (originPkg = this.mCallingUninstallerMap.get(packageName)) != null) {
                    deleteFlagsTemp |= DELETE_VIVO_SYS_APP;
                    if (originPkg.equals("com.android.launcher3")) {
                        deleteFlagsTemp |= 16777216;
                    }
                    this.mCallingUninstallerMap.remove(packageName);
                }
            }
            if ((uid == 2000 || uid == 0) && this.mSysCustomAppMap != null && this.mSysCustomAppMap.containsKey(packageName)) {
                int deleteFlagsTemp2 = deleteFlagsTemp | DELETE_VIVO_SYS_APP;
                if (PackageManagerService.DEBUG_FOR_ALL) {
                    VSlog.d(TAG, "Allow adb unistall special apk " + packageName);
                    return deleteFlagsTemp2;
                }
                return deleteFlagsTemp2;
            }
            return deleteFlagsTemp;
        }
        return deleteFlagsTemp & (-1048577);
    }

    public void addDeletedSystemCustomApp(int returnCode, String packageName, int userId) {
        VSlog.i(TAG, "del end " + this.mDeletedSysAppList + " returnCode:" + returnCode + SPLIT_SPACE + this.mSysCustomAppMap + SPLIT_SPACE + packageName + SPLIT_SPACE + this.mDeletedSysAppList);
        if (returnCode == 1 && !isAnyInstalled(packageName, userId)) {
            if ((this.mSysCustomAppMap != null && this.mSysCustomAppMap.containsKey(packageName)) || (this.mVgcSysUninstallableList != null && this.mVgcSysUninstallableList.contains(packageName))) {
                boolean shouldWrite = true;
                PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
                PackageManagerService.boostPriorityForLockedSection();
                synchronized (packageManagerTracedLock) {
                    try {
                        PackageSetting installedPsTemp = (PackageSetting) this.mPms.mSettings.mPackages.get(packageName);
                        VSlog.i(TAG, "del  " + packageName + " installedPsTemp:" + installedPsTemp);
                        if (installedPsTemp != null) {
                            String codePathString = installedPsTemp.getPathString();
                            VSlog.i(TAG, "" + packageName + " codePath:" + codePathString);
                            if (codePathString != null && codePathString.contains("/system/custom")) {
                                shouldWrite = false;
                            } else if (codePathString != null && this.mVgcSysUninstallableList != null && this.mVgcSysUninstallableList.contains(packageName)) {
                                shouldWrite = false;
                            }
                        }
                    } catch (Throwable th) {
                        PackageManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
                PackageManagerService.resetPriorityAfterLockedSection();
                if (shouldWrite) {
                    synchronized (this.mSysCustomAppMap) {
                        if (!this.mDeletedSysAppList.contains(packageName)) {
                            this.mDeletedSysAppList.add(packageName);
                            VivoIoUtils.writePackageNameListToFile("data/system/v_deleted_sys_app.xml", this.mDeletedSysAppList, packageName, false);
                            if (PackageManagerService.DEBUG_REMOVE) {
                                VSlog.d(TAG, "#Should write to list " + this.mDeletedSysAppList);
                            }
                        } else {
                            VSlog.d(TAG, SPLIT_SPACE + packageName + " already in " + this.mDeletedSysAppList);
                        }
                    }
                    return;
                }
                if (PackageManagerService.DEBUG_REMOVE) {
                    VSlog.d(TAG, "Del app is not from custom, donot remove cache and local record; " + this.mDeletedSysAppList);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleInstallVCustomSysApp(VivoPmsUtils.VSysAppInstallParam vAppInstallParam) {
        if (vAppInstallParam == null) {
            return;
        }
        try {
            if (!checkInstallVSysAppIsReallyNeed(vAppInstallParam)) {
                try {
                    if (vAppInstallParam.observer != null) {
                        vAppInstallParam.observer.onPackageInstalled(vAppInstallParam.packageName, -1, "Not need install this app.", (Bundle) null);
                    }
                    VSlog.w(TAG, "Not need install " + vAppInstallParam.packageName + " already exist.");
                    return;
                } catch (RemoteException e) {
                    VSlog.w(TAG, "remote died.");
                }
            }
            final AndroidPackage installPkg = handleInstallVCustomSysAppInner(vAppInstallParam);
            if (installPkg == null) {
                try {
                    if (vAppInstallParam.observer != null) {
                        vAppInstallParam.observer.onPackageInstalled(vAppInstallParam.packageName, -905, "install failed.", (Bundle) null);
                        return;
                    }
                    return;
                } catch (RemoteException e2) {
                    VSlog.w(TAG, "remote died.");
                    return;
                }
            }
            if (vAppInstallParam.sendingBroadcast) {
                sendBroadCastAfterInstallVCustomSysAPpSuc(vAppInstallParam.packageName, vAppInstallParam.userId);
            }
            removeVCustomSysAppLocalDelMark(vAppInstallParam.packageName);
            if (this.mCustomAppsHelper != null) {
                this.mVivoPmsImplHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$handleInstallVCustomSysApp$5(installPkg);
                    }
                });
            }
            try {
                if (vAppInstallParam.observer != null) {
                    vAppInstallParam.observer.onPackageInstalled(vAppInstallParam.packageName, 1, "install succ.", (Bundle) null);
                }
            } catch (RemoteException e3) {
                VSlog.w(TAG, "remote died.");
            }
        } catch (Exception e4) {
            VSlog.e(TAG, "#check " + e4.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleInstallVCustomSysApp$5(AndroidPackage installPkg) {
        this.mCustomAppsHelper.disableBaseAppIfFullAppInstalled(installPkg);
    }

    private boolean checkInstallVSysAppIsReallyNeed(VivoPmsUtils.VSysAppInstallParam vAppInstallParam) {
        String existApkSourceDir;
        if ((vAppInstallParam.installFlags & 2) != 0) {
            VSlog.i(TAG, "will replace install " + vAppInstallParam.packageName);
            return true;
        }
        int myUserId = UserHandle.myUserId();
        ApplicationInfo appInfo = this.mPms.mIPackageManager.getApplicationInfo(vAppInstallParam.packageName, 0L, myUserId);
        if (appInfo == null || (existApkSourceDir = appInfo.sourceDir) == null || !existApkSourceDir.contains("/system/custom")) {
            return true;
        }
        if ((vAppInstallParam.installFlags & 2) != 0) {
            VSlog.i(TAG, "" + vAppInstallParam.packageName + " already install in system_custom, but installer request replace install it.");
            return true;
        }
        VSlog.w(TAG, vAppInstallParam.packageName + " already exist.");
        return false;
    }

    private AndroidPackage handleInstallVCustomSysAppInner(VivoPmsUtils.VSysAppInstallParam vAppInstallParam) {
        int scanFlags;
        AndroidPackage newPkg;
        PackageSetting ps;
        String apkPath = this.mSysCustomAppMap.get(vAppInstallParam.packageName);
        if (PackageManagerService.DEBUG_FOR_ALL) {
            VSlog.d(TAG, "handleInstallVCustomSysAppInner apkPath:" + apkPath);
        }
        if (apkPath == null) {
            return null;
        }
        File installPkgFile = new File(apkPath);
        if (!installPkgFile.exists()) {
            return null;
        }
        int parserFlags = 0 | 17;
        if (apkPath.contains("priv-app")) {
            int scanFlags2 = 70160 | 131072;
            scanFlags = scanFlags2;
        } else {
            scanFlags = 70160;
        }
        int installUserId = vAppInstallParam.userId;
        try {
            PackageSetting installedPkg = this.mPms.mSettings.getPackageLPr(vAppInstallParam.packageName);
            if (installedPkg != null) {
                boolean successful = this.mPms.setSystemAppInstallState(this.mPms.snapshotComputer(), vAppInstallParam.packageName, true, installUserId);
                VSlog.e(TAG, "setSystemAppInstallState:" + successful);
                AndroidPackage newPkg2 = installedPkg.getPkg();
                if (successful) {
                    vAppInstallParam.sendingBroadcast = false;
                } else {
                    int enableState = installedPkg.getEnabled(installUserId);
                    if (installedPkg.getPkg() == null) {
                        newPkg2 = this.mPms.initPackageTracedLI(installPkgFile, parserFlags, scanFlags);
                    } else if (enableState > 1) {
                        installedPkg.setEnabled(0, installUserId, "handleInstallVCustomSysApp");
                    }
                }
                newPkg = newPkg2;
            } else {
                AndroidPackage newPkg3 = this.mPms.initPackageTracedLI(installPkgFile, parserFlags, scanFlags);
                if (newPkg3 != null && installUserId != 0 && (ps = (PackageSetting) this.mPms.mSettings.mPackages.get(newPkg3.getPackageName())) != null) {
                    ps.setInstalled(false, 0);
                    boolean successful2 = this.mPms.setSystemAppInstallState(this.mPms.snapshotComputer(), vAppInstallParam.packageName, true, installUserId);
                    VSlog.e(TAG, "setSystemAppInstallState user " + installUserId + SPLIT_SPACE + successful2);
                    if (successful2) {
                        vAppInstallParam.sendingBroadcast = false;
                    } else {
                        ps.setInstalled(true, installUserId);
                    }
                }
                newPkg = newPkg3;
            }
            VSlog.i(TAG, "#install vCustomSys end " + newPkg);
            if (newPkg == null) {
                return null;
            }
            try {
                PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
                PackageManagerService.boostPriorityForLockedSection();
                synchronized (packageManagerTracedLock) {
                    try {
                        this.mPms.mInjector.getSharedLibrariesImpl().updateSharedLibraries(newPkg, this.mPms.mSettings.getPackageLPr(newPkg.getPackageName()), (AndroidPackage) null, (PackageSetting) null, Collections.unmodifiableMap(this.mPms.mPackages));
                    } finally {
                    }
                }
                PackageManagerService.resetPriorityAfterLockedSection();
            } catch (PackageManagerException e) {
                VSlog.e(TAG, "updateAllSharedLibrariesLPw failed: " + e.getMessage());
            }
            this.mPms.mAppDataHelper.prepareAppDataAfterInstallLIF(newPkg);
            PackageManagerTracedLock packageManagerTracedLock2 = this.mPms.mLock;
            PackageManagerService.boostPriorityForLockedSection();
            synchronized (packageManagerTracedLock2) {
                try {
                    PackageSetting ps2 = (PackageSetting) this.mPms.mSettings.mPackages.get(newPkg.getPackageName());
                    this.mPermissionManager.onPackageInstalled(newPkg, -1, PermissionManagerServiceInternal.PackageInstalledParams.DEFAULT, installUserId);
                    whitelistSystemAppPermissions(newPkg, ps2);
                    this.mPms.writeSettingsLPrTEMP();
                } finally {
                }
            }
            PackageManagerService.resetPriorityAfterLockedSection();
            return newPkg;
        } catch (PackageManagerException e2) {
            VSlog.w(TAG, "Failed to parse " + installPkgFile + ": " + e2.getMessage());
            return null;
        }
    }

    private void whitelistSystemAppPermissions(AndroidPackage newPkg, PackageSetting ps) {
        if (newPkg == null || newPkg.getRequestedPermissions() == null || ps == null) {
            return;
        }
        List<String> restictedPermissions = new ArrayList<>();
        for (String requestPerm : newPkg.getRequestedPermissions()) {
            Permission bp = null;
            if (0 != 0 && bp.isHardOrSoftRestricted()) {
                restictedPermissions.add(requestPerm);
            }
        }
    }

    private void removeVCustomSysAppLocalDelMark(String installPkgName) {
        synchronized (this.mSysCustomAppMap) {
            if (PackageManagerService.DEBUG_REMOVE) {
                VSlog.i(TAG, "##InstallDone1 for " + installPkgName + SPLIT_SPACE + this.mSysCustomAppMap + " mDeletedSysAppList:" + this.mDeletedSysAppList);
            }
            if (this.mSysCustomAppMap.containsKey(installPkgName) && this.mDeletedSysAppList.contains(installPkgName)) {
                this.mDeletedSysAppList.remove(installPkgName);
                VivoIoUtils.writePackageNameListToFile("data/system/v_deleted_sys_app.xml", this.mDeletedSysAppList, installPkgName, false);
                String codePath = this.mSysCustomAppMap.get(installPkgName);
                if (codePath != null && !codePath.startsWith("/system/custom")) {
                    this.mSysCustomAppMap.remove(installPkgName);
                    this.mSuportUninstallSysAppABPathMap.remove(installPkgName);
                    VSlog.d(TAG, "remove sca:" + codePath);
                }
                if (PackageManagerService.DEBUG_REMOVE) {
                    VSlog.d(TAG, "##InstallDone1  mDeletedSysAppList:" + this.mDeletedSysAppList);
                }
            }
        }
    }

    public void sendBroadCastAfterInstallVCustomSysAPpSuc(String packageName) {
        sendBroadCastAfterInstallVCustomSysAPpSuc(packageName, ActivityManager.getCurrentUser());
    }

    public void sendBroadCastAfterInstallVCustomSysAPpSuc(String packageName, int userId) {
        int pkgUid = this.mPms.mIPackageManager.getPackageUid(packageName, 0L, UserHandle.myUserId());
        Bundle extras = new Bundle(1);
        extras.putInt("android.intent.extra.UID", pkgUid);
        int[] firstUsers = {userId};
        VSlog.i(TAG, "##package " + packageName + SPLIT_SPACE + pkgUid + "  install suc, send bc.");
        this.mPms.sendPackageBroadcast("android.intent.action.PACKAGE_ADDED", packageName, extras, 0, (String) null, (IIntentReceiver) null, firstUsers, (int[]) null, this.mPms.getVisibilityAllowListForSystem(packageName, firstUsers), (Bundle) null);
    }

    public void sendPackageAddedBroadcast(String packageName, boolean update) {
        int pkgUid = this.mPms.mIPackageManager.getPackageUid(packageName, 0L, UserHandle.myUserId());
        Bundle extras = new Bundle(2);
        extras.putInt("android.intent.extra.UID", pkgUid);
        if (update) {
            extras.putBoolean("android.intent.extra.REPLACING", true);
        }
        int[] firstUsers = {ActivityManager.getCurrentUser()};
        VSlog.i(TAG, "##package " + packageName + SPLIT_SPACE + pkgUid + "  install suc, send bc.");
        this.mPms.sendPackageBroadcast("android.intent.action.PACKAGE_ADDED", packageName, extras, 0, (String) null, (IIntentReceiver) null, (int[]) null, (int[]) null, this.mPms.getVisibilityAllowListForSystem(packageName, firstUsers), (Bundle) null);
    }

    public void sendSpecialBroadCast() {
        this.mVivoPmsImplHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$sendSpecialBroadCast$6();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendSpecialBroadCast$6() {
        Intent mIntent = new Intent("vivo.intent.action.INSTALLED_LOGLADECK");
        mIntent.setPackage("com.vivo.daemonService");
        this.mContext.sendBroadcast(mIntent);
    }

    public void sendUpdatingBroadcast(final String packageName, final int status) {
        this.mVivoPmsImplHandler.postDelayed(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda17
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$sendUpdatingBroadcast$7(packageName, status);
            }
        }, status * 100);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendUpdatingBroadcast$7(String packageName, int status) {
        Intent upIntent = new Intent("com.vivo.intent.action.UPDATING_PACKAGES_STATUS");
        upIntent.putExtra("updating_pkg", packageName);
        upIntent.putExtra("updating_status", status);
        upIntent.addFlags(1140850688);
        if (PackageManagerService.DEBUG) {
            VSlog.i(TAG, "updating broadcast:" + packageName + ',' + status);
        }
        this.mContext.sendBroadcastAsUser(upIntent, UserHandle.CURRENT, "com.vivo.permission.UPDATING_PACKAGES_STATUS");
    }

    public Map<String, String> getUninstallSysAppMap() {
        if (!IS_SUPPORT_SYS_APP_UNINSTALL) {
            return new HashMap();
        }
        if (!this.mSystemReady) {
            return new HashMap();
        }
        int callingUid = Binder.getCallingUid();
        int compResult = 0;
        if (callingUid != 1000) {
            compResult = this.mPms.mIPackageManager.checkUidSignatures(callingUid, 1000);
        }
        if (compResult != 0) {
            return new HashMap();
        }
        VSlog.i(TAG, "callingUid " + callingUid + " get support uninstall sys app, size:" + this.mSuportUninstallSysAppABPathMap.size());
        if (PackageManagerService.DEBUG_FOR_ALL) {
            VSlog.d(TAG, "Support uninstall sys app info:" + this.mSuportUninstallSysAppABPathMap);
        }
        return this.mSuportUninstallSysAppABPathMap;
    }

    public boolean isAdbUnInstallNeedVerify(boolean chatty, String packageName, String internalPackageName, IPackageDeleteObserver2 observer, int flags, int callingUid, int callingPid, boolean isEng, boolean isOverseas, int userId) throws Throwable {
        PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
        PackageManagerService.boostPriorityForLockedSection();
        synchronized (packageManagerTracedLock) {
            try {
            } catch (Throwable th) {
                th = th;
            }
            try {
                PackageSetting uninstalledPsTemp = (PackageSetting) this.mPms.mSettings.mPackages.get(packageName);
                try {
                    boolean needVerify = this.mVivoUninstallMgr.handleForAdbUnInstallVerify(chatty, packageName, internalPackageName, observer, uninstalledPsTemp, flags, callingUid, callingPid, isEng, isOverseas, userId);
                    VSlog.w(TAG, "not silent uninstall, needVerify? " + needVerify);
                    PackageManagerService.resetPriorityAfterLockedSection();
                    return needVerify;
                } catch (Exception e) {
                    VSlog.w(TAG, "uninstall ," + e.toString());
                    PackageManagerService.resetPriorityAfterLockedSection();
                    return false;
                }
            } catch (Throwable th2) {
                th = th2;
                PackageManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public void scheduleAdbUnInstallObserver(String packageName, int resultCode, int callbackType) {
        this.mVivoUninstallMgr.scheduleAdbUnInstallObserver(packageName, resultCode, callbackType);
    }

    public Boolean isPkgInDeletedSysAppList(String packageName) {
        synchronized (this.mSysCustomAppMap) {
            if (this.mDeletedSysAppList.contains(packageName)) {
                return true;
            }
            return false;
        }
    }

    public void isNeedSkipInstallAndAddFlag(ParsedPackage pkg, PackageSetting installedPkgSetting) throws PackageManagerException {
        initSysCustomAndSkipDeleted(pkg);
        skipScanUpdatedBuiltIn3PartApp(pkg, installedPkgSetting);
        skipScanDeletedBuiltIn3PartApp(pkg);
        skipScanBrushDeviceApp(pkg);
        addFlagsForSystemCustomApp(pkg, installedPkgSetting);
        skipScanUpdatedVgcPartApp(pkg, installedPkgSetting);
        skipScanDeletedVgcPartApp(pkg);
        skipScanMemoryBlackApps(pkg, installedPkgSetting);
        skipFactoryBlackListApps(pkg);
        skipScanPJA(pkg);
    }

    /* JADX INFO: Thrown type has an unknown type hierarchy: com.android.server.pm.PackageManagerException */
    private void skipScanPJA(ParsedPackage pkg) throws PackageManagerException {
        if (!this.shouldInstallPJA && "com.payjoy.access".equals(pkg.getPackageName()) && !pkg.getPath().startsWith("/data/app")) {
            VSlog.i(TAG, "skip scan pja!");
            throw new PackageManagerException(-23, "skip scan pja:" + pkg.getPackageName());
        }
    }

    /* JADX INFO: Thrown type has an unknown type hierarchy: com.android.server.pm.PackageManagerException */
    private void skipFactoryBlackListApps(ParsedPackage pkg) throws PackageManagerException {
        String packageName = pkg.getPackageName();
        if (this.isInFactoryMode && this.mAutoStartBlackList != null && this.mAutoStartBlackList.contains(packageName)) {
            VSlog.i(TAG, "It is in auto start blacklist, We do not need to scan:" + packageName);
            throw new PackageManagerException(-23, packageName + ", It is in auto start blacklist, We do not need to scan! ####");
        }
    }

    /* JADX INFO: Thrown type has an unknown type hierarchy: com.android.server.pm.PackageManagerException */
    public void initSysCustomAndSkipDeleted(ParsedPackage pkg) throws PackageManagerException {
        String apkPath;
        if (IS_SUPPORT_SYS_APP_UNINSTALL) {
            synchronized (this.mSysCustomAppMap) {
                if (!this.mSystemReady) {
                    String codePath = pkg.getPath();
                    String baseCodePath = pkg.getBaseApkPath();
                    String packageName = pkg.getPackageName();
                    if (PackageManagerService.DEBUG_FOR_ALL) {
                        VSlog.d(TAG, "##scan " + packageName + " codePath:" + codePath + " baseCodePath:" + baseCodePath);
                    }
                    if (PackageManagerService.DEBUG_FOR_ALL) {
                        VSlog.d(TAG, "Map1 " + this.mSysCustomAppMap + SPLIT_SPACE + this.mDeletedSysAppList);
                    }
                    if (((codePath != null && codePath.contains("/system/custom")) || isChangedToUninstallableAndUninstalled(packageName)) && !this.mSysCustomAppMap.containsKey(packageName)) {
                        VSlog.i(TAG, "##will add " + packageName);
                        this.mSysCustomAppMap.put(packageName, codePath);
                        this.mSuportUninstallSysAppABPathMap.put(packageName, baseCodePath);
                    }
                    if (this.mSysCustomAppMap.containsKey(packageName) && this.mDeletedSysAppList.contains(packageName) && codePath.contains("/system/custom")) {
                        PackageSetting ps = this.mPms.mSettings.getPackageLPr(packageName);
                        if (this.mPms.isDeviceUpgrading() && ps != null && ps.getVersionCode() < pkg.getLongVersionCode()) {
                            removeVCustomSysAppLocalDelMark(packageName);
                            VSlog.d(TAG, "update to preinstall custom:" + packageName);
                        } else {
                            throw new PackageManagerException(UNKNOWN_UID, packageName + ", This app has uninstalled from custom, so not install! ####");
                        }
                    }
                }
            }
        }
        if (!this.mSystemReady) {
            if (!ArrayUtils.isEmpty(this.mVgcKeepSysAppsList) && this.mVgcSysUninstallableList != null && this.mVgcSysUninstallableList.contains(pkg.getPackageName()) && this.mVgcKeepSysAppsList.contains(pkg.getPackageName()) && (apkPath = pkg.getBaseApkPath()) != null && !apkPath.startsWith("/data/app")) {
                this.mVgcKeepSysAppsMap.put(pkg.getPackageName(), pkg.getBaseApkPath());
            }
            if (this.mDeletedSysAppList.contains(pkg.getPackageName()) && pkg.getPath() != null && !pkg.getPath().startsWith("/data/app")) {
                throw new PackageManagerException(UNKNOWN_UID, pkg.getPackageName() + ", This app has uninstalled from custom, so not install! ####");
            }
        }
    }

    private boolean isChangedToUninstallableAndUninstalled(String packageName) {
        if (this.mDeletedSysAppList.contains(packageName) && !this.mVgcSysUninstallableList.contains(packageName)) {
            VSlog.d(TAG, "isChangedToUninstallableAndUninstalled:" + packageName);
            return true;
        }
        return false;
    }

    /* JADX INFO: Thrown type has an unknown type hierarchy: com.android.server.pm.PackageManagerException */
    public void skipScanUpdatedBuiltIn3PartApp(ParsedPackage pkg, PackageSetting installedPkgSetting) throws PackageManagerException {
        if (isBuildInThirdAppPath(pkg.getPath())) {
            ArrayList<String> builtIn3PartAppPkgNameList = this.mVivoPmsUtils.getBuiltIn3PartAppPkgNameList();
            if (!builtIn3PartAppPkgNameList.contains(pkg.getPackageName())) {
                builtIn3PartAppPkgNameList.add(pkg.getPackageName());
            }
            if (installedPkgSetting != null) {
                if (PackageManagerService.DEBUG_PACKAGE_SCANNING) {
                    VLog.d(TAG, "Examining " + pkg.getPath() + " and requiring known paths " + installedPkgSetting.getPathString());
                }
                if (pkg.getPath().equals(installedPkgSetting.getPathString())) {
                    return;
                }
                if (pkg.getLongVersionCode() <= installedPkgSetting.getVersionCode()) {
                    throw new PackageManagerException(-23, "Application package " + pkg.getPackageName() + " found at " + pkg.getPath() + " but expected at " + installedPkgSetting.getPathString() + "; ignoring.");
                }
                if ("com.vivo.healthcode".equals(pkg.getPackageName()) && this.mPms.isDeviceUpgrading()) {
                    synchronized (this.mDeletedBuiltIn3PartAppList) {
                        if (this.mDeletedBuiltIn3PartAppList.contains(pkg.getPackageName())) {
                            this.mDeletedBuiltIn3PartAppList.remove(pkg.getPackageName());
                            VivoIoUtils.writePackageNameListToFile("data/system/v_deleted_built_in_app.xml", this.mDeletedBuiltIn3PartAppList, pkg.getPackageName(), false);
                        }
                    }
                }
            }
        }
    }

    public boolean isSkipRemoveCodePath(File codePath) throws IOException {
        if (PackageManagerService.DEBUG_REMOVE) {
            VSlog.d(TAG, "removeCodePathLI call INSTALL TO rm  " + codePath);
        }
        if (codePath != null) {
            try {
                String path = codePath.getCanonicalPath();
                if (path != null && isBuildInThirdAppPath(path)) {
                    VSlog.w(TAG, "" + path + " is not need remove.");
                    removeBuildInOatArtifacts(path, codePath.getName());
                    return true;
                }
                if (path != null && path.contains("/system/custom")) {
                    VSlog.w(TAG, "" + path + " is not need remove.");
                    removeBuildInOatArtifacts(path, codePath.getName());
                    return true;
                }
                if (path != null && path.contains(VivoPmsVgcUtils.DATA_VGC_DATA_PATH)) {
                    VSlog.w(TAG, "" + path + " is not need remove.");
                    removeBuildInOatArtifacts(path, codePath.getName());
                    return true;
                }
                if (path != null && path.contains(VivoPmsVgcUtils.COTA_DATA_PATH)) {
                    VSlog.w(TAG, "" + path + " is not need remove.");
                    return true;
                }
                return false;
            } catch (Exception e) {
                VSlog.e(TAG, "file path " + codePath + SPLIT_SPACE + e.toString());
                return false;
            }
        }
        return false;
    }

    private void removeBuildInOatArtifacts(String codePath, String pkgName) {
        try {
            FileUtils.deleteContentsAndDir(new File(codePath + "/lib"));
            String oatPath = codePath + "/oat";
            File oatFile = new File(oatPath);
            if (oatFile.exists()) {
                this.mPms.mInstaller.rmPackageDir(pkgName, oatPath);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "removeBuildInOatArtifacts e:" + e.getMessage(), e);
        }
    }

    /* JADX INFO: Thrown type has an unknown type hierarchy: com.android.server.pm.PackageManagerException */
    public void skipScanBrushDeviceApp(ParsedPackage pkg) throws PackageManagerException {
        if ("com.vivo.daemonService".equals(pkg.getPackageName())) {
            String codePath = pkg.getPath();
            VSlog.i(TAG, "codePath:" + codePath + " pkg:" + pkg);
            if (!"/system/app/VivoDaemonService".equals(codePath)) {
                throw new PackageManagerException(-2, "Application package " + pkg.getPackageName() + " from " + codePath + " is INVALIED apk.  Skipping duplicate.");
            }
        }
    }

    public void setDetailPackageForResolveIntent(Intent intent, int userId) {
        if (!this.mIsOverseas && "android.intent.action.VIEW".equals(intent.getAction()) && intent.getDataString() != null && intent.getPackage() == null && intent.getComponent() == null) {
            String scheme = intent.getScheme();
            if ("market".equals(scheme) && this.mPms.mIPackageManager.getPackageInfo("com.bbk.appstore", 0L, userId) != null) {
                intent.setPackage("com.bbk.appstore");
            }
        }
    }

    private void grantRuntimePermissionsForPkg(AndroidPackage pkg, boolean systemFixed) {
        Set<String> requestedPermissions = pkg.getRequestedPermissions();
        for (String permission : requestedPermissions) {
            int flags = this.mPms.mIPackageManager.getPermissionFlags(permission, pkg.getPackageName(), 0);
            Permission bp = this.mPermissionManager.getPermissionTEMP(permission);
            if (bp != null && (bp.isRuntime() || bp.isDevelopment())) {
                if ((flags & 20) == 0) {
                    this.mPms.mIPackageManager.grantRuntimePermission(pkg.getPackageName(), permission, 0);
                    int newFlags = 32;
                    if (systemFixed) {
                        newFlags = 32 | 16;
                    }
                    int newFlags2 = newFlags;
                    this.mPms.mIPackageManager.updatePermissionFlags(permission, pkg.getPackageName(), newFlags2, newFlags2, false, 0);
                }
            }
        }
    }

    public boolean isTestApp(String packageName) {
        if (this.mVivoPmsUtils.isGMSApk(packageName)) {
            return true;
        }
        return false;
    }

    public boolean isDeletedSpecialSysPkg(String packageName) {
        synchronized (this.mSysCustomAppMap) {
            if (packageName != null) {
                if (this.mDeletedSysAppList.contains(packageName) && mSpecialDeletedSysPkgs.contains(packageName)) {
                    return true;
                }
            }
            return false;
        }
    }

    public void doubleAppInstallMessageHandle(Message msg, Context context) {
        if (FtBuild.getTierLevel() == 0 && isDoubleInstanceEnable() && msg != null) {
            if (msg.arg1 == 1000) {
                this.mDoubleAppInstallMap.put("p_r", "com.android.settings");
            } else {
                String[] callingPackages = this.mPms.mIPackageManager.getPackagesForUid(msg.arg1);
                if (callingPackages != null && callingPackages.length > 0) {
                    this.mDoubleAppInstallMap.put("p_r", callingPackages[0]);
                }
            }
            this.mDoubleAppInstallMap.put("p_c", "1");
            this.mDoubleAppInstallMap.put("p_d", (String) msg.obj);
            try {
                EventTransfer.getInstance().singleEvent("F292", "F292|10004", System.currentTimeMillis(), 0L, this.mDoubleAppInstallMap);
            } catch (IllegalArgumentException e) {
                e.printStackTrace();
            }
        }
    }

    public boolean checkDoubleAppUserid(int userId) {
        if (isDoubleInstanceEnable() && userId == 999) {
            return true;
        }
        return false;
    }

    public int getDoubleAppUserid() {
        if (!isDoubleInstanceEnable()) {
            return ProcessList.INVALID_ADJ;
        }
        int userid = this.mPms.mUserManager.getDoubleAppUserId();
        return userid;
    }

    public boolean isDoubleInstanceEnable() {
        return CloneUserUtils.isFeatureEnable();
    }

    public boolean isFindParentPreferredActivity(int userId, List<ResolveInfo> query) {
        if (userId != 999) {
            return false;
        }
        for (int i = 0; i < query.size(); i++) {
            ApplicationInfo applicationInfo = query.get(i).activityInfo.applicationInfo;
            if (applicationInfo != null && (applicationInfo.flags & 8388608) != 0) {
                VSlog.i(TAG, "isFindParentPreferredActivity has clone result packageName : " + applicationInfo.packageName);
                return false;
            }
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleInstallOemApp(boolean isReplace, VivoPmsUtils.VSysAppInstallParam vOemInstallParam) throws Exception {
        if (isReplace) {
            String path = BUILDIN_DIRS.get(BUILDIN_PKGS.get(vOemInstallParam.packageName));
            File file = new File(path, BUILDIN_PKGS.get(vOemInstallParam.packageName) + Dmgen.APK_FILE_EXTENSION);
            installGgPackage(isReplace, file, vOemInstallParam);
            this.mVivoPmsImplHandler.sendEmptyMessageDelayed(SCAN_GOG_FRAMEWORK_APPS, 1000L);
            return;
        }
        for (String s : BUILDIN_DIRS.keySet()) {
            String path2 = BUILDIN_DIRS.get(s);
            File file2 = new File(path2, s + Dmgen.APK_FILE_EXTENSION);
            installGgPackage(isReplace, file2, vOemInstallParam);
        }
    }

    private void installGgPackage(boolean isReplace, File file, VivoPmsUtils.VSysAppInstallParam vOemInstallParam) throws Exception {
        int scanFlags;
        boolean z;
        if (file == null || !file.exists()) {
            VSlog.i(TAG, "file not exists " + file);
            if (vOemInstallParam != null && vOemInstallParam.observer != null) {
                vOemInstallParam.observer.onPackageInstalled(vOemInstallParam.packageName, -906, "install failed.", (Bundle) null);
                return;
            }
            return;
        }
        boolean isPackage = PackageParser.isApkFile(file) && !PackageInstallerService.isStageName(file.getName());
        if (!isPackage) {
            if (vOemInstallParam != null && vOemInstallParam.observer != null) {
                vOemInstallParam.observer.onPackageInstalled(vOemInstallParam.packageName, -907, "install failed.", (Bundle) null);
                return;
            }
            return;
        }
        File gOem = new File(Environment.getOemDirectory(), "priv-app");
        File oemAppDir = new File(Environment.getOemDirectory(), "app");
        File privilegedProductAppDir = new File(Environment.getProductDirectory(), "priv-app");
        File productAppDir = new File(Environment.getProductDirectory(), "app");
        String path = file.getAbsolutePath();
        if (FileUtils.contains(gOem.getCanonicalPath(), path)) {
            int scanFlags2 = 66064 | 262144 | 131072;
            scanFlags = scanFlags2;
        } else if (FileUtils.contains(oemAppDir.getCanonicalPath(), path)) {
            int scanFlags3 = 66064 | 262144;
            scanFlags = scanFlags3;
        } else if (FileUtils.contains(privilegedProductAppDir.getCanonicalPath(), path)) {
            int scanFlags4 = 66064 | DELETE_VIVO_SYS_APP | 131072;
            scanFlags = scanFlags4;
        } else if (!FileUtils.contains(productAppDir.getCanonicalPath(), path)) {
            scanFlags = 66064;
        } else {
            int scanFlags5 = 66064 | DELETE_VIVO_SYS_APP;
            scanFlags = scanFlags5;
        }
        String pkgName = isReplace ? vOemInstallParam.packageName : "com.google.android.gsf";
        AndroidPackage newPkg = null;
        try {
            newPkg = this.mPms.initPackageTracedLI(file, 17, scanFlags);
        } catch (PackageManagerException e) {
            VSlog.w(TAG, "Failed to parse " + file + ": " + e.getMessage());
        }
        if (newPkg == null) {
            if (vOemInstallParam != null && vOemInstallParam.observer != null) {
                vOemInstallParam.observer.onPackageInstalled(vOemInstallParam.packageName, -908, "install failed.", (Bundle) null);
                return;
            }
            return;
        }
        if (vOemInstallParam == null || vOemInstallParam.observer == null) {
            z = true;
        } else {
            sendBroadCastAfterInstallVCustomSysAPpSuc(pkgName);
            z = true;
            vOemInstallParam.observer.onPackageInstalled(vOemInstallParam.packageName, 1, "install succ.", (Bundle) null);
        }
        SystemProperties.set("persist.vivo.oem.scaned", "yes");
        this.isOemScaned = z;
        try {
            PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
            PackageManagerService.boostPriorityForLockedSection();
            synchronized (packageManagerTracedLock) {
                try {
                    this.mPms.mInjector.getSharedLibrariesImpl().updateSharedLibraries(newPkg, this.mPms.mSettings.getPackageLPr(newPkg.getPackageName()), (AndroidPackage) null, (PackageSetting) null, Collections.unmodifiableMap(this.mPms.mPackages));
                } finally {
                }
            }
            PackageManagerService.resetPriorityAfterLockedSection();
        } catch (PackageManagerException e2) {
            VSlog.e(TAG, "updateAllSharedLibrariesLPw failed: " + e2.getMessage());
        }
        this.mPms.mAppDataHelper.prepareAppDataAfterInstallLIF(newPkg);
        PackageManagerTracedLock packageManagerTracedLock2 = this.mPms.mLock;
        PackageManagerService.boostPriorityForLockedSection();
        synchronized (packageManagerTracedLock2) {
            try {
            } finally {
            }
        }
        PackageManagerService.resetPriorityAfterLockedSection();
        if (!isReplace) {
            this.mPms.mIPackageManager.setApplicationEnabledSetting(newPkg.getPackageName(), 2, 0, 0, (String) null);
        }
    }

    public boolean isGgPackage(String packageName) {
        PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
        PackageManagerService.boostPriorityForLockedSection();
        synchronized (packageManagerTracedLock) {
            try {
                this.mPms.mSettings.getPackageLPr(packageName);
            } catch (Throwable th) {
                PackageManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        PackageManagerService.resetPriorityAfterLockedSection();
        return false;
    }

    public boolean checkBattleModeOn() {
        return this.isBattleModeOn;
    }

    public boolean checkGrantedForBattleMode(String permName, int callingUid) {
        if (this.isBattleModeOn && "android.permission.ACCESS_NETWORK_STATE".equals(permName) && callingUid == this.battleAppUid) {
            return true;
        }
        return false;
    }

    public void configBattleModeTag(PrintWriter pw, String[] args, int opti) {
        if (opti >= args.length) {
            return;
        }
        this.isBattleModeOn = !SystemAutoRecoverService.VALUE_SWITCH_OFF.equals(args[opti]);
        if (this.isBattleModeOn && opti + 1 < args.length) {
            try {
                this.battleAppUid = Integer.parseInt(args[opti + 1]);
            } catch (NumberFormatException e) {
                e.printStackTrace();
            }
        } else {
            this.battleAppUid = -1;
        }
        pw.print("battlemode = ");
        pw.print(this.isBattleModeOn);
        pw.print(" battleAppUid = ");
        pw.println(this.battleAppUid);
    }

    public boolean needPersistPermInfo(PackageParser.Package pkg, int userId) {
        if (pkg == null || pkg.packageName == null || this.mIsOverseas) {
            return false;
        }
        return checkDoubleAppUserid(userId) || pkg.isSystem() || pkg.isPrivileged() || pkg.isUpdatedSystemApp();
    }

    public int handleUserIdByVivo(int userId, String pkg) {
        return userId;
    }

    public void updateSettingsInternalLIBoost(String packageName, int dat) {
        AbsVivoPerfManager ux_perf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager(this.mContext);
        if (ux_perf != null && packageName != null) {
            if (VPerfControl.isLessAndoidT()) {
                ux_perf.perfUXEngine_events(8, 0, packageName, 0);
            }
            ux_perf.perfEvent(4259, packageName, 2, new int[]{0, 0});
        }
    }

    public void preparePackageLIBoost(String packageName, int dat) {
        AbsVivoPerfManager ux_perf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager(this.mContext);
        if (ux_perf != null && packageName != null) {
            if (VPerfControl.isLessAndoidT()) {
                ux_perf.perfUXEngine_events(8, 0, packageName, 1);
            }
            ux_perf.perfEvent(4242, packageName, 2, new int[]{0, -1});
        }
    }

    public void deletePackageX(boolean res, String packageName, int userId) {
        AbsVivoPerfManager ux_perf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager(this.mContext);
        if (ux_perf != null && res && packageName != null) {
            if (VPerfControl.isLessAndoidT()) {
                ux_perf.perfUXEngine_events(7, 0, packageName, userId);
            }
            ux_perf.perfEvent(4260, packageName, 2, new int[]{userId, 0});
        }
    }

    public boolean isNeedVerifyAdbInstall(String packageName, int installerUid, int installFlags, int sessionId, SigningDetails signingDetails) throws NumberFormatException {
        boolean needVerify = this.mVivoPmsUtils.isNeedVerifyAdbInstall(packageName, installerUid, installFlags, signingDetails);
        if (needVerify) {
            Intent intent = new Intent("android.content.pm.action.CONFIRM_INSTALL");
            intent.setPackage(this.mPms.getPackageInstallerPackageName());
            intent.putExtra("android.content.pm.extra.SESSION_ID", sessionId);
            intent.putExtra("android.content.pm.extra.STATUS", -1);
            intent.putExtra("install_app_from_adb", "adb");
            intent.putExtra("requestTime", String.valueOf(SystemClock.elapsedRealtime()));
            intent.putExtra("installFlags", installFlags);
            intent.addFlags(268435456);
            String currentUserId = SystemProperties.get("persist.sys.currentuser", "0");
            int userId = 0;
            try {
                userId = Integer.parseInt(currentUserId);
            } catch (NumberFormatException e) {
                e.printStackTrace();
            }
            this.mContext.startActivityAsUser(intent, UserHandle.of(userId));
        }
        return needVerify;
    }

    public void scanDirForThirdApp(int scanFlags, PackageParser2 packageParser, ExecutorService executorService) {
        scanDirForVgcData(scanFlags, packageParser, executorService);
        scanPreloadDir(scanFlags, packageParser, executorService);
    }

    private void scanPreloadDir(int scanFlags, PackageParser2 packageParser, ExecutorService executorService) {
        VSlog.i(TAG, "scan preload apps.");
        File preloadDir = new File("/data/preload");
        if (preloadDir.exists()) {
            this.mPms.mInitAppsHelper.scanDirTracedLI(preloadDir, 0, scanFlags, packageParser, executorService, (ApexManager.ActiveApexInfo) null);
        }
    }

    public void scanDirForVgcSystem(int scanFlags, PackageParser2 packageParser, ExecutorService executorService) {
        VSlog.i(TAG, "scan VGC system apps.");
        scanDirTracedLIForVGCSystem(scanFlags, packageParser, executorService);
    }

    public void scanDirForVgcData(int scanFlags, PackageParser2 packageParser, ExecutorService executorService) {
        VSlog.i(TAG, "scan VGC data apps.");
        File dataVgcDataDir = new File(VivoPmsVgcUtils.DATA_VGC_DATA_PATH);
        if (dataVgcDataDir.exists()) {
            this.mPms.mInitAppsHelper.scanDirTracedLI(dataVgcDataDir, 0, scanFlags, packageParser, executorService, (ApexManager.ActiveApexInfo) null);
        }
        File cotaDataDir = new File(VivoPmsVgcUtils.COTA_DATA_PATH);
        if (cotaDataDir.exists()) {
            this.mPms.mInitAppsHelper.scanDirTracedLI(cotaDataDir, 0, scanFlags, packageParser, executorService, (ApexManager.ActiveApexInfo) null);
        }
    }

    private void scanDirTracedLIForVGCSystem(int scanFlags, PackageParser2 packageParser, ExecutorService executorService) {
        File dataVgcPrivDir = new File(VivoPmsVgcUtils.DATA_VGC_PRIV_APP_PATH);
        if (dataVgcPrivDir.exists() && !FtDeviceInfo.isShieldCertificated()) {
            this.mPms.mInitAppsHelper.scanDirTracedLI(dataVgcPrivDir, this.mPms.getDefParseFlags() | 16, scanFlags | 65536 | 131072, packageParser, executorService, (ApexManager.ActiveApexInfo) null);
        }
        File dataVgcAppDir = new File(VivoPmsVgcUtils.DATA_VGC_APP_PATH);
        if (dataVgcAppDir.exists()) {
            this.mPms.mInitAppsHelper.scanDirTracedLI(dataVgcAppDir, this.mPms.getDefParseFlags() | 16, scanFlags | 65536, packageParser, executorService, (ApexManager.ActiveApexInfo) null);
        }
        File cotaPrivDir = new File(VivoPmsVgcUtils.COTA_PRIV_APP_PATH);
        if (cotaPrivDir.exists()) {
            this.mPms.mInitAppsHelper.scanDirTracedLI(cotaPrivDir, this.mPms.getDefParseFlags() | 16, scanFlags | 65536 | 131072, packageParser, executorService, (ApexManager.ActiveApexInfo) null);
        }
        File cotaThirdPrivDir = new File(VivoPmsVgcUtils.COTA_THIRD_PRIV_APP_PATH);
        if (cotaThirdPrivDir.exists()) {
            this.mPms.mInitAppsHelper.scanDirTracedLI(cotaThirdPrivDir, this.mPms.getDefParseFlags() | 16, scanFlags | 65536 | 131072, packageParser, executorService, (ApexManager.ActiveApexInfo) null);
        }
        File cotaAppDir = new File(VivoPmsVgcUtils.COTA_APP_PATH);
        if (cotaAppDir.exists()) {
            this.mPms.mInitAppsHelper.scanDirTracedLI(cotaAppDir, this.mPms.getDefParseFlags() | 16, scanFlags | 65536, packageParser, executorService, (ApexManager.ActiveApexInfo) null);
        }
        File cotaThirdAppDir = new File(VivoPmsVgcUtils.COTA_THIRD_APP_PATH);
        if (cotaThirdAppDir.exists()) {
            this.mPms.mInitAppsHelper.scanDirTracedLI(cotaThirdAppDir, this.mPms.getDefParseFlags() | 16, scanFlags | 65536, packageParser, executorService, (ApexManager.ActiveApexInfo) null);
        }
    }

    private boolean isNeedIgnoreForVgc(File scanDir, File file) {
        String path = scanDir.getPath();
        String fileName = file.getName();
        if (path != null && fileName != null) {
            if (this.mVgcBlackListApps != null && !this.mVgcBlackListApps.isEmpty()) {
                Iterator<VivoPmsVgcUtils.VgcBlackWhitelistApps> it = this.mVgcBlackListApps.iterator();
                while (it.hasNext()) {
                    VivoPmsVgcUtils.VgcBlackWhitelistApps tempApp = it.next();
                    if (path.equals(tempApp.mAppDir) || (path.startsWith("/vendor") && path.contains(tempApp.mAppDir))) {
                        if (fileName.equals(tempApp.mInnerFileName)) {
                            VSlog.i(TAG, "It is in vgc black list, We do not need to scan:" + path + " filename:" + fileName);
                            return true;
                        }
                    }
                }
            }
            if (VivoPmsVgcUtils.isCodePathInVGC(scanDir.getPath())) {
                if (this.mVgcWhiteListApps == null || this.mVgcWhiteListApps.isEmpty()) {
                    VSlog.i(TAG, "vgc white list is empty,We do not need to scan:" + path + " filename:" + fileName);
                    return true;
                }
                boolean whiteListApp = false;
                Iterator<VivoPmsVgcUtils.VgcBlackWhitelistApps> it2 = this.mVgcWhiteListApps.iterator();
                while (true) {
                    if (!it2.hasNext()) {
                        break;
                    }
                    VivoPmsVgcUtils.VgcBlackWhitelistApps tempApp2 = it2.next();
                    if (path.equals(tempApp2.mAppDir) || (path.startsWith("/vendor") && path.contains(tempApp2.mAppDir))) {
                        if (fileName.equals(tempApp2.mInnerFileName)) {
                            whiteListApp = true;
                            break;
                        }
                    }
                }
                if (!whiteListApp) {
                    VSlog.i(TAG, "It isn't in vgc white list, We do not need to scan:" + path + " filename:" + fileName);
                    return true;
                }
                return false;
            }
            return false;
        }
        return false;
    }

    /* JADX INFO: Thrown type has an unknown type hierarchy: com.android.server.pm.PackageManagerException */
    private void skipScanUpdatedVgcPartApp(ParsedPackage pkg, PackageSetting installedPkgSetting) throws PackageManagerException {
        if (!this.mSystemReady) {
            if (pkg.getPath().contains(VivoPmsVgcUtils.DATA_VGC_DATA_PATH) || pkg.getPath().contains(VivoPmsVgcUtils.COTA_DATA_PATH)) {
                addVgcBuildinApps(pkg);
                if (installedPkgSetting != null) {
                    if (PackageManagerService.DEBUG_PACKAGE_SCANNING) {
                        VSlog.d(TAG, "Examining " + pkg.getPath() + " and requiring known paths " + installedPkgSetting.getPathString());
                    }
                    if (!pkg.getPath().equals(installedPkgSetting.getPathString()) && installedPkgSetting.getPathString() != null && installedPkgSetting.getPathString().contains("/data/app/") && pkg.getLongVersionCode() <= installedPkgSetting.getVersionCode()) {
                        throw new PackageManagerException(-23, "Application package " + pkg.getPackageName() + " found at " + pkg.getPath() + " but expected at " + installedPkgSetting.getPathString() + "; ignoring.");
                    }
                }
            }
        }
    }

    private void skipScanDeletedVgcPartApp(ParsedPackage pkg) throws PackageManagerException {
        if (!this.mSystemReady) {
            String codePath = pkg.getPath();
            synchronized (this.mDeletedVgcAppsList) {
                if (codePath != null) {
                    if ((codePath.contains(VivoPmsVgcUtils.DATA_VGC_DATA_PATH) || codePath.contains("/data/vivo-apps") || codePath.contains(VivoPmsVgcUtils.COTA_DATA_PATH)) && this.mDeletedVgcAppsList.contains(pkg.getPackageName())) {
                        throw new PackageManagerException(UNKNOWN_UID, pkg.getPackageName() + ", This app has uninstalled from vgc data-app, so not install! ####");
                    }
                }
            }
        }
    }

    /* JADX INFO: Thrown type has an unknown type hierarchy: com.android.server.pm.PackageManagerException */
    private void skipScanMemoryBlackApps(ParsedPackage pkg, PackageSetting installedPkgSetting) throws PackageManagerException {
        if (!this.mSystemReady && pkg != null && !ArrayUtils.isEmpty(this.mVivoPmsUtils.mMemoryBlackAppList) && this.mVivoPmsUtils.mMemoryBlackAppList.contains(pkg.getPath())) {
            if (installedPkgSetting == null || !installedPkgSetting.isSystem() || Build.VERSION.DEVICE_INITIAL_SDK_INT >= 34) {
                VSlog.i(TAG, "It is in memory blackapp.list, We do not need to scan:" + pkg.getPath());
                throw new PackageManagerException(-23, pkg.getPackageName() + ", It is in memory blackapp.list, We do not need to scan! ####");
            }
        }
    }

    private void addVgcBuildinApps(AndroidPackage pkg) {
        String codePath = pkg.getPath();
        synchronized (this.mSupportUninstallVgcAppsList) {
            if (codePath != null) {
                if (!this.mSupportUninstallVgcAppsList.contains(pkg.getPackageName()) && (codePath.contains(VivoPmsVgcUtils.DATA_VGC_DATA_PATH) || codePath.contains(VivoPmsVgcUtils.COTA_DATA_PATH))) {
                    VSlog.i(TAG, "vgc apps add " + pkg.getPackageName());
                    this.mSupportUninstallVgcAppsList.add(pkg.getPackageName());
                }
            }
        }
    }

    public boolean isNeedSkipVgcApp(String codePath) {
        if (this.mSystemReady) {
            return VivoPmsVgcUtils.isCodePathInCota(codePath);
        }
        return VivoPmsVgcUtils.isCodePathInVGC(codePath);
    }

    public void addDeletedVgcPartApp(int returnCode, String packageName, int userId) {
        if (!isAnyInstalled(packageName, userId)) {
            addDeletedVgcPartAppInternal(packageName);
        }
    }

    private void addDeletedVgcPartAppInternal(String packageName) {
        if (this.mSupportUninstallVgcAppsList.contains(packageName)) {
            synchronized (this.mDeletedVgcAppsList) {
                if (!this.mDeletedVgcAppsList.contains(packageName)) {
                    this.mDeletedVgcAppsList.add(packageName);
                    VSlog.i(TAG, "Mask uninstalled vgc app :" + packageName);
                    VivoPmsVgcUtils.writeDeletedVgcAppList(this.mDeletedVgcAppsList);
                }
            }
        }
    }

    public void scanDirForVgcOverlay(int scanFlags, PackageParser2 packageParser, ExecutorService executorService) {
        VSlog.i(TAG, "scan VGC overlay.");
        String vgcOverlayDir = SystemProperties.get("ro.vgc.config.rootdir", "") + "/overlay";
        this.mPms.mInitAppsHelper.scanDirTracedLI(new File(vgcOverlayDir), this.mPms.getDefParseFlags() | 16, scanFlags | 65536 | 524288, packageParser, executorService, (ApexManager.ActiveApexInfo) null);
        File cotaOverlayDir = new File(VivoPmsVgcUtils.COTA_OVERLAY_PATH);
        VSlog.i(TAG, "scan cota overlay.");
        this.mPms.mInitAppsHelper.scanDirTracedLI(cotaOverlayDir, this.mPms.getDefParseFlags() | 16, scanFlags | 65536 | 524288, packageParser, executorService, (ApexManager.ActiveApexInfo) null);
    }

    private boolean isNeedForVgc(File scanDir, File file) {
        if (this.mVgcWhiteListApps != null && !this.mVgcWhiteListApps.isEmpty()) {
            Iterator<VivoPmsVgcUtils.VgcBlackWhitelistApps> it = this.mVgcWhiteListApps.iterator();
            while (it.hasNext()) {
                VivoPmsVgcUtils.VgcBlackWhitelistApps tempApp = it.next();
                if (scanDir.getPath().equals(tempApp.mAppDir) && file.getName().equals(tempApp.mInnerFileName)) {
                    return true;
                }
            }
            return false;
        }
        return false;
    }

    public void checkCallingUninstaller(Intent intent, int callingUid) {
        Uri packageUri;
        String pkgName;
        if (("android.intent.action.UNINSTALL_PACKAGE".equals(intent.getAction()) || "android.intent.action.DELETE".equals(intent.getAction())) && (packageUri = intent.getData()) != null && (pkgName = packageUri.getEncodedSchemeSpecificPart()) != null && this.mVgcSysUninstallableList != null && this.mVgcSysUninstallableList.contains(pkgName) && this.mPms.mIPackageManager.checkUidSignatures(callingUid, 1000) == 0) {
            int appId = UserHandle.getAppId(callingUid);
            String callingPkg = "";
            PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
            PackageManagerService.boostPriorityForLockedSection();
            synchronized (packageManagerTracedLock) {
                try {
                    Object obj = this.mPms.mSettings.getSettingLPr(appId);
                    if (obj instanceof PackageSetting) {
                        PackageSetting ps = (PackageSetting) obj;
                        callingPkg = ps.getName();
                    }
                } catch (Throwable th) {
                    PackageManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            PackageManagerService.resetPriorityAfterLockedSection();
            this.mCallingUninstallerMap.put(pkgName, callingPkg);
        }
    }

    public void installVgcCotaApp(boolean z, Runnable runnable) {
        Xml.newPullParser();
        Message messageObtainMessage = this.mVivoPmsImplHandler.obtainMessage(3);
        messageObtainMessage.obj = runnable;
        messageObtainMessage.arg1 = z ? 1 : 0;
        this.mVivoPmsImplHandler.sendMessage(messageObtainMessage);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void scanInstallVgcCotaApp(boolean replace, Runnable finishRunnable) throws InterruptedException {
        deleteForceReplaceApps();
        if (this.mVgcSysUninstallableList != null) {
            this.mVgcSysUninstallableList.clear();
            this.mVgcSysUninstallableList.addAll(VivoPmsVgcUtils.getVivoUninstallSysApps());
        }
        SystemConfig.getInstance().readVgcPermissionsConfig();
        scanInstallCotaApp(replace, 129, 4624);
        installJiaGuAppsForCota();
        if (finishRunnable != null) {
            finishRunnable.run();
        }
    }

    private void deleteForceReplaceApps() throws InterruptedException {
        long start = SystemClock.elapsedRealtime();
        List<String> forceReplaceApps = VivoPmsVgcUtils.getVivoForceReplaceApps();
        if (forceReplaceApps != null && forceReplaceApps.size() > 0) {
            final CountDownLatch latch = new CountDownLatch(forceReplaceApps.size());
            IPackageDeleteObserver.Stub deleteObserver = new IPackageDeleteObserver.Stub() { // from class: com.android.server.pm.VivoPmsImpl.4
                public void packageDeleted(String packageName, int returnCode) throws RemoteException {
                    if (returnCode != 1) {
                        VSlog.d(VivoPmsImpl.TAG, "Failed to delete pkg:" + packageName + ",returnCode:" + returnCode);
                    }
                    latch.countDown();
                }
            };
            for (String app : forceReplaceApps) {
                this.mPms.mIPackageManager.deletePackageAsUser(app, -1, deleteObserver, -1, 0);
            }
            try {
                latch.await();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        VSlog.d(TAG, "deleteForceReplaceApps time:" + (SystemClock.elapsedRealtime() - start));
    }

    public void reInstallCotaApps(ArrayList<String> codePaths, Runnable finishRunnable) {
        Message msg = this.mVivoPmsImplHandler.obtainMessage(4);
        msg.obj = finishRunnable;
        Bundle data = new Bundle(1);
        data.putStringArrayList("paths", codePaths);
        msg.setData(data);
        this.mVivoPmsImplHandler.sendMessage(msg);
    }

    public void reInstallCotaAppsInternal(ArrayList<String> codePaths, Runnable finishRunnable) {
        VSlog.e(TAG, "install vgc/cota app ...");
        Iterator<String> it = codePaths.iterator();
        while (it.hasNext()) {
            String codePath = it.next();
            File file = new File(codePath);
            VSlog.e(TAG, "codePath:" + codePath);
            if (file.exists()) {
                Pair<Integer, Integer> result = getScanParserFlags(codePath, 129, 4624);
                scanInstallApp(file, ((Integer) result.second).intValue(), ((Integer) result.first).intValue(), true);
            } else {
                VSlog.w(TAG, "apk isn't exist:" + codePath);
            }
        }
        installJiaGuAppsForCota();
        updateBuiltIn3PartApkNameList();
        if (finishRunnable != null) {
            finishRunnable.run();
        }
    }

    public Pair<Integer, Integer> getScanParserFlags(String codePath, int newParserFlags, int newScanFlags) {
        if (codePath.startsWith(VivoPmsVgcUtils.COTA_OVERLAY_PATH)) {
            newParserFlags |= 16;
            newScanFlags = newScanFlags | 65536 | 524288;
        } else if (codePath.startsWith(VivoPmsVgcUtils.COTA_PRIV_APP_PATH) || codePath.startsWith(VivoPmsVgcUtils.COTA_THIRD_PRIV_APP_PATH) || codePath.startsWith(VivoPmsVgcUtils.VGC_PRIV_APP_PATH) || codePath.startsWith(VivoPmsVgcUtils.DATA_VGC_PRIV_APP_PATH)) {
            newParserFlags |= 16;
            newScanFlags = newScanFlags | 65536 | 131072;
        } else if (codePath.contains(VivoPmsVgcUtils.COTA_APP_PATH) || codePath.contains(VivoPmsVgcUtils.COTA_THIRD_APP_PATH) || codePath.startsWith(VivoPmsVgcUtils.VGC_APP_PATH) || codePath.startsWith(VivoPmsVgcUtils.DATA_VGC_APP_PATH)) {
            newParserFlags |= 16;
            newScanFlags |= 65536;
        }
        return new Pair<>(Integer.valueOf(newScanFlags), Integer.valueOf(newParserFlags));
    }

    private void scanInstallApp(File file, int parseFlags, int scanFlags, boolean replyTo) {
        boolean update;
        if (file == null || !file.exists()) {
            VSlog.i(TAG, "scanInstallApp file not exists " + file);
            return;
        }
        boolean isPackage = (PackageParser.isApkFile(file) || file.isDirectory()) && !PackageInstallerService.isStageName(file.getName());
        if (!isPackage || isNeedIgnoreForCota(file, replyTo)) {
            return;
        }
        PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
        PackageManagerService.boostPriorityForLockedSection();
        synchronized (packageManagerTracedLock) {
            try {
                update = this.mPms.mPackages.get(file.getName()) != null;
            } finally {
            }
        }
        PackageManagerService.resetPriorityAfterLockedSection();
        try {
            AndroidPackage newPkg = this.mPms.initPackageTracedLI(file, parseFlags, scanFlags);
            if (newPkg == null) {
                return;
            }
            try {
                this.mPms.mInjector.getSharedLibrariesImpl().updateSharedLibraries(newPkg, this.mPms.mSettings.getPackageLPr(newPkg.getPackageName()), (AndroidPackage) null, (PackageSetting) null, Collections.unmodifiableMap(this.mPms.mPackages));
            } catch (PackageManagerException e) {
                VSlog.e(TAG, "updateAllSharedLibrariesLPw failed: " + e.getMessage());
            }
            this.mPms.mAppDataHelper.prepareAppDataAfterInstallLIF(newPkg);
            PackageManagerTracedLock packageManagerTracedLock2 = this.mPms.mLock;
            PackageManagerService.boostPriorityForLockedSection();
            synchronized (packageManagerTracedLock2) {
                try {
                    updatePermissionsAllUsers(newPkg);
                    this.mPms.writeSettingsLPrTEMP();
                } finally {
                }
            }
            PackageManagerService.resetPriorityAfterLockedSection();
            addVgcBuildinApps(newPkg);
            removeDeletedVgcPartApp(newPkg.getPackageName());
            sendPackageAddedBroadcast(newPkg.getPackageName(), update);
            reply2Vgc(newPkg.getPackageName(), newPkg.getPath(), replyTo, 1);
        } catch (PackageManagerException e2) {
            reply2Vgc(file.getName(), file.getAbsolutePath(), replyTo, e2.error);
            VSlog.w(TAG, "Failed to parse " + file + ": " + e2.getMessage());
            AndroidPackage pkg = (AndroidPackage) this.mPms.mPackages.get(file.getName());
            if (pkg != null && pkg.getPath() != null && !pkg.getPath().startsWith(VivoPmsVgcUtils.COTA_DATA_PATH) && file.getPath().startsWith(VivoPmsVgcUtils.COTA_DATA_PATH) && e2.error == -25) {
                String pkgName = file.getName();
                synchronized (this.mSupportUninstallVgcAppsList) {
                    if (!this.mSupportUninstallVgcAppsList.contains(pkgName)) {
                        this.mSupportUninstallVgcAppsList.add(pkgName);
                    }
                    addDeletedVgcPartAppInternal(pkgName);
                }
            }
        }
    }

    private void updatePermissionsAllUsers(AndroidPackage newPkg) {
        int[] userIds = this.mPms.mUserManager.getUserIds();
        for (int userId : userIds) {
            this.mPermissionManager.onPackageInstalled(newPkg, -1, PermissionManagerServiceInternal.PackageInstalledParams.DEFAULT, userId);
        }
    }

    /* JADX INFO: Thrown type has an unknown type hierarchy: com.android.server.pm.PackageManagerException */
    public void applyCotaPolicy(ParsedPackage parsedPackage, boolean scanSystemPartition, boolean scanCotaPartition, boolean pkgAlreadyExists, PackageSetting pkgSetting, boolean newPkgVersionGreater) throws PackageManagerException {
        if (scanCotaPartition && !scanSystemPartition && pkgAlreadyExists && !pkgSetting.isSystem()) {
            if (!parsedPackage.getSigningDetails().checkCapability(pkgSetting.getSignatures().mSigningDetails, 1) && !pkgSetting.getSignatures().mSigningDetails.checkCapability(parsedPackage.getSigningDetails(), 8)) {
                VSlog.w(TAG, "COTA 3rdPart package signature mismatch; name: " + pkgSetting.getName());
                PackageFreezer freezer = this.mPms.freezePackage(parsedPackage.getPackageName(), 0, "scanPackageInternalLI", 13, (InstallRequest) null);
                try {
                    this.mPms.mDeletePackageHelper.deletePackageLIF(parsedPackage.getPackageName(), (UserHandle) null, true, this.mPms.mUserManager.getUserIds(), 0, (PackageRemovedInfo) null, false);
                    if (freezer != null) {
                        freezer.close();
                    }
                } finally {
                }
            } else {
                if (!newPkgVersionGreater) {
                    VSlog.w(TAG, "Update version code " + parsedPackage.getLongVersionCode() + " is older than current " + (pkgSetting != null ? Long.valueOf(pkgSetting.getVersionCode()) : ""));
                    throw new PackageManagerException(-25, parsedPackage.getPackageName());
                }
                if (pkgSetting != null) {
                    this.mPms.mInstallPackageHelper.cleanUpResources(pkgSetting.getPath(), InstructionSets.getAppDexInstructionSets(pkgSetting.getPrimaryCpuAbi(), pkgSetting.getSecondaryCpuAbi()));
                }
            }
        }
    }

    private void reply2Vgc(String pkgName, String path, boolean replyTo, int error) {
        if (replyTo && this.mVivoVgcManager != null) {
            Bundle b = new Bundle();
            b.putString("pkg", pkgName);
            b.putString("path", path);
            b.putInt("result", error);
            this.mVivoVgcManager.setParam("PMS", b);
        }
    }

    private boolean isNeedIgnoreForCota(File file, boolean replyTo) {
        String codePath = file.getAbsolutePath();
        if (codePath.contains(VivoPmsVgcUtils.COTA_DATA_PATH) && this.mDeletedVgcAppsList.contains(file.getName())) {
            reply2Vgc(file.getName(), file.getAbsolutePath(), replyTo, -9999);
            return true;
        }
        return false;
    }

    private boolean checkDowngrade(File file, boolean replyTo) {
        PackageSetting oldPkg = (PackageSetting) this.mPms.mSettings.mPackages.get(file.getName());
        if (oldPkg != null && file.isDirectory()) {
            File apkFile = null;
            for (File tmpFile : file.listFiles()) {
                if (PackageParser.isApkFile(tmpFile)) {
                    apkFile = tmpFile;
                }
            }
            if (apkFile != null) {
                try {
                    PackageParser.ApkLite apkLite = PackageParser.parseApkLite(apkFile, 0);
                    if (apkLite != null && apkLite.getLongVersionCode() <= oldPkg.getVersionCode()) {
                        reply2Vgc(file.getName(), file.getAbsolutePath(), replyTo, -25);
                        return true;
                    }
                } catch (PackageParser.PackageParserException e) {
                    e.printStackTrace();
                }
            }
        }
        return false;
    }

    private void scanInstallCotaApp(boolean replace, int parserFlags, int scanFlags) {
        VSlog.i(TAG, "scan install cota system apps.");
        File cotaOverlayDir = new File(VivoPmsVgcUtils.COTA_OVERLAY_PATH);
        if (cotaOverlayDir.exists()) {
            File[] cotaOverlayfiles = cotaOverlayDir.listFiles();
            if (!ArrayUtils.isEmpty(cotaOverlayfiles)) {
                for (File file : cotaOverlayfiles) {
                    scanInstallApp(file, parserFlags | 16, scanFlags | 65536 | 524288, true);
                }
            }
        }
        File cotaPrivDir = new File(VivoPmsVgcUtils.COTA_PRIV_APP_PATH);
        if (cotaPrivDir.exists()) {
            File[] cotaPrivfiles = cotaPrivDir.listFiles();
            if (!ArrayUtils.isEmpty(cotaPrivfiles)) {
                for (File file2 : cotaPrivfiles) {
                    scanInstallApp(file2, parserFlags | 16, scanFlags | 65536 | 131072, true);
                }
            }
        }
        File cotaThirdPrivDir = new File(VivoPmsVgcUtils.COTA_THIRD_PRIV_APP_PATH);
        if (cotaThirdPrivDir.exists()) {
            File[] cotaThirdPrivfiles = cotaThirdPrivDir.listFiles();
            if (!ArrayUtils.isEmpty(cotaThirdPrivfiles)) {
                for (File file3 : cotaThirdPrivfiles) {
                    scanInstallApp(file3, parserFlags | 16, scanFlags | 65536 | 131072, true);
                }
            }
        }
        File cotaAppDir = new File(VivoPmsVgcUtils.COTA_APP_PATH);
        if (cotaAppDir.exists()) {
            File[] cotaAppFiles = cotaAppDir.listFiles();
            if (!ArrayUtils.isEmpty(cotaAppFiles)) {
                for (File file4 : cotaAppFiles) {
                    scanInstallApp(file4, parserFlags | 16, scanFlags | 65536, true);
                }
            }
        }
        File cotaThirdAppDir = new File(VivoPmsVgcUtils.COTA_THIRD_APP_PATH);
        if (cotaThirdAppDir.exists()) {
            File[] cotaThirdAppFiles = cotaThirdAppDir.listFiles();
            if (!ArrayUtils.isEmpty(cotaThirdAppFiles)) {
                int length = cotaThirdAppFiles.length;
                int i = 0;
                while (i < length) {
                    File file5 = cotaThirdAppFiles[i];
                    scanInstallApp(file5, parserFlags | 16, scanFlags | 65536, true);
                    i++;
                    cotaOverlayDir = cotaOverlayDir;
                }
            }
        }
        VSlog.i(TAG, "scan install cota data apps.");
        File cotaDataDir = new File(VivoPmsVgcUtils.COTA_DATA_PATH);
        if (cotaDataDir.exists()) {
            File[] cotaDataFiles = cotaDataDir.listFiles();
            if (!ArrayUtils.isEmpty(cotaDataFiles)) {
                for (File file6 : cotaDataFiles) {
                    scanInstallApp(file6, parserFlags, scanFlags, true);
                }
            }
        }
        updateBuiltIn3PartApkNameList();
    }

    private void installJiaGuAppsForCota() {
        List<String> jiaguList = VivoPmsVgcUtils.getJiaGuApps();
        if (!ArrayUtils.isEmpty(jiaguList)) {
            ArrayList<String> installapks = new ArrayList<>();
            for (String path : jiaguList) {
                if (VivoPmsVgcUtils.isCodePathInCota(path)) {
                    installapks.add(path);
                }
            }
            if (!ArrayUtils.isEmpty(installapks)) {
                VivoPackageInstallerUtils installerUtils = new VivoPackageInstallerUtils(this.mPms);
                installerUtils.runInstall(installapks);
            }
        }
    }

    public void handleJiaGuAppsIfNeed(final String codePath) {
        VSlog.i(TAG, "handle jiagu:" + codePath);
        List<String> jiaguList = VivoPmsVgcUtils.getJiaGuApps();
        if (!ArrayUtils.isEmpty(jiaguList) && jiaguList.contains(codePath)) {
            this.mVivoPmsImplHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$handleJiaGuAppsIfNeed$8(codePath);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleJiaGuAppsIfNeed$8(String codePath) {
        VivoPackageInstallerUtils installerUtils = new VivoPackageInstallerUtils(this.mPms);
        installerUtils.runInstallOneApp(codePath);
    }

    private void removeDeletedVgcPartApp(String packageName) {
        if (this.mSupportUninstallVgcAppsList.contains(packageName)) {
            synchronized (this.mDeletedVgcAppsList) {
                if (this.mDeletedVgcAppsList.contains(packageName)) {
                    this.mDeletedVgcAppsList.remove(packageName);
                    VivoPmsVgcUtils.writeDeletedVgcAppList(this.mDeletedVgcAppsList);
                }
            }
        }
    }

    public void installVgcSimApps() {
        ArrayList<VivoPmsVgcUtils.VgcBlackWhitelistApps> carrierList = VivoPmsVgcUtils.getVgcWhiteListApps();
        if (!carrierList.isEmpty()) {
            carrierList.removeAll(this.mVgcWhiteListApps);
            ArrayList<String> pathList = new ArrayList<>(carrierList.size());
            Iterator<VivoPmsVgcUtils.VgcBlackWhitelistApps> it = carrierList.iterator();
            while (it.hasNext()) {
                VivoPmsVgcUtils.VgcBlackWhitelistApps whitelistApp = it.next();
                if (!this.mDeletedVgcAppsList.contains(whitelistApp.mInnerFileName)) {
                    pathList.add(whitelistApp.mAppDir + "/" + whitelistApp.mInnerFileName);
                }
            }
            reInstallCotaAppsInternal(pathList, null);
        }
    }

    public List<String> getVivoUninstallSysApps() {
        return this.mVgcSysUninstallableList;
    }

    private boolean isAnyInstalled(String packageName, int userId) {
        PackageSetting ps = this.mPms.mSettings.getPackageLPr(packageName);
        return (ps == null || ps.getPkg() == null || !ps.isInstalledOnAnyOtherUser(this.mPms.mUserManager.getUserIds(), userId)) ? false : true;
    }

    private boolean getInstalledMetaData() throws PackageManager.NameNotFoundException {
        boolean value = false;
        try {
            ApplicationInfo appInfo = this.mContext.getPackageManager().getApplicationInfo(VivoPermissionService.INTENT_PERMISSION_MANAGER, 128);
            if (appInfo != null && appInfo.metaData != null) {
                value = appInfo.metaData.getBoolean("vivo.support.readinstall_runningtime_permission");
            }
            VSlog.e(TAG, "readinstall_runningtime_permission value: " + value);
            return value;
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
            return false;
        }
    }

    public ParceledListSlice<PackageInfo> getInstalledPackages(String msg, long flags, int userId, boolean listUninstalled) throws Throwable {
        VivoPmsDatabaseUtils.ForbidResult forbidResult = this.mVivoPmsDatabaseUtils.checkCallerPackageIsForbidThreePartApp(msg, this.mSupportInstalled);
        if (forbidResult.result == 2) {
            if (this.mContext.getPackageManager().hasSystemFeature("com.vivo.software.support.permission.std2065.1") && this.mSupportInstalled) {
                return this.mVivoPmsDatabaseUtils.buildOwnPackageInfoList(forbidResult.packageName, forbidResult.callingUid, userId);
            }
            return this.mVivoPmsDatabaseUtils.buildSysBasePackageInfoParceledList(forbidResult.packageName, forbidResult.callingUid, userId);
        }
        if (forbidResult.result == 1) {
            if (forbidResult.securityLevel == 0) {
                return buildPackageInfoParceledListSliceWithSecurityLevel(forbidResult, listUninstalled, flags, userId, 0);
            }
            if (forbidResult.securityLevel == 1) {
                return buildPackageInfoParceledListSliceWithSecurityLevel(forbidResult, listUninstalled, flags, userId, 1);
            }
            if (forbidResult.securityLevel == 2 && PackageManagerService.DEBUG_FOR_FB_APL) {
                VSlog.d(TAG, "security level is low,  do not intercept [" + forbidResult.callingUid + SPLIT_SPACE + forbidResult.packageName + "] get install package list.");
                return null;
            }
            return null;
        }
        if (forbidResult.result == 0 && PackageManagerService.DEBUG_FOR_FB_APL) {
            VSlog.d(TAG, "do not intercept " + forbidResult.callingUid + SPLIT_SPACE + forbidResult.packageName + "  get install PackageInfo list.");
            return null;
        }
        return null;
    }

    private ParceledListSlice<PackageInfo> buildPackageInfoParceledListSliceWithSecurityLevel(VivoPmsDatabaseUtils.ForbidResult forbidResult, boolean listUninstalled, long flags, int userId, int securityLevel) {
        ArrayList<PackageInfo> list;
        ParceledListSlice<PackageInfo> parceledListSlice;
        if (PackageManagerService.DEBUG_FOR_FB_APL) {
            VSlog.d(TAG, "buildPackageInfoParceledListSliceWithSecurityLevel begin " + forbidResult.packageName + " Uid:" + forbidResult.callingUid + " SL:" + securityLevel);
        }
        boolean debugTemp = PackageManagerService.DEBUG_FOR_FB_APL;
        ArrayList<String> baseThrApkList = this.mVivoPmsDatabaseUtils.getAllBaseThrApkList();
        PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
        PackageManagerService.boostPriorityForLockedSection();
        synchronized (packageManagerTracedLock) {
            try {
                if (listUninstalled) {
                    list = new ArrayList<>();
                    for (PackageSetting ps : this.mPms.mSettings.mPackages.values()) {
                        PackageInfo pi = this.mPms.snapshotComputer().generatePackageInfo(ps, flags, userId);
                        if (pi != null) {
                            if (securityLevel == 0) {
                                if (isSystemApp(ps) || pi.packageName.equals(forbidResult.packageName)) {
                                    if (debugTemp) {
                                        VSlog.d(TAG, "add sys app -P> " + pi.packageName);
                                    }
                                    list.add(pi);
                                } else if (this.mVivoPmsDatabaseUtils.isBaseThrApk(baseThrApkList, pi.packageName)) {
                                    if (debugTemp) {
                                        VSlog.d(TAG, "add special thr app -P> " + pi.packageName);
                                    }
                                    list.add(pi);
                                }
                            } else if (securityLevel == 1) {
                                if (isSystemApp(ps) || pi.packageName.equals(forbidResult.packageName)) {
                                    if (debugTemp) {
                                        VSlog.d(TAG, "add sys app -P> " + pi.packageName);
                                    }
                                    list.add(pi);
                                } else if (this.mVivoPmsDatabaseUtils.isBaseThrApk(baseThrApkList, pi.packageName)) {
                                    if (debugTemp) {
                                        VSlog.d(TAG, "add special thr app -P> " + pi.packageName);
                                    }
                                    list.add(pi);
                                } else if (this.mVivoPmsUtils.getBuiltIn3PartAppPkgNameList().contains(pi.packageName) || this.mVgcSysUninstallableList.contains(pi.packageName)) {
                                    if (debugTemp) {
                                        VSlog.d(TAG, "add thr app -P> " + pi.packageName);
                                    }
                                    list.add(pi);
                                }
                            }
                        }
                    }
                } else {
                    list = new ArrayList<>();
                    for (AndroidPackage p : this.mPms.mPackages.values()) {
                        PackageInfo pi2 = this.mPms.snapshotComputer().generatePackageInfo(this.mPms.getPackageSettingForMutation(p.getPackageName()), flags, userId);
                        if (pi2 != null) {
                            if (securityLevel == 0) {
                                if (isSystemApp(p) || pi2.packageName.equals(forbidResult.packageName)) {
                                    if (debugTemp) {
                                        VSlog.d(TAG, "add sys app -P> " + pi2.packageName);
                                    }
                                    list.add(pi2);
                                } else if (this.mVivoPmsDatabaseUtils.isBaseThrApk(baseThrApkList, pi2.packageName)) {
                                    if (debugTemp) {
                                        VSlog.d(TAG, "add special thr app -P> " + pi2.packageName);
                                    }
                                    list.add(pi2);
                                }
                            } else if (securityLevel == 1) {
                                if (isSystemApp(p) || pi2.packageName.equals(forbidResult.packageName)) {
                                    if (debugTemp) {
                                        VSlog.d(TAG, "add sys app -P> " + pi2.packageName);
                                    }
                                    list.add(pi2);
                                } else if (this.mVivoPmsDatabaseUtils.isBaseThrApk(baseThrApkList, pi2.packageName)) {
                                    if (debugTemp) {
                                        VSlog.d(TAG, "add special thr app -P> " + pi2.packageName);
                                    }
                                    list.add(pi2);
                                } else if (this.mVivoPmsUtils.getBuiltIn3PartAppPkgNameList().contains(pi2.packageName) || this.mVgcSysUninstallableList.contains(pi2.packageName)) {
                                    if (debugTemp) {
                                        VSlog.d(TAG, "add thr app -P> " + pi2.packageName);
                                    }
                                    list.add(pi2);
                                }
                            }
                        }
                    }
                }
                if (PackageManagerService.DEBUG_FOR_FB_APL) {
                    VSlog.d(TAG, "buildPackageInfoParceledListSliceWithSecurityLevel end returnListSize:" + list.size());
                }
                parceledListSlice = new ParceledListSlice<>(list);
            } catch (Throwable th) {
                PackageManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        PackageManagerService.resetPriorityAfterLockedSection();
        return parceledListSlice;
    }

    private boolean isSystemApp(AndroidPackage pkg) {
        return pkg.isSystem();
    }

    private boolean isSystemApp(PackageSetting ps) {
        return (ps.getFlags() & 1) != 0;
    }

    public List<ApplicationInfo> getInstalledApplications(String msg, long flags, int userId, boolean listUninstalled) throws Throwable {
        VivoPmsDatabaseUtils.ForbidResult forbidResult = this.mVivoPmsDatabaseUtils.checkCallerPackageIsForbidThreePartApp(msg, this.mSupportInstalled);
        if (forbidResult.result == 2) {
            if (this.mContext.getPackageManager().hasSystemFeature("com.vivo.software.support.permission.std2065.1") && this.mSupportInstalled) {
                return this.mVivoPmsDatabaseUtils.buildOwnApplicationInfoList(forbidResult.packageName, forbidResult.callingUid, userId);
            }
            return this.mVivoPmsDatabaseUtils.buildSysBaseApplicationInfoList(forbidResult.packageName, forbidResult.callingUid, userId);
        }
        if (forbidResult.result == 1) {
            if (forbidResult.securityLevel == 0) {
                return buildApplicationInfoListSliceWithSecurityLevel(forbidResult, listUninstalled, flags, userId, 0);
            }
            if (forbidResult.securityLevel == 1) {
                return buildApplicationInfoListSliceWithSecurityLevel(forbidResult, listUninstalled, flags, userId, 1);
            }
            if (forbidResult.securityLevel == 2 && PackageManagerService.DEBUG_FOR_FB_APL) {
                VSlog.d(TAG, "security level is low,  do not intercept [" + forbidResult.callingUid + "] app get install ApplicationInfo list.");
                return null;
            }
            return null;
        }
        if (forbidResult.result == 0 && PackageManagerService.DEBUG_FOR_FB_APL) {
            VSlog.d(TAG, "do not intercept " + forbidResult.callingUid + " app get install ApplicationInfo list.");
            return null;
        }
        return null;
    }

    private List<ApplicationInfo> buildApplicationInfoListSliceWithSecurityLevel(VivoPmsDatabaseUtils.ForbidResult forbidResult, boolean listUninstalled, long flags, int userId, int securityLevel) {
        ArrayList<ApplicationInfo> list;
        boolean z;
        PackageSetting ps;
        ApplicationInfo ai;
        if (PackageManagerService.DEBUG_FOR_FB_APL) {
            VSlog.d(TAG, "buildApplicationInfoListSliceWithSecurityLevel begin " + forbidResult.packageName + " uid: " + forbidResult.callingUid + " SL:" + securityLevel);
        }
        boolean debugTemp = PackageManagerService.DEBUG_FOR_FB_APL;
        ArrayList<String> baseThrApkList = this.mVivoPmsDatabaseUtils.getAllBaseThrApkList();
        PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
        PackageManagerService.boostPriorityForLockedSection();
        synchronized (packageManagerTracedLock) {
            boolean z2 = true;
            try {
                if (listUninstalled) {
                    list = new ArrayList<>();
                    for (PackageSetting ps2 : this.mPms.mSettings.mPackages.values()) {
                        if (ps2.getPkg() != null) {
                            ps = ps2;
                            ai = PackageInfoUtils.generateApplicationInfo(ps2.getPkg(), flags, ps2.readUserState(userId), userId, ps2);
                        } else {
                            ps = ps2;
                            ai = this.mPms.snapshotComputer().generateApplicationInfoFromSettings(ps.getName(), flags, Binder.getCallingUid(), userId);
                        }
                        if (ai != null) {
                            if (securityLevel == 0) {
                                PackageSetting ps3 = ps;
                                if (isSystemApp(ps3) || ps3.getName().equals(forbidResult.packageName)) {
                                    if (debugTemp) {
                                        VSlog.d(TAG, "add sys app -A>  " + ps3.getName());
                                    }
                                    list.add(ai);
                                } else if (this.mVivoPmsDatabaseUtils.isBaseThrApk(baseThrApkList, ps3.getName())) {
                                    if (debugTemp) {
                                        VSlog.d(TAG, "add special thr app -A> " + ps3.getName());
                                    }
                                    list.add(ai);
                                }
                            } else {
                                PackageSetting ps4 = ps;
                                if (securityLevel == 1) {
                                    if (isSystemApp(ps4) || ps4.getName().equals(forbidResult.packageName)) {
                                        if (debugTemp) {
                                            VSlog.d(TAG, "add sys app -A> " + ps4.getName());
                                        }
                                        list.add(ai);
                                    } else if (this.mVivoPmsDatabaseUtils.isBaseThrApk(baseThrApkList, ps4.getName())) {
                                        if (debugTemp) {
                                            VSlog.d(TAG, "add special thr app -A> " + ps4.getName());
                                        }
                                        list.add(ai);
                                    } else if (this.mVivoPmsUtils.getBuiltIn3PartAppPkgNameList().contains(ps4.getName()) || this.mVgcSysUninstallableList.contains(ps4.getName())) {
                                        if (debugTemp) {
                                            VSlog.d(TAG, "add thr app -A> " + ps4.getName());
                                        }
                                        list.add(ai);
                                    }
                                }
                            }
                        }
                    }
                } else {
                    list = new ArrayList<>();
                    for (AndroidPackage p : this.mPms.mPackages.values()) {
                        PackageSetting packageSetting = this.mPms.getPackageSettingForMutation(p.getPackageName());
                        if (packageSetting == null) {
                            z = z2;
                        } else {
                            ApplicationInfo ai2 = PackageInfoUtils.generateApplicationInfo(p, flags, packageSetting.readUserState(userId), userId, packageSetting);
                            if (ai2 == null) {
                                z = true;
                            } else if (securityLevel == 0) {
                                if (isSystemApp(p) || p.getPackageName().equals(forbidResult.packageName)) {
                                    if (debugTemp) {
                                        VSlog.d(TAG, "add sys app -A> " + p.getPackageName());
                                    }
                                    list.add(ai2);
                                    z = true;
                                } else if (!this.mVivoPmsDatabaseUtils.isBaseThrApk(baseThrApkList, p.getPackageName())) {
                                    z = true;
                                } else {
                                    if (debugTemp) {
                                        VSlog.d(TAG, "add special thr app -A> " + p.getPackageName());
                                    }
                                    list.add(ai2);
                                    z = true;
                                }
                            } else {
                                z = true;
                                if (securityLevel == 1) {
                                    if (isSystemApp(p) || p.getPackageName().equals(forbidResult.packageName)) {
                                        if (debugTemp) {
                                            VSlog.d(TAG, "add sys app -A> " + p.getPackageName());
                                        }
                                        list.add(ai2);
                                    } else if (this.mVivoPmsDatabaseUtils.isBaseThrApk(baseThrApkList, p.getPackageName())) {
                                        if (debugTemp) {
                                            VSlog.d(TAG, "add special thr app -A> " + p.getPackageName());
                                        }
                                        list.add(ai2);
                                    } else if (this.mVivoPmsUtils.getBuiltIn3PartAppPkgNameList().contains(p.getPackageName()) || this.mVgcSysUninstallableList.contains(p.getPackageName())) {
                                        if (debugTemp) {
                                            VSlog.d(TAG, "add thr app -A> " + p.getPackageName());
                                        }
                                        list.add(ai2);
                                    }
                                }
                            }
                        }
                        z2 = z;
                    }
                }
                if (PackageManagerService.DEBUG_FOR_FB_APL) {
                    VSlog.d(TAG, "buildApplicationInfoListSliceWithSecurityLevel end returnListSize:" + list.size());
                }
            } catch (Throwable th) {
                PackageManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        PackageManagerService.resetPriorityAfterLockedSection();
        return list;
    }

    public boolean isVivoProtectedBroadcast(String actionName) {
        if (actionName != null) {
            for (String act : VIVO_PROTECTED_BROADCAST) {
                if (actionName.startsWith(act)) {
                    return true;
                }
            }
            return false;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleProcessChanged(int uid, String changPkg, int pkgHideState, boolean foregroundActivities, String topPackage, boolean isRecentsView) {
        ParceledListSlice<ApplicationInfo> allStartHiddenAppParceled = getAllHiddenApplications(12, UserHandle.getUserId(uid));
        List<ApplicationInfo> allStartHiddenApp = null;
        if (allStartHiddenAppParceled != null) {
            allStartHiddenApp = allStartHiddenAppParceled.getList();
        }
        if (allStartHiddenApp != null && allStartHiddenApp.size() > 0) {
            for (ApplicationInfo pkginfo : allStartHiddenApp) {
                String hidePkg = pkginfo.packageName;
                int hideUid = pkginfo.uid;
                if (hidePkg.equals(changPkg)) {
                    updateHiddenPackageState(uid, changPkg, pkgHideState, foregroundActivities, topPackage, isRecentsView);
                } else {
                    updateHiddenPackageState(hideUid, hidePkg, 4, foregroundActivities, topPackage, isRecentsView);
                }
            }
        }
    }

    private void updateHiddenPackageState(int uid, String pkgname, int pkgHideState, boolean foregroundActivities, String topPackage, boolean isRecentsView) {
        if (pkgHideState == 4 || pkgHideState == 8) {
            updateVHiddenAppsInternal(uid, pkgname, foregroundActivities, topPackage, false, isRecentsView);
        }
    }

    private void updateVHiddenAppsInternal(final int uid, final String pkgname, boolean foregroundActivities, String topPackage, boolean isPartialVhide, boolean isRecentsView) {
        boolean foregroundActivities2;
        Object obj;
        ScheduledFuture<?> scheduledFuture;
        VSlog.i(TAG, "current top:" + topPackage + ",change:" + pkgname + ",pvhide:" + isPartialVhide + ",isRecentsView:" + isRecentsView);
        if (foregroundActivities) {
            foregroundActivities2 = foregroundActivities;
        } else {
            foregroundActivities2 = topPackage.equals(pkgname);
        }
        final Integer integerUid = Integer.valueOf(uid);
        if (foregroundActivities2) {
            ScheduledFuture<?> scheduledJob = this.mScheduledJobMap.get(integerUid);
            if (scheduledJob != null && topPackage.equals(pkgname)) {
                scheduledJob.cancel(true);
                this.mScheduledJobMap.remove(integerUid);
                VSlog.i(TAG, "PKMS mScheduledJobMap:" + this.mScheduledJobMap + " remove:" + uid);
            }
            return;
        }
        int restoreHiddenAuto = Settings.Secure.getInt(this.mContext.getContentResolver(), "restore_hidden_auto", 1);
        int restoreHiddenHome = Settings.Secure.getInt(this.mContext.getContentResolver(), "restore_hidden_home", 0);
        int restoreHiddenAutoTime = Settings.Secure.getInt(this.mContext.getContentResolver(), "restore_hidden_auto_time", 300000);
        if (restoreHiddenAuto != 1 || restoreHiddenAutoTime == 0) {
            obj = "com.vivo.soundrecorder";
        } else if (this.mScheduledJobMap.get(integerUid) != null) {
            VSlog.i(TAG, "PKMS mScheduledJobMap: this uid had scheduled,return directly");
            obj = "com.vivo.soundrecorder";
        } else {
            if (!isPartialVhide) {
                obj = "com.vivo.soundrecorder";
                scheduledFuture = mScheduledService.schedule(new HideAppsScheduledExecutor(uid, pkgname), restoreHiddenAutoTime, TimeUnit.MILLISECONDS);
            } else if ("com.vivo.soundrecorder".equals(pkgname)) {
                obj = "com.vivo.soundrecorder";
                scheduledFuture = mScheduledService.schedule(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda6
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$updateVHiddenAppsInternal$9(integerUid, pkgname, uid);
                    }
                }, restoreHiddenAutoTime, TimeUnit.MILLISECONDS);
            } else {
                obj = "com.vivo.soundrecorder";
                scheduledFuture = mScheduledService.schedule(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda7
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$updateVHiddenAppsInternal$10(integerUid, pkgname, uid);
                    }
                }, restoreHiddenAutoTime, TimeUnit.MILLISECONDS);
            }
            this.mScheduledJobMap.put(integerUid, scheduledFuture);
            VSlog.i(TAG, "PKMS mScheduledJobMap:" + this.mScheduledJobMap + " put:" + integerUid);
        }
        if (restoreHiddenHome == 1) {
            if (("com.bbk.launcher2".equals(topPackage) || "com.android.launcher3".equals(topPackage)) && !isRecentsView) {
                ScheduledFuture<?> scheduledJob2 = this.mScheduledJobMap.get(integerUid);
                if (scheduledJob2 != null) {
                    scheduledJob2.cancel(true);
                    this.mScheduledJobMap.remove(integerUid);
                    VSlog.i(TAG, "from startingHideApp to launcher mScheduledJobMap:" + this.mScheduledJobMap + " remove:" + integerUid);
                }
                if (isPartialVhide) {
                    if (!obj.equals(pkgname)) {
                        this.mVivoPmsImplHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda9
                            @Override // java.lang.Runnable
                            public final void run() {
                                this.f$0.lambda$updateVHiddenAppsInternal$12(pkgname, uid);
                            }
                        });
                    } else {
                        this.mVivoPmsImplHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda8
                            @Override // java.lang.Runnable
                            public final void run() {
                                VivoPmsImpl.lambda$updateVHiddenAppsInternal$11(pkgname, uid);
                            }
                        });
                    }
                } else {
                    Message msg = this.mVivoPmsImplHandler.obtainMessage(1003, pkgname);
                    msg.arg1 = UserHandle.getUserId(uid);
                    this.mVivoPmsImplHandler.sendMessage(msg);
                }
                if ("true".equals(SystemProperties.get("persist.sys.btvh.first", "true"))) {
                    Message msg2 = this.mVivoPmsImplHandler.obtainMessage(1004, pkgname);
                    this.mVivoPmsImplHandler.sendMessageDelayed(msg2, 1500L);
                    SystemProperties.set("persist.sys.btvh.first", "false");
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateVHiddenAppsInternal$9(Integer integerUid, String pkgname, int uid) {
        try {
            this.mScheduledJobMap.remove(integerUid);
            ActivityManager.getService().removeRecentTasksDontKillApp(pkgname, UserHandle.getUserId(uid));
        } catch (RemoteException e) {
            VSlog.d(TAG, "remove recent failed:" + e.getMessage(), e.fillInStackTrace());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateVHiddenAppsInternal$10(Integer integerUid, String pkgname, int uid) {
        this.mScheduledJobMap.remove(integerUid);
        this.mPms.killApplication(pkgname, UserHandle.getAppId(uid), UserHandle.getUserId(uid), "vPartialHiding pkg", 13);
    }

    static /* synthetic */ void lambda$updateVHiddenAppsInternal$11(String pkgname, int uid) {
        try {
            ActivityManager.getService().removeRecentTasksDontKillApp(pkgname, UserHandle.getUserId(uid));
        } catch (RemoteException e) {
            VSlog.d(TAG, "remove recent failed:" + e.getMessage(), e.fillInStackTrace());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateVHiddenAppsInternal$12(String pkgname, int uid) {
        this.mPms.killApplication(pkgname, UserHandle.getAppId(uid), UserHandle.getUserId(uid), "vPartialHiding pkg", 13);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isRecentsView() {
        WindowManagerInternal wm = (WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class);
        if (wm != null) {
            return wm.isTopIsFullscreen();
        }
        return false;
    }

    class HideAppsScheduledExecutor implements Runnable {
        private String jobPackagename;
        private int jobuid;

        HideAppsScheduledExecutor(int jobuid, String jobPackagename) {
            this.jobuid = jobuid;
            this.jobPackagename = jobPackagename;
        }

        @Override // java.lang.Runnable
        public void run() {
            if (PackageManagerService.DEBUG_FOR_ALL) {
                VSlog.d(VivoPmsImpl.TAG, "PKMS HideAppsScheduledExecutor run: jobuid=" + this.jobuid + " jobPackagename=" + this.jobPackagename);
            }
            int restoreHiddenAuto = Settings.Secure.getInt(VivoPmsImpl.this.mContext.getContentResolver(), "restore_hidden_auto", 1);
            int jobUserId = UserHandle.getUserId(this.jobuid);
            if (restoreHiddenAuto == 1) {
                VivoPmsImpl.this.mScheduledJobMap.remove(new Integer(this.jobuid));
                String topPackageName = VivoPmsImpl.this.getTopActivityPackageName();
                if (jobUserId == 0 && VivoPmsImpl.this.getVHiddenApplicaiton(this.jobPackagename, VivoPmsImpl.this.getDoubleAppUserid()) == 4 && this.jobPackagename.equals(topPackageName)) {
                    VSlog.d(VivoPmsImpl.TAG, "It is time to hide user 0, but there are user 999 still in useing, we need wait user 999. jobPackagename:" + this.jobPackagename);
                    int restoreHiddenAutoTime = Settings.Secure.getInt(VivoPmsImpl.this.mContext.getContentResolver(), "restore_hidden_auto_time", 300000);
                    ScheduledFuture<?> scheduledFuture = VivoPmsImpl.mScheduledService.schedule(VivoPmsImpl.this.new HideAppsScheduledExecutor(this.jobuid, this.jobPackagename), restoreHiddenAutoTime, TimeUnit.MILLISECONDS);
                    VivoPmsImpl.this.mScheduledJobMap.put(new Integer(this.jobuid), scheduledFuture);
                    return;
                }
                VivoPmsImpl.this.setVHiddenApplicaiton(this.jobPackagename, 2, jobUserId);
            }
        }
    }

    protected String getTopActivityPackageName() {
        String topPackageName = "";
        try {
            ActivityTaskManager.RootTaskInfo info = ActivityTaskManager.getService().getFocusedRootTaskInfo();
            if (info == null) {
                VSlog.w(TAG, "runningTaskInfos == null");
            } else {
                ComponentName cn = info.topActivity;
                topPackageName = cn.getPackageName();
            }
            VSlog.i(TAG, "x-------->>>>>>>> zuishang = " + topPackageName);
        } catch (Exception e) {
            VSlog.i(TAG, "getFocusedRootTaskInfo failed " + e);
        }
        return topPackageName;
    }

    public void startHiddenAppActivityAsUser(Intent intent, int userId) {
        String pkgName;
        ComponentInfo targetComponentInfo;
        if (this.mPms.mIPackageManager.checkUidSignatures(Binder.getCallingUid(), 1000) == 0 && (pkgName = intent.getPackage()) != null) {
            if (!setVHiddenApplicaiton(pkgName, 4, userId)) {
                VSlog.w(TAG, "error!!! execStartActivity setVHiddenApplicaiton false!!!");
            } else if (userId == getDoubleAppUserid()) {
                PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
                PackageManagerService.boostPriorityForLockedSection();
                synchronized (packageManagerTracedLock) {
                    try {
                        PackageSetting pkgSetting = (PackageSetting) this.mPms.mSettings.mPackages.get(pkgName);
                        if (pkgSetting == null) {
                            VSlog.w(TAG, "error!!! startHiddenAppActivityAsUser can not find " + pkgName);
                            PackageManagerService.resetPriorityAfterLockedSection();
                            return;
                        } else {
                            if (getVHiddenApplicaiton(pkgName, 0) == 2) {
                                setVHiddenApplicationWithoutBroadcast(pkgName, 8, 0);
                            }
                            PackageManagerService.resetPriorityAfterLockedSection();
                        }
                    } catch (Throwable th) {
                        PackageManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
            }
            Intent mainIntent = new Intent("android.intent.action.MAIN", (Uri) null);
            mainIntent.addCategory("android.intent.category.LAUNCHER");
            mainIntent.setPackage(pkgName);
            List<ResolveInfo> apps = this.mPms.snapshotComputer().queryIntentActivitiesInternal(mainIntent, (String) null, 0L, userId);
            ResolveInfo targetResolveInfo = apps.get(0);
            if (targetResolveInfo != null && (targetComponentInfo = targetResolveInfo.activityInfo) != null) {
                ComponentName targetComponentName = new ComponentName(targetComponentInfo.packageName, targetComponentInfo.name);
                intent.setComponent(targetComponentName);
            }
            long callingId = Binder.clearCallingIdentity();
            try {
                this.mContext.startActivityAsUser(intent, new UserHandle(userId));
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    public ParceledListSlice<ApplicationInfo> getAllHiddenApplications(int flags, int userId) {
        PackageSetting ps;
        if (!this.mPms.mUserManager.exists(userId)) {
            return ParceledListSlice.emptyList();
        }
        PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
        PackageManagerService.boostPriorityForLockedSection();
        synchronized (packageManagerTracedLock) {
            try {
                ArrayList<ApplicationInfo> list = new ArrayList<>();
                if (PackageManagerService.DEBUG_FOR_ALL) {
                    VSlog.d(TAG, "getAllHiddenApplications start list:" + list + " flags:" + flags + " userId:" + userId);
                }
                boolean z = true;
                boolean addVhidden = (flags & 2) != 0;
                boolean addStartingVhidden = (flags & 4) != 0;
                if ((flags & 8) == 0) {
                    z = false;
                }
                boolean addStartingVhiddenByDoubleApp = z;
                int callingUid = Binder.getCallingUid();
                if (this.mPms.mIPackageManager.checkUidSignatures(callingUid, 1000) != 0) {
                    VSlog.e(TAG, "Error! getAllHiddenApplications checkSignatures not match! callingUid:" + callingUid);
                    PackageManagerService.resetPriorityAfterLockedSection();
                    return null;
                }
                for (PackageSetting ps2 : this.mPms.mSettings.mPackages.values()) {
                    if (!addVhidden || ps2.getVHidden(userId) != 2) {
                        ps = ps2;
                    } else {
                        ps = ps2;
                        ApplicationInfo ai = PackageInfoUtils.generateApplicationInfo(ps2.getPkg(), 256L, ps2.readUserState(userId), userId, ps2);
                        if (ai != null) {
                            list.add(ai);
                        }
                    }
                    if (addStartingVhidden) {
                        PackageSetting ps3 = ps;
                        if (ps3.getVHidden(userId) != 4) {
                            ps = ps3;
                        } else {
                            ps = ps3;
                            ApplicationInfo ai2 = PackageInfoUtils.generateApplicationInfo(ps3.getPkg(), 256L, ps3.readUserState(userId), userId, ps3);
                            if (ai2 != null) {
                                list.add(ai2);
                            }
                        }
                    }
                    if (addStartingVhiddenByDoubleApp) {
                        PackageSetting ps4 = ps;
                        if (ps4.getVHidden(userId) == 8) {
                            ApplicationInfo ai3 = PackageInfoUtils.generateApplicationInfo(ps4.getPkg(), 256L, ps4.readUserState(userId), userId, ps4);
                            if (ai3 != null) {
                                list.add(ai3);
                            }
                        }
                    }
                }
                if (PackageManagerService.DEBUG_FOR_ALL) {
                    VSlog.i(TAG, "getAllHiddenApplications list:" + list);
                }
                ParceledListSlice<ApplicationInfo> parceledListSlice = new ParceledListSlice<>(list);
                PackageManagerService.resetPriorityAfterLockedSection();
                return parceledListSlice;
            } catch (Throwable th) {
                PackageManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    /* JADX WARN: Can't wrap try/catch for region: R(7:34|(5:36|(3:94|38|(3:40|(1:44)|(1:48))(2:49|(5:51|91|59|60|(3:62|63|64)(1:(6:66|(1:71)(1:70)|72|(1:74)|75|76)(2:77|78)))(3:52|53|54)))|83|84|85)(1:57)|58|91|59|60|(0)(0)) */
    /* JADX WARN: Code restructure failed: missing block: B:79:0x01c5, code lost:
    
        r0 = th;
     */
    /* JADX WARN: Removed duplicated region for block: B:62:0x016b A[Catch: all -> 0x01d7, TRY_LEAVE, TryCatch #3 {all -> 0x01d7, blocks: (B:27:0x00e7, B:28:0x00f2, B:60:0x0166, B:62:0x016b, B:66:0x0179, B:72:0x0183, B:74:0x01a1, B:84:0x01d1, B:85:0x01d4), top: B:95:0x00e7 }] */
    /* JADX WARN: Removed duplicated region for block: B:65:0x0177  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean setVHiddenApplicaiton(java.lang.String r22, int r23, int r24) {
        /*
            Method dump skipped, instructions count: 476
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.pm.VivoPmsImpl.setVHiddenApplicaiton(java.lang.String, int, int):boolean");
    }

    private void removeAutoVHideJob(int userId, PackageSetting pkgSetting) {
        int jobuid = UserHandle.getUid(userId, pkgSetting.getAppId());
        Integer integerUid = Integer.valueOf(jobuid);
        ScheduledFuture<?> scheduledJob = this.mScheduledJobMap.get(integerUid);
        if (scheduledJob != null) {
            scheduledJob.cancel(true);
            this.mScheduledJobMap.remove(integerUid);
            VSlog.i(TAG, "from unhide mScheduledJobMap:" + this.mScheduledJobMap + " remove:" + integerUid);
        }
    }

    private boolean setVHiddenApplicationWithoutBroadcast(String packageName, int state, int userId) {
        PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
        PackageManagerService.boostPriorityForLockedSection();
        synchronized (packageManagerTracedLock) {
            try {
                PackageSetting pkgSetting = (PackageSetting) this.mPms.mSettings.mPackages.get(packageName);
                if (pkgSetting == null) {
                    VSlog.w(TAG, "error!!! setVHiddenApplicaitonWithoutBroadcast can not find " + packageName);
                    PackageManagerService.resetPriorityAfterLockedSection();
                    return false;
                }
                if (!pkgSetting.getInstalled(userId) || pkgSetting.getVHidden(userId) == state) {
                    PackageManagerService.resetPriorityAfterLockedSection();
                    return false;
                }
                pkgSetting.setVHidden(state, userId);
                PackageManagerService.resetPriorityAfterLockedSection();
                return true;
            } catch (Throwable th) {
                PackageManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public int getVHiddenApplicaiton(String packageName, int userId) {
        int callingUid = Binder.getCallingUid();
        if (this.mPms.mIPackageManager.checkUidSignatures(callingUid, 1000) != 0) {
            throw new IllegalArgumentException("getVHiddenApplicaiton checkSignatures not match " + callingUid);
        }
        long callingId = Binder.clearCallingIdentity();
        try {
            PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
            PackageManagerService.boostPriorityForLockedSection();
            synchronized (packageManagerTracedLock) {
                try {
                    PackageSetting pkgSetting = (PackageSetting) this.mPms.mSettings.mPackages.get(packageName);
                    if (pkgSetting == null) {
                        PackageManagerService.resetPriorityAfterLockedSection();
                        return 1;
                    }
                    if (pkgSetting.getInstalled(userId)) {
                        int vHidden = pkgSetting.getVHidden(userId);
                        PackageManagerService.resetPriorityAfterLockedSection();
                        return vHidden;
                    }
                    pkgSetting.setVHidden(1, userId);
                    PackageManagerService.resetPriorityAfterLockedSection();
                    return 1;
                } catch (Throwable th) {
                    PackageManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    public boolean isHasDoubleApp(String packageName) {
        PackageSetting pkgSetting = (PackageSetting) this.mPms.mSettings.mPackages.get(packageName);
        int doubleAppUserId = getDoubleAppUserid();
        if (PackageManagerService.DEBUG_FOR_ALL) {
            VSlog.i(TAG, "isHasDoubleApp packageName:" + packageName + " pkgSetting:" + pkgSetting + " doubleAppUserId=" + doubleAppUserId);
        }
        if (pkgSetting == null || doubleAppUserId == -10000 || !PackageUserStateUtils.isAvailable(pkgSetting.readUserState(doubleAppUserId), 256L)) {
            return false;
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isVgcUpdate() {
        String lastVersion = SystemProperties.get("persist.vivo.vgc.lastversion", "");
        String currentVersion = SystemProperties.get("ro.vgc.cust.version", "");
        boolean isVgcUpdate = !lastVersion.equals(currentVersion);
        if (isVgcUpdate) {
            try {
                SystemProperties.set("persist.vivo.vgc.lastversion", currentVersion);
            } catch (Exception e) {
                VSlog.e(TAG, "vgc lastversion e:" + e.getMessage());
            }
        }
        return isVgcUpdate;
    }

    private void registerReceiverInPms() {
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.BOOT_COMPLETED");
        this.mContext.registerReceiver(new BroadcastReceiver() { // from class: com.android.server.pm.VivoPmsImpl.6
            /* JADX WARN: Removed duplicated region for block: B:8:0x0026  */
            @Override // android.content.BroadcastReceiver
            /*
                Code decompiled incorrectly, please refer to instructions dump.
                To view partially-correct code enable 'Show inconsistent code' option in preferences
            */
            public void onReceive(android.content.Context r6, android.content.Intent r7) {
                /*
                    r5 = this;
                    com.android.server.pm.VivoPmsImpl r0 = com.android.server.pm.VivoPmsImpl.this
                    com.android.server.pm.PackageManagerService r0 = com.android.server.pm.VivoPmsImpl.m3170$$Nest$fgetmPms(r0)
                    r1 = 1
                    r0.mIsBootCompleted = r1
                    com.android.server.pm.VivoPmsImpl r0 = com.android.server.pm.VivoPmsImpl.this
                    com.android.server.pm.PackageManagerService r0 = com.android.server.pm.VivoPmsImpl.m3170$$Nest$fgetmPms(r0)
                    boolean r0 = r0.isFirstBoot()
                    if (r0 != 0) goto L26
                    com.android.server.pm.VivoPmsImpl r0 = com.android.server.pm.VivoPmsImpl.this
                    com.android.server.pm.VivoPmsImpl.m3170$$Nest$fgetmPms(r0)
                    boolean r0 = com.android.server.pm.PackageManagerService.mIsCotaUpgrade
                    if (r0 != 0) goto L26
                    com.android.server.pm.VivoPmsImpl r0 = com.android.server.pm.VivoPmsImpl.this
                    boolean r0 = com.android.server.pm.VivoPmsImpl.m3182$$Nest$misVgcUpdate(r0)
                    if (r0 == 0) goto L43
                L26:
                    java.util.List r0 = com.android.server.pm.VivoPmsVgcUtils.getJiaGuApps()
                    boolean r2 = com.android.internal.util.ArrayUtils.isEmpty(r0)
                    if (r2 != 0) goto L43
                    com.android.server.pm.VivoPackageInstallerUtils r2 = new com.android.server.pm.VivoPackageInstallerUtils
                    com.android.server.pm.VivoPmsImpl r3 = com.android.server.pm.VivoPmsImpl.this
                    com.android.server.pm.PackageManagerService r3 = com.android.server.pm.VivoPmsImpl.m3170$$Nest$fgetmPms(r3)
                    r2.<init>(r3)
                    java.util.ArrayList r3 = new java.util.ArrayList
                    r3.<init>(r0)
                    r2.runInstall(r3)
                L43:
                    com.android.server.pm.VivoPmsImpl r0 = com.android.server.pm.VivoPmsImpl.this
                    com.android.server.pm.VivoPmsImpl r2 = com.android.server.pm.VivoPmsImpl.this
                    android.content.Context r2 = com.android.server.pm.VivoPmsImpl.m3168$$Nest$fgetmContext(r2)
                    android.content.ContentResolver r2 = r2.getContentResolver()
                    java.lang.String r3 = "device_provisioned"
                    r4 = 0
                    int r2 = android.provider.Settings.Global.getInt(r2, r3, r4)
                    if (r2 != r1) goto L6d
                    com.android.server.pm.VivoPmsImpl r2 = com.android.server.pm.VivoPmsImpl.this
                    android.content.Context r2 = com.android.server.pm.VivoPmsImpl.m3168$$Nest$fgetmContext(r2)
                    android.content.ContentResolver r2 = r2.getContentResolver()
                    java.lang.String r3 = "user_setup_complete"
                    int r2 = android.provider.Settings.Secure.getInt(r2, r3, r4)
                    if (r2 != r1) goto L6d
                    goto L6e
                L6d:
                    r1 = r4
                L6e:
                    com.android.server.pm.VivoPmsImpl.m3174$$Nest$fputisUserSetupComplete(r0, r1)
                    return
                */
                throw new UnsupportedOperationException("Method not decompiled: com.android.server.pm.VivoPmsImpl.AnonymousClass6.onReceive(android.content.Context, android.content.Intent):void");
            }
        }, intentFilter, null, this.mVivoPmsImplHandler, 4);
        try {
            ActivityManager.getService().registerVivoProcessObserver(this.mProcessObserver, 9);
        } catch (Exception e) {
            VSlog.e(TAG, "error registerProcessObserver " + e);
        }
        IntentFilter hide_appsFilter = new IntentFilter();
        hide_appsFilter.addAction("android.intent.action.SCREEN_OFF");
        hide_appsFilter.setPriority(1000);
        this.mContext.registerReceiver(new AnonymousClass7(), hide_appsFilter, null, null, 4);
    }

    /* renamed from: com.android.server.pm.VivoPmsImpl$7, reason: invalid class name */
    class AnonymousClass7 extends BroadcastReceiver {
        AnonymousClass7() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, final Intent intent) {
            VivoPmsImpl.this.mVivoPmsImplHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$7$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onReceive$0(intent);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReceive$0(Intent intent) {
            VivoPmsImpl.this.hideAllHiddenApplicaitonByUser(intent, ActivityManager.getCurrentUser());
            VivoPmsImpl.this.hideAllHiddenApplicaitonByUser(intent, VivoPmsImpl.this.getDoubleAppUserid());
            VivoPmsImpl.this.hideAllvPartialHiddenApplicaitonByUser(intent, ActivityManager.getCurrentUser());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void hideAllHiddenApplicaitonByUser(Intent intent, int userId) {
        ParceledListSlice<ApplicationInfo> allStartHiddenAppParceled = getAllHiddenApplications(4, userId);
        List<ApplicationInfo> allStartHiddenApp = null;
        if (allStartHiddenAppParceled != null) {
            allStartHiddenApp = allStartHiddenAppParceled.getList();
        }
        int restoreHiddenScreenLock = Settings.Secure.getInt(this.mContext.getContentResolver(), "restore_hidden_screen_lock", 1);
        VSlog.i(TAG, "onReceive intent:" + intent + " allStartHiddenApp:" + allStartHiddenApp + " restoreHiddenScreenLock:" + restoreHiddenScreenLock);
        if (allStartHiddenApp != null && allStartHiddenApp.size() > 0 && "android.intent.action.SCREEN_OFF".equals(intent.getAction()) && restoreHiddenScreenLock == 1) {
            for (ApplicationInfo pkginfo : allStartHiddenApp) {
                setVHiddenApplicaiton(pkginfo.packageName, 2, userId);
            }
            VSlog.i(TAG, "ACTION_SCREEN_OFF, set " + allStartHiddenApp + " back to hide OK!");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void hideAllvPartialHiddenApplicaitonByUser(Intent intent, final int userId) {
        int restoreHiddenScreenLock = Settings.Secure.getInt(this.mContext.getContentResolver(), "restore_hidden_screen_lock", 1);
        if ("android.intent.action.SCREEN_OFF".equals(intent.getAction()) && restoreHiddenScreenLock == 1) {
            synchronized (this.mPartialVHiddenLock) {
                for (final String pkgName : this.mPartialVHiddenApps.keySet()) {
                    ArrayList<Integer> hideUserIds = this.mPartialVHiddenApps.get(pkgName);
                    if (hideUserIds != null && hideUserIds.contains(Integer.valueOf(userId))) {
                        PackageSetting pkgSetting = (PackageSetting) this.mPms.mSettings.mPackages.get(pkgName);
                        if ("com.vivo.soundrecorder".equals(pkgName) && pkgSetting != null) {
                            this.mVivoPmsImplHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda1
                                @Override // java.lang.Runnable
                                public final void run() {
                                    VivoPmsImpl.lambda$hideAllvPartialHiddenApplicaitonByUser$13(pkgName, userId);
                                }
                            });
                        } else if (!"com.vivo.soundrecorder".equals(pkgName) && pkgSetting != null) {
                            this.mPms.killApplication(pkgName, pkgSetting.getAppId(), userId, "vPartialHiding pkg", 13);
                            removeAutoVHideJob(userId, pkgSetting);
                        }
                    }
                }
            }
        }
    }

    static /* synthetic */ void lambda$hideAllvPartialHiddenApplicaitonByUser$13(String pkgName, int userId) {
        try {
            ActivityManager.getService().removeRecentTasksDontKillApp(pkgName, userId);
        } catch (RemoteException e) {
            VSlog.d(TAG, "remove recent failed:" + e.getMessage(), e.fillInStackTrace());
        }
    }

    private void resetVHiddenApplicaiton() {
        ParceledListSlice<ApplicationInfo> startHiddenAppParceled = getAllHiddenApplications(12, 0);
        ParceledListSlice<ApplicationInfo> startHiddenAppParceledDouble = getAllHiddenApplications(12, getDoubleAppUserid());
        List<ApplicationInfo> allStartHiddenApp = null;
        if (startHiddenAppParceled != null) {
            allStartHiddenApp = startHiddenAppParceled.getList();
        }
        if (startHiddenAppParceledDouble != null) {
            allStartHiddenApp.addAll(startHiddenAppParceledDouble.getList());
        }
        if (allStartHiddenApp != null && allStartHiddenApp.size() > 0) {
            for (ApplicationInfo pkginfo : allStartHiddenApp) {
                setVHiddenApplicaiton(pkginfo.packageName, 2, UserHandle.getUserId(pkginfo.uid));
            }
        }
    }

    private void sendBroadCastAfterResetVHiddenApplicaiton(String packageName, int userId) {
        int pkgUid = this.mPms.mIPackageManager.getPackageUid(packageName, 0L, UserHandle.myUserId());
        Bundle extras = new Bundle(1);
        extras.putInt("android.intent.extra.UID", pkgUid);
        extras.putString("vhAction", "true");
        VSlog.i(TAG, "sendBroadCastAfterResetVHiddenApplicaiton " + packageName + SPLIT_SPACE + pkgUid);
        this.mPms.sendPackageBroadcast("android.intent.action.PACKAGE_ADDED", packageName, extras, 0, (String) null, (IIntentReceiver) null, new int[]{userId}, (int[]) null, this.mPms.getVisibilityAllowListForSystem(packageName, new int[]{userId}), (Bundle) null);
    }

    private void readPartialVHiddenApps() throws Exception {
        ArrayList<String> partialVHiddenApps = VivoIoUtils.readFileLineList(PARTIAL_VHIDDEN_APPS_FILE, PackageManagerService.DEBUG_FOR_ALL, "readpartialvhide");
        Iterator<String> it = partialVHiddenApps.iterator();
        while (it.hasNext()) {
            String line = it.next();
            if (!TextUtils.isEmpty(line)) {
                String[] split = line.split(SPLIT_SPACE);
                if (split.length > 0) {
                    String pkgName = split[0];
                    ArrayList<Integer> vHiddenUserIds = new ArrayList<>();
                    for (int i = 0; i < split.length; i++) {
                        if (i != 0) {
                            try {
                                vHiddenUserIds.add(Integer.valueOf(split[i]));
                            } catch (NumberFormatException e) {
                                VSlog.e(TAG, "readPartial NumberFormatException:" + e.getMessage());
                            }
                        }
                    }
                    this.mPartialVHiddenApps.put(pkgName, vHiddenUserIds);
                }
            }
        }
        if (PackageManagerService.DEBUG_FOR_ALL) {
            VSlog.e(TAG, "partialvh:" + this.mPartialVHiddenApps);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePartialVHiddenAppsIfNeed(int userId, String changedPkg, boolean foregroundActivities, String topPackage, boolean isRecentsView) throws Throwable {
        synchronized (this.mPartialVHiddenLock) {
            try {
                if (this.mPartialVHiddenApps.size() > 0) {
                    for (String pkgName : this.mPartialVHiddenApps.keySet()) {
                        ArrayList<Integer> list = this.mPartialVHiddenApps.get(pkgName);
                        if (list != null && list.contains(Integer.valueOf(userId))) {
                            PackageSetting ps = this.mPms.mSettings.getPackageLPr(pkgName);
                            if (ps != null) {
                                try {
                                    updateVHiddenAppsInternal(UserHandle.getUid(userId, ps.getAppId()), pkgName, foregroundActivities, topPackage, true, isRecentsView);
                                } catch (Throwable th) {
                                    th = th;
                                    throw th;
                                }
                            }
                        }
                    }
                }
            } catch (Throwable th2) {
                th = th2;
            }
        }
    }

    public void notifyStartHome(final int userId, final boolean goHome) {
        this.mVivoPmsImplHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() throws Throwable {
                this.f$0.lambda$notifyStartHome$14(userId, goHome);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyStartHome$14(int userId, boolean goHome) throws Throwable {
        handleProcessChanged(UserHandle.getUid(userId, 1000), "", 1, false, "com.android.launcher3", !goHome);
        updatePartialVHiddenAppsIfNeed(userId, "", false, "com.android.launcher3", !goHome);
    }

    public boolean setPartialVHiddenApplication(final String packageName, boolean isPartialVhide, int userId) {
        int callingUid = Binder.getCallingUid();
        if (this.mPms.snapshotComputer().checkUidSignatures(callingUid, 1000) != 0) {
            throw new IllegalArgumentException("setPartialVHiddenApplication checkSignatures not match " + callingUid);
        }
        PackageSetting ps = this.mPms.mSettings.getPackageLPr(packageName);
        if (ps == null) {
            VSlog.w(TAG, packageName + " not found for pvhide.");
            return false;
        }
        if (!ps.getInstalled(userId)) {
            VSlog.w(TAG, packageName + " not install on user:" + userId);
            return false;
        }
        synchronized (this.mPartialVHiddenLock) {
            boolean isChanged = false;
            if (this.mPartialVHiddenApps.containsKey(packageName)) {
                ArrayList<Integer> vHiddenUsers = this.mPartialVHiddenApps.get(packageName);
                if (vHiddenUsers == null) {
                    vHiddenUsers = new ArrayList<>();
                }
                if (isPartialVhide) {
                    if (!vHiddenUsers.contains(Integer.valueOf(userId))) {
                        isChanged = vHiddenUsers.add(Integer.valueOf(userId));
                    }
                } else {
                    isChanged = vHiddenUsers.remove(Integer.valueOf(userId));
                    removeAutoVHideJob(userId, ps);
                    if (ArrayUtils.isEmpty(vHiddenUsers)) {
                        this.mPartialVHiddenApps.remove(packageName);
                    }
                }
            } else {
                ArrayList<Integer> vHiddenUsers2 = new ArrayList<>();
                isChanged = vHiddenUsers2.add(Integer.valueOf(userId));
                this.mPartialVHiddenApps.put(packageName, vHiddenUsers2);
            }
            if (isChanged) {
                this.mVivoPmsImplHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda11
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$setPartialVHiddenApplication$15(packageName);
                    }
                });
                this.mPms.sendPackageChangedBroadcast(this.mPms.snapshotComputer(), packageName, "com.vivo.soundrecorder".equals(packageName), new ArrayList(Collections.singletonList(packageName)), UserHandle.getUid(userId, ps.getAppId()), "vPartialHiding pkg");
            }
            if (PackageManagerService.DEBUG_FOR_ALL) {
                VSlog.d(TAG, packageName + " set partial isChanged:" + isChanged + ",map:" + this.mPartialVHiddenApps);
            }
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: writePartialVHiddenApps, reason: merged with bridge method [inline-methods] */
    public void lambda$setPartialVHiddenApplication$15(String packageName) {
        synchronized (this.mPartialVHiddenLock) {
            ArrayList<String> records = new ArrayList<>();
            for (String pkgName : this.mPartialVHiddenApps.keySet()) {
                StringBuilder builder = new StringBuilder();
                builder.append(pkgName);
                ArrayList<Integer> ids = this.mPartialVHiddenApps.get(pkgName);
                if (ids != null) {
                    Iterator<Integer> it = ids.iterator();
                    while (it.hasNext()) {
                        Integer id = it.next();
                        builder.append(SPLIT_SPACE).append(id);
                    }
                }
                records.add(builder.toString());
            }
            VivoIoUtils.writePackageNameListToFile(PARTIAL_VHIDDEN_APPS_FILE, records, packageName, false);
        }
    }

    public ParceledListSlice<ApplicationInfo> getPartialVHiddenApplications(int userId) {
        PackageSetting ps;
        ApplicationInfo ai;
        int callingUid = Binder.getCallingUid();
        if (this.mPms.snapshotComputer().checkUidSignatures(callingUid, 1000) != 0) {
            throw new IllegalArgumentException("getPartialVHiddenApplications checkSignatures not match " + callingUid);
        }
        ArrayList<ApplicationInfo> list = new ArrayList<>();
        synchronized (this.mPartialVHiddenLock) {
            for (String pkgName : this.mPartialVHiddenApps.keySet()) {
                if (this.mPartialVHiddenApps.get(pkgName) != null && this.mPartialVHiddenApps.get(pkgName).contains(Integer.valueOf(userId)) && (ps = this.mPms.mSettings.getPackageLPr(pkgName)) != null && ps.getPkg() != null && (ai = PackageInfoUtils.generateApplicationInfo(ps.getPkg(), 0L, ps.getUserStateOrDefault(userId), userId, ps)) != null) {
                    list.add(ai);
                }
            }
        }
        if (PackageManagerService.DEBUG_FOR_ALL) {
            VSlog.i(TAG, userId + " getPartialVHiddenApplications list:" + list);
        }
        return new ParceledListSlice<>(list);
    }

    public boolean isPartialVHiddenApplication(String packageName, int userId) {
        int callingUid = Binder.getCallingUid();
        if (this.mPms.snapshotComputer().checkUidSignatures(callingUid, 1000) != 0) {
            throw new IllegalArgumentException("isPartialVHiddenApplication checkSignatures not match " + callingUid);
        }
        synchronized (this.mPartialVHiddenLock) {
            if (!ArrayUtils.isEmpty(this.mPartialVHiddenApps)) {
                if (PackageManagerService.DEBUG_FOR_ALL) {
                    VSlog.i(TAG, userId + " mPartialVHiddenApps map:" + this.mPartialVHiddenApps);
                }
                ArrayList<Integer> vHiddenUserIds = this.mPartialVHiddenApps.get(packageName);
                if (!ArrayUtils.isEmpty(vHiddenUserIds) && vHiddenUserIds.contains(Integer.valueOf(userId))) {
                    return true;
                }
            }
            return false;
        }
    }

    public void setInstallPackagesToChildSpace(List<String> packageNameList) {
        this.mInstallPackagesToChildSpaceList.clear();
        this.mInstallPackagesToChildSpaceList.addAll(packageNameList);
    }

    public List<String> getInstallPackagesToChildSpace() {
        return this.mInstallPackagesToChildSpaceList;
    }

    public void insertHybridPackageInfo(String packageName, PackageInfo packageInfo) {
        if (this.mPms.mIPackageManager.checkUidSignatures(Binder.getCallingUid(), 1000) == 0) {
            this.mHybridPackageInfo.put(packageName, packageInfo);
        }
    }

    public void deleteHybridPackageInfo(String packageName) {
        if (this.mPms.mIPackageManager.checkUidSignatures(Binder.getCallingUid(), 1000) == 0) {
            this.mHybridPackageInfo.remove(packageName);
        }
    }

    public void insertHybridRule(String callingPkgname, String xcxPkgname, String platfromPkgname, String realActitityname) {
        if (this.mPms.mIPackageManager.checkUidSignatures(Binder.getCallingUid(), 1000) == 0) {
            Hybridrules hybridrules = new Hybridrules(callingPkgname, platfromPkgname, xcxPkgname, realActitityname);
            this.mHybridrulesMap.put(xcxPkgname, hybridrules);
        }
    }

    public void deleteHybridRule(String xcxPkgname) {
        if (this.mPms.mIPackageManager.checkUidSignatures(Binder.getCallingUid(), 1000) == 0) {
            this.mHybridrulesMap.remove(xcxPkgname);
        }
    }

    public void insertNewHybridRule(String callingPkgname, String xcxPkgname, String platfromPkgname, String realActitityname, String action, Bundle extras) {
        if (this.mPms.mIPackageManager.checkUidSignatures(Binder.getCallingUid(), 1000) == 0) {
            Hybridrules hybridrules = new Hybridrules(callingPkgname, platfromPkgname, xcxPkgname, realActitityname, action, extras);
            if ("vivo.hybrid.action.PROVIDER".equals(action)) {
                this.mHybridrulesMap.put(platfromPkgname, hybridrules);
            } else {
                this.mHybridrulesMap.put(xcxPkgname, hybridrules);
            }
        }
    }

    public String getHybridCallingPackage(int callinguid, String action) {
        String callerPkg = this.mPms.mIPackageManager.getNameForUid(callinguid);
        if (action != null && callerPkg != null) {
            Collection<Hybridrules> hybridrulesCollection = this.mHybridrulesMap.values();
            for (Hybridrules hybridrule : hybridrulesCollection) {
                if (action.equals(hybridrule.mAction) && callerPkg.equals(hybridrule.mCallingPkgname)) {
                    Bundle extras = hybridrule.mExtras;
                    if (extras != null) {
                        String hybrid_target_callingpackage = extras.getString("hybrid_target_callingpackage", "notarget");
                        if (!hybrid_target_callingpackage.equals("notarget")) {
                            return hybrid_target_callingpackage;
                        }
                    }
                    return hybridrule.mXcxPkgname;
                }
            }
            return null;
        }
        return null;
    }

    public String getHybridCallingPackageForProvider(String platfromName, int callinguid, String action) {
        String callerPkg = this.mPms.mIPackageManager.getNameForUid(callinguid);
        if (action != null && callerPkg != null && platfromName != null) {
            Collection<Hybridrules> hybridrulesCollection = this.mHybridrulesMap.values();
            for (Hybridrules hybridrule : hybridrulesCollection) {
                if (action.equals(hybridrule.mAction) && callerPkg.equals(hybridrule.mCallingPkgname) && platfromName.equals(hybridrule.mPlatfromPkgname)) {
                    Bundle extras = hybridrule.mExtras;
                    if (extras != null) {
                        String hybrid_target_callingpackage = extras.getString("hybrid_target_callingpackage", "notarget");
                        if (!hybrid_target_callingpackage.equals("notarget")) {
                            return hybrid_target_callingpackage;
                        }
                    }
                    return hybridrule.mXcxPkgname;
                }
            }
            return null;
        }
        return null;
    }

    public ComponentName getHybridAppComponentName(int filterCallingUid, ComponentName comp) {
        Hybridrules hybridrules;
        String compPkg = comp.getPackageName();
        String compCls = comp.getClassName();
        if (compPkg != null && compCls != null && (hybridrules = this.mHybridrulesMap.get(compPkg)) != null && hybridrules.mCallingPkgname != null) {
            String callerPkg = this.mPms.mIPackageManager.getNameForUid(filterCallingUid);
            if (hybridrules.mCallingPkgname.equals(callerPkg)) {
                String compPkg2 = hybridrules.mPlatfromPkgname;
                String compCls2 = hybridrules.mRealActitityname;
                VSlog.d(TAG, "after compPkg=" + compPkg2 + " compCls=" + compCls2);
                ComponentName hybridComponentName = new ComponentName(compPkg2, compCls2);
                return hybridComponentName;
            }
            return comp;
        }
        return comp;
    }

    public PackageInfo getHybridPackageInfo(String packageName) {
        if (PackageManagerService.DEBUG_PACKAGE_INFO) {
            VSlog.v(TAG, "getPackageInfo return mHybridPackageInfo " + this.mHybridPackageInfo.get(packageName));
        }
        return this.mHybridPackageInfo.get(packageName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: setDefaultHome, reason: merged with bridge method [inline-methods] and merged with bridge method [inline-methods] */
    public void lambda$goBackBbkHome$17(int userId) {
        try {
            if ("vos".equalsIgnoreCase(FtBuild.getOsName()) && this.mPms.mIsBootCompleted) {
                File file = new File("/system/etc/preferred-apps/vivo_default_apps.xml");
                if (file.exists()) {
                    this.mPms.mSettings.applyDefaultPrerredAppsFromFile(userId, file.getParentFile(), file);
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "setDefaultHome failed:" + e.getMessage());
        }
    }

    public ResolveInfo goBackBbkHome(Intent intent, long flags, final int userId) {
        ResolveInfo ri_bbk;
        ActivityInfo ai;
        if ("android.intent.action.MAIN".equals(intent.getAction()) && intent.getCategories() != null && intent.getCategories().contains("android.intent.category.HOME")) {
            boolean isUserUnlocked = this.mPms.mUserManager.isUserUnlocked(userId);
            if (!this.isUserSetupComplete || ((!this.mIsOverseas && isUserUnlocked) || isBbkHomeNotLaunched(userId))) {
                if (PackageManagerService.DEBUG) {
                    VSlog.d("HomeRestriction", "return bbk launcher for no default!");
                }
                ResolveInfo ri_bbk2 = goBackBbkHome(flags, userId);
                if (ri_bbk2 != null) {
                    this.mVivoPmsImplHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda12
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$goBackBbkHome$16(userId);
                        }
                    });
                    return ri_bbk2;
                }
            } else if (!isUserUnlocked && (ai = this.mPms.mIPackageManager.getActivityInfo(new ComponentName("com.android.settings", "com.android.settings.FallbackHome"), flags, userId)) != null) {
                ResolveInfo follbackHome = new ResolveInfo();
                follbackHome.activityInfo = ai;
                return follbackHome;
            }
            if (this.mPms.mThirdLauncherNames.isEmpty() && (ri_bbk = goBackBbkHome(flags, userId)) != null) {
                this.mVivoPmsImplHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda13
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$goBackBbkHome$17(userId);
                    }
                });
                return ri_bbk;
            }
            return null;
        }
        return null;
    }

    public ResolveInfo goBackBbkHome(Intent intent, long flags, int userId, ResolveInfo ri) {
        if (isHomeRestriction(intent)) {
            String currentHomePackage = ri.activityInfo.packageName;
            if (!Arrays.asList(VIVO_LAUNCHERS).contains(currentHomePackage) && Binder.getCallingUid() == 1000 && intent.getBooleanExtra("home_restriction", false) && !Arrays.asList(GMS_LAUNCHERS).contains(currentHomePackage)) {
                if (PackageManagerService.DEBUG) {
                    VSlog.d("HomeRestriction", "return bbk launcher ri != null ri:" + ri);
                }
                ResolveInfo ri_bbk = goBackBbkHome(flags, userId);
                if (ri_bbk != null) {
                    return ri_bbk;
                }
                return null;
            }
            return null;
        }
        return null;
    }

    public void setEnabledHomeActivity(final String packageName, final String className, final int userId) {
        this.mVivoPmsImplHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsImpl$$ExternalSyntheticLambda18
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$setEnabledHomeActivity$18(packageName, userId, className);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setEnabledHomeActivity$18(String packageName, int userId, String className) {
        if (!this.mIsOverseas) {
            Intent intent = new Intent("android.intent.action.MAIN");
            intent.addCategory("android.intent.category.HOME");
            intent.setPackage(packageName);
            List<ResolveInfo> resolveInfo = this.mPms.snapshotComputer().queryIntentActivitiesInternal(intent, (String) null, BufferUsage.VIDEO_ENCODER, userId);
            for (ResolveInfo ri : resolveInfo) {
                if (className.equals(ri.activityInfo.name)) {
                    this.mEnabledHomeActivity = className;
                    return;
                }
            }
        }
    }

    public boolean skipDroppingPreferredActivity(IntentFilter defultFilter, Intent queryIntent) {
        if (this.mIsOverseas) {
            return false;
        }
        return VivoDefaultAppsUtils.skipDroppingPreferredActivity(defultFilter, queryIntent);
    }

    public void refreshThirdLauncherPkgNames() {
        synchronized (this.mPms.mThirdLauncherNames) {
            this.mPms.mThirdLauncherNames.clear();
        }
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.addCategory("android.intent.category.HOME");
        List<ResolveInfo> resolveInfo = this.mPms.snapshotComputer().queryIntentActivitiesInternal(intent, (String) null, BufferUsage.VIDEO_ENCODER, UserHandle.myUserId());
        for (ResolveInfo ri : resolveInfo) {
            String packageName = ri.activityInfo.packageName;
            if (!Arrays.asList(VIVO_LAUNCHERS).contains(packageName)) {
                synchronized (this.mPms.mThirdLauncherNames) {
                    this.mPms.mThirdLauncherNames.add(packageName);
                }
            }
        }
        VSlog.v(TAG, "refreshThirdLauncherPkgNames mPms.mThirdLauncherNames:" + this.mPms.mThirdLauncherNames);
    }

    public boolean isHomeRestriction(Intent intent) {
        boolean enable = intent != null && "android.intent.action.MAIN".equals(intent.getAction()) && intent.getCategories() != null && intent.getCategories().contains("android.intent.category.HOME") && getHomeRestrictionEnabled();
        if (this.mIsOverseas) {
            return false;
        }
        return enable;
    }

    public ResolveInfo goBackBbkHome(long flags, int userId) {
        ActivityInfo ai = this.mPms.mIPackageManager.getActivityInfo(this.bbkLauncher, flags, userId);
        if (ai == null) {
            if (PackageManagerService.DEBUG) {
                VSlog.d("HomeRestriction", "Home restriction is enable, bbk launcher is null!");
                return null;
            }
            return null;
        }
        ResolveInfo mBbkHome = new ResolveInfo();
        mBbkHome.activityInfo = ai;
        if (!this.mIsOverseas && Binder.getCallingPid() == Process.myPid() && this.mPms.mIsBootCompleted) {
            Bundle extras = new Bundle(1);
            extras.putString(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, "com.bbk.launcher2");
            extras.putString("activityName", "com.bbk.launcher2.Launcher");
            extras.putString("type", "1");
            this.mPms.sendPackageBroadcast("vivo.action.HOMERECOVERY", (String) null, extras, 0, (String) null, (IIntentReceiver) null, new int[]{userId}, (int[]) null, (SparseArray) null, (Bundle) null);
            if (PackageManagerService.DEBUG) {
                VSlog.d("HomeRestriction", "Home restriction is enable, return bbk launcher directory and notify iManager!");
            }
        }
        return mBbkHome;
    }

    public boolean isNeedAddPrivilegedFlag(String codePathString) {
        return locationIsOem(new File(codePathString)) || locationIsPrivileged(codePathString) || locationIsCustomPrivApp(new File(codePathString)) || codePathString.startsWith(VivoPmsVgcUtils.DATA_VGC_PRIV_APP_PATH) || codePathString.startsWith(VivoPmsVgcUtils.VGC_PRIV_APP_PATH) || codePathString.startsWith(VivoPmsVgcUtils.COTA_PRIV_APP_PATH) || codePathString.startsWith(VivoPmsVgcUtils.COTA_THIRD_PRIV_APP_PATH);
    }

    private boolean locationIsOem(File path) {
        if (path != null) {
            try {
                return path.getCanonicalPath().contains("oem/priv-app");
            } catch (IOException e) {
                VSlog.e(TAG, "Unable to access code path " + path);
                return false;
            }
        }
        return false;
    }

    private boolean locationIsPrivileged(String path) {
        try {
            File privilegedAppDir = new File(Environment.getRootDirectory(), "priv-app");
            File privilegedVendorAppDir = new File(Environment.getVendorDirectory(), "priv-app");
            File privilegedOdmAppDir = new File(Environment.getOdmDirectory(), "priv-app");
            File privilegedProductAppDir = new File(Environment.getProductDirectory(), "priv-app");
            File privilegedProductServicesAppDir = new File(Environment.getProductServicesDirectory(), "priv-app");
            if (!path.startsWith(privilegedAppDir.getCanonicalPath() + "/") && !path.startsWith(privilegedVendorAppDir.getCanonicalPath() + "/") && !path.startsWith(privilegedOdmAppDir.getCanonicalPath() + "/") && !path.startsWith(privilegedProductAppDir.getCanonicalPath() + "/")) {
                if (!path.startsWith(privilegedProductServicesAppDir.getCanonicalPath() + "/")) {
                    return false;
                }
            }
            return true;
        } catch (IOException e) {
            VSlog.e(TAG, "Unable to access code path " + path);
            return false;
        }
    }

    private boolean locationIsCustomPrivApp(File path) {
        if (path != null) {
            try {
                return path.getCanonicalPath().contains("custom/priv-app");
            } catch (IOException e) {
                VSlog.e(TAG, "Unable to access code path " + path);
                return false;
            }
        }
        return false;
    }

    /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
        jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:20:0x0057
        	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
        	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
        */
    public boolean installExitingPackage(int r10, com.android.server.pm.InstallRequest r11) {
        /*
            r9 = this;
            r0 = -25
            if (r0 != r10) goto L7c
            int r0 = r11.getUserId()     // Catch: java.lang.Exception -> L5d
            r1 = 0
            com.android.server.pm.PackageManagerService r2 = r9.mPms     // Catch: java.lang.Exception -> L5d
            com.android.server.pm.PackageManagerTracedLock r2 = r2.mLock     // Catch: java.lang.Exception -> L5d
            com.android.server.pm.PackageManagerService.boostPriorityForLockedSection()     // Catch: java.lang.Exception -> L5d
            monitor-enter(r2)     // Catch: java.lang.Exception -> L5d
            com.android.server.pm.PackageManagerService r3 = r9.mPms     // Catch: java.lang.Throwable -> L57
            com.android.server.pm.Settings r3 = r3.mSettings     // Catch: java.lang.Throwable -> L57
            com.android.server.utils.WatchedArrayMap r3 = r3.mPackages     // Catch: java.lang.Throwable -> L57
            java.lang.String r4 = r11.getName()     // Catch: java.lang.Throwable -> L57
            java.lang.Object r3 = r3.get(r4)     // Catch: java.lang.Throwable -> L57
            com.android.server.pm.PackageSetting r3 = (com.android.server.pm.PackageSetting) r3     // Catch: java.lang.Throwable -> L57
            r7 = r3
            if (r7 == 0) goto L2d
            boolean r3 = r7.getInstalled(r0)     // Catch: java.lang.Throwable -> L57
            if (r3 != 0) goto L2d
            r1 = 1
            r8 = r1
            goto L2e
        L2d:
            r8 = r1
        L2e:
            monitor-exit(r2)     // Catch: java.lang.Throwable -> L54
            com.android.server.pm.PackageManagerService.resetPriorityAfterLockedSection()     // Catch: java.lang.Exception -> L5d
            if (r8 == 0) goto L7c
            com.android.server.pm.PackageManagerService r1 = r9.mPms     // Catch: java.lang.Exception -> L5d
            com.android.server.pm.PackageManagerService$IPackageManagerImpl r1 = r1.mIPackageManager     // Catch: java.lang.Exception -> L5d
            java.lang.String r2 = r11.getName()     // Catch: java.lang.Exception -> L5d
            int r4 = r11.getInstallFlags()     // Catch: java.lang.Exception -> L5d
            int r5 = r11.getInstallReason()     // Catch: java.lang.Exception -> L5d
            r6 = 0
            r3 = r0
            int r1 = r1.installExistingPackageAsUser(r2, r3, r4, r5, r6)     // Catch: java.lang.Exception -> L5d
            r11.setReturnCode(r1)     // Catch: java.lang.Exception -> L5d
            com.android.server.pm.PackageManagerService r1 = r9.mPms     // Catch: java.lang.Exception -> L5d
            r1.notifyInstallObserver(r11)     // Catch: java.lang.Exception -> L5d
            r1 = 1
            return r1
        L54:
            r3 = move-exception
            r1 = r8
            goto L58
        L57:
            r3 = move-exception
        L58:
            monitor-exit(r2)     // Catch: java.lang.Throwable -> L57
            com.android.server.pm.PackageManagerService.resetPriorityAfterLockedSection()     // Catch: java.lang.Exception -> L5d
            throw r3     // Catch: java.lang.Exception -> L5d
        L5d:
            r0 = move-exception
            java.lang.String r1 = "VivoPmsImpl"
            java.lang.StringBuilder r2 = new java.lang.StringBuilder
            r2.<init>()
            java.lang.String r3 = "installExitingPackage:"
            java.lang.StringBuilder r2 = r2.append(r3)
            java.lang.String r3 = r0.getMessage()
            java.lang.StringBuilder r2 = r2.append(r3)
            java.lang.String r2 = r2.toString()
            vivo.util.VSlog.e(r1, r2)
            goto L7d
        L7c:
        L7d:
            r0 = 0
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.pm.VivoPmsImpl.installExitingPackage(int, com.android.server.pm.InstallRequest):boolean");
    }

    /* JADX INFO: Thrown type has an unknown type hierarchy: com.android.server.pm.PrepareFailure */
    public void interruptInstallWebView(ParsedPackage parsedPackage) throws PrepareFailure {
        if (("com.google.android.webview".equals(parsedPackage.getPackageName()) || "com.google.android.gms".equals(parsedPackage.getPackageName())) && VMRuntime.getRuntime().is64Bit() && !"arm64-v8a".equals(AndroidPackageUtils.getRawPrimaryCpuAbi(parsedPackage)) && !"arm64-v8a".equals(AndroidPackageUtils.getRawSecondaryCpuAbi(parsedPackage))) {
            if (PackageManagerService.DEBUG_INSTALL) {
                VSlog.d(TAG, "install fail because of ABI incompatible");
            }
            throw new PrepareFailure(-16, "this apk is for " + AndroidPackageUtils.getRawPrimaryCpuAbi(parsedPackage) + ";it is incompatible!!");
        }
        if ("com.android.chrome".equals(parsedPackage.getPackageName()) && this.mIsOverseas && VMRuntime.getRuntime().is64Bit() && !"arm64-v8a".equals(AndroidPackageUtils.getRawPrimaryCpuAbi(parsedPackage)) && !"arm64-v8a".equals(AndroidPackageUtils.getRawSecondaryCpuAbi(parsedPackage))) {
            throw new PrepareFailure(-16, "this apk is for " + AndroidPackageUtils.getRawPrimaryCpuAbi(parsedPackage) + ";it is incompatible!!");
        }
    }

    public boolean isAllowSpecialPakcageSilentUninstallApk(int callingUid, String pkgName, int callingUserId) {
        int compResult = this.mPms.mIPackageManager.checkUidSignatures(callingUid, 1000);
        if (PackageManagerService.DEBUG) {
            VSlog.d(TAG, "callingUid " + callingUid + " want uninstall " + pkgName + " result " + compResult);
        }
        if (compResult == 0) {
            return true;
        }
        return false;
    }

    public void collectEmmCertificates(ParsedPackage pkg, Context context, boolean isSystemReady) throws Exception {
        this.mVivoPmsUtils.collectEmmCertificates(pkg, context, isSystemReady);
    }

    public boolean interceptPackageWhenScan(ParsedPackage packageToScan, InstallArgs args) {
        if (this.mCustomAppsHelper != null && args != null) {
            String packageName = packageToScan.getPackageName();
            if (this.mCustomAppsHelper != null && this.mCustomAppsHelper.interceptPackageInstall(packageName, args.mSigningDetails)) {
                callOnPackageInstalled(packageName, args.mInstallSource.mInstallerPackageName, args.mObserver, 0, -909, "INSTALL_FAILED_CONFLICTING_SYSTEM_APP_NAME");
                return true;
            }
            if (this.mCustomAppsHelper.interceptPackageInstallForAuthority(packageToScan, args.mSigningDetails)) {
                callOnPackageInstalled(packageName, args.mInstallSource.mInstallerPackageName, args.mObserver, 0, -910, "INSTALL_FAILED_CONFLICTING_SYSTEM_APP_PROVIDER");
                return true;
            }
        }
        return !VivoPmsUtils.isSupportCurrentPlatform(packageToScan, args != null ? args.mObserver : null);
    }

    public List<String> uninstallListForCountryCodeChanged(String countryCode) {
        boolean isDeviceProvisioned = Settings.Global.getInt(this.mContext.getContentResolver(), "device_provisioned", 0) == 1;
        if (!isDeviceProvisioned && this.mPms.mIPackageManager.checkUidSignatures(Binder.getCallingUid(), 1000) == 0) {
            String preinstalPath = SystemProperties.get("ro.preinstall.path", "");
            File countryDir = new File(preinstalPath, countryCode);
            if (!countryDir.exists() || !countryDir.isDirectory()) {
                VSlog.d(TAG, "area_code DEFAULT");
                countryDir = new File(preinstalPath, "DEFAULT");
            }
            if (countryDir.exists() && countryDir.isDirectory()) {
                coverChannel(countryDir, preinstalPath);
                return getUninstallList(countryDir);
            }
        }
        VSlog.d(TAG, "isDeviceProvisioned:" + isDeviceProvisioned);
        return null;
    }

    private void coverChannel(File countryDir, String preinstalPath) {
        try {
            VSlog.d(TAG, "coverChannel:" + countryDir);
            File preinstallDir = new File(preinstalPath);
            if (preinstallDir.isDirectory()) {
                for (File file : preinstallDir.listFiles()) {
                    if (!file.isDirectory()) {
                        file.delete();
                    }
                }
                for (File file2 : countryDir.listFiles()) {
                    File toFile = new File(preinstallDir, file2.getName());
                    FileUtils.copy(file2, toFile);
                    FileUtils.copyPermissions(file2, toFile);
                }
                VSlog.d(TAG, "coverChannel finish");
            }
        } catch (Exception e) {
            VSlog.e(TAG, e.getMessage());
            e.printStackTrace();
        }
    }

    private List<String> getUninstallList(File countryDir) throws Exception {
        ArrayList<String> uninstallList = new ArrayList<>();
        File uninstalFile = new File(countryDir, "uninstall.list");
        if (!uninstalFile.exists()) {
            return null;
        }
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(uninstalFile));
            while (true) {
                String pkgName = reader.readLine();
                if (pkgName == null) {
                    return uninstallList;
                }
                PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
                PackageManagerService.boostPriorityForLockedSection();
                synchronized (packageManagerTracedLock) {
                    try {
                        AndroidPackage pkg = (AndroidPackage) this.mPms.mPackages.get(pkgName);
                        if (pkg != null && isBuildInThirdAppPath(pkg.getPath())) {
                            uninstallList.add(pkgName);
                        }
                    } catch (Throwable th) {
                        PackageManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
                PackageManagerService.resetPriorityAfterLockedSection();
            }
        } catch (IOException e) {
            VSlog.e(TAG, "Failed to read uninstall.list", e);
            return null;
        } finally {
            VivoIoUtils.closeQuietly(reader);
        }
    }

    public PackageInfo getPackageInfo(String packageName, long flags, int userId) {
        PackageInfo info;
        if (this.mFakeSystemFlagList != null && packageName != null && this.mFakeSystemFlagList.contains(packageName) && packageName.equals(this.mPms.mIPackageManager.getNameForUid(Binder.getCallingUid())) && (info = this.mPms.snapshotComputer().getPackageInfoInternal(packageName, -1L, flags, Binder.getCallingUid(), userId)) != null) {
            ApplicationInfo applicationInfo = new ApplicationInfo(info.applicationInfo);
            applicationInfo.flags |= 1;
            info.applicationInfo = applicationInfo;
            return info;
        }
        return null;
    }

    public int getUidForInputMethodApp(String packageName) throws PackageManager.NameNotFoundException {
        try {
            int uid = this.mContext.getPackageManager().getPackageUid(packageName, ActivityManager.getCurrentUser());
            return uid;
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    public boolean isGamingAndDefintelyNotInstant(int uid) {
        return false;
    }

    private boolean isBbkHomeNotLaunched(int userId) {
        String bbkPkg = this.bbkLauncher.getPackageName();
        PackageSetting bbkHome = (PackageSetting) this.mPms.mSettings.mPackages.get(bbkPkg);
        if (bbkHome != null) {
            return bbkHome.getNotLaunched(userId);
        }
        return false;
    }

    public void initCountryForOperator() {
        this.mScanedOperator = SystemProperties.get(PERSIST_SCANED_OPERATOR, "");
        try {
            String[] operatorArray = this.mScanedOperator.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            String tempScanedOperator = "";
            if (!Arrays.asList(operatorArray).isEmpty()) {
                for (String operator : operatorArray) {
                    if (!tempScanedOperator.contains(operator)) {
                        tempScanedOperator = tempScanedOperator + VivoWmsFoldUiUtil.COMMA_SEPARATOR + operator;
                    }
                }
                if (!this.mScanedOperator.equals(tempScanedOperator)) {
                    this.mScanedOperator = tempScanedOperator;
                    SystemProperties.set(PERSIST_SCANED_OPERATOR, this.mScanedOperator);
                }
            }
            if ("yes".equals(SystemProperties.get("persist.vivo.scanedliquid", "")) && !this.mScanedOperator.contains("m1")) {
                this.mScanedOperator += ",m1";
            }
            if ("yes".equals(SystemProperties.get("persist.vivo.scanedmysingtel", "")) && !this.mScanedOperator.contains("Singtel")) {
                this.mScanedOperator += ",Singtel";
            }
            if ("yes".equals(SystemProperties.get("persist.vivo.scanedmyStarHub", "")) && !this.mScanedOperator.contains("StarHub")) {
                this.mScanedOperator += ",StarHub";
            }
            if (!this.mScanedOperator.equals(tempScanedOperator)) {
                SystemProperties.set(PERSIST_SCANED_OPERATOR, this.mScanedOperator);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "SystemProperties exception:" + e.getMessage());
        }
        this.mScanedOperatorArray = this.mScanedOperator.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        this.mCountryCode = getcountryCode();
        this.contryForImsiMap.put("SG", SINGAPOR_IMSI);
        this.contryForImsiMap.put("PSA", SINGAPOR_IMSI);
        this.contryForImsiMap.put("RU", RUSSIA_IMSI);
        ArrayList<String> apkListm1 = new ArrayList<>();
        apkListm1.add("/system/app/com.korvac.liquid");
        apkListm1.add("/system/app/sg.gov.mnd.OneService");
        apkListm1.add("/data/preload/com.korvac.liquid");
        apkListm1.add("/data/preload/sg.gov.mnd.OneService");
        this.allOperatorApkList.addAll(apkListm1);
        this.imsiForOperatorMap.put("52503", apkListm1);
        this.imsiForOperatorMap.put("52504", apkListm1);
        this.imsiForOperatorNameMap.put("52503", "m1");
        this.imsiForOperatorNameMap.put("52504", "m1");
        ArrayList<String> apkListSingtel = new ArrayList<>();
        apkListSingtel.add("/system/app/com.singtel.mysingtel");
        apkListSingtel.add("/data/vivo-apps/com.singtel.mysingtel");
        apkListSingtel.add("/data/preload/com.singtel.mysingtel");
        apkListSingtel.add("/data/preload/com.LogiaGroup.LogiaDeck");
        apkListSingtel.add("/system/priv-app/com.LogiaGroup.LogiaDeck");
        this.allOperatorApkList.addAll(apkListSingtel);
        this.imsiForOperatorMap.put("52501", apkListSingtel);
        this.imsiForOperatorMap.put("52502", apkListSingtel);
        this.imsiForOperatorNameMap.put("52501", "Singtel");
        this.imsiForOperatorNameMap.put("52502", "Singtel");
        ArrayList<String> apkListStarHub = new ArrayList<>();
        apkListStarHub.add("/data/vivo-apps/com.starhub.csselfhelp");
        apkListStarHub.add("/data/vivo-apps/com.starhub.itv");
        apkListStarHub.add("/data/vivo-apps/com.disney.disneyplus");
        apkListStarHub.add("/data/preload/com.starhub.csselfhelp");
        apkListStarHub.add("/data/preload/com.starhub.itv");
        apkListStarHub.add("/data/preload/com.disney.disneyplus");
        this.allOperatorApkList.addAll(apkListStarHub);
        this.imsiForOperatorMap.put("52505", apkListStarHub);
        this.imsiForOperatorNameMap.put("52505", "StarHub");
        ArrayList<String> apkListMTS = new ArrayList<>();
        apkListMTS.add("/data/vivo-apps/ru.mts.mtstv");
        apkListMTS.add("/data/vivo-apps/ru.mts.mtscashback");
        apkListMTS.add("/data/vivo-apps/ru.mts.mymts");
        apkListMTS.add("/data/preload/ru.mts.mtstv");
        apkListMTS.add("/data/preload/ru.mts.mtscashback");
        apkListMTS.add("/data/preload/ru.mts.mymts");
        apkListSingtel.add("/data/vivo-apps/com.singtel.play");
        apkListSingtel.add("/data/preload/com.singtel.play");
        apkListSingtel.add("/data/vivo-apps/com.singtel.hiaccount");
        apkListSingtel.add("/data/preload/com.singtel.hiaccount");
        apkListSingtel.add("/data/vivo-apps/com.singtel.miotvgo");
        apkListSingtel.add("/data/preload/com.singtel.miotvgo");
        apkListSingtel.add("/data/vivo-apps/com.SingTel.mWallet");
        apkListSingtel.add("/data/preload/com.SingTel.mWallet");
        this.allOperatorApkList.addAll(apkListMTS);
        this.imsiForOperatorMap.put("25001", apkListMTS);
        this.imsiForOperatorNameMap.put("25001", "MTS");
        if (!"".equals(this.mScanedOperator) && !Arrays.asList(this.mScanedOperatorArray).isEmpty()) {
            for (String scanedOperator : this.mScanedOperatorArray) {
                String scanedimsi = getKey(this.imsiForOperatorNameMap, scanedOperator);
                ArrayList<String> operatorApplist = this.imsiForOperatorMap.get(scanedimsi);
                if (operatorApplist != null && operatorApplist.size() > 0) {
                    this.mAllScanedOperatorApplist.addAll(operatorApplist);
                }
            }
        }
    }

    class SimStateReceiver extends BroadcastReceiver {
        SimStateReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            VSlog.i(VivoPmsImpl.TAG, "conditionalPkg onReceive intent:" + intent);
            if (intent == null) {
                return;
            }
            String state = intent.getStringExtra("ss");
            int slotId = intent.getIntExtra("phone", -1);
            if (slotId < 0 || slotId > 1 || state == null) {
                VSlog.w(VivoPmsImpl.TAG, "Invalid slot Id!");
                return;
            }
            if ("LOADED".equals(state)) {
                Message message = VivoPmsImpl.this.mVivoPmsImplHandler.obtainMessage(5);
                VivoPmsImpl.this.mVivoPmsImplHandler.sendMessageDelayed(message, 1000L);
            }
            String area = SystemProperties.get("persist.sys.vivo.product.cust", "");
            if ("PSA".equals(VivoPmsImpl.this.mCountryCode) && !TextUtils.isEmpty(area) && !VivoPmsImpl.this.contryForImsiMap.containsKey(area)) {
                VSlog.w(VivoPmsImpl.TAG, "ignore area :" + area);
                return;
            }
            Message msg = VivoPmsImpl.this.mVivoPmsImplHandler.obtainMessage(2);
            msg.obj = state;
            msg.arg1 = slotId;
            VivoPmsImpl.this.mVivoPmsImplHandler.sendMessageDelayed(msg, 1000L);
        }
    }

    private void registerReceivers() {
        if (!this.mIsOverseas) {
            VSlog.i(TAG, "Current country:" + this.mCountryCode + " do not need to regist SIM_STATE_CHANGED receivers");
            return;
        }
        IntentFilter simStateFilter = new IntentFilter();
        this.simStateReceiver = new SimStateReceiver();
        simStateFilter.addAction("android.intent.action.SIM_STATE_CHANGED");
        this.mContext.registerReceiver(this.simStateReceiver, simStateFilter, 2);
    }

    public String getcountryCode() {
        String countryCode = SystemProperties.get("ro.product.country.region", "unknown");
        if ("unknown".equals(countryCode)) {
            return SystemProperties.get("ro.product.customize.bbk", "unknown");
        }
        return countryCode;
    }

    public boolean interceptInsertSimScanAPK(File file) {
        String filePathString = file.getPath().toString();
        if (this.allOperatorApkList == null || !this.allOperatorApkList.contains(filePathString)) {
            return false;
        }
        if (!"".equals(this.mScanedOperator) && this.mAllScanedOperatorApplist != null && this.mAllScanedOperatorApplist.contains(filePathString)) {
            VSlog.i(TAG, "do not intercept:" + filePathString + " mAllScanedOperatorApplist:" + this.mAllScanedOperatorApplist);
            return false;
        }
        VSlog.i(TAG, "interceptInsertSimAPK:" + filePathString);
        return true;
    }

    private String getKey(Map<String, String> map, String value) {
        String key = "";
        for (Map.Entry<String, String> entry : map.entrySet()) {
            if (value.equals(entry.getValue())) {
                String key2 = entry.getKey();
                key = key2;
            }
        }
        return key;
    }

    public boolean isInstallRestriction(int sessionId, int userId, File apkFile) throws Resources.NotFoundException {
        if (this.mIsOverseas) {
            return false;
        }
        if (userId == -1) {
            userId = ActivityManager.getCurrentUser();
        }
        if (this.mVivoAppsRestriction == null || !this.mVivoAppsRestriction.isInstallRestriction(userId)) {
            return false;
        }
        this.mVivoAppsRestriction.notifyInstallBehavior(sessionId, apkFile, userId);
        return true;
    }

    public void setVivoUninstallRestrictionResult(String packageName, int userId, int result, String msg) {
        if (this.mIsOverseas || this.mVivoAppsRestriction == null) {
            return;
        }
        VSlog.d(TAG, "notifyDeleteObserver:" + packageName + VivoWmsFoldUiUtil.COMMA_SEPARATOR + userId + VivoWmsFoldUiUtil.COMMA_SEPARATOR + result + VivoWmsFoldUiUtil.COMMA_SEPARATOR + msg);
        this.mVivoAppsRestriction.notifyDeleteObserver(packageName, userId, result, msg);
    }

    /* JADX WARN: Removed duplicated region for block: B:67:0x012b A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void scanInstallOperatorApp(java.lang.String r20) {
        /*
            Method dump skipped, instructions count: 417
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.pm.VivoPmsImpl.scanInstallOperatorApp(java.lang.String):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: sendCommitBroadcast, reason: merged with bridge method [inline-methods] */
    public void lambda$scanInstallOperatorApp$19(String packageName) {
        PackageInstaller.SessionInfo info = new PackageInstaller.SessionInfo();
        info.installReason = 4;
        info.appPackageName = packageName;
        Intent launcherIntent = new Intent("android.content.pm.action.SESSION_COMMITTED").putExtra("android.content.pm.extra.SESSION", info).putExtra("android.intent.extra.USER", UserHandle.SYSTEM).setPackage("com.android.launcher3");
        this.mContext.sendBroadcastAsUser(launcherIntent, UserHandle.SYSTEM);
    }

    public boolean isNeedIntercept(String pkgName, int uid) {
        return RMPms.getInstance().isNeedIntercept(pkgName, uid);
    }

    public void updateBuiltInThirdApps() throws Exception {
        VivoPmsABUpgradeUtil.updateBuiltInThirdApps();
        initOperatorAppsUpdate();
        this.mVivoPmsUtils.checkVivoDialerInstalled();
        if (this.mIsOverseas) {
            PackageSetting ps = (PackageSetting) this.mPms.mSettings.mPackages.get("com.vivo.dialer");
            if (ps == null) {
                VSlog.w(TAG, "whitch out vivo.dialer.");
                addDeletedBuiltIn3PartAppInternal("com.vivo.dialer");
            }
        }
    }

    public void disableHotQuestionIfNeed(int userId) {
        try {
            PackageInfo pkg = this.mPms.mIPackageManager.getPackageInfo("com.vivo.feedback", 0L, userId);
            ApplicationInfo info = this.mPms.mIPackageManager.getApplicationInfo("com.vivo.feedback", 128L, userId);
            VSlog.i(TAG, "disableHotQuestionIfNeed,userId:" + userId + ",pkg=" + pkg);
            if (pkg != null && info != null && info.metaData != null && info.metaData.getBoolean("com.vivo.feedback.has_launcher", false)) {
                if (this.mPms.mIPackageManager.getPackageInfo("com.vivo.website", 0L, userId) != null) {
                    this.mPms.mIPackageManager.setComponentEnabledSetting(new ComponentName("com.vivo.website", "com.vivo.website.feedback.HotQuestionEntry"), 2, 1, userId, VivoPermissionUtils.OS_PKG);
                } else if (this.mPms.mIPackageManager.getPackageInfo("com.iqoo.website", 0L, userId) != null) {
                    this.mPms.mIPackageManager.setComponentEnabledSetting(new ComponentName("com.iqoo.website", "com.vivo.website.feedback.HotQuestionEntry"), 2, 1, userId, VivoPermissionUtils.OS_PKG);
                }
            } else if (this.mPms.mIPackageManager.getPackageInfo("com.vivo.website", 0L, userId) != null) {
                this.mPms.mIPackageManager.setComponentEnabledSetting(new ComponentName("com.vivo.website", "com.vivo.website.feedback.HotQuestionEntry"), 1, 1, userId, VivoPermissionUtils.OS_PKG);
            } else if (this.mPms.mIPackageManager.getPackageInfo("com.iqoo.website", 0L, userId) != null) {
                this.mPms.mIPackageManager.setComponentEnabledSetting(new ComponentName("com.iqoo.website", "com.vivo.website.feedback.HotQuestionEntry"), 1, 1, userId, VivoPermissionUtils.OS_PKG);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "setComponentEnabledSetting exp", e);
        }
    }

    public boolean isPlanA() {
        return RMPms.getInstance().isPlanA();
    }

    public boolean isDexoptFailLessThreshold(String pkgName) {
        return RMPms.getInstance().isDexoptFailLessThreshold(pkgName);
    }

    public void deleteDexoptFail(String pkgName) {
        RMPms.getInstance().deleteDexoptFail(pkgName);
    }

    public void gatherDexOptInformation(String pkgName, int compilerFilter, boolean result, long startTime, int startTemperature) {
        RMPms.getInstance().gatherDexOptInformation(pkgName, compilerFilter, result, startTime, startTemperature);
    }

    public boolean isLowPermanceDevice() {
        return RMPms.getInstance().isLowPermanceDevice();
    }

    public void recordLogControlFlags(AndroidPackage pkg) {
        if (pkg == null || !pkg.isDebuggable()) {
            return;
        }
        String uid = PROP_UID_DELIMITER + pkg.getUid();
        String value = SystemProperties.get(PROP_DEBUG_APP_UID, "");
        if (!TextUtils.isEmpty(value)) {
            String[] splitUids = value.split(PROP_UID_REGEX);
            int i = 0;
            while (true) {
                if (splitUids == null || i >= splitUids.length || i >= 2) {
                    break;
                }
                if (!TextUtils.isEmpty(splitUids[i])) {
                    if (uid.length() + splitUids[i].length() > 80) {
                        VSlog.w(TAG, "recordLogControlFlags skip begin pkg: " + splitUids[i]);
                        break;
                    }
                    uid = uid + PROP_UID_DELIMITER + splitUids[i];
                }
                i++;
            }
        }
        VSlog.i(TAG, "recordLogControlFlags pkg=" + pkg.getPackageName() + " uids=" + uid);
        SystemProperties.set(PROP_DEBUG_APP_UID, uid);
    }

    public void hideAppIconIfNeed(AndroidPackage pkg) {
        if (this.mCustomAppsHelper != null) {
            this.mCustomAppsHelper.hideAppIconIfNeedLP(pkg, false);
        }
    }

    public void addAppIcon(String packageName) {
        if (this.mCustomAppsHelper != null) {
            PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
            PackageManagerService.boostPriorityForLockedSection();
            synchronized (packageManagerTracedLock) {
                try {
                    this.mCustomAppsHelper.addAppIconLP(packageName);
                } catch (Throwable th) {
                    PackageManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            PackageManagerService.resetPriorityAfterLockedSection();
        }
    }

    public void hideAppIcon(String packageName) {
        if (this.mCustomAppsHelper != null) {
            PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
            PackageManagerService.boostPriorityForLockedSection();
            synchronized (packageManagerTracedLock) {
                try {
                    this.mCustomAppsHelper.hideAppIconLP(packageName);
                } catch (Throwable th) {
                    PackageManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            PackageManagerService.resetPriorityAfterLockedSection();
        }
    }

    public AndroidPackage scanPackageAbi(File scanFile, ApplicationInfo applicationInfo, long currentTime, UserHandle user) {
        AndroidPackage newPkg;
        int parserFlags;
        int scanFlags;
        try {
            try {
                VSlog.i("AppCrashRescue", "scanPackageAbi in pms.");
                this.mPms.mInstallPackageHelper.reScanFlag = true;
                if (applicationInfo.isSystemApp()) {
                    parserFlags = 0 | 17;
                    scanFlags = 70160;
                } else {
                    parserFlags = 0 | 1;
                    scanFlags = 4624;
                }
                if (applicationInfo.isPrivilegedApp()) {
                    scanFlags |= 131072;
                }
                newPkg = this.mPms.mInstallPackageHelper.initPackageTracedLI(scanFile, parserFlags, scanFlags);
            } catch (PackageManagerException e) {
                VSlog.i("AppCrashRescue", "catch ex in scanPackageAbi", e);
                newPkg = null;
            }
            this.mPms.mInstallPackageHelper.reScanFlag = false;
            AndroidPackage newPkg2 = newPkg;
            if (newPkg2 == null) {
                return null;
            }
            try {
                this.mPms.mInjector.getSharedLibrariesImpl().updateSharedLibraries(newPkg2, this.mPms.mSettings.getPackageLPr(newPkg2.getPackageName()), (AndroidPackage) null, (PackageSetting) null, Collections.unmodifiableMap(this.mPms.mPackages));
            } catch (PackageManagerException e2) {
                VSlog.e(TAG, "updateAllSharedLibrariesLPw failed: " + e2.getMessage());
            }
            this.mPms.mAppDataHelper.prepareAppDataAfterInstallLIF(newPkg2);
            synchronized (this.mPms.mPackages) {
                this.mPermissionManager.onPackageInstalled(newPkg2, applicationInfo.uid, PermissionManagerServiceInternal.PackageInstalledParams.DEFAULT, -1);
                this.mPms.mSettings.writeLPr(this.mPms.snapshotComputer(), false);
            }
            return newPkg2;
        } catch (Throwable th) {
            this.mPms.mInstallPackageHelper.reScanFlag = false;
            throw th;
        }
    }

    public void forceDeleteOatFile(String pkgName) {
        this.mPms.deleteOatArtifactsOfPackage(this.mPms.snapshotComputer(), pkgName);
        VSlog.i("AppCrashRescue", "forceDeleteOatFile in PKMS");
    }

    public int reinstallOriginApk(ArrayList<String> path) {
        return new VivoPackageInstallerUtils(this.mPms).runInstallOneApkWithResult(path);
    }

    public void onApplicationDataCleared(String packageName) {
        AppCrashRescueUtil util = AppCrashRescueUtil.getInstance();
        if (util != null) {
            util.onPackageStatusChanged(packageName, true);
        }
    }

    public boolean isPlayingGame() {
        return false;
    }

    public void reportCompileAppInfo(String packagename, boolean issystemapp, String filter, int source, int failreason) {
        QoSInjectorImpl.getInstance().reportCompileAppInfo(packagename, issystemapp, filter, source, failreason);
    }

    public void notifyStartCompileScene(boolean isBootCompleted) {
        QoSInjectorImpl.getInstance().notifyStartCompileScene(isBootCompleted);
    }

    public void dump(PrintWriter pw, String[] args, int opti) {
        QoSInjectorImpl.getInstance().dump(null, pw, args);
    }

    public void reportDexOptEnd(boolean done, int dexoptScene, boolean isForPrimaryDex, int numAll, int numDexOpt, int abortReason, int bbl, int ebl, int bbt, int ebt) {
        QoSInjectorImpl.getInstance().reportDexOptEnd(done, dexoptScene, isForPrimaryDex, numAll, numDexOpt, abortReason, bbl, ebl, bbt, ebt);
    }

    public boolean prepareAppArtppProfiles(AndroidPackage pkg) {
        return VivoArtKeeperService.prepareAppArtppProfiles(pkg);
    }

    public boolean prepareAppArtppDexMetadata(AndroidPackage pkg) {
        return VivoArtKeeperService.prepareAppArtppDexMetadata(pkg);
    }

    public boolean removeUsableDexMetadata(String packageName) {
        return VivoArtKeeperService.removeUsableDexMetadata(packageName);
    }

    public void writeProfile(Context context, AndroidPackage pkg) throws ExecutionException, InterruptedException, TimeoutException {
        ProfileInstallerService.writeProfile(context, pkg);
    }

    public int appUpdateReuseProfile(String packageName, String oldCodePath, String refProfilePath, String newCodePath, String newDmPath, boolean notUserInstall, IVspService service, PackageSetting oldPackageSetting, String codePath) {
        int temperature;
        int vsprFailReason;
        boolean notUserInstall2;
        int temperature2;
        int vsprFailReason2;
        int temperature3 = FtDeviceInfo.getBoardTempure();
        boolean refProfilePathExists = new File(refProfilePath).exists();
        new File(newDmPath).exists();
        boolean newProfilePathExists = new File(codePath + "/base.apk.prof").exists();
        boolean refProfileLengthExceed = false;
        boolean refProfileRealExists = false;
        boolean IS_DEBUG = SystemProperties.getBoolean("persist.VspService.debug", false);
        if (!refProfilePathExists) {
            temperature = temperature3;
            vsprFailReason = 0;
        } else {
            vsprFailReason = 0;
            long refProfileSize = new File(refProfilePath).length();
            if (refProfileSize > 0) {
                refProfileRealExists = true;
                if (refProfileSize > 200000) {
                    refProfileLengthExceed = true;
                }
            }
            temperature = temperature3;
            VSlog.i(TAG, "VspService " + packageName + " Pre-check begain! version 3.0");
            VSlog.i(TAG, "VspService refProfileSize = " + refProfileSize + " bytes ");
        }
        if (!IS_DEBUG) {
            notUserInstall2 = notUserInstall;
            temperature2 = temperature;
        } else {
            VSlog.w(TAG, "VspService Debug Mode");
            temperature2 = 30;
            notUserInstall2 = true;
        }
        if (!notUserInstall2) {
            vsprFailReason2 = 70;
            VSlog.w(TAG, "VspService canceled because is not updating silently from appstore");
        } else if (temperature2 > 40) {
            vsprFailReason2 = 10;
            VSlog.w(TAG, "VspService canceled because device is too hot,temperature = " + temperature2);
        } else if (!refProfileRealExists) {
            vsprFailReason2 = 40;
            VSlog.w(TAG, "VspService canceled because refProfile is null");
        } else if (!refProfileLengthExceed) {
            VSlog.i(TAG, "VspService " + packageName + "  Pre-check completed! version 3.0");
            try {
                service.createInvariantProfile(oldCodePath, newCodePath, packageName, refProfilePath);
                boolean zExists = new File(codePath + "/base.apk.prof").exists();
                newProfilePathExists = zExists;
                if (zExists) {
                    vsprFailReason2 = 100;
                } else {
                    vsprFailReason2 = 60;
                }
            } catch (RemoteException e) {
                VSlog.e(TAG, "VspService createInvariantProfile failed ");
                e.printStackTrace();
                vsprFailReason2 = vsprFailReason;
            }
        } else {
            vsprFailReason2 = 50;
            VSlog.w(TAG, "VspService canceled because refProfileSize is exceed");
        }
        VSlog.i(TAG, "VspService newProfilePathExists = " + newProfilePathExists);
        return vsprFailReason2;
    }

    public void reportAppNeedDexOpt(String pkgname, boolean isPrior) {
        QoSInjectorImpl.getInstance().reportAppNeedDexOpt(pkgname, isPrior);
        VSlog.i(TAG, "VspService  VivoPmsImpl " + pkgname);
    }

    public boolean isApp32Compatible(String pkgName) {
        return SystemProperties.getBoolean("persist.vivo.hbt_whitelist_off", false) || this.mApp32CompatibleHelper == null || this.mApp32CompatibleHelper.checkPackageName(pkgName);
    }

    public boolean pkgInInstallDexoptWhiteList(String packageName) {
        return VivoArtKeeperService.pkgInInstallDexoptWhiteList(packageName);
    }

    public void reportAppNotCompiled(String packageName) {
        QoSInjectorImpl.getInstance().reportAppNotCompiled(packageName);
    }

    public void checkInstall(PackageSetting newPkgSetting, PackageSetting oldPkgSetting) {
        OdsZygoteSecondary.getInstance().checkInstall(newPkgSetting, oldPkgSetting);
    }

    public void checkUninstall(PackageSetting pkgSetting) {
        OdsZygoteSecondary.getInstance().checkUninstall(pkgSetting);
    }

    public void updateZygoteSecondary() {
        OdsZygoteSecondary.getInstance().updateZygoteSecondary();
    }

    public void checkAndRestoreCoreApps(Context context, Settings settings) {
        VivoCoreAppsGuard.checkAndRestoreCoreApps(context, settings);
    }
}
