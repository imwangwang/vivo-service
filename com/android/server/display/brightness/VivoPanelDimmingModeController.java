package com.android.server.display.brightness;

import android.app.ActivityManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.ContentObserver;
import android.hardware.devicestate.DeviceState;
import android.hardware.devicestate.DeviceStateManager;
import android.os.Binder;
import android.os.Handler;
import android.os.HandlerExecutor;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.provider.Settings;
import com.android.server.display.brightness.sre.VivoLcmSre;
import com.android.server.display.common.callback.IBrightnessCallback;
import com.android.server.display.common.callback.ILowPowerCallback;
import com.android.server.display.common.callback.IPeakStateCallback;
import com.android.server.display.common.callback.IPowerStateCallback;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.LcmSensorManager;
import com.android.server.display.common.utils.VivoBrightness;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.display.common.utils.VivoLowPower;
import com.android.server.display.common.utils.VivoPowerState;
import com.vivo.services.rms.display.GlobalConfigs;
import com.vivo.services.rms.display.RefreshRateAdjuster;
import com.vivo.services.rms.display.SceneManager;
import java.util.function.Supplier;
import vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoPanelDimmingModeController implements IBrightnessCallback, ILowPowerCallback, IPowerStateCallback, IPeakStateCallback {
    private static final String DC_DIMMING_PWM_SAVED_SETTING = "vivo_dc_dimming_pwm_saved_state";
    private static final String DC_DIMMING_PWM_SETTING = "vivo_dc_dimming_pwm_state";
    private static final String DC_PULSE_SETTING_KEY = "vivo_dc_18_pulse_state";
    private static final String DC_PULSE_SETTING_SAVED_KEY = "vivo_dc_18_pulse_saved_state";
    private static final int DEVICE_STATE_FOLDED = 0;
    private static final int DEVICE_STATE_UNFOLDED = 1;
    private static final int MSG_ACQUIRE_FIX_FPS = 6;
    private static int MSG_DELAY_TIME = 0;
    private static final int MSG_RELEASE_FIX_FPS = 7;
    private static final int MSG_SET_DRIVER_DC_DIMMING_PWM = 5;
    private static final int MSG_SET_DRIVER_PULSE_VALUE = 0;
    private static final int MSG_SET_DRIVER_VALUE_AT_ONCE = 4;
    private static final int MSG_SET_NOTIFY_GAMMA_UPDATE = 3;
    private static final int MSG_SET_SETTING_DC_DIMMING_PWM = 2;
    private static final int MSG_SET_SETTING_PULSE_VALUE = 1;
    private static int PANNEL_GAMMA_NOTIFY_COMMAND = 0;
    private static int PANNEL_GAMMA_QUERY_COMMAND = 0;
    private static final int POWER_SAVE_MODE = 2;
    private static final int PRIMARY_DISPLAY_ID = 0;
    private static final int SECONDARY_DISPLAY_ID = 1;
    private static int SWITCH_POINT_DELTA = 0;
    static final String TAG = "VivoPanelDimmingModeController";
    private static final String VIVO_POWER_SAVE_SETTING = "power_save_type";
    private static volatile boolean mChangePulseSettingByPowerSave;
    private static volatile boolean mChangePwmSettingByPowerSave;
    private static int mCurrentDisplay;
    private static volatile boolean mDcDimmingPwmSettingState;
    private static int mDcPulseSwitchPoint;
    private static boolean mDcPulseSwitchState;
    private static volatile boolean mNotifyPanelUpdated;
    private static int mPeakState;
    private static volatile boolean mRecordDcDimmingPwmSettingState;
    private static volatile boolean mRecordDcPulseSettingState;
    private static boolean mSupportDcPulseSettingV2;
    private static volatile boolean mSupportWriteToDriverAtPowerOff;
    private static volatile boolean mWriteValueToDriverAtPowerOff;
    private ContentObserver mContentObserver;
    private Context mContext;
    private Supplier<IVivoDispColorAdapter> mIVivoDispColorService;
    private long mRefreshRateHandle = -1;
    private HandlerThread mThread;
    private PanelDimmingModeControllerHandler mThreadHandler;
    private IVivoDispColorAdapter mVinfDispColor;
    private VivoLowPower mVivoLowPower;
    private static volatile VivoPanelDimmingModeController mPanelDimmingModeController = null;
    private static boolean mDcPulseSettingState = false;
    private static int mCurrentBacklightLevel = 0;
    private static int mCurrentBrightnessNit = 0;
    private static volatile boolean mDcPulseActualState = false;
    private static volatile boolean mPowerSaveState = false;
    private static int mCurrentHdrBrightnessNit = 0;
    private static boolean mSupportDcPulseSetting = LcmFeature.mSupportDcPulseSetting;

    static {
        mDcPulseSwitchState = LcmFeature.mDcPulseSwitchPoint > 0;
        SWITCH_POINT_DELTA = 4;
        mDcPulseSwitchPoint = LcmFeature.mDcPulseSwitchPoint + SWITCH_POINT_DELTA;
        MSG_DELAY_TIME = 500;
        mRecordDcPulseSettingState = false;
        mChangePulseSettingByPowerSave = false;
        mDcDimmingPwmSettingState = false;
        mRecordDcDimmingPwmSettingState = false;
        mChangePwmSettingByPowerSave = false;
        mCurrentDisplay = 0;
        mNotifyPanelUpdated = false;
        mPeakState = 0;
        mSupportWriteToDriverAtPowerOff = LcmFeature.mInteractiveSpecialId >= 0;
        mWriteValueToDriverAtPowerOff = false;
        PANNEL_GAMMA_NOTIFY_COMMAND = 12;
        PANNEL_GAMMA_QUERY_COMMAND = 13;
        mSupportDcPulseSettingV2 = LcmFeature.mSupportDcPulseSettingV2;
    }

    private VivoPanelDimmingModeController(Context context) {
        this.mVivoLowPower = null;
        this.mIVivoDispColorService = null;
        this.mVinfDispColor = null;
        VSlog.d(TAG, "VivoPanelDimmingModeController init");
        this.mContext = context.getApplicationContext();
        startThread();
        getEventObserver();
        String panelName = VivoLcmUtils.getLcmPanelName();
        if (panelName != null && panelName.equals(LcmFeature.mDcPulseSwitchSkipPanel)) {
            mDcPulseSwitchState = false;
            VSlog.d(TAG, "Change switch state supporting to " + mDcPulseSwitchState);
        }
        if (mDcPulseSwitchState) {
            VivoBrightness.registerBrightnessListener(this);
        }
        mRecordDcPulseSettingState = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "vivo_dc_18_pulse_saved_state", 0, -2) == 1;
        mRecordDcDimmingPwmSettingState = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "vivo_dc_dimming_pwm_saved_state", 0, -2) == 1;
        initExpandState();
        VivoPowerState.getInstance(context);
        VivoPowerState.registerPowerListener(this);
        onDcPulseSettingChanged();
        if (LcmFeature.mInteractiveWithPowerSave) {
            if (!LcmProperty.mOverSeas) {
                mPowerSaveState = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "power_save_type", 0, -2) == 2;
            } else {
                this.mVivoLowPower = VivoLowPower.getInstance(this.mContext);
                if (this.mVivoLowPower != null) {
                    VivoLowPower.registerLowPowerListener(this);
                }
            }
        }
        if (LcmFeature.mDcPulseDisabledByPeak) {
            VivoBrightness.registerPeakStateListener(this);
        }
        this.mIVivoDispColorService = new VintfHalCache();
        if (this.mIVivoDispColorService != null) {
            this.mVinfDispColor = this.mIVivoDispColorService.get();
        } else {
            VSlog.d(TAG, "mIVivoDispColorService == null");
        }
        onDcDimmingPwmSettingChanged();
        VSlog.d(TAG, "switch supporting state " + mDcPulseSwitchState + ", switch point " + mDcPulseSwitchPoint + ", interactive special id " + LcmFeature.mInteractiveSpecialId + " setting state " + mDcPulseSettingState + ", recording state " + mRecordDcPulseSettingState + ", mSupportDcPulseSettingV2: " + mSupportDcPulseSettingV2);
    }

    private void getEventObserver() {
        ContentResolver cr = this.mContext.getContentResolver();
        this.mContentObserver = new ContentObserver(null) { // from class: com.android.server.display.brightness.VivoPanelDimmingModeController.1
            /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
            /* JADX WARN: Removed duplicated region for block: B:20:0x0055  */
            @Override // android.database.ContentObserver
            /*
                Code decompiled incorrectly, please refer to instructions dump.
                To view partially-correct code enable 'Show inconsistent code' option in preferences
            */
            public void onChange(boolean r4, android.net.Uri r5) {
                /*
                    r3 = this;
                    super.onChange(r4, r5)
                    if (r5 != 0) goto L7
                    r0 = 0
                    goto Lb
                L7:
                    java.lang.String r0 = r5.getLastPathSegment()
                Lb:
                    java.lang.StringBuilder r1 = new java.lang.StringBuilder
                    r1.<init>()
                    java.lang.String r2 = "setting "
                    java.lang.StringBuilder r1 = r1.append(r2)
                    java.lang.StringBuilder r1 = r1.append(r0)
                    java.lang.String r2 = " changed"
                    java.lang.StringBuilder r1 = r1.append(r2)
                    java.lang.String r1 = r1.toString()
                    java.lang.String r2 = "VivoPanelDimmingModeController"
                    vivo.util.VSlog.d(r2, r1)
                    if (r0 == 0) goto L6c
                    int r1 = r0.hashCode()
                    switch(r1) {
                        case -245918400: goto L4a;
                        case -244485271: goto L3f;
                        case 658091522: goto L34;
                        default: goto L33;
                    }
                L33:
                    goto L55
                L34:
                    java.lang.String r1 = "power_save_type"
                    boolean r1 = r0.equals(r1)
                    if (r1 == 0) goto L33
                    r1 = 1
                    goto L56
                L3f:
                    java.lang.String r1 = "vivo_dc_dimming_pwm_state"
                    boolean r1 = r0.equals(r1)
                    if (r1 == 0) goto L33
                    r1 = 2
                    goto L56
                L4a:
                    java.lang.String r1 = "vivo_dc_18_pulse_state"
                    boolean r1 = r0.equals(r1)
                    if (r1 == 0) goto L33
                    r1 = 0
                    goto L56
                L55:
                    r1 = -1
                L56:
                    switch(r1) {
                        case 0: goto L66;
                        case 1: goto L60;
                        case 2: goto L5a;
                        default: goto L59;
                    }
                L59:
                    goto L6c
                L5a:
                    com.android.server.display.brightness.VivoPanelDimmingModeController r1 = com.android.server.display.brightness.VivoPanelDimmingModeController.this
                    com.android.server.display.brightness.VivoPanelDimmingModeController.m887$$Nest$monDcDimmingPwmSettingChanged(r1)
                    goto L6c
                L60:
                    com.android.server.display.brightness.VivoPanelDimmingModeController r1 = com.android.server.display.brightness.VivoPanelDimmingModeController.this
                    com.android.server.display.brightness.VivoPanelDimmingModeController.m889$$Nest$monPowerSaveTypeChanged(r1)
                    goto L6c
                L66:
                    com.android.server.display.brightness.VivoPanelDimmingModeController r1 = com.android.server.display.brightness.VivoPanelDimmingModeController.this
                    com.android.server.display.brightness.VivoPanelDimmingModeController.m888$$Nest$monDcPulseSettingChanged(r1)
                L6c:
                    return
                */
                throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.brightness.VivoPanelDimmingModeController.AnonymousClass1.onChange(boolean, android.net.Uri):void");
            }
        };
        if (this.mContentObserver != null) {
            cr.registerContentObserver(Settings.Secure.getUriFor("vivo_dc_18_pulse_state"), false, this.mContentObserver, -2);
            if (LcmFeature.mInteractiveWithPowerSave && !LcmProperty.mOverSeas) {
                cr.registerContentObserver(Settings.System.getUriFor("power_save_type"), false, this.mContentObserver, -2);
            }
            if (LcmFeature.mSupportDcDimmingPwm) {
                cr.registerContentObserver(Settings.Secure.getUriFor("vivo_dc_dimming_pwm_state"), false, this.mContentObserver, -2);
            }
        }
    }

    public static VivoPanelDimmingModeController getInstance(Context context) {
        if (mPanelDimmingModeController == null) {
            synchronized (VivoPanelDimmingModeController.class) {
                if (mPanelDimmingModeController == null) {
                    mPanelDimmingModeController = new VivoPanelDimmingModeController(context);
                }
            }
        }
        return mPanelDimmingModeController;
    }

    public static synchronized VivoPanelDimmingModeController getExistInstance() {
        return mPanelDimmingModeController;
    }

    private void recordSettingState(boolean z) {
        if (z) {
            mRecordDcPulseSettingState = mDcPulseSettingState;
            Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "vivo_dc_18_pulse_saved_state", mRecordDcPulseSettingState ? 1 : 0, ActivityManager.getCurrentUser());
            mRecordDcDimmingPwmSettingState = mDcDimmingPwmSettingState;
            Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "vivo_dc_dimming_pwm_saved_state", mRecordDcDimmingPwmSettingState ? 1 : 0, ActivityManager.getCurrentUser());
            VSlog.d(TAG, "get rcording dcPulseSettingState value " + mRecordDcPulseSettingState + ", dcDimmingPwmSettingState value " + mRecordDcDimmingPwmSettingState);
        }
    }

    @Override // com.android.server.display.common.callback.ILowPowerCallback
    public void onLowPowerChanged(int lowPowerLevel) {
        boolean state = this.mVivoLowPower.getLowPowerEnable();
        VSlog.d(TAG, "onLowPowerChanged lowPowerLevel=" + lowPowerLevel + " LowPower=" + state);
        if (state != mPowerSaveState) {
            mPowerSaveState = state;
            recordSettingState(mPowerSaveState);
            if (this.mThreadHandler != null) {
                this.mThreadHandler.sendEmptyMessage(2);
            }
            if (mSupportDcPulseSettingV2) {
                return;
            }
            updateDcPulseState(1, 0);
        }
    }

    @Override // com.android.server.display.common.callback.ILowPowerCallback
    public void onBatteryLevelChanged(int batteryLevel) {
    }

    @Override // com.android.server.display.common.callback.ILowPowerCallback
    public void onBatteryTemperatureChanged(int batteryTemperature) {
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onPowerSaveTypeChanged() {
        boolean powerSaveState = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "power_save_type", 0, -2) == 2;
        if (powerSaveState == mPowerSaveState) {
            return;
        }
        mPowerSaveState = powerSaveState;
        VSlog.d(TAG, "Power save state is changed to " + mPowerSaveState);
        recordSettingState(mPowerSaveState);
        if (this.mThreadHandler != null) {
            this.mThreadHandler.sendEmptyMessage(2);
        }
        if (mSupportDcPulseSettingV2) {
            return;
        }
        updateDcPulseState(1, 0);
    }

    private void startThread() {
        this.mThread = new HandlerThread(TAG);
        if (this.mThread != null) {
            this.mThread.start();
            this.mThreadHandler = new PanelDimmingModeControllerHandler(this.mThread.getLooper());
        }
    }

    public void onDestroy() {
        if (this.mThread != null) {
            this.mThread.quitSafely();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setDcPulseValueToSetting() {
        int i = 0;
        if (!mPowerSaveState && mRecordDcPulseSettingState) {
            i = 1;
        }
        int settingValue = i;
        if (!mPowerSaveState) {
            int promotionState = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "vivo_disable_promotion_state", 1, -2);
            if (1 != promotionState) {
                settingValue = 0;
            }
            VSlog.d(TAG, "motion state " + promotionState + ", set pulse state to " + settingValue);
        }
        if (settingValue != mDcPulseSettingState) {
            mChangePulseSettingByPowerSave = true;
            VSlog.d(TAG, "Set pulse setting to " + settingValue + ", power save state " + mPowerSaveState);
            Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "vivo_dc_18_pulse_state", settingValue, ActivityManager.getCurrentUser());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyGammaUpdate() {
        if (this.mVinfDispColor != null) {
            try {
                int ret = this.mVinfDispColor.testFunc(PANNEL_GAMMA_QUERY_COMMAND);
                if (1 != ret) {
                    VSlog.d(TAG, "Ready to notify gamma updating.");
                    this.mVinfDispColor.testFunc(PANNEL_GAMMA_NOTIFY_COMMAND);
                } else {
                    mNotifyPanelUpdated = true;
                }
            } catch (Exception e) {
                VSlog.d(TAG, "Failed to notify gamma updating, e " + e);
            }
        }
    }

    private boolean getDcPulseValueForDriver() {
        boolean state = false;
        if (!mDcPulseSettingState) {
            return false;
        }
        if (!mDcPulseSwitchState || (mCurrentBrightnessNit <= mDcPulseSwitchPoint && mCurrentHdrBrightnessNit <= mDcPulseSwitchPoint)) {
            state = true;
        }
        if (LcmFeature.mDcPulseDisabledByPeak && mPeakState == 1) {
            VSlog.d(TAG, "Peak state is on, change state to false");
            return false;
        }
        return state;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setDcPulseValueToDriver(int msgType) {
        boolean dcPulseState = getDcPulseValueForDriver();
        if (dcPulseState != mDcPulseActualState) {
            if (updateValueToDriverAtOnce(msgType)) {
                writeDcPulseValueToDriver(dcPulseState);
                return;
            } else {
                mWriteValueToDriverAtPowerOff = true;
                VSlog.d(TAG, "Keep actual state " + mDcPulseActualState + ", change it to " + dcPulseState + " next time.");
                return;
            }
        }
        VSlog.d(TAG, "Actual state is not changed, value " + mDcPulseActualState);
    }

    private void setFullPwmStateForSf(boolean state) {
        IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeBoolean(state);
            try {
                try {
                    flinger.transact(LcmContext.SURFACE_FLINGER_TRANSACTION_SET_FULL_PWM_STATE, data, null, 0);
                } catch (Exception e) {
                    VSlog.e(TAG, "Failed to set full pwm state by binder");
                }
            } finally {
                data.recycle();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setDcDimmingPwmValueToSetting() {
        int i = 0;
        if (!mPowerSaveState && mRecordDcDimmingPwmSettingState) {
            i = 1;
        }
        int PwmSettingValue = i;
        boolean z = mDcDimmingPwmSettingState;
        VSlog.d(TAG, "PwmSettingValue = " + PwmSettingValue + ", PwmOldValue = " + mDcDimmingPwmSettingState);
        if (PwmSettingValue != z) {
            mChangePwmSettingByPowerSave = true;
            VSlog.d(TAG, "Set pwm setting to " + PwmSettingValue + ", power save state " + mPowerSaveState);
            Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "vivo_dc_dimming_pwm_state", PwmSettingValue, ActivityManager.getCurrentUser());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setDcDimmingPwmValueToDriver() {
        String dcDimmingPwmValue = "switch_pwm_high=" + (mDcDimmingPwmSettingState ? "1" : "0");
        VSlog.d(TAG, "Write " + dcDimmingPwmValue + " to driver");
        VivoLcmUtils.writeKernelNode(LcmContext.LCM_PANEL_INFO_PATH, dcDimmingPwmValue);
    }

    private void writeDcPulseValueToDriver(boolean state) {
        mDcPulseActualState = state;
        setFullPwmStateForSf(state);
        String dcPulseValue = "dc_pulse=" + (mDcPulseActualState ? "1" : "0");
        VSlog.d(TAG, "Write " + dcPulseValue + " to driver, brightness nit " + mCurrentBrightnessNit + ", hdr nit " + mCurrentHdrBrightnessNit);
        VivoLcmUtils.writeKernelNode(LcmContext.LCM_PANEL_INFO_PATH, dcPulseValue);
        if (LcmContext.mIsFoldable) {
            VivoLcmUtils.writeKernelNode(LcmContext.LCM_PANEL1_INFO_PATH, dcPulseValue);
        }
    }

    private boolean updateValueToDriverAtOnce(int msgType) {
        return (mSupportWriteToDriverAtPowerOff && mCurrentDisplay == LcmFeature.mInteractiveSpecialId && msgType != 4) ? false : true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onDcPulseSettingChanged() {
        if (mSupportDcPulseSettingV2) {
            VSlog.d(TAG, "SupportDcPulseSettingV2, ignore onDcPulseSettingChanged");
            return;
        }
        mDcPulseSettingState = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "vivo_dc_18_pulse_state", 0, -2) == 1;
        int i = 0;
        if (mChangePulseSettingByPowerSave) {
            VSlog.d(TAG, "pulse setting setted to " + (mDcPulseSettingState ? 1 : 0) + " as power save state changed " + mPowerSaveState);
            mChangePulseSettingByPowerSave = false;
        } else {
            recordSettingState(mPowerSaveState);
            i = 4;
            VSlog.d(TAG, "pulse setting changed to " + (mDcPulseSettingState ? 1 : 0) + " as setting changed");
        }
        if (LcmFeature.mSupportESS2) {
            VivoEssService.getInstance(this.mContext).setEssFunctionState(mDcPulseSettingState);
        }
        updateDcPulseState(i, 0);
        if (mCurrentDisplay == LcmFeature.mDcPulseDisplayId && !mNotifyPanelUpdated) {
            processMsg(3);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onDcDimmingPwmSettingChanged() {
        boolean z = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "vivo_dc_dimming_pwm_state", 0, -2) == 1;
        if (z == mDcDimmingPwmSettingState) {
            return;
        }
        mDcDimmingPwmSettingState = z;
        if (mChangePwmSettingByPowerSave) {
            VSlog.d(TAG, "pwm setting setted to " + (mDcDimmingPwmSettingState ? 1 : 0) + " as power save mode changed " + mPowerSaveState);
            mChangePwmSettingByPowerSave = false;
        } else {
            recordSettingState(mPowerSaveState);
        }
        if (this.mThreadHandler != null) {
            if (z) {
                this.mThreadHandler.sendEmptyMessageDelayed(5, 200L);
                if (GlobalConfigs.isFeatureSupported()) {
                    this.mThreadHandler.sendEmptyMessage(6);
                    return;
                } else {
                    this.mThreadHandler.sendEmptyMessageDelayed(6, 500L);
                    return;
                }
            }
            this.mThreadHandler.sendEmptyMessage(5);
            this.mThreadHandler.sendEmptyMessage(7);
        }
    }

    private class PanelDimmingModeControllerHandler extends Handler {
        public PanelDimmingModeControllerHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 0:
                    VivoPanelDimmingModeController.this.setDcPulseValueToDriver(msg.what);
                    break;
                case 1:
                    VivoPanelDimmingModeController.this.setDcPulseValueToSetting();
                    break;
                case 2:
                    VivoPanelDimmingModeController.this.setDcDimmingPwmValueToSetting();
                    break;
                case 3:
                    VivoPanelDimmingModeController.this.notifyGammaUpdate();
                    break;
                case 4:
                    VivoPanelDimmingModeController.mWriteValueToDriverAtPowerOff = false;
                    VivoPanelDimmingModeController.this.setDcPulseValueToDriver(msg.what);
                    break;
                case 5:
                    VivoPanelDimmingModeController.this.setDcDimmingPwmValueToDriver();
                    break;
                case 6:
                    VivoPanelDimmingModeController.this.acquireRefreshRate(LcmFeature.mFixRefreshRateByPwm);
                    break;
                case 7:
                    VivoPanelDimmingModeController.this.releaseRefreshRate();
                    break;
            }
        }
    }

    private void updateDcPulseState(int msgType, int delayTime) {
        int actalDelayTime = delayTime;
        VivoLcmSre sre = VivoLcmSre.getExistInstance();
        boolean updateToDriverAtOnce = updateValueToDriverAtOnce(msgType);
        if (sre != null && updateToDriverAtOnce) {
            int pulseLevel = getDcPulseValueForDriver() ? 18 : -1;
            int hbmLevel = sre.getHbmLevel(0);
            if (pulseLevel > 0 && hbmLevel > 0) {
                actalDelayTime = updateToDriverAtOnce ? 1500 : actalDelayTime;
                VSlog.d(TAG, "change delay time to " + actalDelayTime + " for sre");
            }
            sre.onPulseLevelChanged(pulseLevel);
        }
        if (this.mThreadHandler != null) {
            if (this.mThreadHandler.hasMessages(msgType)) {
                this.mThreadHandler.removeMessages(msgType);
            }
            if (actalDelayTime > 0) {
                this.mThreadHandler.sendEmptyMessageDelayed(msgType, actalDelayTime);
            } else {
                this.mThreadHandler.sendEmptyMessage(msgType);
            }
        }
    }

    private void processMsg(int msgType) {
        if (this.mThreadHandler != null) {
            if (this.mThreadHandler.hasMessages(msgType)) {
                this.mThreadHandler.removeMessages(msgType);
            }
            this.mThreadHandler.sendEmptyMessage(msgType);
        }
    }

    private int getUpdateDcPulseStateDelayTime() {
        if (!mDcPulseSettingState || mDcPulseActualState) {
            return 0;
        }
        return MSG_DELAY_TIME;
    }

    @Override // com.android.server.display.common.callback.IBrightnessCallback
    public void onBrightnessChanged(int display, int brightness) {
        if (mDcPulseSwitchState && brightness != mCurrentBacklightLevel) {
            mCurrentBacklightLevel = brightness;
            mCurrentBrightnessNit = LcmSensorManager.lcm2nit(mCurrentBacklightLevel);
            int delayTime = getUpdateDcPulseStateDelayTime();
            if (mDcPulseSettingState) {
                VSlog.d(TAG, "onBrightnessChanged normal brightness nit " + mCurrentBrightnessNit + ", level " + mCurrentBacklightLevel + ", time " + delayTime);
            }
            updateDcPulseState(0, delayTime);
        }
    }

    @Override // com.android.server.display.common.callback.IBrightnessCallback
    public void onBrightnessNitChanged(int display, double nits) {
        onBrightnessNitChanged((int) nits);
    }

    public void onBrightnessNitChanged(int nits) {
        if (mDcPulseSwitchState && nits != mCurrentHdrBrightnessNit) {
            mCurrentHdrBrightnessNit = nits;
            int delayTime = getUpdateDcPulseStateDelayTime();
            if (mDcPulseSettingState) {
                VSlog.d(TAG, "onBrightnessNitChanged nit " + mCurrentHdrBrightnessNit + ", time " + delayTime);
            }
            updateDcPulseState(0, delayTime);
        }
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onPowerOn() {
        VSlog.d(TAG, "PowerOn event, display id " + mCurrentDisplay);
        if (mCurrentDisplay == LcmFeature.mDcPulseDisplayId && !mNotifyPanelUpdated) {
            processMsg(3);
        }
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onPowerOff() {
        VSlog.d(TAG, "PowerOff event, display id " + mCurrentDisplay + ", update state " + mWriteValueToDriverAtPowerOff);
        if (mWriteValueToDriverAtPowerOff) {
            updateDcPulseState(4, 0);
        }
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onScreenStatusChanged(Context context, Intent intent) {
    }

    private void initExpandState() {
        DeviceStateManager dm;
        if (LcmContext.mIsFlip || LcmContext.mIsFoldable) {
            VSlog.d(TAG, "mIsFlip " + LcmContext.mIsFlip);
            if (this.mContext != null && (dm = (DeviceStateManager) this.mContext.getSystemService(DeviceStateManager.class)) != null && this.mThreadHandler != null) {
                dm.registerCallback(new HandlerExecutor(this.mThreadHandler), new ExpandStateCallback());
            }
        }
    }

    private final class ExpandStateCallback implements DeviceStateManager.DeviceStateCallback {
        private ExpandStateCallback() {
        }

        public void onDeviceStateChanged(DeviceState state) {
        }

        public void onFoldStatusChanged(int state) {
            if (1 == state) {
                VivoPanelDimmingModeController.mCurrentDisplay = 0;
            } else if (state == 0) {
                VivoPanelDimmingModeController.mCurrentDisplay = 1;
            }
            VSlog.d(VivoPanelDimmingModeController.TAG, "onFoldStatusChanged " + state + ", active display " + VivoPanelDimmingModeController.mCurrentDisplay);
        }
    }

    private static class VintfHalCache implements Supplier<IVivoDispColorAdapter>, IBinder.DeathRecipient {
        private IBinder mBinder;
        private IVivoDispColorAdapter mInstance;

        private VintfHalCache() {
            this.mInstance = null;
            this.mBinder = null;
        }

        @Override // java.util.function.Supplier
        public synchronized IVivoDispColorAdapter get() {
            if (this.mInstance == null) {
                this.mBinder = Binder.allowBlocking(ServiceManager.getService("vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter/default"));
                if (this.mBinder != null) {
                    this.mInstance = IVivoDispColorAdapter.Stub.asInterface(this.mBinder);
                    try {
                        this.mBinder.linkToDeath(this, 0);
                    } catch (RemoteException e) {
                        VSlog.e(VivoPanelDimmingModeController.TAG, "Unable to register DeathRecipient for " + this.mInstance);
                    }
                } else {
                    VSlog.d(VivoPanelDimmingModeController.TAG, "IVivoDispColorAdapter binder == null");
                }
            }
            return this.mInstance;
        }

        @Override // android.os.IBinder.DeathRecipient
        public synchronized void binderDied() {
            this.mInstance = null;
            if (this.mBinder != null) {
                this.mBinder.unlinkToDeath(this, 0);
            }
        }
    }

    @Override // com.android.server.display.common.callback.IPeakStateCallback
    public void onPeakStateChanged(int display, int peakState) {
        if (display >= 2 || display < 0) {
            VSlog.d(TAG, "Invalid display id " + display);
        } else if (mPeakState != peakState) {
            mPeakState = peakState;
            VSlog.d(TAG, "display " + display + " peak state is changed to " + mPeakState);
            updateDcPulseState(0, 0);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void acquireRefreshRate(int rate) {
        if (this.mRefreshRateHandle < 0 && rate > 0) {
            VSlog.d(TAG, "request DcPwmBrightness RefreshRate:" + rate);
            this.mRefreshRateHandle = RefreshRateAdjuster.getInstance().acquireRefreshRate(SceneManager.FIX_RATE_SCENE, "DcPwmBrightness", -1, 0, rate, 0, 0, 0, 100, 0, 0, Process.myPid(), 0);
            if (this.mRefreshRateHandle < 0) {
                VSlog.d(TAG, "acquireRefreshRate fail");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void releaseRefreshRate() {
        if (this.mRefreshRateHandle > 0) {
            RefreshRateAdjuster.getInstance().releaseRefreshRate(this.mRefreshRateHandle);
            this.mRefreshRateHandle = -1L;
        }
    }
}
