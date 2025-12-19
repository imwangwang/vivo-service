package com.vivo.services.touchscreen;

import android.app.ActivityManagerNative;
import android.app.IActivityManager;
import android.app.IVivoProcessObserver;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.Point;
import android.graphics.Rect;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.devicestate.DeviceState;
import android.hardware.devicestate.DeviceStateManager;
import android.hardware.display.DisplayManager;
import android.hardware.display.DisplayManagerInternal;
import android.hardware.display.VivoDisplayModule;
import android.hardware.display.VivoDisplayStateManager;
import android.hardware.fingerprint.FingerprintManager;
import android.hardware.fingerprint.FingerprintSensorPropertiesInternal;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Binder;
import android.os.FileObserver;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerExecutor;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Message;
import android.os.OnLastModeStatusListener;
import android.os.Parcel;
import android.os.PowerManager;
import android.os.PowerManagerInternal;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.provider.Settings;
import android.telephony.PhoneStateListener;
import android.telephony.TelephonyManager;
import android.util.DisplayMetrics;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import android.util.Log;
import android.util.Xml;
import android.view.Display;
import android.view.DisplayEventReceiver;
import android.view.DisplayInfo;
import android.view.MotionEvent;
import android.view.OrientationEventListener;
import android.view.SurfaceControl;
import android.view.WindowManager;
import android.view.WindowManagerPolicyConstants;
import com.android.server.LocalServices;
import com.android.server.biometrics.sensors.face.AonServiceController;
import com.android.server.display.color.colormanager.VivoColorManagerService;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.policy.VivoPolicyConstant;
import com.android.server.wm.VCD_FF_1;
import com.android.server.wm.VivoDragDropReport;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.android.server.wm.WindowManagerService;
import com.vivo.common.utils.VLog;
import com.vivo.fingerprint.FingerprintHelper;
import com.vivo.framework.configuration.ConfigurationManager;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.proxcali.GameSdkInfoListener;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.GameOptManager;
import com.vivo.services.rms.display.GlobalConfigs;
import com.vivo.services.rms.display.PhysicalDisplay;
import com.vivo.services.rms.display.PhysicalDisplayManager;
import com.vivo.services.touchscreen.touchvcd.VtsVcdInjector;
import com.vivo.services.touchscreen.touchvcd.VtsVcdLabel;
import com.vivo.services.vboost.VBoostConstants;
import com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorService;
import com.vivo.services.vpivot.utils.PivotConstant;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.ContentValuesList;
import vivo.app.configuration.RawFileContent;
import vivo.app.configuration.Switch;
import vivo.app.touchscreen.ITouchScreen;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class TouchScreenService extends ITouchScreen.Stub {
    static final String ACTION_CLOSE_CAMERA = "com.android.camera.ACTION_CLOSE_CAMERA";
    private static final String ACTION_CLOSE_IME_PAD = "com.vivo.ai.ime.pad.handwrite.close";
    static final String ACTION_FM_RECORDING_STATUS = "codeaurora.intent.action.FM";
    static final String ACTION_INPUT_METHOD_STATUS = "android.vivo.inputmethod.status";
    static final String ACTION_OPEN_CAMERA = "com.android.camera.ACTION_OPEN_CAMERA";
    private static final String ACTION_OPEN_IME_PAD = "com.vivo.ai.ime.pad.handwrite.open";
    static final String ACTION_VIRTUAL_KEY_STATUS = "com.intent.action.VIRTUAL_KEY";
    static final String ACTION_WHITELIST_CLOSE_CAMERA = "com.android.camera.WHITELIST_CLOSE";
    public static final String BBK_SCREEN_DISABLE_CARD_SLIDE_HEIGHT_AREA = "bbk_screen_disable_card_slide_height_area";
    public static final String BBK_SCREEN_DISABLE_CARD_SLIDE_SETTING = "bbk_screen_disable_card_slide_setting";
    static final int BBK_TP_GESTURE_COVER_MUTE = 65536;
    static final int BBK_TP_GESTURE_DCLICK_SWITCH = 256;
    static final int BBK_TP_GESTURE_FACE_SWITCH = 8192;
    static final int BBK_TP_GESTURE_FINGERPRINT_QUICK_SWITCH = 2048;
    static final int BBK_TP_GESTURE_FORCE_EN_DCLICK = 524288;
    static final int BBK_TP_GESTURE_LETTER_C_SWITCH = 64;
    static final int BBK_TP_GESTURE_LETTER_E_SWITCH = 32;
    static final int BBK_TP_GESTURE_LETTER_H_SWITCH = 32768;
    static final int BBK_TP_GESTURE_LETTER_M_SWITCH = 16;
    static final int BBK_TP_GESTURE_LETTER_O_SWITCH = 4;
    static final int BBK_TP_GESTURE_LETTER_V_SWITCH = 16384;
    static final int BBK_TP_GESTURE_LETTER_W_SWITCH = 8;
    static final int BBK_TP_GESTURE_PEN_NOTE = 1048576;
    static final int BBK_TP_GESTURE_PN_FINGER_SWITCH = 4096;
    static final int BBK_TP_GESTURE_SINGLETAP = 393216;
    static final int BBK_TP_GESTURE_SWIPE_DOWN_SWITCH = 128;
    static final int BBK_TP_GESTURE_SWIPE_LEFT_RIGHT_SWITCH = 1;
    static final int BBK_TP_GESTURE_SWIPE_UP_SWITCH = 2;
    static final int BBK_TP_GESTURE_WAKE_EMAIL = 512;
    static final int BBK_TP_GESTURE_WAKE_FACEBOOK = 1024;
    private static final int DISPALY_ID_BACK = 4096;
    private static final int DISPALY_ID_MAIN = 0;
    private static final int DOUBLE_ON_STATE = 100;
    private static final String EASY_SHARE_FORCE_BRIGHTNESS_OFF = "easy_share_force_brightness_off";
    private static final String FACE_KEYGUARD_ENABLED = "face_unlock_keyguard_enabled";
    private static final String FINGERPRINT_SINGLETAP = "udfp_show_dialog_screen_off";
    private static final String FINGERPRINT_UNLOCK_SWITCH = "finger_unlock_open";
    private static final String FINGERPRINT_VISIABLE = "fingerprint_touch_gesture";
    static final int FINGER_REPORT_LIMIT_MM = 15;
    private static final int FOLD_STATE = 0;
    static final int FUNC_TYPE_CHAR_GESTURE_WAKE_UP = 2;
    static final int FUNC_TYPE_PC_SHARE = 1;
    private static final int GAMEWATCH_INFO_BATTLE_STATE_STATE = 7;
    private static final String GAMEWATCH_INFO_GET_BATTLE_STATE_CMD = "4";
    private static final String GAMEWATCH_INFO_GET_LOG_SWITCH_CMD = "46";
    private static final String GAMEWATCH_INFO_GET_USER_ID_CMD = "47";
    public static final String GAME_BATTLE_STATE = "sdk_game_scene";
    public static final String GAME_HIGH_REPORT_RATE = "game_high_report_rate_on";
    public static final String GAME_MEMC_REQUEST_RATE = "game_memc_request_touch_rate";
    public static final String GAME_PACKNAME = "current_game_package";
    public static final String GAME_PARA_ADJUST = "vts_game_para_adjust";
    private static final String GAME_TOUCH_AREA_SETTING = "com.vivo.gamewatch.touch.game_touch_area";
    static final String HALL_LOCK_BROADCAST_ACTION = "com.android.service.hallobserver.lock";
    static final String HALL_UNLOCK_BROADCAST_ACTION = "com.android.service.hallobserver.unlock";
    public static final String HOLSTER_OPERATION_SWITCH = "vivo_holster_operation";
    public static final String INPUT_METHOD_STATE = "input_method_state";
    private static final String IN_MULTI_WINDOW = "in_multi_window";
    private static final String IQOO_PRODUCT_SERIALS = "IQOO";
    public static final String KEY_GAME_MODE = "is_game_mode";
    public static final String KEY_GAME_SPACE = "is_game_space";
    public static final String PEM_IN_SLEEPMODE = "pem_in_sleepmode";
    private static final String PROP_VALUE_PREFIX_UDFP = "udfp_";
    private static final float PROXIMITY_THRESHOLD = 5.0f;
    private static final String PUBG_SMALL_MAP = "pubgmhd_small_map";
    private static final int REAR_SELFIE_STATE = 101;
    public static final String SCREEN_CLOCK_REPORT_ABS_SWITCH = "aod_tp_report_switch";
    public static final String SCREEN_CLOCK_SWITCH = "aod_tp_support_switch";
    static final String SECOND_DISPLAY_UNIQUE_NAME = "secondary";
    private static final int SENSORTYPE_PRXOIMITYBACK = 66550;
    private static final int SENSORTYPE_PRXOIMITYFRONT = 66558;
    private static final int SENSOR_TYPE_EDGEREJECTION_DETECT = 66578;
    private static final int SENSOR_TYPE_HALL_SWITCH = 66586;
    public static final String SGAME_MAP_COORDINATE = "sgame_small_map";
    private static final int SMALL_DISPLAY_LOCK = 103;
    private static final int STAND = 105;
    private static final int STAY_REAR_SELFIE = 102;
    private static final int STAY_SMALL_DISPLAY_LOCK = 104;
    static final String SUPER_POWER_SAVE_BROADCAST_ACTION = "intent.action.super_power_save_send";
    private static final String TAG = "BBKTouchScreenServiceService";
    private static final int UN_FOLD_STATE = 1;
    private static final int VERTICAL = 106;
    public static final String VIRTUAL_GAMEKEY = "game_inputfilter_enabled";
    public static final String VIRTUAL_KEY = "virtual_button_switch";
    public static final String VIRTUAL_KEY_GESTURE = "virtual_button_gesture";
    public static final String VK_LONGPRESS = "virtual_can_long_press";
    static final String VTS_BBK_CORE_FIRMWARE_FILE_PATH = "/data/bbkcore/com_vivo_touchscreen_zip_fw.zip";
    static final int VTS_LANDSCAPE = 0;
    static final int VTS_LEFT_LANDSCAPE = 0;
    static final int VTS_NORMAL_PORTRAIT = 1;
    static final int VTS_RIGHT_LANDSCAPE = 2;
    private static final String etc_file = "/system/etc/app_list_for_test.txt";
    private static IActivityManager mIActivityManager = null;
    private static final String package_file = "/system/etc/high_rate_package_list.json";
    private static final String package_file_oversea = "/system/etc/high_rate_package_list_oversea.json";
    private static final String waterScenePackageFile = "/system/etc/water_scene_package_list.json";
    private static String[] waterScenePackageName;
    private boolean isHolsterSensorAlive;
    private Rect lastFingerPirntRect;
    private String lastGameWatchArea;
    private PowerManager last_service_pm;
    private AppInfoCollectController mAppTimeDataCollect;
    private BatteryManager mBatteryManager;
    private Context mContext;
    private DisplayManager mDisplayManager;
    private EdgeRejectionConfigure mEdgeRejectionConfigure;
    private Sensor mEdgeRejectionSensor;
    private boolean mFactorySwitch;
    private boolean mForceDisable;
    private AppInfoCollectController mGameContrlSettingsCollect;
    private AppInfoCollectController mGameGrearDataCollect;
    private HallSensorManager mHallSensorManager;
    private Handler mHandler;
    private HallSensorManager mKeyboardHallSensorManager;
    private DisplayMonitor mMainDisplayMonitor;
    private MultiTouchController mMultiTouchController;
    private OrientationEventListener mOrientationEventListener;
    private PhysicalDisplayManager mPhysicalDisplayManager;
    private Sensor mProximitySensor;
    private RadioBandSwitch mRadioBandSwitch;
    private RefreshRateListener mRefreshRateListener;
    private DisplayMonitor mSecondDisplayMonitor;
    private SensorManager mSensorManager;
    private SettingsObserver mSettingsObserver;
    private SideSimple mSideSimple;
    private boolean mSpsSwitch;
    private SwitchConfigurationParser mSwitchConfigParser;
    private touchScreenConfigInfo mTouchScreenConfigInfo;
    private String mTouchScreenDeviceType;
    private BroadcastReceiver mVivoBroadcastReceiver;
    private IntentFilter mVivoIntentFilter;
    private VtsTgpaLog mVtsTgpaLog;
    private PowerManager.WakeLock mWakeLock;
    private Handler mWriteHandler;
    private int oscTrimSupport;
    private String sdkUserKey;
    private static final boolean DBG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static int LastDrawingBoardFlag = 0;
    private static int mainScreenOnStateGlobal = 0;
    private static int secondScreenOnStateGlobal = 0;
    private static int lastSetWaterSceneFlag = 0;
    private static int mLastSetScreenLockedFlag = 0;
    private static String[] mDownLatencyGameName = null;
    private static boolean mreduceBufTxActDown = false;
    static final boolean EdgeRejectionConfigureSupport = SystemProperties.get("persist.vivo.support.edge_rejection_configure", "false").equals("true");
    static final boolean doubleScreenSupport = SystemProperties.get("ro.vivo.touch.support_double_screen", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    static final boolean needRegisterMainProx = SystemProperties.get("ro.vivo.touch.proxmity.main_screen", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    static final boolean needRegisterSecondProx = SystemProperties.get("ro.vivo.touch.proxmity.second_screen", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    static final String BBKProductName = SystemProperties.get("ro.vivo.product.model", "null");
    static final boolean OverseasFlag = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    static int needDelaySendProx = SystemProperties.getInt("ro.vivo.touch.proxmity.second_screen.delay", -1);
    static boolean PCshareTouchSupport = false;
    static boolean charGestureSupport = true;
    private static final String[] mDoubleScreenProjects = {"pd1820", "pd1821"};
    static boolean overseaVcodeReportFlag = false;
    private static int mTouchFoldstate = 1;
    static boolean mSensorIsAlive = false;
    private static int mLastServiceSwitch = 0;
    private static int mLastServicestate = 0;
    public static final String SCREEN_CLOCK_SINGLETAP_SWITCH = "aod_click_support_switch";
    public static final String PEN_GESTURE_NOTE_SWITCH = "vivo_pen_gesture_note_switch";
    static final String[] SystemGesturesSettings = {"bbk_screen_disable_change_music_setting", "bbk_screen_disable_to_unlock_setting", "bbk_screen_disable_wake_qq_setting", "bbk_screen_disable_wake_wechat_setting", "bbk_screen_disable_wake_music_setting", "bbk_screen_disable_wake_browser_setting", "bbk_screen_disable_wake_dial_setting", "bbk_quick_open_camera_setting", "bbk_smart_wakeup", "bbk_screen_disable_wake_email_setting", "bbk_screen_disable_wake_facebook_setting", "quick_launch_app_primary_switch", "finger_unlock_open", "faceunlock_screen_doze", "vivo_mood_picture_setting_enable", "vivo_scrawl_setting_enable", "bbk_cover_screen_mute_setting", "udfp_show_dialog_screen_off", SCREEN_CLOCK_SINGLETAP_SWITCH, PEN_GESTURE_NOTE_SWITCH};
    private static final Uri urlFingerUnlock = Settings.System.getUriFor("finger_unlock_open");
    private ProximitySensorMonitor mProximitySensorMonitorMain = null;
    private ProximitySensorMonitor mProximitySensorMonitorBack = null;
    private HallLockReceiver mHallLockReceiver = new HallLockReceiver();
    private CamereaReceiver mCamereaReceiver = new CamereaReceiver();
    private int mProximited = -1;
    private int mProximiteListenerRegistered = 0;
    private boolean mIsScreenOn = true;
    private int mGesturesSetting = 0;
    private int mGesturesSettingSave = 256;
    private int mUdgesturesSetting = 0;
    private int mTemplateValid = 0;
    private boolean mHasGesturesEnabled = false;
    private boolean mHallLockEnabled = false;
    private boolean isLcdBacklightCalled = false;
    private boolean isSupportUDFingerprint = false;
    private boolean setHighRateFromGameCube = false;
    private int isSupportMutiRate = 0;
    private boolean mFingerModeSupportHaveSet = false;
    private int mScreenclockSetting = 0;
    private String PACKAGE_NAME = null;
    private String PACKAGE_NAME_BACK = null;
    private int package_num = 0;
    private String currenPackageName = null;
    private int mLastCameraLandscape = 1;
    private int mLandscape = 1;
    private int mPhoneStateSettings = 0;
    private int mPhoneStateSettingsLast = 0;
    private boolean isForceEnableDoubleClick = false;
    public int mRealGestureSetings = 0;
    private boolean mTouchServiceIsFirstStart = true;
    private String[] mFirmwareVersion = new String[2];
    private String[] mLcmid = new String[2];
    private String mGameSetParams = "";
    private String VTS_BBKLOG_ACTION_CHANGE = VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED;
    private int app_name_fail_max = 0;
    String[] package_name = {PivotConstant.PKG_IQIYI, PivotConstant.PKG_QQ_LIVE, "com.ss.android.article.video", "com.youku.phone", "com.hunantv.imgo.activity", "com.babycloud.hanju"};
    String[] iqoo_game_list = {PivotConstant.PKG_KING_HONOR, GameSdkInfoListener.GAME_PUBG_PKG, "com.tencent.tmgp.cod", "com.tencent.tmgp.cf", "com.miHoYo.Yuanshen"};
    String[] normal_game_highest_list = {"2#com.tencent.tmgp.sgame", "2#com.tencent.tmgp.pubgmhd", "2#com.tencent.tmgp.cod", "2#com.tencent.tmgp.cf", "2#com.miHoYo.Yuanshen"};
    String[] normal_game_list = {PivotConstant.PKG_KING_HONOR, GameSdkInfoListener.GAME_PUBG_PKG};
    String[] oversea_game_list = {"com.dts.freefireth", "com.dts.freefiremax", "com.mobile.legends", "com.tencent.iglite", Vivo4DGameVibratorService.PUBG_PKG, "com.garena.game.kgth", "com.garena.game.codm", "com.activision.callofduty.shooter", "com.miHoYo.GenshinImpact"};
    String[] no_battle_state_list = {"com.miHoYo.Yuanshen"};
    String[] DrawingPackageName = {"com.vivo.penengine", "com.vivo.penkit", "com.android.notes"};
    String[] vinci_game_list = {"com.miHoYo.Yuanshen", GameSdkInfoListener.GAME_PUBG_PKG, PivotConstant.PKG_KING_HONOR};
    String[] sdk_game_list = {PivotConstant.PKG_KING_HONOR, "com.tencent.tmgp.sgamece"};
    List<String> game_package_list = new ArrayList();
    List<String> app_package_list_for_test = new ArrayList();
    private boolean isHighReportFromArry = false;
    private boolean isHighReportFromBox = false;
    private boolean hasGameBattleState = false;
    private boolean gameInFromBox = false;
    List<String> video_package_names = new ArrayList();
    List<String> custom_app_name_list = new ArrayList();
    Map<String, String> custom_app_cfg_map = new LinkedHashMap();
    private boolean mIsInEasyShareForceBrightnessOffState = false;
    public FWFileObserver mFwListener = null;
    private boolean mIsPhoneHeadStand = false;
    private final String VCD_TOUCH_MODULE_ID = VtsVcdLabel.Module_Vcode_Vts;
    private final String VCD_BATTERY_TEMP_ID = VtsVcdLabel.LabelVcodeSensorTestResult;
    private final String VCD_APP_NAME_FAIL_ID = VtsVcdLabel.LabelVcodeNgPannelEvent;
    private final Object mLock = new Object();
    private final Object mHallSensorLock = new Object();
    private final Object mSensorLock = new Object();
    private boolean inMultiWindow = false;
    private boolean inSmartWindow = false;
    private String lastGameTouchArea = "";
    private int setGameTouchAreaCount = 0;
    private int lastTrackPrediction = 0;
    private boolean sdkLogSwitch = false;
    private boolean sdkBattleState = false;
    private int lastTgpaLogStart = 0;
    String app_name_flag = "";
    String lcmNode = "sys/lcm/";
    SensorEventListener mEdgeRejectionSensorListner = new SensorEventListener() { // from class: com.vivo.services.touchscreen.TouchScreenService.1
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            VSlog.d(TouchScreenService.TAG, "recieve event = " + event.values[0]);
            int currentState = (int) event.values[0];
            if (currentState == 0) {
                TouchScreenService.this.mEdgeRejectionConfigure.mTimerHandler.removeCallbacks(TouchScreenService.this.mEdgeRejectionConfigure.mTimerRunnable);
                TouchScreenService.this.mEdgeRejectionConfigure.mTimerHandler.postDelayed(TouchScreenService.this.mEdgeRejectionConfigure.mTimerRunnable, 500L);
            } else if (TouchScreenService.this.mEdgeRejectionConfigure.lastState == 0 || TouchScreenService.this.mEdgeRejectionConfigure.flat_state) {
                TouchScreenService.this.mEdgeRejectionConfigure.mTimerHandler.removeCallbacks(TouchScreenService.this.mEdgeRejectionConfigure.mTimerRunnable);
                TouchScreenService.this.mEdgeRejectionConfigure.mTimerHandler.postDelayed(TouchScreenService.this.mEdgeRejectionConfigure.mTimerRunnable, 1500L);
                TouchScreenService.this.mEdgeRejectionConfigure.flat_state = false;
            }
            TouchScreenService.this.mEdgeRejectionConfigure.lastState = currentState;
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };
    private int mDropTimes = 0;
    private SensorEventListener mDropSensorListener = new SensorEventListener() { // from class: com.vivo.services.touchscreen.TouchScreenService.2
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent sensorEvent) {
            TouchScreenService.this.mDropTimes++;
            VSlog.i(TouchScreenService.TAG, "DROP!!!  " + TouchScreenService.this.mDropTimes);
            TouchScreenService.this.mMultiTouchController.setStateForAll(41, TouchScreenService.this.mDropTimes);
            if (TouchScreenService.this.mDropTimes == 255) {
                TouchScreenService.this.mDropTimes = 0;
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int i) {
        }
    };
    private final ContentObserver mSmartWakeObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.touchscreen.TouchScreenService.3
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            for (int i = 0; i < TouchScreenService.SystemGesturesSettings.length; i++) {
                if (Settings.System.getUriFor(TouchScreenService.SystemGesturesSettings[i]).equals(uri)) {
                    VSlog.d(TouchScreenService.TAG, "SmartWake settings " + TouchScreenService.SystemGesturesSettings[i] + " have changed");
                    TouchScreenService.this.TouchscreenSetGestureBitmap();
                }
            }
            if (Settings.Global.getUriFor(TouchScreenService.PEN_GESTURE_NOTE_SWITCH).equals(uri)) {
                VSlog.d(TouchScreenService.TAG, "SmartWake settings vivo_pen_gesture_note_switch have changed");
                TouchScreenService.this.TouchscreenSetGestureBitmap();
            }
        }
    };
    private final ContentObserver mGameModeObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.touchscreen.TouchScreenService.4
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) throws JSONException, IOException, NumberFormatException {
            if (Settings.System.getUriFor("is_game_mode").equals(uri)) {
                VSlog.d(TouchScreenService.TAG, "gameMode have changed");
                if (TouchScreenService.isInGameMode(TouchScreenService.this.mContext)) {
                    VSlog.d(TouchScreenService.TAG, "enter game mode");
                    TouchScreenService.this.gameInFromBox = true;
                    TouchScreenService.this.SetAppName("GAME_IN".getBytes());
                    EdgeRejectionConfigure edgeRejectionConfigure = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused2 = TouchScreenService.this.mEdgeRejectionConfigure;
                    edgeRejectionConfigure.setEdgeRejectionPara(0, 2, 1);
                    TouchScreenService.this.mMultiTouchController.setStateForAll(13, 1);
                } else {
                    VSlog.d(TouchScreenService.TAG, "out game mode");
                    TouchScreenService.this.gameInFromBox = false;
                    TouchScreenService.this.isHighReportFromArry = false;
                    TouchScreenService.this.set_high_rate_state_to_driver();
                    TouchScreenService.this.SetAppName("GAME_OUT".getBytes());
                    EdgeRejectionConfigure edgeRejectionConfigure2 = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused3 = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused4 = TouchScreenService.this.mEdgeRejectionConfigure;
                    edgeRejectionConfigure2.setEdgeRejectionPara(0, 2, 0);
                    TouchScreenService.this.mMultiTouchController.setStateForAll(13, 0);
                    if (TouchScreenService.this.mGameContrlSettingsCollect != null && TouchScreenService.this.mGameContrlSettingsCollect.getSetParams() == 333) {
                        TouchScreenService.this.GameParaDataCollect(TouchScreenService.this.mGameSetParams, "null");
                    }
                }
            }
            if (Settings.Global.getUriFor("is_game_space").equals(uri)) {
                VSlog.d(TouchScreenService.TAG, "gameSpace state have changed");
                if (TouchScreenService.isInGameSpace(TouchScreenService.this.mContext)) {
                    VSlog.d(TouchScreenService.TAG, "enter game space");
                    TouchScreenService.this.SetAppName("GAME_SPACE_IN".getBytes());
                } else {
                    VSlog.d(TouchScreenService.TAG, "out game space");
                    TouchScreenService.this.SetAppName("GAME_SPACE_OUT".getBytes());
                }
            }
            if (Settings.System.getUriFor(TouchScreenService.GAME_HIGH_REPORT_RATE).equals(uri)) {
                VSlog.d(TouchScreenService.TAG, "gamemode high report rate changed");
                if (TouchScreenService.isHighRateMode(TouchScreenService.this.mContext)) {
                    TouchScreenService.this.isHighReportFromBox = true;
                    VSlog.d(TouchScreenService.TAG, "enter game high report rate");
                } else {
                    VSlog.d(TouchScreenService.TAG, "exit game high report rate");
                    TouchScreenService.this.isHighReportFromBox = false;
                }
                TouchScreenService.this.set_high_rate_state_to_driver();
            }
            if (Settings.System.getUriFor(TouchScreenService.GAME_BATTLE_STATE).equals(uri)) {
                if (TouchScreenService.isBattleMode(TouchScreenService.this.mContext)) {
                    VSlog.d(TouchScreenService.TAG, "GAME_BATTLE_STATE 1");
                    TouchScreenService.this.mMultiTouchController.setStateForAll(29, 1);
                } else {
                    VSlog.d(TouchScreenService.TAG, "GAME_BATTLE_STATE 0");
                    TouchScreenService.this.mMultiTouchController.setStateForAll(29, 0);
                }
            }
            if (Settings.System.getUriFor(TouchScreenService.GAME_PARA_ADJUST).equals(uri)) {
                VSlog.i(TouchScreenService.TAG, "receive GAME_PARA_ADJUST state");
                TouchScreenService.this.setGameParaToDriver(TouchScreenService.this.mContext);
            }
            if (Settings.System.getUriFor("current_game_package").equals(uri)) {
                VSlog.d(TouchScreenService.TAG, "GAME_PACKNAME state have changed");
                String curGamePackageName = Settings.System.getString(TouchScreenService.this.mContext.getContentResolver(), "current_game_package");
                if (curGamePackageName != null) {
                    VSlog.d(TouchScreenService.TAG, "curGamePackageName:" + curGamePackageName);
                    TouchScreenService.this.get_special_game_app_flag(curGamePackageName);
                }
            }
            if (Settings.Global.getUriFor(TouchScreenService.SGAME_MAP_COORDINATE).equals(uri)) {
                VSlog.d(TouchScreenService.TAG, "SGAME_MAP_COORDINATE have changed");
                String coor = Settings.Global.getString(TouchScreenService.this.mContext.getContentResolver(), TouchScreenService.SGAME_MAP_COORDINATE);
                StringBuffer sb = new StringBuffer();
                sb.append("sgame_small_map:");
                sb.append(coor);
                if (TouchScreenService.DBG) {
                    VSlog.i(TouchScreenService.TAG, sb.toString());
                }
                TouchScreenService.this.SetAppName(sb.toString().getBytes());
            }
            if (Settings.Global.getUriFor(TouchScreenService.GAME_MEMC_REQUEST_RATE).equals(uri)) {
                VSlog.d(TouchScreenService.TAG, "GAME MEMC have changed");
                String coor2 = Settings.Global.getString(TouchScreenService.this.mContext.getContentResolver(), TouchScreenService.GAME_MEMC_REQUEST_RATE);
                StringBuffer sb2 = new StringBuffer();
                sb2.append("game_memc_request_touch_rate:");
                sb2.append(coor2);
                if (TouchScreenService.DBG) {
                    VSlog.i(TouchScreenService.TAG, sb2.toString());
                }
                TouchScreenService.this.SetAppName(sb2.toString().getBytes());
            }
            if (Settings.System.getUriFor(TouchScreenService.IN_MULTI_WINDOW).equals(uri)) {
                TouchScreenService.this.inMultiWindow = Settings.System.getInt(TouchScreenService.this.mContext.getContentResolver(), TouchScreenService.IN_MULTI_WINDOW, 0) == 1;
                VSlog.i(TouchScreenService.TAG, "IN_MULTI_WINDOW state change:" + TouchScreenService.this.inMultiWindow);
                if (TouchScreenService.this.setGameTouchAreaCount == 1) {
                    if (!TouchScreenService.this.inMultiWindow) {
                        TouchScreenService.this.mMultiTouchController.setStateForAll(42, 1);
                    } else {
                        TouchScreenService.this.mMultiTouchController.setStateForAll(42, 0);
                    }
                }
            }
            if (Settings.System.getUriFor(TouchScreenService.GAME_TOUCH_AREA_SETTING).equals(uri)) {
                String area = Settings.System.getString(TouchScreenService.this.mContext.getContentResolver(), TouchScreenService.GAME_TOUCH_AREA_SETTING);
                VSlog.i(TouchScreenService.TAG, "GAME_TOUCH_AREA_SETTING have changed:" + area);
                TouchScreenService.this.gameTouchAreaSetToDriver(area);
            }
            if (Settings.Global.getUriFor(TouchScreenService.PUBG_SMALL_MAP).equals(uri)) {
                String area2 = Settings.Global.getString(TouchScreenService.this.mContext.getContentResolver(), TouchScreenService.PUBG_SMALL_MAP);
                VSlog.i(TouchScreenService.TAG, "PUBG_SMALL_MAP have changed:" + area2);
                TouchScreenService.this.parseGameWatchAreaToJson(area2);
            }
        }
    };
    private final ContentObserver mPenLinkObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.touchscreen.TouchScreenService.5
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (Settings.Global.getUriFor("stylus_connect_state").equals(uri)) {
                TouchScreenService.this.setPenLinkState();
            }
        }
    };
    private final ContentObserver mSleepModeObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.touchscreen.TouchScreenService.6
        int mode = 0;

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (Settings.System.getUriFor(TouchScreenService.PEM_IN_SLEEPMODE).equals(uri)) {
                this.mode = Settings.System.getIntForUser(TouchScreenService.this.mContext.getContentResolver(), TouchScreenService.PEM_IN_SLEEPMODE, 0, -2);
                TouchScreenService.this.mMultiTouchController.setStateForAll(39, this.mode);
            }
        }
    };
    private final ContentObserver mHolsterOperationObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.touchscreen.TouchScreenService.7
        int enable = 0;

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            this.enable = Settings.Global.getInt(TouchScreenService.this.mContext.getContentResolver(), TouchScreenService.HOLSTER_OPERATION_SWITCH, 0);
            VSlog.i(TouchScreenService.TAG, "holster operation switch enable: " + this.enable + " isHolsterSensorAlive: " + TouchScreenService.this.isHolsterSensorAlive);
            synchronized (TouchScreenService.this.mHallSensorLock) {
                if (this.enable == 1 && !TouchScreenService.this.isHolsterSensorAlive) {
                    TouchScreenService.this.mHallSensorManager.registerHallSensor(TouchScreenService.SENSOR_TYPE_HALL_SWITCH, true);
                    TouchScreenService.this.isHolsterSensorAlive = true;
                } else if (this.enable == 0 && TouchScreenService.this.isHolsterSensorAlive) {
                    TouchScreenService.this.mHallSensorManager.unRegisterHallSensor(TouchScreenService.SENSOR_TYPE_HALL_SWITCH, true);
                    TouchScreenService.this.isHolsterSensorAlive = false;
                }
            }
        }
    };
    private final ContentObserver mCardSlideObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.touchscreen.TouchScreenService.8
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (Settings.Secure.getUriFor(TouchScreenService.BBK_SCREEN_DISABLE_CARD_SLIDE_SETTING).equals(uri)) {
                TouchScreenService.this.TouchscreenSetGestureBitmap();
            }
        }
    };
    private final ContentObserver mCardSlideHeightAreaObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.touchscreen.TouchScreenService.9
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (Settings.Secure.getUriFor(TouchScreenService.BBK_SCREEN_DISABLE_CARD_SLIDE_HEIGHT_AREA).equals(uri)) {
                TouchScreenService.this.setCardSlideHeightAreaToDriver();
            }
        }
    };
    private final ContentObserver mScreenClockSupportObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.touchscreen.TouchScreenService.10
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (Settings.System.getUriFor(TouchScreenService.SCREEN_CLOCK_SWITCH).equals(uri)) {
                int enable = Settings.System.getIntForUser(TouchScreenService.this.mContext.getContentResolver(), TouchScreenService.SCREEN_CLOCK_SWITCH, 0, -2);
                TouchScreenService.this.mMultiTouchController.setStateForAll(19, enable);
                if (1 == enable) {
                    TouchScreenService.this.mScreenclockSetting = 1;
                    TouchScreenService.this.SetAppName("SCREEN_CLOCK_SWITCH_ON".getBytes());
                } else {
                    TouchScreenService.this.mScreenclockSetting = 0;
                    TouchScreenService.this.SetAppName("SCREEN_CLOCK_SWITCH_OFF".getBytes());
                }
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "System Screen clock switch is " + enable);
                }
            }
        }
    };
    private final ContentObserver mScreenClockReportObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.touchscreen.TouchScreenService.11
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (Settings.System.getUriFor(TouchScreenService.SCREEN_CLOCK_REPORT_ABS_SWITCH).equals(uri)) {
                int enable = Settings.System.getIntForUser(TouchScreenService.this.mContext.getContentResolver(), TouchScreenService.SCREEN_CLOCK_REPORT_ABS_SWITCH, 0, -2);
                TouchScreenService.this.mMultiTouchController.setStateForAll(20, enable);
                if (1 == enable) {
                    TouchScreenService.this.mScreenclockSetting = 1;
                    TouchScreenService.this.SetAppName("SCREEN_CLOCK_REPORT_SWITCH_ON".getBytes());
                } else {
                    TouchScreenService.this.mScreenclockSetting = 0;
                    TouchScreenService.this.SetAppName("SCREEN_CLOCK_REPORT_SWITCH_OFF".getBytes());
                }
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "System Screen report abs switch is " + enable);
                }
            }
        }
    };
    private final ContentObserver mVirtualKeyObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.touchscreen.TouchScreenService.12
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (Settings.System.getUriFor(TouchScreenService.VIRTUAL_KEY_GESTURE).equals(uri)) {
                int enable = Settings.System.getIntForUser(TouchScreenService.this.mContext.getContentResolver(), TouchScreenService.VIRTUAL_KEY_GESTURE, 0, -2);
                TouchScreenService.this.mMultiTouchController.setState(TouchScreenService.this.mMainDisplayMonitor.getDisplayId(), 14, enable);
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "System Virtual key is " + enable);
                }
                if (enable == 1) {
                    TouchScreenService.this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(TouchScreenService.VK_LONGPRESS), false, TouchScreenService.this.mVkLongpressObserver, -1);
                    TouchScreenService.this.mMultiTouchController.setState(TouchScreenService.this.mMainDisplayMonitor.getDisplayId(), 15, Settings.System.getIntForUser(TouchScreenService.this.mContext.getContentResolver(), TouchScreenService.VK_LONGPRESS, 0, -2));
                    if (TouchScreenService.DBG) {
                        VSlog.d(TouchScreenService.TAG, "System Virtual key longpress is " + enable);
                        return;
                    }
                    return;
                }
                TouchScreenService.this.mContext.getContentResolver().unregisterContentObserver(TouchScreenService.this.mVkLongpressObserver);
                TouchScreenService.this.mMultiTouchController.setState(TouchScreenService.this.mMainDisplayMonitor.getDisplayId(), 15, 0);
            }
        }
    };
    private final ContentObserver mVkLongpressObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.touchscreen.TouchScreenService.13
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (Settings.System.getUriFor(TouchScreenService.VK_LONGPRESS).equals(uri)) {
                int enable = Settings.System.getIntForUser(TouchScreenService.this.mContext.getContentResolver(), TouchScreenService.VK_LONGPRESS, 0, -2);
                TouchScreenService.this.mMultiTouchController.setState(TouchScreenService.this.mMainDisplayMonitor.getDisplayId(), 15, enable);
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "System Virtual key longpress is " + enable);
                }
            }
        }
    };
    private final ContentObserver mVirtualGameKeyObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.touchscreen.TouchScreenService.14
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (Settings.System.getUriFor(TouchScreenService.VIRTUAL_GAMEKEY).equals(uri)) {
                int enable = Settings.System.getIntForUser(TouchScreenService.this.mContext.getContentResolver(), TouchScreenService.VIRTUAL_GAMEKEY, 0, -2);
                TouchScreenService.this.mMultiTouchController.setState(TouchScreenService.this.mMainDisplayMonitor.getDisplayId(), 23, enable);
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "System Virtual Gamekey is " + enable);
                }
            }
        }
    };
    private final ContentObserver mInputMethodObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.touchscreen.TouchScreenService.15
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (Settings.System.getUriFor(TouchScreenService.INPUT_METHOD_STATE).equals(uri)) {
                int enable = Settings.System.getInt(TouchScreenService.this.mContext.getContentResolver(), TouchScreenService.INPUT_METHOD_STATE, 0);
                TouchScreenService.this.mMultiTouchController.setStateForAll(25, enable);
                EdgeRejectionConfigure edgeRejectionConfigure = TouchScreenService.this.mEdgeRejectionConfigure;
                EdgeRejectionConfigure unused = TouchScreenService.this.mEdgeRejectionConfigure;
                EdgeRejectionConfigure unused2 = TouchScreenService.this.mEdgeRejectionConfigure;
                edgeRejectionConfigure.setEdgeRejectionPara(0, 4, enable);
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "System input method is " + enable);
                }
            }
        }
    };
    PhoneStateListener mPhoneStateListener = new PhoneStateListener() { // from class: com.vivo.services.touchscreen.TouchScreenService.16
        @Override // android.telephony.PhoneStateListener
        public void onCallStateChanged(int state, String incomingNumber) {
            if (TouchScreenService.DBG) {
                VSlog.d(TouchScreenService.TAG, "onCallStateChanged state is" + state);
            }
            switch (state) {
                case 0:
                    TouchScreenService.this.SetAppName("VivoPhoneState:0".getBytes());
                    TouchScreenService.this.mMultiTouchController.setStateForAll(9, 0);
                    TouchScreenService.this.mMultiTouchController.setStateForAll(17, 0);
                    break;
                case 1:
                    TouchScreenService.this.SetAppName("VivoPhoneState:1".getBytes());
                    TouchScreenService.this.mMultiTouchController.setStateForAll(9, 1);
                    break;
                case 2:
                    TouchScreenService.this.SetAppName("VivoPhoneState:2".getBytes());
                    TouchScreenService.this.mMultiTouchController.setStateForAll(17, 1);
                    break;
            }
        }
    };
    public int lastBatteryTemp = 0;
    public int maxBatteryTemp = 0;
    public int minBatteryTemp = 0;
    public boolean tempInit = false;
    private boolean wzrySwitch = false;
    private final String vivoTsUpdateAction = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_VTSG";
    private final String vivoTsUri = "content://com.vivo.daemonservice.unifiedconfigprovider/configs";
    private IVivoProcessObserver mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.vivo.services.touchscreen.TouchScreenService.21
        public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            try {
                if (foregroundActivities) {
                    TouchScreenService.this.PACKAGE_NAME = packageName;
                    TouchScreenService.this.package_num++;
                } else {
                    TouchScreenService.this.PACKAGE_NAME_BACK = packageName;
                    TouchScreenService.this.package_num++;
                }
                if (TouchScreenService.this.package_num >= 2 && TouchScreenService.this.PACKAGE_NAME != TouchScreenService.this.PACKAGE_NAME_BACK) {
                    TouchScreenService.this.package_num = 0;
                    TouchScreenService.this.drawingBoardFlag(TouchScreenService.this.PACKAGE_NAME);
                    TouchScreenService.this.setWaterModeFlag(TouchScreenService.this.PACKAGE_NAME);
                    if (TouchScreenService.mLastSetScreenLockedFlag == 1 && !TouchScreenService.this.isScreenLocked(TouchScreenService.this.mContext)) {
                        TouchScreenService.this.mMultiTouchController.setStateForAll(45, 0);
                        TouchScreenService.mLastSetScreenLockedFlag = 0;
                    }
                    VSlog.d(TouchScreenService.TAG, "background: " + TouchScreenService.this.PACKAGE_NAME_BACK + "foreground: " + TouchScreenService.this.PACKAGE_NAME);
                    TouchScreenService.this.get_special_game_app_flag(TouchScreenService.this.PACKAGE_NAME);
                    TouchScreenService.this.isDownLatencyGame(TouchScreenService.this.PACKAGE_NAME);
                    if (TouchScreenService.this.mAppTimeDataCollect != null) {
                        TouchScreenService.this.mAppTimeDataCollect.updateAppParmas(TouchScreenService.this.PACKAGE_NAME, 0);
                        if (TouchScreenService.mainScreenOnStateGlobal == 1) {
                            TouchScreenService.this.mAppTimeDataCollect.triggerUpdate(0, 0, false, 3);
                        }
                        if (TouchScreenService.secondScreenOnStateGlobal == 1 && TouchScreenService.doubleScreenSupport) {
                            TouchScreenService.this.mAppTimeDataCollect.triggerUpdate(4096, 0, false, 3);
                        }
                    }
                    int i = 0;
                    while (i < TouchScreenService.this.custom_app_name_list.size()) {
                        if (!TouchScreenService.this.custom_app_name_list.get(i).equals(TouchScreenService.this.PACKAGE_NAME)) {
                            i++;
                        } else {
                            TouchScreenService.this.currenPackageName = TouchScreenService.this.PACKAGE_NAME;
                            VSlog.d(TouchScreenService.TAG, "find special app mode match package : " + TouchScreenService.this.currenPackageName);
                            EdgeRejectionConfigure edgeRejectionConfigure = TouchScreenService.this.mEdgeRejectionConfigure;
                            EdgeRejectionConfigure unused = TouchScreenService.this.mEdgeRejectionConfigure;
                            EdgeRejectionConfigure unused2 = TouchScreenService.this.mEdgeRejectionConfigure;
                            edgeRejectionConfigure.setEdgeRejectionPara(0, 5, 1);
                            return;
                        }
                    }
                    if (i == TouchScreenService.this.custom_app_name_list.size()) {
                        EdgeRejectionConfigure edgeRejectionConfigure2 = TouchScreenService.this.mEdgeRejectionConfigure;
                        EdgeRejectionConfigure unused3 = TouchScreenService.this.mEdgeRejectionConfigure;
                        EdgeRejectionConfigure unused4 = TouchScreenService.this.mEdgeRejectionConfigure;
                        edgeRejectionConfigure2.setEdgeRejectionPara(0, 5, 0);
                    }
                    int i2 = 0;
                    while (i2 < TouchScreenService.this.video_package_names.size()) {
                        if (TouchScreenService.this.video_package_names.get(i2).equals(TouchScreenService.this.PACKAGE_NAME)) {
                            VSlog.d(TouchScreenService.TAG, "find video mode match package : " + TouchScreenService.this.PACKAGE_NAME);
                            EdgeRejectionConfigure edgeRejectionConfigure3 = TouchScreenService.this.mEdgeRejectionConfigure;
                            EdgeRejectionConfigure unused5 = TouchScreenService.this.mEdgeRejectionConfigure;
                            EdgeRejectionConfigure unused6 = TouchScreenService.this.mEdgeRejectionConfigure;
                            edgeRejectionConfigure3.setEdgeRejectionPara(0, 3, 1);
                            return;
                        }
                        i2++;
                    }
                    if (i2 == TouchScreenService.this.video_package_names.size()) {
                        EdgeRejectionConfigure edgeRejectionConfigure4 = TouchScreenService.this.mEdgeRejectionConfigure;
                        EdgeRejectionConfigure unused7 = TouchScreenService.this.mEdgeRejectionConfigure;
                        EdgeRejectionConfigure unused8 = TouchScreenService.this.mEdgeRejectionConfigure;
                        edgeRejectionConfigure4.setEdgeRejectionPara(0, 3, 0);
                    }
                }
            } catch (Exception e) {
                VSlog.d(TouchScreenService.TAG, "Failed in TouchscreenSetAppCode");
            }
        }

        public void onProcessStateChanged(int pid, int uid, int importance) {
        }

        public void onProcessDied(int pid, int uid, String packageName, String processName) {
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
        }

        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
        }
    };
    private final ContentObserver mEasyShareForceBrightnessOffStateObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.touchscreen.TouchScreenService.22
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            super.onChange(selfChange);
            TouchScreenService.this.mIsInEasyShareForceBrightnessOffState = Settings.System.getInt(TouchScreenService.this.mContext.getContentResolver(), TouchScreenService.EASY_SHARE_FORCE_BRIGHTNESS_OFF, 0) == 1;
            if (TouchScreenService.DBG) {
                VSlog.d(TouchScreenService.TAG, "easy share force brightness off state is " + TouchScreenService.this.mIsInEasyShareForceBrightnessOffState);
            }
        }
    };
    private final Runnable rewatchRunnable = new Runnable() { // from class: com.vivo.services.touchscreen.TouchScreenService.23
        @Override // java.lang.Runnable
        public void run() {
            TouchScreenService.this.startFWfileObserverWorking();
        }
    };
    private final Runnable reloadRunnable = new Runnable() { // from class: com.vivo.services.touchscreen.TouchScreenService.24
        @Override // java.lang.Runnable
        public void run() {
            VSlog.i(TouchScreenService.TAG, "set prop sys.touch_firmware_zip 1");
            SystemProperties.set("sys.touch_firmware_zip", "1");
            if (SystemProperties.get("sys.touch_firmware_zip", "0").equalsIgnoreCase("0")) {
                VSlog.i(TouchScreenService.TAG, "re set prop sys.touch_firmware_zip 1");
                SystemProperties.set("sys.touch_firmware_zip", "1");
            }
        }
    };
    private final ContentObserver mFaceDetecSwitchObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.touchscreen.TouchScreenService.25
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) throws NumberFormatException {
            if (Settings.Secure.getUriFor("face_unlock_keyguard_enabled").equals(uri)) {
                TouchScreenService.this.updateFaceEnableSwitch();
            }
        }
    };
    private boolean needDropWakeupByConfig = false;
    private boolean hasReceivedConfig = false;

    public void cancelSensorTimer() {
        synchronized (this.mSensorLock) {
            this.mHandler.removeCallbacks(this.mProximitySensorMonitorBack.returnMproxDelayTimerRunnable());
            if (this.mWakeLock.isHeld()) {
                this.mWakeLock.release();
            }
            VSlog.i(TAG, "cancel timer");
            mSensorIsAlive = false;
        }
    }

    public void resumeSensorTimer() {
        synchronized (this.mSensorLock) {
            this.mHandler.postDelayed(this.mProximitySensorMonitorBack.returnMproxDelayTimerRunnable(), needDelaySendProx * 1000);
            VSlog.i(TAG, "start timer delay " + needDelaySendProx + "s");
            this.mWakeLock.acquire(needDelaySendProx * 1000);
            mSensorIsAlive = true;
        }
    }

    public void touchScreenSetFingerprint(boolean isSupport, int fingerUnlock) {
        this.isSupportUDFingerprint = isSupport;
        VSlog.d(TAG, " set isSupportUDFingerprint:" + isSupport + " fingerUnlock:" + fingerUnlock);
        if (this.isSupportUDFingerprint) {
            TouchscreenSetGestureBitmap();
            if (isDoubleScreenProject() || doubleScreenSupport) {
                this.mMultiTouchController.setStateForAll(11, fingerUnlock);
            } else {
                this.mMultiTouchController.setState(0, 11, fingerUnlock);
            }
        }
    }

    public void touchScreenEnterLeatherCoverMode(String PackageName, int enterMode) {
        VSlog.i(TAG, PackageName + " enter leather cover mode:" + enterMode);
        this.mMultiTouchController.setState(4096, 32, enterMode);
    }

    public int touchScreenSupportHighRateMode() throws ExecutionException, InterruptedException, TimeoutException, NumberFormatException {
        String str1 = TouchScreenHalInterface.touchScreenGetDevicesInfo(0, "vts-high-rate-support");
        VSlog.i(TAG, "vts-high-rate-support: " + str1);
        int result = 0;
        try {
            result = Integer.parseInt(str1);
        } catch (NumberFormatException e) {
            VSlog.e(TAG, "get vts-high-rate-support err");
        }
        if (result == 1) {
            boolean SERIES_Y = SystemProperties.get("ro.vivo.product.series", "").equals("Y");
            if (SERIES_Y) {
                VSlog.i(TAG, "SERIES = Y");
                result = 0;
            }
        }
        VSlog.i(TAG, "str1 =  " + result);
        this.isSupportMutiRate = result;
        return result;
    }

    public int touchScreenSupportOscTrim() throws ExecutionException, InterruptedException, TimeoutException, NumberFormatException {
        String str1 = TouchScreenHalInterface.touchScreenGetDevicesInfo(0, "vts-osc-trim-support");
        VSlog.i(TAG, "vts-osc-trim-support: " + str1);
        try {
            int result = Integer.parseInt(str1);
            return result;
        } catch (NumberFormatException e) {
            VSlog.e(TAG, "get vts-osc-trim-support err");
            return 0;
        }
    }

    private void writeSysLcmNode(String node, String value) throws IOException {
        StringBuilder sb;
        String nodeInfo = this.lcmNode + node;
        VLog.i(TAG, String.format("write node:%s, value:%s", nodeInfo, value));
        BufferedWriter bufWriter = null;
        try {
            try {
                bufWriter = new BufferedWriter(new FileWriter(nodeInfo));
                bufWriter.write(value);
                bufWriter.flush();
                try {
                    bufWriter.close();
                } catch (IOException e) {
                    e1 = e;
                    sb = new StringBuilder();
                    VLog.e(TAG, sb.append("writeSysLcmNode fail: ").append(e1.getMessage()).toString());
                }
            } catch (Throwable th) {
                if (bufWriter != null) {
                    try {
                        bufWriter.close();
                    } catch (IOException e1) {
                        VLog.e(TAG, "writeSysLcmNode fail: " + e1.getMessage());
                    }
                }
                throw th;
            }
        } catch (IOException e2) {
            VLog.e(TAG, "writeSysLcmNode fail " + e2.getMessage());
            if (bufWriter != null) {
                try {
                    bufWriter.close();
                } catch (IOException e3) {
                    e1 = e3;
                    sb = new StringBuilder();
                    VLog.e(TAG, sb.append("writeSysLcmNode fail: ").append(e1.getMessage()).toString());
                }
            }
        }
    }

    public void touchScreenEnterHighRate(int enterHighRate) throws IOException {
        VSlog.i(TAG, "touchScreenEnterHighRate: " + enterHighRate);
        String pkg = Settings.Secure.getString(this.mContext.getContentResolver(), "current_game_package");
        if (this.mGameGrearDataCollect != null) {
            this.mGameGrearDataCollect.updateAppParmas(pkg, enterHighRate);
            if (mainScreenOnStateGlobal == 1) {
                this.mGameGrearDataCollect.triggerUpdate(0, enterHighRate, false, 2);
            }
            if (secondScreenOnStateGlobal == 1 && doubleScreenSupport) {
                this.mGameGrearDataCollect.triggerUpdate(4096, enterHighRate, false, 2);
            }
        }
        this.setHighRateFromGameCube = true;
        if (enterHighRate != 0 && CheckGameHighState()) {
            if (this.oscTrimSupport == 1) {
                writeSysLcmNode("panel_info", "osc_trim=1");
            }
            this.mMultiTouchController.setStateForAll(28, enterHighRate);
            this.mMultiTouchController.setStateForAll(29, 1);
            return;
        }
        this.mMultiTouchController.setStateForAll(28, 0);
        this.mMultiTouchController.setStateForAll(29, 0);
        if (this.oscTrimSupport == 1) {
            writeSysLcmNode("panel_info", "osc_trim=0");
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
    /* JADX WARN: Not initialized variable reg: 16, insn: 0x00d5: MOVE (r3 I:??[OBJECT, ARRAY]) = (r16 I:??[OBJECT, ARRAY] A[D('obj' org.json.JSONObject)]), block:B:32:0x00d5 */
    /* JADX WARN: Not initialized variable reg: 16, insn: 0x00da: MOVE (r3 I:??[OBJECT, ARRAY]) = (r16 I:??[OBJECT, ARRAY] A[D('obj' org.json.JSONObject)]), block:B:34:0x00da */
    /* JADX WARN: Not initialized variable reg: 16, insn: 0x00df: MOVE (r3 I:??[OBJECT, ARRAY]) = (r16 I:??[OBJECT, ARRAY] A[D('obj' org.json.JSONObject)]), block:B:36:0x00df */
    public java.lang.String touchScreenGetHigtRateList() throws org.json.JSONException, java.io.IOException {
        /*
            Method dump skipped, instructions count: 406
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.touchscreen.TouchScreenService.touchScreenGetHigtRateList():java.lang.String");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isDoubleScreenProject() {
        String model = SystemProperties.get(LcmProperty.VIVO_PRODUCT_MODEL_BBK, "unkown").toLowerCase();
        if (mDoubleScreenProjects.length > 0) {
            for (int i = 0; i < mDoubleScreenProjects.length; i++) {
                if (model.startsWith(mDoubleScreenProjects[i])) {
                    return true;
                }
            }
            return false;
        }
        return false;
    }

    private final class HallSensorManager {
        private static final int HALL_SWITCH_CLOSE = 0;
        private static final int HALL_SWITCH_OPEN = 1;
        private int mCmdType;
        private SensorEventListener mHallSensorListener;
        private boolean mHasRegister;
        private boolean mIsHallSwitchClose;

        private HallSensorManager() {
            this.mHasRegister = false;
            this.mIsHallSwitchClose = false;
            this.mHallSensorListener = new SensorEventListener() { // from class: com.vivo.services.touchscreen.TouchScreenService.HallSensorManager.1
                @Override // android.hardware.SensorEventListener
                public void onSensorChanged(SensorEvent sensorEvent) {
                    float[] sensorValues = sensorEvent.values;
                    int sensorState = (int) sensorValues[0];
                    VSlog.i(TouchScreenService.TAG, "hall sensor value: " + sensorState);
                    HallSensorManager.this.mIsHallSwitchClose = sensorState == 0;
                    if (!HallSensorManager.this.mIsHallSwitchClose) {
                        TouchScreenService.this.mMultiTouchController.setStateForAll(HallSensorManager.this.mCmdType, 0);
                    } else {
                        TouchScreenService.this.mMultiTouchController.setStateForAll(HallSensorManager.this.mCmdType, 2);
                    }
                }

                @Override // android.hardware.SensorEventListener
                public void onAccuracyChanged(Sensor sensor, int i) {
                }
            };
        }

        public void registerHallSensor(int mSensorType, boolean needCheckDoubleScreen) {
            if (!TouchScreenService.doubleScreenSupport && needCheckDoubleScreen) {
                return;
            }
            if (!this.mHasRegister) {
                VSlog.i(TouchScreenService.TAG, "registerHallSensor ++ sensortype = " + mSensorType);
                TouchScreenService.this.mSensorManager.registerListener(this.mHallSensorListener, TouchScreenService.this.mSensorManager.getDefaultSensor(mSensorType, true), 0);
                this.mHasRegister = true;
            } else {
                VSlog.i(TouchScreenService.TAG, "already registerHallSensor");
            }
            if (mSensorType == TouchScreenService.SENSOR_TYPE_HALL_SWITCH) {
                this.mCmdType = 32;
            }
            if (mSensorType == 66581) {
                this.mCmdType = 37;
            }
        }

        public void unRegisterHallSensor(int mSensorType, boolean needCheckDoubleScreen) {
            if (!TouchScreenService.doubleScreenSupport && needCheckDoubleScreen) {
                return;
            }
            if (this.mHasRegister) {
                VSlog.i(TouchScreenService.TAG, "unRegisterHallSensor --");
                this.mHasRegister = false;
                TouchScreenService.this.mSensorManager.unregisterListener(this.mHallSensorListener, TouchScreenService.this.mSensorManager.getDefaultSensor(mSensorType, true));
            } else {
                VSlog.i(TouchScreenService.TAG, "already unRegisterHallSensor");
            }
            TouchScreenService.this.mMultiTouchController.setStateForAll(this.mCmdType, 0);
        }
    }

    private void getAppListFile(String filePath) throws IOException {
        VSlog.i(TAG, "getAppListFile function !!!!!!!!!");
        this.app_package_list_for_test.clear();
        if (filePath == null) {
            return;
        }
        File file = new File(filePath);
        if (file.isDirectory()) {
            VSlog.d(TAG, filePath + " is directory");
            return;
        }
        try {
            InputStream is = new FileInputStream(file);
            InputStreamReader isr = new InputStreamReader(is);
            BufferedReader br = new BufferedReader(isr);
            VSlog.d(TAG, "find app list file !!!!!!!!!!");
            while (true) {
                String line = br.readLine();
                if (line != null) {
                    VSlog.d(TAG, line);
                    this.app_package_list_for_test.add(line);
                } else {
                    return;
                }
            }
        } catch (FileNotFoundException e) {
            VSlog.d(TAG, filePath + " doesn't found!");
        } catch (IOException e2) {
            VSlog.d(TAG, filePath + " read exception, " + e2.getMessage());
        }
    }

    private class ProximitySensorMonitor implements SensorEventListener {
        private int mDisplayId;
        private Sensor mSensor;
        private int mSensorType;
        private boolean mSensorNear = false;
        private boolean mRegistered = false;
        Runnable mProxDelayTimerRunnable = new Runnable() { // from class: com.vivo.services.touchscreen.TouchScreenService.ProximitySensorMonitor.1
            @Override // java.lang.Runnable
            public void run() {
                synchronized (TouchScreenService.this.mSensorLock) {
                    TouchScreenService.this.mMultiTouchController.setState(ProximitySensorMonitor.this.mDisplayId, 1, 0);
                    VSlog.i(TouchScreenService.TAG, "send prox state near");
                    TouchScreenService.mSensorIsAlive = false;
                    if (TouchScreenService.this.mWakeLock.isHeld()) {
                        TouchScreenService.this.mWakeLock.release();
                    }
                }
            }
        };

        private boolean isSensorNear(float distance) {
            if (distance >= 0.0d && distance < TouchScreenService.PROXIMITY_THRESHOLD && distance < this.mSensor.getMaximumRange()) {
                return true;
            }
            return false;
        }

        public Runnable returnMproxDelayTimerRunnable() {
            return this.mProxDelayTimerRunnable;
        }

        public boolean getMysensorNear() {
            boolean z;
            synchronized (TouchScreenService.this.mSensorLock) {
                z = this.mSensorNear;
            }
            return z;
        }

        public ProximitySensorMonitor(SensorManager sensorManager, int sensorType, int displayId) {
            this.mSensor = sensorManager.getDefaultSensor(sensorType, true);
            this.mDisplayId = displayId;
            this.mSensorType = sensorType;
        }

        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            boolean sensorNear = isSensorNear(event.values[0]);
            if (this.mSensorType == 1) {
                float x = event.values[0];
                float y = event.values[1];
                float z = event.values[2];
                if (y < -7.0f && !TouchScreenService.this.mIsPhoneHeadStand) {
                    VSlog.i(TouchScreenService.TAG, "x " + x + "    y " + y + "    z " + z + "    headstand " + TouchScreenService.this.mIsPhoneHeadStand);
                    TouchScreenService.this.mIsPhoneHeadStand = true;
                    TouchScreenService.this.mMultiTouchController.setStateForAll(33, 1);
                    return;
                } else {
                    if (y >= -6.0f && TouchScreenService.this.mIsPhoneHeadStand) {
                        VSlog.i(TouchScreenService.TAG, "x " + x + "    y " + y + "    z " + z + "    headstand " + TouchScreenService.this.mIsPhoneHeadStand);
                        TouchScreenService.this.mIsPhoneHeadStand = false;
                        TouchScreenService.this.mMultiTouchController.setStateForAll(33, 0);
                        return;
                    }
                    return;
                }
            }
            VSlog.i(TouchScreenService.TAG, " mSensorNear:" + this.mSensorNear + " sensorNear:" + sensorNear + " SensorType:" + this.mSensorType + " mDisplayId:" + this.mDisplayId + " mSensorIsAlive " + TouchScreenService.mSensorIsAlive);
            if (this.mSensorNear != sensorNear || TouchScreenService.this.mTouchServiceIsFirstStart) {
                if (TouchScreenService.this.mTouchServiceIsFirstStart) {
                    TouchScreenService.this.mTouchServiceIsFirstStart = false;
                }
                if (sensorNear) {
                    if (TouchScreenService.needDelaySendProx > 0 && TouchScreenService.mTouchFoldstate == 0) {
                        TouchScreenService.this.resumeSensorTimer();
                    } else {
                        TouchScreenService.this.mMultiTouchController.setState(this.mDisplayId, 1, 0);
                    }
                } else {
                    if (TouchScreenService.needDelaySendProx > 0 && TouchScreenService.mTouchFoldstate == 0 && TouchScreenService.mSensorIsAlive) {
                        TouchScreenService.this.cancelSensorTimer();
                    }
                    TouchScreenService.this.mMultiTouchController.setState(this.mDisplayId, 1, 1);
                }
                this.mSensorNear = sensorNear;
            }
        }

        protected void onResume() {
            if (!this.mRegistered) {
                TouchScreenService.this.mHandler.obtainMessage(5, this.mDisplayId, 0).sendToTarget();
            }
        }

        protected void onPause() {
            if (this.mRegistered) {
                TouchScreenService.this.mSensorManager.unregisterListener(this);
                this.mRegistered = false;
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    }

    public static boolean isInGameMode(Context context) {
        ContentResolver resolver = context.getContentResolver();
        int gameModeValue = Settings.System.getIntForUser(resolver, "is_game_mode", 0, -2);
        return 1 == gameModeValue;
    }

    public static boolean isInGameSpace(Context context) {
        ContentResolver resolver = context.getContentResolver();
        int gameSpaceValue = Settings.Global.getInt(resolver, "is_game_space", 0);
        return 1 == gameSpaceValue;
    }

    public static boolean isHighRateMode(Context context) {
        ContentResolver resolver = context.getContentResolver();
        int gameHighRate = Settings.System.getIntForUser(resolver, GAME_HIGH_REPORT_RATE, 0, -2);
        return 1 == gameHighRate;
    }

    public static boolean isBattleMode(Context context) {
        ContentResolver resolver = context.getContentResolver();
        String gameBattleInfo = Settings.System.getString(resolver, GAME_BATTLE_STATE);
        if (gameBattleInfo.length() > 0) {
            return gameBattleInfo.substring(gameBattleInfo.length() - 1).equals("1");
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void GameParaDataCollect(String gamePara, String ExPkg) throws NumberFormatException {
        String pkg;
        if (gamePara != null && !gamePara.isEmpty()) {
            String[] strs = gamePara.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR, -1);
            try {
                int screenId = Integer.parseInt(strs[0]);
                int gameContrlParams = Integer.parseInt(strs[1] + strs[2] + strs[3]);
                if (this.mGameContrlSettingsCollect != null) {
                    if (ExPkg == null) {
                        pkg = Settings.Secure.getString(this.mContext.getContentResolver(), "current_game_package");
                    } else {
                        pkg = ExPkg;
                    }
                    VSlog.i(TAG, "current_game_package = " + pkg + " screenId = " + screenId + " gameContrlParams= " + gameContrlParams);
                    this.mGameContrlSettingsCollect.updateAppParmas(pkg, gameContrlParams);
                    this.mGameContrlSettingsCollect.triggerUpdate(screenId, gameContrlParams, false, 4);
                }
            } catch (ArrayIndexOutOfBoundsException e) {
                VSlog.e(TAG, "ArrayIndexOutOfBoundsException");
            } catch (NumberFormatException e2) {
                VSlog.e(TAG, "NumberFormatException");
            }
        }
    }

    public final void setGameParaToDriver(Context context) throws NumberFormatException {
        ContentResolver resolver = context.getContentResolver();
        this.mGameSetParams = Settings.System.getString(resolver, GAME_PARA_ADJUST);
        StringBuffer sb = new StringBuffer();
        sb.append("vts_game_para_adjust:");
        sb.append(this.mGameSetParams);
        if (DBG) {
            VSlog.i(TAG, sb.toString());
        }
        SetAppName(sb.toString().getBytes());
        GameParaDataCollect(this.mGameSetParams, null);
    }

    public class FoldListener implements DeviceStateManager.DeviceStateCallback {
        public FoldListener() {
        }

        public final void onDeviceStateChanged(DeviceState state) {
            VSlog.i(TouchScreenService.TAG, "FoldListener :" + state);
            if (state.getIdentifier() == 0 || state.getIdentifier() == 101 || state.getIdentifier() == 102 || state.getIdentifier() == 103 || state.getIdentifier() == 104) {
                TouchScreenService.this.mMultiTouchController.setStateForAll(30, 1);
                TouchScreenService.mTouchFoldstate = 0;
                if (TouchScreenService.this.mProximitySensorMonitorMain != null) {
                    TouchScreenService.this.mProximitySensorMonitorMain.onPause();
                }
                if (TouchScreenService.this.mProximitySensorMonitorBack != null) {
                    TouchScreenService.this.mProximitySensorMonitorBack.onResume();
                }
                VSlog.i(TouchScreenService.TAG, "fold state, main sensor pause, back sensor resume");
                return;
            }
            TouchScreenService.this.mMultiTouchController.setStateForAll(30, 0);
            VSlog.i(TouchScreenService.TAG, "unfold state, main sensor resume, back sensor pause, mSensorIsAlive: " + TouchScreenService.mSensorIsAlive);
            TouchScreenService.mTouchFoldstate = 1;
            if (TouchScreenService.mSensorIsAlive) {
                TouchScreenService.this.cancelSensorTimer();
            }
            if (TouchScreenService.this.mProximitySensorMonitorMain != null) {
                TouchScreenService.this.mProximitySensorMonitorMain.onResume();
            }
            if (TouchScreenService.this.mProximitySensorMonitorBack != null) {
                TouchScreenService.this.mProximitySensorMonitorBack.onPause();
            }
        }
    }

    public void gameTouchAreaSetToDriver(String area) throws JSONException {
        if (area.equals(this.lastGameTouchArea) || area.length() >= 1024) {
            VSlog.i(TAG, "the same game touch area! or length overflow:" + area.length());
            return;
        }
        if (area.equals("[]")) {
            this.setGameTouchAreaCount = 0;
        } else {
            try {
                JSONArray arr = new JSONArray(area);
                JSONObject obj = arr.getJSONObject(0);
                int state = obj.getInt("state");
                VSlog.i(TAG, "get game area state:" + state);
                if (state == 0 || arr.length() > 1) {
                    this.setGameTouchAreaCount = 0;
                } else {
                    this.setGameTouchAreaCount = 1;
                }
            } catch (JSONException e) {
                VSlog.e(TAG, "json area parse failed!");
                e.printStackTrace();
                return;
            }
        }
        int ret = TouchScreenHalInterface.touchScreenSysFileWrite("game_area", area);
        if (ret < 0) {
            VSlog.e(TAG, "File was written fail.");
            return;
        }
        VSlog.i(TAG, "File was written successfully.");
        this.lastGameTouchArea = area;
        if (!this.inMultiWindow && !this.inSmartWindow) {
            this.mMultiTouchController.setStateForAll(42, this.setGameTouchAreaCount);
        } else {
            VSlog.i(TAG, "window state, inMultiWindow:" + this.inMultiWindow + " inSmartWindow:" + this.inSmartWindow);
        }
    }

    public void parseGameWatchAreaToJson(String area) throws JSONException {
        String[] areaArr;
        JSONArray jsonArr = new JSONArray();
        JSONObject obj = new JSONObject();
        JSONArray areaJsonArr = new JSONArray();
        String[] areaArr2 = area.split(";");
        int state = 0;
        if (area.equals(this.lastGameWatchArea) || areaArr2.length <= 0) {
            String[] areaArr3 = areaArr2;
            VSlog.i(TAG, "the same game watch area! or areaArr.length:" + areaArr3.length);
            return;
        }
        int i = 0;
        while (i < areaArr2.length) {
            try {
                JSONObject singleAreaObj = new JSONObject();
                String[] areaSplitArr = areaArr2[i].split(VivoWmsFoldUiUtil.COMMA_SEPARATOR, 2);
                new JSONArray();
                StringBuilder sb = new StringBuilder();
                if (areaSplitArr.length != 2) {
                    try {
                        VSlog.e(TAG, "invalid area index:" + areaArr2[i]);
                        return;
                    } catch (ArrayIndexOutOfBoundsException e) {
                        e = e;
                        VSlog.e(TAG, "fail to parse pubg area! ArrayIndexOutOfBoundsException occured!");
                        e.printStackTrace();
                        return;
                    } catch (JSONException e2) {
                        VSlog.e(TAG, "fail to parse pubg area! JSONException occured!");
                        return;
                    }
                }
                if (areaSplitArr[1].equals("0.000000,0.000000,0.000000,0.000000")) {
                    areaArr = areaArr2;
                } else {
                    String[] areaIndex = areaSplitArr[1].split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    areaArr = areaArr2;
                    if (areaIndex.length == 4) {
                        try {
                            sb.append(String.format("%.6f", Float.valueOf((Float.parseFloat(areaIndex[0]) + 1.0f) / 2.0f))).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                            sb.append(String.format("%.6f", Float.valueOf((Float.parseFloat(areaIndex[2]) + 1.0f) / 2.0f))).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                            sb.append(String.format("%.6f", Float.valueOf((Float.parseFloat(areaIndex[1]) + 1.0f) / 2.0f))).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                            sb.append(String.format("%.6f", Float.valueOf((Float.parseFloat(areaIndex[3]) + 1.0f) / 2.0f)));
                            singleAreaObj.put("AT", areaSplitArr[0]);
                            singleAreaObj.put("AS", "Rt");
                            singleAreaObj.put("SZ", sb.toString());
                            areaJsonArr.put(singleAreaObj);
                            state = 1;
                        } catch (ArrayIndexOutOfBoundsException e3) {
                            e = e3;
                            VSlog.e(TAG, "fail to parse pubg area! ArrayIndexOutOfBoundsException occured!");
                            e.printStackTrace();
                            return;
                        } catch (JSONException e4) {
                            VSlog.e(TAG, "fail to parse pubg area! JSONException occured!");
                            return;
                        }
                    }
                }
                i++;
                areaArr2 = areaArr;
            } catch (ArrayIndexOutOfBoundsException e5) {
                e = e5;
            } catch (JSONException e6) {
            }
        }
        obj.put(VBoostConstants.BUNDLE_KEY_PKG_NAME, GameSdkInfoListener.GAME_PUBG_PKG);
        obj.put("pid", "0");
        obj.put("state", Integer.toString(state));
        obj.put("touchArea", areaJsonArr.toString());
        jsonArr.put(obj);
        gameTouchAreaSetToDriver(jsonArr.toString());
        this.lastGameTouchArea = area;
    }

    void setPenLinkState() {
        int value;
        int state = Settings.Global.getInt(this.mContext.getContentResolver(), "stylus_connect_state", 0);
        VSlog.i(TAG, "pen link state:" + state);
        if (state == 0 || state == 4) {
            value = 0;
        } else if (state == 1) {
            value = 1;
        } else if (state == 3) {
            value = 2;
        } else if (state == 5 || state == 7) {
            value = 3;
        } else {
            return;
        }
        this.mMultiTouchController.setStateForAll(35, value);
        int penType = Settings.Global.getInt(this.mContext.getContentResolver(), "stylus_type_id", 0);
        VSlog.i(TAG, "penType : " + penType);
        this.mMultiTouchController.setStateForAll(47, penType);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public final void setCardSlideHeightAreaToDriver() {
        StringBuffer sb = new StringBuffer();
        sb.append("bbk_screen_disable_card_slide_height_area:");
        String val = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), BBK_SCREEN_DISABLE_CARD_SLIDE_HEIGHT_AREA, -2);
        if (val == null) {
            VSlog.i(TAG, "can't get bbk_screen_disable_card_slide_height_area, maybe app not set!");
            return;
        }
        sb.append(val.replace(':', ','));
        if (DBG) {
            VSlog.d(TAG, sb.toString());
        }
        SetAppName(sb.toString().getBytes());
    }

    class CamereaReceiver extends BroadcastReceiver {
        CamereaReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            VSlog.e(TouchScreenService.TAG, "packageName:" + intent.getStringExtra(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME));
            if (action.equals("com.android.camera.ACTION_OPEN_CAMERA") && "com.android.camera".equals(intent.getStringExtra(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME))) {
                VSlog.d(TouchScreenService.TAG, "OPEN_CAMERA broadcast received");
                TouchScreenService.this.mMultiTouchController.setState(0, 10, 1);
                VSlog.d(TouchScreenService.TAG, "camera is opened, support double tap.");
            } else if (action.equals("com.android.camera.ACTION_CLOSE_CAMERA")) {
                VSlog.d(TouchScreenService.TAG, "CLOSE_CAMERA broadcast received");
                TouchScreenService.this.mMultiTouchController.setState(0, 10, 0);
                VSlog.d(TouchScreenService.TAG, "camera is closed, not support double tap.");
            } else if (action.equals(TouchScreenService.ACTION_WHITELIST_CLOSE_CAMERA)) {
                VSlog.d(TouchScreenService.TAG, "WHITELIST_CLOSE_CAMERA broadcast received");
                TouchScreenService.this.mMultiTouchController.setState(0, 10, 0);
                VSlog.d(TouchScreenService.TAG, "camera is crashed, not support double tap.");
            }
        }
    }

    private final class SettingsObserver extends ContentObserver {
        private Context mContext;
        int mFingerUnlock;

        public SettingsObserver(Context context) {
            super(new Handler());
            this.mFingerUnlock = 0;
            this.mContext = context;
            ContentResolver cr = this.mContext.getContentResolver();
            cr.registerContentObserver(TouchScreenService.urlFingerUnlock, true, this, -1);
            this.mFingerUnlock = Settings.System.getIntForUser(this.mContext.getContentResolver(), "finger_unlock_open", 0, -2);
            VSlog.d(TouchScreenService.TAG, "fingerUnlock:" + this.mFingerUnlock);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (TouchScreenService.urlFingerUnlock.equals(uri)) {
                this.mFingerUnlock = Settings.System.getIntForUser(this.mContext.getContentResolver(), "finger_unlock_open", 0, -2);
                VSlog.d(TouchScreenService.TAG, "fingerUnlock:" + this.mFingerUnlock);
                if (TouchScreenService.this.isSupportUDFingerprint) {
                    if (TouchScreenService.isDoubleScreenProject() || TouchScreenService.doubleScreenSupport) {
                        TouchScreenService.this.mMultiTouchController.setStateForAll(11, this.mFingerUnlock);
                    } else {
                        TouchScreenService.this.mMultiTouchController.setState(0, 11, this.mFingerUnlock);
                    }
                }
            }
        }
    }

    class HallLockReceiver extends BroadcastReceiver {
        HallLockReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            synchronized (TouchScreenService.this.mLock) {
                try {
                    if (action.equals(TouchScreenService.HALL_LOCK_BROADCAST_ACTION)) {
                        if (TouchScreenService.DBG) {
                            VSlog.d(TouchScreenService.TAG, "Hall lock recive");
                        }
                        TouchScreenService.this.mHallLockEnabled = true;
                        if (TouchScreenService.this.mHasGesturesEnabled) {
                            TouchScreenService.this.mHasGesturesEnabled = false;
                        }
                    } else if (action.equals(TouchScreenService.HALL_UNLOCK_BROADCAST_ACTION)) {
                        if (TouchScreenService.DBG) {
                            VSlog.d(TouchScreenService.TAG, "Hall unlock recive");
                        }
                        TouchScreenService.this.mHallLockEnabled = false;
                    } else if (action.equals("intent.action.super_power_save_send")) {
                        if (LcmContext.SPS_ACTION_EXIT.equals(intent.getStringExtra(LcmContext.SPS_KEY_ACTION))) {
                            VSlog.d(TouchScreenService.TAG, "exited: mIsScreenOn = " + TouchScreenService.this.mIsScreenOn + " mHasGesturesEnabled = " + TouchScreenService.this.mHasGesturesEnabled);
                            if (!TouchScreenService.this.mIsScreenOn) {
                                VSlog.d(TouchScreenService.TAG, "exited: isScreen off");
                            } else {
                                VSlog.d(TouchScreenService.TAG, "exited: isScreen on");
                            }
                            TouchScreenService.this.mMultiTouchController.setStateForAll(27, 0);
                        } else if (LcmContext.SPS_ACTION_ENTER.equals(intent.getStringExtra(LcmContext.SPS_KEY_ACTION))) {
                            VSlog.d(TouchScreenService.TAG, "entered: super power save");
                            TouchScreenService.this.mMultiTouchController.setStateForAll(27, 1);
                        }
                    } else if (action.equals(TouchScreenService.ACTION_FM_RECORDING_STATUS)) {
                        VSlog.d(TouchScreenService.TAG, "FMRedioReceiver action \n");
                        int state = intent.getIntExtra("state", 0);
                        if (state == 1) {
                            if (TouchScreenService.DBG) {
                                VSlog.d(TouchScreenService.TAG, "FMRedioReceiver on \n");
                            }
                            TouchScreenService.this.SetAppName("FM_ON".getBytes());
                        } else if (state == 0) {
                            if (TouchScreenService.DBG) {
                                VSlog.d(TouchScreenService.TAG, "FMRedioReceiver off \n");
                            }
                            TouchScreenService.this.SetAppName("FM_OFF".getBytes());
                        }
                    } else if (action.equals("android.intent.action.HEADSET_PLUG")) {
                        if (intent.getIntExtra("state", 0) == 0) {
                            if (TouchScreenService.DBG) {
                                VSlog.d(TouchScreenService.TAG, "Headset disconnect, FM off");
                            }
                            TouchScreenService.this.SetAppName("FM_OFF".getBytes());
                        }
                    } else if (action.equals("vivo.intent.action.VIVO_SCREEN_SHOT")) {
                        int screenshotType = intent.getIntExtra("screen_shot_type", 0);
                        int triggerType = intent.getIntExtra("trigger_type", 0);
                        VSlog.d(TouchScreenService.TAG, "screen shot! shotType: " + screenshotType + "triggerType:" + triggerType);
                        if (screenshotType == 1 && triggerType == 4) {
                            TouchScreenService.this.mMultiTouchController.setStateForAll(12, 1);
                        }
                    } else if (action.equals(TouchScreenService.ACTION_INPUT_METHOD_STATUS)) {
                        VSlog.d(TouchScreenService.TAG, "input method action \n");
                        int inputmethodTpye = intent.getIntExtra(MTKMFRCController.CALLBACK_TAG_STATUS, 0);
                        if (inputmethodTpye == 1) {
                            if (TouchScreenService.DBG) {
                                VSlog.d(TouchScreenService.TAG, "input method on\n");
                            }
                            TouchScreenService.this.SetAppName("INPUT_METHOD_ON".getBytes());
                        } else if (inputmethodTpye == 0) {
                            if (TouchScreenService.DBG) {
                                VSlog.d(TouchScreenService.TAG, "input method off\n");
                            }
                            TouchScreenService.this.SetAppName("INPUT_METHOD_OFF".getBytes());
                        }
                    }
                } catch (Exception e) {
                    VSlog.e(TouchScreenService.TAG, "BroadcastReceiver: " + e.getMessage());
                }
            }
        }
    }

    int GetGesturesSwitchState() {
        int TempSetting;
        int GesturesSettings = 0;
        for (int i = 0; i < SystemGesturesSettings.length; i++) {
            if (this.isSupportUDFingerprint || !SystemGesturesSettings[i].equals("finger_unlock_open")) {
                if (i == 5) {
                    String switchOfE = Settings.System.getStringForUser(this.mContext.getContentResolver(), SystemGesturesSettings[i], -2);
                    VSlog.i(TAG, "e setting switch string: " + switchOfE);
                    if (switchOfE == "" || "0".equals(switchOfE)) {
                        TempSetting = 0;
                    } else {
                        TempSetting = 1;
                    }
                } else if (SystemGesturesSettings[i] == PEN_GESTURE_NOTE_SWITCH) {
                    int TempSetting2 = Settings.Global.getInt(this.mContext.getContentResolver(), SystemGesturesSettings[i], 0);
                    if (TempSetting2 == 1 || TempSetting2 == 2) {
                        GesturesSettings |= BBK_TP_GESTURE_PEN_NOTE;
                    }
                } else if (i == 17) {
                    if (1 == Settings.System.getIntForUser(this.mContext.getContentResolver(), "finger_unlock_open", 0, -2) && 2 == Settings.System.getIntForUser(this.mContext.getContentResolver(), SystemGesturesSettings[i], 0, -2)) {
                        TempSetting = 1;
                    } else {
                        TempSetting = 0;
                    }
                } else {
                    TempSetting = Settings.System.getIntForUser(this.mContext.getContentResolver(), SystemGesturesSettings[i], 0, -2);
                }
                if (i == 0 && Settings.Secure.getIntForUser(this.mContext.getContentResolver(), BBK_SCREEN_DISABLE_CARD_SLIDE_SETTING, 0, -2) == 1) {
                    TempSetting = 1;
                }
                if (DBG) {
                    VSlog.d(TAG, "System Setting " + SystemGesturesSettings[i] + " is " + TempSetting);
                }
                GesturesSettings |= TempSetting << i;
            }
        }
        int GesturesSettings2 = GesturesSettings & (-16385) & (-32769);
        this.mRealGestureSetings = GesturesSettings2;
        if (this.isForceEnableDoubleClick) {
            VSlog.d(TAG, "need force enable dlick");
            GesturesSettings2 |= 524288;
        }
        if (!charGestureSupport) {
            int GesturesSettings3 = GesturesSettings2 & (-3) & (-5) & (-9) & (-17) & (-33) & (-65) & (-129) & (-1025);
            VSlog.i(TAG, "cue project not support char gesture type");
            return GesturesSettings3;
        }
        return GesturesSettings2;
    }

    int GetGesturesSwitchState(int display_id) {
        boolean scrawlEnable = SystemProperties.getInt("ro.vivo.scrawl", 0) == 1;
        boolean moodEnable = SystemProperties.getInt("ro.vivo.mood.trans", 0) == 1;
        int GesturesSettings = GetGesturesSwitchState();
        if (moodEnable && 1 == Settings.System.getIntForUser(this.mContext.getContentResolver(), "vivo_mood_picture_setting_enable", 1, -2)) {
            int TempSetting = Settings.System.getIntForUser(this.mContext.getContentResolver(), "vivo_mood_picture_gesture_mode", 0, -2);
            switch (TempSetting) {
                case 0:
                    if (display_id == 0) {
                        GesturesSettings |= 16384;
                        break;
                    }
                    break;
                case 1:
                    if (display_id != 0) {
                        GesturesSettings |= 16384;
                        break;
                    }
                    break;
                case 2:
                    GesturesSettings |= 16384;
                    break;
            }
        }
        if (scrawlEnable && 1 == Settings.System.getIntForUser(this.mContext.getContentResolver(), "vivo_scrawl_setting_enable", 1, -2)) {
            int TempSetting2 = Settings.System.getIntForUser(this.mContext.getContentResolver(), "vivo_scrawl_gesture_mode", 0, -2);
            switch (TempSetting2) {
                case 0:
                    if (display_id == 0) {
                        return GesturesSettings | 32768;
                    }
                    return GesturesSettings;
                case 1:
                    if (display_id != 0) {
                        return GesturesSettings | 32768;
                    }
                    return GesturesSettings;
                case 2:
                    return GesturesSettings | 32768;
                default:
                    return GesturesSettings;
            }
        }
        return GesturesSettings;
    }

    void SetNativeGesturesSwitchState(int GesturesSettings) {
        int GestureSignSetting = 0;
        int SettingBitmap = this.mGesturesSettingSave ^ GesturesSettings;
        if ((SettingBitmap & 1536) != 0 || (SettingBitmap & 4096) != 0) {
            int tempsetting = GesturesSettings & 1536;
            if (DBG) {
                VSlog.d(TAG, "before add finger switch,tempsetting=" + tempsetting);
            }
            int tempsetting2 = tempsetting | ((GesturesSettings & 4096) >> 4);
            if (DBG) {
                VSlog.d(TAG, "after add finger switch,tempsetting=" + tempsetting2);
            }
        }
        if (DBG) {
            VSlog.d(TAG, "SettingBitmap:" + SettingBitmap + "mGesturesSettingSave:" + this.mGesturesSettingSave);
        }
        if ((SettingBitmap & 2175) != 0) {
            int tempsetting3 = (GesturesSettings & 127) | ((GesturesSettings & 2048) >> 4);
            if (DBG) {
                VSlog.d(TAG, "set gesture_switch:" + tempsetting3);
            }
        }
        if ((SettingBitmap & 1) != 0 && (GesturesSettings & 1) > 0) {
            GestureSignSetting = 0 + 3;
        }
        if ((SettingBitmap & 2) != 0 && (GesturesSettings & 2) > 0) {
            int i = GestureSignSetting + 4;
        }
        this.mGesturesSettingSave = GesturesSettings;
    }

    public void TouchscreenAccStateSet(int isLandscape) {
        if (DBG) {
            VSlog.d(TAG, "set isLandscape  " + isLandscape);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void TouchscreenAccStateSet(int displayId, int rotation) {
        this.mMultiTouchController.setState(displayId, 3, rotation);
    }

    public boolean isFingerprintOptical(Context context) {
        PackageManager pm = context.getPackageManager();
        if (pm.hasSystemFeature("android.hardware.fingerprint")) {
            FingerprintManager fm = (FingerprintManager) context.getSystemService(FingerprintManager.class);
            List<FingerprintSensorPropertiesInternal> sensorProperties = fm.getSensorPropertiesInternal();
            if (sensorProperties.size() > 0) {
                FingerprintSensorPropertiesInternal property = sensorProperties.get(0);
                VSlog.d(TAG, "isFingerprintOptical property.sensorType = " + property.sensorType);
                return property.isAnyUdfpsType();
            }
        }
        VSlog.d(TAG, "isFingerprintOptical return false");
        return false;
    }

    private void TouchEventListener(Context context) {
        this.mContext = context;
        WindowManagerService wm = ServiceManager.getService("window");
        wm.registerPointerEventListener(new EventListener(), 0);
    }

    public void isDownLatencyGame(String curPackageName) {
        if (mDownLatencyGameName == null) {
            mreduceBufTxActDown = false;
            VSlog.d(TAG, "mDownLatencyGameName is null");
            return;
        }
        mreduceBufTxActDown = false;
        for (String gameName : mDownLatencyGameName) {
            if (gameName.equals(curPackageName)) {
                mreduceBufTxActDown = true;
                VSlog.d(TAG, "find gamepackage:" + curPackageName + " support: " + mreduceBufTxActDown);
                return;
            }
        }
    }

    private class EventListener implements WindowManagerPolicyConstants.PointerEventListener {
        private static final String INTERFACE_TOKEN = "android.ui.ISurfaceComposer";
        private static final String SURFACE_FLINGER = "SurfaceFlinger";
        private static final int TRANSACTION_CODE = 50000;
        private boolean isFirstMoveAfterDown;
        private IBinder surfaceClient;

        private EventListener() {
            this.isFirstMoveAfterDown = false;
            this.surfaceClient = null;
        }

        private IBinder getSurfaceFlingerSurvice() {
            if (this.surfaceClient == null && TouchScreenService.mreduceBufTxActDown) {
                this.surfaceClient = ServiceManager.getService("SurfaceFlinger");
            }
            return this.surfaceClient;
        }

        public void onPointerEvent(MotionEvent event) {
            IBinder localSurfaceFlinger;
            int action = event.getAction();
            int dataValue = 0;
            switch (action) {
                case 0:
                    dataValue = 1;
                    break;
            }
            if (TouchScreenService.mreduceBufTxActDown && 1 == dataValue && (localSurfaceFlinger = getSurfaceFlingerSurvice()) != null) {
                Parcel data = Parcel.obtain();
                try {
                    try {
                        data.writeInterfaceToken(INTERFACE_TOKEN);
                        data.writeInt(dataValue);
                        localSurfaceFlinger.transact(TRANSACTION_CODE, data, null, 1);
                    } catch (Exception e) {
                        VSlog.e(TouchScreenService.TAG, "Error during onPointerEvent", e);
                    }
                } finally {
                    data.recycle();
                }
            }
            TouchScreenService.this.mSideSimple.onTouchEvent(event);
        }
    }

    public int TouchscreenSetFingerGestureSwitch(int state) {
        if (!this.mFingerModeSupportHaveSet && isFingerprintOptical(this.mContext)) {
            String fingerModeSupport = FtFeature.getFeatureAttribute("vivo.software.fingerprint", "support_unlock_no_dialog", "1");
            boolean FingerModeSupport = fingerModeSupport.equals("1");
            VSlog.d(TAG, "FingerModeSupport:" + FingerModeSupport);
            if (FingerModeSupport) {
                this.mMultiTouchController.setStateForAll(26, 1);
            }
            this.mFingerModeSupportHaveSet = true;
        }
        if (state == 5) {
            this.mMultiTouchController.setState(0, 5, 2);
            if (doubleScreenSupport) {
                this.mMultiTouchController.setState(4096, 5, 2);
            }
        } else if (state == 6) {
            this.mMultiTouchController.setState(0, 5, 1);
            if (doubleScreenSupport) {
                this.mMultiTouchController.setState(4096, 5, 1);
            }
        } else if (state == 7) {
            this.mMultiTouchController.setState(0, 5, 0);
            if (doubleScreenSupport) {
                this.mMultiTouchController.setState(4096, 5, 0);
            }
        } else if (state == 8) {
            this.mMultiTouchController.setState(0, 24, 1);
            if (doubleScreenSupport) {
                this.mMultiTouchController.setState(4096, 24, 1);
            }
        } else if (state == 9) {
            this.mMultiTouchController.setState(0, 24, 0);
            if (doubleScreenSupport) {
                this.mMultiTouchController.setState(4096, 24, 0);
            }
        }
        return 0;
    }

    public void TouchscreenLcdBacklightStateSet(boolean isScreenOn) {
        String lcdState = isScreenOn ? "On" : "Off";
        if (DBG) {
            VSlog.d(TAG, "Get lcd status " + lcdState);
        }
    }

    public void TouchscreenForceNormalEnable(int displayId, int enable) {
        this.mMultiTouchController.setState(displayId, 8, enable);
    }

    public void TouchscreenLcdBacklightStateSetEx(String uniqueId, int state, int brightness) throws IOException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("touch screen service Permission Denial callingUid=" + Binder.getCallingUid());
        }
        if (DBG) {
            VSlog.d(TAG, "uniqueId:" + uniqueId + " state:" + state + " brightness: " + brightness);
        }
        if (this.mSecondDisplayMonitor != null && uniqueId.contains("secondary")) {
            this.mSecondDisplayMonitor.setBrightness(uniqueId, brightness);
        } else if (this.mMainDisplayMonitor != null && uniqueId.contains(convertPhysicalIDToString())) {
            this.mMainDisplayMonitor.setBrightness(uniqueId, brightness);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void TouchscreenLcdBacklightStateSet(int i, boolean z) throws IOException {
        this.mMultiTouchController.setState(i, 0, z ? 1 : 0);
        if (z) {
            set_high_rate_state_to_driver();
            this.mMultiTouchController.setState(i, 10, 0);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void TouchscreenSetGestureBitmap() {
        if (this.mMainDisplayMonitor != null) {
            this.mMultiTouchController.setState(this.mMainDisplayMonitor.getDisplayId(), 2, GetGesturesSwitchState(this.mMainDisplayMonitor.getDisplayId()));
        }
        if (this.mSecondDisplayMonitor != null) {
            this.mMultiTouchController.setState(this.mSecondDisplayMonitor.getDisplayId(), 2, GetGesturesSwitchState(this.mSecondDisplayMonitor.getDisplayId()));
        }
    }

    private void TouchscreenSetScreenClock() {
        int enable = Settings.System.getIntForUser(this.mContext.getContentResolver(), SCREEN_CLOCK_SWITCH, 0, -2);
        this.mMultiTouchController.setStateForAll(19, enable);
        if (1 == enable) {
            this.mScreenclockSetting = 1;
            SetAppName("SCREEN_CLOCK_SWITCH_ON".getBytes());
        } else {
            this.mScreenclockSetting = 0;
            SetAppName("SCREEN_CLOCK_SWITCH_OFF".getBytes());
        }
        if (DBG) {
            VSlog.d(TAG, "power on System Screen clock switch is " + enable);
        }
    }

    public int TouchScreenDclickSimulateSwitch(int on) {
        return 0;
    }

    public int TouchScreenGlovesModeSwitch(int on) {
        return 0;
    }

    public int TouchScreenCallingSwitch(int on) {
        return 0;
    }

    public int TouchScreenUserDefineGestureSetThreshold(int setting) {
        return 0;
    }

    public int TouchScreenUserDefineGestureWriteIndex(int setting) {
        return 0;
    }

    public int TouchScreenUserDefineGestureWriteSignature(byte[] signature) {
        return 0;
    }

    public int TouchScreenUserDefineGestureSetgestureEnable(int setting) {
        return 0;
    }

    public int TouchScreenUserDefineGestureSetEnroll(int setting) {
        return 0;
    }

    public int TouchScreenUserDefineGestureSetEnable(int setting) {
        return 0;
    }

    public int TouchScreenUserDefineGestureSetMode(int setting) {
        return 0;
    }

    public int TouchScreenUserDefineGestureGetAttn() {
        return 0;
    }

    public int TouchScreenUserDefineGestureGetThreshold() {
        return 0;
    }

    public int TouchScreenUserDefineGestureGetScore() {
        return 0;
    }

    public int TouchScreenUserDefineReadIndex() {
        return 0;
    }

    public int TouchScreenUserDefineReadSignature(byte[] signature) {
        return 0;
    }

    public byte TouchScreenUserDefineReadDetection() {
        return (byte) 0;
    }

    public int TouchScreenUserDefineGetMaxSigLength() {
        return 0;
    }

    public int TouchScreenUserDefineGetMaxNumberSigs() {
        return 0;
    }

    public int TouchScreenUserDefineGetgestureEnable() {
        return 0;
    }

    public int TouchScreenUserDefineGetCoordinates(byte[] coordinates) {
        return 0;
    }

    public int TouchScreenUserDefineGetGesturePoints(byte[] points) {
        return 0;
    }

    public int TouchScreenUserDefineGetGesturePointsLength() {
        return 0;
    }

    public int TouchScreenUserDefineGetMatchScore(byte[] signature1, byte[] signature2) {
        return 0;
    }

    public int TouchscreenUserDefineGestureSetEngineEnable(int setting) {
        return 0;
    }

    public int TouchscreenUserDefineGestureSetDetectionEnable(int setting) {
        return 0;
    }

    public int TouchscreenUserDefineGestureSetRegistrationEnable(int setting) {
        return 0;
    }

    public int TouchscreenUserDefineGestureSetRegistrationBegin(int setting) {
        return 0;
    }

    public int TouchscreenUserDefineGestureWriteTemplateIndex(char index) {
        return 0;
    }

    public int TouchscreenUserDefineGestureSetTemplateValid(int setting) {
        return 0;
    }

    public int TouchscreenUserDefineGestureClearTemplate() {
        return 0;
    }

    public int TouchscreenUserDefineGestureReadDetectionIndex() {
        return 0;
    }

    public int TouchscreenUserDefineGestureGetDetectionScore() {
        return 0;
    }

    public int TouchscreenUserDefineGestureGetRegistrationStatus() {
        return 0;
    }

    public int TouchscreenUserDefineGestureGetTemplateSize() {
        return 0;
    }

    public int TouchscreenUserDefineGestureReadTemplateMaxIndex() {
        return 0;
    }

    public int TouchscreenUserDefineGestureReadTemplateDetection() {
        return 0;
    }

    public int TouchscreenUserDefineGestureReadTemplateValid() {
        return 0;
    }

    public int TouchscreenUserDefineGestureGetTraceSize() {
        return 0;
    }

    public int TouchscreenUserDefineGestureGetTraceData(int[] x_trace, int[] y_trace, byte[] segments) {
        return 0;
    }

    public int TouchscreenUserDefineGestureGetTemplateData(float[] data, float[] scalefac, byte[] segments) {
        return 0;
    }

    public int TouchscreenUserDefineGestureWriteTemplateData(float[] data, float[] scalefac, byte[] segments) {
        return 0;
    }

    public int TouchSensorRxTx() {
        return 0;
    }

    public int TouchScreenGetDriverICName() {
        return 0;
    }

    public boolean isSecondaryDisplay() throws IllegalAccessException, NoSuchFieldException, ClassNotFoundException, IllegalArgumentException {
        Display defaultDisplay = this.mDisplayManager.getDisplay(0);
        try {
            Field mDisplayInfo = Display.class.getDeclaredField("mDisplayInfo");
            mDisplayInfo.setAccessible(true);
            Object info = mDisplayInfo.get(defaultDisplay);
            Class clazz = Class.forName("android.view.DisplayInfo");
            Field uniqueId = clazz.getDeclaredField("uniqueId");
            uniqueId.setAccessible(true);
            String uniqueID = (String) uniqueId.get(info);
            return "local:secondary".equals(uniqueID);
        } catch (Exception e) {
            Log.d(TAG, "isSecondaryDisplay Exception:" + e.getMessage());
            return false;
        }
    }

    public int touchScreenClockZoneSet(int[] coordinate) {
        if (coordinate.length != 4) {
            VSlog.e(TAG, "invalid coordinate, length is error, expect length is 4");
            return 0;
        }
        VSlog.i(TAG, "screen clock coordinate is: " + coordinate[0] + ", " + coordinate[1] + ", " + coordinate[2] + ", " + coordinate[3]);
        StringBuffer sb = new StringBuffer();
        sb.append("vts_clock_area_cmd:");
        if (isSecondaryDisplay()) {
            sb.append("vivo_ts_second:");
        } else {
            sb.append("vivo_ts:");
        }
        for (int i = 0; i < coordinate.length - 1; i++) {
            sb.append(coordinate[i]).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        }
        int i2 = coordinate.length;
        sb.append(coordinate[i2 - 1]);
        return SetAppName(sb.toString().getBytes());
    }

    public int touchScreenEdgeRejectZoneSet(int index, int flag, int[] coordinate, boolean enable) {
        if (coordinate.length != 4) {
            VSlog.e(TAG, "invalid coordinate, length is error");
            return 0;
        }
        if (DBG) {
            VSlog.d(TAG, "index is " + index + "flag is " + flag + "coordinate is " + coordinate[0] + coordinate[1] + coordinate[2] + coordinate[3] + enable);
        }
        if (index <= 0) {
            VSlog.e(TAG, "invalid index, forbid to set edge reject zone");
            return 0;
        }
        if (index == 101) {
            VSlog.d(TAG, "edge rejection set, index is " + index + "flag is " + flag + "coordinate is " + coordinate[0] + coordinate[1] + coordinate[2] + coordinate[3] + enable);
            this.mEdgeRejectionConfigure.EdgeRjectionParaChanged(flag, coordinate, enable);
            return 0;
        }
        StringBuffer sb = new StringBuffer();
        sb.append("vts_edge_area_cmd:");
        for (int i : coordinate) {
            sb.append(i).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        }
        sb.append(flag).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        if (enable) {
            sb.append("1").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(index);
        } else {
            sb.append("0").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(index);
        }
        return SetAppName(sb.toString().getBytes());
    }

    private final class RefreshRateListener extends DisplayEventReceiver {
        public RefreshRateListener(Handler handler) {
            super(handler.getLooper(), 0, 3);
        }

        public void onModeChanged(long timestampNanos, long physicalDisplayId, int configId, long renderPeriod) {
            PhysicalDisplay display;
            int activeRefreshRate = -1;
            if (TouchScreenService.this.mPhysicalDisplayManager == null) {
                return;
            }
            if (GlobalConfigs.IS_SUPPORTED && (display = TouchScreenService.this.mPhysicalDisplayManager.getPhysicalDisplay(physicalDisplayId)) != null && display.isMultiConfig()) {
                activeRefreshRate = display.getSupportedConfigs().get(configId).fps;
            }
            if (activeRefreshRate > 0) {
                VSlog.d(TouchScreenService.TAG, "onModeChanged active fps: " + activeRefreshRate);
                TouchScreenService.this.mMultiTouchController.setStateForAll(38, activeRefreshRate);
            } else {
                VSlog.e(TouchScreenService.TAG, "onModeChanged::error activeRefreshRate: " + activeRefreshRate);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String convertPhysicalIDToString() {
        long BUILT_IN_DISPLAY_ID_SMAIN = SurfaceControl.getPrimaryPhysicalDisplayId();
        try {
            return String.valueOf(BUILT_IN_DISPLAY_ID_SMAIN);
        } catch (NumberFormatException e) {
            VSlog.e(TAG, "convertPhysicalIDToString error");
            return "NULL";
        }
    }

    private class DisplayMonitor implements DisplayManager.DisplayListener, VivoDisplayStateManager.DisplayContentListener {
        private static final String DISPLAY_EVENT_ADD = "display added";
        private static final String DISPLAY_EVENT_CHANGED = "display changed";
        private static final String DISPLAY_EVENT_REMOVE = " display removed";
        private static final String FACE_MODULE_NAME = "FaceDozeIcon";
        private static final String FINGER_MODULE_NAME = "UDFingerprint";
        private static final String NOTICEUP_MODULE_NAME = "turn_screen_on_notice";
        private int mDisplayId;
        private DisplayManager mDisplayManager;
        private PowerManagerInternal mPowerManagerInternal;
        private VivoDisplayStateManager mVivoDisplayStateManager;
        private int mDisplayOn = -1;
        private int mDisplayRotation = -1;
        private int mBrightness = 1;
        private boolean mFingerIconVisable = false;
        private boolean mFaceIconVisable = false;
        private boolean mNoticeUpIconVisable = false;
        private int mlastDisplayState = -1;

        private void setDisplayOff(int displayId) throws IOException {
            if (displayId != this.mDisplayId) {
                return;
            }
            this.mDisplayOn = 0;
            TouchScreenService.this.TouchscreenSetGestureBitmap();
            TouchScreenService.this.TouchscreenLcdBacklightStateSet(this.mDisplayId, false);
        }

        private int convertDisplayId(int srcDiplayId) {
            Display display = this.mDisplayManager.getDisplay(srcDiplayId);
            if (display == null) {
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "display is null, convert failed");
                }
                return -1;
            }
            if (display.getUniqueId().contains("secondary")) {
                return 4096;
            }
            return 0;
        }

        private int transferRotation(int rotation) {
            switch (rotation) {
                case 0:
                    return 1;
                case 1:
                    return 2;
                case 2:
                    return 3;
                case 3:
                    return 0;
                default:
                    VSlog.e(TouchScreenService.TAG, "rotation state no defined");
                    return rotation;
            }
        }

        private int getRotation(Display display) {
            DisplayInfo displayInfo = new DisplayInfo();
            if (!display.getDisplayInfo(displayInfo)) {
                VSlog.d(TouchScreenService.TAG, "getDisplayInfo fail");
                return -1;
            }
            if (display.getUniqueId().contains("secondary") && "flip".equals(TouchScreenService.this.mTouchScreenDeviceType)) {
                int rotation = transferRotation(displayInfo.rotation);
                return rotation;
            }
            return displayInfo.rotation;
        }

        private void updateDisplayState(Display display) throws IOException {
            int displayId;
            int displayOn;
            int screenState = display.getState();
            int rotation = getRotation(display);
            if (rotation == -1) {
                return;
            }
            if (!display.getUniqueId().contains(TouchScreenService.this.convertPhysicalIDToString()) && !display.getUniqueId().contains("secondary")) {
                return;
            }
            if (display.getUniqueId().contains("secondary")) {
                displayId = 4096;
            } else {
                displayId = 0;
            }
            if (TouchScreenService.DBG) {
                VSlog.d(TouchScreenService.TAG, "mDisplayId =" + this.mDisplayId + " displayId = " + displayId + " screenState = " + screenState + " rotation = " + rotation + " mBrightness =" + this.mBrightness + " mDisplayOn =" + this.mDisplayOn);
            }
            if (displayId != this.mDisplayId || screenState == 0) {
                return;
            }
            if (TouchScreenService.PCshareTouchSupport) {
                if (TouchScreenService.this.mIsInEasyShareForceBrightnessOffState) {
                    displayOn = screenState == 2 ? 1 : 0;
                } else {
                    displayOn = (screenState != 2 || this.mBrightness == 0) ? 0 : 1;
                }
            } else {
                displayOn = (screenState != 2 || this.mBrightness == 0) ? 0 : 1;
            }
            if (this.mDisplayRotation != rotation) {
                if (rotation == 1 || rotation == 3) {
                    TouchScreenService.this.TouchscreenAccStateSet(this.mDisplayId, rotation - 1);
                    EdgeRejectionConfigure edgeRejectionConfigure = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused2 = TouchScreenService.this.mEdgeRejectionConfigure;
                    edgeRejectionConfigure.setEdgeRejectionPara(2, 0, 0);
                    EdgeRejectionConfigure edgeRejectionConfigure2 = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused3 = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused4 = TouchScreenService.this.mEdgeRejectionConfigure;
                    edgeRejectionConfigure2.setEdgeSpecialPara(2, 0);
                } else if (rotation == 0 || rotation == 2) {
                    TouchScreenService.this.TouchscreenAccStateSet(this.mDisplayId, rotation + 1);
                    EdgeRejectionConfigure edgeRejectionConfigure3 = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused5 = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused6 = TouchScreenService.this.mEdgeRejectionConfigure;
                    edgeRejectionConfigure3.setEdgeRejectionPara(1, 0, 0);
                    EdgeRejectionConfigure edgeRejectionConfigure4 = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused7 = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused8 = TouchScreenService.this.mEdgeRejectionConfigure;
                    edgeRejectionConfigure4.setEdgeSpecialPara(1, 0);
                }
                this.mDisplayRotation = rotation;
            }
            if (this.mDisplayOn != displayOn) {
                VSlog.i(TouchScreenService.TAG, "mDisplayId = " + this.mDisplayId + " mDisplayOn = " + this.mDisplayOn + " displayOn = " + displayOn + " mSensorIsAlive " + TouchScreenService.mSensorIsAlive);
                if (displayOn == 1) {
                    if (TouchScreenService.this.isSupportUDFingerprint) {
                        TouchScreenService.this.setFingerPrintRegion(TouchScreenService.this.mContext);
                    }
                    if (TouchScreenService.this.mProximitySensorMonitorBack != null && TouchScreenService.mSensorIsAlive) {
                        TouchScreenService.this.cancelSensorTimer();
                        if (TouchScreenService.this.mProximitySensorMonitorBack.getMysensorNear()) {
                            TouchScreenService.this.mMultiTouchController.setState(this.mDisplayId, 1, 0);
                        } else {
                            TouchScreenService.this.mMultiTouchController.setState(this.mDisplayId, 1, 1);
                        }
                    }
                    VSlog.i(TouchScreenService.TAG, "lcd on sensor pause");
                    if (TouchScreenService.this.mProximitySensorMonitorMain != null) {
                        TouchScreenService.this.mProximitySensorMonitorMain.onPause();
                    }
                    if (TouchScreenService.this.mProximitySensorMonitorBack != null) {
                        TouchScreenService.this.mProximitySensorMonitorBack.onPause();
                    }
                    TouchScreenService.this.TouchscreenLcdBacklightStateSet(this.mDisplayId, true);
                    if (TouchScreenService.EdgeRejectionConfigureSupport && TouchScreenService.this.mEdgeRejectionSensor != null) {
                        TouchScreenService.this.mSensorManager.registerListener(TouchScreenService.this.mEdgeRejectionSensorListner, TouchScreenService.this.mEdgeRejectionSensor, 3, TouchScreenService.this.mHandler);
                    }
                    if (displayId == 0) {
                        TouchScreenService.mainScreenOnStateGlobal = 1;
                    } else {
                        TouchScreenService.secondScreenOnStateGlobal = 1;
                    }
                    if (TouchScreenService.this.mGameGrearDataCollect != null) {
                        TouchScreenService.this.mGameGrearDataCollect.triggerUpdateWhenLcdChange(displayId, true, 2);
                    }
                    if (TouchScreenService.this.mAppTimeDataCollect != null) {
                        TouchScreenService.this.mAppTimeDataCollect.triggerUpdateWhenLcdChange(displayId, true, 3);
                    }
                    if (TouchScreenService.this.mGameContrlSettingsCollect != null) {
                        TouchScreenService.this.mGameContrlSettingsCollect.triggerUpdateWhenLcdChange(displayId, true, 4);
                    }
                } else {
                    if (TouchScreenService.this.mProximitySensorMonitorMain != null && TouchScreenService.mTouchFoldstate == 1 && (TouchScreenService.this.GetGesturesSwitchState(0) != 0 || TouchScreenService.this.mScreenclockSetting != 0)) {
                        TouchScreenService.this.mProximitySensorMonitorMain.onResume();
                        VSlog.i(TouchScreenService.TAG, "display off, main sensor resume");
                    }
                    if (TouchScreenService.this.mProximitySensorMonitorBack != null && TouchScreenService.mTouchFoldstate == 0 && (TouchScreenService.this.GetGesturesSwitchState(4096) != 0 || TouchScreenService.this.mScreenclockSetting != 0)) {
                        TouchScreenService.this.mProximitySensorMonitorBack.onResume();
                        VSlog.i(TouchScreenService.TAG, "display off, back sensor resume");
                    }
                    TouchScreenService.this.TouchscreenSetGestureBitmap();
                    TouchScreenService.this.TouchscreenLcdBacklightStateSet(this.mDisplayId, false);
                    if (TouchScreenService.EdgeRejectionConfigureSupport && TouchScreenService.this.mEdgeRejectionSensor != null) {
                        TouchScreenService.this.mSensorManager.unregisterListener(TouchScreenService.this.mEdgeRejectionSensorListner);
                        TouchScreenService.this.mEdgeRejectionConfigure.closeLcdHandler();
                    }
                    TouchScreenService.this.mPhoneStateSettings = DoubleClickDataCollect.resetPhoneStateSettingsWhenLcdOff();
                    TouchScreenService.this.mMultiTouchController.setState(this.mDisplayId, 31, TouchScreenService.this.mPhoneStateSettings);
                    TouchScreenService.this.mPhoneStateSettingsLast = TouchScreenService.this.mPhoneStateSettings;
                    if (displayId == 0) {
                        TouchScreenService.mainScreenOnStateGlobal = 0;
                    } else {
                        TouchScreenService.secondScreenOnStateGlobal = 0;
                    }
                    if (TouchScreenService.this.mGameGrearDataCollect != null) {
                        TouchScreenService.this.mGameGrearDataCollect.triggerUpdateWhenLcdChange(displayId, false, 2);
                    }
                    if (TouchScreenService.this.mAppTimeDataCollect != null) {
                        TouchScreenService.this.mAppTimeDataCollect.triggerUpdateWhenLcdChange(displayId, false, 3);
                    }
                    if (TouchScreenService.this.mGameContrlSettingsCollect != null) {
                        TouchScreenService.this.mGameContrlSettingsCollect.triggerUpdateWhenLcdChange(displayId, false, 4);
                    }
                }
                this.mDisplayOn = displayOn;
            }
        }

        private void updateRotationState(Display display) {
            int displayId;
            int screenState = display.getState();
            int rotation = getRotation(display);
            if (rotation == -1) {
                return;
            }
            if (!display.getUniqueId().contains(TouchScreenService.this.convertPhysicalIDToString()) && !display.getUniqueId().contains("secondary")) {
                return;
            }
            if (display.getUniqueId().contains("secondary")) {
                displayId = 4096;
            } else {
                displayId = 0;
            }
            if (TouchScreenService.DBG) {
                VSlog.d(TouchScreenService.TAG, "updateRotationState: mDisplayId =" + this.mDisplayId + " displayId = " + displayId + " rotation = " + rotation);
            }
            if (displayId != this.mDisplayId || screenState == 0) {
                return;
            }
            if ((TouchScreenService.this.PACKAGE_NAME == null || !TouchScreenService.this.PACKAGE_NAME.equals("com.touchscreen.vtstouchscreencheck")) && this.mDisplayRotation != rotation) {
                if (rotation == 1 || rotation == 3) {
                    TouchScreenService.this.TouchscreenAccStateSet(this.mDisplayId, rotation - 1);
                    EdgeRejectionConfigure edgeRejectionConfigure = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused2 = TouchScreenService.this.mEdgeRejectionConfigure;
                    edgeRejectionConfigure.setEdgeRejectionPara(2, 0, 0);
                    EdgeRejectionConfigure edgeRejectionConfigure2 = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused3 = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused4 = TouchScreenService.this.mEdgeRejectionConfigure;
                    edgeRejectionConfigure2.setEdgeSpecialPara(2, 0);
                } else if (rotation == 0 || rotation == 2) {
                    TouchScreenService.this.TouchscreenAccStateSet(this.mDisplayId, rotation + 1);
                    EdgeRejectionConfigure edgeRejectionConfigure3 = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused5 = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused6 = TouchScreenService.this.mEdgeRejectionConfigure;
                    edgeRejectionConfigure3.setEdgeRejectionPara(1, 0, 0);
                    EdgeRejectionConfigure edgeRejectionConfigure4 = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused7 = TouchScreenService.this.mEdgeRejectionConfigure;
                    EdgeRejectionConfigure unused8 = TouchScreenService.this.mEdgeRejectionConfigure;
                    edgeRejectionConfigure4.setEdgeSpecialPara(1, 0);
                }
                this.mDisplayRotation = rotation;
            }
        }

        public void setBrightness(String uniqueId, int brightness) throws IOException {
            Display display = getDisplayFromUnique(uniqueId);
            this.mBrightness = brightness;
            if (display != null) {
                updateDisplayState(display);
            }
        }

        public int getDisplayId() {
            return this.mDisplayId;
        }

        public DisplayMonitor(Context context, int displayId) throws IOException {
            this.mDisplayManager = (DisplayManager) context.getSystemService("display");
            this.mVivoDisplayStateManager = (VivoDisplayStateManager) context.getSystemService("vivo_display_state");
            this.mDisplayId = displayId;
            if (this.mDisplayManager == null || this.mVivoDisplayStateManager == null) {
                return;
            }
            Display display = getDisplayFromId(displayId);
            if (display != null) {
                updateDisplayState(display);
            } else {
                setDisplayOff(displayId);
            }
            HandlerThread ht = new HandlerThread("DisplayMonitor handler");
            ht.start();
            this.mDisplayManager.registerDisplayListener(this, new Handler(ht.getLooper()));
            this.mVivoDisplayStateManager.registerDisplayContentListener(this);
        }

        private void onProcessDisplayEvent(String event, int displayId) throws IOException {
            Display display = this.mDisplayManager.getDisplay(displayId);
            if (display == null) {
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "display is null, event:" + event + " displayId:" + displayId + " mDisplayId:" + this.mDisplayId);
                }
                setDisplayOff(displayId);
                return;
            }
            int procScreenState = display.getState();
            if (procScreenState == 2) {
            }
            VSlog.d(TouchScreenService.TAG, "procScreenState  :" + procScreenState + " mLastServiceSwitch :" + TouchScreenService.mLastServiceSwitch);
            if (TouchScreenService.mLastServiceSwitch == 1 && this.mlastDisplayState != procScreenState) {
                this.mlastDisplayState = procScreenState;
                if (procScreenState == 3 && TouchScreenService.mLastServicestate != 1) {
                    if (TouchScreenService.mTouchFoldstate == 1) {
                        TouchScreenService.this.mMultiTouchController.setState(0, 43, 1);
                    } else {
                        TouchScreenService.this.mMultiTouchController.setState(4096, 43, 1);
                    }
                    TouchScreenService.mLastServicestate = 1;
                } else if (procScreenState == 1 && TouchScreenService.mLastServicestate != 0) {
                    if (TouchScreenService.mTouchFoldstate == 1) {
                        TouchScreenService.this.mMultiTouchController.setState(0, 43, 0);
                    } else {
                        TouchScreenService.this.mMultiTouchController.setState(4096, 43, 0);
                    }
                    TouchScreenService.mLastServicestate = 0;
                }
            }
            updateRotationState(display);
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayRemoved(int displayId) throws IOException {
            onProcessDisplayEvent(DISPLAY_EVENT_REMOVE, displayId);
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayAdded(int displayId) throws IOException {
            onProcessDisplayEvent(DISPLAY_EVENT_ADD, displayId);
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayChanged(int displayId) throws IOException {
            onProcessDisplayEvent(DISPLAY_EVENT_CHANGED, displayId);
        }

        public void onDisplayContentChanged(int i, boolean z, String str, boolean z2) {
            int iConvertDisplayId = convertDisplayId(i);
            if (TouchScreenService.DBG) {
                VSlog.d(TouchScreenService.TAG, "display :" + iConvertDisplayId + " globalVisible:" + z + " module:" + str + " moduleVisible:" + z2);
            }
            if (iConvertDisplayId == this.mDisplayId && str.equals(NOTICEUP_MODULE_NAME) && this.mNoticeUpIconVisable != z2) {
                TouchScreenService.this.mMultiTouchController.setState(iConvertDisplayId, 7, z2 ? 1 : 0);
                this.mNoticeUpIconVisable = z2;
            }
        }

        public void onListenerRegistered(List<VivoDisplayModule> primaryDisplayContent, List<VivoDisplayModule> secondaryDisplayContent) {
        }

        private Display getDisplayFromId(int displayId) {
            if (4096 == displayId) {
                Display[] displays = this.mDisplayManager.getDisplays("android.hardware.display.category.ALL_INCLUDING_DISABLED");
                for (Display dsp : displays) {
                    if (dsp.getUniqueId().contains("secondary")) {
                        VSlog.d(TouchScreenService.TAG, "found second screen");
                        return dsp;
                    }
                }
                return null;
            }
            Display display = this.mDisplayManager.getDisplay(displayId);
            return display;
        }

        private Display getDisplayFromUnique(String uniqueId) {
            Display[] displays = this.mDisplayManager.getDisplays("android.hardware.display.category.ALL_INCLUDING_DISABLED");
            Display sDisplay = null;
            int length = displays.length;
            int i = 0;
            while (true) {
                if (i >= length) {
                    break;
                }
                Display display = displays[i];
                if (!display.getUniqueId().equals(uniqueId)) {
                    i++;
                } else {
                    sDisplay = display;
                    break;
                }
            }
            if (sDisplay == null) {
                VSlog.e(TouchScreenService.TAG, " not found matched display , unique: " + uniqueId);
            }
            return sDisplay;
        }
    }

    private void InitOrientationEventListener(Context context) {
        VSlog.d(TAG, "OrientationEventListener init !!!!!!!!!!!!!!!!!!!!!");
        this.mOrientationEventListener = new OrientationEventListener(context, 3) { // from class: com.vivo.services.touchscreen.TouchScreenService.17
            @Override // android.view.OrientationEventListener
            public void onOrientationChanged(int orientation) {
                int tempLandscape;
                int mOrientation = 0;
                if (orientation == -1) {
                    return;
                }
                if (orientation <= 0 || orientation >= 20) {
                    if (orientation <= 20 || orientation >= 160) {
                        if (orientation <= 160 || orientation >= 200) {
                            if (orientation > 200 && orientation < 340) {
                                mOrientation = 2;
                            } else if (orientation > 340 && orientation < 360) {
                                mOrientation = 1;
                            }
                        } else {
                            mOrientation = 1;
                        }
                    } else {
                        mOrientation = 2;
                    }
                } else {
                    mOrientation = 1;
                }
                if (mOrientation == 2) {
                    tempLandscape = 0;
                } else {
                    tempLandscape = 1;
                }
                if (TouchScreenService.this.mLandscape != tempLandscape) {
                    VSlog.i(TouchScreenService.TAG, "OrientationListener landscape " + tempLandscape + " orientation: " + orientation);
                    TouchScreenService.this.mLandscape = tempLandscape;
                }
                if (TouchScreenService.this.mLandscape == 1 && TouchScreenService.this.mLastCameraLandscape != 1) {
                    VSlog.i(TouchScreenService.TAG, "camera force normal portrait!");
                    TouchScreenService.this.touchScreenSetCameraLandscape(TouchScreenService.this.mLandscape);
                }
            }
        };
    }

    public void BatteryTempGet(int batteryTemp) {
        int mBatteryTemp = batteryTemp / 10;
        if (!this.tempInit) {
            this.maxBatteryTemp = mBatteryTemp;
            this.minBatteryTemp = mBatteryTemp;
            this.tempInit = true;
        }
        if (mBatteryTemp >= this.maxBatteryTemp) {
            this.maxBatteryTemp = mBatteryTemp;
        }
        if (mBatteryTemp <= this.minBatteryTemp) {
            this.minBatteryTemp = mBatteryTemp;
        }
        if (Math.abs(this.lastBatteryTemp - mBatteryTemp) >= 2) {
            VSlog.i(TAG, "battery temp, last:" + this.lastBatteryTemp + " new:" + mBatteryTemp);
            this.mMultiTouchController.setStateForAll(34, mBatteryTemp);
            this.lastBatteryTemp = mBatteryTemp;
        }
    }

    public void setDisplayStateWhenServiceLoad() throws IOException {
        if (isDoubleScreenProject() || doubleScreenSupport) {
            DisplayManagerInternal mdisplayManagerInternal = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
            int devicestate = mdisplayManagerInternal.getDeviceState();
            VSlog.i(TAG, "device fold state is " + devicestate);
            if (devicestate == 0) {
                TouchscreenLcdBacklightStateSet(0, false);
            } else if (devicestate == 1) {
                TouchscreenLcdBacklightStateSet(4096, false);
            }
        }
    }

    public TouchScreenService(Context context) throws ExecutionException, JSONException, InterruptedException, TimeoutException, NumberFormatException, IOException {
        this.mPhysicalDisplayManager = null;
        this.mSpsSwitch = false;
        this.mFactorySwitch = false;
        this.mForceDisable = false;
        this.mTouchScreenDeviceType = null;
        this.oscTrimSupport = 0;
        this.isHolsterSensorAlive = false;
        VSlog.i(TAG, "BBKTouchScreenService Service");
        this.mContext = context;
        this.mBatteryManager = (BatteryManager) this.mContext.getSystemService("batterymanager");
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mDisplayManager = (DisplayManager) this.mContext.getSystemService("display");
        this.mProximitySensor = this.mSensorManager.getDefaultSensor(8);
        InitOrientationEventListener(context);
        ((TelephonyManager) context.getSystemService("phone")).listen(this.mPhoneStateListener, 32);
        VSlog.d(TAG, "vivo touch common code v2");
        PCshareTouchSupport = isCurFuncSupport(1);
        charGestureSupport = isCurFuncSupport(2);
        boolean z = TouchScreenHalInterface.isSupportAidl;
        this.mMultiTouchController = new MultiTouchController();
        this.mHandler = this.mMultiTouchController.mTouchCntlHandler;
        this.mWriteHandler = this.mMultiTouchController.mTouchWriteNodeHandler;
        this.last_service_pm = (PowerManager) this.mContext.getSystemService("power");
        this.mGameGrearDataCollect = new AppInfoCollectController("GameGrears", AonServiceController.CMD_HIDL_AON_ENROLL_SUCCESS, this.mHandler, doubleScreenSupport);
        this.mAppTimeDataCollect = new AppInfoCollectController("AppTimes", 10043, this.mHandler, doubleScreenSupport);
        this.mGameContrlSettingsCollect = new AppInfoCollectController("GameContrlSettings", 10039, this.mHandler, doubleScreenSupport);
        this.mRadioBandSwitch = new RadioBandSwitch();
        this.mKeyboardHallSensorManager = new HallSensorManager();
        this.mKeyboardHallSensorManager.registerHallSensor(66581, false);
        this.mHallSensorManager = new HallSensorManager();
        int isHolsterEnable = Settings.Global.getInt(this.mContext.getContentResolver(), HOLSTER_OPERATION_SWITCH, 0);
        if (isHolsterEnable == 1) {
            this.mHallSensorManager.registerHallSensor(SENSOR_TYPE_HALL_SWITCH, true);
            this.isHolsterSensorAlive = true;
        }
        this.mEdgeRejectionConfigure = new EdgeRejectionConfigure();
        this.mEdgeRejectionConfigure.SetRejectionVersionToDriver();
        this.mEdgeRejectionConfigure.setEdgeRejectionParaToDriverXml(null);
        updateFwLcmidFromDriver(0);
        if (doubleScreenSupport) {
            updateFwLcmidFromDriver(4096);
        }
        VSlog.i(TAG, "main FW and lcmid  " + this.mFirmwareVersion[0] + this.mLcmid[0]);
        VSlog.i(TAG, "second FW and lcmid  " + this.mFirmwareVersion[1] + this.mLcmid[1]);
        VSlog.d(TAG, "mRefreshRateListener register");
        this.mPhysicalDisplayManager = PhysicalDisplayManager.getInstance();
        this.mRefreshRateListener = new RefreshRateListener(this.mHandler);
        this.mMainDisplayMonitor = new DisplayMonitor(context, 0);
        if (isDoubleScreenProject() || doubleScreenSupport) {
            this.mSecondDisplayMonitor = new DisplayMonitor(context, 4096);
        }
        setupNetlinkService();
        RegisterProxmityListener();
        this.mFactorySwitch = SystemProperties.get(LcmProperty.FACTORY_MODE, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
        VSlog.d(TAG, "mFactorySwitch:" + this.mFactorySwitch);
        if (this.mFactorySwitch) {
            this.mMultiTouchController.setStateForAll(18, 1);
        }
        this.mForceDisable = SystemProperties.get("ro.vivo.secscreen", VivoMultiLandsConstants.CLIENT_ENABLE).equalsIgnoreCase("disable");
        VSlog.d(TAG, "mForceDisable:" + this.mForceDisable);
        if (this.mForceDisable) {
            this.mMultiTouchController.setState(4096, 22, 1);
        }
        touchScreenSupportHighRateMode();
        touchScreenGetHigtRateList();
        waterScenePackageName = touchScreenGetWaterSceneList();
        TouchscreenSetGestureBitmap();
        TouchscreenSetScreenClock();
        updateFaceEnableSwitch();
        this.mTouchScreenDeviceType = FtDeviceInfo.getDeviceType();
        PowerManager powerManager = (PowerManager) context.getSystemService("power");
        this.mWakeLock = powerManager.newWakeLock(1, "TouchscreenSensor");
        this.mSettingsObserver = new SettingsObserver(context);
        if (DBG) {
            VSlog.d(TAG, "end !!!!!!!!!!!!!!!!!!!!!");
        }
        IntentFilter filter = new IntentFilter();
        filter.addAction(HALL_LOCK_BROADCAST_ACTION);
        filter.addAction(HALL_UNLOCK_BROADCAST_ACTION);
        filter.addAction("intent.action.super_power_save_send");
        filter.addAction(ACTION_FM_RECORDING_STATUS);
        filter.addAction(ACTION_INPUT_METHOD_STATUS);
        filter.addAction("android.intent.action.HEADSET_PLUG");
        filter.addAction("vivo.intent.action.VIVO_SCREEN_SHOT");
        this.mContext.registerReceiver(this.mHallLockReceiver, filter, 2);
        this.mSpsSwitch = SystemProperties.getBoolean("sys.super_power_save", false);
        if (DBG) {
            VSlog.d(TAG, "construct function called !!!!!!!!!!!!!!!!!!!!!");
        }
        mIActivityManager = ActivityManagerNative.getDefault();
        if (EdgeRejectionConfigureSupport) {
            this.video_package_names.add(PivotConstant.PKG_IQIYI);
            this.video_package_names.add(PivotConstant.PKG_QQ_LIVE);
            this.video_package_names.add("com.ss.android.article.video");
            this.video_package_names.add("com.youku.phone");
            this.video_package_names.add("com.hunantv.imgo.activity");
            this.video_package_names.add("com.babycloud.hanju");
            this.mEdgeRejectionConfigure.UpdateVideoPackageNamesFromCfg();
        }
        getAppListFile(etc_file);
        InitGamePackageNamesList();
        registerProcessObserver();
        if (!this.mBatteryManager.isCharging()) {
            this.mMultiTouchController.setStateForAll(4, 0);
        } else {
            this.mMultiTouchController.setStateForAll(4, 1);
        }
        this.mMultiTouchController.setStateForAll(10, 0);
        if (this.mMainDisplayMonitor != null) {
            int enable = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIRTUAL_KEY_GESTURE, 0, -2);
            this.mMultiTouchController.setState(this.mMainDisplayMonitor.getDisplayId(), 14, enable);
            if (enable == 1) {
                this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(VK_LONGPRESS), false, this.mVkLongpressObserver, -1);
                this.mMultiTouchController.setState(this.mMainDisplayMonitor.getDisplayId(), 15, Settings.System.getIntForUser(this.mContext.getContentResolver(), VK_LONGPRESS, 0, -2));
            } else {
                this.mContext.getContentResolver().unregisterContentObserver(this.mVkLongpressObserver);
                this.mMultiTouchController.setState(this.mMainDisplayMonitor.getDisplayId(), 15, 0);
            }
        }
        setPenLinkState();
        setDisplayStateWhenServiceLoad();
        setCardSlideHeightAreaToDriver();
        this.mTouchScreenConfigInfo = new touchScreenConfigInfo();
        setupVivoReceiver();
        DeviceStateManager deviceStateManager = (DeviceStateManager) context.getSystemService(DeviceStateManager.class);
        VSlog.i(TAG, "device type: " + this.mTouchScreenDeviceType);
        if ("flip".equals(this.mTouchScreenDeviceType) || "foldable".equals(this.mTouchScreenDeviceType)) {
            deviceStateManager.registerCallback(new HandlerExecutor(this.mHandler), new FoldListener());
        }
        startFWfileObserverWorking();
        this.lastFingerPirntRect = new Rect();
        if (overseaVcodeReportFlag) {
            TouchVcodeAlarm.addEventIdToArray(10012);
            TouchVcodeAlarm.addEventIdToArray(10039);
        }
        TouchVcodeAlarm.addEventIdToArray(AonServiceController.CMD_HIDL_AON_ENROLL_SUCCESS);
        TouchVcodeAlarm.addEventIdToArray(10043);
        TouchVcodeAlarm.startAlarm(this.mContext, this.mHandler);
        this.mSwitchConfigParser = new SwitchConfigurationParser();
        this.mSideSimple = new SideSimple(context);
        TouchEventListener(context);
        this.oscTrimSupport = touchScreenSupportOscTrim();
        gameWatchTgpaLog(context);
    }

    private void gameWatchTgpaLog(Context context) throws ExecutionException, InterruptedException, TimeoutException, NumberFormatException {
        String str1 = TouchScreenHalInterface.touchScreenGetDevicesInfo(0, "vts-gamewatch-tgpa-log");
        int result = 0;
        try {
            result = Integer.parseInt(str1);
            VSlog.i(TAG, "vts-gamewatch-tgpa-log: " + str1 + " result: " + result);
        } catch (NumberFormatException e) {
            VSlog.e(TAG, "get vts-gamewatch-tgpa-log err");
        }
        if (result == 1) {
            this.mVtsTgpaLog = new VtsTgpaLog(context);
            GameOptManager.addGameSdkInfoListener(new GameOptManager.GameSdkInfoListener() { // from class: com.vivo.services.touchscreen.TouchScreenService.18
                @Override // com.vivo.services.rms.GameOptManager.GameSdkInfoListener
                public void onGameSdkInfoChange(String pkg, int pid, int event, String value) throws NumberFormatException {
                    String battleStateValue;
                    if (!Arrays.asList(TouchScreenService.this.sdk_game_list).contains(pkg) || event != 2) {
                        return;
                    }
                    try {
                        JSONObject obj = new JSONObject(value);
                        if (obj.has(TouchScreenService.GAMEWATCH_INFO_GET_USER_ID_CMD)) {
                            TouchScreenService.this.sdkUserKey = obj.getString(TouchScreenService.GAMEWATCH_INFO_GET_USER_ID_CMD);
                            VSlog.i(TouchScreenService.TAG, "47,onGameSdkInfoChange sdkUserKey:" + TouchScreenService.this.sdkUserKey + " " + pkg + "_" + pid + " " + event + " " + value);
                        } else if (obj.has(TouchScreenService.GAMEWATCH_INFO_GET_LOG_SWITCH_CMD)) {
                            String logSwitchValue = obj.optString(TouchScreenService.GAMEWATCH_INFO_GET_LOG_SWITCH_CMD, null);
                            if (logSwitchValue != null) {
                                TouchScreenService.this.sdkLogSwitch = logSwitchValue.equals("true");
                                VSlog.i(TouchScreenService.TAG, "46, onGameSdkInfoChange sdkLogSwitch:" + TouchScreenService.this.sdkLogSwitch + " " + pkg + "_" + pid + " " + event + " " + value);
                            }
                        } else if (obj.has("4") && (battleStateValue = obj.optString("4", null)) != null) {
                            try {
                                int battleState = Integer.parseInt(battleStateValue);
                                TouchScreenService.this.sdkBattleState = battleState == 7;
                                VSlog.i(TouchScreenService.TAG, "4,onGameSdkInfoChange sdkBattleState:" + TouchScreenService.this.sdkBattleState + " " + pkg + "_" + pid + " " + event + " " + value);
                            } catch (NumberFormatException e2) {
                                VSlog.e(TouchScreenService.TAG, "Invalid integer value for battle state: " + battleStateValue);
                            }
                        }
                        int tgpaLogStart = 0;
                        if (TouchScreenService.this.sdkUserKey != null && TouchScreenService.this.sdkLogSwitch && TouchScreenService.this.sdkBattleState) {
                            tgpaLogStart = 1;
                        }
                        if (tgpaLogStart == TouchScreenService.this.lastTgpaLogStart) {
                            return;
                        }
                        try {
                            if (tgpaLogStart == 1) {
                                VSlog.i(TouchScreenService.TAG, "startTgpaLog...");
                                TouchScreenService.this.mVtsTgpaLog.startTgpaLog(pkg, TouchScreenService.this.sdkUserKey);
                            } else {
                                VSlog.i(TouchScreenService.TAG, "stopTgpaLog...");
                                TouchScreenService.this.mVtsTgpaLog.stopTgpaLog(pkg, TouchScreenService.this.sdkUserKey);
                            }
                            TouchScreenService.this.lastTgpaLogStart = tgpaLogStart;
                        } catch (Exception e3) {
                            VSlog.e(TouchScreenService.TAG, "tgpaTest, error!");
                        }
                    } catch (JSONException e4) {
                        VSlog.e(TouchScreenService.TAG, "gamewatch value json parse error:" + value);
                    }
                }
            });
        }
    }

    private void updateFwLcmidFromDriver(int displayid) {
        VSlog.i(TAG, "updateFwLcmidFromDriver  id = " + displayid);
        int index = displayid == 0 ? 0 : 1;
        this.mFirmwareVersion[index] = TouchScreenHalInterface.vtsSysFileRead(index, "version").replaceAll("[\\r\\n]", "");
        this.mLcmid[index] = TouchScreenHalInterface.vtsSysFileRead(index, "properties/lcmid").replaceAll("[\\r\\n]", "");
        if (this.mGameContrlSettingsCollect != null) {
            this.mGameContrlSettingsCollect.updatePannelInfo(displayid, this.mFirmwareVersion[index], this.mLcmid[index]);
        }
        if (this.mAppTimeDataCollect != null) {
            this.mAppTimeDataCollect.updatePannelInfo(displayid, this.mFirmwareVersion[index], this.mLcmid[index]);
        }
        if (this.mGameGrearDataCollect != null) {
            this.mGameGrearDataCollect.updatePannelInfo(displayid, this.mFirmwareVersion[index], this.mLcmid[index]);
        }
    }

    private void setupNetlinkService() throws ExecutionException, InterruptedException, TimeoutException {
        File file = new File("/dev/vts_netlink");
        if (file.exists()) {
            overseaVcodeReportFlag = true;
            String count = TouchScreenHalInterface.touchScreenSysFileRead("tp_count");
            try {
                VtsVcdInjector.getInstance().initVtsVcdFeatures(Integer.parseInt(count.trim()), this.mContext);
                return;
            } catch (NumberFormatException e) {
                VLog.i(TAG, "/sys/touchscreen/tp_count is not number!");
                VtsVcdInjector.getInstance().initVtsVcdFeatures(1, this.mContext);
                return;
            }
        }
        VLog.i(TAG, "not support netlink service!");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isScreenLocked(Context context) {
        KeyguardManager keyguardManager = (KeyguardManager) context.getSystemService("keyguard");
        return keyguardManager.isKeyguardLocked();
    }

    private void setupVivoReceiver() {
        this.mVivoBroadcastReceiver = new BroadcastReceiver() { // from class: com.vivo.services.touchscreen.TouchScreenService.19
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                try {
                    String action = intent.getAction();
                    if (TouchScreenService.DBG) {
                        VSlog.d(TouchScreenService.TAG, "setupVivoReceiver action:" + action);
                    }
                    if (!action.equals("com.vivo.daemonService.unifiedconfig.update_finish_broadcast_VTSG")) {
                        if (action.equals("com.vivo.battlemode.touchscreen")) {
                            int state = ((Integer) intent.getExtra("state", 0)).intValue();
                            if (state == 0) {
                                if (TouchScreenService.DBG) {
                                    VSlog.d(TouchScreenService.TAG, "Exit game mode");
                                }
                                TouchScreenService.this.SetAppName("VivoGameMode:0".getBytes());
                            } else if (state == 1) {
                                if (TouchScreenService.DBG) {
                                    VSlog.d(TouchScreenService.TAG, "Enter game mode");
                                }
                                TouchScreenService.this.SetAppName("VivoGameMode:1".getBytes());
                            }
                            return;
                        }
                        if (action.equals(TouchScreenService.ACTION_VIRTUAL_KEY_STATUS)) {
                            VSlog.d(TouchScreenService.TAG, "virtual key to active action \n");
                            int virtualkeyStatus = intent.getIntExtra(MTKMFRCController.CALLBACK_TAG_STATUS, 0);
                            if (virtualkeyStatus == 1) {
                                if (TouchScreenService.DBG) {
                                    VSlog.d(TouchScreenService.TAG, "virtual key on\n");
                                }
                                TouchScreenService.this.mMultiTouchController.setStateForAll(21, 1);
                            } else if (virtualkeyStatus == 0) {
                                if (TouchScreenService.DBG) {
                                    VSlog.d(TouchScreenService.TAG, "virtual key off\n");
                                }
                                TouchScreenService.this.mMultiTouchController.setStateForAll(21, 0);
                            }
                            return;
                        }
                        if (action.equals("android.intent.action.USER_SWITCHED")) {
                            if (TouchScreenService.DBG) {
                                VSlog.d(TouchScreenService.TAG, "ACTION USER SWITCHED!,need reget settings \n");
                            }
                            TouchScreenService.this.mHandler.obtainMessage(1, 0, 0).sendToTarget();
                            return;
                        }
                        if (action.equals("android.intent.action.BATTERY_CHANGED")) {
                            int PlugState = intent.getIntExtra("plugged", 0);
                            if (PlugState == 0 || PlugState == 3 || PlugState == 5 || PlugState == 7) {
                                VSlog.d(TouchScreenService.TAG, "ACTION_BATTERY_CHANGED! charge disconnected!\n");
                            }
                            if (PlugState == 1 || PlugState == 2 || PlugState == 6) {
                                PlugState = 1;
                                VSlog.d(TouchScreenService.TAG, "ACTION_BATTERY_CHANGED! usb charge!\n");
                            }
                            if (PlugState == 4) {
                                VSlog.d(TouchScreenService.TAG, "ACTION_BATTERY_CHANGED! wireless charge!\n");
                            }
                            TouchScreenService.this.mMultiTouchController.setStateForAll(4, PlugState);
                            int batteryTemperature = intent.getIntExtra("temperature", 0);
                            TouchScreenService.this.BatteryTempGet(batteryTemperature);
                            return;
                        }
                        if (action.equals(TouchScreenService.ACTION_OPEN_IME_PAD) && TouchScreenService.LastDrawingBoardFlag == 0) {
                            VSlog.d(TouchScreenService.TAG, "OPEN_IME broadcast received");
                            TouchScreenService.this.mMultiTouchController.setStateForAll(36, 2);
                            VSlog.d(TouchScreenService.TAG, "ime_hand is opened");
                            return;
                        }
                        if (action.equals(TouchScreenService.ACTION_CLOSE_IME_PAD) && TouchScreenService.LastDrawingBoardFlag == 0) {
                            VSlog.d(TouchScreenService.TAG, "CLOSE_IME broadcast received");
                            TouchScreenService.this.mMultiTouchController.setStateForAll(36, 0);
                            VSlog.d(TouchScreenService.TAG, "ime_hand is close");
                            return;
                        }
                        if (action.equals("android.intent.action.SCREEN_ON")) {
                            if (TouchScreenService.this.isScreenLocked(TouchScreenService.this.mContext)) {
                                TouchScreenService.this.mMultiTouchController.setStateForAll(40, 1);
                                TouchScreenService.lastSetWaterSceneFlag = 1;
                                TouchScreenService.this.mMultiTouchController.setStateForAll(45, 1);
                                TouchScreenService.mLastSetScreenLockedFlag = 1;
                                return;
                            }
                            return;
                        }
                        if (action.equals("android.intent.action.USER_PRESENT")) {
                            if (1 == TouchScreenService.lastSetWaterSceneFlag) {
                                TouchScreenService.this.mMultiTouchController.setStateForAll(40, 0);
                                TouchScreenService.lastSetWaterSceneFlag = 0;
                            }
                            TouchScreenService.this.mMultiTouchController.setStateForAll(45, 0);
                            TouchScreenService.mLastSetScreenLockedFlag = 0;
                            return;
                        }
                        if (action.equals("android.intent.action.BOOT_COMPLETED")) {
                            TouchScreenService.this.last_service_pm.addLastModeStatusListener(TouchScreenService.this.mContext.getMainExecutor(), new OnLastModeStatusListener() { // from class: com.vivo.services.touchscreen.TouchScreenService.19.1
                                public void onLastModeStatusChanged(int status, int KeepTime) {
                                    TouchScreenService.mLastServiceSwitch = status;
                                    VSlog.i(TouchScreenService.TAG, "LastModeStatus:" + status);
                                    if (status != 1) {
                                        TouchScreenService.this.mMultiTouchController.setStateForAll(43, 0);
                                    }
                                }
                            });
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        };
        this.mVivoIntentFilter = new IntentFilter();
        this.mVivoIntentFilter.addAction("com.vivo.daemonService.unifiedconfig.update_finish_broadcast_VTSG");
        this.mVivoIntentFilter.addAction("android.intent.action.BOOT_COMPLETED");
        this.mVivoIntentFilter.addAction("com.vivo.battlemode.touchscreen");
        this.mVivoIntentFilter.addAction("android.intent.action.ACTION_POWER_CONNECTED");
        this.mVivoIntentFilter.addAction("android.intent.action.ACTION_POWER_DISCONNECTED");
        this.mVivoIntentFilter.addAction("com.android.camera.ACTION_OPEN_CAMERA");
        this.mVivoIntentFilter.addAction("com.android.camera.ACTION_CLOSE_CAMERA");
        this.mVivoIntentFilter.addAction(ACTION_WHITELIST_CLOSE_CAMERA);
        this.mVivoIntentFilter.addAction(ACTION_VIRTUAL_KEY_STATUS);
        this.mVivoIntentFilter.addAction("android.intent.action.USER_SWITCHED");
        this.mVivoIntentFilter.addAction("android.intent.action.BATTERY_CHANGED");
        this.mVivoIntentFilter.addAction(ACTION_OPEN_IME_PAD);
        this.mVivoIntentFilter.addAction(ACTION_CLOSE_IME_PAD);
        this.mVivoIntentFilter.addAction("android.intent.action.SCREEN_ON");
        this.mVivoIntentFilter.addAction("android.intent.action.USER_PRESENT");
        this.mContext.registerReceiver(this.mVivoBroadcastReceiver, this.mVivoIntentFilter, 2);
        this.mContext.registerReceiver(this.mCamereaReceiver, this.mVivoIntentFilter, 2);
        for (int i = 0; i < SystemGesturesSettings.length; i++) {
            this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(SystemGesturesSettings[i]), false, this.mSmartWakeObserver, -1);
            if (PEN_GESTURE_NOTE_SWITCH == SystemGesturesSettings[i]) {
                this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor(SystemGesturesSettings[i]), false, this.mSmartWakeObserver, -1);
            }
        }
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("is_game_mode"), false, this.mGameModeObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("current_game_package"), false, this.mGameModeObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor("is_game_space"), false, this.mGameModeObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(GAME_HIGH_REPORT_RATE), false, this.mGameModeObserver, -1);
        if (!OverseasFlag) {
            this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(GAME_BATTLE_STATE), false, this.mGameModeObserver, -1);
        }
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(VIRTUAL_KEY_GESTURE), false, this.mVirtualKeyObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(SCREEN_CLOCK_SWITCH), false, this.mScreenClockSupportObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(SCREEN_CLOCK_REPORT_ABS_SWITCH), false, this.mScreenClockReportObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(VIRTUAL_GAMEKEY), false, this.mVirtualGameKeyObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(BBK_SCREEN_DISABLE_CARD_SLIDE_SETTING), false, this.mCardSlideObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor("stylus_connect_state"), false, this.mPenLinkObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(BBK_SCREEN_DISABLE_CARD_SLIDE_HEIGHT_AREA), false, this.mCardSlideHeightAreaObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(INPUT_METHOD_STATE), false, this.mInputMethodObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(EASY_SHARE_FORCE_BRIGHTNESS_OFF), false, this.mEasyShareForceBrightnessOffStateObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor("face_unlock_keyguard_enabled"), false, this.mFaceDetecSwitchObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(GAME_PARA_ADJUST), false, this.mGameModeObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor(SGAME_MAP_COORDINATE), false, this.mGameModeObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor(GAME_MEMC_REQUEST_RATE), false, this.mGameModeObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(PEM_IN_SLEEPMODE), false, this.mSleepModeObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor(HOLSTER_OPERATION_SWITCH), false, this.mHolsterOperationObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(GAME_TOUCH_AREA_SETTING), false, this.mGameModeObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(IN_MULTI_WINDOW), false, this.mGameModeObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor(PUBG_SMALL_MAP), false, this.mGameModeObserver, -1);
    }

    private void readXml() {
        new Thread() { // from class: com.vivo.services.touchscreen.TouchScreenService.20
            @Override // java.lang.Thread, java.lang.Runnable
            public void run() {
                try {
                    TouchScreenService.this.getConfig("content://com.vivo.daemonservice.unifiedconfigprovider/configs", "VTSG", "1", "v1.0", "vivotsgwzryswitch");
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }.run();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getConfig(String uri, String moduleName, String type, String version, String identifier) {
        ContentResolver resolver = this.mContext.getContentResolver();
        String[] selectionArgs = {moduleName, type, version, identifier};
        Cursor cursor = null;
        try {
            try {
                cursor = resolver.query(Uri.parse(uri), null, null, selectionArgs, null);
                if (cursor != null) {
                    cursor.moveToFirst();
                    if (cursor.getCount() > 0) {
                        while (!cursor.isAfterLast()) {
                            cursor.getString(cursor.getColumnIndex(VivoDragDropReport.REPORT_ID_KEY));
                            cursor.getString(cursor.getColumnIndex("identifier"));
                            cursor.getString(cursor.getColumnIndex("fileversion"));
                            byte[] filecontent = cursor.getBlob(cursor.getColumnIndex("filecontent"));
                            String applists = new String(filecontent, "UTF-8");
                            if (DBG) {
                                VSlog.d(TAG, "getConfig VivoFakeWifiState.xml:\n  " + applists);
                            }
                            StringReader reader = new StringReader(applists);
                            updateWzrySwitch(reader);
                            cursor.moveToNext();
                        }
                    } else if (DBG) {
                        VSlog.d(TAG, "getConfig nodata");
                    }
                }
                if (cursor == null) {
                    return;
                }
            } catch (Exception e) {
                VSlog.d(TAG, "getConfig error:" + e);
                if (0 == 0) {
                    return;
                }
            }
            cursor.close();
        } catch (Throwable th) {
            if (0 != 0) {
                cursor.close();
            }
            throw th;
        }
    }

    private void updateWzrySwitch(StringReader reader) throws XmlPullParserException, IOException {
        if (DBG) {
            VSlog.d(TAG, "updateWzrySwitch start");
        }
        try {
            XmlPullParser parser = Xml.newPullParser();
            parser.setInput(reader);
            for (int eventType = parser.getEventType(); eventType != 1; eventType = parser.next()) {
                switch (eventType) {
                    case 0:
                        this.wzrySwitch = false;
                        break;
                    case 2:
                        String name = parser.getName();
                        if (name.equalsIgnoreCase("item")) {
                            String wzrySetting = parser.nextText();
                            if (wzrySetting.contains("1")) {
                                this.wzrySwitch = true;
                                SetAppName("twzrySwitch".getBytes());
                                if (DBG) {
                                    VSlog.d(TAG, "wzrySwitch is seteing to true");
                                }
                            } else {
                                this.wzrySwitch = false;
                                SetAppName("fwzrySwitch".getBytes());
                                if (DBG) {
                                    VSlog.d(TAG, "wzrySwitch is seteing to false");
                                }
                            }
                            break;
                        }
                        break;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (DBG) {
            VSlog.d(TAG, "updateWzrySwitch end");
        }
    }

    public boolean CheckGameBattleState(String cur_package) {
        String localSerial = FtBuild.getProductSeries();
        if (localSerial.contains(IQOO_PRODUCT_SERIALS)) {
            for (int i = 0; i < this.no_battle_state_list.length; i++) {
                if (this.no_battle_state_list[i].equals(cur_package)) {
                    VSlog.d(TAG, "find NeedSetGameBattle app package : " + cur_package);
                    return false;
                }
            }
        }
        for (int i2 = 0; i2 < this.app_package_list_for_test.size(); i2++) {
            if (this.app_package_list_for_test.get(i2).equals(cur_package)) {
                VSlog.d(TAG, "find NeedSetGameBattle app package : " + cur_package);
                return false;
            }
        }
        return true;
    }

    public boolean CheckGameHighState() {
        String pkg = Settings.Secure.getString(this.mContext.getContentResolver(), "current_game_package");
        String vince = Settings.Secure.getString(this.mContext.getContentResolver(), VivoColorManagerService.VIVO_DEVICE_MODE);
        if (vince != null && pkg != null && "vince".equals(vince)) {
            for (int i = 0; i < this.vinci_game_list.length; i++) {
                if (this.vinci_game_list[i].equals(pkg)) {
                    return false;
                }
            }
            return true;
        }
        return true;
    }

    public void set_high_rate_state_to_driver() throws IOException {
        if (this.setHighRateFromGameCube || !CheckGameHighState()) {
            return;
        }
        if (this.isHighReportFromArry || this.isHighReportFromBox) {
            if (this.oscTrimSupport == 1) {
                writeSysLcmNode("panel_info", "osc_trim=1");
            }
            if (!this.hasGameBattleState || OverseasFlag) {
                this.mMultiTouchController.setStateForAll(29, 1);
            }
            if (this.isSupportMutiRate > 0 && OverseasFlag) {
                this.mMultiTouchController.setStateForAll(28, this.isSupportMutiRate);
                return;
            } else {
                this.mMultiTouchController.setStateForAll(28, 1);
                return;
            }
        }
        this.mMultiTouchController.setStateForAll(28, 0);
        if (!this.hasGameBattleState || OverseasFlag) {
            this.mMultiTouchController.setStateForAll(29, 0);
        }
        if (this.oscTrimSupport == 1) {
            writeSysLcmNode("panel_info", "osc_trim=0");
        }
    }

    public void get_special_game_app_flag(String cur_package) throws IOException {
        if (this.game_package_list.size() == 0) {
            return;
        }
        int i = 0;
        while (true) {
            if (i >= this.game_package_list.size()) {
                break;
            }
            if (!this.game_package_list.get(i).equals(cur_package)) {
                i++;
            } else {
                VSlog.d(TAG, "find matched special game package : " + cur_package);
                this.isHighReportFromArry = true;
                break;
            }
        }
        if (i == this.game_package_list.size() && !this.gameInFromBox) {
            this.isHighReportFromArry = false;
        }
        this.hasGameBattleState = CheckGameBattleState(cur_package);
        set_high_rate_state_to_driver();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void drawingBoardFlag(String cur_package) {
        if (this.DrawingPackageName.length == 0) {
            return;
        }
        int i = 0;
        while (true) {
            if (i >= this.DrawingPackageName.length) {
                break;
            }
            if (!this.DrawingPackageName[i].equals(cur_package)) {
                i++;
            } else {
                VSlog.d(TAG, "find matched drawing board game package : " + cur_package);
                this.mMultiTouchController.setStateForAll(36, 1);
                LastDrawingBoardFlag = 1;
                break;
            }
        }
        if (i == this.DrawingPackageName.length && 1 == LastDrawingBoardFlag) {
            this.mMultiTouchController.setStateForAll(36, 0);
            LastDrawingBoardFlag = 0;
        }
    }

    public String[] touchScreenGetWaterSceneList() throws IOException {
        File listFile;
        String res = "";
        InputStream inputStream = null;
        InputStreamReader inputReader = null;
        try {
            try {
                try {
                    try {
                        listFile = new File(waterScenePackageFile);
                    } catch (FileNotFoundException e) {
                        VSlog.e(TAG, "package list not found");
                        if (inputStream != null) {
                            try {
                                inputStream.close();
                            } catch (IOException e2) {
                                e2.printStackTrace();
                            }
                        }
                        if (inputReader != null) {
                            inputReader.close();
                        }
                    } catch (IOException e3) {
                        VSlog.d(TAG, "/system/etc/high_rate_package_list.json read exception, " + e3.getMessage());
                        if (inputStream != null) {
                            try {
                                inputStream.close();
                            } catch (IOException e4) {
                                e4.printStackTrace();
                            }
                        }
                        if (inputReader != null) {
                            inputReader.close();
                        }
                    }
                } catch (JSONException e5) {
                    VSlog.e(TAG, "json list err");
                    if (inputStream != null) {
                        try {
                            inputStream.close();
                        } catch (IOException e6) {
                            e6.printStackTrace();
                        }
                    }
                    if (inputReader != null) {
                        inputReader.close();
                    }
                }
            } catch (IOException e7) {
                e7.printStackTrace();
            }
            if (!listFile.exists()) {
                if (0 != 0) {
                    try {
                        inputStream.close();
                    } catch (IOException e8) {
                        e8.printStackTrace();
                    }
                }
                if (0 != 0) {
                    inputReader.close();
                }
                VSlog.i(TAG, "list: " + res);
                return new String[0];
            }
            inputStream = new FileInputStream(listFile);
            inputReader = new InputStreamReader(inputStream);
            StringBuffer sb = new StringBuffer();
            while (true) {
                int count = inputReader.read();
                if (count == -1) {
                    break;
                }
                sb.append((char) count);
            }
            res = sb.toString();
            JSONObject obj = new JSONObject(res);
            JSONArray array = obj.getJSONArray("water_scene_list");
            String[] waterSceneList = new String[array.length()];
            VSlog.i(TAG, "array.length(): " + array.length());
            for (int i = 0; i < array.length(); i++) {
                waterSceneList[i] = array.getString(i);
                VSlog.i(TAG, "waterSceneList[i]: " + waterSceneList[i]);
            }
            try {
                inputStream.close();
            } catch (IOException e9) {
                e9.printStackTrace();
            }
            try {
                inputReader.close();
            } catch (IOException e10) {
                e10.printStackTrace();
            }
            return waterSceneList;
        } catch (Throwable th) {
            if (0 != 0) {
                try {
                    inputStream.close();
                } catch (IOException e11) {
                    e11.printStackTrace();
                }
            }
            if (0 == 0) {
                throw th;
            }
            try {
                inputReader.close();
                throw th;
            } catch (IOException e12) {
                e12.printStackTrace();
                throw th;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setWaterModeFlag(String cur_package) {
        if (waterScenePackageName.length == 0) {
            return;
        }
        int i = 0;
        while (true) {
            if (i >= waterScenePackageName.length) {
                break;
            }
            if (!waterScenePackageName[i].equals(cur_package)) {
                i++;
            } else {
                VSlog.d(TAG, "find matched water scene package : " + cur_package);
                this.mMultiTouchController.setStateForAll(40, 1);
                lastSetWaterSceneFlag = 1;
                break;
            }
        }
        if (i == waterScenePackageName.length && 1 == lastSetWaterSceneFlag) {
            this.mMultiTouchController.setStateForAll(40, 0);
            lastSetWaterSceneFlag = 0;
        }
    }

    private void registerProcessObserver() {
        try {
            if (mIActivityManager != null) {
                mIActivityManager.registerVivoProcessObserver(this.mProcessObserver, 1);
            }
        } catch (RemoteException e) {
            VSlog.d(TAG, "registerVivoProcessObserver failed.");
        }
    }

    private String getAppNameFromUid(int uid) {
        if (DBG) {
            VSlog.d(TAG, "pakage name is " + this.mContext.getPackageManager().getNameForUid(uid) + "with :" + uid);
        }
        return this.mContext.getPackageManager().getNameForUid(uid);
    }

    public int SetAppName(byte[] appName) {
        String s = new String(appName);
        if (DBG) {
            VSlog.d(TAG, "called and appName is " + s);
        }
        Message msg = this.mWriteHandler.obtainMessage(0, 0, 0);
        msg.obj = s;
        this.mWriteHandler.sendMessage(msg);
        return 0;
    }

    private boolean isCurFuncSupport(int func_type) throws NumberFormatException {
        if (BBKProductName.equals("null")) {
            return false;
        }
        String productStr = new String(BBKProductName);
        String[] strings = productStr.split("_");
        VSlog.d(TAG, "strings length =" + strings.length);
        if (strings.length <= 0) {
            return false;
        }
        String str = strings[0];
        int productNum = 0;
        Pattern p = Pattern.compile("[^0-9]");
        Matcher m = p.matcher(str);
        String str2 = m.replaceAll("").trim();
        if (str2.equals("") || str2.length() < 4) {
            VSlog.d(TAG, "product str is invalid!  str = " + str2);
            return false;
        }
        try {
            productNum = Integer.parseInt(str2.substring(0, 4));
        } catch (NumberFormatException e) {
            VSlog.e(TAG, "get productNum err");
        }
        VSlog.d(TAG, "productnumber =" + productNum);
        if (func_type == 1) {
            return productNum < 2100;
        }
        if (func_type == 2) {
            return productNum < 2278;
        }
        VSlog.e(TAG, "error funct type! " + func_type);
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int RecoveryTouchSettings() {
        this.mGesturesSetting = GetGesturesSwitchState();
        if (DBG) {
            VSlog.d(TAG, "mGesturesSetting is " + this.mGesturesSetting);
        }
        if (this.mGesturesSetting != this.mGesturesSettingSave) {
            if (DBG) {
                VSlog.d(TAG, "enter set gesture state, GesturesSettings=" + this.mGesturesSetting);
            }
            this.mMultiTouchController.setStateForAll(2, this.mGesturesSetting);
            SetNativeGesturesSwitchState(this.mGesturesSetting);
            this.mGesturesSettingSave = this.mGesturesSetting;
        }
        int tempset = Settings.System.getIntForUser(this.mContext.getContentResolver(), "finger_unlock_open", 0, -2);
        if (this.isSupportUDFingerprint) {
            if (isDoubleScreenProject() || doubleScreenSupport) {
                this.mMultiTouchController.setStateForAll(11, tempset);
            } else {
                this.mMultiTouchController.setState(0, 11, tempset);
            }
        }
        int tempset2 = Settings.System.getIntForUser(this.mContext.getContentResolver(), "is_game_mode", 0, -2);
        this.mMultiTouchController.setStateForAll(13, tempset2);
        if (tempset2 == 1) {
            SetAppName("GAME_IN".getBytes());
        } else {
            SetAppName("GAME_OUT".getBytes());
        }
        if (Settings.Global.getInt(this.mContext.getContentResolver(), "is_game_space", 0) == 1) {
            SetAppName("GAME_SPACE_IN".getBytes());
        } else {
            SetAppName("GAME_SPACE_OUT".getBytes());
        }
        int tempset3 = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIRTUAL_KEY_GESTURE, 0, -2);
        this.mMultiTouchController.setStateForAll(14, tempset3);
        if (1 != tempset3) {
            this.mMultiTouchController.setState(this.mMainDisplayMonitor.getDisplayId(), 15, 0);
        } else {
            this.mMultiTouchController.setState(this.mMainDisplayMonitor.getDisplayId(), 15, Settings.System.getIntForUser(this.mContext.getContentResolver(), VK_LONGPRESS, 0, -2));
        }
        this.mMultiTouchController.setState(this.mMainDisplayMonitor.getDisplayId(), 23, Settings.System.getIntForUser(this.mContext.getContentResolver(), VIRTUAL_GAMEKEY, 0, -2));
        int tempset4 = Settings.System.getIntForUser(this.mContext.getContentResolver(), SCREEN_CLOCK_SWITCH, 0, -2);
        this.mMultiTouchController.setStateForAll(19, tempset4);
        if (1 == tempset4) {
            SetAppName("SCREEN_CLOCK_SWITCH_ON".getBytes());
        } else {
            SetAppName("SCREEN_CLOCK_SWITCH_OFF".getBytes());
        }
        int tempset5 = Settings.System.getIntForUser(this.mContext.getContentResolver(), SCREEN_CLOCK_REPORT_ABS_SWITCH, 0, -2);
        this.mMultiTouchController.setStateForAll(20, tempset5);
        if (1 == tempset5) {
            SetAppName("SCREEN_CLOCK_REPORT_SWITCH_ON".getBytes());
        } else {
            SetAppName("SCREEN_CLOCK_REPORT_SWITCH_OFF".getBytes());
        }
        return 0;
    }

    private final class MultiTouchController {
        static final int APP_NAME_FAILD_TYPE = 6;
        static final int GET_APP_TOUCH_FINGER_TIMES_MSG = 3;
        static final int GET_GAME_CONTRL_PARAMS_FINGER_TIMES_MSG = 4;
        static final int GET_TOUCH_FINGER_TIMES_MSG = 2;
        static final int REGISTER_PROX = 5;
        public static final int TYPE_BAND_STATE = 16;
        public static final int TYPE_BATTERY_TEMP = 34;
        public static final int TYPE_CALLING = 9;
        public static final int TYPE_CHARGING = 4;
        public static final int TYPE_COUNT = 46;
        public static final int TYPE_DRAWING_BOARD = 36;
        public static final int TYPE_DROP_DEPTH = 41;
        public static final int TYPE_FACE_VISABLE = 6;
        public static final int TYPE_FACTORY_SWITCH = 18;
        public static final int TYPE_FINGER_MODE = 24;
        public static final int TYPE_FINGER_MODE_SUPPORT = 26;
        public static final int TYPE_FINGER_SWITCH = 11;
        public static final int TYPE_FINGER_VISABLE = 5;
        public static final int TYPE_FORCE_DISABLE = 22;
        public static final int TYPE_FORCE_DOUBLE = 10;
        public static final int TYPE_FORCE_NORMAL = 8;
        public static final int TYPE_FPS = 38;
        public static final int TYPE_GAME_BATTLE_STATE = 29;
        public static final int TYPE_GAME_HIGH_REPORT_RATE = 28;
        public static final int TYPE_GAME_MODE = 13;
        public static final int TYPE_GAME_TOUCH_AREA = 42;
        public static final int TYPE_GESTURE = 2;
        public static final int TYPE_INPUT_METHOD = 25;
        public static final int TYPE_IN_CALL = 17;
        public static final int TYPE_LAST_SERVICE = 43;
        public static final int TYPE_LEATHER_COVER = 32;
        public static final int TYPE_NOTICEUP_VISABLE = 7;
        public static final int TYPE_PAD_KEYBOAD_STATE = 37;
        public static final int TYPE_PEN_LINK_STATE = 35;
        public static final int TYPE_PEN_TYPE = 47;
        public static final int TYPE_PHONE_FOLD_STATE = 30;
        public static final int TYPE_PHONE_HEAD_STAND_STATE = 33;
        public static final int TYPE_PHONE_SLEEP_MODE = 39;
        public static final int TYPE_PHONE_STATE = 31;
        public static final int TYPE_PROXIMITY = 1;
        public static final int TYPE_ROTATION = 3;
        public static final int TYPE_SAVE_POWER = 27;
        public static final int TYPE_SCREEN = 0;
        public static final int TYPE_SCREENSHOT = 12;
        public static final int TYPE_SCREEN_CLOCK_SUPPORT = 19;
        public static final int TYPE_SCREEN_LOCKED = 45;
        public static final int TYPE_SCREEN_REPORT_ABS = 20;
        public static final int TYPE_TRACK_PREDICTION = 44;
        public static final int TYPE_VIRTUAL_GAMEKEY = 23;
        public static final int TYPE_VIRTUAL_KEY = 14;
        public static final int TYPE_VK_ACTIVE_MODE = 21;
        public static final int TYPE_VK_LONGPRESS = 15;
        public static final int TYPE_WATER_SCENE = 40;
        static final int USER_SWITCH_MSG = 1;
        static final int VCD_APP_NAME_FAIL_ID_EVENT = 10006;
        static final int VCD_APP_USE_TIME_EVENT = 10043;
        static final int VCD_BATTERY_TEMP_ID_EVENT = 10012;
        static final int VCD_GAME_CONTRL_PARA_EVENT = 10039;
        static final int VCD_GAME_HIGH_RATE_GREAR_EVENT = 10020;
        static final int WRITE_SYS_NODE = 0;
        private static final String mSeparator = ":";
        public Handler mTouchCntlHandler;
        public Handler mTouchWriteNodeHandler;

        public MultiTouchController() {
            HandlerThread ht = new HandlerThread("TouchCntlThread");
            ht.start();
            this.mTouchCntlHandler = new Handler(ht.getLooper()) { // from class: com.vivo.services.touchscreen.TouchScreenService.MultiTouchController.1
                @Override // android.os.Handler
                public void handleMessage(Message msg) throws ExecutionException, InterruptedException, TimeoutException {
                    int displayId = msg.arg1;
                    int index = msg.arg1 == 0 ? 0 : 1;
                    int ret = msg.arg1;
                    Map<String, String> vcodeParams = new ConcurrentHashMap<>();
                    vcodeParams.put("uuid", UUID.randomUUID().toString());
                    vcodeParams.put("Fw", TouchScreenService.this.mFirmwareVersion[0]);
                    vcodeParams.put("lcmid", TouchScreenService.this.mLcmid[0]);
                    switch (msg.what) {
                        case 1:
                            VSlog.d(TouchScreenService.TAG, "REVICE MSG USER CHANGE ");
                            TouchScreenService.this.RecoveryTouchSettings();
                            return;
                        case 2:
                            TouchScreenService.this.mGameGrearDataCollect.updateMainThread(index);
                            break;
                        case 3:
                            break;
                        case 4:
                            TouchScreenService.this.mGameContrlSettingsCollect.updateMainThread(index);
                            return;
                        case 5:
                            if (displayId == 0) {
                                TouchScreenService.this.mSensorManager.registerListener(TouchScreenService.this.mProximitySensorMonitorMain, TouchScreenService.this.mProximitySensorMonitorMain.mSensor, 3, TouchScreenService.this.mHandler);
                                TouchScreenService.this.mProximitySensorMonitorMain.mRegistered = true;
                                return;
                            } else {
                                TouchScreenService.this.mSensorManager.registerListener(TouchScreenService.this.mProximitySensorMonitorBack, TouchScreenService.this.mProximitySensorMonitorBack.mSensor, 3, TouchScreenService.this.mHandler);
                                TouchScreenService.this.mProximitySensorMonitorBack.mRegistered = true;
                                return;
                            }
                        case 6:
                            if (TouchScreenService.this.app_name_fail_max < 50) {
                                vcodeParams.put("touch_fail_flag", TouchScreenService.this.app_name_flag);
                                vcodeParams.put("appname_fail_type", String.valueOf(ret));
                                vcodeParams.put("version", String.valueOf(5));
                                EventTransfer.getInstance().singleEvent(VtsVcdLabel.Module_Vcode_Vts, VtsVcdLabel.LabelVcodeNgPannelEvent, System.currentTimeMillis(), 0L, vcodeParams);
                                TouchScreenService.this.app_name_flag = "";
                                TouchScreenService.this.app_name_fail_max++;
                                return;
                            }
                            return;
                        case MultiTouchController.VCD_BATTERY_TEMP_ID_EVENT /* 10012 */:
                            vcodeParams.put("max_temp", String.valueOf(TouchScreenService.this.maxBatteryTemp));
                            vcodeParams.put("min_temp", String.valueOf(TouchScreenService.this.minBatteryTemp));
                            EventTransfer.getInstance().singleEvent(VtsVcdLabel.Module_Vcode_Vts, VtsVcdLabel.LabelVcodeSensorTestResult, System.currentTimeMillis(), 0L, vcodeParams);
                            TouchScreenService.this.app_name_fail_max = 0;
                            return;
                        case 10020:
                            TouchScreenService.this.mGameGrearDataCollect.reportToVcode(0, TouchScreenService.mainScreenOnStateGlobal, 2);
                            if (TouchScreenService.doubleScreenSupport) {
                                TouchScreenService.this.mGameGrearDataCollect.reportToVcode(4096, TouchScreenService.secondScreenOnStateGlobal, 2);
                                return;
                            }
                            return;
                        case MultiTouchController.VCD_GAME_CONTRL_PARA_EVENT /* 10039 */:
                            TouchScreenService.this.mGameContrlSettingsCollect.reportToVcode(0, TouchScreenService.mainScreenOnStateGlobal, 4);
                            if (TouchScreenService.doubleScreenSupport) {
                                TouchScreenService.this.mGameContrlSettingsCollect.reportToVcode(4096, TouchScreenService.secondScreenOnStateGlobal, 4);
                                return;
                            }
                            return;
                        case MultiTouchController.VCD_APP_USE_TIME_EVENT /* 10043 */:
                            TouchScreenService.this.mAppTimeDataCollect.reportToVcode(0, TouchScreenService.mainScreenOnStateGlobal, 3);
                            if (TouchScreenService.doubleScreenSupport) {
                                TouchScreenService.this.mAppTimeDataCollect.reportToVcode(4096, TouchScreenService.secondScreenOnStateGlobal, 3);
                                return;
                            }
                            return;
                        default:
                            VSlog.e(TouchScreenService.TAG, "undefined msg type:" + msg.what);
                            return;
                    }
                    TouchScreenService.this.mAppTimeDataCollect.updateMainThread(index);
                }
            };
            HandlerThread ht1 = new HandlerThread("TouchWriteNodeThread");
            ht1.start();
            this.mTouchWriteNodeHandler = new Handler(ht1.getLooper()) { // from class: com.vivo.services.touchscreen.TouchScreenService.MultiTouchController.2
                @Override // android.os.Handler
                public void handleMessage(Message msg) {
                    String cmd = (String) msg.obj;
                    int ret = TouchScreenHalInterface.touchScreenSysFileWrite("app_name", cmd);
                    if (ret < 0) {
                        TouchScreenService.this.app_name_flag = cmd;
                        TouchScreenService.this.mHandler.obtainMessage(6, ret, 0).sendToTarget();
                    }
                }
            };
        }

        private String getCmd(int type) {
            switch (type) {
                case 0:
                    return "vts_lcd";
                case 1:
                    return "vts_proximity";
                case 2:
                    return "vts_gs";
                case 3:
                    return "vts_rotation";
                case 4:
                    return "vts_charge";
                case 5:
                    return "vts_finger_highlight";
                case 6:
                    return "vts_face_highlight";
                case 7:
                    return "vts_notice_up";
                case 8:
                    return "vts_force_normal";
                case 9:
                    return "vts_calling";
                case 10:
                    return "vts_force_double";
                case 11:
                    return "vts_finger_unlock";
                case 12:
                    return "vts_screenshot";
                case 13:
                    return "vts_game_mode";
                case 14:
                    return "vts_virtual_key";
                case 15:
                    return "vts_vk_longpress";
                case 16:
                    return "vts_band_state";
                case 17:
                    return "vts_in_call";
                case 18:
                    return "vts_factory_switch";
                case 19:
                    return "vts_screen_clock";
                case 20:
                    return "vts_clock_report_abs";
                case 21:
                    return "vts_vk_activemode";
                case 22:
                    return "vts_force_disable";
                case 23:
                    return "vts_virtual_gamekey";
                case 24:
                    return "vts_finger_mode";
                case 25:
                    return "vts_input_method";
                case 26:
                    return "vts_finger_mode_support";
                case 27:
                    return "vts_save_power";
                case 28:
                    return "vts_gamemode_high_rate";
                case 29:
                    return "vts_game_battle";
                case 30:
                    return "vts_fold_state";
                case 31:
                    return "vts_phone_state";
                case 32:
                    return "vts_leather_cover";
                case 33:
                    return "vts_head_stand_state";
                case 34:
                    return "vts_battery_temp";
                case 35:
                    return "vts_pen_link";
                case 36:
                    return "vts_drawing_board";
                case 37:
                    return "vts_keyboard";
                case 38:
                    return "vts_fps";
                case 39:
                    return "vts_phonoe_sleep_mode";
                case 40:
                    return "vts_water_scene";
                case 41:
                    return "vts_drop_depth";
                case 42:
                    return "vts_game_touch_area";
                case 43:
                    return "vts_last_service";
                case 44:
                    return "vts_track_prediction";
                case 45:
                    return "vts_screen_locked";
                case 46:
                default:
                    return null;
                case 47:
                    return "vts_pen_type";
            }
        }

        private String getTouchName(int displayId) {
            switch (displayId) {
                case 0:
                    return "vivo_ts";
                case 1:
                    return "vivo_ts_second";
                case 2:
                    return SystemAutoRecoverService.WindowItem.ALL_WINDOW_TAG;
                default:
                    return null;
            }
        }

        public void setStateForAll(int type, int state) {
            setState(2, type, state);
        }

        public void setState(int displayId, int type, int state) {
            VSlog.i(TouchScreenService.TAG, "displayId = " + displayId + " type = " + type + " state = " + state);
            if (displayId == 0) {
                displayId = 0;
            }
            if (displayId == 4096) {
                displayId = 1;
            }
            if (getTouchName(displayId) == null) {
                VSlog.d(TouchScreenService.TAG, "invalid display id, display id = " + displayId);
                return;
            }
            if (getCmd(type) == null) {
                VSlog.e(TouchScreenService.TAG, "invalid type : " + type);
                return;
            }
            String cmd = getCmd(type) + ":" + getTouchName(displayId) + ":" + state;
            Message msg = this.mTouchWriteNodeHandler.obtainMessage(0, displayId, 0);
            msg.obj = cmd;
            this.mTouchWriteNodeHandler.sendMessage(msg);
        }
    }

    private final class RadioBandSwitch {
        private static final String ACTION_FCN_CHANGED = "vivo.intent.action.FCN_CHANGE";
        private Handler mTimerHandler;
        private boolean setBandTimerEnable = true;
        private boolean needToSwitch = false;
        private int fcn = 0;
        private final BroadcastReceiver mFcnChangeReceiver = new BroadcastReceiver() { // from class: com.vivo.services.touchscreen.TouchScreenService.RadioBandSwitch.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "Touch mFcnChangeReceiver action:" + action);
                }
                if (action.equals(RadioBandSwitch.ACTION_FCN_CHANGED)) {
                    RadioBandSwitch.this.fcn = intent.getIntExtra("isTpBand", 0);
                    if (TouchScreenService.DBG) {
                        VSlog.d(TouchScreenService.TAG, "get fcn is:" + RadioBandSwitch.this.fcn + ", needToSwitch:" + RadioBandSwitch.this.needToSwitch + ", setBandTimerEnable:" + RadioBandSwitch.this.setBandTimerEnable);
                    }
                    if (RadioBandSwitch.this.setBandTimerEnable) {
                        RadioBandSwitch.this.setBandTimerEnable = false;
                        RadioBandSwitch.this.mTimerHandler.postDelayed(RadioBandSwitch.this.mTimerRunnable, 60000L);
                        RadioBandSwitch.this.SetRadioBand();
                        RadioBandSwitch.this.needToSwitch = false;
                        return;
                    }
                    RadioBandSwitch.this.needToSwitch = true;
                }
            }
        };
        Runnable mTimerRunnable = new Runnable() { // from class: com.vivo.services.touchscreen.TouchScreenService.RadioBandSwitch.2
            @Override // java.lang.Runnable
            public void run() {
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "RadioTimerReach, needToSwitch:" + RadioBandSwitch.this.needToSwitch + ", setBandTimerEnable:" + RadioBandSwitch.this.setBandTimerEnable);
                }
                RadioBandSwitch.this.setBandTimerEnable = true;
                if (RadioBandSwitch.this.needToSwitch) {
                    RadioBandSwitch.this.setBandTimerEnable = false;
                    RadioBandSwitch.this.needToSwitch = false;
                    RadioBandSwitch.this.mTimerHandler.postDelayed(RadioBandSwitch.this.mTimerRunnable, 60000L);
                    RadioBandSwitch.this.SetRadioBand();
                }
            }
        };

        public RadioBandSwitch() {
            this.mTimerHandler = null;
            if (this.mTimerHandler == null) {
                this.mTimerHandler = TouchScreenService.this.mMultiTouchController.mTouchCntlHandler;
            }
            IntentFilter mFcnChangeFilter = new IntentFilter();
            mFcnChangeFilter.addAction(ACTION_FCN_CHANGED);
            TouchScreenService.this.mContext.registerReceiver(this.mFcnChangeReceiver, mFcnChangeFilter, 2);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public final void SetRadioBand() {
            if (TouchScreenService.DBG) {
                VSlog.d(TouchScreenService.TAG, "Touch fcn:" + this.fcn);
            }
            if (this.fcn == 0) {
                TouchScreenService.this.mMultiTouchController.setState(0, 16, 0);
            } else {
                TouchScreenService.this.mMultiTouchController.setState(0, 16, 1);
            }
        }
    }

    public int touchScreenEdgeRejectionSceneGet() {
        return this.mEdgeRejectionConfigure.current_scene;
    }

    public int touchScreenEdgeRejectionLyingGet() {
        return this.mEdgeRejectionConfigure.current_lying;
    }

    private final class EdgeRejectionConfigure {
        public static final int DEADZONE_LANDSCAPE = 18;
        public static final int DEADZONE_PORTRAIT = 16;
        public static final int EDGE_REJECTION_APP = 101;
        public static final int GAME_LANDSCAPE = 4;
        public static final int GAME_MODE = 2;
        public static final int GAME_PORTRAIT = 2;
        public static final int INPUT_METHOD_MODE = 4;
        public static final int INPUT_METHOD_PORTRAIT = 1;
        public static final int LANDSCAPE_STATE = 2;
        public static final int LONGPRESS_LANDSCAPE = 19;
        public static final int LONGPRESS_PORTRAIT = 17;
        public static final int NORMAL_LANDSCAPE = 3;
        public static final int NORMAL_MODE = 1;
        public static final int NORMAL_PORTRAIT = 0;
        public static final int NULL_MODE = 0;
        public static final int NULL_STATE = 0;
        public static final int PORTRAIT_STATE = 1;
        public static final int SCENE_COUNT = 8;
        public static final int SPECIAL_APP_LANDSCAPE = 9;
        public static final int SPECIAL_APP_MODE = 5;
        public static final int SPECIAL_APP_PORTRAIT = 8;
        public static final int SPECIAL_FLAT_MODE = 2;
        public static final int SPECIAL_LEFT_MODE = 3;
        public static final int SPECIAL_LYING = 7;
        public static final int SPECIAL_NORMAL = 6;
        public static final int SPECIAL_NORMAL_MODE = 1;
        public static final int SPECIAL_RIGHT_MODE = 4;
        private static final String TOUCH_EDGE_REJECT_FILE = "/data/bbkcore/touchscreen_edge_V1.1.xml";
        public static final int VIDEO_LANDSCAPE = 5;
        public static final int VIDEO_MODE = 3;
        private String EdgeRejectionConfigured;
        private ConfigurationManager configurationManager;
        private Handler mExceptionHandler;
        public Handler mTimerHandler;
        private ContentValuesList mValueList;
        private boolean needReparseFile;
        private String str;
        private int screen_state = 1;
        private int game_mode = 0;
        private int video_mode = 0;
        private int input_method_mode = 0;
        private int special_app_mode = 0;
        private int last_special_mode = 1;
        private int special_screen_state = 1;
        private int current_scene = 0;
        private int current_lying = 6;
        private boolean configValue = false;
        public boolean flat_state = false;
        public int lastState = 0;
        List<String> scene_str = new ArrayList();
        List<String> EdgeRejectionPortraitPara_xml = new ArrayList();
        List<String> EdgeRejectionLandscapePara_xml = new ArrayList();
        Map<String, List<String>> EdgeRejectionParaMap = new LinkedHashMap();
        public String ConfigVersion = null;
        private ConfigurationObserver medgeVersionObserver = new ConfigurationObserver() { // from class: com.vivo.services.touchscreen.TouchScreenService.EdgeRejectionConfigure.1
            public void onConfigChange(String file, String name) {
                VSlog.d(TouchScreenService.TAG, "onConfigChange file:" + file + ",name=" + name);
                if (EdgeRejectionConfigure.this.configurationManager != null && EdgeRejectionConfigure.this.needReparseFile) {
                    VSlog.d(TouchScreenService.TAG, "need reparse xml file");
                    EdgeRejectionConfigure.this.needReparseFile = false;
                    Thread t = new Thread(EdgeRejectionConfigure.this.new reParseConfigRunable());
                    t.start();
                }
            }
        };
        Runnable mExceptionTimerRunnable = new Runnable() { // from class: com.vivo.services.touchscreen.TouchScreenService.EdgeRejectionConfigure.2
            @Override // java.lang.Runnable
            public void run() {
                VSlog.d(TouchScreenService.TAG, "lying for 8 hours and auto set normal mode");
                EdgeRejectionConfigure.this.setEdgeSpecialPara(0, 1);
            }
        };
        Runnable mTimerRunnable = new Runnable() { // from class: com.vivo.services.touchscreen.TouchScreenService.EdgeRejectionConfigure.3
            @Override // java.lang.Runnable
            public void run() {
                int result;
                if (EdgeRejectionConfigure.this.lastState == 0) {
                    EdgeRejectionConfigure.this.setEdgeSpecialPara(0, 1);
                    EdgeRejectionConfigure.this.mExceptionHandler.removeCallbacks(EdgeRejectionConfigure.this.mExceptionTimerRunnable);
                    return;
                }
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "mACCListener updatePhoneState : 1");
                }
                if (EdgeRejectionConfigure.this.lastState == 2) {
                    result = 3;
                } else if (EdgeRejectionConfigure.this.lastState == 3) {
                    result = 4;
                } else {
                    result = 2;
                }
                EdgeRejectionConfigure.this.setEdgeSpecialPara(0, result);
                EdgeRejectionConfigure.this.mExceptionHandler.postDelayed(EdgeRejectionConfigure.this.mExceptionTimerRunnable, 28800000L);
                EdgeRejectionConfigure.this.flat_state = true;
            }
        };

        final class EdgeRejectionParaConfigObserver extends ConfigurationObserver {
            EdgeRejectionParaConfigObserver() {
            }

            public void onConfigChange(String file, String name) {
                VLog.i(TouchScreenService.TAG, "onConfigChange file:" + file + ",name=" + name);
                if (EdgeRejectionConfigure.this.configurationManager == null) {
                    VLog.i(TouchScreenService.TAG, "configurationManager is null");
                } else {
                    EdgeRejectionConfigure.this.updateEdgeRejectionParaConfig(file, name, 1);
                }
            }
        }

        public void EdgeRjectionParaChanged(int flag, int[] coordinate, boolean enable) {
            StringBuffer EdgeRejectionBuffer = new StringBuffer();
            if (flag == 17) {
                if (enable) {
                    this.EdgeRejectionConfigured = "1,0,0," + coordinate[2] + ",0," + coordinate[2] + ",0";
                } else {
                    this.EdgeRejectionConfigured = "1,0,0,45,0,45,0";
                }
                EdgeRejectionBuffer.append("vts_rejection_zone:").append(this.EdgeRejectionConfigured);
                TouchScreenService.this.SetAppName(EdgeRejectionBuffer.toString().getBytes());
                this.configValue = enable;
            }
        }

        public void RegisterConfigObserver() {
            VSlog.d(TouchScreenService.TAG, "RegisterConfigObserver!!!!");
            if (this.configurationManager != null) {
                for (int i = 0; i < this.scene_str.size(); i++) {
                    String scene = this.scene_str.get(i);
                    ContentValuesList mValueList = this.configurationManager.getContentValuesList(TOUCH_EDGE_REJECT_FILE, scene);
                    this.configurationManager.registerObserver(mValueList, new EdgeRejectionParaConfigObserver());
                }
            }
        }

        public class reParseConfigRunable implements Runnable {
            public reParseConfigRunable() {
            }

            @Override // java.lang.Runnable
            public void run() {
                EdgeRejectionConfigure.this.ParseXmlConfigFile(EdgeRejectionConfigure.TOUCH_EDGE_REJECT_FILE);
                EdgeRejectionConfigure.this.UpdateVideoPackageNamesFromCfg();
                EdgeRejectionConfigure.this.SetRejectionVersionToDriver();
                EdgeRejectionConfigure.this.setEdgeRejectionParaToDriverXml(null);
            }
        }

        public void UpdateVideoPackageNamesFromCfg() {
            if (this.configurationManager != null) {
                try {
                    this.mValueList = this.configurationManager.getContentValuesList(TOUCH_EDGE_REJECT_FILE, "video_mode_package_names");
                    this.str = this.mValueList.getValue("package_names").replaceAll("\\s*", "");
                    String[] app_names = this.str.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    for (int i = 0; i < app_names.length; i++) {
                        if (TouchScreenService.DBG) {
                            VLog.d(TouchScreenService.TAG, "video app_names in cfg: " + app_names[i]);
                        }
                        TouchScreenService.this.video_package_names.add(app_names[i]);
                    }
                } catch (Exception e) {
                    if (TouchScreenService.DBG) {
                        VLog.d(TouchScreenService.TAG, "no video mode package names from xml file");
                    }
                }
            }
        }

        public boolean ParseXmlConfigFile(String filePath) {
            try {
                this.mValueList = this.configurationManager.getContentValuesList(filePath, "edge_config_clist");
                this.str = this.mValueList.getValue(VCD_FF_1.KEY_SCENE_TYPE);
                for (String str : this.str.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)) {
                    this.scene_str.add(str);
                }
                this.mValueList = this.configurationManager.getContentValuesList(filePath, "custom_edge_config_clist");
                this.str = this.mValueList.getValue("package_names");
                if (this.str != null) {
                    String[] scene_type_names = this.str.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    VLog.d(TouchScreenService.TAG, "custom list package names find in config");
                    for (int i = 0; i < scene_type_names.length; i++) {
                        this.str = this.mValueList.getValue(scene_type_names[i]);
                        if (this.str != null) {
                            this.scene_str.add(this.str);
                            TouchScreenService.this.custom_app_name_list.add(scene_type_names[i]);
                            TouchScreenService.this.custom_app_cfg_map.put(scene_type_names[i], this.str);
                        } else {
                            VLog.d(TouchScreenService.TAG, "custom list package names is null");
                        }
                    }
                }
                if (this.scene_str.size() <= 0) {
                    return false;
                }
                this.mValueList = this.configurationManager.getContentValuesList(filePath, "edge_config_version");
                this.ConfigVersion = this.mValueList.getValue("version");
                VLog.d(TouchScreenService.TAG, "config version in xml:" + this.ConfigVersion);
                updateEdgeRejectionParaConfig("null", "null", 0);
                RegisterConfigObserver();
                return true;
            } catch (Exception e) {
                VLog.d(TouchScreenService.TAG, "get scene_type fial");
                VLog.d(TouchScreenService.TAG, "exception:" + e.toString());
                return false;
            }
        }

        public EdgeRejectionConfigure() {
            this.mTimerHandler = null;
            this.mExceptionHandler = null;
            this.mValueList = null;
            this.needReparseFile = false;
            if (!TouchScreenService.EdgeRejectionConfigureSupport) {
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "edge rejection configure not support");
                    return;
                }
                return;
            }
            if (this.mTimerHandler == null) {
                this.mTimerHandler = TouchScreenService.this.mMultiTouchController.mTouchCntlHandler;
            }
            if (this.mExceptionHandler == null) {
                this.mExceptionHandler = TouchScreenService.this.mMultiTouchController.mTouchCntlHandler;
            }
            TouchScreenService.this.mEdgeRejectionSensor = TouchScreenService.this.mSensorManager.getDefaultSensor(TouchScreenService.SENSOR_TYPE_EDGEREJECTION_DETECT);
            VSlog.d(TouchScreenService.TAG, "mEdgeRejectionSensor : " + TouchScreenService.this.mEdgeRejectionSensor);
            if (TouchScreenService.this.mEdgeRejectionSensor != null) {
                TouchScreenService.this.mSensorManager.registerListener(TouchScreenService.this.mEdgeRejectionSensorListner, TouchScreenService.this.mEdgeRejectionSensor, 3, TouchScreenService.this.mHandler);
            }
            if (this.configurationManager == null) {
                this.configurationManager = ConfigurationManager.getInstance();
            }
            if (this.configurationManager != null && !ParseXmlConfigFile(TOUCH_EDGE_REJECT_FILE)) {
                VSlog.d(TouchScreenService.TAG, "do not find avaliable config file, need register a observer for whole file change");
                this.mValueList = this.configurationManager.getContentValuesList(TOUCH_EDGE_REJECT_FILE, "edge_config_version");
                this.configurationManager.registerObserver(this.mValueList, this.medgeVersionObserver);
                this.needReparseFile = true;
            }
        }

        public boolean setEdgeRejectionParaToDriverXml(String scene_name) {
            if (!TouchScreenService.EdgeRejectionConfigureSupport) {
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "edge rejection configure prop not set");
                    return false;
                }
                return false;
            }
            int sceneindex = 0;
            boolean hasSend = false;
            new ArrayList();
            for (String key : this.EdgeRejectionParaMap.keySet()) {
                StringBuffer RejeciotnConfigureBuffer = new StringBuffer();
                int arrysize = this.EdgeRejectionParaMap.get(key).size();
                List<String> value_array = this.EdgeRejectionParaMap.get(key);
                String toString = value_array.toString().replace("[", "").replace("]", "").replace(" ", "");
                RejeciotnConfigureBuffer.append("vts_rejection_zone:").append("config:").append(Integer.toString(sceneindex)).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(Integer.toString(arrysize)).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(toString);
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "service cmd: " + ((Object) RejeciotnConfigureBuffer));
                }
                if (scene_name == null) {
                    TouchScreenService.this.SetAppName(RejeciotnConfigureBuffer.toString().getBytes());
                    hasSend = true;
                } else if (key.equals(scene_name)) {
                    TouchScreenService.this.SetAppName(RejeciotnConfigureBuffer.toString().getBytes());
                    hasSend = true;
                }
                sceneindex++;
            }
            return hasSend;
        }

        public void closeLcdHandler() {
            this.mExceptionHandler.removeCallbacks(this.mExceptionTimerRunnable);
            this.mTimerHandler.removeCallbacks(this.mTimerRunnable);
            setEdgeSpecialPara(0, 1);
            this.flat_state = false;
            this.lastState = 0;
        }

        private boolean set_edge_cmd(int status) {
            StringBuffer SceneBuffer = new StringBuffer();
            if (this.current_scene == status) {
                VSlog.d(TouchScreenService.TAG, "do not set_edge_cmd, status: " + status);
                return false;
            }
            this.current_scene = status;
            SceneBuffer.append("vts_rejection_zone:").append("scene:").append(status);
            TouchScreenService.this.SetAppName(SceneBuffer.toString().getBytes());
            VSlog.d(TouchScreenService.TAG, "set_edge_cmd, status: " + status);
            return true;
        }

        private boolean set_edge_special_cmd(int status) {
            StringBuffer SpecialSceneBuffer = new StringBuffer();
            if (this.current_lying == status) {
                VSlog.d(TouchScreenService.TAG, "do not set_edge_special_cmd, status: " + status);
                return false;
            }
            this.current_lying = status;
            SpecialSceneBuffer.append("vts_rejection_zone:").append("scene:").append(status);
            TouchScreenService.this.SetAppName(SpecialSceneBuffer.toString().getBytes());
            VSlog.d(TouchScreenService.TAG, "set_edge_special_cmd, status: " + status);
            return true;
        }

        private int setEdgeRejectionRotation(int rotation) {
            if (rotation != 0) {
                this.screen_state = rotation;
                return 0;
            }
            return 0;
        }

        private int setEdgeRejectionMode(int mode, int state) {
            switch (mode) {
                case 2:
                    this.game_mode = state;
                    break;
                case 3:
                    this.video_mode = state;
                    break;
                case 4:
                    this.input_method_mode = state;
                    break;
                case 5:
                    this.special_app_mode = state;
                    break;
            }
            return 0;
        }

        private int getExpectState(int state_in) {
            int state = 0;
            String AppCfg = null;
            if (state_in == 8 || state_in == 9) {
                Iterator<String> it = TouchScreenService.this.custom_app_cfg_map.keySet().iterator();
                while (true) {
                    if (!it.hasNext()) {
                        break;
                    }
                    String key = it.next();
                    if (TouchScreenService.this.currenPackageName.equals(key)) {
                        String AppCfg2 = TouchScreenService.this.custom_app_cfg_map.get(key);
                        AppCfg = AppCfg2;
                        break;
                    }
                }
                if (AppCfg != null) {
                    Iterator<String> it2 = this.EdgeRejectionParaMap.keySet().iterator();
                    while (it2.hasNext() && !AppCfg.equals(it2.next())) {
                        state++;
                    }
                }
            }
            VSlog.d(TouchScreenService.TAG, "getExpectState :" + state);
            return state;
        }

        public boolean setEdgeRejectionPara(int rotation, int mode, int state) {
            int exp_state;
            int exp_state2;
            if (!TouchScreenService.EdgeRejectionConfigureSupport) {
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "edge rejection configure not support");
                }
                return false;
            }
            VSlog.d(TouchScreenService.TAG, "rotation: " + rotation + " mode: " + mode + " state: " + state);
            if ((rotation == 0 && mode == 0) || rotation == this.screen_state) {
                return false;
            }
            setEdgeRejectionRotation(rotation);
            setEdgeRejectionMode(mode, state);
            if (this.screen_state == 1 && this.input_method_mode == 1) {
                return set_edge_cmd(1);
            }
            if (this.screen_state == 1 && this.special_app_mode == 1 && (exp_state2 = getExpectState(8)) != 0) {
                return set_edge_cmd(exp_state2);
            }
            if (this.screen_state == 1 && this.game_mode == 1) {
                return set_edge_cmd(2);
            }
            if (this.screen_state == 1) {
                return set_edge_cmd(0);
            }
            if (this.screen_state == 2 && this.special_app_mode == 1 && (exp_state = getExpectState(9)) != 0) {
                return set_edge_cmd(exp_state);
            }
            if (this.screen_state == 2 && this.game_mode == 1) {
                return set_edge_cmd(4);
            }
            if (this.screen_state == 2 && this.video_mode == 1) {
                return set_edge_cmd(5);
            }
            if (this.screen_state == 2) {
                return set_edge_cmd(3);
            }
            VSlog.d(TouchScreenService.TAG, "no need to set state or mode");
            return false;
        }

        public boolean setEdgeSpecialPara(int rotation, int mode) {
            if (!TouchScreenService.EdgeRejectionConfigureSupport) {
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "edge special configure not support");
                }
                return false;
            }
            if ((rotation == 0 && mode == 0) || rotation == this.special_screen_state || mode == this.last_special_mode) {
                return false;
            }
            if (rotation != 0) {
                this.special_screen_state = rotation;
            }
            if (mode != 0) {
                this.last_special_mode = mode;
            }
            if (this.special_screen_state == 1 && (mode == 2 || mode == 3 || mode == 4)) {
                return set_edge_special_cmd(7);
            }
            return set_edge_special_cmd(6);
        }

        private void putRejectionParaConfigToMap(int index) {
            List<String> value_array = new ArrayList<>();
            try {
                this.mValueList = this.configurationManager.getContentValuesList(TOUCH_EDGE_REJECT_FILE, this.scene_str.get(index));
                String str = this.mValueList.getValue("region_type");
                String[] region_type_names = str.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                for (int i = 0; i < region_type_names.length; i++) {
                    String str_value = this.mValueList.getValue(region_type_names[i]);
                    if (str_value == null) {
                        VSlog.d(TouchScreenService.TAG, "item :" + region_type_names[i] + " value = " + str_value);
                    } else {
                        value_array.add(str_value);
                    }
                }
                int i2 = value_array.size();
                if (i2 > 0) {
                    this.EdgeRejectionParaMap.put(this.scene_str.get(index), value_array);
                }
            } catch (Exception e) {
                VSlog.d(TouchScreenService.TAG, "putRejectionParaConfigToMap failed.");
            }
        }

        public void SetRejectionVersionToDriver() {
            if (!TouchScreenService.EdgeRejectionConfigureSupport) {
                if (TouchScreenService.DBG) {
                    VSlog.d(TouchScreenService.TAG, "edge rejection configure prop not set, cannot set driver version");
                }
            } else if (this.ConfigVersion != null) {
                StringBuffer ConfigureVersionBuffer = new StringBuffer();
                ConfigureVersionBuffer.append("vts_rejection_version:").append(this.ConfigVersion);
                TouchScreenService.this.SetAppName(ConfigureVersionBuffer.toString().getBytes());
                VSlog.d(TouchScreenService.TAG, "send xml version to driver");
            }
        }

        public void UpdateRejectionParaConfigByName(int index, String name) {
            putRejectionParaConfigToMap(index);
            this.ConfigVersion = this.configurationManager.getContentValuesList(TOUCH_EDGE_REJECT_FILE, "edge_config_version").getValue("version");
            VLog.d(TouchScreenService.TAG, "config version in xml:" + this.ConfigVersion);
            SetRejectionVersionToDriver();
            setEdgeRejectionParaToDriverXml(name);
        }

        public void updateEdgeRejectionParaConfig(String file, String name, int type) {
            if (type == 0) {
                if (this.configurationManager != null) {
                    for (int i = 0; i < this.scene_str.size(); i++) {
                        putRejectionParaConfigToMap(i);
                    }
                    return;
                }
                return;
            }
            for (int i2 = 0; i2 < this.scene_str.size(); i2++) {
                if (this.scene_str.get(i2).equals(name)) {
                    UpdateRejectionParaConfigByName(i2, name);
                }
            }
        }
    }

    private void RegisterProxmityListener() {
        VSlog.d(TAG, "doubleScreenSupport:" + doubleScreenSupport + "needRegisterMainProx: " + needRegisterMainProx + "needRegisterSecondProx: " + needRegisterSecondProx);
        if (isDoubleScreenProject()) {
            this.mProximitySensorMonitorMain = new ProximitySensorMonitor(this.mSensorManager, SENSORTYPE_PRXOIMITYFRONT, 0);
            this.mProximitySensorMonitorBack = new ProximitySensorMonitor(this.mSensorManager, SENSORTYPE_PRXOIMITYBACK, 4096);
            return;
        }
        if (doubleScreenSupport) {
            if (needRegisterMainProx && !needRegisterSecondProx) {
                this.mProximitySensorMonitorMain = new ProximitySensorMonitor(this.mSensorManager, 8, 0);
            }
            if (needRegisterSecondProx && !needRegisterMainProx) {
                this.mProximitySensorMonitorBack = new ProximitySensorMonitor(this.mSensorManager, 8, 4096);
            }
            if (needRegisterSecondProx && needRegisterMainProx) {
                this.mProximitySensorMonitorMain = new ProximitySensorMonitor(this.mSensorManager, 8, 0);
                this.mProximitySensorMonitorBack = new ProximitySensorMonitor(this.mSensorManager, 8, 4096);
            }
            this.mSensorManager.registerListener(this.mDropSensorListener, this.mSensorManager.getDefaultSensor(66561, true), 3);
            return;
        }
        this.mProximitySensorMonitorMain = new ProximitySensorMonitor(this.mSensorManager, 8, 0);
    }

    private void InitGamePackageNamesList() throws IOException {
        String localSerial = FtBuild.getProductSeries();
        new JSONObject();
        int i = 0;
        if (localSerial.contains(IQOO_PRODUCT_SERIALS) && !OverseasFlag) {
            for (String string : this.iqoo_game_list) {
                this.game_package_list.add(string);
            }
        } else {
            for (String string2 : this.normal_game_list) {
                this.game_package_list.add(string2);
            }
        }
        try {
            File listFile = new File(package_file_oversea);
            if (!listFile.exists()) {
                VSlog.i(TAG, "json file doesn't exit, use oversea array");
                for (String string3 : this.oversea_game_list) {
                    this.game_package_list.add(string3);
                }
            } else {
                InputStream inputStream = new FileInputStream(listFile);
                InputStreamReader inputReader = new InputStreamReader(inputStream);
                StringBuffer sb = new StringBuffer();
                while (true) {
                    int count = inputReader.read();
                    if (count == -1) {
                        break;
                    } else {
                        sb.append((char) count);
                    }
                }
                inputStream.close();
                inputReader.close();
                String res = sb.toString();
                Pattern pattern = Pattern.compile("\"([a-zA-Z\\d\\.]*)\"");
                Matcher matcher = pattern.matcher(res);
                while (matcher.find()) {
                    String packageName = matcher.group(1);
                    VSlog.d(TAG, "packageName:" + packageName);
                    this.game_package_list.add(packageName);
                }
            }
        } catch (FileNotFoundException e) {
            VSlog.e(TAG, "package list not found");
            String[] strArr = this.oversea_game_list;
            int length = strArr.length;
            while (i < length) {
                String string4 = strArr[i];
                this.game_package_list.add(string4);
                i++;
            }
        } catch (IOException e2) {
            VSlog.d(TAG, "/system/etc/high_rate_package_list_oversea.json read exception, " + e2.getMessage());
            String[] strArr2 = this.oversea_game_list;
            int length2 = strArr2.length;
            while (i < length2) {
                String string5 = strArr2[i];
                this.game_package_list.add(string5);
                i++;
            }
        }
        for (String string6 : this.game_package_list) {
            VSlog.i(TAG, "game_list:" + string6);
        }
        this.game_package_list.addAll(this.app_package_list_for_test);
    }

    public void startFWfileObserverWorking() {
        if (this.mFwListener != null) {
            this.mFwListener.stopWatching();
        }
        VSlog.i(TAG, "FWFileObserver register start ");
        File listFile = new File(VTS_BBK_CORE_FIRMWARE_FILE_PATH);
        if (!listFile.exists()) {
            VSlog.i(TAG, "need create FW file .");
            try {
                if (!listFile.createNewFile()) {
                    VSlog.e(TAG, "create FW file failed.");
                    return;
                }
            } catch (Exception e) {
                VSlog.e(TAG, "create FW file failed.", e);
                return;
            }
        }
        this.mFwListener = new FWFileObserver(VTS_BBK_CORE_FIRMWARE_FILE_PATH);
        this.mFwListener.startWatching();
        VSlog.i(TAG, "FWFileObserver register end");
    }

    public class FWFileObserver extends FileObserver {
        public FWFileObserver(String path) {
            super(path, 1544);
            VSlog.i(TouchScreenService.TAG, "FWFileObserver register ");
        }

        @Override // android.os.FileObserver
        public void onEvent(int event, String path) {
            if (TouchScreenService.this.mHandler == null) {
                TouchScreenService.this.mHandler = TouchScreenService.this.mMultiTouchController.mTouchCntlHandler;
            }
            VSlog.i(TouchScreenService.TAG, "FWFileObserver on Event " + event);
            switch (event) {
                case 8:
                    TouchScreenService.this.mHandler.removeCallbacks(TouchScreenService.this.rewatchRunnable);
                    TouchScreenService.this.mHandler.removeCallbacks(TouchScreenService.this.reloadRunnable);
                    TouchScreenService.this.mHandler.post(TouchScreenService.this.reloadRunnable);
                    break;
                case 512:
                case 1024:
                    TouchScreenService.this.mHandler.removeCallbacks(TouchScreenService.this.reloadRunnable);
                    TouchScreenService.this.mHandler.removeCallbacks(TouchScreenService.this.rewatchRunnable);
                    TouchScreenService.this.mHandler.postDelayed(TouchScreenService.this.rewatchRunnable, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                    break;
            }
        }

        @Override // android.os.FileObserver
        protected void finalize() {
            VSlog.e(TouchScreenService.TAG, "FWFileObserver finalize call");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void touchScreenSetCameraLandscape(int isLandscape) {
        if (this.mLastCameraLandscape == isLandscape) {
            return;
        }
        this.mLastCameraLandscape = isLandscape;
        VSlog.i(TAG, "set isCameraLandscape:" + isLandscape);
        if (isLandscape == 0 || isLandscape == 2) {
            this.mMultiTouchController.setStateForAll(3, isLandscape);
            this.mEdgeRejectionConfigure.setEdgeRejectionPara(2, 0, 0);
            if (this.mOrientationEventListener.canDetectOrientation()) {
                VSlog.i(TAG, "OrientationListener enable");
                this.mOrientationEventListener.enable();
                return;
            }
            return;
        }
        if (isLandscape == 1) {
            this.mMultiTouchController.setStateForAll(3, isLandscape);
            this.mEdgeRejectionConfigure.setEdgeRejectionPara(1, 0, 0);
            VSlog.i(TAG, "OrientationListener disable");
            this.mOrientationEventListener.disable();
            this.mLandscape = 1;
            this.mLastCameraLandscape = 1;
        }
    }

    private int setCameraLandscapeValue(String str) throws NumberFormatException {
        String[] s = str.split("vts:");
        String stmp = s[s.length - 1];
        try {
            int value = Integer.parseInt(stmp);
            return value;
        } catch (NumberFormatException e) {
            VSlog.e(TAG, "get setCameraLandscapeValue err");
            return 0;
        }
    }

    public void touchScreenPhoneStateSet(String state) throws NumberFormatException {
        int value = setCameraLandscapeValue(state);
        VSlog.d(TAG, "touch service get state : " + state);
        if (!state.contains("camera landscape")) {
            if (!state.contains("type:TYPE_INPUT_METHOD")) {
                if (!state.contains("smartWindow")) {
                    if (state.contains("track_prediction")) {
                        try {
                            String[] tempArr = state.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                            if (tempArr.length != 3) {
                                return;
                            }
                            Integer.parseInt(tempArr[1]);
                            int trackPrediction = Integer.parseInt(tempArr[2]);
                            if (trackPrediction == this.lastTrackPrediction) {
                                VSlog.i(TAG, "the same prediction state:" + trackPrediction);
                                return;
                            }
                            VSlog.i(TAG, "prediction state change:" + trackPrediction);
                            if (trackPrediction == 1) {
                                this.mMultiTouchController.setStateForAll(44, 1);
                            } else {
                                this.mMultiTouchController.setStateForAll(44, 0);
                            }
                            this.lastTrackPrediction = trackPrediction;
                            return;
                        } catch (NumberFormatException e) {
                            VSlog.e(TAG, "touchScreenPhoneStateSet NumberFormatException occured!");
                            return;
                        }
                    }
                    this.mPhoneStateSettings = DoubleClickDataCollect.getPhoneStateSettingsFromStateCmd(state);
                    if (this.mPhoneStateSettingsLast != this.mPhoneStateSettings) {
                        this.mMultiTouchController.setStateForAll(31, this.mPhoneStateSettings);
                        this.mPhoneStateSettingsLast = this.mPhoneStateSettings;
                        return;
                    }
                    return;
                }
                try {
                    String[] tempArr2 = state.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                    Integer.parseInt(tempArr2[1]);
                    this.inSmartWindow = Integer.parseInt(tempArr2[2]) == 1;
                    VSlog.i(TAG, "smart window state change:" + this.inSmartWindow);
                    if (this.setGameTouchAreaCount == 1) {
                        if (!this.inSmartWindow) {
                            this.mMultiTouchController.setStateForAll(42, 1);
                        } else {
                            this.mMultiTouchController.setStateForAll(42, 0);
                        }
                    }
                    return;
                } catch (NumberFormatException e2) {
                    VSlog.e(TAG, "touchScreenPhoneStateSet NumberFormatException occured!");
                    return;
                }
            }
            try {
                if (VtsVcdInjector.getInstance().getVtsVcdManager() != null && VtsVcdInjector.getInstance().getVtsVcdManager().getVtsVcdStatistics(0) != null) {
                    VtsVcdInjector.getInstance().getVtsVcdManager().getVtsVcdStatistics(0).inputMethodCancelStatisticsSet(state);
                    return;
                }
                return;
            } catch (NullPointerException e3) {
                VSlog.e(TAG, "VtsVcdInjector get NullPointerException");
                return;
            }
        }
        if (secondScreenOnStateGlobal == 1 && "flip".equals(this.mTouchScreenDeviceType)) {
            VSlog.d(TAG, "flip second screen don't need set camera state");
        } else {
            touchScreenSetCameraLandscape(value);
        }
    }

    public String touchServiceInformationGet(String cmd) {
        VSlog.d(TAG, "touch service get cmd : " + cmd);
        if (cmd.contains("drop_event")) {
            return ((this.mRealGestureSetings & 256) == 0 && this.isForceEnableDoubleClick) ? "1" : "0";
        }
        if (cmd.contains("receive_config")) {
            return (this.hasReceivedConfig && this.isForceEnableDoubleClick) ? "1" : (!this.hasReceivedConfig || this.isForceEnableDoubleClick) ? "0" : "2";
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFaceEnableSwitch() throws NumberFormatException {
        StringBuffer sb = new StringBuffer();
        sb.append("face_enable:vts:");
        int face_enable = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "face_unlock_keyguard_enabled", 0, -2);
        sb.append(face_enable);
        touchScreenPhoneStateSet(sb.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setFingerPrintRegion(Context context) {
        Rect r = FingerprintHelper.getFingerprintSensorLocation(context);
        float centerX = (r.right + r.left) / 2.0f;
        float centerY = (r.top + r.bottom) / 2.0f;
        if (this.lastFingerPirntRect.left == r.left && this.lastFingerPirntRect.right == r.right && this.lastFingerPirntRect.top == r.top && this.lastFingerPirntRect.bottom == r.bottom) {
            return;
        }
        WindowManager manager = (WindowManager) context.getSystemService("window");
        Point point = new Point();
        manager.getDefaultDisplay().getRealSize(point);
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        double limit_x = 15.0d * 0.03937007859349251d * dm.xdpi;
        double limit_y = 0.03937007859349251d * 15.0d * dm.ydpi;
        VSlog.d(TAG, " get finger area x range: " + r.left + " to " + r.right + " y range:" + r.top + " to " + r.bottom + "centerX: " + centerX + "centerY: " + centerY);
        VSlog.d(TAG, " limit_x: " + limit_x + " limit_y:" + limit_y);
        StringBuffer SpecialSceneBuffer = new StringBuffer();
        SpecialSceneBuffer.append("vts_finger_area:");
        if (isSecondaryDisplay()) {
            SpecialSceneBuffer.append("vivo_ts_second:");
        } else {
            SpecialSceneBuffer.append("vivo_ts:");
        }
        SpecialSceneBuffer.append(r.left).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        SpecialSceneBuffer.append(r.right).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        SpecialSceneBuffer.append(r.top).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        SpecialSceneBuffer.append(r.bottom).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        SpecialSceneBuffer.append((int) limit_x).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        SpecialSceneBuffer.append((int) limit_y);
        SetAppName(SpecialSceneBuffer.toString().getBytes());
        this.lastFingerPirntRect.left = r.left;
        this.lastFingerPirntRect.right = r.right;
        this.lastFingerPirntRect.top = r.top;
        this.lastFingerPirntRect.bottom = r.bottom;
    }

    public class touchScreenConfigInfo {
        private static final String TOUCH_POINT_JUMP_CFG_FILE = "/data/bbkcore/touchscreen_point_jump_common_1.0.xml";
        private ConfigurationManager mConfigurationManager;
        private RawFileContent mRawFileContent;
        private ConfigurationObserver pointJumpCfgObserver = new ConfigurationObserver() { // from class: com.vivo.services.touchscreen.TouchScreenService.touchScreenConfigInfo.1
            public void onConfigChange(String file, String name) {
                try {
                    VSlog.d(TouchScreenService.TAG, "onConfigChange file:" + file);
                    if (touchScreenConfigInfo.this.mConfigurationManager == null) {
                        touchScreenConfigInfo.this.mConfigurationManager = ConfigurationManager.getInstance();
                    }
                    touchScreenConfigInfo.this.mRawFileContent = touchScreenConfigInfo.this.mConfigurationManager.getRawFileContent(touchScreenConfigInfo.TOUCH_POINT_JUMP_CFG_FILE);
                    touchScreenConfigInfo.this.ParseXmlPointJumpCfg();
                } catch (Exception e) {
                    VSlog.e(TouchScreenService.TAG, "onConfigChange err");
                    e.printStackTrace();
                }
            }
        };

        public touchScreenConfigInfo() {
            this.mConfigurationManager = null;
            this.mRawFileContent = null;
            VSlog.i(TouchScreenService.TAG, "touchScreenConfigInfo");
            this.mConfigurationManager = ConfigurationManager.getInstance();
            if (this.mConfigurationManager == null) {
                VSlog.d(TouchScreenService.TAG, "failed to get ConfigurationManager!");
                return;
            }
            try {
                this.mRawFileContent = this.mConfigurationManager.getRawFileContent(TOUCH_POINT_JUMP_CFG_FILE);
                if (this.mRawFileContent != null) {
                    ParseXmlPointJumpCfg();
                    this.mConfigurationManager.registerObserver(this.mRawFileContent, this.pointJumpCfgObserver);
                } else {
                    VSlog.i(TouchScreenService.TAG, "mRawFileContent null");
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        public void ParseXmlPointJumpCfg() throws XmlPullParserException, IOException {
            List<String> cfgList = null;
            boolean switchOn = false;
            VSlog.d(TouchScreenService.TAG, "ParseXmlPointJumpCfg");
            try {
                String res = "";
                String filecontent = this.mRawFileContent.getFileContent();
                VSlog.d(TouchScreenService.TAG, "mRawFileContent : " + filecontent);
                if (filecontent != null) {
                    InputStream inputStream = new ByteArrayInputStream(filecontent.getBytes());
                    XmlPullParser xmlPullParser = Xml.newPullParser();
                    xmlPullParser.setInput(inputStream, "utf-8");
                    if (xmlPullParser == null) {
                        VSlog.d(TouchScreenService.TAG, "xmlPullParser is null");
                        return;
                    }
                    for (int eventType = xmlPullParser.getEventType(); eventType != 1; eventType = xmlPullParser.next()) {
                        switch (eventType) {
                            case 0:
                                cfgList = new ArrayList<>();
                                break;
                            case 2:
                                if (xmlPullParser.getName().equals("vtsdev")) {
                                    res = "vts_config_point_jump" + VivoWmsFoldUiUtil.COLON_SEPARATOR + xmlPullParser.getAttributeValue(0);
                                    switchOn = xmlPullParser.getAttributeValue(1).equals("1");
                                    break;
                                } else if (xmlPullParser.getName().equals("cfg_item")) {
                                    String arg = xmlPullParser.getAttributeValue(0);
                                    String value = xmlPullParser.getAttributeValue(1);
                                    VSlog.d(TouchScreenService.TAG, "xmlPullParser get arg:" + arg + " value:" + value);
                                    res = res + VivoWmsFoldUiUtil.COLON_SEPARATOR + value;
                                    xmlPullParser.next();
                                    break;
                                } else {
                                    break;
                                }
                            case 3:
                                if (xmlPullParser.getName().equals("vtsdev")) {
                                    VSlog.d(TouchScreenService.TAG, "switch: " + switchOn + ", res: " + res);
                                    if (switchOn) {
                                        cfgList.add(res);
                                    }
                                    res = "";
                                    break;
                                } else {
                                    break;
                                }
                        }
                    }
                    for (String string : cfgList) {
                        TouchScreenService.this.SetAppName(string.getBytes());
                    }
                    return;
                }
                VSlog.d(TouchScreenService.TAG, "getFileContent is null");
            } catch (Exception e) {
                VLog.d(TouchScreenService.TAG, "get point_jump_cfg fial, exception:" + e.toString());
                e.printStackTrace();
            }
        }
    }

    private final class SwitchConfigurationParser {
        private static final String SWITCH_NAME = "force_en";
        private static final String TOUCH_SWITCH_FILE = "/data/bbkcore/com_vivo_touchscreen_wakeup_switch.xml";
        private Switch mSwitchName;
        private ConfigurationManager mSwitchconfigurationManager;
        public boolean mSwitchBoolenState = false;
        private ConfigurationObserver onSwichConfigChangeListener = new ConfigurationObserver() { // from class: com.vivo.services.touchscreen.TouchScreenService.SwitchConfigurationParser.1
            public void onConfigChange(String file, String name) {
                VLog.i(TouchScreenService.TAG, "onConfigChange switch enter ");
                try {
                    if (SwitchConfigurationParser.this.mSwitchconfigurationManager == null) {
                        VLog.i(TouchScreenService.TAG, "mSwitchconfigurationManager is null");
                        return;
                    }
                    SwitchConfigurationParser.this.mSwitchName = SwitchConfigurationParser.this.mSwitchconfigurationManager.getSwitch(SwitchConfigurationParser.TOUCH_SWITCH_FILE, SwitchConfigurationParser.SWITCH_NAME);
                    VLog.i(TouchScreenService.TAG, "switch " + SwitchConfigurationParser.this.mSwitchName.toString() + " on state:" + SwitchConfigurationParser.this.mSwitchName.isOn());
                    SwitchConfigurationParser.this.setSwitchState(SwitchConfigurationParser.this.mSwitchName);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        };

        /* JADX INFO: Access modifiers changed from: private */
        public void setSwitchState(Switch s) {
            if (s != null) {
                TouchScreenService.this.hasReceivedConfig = !this.mSwitchName.isUninitialized();
            }
            if (s != null && s.isOn()) {
                VLog.i(TouchScreenService.TAG, "switch is on");
                this.mSwitchBoolenState = true;
            } else if (s == null || s.isOn()) {
                VLog.i(TouchScreenService.TAG, "switch is null");
                return;
            } else {
                VLog.i(TouchScreenService.TAG, "switch is off");
                this.mSwitchBoolenState = false;
            }
            TouchScreenService.this.isForceEnableDoubleClick = this.mSwitchBoolenState;
        }

        public SwitchConfigurationParser() {
            if (this.mSwitchconfigurationManager == null) {
                this.mSwitchconfigurationManager = ConfigurationManager.getInstance();
            }
            if (this.mSwitchconfigurationManager == null) {
                VLog.e(TouchScreenService.TAG, "mSwitchconfigurationManager is null");
                return;
            }
            VLog.i(TouchScreenService.TAG, "start to register ConfigurationParser!!!!");
            this.mSwitchName = this.mSwitchconfigurationManager.getSwitch(TOUCH_SWITCH_FILE, SWITCH_NAME);
            VLog.i(TouchScreenService.TAG, "switch " + this.mSwitchName.toString() + " on state:" + this.mSwitchName.isOn());
            setSwitchState(this.mSwitchName);
            this.mSwitchconfigurationManager.registerObserver(this.mSwitchName, this.onSwichConfigChangeListener);
        }
    }
}
