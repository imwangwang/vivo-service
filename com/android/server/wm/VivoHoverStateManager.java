package com.android.server.wm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Handler;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.MathUtils;
import android.util.VivoMwUtils;
import android.view.DisplayInfo;
import com.android.internal.os.BackgroundThread;
import com.android.server.am.firewall.VivoWidgetAppController;
import com.android.server.display.common.config.LcmContext;
import java.util.LinkedList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoHoverStateManager {
    private static final String FEATURE_STATE_FLAT = "flat";
    private static final String FEATURE_STATE_HALF_OPENED = "half-opened";
    private static final String FEATURE_TYPE_FOLD = "fold";
    private static final String FEATURE_TYPE_HINGE = "hinge";
    private static final int HOVER_ANGLE_PENDING_ENTER = 1;
    private static final int HOVER_ANGLE_PENDING_EXIT = 2;
    private static final int HOVER_ANGLE_PENDING_NONE = 0;
    private static final int HOVER_FLOD_ANGLE_FLITER_TIME = 200;
    private static final int HOVER_FLOD_ANGLE_MAX = 150;
    private static final int HOVER_FLOD_ANGLE_MIN;
    private static final int HOVER_FOLD_ANGLE_FREEZE;
    private static final String INTERFACE_SETTINGS_FEATURE = "display_features";
    private static final String INTERFACE_SETTINGS_POSTURE = "device_posture";
    private static final int POSTURE_FLAT = 3;
    private static final int POSTURE_HALF_OPENED = 2;
    private static final int POSTURE_NONE = -1;
    private static final int SCREEN_SENSOR_STATE_BACK = 2;
    private static final int SCREEN_SENSOR_STATE_STAND = 1;
    private static final int SCREEN_SENSOR_STATE_TILE = 0;
    private static final String TAG = "VivoHoverStateManager";
    private static final int TYPE_SENSOR_ACCELE = 268369955;
    private static Sensor mFlodSensor;
    private static SensorManager mSensorManager;
    private static Sensor mViceGSensor;
    public static VivoHoverStateManager sInstance;
    ActivityTaskManagerService mAtms;
    private volatile boolean mInSensorHoverState;
    private int mLastSystemRotation;
    private int mLastViceScreenPosture;
    private DisplayInfo mPrimaryDisplayInfo;
    VivoSplitHoverController mVivoSplitHoverController;
    WindowManagerService mWms;
    private boolean mBendModeSettingsEnabled = true;
    private int mFlodSensorAngle = -1;
    private final Object mRegisterLock = new Object();
    private volatile boolean mIsFlodAngleSteady = false;
    private volatile int mPendingHoverStateAction = 0;
    private boolean mIsFlodAngleSteadyFreeze = false;
    private boolean mIsLastAngleSteadyInHover = false;
    private int mDisplayFeaturePosture = -1;
    private boolean mIsPrimaryScreen = false;
    private volatile boolean mInOrientationLandState = true ^ VivoMwUtils.IS_FOLD_SCREEN_DEVICE;
    private volatile boolean mInDeviceHoverState = false;
    private boolean mInSuperPowerSave = false;
    private Handler mHandler = new Handler();
    private BroadcastReceiver mScreenStateReceiver = new BroadcastReceiver() { // from class: com.android.server.wm.VivoHoverStateManager.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent != null && intent.getAction() != null) {
                if (VivoWidgetAppController.SUPER_POWER_ACTION.equals(intent.getAction())) {
                    VivoHoverStateManager.this.mInSuperPowerSave = LcmContext.SPS_ACTION_ENTER.equals(intent.getStringExtra(LcmContext.SPS_KEY_ACTION));
                    VSlog.d(VivoHoverStateManager.TAG, "super_power_save changed, mInSuperPowerSave = " + VivoHoverStateManager.this.mInSuperPowerSave);
                    VivoHoverStateManager.this.postScreenStateChangedInBg(!VivoHoverStateManager.this.mInSuperPowerSave && VivoHoverStateManager.this.mWms.mPolicy.isScreenOn());
                    if (VivoHoverStateManager.this.mInSuperPowerSave) {
                        VivoHoverStateManager.this.mVivoSplitHoverController.onHoverStateChanged(false);
                        return;
                    }
                    return;
                }
                VSlog.d(VivoHoverStateManager.TAG, "screen listener = " + intent.getAction());
                boolean isScreenOn = "android.intent.action.SCREEN_ON".equals(intent.getAction());
                VivoHoverStateManager.this.postScreenStateChangedInBg(isScreenOn);
                VivoHoverStateManager.this.mVivoSplitHoverController.onScreenStateChanged(isScreenOn);
            }
        }
    };
    private SensorEventListener mFlodListener = new SensorEventListener() { // from class: com.android.server.wm.VivoHoverStateManager.2
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            int angle = (int) event.values[0];
            int state = (int) event.values[2];
            int bend = (int) event.values[4];
            VSlog.d(VivoHoverStateManager.TAG, "flod sensor changed - state = " + state + ", angle = " + angle + ", bend:" + bend);
            if (VivoMwUtils.IS_SUPPORT_BEND_SPLITSCREEN) {
                if (VivoHoverStateManager.this.mUserId != VivoHoverStateManager.this.mAtms.getCurrentUserId()) {
                    VivoHoverStateManager.this.mUserId = VivoHoverStateManager.this.mAtms.getCurrentUserId();
                    VivoHoverStateManager.this.clearinitBendSettings();
                    VivoHoverStateManager.this.initBendSettings();
                }
                if (!VivoHoverStateManager.this.mBendModeSettingsEnabled) {
                    bend = -1;
                }
            }
            VivoHoverStateManager.this.updateSensorHoverStateByAngle(angle);
            if (VivoMwUtils.IS_SUPPORT_BEND_SPLITSCREEN && VivoHoverStateManager.this.mAtms.getVivoSplitScreenManager() != null && VivoHoverStateManager.this.getDisplayFeaturePosture() != 2) {
                VivoHoverStateManager.this.mAtms.getVivoSplitScreenManager().onFoldAngleSensorChanged(angle, bend);
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };
    private Runnable mUnFreezeFlodAngleSteadyRunnable = new Runnable() { // from class: com.android.server.wm.VivoHoverStateManager.3
        @Override // java.lang.Runnable
        public void run() {
            VSlog.i(VivoHoverStateManager.TAG, "mIsFlodAngleSteadyFreeze reset.");
            VivoHoverStateManager.this.mIsFlodAngleSteadyFreeze = false;
            if (VivoHoverStateManager.this.mPendingHoverStateAction != 0 && VivoHoverStateManager.this.mIsPrimaryScreen) {
                VivoHoverStateManager.this.updateSensorHoverStateByAngle(VivoHoverStateManager.this.mFlodSensorAngle);
            }
        }
    };
    private Runnable mHandleMsgHoverAngleSteadyRunnable = new Runnable() { // from class: com.android.server.wm.VivoHoverStateManager.4
        @Override // java.lang.Runnable
        public void run() {
            VSlog.i(VivoHoverStateManager.TAG, "handleMsgHoverAngleSteady");
            VivoHoverStateManager.this.mIsFlodAngleSteady = true;
            boolean hover = VivoHoverStateManager.this.mPendingHoverStateAction == 1;
            if (VivoHoverStateManager.this.mPendingHoverStateAction != 0) {
                VivoHoverStateManager.this.freezeFlodAngleInterval(hover);
            }
            if (VivoHoverStateManager.this.mPendingHoverStateAction == 1) {
                VivoHoverStateManager.this.mPendingHoverStateAction = 0;
                if (VivoHoverStateManager.this.mInOrientationLandState && VivoHoverStateManager.this.mIsPrimaryScreen) {
                    VivoHoverStateManager.this.mInDeviceHoverState = true;
                    VivoHoverStateManager.this.updateDisplayFeature(true);
                    VivoHoverStateManager.this.mVivoSplitHoverController.onHoverStateChanged(true ^ VivoHoverStateManager.this.mInSuperPowerSave);
                    return;
                }
                VSlog.i(VivoHoverStateManager.TAG, "fold to hover failed, mInOrientationLandState=" + VivoHoverStateManager.this.mInOrientationLandState);
                return;
            }
            if (VivoHoverStateManager.this.mPendingHoverStateAction == 2) {
                VivoHoverStateManager.this.mPendingHoverStateAction = 0;
                VivoHoverStateManager.this.mInDeviceHoverState = false;
                VivoHoverStateManager.this.updateDisplayFeature(false);
                VivoHoverStateManager.this.mVivoSplitHoverController.onHoverStateChanged(false);
            }
        }
    };
    private SensorEventListener mViceGSensorListener = new SensorEventListener() { // from class: com.android.server.wm.VivoHoverStateManager.5
        private static final int MAX_HISTROY_SIZE = 4;
        private static final int MAX_STANDARD_DIVIATION = 2;
        private static final int MAX_Y_PORTRAIT_VALUE = 2;
        private static final float RADIANS_TO_DEGREES = 57.29578f;
        private LinkedList<Integer> histroyAngle = new LinkedList<>();
        private Integer[] histroyAngleArr = new Integer[4];
        private boolean hasPendingAction = false;

        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            float z;
            float z2;
            float x = event.values[0];
            float y = event.values[1];
            float z3 = event.values[2];
            int viceScreenAngle = (int) Math.round(Math.atan2(-x, z3) * 57.295780181884766d);
            if (viceScreenAngle < -90) {
                VivoHoverStateManager.this.mLastViceScreenPosture = 2;
                VivoHoverStateManager.this.mVivoSplitHoverController.setRotationInHover(3, false);
                return;
            }
            int mainScreenAngle = -1;
            if (VivoHoverStateManager.this.mFlodSensorAngle > 0) {
                mainScreenAngle = (180 - VivoHoverStateManager.this.mFlodSensorAngle) - viceScreenAngle;
            }
            int newViceState = getScreenPosture(viceScreenAngle);
            int newMainState = getScreenPosture(mainScreenAngle);
            int newViceState2 = getAdjustedPostureStateIfNeeded(newViceState, newMainState, viceScreenAngle, mainScreenAngle);
            if (VivoHoverStateManager.this.mLastViceScreenPosture == 0) {
                VivoHoverStateManager.this.mVivoSplitHoverController.setRotationInHover(1, false);
            } else {
                VivoHoverStateManager.this.mVivoSplitHoverController.setRotationInHover(3, false);
            }
            if (newViceState2 != VivoHoverStateManager.this.mLastViceScreenPosture) {
                VSlog.i(VivoHoverStateManager.TAG, "handleMsgViceUpdateRotation, newViceState = " + newViceState2 + ", oldVice = " + VivoHoverStateManager.this.mLastViceScreenPosture);
                VivoHoverStateManager.this.mLastViceScreenPosture = newViceState2;
                this.hasPendingAction = true;
            }
            if (newViceState2 != 0) {
                z = z3;
                z2 = x;
            } else {
                z = x;
                z2 = z3;
            }
            if (((z2 * z2) + (y * y)) * 4.0f >= z * z) {
                float angle = ((float) Math.atan2(-y, z2)) * RADIANS_TO_DEGREES;
                int orientationToVertical = 90 - Math.round(angle);
                while (orientationToVertical >= 360) {
                    orientationToVertical -= 360;
                }
                while (orientationToVertical < 0) {
                    orientationToVertical += 360;
                }
                boolean isOrientationLand = (orientationToVertical > 60 && orientationToVertical < 120) || (orientationToVertical > 240 && orientationToVertical < 300);
                VivoHoverStateManager.this.mInOrientationLandState = isOrientationLand;
                if (isOrientationLand) {
                    VivoHoverStateManager.this.enterHoverForOrientationChangeToLandIfNeed(VivoHoverStateManager.this.mLastViceScreenPosture == 0 ? 1 : 3, false);
                }
            }
            if (y <= 2.0f && y >= -2.0f && this.hasPendingAction && angleSteady(viceScreenAngle)) {
                this.hasPendingAction = false;
                if (!VivoHoverStateManager.this.mVivoSplitHoverController.isInSplitHoverMode()) {
                    return;
                }
                WindowManagerGlobalLock windowManagerGlobalLock = VivoHoverStateManager.this.mWms.mGlobalLock;
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (windowManagerGlobalLock) {
                    try {
                        if (VivoHoverStateManager.this.mLastViceScreenPosture == 0) {
                            VivoHoverStateManager.this.mVivoSplitHoverController.setRotationInHover(1, true);
                        } else {
                            VivoHoverStateManager.this.mVivoSplitHoverController.setRotationInHover(3, true);
                        }
                        if (VivoHoverStateManager.this.mWms.getDefaultDisplayContentLocked() != null) {
                            VSlog.i(VivoHoverStateManager.TAG, "on user rotation phone : updateRotationUnchecked. mLastViceScreenPosture " + VivoHoverStateManager.this.mLastViceScreenPosture);
                            VivoHoverStateManager.this.mWms.getDefaultDisplayContentLocked().updateRotationUnchecked();
                        }
                    } catch (Throwable th) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }

        private int getAdjustedPostureStateIfNeeded(int newViceState, int newMainState, int viceScreenAngle, int mainScreenAngle) {
            int state = newViceState;
            if (newMainState == 1 && VivoHoverStateManager.this.mLastSystemRotation == 3) {
                state = viceScreenAngle < 5 ? 0 : 1;
            }
            if (newViceState == 1 && VivoHoverStateManager.this.mLastSystemRotation == 1) {
                if (mainScreenAngle < 10) {
                    return 1;
                }
                return 0;
            }
            return state;
        }

        private int getScreenPosture(int angle) {
            if (angle > 30 && angle < 180 - VivoHoverStateManager.HOVER_FLOD_ANGLE_MIN) {
                return 1;
            }
            return 0;
        }

        private boolean angleSteady(int angle) {
            if (this.histroyAngle.size() < 4) {
                this.histroyAngle.add(Integer.valueOf(angle));
            } else if (this.histroyAngle.size() == 4) {
                if (this.histroyAngle.poll() != null) {
                    this.histroyAngle.add(Integer.valueOf(angle));
                }
                Integer[] tmpArr = (Integer[]) this.histroyAngle.toArray(this.histroyAngleArr);
                float sd = standardDiviation(tmpArr);
                VSlog.i(VivoHoverStateManager.TAG, "angleSteady: standardDiviation = " + sd);
                return sd <= 2.0f && sd >= 0.0f;
            }
            return false;
        }

        private float standardDiviation(Integer[] x) {
            if (x == null || x.length < 4) {
                return -1.0f;
            }
            int m = x.length;
            int sum = 0;
            for (Integer num : x) {
                sum += num.intValue();
            }
            int i = sum / m;
            float dAve = i;
            float dVar = 0.0f;
            for (int i2 = 0; i2 < m; i2++) {
                dVar += (x[i2].intValue() - dAve) * (x[i2].intValue() - dAve);
            }
            return MathUtils.sqrt(dVar / m);
        }
    };
    private int mUserId = 0;
    private BendSettingsObserver observer = null;

    static {
        HOVER_FLOD_ANGLE_MIN = VivoMwUtils.IS_FOLD_SCREEN_DEVICE ? 20 : 6;
        HOVER_FOLD_ANGLE_FREEZE = VivoMwUtils.IS_FOLD_SCREEN_DEVICE ? 300 : 200;
        sInstance = null;
    }

    private VivoHoverStateManager() {
        sInstance = this;
        VSlog.d(TAG, "VivoHoverStateManager: init");
    }

    public static VivoHoverStateManager getInstance() {
        if (sInstance == null) {
            synchronized (VivoHoverStateManager.class) {
                if (sInstance == null) {
                    sInstance = new VivoHoverStateManager();
                }
            }
        }
        return sInstance;
    }

    public void onSystemReady(WindowManagerService wms, VivoSplitHoverController vivoSplitHoverController) {
        VSlog.d(TAG, "VivoHoverStateManager: onSystemReady");
        this.mAtms = wms.mAtmService;
        this.mWms = wms;
        this.mVivoSplitHoverController = vivoSplitHoverController;
        mSensorManager = (SensorManager) this.mWms.mContext.getSystemService("sensor");
        registerScreenStateReceiver();
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mIsPrimaryScreen = isFoldDevicePrimaryScreen();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        if (!this.mIsPrimaryScreen) {
            updateDisplayInfoLw(false);
            updateDisplayFeature(false);
        } else {
            updateDisplayInfoLw(true);
            postScreenStateChangedInBg(this.mWms.mPolicy.isScreenOn());
        }
        if (VivoMwUtils.IS_SUPPORT_BEND_SPLITSCREEN) {
            initBendSettings();
        }
    }

    private void registerScreenStateReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.intent.action.SCREEN_ON");
        filter.addAction("android.intent.action.SCREEN_OFF");
        filter.addAction(VivoWidgetAppController.SUPER_POWER_ACTION);
        this.mWms.mContext.registerReceiverAsUser(this.mScreenStateReceiver, UserHandle.ALL, filter, null, null, 2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void postScreenStateChangedInBg(final boolean register) {
        BackgroundThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoHoverStateManager$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$postScreenStateChangedInBg$0(register);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: handleScreenStateChanged, reason: merged with bridge method [inline-methods] */
    public void lambda$postScreenStateChangedInBg$0(boolean register) {
        boolean primary;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                primary = isFoldDevicePrimaryScreen();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        if (register && primary) {
            registerFlodStateListener();
            if (VivoMwUtils.IS_FOLD_SCREEN_DEVICE) {
                registerViceGSensorListener();
                return;
            }
            return;
        }
        unregisterFlodStateListener();
        if (VivoMwUtils.IS_FOLD_SCREEN_DEVICE) {
            unregisterViceGSensorListener();
        }
    }

    private void registerFlodStateListener() {
        if (mSensorManager == null) {
            return;
        }
        synchronized (this.mRegisterLock) {
            if (mFlodSensor != null) {
                return;
            }
            mFlodSensor = mSensorManager.getDefaultSensor(36);
            VSlog.d(TAG, "mFlodSensor = " + mFlodSensor + ", mSensorManager = " + mSensorManager);
            if (mFlodSensor != null) {
                mSensorManager.registerListener(this.mFlodListener, mFlodSensor, 3);
            }
        }
    }

    private void unregisterFlodStateListener() {
        if (mSensorManager == null) {
            return;
        }
        int foldAngle = this.mFlodSensorAngle;
        synchronized (this.mRegisterLock) {
            if (mFlodSensor == null) {
                return;
            }
            mSensorManager.unregisterListener(this.mFlodListener);
            mFlodSensor = null;
            this.mFlodSensorAngle = -1;
            if (VivoMwUtils.IS_SUPPORT_BEND_SPLITSCREEN && this.mAtms.getVivoSplitScreenManager() != null) {
                this.mAtms.getVivoSplitScreenManager().onFoldAngleSensorChanged(foldAngle, -1);
            }
        }
    }

    private void registerViceGSensorListener() {
        if (mSensorManager == null || !VivoMwUtils.IS_FOLD_SCREEN_DEVICE) {
            return;
        }
        synchronized (this.mRegisterLock) {
            if (mViceGSensor != null) {
                return;
            }
            mViceGSensor = mSensorManager.getDefaultSensor(TYPE_SENSOR_ACCELE);
            VSlog.d(TAG, "mViceGSensor = " + mViceGSensor + ", mSensorManager = " + mSensorManager);
            if (mViceGSensor != null) {
                mSensorManager.registerListener(this.mViceGSensorListener, mViceGSensor, 3, 150000);
            }
        }
    }

    private void unregisterViceGSensorListener() {
        if (mSensorManager == null) {
            return;
        }
        synchronized (this.mRegisterLock) {
            if (mViceGSensor == null) {
                return;
            }
            mSensorManager.unregisterListener(this.mViceGSensorListener);
            mViceGSensor = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSensorHoverStateByAngle(int angle) {
        this.mFlodSensorAngle = angle;
        boolean enable = angle >= HOVER_FLOD_ANGLE_MIN && angle <= 150;
        this.mVivoSplitHoverController.mHoverVcodeHelper.ensureStartAngleCorrect(angle, enable);
        if (!this.mIsFlodAngleSteadyFreeze) {
            sendHoverSensorAngleChanged(enable);
        } else {
            VSlog.d(TAG, "updateSensorHoverStateByAngle: angle = " + angle + ", freezed");
        }
        if (!enable && getDisplayFeaturePosture() == -1) {
            updateDisplayFeature(false);
        }
        if (enable) {
            this.mVivoSplitHoverController.mHoverVcodeHelper.dealFoldAngleForVcode(angle);
        }
        if (enable == this.mInSensorHoverState) {
            return;
        }
        VSlog.d(TAG, "updateSensorHoverStateByAngle:" + angle + "enable: " + enable);
        this.mInSensorHoverState = enable;
        this.mPendingHoverStateAction = 0;
        if (this.mInSensorHoverState) {
            this.mPendingHoverStateAction = 1;
        } else {
            this.mPendingHoverStateAction = 2;
        }
    }

    private void sendHoverSensorAngleChanged(boolean hover) {
        this.mHandler.removeCallbacks(this.mHandleMsgHoverAngleSteadyRunnable);
        boolean inHoverBefore = getDisplayFeaturePosture() == 2;
        if (hover != inHoverBefore) {
            this.mIsFlodAngleSteady = false;
        }
        this.mHandler.postDelayed(this.mHandleMsgHoverAngleSteadyRunnable, 200L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void freezeFlodAngleInterval(boolean hover) {
        this.mIsFlodAngleSteadyFreeze = true;
        this.mIsLastAngleSteadyInHover = hover;
        this.mHandler.removeCallbacks(this.mUnFreezeFlodAngleSteadyRunnable);
        this.mHandler.postDelayed(this.mUnFreezeFlodAngleSteadyRunnable, HOVER_FOLD_ANGLE_FREEZE);
    }

    public void onDisplayChangedLw() {
        boolean isPrimary;
        if (this.mWms == null || this.mIsPrimaryScreen == (isPrimary = isFoldDevicePrimaryScreen())) {
            return;
        }
        VSlog.i(TAG, "onDisplayChanged: primary = " + isPrimary);
        this.mIsPrimaryScreen = isPrimary;
        updateDisplayInfoLw(isPrimary);
        if (!isPrimary) {
            this.mPendingHoverStateAction = 0;
            this.mInSensorHoverState = false;
            this.mInDeviceHoverState = false;
            updateDisplayFeature(false);
        }
        postScreenStateChangedInBg(isPrimary);
        this.mVivoSplitHoverController.onDisplayChanged(isPrimary);
    }

    public void updateLastSystemRotationForHoverModeLw(DisplayContent dc, int rotation) {
        if (dc == null || dc.getDisplayId() != 0) {
            return;
        }
        this.mLastSystemRotation = rotation;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateDisplayFeature(boolean hover) {
        int posture;
        if (hover) {
            posture = 2;
        } else if (this.mFlodSensorAngle > 150) {
            posture = 3;
        } else {
            posture = -1;
        }
        if (this.mPrimaryDisplayInfo == null) {
            posture = -1;
        }
        setDisplayFeaturePosture(posture);
        String features = "";
        if (posture != -1) {
            features = buildDisplayFeatureData(posture == 2);
        }
        VSlog.i(TAG, "updateDisplayFeature, posture:" + posture + ", features:" + features);
        Settings.Global.putInt(this.mAtms.mContext.getContentResolver(), INTERFACE_SETTINGS_POSTURE, posture);
        Settings.Global.putString(this.mAtms.mContext.getContentResolver(), INTERFACE_SETTINGS_FEATURE, features);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initBendSettings() {
        this.observer = new BendSettingsObserver();
        this.observer.updateHoverModeSettingsValue();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void clearinitBendSettings() {
        this.mAtms.mContext.getContentResolver().unregisterContentObserver(this.observer);
        this.observer = null;
    }

    class BendSettingsObserver extends ContentObserver {
        private static final int DISABLE = 0;
        private static final int ENABLE = 1;
        private static final String NAME = "com.vivo.smartmultiwindow.activebendsplit";
        Uri hoverModeSwitch;

        BendSettingsObserver() {
            super(VivoHoverStateManager.this.mHandler);
            this.hoverModeSwitch = Settings.System.getUriFor(NAME);
            VivoHoverStateManager.this.mAtms.mContext.getContentResolver().registerContentObserver(this.hoverModeSwitch, false, this, VivoHoverStateManager.this.mUserId);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (this.hoverModeSwitch.equals(uri)) {
                updateHoverModeSettingsValue();
            }
        }

        public void updateHoverModeSettingsValue() {
            VivoHoverStateManager.this.mBendModeSettingsEnabled = Settings.System.getIntForUser(VivoHoverStateManager.this.mAtms.mContext.getContentResolver(), NAME, 0, VivoHoverStateManager.this.mUserId) == 1;
        }
    }

    private synchronized void setDisplayFeaturePosture(int posture) {
        this.mDisplayFeaturePosture = posture;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public synchronized int getDisplayFeaturePosture() {
        return this.mDisplayFeaturePosture;
    }

    private String buildDisplayFeatureData(boolean hover) {
        int width;
        int height;
        if (this.mPrimaryDisplayInfo == null) {
            return "";
        }
        boolean heightMore = this.mPrimaryDisplayInfo.logicalHeight > this.mPrimaryDisplayInfo.logicalWidth;
        if (heightMore) {
            width = this.mPrimaryDisplayInfo.logicalWidth;
        } else {
            width = this.mPrimaryDisplayInfo.logicalHeight;
        }
        if (heightMore) {
            height = this.mPrimaryDisplayInfo.logicalHeight;
        } else {
            height = this.mPrimaryDisplayInfo.logicalWidth;
        }
        int hingePosition = width / 2;
        if (VivoMwUtils.IS_FLIP_DEVICE) {
            hingePosition = height / 2;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(FEATURE_TYPE_FOLD).append("-").append("[");
        if (VivoMwUtils.IS_FLIP_DEVICE) {
            sb.append(0).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(hingePosition).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(width).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(hingePosition);
        } else {
            sb.append(hingePosition).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(0).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(hingePosition).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(height);
        }
        sb.append("]").append("-").append(hover ? FEATURE_STATE_HALF_OPENED : FEATURE_STATE_FLAT);
        String featureData = sb.toString();
        VSlog.i(TAG, "buildDisplayFeatureData: " + featureData);
        return featureData;
    }

    private void updateDisplayInfoLw(boolean isPrimary) {
        this.mPrimaryDisplayInfo = !isPrimary ? null : this.mWms.getDefaultDisplayContentLocked().getDisplayInfo();
    }

    public boolean isFoldDevicePrimaryScreen() {
        DisplayContent dc = this.mWms != null ? this.mWms.getDefaultDisplayContentLocked() : null;
        return VivoMwUtils.HOVERMODE_FEATURE_ENABLED && dc != null && dc.isDefaultDisplay && !dc.isDefaultDisplaySecondScreen();
    }

    public boolean isInSensorState() {
        return this.mInSensorHoverState;
    }

    public int getFoldAngle() {
        return this.mFlodSensorAngle;
    }

    public void updateProposedRotationForHover(int rotation) {
        boolean isOrientationLand = rotation == 1 || rotation == 3;
        if (isOrientationLand) {
            enterHoverForOrientationChangeToLandIfNeed(rotation, true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void enterHoverForOrientationChangeToLandIfNeed(int rotation, boolean isFromSystem) {
        if (this.mInDeviceHoverState || !this.mInSensorHoverState || !this.mIsPrimaryScreen) {
            return;
        }
        if (this.mIsFlodAngleSteady && !this.mInSuperPowerSave && (!this.mIsFlodAngleSteadyFreeze || this.mIsLastAngleSteadyInHover)) {
            if (isFromSystem) {
                this.mInOrientationLandState = true;
                this.mLastViceScreenPosture = rotation == 1 ? 0 : 1;
            }
            this.mVivoSplitHoverController.setRotationInHover(rotation, true);
            this.mInDeviceHoverState = true;
            updateDisplayFeature(true);
            this.mVivoSplitHoverController.onHoverStateChanged(true);
            VSlog.d(TAG, "enterHoverForOrientationChangeToLandIfNeed, rotation=" + rotation + ",isFromSystem=" + isFromSystem);
            return;
        }
        VSlog.d(TAG, "enterHoverForOrientationChangeToLandIfNeed, failed. , mIsFlodAngleSteady=" + this.mIsFlodAngleSteady + ", mInSuperPowerSave=" + this.mInSuperPowerSave + ", mIsFlodAngleSteadyFreeze=" + this.mIsFlodAngleSteadyFreeze + ", mIsLastAngleSteadyInHover= " + this.mIsLastAngleSteadyInHover);
    }
}
