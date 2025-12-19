package com.android.server.devicepolicy;

import android.R;
import android.app.ActivityManager;
import android.app.ActivityTaskManager;
import android.app.AlarmManager;
import android.app.AppGlobals;
import android.app.AppOpsManager;
import android.app.INotificationManager;
import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.UserSwitchObserver;
import android.app.WallpaperManager;
import android.app.admin.DevicePolicyEventLogger;
import android.app.admin.DeviceStateCache;
import android.app.admin.IVivoCallStateCallback;
import android.app.admin.IVivoPolicyManagerCallback;
import android.app.admin.VivoPolicyManagerInternal;
import android.app.usage.NetworkStatsManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManagerInternal;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.IPackageDataObserver;
import android.content.pm.IPackageDeleteObserver;
import android.content.pm.IPackageManager;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PermissionInfo;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.content.pm.SuspendDialogInfo;
import android.content.pm.UserInfo;
import android.content.pm.VersionedPackage;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Point;
import android.graphics.Rect;
import android.hardware.display.ColorDisplayManager;
import android.net.NetworkPolicyManager;
import android.net.TetheringManager;
import android.net.Uri;
import android.net.VpnManager;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiManager;
import android.nfc.NfcAdapter;
import android.nfc.NfcManager;
import android.os.BatteryStatsManager;
import android.os.BatteryUsageStats;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.FileUtils;
import android.os.FtBuild;
import android.os.Handler;
import android.os.IBinder;
import android.os.IRemoteCallback;
import android.os.Looper;
import android.os.Message;
import android.os.Parcelable;
import android.os.PersistableBundle;
import android.os.PowerManager;
import android.os.Process;
import android.os.RemoteCallback;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.StatFs;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UidBatteryConsumer;
import android.os.UserHandle;
import android.os.UserManager;
import android.os.storage.IStorageManager;
import android.os.storage.StorageEventListener;
import android.os.storage.StorageManager;
import android.os.storage.VolumeInfo;
import android.permission.IPermissionManager;
import android.permission.PermissionControllerManager;
import android.permission.PermissionManager;
import android.provider.Settings;
import android.security.LegacyVpnProfileStore;
import android.telecom.TelecomManager;
import android.telephony.FtTelephonyAdapter;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.telephony.data.ApnSetting;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.Base64;
import android.util.DisplayMetrics;
import android.util.JsonReader;
import android.util.Log;
import android.util.SparseArray;
import android.util.Xml;
import android.view.IWindowManager;
import android.view.WindowManager;
import android.view.WindowManagerGlobal;
import android.view.accessibility.IAccessibilityManager;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.window.ScreenCapture;
import com.android.internal.app.IAppOpsCallback;
import com.android.internal.app.IAppOpsService;
import com.android.internal.app.LocalePicker;
import com.android.internal.net.VpnProfile;
import com.android.internal.notification.SystemNotificationChannels;
import com.android.internal.statusbar.IStatusBarService;
import com.android.internal.telephony.ITelephony;
import com.android.internal.telephony.SmsApplication;
import com.android.internal.util.ArrayUtils;
import com.android.internal.util.FastXmlSerializer;
import com.android.internal.util.JournaledFile;
import com.android.internal.util.Preconditions;
import com.android.server.LocalServices;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.am.firewall.VivoJumpPromptController;
import com.android.server.audio.VivoAudioServiceImpl;
import com.android.server.devicepolicy.utils.ApnHelper;
import com.android.server.devicepolicy.utils.VivoAdminInfo;
import com.android.server.devicepolicy.utils.VivoEmmInfo;
import com.android.server.devicepolicy.utils.VivoUtils;
import com.android.server.display.color.displayenhance.HawkeyeDisplayEnhanceController;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.android.server.display.color.displayenhance.Sdr2HdrSwDisplayEnhanceController;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.notification.VivoSuperXNotificationManager;
import com.android.server.pm.UserManagerInternal;
import com.android.server.pm.UserManagerService;
import com.android.server.policy.InputExceptionReport;
import com.android.server.wm.ActivityAssistInfo;
import com.android.server.wm.ActivityTaskManagerInternal;
import com.android.server.wm.VivoDragDropReport;
import com.android.server.wm.VivoMultiWindowConfig;
import com.android.server.wm.VivoSplitScreenManagerService;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.mediametrics.audio.buscc.VivoBusCcAnchor;
import com.vivo.services.mediametrics.audio.subsystemcrash.VivoSubsystemCrashAnchor;
import com.vivo.services.mediametrics.audio.subsystempcm.VivoSubsystemPcmAnchor;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.qos.scene.SceneConstants;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.rms.sdk.RmsSceneType;
import com.vivo.services.security.client.VivoPermissionManager;
import com.vivo.services.security.client.VivoPermissionType;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Cipher;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlSerializer;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vgc.AbsVivoVgcManager;

/* loaded from: classes.dex */
public class VivoCustomDpmsImpl implements IVivoCustomDpms {
    public static final String ACTION_EMM_VCODE = "vivo.app.action.VIVO_EMM_VCODE";
    private static final int ADD_PACKAGE_TO_PRELOAD = 1;
    private static final String ANTI_FREEZE_LIST = "enterprise_app_anti_freeze_list";
    private static final String ATTR_MODIFY = "modify";
    private static final String ATTR_TYPE = "type";
    private static final String ATTR_VALUE = "value";
    private static final String BRING_UP_ALLOWED = "allowed";
    private static final String BRING_UP_DEFAULT_WHITE = "default_white";
    private static final String BRING_UP_PKGNAME = "package_name";
    private static final String CUSTOM_SHORT_NAME_DEFAULT = "common";
    private static final String CUSTOM_TOOL_NAME = "com.vivo.customtool";
    private static final int CUSTOM_TYPE_DEBUG = 1;
    private static final int CUSTOM_TYPE_DEFAULT = 0;
    private static final boolean DEBUG = true;
    private static final ArrayMap<Integer, String> DEFAULT_POLICY_MAP;
    private static final String EMM_PERMISSION_ADMIN_OWNER = "EMM_ADMIN_OWNER";
    private static final String EMM_PERMISSION_APP_PACKAGE = "EMM_APP_PACKAGE";
    private static final String EMM_PERMISSION_APP_PERMISSION = "EMM_APP_PERMISSION";
    private static final String EMM_PERMISSION_APP_RUNNING = "EMM_APP_RUNNING";
    private static final String EMM_PERMISSION_BLUETOOTH = "EMM_PERI_BLUETOOTH";
    private static final String EMM_PERMISSION_CAMERA = "EMM_PERI_CAMERA";
    private static final String EMM_PERMISSION_EXTERNAL_STORAGE = "EMM_PERI_EXTERNAL_STORAGE";
    private static final String EMM_PERMISSION_LOCATION = "EMM_PERI_LOCATION";
    private static final String EMM_PERMISSION_MICROPHONE = "EMM_PERI_MICROPHONE";
    private static final String EMM_PERMISSION_NETWORK = "EMM_NETWORK";
    private static final String EMM_PERMISSION_NET_ADDRESS = "EMM_NET_ADDRESS";
    private static final String EMM_PERMISSION_NET_APN = "EMM_NET_APN";
    private static final String EMM_PERMISSION_NET_VPN = "EMM_NET_VPN";
    private static final String EMM_PERMISSION_NFC = "EMM_PERI_NFC";
    private static final String EMM_PERMISSION_OPERATION = "EMM_OPERATION";
    private static final String EMM_PERMISSION_OPER_ACCOUNT = "EMM_OPER_ACCOUNT";
    private static final String EMM_PERMISSION_OPER_BACKUP_RESET = "EMM_OPER_BACKUP_RESET";
    private static final String EMM_PERMISSION_OPER_DATA_TIME = "EMM_OPER_DATA_TIME";
    private static final String EMM_PERMISSION_OPER_DISPALY_BRIGHTNESS = "EMM_OPER_DISPALY_BRIGHTNESS";
    private static final String EMM_PERMISSION_OPER_HARD_RESET = "EMM_OPER_HARD_RESET";
    private static final String EMM_PERMISSION_OPER_INPUT = "EMM_OPER_INPUT";
    private static final String EMM_PERMISSION_OPER_KEY_EVENT = "EMM_OPER_KEY_EVENT";
    private static final String EMM_PERMISSION_OPER_LOCALE = "EMM_OPER_LOCALE";
    private static final String EMM_PERMISSION_SEC_LOCK_PASSWORD = "EMM_SEC_LOCK_PASSWORD";
    private static final String EMM_PERMISSION_SPEAKER = "EMM_PERI_SPEAKER";
    private static final String EMM_PERMISSION_TELECOM = "EMM_TELECOM";
    private static final String EMM_PERMISSION_TELE_CALL = "EMM_TELE_CALL";
    private static final String EMM_PERMISSION_TELE_MMS = "EMM_TELE_MMS";
    private static final String EMM_PERMISSION_UPGRADE = "EMM_UPGRADE";
    private static final String EMM_PERMISSION_USB = "EMM_PERI_USB";
    private static final String EMM_PERMISSION_USER = "EMM_USER";
    private static final String EMM_PERMISSION_WLAN = "EMM_PERI_WLAN";
    private static final int GESTURE_CLASSIC = 1;
    private static final int GESTURE_FULL_SCREEN = 2;
    private static final int GESTURE_KEY = 0;
    private static final int MAX_ITEMS_TO_LIST = 10;
    private static final int MIN_POWER_THRESHOLD_MILLI_AMP = 5;
    private static final String PATH_OTG = "/sys/kernel/audio-max20328/unuseirq";
    private static final String PATH_OTG_NEW = "/sys/class/cms_class/custom_dis_otg";
    private static final String PERMISSION_MANAGER_CURRENT_STATE = "currentstate";
    private static final String PERMISSION_MANAGER_ISFORCE = "is_force";
    private static final String PERMISSION_MANAGER_PASSWORD_CRYPT_KEY = "iqoo11-14";
    private static final String PERMISSION_MANAGER_PKGNAME = "pkgname";
    private static final int PERMISSION_MANAGER_STATE_ALLOWED = 0;
    private static final int PERMISSION_MANAGER_STATE_FORBIDDEN = 1;
    private static final ArrayMap<Integer, String> POLID_PERMISSION_MAP;
    private static final ArrayMap<Integer, RestrictionItem> POLID_RESTRICTION_MAP;
    private static final String POWER_SLEEP_MODE_ENABLED = "power_sleep_mode_enabled";
    private static final String SDK_VERSION = "V3.1";
    private static final int SECONDS_IN_HOUR = 3600;
    private static final String SETTINGS_UPSLIDE_QUICK_APP_WITH_SMALL_WINDOW = "upslide_start_app_with_small_window";
    private static final String SETTINGS_UPSLIDE_QUICK_OPEN = "upslide_quick_open_launch_apps";
    private static final String SETTINGS_UPSLIDE_QUICK_SMALL_WINDOW = "upslide_open_quick_app_small_window";
    private static final String SETTING_GLOBAL_REFRESH = "vivo_screen_refresh_rate_mode";
    private static final String SETTING_SECURE_GESTURE = "navigation_gesture_on";
    private static final String SPEED_UP_ACTION_NAME = "com.android.KILL_BG_APPS_SERVICE";
    private static final String SPEED_UP_PACKAGE_NAME = "com.vivo.upslide";
    private static final String TAG_ADMIN_PASSWORD_TOKEN = "admin-password-token";
    private static final boolean TEST_FLAG = true;
    private static final int TRAFF_DIRECT_BOTH = 0;
    private static final int TRAFF_DIRECT_DOWNLOAD = 1;
    private static final int TRAFF_DIRECT_UPLOAD = 2;
    private static final int TRAFF_MODE_BOTH = 0;
    private static final int TRAFF_MODE_MOBILE = 1;
    private static final int TRAFF_MODE_WLAN = 2;
    private static final String TYPE_REQUEST_DPMS_PERSISTENT = "type_request_dpms_persistent";
    private static final String VIVO_EMM_NAME = "com.vivo.emmTest";
    private static final String VIVO_LOG_TAG = "VDPMS";
    private static final String VIVO_MDM_NAME = "com.vivo.ep.client";
    public static final int VIVO_RESTRICTION_POLICY_TELECOM_5G_SMS = 424;
    private static final int VIVO_STATUS_BAR_DISABLE2_MASK = 1;
    private static final int VIVO_STATUS_BAR_DISABLE_MASK = 34013184;
    private static final int mStatsType = 0;
    private String FEATURE_VGC_GN_CUST;
    private ApnHelper apnHelper;
    private ActivityManager mActivityManager;
    private AlarmManager mAlarmManager;
    private AppOpsManager mAppOpsManager;
    private ContentResolver mContentResolver;
    private Context mContext;
    private int mDefaultPolicyUser;
    private DeviceContentObserver mDeviceContentObserver;
    private DeviceInfo mDeviceInfo;
    private IAccessibilityManager mIAccessibilityManager;
    private IPackageManager mIPackageManager;
    private IPermissionManager mIPermissionManager;
    private ITelephony mITelephony;
    private boolean mIsEmmAPI;
    private boolean mIsRemoving;
    private int mLastCallState;
    private LocalService mLocalService;
    private NetworkStatsManager mNetworkStatsManager;
    private NfcManager mNfcManager;
    private NotificationManager mNotificationManager;
    private String mOpEntry;
    private PackageInfo mPackageInfo;
    private PermissionManager mPermissionManager;
    private DevicePolicyManagerService mService;
    private TelephonyManager mTelephonyManager;
    private UsageStatsManagerInternal mUsageStatsManager;
    private UserManager mUserManager;
    private UserManagerInternal mUserManagerInternal;
    private VivoPermissionManager mVivoPermissionManager;
    private VivoPolicyManagerInternal.VivoPolicyListener mVivoPolicyListener;
    private static final Uri BG_START_UP_URI = Uri.parse("content://com.vivo.permissionmanager.provider.permission/bg_start_up_apps");
    private static final Uri CONTROL_LOCK_SCRENN_URI = Uri.parse("content://com.vivo.permissionmanager.provider.permission/control_locked_screen_action");
    private static final Uri BG_ACTIVITY_URI = Uri.parse("content://com.vivo.permissionmanager.provider.permission/start_bg_activity");
    private static final Uri BRING_UP_CONTENT_URI = Uri.parse("content://com.vivo.appfilter.provider.secureprovider/bring_up_other_apps");
    private static final Uri READ_INSTALLED_URI = Uri.parse("content://com.vivo.permissionmanager.provider.permission/read_installed_apps");
    private static final Uri KEYGUARD_STYLE_URI = Uri.parse("content://com.vivo.keyguard.keyguardstyle");
    private static final boolean isSupportTF = "1".equals(SystemProperties.get("vold.decrypt.sd_card_support", "0"));
    private static final Uri AUTHORITY_URI = Uri.parse("content://com.vivo.browser");
    private static final Uri CONTENT_URI = Uri.withAppendedPath(AUTHORITY_URI, "history");
    private static final String[] sEmergencyNumsCTCC = {"110", "112", "911", "120", "119", "999", "122", "000", "08", "118"};
    public static List<String> ALLOW_DISABLED_SYSTEM_APP = new ArrayList(Arrays.asList("com.android.bbkmusic", "com.bbk.calendar", "com.android.BBKClock", "com.android.bbksoundrecorder", "com.vivo.Tips", "com.android.bbkcalculator", "com.android.notes", "com.vivo.compass", "com.vivo.FMRadio", "com.vivo.email", "com.android.VideoPlayer", "com.vivo.weather", "com.bbk.cloud", QoSConstants.PKG_VIVO_GAME, "com.vivo.space", "com.chaozh.iReader", "com.vivo.childrenmode", "com.bbk.VoiceAssistant", QoSConstants.PKG_AGENT, "com.vivo.magazine", "com.vivo.doubleinstance", "com.vivo.floatingball", "com.android.BBKCrontab", QoSConstants.PKG_VIVO_HIBOARD, "com.vivo.smartmultiwindow", "com.vivo.easyshare", "com.android.bbk.lockscreen3", "com.bbk.iqoo.feedback", "com.vivo.gamecube", "com.vivo.hybrid", VivoSuperXNotificationManager.ASSIST_PKG, QoSConstants.PKG_NAME_GLOBAL_SEARCH, "com.vivo.simplelauncher", "com.vivo.notes", "com.vivo.translator", "com.vivo.minigamecenter", "com.vivo.vhome", "com.vivo.familycare.local", "com.vivo.upnpserver", "com.vivo.share", "com.vivo.vivoconsole", "com.mobile.iroaming", "com.vivo.carlauncher", "com.vivo.vtouch", "com.vivo.favorite", "com.vivo.motionrecognition", "com.vivo.video.floating", "com.google.android.gms", QoSConstants.PKG_SMART_ANSWER, "com.vivo.moodcube", "com.vivo.carlauncher", "com.android.filemanager", "com.vivo.smartLife", "com.vivo.smartshot", "com.vivo.smartunlock", "com.bbk.theme", "com.android.stk", "com.vivo.quickpay", "com.vivo.vdfs", "com.vivo.SmartKey", "com.vivo.newsreader", "com.vivo.health", "com.vivo.findphone", "com.vivo.minscreen", "com.vivo.wallet"));
    private static final String AUTHORITY = "com.vivo.browser";
    public static List<String> DISALLOW_DISABLED_COMPONENT_SYSTEM_APP = new ArrayList(Arrays.asList("com.bbk.appstore", "com.iqoo.engineermode", "com.iqoo.user.engineermode", "com.vos.user.vit", AUTHORITY));
    public static final SparseArray<VivoPolicyData> mVivoUserData = new SparseArray<>();
    private static long mGlobalModify = 0;
    public static final String RESTORE_CARRIERS_URI = "content://telephony/carriers/restore";
    private static final Uri DEFAULTAPN_URI = Uri.parse(RESTORE_CARRIERS_URI);
    private static final List<Integer> PHONE_POLID = new ArrayList();
    private final List<String> MASK_EXEMPT_APP = new ArrayList(Arrays.asList("com.android.dialer", "com.android.contacts", "com.android.mms", QoSConstants.PKG_CALLER_UI, "com.vivo.sim.contacts", "com.android.providers.telephony", "com.iqoo.secure", "com.android.server.telecom", "com.vivo.sos"));
    private final List<String> SPECIAL_MASK_PERMISSION_APP = new ArrayList(Arrays.asList(QoSConstants.PKG_AGENT, VivoSuperXNotificationManager.ASSIST_PKG));
    private final List<String> MASK_PERMISSION_APP_REPLENISH = new ArrayList(Arrays.asList("com.vivo.familycare.local", "com.vivo.accessibility", "com.bbk.VoiceAssistant", "com.vivo.hybrid", "com.vivo.pay", "com.google.android.gms", QoSConstants.PKG_SMART_ANSWER, "com.bbk.account", "com.bbk.cloud", "com.vivo.remoteassistant"));
    private final HashMap<String, ComponentName> SETTINGS_MENU_COMPONENT_NAMES = new HashMap<String, ComponentName>() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl.1
        {
            put("suggestion", new ComponentName("com.android.settings", "com.android.settings.Settings$SuggestionSettings"));
            put("vivo_account", new ComponentName("com.android.settings", "com.android.settings.Settings$BbkAccountSettings"));
            put("device_info", new ComponentName("com.android.settings", "com.android.settings.Settings$MyDeviceInfoSettingsActivity"));
            put("airplane_mode", new ComponentName("com.android.settings", "com.android.settings.Settings$AirplaneModeSettings"));
            put("wifi", new ComponentName("com.android.settings", "com.android.wifisettings.Settings$WifiSettingsActivity"));
            put("mobile_network", new ComponentName(QoSConfigConstants.TAG_PHONE, "com.android.phone.MobileNetworkSettings"));
            put("extra_network_connection", new ComponentName("com.android.settings", "com.android.settings.Settings$ExtraNetworkConnectionActivity"));
            put("notifications", new ComponentName("com.android.systemui", "com.vivo.systemui.statusbar.notification.settings.StatusbarSettingActivity"));
            put("display_brightness", new ComponentName("com.android.settings", "com.android.settings.Settings$DisplaySettingsActivity"));
            put("theme", new ComponentName("com.android.settings", "com.android.settings.Settings$VivoThemeSettingsActivity"));
            put("dynamic_effect", new ComponentName("com.android.settings", "com.android.settings.Settings$DynamicEffectSettingsActivity"));
            put("sounds_vibration", new ComponentName("com.android.settings", "com.android.settings.Settings$SoundSettingsActivity"));
            put(SceneConstants.CameraModuleId.JOVI_ID, new ComponentName("com.android.settings", "com.android.settings.Settings$JoviSettingsActivity"));
            put("navigation", new ComponentName(VivoCustomDpmsImpl.SPEED_UP_PACKAGE_NAME, "com.vivo.upslide.navigation.settings.settings.NavigationSettingsActivity"));
            put("fingerpint_face_password", new ComponentName("com.android.settings", "com.android.settings.Settings$FingerpintAndFaceSettingsActivity"));
            put("game_cube", new ComponentName("com.vivo.gamecube", "com.vivo.gamecube.GameCubeMainActivity"));
            put("shortcuts_accessibility", new ComponentName("com.android.settings", "com.android.settings.Settings$ShortcutsAccessibilityActivity"));
            put("system_management", new ComponentName("com.android.settings", "com.android.settings.Settings$SystemManagementActivity"));
            put("security_privacy", new ComponentName("com.android.settings", "com.android.settings.Settings$SecurityAndPrivacySettingsActivity"));
            put("screen_time", new ComponentName("com.iqoo.secure", "com.iqoo.secure.timemanager.view.TimeManagerForSettingActivity"));
            put("storage", new ComponentName("com.android.settings", "com.android.settings.Settings$StorageSettingsActivity"));
            put("battery", new ComponentName("com.iqoo.powersaving", "com.iqoo.powersaving.PowerSavingManagerActivity"));
            put("application_permission", new ComponentName("com.android.settings", "com.android.settings.Settings$ApplicationPermissionActivity"));
            put("google", new ComponentName("com.google.android.gms", "com.google.android.gms.app.settings.GoogleSettingsLink"));
            put("account_sync", new ComponentName("com.android.settings", "com.android.settings.Settings$AccountDashboardActivity"));
        }
    };
    private VpnManager mVpnManager = null;
    private TetheringManager mTetheringManager = null;
    private IStatusBarService mStatusBarService = null;
    private IStorageManager iStorageManager = null;
    private StorageManager mStorageManager = null;
    private int mVgcCustomType = SystemProperties.getInt("ro.vgc.cust.id", 0);
    private String mVgcShortName = SystemProperties.get("ro.vgc.cust.name", CUSTOM_SHORT_NAME_DEFAULT);
    private int mRoCustomType = SystemProperties.getInt(VivoNetEvolveConstants.VIVO_SCT_GN, 0);
    private String mRoShortName = SystemProperties.get("ro.build.gn.custom", CUSTOM_SHORT_NAME_DEFAULT);
    private String mRoEmmShortName = SystemProperties.get("ro.build.gn.emm.custom", this.mRoShortName);
    private boolean mIsDoingUnmount = false;
    private String mCustomShortName = this.mRoShortName;
    private String mEmmShortName = SystemProperties.get("persist.emm.custom.shortname", this.mRoEmmShortName);
    private int mCustomType = SystemProperties.getInt("persist.emm.custom.type", this.mRoCustomType);
    private IBinder mStatusbarToken = new Binder();
    private RemoteCallbackList<IVivoPolicyManagerCallback> mCallbacks = new RemoteCallbackList<>();
    private RemoteCallbackList<IVivoCallStateCallback> mCallStateCallbacks = new RemoteCallbackList<>();
    private final String VIVO_CUSTOM_VERSION = SystemProperties.get("ro.build.version.bbk", "0");
    private String mEmmFromCota = null;
    private boolean needAutoStart = false;
    private boolean mIsBootCompleted = false;
    private boolean mIsDpmDefaultAppSet = false;
    private boolean mIsDpmPermissionOpSet = false;
    private final int UPDATE_DEFAULT_APP = 10;
    private final int UPDATE_DEFAULT_APP_FINISHED = 11;
    private final int UPDATE_PERMISSION_OP = 12;
    private final int UPDATE_PERMISSION_OP_FINISHED = 13;
    private final int UPDATE_FOR_USER_SWITCH_COMPLETED = 14;
    private boolean mIsOverseas = false;
    private String ENTRY_PROPERTIES = "";
    private boolean FEATURE_CMCC = false;
    private boolean FEATURE_UNICOM = false;
    private boolean FEATURE_CTCC = false;
    public List<String> mUninstallBlistPkgs = null;
    public List<String> mPersistentListPkgs = null;
    public List<String> mPermissionListPkgs = null;
    public List<String> mAutoStartPkgs = null;
    public List<String> mInstallWlistPkgs = null;
    public List<String> mInstallBlistPkgs = null;
    public List<String> mDisableListPkgs = null;
    public ComponentName mDeviceOwner = null;
    public ComponentName mDefaultBrowser = null;
    public ComponentName mDefaultLauncher = null;
    public List<String> mSystemSettings = null;
    public List<String> mGlobalSettings = null;
    public List<String> mSecureSettings = null;
    public List<String> mDisableComponents = null;
    public int mWifiPolicy = 0;
    public int mBluetoothPolicy = 0;
    public int mCameraPolicy = 0;
    public int mFactoryResetPolicy = 0;
    public int mUsbDebugPolicy = 0;
    public int mAddUserPolicy = 0;
    public int mLocationPolicy = 0;
    public int mQuickLaunchPolicy = 0;
    public int mMagazineLockPolicy = 0;
    private boolean mIsMultiAdmin = false;
    private boolean mIsPriorMultiAdmin = false;
    public List<String> mAntiFreezeListPkgs = null;
    private AbsVivoVgcManager mVivoVgcManager = null;
    private ArrayMap<Integer, ListStringPolicyItem> mDefaultPolicyMap = new ArrayMap<>();
    private final int INVALID_POLICY = -1;
    private final int SET_DEFAULT_TELECOM_PERMISSION_POLICY = 15;
    StorageEventListener mStorageListener = new StorageEventListener() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl.2
        /* JADX WARN: Type inference failed for: r2v6, types: [com.android.server.devicepolicy.VivoCustomDpmsImpl$2$1] */
        public void onStorageStateChanged(String path, String oldState, String newState) {
            VLog.i(VivoCustomDpmsImpl.VIVO_LOG_TAG, "Received storage state changed notification that " + path + " changed state from " + oldState + " to " + newState);
            VolumeInfo exVolume = VivoCustomDpmsImpl.this.getExternalVolume();
            if (exVolume == null) {
                VLog.w(VivoCustomDpmsImpl.VIVO_LOG_TAG, "onStorageStateChanged:formatSDCard failed because the ex sdcard is not exist ");
                return;
            }
            String sdPath = exVolume.path;
            if (sdPath != null && sdPath.equals(path) && "unmounted".equals(newState) && VivoCustomDpmsImpl.this.mIsDoingUnmount) {
                VivoCustomDpmsImpl.this.mIsDoingUnmount = false;
                new Thread() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl.2.1
                    @Override // java.lang.Thread, java.lang.Runnable
                    public void run() {
                        VolumeInfo exVolume2 = VivoCustomDpmsImpl.this.getExternalVolume();
                        if (exVolume2 == null) {
                            VLog.w(VivoCustomDpmsImpl.VIVO_LOG_TAG, "onStorageStateChanged:formatSDCard failed because the ex sdcard is not exist ");
                            return;
                        }
                        String sdId = exVolume2.id;
                        try {
                            VLog.d(VivoCustomDpmsImpl.VIVO_LOG_TAG, "formatInternalStorage sdId = " + sdId + ", format begin!");
                            VivoCustomDpmsImpl.this.iStorageManager.format(sdId);
                            VLog.d(VivoCustomDpmsImpl.VIVO_LOG_TAG, "formatInternalStorage sdId = " + sdId + ", format end!");
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                        try {
                            VLog.d(VivoCustomDpmsImpl.VIVO_LOG_TAG, "formatInternalStorage sdId = " + sdId + ", mount begin!");
                            VivoCustomDpmsImpl.this.iStorageManager.mount(sdId);
                            VLog.d(VivoCustomDpmsImpl.VIVO_LOG_TAG, "formatInternalStorage sdId = " + sdId + ", mount end!");
                        } catch (Exception e2) {
                            e2.printStackTrace();
                        }
                    }
                }.start();
            }
        }
    };
    final Handler mHandler = new AnonymousClass3();
    final BroadcastReceiver mVivoCustomMonitor = new BroadcastReceiver() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl.4
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            int userHandle = intent.getIntExtra("android.intent.extra.user_handle", 0);
            try {
                if ("android.intent.action.ACTION_PREFERRED_ACTIVITY_CHANGED".equals(action)) {
                    VLog.v(VivoCustomDpmsImpl.VIVO_LOG_TAG, "mVivoCustomMonitor ACTION_PREFERRED_ACTIVITY_CHANGED");
                    Message msg = new Message();
                    msg.what = 10;
                    msg.arg1 = userHandle;
                    if (!VivoCustomDpmsImpl.this.mHandler.hasMessages(10)) {
                        VivoCustomDpmsImpl.this.mHandler.sendMessageDelayed(msg, 3000L);
                    }
                }
            } catch (Exception e) {
                VLog.v(VivoCustomDpmsImpl.VIVO_LOG_TAG, "Exception in mVivoCustomMonitor");
                e.printStackTrace();
            }
        }
    };
    UserSwitchObserver mUserSwitchListener = new UserSwitchObserver() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl.5
        public void onUserSwitching(int newUserId, IRemoteCallback reply) {
        }

        public void onUserSwitchComplete(int newUserId) {
            VLog.d(VivoCustomDpmsImpl.VIVO_LOG_TAG, "onUserSwitchComplete, userid = " + newUserId);
            Message msg = new Message();
            msg.what = 14;
            msg.arg1 = newUserId;
            VivoCustomDpmsImpl.this.mHandler.sendMessage(msg);
        }
    };
    private int MIN_AVERAGE_POWER_THRESHOLD_MILLI_AMP = 10;
    private IAppOpsCallback mAppOpsCallback = new IAppOpsCallback.Stub() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl.9
        public void opChanged(int op, int uid, String packageName, String persistentDeviceId) {
            int userHandle = UserHandle.getUserId(uid);
            if (op == 23 || op == 24) {
                try {
                    List<String> appPermissionWlist = VivoCustomDpmsImpl.this.getAppPermissionWhiteListUncheckedLocked(null, userHandle);
                    if (appPermissionWlist != null && appPermissionWlist.contains(packageName)) {
                        VLog.v(VivoCustomDpmsImpl.VIVO_LOG_TAG, "mAppOpsCallback");
                        Message msg = new Message();
                        msg.what = 12;
                        msg.arg1 = userHandle;
                        if (!VivoCustomDpmsImpl.this.mHandler.hasMessages(12)) {
                            VivoCustomDpmsImpl.this.mHandler.sendMessageDelayed(msg, VivoNetEvolve.RETRY_INTERVAL_UNIT);
                        }
                    }
                } catch (Exception e) {
                    VLog.v(VivoCustomDpmsImpl.VIVO_LOG_TAG, "Exception in mVivoCustomMonitor");
                    e.printStackTrace();
                }
            }
        }
    };
    final BroadcastReceiver mVcodeReceiver = new BroadcastReceiver() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl.10
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            VLog.v(VivoCustomDpmsImpl.VIVO_LOG_TAG, "mVcodeReceiver");
            int userHandle = context.getUserId();
            VivoCustomDpmsImpl.this.handleExceptionInfo(userHandle);
        }
    };

    static {
        PHONE_POLID.add(1303);
        PHONE_POLID.add(1304);
        PHONE_POLID.add(1301);
        PHONE_POLID.add(1302);
        POLID_RESTRICTION_MAP = new ArrayMap<>();
        POLID_RESTRICTION_MAP.put(16, new RestrictionItem("no_config_wifi", EMM_PERMISSION_WLAN));
        POLID_RESTRICTION_MAP.put(17, new RestrictionItem("no_config_bluetooth", EMM_PERMISSION_BLUETOOTH));
        POLID_RESTRICTION_MAP.put(18, new RestrictionItem("no_bluetooth_sharing", EMM_PERMISSION_BLUETOOTH));
        POLID_RESTRICTION_MAP.put(10, new RestrictionItem("no_debugging_features", EMM_PERMISSION_USB));
        POLID_RESTRICTION_MAP.put(21, new RestrictionItem("no_physical_media", EMM_PERMISSION_EXTERNAL_STORAGE));
        POLID_RESTRICTION_MAP.put(22, new RestrictionItem("no_outgoing_beam", EMM_PERMISSION_NFC));
        POLID_RESTRICTION_MAP.put(101, new RestrictionItem("no_install_apps", EMM_PERMISSION_APP_PACKAGE));
        POLID_RESTRICTION_MAP.put(103, new RestrictionItem("no_uninstall_apps", EMM_PERMISSION_APP_PACKAGE));
        POLID_RESTRICTION_MAP.put(110, new RestrictionItem("no_install_unknown_sources", EMM_PERMISSION_APP_PACKAGE));
        POLID_RESTRICTION_MAP.put(112, new RestrictionItem("no_control_apps", EMM_PERMISSION_APP_PACKAGE));
        POLID_RESTRICTION_MAP.put(206, new RestrictionItem("no_config_vpn", EMM_PERMISSION_NET_VPN));
        POLID_RESTRICTION_MAP.put(207, new RestrictionItem("no_data_roaming", EMM_PERMISSION_NETWORK));
        POLID_RESTRICTION_MAP.put(208, new RestrictionItem("no_config_tethering", EMM_PERMISSION_NETWORK));
        POLID_RESTRICTION_MAP.put(209, new RestrictionItem("no_config_mobile_networks", EMM_PERMISSION_NETWORK));
        POLID_RESTRICTION_MAP.put(Integer.valueOf(HawkeyeDisplayEnhanceController.VIVO_COLOR_MODE_GAME_GAMUT_SRGB_D72), new RestrictionItem("no_safe_boot", EMM_PERMISSION_OPER_KEY_EVENT));
        POLID_RESTRICTION_MAP.put(Integer.valueOf(HawkeyeDisplayEnhanceController.VIVO_COLOR_MODE_GAME_GAMUT_SRGB_D65), new RestrictionItem("no_adjust_volume", EMM_PERMISSION_OPER_KEY_EVENT));
        POLID_RESTRICTION_MAP.put(315, new RestrictionItem("no_config_locale", EMM_PERMISSION_OPER_LOCALE));
        POLID_RESTRICTION_MAP.put(316, new RestrictionItem("no_modify_accounts", EMM_PERMISSION_OPER_ACCOUNT));
        POLID_RESTRICTION_MAP.put(317, new RestrictionItem("no_config_date_time", EMM_PERMISSION_OPER_DATA_TIME));
        POLID_RESTRICTION_MAP.put(Integer.valueOf(Sdr2HdrSwDisplayEnhanceController.VIVO_COLOR_MODE_VIDEO_LAYER_SDR2HDR), new RestrictionItem("no_factory_reset", EMM_PERMISSION_OPER_BACKUP_RESET));
        POLID_RESTRICTION_MAP.put(320, new RestrictionItem("no_fun", EMM_PERMISSION_OPERATION));
        POLID_RESTRICTION_MAP.put(321, new RestrictionItem("no_config_brightness", EMM_PERMISSION_OPER_DISPALY_BRIGHTNESS));
        POLID_RESTRICTION_MAP.put(322, new RestrictionItem("no_config_screen_timeout", EMM_PERMISSION_OPER_DISPALY_BRIGHTNESS));
        POLID_RESTRICTION_MAP.put(323, new RestrictionItem("no_set_wallpaper", EMM_PERMISSION_OPERATION));
        POLID_RESTRICTION_MAP.put(5, new RestrictionItem("no_bluetooth", EMM_PERMISSION_BLUETOOTH));
        POLID_RESTRICTION_MAP.put(19, new RestrictionItem("no_config_location", EMM_PERMISSION_LOCATION));
        POLID_RESTRICTION_MAP.put(407, new RestrictionItem("no_airplane_mode", EMM_PERMISSION_TELECOM));
        POLID_RESTRICTION_MAP.put(701, new RestrictionItem("no_add_user", EMM_PERMISSION_USER));
        POLID_RESTRICTION_MAP.put(702, new RestrictionItem("no_remove_user", EMM_PERMISSION_USER));
        POLID_RESTRICTION_MAP.put(703, new RestrictionItem("no_user_switch", EMM_PERMISSION_USER));
        POLID_RESTRICTION_MAP.put(335, new RestrictionItem("no_network_reset", EMM_PERMISSION_OPERATION));
        POLID_PERMISSION_MAP = new ArrayMap<>();
        POLID_PERMISSION_MAP.put(3, EMM_PERMISSION_WLAN);
        POLID_PERMISSION_MAP.put(2, EMM_PERMISSION_WLAN);
        POLID_PERMISSION_MAP.put(4, EMM_PERMISSION_WLAN);
        POLID_PERMISSION_MAP.put(1001, EMM_PERMISSION_WLAN);
        POLID_PERMISSION_MAP.put(1002, EMM_PERMISSION_WLAN);
        POLID_PERMISSION_MAP.put(1003, EMM_PERMISSION_WLAN);
        POLID_PERMISSION_MAP.put(1004, EMM_PERMISSION_WLAN);
        POLID_PERMISSION_MAP.put(7, EMM_PERMISSION_BLUETOOTH);
        POLID_PERMISSION_MAP.put(6, EMM_PERMISSION_BLUETOOTH);
        POLID_PERMISSION_MAP.put(1005, EMM_PERMISSION_BLUETOOTH);
        POLID_PERMISSION_MAP.put(1006, EMM_PERMISSION_BLUETOOTH);
        POLID_PERMISSION_MAP.put(15, EMM_PERMISSION_MICROPHONE);
        POLID_PERMISSION_MAP.put(13, EMM_PERMISSION_SPEAKER);
        POLID_PERMISSION_MAP.put(14, EMM_PERMISSION_CAMERA);
        POLID_PERMISSION_MAP.put(401, EMM_PERMISSION_TELE_CALL);
        POLID_PERMISSION_MAP.put(403, EMM_PERMISSION_TELE_MMS);
        POLID_PERMISSION_MAP.put(405, EMM_PERMISSION_TELE_MMS);
        POLID_PERMISSION_MAP.put(406, EMM_PERMISSION_TELECOM);
        POLID_PERMISSION_MAP.put(402, EMM_PERMISSION_TELE_CALL);
        POLID_PERMISSION_MAP.put(404, EMM_PERMISSION_TELE_MMS);
        POLID_PERMISSION_MAP.put(1301, EMM_PERMISSION_TELE_CALL);
        POLID_PERMISSION_MAP.put(1302, EMM_PERMISSION_TELE_CALL);
        POLID_PERMISSION_MAP.put(1303, EMM_PERMISSION_TELE_MMS);
        POLID_PERMISSION_MAP.put(1304, EMM_PERMISSION_TELE_MMS);
        POLID_PERMISSION_MAP.put(408, EMM_PERMISSION_TELE_CALL);
        POLID_PERMISSION_MAP.put(409, EMM_PERMISSION_TELE_CALL);
        POLID_PERMISSION_MAP.put(410, EMM_PERMISSION_TELE_MMS);
        POLID_PERMISSION_MAP.put(411, EMM_PERMISSION_TELE_MMS);
        POLID_PERMISSION_MAP.put(412, EMM_PERMISSION_TELE_MMS);
        POLID_PERMISSION_MAP.put(413, EMM_PERMISSION_TELE_MMS);
        POLID_PERMISSION_MAP.put(414, EMM_PERMISSION_TELECOM);
        POLID_PERMISSION_MAP.put(324, EMM_PERMISSION_TELE_CALL);
        POLID_PERMISSION_MAP.put(415, EMM_PERMISSION_TELE_CALL);
        POLID_PERMISSION_MAP.put(416, EMM_PERMISSION_TELE_CALL);
        POLID_PERMISSION_MAP.put(417, EMM_PERMISSION_TELE_MMS);
        POLID_PERMISSION_MAP.put(102, EMM_PERMISSION_APP_PACKAGE);
        POLID_PERMISSION_MAP.put(104, EMM_PERMISSION_APP_PACKAGE);
        POLID_PERMISSION_MAP.put(105, EMM_PERMISSION_APP_PACKAGE);
        POLID_PERMISSION_MAP.put(106, EMM_PERMISSION_APP_RUNNING);
        POLID_PERMISSION_MAP.put(107, EMM_PERMISSION_APP_PERMISSION);
        POLID_PERMISSION_MAP.put(108, EMM_PERMISSION_APP_PERMISSION);
        POLID_PERMISSION_MAP.put(1101, EMM_PERMISSION_APP_PACKAGE);
        POLID_PERMISSION_MAP.put(1102, EMM_PERMISSION_APP_PACKAGE);
        POLID_PERMISSION_MAP.put(1103, EMM_PERMISSION_APP_PACKAGE);
        POLID_PERMISSION_MAP.put(1104, EMM_PERMISSION_APP_PACKAGE);
        POLID_PERMISSION_MAP.put(1508, EMM_PERMISSION_APP_PACKAGE);
        POLID_PERMISSION_MAP.put(1504, EMM_PERMISSION_APP_PACKAGE);
        POLID_PERMISSION_MAP.put(201, EMM_PERMISSION_NET_APN);
        POLID_PERMISSION_MAP.put(202, EMM_PERMISSION_NETWORK);
        POLID_PERMISSION_MAP.put(Integer.valueOf(LcmProperty.DEFAULT_RGBGAIN_RATIOBLUE), EMM_PERMISSION_NET_ADDRESS);
        POLID_PERMISSION_MAP.put(204, EMM_PERMISSION_NET_ADDRESS);
        POLID_PERMISSION_MAP.put(1201, EMM_PERMISSION_NET_ADDRESS);
        POLID_PERMISSION_MAP.put(1202, EMM_PERMISSION_NET_ADDRESS);
        POLID_PERMISSION_MAP.put(1203, EMM_PERMISSION_NET_ADDRESS);
        POLID_PERMISSION_MAP.put(1204, EMM_PERMISSION_NET_ADDRESS);
        POLID_PERMISSION_MAP.put(210, EMM_PERMISSION_NETWORK);
        POLID_PERMISSION_MAP.put(24, EMM_PERMISSION_WLAN);
        POLID_PERMISSION_MAP.put(25, EMM_PERMISSION_WLAN);
        POLID_PERMISSION_MAP.put(1512, EMM_PERMISSION_NET_APN);
        POLID_PERMISSION_MAP.put(Integer.valueOf(VivoAudioServiceImpl.MSG.MSG_ON_VAPC_PROCESS_BTDEVICECHANGE_EVENT), EMM_PERMISSION_OPER_INPUT);
        POLID_PERMISSION_MAP.put(307, EMM_PERMISSION_OPER_BACKUP_RESET);
        POLID_PERMISSION_MAP.put(309, EMM_PERMISSION_OPERATION);
        POLID_PERMISSION_MAP.put(311, EMM_PERMISSION_OPER_HARD_RESET);
        POLID_PERMISSION_MAP.put(327, EMM_PERMISSION_UPGRADE);
        POLID_PERMISSION_MAP.put(326, EMM_PERMISSION_OPERATION);
        POLID_PERMISSION_MAP.put(601, EMM_PERMISSION_ADMIN_OWNER);
        POLID_PERMISSION_MAP.put(602, EMM_PERMISSION_ADMIN_OWNER);
        POLID_PERMISSION_MAP.put(502, EMM_PERMISSION_SEC_LOCK_PASSWORD);
        POLID_PERMISSION_MAP.put(330, EMM_PERMISSION_OPERATION);
        POLID_PERMISSION_MAP.put(331, EMM_PERMISSION_OPERATION);
        POLID_PERMISSION_MAP.put(332, EMM_PERMISSION_OPERATION);
        POLID_PERMISSION_MAP.put(333, EMM_PERMISSION_OPERATION);
        POLID_PERMISSION_MAP.put(334, EMM_PERMISSION_OPERATION);
        POLID_PERMISSION_MAP.put(336, EMM_PERMISSION_OPERATION);
        POLID_PERMISSION_MAP.put(337, EMM_PERMISSION_OPERATION);
        POLID_PERMISSION_MAP.put(338, EMM_PERMISSION_OPERATION);
        POLID_PERMISSION_MAP.put(339, EMM_PERMISSION_OPER_KEY_EVENT);
        POLID_PERMISSION_MAP.put(341, EMM_PERMISSION_OPERATION);
        POLID_PERMISSION_MAP.put(26, EMM_PERMISSION_BLUETOOTH);
        POLID_PERMISSION_MAP.put(603, EMM_PERMISSION_ADMIN_OWNER);
        POLID_PERMISSION_MAP.put(1205, EMM_PERMISSION_NET_ADDRESS);
        POLID_PERMISSION_MAP.put(420, EMM_PERMISSION_TELECOM);
        POLID_PERMISSION_MAP.put(421, EMM_PERMISSION_TELECOM);
        POLID_PERMISSION_MAP.put(901, EMM_PERMISSION_TELE_MMS);
        POLID_PERMISSION_MAP.put(423, EMM_PERMISSION_TELE_MMS);
        POLID_PERMISSION_MAP.put(Integer.valueOf(VIVO_RESTRICTION_POLICY_TELECOM_5G_SMS), EMM_PERMISSION_TELE_MMS);
        DEFAULT_POLICY_MAP = new ArrayMap<>();
        DEFAULT_POLICY_MAP.put(1, "enterprise_wlan_policy");
        DEFAULT_POLICY_MAP.put(2, "enterprise_wlan_bw_policy");
        DEFAULT_POLICY_MAP.put(3, "enterprise_wlan_ap_policy");
        DEFAULT_POLICY_MAP.put(4, "enterprise_wlan_ap_bw_policy");
        DEFAULT_POLICY_MAP.put(6, "enterprise_bluetooth_bw_policy");
        DEFAULT_POLICY_MAP.put(7, "enterprise_bluetooth_ap_policy");
        DEFAULT_POLICY_MAP.put(9, "enterprise_usb_transfer_policy");
        DEFAULT_POLICY_MAP.put(11, "enterprise_usb_ap_policy");
        DEFAULT_POLICY_MAP.put(12, "enterprise_usb_otg_policy");
        DEFAULT_POLICY_MAP.put(14, "enterprise_flashlight_policy");
        DEFAULT_POLICY_MAP.put(15, "enterprise_mic_policy");
        DEFAULT_POLICY_MAP.put(24, "enterprise_peripheral_wlan_direct_policy");
        DEFAULT_POLICY_MAP.put(25, "enterprise_peripheral_wlan_scan_always_policy");
        DEFAULT_POLICY_MAP.put(26, "enterprise_bluetooth_transfer_policy");
        DEFAULT_POLICY_MAP.put(102, "enterprise_app_install_bw_policy");
        DEFAULT_POLICY_MAP.put(104, "enterprise_app_uninstall_bw_policy");
        DEFAULT_POLICY_MAP.put(105, "enterprise_app_trusted_source_policy");
        DEFAULT_POLICY_MAP.put(107, "enterprise_app_metered_data_bw_policy");
        DEFAULT_POLICY_MAP.put(108, "enterprise_app_wlan_data_bw_policy");
        DEFAULT_POLICY_MAP.put(201, "enterprise_network_apn_policy");
        DEFAULT_POLICY_MAP.put(202, "enterprise_network_mobile_data_policy");
        DEFAULT_POLICY_MAP.put(Integer.valueOf(LcmProperty.DEFAULT_RGBGAIN_RATIOBLUE), "enterprise_network_domain_bw_policy");
        DEFAULT_POLICY_MAP.put(204, "enterprise_network_ip_addr_bw_policy");
        DEFAULT_POLICY_MAP.put(210, "enterprise_network_mobile_data_slot_policy");
        DEFAULT_POLICY_MAP.put(Integer.valueOf(VivoAudioServiceImpl.MSG.MSG_ON_VAPC_PROCESS_BTDEVICECHANGE_EVENT), "enterprise_operation_clipboard_policy");
        DEFAULT_POLICY_MAP.put(307, "enterprise_operation_backup_policy");
        DEFAULT_POLICY_MAP.put(309, "enterprise_operation_power_saving_policy");
        DEFAULT_POLICY_MAP.put(311, "enterprise_operation_hard_factory_policy");
        DEFAULT_POLICY_MAP.put(324, "enterprise_operation_call_record_policy");
        DEFAULT_POLICY_MAP.put(325, "enterprise_operation_mock_location_policy");
        DEFAULT_POLICY_MAP.put(326, "enterprise_operation_app_notification_policy");
        DEFAULT_POLICY_MAP.put(327, "enterprise_operation_sys_upgrade_policy");
        DEFAULT_POLICY_MAP.put(330, "enterprise_sleep_mode_policy");
        DEFAULT_POLICY_MAP.put(331, "enterprise_flow_save_mode_policy");
        DEFAULT_POLICY_MAP.put(332, "enterprise_wlan_auto_update_policy");
        DEFAULT_POLICY_MAP.put(333, "enterprise_holiday_wallpaper_policy");
        DEFAULT_POLICY_MAP.put(334, "enterprise_wlan_proxy_policy");
        DEFAULT_POLICY_MAP.put(336, "enterprise_reset_setting_policy");
        DEFAULT_POLICY_MAP.put(337, "enterprise_app_security_policy");
        DEFAULT_POLICY_MAP.put(338, "enterprise_file_transfer_policy");
        DEFAULT_POLICY_MAP.put(339, "enterprise_power_key_policy");
        DEFAULT_POLICY_MAP.put(341, "enterprise_quick_launch_policy");
        DEFAULT_POLICY_MAP.put(402, "enterprise_phone_call_bw_policy");
        DEFAULT_POLICY_MAP.put(404, "enterprise_phone_sms_bw_policy");
        DEFAULT_POLICY_MAP.put(406, "enterprise_phone_sim_slot_policy");
        DEFAULT_POLICY_MAP.put(401, "enterprise_phone_call_policy");
        DEFAULT_POLICY_MAP.put(408, "enterprise_phone_call1_policy");
        DEFAULT_POLICY_MAP.put(409, "enterprise_phone_call2_policy");
        DEFAULT_POLICY_MAP.put(403, "enterprise_phone_sms_policy");
        DEFAULT_POLICY_MAP.put(410, "enterprise_phone_sms1_policy");
        DEFAULT_POLICY_MAP.put(411, "enterprise_phone_sms2_policy");
        DEFAULT_POLICY_MAP.put(405, "enterprise_phone_mms_policy");
        DEFAULT_POLICY_MAP.put(412, "enterprise_phone_mms1_policy");
        DEFAULT_POLICY_MAP.put(413, "enterprise_phone_mms2_policy");
        DEFAULT_POLICY_MAP.put(414, "enterprise_phone_mask_policy");
        DEFAULT_POLICY_MAP.put(415, "enterprise_phone_multi_call_policy");
        DEFAULT_POLICY_MAP.put(416, "enterprise_call_forwarding_policy");
        DEFAULT_POLICY_MAP.put(417, "enterprise_phone_network_sms_policy");
        DEFAULT_POLICY_MAP.put(420, "enterprise_modify_contact_policy");
        DEFAULT_POLICY_MAP.put(421, "enterprise_modify_contact_sim_policy");
        DEFAULT_POLICY_MAP.put(502, "enterprise_security_forgot_password_policy");
        DEFAULT_POLICY_MAP.put(601, "enterprise_admin_device_owner_policy");
        DEFAULT_POLICY_MAP.put(602, "enterprise_admin_profile_owner_policy");
        DEFAULT_POLICY_MAP.put(901, "enterprise_send_mms_policy");
        DEFAULT_POLICY_MAP.put(1001, "enterprise_wlan_black_list");
        DEFAULT_POLICY_MAP.put(1002, "enterprise_wlan_white_list");
        DEFAULT_POLICY_MAP.put(1003, "enterprise_wlan_ap_black_list");
        DEFAULT_POLICY_MAP.put(1004, "enterprise_wlan_ap_white_list");
        DEFAULT_POLICY_MAP.put(1005, "enterprise_bluetooth_black_list");
        DEFAULT_POLICY_MAP.put(1006, "enterprise_bluetooth_white_list");
        DEFAULT_POLICY_MAP.put(1101, "enterprise_app_install_black_list");
        DEFAULT_POLICY_MAP.put(1102, "enterprise_app_install_white_list");
        DEFAULT_POLICY_MAP.put(1103, "enterprise_app_uninstall_black_list");
        DEFAULT_POLICY_MAP.put(1106, "enterprise_app_metered_data_black_list");
        DEFAULT_POLICY_MAP.put(1107, "enterprise_app_metered_data_white_list");
        DEFAULT_POLICY_MAP.put(1110, "enterprise_app_metered_data_white_list_two");
        DEFAULT_POLICY_MAP.put(1108, "enterprise_app_wlan_data_black_list");
        DEFAULT_POLICY_MAP.put(1109, "enterprise_app_wlan_data_white_list");
        DEFAULT_POLICY_MAP.put(1111, "enterprise_app_wlan_data_white_list_two");
        DEFAULT_POLICY_MAP.put(1201, "enterprise_network_domain_black_list");
        DEFAULT_POLICY_MAP.put(1202, "enterprise_network_domain_white_list");
        DEFAULT_POLICY_MAP.put(1203, "enterprise_network_ip_addr_black_list");
        DEFAULT_POLICY_MAP.put(1204, "enterprise_network_ip_addr_white_list");
        DEFAULT_POLICY_MAP.put(1301, "enterprise_phone_call_black_list");
        DEFAULT_POLICY_MAP.put(1302, "enterprise_phone_call_white_list");
        DEFAULT_POLICY_MAP.put(1303, "enterprise_phone_sms_black_list");
        DEFAULT_POLICY_MAP.put(1304, "enterprise_phone_sms_white_list");
        DEFAULT_POLICY_MAP.put(Integer.valueOf(VivoSplitScreenManagerService.VIVO_RESTRICTION_LIST_APP_DISABLED_APP), "enterprise_app_disabled_app_list");
        DEFAULT_POLICY_MAP.put(1502, "enterprise_app_disallowed_launch_list");
        DEFAULT_POLICY_MAP.put(1503, "enterprise_app_persistent_app_list");
        DEFAULT_POLICY_MAP.put(1504, "enterprise_app_disabled_clear_data_list");
        DEFAULT_POLICY_MAP.put(1508, "enterprise_app_trusted_source_list");
        DEFAULT_POLICY_MAP.put(1509, "enterprise_app_permission_white_list");
        DEFAULT_POLICY_MAP.put(1510, "enterprise_app_alarm_white_list");
        DEFAULT_POLICY_MAP.put(418, "enterprise_telecom_permission_bw_policy");
        DEFAULT_POLICY_MAP.put(1306, "enterprise_telecom_permission_white_list");
    }

    static class VivoPolicyData {
        int mUserHandle;
        final ArrayMap<ComponentName, VivoActiveAdmin> mVivoAdminMap = new ArrayMap<>();
        final ArrayList<VivoActiveAdmin> mVivoAdminList = new ArrayList<>();
        final ArrayMap<String, VivoEmmInfo> mEmmInfoMap = new ArrayMap<>();
        List<String> mEmmBlackList = new ArrayList();
        List<String> mEmmDisabledList = new ArrayList();
        List<String> mPowerExceptionInfolist = new ArrayList();
        List<String> mAlarmExceptionInfolist = new ArrayList();
        List<String> mLocationExceptionInfolist = new ArrayList();
        List<String> mCrashExceptionInfolist = new ArrayList();
        List<String> mWakeLockExceptionInfolist = new ArrayList();
        long mPasswordToken = 0;

        public VivoPolicyData(int userHandle) {
            this.mUserHandle = userHandle;
        }
    }

    static class VivoActiveAdmin {
        private static final ArrayMap<String, Integer> INT_POLICY_MAP = new ArrayMap<>();
        private static final ArrayMap<String, Integer> LISTSTRING_POLICY_MAP;
        private static final String TAG_DEFAULT_APP_SET_POLICY = "default-app-set-policy";
        private static final String TAG_LIST_ITEM = "item";
        private static final String TAG_MODIFY = "modify";
        private static final String TAG_OPERATION_AI_KEY_POLICY = "operation-ai-key-policy";
        private static final String TAG_OPERATION_VOLUME_LONGPRESS_POLICY = "operation-volume-longpress-policy";
        private static final String TAG_POLICIES = "policies";
        VivoAdminInfo mInfo;
        final int DEF_POLICY = 0;
        final ArrayMap<Integer, VivoDefaultAppInfo> mDefaultAppInfoMap = new ArrayMap<>();
        ArrayMap<Integer, IntPolicyItem> mVivoIntPolicyMap = new ArrayMap<>();
        ArrayMap<Integer, ListStringPolicyItem> mVivoListPolicyMap = new ArrayMap<>();
        String operationAiKeyPolicy = null;
        String operationVolumeLongPressPolicy = null;

        static {
            INT_POLICY_MAP.put("wlan-policy", 1);
            INT_POLICY_MAP.put("wlan-bw-policy", 2);
            INT_POLICY_MAP.put("wlan-ap-policy", 3);
            INT_POLICY_MAP.put("wlan-ap-bw-policy", 4);
            INT_POLICY_MAP.put("bluetooth-policy", 5);
            INT_POLICY_MAP.put("bluetooth-bw-policy", 6);
            INT_POLICY_MAP.put("bluetooth-ap-policy", 7);
            INT_POLICY_MAP.put("usb-transfer-policy", 9);
            INT_POLICY_MAP.put("usb-otg-policy", 12);
            INT_POLICY_MAP.put("usb-ap-policy", 11);
            INT_POLICY_MAP.put("speaker-policy", 13);
            INT_POLICY_MAP.put("flashlight-policy", 14);
            INT_POLICY_MAP.put("mic-policy", 15);
            INT_POLICY_MAP.put("location-policy", 19);
            INT_POLICY_MAP.put("nfc-all-policy", 23);
            INT_POLICY_MAP.put("phone-call-policy", 401);
            INT_POLICY_MAP.put("phone-call-bw-policy", 402);
            INT_POLICY_MAP.put("phone-sms-policy", 403);
            INT_POLICY_MAP.put("phone-sms-bw-policy", 404);
            INT_POLICY_MAP.put("phone-mms-policy", 405);
            INT_POLICY_MAP.put("phone-sim-slot-policy", 406);
            INT_POLICY_MAP.put("phone-multi-call-policy", 415);
            INT_POLICY_MAP.put("app-install-bw-policy", 102);
            INT_POLICY_MAP.put("app-uninstall-bw-policy", 104);
            INT_POLICY_MAP.put("app-trusted-source-policy", 105);
            INT_POLICY_MAP.put("app-disallowed-launch-policy", 106);
            INT_POLICY_MAP.put("app-metered-data-bw-policy", 107);
            INT_POLICY_MAP.put("app-wlan-data-bw-policy", 108);
            INT_POLICY_MAP.put("network-apn-policy", 201);
            INT_POLICY_MAP.put("network-mobile-data-policy", 202);
            INT_POLICY_MAP.put("newwork-mobile-data-slot-policy", 210);
            INT_POLICY_MAP.put("newwork-domain-bw-policy", Integer.valueOf(LcmProperty.DEFAULT_RGBGAIN_RATIOBLUE));
            INT_POLICY_MAP.put("newwork-ip-addr-bw-policy", 204);
            INT_POLICY_MAP.put("operation-home-key-policy", Integer.valueOf(VivoAudioServiceImpl.MSG.MSG_ON_VAPC_STARTBTSCO_EVENT));
            INT_POLICY_MAP.put("operation-menu-key-policy", Integer.valueOf(VivoAudioServiceImpl.MSG.MSG_ON_VAPC_SETSPEAKERPHONE_EVENT));
            INT_POLICY_MAP.put("operation-back-key-policy", Integer.valueOf(VivoAudioServiceImpl.MSG.MSG_ON_VAPC_STOPBTSCO_EVENT));
            INT_POLICY_MAP.put("operation-recent-task-key-policy", 304);
            INT_POLICY_MAP.put("operation-power-panel-key-policy", 310);
            INT_POLICY_MAP.put("operation-status-bar-policy", Integer.valueOf(VivoAudioServiceImpl.MSG.MSG_ON_VAPC_TWS_RINGTONE_EVENT));
            INT_POLICY_MAP.put("operation-clipboard-policy", Integer.valueOf(VivoAudioServiceImpl.MSG.MSG_ON_VAPC_PROCESS_BTDEVICECHANGE_EVENT));
            INT_POLICY_MAP.put("operation-backup-policy", 307);
            INT_POLICY_MAP.put("operation-power-saving-policy", 309);
            INT_POLICY_MAP.put("operation-hard-factory-policy", 311);
            INT_POLICY_MAP.put("operation-status-bar-all-policy", 7000);
            INT_POLICY_MAP.put("operation-status-bar2-all-policy", 7001);
            INT_POLICY_MAP.put("admin-device-owner-policy", 601);
            INT_POLICY_MAP.put("admin-profile-owner-policy", 602);
            INT_POLICY_MAP.put("security-forgot-password-policy", 502);
            INT_POLICY_MAP.put("phone-call1-policy", 408);
            INT_POLICY_MAP.put("phone-call2-policy", 409);
            INT_POLICY_MAP.put("phone-sms1-policy", 410);
            INT_POLICY_MAP.put("phone-sms2-policy", 411);
            INT_POLICY_MAP.put("phone-mms1-policy", 412);
            INT_POLICY_MAP.put("phone-mms2-policy", 413);
            INT_POLICY_MAP.put("phone-mask-policy", 414);
            INT_POLICY_MAP.put("operation-call-record-policy", 324);
            INT_POLICY_MAP.put("call-forwarding-policy", 416);
            INT_POLICY_MAP.put("phone-network-sms-policy", 417);
            INT_POLICY_MAP.put("telecom-pin-lock-policy", 419);
            INT_POLICY_MAP.put("operation-mock-location-policy", 325);
            INT_POLICY_MAP.put("peripheral-wlan-direct-policy", 24);
            INT_POLICY_MAP.put("peripheral-wlan-scan-always-policy", 25);
            INT_POLICY_MAP.put("operation-sys-upgrade-policy", 327);
            INT_POLICY_MAP.put("telecom-mask-permission-bw-policy", 418);
            INT_POLICY_MAP.put("operation-app-notification-policy", 326);
            INT_POLICY_MAP.put("airplane-policy", 407);
            INT_POLICY_MAP.put("call-in-count-policy", 3404);
            INT_POLICY_MAP.put("call-out-count-policy", 3405);
            INT_POLICY_MAP.put("sms-in-policy", 3406);
            INT_POLICY_MAP.put("sms-out-policy", 3407);
            INT_POLICY_MAP.put("wlan-config-policy", 16);
            INT_POLICY_MAP.put("bluetooth-config-policy", 17);
            INT_POLICY_MAP.put("bluetooth-share-policy", 18);
            INT_POLICY_MAP.put("usb-debug-policy", 10);
            INT_POLICY_MAP.put("camera-policy", 20);
            INT_POLICY_MAP.put("sdcard-policy", 21);
            INT_POLICY_MAP.put("nfc-policy", 22);
            INT_POLICY_MAP.put("app-install-policy", 101);
            INT_POLICY_MAP.put("app-uninstall-policy", 103);
            INT_POLICY_MAP.put("app-unknown-source-policy", 110);
            INT_POLICY_MAP.put("app-control-policy", 112);
            INT_POLICY_MAP.put("network-vpn-policy", 206);
            INT_POLICY_MAP.put("network-data-roaming-policy", 207);
            INT_POLICY_MAP.put("newwork-tethering-policy", 208);
            INT_POLICY_MAP.put("newwork-config-policy", 209);
            INT_POLICY_MAP.put("safe-mode-policy", Integer.valueOf(HawkeyeDisplayEnhanceController.VIVO_COLOR_MODE_GAME_GAMUT_SRGB_D72));
            INT_POLICY_MAP.put("volume-policy", Integer.valueOf(HawkeyeDisplayEnhanceController.VIVO_COLOR_MODE_GAME_GAMUT_SRGB_D65));
            INT_POLICY_MAP.put("locale-policy", 315);
            INT_POLICY_MAP.put("account-policy", 316);
            INT_POLICY_MAP.put("data-time-policy", 317);
            INT_POLICY_MAP.put("factory-reset-policy", Integer.valueOf(Sdr2HdrSwDisplayEnhanceController.VIVO_COLOR_MODE_VIDEO_LAYER_SDR2HDR));
            INT_POLICY_MAP.put("fun-game-policy", 320);
            INT_POLICY_MAP.put("brightness-policy", 321);
            INT_POLICY_MAP.put("screen-timeout-policy", 322);
            INT_POLICY_MAP.put("wallpaper-config-policy", 323);
            INT_POLICY_MAP.put("user-add-policy", 701);
            INT_POLICY_MAP.put("user-remove-policy", 702);
            INT_POLICY_MAP.put("user-switch-policy", 703);
            INT_POLICY_MAP.put("sleep-mode-policy", 330);
            INT_POLICY_MAP.put("flow-save-mode-policy", 331);
            INT_POLICY_MAP.put("wlan-auto-update-policy", 332);
            INT_POLICY_MAP.put("holiday-wallpaper-policy", 333);
            INT_POLICY_MAP.put("wlan-proxy-policy", 334);
            INT_POLICY_MAP.put("reset-setting-policy", 336);
            INT_POLICY_MAP.put("app-security-policy", 337);
            INT_POLICY_MAP.put("file-transfer-policy", 338);
            INT_POLICY_MAP.put("power-key-policy", 339);
            INT_POLICY_MAP.put("quick-launch-policy", 341);
            INT_POLICY_MAP.put("bluetooth-transfer-policy", 26);
            INT_POLICY_MAP.put("google-admin-policy", 603);
            INT_POLICY_MAP.put("reset-network-policy", 335);
            INT_POLICY_MAP.put("modify-contact-policy", 420);
            INT_POLICY_MAP.put("modify-contact-sim-policy", 421);
            INT_POLICY_MAP.put("send-mms-policy", 901);
            INT_POLICY_MAP.put("telecom-free-sms-policy", 423);
            INT_POLICY_MAP.put("telecom-5g-sms-policy", Integer.valueOf(VivoCustomDpmsImpl.VIVO_RESTRICTION_POLICY_TELECOM_5G_SMS));
            LISTSTRING_POLICY_MAP = new ArrayMap<>();
            LISTSTRING_POLICY_MAP.put("wlan-b-list", 1001);
            LISTSTRING_POLICY_MAP.put("wlan-w-list", 1002);
            LISTSTRING_POLICY_MAP.put("wlan-ap-b-list", 1003);
            LISTSTRING_POLICY_MAP.put("wlan-ap-w-list", 1004);
            LISTSTRING_POLICY_MAP.put("bluetooth-b-list", 1005);
            LISTSTRING_POLICY_MAP.put("bluetooth-w-list", 1006);
            LISTSTRING_POLICY_MAP.put("phone-call-b-list", 1301);
            LISTSTRING_POLICY_MAP.put("phone-call-w-list", 1302);
            LISTSTRING_POLICY_MAP.put("phone-sms-b-list", 1303);
            LISTSTRING_POLICY_MAP.put("phone-sms-w-list", 1304);
            LISTSTRING_POLICY_MAP.put("app-install-b-list", 1101);
            LISTSTRING_POLICY_MAP.put("app-install-w-list", 1102);
            LISTSTRING_POLICY_MAP.put("app-uninstall-b-list", 1103);
            LISTSTRING_POLICY_MAP.put("app-uninstall-w-list", 1104);
            LISTSTRING_POLICY_MAP.put("app-trusted-source-list", 1508);
            LISTSTRING_POLICY_MAP.put("app-disallowed-launch-list", 1502);
            LISTSTRING_POLICY_MAP.put("app-disabled-app-list", Integer.valueOf(VivoSplitScreenManagerService.VIVO_RESTRICTION_LIST_APP_DISABLED_APP));
            LISTSTRING_POLICY_MAP.put("app-persistent-app-list", 1503);
            LISTSTRING_POLICY_MAP.put("app-disabled-clear-data-list", 1504);
            LISTSTRING_POLICY_MAP.put("app-metered-data-b-list", 1106);
            LISTSTRING_POLICY_MAP.put("app-metered-data-w-list", 1107);
            LISTSTRING_POLICY_MAP.put("app-wlan-data-b-list", 1108);
            LISTSTRING_POLICY_MAP.put("app-wlan-data-w-list", 1109);
            LISTSTRING_POLICY_MAP.put("network-domain-b-list", 1201);
            LISTSTRING_POLICY_MAP.put("network-domain-w-list", 1202);
            LISTSTRING_POLICY_MAP.put("network-ip-addr-b-list", 1203);
            LISTSTRING_POLICY_MAP.put("network-ip-addr-w-list", 1204);
            LISTSTRING_POLICY_MAP.put("app-permission-w-list", 1509);
            LISTSTRING_POLICY_MAP.put("app-alarm-w-list", 1510);
            LISTSTRING_POLICY_MAP.put("app-component-disabled-list", 3020);
            LISTSTRING_POLICY_MAP.put("admin-accessibility-list", 3308);
            LISTSTRING_POLICY_MAP.put("app-notification-list", 1511);
            LISTSTRING_POLICY_MAP.put("network-vpn-list", 3101);
            LISTSTRING_POLICY_MAP.put("phone-mask-permission-b-list", 1305);
            LISTSTRING_POLICY_MAP.put("phone-mask-permission-w-list", 1306);
            LISTSTRING_POLICY_MAP.put("settings-menu-list", 3215);
            LISTSTRING_POLICY_MAP.put("apn-disable-recovery-list", 1512);
            LISTSTRING_POLICY_MAP.put("app-metered-data-w-list-two", 1110);
            LISTSTRING_POLICY_MAP.put("app-wlan-data-w-list-two", 1111);
            LISTSTRING_POLICY_MAP.put("network-domainip-bw-list-except", 1205);
        }

        static class VivoDefaultAppInfo {
            ComponentName componentName;
            boolean disableModify;

            VivoDefaultAppInfo(ComponentName name, boolean disable) {
                this.componentName = null;
                this.disableModify = true;
                this.componentName = name;
                this.disableModify = disable;
            }
        }

        VivoActiveAdmin(VivoAdminInfo info) {
            this.mInfo = info;
        }

        int getUid() {
            return this.mInfo.getActivityInfo().applicationInfo.uid;
        }

        public UserHandle getUserHandle() {
            return UserHandle.of(UserHandle.getUserId(this.mInfo.getActivityInfo().applicationInfo.uid));
        }

        void writeListToXml(XmlSerializer out, String tag, List<String> list) throws IllegalStateException, IOException, IllegalArgumentException {
            if (list == null || list.isEmpty()) {
                return;
            }
            out.startTag(null, tag);
            for (String s : list) {
                if (s != null) {
                    out.startTag(null, TAG_LIST_ITEM);
                    out.attribute(null, "value", s);
                    out.endTag(null, TAG_LIST_ITEM);
                }
            }
            out.endTag(null, tag);
        }

        List<String> readListFromXml(XmlPullParser parser) throws XmlPullParserException, IOException {
            String str;
            List<String> result = new ArrayList<>();
            int outerDepth = parser.getDepth();
            while (true) {
                int outerType = parser.next();
                if (outerType == 1 || (outerType == 3 && parser.getDepth() <= outerDepth)) {
                    break;
                }
                if (outerType != 3 && outerType != 4) {
                    String outerTag = parser.getName();
                    if (TAG_LIST_ITEM.equals(outerTag) && (str = parser.getAttributeValue(null, "value")) != null) {
                        result.add(str);
                    }
                }
            }
            return result;
        }

        void writeToXml(XmlSerializer out) throws IllegalStateException, IOException, IllegalArgumentException {
            int N = this.mVivoIntPolicyMap.size();
            for (int i = 0; i < N; i++) {
                IntPolicyItem policyItem = this.mVivoIntPolicyMap.valueAt(i);
                out.startTag(null, policyItem.mPolicyName);
                out.attribute(null, "value", Integer.toString(policyItem.mPolicy));
                out.attribute(null, "type", Integer.toString(policyItem.mType));
                out.attribute(null, TAG_MODIFY, Long.toString(policyItem.mModify));
                out.endTag(null, policyItem.mPolicyName);
            }
            if (!this.mDefaultAppInfoMap.isEmpty()) {
                Set<Map.Entry<Integer, VivoDefaultAppInfo>> set = this.mDefaultAppInfoMap.entrySet();
                for (Map.Entry<Integer, VivoDefaultAppInfo> entry : set) {
                    VivoDefaultAppInfo info = entry.getValue();
                    out.startTag(null, TAG_DEFAULT_APP_SET_POLICY);
                    out.attribute(null, VivoDragDropReport.REPORT_ID_KEY, Integer.toString(entry.getKey().intValue()));
                    if (info.componentName != null) {
                        out.attribute(null, "component", info.componentName.flattenToString());
                        out.attribute(null, "disable-modify", Boolean.toString(info.disableModify));
                    }
                    out.endTag(null, TAG_DEFAULT_APP_SET_POLICY);
                }
            }
            if (this.operationVolumeLongPressPolicy != null) {
                out.startTag(null, TAG_OPERATION_VOLUME_LONGPRESS_POLICY);
                out.attribute(null, "value", this.operationVolumeLongPressPolicy);
                out.endTag(null, TAG_OPERATION_VOLUME_LONGPRESS_POLICY);
            }
            if (this.operationAiKeyPolicy != null) {
                out.startTag(null, TAG_OPERATION_AI_KEY_POLICY);
                out.attribute(null, "value", this.operationAiKeyPolicy);
                out.endTag(null, TAG_OPERATION_AI_KEY_POLICY);
            }
            int N2 = this.mVivoListPolicyMap.size();
            for (int i2 = 0; i2 < N2; i2++) {
                ListStringPolicyItem policyItem2 = this.mVivoListPolicyMap.valueAt(i2);
                writeListToXml(out, policyItem2.mPolicyName, policyItem2.mPolicy);
            }
            if (VivoCustomDpmsImpl.mGlobalModify != 0) {
                out.startTag(null, TAG_MODIFY);
                out.attribute(null, "value", Long.toString(VivoCustomDpmsImpl.mGlobalModify));
                out.endTag(null, TAG_MODIFY);
            }
        }

        void readFromXml(XmlPullParser parser) throws XmlPullParserException, IOException {
            int outerDepth = parser.getDepth();
            while (true) {
                int type = parser.next();
                if (type != 1) {
                    if (type != 3 || parser.getDepth() > outerDepth) {
                        if (type != 3 && type != 4) {
                            String tag = parser.getName();
                            if (INT_POLICY_MAP.get(tag) != null) {
                                IntPolicyItem policyItem = new IntPolicyItem(tag, INT_POLICY_MAP.get(tag).intValue(), Integer.parseInt(parser.getAttributeValue(null, "value")), Integer.parseInt(parser.getAttributeValue(null, "type")), Long.parseLong(parser.getAttributeValue(null, TAG_MODIFY)));
                                this.mVivoIntPolicyMap.put(INT_POLICY_MAP.get(tag), policyItem);
                            }
                            if (TAG_DEFAULT_APP_SET_POLICY.equals(tag)) {
                                Integer defaultId = Integer.valueOf(Integer.parseInt(parser.getAttributeValue(null, VivoDragDropReport.REPORT_ID_KEY)));
                                String component = parser.getAttributeValue(null, "component");
                                boolean disable = Boolean.parseBoolean(parser.getAttributeValue(null, "disable-modify"));
                                this.mDefaultAppInfoMap.put(defaultId, new VivoDefaultAppInfo(ComponentName.unflattenFromString(component), disable));
                            } else if (TAG_OPERATION_VOLUME_LONGPRESS_POLICY.equals(tag)) {
                                this.operationVolumeLongPressPolicy = parser.getAttributeValue(null, "value");
                            } else if (TAG_OPERATION_AI_KEY_POLICY.equals(tag)) {
                                this.operationAiKeyPolicy = parser.getAttributeValue(null, "value");
                            } else if (TAG_MODIFY.equals(tag)) {
                                VivoCustomDpmsImpl.mGlobalModify = Long.parseLong(parser.getAttributeValue(null, "value"));
                            }
                            if (LISTSTRING_POLICY_MAP.get(tag) != null) {
                                ListStringPolicyItem policyItem2 = new ListStringPolicyItem(tag, LISTSTRING_POLICY_MAP.get(tag).intValue(), readListFromXml(parser));
                                this.mVivoListPolicyMap.put(LISTSTRING_POLICY_MAP.get(tag), policyItem2);
                            }
                        }
                    } else {
                        return;
                    }
                } else {
                    return;
                }
            }
        }
    }

    /* renamed from: com.android.server.devicepolicy.VivoCustomDpmsImpl$3, reason: invalid class name */
    class AnonymousClass3 extends Handler {
        AnonymousClass3() {
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            long callingId;
            super.handleMessage(msg);
            VLog.i(VivoCustomDpmsImpl.VIVO_LOG_TAG, "mHandler msg = " + msg.what);
            if (msg.what != 10 || VivoCustomDpmsImpl.this.mIsDpmDefaultAppSet) {
                if (msg.what == 11) {
                    VivoCustomDpmsImpl.this.mIsDpmDefaultAppSet = false;
                    return;
                }
                if (msg.what != 12 || VivoCustomDpmsImpl.this.mIsDpmPermissionOpSet) {
                    if (msg.what == 13) {
                        VivoCustomDpmsImpl.this.mIsDpmPermissionOpSet = false;
                        return;
                    }
                    if (msg.what == 14) {
                        VivoCustomDpmsImpl.this.updateUserCompleted(msg.arg1);
                        return;
                    } else {
                        if (msg.what == 15) {
                            final int telecomPermissionWhiteListPolicy = msg.arg1;
                            new Thread(new Runnable() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl$3$$ExternalSyntheticLambda0
                                @Override // java.lang.Runnable
                                public final void run() throws Throwable {
                                    this.f$0.lambda$handleMessage$0(telecomPermissionWhiteListPolicy);
                                }
                            }).start();
                            return;
                        }
                        return;
                    }
                }
                VivoCustomDpmsImpl.this.mIsDpmPermissionOpSet = true;
                int userHandle = msg.arg1;
                List<String> appPermissionWlist = VivoCustomDpmsImpl.this.getAppPermissionWhiteListUncheckedLocked(null, userHandle);
                if (appPermissionWlist != null && !appPermissionWlist.isEmpty()) {
                    callingId = Binder.clearCallingIdentity();
                    try {
                        try {
                            for (String packageName : appPermissionWlist) {
                                PackageInfo packageInfo = VivoCustomDpmsImpl.this.mContext.getPackageManager().getPackageInfoAsUser(packageName, 4096, userHandle);
                                if (packageInfo != null) {
                                    VLog.w(VivoCustomDpmsImpl.VIVO_LOG_TAG, "UPDATE_PERMISSION_OP packageName = " + packageName);
                                    if (packageInfo.requestedPermissions != null && Arrays.asList(packageInfo.requestedPermissions).contains("android.permission.WRITE_SETTINGS")) {
                                        VivoCustomDpmsImpl.this.mAppOpsManager.setMode(23, packageInfo.applicationInfo.uid, packageName, 0);
                                    }
                                    VivoCustomDpmsImpl.this.mAppOpsManager.setMode(24, packageInfo.applicationInfo.uid, packageName, 0);
                                }
                            }
                        } catch (Exception e) {
                            VLog.e(VivoCustomDpmsImpl.VIVO_LOG_TAG, "UPDATE_PERMISSION_OP failed");
                            e.printStackTrace();
                        }
                    } finally {
                    }
                }
                VivoCustomDpmsImpl.this.mHandler.sendEmptyMessageDelayed(13, VivoNetEvolve.RETRY_INTERVAL_UNIT);
                return;
            }
            VivoCustomDpmsImpl.this.mIsDpmDefaultAppSet = true;
            int userHandle2 = msg.arg1;
            if (VivoCustomDpmsImpl.this.getVivoUserData(userHandle2).mVivoAdminList.isEmpty()) {
                return;
            }
            VivoActiveAdmin ap = VivoCustomDpmsImpl.this.getVivoUserData(userHandle2).mVivoAdminList.get(0);
            if (ap != null && ap.mDefaultAppInfoMap != null && !ap.mDefaultAppInfoMap.isEmpty()) {
                callingId = Binder.clearCallingIdentity();
                try {
                    VivoActiveAdmin.VivoDefaultAppInfo defaultApp = ap.mDefaultAppInfoMap.get(Integer.valueOf(VtsVcdMonitor.VTS_NL_VCODE_VENDOR_CFG_REPORT));
                    if (defaultApp != null && defaultApp.componentName != null && VivoCustomDpmsImpl.this.isPkgExist(defaultApp.componentName.getPackageName(), userHandle2) && defaultApp.disableModify) {
                        VivoCustomDpmsImpl.this.sendChangedNotification(VtsVcdMonitor.VTS_NL_VCODE_VENDOR_CFG_REPORT, userHandle2);
                    }
                    VivoActiveAdmin.VivoDefaultAppInfo defaultApp2 = ap.mDefaultAppInfoMap.get(Integer.valueOf(VtsVcdMonitor.VTS_NL_VCODE_THP_NORMAL_DATA));
                    if (defaultApp2 != null && defaultApp2.componentName != null && VivoCustomDpmsImpl.this.isPkgExist(defaultApp2.componentName.getPackageName(), userHandle2) && defaultApp2.disableModify) {
                        try {
                            String dpmSet = defaultApp2.componentName.getPackageName() + "/" + defaultApp2.componentName.getShortClassName();
                            String curName = Settings.Secure.getStringForUser(VivoCustomDpmsImpl.this.mContentResolver, "default_input_method", userHandle2);
                            if (curName != null && !curName.equals(dpmSet)) {
                                VLog.i(VivoCustomDpmsImpl.VIVO_LOG_TAG, "UPDATE_DEFAULT_APP resetDefaultInputMethod ri = " + curName + ", defaultApp = " + dpmSet);
                                Settings.Secure.putStringForUser(VivoCustomDpmsImpl.this.mContentResolver, "enabled_input_methods", dpmSet, userHandle2);
                                Settings.Secure.putStringForUser(VivoCustomDpmsImpl.this.mContentResolver, "default_input_method", dpmSet, userHandle2);
                            }
                        } catch (Exception e2) {
                            VLog.e(VivoCustomDpmsImpl.VIVO_LOG_TAG, "Exception UPDATE_DEFAULT_APP set Default InputMethod = " + defaultApp2.componentName);
                            e2.printStackTrace();
                        }
                        VivoCustomDpmsImpl.this.sendChangedNotification(VtsVcdMonitor.VTS_NL_VCODE_THP_NORMAL_DATA, userHandle2);
                    }
                    VivoActiveAdmin.VivoDefaultAppInfo defaultApp3 = ap.mDefaultAppInfoMap.get(Integer.valueOf(VtsVcdMonitor.VTS_NL_WATER_DATA_STATE));
                    if (defaultApp3 != null && defaultApp3.componentName != null && VivoCustomDpmsImpl.this.isPkgExist(defaultApp3.componentName.getPackageName(), userHandle2) && defaultApp3.disableModify) {
                        VivoCustomDpmsImpl.this.sendChangedNotification(VtsVcdMonitor.VTS_NL_WATER_DATA_STATE, userHandle2);
                    }
                    VivoActiveAdmin.VivoDefaultAppInfo defaultApp4 = ap.mDefaultAppInfoMap.get(Integer.valueOf(VtsVcdMonitor.VTS_NL_VCODE_INPUT_METHED_CANCEL));
                    if (defaultApp4 != null && defaultApp4.componentName != null && VivoCustomDpmsImpl.this.isPkgExist(defaultApp4.componentName.getPackageName(), userHandle2) && defaultApp4.disableModify) {
                        VivoCustomDpmsImpl.this.sendChangedNotification(VtsVcdMonitor.VTS_NL_VCODE_INPUT_METHED_CANCEL, userHandle2);
                    }
                    VivoActiveAdmin.VivoDefaultAppInfo defaultApp5 = ap.mDefaultAppInfoMap.get(Integer.valueOf(VtsVcdMonitor.VTS_NL_VCODE_LGM_DATA_REPORT));
                    if (defaultApp5 != null && defaultApp5.componentName != null && VivoCustomDpmsImpl.this.isPkgExist(defaultApp5.componentName.getPackageName(), userHandle2) && defaultApp5.disableModify) {
                        VivoCustomDpmsImpl.this.sendChangedNotification(VtsVcdMonitor.VTS_NL_VCODE_LGM_DATA_REPORT, userHandle2);
                    }
                } catch (Exception e3) {
                    VLog.e(VivoCustomDpmsImpl.VIVO_LOG_TAG, "UPDATE_DEFAULT_APP failed");
                    e3.printStackTrace();
                } finally {
                }
            }
            VivoCustomDpmsImpl.this.mHandler.sendEmptyMessageDelayed(11, 10000L);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$handleMessage$0(int telecomPermissionWhiteListPolicy) throws Throwable {
            try {
                VivoCustomDpmsImpl.this.setTelecomMaskPermissionBwlist(null, null, telecomPermissionWhiteListPolicy == 4, VivoCustomDpmsImpl.this.mDefaultPolicyUser);
            } catch (Exception e) {
                VLog.e(VivoCustomDpmsImpl.VIVO_LOG_TAG, "setTelecomMaskPermissionBwlist fail! ", e);
            }
        }
    }

    public VivoCustomDpmsImpl(Context context, DevicePolicyManagerService service) throws XmlPullParserException, IOException {
        this.mService = service;
        this.mContext = context;
        initVivoBaseDpms();
    }

    protected void initVivoBaseDpms() throws XmlPullParserException, IOException {
        this.mIPackageManager = AppGlobals.getPackageManager();
        this.mTelephonyManager = (TelephonyManager) this.mContext.getSystemService("phone");
        this.mITelephony = ITelephony.Stub.asInterface(ServiceManager.getService("phone"));
        this.mActivityManager = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        this.iStorageManager = IStorageManager.Stub.asInterface(ServiceManager.getService("mount"));
        VivoUtils.init(this.mContext);
        getVivoUserData(0);
        updateCustomType(false, 0);
        updateCustomInfo();
        this.mLocalService = new LocalService();
        LocalServices.addService(VivoPolicyManagerInternal.class, this.mLocalService);
        this.mContentResolver = this.mContext.getContentResolver();
        this.mAppOpsManager = (AppOpsManager) this.mContext.getSystemService("appops");
        this.mDeviceInfo = new DeviceInfo();
        this.mIsEmmAPI = false;
        this.mIsRemoving = false;
        initOthers();
        this.mUsageStatsManager = (UsageStatsManagerInternal) LocalServices.getService(UsageStatsManagerInternal.class);
        this.apnHelper = new ApnHelper(this.mContentResolver);
        this.mDefaultPolicyUser = getVivoVgcManager().getInt("enterprise_user", 0);
        loadVivoDefaultPolicy(this.mDefaultPolicyUser);
    }

    public void onBootCompleted() throws Throwable {
        if (SystemProperties.get(LcmProperty.FACTORY_MODE, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes")) {
            VLog.v(VIVO_LOG_TAG, "onBootCompleted init fail, is factory mode");
            return;
        }
        int callingUid = Binder.getCallingUid();
        int userId = UserHandle.getUserId(callingUid);
        try {
            resetStatusBarDisabled(userId);
            this.mIsBootCompleted = true;
            initVcode(userId);
            preload(userId);
            addAutoStart(userId);
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction("android.intent.action.ACTION_PREFERRED_ACTIVITY_CHANGED");
            this.mContext.registerReceiver(this.mVivoCustomMonitor, intentFilter);
            registerPermissionMonitor(userId);
            registerUserSwitchMonitor();
            registerContentObserver();
            setVivoDefaultPolicy();
        } catch (Exception e) {
            VLog.v(VIVO_LOG_TAG, "onBootCompleted init fail");
            e.printStackTrace();
        }
        VLog.v(VIVO_LOG_TAG, "onBootCompleted");
    }

    private void registerContentObserver() {
        if (getCustomType() <= 0 || this.mIsOverseas) {
            return;
        }
        VLog.v(VIVO_LOG_TAG, "registerContentObserver");
        try {
            this.mDeviceContentObserver = new DeviceContentObserver(new Handler(Looper.myLooper()));
            this.mDeviceContentObserver.register();
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "registerContentObserver fail");
        }
    }

    private void registerUserSwitchMonitor() {
        if (getCustomType() <= 0 || this.mIsOverseas) {
            return;
        }
        VLog.v(VIVO_LOG_TAG, "registerUserSwitchMonitor");
        try {
            ActivityManager.getService().registerUserSwitchObserver(this.mUserSwitchListener, "vivodpms");
        } catch (RemoteException e) {
            VLog.e(VIVO_LOG_TAG, "registerUserSwitchMonitor fail");
        }
    }

    private void copyEmmInfo(int userId) throws IOException {
        VLog.v(VIVO_LOG_TAG, "copyEmmInfo start, userid = " + userId);
        File vivoEMMInfo = new File(getVivoPolicyFileDirectory(0), VivoUtils.VIVO_EMM_INFO_XML);
        File vivoEMMInfoChild = new File(Environment.getUserSystemDirectory(userId).getAbsoluteFile(), VivoUtils.VIVO_EMM_INFO_XML);
        if (!vivoEMMInfo.exists() || vivoEMMInfoChild.exists()) {
            return;
        }
        InputStream emmInfoStream = null;
        OutputStream newEmmInfoStream = null;
        try {
            try {
                try {
                    try {
                        emmInfoStream = new FileInputStream(vivoEMMInfo);
                        newEmmInfoStream = new FileOutputStream(vivoEMMInfoChild);
                        byte[] bt = new byte[1024];
                        while (true) {
                            int c = emmInfoStream.read(bt);
                            if (c <= 0) {
                                VLog.v(VIVO_LOG_TAG, "copyEmmInfo finished");
                                emmInfoStream.close();
                                newEmmInfoStream.close();
                                return;
                            }
                            newEmmInfoStream.write(bt, 0, c);
                        }
                    } catch (IOException e) {
                        e.printStackTrace();
                        if (emmInfoStream != null) {
                            emmInfoStream.close();
                        }
                        if (newEmmInfoStream != null) {
                            newEmmInfoStream.close();
                        }
                    }
                } catch (FileNotFoundException e2) {
                    e2.printStackTrace();
                    if (emmInfoStream != null) {
                        emmInfoStream.close();
                    }
                    if (newEmmInfoStream != null) {
                        newEmmInfoStream.close();
                    }
                }
            } catch (IOException e3) {
            }
        } catch (Throwable th) {
            if (0 != 0) {
                try {
                    emmInfoStream.close();
                } catch (IOException e4) {
                    throw th;
                }
            }
            if (0 != 0) {
                newEmmInfoStream.close();
            }
            throw th;
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:15:0x0041, code lost:
    
        copyEmmInfo(r6);
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void updateEmmInfo(int r6) {
        /*
            r5 = this;
            java.lang.Object r0 = r5.getLockObject()
            monitor-enter(r0)
            java.lang.String r1 = "VDPMS"
            java.lang.StringBuilder r2 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L55
            r2.<init>()     // Catch: java.lang.Throwable -> L55
            java.lang.String r3 = "updateEmmInfo userid = "
            java.lang.StringBuilder r2 = r2.append(r3)     // Catch: java.lang.Throwable -> L55
            java.lang.StringBuilder r2 = r2.append(r6)     // Catch: java.lang.Throwable -> L55
            java.lang.String r2 = r2.toString()     // Catch: java.lang.Throwable -> L55
            com.vivo.common.utils.VLog.e(r1, r2)     // Catch: java.lang.Throwable -> L55
            r1 = 0
            java.util.List r1 = r5.getEmmPackage(r1)     // Catch: java.lang.Exception -> L47 java.lang.Throwable -> L55
            if (r1 == 0) goto L46
            int r2 = r1.size()     // Catch: java.lang.Exception -> L47 java.lang.Throwable -> L55
            if (r2 <= 0) goto L46
            java.util.Iterator r2 = r1.iterator()     // Catch: java.lang.Exception -> L47 java.lang.Throwable -> L55
        L2f:
            boolean r3 = r2.hasNext()     // Catch: java.lang.Exception -> L47 java.lang.Throwable -> L55
            if (r3 == 0) goto L46
            java.lang.Object r3 = r2.next()     // Catch: java.lang.Exception -> L47 java.lang.Throwable -> L55
            java.lang.String r3 = (java.lang.String) r3     // Catch: java.lang.Exception -> L47 java.lang.Throwable -> L55
            boolean r4 = r5.isPkgExist(r3, r6)     // Catch: java.lang.Exception -> L47 java.lang.Throwable -> L55
            if (r4 == 0) goto L45
            r5.copyEmmInfo(r6)     // Catch: java.lang.Exception -> L47 java.lang.Throwable -> L55
            goto L46
        L45:
            goto L2f
        L46:
            goto L53
        L47:
            r1 = move-exception
            java.lang.String r2 = "VDPMS"
            java.lang.String r3 = "updateEmmInfo failed"
            com.vivo.common.utils.VLog.v(r2, r3)     // Catch: java.lang.Throwable -> L55
            r1.printStackTrace()     // Catch: java.lang.Throwable -> L55
        L53:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L55
            return
        L55:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L55
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.updateEmmInfo(int):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateUserCompleted(int userHandle) {
        NfcAdapter nfcAdapterRaw;
        synchronized (getLockObject()) {
            VLog.e(VIVO_LOG_TAG, "updateUserCompleted userid = " + userHandle);
            long callingId = Binder.clearCallingIdentity();
            try {
                try {
                    if (!getVivoUserData(userHandle).mVivoAdminList.isEmpty()) {
                        WifiManager mWifiManager = (WifiManager) this.mContext.getSystemService("wifi");
                        if (mWifiManager != null) {
                            int wlanPolicy = getIntPolicy(null, 1, userHandle, false);
                            if (wlanPolicy == 1) {
                                if (mWifiManager.isWifiEnabled()) {
                                    mWifiManager.setWifiEnabled(false);
                                }
                            } else if (wlanPolicy == 2 && !mWifiManager.isWifiEnabled()) {
                                mWifiManager.setWifiEnabled(true);
                            }
                        }
                        BluetoothAdapter mBluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
                        if (mBluetoothAdapter != null) {
                            int bluetoothPolicy = getIntPolicy(null, 5, userHandle, false);
                            if (bluetoothPolicy == 1) {
                                if (mBluetoothAdapter.isEnabled()) {
                                    mBluetoothAdapter.disable();
                                }
                            } else if (bluetoothPolicy == 2 && !mBluetoothAdapter.isEnabled()) {
                                mBluetoothAdapter.enable();
                            }
                        }
                        if (this.mNfcManager == null) {
                            this.mNfcManager = (NfcManager) this.mContext.getSystemService("nfc");
                            if (this.mNfcManager == null) {
                                VLog.w(VIVO_LOG_TAG, "Could not connect to NFC service.");
                            }
                        }
                        if (this.mNfcManager != null && (nfcAdapterRaw = this.mNfcManager.getDefaultAdapter()) != null) {
                            int nfcAllPolicy = getIntPolicy(null, 23, userHandle, false);
                            if (nfcAllPolicy == 1) {
                                nfcAdapterRaw.disable(true);
                            } else if (nfcAllPolicy == 2) {
                                nfcAdapterRaw.enable();
                            }
                        }
                    }
                    addAutoStart(userHandle);
                    sendChangedNotification(0, userHandle);
                    VLog.d(VIVO_LOG_TAG, "updateUserCompleted finished");
                    Binder.restoreCallingIdentity(callingId);
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "updateUserCompleted failed");
                e.printStackTrace();
            }
        }
    }

    public void addAutoStart(int userId) {
        if (getCustomType() <= 0 || this.mIsOverseas) {
            return;
        }
        VLog.v(VIVO_LOG_TAG, "addAutoStart, userId = " + userId);
        if (this.mPermissionListPkgs != null) {
            try {
                AppsPermisionsThread localThread = new AppsPermisionsThread(this.mPermissionListPkgs, userId, true);
                localThread.start();
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "addAutoStart setAppPermisions failed");
                e.printStackTrace();
            }
        }
        List<String> persistentApp = getListStringPolicy(null, 1503, userId, false);
        if (persistentApp != null && persistentApp.size() > 0 && this.mEmmFromCota != null && persistentApp.contains(this.mEmmFromCota)) {
            VLog.v(VIVO_LOG_TAG, this.mEmmFromCota + " is already persistent app,return");
            return;
        }
        if (this.mAutoStartPkgs != null) {
            AutoStartThread localThread2 = new AutoStartThread(this.mAutoStartPkgs, userId);
            localThread2.start();
        }
        if (this.needAutoStart && this.mEmmFromCota != null) {
            try {
                VivoPolicyData policy = getVivoUserData(userId);
                if (policy.mEmmBlackList != null && policy.mEmmBlackList.size() > 0 && policy.mEmmBlackList.contains(this.mEmmFromCota)) {
                    VLog.e(VIVO_LOG_TAG, "addAutoStart failed, " + this.mEmmFromCota + " in BlackList");
                    return;
                }
                if (policy.mEmmDisabledList != null && policy.mEmmDisabledList.size() > 0 && policy.mEmmDisabledList.contains(this.mEmmFromCota)) {
                    VLog.e(VIVO_LOG_TAG, "addAutoStart failed, " + this.mEmmFromCota + " in DisabledList");
                    return;
                }
                PackageInfo packageInfo = this.mIPackageManager.getPackageInfo(this.mEmmFromCota, 0L, userId);
                if (packageInfo == null) {
                    VLog.e(VIVO_LOG_TAG, "addAutoStart mEmmFromCota = " + this.mEmmFromCota + " is not exist! ");
                    return;
                }
                List<String> list = new ArrayList<>();
                list.add(this.mEmmFromCota);
                AutoStartThread localThread3 = new AutoStartThread(list, userId);
                localThread3.start();
            } catch (Exception e2) {
                VLog.e(VIVO_LOG_TAG, "addAutoStart failed, " + e2);
            }
        }
    }

    class AutoStartThread extends Thread {
        private List<String> pkgs;
        private int userId;

        public AutoStartThread(List<String> pkgs, int userId) {
            this.pkgs = null;
            this.pkgs = pkgs;
            this.userId = userId;
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            synchronized (AutoStartThread.class) {
                if (this.pkgs != null && !this.pkgs.isEmpty()) {
                    for (String pkg : this.pkgs) {
                        try {
                            VivoCustomDpmsImpl.this.mIPackageManager.setPackageStoppedState(pkg, false, this.userId);
                            VivoCustomDpmsImpl.this.updateAllBgStartUpDB(pkg, 0, this.userId);
                            VivoCustomDpmsImpl.this.updateAllBgActivityDB(pkg, 0, this.userId);
                            VLog.v(VivoCustomDpmsImpl.VIVO_LOG_TAG, "addAutoStart succeeded PkgName = " + pkg);
                        } catch (Exception e) {
                            VLog.e(VivoCustomDpmsImpl.VIVO_LOG_TAG, "run AutoStartThread failed, " + e);
                        }
                    }
                }
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:81:0x022a  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void initOthers() {
        /*
            Method dump skipped, instructions count: 610
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.initOthers():void");
    }

    private AbsVivoVgcManager getVivoVgcManager() {
        if (this.mVivoVgcManager == null && VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
            this.mVivoVgcManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoVgcManager();
        }
        return this.mVivoVgcManager;
    }

    private List<String> getVGgcList(String key) {
        return getVivoVgcManager().getStringList(key, new ArrayList());
    }

    private String getDefaultProp(String propName) {
        if (propName == null || propName.isEmpty()) {
            VLog.v(VIVO_LOG_TAG, "getDefaultProp prop name is null");
            return null;
        }
        String propValue = SystemProperties.get(propName, (String) null);
        for (int i = 1; i < 10; i++) {
            String newPropName = propName + Integer.toString(i);
            String tmpPropValue = SystemProperties.get(newPropName, (String) null);
            VLog.v(VIVO_LOG_TAG, "getDefaultProp prop name : " + newPropName + " value : " + propValue);
            if (tmpPropValue == null || tmpPropValue.length() <= 0) {
                break;
            }
            propValue = propValue + " " + tmpPropValue;
        }
        return propValue;
    }

    private class DeviceContentObserver extends ContentObserver {
        private final Uri mDeviceProvisioned;
        private final Uri mLocationMode;
        private final Uri mPowerSleepMode;

        public DeviceContentObserver(Handler handler) {
            super(handler);
            this.mDeviceProvisioned = Settings.Global.getUriFor("device_provisioned");
            this.mLocationMode = Settings.Secure.getUriFor("location_mode");
            this.mPowerSleepMode = Settings.System.getUriFor(VivoCustomDpmsImpl.POWER_SLEEP_MODE_ENABLED);
        }

        void register() {
            VivoCustomDpmsImpl.this.mContext.getContentResolver().registerContentObserver(this.mDeviceProvisioned, false, this, -1);
            VivoCustomDpmsImpl.this.mContext.getContentResolver().registerContentObserver(this.mLocationMode, false, this, -1);
            VivoCustomDpmsImpl.this.mContext.getContentResolver().registerContentObserver(this.mPowerSleepMode, false, this, -1);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri, int userId) {
            if (this.mDeviceProvisioned.equals(uri)) {
                VivoCustomDpmsImpl.this.setWifiDefaultPolicy(VivoCustomDpmsImpl.this.mWifiPolicy);
                VivoCustomDpmsImpl.this.setQuickLaunchDefaultPolicy(VivoCustomDpmsImpl.this.mQuickLaunchPolicy, userId);
                VivoCustomDpmsImpl.this.setMagazineLockDefaultPolicy(VivoCustomDpmsImpl.this.mMagazineLockPolicy, userId);
            } else if (this.mLocationMode.equals(uri)) {
                VivoCustomDpmsImpl.this.keepAppLocationMode(userId);
            } else if (this.mPowerSleepMode.equals(uri)) {
                VivoCustomDpmsImpl.this.keepPowerSleepMode(userId);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void keepPowerSleepMode(int userId) {
        if (getRestrictionPolicy(null, 330, userId) == 1) {
            int mode = Settings.System.getIntForUser(this.mContentResolver, POWER_SLEEP_MODE_ENABLED, 0, userId);
            if (mode != 0) {
                VLog.v(VIVO_LOG_TAG, "The sleep mode policy is forbidden, set POWER_SLEEP_MODE_ENABLED = 0.");
                setPowerSleepMode(0);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void keepAppLocationMode(int userId) {
        if (getRestrictionPolicy(null, 19, userId) == 2) {
            int mode = Settings.Secure.getIntForUser(this.mContentResolver, "location_mode", 0, userId);
            if (mode != 3) {
                VLog.v(VIVO_LOG_TAG, "AppLocationPolicy is force turn on,try to set LOCATION_MODE_HIGH_ACCURACY.");
                Settings.Secure.putIntForUser(this.mContentResolver, "location_mode", 3, userId);
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:106:0x026a A[Catch: all -> 0x0374, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /* JADX WARN: Removed duplicated region for block: B:108:0x026e A[Catch: all -> 0x0374, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /* JADX WARN: Removed duplicated region for block: B:124:0x02bc A[Catch: all -> 0x0374, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /* JADX WARN: Removed duplicated region for block: B:126:0x02c0 A[Catch: all -> 0x0374, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /* JADX WARN: Removed duplicated region for block: B:131:0x02d4 A[Catch: all -> 0x0374, TRY_LEAVE, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /* JADX WARN: Removed duplicated region for block: B:151:0x032a A[Catch: all -> 0x0374, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /* JADX WARN: Removed duplicated region for block: B:154:0x0338 A[Catch: all -> 0x0374, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /* JADX WARN: Removed duplicated region for block: B:155:0x033c A[Catch: all -> 0x0374, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /* JADX WARN: Removed duplicated region for block: B:158:0x0348 A[Catch: all -> 0x0374, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /* JADX WARN: Removed duplicated region for block: B:166:0x035c A[Catch: all -> 0x0374, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /* JADX WARN: Removed duplicated region for block: B:52:0x0147 A[Catch: all -> 0x0374, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /* JADX WARN: Removed duplicated region for block: B:54:0x014b A[Catch: all -> 0x0374, TRY_LEAVE, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /* JADX WARN: Removed duplicated region for block: B:67:0x01b8 A[Catch: all -> 0x0374, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /* JADX WARN: Removed duplicated region for block: B:69:0x01c2 A[Catch: all -> 0x0374, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /* JADX WARN: Removed duplicated region for block: B:72:0x01ca A[Catch: all -> 0x0374, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /* JADX WARN: Removed duplicated region for block: B:88:0x0218 A[Catch: all -> 0x0374, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /* JADX WARN: Removed duplicated region for block: B:90:0x021c A[Catch: all -> 0x0374, TryCatch #2 {, blocks: (B:21:0x0078, B:23:0x007c, B:25:0x0084, B:26:0x008a, B:28:0x0090, B:30:0x0097, B:33:0x00a2, B:36:0x00b5, B:37:0x00d9, B:39:0x00dd, B:41:0x00e3, B:43:0x00ef, B:45:0x00f5, B:47:0x0107, B:48:0x0112, B:51:0x0129, B:52:0x0147, B:54:0x014b, B:56:0x0151, B:58:0x0160, B:60:0x0166, B:62:0x0178, B:63:0x0183, B:66:0x019a, B:67:0x01b8, B:69:0x01c2, B:70:0x01c5, B:72:0x01ca, B:74:0x01d2, B:75:0x01d8, B:77:0x01de, B:79:0x01e5, B:81:0x01ed, B:83:0x01f0, B:86:0x01fb, B:88:0x0218, B:90:0x021c, B:92:0x0224, B:93:0x022a, B:95:0x0230, B:97:0x0237, B:99:0x023f, B:101:0x0242, B:104:0x024d, B:106:0x026a, B:108:0x026e, B:110:0x0276, B:111:0x027c, B:113:0x0282, B:115:0x0289, B:117:0x0291, B:119:0x0294, B:122:0x029f, B:124:0x02bc, B:126:0x02c0, B:128:0x02c8, B:129:0x02ce, B:131:0x02d4, B:133:0x02db, B:135:0x02e3, B:137:0x02e6, B:139:0x02fe, B:147:0x0308, B:149:0x0326, B:151:0x032a, B:152:0x0332, B:154:0x0338, B:156:0x0341, B:158:0x0348, B:160:0x034c, B:162:0x0352, B:164:0x0358, B:167:0x0361, B:168:0x0372, B:166:0x035c, B:155:0x033c), top: B:178:0x0078, inners: #0, #1, #3, #4, #5, #7 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void preload(int r18) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 888
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.preload(int):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setWifiDefaultPolicy(int policy) {
        if (policy != 0) {
            try {
                WifiManager mWifiManager = (WifiManager) this.mContext.getSystemService("wifi");
                if (mWifiManager != null) {
                    if (!mWifiManager.isWifiEnabled() && (policy == 2 || policy == 5)) {
                        mWifiManager.setWifiEnabled(true);
                    } else if (mWifiManager.isWifiEnabled() && (policy == 1 || policy == 6)) {
                        mWifiManager.setWifiEnabled(false);
                    }
                }
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "setWifiDefaultPolicy failed!");
                e.printStackTrace();
            }
        }
    }

    private void setBluetoothDefaultPolicy(int policy) {
        if (policy != 0) {
            try {
                this.mUserManager.setUserRestriction("no_bluetooth", policy == 1);
                BluetoothAdapter mBluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
                if (mBluetoothAdapter != null) {
                    if (!mBluetoothAdapter.isEnabled() && (policy == 2 || policy == 5)) {
                        mBluetoothAdapter.enable();
                    } else if (mBluetoothAdapter.isEnabled() && (policy == 1 || policy == 6)) {
                        mBluetoothAdapter.disable();
                    }
                }
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "setBluetoothDefaultPolicy failed!");
                e.printStackTrace();
            }
        }
    }

    private void setLocationDefaultPolicy(int policy, int userid) {
        if (policy != 0) {
            try {
                this.mUserManager.setUserRestriction("no_share_location", policy == 1);
                if (policy == 2 || policy == 5) {
                    Settings.Secure.putIntForUser(this.mContentResolver, "location_mode", 3, userid);
                } else if (policy == 1 || policy == 6) {
                    Settings.Secure.putIntForUser(this.mContentResolver, "location_mode", 0, userid);
                }
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "setLocationDefaultPolicy failed!");
                e.printStackTrace();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setQuickLaunchDefaultPolicy(int policy, int userid) {
        if (policy != 0) {
            try {
                Settings.System.putStringForUser(this.mContentResolver, SETTINGS_UPSLIDE_QUICK_OPEN, "close", userid);
                Settings.System.putStringForUser(this.mContentResolver, SETTINGS_UPSLIDE_QUICK_APP_WITH_SMALL_WINDOW, "close", userid);
                Settings.System.putStringForUser(this.mContentResolver, SETTINGS_UPSLIDE_QUICK_SMALL_WINDOW, "close", userid);
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "setQuickLaunchDefaultPolicy failed!");
                e.printStackTrace();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setMagazineLockDefaultPolicy(int policy, int userid) {
        if (policy != 0) {
            try {
                Settings.Global.putInt(this.mContext.getContentResolver(), "custom_magazine_enable", 0);
                Float mVivoOsVersion = Float.valueOf(Float.parseFloat(SystemProperties.get("ro.vivo.os.version", "14.0")));
                if (mVivoOsVersion.floatValue() >= 15.0f) {
                    Bundle bundle = new Bundle();
                    bundle.putString("type", "keyguard_style_id");
                    bundle.putInt("keyguard_style_id", 15);
                    this.mContentResolver.update(KEYGUARD_STYLE_URI, new ContentValues(), bundle);
                } else {
                    Settings.System.putInt(this.mContext.getContentResolver(), "lock_screen_theme_id", 15);
                }
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "setMagazineLockDefaultPolicy failed!");
                e.printStackTrace();
            }
        }
    }

    private void setDefaultUserRestriction() {
        try {
            if (this.mCameraPolicy == 1) {
                this.mUserManager.setUserRestriction("no_camera", true);
            }
            if (this.mFactoryResetPolicy == 1) {
                this.mUserManager.setUserRestriction("no_factory_reset", true);
                SystemProperties.set("persist.vivo.emm.hard_set", Integer.toString(this.mFactoryResetPolicy));
            }
            if (this.mUsbDebugPolicy == 1) {
                this.mUserManager.setUserRestriction("no_debugging_features", true);
            }
            if (this.mAddUserPolicy == 1) {
                this.mUserManager.setUserRestriction("no_add_user", true);
            }
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "setDefaultUserRestriction failed!");
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isPkgExist(String pkg, int userHandle) {
        try {
            PackageInfo packageInfo = this.mIPackageManager.getPackageInfo(pkg, 0L, userHandle);
            if (packageInfo != null) {
                return true;
            }
            return false;
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, pkg + " is not exist!");
            return false;
        }
    }

    public void onBroadcastReceive(Context context, Intent intent) throws Throwable {
        Uri data;
        String pkgName;
        String pkgName2;
        String action = intent.getAction();
        int userHandle = intent.getIntExtra("android.intent.extra.user_handle", 0);
        if ("android.intent.action.PACKAGE_ADDED".equals(action)) {
            Uri data2 = intent.getData();
            if (data2 == null || (pkgName2 = data2.getEncodedSchemeSpecificPart()) == null) {
                return;
            }
            VLog.v(VIVO_LOG_TAG, "Package added pkgName = " + pkgName2);
            checkAppState(pkgName2, userHandle, true);
            disabledAppState(pkgName2, userHandle);
            setInstalledPkgTelecomMaskPermission(userHandle, pkgName2);
            return;
        }
        if ("android.intent.action.PACKAGE_REMOVED".equals(action)) {
            Uri data3 = intent.getData();
            boolean removing = intent.getBooleanExtra("android.intent.extra.DATA_REMOVED", false);
            if (data3 != null) {
                String pkgName3 = data3.getEncodedSchemeSpecificPart();
                VLog.v(VIVO_LOG_TAG, "Package removed pkgName = " + pkgName3 + ", removing = " + removing);
                if (pkgName3 == null || !removing) {
                    return;
                }
                removeAppPolicy(pkgName3, context.getUserId());
                removeEmmInfo(pkgName3, context.getUserId());
                return;
            }
            return;
        }
        if ("android.intent.action.BOOT_COMPLETED".equals(action)) {
            if (this.mCustomType == 1 && getVivoAdmin(userHandle) != null) {
                sendDebugWarningNotification(userHandle);
            }
            handleExceptionInfo(userHandle);
            return;
        }
        if (!"android.intent.action.PACKAGE_CHANGED".equals(action) || (data = intent.getData()) == null || (pkgName = data.getEncodedSchemeSpecificPart()) == null) {
            return;
        }
        disabledAppState(pkgName, userHandle);
    }

    private void setInstalledPkgTelecomMaskPermission(int userHandle, String pkgName) throws Throwable {
        RemoteCallback mRemoteCallback;
        int telecomMaskPermissionBwlist = getIntPolicy(null, 418, userHandle, false);
        if (telecomMaskPermissionBwlist == 4) {
            List<String> phoneMaskPermissionWlist = getListStringPolicy(null, 1306, userHandle, false);
            if (phoneMaskPermissionWlist == null || (phoneMaskPermissionWlist != null && !phoneMaskPermissionWlist.contains(pkgName))) {
                List<String> appPermissionWhiteList = getAppPermissionWhiteListUncheckedLocked(null, userHandle);
                if (this.MASK_EXEMPT_APP.contains(pkgName)) {
                    return;
                }
                if (appPermissionWhiteList == null || !appPermissionWhiteList.contains(pkgName)) {
                    try {
                        final CompletableFuture<Boolean> result = new CompletableFuture<>();
                        mRemoteCallback = new RemoteCallback(new RemoteCallback.OnResultListener() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl$$ExternalSyntheticLambda6
                            public final void onResult(Bundle bundle) {
                                result.complete(Boolean.valueOf(bundle != null));
                            }
                        });
                        updateMaskPermission(pkgName, false, userHandle);
                        setPermissionGrantState(null, this.mContext.getPackageName(), pkgName, "android.permission.READ_CALL_LOG", 2, mRemoteCallback);
                    } catch (RemoteException e) {
                        e = e;
                    }
                    try {
                        setPermissionGrantState(null, this.mContext.getPackageName(), pkgName, "android.permission.READ_SMS", 2, mRemoteCallback);
                        setPermissionGrantState(null, this.mContext.getPackageName(), pkgName, "android.permission.RECEIVE_SMS", 2, mRemoteCallback);
                        setPermissionGrantState(null, this.mContext.getPackageName(), pkgName, "android.permission.READ_CONTACTS", 2, mRemoteCallback);
                    } catch (RemoteException e2) {
                        e = e2;
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    private void updateMaskPermission(String pkgName, boolean granted, int userHandle) {
        long callingId = Binder.clearCallingIdentity();
        List<String> perList = null;
        try {
            try {
                if (this.mVivoPermissionManager == null) {
                    this.mVivoPermissionManager = new VivoPermissionManager();
                }
                if (this.mPackageInfo == null) {
                    this.mPackageInfo = this.mContext.getPackageManager().getPackageInfoAsUser(pkgName, 4096, userHandle);
                }
                if (this.mPackageInfo.requestedPermissions != null) {
                    perList = Arrays.asList(this.mPackageInfo.requestedPermissions);
                }
                if (perList != null) {
                    int i = 1;
                    if (perList.contains("android.permission.READ_CALL_LOG")) {
                        this.mVivoPermissionManager.setAppPermissionForUserId(pkgName, VivoPermissionType.getVPType("android.permission.READ_CALL_LOG").getVPTypeId(), granted ? 1 : 2, userHandle);
                    }
                    if (perList.contains("android.permission.READ_SMS")) {
                        this.mVivoPermissionManager.setAppPermissionForUserId(pkgName, VivoPermissionType.getVPType("android.permission.READ_SMS").getVPTypeId(), granted ? 1 : 2, userHandle);
                    }
                    if (perList.contains("android.permission.RECEIVE_SMS")) {
                        this.mVivoPermissionManager.setAppPermissionForUserId(pkgName, VivoPermissionType.getVPType("android.permission.RECEIVE_SMS").getVPTypeId(), granted ? 1 : 2, userHandle);
                    }
                    if (perList.contains("android.permission.READ_CONTACTS")) {
                        VivoPermissionManager vivoPermissionManager = this.mVivoPermissionManager;
                        int vPTypeId = VivoPermissionType.getVPType("android.permission.READ_CONTACTS").getVPTypeId();
                        if (!granted) {
                            i = 2;
                        }
                        vivoPermissionManager.setAppPermissionForUserId(pkgName, vPTypeId, i, userHandle);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    Object getLockObject() {
        return this.mService.getLockObject();
    }

    public void resetStatusBarDisabled(int userHandle) {
        VivoActiveAdmin ap;
        synchronized (getLockObject()) {
            VLog.v(VIVO_LOG_TAG, "resetStatusBarDisabled, userHandle = " + userHandle);
            if (getVivoUserData(userHandle).mVivoAdminList.isEmpty()) {
                return;
            }
            try {
                ap = getVivoUserData(userHandle).mVivoAdminList.get(0);
                this.mStatusBarService = IStatusBarService.Stub.asInterface(ServiceManager.getService("statusbar"));
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "resetStatusBarDisabled fail! " + e);
            }
            if (this.mStatusBarService == null) {
                return;
            }
            int operationStatusBarDiablePolicy = getIntPolicy(null, 7000, userHandle, false);
            if (operationStatusBarDiablePolicy != 0) {
                this.mStatusBarService.disableForUser(operationStatusBarDiablePolicy, this.mStatusbarToken, ap.mInfo.getPackageName(), userHandle);
            }
            int operationStatusBarDiable2Policy = getIntPolicy(null, 7001, userHandle, false);
            if (operationStatusBarDiable2Policy != 0) {
                this.mStatusBarService.disable2ForUser(operationStatusBarDiable2Policy, this.mStatusbarToken, ap.mInfo.getPackageName(), userHandle);
            }
            VLog.v(VIVO_LOG_TAG, "resetStatusBarDisabled completed");
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:19:0x004b  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void checkAppState(java.lang.String r18, int r19, boolean r20) {
        /*
            r17 = this;
            r1 = r17
            r2 = r18
            r13 = r19
            java.lang.Object r14 = r17.getLockObject()
            monitor-enter(r14)
            r3 = 0
            r4 = 0
            if (r20 == 0) goto L4b
            if (r2 == 0) goto L4b
            r0 = 1509(0x5e5, float:2.115E-42)
            java.util.List r5 = r1.getListStringPolicy(r4, r0, r13, r3)     // Catch: java.lang.Throwable -> L8e
            java.util.List<java.lang.String> r6 = r1.mPermissionListPkgs     // Catch: java.lang.Throwable -> L8e
            if (r6 == 0) goto L23
            java.util.List<java.lang.String> r6 = r1.mPermissionListPkgs     // Catch: java.lang.Throwable -> L8e
            boolean r6 = r6.contains(r2)     // Catch: java.lang.Throwable -> L8e
            if (r6 != 0) goto L2b
        L23:
            if (r5 == 0) goto L4b
            boolean r6 = r5.contains(r2)     // Catch: java.lang.Throwable -> L8e
            if (r6 == 0) goto L4b
        L2b:
            java.util.ArrayList r6 = new java.util.ArrayList     // Catch: java.lang.Exception -> L40 java.lang.Throwable -> L8e
            r6.<init>()     // Catch: java.lang.Exception -> L40 java.lang.Throwable -> L8e
            r6.add(r2)     // Catch: java.lang.Exception -> L40 java.lang.Throwable -> L8e
            com.android.server.devicepolicy.VivoCustomDpmsImpl$AppsPermisionsThread r7 = new com.android.server.devicepolicy.VivoCustomDpmsImpl$AppsPermisionsThread     // Catch: java.lang.Exception -> L40 java.lang.Throwable -> L8e
            r8 = 1
            r7.<init>(r6, r13, r8)     // Catch: java.lang.Exception -> L40 java.lang.Throwable -> L8e
            r7.start()     // Catch: java.lang.Exception -> L40 java.lang.Throwable -> L8e
            r1.sendChangedNotification(r0, r13)     // Catch: java.lang.Exception -> L40 java.lang.Throwable -> L8e
            goto L4b
        L40:
            r0 = move-exception
            java.lang.String r6 = "VDPMS"
            java.lang.String r7 = "checkAppState setAppPermisions failed"
            com.vivo.common.utils.VLog.e(r6, r7)     // Catch: java.lang.Throwable -> L8e
            r0.printStackTrace()     // Catch: java.lang.Throwable -> L8e
        L4b:
            if (r20 == 0) goto L8c
            if (r2 == 0) goto L8c
            r0 = 1502(0x5de, float:2.105E-42)
            java.util.List r0 = r1.getListStringPolicy(r4, r0, r13, r3)     // Catch: java.lang.Throwable -> L8e
            r15 = r0
            if (r15 == 0) goto L8c
            boolean r0 = r15.contains(r2)     // Catch: java.lang.Throwable -> L8e
            if (r0 == 0) goto L8c
            java.util.ArrayList r0 = new java.util.ArrayList     // Catch: java.lang.Throwable -> L8e
            r0.<init>()     // Catch: java.lang.Throwable -> L8e
            r12 = r0
            r12.add(r2)     // Catch: java.lang.Throwable -> L8e
            android.content.pm.IPackageManager r3 = r1.mIPackageManager     // Catch: java.lang.Exception -> L89 java.lang.Throwable -> L8e
            int r0 = r12.size()     // Catch: java.lang.Exception -> L89 java.lang.Throwable -> L8e
            java.lang.String[] r0 = new java.lang.String[r0]     // Catch: java.lang.Exception -> L89 java.lang.Throwable -> L8e
            java.lang.Object[] r0 = r12.toArray(r0)     // Catch: java.lang.Exception -> L89 java.lang.Throwable -> L8e
            r4 = r0
            java.lang.String[] r4 = (java.lang.String[]) r4     // Catch: java.lang.Exception -> L89 java.lang.Throwable -> L8e
            java.lang.String r10 = "android"
            r11 = 0
            r6 = 0
            r7 = 0
            r8 = 0
            r9 = 0
            r5 = r20
            r16 = r12
            r12 = r19
            r3.setPackagesSuspendedAsUser(r4, r5, r6, r7, r8, r9, r10, r11, r12)     // Catch: java.lang.Exception -> L87 java.lang.Throwable -> L8e
            goto L8c
        L87:
            r0 = move-exception
            goto L8c
        L89:
            r0 = move-exception
            r16 = r12
        L8c:
            monitor-exit(r14)     // Catch: java.lang.Throwable -> L8e
            return
        L8e:
            r0 = move-exception
            monitor-exit(r14)     // Catch: java.lang.Throwable -> L8e
            throw r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.checkAppState(java.lang.String, int, boolean):void");
    }

    /* JADX WARN: Removed duplicated region for block: B:27:0x00a6 A[Catch: all -> 0x00a8, DONT_GENERATE, TryCatch #1 {, blocks: (B:4:0x0005, B:6:0x0011, B:8:0x0015, B:11:0x001f, B:13:0x0027, B:16:0x0038, B:17:0x0051, B:19:0x006c, B:21:0x0076, B:23:0x007c, B:26:0x008d, B:27:0x00a6), top: B:34:0x0005, inners: #0, #2 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void disabledAppState(java.lang.String r10, int r11) {
        /*
            r9 = this;
            java.lang.Object r0 = r9.getLockObject()
            monitor-enter(r0)
            com.android.server.devicepolicy.VivoCustomDpmsImpl$VivoPolicyData r1 = r9.getVivoUserData(r11)     // Catch: java.lang.Throwable -> La8
            java.util.ArrayList<com.android.server.devicepolicy.VivoCustomDpmsImpl$VivoActiveAdmin> r1 = r1.mVivoAdminList     // Catch: java.lang.Throwable -> La8
            boolean r1 = r1.isEmpty()     // Catch: java.lang.Throwable -> La8
            if (r1 == 0) goto L51
            java.util.List<java.lang.String> r1 = r9.mDisableListPkgs     // Catch: java.lang.Throwable -> La8
            if (r1 == 0) goto L51
            java.util.List<java.lang.String> r1 = r9.mDisableListPkgs     // Catch: java.lang.Throwable -> La8
            boolean r1 = r1.isEmpty()     // Catch: java.lang.Throwable -> La8
            if (r1 != 0) goto L51
            if (r10 == 0) goto L51
            java.util.List<java.lang.String> r1 = r9.mDisableListPkgs     // Catch: java.lang.Throwable -> La8
            boolean r1 = r1.contains(r10)     // Catch: java.lang.Throwable -> La8
            if (r1 == 0) goto L51
            android.content.pm.IPackageManager r2 = r9.mIPackageManager     // Catch: java.lang.Exception -> L37 java.lang.Throwable -> La8
            android.content.Context r1 = r9.mContext     // Catch: java.lang.Exception -> L37 java.lang.Throwable -> La8
            java.lang.String r7 = r1.getPackageName()     // Catch: java.lang.Exception -> L37 java.lang.Throwable -> La8
            r4 = 2
            r5 = 0
            r3 = r10
            r6 = r11
            r2.setApplicationEnabledSetting(r3, r4, r5, r6, r7)     // Catch: java.lang.Exception -> L37 java.lang.Throwable -> La8
            goto L51
        L37:
            r1 = move-exception
            java.lang.String r2 = "VDPMS"
            java.lang.StringBuilder r3 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> La8
            r3.<init>()     // Catch: java.lang.Throwable -> La8
            java.lang.String r4 = "disabledAppState failed! "
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> La8
            java.lang.StringBuilder r3 = r3.append(r1)     // Catch: java.lang.Throwable -> La8
            java.lang.String r3 = r3.toString()     // Catch: java.lang.Throwable -> La8
            com.vivo.common.utils.VLog.e(r2, r3)     // Catch: java.lang.Throwable -> La8
        L51:
            java.lang.String r1 = "VDPMS"
            java.lang.StringBuilder r2 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> La8
            r2.<init>()     // Catch: java.lang.Throwable -> La8
            java.lang.String r3 = "disabledAppState packageName = "
            java.lang.StringBuilder r2 = r2.append(r3)     // Catch: java.lang.Throwable -> La8
            java.lang.StringBuilder r2 = r2.append(r10)     // Catch: java.lang.Throwable -> La8
            java.lang.String r2 = r2.toString()     // Catch: java.lang.Throwable -> La8
            com.vivo.common.utils.VLog.v(r1, r2)     // Catch: java.lang.Throwable -> La8
            if (r10 == 0) goto La6
            r1 = 1501(0x5dd, float:2.103E-42)
            r2 = 0
            r3 = 0
            java.util.List r1 = r9.getListStringPolicy(r3, r1, r11, r2)     // Catch: java.lang.Throwable -> La8
            if (r1 == 0) goto La6
            boolean r2 = r1.contains(r10)     // Catch: java.lang.Throwable -> La8
            if (r2 == 0) goto La6
            android.content.pm.IPackageManager r3 = r9.mIPackageManager     // Catch: java.lang.Exception -> L8c java.lang.Throwable -> La8
            android.content.Context r2 = r9.mContext     // Catch: java.lang.Exception -> L8c java.lang.Throwable -> La8
            java.lang.String r8 = r2.getPackageName()     // Catch: java.lang.Exception -> L8c java.lang.Throwable -> La8
            r5 = 2
            r6 = 0
            r4 = r10
            r7 = r11
            r3.setApplicationEnabledSetting(r4, r5, r6, r7, r8)     // Catch: java.lang.Exception -> L8c java.lang.Throwable -> La8
            goto La6
        L8c:
            r2 = move-exception
            java.lang.String r3 = "VDPMS"
            java.lang.StringBuilder r4 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> La8
            r4.<init>()     // Catch: java.lang.Throwable -> La8
            java.lang.String r5 = "disabledAppState failed! "
            java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> La8
            java.lang.StringBuilder r4 = r4.append(r2)     // Catch: java.lang.Throwable -> La8
            java.lang.String r4 = r4.toString()     // Catch: java.lang.Throwable -> La8
            com.vivo.common.utils.VLog.e(r3, r4)     // Catch: java.lang.Throwable -> La8
        La6:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> La8
            return
        La8:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> La8
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.disabledAppState(java.lang.String, int):void");
    }

    private void removeEmmInfo(String packageName, int userHandle) {
        synchronized (getLockObject()) {
            VivoPolicyData policy = getVivoUserData(userHandle);
            if (packageName != null && policy.mEmmInfoMap.containsKey(packageName)) {
                setEmmPackage(packageName, null, false, userHandle);
            }
        }
    }

    private void removeAppPolicy(String packageName, int userHandle) {
        synchronized (getLockObject()) {
            if (packageName != null) {
                List<ComponentName> componentList = getVivoAdminUncheckedLocked(userHandle);
                if (componentList != null && !componentList.isEmpty()) {
                    int N = componentList.size();
                    for (int i = 0; i < N; i++) {
                        List<String> appPermissionWlist = getListStringPolicy(componentList.get(i), 1509, userHandle, true);
                        if (appPermissionWlist != null && appPermissionWlist.size() > 0 && appPermissionWlist.contains(packageName)) {
                            List<String> keys = new ArrayList<>();
                            keys.add(packageName);
                            saveListStringPolicy(componentList.get(i), 1509, keys, false, userHandle, true);
                        }
                    }
                }
            }
        }
    }

    public void registerPolicyCallback(IVivoPolicyManagerCallback callback) {
        synchronized (getLockObject()) {
            if (callback != null) {
                VLog.v(VIVO_LOG_TAG, "registerPolicyCallback");
                this.mCallbacks.register(callback);
            }
        }
    }

    public void unregisterPolicyCallback(IVivoPolicyManagerCallback callback) {
        synchronized (getLockObject()) {
            if (callback != null) {
                VLog.v(VIVO_LOG_TAG, "unregisterPolicyCallback");
                this.mCallbacks.unregister(callback);
            }
        }
    }

    public void notifyVivoPolicyCallback(final int poId) {
        int i = this.mCallbacks.beginBroadcast();
        while (i > 0) {
            i--;
            final IVivoPolicyManagerCallback callback = this.mCallbacks.getBroadcastItem(i);
            this.mHandler.post(new Runnable() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    VivoCustomDpmsImpl.lambda$notifyVivoPolicyCallback$1(callback, poId);
                }
            });
        }
        this.mCallbacks.finishBroadcast();
    }

    static /* synthetic */ void lambda$notifyVivoPolicyCallback$1(IVivoPolicyManagerCallback callback, int poId) {
        try {
            callback.onVivoPolicyChanged(poId);
        } catch (RemoteException e) {
            VLog.e(VIVO_LOG_TAG, "onVivoPolicyChanged exception: ", e);
        }
    }

    final class LocalService extends VivoPolicyManagerInternal {
        private List<VivoPolicyManagerInternal.VivoPolicyListener> mVivoPolicyListener;

        LocalService() {
        }

        public void setVivoPolicyListener(VivoPolicyManagerInternal.VivoPolicyListener listener) {
            synchronized (this) {
                if (this.mVivoPolicyListener == null) {
                    this.mVivoPolicyListener = new ArrayList();
                }
                if (!this.mVivoPolicyListener.contains(listener)) {
                    this.mVivoPolicyListener.add(listener);
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void notifyVivoPolicyChanged(final int poId) {
            List<VivoPolicyManagerInternal.VivoPolicyListener> listeners;
            VivoCustomDpmsImpl.this.notifyVivoPolicyCallback(poId);
            if (this.mVivoPolicyListener == null || this.mVivoPolicyListener.isEmpty()) {
                VLog.v(VivoCustomDpmsImpl.VIVO_LOG_TAG, "notifyVivoPolicyChanged mVivoPolicyListener is null");
                return;
            }
            synchronized (this) {
                listeners = new ArrayList<>(this.mVivoPolicyListener);
            }
            int listenerCount = listeners.size();
            for (int i = 0; i < listenerCount; i++) {
                final VivoPolicyManagerInternal.VivoPolicyListener listener = listeners.get(i);
                VivoCustomDpmsImpl.this.mHandler.post(new Runnable() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl$LocalService$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        listener.onVivoPolicyChanged(poId);
                    }
                });
            }
            VLog.v(VivoCustomDpmsImpl.VIVO_LOG_TAG, "notifyVivoPolicyChanged poId= " + poId);
        }
    }

    public void updateProjectInfo() {
        checkCallingFromVivoApp();
        this.mRoCustomType = SystemProperties.getInt(VivoNetEvolveConstants.VIVO_SCT_GN, 0);
        VLog.i(VIVO_LOG_TAG, "mRoCustomType = " + this.mRoCustomType + ", mCustomType = " + this.mCustomType);
        if (this.mRoCustomType == 0 && this.mCustomType == 1) {
            VLog.i(VIVO_LOG_TAG, "There is no need to update project info.");
        } else {
            this.mCustomType = SystemProperties.getInt("persist.emm.custom.type", this.mRoCustomType);
            customTypeChanged();
        }
        this.mRoShortName = SystemProperties.get("ro.build.gn.custom", CUSTOM_SHORT_NAME_DEFAULT);
        this.mRoEmmShortName = SystemProperties.get("ro.build.gn.emm.custom", this.mRoShortName);
        this.mCustomShortName = this.mRoShortName;
        this.mEmmShortName = SystemProperties.get("persist.emm.custom.shortname", this.mRoEmmShortName);
    }

    public int getCustomType() {
        return this.mCustomType;
    }

    private boolean updateCustomType(boolean shouldSend, int userHandle) {
        boolean hasDebugEmm = false;
        boolean isUpdate = false;
        try {
            UserManager mUserManager = UserManager.get(this.mContext);
            Iterator it = mUserManager.getUsers().iterator();
            loop0: while (true) {
                if (!it.hasNext()) {
                    break;
                }
                UserInfo ui = (UserInfo) it.next();
                VivoPolicyData policy = getVivoUserData(ui.id);
                if (policy.mEmmInfoMap != null && policy.mEmmInfoMap.size() > 0) {
                    for (VivoEmmInfo info : policy.mEmmInfoMap.values()) {
                        String shortName = info.getEmmShortName();
                        String packageName = info.getEmmPackageName();
                        VLog.i(VIVO_LOG_TAG, "updateCustomType shortName = " + shortName + ", packageName = " + packageName + ", userid = " + ui.id);
                        if (LcmContext.LCM_JSON_DEBUG_OBJ.equals(shortName) && !isVivoApp(packageName)) {
                            hasDebugEmm = true;
                            break loop0;
                        }
                    }
                }
            }
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "updateCustomType exception " + e);
        }
        if (hasDebugEmm && this.mCustomType == 0) {
            this.mCustomType = 1;
            isUpdate = true;
        } else if (!hasDebugEmm && this.mCustomType == 1) {
            this.mCustomType = 0;
            isUpdate = true;
        }
        VLog.i(VIVO_LOG_TAG, "updateCustomType mCustomType = " + this.mCustomType + ", isUpdate = " + isUpdate + ", shouldSend = " + shouldSend);
        if (isUpdate && shouldSend) {
            customTypeChanged();
        }
        return isUpdate;
    }

    private void updateCustomInfo() throws XmlPullParserException, IOException {
        XmlPullParser parser;
        int type;
        String tag;
        VLog.v(VIVO_LOG_TAG, "updateCustomInfo");
        String base = new File(new File(VivoUtils.VIVO_CUSTOM_PATH), VivoUtils.VIVO_CUSTOM_XML).getAbsolutePath();
        JournaledFile journal = new JournaledFile(new File(base), new File(base + ".tmp"));
        FileInputStream stream = null;
        File file = journal.chooseForRead();
        try {
            stream = new FileInputStream(file);
            parser = Xml.newPullParser();
            parser.setInput(stream, StandardCharsets.UTF_8.name());
            do {
                type = parser.next();
                if (type == 1) {
                    break;
                }
            } while (type != 2);
            tag = parser.getName();
        } catch (FileNotFoundException e) {
        } catch (Exception e2) {
            VLog.w(VIVO_LOG_TAG, "failed parsing " + file, e2);
        }
        if (!VivoMultiLandsConstants.CLIENT_CONFIG.equals(tag)) {
            throw new XmlPullParserException("Settings do not start with config tag: found " + tag);
        }
        parser.next();
        int outerDepth = parser.getDepth();
        while (true) {
            int type2 = parser.next();
            if (type2 == 1 || (type2 == 3 && parser.getDepth() <= outerDepth)) {
                break;
            }
            if (type2 != 3 && type2 != 4 && "projectinfos".equals(parser.getName())) {
                String shortName = parser.getAttributeValue(null, "ShortName");
                if (shortName != null && shortName.length() > 1) {
                    this.mEmmShortName = shortName;
                    VLog.v(VIVO_LOG_TAG, "readCustomInfoFromXml mEmmShortName = " + this.mEmmShortName);
                }
                String customType = parser.getAttributeValue(null, "ProjectId");
                if (customType != null && customType.length() > 0) {
                    this.mCustomType = Integer.parseInt(customType);
                    VLog.v(VIVO_LOG_TAG, "readCustomInfoFromXml mCustomType = " + this.mCustomType);
                }
                readEmmFromXml(parser);
            }
        }
        if (stream != null) {
            try {
                stream.close();
            } catch (IOException e3) {
            }
        }
    }

    private void readEmmFromXml(XmlPullParser parser) throws XmlPullParserException, IOException {
        ComponentName component;
        VLog.v(VIVO_LOG_TAG, "updateCustomInfo readEmmFromXml");
        int outerDepth = parser.getDepth();
        while (true) {
            int outerType = parser.next();
            if (outerType != 1) {
                if (outerType != 3 || parser.getDepth() > outerDepth) {
                    if (outerType != 3 && outerType != 4) {
                        String outerTag = parser.getName();
                        if ("admincomponent".equals(outerTag)) {
                            String auto = parser.getAttributeValue(null, "AutoStart");
                            if (auto != null) {
                                this.needAutoStart = Boolean.parseBoolean(auto);
                                VLog.v(VIVO_LOG_TAG, "readCustomInfoFromXml needAutoStart = " + this.needAutoStart);
                            }
                            String name = parser.nextText();
                            if (!TextUtils.isEmpty(name) && (component = ComponentName.unflattenFromString(name)) != null) {
                                this.mEmmFromCota = component.getPackageName();
                            }
                            VLog.v(VIVO_LOG_TAG, "readCustomInfoFromXml mEmmFromCota = " + this.mEmmFromCota);
                        }
                    }
                } else {
                    return;
                }
            } else {
                return;
            }
        }
    }

    private void customTypeChanged() {
        Intent intent = new Intent("vivo.app.action.VIVO_EMM_CUSTOM_TYPE_CHANGED");
        intent.setFlags(1073741824);
        intent.addFlags(268435456);
        long token = Binder.clearCallingIdentity();
        try {
            this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void sendDebugWarningNotification(int userHandle) {
        long callingId = Binder.clearCallingIdentity();
        try {
            String title = this.mContext.getResources().getString(51250198);
            String message = this.mContext.getResources().getString(51250197);
            if (this.mNotificationManager == null) {
                this.mNotificationManager = (NotificationManager) this.mContext.getSystemService("notification");
            }
            Bundle bundle = new Bundle();
            bundle.putInt("vivo.summaryIconRes", 50465614);
            Notification notification = new Notification.Builder(this.mContext, SystemNotificationChannels.DEVELOPER).setSmallIcon(R.drawable.ic_dialog_alert).setWhen(0L).setOngoing(true).setTicker(title).setDefaults(0).setColor(this.mContext.getColor(R.color.system_notification_accent_color)).setContentTitle(title).setContentText(message).setContentIntent(null).setVisibility(1).setFlag(32, true).setExtras(bundle).setStyle(new Notification.BigTextStyle().bigText(message)).build();
            this.mNotificationManager.notifyAsUser(null, 891216, notification, new UserHandle(userHandle));
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    private void cancelDebugWarningNotification(int userHandle) {
        long callingId = Binder.clearCallingIdentity();
        try {
            if (this.mNotificationManager == null) {
                this.mNotificationManager = (NotificationManager) this.mContext.getSystemService("notification");
            }
            this.mNotificationManager.cancelAsUser(null, 891216, new UserHandle(userHandle));
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    private void sendTestVersionNotification(int userHandle) {
        long callingId = Binder.clearCallingIdentity();
        try {
            String title = this.mContext.getResources().getString(51250202);
            String message = this.mContext.getResources().getString(51250201);
            if (this.mNotificationManager == null) {
                this.mNotificationManager = (NotificationManager) this.mContext.getSystemService("notification");
            }
            Bundle bundle = new Bundle();
            bundle.putInt("vivo.summaryIconRes", 50465614);
            Notification notification = new Notification.Builder(this.mContext, SystemNotificationChannels.DEVELOPER).setSmallIcon(R.drawable.ic_dialog_alert).setWhen(0L).setOngoing(true).setTicker(title).setDefaults(0).setColor(this.mContext.getColor(R.color.system_notification_accent_color)).setContentTitle(title).setContentText(message).setContentIntent(null).setVisibility(1).setFlag(32, true).setExtras(bundle).build();
            this.mNotificationManager.notifyAsUser(null, 891217, notification, new UserHandle(userHandle));
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    public String getCustomShortName() {
        checkGetInfoPermission();
        return this.mCustomShortName;
    }

    public String getEmmShortName() {
        checkGetInfoPermission();
        return this.mEmmShortName;
    }

    public String getEmmFromCota() {
        return this.mEmmFromCota;
    }

    private boolean isSystemApp(ApplicationInfo appInfo) {
        return ((appInfo.flags & 1) == 0 && (appInfo.flags & 128) == 0 && appInfo.uid != 1000) ? false : true;
    }

    private boolean isVivoApp(String packageName) {
        int callingUid = Binder.getCallingUid();
        int userId = UserHandle.getUserId(callingUid);
        try {
            if (this.mIPackageManager.checkSignatures(VivoPermissionUtils.OS_PKG, packageName, userId) != 0 && this.mIPackageManager.checkSignatures("com.android.providers.contacts", packageName, userId) != 0) {
                if (this.mIPackageManager.checkSignatures("com.android.providers.media", packageName, userId) != 0) {
                    return false;
                }
            }
            return true;
        } catch (RemoteException e) {
            VLog.e(VIVO_LOG_TAG, "isVivoApp failed", e);
            return false;
        }
    }

    private boolean isVivoEmmUid(int uid) {
        int userId = UserHandle.getUserId(uid);
        VivoPolicyData policy = getVivoUserData(userId);
        if (policy.mEmmInfoMap != null && policy.mEmmInfoMap.size() > 0) {
            for (String pkg : policy.mEmmInfoMap.keySet()) {
                if (!TextUtils.isEmpty(pkg)) {
                    try {
                        if (uid == this.mContext.getPackageManager().getPackageUidAsUser(pkg, userId)) {
                            if (policy.mEmmBlackList != null && policy.mEmmBlackList.size() > 0 && policy.mEmmBlackList.contains(pkg)) {
                                VLog.e(VIVO_LOG_TAG, "isVivoEmmUid failed, " + pkg + " in BlackList");
                                return false;
                            }
                            if (policy.mEmmDisabledList != null && policy.mEmmDisabledList.size() > 0 && policy.mEmmDisabledList.contains(pkg)) {
                                VLog.e(VIVO_LOG_TAG, "isVivoEmmUid failed, " + pkg + " in DisabledList");
                                return false;
                            }
                            return true;
                        }
                    } catch (Exception e) {
                    }
                }
            }
        }
        return false;
    }

    private boolean isCallingFromSystem() {
        int callingUid = Binder.getCallingUid();
        int callingPid = Binder.getCallingPid();
        return callingUid == 1000 || callingUid == 0 || callingPid == Process.myPid();
    }

    private boolean isSystemUid(int callingUid) {
        if (callingUid > 1000 && callingUid < 9999) {
            VLog.d(VIVO_LOG_TAG, "isSystemUid uid=" + callingUid);
            return true;
        }
        return false;
    }

    private boolean checkGetInfoPermission() {
        int callingUid = Binder.getCallingUid();
        int userId = UserHandle.getUserId(callingUid);
        try {
        } catch (RemoteException e) {
            VLog.e(VIVO_LOG_TAG, "checkGetInfoPermission failed", e);
        }
        if (isCallingFromSystem() || isVivoEmmUid(callingUid) || isSystemUid(callingUid)) {
            return true;
        }
        String[] pkgs = this.mIPackageManager.getPackagesForUid(callingUid);
        if (pkgs == null || pkgs.length == 0) {
            VLog.e(VIVO_LOG_TAG, "checkGetInfoPermission failed: pkg not exist, callingUid=" + callingUid);
            throw new SecurityException("checkGetInfoPermission denied: should be available!");
        }
        for (int i = 0; i < pkgs.length; i++) {
            ApplicationInfo info = this.mIPackageManager.getApplicationInfo(pkgs[i], 0L, userId);
            if ((info != null && isSystemApp(info)) || isVivoApp(pkgs[i])) {
                return true;
            }
        }
        throw new SecurityException("checkGetInfoPermission permission denied: call from uid=" + callingUid);
    }

    private boolean checkCallingFromVivoApp() {
        String[] pkgs;
        int callingUid = Binder.getCallingUid();
        UserHandle.getUserId(callingUid);
        try {
            pkgs = this.mIPackageManager.getPackagesForUid(callingUid);
        } catch (RemoteException e) {
            VLog.e(VIVO_LOG_TAG, "checkGetInfoPermission failed", e);
        }
        if (pkgs == null || pkgs.length == 0) {
            VLog.e(VIVO_LOG_TAG, "checkCallingFromVivoApp failed: pkg not exist, callingUid=" + callingUid);
            throw new SecurityException("checkCallingFromVivoApp denied: should be available!");
        }
        for (String str : pkgs) {
            if (isVivoApp(str)) {
                return true;
            }
        }
        throw new SecurityException("checkCallingFromVivoApp permission denied: call from uid=" + callingUid);
    }

    private boolean isCallingFromVivoApp() {
        int callingUid = Binder.getCallingUid();
        UserHandle.getUserId(callingUid);
        try {
            String[] pkgs = this.mIPackageManager.getPackagesForUid(callingUid);
            if (pkgs != null && pkgs.length != 0) {
                for (String str : pkgs) {
                    if (isVivoApp(str)) {
                        return true;
                    }
                }
                VLog.e(VIVO_LOG_TAG, "isCallingFromVivoApp callingUid=" + callingUid);
                return false;
            }
            VLog.e(VIVO_LOG_TAG, "isCallingFromVivoApp failed: pkg not exist, callingUid=" + callingUid);
            return false;
        } catch (RemoteException e) {
            VLog.e(VIVO_LOG_TAG, "isCallingFromVivoApp failed", e);
            return false;
        }
    }

    public boolean isEmmAPI() {
        return this.mIsEmmAPI;
    }

    public void setEmmBlackList(List<String> pkgs, boolean add, int userHandle) {
        checkCallingFromVivoApp();
        if (pkgs == null || pkgs.isEmpty()) {
            throw new IllegalArgumentException("Unknown EmmInfo");
        }
        synchronized (getLockObject()) {
            long callingId = Binder.clearCallingIdentity();
            try {
                try {
                    VivoPolicyData policy = getVivoUserData(userHandle);
                    new ArrayList();
                    List<ComponentName> vivoAdminList = getVivoAdminUncheckedLocked(userHandle);
                    for (String packageName : pkgs) {
                        if (add) {
                            if (!policy.mEmmBlackList.contains(packageName)) {
                                policy.mEmmBlackList.add(packageName);
                            }
                            if (vivoAdminList != null && !vivoAdminList.isEmpty() && packageName != null && add) {
                                int N = vivoAdminList.size();
                                for (int i = 0; i < N; i++) {
                                    ComponentName tmp = vivoAdminList.get(i);
                                    if (packageName.equals(tmp.getPackageName())) {
                                        setVivoAdmin(tmp, false, userHandle);
                                    }
                                }
                            }
                        } else {
                            policy.mEmmBlackList.remove(packageName);
                        }
                    }
                    saveEmmInfo(policy, userHandle);
                } catch (Exception e) {
                    VLog.e(VIVO_LOG_TAG, "setEmmBlackList exception " + e);
                    Binder.restoreCallingIdentity(callingId);
                }
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    public List<String> getEmmBlackList(int userHandle) {
        List<String> pkgList;
        checkGetInfoPermission();
        synchronized (getLockObject()) {
            VivoPolicyData policy = getVivoUserData(userHandle);
            pkgList = policy.mEmmBlackList;
        }
        return pkgList;
    }

    public boolean setEmmDisabledList(List<String> pkgs, boolean isAdd, int userHandle) throws Throwable {
        List<String> pkgAdded;
        String packageName;
        PackageInfo packageInfo;
        checkCallingFromVivoApp();
        if (pkgs == null || pkgs.isEmpty()) {
            throw new IllegalArgumentException("setEmmDisabledList : Unknown EmmInfo");
        }
        boolean result = false;
        synchronized (getLockObject()) {
            try {
                long callingId = Binder.clearCallingIdentity();
                try {
                    try {
                        VivoPolicyData policy = getVivoUserData(userHandle);
                        List<String> pkgAdded2 = new ArrayList<>();
                        List<ComponentName> vivoadminList = getVivoAdminUncheckedLocked(userHandle);
                        boolean result2 = false;
                        for (String packageName2 : pkgs) {
                            try {
                                try {
                                    try {
                                        packageInfo = this.mIPackageManager.getPackageInfo(packageName2, 0L, userHandle);
                                    } catch (Exception e) {
                                        e = e;
                                        pkgAdded = pkgAdded2;
                                        packageName = packageName2;
                                    }
                                    if (packageInfo == null) {
                                        try {
                                            VLog.i(VIVO_LOG_TAG, "setEmmDisabledList packageName" + packageName2 + " is not exist");
                                            pkgAdded = pkgAdded2;
                                        } catch (Exception e2) {
                                            e = e2;
                                            pkgAdded = pkgAdded2;
                                            packageName = packageName2;
                                        }
                                        pkgAdded2 = pkgAdded;
                                    } else {
                                        if (vivoadminList != null && !vivoadminList.isEmpty() && packageName2 != null && isAdd) {
                                            int N = vivoadminList.size();
                                            for (int i = 0; i < N; i++) {
                                                ComponentName tmp = vivoadminList.get(i);
                                                if (packageName2.equals(tmp.getPackageName())) {
                                                    setVivoAdmin(tmp, false, userHandle);
                                                }
                                            }
                                        }
                                        pkgAdded = pkgAdded2;
                                        packageName = packageName2;
                                        try {
                                            this.mIPackageManager.setApplicationEnabledSetting(packageName2, isAdd ? 2 : 1, 0, userHandle, this.mContext.getPackageName());
                                            if (!isAdd) {
                                                policy.mEmmDisabledList.remove(packageName);
                                            } else if (!policy.mEmmDisabledList.contains(packageName)) {
                                                policy.mEmmDisabledList.add(packageName);
                                            }
                                            result2 = true;
                                            pkgAdded2 = pkgAdded;
                                        } catch (Exception e3) {
                                            e = e3;
                                        }
                                    }
                                    VLog.e(VIVO_LOG_TAG, "setEmmDisabledList packageNames = " + packageName + " failed! " + e);
                                    pkgAdded2 = pkgAdded;
                                } catch (Throwable th) {
                                    th = th;
                                    Binder.restoreCallingIdentity(callingId);
                                    throw th;
                                }
                            } catch (Exception e4) {
                                e = e4;
                                result = result2;
                                VLog.e(VIVO_LOG_TAG, "setEmmDisabledList exception " + e);
                                Binder.restoreCallingIdentity(callingId);
                                return result;
                            }
                        }
                        saveEmmInfo(policy, userHandle);
                        try {
                            Binder.restoreCallingIdentity(callingId);
                            result = result2;
                        } catch (Throwable th2) {
                            th = th2;
                            throw th;
                        }
                    } catch (Exception e5) {
                        e = e5;
                    }
                    return result;
                } catch (Throwable th3) {
                    th = th3;
                }
            } catch (Throwable th4) {
                th = th4;
            }
        }
    }

    public List<String> getEmmDisabledList(int userHandle) {
        List<String> pkgList;
        checkGetInfoPermission();
        synchronized (getLockObject()) {
            VivoPolicyData policy = getVivoUserData(userHandle);
            pkgList = policy.mEmmDisabledList;
        }
        return pkgList;
    }

    public void setEmmPackage(String packageName, Bundle info, boolean add, int userHandle) {
        if (!isCallingFromSystem()) {
            throw new SecurityException("setEmmPackage permission denied: call from uid=" + Binder.getCallingUid());
        }
        if (packageName == null) {
            throw new IllegalArgumentException("Unknown EmmInfo");
        }
        synchronized (getLockObject()) {
            long callingId = Binder.clearCallingIdentity();
            try {
                try {
                    VivoPolicyData policy = getVivoUserData(userHandle);
                    if (policy.mEmmInfoMap.containsKey(packageName)) {
                        policy.mEmmInfoMap.remove(packageName);
                    }
                    if (add) {
                        if (info != null) {
                            String shortName = info.getString("emm_custom_short_name_string");
                            ArrayList<String> relatedPkgs = info.getStringArrayList("emm_related_pkg_list");
                            ArrayList<String> emmPermissions = info.getStringArrayList("emm_permission_list");
                            VivoEmmInfo emmInfo = new VivoEmmInfo();
                            emmInfo.setVivoEmmInfo(shortName, packageName, relatedPkgs, emmPermissions);
                            policy.mEmmInfoMap.put(packageName, emmInfo);
                            VLog.i(VIVO_LOG_TAG, "setEmmPackage packageName = " + packageName + ", shortName = " + shortName + ", relatedPkgs = " + relatedPkgs + ", emmPermissions = " + emmPermissions);
                        }
                    } else {
                        List<VivoActiveAdmin> adminList = getVivoUserData(userHandle).mVivoAdminList;
                        int N = adminList.size();
                        for (int i = 0; i < N; i++) {
                            if (packageName.equals(adminList.get(i).mInfo.getPackageName())) {
                                setVivoAdmin(adminList.get(i).mInfo.getComponent(), false, userHandle);
                            }
                        }
                    }
                    String shortname = null;
                    this.mIsMultiAdmin = false;
                    this.mIsPriorMultiAdmin = false;
                    for (VivoEmmInfo emm : policy.mEmmInfoMap.values()) {
                        if (shortname != null) {
                            this.mIsMultiAdmin = true;
                            if (!shortname.equals(emm.getEmmShortName()) && (shortname.contains("VIVO") || emm.getEmmShortName().contains("VIVO"))) {
                                this.mIsPriorMultiAdmin = true;
                            }
                        }
                        if (!LcmContext.LCM_JSON_DEBUG_OBJ.equals(emm.getEmmShortName())) {
                            shortname = emm.getEmmShortName();
                        }
                    }
                    saveEmmInfo(policy, userHandle);
                    updateCustomType(true, userHandle);
                } catch (Exception e) {
                    VLog.e(VIVO_LOG_TAG, "setEmmPackage exception " + e);
                }
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    public List<String> getEmmPackage(int userHandle) {
        checkGetInfoPermission();
        List<String> pkgList = new ArrayList<>();
        synchronized (getLockObject()) {
            long callingId = Binder.clearCallingIdentity();
            try {
                VivoPolicyData policy = getVivoUserData(userHandle);
                if (policy.mEmmInfoMap != null && policy.mEmmInfoMap.size() > 0) {
                    pkgList.addAll(policy.mEmmInfoMap.keySet());
                }
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "getEmmPackage exception " + e);
                return null;
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
        return pkgList;
    }

    private void loadEmmInfo(VivoPolicyData policy, int userHandle) throws XmlPullParserException, IOException {
        XmlPullParser parser;
        int type;
        String tag;
        VLog.v(VIVO_LOG_TAG, "loadEmmInfo userid = " + userHandle);
        if (userHandle != 0) {
            updateEmmInfo(userHandle);
        }
        String base = new File(getVivoPolicyFileDirectory(userHandle), VivoUtils.VIVO_EMM_INFO_XML).getAbsolutePath();
        JournaledFile journal = new JournaledFile(new File(base), new File(base + ".tmp"));
        FileInputStream stream = null;
        File file = journal.chooseForRead();
        try {
            stream = new FileInputStream(file);
            parser = Xml.newPullParser();
            parser.setInput(stream, StandardCharsets.UTF_8.name());
            do {
                type = parser.next();
                if (type == 1) {
                    break;
                }
            } while (type != 2);
            tag = parser.getName();
        } catch (FileNotFoundException e) {
            VLog.v(VIVO_LOG_TAG, "vivo_emm_info.xml not found, Let's check emm_list.json");
            try {
                stream = new FileInputStream("/data/custom/emm_list.json");
                JsonReader reader = new JsonReader(new InputStreamReader(stream));
                reader.beginObject();
                while (reader.hasNext()) {
                    String name = reader.nextName();
                    if (name.equals("blacklist")) {
                        reader.beginArray();
                        while (reader.hasNext()) {
                            policy.mEmmBlackList.add(reader.nextString());
                        }
                        reader.endArray();
                    } else if (name.equals("disablelist")) {
                        reader.beginArray();
                        while (reader.hasNext()) {
                            policy.mEmmDisabledList.add(reader.nextString());
                        }
                        reader.endArray();
                    }
                }
                reader.endObject();
                if (policy.mEmmBlackList.size() > 0 || policy.mEmmDisabledList.size() > 0) {
                    saveEmmInfo(policy, userHandle);
                }
            } catch (Exception ex) {
                VLog.v(VIVO_LOG_TAG, "emm_list.json open fail! " + ex);
            }
        } catch (Exception e2) {
            VLog.e(VIVO_LOG_TAG, "failed parsing ", e2);
        }
        if (!"emmInfos".equals(tag)) {
            throw new XmlPullParserException("Settings do not start with emmInfos tag: found " + tag);
        }
        parser.next();
        int outerDepth = parser.getDepth();
        policy.mEmmInfoMap.clear();
        policy.mEmmBlackList.clear();
        policy.mEmmDisabledList.clear();
        policy.mPowerExceptionInfolist.clear();
        policy.mAlarmExceptionInfolist.clear();
        policy.mLocationExceptionInfolist.clear();
        policy.mCrashExceptionInfolist.clear();
        policy.mWakeLockExceptionInfolist.clear();
        while (true) {
            int type2 = parser.next();
            if (type2 == 1 || (type2 == 3 && parser.getDepth() <= outerDepth)) {
                break;
            }
            if (type2 != 3 && type2 != 4) {
                String tag2 = parser.getName();
                if ("emm".equals(tag2)) {
                    VivoEmmInfo info = new VivoEmmInfo();
                    info.readInfoFromXml(parser);
                    policy.mEmmInfoMap.put(info.getEmmPackageName(), info);
                } else if ("emm-b-app".equals(tag2)) {
                    policy.mEmmBlackList.add(parser.getAttributeValue(null, "value"));
                } else if ("emm-disabled-app".equals(tag2)) {
                    policy.mEmmDisabledList.add(parser.getAttributeValue(null, "value"));
                } else if ("power-exception-info-list".equals(tag2)) {
                    policy.mPowerExceptionInfolist.add(parser.getAttributeValue(null, "value"));
                } else if ("alarm-exception-info-list".equals(tag2)) {
                    policy.mAlarmExceptionInfolist.add(parser.getAttributeValue(null, "value"));
                } else if ("location-exception-info-list".equals(tag2)) {
                    policy.mLocationExceptionInfolist.add(parser.getAttributeValue(null, "value"));
                } else if ("crash-exception-info-list".equals(tag2)) {
                    policy.mCrashExceptionInfolist.add(parser.getAttributeValue(null, "value"));
                } else if ("wakelock-exception-info-list".equals(tag2)) {
                    policy.mWakeLockExceptionInfolist.add(parser.getAttributeValue(null, "value"));
                }
            }
        }
        if (stream != null) {
            try {
                stream.close();
            } catch (IOException e3) {
            }
        }
    }

    private void saveEmmInfo(VivoPolicyData policy, int userHandle) throws IllegalStateException, IOException, IllegalArgumentException {
        VLog.v(VIVO_LOG_TAG, "saveEmmInfo");
        String base = new File(getVivoPolicyFileDirectory(userHandle), VivoUtils.VIVO_EMM_INFO_XML).getAbsolutePath();
        JournaledFile journal = new JournaledFile(new File(base), new File(base + ".tmp"));
        FileOutputStream stream = null;
        try {
            stream = new FileOutputStream(journal.chooseForWrite(), false);
            XmlSerializer out = new FastXmlSerializer();
            out.setOutput(stream, StandardCharsets.UTF_8.name());
            out.startDocument(null, true);
            out.startTag(null, "emmInfos");
            if (policy.mEmmInfoMap != null && policy.mEmmInfoMap.size() > 0) {
                for (VivoEmmInfo info : policy.mEmmInfoMap.values()) {
                    if (info != null) {
                        info.writeInfoToXml(out);
                    }
                }
            }
            if (policy.mEmmBlackList != null) {
                try {
                    if (policy.mEmmBlackList.size() > 0) {
                        for (Iterator<String> it = policy.mEmmBlackList.iterator(); it.hasNext(); it = it) {
                            String s = it.next();
                            out.startTag(null, "emm-b-app");
                            out.attribute(null, "value", s);
                            out.endTag(null, "emm-b-app");
                        }
                    }
                } catch (IOException e) {
                    e = e;
                    VLog.w(VIVO_LOG_TAG, "failed writing file", e);
                    if (stream != null) {
                        try {
                            stream.close();
                        } catch (IOException e2) {
                        }
                    }
                    journal.rollback();
                    return;
                }
            }
            if (policy.mEmmDisabledList != null && policy.mEmmDisabledList.size() > 0) {
                for (String s2 : policy.mEmmDisabledList) {
                    out.startTag(null, "emm-disabled-app");
                    out.attribute(null, "value", s2);
                    out.endTag(null, "emm-disabled-app");
                }
            }
            if (policy.mPowerExceptionInfolist != null && policy.mPowerExceptionInfolist.size() > 0) {
                for (String s3 : policy.mPowerExceptionInfolist) {
                    out.startTag(null, "power-exception-info-list");
                    out.attribute(null, "value", s3);
                    out.endTag(null, "power-exception-info-list");
                }
            }
            if (policy.mAlarmExceptionInfolist != null && policy.mAlarmExceptionInfolist.size() > 0) {
                for (String s4 : policy.mAlarmExceptionInfolist) {
                    out.startTag(null, "alarm-exception-info-list");
                    out.attribute(null, "value", s4);
                    out.endTag(null, "alarm-exception-info-list");
                }
            }
            if (policy.mLocationExceptionInfolist != null && policy.mLocationExceptionInfolist.size() > 0) {
                for (String s5 : policy.mLocationExceptionInfolist) {
                    out.startTag(null, "location-exception-info-list");
                    out.attribute(null, "value", s5);
                    out.endTag(null, "location-exception-info-list");
                }
            }
            if (policy.mCrashExceptionInfolist != null && policy.mCrashExceptionInfolist.size() > 0) {
                for (String s6 : policy.mCrashExceptionInfolist) {
                    out.startTag(null, "crash-exception-info-list");
                    out.attribute(null, "value", s6);
                    out.endTag(null, "crash-exception-info-list");
                }
            }
            if (policy.mWakeLockExceptionInfolist != null && policy.mWakeLockExceptionInfolist.size() > 0) {
                for (String s7 : policy.mWakeLockExceptionInfolist) {
                    out.startTag(null, "wakelock-exception-info-list");
                    out.attribute(null, "value", s7);
                    out.endTag(null, "wakelock-exception-info-list");
                }
            }
            out.endTag(null, "emmInfos");
            out.endDocument();
            stream.flush();
            FileUtils.sync(stream);
            stream.close();
            journal.commit();
            sendChangedNotification(-1, userHandle);
        } catch (IOException e3) {
            e = e3;
        }
    }

    private List<String> getEmmRelatedPkgs(String packageName, int userHandle) {
        List<String> relatedList;
        List<String> pkgList = new ArrayList<>();
        synchronized (getLockObject()) {
            try {
                try {
                    VivoPolicyData policy = getVivoUserData(userHandle);
                    if (policy.mEmmInfoMap != null && policy.mEmmInfoMap.size() > 0 && (relatedList = policy.mEmmInfoMap.get(packageName).getRelatedPkgs()) != null && relatedList.size() > 0) {
                        pkgList.addAll(relatedList);
                    }
                } catch (Exception e) {
                    VLog.e(VIVO_LOG_TAG, "getEmmRelatedPkgs exception " + e);
                    return null;
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        return pkgList;
    }

    public List<String> getCustomPkgs() {
        checkGetInfoPermission();
        List<String> pkgList = new ArrayList<>();
        int callingUid = Binder.getCallingUid();
        int userId = UserHandle.getUserId(callingUid);
        try {
            VivoPolicyData policy = getVivoUserData(userId);
            if (policy.mEmmInfoMap != null && policy.mEmmInfoMap.size() > 0) {
                for (String pkg : policy.mEmmInfoMap.keySet()) {
                    if (!TextUtils.isEmpty(pkg)) {
                        pkgList.add(pkg);
                        List<String> relatedList = policy.mEmmInfoMap.get(pkg).getRelatedPkgs();
                        if (relatedList != null && relatedList.size() > 0) {
                            for (String relate : relatedList) {
                                if (!pkgList.contains(relate)) {
                                    pkgList.add(relate);
                                }
                            }
                        }
                    }
                }
            } else if (this.mPersistentListPkgs != null) {
                pkgList.addAll(this.mPersistentListPkgs);
            }
            return pkgList;
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "getCustomPkgs exception " + e);
            return null;
        }
    }

    private List<String> getEmmPermissions(String packageName, int userHandle) {
        List<String> permList = new ArrayList<>();
        synchronized (getLockObject()) {
            try {
                try {
                    VivoPolicyData policy = getVivoUserData(userHandle);
                    if (policy.mEmmInfoMap != null && policy.mEmmInfoMap.size() > 0) {
                        permList.addAll(policy.mEmmInfoMap.get(packageName).getEmmPermissions());
                    }
                } catch (Exception e) {
                    VLog.e(VIVO_LOG_TAG, "getEmmPermissions exception " + e);
                    return null;
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        return permList;
    }

    private boolean isUidInEmmBlackAndDisableList(int uid) {
        int i;
        try {
            String[] pkgs = this.mIPackageManager.getPackagesForUid(uid);
            if (pkgs == null || pkgs.length == 0) {
                VLog.e(VIVO_LOG_TAG, "isUidInEmmBlackAndDisableList failed: pkg not exist, uid=" + uid);
                throw new SecurityException("isUidInEmmBlackAndDisableList denied: should be available!");
            }
            VivoPolicyData policy = getVivoUserData(0);
            while (i < pkgs.length) {
                i = (policy.mEmmBlackList.contains(pkgs[i]) || policy.mEmmDisabledList.contains(pkgs[i])) ? 0 : i + 1;
                return true;
            }
            return false;
        } catch (RemoteException e) {
            VLog.e(VIVO_LOG_TAG, "checkGetInfoPermission failed", e);
            return false;
        }
    }

    public boolean setVivoAdmin(ComponentName adminReceiver, boolean enable, int userHandle) {
        long callingId;
        if (SystemProperties.get(LcmProperty.FACTORY_MODE, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes")) {
            VLog.v(VIVO_LOG_TAG, "setVivoAdmin fail, is factory mode");
            return false;
        }
        boolean success = false;
        try {
            int callingUid = Binder.getCallingUid();
            if (!isVivoEmmUid(callingUid) && !isCallingFromSystem()) {
                try {
                    ApplicationInfo info = this.mIPackageManager.getApplicationInfo(CUSTOM_TOOL_NAME, 0L, userHandle);
                    if (info == null || callingUid != this.mContext.getPackageManager().getPackageUidAsUser(CUSTOM_TOOL_NAME, userHandle) || !isSystemApp(info)) {
                        throw new SecurityException("setVivoAdmin permission denied: call from uid=" + callingUid);
                    }
                } catch (Exception e) {
                    throw new SecurityException("setVivoAdmin permission denied: call from uid=" + callingUid);
                }
            }
            if (enable) {
                if (!this.mIsRemoving) {
                    if (isUidInEmmBlackAndDisableList(callingUid)) {
                        VLog.v(VIVO_LOG_TAG, "setVivoAdmin fail, cause it is in blacklist");
                        return false;
                    }
                    if (getVivoActiveAdminUncheckedLocked(adminReceiver, userHandle) != null) {
                        VLog.v(VIVO_LOG_TAG, "setVivoAdmin fail, adminReceiver is already admin");
                        return true;
                    }
                    callingId = Binder.clearCallingIdentity();
                    try {
                        this.mService.setActiveAdmin(adminReceiver, true, userHandle);
                        Binder.restoreCallingIdentity(callingId);
                        setVivoAdmin(adminReceiver, userHandle);
                        success = true;
                    } finally {
                    }
                }
            } else if (!this.mIsRemoving) {
                try {
                    this.mIsRemoving = true;
                    this.mIsEmmAPI = true;
                    try {
                        if (this.mService.isDeviceOwner(adminReceiver, userHandle)) {
                            this.mService.clearDeviceOwner(adminReceiver.getPackageName());
                        } else if (this.mService.isProfileOwner(adminReceiver, userHandle)) {
                            this.mService.clearProfileOwner(adminReceiver);
                        } else {
                            removeVivoAdmin(adminReceiver, userHandle);
                            callingId = Binder.clearCallingIdentity();
                            try {
                                synchronized (getLockObject()) {
                                    this.mService.clearVivoAdminData(adminReceiver, userHandle);
                                }
                                this.mService.removeActiveAdmin(adminReceiver, userHandle);
                            } finally {
                            }
                        }
                        restoreDefaultVGCPolicy(userHandle);
                        success = true;
                    } catch (Exception e2) {
                        VLog.e(VIVO_LOG_TAG, "setVivoAdmin " + e2);
                        return false;
                    }
                } finally {
                    this.mIsEmmAPI = false;
                    this.mIsRemoving = false;
                }
            }
        } catch (Exception e3) {
            VLog.e(VIVO_LOG_TAG, "setVivoAdmin failed! " + e3);
            e3.printStackTrace();
        }
        if (success && this.mCustomType == 1) {
            if (enable) {
                sendDebugWarningNotification(userHandle);
            } else {
                cancelDebugWarningNotification(userHandle);
            }
        }
        return success;
    }

    public ComponentName getVivoAdmin(int userHandle) {
        checkGetInfoPermission();
        int callingUid = Binder.getCallingUid();
        List<VivoActiveAdmin> adminList = getVivoUserData(userHandle).mVivoAdminList;
        int N = adminList.size();
        if (N > 0) {
            for (int i = 0; i < N; i++) {
                VivoActiveAdmin vivoadmin = adminList.get(i);
                if (vivoadmin.getUid() == callingUid) {
                    return adminList.get(i).mInfo.getComponent();
                }
            }
            if (isCallingFromVivoApp()) {
                return adminList.get(N - 1).mInfo.getComponent();
            }
            return null;
        }
        return null;
    }

    public List<ComponentName> getVivoAdminUncheckedLocked(int userHandle) {
        synchronized (getLockObject()) {
            VivoPolicyData policy = getVivoUserData(userHandle);
            if (policy.mVivoAdminList != null && policy.mVivoAdminList.size() > 0) {
                List<ComponentName> rtnList = new ArrayList<>();
                int N = policy.mVivoAdminList.size();
                for (int i = 0; i < N; i++) {
                    rtnList.add(policy.mVivoAdminList.get(i).mInfo.getComponent());
                }
                return rtnList;
            }
            return null;
        }
    }

    public void setVivoAdmin(ComponentName adminReceiver, int userHandle) {
        synchronized (getLockObject()) {
            long callingId = Binder.clearCallingIdentity();
            try {
                VLog.v(VIVO_LOG_TAG, "setAdmin adminReceiver = " + adminReceiver + ", user " + userHandle);
                if (getVivoActiveAdminUncheckedLocked(adminReceiver, userHandle) != null) {
                    VLog.v(VIVO_LOG_TAG, "setAdmin adminReceiver is already admin");
                    return;
                }
                VivoAdminInfo info = findVivoAdmin(adminReceiver, userHandle);
                VivoPolicyData policy = getVivoUserData(userHandle);
                VivoActiveAdmin newVivoAdmin = new VivoActiveAdmin(info);
                policy.mVivoAdminList.add(newVivoAdmin);
                policy.mVivoAdminMap.put(adminReceiver, newVivoAdmin);
                saveVivoSettingsLocked(0, userHandle);
                if (getCustomType() > 0) {
                    this.mUserManagerInternal.setDeviceManaged(true);
                }
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    public void removeVivoAdmin(ComponentName adminReceiver, int userHandle) throws Throwable {
        VivoPolicyData policy = getVivoUserData(userHandle);
        VivoActiveAdmin admin = getVivoActiveAdminUncheckedLocked(adminReceiver, userHandle);
        if (admin == null) {
            return;
        }
        VLog.v(VIVO_LOG_TAG, "removeAdmin adminReceiver = " + adminReceiver + ", user " + userHandle);
        removeOtherPolicy(adminReceiver, userHandle);
        synchronized (getLockObject()) {
            long callingId = Binder.clearCallingIdentity();
            try {
                policy.mVivoAdminList.remove(admin);
                policy.mVivoAdminMap.remove(adminReceiver);
                saveVivoSettingsLocked(0, userHandle);
                if (getCustomType() > 0) {
                    this.mUserManagerInternal.setDeviceManaged(false);
                    DeviceStateCache.getInstance().setHasProfileOwner(userHandle, false);
                }
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:103:0x0231  */
    /* JADX WARN: Removed duplicated region for block: B:113:0x0254 A[Catch: all -> 0x028c, Exception -> 0x0293, TRY_LEAVE, TryCatch #18 {all -> 0x028c, blocks: (B:70:0x0177, B:71:0x0188, B:73:0x018e, B:75:0x019a, B:76:0x01a3, B:78:0x01a9, B:80:0x01b5, B:82:0x01bb, B:97:0x0205, B:108:0x0244, B:110:0x024a, B:111:0x024e, B:113:0x0254, B:115:0x025c, B:118:0x0272, B:126:0x029e, B:130:0x02b1, B:132:0x02b7, B:133:0x02c4, B:135:0x02ca, B:140:0x02e0, B:142:0x02e6, B:143:0x02f0, B:145:0x02f6, B:147:0x02fe, B:149:0x0309, B:151:0x0312, B:152:0x031e, B:153:0x0323, B:157:0x033f, B:159:0x0347, B:160:0x0352, B:162:0x0358, B:165:0x0370, B:167:0x0374, B:169:0x037e, B:172:0x0388, B:174:0x038c, B:176:0x0396, B:179:0x03a0, B:181:0x03a4, B:84:0x01bf, B:86:0x01c7), top: B:234:0x0177 }] */
    /* JADX WARN: Removed duplicated region for block: B:126:0x029e A[Catch: all -> 0x028c, Exception -> 0x0293, TRY_ENTER, TRY_LEAVE, TryCatch #18 {all -> 0x028c, blocks: (B:70:0x0177, B:71:0x0188, B:73:0x018e, B:75:0x019a, B:76:0x01a3, B:78:0x01a9, B:80:0x01b5, B:82:0x01bb, B:97:0x0205, B:108:0x0244, B:110:0x024a, B:111:0x024e, B:113:0x0254, B:115:0x025c, B:118:0x0272, B:126:0x029e, B:130:0x02b1, B:132:0x02b7, B:133:0x02c4, B:135:0x02ca, B:140:0x02e0, B:142:0x02e6, B:143:0x02f0, B:145:0x02f6, B:147:0x02fe, B:149:0x0309, B:151:0x0312, B:152:0x031e, B:153:0x0323, B:157:0x033f, B:159:0x0347, B:160:0x0352, B:162:0x0358, B:165:0x0370, B:167:0x0374, B:169:0x037e, B:172:0x0388, B:174:0x038c, B:176:0x0396, B:179:0x03a0, B:181:0x03a4, B:84:0x01bf, B:86:0x01c7), top: B:234:0x0177 }] */
    /* JADX WARN: Removed duplicated region for block: B:129:0x02af  */
    /* JADX WARN: Removed duplicated region for block: B:145:0x02f6 A[Catch: all -> 0x028c, Exception -> 0x0293, TryCatch #18 {all -> 0x028c, blocks: (B:70:0x0177, B:71:0x0188, B:73:0x018e, B:75:0x019a, B:76:0x01a3, B:78:0x01a9, B:80:0x01b5, B:82:0x01bb, B:97:0x0205, B:108:0x0244, B:110:0x024a, B:111:0x024e, B:113:0x0254, B:115:0x025c, B:118:0x0272, B:126:0x029e, B:130:0x02b1, B:132:0x02b7, B:133:0x02c4, B:135:0x02ca, B:140:0x02e0, B:142:0x02e6, B:143:0x02f0, B:145:0x02f6, B:147:0x02fe, B:149:0x0309, B:151:0x0312, B:152:0x031e, B:153:0x0323, B:157:0x033f, B:159:0x0347, B:160:0x0352, B:162:0x0358, B:165:0x0370, B:167:0x0374, B:169:0x037e, B:172:0x0388, B:174:0x038c, B:176:0x0396, B:179:0x03a0, B:181:0x03a4, B:84:0x01bf, B:86:0x01c7), top: B:234:0x0177 }] */
    /* JADX WARN: Removed duplicated region for block: B:162:0x0358 A[Catch: all -> 0x028c, Exception -> 0x0293, TryCatch #18 {all -> 0x028c, blocks: (B:70:0x0177, B:71:0x0188, B:73:0x018e, B:75:0x019a, B:76:0x01a3, B:78:0x01a9, B:80:0x01b5, B:82:0x01bb, B:97:0x0205, B:108:0x0244, B:110:0x024a, B:111:0x024e, B:113:0x0254, B:115:0x025c, B:118:0x0272, B:126:0x029e, B:130:0x02b1, B:132:0x02b7, B:133:0x02c4, B:135:0x02ca, B:140:0x02e0, B:142:0x02e6, B:143:0x02f0, B:145:0x02f6, B:147:0x02fe, B:149:0x0309, B:151:0x0312, B:152:0x031e, B:153:0x0323, B:157:0x033f, B:159:0x0347, B:160:0x0352, B:162:0x0358, B:165:0x0370, B:167:0x0374, B:169:0x037e, B:172:0x0388, B:174:0x038c, B:176:0x0396, B:179:0x03a0, B:181:0x03a4, B:84:0x01bf, B:86:0x01c7), top: B:234:0x0177 }] */
    /* JADX WARN: Removed duplicated region for block: B:191:0x0404 A[Catch: Exception -> 0x043d, all -> 0x047d, TryCatch #8 {all -> 0x047d, blocks: (B:189:0x03fe, B:191:0x0404, B:192:0x040f, B:194:0x0419, B:195:0x041c, B:197:0x0429, B:200:0x0434, B:216:0x045c), top: B:245:0x003b }] */
    /* JADX WARN: Removed duplicated region for block: B:194:0x0419 A[Catch: Exception -> 0x043d, all -> 0x047d, TryCatch #8 {all -> 0x047d, blocks: (B:189:0x03fe, B:191:0x0404, B:192:0x040f, B:194:0x0419, B:195:0x041c, B:197:0x0429, B:200:0x0434, B:216:0x045c), top: B:245:0x003b }] */
    /* JADX WARN: Removed duplicated region for block: B:242:0x014a A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:57:0x010e A[Catch: all -> 0x0121, Exception -> 0x0127, TRY_LEAVE, TryCatch #1 {all -> 0x0121, blocks: (B:17:0x0046, B:19:0x004c, B:20:0x0059, B:22:0x005f, B:24:0x0066, B:26:0x006a, B:28:0x0072, B:33:0x0080, B:36:0x0089, B:38:0x00a1, B:40:0x00a8, B:42:0x00af, B:50:0x00d3, B:55:0x0104, B:57:0x010e), top: B:232:0x0046 }] */
    /* JADX WARN: Type inference failed for: r14v4, types: [boolean, int] */
    /* JADX WARN: Type inference failed for: r14v6 */
    /* JADX WARN: Type inference failed for: r14v7 */
    /* JADX WARN: Type inference failed for: r14v9 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void removeOtherPolicy(android.content.ComponentName r33, int r34) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 1169
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.removeOtherPolicy(android.content.ComponentName, int):void");
    }

    public boolean isVivoActiveAdmin(ComponentName adminReceiver, int userHandle) {
        boolean z;
        synchronized (getLockObject()) {
            z = getVivoActiveAdminUncheckedLocked(adminReceiver, userHandle) != null;
        }
        return z;
    }

    public boolean hasVivoActiveAdmin(int userHandle) {
        boolean z;
        synchronized (getLockObject()) {
            z = !getVivoUserData(userHandle).mVivoAdminList.isEmpty();
        }
        return z;
    }

    private VivoActiveAdmin getVivoActiveAdminUncheckedLocked(ComponentName adminReceiver, int userHandle) {
        VivoActiveAdmin vivoadmin;
        if (adminReceiver == null || (vivoadmin = getVivoUserData(userHandle).mVivoAdminMap.get(adminReceiver)) == null || !adminReceiver.getPackageName().equals(vivoadmin.mInfo.getActivityInfo().packageName) || !adminReceiver.getClassName().equals(vivoadmin.mInfo.getActivityInfo().name)) {
            return null;
        }
        return vivoadmin;
    }

    private VivoActiveAdmin getVivoActiveAdmin(ComponentName adminReceiver, int userHandle) {
        VivoActiveAdmin vivoadmin = getVivoActiveAdminUncheckedLocked(adminReceiver, userHandle);
        if (vivoadmin != null) {
            if (vivoadmin.getUid() != Binder.getCallingUid()) {
                throw new SecurityException("VivoAdmin " + adminReceiver + " is not owned by uid " + Binder.getCallingUid());
            }
            return vivoadmin;
        }
        throw new SecurityException("No active vivo admin owned by uid " + Binder.getCallingUid() + ", ComponentName:" + adminReceiver);
    }

    private VivoAdminInfo findVivoAdmin(ComponentName adminName, int userHandle) {
        ActivityInfo ai = null;
        try {
            ai = this.mIPackageManager.getReceiverInfo(adminName, 819328L, userHandle);
        } catch (RemoteException e) {
        }
        if (ai == null) {
            throw new IllegalArgumentException("Unknown admin: " + adminName);
        }
        return new VivoAdminInfo(this.mContext, ai);
    }

    public VivoPolicyData getVivoUserData(int userHandle) {
        VivoPolicyData policy;
        synchronized (getLockObject()) {
            policy = mVivoUserData.get(userHandle);
            if (policy == null) {
                policy = new VivoPolicyData(userHandle);
                mVivoUserData.append(userHandle, policy);
                loadEmmInfo(policy, userHandle);
                loadVivoSettingsLocked(policy, userHandle);
            }
        }
        return policy;
    }

    private JournaledFile makeVivoJournaledFile(int userId) {
        String base = new File(getVivoPolicyFileDirectory(userId), VivoUtils.VIVO_POLICIES_XML).getAbsolutePath();
        VLog.v(VIVO_LOG_TAG, "Opening " + base);
        return new JournaledFile(new File(base), new File(base + ".tmp"));
    }

    private void saveVivoSettingsLocked(int poId, int userHandle) {
        VLog.v(VIVO_LOG_TAG, "saveSettingsLocked userid = " + userHandle);
        VivoPolicyData policy = getVivoUserData(userHandle);
        JournaledFile journal = makeVivoJournaledFile(userHandle);
        FileOutputStream stream = null;
        long token = Binder.clearCallingIdentity();
        try {
            try {
                stream = new FileOutputStream(journal.chooseForWrite(), false);
                XmlSerializer out = new FastXmlSerializer();
                out.setOutput(stream, StandardCharsets.UTF_8.name());
                String str = null;
                out.startDocument(null, true);
                out.startTag(null, "policies");
                if (policy.mPasswordToken != 0) {
                    out.startTag(null, TAG_ADMIN_PASSWORD_TOKEN);
                    out.attribute(null, "value", Long.toString(policy.mPasswordToken));
                    out.endTag(null, TAG_ADMIN_PASSWORD_TOKEN);
                }
                int N = policy.mVivoAdminList.size();
                int i = 0;
                while (i < N) {
                    VivoActiveAdmin ap = policy.mVivoAdminList.get(i);
                    if (ap != null) {
                        out.startTag(str, "admin");
                        out.attribute(null, "name", ap.mInfo.getComponent().flattenToString());
                        ap.writeToXml(out);
                        out.endTag(null, "admin");
                    }
                    i++;
                    str = null;
                }
                out.endTag(null, "policies");
                out.endDocument();
                stream.flush();
                FileUtils.sync(stream);
                stream.close();
                journal.commit();
                sendChangedNotification(poId, userHandle);
            } catch (IOException e) {
                VLog.w(VIVO_LOG_TAG, "failed writing file", e);
                if (stream != null) {
                    try {
                        stream.close();
                    } catch (IOException e2) {
                    }
                }
                journal.rollback();
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void saveVivoSettingsLocked(int poId, int int_policy, int userHandle) {
        VLog.v(VIVO_LOG_TAG, "saveSettingsLocked userid = " + userHandle);
        VivoPolicyData policy = getVivoUserData(userHandle);
        JournaledFile journal = makeVivoJournaledFile(userHandle);
        FileOutputStream stream = null;
        long token = Binder.clearCallingIdentity();
        try {
            try {
                stream = new FileOutputStream(journal.chooseForWrite(), false);
                XmlSerializer out = new FastXmlSerializer();
                out.setOutput(stream, StandardCharsets.UTF_8.name());
                String str = null;
                out.startDocument(null, true);
                out.startTag(null, "policies");
                if (policy.mPasswordToken != 0) {
                    out.startTag(null, TAG_ADMIN_PASSWORD_TOKEN);
                    out.attribute(null, "value", Long.toString(policy.mPasswordToken));
                    out.endTag(null, TAG_ADMIN_PASSWORD_TOKEN);
                }
                int N = policy.mVivoAdminList.size();
                int i = 0;
                while (i < N) {
                    VivoActiveAdmin ap = policy.mVivoAdminList.get(i);
                    if (ap != null) {
                        out.startTag(str, "admin");
                        out.attribute(null, "name", ap.mInfo.getComponent().flattenToString());
                        ap.writeToXml(out);
                        out.endTag(null, "admin");
                    }
                    i++;
                    str = null;
                }
                out.endTag(null, "policies");
                out.endDocument();
                stream.flush();
                FileUtils.sync(stream);
                stream.close();
                journal.commit();
                sendChangedNotification(poId, int_policy, userHandle);
            } catch (IOException e) {
                VLog.w(VIVO_LOG_TAG, "failed writing file", e);
                if (stream != null) {
                    try {
                        stream.close();
                    } catch (IOException e2) {
                    }
                }
                journal.rollback();
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendChangedNotification(int poId, int userHandle) {
        Intent intent = new Intent("vivo.app.action.POLICY_MANAGER_STATE_CHANGED");
        intent.putExtra("poId", poId);
        intent.setFlags(1073741824);
        intent.addFlags(268435456);
        long token = Binder.clearCallingIdentity();
        try {
            this.mContext.sendBroadcastAsUser(intent, new UserHandle(userHandle));
            Binder.restoreCallingIdentity(token);
            this.mLocalService.notifyVivoPolicyChanged(poId);
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(token);
            throw th;
        }
    }

    private void sendChangedNotification(int poId, int int_policy, int userHandle) {
        Intent intent = new Intent("vivo.app.action.POLICY_MANAGER_STATE_CHANGED");
        intent.putExtra("poId", poId);
        intent.putExtra("policy", int_policy);
        intent.setFlags(1073741824);
        intent.addFlags(268435456);
        long token = Binder.clearCallingIdentity();
        try {
            this.mContext.sendBroadcastAsUser(intent, new UserHandle(userHandle));
            Binder.restoreCallingIdentity(token);
            this.mLocalService.notifyVivoPolicyChanged(poId);
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(token);
            throw th;
        }
    }

    /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
        jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:72:0x0155
        	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
        	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
        */
    private void loadVivoSettingsLocked(com.android.server.devicepolicy.VivoCustomDpmsImpl.VivoPolicyData r19, int r20) {
        /*
            Method dump skipped, instructions count: 453
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.loadVivoSettingsLocked(com.android.server.devicepolicy.VivoCustomDpmsImpl$VivoPolicyData, int):void");
    }

    private File getVivoPolicyFileDirectory(int userId) {
        if (userId == 0) {
            return new File("/data/system/");
        }
        return Environment.getUserSystemDirectory(userId);
    }

    public void checkCallingEmmPermission(ComponentName admin, String permission) {
        int callingUid = Binder.getCallingUid();
        int userId = UserHandle.getUserId(callingUid);
        checkCallingEmmPermission(admin, permission, userId);
    }

    private boolean isVivoCustomTool(int callingUid, int userHandle) {
        try {
            if (callingUid == this.mContext.getPackageManager().getPackageUidAsUser(CUSTOM_TOOL_NAME, userHandle)) {
                if (this.mIPackageManager.checkSignatures(VivoPermissionUtils.OS_PKG, CUSTOM_TOOL_NAME, userHandle) == 0) {
                    return true;
                }
                return false;
            }
            return false;
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "checkGetInfoPermission failed", e);
            return false;
        }
    }

    private void checkCallingEmmPermission(ComponentName admin, String permission, int userHandle) {
        int callingUid = Binder.getCallingUid();
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null && permission != null) {
                List<String> permList = getEmmPermissions(ap.mInfo.getPackageName(), userHandle);
                if (permList.contains(permission)) {
                    VLog.i(VIVO_LOG_TAG, "Admin " + admin + " have permission " + permission);
                    return;
                }
            }
            if (ap != null && isVivoCustomTool(callingUid, userHandle)) {
                VLog.i(VIVO_LOG_TAG, "custom tool have permission");
                return;
            }
            throw new SecurityException("Admin " + admin + " or the caller don't have permission " + permission);
        }
    }

    private int getCurrentForegroundUserId() {
        long callingId = Binder.clearCallingIdentity();
        try {
            try {
                return ActivityManager.getService().getCurrentUser().id;
            } catch (RemoteException e) {
                VLog.i(VIVO_LOG_TAG, "cannot get current user");
                Binder.restoreCallingIdentity(callingId);
                return 0;
            }
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    public boolean setRestrictionPolicy(ComponentName admin, int polId, int policy, int userHandle) throws Throwable {
        Preconditions.checkNotNull(admin, "ComponentName is null");
        boolean success = false;
        try {
            reportVcodeInvoke(admin, polId);
            switch (polId) {
                case 1:
                    success = setWlanPolicy(admin, polId, policy, userHandle);
                    break;
                case 2:
                case 4:
                case 6:
                case 102:
                case 104:
                case 107:
                case 108:
                case LcmProperty.DEFAULT_RGBGAIN_RATIOBLUE /* 203 */:
                case 204:
                case 402:
                case 404:
                    success = setBWPolicy(admin, polId, policy, userHandle);
                    break;
                case 3:
                case 7:
                case 13:
                case 14:
                case 15:
                case 24:
                case 26:
                case 105:
                case 201:
                case VivoAudioServiceImpl.MSG.MSG_ON_VAPC_PROCESS_BTDEVICECHANGE_EVENT /* 306 */:
                case 307:
                case 309:
                case 311:
                case 324:
                case 326:
                case 327:
                case 330:
                case 331:
                case 332:
                case 333:
                case 334:
                case 336:
                case 337:
                case 338:
                case 339:
                case 414:
                case 415:
                case 416:
                case 417:
                case 420:
                case 421:
                case 423:
                case VIVO_RESTRICTION_POLICY_TELECOM_5G_SMS /* 424 */:
                case 502:
                case 601:
                case 602:
                case 603:
                case 901:
                    success = setPolicyForbidden(admin, polId, policy, userHandle);
                    break;
                case 5:
                    success = setBluetoothPolicy(admin, polId, policy, userHandle);
                    break;
                case 9:
                    success = setUsbTransferPolicy(admin, polId, policy, userHandle);
                    break;
                case 10:
                case 16:
                case 17:
                case 18:
                case 21:
                case 22:
                case 101:
                case 103:
                case 110:
                case 112:
                case 206:
                case 207:
                case 208:
                case 209:
                case HawkeyeDisplayEnhanceController.VIVO_COLOR_MODE_GAME_GAMUT_SRGB_D72 /* 312 */:
                case HawkeyeDisplayEnhanceController.VIVO_COLOR_MODE_GAME_GAMUT_SRGB_D65 /* 313 */:
                case 315:
                case 316:
                case 317:
                case Sdr2HdrSwDisplayEnhanceController.VIVO_COLOR_MODE_VIDEO_LAYER_SDR2HDR /* 319 */:
                case 320:
                case 321:
                case 322:
                case 323:
                case 335:
                case 702:
                case 703:
                    success = setUserRestrictionPolicy(admin, polId, policy, userHandle);
                    break;
                case 11:
                    success = setUsbApPolicy(admin, polId, policy, userHandle);
                    break;
                case 12:
                    success = setUsbOtgPolicy(admin, polId, policy, userHandle);
                    break;
                case 19:
                    success = setAppLocationPolicy(admin, polId, policy, userHandle);
                    break;
                case 20:
                    success = setCameraPolicy(admin, polId, policy, userHandle);
                    break;
                case 23:
                    success = setNfcAllPolicy(admin, polId, policy, userHandle);
                    break;
                case 25:
                case 210:
                    success = setPolicy(admin, polId, policy, userHandle);
                    break;
                case 109:
                    success = setAppPermissionPolicy(admin, polId, policy, userHandle);
                    break;
                case 202:
                    success = setMobileDataPolicy(admin, polId, policy, userHandle);
                    break;
                case ProcessList.WORKING_STATE_APP_ADJ /* 205 */:
                    success = setOverrideApnPolicy(admin, polId, policy, userHandle);
                    break;
                case VivoAudioServiceImpl.MSG.MSG_ON_VAPC_STARTBTSCO_EVENT /* 301 */:
                    success = setOperationHomeKeyPolicy(admin, polId, policy, userHandle);
                    break;
                case VivoAudioServiceImpl.MSG.MSG_ON_VAPC_STOPBTSCO_EVENT /* 302 */:
                    success = setOperationBackKeyPolicy(admin, polId, policy, userHandle);
                    break;
                case VivoAudioServiceImpl.MSG.MSG_ON_VAPC_SETSPEAKERPHONE_EVENT /* 303 */:
                    success = setOperationMenuKeyPolicy(admin, polId, policy, userHandle);
                    break;
                case VivoAudioServiceImpl.MSG.MSG_ON_VAPC_TWS_RINGTONE_EVENT /* 305 */:
                    success = setOperationStatusbarPolicy(admin, polId, policy, userHandle);
                    break;
                case 310:
                    success = setOperationPowerPanelKeyPolicy(admin, polId, policy, userHandle);
                    break;
                case 314:
                    success = setScreenCapturePolicy(admin, polId, policy, userHandle);
                    break;
                case 318:
                    success = setAutoTimeOffPolicy(admin, polId, policy, userHandle);
                    break;
                case 325:
                    success = setMockLocationPolicy(admin, polId, policy, userHandle);
                    break;
                case 328:
                    success = setEyeProtectionPolicy(admin, polId, policy, userHandle);
                    break;
                case 329:
                    success = setMagazineLockPolicy(admin, polId, policy, userHandle);
                    break;
                case 341:
                    success = setPolicyTurnOn(admin, polId, policy, userHandle);
                    break;
                case 401:
                case 403:
                case 405:
                case 406:
                    success = setPolicyCombine(admin, polId, policy, userHandle);
                    break;
                case 407:
                    success = setAirplaneModePolicy(admin, polId, policy, userHandle);
                    break;
                case 408:
                    success = setPhoneCall1Policy(admin, polId, policy, userHandle);
                    break;
                case 409:
                    success = setPhoneCall2Policy(admin, polId, policy, userHandle);
                    break;
                case 410:
                    success = setPhoneSms1Policy(admin, polId, policy, userHandle);
                    break;
                case 411:
                    success = setPhoneSms2Policy(admin, polId, policy, userHandle);
                    break;
                case 412:
                    success = setPhoneMms1Policy(admin, polId, policy, userHandle);
                    break;
                case 413:
                    success = setPhoneMms2Policy(admin, polId, policy, userHandle);
                    break;
                case 418:
                    success = setTelecomMaskPermissionBwlistPolicy(admin, polId, policy, userHandle);
                    break;
                case 422:
                    success = setTelecomMaskType(admin, policy, userHandle);
                    break;
                case 701:
                    success = setUserRestrictionPolicy(admin, polId, policy, userHandle);
                    disableDoubleinstance(admin, userHandle, policy, success);
                    break;
                default:
                    VLog.w(VIVO_LOG_TAG, "Bad device polId");
                    break;
            }
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "setRestrictionPolicy failed! " + e);
            e.printStackTrace();
        }
        VLog.d(VIVO_LOG_TAG, "setRestrictionPolicy polId= " + polId + ",policy = " + policy + ",success = " + success + ",userHandle = " + userHandle + ",admin = " + (admin == null ? "null" : admin.toString()));
        return success;
    }

    /* JADX WARN: Removed duplicated region for block: B:14:0x0020  */
    /* JADX WARN: Removed duplicated region for block: B:15:0x0022 A[Catch: Exception -> 0x000f, TryCatch #0 {Exception -> 0x000f, blocks: (B:6:0x000b, B:12:0x0018, B:13:0x001d, B:30:0x0080, B:15:0x0022, B:16:0x0029, B:17:0x0030, B:18:0x0037, B:19:0x003d, B:20:0x0043, B:21:0x0049, B:22:0x004f, B:23:0x0055, B:24:0x005b, B:25:0x0061, B:26:0x0067, B:27:0x006d, B:28:0x0073, B:29:0x007a), top: B:39:0x000b }] */
    /* JADX WARN: Removed duplicated region for block: B:16:0x0029 A[Catch: Exception -> 0x000f, TryCatch #0 {Exception -> 0x000f, blocks: (B:6:0x000b, B:12:0x0018, B:13:0x001d, B:30:0x0080, B:15:0x0022, B:16:0x0029, B:17:0x0030, B:18:0x0037, B:19:0x003d, B:20:0x0043, B:21:0x0049, B:22:0x004f, B:23:0x0055, B:24:0x005b, B:25:0x0061, B:26:0x0067, B:27:0x006d, B:28:0x0073, B:29:0x007a), top: B:39:0x000b }] */
    /* JADX WARN: Removed duplicated region for block: B:17:0x0030 A[Catch: Exception -> 0x000f, TryCatch #0 {Exception -> 0x000f, blocks: (B:6:0x000b, B:12:0x0018, B:13:0x001d, B:30:0x0080, B:15:0x0022, B:16:0x0029, B:17:0x0030, B:18:0x0037, B:19:0x003d, B:20:0x0043, B:21:0x0049, B:22:0x004f, B:23:0x0055, B:24:0x005b, B:25:0x0061, B:26:0x0067, B:27:0x006d, B:28:0x0073, B:29:0x007a), top: B:39:0x000b }] */
    /* JADX WARN: Removed duplicated region for block: B:18:0x0037 A[Catch: Exception -> 0x000f, TryCatch #0 {Exception -> 0x000f, blocks: (B:6:0x000b, B:12:0x0018, B:13:0x001d, B:30:0x0080, B:15:0x0022, B:16:0x0029, B:17:0x0030, B:18:0x0037, B:19:0x003d, B:20:0x0043, B:21:0x0049, B:22:0x004f, B:23:0x0055, B:24:0x005b, B:25:0x0061, B:26:0x0067, B:27:0x006d, B:28:0x0073, B:29:0x007a), top: B:39:0x000b }] */
    /* JADX WARN: Removed duplicated region for block: B:19:0x003d A[Catch: Exception -> 0x000f, TryCatch #0 {Exception -> 0x000f, blocks: (B:6:0x000b, B:12:0x0018, B:13:0x001d, B:30:0x0080, B:15:0x0022, B:16:0x0029, B:17:0x0030, B:18:0x0037, B:19:0x003d, B:20:0x0043, B:21:0x0049, B:22:0x004f, B:23:0x0055, B:24:0x005b, B:25:0x0061, B:26:0x0067, B:27:0x006d, B:28:0x0073, B:29:0x007a), top: B:39:0x000b }] */
    /* JADX WARN: Removed duplicated region for block: B:20:0x0043 A[Catch: Exception -> 0x000f, TryCatch #0 {Exception -> 0x000f, blocks: (B:6:0x000b, B:12:0x0018, B:13:0x001d, B:30:0x0080, B:15:0x0022, B:16:0x0029, B:17:0x0030, B:18:0x0037, B:19:0x003d, B:20:0x0043, B:21:0x0049, B:22:0x004f, B:23:0x0055, B:24:0x005b, B:25:0x0061, B:26:0x0067, B:27:0x006d, B:28:0x0073, B:29:0x007a), top: B:39:0x000b }] */
    /* JADX WARN: Removed duplicated region for block: B:21:0x0049 A[Catch: Exception -> 0x000f, TryCatch #0 {Exception -> 0x000f, blocks: (B:6:0x000b, B:12:0x0018, B:13:0x001d, B:30:0x0080, B:15:0x0022, B:16:0x0029, B:17:0x0030, B:18:0x0037, B:19:0x003d, B:20:0x0043, B:21:0x0049, B:22:0x004f, B:23:0x0055, B:24:0x005b, B:25:0x0061, B:26:0x0067, B:27:0x006d, B:28:0x0073, B:29:0x007a), top: B:39:0x000b }] */
    /* JADX WARN: Removed duplicated region for block: B:22:0x004f A[Catch: Exception -> 0x000f, TryCatch #0 {Exception -> 0x000f, blocks: (B:6:0x000b, B:12:0x0018, B:13:0x001d, B:30:0x0080, B:15:0x0022, B:16:0x0029, B:17:0x0030, B:18:0x0037, B:19:0x003d, B:20:0x0043, B:21:0x0049, B:22:0x004f, B:23:0x0055, B:24:0x005b, B:25:0x0061, B:26:0x0067, B:27:0x006d, B:28:0x0073, B:29:0x007a), top: B:39:0x000b }] */
    /* JADX WARN: Removed duplicated region for block: B:23:0x0055 A[Catch: Exception -> 0x000f, TryCatch #0 {Exception -> 0x000f, blocks: (B:6:0x000b, B:12:0x0018, B:13:0x001d, B:30:0x0080, B:15:0x0022, B:16:0x0029, B:17:0x0030, B:18:0x0037, B:19:0x003d, B:20:0x0043, B:21:0x0049, B:22:0x004f, B:23:0x0055, B:24:0x005b, B:25:0x0061, B:26:0x0067, B:27:0x006d, B:28:0x0073, B:29:0x007a), top: B:39:0x000b }] */
    /* JADX WARN: Removed duplicated region for block: B:24:0x005b A[Catch: Exception -> 0x000f, TryCatch #0 {Exception -> 0x000f, blocks: (B:6:0x000b, B:12:0x0018, B:13:0x001d, B:30:0x0080, B:15:0x0022, B:16:0x0029, B:17:0x0030, B:18:0x0037, B:19:0x003d, B:20:0x0043, B:21:0x0049, B:22:0x004f, B:23:0x0055, B:24:0x005b, B:25:0x0061, B:26:0x0067, B:27:0x006d, B:28:0x0073, B:29:0x007a), top: B:39:0x000b }] */
    /* JADX WARN: Removed duplicated region for block: B:25:0x0061 A[Catch: Exception -> 0x000f, TryCatch #0 {Exception -> 0x000f, blocks: (B:6:0x000b, B:12:0x0018, B:13:0x001d, B:30:0x0080, B:15:0x0022, B:16:0x0029, B:17:0x0030, B:18:0x0037, B:19:0x003d, B:20:0x0043, B:21:0x0049, B:22:0x004f, B:23:0x0055, B:24:0x005b, B:25:0x0061, B:26:0x0067, B:27:0x006d, B:28:0x0073, B:29:0x007a), top: B:39:0x000b }] */
    /* JADX WARN: Removed duplicated region for block: B:26:0x0067 A[Catch: Exception -> 0x000f, TryCatch #0 {Exception -> 0x000f, blocks: (B:6:0x000b, B:12:0x0018, B:13:0x001d, B:30:0x0080, B:15:0x0022, B:16:0x0029, B:17:0x0030, B:18:0x0037, B:19:0x003d, B:20:0x0043, B:21:0x0049, B:22:0x004f, B:23:0x0055, B:24:0x005b, B:25:0x0061, B:26:0x0067, B:27:0x006d, B:28:0x0073, B:29:0x007a), top: B:39:0x000b }] */
    /* JADX WARN: Removed duplicated region for block: B:27:0x006d A[Catch: Exception -> 0x000f, TryCatch #0 {Exception -> 0x000f, blocks: (B:6:0x000b, B:12:0x0018, B:13:0x001d, B:30:0x0080, B:15:0x0022, B:16:0x0029, B:17:0x0030, B:18:0x0037, B:19:0x003d, B:20:0x0043, B:21:0x0049, B:22:0x004f, B:23:0x0055, B:24:0x005b, B:25:0x0061, B:26:0x0067, B:27:0x006d, B:28:0x0073, B:29:0x007a), top: B:39:0x000b }] */
    /* JADX WARN: Removed duplicated region for block: B:28:0x0073 A[Catch: Exception -> 0x000f, TryCatch #0 {Exception -> 0x000f, blocks: (B:6:0x000b, B:12:0x0018, B:13:0x001d, B:30:0x0080, B:15:0x0022, B:16:0x0029, B:17:0x0030, B:18:0x0037, B:19:0x003d, B:20:0x0043, B:21:0x0049, B:22:0x004f, B:23:0x0055, B:24:0x005b, B:25:0x0061, B:26:0x0067, B:27:0x006d, B:28:0x0073, B:29:0x007a), top: B:39:0x000b }] */
    /* JADX WARN: Removed duplicated region for block: B:29:0x007a A[Catch: Exception -> 0x000f, TryCatch #0 {Exception -> 0x000f, blocks: (B:6:0x000b, B:12:0x0018, B:13:0x001d, B:30:0x0080, B:15:0x0022, B:16:0x0029, B:17:0x0030, B:18:0x0037, B:19:0x003d, B:20:0x0043, B:21:0x0049, B:22:0x004f, B:23:0x0055, B:24:0x005b, B:25:0x0061, B:26:0x0067, B:27:0x006d, B:28:0x0073, B:29:0x007a), top: B:39:0x000b }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int getRestrictionPolicy(android.content.ComponentName r6, int r7, int r8) {
        /*
            r5 = this;
            r0 = 0
            r1 = 14
            java.lang.String r2 = "VDPMS"
            if (r1 == r7) goto L12
            r1 = 306(0x132, float:4.29E-43)
            if (r1 == r7) goto L12
            r5.checkGetInfoPermission()     // Catch: java.lang.Exception -> Lf
            goto L12
        Lf:
            r1 = move-exception
            goto L86
        L12:
            r1 = 777(0x309, float:1.089E-42)
            if (r8 == r1) goto L1d
            if (r6 != 0) goto L1d
            int r1 = r5.getCurrentForegroundUserId()     // Catch: java.lang.Exception -> Lf
            r8 = r1
        L1d:
            switch(r7) {
                case 1: goto L7a;
                case 2: goto L73;
                case 3: goto L73;
                case 4: goto L73;
                case 5: goto L6d;
                case 6: goto L73;
                case 7: goto L73;
                case 9: goto L73;
                case 10: goto L67;
                case 11: goto L73;
                case 12: goto L73;
                case 13: goto L73;
                case 14: goto L73;
                case 15: goto L73;
                case 16: goto L67;
                case 17: goto L67;
                case 18: goto L67;
                case 19: goto L61;
                case 20: goto L5b;
                case 21: goto L67;
                case 22: goto L67;
                case 23: goto L73;
                case 24: goto L73;
                case 25: goto L73;
                case 26: goto L73;
                case 101: goto L67;
                case 102: goto L55;
                case 103: goto L67;
                case 104: goto L4f;
                case 105: goto L73;
                case 106: goto L73;
                case 107: goto L73;
                case 108: goto L73;
                case 109: goto L49;
                case 110: goto L67;
                case 112: goto L67;
                case 201: goto L73;
                case 202: goto L73;
                case 203: goto L73;
                case 204: goto L73;
                case 205: goto L43;
                case 206: goto L67;
                case 207: goto L67;
                case 208: goto L67;
                case 209: goto L67;
                case 210: goto L73;
                case 301: goto L73;
                case 302: goto L73;
                case 303: goto L73;
                case 304: goto L73;
                case 305: goto L73;
                case 306: goto L73;
                case 307: goto L73;
                case 309: goto L73;
                case 310: goto L73;
                case 311: goto L73;
                case 312: goto L67;
                case 313: goto L67;
                case 314: goto L3d;
                case 315: goto L67;
                case 316: goto L67;
                case 317: goto L67;
                case 318: goto L37;
                case 319: goto L67;
                case 320: goto L67;
                case 321: goto L67;
                case 322: goto L67;
                case 323: goto L67;
                case 324: goto L73;
                case 325: goto L73;
                case 326: goto L73;
                case 327: goto L73;
                case 328: goto L30;
                case 330: goto L73;
                case 331: goto L73;
                case 332: goto L73;
                case 333: goto L73;
                case 334: goto L73;
                case 335: goto L67;
                case 336: goto L73;
                case 337: goto L73;
                case 338: goto L73;
                case 339: goto L73;
                case 341: goto L73;
                case 401: goto L73;
                case 402: goto L73;
                case 403: goto L73;
                case 404: goto L73;
                case 405: goto L73;
                case 406: goto L73;
                case 407: goto L29;
                case 408: goto L73;
                case 409: goto L73;
                case 410: goto L73;
                case 411: goto L73;
                case 412: goto L73;
                case 413: goto L73;
                case 414: goto L73;
                case 415: goto L73;
                case 416: goto L73;
                case 417: goto L73;
                case 418: goto L73;
                case 419: goto L73;
                case 420: goto L73;
                case 421: goto L73;
                case 422: goto L22;
                case 423: goto L73;
                case 424: goto L73;
                case 502: goto L73;
                case 601: goto L73;
                case 602: goto L73;
                case 603: goto L73;
                case 701: goto L67;
                case 702: goto L67;
                case 703: goto L67;
                case 901: goto L73;
                default: goto L20;
            }     // Catch: java.lang.Exception -> Lf
        L20:
            goto L80
        L22:
            int r1 = r5.getTelecomMaskType(r6, r8)     // Catch: java.lang.Exception -> Lf
            r0 = r1
            goto L85
        L29:
            int r1 = r5.getAirplaneModePolicy(r6, r8)     // Catch: java.lang.Exception -> Lf
            r0 = r1
            goto L85
        L30:
            int r1 = r5.getEyeProtectionPolicy(r6, r8)     // Catch: java.lang.Exception -> Lf
            r0 = r1
            goto L85
        L37:
            int r1 = r5.getAutoTimeOffPolicy(r6, r8)     // Catch: java.lang.Exception -> Lf
            r0 = r1
            goto L85
        L3d:
            int r1 = r5.getScreenCapturePolicy(r6, r8)     // Catch: java.lang.Exception -> Lf
            r0 = r1
            goto L85
        L43:
            int r1 = r5.getOverrideApnPolicy(r6, r8)     // Catch: java.lang.Exception -> Lf
            r0 = r1
            goto L85
        L49:
            int r1 = r5.getAppPermissionPolicy(r6, r8)     // Catch: java.lang.Exception -> Lf
            r0 = r1
            goto L85
        L4f:
            int r1 = r5.getAppUnInstallBWPolicy(r6, r7, r8)     // Catch: java.lang.Exception -> Lf
            r0 = r1
            goto L85
        L55:
            int r1 = r5.getAppInstallBWPolicy(r6, r7, r8)     // Catch: java.lang.Exception -> Lf
            r0 = r1
            goto L85
        L5b:
            int r1 = r5.getCameraPolicy(r6, r8)     // Catch: java.lang.Exception -> Lf
            r0 = r1
            goto L85
        L61:
            int r1 = r5.getAppLocationPolicy(r6, r8)     // Catch: java.lang.Exception -> Lf
            r0 = r1
            goto L85
        L67:
            int r1 = r5.getUserRestrictionPolicy(r6, r7, r8)     // Catch: java.lang.Exception -> Lf
            r0 = r1
            goto L85
        L6d:
            int r1 = r5.getBluetoothPolicy(r6, r8)     // Catch: java.lang.Exception -> Lf
            r0 = r1
            goto L85
        L73:
            r1 = 0
            int r1 = r5.getIntPolicy(r6, r7, r8, r1)     // Catch: java.lang.Exception -> Lf
            r0 = r1
            goto L85
        L7a:
            int r1 = r5.getWlanPolicy(r6, r8)     // Catch: java.lang.Exception -> Lf
            r0 = r1
            goto L85
        L80:
            java.lang.String r1 = "Bad device polId"
            com.vivo.common.utils.VLog.w(r2, r1)     // Catch: java.lang.Exception -> Lf
        L85:
            goto La0
        L86:
            java.lang.StringBuilder r3 = new java.lang.StringBuilder
            r3.<init>()
            java.lang.String r4 = "getRestrictionPolicy failed! "
            java.lang.StringBuilder r3 = r3.append(r4)
            java.lang.StringBuilder r3 = r3.append(r1)
            java.lang.String r3 = r3.toString()
            com.vivo.common.utils.VLog.e(r2, r3)
            r1.printStackTrace()
        La0:
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            java.lang.String r3 = "getRestrictionPolicy polId= "
            java.lang.StringBuilder r1 = r1.append(r3)
            java.lang.StringBuilder r1 = r1.append(r7)
            java.lang.String r3 = ",policy = "
            java.lang.StringBuilder r1 = r1.append(r3)
            java.lang.StringBuilder r1 = r1.append(r0)
            java.lang.String r3 = ",userHandle = "
            java.lang.StringBuilder r1 = r1.append(r3)
            java.lang.StringBuilder r1 = r1.append(r8)
            java.lang.String r3 = ",admin = "
            java.lang.StringBuilder r1 = r1.append(r3)
            if (r6 != 0) goto Ld0
            java.lang.String r3 = "null"
            goto Ld4
        Ld0:
            java.lang.String r3 = r6.toString()
        Ld4:
            java.lang.StringBuilder r1 = r1.append(r3)
            java.lang.String r1 = r1.toString()
            com.vivo.common.utils.VLog.d(r2, r1)
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.getRestrictionPolicy(android.content.ComponentName, int, int):int");
    }

    public boolean setRestrictionInfoList(ComponentName admin, int listId, List<String> keys, boolean isAdd, int userHandle) throws Throwable {
        Preconditions.checkNotNull(admin, "ComponentName is null");
        boolean success = false;
        try {
            reportVcodeInvoke(admin, listId);
            switch (listId) {
                case 1001:
                case 1002:
                case 1003:
                case 1004:
                case 1005:
                case 1006:
                case 1101:
                case 1102:
                case 1103:
                case 1104:
                case 1201:
                case 1202:
                case 1203:
                case 1204:
                case 1205:
                case 1301:
                case 1302:
                case 1303:
                case 1304:
                case 1504:
                case 1508:
                case 1512:
                    success = setBWList(admin, listId, keys, isAdd, userHandle);
                    break;
                case 1106:
                case 1107:
                case 1110:
                    success = setAppMeteredDataBWList(admin, listId, keys, isAdd, userHandle);
                    break;
                case 1108:
                case 1109:
                case 1111:
                    success = setAppWlanDataBWList(admin, listId, keys, isAdd, userHandle);
                    break;
                case 1305:
                case 1306:
                    success = setPhoneMaskPermissionBWList(admin, listId, keys, isAdd, userHandle);
                    break;
                case VivoSplitScreenManagerService.VIVO_RESTRICTION_LIST_APP_DISABLED_APP /* 1501 */:
                    success = setAppDisabledAppList(admin, listId, keys, isAdd, userHandle);
                    break;
                case 1502:
                    success = setAppDisallowedLaunchList(admin, listId, keys, isAdd, userHandle);
                    break;
                case 1503:
                    success = setAppPersistentAppList(admin, listId, keys, isAdd, userHandle);
                    break;
                case 1509:
                    success = setAppPermissionWhiteList(admin, listId, keys, isAdd, userHandle);
                    break;
                case 1510:
                    success = setAppAlarmWhiteList(admin, listId, keys, isAdd, userHandle);
                    break;
                default:
                    VLog.w(VIVO_LOG_TAG, "Bad device listId");
                    break;
            }
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "setRestrictionInfoList failed! " + e);
            e.printStackTrace();
        }
        VLog.d(VIVO_LOG_TAG, "setRestrictionInfoList listId= " + listId + ",isAdd = " + isAdd + ",success = " + success + ",userHandle = " + userHandle + ",admin = " + (admin == null ? "null" : admin.toString()));
        return success;
    }

    public List<String> getRestrictionInfoList(ComponentName admin, int listId, int userHandle) {
        List<String> result = null;
        try {
            checkGetInfoPermission();
            if (userHandle != 777 && admin == null) {
                userHandle = getCurrentForegroundUserId();
            }
            switch (listId) {
                case 1001:
                case 1002:
                case 1003:
                case 1004:
                case 1005:
                case 1006:
                case 1104:
                case 1106:
                case 1107:
                case 1108:
                case 1109:
                case 1110:
                case 1111:
                case 1201:
                case 1202:
                case 1203:
                case 1204:
                case 1205:
                case 1301:
                case 1302:
                case 1303:
                case 1304:
                case 1305:
                case 1306:
                case 1502:
                case 1504:
                case 1508:
                case 1510:
                case 1511:
                case 1512:
                case 3215:
                    result = getListStringPolicy(admin, listId, userHandle, false);
                    break;
                case 1101:
                    result = getAppInstallBList(admin, listId, userHandle);
                    break;
                case 1102:
                    result = getAppInstallWList(admin, listId, userHandle);
                    break;
                case 1103:
                    result = getAppUnInstallBList(admin, listId, userHandle);
                    break;
                case VivoSplitScreenManagerService.VIVO_RESTRICTION_LIST_APP_DISABLED_APP /* 1501 */:
                    result = getAppDisabledAppList(admin, listId, userHandle);
                    break;
                case 1503:
                    result = getAppPersistentAppList(admin, listId, userHandle);
                    break;
                case 1509:
                    result = getAppPermissionWhiteList(admin, listId, userHandle);
                    break;
                default:
                    VLog.w(VIVO_LOG_TAG, "Bad device listId");
                    break;
            }
            VLog.d(VIVO_LOG_TAG, "getRestrictionInfoList listId= " + listId + ",result = " + ((result == null || result.isEmpty()) ? "" : String.join(VivoWmsFoldUiUtil.COMMA_SEPARATOR, result)) + ",userHandle = " + userHandle + ",admin = " + (admin == null ? "null" : admin.toString()));
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "getRestrictionInfoList failed! " + e);
            e.printStackTrace();
        }
        return result;
    }

    public boolean invokeDeviceTransaction(ComponentName admin, int transId, Bundle data, int userHandle) throws Throwable {
        boolean success = false;
        try {
            reportVcodeInvoke(admin, transId);
            switch (transId) {
                case 111:
                    success = clearAppData(admin, data, userHandle);
                    break;
                case 340:
                    success = setNavigationBarPolicy(admin, data, userHandle);
                    break;
                case 419:
                    success = setTelecomPINLock(admin, transId, data, userHandle);
                    break;
                case 2001:
                    success = setWlanConfigurations(admin, data, userHandle);
                    break;
                case VivoBusCcAnchor.VIVO_AUDIO_MM_EVENTTYPE /* 2006 */:
                    success = delWlanConfigurations(admin, data, userHandle);
                    break;
                case VtsVcdMonitor.VTS_NL_AGGREGATE_EVENT /* 3002 */:
                    success = silentUnInstallPackage(admin, data, userHandle);
                    break;
                case VtsVcdMonitor.VTS_NL_RESET_INFO_EVENT /* 3003 */:
                    success = killProcess(admin, data, userHandle);
                    break;
                case VtsVcdMonitor.VTS_NL_DISCREEN_INTERFERENCE_ABN_EVENT /* 3004 */:
                    success = forceStopPackage(admin, data, userHandle);
                    break;
                case VtsVcdMonitor.VTS_NL_ELECTRICITY_ABN_EVENT /* 3006 */:
                    success = setSystemPermission(admin, transId, data, userHandle);
                    break;
                case VtsVcdMonitor.VTS_NL_WATER_DATA_STATE /* 3008 */:
                case VtsVcdMonitor.VTS_NL_VCODE_VENDOR_CFG_REPORT /* 3009 */:
                case VtsVcdMonitor.VTS_NL_VCODE_LGM_DATA_REPORT /* 3010 */:
                case VtsVcdMonitor.VTS_NL_VCODE_INPUT_METHED_CANCEL /* 3011 */:
                case VtsVcdMonitor.VTS_NL_VCODE_THP_NORMAL_DATA /* 3012 */:
                case VtsVcdMonitor.VTS_NL_VCODE_DATATYPE_ERROR /* 3013 */:
                    success = setDefaultApp(admin, transId, data, userHandle);
                    break;
                case 3020:
                    success = setComponentEnabledSetting(admin, transId, data, userHandle);
                    break;
                case 3021:
                    success = clearBackgroundApps(admin, data, userHandle);
                    break;
                case 3022:
                    success = setLockTaskFeatures(admin, data, userHandle);
                    break;
                case 3023:
                    success = setLockTaskPackages(admin, data, userHandle);
                    break;
                case 3024:
                    success = isLockTaskPermitted(admin, data, userHandle);
                    break;
                case 3025:
                    success = startLockApp(admin, transId, data, userHandle);
                    break;
                case 3101:
                    success = addVpnProfile(admin, data, userHandle);
                    break;
                case 3102:
                    success = delVpnProfile(admin, data, userHandle);
                    break;
                case 3106:
                    success = updateOverrideApn(admin, data, userHandle);
                    break;
                case 3108:
                    success = removeOverrideApn(admin, data, userHandle);
                    break;
                case 3109:
                    success = setAlwaysOnVpnPackage(admin, data, userHandle);
                    break;
                case 3111:
                    success = setCurrentApn(admin, transId, data, userHandle);
                    break;
                case 3115:
                    success = deleteApn(admin, transId, data, userHandle);
                    break;
                case 3201:
                    success = shutDown(admin, userHandle);
                    break;
                case 3204:
                    success = operationFormatSDCard(admin, transId, data, userHandle);
                    break;
                case 3205:
                    success = reboot(admin, userHandle);
                    break;
                case 3206:
                    success = wipeData(admin, data, userHandle);
                    break;
                case 3207:
                    success = setVolumeLongPressPolicy(admin, transId, data, userHandle);
                    break;
                case 3209:
                    success = setAppNotification(admin, transId, data, userHandle);
                    break;
                case 3210:
                    success = setOperationAiKeyPolicy(admin, transId, data, userHandle);
                    break;
                case 3211:
                    success = setSysTime(admin, transId, data, userHandle);
                    break;
                case 3212:
                    success = setDesktopWallpaper(admin, transId, data, userHandle);
                    break;
                case 3213:
                    success = setLockWallpaper(admin, transId, data, userHandle);
                    break;
                case 3215:
                    success = setCustomSettingsMenu(admin, transId, data, userHandle);
                    break;
                case 3216:
                case 3217:
                case 3218:
                    success = setSettingProvider(admin, transId, data, userHandle);
                    break;
                case 3219:
                    success = setSystemLanguage(admin, data, userHandle);
                    break;
                case 3220:
                    success = setFontSize(admin, data, userHandle);
                    break;
                case 3221:
                    success = resetApn(admin, userHandle);
                    break;
                case 3223:
                    success = setScreenRefreshRate(admin, data, userHandle);
                    break;
                case 3224:
                    success = setScreenOn(admin, data, userHandle);
                    break;
                case 3225:
                    success = clearAllPolicy(admin, userHandle);
                    break;
                case 3301:
                case 3302:
                    success = setDeviceOwner(admin, transId, data, userHandle);
                    break;
                case 3304:
                case 3305:
                    success = setProfileOwner(admin, transId, data, userHandle);
                    break;
                case 3308:
                    success = setAdminAccessibilityService(admin, transId, data, userHandle);
                    break;
                case 3309:
                    success = setAdminDeviceAdmin(admin, transId, data, userHandle);
                    break;
                case 3310:
                    success = isAccessibilityServicePermitted(admin, transId, data, userHandle);
                    break;
                case 3312:
                    success = setOrganizationName(admin, data, userHandle);
                    break;
                case 3313:
                    success = setPermittedAccessibilityServices(admin, data, userHandle);
                    break;
                case 3400:
                    success = setTelecomEndCall(admin, transId, data, userHandle);
                    break;
                case 3401:
                    success = setTelecomAnswerCall(admin, transId, data, userHandle);
                    break;
                case 3402:
                    success = setTelecomCallNum(admin, transId, data, userHandle);
                    break;
                case 3403:
                    success = setTelecomSMSNum(admin, transId, data, userHandle);
                    break;
                case 3602:
                    success = lockNow(admin, data, userHandle);
                    break;
                case 3603:
                    success = setResetPasswordToken(admin, transId, data, userHandle);
                    break;
                case 3604:
                    success = clearResetPasswordToken(admin, transId, data, userHandle);
                    break;
                case 3606:
                    success = resetPasswordWithToken(admin, data, userHandle);
                    break;
                case 3607:
                    success = setMaximumTimeToLock(admin, data, userHandle);
                    break;
                case 3609:
                    success = setRequiredStrongAuthTimeout(admin, data, userHandle);
                    break;
                case 3611:
                    success = setPasswordExpirationTimeout(admin, data, userHandle);
                    break;
                case 3613:
                    success = setPasswordQuality(admin, data, userHandle);
                    break;
                case 3615:
                    success = setKeyguardDisabledFeatures(admin, data, userHandle);
                    break;
                default:
                    VLog.w(VIVO_LOG_TAG, "Bad device transId");
                    break;
            }
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "invokeDeviceTransaction failed! " + e);
            e.printStackTrace();
        }
        VLog.d(VIVO_LOG_TAG, "invokeDeviceTransaction transId= " + transId + ",success = " + success + ",userHandle = " + userHandle + ",admin = " + (admin == null ? "null" : admin.toString()));
        return success;
    }

    public Bundle getInfoDeviceTransaction(ComponentName admin, int transId, Bundle data, int userHandle) {
        VLog.d(VIVO_LOG_TAG, "getInfoDeviceTransaction transId= " + transId + ",userHandle = " + userHandle + ",admin = " + (admin == null ? "null" : admin.toString()));
        if (3315 != transId) {
            try {
                checkGetInfoPermission();
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "getInfoDeviceTransaction failed! " + e);
                e.printStackTrace();
                return null;
            }
        }
        if (userHandle != 777 && admin == null) {
            userHandle = getCurrentForegroundUserId();
        }
        switch (transId) {
            case 308:
                return captureScreen(admin, userHandle);
            case VivoSubsystemCrashAnchor.VIVO_AUDIO_MM_EVENTTYPE /* 2002 */:
                return getWlanConfigurations(admin, userHandle);
            case VivoSubsystemPcmAnchor.VIVO_AUDIO_MM_EVENTTYPE /* 2005 */:
                return getWifiMacAddress(admin, userHandle);
            case VtsVcdMonitor.VTS_NL_DIFF_JITTER_ABN_EVENT /* 3005 */:
                return getRunningAppProcesses(admin, userHandle);
            case VtsVcdMonitor.VTS_NL_WATER_DATA_STATE /* 3008 */:
            case VtsVcdMonitor.VTS_NL_VCODE_VENDOR_CFG_REPORT /* 3009 */:
            case VtsVcdMonitor.VTS_NL_VCODE_LGM_DATA_REPORT /* 3010 */:
            case VtsVcdMonitor.VTS_NL_VCODE_INPUT_METHED_CANCEL /* 3011 */:
            case VtsVcdMonitor.VTS_NL_VCODE_THP_NORMAL_DATA /* 3012 */:
            case VtsVcdMonitor.VTS_NL_VCODE_DATATYPE_ERROR /* 3013 */:
                return getDefaultApp(admin, transId, userHandle);
            case 3022:
                return getLockTaskFeatures(admin, userHandle);
            case 3023:
                return getLockTaskPackages(admin, userHandle);
            case 3026:
                return getAppRuntime(admin, userHandle);
            case 3027:
                return getAppPowerState(admin, userHandle);
            case 3103:
                return getVpnProfile(admin, userHandle);
            case 3104:
                return getNetworkAppTrafficBytes(admin, transId, data, userHandle);
            case 3105:
                return addOverrideApn(admin, data, userHandle);
            case 3107:
                return getOverrideApns(admin, userHandle);
            case 3110:
                return getAlwaysOnVpnPackage(admin, userHandle);
            case 3112:
                return getCurrentApn(admin, userHandle);
            case 3113:
                return getApnInfo(admin, data, userHandle);
            case 3114:
                return getApnList(admin, userHandle);
            case 3116:
                return addApn(admin, transId, data, userHandle);
            case 3207:
                return getVolumeLongPressPolicy(admin, userHandle);
            case 3208:
                return getBrowserHistory(admin, userHandle);
            case 3209:
                return getAppNotification(admin, data, userHandle);
            case 3210:
                return getOperationAiKeyPolicy(admin, userHandle);
            case 3214:
                return getTopAppPackage(admin, userHandle);
            case 3224:
                return getScreenOn(admin, userHandle);
            case 3303:
                return getDeviceOwnerInfo(userHandle);
            case 3306:
                return getProfileOwnerInfo(userHandle);
            case 3307:
                return getOrganizationName();
            case 3308:
                return getAdminAccessibilityService(admin, transId, data, userHandle);
            case 3311:
                return getPermittedAccessibilityServicesForUser(admin, transId, data, userHandle);
            case 3314:
                return getPermittedAccessibilityServices(admin, userHandle);
            case 3315:
                return getSdkInfo(admin, userHandle);
            case 3316:
                return getDeviceInfo(admin, userHandle);
            case 3402:
                return getTelecomCallNum(admin, data, userHandle);
            case 3403:
                return getTelecomSMSNum(admin, data, userHandle);
            case 3501:
                return getRomVersionInfo(admin, userHandle);
            case 3601:
                return isDeviceRoot(admin, userHandle);
            case 3605:
                return isResetPasswordTokenActive(admin, userHandle);
            case 3608:
                return getMaximumTimeToLock(admin, userHandle);
            case 3610:
                return getRequiredStrongAuthTimeout(admin, userHandle);
            case 3612:
                return getPasswordExpirationTimeout(admin, userHandle);
            case 3614:
                return getPasswordQuality(admin, userHandle);
            case 3616:
                return getKeyguardDisabledFeatures(admin, userHandle);
            default:
                VLog.w(VIVO_LOG_TAG, "Bad device transId");
                return null;
        }
    }

    public void reportExceptionInfo(int infoId, Bundle data, int userHandle) throws Throwable {
        String pkgName;
        Throwable th;
        Exception e;
        int i = userHandle;
        VLog.w(VIVO_LOG_TAG, "reportExceptionInfo id = " + infoId);
        if (getCustomType() <= 0 || this.mIsOverseas) {
            VLog.e(VIVO_LOG_TAG, "reportExceptionInfo CustomType:" + getCustomType() + ", isOvs:" + this.mIsOverseas);
            return;
        }
        if (data == null || (pkgName = data.getString(BRING_UP_PKGNAME)) == null || VIVO_MDM_NAME.equals(pkgName)) {
            return;
        }
        checkGetInfoPermission();
        int i2 = 1;
        List<String> pkgs = getListStringPolicy(null, 1503, i, true);
        if (pkgs != null && pkgs.contains(pkgName)) {
            VivoPolicyData policy = getVivoUserData(i);
            synchronized (getLockObject()) {
                char c = 0;
                try {
                    try {
                        switch (infoId) {
                            case 1503:
                            case 4000:
                                try {
                                    double num = data.getDouble("state_double");
                                    boolean isKilled = data.getBoolean("state_boolean");
                                    VLog.w(VIVO_LOG_TAG, "reportExceptionInfo power pkgName = " + pkgName + ", num = " + num + ", isKilled = " + isKilled);
                                    if (policy != null) {
                                        if (policy.mPowerExceptionInfolist == null) {
                                            policy.mPowerExceptionInfolist = new ArrayList();
                                        }
                                        String info = pkgName + VivoWmsFoldUiUtil.COLON_SEPARATOR + String.valueOf(num) + VivoWmsFoldUiUtil.COLON_SEPARATOR + (isKilled ? "1" : "0");
                                        if (policy.mPowerExceptionInfolist.size() == 0) {
                                            policy.mPowerExceptionInfolist.add(info + ":1");
                                        } else {
                                            int i3 = 0;
                                            while (true) {
                                                if (i3 < policy.mPowerExceptionInfolist.size()) {
                                                    try {
                                                        String[] oldInfos = policy.mPowerExceptionInfolist.get(i3).split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                                                        if (pkgName.equals(oldInfos[0])) {
                                                            double average_old = Double.parseDouble(oldInfos[1]);
                                                            int count_old = Integer.parseInt(oldInfos[3]);
                                                            double average_new = ((count_old * average_old) + num) / (count_old + 1);
                                                            String isKilled_new = isKilled ? "1" : oldInfos[2];
                                                            String info_new = pkgName + VivoWmsFoldUiUtil.COLON_SEPARATOR + String.valueOf(average_new) + VivoWmsFoldUiUtil.COLON_SEPARATOR + isKilled_new + VivoWmsFoldUiUtil.COLON_SEPARATOR + String.valueOf(count_old + 1);
                                                            policy.mPowerExceptionInfolist.set(i3, info_new);
                                                        } else {
                                                            try {
                                                                List<String> pkgs2 = pkgs;
                                                                double num2 = num;
                                                                if (i3 == policy.mPowerExceptionInfolist.size() - 1) {
                                                                    policy.mPowerExceptionInfolist.add(info + ":1");
                                                                }
                                                                i3++;
                                                                i = userHandle;
                                                                pkgs = pkgs2;
                                                                num = num2;
                                                            } catch (Exception e2) {
                                                                e = e2;
                                                                e = e;
                                                                e.printStackTrace();
                                                                return;
                                                            } catch (Throwable th2) {
                                                                th = th2;
                                                                th = th;
                                                                throw th;
                                                            }
                                                        }
                                                    } catch (Exception e3) {
                                                        e = e3;
                                                        e = e;
                                                        e.printStackTrace();
                                                        return;
                                                    } catch (Throwable th3) {
                                                        th = th3;
                                                        th = th;
                                                        throw th;
                                                    }
                                                }
                                            }
                                        }
                                        try {
                                            saveEmmInfo(policy, userHandle);
                                        } catch (Exception e4) {
                                            e = e4;
                                            e = e;
                                            e.printStackTrace();
                                            return;
                                        }
                                    }
                                    return;
                                } catch (Exception e5) {
                                    e = e5;
                                } catch (Throwable th4) {
                                    th = th4;
                                }
                            case 4001:
                                long time = data.getLong("state_long");
                                VLog.w(VIVO_LOG_TAG, "reportExceptionInfo wakelock pkgName = " + pkgName + ", time = " + time);
                                if (policy != null) {
                                    if (policy.mWakeLockExceptionInfolist == null) {
                                        policy.mWakeLockExceptionInfolist = new ArrayList();
                                    }
                                    if (policy.mWakeLockExceptionInfolist.size() == 0) {
                                        policy.mWakeLockExceptionInfolist.add(pkgName + VivoWmsFoldUiUtil.COLON_SEPARATOR + String.valueOf(time));
                                    } else {
                                        int i4 = 0;
                                        while (true) {
                                            if (i4 < policy.mWakeLockExceptionInfolist.size()) {
                                                String[] oldInfos2 = policy.mWakeLockExceptionInfolist.get(i4).split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                                                if (pkgName.equals(oldInfos2[c])) {
                                                    long time_old = Long.parseLong(oldInfos2[i2]);
                                                    String info_new2 = pkgName + VivoWmsFoldUiUtil.COLON_SEPARATOR + String.valueOf(time_old + time);
                                                    policy.mWakeLockExceptionInfolist.set(i4, info_new2);
                                                } else {
                                                    if (i4 == policy.mWakeLockExceptionInfolist.size() - i2) {
                                                        policy.mWakeLockExceptionInfolist.add(pkgName + VivoWmsFoldUiUtil.COLON_SEPARATOR + String.valueOf(time));
                                                    }
                                                    i4++;
                                                    i2 = 1;
                                                    c = 0;
                                                }
                                            }
                                        }
                                    }
                                    saveEmmInfo(policy, i);
                                }
                                return;
                            case 4002:
                                VLog.w(VIVO_LOG_TAG, "reportExceptionInfo location pkgName = " + pkgName);
                                if (policy != null) {
                                    if (policy.mLocationExceptionInfolist == null) {
                                        policy.mLocationExceptionInfolist = new ArrayList();
                                    }
                                    if (policy.mLocationExceptionInfolist.size() == 0) {
                                        policy.mLocationExceptionInfolist.add(pkgName + ":1");
                                    } else {
                                        int i5 = 0;
                                        while (true) {
                                            if (i5 < policy.mLocationExceptionInfolist.size()) {
                                                String[] oldInfos3 = policy.mLocationExceptionInfolist.get(i5).split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                                                if (pkgName.equals(oldInfos3[0])) {
                                                    String info_new3 = pkgName + VivoWmsFoldUiUtil.COLON_SEPARATOR + String.valueOf(Integer.parseInt(oldInfos3[1]) + 1);
                                                    policy.mLocationExceptionInfolist.set(i5, info_new3);
                                                } else {
                                                    if (i5 == policy.mLocationExceptionInfolist.size() - 1) {
                                                        policy.mLocationExceptionInfolist.add(pkgName + ":1");
                                                    }
                                                    i5++;
                                                }
                                            }
                                        }
                                    }
                                    saveEmmInfo(policy, i);
                                }
                                return;
                            case 4003:
                                VLog.w(VIVO_LOG_TAG, "reportExceptionInfo alarm pkgName = " + pkgName);
                                if (policy != null) {
                                    if (policy.mAlarmExceptionInfolist == null) {
                                        policy.mAlarmExceptionInfolist = new ArrayList();
                                    }
                                    if (policy.mAlarmExceptionInfolist.size() == 0) {
                                        policy.mAlarmExceptionInfolist.add(pkgName + ":1");
                                    } else {
                                        int i6 = 0;
                                        while (true) {
                                            if (i6 < policy.mAlarmExceptionInfolist.size()) {
                                                String[] oldInfos4 = policy.mAlarmExceptionInfolist.get(i6).split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                                                if (pkgName.equals(oldInfos4[0])) {
                                                    String info_new4 = pkgName + VivoWmsFoldUiUtil.COLON_SEPARATOR + String.valueOf(Integer.parseInt(oldInfos4[1]) + 1);
                                                    policy.mAlarmExceptionInfolist.set(i6, info_new4);
                                                } else {
                                                    if (i6 == policy.mAlarmExceptionInfolist.size() - 1) {
                                                        policy.mAlarmExceptionInfolist.add(pkgName + ":1");
                                                    }
                                                    i6++;
                                                }
                                            }
                                        }
                                    }
                                    saveEmmInfo(policy, i);
                                }
                                return;
                            case VtsVcdMonitor.VTS_NL_VCODE_UNEXPECT_RESET_EVENT /* 4004 */:
                                VLog.w(VIVO_LOG_TAG, "reportExceptionInfo crash pkgName = " + pkgName);
                                int type = data.getInt("state_int");
                                reportVcodeException(pkgName, type);
                                return;
                            default:
                                return;
                        }
                    } catch (Exception e6) {
                        e = e6;
                    } catch (Throwable th5) {
                        th = th5;
                    }
                } catch (Throwable th6) {
                    th = th6;
                }
            }
        }
    }

    public List<String> getExceptionInfo(int userHandle) {
        List<String> infoList = new ArrayList<>();
        synchronized (getLockObject()) {
            VivoPolicyData policy = getVivoUserData(userHandle);
            if (policy.mPowerExceptionInfolist != null && policy.mPowerExceptionInfolist.size() > 0) {
                for (String s : policy.mPowerExceptionInfolist) {
                    String info = "power:" + s;
                    infoList.add(info);
                }
            }
            if (policy.mAlarmExceptionInfolist != null && policy.mAlarmExceptionInfolist.size() > 0) {
                for (String s2 : policy.mAlarmExceptionInfolist) {
                    String info2 = "alarm:" + s2;
                    infoList.add(info2);
                }
            }
            if (policy.mLocationExceptionInfolist != null && policy.mLocationExceptionInfolist.size() > 0) {
                for (String s3 : policy.mLocationExceptionInfolist) {
                    String info3 = "location:" + s3;
                    infoList.add(info3);
                }
            }
            if (policy.mWakeLockExceptionInfolist != null && policy.mWakeLockExceptionInfolist.size() > 0) {
                for (String s4 : policy.mWakeLockExceptionInfolist) {
                    String info4 = "wakelock:" + s4;
                    infoList.add(info4);
                }
            }
        }
        return infoList;
    }

    private boolean setWlanPolicy(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_WLAN, userHandle);
        if (policy != 0 && policy != 1 && policy != 2 && policy != 6 && policy != 5) {
            throw new IllegalArgumentException("IllegalArgumentException: input is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            int wlanPolicy = getIntPolicy(admin, polId, userHandle, false);
            if (wlanPolicy != policy) {
                if (!isAllowSetPolicy(admin, polId, userHandle)) {
                    return false;
                }
                long callingId = Binder.clearCallingIdentity();
                try {
                    WifiManager mWifiManager = (WifiManager) this.mContext.getSystemService("wifi");
                    try {
                        if (policy == 5 && (wlanPolicy == 0 || wlanPolicy == 6)) {
                            if (!mWifiManager.isWifiEnabled()) {
                                mWifiManager.setWifiEnabled(true);
                            }
                        } else if (policy == 6 && (wlanPolicy == 0 || wlanPolicy == 5)) {
                            if (mWifiManager.isWifiEnabled()) {
                                mWifiManager.setWifiEnabled(false);
                            }
                        } else if (policy == 1) {
                            if (mWifiManager.isWifiEnabled()) {
                                mWifiManager.setWifiEnabled(false);
                            }
                        } else if (policy != 2) {
                            if (policy != 0) {
                                Binder.restoreCallingIdentity(callingId);
                                return false;
                            }
                            Binder.restoreCallingIdentity(callingId);
                            saveIntPolicy(admin, polId, policy, userHandle, 1, false);
                        } else if (!mWifiManager.isWifiEnabled()) {
                            mWifiManager.setWifiEnabled(true);
                        }
                        Binder.restoreCallingIdentity(callingId);
                        saveIntPolicy(admin, polId, policy, userHandle, 1, false);
                    } catch (Exception e) {
                        e = e;
                        try {
                            e.printStackTrace();
                            Binder.restoreCallingIdentity(callingId);
                            return false;
                        } catch (Throwable th) {
                            e = th;
                            Binder.restoreCallingIdentity(callingId);
                            throw e;
                        }
                    } catch (Throwable th2) {
                        e = th2;
                        Binder.restoreCallingIdentity(callingId);
                        throw e;
                    }
                } catch (Exception e2) {
                    e = e2;
                } catch (Throwable th3) {
                    e = th3;
                }
            }
            return true;
        }
    }

    private int getWlanPolicy(ComponentName admin, int userHandle) {
        WifiManager mWifiManager;
        int wlanPolicy = getIntPolicy(admin, 1, userHandle, false);
        if (this.mWifiPolicy != 0) {
            wlanPolicy = this.mWifiPolicy;
        }
        if ((wlanPolicy == 5 || wlanPolicy == 6) && this.mIsBootCompleted && (mWifiManager = (WifiManager) this.mContext.getSystemService("wifi")) != null) {
            return mWifiManager.isWifiEnabled() ? 5 : 6;
        }
        if (userHandle == this.mDefaultPolicyUser) {
            setDefaultWlanPolicy(wlanPolicy);
        }
        return wlanPolicy;
    }

    private boolean setWlanConfigurations(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_WLAN, userHandle);
        if (data == null || data.getSize() == 0) {
            throw new IllegalArgumentException("IllegalArgumentException: input is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            long callingId = Binder.clearCallingIdentity();
            try {
                ArrayList<WifiConfiguration> arrayList = data.getParcelableArrayList("wificonfig");
                if (arrayList.isEmpty()) {
                    throw new IllegalArgumentException("IllegalArgumentException:setWlanConfigurations is illegal!");
                }
                WifiManager mWifiManager = (WifiManager) this.mContext.getSystemService("wifi");
                Iterator<WifiConfiguration> it = arrayList.iterator();
                while (it.hasNext()) {
                    WifiConfiguration conf = it.next();
                    int networkId = mWifiManager.addNetwork(conf);
                    if (networkId == -1) {
                        return false;
                    }
                    mWifiManager.enableNetwork(networkId, true);
                }
                return true;
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    private Bundle getWlanConfigurations(ComponentName admin, int userHandle) {
        Bundle bundle;
        synchronized (getLockObject()) {
            bundle = new Bundle();
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    WifiManager mWifiManager = (WifiManager) this.mContext.getSystemService("wifi");
                    ArrayList<WifiConfiguration> arrayList = (ArrayList) mWifiManager.getConfiguredNetworks();
                    bundle.putParcelableArrayList("wificonfig", arrayList);
                    Binder.restoreCallingIdentity(callingId);
                } catch (Throwable th) {
                    Binder.restoreCallingIdentity(callingId);
                    throw th;
                }
            }
        }
        return bundle;
    }

    private boolean delWlanConfigurations(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_WLAN, userHandle);
        if (data == null || data.getSize() == 0) {
            throw new IllegalArgumentException("IllegalArgumentException: input is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    int networkId = data.getInt("state_int");
                    WifiManager mWifiManager = (WifiManager) this.mContext.getSystemService("wifi");
                    if (networkId != -1) {
                        mWifiManager.disableNetwork(networkId);
                        return mWifiManager.removeNetwork(networkId);
                    }
                    Binder.restoreCallingIdentity(callingId);
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            }
            return false;
        }
    }

    private Bundle getWifiMacAddress(ComponentName admin, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_WLAN, userHandle);
        synchronized (getLockObject()) {
            Bundle bundle = new Bundle();
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            String packageName = null;
            if (ap == null) {
                return null;
            }
            DevicePolicyManagerService devicePolicyManagerService = this.mService;
            if (admin != null) {
                packageName = admin.getPackageName();
            }
            String addr = devicePolicyManagerService.getWifiMacAddress(admin, packageName);
            bundle.putString("state_string", addr);
            return bundle;
        }
    }

    private boolean setBluetoothPolicy(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_BLUETOOTH, userHandle);
        if (policy != 0 && policy != 1 && policy != 2 && policy != 6 && policy != 5) {
            throw new IllegalArgumentException("IllegalArgumentException: input is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            if (!isAllowSetPolicy(admin, polId, userHandle)) {
                return false;
            }
            int bluetoothPolicy = getIntPolicy(admin, polId, userHandle, false);
            if (bluetoothPolicy != policy) {
                this.mService.setUserRestriction(admin, admin == null ? null : admin.getPackageName(), "no_bluetooth", policy == 1, false);
                long callingId = Binder.clearCallingIdentity();
                try {
                    try {
                        BluetoothAdapter mBluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
                        if (policy == 5 && (bluetoothPolicy == 0 || bluetoothPolicy == 6)) {
                            if (mBluetoothAdapter != null && !mBluetoothAdapter.isEnabled()) {
                                mBluetoothAdapter.enable();
                            }
                        } else if (policy == 6 && (bluetoothPolicy == 0 || bluetoothPolicy == 5)) {
                            if (mBluetoothAdapter != null && mBluetoothAdapter.isEnabled()) {
                                mBluetoothAdapter.disable();
                            }
                        } else if (policy == 1) {
                            if (mBluetoothAdapter != null && mBluetoothAdapter.isEnabled()) {
                                mBluetoothAdapter.disable();
                            }
                        } else if (policy == 2) {
                            if (mBluetoothAdapter != null && !mBluetoothAdapter.isEnabled()) {
                                mBluetoothAdapter.enable();
                            }
                        } else if (policy != 0) {
                            return false;
                        }
                        Binder.restoreCallingIdentity(callingId);
                        saveIntPolicy(admin, polId, policy, userHandle, 1, false);
                    } catch (Exception e) {
                        e.printStackTrace();
                        return false;
                    }
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            }
            return true;
        }
    }

    private int getBluetoothPolicy(ComponentName admin, int userHandle) {
        BluetoothAdapter mBluetoothAdapter;
        int restrictPolicy = getUserRestrictionPolicy(admin, 5, userHandle);
        if (restrictPolicy != 1) {
            int bluetoothPolicy = getIntPolicy(admin, 5, userHandle, false);
            if (this.mBluetoothPolicy != 0) {
                bluetoothPolicy = this.mBluetoothPolicy;
            }
            if ((bluetoothPolicy == 5 || bluetoothPolicy == 6) && this.mIsBootCompleted && (mBluetoothAdapter = BluetoothAdapter.getDefaultAdapter()) != null) {
                if (mBluetoothAdapter.isEnabled()) {
                    return 5;
                }
                return 6;
            }
            return bluetoothPolicy;
        }
        return 1;
    }

    private boolean setUsbTransferPolicy(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_USB, userHandle);
        if (policy != 0 && policy != 1 && policy != 10 && policy != 11) {
            throw new IllegalArgumentException("IllegalArgumentException: input is illegal!");
        }
        return saveIntPolicy(admin, polId, policy, userHandle, 1, false);
    }

    private boolean setUsbApPolicy(ComponentName admin, int polId, int policy, int userHandle) throws Throwable {
        boolean z;
        checkCallingEmmPermission(admin, EMM_PERMISSION_USB, userHandle);
        if (policy < 0 || policy > 2) {
            throw new IllegalArgumentException("IllegalArgumentException: input is illegal!");
        }
        synchronized (getLockObject()) {
            try {
                try {
                    VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
                    if (ap != null) {
                        int usbApPolicy = getIntPolicy(admin, polId, userHandle, false);
                        if (usbApPolicy == policy) {
                            z = true;
                        } else {
                            if (policy == 1) {
                                long callingId = Binder.clearCallingIdentity();
                                try {
                                    try {
                                        if (this.mTetheringManager == null) {
                                            this.mTetheringManager = (TetheringManager) this.mContext.getSystemService("tethering");
                                        }
                                        this.mTetheringManager.setUsbTethering(false);
                                    } finally {
                                        Binder.restoreCallingIdentity(callingId);
                                    }
                                } catch (Exception e) {
                                    VLog.e(VIVO_LOG_TAG, "setUsbApPolicy failed");
                                    e.printStackTrace();
                                    Binder.restoreCallingIdentity(callingId);
                                }
                            }
                            z = true;
                            saveIntPolicy(admin, polId, policy, userHandle, 2, false);
                        }
                        return z;
                    }
                    return false;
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

    /* JADX WARN: Removed duplicated region for block: B:32:0x005b  */
    /* JADX WARN: Removed duplicated region for block: B:33:0x005d A[Catch: all -> 0x0091, TryCatch #0 {all -> 0x0091, blocks: (B:12:0x0021, B:14:0x0029, B:29:0x0053, B:30:0x0056, B:38:0x006a, B:40:0x0086, B:33:0x005d, B:27:0x004e, B:28:0x0052, B:26:0x004a, B:47:0x008f, B:43:0x008a, B:17:0x0031, B:23:0x003b, B:25:0x003f), top: B:53:0x0017, inners: #1, #2 }] */
    /* JADX WARN: Removed duplicated region for block: B:36:0x0067  */
    /* JADX WARN: Removed duplicated region for block: B:37:0x0069  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean setUsbOtgPolicy(android.content.ComponentName r20, int r21, int r22, int r23) throws java.lang.Throwable {
        /*
            r19 = this;
            r8 = r19
            r9 = r20
            r10 = r22
            r11 = r23
            java.lang.String r0 = "EMM_PERI_USB"
            r8.checkCallingEmmPermission(r9, r0, r11)
            if (r10 < 0) goto L93
            r0 = 2
            if (r10 > r0) goto L93
            java.lang.Object r12 = r19.getLockObject()
            monitor-enter(r12)
            com.android.server.devicepolicy.VivoCustomDpmsImpl$VivoActiveAdmin r0 = r8.getVivoActiveAdmin(r9, r11)     // Catch: java.lang.Throwable -> L8c
            r13 = r0
            r1 = 0
            if (r13 == 0) goto L88
            r14 = r21
            int r0 = r8.getIntPolicy(r9, r14, r11, r1)     // Catch: java.lang.Throwable -> L91
            r15 = r0
            r7 = 1
            if (r15 == r10) goto L84
            long r2 = android.os.Binder.clearCallingIdentity()     // Catch: java.lang.Throwable -> L91
            r16 = r2
            if (r10 != r7) goto L39
            r8.setOtgEnable(r1)     // Catch: java.lang.Throwable -> L35 java.lang.Exception -> L37
            goto L53
        L35:
            r0 = move-exception
            goto L4e
        L37:
            r0 = move-exception
            goto L3f
        L39:
            if (r10 != 0) goto L53
            r8.setOtgEnable(r7)     // Catch: java.lang.Throwable -> L35 java.lang.Exception -> L37
            goto L53
        L3f:
            java.lang.String r2 = "VDPMS"
            java.lang.String r3 = "setUsbOtgPolicy failed"
            com.vivo.common.utils.VLog.e(r2, r3)     // Catch: java.lang.Throwable -> L35
            r0.printStackTrace()     // Catch: java.lang.Throwable -> L35
            android.os.Binder.restoreCallingIdentity(r16)     // Catch: java.lang.Throwable -> L91
            goto L56
        L4e:
            android.os.Binder.restoreCallingIdentity(r16)     // Catch: java.lang.Throwable -> L91
            throw r0     // Catch: java.lang.Throwable -> L91
        L53:
            android.os.Binder.restoreCallingIdentity(r16)     // Catch: java.lang.Throwable -> L91
        L56:
            com.android.server.devicepolicy.DevicePolicyManagerService r0 = r8.mService     // Catch: java.lang.Throwable -> L91
            if (r9 != 0) goto L5d
            r2 = 0
            goto L61
        L5d:
            java.lang.String r2 = r20.getPackageName()     // Catch: java.lang.Throwable -> L91
        L61:
            r3 = r2
            java.lang.String r4 = "no_physical_media"
            if (r10 != r7) goto L69
            r5 = r7
            goto L6a
        L69:
            r5 = r1
        L6a:
            r6 = 0
            r1 = r0
            r2 = r20
            r1.setUserRestriction(r2, r3, r4, r5, r6)     // Catch: java.lang.Throwable -> L91
            r6 = 2
            r0 = 0
            r1 = r19
            r2 = r20
            r3 = r21
            r4 = r22
            r5 = r23
            r18 = r7
            r7 = r0
            r1.saveIntPolicy(r2, r3, r4, r5, r6, r7)     // Catch: java.lang.Throwable -> L91
            goto L86
        L84:
            r18 = r7
        L86:
            monitor-exit(r12)     // Catch: java.lang.Throwable -> L91
            return r18
        L88:
            r14 = r21
            monitor-exit(r12)     // Catch: java.lang.Throwable -> L91
            return r1
        L8c:
            r0 = move-exception
            r14 = r21
        L8f:
            monitor-exit(r12)     // Catch: java.lang.Throwable -> L91
            throw r0
        L91:
            r0 = move-exception
            goto L8f
        L93:
            r14 = r21
            java.lang.IllegalArgumentException r0 = new java.lang.IllegalArgumentException
            java.lang.String r1 = "IllegalArgumentException: input is illegal!"
            r0.<init>(r1)
            throw r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.setUsbOtgPolicy(android.content.ComponentName, int, int, int):boolean");
    }

    private void setOtgEnable(boolean enable) throws IOException {
        File file = new File(PATH_OTG);
        File fileNew = new File(PATH_OTG_NEW);
        if (!file.exists() && !fileNew.exists()) {
            VLog.e(VIVO_LOG_TAG, "otg path is not exist");
            return;
        }
        BufferedWriter bw = null;
        try {
            try {
                try {
                    String str = "0";
                    if (fileNew.exists()) {
                        bw = new BufferedWriter(new FileWriter(fileNew));
                        bw.write(enable ? "0" : "1");
                        bw.flush();
                        bw.close();
                    }
                    if (file.exists()) {
                        bw = new BufferedWriter(new FileWriter(file));
                        if (!enable) {
                            str = "1";
                        }
                        bw.write(str);
                        bw.flush();
                        bw.close();
                    }
                } catch (IOException e) {
                    VLog.e(VIVO_LOG_TAG, "setOtgEnable failed!");
                    e.printStackTrace();
                    if (bw == null) {
                        return;
                    } else {
                        bw.close();
                    }
                }
                if (bw != null) {
                    bw.close();
                }
            } catch (Throwable th) {
                if (bw != null) {
                    try {
                        bw.close();
                    } catch (IOException e2) {
                        e2.printStackTrace();
                    }
                }
                throw th;
            }
        } catch (IOException e3) {
            e3.printStackTrace();
        }
    }

    /* JADX WARN: Finally extract failed */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r2v10 */
    /* JADX WARN: Type inference failed for: r2v15 */
    /* JADX WARN: Type inference failed for: r2v8 */
    private boolean setAppLocationPolicy(ComponentName componentName, int i, int i2, int i3) {
        boolean z;
        checkCallingEmmPermission(componentName, EMM_PERMISSION_LOCATION, i3);
        if (i2 != 0 && i2 != 1 && i2 != 2 && i2 != 6 && i2 != 5) {
            throw new IllegalArgumentException("IllegalArgumentException: setAppLocationPolicy input is illegal!");
        }
        synchronized (getLockObject()) {
            if (getVivoActiveAdmin(componentName, i3) == null) {
                return false;
            }
            if (!isAllowSetPolicy(componentName, i, i3)) {
                return false;
            }
            int intPolicy = getIntPolicy(componentName, i, i3, false);
            if (intPolicy != i2) {
                boolean z2 = componentName;
                this.mService.setUserRestriction(z2, componentName == null ? null : componentName.getPackageName(), "no_share_location", i2 == 1, false);
                long jClearCallingIdentity = Binder.clearCallingIdentity();
                try {
                    try {
                        if (i2 == 5 && (intPolicy == 0 || intPolicy == 6)) {
                            Settings.Secure.putIntForUser(this.mContentResolver, "location_mode", 3, i3);
                        } else {
                            try {
                                if (i2 == 6) {
                                    z = (intPolicy == 0 || intPolicy == 5) ? false : false;
                                    z2 = 0;
                                    Settings.Secure.putIntForUser(this.mContentResolver, "location_mode", 0, i3);
                                }
                                if (i2 != 1) {
                                    if (i2 == 2) {
                                        Settings.Secure.putIntForUser(this.mContentResolver, "location_mode", 3, i3);
                                        z2 = z;
                                    } else if (i2 != 0) {
                                        Binder.restoreCallingIdentity(jClearCallingIdentity);
                                        return z;
                                    }
                                }
                            } catch (Exception e) {
                                e = e;
                                VLog.e(VIVO_LOG_TAG, "setAppLocationPolicy exception " + e);
                                Binder.restoreCallingIdentity(jClearCallingIdentity);
                                return z2;
                            }
                        }
                        Binder.restoreCallingIdentity(jClearCallingIdentity);
                        saveIntPolicy(componentName, i, i2, i3, 1, false);
                    } catch (Throwable th) {
                        Binder.restoreCallingIdentity(jClearCallingIdentity);
                        throw th;
                    }
                } catch (Exception e2) {
                    e = e2;
                    z2 = 0;
                }
            }
            return true;
        }
    }

    private int getAppLocationPolicy(ComponentName admin, int userHandle) {
        int restrictPolicy = getUserRestrictionPolicy(admin, 19, userHandle);
        boolean onOff = true;
        if (restrictPolicy != 1) {
            int locationPolicy = getIntPolicy(admin, 19, userHandle, false);
            if (this.mLocationPolicy != 0) {
                locationPolicy = this.mLocationPolicy;
            }
            if (locationPolicy == 5 || locationPolicy == 6) {
                if (3 != Settings.Secure.getIntForUser(this.mContentResolver, "location_mode", 0, userHandle)) {
                    onOff = false;
                }
                return onOff ? 5 : 6;
            }
            return locationPolicy;
        }
        return 1;
    }

    private boolean setCameraPolicy(ComponentName admin, int polId, int policy, int userHandle) {
        boolean z;
        checkCallingEmmPermission(admin, EMM_PERMISSION_CAMERA, userHandle);
        if (policy != 0 && policy != 1) {
            throw new IllegalArgumentException("IllegalArgumentException: setCameraPolicy input is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            DevicePolicyManagerService devicePolicyManagerService = this.mService;
            String packageName = admin == null ? null : admin.getPackageName();
            if (policy == 1) {
                z = true;
            } else {
                z = false;
            }
            devicePolicyManagerService.setCameraDisabled(admin, packageName, z, false);
            return true;
        }
    }

    private int getCameraPolicy(ComponentName admin, int userHandle) {
        int i;
        synchronized (getLockObject()) {
            boolean result = this.mService.getCameraDisabled(admin, admin == null ? null : admin.getPackageName(), userHandle, false);
            i = result ? 1 : 0;
        }
        return i;
    }

    private boolean setNfcAllPolicy(ComponentName admin, int polId, int policy, int userHandle) {
        boolean z;
        checkCallingEmmPermission(admin, EMM_PERMISSION_NFC, userHandle);
        if (policy < 0 || policy > 2) {
            throw new IllegalArgumentException("IllegalArgumentException: setNfcAllPolicy is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            if (!isAllowSetPolicy(admin, polId, userHandle)) {
                return false;
            }
            int nfcAllPolicy = getIntPolicy(admin, polId, userHandle, false);
            if (nfcAllPolicy != policy) {
                long token = Binder.clearCallingIdentity();
                try {
                    if (this.mNfcManager == null) {
                        this.mNfcManager = (NfcManager) this.mContext.getSystemService("nfc");
                        if (this.mNfcManager == null) {
                            VLog.w(VIVO_LOG_TAG, "Could not connect to NFC service to setNfcAllPolicy forbidden");
                            return false;
                        }
                    }
                    NfcAdapter nfcAdapterRaw = this.mNfcManager.getDefaultAdapter();
                    if (policy == 1) {
                        nfcAdapterRaw.disable(true);
                    } else if (policy == 2) {
                        nfcAdapterRaw.enable();
                    }
                    Binder.restoreCallingIdentity(token);
                    z = true;
                    saveIntPolicy(admin, polId, policy, userHandle, 1, false);
                } catch (Exception e) {
                    VLog.w(VIVO_LOG_TAG, "Could not notify NFC service, remote exception: " + e);
                    return false;
                } finally {
                    Binder.restoreCallingIdentity(token);
                }
            } else {
                z = true;
            }
            return z;
        }
    }

    private boolean setTelecomEndCall(ComponentName admin, int transId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_TELE_CALL, userHandle);
        synchronized (getLockObject()) {
            long callingId = Binder.clearCallingIdentity();
            try {
                try {
                    TelecomManager mTelecomManager = (TelecomManager) this.mContext.getSystemService("telecom");
                    if (mTelecomManager == null) {
                        return true;
                    }
                    return mTelecomManager.endCall();
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "setTelecomEndCall fail! " + e);
                return false;
            }
        }
    }

    private boolean setTelecomAnswerCall(ComponentName admin, int transId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_TELE_CALL, userHandle);
        synchronized (getLockObject()) {
            long callingId = Binder.clearCallingIdentity();
            try {
                TelecomManager mTelecomManager = (TelecomManager) this.mContext.getSystemService("telecom");
                if (mTelecomManager != null) {
                    mTelecomManager.acceptRingingCall();
                }
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "setTelecomAnswerCall fail! " + e);
                return false;
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
        return true;
    }

    private boolean setAirplaneModePolicy(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_TELECOM, userHandle);
        if (policy != 0 && policy != 1 && policy != 5 && policy != 6) {
            throw new IllegalArgumentException("IllegalArgumentException: setAirplaneModePolicy input is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            if (!isAllowSetPolicy(admin, polId, userHandle)) {
                return false;
            }
            int airplanePolicy = getIntPolicy(admin, polId, userHandle, false);
            if (airplanePolicy != policy) {
                this.mService.setUserRestriction(admin, admin == null ? null : admin.getPackageName(), "no_airplane_mode", policy == 1, false);
                long callingId = Binder.clearCallingIdentity();
                try {
                    try {
                        if (policy == 5) {
                            Settings.Global.putString(this.mContentResolver, "airplane_mode_on", "1");
                        } else if (policy == 6) {
                            Settings.Global.putString(this.mContentResolver, "airplane_mode_on", "0");
                        }
                        Intent intent = new Intent("android.intent.action.AIRPLANE_MODE");
                        intent.addFlags(268435456);
                        this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
                        Binder.restoreCallingIdentity(callingId);
                        saveIntPolicy(admin, polId, policy, userHandle, 1, false);
                    } catch (Exception e) {
                        VLog.e(VIVO_LOG_TAG, "setAirplaneModePolicy fail! " + e);
                        Binder.restoreCallingIdentity(callingId);
                        return false;
                    }
                } catch (Throwable th) {
                    Binder.restoreCallingIdentity(callingId);
                    throw th;
                }
            }
            return true;
        }
    }

    private int getAirplaneModePolicy(ComponentName admin, int userHandle) {
        int restrictpolicy = getUserRestrictionPolicy(admin, 407, userHandle);
        if (restrictpolicy != 1) {
            int airplanePolicy = getIntPolicy(admin, 407, userHandle, false);
            if (airplanePolicy == 5 || airplanePolicy == 6) {
                return Settings.Global.getString(this.mContentResolver, "airplane_mode_on") == "1" ? 5 : 6;
            }
            return airplanePolicy;
        }
        return 1;
    }

    private boolean setPhoneCall1Policy(ComponentName admin, int polId, int policy, int userHandle) {
        int callOutCount;
        int callInCount;
        checkCallingEmmPermission(admin, EMM_PERMISSION_TELE_CALL, userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                int phoneCall1Policy = getIntPolicy(admin, 408, userHandle, false);
                int phoneCall2Policy = getIntPolicy(admin, 409, userHandle, false);
                int callInCount2 = getIntPolicy(admin, 3404, userHandle, false);
                int callOutCount2 = getIntPolicy(admin, 3405, userHandle, false);
                if (phoneCall1Policy != policy) {
                    if (policy == 32) {
                        callOutCount = callOutCount2;
                        callInCount = -1;
                    } else if (policy == 16) {
                        callOutCount = -1;
                        callInCount = callInCount2;
                    } else if (policy == 48 || policy == 0) {
                        callOutCount = -1;
                        callInCount = -1;
                    } else {
                        callOutCount = callOutCount2;
                        callInCount = callInCount2;
                    }
                    int phoneCallPolicy = updateMixedPhoneOutPolicy(policy, phoneCall2Policy);
                    saveIntPolicy(admin, 401, phoneCallPolicy, userHandle, 8, false);
                    saveIntPolicy(admin, 3404, callInCount, userHandle, 4, false);
                    saveIntPolicy(admin, 3405, callOutCount, userHandle, 4, false);
                    saveIntPolicy(admin, 408, policy, userHandle, 8, false);
                }
                return true;
            }
            return false;
        }
    }

    private boolean setPhoneCall2Policy(ComponentName admin, int polId, int policy, int userHandle) {
        int callOutCount;
        int callInCount;
        checkCallingEmmPermission(admin, EMM_PERMISSION_TELE_CALL, userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                int phoneCall1Policy = getIntPolicy(admin, 408, userHandle, false);
                int phoneCall2Policy = getIntPolicy(admin, 409, userHandle, false);
                int callInCount2 = getIntPolicy(admin, 3404, userHandle, false);
                int callOutCount2 = getIntPolicy(admin, 3405, userHandle, false);
                if (phoneCall2Policy != policy) {
                    if (policy == 32) {
                        callOutCount = callOutCount2;
                        callInCount = -1;
                    } else if (policy == 16) {
                        callOutCount = -1;
                        callInCount = callInCount2;
                    } else if (policy != 48) {
                        Objects.requireNonNull(ap);
                        if (policy == 0) {
                            callOutCount = -1;
                            callInCount = -1;
                        } else {
                            callOutCount = callOutCount2;
                            callInCount = callInCount2;
                        }
                    } else {
                        callOutCount = -1;
                        callInCount = -1;
                    }
                    int phoneCallPolicy = updateMixedPhoneOutPolicy(phoneCall1Policy, policy);
                    saveIntPolicy(admin, 401, phoneCallPolicy, userHandle, 8, false);
                    saveIntPolicy(admin, 3404, callInCount, userHandle, 4, false);
                    saveIntPolicy(admin, 3405, callOutCount, userHandle, 4, false);
                    saveIntPolicy(admin, 409, policy, userHandle, 8, false);
                }
                return true;
            }
            return false;
        }
    }

    private int updateMixedPhoneOutPolicy(int phone1Policy, int phone2Policy) {
        int phonePolicy;
        synchronized (getLockObject()) {
            boolean OutBlock1 = phone1Policy == 16 || phone1Policy == 48;
            boolean OutBlock2 = phone2Policy == 16 || phone2Policy == 48;
            if (OutBlock1 && !OutBlock2) {
                phonePolicy = 17;
            } else if (!OutBlock1 && OutBlock2) {
                phonePolicy = 18;
            } else if (OutBlock1 && OutBlock2) {
                phonePolicy = 19;
            } else {
                phonePolicy = 0;
            }
        }
        return phonePolicy;
    }

    private boolean setPhoneSms1Policy(ComponentName admin, int polId, int policy, int userHandle) {
        int SMSOutCount;
        int SMSInCount;
        checkCallingEmmPermission(admin, EMM_PERMISSION_TELE_MMS, userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                int phoneSms1Policy = getIntPolicy(admin, 410, userHandle, false);
                int phoneSms2Policy = getIntPolicy(admin, 411, userHandle, false);
                int SMSInCount2 = getIntPolicy(admin, 3406, userHandle, false);
                int SMSOutCount2 = getIntPolicy(admin, 3407, userHandle, false);
                if (phoneSms1Policy != policy) {
                    if (policy == 32) {
                        SMSOutCount = SMSOutCount2;
                        SMSInCount = -1;
                    } else if (policy == 16) {
                        SMSOutCount = -1;
                        SMSInCount = SMSInCount2;
                    } else if (policy != 48) {
                        Objects.requireNonNull(ap);
                        if (policy == 0) {
                            SMSOutCount = -1;
                            SMSInCount = -1;
                        } else {
                            SMSOutCount = SMSOutCount2;
                            SMSInCount = SMSInCount2;
                        }
                    } else {
                        SMSOutCount = -1;
                        SMSInCount = -1;
                    }
                    int phoneSmsPolicy = updateMixedPhoneOutPolicy(policy, phoneSms2Policy);
                    saveIntPolicy(admin, 403, phoneSmsPolicy, userHandle, 8, false);
                    saveIntPolicy(admin, 3406, SMSInCount, userHandle, 4, false);
                    saveIntPolicy(admin, 3407, SMSOutCount, userHandle, 4, false);
                    saveIntPolicy(admin, 410, policy, userHandle, 8, false);
                }
                return true;
            }
            return false;
        }
    }

    private boolean setPhoneSms2Policy(ComponentName admin, int polId, int policy, int userHandle) {
        int SMSOutCount;
        int SMSInCount;
        checkCallingEmmPermission(admin, EMM_PERMISSION_TELE_MMS, userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                int phoneSms1Policy = getIntPolicy(admin, 410, userHandle, false);
                int phoneSms2Policy = getIntPolicy(admin, 411, userHandle, false);
                int SMSInCount2 = getIntPolicy(admin, 3406, userHandle, false);
                int SMSOutCount2 = getIntPolicy(admin, 3407, userHandle, false);
                if (phoneSms2Policy != policy) {
                    if (policy == 32) {
                        SMSOutCount = SMSOutCount2;
                        SMSInCount = -1;
                    } else if (policy == 16) {
                        SMSOutCount = -1;
                        SMSInCount = SMSInCount2;
                    } else if (policy != 48) {
                        Objects.requireNonNull(ap);
                        if (policy == 0) {
                            SMSOutCount = -1;
                            SMSInCount = -1;
                        } else {
                            SMSOutCount = SMSOutCount2;
                            SMSInCount = SMSInCount2;
                        }
                    } else {
                        SMSOutCount = -1;
                        SMSInCount = -1;
                    }
                    int phoneSmsPolicy = updateMixedPhoneOutPolicy(phoneSms1Policy, policy);
                    saveIntPolicy(admin, 403, phoneSmsPolicy, userHandle, 8, false);
                    saveIntPolicy(admin, 3406, SMSInCount, userHandle, 4, false);
                    saveIntPolicy(admin, 3407, SMSOutCount, userHandle, 4, false);
                    saveIntPolicy(admin, 411, policy, userHandle, 8, false);
                }
                return true;
            }
            return false;
        }
    }

    private boolean setPhoneMms1Policy(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_TELE_MMS, userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                int phoneMms1Policy = getIntPolicy(admin, 412, userHandle, false);
                int phoneMms2Policy = getIntPolicy(admin, 413, userHandle, false);
                if (phoneMms1Policy != policy) {
                    int phoneMmsPolicy = updateMixedPhoneOutPolicy(policy, phoneMms2Policy);
                    saveIntPolicy(admin, 405, phoneMmsPolicy, userHandle, 8, false);
                    saveIntPolicy(admin, 412, policy, userHandle, 8, false);
                }
                return true;
            }
            return false;
        }
    }

    private boolean setPhoneMms2Policy(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_TELE_MMS, userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                int phoneMms1Policy = getIntPolicy(admin, 412, userHandle, false);
                int phoneMms2Policy = getIntPolicy(admin, 413, userHandle, false);
                if (phoneMms2Policy != policy) {
                    int phoneMmsPolicy = updateMixedPhoneOutPolicy(phoneMms1Policy, policy);
                    saveIntPolicy(admin, 405, phoneMmsPolicy, userHandle, 8, false);
                    saveIntPolicy(admin, 413, policy, userHandle, 8, false);
                }
                return true;
            }
            return false;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:50:0x00da  */
    /* JADX WARN: Removed duplicated region for block: B:69:0x01e1  */
    /* JADX WARN: Removed duplicated region for block: B:92:0x004b A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean setPhoneMaskPermissionBWList(android.content.ComponentName r24, int r25, java.util.List<java.lang.String> r26, boolean r27, int r28) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 576
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.setPhoneMaskPermissionBWList(android.content.ComponentName, int, java.util.List, boolean, int):boolean");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List<String> getAppPermissionWhiteListUncheckedLocked(ComponentName admin, int userHandle) {
        Collection<? extends String> permissionWlist = getListStringPolicy(admin, 1509, userHandle, true);
        List<String> all = new ArrayList<>();
        if (this.mPermissionListPkgs != null) {
            all.addAll(this.mPermissionListPkgs);
        }
        if (permissionWlist != null) {
            all.addAll(permissionWlist);
        }
        return all;
    }

    public void registerCallStateCallback(IVivoCallStateCallback callback) {
        int callingUid = Binder.getCallingUid();
        if (!isVivoEmmUid(callingUid)) {
            VLog.w(VIVO_LOG_TAG, "registerCallStateCallback failed!");
            return;
        }
        synchronized (getLockObject()) {
            if (callback != null) {
                VLog.v(VIVO_LOG_TAG, "registerCallStateCallback");
                this.mCallStateCallbacks.register(callback);
            }
        }
    }

    public void unregisterCallStateCallback(IVivoCallStateCallback callback) {
        synchronized (getLockObject()) {
            if (callback != null) {
                VLog.v(VIVO_LOG_TAG, "unregisterCallStateCallback");
                this.mCallStateCallbacks.unregister(callback);
            }
        }
    }

    private void notifyCallStateCallback(Bundle state) {
        int i = this.mCallStateCallbacks.beginBroadcast();
        while (i > 0) {
            i--;
            try {
                this.mCallStateCallbacks.getBroadcastItem(i).onVivoCallStateChanged(state);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
        this.mCallStateCallbacks.finishBroadcast();
    }

    public void reportInfo(int infoId, Bundle data, int userHandle) {
        VLog.w(VIVO_LOG_TAG, "reportInfo id = " + infoId);
        checkGetInfoPermission();
        if (data == null) {
            VLog.w(VIVO_LOG_TAG, "reportInfo data is null!");
            return;
        }
        try {
            if (infoId == 5000) {
                notifyCallStateCallback(data);
                handleTelecomCallNum(data, userHandle);
                VLog.i(VIVO_LOG_TAG, "reportInfo callState = " + data.getInt("callState"));
            } else if (infoId == 5001) {
                handleTelecomSMSNum(data, userHandle);
            }
        } catch (Exception e) {
            VLog.w(VIVO_LOG_TAG, "reportInfo exception!");
            e.printStackTrace();
        }
    }

    private void handleTelecomCallNum(Bundle data, int userHandle) {
        boolean z;
        int phoneCall1Policy;
        int phoneCall2Policy;
        int phoneCall1Policy2;
        int phoneCall2Policy2;
        List<ComponentName> componentList = getVivoAdminUncheckedLocked(userHandle);
        if (componentList == null || componentList.isEmpty()) {
            return;
        }
        int N = componentList.size();
        int callState = data.getInt("callState");
        boolean z2 = true;
        if (callState != 1) {
            this.mLastCallState = callState;
            return;
        }
        String number = data.getString("callHandle");
        if (isEmergencyNumberForDisplay(number)) {
            return;
        }
        int i = 0;
        while (i < N) {
            int callInCount = getIntPolicy(componentList.get(i), 3404, userHandle, z2);
            int callOutCount = getIntPolicy(componentList.get(i), 3405, userHandle, z2);
            int phoneCall1Policy3 = getIntPolicy(componentList.get(i), 408, userHandle, z2);
            int phoneCall2Policy3 = getIntPolicy(componentList.get(i), 409, userHandle, z2);
            VLog.v(VIVO_LOG_TAG, "handleTelecomCallNum, mLastCallState = " + this.mLastCallState + "  callInCount = " + callInCount + "  callOutCount" + callOutCount);
            if (5 != this.mLastCallState) {
                if (3 != this.mLastCallState) {
                    z = true;
                } else if (callOutCount != -1) {
                    if (callOutCount != 1) {
                        z = true;
                        if (callOutCount > 1) {
                            saveIntPolicy(componentList.get(i), 3405, callOutCount - 1, userHandle, 8, true);
                        }
                    } else {
                        if (phoneCall1Policy3 == 32) {
                            phoneCall1Policy = 48;
                        } else {
                            phoneCall1Policy = 16;
                        }
                        int phoneCall1Policy4 = phoneCall1Policy;
                        saveIntPolicy(componentList.get(i), 408, phoneCall1Policy, userHandle, 8, true);
                        if (phoneCall2Policy3 == 32) {
                            phoneCall2Policy = 48;
                        } else {
                            phoneCall2Policy = 16;
                        }
                        saveIntPolicy(componentList.get(i), 409, phoneCall2Policy, userHandle, 8, true);
                        int phoneCallPolicy = updateMixedPhoneOutPolicy(phoneCall1Policy4, phoneCall2Policy);
                        saveIntPolicy(componentList.get(i), 401, phoneCallPolicy, userHandle, 8, true);
                        saveIntPolicy(componentList.get(i), 3405, 0, userHandle, 8, true);
                        z = true;
                    }
                } else {
                    return;
                }
            } else {
                if (callInCount == -1) {
                    return;
                }
                if (callInCount == z2) {
                    if (phoneCall1Policy3 == 16) {
                        phoneCall1Policy2 = 48;
                    } else {
                        phoneCall1Policy2 = 32;
                    }
                    int phoneCall1Policy5 = phoneCall1Policy2;
                    saveIntPolicy(componentList.get(i), 408, phoneCall1Policy2, userHandle, 8, true);
                    if (phoneCall2Policy3 == 16) {
                        phoneCall2Policy2 = 48;
                    } else {
                        phoneCall2Policy2 = 32;
                    }
                    saveIntPolicy(componentList.get(i), 409, phoneCall2Policy2, userHandle, 8, true);
                    int phoneCallPolicy2 = updateMixedPhoneOutPolicy(phoneCall1Policy5, phoneCall2Policy2);
                    saveIntPolicy(componentList.get(i), 401, phoneCallPolicy2, userHandle, 8, true);
                    saveIntPolicy(componentList.get(i), 3404, 0, userHandle, 8, true);
                    z = true;
                } else if (callInCount > 1) {
                    saveIntPolicy(componentList.get(i), 3404, callInCount - 1, userHandle, 8, true);
                    z = true;
                } else {
                    z = true;
                }
            }
            i++;
            z2 = z;
        }
    }

    private boolean isEmergencyNumberForDisplay(String number) {
        if (TextUtils.isEmpty(number)) {
            return false;
        }
        for (String emergency : sEmergencyNumsCTCC) {
            if (emergency.equals(number)) {
                return true;
            }
        }
        return false;
    }

    private void handleTelecomSMSNum(Bundle data, int userHandle) {
        int phoneSms1Policy;
        int phoneSms2Policy;
        int phoneSms1Policy2;
        int phoneSms2Policy2;
        List<ComponentName> componentList = getVivoAdminUncheckedLocked(userHandle);
        if (componentList == null || componentList.isEmpty()) {
            return;
        }
        int N = componentList.size();
        for (int i = 0; i < N; i++) {
            int SMSInCount = getIntPolicy(componentList.get(i), 3406, userHandle, true);
            int SMSOutCount = getIntPolicy(componentList.get(i), 3407, userHandle, true);
            int phoneSms1Policy3 = getIntPolicy(componentList.get(i), 410, userHandle, true);
            int phoneSms2Policy3 = getIntPolicy(componentList.get(i), 411, userHandle, true);
            int inOrOut = data.getInt("state_int");
            VLog.v(VIVO_LOG_TAG, "handleTelecomSMSNum, inOrOut = " + inOrOut + "  ap.SMSInCountPolicy = " + SMSInCount);
            if (32 == inOrOut) {
                if (SMSInCount == -1) {
                    return;
                }
                if (SMSInCount == 1) {
                    if (phoneSms1Policy3 == 16) {
                        phoneSms1Policy2 = 48;
                    } else {
                        phoneSms1Policy2 = 32;
                    }
                    saveIntPolicy(componentList.get(i), 410, phoneSms1Policy2, userHandle, 8, true);
                    if (phoneSms2Policy3 == 16) {
                        phoneSms2Policy2 = 48;
                    } else {
                        phoneSms2Policy2 = 32;
                    }
                    saveIntPolicy(componentList.get(i), 411, phoneSms2Policy2, userHandle, 8, true);
                    int phoneSmsPolicy = updateMixedPhoneOutPolicy(phoneSms1Policy2, phoneSms2Policy2);
                    saveIntPolicy(componentList.get(i), 403, phoneSmsPolicy, userHandle, 8, true);
                    saveIntPolicy(componentList.get(i), 3406, 0, userHandle, 8, true);
                } else if (SMSInCount > 1) {
                    saveIntPolicy(componentList.get(i), 3406, SMSInCount - 1, userHandle, 8, true);
                }
            } else if (16 == inOrOut) {
                if (SMSOutCount == -1) {
                    return;
                }
                if (SMSOutCount == 1) {
                    if (phoneSms1Policy3 == 32) {
                        phoneSms1Policy = 48;
                    } else {
                        phoneSms1Policy = 16;
                    }
                    saveIntPolicy(componentList.get(i), 410, phoneSms1Policy, userHandle, 8, true);
                    if (phoneSms2Policy3 == 32) {
                        phoneSms2Policy = 48;
                    } else {
                        phoneSms2Policy = 16;
                    }
                    saveIntPolicy(componentList.get(i), 411, phoneSms2Policy, userHandle, 8, true);
                    int phoneSmsPolicy2 = updateMixedPhoneOutPolicy(phoneSms1Policy, phoneSms2Policy);
                    saveIntPolicy(componentList.get(i), 403, phoneSmsPolicy2, userHandle, 8, true);
                    saveIntPolicy(componentList.get(i), 3407, 0, userHandle, 8, true);
                } else if (SMSOutCount > 1) {
                    saveIntPolicy(componentList.get(i), 3407, SMSOutCount - 1, userHandle, 8, true);
                }
            }
        }
    }

    private boolean setTelecomCallNum(ComponentName admin, int polId, Bundle data, int userHandle) {
        int phoneCall1Policy;
        int phoneCall2Policy;
        int count;
        int inOrOut;
        int phoneCall1Policy2;
        int phoneCall2Policy2;
        checkCallingEmmPermission(admin, EMM_PERMISSION_TELE_CALL, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setTelecomCallNum para is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            int inOrOut2 = data.getInt("state_int");
            int count2 = data.getInt("state_int2");
            if (count2 != 0 && count2 >= -1) {
                int phoneCall1Policy3 = getIntPolicy(admin, 408, userHandle, false);
                int phoneCall2Policy3 = getIntPolicy(admin, 409, userHandle, false);
                if (32 == inOrOut2) {
                    int callInCount = getIntPolicy(admin, 3404, userHandle, false);
                    if (callInCount != count2) {
                        if (phoneCall1Policy3 == 32) {
                            phoneCall1Policy2 = 0;
                        } else if (phoneCall1Policy3 != 48) {
                            phoneCall1Policy2 = phoneCall1Policy3;
                        } else {
                            phoneCall1Policy2 = 16;
                        }
                        if (phoneCall2Policy3 == 32) {
                            phoneCall2Policy2 = 0;
                        } else if (phoneCall2Policy3 != 48) {
                            phoneCall2Policy2 = phoneCall2Policy3;
                        } else {
                            phoneCall2Policy2 = 16;
                        }
                        int phoneCall2Policy4 = phoneCall2Policy2;
                        saveIntPolicy(admin, 408, phoneCall1Policy2, userHandle, 8, false);
                        saveIntPolicy(admin, 409, phoneCall2Policy4, userHandle, 8, false);
                        int phoneCallPolicy = updateMixedPhoneOutPolicy(phoneCall1Policy2, phoneCall2Policy4);
                        saveIntPolicy(admin, 401, phoneCallPolicy, userHandle, 8, true);
                        count = count2;
                        inOrOut = inOrOut2;
                        saveIntPolicy(admin, 3404, count2, userHandle, 4, false);
                    } else {
                        count = count2;
                        inOrOut = inOrOut2;
                    }
                } else {
                    if (16 != inOrOut2) {
                        throw new IllegalArgumentException("IllegalArgumentException: setTelecomCallNum para is illegal!");
                    }
                    int callOutCount = getIntPolicy(admin, 3405, userHandle, false);
                    if (callOutCount != count2) {
                        if (phoneCall1Policy3 == 16) {
                            phoneCall1Policy = 0;
                        } else if (phoneCall1Policy3 != 48) {
                            phoneCall1Policy = phoneCall1Policy3;
                        } else {
                            phoneCall1Policy = 32;
                        }
                        if (phoneCall2Policy3 == 16) {
                            phoneCall2Policy = 0;
                        } else if (phoneCall2Policy3 != 48) {
                            phoneCall2Policy = phoneCall2Policy3;
                        } else {
                            phoneCall2Policy = 32;
                        }
                        int phoneCall2Policy5 = phoneCall2Policy;
                        saveIntPolicy(admin, 408, phoneCall1Policy, userHandle, 8, false);
                        saveIntPolicy(admin, 409, phoneCall2Policy5, userHandle, 8, false);
                        int phoneCallPolicy2 = updateMixedPhoneOutPolicy(phoneCall1Policy, phoneCall2Policy5);
                        saveIntPolicy(admin, 401, phoneCallPolicy2, userHandle, 8, true);
                        saveIntPolicy(admin, 3405, count2, userHandle, 4, false);
                    }
                }
                return true;
            }
            return false;
        }
    }

    private Bundle getTelecomCallNum(ComponentName admin, Bundle data, int userHandle) {
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: getTelecomCallNum para is illegal!");
        }
        synchronized (getLockObject()) {
            Bundle bundle = new Bundle();
            VivoActiveAdmin ap = null;
            int callInCount = -1;
            int callOutCount = -1;
            if (admin != null) {
                ap = getVivoActiveAdmin(admin, userHandle);
                if (ap != null) {
                    callInCount = getIntPolicy(admin, 3404, userHandle, false);
                    callOutCount = getIntPolicy(admin, 3405, userHandle, false);
                }
            } else {
                callInCount = getIntPolicy(null, 3404, userHandle, true);
                callOutCount = getIntPolicy(null, 3405, userHandle, true);
            }
            if (ap == null) {
                return null;
            }
            int inOrOut = data.getInt("state_int");
            if (32 == inOrOut) {
                bundle.putInt("state_int", callInCount);
            } else if (16 == inOrOut) {
                bundle.putInt("state_int", callOutCount);
            }
            VLog.v(VIVO_LOG_TAG, "getTelecomCallNum callInCountPolicy:" + callInCount + ", callOutCountPolicy:" + callOutCount);
            return bundle;
        }
    }

    private boolean setTelecomSMSNum(ComponentName admin, int polId, Bundle data, int userHandle) {
        int phoneSms1Policy;
        int phoneSms2Policy;
        int count;
        int inOrOut;
        int phoneSms1Policy2;
        int phoneSms2Policy2;
        checkCallingEmmPermission(admin, EMM_PERMISSION_TELE_MMS, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setTelecomSMSNum para is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            int inOrOut2 = data.getInt("state_int");
            int count2 = data.getInt("state_int2");
            if (count2 != 0 && count2 >= -1) {
                int phoneSms1Policy3 = getIntPolicy(admin, 410, userHandle, false);
                int phoneSms2Policy3 = getIntPolicy(admin, 411, userHandle, false);
                if (32 == inOrOut2) {
                    int SMSInCount = getIntPolicy(admin, 3406, userHandle, false);
                    if (SMSInCount != count2) {
                        if (phoneSms1Policy3 == 32) {
                            phoneSms1Policy2 = 0;
                        } else if (phoneSms1Policy3 != 48) {
                            phoneSms1Policy2 = phoneSms1Policy3;
                        } else {
                            phoneSms1Policy2 = 16;
                        }
                        if (phoneSms2Policy3 == 32) {
                            phoneSms2Policy2 = 0;
                        } else if (phoneSms2Policy3 != 48) {
                            phoneSms2Policy2 = phoneSms2Policy3;
                        } else {
                            phoneSms2Policy2 = 16;
                        }
                        int phoneSms2Policy4 = phoneSms2Policy2;
                        saveIntPolicy(admin, 410, phoneSms1Policy2, userHandle, 8, false);
                        saveIntPolicy(admin, 411, phoneSms2Policy4, userHandle, 8, false);
                        int phoneSmsPolicy = updateMixedPhoneOutPolicy(phoneSms1Policy2, phoneSms2Policy4);
                        saveIntPolicy(admin, 403, phoneSmsPolicy, userHandle, 8, true);
                        count = count2;
                        inOrOut = inOrOut2;
                        saveIntPolicy(admin, 3406, count2, userHandle, 4, false);
                    } else {
                        count = count2;
                        inOrOut = inOrOut2;
                    }
                } else {
                    if (16 != inOrOut2) {
                        throw new IllegalArgumentException("IllegalArgumentException: setTelecomSMSNum para is illegal!");
                    }
                    int SMSOutCount = getIntPolicy(admin, 3407, userHandle, false);
                    if (SMSOutCount != count2) {
                        if (phoneSms1Policy3 == 16) {
                            phoneSms1Policy = 0;
                        } else if (phoneSms1Policy3 != 48) {
                            phoneSms1Policy = phoneSms1Policy3;
                        } else {
                            phoneSms1Policy = 32;
                        }
                        if (phoneSms2Policy3 == 16) {
                            phoneSms2Policy = 0;
                        } else if (phoneSms2Policy3 != 48) {
                            phoneSms2Policy = phoneSms2Policy3;
                        } else {
                            phoneSms2Policy = 32;
                        }
                        int phoneSms2Policy5 = phoneSms2Policy;
                        saveIntPolicy(admin, 410, phoneSms1Policy, userHandle, 8, false);
                        saveIntPolicy(admin, 411, phoneSms2Policy5, userHandle, 8, false);
                        int phoneSmsPolicy2 = updateMixedPhoneOutPolicy(phoneSms1Policy, phoneSms2Policy5);
                        saveIntPolicy(admin, 403, phoneSmsPolicy2, userHandle, 8, true);
                        saveIntPolicy(admin, 3407, count2, userHandle, 4, false);
                    }
                }
                return true;
            }
            return false;
        }
    }

    private Bundle getTelecomSMSNum(ComponentName admin, Bundle data, int userHandle) {
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: getTelecomSMSNum para is illegal!");
        }
        synchronized (getLockObject()) {
            Bundle bundle = new Bundle();
            VivoActiveAdmin ap = null;
            int SMSInCount = -1;
            int SMSOutCount = -1;
            if (admin != null) {
                ap = getVivoActiveAdmin(admin, userHandle);
                if (ap != null) {
                    SMSInCount = getIntPolicy(admin, 3406, userHandle, false);
                    SMSOutCount = getIntPolicy(admin, 3407, userHandle, false);
                }
            } else {
                SMSInCount = getIntPolicy(null, 3406, userHandle, true);
                SMSOutCount = getIntPolicy(null, 3407, userHandle, true);
            }
            if (ap == null) {
                return null;
            }
            int inOrOut = data.getInt("state_int");
            if (32 == inOrOut) {
                bundle.putInt("state_int", SMSInCount);
            } else if (16 == inOrOut) {
                bundle.putInt("state_int", SMSOutCount);
            }
            VLog.v(VIVO_LOG_TAG, "getTelecomCallNum SMSInCountPolicy:" + SMSInCount + ", SMSOutCountPolicy:" + SMSOutCount);
            return bundle;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:50:0x00c0  */
    /* JADX WARN: Removed duplicated region for block: B:55:0x00db  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean setTelecomPINLock(android.content.ComponentName r23, int r24, android.os.Bundle r25, int r26) {
        /*
            Method dump skipped, instructions count: 281
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.setTelecomPINLock(android.content.ComponentName, int, android.os.Bundle, int):boolean");
    }

    private int getAppInstallBWPolicy(ComponentName admin, int polId, int userHandle) {
        if (this.mInstallWlistPkgs != null) {
            return 4;
        }
        if (this.mInstallBlistPkgs != null) {
            return 3;
        }
        return getIntPolicy(admin, polId, userHandle, false);
    }

    private int getAppUnInstallBWPolicy(ComponentName admin, int polId, int userHandle) {
        if (this.mUninstallBlistPkgs != null) {
            return 3;
        }
        return getIntPolicy(admin, polId, userHandle, false);
    }

    private boolean setAppPermissionPolicy(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_APP_PERMISSION, userHandle);
        if (policy != 0 && policy != 1 && policy != 2) {
            throw new IllegalArgumentException("IllegalArgumentException: setAppPermissionPolicy input is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                try {
                    this.mService.setPermissionPolicy(admin, admin == null ? null : admin.getPackageName(), policy);
                    return true;
                } catch (Exception e) {
                    VLog.e(VIVO_LOG_TAG, "setAppPermissionPolicy failed", e);
                    e.printStackTrace();
                }
            }
            return false;
        }
    }

    private int getAppPermissionPolicy(ComponentName admin, int userHandle) {
        int permissionPolicy;
        synchronized (getLockObject()) {
            try {
                try {
                    permissionPolicy = this.mService.getPermissionPolicy(admin);
                } catch (RemoteException e) {
                    throw new IllegalStateException("getAppPermissionPolicy failed.", e);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        return permissionPolicy;
    }

    private List<String> getAppInstallWList(ComponentName admin, int listId, int userHandle) {
        Collection<? extends String> appInstallWlist = getListStringPolicy(admin, listId, userHandle, false);
        List<String> all = new ArrayList<>();
        if (this.mInstallWlistPkgs != null) {
            all.addAll(this.mInstallWlistPkgs);
        }
        if (appInstallWlist != null) {
            all.addAll(appInstallWlist);
        }
        return all;
    }

    private List<String> getAppInstallBList(ComponentName admin, int listId, int userHandle) {
        Collection<? extends String> appInstallBlist = getListStringPolicy(admin, listId, userHandle, false);
        List<String> all = new ArrayList<>();
        if (this.mInstallBlistPkgs != null) {
            all.addAll(this.mInstallBlistPkgs);
        }
        if (appInstallBlist != null) {
            all.addAll(appInstallBlist);
        }
        return all;
    }

    private List<String> getAppUnInstallBList(ComponentName admin, int listId, int userHandle) {
        Collection<? extends String> appUnInstallBlist = getListStringPolicy(admin, listId, userHandle, false);
        List<String> all = new ArrayList<>();
        if (this.mUninstallBlistPkgs != null) {
            all.addAll(this.mUninstallBlistPkgs);
        }
        if (appUnInstallBlist != null) {
            all.addAll(appUnInstallBlist);
        }
        return all;
    }

    /*  JADX ERROR: Types fix failed
        java.lang.NullPointerException: Cannot invoke "jadx.core.dex.instructions.args.InsnArg.getType()" because "changeArg" is null
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.moveListener(TypeUpdate.java:439)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.runListeners(TypeUpdate.java:232)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.requestUpdate(TypeUpdate.java:212)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.updateTypeForSsaVar(TypeUpdate.java:183)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.updateTypeChecked(TypeUpdate.java:112)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.apply(TypeUpdate.java:83)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.apply(TypeUpdate.java:56)
        	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.tryPossibleTypes(FixTypesVisitor.java:183)
        	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.deduceType(FixTypesVisitor.java:242)
        	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.tryDeduceTypes(FixTypesVisitor.java:221)
        	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.visit(FixTypesVisitor.java:91)
        */
    /* JADX WARN: Failed to apply debug info
    java.lang.NullPointerException: Cannot invoke "jadx.core.dex.instructions.args.InsnArg.getType()" because "changeArg" is null
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.moveListener(TypeUpdate.java:439)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.runListeners(TypeUpdate.java:232)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.requestUpdate(TypeUpdate.java:212)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.updateTypeForSsaVar(TypeUpdate.java:183)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.updateTypeChecked(TypeUpdate.java:112)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.apply(TypeUpdate.java:83)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.applyWithWiderIgnoreUnknown(TypeUpdate.java:74)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.applyDebugInfo(DebugInfoApplyVisitor.java:137)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.applyDebugInfo(DebugInfoApplyVisitor.java:133)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.searchAndApplyVarDebugInfo(DebugInfoApplyVisitor.java:75)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.lambda$applyDebugInfo$0(DebugInfoApplyVisitor.java:68)
    	at java.base/java.util.ArrayList.forEach(ArrayList.java:1511)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.applyDebugInfo(DebugInfoApplyVisitor.java:68)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.visit(DebugInfoApplyVisitor.java:55)
     */
    /* JADX WARN: Not initialized variable reg: 11, insn: 0x01bc: MOVE (r5 I:??[OBJECT, ARRAY]) = (r11 I:??[OBJECT, ARRAY] A[D('keys' java.util.List<java.lang.String>)]), block:B:101:0x01bc */
    private boolean setAppDisallowedLaunchList(android.content.ComponentName r27, int r28, java.util.List<java.lang.String> r29, boolean r30, int r31) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 453
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.setAppDisallowedLaunchList(android.content.ComponentName, int, java.util.List, boolean, int):boolean");
    }

    private boolean isAllowDisabled(PackageInfo pkgInfo) {
        return (pkgInfo.applicationInfo.flags & 1) == 0 || ALLOW_DISABLED_SYSTEM_APP.contains(pkgInfo.packageName);
    }

    private boolean isAllowDisableComponent(String pkg, int userHandle) {
        try {
            PackageInfo pkgInfo = this.mIPackageManager.getPackageInfo(pkg, 0L, userHandle);
            if (pkgInfo != null) {
                if ((pkgInfo.applicationInfo.flags & 1) != 0) {
                    if (DISALLOW_DISABLED_COMPONENT_SYSTEM_APP.contains(pkg)) {
                    }
                }
                return true;
            }
            return false;
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "isAllowDisableComponent packageNames = " + pkg + " check failed! " + e);
            return false;
        }
    }

    private boolean isAllowDisableLaunch(String pkg, int userHandle) {
        try {
            PackageInfo pkgInfo = this.mIPackageManager.getPackageInfo(pkg, 0L, userHandle);
            if (pkgInfo == null) {
                return false;
            }
            return true;
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "isAllowDisableLaunch packageNames = " + pkg + " check failed! " + e);
            return false;
        }
    }

    /* JADX WARN: Can't wrap try/catch for region: R(11:33|34|(2:95|35)|(13:(3:104|38|(2:108|40)(1:110))(1:109)|45|(1:47)(1:48)|49|50|51|(1:54)|55|(3:57|(1:59)(1:60)|61)|63|64|115|112)(2:107|65)|97|66|111|67|113|112|31) */
    /* JADX WARN: Code restructure failed: missing block: B:68:0x0148, code lost:
    
        r0 = e;
     */
    /* JADX WARN: Removed duplicated region for block: B:33:0x006e A[Catch: all -> 0x019f, TRY_LEAVE, TryCatch #7 {all -> 0x019f, blocks: (B:30:0x0058, B:31:0x0068, B:33:0x006e, B:35:0x0075, B:45:0x0099, B:49:0x00a4), top: B:102:0x0058 }] */
    /* JADX WARN: Removed duplicated region for block: B:75:0x0184 A[Catch: all -> 0x01b0, TryCatch #0 {all -> 0x01b0, blocks: (B:66:0x0123, B:51:0x00ba, B:54:0x00c7, B:55:0x00cf, B:57:0x00dc, B:61:0x0104, B:63:0x0116, B:72:0x014f, B:90:0x01ae, B:73:0x0178, B:75:0x0184, B:77:0x0195, B:79:0x0199, B:80:0x019c, B:86:0x01a7), top: B:94:0x0037 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean setAppDisabledAppList(android.content.ComponentName r28, int r29, java.util.List<java.lang.String> r30, boolean r31, int r32) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 434
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.setAppDisabledAppList(android.content.ComponentName, int, java.util.List, boolean, int):boolean");
    }

    private List<String> getAppDisabledAppList(ComponentName admin, int listId, int userHandle) {
        Collection<? extends String> appDisabledApplist = getListStringPolicy(admin, listId, userHandle, false);
        List<String> all = new ArrayList<>();
        if (this.mDisableListPkgs != null) {
            all.addAll(this.mDisableListPkgs);
        }
        if (appDisabledApplist != null) {
            all.addAll(appDisabledApplist);
        }
        return all;
    }

    private boolean setAppPersistentAppList(ComponentName admin, int listId, List<String> keys, boolean isAdd, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_APP_RUNNING, userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                if (keys != null && !keys.isEmpty()) {
                    List<String> relatedPkgs = getEmmRelatedPkgs(admin == null ? null : admin.getPackageName(), userHandle);
                    List<String> list = new ArrayList<>();
                    long callingId = Binder.clearCallingIdentity();
                    try {
                        for (String pkg : keys) {
                            if (relatedPkgs == null || !relatedPkgs.contains(pkg)) {
                                if (!pkg.equals(admin == null ? null : admin.getPackageName())) {
                                    if ((admin == null ? null : admin.getPackageName()).equals(VIVO_MDM_NAME)) {
                                        list.add(pkg);
                                        VLog.d(VIVO_LOG_TAG, "set persistent app: " + pkg + ", add = " + isAdd + "for vivo api");
                                    } else if (this.mPersistentListPkgs != null && this.mPersistentListPkgs.contains(pkg)) {
                                        list.add(pkg);
                                        VLog.d(VIVO_LOG_TAG, "set persistent app: " + pkg + ", add = " + isAdd + "for vivo xml");
                                    }
                                }
                            }
                            list.add(pkg);
                            VLog.d(VIVO_LOG_TAG, "set persistent app: " + pkg + ", add = " + isAdd);
                        }
                    } catch (Exception e) {
                        try {
                            VLog.e(VIVO_LOG_TAG, "setAppPersistentAppList exception " + e);
                        } catch (Throwable th) {
                            th = th;
                            Binder.restoreCallingIdentity(callingId);
                            throw th;
                        }
                    } catch (Throwable th2) {
                        th = th2;
                        Binder.restoreCallingIdentity(callingId);
                        throw th;
                    }
                    Binder.restoreCallingIdentity(callingId);
                    if (list.size() > 0) {
                        saveListStringPolicy(admin, listId, list, isAdd, userHandle, false);
                        return true;
                    }
                }
                saveListStringPolicy(admin, listId, keys, isAdd, userHandle, false);
                return true;
            }
            return false;
        }
    }

    private List<String> getAppPersistentAppList(ComponentName admin, int listId, int userHandle) {
        Collection<? extends String> appPersistentApplist = getListStringPolicy(admin, listId, userHandle, false);
        List<String> all = new ArrayList<>();
        if (this.mPersistentListPkgs != null) {
            all.addAll(this.mPersistentListPkgs);
        }
        if (appPersistentApplist != null) {
            all.addAll(appPersistentApplist);
        }
        return all;
    }

    private List<String> getThirdPartyAppList(List<String> pkgs, List<String> others, int userHandle) {
        PackageInfo pkgInfo;
        List<String> thirdList = new ArrayList<>();
        for (String pkg : pkgs) {
            try {
                pkgInfo = this.mIPackageManager.getPackageInfo(pkg, 0L, userHandle);
            } catch (Exception e) {
                VLog.w(VIVO_LOG_TAG, "getThirdPartyAppList packageNames = " + pkg + " failed! " + e);
            }
            if (pkgInfo != null && pkgInfo.applicationInfo != null && (!isSystemApp(pkgInfo.applicationInfo) || (others != null && others.contains(pkg)))) {
                thirdList.add(pkg);
            }
        }
        return thirdList;
    }

    private boolean setAppMeteredDataBWList(ComponentName admin, int listId, List<String> keys, boolean isAdd, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_APP_PERMISSION, userHandle);
        if (keys == null || keys.isEmpty()) {
            saveListStringPolicy(admin, listId, keys, isAdd, userHandle, false);
            return true;
        }
        List<String> others = new ArrayList<>(Arrays.asList("com.android.bbkmusic", AUTHORITY, "com.bbk.appstore", QoSConstants.PKG_VIVO_GAME, "com.vivo.wallet", "com.vivo.space", "com.android.VideoPlayer", "com.chaozh.iReader", "com.vivo.email"));
        List<String> thirdList = getThirdPartyAppList(keys, others, userHandle);
        if (thirdList == null || thirdList.isEmpty()) {
            VLog.w(VIVO_LOG_TAG, "setAppMeteredDataBWList failed, para not allowed!");
            return false;
        }
        return saveListStringPolicy(admin, listId, thirdList, isAdd, userHandle, false);
    }

    private boolean setAppWlanDataBWList(ComponentName admin, int listId, List<String> keys, boolean isAdd, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_APP_PERMISSION, userHandle);
        if (keys == null || keys.isEmpty()) {
            saveListStringPolicy(admin, listId, keys, isAdd, userHandle, false);
            return true;
        }
        List<String> others = new ArrayList<>(Arrays.asList("com.android.bbkmusic", "com.android.VideoPlayer"));
        List<String> thirdList = getThirdPartyAppList(keys, others, userHandle);
        if (thirdList == null || thirdList.isEmpty()) {
            VLog.w(VIVO_LOG_TAG, "setAppMeteredDataBWList failed, para not allowed!");
            return false;
        }
        return saveListStringPolicy(admin, listId, keys, isAdd, userHandle, false);
    }

    private boolean silentUnInstallPackage(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_APP_PACKAGE, userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            long callingId = Binder.clearCallingIdentity();
            try {
                try {
                    String packageName = data.getString(BRING_UP_PKGNAME);
                    int flags = data.getInt("args_flag_int");
                    if (TextUtils.isEmpty(packageName)) {
                        return false;
                    }
                    VLog.d(VIVO_LOG_TAG, "silentUnInstallPackage packageName:" + packageName + " flags:" + flags);
                    PackageInfo info = this.mContext.getPackageManager().getPackageInfoAsUser(packageName, 0, userHandle);
                    if (info != null) {
                        VersionedPackage vp = new VersionedPackage(packageName, info.versionCode);
                        this.mIPackageManager.deletePackageVersioned(vp, new PackageManager.LegacyPackageDeleteObserver((IPackageDeleteObserver) null).getBinder(), userHandle, flags);
                    }
                    return true;
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            } catch (PackageManager.NameNotFoundException | RemoteException e) {
                VLog.e(VIVO_LOG_TAG, "silentUnInstallPackage " + e);
                return false;
            }
        }
    }

    public boolean isAllowSlientInstall(int uid) {
        boolean isHavePermission = false;
        int userId = UserHandle.getUserId(uid);
        if (isVivoCustomTool(uid, userId)) {
            return true;
        }
        int N = getVivoUserData(userId).mVivoAdminList.size();
        synchronized (getLockObject()) {
            for (int i = 0; i < N; i++) {
                VivoActiveAdmin ap = getVivoUserData(userId).mVivoAdminList.get(i);
                if (ap != null && ap.getUid() == uid) {
                    List<String> permList = getEmmPermissions(ap.mInfo.getPackageName(), userId);
                    if (permList.contains(EMM_PERMISSION_APP_PACKAGE)) {
                        VLog.i(VIVO_LOG_TAG, "Admin " + getVivoUserData(userId).mVivoAdminList.get(i) + " have permission emm app package");
                        isHavePermission = true;
                    }
                }
            }
        }
        return isVivoEmmUid(uid) && isHavePermission;
    }

    private boolean killProcess(ComponentName admin, Bundle data, int userHandle) throws Throwable {
        ArrayList<String> processList;
        checkCallingEmmPermission(admin, EMM_PERMISSION_APP_RUNNING, userHandle);
        synchronized (getLockObject()) {
            try {
            } catch (Throwable th) {
                th = th;
            }
            try {
                VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
                if (ap == null) {
                    return false;
                }
                long callingId = Binder.clearCallingIdentity();
                try {
                    processList = new ArrayList<>();
                } catch (Exception e) {
                    e = e;
                } catch (Throwable th2) {
                    e = th2;
                    Binder.restoreCallingIdentity(callingId);
                    throw e;
                }
                try {
                    try {
                        processList.addAll(data.getStringArrayList("process_name_list"));
                        if (processList.isEmpty()) {
                            Binder.restoreCallingIdentity(callingId);
                            return false;
                        }
                        List<ActivityManager.RunningAppProcessInfo> processes = this.mActivityManager.getRunningAppProcesses();
                        for (ActivityManager.RunningAppProcessInfo info : processes) {
                            for (int i = 0; i < processList.size(); i++) {
                                if (processList.get(i).equals(info.processName)) {
                                    Process.killProcess(info.pid);
                                    VLog.d(VIVO_LOG_TAG, "kill " + info.processName + " pid = " + info.pid);
                                }
                            }
                        }
                        Binder.restoreCallingIdentity(callingId);
                        return true;
                    } catch (Throwable th3) {
                        e = th3;
                        Binder.restoreCallingIdentity(callingId);
                        throw e;
                    }
                } catch (Exception e2) {
                    e = e2;
                    VLog.e(VIVO_LOG_TAG, "killProcess " + e);
                    Binder.restoreCallingIdentity(callingId);
                    return false;
                }
            } catch (Throwable th4) {
                th = th4;
                throw th;
            }
        }
    }

    private boolean forceStopPackage(ComponentName admin, Bundle data, int userHandle) {
        VivoActiveAdmin ap;
        checkCallingEmmPermission(admin, EMM_PERMISSION_APP_RUNNING, userHandle);
        synchronized (getLockObject()) {
            ap = getVivoActiveAdmin(admin, userHandle);
        }
        if (ap == null) {
            return false;
        }
        long callingId = Binder.clearCallingIdentity();
        try {
            ArrayList<String> packageList = new ArrayList<>();
            packageList.addAll(data.getStringArrayList("package_name_list"));
            if (packageList.isEmpty()) {
                return false;
            }
            for (int i = 0; i < packageList.size(); i++) {
                this.mActivityManager.forceStopPackageAsUserWithMode(packageList.get(i), userHandle, 1);
            }
            return true;
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "forceStopPackage " + e);
            return false;
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    private boolean clearBackgroundApps(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_APP_RUNNING, userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    boolean includeWhite = data.getBoolean("state_boolean");
                    String packageName = ap.mInfo.getPackageName();
                    ArrayList<String> reservePkgLsit = new ArrayList<>();
                    Intent intent = new Intent();
                    intent.setPackage(SPEED_UP_PACKAGE_NAME);
                    intent.setAction(SPEED_UP_ACTION_NAME);
                    intent.putExtra("PKGNAME", packageName);
                    intent.putExtra("INCLUDEWHITE", includeWhite);
                    reservePkgLsit.add(packageName);
                    intent.putStringArrayListExtra("reserve_pkgs", reservePkgLsit);
                    this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
                    return true;
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            }
            return false;
        }
    }

    private Bundle getRunningAppProcesses(ComponentName admin, int userHandle) {
        Bundle bundle;
        ArrayList<ActivityManager.RunningAppProcessInfo> processes;
        int i;
        checkCallingEmmPermission(admin, EMM_PERMISSION_APP_RUNNING, userHandle);
        synchronized (getLockObject()) {
            bundle = new Bundle();
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    try {
                        ArrayList<ActivityManager.RunningAppProcessInfo> processes2 = (ArrayList) this.mActivityManager.getRunningAppProcesses();
                        ArrayList<ActivityManager.RunningAppProcessInfo> list = new ArrayList<>();
                        Intent mainIntent = new Intent("android.intent.action.MAIN", (Uri) null);
                        mainIntent.addCategory("android.intent.category.LAUNCHER");
                        List<ResolveInfo> apps = this.mContext.getPackageManager().queryIntentActivities(mainIntent, 0);
                        Iterator<ActivityManager.RunningAppProcessInfo> it = processes2.iterator();
                        while (it.hasNext()) {
                            ActivityManager.RunningAppProcessInfo appProcess = it.next();
                            int importance = appProcess.importance;
                            if (importance <= 200) {
                                processes = processes2;
                            } else {
                                String[] pkgList = appProcess.pkgList;
                                processes = processes2;
                                int length = pkgList.length;
                                int i2 = 0;
                                while (i2 < length) {
                                    String packageName = pkgList[i2];
                                    Iterator<ResolveInfo> it2 = apps.iterator();
                                    while (true) {
                                        if (!it2.hasNext()) {
                                            i = length;
                                            break;
                                        }
                                        ResolveInfo appInfo = it2.next();
                                        i = length;
                                        String packageName2 = packageName;
                                        if (!TextUtils.equals(appInfo.activityInfo.packageName, packageName2)) {
                                            packageName = packageName2;
                                            length = i;
                                        } else if (!list.contains(appProcess)) {
                                            list.add(appProcess);
                                        }
                                    }
                                    i2++;
                                    length = i;
                                }
                            }
                            processes2 = processes;
                        }
                        bundle.putParcelableArrayList("running_app_list", list);
                        Binder.restoreCallingIdentity(callingId);
                    } finally {
                        Binder.restoreCallingIdentity(callingId);
                    }
                } catch (Exception e) {
                    VLog.e(VIVO_LOG_TAG, "getRunningAppProcesses " + e);
                }
            }
        }
        return bundle;
    }

    /* JADX WARN: Removed duplicated region for block: B:56:0x0172  */
    /* JADX WARN: Removed duplicated region for block: B:57:0x0174  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean setComponentEnabledSetting(android.content.ComponentName r22, int r23, android.os.Bundle r24, int r25) {
        /*
            Method dump skipped, instructions count: 407
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.setComponentEnabledSetting(android.content.ComponentName, int, android.os.Bundle, int):boolean");
    }

    /* JADX WARN: Not initialized variable reg: 11, insn: 0x021d: INVOKE (r11 I:long A[D('callingId' long)]) STATIC call: android.os.Binder.restoreCallingIdentity(long):void A[Catch: all -> 0x0225, MD:(long):void (c)] (LINE:6804), block:B:85:0x021d */
    private boolean setDefaultApp(ComponentName admin, int transId, Bundle data, int userHandle) {
        long callingId;
        checkCallingEmmPermission(admin, "EMM_APPLICATION", userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setDefaultApp para is illegal!");
        }
        ComponentName comp = (ComponentName) data.getParcelable("component_name");
        if (comp == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setDefaultApp para is illegal!");
        }
        boolean disModi = data.getBoolean("state_boolean");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            try {
                callingId = Binder.clearCallingIdentity();
                try {
                    Integer id = new Integer(transId);
                    int N = getVivoUserData(userHandle).mVivoAdminList.size();
                    for (int i = 0; i < N; i++) {
                        VivoActiveAdmin temp = getVivoUserData(userHandle).mVivoAdminList.get(i);
                        if (temp != null) {
                            temp.mDefaultAppInfoMap.put(id, new VivoActiveAdmin.VivoDefaultAppInfo(comp, disModi));
                        }
                    }
                    VLog.i(VIVO_LOG_TAG, "setDefaultApp comp = " + comp);
                    if (transId == 3009) {
                        writeAllowReplaceDesktopState(userHandle);
                        try {
                            ResolveInfo ri = this.mIPackageManager.findPersistentPreferredActivity(getHomeIntent(), userHandle);
                            if (ri != null && ri.getComponentInfo() != null) {
                                this.mIPackageManager.clearPackagePersistentPreferredActivities(ri.getComponentInfo().packageName, userHandle);
                            }
                            if (disModi) {
                                this.mIPackageManager.addPersistentPreferredActivity(getHomeFilter(), comp, userHandle);
                            }
                            this.mIPackageManager.flushPackageRestrictionsAsUser(userHandle);
                        } catch (RemoteException e) {
                        }
                    } else if (transId == 3012) {
                        String name = comp.getPackageName() + "/" + comp.getShortClassName();
                        VLog.i(VIVO_LOG_TAG, "setDefaultInputMethod name = " + name);
                        Settings.Secure.putStringForUser(this.mContentResolver, "enabled_input_methods", name, userHandle);
                        Settings.Secure.putStringForUser(this.mContentResolver, "default_input_method", name, userHandle);
                    } else if (transId == 3008) {
                        SmsApplication.setDefaultApplication(comp.getPackageName(), this.mContext);
                        try {
                            ResolveInfo ri2 = this.mIPackageManager.findPersistentPreferredActivity(getSmsIntent(), userHandle);
                            if (ri2 != null && ri2.getComponentInfo() != null) {
                                VLog.i(VIVO_LOG_TAG, "clearDefaultSMS name = " + ri2.getComponentInfo());
                                this.mIPackageManager.clearPackagePersistentPreferredActivities(ri2.getComponentInfo().packageName, userHandle);
                            }
                            if (disModi) {
                                this.mIPackageManager.addPersistentPreferredActivity(getSmsFilter(), comp, userHandle);
                            }
                            this.mIPackageManager.flushPackageRestrictionsAsUser(userHandle);
                        } catch (RemoteException e2) {
                        }
                    } else if (transId == 3011) {
                        try {
                            ResolveInfo ri3 = this.mIPackageManager.findPersistentPreferredActivity(getEmailIntent(), userHandle);
                            if (ri3 != null && ri3.getComponentInfo() != null) {
                                VLog.i(VIVO_LOG_TAG, "clearDefaultEMAIL name = " + ri3.getComponentInfo());
                                this.mIPackageManager.clearPackagePersistentPreferredActivities(ri3.getComponentInfo().packageName, userHandle);
                            }
                            if (disModi) {
                                this.mIPackageManager.addPersistentPreferredActivity(getEmailFilter(), comp, userHandle);
                            }
                            this.mIPackageManager.flushPackageRestrictionsAsUser(userHandle);
                        } catch (RemoteException e3) {
                        }
                    } else if (transId == 3010) {
                        try {
                            ResolveInfo ri4 = this.mIPackageManager.findPersistentPreferredActivity(getBrowserIntent(), userHandle);
                            if (ri4 != null && ri4.getComponentInfo() != null) {
                                VLog.i(VIVO_LOG_TAG, "clearDefaultBROWSER name = " + ri4.getComponentInfo());
                                this.mIPackageManager.clearPackagePersistentPreferredActivities(ri4.getComponentInfo().packageName, userHandle);
                            }
                            if (disModi) {
                                this.mIPackageManager.addPersistentPreferredActivity(getBrowserFilter(), comp, userHandle);
                            }
                            this.mIPackageManager.flushPackageRestrictionsAsUser(userHandle);
                        } catch (RemoteException e4) {
                        }
                    }
                    Binder.restoreCallingIdentity(callingId);
                    saveVivoSettingsLocked(transId, userHandle);
                    return true;
                } catch (Exception e5) {
                    VLog.e(VIVO_LOG_TAG, "setDefaultApp failed");
                    e5.printStackTrace();
                    return false;
                }
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    private void writeAllowReplaceDesktopState(int userHandle) {
        Settings.Secure.putIntForUser(this.mContentResolver, "desktop_usage_rights_enabled", 1, userHandle);
    }

    private void writeDisallowReplaceDesktopState(int userHandle) {
        Settings.Secure.putIntForUser(this.mContentResolver, "desktop_usage_rights_enabled", 0, userHandle);
    }

    private Intent getHomeIntent() {
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.addCategory("android.intent.category.HOME");
        intent.addCategory("android.intent.category.DEFAULT");
        return intent;
    }

    private IntentFilter getHomeFilter() {
        IntentFilter filter = new IntentFilter("android.intent.action.MAIN");
        filter.addCategory("android.intent.category.HOME");
        filter.addCategory("android.intent.category.DEFAULT");
        return filter;
    }

    private Intent getBrowserIntent() {
        Intent intent = new Intent("android.intent.action.VIEW");
        intent.addCategory("android.intent.category.BROWSABLE");
        intent.setData(Uri.parse("https:"));
        intent.addCategory("android.intent.category.DEFAULT");
        return intent;
    }

    private IntentFilter getBrowserFilter() {
        IntentFilter filter = new IntentFilter("android.intent.action.VIEW");
        filter.addCategory("android.intent.category.BROWSABLE");
        filter.addDataScheme("https");
        filter.addCategory("android.intent.category.DEFAULT");
        return filter;
    }

    private Intent getEmailIntent() {
        Intent intent = new Intent("android.intent.action.SENDTO");
        intent.setData(Uri.parse("mailto:"));
        intent.addCategory("android.intent.category.DEFAULT");
        return intent;
    }

    private IntentFilter getEmailFilter() {
        IntentFilter filter = new IntentFilter("android.intent.action.SENDTO");
        filter.addDataScheme("mailto");
        filter.addCategory("android.intent.category.DEFAULT");
        return filter;
    }

    private Intent getSmsIntent() {
        Intent intent = new Intent("android.intent.action.SENDTO");
        intent.setData(Uri.parse("smsto:"));
        intent.addCategory("android.intent.category.DEFAULT");
        return intent;
    }

    private IntentFilter getSmsFilter() {
        IntentFilter filter = new IntentFilter("android.intent.action.SENDTO");
        filter.addDataScheme("smsto");
        filter.addCategory("android.intent.category.DEFAULT");
        return filter;
    }

    private Bundle getDefaultApp(ComponentName admin, int transId, int userHandle) {
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = null;
            if (admin != null) {
                ap = getVivoActiveAdmin(admin, userHandle);
            } else if (getVivoUserData(userHandle).mVivoAdminList.size() > 0) {
                ap = getVivoUserData(userHandle).mVivoAdminList.get(0);
            }
            Bundle bundle = new Bundle();
            if (ap != null) {
                Integer id = new Integer(transId);
                VivoActiveAdmin.VivoDefaultAppInfo defaultApp = ap.mDefaultAppInfoMap.get(id);
                if (defaultApp == null) {
                    if (transId == 3010 && this.mDefaultBrowser != null) {
                        if (isPkgExist(this.mDefaultBrowser.getPackageName(), userHandle)) {
                            bundle.putParcelable("component_name", this.mDefaultBrowser);
                            bundle.putBoolean("state_boolean", true);
                        }
                    } else if (transId == 3009 && this.mDefaultLauncher != null && isPkgExist(this.mDefaultLauncher.getPackageName(), userHandle)) {
                        bundle.putParcelable("component_name", this.mDefaultLauncher);
                        bundle.putBoolean("state_boolean", true);
                    }
                } else if (defaultApp.componentName != null && isPkgExist(defaultApp.componentName.getPackageName(), userHandle)) {
                    bundle.putParcelable("component_name", defaultApp.componentName);
                    bundle.putBoolean("state_boolean", defaultApp.disableModify);
                    VLog.i(VIVO_LOG_TAG, "getDefaultApp transId = " + transId + ", componentName =" + defaultApp.componentName.flattenToString() + ", disableModify = " + defaultApp.disableModify);
                }
                return bundle;
            }
            if (transId == 3010 && this.mDefaultBrowser != null) {
                if (isPkgExist(this.mDefaultBrowser.getPackageName(), userHandle)) {
                    bundle.putParcelable("component_name", this.mDefaultBrowser);
                    bundle.putBoolean("state_boolean", true);
                }
                return bundle;
            }
            if (transId == 3009 && this.mDefaultLauncher != null) {
                if (isPkgExist(this.mDefaultLauncher.getPackageName(), userHandle)) {
                    bundle.putParcelable("component_name", this.mDefaultLauncher);
                    bundle.putBoolean("state_boolean", true);
                }
                return bundle;
            }
            return null;
        }
    }

    private boolean setLockTaskFeatures(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_APP_RUNNING, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setLockTaskFeatures para is illegal!");
        }
        int flags = data.getInt("state_int");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                this.mService.setLockTaskFeatures(admin, admin == null ? null : admin.getPackageName(), flags);
                return true;
            }
            return false;
        }
    }

    private Bundle getLockTaskFeatures(ComponentName admin, int userHandle) {
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = null;
            if (admin != null) {
                try {
                    ap = getVivoActiveAdmin(admin, userHandle);
                } catch (Throwable th) {
                    throw th;
                }
            }
            String packageName = null;
            if (ap == null) {
                return null;
            }
            DevicePolicyManagerService devicePolicyManagerService = this.mService;
            if (admin != null) {
                packageName = admin.getPackageName();
            }
            int flags = devicePolicyManagerService.getLockTaskFeatures(admin, packageName);
            VLog.i(VIVO_LOG_TAG, "getLockTaskFeatures flags: " + flags);
            Bundle bundle = new Bundle();
            bundle.putInt("state_int", flags);
            return bundle;
        }
    }

    private boolean setLockTaskPackages(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_APP_RUNNING, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setLockTaskPackages para is illegal!");
        }
        String[] packages = data.getStringArray("state_string");
        if (packages == null || packages.length == 0) {
            throw new IllegalArgumentException("IllegalArgumentException: setLockTaskPackages para is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                this.mService.setLockTaskPackages(admin, admin == null ? null : admin.getPackageName(), packages);
                return true;
            }
            return false;
        }
    }

    private Bundle getLockTaskPackages(ComponentName admin, int userHandle) {
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = null;
            if (admin != null) {
                try {
                    ap = getVivoActiveAdmin(admin, userHandle);
                } catch (Throwable th) {
                    throw th;
                }
            }
            String packageName = null;
            if (ap == null) {
                return null;
            }
            DevicePolicyManagerService devicePolicyManagerService = this.mService;
            if (admin != null) {
                packageName = admin.getPackageName();
            }
            String[] packages = devicePolicyManagerService.getLockTaskPackages(admin, packageName);
            if (packages != null) {
                VLog.i(VIVO_LOG_TAG, "getLockTaskPackages packages: " + String.join(VivoWmsFoldUiUtil.COMMA_SEPARATOR, packages));
            }
            Bundle bundle = new Bundle();
            bundle.putStringArray("state_string", packages);
            return bundle;
        }
    }

    private boolean isLockTaskPermitted(ComponentName admin, Bundle data, int userHandle) {
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: isLockTaskPermitted para is illegal!");
        }
        String pkg = data.getString("state_string");
        if (pkg == null) {
            throw new IllegalArgumentException("IllegalArgumentException: isLockTaskPermitted para is illegal!");
        }
        synchronized (getLockObject()) {
            int N = getVivoUserData(userHandle).mVivoAdminList.size();
            VivoActiveAdmin ap = null;
            for (int i = 0; i < N; i++) {
                ap = getVivoUserData(userHandle).mVivoAdminList.get(i);
                if (ap.getUid() == Binder.getCallingUid()) {
                    break;
                }
                ap = null;
            }
            if (ap != null) {
                return this.mService.isLockTaskPermitted(pkg);
            }
            return false;
        }
    }

    private boolean clearAppData(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_APP_PACKAGE, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: clearAppData para is illegal!");
        }
        String packageName = data.getString(BRING_UP_PKGNAME);
        synchronized (getLockObject()) {
            this.mService.clearApplicationUserData(admin, packageName, new IPackageDataObserver.Stub() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl.6
                public void onRemoveCompleted(String pkg, boolean succeeded) {
                }
            });
        }
        return true;
    }

    private boolean setAppNotification(ComponentName admin, int polId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPERATION, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setAppNotification para is illegal!");
        }
        int policy = data.getInt("state_int");
        String packageName = data.getString(BRING_UP_PKGNAME);
        if (policy != 5 && policy != 6) {
            throw new IllegalArgumentException("IllegalArgumentException: setAppNotification input is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null && packageName != null) {
                long callingId = -1;
                try {
                    try {
                        INotificationManager mNotificationService = NotificationManager.getService();
                        VLog.w(VIVO_LOG_TAG, "setAppNotification pkg: " + packageName + ", policy: " + policy);
                        int uid = this.mContext.getPackageManager().getPackageUidAsUser(packageName, userHandle);
                        callingId = Binder.clearCallingIdentity();
                        mNotificationService.setNotificationsEnabledForPackage(packageName, uid, policy == 5);
                        if (callingId != -1) {
                            Binder.restoreCallingIdentity(callingId);
                        }
                        return true;
                    } catch (Exception e) {
                        e.printStackTrace();
                        if (callingId != -1) {
                            Binder.restoreCallingIdentity(callingId);
                        }
                    }
                } catch (Throwable th) {
                    if (callingId != -1) {
                        Binder.restoreCallingIdentity(callingId);
                    }
                    throw th;
                }
            }
            return false;
        }
    }

    private Bundle getAppNotification(ComponentName admin, Bundle data, int userHandle) {
        Bundle bundle;
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: getAppNotification para is illegal!");
        }
        synchronized (getLockObject()) {
            String packageName = data.getString(BRING_UP_PKGNAME);
            bundle = new Bundle();
            if (admin != null) {
                VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
                if (ap != null && packageName != null) {
                    long callingId = -1;
                    try {
                        try {
                            INotificationManager mNotificationService = NotificationManager.getService();
                            int uid = this.mContext.getPackageManager().getPackageUidAsUser(packageName, userHandle);
                            callingId = Binder.clearCallingIdentity();
                            boolean enable = mNotificationService.areNotificationsEnabledForPackage(packageName, uid);
                            VLog.w(VIVO_LOG_TAG, "getAppNotification pkg: " + packageName + ", enable: " + enable);
                            bundle.putInt("state_int", enable ? 5 : 6);
                        } catch (Exception e) {
                            e.printStackTrace();
                            if (callingId != -1) {
                            }
                        }
                        if (callingId != -1) {
                            Binder.restoreCallingIdentity(callingId);
                        }
                    } catch (Throwable th) {
                        if (callingId != -1) {
                            Binder.restoreCallingIdentity(callingId);
                        }
                        throw th;
                    }
                }
            }
        }
        return bundle;
    }

    private boolean addVpnProfile(ComponentName admin, Bundle data, int userHandle) throws Throwable {
        long callingId;
        checkCallingEmmPermission(admin, EMM_PERMISSION_NET_VPN, userHandle);
        long callingId2 = -1;
        synchronized (getLockObject()) {
            try {
                VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
                if (ap == null) {
                    return false;
                }
                try {
                    try {
                        VpnProfile vpnProfile = data.getParcelable("vpn_profile");
                        boolean connect = data.getBoolean("state_boolean");
                        boolean alwaysOn = data.getBoolean("state_boolean2");
                        try {
                            if (vpnProfile == null) {
                                if (-1 != -1) {
                                    Binder.restoreCallingIdentity(-1L);
                                }
                                return false;
                            }
                            try {
                                VLog.w(VIVO_LOG_TAG, "the vpnProfile key is: " + vpnProfile.key);
                                LegacyVpnProfileStore.put("VPN_" + vpnProfile.key, vpnProfile.encode());
                                if (VpnProfile.decode(vpnProfile.key, LegacyVpnProfileStore.get("VPN_" + vpnProfile.key)) == null) {
                                    if (-1 != -1) {
                                        Binder.restoreCallingIdentity(-1L);
                                    }
                                    return false;
                                }
                                if (this.mVpnManager == null) {
                                    this.mVpnManager = (VpnManager) this.mContext.getSystemService(VpnManager.class);
                                }
                                if (alwaysOn) {
                                    long callingId3 = Binder.clearCallingIdentity();
                                    if (!LegacyVpnProfileStore.put("LOCKDOWN_VPN", vpnProfile.key.getBytes())) {
                                        LegacyVpnProfileStore.remove("VPN_" + vpnProfile.key);
                                        if (callingId3 != -1) {
                                            Binder.restoreCallingIdentity(callingId3);
                                        }
                                        return false;
                                    }
                                    callingId = callingId3;
                                } else {
                                    if (connect) {
                                        this.mVpnManager.startLegacyVpn(vpnProfile);
                                    }
                                    callingId = -1;
                                }
                                try {
                                    List<String> keys = new ArrayList<>();
                                    keys.add(vpnProfile.key);
                                    saveListStringPolicy(admin, 3101, keys, true, userHandle, true);
                                    if (callingId != -1) {
                                        try {
                                            Binder.restoreCallingIdentity(callingId);
                                        } catch (Throwable th) {
                                            th = th;
                                            throw th;
                                        }
                                    }
                                    if (alwaysOn) {
                                        try {
                                            try {
                                                callingId = Binder.clearCallingIdentity();
                                                this.mVpnManager.updateLockdownVpn();
                                            } catch (Throwable th2) {
                                                if (callingId != -1) {
                                                    Binder.restoreCallingIdentity(callingId);
                                                }
                                                throw th2;
                                            }
                                        } catch (Exception e) {
                                            VLog.e(VIVO_LOG_TAG, "updateLockdownVpn fail! " + e);
                                            if (callingId != -1) {
                                                Binder.restoreCallingIdentity(callingId);
                                            }
                                            return false;
                                        }
                                    }
                                    if (callingId == -1) {
                                        return true;
                                    }
                                    Binder.restoreCallingIdentity(callingId);
                                    return true;
                                } catch (Exception e2) {
                                    e = e2;
                                    callingId2 = callingId;
                                    VLog.e(VIVO_LOG_TAG, "addVpnProfile fail!");
                                    e.printStackTrace();
                                    if (callingId2 != -1) {
                                        Binder.restoreCallingIdentity(callingId2);
                                    }
                                    return false;
                                } catch (Throwable th3) {
                                    e = th3;
                                    callingId2 = callingId;
                                    if (callingId2 != -1) {
                                        Binder.restoreCallingIdentity(callingId2);
                                    }
                                    throw e;
                                }
                            } catch (Exception e3) {
                                e = e3;
                            } catch (Throwable th4) {
                                e = th4;
                            }
                        } catch (Throwable th5) {
                            th = th5;
                        }
                    } catch (Throwable th6) {
                        e = th6;
                    }
                } catch (Exception e4) {
                    e = e4;
                }
            } catch (Throwable th7) {
                th = th7;
            }
        }
    }

    private Bundle getVpnProfile(ComponentName admin, int userHandle) {
        Bundle bundle;
        synchronized (getLockObject()) {
            bundle = new Bundle();
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                try {
                    ArrayList<? extends Parcelable> arrayList = new ArrayList<>();
                    for (String key : LegacyVpnProfileStore.list("VPN_")) {
                        VpnProfile profile = VpnProfile.decode(key, LegacyVpnProfileStore.get("VPN_" + key));
                        arrayList.add(profile);
                        VLog.i(VIVO_LOG_TAG, "getVpnProfile key: " + profile.key + ", name:" + profile.name);
                    }
                    bundle.putParcelableArrayList("vpn_profile_list", arrayList);
                } catch (Exception e) {
                    VLog.e(VIVO_LOG_TAG, "getVpnProfile fail! " + e);
                }
            }
        }
        return bundle;
    }

    private boolean delVpnProfile(ComponentName admin, Bundle data, int userHandle) {
        long callingId;
        checkCallingEmmPermission(admin, EMM_PERMISSION_NET_VPN, userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            long callingId2 = -1;
            try {
                try {
                    String vpnKey = data.getString("state_string");
                    if (vpnKey == null) {
                        if (-1 != -1) {
                            Binder.restoreCallingIdentity(-1L);
                        }
                        return false;
                    }
                    VLog.w(VIVO_LOG_TAG, "delVpnProfile key is: " + vpnKey);
                    if (this.mVpnManager == null) {
                        this.mVpnManager = (VpnManager) this.mContext.getSystemService(VpnManager.class);
                    }
                    byte[] value = LegacyVpnProfileStore.get("LOCKDOWN_VPN");
                    if (value == null || !vpnKey.equals(new String(value))) {
                        callingId = -1;
                    } else {
                        callingId2 = Binder.clearCallingIdentity();
                        LegacyVpnProfileStore.remove("LOCKDOWN_VPN");
                        this.mVpnManager.updateLockdownVpn();
                        Binder.restoreCallingIdentity(callingId2);
                        callingId = -1;
                    }
                    try {
                        LegacyVpnProfileStore.remove("VPN_" + vpnKey);
                        List<String> keys = new ArrayList<>();
                        keys.add(vpnKey);
                        saveListStringPolicy(admin, 3101, keys, false, userHandle, true);
                        if (callingId != -1) {
                            Binder.restoreCallingIdentity(callingId);
                        }
                        return true;
                    } catch (Exception e) {
                        e = e;
                        callingId2 = callingId;
                        VLog.e(VIVO_LOG_TAG, "delVpnProfile fail! " + e);
                        e.printStackTrace();
                        if (callingId2 != -1) {
                            Binder.restoreCallingIdentity(callingId2);
                        }
                        return false;
                    } catch (Throwable th) {
                        e = th;
                        callingId2 = callingId;
                        if (callingId2 != -1) {
                            Binder.restoreCallingIdentity(callingId2);
                        }
                        throw e;
                    }
                } catch (Exception e2) {
                    e = e2;
                }
            } catch (Throwable th2) {
                e = th2;
            }
        }
    }

    /*  JADX ERROR: Types fix failed
        java.lang.NullPointerException: Cannot invoke "jadx.core.dex.instructions.args.InsnArg.getType()" because "changeArg" is null
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.moveListener(TypeUpdate.java:439)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.runListeners(TypeUpdate.java:232)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.requestUpdate(TypeUpdate.java:212)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.updateTypeForSsaVar(TypeUpdate.java:183)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.updateTypeChecked(TypeUpdate.java:112)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.apply(TypeUpdate.java:83)
        	at jadx.core.dex.visitors.typeinference.TypeUpdate.apply(TypeUpdate.java:56)
        	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.tryPossibleTypes(FixTypesVisitor.java:183)
        	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.deduceType(FixTypesVisitor.java:242)
        	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.tryDeduceTypes(FixTypesVisitor.java:221)
        	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.visit(FixTypesVisitor.java:91)
        */
    /* JADX WARN: Failed to apply debug info
    java.lang.NullPointerException: Cannot invoke "jadx.core.dex.instructions.args.InsnArg.getType()" because "changeArg" is null
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.moveListener(TypeUpdate.java:439)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.runListeners(TypeUpdate.java:232)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.requestUpdate(TypeUpdate.java:212)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.updateTypeForSsaVar(TypeUpdate.java:183)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.updateTypeChecked(TypeUpdate.java:112)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.apply(TypeUpdate.java:83)
    	at jadx.core.dex.visitors.typeinference.TypeUpdate.applyWithWiderIgnoreUnknown(TypeUpdate.java:74)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.applyDebugInfo(DebugInfoApplyVisitor.java:137)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.applyDebugInfo(DebugInfoApplyVisitor.java:133)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.searchAndApplyVarDebugInfo(DebugInfoApplyVisitor.java:75)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.lambda$applyDebugInfo$0(DebugInfoApplyVisitor.java:68)
    	at java.base/java.util.ArrayList.forEach(ArrayList.java:1511)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.applyDebugInfo(DebugInfoApplyVisitor.java:68)
    	at jadx.core.dex.visitors.debuginfo.DebugInfoApplyVisitor.visit(DebugInfoApplyVisitor.java:55)
     */
    /* JADX WARN: Not initialized variable reg: 34, insn: 0x0253: MOVE (r8 I:??[long, double]) = (r34 I:??[long, double] A[D('trafficBytes' long)]), block:B:125:0x0253 */
    private android.os.Bundle getNetworkAppTrafficBytes(android.content.ComponentName r37, int r38, android.os.Bundle r39, int r40) {
        /*
            Method dump skipped, instructions count: 626
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.getNetworkAppTrafficBytes(android.content.ComponentName, int, android.os.Bundle, int):android.os.Bundle");
    }

    private boolean setOverrideApnPolicy(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_NET_APN, userHandle);
        if (policy < 0 || policy > 1) {
            throw new IllegalArgumentException("IllegalArgumentException: setOverrideApnPolicy input is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                try {
                    this.mService.setOverrideApnsEnabled(admin, policy == 0);
                    return true;
                } catch (Exception e) {
                    VLog.e(VIVO_LOG_TAG, "getNetworkAppTrafficBytes fail! " + e);
                }
            }
            return false;
        }
    }

    private int getOverrideApnPolicy(ComponentName admin, int userHandle) {
        int i;
        synchronized (getLockObject()) {
            i = this.mService.isOverrideApnEnabled(admin) ? 0 : 1;
        }
        return i;
    }

    private Bundle addOverrideApn(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_NET_APN, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: addOverrideApn para is illegal!");
        }
        ApnSetting apnSetting = (ApnSetting) data.getParcelable("apn_info");
        if (apnSetting == null) {
            throw new IllegalArgumentException("IllegalArgumentException: addOverrideApn para is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return null;
            }
            Bundle bundle = new Bundle();
            int apnId = this.mService.addOverrideApn(admin, apnSetting);
            VLog.v(VIVO_LOG_TAG, "addOverrideApn apnId:" + apnId);
            bundle.putInt("state_int", apnId);
            return bundle;
        }
    }

    private boolean updateOverrideApn(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_NET_APN, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: updateOverrideApn para is illegal!");
        }
        int apnId = data.getInt("state_int");
        ApnSetting apnSetting = (ApnSetting) data.getParcelable("apn_info");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            return this.mService.updateOverrideApn(admin, apnId, apnSetting);
        }
    }

    private boolean removeOverrideApn(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_NET_APN, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: removeOverrideApn para is illegal!");
        }
        int apnId = data.getInt("state_int");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            return this.mService.removeOverrideApn(admin, apnId);
        }
    }

    private Bundle getOverrideApns(ComponentName admin, int userHandle) {
        synchronized (getLockObject()) {
            Bundle bundle = new Bundle();
            List<ApnSetting> apnList = this.mService.getOverrideApns(admin);
            if (apnList == null) {
                return null;
            }
            bundle.putParcelableArrayList("apn_info", (ArrayList) apnList);
            return bundle;
        }
    }

    private boolean setAlwaysOnVpnPackage(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_NET_VPN, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setAlwaysOnVpnPackage para is illegal!");
        }
        String vpnPackage = data.getString(BRING_UP_PKGNAME);
        boolean lockdown = data.getBoolean("state_boolean");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            return this.mService.setAlwaysOnVpnPackage(admin, vpnPackage, lockdown, (List) null);
        }
    }

    private Bundle getAlwaysOnVpnPackage(ComponentName admin, int userHandle) {
        Bundle bundle;
        synchronized (getLockObject()) {
            bundle = new Bundle();
            String vpnPackage = this.mService.getAlwaysOnVpnPackage(admin);
            VLog.v(VIVO_LOG_TAG, "getAlwaysOnVpnPackage vpnPackage:" + vpnPackage);
            bundle.putString(BRING_UP_PKGNAME, vpnPackage);
        }
        return bundle;
    }

    private boolean setMobileDataPolicy(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_NETWORK, userHandle);
        if (policy != 0 && policy != 1 && policy != 2) {
            throw new IllegalArgumentException("IllegalArgumentException: input is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            int mobileDataPolicy = getIntPolicy(admin, polId, userHandle, false);
            if (mobileDataPolicy != policy) {
                if (!isAllowSetPolicy(admin, polId, userHandle)) {
                    return false;
                }
                long callingId = Binder.clearCallingIdentity();
                try {
                    if (this.mTelephonyManager == null) {
                        try {
                            this.mTelephonyManager = (TelephonyManager) this.mContext.getSystemService("phone");
                        } catch (Exception e) {
                            e = e;
                            try {
                                e.printStackTrace();
                                Binder.restoreCallingIdentity(callingId);
                                return false;
                            } catch (Throwable th) {
                                e = th;
                                Binder.restoreCallingIdentity(callingId);
                                throw e;
                            }
                        } catch (Throwable th2) {
                            e = th2;
                            Binder.restoreCallingIdentity(callingId);
                            throw e;
                        }
                    }
                    if (policy == 1) {
                        if (this.mTelephonyManager.isDataEnabled()) {
                            this.mTelephonyManager.setDataEnabled(false);
                        }
                    } else if (policy == 2 && !this.mTelephonyManager.isDataEnabled()) {
                        this.mTelephonyManager.setDataEnabled(true);
                    }
                    Binder.restoreCallingIdentity(callingId);
                    saveIntPolicy(admin, polId, policy, userHandle, 1, false);
                } catch (Exception e2) {
                    e = e2;
                } catch (Throwable th3) {
                    e = th3;
                }
            }
            return true;
        }
    }

    private boolean setOperationHomeKeyPolicy(ComponentName admin, int polId, int policy, int userHandle) throws Exception {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPER_KEY_EVENT, userHandle);
        if (policy < 0 || policy > 1) {
            throw new IllegalArgumentException("IllegalArgumentException: input is illegal!");
        }
        VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
        int oldpolicy = getIntPolicy(admin, polId, userHandle, false);
        int statusbarPolicy1 = getIntPolicy(admin, 7000, userHandle, false);
        if (ap == null) {
            return false;
        }
        if (oldpolicy != policy) {
            long callingId = Binder.clearCallingIdentity();
            int statusbarPolicy12 = 1 == policy ? statusbarPolicy1 | 2097152 : statusbarPolicy1 & (-2097153);
            try {
                if (this.mStatusBarService == null) {
                    try {
                        this.mStatusBarService = IStatusBarService.Stub.asInterface(ServiceManager.getService("statusbar"));
                    } catch (Exception e) {
                        e = e;
                        VLog.e(VIVO_LOG_TAG, "setOperationHomeKeyPolicy fail! " + e);
                        Binder.restoreCallingIdentity(callingId);
                        return false;
                    } catch (Throwable th) {
                        e = th;
                        Binder.restoreCallingIdentity(callingId);
                        throw e;
                    }
                }
                this.mStatusBarService.disableForUser(statusbarPolicy12, this.mStatusbarToken, ap.mInfo.getPackageName(), userHandle);
            } catch (Exception e2) {
                e = e2;
            } catch (Throwable th2) {
                e = th2;
            }
            try {
                try {
                    saveIntPolicy(admin, 7000, statusbarPolicy12, userHandle, 8, true);
                    saveIntPolicy(admin, polId, policy, userHandle, 2, true);
                    Binder.restoreCallingIdentity(callingId);
                } catch (Throwable th3) {
                    e = th3;
                    Binder.restoreCallingIdentity(callingId);
                    throw e;
                }
            } catch (Exception e3) {
                e = e3;
                VLog.e(VIVO_LOG_TAG, "setOperationHomeKeyPolicy fail! " + e);
                Binder.restoreCallingIdentity(callingId);
                return false;
            }
        }
        return true;
    }

    private boolean setOperationMenuKeyPolicy(ComponentName admin, int polId, int policy, int userHandle) throws Exception {
        int statusbarPolicy1;
        int statusbarPolicy2;
        int statusbarPolicy22;
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPER_KEY_EVENT, userHandle);
        if (policy < 0 || policy > 1) {
            throw new IllegalArgumentException("IllegalArgumentException: input is illegal!");
        }
        VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
        int oldpolicy = getIntPolicy(admin, polId, userHandle, false);
        int statusbarPolicy12 = getIntPolicy(admin, 7000, userHandle, false);
        int statusbarPolicy23 = getIntPolicy(admin, 7001, userHandle, false);
        if (ap == null) {
            return false;
        }
        if (oldpolicy != policy) {
            long callingId = Binder.clearCallingIdentity();
            if (1 == policy) {
                statusbarPolicy1 = statusbarPolicy12 | 16777216;
                statusbarPolicy2 = statusbarPolicy23 | 1;
            } else {
                statusbarPolicy1 = statusbarPolicy12 & (-16777217);
                statusbarPolicy2 = statusbarPolicy23 & (-2);
            }
            try {
                if (this.mStatusBarService == null) {
                    try {
                        this.mStatusBarService = IStatusBarService.Stub.asInterface(ServiceManager.getService("statusbar"));
                    } catch (Exception e) {
                        e = e;
                        VLog.e(VIVO_LOG_TAG, "setOperationMenuKeyPolicy fail! " + e);
                        Binder.restoreCallingIdentity(callingId);
                        return false;
                    } catch (Throwable th) {
                        e = th;
                        Binder.restoreCallingIdentity(callingId);
                        throw e;
                    }
                }
                this.mStatusBarService.disableForUser(statusbarPolicy1, this.mStatusbarToken, ap.mInfo.getPackageName(), userHandle);
                this.mStatusBarService.disable2ForUser(statusbarPolicy2, this.mStatusbarToken, ap.mInfo.getPackageName(), userHandle);
                statusbarPolicy22 = statusbarPolicy2;
            } catch (Exception e2) {
                e = e2;
            } catch (Throwable th2) {
                e = th2;
            }
            try {
                try {
                    saveIntPolicy(admin, 7000, statusbarPolicy1, userHandle, 8, true);
                    saveIntPolicy(admin, 7001, statusbarPolicy22, userHandle, 8, true);
                    saveIntPolicy(admin, polId, policy, userHandle, 2, true);
                    Binder.restoreCallingIdentity(callingId);
                } catch (Throwable th3) {
                    e = th3;
                    Binder.restoreCallingIdentity(callingId);
                    throw e;
                }
            } catch (Exception e3) {
                e = e3;
                VLog.e(VIVO_LOG_TAG, "setOperationMenuKeyPolicy fail! " + e);
                Binder.restoreCallingIdentity(callingId);
                return false;
            }
        }
        return true;
    }

    private boolean setOperationBackKeyPolicy(ComponentName admin, int polId, int policy, int userHandle) throws Exception {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPER_KEY_EVENT, userHandle);
        if (policy < 0 || policy > 1) {
            throw new IllegalArgumentException("IllegalArgumentException: input is illegal!");
        }
        VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
        int oldpolicy = getIntPolicy(admin, polId, userHandle, false);
        int statusbarPolicy1 = getIntPolicy(admin, 7000, userHandle, false);
        if (ap == null) {
            return false;
        }
        if (oldpolicy != policy) {
            long callingId = Binder.clearCallingIdentity();
            int statusbarPolicy12 = 1 == policy ? statusbarPolicy1 | 4194304 : statusbarPolicy1 & (-4194305);
            try {
                if (this.mStatusBarService == null) {
                    try {
                        this.mStatusBarService = IStatusBarService.Stub.asInterface(ServiceManager.getService("statusbar"));
                    } catch (Exception e) {
                        e = e;
                        VLog.e(VIVO_LOG_TAG, "setOperationBackKeyPolicy fail! " + e);
                        Binder.restoreCallingIdentity(callingId);
                        return false;
                    } catch (Throwable th) {
                        e = th;
                        Binder.restoreCallingIdentity(callingId);
                        throw e;
                    }
                }
                this.mStatusBarService.disableForUser(statusbarPolicy12, this.mStatusbarToken, ap.mInfo.getPackageName(), userHandle);
            } catch (Exception e2) {
                e = e2;
            } catch (Throwable th2) {
                e = th2;
            }
            try {
                try {
                    saveIntPolicy(admin, 7000, statusbarPolicy12, userHandle, 8, true);
                    saveIntPolicy(admin, polId, policy, userHandle, 2, true);
                    Binder.restoreCallingIdentity(callingId);
                } catch (Throwable th3) {
                    e = th3;
                    Binder.restoreCallingIdentity(callingId);
                    throw e;
                }
            } catch (Exception e3) {
                e = e3;
                VLog.e(VIVO_LOG_TAG, "setOperationBackKeyPolicy fail! " + e);
                Binder.restoreCallingIdentity(callingId);
                return false;
            }
        }
        return true;
    }

    private boolean setOperationPowerPanelKeyPolicy(ComponentName admin, int polId, int policy, int userHandle) throws Exception {
        checkCallingEmmPermission(admin, "EMM_OPER_POWER_EVENT", userHandle);
        if (policy < 0 || policy > 1) {
            throw new IllegalArgumentException("IllegalArgumentException: input is illegal!");
        }
        VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
        int oldpolicy = getIntPolicy(admin, polId, userHandle, false);
        int statusbarPolicy2 = getIntPolicy(admin, 7001, userHandle, false);
        if (ap == null) {
            return false;
        }
        if (oldpolicy != policy) {
            long callingId = Binder.clearCallingIdentity();
            int statusbarPolicy22 = 1 == policy ? statusbarPolicy2 | 8 : statusbarPolicy2 & (-9);
            try {
                try {
                    if (this.mStatusBarService == null) {
                        try {
                            this.mStatusBarService = IStatusBarService.Stub.asInterface(ServiceManager.getService("statusbar"));
                        } catch (Exception e) {
                            e = e;
                            VLog.e(VIVO_LOG_TAG, "setOperationPowerPanelKeyPolicy fail! " + e);
                            Binder.restoreCallingIdentity(callingId);
                            return false;
                        } catch (Throwable th) {
                            e = th;
                            Binder.restoreCallingIdentity(callingId);
                            throw e;
                        }
                    }
                    this.mStatusBarService.disable2ForUser(statusbarPolicy22, this.mStatusbarToken, ap.mInfo.getPackageName(), userHandle);
                } catch (Exception e2) {
                    e = e2;
                } catch (Throwable th2) {
                    e = th2;
                }
                try {
                    saveIntPolicy(admin, 7001, statusbarPolicy22, userHandle, 8, true);
                    saveIntPolicy(admin, polId, policy, userHandle, 2, true);
                    Binder.restoreCallingIdentity(callingId);
                } catch (Exception e3) {
                    e = e3;
                    VLog.e(VIVO_LOG_TAG, "setOperationPowerPanelKeyPolicy fail! " + e);
                    Binder.restoreCallingIdentity(callingId);
                    return false;
                }
            } catch (Throwable th3) {
                e = th3;
            }
        }
        return true;
    }

    private boolean shutDown(ComponentName admin, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPERATION, userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            long callingId = Binder.clearCallingIdentity();
            if (ap != null) {
                try {
                    ((PowerManager) this.mContext.getSystemService(PowerManager.class)).shutdown(false, null, false);
                    return true;
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            }
            return false;
        }
    }

    private boolean reboot(ComponentName admin, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPERATION, userHandle);
        VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
        if (ap != null) {
            this.mService.reboot(admin);
            return true;
        }
        return false;
    }

    private Bundle captureScreen(ComponentName admin, int userHandle) {
        Bundle mBundle;
        checkCallingEmmPermission(admin, "EMM_OPER_CAPTRUE", userHandle);
        synchronized (getLockObject()) {
            mBundle = new Bundle();
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    try {
                        IWindowManager windowManagerService = WindowManagerGlobal.getWindowManagerService();
                        Point displaySize = new Point();
                        ScreenCapture.CaptureArgs captureArgs = new ScreenCapture.CaptureArgs.Builder().setSourceCrop(new Rect(0, 0, displaySize.x, displaySize.y)).build();
                        ScreenCapture.SynchronousScreenCaptureListener syncScreenCapture = ScreenCapture.createSyncCaptureListener();
                        windowManagerService.captureDisplay(0, captureArgs, syncScreenCapture);
                        ScreenCapture.ScreenshotHardwareBuffer screenshotBuffer = syncScreenCapture.getBuffer();
                        Bitmap screenShot = screenshotBuffer == null ? null : screenshotBuffer.asBitmap();
                        if (screenShot == null) {
                            VLog.v(VIVO_LOG_TAG, "Failed to take fullscreen screenshot");
                        }
                        mBundle.putParcelable("screen_capture_bitmap", screenShot);
                    } finally {
                        Binder.restoreCallingIdentity(callingId);
                    }
                } catch (Exception e) {
                    VLog.e(VIVO_LOG_TAG, "captureScreen fail! " + e);
                    return mBundle;
                }
            }
        }
        return mBundle;
    }

    private boolean setOperationStatusbarPolicy(ComponentName admin, int polId, int policy, int userHandle) throws Exception {
        int statusbarPolicy1;
        int statusbarPolicy2;
        int statusbarPolicy12;
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPER_KEY_EVENT, userHandle);
        if (policy < 0 || policy > 1) {
            throw new IllegalArgumentException("IllegalArgumentException: input is illegal!");
        }
        VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
        int oldpolicy = getIntPolicy(admin, polId, userHandle, false);
        int statusbarPolicy13 = getIntPolicy(admin, 7000, userHandle, false);
        int statusbarPolicy22 = getIntPolicy(admin, 7001, userHandle, false);
        if (ap == null) {
            return false;
        }
        if (oldpolicy != policy) {
            long callingId = Binder.clearCallingIdentity();
            if (1 == policy) {
                statusbarPolicy1 = statusbarPolicy13 | VIVO_STATUS_BAR_DISABLE_MASK;
                statusbarPolicy2 = statusbarPolicy22 | 1;
            } else {
                statusbarPolicy1 = statusbarPolicy13 & (-34013185);
                statusbarPolicy2 = statusbarPolicy22 & (-2);
            }
            try {
                if (this.mStatusBarService == null) {
                    try {
                        this.mStatusBarService = IStatusBarService.Stub.asInterface(ServiceManager.getService("statusbar"));
                    } catch (Exception e) {
                        e = e;
                        VLog.e(VIVO_LOG_TAG, "setOperationStatusbarPolicy fail! " + e);
                        Binder.restoreCallingIdentity(callingId);
                        return false;
                    } catch (Throwable th) {
                        e = th;
                        Binder.restoreCallingIdentity(callingId);
                        throw e;
                    }
                }
                this.mStatusBarService.disableForUser(statusbarPolicy1, this.mStatusbarToken, ap.mInfo.getPackageName(), userHandle);
                this.mStatusBarService.disable2ForUser(statusbarPolicy2, this.mStatusbarToken, ap.mInfo.getPackageName(), userHandle);
                statusbarPolicy12 = statusbarPolicy1;
            } catch (Exception e2) {
                e = e2;
            } catch (Throwable th2) {
                e = th2;
            }
            try {
                try {
                    saveIntPolicy(admin, 7000, statusbarPolicy1, userHandle, 8, true);
                    saveIntPolicy(admin, 7001, statusbarPolicy12, userHandle, 8, true);
                    saveIntPolicy(admin, polId, policy, userHandle, 2, true);
                    Binder.restoreCallingIdentity(callingId);
                } catch (Throwable th3) {
                    e = th3;
                    Binder.restoreCallingIdentity(callingId);
                    throw e;
                }
            } catch (Exception e3) {
                e = e3;
                VLog.e(VIVO_LOG_TAG, "setOperationStatusbarPolicy fail! " + e);
                Binder.restoreCallingIdentity(callingId);
                return false;
            }
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public VolumeInfo getExternalVolume() {
        if (!isSupportTF) {
            return null;
        }
        if (this.mStorageManager == null) {
            this.mStorageManager = StorageManager.from(this.mContext);
            this.mStorageManager.registerListener(this.mStorageListener);
        }
        List<VolumeInfo> volumes = this.mStorageManager.getVolumes();
        VolumeInfo exVolume = null;
        for (VolumeInfo vol : volumes) {
            if (vol != null && vol.getDisk() != null && vol.getDisk().isSd()) {
                exVolume = vol;
            }
        }
        if (exVolume != null) {
            VLog.d(VIVO_LOG_TAG, "getExternalVolume , path = " + exVolume.path);
        }
        return exVolume;
    }

    /* JADX WARN: Type inference failed for: r6v3, types: [com.android.server.devicepolicy.VivoCustomDpmsImpl$7] */
    private boolean operationFormatSDCard(ComponentName admin, int transId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPER_BACKUP_RESET, userHandle);
        synchronized (getLockObject()) {
            if (!isSupportTF) {
                VLog.d(VIVO_LOG_TAG, "formatSDCard fail for device is not support TF card");
                return false;
            }
            long callingId = Binder.clearCallingIdentity();
            VLog.d(VIVO_LOG_TAG, "formatSDCard from callingId = " + callingId);
            try {
                try {
                    VolumeInfo exVolume = getExternalVolume();
                    if (exVolume == null) {
                        VLog.w(VIVO_LOG_TAG, "formatSDCard failed because the sdcard is not exist!");
                        return false;
                    }
                    int state = exVolume.state;
                    if (2 != state && state != 0 && 6 != state && 1 != state) {
                        VLog.w(VIVO_LOG_TAG, "formatSDCard failed because the sdcard's state is " + state);
                        return false;
                    }
                    new Thread() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl.7
                        @Override // java.lang.Thread, java.lang.Runnable
                        public void run() {
                            try {
                                VolumeInfo exVolume2 = VivoCustomDpmsImpl.this.getExternalVolume();
                                if (exVolume2 == null) {
                                    VLog.w(VivoCustomDpmsImpl.VIVO_LOG_TAG, "run formatSDCard failed because the sdcard is not exist!");
                                    return;
                                }
                                VivoCustomDpmsImpl.this.iStorageManager.unmount(exVolume2.id);
                                VivoCustomDpmsImpl.this.mIsDoingUnmount = true;
                                VLog.d(VivoCustomDpmsImpl.VIVO_LOG_TAG, "formatSDCard unmountVolume end!");
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                    }.start();
                    VLog.d(VIVO_LOG_TAG, "formatSDCard end");
                    return true;
                } catch (Exception e) {
                    VLog.e(VIVO_LOG_TAG, "Failed to get state from storage manager", e);
                    return false;
                }
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    private boolean setScreenCapturePolicy(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, "EMM_OPER_CAPTRUE", userHandle);
        if (policy < 0 || policy > 1) {
            throw new IllegalArgumentException("IllegalArgumentException: setScreenCapturePolicy input is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                this.mService.setScreenCaptureDisabled(admin, admin == null ? null : admin.getPackageName(), policy == 1, false);
                return true;
            }
            return false;
        }
    }

    private int getScreenCapturePolicy(ComponentName admin, int userHandle) {
        int i;
        synchronized (getLockObject()) {
            boolean result = this.mService.getScreenCaptureDisabled(admin, userHandle, false);
            i = result ? 1 : 0;
        }
        return i;
    }

    private boolean setAutoTimeOffPolicy(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPER_DATA_TIME, userHandle);
        if (policy < 0 || policy > 1) {
            throw new IllegalArgumentException("IllegalArgumentException: setAutoTimeOffPolicy input is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            this.mService.setAutoTimeRequired(admin, policy == 1);
            return true;
        }
    }

    private int getAutoTimeOffPolicy(ComponentName admin, int userHandle) {
        int i;
        synchronized (getLockObject()) {
            boolean result = this.mService.getAutoTimeRequired();
            i = result ? 1 : 0;
        }
        return i;
    }

    private boolean wipeData(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPER_BACKUP_RESET, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: wipeData para is illegal!");
        }
        int flags = data.getInt("state_int");
        VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
        if (ap != null) {
            this.mService.wipeDataWithReason(admin == null ? null : admin.getPackageName(), flags, "vivo_enterprise", false, false);
            return true;
        }
        return false;
    }

    private boolean setVolumeLongPressPolicy(ComponentName admin, int transId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPER_KEY_EVENT, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setVolumeLongPressPolicy para is illegal!");
        }
        String packageName = data.getString(BRING_UP_PKGNAME);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                int N = getVivoUserData(userHandle).mVivoAdminList.size();
                for (int i = 0; i < N; i++) {
                    VivoActiveAdmin ap2 = getVivoUserData(userHandle).mVivoAdminList.get(i);
                    ap2.operationVolumeLongPressPolicy = packageName;
                }
                saveVivoSettingsLocked(transId, userHandle);
                return true;
            }
            return false;
        }
    }

    private Bundle getVolumeLongPressPolicy(ComponentName admin, int userHandle) {
        synchronized (getLockObject()) {
            Bundle bundle = new Bundle();
            VivoActiveAdmin ap = null;
            if (admin != null) {
                ap = getVivoActiveAdmin(admin, userHandle);
            } else if (getVivoUserData(userHandle).mVivoAdminList.size() > 0) {
                ap = getVivoUserData(userHandle).mVivoAdminList.get(0);
            }
            if (ap == null) {
                return null;
            }
            bundle.putString(BRING_UP_PKGNAME, ap.operationVolumeLongPressPolicy);
            VLog.v(VIVO_LOG_TAG, "getVolumeLongPressPolicy package:" + ap.operationVolumeLongPressPolicy);
            return bundle;
        }
    }

    private boolean setMockLocationPolicy(ComponentName admin, int polId, int policy, int userHandle) {
        List<AppOpsManager.PackageOps> packageOps;
        char c;
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPERATION, userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            int i = 0;
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                if (policy != 1) {
                    return saveIntPolicy(admin, polId, policy, userHandle, 2, true);
                }
                try {
                    try {
                        char c2 = ':';
                        List<AppOpsManager.PackageOps> packageOps2 = this.mAppOpsManager.getPackagesForOps(new int[]{58});
                        if (packageOps2 != null && packageOps2.size() > 0) {
                            for (AppOpsManager.PackageOps packageOp : packageOps2) {
                                if (((AppOpsManager.OpEntry) packageOp.getOps().get(i)).getMode() != 2) {
                                    ApplicationInfo ai = this.mContext.getPackageManager().getApplicationInfo(packageOp.getPackageName(), 512);
                                    packageOps = packageOps2;
                                    c = ':';
                                    this.mAppOpsManager.setMode(58, ai.uid, packageOp.getPackageName(), 2);
                                } else {
                                    packageOps = packageOps2;
                                    c = c2;
                                }
                                c2 = c;
                                packageOps2 = packageOps;
                                i = 0;
                            }
                        }
                        return saveIntPolicy(admin, polId, policy, userHandle, 2, true);
                    } finally {
                        Binder.restoreCallingIdentity(callingId);
                    }
                } catch (Exception e) {
                    VLog.e(VIVO_LOG_TAG, "setMockLocationPolicy fail! " + e.getMessage());
                    Binder.restoreCallingIdentity(callingId);
                }
            }
            return false;
        }
    }

    private boolean setTelecomMaskType(ComponentName admin, int policy, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_TELECOM, userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    try {
                        if (policy < 0 || policy >= 4) {
                            throw new IllegalArgumentException("IllegalArgumentException: setTelecomMaskType para is illegal!");
                        }
                        SystemProperties.set("persist.vivo.number.mask.mode", Integer.toString(policy));
                    } finally {
                        Binder.restoreCallingIdentity(callingId);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    return false;
                }
            }
        }
        return true;
    }

    private int getTelecomMaskType(ComponentName admin, int userHandle) {
        int policy = 0;
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    try {
                        policy = Integer.valueOf(SystemProperties.get("persist.vivo.number.mask.mode", "0")).intValue();
                    } catch (Exception e) {
                        e.printStackTrace();
                        Binder.restoreCallingIdentity(callingId);
                    }
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            }
        }
        return policy;
    }

    private boolean setOperationAiKeyPolicy(ComponentName admin, int polId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPER_KEY_EVENT, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setOperationAiKeyPolicy para is illegal!");
        }
        String packageName = data.getString(BRING_UP_PKGNAME);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                int N = getVivoUserData(userHandle).mVivoAdminList.size();
                for (int i = 0; i < N; i++) {
                    VivoActiveAdmin ap2 = getVivoUserData(userHandle).mVivoAdminList.get(i);
                    ap2.operationAiKeyPolicy = packageName;
                }
                saveVivoSettingsLocked(polId, userHandle);
                return true;
            }
            return false;
        }
    }

    private Bundle getOperationAiKeyPolicy(ComponentName admin, int userHandle) {
        synchronized (getLockObject()) {
            Bundle bundle = new Bundle();
            VivoActiveAdmin ap = null;
            if (admin != null) {
                ap = getVivoActiveAdmin(admin, userHandle);
            } else if (getVivoUserData(userHandle).mVivoAdminList.size() > 0) {
                ap = getVivoUserData(userHandle).mVivoAdminList.get(0);
            }
            if (ap == null) {
                return null;
            }
            bundle.putString(BRING_UP_PKGNAME, ap.operationAiKeyPolicy);
            VLog.v(VIVO_LOG_TAG, "getOperationAiKeyPolicy operationAiKeyPolicy:" + ap.operationAiKeyPolicy);
            return bundle;
        }
    }

    private boolean setEyeProtectionPolicy(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPERATION, userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            long callingId = Binder.clearCallingIdentity();
            try {
                if (ap != null) {
                    try {
                        ColorDisplayManager mColorDisplayManager = (ColorDisplayManager) this.mContext.getSystemService(ColorDisplayManager.class);
                        if (policy == 5) {
                            return mColorDisplayManager.setNightDisplayActivated(true);
                        }
                        if (policy == 6) {
                            return mColorDisplayManager.setNightDisplayActivated(false);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        Binder.restoreCallingIdentity(callingId);
                    }
                }
                return false;
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    private int getEyeProtectionPolicy(ComponentName admin, int userHandle) {
        int isDisplay;
        synchronized (getLockObject()) {
            isDisplay = 6;
            try {
                ColorDisplayManager mColorDisplayManager = (ColorDisplayManager) this.mContext.getSystemService(ColorDisplayManager.class);
                if (mColorDisplayManager.isNightDisplayActivated()) {
                    isDisplay = 5;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return isDisplay;
    }

    private boolean setSysTime(ComponentName admin, int polId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPERATION, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setOperationAiKeyPolicy para is illegal!");
        }
        boolean success = false;
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                if (this.mService.getAutoTimeRequired()) {
                    return false;
                }
                String packageName = null;
                this.mService.setAutoTimeEnabled(admin, admin == null ? null : admin.getPackageName(), false);
                this.mService.setAutoTimeZoneEnabled(admin, admin == null ? null : admin.getPackageName(), false);
                long millis = data.getLong("state_long");
                String timeZone = data.getString("state_string");
                if (!TextUtils.isEmpty(timeZone)) {
                    if (!this.mService.setTimeZone(admin, admin == null ? null : admin.getPackageName(), timeZone)) {
                        return false;
                    }
                    success = true;
                }
                if (millis != 0) {
                    DevicePolicyManagerService devicePolicyManagerService = this.mService;
                    if (admin != null) {
                        packageName = admin.getPackageName();
                    }
                    if (!devicePolicyManagerService.setTime(admin, packageName, millis)) {
                        return false;
                    }
                    success = true;
                }
            }
            return success;
        }
    }

    private boolean setDesktopWallpaper(ComponentName admin, int polId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPERATION, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setOperationAiKeyPolicy para is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    Bitmap bitmap = (Bitmap) data.getParcelable("screen_capture_bitmap");
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos);
                    InputStream is = new ByteArrayInputStream(baos.toByteArray());
                    WallpaperManager.getInstance(this.mContext).setStream(is, null, true, 1);
                } catch (IOException e) {
                    e.printStackTrace();
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
                return true;
            }
            return false;
        }
    }

    private boolean setLockWallpaper(ComponentName admin, int polId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPERATION, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setOperationAiKeyPolicy para is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            long callingId = Binder.clearCallingIdentity();
            try {
                try {
                    Bitmap bitmap = (Bitmap) data.getParcelable("screen_capture_bitmap");
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos);
                    InputStream is = new ByteArrayInputStream(baos.toByteArray());
                    WallpaperManager.getInstance(this.mContext).onWallpaperType(false);
                    WallpaperManager.getInstance(this.mContext).setStream(is, null, true, 2);
                    Binder.restoreCallingIdentity(callingId);
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
            return true;
        }
    }

    private boolean setMagazineLockPolicy(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPERATION, userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            long callingId = Binder.clearCallingIdentity();
            try {
                try {
                    Settings.Global.putInt(this.mContext.getContentResolver(), "custom_magazine_enable", -1);
                    if (policy == 5) {
                        Settings.Global.putInt(this.mContext.getContentResolver(), "custom_magazine_enable", 1);
                    } else {
                        if (policy != 6) {
                            throw new IllegalArgumentException("IllegalArgumentException: setMagazineLockPolicy para is illegal!");
                        }
                        Settings.Global.putInt(this.mContext.getContentResolver(), "custom_magazine_enable", 0);
                    }
                    Binder.restoreCallingIdentity(callingId);
                } catch (Exception e) {
                    e.printStackTrace();
                }
                return true;
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    private boolean startLockApp(ComponentName admin, int polId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_APP_RUNNING, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setOperationAiKeyPolicy para is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                boolean inLockTaskPackages = false;
                String[] packages = this.mService.getLockTaskPackages(admin, admin == null ? null : admin.getPackageName());
                if (packages != null && packages.length != 0) {
                    long callingId = Binder.clearCallingIdentity();
                    try {
                        try {
                            for (String pkg : packages) {
                                if (pkg.equals(this.mActivityManager.getRunningTasks(1).get(0).topActivity.getPackageName())) {
                                    inLockTaskPackages = true;
                                }
                            }
                            if (!inLockTaskPackages) {
                                return false;
                            }
                            boolean isAdd = data.getBoolean("state_boolean");
                            List<ActivityAssistInfo> topVisibleActivities = ((ActivityTaskManagerInternal) LocalServices.getService(ActivityTaskManagerInternal.class)).getTopVisibleActivities();
                            if (isAdd) {
                                ActivityTaskManager.getService().getActivityClientController().startLockTaskModeByToken(topVisibleActivities.get(0).getActivityToken());
                            } else {
                                ((ActivityTaskManagerInternal) LocalServices.getService(ActivityTaskManagerInternal.class)).clearLockedTasks("VIVO_TRANSACTION_APP_START_LOCK_TASK");
                            }
                            return true;
                        } catch (Exception e) {
                            e.printStackTrace();
                            Binder.restoreCallingIdentity(callingId);
                        }
                    } finally {
                        Binder.restoreCallingIdentity(callingId);
                    }
                }
                return false;
            }
            return false;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:14:0x002f A[Catch: all -> 0x0086, DONT_GENERATE, TRY_LEAVE, TryCatch #1 {, blocks: (B:10:0x0022, B:12:0x0028, B:13:0x002c, B:14:0x002f, B:17:0x003d, B:18:0x0040, B:21:0x004c, B:22:0x004f, B:25:0x005b, B:26:0x005e, B:33:0x007d, B:34:0x0081, B:36:0x0083, B:16:0x0033, B:20:0x0042, B:24:0x0051, B:31:0x0063), top: B:47:0x0022, inners: #0 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean setSettingProvider(android.content.ComponentName r11, int r12, android.os.Bundle r13, int r14) {
        /*
            r10 = this;
            java.lang.String r0 = "EMM_OPERATION"
            r10.checkCallingEmmPermission(r11, r0, r14)
            if (r13 == 0) goto L91
            java.lang.String r0 = "state_string"
            java.lang.String r0 = r13.getString(r0)
            java.lang.String r1 = "state_string2"
            java.lang.String r1 = r13.getString(r1)
            if (r0 == 0) goto L89
            boolean r2 = r0.isEmpty()
            if (r2 != 0) goto L89
            java.lang.Object r2 = r10.getLockObject()
            monitor-enter(r2)
            com.android.server.devicepolicy.VivoCustomDpmsImpl$VivoActiveAdmin r3 = r10.getVivoActiveAdmin(r11, r14)     // Catch: java.lang.Throwable -> L86
            if (r3 == 0) goto L83
            long r4 = android.os.Binder.clearCallingIdentity()     // Catch: java.lang.Throwable -> L86
            switch(r12) {
                case 3216: goto L51;
                case 3217: goto L42;
                case 3218: goto L33;
                default: goto L2f;
            }     // Catch: java.lang.Throwable -> L86
        L2f:
            android.os.Binder.restoreCallingIdentity(r4)     // Catch: java.lang.Throwable -> L86
            goto L82
        L33:
            android.content.Context r6 = r10.mContext     // Catch: java.lang.Throwable -> L60 java.lang.Exception -> L62
            android.content.ContentResolver r6 = r6.getContentResolver()     // Catch: java.lang.Throwable -> L60 java.lang.Exception -> L62
            boolean r6 = android.provider.Settings.Secure.putStringForUser(r6, r0, r1, r14)     // Catch: java.lang.Throwable -> L60 java.lang.Exception -> L62
            android.os.Binder.restoreCallingIdentity(r4)     // Catch: java.lang.Throwable -> L86
            monitor-exit(r2)     // Catch: java.lang.Throwable -> L86
            return r6
        L42:
            android.content.Context r6 = r10.mContext     // Catch: java.lang.Throwable -> L60 java.lang.Exception -> L62
            android.content.ContentResolver r6 = r6.getContentResolver()     // Catch: java.lang.Throwable -> L60 java.lang.Exception -> L62
            boolean r6 = android.provider.Settings.Global.putStringForUser(r6, r0, r1, r14)     // Catch: java.lang.Throwable -> L60 java.lang.Exception -> L62
            android.os.Binder.restoreCallingIdentity(r4)     // Catch: java.lang.Throwable -> L86
            monitor-exit(r2)     // Catch: java.lang.Throwable -> L86
            return r6
        L51:
            android.content.Context r6 = r10.mContext     // Catch: java.lang.Throwable -> L60 java.lang.Exception -> L62
            android.content.ContentResolver r6 = r6.getContentResolver()     // Catch: java.lang.Throwable -> L60 java.lang.Exception -> L62
            boolean r6 = android.provider.Settings.System.putStringForUser(r6, r0, r1, r14)     // Catch: java.lang.Throwable -> L60 java.lang.Exception -> L62
            android.os.Binder.restoreCallingIdentity(r4)     // Catch: java.lang.Throwable -> L86
            monitor-exit(r2)     // Catch: java.lang.Throwable -> L86
            return r6
        L60:
            r6 = move-exception
            goto L7d
        L62:
            r6 = move-exception
            java.lang.String r7 = "VDPMS"
            java.lang.StringBuilder r8 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L60
            r8.<init>()     // Catch: java.lang.Throwable -> L60
            java.lang.String r9 = "setSettingProvider fail! "
            java.lang.StringBuilder r8 = r8.append(r9)     // Catch: java.lang.Throwable -> L60
            java.lang.StringBuilder r8 = r8.append(r6)     // Catch: java.lang.Throwable -> L60
            java.lang.String r8 = r8.toString()     // Catch: java.lang.Throwable -> L60
            com.vivo.common.utils.VLog.e(r7, r8)     // Catch: java.lang.Throwable -> L60
            goto L2f
        L7d:
            android.os.Binder.restoreCallingIdentity(r4)     // Catch: java.lang.Throwable -> L86
            throw r6     // Catch: java.lang.Throwable -> L86
        L82:
        L83:
            monitor-exit(r2)     // Catch: java.lang.Throwable -> L86
            r2 = 0
            return r2
        L86:
            r3 = move-exception
            monitor-exit(r2)     // Catch: java.lang.Throwable -> L86
            throw r3
        L89:
            java.lang.IllegalArgumentException r2 = new java.lang.IllegalArgumentException
            java.lang.String r3 = "IllegalArgumentException: setSettingProvider input is illegal!"
            r2.<init>(r3)
            throw r2
        L91:
            java.lang.IllegalArgumentException r0 = new java.lang.IllegalArgumentException
            java.lang.String r1 = "IllegalArgumentException: setSettingProvider para is illegal!"
            r0.<init>(r1)
            throw r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.setSettingProvider(android.content.ComponentName, int, android.os.Bundle, int):boolean");
    }

    private boolean setCustomSettingsMenu(ComponentName admin, int listId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_APP_RUNNING, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setCustomSettingsMenu para is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                ArrayList<String> list = data.getStringArrayList("component_name_list");
                saveListStringPolicy(admin, listId, list, true, userHandle, false);
                return true;
            }
            return false;
        }
    }

    /* JADX WARN: Type inference failed for: r7v1, types: [com.android.server.devicepolicy.VivoCustomDpmsImpl$8] */
    private boolean setTelecomMaskPermissionBwlistPolicy(final ComponentName admin, int polId, final int policy, final int userHandle) throws Throwable {
        checkCallingEmmPermission(admin, EMM_PERMISSION_TELECOM, userHandle);
        synchronized (getLockObject()) {
            try {
                try {
                    final VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
                    if (ap == null) {
                        return false;
                    }
                    int telecomMaskPermissionBwlist = getIntPolicy(admin, polId, userHandle, false);
                    if (telecomMaskPermissionBwlist != policy) {
                        if (!isAllowSetPolicy(admin, polId, userHandle)) {
                            return false;
                        }
                        saveIntPolicy(admin, polId, policy, userHandle, 1, false);
                        new Thread() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl.8
                            @Override // java.lang.Thread, java.lang.Runnable
                            public void run() throws Throwable {
                                try {
                                    VivoCustomDpmsImpl.this.setTelecomMaskPermissionBwlist(admin, ap, policy == 4, userHandle);
                                } catch (RemoteException e) {
                                    e.printStackTrace();
                                }
                            }
                        }.start();
                    }
                    return true;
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

    /* JADX INFO: Access modifiers changed from: private */
    public void setTelecomMaskPermissionBwlist(ComponentName admin, VivoActiveAdmin ap, boolean isOn, int userHandle) throws Throwable {
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.addCategory("android.intent.category.LAUNCHER");
        List<ResolveInfo> resolveInfos = this.mContext.getPackageManager().queryIntentActivities(intent, 0);
        for (ResolveInfo appInfo : resolveInfos) {
            if (appInfo.system) {
                setPermissionGrant(admin, ap, appInfo.activityInfo.packageName, isOn, userHandle);
            }
        }
        InputMethodManager imm = (InputMethodManager) this.mContext.getSystemService("input_method");
        List<InputMethodInfo> methodList = imm.getInputMethodList();
        for (InputMethodInfo mi : methodList) {
            setPermissionGrant(admin, ap, mi.getPackageName(), isOn, userHandle);
        }
        List<PackageInfo> packages = this.mContext.getPackageManager().getInstalledPackages(0);
        for (PackageInfo info : packages) {
            if ((info.applicationInfo.flags & 1) == 0) {
                setPermissionGrant(admin, ap, info.packageName, isOn, userHandle);
            }
            if (this.MASK_PERMISSION_APP_REPLENISH.contains(info.packageName)) {
                setPermissionGrant(admin, ap, info.packageName, isOn, userHandle);
            }
        }
        if (!isOn) {
            try {
                if (this.mIPermissionManager == null) {
                    this.mIPermissionManager = AppGlobals.getPermissionManager();
                }
                try {
                    this.mIPermissionManager.updatePermissionFlagsForAllApps(4, 0, userHandle);
                } catch (RemoteException e) {
                }
            } catch (RemoteException e2) {
            }
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r5v15 */
    /* JADX WARN: Type inference failed for: r5v19 */
    /* JADX WARN: Type inference failed for: r5v20 */
    /* JADX WARN: Type inference failed for: r5v9 */
    private void setPermissionGrant(ComponentName componentName, VivoActiveAdmin vivoActiveAdmin, String str, boolean z, int i) throws Throwable {
        boolean z2;
        String str2;
        String str3;
        int i2;
        List<String> list;
        boolean z3;
        try {
            final CompletableFuture completableFuture = new CompletableFuture();
            RemoteCallback remoteCallback = new RemoteCallback(new RemoteCallback.OnResultListener() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl$$ExternalSyntheticLambda3
                public final void onResult(Bundle bundle) {
                    completableFuture.complete(Boolean.valueOf(bundle != null));
                }
            });
            List<String> appPermissionWhiteListUncheckedLocked = getAppPermissionWhiteListUncheckedLocked(componentName, i);
            List<String> listStringPolicy = getListStringPolicy(componentName, 1306, i, true);
            if (this.MASK_EXEMPT_APP.contains(str)) {
                return;
            }
            if (appPermissionWhiteListUncheckedLocked != null && appPermissionWhiteListUncheckedLocked.contains(str)) {
                return;
            }
            if (this.SPECIAL_MASK_PERMISSION_APP.contains(str)) {
                try {
                    if (this.mPermissionManager == null) {
                        this.mPermissionManager = (PermissionManager) this.mContext.getSystemService(PermissionManager.class);
                    }
                    UserHandle userHandle = new UserHandle(i);
                    list = listStringPolicy;
                    this.mPermissionManager.updatePermissionFlags(str, "android.permission.READ_CALL_LOG", 16, 0, userHandle);
                    PermissionManager permissionManager = this.mPermissionManager;
                    boolean z4 = true;
                    str3 = VIVO_LOG_TAG;
                    i2 = i;
                    z3 = z;
                    str2 = str;
                    try {
                        permissionManager.updatePermissionFlags(str, "android.permission.READ_CONTACTS", 16, 0, userHandle);
                        z2 = z4;
                        if (!z3) {
                            updateMaskPermission(str2, true, i2);
                            VLog.i(str3, "setPermissionGrant updateMaskPermission, isOn = " + z3);
                            z2 = z4;
                        }
                    } catch (Exception e) {
                        e = e;
                        z2 = str3;
                        VLog.e(z2, "setPermissionGrant failed, packageName = " + str2 + ", " + e);
                    }
                } catch (Exception e2) {
                    e = e2;
                    str3 = VIVO_LOG_TAG;
                    i2 = i;
                    str2 = str;
                    z2 = str3;
                    VLog.e(z2, "setPermissionGrant failed, packageName = " + str2 + ", " + e);
                }
            } else {
                list = listStringPolicy;
                z2 = 1;
                str3 = VIVO_LOG_TAG;
                i2 = i;
                z3 = z;
                str2 = str;
            }
            try {
                if (z3) {
                    List<String> list2 = list;
                    if (list2 == null || !list2.contains(str2)) {
                        String str4 = str3;
                        updateMaskPermission(str2, false, i2);
                        setPermissionGrantState(componentName, this.mContext.getPackageName(), str, "android.permission.READ_CALL_LOG", 2, remoteCallback);
                        setPermissionGrantState(componentName, this.mContext.getPackageName(), str, "android.permission.READ_SMS", 2, remoteCallback);
                        setPermissionGrantState(componentName, this.mContext.getPackageName(), str, "android.permission.RECEIVE_SMS", 2, remoteCallback);
                        setPermissionGrantState(componentName, this.mContext.getPackageName(), str, "android.permission.READ_CONTACTS", 2, remoteCallback);
                        VLog.i(str4, "setPermissionGrant DENIED, packageName = " + str2);
                        z2 = str4;
                    } else {
                        VLog.i(str3, "setPermissionGrant GRANTED, packageName = " + str2);
                        updateMaskPermission(str2, z2, i2);
                        String str5 = str3;
                        String str6 = str2;
                        try {
                            setPermissionGrantState(componentName, this.mContext.getPackageName(), str, "android.permission.READ_CALL_LOG", 1, remoteCallback);
                            str2 = str6;
                            z2 = str5;
                            setPermissionGrantState(componentName, this.mContext.getPackageName(), str, "android.permission.READ_SMS", 1, remoteCallback);
                            setPermissionGrantState(componentName, this.mContext.getPackageName(), str, "android.permission.RECEIVE_SMS", 1, remoteCallback);
                            setPermissionGrantState(componentName, this.mContext.getPackageName(), str, "android.permission.READ_CONTACTS", 1, remoteCallback);
                        } catch (Exception e3) {
                            e = e3;
                            str2 = str6;
                            z2 = str5;
                            VLog.e(z2, "setPermissionGrant failed, packageName = " + str2 + ", " + e);
                        }
                    }
                } else {
                    String str7 = str3;
                    setPermissionGrantState(componentName, this.mContext.getPackageName(), str, "android.permission.READ_CALL_LOG", 0, remoteCallback);
                    setPermissionGrantState(componentName, this.mContext.getPackageName(), str, "android.permission.READ_SMS", 0, remoteCallback);
                    setPermissionGrantState(componentName, this.mContext.getPackageName(), str, "android.permission.RECEIVE_SMS", 0, remoteCallback);
                    setPermissionGrantState(componentName, this.mContext.getPackageName(), str, "android.permission.READ_CONTACTS", 0, remoteCallback);
                    VLog.i(str7, "setPermissionGrant DEFAULT, packageName = " + str2);
                    z2 = str7;
                }
            } catch (Exception e4) {
                e = e4;
            }
        } catch (Exception e5) {
            e = e5;
            z2 = VIVO_LOG_TAG;
            str2 = str;
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:34:0x006c  */
    /* JADX WARN: Removed duplicated region for block: B:70:0x0059 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Type inference failed for: r14v0, types: [android.os.UserHandle] */
    /* JADX WARN: Type inference failed for: r14v1 */
    /* JADX WARN: Type inference failed for: r14v3 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void setPermissionGrantState(final android.content.ComponentName r21, final java.lang.String r22, java.lang.String r23, final java.lang.String r24, final int r25, final android.os.RemoteCallback r26) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 246
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.setPermissionGrantState(android.content.ComponentName, java.lang.String, java.lang.String, java.lang.String, int, android.os.RemoteCallback):void");
    }

    static /* synthetic */ void lambda$setPermissionGrantState$4(boolean isPostQAdmin, RemoteCallback callback, String callerPackage, String permission, int grantState, ComponentName admin, Boolean permissionWasSet) {
        if (isPostQAdmin && !permissionWasSet.booleanValue()) {
            callback.sendResult((Bundle) null);
        } else {
            DevicePolicyEventLogger.createEvent(19).setAdmin(callerPackage).setStrings(new String[]{permission}).setInt(grantState).setBoolean(admin == null).write();
            callback.sendResult(Bundle.EMPTY);
        }
    }

    private int getTargetSdk(String packageName, int userId) {
        try {
            ApplicationInfo ai = this.mIPackageManager.getApplicationInfo(packageName, 0L, userId);
            if (ai == null) {
                return 0;
            }
            return ai.targetSdkVersion;
        } catch (RemoteException e) {
            return 0;
        }
    }

    private PermissionControllerManager getPermissionControllerManager(UserHandle user) {
        if (user.equals(this.mContext.getUser())) {
            return (PermissionControllerManager) this.mContext.getSystemService(PermissionControllerManager.class);
        }
        try {
            return (PermissionControllerManager) this.mContext.createPackageContextAsUser(this.mContext.getPackageName(), 0, user).getSystemService(PermissionControllerManager.class);
        } catch (PackageManager.NameNotFoundException notPossible) {
            throw new IllegalStateException(notPossible);
        }
    }

    private boolean isRuntimePermission(String permissionName) throws PackageManager.NameNotFoundException {
        PackageManager packageManager = this.mContext.getPackageManager();
        PermissionInfo permissionInfo = packageManager.getPermissionInfo(permissionName, 0);
        return (permissionInfo.protectionLevel & 15) == 1;
    }

    private boolean setNavigationBarPolicy(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPER_KEY_EVENT, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setNavigationBarPolicy para is illegal!");
        }
        int policy = data.getInt("state_int");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            long callingId = Binder.clearCallingIdentity();
            try {
                if (12 == policy) {
                    Settings.Secure.putIntForUser(this.mContentResolver, "navigation_gesture_on", 0, userHandle);
                } else if (13 == policy) {
                    Settings.Secure.putIntForUser(this.mContentResolver, "navigation_gesture_on", 1, userHandle);
                } else {
                    if (14 == policy) {
                        Settings.Secure.putIntForUser(this.mContentResolver, "navigation_gesture_on", 2, userHandle);
                    }
                    Binder.restoreCallingIdentity(callingId);
                    return true;
                }
                Binder.restoreCallingIdentity(callingId);
                return true;
            } catch (Throwable th) {
                Binder.restoreCallingIdentity(callingId);
                throw th;
            }
        }
    }

    private boolean setCurrentApn(ComponentName admin, int polId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_NET_APN, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setCurrentApn para is illegal!");
        }
        int apnId = data.getInt("state_int");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    int subId = SubscriptionManager.getDefaultDataSubscriptionId();
                    if (subId != -1) {
                        String mccmnc = FtTelephonyAdapter.getFtTelephony(this.mContext).getApnOperator(subId);
                        List<Integer> apnlist = this.apnHelper.getApnList("numeric ='" + mccmnc + "'", userHandle);
                        if (apnlist != null && apnlist.contains(Integer.valueOf(apnId))) {
                            return this.apnHelper.setCurrentApn(apnId, userHandle);
                        }
                    }
                    Binder.restoreCallingIdentity(callingId);
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            }
            return false;
        }
    }

    private Bundle getCurrentApn(ComponentName admin, int userHandle) {
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    Bundle bundle = new Bundle();
                    int apnId = this.apnHelper.getCurrentApn(userHandle);
                    if (apnId != -1) {
                        bundle.putInt("state_int", apnId);
                        return bundle;
                    }
                    Binder.restoreCallingIdentity(callingId);
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            }
            return null;
        }
    }

    private Bundle getApnInfo(ComponentName admin, Bundle data, int userHandle) {
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: getApnInfo para is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return null;
            }
            long callingId = Binder.clearCallingIdentity();
            try {
                Bundle bundle = new Bundle();
                int apnId = data.getInt("state_int");
                ApnSetting apn = this.apnHelper.getApn(apnId, userHandle);
                bundle.putParcelable("apn_info", apn);
                return bundle;
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    private Bundle getApnList(ComponentName admin, int userHandle) {
        String selection;
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return null;
            }
            long callingId = Binder.clearCallingIdentity();
            try {
                String mccmnc1 = "";
                String mccmnc2 = "";
                int[] subIds = SubscriptionManager.getSubId(0);
                if (subIds != null && subIds.length > 0) {
                    mccmnc1 = FtTelephonyAdapter.getFtTelephony(this.mContext).getApnOperator(subIds[0]);
                }
                int[] subIds2 = SubscriptionManager.getSubId(1);
                if (subIds2 != null && subIds2.length > 0) {
                    mccmnc2 = FtTelephonyAdapter.getFtTelephony(this.mContext).getApnOperator(subIds2[0]);
                }
                if (!TextUtils.isEmpty(mccmnc1)) {
                    selection = "numeric ='" + mccmnc1 + "'";
                    if (!TextUtils.isEmpty(mccmnc2)) {
                        selection = selection + " or numeric ='" + mccmnc2 + "'";
                    }
                } else {
                    if (TextUtils.isEmpty(mccmnc2)) {
                        return null;
                    }
                    selection = "numeric ='" + mccmnc2 + "'";
                }
                List<Integer> apnlist = this.apnHelper.getApnList(selection, userHandle);
                Bundle bundle = new Bundle();
                bundle.putIntegerArrayList("apn_info", (ArrayList) apnlist);
                return bundle;
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    private boolean deleteApn(ComponentName admin, int polId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_NET_APN, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: deleteApn para is illegal!");
        }
        int apnId = data.getInt("state_int");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            long callingId = Binder.clearCallingIdentity();
            try {
                return this.apnHelper.deleteApn(apnId, userHandle);
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    private Bundle addApn(ComponentName admin, int polId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_NET_APN, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: addApn para is illegal!");
        }
        ApnSetting apn = (ApnSetting) data.getParcelable("apn_info");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return null;
            }
            long callingId = Binder.clearCallingIdentity();
            try {
                int apnId = this.apnHelper.addApn(apn, userHandle);
                Bundle bundle = new Bundle();
                bundle.putInt("state_int", apnId);
                return bundle;
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    private Bundle getAppRuntime(ComponentName admin, int userId) throws Throwable {
        ArrayList<String> appUsageInfo;
        Calendar beginCal;
        Calendar endCal;
        HashMap<String, String> pidMap;
        String uid;
        HashMap<String, String> pidMap2;
        VivoCustomDpmsImpl vivoCustomDpmsImpl = this;
        vivoCustomDpmsImpl.checkCallingEmmPermission(admin, EMM_PERMISSION_APP_PACKAGE, userId);
        VivoActiveAdmin ap = getVivoActiveAdmin(admin, userId);
        if (ap == null) {
            VLog.d(VIVO_LOG_TAG, "getAppRuntime no allow");
            return null;
        }
        long callingId = Binder.clearCallingIdentity();
        ArrayList<String> appUsageInfo2 = new ArrayList<>();
        HashMap<String, String> pidMap3 = new HashMap<>();
        try {
            List<ActivityManager.RunningAppProcessInfo> processes = vivoCustomDpmsImpl.mActivityManager.getRunningAppProcesses();
            for (ActivityManager.RunningAppProcessInfo info : processes) {
                try {
                    pidMap3.put(info.processName, String.valueOf(info.pid));
                } catch (Exception e) {
                    e = e;
                    appUsageInfo = appUsageInfo2;
                    VLog.d(VIVO_LOG_TAG, "getAppUsageInfo exception : ", e);
                    Binder.restoreCallingIdentity(callingId);
                    Bundle bundle = new Bundle();
                    bundle.putStringArrayList("running_app_list", appUsageInfo);
                    return bundle;
                } catch (Throwable th) {
                    th = th;
                    Binder.restoreCallingIdentity(callingId);
                    throw th;
                }
            }
            beginCal = Calendar.getInstance();
            beginCal.add(6, -1);
            endCal = Calendar.getInstance();
            pidMap = pidMap3;
            appUsageInfo = appUsageInfo2;
        } catch (Exception e2) {
            e = e2;
            appUsageInfo = appUsageInfo2;
        } catch (Throwable th2) {
            th = th2;
        }
        try {
            List<UsageStats> stats = vivoCustomDpmsImpl.mUsageStatsManager.queryUsageStatsForUser(userId, 4, beginCal.getTimeInMillis(), endCal.getTimeInMillis(), false);
            for (UsageStats us : stats) {
                String packageName = us.mPackageName;
                try {
                    uid = String.valueOf(vivoCustomDpmsImpl.mContext.getPackageManager().getPackageUidAsUser(packageName, 0, userId));
                    pidMap2 = pidMap;
                } catch (PackageManager.NameNotFoundException e3) {
                    HashMap<String, String> pidMap4 = pidMap;
                    VLog.e(VIVO_LOG_TAG, "Package not found: " + packageName, e3);
                    vivoCustomDpmsImpl = this;
                    pidMap = pidMap4;
                }
                try {
                    try {
                        String pid = pidMap2.get(packageName);
                        String totalTime = String.valueOf(us.mTotalTimeInForeground);
                        VLog.d(VIVO_LOG_TAG, "getAppRuntime pid:" + pid + " uid:" + uid + " packageName:" + packageName + " totalTime:" + totalTime);
                        appUsageInfo.add(pid + VivoWmsFoldUiUtil.COLON_SEPARATOR + uid + VivoWmsFoldUiUtil.COLON_SEPARATOR + packageName + VivoWmsFoldUiUtil.COLON_SEPARATOR + totalTime);
                        vivoCustomDpmsImpl = this;
                        pidMap = pidMap2;
                    } catch (Throwable th3) {
                        th = th3;
                        Binder.restoreCallingIdentity(callingId);
                        throw th;
                    }
                } catch (Exception e4) {
                    e = e4;
                    VLog.d(VIVO_LOG_TAG, "getAppUsageInfo exception : ", e);
                    Binder.restoreCallingIdentity(callingId);
                    Bundle bundle2 = new Bundle();
                    bundle2.putStringArrayList("running_app_list", appUsageInfo);
                    return bundle2;
                }
            }
        } catch (Exception e5) {
            e = e5;
        } catch (Throwable th4) {
            th = th4;
            Binder.restoreCallingIdentity(callingId);
            throw th;
        }
        Binder.restoreCallingIdentity(callingId);
        Bundle bundle22 = new Bundle();
        bundle22.putStringArrayList("running_app_list", appUsageInfo);
        return bundle22;
    }

    private boolean setSystemLanguage(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPERATION, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setSystemLanguage para is illegal!");
        }
        String language = data.getString("state_string");
        String country = data.getString("state_string2");
        Log.d(VIVO_LOG_TAG, "setSystemLanguage language: " + language + " country : " + country);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    Locale locale = new Locale(language, country);
                    LocalePicker.updateLocale(locale);
                    return true;
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            }
            return false;
        }
    }

    public Bundle getAppPowerState(ComponentName admin, int userId) {
        BatteryUsageStats usageStats;
        VivoCustomDpmsImpl vivoCustomDpmsImpl = this;
        vivoCustomDpmsImpl.checkCallingEmmPermission(admin, EMM_PERMISSION_APP_PACKAGE, userId);
        VivoActiveAdmin ap = getVivoActiveAdmin(admin, userId);
        if (ap == null) {
            Log.d(VIVO_LOG_TAG, "getAppPowerState no allow");
            return null;
        }
        long callingId = Binder.clearCallingIdentity();
        String str = "";
        try {
            try {
                BatteryUsageStats usageStats2 = ((BatteryStatsManager) vivoCustomDpmsImpl.mContext.getSystemService(BatteryStatsManager.class)).getBatteryUsageStats();
                List<UidBatteryConsumer> uidBatteryConsumers = usageStats2.getUidBatteryConsumers();
                int i = 0;
                int size = uidBatteryConsumers.size();
                while (i < size) {
                    UidBatteryConsumer consumer = uidBatteryConsumers.get(i);
                    int uid = vivoCustomDpmsImpl.getRealUid(consumer);
                    String[] packages = vivoCustomDpmsImpl.mIPackageManager.getPackagesForUid(uid);
                    if (packages == null || packages.length <= 0) {
                        usageStats = usageStats2;
                    } else if (consumer.getUid() <= 0) {
                        usageStats = usageStats2;
                    } else if (vivoCustomDpmsImpl.isTypeSystem(consumer.getUid(), packages)) {
                        usageStats = usageStats2;
                    } else {
                        double totalPowerMah = consumer.getConsumedPower();
                        if (totalPowerMah < 0.01d) {
                            usageStats = usageStats2;
                        } else {
                            String pkg = packages[0];
                            usageStats = usageStats2;
                            if (uid == 1000) {
                                pkg = "system";
                            } else if (uid == 1001) {
                                pkg = "phone";
                            }
                            String[] temp = {pkg, String.valueOf(totalPowerMah)};
                            str = str + temp[0] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + temp[1] + "|";
                        }
                    }
                    i++;
                    vivoCustomDpmsImpl = this;
                    usageStats2 = usageStats;
                }
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "getAppPowerState failed!");
                e.printStackTrace();
            }
            Binder.restoreCallingIdentity(callingId);
            Bundle bundle = new Bundle();
            VLog.d(VIVO_LOG_TAG, "str = " + str);
            bundle.putString("running_app_list", str);
            return bundle;
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(callingId);
            throw th;
        }
    }

    private int getRealUid(UidBatteryConsumer consumer) {
        int realUid = consumer.getUid();
        if (UserHandle.getAppIdFromSharedAppGid(consumer.getUid()) > 0) {
            int realUid2 = UserHandle.getUid(0, UserHandle.getAppIdFromSharedAppGid(consumer.getUid()));
            return realUid2;
        }
        return realUid;
    }

    public boolean isTypeSystem(int uid, String[] packages) {
        String[] PACKAGES_SYSTEM = {"com.android.providers.media", "com.android.providers.calendar"};
        if (uid > 1001 && uid <= 3003) {
            return true;
        }
        if (packages != null) {
            for (String packageName : packages) {
                if (ArrayUtils.contains(PACKAGES_SYSTEM, packageName)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean setFontSize(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPERATION, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setFontSize para is illegal!");
        }
        float size = data.getFloat("state_long");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    Settings.System.putFloatForUser(this.mContentResolver, "font_scale", size, userHandle);
                    Settings.System.putFloatForUser(this.mContentResolver, "font_scale_big", size, userHandle);
                    return true;
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            }
            return false;
        }
    }

    private boolean resetApn(ComponentName admin, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_NET_APN, userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    this.mContentResolver.delete(DEFAULTAPN_URI, null, null);
                    return true;
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            }
            return false;
        }
    }

    private boolean setScreenRefreshRate(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPERATION, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setScreenRefreshRate para is illegal!");
        }
        int fresh = data.getInt("state_int");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    Settings.Global.putInt(this.mContentResolver, SETTING_GLOBAL_REFRESH, fresh);
                    return true;
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            }
            return false;
        }
    }

    private boolean setScreenOn(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPERATION, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setScreenOn para is illegal!");
        }
        boolean keepon = data.getBoolean("state_boolean");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    if (keepon) {
                        Settings.System.putIntForUser(this.mContentResolver, "screen_off_timeout", Integer.MAX_VALUE, userHandle);
                    } else {
                        Settings.System.putIntForUser(this.mContentResolver, "screen_off_timeout", 10, userHandle);
                    }
                    return true;
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            }
            return false;
        }
    }

    private Bundle getScreenOn(ComponentName admin, int userHandle) {
        boolean isScreenOn = false;
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                int time = Settings.System.getIntForUser(this.mContentResolver, "screen_off_timeout", 10, userHandle);
                if (time == Integer.MAX_VALUE) {
                    isScreenOn = true;
                }
                Bundle bundle = new Bundle();
                bundle.putBoolean("state_boolean", isScreenOn);
                return bundle;
            }
            return null;
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:136:0x00b2 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Type inference failed for: r2v0, types: [android.content.ComponentName] */
    /* JADX WARN: Type inference failed for: r2v4 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean setDeviceOwner(android.content.ComponentName r25, int r26, android.os.Bundle r27, int r28) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 412
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.setDeviceOwner(android.content.ComponentName, int, android.os.Bundle, int):boolean");
    }

    private boolean setProfileOwner(ComponentName admin, int transId, Bundle data, int userHandle) {
        ComponentName tempcomponent;
        VivoActiveAdmin ap;
        ActiveAdmin activeAdmin;
        int callingUid = Binder.getCallingUid();
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setProfileOwner para is illegal!");
        }
        String name = data.getString(BRING_UP_PKGNAME);
        ComponentName component = (ComponentName) data.getParcelable("component_name");
        if (name == null && component == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setProfileOwner name is null!");
        }
        VivoActiveAdmin ap2 = null;
        List<VivoActiveAdmin> adminList = getVivoUserData(userHandle).mVivoAdminList;
        int N = adminList.size();
        int i = 0;
        while (true) {
            if (i >= N) {
                tempcomponent = admin;
                ap = ap2;
                break;
            }
            VivoActiveAdmin ap3 = adminList.get(i);
            ap2 = ap3;
            if (callingUid != adminList.get(i).getUid()) {
                i++;
            } else {
                ComponentName tempcomponent2 = adminList.get(i).mInfo.getComponent();
                tempcomponent = tempcomponent2;
                ap = ap2;
                break;
            }
        }
        if (ap != null && callingUid == ap.getUid()) {
            checkCallingEmmPermission(tempcomponent, EMM_PERMISSION_ADMIN_OWNER, userHandle);
            if (transId == 3304) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    synchronized (getLockObject()) {
                        activeAdmin = this.mService.getActiveAdminUncheckedLocked(admin, userHandle);
                    }
                    if (activeAdmin == null) {
                        this.mService.setActiveAdmin(admin, true, userHandle);
                    }
                    boolean success = this.mService.setProfileOwner(admin, userHandle);
                    return success;
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            }
            if (transId != 3305) {
                return true;
            }
            try {
                this.mIsEmmAPI = true;
                this.mService.clearProfileOwner(component);
                return true;
            } finally {
                this.mIsEmmAPI = false;
            }
        }
        return false;
    }

    private Bundle getDeviceOwnerInfo(int userHandle) {
        Bundle bundle;
        synchronized (getLockObject()) {
            long callingId = Binder.clearCallingIdentity();
            try {
                this.mIsEmmAPI = true;
                ComponentName component = this.mService.getDeviceOwnerComponent(true);
                String name = this.mService.getDeviceOwnerName();
                int userid = this.mService.getDeviceOwnerUserId();
                this.mIsEmmAPI = false;
                Binder.restoreCallingIdentity(callingId);
                bundle = new Bundle();
                bundle.putParcelable("component_name", component);
                bundle.putString(BRING_UP_PKGNAME, name);
                bundle.putInt("args_flag_int", userid);
                if (component != null) {
                    VLog.i(VIVO_LOG_TAG, "getDeviceOwnerInfo componentName =" + component.flattenToString() + ", userid = " + userid);
                }
            } catch (Throwable th) {
                this.mIsEmmAPI = false;
                Binder.restoreCallingIdentity(callingId);
                throw th;
            }
        }
        return bundle;
    }

    private Bundle getProfileOwnerInfo(int userHandle) {
        Bundle bundle;
        synchronized (getLockObject()) {
            long callingId = Binder.clearCallingIdentity();
            try {
                this.mIsEmmAPI = true;
                ComponentName component = this.mService.getProfileOwnerAsUser(userHandle);
                String name = this.mService.getProfileOwnerName(userHandle);
                this.mIsEmmAPI = false;
                Binder.restoreCallingIdentity(callingId);
                bundle = new Bundle();
                bundle.putParcelable("component_name", component);
                bundle.putString(BRING_UP_PKGNAME, name);
                if (component != null) {
                    VLog.i(VIVO_LOG_TAG, "getProfileOwnerInfo componentName =" + component.flattenToString());
                }
            } catch (Throwable th) {
                this.mIsEmmAPI = false;
                Binder.restoreCallingIdentity(callingId);
                throw th;
            }
        }
        return bundle;
    }

    private boolean setOrganizationName(ComponentName admin, Bundle data, int userHandle) {
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setOrganizationName para is illegal!");
        }
        VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
        if (ap != null) {
            CharSequence name = data.getCharSequence("state_char");
            this.mService.setOrganizationName(admin, admin == null ? null : admin.getPackageName(), name);
            return true;
        }
        return false;
    }

    private Bundle getOrganizationName() {
        Bundle bundle;
        synchronized (getLockObject()) {
            long callingId = Binder.clearCallingIdentity();
            try {
                CharSequence organizationName = this.mService.getDeviceOwnerOrganizationName();
                Binder.restoreCallingIdentity(callingId);
                bundle = new Bundle();
                bundle.putString("state_string", organizationName != null ? organizationName.toString() : null);
            } catch (Throwable th) {
                Binder.restoreCallingIdentity(callingId);
                throw th;
            }
        }
        return bundle;
    }

    /* JADX WARN: Removed duplicated region for block: B:78:0x01ff  */
    /* JADX WARN: Removed duplicated region for block: B:81:0x022a A[Catch: all -> 0x0285, Exception -> 0x028b, TRY_LEAVE, TryCatch #10 {Exception -> 0x028b, all -> 0x0285, blocks: (B:49:0x012f, B:79:0x0201, B:81:0x022a, B:65:0x01b3), top: B:130:0x012f }] */
    /* JADX WARN: Removed duplicated region for block: B:84:0x025b  */
    /* JADX WARN: Removed duplicated region for block: B:86:0x0261 A[Catch: all -> 0x0273, Exception -> 0x0277, TRY_LEAVE, TryCatch #11 {Exception -> 0x0277, all -> 0x0273, blocks: (B:83:0x0257, B:86:0x0261), top: B:128:0x0257 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean setAdminAccessibilityService(android.content.ComponentName r27, int r28, android.os.Bundle r29, int r30) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 719
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.setAdminAccessibilityService(android.content.ComponentName, int, android.os.Bundle, int):boolean");
    }

    private Bundle getAdminAccessibilityService(ComponentName admin, int transId, Bundle data, int userHandle) {
        List<String> adminActiveAccessibilitylist = getListStringPolicy(admin, transId, userHandle, false);
        if (adminActiveAccessibilitylist != null && !adminActiveAccessibilitylist.isEmpty()) {
            Bundle bundle = new Bundle();
            ArrayList<ComponentName> arrayList = new ArrayList<>();
            for (String component : adminActiveAccessibilitylist) {
                arrayList.add(ComponentName.unflattenFromString(component));
                VLog.d(VIVO_LOG_TAG, "getAdminAccessibilityService component = " + component);
            }
            bundle.putParcelableArrayList("component_name_list", arrayList);
            return bundle;
        }
        return null;
    }

    private boolean setPermittedAccessibilityServices(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, "EMM_ADMIN_ACCESSIBILITY", userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setPermittedAccessibilityServices para is illegal!");
        }
        VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
        if (ap != null) {
            ArrayList<String> packageList = data.getStringArrayList("package_name_list");
            return this.mService.setPermittedAccessibilityServices(admin, packageList);
        }
        return false;
    }

    private Bundle getPermittedAccessibilityServices(ComponentName admin, int userHandle) {
        ArrayList<String> permittedList = new ArrayList<>();
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return null;
            }
            List<String> list = this.mService.getPermittedAccessibilityServices(admin);
            if (list != null) {
                permittedList.addAll(list);
                VLog.d(VIVO_LOG_TAG, "getPermittedAccessibilityServices list = " + String.join(VivoWmsFoldUiUtil.COMMA_SEPARATOR, list));
            } else {
                permittedList = null;
            }
            Bundle bundle = new Bundle();
            bundle.putStringArrayList("package_name_list", permittedList);
            return bundle;
        }
    }

    private boolean setAdminDeviceAdmin(ComponentName admin, int transId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_ADMIN_OWNER, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setAdminDeviceAdmin para is illegal!");
        }
        ComponentName comp = (ComponentName) data.getParcelable("component_name");
        if (comp == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setAdminDeviceAdmin para is illegal!");
        }
        boolean isActive = data.getBoolean("state_boolean");
        long callingId = Binder.clearCallingIdentity();
        try {
            if (isActive) {
                this.mService.setActiveAdmin(comp, false, userHandle);
                synchronized (getLockObject()) {
                    if (this.mService.getActiveAdminUncheckedLocked(comp, userHandle) == null) {
                        return false;
                    }
                }
            } else {
                synchronized (getLockObject()) {
                    if (this.mService.getActiveAdminUncheckedLocked(comp, userHandle) == null) {
                        return false;
                    }
                    this.mService.removeActiveAdmin(comp, userHandle);
                    if (!this.mService.isRemovingAdmin(comp, userHandle)) {
                        synchronized (getLockObject()) {
                            if (this.mService.getActiveAdminUncheckedLocked(comp, userHandle) != null) {
                                return false;
                            }
                        }
                    }
                }
            }
            Binder.restoreCallingIdentity(callingId);
            return true;
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "setAdminDeviceAdmin fail! " + e);
            return false;
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    private boolean isAccessibilityServicePermitted(ComponentName admin, int transId, Bundle data, int userHandle) {
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: isAccessibilityServicePermitted para is illegal!");
        }
        String packageName = data.getString(BRING_UP_PKGNAME);
        if (packageName == null) {
            throw new IllegalArgumentException("IllegalArgumentException: isAccessibilityServicePermitted para is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            long callingId = Binder.clearCallingIdentity();
            try {
                return this.mService.isAccessibilityServicePermittedByAdmin(admin, packageName, userHandle);
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "isAccessibilityServicePermitted fail! " + e);
                return false;
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    private Bundle getPermittedAccessibilityServicesForUser(ComponentName admin, int transId, Bundle data, int userHandle) {
        ArrayList<String> permittedList = new ArrayList<>();
        VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
        if (ap == null) {
            return null;
        }
        long callingId = Binder.clearCallingIdentity();
        try {
            List<String> list = this.mService.getPermittedAccessibilityServicesForUser(userHandle);
            if (list == null) {
                return null;
            }
            permittedList.addAll(list);
            VLog.d(VIVO_LOG_TAG, "getPermittedAccessibilityServicesForUser list = " + String.join(VivoWmsFoldUiUtil.COMMA_SEPARATOR, list));
            Binder.restoreCallingIdentity(callingId);
            Bundle bundle = new Bundle();
            bundle.putStringArrayList("package_name_list", permittedList);
            return bundle;
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    private Bundle isDeviceRoot(ComponentName admin, int userHandle) {
        checkCallingEmmPermission(admin, "EMM_SECURITY", userHandle);
        synchronized (getLockObject()) {
            Bundle bundle = new Bundle();
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return null;
            }
            int root = SystemProperties.getInt("sys.vusbd.root", 0);
            bundle.putInt("state_int", root);
            return bundle;
        }
    }

    private boolean lockNow(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_SEC_LOCK_PASSWORD, userHandle);
        synchronized (getLockObject()) {
            new Bundle();
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                this.mService.lockNow(0, admin == null ? null : admin.getPackageName(), false);
                return true;
            }
            return false;
        }
    }

    private boolean setResetPasswordToken(ComponentName admin, int transId, Bundle data, int userHandle) throws Throwable {
        checkCallingEmmPermission(admin, EMM_PERMISSION_SEC_LOCK_PASSWORD, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setResetPasswordToken para is illegal!");
        }
        byte[] token = data.getByteArray("state_byte");
        synchronized (getLockObject()) {
            try {
                VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
                if (ap != null) {
                    long callingId = Binder.clearCallingIdentity();
                    KeyguardManager km = (KeyguardManager) this.mContext.getSystemService("keyguard");
                    String packageName = null;
                    try {
                        try {
                            try {
                                km.createConfirmDeviceCredentialIntent(null, null, userHandle);
                                Binder.restoreCallingIdentity(callingId);
                            } catch (Throwable th) {
                                th = th;
                                throw th;
                            }
                        } catch (Throwable th2) {
                            Binder.restoreCallingIdentity(callingId);
                            throw th2;
                        }
                    } catch (Exception e) {
                        VLog.e(VIVO_LOG_TAG, "setResetPasswordToken fail! " + e);
                        e.printStackTrace();
                        Binder.restoreCallingIdentity(callingId);
                    }
                    try {
                        if (isVivoActiveAdmin(admin, userHandle) && getCustomType() > 0) {
                            DeviceStateCache.getInstance().setHasProfileOwner(userHandle, true);
                        }
                        DevicePolicyManagerService devicePolicyManagerService = this.mService;
                        if (admin != null) {
                            packageName = admin.getPackageName();
                        }
                        if (devicePolicyManagerService.setResetPasswordToken(admin, packageName, token)) {
                            VivoPolicyData policy = getVivoUserData(userHandle);
                            long handle = this.mService.getUserData(userHandle).mPasswordTokenHandle;
                            if (policy.mPasswordToken != handle) {
                                policy.mPasswordToken = handle;
                                try {
                                    saveVivoSettingsLocked(transId, userHandle);
                                } catch (Exception e2) {
                                    e = e2;
                                    VLog.e(VIVO_LOG_TAG, "setResetPasswordToken fail! " + e);
                                    e.printStackTrace();
                                    return false;
                                }
                            }
                            return true;
                        }
                    } catch (Exception e3) {
                        e = e3;
                    }
                }
                return false;
            } catch (Throwable th3) {
                th = th3;
                throw th;
            }
        }
    }

    private boolean clearResetPasswordToken(ComponentName admin, int transId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_SEC_LOCK_PASSWORD, userHandle);
        synchronized (getLockObject()) {
            new Bundle();
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                try {
                    boolean success = this.mService.clearResetPasswordToken(admin, admin == null ? null : admin.getPackageName());
                    VivoPolicyData policy = getVivoUserData(userHandle);
                    policy.mPasswordToken = 0L;
                    saveVivoSettingsLocked(transId, userHandle);
                    return success;
                } catch (Exception e) {
                    VLog.e(VIVO_LOG_TAG, "clearResetPasswordToken fail! " + e);
                    e.printStackTrace();
                }
            }
            return false;
        }
    }

    private Bundle isResetPasswordTokenActive(ComponentName admin, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_SEC_LOCK_PASSWORD, userHandle);
        synchronized (getLockObject()) {
            Bundle bundle = new Bundle();
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            String packageName = null;
            if (ap == null) {
                return null;
            }
            DevicePolicyManagerService devicePolicyManagerService = this.mService;
            if (admin != null) {
                packageName = admin.getPackageName();
            }
            boolean active = devicePolicyManagerService.isResetPasswordTokenActive(admin, packageName);
            VLog.v(VIVO_LOG_TAG, "isResetPasswordTokenActive active:" + active);
            bundle.putBoolean("state_boolean", active);
            return bundle;
        }
    }

    private boolean resetPasswordWithToken(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_SEC_LOCK_PASSWORD, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: resetPasswordWithToken para is illegal!");
        }
        byte[] token = data.getByteArray("state_byte");
        String password = data.getString("state_string");
        int flags = data.getInt("state_int");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            try {
                if (isVivoActiveAdmin(admin, userHandle) && getCustomType() > 0) {
                    DeviceStateCache.getInstance().setHasProfileOwner(userHandle, true);
                }
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "setHasProfileOwner fail! " + e);
                e.printStackTrace();
            }
            boolean success = this.mService.resetPasswordWithToken(admin, admin.getPackageName(), password, token, flags);
            if ((password == null || "".equals(password)) && success) {
                Intent intent = new Intent("com.vivo.secure.keyguard.enable.or.disable");
                intent.putExtra(VivoMultiLandsConstants.CLIENT_ENABLE, false);
                intent.setPackage("com.vivo.fingerprint");
                intent.addFlags(268435456);
                this.mContext.sendBroadcast(intent);
                intent.setPackage("com.vivo.faceunlock");
                this.mContext.sendBroadcast(intent);
            }
            return success;
        }
    }

    private boolean setMaximumTimeToLock(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_SEC_LOCK_PASSWORD, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setMaximumTimeToLock para is illegal!");
        }
        long timeMs = data.getLong("state_long");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                this.mService.setMaximumTimeToLock(admin, admin == null ? null : admin.getPackageName(), timeMs, false);
                return true;
            }
            return false;
        }
    }

    private Bundle getMaximumTimeToLock(ComponentName admin, int userHandle) {
        synchronized (getLockObject()) {
            Bundle bundle = new Bundle();
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return null;
            }
            long timeMs = this.mService.getMaximumTimeToLock(admin, userHandle, false);
            bundle.putLong("state_long", timeMs);
            return bundle;
        }
    }

    private boolean setRequiredStrongAuthTimeout(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_SEC_LOCK_PASSWORD, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setRequiredStrongAuthTimeout para is illegal!");
        }
        long timeMs = data.getLong("state_long");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                this.mService.setRequiredStrongAuthTimeout(admin, admin == null ? null : admin.getPackageName(), timeMs, false);
                return true;
            }
            return false;
        }
    }

    private Bundle getRequiredStrongAuthTimeout(ComponentName admin, int userHandle) {
        synchronized (getLockObject()) {
            Bundle bundle = new Bundle();
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return null;
            }
            long timeMs = this.mService.getRequiredStrongAuthTimeout(admin, userHandle, false);
            bundle.putLong("state_long", timeMs);
            return bundle;
        }
    }

    private boolean setPasswordExpirationTimeout(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_SEC_LOCK_PASSWORD, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setPasswordExpirationTimeout para is illegal!");
        }
        long timeMs = data.getLong("state_long");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                this.mService.setPasswordExpirationTimeout(admin, admin == null ? null : admin.getPackageName(), timeMs, false);
                return true;
            }
            return false;
        }
    }

    private Bundle getPasswordExpirationTimeout(ComponentName admin, int userHandle) {
        synchronized (getLockObject()) {
            Bundle bundle = new Bundle();
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return null;
            }
            long timeMs = this.mService.getPasswordExpirationTimeout(admin, userHandle, false);
            bundle.putLong("state_long", timeMs);
            return bundle;
        }
    }

    private boolean setPasswordQuality(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_SEC_LOCK_PASSWORD, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setPasswordQuality para is illegal!");
        }
        int quality = data.getInt("state_int");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                this.mService.setPasswordQuality(admin, quality, false);
                return true;
            }
            return false;
        }
    }

    private Bundle getPasswordQuality(ComponentName admin, int userHandle) {
        synchronized (getLockObject()) {
            Bundle bundle = new Bundle();
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return null;
            }
            int quality = this.mService.getPasswordQuality(admin, userHandle, false);
            VLog.v(VIVO_LOG_TAG, "getPasswordQuality quality:" + quality);
            bundle.putInt("state_int", quality);
            return bundle;
        }
    }

    private boolean setKeyguardDisabledFeatures(ComponentName admin, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_SEC_LOCK_PASSWORD, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setKeyguardDisabledFeatures para is illegal!");
        }
        int flag = data.getInt("state_int");
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                this.mService.setKeyguardDisabledFeatures(admin, admin == null ? null : admin.getPackageName(), flag, false);
                return true;
            }
            return false;
        }
    }

    private Bundle getKeyguardDisabledFeatures(ComponentName admin, int userHandle) {
        synchronized (getLockObject()) {
            Bundle bundle = new Bundle();
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return null;
            }
            int flag = this.mService.getKeyguardDisabledFeatures(admin, userHandle, false);
            VLog.v(VIVO_LOG_TAG, "getKeyguardDisabledFeatures flag:" + flag);
            bundle.putInt("state_int", flag);
            return bundle;
        }
    }

    private boolean setSystemPermission(ComponentName admin, int transId, Bundle data, int userHandle) {
        checkCallingEmmPermission(admin, EMM_PERMISSION_APP_PERMISSION, userHandle);
        if (data == null) {
            throw new IllegalArgumentException("IllegalArgumentException: setSystemPermission para is illegal!");
        }
        String packageName = data.getString(BRING_UP_PKGNAME);
        String permission = data.getString("permission_string");
        int grantState = data.getInt("state_int");
        if (packageName == null || grantState < 1 || grantState > 4) {
            throw new IllegalArgumentException("IllegalArgumentException: setSystemPermission para is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return false;
            }
            try {
                final CompletableFuture<Boolean> result = new CompletableFuture<>();
                RemoteCallback mRemoteCallback = new RemoteCallback(new RemoteCallback.OnResultListener() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl$$ExternalSyntheticLambda4
                    public final void onResult(Bundle bundle) {
                        result.complete(Boolean.valueOf(bundle != null));
                    }
                });
                setPermissionGrantState(admin, admin == null ? null : admin.getPackageName(), packageName, permission, grantState, mRemoteCallback);
                return true;
            } catch (RemoteException e) {
                e.printStackTrace();
                return false;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int updateAllBgStartUpDB(String pkgName, int curState, int userId) {
        ContentValues values = new ContentValues();
        values.put("pkgname", pkgName);
        values.put(PERMISSION_MANAGER_CURRENT_STATE, Integer.valueOf(curState));
        int updateRet = -1;
        try {
            if (userId == 0) {
                updateRet = this.mContentResolver.update(BG_START_UP_URI, values, "pkgname=?", new String[]{pkgName});
            } else {
                Uri SUB_USER_BG_START_UP_URI = ContentProvider.maybeAddUserId(BG_START_UP_URI, userId);
                updateRet = this.mContentResolver.update(SUB_USER_BG_START_UP_URI, values, "pkgname=?", new String[]{pkgName});
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        VLog.e(VIVO_LOG_TAG, "updateAllBgStartUpDB userId = " + userId + " updateRet = " + updateRet);
        return updateRet;
    }

    private int updateAllControlLockedScreenDB(String pkgName, int curState, int userId) {
        ContentValues values = new ContentValues();
        values.put("pkgname", pkgName);
        values.put(PERMISSION_MANAGER_CURRENT_STATE, Integer.valueOf(curState));
        int updateRet = -1;
        try {
            if (userId == 0) {
                updateRet = this.mContentResolver.update(CONTROL_LOCK_SCRENN_URI, values, "pkgname=?", new String[]{pkgName});
            } else {
                Uri SUB_USER_CONTROL_LOCK_SCRENN_URI = ContentProvider.maybeAddUserId(CONTROL_LOCK_SCRENN_URI, userId);
                updateRet = this.mContentResolver.update(SUB_USER_CONTROL_LOCK_SCRENN_URI, values, "pkgname=?", new String[]{pkgName});
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        VLog.e(VIVO_LOG_TAG, "updateAllControlLockedScreenDB userId = " + userId + " updateRet = " + updateRet);
        return updateRet;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int updateAllBgActivityDB(String pkgName, int curState, int userId) {
        ContentValues values = new ContentValues();
        values.put("pkgname", pkgName);
        values.put(PERMISSION_MANAGER_CURRENT_STATE, Integer.valueOf(curState));
        int updateRet = -1;
        try {
            if (userId == 0) {
                updateRet = this.mContentResolver.update(BG_ACTIVITY_URI, values, "pkgname=?", new String[]{pkgName});
            } else {
                Uri SUB_USER_BG_ACTIVITY_URI = ContentProvider.maybeAddUserId(BG_ACTIVITY_URI, userId);
                updateRet = this.mContentResolver.update(SUB_USER_BG_ACTIVITY_URI, values, "pkgname=?", new String[]{pkgName});
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        VLog.e(VIVO_LOG_TAG, "updateAllBgActivityDB userId = " + userId + " updateRet = " + updateRet);
        return updateRet;
    }

    private int updateAppBroughtUpState(String str, boolean z, int i) {
        ContentValues contentValues = new ContentValues();
        contentValues.put(BRING_UP_ALLOWED, Integer.valueOf(z ? 1 : 0));
        int iUpdate = -1;
        try {
            if (i == 0) {
                iUpdate = this.mContentResolver.update(BRING_UP_CONTENT_URI, contentValues, "package_name = ? and default_white = ?", new String[]{str, "0"});
                this.mContentResolver.update(BRING_UP_CONTENT_URI, contentValues, "package_name = ? and default_white = ?", new String[]{str, InputExceptionReport.LEVEL_VERY_LOW});
            } else {
                Uri uriMaybeAddUserId = ContentProvider.maybeAddUserId(BRING_UP_CONTENT_URI, i);
                iUpdate = this.mContentResolver.update(uriMaybeAddUserId, contentValues, "package_name = ? and default_white = ?", new String[]{str, "0"});
                this.mContentResolver.update(uriMaybeAddUserId, contentValues, "package_name = ? and default_white = ?", new String[]{str, InputExceptionReport.LEVEL_VERY_LOW});
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return iUpdate;
    }

    private String encrypt(String resource) {
        if (resource == null || resource.equals("")) {
            return "";
        }
        try {
            byte[] secretArr = encryptMode(resource.getBytes("UTF-8"));
            byte[] secret = Base64.encode(secretArr, 0);
            String secretString = new String(secret);
            return secretString;
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    private byte[] build3Deskey(String keyStr) throws Exception {
        byte[] key = new byte[24];
        byte[] temp = keyStr.getBytes();
        if (key.length > temp.length) {
            System.arraycopy(temp, 0, key, 0, temp.length);
        } else {
            System.arraycopy(temp, 0, key, 0, key.length);
        }
        return key;
    }

    private byte[] encryptMode(byte[] src) throws NoSuchPaddingException, NoSuchAlgorithmException, InvalidKeyException {
        try {
            SecretKey deskey = new SecretKeySpec(build3Deskey(PERMISSION_MANAGER_PASSWORD_CRYPT_KEY), "AES");
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(1, deskey);
            return cipher.doFinal(src);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private boolean isFwSupportDes() {
        String support = SystemProperties.get("persist.sys.name.ec.enable", "0");
        if ("0".equals(support)) {
            return false;
        }
        return true;
    }

    private void updateReadInstalledAppStatus(String pkgName, boolean forbid, int userId) {
        int isForce;
        int updateRet;
        String encrypted = pkgName;
        if (isFwSupportDes()) {
            encrypted = encrypt(pkgName);
        }
        if (forbid) {
            isForce = 2;
        } else {
            isForce = 0;
        }
        try {
            ContentValues values = new ContentValues();
            values.put(PERMISSION_MANAGER_ISFORCE, Integer.valueOf(isForce));
            values.put(MTKMFRCController.CALLBACK_TAG_STATUS, (Integer) 2);
            if (userId == 0) {
                updateRet = this.mContentResolver.update(READ_INSTALLED_URI, values, "pkgname=?", new String[]{encrypted});
            } else {
                Uri SUB_USER_READ_INSTALLED_URI = ContentProvider.maybeAddUserId(READ_INSTALLED_URI, userId);
                updateRet = this.mContentResolver.update(SUB_USER_READ_INSTALLED_URI, values, "pkgname=?", new String[]{encrypted});
            }
            VLog.e(VIVO_LOG_TAG, "updateReadInstalledAppStatus userId = " + userId + " updateRet = " + updateRet);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    class AppsPermisionsThread extends Thread {
        private boolean isAdd;
        private List<String> pkgs = new ArrayList();
        private int userId;

        public AppsPermisionsThread(List<String> pkgs, int userId, boolean isAdd) {
            if (pkgs != null) {
                this.pkgs.addAll(pkgs);
            }
            this.userId = userId;
            this.isAdd = isAdd;
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            VLog.w(VivoCustomDpmsImpl.VIVO_LOG_TAG, "AppsPermisionsThread run  pkgs = " + this.pkgs + ",userId = " + this.userId + ", isAdd = " + this.isAdd);
            synchronized (AppsPermisionsThread.class) {
                VivoCustomDpmsImpl.this.grantAppsPermisions(this.pkgs, this.userId, this.isAdd);
            }
        }
    }

    private void grantNotificationListener(String packageName, int userId) {
        new ArrayList();
        List<ResolveInfo> installedServices = this.mContext.getPackageManager().queryIntentServicesAsUser(new Intent("android.service.notification.NotificationListenerService"), 132, userId);
        if (this.mNotificationManager == null) {
            this.mNotificationManager = (NotificationManager) this.mContext.getSystemService("notification");
        }
        for (ResolveInfo resolveInfo : installedServices) {
            ServiceInfo info = resolveInfo.serviceInfo;
            if ("android.permission.BIND_NOTIFICATION_LISTENER_SERVICE".equals(info.permission) && info.packageName.equals(packageName)) {
                ComponentName comp = new ComponentName(info.packageName, info.name);
                VLog.w(VIVO_LOG_TAG, "grantNotificationListener comp = " + comp);
                this.mNotificationManager.setNotificationListenerAccessGranted(comp, true);
            }
        }
    }

    private void registerPermissionMonitor(int userHandle) {
        if (getCustomType() <= 0 || this.mIsOverseas) {
            return;
        }
        VLog.v(VIVO_LOG_TAG, "registerPermissionMonitor, userHandle = " + userHandle);
        List<String> appPermissionWlist = getAppPermissionWhiteListUncheckedLocked(null, userHandle);
        if (appPermissionWlist != null && !appPermissionWlist.isEmpty()) {
            long callingId = Binder.clearCallingIdentity();
            try {
                try {
                    IAppOpsService iAppOps = IAppOpsService.Stub.asInterface(ServiceManager.getService("appops"));
                    for (String packageName : appPermissionWlist) {
                        PackageInfo packageInfo = this.mContext.getPackageManager().getPackageInfoAsUser(packageName, 4096, userHandle);
                        if (packageInfo != null) {
                            VLog.w(VIVO_LOG_TAG, "registerPermissionMonitor packageName = " + packageName);
                            if (packageInfo.requestedPermissions != null && Arrays.asList(packageInfo.requestedPermissions).contains("android.permission.WRITE_SETTINGS")) {
                                iAppOps.startWatchingMode(23, packageName, this.mAppOpsCallback);
                            }
                            iAppOps.startWatchingMode(24, packageName, this.mAppOpsCallback);
                        }
                    }
                } catch (Exception e) {
                    VLog.e(VIVO_LOG_TAG, "registerPermissionMonitor failed");
                    e.printStackTrace();
                }
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    private void resetPermissionFlag(String packageName, int userId) {
        String str;
        PackageInfo packageInfo;
        if (this.mVivoPermissionManager == null) {
            this.mVivoPermissionManager = new VivoPermissionManager();
        }
        long callingIdentity = Binder.clearCallingIdentity();
        try {
            try {
                packageInfo = this.mContext.getPackageManager().getPackageInfoAsUser(packageName, 4096, userId);
                VLog.w(VIVO_LOG_TAG, "resetPermissionFlag packageName = " + packageName + ", packageInfo = " + packageInfo + ", userId = " + userId);
            } finally {
                Binder.restoreCallingIdentity(callingIdentity);
            }
        } catch (Exception e) {
            e = e;
            str = VIVO_LOG_TAG;
        }
        if (packageInfo == null) {
            VLog.w(VIVO_LOG_TAG, "resetPermissionFlag packageName = " + packageName + " not exit");
            return;
        }
        List<String> perList = packageInfo.requestedPermissions != null ? Arrays.asList(packageInfo.requestedPermissions) : null;
        if (this.mPermissionManager == null) {
            this.mPermissionManager = (PermissionManager) this.mContext.getSystemService(PermissionManager.class);
        }
        UserHandle mUserHandle = new UserHandle(userId);
        if (perList.contains("com.android.launcher.permission.INSTALL_SHORTCUT")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "com.android.launcher.permission.INSTALL_SHORTCUT", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.ACCESS_BACKGROUND_LOCATION")) {
            PermissionManager permissionManager = this.mPermissionManager;
            str = VIVO_LOG_TAG;
            try {
                permissionManager.updatePermissionFlags(packageName, "android.permission.ACCESS_BACKGROUND_LOCATION", 48, 0, mUserHandle);
            } catch (Exception e2) {
                e = e2;
                VLog.w(str, "failed resetAppsPermisions packageName = " + packageName, e);
            }
        } else {
            str = VIVO_LOG_TAG;
        }
        if (perList.contains("android.permission.SET_WALLPAPER")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.SET_WALLPAPER", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.CALL_PHONE")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.CALL_PHONE", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.READ_PHONE_STATE")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.READ_PHONE_STATE", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.READ_CALL_LOG")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.READ_CALL_LOG", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.WRITE_CALL_LOG")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.WRITE_CALL_LOG", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.SEND_SMS")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.SEND_SMS", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.READ_SMS")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.READ_SMS", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.WRITE_SMS")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.WRITE_SMS", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.RECEIVE_SMS")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.RECEIVE_SMS", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.READ_CONTACTS")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.READ_CONTACTS", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.WRITE_CONTACTS")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.WRITE_CONTACTS", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.ACCESS_FINE_LOCATION")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.ACCESS_FINE_LOCATION", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.ACCESS_COARSE_LOCATION")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.ACCESS_COARSE_LOCATION", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.READ_CALENDAR")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.READ_CALENDAR", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.WRITE_CALENDAR")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.WRITE_CALENDAR", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.CAMERA")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.CAMERA", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.RECORD_AUDIO")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.RECORD_AUDIO", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.WRITE_EXTERNAL_STORAGE")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.WRITE_EXTERNAL_STORAGE", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.READ_EXTERNAL_STORAGE")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.READ_EXTERNAL_STORAGE", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.GET_ACCOUNTS")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.GET_ACCOUNTS", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.CHANGE_WIFI_STATE")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.CHANGE_WIFI_STATE", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.POST_NOTIFICATIONS")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.POST_NOTIFICATIONS", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.READ_MEDIA_IMAGES")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.READ_MEDIA_IMAGES", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.READ_MEDIA_AUDIO")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.READ_MEDIA_AUDIO", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.READ_MEDIA_VIDEO")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.READ_MEDIA_VIDEO", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.ANSWER_PHONE_CALLS")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.ANSWER_PHONE_CALLS", 48, 0, mUserHandle);
        }
        if (perList.contains("android.permission.PROCESS_OUTGOING_CALLS")) {
            this.mPermissionManager.updatePermissionFlags(packageName, "android.permission.PROCESS_OUTGOING_CALLS", 48, 0, mUserHandle);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:139:0x03bf  */
    /* JADX WARN: Removed duplicated region for block: B:170:0x0471  */
    /* JADX WARN: Removed duplicated region for block: B:239:0x08ea  */
    /* JADX WARN: Removed duplicated region for block: B:278:0x0a49  */
    /* JADX WARN: Removed duplicated region for block: B:307:0x0b3b  */
    /* JADX WARN: Removed duplicated region for block: B:340:0x094e A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:366:0x02e1 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:376:0x090d A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void grantAppsPermisions(java.util.List<java.lang.String> r37, int r38, boolean r39) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 3078
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.grantAppsPermisions(java.util.List, int, boolean):void");
    }

    /* JADX WARN: Multi-variable type inference failed */
    private boolean setAppPermissionWhiteList(ComponentName admin, int listId, List<String> keys, boolean isAdd, int userHandle) throws Throwable {
        boolean z;
        boolean z2;
        PackageInfo packageInfo;
        List<String> keys2 = keys;
        checkCallingEmmPermission(admin, EMM_PERMISSION_APP_PERMISSION, userHandle);
        if (isAdd && userHandle == this.mDefaultPolicyUser) {
            clearDefaultList(listId, userHandle);
        }
        boolean isMDMClearAllPkg = !isAdd && (keys2 == null || keys.isEmpty() || compareTwoLists(keys2, getListStringPolicy(admin, listId, userHandle, true)));
        VLog.w(VIVO_LOG_TAG, "setAppPermissionWhiteList admin = " + admin + ", keys = " + keys2 + ", isAdd = " + isAdd);
        synchronized (getLockObject()) {
            try {
                try {
                    VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
                    int i = 0;
                    if (ap != null) {
                        List<String> keys3 = (keys2 == null || keys.isEmpty()) ? getListStringPolicy(admin, listId, userHandle, true) : keys2;
                        try {
                            long callingId = Binder.clearCallingIdentity();
                            try {
                                try {
                                    try {
                                        List<String> successPkgs = new ArrayList<>();
                                        AppsPermisionsThread localThread = new AppsPermisionsThread(keys3, userHandle, isAdd);
                                        localThread.start();
                                        for (String packageName : keys3) {
                                            try {
                                                if (packageName != null) {
                                                    if (isAdd) {
                                                        try {
                                                            packageInfo = this.mContext.getPackageManager().getPackageInfoAsUser(packageName, i, userHandle);
                                                            VLog.w(VIVO_LOG_TAG, "setAppPermissionWhiteList admin = " + admin + ", packageName = " + packageName + ", packageInfo = " + packageInfo);
                                                        } catch (PackageManager.NameNotFoundException e) {
                                                            VLog.w(VIVO_LOG_TAG, "failed setAppPermissionWhiteList packageName = " + packageName, e);
                                                        }
                                                        if (packageInfo == null) {
                                                            i = 0;
                                                        }
                                                    }
                                                    successPkgs.add(packageName);
                                                }
                                                i = 0;
                                            } catch (Exception e2) {
                                                e = e2;
                                                z2 = 0;
                                                VLog.w(VIVO_LOG_TAG, "failed setAppPermissionWhiteList ", e);
                                                Binder.restoreCallingIdentity(callingId);
                                                return z2;
                                            } catch (Throwable th) {
                                                e = th;
                                                Binder.restoreCallingIdentity(callingId);
                                                throw e;
                                            }
                                        }
                                        try {
                                            if (!successPkgs.isEmpty()) {
                                                if (isMDMClearAllPkg && userHandle == this.mDefaultPolicyUser) {
                                                    restoreDefaultList(listId, userHandle);
                                                }
                                                z2 = 0;
                                                try {
                                                    boolean zSaveListStringPolicy = saveListStringPolicy(admin, listId, successPkgs, isAdd, userHandle, true);
                                                    Binder.restoreCallingIdentity(callingId);
                                                    return zSaveListStringPolicy;
                                                } catch (Exception e3) {
                                                    e = e3;
                                                    VLog.w(VIVO_LOG_TAG, "failed setAppPermissionWhiteList ", e);
                                                    Binder.restoreCallingIdentity(callingId);
                                                    return z2;
                                                }
                                            }
                                            List<String> keys4 = keys3;
                                            z = false;
                                            Binder.restoreCallingIdentity(callingId);
                                            keys2 = keys4;
                                        } catch (Exception e4) {
                                            e = e4;
                                            z2 = 0;
                                        }
                                    } catch (Throwable th2) {
                                        e = th2;
                                    }
                                } catch (Exception e5) {
                                    e = e5;
                                    z2 = i;
                                }
                            } catch (Throwable th3) {
                                e = th3;
                            }
                        } catch (Throwable th4) {
                            th = th4;
                            throw th;
                        }
                    } else {
                        z = false;
                    }
                } catch (Throwable th5) {
                    th = th5;
                }
            } catch (Throwable th6) {
                th = th6;
            }
            try {
                return z;
            } catch (Throwable th7) {
                th = th7;
                throw th;
            }
        }
    }

    private List<String> getAppPermissionWhiteList(ComponentName admin, int listId, int userHandle) {
        Collection<? extends String> appPermissionWlist = getListStringPolicy(admin, listId, userHandle, false);
        List<String> all = new ArrayList<>();
        if (this.mPermissionListPkgs != null) {
            all.addAll(this.mPermissionListPkgs);
        }
        if (appPermissionWlist != null) {
            all.addAll(appPermissionWlist);
        }
        return all;
    }

    private boolean setAppAlarmWhiteList(ComponentName admin, int listId, List<String> keys, boolean isAdd, int userHandle) {
        checkCallingEmmPermission(admin, "EMM_APP_ALARM_PERMISSION", userHandle);
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                if (keys != null && !keys.isEmpty()) {
                    List<String> relatedPkgs = getEmmRelatedPkgs(admin == null ? null : admin.getPackageName(), userHandle);
                    List<String> list = new ArrayList<>();
                    long callingId = Binder.clearCallingIdentity();
                    try {
                        try {
                            for (String pkg : keys) {
                                try {
                                    if (relatedPkgs == null || !relatedPkgs.contains(pkg)) {
                                        if (!pkg.equals(admin == null ? null : admin.getPackageName())) {
                                            if ((admin == null ? null : admin.getPackageName()).equals(VIVO_MDM_NAME)) {
                                                list.add(pkg);
                                                VLog.d(VIVO_LOG_TAG, "set alarm white app: " + pkg + ", add = " + isAdd + "for vivo api");
                                            } else {
                                                if (this.mPersistentListPkgs == null || !this.mPersistentListPkgs.contains(pkg)) {
                                                    Binder.restoreCallingIdentity(callingId);
                                                    return false;
                                                }
                                                list.add(pkg);
                                                VLog.d(VIVO_LOG_TAG, "set alarm white app: " + pkg + ", add = " + isAdd + "for vivo xml");
                                            }
                                        }
                                    }
                                    list.add(pkg);
                                    VLog.d(VIVO_LOG_TAG, "set alarm white app: " + pkg + ", add = " + isAdd);
                                } catch (Exception e) {
                                    e = e;
                                    VLog.w(VIVO_LOG_TAG, "failed setAppAlarmWhiteList ", e);
                                    Binder.restoreCallingIdentity(callingId);
                                    return false;
                                } catch (Throwable th) {
                                    e = th;
                                    Binder.restoreCallingIdentity(callingId);
                                    throw e;
                                }
                            }
                            if (list.size() > 0) {
                                try {
                                    boolean zSaveListStringPolicy = saveListStringPolicy(admin, listId, list, isAdd, userHandle, true);
                                    Binder.restoreCallingIdentity(callingId);
                                    return zSaveListStringPolicy;
                                } catch (Exception e2) {
                                    e = e2;
                                    VLog.w(VIVO_LOG_TAG, "failed setAppAlarmWhiteList ", e);
                                    Binder.restoreCallingIdentity(callingId);
                                    return false;
                                }
                            }
                            Binder.restoreCallingIdentity(callingId);
                        } catch (Exception e3) {
                            e = e3;
                        } catch (Throwable th2) {
                            e = th2;
                        }
                    } catch (Throwable th3) {
                        e = th3;
                    }
                }
                saveListStringPolicy(admin, listId, keys, isAdd, userHandle, true);
                return true;
            }
            return false;
        }
    }

    private boolean isFeatureForNetEntry() {
        if (TextUtils.isEmpty(this.ENTRY_PROPERTIES)) {
            this.ENTRY_PROPERTIES = SystemProperties.get("ro.vivo.net.entry", LcmProperty.DEFAULT_SYS_LOG_CTRL);
        }
        return "yes".equals(this.ENTRY_PROPERTIES);
    }

    private boolean isCMCC() {
        refreshNetlock();
        return this.FEATURE_CMCC;
    }

    public boolean isUnicom() {
        refreshNetlock();
        return this.FEATURE_UNICOM;
    }

    private void refreshNetlock() {
        String netlock = SystemProperties.get("persist.vivo.netlock", LcmProperty.DEFAULT_SYS_LOG_CTRL);
        this.mOpEntry = SystemProperties.get("ro.vivo.op.entry", LcmProperty.DEFAULT_SYS_LOG_CTRL);
        VLog.i(VIVO_LOG_TAG, "refreshNetlock entry:" + this.mOpEntry + " netlock:" + netlock);
        this.FEATURE_CMCC = false;
        this.FEATURE_UNICOM = false;
        this.FEATURE_CTCC = false;
        if (netlock.equals("CTCC") || netlock.equals("CTCC_UNICOM") || netlock.equals("CTCC_CMCC") || this.mOpEntry.contains("CTCC_RW") || this.mOpEntry.equals("CTCC")) {
            this.FEATURE_CTCC = true;
            return;
        }
        if (this.mOpEntry.contains("UNICOM_RW") || this.mOpEntry.equals("UNICOM")) {
            this.FEATURE_UNICOM = true;
        } else if (this.mOpEntry.contains("CMCC_RW") || this.mOpEntry.equals("CMCC")) {
            this.FEATURE_CMCC = true;
        }
    }

    public boolean isVgcCustom() {
        if (TextUtils.isEmpty(this.FEATURE_VGC_GN_CUST)) {
            this.FEATURE_VGC_GN_CUST = SystemProperties.get("ro.vgc.custometype", "NULL");
        }
        VLog.i(VIVO_LOG_TAG, "isVgcCustome: " + this.FEATURE_VGC_GN_CUST);
        return VivoJumpPromptController.DeepLinkCheckStatus.REASON_NO_CERT.equals(this.FEATURE_VGC_GN_CUST);
    }

    private boolean isVgcNeeded() {
        String versionGroup = SystemProperties.get("ro.build.version.group", "unknow");
        return !"V2.0".equalsIgnoreCase(versionGroup);
    }

    private String getBuildNumber(Context context) {
        if (isFeatureForNetEntry()) {
            return SystemProperties.get("ro.build.netaccess.version", Build.DISPLAY);
        }
        if (isCMCC() || isUnicom()) {
            Log.i(VIVO_LOG_TAG, "build_number ---ro.cmcc.test");
            return SystemProperties.get("ro.vivo.op.entry.version", Build.DISPLAY);
        }
        String version = SystemProperties.get("ro.build.version.bbk", Build.DISPLAY);
        String customize_bbk = SystemProperties.get("ro.product.customize.bbk", "N");
        String customize_vivo = SystemProperties.get("ro.build.gn.custom", "N");
        String vgc_version = SystemProperties.get("ro.vgc.cust.version", "N");
        VLog.i(VIVO_LOG_TAG, "getBuildNumber version:" + version + " customize_bbk:" + customize_bbk);
        if (version.indexOf("_") >= 0) {
            if (customize_bbk.equals("CN-YD")) {
                version = "PD1421".equals(FtBuild.getProductName()) ? version.replaceFirst("PD1421D", "PD1421L") : version.replaceFirst("_", "-YD_");
            } else if (customize_bbk.equals("CN-DX")) {
                version = version.replaceFirst("_", "-DX_");
            } else if (customize_bbk.equals("CN-YD-A")) {
                version = version.replaceFirst("_", "-YD-A_");
            } else if (customize_bbk.equals("CN-YD-B")) {
                version = version.replaceFirst("_", "-YD-B_");
            } else if (!"N".equals(customize_vivo) && !isVgcCustom()) {
                version = version.replaceFirst("_", "-" + customize_vivo + "_");
            }
        }
        boolean isVgcActivated = SystemProperties.getBoolean("ro.vivo.vgc.activate", false);
        String vgcType = SystemProperties.get("ro.vgc.cust.name", "N");
        if (isVgcNeeded() && isVgcActivated && !TextUtils.isEmpty(vgcType) && ((TextUtils.isEmpty(vgcType) || (!"N".equals(vgcType) && !"NULL".equals(vgcType) && !vgcType.startsWith("SYS"))) && !"N".equals(vgc_version))) {
            version = version + "_" + vgc_version;
        }
        if (this.mCustomType > 1 && "N".equals(customize_vivo) && !"N".equals(this.mCustomShortName)) {
            return version.replaceFirst("_", "-" + this.mCustomShortName + "_");
        }
        return version;
    }

    private Bundle getRomVersionInfo(ComponentName admin, int userHandle) {
        synchronized (getLockObject()) {
            Bundle bundle = new Bundle();
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap == null) {
                return null;
            }
            String romVersion = "" + getBuildNumber(this.mContext);
            bundle.putString("state_string", romVersion);
            return bundle;
        }
    }

    private Bundle getBrowserHistory(ComponentName admin, int userHandle) {
        Bundle bundle;
        checkCallingEmmPermission(admin, EMM_PERMISSION_OPERATION, userHandle);
        synchronized (getLockObject()) {
            bundle = new Bundle();
            VivoActiveAdmin ap = null;
            if (admin != null) {
                ap = getVivoActiveAdmin(admin, userHandle);
            }
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    bundle.putStringArrayList("state_string", getVisitedHistory(this.mContentResolver));
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            }
        }
        return bundle;
    }

    private String dateFormat(long time) {
        String str = Long.toString(time);
        try {
            Date date = new Date(time);
            SimpleDateFormat format = new SimpleDateFormat("yyyyMMddHHmmss");
            String str2 = format.format(date);
            return str2;
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "dateFormat failed", e);
            return str;
        }
    }

    private ArrayList<String> getVisitedHistory(ContentResolver cr) {
        Cursor c = null;
        ArrayList<String> strings = new ArrayList<>();
        try {
            try {
                String[] projection = {"url", "title", "date"};
                c = cr.query(CONTENT_URI, projection, "visits > 0", null, null);
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "getVisitedHistory", e);
                if (c != null) {
                }
            }
            if (c == null) {
                return strings;
            }
            int i = 0;
            while (c.moveToNext()) {
                strings.add(dateFormat(c.getLong(2)) + " " + c.getString(0) + " " + c.getString(1));
                i++;
            }
            if (c != null) {
                c.close();
            }
            return strings;
        } finally {
            if (c != null) {
                c.close();
            }
        }
    }

    private Bundle getSdkInfo(ComponentName admin, int userHandle) {
        Bundle bundle;
        synchronized (getLockObject()) {
            bundle = new Bundle();
            boolean available = false;
            String customname = "UnKnown";
            int callingUid = Binder.getCallingUid();
            if (isVivoEmmUid(callingUid)) {
                available = true;
            }
            if (!CUSTOM_SHORT_NAME_DEFAULT.equals(this.mEmmShortName)) {
                customname = this.mEmmShortName;
            } else if (this.mCustomType == 1) {
                customname = LcmContext.LCM_JSON_DEBUG_OBJ;
            }
            bundle.putString("state_string", "sdkersion:V3.1 customname:" + customname + " available:" + available);
        }
        return bundle;
    }

    private Bundle getDeviceInfo(ComponentName admin, int userHandle) {
        long callingId;
        long callingId2;
        String ram;
        String rom;
        String screen;
        String manufa;
        String model;
        String kernel;
        String software;
        String cpuusage;
        String ramusage;
        String romusage;
        synchronized (getLockObject()) {
            Bundle bundle = new Bundle();
            VivoActiveAdmin ap = admin != null ? getVivoActiveAdmin(admin, userHandle) : null;
            if (ap != null) {
                try {
                    long callingId3 = Binder.clearCallingIdentity();
                    try {
                        ram = this.mDeviceInfo.getRamSize() + "GB";
                        rom = this.mDeviceInfo.getRomSize() + "GB";
                        screen = this.mDeviceInfo.getScreenWidth() + "*" + this.mDeviceInfo.getScreenHeigh() + " ";
                        manufa = this.mDeviceInfo.getManufacturer() + " ";
                        model = this.mDeviceInfo.getModel() + " ";
                        kernel = this.mDeviceInfo.getKernelNum() + " ";
                        software = this.mDeviceInfo.getSoftwareNum() + " ";
                        cpuusage = this.mDeviceInfo.getCpuUsage() + " ";
                        ramusage = this.mDeviceInfo.getRamUsage() + " ";
                    } catch (Exception e) {
                        e = e;
                        callingId2 = callingId3;
                    } catch (Throwable th) {
                        th = th;
                        callingId = callingId3;
                    }
                    try {
                        romusage = this.mDeviceInfo.getRomUsage() + " ";
                        callingId2 = callingId3;
                    } catch (Exception e2) {
                        e = e2;
                        callingId2 = callingId3;
                    } catch (Throwable th2) {
                        th = th2;
                        callingId = callingId3;
                        Binder.restoreCallingIdentity(callingId);
                        throw th;
                    }
                    try {
                        bundle.putString("state_string", "ram:" + ram + " rom:" + rom + " screen:" + screen + " manufa:" + manufa + " model:" + model + " kernel:" + kernel + " software:" + software + " cpuusage:" + cpuusage + " ramusage:" + ramusage + " romusage:" + romusage);
                        Binder.restoreCallingIdentity(callingId2);
                        return bundle;
                    } catch (Exception e3) {
                        e = e3;
                        e.printStackTrace();
                        Binder.restoreCallingIdentity(callingId2);
                        return null;
                    }
                } catch (Throwable th3) {
                    th = th3;
                }
            }
            return null;
        }
    }

    private Bundle getTopAppPackage(ComponentName admin, int userHandle) {
        Bundle bundle;
        synchronized (getLockObject()) {
            bundle = new Bundle();
            VivoActiveAdmin ap = null;
            if (admin != null) {
                ap = getVivoActiveAdmin(admin, userHandle);
            }
            if (ap != null) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    String topPkg = this.mActivityManager.getRunningTasks(1).get(0).topActivity.getClassName();
                    bundle.putString(BRING_UP_PKGNAME, topPkg);
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    Binder.restoreCallingIdentity(callingId);
                }
            }
        }
        return bundle;
    }

    private class DeviceInfo {
        private WindowManager windowManager;
        private long ramSize = 0;
        private long romSize = 0;
        private int romSizetoGB = 0;
        private int returnRomSize = 0;
        private int screenWidth = 0;
        private int screenHeigh = 0;
        private String manufacturer = "";
        private String model = "";
        private String kernelNum = "";
        private String softwareNum = "";
        private DisplayMetrics dm = new DisplayMetrics();

        public DeviceInfo() {
            this.windowManager = (WindowManager) VivoCustomDpmsImpl.this.mContext.getSystemService("window");
            initDeviceInfo();
        }

        void initDeviceInfo() {
            this.manufacturer = SystemProperties.get("ro.product.vendor.manufacturer", "");
            this.model = SystemProperties.get("ro.product.model", "");
            this.kernelNum = getKernelNum();
            this.softwareNum = getBuildNumber();
        }

        private String getBuildNumber() {
            String version = SystemProperties.get("ro.build.version.bbk", Build.DISPLAY);
            String customize_bbk = SystemProperties.get("ro.product.customize.bbk", "N");
            if (version.indexOf("_") >= 0) {
                if (customize_bbk.equals("CN-YD")) {
                    return version.replaceFirst("_", "-YD_");
                }
                if (customize_bbk.equals("CN-DX")) {
                    return version.replaceFirst("_", "-DX_");
                }
                if (customize_bbk.equals("CN-YD-A")) {
                    return version.replaceFirst("_", "-YD-A_");
                }
                if (customize_bbk.equals("CN-YD-B")) {
                    return version.replaceFirst("_", "-YD-B_");
                }
                return version;
            }
            return version;
        }

        public int getRamSize() {
            try {
                ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
                VivoCustomDpmsImpl.this.mActivityManager.getMemoryInfo(memoryInfo);
                this.ramSize = memoryInfo.totalMem;
                Log.d(VivoCustomDpmsImpl.VIVO_LOG_TAG, "getRamSize : " + this.ramSize);
                if (0 != this.ramSize) {
                    int ramSizetoGB = (int) Math.ceil(Long.valueOf(this.ramSize).longValue() / 1.073741824E9d);
                    if (ramSizetoGB > 16) {
                        return 32;
                    }
                    if (ramSizetoGB > 12) {
                        return 16;
                    }
                    if (ramSizetoGB > 10) {
                        return 12;
                    }
                    if (ramSizetoGB > 8) {
                        return 10;
                    }
                    if (ramSizetoGB > 6) {
                        return 8;
                    }
                    if (ramSizetoGB > 4) {
                        return 6;
                    }
                    if (ramSizetoGB > 2) {
                        return 4;
                    }
                    return ramSizetoGB;
                }
                return 0;
            } catch (Exception e) {
                Log.d(VivoCustomDpmsImpl.VIVO_LOG_TAG, "getRamSize fail:" + e.toString());
                return 0;
            }
        }

        public int getRomSize() {
            try {
                StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
                this.romSize = fs.getBlockCountLong() * fs.getBlockSizeLong();
                Log.d(VivoCustomDpmsImpl.VIVO_LOG_TAG, "getRomSize : " + this.romSize);
                if (0 != this.romSize) {
                    this.romSizetoGB = (int) Math.ceil(Long.valueOf(this.romSize).longValue() / 1.073741824E9d);
                    if (this.romSizetoGB > 512) {
                        this.returnRomSize = 1024;
                    } else if (this.romSizetoGB > 256) {
                        this.returnRomSize = 512;
                    } else if (this.romSizetoGB > 128) {
                        this.returnRomSize = 256;
                    } else if (this.romSizetoGB > 64) {
                        this.returnRomSize = 128;
                    } else if (this.romSizetoGB > 32) {
                        this.returnRomSize = 64;
                    } else if (this.romSizetoGB > 16) {
                        this.returnRomSize = 32;
                    } else if (this.romSizetoGB > 8) {
                        this.returnRomSize = 16;
                    } else if (this.romSizetoGB > 4) {
                        this.returnRomSize = 8;
                    } else if (this.romSizetoGB > 2) {
                        this.returnRomSize = 4;
                    } else if (this.romSizetoGB > 1) {
                        this.returnRomSize = 2;
                    } else {
                        this.returnRomSize = 1;
                    }
                    return this.returnRomSize;
                }
                return 0;
            } catch (Exception e) {
                Log.d(VivoCustomDpmsImpl.VIVO_LOG_TAG, "getRomSize fail:" + e.toString());
                return 0;
            }
        }

        public int getScreenWidth() {
            try {
                this.windowManager.getDefaultDisplay().getRealMetrics(this.dm);
                this.screenWidth = this.dm.widthPixels;
            } catch (Exception e) {
                Log.d(VivoCustomDpmsImpl.VIVO_LOG_TAG, "getScreenWidth fail:" + e.toString());
            }
            return this.screenWidth;
        }

        public int getScreenHeigh() {
            try {
                this.windowManager.getDefaultDisplay().getRealMetrics(this.dm);
                this.screenHeigh = this.dm.heightPixels;
            } catch (Exception e) {
                Log.d(VivoCustomDpmsImpl.VIVO_LOG_TAG, "getScreenHeigh fail:" + e.toString());
            }
            return this.screenHeigh;
        }

        public String getAndroidVersion() {
            return Build.VERSION.RELEASE;
        }

        public String getManufacturer() {
            return this.manufacturer;
        }

        public String getModel() {
            return this.model;
        }

        public String getKernelNum() throws IOException {
            try {
                BufferedReader reader = new BufferedReader(new FileReader("/proc/version"), 256);
                try {
                    String procVersionStr = reader.readLine();
                    reader.close();
                    Pattern p = Pattern.compile("\\w+\\s+\\w+\\s+([^\\s]+)\\s+\\(([^\\s@]+(?:@[^\\s.]+)?)[^)]*\\)\\s+\\((?:[^(]*\\([^)]*\\))?[^)]*\\)\\s+([^\\s]+)\\s+(?:PREEMPT\\s+)?(.+)");
                    Matcher m = p.matcher(procVersionStr);
                    if (!m.matches()) {
                        Log.e(VivoCustomDpmsImpl.VIVO_LOG_TAG, "Regex did not match on /proc/version: " + procVersionStr);
                        return "Unavailable";
                    }
                    if (m.groupCount() < 4) {
                        Log.e(VivoCustomDpmsImpl.VIVO_LOG_TAG, "Regex match on /proc/version only returned " + m.groupCount() + " groups");
                        return "Unavailable";
                    }
                    return new StringBuilder(m.group(1)).toString();
                } catch (Throwable th) {
                    reader.close();
                    throw th;
                }
            } catch (IOException e) {
                Log.e(VivoCustomDpmsImpl.VIVO_LOG_TAG, "IO Exception when getting kernel version for Device Info screen", e);
                return "Unavailable";
            }
        }

        public String getSoftwareNum() {
            return this.softwareNum;
        }

        public String getCpuUsage() throws InterruptedException, IOException, NumberFormatException {
            Map<String, String> map1 = getMap();
            int cpuRate = 0;
            try {
                long totalTime1 = Long.parseLong(map1.get("user")) + Long.parseLong(map1.get("nice")) + Long.parseLong(map1.get("system")) + Long.parseLong(map1.get("idle")) + Long.parseLong(map1.get("iowait")) + Long.parseLong(map1.get("irq")) + Long.parseLong(map1.get("softirq"));
                long idleTime1 = Long.parseLong(map1.get("idle"));
                Thread.sleep(360L);
                Map<String, String> map2 = getMap();
                long totalTime2 = Long.parseLong(map2.get("user")) + Long.parseLong(map2.get("nice")) + Long.parseLong(map2.get("system")) + Long.parseLong(map2.get("idle")) + Long.parseLong(map2.get("iowait")) + Long.parseLong(map2.get("irq")) + Long.parseLong(map2.get("softirq"));
                long idleTime2 = Long.parseLong(map2.get("idle"));
                cpuRate = (int) ((((totalTime2 - totalTime1) - (idleTime2 - idleTime1)) * 100) / (totalTime2 - totalTime1));
            } catch (Exception e) {
                e.printStackTrace();
            }
            return cpuRate + "%";
        }

        public Map<String, String> getMap() throws IOException {
            String[] cpuInfos = null;
            BufferedReader br = null;
            try {
                try {
                    try {
                        br = new BufferedReader(new InputStreamReader(new FileInputStream("/proc/stat")));
                        String load = br.readLine();
                        cpuInfos = load.split(" ");
                        br.close();
                    } catch (Throwable th) {
                        if (br != null) {
                            try {
                                br.close();
                            } catch (IOException e) {
                            }
                        }
                        throw th;
                    }
                } catch (IOException e2) {
                    e2.printStackTrace();
                    if (br != null) {
                        br.close();
                    }
                }
            } catch (IOException e3) {
            }
            Map<String, String> map = new HashMap<>();
            if (cpuInfos != null && cpuInfos.length > 8) {
                map.put("user", cpuInfos[2]);
                map.put("nice", cpuInfos[3]);
                map.put("system", cpuInfos[4]);
                map.put("idle", cpuInfos[5]);
                map.put("iowait", cpuInfos[6]);
                map.put("irq", cpuInfos[7]);
                map.put("softirq", cpuInfos[8]);
            }
            return map;
        }

        public String getRamUsage() throws IOException {
            BufferedReader br = null;
            try {
                try {
                    try {
                        FileReader fr = new FileReader("/proc/meminfo");
                        br = new BufferedReader(fr, 2048);
                        String memoryLine = br.readLine();
                        int index = memoryLine.indexOf("MemTotal:");
                        if (index == -1) {
                            br.close();
                            return " ";
                        }
                        String subMemoryLine = memoryLine.substring(index);
                        long totalMemorySize = Integer.parseInt(subMemoryLine.replaceAll("\\D+", ""));
                        long availableSize = getAvailableMemory() / RmsSceneType.TYPE_RMS_FLING;
                        int percent = (int) (((totalMemorySize - availableSize) / totalMemorySize) * 100.0f);
                        String str = percent + "%";
                        try {
                            br.close();
                        } catch (IOException e) {
                        }
                        return str;
                    } catch (Throwable th) {
                        if (br != null) {
                            try {
                                br.close();
                            } catch (IOException e2) {
                            }
                        }
                        throw th;
                    }
                } catch (Exception e3) {
                    e3.printStackTrace();
                    if (br == null) {
                        return " ";
                    }
                    br.close();
                    return " ";
                }
            } catch (IOException e4) {
                return " ";
            }
        }

        public long getAvailableMemory() {
            ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
            VivoCustomDpmsImpl.this.mActivityManager.getMemoryInfo(memoryInfo);
            return memoryInfo.availMem;
        }

        public String getRomUsage() {
            try {
                if (VivoCustomDpmsImpl.this.mStorageManager == null) {
                    VivoCustomDpmsImpl.this.mStorageManager = StorageManager.from(VivoCustomDpmsImpl.this.mContext);
                }
                VolumeInfo vi = VivoCustomDpmsImpl.this.mStorageManager.findVolumeById("private");
                if (vi != null) {
                    File rootFile = vi.getPath();
                    if (rootFile == null) {
                        VLog.e(VivoCustomDpmsImpl.VIVO_LOG_TAG, "rootFile is null");
                        return " ";
                    }
                    long totalSize = rootFile.getTotalSpace();
                    long availableSize = rootFile.getFreeSpace();
                    int percent = (int) (((totalSize - availableSize) * 100) / totalSize);
                    return percent + "%";
                }
            } catch (Exception e) {
                VLog.e(VivoCustomDpmsImpl.VIVO_LOG_TAG, "getRomUsage failed!");
                e.printStackTrace();
            }
            return " ";
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:185:0x03bc  */
    /* JADX WARN: Removed duplicated region for block: B:240:0x04a9  */
    /* JADX WARN: Removed duplicated region for block: B:267:0x02dd A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:274:0x03ca A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean clearAllPolicy(android.content.ComponentName r36, int r37) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 1296
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.clearAllPolicy(android.content.ComponentName, int):boolean");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleExceptionInfo(int userHandle) {
        if (getCustomType() <= 0 || this.mIsOverseas) {
            return;
        }
        VLog.v(VIVO_LOG_TAG, "handleExceptionInfo");
        synchronized (getLockObject()) {
            VivoPolicyData policy = getVivoUserData(userHandle);
            if (policy != null) {
                try {
                    if (policy.mAlarmExceptionInfolist != null && policy.mAlarmExceptionInfolist.size() > 0) {
                        for (String s : policy.mAlarmExceptionInfolist) {
                            String[] info = s.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                            reportVcodeAlarm(info[0], info[1]);
                        }
                        policy.mAlarmExceptionInfolist.clear();
                    }
                    if (policy.mLocationExceptionInfolist != null && policy.mLocationExceptionInfolist.size() > 0) {
                        for (String s2 : policy.mLocationExceptionInfolist) {
                            String[] info2 = s2.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                            reportVcodeLocation(info2[0], info2[1]);
                        }
                        policy.mLocationExceptionInfolist.clear();
                    }
                    if (policy.mPowerExceptionInfolist != null && policy.mPowerExceptionInfolist.size() > 0) {
                        for (String s3 : policy.mPowerExceptionInfolist) {
                            String[] info3 = s3.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                            double value = Double.parseDouble(info3[1]);
                            reportVcodePower(info3[0], String.format("%.6f", Double.valueOf(value)), info3[2], info3[3]);
                        }
                        policy.mPowerExceptionInfolist.clear();
                    }
                    if (policy.mWakeLockExceptionInfolist != null && policy.mWakeLockExceptionInfolist.size() > 0) {
                        for (String s4 : policy.mWakeLockExceptionInfolist) {
                            String[] info4 = s4.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                            if (Long.parseLong(info4[1]) > 1000) {
                                double time = Long.parseLong(info4[1]) / 1000.0d;
                                reportVcodeWakeLock(info4[0], String.format("%.2f", Double.valueOf(time)));
                            }
                        }
                        policy.mWakeLockExceptionInfolist.clear();
                    }
                    saveEmmInfo(policy, userHandle);
                } catch (Exception e) {
                    VLog.e(VIVO_LOG_TAG, "handleExceptionInfo failed: " + e.getMessage());
                }
            }
        }
        scheduleAlarms(userHandle);
    }

    private void initVcode(int userId) {
        if (getCustomType() <= 0 || this.mIsOverseas) {
            return;
        }
        VLog.v(VIVO_LOG_TAG, "initVcode");
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(ACTION_EMM_VCODE);
        this.mContext.registerReceiver(this.mVcodeReceiver, intentFilter);
    }

    private void scheduleAlarms(int userId) {
        VLog.v(VIVO_LOG_TAG, "scheduleAlarms");
        try {
            if (this.mAlarmManager == null) {
                this.mAlarmManager = (AlarmManager) this.mContext.getSystemService(AlarmManager.class);
            }
            Intent i = new Intent(ACTION_EMM_VCODE);
            PendingIntent pi = PendingIntent.getBroadcastAsUser(this.mContext, 0, i, 201326592, UserHandle.of(userId));
            this.mAlarmManager.set(2, SystemClock.elapsedRealtime() + 86400000, pi);
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "scheduleAlarms failed: " + e.getMessage());
        }
    }

    private void reportVcodeInvoke(ComponentName admin, int poId) {
        if (getCustomType() <= 0 || this.mIsOverseas) {
            return;
        }
        try {
            if (admin == null) {
                VLog.w(VIVO_LOG_TAG, "reportVcodeInvoke admin is null, return");
                return;
            }
            String pkg = admin.getPackageName();
            HashMap<String, String> data = new HashMap<>();
            data.put("c_id", Integer.toString(this.mCustomType));
            data.put("fuc_id", Integer.toString(poId));
            data.put("package", pkg);
            EventTransfer.getInstance().singleEvent("F290", "F290|10001", System.currentTimeMillis(), 0L, data);
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "reportVcodeInvoke failed: " + e.getMessage());
        }
    }

    private void reportVcodeException(String pkg, int type) {
        if (getCustomType() <= 0 || this.mIsOverseas) {
            return;
        }
        try {
            HashMap<String, String> data = new HashMap<>();
            data.put("c_id", Integer.toString(this.mCustomType));
            data.put("package", pkg);
            data.put("err_type", Integer.toString(type));
            EventTransfer.getInstance().singleEvent("F290", "F290|10004", System.currentTimeMillis(), 0L, data);
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "reportVcodeException failed", e);
        }
    }

    private void reportVcodeAlarm(String pkg, String count) {
        if (getCustomType() <= 0 || this.mIsOverseas) {
            return;
        }
        try {
            HashMap<String, String> data = new HashMap<>();
            data.put("c_id", Integer.toString(this.mCustomType));
            data.put("package", pkg);
            data.put("count", count);
            EventTransfer.getInstance().singleEvent("F290", "F290|10002", System.currentTimeMillis(), 0L, data);
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "reportVcodeAlarm failed: " + e.getMessage());
        }
    }

    private void reportVcodeLocation(String pkg, String count) {
        if (getCustomType() <= 0 || this.mIsOverseas) {
            return;
        }
        try {
            HashMap<String, String> data = new HashMap<>();
            data.put("c_id", Integer.toString(this.mCustomType));
            data.put("package", pkg);
            data.put("count", count);
            EventTransfer.getInstance().singleEvent("F290", "F290|10003", System.currentTimeMillis(), 0L, data);
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "reportVcodeLocation failed: " + e.getMessage());
        }
    }

    private void reportVcodePower(String pkg, String value, String isKill, String count) {
        if (getCustomType() <= 0 || this.mIsOverseas) {
            return;
        }
        try {
            HashMap<String, String> data = new HashMap<>();
            data.put("c_id", Integer.toString(this.mCustomType));
            data.put("package", pkg);
            data.put("count", count);
            data.put("is_kill", isKill);
            data.put("cap_avg", value);
            EventTransfer.getInstance().singleEvent("F290", "F290|10005", System.currentTimeMillis(), 0L, data);
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "reportVcodePower failed: " + e.getMessage());
        }
    }

    private void reportVcodeWakeLock(String pkg, String time) {
        if (getCustomType() <= 0 || this.mIsOverseas) {
            return;
        }
        try {
            HashMap<String, String> data = new HashMap<>();
            data.put("c_id", Integer.toString(this.mCustomType));
            data.put("package", pkg);
            data.put("locktime_sum", time);
            EventTransfer.getInstance().singleEvent("F290", "F290|10006", System.currentTimeMillis(), 0L, data);
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "reportVcodeWakeLock failed: " + e.getMessage());
        }
    }

    private int combineIntPolicy(int polId, int userHandle) {
        int N = getVivoUserData(userHandle).mVivoAdminList.size();
        int newPolicy = 0;
        if (polId == 423 || polId == 424) {
            newPolicy = 1;
        }
        long modify = 0;
        boolean isMDMSetPolicy = false;
        int i = 0;
        while (true) {
            if (i >= N) {
                break;
            }
            if (423 == polId && SystemProperties.getBoolean("ro.vivo.cust.support.free.sms", false)) {
                newPolicy = 0;
            }
            if (424 == polId && SystemProperties.getBoolean("ro.vivo.cust.support.5g.sms", false)) {
                newPolicy = 0;
            }
            VivoActiveAdmin tmpAdmin = getVivoUserData(userHandle).mVivoAdminList.get(i);
            IntPolicyItem tmpItem = tmpAdmin.mVivoIntPolicyMap.get(Integer.valueOf(polId));
            if (tmpItem != null) {
                isMDMSetPolicy = true;
                if (tmpItem.mPolicy != 0 || 423 == polId || 424 == polId) {
                    int type = tmpItem.mType;
                    if (1 == type) {
                        if (tmpItem.mModify > modify) {
                            newPolicy = tmpItem.mPolicy;
                            modify = tmpItem.mModify;
                        }
                    } else if (2 == type) {
                        if (tmpItem.mPolicy == 1) {
                            newPolicy = 1;
                            break;
                        }
                        if (423 == polId || 424 == polId) {
                            newPolicy = tmpItem.mPolicy;
                        }
                    } else if (8 == type) {
                        newPolicy |= tmpItem.mPolicy;
                    } else if (4 == type && newPolicy > tmpItem.mPolicy) {
                        newPolicy = tmpItem.mPolicy;
                    }
                }
            }
            i++;
        }
        List<Integer> telecomPolicyId = Arrays.asList(401, 403, 405);
        if (!isMDMSetPolicy && userHandle == this.mDefaultPolicyUser && (telecomPolicyId.contains(Integer.valueOf(polId)) || -1 != getVivoVgcManager().getInt(DEFAULT_POLICY_MAP.get(Integer.valueOf(polId)), -1))) {
            return getDefaultIntPolicy(polId);
        }
        return newPolicy;
    }

    private List<String> combineListStringPolicy(int polId, int userHandle) {
        int N = getVivoUserData(userHandle).mVivoAdminList.size();
        List<String> newPolicy = new ArrayList<>();
        for (int i = 0; i < N; i++) {
            VivoActiveAdmin tmpAdmin = getVivoUserData(userHandle).mVivoAdminList.get(i);
            ListStringPolicyItem tmpItem = tmpAdmin.mVivoListPolicyMap.get(Integer.valueOf(polId));
            if (tmpItem != null && tmpItem.mPolicy != null && !tmpItem.mPolicy.isEmpty()) {
                newPolicy.addAll(tmpItem.mPolicy);
            }
            if ((1110 == polId || 1111 == polId) && tmpAdmin.mInfo != null && !newPolicy.contains(tmpAdmin.mInfo.getPackageName())) {
                newPolicy.add(tmpAdmin.mInfo.getPackageName());
            }
        }
        if (newPolicy.isEmpty() && userHandle == this.mDefaultPolicyUser) {
            return getDefaultList(polId);
        }
        return newPolicy;
    }

    static class BasePolicyItem {
        static final int POLICY_ID_UNKNOWN = 0;
        static final int POLICY_TYPE_BYTE = 8;
        static final int POLICY_TYPE_FORBIDDEN_FIRST = 2;
        static final int POLICY_TYPE_GET_SMALL = 4;
        static final int POLICY_TYPE_LAST_SET = 1;
        static final int POLICY_TYPE_UNKONWN = 0;
        int mPolicyId;
        String mPolicyName;

        BasePolicyItem(String policyName, int policyId) {
            this.mPolicyId = 0;
            this.mPolicyName = null;
            this.mPolicyName = policyName;
            this.mPolicyId = policyId;
        }
    }

    static class IntPolicyItem extends BasePolicyItem {
        long mModify;
        int mPolicy;
        int mType;

        IntPolicyItem(String policyName, int policyId, int policy, int type, long modify) {
            super(policyName, policyId);
            this.mPolicy = 0;
            this.mType = 0;
            this.mModify = 0L;
            this.mPolicy = policy;
            this.mType = type;
            this.mModify = modify;
        }
    }

    static class ListStringPolicyItem extends BasePolicyItem {
        List<String> mPolicy;

        ListStringPolicyItem(String policyName, int policyId, List<String> policy) {
            super(policyName, policyId);
            this.mPolicy = new ArrayList();
            this.mPolicy.addAll(policy);
        }
    }

    private boolean setPolicy(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, POLID_PERMISSION_MAP.get(Integer.valueOf(polId)), userHandle);
        if (policy < 0 || policy > 2) {
            throw new IllegalArgumentException("IllegalArgumentException: input is illegal!");
        }
        return saveIntPolicy(admin, polId, policy, userHandle, 1, false);
    }

    private boolean setPolicyCombine(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, POLID_PERMISSION_MAP.get(Integer.valueOf(polId)), userHandle);
        return saveIntPolicy(admin, polId, policy, userHandle, 8, false);
    }

    private boolean setPolicyForbidden(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, POLID_PERMISSION_MAP.get(Integer.valueOf(polId)), userHandle);
        if (policy < 0 || policy > 2) {
            throw new IllegalArgumentException("IllegalArgumentException: input is illegal!");
        }
        return saveIntPolicy(admin, polId, policy, userHandle, 2, false);
    }

    private boolean setPolicyTurnOn(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, POLID_PERMISSION_MAP.get(Integer.valueOf(polId)), userHandle);
        if (policy < 5 || policy > 6) {
            throw new IllegalArgumentException("IllegalArgumentException: input is illegal!");
        }
        if (341 == polId) {
            long callingId = Binder.clearCallingIdentity();
            try {
                if (5 == policy) {
                    Settings.System.putStringForUser(this.mContentResolver, SETTINGS_UPSLIDE_QUICK_OPEN, "open", userHandle);
                    Settings.System.putStringForUser(this.mContentResolver, SETTINGS_UPSLIDE_QUICK_APP_WITH_SMALL_WINDOW, "open", userHandle);
                    Settings.System.putStringForUser(this.mContentResolver, SETTINGS_UPSLIDE_QUICK_SMALL_WINDOW, "open", userHandle);
                } else {
                    if (6 == policy) {
                        Settings.System.putStringForUser(this.mContentResolver, SETTINGS_UPSLIDE_QUICK_OPEN, "close", userHandle);
                        Settings.System.putStringForUser(this.mContentResolver, SETTINGS_UPSLIDE_QUICK_APP_WITH_SMALL_WINDOW, "close", userHandle);
                        Settings.System.putStringForUser(this.mContentResolver, SETTINGS_UPSLIDE_QUICK_SMALL_WINDOW, "close", userHandle);
                    }
                    Binder.restoreCallingIdentity(callingId);
                }
                Binder.restoreCallingIdentity(callingId);
            } catch (Throwable th) {
                Binder.restoreCallingIdentity(callingId);
                throw th;
            }
        }
        return saveIntPolicy(admin, polId, policy, userHandle, 2, false);
    }

    private boolean setBWPolicy(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, POLID_PERMISSION_MAP.get(Integer.valueOf(polId)), userHandle);
        if (policy != 0 && policy != 3 && policy != 4 && policy != 15) {
            throw new IllegalArgumentException("IllegalArgumentException: input is illegal!");
        }
        return saveIntPolicy(admin, polId, policy, userHandle, 1, false);
    }

    private boolean setBWList(ComponentName admin, int listId, List<String> keys, boolean isAdd, int userHandle) {
        checkCallingEmmPermission(admin, POLID_PERMISSION_MAP.get(Integer.valueOf(listId)), userHandle);
        return saveListStringPolicy(admin, listId, keys, isAdd, userHandle, false);
    }

    private boolean saveIntPolicy(ComponentName admin, int polId, int policy, int userHandle, int type, boolean internal) {
        VivoActiveAdmin ap;
        boolean z;
        VivoActiveAdmin ap2;
        synchronized (getLockObject()) {
            int oldPolicy = getIntPolicy(admin, polId, userHandle, internal);
            if (oldPolicy == policy) {
                return true;
            }
            if (internal) {
                ap = getVivoActiveAdminUncheckedLocked(admin, userHandle);
            } else {
                VivoActiveAdmin ap3 = getVivoActiveAdmin(admin, userHandle);
                ap = ap3;
            }
            if (ap != null) {
                if (type == 1 && !isAllowSetPolicy(admin, polId, userHandle)) {
                    return false;
                }
                IntPolicyItem policyItem = ap.mVivoIntPolicyMap.get(Integer.valueOf(polId));
                if (policyItem != null) {
                    if (policyItem.mPolicy != policy) {
                        policyItem.mPolicy = policy;
                    }
                    if (policyItem.mType != type) {
                        policyItem.mType = type;
                    }
                    z = true;
                    ap2 = ap;
                } else {
                    int index = VivoActiveAdmin.INT_POLICY_MAP.indexOfValue(Integer.valueOf(polId));
                    if (type == 1) {
                        mGlobalModify++;
                    }
                    z = true;
                    ap2 = ap;
                    policyItem = new IntPolicyItem((String) VivoActiveAdmin.INT_POLICY_MAP.keyAt(index), polId, policy, type, mGlobalModify);
                }
                ap2.mVivoIntPolicyMap.put(Integer.valueOf(polId), policyItem);
                if (311 == polId) {
                    SystemProperties.set("persist.vivo.emm.hard_set", Integer.toString(policy));
                } else if (332 == polId) {
                    SystemProperties.set("persist.vivo.custom.auto.update", Integer.toString(policy));
                } else if (330 == polId && policy == z) {
                    setPowerSleepMode(0);
                } else if (331 == polId && policy == z) {
                    setFlowSaveModeEnable(false);
                }
                saveVivoSettingsLocked(polId, policy, userHandle);
                return z;
            }
            return false;
        }
    }

    private int getIntPolicy(ComponentName admin, int polId, int userHandle, boolean internal) {
        VivoActiveAdmin ap;
        IntPolicyItem policyItem;
        synchronized (getLockObject()) {
            if (admin != null) {
                if (internal) {
                    ap = getVivoActiveAdminUncheckedLocked(admin, userHandle);
                } else {
                    ap = getVivoActiveAdmin(admin, userHandle);
                }
                if (ap != null && (policyItem = ap.mVivoIntPolicyMap.get(Integer.valueOf(polId))) != null) {
                    if (policyItem.mType == 1) {
                        return combineIntPolicy(polId, userHandle);
                    }
                    return policyItem.mPolicy;
                }
                List<Integer> telecomPolicyId = Arrays.asList(401, 403, 405);
                if (userHandle == this.mDefaultPolicyUser && (telecomPolicyId.contains(Integer.valueOf(polId)) || -1 != getVivoVgcManager().getInt(DEFAULT_POLICY_MAP.get(Integer.valueOf(polId)), -1))) {
                    return getDefaultIntPolicy(polId);
                }
                if (polId != 423 && polId != 424) {
                    return 0;
                }
                return 1;
            }
            return combineIntPolicy(polId, userHandle);
        }
    }

    private boolean saveListStringPolicy(ComponentName admin, int listId, List<String> keys, boolean isAdd, int userHandle, boolean internal) {
        VivoActiveAdmin ap;
        boolean success = true;
        synchronized (getLockObject()) {
            if (internal) {
                ap = getVivoActiveAdminUncheckedLocked(admin, userHandle);
            } else {
                ap = getVivoActiveAdmin(admin, userHandle);
            }
            if (ap == null) {
                return false;
            }
            ListStringPolicyItem policyItem = ap.mVivoListPolicyMap.get(Integer.valueOf(listId));
            if (policyItem == null) {
                int index = VivoActiveAdmin.LISTSTRING_POLICY_MAP.indexOfValue(Integer.valueOf(listId));
                policyItem = new ListStringPolicyItem((String) VivoActiveAdmin.LISTSTRING_POLICY_MAP.keyAt(index), listId, keys);
            }
            if (PHONE_POLID.contains(Integer.valueOf(listId))) {
                if (keys == null || keys.isEmpty()) {
                    policyItem.mPolicy = null;
                } else {
                    if (policyItem.mPolicy == null) {
                        policyItem.mPolicy = new ArrayList();
                    }
                    success = VivoUtils.addItemsFromPhoneNumList(policyItem.mPolicy, keys, isAdd);
                }
            } else if (3215 == listId) {
                policyItem.mPolicy = keys;
            } else if (keys == null || keys.isEmpty()) {
                policyItem.mPolicy = null;
            } else {
                if (policyItem.mPolicy == null) {
                    policyItem.mPolicy = new ArrayList();
                }
                success = VivoUtils.addItemsFromList(policyItem.mPolicy, keys, isAdd);
            }
            ap.mVivoListPolicyMap.put(Integer.valueOf(listId), policyItem);
            saveVivoSettingsLocked(listId, userHandle);
            if (1503 == listId) {
                setPackageListToFastFreezer(getAppPersistentAppList(null, 1503, userHandle));
            }
            return success;
        }
    }

    private void setPackageListToFastFreezer(List<String> list) {
        ArrayList<String> arrayList;
        long callingId = Binder.clearCallingIdentity();
        try {
            Bundle data = new Bundle();
            if (list == null || list.isEmpty()) {
                arrayList = new ArrayList<>();
            } else {
                arrayList = new ArrayList<>(list);
            }
            if (this.mAntiFreezeListPkgs != null && !this.mAntiFreezeListPkgs.isEmpty()) {
                for (int i = 0; i < this.mAntiFreezeListPkgs.size(); i++) {
                    if (!arrayList.contains(this.mAntiFreezeListPkgs.get(i))) {
                        arrayList.add(this.mAntiFreezeListPkgs.get(i));
                    }
                }
            }
            data.putStringArrayList("list", arrayList);
            boolean result = this.mActivityManager.setPackageList("type_request_dpms_persistent", data);
            VLog.d(VIVO_LOG_TAG, "persistent app list :" + arrayList + " ;setPackageList result:" + result);
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    private List<String> getListStringPolicy(ComponentName admin, int polId, int userHandle, boolean internal) {
        VivoActiveAdmin ap;
        ListStringPolicyItem policyItem;
        synchronized (getLockObject()) {
            if (admin != null) {
                if (internal) {
                    ap = getVivoActiveAdminUncheckedLocked(admin, userHandle);
                } else {
                    ap = getVivoActiveAdmin(admin, userHandle);
                }
                if (ap != null && (policyItem = ap.mVivoListPolicyMap.get(Integer.valueOf(polId))) != null) {
                    return policyItem.mPolicy;
                }
                if (userHandle == this.mDefaultPolicyUser) {
                    return getDefaultList(polId);
                }
                return null;
            }
            return combineListStringPolicy(polId, userHandle);
        }
    }

    private boolean setUserRestrictionPolicy(ComponentName admin, int polId, int policy, int userHandle) {
        checkCallingEmmPermission(admin, POLID_RESTRICTION_MAP.get(Integer.valueOf(polId)).mPermission, userHandle);
        if (policy < 0 || policy > 1) {
            throw new IllegalArgumentException("IllegalArgumentException: setUserRestrictionPolicy input is illegal!");
        }
        synchronized (getLockObject()) {
            VivoActiveAdmin ap = getVivoActiveAdmin(admin, userHandle);
            if (ap != null) {
                this.mService.setUserRestriction(admin, admin == null ? null : admin.getPackageName(), POLID_RESTRICTION_MAP.get(Integer.valueOf(polId)).mRestriction, policy == 1, false);
                if (110 == polId) {
                    UserManagerService userManagerService = UserManagerService.getInstance();
                    userManagerService.setUserRestriction(POLID_RESTRICTION_MAP.get(Integer.valueOf(polId)).mRestriction, policy == 1, 999);
                }
                saveIntPolicy(admin, polId, policy, userHandle, 2, false);
                return true;
            }
            return false;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:34:0x00b6  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int getUserRestrictionPolicy(android.content.ComponentName r13, int r14, int r15) {
        /*
            r12 = this;
            java.lang.Object r0 = r12.getLockObject()
            monitor-enter(r0)
            r1 = 0
            r2 = 0
            r3 = 0
            r4 = 0
            r5 = 0
            if (r13 != 0) goto L71
            com.android.server.devicepolicy.VivoCustomDpmsImpl$VivoPolicyData r6 = r12.getVivoUserData(r15)     // Catch: java.lang.Throwable -> L80
            java.util.ArrayList<com.android.server.devicepolicy.VivoCustomDpmsImpl$VivoActiveAdmin> r6 = r6.mVivoAdminList     // Catch: java.lang.Throwable -> L80
            int r6 = r6.size()     // Catch: java.lang.Throwable -> L80
            r7 = 0
        L17:
            if (r7 >= r6) goto L70
            r8 = 1
            r12.mIsEmmAPI = r8     // Catch: java.lang.Throwable -> L80
            com.android.server.devicepolicy.DevicePolicyManagerService r8 = r12.mService     // Catch: java.lang.Exception -> L36 java.lang.Throwable -> L80
            com.android.server.devicepolicy.VivoCustomDpmsImpl$VivoPolicyData r9 = r12.getVivoUserData(r15)     // Catch: java.lang.Exception -> L36 java.lang.Throwable -> L80
            java.util.ArrayList<com.android.server.devicepolicy.VivoCustomDpmsImpl$VivoActiveAdmin> r9 = r9.mVivoAdminList     // Catch: java.lang.Exception -> L36 java.lang.Throwable -> L80
            java.lang.Object r9 = r9.get(r7)     // Catch: java.lang.Exception -> L36 java.lang.Throwable -> L80
            com.android.server.devicepolicy.VivoCustomDpmsImpl$VivoActiveAdmin r9 = (com.android.server.devicepolicy.VivoCustomDpmsImpl.VivoActiveAdmin) r9     // Catch: java.lang.Exception -> L36 java.lang.Throwable -> L80
            com.android.server.devicepolicy.utils.VivoAdminInfo r9 = r9.mInfo     // Catch: java.lang.Exception -> L36 java.lang.Throwable -> L80
            android.content.ComponentName r9 = r9.getComponent()     // Catch: java.lang.Exception -> L36 java.lang.Throwable -> L80
            android.os.Bundle r8 = r8.getUserRestrictions(r9, r4, r5)     // Catch: java.lang.Exception -> L36 java.lang.Throwable -> L80
            r3 = r8
            goto L53
        L36:
            r8 = move-exception
            java.lang.String r9 = "VDPMS"
            java.lang.StringBuilder r10 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L80
            r10.<init>()     // Catch: java.lang.Throwable -> L80
            java.lang.String r11 = "getUserRestrictionPolicy failed!"
            java.lang.StringBuilder r10 = r10.append(r11)     // Catch: java.lang.Throwable -> L80
            java.lang.StringBuilder r10 = r10.append(r8)     // Catch: java.lang.Throwable -> L80
            java.lang.String r10 = r10.toString()     // Catch: java.lang.Throwable -> L80
            com.vivo.common.utils.VLog.w(r9, r10)     // Catch: java.lang.Throwable -> L80
            r8.printStackTrace()     // Catch: java.lang.Throwable -> L80
        L53:
            r12.mIsEmmAPI = r5     // Catch: java.lang.Throwable -> L80
            if (r3 == 0) goto L6d
            android.util.ArrayMap<java.lang.Integer, com.android.server.devicepolicy.VivoCustomDpmsImpl$RestrictionItem> r8 = com.android.server.devicepolicy.VivoCustomDpmsImpl.POLID_RESTRICTION_MAP     // Catch: java.lang.Throwable -> L80
            java.lang.Integer r9 = java.lang.Integer.valueOf(r14)     // Catch: java.lang.Throwable -> L80
            java.lang.Object r8 = r8.get(r9)     // Catch: java.lang.Throwable -> L80
            com.android.server.devicepolicy.VivoCustomDpmsImpl$RestrictionItem r8 = (com.android.server.devicepolicy.VivoCustomDpmsImpl.RestrictionItem) r8     // Catch: java.lang.Throwable -> L80
            java.lang.String r8 = r8.mRestriction     // Catch: java.lang.Throwable -> L80
            boolean r8 = r3.getBoolean(r8, r5)     // Catch: java.lang.Throwable -> L80
            r1 = r8
            if (r1 == 0) goto L6d
            goto L70
        L6d:
            int r7 = r7 + 1
            goto L17
        L70:
            goto Lb4
        L71:
            com.android.server.devicepolicy.DevicePolicyManagerService r6 = r12.mService     // Catch: java.lang.Throwable -> L80 java.lang.Exception -> L82
            if (r13 != 0) goto L76
            goto L7a
        L76:
            java.lang.String r4 = r13.getPackageName()     // Catch: java.lang.Throwable -> L80 java.lang.Exception -> L82
        L7a:
            android.os.Bundle r4 = r6.getUserRestrictions(r13, r4, r5)     // Catch: java.lang.Throwable -> L80 java.lang.Exception -> L82
            r3 = r4
            goto L9f
        L80:
            r1 = move-exception
            goto Lb9
        L82:
            r4 = move-exception
            java.lang.String r6 = "VDPMS"
            java.lang.StringBuilder r7 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L80
            r7.<init>()     // Catch: java.lang.Throwable -> L80
            java.lang.String r8 = "getUserRestrictionPolicy failed!"
            java.lang.StringBuilder r7 = r7.append(r8)     // Catch: java.lang.Throwable -> L80
            java.lang.StringBuilder r7 = r7.append(r4)     // Catch: java.lang.Throwable -> L80
            java.lang.String r7 = r7.toString()     // Catch: java.lang.Throwable -> L80
            com.vivo.common.utils.VLog.w(r6, r7)     // Catch: java.lang.Throwable -> L80
            r4.printStackTrace()     // Catch: java.lang.Throwable -> L80
        L9f:
            if (r3 == 0) goto Lb4
            android.util.ArrayMap<java.lang.Integer, com.android.server.devicepolicy.VivoCustomDpmsImpl$RestrictionItem> r4 = com.android.server.devicepolicy.VivoCustomDpmsImpl.POLID_RESTRICTION_MAP     // Catch: java.lang.Throwable -> L80
            java.lang.Integer r6 = java.lang.Integer.valueOf(r14)     // Catch: java.lang.Throwable -> L80
            java.lang.Object r4 = r4.get(r6)     // Catch: java.lang.Throwable -> L80
            com.android.server.devicepolicy.VivoCustomDpmsImpl$RestrictionItem r4 = (com.android.server.devicepolicy.VivoCustomDpmsImpl.RestrictionItem) r4     // Catch: java.lang.Throwable -> L80
            java.lang.String r4 = r4.mRestriction     // Catch: java.lang.Throwable -> L80
            boolean r4 = r3.getBoolean(r4, r5)     // Catch: java.lang.Throwable -> L80
            r1 = r4
        Lb4:
            if (r1 == 0) goto Lb7
            r2 = 1
        Lb7:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L80
            return r2
        Lb9:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L80
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.devicepolicy.VivoCustomDpmsImpl.getUserRestrictionPolicy(android.content.ComponentName, int, int):int");
    }

    static class RestrictionItem {
        String mPermission;
        String mRestriction;

        RestrictionItem(String restriction, String permission) {
            this.mRestriction = null;
            this.mPermission = null;
            this.mRestriction = restriction;
            this.mPermission = permission;
        }
    }

    private boolean isMultiAdmin() {
        VLog.d(VIVO_LOG_TAG, "MultiAdmin " + this.mIsMultiAdmin);
        return this.mIsMultiAdmin;
    }

    private boolean isPriorMultiAdmin() {
        VLog.d(VIVO_LOG_TAG, "Prior MultiAdmin " + this.mIsPriorMultiAdmin);
        return this.mIsPriorMultiAdmin;
    }

    private boolean isAllowSetPolicy(ComponentName admin, int polId, int userHandle) {
        if (isPriorMultiAdmin()) {
            int tmpPolicy = getIntPolicy(null, polId, userHandle, true);
            boolean isMDMAdmin = false;
            for (VivoEmmInfo emm : getVivoUserData(userHandle).mEmmInfoMap.values()) {
                if ((admin == null ? null : admin.getPackageName()).equals(emm.getEmmPackageName()) && !emm.getEmmShortName().contains("VIVO")) {
                    isMDMAdmin = true;
                }
            }
            if (!isMDMAdmin && tmpPolicy != 0) {
                VLog.d(VIVO_LOG_TAG, "isAllowSetPolicy not allow set policy");
                return false;
            }
        }
        return true;
    }

    public void singleEvent(String methodInfo, String callingPkgName, boolean isDumpNeeded) {
        try {
            Map<String, String> params = new HashMap<>();
            params.put("method_info", methodInfo);
            params.put("calling_pkg", Objects.toString(callingPkgName));
            String dump = isDumpNeeded ? dump() : "no need dump";
            params.put(VivoMultiWindowConfig.ADB_DEBUG_DUMP, dump);
            VLog.d(VIVO_LOG_TAG, "singleEvent begin, methodInfo:" + methodInfo + ", calling_pkg:" + callingPkgName);
            EventTransfer.getInstance().singleEvent("F636", "F636|10001", System.currentTimeMillis(), 0L, params);
            VLog.d(VIVO_LOG_TAG, "singleEvent end");
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "singleEvent failed", e);
        }
    }

    public String dump() throws IOException {
        try {
            StringWriter sw = new StringWriter();
            try {
                PrintWriter pw = new PrintWriter(sw);
                try {
                    this.mService.dump((FileDescriptor) null, pw, (String[]) null);
                    String string = sw.toString();
                    pw.close();
                    sw.close();
                    return string;
                } finally {
                }
            } finally {
            }
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "dump failed", e);
            return "dump failed" + e.toString();
        }
    }

    public boolean isCallerInCameraWhiteList(String callingPkgName) {
        if ("com.android.camera".equals(callingPkgName)) {
            VLog.d(VIVO_LOG_TAG, "isCallerInCameraWhiteList callingPkg: " + callingPkgName);
            return true;
        }
        VLog.d(VIVO_LOG_TAG, "not callerInCameraWhiteList callingPkg: " + callingPkgName);
        return false;
    }

    public boolean isInComponentWhiteList(ComponentName componentName) {
        if (componentName == null) {
            VLog.i(VIVO_LOG_TAG, "ComponentName is null, just return false");
            return false;
        }
        List<String> classWhiteList = new ArrayList<>();
        classWhiteList.add("com.didichuxing.gallery.FaceMaskCameraPreviewActivity");
        classWhiteList.add("com.nq.mdm.receiver.DeviceManagerReceiver");
        if (classWhiteList.contains(componentName.getClassName())) {
            VLog.i(VIVO_LOG_TAG, "skip check class");
            return true;
        }
        List<String> pkgWhiteList = new ArrayList<>();
        pkgWhiteList.add("com.mobile.boe");
        pkgWhiteList.add("com.nq.mdm");
        pkgWhiteList.add("com.huaxiaozhu.driver");
        pkgWhiteList.add("com.sdu.didi.gsui");
        pkgWhiteList.add("com.honghusaas.driver.six");
        pkgWhiteList.add("com.honghusaas.qianxing.driver");
        if (!pkgWhiteList.contains(componentName.getPackageName())) {
            return false;
        }
        VLog.i(VIVO_LOG_TAG, "skip check pkg");
        return true;
    }

    private void disableDoubleinstance(ComponentName admin, int userHandle, int policy, boolean success) throws Throwable {
        if (success) {
            List<String> appDisabledApplist = getListStringPolicy(admin, VivoSplitScreenManagerService.VIVO_RESTRICTION_LIST_APP_DISABLED_APP, userHandle, true);
            if (appDisabledApplist == null || appDisabledApplist.isEmpty() || !appDisabledApplist.contains("com.vivo.doubleinstance")) {
                long callingId = Binder.clearCallingIdentity();
                try {
                    PackageInfo packageInfo = this.mIPackageManager.getPackageInfo("com.vivo.doubleinstance", 0L, userHandle);
                    if (packageInfo != null) {
                        int key = policy == 1 ? 2 : 1;
                        try {
                            this.mIPackageManager.setApplicationEnabledSetting("com.vivo.doubleinstance", key, 0, userHandle, this.mContext.getPackageName());
                            VLog.d(VIVO_LOG_TAG, "disable Doubleinstance :" + (key == 2));
                        } catch (Exception e) {
                        } catch (Throwable th) {
                            th = th;
                            Binder.restoreCallingIdentity(callingId);
                            throw th;
                        }
                    }
                } catch (Exception e2) {
                } catch (Throwable th2) {
                    th = th2;
                }
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    public boolean isNeedDisableDoubleinstance() {
        if (getCustomType() <= 0 || this.mIsOverseas) {
            VLog.e(VIVO_LOG_TAG, "This device is not enterprise custom device,so need to disable doubleinstance.");
            return true;
        }
        boolean isNeedDisableDoubleinstance = false;
        try {
            if (1 == getVivoVgcManager().getInt("enterprise_do_disable_doubleinstance", 0)) {
                isNeedDisableDoubleinstance = true;
            }
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "isNeedDisableDoubleinstance " + e);
        }
        VLog.d(VIVO_LOG_TAG, "customType = " + getCustomType() + ", isNeedDisableDoubleinstance = " + isNeedDisableDoubleinstance);
        return isNeedDisableDoubleinstance;
    }

    private void setDefaultWlanPolicy(int wlanPolicy) {
        WifiManager mWifiManager;
        long callingId = Binder.clearCallingIdentity();
        try {
            try {
                if (getVivoVgcManager() != null) {
                    String policyName = DEFAULT_POLICY_MAP.get(1);
                    int defaultPolicy = getVivoVgcManager().getInt(policyName, 0);
                    if (!this.mIsBootCompleted && wlanPolicy == defaultPolicy && (mWifiManager = (WifiManager) this.mContext.getSystemService("wifi")) != null) {
                        if (wlanPolicy == 5) {
                            if (!mWifiManager.isWifiEnabled()) {
                                mWifiManager.setWifiEnabled(true);
                            }
                        } else if (wlanPolicy == 6) {
                            if (mWifiManager.isWifiEnabled()) {
                                mWifiManager.setWifiEnabled(false);
                            }
                        } else if (wlanPolicy == 1) {
                            if (mWifiManager.isWifiEnabled()) {
                                mWifiManager.setWifiEnabled(false);
                            }
                        } else if (wlanPolicy == 2 && !mWifiManager.isWifiEnabled()) {
                            mWifiManager.setWifiEnabled(true);
                        }
                    }
                }
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "setDefaultWlanPolicy failed, " + e);
                e.printStackTrace();
            }
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    private void setVivoDefaultPolicy() {
        List<Integer> intPolicyId = Arrays.asList(1, 311, 332, 341, 330, 331, 11);
        Iterator<Integer> it = intPolicyId.iterator();
        while (it.hasNext()) {
            int polId = it.next().intValue();
            if (-1 != getVivoVgcManager().getInt(DEFAULT_POLICY_MAP.get(Integer.valueOf(polId)), -1)) {
                getIntPolicy(null, polId, this.mDefaultPolicyUser, true);
                sendChangedNotification(polId, this.mDefaultPolicyUser);
            }
        }
        int telecomPermissionWhiteListPolicy = getIntPolicy(null, 418, this.mDefaultPolicyUser, true);
        if (telecomPermissionWhiteListPolicy == getVivoVgcManager().getInt(DEFAULT_POLICY_MAP.get(418), -1)) {
            Message msg = new Message();
            msg.what = 15;
            msg.arg1 = telecomPermissionWhiteListPolicy;
            this.mHandler.sendMessageDelayed(msg, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        }
        List<Integer> listPolicyId = Arrays.asList(1306, 1502, Integer.valueOf(VivoSplitScreenManagerService.VIVO_RESTRICTION_LIST_APP_DISABLED_APP), 1509);
        Iterator<Integer> it2 = listPolicyId.iterator();
        while (it2.hasNext()) {
            int listPolId = it2.next().intValue();
            int N = getVivoUserData(this.mDefaultPolicyUser).mVivoAdminList.size();
            boolean isMdmSetList = false;
            int i = 0;
            while (true) {
                if (i >= N) {
                    break;
                }
                VivoActiveAdmin tmpAdmin = getVivoUserData(this.mDefaultPolicyUser).mVivoAdminList.get(i);
                ListStringPolicyItem tmpItem = tmpAdmin.mVivoListPolicyMap.get(Integer.valueOf(listPolId));
                if (tmpItem == null || tmpItem.mPolicy == null || tmpItem.mPolicy.isEmpty()) {
                    i++;
                } else {
                    isMdmSetList = true;
                    break;
                }
            }
            if (!isMdmSetList) {
                List<String> defaultList = new ArrayList<>(getVivoVgcManager().getStringList(DEFAULT_POLICY_MAP.get(Integer.valueOf(listPolId)), new ArrayList()));
                List<String> lastSetList = new ArrayList<>();
                if (this.mDefaultPolicyMap.containsKey(Integer.valueOf(listPolId))) {
                    lastSetList.addAll(this.mDefaultPolicyMap.get(Integer.valueOf(listPolId)).mPolicy);
                }
                if ((!defaultList.isEmpty() && !compareTwoLists(defaultList, lastSetList)) || (defaultList.isEmpty() && !lastSetList.isEmpty())) {
                    setDefaultListStatus(listPolId, DEFAULT_POLICY_MAP.get(Integer.valueOf(listPolId)), defaultList);
                    sendChangedNotification(listPolId, this.mDefaultPolicyUser);
                }
            }
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    private int getDefaultIntPolicy(int polId) {
        List<Integer> telecomPolicyId = Arrays.asList(401, 403, 405);
        if (telecomPolicyId.contains(Integer.valueOf(polId))) {
            return getDefaultTelecomPolicy(polId);
        }
        String policyName = DEFAULT_POLICY_MAP.get(Integer.valueOf(polId));
        int defaultPolicy = getVivoVgcManager().getInt(policyName, 0);
        VLog.d(VIVO_LOG_TAG, "getDefaultIntPolicy polId:" + polId + ", policyName " + policyName + ", defaultPolicy: " + defaultPolicy);
        switch (polId) {
            case 11:
                setUSBAP(defaultPolicy);
                return defaultPolicy;
            case 12:
                setUSBOTG(defaultPolicy);
                return defaultPolicy;
            case 202:
                setMobileData(defaultPolicy);
                return defaultPolicy;
            case 311:
                SystemProperties.set("persist.vivo.emm.hard_set", Integer.toString(defaultPolicy));
                return defaultPolicy;
            case 325:
                setMockLocation(defaultPolicy);
                return defaultPolicy;
            case 330:
                if (defaultPolicy == 1) {
                    setPowerSleepMode(0);
                }
                return defaultPolicy;
            case 331:
                if (defaultPolicy == 1) {
                    setFlowSaveModeEnable(false);
                }
                return defaultPolicy;
            case 332:
                SystemProperties.set("persist.vivo.custom.auto.update", Integer.toString(defaultPolicy));
                return defaultPolicy;
            case 341:
                if (defaultPolicy == 0) {
                    defaultPolicy = 5;
                }
                setQuickLaunch(defaultPolicy);
                return defaultPolicy;
            default:
                return defaultPolicy;
        }
    }

    private int getDefaultTelecomPolicy(int polId) {
        int sim1Policy = 0;
        int sim2Policy = 0;
        switch (polId) {
            case 401:
                sim1Policy = getIntPolicy(null, 408, this.mDefaultPolicyUser, true);
                sim2Policy = getIntPolicy(null, 409, this.mDefaultPolicyUser, true);
                break;
            case 403:
                sim1Policy = getIntPolicy(null, 410, this.mDefaultPolicyUser, true);
                sim2Policy = getIntPolicy(null, 411, this.mDefaultPolicyUser, true);
                break;
            case 405:
                sim1Policy = getIntPolicy(null, 412, this.mDefaultPolicyUser, true);
                sim2Policy = getIntPolicy(null, 413, this.mDefaultPolicyUser, true);
                break;
        }
        int policy = updateMixedPhoneOutPolicy(sim1Policy, sim2Policy);
        VLog.d(VIVO_LOG_TAG, "getDefaultIntPolicy polId:" + polId + ", defaultPolicy: " + policy);
        return policy;
    }

    private void setUSBAP(int defaultPolicy) {
        if (this.mIsBootCompleted && defaultPolicy == 1) {
            long callingId = Binder.clearCallingIdentity();
            try {
                try {
                    if (this.mTetheringManager == null) {
                        this.mTetheringManager = (TetheringManager) this.mContext.getSystemService("tethering");
                    }
                    this.mTetheringManager.setUsbTethering(false);
                } catch (Exception e) {
                    VLog.e(VIVO_LOG_TAG, "setUSBAP failed," + e);
                    e.printStackTrace();
                }
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    private void setUSBOTG(int defaultPolicy) {
        long callingId = Binder.clearCallingIdentity();
        try {
            try {
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "setUSBOTG failed, " + e);
                e.printStackTrace();
            }
            if (defaultPolicy == 1) {
                setOtgEnable(false);
            } else {
                if (defaultPolicy == 0) {
                    setOtgEnable(true);
                }
                Binder.restoreCallingIdentity(callingId);
            }
            Binder.restoreCallingIdentity(callingId);
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(callingId);
            throw th;
        }
    }

    private void setMobileData(int defaultPolicy) {
        long callingId = Binder.clearCallingIdentity();
        try {
            try {
                if (this.mTelephonyManager == null) {
                    this.mTelephonyManager = (TelephonyManager) this.mContext.getSystemService("phone");
                }
                if (defaultPolicy == 1) {
                    if (this.mTelephonyManager.isDataEnabled()) {
                        this.mTelephonyManager.setDataEnabled(false);
                    }
                } else if (defaultPolicy == 2 && !this.mTelephonyManager.isDataEnabled()) {
                    this.mTelephonyManager.setDataEnabled(true);
                }
            } catch (Exception e) {
                e.printStackTrace();
                VLog.e(VIVO_LOG_TAG, "setMobileData failed, " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    private void setMockLocation(int defaultPolicy) {
        long callingId = Binder.clearCallingIdentity();
        if (defaultPolicy == 1) {
            try {
                try {
                    List<AppOpsManager.PackageOps> packageOps = this.mAppOpsManager.getPackagesForOps(new int[]{58});
                    if (packageOps != null && packageOps.size() > 0) {
                        for (AppOpsManager.PackageOps packageOp : packageOps) {
                            if (((AppOpsManager.OpEntry) packageOp.getOps().get(0)).getMode() != 2) {
                                ApplicationInfo ai = this.mContext.getPackageManager().getApplicationInfo(packageOp.getPackageName(), 512);
                                this.mAppOpsManager.setMode(58, ai.uid, packageOp.getPackageName(), 2);
                            }
                        }
                    }
                } catch (Exception e) {
                    VLog.e(VIVO_LOG_TAG, "setMockLocation fail! " + e.getMessage());
                }
            } finally {
                Binder.restoreCallingIdentity(callingId);
            }
        }
    }

    private void setQuickLaunch(int defaultPolicy) {
        long callingId = Binder.clearCallingIdentity();
        try {
            try {
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "setQuickLaunch fail! " + e.getMessage());
            }
            if (5 == defaultPolicy) {
                Settings.System.putStringForUser(this.mContentResolver, SETTINGS_UPSLIDE_QUICK_OPEN, "open", this.mDefaultPolicyUser);
                Settings.System.putStringForUser(this.mContentResolver, SETTINGS_UPSLIDE_QUICK_APP_WITH_SMALL_WINDOW, "open", this.mDefaultPolicyUser);
                Settings.System.putStringForUser(this.mContentResolver, SETTINGS_UPSLIDE_QUICK_SMALL_WINDOW, "open", this.mDefaultPolicyUser);
            } else {
                if (6 == defaultPolicy) {
                    Settings.System.putStringForUser(this.mContentResolver, SETTINGS_UPSLIDE_QUICK_OPEN, "close", this.mDefaultPolicyUser);
                    Settings.System.putStringForUser(this.mContentResolver, SETTINGS_UPSLIDE_QUICK_APP_WITH_SMALL_WINDOW, "close", this.mDefaultPolicyUser);
                    Settings.System.putStringForUser(this.mContentResolver, SETTINGS_UPSLIDE_QUICK_SMALL_WINDOW, "close", this.mDefaultPolicyUser);
                }
                Binder.restoreCallingIdentity(callingId);
            }
            Binder.restoreCallingIdentity(callingId);
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(callingId);
            throw th;
        }
    }

    private List<String> getDefaultList(int polId) {
        String policyName = DEFAULT_POLICY_MAP.get(Integer.valueOf(polId));
        List<String> defaultList = new ArrayList<>(getVivoVgcManager().getStringList(policyName, new ArrayList()));
        VLog.d(VIVO_LOG_TAG, "getDefaultList polId:" + polId + ", policyName: " + policyName + ", defaultList = " + defaultList);
        return defaultList;
    }

    private void setDefaultListStatus(int polId, String policyName, List<String> defaultList) {
        VLog.d(VIVO_LOG_TAG, "setDefaultListStatus polId:" + polId + ", policyName: " + policyName + ", defaultList = " + defaultList);
        long callingId = Binder.clearCallingIdentity();
        try {
            try {
                List<String> lastSetList = new ArrayList<>();
                if (this.mDefaultPolicyMap.containsKey(Integer.valueOf(polId))) {
                    lastSetList.addAll(this.mDefaultPolicyMap.get(Integer.valueOf(polId)).mPolicy);
                }
                List<String> removePkg = new ArrayList<>(lastSetList);
                if (defaultList != null) {
                    List<String> allowPkgs = getAllowSetPkgs(polId, defaultList);
                    defaultList.clear();
                    defaultList.addAll(allowPkgs);
                    for (String pkg : lastSetList) {
                        if (defaultList.contains(pkg)) {
                            removePkg.remove(pkg);
                        }
                    }
                    addDefaultList(polId, defaultList);
                    ListStringPolicyItem item = new ListStringPolicyItem(policyName, polId, defaultList);
                    this.mDefaultPolicyMap.put(Integer.valueOf(polId), item);
                    saveVivoDefaultPolicy(this.mDefaultPolicyUser);
                }
                if (removePkg.size() >= 1) {
                    removeDefaultList(polId, removePkg);
                }
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "setDefaultListStatus exception: " + e);
                e.printStackTrace();
            }
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    private List<String> getAllowSetPkgs(int polId, List<String> defaultList) throws RemoteException {
        List<String> allowPkgs = new ArrayList<>();
        for (String pkg : defaultList) {
            PackageInfo packageInfo = this.mIPackageManager.getPackageInfo(pkg, 0L, this.mDefaultPolicyUser);
            switch (polId) {
                case VivoSplitScreenManagerService.VIVO_RESTRICTION_LIST_APP_DISABLED_APP /* 1501 */:
                    if (packageInfo == null || !isAllowDisabled(packageInfo)) {
                        VLog.i(VIVO_LOG_TAG, "setAppDisabledAppList pkg" + pkg + " is not exist or not allowed to disable");
                        break;
                    } else {
                        allowPkgs.add(pkg);
                        break;
                    }
                case 1502:
                    if (!isAllowDisableLaunch(pkg, this.mDefaultPolicyUser)) {
                        VLog.i(VIVO_LOG_TAG, "setAppDisallowedLaunchList pkg" + pkg + " is not exist or not allowed to disallow launch");
                        break;
                    } else {
                        allowPkgs.add(pkg);
                        break;
                    }
                case 1509:
                    if (packageInfo == null) {
                        VLog.i(VIVO_LOG_TAG, "set APP_PERMISSION_WHITE pkg" + pkg + " is not exist");
                        break;
                    } else {
                        allowPkgs.add(pkg);
                        break;
                    }
                default:
                    allowPkgs.add(pkg);
                    break;
            }
        }
        return allowPkgs;
    }

    private void addDefaultList(int polId, List<String> defaultList) throws Throwable {
        switch (polId) {
            case 1306:
                setDefaultTelecomMaskPermissionList(defaultList, this.mDefaultPolicyUser, true);
                return;
            case VivoSplitScreenManagerService.VIVO_RESTRICTION_LIST_APP_DISABLED_APP /* 1501 */:
                setPackagesDisableAsUser(defaultList, true, this.mDefaultPolicyUser);
                return;
            case 1502:
                setPackagesSuspendedAsUser(defaultList, true, this.mDefaultPolicyUser);
                return;
            case 1509:
                long id = Binder.clearCallingIdentity();
                try {
                    try {
                        AppsPermisionsThread localThread = new AppsPermisionsThread(defaultList, this.mDefaultPolicyUser, true);
                        localThread.start();
                    } catch (Exception e) {
                        VLog.w(VIVO_LOG_TAG, "failed to restore default AppPermissionWhiteList ", e);
                    }
                    return;
                } finally {
                    Binder.restoreCallingIdentity(id);
                }
            default:
                return;
        }
    }

    private void removeDefaultList(int polId, List<String> removePkg) throws Throwable {
        switch (polId) {
            case 1306:
                setDefaultTelecomMaskPermissionList(removePkg, this.mDefaultPolicyUser, false);
                return;
            case VivoSplitScreenManagerService.VIVO_RESTRICTION_LIST_APP_DISABLED_APP /* 1501 */:
                setPackagesDisableAsUser(removePkg, false, this.mDefaultPolicyUser);
                return;
            case 1502:
                setPackagesSuspendedAsUser(removePkg, false, this.mDefaultPolicyUser);
                return;
            case 1509:
                long id = Binder.clearCallingIdentity();
                try {
                    try {
                        AppsPermisionsThread localThread = new AppsPermisionsThread(removePkg, this.mDefaultPolicyUser, false);
                        localThread.start();
                    } catch (Exception e) {
                        VLog.w(VIVO_LOG_TAG, "failed to clear default AppPermissionWhiteList ", e);
                    }
                    return;
                } finally {
                    Binder.restoreCallingIdentity(id);
                }
            default:
                return;
        }
    }

    private void setPackagesSuspendedAsUser(List<String> keys, Boolean isAdd, int userHandle) {
        VLog.d(VIVO_LOG_TAG, "setPackagesSuspendedAsUser keys:" + keys + ", isAdd:" + isAdd + ", userHandle = " + userHandle);
        long callingId = Binder.clearCallingIdentity();
        try {
            String[] unactionedPackages = this.mIPackageManager.setPackagesSuspendedAsUser((String[]) keys.toArray(new String[keys.size()]), isAdd.booleanValue(), (PersistableBundle) null, (PersistableBundle) null, (SuspendDialogInfo) null, 0, VivoPermissionUtils.OS_PKG, 0, userHandle);
            if (unactionedPackages.length > 0) {
                keys.removeAll(Arrays.asList(unactionedPackages));
            }
            UserManager mUserManager = UserManager.get(this.mContext);
            for (UserInfo ui : mUserManager.getUsers()) {
                if (ui.id == 999) {
                    List<String> pkgs = new ArrayList<>();
                    for (String name : keys) {
                        PackageInfo packageInfo = this.mIPackageManager.getPackageInfo(name, 0L, ui.id);
                        if (packageInfo != null) {
                            pkgs.add(name);
                        }
                    }
                    if (pkgs.size() > 0) {
                        this.mIPackageManager.setPackagesSuspendedAsUser((String[]) pkgs.toArray(new String[pkgs.size()]), isAdd.booleanValue(), (PersistableBundle) null, (PersistableBundle) null, (SuspendDialogInfo) null, 0, VivoPermissionUtils.OS_PKG, 0, ui.id);
                    }
                }
            }
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "setAppDisallowedLaunchList failed " + e);
            e.printStackTrace();
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    private void setPackagesDisableAsUser(List<String> keys, Boolean isAdd, int userHandle) {
        PackageInfo packageInfo;
        String str;
        VLog.d(VIVO_LOG_TAG, "setPackagesDisableAsUser keys:" + keys + ", isAdd:" + isAdd + ", userHandle = " + userHandle);
        long callingId = Binder.clearCallingIdentity();
        for (String pkg : keys) {
            try {
                packageInfo = this.mIPackageManager.getPackageInfo(pkg, 0L, userHandle);
            } catch (Exception e) {
                VLog.e(VIVO_LOG_TAG, "setAppDisabledAppList packageNames = " + pkg + " failed! " + e);
                e.printStackTrace();
            }
            if (packageInfo != null) {
                if (isAdd.booleanValue() && !isAllowDisabled(packageInfo)) {
                    str = "setAppDisabledAppList pkg";
                } else {
                    this.mIPackageManager.setApplicationEnabledSetting(pkg, isAdd.booleanValue() ? 2 : 1, 0, userHandle, this.mContext.getPackageName());
                    if ("com.vivo.floatingball".equals(pkg) && isAdd.booleanValue()) {
                        Settings.Secure.putIntForUser(this.mContentResolver, "floating_ball_enabled", 0, userHandle);
                    }
                    if (this.mIPackageManager.getPackageInfo(pkg, 0L, 999) != null) {
                        VLog.i(VIVO_LOG_TAG, "setAppDisabledAppList pkg" + pkg + " is exist double instance");
                        this.mIPackageManager.setApplicationEnabledSetting(pkg, isAdd.booleanValue() ? 2 : 1, 0, 999, this.mContext.getPackageName());
                    }
                }
            } else {
                str = "setAppDisabledAppList pkg";
            }
            VLog.i(VIVO_LOG_TAG, str + pkg + " is not exist or not allowed to disable");
        }
        Binder.restoreCallingIdentity(callingId);
    }

    private void clearDefaultList(int listId, int userHandle) throws Throwable {
        VLog.d(VIVO_LOG_TAG, "clearDefaultList listId = " + listId + " userHandle = " + userHandle);
        if (this.mDefaultPolicyMap.containsKey(Integer.valueOf(listId))) {
            removeDefaultList(listId, this.mDefaultPolicyMap.get(Integer.valueOf(listId)).mPolicy);
            this.mDefaultPolicyMap.remove(Integer.valueOf(listId));
            saveVivoDefaultPolicy(userHandle);
        }
    }

    private void restoreDefaultList(int listId, int userHandle) throws Throwable {
        List<String> defaultList = getDefaultList(listId);
        addDefaultList(listId, defaultList);
        ListStringPolicyItem item = new ListStringPolicyItem(DEFAULT_POLICY_MAP.get(Integer.valueOf(listId)), listId, defaultList);
        this.mDefaultPolicyMap.put(Integer.valueOf(listId), item);
        saveVivoDefaultPolicy(userHandle);
    }

    private boolean compareTwoLists(List<String> list1, List<String> list2) {
        if (list1 == null || list2 == null || list1.size() != list2.size()) {
            return false;
        }
        for (int i = 0; i < list1.size(); i++) {
            if (!list1.get(i).equals(list2.get(i))) {
                return false;
            }
        }
        return true;
    }

    private JournaledFile makeVivoDefaultJournaledFile(int userId) {
        String base = new File(getVivoPolicyFileDirectory(userId), VivoUtils.VIVO_DEFAULT_POLICIES_XML).getAbsolutePath();
        VLog.v(VIVO_LOG_TAG, "Opening " + base);
        return new JournaledFile(new File(base), new File(base + ".tmp"));
    }

    private void saveVivoDefaultPolicy(int userHandle) {
        VLog.v(VIVO_LOG_TAG, "saveVivoDefaultPolicy userid = " + userHandle);
        JournaledFile journal = makeVivoDefaultJournaledFile(userHandle);
        FileOutputStream stream = null;
        long token = Binder.clearCallingIdentity();
        try {
            try {
                stream = new FileOutputStream(journal.chooseForWrite(), false);
                XmlSerializer fastXmlSerializer = new FastXmlSerializer();
                fastXmlSerializer.setOutput(stream, StandardCharsets.UTF_8.name());
                fastXmlSerializer.startDocument(null, true);
                fastXmlSerializer.startTag(null, "default-policies");
                int N = this.mDefaultPolicyMap.size();
                for (int i = 0; i < N; i++) {
                    ListStringPolicyItem policyItem = this.mDefaultPolicyMap.valueAt(i);
                    writeListToXml(fastXmlSerializer, policyItem.mPolicyName, policyItem.mPolicy);
                }
                fastXmlSerializer.endTag(null, "default-policies");
                fastXmlSerializer.endDocument();
                stream.flush();
                FileUtils.sync(stream);
                stream.close();
                journal.commit();
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        } catch (IOException e) {
            VLog.w(VIVO_LOG_TAG, "failed writing file", e);
            if (stream != null) {
                try {
                    stream.close();
                } catch (IOException e2) {
                }
            }
            journal.rollback();
        }
    }

    private void loadVivoDefaultPolicy(int userHandle) throws IOException {
        int type;
        JournaledFile journal = makeVivoDefaultJournaledFile(userHandle);
        FileInputStream stream = null;
        File file = journal.chooseForRead();
        try {
            try {
                try {
                    try {
                        FileInputStream stream2 = new FileInputStream(file);
                        XmlPullParser parser = Xml.newPullParser();
                        parser.setInput(stream2, StandardCharsets.UTF_8.name());
                        do {
                            type = parser.next();
                            if (type == 1) {
                                break;
                            }
                        } while (type != 2);
                        String tag = parser.getName();
                        if (!"default-policies".equals(tag)) {
                            throw new XmlPullParserException("Settings do not start with default-policies tag: found " + tag);
                        }
                        parser.next();
                        int outerDepth = parser.getDepth();
                        ArrayMap<String, Integer> policyMap = new ArrayMap<>();
                        policyMap.put("enterprise_app_disallowed_launch_list", 1502);
                        policyMap.put("enterprise_app_disabled_app_list", Integer.valueOf(VivoSplitScreenManagerService.VIVO_RESTRICTION_LIST_APP_DISABLED_APP));
                        policyMap.put("enterprise_app_permission_white_list", 1509);
                        policyMap.put("enterprise_telecom_permission_white_list", 1306);
                        while (true) {
                            int type2 = parser.next();
                            if (type2 == 1 || (type2 == 3 && parser.getDepth() <= outerDepth)) {
                                break;
                            }
                            if (type2 != 3 && type2 != 4) {
                                String tag2 = parser.getName();
                                if (policyMap.containsKey(tag2)) {
                                    ListStringPolicyItem policyItem = new ListStringPolicyItem(tag2, policyMap.get(tag2).intValue(), readListFromXml(parser));
                                    this.mDefaultPolicyMap.put(policyMap.get(tag2), policyItem);
                                }
                            }
                        }
                        stream2.close();
                    } catch (Throwable th) {
                        if (0 != 0) {
                            try {
                                stream.close();
                            } catch (IOException e) {
                            }
                        }
                        throw th;
                    }
                } catch (IOException | IndexOutOfBoundsException | NullPointerException | NumberFormatException | XmlPullParserException e2) {
                    VLog.w(VIVO_LOG_TAG, "failed parsing " + file, e2);
                    if (0 != 0) {
                        stream.close();
                    }
                }
            } catch (FileNotFoundException e3) {
                if (0 != 0) {
                    stream.close();
                }
            }
        } catch (IOException e4) {
        }
    }

    private void writeListToXml(XmlSerializer out, String tag, List<String> list) throws IllegalStateException, IOException, IllegalArgumentException {
        if (list == null || list.isEmpty()) {
            return;
        }
        out.startTag(null, tag);
        for (String name : list) {
            if (name != null) {
                out.startTag(null, "item");
                out.attribute(null, "value", name);
                out.endTag(null, "item");
            }
        }
        out.endTag(null, tag);
    }

    private List<String> readListFromXml(XmlPullParser parser) throws XmlPullParserException, IOException {
        String str;
        List<String> result = new ArrayList<>();
        int outerDepth = parser.getDepth();
        while (true) {
            int outerType = parser.next();
            if (outerType == 1 || (outerType == 3 && parser.getDepth() <= outerDepth)) {
                break;
            }
            if (outerType != 3 && outerType != 4) {
                String outerTag = parser.getName();
                if ("item".equals(outerTag) && (str = parser.getAttributeValue(null, "value")) != null) {
                    result.add(str);
                }
            }
        }
        return result;
    }

    private void restoreDefaultVGCPolicy(int userHandle) throws Throwable {
        try {
            int telecomPermissionWhiteListPolicy = getVivoVgcManager().getInt(DEFAULT_POLICY_MAP.get(418), -1);
            if (telecomPermissionWhiteListPolicy != -1) {
                setTelecomMaskPermissionBwlist(null, null, telecomPermissionWhiteListPolicy == 4, this.mDefaultPolicyUser);
            }
            List<Integer> listPolicyId = Arrays.asList(1306, 1502, Integer.valueOf(VivoSplitScreenManagerService.VIVO_RESTRICTION_LIST_APP_DISABLED_APP), 1509);
            Iterator<Integer> it = listPolicyId.iterator();
            while (it.hasNext()) {
                int listPolId = it.next().intValue();
                List<String> defaultList = getDefaultList(listPolId);
                if (userHandle == this.mDefaultPolicyUser && !defaultList.isEmpty()) {
                    setDefaultListStatus(listPolId, DEFAULT_POLICY_MAP.get(Integer.valueOf(listPolId)), defaultList);
                    sendChangedNotification(listPolId, this.mDefaultPolicyUser);
                }
            }
        } catch (Exception e) {
            VLog.e(VIVO_LOG_TAG, "restoreDefaultVGCPolicy failed: ", e);
        }
    }

    private void setDefaultTelecomMaskPermissionList(List<String> pkgs, int userHandle, boolean isAdd) throws Throwable {
        String str;
        int i;
        int i2 = userHandle;
        String str2 = VIVO_LOG_TAG;
        if (pkgs != null && !pkgs.isEmpty()) {
            try {
                final CompletableFuture<Boolean> result = new CompletableFuture<>();
                RemoteCallback mRemoteCallback = new RemoteCallback(new RemoteCallback.OnResultListener() { // from class: com.android.server.devicepolicy.VivoCustomDpmsImpl$$ExternalSyntheticLambda1
                    public final void onResult(Bundle bundle) {
                        result.complete(Boolean.valueOf(bundle != null));
                    }
                });
                for (String info : pkgs) {
                    if (isAdd) {
                        VLog.d(str2, "addDefaultTelecomMaskPermissionList pkg = " + info + " userHandle = " + i2);
                        updateMaskPermission(info, true, i2);
                        setPermissionGrantState(null, this.mContext.getPackageName(), info, "android.permission.READ_CALL_LOG", 1, mRemoteCallback);
                        str = str2;
                        i = i2;
                        try {
                            setPermissionGrantState(null, this.mContext.getPackageName(), info, "android.permission.READ_SMS", 1, mRemoteCallback);
                            setPermissionGrantState(null, this.mContext.getPackageName(), info, "android.permission.RECEIVE_SMS", 1, mRemoteCallback);
                            setPermissionGrantState(null, this.mContext.getPackageName(), info, "android.permission.READ_CONTACTS", 1, mRemoteCallback);
                        } catch (Exception e) {
                            e = e;
                            VLog.e(str, "clearDefaultTelecomMaskPermissionList failed: ", e);
                            return;
                        }
                    } else {
                        str = str2;
                        i = i2;
                        VLog.d(str, "clearDefaultTelecomMaskPermissionList pkg = " + info + " userHandle = " + i);
                        updateMaskPermission(info, false, i);
                        setPermissionGrantState(null, this.mContext.getPackageName(), info, "android.permission.READ_CALL_LOG", 2, mRemoteCallback);
                        setPermissionGrantState(null, this.mContext.getPackageName(), info, "android.permission.READ_SMS", 2, mRemoteCallback);
                        setPermissionGrantState(null, this.mContext.getPackageName(), info, "android.permission.RECEIVE_SMS", 2, mRemoteCallback);
                        setPermissionGrantState(null, this.mContext.getPackageName(), info, "android.permission.READ_CONTACTS", 2, mRemoteCallback);
                    }
                    i2 = i;
                    str2 = str;
                }
            } catch (Exception e2) {
                e = e2;
                str = str2;
            }
        }
    }

    private void setPowerSleepMode(int mode) {
        long callingId = Binder.clearCallingIdentity();
        try {
            Settings.System.putInt(this.mContext.getContentResolver(), POWER_SLEEP_MODE_ENABLED, mode);
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    private void setFlowSaveModeEnable(boolean enable) {
        long callingId = Binder.clearCallingIdentity();
        try {
            NetworkPolicyManager mPolicyManager = NetworkPolicyManager.from(this.mContext);
            mPolicyManager.setRestrictBackground(enable);
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }
}
