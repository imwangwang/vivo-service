package com.android.server.policy.motion;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.WindowManagerPolicyConstants;
import com.android.server.LocalServices;
import com.android.server.input.InputManagerInternal;
import com.android.server.wm.WindowManagerService;
import com.vivo.common.utils.VLog;
import com.vivo.framework.configuration.ConfigurationManager;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.HashMap;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class FlipAccidentallyTouch implements InputManagerInternal.LidSwitchCallback, WindowManagerPolicyConstants.PointerEventListener {
    private static final int DEFAULT_CHECK_INTERVAL = 100;
    private static final int DEFAULT_MIN_ANGEL_CHANGE = 10;
    private static final String EVENT_ID_TRIGGER_PILFER = "F721|10001";
    private static final String FLIP_TOUCH_POLICY_CONFIG_FILE = "/data/bbkcore/InputSystem_FlipAccidentallyTouchPolicy_1.0.xml";
    private static final String INPUT_MANAGER_MODULE_NAME = "F721";
    private static final String IS_GAME_MODE = "is_game_mode";
    private static final int MSG_INIT_POLICY_CONFIG = 2;
    private static final int MSG_PILFER_POINTER = 1;
    private static final int SECOND_DISPLAY = 1;
    private static final String SWITCH_OFF = "off";
    private static final String SWITCH_ON = "on";
    private static final String TAG = "FlipAccidentallyTouch";
    private static final String TAG_ITEM_ABS_MIN_ANGLE_CHANGE = "abs_min_angle_change";
    private static final String TAG_ITEM_CHECK_INTERVAL = "check_interval";
    private static final String TAG_ITEM_SWITCH_DISABLE_IN_GAMEMODE = "disable_in_gamemode";
    private static final String TAG_ITEM_SWITCH_DISABLE_IN_HOVER = "disable_in_hover";
    private static final String TAG_ITEM_SWITCH_DISABLE_IN_LIDCLOSE = "disable_in_lidclose";
    private static final String TAG_LIST_FOLD_TOUCH_POLICY = "flip_touch_policy";
    private AbsConfigurationManager mConfigurationManager;
    private Context mContext;
    private Sensor mFlipStatusSensor;
    private Handler mHandler;
    private boolean mIsGameMode;
    private ContentValuesList mPolicyConfig;
    private SensorManager mSensorManager;
    private boolean mFlipSensorRegisted = false;
    private boolean mIsActionDown_MainDisplay = false;
    private boolean mIsActionDown_SecondDisplay = false;
    private boolean mStartAngleChecking = false;
    private boolean mIsTriggerPilfer = false;
    private boolean mIsLidOpen = false;
    private int mStartAngle = 0;
    private long mStartCheckTime = 0;
    private boolean mIsDisplayMainOn = false;
    private boolean mIsDisplaySecondOn = false;
    private boolean mDisableInHover = true;
    private boolean mDisableInLidClose = true;
    private boolean mDisableInGameMode = true;
    private int mCheckInterval = 100;
    private int mCheckMinAngleChange = 10;
    private SensorEventListener mFlipStatusSensorListener = new SensorEventListener() { // from class: com.android.server.policy.motion.FlipAccidentallyTouch.5
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            int angle = (int) event.values[0];
            boolean isHover = ((int) event.values[2]) == 1;
            if (!FlipAccidentallyTouch.this.mStartAngleChecking) {
                boolean isNeedCheck = FlipAccidentallyTouch.this.checkIsDown() && FlipAccidentallyTouch.this.checkHover(isHover) && FlipAccidentallyTouch.this.checkLid(FlipAccidentallyTouch.this.mIsLidOpen) && FlipAccidentallyTouch.this.checkGameMode(FlipAccidentallyTouch.this.mIsGameMode);
                boolean isInValidParams = FlipAccidentallyTouch.this.mCheckInterval <= 0 || FlipAccidentallyTouch.this.mCheckMinAngleChange <= 0;
                if (isInValidParams) {
                    isNeedCheck = false;
                }
                if (isNeedCheck) {
                    VLog.d(FlipAccidentallyTouch.TAG, "start check angle:" + angle);
                    FlipAccidentallyTouch.this.mStartAngleChecking = true;
                    FlipAccidentallyTouch.this.mIsTriggerPilfer = false;
                    FlipAccidentallyTouch.this.mStartAngle = angle;
                    FlipAccidentallyTouch.this.mStartCheckTime = SystemClock.uptimeMillis();
                    FlipAccidentallyTouch.this.mHandler.removeCallbacks(FlipAccidentallyTouch.this.mCheckAngleTimeoutRunnable);
                    FlipAccidentallyTouch.this.mHandler.postDelayed(FlipAccidentallyTouch.this.mCheckAngleTimeoutRunnable, FlipAccidentallyTouch.this.mCheckInterval);
                    return;
                }
                return;
            }
            int delta = angle - FlipAccidentallyTouch.this.mStartAngle;
            if (Math.abs(delta) > FlipAccidentallyTouch.this.mCheckMinAngleChange) {
                if (!FlipAccidentallyTouch.this.mIsTriggerPilfer) {
                    VLog.d(FlipAccidentallyTouch.TAG, "trigger , try to cancel touch");
                    FlipAccidentallyTouch.this.mIsTriggerPilfer = true;
                    FlipAccidentallyTouch.this.mHandler.obtainMessage(1).sendToTarget();
                    FlipAccidentallyTouch.this.recordForTriggerPilfer(FlipAccidentallyTouch.this.mStartAngle, SystemClock.uptimeMillis() - FlipAccidentallyTouch.this.mStartCheckTime, delta);
                }
                FlipAccidentallyTouch.this.mStartAngle = angle;
                FlipAccidentallyTouch.this.mHandler.removeCallbacks(FlipAccidentallyTouch.this.mCheckAngleTimeoutRunnable);
                FlipAccidentallyTouch.this.mHandler.postDelayed(FlipAccidentallyTouch.this.mCheckAngleTimeoutRunnable, FlipAccidentallyTouch.this.mCheckInterval);
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };
    private Runnable mCheckAngleTimeoutRunnable = new Runnable() { // from class: com.android.server.policy.motion.FlipAccidentallyTouch.6
        @Override // java.lang.Runnable
        public void run() {
            FlipAccidentallyTouch.this.mStartAngleChecking = false;
        }
    };

    public FlipAccidentallyTouch(Context context, Looper looper) {
        this.mIsGameMode = false;
        this.mContext = context;
        this.mHandler = new FlipStatusSensorHandler(looper);
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mFlipStatusSensor = this.mSensorManager.getDefaultSensor(36);
        ((InputManagerInternal) LocalServices.getService(InputManagerInternal.class)).registerLidSwitchCallback(this);
        WindowManagerService wms = ServiceManager.getService("window");
        wms.registerPointerEventListener(this, 0);
        ContentObserver co = new ContentObserver(this.mHandler) { // from class: com.android.server.policy.motion.FlipAccidentallyTouch.1
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                FlipAccidentallyTouch.this.mIsGameMode = Settings.System.getIntForUser(FlipAccidentallyTouch.this.mContext.getContentResolver(), "is_game_mode", 0, -2) == 1;
                VLog.d(FlipAccidentallyTouch.TAG, "isGameMode:" + FlipAccidentallyTouch.this.mIsGameMode);
            }
        };
        ContentResolver resolver = this.mContext.getContentResolver();
        resolver.registerContentObserver(Settings.System.getUriFor("is_game_mode"), false, co, -1);
        this.mIsGameMode = Settings.System.getIntForUser(this.mContext.getContentResolver(), "is_game_mode", 0, -2) == 1;
        this.mConfigurationManager = ConfigurationManager.getInstance();
        this.mHandler.obtainMessage(2).sendToTarget();
        DisplayManager displayManager = (DisplayManager) this.mContext.getSystemService(DisplayManager.class);
        displayManager.registerDisplayListener(new DisplayManager.DisplayListener() { // from class: com.android.server.policy.motion.FlipAccidentallyTouch.2
            @Override // android.hardware.display.DisplayManager.DisplayListener
            public void onDisplayAdded(int displayId) {
                if (displayId == 1) {
                    VLog.d(FlipAccidentallyTouch.TAG, "display " + displayId + " add, to register pointerEventListener");
                    WindowManagerService wms2 = ServiceManager.getService("window");
                    wms2.registerPointerEventListener(FlipAccidentallyTouch.this, displayId);
                }
            }

            @Override // android.hardware.display.DisplayManager.DisplayListener
            public void onDisplayRemoved(int displayId) {
            }

            @Override // android.hardware.display.DisplayManager.DisplayListener
            public void onDisplayChanged(int displayId) {
            }
        }, this.mHandler);
    }

    public void onPointerEvent(MotionEvent motionEvent) {
        int displayId = motionEvent.getDisplayId();
        switch (motionEvent.getActionMasked()) {
            case 0:
                if (1 == displayId) {
                    this.mIsActionDown_SecondDisplay = true;
                    break;
                } else {
                    this.mIsActionDown_MainDisplay = true;
                    break;
                }
            case 1:
            case 3:
                if (1 == displayId) {
                    this.mIsActionDown_SecondDisplay = false;
                    break;
                } else {
                    this.mIsActionDown_MainDisplay = false;
                    break;
                }
        }
    }

    public void notifyLidSwitchChanged(long whenNanos, boolean lidOpen) {
        this.mIsLidOpen = lidOpen;
        VLog.d(TAG, "lidOpen:" + lidOpen);
    }

    public void onScreenTurnOn(int displayId) {
        if (displayId != 0 && displayId != 1) {
            return;
        }
        VLog.d(TAG, "onScreenTurnOn displayId:" + displayId + " mIsDisplayMainOn:" + this.mIsDisplayMainOn + " mIsDisplaySecondOn:" + this.mIsDisplaySecondOn);
        switch (displayId) {
            case 0:
                this.mIsDisplayMainOn = true;
                break;
            case 1:
                this.mIsDisplaySecondOn = true;
                break;
        }
        if (this.mIsDisplaySecondOn || this.mIsDisplayMainOn) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.policy.motion.FlipAccidentallyTouch.3
                @Override // java.lang.Runnable
                public void run() {
                    FlipAccidentallyTouch.this.registerFoldSensor(true);
                }
            });
        }
    }

    public void onScreenTurnOff(int displayId) {
        if (displayId != 0 && displayId != 1) {
            return;
        }
        VLog.d(TAG, "onScreenTurnOff displayId:" + displayId + " mIsDisplayMainOn:" + this.mIsDisplayMainOn + " mIsDisplaySecondOn:" + this.mIsDisplaySecondOn);
        switch (displayId) {
            case 0:
                this.mIsDisplayMainOn = false;
                break;
            case 1:
                this.mIsDisplaySecondOn = false;
                break;
        }
        if (!this.mIsDisplayMainOn && !this.mIsDisplaySecondOn) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.policy.motion.FlipAccidentallyTouch.4
                @Override // java.lang.Runnable
                public void run() {
                    FlipAccidentallyTouch.this.registerFoldSensor(false);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerFoldSensor(boolean reg) {
        try {
            VLog.d(TAG, "register fold sensor mFoldSensorRegisted:" + this.mFlipSensorRegisted + " reg:" + reg);
            if (reg && !this.mFlipSensorRegisted) {
                this.mSensorManager.registerListener(this.mFlipStatusSensorListener, this.mFlipStatusSensor, 3, this.mHandler);
                this.mFlipSensorRegisted = true;
            } else if (!reg && this.mFlipSensorRegisted) {
                this.mSensorManager.unregisterListener(this.mFlipStatusSensorListener);
                this.mFlipSensorRegisted = false;
            }
        } catch (Exception e) {
            VLog.e(TAG, " register sensor cause exception", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean checkIsDown() {
        return this.mIsActionDown_MainDisplay || this.mIsActionDown_SecondDisplay;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean checkHover(boolean isHover) {
        return (this.mDisableInHover && isHover) ? false : true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean checkLid(boolean lidopen) {
        if (this.mDisableInLidClose) {
            return lidopen;
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean checkGameMode(boolean isGameMode) {
        return (this.mDisableInGameMode && isGameMode) ? false : true;
    }

    private class FlipStatusSensorHandler extends Handler {
        public FlipStatusSensorHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws NumberFormatException {
            switch (msg.what) {
                case 1:
                    VLog.d(FlipAccidentallyTouch.TAG, "try to pilferAllPointerEvent");
                    ((InputManagerInternal) LocalServices.getService(InputManagerInternal.class)).pilferAllPointerEvent(0);
                    ((InputManagerInternal) LocalServices.getService(InputManagerInternal.class)).pilferAllPointerEvent(1);
                    break;
                case 2:
                    FlipAccidentallyTouch.this.updatePolicyConfig();
                    FlipAccidentallyTouch.this.registerConfigObserver();
                    break;
            }
        }
    }

    private final class PolicyObserver extends ConfigurationObserver {
        private PolicyObserver() {
        }

        public void onConfigChange(String file, String name) throws NumberFormatException {
            VLog.d(FlipAccidentallyTouch.TAG, "onConfigChange file:" + file + " name:" + name);
            FlipAccidentallyTouch.this.updatePolicyConfig();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerConfigObserver() {
        this.mConfigurationManager.registerObserver(this.mPolicyConfig, new PolicyObserver());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePolicyConfig() throws NumberFormatException {
        this.mPolicyConfig = this.mConfigurationManager.getContentValuesList(FLIP_TOUCH_POLICY_CONFIG_FILE, TAG_LIST_FOLD_TOUCH_POLICY);
        if (this.mPolicyConfig == null) {
            this.mPolicyConfig = new ContentValuesList(TAG_LIST_FOLD_TOUCH_POLICY, FLIP_TOUCH_POLICY_CONFIG_FILE, true);
        }
        this.mDisableInHover = !"off".equals(this.mPolicyConfig.getValue(TAG_ITEM_SWITCH_DISABLE_IN_HOVER));
        this.mDisableInGameMode = !"off".equals(this.mPolicyConfig.getValue(TAG_ITEM_SWITCH_DISABLE_IN_GAMEMODE));
        this.mDisableInLidClose = !"off".equals(this.mPolicyConfig.getValue(TAG_ITEM_SWITCH_DISABLE_IN_LIDCLOSE));
        int temp = safeInt(this.mPolicyConfig.getValue(TAG_ITEM_CHECK_INTERVAL), 100);
        this.mCheckInterval = temp < 0 ? 0 : temp;
        int temp2 = safeInt(this.mPolicyConfig.getValue(TAG_ITEM_ABS_MIN_ANGLE_CHANGE), 10);
        this.mCheckMinAngleChange = temp2 >= 0 ? temp2 : 0;
        VLog.d(TAG, "updateConfig mDisableInHover:" + this.mDisableInHover + " mDisableInGameMode:" + this.mDisableInGameMode + " mDisableInLidClose:" + this.mDisableInLidClose + " mCheckInterval:" + this.mCheckInterval + " mCheckMinAngleChange:" + this.mCheckMinAngleChange);
    }

    private int safeInt(String value, int def) throws NumberFormatException {
        try {
            int result = Integer.parseInt(value);
            return result;
        } catch (Exception e) {
            return def;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void recordForTriggerPilfer(int startAngle, long interval, int deltaAngle) {
        VLog.d(TAG, "startAngle:" + startAngle + " interval:" + interval + " ms  deltaAngle:" + deltaAngle);
        HashMap<String, String> params = new HashMap<>();
        params.put("start_check_angle", String.valueOf(startAngle));
        params.put("trigger_interval_time", String.valueOf(interval));
        params.put("trigger_delta_angle", String.valueOf(deltaAngle));
        EventTransfer.getInstance().singleEvent(INPUT_MANAGER_MODULE_NAME, EVENT_ID_TRIGGER_PILFER, System.currentTimeMillis(), 0L, params);
    }
}
