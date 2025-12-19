package com.vivo.services.rms.display;

import android.app.ActivityManagerNative;
import android.app.IProcessObserver;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.FtFeature;
import android.util.SparseArray;
import android.view.DisplayEventReceiver;
import android.view.IWindowManager;
import android.view.InputChannel;
import android.view.InputEvent;
import android.view.InputEventReceiver;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.gamemodeIndicator.AnimationUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.rms.display.color.GrayTrackerManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/* loaded from: classes.dex */
public class GlobalConfigs {
    public static final HashSet<String> ACTIVITY_IN_HIGH_REFRESH_STYLUS_LIST;
    private static final HashMap<String, Integer> ACTIVITY_IN_TASK_CUSTOM_ANIMATION_LIST;
    private static final HashMap<String, String> ACTIVITY_IN_TASK_NO_ANIMATION_LIST;
    public static final ArrayList<String> ADJUST_ACTIVITY_FPS_BY_ORIENTATION;
    private static final int BRIGHTNESS_MAX_VALUE = 255;
    private static final int BRIGHTNESS_MODE_ALWAYS = 3;
    private static final int BRIGHTNESS_MODE_OLED = 1;
    private static final int BRIGHTNESS_MODE_OLED_AND_HIGH_RATE = 2;
    private static final int DEFAULT_LOW_BRIGHTNESS_VALUE;
    private static final int DEFAULT_LOW_BRIGHTNESS_VALUE_NIT = 90;
    private static final int DEFAULT_MIN_DFPS = 10;
    private static final int DEFAULT_NIGHT_MODE_VALUE = 1;
    private static final int DEFAULT_STYLUS_STANDING_STATE_DELAY_TIME = 10000;
    private static final int DEFAULT_TOUCH_BOOST_DURATION = 3000;
    private static final int DEFAULT_TOUCH_MIN_FPS = 60;
    public static final boolean DISABLE_CONFIG_BITS;
    private static final PhysicalDisplayManager DISPLAY_MANAGER;
    private static final int FLAG_ALL_DISPLAY_CONFIGBIT_SWITCH_TO_1H1P = 3;
    public static final int FLAG_CONFIGBIT_FOR_1H1P = 512;
    public static final int FLAG_CONFIGBIT_FOR_DC1P = 2048;
    public static final int FLAG_CONFIGBIT_FOR_MEMCPASSMODE = 4096;
    private static final int FLAG_ENABLE_ADJUST_FPS_BY_BLUETOOTH_PENCIL = 1;
    private static final int FLAG_ENABLE_ADJUST_FPS_BY_BLUETOOTH_PENCIL_IN_GAME_MODE = 2;
    private static final int FLAG_PRIMARY_DISPLAY_CONFIGBIT_SWITCH_TO_1H1P = 2;
    private static final int FLAG_PROMOTION_ALL_SCREEN_DISABLE = 3;
    private static final int FLAG_PROMOTION_PRIMARY_SCREEN_DISABLE = 2;
    private static final int FLAG_PROMOTION_SECONDARY_SCREEN_DISABLE = 1;
    private static final int FLAG_SECONDARY_DISPLAY_CONFIGBIT_SWITCH_TO_1H1P = 1;
    public static ArrayList<String> FOLLOW_ROOT_TASK_FPS_PAKS = null;
    private static final float FPS_EPSILON = 0.2f;
    private static final GrayTrackerManager GRAY_MANAGER;
    private static final boolean HAS_PRIVATE_FPS;
    public static final String HD = "1080x2400";
    private static final int HIGH_FPS_COM_EPSILON = 3;
    public static final boolean IS_OLED_PANEL;
    public static final boolean IS_SUPPORTED;
    public static final boolean IS_SUPPORT_DC18_PULSE;
    private static final boolean IS_SUPPORT_DC18_PULSE_V1;
    private static final boolean IS_SUPPORT_DC18_PULSE_V2;
    public static final String KEY_ACTIVITY_IN_HIGH_REFRESH_STYLUS_LIST = "key_activity_in_high_refresh_stylus_list";
    public static final String KEY_ACTIVITY_IN_TASK_CUSTOM_ANIMATION_LIST = "key_activity_in_task_custom_animation_list";
    public static final String KEY_ACTIVITY_IN_TASK_NO_ANIMATION_LIST = "key_activity_in_task_no_animation_list";
    public static final String KEY_ADJUST_ACTIVITY_FPS_BY_ORIENTATION = "key_adjust_activity_fps_by_orientation";
    public static final String KEY_ADJUST_TOUCHMAX_FPS_BY_NIGHT_MODE = "key_adjust_touchmax_fps_by_night_mode";
    public static final String KEY_ADJUST_TOUCH_MAX_FPS = "key_adjust_touch_max_fps";
    public static final String KEY_ALWAYS_AUTO_TOUCH = "key_always_auto_touch";
    public static final String KEY_ANIMATION_RELEASE_DELAYED_TIME = "key_animation_release_delayed_time";
    public static final String KEY_APP_REQUEST_REFRESH_RATE_LIMITED = "key_app_request_refresh_rate_limited";
    public static final String KEY_BRIGHTNESS_VALUE = "key_brightness_value";
    public static final String KEY_CONFIG_BITS_ALLOWED_BRIGHTNESS = "key_config_bits_allowed_brightness";
    public static final String KEY_DATA_COLLECTOR_DURATION_THRESHOLD = "key_datacollector_duration_threshold";
    public static final String KEY_DATA_COLLECTOR_SPECIAL_PAKS = "key_datacollector_special_paks";
    public static final String KEY_DATA_COLLECTOR_SPECIAL_REASON = "key_datacollector_special_reason";
    public static final String KEY_DFPS_ENABLE = "key_dfps_enable";
    public static final String KEY_ENABLE_ADJUST_FPS_BY_BLUETOOTH_PENCIL = "key_enable_adjust_fps_by_bluetooth_pencil";
    public static final String KEY_ENABLE_GRAY_TRACK_VALUE = "key_enable_gray_track_value";
    public static final String KEY_ENABLE_PROMOTION = "key_enable_promotion";
    public static final String KEY_ENABLE_VERIFY_CONFIG_BY_DISPLATE_RATE = "key_enable_verify_config_by_display_rate";
    public static final String KEY_FEATURE_ENABLED = "key_feature_enabled";
    public static final String KEY_FOLLOW_ROOT_TASK_FPS_PAKS = "key_follow_root_task_fps_paks";
    public static final String KEY_GRAY_THRESHOLD_VALUE = "key_gray_threshold_value";
    public static final String KEY_HIGH_GRAY_BRIGHTNESS_VALUE = "key_high_gray_brightness_value";
    public static final String KEY_INSET_CONTROLLER_ANIMATION_SUPPORTED = "key_insets_controller_animation_supported";
    public static final String KEY_LIMIT_FPS_FOR_SMART_WINDOW = "key_limit_fps_for_smart_window";
    public static final String KEY_LOW_BRIGHTNESS_VALUE = "key_oled_low_brightness_value";
    public static final String KEY_LOW_GRAY_BRIGHTNESS_VALUE = "key_low_gray_brightness_value";
    public static final String KEY_MIN_DFPS = "key_min_dfps";
    public static final String KEY_NIGHT_MODE_LOW_BRIGHTNESS_VALUE = "key_night_mode_low_brightness_value";
    public static final String KEY_NIGHT_MODE_VALUE = "key_night_mode_value";
    public static final String KEY_PROMOTION_FEATURES = "key_promotion_features";
    public static final String KEY_SCENE_CONFIGS = "key_scene_configs";
    public static final String KEY_SCENE_DISABLE_REASONS = "key_scene_disable_reasons";
    public static final String KEY_SCENE_ENABLE = "key_scene_enable";
    public static final String KEY_SF_IDLE_CONFIG = "key_sf_idle_config";
    public static final String KEY_TOUCHMAX_FOLLOW_ANIMATION_FPS = "key_touchmax_follow_animation_fps";
    public static final String KEY_TOUCHMAX_FOLLOW_ANIMATION_FPS_RESOLUTION = "key_touchmax_follow_animation_fps_resolution";
    public static final String KEY_TOUCHMIN_FOLLOW_TOUCHMAX_IN_SF_IDLE = "key_touchmin_follow_touchmax_in_sf_idle";
    public static final String KEY_TOUCH_BOOST_DURATION = "key_touch_boost_duration";
    public static final String KEY_TOUCH_MIN_FPS = "key_touch_min_fps";
    public static final String KEY_USE_BRIGHTNESS_MODE = "key_use_brightness_mode";
    public static final String KEY_USE_NIGHT_MODE_FIX_RATE = "key_use_night_mode_fix_rate";
    public static final String KEY_VERSION = "key_version";
    public static final String KEY_WINDOW_FLAGS = "key_window_flags";
    private static final int LOW_FPS_COM_EPSILON = 1;
    private static final int MSG_STYLUS_STANDING = 1;
    public static Map<Integer, ArrayList<String>> NEED_DATA_COLLECTOR_SPECIAL_PAKS = null;
    public static Map<Integer, ArrayList<String>> NEED_DATA_COLLECTOR_SPECIAL_REASON = null;
    private static int NIGHT_MODE_VALUE = 0;
    public static final int PHONE_MAX_PUBLIC_FPS;
    private static final String PRIVATE_FPS_LIST;
    public static final String PROMOTION_DISABLE_DEFAULT_STATE;
    private static final boolean PROMOTION_SUPPORTED;
    public static final String QHD = "1260x2800";
    private static final ArrayList<String> RESPECT_APP_REQUEST_LIST;
    private static final int STYLUS_CONNECTED = 1;
    private static final int STYLUS_DISCONNECTED = 0;
    private static final int STYLUS_MOVING = 2;
    private static final int STYLUS_STICKED = 4;
    private static final String TAG = "RefreshRateAdjuster";
    private static final int USER_AUTO_REFRESH_RATE_MODE = 1;
    private static final boolean USE_GLOBAL_INPUT;
    private static int sAdjustFpsByNightMode;
    private static int sAdjustWindowMaxFps;
    private static int sAnimationMinDurationTime;
    private static int sAnimationReleaseDelayedTime;
    private static boolean sAppRequestRefreshRateLimited;
    private static boolean sBbkLogOn;
    private static boolean sBluetoothPencilConnected;
    private static int sBrightnessValue;
    private static int sChargedType;
    private static boolean sDFpsEnable;
    private static boolean sDebug;
    public static boolean sDisableDC1P;
    private static DisplayObserver sDisplayObserver;
    private static int sEnableAdjustFpsByBluetoothPencil;
    private static boolean sEnableAdjustFpsTouchIdleState;
    private static boolean sEnableTouchMinFollowTouchMax;
    private static boolean sEnableVerifyConfigByDisplayRate;
    private static int sFeatureSupported;
    private static boolean sGameStandardPromotionMode;
    private static GlobalBroadcastReceiver sGlobalBroadcastReceiver;
    private static int sHighGrayBrightnessValue;
    public static int sIdleRefreshRate;
    public static int sIdleTime;
    private static GloabalInputEventReceiver sInputEventReceiver;
    private static boolean sInsetControllerAnimationSupported;
    private static int sIs1H1PMode;
    private static boolean sIsDC1PMode;
    private static boolean sIsStylusMoving;
    private static int sLimitFpsForSmartWindow;
    private static int sLowBrightnessThdNightMode;
    private static int sLowBrightnessValue;
    private static int sLowGrayBrightnessValue;
    private static Handler sMainHandler;
    private static int sMinDFps;
    private static IProcessObserver sProcessObserver;
    private static int sPromotionDisableState;
    private static boolean sPromotionEnabled;
    private static int sPromotionFeatures;
    private static boolean sPromotionSupported;
    private static int sScreenBrightness;
    public static boolean sSfIdleState;
    private static boolean sSmartWindowState;
    private static int sTouchBoostDuration;
    private static boolean sTouchMaxFollowAnimationFps;
    private static String sTouchMaxFollowAnimationFpsResolution;
    private static int sTouchMinFps;
    private static int sUseBrightnessMode;
    private static boolean sUseNightModeFixRate;
    private static UserSettingObserver sUserSettingObserver;

    static {
        IS_SUPPORTED = SystemProperties.getBoolean("persist.sys.vivo.refresh_rate_adjuster", true) && SystemProperties.getBoolean("persist.sys.vivo.refresh_rate_manager", true);
        DISABLE_CONFIG_BITS = SystemProperties.getBoolean("persist.sys.rms.disable_config_bits", false);
        PHONE_MAX_PUBLIC_FPS = SystemProperties.getInt("persist.vivo.phone.fps_max", 120);
        PROMOTION_SUPPORTED = SystemProperties.getBoolean("persist.debug.promotion_supported", true);
        IS_OLED_PANEL = "amoled".equals(SystemProperties.get(LcmProperty.PANEL_TYPE, "").toLowerCase());
        PRIVATE_FPS_LIST = SystemProperties.get("persist.sys.private_fps", "");
        USE_GLOBAL_INPUT = SystemProperties.getBoolean("persist.debug.use_global_input", false);
        HAS_PRIVATE_FPS = !TextUtils.isEmpty(PRIVATE_FPS_LIST);
        DEFAULT_LOW_BRIGHTNESS_VALUE = SensorConfig.algoFloatMap255(SensorConfig.lcm2Algo(SensorConfig.nit2Lcm(90.0d)));
        NIGHT_MODE_VALUE = 1;
        DISPLAY_MANAGER = PhysicalDisplayManager.getInstance();
        GRAY_MANAGER = GrayTrackerManager.getInstance();
        sUseBrightnessMode = SystemProperties.getInt("persist.sys.use_brightness_mode", 1);
        sLowBrightnessValue = DEFAULT_LOW_BRIGHTNESS_VALUE;
        sTouchBoostDuration = 3000;
        sAppRequestRefreshRateLimited = true;
        sDFpsEnable = true;
        sMinDFps = 10;
        sTouchMinFps = 60;
        sScreenBrightness = 100;
        sAnimationReleaseDelayedTime = 100;
        sAnimationMinDurationTime = AnimationUtils.INDICATOR_HIDE_DURATION;
        sFeatureSupported = -1;
        sBbkLogOn = false;
        sDebug = false;
        sBluetoothPencilConnected = false;
        sEnableAdjustFpsByBluetoothPencil = 0;
        sEnableVerifyConfigByDisplayRate = false;
        sChargedType = 0;
        sTouchMaxFollowAnimationFps = false;
        sUseNightModeFixRate = true;
        sSfIdleState = false;
        sEnableAdjustFpsTouchIdleState = false;
        sEnableTouchMinFollowTouchMax = false;
        sSmartWindowState = false;
        sLimitFpsForSmartWindow = -1;
        sPromotionEnabled = true;
        sPromotionSupported = false;
        sGameStandardPromotionMode = false;
        sPromotionFeatures = 1;
        sIdleTime = 0;
        sIdleRefreshRate = 0;
        sPromotionDisableState = 0;
        sIs1H1PMode = 0;
        PROMOTION_DISABLE_DEFAULT_STATE = SystemProperties.get("ro.vivo.promotion_disable_default_state");
        sAdjustFpsByNightMode = -1;
        sLowBrightnessThdNightMode = -1;
        sBrightnessValue = -1;
        sTouchMaxFollowAnimationFpsResolution = "";
        sAdjustWindowMaxFps = -1;
        FOLLOW_ROOT_TASK_FPS_PAKS = new ArrayList<>();
        ADJUST_ACTIVITY_FPS_BY_ORIENTATION = new ArrayList<>();
        IS_SUPPORT_DC18_PULSE_V1 = FtFeature.isFeatureSupport("vivo.hardware.dc_18_pulse");
        IS_SUPPORT_DC18_PULSE_V2 = LcmFeature.BRIGHTNESS_POLICY_VERSION_2.equals(FtFeature.getFeatureAttribute("vivo.hardware.dc_18_pulse", "version", "1.0"));
        IS_SUPPORT_DC18_PULSE = IS_SUPPORT_DC18_PULSE_V1 && IS_SUPPORT_DC18_PULSE_V2;
        sIsDC1PMode = false;
        sDisableDC1P = false;
        sIsStylusMoving = false;
        RESPECT_APP_REQUEST_LIST = new ArrayList<>(Arrays.asList("android.gameframerate.cts"));
        ACTIVITY_IN_TASK_NO_ANIMATION_LIST = new HashMap<>();
        ACTIVITY_IN_TASK_CUSTOM_ANIMATION_LIST = new HashMap<>();
        ACTIVITY_IN_HIGH_REFRESH_STYLUS_LIST = new HashSet<>();
        sInsetControllerAnimationSupported = false;
        NEED_DATA_COLLECTOR_SPECIAL_PAKS = new HashMap();
        NEED_DATA_COLLECTOR_SPECIAL_REASON = new HashMap();
        sProcessObserver = new IProcessObserver.Stub() { // from class: com.vivo.services.rms.display.GlobalConfigs.1
            public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities) {
                RefreshRateAdjuster.getInstance().getSceneManager().onForegroundActivitiesChanged(pid, foregroundActivities);
            }

            public void onProcessDied(int pid, int uid) {
            }

            public void onForegroundServicesChanged(int pid, int uid, int serviceTypes) {
            }

            public void onProcessStarted(int pid, int processUid, int packageUid, String packageName, String processName) {
            }
        };
    }

    public static void initialize(Context context, Looper looper) {
        sMainHandler = new Handler(looper);
        if (IS_SUPPORTED) {
            setFeatureSupported(true);
            sUserSettingObserver = new UserSettingObserver(sMainHandler);
            sUserSettingObserver.observe(context);
            sGlobalBroadcastReceiver = new GlobalBroadcastReceiver();
            sGlobalBroadcastReceiver.observe(context, sMainHandler);
            sDisplayObserver = new DisplayObserver(sMainHandler);
            PhysicalDisplay display = DISPLAY_MANAGER.getMainPhysicalDisplay();
            if (display != null) {
                Settings.System.putFloat(context.getContentResolver(), "peak_refresh_rate", display.getMaxRefreshRate());
            }
            sLowGrayBrightnessValue = GRAY_MANAGER.getSampleBrightLowThd();
            sHighGrayBrightnessValue = GRAY_MANAGER.getSampleBrightHighThd();
            if (USE_GLOBAL_INPUT) {
                try {
                    IWindowManager wms = IWindowManager.Stub.asInterface(ServiceManager.getService("window"));
                    InputChannel inputChannel = wms.monitorInput("input_hook");
                    sInputEventReceiver = new GloabalInputEventReceiver(inputChannel, looper);
                } catch (RemoteException e) {
                }
            }
            registerProcessObserver();
        }
    }

    public static void setConfigs(Bundle bundle) {
        synchronized (GlobalConfigs.class) {
            try {
                String value = bundle.getString(KEY_LOW_BRIGHTNESS_VALUE, null);
                if (value != null) {
                    setLowBrightnessValue(Integer.parseInt(value));
                }
            } catch (NumberFormatException e) {
            }
            try {
                String value2 = bundle.getString(KEY_GRAY_THRESHOLD_VALUE, null);
                if (value2 != null) {
                    GRAY_MANAGER.setGrayThreshold(Integer.parseInt(value2));
                }
            } catch (NumberFormatException e2) {
            }
            try {
                String value3 = bundle.getString(KEY_LOW_GRAY_BRIGHTNESS_VALUE, null);
                if (value3 != null) {
                    setLowGrayBrightnessValue(Integer.parseInt(value3));
                    GRAY_MANAGER.setSampleBrightLowThd(Integer.parseInt(value3));
                }
            } catch (NumberFormatException e3) {
            }
            try {
                String value4 = bundle.getString(KEY_HIGH_GRAY_BRIGHTNESS_VALUE, null);
                if (value4 != null) {
                    setHighGrayBrightnessValue(Integer.parseInt(value4));
                    GRAY_MANAGER.setSampleBrightHighThd(Integer.parseInt(value4));
                }
            } catch (NumberFormatException e4) {
            }
            try {
                String value5 = bundle.getString(KEY_ENABLE_GRAY_TRACK_VALUE, null);
                if (value5 != null) {
                    GRAY_MANAGER.setGrayEnable(Boolean.parseBoolean(value5));
                }
            } catch (NumberFormatException e5) {
            }
            try {
                String value6 = bundle.getString(KEY_NIGHT_MODE_VALUE, null);
                if (value6 != null) {
                    setNightModeValue(Integer.parseInt(value6));
                }
            } catch (NumberFormatException e6) {
            }
            try {
                String value7 = bundle.getString(KEY_TOUCH_BOOST_DURATION, null);
                if (value7 != null) {
                    setTouchBoostDuration(Integer.parseInt(value7));
                }
            } catch (NumberFormatException e7) {
            }
            try {
                String value8 = bundle.getString(KEY_ANIMATION_RELEASE_DELAYED_TIME, null);
                if (value8 != null) {
                    setAnimationReleaseDelayedTime(Integer.parseInt(value8));
                }
            } catch (NumberFormatException e8) {
            }
            try {
                String value9 = bundle.getString(KEY_MIN_DFPS, null);
                if (value9 != null) {
                    setMinDFps(Integer.parseInt(value9));
                }
            } catch (NumberFormatException e9) {
            }
            try {
                String value10 = bundle.getString(KEY_TOUCH_MIN_FPS, null);
                if (value10 != null) {
                    setTouchMinFps(Integer.parseInt(value10));
                }
            } catch (NumberFormatException e10) {
            }
            String value11 = bundle.getString(KEY_USE_BRIGHTNESS_MODE, null);
            if (value11 != null) {
                setUseBrightnessMode(Integer.parseInt(value11));
            }
            String value12 = bundle.getString(KEY_CONFIG_BITS_ALLOWED_BRIGHTNESS, null);
            if (value12 != null) {
                setConfigBitsAllowedBrightness(value12);
            }
            String value13 = bundle.getString(KEY_DFPS_ENABLE, null);
            if (value13 != null) {
                setDFpsEnable(Boolean.parseBoolean(value13));
            }
            String value14 = bundle.getString(KEY_APP_REQUEST_REFRESH_RATE_LIMITED, null);
            if (value14 != null) {
                setAppRequestRefreshRateLimited(Boolean.parseBoolean(value14));
            }
            try {
                String value15 = bundle.getString(KEY_WINDOW_FLAGS, null);
                if (value15 != null) {
                    WindowRequestManager.getInstance().setFlags(parseInteger(value15));
                }
            } catch (NumberFormatException e11) {
            }
            try {
                String value16 = bundle.getString(KEY_ENABLE_ADJUST_FPS_BY_BLUETOOTH_PENCIL, null);
                if (value16 != null) {
                    sEnableAdjustFpsByBluetoothPencil = Integer.parseInt(value16);
                }
            } catch (NumberFormatException e12) {
            }
            try {
                String value17 = bundle.getString(KEY_ENABLE_VERIFY_CONFIG_BY_DISPLATE_RATE, null);
                if (value17 != null) {
                    setVerifyConfigDisplayRate(Boolean.parseBoolean(value17));
                }
            } catch (NumberFormatException e13) {
            }
            try {
                String value18 = bundle.getString(KEY_TOUCHMAX_FOLLOW_ANIMATION_FPS, null);
                if (value18 != null) {
                    setTouchMaxFollowAnimationFps(Boolean.parseBoolean(value18));
                }
            } catch (NumberFormatException e14) {
            }
            try {
                String value19 = bundle.getString(KEY_ENABLE_PROMOTION, null);
                if (value19 != null) {
                    sPromotionEnabled = Boolean.parseBoolean(value19);
                }
            } catch (NumberFormatException e15) {
            }
            try {
                String value20 = bundle.getString(KEY_PROMOTION_FEATURES, null);
                if (value20 != null) {
                    sPromotionFeatures = parseInteger(value20);
                }
            } catch (NumberFormatException e16) {
            }
            try {
                String value21 = bundle.getString(KEY_SF_IDLE_CONFIG, null);
                if (value21 != null) {
                    updateSfIdleConfig(value21);
                }
            } catch (NumberFormatException e17) {
            }
            try {
                String value22 = bundle.getString(KEY_TOUCHMIN_FOLLOW_TOUCHMAX_IN_SF_IDLE, null);
                if (value22 != null) {
                    updateTouchMinFollowTouchMaxInSfIdleConfig(Integer.parseInt(value22));
                }
            } catch (NumberFormatException e18) {
            }
            try {
                String value23 = bundle.getString(KEY_FOLLOW_ROOT_TASK_FPS_PAKS, null);
                if (value23 != null) {
                    updateFollowRootTaskFpsPaks(value23);
                }
            } catch (NumberFormatException e19) {
            }
            try {
                String value24 = bundle.getString(KEY_USE_NIGHT_MODE_FIX_RATE, null);
                if (value24 != null) {
                    setUseNightModeFixRate(Boolean.parseBoolean(value24));
                }
            } catch (NumberFormatException e20) {
            }
            try {
                String value25 = bundle.getString(KEY_ADJUST_TOUCHMAX_FPS_BY_NIGHT_MODE, null);
                if (value25 != null) {
                    sAdjustFpsByNightMode = parseInteger(value25);
                }
            } catch (NumberFormatException e21) {
            }
            try {
                String value26 = bundle.getString(KEY_NIGHT_MODE_LOW_BRIGHTNESS_VALUE, null);
                if (value26 != null) {
                    sLowBrightnessThdNightMode = parseInteger(value26);
                }
            } catch (NumberFormatException e22) {
            }
            try {
                String value27 = bundle.getString(KEY_BRIGHTNESS_VALUE, null);
                if (value27 != null) {
                    sBrightnessValue = parseInteger(value27);
                }
            } catch (NumberFormatException e23) {
            }
            try {
                String value28 = bundle.getString(KEY_TOUCHMAX_FOLLOW_ANIMATION_FPS_RESOLUTION, null);
                if (value28 != null) {
                    sTouchMaxFollowAnimationFpsResolution = value28;
                }
            } catch (NumberFormatException e24) {
            }
            try {
                String value29 = bundle.getString(KEY_ADJUST_TOUCH_MAX_FPS, null);
                if (value29 != null) {
                    sAdjustWindowMaxFps = parseInteger(value29);
                }
            } catch (NumberFormatException e25) {
            }
            try {
                String value30 = bundle.getString(KEY_ADJUST_ACTIVITY_FPS_BY_ORIENTATION, null);
                if (value30 != null) {
                    updateAdjustActivityFpsByOrientationPaks(value30);
                }
            } catch (NumberFormatException e26) {
            }
            try {
                String value31 = bundle.getString(KEY_ACTIVITY_IN_TASK_NO_ANIMATION_LIST, null);
                if (value31 != null) {
                    updateActivityInTaskNoAnimationList(value31);
                }
            } catch (NumberFormatException e27) {
            }
            try {
                String value32 = bundle.getString(KEY_ACTIVITY_IN_TASK_CUSTOM_ANIMATION_LIST, null);
                if (value32 != null) {
                    updateActivityInTaskCustomAnimationList(value32);
                }
            } catch (NumberFormatException e28) {
            }
            try {
                String value33 = bundle.getString(KEY_ACTIVITY_IN_HIGH_REFRESH_STYLUS_LIST, null);
                if (value33 != null) {
                    updateActivityInHighRefreshStylusList(value33);
                }
            } catch (NumberFormatException e29) {
            }
            try {
                String value34 = bundle.getString(KEY_INSET_CONTROLLER_ANIMATION_SUPPORTED, null);
                if (value34 != null) {
                    updateInsetsControllerAnimationSupported(Boolean.parseBoolean(value34));
                }
            } catch (NumberFormatException e30) {
            }
            try {
                String value35 = bundle.getString(KEY_LIMIT_FPS_FOR_SMART_WINDOW, null);
                if (value35 != null) {
                    sLimitFpsForSmartWindow = parseInteger(value35);
                }
            } catch (NumberFormatException e31) {
            }
            try {
                String value36 = bundle.getString(KEY_DATA_COLLECTOR_SPECIAL_PAKS, null);
                if (value36 != null) {
                    updataDataCollectorSpecialPaks(value36.trim(), true);
                }
            } catch (NumberFormatException e32) {
            }
            try {
                String value37 = bundle.getString(KEY_DATA_COLLECTOR_SPECIAL_REASON, null);
                if (value37 != null) {
                    updataDataCollectorSpecialPaks(value37.trim(), false);
                }
            } catch (NumberFormatException e33) {
            }
            try {
                String value38 = bundle.getString(KEY_DATA_COLLECTOR_DURATION_THRESHOLD, null);
                if (value38 != null) {
                    DataCollector.sDurationThreshold = parseInteger(value38);
                }
            } catch (NumberFormatException e34) {
            }
            RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
        }
    }

    public static void updataDataCollectorSpecialPaks(String value, boolean isPaks) {
        TextUtils.SimpleStringSplitter stringSplitter = new TextUtils.SimpleStringSplitter('-');
        stringSplitter.setString(value.trim());
        Iterator<String> it = stringSplitter.iterator();
        while (it.hasNext()) {
            String str = it.next();
            int index = str.indexOf("=");
            if (index != -1) {
                try {
                    int flag = parseInteger(str.substring(0, index));
                    int position = 0;
                    String part2 = str.substring(index + 1);
                    TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter('|');
                    splitter.setString(part2);
                    ArrayList<String> list = new ArrayList<>();
                    Iterator<String> it2 = splitter.iterator();
                    while (it2.hasNext()) {
                        String pkgName = it2.next();
                        list.add(pkgName.trim());
                    }
                    while (flag != 0) {
                        if ((flag & 1) != 0) {
                            ArrayList<String> paks = isPaks ? NEED_DATA_COLLECTOR_SPECIAL_PAKS.computeIfAbsent(Integer.valueOf(1 << position), new Function() { // from class: com.vivo.services.rms.display.GlobalConfigs$$ExternalSyntheticLambda0
                                @Override // java.util.function.Function
                                public final Object apply(Object obj) {
                                    return GlobalConfigs.lambda$updataDataCollectorSpecialPaks$0((Integer) obj);
                                }
                            }) : NEED_DATA_COLLECTOR_SPECIAL_REASON.computeIfAbsent(Integer.valueOf(1 << position), new Function() { // from class: com.vivo.services.rms.display.GlobalConfigs$$ExternalSyntheticLambda1
                                @Override // java.util.function.Function
                                public final Object apply(Object obj) {
                                    return GlobalConfigs.lambda$updataDataCollectorSpecialPaks$1((Integer) obj);
                                }
                            });
                            paks.addAll(list);
                        }
                        flag >>= 1;
                        position++;
                    }
                } catch (NumberFormatException e) {
                }
            }
        }
    }

    static /* synthetic */ ArrayList lambda$updataDataCollectorSpecialPaks$0(Integer k) {
        return new ArrayList();
    }

    static /* synthetic */ ArrayList lambda$updataDataCollectorSpecialPaks$1(Integer k) {
        return new ArrayList();
    }

    public static void updateInsetsControllerAnimationSupported(boolean value) {
        sInsetControllerAnimationSupported = value;
    }

    public static boolean isInsetsControllerAnimationSupported() {
        return sInsetControllerAnimationSupported;
    }

    public static int getAdjustFpsByNightMode() {
        return sAdjustFpsByNightMode;
    }

    public static int getLimitFpsForSmartWindow() {
        return sLimitFpsForSmartWindow;
    }

    public static void updateSmartWindowState(int pid, int mode, boolean begin) {
        if ((mode == 106 || mode == 6) && sSmartWindowState != begin) {
            sSmartWindowState = begin;
            RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
        }
    }

    public static boolean getSmartWindowState() {
        return sSmartWindowState;
    }

    public static void updateFollowRootTaskFpsPaks(String value) {
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter('|');
        splitter.setString(value);
        Iterator<String> it = splitter.iterator();
        while (it.hasNext()) {
            String pkgName = it.next();
            FOLLOW_ROOT_TASK_FPS_PAKS.add(pkgName.trim());
        }
    }

    public static void updateAdjustActivityFpsByOrientationPaks(String value) {
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter('|');
        splitter.setString(value);
        Iterator<String> it = splitter.iterator();
        while (it.hasNext()) {
            String pkgName = it.next();
            ADJUST_ACTIVITY_FPS_BY_ORIENTATION.add(pkgName.trim());
        }
    }

    public static void updateActivityInTaskNoAnimationList(String value) {
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter('|');
        splitter.setString(value);
        Iterator<String> it = splitter.iterator();
        while (it.hasNext()) {
            String title = it.next();
            String pkgName = title.replaceAll("\\s", "");
            String type = SystemAutoRecoverService.WindowItem.ALL_WINDOW_TAG;
            int index = title.indexOf("_");
            if (index != -1) {
                pkgName = title.substring(0, index);
                type = title.substring(index + 1);
            }
            ACTIVITY_IN_TASK_NO_ANIMATION_LIST.put(pkgName.replaceAll("\\s", ""), type);
        }
    }

    public static void updateActivityInTaskCustomAnimationList(String value) {
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter('|');
        splitter.setString(value);
        Iterator<String> it = splitter.iterator();
        while (it.hasNext()) {
            String title = it.next();
            String pkgName = title.replaceAll("\\s", "");
            int index = title.indexOf("=");
            int animationEndTime = 0;
            if (index != -1) {
                pkgName = title.substring(0, index);
                try {
                    animationEndTime = parseInteger(title.substring(index + 1));
                } catch (NumberFormatException e) {
                }
            }
            ACTIVITY_IN_TASK_CUSTOM_ANIMATION_LIST.put(pkgName.replaceAll("\\s", ""), Integer.valueOf(animationEndTime));
        }
    }

    public static void updateActivityInHighRefreshStylusList(String value) {
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter('|');
        splitter.setString(value);
        Iterator<String> it = splitter.iterator();
        while (it.hasNext()) {
            String pkgName = it.next();
            ACTIVITY_IN_HIGH_REFRESH_STYLUS_LIST.add(pkgName.trim());
        }
        VLog.d("RefreshRateAdjuster", "isStylusInput, ACTIVITY_IN_HIGH_REFRESH_STYLUS_LIST=" + ACTIVITY_IN_HIGH_REFRESH_STYLUS_LIST);
    }

    public static void updateSfIdleConfig(String value) {
        String[] idleConfig = value.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        if (idleConfig.length == 2) {
            if (Integer.parseInt(idleConfig[0]) > 0) {
                SfUtils.setRefreshRateManagerServer();
                setSfIdleTime(Integer.parseInt(idleConfig[0]));
                sIdleRefreshRate = Integer.parseInt(idleConfig[1]);
                setEnableAdjustFpsTouchIdleState(Integer.parseInt(idleConfig[0]) > 0);
            }
        }
    }

    public static void updateTouchMinFollowTouchMaxInSfIdleConfig(int value) {
        SfUtils.setRefreshRateManagerServer();
        setSfIdleTime(value);
        setEnableTouchMinFollowTouchMax(value > 0);
    }

    public static void setSfIdleTime(int idletime) {
        if (sIdleTime != idletime) {
            sIdleTime = Math.max(sIdleTime, idletime);
            SfUtils.setIdleTime(sIdleTime);
        }
    }

    public static boolean isFeatureSupported() {
        return sFeatureSupported == 1 && IS_SUPPORTED;
    }

    public static boolean isFeatureSupportedV2() {
        return sFeatureSupported == -1 ? IS_SUPPORTED : sFeatureSupported == 1 && IS_SUPPORTED;
    }

    public static void setFeatureSupported(boolean enable) {
        boolean enable2 = enable && IS_SUPPORTED;
        sFeatureSupported = enable2 ? 1 : 0;
        SfUtils.enableVivoFrameRate(enable2);
    }

    public static int getAnimationRefreshRate() {
        return WindowRequestManager.getInstance().getAnimationRefreshRate();
    }

    public static boolean isAnimationHighRate() {
        return WindowRequestManager.getInstance().isAnimationHighRate();
    }

    public static boolean isActivitySwitchHightRate() {
        return WindowRequestManager.getInstance().isActivitySwitchHightRate();
    }

    public static void setPromotionSupported(boolean supported) {
        if (supported) {
            SystemProperties.set("persist.sys.promotion_supported", "true");
        }
        sPromotionSupported = supported;
        if (sUserSettingObserver != null) {
            sUserSettingObserver.updatePromotionDisableState();
            sUserSettingObserver.updateDC1PMode();
        }
    }

    public static boolean isPromotionSupported() {
        return sPromotionSupported && PROMOTION_SUPPORTED;
    }

    public static void setGameStandardPromotionMode(boolean isGameStandardPromotionEnable) {
        sGameStandardPromotionMode = isGameStandardPromotionEnable;
    }

    public static boolean isPromotionEnabled(int displayIdx) {
        return isPromotionSupported() && sPromotionEnabled && isDisplayEnablePromotion(displayIdx);
    }

    public static boolean isDisplayEnablePromotion(int displayIdx) {
        if ((sPromotionDisableState & 2) == 0 || displayIdx != 0) {
            return (sPromotionDisableState & 1) == 0 || displayIdx != 1;
        }
        return false;
    }

    public static boolean isSupportedConfigBits(PhysicalDisplay display, int configBits) {
        return (display.getIdx() != 1 || (sIs1H1PMode & 1) == 0) ? (isEnableDC1P() && (configBits & 2048) == 0) ? false : true : (configBits & 512) != 0;
    }

    public static boolean isEnableDC1P() {
        PhysicalDisplay display = DISPLAY_MANAGER.getDefaultDisplay();
        return sIsDC1PMode && !sDisableDC1P && !isGameMode() && display.isSupportDC1P();
    }

    public static boolean isEnable1H1P() {
        return sIs1H1PMode > 0;
    }

    public static void updateDc1pStateInScreenOff() {
        sDisableDC1P = false;
        sUserSettingObserver.updateGameMode();
    }

    public static boolean isMemcPassMode(int configsBits) {
        return (configsBits & 4096) != 0;
    }

    public static boolean isPromotionDisableFeatures() {
        return !TextUtils.isEmpty(PROMOTION_DISABLE_DEFAULT_STATE);
    }

    public static int getPromotionFeatures() {
        return sPromotionFeatures;
    }

    private static void setAppRequestRefreshRateLimited(boolean limited) {
        if (sAppRequestRefreshRateLimited != limited) {
            sAppRequestRefreshRateLimited = limited;
        }
    }

    private static void setVerifyConfigDisplayRate(boolean verify) {
        if (sEnableVerifyConfigByDisplayRate != verify) {
            sEnableVerifyConfigByDisplayRate = verify;
        }
    }

    public static boolean enableVerifyConfigByDisplayRate() {
        return sEnableVerifyConfigByDisplayRate;
    }

    public static boolean isAppRequestRefreshRateLimited() {
        return sAppRequestRefreshRateLimited;
    }

    public static int getAppRequestRefreshRate(PhysicalDisplay display, int reqFps) {
        if (sAppRequestRefreshRateLimited) {
            int maxFps = getUserSettingMaxRefreshRate();
            if (maxFps == PHONE_MAX_PUBLIC_FPS) {
                maxFps = display.getMaxRefreshRate();
            }
            return Math.min(reqFps, maxFps);
        }
        return reqFps;
    }

    public static boolean isUseBrightness() {
        switch (sUseBrightnessMode) {
            case 1:
                return IS_OLED_PANEL;
            case 2:
                return IS_OLED_PANEL || getUserSettingRefreshRateMode() > 85;
            case 3:
                return true;
            default:
                return false;
        }
    }

    public static boolean isUseIdle(PhysicalDisplay display) {
        return !GRAY_MANAGER.isGrayEnable() || display.getBrightness() > getHighGrayBrightnessValue();
    }

    public static boolean adjustWindowMaxFpsEnable(PhysicalDisplay display) {
        if (getAdjustWindowMaxFps() != -1 && isUseBrightness() && display.isBrightnessLow()) {
            return true;
        }
        return false;
    }

    public static int getAdjustWindowMaxFps() {
        return sAdjustWindowMaxFps;
    }

    private static void setUseBrightnessMode(int mode) {
        sUseBrightnessMode = mode;
    }

    public static void setNightModeValue(int value) {
        NIGHT_MODE_VALUE = value;
    }

    public static void setLowBrightnessValue(int threshold) {
        sLowBrightnessValue = threshold;
    }

    public static void setTouchMaxFollowAnimationFps(boolean enable) {
        sTouchMaxFollowAnimationFps = enable;
    }

    public static boolean getTouchMaxFollowAnimationFps() {
        return sTouchMaxFollowAnimationFps;
    }

    public static void setUseNightModeFixRate(boolean enable) {
        sUseNightModeFixRate = enable;
    }

    public static boolean getUseNightModeFixRate() {
        return sUseNightModeFixRate;
    }

    public static int getLowBrightnessThdByNightMode() {
        return sLowBrightnessThdNightMode;
    }

    public static int getBrightnessThd() {
        return sBrightnessValue;
    }

    public static String getTouchMaxFollowAnimationFpsResolution() {
        return sTouchMaxFollowAnimationFpsResolution;
    }

    public static int getLowBrightnessValue() {
        return GRAY_MANAGER.isGrayEnable() ? sLowGrayBrightnessValue : sLowBrightnessValue;
    }

    public static void setLowGrayBrightnessValue(int lowGrayBrightnessValue) {
        sLowGrayBrightnessValue = lowGrayBrightnessValue;
    }

    public static int getLowGrayBrightnessValue() {
        return sLowGrayBrightnessValue;
    }

    public static void setHighGrayBrightnessValue(int highGrayBrightnessValue) {
        sHighGrayBrightnessValue = highGrayBrightnessValue;
    }

    public static int getHighGrayBrightnessValue() {
        if (sHighGrayBrightnessValue > 0) {
            return sHighGrayBrightnessValue;
        }
        return 255;
    }

    private static void setConfigBitsAllowedBrightness(String brightnessStr) {
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter('|');
        splitter.setString(brightnessStr);
        try {
            Iterator<String> it = splitter.iterator();
            while (it.hasNext()) {
                String entry = it.next();
                int index = entry.indexOf("=");
                if (index != -1) {
                    DISPLAY_MANAGER.setConfigBitsAllowedBrightness(parseInteger(entry.substring(0, index)), parseInteger(entry.substring(index + 1)));
                }
            }
        } catch (NumberFormatException e) {
            VLog.d("RefreshRateAdjuster", "setConfigBitsAllowed error:" + e.getMessage());
        }
    }

    public static void setDFpsEnable(boolean enable) {
        if (sDFpsEnable != enable) {
            sDFpsEnable = enable;
        }
    }

    public static boolean isDFpsEnable() {
        return sDFpsEnable;
    }

    public static boolean isUserSettings60() {
        return isSameFps(getUserSettingRefreshRateMode(), 60);
    }

    public static int getScreenBrightness() {
        return sScreenBrightness;
    }

    public static void setAnimationReleaseDelayedTime(int time) {
        sAnimationReleaseDelayedTime = time;
    }

    public static int animationReleaseDelayedTime() {
        return sAnimationReleaseDelayedTime;
    }

    public static int animationMinDurationTime() {
        return sAnimationMinDurationTime;
    }

    public static int getMinDFps() {
        return sMinDFps;
    }

    public static void setMinDFps(int fps) {
        sMinDFps = fps;
    }

    public static int getMinFps() {
        return sTouchMinFps;
    }

    public static void setTouchMinFps(int fps) {
        if (sTouchMinFps != fps) {
            sTouchMinFps = fps;
        }
    }

    public static int getVsyncRate() {
        int vsyncPeriod = SfUtils.getVsyncPeriod();
        if (vsyncPeriod > 0) {
            return 1000000000 / vsyncPeriod;
        }
        return 0;
    }

    public static void onScreenBrightnessChanged(int displayId, int screenBrightness, int screenState) {
        sScreenBrightness = screenBrightness;
        if (isFeatureSupported()) {
            PhysicalDisplayManager.getInstance().updateBrightnessState(displayId, screenBrightness, screenState);
        }
    }

    public static boolean isNightMode() {
        if (sUserSettingObserver != null) {
            return sUserSettingObserver.isNightMode();
        }
        return false;
    }

    public static boolean isNovaIcMode() {
        if (sUserSettingObserver != null) {
            return sUserSettingObserver.isNovaIcMode();
        }
        return false;
    }

    public static void updataChargedType(int chargedType) {
        if (sChargedType != chargedType) {
            sChargedType = chargedType;
            RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
        }
    }

    public static boolean isWirelessCharged() {
        return sChargedType == 4;
    }

    public static boolean isLowPowerMode() {
        if (sUserSettingObserver != null) {
            return sUserSettingObserver.isLowPowerMode();
        }
        return false;
    }

    public static boolean isGameMode() {
        if (sUserSettingObserver != null) {
            return sUserSettingObserver.isGameMode();
        }
        return false;
    }

    public static int getPromotionDisableState() {
        return sPromotionDisableState;
    }

    public static String getGameModePkgName() {
        if (sUserSettingObserver != null) {
            return sUserSettingObserver.getGameModePkgName();
        }
        return null;
    }

    public static boolean isModeSupported(String modeStr) {
        if ("*".equals(modeStr)) {
            return true;
        }
        try {
            return isModeSupported(Integer.parseInt(modeStr));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static boolean isModeSupported(int mode) {
        if (mode == 1) {
            return true;
        }
        PhysicalDisplay display = DISPLAY_MANAGER.getMainPhysicalDisplay();
        return display.isFpsSupported(mode);
    }

    public static int convertFps(float refreshRate) {
        return (int) (0.2f + refreshRate);
    }

    public static boolean isSameFps(int fps1, int fps2) {
        return Math.abs(fps1 - fps2) <= (fps1 < 60 ? 1 : 3);
    }

    public static boolean isSameSparseArray(SparseArray<?> l, SparseArray<?> r) {
        if (l == r) {
            return true;
        }
        if (l == null || r == null || l.size() != r.size()) {
            return false;
        }
        if (l.size() == 0) {
            return true;
        }
        for (int i = 0; i < l.size(); i++) {
            if (!Objects.equals(r.valueAt(i), l.valueAt(i))) {
                return false;
            }
        }
        return true;
    }

    public static int parseInteger(String value) {
        if (value.startsWith("0x") || value.startsWith("0X")) {
            return Integer.parseInt(value.substring(2), 16);
        }
        return Integer.parseInt(value);
    }

    public static boolean isIgnoreInput(PhysicalDisplay display) {
        if (!isUseBrightness()) {
            return false;
        }
        if (display.isBrightnessLow()) {
            return true;
        }
        if (IS_OLED_PANEL && isNightMode() && getUseNightModeFixRate()) {
            return true;
        }
        return false;
    }

    public static boolean adjustFpsByNightModeEnable() {
        return IS_OLED_PANEL && isNightMode() && getAdjustFpsByNightMode() != -1;
    }

    public static boolean isAllowDump() {
        return SystemProperties.getBoolean("persist.rms.allow_dump", false) || SystemProperties.getBoolean("persist.sys.rms.allow_dump", false);
    }

    public static int getTouchBoostDuration() {
        return sTouchBoostDuration;
    }

    public static void setTouchBoostDuration(int duration) {
        sTouchBoostDuration = duration;
    }

    public static boolean hasPrivateFps() {
        return HAS_PRIVATE_FPS;
    }

    public static boolean isPrivateFps(int fps) {
        if (!HAS_PRIVATE_FPS) {
            return false;
        }
        return PRIVATE_FPS_LIST.contains(String.valueOf(fps));
    }

    public static int getUserSettingRefreshRateMode() {
        if (sUserSettingObserver != null) {
            return sUserSettingObserver.getUserRefreshRateMode();
        }
        return -1;
    }

    public static boolean isUserSettingAutoMode() {
        return getUserSettingRefreshRateMode() == 1;
    }

    public static int getUserSettingMaxRefreshRate() {
        if (sUserSettingObserver != null) {
            return sUserSettingObserver.getUserMaxRefreshRate();
        }
        return -1;
    }

    public static int getUserSettingMinRefreshRate() {
        if (sUserSettingObserver != null) {
            return sUserSettingObserver.getUserMinRefreshRate();
        }
        return -1;
    }

    public static int getGameMoreFpsValue() {
        if (sUserSettingObserver != null) {
            return sUserSettingObserver.getGameMoreFpsValue();
        }
        return 0;
    }

    public static DisplayObserver getDisplayObserver() {
        return sDisplayObserver;
    }

    public static void updateBbkLogStatus() {
        sBbkLogOn = "yes".equals(SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL));
    }

    public static void setDebug(boolean enable) {
        sDebug = enable;
    }

    public static boolean isDebug() {
        return sDebug || sBbkLogOn;
    }

    public static boolean isNeedRespectApp(String packageName) {
        return RESPECT_APP_REQUEST_LIST.contains(packageName);
    }

    public static boolean isActivityInTaskNoAnimation(String winTitle, String type) {
        if (ACTIVITY_IN_TASK_NO_ANIMATION_LIST.containsKey(winTitle)) {
            return ACTIVITY_IN_TASK_NO_ANIMATION_LIST.get(winTitle).equals(SystemAutoRecoverService.WindowItem.ALL_WINDOW_TAG) || ACTIVITY_IN_TASK_NO_ANIMATION_LIST.get(winTitle).contains(type);
        }
        return false;
    }

    public static int getActivityCustomAnimationEndTime(String winTitle) {
        if (ACTIVITY_IN_TASK_CUSTOM_ANIMATION_LIST.containsKey(winTitle)) {
            return ACTIVITY_IN_TASK_CUSTOM_ANIMATION_LIST.get(winTitle).intValue();
        }
        return 0;
    }

    public static void setEnableTouchMinFollowTouchMax(boolean enableTouchMinFollowTouchMax) {
        sEnableTouchMinFollowTouchMax = enableTouchMinFollowTouchMax;
    }

    public static boolean enableTouchMinFollowTouchMax() {
        return sEnableTouchMinFollowTouchMax && enableSfIdle() && !isUserSettings60();
    }

    public static void setEnableAdjustFpsTouchIdleState(boolean enableAdjustFpsTouchIdleState) {
        sEnableAdjustFpsTouchIdleState = enableAdjustFpsTouchIdleState;
    }

    public static boolean enableAdjustFpsTouchIdleState() {
        return sEnableAdjustFpsTouchIdleState && enableSfIdle() && !isUserSettings60();
    }

    public static void setSfIdleState(boolean isIdle, boolean request) {
        if ((!RefreshRateAdjuster.getInstance().isMotionEventUnfinished() || !isIdle) && sSfIdleState != isIdle) {
            sSfIdleState = isIdle;
            if (request) {
                RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
            }
            Iterator<PhysicalDisplay> it = DISPLAY_MANAGER.getPhysicalDisplays().iterator();
            while (it.hasNext()) {
                PhysicalDisplay display = it.next();
                display.mDataCollector.onIdleEvent();
            }
        }
    }

    public static boolean enableSfIdle() {
        return sIdleTime > 0;
    }

    public static boolean isSfIdleState() {
        return sSfIdleState;
    }

    public static void registerProcessObserver() {
        try {
            ActivityManagerNative.getDefault().registerProcessObserver(sProcessObserver);
        } catch (Exception e) {
            VLog.e("RefreshRateAdjuster", "error registerProcessObserver " + e);
        }
    }

    private static class UserSettingObserver extends ContentObserver {
        private static final String KEY_GAME_MODE_PKG = "current_game_package";
        private static final String KEY_IS_DC1P_MODE = "vivo_dc_18_pulse_state";
        private static final String KEY_IS_GAME_MODE = "is_game_mode";
        private static final String KEY_NIGHT_MODE = "vivo_nightmode_used";
        private static final String KEY_POWER_SAVE_TYPE = "power_save_type";
        private static final String KEY_USER_SETTING_RESOLUTION = "vivo_screen_resolution";
        private static final int LOW_POWER_MODE_TYPE = 2;
        private static final int NORMAL_POWER_MODE_TYPE = 1;
        private Context mContext;
        private boolean mGameMode;
        private int mGameMoreFpsValue;
        private String mGamePkgName;
        private boolean mIsLowPowerMode;
        private int mNightMode;
        private int mNovaIcMode;
        int mUserMaxRefreshRate;
        int mUserMinRefreshRate;
        int mUserRefreshRateMode;
        private static final Uri URI_USER_SETTING_RESOLUTION = Settings.System.getUriFor("vivo_screen_resolution");
        private static final String KEY_USER_SETTING_REFRESH_RATE = "vivo_screen_refresh_rate_mode";
        private static final Uri URI_USER_SETTING_REFRESH_RATE = Settings.Global.getUriFor(KEY_USER_SETTING_REFRESH_RATE);
        private static final Uri URI_KEY_NIGHT_MODE = Settings.System.getUriFor("vivo_nightmode_used");
        private static final String KEY_NOVA_IC_MODE = "vivo_nova_ic_mode";
        private static final Uri URI_NOVA_IC_MODE = Settings.System.getUriFor(KEY_NOVA_IC_MODE);
        private static final Uri URI_POWER_SAVE_TYPE = Settings.System.getUriFor("power_save_type");
        private static final Uri URI_GAME_MODE_PKG = Settings.System.getUriFor("current_game_package");
        private static final String KEY_GAME_STANDARD_PROMOTION_MODE = "game_standard_promotion_mode";
        private static final Uri URI_GAME_STANDARD_PROMOTION_MODE = Settings.System.getUriFor(KEY_GAME_STANDARD_PROMOTION_MODE);
        private static final String KEY_GAME_SCENE_MORE_FPS = "game_scene_more_fps";
        private static final Uri URI_GAME_SCENE_MORE_FPS = Settings.System.getUriFor(KEY_GAME_SCENE_MORE_FPS);
        private static final String KEY_VIVO_PROMOTION_DISABLE_STATE = "vivo_disable_promotion_state";
        private static final Uri URI_VIVO_PROMOTION_DISABLE_STATE = Settings.Secure.getUriFor(KEY_VIVO_PROMOTION_DISABLE_STATE);
        private static final String KEY_STYLUS_CONNECT_STATE = "stylus_connect_state";
        private static final Uri URI_STYLUS_CONNECT_STATE = Settings.Global.getUriFor(KEY_STYLUS_CONNECT_STATE);
        private static final Uri URI_IS_DC1P_MODE = Settings.Secure.getUriFor("vivo_dc_18_pulse_state");

        public UserSettingObserver(Handler handler) {
            super(handler);
            this.mUserRefreshRateMode = -1;
            this.mUserMinRefreshRate = -1;
            this.mUserMaxRefreshRate = -1;
            this.mNightMode = -2;
            this.mNovaIcMode = -1;
            this.mIsLowPowerMode = false;
            this.mGameMode = false;
            this.mGameMoreFpsValue = 0;
            this.mGamePkgName = null;
        }

        public void observe(Context context) {
            this.mContext = context;
            ContentResolver cr = context.getContentResolver();
            cr.registerContentObserver(URI_USER_SETTING_RESOLUTION, false, this, -1);
            cr.registerContentObserver(URI_USER_SETTING_REFRESH_RATE, false, this, 0);
            cr.registerContentObserver(URI_POWER_SAVE_TYPE, false, this, -1);
            cr.registerContentObserver(URI_KEY_NIGHT_MODE, false, this, -1);
            cr.registerContentObserver(URI_NOVA_IC_MODE, false, this, -1);
            cr.registerContentObserver(URI_GAME_MODE_PKG, false, this, -1);
            cr.registerContentObserver(URI_GAME_SCENE_MORE_FPS, false, this, -1);
            cr.registerContentObserver(URI_GAME_STANDARD_PROMOTION_MODE, false, this, -1);
            cr.registerContentObserver(URI_VIVO_PROMOTION_DISABLE_STATE, false, this, -1);
            cr.registerContentObserver(URI_STYLUS_CONNECT_STATE, false, this, 0);
            cr.registerContentObserver(URI_IS_DC1P_MODE, false, this, -1);
            updateAllSettings();
        }

        public void updateAllSettings() {
            updateResolution();
            updateNightMode();
            updateNovaIcMode();
            updateRefreshRateMode();
            updateLowPowerMode();
            updateGameMode();
            updateGameSceneFpsMode();
            updateGameStandardPromotionMode();
            updatePromotionDisableState();
            updateStylusState();
            updateDC1PMode();
        }

        public int getUserRefreshRateMode() {
            return this.mUserRefreshRateMode;
        }

        public boolean isAutoRefreshRateMode() {
            return this.mUserRefreshRateMode == 1;
        }

        public int getUserMinRefreshRate() {
            return this.mUserMinRefreshRate;
        }

        public int getUserMaxRefreshRate() {
            return this.mUserMaxRefreshRate;
        }

        public boolean isNightMode() {
            return this.mNightMode == GlobalConfigs.NIGHT_MODE_VALUE;
        }

        public boolean isLowPowerMode() {
            return this.mIsLowPowerMode;
        }

        public boolean isGameMode() {
            return this.mGameMode;
        }

        public boolean isNovaIcMode() {
            return this.mNovaIcMode != -1;
        }

        public String getGameModePkgName() {
            return this.mGamePkgName;
        }

        public int getGameMoreFpsValue() {
            return this.mGameMoreFpsValue;
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (URI_USER_SETTING_REFRESH_RATE.equals(uri)) {
                updateRefreshRateMode();
                return;
            }
            if (URI_KEY_NIGHT_MODE.equals(uri)) {
                updateNightMode();
                if (GlobalConfigs.isUseBrightness()) {
                    RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
                    return;
                }
                return;
            }
            if (URI_POWER_SAVE_TYPE.equals(uri)) {
                updateLowPowerMode();
                return;
            }
            if (URI_USER_SETTING_RESOLUTION.equals(uri)) {
                updateResolution();
                return;
            }
            if (URI_GAME_MODE_PKG.equals(uri)) {
                updateGameMode();
                return;
            }
            if (URI_NOVA_IC_MODE.equals(uri)) {
                updateNovaIcMode();
                return;
            }
            if (URI_GAME_SCENE_MORE_FPS.equals(uri)) {
                updateGameSceneFpsMode();
                return;
            }
            if (URI_GAME_STANDARD_PROMOTION_MODE.equals(uri)) {
                updateGameStandardPromotionMode();
                return;
            }
            if (URI_VIVO_PROMOTION_DISABLE_STATE.equals(uri)) {
                updatePromotionDisableState();
            } else if (URI_STYLUS_CONNECT_STATE.equals(uri)) {
                updateStylusState();
            } else if (URI_IS_DC1P_MODE.equals(uri)) {
                updateDC1PMode();
            }
        }

        private void updateResolution() {
            String resolution = Settings.System.getStringForUser(this.mContext.getContentResolver(), "vivo_screen_resolution", -2);
            if (resolution == null) {
                resolution = FtFeature.getFeatureAttribute("vivo.software.default.resolution", "default_res", "null");
                VLog.d("RefreshRateAdjuster", "Got default resolution from feature, resolution = " + resolution);
            }
            if (resolution != null && !resolution.equals("null")) {
                VLog.d("RefreshRateAdjuster", "updateResolution resolution=" + resolution);
                int index = resolution.indexOf("x");
                if (index != -1) {
                    try {
                        int width = Integer.valueOf(resolution.substring(0, index)).intValue();
                        int height = Integer.valueOf(resolution.substring(index + 1)).intValue();
                        RefreshRateAdjuster.getInstance().setResolution(width, height);
                    } catch (Exception e) {
                    }
                }
            }
        }

        private void updateNightMode() {
            int nightMode = Settings.System.getIntForUser(this.mContext.getContentResolver(), "vivo_nightmode_used", -2, -2);
            if (nightMode != this.mNightMode) {
                this.mNightMode = nightMode;
                VLog.d("RefreshRateAdjuster", "updateNightMode mode=" + this.mNightMode);
            }
        }

        private void updateNovaIcMode() {
            int novaIcMode = Settings.System.getIntForUser(this.mContext.getContentResolver(), KEY_NOVA_IC_MODE, -1, -2);
            if (this.mNovaIcMode != novaIcMode) {
                this.mNovaIcMode = novaIcMode;
                VLog.d("RefreshRateAdjuster", "updateNovaIcMode mode=" + this.mNovaIcMode);
                RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
            }
        }

        private int getMinRefreshRate() {
            int refreshRate;
            PhysicalDisplay display = GlobalConfigs.DISPLAY_MANAGER.getMainPhysicalDisplay();
            if (isAutoRefreshRateMode()) {
                refreshRate = display.getMinRefreshRate(GlobalConfigs.getMinFps(), Integer.MAX_VALUE);
            } else {
                refreshRate = Math.min(this.mUserRefreshRateMode, display.getMaxRefreshRate());
            }
            return Math.min(refreshRate, GlobalConfigs.PHONE_MAX_PUBLIC_FPS);
        }

        private int getMaxRefreshRate() {
            int refreshRate;
            PhysicalDisplay display = GlobalConfigs.DISPLAY_MANAGER.getMainPhysicalDisplay();
            if (this.mUserRefreshRateMode == 1) {
                refreshRate = display.getMaxRefreshRate();
            } else {
                refreshRate = Math.min(this.mUserRefreshRateMode, display.getMaxRefreshRate());
            }
            return Math.min(refreshRate, GlobalConfigs.PHONE_MAX_PUBLIC_FPS);
        }

        private void updateRefreshRateMode() {
            int mode = Settings.Global.getInt(this.mContext.getContentResolver(), KEY_USER_SETTING_REFRESH_RATE, 1);
            if (mode != 1 && mode < 60) {
                VLog.d("RefreshRateAdjuster", "updateRefreshRateMode abnormal mode=" + this.mUserRefreshRateMode);
                mode = 1;
            }
            if (mode != this.mUserRefreshRateMode) {
                this.mUserRefreshRateMode = mode;
                int min = getMinRefreshRate();
                int max = getMaxRefreshRate();
                if (max != this.mUserMaxRefreshRate) {
                    this.mUserMaxRefreshRate = max;
                }
                if (min != this.mUserMinRefreshRate) {
                    this.mUserMinRefreshRate = min;
                }
                GlobalConfigs.DISPLAY_MANAGER.updateUserSetting();
                PromotionSettings.onUserSettingsModeChanged();
                WindowRequestManager.getInstance().updateUserSetting();
                QoSInjectorImpl.getInstance().notifyRefreshRateMode(this.mUserRefreshRateMode);
                VLog.d("RefreshRateAdjuster", "updateRefreshRateMode mode=" + this.mUserRefreshRateMode);
            }
        }

        private void updateLowPowerMode() {
            boolean lowPowerMode = Settings.System.getIntForUser(this.mContext.getContentResolver(), "power_save_type", 1, -2) == 2;
            if (lowPowerMode != this.mIsLowPowerMode) {
                this.mIsLowPowerMode = lowPowerMode;
                RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
                Iterator<PhysicalDisplay> it = GlobalConfigs.DISPLAY_MANAGER.getPhysicalDisplays().iterator();
                while (it.hasNext()) {
                    PhysicalDisplay display = it.next();
                    display.mDataCollector.onLowPowerModeChanged(lowPowerMode);
                }
                VLog.d("RefreshRateAdjuster", "updateLowPowerMode mode=" + lowPowerMode);
            }
        }

        private void updateGameSceneFpsMode() {
            int gameMoreFpsValue = Settings.System.getIntForUser(this.mContext.getContentResolver(), KEY_GAME_SCENE_MORE_FPS, 0, -2);
            if (gameMoreFpsValue != this.mGameMoreFpsValue) {
                this.mGameMoreFpsValue = gameMoreFpsValue;
                RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
                VLog.d("RefreshRateAdjuster", "updateGameSceneFpsValue value=" + gameMoreFpsValue);
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void updateGameMode() {
            boolean isGameMode = Settings.System.getIntForUser(this.mContext.getContentResolver(), "is_game_mode", 0, -2) == 1;
            this.mGamePkgName = Settings.System.getStringForUser(this.mContext.getContentResolver(), "current_game_package", -2);
            if (!GlobalConfigs.sDisableDC1P && isGameMode) {
                GlobalConfigs.sDisableDC1P = true;
                VLog.d("RefreshRateAdjuster", "enterGameMode, DisableDC1P =" + GlobalConfigs.sDisableDC1P);
            }
            if (isGameMode != this.mGameMode) {
                this.mGameMode = isGameMode;
                if (isGameMode) {
                    VLog.d("RefreshRateAdjuster", "enterGameMode game=" + this.mGamePkgName);
                    if (GlobalConfigs.sMainHandler != null) {
                        GlobalConfigs.sMainHandler.postDelayed(new Runnable() { // from class: com.vivo.services.rms.display.GlobalConfigs.UserSettingObserver.1
                            @Override // java.lang.Runnable
                            public void run() {
                                PromotionAppManager.getInstance().enterGameMode(UserSettingObserver.this.mGamePkgName);
                            }
                        }, 1000L);
                    }
                } else {
                    VLog.d("RefreshRateAdjuster", "exitGameMode");
                }
                Iterator<PhysicalDisplay> it = GlobalConfigs.DISPLAY_MANAGER.getPhysicalDisplays().iterator();
                while (it.hasNext()) {
                    PhysicalDisplay disp = it.next();
                    disp.mDataCollector.onGameModeStateChanged(isGameMode);
                }
                RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
            }
        }

        private void updateGameStandardPromotionMode() {
            boolean isGameStandardPromotionMode = Settings.System.getIntForUser(this.mContext.getContentResolver(), KEY_GAME_STANDARD_PROMOTION_MODE, 0, -2) != 0;
            GlobalConfigs.setGameStandardPromotionMode(isGameStandardPromotionMode);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void updatePromotionDisableState() {
            if (!GlobalConfigs.isPromotionSupported() || !GlobalConfigs.isPromotionDisableFeatures()) {
                return;
            }
            int is1H1PMode = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), KEY_VIVO_PROMOTION_DISABLE_STATE, Integer.parseInt(GlobalConfigs.PROMOTION_DISABLE_DEFAULT_STATE), -2);
            if (GlobalConfigs.sIs1H1PMode != is1H1PMode) {
                GlobalConfigs.sIs1H1PMode = is1H1PMode;
            }
            GlobalConfigs.sPromotionDisableState = GlobalConfigs.sIs1H1PMode;
            WindowRequestManager.getInstance().updatePromotionDisableState(GlobalConfigs.sPromotionDisableState);
            RefreshRateAdjuster.getInstance().requestUpdateActiveConfig(true);
            PromotionSettings.onPromotionStateChanged();
        }

        private void updateStylusState() {
            int stylusState = Settings.Global.getInt(this.mContext.getContentResolver(), KEY_STYLUS_CONNECT_STATE, 0);
            if ((stylusState & 1) != 0 && (stylusState & 2) != 0 && (stylusState & 4) == 0) {
                GlobalConfigs.onStylusMovingEvent();
            } else {
                GlobalConfigs.onStylusStandingEvent();
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void updateDC1PMode() {
            if (!GlobalConfigs.IS_SUPPORT_DC18_PULSE) {
                VLog.d("RefreshRateAdjuster", "DC1P is not supported");
                return;
            }
            GlobalConfigs.sIsDC1PMode = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "vivo_dc_18_pulse_state", 1, -2) == 0;
            VLog.d("RefreshRateAdjuster", "updateDC1PMode =" + GlobalConfigs.sIsDC1PMode);
            if (!GlobalConfigs.sIsDC1PMode && GlobalConfigs.sDisableDC1P) {
                GlobalConfigs.sDisableDC1P = false;
            }
            if (GlobalConfigs.isPromotionSupported()) {
                GlobalConfigs.sPromotionDisableState = GlobalConfigs.sIsDC1PMode ? 3 : 0;
                PromotionSettings.onPromotionStateChanged();
            }
            WindowRequestManager.getInstance().updateDC1PMode(GlobalConfigs.sIsDC1PMode ? 1 : 0);
            RefreshRateAdjuster.getInstance().requestUpdateActiveConfig(true);
        }
    }

    private static class GlobalBroadcastReceiver extends BroadcastReceiver {
        private GlobalBroadcastReceiver() {
        }

        public void observe(Context context, Handler handler) {
            IntentFilter filter = new IntentFilter();
            filter.addAction("android.intent.action.USER_SWITCHED");
            filter.addAction("android.bluetooth.input.profile.action.CONNECTION_STATE_CHANGED");
            context.registerReceiverAsUser(this, UserHandle.CURRENT, filter, null, handler);
        }

        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        /* JADX WARN: Removed duplicated region for block: B:11:0x0020  */
        @Override // android.content.BroadcastReceiver
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void onReceive(android.content.Context r3, android.content.Intent r4) {
            /*
                r2 = this;
                java.lang.String r0 = r4.getAction()
                int r1 = r0.hashCode()
                switch(r1) {
                    case -1021360715: goto L16;
                    case 959232034: goto Lc;
                    default: goto Lb;
                }
            Lb:
                goto L20
            Lc:
                java.lang.String r1 = "android.intent.action.USER_SWITCHED"
                boolean r1 = r0.equals(r1)
                if (r1 == 0) goto Lb
                r1 = 0
                goto L21
            L16:
                java.lang.String r1 = "android.bluetooth.input.profile.action.CONNECTION_STATE_CHANGED"
                boolean r1 = r0.equals(r1)
                if (r1 == 0) goto Lb
                r1 = 1
                goto L21
            L20:
                r1 = -1
            L21:
                switch(r1) {
                    case 0: goto L29;
                    case 1: goto L25;
                    default: goto L24;
                }
            L24:
                goto L2d
            L25:
                onBluetoothStateChanged(r4)
                goto L2d
            L29:
                onUserSwitched()
            L2d:
                return
            */
            throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.rms.display.GlobalConfigs.GlobalBroadcastReceiver.onReceive(android.content.Context, android.content.Intent):void");
        }

        private static void onUserSwitched() {
            VLog.d("RefreshRateAdjuster", "onUserSwitched");
            if (GlobalConfigs.sUserSettingObserver != null) {
                GlobalConfigs.sUserSettingObserver.updateAllSettings();
            }
        }

        private static void onBluetoothStateChanged(Intent intent) {
            VLog.d("RefreshRateAdjuster", "onBluetoothStateChanged");
            BluetoothDevice device = (BluetoothDevice) intent.getParcelableExtra("android.bluetooth.device.extra.DEVICE");
            int state = intent.getIntExtra("android.bluetooth.profile.extra.STATE", -1);
            if (isVivoPencil(device)) {
                if (state == 2) {
                    GlobalConfigs.updateBluetoothState(true);
                } else if (state == 0) {
                    GlobalConfigs.updateBluetoothState(false);
                }
            }
        }

        private static boolean isVivoPencil(BluetoothDevice bluetoothDevice) {
            String bluetoothDeviceName = bluetoothDevice.getName();
            return bluetoothDeviceName != null && (bluetoothDeviceName.contains("vivo Pencil") || bluetoothDeviceName.contains("iQOO Pencil")) && !bluetoothDeviceName.contains("dfu");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void updateBluetoothState(boolean connected) {
        if (sBluetoothPencilConnected != connected) {
            sBluetoothPencilConnected = connected;
            VLog.d("RefreshRateAdjuster", "updateBluetoothState, connected = " + connected);
            DISPLAY_MANAGER.getMainPhysicalDisplay();
            RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
        }
    }

    public static boolean isBluetoothPencilConnected() {
        return sBluetoothPencilConnected;
    }

    public static boolean isEnableAdjustFpsByBluetoothPencil() {
        return (sEnableAdjustFpsByBluetoothPencil & 1) != 0;
    }

    public static boolean isEnableAdjustFpsByBluetoothPencilInGameMode() {
        return (sEnableAdjustFpsByBluetoothPencil & 2) != 0;
    }

    public static boolean isStylusMoving() {
        return sIsStylusMoving;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void onStylusStandingEvent() {
        if (sIsStylusMoving && !sMainHandler.hasMessages(1)) {
            sMainHandler.sendEmptyMessageDelayed(1, 10000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void onStylusMovingEvent() {
        if (sMainHandler.hasMessages(1)) {
            sMainHandler.removeMessages(1);
        } else if (!sIsStylusMoving) {
            sIsStylusMoving = true;
            RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
        }
    }

    private static class MainHandler extends Handler {
        private MainHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    GlobalConfigs.updateStylusStateToStanding();
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void updateStylusStateToStanding() {
        sIsStylusMoving = false;
        RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
    }

    public static boolean adjustFpsByCondition(PhysicalDisplay display) {
        if (QHD.equals(display.getDisplayResolution())) {
            return isNightMode() && display.getBrightness() <= getBrightnessThd();
        }
        if (HD.equals(display.getDisplayResolution())) {
            return isNightMode() && display.getBrightness() <= getLowGrayBrightnessValue();
        }
        return false;
    }

    public static boolean isTouchMaxFollowAnimation(PhysicalDisplay display) {
        if (!TextUtils.isEmpty(sTouchMaxFollowAnimationFpsResolution)) {
            return sTouchMaxFollowAnimationFpsResolution.equals(display.getDisplayResolution());
        }
        return false;
    }

    public static boolean isStylusTargetWindow(String targetPackageName) {
        if (ACTIVITY_IN_HIGH_REFRESH_STYLUS_LIST.contains(targetPackageName)) {
            return true;
        }
        Iterator<String> it = ACTIVITY_IN_HIGH_REFRESH_STYLUS_LIST.iterator();
        while (it.hasNext()) {
            String activityName = it.next();
            if (targetPackageName.startsWith(activityName)) {
                return true;
            }
        }
        return false;
    }

    private static final class DisplayObserver extends DisplayEventReceiver {
        public DisplayObserver(Handler handler) {
            super(handler.getLooper(), 0, 3);
        }

        public void onModeChanged(long timestampNanos, long physicalDisplayId, int configId, long renderPeriod) {
            PhysicalDisplay display;
            if (GlobalConfigs.isFeatureSupported() && (display = GlobalConfigs.DISPLAY_MANAGER.getPhysicalDisplay(physicalDisplayId)) != null && display.isMultiConfig()) {
                display.onModeChanged(configId);
            }
        }

        public void onHotplug(long timestampNanos, long physicalDisplayId, boolean connected) {
            PhysicalDisplay display;
            if (GlobalConfigs.isFeatureSupported() && (display = GlobalConfigs.DISPLAY_MANAGER.getPhysicalDisplay(physicalDisplayId)) != null) {
                display.onHotplug(connected);
            }
        }

        public void onFrameRateOverridesChanged(long timestampNanos, long physicalDisplayId, DisplayEventReceiver.FrameRateOverride[] overrides) {
            if (GlobalConfigs.isFeatureSupported() && overrides != null && GlobalConfigs.DISPLAY_MANAGER.isPhysicalDisplay(physicalDisplayId)) {
                WindowRequestManager.getInstance().updateFrameRateOverrides(overrides);
            }
        }
    }

    private static final class GloabalInputEventReceiver extends InputEventReceiver {
        public GloabalInputEventReceiver(InputChannel inputChannel, Looper looper) {
            super(inputChannel, looper);
        }

        public void onInputEvent(InputEvent event) {
            try {
                RefreshRateAdjuster.getInstance().notifyInputEvent(event);
            } finally {
                finishInputEvent(event, true);
            }
        }
    }
}
