package com.android.server.policy;

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.ContentObserver;
import android.database.SQLException;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.input.InputManager;
import android.media.AudioManager;
import android.media.AudioSystem;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.PowerManagerInternal;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.UserManager;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import android.util.SparseArray;
import android.view.IWindowManager;
import android.view.KeyEvent;
import android.view.ViewConfiguration;
import android.view.WindowManagerPolicyConstants;
import com.android.internal.policy.IKeyguardDismissCallback;
import com.android.internal.policy.IKeyguardLockedStateListener;
import com.android.internal.widget.LockPatternUtils;
import com.android.server.LocalServices;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.policy.WindowManagerPolicy;
import com.android.server.policy.key.VivoCameraKeyHandler;
import com.android.server.policy.motion.FlipAccidentallyTouch;
import com.android.server.policy.motion.FoldAccidentallyTouch;
import com.android.server.policy.motion.PadGlobalMark;
import com.android.server.policy.motion.ThreeFingerGesture;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import vivo.util.FtFindPhoneLockUtil;

/* loaded from: classes.dex */
public final class VivoWMPHook {
    public static final String ACTION_VIVO_EMM_VOLUMEUP_LONGPRESS = "vivo.app.action.VIVO_EMM_VOLUMEUP_LONGPRESS";
    private static final String ACTION_VIVO_POLICY_MANAGER_STATE_CHANGED = "vivo.app.action.POLICY_MANAGER_STATE_CHANGED";
    static final String CLS_CAMERA = "com.android.camera.CameraActivity";
    private static final String DEBUG_FOLDER = "/data/vivodump";
    private static final String DUMP_FOLDER = "/data/vivo_dumpsys";
    private static final int MSG_LOOP = 0;
    public static final String NIGHT_PEARL_FUNCTION = "screen_off_remind";
    public static final String ONEKEY_START_FUNCTION = "smartkey_primary_switch";
    static final String PKG_CAMERA = "com.android.camera";
    private static final float PROXIMITY_THRESHOLD = 5.0f;
    public static final String TAG = "VivoWMPHook";
    private static final int TYPE_HALL_SENSOR = 66586;
    private static final int VIVO_TRANSACTION_OPERATION_VOLUME_LONGPRESS = 3207;
    public static final String VOLUME_DOUBLE_PRESS = "quick_start_camera_switch";
    private static final long VOLUME_DOUBLE_PRESS_DELAY = 200;
    private static final int VOLUME_UP_LONG_PRESS_TIMEOUT = 200;
    private boolean isVOS_1;
    private LockPatternUtils lockPatternUtils;
    public Context mContext;
    private int mCount;
    private AlertDialog mDialog;
    private FlipAccidentallyTouch mFlipAccidentallyTouch;
    private FoldAccidentallyTouch mFoldAccidentallyTouch;
    private Sensor mHallSensor;
    private boolean mIsFbeProject;
    private SparseArray<IVivoKeyBeforeDispatchingListener> mKeyBeforeDispatchingListeners;
    private SparseArray<IVivoKeyBeforeQueueingListener> mKeyBeforeQueueingListeners;
    private PowerManager.WakeLock mLongPressLock;
    private PadGlobalMark mPadPenGlobalMark;
    private PowerManager mPowerManager;
    private PowerManagerInternal mPowerManagerInternal;
    private Sensor mProximitySensor;
    private SensorManager mSensorManager;
    private SmartClickManager mSmartClickManager;
    private boolean mSmartKeyDisable;
    private ThreeFingerGesture mThreeFingerGesture;
    private UserManager mUserManager;
    public IVivoAdjustmentPolicy mVivoPolicy;
    private VivoPowerKeyOLPListener mVivoPowerKeyOLPListener;
    private long mVolumeDownKeyTime;
    private Handler mWMPHookHandler;
    private ArrayList<IVivoWindowListener> mWindowListeners;
    public IWindowManager mWindowManager;
    public WindowManagerPolicy.WindowManagerFuncs mWindowManagerFuncs;
    private int volumePressCounter;
    private static final long VOLUME_LONG_PRESS_DELAY = ViewConfiguration.getKeyRepeatTimeout() * 2;
    private static final boolean isSupportGlobalGesture = "true".equals(FtFeature.getFeatureAttribute("vivo.software.globalgesture", "global_gesture_support", "false"));
    private final Object mLock = new Object();
    private Handler mHandler = new Handler();
    private File mDumpFolder = null;
    private boolean mVolumeKeyDown = false;
    private boolean mOneKeySwitchOn = false;
    private boolean mProximitySwitchOn = false;
    private boolean mProximiteRegistered = false;
    private boolean mIsNightpearlOpen = false;
    private boolean mHallSensorRegistered = false;
    private boolean mHallLastClose = false;
    private SensorEventListener mProximityListener = new SensorEventListener() { // from class: com.android.server.policy.VivoWMPHook.1
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            float distance = event.values[0];
            if (distance >= 0.0d && distance < VivoWMPHook.PROXIMITY_THRESHOLD && distance < VivoWMPHook.this.mProximitySensor.getMaximumRange()) {
                VivoWMPHook.this.mProximitySwitchOn = true;
                if (VivoWMPHook.this.mHallLastClose) {
                    VivoWMPHook.this.mProximitySwitchOn = false;
                }
            } else {
                VivoWMPHook.this.mProximitySwitchOn = false;
            }
            VLog.d(VivoWMPHook.TAG, "proxiity sensor change keySwitchOn is " + VivoWMPHook.this.mProximitySwitchOn);
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };
    private final SensorEventListener mHallSensorListener = new SensorEventListener() { // from class: com.android.server.policy.VivoWMPHook.2
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            boolean close = event.values[0] == 0.0f;
            VivoWMPHook.this.mHallLastClose = close;
            if (close) {
                VivoWMPHook.this.mProximitySwitchOn = false;
                VivoWMPHook.this.registerProximityListener(false);
            } else {
                VivoWMPHook.this.registerProximityListener(true);
            }
            VLog.d(VivoWMPHook.TAG, "hall sensor change  mHallLastClose= " + VivoWMPHook.this.mHallLastClose + ",keySwitchOn is = " + VivoWMPHook.this.mProximitySwitchOn);
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };
    private Runnable mVolumeLongPressRunnable = new Runnable() { // from class: com.android.server.policy.VivoWMPHook.3
        @Override // java.lang.Runnable
        public void run() {
            VLog.d(VivoWMPHook.TAG, "volume key is long press, do something here.");
            if (VivoWMPHook.this.mVivoPolicy.isAIKeyTriggered()) {
                VLog.d(VivoWMPHook.TAG, "return when ai key isTriggered!");
                return;
            }
            boolean userKeyUnlocked = VivoWMPHook.this.mUserManager.isUserUnlocked();
            VLog.d(VivoWMPHook.TAG, "mIsFbeProject = " + VivoWMPHook.this.mIsFbeProject + " userKeyUnlocked = " + userKeyUnlocked);
            if (VivoWMPHook.this.mIsFbeProject && !userKeyUnlocked) {
                try {
                    VivoWMPHook.this.mPowerManager.wakeUp(SystemClock.uptimeMillis(), "SmartKey");
                    VivoWMPHook.this.mWindowManager.dismissKeyguard((IKeyguardDismissCallback) null, (CharSequence) null);
                    VLog.d(VivoWMPHook.TAG, "Fbe project and unlocked, request dismiss keyguard and return.");
                    return;
                } catch (RemoteException e) {
                    VLog.d(VivoWMPHook.TAG, "Fbe project and unlocked, dismiss keyguard cause exception: " + e);
                    return;
                }
            }
            try {
                synchronized (VivoWMPHook.this.mLongPressLock) {
                    VivoWMPHook.this.mLongPressLock.acquire(1000L);
                }
                VivoWMPHook.this.mHandledByLongPress = true;
                VivoWMPHook.this.volumePressCounter = 0;
                if (VivoWMPHook.this.mVolumeDoubleSwitchOn) {
                    VivoWMPHook.this.mHandler.removeCallbacks(VivoWMPHook.this.mVolumeDoublePressRunnable);
                }
                VivoWMPHook.this.mVivoPolicy.performHapticFeedback(0, false, true);
                Intent oneKeyIntent = new Intent();
                oneKeyIntent.setAction("vivo.action.ACTION_THE_KEY_TO_START_FUNCTIONS");
                oneKeyIntent.setPackage("com.vivo.SmartKey");
                VivoWMPHook.this.mContext.startServiceAsUser(oneKeyIntent, UserHandle.CURRENT);
            } catch (Exception e2) {
                VLog.e(VivoWMPHook.TAG, "Fail to start smartkey service" + e2);
            }
        }
    };
    private Runnable mVolumeDoublePressRunnable = new Runnable() { // from class: com.android.server.policy.VivoWMPHook.4
        @Override // java.lang.Runnable
        public void run() {
            if (VivoWMPHook.this.volumePressCounter == 2) {
                VLog.d(VivoWMPHook.TAG, "volume key double press. will start camera");
                if (VivoWMPHook.this.mVivoPolicy.isAIKeyTriggered()) {
                    VLog.d(VivoWMPHook.TAG, "return when ai key isTriggered!");
                    return;
                }
                boolean userKeyUnlocked = VivoWMPHook.this.mUserManager.isUserUnlocked();
                boolean isKeyguardDisabled = VivoWMPHook.this.lockPatternUtils.isLockScreenDisabled(UserHandle.myUserId());
                VLog.d(VivoWMPHook.TAG, "mIsFbeProject = " + VivoWMPHook.this.mIsFbeProject + " userKeyUnlocked = " + userKeyUnlocked + ", isKeyguardDisabled = " + isKeyguardDisabled);
                if (VivoWMPHook.this.mIsFbeProject && !userKeyUnlocked) {
                    try {
                        VivoWMPHook.this.mPowerManager.wakeUp(SystemClock.uptimeMillis(), "SmartKey");
                        VivoWMPHook.this.mWindowManager.dismissKeyguard((IKeyguardDismissCallback) null, (CharSequence) null);
                        VLog.d(VivoWMPHook.TAG, "Fbe project and unlocked, request dismiss keyguard and return.");
                        return;
                    } catch (RemoteException e) {
                        VLog.d(VivoWMPHook.TAG, "Fbe project and unlocked, dismiss keyguard cause exception: " + e);
                        return;
                    }
                }
                try {
                    synchronized (VivoWMPHook.this.mLongPressLock) {
                        VivoWMPHook.this.mLongPressLock.acquire(1000L);
                    }
                    VivoWMPHook.this.mVivoPolicy.performHapticFeedback(0, false, true);
                    if (VivoWMPHook.this.mOneKeySwitchOn) {
                        VivoWMPHook.this.mHandler.removeCallbacks(VivoWMPHook.this.mVolumeLongPressRunnable);
                    }
                    VivoWMPHook.this.willStartCamera = true;
                    VivoWMPHook.this.mContext.startActivityAsUser(VivoWMPHook.this.getCameraIntent(VivoWMPHook.this.isKeyguardSecureLocked()), UserHandle.CURRENT);
                    if (!VivoWMPHook.this.isKeyguardSecureLocked()) {
                        try {
                            VivoWMPHook.this.mWindowManager.dismissKeyguard((IKeyguardDismissCallback) null, (CharSequence) null);
                            if (isKeyguardDisabled) {
                                VivoWMPHook.this.mPowerManager.wakeUp(SystemClock.uptimeMillis(), "SmartKey");
                            }
                        } catch (Exception e2) {
                            VLog.e(VivoWMPHook.TAG, "Fail to start smartkey service" + e2);
                        }
                    } else {
                        VivoWMPHook.this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.policy.VivoWMPHook.4.1
                            @Override // java.lang.Runnable
                            public void run() {
                                VivoWMPHook.this.mPowerManager.wakeUp(SystemClock.uptimeMillis(), "SmartKey");
                            }
                        }, 250L);
                        VivoWMPHook.this.willStartCamera = false;
                    }
                } catch (Exception e3) {
                    VLog.e(VivoWMPHook.TAG, "Fail to start smartkey service" + e3);
                }
            }
            VivoWMPHook.this.volumePressCounter = 0;
        }
    };
    boolean willStartCamera = false;
    private final IKeyguardLockedStateListener mIKeyguardLockedStateListener = new IKeyguardLockedStateListener.Stub() { // from class: com.android.server.policy.VivoWMPHook.5
        public void onKeyguardLockedStateChanged(boolean isKeyguardLocked) {
            if (!isKeyguardLocked && VivoWMPHook.this.willStartCamera) {
                VivoWMPHook.this.mPowerManager.wakeUp(SystemClock.uptimeMillis(), "SmartKey");
                VivoWMPHook.this.willStartCamera = false;
            }
        }
    };
    private int mTimeIntval = 0;
    private int mFirstTime = 0;
    private boolean mShellEnabled = false;
    private boolean sRun = false;
    private File mDebugFolder = null;
    private boolean mVolumeDoubleSwitchOn = false;
    private boolean mVolumeDoubleNeedFlag = false;
    private boolean mHandledByLongPress = false;
    private KeyEvent mVolumeUpEventDown = null;
    private boolean mVolumeUpLongPressConsumed = false;
    private boolean mVolumeUpInject = false;
    private Runnable mVolumeUpLongPressRunnable = new Runnable() { // from class: com.android.server.policy.VivoWMPHook.10
        @Override // java.lang.Runnable
        public void run() {
            VivoWMPHook.this.mVolumeUpLongPressConsumed = true;
            VivoWMPHook.this.triggerVolumeUpLongPress(VivoWMPHook.this.mVolumeUpEventDown);
        }
    };
    private String mPackageForVolumeUpLongPress = null;
    private BroadcastReceiver mDPMReceiver = new BroadcastReceiver() { // from class: com.android.server.policy.VivoWMPHook.11
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            VLog.d(VivoWMPHook.TAG, "action=" + action + " package=" + VivoWMPHook.this.mPackageForVolumeUpLongPress);
            if (VivoWMPHook.ACTION_VIVO_POLICY_MANAGER_STATE_CHANGED.equals(action)) {
                int poId = intent.getIntExtra("poId", 0);
                if (poId == 0 || poId == VivoWMPHook.VIVO_TRANSACTION_OPERATION_VOLUME_LONGPRESS) {
                    VivoWMPHook.this.mPackageForVolumeUpLongPress = VivoWMPHook.this.getPackageForVolumeUpLongPress();
                }
            }
        }
    };
    private boolean mInUnderWaterCamera = false;

    public interface ShowListener {
        void onShown(IBinder iBinder);
    }

    public Intent getCameraIntent(boolean isSecureLocked) {
        Intent intent = new Intent();
        if (isSecureLocked) {
            intent.addFlags(279035904);
            intent.setAction(VivoCameraKeyHandler.ACTION_START_CAMERA_SECURE);
            intent.putExtra("wave_open_application", "0");
        } else {
            intent.setAction("android.intent.action.MAIN");
            intent.addFlags(807419904);
            intent.addCategory("android.intent.category.LAUNCHER");
            intent.setComponent(new ComponentName("com.android.camera", CLS_CAMERA));
        }
        if (this.mVolumeDoubleNeedFlag) {
            intent.addFlags(32768);
        }
        intent.putExtra("SlideToCamera", "wakeup");
        intent.putExtra("press_quick_open", "1");
        return intent;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isKeyguardSecureLocked() {
        KeyguardManager keyguardManager = (KeyguardManager) this.mContext.getSystemService("keyguard");
        return keyguardManager != null && keyguardManager.isKeyguardLocked() && keyguardManager.isKeyguardSecure();
    }

    public VivoWMPHook(Context context, IWindowManager windowManager, WindowManagerPolicy.WindowManagerFuncs windowManagerFuncs, IVivoAdjustmentPolicy vivoPolicy) {
        boolean z = false;
        this.mSmartKeyDisable = false;
        this.mIsFbeProject = false;
        this.isVOS_1 = false;
        this.mContext = context;
        this.mWindowManager = windowManager;
        this.mWindowManagerFuncs = windowManagerFuncs;
        this.mVivoPolicy = vivoPolicy;
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mProximitySensor = this.mSensorManager.getDefaultSensor(8);
        this.mSmartKeyDisable = checkSmartKeyDisable();
        registerOnekeySettingObserver();
        if (this.mOneKeySwitchOn || this.mVolumeDoubleSwitchOn) {
            registerProximityListener(true);
        }
        this.mHallSensor = this.mSensorManager.getDefaultSensor(TYPE_HALL_SENSOR, true);
        if (this.mOneKeySwitchOn && this.mHallSensor != null) {
            registerHallListener(true);
        }
        VivoPolicyUtil.createInstance(context);
        this.mWindowListeners = new ArrayList<>();
        this.mVivoPowerKeyOLPListener = new VivoPowerKeyOLPListener(context, this.mHandler);
        PowerManager pm = (PowerManager) context.getSystemService("power");
        this.mLongPressLock = pm.newWakeLock(1, "VivoWMPHook.mVolumeKeyWakeLock");
        this.mLongPressLock.setReferenceCounted(true);
        this.mKeyBeforeQueueingListeners = new SparseArray<>();
        this.mKeyBeforeDispatchingListeners = new SparseArray<>();
        VivoWMPHookCreator.createInterceptKeyHandler(this);
        VivoWMPHookCreator.createPointerEventListener(this);
        startDumpThread();
        if ("yes".equals(SystemProperties.get("persist.vivo.abc.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL))) {
            SystemProperties.set("persist.vivo.abc.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL);
        }
        this.mWMPHookHandler = new Handler(VivoWMPHookThread.getHandlerThread().getLooper());
        this.mIsFbeProject = "file".equals(SystemProperties.get("ro.crypto.type", "unknow"));
        this.mUserManager = (UserManager) this.mContext.getSystemService("user");
        this.mPowerManager = (PowerManager) this.mContext.getSystemService("power");
        if ("vos".equals(FtBuild.getOsName()) && "1.0".equals(FtBuild.getOsVersion())) {
            z = true;
        }
        this.isVOS_1 = z;
        this.mSmartClickManager = new SmartClickManager(this.mContext);
        if (!isSupportGlobalGesture) {
            this.mThreeFingerGesture = new ThreeFingerGesture(this.mContext, this, vivoPolicy);
            this.mThreeFingerGesture.register();
        }
        if ("tablet".equals(FtDeviceInfo.getDeviceType())) {
            this.mPadPenGlobalMark = new PadGlobalMark(this.mContext, vivoPolicy);
            this.mPadPenGlobalMark.register();
        }
        this.lockPatternUtils = new LockPatternUtils(context);
    }

    public void systemReady() {
        this.mSmartClickManager.onSystemReady();
        this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.policy.VivoWMPHook.6
            @Override // java.lang.Runnable
            public void run() {
                DevicePolicyManager mDpm = (DevicePolicyManager) VivoWMPHook.this.mContext.getSystemService("device_policy");
                int type = mDpm.getCustomType();
                if (type > 0) {
                    IntentFilter filter = new IntentFilter();
                    filter.addAction(VivoWMPHook.ACTION_VIVO_POLICY_MANAGER_STATE_CHANGED);
                    VivoWMPHook.this.mContext.registerReceiverAsUser(VivoWMPHook.this.mDPMReceiver, UserHandle.ALL, filter, null, null, 2);
                    VivoWMPHook.this.mPackageForVolumeUpLongPress = VivoWMPHook.this.getPackageForVolumeUpLongPress();
                }
            }
        }, 1000L);
        if (this.mThreeFingerGesture != null) {
            this.mThreeFingerGesture.systemReady();
        }
        if ("foldable".equals(FtDeviceInfo.getDeviceType())) {
            this.mFoldAccidentallyTouch = new FoldAccidentallyTouch(this.mContext, VivoWMPHookThread.getHandlerThread().getLooper());
        }
        if (this.mPadPenGlobalMark != null) {
            this.mPadPenGlobalMark.systemReady();
        }
        if ("flip".equals(FtDeviceInfo.getDeviceType())) {
            this.mFlipAccidentallyTouch = new FlipAccidentallyTouch(this.mContext, VivoWMPHookThread.getHandlerThread().getLooper());
        }
        try {
            this.mWindowManager.addKeyguardLockedStateListener(this.mIKeyguardLockedStateListener);
        } catch (RemoteException e) {
            throw e.rethrowFromSystemServer();
        }
    }

    public void registerPointerEventListener(WindowManagerPolicyConstants.PointerEventListener listener, int displayId) {
        this.mWindowManagerFuncs.registerPointerEventListener(listener, displayId);
    }

    public static void printf(String msg) {
        VivoPolicyUtil.printf(TAG, msg);
    }

    private void registerOnekeySettingObserver() {
        ContentResolver resolver = this.mContext.getContentResolver();
        try {
            boolean z = true;
            this.mOneKeySwitchOn = Settings.System.getIntForUser(this.mContext.getContentResolver(), ONEKEY_START_FUNCTION, 1, -2) > 0;
            this.mIsNightpearlOpen = Settings.System.getIntForUser(this.mContext.getContentResolver(), NIGHT_PEARL_FUNCTION, 0, -2) == 1;
            this.mVolumeDoubleSwitchOn = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VOLUME_DOUBLE_PRESS, 0, -2) >= 1;
            if (Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VOLUME_DOUBLE_PRESS, 0, -2) <= 1) {
                z = false;
            }
            this.mVolumeDoubleNeedFlag = z;
            VLog.d(TAG, "registerSettingObserver oneKeySwitchOn = " + this.mOneKeySwitchOn + ", mIsNightpearlOpen = " + this.mIsNightpearlOpen + ", mVolumeDoubleSwitchOn = " + this.mVolumeDoubleSwitchOn);
            resolver.registerContentObserver(Settings.System.getUriFor(ONEKEY_START_FUNCTION), false, new OnekeySettingsObserver(this.mHandler), -1);
            resolver.registerContentObserver(Settings.System.getUriFor(NIGHT_PEARL_FUNCTION), false, new NightpearlSettingsObserver(this.mHandler), -1);
            resolver.registerContentObserver(Settings.Secure.getUriFor(VOLUME_DOUBLE_PRESS), false, new VolumeDoubleSettingsObserver(this.mHandler), -1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerProximityListener(boolean reg) {
        boolean entry = SystemProperties.get("ro.vivo.op.entry", "").contains("CMCC_RW");
        if (this.mSmartKeyDisable || entry) {
            return;
        }
        VLog.d(TAG, "The proximiteRegistered is " + this.mProximiteRegistered + "register is " + reg);
        if (reg && !this.mProximiteRegistered) {
            this.mProximiteRegistered = true;
            this.mSensorManager.registerListener(this.mProximityListener, this.mProximitySensor, 1, this.mHandler);
        } else if (!reg && this.mProximiteRegistered) {
            this.mProximiteRegistered = false;
            this.mSensorManager.unregisterListener(this.mProximityListener);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerHallListener(boolean reg) {
        VLog.d(TAG, "The hallRegistered is " + this.mHallSensorRegistered + ", register is " + reg);
        if (reg && !this.mHallSensorRegistered) {
            this.mHallSensorRegistered = true;
            this.mSensorManager.registerListener(this.mHallSensorListener, this.mHallSensor, 3, this.mHandler);
        } else if (!reg && this.mHallSensorRegistered) {
            this.mHallSensorRegistered = false;
            this.mSensorManager.unregisterListener(this.mHallSensorListener, this.mHallSensor);
        }
    }

    private boolean checkSmartKeyDisable() {
        return !SystemProperties.getBoolean("persist.vivo.smartkey.enable", false);
    }

    public boolean onScreenTurnedOn(ShowListener showListener) {
        if (this.mOneKeySwitchOn || this.mVolumeDoubleSwitchOn) {
            this.mWMPHookHandler.post(new Runnable() { // from class: com.android.server.policy.VivoWMPHook.7
                @Override // java.lang.Runnable
                public void run() {
                    VivoWMPHook.this.registerProximityListener(false);
                    if (VivoWMPHook.this.mHallSensor != null) {
                        VivoWMPHook.this.registerHallListener(false);
                    }
                }
            });
        }
        int size = this.mWindowListeners.size();
        for (int i = 0; i < size; i++) {
            IVivoWindowListener listener = this.mWindowListeners.get(i);
            IBinder windowToken = listener.getWindowToken();
            if (windowToken != null) {
                showListener.onShown(windowToken);
                return true;
            }
        }
        return false;
    }

    public void finishScreenTurningOn(IBinder windowToken) {
        int size = this.mWindowListeners.size();
        for (int i = 0; i < size; i++) {
            IVivoWindowListener listener = this.mWindowListeners.get(i);
            IBinder token = listener.getWindowToken();
            if (windowToken == token) {
                listener.onFinishScreenTurningOn();
                return;
            }
        }
    }

    public void notifyWindowsDrawn(IBinder appToken) {
        int size = this.mWindowListeners.size();
        for (int i = 0; i < size; i++) {
            IVivoWindowListener listener = this.mWindowListeners.get(i);
            IBinder windowToken = listener.getWindowToken();
            if (windowToken != null) {
                listener.notifyWindowsDrawn(appToken);
                return;
            }
        }
    }

    public void onScreenTurnedOff(int displayId) {
        if (this.mOneKeySwitchOn || this.mVolumeDoubleSwitchOn) {
            this.mWMPHookHandler.post(new Runnable() { // from class: com.android.server.policy.VivoWMPHook.8
                @Override // java.lang.Runnable
                public void run() {
                    VivoWMPHook.this.registerProximityListener(true);
                    if (VivoWMPHook.this.mHallSensor != null) {
                        VivoWMPHook.this.registerHallListener(true);
                    }
                }
            });
        }
        if (this.mFoldAccidentallyTouch != null) {
            this.mFoldAccidentallyTouch.onScreenTurnOff(displayId);
        }
        if (this.mFlipAccidentallyTouch != null) {
            this.mFlipAccidentallyTouch.onScreenTurnOff(displayId);
        }
    }

    public void screenTurnedOn(int displayId) {
        if (this.mFoldAccidentallyTouch != null) {
            this.mFoldAccidentallyTouch.onScreenTurnOn(displayId);
        }
        if (this.mFlipAccidentallyTouch != null) {
            this.mFlipAccidentallyTouch.onScreenTurnOn(displayId);
        }
    }

    public void registerWaitingForDrawnWindowListener(IVivoWindowListener listener) {
        if (this.mWindowListeners.contains(listener)) {
            return;
        }
        this.mWindowListeners.add(listener);
    }

    public void unregisterWaitingForDrawnWindowListener(IVivoWindowListener listener) {
        this.mWindowListeners.remove(listener);
    }

    public SparseArray<IVivoKeyBeforeQueueingListener> getKeyBeforeQueueingListener() {
        return this.mKeyBeforeQueueingListeners;
    }

    public void registerKeyBeforeQueueingListener(int keyCode, IVivoKeyBeforeQueueingListener listener) {
        if (keyCode <= 0) {
            VLog.e(TAG, "Invalid keyCode:" + keyCode);
        } else if (this.mKeyBeforeQueueingListeners.get(keyCode) != null) {
            VLog.e(TAG, "registerKeyBeforeQueueingListener: KeyCode=" + keyCode + " has already been registered, please contact the manager.");
        } else {
            this.mKeyBeforeQueueingListeners.put(keyCode, listener);
        }
    }

    public void unregisterKeyBeforeQueueingListener(int keyCode) {
        this.mKeyBeforeQueueingListeners.remove(keyCode);
    }

    public SparseArray<IVivoKeyBeforeDispatchingListener> getKeyBeforeDispatchingListener() {
        return this.mKeyBeforeDispatchingListeners;
    }

    public void registerKeyBeforeDispatchingListener(int keyCode, IVivoKeyBeforeDispatchingListener listener) {
        if (keyCode <= 0) {
            VLog.e(TAG, "Invalid keyCode:" + keyCode);
        } else if (this.mKeyBeforeDispatchingListeners.get(keyCode) != null) {
            VLog.e(TAG, "registerKeyBeforeDispatchingListener: KeyCode=" + keyCode + " has already been registered, please contact the manager.");
        } else {
            this.mKeyBeforeDispatchingListeners.put(keyCode, listener);
        }
    }

    public void unregisterKeyBeforeDispatchingListener(int keyCode) {
        this.mKeyBeforeDispatchingListeners.remove(keyCode);
    }

    boolean isCallActive() {
        TelephonyManager tm = (TelephonyManager) this.mContext.getSystemService("phone");
        if (tm != null) {
            return tm.getCallState() != 0;
        }
        VLog.w(TAG, "isCallActive: couldn't get TelephonyManager reference");
        return false;
    }

    boolean isMusicActive() {
        AudioManager am = (AudioManager) this.mContext.getSystemService("audio");
        if (am != null) {
            return am.isMusicActive() || am.isMusicActiveRemotely() || AudioSystem.isStreamActive(0, 50);
        }
        VLog.w(TAG, "isMusicActive: couldn't get AudioManager reference");
        return false;
    }

    boolean isAlarmActive() {
        boolean isAlarmActive = AudioSystem.isStreamActiveRemotely(4, 0) || AudioSystem.isStreamActive(4, 0);
        return isAlarmActive;
    }

    public boolean checkDropKeyBeforeQueueing(KeyEvent event, int policyFlags, boolean isScreenOn, boolean keyguardActive) throws Throwable {
        boolean isDrop;
        boolean isAlarmActive;
        boolean alarmBoot = SystemProperties.getBoolean(VivoPolicyConstant.KEY_BOOT_REASON, false);
        boolean isDrop2 = alarmBoot;
        if (isScreenOn) {
            this.mHandler.removeCallbacks(this.mVolumeLongPressRunnable);
            this.mHandler.removeCallbacks(this.mVolumeDoublePressRunnable);
        }
        boolean isFromVivoKeyBoard = false;
        if ("tablet".equals(FtDeviceInfo.getDeviceType()) && (event.getKeyCode() == 24 || event.getKeyCode() == 25)) {
            isFromVivoKeyBoard = VivoPhoneWindowManagerImpl.isFromVivoSmartKeyBoard(event);
        }
        if (event.getKeyCode() == 25 && !isFromVivoKeyBoard) {
            if (this.mPowerManagerInternal == null) {
                this.mPowerManagerInternal = (PowerManagerInternal) LocalServices.getService(PowerManagerInternal.class);
            }
            boolean mLastMode = this.mPowerManagerInternal.getLastModeStatus() == 1;
            boolean skipWhenUnderWater = this.mInUnderWaterCamera && topActivityIsCamera();
            boolean spsave = SystemProperties.getBoolean("sys.super_power_save", false);
            boolean smartEnable = (this.isVOS_1 || !this.mOneKeySwitchOn || this.mSmartKeyDisable || this.mProximitySwitchOn || spsave || isScreenOn || mLastMode || skipWhenUnderWater) ? false : true;
            boolean volumeEnable = (this.isVOS_1 || !this.mVolumeDoubleSwitchOn || this.mProximitySwitchOn || spsave || isScreenOn || mLastMode || skipWhenUnderWater) ? false : true;
            VLog.d(TAG, "checkDropKeyBeforeQueueing keyguardActive=" + keyguardActive + " ,isScreenOn=" + isScreenOn + " ,oneKeySwitchOn=" + this.mOneKeySwitchOn + " ,smartKeyDisable=" + this.mSmartKeyDisable + " ,proximityOn=" + this.mProximitySwitchOn + " ,volumeKeyDown=" + this.mVolumeKeyDown + ", volumeDoubleSwitch= " + this.mVolumeDoubleSwitchOn + ", lastMode = " + mLastMode + ", skipWhenUnderWater=" + skipWhenUnderWater);
            if (smartEnable || this.mVolumeKeyDown || volumeEnable) {
                if (!this.mVolumeKeyDown) {
                    isDrop = isDrop2;
                } else {
                    VLog.d(TAG, "checkDropKeyBeforeQueueing volumekey last down,drop true.");
                    isDrop = true;
                }
                boolean isMusicActive = isMusicActive();
                boolean isCallActive = isCallActive();
                boolean isAlarmActive2 = isAlarmActive();
                VLog.d(TAG, "checkDropKeyBeforeQueueing isMusicActive=" + isMusicActive + " ,isCallActive=" + isCallActive + " ,isAlarmActive=" + isAlarmActive2);
                if (!this.mSmartClickManager.isStartWhenInMusic(isMusicActive) || isCallActive || isAlarmActive2) {
                    isAlarmActive = isDrop;
                } else if (event.getAction() == 0) {
                    if (event.getRepeatCount() == 0) {
                        this.mVolumeDownKeyTime = event.getDownTime();
                        VLog.d(TAG, "VolumeKey down post long press runnable.");
                        this.mVolumeKeyDown = true;
                        this.mHandledByLongPress = false;
                        if (smartEnable) {
                            synchronized (this.mLongPressLock) {
                                try {
                                } catch (Throwable th) {
                                    th = th;
                                }
                                try {
                                    if (!this.mLongPressLock.isHeld()) {
                                        this.mLongPressLock.acquire(VOLUME_LONG_PRESS_DELAY * 2);
                                    }
                                    this.mHandler.removeCallbacks(this.mVolumeLongPressRunnable);
                                    this.mHandler.postDelayed(this.mVolumeLongPressRunnable, VOLUME_LONG_PRESS_DELAY);
                                } catch (Throwable th2) {
                                    th = th2;
                                    throw th;
                                }
                            }
                        }
                        if (this.mVolumeDoubleSwitchOn) {
                            this.volumePressCounter++;
                            if (this.volumePressCounter == 2) {
                                VLog.d(TAG, "double press volume");
                                this.mHandler.removeCallbacks(this.mVolumeDoublePressRunnable);
                                this.mHandler.post(this.mVolumeDoublePressRunnable);
                                this.mHandler.removeCallbacks(this.mVolumeLongPressRunnable);
                            }
                        }
                        isDrop2 = true;
                    } else {
                        isAlarmActive = isDrop;
                    }
                } else {
                    VLog.d(TAG, "VolumeKey up remove callback.");
                    if (smartEnable) {
                        synchronized (this.mLongPressLock) {
                            if (this.mLongPressLock.isHeld()) {
                                VLog.d(TAG, "VolumeKey up release lock.");
                                this.mLongPressLock.release();
                            }
                        }
                    }
                    this.mHandler.removeCallbacks(this.mVolumeLongPressRunnable);
                    if (!this.mVolumeDoubleSwitchOn || this.mHandledByLongPress) {
                        isAlarmActive = isDrop;
                    } else {
                        VLog.d(TAG, "will remove volumeDoublePress volumePressCounter = " + this.volumePressCounter);
                        this.mHandler.removeCallbacks(this.mVolumeDoublePressRunnable);
                        isAlarmActive = isDrop;
                        this.mHandler.postDelayed(this.mVolumeDoublePressRunnable, VOLUME_DOUBLE_PRESS_DELAY);
                    }
                }
                isDrop2 = isAlarmActive;
            } else {
                VLog.d(TAG, "smartquick not open.");
            }
            if (event.getKeyCode() == 25 && event.getAction() != 0) {
                this.mVolumeKeyDown = false;
            }
        }
        if (!isFromVivoKeyBoard && event.getKeyCode() == 25 && event.getAction() == 0 && !isScreenOn && this.mVivoPolicy.getDisplay() != null && ((this.mVivoPolicy.getDisplay().getState() == 4 || this.mVivoPolicy.getDisplay().getState() == 3) && !isMusicActive() && !isCallActive())) {
            isDrop2 = true;
            VLog.d(TAG, "Drop volume key during DOZE mode");
        }
        if (event.getKeyCode() == 24 && isSupportVolumeUpLongPress()) {
            if (interceptVolumeUpKey(event, isScreenOn)) {
                return true;
            }
            return isDrop2;
        }
        return isDrop2;
    }

    public boolean checkDisableGlobalActionsDialog() {
        return FtFindPhoneLockUtil.isFindPhoneLocked(this.mContext) || ActivityManager.isUserAMonkey();
    }

    public VivoPowerKeyOLPListener getVivoPowerKeyOLPListener() {
        return this.mVivoPowerKeyOLPListener;
    }

    private void startDumpThread() {
        this.mFirstTime = SystemProperties.getInt("persist.vivo.shell.first", 2) * 60 * 1000;
        this.mTimeIntval = SystemProperties.getInt("persist.vivo.shell.interval", 10) * 60 * 1000;
        this.mShellEnabled = SystemProperties.getBoolean("persist.vivo.shell.enable", false);
        if (!this.mShellEnabled) {
            return;
        }
        VLog.d(TAG, "startDumpThread timeintval = " + this.mTimeIntval + " ,firstTime = " + this.mFirstTime + " ,enabled = " + this.mShellEnabled);
        this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.policy.VivoWMPHook.9
            @Override // java.lang.Runnable
            public void run() {
                VivoWMPHook.this.new SystemDebugPoker().execute(new Void[0]);
            }
        }, this.mFirstTime);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void excuteShell() {
        VLog.d(TAG, "excuteShell timeintval = " + this.mTimeIntval + " ,enabled = " + this.mShellEnabled);
        if (!this.mShellEnabled) {
            return;
        }
        if (this.mDebugFolder == null || !this.mDebugFolder.exists()) {
            boolean done = false;
            try {
                this.mDebugFolder = new File(DEBUG_FOLDER);
                if (!this.mDebugFolder.exists()) {
                    done = this.mDebugFolder.mkdirs();
                }
                VLog.d(TAG, "creat vivodump done = " + done + " ,isExit = " + this.mDebugFolder.exists());
            } catch (Exception e) {
                VLog.w(TAG, "Unable to prepare vivodump file!");
            }
        }
        SimpleDateFormat sDateFormat = new SimpleDateFormat("MM-dd");
        SimpleDateFormat sTimeFormat = new SimpleDateFormat("hh:mm:ss");
        String date = sDateFormat.format(new Date());
        String time = sTimeFormat.format(new Date());
        String str = "/data/vivodump/result_" + date + "_" + time.replaceAll(VivoWmsFoldUiUtil.COLON_SEPARATOR, "-") + ".txt";
    }

    public void onUserSwitched() {
        this.mOneKeySwitchOn = Settings.System.getIntForUser(this.mContext.getContentResolver(), ONEKEY_START_FUNCTION, 1, -2) > 0;
        if (this.mThreeFingerGesture != null) {
            this.mThreeFingerGesture.updateSettings();
        }
        VLog.d(TAG, "onUserSwitched oneKeySwitchOn = " + this.mOneKeySwitchOn);
    }

    private final class OnekeySettingsObserver extends ContentObserver {
        public OnekeySettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            try {
                VivoWMPHook vivoWMPHook = VivoWMPHook.this;
                boolean z = true;
                if (Settings.System.getIntForUser(VivoWMPHook.this.mContext.getContentResolver(), VivoWMPHook.ONEKEY_START_FUNCTION, 1, -2) <= 0) {
                    z = false;
                }
                vivoWMPHook.mOneKeySwitchOn = z;
                VLog.d(VivoWMPHook.TAG, "OnekeySettingsObserver oneKeySwitchOn = " + VivoWMPHook.this.mOneKeySwitchOn);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private final class NightpearlSettingsObserver extends ContentObserver {
        public NightpearlSettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            try {
                VivoWMPHook.this.mIsNightpearlOpen = Settings.System.getIntForUser(VivoWMPHook.this.mContext.getContentResolver(), VivoWMPHook.NIGHT_PEARL_FUNCTION, 0, -2) == 1;
                VLog.d(VivoWMPHook.TAG, "NightpearlSettingsObserver mIsNightpearlOpen = " + VivoWMPHook.this.mIsNightpearlOpen);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    class SystemDebugPoker extends AsyncTask<Void, Void, Void> {
        private boolean mExit = false;

        SystemDebugPoker() {
        }

        public void exit() {
            this.mExit = true;
        }

        /* JADX INFO: Access modifiers changed from: protected */
        @Override // android.os.AsyncTask
        public Void doInBackground(Void... params) throws InterruptedException {
            while (!this.mExit) {
                VivoWMPHook.this.excuteShell();
                try {
                    Thread.sleep(VivoWMPHook.this.mTimeIntval);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            return null;
        }
    }

    private final class VolumeDoubleSettingsObserver extends ContentObserver {
        public VolumeDoubleSettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            try {
                VivoWMPHook.this.mVolumeDoubleSwitchOn = Settings.Secure.getIntForUser(VivoWMPHook.this.mContext.getContentResolver(), VivoWMPHook.VOLUME_DOUBLE_PRESS, 0, -2) >= 1;
                VivoWMPHook.this.mVolumeDoubleNeedFlag = Settings.Secure.getIntForUser(VivoWMPHook.this.mContext.getContentResolver(), VivoWMPHook.VOLUME_DOUBLE_PRESS, 0, -2) > 1;
                VLog.d(VivoWMPHook.TAG, "VolumeDoubleSettingsObserver mVolumeDoubleSwitchOn = " + VivoWMPHook.this.mVolumeDoubleSwitchOn);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private boolean interceptVolumeUpKey(KeyEvent event, boolean isScreenOn) {
        boolean down = event.getAction() == 0;
        if (down) {
            if (this.mVolumeUpEventDown != null && this.mVolumeUpEventDown.getDownTime() == event.getDownTime()) {
                return false;
            }
            this.mVolumeUpEventDown = KeyEvent.obtain(event);
            this.mHandler.removeCallbacks(this.mVolumeUpLongPressRunnable);
            this.mHandler.postDelayed(this.mVolumeUpLongPressRunnable, VOLUME_DOUBLE_PRESS_DELAY);
            synchronized (this.mLongPressLock) {
                if (!isScreenOn) {
                    if (!this.mLongPressLock.isHeld()) {
                        VLog.d(TAG, "volume up long press acquire wakelock");
                        this.mLongPressLock.acquire(400L);
                    }
                }
            }
            return true;
        }
        if (this.mVolumeUpEventDown == null || this.mVolumeUpEventDown.getDownTime() != event.getDownTime()) {
            return false;
        }
        if (!this.mVolumeUpLongPressConsumed) {
            this.mHandler.removeCallbacks(this.mVolumeUpLongPressRunnable);
            if (!this.mVolumeUpInject) {
                VLog.d(TAG, "volume up short press, inject event");
                this.mVolumeUpInject = true;
                InputManager.getInstance().injectInputEvent(this.mVolumeUpEventDown, 0);
                InputManager.getInstance().injectInputEvent(event, 0);
                synchronized (this.mLongPressLock) {
                    if (this.mLongPressLock.isHeld()) {
                        VLog.d(TAG, "volume up long press remove wakelock");
                        this.mLongPressLock.release();
                    }
                }
                return true;
            }
            VLog.d(TAG, "volume up short press up");
            this.mVolumeUpEventDown.recycle();
            this.mVolumeUpEventDown = null;
            this.mVolumeUpLongPressConsumed = false;
            this.mVolumeUpInject = false;
            return false;
        }
        VLog.d(TAG, "volume up long press up");
        this.mVolumeUpEventDown.recycle();
        this.mVolumeUpEventDown = null;
        this.mVolumeUpLongPressConsumed = false;
        triggerVolumeUpLongPress(event);
        return true;
    }

    private boolean isSupportVolumeUpLongPress() {
        boolean isSupport = false;
        if (this.mPackageForVolumeUpLongPress != null && !(isSupport = isPackageValid(this.mPackageForVolumeUpLongPress))) {
            VLog.d(TAG, "cannot find package or corresponding service:" + this.mPackageForVolumeUpLongPress);
        }
        return isSupport;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void triggerVolumeUpLongPress(KeyEvent event) {
        boolean userKeyUnlocked = this.mUserManager.isUserUnlocked();
        if (this.mIsFbeProject && !userKeyUnlocked) {
            try {
                this.mPowerManager.wakeUp(SystemClock.uptimeMillis(), "VolumeUpLongPressKey");
                this.mWindowManager.dismissKeyguard((IKeyguardDismissCallback) null, (CharSequence) null);
                VLog.d(TAG, "Fbe project and unlocked, request dismiss keyguard and return.");
                return;
            } catch (RemoteException e) {
                VLog.d(TAG, "Fbe project and unlocked, dismiss keyguard cause exception: " + e);
                return;
            }
        }
        boolean down = event.getAction() == 0;
        VLog.d(TAG, "triggerVolumeUpLongPress keycode=" + event.getKeyCode() + " down=" + down + " mPackageForVolumeUpLongPress=" + this.mPackageForVolumeUpLongPress);
        if (this.mPackageForVolumeUpLongPress == null) {
            VLog.d(TAG, "volume up long press package is null");
            return;
        }
        try {
            Intent intent = new Intent();
            intent.setAction(ACTION_VIVO_EMM_VOLUMEUP_LONGPRESS);
            intent.setPackage(this.mPackageForVolumeUpLongPress);
            intent.putExtra(VivoMultiLandsConstants.ACTION, down ? 0 : 1);
            this.mContext.startForegroundServiceAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e2) {
            VLog.e(TAG, "Fail to start service" + e2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getPackageForVolumeUpLongPress() {
        DevicePolicyManager mDpm = (DevicePolicyManager) this.mContext.getSystemService("device_policy");
        Bundle bundle = mDpm.getInfoDeviceTransaction(null, VIVO_TRANSACTION_OPERATION_VOLUME_LONGPRESS, null);
        if (bundle == null) {
            return null;
        }
        return bundle.getString("package_name");
    }

    private boolean isPackageValid(String pkg) {
        if (TextUtils.isEmpty(pkg)) {
            return false;
        }
        Intent intent = new Intent(ACTION_VIVO_EMM_VOLUMEUP_LONGPRESS);
        PackageManager pms = this.mContext.getPackageManager();
        List<ResolveInfo> list = pms.queryIntentServices(intent, 786496);
        if (list == null) {
            return false;
        }
        for (ResolveInfo resolveInfo : list) {
            if (pkg.equals(resolveInfo.serviceInfo.packageName)) {
                return true;
            }
        }
        return false;
    }

    public void resetThreeFingerGesture() {
        if (this.mThreeFingerGesture != null) {
            this.mThreeFingerGesture.resetThreeFingerGesture();
        }
    }

    public void setUnderWaterSetting(boolean underWater) {
        this.mInUnderWaterCamera = underWater;
    }

    private boolean topActivityIsCamera() {
        return "com.android.camera".equals(getTopApp());
    }

    private String getTopApp() throws SecurityException {
        ActivityManager am = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        List<ActivityManager.RunningTaskInfo> runningTasks = am.getRunningTasks(1);
        if (runningTasks == null || runningTasks.isEmpty()) {
            return "";
        }
        ActivityManager.RunningTaskInfo taskInfo = runningTasks.get(0);
        String topActivity = taskInfo.baseActivity.getPackageName();
        return topActivity;
    }

    public boolean getProximitySwitchOn() {
        return this.mProximitySwitchOn;
    }
}
