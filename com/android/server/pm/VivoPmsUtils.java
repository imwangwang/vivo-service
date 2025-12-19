package com.android.server.pm;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.IntentSender;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.IPackageInstallObserver2;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.Signature;
import android.content.pm.SigningDetails;
import android.content.res.AssetManager;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.database.Cursor;
import android.hardware.graphics.common.V1_0.BufferUsage;
import android.net.Uri;
import android.net.wifi.ScanResult;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.FileUtils;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.util.Base64;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import android.util.LogPrinter;
import android.util.jar.StrictJarFile;
import android.view.accessibility.AccessibilityManager;
import android.widget.Toast;
import com.android.internal.content.NativeLibraryHelper;
import com.android.internal.pm.parsing.pkg.ParsedPackage;
import com.android.internal.util.ArrayUtils;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.notification.VivoSuperXNotificationManager;
import com.android.server.pm.parsing.pkg.AndroidPackageUtils;
import com.android.server.pm.permission.VivoPermissionImpl;
import com.android.server.pm.pkg.AndroidPackage;
import com.android.server.policy.VivoPolicyConstant;
import com.android.server.wm.VivoDragDropReport;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.dmgen.Dmgen;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.qos.scene.SceneConstants;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.services.vboost.VBoostConstants;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.SignatureException;
import java.security.cert.Certificate;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlPullParserFactory;
import vendor.vivoservices.x.com.google.common.base.Ascii;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;
import vivo.util.VSlog;
import vivo.util.XSpaceUserUtils;

/* loaded from: classes.dex */
final class VivoPmsUtils {
    private static boolean ADB_SHELL_SIMULATE_PROP = false;
    private static final int AFTER_BOOT_REFRESH_INTERVAL = 5000;
    private static final ArrayList<String> ALL_USER_INSTALLED;
    public static final String ANDROID_MANIFEST_FILENAME = "AndroidManifest.xml";
    private static final String BEFORE = "-";
    private static final String BIT32 = "32";
    private static final String BIT64 = "64";
    private static final String BLACKLIST_FILE_PATH = "/oem/blackapp.list";
    private static final String CONFIG_MODULE_NAME_ADB_SILENT_INSTALL = "adbSilentInstallConfig";
    private static final String CONFIG_MODULE_NAME_BASE_APK = "sys_base_apk_list";
    private static final String CONFIG_MODULE_NAME_COMMON_CONFIG = "pkmsCommonConfig";
    private static final String CONFIG_UPDATE_ACTION_ADB_SILENT_INSTALL = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_adbSilentInstallConfig";
    private static final String CONFIG_UPDATE_ACTION_BASE_APK = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_sys_base_apk_list";
    private static final String CONFIG_UPDATE_ACTION_COMMON_CONFIG = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_pkmsCommonConfig";
    private static final String CONFIG_URI = "content://com.vivo.abe.unifiedconfig.provider/configs";
    private static final String CONFIG_VERSION_BASE_APK_LIST = "1.0";
    private static final String CONFIG_VERSION_DEFAULT = "1.0";
    private static final String CT_EMM_CERT_TAG = "EmmCert";
    private static final boolean DEBUG_SYS_APP_DEL = true;
    private static int DEFAULT_MAX_RECORD_COUNT = 0;
    private static final int DELAY_INTERVAL = 1000;
    private static final String DEVICE_BOOT_INFO = "/data/bbkcore/framework_pkms/deviceBootInfo.xml";
    private static final String DEVICE_VERSION;
    private static final String EXCEPT = "!";
    private static final boolean FEATURE_FOR_NET;
    private static final long FORBID_BRUSH_TOOLS_OVERTIME = 1296000;
    private static final long FORBID_DESKTOP_APP_OVERTIME = 604800;
    private static final String FUNTOUCH = "Funtouch";
    public static final HashSet<String> GMS_SHA1_SIGNATURE;
    private static final String INSTALL_APK_INFO_PATH = "/data/bbkcore/framework_pkms/installApkInfo.xml";
    private static final String INSTALL_APK_SEQ_NUM_PATH = "/data/bbkcore/framework_pkms/installApkSeqNum.xml";
    static ArrayList<String> INTERCEPT_SHELL_PERMISSION_LIST = null;
    private static final String LAST = "+";
    private static final String METAINF_EMMCER = "META-INF/VIVOEMM.CER";
    private static final String METAINF_MANIFEST = "META-INF/MANIFEST.MF";
    private static final String META_DATA_NOT_ADB_UNINSTALL = "vivo.uninstall.compatibility.not_adbUninstall";
    private static final String META_DATA_SUPPORT_ABI = "vivo.install.compatibility.abi";
    private static final String META_DATA_SUPPORT_ANDROID_VERSION = "vivo.install.compatibility.android_version";
    private static final String META_DATA_SUPPORT_DEVICETYPE = "vivo.install.compatibility.deviceType";
    private static final String META_DATA_SUPPORT_DYN = "vivo.install.compatibility.dyn";
    private static final String META_DATA_SUPPORT_NOT_INSTALL = "vivo.install.compatibility.not_install";
    private static final String META_DATA_SUPPORT_OS_NAME = "vivo.install.compatibility.os_name";
    private static final String META_DATA_SUPPORT_OVERSEAS = "vivo.install.compatibility.overseas";
    private static final String META_DATA_SUPPORT_REGION = "vivo.install.compatibility.region";
    private static final String META_DATA_SUPPORT_ROM_VERSION = "vivo.install.compatibility.%s.rom_version";
    private static final String META_DATA_SUPPORT_SERIES = "vivo.install.compatibility.series";
    private static final int MSG_CHECK_DEVICE_IS_BATCH_INSTALL_APK = 3000;
    private static final int MSG_DELAY_INIT_DEVICE_CODE = 2002;
    private static final int MSG_INIT_CONFIG = 1000;
    private static final int MSG_INIT_SEQ_NUM_FROM_LOCAL_FILE = 3001;
    private static final int MSG_REFRESH_BASE_APK_LIST_CONFIG = 1003;
    private static final int MSG_VCD_APK_INSTALL_LOG = 2000;
    private static final int MSG_VCD_APK_UN_INSTALL_LOG = 2001;
    private static final String NOT_INSTALL = "1";
    private static final String NOT_OVERSEAS = "0";
    private static final String OP_ENTRY;
    private static final String OVERSEAS = "1";
    static final int PERMISSION_PRE_CHECK_ALLOW = 0;
    static final int PERMISSION_PRE_CHECK_NOT_ALLOW = -100;
    private static final String PUBLIC_KEY = "/system/etc/emm/emm_publickey.pem";
    private static final int RETRY_INTERVAL = 180000;
    private static final String SPLIT_FLAG = "\\|";
    protected static final String TAG = "VivoPKMSUtils";
    private static final String UN_INSTALL_APK_INFO_PATH = "/data/bbkcore/framework_pkms/unInstallApkInfo.xml";
    private static final String UN_INSTALL_APK_SEQ_NUM_PATH = "/data/bbkcore/framework_pkms/unInstallApkSeqNum.xml";
    private static final String UPDATE_APK_INFO_PATH = "/data/bbkcore/framework_pkms/updateApkInfo.xml";
    private static final String UPDATE_APK_SEQ_NUM_PATH = "/data/bbkcore/framework_pkms/updateApkSeqNum.xml";
    private static final long VCD_INFO_FILE_TOTAL_SIZE = 5242880;
    private static boolean VCD_INFO_TO_LOCAL_OPEN = false;
    private static final String VOS = "vos";
    private static byte[] base64DecodeChars;
    private static char[] base64EncodeChars;
    private static AdbVerifyConfig mAdbUninstallVerifyConfig;
    private static final String mCurrentDyn;
    private static final String mCurrentOsName;
    private static final String mCurrentRegion;
    private static final float mCurrentRomVersion;
    private static final boolean mIsBIT64Platform;
    private static final String mSeries;
    private final int CONTROL_OFF;
    private final int CONTROL_ON;
    private boolean DEBUG_FOR_ALL;
    private boolean DEBUG_PERMISSION;
    private boolean DEBUG_PREFERRED = PackageManagerService.DEBUG_PREFERRED;
    private final String INSTALL_BROADCAST_CONTROL;
    public ArrayList<EmmPackage> emmPackageCacheList;
    boolean isTablet;
    private ArrayList<String> mAdbUninstallBlackList;
    private ArrayList<String> mAppFilterPermissionList;
    ArrayList<String> mBuiltIn3PartApkNameList;
    private ArrayList<String> mBuiltIn3PartAppPathList;
    private Context mContext;
    private String mDD;
    private String mDeviceI;
    private long mForbidBrushToolsOverTime;
    private HashMap<String, ForbidDeskTopAppInfo> mForbidDesktopAppBlackMap;
    private long mForbidDestTopAppOverTime;
    private Object mForbidObject;
    private ArrayList<String> mForbidUsbBrushAppBlackList;
    private ArrayList<String> mForbidUsbBrushAppSignatureList;
    private String mForbidUsbBrushAppWarningToast;
    private boolean mIFeatureOpen;
    private ArrayList<String> mIdleOptimizePackageList;
    private int mInstallApkSequenceNumber;
    private ArrayList<String> mInstallBlackList;
    private int mInstallBroadcastControl;
    private boolean mIsForbidBrushInstallShowToast;
    private boolean mIsForbidDesktopAppInstallByBlackMap;
    private boolean mIsForbidUsbBrushAppInstallByBlackList;
    private boolean mIsForbidUsbBrushAppInstallBySignature;
    private boolean mIsMonkeyTest;
    private boolean mIsSettingAllowAdbSimulateInput;
    private Object mLock;
    private Object mLogInfoLocalLock;
    ArrayList<String> mMemoryBlackAppList;
    private final PackageManagerService mPKMService;
    private HandlerThread mPkmsUtilsHThread;
    public PkmsUtilsHandler mPkmsUtilsHandler;
    private ArrayList<String> mSpecialIList;
    private int mUnInstallApkSequenceNumber;
    private int mUpdateApkSequenceNumber;
    private ArrayList<VivoBlacklistApps> mVivoBlackAppList;
    VivoConfigReceiver mVivoConfigReceiver;
    private ArrayList<String> mVivoDialerInstalledList;
    private String[] mVivoDialers;
    VivoLogReceiver mVivoLogReceiver;
    VivoPmsDatabaseUtils mVivoPmsDatabaseUtils;
    String serialNumber;
    public static boolean DEBUG = PackageManagerService.DEBUG;
    protected static boolean DEBUG_FOR_FB_APL = PackageManagerService.DEBUG_FOR_FB_APL;
    private static final boolean mIsOverseas = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    static boolean mDeviceBootComplete = false;
    static final String[] CTS_APPS = {"com.drawelements.deqp", "com.replica.replicaisland", "android.abioverride.app", "foo.bar.baz", "android.admin.app", "android.alarmclock.service", "android.server.wm.alertwindowservice", "android.app.stubs", "com.android.app2", "android.app.usage.app", "android.app.usage.apptoo", "android.assist.testapp", "android.assist.service", "com.android.test.cantsavestate1", "com.android.test.cantsavestate2", "com.android.appsecurity.b71360999", "com.example.helloworld", "android.cpptools.app", "android.server.wm.alertwindowapp", "android.server.wm.alertwindowappsdk25", "android.server.am.debuggable", "android.server.am.deprecatedsdk", "android.server.am.displaysize", "com.android.compatibility.common.deviceinfo", "android.os.app", "android.server.am.prerelease", "android.server.am", "android.server.am.app27", "android.server.am.second", "android.server.am.third", "android.taskswitching.appa", "android.taskswitching.appb", "android.server.am.translucentapp", "android.server.am.translucentapp26", "android.server.wm.dndsourceapp", "android.server.wm.dndtargetapp", "android.server.wm.dndtargetappsdk23", "com.android.dynamiclinker", "android.externalservice.service", "android.rootlessgpudebug.DEBUG.app", "android.rootlessgpudebug.LAYERS.app", "android.rootlessgpudebug.RELEASE.app", "android.harmfulappwarning.sampleapp", "android.harmfulappwarning.testapp", "android.os.procfs", "test.instant.cookie", "android.backup.kvapp", "android.leanbackjank.app", "libcore.java.util.collectiontests", "android.libcore.runner", "android.media.app.media_session_test_helper", "android.nativemedia.aaudio", "android.perfetto.producer", "android.sample.app", "com.android.simpleperf", "org.skia.skqp", "android.os.lib.consumer1", "android.os.lib.consumer2", "android.os.lib.consumer3", "android.os.lib.provider", "android.os.lib.provider.recursive", "android.os.lib.consumer", "android.test.app", "com.android.gputest", "android.theme.app", "android.trustedvoice.app", "android.voiceinteraction.testapp", "android.voiceinteraction.service", "android.voicesettings.service", "android.backup.app", "android.accessibilityservice.delegate", "android.tests.devicesetup", "android.core.tests.runner", "android.core.vm-tests-tf", "android.accounts.test.shared", "com.android.ndkaudio", "android.server.wm.app", "android.server.wm.app27", "android.server.wm.second", "android.server.wm.third", "android.server.wm.deprecatedsdk", "android.server.wm.displaysize", "android.server.wm.prerelease", "android.server.wm.profileable", "android.server.wm.translucentapp", "android.server.wm.translucentapp26", "android.jdwptunnel.sampleapp", "com.android.angleIntegrationTest.driverTest", "com.android.angleIntegrationTest.driverTestSecondary", "com.android.app1", "com.android.app3", "com.android.tests.atomicinstall", "android.server.wm.backgroundactivity.appa", "android.server.wm.backgroundactivity.appb", "android.rootlessgpudebug.GLES_LAYERS.app", "android.os.powermanagertests", "android.backup.permission", "android.backup.permission22", "com.android.simpleperf.debuggable", "com.android.simpleperf.profileable", "android.testharness.app", "android.wifibroadcasts.app", "com.android.test.notificationdelegator", "com.android.tests.stagedinstall", "com.android.nn.benchmark.vts.v1_2", "com.android.test.storagedelegator", "com.android.tests.codepath.app", "android.appenumeration.editor.activity", "android.appenumeration.filters", "android.appenumeration.forcequeryable", "android.appenumeration.noapi", "android.appenumeration.queries.activity.action", "android.appenumeration.queries.nothing", "android.appenumeration.queries.nothing.haspermission", "android.appenumeration.queries.nothing.hasprovider", "android.appenumeration.queries.nothing.q", "android.appenumeration.queries.pkg", "android.appenumeration.queries.provider.action", "android.appenumeration.queries.provider.authority", "android.appenumeration.queries.service.action", "android.appenumeration.queries.activity.action.unexported", "android.appenumeration.queries.provider.action.unexported", "android.appenumeration.queries.provider.authority.unexported", "android.appenumeration.queries.service.action.unexported", "android.appenumeration.share.activity", "android.appenumeration.queries.nothing.shareduid", "android.appenumeration.noapi.shareduid", "android.appenumeration.web.activity", "android.appenumeration.queries.wildcard.action", "android.appenumeration.queries.wildcard.browsable", "android.appenumeration.queries.wildcard.editor", "android.appenumeration.queries.wildcard.share", "android.appenumeration.queries.wildcard.web", "com.android.bionic_app", "android.server.wm.shareuid.a", "android.server.wm.shareuid.b", "android.dynamicmime.helper", "android.dynamicmime.preferred", "android.dynamicmime.testapp", "android.dynamicmime.update", "android.rootlessgpudebug.INJECT.app", "android.graphics.gpuprofiling.app", "android.os.inattentivesleeptests", "android.matchflags.app.shared", "android.matchflags.app.uniqueandshared", "com.android.tests.securefrpinstall", "com.android.suspendapps.suspendtestapp", "com.android.suspendapps.suspendtestapp2", "com.android.suspendapps.testdeviceadmin", "android.server.wm.jetpack", "android.hdmicec.app", "android.incrementalinstall.incrementaltestapp", "android.incrementalinstall.inrementaltestappvalidation", "com.google.android.dialer.helper", "com.google.android.suspendapps.suspendtestapp2", "com.google.android.suspendapps.testdeviceadmin", "com.google.android.assist.voiceinteraction", "com.google.android.pseudolauncheractivity", "simpleperf.demo.java_api", "simpleperf.demo.cpp_api", "com.example.android.displayingbitmaps", "com.example.android.displayingbitmaps.test", "com.google.sample.tunnel", "com.android.simpleperf.profileable", "com.example.android.displayingbitmaps.tests", "com.google.android.assist.voiceinteraction", "com.google.android.dialer.helper", "com.google.android.suspendapps.suspendtestapp2", "com.google.android.pseudolauncheractivity", "com.google.android.appvisibility.testapp", "com.android.RemoteDPC", "android.compat.sjp.app", "com.android.tests.providers.appsetidsdk", "com.android.tests.providers.adidsdk", "com.android.tests.providers.sdkfledge", "com.android.emptysdkprovider", "com.android.tests.providers.sdkmeasurement", "com.android.tests.providers.sdk1", "com.example.hellosufficient", "com.google.wireless.android.media.videoquality.app", "com.google.android.mobly.snippet.uiautomator", "com.android.microdroid.test", "com.android.bedstead.testapp.AccountManagementApp", "com.android.microdroid.vmshare_app", "com.android.socketsdkprovider", "com.android.microdroid.test_no_internet_perm", "com.android.property_sdkprovider_classname_not_present_1", "com.android.microdroid.test_no_perm", "android.packageinstaller.sufficientverifierreject", "com.google.android.projection.gearhead"};
    static final String[] GTS_APPS = {"com.google.android.ar.svc", "com.android.compatibility.common.deviceinfo", "android.largeapk.app", "com.android.notification.functional", "com.android.systemmetrics.functional", "android.app.usage.app", "com.google.android.suspendapps.permission.gts", "com.google.android.suspendapps.suspendtestapp", "com.appspot.safebrowsingtest.test1", "com.google.android.app.stubs", "com.google.android.app1", "com.google.android.app2", "com.google.android.app3", "com.google.android.assist.app1", "com.google.android.assist.app2", "com.android.preconditions.gts", "com.google.android.suspendapps.gts", "android.tradefed.contentprovider", "com.google.android.suspendapps.emptydeviceadmin", "com.android.bedstead.remotedpc.dpc", "androidx.test.services"};
    static final String[] TF_APPS = {"com.android.tradefed.testapp", "com.android.tradefed.uitestapp", "com.android.tradefed.utils.wifi", "com.android.tradefed.utils", "android.accessibilityservice.delegate", "android.tests.devicesetup", "android.core.tests.runner", "android.core.vm-tests-tf", "android.accounts.test.shared", "com.android.ndkaudio", "com.example.com.gmsconfig", "io.appium.unlock"};
    static final String[] ARCORE_APPS = {"com.google.tango.cameratests", "com.google.ar.infrastructure.recorderapp", "com.google.tango.cameraimagequality", "com.google.tango.imucalibration", "com.google.tango.utility.rollingshutter", "com.google.tango.factorycal", "com.google.atap.tangohal.recorder"};
    static final String[] VIVO_APPS = {"com.vivo.otatool"};
    static final String[] CANNOT_UNINSTALL_APPS = {"com.android.mms", "com.bbk.account"};
    static final String[] REMOVE_APPS_FOR_CLONE_USER = {QoSConfigConstants.TAG_ANDROID_MEDIA_MODULE_OVERSEAR, QoSConfigConstants.TAG_ANDROID_MEDIA_MODULE, "com.android.providers.media", "com.google.android.packageinstaller", "com.android.packageinstaller"};
    private static final List<String> REPAIR_APPS_FOR_CLONE_USER = new ArrayList();

    static {
        boolean z = false;
        if (mIsOverseas) {
            REPAIR_APPS_FOR_CLONE_USER.add("com.google.android.permissioncontroller");
            REPAIR_APPS_FOR_CLONE_USER.add("com.google.android.gms");
        }
        REPAIR_APPS_FOR_CLONE_USER.add("com.android.permissioncontroller");
        ALL_USER_INSTALLED = new ArrayList<>();
        if (mIsOverseas) {
            ALL_USER_INSTALLED.add("com.google.android.permissioncontroller");
        } else {
            ALL_USER_INSTALLED.add("com.android.permissioncontroller");
        }
        ALL_USER_INSTALLED.add("com.google.android.webview");
        INTERCEPT_SHELL_PERMISSION_LIST = new ArrayList<>();
        ADB_SHELL_SIMULATE_PROP = SystemProperties.getBoolean("persist.adb.simulate.input", false);
        OP_ENTRY = SystemProperties.get("ro.vivo.op.entry", LcmProperty.DEFAULT_SYS_LOG_CTRL);
        FEATURE_FOR_NET = "yes".equals(SystemProperties.get("ro.vivo.net.entry", LcmProperty.DEFAULT_SYS_LOG_CTRL));
        INTERCEPT_SHELL_PERMISSION_LIST.add("android.permission.INJECT_EVENTS");
        INTERCEPT_SHELL_PERMISSION_LIST.add("android.permission.WRITE_SECURE_SETTINGS");
        VCD_INFO_TO_LOCAL_OPEN = true;
        DEFAULT_MAX_RECORD_COUNT = 1000;
        DEVICE_VERSION = SystemProperties.get(LcmProperty.VIVO_PRODUCT_VERSION, "unknow");
        mAdbUninstallVerifyConfig = new AdbVerifyConfig(true, FORBID_BRUSH_TOOLS_OVERTIME, 1);
        GMS_SHA1_SIGNATURE = new HashSet<>();
        GMS_SHA1_SIGNATURE.add("61:ED:37:7E:85:D3:86:A8:DF:EE:6B:86:4B:D8:5B:0B:FA:A5:AF:81:");
        GMS_SHA1_SIGNATURE.add("38:91:8A:45:3D:07:19:93:54:F8:B1:9A:F0:5E:C6:56:2C:ED:57:88:");
        GMS_SHA1_SIGNATURE.add("3B:8E:AA:F3:2B:13:A2:5A:01:13:27:3D:D9:B1:7B:D3:29:A7:D1:94:");
        GMS_SHA1_SIGNATURE.add("60:D8:F9:F4:71:82:0D:2D:58:93:7D:65:9C:0A:17:7F:01:FE:46:14:");
        GMS_SHA1_SIGNATURE.add("27:19:6E:38:6B:87:5E:76:AD:F7:00:E7:EA:84:E4:C6:EE:E3:3D:FA:");
        GMS_SHA1_SIGNATURE.add("58:E1:C4:13:3F:74:41:EC:3D:2C:27:02:70:A1:48:02:DA:47:BA:0E:");
        GMS_SHA1_SIGNATURE.add("D6:A0:60:39:C0:21:31:21:C6:31:BA:E6:19:F6:74:00:5F:29:D6:38:");
        GMS_SHA1_SIGNATURE.add("DF:E6:EE:1C:7C:C3:9D:70:D1:20:12:90:14:75:C8:7E:8A:46:6D:F9:");
        GMS_SHA1_SIGNATURE.add("A5:D4:EC:C0:6C:48:9C:AF:49:A6:62:CF:7B:E7:7B:E1:DE:D0:95:70:");
        GMS_SHA1_SIGNATURE.add("31:73:4F:D3:A6:04:D2:1A:2B:6C:BF:C8:BF:48:C9:FA:18:F2:7F:43:");
        GMS_SHA1_SIGNATURE.add("94:DC:45:99:5A:48:16:22:E1:B6:A8:D3:1A:7F:AA:16:E1:46:14:CE:");
        GMS_SHA1_SIGNATURE.add("20:A1:A0:9C:B0:0D:7D:F5:26:7E:C0:65:3C:EF:EE:F5:D3:41:3E:D8:");
        GMS_SHA1_SIGNATURE.add("8B:DF:54:13:4F:1E:2D:11:E7:C7:93:23:83:69:48:B1:7F:1F:2E:3B:");
        GMS_SHA1_SIGNATURE.add("6E:A0:51:F2:74:4D:70:93:13:3B:96:72:80:29:5B:A3:90:CD:9F:CE:");
        GMS_SHA1_SIGNATURE.add("9B:42:4C:2D:27:AD:51:A4:2A:33:7E:0B:B6:99:1C:76:EC:A4:44:61:");
        GMS_SHA1_SIGNATURE.add("5B:DC:B7:4A:71:46:3A:77:B1:CC:A6:B5:DD:73:73:33:67:EA:F3:F1:");
        GMS_SHA1_SIGNATURE.add("0A:C5:AB:2D:28:F9:BF:41:F4:89:8C:EF:00:3F:07:15:81:BE:69:C2:");
        GMS_SHA1_SIGNATURE.add("1F:38:7C:B2:5E:00:69:EF:CA:49:0A:DE:28:C0:60:E0:9D:37:DD:45:");
        GMS_SHA1_SIGNATURE.add("2D:5F:89:6E:35:90:0D:1C:44:45:2D:99:99:BB:B4:16:46:E2:EA:2C:");
        GMS_SHA1_SIGNATURE.add("4A:29:6F:25:28:41:C1:26:E8:26:61:22:86:33:93:E1:A1:07:60:0D:");
        GMS_SHA1_SIGNATURE.add("95:7D:8B:CA:48:A3:E9:A4:56:D3:A1:AE:FE:27:93:74:5A:9A:B9:01:");
        GMS_SHA1_SIGNATURE.add("29:27:27:21:17:82:74:50:F3:CF:BF:31:5B:AB:3A:E3:FB:3B:57:27:");
        GMS_SHA1_SIGNATURE.add("28:3D:60:DD:CD:20:C5:6E:A1:71:9C:E9:05:27:F1:23:5A:E8:0E:FA:");
        GMS_SHA1_SIGNATURE.add("4E:BD:D0:23:80:F1:FA:0B:67:41:49:1F:0A:F3:56:25:DB:A7:6E:9F:");
        GMS_SHA1_SIGNATURE.add("9C:A9:1F:9E:70:4D:63:0E:F6:7A:23:F5:2B:F1:57:7A:92:B9:CA:5D:");
        GMS_SHA1_SIGNATURE.add("2D:00:67:38:35:67:81:E7:17:55:B5:E4:91:DD:48:3D:14:9B:D7:B6:");
        GMS_SHA1_SIGNATURE.add("3E:6B:B9:DA:A2:73:6F:36:CD:60:94:D2:C4:18:41:6F:C2:B6:4A:76:");
        GMS_SHA1_SIGNATURE.add("9F:2D:1C:60:E7:21:67:76:9D:B2:E5:5E:40:0C:98:13:CB:8B:A9:A6:");
        GMS_SHA1_SIGNATURE.add("65:5B:B9:B8:69:CF:B6:82:6B:C5:63:95:CB:52:73:FA:F6:1E:40:C8:");
        GMS_SHA1_SIGNATURE.add("B7:9D:F4:A8:2E:90:B5:7E:A7:65:25:AB:70:37:AB:23:8A:42:F5:D3:");
        GMS_SHA1_SIGNATURE.add("E0:CC:AA:CA:02:25:C3:B5:AB:E0:75:69:25:45:A4:B0:19:44:60:59:");
        GMS_SHA1_SIGNATURE.add("F8:C9:3F:F2:0A:3F:89:8F:FB:14:65:53:03:25:8C:32:6E:5F:8A:0C:");
        GMS_SHA1_SIGNATURE.add("D6:EC:A8:64:A2:EE:D6:6C:58:7C:CB:EB:5D:EC:34:41:28:18:D8:C1:");
        GMS_SHA1_SIGNATURE.add("9D:2E:4F:C2:67:6E:93:F0:2B:64:ED:9A:19:12:D8:82:5A:E2:E4:BC:");
        GMS_SHA1_SIGNATURE.add("4B:BE:31:BE:B2:F7:53:CF:E7:1E:C6:BF:11:25:48:68:7B:B6:C3:4E:");
        GMS_SHA1_SIGNATURE.add("93:B0:FF:22:60:BA:BD:4C:2A:92:C6:8A:AA:00:39:DC:51:4D:8A:33:");
        GMS_SHA1_SIGNATURE.add("5C:C4:9E:0B:C8:39:27:48:6F:BB:3A:17:ED:37:27:6C:BB:CE:B2:90:");
        GMS_SHA1_SIGNATURE.add("55:28:CA:82:6D:A4:9D:0D:73:29:F8:11:74:81:CC:B2:7B:88:33:AA:");
        GMS_SHA1_SIGNATURE.add("24:B1:B4:5F:3A:19:91:67:8F:A5:72:71:91:48:2D:89:EA:4A:D9:29:");
        GMS_SHA1_SIGNATURE.add("95:02:07:43:94:9E:21:FC:99:D6:04:60:C5:9F:47:85:73:A3:1C:8A:");
        GMS_SHA1_SIGNATURE.add("0A:A0:7C:0F:29:7B:4A:E8:34:DC:85:A1:7E:EA:8C:2C:F9:38:0F:F7:");
        GMS_SHA1_SIGNATURE.add("8A:40:58:86:69:24:3B:F9:A4:A8:18:6B:06:FD:E0:BA:D5:18:00:4D:");
        GMS_SHA1_SIGNATURE.add("06:97:71:39:21:E8:65:D0:1C:45:C4:A8:8D:45:7A:9D:96:F4:39:27:");
        GMS_SHA1_SIGNATURE.add("CD:19:26:44:B2:2F:90:47:D9:4C:4A:39:B6:88:03:CC:67:DB:6F:50:");
        GMS_SHA1_SIGNATURE.add("8E:B2:5F:CE:0A:64:12:DE:20:80:1E:AB:B7:7D:1B:74:1C:CD:F3:FB:");
        GMS_SHA1_SIGNATURE.add("6E:6A:FE:DF:E4:A1:39:FB:B3:E2:9F:3A:BF:04:BF:FE:05:CB:DB:A6:");
        GMS_SHA1_SIGNATURE.add("97:91:4B:EA:8C:1A:04:3D:F1:4F:42:7A:BC:7D:A4:60:29:EC:5F:23:");
        GMS_SHA1_SIGNATURE.add("90:A6:9C:77:08:9B:D9:54:00:EE:75:46:4A:AB:65:95:BA:D0:29:20:");
        GMS_SHA1_SIGNATURE.add("C6:AE:38:2F:FB:78:36:E3:4B:4F:49:9D:11:A4:1F:E0:FE:00:3C:B8:");
        GMS_SHA1_SIGNATURE.add("7C:8B:DA:BD:21:F9:53:A1:B1:8C:CB:E7:B9:13:93:D9:FD:F9:48:30:");
        GMS_SHA1_SIGNATURE.add("55:4A:29:CE:27:76:D9:BA:96:1B:F4:96:F9:D5:A3:8F:D4:5E:15:00:");
        base64EncodeChars = new char[]{'Q', '8', 'v', 'N', '-', 'r', 'y', 'a', 'E', 'J', 'G', 'o', 'T', 'W', 'O', 't', 'K', '_', 'q', 'M', 'k', 'h', '5', 'R', 'Z', '6', 'L', 'x', 'c', 'U', 'A', '3', 'd', 'n', 'z', 'e', 'H', 'u', '2', 'X', 'j', 'S', 'b', 'V', 's', 'F', 'Y', 'w', 'f', 'P', 'D', '9', '4', 'C', '0', 'l', 'm', '1', 'I', 'p', '7', 'g', 'B', 'i'};
        base64DecodeChars = new byte[]{-1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, 4, -1, -1, 54, 57, 38, Ascii.US, 52, Ascii.SYN, Ascii.EM, 60, 1, 51, -1, -1, -1, -1, -1, -1, -1, Ascii.RS, 62, 53, 50, 8, 45, 10, 36, 58, 9, 16, Ascii.SUB, 19, 3, Ascii.SO, 49, 0, Ascii.ETB, 41, Ascii.FF, Ascii.GS, 43, Ascii.CR, 39, 46, Ascii.CAN, -1, -1, -1, -1, 17, -1, 7, 42, Ascii.FS, 32, 35, 48, 61, Ascii.NAK, 63, 40, Ascii.DC4, 55, 56, 33, Ascii.VT, 59, Ascii.DC2, 5, 44, Ascii.SI, 37, 2, 47, Ascii.ESC, 6, 34, -1, -1, -1, -1, -1};
        mSeries = FtBuild.getProductSeries();
        mCurrentOsName = getOsName();
        mCurrentRomVersion = FtBuild.getRomVersion();
        mCurrentRegion = SystemProperties.get("ro.vivo.system.region.version", "W10");
        mCurrentDyn = SystemProperties.get("ro.vivo.dyn.type", "");
        if (Build.SUPPORTED_64_BIT_ABIS.length > 0) {
            z = true;
        }
        mIsBIT64Platform = z;
    }

    public class VivoBlacklistApps {
        public String mBlacklistAppDir;
        public String mInnerFileName;

        public VivoBlacklistApps(String blacklistAppDir, String innerFileName) {
            this.mBlacklistAppDir = blacklistAppDir;
            this.mInnerFileName = innerFileName;
        }
    }

    public VivoPmsUtils(Context context, PackageManagerService pkms, VivoPmsDatabaseUtils vivoPmsDatabaseUtils) throws IOException {
        this.DEBUG_PERMISSION = PackageManagerService.DEBUG_PERMISSIONS || DEBUG;
        this.DEBUG_FOR_ALL = PackageManagerService.DEBUG_FOR_ALL;
        this.mContext = null;
        this.mAppFilterPermissionList = new ArrayList<>();
        this.mLock = new Object();
        this.mMemoryBlackAppList = new ArrayList<>();
        this.mBuiltIn3PartAppPathList = new ArrayList<>();
        this.mVivoBlackAppList = new ArrayList<>();
        this.isTablet = SystemProperties.get(LcmProperty.VIVO_DEVICE_TYPE, "phone").equalsIgnoreCase("tablet");
        this.serialNumber = SystemProperties.get("ro.vendor.vivo.serialno", "");
        this.mVivoDialers = new String[]{"com.android.contacts", "com.vivo.numbermark", "com.android.dialer", QoSConstants.PKG_CALLER_UI};
        this.mVivoDialerInstalledList = new ArrayList<>();
        this.mIsSettingAllowAdbSimulateInput = false;
        this.mIsMonkeyTest = false;
        this.mBuiltIn3PartApkNameList = new ArrayList<>();
        this.mIdleOptimizePackageList = new ArrayList<>();
        this.mIsForbidBrushInstallShowToast = false;
        this.mForbidUsbBrushAppWarningToast = null;
        this.mForbidUsbBrushAppBlackList = new ArrayList<>();
        this.mIsForbidUsbBrushAppInstallByBlackList = true;
        this.mForbidUsbBrushAppSignatureList = new ArrayList<>();
        this.mIsForbidUsbBrushAppInstallBySignature = false;
        this.mForbidDesktopAppBlackMap = new HashMap<>();
        this.mIsForbidDesktopAppInstallByBlackMap = true;
        this.mForbidBrushToolsOverTime = FORBID_BRUSH_TOOLS_OVERTIME;
        this.mForbidDestTopAppOverTime = FORBID_DESKTOP_APP_OVERTIME;
        this.mForbidObject = new Object();
        this.mInstallApkSequenceNumber = 0;
        this.mUnInstallApkSequenceNumber = 0;
        this.mUpdateApkSequenceNumber = 0;
        this.mDD = "unknow";
        this.mDeviceI = "unknow";
        this.mLogInfoLocalLock = new Object();
        this.mAdbUninstallBlackList = new ArrayList<>();
        this.mInstallBlackList = new ArrayList<>();
        this.mSpecialIList = new ArrayList<>();
        this.mIFeatureOpen = true;
        this.emmPackageCacheList = new ArrayList<>();
        this.mInstallBroadcastControl = -1;
        this.INSTALL_BROADCAST_CONTROL = "install_broadcast_control";
        this.CONTROL_ON = 1;
        this.CONTROL_OFF = 0;
        this.mContext = context;
        this.mPKMService = pkms;
        this.mVivoPmsDatabaseUtils = vivoPmsDatabaseUtils;
        this.mPkmsUtilsHThread = VivoPmsThread.getHandlerThread();
        this.mPkmsUtilsHandler = new PkmsUtilsHandler(this.mPkmsUtilsHThread.getLooper());
        initConfig();
        InitBuiltIn3PartAppPathList();
        InitVivoBlacklistApps();
        initForbidList();
        initDefaultList();
        VivoUninstallMgr.getInstance().init(this.mContext, this.mPkmsUtilsHThread.getLooper(), this.mBuiltIn3PartApkNameList, DEBUG, this.DEBUG_FOR_ALL);
        VivoPmsReportMgr.getInstance().init(this.mContext, this.mPkmsUtilsHThread.getLooper());
    }

    void systemReady() {
        this.mVivoLogReceiver = new VivoLogReceiver();
        this.mVivoConfigReceiver = new VivoConfigReceiver();
        registerSettingsObsever();
        VSlog.i(TAG, "pkms systemReady.");
        Message initSeqNumMsg = this.mPkmsUtilsHandler.obtainMessage(3001);
        this.mPkmsUtilsHandler.sendMessageDelayed(initSeqNumMsg, 3000L);
        initIdleOptimize();
        Message delayInitIEMsg = this.mPkmsUtilsHandler.obtainMessage(2002);
        this.mPkmsUtilsHandler.sendMessageDelayed(delayInitIEMsg, 15000L);
        checkComponentStateForCloneUser();
        disableVivoDialerIfNeed();
    }

    private void disableVivoDialerIfNeed() {
        if (isNeedHandleVivoDialer()) {
            for (String pkg : this.mVivoDialers) {
                try {
                    if (!this.mVivoDialerInstalledList.contains(pkg) && this.mPKMService.mIPackageManager.getApplicationEnabledSetting(pkg, 0) == 0) {
                        this.mPKMService.mIPackageManager.setApplicationEnabledSetting(pkg, 2, 0, 0, VivoPermissionUtils.OS_PKG);
                    }
                } catch (Exception e) {
                    VSlog.e(TAG, "disabele " + pkg + " failed:" + e.getMessage());
                }
            }
        }
    }

    private boolean isNeedHandleVivoDialer() {
        boolean isDeviceProvisioned = "1".equals(SystemProperties.get("persist.sys.device_provisioned", "0"));
        return (this.mPKMService.isFirstBoot() || this.mPKMService.isDeviceUpgrading() || !isDeviceProvisioned) && VOS.equalsIgnoreCase(FtBuild.getOsName()) && "com.google.android.dialer".equals(VivoPmsVgcUtils.getVgcString("phone_default_dialer_package")) && this.mPKMService.mSettings.mPackages.get("com.google.android.dialer") != null;
    }

    public void checkVivoDialerInstalled() {
        if (isNeedHandleVivoDialer()) {
            for (String pkg : this.mVivoDialers) {
                PackageSetting ps = (PackageSetting) this.mPKMService.mSettings.mPackages.get(pkg);
                if (ps != null && !ps.isSystem()) {
                    this.mVivoDialerInstalledList.add(pkg);
                    VSlog.d(TAG, "vivo dialer installed :" + pkg);
                }
            }
        }
    }

    public void installSubUserAppsAfterUpgrade() {
        try {
            try {
                int[] userIds = this.mPKMService.mUserManager.getUserIds();
                if (userIds != null && userIds.length > 1) {
                    for (int userId : userIds) {
                        Iterator<String> it = ALL_USER_INSTALLED.iterator();
                        while (it.hasNext()) {
                            String pkg = it.next();
                            PackageSetting ps = this.mPKMService.mSettings.getPackageLPr(pkg);
                            if (ps != null && !ps.getInstalled(userId)) {
                                ps.setInstalled(true, userId);
                                VSlog.d(TAG, "installSubUserApps " + pkg + " " + userId);
                            }
                        }
                    }
                    if (SystemProperties.get("persist.vivo.needInstallForSubUser", "yes").equals("yes")) {
                        PackageManagerTracedLock packageManagerTracedLock = this.mPKMService.mLock;
                        PackageManagerService.boostPriorityForLockedSection();
                        synchronized (packageManagerTracedLock) {
                            try {
                                installSubUserAppsAfterUpgradeInternel(userIds);
                            } catch (Throwable th) {
                                PackageManagerService.resetPriorityAfterLockedSection();
                                throw th;
                            }
                        }
                        PackageManagerService.resetPriorityAfterLockedSection();
                    }
                }
            } catch (Exception e) {
                VSlog.e(TAG, "installSubUserAppsAfterUpgrade:" + e.getMessage(), e.fillInStackTrace());
            }
        } finally {
            SystemProperties.set("persist.vivo.needInstallForSubUser", LcmProperty.DEFAULT_SYS_LOG_CTRL);
        }
    }

    private void installSubUserAppsAfterUpgradeInternel(int[] userIds) {
        int i;
        int i2;
        Collection<PackageSetting> packages = this.mPKMService.mSettings.mPackages.values();
        int packagesCount = packages.size();
        Iterator<PackageSetting> packagesIterator = packages.iterator();
        DevicePolicyManager dpm = (DevicePolicyManager) this.mContext.getSystemService("device_policy");
        String[] disallowedPackages_managedProfile = null;
        int j = 1;
        while (true) {
            i = 999;
            i2 = 0;
            if (j >= userIds.length) {
                break;
            }
            if (this.mPKMService.mUserManager.getUserInfo(userIds[j]).isManagedProfile() && userIds[j] != 999 && !XSpaceUserUtils.isXSpaceUser(userIds[j]) && dpm != null) {
                ComponentName deviceAdminComponentName = new ComponentName("abc", "abc");
                disallowedPackages_managedProfile = (String[]) dpm.getDisallowedSystemApps(deviceAdminComponentName, userIds[j], "android.app.action.PROVISION_MANAGED_USER").toArray(new String[0]);
            }
            j++;
        }
        int i3 = 0;
        while (i3 < packagesCount) {
            PackageSetting ps = packagesIterator.next();
            if (ps.getPkg() != null) {
                if (((!ps.isSystem() || ps.getPkgState().isHiddenUntilInstalled()) ? i2 : 1) != 0 && ps.getInstalled(i2)) {
                    int j2 = 1;
                    while (j2 < userIds.length) {
                        if (!ps.getInstalled(userIds[j2]) && userIds[j2] != i && !XSpaceUserUtils.isXSpaceUser(userIds[j2])) {
                            if (this.mPKMService.mUserManager.getUserInfo(userIds[j2]).isManagedProfile()) {
                                if (disallowedPackages_managedProfile != null && !ArrayUtils.contains(disallowedPackages_managedProfile, ps.getName())) {
                                    ps.setInstalled(true, userIds[j2]);
                                    VSlog.i(TAG, "installSubUserAppsAfterUpgradeInternel setInstalledManagedProfile " + userIds[j2] + " packageName:" + ps.getPkg().getPackageName());
                                }
                            } else {
                                ps.setInstalled(true, userIds[j2]);
                                VSlog.i(TAG, "installSubUserAppsAfterUpgradeInternel setInstalled " + userIds[j2] + " packageName:" + ps.getPkg().getPackageName());
                            }
                        }
                        j2++;
                        i = 999;
                    }
                }
            }
            i3++;
            i = 999;
            i2 = 0;
        }
    }

    private void checkComponentStateForCloneUser() {
        VSlog.i(TAG, "checkComponentStateForCloneUser");
        if (this.mPKMService.mUserManager.isDoubleAppUserExist()) {
            for (String packageName : REPAIR_APPS_FOR_CLONE_USER) {
                PackageSetting pkgSetting = (PackageSetting) this.mPKMService.mSettings.mPackages.get(packageName);
                if (pkgSetting != null && !pkgSetting.getInstalled(999)) {
                    pkgSetting.setInstalled(true, 999);
                    VSlog.i(TAG, "checkComponentStateForCloneUser setInstalled packageName:" + packageName);
                } else {
                    VSlog.i(TAG, "checkComponentStateForCloneUser already Installed packageName:" + packageName);
                }
            }
            for (int i = 0; i < REMOVE_APPS_FOR_CLONE_USER.length; i++) {
                String mediaPackageName = REMOVE_APPS_FOR_CLONE_USER[i];
                PackageSetting mediaPkgSetting = (PackageSetting) this.mPKMService.mSettings.mPackages.get(mediaPackageName);
                if (mediaPkgSetting != null && mediaPkgSetting.getInstalled(999)) {
                    mediaPkgSetting.setInstalled(false, 999);
                    VSlog.i(TAG, "mediaPkgSetting set uninstalled packageName:" + mediaPackageName);
                } else {
                    VSlog.i(TAG, "mediaPkgSetting not contain or already uninstalled packageName:" + mediaPackageName);
                }
            }
        }
    }

    protected ResolveInfo findSetPreferredActivityOrSystemActivity(Intent intent, String resolvedType, long flags, List<ResolveInfo> query, int userId) {
        List<PreferredActivity> prefs;
        ActivityInfo ai;
        if (intent != null && intent.getDataString() != null && "android.intent.action.VIEW".equals(intent.getAction()) && (intent.getDataString().contains("http://hybrid.vivo.com/app") || intent.getDataString().contains("https://hybrid.vivo.com/app") || intent.getDataString().contains("http://hapjs.org/app") || intent.getDataString().contains("https://hapjs.org/app"))) {
            intent.setPackage("com.vivo.hybrid");
            VSlog.v(TAG, "findSetPreferredActivityOrSystemActivity setPackage com.vivo.hybrid");
            return this.mPKMService.mIPackageManager.resolveIntent(intent, resolvedType, flags, userId);
        }
        PreferredIntentResolver pir = this.mPKMService.mSettings.getPreferredActivities(userId);
        int i = 0;
        if (pir != null) {
            prefs = pir.queryIntent(this.mPKMService.snapshotComputer(), intent, resolvedType, (flags & BufferUsage.VIDEO_ENCODER) != 0, userId);
        } else {
            prefs = null;
        }
        if (this.DEBUG_PREFERRED) {
            VSlog.v(TAG, "findSetPreferredActivityOrSystemActivity######  " + pir + " prefs:" + prefs);
        }
        int N = query.size();
        if (prefs != null && prefs.size() > 0) {
            int M = prefs.size();
            int i2 = 0;
            while (i2 < M) {
                PreferredActivity pa = prefs.get(i2);
                if (this.DEBUG_PREFERRED) {
                    VSlog.v(TAG, "Checking PreferredActivity ds=" + (pa.countDataSchemes() > 0 ? pa.getDataScheme(i) : "<none>") + "\n  component=" + pa.mPref.mComponent);
                    pa.dump(new LogPrinter(2, TAG, 3), "  ");
                }
                if (pa.mPref.mAlways && (ai = this.mPKMService.mIPackageManager.getActivityInfo(pa.mPref.mComponent, flags | 512, userId)) != null) {
                    if (this.DEBUG_PREFERRED) {
                        VSlog.v(TAG, "ai packageName ====" + ai.applicationInfo.packageName);
                        VSlog.v(TAG, "ai name ====" + ai.name);
                    }
                    for (int j = 0; j < N; j++) {
                        ResolveInfo ri = query.get(j);
                        if (this.DEBUG_PREFERRED) {
                            VSlog.v(TAG, "ri packageName ====" + ri.activityInfo.applicationInfo.packageName);
                            VSlog.v(TAG, "ri name ====" + ri.activityInfo.name);
                        }
                        if (ri.activityInfo.applicationInfo.packageName.equals(ai.applicationInfo.packageName) && ri.activityInfo.name.equals(ai.name)) {
                            if (this.DEBUG_PREFERRED) {
                                VSlog.v(TAG, "return ri name &&&&" + ri.activityInfo.name);
                            }
                            return ri;
                        }
                    }
                }
                i2++;
                i = 0;
            }
        } else {
            VSlog.i(TAG, "  prefs:" + prefs + " querySize:" + N);
        }
        int T = query.size();
        for (int i3 = 0; i3 < T; i3++) {
            ResolveInfo ri1 = query.get(i3);
            String packagename = ri1.activityInfo.packageName;
            if (this.DEBUG_PREFERRED) {
                VSlog.i(TAG, "\tpackagename:" + packagename);
            }
            if (isSystemApp(packagename)) {
                if (this.DEBUG_PREFERRED) {
                    VSlog.v(TAG, " return  packagename = " + packagename);
                    VSlog.v(TAG, " return -----------------------*********** ");
                }
                return ri1;
            }
        }
        return null;
    }

    protected boolean isNeedIngnoreResolveActivity(Intent intent, String resolvedType) {
        if (intent == null) {
            return false;
        }
        Set<String> categories = intent.getCategories();
        Uri uri = intent.getData();
        String dataString = intent.getDataString();
        String actionString = intent.getAction();
        Bundle bundle2 = intent.getExtras();
        String scheme = intent.getScheme();
        String type = intent.getType();
        if (DEBUG || this.DEBUG_PREFERRED) {
            if (categories != null) {
                VSlog.v(TAG, " intent categories = " + categories.toString());
            }
            if (uri != null) {
                VSlog.v(TAG, " intent uri = " + uri.toString());
            }
            VSlog.v(TAG, " intent dataString = " + dataString);
            VSlog.v(TAG, " intent actionString = " + actionString);
            if (bundle2 != null) {
                VSlog.v(TAG, " intent bundle = " + bundle2.toString());
            }
            VSlog.v(TAG, " intent scheme = " + scheme);
            VSlog.v(TAG, " intent type = " + type + " resolvedType:" + resolvedType);
        }
        if ("android.intent.action.VIEW".equals(actionString) || "android.intent.action.PICK".equals(actionString)) {
            if (type != null) {
                if (type.contains("image")) {
                    return true;
                }
            } else {
                boolean shouldCheck = false;
                if (resolvedType != null && resolvedType.contains("image")) {
                    shouldCheck = true;
                }
                if (categories != null && "android.intent.action.PICK".equals(actionString) && (categories.contains("android.intent.category.DEFAULT") || categories.contains("android.intent.category.BROWSABLE"))) {
                    shouldCheck = true;
                }
                if (shouldCheck && ("content".equals(scheme) || "file".equals(scheme))) {
                    return true;
                }
            }
        } else if ("com.android.camera.action.CROP".equals(actionString)) {
            if (type != null && type.contains("image")) {
                return true;
            }
            if (categories != null && ((categories.contains("android.intent.category.DEFAULT") || categories.contains("android.intent.category.BROWSABLE")) && ("content".equals(scheme) || "file".equals(scheme) || "https".equals(scheme) || "http".equals(scheme)))) {
                return true;
            }
        }
        if (!TextUtils.isEmpty(actionString) && !TextUtils.isEmpty(type) && "android.intent.action.VIEW".equals(actionString) && (type.contains("audio") || type.equals("application/ogg") || type.equals("application/x-ogg") || type.equals("application/itunes"))) {
            return true;
        }
        if ("com.android.camera.action.REVIEW".equals(actionString) || "android.intent.action.VIEW".equals(actionString)) {
            if (type != null) {
                if (type.contains(SceneConstants.CameraModuleId.VIDEO_ID) && !"http".equals(scheme) && !"https".equals(scheme)) {
                    return true;
                }
            } else if (categories != null && "com.android.camera.action.REVIEW".equals(actionString) && ((categories.contains("android.intent.category.DEFAULT") || categories.contains("android.intent.category.BROWSABLE")) && ("content".equals(scheme) || "file".equals(scheme)))) {
                return true;
            }
        }
        if ("android.media.action.IMAGE_CAPTURE".equals(actionString) || "android.media.action.STILL_IMAGE_CAMERA".equals(actionString) || "android.media.action.STILL_IMAGE_CAMERA_SECURE".equals(actionString) || "android.media.action.IMAGE_CAPTURE".equals(actionString)) {
            return true;
        }
        if (!TextUtils.isEmpty(actionString) && !TextUtils.isEmpty(scheme)) {
            if ("android.intent.action.DIAL".equals(actionString) || "android.intent.action.CALL".equals(actionString)) {
                return true;
            }
            if ("android.intent.action.VIEW".equals(actionString) && "tel".equals(scheme)) {
                return true;
            }
        }
        if (TextUtils.isEmpty(actionString) || TextUtils.isEmpty(scheme) || !(("android.intent.action.VIEW".equals(actionString) && "mailto".equals(scheme)) || ("android.intent.action.SENDTO".equals(actionString) && "mailto".equals(scheme)))) {
            return !mIsOverseas && "market".equals(scheme) && "android.intent.action.VIEW".equals(actionString);
        }
        return true;
    }

    protected boolean isSystemApp(String packageName) throws PackageManager.NameNotFoundException {
        PackageManager packageManager = this.mContext.getPackageManager();
        try {
            ApplicationInfo info = packageManager.getApplicationInfo(packageName, 4096);
            if ((info.flags & 1) == 0) {
                if ((info.flags & 128) == 0) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    void initConfig() {
        Message msg = this.mPkmsUtilsHandler.obtainMessage(1000);
        this.mPkmsUtilsHandler.sendMessage(msg);
    }

    class PkmsUtilsHandler extends Handler {
        public PkmsUtilsHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            if (VivoPmsUtils.DEBUG) {
                VSlog.d(VivoPmsUtils.TAG, "--handleMessage " + msg.what);
            }
            switch (msg.what) {
                case 1000:
                    VSlog.i(VivoPmsUtils.TAG, "msg:1000, do nothing.");
                    break;
                case 2000:
                    InstallApkBaseInfo installApkInfo = (InstallApkBaseInfo) msg.obj;
                    try {
                        VivoPmsUtils.this.sendApkInstalledBroadcastInner(installApkInfo);
                        break;
                    } catch (Exception e) {
                        VSlog.w(VivoPmsUtils.TAG, "install info " + e.toString());
                        return;
                    }
                case 2001:
                    UnInstallApkBaseInfo unInstallApkInfo = (UnInstallApkBaseInfo) msg.obj;
                    try {
                        VivoPmsUtils.this.sendApkUnInstalledBroadcastInner(unInstallApkInfo);
                        break;
                    } catch (Exception e2) {
                        VSlog.w(VivoPmsUtils.TAG, "unInstall info " + e2.toString());
                        return;
                    }
                case 2002:
                    try {
                        VivoPmsUtils.this.initDeviceI();
                        break;
                    } catch (Exception e3) {
                        return;
                    }
                case 3001:
                    try {
                        VivoPmsUtils.this.initSeqNumFromLocalFile();
                        break;
                    } catch (Exception e4) {
                        VSlog.w(VivoPmsUtils.TAG, "init seq catch exception, " + e4.toString());
                        return;
                    }
            }
        }
    }

    class VivoConfigReceiver extends BroadcastReceiver {
        public VivoConfigReceiver() {
            IntentFilter filter = new IntentFilter();
            filter.addAction(VivoPmsUtils.CONFIG_UPDATE_ACTION_BASE_APK);
            filter.addAction("android.intent.action.BOOT_COMPLETED");
            filter.addAction(VivoPmsUtils.CONFIG_UPDATE_ACTION_ADB_SILENT_INSTALL);
            filter.addAction("android.intent.action.USER_STARTED");
            VivoPmsUtils.this.mContext.registerReceiver(this, filter, 2);
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            final int userId;
            VSlog.i(VivoPmsUtils.TAG, "Receive " + intent);
            String action = intent.getAction();
            if (VivoPmsUtils.CONFIG_UPDATE_ACTION_BASE_APK.equals(action)) {
                VivoPmsUtils.this.refreshConfig(1000, "CONFIG_UPDATE_ACTION_BASE_APK", VivoPmsUtils.CONFIG_MODULE_NAME_BASE_APK);
                return;
            }
            if (VivoPmsUtils.CONFIG_UPDATE_ACTION_ADB_SILENT_INSTALL.equals(action)) {
                VivoPmsUtils.this.refreshConfig(1000, "CONFIG_UPDATE_ACTION_ADB_SILENT_INSTALL", VivoPmsUtils.CONFIG_MODULE_NAME_ADB_SILENT_INSTALL);
                return;
            }
            if (VivoPmsUtils.CONFIG_UPDATE_ACTION_COMMON_CONFIG.equals(action)) {
                VivoPmsUtils.this.refreshConfig(1000, "CONFIG_MODULE_NAME_COMMON_CONFIG", VivoPmsUtils.CONFIG_MODULE_NAME_COMMON_CONFIG);
                return;
            }
            if ("android.intent.action.BOOT_COMPLETED".equals(action)) {
                VivoPmsUtils.mDeviceBootComplete = true;
                try {
                    SystemProperties.set("sys.vivo.bootcompleted", "1");
                    VSlog.i(VivoPmsUtils.TAG, "SystemProperties.set  sys.vivo.bootcompleted 1");
                } catch (RuntimeException e) {
                    VSlog.e(VivoPmsUtils.TAG, "SystemProperties.set  sys.vivo.bootcompleted failed!!!");
                    e.printStackTrace();
                }
                VivoPmsUtils.this.refreshConfig(6000, "BOOT_COMPLETED", VivoPmsUtils.CONFIG_MODULE_NAME_BASE_APK);
                VivoPmsUtils.this.refreshConfig(1000, "BOOT_COMPLETED", VivoPmsUtils.CONFIG_MODULE_NAME_ADB_SILENT_INSTALL);
                VivoPmsUtils.this.refreshConfig(1100, "BOOT_COMPLETED", VivoPmsUtils.CONFIG_MODULE_NAME_COMMON_CONFIG);
                VivoPmsUtils.this.refreshThirdLauncherPkgNames(1000);
                return;
            }
            if ("android.intent.action.USER_STARTED".equals(action) && (userId = intent.getIntExtra("android.intent.extra.user_handle", ProcessList.INVALID_ADJ)) >= 0) {
                VivoPmsUtils.this.mPkmsUtilsHandler.post(new Runnable() { // from class: com.android.server.pm.VivoPmsUtils$VivoConfigReceiver$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$onReceive$0(userId);
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReceive$0(int userId) {
            VivoPmsUtils.this.checkMustInstallPackage(userId);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkMustInstallPackage(int userId) {
        try {
            Iterator<String> it = ALL_USER_INSTALLED.iterator();
            while (it.hasNext()) {
                String pkg = it.next();
                PackageManagerTracedLock packageManagerTracedLock = this.mPKMService.mLock;
                PackageManagerService.boostPriorityForLockedSection();
                synchronized (packageManagerTracedLock) {
                    try {
                        PackageSetting ps = this.mPKMService.mSettings.getPackageLPr(pkg);
                        if (ps != null && !ps.getInstalled(userId)) {
                            this.mPKMService.mInstallPackageHelper.installExistingPackageAsUser(pkg, userId, 4194304, 0, (List) null, (IntentSender) null);
                            VSlog.d(TAG, "installExistingPackageAsUser " + pkg + " " + userId);
                        }
                    } catch (Throwable th) {
                        PackageManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
                PackageManagerService.resetPriorityAfterLockedSection();
            }
        } catch (Exception ex) {
            VSlog.e(TAG, "check mip ex:" + ex.getMessage(), ex.fillInStackTrace());
        }
    }

    void refreshConfig(final int delayTime, String info, final String moduleName) {
        if (this.DEBUG_PERMISSION || DEBUG_FOR_FB_APL) {
            VSlog.d(TAG, "refresh config  " + info + " delay " + delayTime + " moduleName:" + moduleName);
        }
        this.mPkmsUtilsHandler.postDelayed(new Runnable() { // from class: com.android.server.pm.VivoPmsUtils.1
            @Override // java.lang.Runnable
            public void run() {
                boolean result = VivoPmsUtils.this.readConfigFromDB("content://com.vivo.abe.unifiedconfig.provider/configs", moduleName, "1");
                VSlog.d(VivoPmsUtils.TAG, "read " + moduleName + " config from DB-END  result:" + result + " delayTime " + delayTime);
            }
        }, delayTime);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean readConfigFromDB(String uri, String moduleName, String type) {
        CONFIG_MODULE_NAME_BASE_APK.equals(moduleName);
        if (DEBUG_FOR_FB_APL || this.DEBUG_PERMISSION) {
            VSlog.d(TAG, "read " + moduleName + " config from DB ");
        }
        ContentResolver resolver = this.mContext.getContentResolver();
        String[] selectionArgs = {moduleName, type, "1.0"};
        Cursor cursor = null;
        boolean error = false;
        try {
            try {
                cursor = resolver.query(Uri.parse(uri), null, null, selectionArgs, null);
                if (cursor != null) {
                    cursor.moveToFirst();
                    if (cursor.getCount() > 0) {
                        while (!cursor.isAfterLast()) {
                            String fileId = cursor.getString(cursor.getColumnIndex(VivoDragDropReport.REPORT_ID_KEY));
                            String targetIdentifier = cursor.getString(cursor.getColumnIndex("identifier"));
                            String fileVersion = cursor.getString(cursor.getColumnIndex("fileversion"));
                            byte[] filecontent = cursor.getBlob(cursor.getColumnIndex("filecontent"));
                            String contents = new String(filecontent, "UTF-8");
                            if (this.DEBUG_PERMISSION) {
                                VSlog.d(TAG, "init Config  fileId:" + fileId + " identified:" + targetIdentifier + " fileVersion:" + fileVersion + " contents: \n" + contents);
                            }
                            parseConfigFromDataBase(contents, false, "FROM DATABASE", moduleName);
                            cursor.moveToNext();
                        }
                    } else {
                        VSlog.d(TAG, "NO DATA in DB!");
                        error = true;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                VSlog.e(TAG, "OPEN DB!!! e=" + e);
                error = true;
                if (0 != 0) {
                }
            }
            return !error;
        } finally {
            if (0 != 0) {
                cursor.close();
            }
        }
    }

    private void parseConfigFromDataBase(String contents, boolean writeToLocal, String info, String moduleName) {
        if (contents == null || contents.equals("")) {
            VSlog.w(TAG, "parse config, content is empty. " + contents);
            return;
        }
        if (DEBUG_FOR_FB_APL || this.DEBUG_PERMISSION) {
            VSlog.d(TAG, "parse config from str");
        }
        try {
            ByteArrayInputStream byteStream = new ByteArrayInputStream(contents.getBytes());
            if (CONFIG_MODULE_NAME_BASE_APK.equals(moduleName)) {
                parseBaseApkListConfigFromStream(byteStream, writeToLocal, info, contents);
            } else if (CONFIG_MODULE_NAME_COMMON_CONFIG.equals(moduleName)) {
                parseCommonConfigFromStream(byteStream, info, contents);
            } else if (CONFIG_MODULE_NAME_ADB_SILENT_INSTALL.equals(moduleName)) {
                parseAdbSilentInstallConfigFromStream(byteStream, info, contents);
            }
        } catch (Exception e) {
            VSlog.w(TAG, "parse config," + e.toString());
        }
    }

    private void parseBaseApkListConfigFromStream(InputStream inputStream, boolean writeToLocal, String info, String sourceContents) throws IOException {
        ArrayList<String> idleOptimizePackageListTemp;
        ArrayList<String> adbUninstallBlackListTemp;
        ArrayList<String> adbUninstallBlackListTemp2;
        int eventCode;
        ArrayList<String> installBlackListTemp;
        if (inputStream == null) {
            return;
        }
        if (DEBUG_FOR_FB_APL) {
            VSlog.d(TAG, "parse config  toLocal:" + writeToLocal + "  " + info + " sourceContents:" + sourceContents);
        }
        try {
            try {
                try {
                    try {
                        XmlPullParserFactory pullFactory = XmlPullParserFactory.newInstance();
                        XmlPullParser parser = pullFactory.newPullParser();
                        parser.setInput(inputStream, "utf-8");
                        int eventCode2 = parser.getEventType();
                        ArrayList<String> baseSysApkList = new ArrayList<>();
                        ArrayList<String> baseThrApkList = new ArrayList<>();
                        ArrayList<String> forbidUsbBrushAppBlackListTemp = new ArrayList<>();
                        ArrayList<String> forbidUsbBrushAppSignatureTemp = new ArrayList<>();
                        HashMap<String, ForbidDeskTopAppInfo> forbidDesktopAppBlackMapTemp = new HashMap<>();
                        ArrayList<String> idleOptimizePackageListTemp2 = new ArrayList<>();
                        ArrayList<String> adbUninstallBlackListTemp3 = new ArrayList<>();
                        ArrayList<String> installBlackListTemp2 = new ArrayList<>();
                        while (true) {
                            XmlPullParserFactory pullFactory2 = pullFactory;
                            if (eventCode2 == 1) {
                                ArrayList<String> idleOptimizePackageListTemp3 = idleOptimizePackageListTemp2;
                                ArrayList<String> adbUninstallBlackListTemp4 = adbUninstallBlackListTemp3;
                                if (DEBUG_FOR_FB_APL) {
                                    VSlog.d(TAG, "parser end print baseSysApkList: " + baseSysApkList);
                                    VSlog.d(TAG, "parser end print baseThrApkList: " + baseThrApkList);
                                }
                                if (baseSysApkList.size() > 0) {
                                    this.mVivoPmsDatabaseUtils.generateBaseSysApkList(baseSysApkList);
                                }
                                if (baseThrApkList.size() > 0) {
                                    this.mVivoPmsDatabaseUtils.generateBaseThrApkList(baseThrApkList);
                                }
                                applyParserValueToForbidList(forbidUsbBrushAppBlackListTemp, forbidUsbBrushAppSignatureTemp, forbidDesktopAppBlackMapTemp);
                                if (idleOptimizePackageListTemp3.size() > 0) {
                                    this.mIdleOptimizePackageList.clear();
                                    this.mIdleOptimizePackageList.addAll(idleOptimizePackageListTemp3);
                                }
                                if (adbUninstallBlackListTemp4.size() > 0) {
                                    this.mAdbUninstallBlackList.clear();
                                    this.mAdbUninstallBlackList.addAll(adbUninstallBlackListTemp4);
                                }
                                if (installBlackListTemp2.size() > 0) {
                                    this.mInstallBlackList.clear();
                                    this.mInstallBlackList.addAll(installBlackListTemp2);
                                }
                                if (inputStream != null) {
                                    inputStream.close();
                                    return;
                                }
                                return;
                            }
                            switch (eventCode2) {
                                case 0:
                                    idleOptimizePackageListTemp = idleOptimizePackageListTemp2;
                                    adbUninstallBlackListTemp = adbUninstallBlackListTemp3;
                                    eventCode2 = parser.next();
                                    pullFactory = pullFactory2;
                                    adbUninstallBlackListTemp3 = adbUninstallBlackListTemp;
                                    idleOptimizePackageListTemp2 = idleOptimizePackageListTemp;
                                case 1:
                                default:
                                    idleOptimizePackageListTemp = idleOptimizePackageListTemp2;
                                    adbUninstallBlackListTemp = adbUninstallBlackListTemp3;
                                    eventCode2 = parser.next();
                                    pullFactory = pullFactory2;
                                    adbUninstallBlackListTemp3 = adbUninstallBlackListTemp;
                                    idleOptimizePackageListTemp2 = idleOptimizePackageListTemp;
                                case 2:
                                    String name = parser.getName();
                                    if ("package".equals(name)) {
                                        adbUninstallBlackListTemp2 = adbUninstallBlackListTemp3;
                                        installBlackListTemp = installBlackListTemp2;
                                        eventCode = eventCode2;
                                    } else if ("sysPackage".equals(name)) {
                                        String value = parser.getAttributeValue("", "name");
                                        if (DEBUG_FOR_FB_APL) {
                                            VSlog.i(TAG, " value:" + value);
                                        }
                                        if (!baseSysApkList.contains(value)) {
                                            baseSysApkList.add(value);
                                        }
                                        adbUninstallBlackListTemp2 = adbUninstallBlackListTemp3;
                                        installBlackListTemp = installBlackListTemp2;
                                        eventCode = eventCode2;
                                    } else if ("thrPackage".equals(name)) {
                                        String value2 = parser.getAttributeValue("", "name");
                                        if (DEBUG_FOR_FB_APL) {
                                            VSlog.i(TAG, " value:" + value2);
                                        }
                                        if (!baseThrApkList.contains(value2)) {
                                            baseThrApkList.add(value2);
                                        }
                                        adbUninstallBlackListTemp2 = adbUninstallBlackListTemp3;
                                        installBlackListTemp = installBlackListTemp2;
                                        eventCode = eventCode2;
                                    } else if ("idleOptimizeList".equals(name)) {
                                        String pkgName = parser.getAttributeValue(null, VBoostConstants.BUNDLE_KEY_PKG_NAME);
                                        if (DEBUG_FOR_FB_APL) {
                                            VSlog.i(TAG, " idleOptimizeMap pkgName:" + pkgName);
                                        }
                                        if (!idleOptimizePackageListTemp2.contains(pkgName)) {
                                            idleOptimizePackageListTemp2.add(pkgName);
                                        }
                                        if (DEBUG_FOR_FB_APL) {
                                            VSlog.i(TAG, "idleOptimizePackageListTemp:" + idleOptimizePackageListTemp2);
                                        }
                                        adbUninstallBlackListTemp2 = adbUninstallBlackListTemp3;
                                        installBlackListTemp = installBlackListTemp2;
                                        eventCode = eventCode2;
                                    } else if ("adbUninstallBlackList".equals(name)) {
                                        String pkgName2 = parser.getAttributeValue(null, "name");
                                        if (DEBUG_FOR_FB_APL) {
                                            VSlog.i(TAG, " adbUninstallBlackList pkgName:" + pkgName2);
                                        }
                                        adbUninstallBlackListTemp2 = adbUninstallBlackListTemp3;
                                        if (!adbUninstallBlackListTemp2.contains(pkgName2)) {
                                            adbUninstallBlackListTemp2.add(pkgName2);
                                        }
                                        if (DEBUG_FOR_FB_APL) {
                                            VSlog.i(TAG, "adbUninstallBlackListTemp:" + adbUninstallBlackListTemp2);
                                        }
                                        eventCode = eventCode2;
                                        installBlackListTemp = installBlackListTemp2;
                                    } else {
                                        adbUninstallBlackListTemp2 = adbUninstallBlackListTemp3;
                                        if ("installBlackList".equals(name)) {
                                            String pkgName3 = parser.getAttributeValue(null, "name");
                                            if (DEBUG_FOR_FB_APL) {
                                                eventCode = eventCode2;
                                                VSlog.i(TAG, " installBlackList pkgName:" + pkgName3);
                                            } else {
                                                eventCode = eventCode2;
                                            }
                                            installBlackListTemp = installBlackListTemp2;
                                            if (!installBlackListTemp.contains(pkgName3)) {
                                                installBlackListTemp.add(pkgName3);
                                            }
                                            if (DEBUG_FOR_FB_APL) {
                                                VSlog.i(TAG, "installBlackListTemp:" + installBlackListTemp);
                                            }
                                        } else {
                                            eventCode = eventCode2;
                                            installBlackListTemp = installBlackListTemp2;
                                            if ("isXmlBrokenRestoreEnable".equals(name)) {
                                                String value3 = parser.getAttributeValue(null, "name");
                                                if (this.DEBUG_FOR_ALL) {
                                                    VSlog.i(TAG, "isXmlBrokenRestoreEnable, " + value3);
                                                }
                                                try {
                                                    if (!TextUtils.isEmpty(value3)) {
                                                        synchronized (this.mLogInfoLocalLock) {
                                                            SystemProperties.set("persist.vivo.xml.broken_renable", value3);
                                                        }
                                                    }
                                                } catch (Exception e) {
                                                    VSlog.w(TAG, "get isXmlBrokenRestoreEnable,  " + e.toString());
                                                }
                                            } else if ("disableInstallPreparse".equals(name)) {
                                                String value4 = parser.getAttributeValue(null, "name");
                                                if (this.DEBUG_FOR_ALL) {
                                                    VSlog.i(TAG, "disableInstallPreparse, " + value4);
                                                }
                                                try {
                                                    if (!TextUtils.isEmpty(value4)) {
                                                        VivoIoUtils.isDisableInstallPreparse = Boolean.parseBoolean(value4);
                                                    }
                                                } catch (Exception e2) {
                                                    VSlog.w(TAG, "get disableInstallPreparse,  " + e2.toString());
                                                }
                                            } else if ("disableSkipDroppingDefault".equals(name)) {
                                                String value5 = parser.getAttributeValue(null, "name");
                                                if (this.DEBUG_FOR_ALL) {
                                                    VSlog.i(TAG, "disableSkipDroppingDefault, " + value5);
                                                }
                                                try {
                                                    if (!TextUtils.isEmpty(value5)) {
                                                        VivoDefaultAppsUtils.FEATURE_DISABLE = Boolean.parseBoolean(value5);
                                                    }
                                                } catch (Exception e3) {
                                                    VSlog.w(TAG, "get disableSkipDroppingDefault,  " + e3.toString());
                                                }
                                            }
                                        }
                                    }
                                    if ("isForbidUsbBrushAppInstallByBlackList".equals(name)) {
                                        String value6 = parser.getAttributeValue(null, "name");
                                        if (DEBUG_FOR_FB_APL) {
                                            VSlog.i(TAG, " forbidBlackApp?:" + value6);
                                        }
                                        if (value6 != null) {
                                            synchronized (this.mForbidObject) {
                                                this.mIsForbidUsbBrushAppInstallByBlackList = Boolean.parseBoolean(value6);
                                            }
                                        }
                                        adbUninstallBlackListTemp = adbUninstallBlackListTemp2;
                                        installBlackListTemp2 = installBlackListTemp;
                                        idleOptimizePackageListTemp = idleOptimizePackageListTemp2;
                                    } else if ("isForbidUsbBrushAppInstallBySignature".equals(name)) {
                                        String value7 = parser.getAttributeValue(null, "name");
                                        if (DEBUG_FOR_FB_APL) {
                                            VSlog.i(TAG, " forbidSigInfo?:" + value7);
                                        }
                                        if (value7 != null) {
                                            synchronized (this.mForbidObject) {
                                                this.mIsForbidUsbBrushAppInstallBySignature = Boolean.parseBoolean(value7);
                                            }
                                        }
                                        adbUninstallBlackListTemp = adbUninstallBlackListTemp2;
                                        installBlackListTemp2 = installBlackListTemp;
                                        idleOptimizePackageListTemp = idleOptimizePackageListTemp2;
                                    } else if ("isForbidDesktopAppInstallByBlackMap".equals(name)) {
                                        String value8 = parser.getAttributeValue(null, "name");
                                        if (DEBUG_FOR_FB_APL) {
                                            VSlog.i(TAG, " forbidDesktopApp?:" + value8);
                                        }
                                        if (value8 != null) {
                                            synchronized (this.mForbidObject) {
                                                this.mIsForbidDesktopAppInstallByBlackMap = Boolean.parseBoolean(value8);
                                            }
                                        }
                                        adbUninstallBlackListTemp = adbUninstallBlackListTemp2;
                                        installBlackListTemp2 = installBlackListTemp;
                                        idleOptimizePackageListTemp = idleOptimizePackageListTemp2;
                                    } else if ("forbidUsbBrushAppBlackList".equals(name)) {
                                        String value9 = parser.getAttributeValue(null, "name");
                                        if (DEBUG_FOR_FB_APL) {
                                            VSlog.i(TAG, " blackBrushApp:" + value9);
                                        }
                                        if (!forbidUsbBrushAppBlackListTemp.contains(value9)) {
                                            forbidUsbBrushAppBlackListTemp.add(value9);
                                        }
                                        adbUninstallBlackListTemp = adbUninstallBlackListTemp2;
                                        installBlackListTemp2 = installBlackListTemp;
                                        idleOptimizePackageListTemp = idleOptimizePackageListTemp2;
                                    } else if ("forbidUsbBrushAppSignature".equals(name)) {
                                        String value10 = parser.getAttributeValue(null, "publicKey");
                                        String pkgName4 = parser.getAttributeValue(null, VBoostConstants.BUNDLE_KEY_PKG_NAME);
                                        if (DEBUG_FOR_FB_APL) {
                                            installBlackListTemp2 = installBlackListTemp;
                                            VSlog.i(TAG, "pkgName:" + pkgName4 + " pubKey:" + value10);
                                        } else {
                                            installBlackListTemp2 = installBlackListTemp;
                                        }
                                        if (value10 != null && value10.length() != 0 && !forbidUsbBrushAppSignatureTemp.contains(value10)) {
                                            forbidUsbBrushAppSignatureTemp.add(value10);
                                        }
                                        adbUninstallBlackListTemp = adbUninstallBlackListTemp2;
                                        idleOptimizePackageListTemp = idleOptimizePackageListTemp2;
                                    } else {
                                        installBlackListTemp2 = installBlackListTemp;
                                        if ("forbidDesktopAppBlackMap".equals(name)) {
                                            String apkName = parser.getAttributeValue(null, "name");
                                            String cnName = parser.getAttributeValue(null, "cnName");
                                            String cnNOpen = parser.getAttributeValue(null, "cnNOpen");
                                            Boolean isOpen = Boolean.valueOf(Boolean.parseBoolean(cnNOpen));
                                            if (DEBUG_FOR_FB_APL) {
                                                adbUninstallBlackListTemp = adbUninstallBlackListTemp2;
                                                idleOptimizePackageListTemp = idleOptimizePackageListTemp2;
                                                VSlog.i(TAG, " deskTopApp:" + apkName + " c_name:" + cnName + " c_o:" + cnNOpen);
                                            } else {
                                                adbUninstallBlackListTemp = adbUninstallBlackListTemp2;
                                                idleOptimizePackageListTemp = idleOptimizePackageListTemp2;
                                            }
                                            if (apkName == null) {
                                                pullFactory = pullFactory2;
                                                eventCode2 = eventCode;
                                                adbUninstallBlackListTemp3 = adbUninstallBlackListTemp;
                                                idleOptimizePackageListTemp2 = idleOptimizePackageListTemp;
                                            } else {
                                                ArrayList<String> deskTopAppCnNameList = new ArrayList<>();
                                                if (cnName != null) {
                                                    try {
                                                        String[] strArrs = cnName.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                                                        if (strArrs != null) {
                                                            int length = strArrs.length;
                                                            int i = 0;
                                                            while (i < length) {
                                                                try {
                                                                    String strTemp = strArrs[i];
                                                                    String cnName2 = cnName;
                                                                    try {
                                                                        deskTopAppCnNameList.add(strTemp);
                                                                        i++;
                                                                        cnName = cnName2;
                                                                    } catch (Exception e4) {
                                                                    }
                                                                } catch (Exception e5) {
                                                                }
                                                            }
                                                        }
                                                    } catch (Exception e6) {
                                                    }
                                                }
                                                if (!forbidDesktopAppBlackMapTemp.containsKey(apkName)) {
                                                    ForbidDeskTopAppInfo forbidDeskTopAppInfo = new ForbidDeskTopAppInfo(apkName, deskTopAppCnNameList, isOpen.booleanValue());
                                                    forbidDesktopAppBlackMapTemp.put(apkName, forbidDeskTopAppInfo);
                                                }
                                            }
                                        } else {
                                            adbUninstallBlackListTemp = adbUninstallBlackListTemp2;
                                            idleOptimizePackageListTemp = idleOptimizePackageListTemp2;
                                            if ("isForbidBrushInstallShowToast".equals(name)) {
                                                String value11 = parser.getAttributeValue(null, "name");
                                                if (DEBUG_FOR_FB_APL) {
                                                    VSlog.i(TAG, " is forbid install showToast?" + value11);
                                                }
                                                if (value11 != null) {
                                                    synchronized (this.mForbidObject) {
                                                        this.mIsForbidBrushInstallShowToast = Boolean.parseBoolean(value11);
                                                    }
                                                }
                                            } else if ("forbidUsbBrushAppWarningToast".equals(name)) {
                                                synchronized (this.mForbidObject) {
                                                    this.mForbidUsbBrushAppWarningToast = parser.getAttributeValue(null, "name");
                                                }
                                            } else if ("forbidBrushToolsOverTime".equals(name)) {
                                                String value12 = parser.getAttributeValue(null, "name");
                                                if (this.DEBUG_FOR_ALL) {
                                                    VSlog.i(TAG, " forbidBrushTools overtime " + value12);
                                                }
                                                if (value12 != null) {
                                                    try {
                                                        synchronized (this.mForbidObject) {
                                                            this.mForbidBrushToolsOverTime = Long.parseLong(value12);
                                                        }
                                                    } catch (Exception e7) {
                                                        VSlog.w(TAG, "exception1 " + e7.toString());
                                                    }
                                                }
                                            } else if ("forbidDestTopAppOverTime".equals(name)) {
                                                String value13 = parser.getAttributeValue(null, "name");
                                                if (this.DEBUG_FOR_ALL) {
                                                    VSlog.i(TAG, " forbidBrush DestTop app overtime " + value13);
                                                }
                                                if (value13 != null) {
                                                    try {
                                                        synchronized (this.mForbidObject) {
                                                            this.mForbidDestTopAppOverTime = Long.parseLong(value13);
                                                        }
                                                    } catch (Exception e8) {
                                                        VSlog.w(TAG, "exception2 " + e8.toString());
                                                    }
                                                }
                                            } else if ("isCollectLogToLocalOpen".equals(name)) {
                                                String value14 = parser.getAttributeValue(null, "name");
                                                if (this.DEBUG_FOR_ALL) {
                                                    VSlog.i(TAG, " vcd log is open, " + value14);
                                                }
                                                if (value14 != null) {
                                                    try {
                                                        synchronized (this.mLogInfoLocalLock) {
                                                            VCD_INFO_TO_LOCAL_OPEN = Boolean.parseBoolean(value14);
                                                        }
                                                    } catch (Exception e9) {
                                                        VSlog.w(TAG, "log open excp,  " + e9.toString());
                                                    }
                                                }
                                            } else if ("collectLogMaxRecordCount".equals(name)) {
                                                String value15 = parser.getAttributeValue(null, "name");
                                                if (this.DEBUG_FOR_ALL) {
                                                    VSlog.i(TAG, " max record count, " + value15);
                                                }
                                                if (value15 != null) {
                                                    try {
                                                        synchronized (this.mLogInfoLocalLock) {
                                                            DEFAULT_MAX_RECORD_COUNT = Integer.parseInt(value15);
                                                        }
                                                    } catch (Exception e10) {
                                                        VSlog.w(TAG, "max count excp, " + e10.toString());
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    eventCode2 = parser.next();
                                    pullFactory = pullFactory2;
                                    adbUninstallBlackListTemp3 = adbUninstallBlackListTemp;
                                    idleOptimizePackageListTemp2 = idleOptimizePackageListTemp;
                                    break;
                                case 3:
                                    parser.getName().equals("package");
                                    idleOptimizePackageListTemp = idleOptimizePackageListTemp2;
                                    adbUninstallBlackListTemp = adbUninstallBlackListTemp3;
                                    eventCode2 = parser.next();
                                    pullFactory = pullFactory2;
                                    adbUninstallBlackListTemp3 = adbUninstallBlackListTemp;
                                    idleOptimizePackageListTemp2 = idleOptimizePackageListTemp;
                            }
                        }
                    } catch (IOException ioe) {
                        ioe.printStackTrace();
                        if (inputStream != null) {
                            inputStream.close();
                        }
                    }
                } catch (XmlPullParserException e11) {
                    e11.printStackTrace();
                    if (inputStream != null) {
                        inputStream.close();
                    }
                }
            } finally {
            }
        } catch (Exception e12) {
            e12.printStackTrace();
        }
    }

    class VivoLogReceiver extends BroadcastReceiver {
        public VivoLogReceiver() {
            IntentFilter filter = new IntentFilter();
            filter.addAction(VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED);
            VivoPmsUtils.this.mContext.registerReceiver(this, filter, 2);
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            boolean logCtrl = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
            PackageManagerService.IS_LOG_CTRL_OPEN = logCtrl;
            PackageManagerService.DEBUG = logCtrl;
            PackageManagerService.DEBUG_INSTALL = logCtrl;
            PackageManagerService.DEBUG_REMOVE = logCtrl;
            PackageManagerService.DEBUG_UPGRADE = logCtrl;
            VivoPmsUtils.DEBUG = logCtrl;
            VSlog.d(VivoPmsUtils.TAG, "VivoLogReceiver  log.ctrl:" + logCtrl + " printLog " + PackageManagerService.IS_LOG_CTRL_OPEN);
        }
    }

    int preCheckUidPermission(String permName, int uid) {
        if (PackageManagerService.DEBUG_FOR_ALL) {
            VSlog.d(TAG, "preCheckUidPermission  " + permName + " uid:" + uid + " bootDone:" + mDeviceBootComplete + " AdbSimulate:" + this.mIsSettingAllowAdbSimulateInput + " adbShelPro:" + ADB_SHELL_SIMULATE_PROP + " isMonkey:" + this.mIsMonkeyTest);
        }
        if (!mDeviceBootComplete || uid != 2000 || !INTERCEPT_SHELL_PERMISSION_LIST.contains(permName)) {
            return 0;
        }
        if (this.mIsSettingAllowAdbSimulateInput || this.mIsMonkeyTest || ADB_SHELL_SIMULATE_PROP) {
            if (DEBUG) {
                VSlog.w(TAG, "preCheckUidPermission special Test will return allow   " + this.mIsSettingAllowAdbSimulateInput + " " + ADB_SHELL_SIMULATE_PROP);
            }
            return 0;
        }
        if (checkDeviceIsRuWeiOrNetEntry()) {
            return 0;
        }
        if (DEBUG) {
            VSlog.d(TAG, "Not allow " + uid + " to use " + permName + " " + ADB_SHELL_SIMULATE_PROP);
            return -100;
        }
        return -100;
    }

    private boolean checkDeviceIsRuWeiOrNetEntry() {
        boolean isRW = false;
        if (OP_ENTRY.contains("RW") || OP_ENTRY.equals("CMCC") || OP_ENTRY.equals("CTCC") || OP_ENTRY.equals("UNICOM")) {
            isRW = true;
        }
        if (isRW || FEATURE_FOR_NET || PackageManagerService.DEBUG_FOR_ALL) {
            VSlog.d(TAG, "Rw: " + OP_ENTRY + " netlock:" + FEATURE_FOR_NET + " result :" + (isRW || FEATURE_FOR_NET));
        }
        return isRW || FEATURE_FOR_NET;
    }

    private void registerSettingsObsever() {
        String adbSimulateInit = SystemProperties.get("persist.sys.adb.simulate.ic", "unknow");
        VSlog.i(TAG, "registerSettingsObsever  adbSimulateInit " + adbSimulateInit);
        if (!"true".equals(adbSimulateInit)) {
            VSlog.i(TAG, "registerSettingsObsever will set prop  *.simulate.ic true");
            SystemProperties.set("persist.sys.adb.simulate.ic", "true");
        }
        Settings.Secure.putInt(this.mContext.getContentResolver(), "vivo_monkey_test", 0);
        Handler handler = null;
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor("vivo_monkey_test"), true, new ContentObserver(handler) { // from class: com.android.server.pm.VivoPmsUtils.2
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                VivoPmsUtils.this.mIsMonkeyTest = Settings.Secure.getInt(VivoPmsUtils.this.mContext.getContentResolver(), "vivo_monkey_test", 0) == 1;
                VSlog.i(VivoPmsUtils.TAG, "Observer change, Is special test  ? " + VivoPmsUtils.this.mIsMonkeyTest);
            }
        }, -1);
        this.mIsSettingAllowAdbSimulateInput = Settings.Secure.getInt(this.mContext.getContentResolver(), "vivo_adb_simulate_input", 0) == 1;
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor("vivo_adb_simulate_input"), true, new ContentObserver(handler) { // from class: com.android.server.pm.VivoPmsUtils.3
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                VivoPmsUtils.this.mIsSettingAllowAdbSimulateInput = Settings.Secure.getInt(VivoPmsUtils.this.mContext.getContentResolver(), "vivo_adb_simulate_input", 0) == 1;
                VSlog.i(VivoPmsUtils.TAG, "Observer change, Is allow adb simulate input  ? " + VivoPmsUtils.this.mIsSettingAllowAdbSimulateInput);
            }
        }, -1);
    }

    boolean InitBuiltIn3PartAppPathFromDataVivoAppsIfNeed(String oemName, String path) throws Exception {
        String defaultNewBuiltInApkPath = null;
        if (oemName != null && !oemName.equals("unknow")) {
            String appsOemList = "apps_" + oemName + ".list";
            VSlog.i(TAG, "oemName:" + oemName + " path:" + appsOemList);
            try {
                File appsOemListFile = new File(path + "/" + appsOemList);
                if (appsOemListFile.exists()) {
                    defaultNewBuiltInApkPath = appsOemListFile.getAbsolutePath();
                    VSlog.w(TAG, "apps list file path " + defaultNewBuiltInApkPath);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "ee1 " + e.toString());
            }
            if (defaultNewBuiltInApkPath == null) {
                try {
                    defaultNewBuiltInApkPath = findBuiltInAppListAbsolutePath("/data/vivo-apps");
                } catch (Exception e2) {
                    VSlog.e(TAG, "ee1 " + e2.toString());
                }
            }
            if (defaultNewBuiltInApkPath != null) {
                backupBuiltInAppList(appsOemList);
            }
        }
        if (defaultNewBuiltInApkPath == null) {
            File defaultNewPath = new File(path + "/apps.list");
            VSlog.w(TAG, "oemApk list not exist, use default " + defaultNewPath);
            if (defaultNewPath.exists()) {
                defaultNewBuiltInApkPath = defaultNewPath.getAbsolutePath();
                backupBuiltInAppList("apps.list");
            }
        }
        VSlog.i(TAG, oemName + " " + path + " apkListAbsolutePath:" + defaultNewBuiltInApkPath);
        if (defaultNewBuiltInApkPath != null) {
            File defaultNewBuiltInApkFile = new File(defaultNewBuiltInApkPath);
            if (defaultNewBuiltInApkFile.exists()) {
                try {
                    InitBuiltIn3PartAppPathListInner(defaultNewBuiltInApkFile);
                } catch (Exception e3) {
                }
            } else {
                VSlog.i(TAG, "#### " + defaultNewBuiltInApkFile + " not exist.");
            }
        } else {
            VSlog.w(TAG, "" + path + " is Not exist!");
        }
        if (oemName != null && !oemName.equals("unknow") && !is3PartAppListAvailable()) {
            this.mBuiltIn3PartAppPathList.clear();
            this.mBuiltIn3PartApkNameList.clear();
            InitBuiltIn3PartAppPathListInnerFromBackup(oemName);
        }
        if (this.mBuiltIn3PartAppPathList.isEmpty()) {
            this.mBuiltIn3PartApkNameList.clear();
            InitBuiltIn3PartAppPathListFiles();
        }
        if (this.mBuiltIn3PartAppPathList.size() > 0) {
            return true;
        }
        return false;
    }

    private void backupBuiltInAppList(String appsList) throws Exception {
        File appsBackup = new File("/data/system/" + appsList + ".bak");
        if (!appsBackup.exists()) {
            copyFile(new File("/data/vivo-apps/" + appsList), appsBackup);
            VSlog.w(TAG, "backup oemApk list.");
        }
    }

    private boolean is3PartAppListAvailable() {
        if (this.mBuiltIn3PartAppPathList.size() <= 0) {
            return false;
        }
        Iterator<String> it = this.mBuiltIn3PartAppPathList.iterator();
        while (it.hasNext()) {
            String app = it.next();
            if (!app.endsWith(Dmgen.APK_FILE_EXTENSION)) {
                return false;
            }
        }
        return true;
    }

    private void InitBuiltIn3PartAppPathListInnerFromBackup(String oemName) {
        String appsOemListBackup = "/data/system/apps_" + oemName + ".list.bak";
        File appsBackupFile = new File(appsOemListBackup);
        if (!appsBackupFile.exists()) {
            appsBackupFile = new File("/data/system/apps.list.bak");
        }
        if (appsBackupFile.exists()) {
            try {
                VSlog.w(TAG, "get oem apps from back file .");
                InitBuiltIn3PartAppPathListInner(appsBackupFile);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void InitBuiltIn3PartAppPathListFiles() {
        File[] fileList;
        File appListFile = new File("/data/vivo-apps");
        if (appListFile.exists() && appListFile.isDirectory() && (fileList = appListFile.listFiles()) != null) {
            for (File fileTemp : fileList) {
                VSlog.i(TAG, "#check# " + fileTemp);
                if (fileTemp != null && fileTemp.isDirectory()) {
                    String fileName = fileTemp.getName();
                    this.mBuiltIn3PartApkNameList.add(fileName);
                    VSlog.i(TAG, "find apkname:" + fileName);
                    File[] apkList = fileTemp.listFiles();
                    if (apkList != null) {
                        for (File apkFile : apkList) {
                            String fileName2 = apkFile.getName();
                            if (fileName2.endsWith(Dmgen.APK_FILE_EXTENSION)) {
                                this.mBuiltIn3PartAppPathList.add(fileName2);
                                VSlog.i(TAG, "find apk:" + fileName2);
                            }
                        }
                    }
                }
            }
        }
    }

    private void copyFile(File src, File dest) throws Exception {
        BufferedWriter writer = null;
        BufferedReader reader = null;
        try {
            try {
                writer = new BufferedWriter(new FileWriter(dest));
                reader = new BufferedReader(new FileReader(src));
                while (true) {
                    String lineStr = reader.readLine();
                    if (lineStr == null) {
                        break;
                    }
                    writer.write(lineStr);
                    writer.newLine();
                    writer.flush();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        } finally {
            VivoIoUtils.closeQuietly(reader);
            VivoIoUtils.closeQuietly(writer);
        }
    }

    private String findBuiltInAppListAbsolutePath(String findPath) {
        File[] fileList;
        String fileName;
        File appListFile = new File(findPath);
        if (appListFile.exists() && (fileList = appListFile.listFiles()) != null) {
            for (File fileTemp : fileList) {
                VSlog.i(TAG, "#check# " + fileTemp);
                if (fileTemp != null && !fileTemp.isDirectory() && (fileName = fileTemp.getName()) != null && fileName.endsWith(".list") && fileName.startsWith("apps") && !"apps.list".equals(fileName)) {
                    VSlog.i(TAG, "find " + fileName);
                    return fileTemp.getAbsolutePath();
                }
            }
        }
        VSlog.w(TAG, "Not found apps_*.list in /data/vivo-apps");
        return null;
    }

    ArrayList<String> getBuiltIn3PartAppPkgNameList() {
        return this.mBuiltIn3PartApkNameList;
    }

    /* JADX WARN: Removed duplicated region for block: B:52:0x0209  */
    /* JADX WARN: Removed duplicated region for block: B:57:0x01eb A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void InitBuiltIn3PartAppPathList() {
        /*
            Method dump skipped, instructions count: 550
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.pm.VivoPmsUtils.InitBuiltIn3PartAppPathList():void");
    }

    private void InitBuiltIn3PartAppPathListInner(File file) throws IOException {
        if (DEBUG) {
            VSlog.i(TAG, "init app_path " + file);
        }
        BufferedReader reader = null;
        try {
            try {
                try {
                    reader = new BufferedReader(new FileReader(file));
                    while (true) {
                        String apkPathTemp = reader.readLine();
                        if (apkPathTemp == null) {
                            break;
                        }
                        if (DEBUG) {
                            VSlog.d(TAG, "#0parser  " + apkPathTemp);
                        }
                        if (apkPathTemp != null && apkPathTemp.length() != 0) {
                            try {
                                parserApkPath(apkPathTemp);
                            } catch (Exception e) {
                            }
                        }
                    }
                    reader.close();
                } catch (Exception e2) {
                    VSlog.e(TAG, "Init buildtIn app path catch exception " + e2.toString());
                    if (reader != null) {
                        reader.close();
                    }
                }
            } catch (Exception e3) {
            }
            if (DEBUG) {
                VSlog.d(TAG, "appPath:" + this.mBuiltIn3PartAppPathList + " \n appName:" + this.mBuiltIn3PartApkNameList);
            }
        } catch (Throwable th) {
            if (0 != 0) {
                try {
                    reader.close();
                } catch (Exception e4) {
                }
            }
            throw th;
        }
    }

    private void parserApkPath(String apkPath) {
        if (apkPath == null) {
            VSlog.w(TAG, "## path is null!");
            return;
        }
        String[] pathStr = apkPath.split(" ");
        if (pathStr != null && pathStr.length > 0) {
            String apkPathTemp = pathStr[0];
            if (DEBUG) {
                VSlog.d(TAG, "#1parser  apkPathTemp " + apkPathTemp);
            }
            if (apkPathTemp != null && apkPathTemp.contains("/")) {
                String[] apkInfoStr = apkPathTemp.split("\\/");
                if (apkInfoStr != null && apkInfoStr.length == 2) {
                    if (DEBUG) {
                        VSlog.d(TAG, "##1 apkPathTemp " + apkPathTemp + " pkgName :" + apkInfoStr[0] + ", Add to list apkName:" + apkInfoStr[1]);
                    }
                    this.mBuiltIn3PartAppPathList.add(apkInfoStr[1]);
                    this.mBuiltIn3PartApkNameList.add(apkInfoStr[0]);
                    return;
                }
                return;
            }
            if (DEBUG) {
                VSlog.d(TAG, "###1 apkPathTemp:" + apkPathTemp);
            }
            if (apkPathTemp != null && apkPathTemp.length() > 0) {
                this.mBuiltIn3PartAppPathList.add(apkPathTemp);
            }
        }
    }

    private void parseSpecialApkPath(String apkPath) {
        File[] appFilesLoop1;
        File[] appFilesLoop2;
        if (apkPath == null) {
            VSlog.w(TAG, "Special path " + apkPath + " not exist!");
            return;
        }
        File specialAppFile = new File(apkPath);
        if (!specialAppFile.exists() || (appFilesLoop1 = specialAppFile.listFiles()) == null) {
            return;
        }
        for (File fileLoop1Temp : appFilesLoop1) {
            if (fileLoop1Temp != null && fileLoop1Temp.isDirectory() && (appFilesLoop2 = fileLoop1Temp.listFiles()) != null) {
                for (File fileLoop2Temp : appFilesLoop2) {
                    if (fileLoop2Temp != null) {
                        String apkFilePath = fileLoop2Temp.getAbsolutePath();
                        if (apkFilePath.endsWith("apk")) {
                            String[] apkInfos = apkFilePath.split("\\/");
                            if (apkInfos != null && apkInfos.length > 1) {
                                int max = apkInfos.length;
                                this.mBuiltIn3PartAppPathList.add(apkInfos[max - 1]);
                                if (DEBUG) {
                                    VSlog.d(TAG, "Add_special_apk " + apkFilePath);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    ArrayList<String> getBuiltIn3PartAppPathList() {
        return this.mBuiltIn3PartAppPathList;
    }

    static class VSysAppInstallParam {
        int installFlags;
        final IPackageInstallObserver2 observer;
        final String packageName;
        private int result;
        boolean sendingBroadcast = true;
        final int userId;
        final VerificationInfo verificationInfo;

        public VSysAppInstallParam(String packageName, IPackageInstallObserver2 observer, int installFlags, int result, VerificationInfo verificationInfo, int userId) {
            this.packageName = packageName;
            this.observer = observer;
            this.installFlags = installFlags;
            this.result = result;
            this.verificationInfo = verificationInfo;
            this.userId = userId;
        }

        public String toString() {
            StringBuffer sb = new StringBuffer();
            sb.append("" + this.packageName + " " + this.installFlags);
            if (this.verificationInfo.mOriginatingUri != null) {
                sb.append(" oUir:" + this.verificationInfo.mOriginatingUri);
            }
            sb.append(" oUid:" + this.verificationInfo.mOriginatingUid + " installUid:" + this.verificationInfo.mInstallerUid);
            sb.append(" userId:" + this.userId);
            return sb.toString();
        }
    }

    ArrayList<String> initCustomSysAppConfigFromLocal(String configFilePath) {
        if (configFilePath == null) {
            return new ArrayList<>();
        }
        ArrayList<String> customSysAppList = new ArrayList<>();
        File customPrivAppFile = new File(configFilePath, "priv-app");
        if (customPrivAppFile.exists()) {
            try {
                ArrayList<String> tmpList = scanCustomSysAppDir(customPrivAppFile);
                if (tmpList != null && tmpList.size() > 0) {
                    customSysAppList.addAll(tmpList);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "scan " + customPrivAppFile + " catch exception " + e.toString());
            }
        }
        File customSysAppFile = new File(configFilePath, "app");
        if (customSysAppFile.exists()) {
            try {
                ArrayList<String> tmpList2 = scanCustomSysAppDir(customSysAppFile);
                if (tmpList2 != null && tmpList2.size() > 0) {
                    customSysAppList.addAll(tmpList2);
                }
            } catch (Exception e2) {
                VSlog.e(TAG, "scan " + customSysAppFile + " catch exception " + e2.toString());
            }
        }
        if (DEBUG) {
            VSlog.d(TAG, "init_custom_app " + customSysAppList);
        }
        return customSysAppList;
    }

    ArrayList<String> scanCustomSysAppDir(File appFileDir) {
        File[] files = appFileDir.listFiles();
        if (!ArrayUtils.isEmpty(files)) {
            return null;
        }
        VLog.d(TAG, "No files in app dir " + appFileDir);
        return null;
    }

    void sendApkInstalledBroadcast(boolean isInstallSilence, String installerPkg, String installerVersion, String pkgName, boolean isUpdate, String extra, DeviceBootInfo deviceBootInfo) {
        InstallApkBaseInfo installApkInfo = new InstallApkBaseInfo(isInstallSilence, installerPkg, installerVersion, pkgName, isUpdate, extra, deviceBootInfo);
        Message msg = this.mPkmsUtilsHandler.obtainMessage(2000);
        msg.obj = installApkInfo;
        this.mPkmsUtilsHandler.sendMessage(msg);
    }

    /* JADX WARN: Multi-variable type inference failed */
    void sendApkInstalledBroadcastInner(InstallApkBaseInfo installApkBaseInfo) throws Resources.NotFoundException, PackageManager.NameNotFoundException, IOException {
        long installApkNextSeqNumber;
        if (installApkBaseInfo.isUpdate) {
            installApkNextSeqNumber = getUpdateApkNextSeqNumber();
        } else {
            installApkNextSeqNumber = getInstallApkNextSeqNumber();
        }
        String strBuildApkInstallExtraInfo = buildApkInstallExtraInfo(installApkBaseInfo.isInstallSilence, installApkBaseInfo.extra, installApkNextSeqNumber, installApkBaseInfo.isUpdate);
        String packageCNName = getPackageCNName(installApkBaseInfo.pkgName);
        Bundle bundle = new Bundle(1);
        bundle.putLong("bootElapsedTime", installApkBaseInfo.deviceBootInfo.bootElapsedTime);
        bundle.putInt("bootCount", installApkBaseInfo.deviceBootInfo.bootCount);
        bundle.putString("installerPkg", installApkBaseInfo.installerPkg);
        bundle.putString("installerVersion", installApkBaseInfo.installerVersion);
        bundle.putString(VBoostConstants.BUNDLE_KEY_PKG_NAME, installApkBaseInfo.pkgName);
        bundle.putString("pkgCNName", packageCNName);
        bundle.putInt("isUpdate", installApkBaseInfo.isUpdate ? 1 : 0);
        bundle.putString("extra", strBuildApkInstallExtraInfo);
        Intent intent = new Intent("vivo.intent.action.PACKAGE_INSTALLED");
        intent.addFlags(VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        intent.setPackage(VivoSuperXNotificationManager.ASSIST_PKG);
        String deviceNetworkType = VivoPmsCommonUtils.getDeviceNetworkType(DEBUG, this.mContext);
        String dd = readDD();
        Intent intent2 = new Intent("vivo.intent.action.BEHAVIOR_APPSTORE_PACKAGE_INSTALLED");
        intent2.addFlags(VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        intent2.setPackage("com.bbk.appstore");
        String packageCNName2 = getPackageCNName(installApkBaseInfo.installerPkg);
        HashMap<String, String> packageVersionInfo = getPackageVersionInfo(installApkBaseInfo.pkgName);
        HashMap<String, String> packageVersionInfo2 = getPackageVersionInfo(installApkBaseInfo.installerPkg);
        HashMap map = new HashMap();
        map.put("pTV", "v1");
        map.put("bET", "" + installApkBaseInfo.deviceBootInfo.bootElapsedTime);
        map.put("bCt", "" + installApkBaseInfo.deviceBootInfo.bootCount);
        map.put("ctT", formatDate(System.currentTimeMillis()));
        map.put("dID", dd);
        map.put("ipN", installApkBaseInfo.installerPkg);
        map.put("ipCN", packageCNName2);
        map.put("ipVN", installApkBaseInfo.installerVersion);
        map.put("ipVC", packageVersionInfo2.get("versionCode"));
        map.put(VivoPmsABUpgradeUtil.INSTRUCTIONS_UPDATE, "" + (installApkBaseInfo.isUpdate ? 1 : 0));
        map.put("seqN", "" + installApkNextSeqNumber);
        map.put("pN", installApkBaseInfo.pkgName);
        map.put("pCN", packageCNName);
        map.put("pVC", packageVersionInfo.get("versionCode"));
        map.put("pVN", packageVersionInfo.get("versionName"));
        map.put("si", installApkBaseInfo.isInstallSilence ? "1" : "0");
        map.put("nt", deviceNetworkType);
        map.put("asiMod", isAccessibilityEnable(this.mContext, installApkBaseInfo.installerPkg) ? "1" : "0");
        bundle.putSerializable("hashMap", map);
        intent2.putExtras(bundle);
        VSlog.i(TAG, installApkBaseInfo.toString());
        this.mContext.sendBroadcastAsUser(intent2, UserHandle.ALL, "android.permission.INSTALL_PACKAGES");
        this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL, "android.permission.INSTALL_PACKAGES");
        writeInstallApkLog(installApkBaseInfo.isInstallSilence, installApkBaseInfo.installerPkg, installApkBaseInfo.installerVersion, installApkBaseInfo.pkgName, installApkBaseInfo.isUpdate, strBuildApkInstallExtraInfo, installApkBaseInfo.deviceBootInfo, installApkNextSeqNumber, deviceNetworkType, dd, packageCNName);
    }

    void sendApkUnInstalledBroadcast(String uninstallerPkg, String pkgName, String pkgVersion, long firstInstallTime, long lastUpdateTime, int returnCode, String extra, DeviceBootInfo deviceBootInfo) {
        UnInstallApkBaseInfo unInstallApkInfo = new UnInstallApkBaseInfo(uninstallerPkg, pkgName, pkgVersion, firstInstallTime, lastUpdateTime, returnCode, extra, deviceBootInfo);
        Message msg = this.mPkmsUtilsHandler.obtainMessage(2001);
        msg.obj = unInstallApkInfo;
        this.mPkmsUtilsHandler.sendMessage(msg);
    }

    void sendApkUnInstalledBroadcastInner(UnInstallApkBaseInfo apkInfo) throws Resources.NotFoundException, PackageManager.NameNotFoundException, IOException {
        Intent myIntent;
        long unInstallSeq = getUnInstallApkNextSeqNumber();
        String extraTemp = buildApkUninstallExtraInfo(apkInfo.extra, unInstallSeq);
        Bundle myExtras = new Bundle(1);
        myExtras.putLong("bootElapsedTime", apkInfo.deviceBootInfo.bootElapsedTime);
        myExtras.putInt("bootCount", apkInfo.deviceBootInfo.bootCount);
        myExtras.putString("uninstallerPkg", apkInfo.uninstallerPkg);
        myExtras.putString(VBoostConstants.BUNDLE_KEY_PKG_NAME, apkInfo.pkgName);
        myExtras.putString("pkgVersion", apkInfo.pkgVersion);
        myExtras.putLong("firstInstallTime", apkInfo.firstInstallTime);
        myExtras.putLong("lastUpdateTime", apkInfo.lastUpdateTime);
        myExtras.putInt("returnCode", apkInfo.returnCode);
        myExtras.putString("extra", extraTemp);
        Intent myIntent2 = new Intent("vivo.intent.action.PACKAGE_UNINSTALLED");
        myIntent2.addFlags(VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        myIntent2.setPackage("com.vivo.aiengine");
        String netType = VivoPmsCommonUtils.getDeviceNetworkType(DEBUG, this.mContext);
        String dD = readDD();
        Intent unInstallIntent = new Intent("vivo.intent.action.BEHAVIOR_APPSTORE_PACKAGE_UNINSTALLED");
        unInstallIntent.addFlags(VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        unInstallIntent.setPackage("com.bbk.appstore");
        String unInstallerCNName = getPackageCNName(apkInfo.uninstallerPkg);
        HashMap<String, String> unInstallerPkgInfoMap = getPackageVersionInfo(apkInfo.uninstallerPkg);
        HashMap<String, String> hashMap = new HashMap<>();
        hashMap.put("pTV", "v1");
        hashMap.put("bET", "" + apkInfo.deviceBootInfo.bootElapsedTime);
        hashMap.put("bCt", "" + apkInfo.deviceBootInfo.bootCount);
        hashMap.put("ctT", "" + formatDate(System.currentTimeMillis()));
        hashMap.put("dID", dD);
        hashMap.put("upN", apkInfo.uninstallerPkg);
        hashMap.put("upCN", unInstallerCNName);
        hashMap.put("upVN", unInstallerPkgInfoMap.get("versionName"));
        hashMap.put("upVC", unInstallerPkgInfoMap.get("versionCode"));
        hashMap.put("seqN", "" + unInstallSeq);
        hashMap.put("pN", apkInfo.pkgName);
        hashMap.put("pVN", apkInfo.pkgVersion);
        hashMap.put("nt", netType);
        hashMap.put("fit", "" + apkInfo.firstInstallTime);
        hashMap.put("lut", "" + apkInfo.lastUpdateTime);
        HashMap<String, String> extraHashMap = parserUninstallApkExtraInfo(apkInfo.extra);
        hashMap.put("bInApp", extraHashMap.get("bInApp"));
        hashMap.put("sysCApp", extraHashMap.get("sysCApp"));
        hashMap.put("who", "system");
        myExtras.putSerializable("hashMap", hashMap);
        unInstallIntent.putExtras(myExtras);
        VSlog.i(TAG, apkInfo.toString());
        if ("com.android.packageinstaller".equals(apkInfo.uninstallerPkg)) {
            VSlog.i(TAG, "Do not send br.");
            myIntent = myIntent2;
        } else {
            this.mContext.sendBroadcastAsUser(unInstallIntent, UserHandle.ALL, "android.permission.DELETE_PACKAGES");
            myIntent = myIntent2;
            this.mContext.sendBroadcastAsUser(myIntent, UserHandle.ALL, "android.permission.DELETE_PACKAGES");
        }
        writeUnInstallApkLTL(apkInfo.uninstallerPkg, apkInfo.pkgName, apkInfo.pkgVersion, apkInfo.firstInstallTime, apkInfo.lastUpdateTime, apkInfo.returnCode, extraTemp, apkInfo.deviceBootInfo, unInstallSeq, netType, dD);
    }

    private String buildApkInstallExtraInfo(boolean isInstallSilence, String extra, long seqNum, boolean isUpdate) {
        HashMap<String, String> aMap = new HashMap<>();
        aMap.put("adb_input", this.mIsSettingAllowAdbSimulateInput ? "1" : "0");
        aMap.put("silentI", isInstallSilence ? "1" : "0");
        if (isUpdate) {
            aMap.put("updateSeqNum", "" + seqNum);
        } else {
            aMap.put("installSeqNum", "" + seqNum);
        }
        aMap.put("extra", extra);
        if (PackageManagerService.DEBUG_FOR_ALL) {
            VSlog.d(TAG, "aMap:" + aMap);
        }
        return aMap.toString();
    }

    private String buildApkUninstallExtraInfo(String extra, long seqNum) {
        VSlog.i(TAG, "extra1:" + extra + " " + seqNum);
        String str = extra + "delSeqNum=" + seqNum + "\t";
        return str;
    }

    private String getPackageCNName(String pkgName) throws Resources.NotFoundException {
        PackageManager packageManager = this.mContext.getPackageManager();
        AssetManager am = null;
        try {
            try {
                ApplicationInfo appInfo = packageManager.getApplicationInfo(pkgName, 4096);
                if (appInfo != null) {
                    am = new AssetManager();
                    am.addAssetPath(appInfo.publicSourceDir);
                    Resources res = new Resources(am, null, null);
                    pkgName = res.getString(appInfo.labelRes);
                }
            } catch (Exception e) {
                VSlog.w(TAG, "check " + pkgName + " cnName," + e.toString());
                if (am != null) {
                }
            }
            return pkgName;
        } finally {
            if (am != null) {
                am.close();
            }
        }
    }

    private HashMap<String, String> getPackageVersionInfo(String pkgName) throws PackageManager.NameNotFoundException {
        PackageInfo pkgInfo;
        HashMap<String, String> pkgInfoMap = new HashMap<>(4);
        pkgInfoMap.put("versionCode", "unknow");
        pkgInfoMap.put("versionName", "unknow");
        PackageManager packageManager = this.mContext.getPackageManager();
        try {
            pkgInfo = packageManager.getPackageInfo(pkgName, 0);
        } catch (Exception e) {
            VSlog.w(TAG, "check " + pkgName + " cnName," + e.toString());
        }
        if (pkgInfo != null) {
            pkgInfoMap.put("versionCode", "" + pkgInfo.versionCode);
            pkgInfoMap.put("versionName", pkgInfo.versionName);
            VSlog.i(TAG, "pkgInfoMap:" + pkgInfoMap);
            return pkgInfoMap;
        }
        return pkgInfoMap;
    }

    private HashMap<String, String> parserUninstallApkExtraInfo(String extra) {
        String[] strArr1;
        String[] strArr2;
        HashMap<String, String> map = new HashMap<>(4);
        map.put("bInApp", "false");
        map.put("sysCApp", "false");
        if (TextUtils.isEmpty(extra)) {
            return map;
        }
        try {
            strArr1 = extra.split("\\t");
        } catch (Exception e) {
            VSlog.w(TAG, "parse extra," + e.toString());
        }
        if (strArr1 != null && strArr1.length >= 2) {
            for (String strTemp : strArr1) {
                if (!TextUtils.isEmpty(strTemp) && (strArr2 = strTemp.split("=")) != null && strArr2.length >= 2) {
                    if ("builtInApp".equals(strArr2[0])) {
                        map.put("bInApp", strArr2[1]);
                    } else if ("sysCustomApp".equals(strArr2[1])) {
                        map.put("sysCApp", strArr2[1]);
                    }
                }
            }
            return map;
        }
        return map;
    }

    private boolean isAccessibilityEnable(Context context, String installerPkg) {
        if (TextUtils.isEmpty(installerPkg)) {
            return false;
        }
        boolean find = false;
        boolean accessibilityEnabled = Settings.Secure.getInt(context.getContentResolver(), "accessibility_enabled", 0) == 1;
        if (accessibilityEnabled) {
            String enabledServicesStr = getEnabledServicesFromSettings(this.mContext, UserHandle.myUserId());
            if (TextUtils.isEmpty(enabledServicesStr)) {
                VSlog.i(TAG, installerPkg + " not open .");
                return false;
            }
            List<AccessibilityServiceInfo> serviceInfos = AccessibilityManager.getInstance(context).getInstalledAccessibilityServiceList();
            int serviceInfoCount = serviceInfos.size();
            VSlog.i(TAG, "serviceInfoCount:" + serviceInfoCount + " enabledServicesStr:" + enabledServicesStr);
            int i = 0;
            while (true) {
                if (i >= serviceInfoCount) {
                    break;
                }
                AccessibilityServiceInfo serviceInfo = serviceInfos.get(i);
                ResolveInfo resolveInfo = serviceInfo.getResolveInfo();
                VSlog.d(TAG, "resolveInfo:" + resolveInfo);
                if (resolveInfo != null && resolveInfo.serviceInfo != null) {
                    if (installerPkg.equals(resolveInfo.serviceInfo.packageName)) {
                        if (enabledServicesStr.contains(installerPkg)) {
                            find = true;
                        }
                    } else {
                        find = false;
                    }
                }
                i++;
            }
        }
        VSlog.i(TAG, "" + installerPkg + " " + find + " " + accessibilityEnabled);
        return find;
    }

    private String getEnabledServicesFromSettings(Context context, int userId) {
        String enabledServicesSetting = Settings.Secure.getStringForUser(context.getContentResolver(), "enabled_accessibility_services", userId);
        return enabledServicesSetting;
    }

    static DeviceBootInfo parserDeviceBootInfoFromProp() throws NumberFormatException {
        DeviceBootInfo deviceBootInfo = new DeviceBootInfo(-1, -1L);
        try {
            String restoredValue = SystemProperties.get("persist.sys.device.run.time", "0,0");
            int bootCount = Integer.parseInt(restoredValue.substring(0, restoredValue.indexOf(VivoWmsFoldUiUtil.COMMA_SEPARATOR)));
            long curRunningTime = SystemClock.elapsedRealtime() / 1000;
            long bootElapsedTime = Long.parseLong(restoredValue.substring(restoredValue.indexOf(VivoWmsFoldUiUtil.COMMA_SEPARATOR) + 1)) + curRunningTime;
            deviceBootInfo.bootCount = bootCount;
            deviceBootInfo.bootElapsedTime = bootElapsedTime;
            if (PackageManagerService.DEBUG_FOR_ALL) {
                VSlog.d(TAG, "bootCount:" + bootCount + " bootElapsedTime:" + bootElapsedTime + " subStr1:" + restoredValue.substring(0, restoredValue.indexOf(VivoWmsFoldUiUtil.COMMA_SEPARATOR)) + " subStr2:" + restoredValue.substring(restoredValue.indexOf(VivoWmsFoldUiUtil.COMMA_SEPARATOR) + 1));
            }
        } catch (Exception e) {
            VSlog.e(TAG, "parser prop catch exception, " + e.toString());
        }
        return deviceBootInfo;
    }

    static class DeviceBootInfo {
        int bootCount;
        long bootElapsedTime;

        public DeviceBootInfo() {
            this.bootCount = -1;
            this.bootElapsedTime = -1L;
        }

        public DeviceBootInfo(int bootCount, long bootElapsedTime) {
            this.bootCount = -1;
            this.bootElapsedTime = -1L;
            this.bootCount = bootCount;
            this.bootElapsedTime = bootElapsedTime;
        }
    }

    class InstallApkBaseInfo {
        DeviceBootInfo deviceBootInfo;
        String extra;
        String installerPkg;
        String installerVersion;
        boolean isInstallSilence;
        boolean isUpdate;
        String pkgName;

        public InstallApkBaseInfo() {
        }

        public InstallApkBaseInfo(boolean isInstallSilence, String installerPkg, String installerVersion, String pkgName, boolean isUpdate, String extra, DeviceBootInfo deviceBootInfo) {
            this.isInstallSilence = isInstallSilence;
            this.installerPkg = installerPkg;
            this.installerVersion = installerVersion;
            this.pkgName = pkgName;
            this.isUpdate = isUpdate;
            this.extra = extra;
            this.deviceBootInfo = deviceBootInfo;
        }

        public String toString() {
            return this.installerPkg + " install " + this.pkgName + " ";
        }
    }

    class UnInstallApkBaseInfo {
        DeviceBootInfo deviceBootInfo;
        String extra;
        long firstInstallTime;
        long lastUpdateTime;
        String pkgName;
        String pkgVersion;
        int returnCode;
        String uninstallerPkg;

        public UnInstallApkBaseInfo() {
        }

        public UnInstallApkBaseInfo(String uninstallerPkg, String pkgName, String pkgVersion, long firstInstallTime, long lastUpdateTime, int returnCode, String extra, DeviceBootInfo deviceBootInfo) {
            this.uninstallerPkg = uninstallerPkg;
            this.pkgName = pkgName;
            this.pkgVersion = pkgVersion;
            this.firstInstallTime = firstInstallTime;
            this.lastUpdateTime = lastUpdateTime;
            this.returnCode = returnCode;
            this.extra = extra;
            this.deviceBootInfo = deviceBootInfo;
        }

        public String toString() {
            return this.uninstallerPkg + " uninstall " + this.pkgName;
        }
    }

    void refreshThirdLauncherPkgNames(final int delayTime) {
        this.mPkmsUtilsHandler.postDelayed(new Runnable() { // from class: com.android.server.pm.VivoPmsUtils.4
            @Override // java.lang.Runnable
            public void run() {
                VSlog.d(VivoPmsUtils.TAG, "refreshThirdLauncherPkgNames delay " + delayTime);
            }
        }, delayTime);
    }

    void InitVivoBlacklistApps() throws IOException {
        File blacklistfile = new File(BLACKLIST_FILE_PATH);
        readVivoBlackList(blacklistfile);
        if (FtBuild.OEM_ALL_IN_ONE_SUPPORT) {
            String oemCustBlackList = "/oem/" + FtBuild.getOemCustName() + "/blackapp.list";
            readVivoBlackList(new File(oemCustBlackList));
        }
        File blacklistfile2 = new File("/data/vivo-apps/blackapp.list");
        readVivoBlackList(blacklistfile2);
        File blacklistfile3 = new File("/data/preload/blackapp.list");
        readVivoBlackList(blacklistfile3);
        String operatorFileName = SystemProperties.get("ro.vgc.cust.name", "") + "_blackapp.list";
        File operatorBlacklistfile = new File("/data/vivo-apps/" + operatorFileName);
        readVivoBlackList(operatorBlacklistfile);
        File operatorBlacklistfile2 = new File("/data/preload/" + operatorFileName);
        readVivoBlackList(operatorBlacklistfile2);
        long memory = Process.getTotalMemory();
        float memoryGb = memory / 1.0E9f;
        VSlog.d(TAG, "memoryGb:" + memoryGb);
        if (memoryGb <= 3.0f || (memoryGb <= 4.0f && SystemProperties.getBoolean("ro.vivo.oem.customize.dramsize", false))) {
            this.mMemoryBlackAppList.addAll(VivoIoUtils.readFileLineList("/system/etc/pms_config/3G_blackapp.list", false, null));
        } else if (memoryGb <= 4.0f) {
            this.mMemoryBlackAppList.addAll(VivoIoUtils.readFileLineList("/system/etc/pms_config/4G_blackapp.list", false, null));
        }
        if (Build.VERSION.DEVICE_INITIAL_SDK_INT >= 34) {
            int totalMem = Math.round(memoryGb);
            VSlog.d(TAG, "totalMem:" + totalMem);
            this.mMemoryBlackAppList.addAll(VivoIoUtils.readFileLineList("/system/etc/pms_config/" + totalMem + "G_blackapp_new.list", false, null));
        }
    }

    private void readVivoBlackList(File blacklistfile) throws IOException {
        if (blacklistfile == null || !blacklistfile.exists()) {
            return;
        }
        if (PackageManagerService.DEBUG_FOR_ALL) {
            VSlog.d(TAG, "black list :" + blacklistfile.getAbsolutePath());
        }
        BufferedReader reader = null;
        try {
            try {
                try {
                    reader = new BufferedReader(new FileReader(blacklistfile));
                    while (true) {
                        String apkPathTemp = reader.readLine();
                        if (apkPathTemp == null) {
                            reader.close();
                            return;
                        }
                        if (DEBUG) {
                            VSlog.d(TAG, "#InitVivoBlacklistApps parser  " + apkPathTemp);
                        }
                        if (apkPathTemp != null && apkPathTemp.length() != 0) {
                            try {
                                parseBlacklistApkPath(apkPathTemp);
                            } catch (Exception e) {
                            }
                        }
                    }
                } catch (Throwable th) {
                    if (reader != null) {
                        try {
                            reader.close();
                        } catch (Exception e2) {
                        }
                    }
                    throw th;
                }
            } catch (Exception e3) {
                VSlog.e(TAG, "InitVivoBlacklistApps catch exception " + e3.toString());
                if (reader != null) {
                    reader.close();
                }
            }
        } catch (Exception e4) {
        }
    }

    private void parseBlacklistApkPath(String apkPath) {
        if (apkPath == null) {
            VSlog.w(TAG, "## parseBlacklistApkPath path is null!");
            return;
        }
        String[] pathStr = apkPath.split("\\s+");
        if (pathStr != null && pathStr.length > 0) {
            if (DEBUG) {
                VSlog.d(TAG, "# parseBlacklistApkPath " + pathStr[0] + " " + pathStr[1]);
            }
            if (pathStr != null && pathStr.length == 2 && pathStr[0] != null && pathStr[1] != null) {
                String blacklistAppDir = pathStr[0];
                String innerFileName = pathStr[1];
                if (DEBUG) {
                    VSlog.d(TAG, "# parseBlacklistApkPath blacklistAppDir:" + blacklistAppDir + " innerFileName:" + innerFileName);
                }
                this.mVivoBlackAppList.add(new VivoBlacklistApps(blacklistAppDir, innerFileName));
            }
        }
    }

    ArrayList<VivoBlacklistApps> getVivoBlackAppList() {
        return this.mVivoBlackAppList;
    }

    class ForbidDeskTopAppInfo {
        boolean mDeskTopAppCnNOpen;
        ArrayList<String> mDeskTopAppCnNameList;
        String mDeskTopAppName;

        public ForbidDeskTopAppInfo(String deskTopAppName, ArrayList<String> desktopAppCnNameList, boolean isOpen) {
            this.mDeskTopAppCnNOpen = false;
            this.mDeskTopAppName = deskTopAppName;
            this.mDeskTopAppCnNameList = desktopAppCnNameList;
            this.mDeskTopAppCnNOpen = isOpen;
        }

        public ForbidDeskTopAppInfo(String deskTopAppName, boolean isOpen) {
            this.mDeskTopAppCnNOpen = false;
            this.mDeskTopAppName = deskTopAppName;
            this.mDeskTopAppCnNOpen = isOpen;
        }

        public String toString() {
            return "apkName:" + this.mDeskTopAppName + " cnName:" + this.mDeskTopAppCnNameList + " open:" + this.mDeskTopAppCnNOpen;
        }
    }

    private void initForbidList() {
        this.mForbidUsbBrushAppWarningToast = String.format(this.mContext.getString(51250214), new Object[0]);
        this.mForbidUsbBrushAppBlackList.add("com.mycheering.onekeyinstall");
        this.mForbidUsbBrushAppBlackList.add("com.droidyuri.installerclient");
        this.mForbidUsbBrushAppBlackList.add("com.droidyuri.installerserver");
        this.mForbidUsbBrushAppBlackList.add("com.service.usbhelper");
        this.mForbidUsbBrushAppBlackList.add("com.shuame.sprite");
        this.mForbidUsbBrushAppBlackList.add("com.ui.usbhelper");
        this.mForbidUsbBrushAppBlackList.add("com.android.media.connect");
        this.mForbidUsbBrushAppBlackList.add("com.android.push.service");
        this.mForbidUsbBrushAppBlackList.add("com.droid.dispatcher");
        this.mForbidUsbBrushAppBlackList.add("com.qjkj.installtool");
        this.mForbidUsbBrushAppBlackList.add("com.oppo.filemanager");
        this.mForbidUsbBrushAppSignatureList.add("");
        this.mForbidDesktopAppBlackMap.put("com.android.newline.spiritlauncher", new ForbidDeskTopAppInfo("com.android.newline.spiritlauncher", false));
        this.mForbidDesktopAppBlackMap.put("com.android.newline.funlauncher", new ForbidDeskTopAppInfo("com.android.newline.funlauncher", false));
        this.mForbidDesktopAppBlackMap.put("com.android.custom.launcher", new ForbidDeskTopAppInfo("com.android.custom.launcher", false));
        this.mForbidDesktopAppBlackMap.put("com.zlove.launcherconfig", new ForbidDeskTopAppInfo("com.zlove.launcherconfig", false));
        this.mForbidDesktopAppBlackMap.put("com.klauncher.vilauncher", new ForbidDeskTopAppInfo("com.klauncher.vilauncher", false));
        this.mForbidDesktopAppBlackMap.put("com.android.launcher8", new ForbidDeskTopAppInfo("com.android.launcher8", false));
        this.mForbidDesktopAppBlackMap.put("com.mycheering.launcher", new ForbidDeskTopAppInfo("com.mycheering.launcher", false));
        this.mForbidDesktopAppBlackMap.put("com.tylauncher.home", new ForbidDeskTopAppInfo("com.tylauncher.home", false));
        this.mForbidDesktopAppBlackMap.put("com.setup.launcher3", new ForbidDeskTopAppInfo("com.setup.launcher3", false));
        this.mForbidDesktopAppBlackMap.put("com.changmi.launcher", new ForbidDeskTopAppInfo("com.changmi.launcher", false));
        this.mForbidDesktopAppBlackMap.put("com.tylauncher.home.v", new ForbidDeskTopAppInfo("com.tylauncher.home.v", false));
        this.mForbidDesktopAppBlackMap.put("com.android.newline.smarthome", new ForbidDeskTopAppInfo("com.android.newline.smarthome", false));
        this.mForbidDesktopAppBlackMap.put("com.android.custom.desktop", new ForbidDeskTopAppInfo("com.android.custom.desktop", false));
        this.mForbidDesktopAppBlackMap.put("com.android.os.launcher", new ForbidDeskTopAppInfo("com.android.os.launcher", false));
        printAllForbidListInfo();
    }

    private void printAllForbidListInfo() {
        if (this.DEBUG_FOR_ALL) {
            VSlog.d(TAG, "isForbidUsbBrushAppByBlack?" + this.mIsForbidUsbBrushAppInstallByBlackList);
            VSlog.d(TAG, "isForbidUsbBrushAppInstallBySignature?" + this.mIsForbidUsbBrushAppInstallBySignature);
            VSlog.d(TAG, "isForbidDesktopAppInstallByBlackMap?" + this.mIsForbidDesktopAppInstallByBlackMap);
            VSlog.d(TAG, "blackApp:" + this.mForbidUsbBrushAppBlackList);
            VSlog.d(TAG, "forbidSigInfo:" + this.mForbidUsbBrushAppSignatureList);
            VSlog.d(TAG, "forbidDesktopApp:" + this.mForbidDesktopAppBlackMap);
            VSlog.d(TAG, "forbidWarningToast#:" + this.mForbidUsbBrushAppWarningToast);
        }
    }

    private void applyParserValueToForbidList(ArrayList<String> brushBlackList, ArrayList<String> brushSigList, HashMap<String, ForbidDeskTopAppInfo> forbidDesktopMap) {
        if (this.DEBUG_FOR_ALL) {
            VSlog.d(TAG, "print....");
            VSlog.d(TAG, "brushBlackList:" + brushBlackList);
            VSlog.d(TAG, "brushAppSigInfo:" + brushSigList);
            VSlog.d(TAG, "forbidDesktop:" + forbidDesktopMap);
        }
        if (brushBlackList.size() > 0) {
            synchronized (this.mForbidUsbBrushAppBlackList) {
                this.mForbidUsbBrushAppBlackList.clear();
                this.mForbidUsbBrushAppBlackList.addAll(brushBlackList);
            }
        }
        if (brushSigList.size() > 0) {
            synchronized (this.mForbidUsbBrushAppSignatureList) {
                this.mForbidUsbBrushAppSignatureList.clear();
                this.mForbidUsbBrushAppSignatureList.addAll(brushSigList);
            }
        }
        if (forbidDesktopMap.size() > 0) {
            synchronized (this.mForbidDesktopAppBlackMap) {
                this.mForbidDesktopAppBlackMap.clear();
                this.mForbidDesktopAppBlackMap.putAll(forbidDesktopMap);
            }
        }
        printAllForbidListInfo();
    }

    boolean isForbidBrushInstallShowToast() {
        boolean z;
        synchronized (this.mForbidObject) {
            z = this.mIsForbidBrushInstallShowToast;
        }
        return z;
    }

    boolean isForbidUsbBrushAppByBlack() {
        boolean z;
        synchronized (this.mForbidObject) {
            z = this.mIsForbidUsbBrushAppInstallByBlackList;
        }
        return z;
    }

    boolean isForbidUsbBrushAppInstallBySignature() {
        boolean z;
        synchronized (this.mForbidObject) {
            z = this.mIsForbidUsbBrushAppInstallBySignature;
        }
        return z;
    }

    boolean isForbidDesktopAppInstallByBlackMap() {
        boolean z;
        synchronized (this.mForbidObject) {
            z = this.mIsForbidDesktopAppInstallByBlackMap;
        }
        return z;
    }

    ArrayList<String> getForbidUsbBrushAppBlackList() {
        ArrayList<String> arrayList;
        synchronized (this.mForbidUsbBrushAppBlackList) {
            arrayList = this.mForbidUsbBrushAppBlackList;
        }
        return arrayList;
    }

    ArrayList<String> getForbidUsbBrushAppSignatureList() {
        ArrayList<String> arrayList;
        synchronized (this.mForbidUsbBrushAppSignatureList) {
            arrayList = this.mForbidUsbBrushAppSignatureList;
        }
        return arrayList;
    }

    HashMap<String, ForbidDeskTopAppInfo> getForbidDesktopAppBlackMap() {
        HashMap<String, ForbidDeskTopAppInfo> map;
        synchronized (this.mForbidDesktopAppBlackMap) {
            map = this.mForbidDesktopAppBlackMap;
        }
        return map;
    }

    String getForbidBrushInstallWarningToast() {
        String str;
        synchronized (this.mForbidObject) {
            str = this.mForbidUsbBrushAppWarningToast;
        }
        return str;
    }

    boolean checkInstallingApkIsShouldBeForbid(String packageName, boolean systemApp, boolean replace, InstallArgs args, ParsedPackage pkg) throws NumberFormatException {
        if (!FtFeature.isFeatureSupport("vivo.software.pkmsinstalllblacklist")) {
            if (this.DEBUG_FOR_ALL) {
                VSlog.d(TAG, "vivo.software.pkmsinstalllblacklist not open. ");
            }
            return false;
        }
        if (systemApp) {
            return false;
        }
        if (replace) {
            if (this.DEBUG_FOR_ALL) {
                VSlog.i(TAG, "" + pkg.getPackageName() + " replace install.");
            }
            return false;
        }
        if (args == null || args.mInstallSource == null) {
            return false;
        }
        VSlog.i(TAG, "check_pkg:" + pkg);
        if (pkg == null) {
            return false;
        }
        VSlog.i(TAG, " systemApp:" + systemApp + " replace:" + replace);
        if (this.DEBUG_FOR_ALL) {
            VSlog.d(TAG, "#1:" + this.mIsForbidUsbBrushAppInstallByBlackList + " #2" + this.mIsForbidUsbBrushAppInstallBySignature + " #3:" + this.mIsForbidDesktopAppInstallByBlackMap);
        }
        boolean isForbidInstall = checkInstallingApkIsShouldBeForbidInner(packageName, systemApp, replace, args, pkg);
        if (isForbidInstall) {
            try {
                writeVcdLog(packageName, args, pkg);
            } catch (Exception e) {
                VSlog.w(TAG, "log to logs catch exception, " + e.toString());
            }
        } else {
            VSlog.i(TAG, "#123# " + packageName);
        }
        return isForbidInstall;
    }

    private boolean checkInstallingApkIsShouldBeForbidInner(String packageName, boolean systemApp, boolean replace, InstallArgs args, ParsedPackage pkg) throws NumberFormatException {
        ArrayList<String> forbidAppSignatureList;
        Signature[] pkgSigs;
        HashMap<String, ForbidDeskTopAppInfo> forbidDesktopAppMap;
        DeviceBootInfo deviceBootInfo = parserDeviceBootInfoFromProp();
        if (isForbidUsbBrushAppByBlack()) {
            ArrayList<String> usbBrushAppBlackList = getForbidUsbBrushAppBlackList();
            if (this.DEBUG_FOR_ALL) {
                VSlog.d(TAG, "ub_bl:" + usbBrushAppBlackList);
            }
            if (usbBrushAppBlackList != null && usbBrushAppBlackList.size() > 0 && usbBrushAppBlackList.contains(packageName)) {
                if (deviceBootInfo.bootElapsedTime >= this.mForbidBrushToolsOverTime) {
                    if (this.DEBUG_FOR_ALL) {
                        VSlog.d(TAG, "cpu elpsed overtime. " + deviceBootInfo.bootElapsedTime);
                    }
                    return false;
                }
                tryToShowApkInstallFailedToast(packageName);
                return true;
            }
        }
        if (isForbidDesktopAppInstallByBlackMap() && (forbidDesktopAppMap = getForbidDesktopAppBlackMap()) != null && forbidDesktopAppMap.size() > 0) {
            ForbidDeskTopAppInfo forbidDesktopAppInfo = forbidDesktopAppMap.get(packageName);
            if (this.DEBUG_FOR_ALL) {
                VSlog.d(TAG, "forbidDesktopAppInfo:" + forbidDesktopAppInfo);
            }
            if (forbidDesktopAppInfo != null) {
                if (deviceBootInfo.bootElapsedTime >= this.mForbidDestTopAppOverTime) {
                    if (this.DEBUG_FOR_ALL) {
                        VSlog.d(TAG, "cpu elpsed overtime " + deviceBootInfo.bootElapsedTime);
                    }
                    return false;
                }
                if (forbidDesktopAppInfo.mDeskTopAppCnNOpen) {
                    ArrayList<String> deskTopAppCnNameList = forbidDesktopAppInfo.mDeskTopAppCnNameList;
                    if (deskTopAppCnNameList != null) {
                        String apkCnName = null;
                        try {
                            apkCnName = parserApkCnNameFromPackageParser(pkg);
                        } catch (Exception e) {
                        }
                        VSlog.i(TAG, "apkCnName:" + apkCnName + " packageName:" + packageName);
                        if (apkCnName != null && deskTopAppCnNameList.contains(apkCnName)) {
                            tryToShowApkInstallFailedToast(packageName);
                            return true;
                        }
                    }
                } else {
                    tryToShowApkInstallFailedToast(packageName);
                    return true;
                }
            }
        }
        if (isForbidUsbBrushAppInstallBySignature() && (forbidAppSignatureList = getForbidUsbBrushAppSignatureList()) != null && forbidAppSignatureList.size() > 0 && (pkgSigs = pkg.getSigningDetails().getSignatures()) != null && pkgSigs.length > 0) {
            try {
                PublicKey publicKey = pkgSigs[0].getPublicKey();
                String pubKeyStr = publicKey.toString();
                if (forbidAppSignatureList.contains(pubKeyStr)) {
                    tryToShowApkInstallFailedToast(pkg.getPackageName());
                    return true;
                }
            } catch (Exception e2) {
                VSlog.e(TAG, "check " + pkg + " publickey catch exception, " + e2.toString());
                return false;
            }
        }
        return false;
    }

    private void tryToShowApkInstallFailedToast(String toInstallPkgName) {
        if (!isForbidBrushInstallShowToast()) {
            return;
        }
        try {
            String warningToast = getForbidBrushInstallWarningToast();
            showApkInstallFailedToastInner(warningToast);
        } catch (Exception e) {
            VSlog.w(TAG, "exception " + e.toString());
        }
    }

    private void showApkInstallFailedToastInner(final String toastInfo) {
        this.mPkmsUtilsHandler.postDelayed(new Runnable() { // from class: com.android.server.pm.VivoPmsUtils.5
            @Override // java.lang.Runnable
            public void run() {
                Toast toast = Toast.makeText(VivoPmsUtils.this.mContext, toastInfo, 1);
                toast.setGravity(17, 0, 0);
                toast.show();
            }
        }, 100L);
    }

    boolean checkInstallingApkisExist(String installingPkgName) throws PackageManager.NameNotFoundException {
        PackageManager packageManager = this.mContext.getPackageManager();
        try {
            ApplicationInfo info = packageManager.getApplicationInfo(installingPkgName, 4096);
            VSlog.i(TAG, "installingPkgName:" + installingPkgName + " info:" + info);
            if (info != null) {
                return true;
            }
            return false;
        } catch (Exception e) {
            VSlog.w(TAG, installingPkgName + " check exist ? exception " + e.toString());
            return false;
        }
    }

    private String parserApkCnNameFromPackageParser(ParsedPackage pkg) {
        if (pkg == null) {
            return null;
        }
        String appCnName = null;
        ApplicationInfo appInfo = AndroidPackageUtils.generateAppInfoWithoutState(pkg);
        if (appInfo == null) {
            return null;
        }
        String str = appInfo.packageName;
        Resources res = this.mContext.getResources();
        AssetManager ass = new AssetManager();
        ass.addAssetPath(pkg.getBaseApkPath());
        Resources newRes = new Resources(ass, res.getDisplayMetrics(), res.getConfiguration());
        if (appInfo.labelRes != 0) {
            try {
                appCnName = newRes.getText(appInfo.labelRes).toString();
            } catch (Exception e) {
                VLog.e(TAG, "exception " + e);
            }
        }
        if (appCnName == null) {
            return appInfo.nonLocalizedLabel != null ? appInfo.nonLocalizedLabel.toString() : appInfo.packageName;
        }
        return appCnName;
    }

    private void writeVcdLog(String packageName, InstallArgs args, ParsedPackage pkg) throws NumberFormatException {
        String install_resource;
        boolean IsInstallSilence;
        String install_resource2;
        boolean IsInstallSilence2;
        String install_resource3;
        String install_resource4;
        String install_resource5;
        boolean IsInstallSilence3;
        String install_resource6;
        String install_resource7;
        boolean IsInstallSilence4;
        VerificationInfo vInfo = args.mInstallSource.verificationInfo;
        int installerUid = vInfo != null ? vInfo.mInstallerUid : -1;
        int originatingUid = vInfo != null ? vInfo.mOriginatingUid : -1;
        String installerPackage = args.mInstallSource.mInstallerPackageName;
        int installFlags = args.mInstallFlags;
        DeviceBootInfo deviceBootInfo = parserDeviceBootInfoFromProp();
        HashMap<String, String> vcdInfoMap = new HashMap<>();
        if ("com.android.packageinstaller".equals(installerPackage)) {
            install_resource3 = this.mPKMService.mIPackageManager.getNameForUid(originatingUid);
            IsInstallSilence2 = false;
        } else {
            if (installerUid != 0) {
                install_resource = null;
                if (installerUid != 2000) {
                    if ("com.google.android.packageinstaller".equals(installerPackage)) {
                        String callerPkg = this.mPKMService.mIPackageManager.getNameForUid(originatingUid);
                        if (this.DEBUG_FOR_ALL) {
                            VSlog.d(TAG, "com.google.android.packageinstaller callerPkg=" + callerPkg);
                        }
                        install_resource7 = callerPkg;
                        IsInstallSilence4 = false;
                    } else {
                        install_resource7 = installerPackage;
                        IsInstallSilence4 = true;
                    }
                    vcdInfoMap.put("p_r", install_resource7);
                    String str = install_resource7;
                    IsInstallSilence = IsInstallSilence4;
                    install_resource2 = str;
                    vcdInfoMap.put("p_d", packageName + ".beForbidInstall");
                    vcdInfoMap.put("p_w", "0");
                    vcdInfoMap.put("p_s", String.valueOf(IsInstallSilence));
                    vcdInfoMap.put("b_t", "" + deviceBootInfo.bootElapsedTime);
                    vcdInfoMap.put("b_c", "" + deviceBootInfo.bootCount);
                    vcdInfoMap.put("p_rc", "-110");
                    vcdInfoMap.put("p_fInstall", "forbid_install");
                    IsInstallSilence2 = IsInstallSilence;
                    install_resource3 = install_resource2;
                }
            } else {
                install_resource = null;
            }
            if (installerUid == 0) {
                vcdInfoMap.put("p_r", "0");
                install_resource4 = "root";
            } else if (installerUid != 2000) {
                install_resource4 = install_resource;
            } else {
                vcdInfoMap.put("p_r", "2000");
                install_resource4 = "shell";
            }
            boolean fromVivo = (installFlags & 8192) != 0;
            if (this.DEBUG_FOR_ALL) {
                install_resource5 = install_resource4;
                VSlog.d(TAG, " fromVivo:" + fromVivo + " installFlags:" + installFlags);
            } else {
                install_resource5 = install_resource4;
            }
            if (!fromVivo) {
                IsInstallSilence3 = false;
                install_resource6 = install_resource5;
            } else {
                vcdInfoMap.put("p_r", "com.vivo.PCTools");
                install_resource6 = "com.vivo.PCTools";
                IsInstallSilence3 = true;
            }
            vcdInfoMap.put("p_v", "-1");
            String str2 = install_resource6;
            IsInstallSilence = IsInstallSilence3;
            install_resource2 = str2;
            vcdInfoMap.put("p_d", packageName + ".beForbidInstall");
            vcdInfoMap.put("p_w", "0");
            vcdInfoMap.put("p_s", String.valueOf(IsInstallSilence));
            vcdInfoMap.put("b_t", "" + deviceBootInfo.bootElapsedTime);
            vcdInfoMap.put("b_c", "" + deviceBootInfo.bootCount);
            vcdInfoMap.put("p_rc", "-110");
            vcdInfoMap.put("p_fInstall", "forbid_install");
            IsInstallSilence2 = IsInstallSilence;
            install_resource3 = install_resource2;
        }
        sendApkInstalledBroadcast(IsInstallSilence2, install_resource3, "forbid_install", packageName + ".beForbidInstall", false, "forbid_install", deviceBootInfo);
    }

    private int getInstallApkNextSeqNumber() {
        int i;
        synchronized (this.mLogInfoLocalLock) {
            i = this.mInstallApkSequenceNumber + 1;
            this.mInstallApkSequenceNumber = i;
        }
        return i;
    }

    private int getUnInstallApkNextSeqNumber() {
        int i;
        synchronized (this.mLogInfoLocalLock) {
            i = this.mUnInstallApkSequenceNumber + 1;
            this.mUnInstallApkSequenceNumber = i;
        }
        return i;
    }

    private int getUpdateApkNextSeqNumber() {
        int i;
        synchronized (this.mLogInfoLocalLock) {
            i = this.mUpdateApkSequenceNumber + 1;
            this.mUpdateApkSequenceNumber = i;
        }
        return i;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initSeqNumFromLocalFile() throws NumberFormatException, IOException {
        VSlog.i(TAG, "begin init seq num from loc.");
        initSeqNumFromLocalFileInner(INSTALL_APK_SEQ_NUM_PATH);
        initSeqNumFromLocalFileInner(UN_INSTALL_APK_SEQ_NUM_PATH);
        initSeqNumFromLocalFileInner(UPDATE_APK_SEQ_NUM_PATH);
        reCheckSeqNum();
        VSlog.i(TAG, "after initSeq " + this.mInstallApkSequenceNumber + " " + this.mUnInstallApkSequenceNumber + " " + this.mUpdateApkSequenceNumber);
    }

    private void initSeqNumFromLocalFileInner(String seqNumPath) throws NumberFormatException {
        int seqNum = -1;
        try {
            String seqStr = readOneLineFromFile(seqNumPath);
            if (seqStr != null) {
                seqNum = Integer.parseInt(seqStr);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "init seq, " + e.toString());
        }
        if (DEBUG) {
            VSlog.i(TAG, "seqNum:" + seqNum + " path:" + seqNumPath);
        }
        if (seqNum > 0) {
            if (INSTALL_APK_SEQ_NUM_PATH.equals(seqNumPath)) {
                synchronized (this.mLogInfoLocalLock) {
                    this.mInstallApkSequenceNumber = seqNum;
                }
                return;
            } else if (UN_INSTALL_APK_SEQ_NUM_PATH.equals(seqNumPath)) {
                synchronized (this.mLogInfoLocalLock) {
                    this.mUnInstallApkSequenceNumber = seqNum;
                }
                return;
            } else {
                if (UPDATE_APK_SEQ_NUM_PATH.equals(seqNumPath)) {
                    synchronized (this.mLogInfoLocalLock) {
                        this.mUpdateApkSequenceNumber = seqNum;
                    }
                    return;
                }
                return;
            }
        }
        VSlog.w(TAG, "init seqNum " + seqNum);
    }

    private void writeCurrentSeqNumTL(String seqNumPath, long installSeq, long uninstallSeq) throws IOException {
        long currentSeqNum = -1;
        if (INSTALL_APK_SEQ_NUM_PATH.equals(seqNumPath)) {
            currentSeqNum = installSeq;
        } else if (UN_INSTALL_APK_SEQ_NUM_PATH.equals(seqNumPath)) {
            currentSeqNum = uninstallSeq;
        } else if (UPDATE_APK_SEQ_NUM_PATH.equals(seqNumPath)) {
            currentSeqNum = installSeq;
        }
        File seqNumFile = checkFileExistAndCreate(seqNumPath);
        if (seqNumFile == null) {
            return;
        }
        if (this.DEBUG_FOR_ALL) {
            VSlog.i(TAG, "write seqNum:" + currentSeqNum + " " + seqNumFile);
        }
        ArrayList<String> infoList = new ArrayList<>();
        infoList.add("" + currentSeqNum);
        doWriteITF(seqNumFile, infoList, false);
    }

    private void writeInstallApkLog(boolean isInstallSilence, String installerPkg, String installerVersion, String pkgName, boolean isUpdate, String extra, DeviceBootInfo deviceBootInfo, long seqNum, String netType, String id, String pkgCNName) throws IOException {
        File infoFile;
        String seqNumPath;
        if (!FtFeature.isFeatureSupport("vivo.software.pkms_un_install_log")) {
            VSlog.i(TAG, "vivo.software.pkms_un_install_log not open. ");
            return;
        }
        if (mIsOverseas) {
            return;
        }
        if (!VCD_INFO_TO_LOCAL_OPEN) {
            VSlog.w(TAG, "not open, not need.");
            return;
        }
        if (seqNum > DEFAULT_MAX_RECORD_COUNT) {
            VSlog.w(TAG, seqNum + " > " + DEFAULT_MAX_RECORD_COUNT + " not need");
            return;
        }
        if (deviceBootInfo.bootElapsedTime > 63072000) {
            VSlog.w(TAG, deviceBootInfo.bootElapsedTime + " to long, not need; skip it!");
            return;
        }
        if (!checkVcdInfoSizeIsSafe()) {
            VSlog.w(TAG, "vcd info size is too big, do not write anymore.");
            return;
        }
        if (isUpdate) {
            File infoFile2 = checkFileExistAndCreate(UPDATE_APK_INFO_PATH);
            infoFile = infoFile2;
            seqNumPath = UPDATE_APK_SEQ_NUM_PATH;
        } else {
            File infoFile3 = checkFileExistAndCreate(INSTALL_APK_INFO_PATH);
            infoFile = infoFile3;
            seqNumPath = INSTALL_APK_SEQ_NUM_PATH;
        }
        if (infoFile == null) {
            VSlog.w(TAG, " install infoFile not exist.");
            return;
        }
        StringBuilder sBuiler = new StringBuilder(128);
        ArrayList<String> infoList = new ArrayList<>();
        String currentDate = formatDate(System.currentTimeMillis());
        sBuiler.append("v1\t");
        sBuiler.append(DEVICE_VERSION + "\t");
        sBuiler.append(currentDate + "\t");
        sBuiler.append("" + deviceBootInfo.bootCount + "\t");
        sBuiler.append("" + deviceBootInfo.bootElapsedTime + "\t");
        sBuiler.append("" + seqNum + "\t");
        sBuiler.append(installerPkg + "\t");
        sBuiler.append(pkgName + "\t");
        sBuiler.append(installerVersion + "\t");
        sBuiler.append(pkgCNName + "\t");
        sBuiler.append("" + isUpdate + "\t");
        sBuiler.append("" + isInstallSilence + "\t");
        sBuiler.append(netType + "\t");
        sBuiler.append(id + "\t");
        sBuiler.append(extra + "\t");
        if (this.DEBUG_FOR_ALL) {
            VSlog.d(TAG, "info:" + sBuiler.toString());
        }
        infoList.add(sBuiler.toString());
        doWriteITF(infoFile, infoList, true);
        writeCurrentSeqNumTL(seqNumPath, seqNum, -1L);
    }

    private void writeUnInstallApkLTL(String uninstallerPkg, String pkgName, String pkgVersion, long firstInstallTime, long lastUpdateTime, int returnCode, String extra, DeviceBootInfo deviceBootInfo, long unInstallSeq, String netType, String deviceID) throws Resources.NotFoundException, IOException {
        if (!FtFeature.isFeatureSupport("vivo.software.pkms_un_install_log")) {
            VSlog.i(TAG, "vivo.software.pkms_un_install_log not open. ");
            return;
        }
        if (mIsOverseas) {
            return;
        }
        if (!VCD_INFO_TO_LOCAL_OPEN) {
            VSlog.w(TAG, "not open, no need vcd info.");
            return;
        }
        if (unInstallSeq > DEFAULT_MAX_RECORD_COUNT) {
            VSlog.w(TAG, unInstallSeq + " >" + DEFAULT_MAX_RECORD_COUNT + "  not need");
            return;
        }
        if (deviceBootInfo.bootElapsedTime > 63072000) {
            VSlog.w(TAG, deviceBootInfo.bootElapsedTime + " to long, not need; skip it!");
            return;
        }
        if (checkVcdInfoSizeIsSafe()) {
            File infoFile = checkFileExistAndCreate(UN_INSTALL_APK_INFO_PATH);
            if (infoFile == null) {
                VSlog.w(TAG, "uninstal infoFile not exist.");
                return;
            }
            StringBuilder sBuiler = new StringBuilder();
            ArrayList<String> infoList = new ArrayList<>();
            String pkgCNName = getPackageCNName(pkgName);
            sBuiler.append("v1\t");
            sBuiler.append(DEVICE_VERSION + "\t");
            sBuiler.append(formatDate(System.currentTimeMillis()) + "\t");
            sBuiler.append("" + deviceBootInfo.bootCount + "\t");
            sBuiler.append("" + deviceBootInfo.bootElapsedTime + "\t");
            sBuiler.append("" + unInstallSeq + "\t");
            sBuiler.append(uninstallerPkg + "\t");
            sBuiler.append(pkgName + "\t");
            sBuiler.append(pkgVersion + "\t");
            sBuiler.append(pkgCNName + "\t");
            sBuiler.append("" + formatDate(firstInstallTime) + "\t");
            sBuiler.append("" + formatDate(lastUpdateTime) + "\t");
            sBuiler.append("" + returnCode + "\t");
            sBuiler.append(netType + "\t");
            sBuiler.append(deviceID + "\t");
            sBuiler.append(extra + "\t");
            if (DEBUG_FOR_FB_APL) {
                VSlog.d(TAG, sBuiler.toString());
            }
            infoList.add(sBuiler.toString());
            doWriteITF(infoFile, infoList, true);
            writeCurrentSeqNumTL(UN_INSTALL_APK_SEQ_NUM_PATH, -1L, unInstallSeq);
            return;
        }
        VSlog.w(TAG, "vcd info size is too big, do not write anymore.");
    }

    private void doWriteITF(File file, ArrayList<String> infoList, boolean append) throws IOException {
        if (DEBUG) {
            VSlog.d(TAG, "write  to " + file + " " + append);
        }
        if (file == null || !file.exists()) {
            return;
        }
        BufferedWriter bufferWriter = null;
        try {
            try {
                try {
                    bufferWriter = new BufferedWriter(new FileWriter(file, append));
                    if (infoList != null && infoList.size() > 0) {
                        Iterator<String> it = infoList.iterator();
                        while (it.hasNext()) {
                            String strTemp = it.next();
                            bufferWriter.write(strTemp);
                            bufferWriter.newLine();
                        }
                    }
                    bufferWriter.flush();
                    bufferWriter.close();
                } catch (Exception e) {
                    VSlog.e(TAG, "write catch exception " + e.toString());
                    if (bufferWriter == null) {
                    } else {
                        bufferWriter.close();
                    }
                }
            } catch (Throwable th) {
                if (bufferWriter != null) {
                    try {
                        bufferWriter.close();
                    } catch (IOException e2) {
                    }
                }
                throw th;
            }
        } catch (IOException e3) {
        }
    }

    private String readOneLineFromFile(String filePath) throws IOException {
        String string;
        String readResult = "-1";
        try {
            File fileTemp = new File(filePath);
            if (fileTemp.exists() && 0 != fileTemp.length()) {
                BufferedReader reader = null;
                try {
                    try {
                        reader = new BufferedReader(new FileReader(fileTemp));
                        String readStr = reader.readLine();
                        if (this.DEBUG_FOR_ALL) {
                            VSlog.i(TAG, "readoneLineStr:" + readStr);
                        }
                        if (readStr != null) {
                            if (readStr.length() != 0) {
                                readResult = readStr;
                            }
                        }
                        try {
                            reader.close();
                        } catch (IOException e) {
                            string = e.toString();
                            VSlog.e(TAG, string);
                            return readResult;
                        }
                    } finally {
                    }
                } catch (Exception e2) {
                    e2.printStackTrace();
                    if (reader != null) {
                        try {
                            reader.close();
                        } catch (IOException e3) {
                            string = e3.toString();
                            VSlog.e(TAG, string);
                            return readResult;
                        }
                    }
                }
            }
        } catch (Exception e4) {
            VSlog.w(TAG, "read oneLie from file, " + e4.toString());
        }
        return readResult;
    }

    private String readDD() throws IOException {
        if (!"unknow".equals(this.mDD)) {
            return this.mDD;
        }
        String dcid = readOneLineFromFile("/sys/block/mmcblk0/device/cid");
        if (dcid != null && !dcid.equals("-1")) {
            this.mDD = dcid;
            return dcid;
        }
        String ufsid = readOneLineFromFile("/sys/ufs/ufsid");
        if (ufsid != null && !ufsid.equals("-1")) {
            this.mDD = ufsid;
        }
        String filePath1 = this.mDD;
        return filePath1;
    }

    void initDeviceI() {
        TelephonyManager tm = (TelephonyManager) this.mContext.getSystemService("phone");
        String deviceIe = null;
        if (tm != null) {
            deviceIe = tm.getImei(0);
        }
        if (deviceIe == null) {
            deviceIe = SystemProperties.get("persist.sys.updater.imei", "unknow");
        }
        if (!"unknow".equals(deviceIe)) {
            this.mDeviceI = deviceIe;
        }
    }

    private File checkFileExistAndCreate(String filePath) {
        File file;
        if (this.DEBUG_FOR_ALL) {
            VSlog.i(TAG, "checkPath " + filePath);
        }
        try {
            file = new File(filePath);
        } catch (Exception e) {
            VSlog.w(TAG, "crate " + filePath + " " + e.toString());
        }
        if (file.exists()) {
            return file;
        }
        if (!file.getParentFile().exists()) {
            VSlog.i(TAG, "file parent is not exist.");
            if (!file.getParentFile().mkdir()) {
                VSlog.i(TAG, "crate parent file false.");
                return null;
            }
            FileUtils.setPermissions(file.getParentFile(), 496, -1, -1);
        }
        if (file.createNewFile()) {
            VSlog.i(TAG, "crate " + filePath + " suc.");
            FileUtils.setPermissions(file, 496, -1, -1);
            return file;
        }
        return null;
    }

    private boolean checkVcdInfoSizeIsSafe() {
        File[] fileStr;
        long infoSize = 0;
        try {
            File file = new File("/data/bbkcore/framework_pkms");
            if (file.exists() && file.isDirectory() && (fileStr = file.listFiles()) != null) {
                for (File fileTemp : fileStr) {
                    if (this.DEBUG_FOR_ALL) {
                        VSlog.d(TAG, "fileTemp:" + fileTemp);
                    }
                    if (fileTemp != null && fileTemp.exists()) {
                        infoSize += fileTemp.length();
                    }
                }
            }
            VSlog.i(TAG, "logInfoSize:" + infoSize);
        } catch (Exception e) {
            VSlog.w(TAG, "infoSize " + e.toString());
        }
        if (infoSize >= VCD_INFO_FILE_TOTAL_SIZE) {
            return false;
        }
        return true;
    }

    private void sortByLevel(List<ScanResult> list) {
        Collections.sort(list, new Comparator<ScanResult>() { // from class: com.android.server.pm.VivoPmsUtils.6
            @Override // java.util.Comparator
            public int compare(ScanResult lhs, ScanResult rhs) {
                return rhs.level - lhs.level;
            }
        });
    }

    private String formatDate(long timeMillis) {
        String formatResult = "" + timeMillis;
        try {
            String formatResult2 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss:SSS").format(new Date(timeMillis));
            return formatResult2;
        } catch (Exception e) {
            VSlog.e(TAG, "formate, " + e.toString());
            return formatResult;
        }
    }

    private boolean checkDeviceIsSelfUpgrade() throws NumberFormatException {
        DeviceBootInfo deviceBootInfo = parserDeviceBootInfoFromProp();
        if (deviceBootInfo.bootCount > 1) {
            return true;
        }
        PackageManager packageManager = this.mContext.getPackageManager();
        try {
            List<ApplicationInfo> appInfoList = packageManager.getInstalledApplications(0);
            if (appInfoList != null) {
                for (ApplicationInfo appInfo : appInfoList) {
                    if (this.DEBUG_FOR_ALL) {
                        VSlog.i(TAG, "appInfo:" + appInfo + "sourceDir:" + appInfo.sourceDir);
                    }
                    if (appInfo != null && appInfo.sourceDir.contains("data/app")) {
                        return true;
                    }
                }
            }
        } catch (Exception e) {
        }
        return false;
    }

    private void reCheckSeqNum() throws IOException {
        String bootInfo = readOneLineFromFile(DEVICE_BOOT_INFO);
        if (bootInfo != null && bootInfo.equals("DEVICE_BOOT_INFO")) {
            VSlog.i(TAG, "Do not need check seq Num.");
            return;
        }
        VSlog.i(TAG, "start recheck seqNum");
        if (checkDeviceIsSelfUpgrade()) {
            VSlog.i(TAG, "self upgrade, re init seq num");
            PackageManager packageManager = this.mContext.getPackageManager();
            int installedAppCount = 0;
            try {
                List<ApplicationInfo> appInfoList = packageManager.getInstalledApplications(0);
                if (appInfoList != null) {
                    for (ApplicationInfo appInfo : appInfoList) {
                        if (this.DEBUG_FOR_ALL) {
                            VSlog.d(TAG, "appInfo:" + appInfo + "sourceDir:" + appInfo.sourceDir);
                        }
                        if (appInfo != null && appInfo.sourceDir.contains("data/app")) {
                            installedAppCount++;
                        }
                    }
                }
            } catch (Exception e) {
            }
            VSlog.i(TAG, "re init to " + installedAppCount + " " + this.mInstallApkSequenceNumber);
            synchronized (this.mLogInfoLocalLock) {
                if (installedAppCount > this.mInstallApkSequenceNumber) {
                    this.mInstallApkSequenceNumber = installedAppCount;
                }
            }
            if (this.mInstallApkSequenceNumber > 0) {
                writeCurrentSeqNumTL(INSTALL_APK_SEQ_NUM_PATH, this.mInstallApkSequenceNumber, -1L);
            }
        } else {
            VSlog.i(TAG, "not self upgrade.");
        }
        File seqNumFile = checkFileExistAndCreate(DEVICE_BOOT_INFO);
        ArrayList<String> infoList = new ArrayList<>();
        infoList.add("DEVICE_BOOT_INFO");
        doWriteITF(seqNumFile, infoList, false);
    }

    public void initIdleOptimize() {
        this.mIdleOptimizePackageList.add("com.facebook.katana");
        this.mIdleOptimizePackageList.add("com.picsart.studio");
    }

    public ArrayList<String> getIdleOptimizePackageList() {
        return this.mIdleOptimizePackageList;
    }

    public ArrayList<String> getServerInstallBlackList() {
        return this.mInstallBlackList;
    }

    private void initDefaultList() {
        this.mSpecialIList.add("865407010000009");
    }

    private void parseAdbSilentInstallConfigFromStream(InputStream inputStream, String info, String originContents) throws Exception {
        StringBuilder sb;
        if (inputStream == null) {
            return;
        }
        if (this.DEBUG_FOR_ALL) {
            VSlog.d(TAG, "parse adb install config    " + info);
        }
        try {
            try {
                XmlPullParserFactory pullFactory = XmlPullParserFactory.newInstance();
                XmlPullParser parser = pullFactory.newPullParser();
                parser.setInput(inputStream, "utf-8");
                ArrayList<String> specialIeList = new ArrayList<>();
                for (int eventCode = parser.getEventType(); eventCode != 1; eventCode = parser.next()) {
                    switch (eventCode) {
                        case 2:
                            String name = parser.getName();
                            if ("specialIMEI".equals(name)) {
                                break;
                            } else {
                                if ("imei".equals(name)) {
                                    String value = parser.getAttributeValue("", LcmContext.LCM_JSON_VALUE_OBJ);
                                    if (DEBUG) {
                                        VSlog.d(TAG, " value:" + value);
                                    }
                                    if (!specialIeList.contains(value)) {
                                        specialIeList.add(value);
                                    }
                                } else if ("imeiFeatureOpen".equals(name)) {
                                    String value2 = parser.getAttributeValue("", LcmContext.LCM_JSON_VALUE_OBJ);
                                    if (DEBUG) {
                                        VSlog.d(TAG, " value " + value2);
                                        this.mIFeatureOpen = Boolean.parseBoolean(value2);
                                    }
                                    break;
                                }
                                break;
                            }
                        case 3:
                            parser.getName().equals("specialIMEI");
                            break;
                    }
                }
                if (specialIeList.size() > 0) {
                    this.mSpecialIList.clear();
                    this.mSpecialIList = (ArrayList) specialIeList.clone();
                }
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Exception e) {
                        e = e;
                        sb = new StringBuilder();
                        VSlog.w(TAG, sb.append("is close,").append(e.toString()).toString());
                    }
                }
            } catch (XmlPullParserException e2) {
                VSlog.w(TAG, "xml parser, " + e2.toString());
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Exception e3) {
                        e = e3;
                        sb = new StringBuilder();
                        VSlog.w(TAG, sb.append("is close,").append(e.toString()).toString());
                    }
                }
            } catch (Exception ioe) {
                VSlog.w(TAG, "exception " + ioe.toString());
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Exception e4) {
                        e = e4;
                        sb = new StringBuilder();
                        VSlog.w(TAG, sb.append("is close,").append(e.toString()).toString());
                    }
                }
            }
        } catch (Throwable e5) {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (Exception e6) {
                    VSlog.w(TAG, "is close," + e6.toString());
                }
            }
            throw e5;
        }
    }

    boolean checkDeviceInstallShouldBeSilent(InstallingSession installParams, boolean isEng, boolean isOverseas) {
        String packageName = installParams.mPackageLite != null ? installParams.mPackageLite.getPackageName() : "";
        IPackageInstallObserver2 iPackageInstallObserver2 = installParams.mObserver;
        String installerPackageName = installParams.mInstallSource.mInstallerPackageName;
        File stagedDir = installParams.mOriginInfo.mFile;
        VerificationInfo vInfo = installParams.mInstallSource.verificationInfo;
        int installerUid = vInfo != null ? vInfo.mInstallerUid : -1;
        boolean fromVivo = (installParams.mInstallFlags & 8192) != 0;
        boolean fromAdb = (installParams.mInstallFlags & 32) != 0;
        boolean isGMSApk = isGMSApk(packageName);
        int callingUid = Binder.getCallingUid();
        VSlog.i(TAG, "-installStage - checkDeviceInstallShouldBeSilent packageName:" + packageName + " stagedDir:" + stagedDir + " installerPackageName:" + installerPackageName + " originatingUid:" + (vInfo != null ? Integer.valueOf(vInfo.mOriginatingUid) : "-1") + " installerUid:" + installerUid + " fromVivo:" + fromVivo + " fromAdb:" + fromAdb + " isGMSApk:" + isGMSApk + "  sessionParams.installFlags:" + installParams.mInstallFlags);
        if (isOverseas || isGMSApk || fromVivo || callingUid < 10000) {
            return true;
        }
        if (("com.bbk.appstore".equals(installerPackageName) || "com.android.packageinstaller".equals(installerPackageName)) && !isOverseas) {
            return true;
        }
        if ("com.google.android.packageinstaller".equals(installerPackageName) && isOverseas) {
            return true;
        }
        if (installerPackageName != null && this.mPKMService.isGgPackageExport(installerPackageName)) {
            return true;
        }
        if ("com.android.vending".equals(installerPackageName) && !"".equals(SystemProperties.get("ro.com.google.gmsversion", ""))) {
            return true;
        }
        int checkUidResult = this.mPKMService.mIPackageManager.checkUidSignatures(callingUid, 1000);
        if (this.DEBUG_FOR_ALL) {
            VSlog.d(TAG, "check " + callingUid + " " + installerPackageName + " want silent install apk;  cmp " + checkUidResult);
        }
        if (checkUidResult == 0) {
            return true;
        }
        if (!FtFeature.isFeatureSupport("vivo.software.pkms_adb_silent_install")) {
            VSlog.i(TAG, "vivo.software.pkms_adb_silent_install not open. ");
            return false;
        }
        if (DEBUG) {
            VSlog.d(TAG, "[" + installerPackageName + " - " + installerUid + "] want install " + packageName + ", check.... " + fromAdb);
        }
        if (fromAdb && this.mIFeatureOpen) {
            if (this.mSpecialIList.contains(this.mDeviceI)) {
                VSlog.i(TAG, "find special imei");
                return true;
            }
            boolean isAdbInstallDebug = "1".equals(SystemProperties.get("persist.sys.adb.install.debug", "0"));
            if (isAdbInstallDebug) {
                VSlog.w(TAG, "adb install debug ,silent");
                return true;
            }
        }
        boolean isAdbInstallDebug2 = DEBUG;
        if (isAdbInstallDebug2) {
            VSlog.d(TAG, "check flase.");
            return true;
        }
        return true;
    }

    private void parseCommonConfigFromStream(InputStream inputStream, String info, String originContents) throws Exception {
        StringBuilder sb;
        if (inputStream == null) {
            return;
        }
        if (this.DEBUG_FOR_ALL) {
            VSlog.d(TAG, "parse adb install config    " + info);
        }
        try {
            try {
                try {
                    XmlPullParserFactory pullFactory = XmlPullParserFactory.newInstance();
                    XmlPullParser parser = pullFactory.newPullParser();
                    parser.setInput(inputStream, "utf-8");
                    AdbVerifyConfig adbUninstallVerifyConfig = new AdbVerifyConfig(1);
                    for (int eventCode = parser.getEventType(); eventCode != 1; eventCode = parser.next()) {
                        switch (eventCode) {
                            case 2:
                                String name = parser.getName();
                                VSlog.i(TAG, " name:" + name);
                                if ("maxVerifyInterval".equals(name)) {
                                    String value = parser.getAttributeValue("", LcmContext.LCM_JSON_VALUE_OBJ);
                                    if (DEBUG) {
                                        VSlog.d(TAG, " value:" + value);
                                    }
                                    try {
                                        adbUninstallVerifyConfig.mMaxVerifyInterval = Long.parseLong(value);
                                    } catch (Exception e) {
                                        VSlog.w(TAG, "verify interval, " + e.toString());
                                    }
                                } else if ("unInstallFeatureOpen".equals(name)) {
                                    String value2 = parser.getAttributeValue("", LcmContext.LCM_JSON_VALUE_OBJ);
                                    if (DEBUG) {
                                        VSlog.d(TAG, " value " + value2);
                                        adbUninstallVerifyConfig.mFeatureOpen = Boolean.parseBoolean(value2);
                                    }
                                    break;
                                }
                                break;
                            case 3:
                                parser.getName();
                                break;
                        }
                    }
                    if (DEBUG) {
                        VSlog.d(TAG, "parser end print: " + adbUninstallVerifyConfig);
                    }
                    mAdbUninstallVerifyConfig = adbUninstallVerifyConfig;
                    if (inputStream != null) {
                        try {
                            inputStream.close();
                        } catch (Exception e2) {
                            e = e2;
                            sb = new StringBuilder();
                            VSlog.w(TAG, sb.append("is close,").append(e.toString()).toString());
                        }
                    }
                } catch (Exception ioe) {
                    VSlog.w(TAG, "exception " + ioe.toString());
                    if (inputStream != null) {
                        try {
                            inputStream.close();
                        } catch (Exception e3) {
                            e = e3;
                            sb = new StringBuilder();
                            VSlog.w(TAG, sb.append("is close,").append(e.toString()).toString());
                        }
                    }
                }
            } catch (XmlPullParserException e4) {
                VSlog.w(TAG, "xml parser, " + e4.toString());
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Exception e5) {
                        e = e5;
                        sb = new StringBuilder();
                        VSlog.w(TAG, sb.append("is close,").append(e.toString()).toString());
                    }
                }
            }
        } catch (Throwable e6) {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (Exception e7) {
                    VSlog.w(TAG, "is close," + e7.toString());
                }
            }
            throw e6;
        }
    }

    static class AdbVerifyConfig {
        boolean mFeatureOpen;
        long mMaxVerifyInterval;
        int mType;

        public AdbVerifyConfig(int type) {
            this.mType = type;
        }

        public AdbVerifyConfig(boolean featureOpen, long maxVerifyInterval, int type) {
            this.mFeatureOpen = featureOpen;
            this.mMaxVerifyInterval = maxVerifyInterval;
            this.mType = type;
        }

        public String toString() {
            return "open-> " + this.mFeatureOpen + "  interval-> " + this.mMaxVerifyInterval + "  type-> " + this.mType;
        }
    }

    static AdbVerifyConfig getAdbUninstallVerifyConfig() {
        return mAdbUninstallVerifyConfig;
    }

    public boolean isGMSApk(String packageName) {
        if (packageName != null && ((packageName.contains("cts") || packageName.contains("gts") || packageName.contains("com.android.frameworks")) && packageName.contains(VivoPermissionUtils.OS_PKG))) {
            return true;
        }
        if ((packageName != null && (packageName.startsWith("android.appenumeration") || packageName.startsWith("com.google.devtools"))) || Arrays.asList(CTS_APPS).contains(packageName) || Arrays.asList(GTS_APPS).contains(packageName) || Arrays.asList(TF_APPS).contains(packageName) || Arrays.asList(ARCORE_APPS).contains(packageName)) {
            return true;
        }
        return false;
    }

    public boolean isGMSApk(SigningDetails details) {
        if (details != null && GMS_SHA1_SIGNATURE.contains(getApkSha1Signature(details))) {
            return true;
        }
        return false;
    }

    public static String getApkSha1Signature(SigningDetails details) {
        StringBuilder hexString = new StringBuilder();
        try {
            Signature[] signatures = details.getSignatures();
            if (signatures != null) {
                byte[] cert = signatures[0].toByteArray();
                byte[] publicKey = MessageDigest.getInstance(VivoPermissionImpl.VivoPermissionImplReceiver.SHA1).digest(cert);
                for (byte b : publicKey) {
                    String appendString = Integer.toHexString(b & UnsignedBytes.MAX_VALUE).toUpperCase(Locale.US);
                    if (appendString.length() == 1) {
                        hexString.append("0");
                    }
                    hexString.append(appendString);
                    hexString.append(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "getApkSignature e is: " + e);
        }
        return hexString.toString();
    }

    public boolean isVivoApk(String packageName, SigningDetails signing) {
        if (Arrays.asList(VIVO_APPS).contains(packageName) && VivoIoUtils.isSystemSignedLPr(this.mPKMService, signing)) {
            return true;
        }
        return false;
    }

    public boolean isNeedVerifyAdbInstall(String packageName, int installerUid, int installFlags, SigningDetails signingDetails) {
        if (mIsOverseas || installerUid != 2000 || (installFlags & 8192) != 0 || isGMSApk(packageName) || isGMSApk(signingDetails) || isVivoApk(packageName, signingDetails) || isGMSTesting()) {
            return false;
        }
        if (!FtFeature.isFeatureSupport("vivo.software.pkms_adb_silent_install")) {
            VSlog.i(TAG, "vivo.software.pkms_adb_silent_install not open. ");
            return false;
        }
        if (this.mIFeatureOpen && this.mSpecialIList.contains(this.mDeviceI)) {
            VSlog.i(TAG, "find special devices,silent");
            return false;
        }
        if ("1".equals(SystemProperties.get("persist.sys.adb.install.debug", "0"))) {
            VSlog.w(TAG, "adb install debug ,silent");
            return false;
        }
        if (DEBUG) {
            VSlog.d(TAG, "need verify adb install.");
            return true;
        }
        return true;
    }

    public boolean isGMSTesting() {
        PackageSetting preconditionsCts = (PackageSetting) this.mPKMService.mSettings.mPackages.get("com.android.preconditions.cts");
        PackageSetting preconditionsGts = (PackageSetting) this.mPKMService.mSettings.mPackages.get("com.android.preconditions.gts");
        PackageSetting devicesInfoCts = (PackageSetting) this.mPKMService.mSettings.mPackages.get("com.android.compatibility.common.deviceinfo");
        return (devicesInfoCts == null && preconditionsCts == null && preconditionsGts == null) ? false : true;
    }

    /* JADX INFO: Thrown type has an unknown type hierarchy: android.content.pm.PackageParser$PackageParserException */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:362:0x0792 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:382:0x0799 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Type inference failed for: r9v12 */
    /* JADX WARN: Type inference failed for: r9v16 */
    /* JADX WARN: Type inference failed for: r9v17 */
    /* JADX WARN: Type inference failed for: r9v18 */
    /* JADX WARN: Type inference failed for: r9v19 */
    /* JADX WARN: Type inference failed for: r9v20 */
    /* JADX WARN: Type inference failed for: r9v21 */
    /* JADX WARN: Type inference failed for: r9v22 */
    /* JADX WARN: Type inference failed for: r9v23 */
    /* JADX WARN: Type inference failed for: r9v24 */
    /* JADX WARN: Type inference failed for: r9v25 */
    /* JADX WARN: Type inference failed for: r9v26 */
    /* JADX WARN: Type inference failed for: r9v27 */
    /* JADX WARN: Type inference failed for: r9v4, types: [java.lang.AutoCloseable] */
    /* JADX WARN: Type inference failed for: r9v5 */
    /* JADX WARN: Type inference failed for: r9v9 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void collectEmmCertificates(com.android.internal.pm.parsing.pkg.ParsedPackage r36, android.content.Context r37, boolean r38) throws java.lang.Exception {
        /*
            Method dump skipped, instructions count: 2131
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.pm.VivoPmsUtils.collectEmmCertificates(com.android.internal.pm.parsing.pkg.ParsedPackage, android.content.Context, boolean):void");
    }

    private static String[] convertStringsToArray(String inputStrings) {
        String[] outputStringArray = inputStrings.split(";");
        return outputStringArray;
    }

    private static String getPublicKey() throws IOException {
        File pkgFile = new File(PUBLIC_KEY);
        if (!pkgFile.exists() || 0 == pkgFile.length()) {
            return null;
        }
        BufferedReader reader = null;
        try {
            try {
                reader = new BufferedReader(new FileReader(pkgFile));
                StringBuilder sb = new StringBuilder();
                while (true) {
                    String line = reader.readLine();
                    if (line == null) {
                        break;
                    }
                    if (!line.contains("---")) {
                        sb.append(line);
                    }
                }
                String string = sb.toString();
                try {
                    reader.close();
                } catch (IOException e) {
                }
                return string;
            } catch (IOException e2) {
                e2.printStackTrace();
                if (reader == null) {
                    return null;
                }
                try {
                    reader.close();
                    return null;
                } catch (IOException e3) {
                    return null;
                }
            }
        } catch (Throwable th) {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e4) {
                }
            }
            throw th;
        }
    }

    private static boolean verifySignature(String content, String encodedSign) throws InvalidKeySpecException, NoSuchAlgorithmException, SignatureException, InvalidKeyException {
        try {
            String publicKey = getPublicKey();
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            byte[] decodedKey = decode(publicKey);
            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(decodedKey);
            PublicKey pubKey = keyFactory.generatePublic(keySpec);
            java.security.Signature signature = java.security.Signature.getInstance("SHA256WithRSA");
            signature.initVerify(pubKey);
            signature.update(content.getBytes());
            boolean result = signature.verify(Base64.decode(encodedSign, 0));
            return result;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static boolean compareDigest(String apkHash, byte[] content, String algorithm) throws NoSuchAlgorithmException {
        try {
            MessageDigest md = MessageDigest.getInstance(algorithm);
            md.update(content);
            String result = bytes2Hex(md.digest());
            if (!result.equals(apkHash)) {
                return false;
            }
            return true;
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return false;
        }
    }

    private static boolean checkDateValid(String validPeriod) {
        if (TextUtils.isEmpty(validPeriod)) {
            return false;
        }
        String[] validPeriodArray = validPeriod.split("from | to ");
        try {
            Calendar calFrom = Calendar.getInstance();
            Calendar calTo = Calendar.getInstance();
            calFrom.setTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(validPeriodArray[1]));
            calTo.setTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(validPeriodArray[2]));
            long currentTime = System.currentTimeMillis();
            if (calFrom.getTimeInMillis() <= currentTime) {
                if (currentTime <= calTo.getTimeInMillis()) {
                    return true;
                }
            }
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return false;
    }

    private static String getCertificateName(StrictJarFile jarFile) throws IOException {
        String path = null;
        Iterator<ZipEntry> i = jarFile.iterator();
        while (i.hasNext()) {
            ZipEntry entry = i.next();
            if (!entry.isDirectory()) {
                path = entry.getName();
                if (path.startsWith("META-INF/") && (path.endsWith(".DSA") || path.endsWith(".RSA") || path.endsWith(".EC"))) {
                    return path;
                }
            }
        }
        return path;
    }

    private static String bytes2Hex(byte[] bytes) {
        String result = "";
        for (byte b : bytes) {
            String tmp = Integer.toHexString(b & UnsignedBytes.MAX_VALUE);
            if (tmp.length() == 1) {
                result = result + "0";
            }
            result = result + tmp;
        }
        return result;
    }

    public static void closeQuietly(StrictJarFile jarFile) {
        if (jarFile != null) {
            try {
                jarFile.close();
            } catch (Exception e) {
            }
        }
    }

    public static String encode(byte[] data) {
        StringBuffer sb = new StringBuffer();
        int len = data.length;
        int b1 = 0;
        while (true) {
            if (b1 >= len) {
                break;
            }
            int i = b1 + 1;
            int b12 = data[b1] & 255;
            if (i == len) {
                sb.append(base64EncodeChars[b12 >>> 2]);
                sb.append(base64EncodeChars[(b12 & 3) << 4]);
                break;
            }
            int i2 = i + 1;
            int b2 = data[i] & 255;
            if (i2 == len) {
                sb.append(base64EncodeChars[b12 >>> 2]);
                sb.append(base64EncodeChars[((b12 & 3) << 4) | ((b2 & 240) >>> 4)]);
                sb.append(base64EncodeChars[(b2 & 15) << 2]);
                break;
            }
            int i3 = i2 + 1;
            int b3 = data[i2] & 255;
            sb.append(base64EncodeChars[b12 >>> 2]);
            sb.append(base64EncodeChars[((b12 & 3) << 4) | ((b2 & 240) >>> 4)]);
            sb.append(base64EncodeChars[((b2 & 15) << 2) | ((b3 & 192) >>> 6)]);
            sb.append(base64EncodeChars[b3 & 63]);
            b1 = i3;
        }
        return sb.toString();
    }

    public static byte[] decode(String str) throws UnsupportedEncodingException {
        return decodePrivate(str);
    }

    private static byte[] decodePrivate(String str) throws UnsupportedEncodingException {
        StringBuffer sb = new StringBuffer();
        byte[] data = str.getBytes("US-ASCII");
        int len = data.length;
        int i = 0;
        while (len - i >= 4) {
            int i2 = i + 1;
            byte b1 = base64DecodeChars[data[i]];
            int i3 = i2 + 1;
            byte b2 = base64DecodeChars[data[i2]];
            sb.append((char) ((b1 << 2) | ((b2 & 48) >>> 4)));
            int i4 = i3 + 1;
            byte b3 = base64DecodeChars[data[i3]];
            sb.append((char) (((b3 & 60) >>> 2) | ((b2 & Ascii.SI) << 4)));
            int b4 = base64DecodeChars[data[i4]];
            sb.append((char) (((b3 & 3) << 6) | b4));
            i = i4 + 1;
        }
        int dis = len - i;
        if (1 == dis) {
            int i5 = i + 1;
            byte b12 = base64DecodeChars[data[i]];
            int temp = b12 << 2;
            if (temp > 0) {
                sb.append((char) temp);
            }
        } else if (2 == dis) {
            int i6 = i + 1;
            byte b13 = base64DecodeChars[data[i]];
            int i7 = i6 + 1;
            byte b22 = base64DecodeChars[data[i6]];
            sb.append((char) ((b13 << 2) | ((b22 & 48) >>> 4)));
            int temp2 = (b22 & Ascii.SI) << 4;
            if (temp2 > 0) {
                sb.append((char) temp2);
            }
        } else if (3 == dis) {
            int i8 = i + 1;
            byte b14 = base64DecodeChars[data[i]];
            int i9 = i8 + 1;
            byte b23 = base64DecodeChars[data[i8]];
            sb.append((char) ((b14 << 2) | ((b23 & 48) >>> 4)));
            int i10 = i9 + 1;
            byte b32 = base64DecodeChars[data[i9]];
            sb.append((char) (((b32 & 60) >>> 2) | ((b23 & Ascii.SI) << 4)));
            int temp3 = (b32 & 3) << 6;
            if (temp3 > 0) {
                sb.append((char) temp3);
            }
        }
        return sb.toString().getBytes("iso8859-1");
    }

    private static String getDeveloperKey(File apkfile) throws Exception {
        String signature = null;
        JarFile jarFile = null;
        try {
            try {
                jarFile = new JarFile(apkfile);
                JarEntry je = jarFile.getJarEntry(ANDROID_MANIFEST_FILENAME);
                byte[] readBuffer = new byte[8192];
                Certificate[] certs = loadCertificates(jarFile, je, readBuffer);
                if (certs != null && certs.length >= 1) {
                    signature = encodeBytes(certs[0].getEncoded());
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            return signature;
        } finally {
            VivoIoUtils.closeQuietly(jarFile);
        }
    }

    private static Certificate[] loadCertificates(JarFile jarFile, JarEntry je, byte[] readBuffer) throws Exception {
        InputStream is = null;
        try {
            is = jarFile.getInputStream(je);
            while (is.read(readBuffer, 0, readBuffer.length) != -1) {
            }
            return je != null ? je.getCertificates() : null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        } finally {
            VivoIoUtils.closeQuietly(is);
        }
    }

    private static String encodeBytes(byte[] bytes) throws NoSuchAlgorithmException {
        byte[] originalBytes = null;
        try {
            MessageDigest md5 = MessageDigest.getInstance("MD5");
            md5.update(bytes);
            originalBytes = md5.digest();
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
        }
        return encodeBytes2(originalBytes);
    }

    private static String encodeBytes2(byte[] bArr) {
        StringBuffer buf = new StringBuffer();
        for (int offset = 0; offset < bArr.length; offset++) {
            int i = bArr[offset];
            if (i < 0) {
                i += 256;
            }
            if (i < 16) {
                buf.append("0");
            }
            buf.append(Integer.toHexString(i));
        }
        return buf.toString();
    }

    public class EmmPackage {
        public boolean add;
        public Bundle info;
        public String packageName;
        public int userHandle;

        public EmmPackage(String packageName, Bundle info, boolean add, int userHandle) {
            this.packageName = packageName;
            this.info = info;
            this.add = add;
            this.userHandle = userHandle;
        }
    }

    public void addEmmPackageCache(EmmPackage emmPackage) {
        this.emmPackageCacheList.add(emmPackage);
    }

    public static boolean isSupportCurrentPlatform(ParsedPackage packageToScan, IPackageInstallObserver2 observer) {
        try {
            String packageName = packageToScan.getPackageName();
            Bundle metaData = packageToScan.getMetaData();
            if (metaData == null) {
                VSlog.e(TAG, " " + packageName + " do not set metaData, so do not intercept ");
                return true;
            }
            if (!isSupportOverseas(packageName, metaData, observer) || !isSupportSeries(packageName, metaData, observer) || !isSupportRomVersion(packageName, metaData, observer) || !isSupportOsName(packageName, metaData, observer) || !isSupportAndroidVersion(packageName, metaData, observer)) {
                return false;
            }
            if (isSupportAbi(packageToScan, metaData)) {
                return isSupportInstall(packageName, metaData, observer) && isSupportDeviceType(packageName, metaData, observer) && isSupportMarket(packageName, metaData, observer);
            }
            String msg = packageName + " can not be installed, because its supported abi is not right";
            callOnPackageInstalled(packageName, observer, msg);
            return false;
        } catch (Throwable e) {
            VSlog.e(TAG, e.toString());
            return true;
        }
    }

    private static void callOnPackageInstalled(String packageName, IPackageInstallObserver2 observer, String msg) {
        try {
            VSlog.w(TAG, msg);
            if (observer != null) {
                observer.onPackageInstalled(packageName, -911, msg + ",pls check 'compatibility' on Androidmanifest.xml", (Bundle) null);
            }
        } catch (Exception e) {
            VSlog.e(TAG, " callOnPackageInstalled failed!!!" + e);
        }
    }

    private static boolean isSupportSeries(String packageName, Bundle metaData, IPackageInstallObserver2 observer) {
        String[] verArray;
        String metaSeries = metaData.getString(META_DATA_SUPPORT_SERIES);
        if (TextUtils.isEmpty(metaSeries) || (verArray = metaSeries.split(SPLIT_FLAG)) == null || verArray.length == 0 || ArrayUtils.contains(verArray, mSeries)) {
            return true;
        }
        String msg = packageName + " can not be installed, because metaSeries is " + Arrays.toString(verArray) + " but mSeries is " + mSeries;
        callOnPackageInstalled(packageName, observer, msg);
        return false;
    }

    public static boolean isSupportAbi(ParsedPackage packageToScan, Bundle metaData) throws Exception {
        if (metaData == null) {
            VSlog.i(TAG, "isSupportAbi metaData is null");
            return true;
        }
        String metaDataAbi = metaData.getString(META_DATA_SUPPORT_ABI);
        if (TextUtils.isEmpty(metaDataAbi)) {
            return true;
        }
        String[] verArray = metaDataAbi.split(SPLIT_FLAG);
        String currentScanedAbi = AndroidPackageUtils.getRawPrimaryCpuAbi(packageToScan);
        if (packageToScan.getSharedUserId() != null) {
            currentScanedAbi = getApkAbi(packageToScan, currentScanedAbi);
        }
        if (verArray == null || verArray.length == 0) {
            return true;
        }
        if (verArray.length == 1) {
            if (currentScanedAbi == null) {
                return false;
            }
            if (!"arm64-v8a".equals(currentScanedAbi) || BIT64.equals(metaDataAbi)) {
                return !("armeabi".equals(currentScanedAbi) || "armeabi-v7a".equals(currentScanedAbi)) || BIT32.equals(metaDataAbi);
            }
            return false;
        }
        if (verArray.length != 2) {
            return true;
        }
        if ("arm64-v8a".equals(currentScanedAbi) && mIsBIT64Platform) {
            return true;
        }
        return ("armeabi".equals(currentScanedAbi) || "armeabi-v7a".equals(currentScanedAbi)) && !mIsBIT64Platform;
    }

    private static String getApkAbi(AndroidPackage pkg, String currentAbi) throws Exception {
        String primaryAbi = null;
        NativeLibraryHelper.Handle handle = null;
        try {
            handle = AndroidPackageUtils.createNativeLibraryHandle(pkg);
            if (pkg.isMultiArch()) {
                int abi32 = Build.SUPPORTED_32_BIT_ABIS.length > 0 ? NativeLibraryHelper.findSupportedAbi(handle, Build.SUPPORTED_32_BIT_ABIS) : -114;
                int abi64 = Build.SUPPORTED_64_BIT_ABIS.length > 0 ? NativeLibraryHelper.findSupportedAbi(handle, Build.SUPPORTED_64_BIT_ABIS) : -114;
                if (abi64 >= 0) {
                    primaryAbi = (!pkg.is32BitAbiPreferred() || abi32 < 0) ? Build.SUPPORTED_64_BIT_ABIS[abi64] : Build.SUPPORTED_32_BIT_ABIS[abi32];
                } else if (abi32 >= 0) {
                    primaryAbi = Build.SUPPORTED_32_BIT_ABIS[abi32];
                }
            } else {
                int abiRes = NativeLibraryHelper.findSupportedAbi(handle, Build.SUPPORTED_ABIS);
                if (abiRes >= 0) {
                    primaryAbi = Build.SUPPORTED_ABIS[abiRes];
                }
            }
            return primaryAbi;
        } catch (Exception e) {
            VSlog.e(TAG, "getapkabi failed:" + e.getMessage());
            return currentAbi;
        } finally {
            VivoIoUtils.closeQuietly(handle);
        }
    }

    private static boolean isSupportInstall(String packageName, Bundle metaData, IPackageInstallObserver2 observer) {
        try {
            if (metaData == null) {
                VSlog.i(TAG, "isSupportInstall metaData is null");
                return true;
            }
            String not_install = metaData.getString(META_DATA_SUPPORT_NOT_INSTALL);
            if (TextUtils.isEmpty(not_install) || !"1".equals(not_install)) {
                return true;
            }
            String msg = packageName + " can not be installed, because it do not support install.";
            callOnPackageInstalled(packageName, observer, msg);
            return false;
        } catch (Throwable e) {
            VSlog.e(TAG, e.toString());
            return true;
        }
    }

    public static boolean isSupportDeviceType(String packageName, Bundle metaData, IPackageInstallObserver2 observer) {
        if (metaData == null) {
            VSlog.i(TAG, "isSupportDeviceType metaData is null");
            return true;
        }
        String metaDeviceType = metaData.getString(META_DATA_SUPPORT_DEVICETYPE);
        if (TextUtils.isEmpty(metaDeviceType)) {
            return true;
        }
        String[] verArray = metaDeviceType.split(SPLIT_FLAG);
        String currentDeviceType = FtDeviceInfo.getDeviceType();
        if (verArray == null || verArray.length == 0 || ArrayUtils.contains(verArray, currentDeviceType)) {
            return true;
        }
        String msg = packageName + " can not be installed, because metaDeviceType is " + Arrays.toString(verArray) + " but currentDeviceType is " + currentDeviceType;
        callOnPackageInstalled(packageName, observer, msg);
        return false;
    }

    private static boolean isSupportOverseas(String packageName, Bundle metaData, IPackageInstallObserver2 observer) {
        try {
            if (metaData == null) {
                VSlog.i(TAG, "isSupportOverseas metaData is null");
                return true;
            }
            String overseas = metaData.getString(META_DATA_SUPPORT_OVERSEAS);
            if (TextUtils.isEmpty(overseas)) {
                return true;
            }
            if ((mIsOverseas && overseas.contains("1")) || (!mIsOverseas && overseas.contains("0"))) {
                return true;
            }
            String errorMsg = packageName + " can not be installed, because its supported overseas is:" + overseas + " but current platform is: " + mIsOverseas;
            callOnPackageInstalled(packageName, observer, errorMsg);
            return false;
        } catch (Throwable e) {
            VSlog.e(TAG, e.toString());
            return true;
        }
    }

    public static boolean isSupportOsName(String packageName, Bundle metaData, IPackageInstallObserver2 observer) {
        boolean support = false;
        try {
            if (metaData == null) {
                VSlog.i(TAG, "isSupportOsName metaData is null");
                return true;
            }
            String osName = metaData.getString(META_DATA_SUPPORT_OS_NAME);
            if (TextUtils.isEmpty(osName)) {
                return true;
            }
            String[] verArray = osName.split(SPLIT_FLAG);
            String currentOsName = getOsName();
            if (currentOsName != null && verArray != null) {
                if (!isValidConfig(verArray)) {
                    String msg = packageName + " can not be installed, because META_DATA_SUPPORT_OS_NAME in your meta-data is wrong! Pls check your meta-data.";
                    callOnPackageInstalled(packageName, observer, msg);
                    return false;
                }
                int index = 0;
                while (true) {
                    if (index >= verArray.length) {
                        break;
                    }
                    if (!currentOsName.equals(verArray[index])) {
                        index++;
                    } else {
                        support = true;
                        break;
                    }
                }
                if (!support) {
                    String msg2 = packageName + " can not be installed, because its supported osName is:" + osName + " but current platform is: " + currentOsName;
                    callOnPackageInstalled(packageName, observer, msg2);
                }
                return support;
            }
            return true;
        } catch (Throwable th) {
            return true;
        }
    }

    private static boolean isSupportAndroidVersion(String packageName, Bundle metaData, IPackageInstallObserver2 observer) {
        try {
            if (metaData == null) {
                VSlog.i(TAG, "isSupportAndroidVersion metaData is null");
                return true;
            }
            String androidVersion = metaData.getString(META_DATA_SUPPORT_ANDROID_VERSION);
            if (TextUtils.isEmpty(androidVersion)) {
                return true;
            }
            boolean androidVersionResult = processVersionResult(androidVersion, Build.VERSION.SDK_INT);
            if (!androidVersionResult) {
                String msg = packageName + " can not be installed, because its supported androidVersion is:" + androidVersion + " but current platform is: " + androidVersionResult;
                callOnPackageInstalled(packageName, observer, msg);
            }
            return androidVersionResult;
        } catch (Throwable e) {
            VSlog.e(TAG, e.toString());
            return true;
        }
    }

    private static boolean isSupportRomVersion(String packageName, Bundle metaData, IPackageInstallObserver2 observer) {
        try {
            if (metaData == null) {
                VSlog.i(TAG, "isSupportAndroidVersion metaData is null");
                return true;
            }
            String configOsName = metaData.getString(META_DATA_SUPPORT_OS_NAME);
            if (TextUtils.isEmpty(configOsName)) {
                VSlog.d(TAG, "isSupportRomVersion configOsName is null");
                return true;
            }
            String currentOsName = getOsName();
            if (!configOsName.contains(currentOsName)) {
                VSlog.d(TAG, "isSupportRomVersion currentOsName = " + currentOsName + ",is error");
                return false;
            }
            String romVersion = metaData.getString(String.format(META_DATA_SUPPORT_ROM_VERSION, currentOsName));
            if (TextUtils.isEmpty(romVersion)) {
                VSlog.d(TAG, "isSupportRomVersion romVersion is null");
                return true;
            }
            boolean romVersionResult = processVersionResult(romVersion, mCurrentRomVersion);
            if (!romVersionResult) {
                String msg = packageName + " can not be installed, because its supported romVersion is:" + romVersion + " but current platform is: " + mCurrentRomVersion;
                callOnPackageInstalled(packageName, observer, msg);
            }
            return romVersionResult;
        } catch (Throwable e) {
            VSlog.e(TAG, e.toString());
            return true;
        }
    }

    private static boolean isSupportMarket(String packageName, Bundle metaData, IPackageInstallObserver2 observer) {
        String[] verArray;
        String[] dynArray;
        if (metaData == null) {
            VSlog.i(TAG, "isSupportMarket metaData is null");
            return true;
        }
        String region = metaData.getString(META_DATA_SUPPORT_REGION);
        if (TextUtils.isEmpty(region)) {
            return true;
        }
        if (region.startsWith(EXCEPT) && region.endsWith(mCurrentRegion)) {
            String msg = packageName + " can not be installed, because metaRegion is " + region + " but currentRegion is " + mCurrentRegion;
            callOnPackageInstalled(msg, observer, msg);
            return false;
        }
        if (region.startsWith(EXCEPT) || (verArray = region.split(SPLIT_FLAG)) == null || verArray.length == 0) {
            return true;
        }
        if (!ArrayUtils.contains(verArray, mCurrentRegion)) {
            String msg2 = packageName + " can not be installed, because metaRegion is " + Arrays.toString(verArray) + " but currentRegion is " + mCurrentRegion;
            callOnPackageInstalled(packageName, observer, msg2);
            return false;
        }
        if ("W30".equals(mCurrentRegion) && !TextUtils.isEmpty(mCurrentDyn)) {
            String dynType = metaData.getString(META_DATA_SUPPORT_DYN);
            if (TextUtils.isEmpty(dynType)) {
                return true;
            }
            if (dynType.startsWith(EXCEPT) && region.endsWith(mCurrentDyn)) {
                String msg3 = packageName + " can not be installed, because metaDyn is " + dynType + " but currentRegion is " + mCurrentDyn;
                callOnPackageInstalled(packageName, observer, msg3);
                return false;
            }
            if (!dynType.startsWith(EXCEPT) && (dynArray = dynType.split(SPLIT_FLAG)) != null && dynArray.length != 0 && !ArrayUtils.contains(dynArray, mCurrentDyn)) {
                String msg4 = packageName + " can not be installed, because metaDyn is " + Arrays.toString(dynArray) + " but currentdyn is " + mCurrentDyn;
                callOnPackageInstalled(packageName, observer, msg4);
                return false;
            }
        }
        return true;
    }

    private static String getOsName() {
        try {
            String currentOsName = FtBuild.getOsName();
            return currentOsName;
        } catch (Throwable th) {
            return FUNTOUCH;
        }
    }

    private static boolean processVersionResult(String configVersion, float currentVersion) {
        List<PlatformVersionInfo> platformVersionInfos = fliterVersionInfo(configVersion);
        for (PlatformVersionInfo platformVersionInfo : platformVersionInfos) {
            boolean support = true;
            if (platformVersionInfo.getVersionType() == PlatformVersionInfo.NORMAL_TYPE) {
                if (platformVersionInfo.getVersion() != currentVersion) {
                    support = false;
                }
            } else if (platformVersionInfo.getVersionType() == PlatformVersionInfo.BEFORE_TYPE) {
                if (platformVersionInfo.getVersion() < currentVersion) {
                    support = false;
                }
            } else if (platformVersionInfo.getVersionType() == PlatformVersionInfo.LAST_TYPE) {
                if (platformVersionInfo.getVersion() > currentVersion) {
                    support = false;
                }
            } else if (platformVersionInfo.getVersionType() == PlatformVersionInfo.EXCEPT_TYPE && platformVersionInfo.getVersion() == currentVersion) {
                support = false;
            }
            if (support) {
                return true;
            }
        }
        return false;
    }

    private static List<PlatformVersionInfo> fliterVersionInfo(String configVersion) {
        String[] verArray;
        List<PlatformVersionInfo> platformVersionInfos = new ArrayList<>();
        if (TextUtils.isEmpty(configVersion) || (verArray = configVersion.split(SPLIT_FLAG)) == null) {
            return platformVersionInfos;
        }
        for (int index = 0; index < verArray.length; index++) {
            PlatformVersionInfo platformVersionInfo = new PlatformVersionInfo();
            String version = Pattern.compile("[+!-]").matcher(verArray[index]).replaceAll("").trim();
            if (verArray[index].endsWith(BEFORE)) {
                platformVersionInfo.setVersionType(PlatformVersionInfo.BEFORE_TYPE);
            } else if (verArray[index].endsWith(LAST)) {
                platformVersionInfo.setVersionType(PlatformVersionInfo.LAST_TYPE);
            } else if (verArray[index].startsWith(EXCEPT)) {
                platformVersionInfo.setVersionType(PlatformVersionInfo.EXCEPT_TYPE);
            } else {
                version = verArray[index];
                platformVersionInfo.setVersionType(PlatformVersionInfo.NORMAL_TYPE);
            }
            if (!TextUtils.isEmpty(version)) {
                platformVersionInfo.setVersion(Float.valueOf(version).floatValue());
                platformVersionInfos.add(platformVersionInfo);
            }
        }
        return platformVersionInfos;
    }

    private static boolean isValidConfig(String[] configArray) {
        if (configArray == null) {
            return true;
        }
        for (int index = 0; index < configArray.length; index++) {
            if (TextUtils.isEmpty(configArray[index]) || "null".equals(configArray[index])) {
                return false;
            }
        }
        return true;
    }

    public static class PlatformVersionInfo {
        private float version;
        private int versionType;
        public static int NORMAL_TYPE = 1;
        public static int BEFORE_TYPE = 2;
        public static int LAST_TYPE = 3;
        public static int EXCEPT_TYPE = 4;

        public int getVersionType() {
            return this.versionType;
        }

        public void setVersionType(int versionType) {
            this.versionType = versionType;
        }

        public float getVersion() {
            return this.version;
        }

        public void setVersion(float version) {
            this.version = version;
        }
    }

    public boolean isNotSupportAdbUninstall(String packageName) {
        Bundle metadata;
        if (this.mAdbUninstallBlackList.contains(packageName)) {
            VSlog.w(TAG, packageName + " can not be uninstall by shell. sblacklist");
            return true;
        }
        if (this.mPKMService.getPackageInstallerPackageName().equals(packageName) || this.mPKMService.mIPackageManager.getPermissionControllerPackageName().equals(packageName)) {
            return true;
        }
        AndroidPackage pkg = (AndroidPackage) this.mPKMService.mPackages.get(packageName);
        if (pkg != null && (metadata = pkg.getMetaData()) != null && "1".equals(metadata.getString(META_DATA_NOT_ADB_UNINSTALL))) {
            VSlog.w(TAG, packageName + " can not be uninstall by shell. metadata");
            return true;
        }
        return false;
    }

    public boolean isInstallBroadcastControl(Context context) {
        if (this.mInstallBroadcastControl == -1) {
            final ContentResolver resolver = context.getContentResolver();
            this.mInstallBroadcastControl = Settings.Secure.getInt(resolver, "install_broadcast_control", 0);
            resolver.registerContentObserver(Settings.Secure.getUriFor("install_broadcast_control"), false, new ContentObserver(VivoPmsThread.getHandler()) { // from class: com.android.server.pm.VivoPmsUtils.7
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange) {
                    VivoPmsUtils.this.mInstallBroadcastControl = Settings.Secure.getInt(resolver, "install_broadcast_control", 0);
                }
            }, -1);
        }
        return this.mInstallBroadcastControl == 1;
    }
}
