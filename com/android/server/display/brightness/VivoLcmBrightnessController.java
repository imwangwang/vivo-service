package com.android.server.display.brightness;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.IRemoteCallback;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import android.util.MathUtils;
import android.view.Display;
import android.view.SurfaceControlHdrLayerInfoListener;
import com.android.internal.display.BrightnessSynchronizer;
import com.android.server.display.DisplayControl;
import com.android.server.display.DisplayPowerController;
import com.android.server.display.DisplayPowerState;
import com.android.server.display.brightness.VivoNovaBrightness;
import com.android.server.display.brightness.sre.VivoLcmSre;
import com.android.server.display.color.AppBlurControl;
import com.android.server.display.color.AppHdrController;
import com.android.server.display.common.VivoLtmController;
import com.android.server.display.common.callback.IBrightnessPercentCallback;
import com.android.server.display.common.callback.ILcmBrightnessCallback;
import com.android.server.display.common.callback.IVivoDisplayEventCallback;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.VivoDisplayEvent;
import com.android.server.display.common.utils.VivoLcmThread;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.location.vcode.TaskRGC;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.services.rms.display.GlobalConfigs;
import com.vivo.services.rms.display.PhysicalDisplay;
import com.vivo.services.rms.display.PhysicalDisplayManager;
import com.vivo.services.rms.display.RefreshRateAdjuster;
import com.vivo.services.rms.display.SceneManager;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoLcmBrightnessController implements PackageActivityListener, IVivoDisplayEventCallback {
    private static final String ACTION_GESTURE_END = "com.vivo.upslide.intent.action.GESTURE_END";
    private static final String ACTION_GESTURE_START = "com.vivo.upslide.intent.action.GESTURE_START";
    public static final int BRIGHTNESS_SOURCE_ENGINEERING_MODE = 2;
    public static final int BRIGHTNESS_SOURCE_FINGERPRINT = 3;
    public static final int BRIGHTNESS_SOURCE_NORMAL = 0;
    public static final int BRIGHTNESS_SOURCE_XDR = 1;
    private static final float DEFAULT_MAX_DESIRED_HDR_SDR_RATIO = 1.0f;
    private static final float DEFAULT_MAX_DESIRED_SDR_BRIGHTNESS_RATIO = 2.0f;
    private static final int EXIT_HDR_MIN_STEP = 5;
    private static final String KEY_USER_SETTING_RESOLUTION = "vivo_screen_resolution";
    public static final int LCM_STATE_DOLBY = 16;
    public static final int LCM_STATE_HDR_VIDEO = 1;
    public static final int LCM_STATE_NORMAL = 0;
    public static final int LCM_STATE_SDR_VIDEO = 64;
    public static final int LCM_STATE_SRE = 8;
    public static final int LCM_STATE_ULTRA_HDR = 32;
    public static final int LCM_STATE_XDR_PHOTO = 4;
    public static final int LCM_STATE_XDR_VIDEO = 2;
    private static final String MAIN_HBM_MAX_BRIGHTNESS_NIT = "main_hbm_max_brightness_nit";
    private static final String MAIN_NORMAL_MAX_BRIGHTNESS_NIT = "main_normal_max_brightness_nit";
    private static final int MSG_ACQUIRE_FIX_FPS = 1;
    private static final int MSG_CHECK_HDR_STATUS_AFTER_SCREENSHOT = 7;
    private static final int MSG_CLEAR_LOCKED_BRIGHTNESS = 5;
    private static final int MSG_RELEASE_FIX_FPS = 2;
    private static final int MSG_REQUEST_UPDATE_LCM_BRIGHTNESS = 3;
    private static final int MSG_UPDATE_HDR_LTM = 4;
    private static final int MSG_UPDATE_PEAK = 6;
    private static final int PEAK_DIMMING_TIME = 1000;
    private static final float REGION_PERCENT = 0.99f;
    public static final int SCENE_CAMERA_ACTIVITY = 4194304;
    public static final int SCENE_CAMERA_TO_XDR = 262144;
    public static final int SCENE_CAMERA_VIEW_ACTIVITY = 8388608;
    public static final int SCENE_CAPTRUE_SCREEN = 16777216;
    public static final int SCENE_GESTURE_END = 536870912;
    public static final int SCENE_GESTURE_START = 268435456;
    public static final int SCENE_HOME_KEY = Integer.MIN_VALUE;
    public static final int SCENE_LAUNCHER2 = 33554432;
    public static final int SCENE_MENU_KEY = 1073741824;
    public static final int SCENE_NOANIMATION_TO_XDR = 524288;
    public static final int SCENE_SDR_SLIDE_TO_XDR = 65536;
    public static final int SCENE_SNAPSHOT_WINDOW = 2097152;
    public static final int SCENE_THUMBNAIL_TO_XDR = 32768;
    public static final int SCENE_WALLPAPER_BBQ = 67108864;
    public static final int SCENE_XDR_SLIDE_TO_SDR = 131072;
    private static final String SECONDARY_HBM_MAX_BRIGHTNESS_NIT = "secondary_hbm_max_brightness_nit";
    private static final String SECONDARY_NORMAL_MAX_BRIGHTNESS_NIT = "secondary_normal_max_brightness_nit";
    private static final String SURFACE_FLINGER = "SurfaceFlinger";
    private static final int SURFACE_FLINGER_TRANSACTION_FRAME_CALLBACK = 1006;
    private static final int SURFACE_FLINGER_TRANSACTION_SET_DESIRED_XDR_RATIO = 1005;
    private static final int SURFACE_FLINGER_TRANSACTION_SET_XDR_BINDER = 31033;
    private static final int SURFACE_FLINGER_TRANSACTION_SET_XDR_ENABLE = 1004;
    private static final int SURFACE_FLINGER_TRANSACTION_SET_XDR_STATE = 31038;
    private static final String TAG = "VivoLcmBriCtrl";
    private static final String VIVO_LTPO_SETTING = "vivo_ltpo_setting";
    private static final int XDR_BRIGHTESS_REFRESH_RATE = 120;
    public static final int XDR_STATE_ACTIVATE = 1;
    public static final int XDR_STATE_ACTIVATED = 3;
    public static final int XDR_STATE_ACTIVATING = 2;
    public static final int XDR_STATE_DEACTIVATE = 4;
    public static final int XDR_STATE_DEACTIVATED = 0;
    public static final int XDR_STATE_DEACTIVATING = 5;
    private AppBlurControl mAppBlurControl;
    private ApplicationPackageObserver mAppObserver;
    private float mBrightness;
    private final Context mContext;
    private float mCurHdrBrightness;
    private float mCurSdrBrightness;
    private int mDisplayId;
    private DisplayPowerController mDisplayPowerController;
    private IBinder mDisplayToken;
    private Handler mHandler;
    private float mHdrBrightness;
    private int mHdrHeight;
    private HdrListener mHdrListener;
    private boolean mHdrPreview;
    private int mHdrWidth;
    private boolean mLtpoEnabled;
    private int mMaxHdrHeight;
    private int mMaxHdrWidth;
    private Handler mPmsHandler;
    private DisplayPowerState mPowerState;
    private IBinder mRegisteredDisplayToken;
    private float mSdrBrightness;
    private VivoLtmController mVivoLtmController;
    private Binder mXdrBinder;
    private IBinder mXdrBinderDisplayToken;
    private static final boolean mIsFlipPhone = "flip".equals(FtDeviceInfo.getDeviceType());
    private static final boolean mIsFoldPhone = "foldable".equals(FtDeviceInfo.getDeviceType());
    private static PhysicalDisplayManager mPhysicalDisplayManager = null;
    private static boolean DEBUG = SystemProperties.getBoolean("debug.edr.brightness.ctrl", false);
    private static Map<Integer, SceneFlag> mFlagsMap = new LinkedHashMap();
    private int mRamSpeed = 0;
    private boolean mIsHdrLayerPresent = false;
    private int mWidth = 0;
    private int mHeight = 0;
    private boolean mIsExitingHdr = false;
    private boolean mIsFullXdr = false;
    private float mMaxDesiredHdrSdrRatio = 1.0f;
    private float mUltraHdrDesiredRatio = 1.0f;
    private float mMaxDesiredSdrBrightnessRatio = 1.0f;
    private int mLcmState = 0;
    private int mSceneState = 0;
    private int mXdrState = 0;
    private float mPolicyPercent = 1.0f;
    private int mSreBacklightLevel = 0;
    private float mSreBrightnessNit = 600.0f;
    private int mHbmLimitBacklightLevel = -1;
    private float mHbmLimitNit = -1.0f;
    private Object mHbmLimitLock = new Object();
    private VivoDisplayEvent.LcmConfig mCurLcmConfig = null;
    private final Object mLcmConfigLock = new Object();
    private final Object mLock = new Object();
    private final Object mModeLock = new Object();
    private Consumer<Display> mHdrSdrRatioChangedListener = null;
    private long mHandle = -1;
    private int mActiveRefreshRate = 120;
    private int mActiveConfigBits = 0;
    private int mReqConfigBits = 0;
    private ContentObserver mContentObserver = null;
    private int mCurrentUser = -2;
    private float mFingerprintCalibrationBrightness = -1.0f;
    private float mEngineeringModeBrightness = -1.0f;
    private int mHdrFlags = 0;
    private int mBrightnessSrc = 0;
    private float mHdrLightBrightnessRatio = 1.0f;
    private boolean mPeakEnabled = false;
    private final Object mPeakLock = new Object();
    private float mAdjustXdrBrightnessStart = 0.0f;
    private float mAdjustXdrBrightnessEnd = 0.0f;
    private float mHdrDesiredBrightness = 0.0f;
    HashMap<IBinder, RemoteCallbackWrapper> mCallbacks = new HashMap<>();
    private float mCurrentHdrSdrRatio = Float.NaN;
    private int mSceneChangedFlags = 0;
    private float mRegionPercent = 0.0f;
    private boolean mScreenshot = false;
    private boolean mRecordScreen = false;
    private boolean mXdrExitToCamera = false;
    private boolean mSplitModeState = false;
    private BroadcastReceiver mSystemDialogReceiver = null;
    private IntentFilter mIntentFilter = null;
    private boolean mIsRegisterSystemDialog = false;
    private ILcmBrightnessCallback mSreBrightnessCallback = new ILcmBrightnessCallback() { // from class: com.android.server.display.brightness.VivoLcmBrightnessController.1
        @Override // com.android.server.display.common.callback.ILcmBrightnessCallback
        public void onLcmBrightnessChanged(IBinder displayToken, int brightness) {
            if (displayToken == VivoLcmBrightnessController.this.mDisplayToken) {
                if (!VivoLcmBrightnessController.this.isLcmConfigFilePaserOk()) {
                    VSlog.e(VivoLcmBrightnessController.TAG, "lcm json not load!");
                    return;
                }
                if (brightness > VivoLcmBrightnessController.this.getMaxHbmBacklightLevel()) {
                    VSlog.e(VivoLcmBrightnessController.TAG, "Sre brightness " + brightness + " exceeds maximum value!");
                    return;
                }
                synchronized (VivoLcmBrightnessController.this.mLock) {
                    if (VivoLcmBrightnessController.this.mSreBacklightLevel != brightness) {
                        VivoLcmBrightnessController.this.mSreBacklightLevel = brightness;
                        float[] map = VivoLcmBrightnessController.this.getBacklightNitsMap();
                        if (map != null) {
                            VivoLcmBrightnessController.this.mSreBrightnessNit = map[brightness];
                        }
                        VSlog.i(VivoLcmBrightnessController.TAG, "SreBrightnessCallback displayToken = " + displayToken + ", displayId = " + VivoLcmBrightnessController.this.mDisplayId + ", brightness = " + brightness);
                        VivoLcmBrightnessController.this.requestUpdateLcmBrightness();
                    }
                }
            }
        }

        @Override // com.android.server.display.common.callback.ILcmBrightnessCallback
        public void onLcmPeakChanged(IBinder displayToken, boolean peakState, boolean powerOn) {
            if (displayToken == VivoLcmBrightnessController.this.mDisplayToken) {
                Message message = VivoLcmBrightnessController.this.mHandler.obtainMessage();
                message.what = 6;
                message.obj = Boolean.valueOf(peakState);
                if (!peakState && powerOn) {
                    VivoLcmBrightnessController.this.mHandler.sendMessageDelayed(message, 1000L);
                } else {
                    VivoLcmBrightnessController.this.mHandler.sendMessage(message);
                }
            }
        }

        @Override // com.android.server.display.common.callback.ILcmBrightnessCallback
        public void onHbmLimitBrightnessChanged(IBinder displayToken, int hbmLimitBrightness) {
            if (displayToken == VivoLcmBrightnessController.this.mDisplayToken) {
                if (!VivoLcmBrightnessController.this.isLcmConfigFilePaserOk()) {
                    VSlog.e(VivoLcmBrightnessController.TAG, "lcm json not load!");
                    return;
                }
                if (hbmLimitBrightness > VivoLcmBrightnessController.this.getMaxHbmBacklightLevel()) {
                    VSlog.e(VivoLcmBrightnessController.TAG, "hbm limit brightness " + hbmLimitBrightness + " exceeds maximum value!");
                    return;
                }
                synchronized (VivoLcmBrightnessController.this.mHbmLimitLock) {
                    if (VivoLcmBrightnessController.this.mHbmLimitBacklightLevel != hbmLimitBrightness) {
                        VivoLcmBrightnessController.this.mHbmLimitBacklightLevel = hbmLimitBrightness;
                        float[] map = VivoLcmBrightnessController.this.getBacklightNitsMap();
                        if (map != null && hbmLimitBrightness > 0) {
                            VivoLcmBrightnessController.this.mHbmLimitNit = map[hbmLimitBrightness];
                        } else {
                            VivoLcmBrightnessController.this.mHbmLimitNit = -1.0f;
                        }
                        VSlog.i(VivoLcmBrightnessController.TAG, "onHbmLimitBrightnessChanged displayToken = " + displayToken + ", displayId = " + VivoLcmBrightnessController.this.mDisplayId + ", hbmLimitBrightness = " + hbmLimitBrightness);
                        VivoLcmBrightnessController.this.requestUpdateLcmBrightness();
                    }
                }
            }
        }
    };
    private IBrightnessPercentCallback mPolicyBrightnessPercentCallback = new IBrightnessPercentCallback() { // from class: com.android.server.display.brightness.VivoLcmBrightnessController.2
        @Override // com.android.server.display.common.callback.IBrightnessPercentCallback
        public void onBrightnessPercentChanged(IBinder displayToken, float percent) {
            if (displayToken == VivoLcmBrightnessController.this.mDisplayToken) {
                synchronized (VivoLcmBrightnessController.this.mLock) {
                    if (!BrightnessSynchronizer.floatEquals(percent, VivoLcmBrightnessController.this.mPolicyPercent)) {
                        VivoLcmBrightnessController.this.mPolicyPercent = percent;
                        VSlog.i(VivoLcmBrightnessController.TAG, "onBrightnessPercentChanged " + VivoLcmBrightnessController.this.mPolicyPercent);
                        VivoLcmBrightnessController.this.requestUpdateLcmBrightness();
                    }
                }
            }
        }
    };
    private VivoNovaBrightness.INovaBrightnessCallback mHdrLightBrightnessCallback = new VivoNovaBrightness.INovaBrightnessCallback() { // from class: com.android.server.display.brightness.VivoLcmBrightnessController.3
        @Override // com.android.server.display.brightness.VivoNovaBrightness.INovaBrightnessCallback
        public void onHdrLightBrightnessChanged(IBinder displayToken, float brightnessRatio) {
            if (displayToken == VivoLcmBrightnessController.this.mDisplayToken) {
                synchronized (VivoLcmBrightnessController.this.mLock) {
                    if (!BrightnessSynchronizer.floatEquals(VivoLcmBrightnessController.this.mHdrLightBrightnessRatio, brightnessRatio)) {
                        VivoLcmBrightnessController.this.mHdrLightBrightnessRatio = brightnessRatio;
                        VivoLcmBrightnessController.this.requestUpdateLcmBrightness();
                    }
                }
            }
        }
    };
    private final IBinder.DeathRecipient mXdrBinderDeathRecipient = new IBinder.DeathRecipient() { // from class: com.android.server.display.brightness.VivoLcmBrightnessController.5
        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            if (VivoLcmBrightnessController.this.mXdrBinder != null) {
                VivoLcmBrightnessController.this.mXdrBinder.unlinkToDeath(this, 0);
                VivoLcmBrightnessController.this.mXdrBinder = null;
                VSlog.w(VivoLcmBrightnessController.TAG, "Xdr binder died!");
            }
        }
    };

    static {
        mFlagsMap.put(0, SceneFlag.NORMAL);
        mFlagsMap.put(1, SceneFlag.HDR_VIDEO);
        mFlagsMap.put(2, SceneFlag.XDR_VIDEO);
        mFlagsMap.put(4, SceneFlag.XDR_PHOTO);
        mFlagsMap.put(8, SceneFlag.SRE);
        mFlagsMap.put(16, SceneFlag.DOLBY);
        mFlagsMap.put(32, SceneFlag.ULTRA_HDR);
        mFlagsMap.put(64, SceneFlag.SDR_VIDEO);
        mFlagsMap.put(32768, SceneFlag.THUMBNAIL_TO_XDR);
        mFlagsMap.put(65536, SceneFlag.SDR_SLIDE_TO_XDR);
        mFlagsMap.put(131072, SceneFlag.XDR_SLIDE_TO_SDR);
        mFlagsMap.put(262144, SceneFlag.CAMERA_TO_XDR);
        mFlagsMap.put(524288, SceneFlag.NOANIMATION_TO_XDR);
        mFlagsMap.put(4194304, SceneFlag.CAMERA_ACTIVITY);
        mFlagsMap.put(8388608, SceneFlag.CAMERA_VIEW_ACTIVITY);
        mFlagsMap.put(16777216, SceneFlag.CAPTRUE_SCREEN);
        mFlagsMap.put(33554432, SceneFlag.LAUNCHER2);
        mFlagsMap.put(Integer.valueOf(SCENE_WALLPAPER_BBQ), SceneFlag.WALLPAPER_BBQ);
        mFlagsMap.put(268435456, SceneFlag.GESTURE_START);
        mFlagsMap.put(Integer.valueOf(SCENE_GESTURE_END), SceneFlag.GESTURE_END);
        mFlagsMap.put(1073741824, SceneFlag.MENU_KEY);
        mFlagsMap.put(Integer.MIN_VALUE, SceneFlag.HOME_KEY);
    }

    enum SceneFlag {
        NORMAL("NORMAL"),
        HDR_VIDEO("HDR_VIDEO"),
        XDR_VIDEO("XDR_VIDEO"),
        XDR_PHOTO("XDR_PHOTO"),
        SRE("SRE"),
        DOLBY("DOLBY"),
        ULTRA_HDR("ULTRA_HDR"),
        SDR_VIDEO("SDR_VIDEO"),
        THUMBNAIL_TO_XDR("THUMBNAIL_TO_XDR"),
        SDR_SLIDE_TO_XDR("SDR_SLIDE_TO_XDR"),
        XDR_SLIDE_TO_SDR("XDR_SLIDE_TO_SDR"),
        CAMERA_TO_XDR("CAMERA_TO_XDR"),
        NOANIMATION_TO_XDR("NOANIMATION_TO_XDR"),
        CAMERA_ACTIVITY("CAMERA_ACTIVITY"),
        CAMERA_VIEW_ACTIVITY("CAMERA_VIEW_ACTIVITY"),
        CAPTRUE_SCREEN("CAPTRUE_SCREEN"),
        LAUNCHER2("LAUNCHER2"),
        WALLPAPER_BBQ("WALLPAPER_BBQ"),
        MENU_KEY("MENU_KEY"),
        HOME_KEY("HOME_KEY"),
        GESTURE_START("GESTURE_START"),
        GESTURE_END("GESTURE_END"),
        UNKNOWN("Unknown flag value");

        private final String description;

        SceneFlag(String description) {
            this.description = description;
        }

        @Override // java.lang.Enum
        public String toString() {
            return this.description;
        }
    }

    public VivoLcmBrightnessController(DisplayPowerController displaypowercontroller, Context context, Handler handler, IBinder displayToken) {
        this.mAppBlurControl = null;
        this.mXdrBinder = null;
        this.mLtpoEnabled = false;
        this.mVivoLtmController = null;
        this.mAppObserver = null;
        this.mDisplayPowerController = displaypowercontroller;
        this.mContext = context;
        this.mPmsHandler = handler;
        this.mDisplayToken = displayToken;
        this.mDisplayId = VivoDisplayEvent.getDisplayIdByToken(displayToken);
        VSlog.i(TAG, "VivoLcmBrightnessController init, displayId " + this.mDisplayId + ", displayToken " + displayToken);
        if (this.mDisplayId < 0) {
            return;
        }
        mPhysicalDisplayManager = PhysicalDisplayManager.getInstance();
        this.mHandler = new LcmBrightnessHandler(VivoLcmThread.getLcmCommonHandler().getLooper());
        this.mXdrBinder = new XdrBinder();
        this.mXdrBinder.linkToDeath(this.mXdrBinderDeathRecipient, 0);
        this.mHdrListener = new HdrListener();
        this.mLtpoEnabled = isLtpoLowerLimitFrameRateEnable();
        VivoDisplayEvent.getInstance();
        VivoDisplayEvent.registerDisplayEventListener(this);
        registerLcmBriCtrlObserver();
        initialize();
        VivoLcmSre.getInstance(context).registerLcmBrightnessCallback(displayToken, this.mSreBrightnessCallback);
        this.mAppObserver = ApplicationPackageObserver.getInstance(context);
        this.mAppObserver.registerListener(this);
        if (isSyncSwitchEnable()) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.display.brightness.VivoLcmBrightnessController$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$new$0();
                }
            });
        }
        if (LcmFeature.mIsHdrLtm) {
            this.mVivoLtmController = VivoLtmController.getInstance(context);
            this.mVivoLtmController.registUserInfo(3, "LTM_HDR");
        }
        this.mAppBlurControl = AppBlurControl.getInstance(this.mContext);
    }

    private void lcmConfigInit(VivoDisplayEvent.LcmConfig config) {
        this.mAdjustXdrBrightnessStart = this.mCurLcmConfig.mAdjustXdrBrightnessStart;
        this.mAdjustXdrBrightnessEnd = this.mCurLcmConfig.mAdjustXdrBrightnessEnd;
        VivoFrameCallbackManager.getInstance().setFrameCallbackAvailable(this.mDisplayId, this.mDisplayToken, config.mSmoothVivoCallbackEnable);
        if (this.mDisplayId == 0) {
            Settings.System.putFloatForUser(this.mContext.getContentResolver(), MAIN_NORMAL_MAX_BRIGHTNESS_NIT, config.mMaxNormalNit, this.mCurrentUser);
            Settings.System.putFloatForUser(this.mContext.getContentResolver(), MAIN_HBM_MAX_BRIGHTNESS_NIT, config.mMaxHbmNit, this.mCurrentUser);
        } else {
            Settings.System.putFloatForUser(this.mContext.getContentResolver(), SECONDARY_NORMAL_MAX_BRIGHTNESS_NIT, config.mMaxNormalNit, this.mCurrentUser);
            Settings.System.putFloatForUser(this.mContext.getContentResolver(), SECONDARY_HBM_MAX_BRIGHTNESS_NIT, config.mMaxHbmNit, this.mCurrentUser);
        }
    }

    public void initialize() {
        synchronized (this.mLcmConfigLock) {
            this.mCurLcmConfig = VivoDisplayEvent.getInstance().getLcmConfig(this.mDisplayToken);
            if (this.mCurLcmConfig == null) {
                VSlog.i(TAG, "get lcm config fail, displayToken " + this.mDisplayToken);
            } else {
                lcmConfigInit(this.mCurLcmConfig);
            }
        }
        registerHdrListener(this.mDisplayToken);
        registerXdrBinder(this.mDisplayToken);
        VivoBrightnessPolicyService.getInstance(this.mContext).registerBrightnessPercentCallback(this.mDisplayId, this.mDisplayToken, this.mPolicyBrightnessPercentCallback);
        VivoNovaBrightness.getInstance().registerNovaBrightnessCallback(this.mDisplayToken, this.mHdrLightBrightnessCallback);
    }

    private final class LcmBrightnessHandler extends Handler {
        public LcmBrightnessHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    VivoLcmBrightnessController.this.acquireRefreshRate(VivoLcmBrightnessController.this.getXdrFixFrameRate());
                    sendEmptyMessageDelayed(3, 100L);
                    break;
                case 2:
                    VivoLcmBrightnessController.this.releaseRefreshRate();
                    if (!VivoLcmBrightnessController.this.isLtpoLowerLimitFrameRateEnable() && VivoLcmBrightnessController.this.mLtpoEnabled) {
                        VivoLcmBrightnessController.this.setLtpoLowerLimitFrameRateEnable(true);
                        break;
                    }
                    break;
                case 3:
                    VivoLcmBrightnessController.this.requestUpdateLcmBrightness();
                    break;
                case 4:
                    VivoLcmBrightnessController.this.handleUpdateHdrLtm(msg);
                    break;
                case 5:
                    VivoLcmBrightnessController.this.handleClearLockedBrightness(msg.arg1);
                    break;
                case 6:
                    VivoLcmBrightnessController.this.handleUpdatePeakState(msg);
                    break;
                case 7:
                    VivoLcmBrightnessController.this.scheduleXdrAfterScreenshot();
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void requestXdrBrightnessRefreshRate() {
        if (this.mHandler.hasMessages(2)) {
            VSlog.d(TAG, "Has msg relase xdr fix frame rate,remove it!");
            this.mHandler.removeMessages(2);
        }
        if (this.mHandler.hasMessages(1)) {
            VSlog.d(TAG, "Has msg acquire xdr fix frame rate,remove it!");
            this.mHandler.removeMessages(1);
        }
        if (isSyncBrightnessEnable()) {
            this.mReqConfigBits = RefreshRateAdjuster.getInstance().getFixedRefreshRateConfigBits(getXdrFixFrameRate(), 0);
        }
        if (!this.mLtpoEnabled) {
            this.mLtpoEnabled = isLtpoLowerLimitFrameRateEnable();
        }
        if (this.mLtpoEnabled) {
            setLtpoLowerLimitFrameRateEnable(false);
            this.mHandler.sendEmptyMessageDelayed(1, 16L);
        } else {
            this.mHandler.sendEmptyMessage(1);
        }
    }

    private void printSceneFlags(String title, int flags) {
        if ("".equals(title) || flags < 0) {
            VSlog.e(TAG, "invalid input parameter");
            return;
        }
        VSlog.i(TAG, title + " = 0x" + String.format("%08x", Integer.valueOf(flags)));
        if (flags == 0) {
            VSlog.i(TAG, "--> value=0x0 scene=" + SceneFlag.NORMAL.toString());
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (Integer key : mFlagsMap.keySet()) {
            SceneFlag scene = mFlagsMap.get(key);
            if (hasScene(flags, key.intValue())) {
                VSlog.i(TAG, sb.toString() + "--> value=0x" + String.format("%08x", key) + " scene=" + scene.toString());
                sb.append("    ");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean hasScene(int flags, int scene) {
        return (flags & scene) != 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setLcmState(int iLcmState) {
        if (this.mLcmState != iLcmState) {
            this.mLcmState = iLcmState;
        }
    }

    private int getLcmScate() {
        return this.mLcmState;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isLcmState(int iLcmState) {
        return this.mLcmState == iLcmState;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setSceneState(int iSceneState) {
        if (this.mSceneState != iSceneState) {
            this.mSceneState = iSceneState;
        }
    }

    private int getSceneState() {
        return this.mSceneState;
    }

    private boolean isSceneState(int iSceneState) {
        return this.mSceneState == iSceneState;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setXdrState(int iXdrState) {
        if (this.mXdrState != iXdrState) {
            this.mXdrState = iXdrState;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getXdrState() {
        return this.mXdrState;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isXdrState(int iXdrState) {
        return this.mXdrState == iXdrState;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateHdrInfo(int flags, int maxW, int maxH) {
        if (maxW == this.mWidth) {
            if (this.mMaxHdrHeight != maxH) {
                this.mMaxHdrHeight = maxH;
            }
            if (!this.mHdrPreview) {
                VSlog.d(TAG, "enter disable hdr priview.");
                this.mHdrPreview = true;
            }
        }
        if (this.mMaxHdrWidth != this.mWidth) {
            this.mMaxHdrWidth = this.mWidth;
        }
        if (!this.mHdrPreview && this.mMaxHdrHeight != this.mHeight) {
            this.mMaxHdrHeight = this.mHeight;
        }
        updateExitingHdrState(flags, maxW, maxH);
        if (this.mHdrWidth != maxW) {
            this.mHdrWidth = maxW;
        }
        if (this.mHdrHeight != maxH) {
            this.mHdrHeight = maxH;
        }
        if (maxW == this.mWidth && maxH == this.mHeight) {
            this.mIsFullXdr = true;
        }
        if (this.mHdrFlags != flags) {
            printSceneFlags("hdrFlags", flags);
            if (LcmFeature.mIsHdrLtm) {
                updateHdrLtm(flags);
            }
            this.mHdrFlags = flags;
        }
    }

    private boolean isFastExitingScene(int flags) {
        return (hasScene(flags, SCENE_WALLPAPER_BBQ) || hasScene(flags, 4194304)) && (hasScene(flags, 4) || hasScene(flags, 32) || hasScene(flags, 2) || hasScene(flags, 16));
    }

    private boolean isFastExitingSize(int maxW, int maxH) {
        return maxW > 0 && maxW < this.mMaxHdrWidth && maxH > 0 && maxH < this.mMaxHdrHeight;
    }

    private void updateExitingHdrState(int flags, int maxW, int maxH) {
        if (this.mSplitModeState || !isFastExitingScene(flags) || !isFastExitingSize(maxW, maxH)) {
            if (this.mIsExitingHdr) {
                this.mIsExitingHdr = false;
                VSlog.d(TAG, "exit fast-exiting-hdr state.");
            }
            if (this.mHdrPreview) {
                if (maxW != this.mMaxHdrWidth || maxH != this.mMaxHdrHeight) {
                    this.mHdrPreview = false;
                    VSlog.d(TAG, "exit disable hdr preview.");
                    if (this.mMaxHdrHeight != this.mHeight) {
                        this.mMaxHdrHeight = this.mHeight;
                        return;
                    }
                    return;
                }
                return;
            }
            return;
        }
        int newArea = maxW * maxH;
        int oldArea = this.mHdrWidth * this.mHdrHeight;
        int screenArea = this.mMaxHdrWidth * this.mMaxHdrHeight;
        if (!this.mIsExitingHdr && newArea <= screenArea * REGION_PERCENT && this.mHdrWidth - maxW >= 5 && this.mHdrHeight - maxH >= 5 && newArea < oldArea) {
            this.mIsExitingHdr = true;
            VSlog.d(TAG, "enter fast-exiting-hdr state.");
        }
    }

    class HdrListener extends SurfaceControlHdrLayerInfoListener {
        HdrListener() {
        }

        public void onHdrInfoChanged(final IBinder displayToken, final int numberOfHdrLayers, final int maxW, final int maxH, final int flags, final float maxDesiredHdrSdrRatio) {
            if (!VivoLcmBrightnessController.this.isLcmConfigFilePaserOk()) {
                VSlog.w(VivoLcmBrightnessController.TAG, "lcm json not load!");
            } else {
                VivoLcmBrightnessController.this.mPmsHandler.post(new Runnable() { // from class: com.android.server.display.brightness.VivoLcmBrightnessController$HdrListener$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() throws Throwable {
                        this.f$0.lambda$onHdrInfoChanged$0(flags, maxW, maxH, numberOfHdrLayers, maxDesiredHdrSdrRatio, displayToken);
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onHdrInfoChanged$0(int flags, int maxW, int maxH, int numberOfHdrLayers, float maxDesiredHdrSdrRatio, IBinder displayToken) throws Throwable {
            synchronized (VivoLcmBrightnessController.this.mLock) {
                try {
                    try {
                        if ((2097152 & flags) != 0) {
                            VSlog.i(VivoLcmBrightnessController.TAG, "snapshot window appears, suspend XDR activation");
                            return;
                        }
                        VivoLcmBrightnessController.this.setSceneChangedFlags(flags);
                        if (VivoLcmBrightnessController.this.hasScene(flags, 262144)) {
                            VivoLcmBrightnessController.this.mRegionPercent = 0.0f;
                        }
                        VivoLcmBrightnessController.this.updateHdrInfo(flags, maxW, maxH);
                        if (VivoLcmBrightnessController.this.mIsExitingHdr) {
                            VivoLcmBrightnessController.this.mRegionPercent = VivoLcmBrightnessController.REGION_PERCENT;
                        } else {
                            VivoLcmBrightnessController.this.mRegionPercent = 0.0f;
                        }
                        boolean isHdrLayerPresent = numberOfHdrLayers > 0 && ((float) (maxW * maxH)) >= ((float) (VivoLcmBrightnessController.this.mMaxHdrWidth * VivoLcmBrightnessController.this.mMaxHdrHeight)) * VivoLcmBrightnessController.this.mRegionPercent;
                        VSlog.i(VivoLcmBrightnessController.TAG, "maxW " + maxW + ", maxH " + maxH + ", isHdr " + isHdrLayerPresent + ", flags 0x" + String.format("%08x", Integer.valueOf(flags)) + ", ratio " + maxDesiredHdrSdrRatio + ", percent " + VivoLcmBrightnessController.this.mRegionPercent + ", split " + VivoLcmBrightnessController.this.mSplitModeState);
                        if (VivoLcmBrightnessController.this.mHdrFlags != flags) {
                            if (LcmFeature.mIsHdrLtm) {
                                VivoLcmBrightnessController.this.updateHdrLtm(flags);
                            }
                            VivoLcmBrightnessController.this.mHdrFlags = flags;
                        }
                        if ((VivoLcmBrightnessController.this.mRecordScreen || VivoLcmBrightnessController.this.mScreenshot) && VivoLcmBrightnessController.this.hasScene(VivoLcmBrightnessController.this.mHdrFlags, 32)) {
                            VivoLcmBrightnessController.this.mIsHdrLayerPresent = isHdrLayerPresent;
                            VSlog.i(VivoLcmBrightnessController.TAG, "Recording sceen or screenshoting, pending ultrahdr state change!");
                            return;
                        }
                        if (AppHdrController.getInstance() != null && VivoLcmBrightnessController.this.mIsHdrLayerPresent != isHdrLayerPresent && VivoLcmBrightnessController.this.mHdrFlags != 64) {
                            AppHdrController.getInstance().updateAppHDRState(isHdrLayerPresent);
                        }
                        if (VivoLcmSre.getExistInstance() != null) {
                            VivoLcmSre.getExistInstance().onHdrChanged(displayToken, isHdrLayerPresent, flags);
                        }
                        if (VivoLcmBrightnessController.this.mIsHdrLayerPresent != isHdrLayerPresent || maxDesiredHdrSdrRatio != VivoLcmBrightnessController.this.mMaxDesiredHdrSdrRatio) {
                            if (VivoLcmBrightnessController.this.mIsHdrLayerPresent != isHdrLayerPresent && LcmFeature.mSupportAppHdrBlur) {
                                VivoLcmBrightnessController.this.updateAppBlurForHdr(isHdrLayerPresent);
                            }
                            VivoLcmBrightnessController.this.mIsHdrLayerPresent = isHdrLayerPresent;
                            float candidateDesiredHdrSdrRatio = VivoLcmBrightnessController.this.mIsHdrLayerPresent ? maxDesiredHdrSdrRatio : 1.0f;
                            if (candidateDesiredHdrSdrRatio >= 1.0f) {
                                VivoLcmBrightnessController.this.mMaxDesiredHdrSdrRatio = candidateDesiredHdrSdrRatio;
                            } else {
                                VSlog.w(VivoLcmBrightnessController.TAG, "Ignoring invalid desired HDR/SDR Ratio: " + candidateDesiredHdrSdrRatio);
                                VivoLcmBrightnessController.this.mMaxDesiredHdrSdrRatio = 1.0f;
                            }
                            if (VivoLcmBrightnessController.this.mIsHdrLayerPresent) {
                                if (VivoLcmBrightnessController.this.hasScene(flags, 4)) {
                                    VivoLcmBrightnessController.this.setLcmState(4);
                                } else if (!VivoLcmBrightnessController.this.hasScene(flags, 2)) {
                                    if (VivoLcmBrightnessController.this.hasScene(flags, 1)) {
                                        VivoLcmBrightnessController.this.setLcmState(1);
                                    } else if (VivoLcmBrightnessController.this.hasScene(flags, 32)) {
                                        VivoLcmBrightnessController.this.setLcmState(32);
                                        VivoLcmBrightnessController.this.mUltraHdrDesiredRatio = VivoLcmBrightnessController.this.mMaxDesiredHdrSdrRatio;
                                    } else if (VivoLcmBrightnessController.this.hasScene(flags, 64)) {
                                        VivoLcmBrightnessController.this.setLcmState(64);
                                    }
                                } else {
                                    VivoLcmBrightnessController.this.setLcmState(2);
                                }
                            } else {
                                VivoLcmBrightnessController.this.mMaxDesiredSdrBrightnessRatio = 1.0f;
                                VivoLcmBrightnessController.this.setLcmState(0);
                            }
                            boolean requestXdrFps = false;
                            if (VivoLcmBrightnessController.this.isLcmState(4) || VivoLcmBrightnessController.this.isLcmState(2) || VivoLcmBrightnessController.this.isLcmState(64) || VivoLcmBrightnessController.this.isLcmState(32)) {
                                VivoLcmBrightnessController.this.setXdrState(1);
                                requestXdrFps = true;
                            } else if (VivoLcmBrightnessController.this.isXdrState(1) || VivoLcmBrightnessController.this.isXdrState(2) || VivoLcmBrightnessController.this.isXdrState(3)) {
                                VivoLcmBrightnessController.this.setXdrState(4);
                                requestXdrFps = true;
                            }
                            VivoLcmBrightnessController.this.setNativeXdrState(VivoLcmBrightnessController.this.getXdrState());
                            if (VivoLcmBrightnessController.this.isXdrVivoCallbackEnable() != VivoFrameCallbackManager.getInstance().isFrameCallbackAvailable(VivoLcmBrightnessController.this.mDisplayId)) {
                                VivoFrameCallbackManager.getInstance().setFrameCallbackAvailable(VivoLcmBrightnessController.this.mDisplayId, VivoLcmBrightnessController.this.mDisplayToken, VivoLcmBrightnessController.this.isXdrVivoCallbackEnable());
                            }
                            if (requestXdrFps && VivoLcmBrightnessController.this.getXdrFixFrameRate() != 0) {
                                VivoLcmBrightnessController.this.requestXdrBrightnessRefreshRate();
                            } else {
                                VivoLcmBrightnessController.this.requestUpdateLcmBrightness();
                            }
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
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAppBlurForHdr(boolean isHdrLayerPresent) {
        if (this.mAppBlurControl != null) {
            this.mAppBlurControl.setBitValue(1, isHdrLayerPresent);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setSceneChangedFlags(int hdrFlags) {
        if (this.mHdrFlags != hdrFlags) {
            if ((this.mHdrFlags & 32768) == 0 && (hdrFlags & 32768) != 0) {
                this.mSceneChangedFlags |= 32768;
                return;
            }
            if ((this.mHdrFlags & 262144) == 0 && (hdrFlags & 262144) != 0 && (this.mHdrFlags & 8388608) == 0 && (this.mHdrFlags & 2) == 0 && (this.mHdrFlags & 1) == 0) {
                this.mSceneChangedFlags |= 262144;
                return;
            }
            if ((this.mHdrFlags & 8388608) != 0 && (hdrFlags & 8388608) == 0 && (4194304 & hdrFlags) != 0) {
                this.mXdrExitToCamera = true;
                return;
            }
            if ((this.mHdrFlags & 65536) == 0 && (hdrFlags & 65536) != 0) {
                this.mSceneChangedFlags |= 65536;
                return;
            }
            if ((this.mHdrFlags & 131072) == 0 && (hdrFlags & 131072) != 0) {
                this.mSceneChangedFlags |= 131072;
            } else if ((this.mHdrFlags & 524288) == 0 && (hdrFlags & 524288) != 0) {
                this.mSceneChangedFlags |= 524288;
            }
        }
    }

    private boolean isSyncSwitchScene(boolean isXdrIn) {
        if (!isSyncSwitchEnable()) {
            return false;
        }
        if (isXdrIn) {
            if (!hasScene(this.mSceneChangedFlags, 32768) && !hasScene(this.mSceneChangedFlags, 262144)) {
                return false;
            }
            this.mSceneChangedFlags = 0;
            return true;
        }
        if (this.mScreenshot || this.mRecordScreen || this.mIsExitingHdr) {
            return true;
        }
        if (!this.mXdrExitToCamera) {
            return false;
        }
        this.mXdrExitToCamera = false;
        return true;
    }

    public void onBrightnessChanged(float brightness) {
        float inputNit;
        this.mBrightness = brightness;
        if (!isLcmConfigFilePaserOk() || this.mDisplayId < 0) {
            this.mSdrBrightness = brightness;
            this.mHdrBrightness = this.mSdrBrightness;
            VSlog.e(TAG, "lcm json not load!");
            return;
        }
        synchronized (this.mLock) {
            this.mBrightnessSrc = 0;
            if (brightness <= 0.0f) {
                this.mBrightness = -1.0f;
                this.mSdrBrightness = -1.0f;
                this.mHdrBrightness = -1.0f;
                setXdrState(0);
                setNativeXdrState(getXdrState());
                this.mRamSpeed = 0;
                this.mMaxDesiredSdrBrightnessRatio = 1.0f;
                setLcmState(0);
                this.mFingerprintCalibrationBrightness = -1.0f;
                VivoFrameCallbackManager.getInstance().setFrameCallbackAvailable(this.mDisplayId, this.mDisplayToken, false);
                synchronized (this.mPeakLock) {
                    this.mPeakEnabled = false;
                }
                this.mHandler.sendEmptyMessage(2);
                VivoLcmSre.getInstance(this.mContext).onSensorBrightnessChanged(this.mDisplayId, 0);
                this.mSreBacklightLevel = 0;
                if (isAdjustXdrBrigtnessEnable()) {
                    VivoDisplayEvent.getInstance().setXdrAdjustBrightnessState(this.mDisplayToken, 0, 0, 0, false);
                }
                this.mIsHdrLayerPresent = false;
                this.mHdrFlags = 0;
                VSlog.i(TAG, "onBrightnessChanged: screen off ");
                return;
            }
            if (BrightnessSynchronizer.floatEquals(this.mSdrBrightness, -1.0f)) {
                VivoFrameCallbackManager.getInstance().setFrameCallbackAvailable(this.mDisplayId, this.mDisplayToken, isSmoothVivoCallbackEnable());
            }
            if (!BrightnessSynchronizer.floatEquals(this.mEngineeringModeBrightness, -1.0f)) {
                float f = this.mEngineeringModeBrightness;
                this.mHdrBrightness = f;
                this.mSdrBrightness = f;
                this.mBrightnessSrc = 2;
                this.mRamSpeed = 1;
                VSlog.i(TAG, "engineering mode brightness is " + this.mEngineeringModeBrightness);
                return;
            }
            if (!BrightnessSynchronizer.floatEquals(this.mFingerprintCalibrationBrightness, -1.0f)) {
                float f2 = this.mFingerprintCalibrationBrightness;
                this.mHdrBrightness = f2;
                this.mSdrBrightness = f2;
                this.mBrightnessSrc = 3;
                this.mRamSpeed = 1;
                VSlog.i(TAG, "fingerprint calibration brightness is " + this.mFingerprintCalibrationBrightness);
                return;
            }
            float sensorDesiredNit = ((float) SensorConfig.nitFloat2Nit(brightness)) * this.mPolicyPercent;
            int sreInputLevel = SensorConfig.nit2RealLcm(sensorDesiredNit);
            VivoLcmSre.getInstance(this.mContext).onSensorBrightnessChanged(this.mDisplayId, sreInputLevel);
            synchronized (this.mPeakLock) {
                if (this.mPeakEnabled) {
                    VSlog.i(TAG, "peak is on, brightness can't be changed");
                    return;
                }
                if (this.mSreBacklightLevel <= getMaxNormalBacklightLevel()) {
                    inputNit = clampSdrBrightnessNit(this.mHdrLightBrightnessRatio * sensorDesiredNit);
                    VivoNovaBrightness.getInstance().onBrightnessNitChange(this.mDisplayId, inputNit);
                } else {
                    inputNit = this.mSreBrightnessNit;
                }
                if (!BrightnessSynchronizer.floatEquals(this.mSdrBrightness, -1.0f) || !isXdrState(1)) {
                    if (isLcmState(4) || isLcmState(2) || isLcmState(32)) {
                        this.mSdrBrightness = SensorConfig.nit2NitFloat(clampScreenBrightnessNit(inputNit));
                        float desiredHdrNit = clampScreenBrightnessNit(this.mMaxDesiredHdrSdrRatio * inputNit);
                        this.mHdrDesiredBrightness = SensorConfig.nit2NitFloat(desiredHdrNit);
                        this.mBrightnessSrc = 1;
                        this.mHdrBrightness = this.mHdrDesiredBrightness;
                    } else if (isLcmState(1)) {
                        this.mSdrBrightness = SensorConfig.nit2NitFloat(clampScreenBrightnessNit(this.mMaxDesiredHdrSdrRatio * inputNit));
                        this.mHdrBrightness = this.mSdrBrightness;
                        this.mRamSpeed = getDimmingInterpolation();
                    } else if (!isLcmState(64)) {
                        this.mSdrBrightness = SensorConfig.nit2NitFloat(clampScreenBrightnessNit(inputNit));
                        this.mHdrBrightness = this.mSdrBrightness;
                        this.mRamSpeed = 0;
                    } else if (inputNit > getSdrVideoLowerFuseNit()) {
                        this.mSdrBrightness = SensorConfig.nit2NitFloat(clampScreenBrightnessNit(inputNit));
                        this.mHdrBrightness = SensorConfig.nit2NitFloat(clampSdrBrightnessNit(this.mMaxDesiredHdrSdrRatio * inputNit));
                        this.mHdrDesiredBrightness = this.mHdrBrightness;
                        this.mRamSpeed = 0;
                    }
                    this.mCurHdrBrightness = this.mPowerState.getScreenBrightness();
                    float curNit = (float) SensorConfig.nitFloat2Nit(this.mCurHdrBrightness);
                    float targetNit = (float) SensorConfig.nitFloat2Nit(this.mHdrBrightness);
                    float totalRatio = (float) Math.log(5.5d);
                    switch (getXdrState()) {
                        case 1:
                        case 2:
                            this.mBrightnessSrc = 1;
                            if (BrightnessSynchronizer.floatEquals(this.mCurHdrBrightness, this.mHdrBrightness)) {
                                setXdrState(3);
                                this.mHandler.sendEmptyMessage(2);
                                break;
                            } else {
                                setXdrState(2);
                                if (!isSyncSwitchScene(true)) {
                                    float actualRatio = targetNit > curNit ? (float) Math.log(targetNit / curNit) : (float) Math.log(curNit / targetNit);
                                    this.mRamSpeed = (int) Math.ceil((getRiseInterpolation() * actualRatio) / totalRatio);
                                    this.mRamSpeed = MathUtils.constrain(this.mRamSpeed, 1, 360);
                                    break;
                                } else {
                                    this.mRamSpeed = 1;
                                    break;
                                }
                            }
                        case 3:
                            this.mBrightnessSrc = 1;
                            this.mRamSpeed = 0;
                            break;
                        case 4:
                        case 5:
                            if (!BrightnessSynchronizer.floatEquals(this.mCurHdrBrightness, this.mHdrBrightness)) {
                                setXdrState(5);
                                this.mBrightnessSrc = 1;
                                if (!isSyncSwitchScene(false)) {
                                    float actualRatio2 = targetNit > curNit ? (float) Math.log(targetNit / curNit) : (float) Math.log(curNit / targetNit);
                                    this.mRamSpeed = (int) Math.ceil((getDeclineInterpolation() * actualRatio2) / totalRatio);
                                    this.mRamSpeed = MathUtils.constrain(this.mRamSpeed, 1, 360);
                                    break;
                                } else {
                                    this.mRamSpeed = 1;
                                    break;
                                }
                            } else {
                                setXdrState(0);
                                this.mBrightnessSrc = 0;
                                this.mHandler.sendEmptyMessage(2);
                                break;
                            }
                    }
                    setNativeXdrState(getXdrState());
                    if (isAdjustXdrBrigtnessEnable()) {
                        xdrBrightnessAdjustProcess();
                    }
                    VSlog.i(TAG, "sensor " + brightness + ", sdr " + this.mSdrBrightness + ", display " + this.mHdrBrightness + ", rate " + this.mRamSpeed + ", xdrState " + getXdrState() + ", scene 0x" + String.format("%08x", Integer.valueOf(getSceneState())));
                    if (DEBUG) {
                        printSceneFlags("sceneState", getSceneState());
                        return;
                    }
                    return;
                }
                this.mSdrBrightness = SensorConfig.nit2NitFloat(clampScreenBrightnessNit(inputNit));
                this.mHdrBrightness = this.mSdrBrightness;
                this.mRamSpeed = 0;
                VSlog.i(TAG, "onBrightnessChanged: screen on and xdr on, brightness  " + this.mSdrBrightness);
                requestUpdateLcmBrightness();
                return;
            }
        }
    }

    private void xdrBrightnessAdjustProcess() {
        if (isXdrState(2)) {
            if (!BrightnessSynchronizer.floatEquals(this.mCurHdrBrightness, this.mAdjustXdrBrightnessStart) && this.mCurHdrBrightness < this.mAdjustXdrBrightnessStart && !BrightnessSynchronizer.floatEquals(this.mHdrDesiredBrightness, this.mAdjustXdrBrightnessStart) && this.mHdrDesiredBrightness > this.mAdjustXdrBrightnessStart) {
                this.mHdrBrightness = this.mAdjustXdrBrightnessStart;
                float curRatio = (float) Math.log(SensorConfig.nitFloat2Nit(this.mHdrBrightness) / SensorConfig.nitFloat2Nit(this.mCurHdrBrightness));
                float totalRatio = (float) Math.log(5.5d);
                this.mRamSpeed = ((int) Math.ceil((curRatio / totalRatio) * getDimmingInterpolation())) + 1;
                VSlog.i(TAG, "diming from " + this.mCurHdrBrightness + " to " + this.mAdjustXdrBrightnessStart);
                return;
            }
            if (!BrightnessSynchronizer.floatEquals(this.mCurHdrBrightness, this.mAdjustXdrBrightnessEnd) && this.mCurHdrBrightness < this.mAdjustXdrBrightnessEnd && (this.mCurHdrBrightness > this.mAdjustXdrBrightnessStart || BrightnessSynchronizer.floatEquals(this.mCurHdrBrightness, this.mAdjustXdrBrightnessStart))) {
                if (this.mHdrDesiredBrightness < this.mAdjustXdrBrightnessEnd) {
                    this.mHdrBrightness = this.mHdrDesiredBrightness;
                } else {
                    this.mHdrBrightness = this.mAdjustXdrBrightnessEnd;
                }
                int stepByStepStartLevel = SensorConfig.nit2RealLcm(SensorConfig.nitFloat2Nit(this.mCurHdrBrightness));
                int stepByStepEndLevel = SensorConfig.nit2RealLcm(SensorConfig.nitFloat2Nit(this.mHdrBrightness));
                this.mRamSpeed = (stepByStepEndLevel + 1) - stepByStepStartLevel;
                if (this.mRamSpeed < 0) {
                    this.mRamSpeed = 0;
                }
                VivoDisplayEvent.getInstance().setXdrAdjustBrightnessState(this.mDisplayToken, stepByStepStartLevel, stepByStepEndLevel, this.mRamSpeed, true);
                VSlog.i(TAG, "stepByStep from " + this.mCurHdrBrightness + " to " + this.mHdrBrightness);
                return;
            }
            this.mHdrBrightness = this.mHdrDesiredBrightness;
            float curRatio2 = (float) Math.log(SensorConfig.nitFloat2Nit(this.mHdrDesiredBrightness) / SensorConfig.nitFloat2Nit(this.mCurHdrBrightness));
            float totalRatio2 = (float) Math.log(5.5d);
            this.mRamSpeed = ((int) Math.ceil((curRatio2 / totalRatio2) * getDimmingInterpolation())) + 1;
            VSlog.i(TAG, "diming from " + this.mCurHdrBrightness + " to " + this.mHdrBrightness);
            return;
        }
        if (isXdrState(5)) {
            if (!BrightnessSynchronizer.floatEquals(this.mCurHdrBrightness, this.mAdjustXdrBrightnessEnd) && this.mCurHdrBrightness > this.mAdjustXdrBrightnessEnd && !BrightnessSynchronizer.floatEquals(this.mSdrBrightness, this.mAdjustXdrBrightnessEnd) && this.mSdrBrightness < this.mAdjustXdrBrightnessEnd) {
                this.mHdrBrightness = this.mAdjustXdrBrightnessEnd;
                float curRatio3 = (float) Math.log(SensorConfig.nitFloat2Nit(this.mCurHdrBrightness) / SensorConfig.nitFloat2Nit(this.mAdjustXdrBrightnessEnd));
                float totalRatio3 = (float) Math.log(5.5d);
                this.mRamSpeed = ((int) Math.ceil((curRatio3 / totalRatio3) * getDimmingInterpolation())) + 1;
                VSlog.i(TAG, "diming from " + this.mCurHdrBrightness + " to " + this.mHdrBrightness);
                return;
            }
            if (!BrightnessSynchronizer.floatEquals(this.mCurHdrBrightness, this.mAdjustXdrBrightnessStart) && this.mCurHdrBrightness > this.mAdjustXdrBrightnessStart && (this.mCurHdrBrightness < this.mAdjustXdrBrightnessEnd || BrightnessSynchronizer.floatEquals(this.mCurHdrBrightness, this.mAdjustXdrBrightnessEnd))) {
                if (this.mSdrBrightness < this.mAdjustXdrBrightnessStart) {
                    this.mHdrBrightness = this.mAdjustXdrBrightnessStart;
                } else {
                    this.mHdrBrightness = this.mSdrBrightness;
                }
                VSlog.i(TAG, "stepByStep from " + this.mCurHdrBrightness + " to " + this.mHdrBrightness);
                int stepByStepStartLevel2 = SensorConfig.nit2RealLcm(SensorConfig.nitFloat2Nit(this.mCurHdrBrightness));
                int stepByStepEndLevel2 = SensorConfig.nit2RealLcm(SensorConfig.nitFloat2Nit(this.mHdrBrightness));
                this.mRamSpeed = (stepByStepStartLevel2 + 1) - stepByStepEndLevel2;
                if (this.mRamSpeed < 0) {
                    this.mRamSpeed = 0;
                }
                VivoDisplayEvent.getInstance().setXdrAdjustBrightnessState(this.mDisplayToken, stepByStepStartLevel2, stepByStepEndLevel2, this.mRamSpeed, true);
                return;
            }
            this.mHdrBrightness = this.mSdrBrightness;
            float curRatio4 = (float) Math.log(SensorConfig.nitFloat2Nit(this.mCurHdrBrightness) / SensorConfig.nitFloat2Nit(this.mSdrBrightness));
            float totalRatio4 = (float) Math.log(5.5d);
            this.mRamSpeed = ((int) Math.ceil((curRatio4 / totalRatio4) * getDimmingInterpolation())) + 1;
            VSlog.i(TAG, "diming from " + this.mCurHdrBrightness + " to " + this.mHdrBrightness);
        }
    }

    public void onDisplayChanged(IBinder token, int width, int height) {
        if (this.mDisplayToken != token) {
            VivoLcmSre.getInstance(this.mContext).unregisterLcmBrightnessCallback(this.mDisplayToken);
            this.mDisplayToken = token;
            this.mWidth = width;
            this.mHeight = height;
            this.mDisplayId = VivoDisplayEvent.getDisplayIdByToken(token);
            VSlog.i(TAG, "onDisplayChanged  displayId " + this.mDisplayId + ", width " + width + ", height " + height + ", token " + this.mDisplayToken);
            if (this.mDisplayId >= 0) {
                initialize();
                resetHbmLimit();
            }
            VivoLcmSre.getInstance(this.mContext).registerLcmBrightnessCallback(this.mDisplayToken, this.mSreBrightnessCallback);
            VivoBrightnessPolicyService.getInstance(this.mContext).setActiveDisplayInfo(this.mDisplayId);
        }
    }

    private void resetHbmLimit() {
        synchronized (this.mHbmLimitLock) {
            this.mHbmLimitBacklightLevel = -1;
            this.mHbmLimitNit = -1.0f;
        }
    }

    public int getBrightnessSource() {
        return this.mBrightnessSrc;
    }

    public float getHdrBrightnessValue() {
        return this.mHdrBrightness;
    }

    public float getSdrBrightnessValue() {
        return this.mSdrBrightness;
    }

    public int getRampSpeed() {
        int i;
        synchronized (this.mLock) {
            i = this.mRamSpeed;
        }
        return i;
    }

    public float[] getBacklightNitsMap() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null || !this.mCurLcmConfig.mLcmConfigLoadOk) {
                return null;
            }
            return this.mCurLcmConfig.mBacklightNits;
        }
    }

    public float getSmoothThresholdNit() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null || !this.mCurLcmConfig.mLcmConfigLoadOk) {
                return 0.0f;
            }
            return this.mCurLcmConfig.mSmoothThresholdNit;
        }
    }

    private float getMaxHbmNit() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null || !this.mCurLcmConfig.mLcmConfigLoadOk) {
                return 1000.0f;
            }
            return this.mCurLcmConfig.mMaxHbmNit;
        }
    }

    private float getMaxHdrNit() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null || !this.mCurLcmConfig.mLcmConfigLoadOk) {
                return 1000.0f;
            }
            return this.mCurLcmConfig.mMaxHdrNit;
        }
    }

    private float getMaxSdrNit() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null || !this.mCurLcmConfig.mLcmConfigLoadOk) {
                return 600.0f;
            }
            return this.mCurLcmConfig.mMaxNormalNit;
        }
    }

    private float getSdrVideoLowerFuseNit() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null || !this.mCurLcmConfig.mLcmConfigLoadOk) {
                return 5.0f;
            }
            return this.mCurLcmConfig.mSdrVideoLowNitFuse;
        }
    }

    private int getDimmingInterpolation() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null || !this.mCurLcmConfig.mLcmConfigLoadOk) {
                return 60;
            }
            return this.mCurLcmConfig.mDimmingInterpolation;
        }
    }

    private int getRiseInterpolation() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null || !this.mCurLcmConfig.mLcmConfigLoadOk) {
                return 60;
            }
            return this.mCurLcmConfig.mRiseInterpolation;
        }
    }

    private int getDeclineInterpolation() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null || !this.mCurLcmConfig.mLcmConfigLoadOk) {
                return 60;
            }
            return this.mCurLcmConfig.mDeclineInterpolation;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getMaxHbmBacklightLevel() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null || !this.mCurLcmConfig.mLcmConfigLoadOk) {
                return 2047;
            }
            return this.mCurLcmConfig.mMaxHbmBacklightLevel;
        }
    }

    private int getMaxNormalBacklightLevel() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null || !this.mCurLcmConfig.mLcmConfigLoadOk) {
                return 2047;
            }
            return this.mCurLcmConfig.mMaxNormalBacklightLevel;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getXdrFixFrameRate() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null || !this.mCurLcmConfig.mLcmConfigLoadOk) {
                return 60;
            }
            return this.mCurLcmConfig.mXdrFixFrameRate;
        }
    }

    private boolean isSyncBrightnessEnable() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null) {
                return false;
            }
            return this.mCurLcmConfig.mSyncBrightnessEnable;
        }
    }

    private boolean isSyncSwitchEnable() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null) {
                return false;
            }
            return this.mCurLcmConfig.mSyncSwitchEnable;
        }
    }

    private boolean isAdjustXdrBrigtnessEnable() {
        synchronized (this.mLcmConfigLock) {
            boolean z = false;
            if (this.mCurLcmConfig == null) {
                return false;
            }
            if (this.mCurLcmConfig.mLevelByLevelStart != 0 && this.mCurLcmConfig.mLevelByLevelEnd != 0) {
                z = true;
            }
            return z;
        }
    }

    private boolean isSmoothVivoCallbackEnable() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null) {
                return false;
            }
            return this.mCurLcmConfig.mSmoothVivoCallbackEnable;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isXdrVivoCallbackEnable() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null) {
                return false;
            }
            return this.mCurLcmConfig.mXdrVivoCallbackEnable;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isLcmConfigFilePaserOk() {
        synchronized (this.mLcmConfigLock) {
            if (this.mCurLcmConfig == null) {
                return false;
            }
            return this.mCurLcmConfig.mLcmConfigLoadOk;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void requestUpdateLcmBrightness() {
        this.mDisplayPowerController.sendUpdatePowerState();
    }

    public void setDisplayBrightnessLocked(int from, float brightness) {
        if (!VivoLcmUtils.checkPermissionUid(this.mContext, Binder.getCallingUid())) {
            VSlog.e(TAG, "The uid has no permission");
            return;
        }
        VSlog.i(TAG, "setDisplayBrightnessLocked: from " + from + ", brightness " + brightness);
        if (2 == from || 3 == from) {
            synchronized (this.mLock) {
                if (!BrightnessSynchronizer.floatEquals(brightness, -1.0f)) {
                    if (3 == from) {
                        this.mFingerprintCalibrationBrightness = brightness;
                        this.mEngineeringModeBrightness = -1.0f;
                    } else {
                        this.mEngineeringModeBrightness = SensorConfig.nit2NitFloat(SensorConfig.lcm2nit(SensorConfig.algo2Lcm(brightness)));
                        this.mFingerprintCalibrationBrightness = -1.0f;
                    }
                    this.mHandler.removeMessages(5);
                    Message msg = this.mHandler.obtainMessage();
                    msg.what = 5;
                    msg.arg1 = from;
                    this.mHandler.sendMessageDelayed(msg, TaskRGC.FLESH_TIME_THREDSHOLD);
                } else {
                    if (3 == from) {
                        this.mFingerprintCalibrationBrightness = -1.0f;
                    } else {
                        this.mEngineeringModeBrightness = -1.0f;
                    }
                    this.mHandler.removeMessages(5);
                }
                requestUpdateLcmBrightness();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateHdrLtm(int flags) {
        VSlog.i(TAG, "updateHdrLtm: flags=" + flags);
        this.mHandler.obtainMessage(4, Integer.valueOf(flags)).sendToTarget();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleUpdateHdrLtm(Message msg) {
        int flags = ((Integer) msg.obj).intValue();
        VSlog.i(TAG, "handleUpdateHdrLtm: flags=" + flags + " dolbyLtm=" + LcmFeature.mIsDolbyLtm + " xdrPhotoLtm=" + LcmFeature.mIsXdrPhotoLtm);
        if (LcmFeature.mIsDolbyLtm) {
            if (hasScene(flags, 1) || hasScene(flags, 2) || hasScene(flags, 16) || (LcmFeature.mIsXdrPhotoLtm && hasScene(flags, 4))) {
                this.mVivoLtmController.setLtmStatus(3, true);
                return;
            } else {
                this.mVivoLtmController.setLtmStatus(3, false);
                return;
            }
        }
        if (!hasScene(flags, 16) && (hasScene(flags, 1) || hasScene(flags, 2) || (LcmFeature.mIsXdrPhotoLtm && hasScene(flags, 4)))) {
            this.mVivoLtmController.setLtmStatus(3, true);
        } else {
            this.mVivoLtmController.setLtmStatus(3, false);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleClearLockedBrightness(int brightnessSrc) {
        synchronized (this.mLock) {
            try {
                if (3 == brightnessSrc) {
                    this.mFingerprintCalibrationBrightness = -1.0f;
                } else if (2 == brightnessSrc) {
                    this.mEngineeringModeBrightness = -1.0f;
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        requestUpdateLcmBrightness();
        VSlog.i(TAG, "handleClearLockedBrightness " + brightnessSrc);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleUpdatePeakState(Message msg) {
        boolean peakEnable = ((Boolean) msg.obj).booleanValue();
        synchronized (this.mPeakLock) {
            if (this.mPeakEnabled != peakEnable) {
                this.mPeakEnabled = peakEnable;
                if (!peakEnable) {
                    requestUpdateLcmBrightness();
                }
            }
        }
    }

    public boolean isHdrOn() {
        return this.mIsHdrLayerPresent;
    }

    public void stop() {
        VSlog.i(TAG, "stop , displayId=" + this.mDisplayId);
        if (this.mDisplayId < 0) {
            return;
        }
        this.mHandler.removeCallbacksAndMessages(null);
        if (this.mContentObserver != null) {
            this.mContext.getContentResolver().unregisterContentObserver(this.mContentObserver);
        }
        VivoDisplayEvent.getInstance();
        VivoDisplayEvent.unregisterDisplayEventListener(this);
        registerHdrListener(null);
        registerXdrBinder(null);
        VivoLcmSre.getInstance(this.mContext).unregisterLcmBrightnessCallback(this.mDisplayToken);
        VivoBrightnessPolicyService.getInstance(this.mContext).unregisterBrightnessPercentCallback(this.mDisplayToken);
        VivoNovaBrightness.getInstance().unregisterNovaBrightnessCallback(this.mDisplayToken);
        if (isSyncSwitchEnable()) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.display.brightness.VivoLcmBrightnessController$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$stop$1();
                }
            });
        }
    }

    public void setDisplayPowerState(DisplayPowerState powerState) {
        this.mPowerState = powerState;
    }

    @Override // com.android.server.display.common.callback.IVivoDisplayEventCallback
    public void onLcmConfigLoaded(IBinder displayToken, VivoDisplayEvent.LcmConfig config) {
        int displayId = VivoDisplayEvent.getDisplayIdByToken(displayToken);
        if (displayId >= 0) {
            synchronized (this.mLcmConfigLock) {
                this.mCurLcmConfig = config;
            }
            lcmConfigInit(this.mCurLcmConfig);
        }
    }

    @Override // com.android.server.display.common.callback.IVivoDisplayEventCallback
    public void handleHdrSdrNitsChanged(IBinder displayToken, float displayNits, float sdrNits) {
        float newHdrSdrRatio;
        if (displayToken == this.mDisplayToken) {
            if (this.mPowerState != null) {
                this.mCurHdrBrightness = this.mPowerState.getScreenBrightness();
                this.mCurSdrBrightness = this.mPowerState.getSdrScreenBrightness();
            }
            synchronized (this.mLock) {
                if (isXdrState(2)) {
                    if (BrightnessSynchronizer.floatEquals(this.mCurHdrBrightness, this.mHdrDesiredBrightness)) {
                        this.mRamSpeed = 0;
                        setXdrState(3);
                        this.mHandler.sendEmptyMessageDelayed(2, 100L);
                        if (isAdjustXdrBrigtnessEnable()) {
                            VivoDisplayEvent.getInstance().setXdrAdjustBrightnessState(this.mDisplayToken, 0, 0, 0, false);
                        }
                    } else if ((isAdjustXdrBrigtnessEnable() && BrightnessSynchronizer.floatEquals(this.mCurHdrBrightness, this.mAdjustXdrBrightnessStart)) || BrightnessSynchronizer.floatEquals(this.mCurHdrBrightness, this.mAdjustXdrBrightnessEnd)) {
                        requestUpdateLcmBrightness();
                    }
                } else if (isXdrState(5)) {
                    if (BrightnessSynchronizer.floatEquals(this.mCurHdrBrightness, this.mSdrBrightness)) {
                        this.mRamSpeed = 0;
                        setXdrState(0);
                        this.mBrightnessSrc = 0;
                        this.mHandler.sendEmptyMessageDelayed(2, 100L);
                        if (isAdjustXdrBrigtnessEnable()) {
                            VivoDisplayEvent.getInstance().setXdrAdjustBrightnessState(this.mDisplayToken, 0, 0, 0, false);
                        }
                    } else if ((isAdjustXdrBrigtnessEnable() && BrightnessSynchronizer.floatEquals(this.mCurHdrBrightness, this.mAdjustXdrBrightnessStart)) || BrightnessSynchronizer.floatEquals(this.mCurHdrBrightness, this.mAdjustXdrBrightnessEnd)) {
                        requestUpdateLcmBrightness();
                    }
                }
                setNativeXdrState(getXdrState());
            }
            if (BrightnessSynchronizer.floatEquals(sdrNits, displayNits) && VivoFrameCallbackManager.getInstance().isFrameCallbackAvailable(this.mDisplayId) != isSmoothVivoCallbackEnable()) {
                VivoFrameCallbackManager.getInstance().setFrameCallbackAvailable(this.mDisplayId, this.mDisplayToken, isSmoothVivoCallbackEnable());
            }
            if (LcmFeature.mIsUltraHdr) {
                if (displayNits != -1.0f && sdrNits != -1.0f) {
                    newHdrSdrRatio = Math.max(1.0f, displayNits / sdrNits);
                } else {
                    newHdrSdrRatio = 1.0f;
                }
                if (!BrightnessSynchronizer.floatEquals(this.mCurrentHdrSdrRatio, newHdrSdrRatio)) {
                    this.mCurrentHdrSdrRatio = newHdrSdrRatio;
                    onHdrSdrRatioCallback(newHdrSdrRatio);
                }
            }
        }
    }

    @Override // com.android.server.display.common.callback.IVivoDisplayEventCallback
    public void onHotplug(long timestampNanos, IBinder displayToken, boolean connected) {
        if (displayToken == this.mDisplayToken) {
            VSlog.i(TAG, "onHotplug " + connected);
            registerXdrBinder(null);
            registerXdrBinder(displayToken);
        }
    }

    @Override // com.android.server.display.common.callback.IVivoDisplayEventCallback
    public void onModeChanged(long timestampNanos, IBinder displayToken, int modeId, int width, int height) {
        if (displayToken == this.mDisplayToken) {
            if (!LcmFeature.mSupportApScaling && (this.mWidth != width || this.mHeight != height)) {
                this.mWidth = width;
                this.mHeight = height;
                VSlog.i(TAG, "modeId " + modeId + ", width " + width + ", height " + height);
            }
            if (mPhysicalDisplayManager == null && !isSyncBrightnessEnable()) {
                return;
            }
            synchronized (this.mModeLock) {
                if (GlobalConfigs.IS_SUPPORTED) {
                    long physicalDisplayId = getPhysicalDisplayIdByToken(displayToken);
                    PhysicalDisplay display = mPhysicalDisplayManager.getPhysicalDisplay(physicalDisplayId);
                    if (display != null && display.isMultiConfig()) {
                        this.mActiveRefreshRate = display.getSupportedConfigs().get(modeId).fps;
                        this.mActiveConfigBits = display.getSupportedConfigs().get(modeId).configBits;
                        if (DEBUG) {
                            VSlog.i(TAG, "modeId " + modeId + ", activeRefreshRate " + this.mActiveRefreshRate + ", activeConfigBits " + this.mActiveConfigBits);
                        }
                        if (this.mActiveRefreshRate == getXdrFixFrameRate() && this.mActiveConfigBits == this.mReqConfigBits && this.mHandle > 0) {
                            if (this.mHandler.hasMessages(3)) {
                                VSlog.i(TAG, "Has msg update lcm brightness,remove it!");
                                this.mHandler.removeMessages(3);
                            }
                            requestUpdateLcmBrightness();
                        }
                    }
                }
            }
        }
    }

    private void registerLcmBriCtrlObserver() {
        if (this.mContentObserver == null) {
            this.mContentObserver = new ContentObserver(this.mHandler) { // from class: com.android.server.display.brightness.VivoLcmBrightnessController.4
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange, Uri uri) {
                    char c;
                    super.onChange(selfChange, uri);
                    String setting = uri == null ? null : uri.getLastPathSegment();
                    if (setting != null) {
                        switch (setting.hashCode()) {
                            case -244275828:
                                if (setting.equals("vivo_screen_resolution")) {
                                    c = 0;
                                    break;
                                }
                            default:
                                c = 65535;
                                break;
                        }
                        switch (c) {
                            case 0:
                                String resolution = Settings.System.getStringForUser(VivoLcmBrightnessController.this.mContext.getContentResolver(), "vivo_screen_resolution", -2);
                                if (resolution != null && !resolution.equals("null")) {
                                    int index = resolution.indexOf("x");
                                    VivoLcmBrightnessController.this.mWidth = Integer.valueOf(resolution.substring(0, index)).intValue();
                                    VivoLcmBrightnessController.this.mHeight = Integer.valueOf(resolution.substring(index + 1)).intValue();
                                    VSlog.i(VivoLcmBrightnessController.TAG, "resolution:  " + resolution + ", w " + VivoLcmBrightnessController.this.mWidth + ", h " + VivoLcmBrightnessController.this.mHeight);
                                    break;
                                }
                                break;
                        }
                    }
                }
            };
        }
        ContentResolver cr = this.mContext.getContentResolver();
        if (cr != null) {
            if (this.mDisplayId == 0 && LcmFeature.mSupportApScaling) {
                initializeDisplaySize();
                cr.registerContentObserver(Settings.System.getUriFor("vivo_screen_resolution"), false, this.mContentObserver, this.mCurrentUser);
                return;
            }
            return;
        }
        VSlog.e(TAG, "ContentResolver is null.");
    }

    private void initializeDisplaySize() {
        String resolution = Settings.System.getStringForUser(this.mContext.getContentResolver(), "vivo_screen_resolution", -2);
        if (resolution == null || resolution.equals("null")) {
            resolution = LcmFeature.mDefaultResolution;
            VSlog.i(TAG, "default resolution: " + resolution);
        }
        if (resolution != null) {
            try {
                if (!resolution.equals("null")) {
                    int index = resolution.indexOf("x");
                    this.mWidth = Integer.valueOf(resolution.substring(0, index)).intValue();
                    this.mHeight = Integer.valueOf(resolution.substring(index + 1)).intValue();
                    VSlog.i(TAG, "resolution:  " + resolution + ", w " + this.mWidth + ", h " + this.mHeight);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "Failed to get screen size, exception: " + e);
            }
        }
    }

    private float clampSdrBrightnessNit(float value) {
        if (Float.isNaN(value)) {
            value = 0.0f;
        }
        return MathUtils.constrain(value, 0.0f, getMaxSdrNit());
    }

    private float clampHdrBrightnessNit(float value) {
        if (Float.isNaN(value)) {
            value = 0.0f;
        }
        return MathUtils.constrain(value, 0.0f, getMaxHdrNit());
    }

    private float clampScreenBrightnessNit(float value) {
        if (Float.isNaN(value)) {
            value = 0.0f;
        }
        float maxNit = getMaxHdrNit();
        synchronized (this.mHbmLimitLock) {
            if (this.mHbmLimitNit > 0.0f && this.mHbmLimitNit < maxNit) {
                maxNit = this.mHbmLimitNit;
            }
        }
        return MathUtils.constrain(value, 0.0f, maxNit);
    }

    private long getPhysicalDisplayIdByToken(IBinder displayToken) {
        long[] physicalDisplayIds = DisplayControl.getPhysicalDisplayIds();
        if (physicalDisplayIds == null || physicalDisplayIds.length == 0) {
            return 0L;
        }
        for (int i = 0; i < physicalDisplayIds.length; i++) {
            if (displayToken == DisplayControl.getPhysicalDisplayToken(physicalDisplayIds[i])) {
                return physicalDisplayIds[i];
            }
        }
        return 0L;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setNativeXdrState(int state) {
        IBinder flinger = ServiceManager.getService("SurfaceFlinger");
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeInt(state);
            try {
                try {
                    flinger.transact(SURFACE_FLINGER_TRANSACTION_SET_XDR_STATE, data, null, 0);
                } catch (RemoteException | SecurityException e) {
                    VSlog.e(TAG, "Failed to setNativeXdrState");
                }
            } finally {
                data.recycle();
            }
        }
    }

    private void registerHdrListener(IBinder displayToken) {
        if (this.mRegisteredDisplayToken == displayToken) {
            return;
        }
        unregisterHdrListener();
        this.mRegisteredDisplayToken = displayToken;
        if (this.mRegisteredDisplayToken != null) {
            this.mHdrListener.register(this.mRegisteredDisplayToken);
        }
    }

    private void unregisterHdrListener() {
        if (this.mRegisteredDisplayToken != null) {
            this.mHdrListener.unregister(this.mRegisteredDisplayToken);
            this.mIsHdrLayerPresent = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setXdrBrightness(int xdrState, int lcmState, float desiredHdrSdrRatio) {
        synchronized (this.mLock) {
            setLcmState(lcmState);
            setXdrState(xdrState);
            this.mMaxDesiredHdrSdrRatio = desiredHdrSdrRatio;
        }
        if (getXdrFixFrameRate() != 0) {
            requestXdrBrightnessRefreshRate();
        } else {
            requestUpdateLcmBrightness();
        }
    }

    class XdrBinder extends Binder {
        XdrBinder() {
        }

        @Override // android.os.Binder
        public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            int lcmState;
            int xdrState;
            switch (code) {
                case 1004:
                    int xdrActivateState = data.readInt();
                    int controlMode = data.readInt();
                    VSlog.i(VivoLcmBrightnessController.TAG, "Xdr enable cmd: xdrActivateState " + xdrActivateState + ", controlMode " + controlMode);
                    synchronized (VivoLcmBrightnessController.this.mLock) {
                        if (controlMode == 0) {
                            lcmState = xdrActivateState == 1 ? 4 : 0;
                            xdrState = xdrActivateState == 1 ? 1 : 4;
                            VivoLcmBrightnessController.this.setXdrBrightness(xdrState, lcmState, xdrActivateState == 1 ? 5.5f : 1.0f);
                        } else if (controlMode == 16777216 && xdrActivateState == 0) {
                            VivoLcmBrightnessController.this.mScreenshot = true;
                            Message msg = VivoLcmBrightnessController.this.mHandler.obtainMessage();
                            msg.what = 7;
                            VivoLcmBrightnessController.this.mHandler.sendMessageDelayed(msg, 500L);
                            VivoLcmBrightnessController.this.setXdrBrightness(4, 0, 1.0f);
                        }
                    }
                    break;
                case 1005:
                    float xdrRatio = data.readFloat();
                    boolean xdrEnabled = !BrightnessSynchronizer.floatEquals(xdrRatio, 1.0f);
                    lcmState = xdrEnabled ? 4 : 0;
                    int lcmState2 = lcmState;
                    xdrState = xdrEnabled ? 1 : 4;
                    int xdrState2 = xdrState;
                    synchronized (VivoLcmBrightnessController.this.mLock) {
                        VivoLcmBrightnessController.this.setXdrBrightness(xdrState2, lcmState2, xdrRatio);
                    }
                    break;
                case 1006:
                    int fps = data.readInt();
                    long frameTimeNanos = System.nanoTime();
                    VivoFrameCallbackManager.getInstance().postFrameCallback(VivoLcmBrightnessController.this.mDisplayId, VivoLcmBrightnessController.this.mDisplayToken, frameTimeNanos, fps);
                    break;
                default:
                    VSlog.i(VivoLcmBrightnessController.TAG, "error code = " + code);
                    break;
            }
            return super.onTransact(code, data, reply, flags);
        }
    }

    private void registerXdrBinder(IBinder displayToken) {
        if (this.mXdrBinderDisplayToken == displayToken) {
            return;
        }
        unregisterXdrBinder();
        this.mXdrBinderDisplayToken = displayToken;
        if (this.mXdrBinderDisplayToken != null) {
            setXdrBinder(this.mXdrBinderDisplayToken, this.mXdrBinder);
        }
    }

    private void unregisterXdrBinder() {
        if (this.mXdrBinderDisplayToken != null) {
            setXdrBinder(this.mXdrBinderDisplayToken, null);
        }
    }

    private void setXdrBinder(IBinder displayToken, Binder xdrBinder) {
        IBinder flinger = ServiceManager.getService("SurfaceFlinger");
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            Parcel reply = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            VSlog.i(TAG, "registerXdrBinder binder=" + xdrBinder + ", displayToken=" + displayToken);
            data.writeStrongBinder(displayToken);
            data.writeStrongBinder(xdrBinder);
            try {
                try {
                    flinger.transact(SURFACE_FLINGER_TRANSACTION_SET_XDR_BINDER, data, reply, 0);
                } catch (RemoteException e) {
                    VSlog.e(TAG, "Failed to registerXdrBinder");
                }
            } finally {
                data.recycle();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void acquireRefreshRate(int rate) {
        synchronized (this.mModeLock) {
            if (this.mHandle < 0) {
                Process.myPid();
                if (isSyncBrightnessEnable()) {
                    this.mReqConfigBits = RefreshRateAdjuster.getInstance().getFixedRefreshRateConfigBits(getXdrFixFrameRate(), 0);
                }
                VSlog.d(TAG, "acquire refresh rate to " + rate + ", reqconfigBits " + this.mReqConfigBits + ", mLtpoEnabled " + this.mLtpoEnabled);
                this.mHandle = RefreshRateAdjuster.getInstance().acquireRefreshRate(SceneManager.POWER_SCENE, "XdrBrightness", -1, 0, 500, 0, this.mReqConfigBits, 0, 100, 0, 0, Process.myPid(), 0);
                if (this.mHandle < 0) {
                    VSlog.e(TAG, "acquireRefreshRate fail");
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void releaseRefreshRate() {
        synchronized (this.mLock) {
            if (this.mHandle > 0) {
                VSlog.i(TAG, "releaseRefreshRate");
                RefreshRateAdjuster.getInstance().releaseRefreshRate(this.mHandle);
                this.mHandle = -1L;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isLtpoLowerLimitFrameRateEnable() {
        if (!LcmFeature.mSupportLtpoMinFps) {
            return false;
        }
        int ltpoState = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_LTPO_SETTING, 0, -2);
        return ltpoState == 1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setLtpoLowerLimitFrameRateEnable(boolean z) {
        if (LcmFeature.mSupportLtpoMinFps) {
            VSlog.i(TAG, "setLtpoLowerLimitFrameRateEnable " + z);
            Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_LTPO_SETTING, z ? 1 : 0, -2);
        }
    }

    private void onHdrSdrRatioCallback(float hdrSdrRatio) {
        synchronized (this.mCallbacks) {
            if (this.mCallbacks.isEmpty()) {
                return;
            }
            Bundle bundle = new Bundle();
            bundle.putFloat("HdrSdrRatio", hdrSdrRatio);
            VSlog.i(TAG, "onHdrSdrRatioCallback: " + hdrSdrRatio);
            for (IBinder iBinder : this.mCallbacks.keySet()) {
                RemoteCallbackWrapper remoteCallbackWrapper = this.mCallbacks.get(iBinder);
                if (remoteCallbackWrapper != null) {
                    try {
                        if (remoteCallbackWrapper.getCallback() != null) {
                            remoteCallbackWrapper.getCallback().sendResult(bundle);
                        }
                    } catch (RemoteException e) {
                        VSlog.i(TAG, e.toString());
                    }
                }
            }
        }
    }

    public void registerHdrSdrRatioCallback(IRemoteCallback callBack) {
        synchronized (this.mCallbacks) {
            RemoteCallbackWrapper remoteCallbackWrapper = new RemoteCallbackWrapper(callBack);
            this.mCallbacks.put(callBack.asBinder(), remoteCallbackWrapper);
            remoteCallbackWrapper.linkToDeath();
            VSlog.i(TAG, "registerHdrSdrRatioCallback");
        }
    }

    public void unregisterHdrSdrRatioCallback(IRemoteCallback callBack) {
        synchronized (this.mCallbacks) {
            IBinder iBinder = callBack.asBinder();
            RemoteCallbackWrapper remoteCallbackWrapper = this.mCallbacks.get(iBinder);
            if (remoteCallbackWrapper != null) {
                remoteCallbackWrapper.unlinkToDeath();
                this.mCallbacks.remove(iBinder);
            }
            VSlog.i(TAG, "unregisterHdrSdrRatioCallback");
        }
    }

    private final class RemoteCallbackWrapper implements IBinder.DeathRecipient {
        IBinder appBinder;
        IRemoteCallback mCallback;

        RemoteCallbackWrapper(IRemoteCallback callback) {
            this.appBinder = callback.asBinder();
            this.mCallback = callback;
        }

        public IRemoteCallback getCallback() {
            return this.mCallback;
        }

        public void linkToDeath() throws RemoteException {
            try {
                this.appBinder.linkToDeath(this, 0);
            } catch (RemoteException e) {
                VSlog.e(VivoLcmBrightnessController.TAG, "linkToDeath fail, binder = " + this.appBinder);
            }
        }

        public void unlinkToDeath() {
            this.appBinder.unlinkToDeath(this, 0);
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            synchronized (VivoLcmBrightnessController.this.mCallbacks) {
                VSlog.i(VivoLcmBrightnessController.TAG, "RemoteCallbackDeathRecipient dead " + this + ",binder = " + this.appBinder);
                unlinkToDeath();
                VivoLcmBrightnessController.this.mCallbacks.remove(this.appBinder);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void scheduleXdrAfterScreenshot() {
        synchronized (this.mLock) {
            this.mScreenshot = false;
            VSlog.i(TAG, "scheduleXdrAfterScreenshot: isHdrOn " + this.mIsHdrLayerPresent);
            if (this.mIsHdrLayerPresent && !this.mRecordScreen && !isSceneState(1073741824) && !isSceneState(Integer.MIN_VALUE)) {
                setXdrBrightness(1, 32, this.mUltraHdrDesiredRatio);
            }
        }
    }

    public void setCaptureDisplayState(int state) {
        if (LcmFeature.mIsUltraHdr) {
            if (state == 1) {
                VSlog.i(TAG, "Start record sceen, isHdrOn " + this.mIsHdrLayerPresent);
                synchronized (this.mLock) {
                    this.mRecordScreen = true;
                    if (this.mIsHdrLayerPresent && hasScene(this.mHdrFlags, 32)) {
                        setXdrBrightness(4, 0, 1.0f);
                    }
                }
                return;
            }
            if (state == 2) {
                VSlog.i(TAG, "End record sceen, isHdrOn " + this.mIsHdrLayerPresent);
                synchronized (this.mLock) {
                    this.mRecordScreen = false;
                    if (this.mIsHdrLayerPresent && hasScene(this.mHdrFlags, 32)) {
                        setXdrBrightness(1, 32, this.mUltraHdrDesiredRatio);
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: registerSystemDialogReceiver, reason: merged with bridge method [inline-methods] */
    public void lambda$new$0() {
        if (!this.mIsRegisterSystemDialog) {
            VSlog.i(TAG, "registerSystemDialogReceiver");
            if (this.mSystemDialogReceiver == null) {
                this.mSystemDialogReceiver = new SystemDialogReceiver();
            }
            if (this.mIntentFilter == null) {
                this.mIntentFilter = new IntentFilter();
            }
            this.mIntentFilter.addAction("android.intent.action.CLOSE_SYSTEM_DIALOGS");
            this.mIntentFilter.addAction(ACTION_GESTURE_START);
            this.mIntentFilter.addAction(ACTION_GESTURE_END);
            this.mContext.registerReceiver(this.mSystemDialogReceiver, this.mIntentFilter, 2);
            this.mIsRegisterSystemDialog = true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: unregisterSystemDialogReceiver, reason: merged with bridge method [inline-methods] */
    public void lambda$stop$1() {
        if (this.mIsRegisterSystemDialog && this.mSystemDialogReceiver != null) {
            VSlog.i(TAG, "unregisterSystemDialogReceiver");
            this.mContext.unregisterReceiver(this.mSystemDialogReceiver);
            this.mIsRegisterSystemDialog = false;
        }
    }

    class SystemDialogReceiver extends BroadcastReceiver {
        private static final String SYSTEM_DIALOG_REASON_HOME_KEY = "homekey";
        private static final String SYSTEM_DIALOG_REASON_KEY = "reason";
        private static final String SYSTEM_DIALOG_REASON_RECENT_APPS = "recentapps";

        SystemDialogReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (!intent.getAction().equals("android.intent.action.CLOSE_SYSTEM_DIALOGS")) {
                if (intent.getAction().equals(VivoLcmBrightnessController.ACTION_GESTURE_START)) {
                    VSlog.i(VivoLcmBrightnessController.TAG, "Recvice ACTION_GESTURE_START");
                    VivoLcmBrightnessController.this.setSceneState(268435456);
                    return;
                } else {
                    if (intent.getAction().equals(VivoLcmBrightnessController.ACTION_GESTURE_END)) {
                        VSlog.i(VivoLcmBrightnessController.TAG, "Recvice ACTION_GESTURE_END");
                        VivoLcmBrightnessController.this.setSceneState(VivoLcmBrightnessController.SCENE_GESTURE_END);
                        return;
                    }
                    return;
                }
            }
            String dialogType = intent.getStringExtra("reason");
            if (dialogType != null && dialogType.equals(SYSTEM_DIALOG_REASON_RECENT_APPS)) {
                synchronized (VivoLcmBrightnessController.this.mLock) {
                    if (VivoLcmBrightnessController.this.mIsHdrLayerPresent) {
                        VSlog.i(VivoLcmBrightnessController.TAG, "Recvice menukey when xdr on");
                        VivoLcmBrightnessController.this.setSceneState(1073741824);
                    }
                }
                return;
            }
            if (dialogType != null && dialogType.equals("homekey")) {
                synchronized (VivoLcmBrightnessController.this.mLock) {
                    if (VivoLcmBrightnessController.this.mIsHdrLayerPresent) {
                        VSlog.i(VivoLcmBrightnessController.TAG, "Recvice homekey when xdr on");
                        VivoLcmBrightnessController.this.setSceneState(Integer.MIN_VALUE);
                    }
                }
            }
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundPackageChanged(String name) {
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundActivityChanged(String name, int state) {
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onSplitModeChanged(boolean isSplitMode) {
        synchronized (this.mLock) {
            this.mSplitModeState = isSplitMode;
            VSlog.i(TAG, "onSplitModeChanged : " + this.mSplitModeState);
        }
    }
}
