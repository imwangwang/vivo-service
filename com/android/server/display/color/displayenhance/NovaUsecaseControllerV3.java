package com.android.server.display.color.displayenhance;

import android.app.ActivityTaskManager;
import android.app.KeyguardManager;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.graphics.Point;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArraySet;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.DisplayEventReceiver;
import android.view.MotionEvent;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.display.brightness.VivoNovaBrightness;
import com.android.server.display.color.VivoDispColor;
import com.android.server.display.color.colormanager.VivoColorManagerService;
import com.android.server.display.color.colormanager.VivoColorModeController;
import com.android.server.display.color.displayenhance.DisplayEnhanceNovaWhiteList;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.policy.DeviceStateProviderImpl;
import com.android.server.wm.ActivityTaskManagerService;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.novatek.visdisplay.VisdisplaySetting;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.display.DisplayConfig;
import com.vivo.services.rms.display.GlobalConfigs;
import com.vivo.services.rms.display.PhysicalDisplay;
import com.vivo.services.rms.display.PhysicalDisplayManager;
import com.vivo.services.rms.display.RefreshRateAdjuster;
import com.vivo.services.rms.display.SceneManager;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import vivo.common.IVivoDisplayEnhanceCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NovaUsecaseControllerV3 implements DisplayEnhanceListener, PowerTemperatureListener {
    public static final int ACTIVITY_DISPLAY_CHANGED = 4;
    public static final int ACTIVITY_STATE_DIED = 3;
    public static final int ACTIVITY_STATE_FINISHED = 2;
    public static final int ACTIVITY_STATE_PAUSED = 1;
    public static final int ACTIVITY_STATE_RESUMED = 0;
    private static final String APPS_MEMC_TOAST_STATUS = "apps_memc_toast_status";
    private static final String APPS_NR_TOAST_STATUS = "apps_nr_toast_status";
    private static final String APPS_SDR2HDR_TOAST_STATUS = "apps_sdr2hdr_toast_status";
    private static final String CALLBACK_EVENT_TYPE = "callback_event_type";
    private static final String CALLBACK_SET_FRAMEWORK_RESULT = "set_framework_result";
    private static final String CALLBACK_UPDATE_USECASE_ID = "update_usecase_id";
    private static final String CALLBACK_UPDATE_USECASE_RESULT = "update_usecase_result";
    private static final String CALLBACK_UPDATE_USECASE_STATUS = "update_usecase_status";
    private static final int CATEGORY_GAME = 1;
    private static final int CATEGORY_VIDEO = 0;
    private static final String DISPLAY_ENHANCE_GAME_MEMC_ACTIVATED = "gamecube_memc_effective";
    private static final String DISPLAY_ENHANCE_GAME_SDR2HDR_ACTIVATED = "gamecube_hawkeye_effective";
    private static final int EN_USECASE_ID_ANALOG = 0;
    private static final int EN_USECASE_ID_DISPLAY_1 = 1;
    private static final int EN_USECASE_ID_DISPLAY_2 = 5;
    private static final int FT_PASS_THROUGH = 1;
    private static final int FT_START_EVENT_CTL = 4;
    private static final int FT_STEP_TEMP_CTL = 2;
    private static final int GAME_BYPASS_TYPE = 56;
    private static final int GAME_EFFECT_DELAY = 100;
    private static final int GAME_LDSR_TYPE = 9;
    private static final int GAME_MEMC_TYPE = 258;
    private static final int GAME_SDR2HDR_TYPE = 8;
    private static final String IC_POWER_STATUS = "ic_power_status";
    private static final String INIT_MAIN_SWITCH_SETTING = "init_main_switch_setting";
    private static final String KEY_NOVA_IC_MODE = "vivo_nova_ic_mode";
    private static final String MEMC_APPS_SWITCH_SETTING = "memc_apps_switch_setting";
    private static final String MEMC_MAIN_SWITCH_SETTING = "memc_main_switch_setting";
    public static final String MEMC_SCENE_120 = "memc120";
    public static final String MEMC_SCENE_144 = "memc144";
    public static final String MEMC_SCENE_30 = "memc30";
    public static final String MEMC_SCENE_30_120 = "memc30-120";
    public static final String MEMC_SCENE_30_60 = "memc30-60";
    public static final String MEMC_SCENE_30_60_120 = "memc30-60-120";
    public static final String MEMC_SCENE_36_72_144 = "memc36-72-144";
    public static final String MEMC_SCENE_40_120 = "memc40-120";
    public static final String MEMC_SCENE_45_90 = "memc45-90";
    public static final String MEMC_SCENE_48_144 = "memc48-144";
    public static final String MEMC_SCENE_60 = "memc60";
    public static final String MEMC_SCENE_60_120 = "memc60-120";
    public static final String MEMC_SCENE_72_144 = "memc72-144";
    public static final String MEMC_SCENE_90 = "memc90";
    private static final String MEMC_USER_SWITCH_SETTING = "memc_user_switch_setting";
    private static final int MESSAGE_ACTIVITY_STATUS = 100;
    private static final int MESSAGE_BRIGHTNESS_CHANGE = 122;
    private static final int MESSAGE_CPU_HANG = 107;
    private static final int MESSAGE_CPU_HANG_2PASS = 115;
    private static final int MESSAGE_DANMAKU_CHANGE = 117;
    private static final int MESSAGE_DANMAKU_CLOSE_TIME_OUT = 118;
    private static final int MESSAGE_GAME_EFFECTIVE = 111;
    private static final int MESSAGE_GOTO_SLEEP = 123;
    private static final int MESSAGE_HW_RESET_COMPLETE = 108;
    private static final int MESSAGE_LOW_POWER_CHANGE = 119;
    private static final int MESSAGE_MINISCREEN_MODE = 114;
    private static final int MESSAGE_MULTI_WINDOW_CHANGE = 112;
    private static final int MESSAGE_POWER_OFF = 125;
    private static final int MESSAGE_PT_SET_MODE_FAILED = 124;
    private static final int MESSAGE_RELEASE_FPS_TIME_OUT = 116;
    private static final int MESSAGE_RETURN_LAUNCHER = 121;
    private static final int MESSAGE_SEND_COMMAND = 113;
    private static final int MESSAGE_SURFACEVIEW_CHANGE = 103;
    private static final int MESSAGE_TEMPERATURE_CHANGE = 120;
    private static final int MESSAGE_TOUCH_TIMEOUT = 126;
    private static final int MESSAGE_UI_VISIBLE_CHANGE = 104;
    public static final String NOVA_MEMC_STATUS = "nova_memc_status";
    public static final String NOVA_SDR2HDR_STATUS = "nova_sdr2hdr_status";
    public static final String NOVA_SR_STATUS = "nova_sr_status";
    private static final String NR_APPS_SWITCH_SETTING = "nr_apps_switch_setting";
    private static final String NR_MAIN_SWITCH_SETTING = "nr_main_switch_setting";
    public static final int POWER_TYPE_LOW = 2;
    public static final int POWER_TYPE_MONSTER = 5;
    private static final String SDR2HDR_APPS_SWITCH_SETTING = "sdr2hdr_apps_switch_setting";
    private static final String SDR2HDR_MAIN_SWITCH_SETTING = "sdr2hdr_main_switch_setting";
    private static final int SF_GET_FRAMERATEHELPER_FPS = 110008;
    private static final String SPLIT_PANEL_MODE_CHANGE_URI = "in_multi_window";
    private static final String SUPER_RESOLUTION_MAIN_SWITCH_SETTING = "super_resolution_switch_setting";
    static final String TAG = "NovaUsecaseControllerV3";
    public static final int USECASE_EXECUTE_TIME_OUT = 0;
    private static final int VIDEO_MEMC_MAX_TEMP = 41;
    private static final int VIDEO_MEMC_MIN_TEMP = 38;
    public static final String VIVO_SR_STATUS = "vivo_sr_status";
    private boolean ENABLE_IC;
    private CountDownLatch mAnimationLatch;
    private ActivityTaskManagerService mAtms;
    private AudioManager mAudioManager;
    private Handler mCallbackHandler;
    private HandlerThread mCallbackHandlerThread;
    private Context mContext;
    private Thread mDanmakuThread;
    private DataReportNova mDataReportNova;
    private Display mDisplay;
    private DisplayEnhanceNovaWhiteList mDisplayEnhanceNovaWhiteList;
    private DisplayManager mDisplayManager;
    private volatile CountDownLatch mFpsLatch;
    private Handler mHandler;
    private HandlerThread mHandlerThread;
    private KeyguardManager mKeyguardManager;
    private boolean mLtop_360_mode;
    private final ContentObserver mMiniScreenStatusObserver;
    private final ContentObserver mSDR2HDRObserver;
    private boolean mSupportMultiRes;
    private volatile CountDownLatch mUsecaseLatch;
    private UsecaseState.UsecaseStateBuilder mUsecaseStateBuilder;
    private VisdisplaySetting mVisdisplaySetting;
    private VivoDispColor mVivoDispColor;
    private DisplayObserver sDisplayObserver;
    private static boolean DEBUG = SystemProperties.getBoolean(LcmProperty.DISPLAYIC_DEBUG, true);
    private static final String BBK_PRODUCT_MODEL = SystemProperties.get("ro.vivo.product.model");
    private static final String PLATFORM_INFO = SystemProperties.get(ISystemPropKey.PRODUCT_SOLUTION, "unknown");
    public static final Uri URI_TEST_TEMP_CHANGE = Settings.Global.getUriFor("setting_for_tempure_limit");
    public static final Uri URI_TEST_USECASE_COMMOND = Settings.Global.getUriFor("nova_usecase_test_command");
    public static final Uri URI_TEST_DANMAKU_CHANGE = Settings.Global.getUriFor("nova_video_memc_hasdanmaku");
    public static final Uri URI_SUP_POWER_SAVE_TYPE = Settings.Secure.getUriFor(SystemState.POWER_SAVE_STATE_TYPE);
    public static final Uri URI_SCREEN_BRIGHTNESS = Settings.System.getUriFor("screen_brightness");
    public static final Uri URI_SCREEN_BRIGHTNESS_FLOAT = Settings.System.getUriFor("screen_brightness_float");
    public static final HashMap<String, Integer> sMemcSceneArray = new HashMap<>();
    private final Object mUsecaseLock = new Object();
    private int TEMPERATURE_MAX = 99;
    private List<String> mMemcSupportList = null;
    private HashMap<String, HashMap<String, DisplayEnhanceNovaWhiteList.PackageCtrlInfo>> mPackageWhiteListMap = new HashMap<>();
    private final HashMap<String, HashMap<IBinder, RemoteCallbackWrapper>> mIcCallbackList = new HashMap<>();
    private int mTemperature = 18;
    private ContentResolver mContentResolver = null;
    private boolean mIsMultWindow = false;
    private boolean mIsMiniScreenMode = false;
    private boolean mNeedReleaseFps = false;
    private int mAccquireFps = -1;
    private int mRequestFpsConfigBits = -1;
    private int mActiveConfigBits = -1;
    private boolean mDisableApSharpness = false;
    private long mHandle = -1;
    private long mTimeStartMemc = 0;
    private int mCurUsecaseID = 0;
    private Map<String, Bundle> mAppCommandMap = new LinkedHashMap();
    private String mCurrentResumedActivityName = "";
    private PhysicalDisplay mDefaultPhysicalDisplay = null;
    private DisplayEnhanceToast mDisplayEnhanceToast = null;
    private DisplayMetrics mDisplayMetrics = new DisplayMetrics();
    private int mScreenWidth = 1080;
    private int mScreenHeight = 1920;
    private volatile boolean mStopListenFps = false;
    private int mLastFrameCount = 0;
    private int mMemcMinFps = 33;
    private int mMemcMaxFps = 55;
    private int mMemcFrameDelay = 4;
    private int mSceneModeId = 0;
    private int mPendingSceneModeId = 0;
    private boolean mVisualEnhanceChanged = false;
    private int mLastActiveConfigId = -1;
    private int mGameMemcFtFlags = 0;
    private boolean mGotoSleep = false;
    private boolean mIsGameUsecaseSwitching = false;
    private boolean mAllowStepTempCtl = false;
    private boolean isPtParamParsed = false;
    private int ptOriginalWidth = 0;
    private int ptOriginalHeight = 0;
    private int ptTargetWidth = 0;
    private int ptTargetHeight = 0;
    private boolean mGameMemcStepTempCtl = false;
    private boolean mGameMemcStartEventCtl = false;
    private int mGameMemcStepTempCtlFps = 0;
    private int mGameMemcStepTempCtlTargetFps = 0;
    private String mCurrentCommand = "Category:0,DispRes:0,MEMC:0,vivo-AISR:0,NVT-AISR:0,LDSR:0,Sharpness:0,SDR2HDR:0";
    private UsecaseState mCurrentState = null;
    private int mMemcMainSwitchState = 0;
    private int mSdr2hdrMainSwitchState = 0;
    private int mNrMainSwitchState = 0;
    private int mSuperResolutionMainSwitchState = 0;
    private int mGameSdr2hdrLevel = 0;
    private int mGameMemcFps = 0;
    private int mGameLdsr = 0;
    private int mGameMemcTargetFps = 0;
    private int mVideoLdsr = 0;
    private boolean mGameFpsChanged = false;
    private boolean mIsGameAnalogBypass = false;
    private int mDisplayStatus = -1;
    private String mIcVersion = "";
    private int mGlobalFps = 60;
    private Point mMaxResolution = new Point(-1, -1);
    private boolean mIsControllerByApp = false;
    private ApplicationPackageObserver mAppObserver = null;
    private VivoColorModeController mVivoColorManager = null;
    private final DisplayManager.DisplayListener mDisplayListener = new DisplayManager.DisplayListener() { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV3.1
        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayAdded(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayRemoved(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayChanged(int displayId) throws Throwable {
            if (NovaUsecaseControllerV3.this.mDisplay == null) {
                return;
            }
            VSlog.e(NovaUsecaseControllerV3.TAG, "onDisplayChanged displayId:" + displayId + " cur displayId = " + NovaUsecaseControllerV3.this.mDisplay.getDisplayId() + " state = " + NovaUsecaseControllerV3.this.mDisplay.getState());
            if (displayId == NovaUsecaseControllerV3.this.mDisplay.getDisplayId()) {
                if (NovaUsecaseControllerV3.this.mDisplay.getState() == 1) {
                    NovaUsecaseControllerV3.this.stopMonitorThread();
                    if (!NovaUsecaseControllerV3.this.isAnalogBypass()) {
                        NovaUsecaseControllerV3.this.setAnalogBypass(NovaUsecaseControllerV3.this.mUsecaseStateBuilder.build(), "screen off");
                        NovaUsecaseControllerV3.this.releaseFpsSafely("screen off");
                    }
                    if (NovaUsecaseControllerV3.this.mDisplayStatus != NovaUsecaseControllerV3.this.mDisplay.getState()) {
                        VSlog.e(NovaUsecaseControllerV3.TAG, "onDisplayChanged displayId:" + displayId + " STATE_OFF ");
                        NovaUsecaseControllerV3.this.mVisdisplaySetting.enableWatchdog(0);
                    }
                } else if (NovaUsecaseControllerV3.this.mDisplay.getState() == 2 && NovaUsecaseControllerV3.this.mDisplayStatus != NovaUsecaseControllerV3.this.mDisplay.getState()) {
                    VSlog.e(NovaUsecaseControllerV3.TAG, "onDisplayChanged displayId:" + displayId + " STATE_ON ");
                    NovaUsecaseControllerV3.this.mVisdisplaySetting.enableWatchdog(1);
                    NovaUsecaseControllerV3.this.mGotoSleep = false;
                }
                NovaUsecaseControllerV3.this.mDisplayStatus = NovaUsecaseControllerV3.this.mDisplay.getState();
            }
        }
    };
    private VisdisplaySetting.OnEventListener mICListener = new VisdisplaySetting.OnEventListener() { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV3.4
        @Override // com.novatek.visdisplay.VisdisplaySetting.OnEventListener
        public void onEvent(VisdisplaySetting vis, int what, int arg1, int arg2, String arg3) {
            Message msg = NovaUsecaseControllerV3.this.mHandler.obtainMessage();
            VSlog.i(NovaUsecaseControllerV3.TAG, "VisdisplaySetting.OnEventListener: what " + Integer.toHexString(what) + " arg1 " + Integer.toHexString(arg1) + " arg2 " + Integer.toHexString(arg2) + " arg3 = " + arg3);
            switch (what) {
                case VisdisplaySetting.EVENT_ID_UI_DETECTION /* 60417 */:
                case VisdisplaySetting.EVENT_ID_BARRAGE_DETECTION /* 60419 */:
                case VisdisplaySetting.EVENT_ID_FRAMERATE_DETECTION /* 60420 */:
                default:
                    return;
                case VisdisplaySetting.EVENT_ID_HW_RESET_COMPLETE /* 60418 */:
                    NovaUsecaseControllerV3.this.handleEsdRecovery(VisdisplaySetting.EVENT_ID_HW_RESET_COMPLETE);
                    return;
                case VisdisplaySetting.EVENT_ID_CPU_HANG /* 60421 */:
                    break;
                case VisdisplaySetting.EVENT_ID_USECASE_DETECTION_START /* 60425 */:
                    NovaUsecaseControllerV3.this.handleSetUsecaseCallback(arg1, arg2, VisdisplaySetting.EVENT_ID_USECASE_DETECTION_START);
                    return;
                case VisdisplaySetting.EVENT_ID_USECASE_DETECTION_FINISH /* 60426 */:
                    NovaUsecaseControllerV3.this.handleSetUsecaseCallback(arg1, arg2, VisdisplaySetting.EVENT_ID_USECASE_DETECTION_FINISH);
                    try {
                        VSlog.i(NovaUsecaseControllerV3.TAG, "EVENT_ID_USECASE_DETECTION_FINISH  arg1  = " + Integer.toHexString(arg1) + " arg2 = " + Integer.toHexString(arg2));
                        if ((arg2 == NovaUsecaseControllerV3.this.mCurUsecaseID || arg2 == NovaUsecaseControllerV3.this.mPendingSceneModeId) && NovaUsecaseControllerV3.this.mUsecaseLatch != null) {
                            NovaUsecaseControllerV3.this.mSceneModeId = arg2;
                            NovaUsecaseControllerV3.this.mUsecaseLatch.countDown();
                            return;
                        }
                        return;
                    } catch (Exception e) {
                        e.printStackTrace();
                        return;
                    }
                case VisdisplaySetting.EVENT_ID_ABNORMAL_ERROR /* 60428 */:
                    VSlog.e(NovaUsecaseControllerV3.TAG, "EVENT_ID_ABNORMAL_ERROR!");
                    break;
                case VisdisplaySetting.EVENT_ID_CPU_HANG_2PASS /* 60433 */:
                    msg.what = 115;
                    NovaUsecaseControllerV3.this.removeMessage(115);
                    NovaUsecaseControllerV3.this.mHandler.sendMessageDelayed(msg, 0L);
                    NovaUsecaseControllerV3.this.handleEsdRecovery(VisdisplaySetting.EVENT_ID_CPU_HANG_2PASS);
                    return;
                case VisdisplaySetting.EVENT_ID_PT_SET_MODE_FAILED /* 60466 */:
                    msg.what = 124;
                    NovaUsecaseControllerV3.this.removeMessage(124);
                    NovaUsecaseControllerV3.this.mHandler.sendMessageDelayed(msg, 0L);
                    return;
            }
            msg.what = 107;
            NovaUsecaseControllerV3.this.removeMessage(107);
            NovaUsecaseControllerV3.this.mHandler.sendMessageDelayed(msg, 0L);
            NovaUsecaseControllerV3.this.handleEsdRecovery(VisdisplaySetting.EVENT_ID_CPU_HANG);
        }
    };
    private IBinder mSurfaceFlinger = null;
    private HashMap<String, Rect> mBlastScList = new HashMap<>();
    private VivoNovaBrightness.INovaBrightnessNitCallback mNovaBrightnessNitCallback = new VivoNovaBrightness.INovaBrightnessNitCallback() { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV3.7
        @Override // com.android.server.display.brightness.VivoNovaBrightness.INovaBrightnessNitCallback
        public void onBrightnessNitChanged(int displayId, float brightnessNit) {
            if (NovaUsecaseControllerV3.this.mHandler != null && NovaUsecaseControllerV3.this.ENABLE_IC) {
                Message msg = NovaUsecaseControllerV3.this.mHandler.obtainMessage();
                msg.obj = Integer.valueOf((int) brightnessNit);
                msg.what = 122;
                NovaUsecaseControllerV3.this.removeMessage(122);
                NovaUsecaseControllerV3.this.mHandler.sendMessageDelayed(msg, 0L);
            }
        }
    };

    static {
        sMemcSceneArray.put(MEMC_SCENE_30, 1);
        sMemcSceneArray.put(MEMC_SCENE_60, 2);
        sMemcSceneArray.put(MEMC_SCENE_90, 3);
        sMemcSceneArray.put(MEMC_SCENE_120, 4);
        sMemcSceneArray.put(MEMC_SCENE_144, 5);
        sMemcSceneArray.put(MEMC_SCENE_30_60, 6);
        sMemcSceneArray.put(MEMC_SCENE_36_72_144, 7);
        sMemcSceneArray.put(MEMC_SCENE_30_120, 8);
        sMemcSceneArray.put(MEMC_SCENE_45_90, 9);
        sMemcSceneArray.put(MEMC_SCENE_40_120, 10);
        sMemcSceneArray.put(MEMC_SCENE_60_120, 11);
        sMemcSceneArray.put(MEMC_SCENE_48_144, 12);
        sMemcSceneArray.put(MEMC_SCENE_72_144, 13);
        sMemcSceneArray.put(MEMC_SCENE_30_60_120, 15);
    }

    private boolean isScreenRotating() {
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int isGameSdr2hdrEnable() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), DISPLAY_ENHANCE_GAME_SDR2HDR_ACTIVATED, 0, -2);
    }

    private void setGameMemcFps(int targetFps) {
        Settings.System.putIntForUser(this.mContext.getContentResolver(), DISPLAY_ENHANCE_GAME_MEMC_ACTIVATED, targetFps, -2);
    }

    private int getGameMemcFps() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), DISPLAY_ENHANCE_GAME_MEMC_ACTIVATED, 0, -2);
    }

    public NovaUsecaseControllerV3(ActivityTaskManagerService atm, Context context) {
        this.ENABLE_IC = false;
        this.mDisplayEnhanceNovaWhiteList = null;
        this.mSupportMultiRes = true;
        this.mLtop_360_mode = false;
        this.mSDR2HDRObserver = new ContentObserver(this.mHandler) { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV3.2
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange, Uri uri) {
                try {
                    VSlog.e(NovaUsecaseControllerV3.TAG, "onChange: mGameSdr2hdrLevel:" + NovaUsecaseControllerV3.this.mGameSdr2hdrLevel + " isActivated = " + NovaUsecaseControllerV3.this.isGameSdr2hdrEnable());
                    NovaUsecaseControllerV3.this.isGameSdr2hdrEnable();
                    int unused = NovaUsecaseControllerV3.this.mGameSdr2hdrLevel;
                } catch (Exception e) {
                    VSlog.e(NovaUsecaseControllerV3.TAG, "onChange: SettingNotFoundException:" + e.getMessage());
                }
            }
        };
        this.mMiniScreenStatusObserver = new ContentObserver(this.mHandler) { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV3.3
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange, Uri uri) {
                try {
                    ContentResolver resolver = NovaUsecaseControllerV3.this.mContext.getContentResolver();
                    NovaUsecaseControllerV3.this.mIsMiniScreenMode = Settings.System.getIntForUser(resolver, "minscreen_state_switch", 0, -2) == 1;
                    VSlog.d(NovaUsecaseControllerV3.TAG, "onChange: mIsMiniScreenMode :" + NovaUsecaseControllerV3.this.mIsMiniScreenMode);
                    if (NovaUsecaseControllerV3.this.mIsMiniScreenMode) {
                        Message msg = NovaUsecaseControllerV3.this.mHandler.obtainMessage();
                        msg.what = 114;
                        NovaUsecaseControllerV3.this.mHandler.sendMessageDelayed(msg, 0L);
                    }
                } catch (Exception e) {
                    VSlog.e(NovaUsecaseControllerV3.TAG, "onChange: SettingNotFoundException:" + e.getMessage());
                }
            }
        };
        this.mAtms = atm;
        this.mContext = context;
        this.mVisdisplaySetting = new VisdisplaySetting(context);
        this.ENABLE_IC = isNovaAvailable() && SystemProperties.getBoolean(LcmProperty.DISPLAYIC_ENABLE, true);
        this.mSupportMultiRes = supportMultiResolution();
        this.mLtop_360_mode = getLtpoMode(360);
        VSlog.d(TAG, "init NovaUsecaseControllerV3 isNovaAvailable = " + isNovaAvailable() + "， ENABLE_IC = " + this.ENABLE_IC);
        if (this.ENABLE_IC) {
            this.mHandlerThread = new HandlerThread(TAG, 0);
            this.mHandlerThread.start();
            this.mCallbackHandlerThread = new HandlerThread("NovaDisplay_Callback", 0);
            this.mCallbackHandlerThread.start();
            this.mHandler = new UsecaseHandler(this.mHandlerThread.getLooper());
            this.mCallbackHandler = new UsecaseHandler(this.mCallbackHandlerThread.getLooper());
            VivoDisplayEnhanceManagerService.registerDisplayEnhanceListener(this);
            this.mDisplayEnhanceNovaWhiteList = DisplayEnhanceNovaWhiteList.getInstance(context);
            VivoDisplayEnhanceManagerService.registerPowerTempListener(this);
        }
    }

    public void init() {
        if (this.ENABLE_IC) {
            this.mDisplayManager = (DisplayManager) this.mContext.getSystemService(DisplayManager.class);
            this.mCallbackHandler.post(new Runnable() { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV3$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$init$0();
                }
            });
            this.mDisplay = this.mDisplayManager.getDisplay(0);
            this.mDefaultPhysicalDisplay = PhysicalDisplayManager.getInstance().getPhysicalDisplay(0);
            this.mHandler.post(new Runnable() { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV3$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() throws Throwable {
                    this.f$0.lambda$init$1();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$init$0() {
        this.mDisplayManager.registerDisplayListener(this.mDisplayListener, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$init$1() throws Throwable {
        this.mUsecaseStateBuilder = new UsecaseState().new UsecaseStateBuilder();
        this.mVivoDispColor = VivoDispColor.getInstance(this.mContext);
        this.sDisplayObserver = new DisplayObserver(this.mCallbackHandler);
        this.mDisplayEnhanceNovaWhiteList.loadWhiteListFormDisk();
        this.mAppObserver = ApplicationPackageObserver.getInstance(this.mContext);
        registerSplitScreenModeObserver();
        this.mPackageWhiteListMap = this.mDisplayEnhanceNovaWhiteList.mPackageWhiteListMap;
        this.mUsecaseStateBuilder.setGameMemcFps(getGameMemcFps());
        getMainSwitchState();
        this.mDataReportNova = new DataReportNova(this.mHandler);
        this.mDisplayEnhanceToast = DisplayEnhanceToast.getInstance(this.mContext);
        this.mDisplayEnhanceToast.initToastStatus(this.mDisplayEnhanceNovaWhiteList.mToastMap);
        SystemProperties.set(LcmProperty.DISPLAYIC_SUPPORT, LcmProperty.DEFAULT_DISPLAYIC_SUPPORT);
        this.mIcVersion = SystemProperties.get(LcmProperty.VIVO_NOVA_DISPLAY_VER, "NT72325_IC1.0_V2.0");
        this.mMaxResolution = getMaxResolution();
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(DISPLAY_ENHANCE_GAME_SDR2HDR_ACTIVATED), false, this.mSDR2HDRObserver, -1);
        setOnEventlistener(this.mICListener);
        registerNovaBrightnessNitCallback();
        setAnalogBypass(this.mUsecaseStateBuilder.build(), "init");
        if (BBK_PRODUCT_MODEL.contains("PD2324")) {
            int icIndex = this.mVisdisplaySetting.setParamters("DefineICIdx:1");
            VSlog.d(TAG, "init index =  " + icIndex);
            if (icIndex != 3) {
                SystemProperties.set(LcmProperty.VIVO_NOVA_DISPLAY_VER, "");
                this.ENABLE_IC = false;
            }
        }
        ContentObserver mSettingsObserver = new ContentObserver(this.mHandler) { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV3.5
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange, Uri uri) throws Settings.SettingNotFoundException {
                try {
                    if (NovaUsecaseControllerV3.URI_SUP_POWER_SAVE_TYPE.equals(uri)) {
                        if (!NovaUsecaseControllerV3.this.ENABLE_IC) {
                            return;
                        }
                        if (Settings.Secure.getIntForUser(NovaUsecaseControllerV3.this.mContext.getContentResolver(), SystemState.POWER_SAVE_STATE_TYPE, 0, -2) != 1) {
                            hasdanmanku = false;
                        }
                        boolean isInSuperSaveMode = hasdanmanku;
                        VSlog.d(NovaUsecaseControllerV3.TAG, "isInSuperSaveMode = " + isInSuperSaveMode);
                        if (isInSuperSaveMode) {
                            Settings.System.putIntForUser(NovaUsecaseControllerV3.this.mContext.getContentResolver(), NovaUsecaseControllerV3.MEMC_MAIN_SWITCH_SETTING, 0, -2);
                        } else {
                            Settings.System.putIntForUser(NovaUsecaseControllerV3.this.mContext.getContentResolver(), NovaUsecaseControllerV3.MEMC_MAIN_SWITCH_SETTING, NovaUsecaseControllerV3.this.mMemcMainSwitchState, -2);
                        }
                        return;
                    }
                    if (NovaUsecaseControllerV3.URI_TEST_TEMP_CHANGE.equals(uri)) {
                        int temp = Settings.Global.getInt(NovaUsecaseControllerV3.this.mContext.getContentResolver(), "setting_for_tempure_limit");
                        VSlog.d(NovaUsecaseControllerV3.TAG, "onChange: temp = " + temp + " max = " + NovaUsecaseControllerV3.this.mUsecaseStateBuilder.videoMemcMaxTemp);
                        NovaUsecaseControllerV3.this.onTemperatureChanged(temp);
                        return;
                    }
                    if (NovaUsecaseControllerV3.URI_TEST_USECASE_COMMOND.equals(uri)) {
                        String command = Settings.Global.getString(NovaUsecaseControllerV3.this.mContext.getContentResolver(), "nova_usecase_test_command");
                        VSlog.d(NovaUsecaseControllerV3.TAG, "onChange: command = " + command);
                        NovaUsecaseControllerV3.this.mVisdisplaySetting.setParamters(command);
                    } else if (NovaUsecaseControllerV3.URI_TEST_DANMAKU_CHANGE.equals(uri)) {
                        String value = Settings.Global.getString(NovaUsecaseControllerV3.this.mContext.getContentResolver(), "nova_video_memc_hasdanmaku");
                        VSlog.d(NovaUsecaseControllerV3.TAG, "onChange: value = " + value);
                        String[] data = value.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                        if (data.length > 1) {
                            hasdanmanku = Integer.parseInt(data[1]) != 0;
                            NovaUsecaseControllerV3.this.mMemcMinFps = SystemProperties.getInt("debug.memc.test.minfps", 35);
                            NovaUsecaseControllerV3.this.mMemcMaxFps = SystemProperties.getInt("debug.memc.test.maxfps", 50);
                            NovaUsecaseControllerV3.this.mMemcFrameDelay = SystemProperties.getInt("debug.memc.test.delaysecond", 4);
                            NovaUsecaseControllerV3.this.notifyDanmaku(hasdanmanku, data[0]);
                        }
                    }
                } catch (Exception e) {
                    VSlog.e(NovaUsecaseControllerV3.TAG, " exception = " + e.getMessage());
                }
            }
        };
        this.mContentResolver.registerContentObserver(URI_SUP_POWER_SAVE_TYPE, false, mSettingsObserver);
        this.mContentResolver.registerContentObserver(URI_TEST_TEMP_CHANGE, false, mSettingsObserver);
        this.mContentResolver.registerContentObserver(URI_TEST_USECASE_COMMOND, false, mSettingsObserver);
        this.mContentResolver.registerContentObserver(URI_TEST_DANMAKU_CHANGE, false, mSettingsObserver);
    }

    private void getPanelResolution() {
        Display display;
        if (this.mContext == null || (display = this.mContext.getDisplay()) == null) {
            return;
        }
        display.getRealMetrics(this.mDisplayMetrics);
        int orientation = this.mContext.getResources().getConfiguration().orientation;
        if (this.mDisplayMetrics == null) {
            return;
        }
        this.mScreenWidth = this.mDisplayMetrics.widthPixels;
        this.mScreenHeight = this.mDisplayMetrics.heightPixels;
        if (this.mScreenWidth > this.mScreenHeight) {
            this.mScreenWidth = this.mDisplayMetrics.heightPixels;
            this.mScreenHeight = this.mDisplayMetrics.widthPixels;
        }
        VSlog.d(TAG, "selectPanelResolution displayMetrics = " + this.mDisplayMetrics + "  orientation = " + orientation + "  mScreenWidth = " + this.mScreenWidth + " mScreenHeight = " + this.mScreenHeight + "  product = " + BBK_PRODUCT_MODEL);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int selectPanelResolutionId() {
        Display display;
        if (this.mContext == null || (display = this.mContext.getDisplay()) == null) {
            return -1;
        }
        display.getRealMetrics(this.mDisplayMetrics);
        int orientation = this.mContext.getResources().getConfiguration().orientation;
        if (this.mDisplayMetrics == null) {
            return -1;
        }
        if (orientation == 2) {
            this.mScreenWidth = this.mDisplayMetrics.heightPixels;
            this.mScreenHeight = this.mDisplayMetrics.widthPixels;
        } else {
            this.mScreenWidth = this.mDisplayMetrics.widthPixels;
            this.mScreenHeight = this.mDisplayMetrics.heightPixels;
        }
        VSlog.d(TAG, "selectPanelResolution displayMetrics = " + this.mDisplayMetrics + ",orientation = " + orientation + ",sw = " + this.mScreenWidth + ",sh = " + this.mScreenHeight + ",supportRes = " + this.mSupportMultiRes + ",maxRes = " + this.mMaxResolution);
        if (!this.mSupportMultiRes) {
            this.mScreenWidth = this.mMaxResolution.x;
            this.mScreenHeight = this.mMaxResolution.y;
        }
        if (!TextUtils.isEmpty(BBK_PRODUCT_MODEL)) {
            if (!BBK_PRODUCT_MODEL.contains("PD2241") && !BBK_PRODUCT_MODEL.contains("PD2242") && !BBK_PRODUCT_MODEL.contains("PD2324") && !BBK_PRODUCT_MODEL.contains("PD2302") && !BBK_PRODUCT_MODEL.contains("PD2309") && !BBK_PRODUCT_MODEL.contains("PD2339")) {
                if (!this.mSupportMultiRes && BBK_PRODUCT_MODEL.contains("PD2307")) {
                    return 3;
                }
            } else {
                return 3;
            }
        }
        return getUsecaseResIndex(this.mScreenWidth, this.mScreenHeight);
    }

    private void getMainSwitchState() {
        this.mMemcMainSwitchState = Settings.System.getIntForUser(this.mContext.getContentResolver(), MEMC_USER_SWITCH_SETTING, 0, -2);
        this.mSdr2hdrMainSwitchState = Settings.System.getIntForUser(this.mContext.getContentResolver(), SDR2HDR_MAIN_SWITCH_SETTING, 0, -2);
        this.mNrMainSwitchState = Settings.System.getIntForUser(this.mContext.getContentResolver(), NR_MAIN_SWITCH_SETTING, 0, -2);
        this.mSuperResolutionMainSwitchState = Settings.System.getIntForUser(this.mContext.getContentResolver(), SUPER_RESOLUTION_MAIN_SWITCH_SETTING, 0, -2);
    }

    private final class UsecaseHandler extends Handler {
        public UsecaseHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws Throwable {
            int status = msg.what;
            switch (status) {
                case 100:
                    NovaUsecaseControllerV3.this.handleActivityState(msg);
                    return;
                case 101:
                case 102:
                case 104:
                case 105:
                case 106:
                case 109:
                case 110:
                case 112:
                case 114:
                default:
                    return;
                case 103:
                    String pkgName = NovaUsecaseControllerV3.this.getTopActivityPackageName();
                    NovaUsecaseControllerV3.this.updateUsecaseBuilder(pkgName);
                    NovaUsecaseControllerV3.this.mUsecaseStateBuilder.setReason("MESSAGE_SURFACEVIEW_CHANGE");
                    NovaUsecaseControllerV3.this.computeUsecase(pkgName, NovaUsecaseControllerV3.this.mUsecaseStateBuilder.build());
                    return;
                case 107:
                    NovaUsecaseControllerV3.this.handleCpuHang();
                    return;
                case 108:
                    NovaUsecaseControllerV3.this.handleHwResetComplete();
                    return;
                case 111:
                    if ((NovaUsecaseControllerV3.this.mIsMultWindow || NovaUsecaseControllerV3.this.hasPinedMode()) && NovaUsecaseControllerV3.this.mUsecaseStateBuilder.getGameMemcFps() != 0) {
                        VSlog.d(NovaUsecaseControllerV3.TAG, "computeUsecaseForGame not support memc!");
                        NovaUsecaseControllerV3.this.mUsecaseStateBuilder.setGameMemcFps(0);
                    }
                    String pkgName2 = NovaUsecaseControllerV3.this.getTopActivityPackageName();
                    NovaUsecaseControllerV3.this.updateUsecaseBuilder(pkgName2);
                    NovaUsecaseControllerV3.this.mUsecaseStateBuilder.setReason("Game Request");
                    UsecaseState state = NovaUsecaseControllerV3.this.mUsecaseStateBuilder.build();
                    VSlog.d(NovaUsecaseControllerV3.TAG, "MESSAGE_GAME_EFFECTIVE state = " + state.toString());
                    NovaUsecaseControllerV3.this.computeUsecase(pkgName2, state);
                    return;
                case 113:
                    try {
                        NovaUsecaseControllerV3.this.handleAppCommand(msg);
                        return;
                    } catch (Exception e) {
                        VSlog.d(NovaUsecaseControllerV3.TAG, "handleAppCommand error!");
                        e.printStackTrace();
                        return;
                    }
                case 115:
                    NovaUsecaseControllerV3.this.handleCpuHang2Pass();
                    return;
                case 116:
                    if (NovaUsecaseControllerV3.this.isAnalogBypass()) {
                        if (NovaUsecaseControllerV3.this.mHandle > 0) {
                            synchronized (NovaUsecaseControllerV3.this.mUsecaseLock) {
                                NovaUsecaseControllerV3.this.releaseFpsSafely("release_fps_time_out");
                            }
                        }
                        NovaUsecaseControllerV3.this.restore144Fps();
                        return;
                    }
                    return;
                case 117:
                    String pkgName3 = (String) msg.obj;
                    NovaUsecaseControllerV3.this.updateUsecaseBuilder(pkgName3);
                    NovaUsecaseControllerV3.this.mUsecaseStateBuilder.setReason("Video Danmaku Change");
                    UsecaseState state2 = NovaUsecaseControllerV3.this.mUsecaseStateBuilder.build();
                    if (NovaUsecaseControllerV3.this.mCurrentCommand.equals(state2.generateCommand())) {
                        return;
                    }
                    NovaUsecaseControllerV3.this.computeUsecase(pkgName3, state2);
                    return;
                case 118:
                    String pkgName4 = (String) msg.obj;
                    NovaUsecaseControllerV3.this.updateUsecaseBuilder(pkgName4);
                    NovaUsecaseControllerV3.this.mUsecaseStateBuilder.setReason("Video Danmaku Close TimeOut");
                    UsecaseState state3 = NovaUsecaseControllerV3.this.mUsecaseStateBuilder.build();
                    if (NovaUsecaseControllerV3.this.mCurrentCommand.equals(state3.generateCommand())) {
                        return;
                    }
                    NovaUsecaseControllerV3.this.computeUsecase(pkgName4, state3);
                    return;
                case 119:
                    String pkgName5 = NovaUsecaseControllerV3.this.getPkgNameFromComp(NovaUsecaseControllerV3.this.mCurrentResumedActivityName);
                    NovaUsecaseControllerV3.this.updateUsecaseBuilder(pkgName5);
                    NovaUsecaseControllerV3.this.mUsecaseStateBuilder.setReason("Low Power Change");
                    UsecaseState state4 = NovaUsecaseControllerV3.this.mUsecaseStateBuilder.build();
                    if (NovaUsecaseControllerV3.this.mCurrentCommand.equals(state4.generateCommand())) {
                        return;
                    }
                    NovaUsecaseControllerV3.this.computeUsecase(pkgName5, state4);
                    return;
                case 120:
                    String pkgName6 = NovaUsecaseControllerV3.this.getTopActivityPackageName();
                    NovaUsecaseControllerV3.this.updateUsecaseBuilder(pkgName6);
                    NovaUsecaseControllerV3.this.mUsecaseStateBuilder.setReason("Temperature Change");
                    UsecaseState state5 = NovaUsecaseControllerV3.this.mUsecaseStateBuilder.build();
                    if (NovaUsecaseControllerV3.this.mCurrentCommand.equals(state5.generateCommand())) {
                        return;
                    }
                    NovaUsecaseControllerV3.this.computeUsecase(pkgName6, state5);
                    return;
                case 121:
                    String pkgName7 = NovaUsecaseControllerV3.this.getTopActivityPackageName();
                    NovaUsecaseControllerV3.this.updateUsecaseBuilder(pkgName7);
                    NovaUsecaseControllerV3.this.mUsecaseStateBuilder.setReason("return-launcher");
                    NovaUsecaseControllerV3.this.computeUsecase(pkgName7, NovaUsecaseControllerV3.this.mUsecaseStateBuilder.build());
                    return;
                case 122:
                    try {
                        int brightnessNit = ((Integer) msg.obj).intValue();
                        NovaUsecaseControllerV3.this.updateLightPlus(brightnessNit);
                        return;
                    } catch (Exception e2) {
                        e2.printStackTrace();
                        return;
                    }
                case 123:
                    NovaUsecaseControllerV3.this.stopMonitorThread();
                    NovaUsecaseControllerV3.this.setAnalogBypass(NovaUsecaseControllerV3.this.mUsecaseStateBuilder.build(), "goto sleep");
                    NovaUsecaseControllerV3.this.releaseFpsSafely("goto sleep");
                    return;
                case 124:
                    NovaUsecaseControllerV3.this.handlePtSetModeFailed();
                    return;
                case 125:
                    int gameMemcTargetFps = 0;
                    if (NovaUsecaseControllerV3.this.mCurrentState != null) {
                        gameMemcTargetFps = NovaUsecaseControllerV3.this.mCurrentState.gameMemcTargetFps;
                    }
                    VSlog.d(NovaUsecaseControllerV3.TAG, "MESSAGE_POWER_OFF, mIsGameUsecaseSwitching = " + NovaUsecaseControllerV3.this.mIsGameUsecaseSwitching + ", gameMemcTargetFps = " + gameMemcTargetFps);
                    if (!NovaUsecaseControllerV3.this.isAnalogBypass()) {
                        if (gameMemcTargetFps != 0 || NovaUsecaseControllerV3.this.mIsGameUsecaseSwitching) {
                            VSlog.d(NovaUsecaseControllerV3.TAG, "set AnalogBypass Before Power Mode OFF");
                            NovaUsecaseControllerV3.this.stopMonitorThread();
                            NovaUsecaseControllerV3.this.setAnalogBypass(NovaUsecaseControllerV3.this.mUsecaseStateBuilder.build(), "power_mode off");
                            NovaUsecaseControllerV3.this.releaseFpsSafely("power_mode off");
                            return;
                        }
                        return;
                    }
                    return;
                case 126:
                    NovaUsecaseControllerV3.this.updateTouchTimeoutFlags(true);
                    return;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeMessage(int flag) {
        if (this.mHandler.hasMessages(flag)) {
            this.mHandler.removeMessages(flag);
        }
    }

    private void handleRecentAnimation(boolean isStart) throws Throwable {
        String currentResumedPackageName = getPkgNameFromComp(this.mCurrentResumedActivityName);
        DisplayEnhanceNovaWhiteList.PackageCtrlInfo pkgCtrlInfo = getPackageCtrlInfo(currentResumedPackageName, this.mCurrentResumedActivityName);
        if ((pkgCtrlInfo == null || pkgCtrlInfo.control_by_app != 1) && isStart) {
            setAnalogBypass(this.mUsecaseStateBuilder.build(), "recent animation start");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleHwResetComplete() throws Throwable {
        VSlog.d(TAG, "handleHwResetComplete currentResumed = " + this.mCurrentResumedActivityName);
        setAnalogBypass(this.mUsecaseStateBuilder.build(), "HwResetComplete");
        releaseFpsSafely("HwResetComplete");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleCpuHang() throws Throwable {
        VSlog.d(TAG, "handleCpuHang! ");
        setAnalogBypass(this.mUsecaseStateBuilder.build(), "cpu hang");
        this.mVisdisplaySetting.resetHW();
        releaseFpsSafely("cpu hang");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleCpuHang2Pass() {
        VSlog.d(TAG, "handleCpuHang2Pass! ");
        this.mVisdisplaySetting.resetHW();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlePtSetModeFailed() throws Throwable {
        VSlog.d(TAG, "handlePtSetModeFailed! ");
        setAnalogBypass(this.mUsecaseStateBuilder.build(), "Pt SetMode Failed");
        releaseFpsSafely("Pt SetMode Failed");
    }

    private DisplayEnhanceNovaWhiteList.PackageCtrlInfo getPackageCtrlInfo(String packageName, String activityName) {
        HashMap<String, DisplayEnhanceNovaWhiteList.PackageCtrlInfo> activityList = this.mPackageWhiteListMap.get(packageName);
        if (activityList == null) {
            return null;
        }
        DisplayEnhanceNovaWhiteList.PackageCtrlInfo pkgCtrlInfo = activityList.get(activityName);
        return pkgCtrlInfo;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getTopActivityPackageName() {
        String topPackageName = "";
        try {
            ActivityTaskManager.RootTaskInfo stackInfo = this.mAtms.getFocusedRootTaskInfo();
            if (stackInfo == null) {
                VSlog.w(TAG, "runningTaskInfos == null");
            } else {
                ComponentName cn = stackInfo.topActivity;
                topPackageName = cn.getPackageName();
            }
            VSlog.i(TAG, "getTopActivityPackageName = " + topPackageName);
        } catch (Exception e) {
            VSlog.i(TAG, "am.getFocusedStackInfo failed " + e);
        }
        return topPackageName;
    }

    private String getTopActivityName() {
        String topActivityName = "";
        try {
            ActivityTaskManager.RootTaskInfo stackInfo = this.mAtms.getFocusedRootTaskInfo();
            if (stackInfo == null) {
                VSlog.w(TAG, "runningTaskInfos == null");
            } else {
                ComponentName cn = stackInfo.topActivity;
                topActivityName = cn.getShortClassName();
            }
            VSlog.i(TAG, "getTopActivityName = " + topActivityName);
        } catch (Exception e) {
            VSlog.i(TAG, "am.getFocusedStackInfo failed " + e);
        }
        return topActivityName;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleActivityState(Message msg) throws Throwable {
        if (this.mAudioManager == null) {
            this.mAudioManager = (AudioManager) this.mContext.getSystemService("audio");
        }
        int state = msg.arg1;
        String name = (String) msg.obj;
        String topPackageName = getTopActivityPackageName();
        String topActivityName = getflattenString(topPackageName, getTopActivityName());
        String currentResumedPackageName = getPkgNameFromComp(this.mCurrentResumedActivityName);
        DisplayEnhanceNovaWhiteList.PackageCtrlInfo pkgCtrlInfo = getPackageCtrlInfo(currentResumedPackageName, this.mCurrentResumedActivityName);
        VSlog.d(TAG, "onForegroundActivityChanged: name=" + name + ", state=" + state + " topPackageName = " + topPackageName + " TopActivityName = " + topActivityName + " pkgCtrlInfo = " + pkgCtrlInfo + " Enhance.enable = " + (this.mUsecaseStateBuilder != null ? Boolean.valueOf(this.mUsecaseStateBuilder.isGameVisualEnhanceEnable()) : "false"));
        if (topPackageName == null || topActivityName == null) {
            return;
        }
        if (DEBUG) {
            VSlog.d(TAG, " activity state change state = " + state + " topPackageName = " + topPackageName + " resumedActivity = " + topActivityName);
        }
        switch (state) {
            case 0:
                if ((pkgCtrlInfo == null || pkgCtrlInfo.control_by_app != 1 || !topActivityName.equals(this.mCurrentResumedActivityName)) && topActivityName.equals(this.mCurrentResumedActivityName) && this.mUsecaseStateBuilder.build().category == 0) {
                    this.mCurrentResumedActivityName = getTopActivityName();
                    updateUsecaseBuilder(topPackageName);
                    this.mUsecaseStateBuilder.setReason("ACTIVITY_PAUSED");
                    computeUsecase(this.mCurrentResumedActivityName, this.mUsecaseStateBuilder.build());
                    break;
                }
                break;
            case 1:
                this.mCurrentResumedActivityName = topActivityName;
                if (isLauncher(topActivityName)) {
                    removeMessage(121);
                    Message sendMsg = this.mHandler.obtainMessage();
                    sendMsg.what = 121;
                    this.mHandler.sendMessageDelayed(sendMsg, 0L);
                    break;
                } else if (!isLandscape() || !isVideoScene() || !checkPackageEnable(topPackageName) || !isAnalogBypass()) {
                    if (pkgCtrlInfo != null && pkgCtrlInfo.control_by_app == 1 && !checkPackageEnable(topPackageName)) {
                        if (isAnalogBypass()) {
                            releaseFpsSafely("resume other activity");
                            break;
                        } else {
                            this.mNeedReleaseFps = true;
                            break;
                        }
                    } else if (!checkPackageEnable(topPackageName) && !isInGameMode()) {
                        if (!isAnalogBypass()) {
                            setAnalogBypass(this.mUsecaseStateBuilder.build(), "resume other activity");
                        }
                        releaseFpsSafely("resume other activity");
                        break;
                    }
                } else {
                    updateUsecaseBuilder(getPkgNameFromComp(topActivityName));
                    this.mUsecaseStateBuilder.setReason("Resume Other App");
                    computeUsecase(topPackageName, this.mUsecaseStateBuilder.build());
                    break;
                }
                break;
        }
    }

    private boolean isCameraMode() {
        return this.mVisdisplaySetting.getUsecaseID() == 61102;
    }

    private boolean isDC18PStatus() {
        return !GlobalConfigs.isEnableDC1P();
    }

    private boolean fixedFpsInChanging(UsecaseState state, String reason, boolean support360TE) throws InterruptedException {
        if (!support360TE) {
            accquireFpsSafely(120, 0, reason, Process.myPid(), 1, 0, 0, support360TE);
        } else {
            char c = isDC18PStatus() ? (char) 0 : (char) 2048;
            accquireFpsSafely(120, 0, 0, reason, Process.myPid(), 1, 0, 0, support360TE);
        }
        if (this.mAccquireFps <= 0) {
            return false;
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setAnalogBypass(UsecaseState state, String reason) throws Throwable {
        synchronized (this.mUsecaseLock) {
            try {
                try {
                    VSlog.d(TAG, "setAnalogBypass reason: " + reason + " usecaseId = " + this.mVisdisplaySetting.getUsecaseID() + " handle = " + this.mHandle);
                    if (isAnalogBypass()) {
                        this.mCurrentCommand = state.generateBypass();
                        this.mCurrentState = this.mUsecaseStateBuilder.buildAnalog();
                        if (this.mHandle > 0) {
                            releaseFpsSafely("AFTER_AB");
                        }
                        return;
                    }
                    if (isCameraMode()) {
                        VSlog.e(TAG, "skip setAnalogBypass in cameraMode, reason = " + reason + ", fps = " + this.mGlobalFps);
                        return;
                    }
                    boolean fixRate = false;
                    if (!"screen off".equals(reason) && this.mHandle < 0) {
                        if (this.mVisdisplaySetting.getUsecaseID() == 1 || this.mVisdisplaySetting.getUsecaseID() == 5) {
                            fixRate = fixedFpsInChanging(state, "BEFORE_AB", this.mLtop_360_mode);
                        }
                    }
                    setUsecaseBlock(this.mUsecaseStateBuilder.buildAnalog(), 0);
                    if (fixRate || isAnalogBypass()) {
                        releaseFpsSafely("AFTER_AB");
                    }
                    restorePartialUpdate();
                    if (this.mTimeStartMemc != 0) {
                        long now = System.currentTimeMillis();
                        long cost = now - this.mTimeStartMemc;
                        long last = SystemProperties.getLong(LcmProperty.MEMC_ACCU_TIME, 0L);
                        long total = last + cost;
                        SystemProperties.set(LcmProperty.MEMC_ACCU_TIME, Long.toString(total));
                        VSlog.d(TAG, "memc run duration: total=" + total + ", this=" + cost + ", last=" + last);
                        this.mTimeStartMemc = 0L;
                    }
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

    private void closePartialUpdate() {
        if (this.mVivoDispColor != null) {
            VSlog.d(TAG, "setSharpnessAndPartialUpdate SHARPNESS_STATE_OFF DISP_STATE_OFF");
            this.mVivoDispColor.updateDispStateForNovaIc(2, 1);
        }
    }

    private void restorePartialUpdate() {
        if (this.mVivoDispColor != null && isAnalogBypass()) {
            VSlog.d(TAG, "setSharpnessAndPartialUpdate SHARPNESS_STATE_RESTORE DISP_STATE_RESTORE");
            this.mVivoDispColor.updateDispStateForNovaIc(2, 2);
        }
    }

    private void waitCameraExit() throws Throwable {
        if (this.mVisdisplaySetting.getUsecaseID() == 61102) {
            if (blockUsecaseTarget(61088)) {
                VSlog.d(TAG, "blockUsecaseTarget succee !");
            } else {
                setAnalogBypass(this.mUsecaseStateBuilder.build(), "wait 2pass mode change timeout!");
            }
        }
    }

    private void beginCollectData(UsecaseState state) {
        int memc;
        int sdr2hdr;
        String topApp = getForegroundAppPackageName();
        if (state.videoMemc == 0 && state.gameMemcTargetFps == 0) {
            memc = 0;
        } else {
            memc = 1;
        }
        if (!state.gameVisualEnhance) {
            sdr2hdr = 0;
        } else {
            sdr2hdr = 1;
        }
        if (memc != 0 || sdr2hdr != 0 || 0 != 0) {
            this.mDataReportNova.beginCollectData(topApp, getAppName(topApp), memc, sdr2hdr, 0, this.mTemperature);
        }
    }

    private boolean endCollectData(UsecaseState state, String endType) {
        VSlog.d(TAG, "endCollectData endType = " + endType + " video.memc = " + state.videoMemc + " game.memc = " + state.gameMemcTargetFps);
        if (state.videoMemc == 0 && state.gameMemcTargetFps == 0) {
            return this.mDataReportNova.endCollectData(endType, this.mTemperature);
        }
        return false;
    }

    private void reportCollectData() {
        this.mDataReportNova.lambda$new$0();
    }

    private void disableAllEffect() {
        Settings.System.putIntForUser(this.mContext.getContentResolver(), NOVA_MEMC_STATUS, 0, -2);
        Settings.System.putIntForUser(this.mContext.getContentResolver(), NOVA_SR_STATUS, 0, -2);
        Settings.System.putIntForUser(this.mContext.getContentResolver(), NOVA_SDR2HDR_STATUS, 0, -2);
    }

    private void enableMemc(int enable) {
        if (LcmFeature.mSupportMemcRefreshRate) {
            if (enable > 0) {
                notifyMemcStatusChangeToFrameTracker(1, this.mCurrentState.gameMemcFps, this.mCurrentState.gameMemcTargetFps, this.mCurrentState.gameMemcTargetFps);
            } else if (this.mGameMemcStepTempCtl) {
                notifyMemcStatusChangeToFrameTracker(2, this.mGameMemcStepTempCtlFps, this.mGameMemcStepTempCtlTargetFps, this.mGameMemcStepTempCtlTargetFps);
                VSlog.d(TAG, "notifyMemcStatusChangeToFrameTracker, MemcFps = " + this.mGameMemcStepTempCtlFps + ", TargetFps = " + this.mGameMemcStepTempCtlTargetFps);
            } else {
                notifyMemcStatusChangeToFrameTracker(0, 0, 0, 0);
            }
        }
        Settings.System.putIntForUser(this.mContext.getContentResolver(), NOVA_MEMC_STATUS, enable, -2);
    }

    private void enableSr(int enable) {
        Settings.System.putIntForUser(this.mContext.getContentResolver(), NOVA_SR_STATUS, enable, -2);
        Settings.System.putIntForUser(this.mContext.getContentResolver(), "vivo_sr_status", enable, -2);
    }

    private boolean isSrOn(String command) {
        return command.contains("LDSR:1") || command.contains("NVT-AISR:1");
    }

    private void enableSdr2Hdr(int enable) {
        Settings.System.putIntForUser(this.mContext.getContentResolver(), NOVA_SDR2HDR_STATUS, enable, -2);
    }

    private void limit144Fps() throws InterruptedException {
        VSlog.d(TAG, "limit144Fps !");
        Settings.System.putIntForUser(this.mContext.getContentResolver(), KEY_NOVA_IC_MODE, 1, -2);
        if (this.mGlobalFps > 120) {
            blockFpsChanging(120, false);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void restore144Fps() {
        VSlog.d(TAG, "restore144Fps !");
        Settings.System.putIntForUser(this.mContext.getContentResolver(), KEY_NOVA_IC_MODE, -1, -2);
    }

    private boolean isAnalogCommand(String command, int usecaseId) {
        return command.equals(this.mUsecaseStateBuilder.buildAnalog().generateBypass()) || usecaseId == 0;
    }

    private boolean isKeyguardLocked() {
        if (this.mKeyguardManager == null && this.mContext != null) {
            this.mKeyguardManager = (KeyguardManager) this.mContext.getSystemService("keyguard");
        }
        if (this.mKeyguardManager != null) {
            return this.mKeyguardManager.isKeyguardLocked();
        }
        return false;
    }

    private boolean setUsecaseBlock(UsecaseState state, int usecaseId) throws InterruptedException {
        String reason = this.mUsecaseStateBuilder.reason;
        String command = state.generateCommand();
        this.mUsecaseLatch = new CountDownLatch(1);
        this.mCurUsecaseID = usecaseId;
        if (this.mDisplayStatus == 1 && !isAnalogBypass()) {
            stopMonitorThread();
            this.mUsecaseStateBuilder.setReason("Screen_Off");
            this.mVisdisplaySetting.setParamters(this.mUsecaseStateBuilder.buildAnalog().generateCommand());
            if (LcmFeature.mSupportNovaWithSpr && isAnalogBypass()) {
                this.mVisdisplaySetting.setMTKSprStatus(1);
            }
            disableAllEffect();
            releaseFpsSafely("usecase_screen_off");
            return false;
        }
        this.mPendingSceneModeId = this.mVisdisplaySetting.getSenceMode(command);
        if (!isAnalogCommand(command, usecaseId)) {
            if (isKeyguardLocked()) {
                VSlog.d(TAG, "KeyguardLocked,abort command!");
                return false;
            }
            if (!state.support144Mode) {
                limit144Fps();
            }
            if (LcmFeature.mSupportNovaWithSpr && this.mVisdisplaySetting.setMTKSprStatus(0) != 0) {
                VSlog.e(TAG, "setMTKSprStatus error!");
                return false;
            }
        }
        int ret = this.mVisdisplaySetting.setParamters(command);
        boolean isAnalogCommand = isAnalogCommand(command, usecaseId);
        if (isAnalogCommand) {
            usecaseId = 0;
        }
        boolean blockResult = blockUsecaseChanging(usecaseId, this.mPendingSceneModeId);
        if (isAnalogCommand) {
            if (LcmFeature.mSupportNovaWithSpr && isAnalogBypass()) {
                this.mVisdisplaySetting.setMTKSprStatus(1);
            }
            if (endCollectData(state, reason)) {
                reportCollectData();
            }
            restore144Fps();
            if (this.mHandle > 0) {
                removeMessage(116);
                Message msg = this.mHandler.obtainMessage();
                msg.what = 116;
                this.mHandler.sendMessageDelayed(msg, 1500L);
            }
        } else {
            removeMessage(116);
        }
        VSlog.d(TAG, "setUsecaseBlock! ret =  " + ret + ", command = " + command + ", usecaseID = " + this.mCurUsecaseID + ", blockUsecaseId = " + usecaseId + ", state = " + state + ",mPendingSceneModeId = 0x" + Integer.toHexString(this.mPendingSceneModeId));
        if (ret != 0 || !blockResult) {
            return false;
        }
        this.mCurrentCommand = command;
        this.mCurrentState = state;
        if (this.mVisdisplaySetting.getMemcMode() != 61152) {
            enableMemc(1);
        } else {
            enableMemc(0);
        }
        if (isSrOn(command)) {
            enableSr(1);
        } else {
            enableSr(0);
        }
        if (this.mVisdisplaySetting.getSDR2HDRMode() != 61072) {
            enableSdr2Hdr(1);
        } else {
            enableSdr2Hdr(0);
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateUsecaseBuilder(String pkgName) {
        int memcAppSwitchState = this.mDisplayEnhanceNovaWhiteList.mMemcAppSwitch.getOrDefault(pkgName, 0).intValue();
        int aisrAppSwitchState = this.mDisplayEnhanceNovaWhiteList.mAisrAppSwitch.getOrDefault(pkgName, 0).intValue();
        this.mUsecaseStateBuilder.setVideoMemc(1);
        this.mUsecaseStateBuilder.setVideoMemcMaxTemp(this.TEMPERATURE_MAX);
        VSlog.d(TAG, "updateUsecaseBuilder pkgName = " + pkgName + ", mMemcMainSwitchState = " + this.mMemcMainSwitchState + ", memcAppSwitchState = " + memcAppSwitchState + ", fullscreen = " + this.mUsecaseStateBuilder.videoFullScreen + ", mSuperResolutionMainSwitchState = " + this.mSuperResolutionMainSwitchState + ", aisrAppSwitchState = " + aisrAppSwitchState + ", mTemperature = " + this.mTemperature);
        if (this.mSuperResolutionMainSwitchState == 1 && aisrAppSwitchState == 1) {
            this.mUsecaseStateBuilder.setVideoLdsr(1);
        } else {
            this.mUsecaseStateBuilder.setVideoLdsr(0);
        }
        if (isVideoLanscape(pkgName)) {
            this.mUsecaseStateBuilder.setEnableVideo(true);
            this.mUsecaseStateBuilder.setVideoFullScreen(1);
        }
        if (this.mMemcMainSwitchState == 0 || memcAppSwitchState == 0 || this.mUsecaseStateBuilder.gameMemcFps != 0 || isInVivoFreeForm() || this.mIsMultWindow || hasPinedMode() || this.mUsecaseStateBuilder.videoFullScreen == 0 || this.mUsecaseStateBuilder.save_power_mode || this.mTemperature >= 41 || !isLandscape()) {
            this.mUsecaseStateBuilder.setEnableVideo(false);
            this.mUsecaseStateBuilder.setVideoMemc(0);
            this.mUsecaseStateBuilder.setVideoLdsr(0);
        }
        if (this.mUsecaseStateBuilder.videoHasDanmaku) {
            this.mUsecaseStateBuilder.setVideoMemc(0);
            this.mUsecaseStateBuilder.setVideoLdsr(0);
        }
        if (!this.mUsecaseStateBuilder.videoHasDanmaku && this.mTemperature < 41 && isLandscape() && isVideoScene()) {
            this.mUsecaseStateBuilder.setVideoMemcMaxTemp(41);
        }
    }

    private boolean isVideoScene() {
        if (this.mCurrentState == null) {
            return false;
        }
        this.mCurrentState.generateCommand();
        return this.mCurrentState.category == 0;
    }

    boolean isNeedAnalogBypass(String version, UsecaseState state, int targetUsecaseId) {
        if (version == null) {
            return false;
        }
        if (version.contains(LcmProperty.NOVA_VER_335) || version.contains("iQOO0301")) {
            return true;
        }
        return ((targetUsecaseId == 5 && this.mVisdisplaySetting.getUsecaseID() == 1) || state == null || (state.gameMemcFps == 0 && state.videoMemc == 0)) ? false : true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void computeUsecase(String packageName, UsecaseState state) {
        int targetFps;
        boolean needAccquireFps;
        boolean fixRateSuccee;
        int targetUsecaseId;
        boolean support360TE;
        boolean support360TE2;
        synchronized (this.mUsecaseLock) {
            if (this.mVisdisplaySetting.getSetUsecaseFailCount() > 20) {
                this.ENABLE_IC = false;
            }
            isScreenRotating();
            if (this.ENABLE_IC) {
                if (isLauncher(packageName) && state.category == 0) {
                    if (!isAnalogBypass()) {
                        setAnalogBypass(this.mUsecaseStateBuilder.build(), "return launcher!");
                    }
                    releaseFpsSafely("return launcher!");
                    stopMonitorThread();
                    return;
                }
                getPanelResolution();
                int targetFps2 = this.mGlobalFps;
                if (state.gameMemcFps == 0 && state.videoMemc == 0) {
                    targetFps = 120;
                } else {
                    targetFps = targetFps2;
                }
                String newCommand = state.generateCommand(targetFps);
                int change = state.diff(this.mCurrentState);
                VSlog.d(TAG, "computeUsecase: packageName = " + packageName + ", change = " + change + ", mGameMemcFps = " + this.mUsecaseStateBuilder.getGameMemcFps() + ", mGameSdr2hdrLevel = " + this.mGameSdr2hdrLevel + ", mGameFpsChanged = " + this.mGameFpsChanged + ", multiWindow = " + this.mIsMultWindow + ", pinedMode = " + hasPinedMode() + ", fps_handle = " + this.mHandle + ", gameAccquireFps = " + state.gameAccquireFps + ", curState = " + this.mCurrentState + ", state = " + state.toString());
                startMonitorThread();
                if (this.mCurrentCommand.equals(newCommand) || change == 8 || change == 0) {
                    VSlog.d(TAG, "same command = " + this.mCurrentCommand);
                    if (state.gameVisualEnhance && !isAnalogBypass()) {
                        state.commitVisualValue();
                    }
                    return;
                }
                int targetUsecaseId2 = 0;
                if (state.gameMemcFps != 0 || state.videoMemc != 0 || state.gameLdsr != 0 || state.videoLdsr != 0) {
                    targetUsecaseId2 = 5;
                } else if (state.gamesdr2hdrmode != 61072 || state.gameVisualEnhance) {
                    targetUsecaseId2 = 1;
                }
                boolean needAnalogBypass = isNeedAnalogBypass(this.mIcVersion, state, targetUsecaseId2);
                boolean support360TE3 = this.mLtop_360_mode;
                switch (targetUsecaseId2) {
                    case 0:
                        this.mGameMemcStepTempCtl = false;
                        this.mGameMemcStartEventCtl = false;
                        if (this.mVisdisplaySetting.getUsecaseID() != 61102) {
                            setAnalogBypass(this.mUsecaseStateBuilder.buildAnalog(), "COMPUTEUSECASE");
                            break;
                        } else {
                            VSlog.d(TAG, "skip setAnalogBypass int camera! id = " + this.mVisdisplaySetting.getUsecaseID());
                            return;
                        }
                    case 1:
                        waitCameraExit();
                        if (!isAnalogBypass() && needAnalogBypass) {
                            setAnalogBypass(state, "before_set_display1");
                            releaseFpsSafely("before_set_display1");
                        }
                        closePartialUpdate();
                        boolean fixRate = false;
                        if (this.mHandle < 0 && isAnalogBypass() && needAnalogBypass) {
                            fixRate = fixedFpsInChanging(state, "BEFORE_DB", support360TE3);
                        }
                        setUsecaseBlock(state, 1);
                        if (state.gameVisualEnhance) {
                            state.commitVisualValue();
                        } else if (this.mIcVersion.contains(LcmProperty.NOVA_VER_327) && this.mVisualEnhanceChanged) {
                            this.mUsecaseStateBuilder.build().commitDefaultVisualValue();
                        }
                        if (fixRate || isAnalogBypass() || this.mHandle > 0) {
                            releaseFpsSafely("after set DISPLAY_1");
                            break;
                        }
                        break;
                    case 5:
                        this.mIsGameUsecaseSwitching = true;
                        this.mGameMemcStepTempCtl = state.gameStepTempCtl;
                        this.mGameMemcStartEventCtl = state.gameStartEventCtl;
                        this.mGameMemcStepTempCtlFps = state.gameMemcFps;
                        this.mGameMemcStepTempCtlTargetFps = state.gameMemcTargetFps;
                        waitCameraExit();
                        if (!isAnalogBypass() && needAnalogBypass) {
                            setAnalogBypass(state, "before_display2");
                            releaseFpsSafely("before_display2");
                        }
                        closePartialUpdate();
                        boolean fixRate2 = false;
                        if (needAnalogBypass) {
                            boolean needAccquireFps2 = this.mHandle < 0 && isAnalogBypass();
                            needAccquireFps = needAccquireFps2;
                        } else {
                            boolean needAccquireFps3 = this.mHandle < 0 && !(state.gameMemcFps == 0 && state.videoMemc == 0);
                            needAccquireFps = needAccquireFps3;
                        }
                        if (!needAccquireFps) {
                            fixRateSuccee = true;
                        } else {
                            fixRateSuccee = false;
                        }
                        VSlog.d(TAG, "needAnalogBypass = " + needAnalogBypass + ", needAccquireFps = " + needAccquireFps + ", mGotoSleep =" + this.mGotoSleep);
                        if (state.gameMemcFps == 0 || state.gameMemcTargetFps == 0) {
                            targetUsecaseId = 5;
                            if (state.videoMemc != 0) {
                                if (!BBK_PRODUCT_MODEL.contains("PD2307")) {
                                    support360TE = support360TE3;
                                } else {
                                    support360TE = false;
                                }
                                if (needAccquireFps) {
                                    fixRateSuccee = accquireFpsSafely(60, 0, "video_memc_start", Process.myPid(), 1, 0, 0, support360TE);
                                }
                            } else if ((state.gameLdsr != 0 || state.videoLdsr != 0) && needAccquireFps) {
                                fixRate2 = fixedFpsInChanging(state, "BEFORE_LDSR", support360TE3);
                                fixRateSuccee = fixRate2;
                            }
                        } else {
                            if (!BBK_PRODUCT_MODEL.contains("PD2307")) {
                                support360TE2 = support360TE3;
                            } else {
                                support360TE2 = false;
                            }
                            if (needAccquireFps) {
                                targetUsecaseId = 5;
                                fixRateSuccee = accquireFpsSafely(state.gameAccquireFps, state.gameMemcDfps, "game_memc_start", state.gameClientPid, state.gameFpsFlags, state.gameFpsFlag1, state.gameFpsFlag2, false);
                            } else {
                                targetUsecaseId = 5;
                            }
                        }
                        if (!fixRateSuccee) {
                            setAnalogBypass(this.mUsecaseStateBuilder.buildAnalog(), "fixRate fail!");
                            this.mIsGameUsecaseSwitching = false;
                            return;
                        }
                        boolean result = setUsecaseBlock(state, targetUsecaseId);
                        if (state.gameVisualEnhance) {
                            state.commitVisualValue();
                        } else if (this.mIcVersion.contains(LcmProperty.NOVA_VER_327) && this.mVisualEnhanceChanged) {
                            this.mUsecaseStateBuilder.build().commitDefaultVisualValue();
                        }
                        if (fixRate2 || isAnalogBypass() || (state.gameMemcFps == 0 && state.videoMemc == 0)) {
                            releaseFpsSafely("after_db2");
                        }
                        if (result && state.videoMemc != 0) {
                            this.mTimeStartMemc = System.currentTimeMillis();
                        }
                        if (result) {
                            beginCollectData(state);
                        }
                        this.mIsGameUsecaseSwitching = false;
                        break;
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:31:0x0102  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void handleAppCommand(android.os.Message r17) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 480
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.displayenhance.NovaUsecaseControllerV3.handleAppCommand(android.os.Message):void");
    }

    private void setOnEventlistener(VisdisplaySetting.OnEventListener listener) {
        VSlog.d(TAG, "setOnEventlistener: ");
        this.mVisdisplaySetting.setOnEventListener(this.mICListener);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSetUsecaseCallback(int result, int usecaseID, int status) {
        synchronized (this.mIcCallbackList) {
            for (String key : this.mIcCallbackList.keySet()) {
                HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mIcCallbackList.get(key);
                if (pkgCallbackLists != null && !pkgCallbackLists.isEmpty()) {
                    for (IBinder binderKey : pkgCallbackLists.keySet()) {
                        IVivoDisplayEnhanceCallback cb = pkgCallbackLists.get(binderKey).getCallback();
                        Bundle bundle = new Bundle();
                        bundle.putInt(CALLBACK_UPDATE_USECASE_ID, usecaseID);
                        bundle.putInt(CALLBACK_UPDATE_USECASE_STATUS, status);
                        bundle.putInt(CALLBACK_UPDATE_USECASE_RESULT, result);
                        try {
                            VSlog.d(TAG, "handleSetUsecaseCallback data =  " + bundle + " package = " + key);
                            if (binderKey.isBinderAlive()) {
                                cb.sendResult(bundle);
                            } else {
                                VSlog.d(TAG, "handleSetUsecaseCallback binder dead! binder = " + binderKey);
                            }
                        } catch (RemoteException e) {
                            e.printStackTrace();
                        }
                    }
                }
            }
        }
    }

    public void onBacklightStateChangedInternal(int displayId, int state, int brightness) {
        VSlog.d(TAG, "onBacklightStateChangedInternal displayId =  " + displayId + " state = " + state + " brightness = " + brightness);
        synchronized (this.mIcCallbackList) {
            int power_status = brightness <= 0 ? 0 : 1;
            for (String key : this.mIcCallbackList.keySet()) {
                HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mIcCallbackList.get(key);
                for (IBinder binderKey : pkgCallbackLists.keySet()) {
                    IVivoDisplayEnhanceCallback cb = pkgCallbackLists.get(binderKey).getCallback();
                    Bundle bundle = new Bundle();
                    bundle.putInt(IC_POWER_STATUS, power_status);
                    try {
                        VSlog.d(TAG, "ic power status , data =  " + bundle);
                        if (binderKey.isBinderAlive()) {
                            cb.sendResult(bundle);
                        } else {
                            VSlog.d(TAG, "onBacklightStateChangedInternal binder dead! binder = " + binderKey);
                        }
                    } catch (RemoteException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    private void handleSetFrameworkCallback(int result, int usecaseID) {
        synchronized (this.mIcCallbackList) {
            for (String key : this.mIcCallbackList.keySet()) {
                HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mIcCallbackList.get(key);
                for (IBinder binderKey : pkgCallbackLists.keySet()) {
                    IVivoDisplayEnhanceCallback cb = pkgCallbackLists.get(binderKey).getCallback();
                    Bundle bundle = new Bundle();
                    bundle.putInt(CALLBACK_UPDATE_USECASE_ID, usecaseID);
                    bundle.putInt(CALLBACK_SET_FRAMEWORK_RESULT, result);
                    try {
                        VSlog.d(TAG, "handleSetFrameworkCallback data =  " + bundle);
                        if (binderKey.isBinderAlive()) {
                            cb.sendResult(bundle);
                        } else {
                            VSlog.d(TAG, "handleSetFrameworkCallback binder dead! binder = " + binderKey);
                        }
                    } catch (RemoteException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleEsdRecovery(int type) {
        synchronized (this.mIcCallbackList) {
            for (String key : this.mIcCallbackList.keySet()) {
                HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mIcCallbackList.get(key);
                for (IBinder binderKey : pkgCallbackLists.keySet()) {
                    IVivoDisplayEnhanceCallback cb = pkgCallbackLists.get(binderKey).getCallback();
                    Bundle bundle = new Bundle();
                    bundle.putInt(CALLBACK_EVENT_TYPE, type);
                    try {
                        VSlog.d(TAG, "handleEsdRecovery data =  " + bundle);
                        if (binderKey.isBinderAlive()) {
                            cb.sendResult(bundle);
                        } else {
                            VSlog.d(TAG, "handleEsdRecovery binder dead! binder = " + binderKey);
                        }
                    } catch (RemoteException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    public void sendCommandToIC(String packageName, Bundle bundle) {
        VSlog.d(TAG, "sendCommandToIC package = " + packageName + " bundle = " + bundle + " ENABLE_IC = " + this.ENABLE_IC);
        if (packageName == null || !this.ENABLE_IC) {
            return;
        }
        if (!QoSConfigConstants.TAG_PHONE.equals(packageName) && !checkPackageEnable(packageName)) {
            return;
        }
        synchronized (this.mAppCommandMap) {
            bundle.putString("pkg", packageName);
            Message msg = this.mHandler.obtainMessage();
            msg.what = 113;
            msg.obj = bundle;
            String method_name = bundle.getString("method_name");
            if (method_name != null && this.mAppCommandMap.get(method_name) != null) {
                this.mHandler.removeEqualMessages(113, bundle);
            }
            this.mAppCommandMap.put(method_name, bundle);
            this.mHandler.sendMessageDelayed(msg, 0L);
        }
    }

    private final class RemoteCallbackWrapper implements IBinder.DeathRecipient {
        IBinder appBinder;
        IVivoDisplayEnhanceCallback enhanceCallback;
        String packageName;

        RemoteCallbackWrapper(String pkgName, IVivoDisplayEnhanceCallback callback) {
            VSlog.i(NovaUsecaseControllerV3.TAG, "New RemoteCallbackDeathRecipient " + this + ",binder = " + this.appBinder);
            this.appBinder = callback.asBinder();
            this.packageName = pkgName;
            this.enhanceCallback = callback;
        }

        public IVivoDisplayEnhanceCallback getCallback() {
            return this.enhanceCallback;
        }

        public void linkToDeath() throws RemoteException {
            try {
                this.appBinder.linkToDeath(this, 0);
            } catch (RemoteException e) {
                VSlog.e(NovaUsecaseControllerV3.TAG, "linkToDeath fail, binder = " + this.appBinder);
            }
        }

        public void unlinkToDeath() {
            this.appBinder.unlinkToDeath(this, 0);
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            synchronized (NovaUsecaseControllerV3.this.mIcCallbackList) {
                VSlog.i(NovaUsecaseControllerV3.TAG, "RemoteCallbackDeathRecipient dead " + this + ",binder = " + this.appBinder);
                NovaUsecaseControllerV3.this.clearDeadCallback(this.packageName);
            }
        }
    }

    public void registerIcStateCallback(String packageName, IVivoDisplayEnhanceCallback callback) {
        synchronized (this.mIcCallbackList) {
            if (callback == null) {
                return;
            }
            VSlog.d(TAG, "registerIcStateCallback package = " + packageName + " callback = " + callback + " ENABLE_IC = " + this.ENABLE_IC + " binder = " + callback.asBinder());
            if (this.ENABLE_IC && !TextUtils.isEmpty(packageName)) {
                HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mIcCallbackList.get(packageName);
                if (pkgCallbackLists == null) {
                    pkgCallbackLists = new HashMap<>();
                    this.mIcCallbackList.put(packageName, pkgCallbackLists);
                }
                IBinder binder = callback.asBinder();
                RemoteCallbackWrapper currentCallback = pkgCallbackLists.get(binder);
                if (currentCallback != null) {
                    currentCallback.unlinkToDeath();
                    pkgCallbackLists.remove(binder);
                }
                RemoteCallbackWrapper remoteCallbackWrapper = new RemoteCallbackWrapper(packageName, callback);
                remoteCallbackWrapper.linkToDeath();
                pkgCallbackLists.put(binder, remoteCallbackWrapper);
                clearDeadCallback(packageName);
                printCallbacks();
            }
        }
    }

    public void unregisterIcStateCallback(String packageName, IVivoDisplayEnhanceCallback callback) {
        synchronized (this.mIcCallbackList) {
            if (callback == null) {
                return;
            }
            VSlog.d(TAG, "unregisterIcStateCallback package = " + packageName + " callback = " + callback + " ENABLE_IC = " + this.ENABLE_IC + " binder = " + callback.asBinder());
            if (this.ENABLE_IC && !TextUtils.isEmpty(packageName)) {
                HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mIcCallbackList.get(packageName);
                if (pkgCallbackLists == null) {
                    return;
                }
                IBinder binder = callback.asBinder();
                RemoteCallbackWrapper remoteCallbackWrapper = pkgCallbackLists.get(binder);
                remoteCallbackWrapper.unlinkToDeath();
                pkgCallbackLists.remove(binder);
                printCallbacks();
            }
        }
    }

    public void printCallbacks() {
        for (String key : this.mIcCallbackList.keySet()) {
            VSlog.d(TAG, "printCallbacks key = " + key);
            HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mIcCallbackList.get(key);
            for (IBinder binderKey : pkgCallbackLists.keySet()) {
                IVivoDisplayEnhanceCallback cb = pkgCallbackLists.get(binderKey).getCallback();
                VSlog.d(TAG, "printCallbacks  cb  =  " + cb + "  binder = " + cb.asBinder());
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void clearDeadCallback(String packageName) {
        synchronized (this.mIcCallbackList) {
            HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mIcCallbackList.get(packageName);
            if (pkgCallbackLists == null) {
                return;
            }
            Iterator iterator = pkgCallbackLists.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<IBinder, RemoteCallbackWrapper> entry = iterator.next();
                RemoteCallbackWrapper remoteCallbackWrapper = entry.getValue();
                if (!entry.getKey().isBinderAlive() && remoteCallbackWrapper != null) {
                    remoteCallbackWrapper.unlinkToDeath();
                    iterator.remove();
                    VSlog.d(TAG, "clearDeadCallback packageName = " + packageName + " key = " + entry.getKey());
                }
            }
            if (pkgCallbackLists.size() == 0) {
                this.mIcCallbackList.remove(packageName);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isVideoLanscape(String packageName) {
        if (this.mMemcSupportList == null) {
            this.mMemcSupportList = getSupportList(0);
        }
        return this.mMemcSupportList.contains(packageName) && isLandscape();
    }

    private boolean checkPackageEnable(String packageName) {
        if (!this.ENABLE_IC) {
            VSlog.d(TAG, " display ic is not enable!");
            return false;
        }
        if (packageName != null && packageName.contains("android.uid.system")) {
            return true;
        }
        if (packageName == null || !packageName.contains("android.uid.phone")) {
            return packageName != null && this.mPackageWhiteListMap.containsKey(packageName);
        }
        return true;
    }

    private String getflattenString(String packageName, String activityName) {
        if (activityName.length() > 0 && activityName.charAt(0) == '.') {
            return packageName + "/" + packageName + activityName;
        }
        return packageName + "/" + activityName;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getPkgNameFromComp(String ComponentName) {
        if (ComponentName == null) {
            return null;
        }
        int index = ComponentName.indexOf("/");
        if (index < 1) {
            return null;
        }
        return ComponentName.substring(0, ComponentName.indexOf("/"));
    }

    private boolean usecaseEquals(VisdisplaySetting.UsecaseInfo usecaseInfo1, VisdisplaySetting.UsecaseInfo usecaseInfo2) {
        if (usecaseInfo1 == null || usecaseInfo2 == null) {
            return false;
        }
        Parcel request = Parcel.obtain();
        usecaseInfo2.writeToParcel(request, 0);
        request.setDataPosition(0);
        int ret_compare_usecase_info = usecaseInfo1.CompareUsecaseInfo(request);
        VSlog.d(TAG, "Compare with previous Usecase Info: after ret is " + Integer.toBinaryString(ret_compare_usecase_info));
        request.recycle();
        return ret_compare_usecase_info == 0;
    }

    public List<String> getSupportList(int type) {
        VSlog.d(TAG, "getSupportList =======================  type = " + type);
        return this.mDisplayEnhanceNovaWhiteList.getSupportPkgList(type);
    }

    private void initMainSwitchState() {
        int isInited = Settings.System.getIntForUser(this.mContext.getContentResolver(), INIT_MAIN_SWITCH_SETTING, 0, -2);
        if (isInited == 1) {
            return;
        }
        setDisplayEnhanceState(0, 1);
        setDisplayEnhanceState(5, 0);
        setDisplayEnhanceState(1, 1);
        Settings.System.putIntForUser(this.mContext.getContentResolver(), INIT_MAIN_SWITCH_SETTING, 1, -2);
    }

    public void setDisplayEnhanceState(int type, int state) {
        String key;
        VSlog.e(TAG, "setDisplayEnhanceState, type=" + type + " state = " + state + "  mContext = " + this.mContext);
        switch (type) {
            case 0:
                key = MEMC_MAIN_SWITCH_SETTING;
                this.mMemcMainSwitchState = state;
                Settings.System.putIntForUser(this.mContext.getContentResolver(), MEMC_USER_SWITCH_SETTING, state, -2);
                break;
            case 1:
                key = SDR2HDR_MAIN_SWITCH_SETTING;
                this.mSdr2hdrMainSwitchState = state;
                break;
            case 5:
                key = NR_MAIN_SWITCH_SETTING;
                this.mNrMainSwitchState = state;
                break;
            case 8:
                key = SUPER_RESOLUTION_MAIN_SWITCH_SETTING;
                this.mSuperResolutionMainSwitchState = state;
                break;
            default:
                return;
        }
        Settings.System.putIntForUser(this.mContext.getContentResolver(), key, state, -2);
    }

    public int getDisplayEnhanceState(int type) {
        String key;
        int result;
        VSlog.d(TAG, "getDisplayEnhanceState type = " + type + " nr = " + this.mNrMainSwitchState + " memc = " + this.mMemcMainSwitchState + " sdr2hdr = " + this.mSdr2hdrMainSwitchState + " Aisr = " + this.mSuperResolutionMainSwitchState);
        switch (type) {
            case 0:
                key = MEMC_MAIN_SWITCH_SETTING;
                result = this.mMemcMainSwitchState;
                break;
            case 1:
                key = SDR2HDR_MAIN_SWITCH_SETTING;
                result = this.mSdr2hdrMainSwitchState;
                break;
            case 5:
                key = NR_MAIN_SWITCH_SETTING;
                result = this.mNrMainSwitchState;
                break;
            case 8:
                key = SUPER_RESOLUTION_MAIN_SWITCH_SETTING;
                result = this.mSuperResolutionMainSwitchState;
                break;
            default:
                return 0;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), key, result, -2);
    }

    private int getNovaMemcFps() {
        if (this.mVisdisplaySetting != null) {
            int ret = this.mVisdisplaySetting.getMEMCFPS();
            VSlog.e(TAG, "memcFps =" + ret);
            return ret;
        }
        return 0;
    }

    public int getDisplayEnhanceMemcFps() {
        return getNovaMemcFps();
    }

    public int getPackageSettingState(int type, String name) {
        Integer state;
        Map<String, Integer> packageMap = this.mDisplayEnhanceNovaWhiteList.getAppSwitchList(type);
        if (packageMap == null || packageMap.isEmpty() || name == null || (state = packageMap.get(name)) == null) {
            return 0;
        }
        return state.intValue();
    }

    public void setPackageSettingState(int type, String name, int state) {
        Map<String, Integer> packageMap = this.mDisplayEnhanceNovaWhiteList.getAppSwitchList(type);
        if (name == null || packageMap == null) {
            return;
        }
        Integer oldStateInteger = packageMap.get(name);
        int oldState = oldStateInteger != null ? oldStateInteger.intValue() : 0;
        VSlog.d(TAG, "setPackageSettingState: name=" + name + ", state=" + state + ", oldState=" + oldState);
        if (oldState == state) {
            return;
        }
        packageMap.put(name, Integer.valueOf(state));
        this.mDisplayEnhanceNovaWhiteList.setPackageSettingState(type, name, state);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onScreenStateChanged(int state) {
        VSlog.d(TAG, "onScreenStateChanged: state=" + state);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onForegroundPackageChanged(String name) {
        VSlog.d(TAG, "onForegroundPackageChanged: name=" + name);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onForegroundActivityChanged(String name, int state) {
        if (name == null || !this.ENABLE_IC || this.mAppObserver == null) {
            return;
        }
        Message msg = this.mHandler.obtainMessage();
        msg.what = 100;
        msg.arg1 = state;
        msg.obj = name;
        removeMessage(100);
        this.mHandler.sendMessageDelayed(msg, 300L);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void dump(PrintWriter pw) {
    }

    private String getForegroundAppPackageName() {
        if (this.mAppObserver == null) {
            return "";
        }
        return this.mAppObserver.getForegroundAppPackageName();
    }

    private boolean isLauncher(String name) {
        if (name == null) {
            return false;
        }
        return name.contains("com.bbk.launcher2") || name.contains("com.android.launcher3");
    }

    private void handleGameEffectImmediately() {
        if ((this.mIsMultWindow || hasPinedMode()) && this.mUsecaseStateBuilder.getGameMemcFps() != 0) {
            VSlog.d(TAG, "handleGameEffectImmediately not support memc!");
            this.mUsecaseStateBuilder.setGameMemcFps(0);
        }
        updateUsecaseBuilder(getPkgNameFromComp(this.mCurrentResumedActivityName));
        this.mUsecaseStateBuilder.setReason("Game Request");
        UsecaseState state = this.mUsecaseStateBuilder.build();
        VSlog.d(TAG, "handleGameEffectImmediately state = " + state.toString());
        if (this.mCurrentCommand.equals(state.generateCommand())) {
            VSlog.d(TAG, "same command = " + this.mCurrentCommand);
        } else {
            computeUsecase(this.mCurrentResumedActivityName, state);
        }
    }

    private void handleGameEffectDelay(int time) {
        Message msg = this.mHandler.obtainMessage();
        msg.what = 111;
        removeMessage(111);
        this.mHandler.sendMessageDelayed(msg, time);
    }

    private void notifyMemcStatusChangeToFrameTracker(int memcEnable, int inFps, int targetFps, int outFps) {
        boolean success;
        if (this.mSurfaceFlinger == null) {
            this.mSurfaceFlinger = ServiceManager.checkService(LcmContext.SURFACE_FLINGER);
        }
        if (this.mSurfaceFlinger == null) {
            VSlog.e(TAG, "notifyMemcStatusChangeToFrameTracker SF null!");
            return;
        }
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken("android.ui.ISurfaceComposer");
                data.writeInt(memcEnable);
                data.writeInt(inFps);
                data.writeInt(targetFps);
                data.writeInt(outFps);
                success = this.mSurfaceFlinger.transact(120004, data, reply, 0);
                reply.readInt();
            } catch (RemoteException | SecurityException e) {
                VSlog.e(TAG, "transact failed:", e);
                success = false;
            }
            if (!success) {
                VSlog.e(TAG, "notifyMemcStatusChangeToFrameTracker failed");
            }
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    public int setDisplayEnhanceConfigure(int type, int[] values, int count) {
        VSlog.e(TAG, "setDisplayEnhanceConfigure, type=" + type + " count = " + count);
        for (int i = 0; i < count; i++) {
            VSlog.e(TAG, " values :" + values[i]);
        }
        this.mVisualEnhanceChanged = false;
        switch (type) {
            case 8:
                if (count >= 10) {
                    this.mUsecaseStateBuilder.setGamesdr2hdrmode(values[0]);
                    this.mUsecaseStateBuilder.setColorInfo(new VisdisplaySetting.ColorInfo(1, values[1], values[2], values[3], 128, 512));
                    if (count == 11 && values[10] == 1) {
                        this.mUsecaseStateBuilder.setVisualMode(1);
                        VivoNovaBrightness.getInstance().setFliterMode(1);
                    } else if (this.mUsecaseStateBuilder.getVisualMode() == 1) {
                        VivoNovaBrightness.getInstance().setFliterMode(0);
                        this.mUsecaseStateBuilder.setVisualMode(0);
                        updateNovaBrightness(1.0f);
                    }
                    this.mUsecaseStateBuilder.setColorHue(values[4]);
                    this.mUsecaseStateBuilder.setSr_mode(VisdisplaySetting.EN_SR_LOW);
                    this.mUsecaseStateBuilder.setSr_gain(values[6]);
                    this.mUsecaseStateBuilder.setWhiteBalanceInfo(new VisdisplaySetting.WhiteBalanceInfo(1, values[7], values[9], values[8], 512, 512, 512, 60992));
                    if (values[0] == 61072 && values[5] == 60784) {
                        if (this.mUsecaseStateBuilder.isGameVisualEnhanceEnable()) {
                            this.mVisualEnhanceChanged = true;
                        }
                        this.mUsecaseStateBuilder.setGameVisualEnhance(false);
                    } else {
                        if (!this.mUsecaseStateBuilder.isGameVisualEnhanceEnable()) {
                            this.mVisualEnhanceChanged = true;
                        }
                        this.mUsecaseStateBuilder.setGameVisualEnhance(true);
                    }
                    if (this.mUsecaseStateBuilder.build().generateCommand().equals(this.mCurrentCommand)) {
                        handleGameEffectDelay(16);
                    } else {
                        handleGameEffectDelay(100);
                    }
                }
                return 1;
            case 9:
                this.mUsecaseStateBuilder.setGameLdsr(values[0]);
                handleGameEffectDelay(100);
                return 1;
            case 56:
                if (count == 1 && values[0] == 1) {
                    this.mUsecaseStateBuilder.setGameMemcFps(0);
                    handleGameEffectDelay(100);
                }
                return 1;
            case 258:
                if (count == 1 && values[0] == 0) {
                    this.mUsecaseStateBuilder.setGameMemcFps(0);
                    this.mUsecaseStateBuilder.setGameClientPid(0);
                    this.mUsecaseStateBuilder.setGameFpsFlags(0);
                    this.mUsecaseStateBuilder.setGameFpsFlag1(0);
                    this.mUsecaseStateBuilder.setGameFpsFlag2(0);
                    this.mUsecaseStateBuilder.setGameMemcDfps(0);
                    this.mUsecaseStateBuilder.setGameMemcTargetFps(0);
                    this.mUsecaseStateBuilder.setGameAccquireFps(0);
                    this.mUsecaseStateBuilder.setGamePassThrough(false);
                    this.mUsecaseStateBuilder.setGameStepTempCtl(false);
                    this.mUsecaseStateBuilder.setGameStartEventCtl(false);
                } else if (count >= 7) {
                    this.mUsecaseStateBuilder.setGameClientPid(values[0]);
                    this.mUsecaseStateBuilder.setGameFpsFlags(values[1]);
                    this.mUsecaseStateBuilder.setGameFpsFlag1(values[2]);
                    this.mUsecaseStateBuilder.setGameFpsFlag2(values[3]);
                    this.mUsecaseStateBuilder.setGameMemcFps(values[4]);
                    this.mUsecaseStateBuilder.setGameMemcDfps(values[5]);
                    this.mUsecaseStateBuilder.setGameMemcTargetFps(values[6]);
                    this.mUsecaseStateBuilder.setGameAccquireFps(values[6]);
                    if (count >= 8) {
                        this.mUsecaseStateBuilder.setGameAccquireFps(values[7]);
                    }
                    if (count >= 9) {
                        this.mGameMemcFtFlags = values[8];
                        updateGameMemcFtStatus(this.mGameMemcFtFlags);
                    }
                }
                handleGameEffectDelay(100);
                return 1;
            default:
                return 1;
        }
    }

    /* JADX WARN: Failed to find 'out' block for switch in B:5:0x0041. Please report as an issue. */
    public int getDisplayEnhanceConfigure(int type, int[] values, int count) {
        VSlog.e(TAG, "setPackageSettingState, type=" + type + " count = " + count);
        for (int i = 0; i < count; i++) {
            VSlog.e(TAG, " values :" + values[i]);
        }
        switch (type) {
        }
        return 1;
    }

    public int getCurrentIcState() {
        if (this.mVisdisplaySetting != null) {
            return this.mVisdisplaySetting.getUsecaseID();
        }
        return 0;
    }

    private int getNovaTE() {
        if (this.mVisdisplaySetting != null) {
            return this.mVisdisplaySetting.getTE();
        }
        return this.mGlobalFps;
    }

    private boolean confirmFinalFps(int rate, boolean support360TE) throws InterruptedException {
        boolean isTargetFps = this.mGlobalFps == rate && this.mActiveConfigBits == this.mRequestFpsConfigBits;
        boolean isRequireNovaTE = this.mIcVersion.contains(LcmProperty.NOVA_VER_335) || this.mIcVersion.contains("iQOO0301");
        if (isRequireNovaTE && isTargetFps) {
            int loopTime = 0;
            while (loopTime < 6) {
                VSlog.d(TAG, " confirmFinalFps TE= " + getNovaTE());
                if (this.mGlobalFps == getNovaTE() || (this.mActiveConfigBits == 0 && getNovaTE() == 360 && support360TE)) {
                    return true;
                }
                loopTime++;
                try {
                    Thread.sleep(50L);
                } catch (Exception e) {
                }
            }
            return this.mGlobalFps == getNovaTE() || (this.mActiveConfigBits == 0 && getNovaTE() == 360 && support360TE);
        }
        return isTargetFps;
    }

    private boolean blockFpsChanging(int rate, boolean support360TE) throws InterruptedException {
        try {
            Thread.sleep(50L);
        } catch (Exception e) {
        }
        VSlog.d(TAG, " blockFpsChanging start! curFps = " + this.mGlobalFps + " activityConfigBits = " + this.mActiveConfigBits + " TE = " + getNovaTE() + " sp360 = " + support360TE);
        if (confirmFinalFps(rate, support360TE)) {
            return true;
        }
        if (this.mFpsLatch != null) {
            try {
                this.mFpsLatch.await(VivoNetEvolve.RETRY_INTERVAL_UNIT, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e2) {
                VSlog.d(TAG, " blockFpsChanging interrupted!");
            }
            VSlog.d(TAG, " blockFpsChanging end! curFps = " + this.mGlobalFps + " activityConfigBits = " + this.mActiveConfigBits + " TE = " + getNovaTE());
            this.mFpsLatch = null;
            return confirmFinalFps(rate, support360TE);
        }
        return false;
    }

    boolean isIcVersionV3() {
        return (this.mIcVersion == null || this.mIcVersion.contains("NT72325") || this.mIcVersion.contains("NT72326")) ? false : true;
    }

    private boolean blockUsecaseChanging(int targetUsecaseId, int sceneModeId) throws InterruptedException {
        VSlog.d(TAG, " blockUsecaseChanging start! sceneModeId = " + sceneModeId + " mSceneModeId = " + this.mSceneModeId + " v3 = " + isIcVersionV3());
        if (isIcVersionV3()) {
            if (sceneModeId == this.mSceneModeId) {
                return true;
            }
        } else if (this.mVisdisplaySetting.getUsecaseID() == targetUsecaseId) {
            return true;
        }
        try {
            VSlog.d(TAG, " blockUsecaseChanging start! ");
            if (this.mUsecaseLatch != null && !this.mGotoSleep) {
                this.mUsecaseLatch.await(1500L, TimeUnit.MILLISECONDS);
            }
        } catch (InterruptedException e) {
            VSlog.d(TAG, " blockUsecaseChanging interrupted!");
        }
        VSlog.d(TAG, " blockUsecaseChanging end! ");
        if ((sceneModeId == this.mSceneModeId && isIcVersionV3()) || this.mVisdisplaySetting.getUsecaseID() == targetUsecaseId) {
            return true;
        }
        int getUsecaseTimes = 0;
        while (getUsecaseTimes < 10 && !this.mGotoSleep) {
            VSlog.d(TAG, "blockUsecaseChanging loop get usecsase = " + this.mVisdisplaySetting.getUsecaseID());
            if (this.mVisdisplaySetting.getUsecaseID() == targetUsecaseId) {
                VSlog.d(TAG, "blockUsecaseChanging loop get final usecsase = " + this.mVisdisplaySetting.getUsecaseID() + " ,mCurrentUsecase = " + targetUsecaseId);
                return true;
            }
            getUsecaseTimes++;
            try {
                Thread.sleep(80L);
            } catch (Exception e2) {
            }
        }
        return this.mVisdisplaySetting.getUsecaseID() == targetUsecaseId;
    }

    private boolean blockUsecaseTarget(int targetId) throws InterruptedException {
        if (this.mVisdisplaySetting.getUsecaseID() == targetId) {
            return true;
        }
        int getUsecaseTimes = 0;
        while (getUsecaseTimes < 10) {
            if (this.mVisdisplaySetting.getUsecaseID() == targetId) {
                VSlog.d(TAG, "blockUsecaseTarget targetId = " + targetId);
                return true;
            }
            getUsecaseTimes++;
            try {
                Thread.sleep(80L);
            } catch (Exception e) {
            }
        }
        return this.mVisdisplaySetting.getUsecaseID() == targetId;
    }

    private boolean accquireFpsSafely(int rate, int reqDFps, String reason, int pid, int flags, int flag1, int flag2, boolean support360TE) {
        int reqConfigBits;
        int mode = isDC18PStatus() ? 3 : 4;
        if (this.mDefaultPhysicalDisplay != null) {
            int reqConfigBits2 = this.mDefaultPhysicalDisplay.getFixedRefreshRateConfigBits(rate, mode);
            reqConfigBits = reqConfigBits2;
        } else {
            reqConfigBits = 0;
        }
        return accquireFpsSafely(rate, reqDFps, reqConfigBits, reason, pid, flags, flag1, flag2, support360TE);
    }

    private boolean accquireFpsSafely(int rate, int reqDFps, int reqConfigBits, String reason, int pid, int flags, int flag1, int flag2, boolean support360TE) throws InterruptedException {
        String str;
        VSlog.d(TAG, "accquireFpsSafely   mHandle = " + this.mHandle + " accquireFps = " + rate + " curFps = " + this.mGlobalFps + ", reqConfigBits = " + reqConfigBits + ", sp360 = " + support360TE + " reason = " + reason);
        if (this.mHandle < 0) {
            waitAnimationIfNeed();
            this.mFpsLatch = new CountDownLatch(1);
            this.mRequestFpsConfigBits = reqConfigBits;
            int req_pid = pid == 0 ? Process.myPid() : pid;
            int req_flags = flags == 0 ? 1 : flags;
            this.mHandle = RefreshRateAdjuster.getInstance().acquireRefreshRate(RefreshRateAdjuster.getInstance().nextHandle(), SceneManager.FIX_RATE_SCENE, "NovaMemcDisplayEnhance" + reason, -1, 0, rate, reqDFps, reqConfigBits, 0, 100, 0, 0, req_pid, req_flags | 2, flag1, flag2);
            if (this.mHandle < 0) {
                VSlog.e(TAG, "acquireRefreshRate fail");
                return false;
            }
            str = TAG;
            this.mAccquireFps = rate;
            if (blockFpsChanging(rate, support360TE)) {
                return true;
            }
        } else {
            str = TAG;
        }
        VSlog.d(str, "accquireFpsSafely end handle = " + this.mHandle);
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void releaseFpsSafely(String reason) throws InterruptedException {
        VSlog.d(TAG, "releaseRefreshRate mHandle = " + this.mHandle + " reason = " + reason);
        if (this.mHandle > 0) {
            waitAnimationIfNeed();
            RefreshRateAdjuster.getInstance().releaseRefreshRate(this.mHandle);
            this.mHandle = -1L;
            this.mAccquireFps = -1;
        }
    }

    @Override // com.android.server.display.color.displayenhance.PowerTemperatureListener
    public boolean onTemperatureChanged(int temperature) {
        if (!this.ENABLE_IC || this.mUsecaseStateBuilder == null) {
            return false;
        }
        this.mTemperature = temperature;
        VSlog.d(TAG, "onTemperatureChanged: temperature = " + temperature + ", isVideoScene = " + isVideoScene());
        if (temperature >= this.mUsecaseStateBuilder.videoMemcMaxTemp && isVideoScene()) {
            VSlog.d(TAG, "checkTemperature: temperature is to high " + this.mTemperature);
            if (this.mHandler != null) {
                Message msg = this.mHandler.obtainMessage();
                msg.what = 120;
                removeMessage(120);
                this.mHandler.sendMessageDelayed(msg, 200L);
            }
        } else if (temperature < this.mUsecaseStateBuilder.videoMemcMinTemp && isVideoScene()) {
            VSlog.d(TAG, "checkTemperature: temperature is down " + this.mTemperature);
            if (this.mHandler != null) {
                Message msg2 = this.mHandler.obtainMessage();
                msg2.what = 120;
                removeMessage(120);
                this.mHandler.sendMessageDelayed(msg2, 200L);
            }
        }
        return false;
    }

    @Override // com.android.server.display.color.displayenhance.PowerTemperatureListener
    public boolean onPowerStateChanged(int state) {
        VSlog.d(TAG, "onPowerStateChanged: state = " + state);
        if (!this.ENABLE_IC || this.mUsecaseStateBuilder == null) {
            return false;
        }
        if (state == 2 || state == 5) {
            this.mUsecaseStateBuilder.setSave_power_mode(true);
            Settings.System.putIntForUser(this.mContext.getContentResolver(), MEMC_MAIN_SWITCH_SETTING, 0, -2);
        } else if (state != 2 && state != 5) {
            this.mUsecaseStateBuilder.setSave_power_mode(false);
            Settings.System.putIntForUser(this.mContext.getContentResolver(), MEMC_MAIN_SWITCH_SETTING, this.mMemcMainSwitchState, -2);
        }
        if (this.mHandler != null) {
            Message msg = this.mHandler.obtainMessage();
            msg.what = 119;
            removeMessage(119);
            this.mHandler.sendMessageDelayed(msg, 200L);
        }
        return false;
    }

    private void registerSplitScreenModeObserver() {
        this.mContentResolver = this.mContext.getContentResolver();
        if (this.mContentResolver != null) {
            SplitScreenModeObserver splitScreenModeObserver = new SplitScreenModeObserver(this.mHandler);
            this.mContentResolver.registerContentObserver(Settings.System.getUriFor(SPLIT_PANEL_MODE_CHANGE_URI), true, splitScreenModeObserver);
        } else {
            VSlog.e(TAG, "ContentResolver is null.");
        }
    }

    private class SplitScreenModeObserver extends ContentObserver {
        public SplitScreenModeObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            try {
                boolean isSplitMode = Settings.System.getInt(NovaUsecaseControllerV3.this.mContentResolver, NovaUsecaseControllerV3.SPLIT_PANEL_MODE_CHANGE_URI, 0) == 1;
                NovaUsecaseControllerV3.this.mIsMultWindow = isSplitMode;
                int delay = 0;
                VSlog.e(NovaUsecaseControllerV3.TAG, "Split Mode change mIsMultWindow :" + NovaUsecaseControllerV3.this.mIsMultWindow + " foregroundActivity = " + NovaUsecaseControllerV3.this.mCurrentResumedActivityName);
                Message msg = NovaUsecaseControllerV3.this.mHandler.obtainMessage();
                msg.what = 112;
                if (!NovaUsecaseControllerV3.this.mIsMultWindow) {
                    delay = 1500;
                }
                NovaUsecaseControllerV3.this.mHandler.sendMessageDelayed(msg, delay);
            } catch (Exception e) {
                VSlog.e(NovaUsecaseControllerV3.TAG, "Split Mode Observer error cause:" + e);
            }
        }
    }

    private boolean isInGameMode() {
        return this.mUsecaseStateBuilder.build().category == 1;
    }

    boolean isAnalogBypass() {
        return (this.mVisdisplaySetting == null || this.mVisdisplaySetting.getUsecaseID() == 0 || this.mVisdisplaySetting.getUsecaseID() == 61088) && this.mVisdisplaySetting.getPassthroughStatus() == 0;
    }

    private int getUsecaseResIndex(int width, int height) {
        if (width == 1080 && height == 2400) {
            return 1;
        }
        if (width == 1440 && height == 3200) {
            return 2;
        }
        if (width == 1260 && height == 2800) {
            return 3;
        }
        if (width == 1172 && height == 2748) {
            return 4;
        }
        if (width == 2200 && height == 2480) {
            return 5;
        }
        if (width == 1080 && height == 2376) {
            return 6;
        }
        if (width == 1440 && height == 3168) {
            return 7;
        }
        return -1;
    }

    private void parsePtParams() {
        String[] params = LcmFeature.mNovaMemcPassthroughParam.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
        this.ptOriginalWidth = Integer.parseInt(params[0]);
        this.ptOriginalHeight = Integer.parseInt(params[1]);
        this.ptTargetWidth = Integer.parseInt(params[2]);
        this.ptTargetHeight = Integer.parseInt(params[3]);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isPtTargetResolution(int resolution) {
        if (!this.isPtParamParsed) {
            parsePtParams();
            this.isPtParamParsed = true;
        }
        int ptTargetResIndex = getUsecaseResIndex(this.ptTargetWidth, this.ptTargetHeight);
        VSlog.d(TAG, "ptTargetResIndex = " + ptTargetResIndex + " ptOriginalWidth = " + this.ptOriginalWidth + " ptOriginalHeight = " + this.ptOriginalHeight + " ptTargetWidth = " + this.ptTargetWidth + " ptTargetHeight = " + this.ptTargetHeight);
        return resolution == ptTargetResIndex;
    }

    public void setVivoColorManager(VivoColorManagerService colorManager) {
        this.mVivoColorManager = colorManager.getColorModeControllerInstance();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean hasPinedMode() {
        return this.mAtms.hasPinnedTask();
    }

    private boolean isLandscape() {
        return this.mContext != null && this.mContext.getResources().getConfiguration().orientation == 2;
    }

    private String getBlastScPkg(String blastSc) {
        int startIndex = blastSc.indexOf("[");
        int endIndex = blastSc.indexOf("/");
        if (startIndex < endIndex) {
            return blastSc.substring(startIndex + 1, endIndex);
        }
        return "";
    }

    private boolean isInVivoFreeForm() {
        return false;
    }

    public void notifySurfaceViewChange(boolean visible, Rect frame, String blastSc) {
        VSlog.d(TAG, "notifySurfaceViewChange visible = " + visible + " frame = " + frame + " islandScape = " + isLandscape() + " frame.width = " + frame.width() + " frame.height() = " + frame.height() + " mScreenWidth = " + this.mScreenWidth + " mScreenHeight " + this.mScreenHeight + " BlastSc = " + blastSc);
        if (!this.ENABLE_IC || isInVivoFreeForm()) {
            return;
        }
        Message msg = this.mHandler.obtainMessage();
        msg.what = 103;
        removeMessage(103);
        this.mHandler.sendMessageDelayed(msg, 1000L);
    }

    private String getAppName(String packageName) throws PackageManager.NameNotFoundException {
        try {
            PackageInfo pi = this.mContext.getPackageManager().getPackageInfo(packageName, 0);
            return pi.applicationInfo.loadLabel(this.mContext.getPackageManager()).toString();
        } catch (PackageManager.NameNotFoundException e) {
            VSlog.e(TAG, "Can't get calling app package info");
            e.printStackTrace();
            return packageName;
        }
    }

    public boolean isNovaAvailable() throws NumberFormatException {
        String extic_enable_str = VivoLcmUtils.readKernelNode("/sys/lcm/extic_enable");
        try {
            VSlog.d(TAG, "extic_enable_str = " + extic_enable_str);
            int enable = Integer.parseInt(extic_enable_str);
            return enable == 1;
        } catch (Exception e) {
            VSlog.d(TAG, "parseInt extic_enable error!");
            return false;
        }
    }

    public boolean supportMultiResolution() throws NumberFormatException {
        if (DeviceStateProviderImpl.mIsFoldPhone) {
            return true;
        }
        String enable_multi_res = VivoLcmUtils.readKernelNode("/sys/lcm/panel_mult_res");
        try {
            VSlog.d(TAG, "enable_multi_res = " + enable_multi_res);
            int enable = Integer.parseInt(enable_multi_res);
            if (enable == 1) {
                return true;
            }
            return false;
        } catch (Exception e) {
            VSlog.d(TAG, "parseInt panel_mult_res error!");
            return true;
        }
    }

    public boolean getLtpoMode(int te) {
        String high_te = "high_te=" + te;
        String ltpoMode = VivoLcmUtils.readKernelNode("/sys/lcm/ltpo_mode");
        VSlog.d(TAG, "ltpoMode = " + ltpoMode);
        if (ltpoMode == null || !ltpoMode.contains(high_te)) {
            return false;
        }
        return true;
    }

    private final class DisplayObserver extends DisplayEventReceiver {
        public DisplayObserver(Handler handler) {
            super(handler.getLooper(), 0, 3);
        }

        public void onModeChanged(long timestampNanos, long physicalDisplayId, int configId, long renderPeriod) {
            try {
                PhysicalDisplay display = PhysicalDisplayManager.getInstance().getPhysicalDisplay(physicalDisplayId);
                if (display != null && display.isMultiConfig()) {
                    NovaUsecaseControllerV3.this.mGlobalFps = display.getSupportedConfigs().get(configId).fps;
                    NovaUsecaseControllerV3.this.mActiveConfigBits = display.getSupportedConfigs().get(configId).configBits;
                    if (NovaUsecaseControllerV3.this.mGlobalFps == NovaUsecaseControllerV3.this.mAccquireFps && NovaUsecaseControllerV3.this.mActiveConfigBits == NovaUsecaseControllerV3.this.mRequestFpsConfigBits && NovaUsecaseControllerV3.this.mFpsLatch != null) {
                        NovaUsecaseControllerV3.this.mFpsLatch.countDown();
                    }
                }
                VSlog.d(NovaUsecaseControllerV3.TAG, "onModeChanged curFps = " + NovaUsecaseControllerV3.this.mGlobalFps + " config.fps = " + GlobalConfigs.getVsyncRate() + " mAccquireFps = " + NovaUsecaseControllerV3.this.mAccquireFps + " configId = " + configId + " configBits = " + NovaUsecaseControllerV3.this.mActiveConfigBits);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        public void onFrameRateOverridesChanged(long timestampNanos, long physicalDisplayId, DisplayEventReceiver.FrameRateOverride[] overrides) {
        }
    }

    public void notifyDanmaku(boolean hasDanmaku, String packageName) {
        if (BBK_PRODUCT_MODEL.contains("PD2307F") || BBK_PRODUCT_MODEL.contains("PD2337F") || BBK_PRODUCT_MODEL.contains("PD2338F")) {
            hasDanmaku = false;
        }
        this.mUsecaseStateBuilder.setVideoHasDanmaku(hasDanmaku);
        updateUsecaseBuilder(packageName);
        UsecaseState state = this.mUsecaseStateBuilder.build();
        boolean isSameCommand = state.generateCommand().equals(this.mCurrentCommand) || state.diff(this.mCurrentState) == 8;
        VSlog.d(TAG, "notifyDanmaku hasDanmaku = " + hasDanmaku + ", packageName = " + packageName + " currentId = " + this.mCurUsecaseID + ", video_memc = " + this.mUsecaseStateBuilder.videoMemc + ", isSameCommand = " + isSameCommand);
        if (checkPackageEnable(packageName) && !isSameCommand) {
            Message msg = this.mHandler.obtainMessage();
            msg.what = 117;
            msg.obj = packageName;
            removeMessage(117);
            this.mHandler.sendMessageDelayed(msg, 200L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopMonitorThread() {
        VSlog.d(TAG, "stopMonitorThread min = " + this.mMemcMinFps + " max = " + this.mMemcMaxFps + " delay = " + this.mMemcFrameDelay);
        this.mStopListenFps = true;
        this.mUsecaseStateBuilder.setVideoHasDanmaku(true);
        if (this.mDanmakuThread != null) {
            this.mDanmakuThread.interrupt();
            this.mDanmakuThread = null;
        }
    }

    public Point getMaxResolution() {
        Display.Mode[] supportModes;
        Point res = new Point(-1, -1);
        Display display = this.mDisplayManager.getDisplay(0);
        new ArraySet();
        if (display != null && (supportModes = display.getSupportedModes()) != null) {
            for (Display.Mode mode : supportModes) {
                if (mode.getPhysicalWidth() > res.x) {
                    res.x = mode.getPhysicalWidth();
                }
                if (mode.getPhysicalHeight() > res.y) {
                    res.y = mode.getPhysicalHeight();
                }
            }
            VSlog.d(TAG, "getMaxResolution res =  " + res);
        }
        return res;
    }

    private void startMonitorThread() {
        if (!this.mStopListenFps || !isVideoLanscape(getTopActivityPackageName()) || !this.mUsecaseStateBuilder.isEnableVideo()) {
            return;
        }
        this.mStopListenFps = false;
        this.mLastFrameCount = 0;
        VSlog.d(TAG, "startMonitorThread min = " + this.mMemcMinFps + " max = " + this.mMemcMaxFps + " delay = " + this.mMemcFrameDelay);
        this.mDanmakuThread = new Thread(new Runnable() { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV3.6
            @Override // java.lang.Runnable
            public void run() throws InterruptedException {
                while (!NovaUsecaseControllerV3.this.mStopListenFps) {
                    try {
                        String pkgName = NovaUsecaseControllerV3.this.getTopActivityPackageName();
                        if (!NovaUsecaseControllerV3.this.mUsecaseStateBuilder.isEnableVideo() || !NovaUsecaseControllerV3.this.isVideoLanscape(pkgName) || NovaUsecaseControllerV3.this.mUsecaseStateBuilder.save_power_mode || NovaUsecaseControllerV3.this.mTemperature >= NovaUsecaseControllerV3.this.mUsecaseStateBuilder.videoMemcMaxTemp) {
                            NovaUsecaseControllerV3.this.stopMonitorThread();
                        }
                        int curCount = NovaUsecaseControllerV3.this.mVisdisplaySetting.getPageClipCount(NovaUsecaseControllerV3.SF_GET_FRAMERATEHELPER_FPS);
                        int fps = (curCount - NovaUsecaseControllerV3.this.mLastFrameCount) / NovaUsecaseControllerV3.this.mMemcFrameDelay;
                        VSlog.d(NovaUsecaseControllerV3.TAG, "cur count = " + curCount + " last = " + NovaUsecaseControllerV3.this.mLastFrameCount + " fps = " + fps);
                        if (fps == 0) {
                            NovaUsecaseControllerV3.this.notifyDanmaku(true, pkgName);
                        } else if (fps < NovaUsecaseControllerV3.this.mMemcMinFps) {
                            NovaUsecaseControllerV3.this.notifyDanmaku(false, pkgName);
                        } else if (fps > NovaUsecaseControllerV3.this.mMemcMaxFps) {
                            NovaUsecaseControllerV3.this.notifyDanmaku(true, pkgName);
                        }
                        NovaUsecaseControllerV3.this.mLastFrameCount = curCount;
                        Thread.sleep(NovaUsecaseControllerV3.this.mMemcFrameDelay * 1000);
                    } catch (InterruptedException e) {
                        VSlog.d(NovaUsecaseControllerV3.TAG, "FpsMonitor sleep interrupt!");
                    }
                }
                VSlog.d(NovaUsecaseControllerV3.TAG, "FpsMonitorThread stoped!");
            }
        });
        this.mDanmakuThread.start();
    }

    public void onTransitionStart(int syncId, int type, String reason) {
        VSlog.d(TAG, "onTransitionStart");
        if (this.mAnimationLatch != null) {
            this.mAnimationLatch.countDown();
        }
        this.mAnimationLatch = new CountDownLatch(1);
    }

    public void onTransitionFinished(int syncId) {
        VSlog.d(TAG, "onTransitionFinished");
        if (this.mAnimationLatch != null) {
            this.mAnimationLatch.countDown();
        }
    }

    private void waitAnimationIfNeed() throws InterruptedException {
        if (this.mGotoSleep) {
            return;
        }
        try {
            if (this.mAnimationLatch != null) {
                VSlog.d(TAG, "waiting Animation!");
                this.mAnimationLatch.await(1500L, TimeUnit.MILLISECONDS);
            }
            VSlog.d(TAG, "waiting Animation time out!");
        } catch (InterruptedException e) {
            VSlog.d(TAG, " waiting Animation interrupted!");
        }
    }

    public class UsecaseState {
        public static final int FLAG_CATEGORY = 1;
        public static final int FLAG_COLOR = 128;
        public static final int FLAG_FPS_NOT_MEMC_SCENE = 8;
        public static final int FLAG_FPS_SCENE = 4;
        public static final int FLAG_GAME_SDR2HDR = 512;
        public static final int FLAG_LDSR = 16;
        public static final int FLAG_LIGHTPLUS = 256;
        public static final int FLAG_RESOLUTION = 2;
        public static final int FLAG_SDR2HDR = 64;
        public static final int FLAG_SHARPNESS = 32;
        public int category;
        public int colorHue;
        public VisdisplaySetting.ColorInfo colorInfo;
        public String colormode_cmd;
        public int enableLightPlus;
        public int gameAccquireFps;
        public int gameClientPid;
        public int gameFpsFlag1;
        public int gameFpsFlag2;
        public int gameFpsFlags;
        public int gameLdsr;
        public int gameMemcDfps;
        public int gameMemcFps;
        public int gameMemcTargetFps;
        private boolean gamePassThrough;
        private boolean gameStartEventCtl;
        private boolean gameStepTempCtl;
        public boolean gameVisualEnhance;
        public int gamesdr2hdrmode;
        private boolean isAnalog;
        public int isFullScreen;
        public int ldsr;
        public int memc_scene;
        public int nvt_aisr;
        public String reason;
        public int resolution;
        public int savePowerMode;
        public boolean save_power_mode;
        public int sdr2hdr;
        public int sharpness;
        public int sr_gain;
        public int sr_mode;
        private boolean support144Mode;
        private boolean videoHasDanmaku;
        public int videoLdsr;
        public int videoMemc;
        private int videoMemcMaxTemp;
        private int videoMemcMinTemp;
        private int visualMode;
        public int vivo_aisr;
        public VisdisplaySetting.WhiteBalanceInfo whiteBalanceInfo;

        public UsecaseState(boolean save_power_mode, int category, int videoMemc, int resolution, int vivo_aisr, int nvt_aisr, int ldsr, int sharpness, int gameMemcFps, int gameLdsr, int gameMemcTargetFps, int gameAccquireFps, int gameClientPid, int gameFpsFlags, int gameFpsFlag1, int gameFpsFlag2, int gameMemcDfps, boolean gameVisualEnhance, int gamesdr2hdrmode, VisdisplaySetting.ColorInfo colorInfo, int colorHue, int sr_mode, int sr_gain, VisdisplaySetting.WhiteBalanceInfo whiteBalanceInfo, int isFullScreen, int videoLdsr, boolean videoHasDanmaku, int videoMemcMaxTemp, String reason, int visualMode, boolean gamePassThrough, boolean gameStepTempCtl, boolean gameStartEventCtl) {
            this.save_power_mode = false;
            this.category = -1;
            this.videoMemc = 0;
            this.memc_scene = 0;
            this.resolution = 0;
            this.vivo_aisr = 0;
            this.nvt_aisr = 0;
            this.ldsr = 0;
            this.sharpness = 0;
            this.sdr2hdr = 0;
            this.colormode_cmd = "";
            this.savePowerMode = 3;
            this.enableLightPlus = 0;
            this.gameMemcFps = 0;
            this.gameLdsr = 0;
            this.gameMemcTargetFps = 0;
            this.gameAccquireFps = 0;
            this.gameClientPid = 0;
            this.gameFpsFlags = 0;
            this.gameFpsFlag1 = 0;
            this.gameFpsFlag2 = 0;
            this.gameMemcDfps = 0;
            this.gameVisualEnhance = false;
            this.gamesdr2hdrmode = VisdisplaySetting.EN_SDR2HDR_OFF;
            this.colorInfo = new VisdisplaySetting.ColorInfo(0, 128, 512, 512, 128, 512);
            this.colorHue = 128;
            this.sr_mode = VisdisplaySetting.EN_SR_OFF;
            this.sr_gain = 128;
            this.whiteBalanceInfo = new VisdisplaySetting.WhiteBalanceInfo(0, 512, 512, 512, 512, 512, 0, 0);
            this.isFullScreen = 0;
            this.videoLdsr = 0;
            this.videoHasDanmaku = true;
            this.videoMemcMaxTemp = NovaUsecaseControllerV3.this.TEMPERATURE_MAX;
            this.videoMemcMinTemp = 38;
            this.reason = "";
            this.isAnalog = false;
            this.support144Mode = true;
            this.visualMode = 0;
            this.gamePassThrough = false;
            this.gameStepTempCtl = false;
            this.gameStartEventCtl = false;
            this.save_power_mode = save_power_mode;
            this.videoMemc = videoMemc;
            this.resolution = NovaUsecaseControllerV3.this.selectPanelResolutionId();
            this.vivo_aisr = vivo_aisr;
            this.nvt_aisr = nvt_aisr;
            this.ldsr = ldsr;
            this.sharpness = sharpness;
            this.gameMemcFps = gameMemcFps;
            this.gameLdsr = gameLdsr;
            this.gameMemcTargetFps = gameMemcTargetFps;
            this.gameAccquireFps = gameAccquireFps;
            this.gameClientPid = gameClientPid;
            this.gameFpsFlags = gameFpsFlags;
            this.gameFpsFlag1 = gameFpsFlag1;
            this.gameFpsFlag2 = gameFpsFlag2;
            this.gameMemcDfps = gameMemcDfps;
            this.gameVisualEnhance = gameVisualEnhance;
            this.gamesdr2hdrmode = gamesdr2hdrmode;
            this.colorInfo = colorInfo;
            this.colorHue = colorHue;
            this.sr_mode = sr_mode;
            this.sr_gain = sr_gain;
            this.whiteBalanceInfo = whiteBalanceInfo;
            this.isFullScreen = isFullScreen;
            this.videoLdsr = videoLdsr;
            this.videoHasDanmaku = videoHasDanmaku;
            this.videoMemcMaxTemp = videoMemcMaxTemp;
            this.reason = reason;
            this.visualMode = visualMode;
            this.gamePassThrough = gamePassThrough;
            this.gameStepTempCtl = gameStepTempCtl;
            this.gameStartEventCtl = gameStartEventCtl;
            if (gameMemcFps != 0) {
                this.category = 1;
                return;
            }
            if (gameVisualEnhance || gameLdsr != 0) {
                this.category = 1;
            } else if (videoMemc != 0 || videoLdsr != 0) {
                this.category = 0;
            } else {
                this.category = -1;
            }
        }

        public UsecaseState() {
            this.save_power_mode = false;
            this.category = -1;
            this.videoMemc = 0;
            this.memc_scene = 0;
            this.resolution = 0;
            this.vivo_aisr = 0;
            this.nvt_aisr = 0;
            this.ldsr = 0;
            this.sharpness = 0;
            this.sdr2hdr = 0;
            this.colormode_cmd = "";
            this.savePowerMode = 3;
            this.enableLightPlus = 0;
            this.gameMemcFps = 0;
            this.gameLdsr = 0;
            this.gameMemcTargetFps = 0;
            this.gameAccquireFps = 0;
            this.gameClientPid = 0;
            this.gameFpsFlags = 0;
            this.gameFpsFlag1 = 0;
            this.gameFpsFlag2 = 0;
            this.gameMemcDfps = 0;
            this.gameVisualEnhance = false;
            this.gamesdr2hdrmode = VisdisplaySetting.EN_SDR2HDR_OFF;
            this.colorInfo = new VisdisplaySetting.ColorInfo(0, 128, 512, 512, 128, 512);
            this.colorHue = 128;
            this.sr_mode = VisdisplaySetting.EN_SR_OFF;
            this.sr_gain = 128;
            this.whiteBalanceInfo = new VisdisplaySetting.WhiteBalanceInfo(0, 512, 512, 512, 512, 512, 0, 0);
            this.isFullScreen = 0;
            this.videoLdsr = 0;
            this.videoHasDanmaku = true;
            this.videoMemcMaxTemp = NovaUsecaseControllerV3.this.TEMPERATURE_MAX;
            this.videoMemcMinTemp = 38;
            this.reason = "";
            this.isAnalog = false;
            this.support144Mode = true;
            this.visualMode = 0;
            this.gamePassThrough = false;
            this.gameStepTempCtl = false;
            this.gameStartEventCtl = false;
            this.isAnalog = true;
        }

        public void commitVisualValue() {
            VSlog.e(NovaUsecaseControllerV3.TAG, "commit setColor value. " + NovaUsecaseControllerV3.this.mVisdisplaySetting.setColor(this.colorInfo) + "  colorInfo = " + this.colorInfo);
            VSlog.e(NovaUsecaseControllerV3.TAG, "commit setColorHue value. " + NovaUsecaseControllerV3.this.mVisdisplaySetting.setColorHue(this.colorHue) + " colorHue = " + this.colorHue);
            VSlog.e(NovaUsecaseControllerV3.TAG, "commit setSR value. " + NovaUsecaseControllerV3.this.mVisdisplaySetting.setSR(this.sr_mode) + " sr_mode = " + this.sr_mode);
            VSlog.e(NovaUsecaseControllerV3.TAG, "commit setWhiteBalance value. " + NovaUsecaseControllerV3.this.mVisdisplaySetting.setWhiteBalance(this.whiteBalanceInfo) + " whiteBalanceInfo = " + this.whiteBalanceInfo);
            if (this.visualMode == 1) {
                NovaUsecaseControllerV3.this.updateNovaBrightness(2.0f);
            }
        }

        public void commitDefaultVisualValue() {
            VSlog.e(NovaUsecaseControllerV3.TAG, "commit setColor value. " + NovaUsecaseControllerV3.this.mVisdisplaySetting.setColor(new VisdisplaySetting.ColorInfo(0, 128, 512, 512, 128, 512)));
            VSlog.e(NovaUsecaseControllerV3.TAG, "commit setColorHue value. " + NovaUsecaseControllerV3.this.mVisdisplaySetting.setColorHue(128));
            VSlog.e(NovaUsecaseControllerV3.TAG, "commit setSR value. " + NovaUsecaseControllerV3.this.mVisdisplaySetting.setSR(VisdisplaySetting.EN_SR_OFF));
            VSlog.e(NovaUsecaseControllerV3.TAG, "commit setWhiteBalance value. " + NovaUsecaseControllerV3.this.mVisdisplaySetting.setWhiteBalance(new VisdisplaySetting.WhiteBalanceInfo(0, 512, 512, 512, 512, 512, 0, 0)));
        }

        public String toString() {
            return "UsecaseState{category=" + this.category + ", save_power_mode=" + this.save_power_mode + ", videoMemc=" + this.videoMemc + ", resolution=" + this.resolution + ", vivo_aisr=" + this.vivo_aisr + ", nvt_aisr=" + this.nvt_aisr + ", ldsr=" + this.ldsr + ", sharpness=" + this.sharpness + ", gameMemcFps=" + this.gameMemcFps + ", gameLdsr=" + this.gameLdsr + ", gameMemcTargetFps=" + this.gameMemcTargetFps + ", gameClientPid=" + this.gameClientPid + ", gameFpsFlags=" + this.gameFpsFlags + ", gameFpsFlag1=" + this.gameFpsFlag1 + ", gameFpsFlag2=" + this.gameFpsFlag2 + ", gameMemcDfps=" + this.gameMemcDfps + ", gamePassThrough=" + this.gamePassThrough + ", gameStepTempCtl=" + this.gameStepTempCtl + ", gameStartEventCtl=" + this.gameStartEventCtl + ", gameVisualEnhance=" + this.gameVisualEnhance + ", gamesdr2hdrmode=" + this.gamesdr2hdrmode + ", colorInfo=" + this.colorInfo + ", colorHue=" + this.colorHue + ", sr_mode=" + this.sr_mode + ", sr_gain=" + this.sr_gain + ", whiteBalanceInfo=" + this.whiteBalanceInfo + ", isFullScreen=" + this.isFullScreen + ", videoLdsr=" + this.videoLdsr + ", videoHasDanmaku=" + this.videoHasDanmaku + ", videoMemcMaxTemp=" + this.videoMemcMaxTemp + ", isAnalog=" + this.isAnalog + ", reason='" + this.reason + "'}";
        }

        public String generateCommand() {
            return generateCommand(NovaUsecaseControllerV3.this.mGlobalFps);
        }

        public String generateCommand(int targetFps) {
            if (this.isAnalog) {
                return generateBypass();
            }
            this.resolution = NovaUsecaseControllerV3.this.selectPanelResolutionId();
            if (this.resolution == -1) {
                VSlog.e(NovaUsecaseControllerV3.TAG, "No suitable resolution!");
                return generateBypass();
            }
            this.support144Mode = true;
            if (NovaUsecaseControllerV3.this.mScreenWidth == 1440 && this.videoMemc == 0 && this.gameMemcFps == 0 && (NovaUsecaseControllerV3.this.mIcVersion.contains(LcmProperty.NOVA_VER_335) || NovaUsecaseControllerV3.this.mIcVersion.contains("iQOO0301"))) {
                this.support144Mode = false;
                if (targetFps == 144) {
                    VSlog.e(NovaUsecaseControllerV3.TAG, "Not support 144fps！");
                    targetFps = 120;
                }
            }
            String sdr2hdr_cmd = "";
            String passModeStr = "";
            this.colormode_cmd = "";
            String gameMemcType = "memc" + targetFps;
            switch (this.category) {
                case 0:
                    if (this.videoLdsr != 0 && this.isFullScreen != 0) {
                        this.ldsr = this.videoLdsr;
                    }
                    if (this.videoMemc != 0 && !this.videoHasDanmaku) {
                        gameMemcType = NovaUsecaseControllerV3.MEMC_SCENE_30_120;
                        if (NovaUsecaseControllerV3.sMemcSceneArray.containsKey(NovaUsecaseControllerV3.MEMC_SCENE_30_120)) {
                            this.memc_scene = NovaUsecaseControllerV3.sMemcSceneArray.get(NovaUsecaseControllerV3.MEMC_SCENE_30_120).intValue();
                            break;
                        }
                    } else if (this.ldsr != 0 && NovaUsecaseControllerV3.sMemcSceneArray.containsKey(gameMemcType)) {
                        this.memc_scene = NovaUsecaseControllerV3.sMemcSceneArray.get(gameMemcType).intValue();
                        break;
                    }
                    break;
                case 1:
                    this.memc_scene = 0;
                    if (this.gameMemcFps != 0) {
                        gameMemcType = "memc" + this.gameMemcFps + "-" + this.gameMemcTargetFps;
                        if (this.gameMemcTargetFps != this.gameAccquireFps) {
                            gameMemcType = gameMemcType + "-" + this.gameAccquireFps;
                        }
                    }
                    if (NovaUsecaseControllerV3.sMemcSceneArray.containsKey(gameMemcType)) {
                        this.memc_scene = NovaUsecaseControllerV3.sMemcSceneArray.get(gameMemcType).intValue();
                    }
                    this.ldsr = this.gameLdsr;
                    if (this.gameLdsr == 0 && this.videoLdsr != 0) {
                        this.ldsr = this.videoLdsr;
                    }
                    if (this.gameMemcFps != 0 || this.gameLdsr != 0) {
                        this.sharpness = 1;
                    }
                    if (gameMemcType.equals(NovaUsecaseControllerV3.MEMC_SCENE_36_72_144) || gameMemcType.equals(NovaUsecaseControllerV3.MEMC_SCENE_30_60_120)) {
                        this.savePowerMode = 0;
                    }
                    if (LcmFeature.mSupportNovaMemcPassthrough && this.gameMemcFps != 0 && this.gamePassThrough && this.memc_scene != 0 && NovaUsecaseControllerV3.this.isPtTargetResolution(this.resolution) && NovaUsecaseControllerV3.this.mDefaultPhysicalDisplay != null) {
                        int PassModeConfigBits = NovaUsecaseControllerV3.this.mDefaultPhysicalDisplay.getFixedRefreshRateConfigBits(this.gameAccquireFps, 5);
                        DisplayConfig PassModeConfig = NovaUsecaseControllerV3.this.mDefaultPhysicalDisplay.getDisplayConfig(DisplayConfig.toResolution(NovaUsecaseControllerV3.this.ptOriginalWidth, NovaUsecaseControllerV3.this.ptOriginalHeight), this.gameAccquireFps, PassModeConfigBits);
                        int currentActiveConfigId = NovaUsecaseControllerV3.this.mDefaultPhysicalDisplay.getActiveConfigId();
                        VSlog.d(NovaUsecaseControllerV3.TAG, "PassModeConfig.id = " + PassModeConfig.id + " currentActiveConfigId " + currentActiveConfigId + " PassModeConfigBits = " + PassModeConfigBits);
                        NovaUsecaseControllerV3.this.mLastActiveConfigId = currentActiveConfigId;
                        passModeStr = ",PassThrough:2,PassMode:" + PassModeConfig.id;
                    }
                    if (LcmFeature.mSupportMemcRefreshRate) {
                        this.savePowerMode = 0;
                        break;
                    }
                    break;
            }
            VSlog.d(NovaUsecaseControllerV3.TAG, "generateCommand gameMemcType = " + gameMemcType);
            if (this.gamesdr2hdrmode != 61072) {
                sdr2hdr_cmd = ",setSDR2HDR:" + this.gamesdr2hdrmode;
                this.sdr2hdr = 1;
            } else {
                this.sdr2hdr = 0;
            }
            if (this.gameVisualEnhance) {
                this.colormode_cmd = ",Color:1";
            }
            int MEMCGameType = 0;
            if (NovaUsecaseControllerV3.this.mCurrentResumedActivityName != null && NovaUsecaseControllerV3.this.mCurrentResumedActivityName.contains("com.miHoYo.hkrpg")) {
                MEMCGameType = 1;
            } else if (NovaUsecaseControllerV3.this.mCurrentResumedActivityName != null && (NovaUsecaseControllerV3.this.mCurrentResumedActivityName.contains("com.miHoYo.Yuanshen") || NovaUsecaseControllerV3.this.mCurrentResumedActivityName.contains("com.miHoYo.GenshinImpact") || NovaUsecaseControllerV3.this.mCurrentResumedActivityName.contains("com.miHoYo.yuanshencb"))) {
                MEMCGameType = 2;
            }
            if (this.visualMode == 1) {
                this.enableLightPlus = 1;
                this.colormode_cmd = ",Color:1";
            } else if (this.gameVisualEnhance) {
                this.colormode_cmd = ",Color:1";
            }
            String result = "Category:" + this.category + ",DispRes:" + this.resolution + ",MEMC:" + this.memc_scene + ",vivo-AISR:" + this.vivo_aisr + ",NVT-AISR:" + this.nvt_aisr + ",LDSR:" + this.ldsr + ",Sharpness:" + this.sharpness + ",SDR2HDR:" + this.sdr2hdr + sdr2hdr_cmd + this.colormode_cmd + ",PowerSavingMode:" + this.savePowerMode + ",MEMCGameType:" + MEMCGameType + ",EnableLightPlus:" + this.enableLightPlus + passModeStr;
            VSlog.d(NovaUsecaseControllerV3.TAG, "generateUcCommand prama = (" + result + "),mLastCommand = (" + NovaUsecaseControllerV3.this.mCurrentCommand + "),fps = " + targetFps + ", dispres = " + this.resolution + ", videoMemc = " + this.videoMemc + ",gameMemcFps = " + this.gameMemcFps);
            if (this.memc_scene == 0 && this.vivo_aisr == 0 && this.nvt_aisr == 0 && this.ldsr == 0 && this.sharpness == 0 && this.sdr2hdr == 0) {
                return generateBypass();
            }
            return result;
        }

        public int diff(UsecaseState state) {
            int change = 0;
            if (state == null) {
                return 1;
            }
            if (state.category != this.category) {
                change = 0 | 1;
            }
            if (state.resolution != this.resolution) {
                change |= 2;
            }
            if (state.memc_scene != this.memc_scene) {
                if (state.memc_scene <= 5 && this.memc_scene <= 5) {
                    change |= 8;
                } else {
                    change |= 4;
                }
            }
            if (state.sharpness != this.sharpness) {
                change |= 32;
            }
            if (state.sdr2hdr != this.sdr2hdr) {
                change |= 64;
            }
            if (state.gamesdr2hdrmode != this.gamesdr2hdrmode) {
                change |= 512;
            }
            if (state.ldsr != this.ldsr) {
                change |= 16;
            }
            if (!state.colormode_cmd.equals(this.colormode_cmd)) {
                change |= 128;
            }
            if (state.enableLightPlus != this.enableLightPlus) {
                return change | 256;
            }
            return change;
        }

        public String generateBypass() {
            String passModeStr = "";
            if (NovaUsecaseControllerV3.this.mCurrentCommand != null && NovaUsecaseControllerV3.this.mCurrentCommand.contains("PassThrough:2")) {
                passModeStr = ",PassThrough:0,PassMode:" + NovaUsecaseControllerV3.this.mLastActiveConfigId;
            }
            return "Category:0,DispRes:0,MEMC:0,vivo-AISR:0,NVT-AISR:0,LDSR:0,Sharpness:0,SDR2HDR:0,PowerSavingMode:0,MEMCGameType:0,EnableLightPlus:0" + passModeStr;
        }

        public class UsecaseStateBuilder {
            private int videoMemcMaxTemp;
            private boolean save_power_mode = false;
            private int category = 0;
            private int resolution = 0;
            private int vivo_aisr = 0;
            private int nvt_aisr = 0;
            private int sharpness = 0;
            private boolean enableVideo = false;
            private int gameMemcFps = 0;
            private int gameLdsr = 0;
            private int gameMemcTargetFps = 0;
            private int gameAccquireFps = 0;
            private int gameClientPid = 0;
            private int gameFpsFlags = 0;
            private int gameFpsFlag1 = 0;
            private int gameFpsFlag2 = 0;
            private int gameMemcDfps = 0;
            private boolean gameVisualEnhance = false;
            private int gamesdr2hdrmode = VisdisplaySetting.EN_SDR2HDR_OFF;
            private VisdisplaySetting.ColorInfo colorInfo = new VisdisplaySetting.ColorInfo(0, 128, 512, 512, 128, 512);
            private int colorHue = 128;
            private int sr_mode = VisdisplaySetting.EN_SR_OFF;
            private int sr_gain = 128;
            private VisdisplaySetting.WhiteBalanceInfo whiteBalanceInfo = new VisdisplaySetting.WhiteBalanceInfo(0, 512, 512, 512, 512, 512, 0, 0);
            private int videoFullScreen = 0;
            private int videoMemc = 0;
            private int videoLdsr = 0;
            private boolean videoHasDanmaku = true;
            private int videoMemcMinTemp = 38;
            private String reason = "";
            private int visualMode = 0;
            private boolean gamePassThrough = false;
            private boolean gameStepTempCtl = false;
            private boolean gameStartEventCtl = false;

            public int getVisualMode() {
                return this.visualMode;
            }

            public UsecaseStateBuilder setVisualMode(int visualMode) {
                this.visualMode = visualMode;
                return this;
            }

            public int getVideoFullScreen() {
                return this.videoFullScreen;
            }

            public boolean isEnableVideo() {
                return this.enableVideo;
            }

            public UsecaseStateBuilder setEnableVideo(boolean enableVideo) {
                this.enableVideo = enableVideo;
                return this;
            }

            public UsecaseStateBuilder setSave_power_mode(boolean save_power_mode) {
                this.save_power_mode = save_power_mode;
                return this;
            }

            public UsecaseStateBuilder setVideoHasDanmaku(boolean videoHasDanmaku) {
                this.videoHasDanmaku = videoHasDanmaku;
                return this;
            }

            public UsecaseStateBuilder setGameClientPid(int gameClientPid) {
                this.gameClientPid = gameClientPid;
                return this;
            }

            public UsecaseStateBuilder setVideoMemcMaxTemp(int videoMemcMaxTemp) {
                this.videoMemcMaxTemp = videoMemcMaxTemp;
                return this;
            }

            public UsecaseStateBuilder setVideoMemcMinTemp(int videoMemcMinTemp) {
                this.videoMemcMinTemp = videoMemcMinTemp;
                return this;
            }

            public UsecaseStateBuilder setGameFpsFlags(int gameFpsFlags) {
                this.gameFpsFlags = gameFpsFlags;
                return this;
            }

            public UsecaseStateBuilder setGameFpsFlag1(int gameFpsFlag1) {
                this.gameFpsFlag1 = gameFpsFlag1;
                return this;
            }

            public UsecaseStateBuilder setGameFpsFlag2(int gameFpsFlag2) {
                this.gameFpsFlag2 = gameFpsFlag2;
                return this;
            }

            public UsecaseStateBuilder setReason(String reason) {
                this.reason = reason;
                return this;
            }

            public UsecaseStateBuilder setCategory(int category) {
                this.category = category;
                return this;
            }

            public UsecaseStateBuilder setVideoMemc(int videoMemc) {
                this.videoMemc = videoMemc;
                return this;
            }

            public UsecaseStateBuilder setResolution(int resolution) {
                this.resolution = resolution;
                return this;
            }

            public UsecaseStateBuilder setGameMemcDfps(int gameMemcDfps) {
                this.gameMemcDfps = gameMemcDfps;
                return this;
            }

            public UsecaseStateBuilder setVivo_aisr(int vivo_aisr) {
                this.vivo_aisr = vivo_aisr;
                return this;
            }

            public UsecaseStateBuilder setNvt_aisr(int nvt_aisr) {
                this.nvt_aisr = nvt_aisr;
                return this;
            }

            public UsecaseStateBuilder setVideoLdsr(int videoLdsr) {
                this.videoLdsr = videoLdsr;
                return this;
            }

            public UsecaseStateBuilder setSharpness(int sharpness) {
                this.sharpness = sharpness;
                return this;
            }

            public UsecaseStateBuilder setGameMemcFps(int gameMemcFps) {
                this.gameMemcFps = gameMemcFps;
                return this;
            }

            public UsecaseStateBuilder setGameLdsr(int gameLdsr) {
                this.gameLdsr = gameLdsr;
                return this;
            }

            public UsecaseStateBuilder setGameMemcTargetFps(int gameMemcTargetFps) {
                this.gameMemcTargetFps = gameMemcTargetFps;
                return this;
            }

            public UsecaseStateBuilder setGameVisualEnhance(boolean gameVisualEnhance) {
                this.gameVisualEnhance = gameVisualEnhance;
                return this;
            }

            public UsecaseStateBuilder setGamesdr2hdrmode(int gamesdr2hdrmode) {
                this.gamesdr2hdrmode = gamesdr2hdrmode;
                return this;
            }

            public UsecaseStateBuilder setColorInfo(VisdisplaySetting.ColorInfo colorInfo) {
                this.colorInfo = colorInfo;
                return this;
            }

            public UsecaseStateBuilder setColorHue(int colorHue) {
                this.colorHue = colorHue;
                return this;
            }

            public UsecaseStateBuilder setSr_mode(int sr_mode) {
                this.sr_mode = sr_mode;
                return this;
            }

            public UsecaseStateBuilder setSr_gain(int sr_gain) {
                this.sr_gain = sr_gain;
                return this;
            }

            public UsecaseStateBuilder setWhiteBalanceInfo(VisdisplaySetting.WhiteBalanceInfo whiteBalanceInfo) {
                this.whiteBalanceInfo = whiteBalanceInfo;
                return this;
            }

            public UsecaseStateBuilder setVideoFullScreen(int videoFullScreen) {
                this.videoFullScreen = videoFullScreen;
                return this;
            }

            public UsecaseStateBuilder setGameAccquireFps(int gameAccquireFps) {
                this.gameAccquireFps = gameAccquireFps;
                return this;
            }

            public UsecaseStateBuilder setGamePassThrough(boolean gamePassThrough) {
                this.gamePassThrough = gamePassThrough;
                return this;
            }

            public UsecaseStateBuilder setGameStepTempCtl(boolean gameStepTempCtl) {
                this.gameStepTempCtl = gameStepTempCtl;
                return this;
            }

            public UsecaseStateBuilder setGameStartEventCtl(boolean gameStartEventCtl) {
                this.gameStartEventCtl = gameStartEventCtl;
                return this;
            }

            public int getGameAccquireFps() {
                return this.gameAccquireFps;
            }

            public int getGameMemcFps() {
                return this.gameMemcFps;
            }

            public int getGameMemcTargetFps() {
                return this.gameMemcTargetFps;
            }

            public int getGamesdr2hdrmode() {
                return this.gamesdr2hdrmode;
            }

            public boolean getGamePassThrough() {
                return this.gamePassThrough;
            }

            public boolean getGameStepTempCtl() {
                return this.gameStepTempCtl;
            }

            public boolean getGameStartEventCtl() {
                return this.gameStartEventCtl;
            }

            public boolean isGameVisualEnhanceEnable() {
                return this.gameVisualEnhance;
            }

            public UsecaseStateBuilder() {
                this.videoMemcMaxTemp = NovaUsecaseControllerV3.this.TEMPERATURE_MAX;
            }

            public UsecaseState build() {
                return NovaUsecaseControllerV3.this.new UsecaseState(this.save_power_mode, this.category, this.videoMemc, this.resolution, this.vivo_aisr, this.nvt_aisr, this.videoLdsr, this.sharpness, this.gameMemcFps, this.gameLdsr, this.gameMemcTargetFps, this.gameAccquireFps, this.gameClientPid, this.gameFpsFlags, this.gameFpsFlag1, this.gameFpsFlag2, this.gameMemcDfps, this.gameVisualEnhance, this.gamesdr2hdrmode, this.colorInfo, this.colorHue, this.sr_mode, this.sr_gain, this.whiteBalanceInfo, this.videoFullScreen, this.videoLdsr, this.videoHasDanmaku, this.videoMemcMaxTemp, this.reason, this.visualMode, this.gamePassThrough, this.gameStepTempCtl, this.gameStartEventCtl);
            }

            public UsecaseState buildAnalog() {
                return NovaUsecaseControllerV3.this.new UsecaseState();
            }
        }
    }

    private void updateGameMemcFtStatus(int FtFlags) {
        if ((FtFlags & 1) != 0) {
            this.mUsecaseStateBuilder.setGamePassThrough(true);
        } else {
            this.mUsecaseStateBuilder.setGamePassThrough(false);
        }
        if ((FtFlags & 2) != 0) {
            this.mUsecaseStateBuilder.setGameStepTempCtl(true);
        } else {
            this.mUsecaseStateBuilder.setGameStepTempCtl(false);
        }
        if ((FtFlags & 4) != 0) {
            this.mUsecaseStateBuilder.setGameStartEventCtl(true);
        } else {
            this.mUsecaseStateBuilder.setGameStartEventCtl(false);
        }
        VSlog.d(TAG, "updateGameMemcFtStatus gamePassThrough = " + this.mUsecaseStateBuilder.getGamePassThrough() + ", gameStepTempCtl = " + this.mUsecaseStateBuilder.getGameStepTempCtl() + ", gameStepTempCtl = " + this.mUsecaseStateBuilder.getGameStartEventCtl());
    }

    public void updateTouchTimeoutFlags(boolean status) {
        this.mAllowStepTempCtl = status;
    }

    public int getDisplayEnhanceStepAllow() {
        if (this.mAllowStepTempCtl) {
            return 0;
        }
        return -1;
    }

    public void notifyNovaMotionEvent(MotionEvent event) {
        if (!this.mUsecaseStateBuilder.getGameStartEventCtl()) {
        }
        int action = event.getActionMasked();
        switch (action) {
            case 0:
                if (this.mHandler.hasMessages(126)) {
                    this.mHandler.removeMessages(126);
                }
                updateTouchTimeoutFlags(false);
                break;
            case 1:
            case 3:
                Message msg = this.mHandler.obtainMessage();
                msg.what = 126;
                removeMessage(126);
                this.mHandler.sendMessageDelayed(msg, VivoNetEvolve.RETRY_INTERVAL_UNIT);
                break;
        }
    }

    public void goToSleepInternal() {
        Message msg = this.mHandler.obtainMessage();
        if (LcmFeature.mSupportNovaMemcPassthrough) {
            this.mGotoSleep = true;
            VSlog.d(TAG, "set mGotoSleep true ");
            if (this.mUsecaseLatch != null && this.mUsecaseLatch.getCount() > 0) {
                this.mUsecaseLatch.countDown();
            }
            removeMessage(111);
        }
        msg.what = 123;
        removeMessage(123);
        this.mHandler.sendMessageAtTime(msg, SystemClock.uptimeMillis());
    }

    public void setPowerModeForStateInternal(int mode) {
        if (mode == 0 && LcmFeature.mSupportNovaMemcPassthrough) {
            Message msg = this.mHandler.obtainMessage();
            msg.what = 125;
            removeMessage(125);
            removeMessage(111);
            this.mHandler.sendMessageDelayed(msg, 0L);
            if (!isAnalogBypass()) {
                int getUsecaseTimes = 0;
                while (true) {
                    if (getUsecaseTimes >= 13) {
                        break;
                    }
                    getUsecaseTimes++;
                    VSlog.d(TAG, "waiting for AnalogBypass to complete");
                    try {
                        Thread.sleep(80L);
                    } catch (Exception e) {
                    }
                    if (isAnalogBypass()) {
                        try {
                            Thread.sleep(50L);
                            break;
                        } catch (Exception e2) {
                        }
                    } else {
                        VSlog.e(TAG, "set AnalogBypass failed Before Power Mode OFF!");
                    }
                }
            }
            this.mGotoSleep = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateNovaBrightness(float ratio) {
        if (this.ENABLE_IC) {
            VivoNovaBrightness.getInstance().updateBrightness(ratio);
        }
    }

    public void updateLightPlus(double brightnessNit) {
        int enHdrNitsMax;
        if (!this.ENABLE_IC || this.mUsecaseStateBuilder == null || this.mUsecaseStateBuilder.getVisualMode() != 1) {
            return;
        }
        SystemProperties.getInt("debug.brightness.ratio", 2);
        int enSdrNitsCurrent = (int) brightnessNit;
        int enHdrNitsMax2 = enSdrNitsCurrent * 2;
        int realHdrNitsMax = (int) SensorConfig.maxNit();
        if (enHdrNitsMax2 <= realHdrNitsMax) {
            enHdrNitsMax = enHdrNitsMax2;
        } else {
            enHdrNitsMax = realHdrNitsMax;
        }
        int enSdr2HdrThreshold = (int) (enSdrNitsCurrent * 0.4d);
        int enHdrThreshold = enHdrNitsMax;
        VSlog.d(TAG, "updateLightPlus brightnessNit   = " + brightnessNit + " enSdrNitsCurrent = " + enSdrNitsCurrent + " realHdrNitsMax " + realHdrNitsMax + " enHdrNitsMax = " + enHdrNitsMax + "  enSdr2HdrThreshold = " + enSdr2HdrThreshold + " enHdrThreshold = " + enHdrThreshold);
        if (SystemProperties.getInt("debug.lightplus.enable", 1) == 1) {
            this.mVisdisplaySetting.setLightPlus(2, enSdrNitsCurrent, enHdrNitsMax, enSdr2HdrThreshold, enHdrThreshold);
        }
    }

    private void registerNovaBrightnessNitCallback() {
        VivoNovaBrightness.getInstance().registerNovaBrightnessNitCallback(this.mNovaBrightnessNitCallback);
    }
}
