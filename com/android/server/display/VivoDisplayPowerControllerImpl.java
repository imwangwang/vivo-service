package com.android.server.display;

import android.app.WallpaperManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.SensorManager;
import android.hardware.devicestate.DeviceStateManager;
import android.hardware.display.DisplayManagerInternal;
import android.hardware.display.VivoDisplayStateInternal;
import android.net.Uri;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerExecutor;
import android.os.IBinder;
import android.os.IRemoteCallback;
import android.os.PowerManagerInternal;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.FtFeature;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;
import com.android.internal.display.BrightnessSynchronizer;
import com.android.server.DisplayThread;
import com.android.server.LocalServices;
import com.android.server.display.brightness.VivoBrightnessPolicyService;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.common.utils.VivoDisplayEvent;
import com.android.server.policy.DeviceStateProviderImpl;
import com.android.server.policy.PhoneWindowManager;
import com.android.server.policy.WindowManagerPolicy;
import com.android.server.wm.VivoDragStateImpl;
import com.android.server.wm.WindowManagerInternal;
import com.android.server.wm.WindowManagerService;
import com.vivo.face.common.data.Constants;
import com.vivo.fingerprint.external.VSlog;
import com.vivo.sensor.brightness.cover.LightCoverTouchListener;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.sensor.implement.VivoSensorImpl;
import com.vivo.sensor.info.VivoSensorCallback;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.util.function.Consumer;

/* loaded from: classes.dex */
public class VivoDisplayPowerControllerImpl implements IVivoDisplayPowerController {
    public static final int COLOR_FADE_ANIMATION_DEFAULT = -2;
    public static final int COLOR_FADE_ANIMATION_FLIP = 4003;
    public static final int COLOR_FADE_ANIMATION_GLOBAL = 4000;
    public static final int COLOR_FADE_ANIMATION_HORIZONTAL = 4001;
    public static final int COLOR_FADE_ANIMATION_NONE = -1;
    public static final int COLOR_FADE_ANIMATION_VERTICAL = 4002;
    private static final int FLIP_KEYGUARD_AOD = 1;
    private static final int NORMAL_AOD = 0;
    private static final String TAG = "DisplayPowerControllerImpl";
    public static final int VIVO_WALLPAPER_ANIMATION_CLOSE = 0;
    public static final int VIVO_WALLPAPER_ANIMATION_OPEN = 1;
    public static final String VIVO_WALLPAPER_ANIMATION_SETTINGS = "vivo_wallpaper_animation_status";
    private static final boolean mSupportBrUnifiedMapping = FtFeature.isFeatureSupport("vivo.software.brightness.unified_mapping");
    private static final boolean mSupportBrightnessPolicy = FtFeature.isFeatureSupport("vivo.software.brightness.policy");
    private VivoBrightnessPolicyService mBrightnessPolicyService;
    private Handler mColorFadeHandler;
    private final Context mContext;
    private DisplayPowerController mDisplayPowerController;
    private final DisplayPowerProximityStateController mDisplayPowerProximityStateController;
    private IBinder mDisplayToken;
    private FingerprintDisplayController mFpDisplayController;
    private Handler mHandler;
    private boolean mIsFolded;
    private boolean mIsKeyguardHide;
    private boolean mIsRegisterWallpaperReceiver;
    private boolean mIsSecondDisplay;
    private boolean mIsStaticWallpaper;
    private boolean mIsTransitioning;
    private boolean mKeyguardOccluded;
    private boolean mLastIsDynamicWallpaper;
    private VivoLcmBrightnessController mLcmBrightnessController;
    private boolean mNeedChangeStateBecauseProximity;
    private DisplayManagerInternal.DisplayPowerRequest mPowerRequest;
    private DisplayPowerState mPowerState;
    private VivoDisplayStateInternal mVivoDisplayStateInternal;
    private VivoSensorImpl mVivoSensorImpl;
    private WallpaperManager mWallpaperManager;
    private WindowManagerInternal mWindowManagerInternal;
    private WindowManagerPolicy mWindowManagerPolicy;
    private boolean needChangeDoze;
    private int oldPolicy = -1;
    private boolean isFirstLux = false;
    private long mProximityPositiveTime = -1;
    private String accessibilityPkg = "com.google.android.marvin.talkback";
    private int mLoadLcmParamCount = 0;
    private boolean mNotifyLcmParamLoadSuccess = false;
    private float mLastHdrBrightness = 0.0f;
    private float mLastFinalBrightness = -2.0f;
    private float mLastSdrBrightness = -2.0f;
    private float mApparentBrightness = -1.0f;
    private final int KEYGUARD_GLOBAL_COLOR_FADE_DEFAULT = 0;
    private int mLastColorFadeStyle = -2;
    private boolean mLastKeyguardGlobalColorFade = false;
    private final String KEYGUARD_COLOR_FADE_GLOBAL = "vivo_keyguard_color_fade_global";
    private boolean mIsFunouchOS = "Funtouch".equals(FtBuild.getOsName());
    private BroadcastReceiver mWallPaperReceiver = new BroadcastReceiver() { // from class: com.android.server.display.VivoDisplayPowerControllerImpl.2
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            try {
                if (VivoDisplayPowerControllerImpl.this.mWallpaperManager == null) {
                    VivoDisplayPowerControllerImpl.this.mWallpaperManager = WallpaperManager.getInstance(VivoDisplayPowerControllerImpl.this.mContext);
                }
                if (VivoDisplayPowerControllerImpl.this.mWallpaperManager != null) {
                    boolean isStaticWallpaper = VivoDisplayPowerControllerImpl.this.mWallpaperManager.getWallpaperInfo() == null;
                    VSlog.i(VivoDisplayPowerControllerImpl.TAG, "isStaticWallpaper new:" + isStaticWallpaper + "; old:" + VivoDisplayPowerControllerImpl.this.mIsStaticWallpaper + ", received:" + intent);
                    if (!DeviceStateProviderImpl.mIsFoldPhone && isStaticWallpaper != VivoDisplayPowerControllerImpl.this.mIsStaticWallpaper) {
                        VivoDisplayPowerControllerImpl.this.mIsStaticWallpaper = isStaticWallpaper;
                        VivoDisplayPowerControllerImpl.this.handleSettingsChange(false);
                    }
                }
            } catch (Exception e) {
                VSlog.e(VivoDisplayPowerControllerImpl.TAG, "failed to update, mIsStaticWallpaper:" + VivoDisplayPowerControllerImpl.this.mIsStaticWallpaper, e);
            }
            if (DeviceStateProviderImpl.mIsFoldPhone) {
                VivoDisplayPowerControllerImpl.this.mMainDesk = PhoneWindowManager.getComponentNameForDisplay(VivoDisplayPowerControllerImpl.this.mContext, -2, 1073741825);
                VivoDisplayPowerControllerImpl.this.mMainLock = PhoneWindowManager.getComponentNameForDisplay(VivoDisplayPowerControllerImpl.this.mContext, -2, 1073741826);
                VivoDisplayPowerControllerImpl.this.mSecDesk = PhoneWindowManager.getComponentNameForDisplay(VivoDisplayPowerControllerImpl.this.mContext, -2, -2147483647);
                VivoDisplayPowerControllerImpl.this.mSecLock = PhoneWindowManager.getComponentNameForDisplay(VivoDisplayPowerControllerImpl.this.mContext, -2, -2147483646);
                VivoDisplayPowerControllerImpl.this.updateFoldtaticWallpaper();
            }
        }
    };
    private boolean mNeedChangeOff = true;
    private final String FACE_UNLOCK_OPEN = Constants.Setting.FACE_UNLOCK_KEYGUARD_ENABLED;
    private final String FACE_UNLOCK_KEEP_KEYGUARD = Constants.Setting.FACE_UNLOCK_KEYGUARD_KEEP;
    private final String KEYGUARD_NOT_ALLOW_SHADOW_COLORFADE = "vivo_keyguard_not_allow_shadow_colorfade";
    private boolean mIsFaceUnlockNotKeepKeyguard = false;
    private boolean mIsKeyguardAllowShadowColorFade = false;
    private boolean mIsUseShadowColorFade = false;
    private boolean colorFadeOffFlag = false;
    public VivoSensorCallback.DPCCallback mSensorDPCCallback = new VivoSensorCallback.DPCCallback() { // from class: com.android.server.display.VivoDisplayPowerControllerImpl.4
        public void registerLightCover() {
            VivoDisplayPowerControllerImpl.this.mWindowManagerPolicy = VivoDisplayPowerControllerImpl.this.mDisplayPowerController.mWindowManagerPolicy;
            WindowManagerService wms = ServiceManager.getService("window");
            wms.registerPointerEventListener(LightCoverTouchListener.getInstance(VivoDisplayPowerControllerImpl.this.mContext), 0);
        }

        public void updateVivoSensorState(int flag) {
            VSlog.d(VivoDisplayPowerControllerImpl.TAG, "updateVivoSensorState flag = " + flag);
            VivoDisplayPowerControllerImpl.this.mDisplayPowerController.sendUpdatePowerState();
        }

        public void updateBrightnessInfo(String changeBy) {
        }

        public void notifyFingerprintFloat(float brightness, int flag) {
            if (VivoDisplayPowerControllerImpl.this.mPowerRequest == null) {
                VSlog.d(VivoDisplayPowerControllerImpl.TAG, "waiting for initialization, notify fingerprint later.");
            } else if (VivoDisplayPowerControllerImpl.this.mFpDisplayController != null) {
                VivoDisplayPowerControllerImpl.this.mFpDisplayController.notifyFingerprintFloat(brightness, flag);
            }
        }

        public void updateInvisibleBrightness() {
            if (VivoDisplayPowerControllerImpl.this.mPowerState != null) {
                VivoDisplayPowerControllerImpl.this.mPowerState.updateInvisibleBrightness();
            }
        }
    };
    String mMainDesk = "";
    String mMainLock = "";
    String mSecDesk = "";
    String mSecLock = "";
    private DisplayManagerInternal mDisplayManagerInternal = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
    private PowerManagerInternal mPowerManagerInternal = (PowerManagerInternal) LocalServices.getService(PowerManagerInternal.class);

    public VivoDisplayPowerControllerImpl(SensorManager sensorManager, DisplayPowerController displaypowercontroller, Context context, Handler handler, IBinder displayToken) {
        boolean z = false;
        this.mContext = context;
        this.mDisplayPowerController = displaypowercontroller;
        this.mHandler = handler;
        this.mVivoSensorImpl = VivoSensorImpl.getInstance(context);
        this.mVivoSensorImpl.setDPCCallback(this.mSensorDPCCallback, this.mDisplayPowerController.mUniqueDisplayId);
        this.mDisplayPowerProximityStateController = displaypowercontroller.mDisplayPowerProximityStateController;
        this.mFpDisplayController = new FingerprintDisplayController(context, this.mHandler, this.mDisplayPowerController, this.mVivoSensorImpl);
        if (DeviceStateProviderImpl.mIsFlipPhone && "local:secondary".equals(this.mDisplayPowerController.mUniqueDisplayId)) {
            z = true;
        }
        this.mIsSecondDisplay = z;
        if (mSupportBrUnifiedMapping) {
            this.mLcmBrightnessController = new VivoLcmBrightnessController(displaypowercontroller, context, handler, displayToken);
        }
        if (VivoDisplayEvent.getDisplayIdByToken(displayToken) >= 0 && !SensorConfig.isRealLcmNitListExist(isUnfold())) {
            handleLcmParamConfig();
        }
        if (mSupportBrightnessPolicy) {
            this.mBrightnessPolicyService = VivoBrightnessPolicyService.getInstance(context);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleLcmParamConfig() {
        VSlog.d(TAG, "handleLcmParamConfig Enter");
        if (SensorConfig.supportUnifiedMapping()) {
            this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.display.VivoDisplayPowerControllerImpl.1
                @Override // java.lang.Runnable
                public void run() {
                    float[] realLcmNitList = VivoDisplayPowerControllerImpl.this.getBacklightNitsMap();
                    if (realLcmNitList == null) {
                        VivoDisplayPowerControllerImpl.this.mLoadLcmParamCount++;
                        if (VivoDisplayPowerControllerImpl.this.mLoadLcmParamCount < 200) {
                            VivoDisplayPowerControllerImpl.this.handleLcmParamConfig();
                            return;
                        }
                        return;
                    }
                    SensorConfig.setRealLcmNitList(realLcmNitList, VivoDisplayPowerControllerImpl.this.isUnfold());
                    SensorConfig.setSmoothThresholdNit(VivoDisplayPowerControllerImpl.this.getSmoothThresholdNit(), VivoDisplayPowerControllerImpl.this.isUnfold());
                    int displayId = VivoDisplayPowerControllerImpl.this.mDisplayPowerController.mLogicalDisplay.getDisplayIdLocked();
                    if (displayId == 0) {
                        SensorConfig.setDeviceState(VivoDisplayPowerControllerImpl.this.isUnfold());
                        float brightness = SensorConfig.nit2NitFloat(SensorConfig.lcm2nit(SensorConfig.algo2Lcm(VivoDisplayPowerControllerImpl.this.getBootBrightness())));
                        VivoDisplayPowerControllerImpl.this.mDisplayPowerController.mBlanker.requestDisplayState(displayId, 2, brightness, brightness);
                        VivoDisplayPowerControllerImpl.this.setBootTime();
                    }
                    VSlog.d(VivoDisplayPowerControllerImpl.TAG, "handleLcmParamConfig " + VivoDisplayPowerControllerImpl.this.mLoadLcmParamCount);
                }
            }, 10L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isUnfold() {
        if (!DeviceStateProviderImpl.mIsFlipPhone && !DeviceStateProviderImpl.mIsFoldPhone) {
            return false;
        }
        return !"local:secondary".equals(this.mDisplayPowerController.mUniqueDisplayId);
    }

    private boolean isLcmParamLoadSuccess() {
        if (!DeviceStateProviderImpl.mIsFlipPhone && !DeviceStateProviderImpl.mIsFoldPhone) {
            return SensorConfig.isRealLcmNitListExist(false);
        }
        if ("local:secondary".equals(this.mDisplayPowerController.mUniqueDisplayId)) {
            return SensorConfig.isRealLcmNitListExist(false);
        }
        return SensorConfig.isRealLcmNitListExist(true);
    }

    private void notifyLcmParamLoadSuccess() {
        if (!this.mNotifyLcmParamLoadSuccess) {
            if (this.mPowerState != null) {
                this.mPowerState.notifyLcmParamLoadSuccess();
            }
            if (this.mDisplayPowerController.mScreenBrightnessRampAnimator != null) {
                this.mDisplayPowerController.mScreenBrightnessRampAnimator.notifyLcmParamLoadSuccess();
            }
            this.mNotifyLcmParamLoadSuccess = true;
        }
    }

    public void setStateAndRequest(DisplayPowerState PowerState, DisplayManagerInternal.DisplayPowerRequest PowerRequest) {
        this.mPowerState = PowerState;
        this.mPowerRequest = PowerRequest;
        if (this.mLcmBrightnessController != null) {
            this.mLcmBrightnessController.setDisplayPowerState(this.mPowerState);
        }
        if (this.mFpDisplayController != null) {
            this.mFpDisplayController.setStateAndRequest(this.mPowerState, this.mPowerRequest);
        }
    }

    public void initialize() {
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("global_animation_color_fade_style"), false, this.mDisplayPowerController.mSettingsObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("vivo_keyguard_color_fade_global"), false, this.mDisplayPowerController.mSettingsObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("screen_brightness_float"), false, this.mDisplayPowerController.mSettingsObserver, -1);
        if (this.mIsSecondDisplay) {
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor("vivo_flip_keyguard_color_fade_global"), false, this.mDisplayPowerController.mSettingsObserver, -1);
        }
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(VIVO_WALLPAPER_ANIMATION_SETTINGS), false, this.mDisplayPowerController.mSettingsObserver, -1);
        if (this.mBrightnessPolicyService != null) {
            this.mBrightnessPolicyService.useNoteScreenBrightness(true);
        }
        if (this.mDisplayPowerController.mColorFadeEnabled) {
            IntentFilter filter = new IntentFilter();
            filter.addAction("android.intent.action.BOOT_COMPLETED");
            filter.addAction("android.intent.action.WALLPAPER_CHANGED");
            if (DeviceStateProviderImpl.mIsFoldPhone) {
                filter.addAction("vivo.intent.action.WALLPAPER_CHANGED_FOLD");
            }
            filter.setPriority(1000);
            this.mContext.registerReceiver(this.mWallPaperReceiver, filter, null, this.mHandler, 2);
            this.mIsRegisterWallpaperReceiver = true;
        }
        if (DeviceStateProviderImpl.mIsFoldPhone) {
            this.mMainDesk = PhoneWindowManager.getComponentNameForDisplay(this.mContext, -2, 1073741825);
            this.mMainLock = PhoneWindowManager.getComponentNameForDisplay(this.mContext, -2, 1073741826);
            this.mSecDesk = PhoneWindowManager.getComponentNameForDisplay(this.mContext, -2, -2147483647);
            this.mSecLock = PhoneWindowManager.getComponentNameForDisplay(this.mContext, -2, -2147483646);
            registerDeviceStateListener();
            updateFoldtaticWallpaper();
        }
        if (!this.mIsFunouchOS) {
            Settings.System.putIntForUser(this.mContext.getContentResolver(), "vivo_keyguard_not_allow_shadow_colorfade", 0, -2);
        }
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(Constants.Setting.FACE_UNLOCK_KEYGUARD_ENABLED), false, this.mDisplayPowerController.mSettingsObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(Constants.Setting.FACE_UNLOCK_KEYGUARD_KEEP), false, this.mDisplayPowerController.mSettingsObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("vivo_keyguard_not_allow_shadow_colorfade"), false, this.mDisplayPowerController.mSettingsObserver, -1);
        updateFaceUnlockSettings();
        updateKeyguardAllowShadowColorFade();
        handleSettingsChange(false);
    }

    public boolean isDozeOrSuspendMode(int displayId) {
        return false;
    }

    public void setIsScreenOnAnimation(boolean screenOnAnimation) {
        this.mPowerState.setIsScreenOnAnimation(screenOnAnimation);
    }

    public void dismissColorFadeForDoze() {
        if ((DeviceStateProviderImpl.mIsFoldPhone || DeviceStateProviderImpl.mIsFlipPhone) && this.mDisplayPowerController.mIsInTransition) {
            if (this.mVivoDisplayStateInternal == null) {
                this.mVivoDisplayStateInternal = (VivoDisplayStateInternal) LocalServices.getService(VivoDisplayStateInternal.class);
            }
            if (this.mVivoDisplayStateInternal != null && this.mNeedChangeOff) {
                this.mNeedChangeOff = false;
                this.mVivoDisplayStateInternal.getVivoDisplayStateHandler().post(new Runnable() { // from class: com.android.server.display.VivoDisplayPowerControllerImpl.3
                    @Override // java.lang.Runnable
                    public void run() {
                        VSlog.d(VivoDisplayPowerControllerImpl.TAG, "setOverrideDisplayState OFF because of device state changed");
                        int pendingDeviceState = VivoDisplayPowerControllerImpl.this.mDisplayManagerInternal.getDisplayDeviceState();
                        if (pendingDeviceState == 0 || pendingDeviceState == 104 || pendingDeviceState == 105 || pendingDeviceState == 106) {
                            VivoDisplayPowerControllerImpl.this.needChangeDoze = true;
                            VivoDisplayPowerControllerImpl.this.mDisplayPowerController.sendUpdatePowerState();
                        }
                        VivoDisplayPowerControllerImpl.this.mDisplayPowerController.setAodDisplayState(1);
                        VivoDisplayPowerControllerImpl.this.mNeedChangeOff = true;
                    }
                });
            }
        }
    }

    public boolean getNeedChangeDoze() {
        return this.needChangeDoze;
    }

    public void clearNeedChangeDoze() {
        this.needChangeDoze = false;
    }

    public void handleSettingsChange(boolean forceUpdate) {
        int colorFadeStyle;
        int i;
        if (this.mWindowManagerPolicy == null) {
            this.mWindowManagerPolicy = this.mDisplayPowerController.mWindowManagerPolicy;
        }
        boolean isKeyguardAodOpen = this.mWindowManagerPolicy.getKeyguardAodOpen();
        boolean isKeyguardShowingAndNotOccluded = this.mWindowManagerPolicy.isKeyguardShowingAndNotOccluded();
        if (isKeyguardAodOpen && !this.mIsSecondDisplay && !this.mKeyguardOccluded) {
            colorFadeStyle = 4003;
        } else if (this.mIsTransitioning) {
            colorFadeStyle = 4000;
        } else if (this.mIsSecondDisplay && getFlipKeyguardNightOpen()) {
            colorFadeStyle = 4003;
        } else if (this.mIsSecondDisplay && getFlipKeyguardNightOpenWithoutRotation() && getDisplayRotation(this.mDisplayPowerController.mLogicalDisplay.getDisplayIdLocked()) != 0) {
            colorFadeStyle = 4000;
        } else {
            colorFadeStyle = getColorFadeStyleSetting();
        }
        if (this.mDisplayPowerController.mColorFadeEnabled && (this.mDisplayPowerController.mColorFadeOnAnimator.isStarted() || this.mDisplayPowerController.mColorFadeOffAnimator.isStarted())) {
            return;
        }
        boolean isDynamicWallpaper = getDynamicWallpaperSetting();
        boolean isDynamicWallpaperChanged = this.mLastIsDynamicWallpaper != isDynamicWallpaper;
        boolean isUseShadowAnimation = isUseShadowAnimation();
        boolean isShawAnimationChanged = this.mIsUseShadowColorFade != isUseShadowAnimation;
        boolean colorFadeStyleChanged = colorFadeStyle != this.mLastColorFadeStyle;
        boolean keyguardColorFadeGlobal = Settings.System.getIntForUser(this.mContext.getContentResolver(), "vivo_keyguard_color_fade_global", 0, -2) == 1;
        boolean keyguardColorFadeGlobalChanged = this.mLastKeyguardGlobalColorFade != keyguardColorFadeGlobal;
        if (this.mDisplayPowerController.mColorFadeEnabled) {
            if (colorFadeStyleChanged || forceUpdate || keyguardColorFadeGlobalChanged || isDynamicWallpaperChanged || isShawAnimationChanged) {
                this.mLastColorFadeStyle = colorFadeStyle;
                this.mLastKeyguardGlobalColorFade = keyguardColorFadeGlobal;
                this.mLastIsDynamicWallpaper = isDynamicWallpaper;
                this.mIsUseShadowColorFade = isUseShadowAnimation;
                switch (colorFadeStyle) {
                    case -1:
                        DisplayPowerController.COLOR_FADE_ON_ANIMATION_DURATION_MILLIS = 0;
                        DisplayPowerController.COLOR_FADE_OFF_ANIMATION_DURATION_MILLIS = 0;
                        break;
                    case 4000:
                        if (this.mWindowManagerInternal == null) {
                            this.mWindowManagerInternal = (WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class);
                        }
                        if (this.mIsKeyguardHide || this.mKeyguardOccluded || !keyguardColorFadeGlobal) {
                            if (this.mWindowManagerInternal != null && this.mWindowManagerInternal.getRunningPhysicalDisplayChangedAnim() && !this.mDisplayPowerController.mWindowManagerPolicy.isKeyguardShowingAndNotOccluded()) {
                                DisplayPowerController.COLOR_FADE_ON_ANIMATION_DURATION_MILLIS = 600;
                                i = VivoDragStateImpl.VIEW_DURATION;
                            } else {
                                i = VivoDragStateImpl.VIEW_DURATION;
                                DisplayPowerController.COLOR_FADE_ON_ANIMATION_DURATION_MILLIS = VivoDragStateImpl.VIEW_DURATION;
                            }
                            DisplayPowerController.COLOR_FADE_OFF_ANIMATION_DURATION_MILLIS = i;
                        } else {
                            DisplayPowerController.COLOR_FADE_ON_ANIMATION_DURATION_MILLIS = 0;
                            DisplayPowerController.COLOR_FADE_OFF_ANIMATION_DURATION_MILLIS = 500;
                        }
                        if (isDynamicWallpaper && !this.mIsTransitioning) {
                            DisplayPowerController.COLOR_FADE_ON_ANIMATION_DURATION_MILLIS = 0;
                        }
                        if (this.mWindowManagerInternal != null && this.mWindowManagerInternal.getRunningPhysicalDisplayChangedAnim() && !this.mDisplayPowerController.mWindowManagerPolicy.isKeyguardShowingAndNotOccluded()) {
                            this.mDisplayPowerController.mColorFadeOnAnimator.setInterpolator(new PathInterpolator(0.0f, 0.0f, 1.0f, 1.0f));
                            break;
                        } else {
                            this.mDisplayPowerController.mColorFadeOnAnimator.setInterpolator(new LinearInterpolator());
                            this.mDisplayPowerController.mColorFadeOffAnimator.setInterpolator(new LinearInterpolator());
                            break;
                        }
                        break;
                    case 4001:
                        DisplayPowerController.COLOR_FADE_ON_ANIMATION_DURATION_MILLIS = 500;
                        DisplayPowerController.COLOR_FADE_OFF_ANIMATION_DURATION_MILLIS = 500;
                        if (isDynamicWallpaper) {
                            DisplayPowerController.COLOR_FADE_ON_ANIMATION_DURATION_MILLIS = 0;
                        }
                        this.mDisplayPowerController.mColorFadeOnAnimator.setInterpolator(new LinearInterpolator());
                        this.mDisplayPowerController.mColorFadeOffAnimator.setInterpolator(new LinearInterpolator());
                        break;
                    case 4002:
                        DisplayPowerController.COLOR_FADE_ON_ANIMATION_DURATION_MILLIS = 500;
                        DisplayPowerController.COLOR_FADE_OFF_ANIMATION_DURATION_MILLIS = VivoDragStateImpl.VIEW_DURATION;
                        if (isDynamicWallpaper) {
                            DisplayPowerController.COLOR_FADE_ON_ANIMATION_DURATION_MILLIS = 0;
                        }
                        this.mDisplayPowerController.mColorFadeOnAnimator.setInterpolator(new LinearInterpolator());
                        this.mDisplayPowerController.mColorFadeOffAnimator.setInterpolator(new LinearInterpolator());
                        break;
                    case 4003:
                        DisplayPowerController.COLOR_FADE_ON_ANIMATION_DURATION_MILLIS = 0;
                        DisplayPowerController.COLOR_FADE_OFF_ANIMATION_DURATION_MILLIS = 2000;
                        this.mDisplayPowerController.mColorFadeOnAnimator.setInterpolator(new PathInterpolator(0.17f, 0.17f, 0.67f, 1.0f));
                        this.mDisplayPowerController.mColorFadeOffAnimator.setInterpolator(new PathInterpolator(0.17f, 0.17f, 0.5f, 1.0f));
                        if (isKeyguardAodOpen && !this.mIsSecondDisplay) {
                            int keyguardNewaodAnimtime = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "vivo_keyguard_newaod_animtime", 2000, -2);
                            if (keyguardNewaodAnimtime < 0) {
                                VSlog.e(TAG, "Invalid animtime from settings: " + keyguardNewaodAnimtime + ", use default value " + DisplayPowerController.COLOR_FADE_OFF_ANIMATION_DURATION_MILLIS);
                            } else {
                                DisplayPowerController.COLOR_FADE_OFF_ANIMATION_DURATION_MILLIS = keyguardNewaodAnimtime;
                            }
                            this.mDisplayPowerController.mColorFadeOffAnimator.setInterpolator(new PathInterpolator(1.0f, 0.0f, 1.0f, 0.0f));
                            break;
                        }
                        break;
                }
                if (!this.mIsSecondDisplay && Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "vivo_keyguard_aod_type", -1, -2) == 2) {
                    VSlog.i(TAG, "screen on animation set to 0");
                    DisplayPowerController.COLOR_FADE_ON_ANIMATION_DURATION_MILLIS = 0;
                }
                this.mDisplayPowerController.mColorFadeOnAnimator.setDuration(DisplayPowerController.COLOR_FADE_ON_ANIMATION_DURATION_MILLIS);
                this.mDisplayPowerController.mColorFadeOffAnimator.setDuration(DisplayPowerController.COLOR_FADE_OFF_ANIMATION_DURATION_MILLIS);
                this.mPowerState.setColorFadeStyle(colorFadeStyle);
                this.mPowerState.setKeyguardColorFadeGlobal(keyguardColorFadeGlobal);
                this.mPowerState.setInStaticWallpaper(this.mIsUseShadowColorFade);
                if (this.mIsSecondDisplay && colorFadeStyleChanged) {
                    if (colorFadeStyle == 4003) {
                        setShowAnimationKeyguardToAod(1);
                    } else {
                        setShowAnimationKeyguardToAod(0);
                    }
                }
                VSlog.d(TAG, "handleSettingsChange colorFadeStyle = " + colorFadeStyle + ", mIsKeyguardHide = " + this.mIsKeyguardHide + ", mKeyguardOccluded = " + this.mKeyguardOccluded + ", keyguardColorFadeGlobal = " + keyguardColorFadeGlobal + ", display uniqueId = " + this.mDisplayPowerController.mUniqueDisplayId + ", isDynamicWallpaper = " + isDynamicWallpaper + ", isStaticWallpaper = " + this.mIsUseShadowColorFade + ", isKeyguardAodOpen = " + isKeyguardAodOpen + ", isKeyguardShowingAndNotOccluded = " + isKeyguardShowingAndNotOccluded + ", mIsTransitioning = " + this.mIsTransitioning + ", FlipKeyguardNightOpen:" + getFlipKeyguardNightOpen() + ", COLOR_FADE_OFF_ANIMATION_DURATION_MILLIS:" + DisplayPowerController.COLOR_FADE_OFF_ANIMATION_DURATION_MILLIS + ", COLOR_FADE_ON_ANIMATION_DURATION_MILLIS:" + DisplayPowerController.COLOR_FADE_ON_ANIMATION_DURATION_MILLIS);
            }
        }
    }

    private void updateFaceUnlockSettings() {
        boolean z = false;
        if (Settings.Secure.getIntForUser(this.mContext.getContentResolver(), Constants.Setting.FACE_UNLOCK_KEYGUARD_ENABLED, 0, -2) == 1 && Settings.Secure.getIntForUser(this.mContext.getContentResolver(), Constants.Setting.FACE_UNLOCK_KEYGUARD_KEEP, 1, -2) == 0) {
            z = true;
        }
        boolean isFaceUnlockNotKeepKeyguard = z;
        if (this.mIsFaceUnlockNotKeepKeyguard != isFaceUnlockNotKeepKeyguard) {
            this.mIsFaceUnlockNotKeepKeyguard = isFaceUnlockNotKeepKeyguard;
            vivo.util.VSlog.d(TAG, "FaceUnlockNotKeepKeyguard changed = " + this.mIsKeyguardAllowShadowColorFade);
        }
    }

    private void updateKeyguardAllowShadowColorFade() {
        boolean isKeyguardAllowShadowColorFade = Settings.System.getIntForUser(this.mContext.getContentResolver(), "vivo_keyguard_not_allow_shadow_colorfade", 1, -2) == 0;
        if (this.mIsKeyguardAllowShadowColorFade != isKeyguardAllowShadowColorFade) {
            this.mIsKeyguardAllowShadowColorFade = isKeyguardAllowShadowColorFade;
            vivo.util.VSlog.d(TAG, "KeyguardAllowShadowColorFade changed = " + this.mIsKeyguardAllowShadowColorFade);
        }
    }

    private boolean isUseShadowAnimation() {
        return this.mIsStaticWallpaper && this.mLastColorFadeStyle == 4000 && !this.mIsFaceUnlockNotKeepKeyguard && this.mIsKeyguardAllowShadowColorFade && !this.mIsTransitioning;
    }

    public void updateSettings(Uri uri) {
        if (uri.equals(Settings.Secure.getUriFor(Constants.Setting.FACE_UNLOCK_KEYGUARD_ENABLED)) || uri.equals(Settings.Secure.getUriFor(Constants.Setting.FACE_UNLOCK_KEYGUARD_KEEP))) {
            updateFaceUnlockSettings();
        }
        if (uri.equals(Settings.System.getUriFor("vivo_keyguard_not_allow_shadow_colorfade"))) {
            updateKeyguardAllowShadowColorFade();
        }
    }

    private int getColorFadeStyleSetting() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), "global_animation_color_fade_style", -1, -2);
    }

    private boolean getDynamicWallpaperSetting() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VIVO_WALLPAPER_ANIMATION_SETTINGS, 0, -2) == 1;
    }

    public void resetColorFadeForOn() {
        this.mDisplayPowerController.mPowerState.setColorFadeLevel(1.0f);
        this.colorFadeOffFlag = false;
    }

    public void setColorFadeOffFlag(boolean flag) {
        this.colorFadeOffFlag = flag;
    }

    public boolean getColorFadeOffFlag() {
        return this.colorFadeOffFlag;
    }

    public void dummy() {
    }

    public boolean getNeedChangeStateBecauseProximity() {
        return this.mNeedChangeStateBecauseProximity;
    }

    public void setNeedChangeStateBecauseProximity(boolean needChange) {
        this.mNeedChangeStateBecauseProximity = needChange;
    }

    public int getColorFadeStyle() {
        return this.mLastColorFadeStyle;
    }

    public void faceBlockScreenOn(boolean block) {
        this.mPowerState.faceBlockScreenOn(block);
    }

    public void updateDisplayStateByProx(int state) {
        if (shouldDisableProx()) {
            this.mDisplayPowerProximityStateController.setProximitySensorEnabled(false);
        } else {
            this.mDisplayPowerProximityStateController.setProximitySensorEnabled(true);
            if (state != 1 && state != 3 && state != 4) {
                updateProxStateWhenScreenOn();
            } else {
                updateProxStateWhenScreenOff();
            }
        }
        if (shouldSendNegativeState()) {
            if (!"power-ignore".equals(this.mPowerManagerInternal.getDetails())) {
                this.mPowerManagerInternal.setWakeDetails("sendOnProximityNegativeWithWakelock");
            }
            this.mDisplayPowerProximityStateController.mScreenOffBecauseOfProximity = false;
            this.mDisplayPowerProximityStateController.sendOnProximityNegativeWithWakelock();
            this.mNeedChangeStateBecauseProximity = true;
        }
    }

    private boolean shouldDisableProx() {
        if (!this.mPowerRequest.useProximitySensor && !waitingForProxFar()) {
            return true;
        }
        return false;
    }

    private boolean waitingForProxFar() {
        if (this.mDisplayPowerProximityStateController.mWaitingForNegativeProximity && isProxNear()) {
            return true;
        }
        return false;
    }

    private boolean isProxNear() {
        return this.mDisplayPowerProximityStateController.mProximity == 1 || (this.mDisplayPowerProximityStateController.mProximity == -1 && this.mDisplayPowerProximityStateController.mPendingProximity == 1);
    }

    private void updateProxStateWhenScreenOn() {
        this.mDisplayPowerProximityStateController.mWaitingForNegativeProximity = false;
        if (this.mDisplayPowerProximityStateController.mProximity == 1) {
            if (this.mDisplayPowerProximityStateController.mScreenOffBecauseOfProximity) {
                sendProxNearAfterWakeKey();
                return;
            } else {
                firstProxNear();
                return;
            }
        }
        sendProxFarAfterWakeKey();
    }

    private void sendProxNearAfterWakeKey() {
        if (SensorConfig.getCallingState() != 0) {
            this.mDisplayPowerProximityStateController.mProximity = -1;
        }
    }

    private void firstProxNear() {
        if (this.mDisplayPowerProximityStateController.isPowerKeyWakeUp) {
            return;
        }
        this.mDisplayPowerProximityStateController.mScreenOffBecauseOfProximity = true;
        if (SensorConfig.getCallingState() != 0) {
            this.mPowerRequest.policy = 0;
        }
        this.mDisplayPowerProximityStateController.sendOnProximityPositiveWithWakelock();
    }

    private void sendProxFarAfterWakeKey() {
        if (!this.mDisplayPowerProximityStateController.mScreenOffBecauseOfProximity && 1 == SensorConfig.getCallingState()) {
            this.mDisplayPowerProximityStateController.mScreenOffBecauseOfProximity = true;
        }
    }

    private void updateProxStateWhenScreenOff() {
        if (this.mDisplayPowerProximityStateController.mWaitingForNegativeProximity) {
            if (this.mDisplayPowerProximityStateController.mProximity == 1) {
                return;
            }
            if (this.mDisplayPowerProximityStateController.mProximity == -1 && this.mDisplayPowerProximityStateController.mPendingProximity == 1) {
                return;
            }
        }
        this.mDisplayPowerProximityStateController.mWaitingForNegativeProximity = false;
        if (this.mDisplayPowerProximityStateController.mProximity == 1) {
            this.mDisplayPowerProximityStateController.mScreenOffBecauseOfProximity = true;
        } else if (this.mDisplayPowerProximityStateController.mScreenOffBecauseOfProximity) {
            this.mDisplayPowerProximityStateController.mProximity = -1;
        }
    }

    private boolean shouldSendNegativeState() {
        if (this.mDisplayPowerProximityStateController.mScreenOffBecauseOfProximity) {
            return this.mDisplayPowerProximityStateController.mProximity != 1 || this.mDisplayPowerProximityStateController.isPowerKeyWakeUp;
        }
        return false;
    }

    public boolean ConvertState() {
        return SensorConfig.getCallingState() == 0 || this.mPowerRequest.useProximitySensor;
    }

    public int changeProxWhenWakekey(DisplayPowerState mPowerState, int mProximity) {
        if (this.mDisplayPowerProximityStateController.isPowerKeyWakeUp) {
            if (mProximity == 1) {
                mProximity = -1;
            }
            this.mDisplayPowerProximityStateController.isPowerKeyWakeUp = false;
        }
        return mProximity;
    }

    public void notifyScreenState(int state) {
        if (this.mVivoSensorImpl != null) {
            this.mVivoSensorImpl.notifyScreenState(state);
        }
    }

    public boolean debounceProxFarDisplayOff() {
        if (this.mDisplayPowerProximityStateController.mProximity == 0) {
            if (this.mPowerRequest.policy == 0 || isPolicyDoze()) {
                return true;
            }
            return false;
        }
        return false;
    }

    private boolean isPolicyDoze() {
        if (this.mPowerRequest.policy == 1) {
            return this.mPowerRequest.dozeScreenState == 1 || this.mPowerRequest.dozeScreenState == 4 || this.mPowerRequest.dozeScreenState == 3;
        }
        return false;
    }

    public boolean debounceProxNearDisplayOff() {
        return this.mPowerRequest.policy == 0 && this.mDisplayPowerProximityStateController.mProximity == 1;
    }

    public float getOverrideBrightness(float brightnessState, boolean override) {
        return this.mVivoSensorImpl.getOverrideBrightness(brightnessState, override);
    }

    public boolean changeUseAutoBrightness(boolean useAutoBrightness) {
        return this.mVivoSensorImpl.changeUseAutoBrightness(useAutoBrightness);
    }

    public void setLightSensorEnabled(boolean enabled) {
        this.mVivoSensorImpl.setLightSensorEnabled(enabled);
        if (enabled) {
            this.isFirstLux = true;
        }
    }

    public float getManualBrightness(float brightnessState) {
        return this.mVivoSensorImpl.getManualBrightness(brightnessState);
    }

    public float getAutoBrightness() {
        return this.mVivoSensorImpl.getAutoBrightness();
    }

    public void setAutoBrightnessCallback() {
        if (this.mVivoSensorImpl != null) {
            this.mVivoSensorImpl.setDPCCallback(this.mSensorDPCCallback, this.mDisplayPowerController.mUniqueDisplayId);
        }
    }

    public void animateScreenBrightnessImpl(int state, float brightnessState, DisplayPowerState mPowerState, boolean slowChange) {
        if (SensorConfig.supportUnifiedMapping()) {
            if (!isLcmParamLoadSuccess() && this.mLoadLcmParamCount < 200) {
                VSlog.i(TAG, "load lcm params not completed");
                return;
            }
            notifyLcmParamLoadSuccess();
        }
        float sdrBrightness = mPowerState.getSdrScreenBrightness();
        float currtentApparentBrightness = this.mVivoSensorImpl.getAnimateBrightness(brightnessState, state, slowChange, this.mPowerRequest);
        int rate = this.mVivoSensorImpl.getAnimateRate(state, slowChange);
        float finalBrightness = currtentApparentBrightness;
        if (!SensorConfig.useLcmSmooth()) {
            finalBrightness = VivoSensorImpl.getInstance(this.mContext).getBrightnessInvisible(currtentApparentBrightness, this.mDisplayPowerController.mLogicalDisplay.getDisplayIdLocked());
        }
        if (rate < 0 && brightnessState > 0.0f) {
            VSlog.i(TAG, "waiting first lux, don't set brightness");
            return;
        }
        if (SensorConfig.supportNit() && !SensorConfig.useLcmSmooth()) {
            currtentApparentBrightness = SensorConfig.nit2NitFloat(SensorConfig.lcm2nit(SensorConfig.algo2Lcm(currtentApparentBrightness)));
            sdrBrightness = SensorConfig.nit2NitFloat(SensorConfig.lcm2nit(SensorConfig.algo2Lcm(sdrBrightness)));
            finalBrightness = SensorConfig.nit2NitFloat(SensorConfig.lcm2nit(SensorConfig.algo2Lcm(finalBrightness)));
        }
        if (SensorConfig.supportUnifiedMapping()) {
            onBrightnessChanged(finalBrightness);
            finalBrightness = getHdrBrightnessValue();
            sdrBrightness = getSdrBrightnessValue();
            if (needSetBrightness(currtentApparentBrightness, finalBrightness, sdrBrightness)) {
                int brightnessSrc = getBrightnessSource();
                boolean hbmAdjust = (this.mLastHdrBrightness > SensorConfig.getMaxNormalNitFloat() || finalBrightness > SensorConfig.getMaxNormalNitFloat()) && brightnessSrc != 1;
                this.mDisplayPowerController.mScreenBrightnessRampAnimator.setLcmInfo(getRampSpeed() != 0, hbmAdjust);
                this.mDisplayPowerController.mScreenBrightnessRampAnimator.setBrightnessSource(brightnessSrc);
            }
            if (!BrightnessSynchronizer.floatEquals(this.mLastHdrBrightness, finalBrightness)) {
                this.mLastHdrBrightness = finalBrightness;
            }
            rate = getRampSpeed() == 0 ? rate : getRampSpeed();
        }
        if (needSetBrightness(currtentApparentBrightness, finalBrightness, sdrBrightness)) {
            this.mLastFinalBrightness = finalBrightness;
            this.mLastSdrBrightness = sdrBrightness;
            this.mApparentBrightness = currtentApparentBrightness;
            VSlog.i(TAG, "animateScreenBrightnessImpl origin brightness = " + brightnessState + "; apparentBrightness = " + this.mApparentBrightness + "; rate = " + rate + "; state = " + state + "; slowChange = " + slowChange + "; finalBrightness = " + finalBrightness + "; sdrBrightness = " + sdrBrightness);
            if (SensorConfig.supportNit() && !SensorConfig.useLcmSmooth()) {
                this.mDisplayPowerController.mScreenBrightnessRampAnimator.setApparentTarget(this.mApparentBrightness, this.mApparentBrightness);
            }
            this.mDisplayPowerController.animateScreenBrightness(finalBrightness, sdrBrightness, rate * 1.0f, true);
        }
    }

    private boolean needSetBrightness(float apparent, float finalbrightness, float sdrBrightness) {
        if (!BrightnessSynchronizer.floatEquals(apparent, this.mApparentBrightness) || !BrightnessSynchronizer.floatEquals(this.mLastFinalBrightness, finalbrightness) || !BrightnessSynchronizer.floatEquals(this.mLastSdrBrightness, sdrBrightness)) {
            return true;
        }
        return false;
    }

    public float getApparentBrightness() {
        return this.mApparentBrightness;
    }

    public void setPositiveDelayTime(long time) {
        int mTempPositiveDelaytime;
        int callingState = SensorConfig.getCallingState();
        if (this.mPowerState.getScreenState() == 1) {
            mTempPositiveDelaytime = 0;
        } else if (callingState != 0 && 1 != callingState) {
            mTempPositiveDelaytime = SensorConfig.getCallingDebounceTime();
        } else {
            mTempPositiveDelaytime = SensorConfig.getAppDebounceTime();
        }
        if (callingState != 0 && 1 != callingState) {
            this.mProximityPositiveTime = mTempPositiveDelaytime + time;
            setPendingProximityDebounceTime(mTempPositiveDelaytime + time);
        } else if (VivoSensorImpl.appShouldDelayProx()) {
            setPendingProximityDebounceTime(mTempPositiveDelaytime + time);
        } else {
            setPendingProximityDebounceTime(time);
        }
    }

    public void setNegtiveDelayTime(int proximity, long time) {
        long now = SystemClock.uptimeMillis();
        if (SensorConfig.getCallingState() != 0 && proximity == 1 && now >= this.mProximityPositiveTime && now - this.mProximityPositiveTime < 100) {
            setPendingProximityDebounceTime(100 + time);
        } else {
            setPendingProximityDebounceTime(time);
        }
    }

    public void setPendingProximityDebounceTime(long debounceTime) {
        this.mDisplayPowerProximityStateController.mPendingProximityDebounceTime = debounceTime;
    }

    public float getBootBrightness() {
        return SensorConfig.getBootBrightness();
    }

    public void setBootTime() {
        this.mVivoSensorImpl.setBootTime();
    }

    public boolean isNeedSetBarProgress() {
        try {
            String changeBy = Settings.System.getStringForUser(this.mContext.getContentResolver(), "screen_brightness_change_by", -2);
            String adjChangeBy = Settings.System.getStringForUser(this.mContext.getContentResolver(), "brightness_adj_change_by", -2);
            float brightness = Settings.System.getFloatForUser(this.mContext.getContentResolver(), "screen_brightness_float", 0.4f, -2);
            float adj = Settings.System.getFloatForUser(this.mContext.getContentResolver(), "vivo_screen_auto_brightness_adj", 0.0f, -2);
            if (changeBy == null || adjChangeBy == null) {
                return true;
            }
            float oldAdj = VivoSensorImpl.getInstance(this.mContext).float2Adj(brightness);
            if ((!(changeBy.equals(VivoPermissionUtils.OS_PKG) && adjChangeBy.equals(VivoPermissionUtils.OS_PKG)) && BrightnessSynchronizer.floatEquals(oldAdj, adj)) || VivoSensorImpl.getInstance(this.mContext).switchFlipIndependentBr()) {
                return true;
            }
            return changeBy.equals(this.accessibilityPkg);
        } catch (Exception e) {
            VSlog.i(TAG, "SettingsObserver failed");
            return true;
        }
    }

    public void onAnimateScreenBrightness(float target, float rate) {
        if (this.mFpDisplayController != null) {
            this.mFpDisplayController.onAnimateScreenBrightness(target, rate);
        }
    }

    public boolean shouldSetScreenState(int state) {
        if (this.mFpDisplayController != null) {
            return this.mFpDisplayController.shouldSetScreenState(state);
        }
        return true;
    }

    public void dismissColorFadeIfNeed() {
        if (this.mFpDisplayController != null) {
            this.mFpDisplayController.dismissColorFadeIfNeed();
        }
    }

    public void prepareDisplay() {
        if (this.mFpDisplayController != null) {
            this.mFpDisplayController.prepareDisplay();
        }
    }

    public void updateDisplay() {
        if (this.mFpDisplayController != null) {
            this.mFpDisplayController.updateDisplay();
        }
    }

    public void setScreenStateWithoutNotify(int state) {
        if (this.mFpDisplayController != null) {
            this.mFpDisplayController.setScreenStateWithoutNotify(state);
        }
    }

    public void unlockFastSetBrightness(int displayId) {
        if (this.mFpDisplayController != null) {
            this.mFpDisplayController.unlockFastSetBrightness(displayId);
        }
    }

    public void setIsTransitioning(boolean isTransitioning) {
        if (this.mIsTransitioning != isTransitioning && DeviceStateProviderImpl.mIsFoldPhone) {
            if (this.mDisplayPowerController != null) {
                this.mDisplayPowerController.notifyTransitioning(isTransitioning);
            }
            this.mIsTransitioning = isTransitioning;
            handleSettingsChange(true);
        }
    }

    public boolean getIsTransitioning() {
        return this.mIsTransitioning;
    }

    public void onKeyguardLockChanged() {
        if (this.mWindowManagerInternal == null) {
            this.mWindowManagerInternal = (WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class);
        }
        if (this.mWindowManagerInternal != null && !this.mWindowManagerInternal.isKeyguardShowingAndNotOccluded()) {
            this.mIsKeyguardHide = true;
            handleSettingsChange(true);
        }
    }

    public void setOccluded(boolean occluded) {
        if (this.mKeyguardOccluded != occluded) {
            VSlog.i(TAG, "mKeyguardOccluded change begin, current:" + this.mKeyguardOccluded + ", pending:" + occluded);
            this.mKeyguardOccluded = occluded;
            handleSettingsChange(true);
        }
    }

    public void setKeyguardHide(boolean keyguardHide) {
        if (this.mIsKeyguardHide != keyguardHide) {
            this.mIsKeyguardHide = keyguardHide;
            handleSettingsChange(true);
            if (this.mDisplayPowerController != null && this.mDisplayPowerController.mPowerState != null && this.mDisplayPowerController.mPowerState.mColorFade != null) {
                this.mDisplayPowerController.mPowerState.mColorFade.setKeyguardHide(keyguardHide);
            }
        }
    }

    public boolean getFlipKeyguardNightOpen() {
        return getFlipKeyguardNightOpenWithoutRotation() && getDisplayRotation(this.mDisplayPowerController.mLogicalDisplay.getDisplayIdLocked()) == 0;
    }

    private boolean getFlipKeyguardNightOpenWithoutRotation() {
        if (DeviceStateProviderImpl.mIsFlipPhone) {
            return (this.mDisplayManagerInternal.getDeviceState() == 0 || this.mDisplayManagerInternal.getDeviceState() == 104 || this.mDisplayManagerInternal.getDeviceState() == 105) && this.mDisplayManagerInternal.getDisplayDeviceState() != 1 && Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "vivo_flip_keyguard_color_fade_global", 0, -2) == 0;
        }
        return false;
    }

    private int getDisplayRotation(int displayId) {
        if (this.mDisplayManagerInternal.getDisplayInfo(displayId) != null) {
            return this.mDisplayManagerInternal.getDisplayInfo(displayId).rotation;
        }
        return 0;
    }

    private void setShowAnimationKeyguardToAod(int state) {
        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "nightpearl_show_animation_keyguard_aod", state, -2);
    }

    public void onDisplayChanged(IBinder token, int width, int height) {
        if (this.mLcmBrightnessController != null) {
            this.mLcmBrightnessController.onDisplayChanged(token, width, height);
        }
    }

    public void onBrightnessChanged(float brightness) {
        if (this.mLcmBrightnessController != null) {
            this.mLcmBrightnessController.onBrightnessChanged(brightness);
        }
    }

    public int getBrightnessSource() {
        if (this.mLcmBrightnessController != null) {
            return this.mLcmBrightnessController.getBrightnessSource();
        }
        return 0;
    }

    public float getHdrBrightnessValue() {
        if (this.mLcmBrightnessController != null) {
            return this.mLcmBrightnessController.getHdrBrightnessValue();
        }
        return -1.0f;
    }

    public float getSdrBrightnessValue() {
        if (this.mLcmBrightnessController != null) {
            return this.mLcmBrightnessController.getSdrBrightnessValue();
        }
        return -1.0f;
    }

    public int getRampSpeed() {
        if (this.mLcmBrightnessController != null) {
            return this.mLcmBrightnessController.getRampSpeed();
        }
        return 0;
    }

    public float getSmoothThresholdNit() {
        if (this.mLcmBrightnessController != null) {
            return this.mLcmBrightnessController.getSmoothThresholdNit();
        }
        return 0.0f;
    }

    public float[] getBacklightNitsMap() {
        if (this.mLcmBrightnessController != null) {
            return this.mLcmBrightnessController.getBacklightNitsMap();
        }
        return null;
    }

    public void stop() {
        if (this.mLcmBrightnessController != null) {
            this.mLcmBrightnessController.stop();
        }
        if (this.mIsRegisterWallpaperReceiver) {
            this.mContext.unregisterReceiver(this.mWallPaperReceiver);
            this.mIsRegisterWallpaperReceiver = false;
        }
    }

    public void setDisplayBrightnessLocked(int from, float brightness) {
        if (this.mLcmBrightnessController != null) {
            this.mLcmBrightnessController.setDisplayBrightnessLocked(from, brightness);
        }
    }

    public void registerHdrSdrRatioCallback(IRemoteCallback callBack) {
        if (this.mLcmBrightnessController != null) {
            this.mLcmBrightnessController.registerHdrSdrRatioCallback(callBack);
        }
    }

    public void unregisterHdrSdrRatioCallback(IRemoteCallback callBack) {
        if (this.mLcmBrightnessController != null) {
            this.mLcmBrightnessController.unregisterHdrSdrRatioCallback(callBack);
        }
    }

    public void setCaptureDisplayState(int state) {
        if (this.mLcmBrightnessController != null) {
            this.mLcmBrightnessController.setCaptureDisplayState(state);
        }
    }

    public void noteScreenBrightnessChanged(float screenBrightness) {
        if (mSupportBrightnessPolicy && this.mBrightnessPolicyService != null) {
            this.mBrightnessPolicyService.noteScreenBrightnessChanged(screenBrightness);
        }
    }

    private void registerDeviceStateListener() {
        DeviceStateManager deviceStateManager = (DeviceStateManager) this.mContext.getSystemService(DeviceStateManager.class);
        deviceStateManager.registerCallback(new HandlerExecutor(DisplayThread.getHandler()), new DeviceStateManager.FoldStateListener(this.mContext, new Consumer() { // from class: com.android.server.display.VivoDisplayPowerControllerImpl$$ExternalSyntheticLambda0
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$registerDeviceStateListener$0((Boolean) obj);
            }
        }));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$registerDeviceStateListener$0(Boolean folded) {
        setDeviceFolded(folded.booleanValue());
    }

    private void setDeviceFolded(boolean folded) {
        if (this.mIsFolded != folded) {
            this.mIsFolded = folded;
            updateFoldtaticWallpaper();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFoldtaticWallpaper() {
        boolean isStaticWallpaper;
        if (this.mIsFolded) {
            if ("com.android.systemui/.ImageWallpaper".equals(this.mSecDesk) && "com.android.systemui/.ImageWallpaper".equals(this.mSecLock)) {
                isStaticWallpaper = true;
            } else {
                isStaticWallpaper = false;
            }
        } else if ("com.android.systemui/.ImageWallpaper".equals(this.mMainDesk) && "com.android.systemui/.ImageWallpaper".equals(this.mMainLock)) {
            isStaticWallpaper = true;
        } else {
            isStaticWallpaper = false;
        }
        if (this.mIsStaticWallpaper != isStaticWallpaper) {
            vivo.util.VSlog.d(TAG, "folded = " + this.mIsFolded + ", istaticwallpaper = " + isStaticWallpaper);
            this.mIsStaticWallpaper = isStaticWallpaper;
            handleSettingsChange(false);
        }
    }
}
