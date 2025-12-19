package com.android.server.power;

import android.app.ActivityManager;
import android.app.ActivityManagerInternal;
import android.app.IActivityManager;
import android.app.IVivoProcessObserver;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.SystemSensorManager;
import android.hardware.display.DisplayManager;
import android.hardware.display.DisplayManagerInternal;
import android.hardware.display.VivoDisplayStateInternal;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.multidisplay.MultiDisplayManagerInternal;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.WorkSource;
import android.provider.Settings;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import com.android.server.IoThread;
import com.android.server.LocalServices;
import com.android.server.display.color.displayenhance.DisplayEnhanceNovaUsecaseController;
import com.android.server.display.color.displayenhance.VivoDisplayEnhanceManagerService;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.input.InputManagerInternal;
import com.android.server.lights.LogicalLight;
import com.android.server.location.vcode.TaskRGC;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor;
import com.android.server.policy.VivoPolicyConstant;
import com.android.server.power.PowerManagerService;
import com.android.server.wm.SnapshotWindow;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.android.server.wm.WindowManagerInternal;
import com.vivo.common.utils.VLog;
import com.vivo.fingerprint.DeviceStateMonitor;
import com.vivo.fingerprint.keyguard.FingerprintKeyguardInternal;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.sensor.implement.VivoSensorImpl;
import com.vivo.sensor.info.VivoSensorCallback;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.touchscreen.TouchScreenService;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoPowerManagerServiceImpl implements IVivoPowerManagerService {
    private static final int BUTTON_LIGHT_ON_DELAY = 100;
    private static final int CALL_STATE_DIALING = 2;
    private static final int CALL_STATE_IDLE = 0;
    private static final int CALL_STATE_OFFHOOK = 3;
    private static final int CALL_STATE_RINGING = 1;
    private static boolean DEBUG = false;
    private static boolean DEBUG_POWER = false;
    private static final int DEFAULT_SCREEN_OFF_TIMEOUT = 30000;
    private static final int DEFAULT_SCREEN_OFF_TIMEOUT_SECOND = 15000;
    private static final int DUMP_TIMEOUT = 30000;
    private static final int INVALID_PID = -99;
    private static final boolean IS_IC_INPUT;
    private static final boolean IS_POWER_LOG_CTRL_OPEN;
    private static final String KEY_VIVO_LOG_CTRL = "persist.sys.log.ctrl";
    private static final String KEY_VIVO_POWER_LOG_CTRL = "persist.sys.power.log.ctrl";
    private static final float MAXIMUM_SCREEN_DIM_RATIO = 0.5f;
    private static final int MSG_BUTTON_LIGHT_ON = 11;
    private static final int MSG_DUMP_TIMEOUT = 12;
    private static final int MSG_FOREGROUND_ACTIVITIES_CHANGED = 1;
    private static final String TAG = "VivoPowerManagerService";
    private static final int TYPE_HALL_SENSOR = 66586;
    private static final int USER_ACTIVITY_BUTTON_BRIGHT = 8;
    private static final String WAKE_UP_FOR_AIKEY = "AiKey";
    public static final int WAKE_UP_FOR_AIKEY_REASON = 57;
    public static final int WAKE_UP_FOR_DEFAULT_REASON = 50;
    private static final String WAKE_UP_FOR_DEVICEEXPAND = "server.display:unfold";
    public static final int WAKE_UP_FOR_DEVICEEXPAND_REASON = 63;
    public static final int WAKE_UP_FOR_DOUBLETAP_REASON = 51;
    private static final String WAKE_UP_FOR_DOUBLE_TAP = "double-tap";
    private static final String WAKE_UP_FOR_FACE = "FaceKey";
    public static final int WAKE_UP_FOR_FACE_REASON = 59;
    private static final String WAKE_UP_FOR_FLINGERPRINT = "android.policy:FINGERPRINT";
    public static final int WAKE_UP_FOR_FLINGERPRINT_REASON = 52;
    public static final String WAKE_UP_FOR_FORCE_LONG_PRESS = "longPressForceOn";
    public static final int WAKE_UP_FOR_FORCE_LONG_PRESS_REASON = 65;
    private static final String WAKE_UP_FOR_HALL = "android.server.power:onHallSensorOpen";
    public static final int WAKE_UP_FOR_HALL_REASON = 64;
    public static final String WAKE_UP_FOR_INPlUGED = "android.server.power:PLUGGED:true";
    public static final int WAKE_UP_FOR_INPlUGED_REASON = 68;
    private static final String WAKE_UP_FOR_POCKETMODE = "PocketMode";
    public static final int WAKE_UP_FOR_POCKETMODE_REASON = 53;
    private static final String WAKE_UP_FOR_RAISEUP = "RaiseUpWakeService";
    public static final int WAKE_UP_FOR_RAISEUP_REASON = 54;
    private static final String WAKE_UP_FOR_SMARTKEY = "SmartKey";
    public static final int WAKE_UP_FOR_SMARTKEY_REASON = 56;
    private static final String WAKE_UP_FOR_SMARTWAKE = "SmartWake";
    public static final int WAKE_UP_FOR_SMARTWAKE_REASON = 58;
    public static final String WAKE_UP_FOR_TRIGGER_NOTIFICATION = "com.android.systemUI:triggerNotification";
    public static final int WAKE_UP_FOR_TRIGGER_NOTIFICATION_REASON = 66;
    public static final String WAKE_UP_FOR_UNPlUGED = "android.server.power:PLUGGED:false";
    public static final int WAKE_UP_FOR_UNPlUGED_REASON = 67;
    private static final String WAKE_UP_FOR_VIVO_HALL_SENSOR = "com.android.systemUI:HALL_SENSOR";
    public static final int WAKE_UP_FOR_VIVO_HALL_SENSOR_REASON = 62;
    private static final String WAKE_UP_FOR_VIVO_KEYBOARD = "SmartKeyboard";
    public static final int WAKE_UP_FOR_VIVO_KEYBOARD_REASON = 60;
    private static final String WAKE_UP_FOR_VIVO_TOUCHPAD = "SmartTouchpad";
    public static final int WAKE_UP_FOR_VIVO_TOUCHPAD_REASON = 61;
    private static final String WAKE_UP_FOR_WAKEUPKEY = "android.policy:POWER";
    public static final int WAKE_UP_FOR_WAKEUPKEYT_REASON = 55;
    private static final boolean isCoverScreenControlSupport;
    private static final boolean isHallScreenControlSupport;
    private static final boolean isWakeLockControlOn;
    static boolean mBatteryHighTemperature;
    static boolean mBatteryLow;
    private static WindowManagerInternal mWindowManagerInternal;
    private int DISPLAY_ID_SECONDARY;
    final ArrayList<String> MUSIC_APP_LIST;
    private boolean isButtonLightSpecialScene;
    private boolean isButtonLightSpecialSceneException;
    private IActivityManager mActivityManager;
    private ActivityManagerInternal mActivityManagerInternal;
    private AudioManager mAudioManager;
    private LogicalLight mBacklight;
    private LogicalLight mButtonLight;
    private boolean mButtonLightAlwaysOn;
    private boolean mButtonLightSensorControl;
    private boolean mButtonLightSensorLastActive;
    private boolean mColorFadeAnimationOn;
    private Context mContext;
    private int mCurrentActivityPid;
    private DisplayManagerInternal.DisplayPowerRequest mDisplayPowerRequest;
    private DumpTimeoutHandler mDumpTimeoutHandler;
    private FingerprintKeyguardInternal mFingerprintUnlockController;
    private boolean mFoldRequestDoze;
    private Sensor mHallSensor;
    private final SensorEventListener mHallSensorListener;
    private PowerManagerHandler mHandler;
    private InputManagerInternal mInputManagerInternal;
    private boolean mIsExtendAutoLockScreenTimeOpen;
    private boolean mIsForegoundOfCamera;
    private boolean mIsInCareermodeEntry;
    private boolean mIsInitForCoverSwitch;
    private boolean mIsKeyguarLocked;
    private boolean mIsMediaPlaying;
    private boolean mIsMediaVolumeOpen;
    private boolean mIsProfessionModeOpen;
    private boolean mIsProfessionModeStateOpen;
    private final boolean mIsProfessionModeSupport;
    private boolean mLastClose;
    private long mLastUserActivityButtonTime;
    private int mLastWakeLockSummary;
    SensorEventListener mLightListenerForButtonLightControl;
    private Sensor mLightSensorForButtonLightControl;
    private MultiDisplayManagerInternal mMultiDisplayManagerInternal;
    private boolean mNeedNotifyNightPearl;
    private ArrayList<PowerManagerService.WakeLock> mNewFrozenWakelockForSourceWork;
    private DisplayEnhanceNovaUsecaseController mNovaUsecaseController;
    private PowerDataReport mPowerDataReport;
    private PowerManagerService mPowerManagerService;
    private IVivoProcessObserver mProcessObserver;
    private final String mProductName;
    private Runnable mRegisterRunnable;
    private SystemAutoRecoverManagerInternal mSARI;
    private long mScreenOffTimeoutSettingSecond;
    private SensorManager mSensorManager;
    private SnapshotWindow mSnapshotWin;
    private Runnable mStartNightPearlServiceForKey;
    private Runnable mStartNightPearlServiceForPlug;
    private VivoDisplayStateInternal mVivoDisplayStateInternal;
    public VivoSensorCallback.PMSCallback mVivoSensorCallback;
    private VivoSensorImpl mVivoSensorImpl;
    private Handler mWakeLockControlHandler;
    private HandlerThread mWakeLockControlThread;
    private ArrayMap<Integer, Integer> mWakelocksForUid;
    private final AudioManager.AudioPlaybackCallback myAudioPlayback;
    private static final boolean IS_ENG = Build.TYPE.equals("eng");
    private static final boolean IS_LOG_CTRL_OPEN = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private boolean mButtonLightOn = false;
    private int buttonLightControlMode = 0;
    private boolean isHolsterHasWindow = "Have_holster_with_window".equalsIgnoreCase(SystemProperties.get("persist.vivo.phone.holster", (String) null));
    private boolean isPhoneStateIdle = true;
    private boolean isPhoneStateRing = false;
    private boolean isPhoneStateDialing = false;
    private boolean isKeyguarActive = false;
    private final int MAX_SUPPORTED_BUTTON_LIGHT_VALUE = 255;
    private final int MSG_CLEAR_BUTTON_REFECLT = 99;
    private boolean isButtonNeedReflectGlobal = false;
    private ArrayList<Integer> mTopPids = new ArrayList<>();
    private String[] mWhitePkgList = {"com.tencent.mm", "com.tencent.mobileqq", "com.iqoo.engineermode"};
    private ArrayList<Integer> mWhiteUidList = new ArrayList<>();
    int mEngineerModeUid = -1;
    int myPid = Process.myPid();
    DisplayManager mDisplayManager = null;
    private boolean mPrimaryDisplayDozeRequired = false;
    private boolean mSecondaryDisplayDozeRequired = false;
    private int mPhoneCallState = 0;
    private int mWakeUpReason = 1;
    private int mZenMode = 0;
    private final long TWO_MINUTES = 120000;
    private final long FIVE_MINUTES = TaskRGC.FLESH_TIME_THREDSHOLD;
    private ScreenOffTimeoutInfo mScreenOffTimeoutInfo = null;
    private boolean mIsHallScreenControlOn = false;
    private int mCurrentFoldState = 0;
    private int mLastFoldState = 0;
    private boolean mLastCovered = false;
    private boolean mBlockWakeLock = false;
    private TelephonyManager mTelephonyManager = null;
    private final boolean mIsFlipPhone = "flip".equals(SystemProperties.get(LcmProperty.VIVO_DEVICE_TYPE, ""));

    static {
        DEBUG = IS_LOG_CTRL_OPEN || IS_ENG;
        IS_POWER_LOG_CTRL_OPEN = SystemProperties.get(KEY_VIVO_POWER_LOG_CTRL, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
        DEBUG_POWER = IS_POWER_LOG_CTRL_OPEN;
        isWakeLockControlOn = FtFeature.isFeatureSupport("vivo.software.wakelockcontrol");
        isHallScreenControlSupport = FtFeature.isFeatureSupport("vivo.software.hallscreencontrol");
        isCoverScreenControlSupport = FtFeature.isFeatureSupport("vivo.software.coverscreencontrol");
        IS_IC_INPUT = SystemProperties.getInt("ro.vendor.vivo.machine_cover_hall_mode", -1) == 2;
    }

    public VivoPowerManagerServiceImpl(Context context, PowerManagerService powerManagerService, DisplayManagerInternal.DisplayPowerRequest displaypowerrequest) {
        boolean z;
        this.DISPLAY_ID_SECONDARY = 4096;
        if (!FtFeature.isFeatureSupport("vivo.software.professionmode") || !"Amoled".equals(SystemProperties.get(LcmProperty.PANEL_TYPE))) {
            z = false;
        } else {
            z = true;
        }
        this.mIsProfessionModeSupport = z;
        this.mNovaUsecaseController = DisplayEnhanceNovaUsecaseController.getInstance();
        this.MUSIC_APP_LIST = new ArrayList<String>() { // from class: com.android.server.power.VivoPowerManagerServiceImpl.1
            {
                add("com.netease.cloudmusic");
                add("com.tencent.qqmusic");
                add("cmccwm.mobilemusic");
                add("com.kugou.android");
                add("com.tencent.karaoke");
                add("com.ximalaya.ting.android");
                add("com.android.bbkmusic");
                add("cn.kuwo.player");
                add("com.kuaiyin.player");
            }
        };
        this.mVivoSensorCallback = new VivoSensorCallback.PMSCallback() { // from class: com.android.server.power.VivoPowerManagerServiceImpl.2
            public void wakeUpSystem(String details) {
                VSlog.d(VivoPowerManagerServiceImpl.TAG, "ANTI-MIS: logout, wakeUp details = " + details);
            }

            public int countBrightFullLocks() {
                int size = VivoPowerManagerServiceImpl.this.mPowerManagerService.mWakeLocks.size();
                int counts = 0;
                String strPartials = "brightFullLocks: = {";
                for (int i = 0; i < size; i++) {
                    PowerManagerService.WakeLock wakeLock = (PowerManagerService.WakeLock) VivoPowerManagerServiceImpl.this.mPowerManagerService.mWakeLocks.get(i);
                    switch (wakeLock.mFlags & 65535) {
                        case 6:
                        case 26:
                            counts++;
                            strPartials = strPartials + " mTag = " + wakeLock.mTag;
                            break;
                        case 10:
                            counts++;
                            strPartials = strPartials + " mTag = " + wakeLock.mTag;
                            break;
                    }
                }
                if (VivoPowerManagerServiceImpl.DEBUG) {
                    if (counts == 0) {
                        VSlog.d(VivoPowerManagerServiceImpl.TAG, "ANTI-MIS: countBrightFullLocks counts = 0");
                    } else {
                        VSlog.d(VivoPowerManagerServiceImpl.TAG, "ANTI-MIS: countBrightFullLocks " + strPartials + "}");
                    }
                }
                return counts;
            }
        };
        this.mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.android.server.power.VivoPowerManagerServiceImpl.3
            public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
                if (VivoPowerManagerServiceImpl.DEBUG) {
                    VSlog.d(VivoPowerManagerServiceImpl.TAG, "onForegroundActivityChanged PID = " + pid + " ,uid = " + uid + " ,foregroundActivities = " + foregroundActivities);
                }
                if (foregroundActivities) {
                    VivoPowerManagerServiceImpl.this.mCurrentActivityPid = pid;
                    VivoPowerManagerServiceImpl.this.foregoundOfCameraStateChanged();
                }
                VivoPowerManagerServiceImpl.this.mWakeLockControlHandler.obtainMessage(1, pid, uid, Boolean.valueOf(foregroundActivities)).sendToTarget();
            }

            public void onProcessDied(int pid, int uid, String packageName, String processName) {
                VivoPowerManagerServiceImpl.this.mWakeLockControlHandler.obtainMessage(1, pid, uid, false).sendToTarget();
            }

            public void onProcessStateChanged(int pid, int uid, int procState) throws RemoteException {
            }

            public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
            }

            public void onProcessCreated(int pid, int uid, String packageName, String processName) {
            }
        };
        this.mLightListenerForButtonLightControl = new SensorEventListener() { // from class: com.android.server.power.VivoPowerManagerServiceImpl.4
            int totalValueInThreeSeconds = 0;
            int countNumberInThreeSeconds = 1;
            long now = SystemClock.uptimeMillis();

            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) {
                int avgValue;
                boolean active;
                synchronized (VivoPowerManagerServiceImpl.this.mPowerManagerService.mLock) {
                    int value = (int) event.values[0];
                    int value2 = (int) ((value * 500.0f) / Float.parseFloat(SystemProperties.get(LcmProperty.LIGHT_THRESHOLD, LcmProperty.DEFAULT_LIGHT_THRESHOLD)));
                    if (SystemClock.uptimeMillis() - this.now <= 3000) {
                        this.totalValueInThreeSeconds += value2;
                        this.countNumberInThreeSeconds++;
                    } else {
                        if (this.countNumberInThreeSeconds > 1) {
                            avgValue = this.totalValueInThreeSeconds / (this.countNumberInThreeSeconds - 1);
                        } else {
                            avgValue = this.totalValueInThreeSeconds / this.countNumberInThreeSeconds;
                        }
                        this.totalValueInThreeSeconds = 0;
                        this.countNumberInThreeSeconds = 1;
                        this.now = SystemClock.uptimeMillis();
                        if (VivoPowerManagerServiceImpl.this.mButtonLightSensorLastActive) {
                            active = avgValue < 15;
                        } else {
                            active = avgValue <= 4;
                        }
                        if (VivoPowerManagerServiceImpl.this.mButtonLightSensorLastActive != active) {
                            VivoPowerManagerServiceImpl.this.mButtonLightSensorLastActive = active;
                            VivoPowerManagerServiceImpl.this.mButtonLightOn = active;
                        }
                    }
                }
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
        this.mRegisterRunnable = new Runnable() { // from class: com.android.server.power.VivoPowerManagerServiceImpl.8
            @Override // java.lang.Runnable
            public void run() {
                VivoPowerManagerServiceImpl.this.registerLogBroadcast(VivoPowerManagerServiceImpl.this.mContext);
            }
        };
        this.mHallSensorListener = new SensorEventListener() { // from class: com.android.server.power.VivoPowerManagerServiceImpl.9
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) {
                if (event.values[0] == 0.0f || event.values[0] == 1.0f) {
                    boolean close = event.values[0] == 0.0f;
                    if (close != VivoPowerManagerServiceImpl.this.mLastClose) {
                        VivoPowerManagerServiceImpl.this.handleHallSensorEvent(close);
                    }
                }
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
        this.mNeedNotifyNightPearl = false;
        this.mStartNightPearlServiceForKey = new Runnable() { // from class: com.android.server.power.VivoPowerManagerServiceImpl.10
            @Override // java.lang.Runnable
            public void run() {
                VivoPowerManagerServiceImpl.this.startNightPearlServiceForHallState(2);
            }
        };
        this.mStartNightPearlServiceForPlug = new Runnable() { // from class: com.android.server.power.VivoPowerManagerServiceImpl.11
            @Override // java.lang.Runnable
            public void run() {
                VivoPowerManagerServiceImpl.this.startNightPearlServiceForHallState(3);
            }
        };
        this.mLastWakeLockSummary = -1;
        this.mWakelocksForUid = new ArrayMap<>();
        this.mNewFrozenWakelockForSourceWork = new ArrayList<>();
        this.myAudioPlayback = new AudioManager.AudioPlaybackCallback() { // from class: com.android.server.power.VivoPowerManagerServiceImpl.14
            @Override // android.media.AudioManager.AudioPlaybackCallback
            public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> configs) {
                if (isMediaPlaying(configs)) {
                    VivoPowerManagerServiceImpl.this.mIsMediaPlaying = true;
                } else {
                    VivoPowerManagerServiceImpl.this.mIsMediaPlaying = false;
                }
            }

            private boolean isMediaPlaying(List<AudioPlaybackConfiguration> configs) {
                for (AudioPlaybackConfiguration config : configs) {
                    AudioAttributes attr = config.getAudioAttributes();
                    if (config.isActive() && (attr.getUsage() == 1 || attr.getUsage() == 14 || attr.getUsage() == 0)) {
                        return true;
                    }
                }
                return false;
            }
        };
        this.mSARI = null;
        this.mContext = context;
        this.mPowerManagerService = powerManagerService;
        this.mDisplayPowerRequest = displaypowerrequest;
        if ("flip".equals(FtDeviceInfo.getDeviceType())) {
            this.DISPLAY_ID_SECONDARY = 1;
        }
        this.mWakeLockControlThread = new HandlerThread("WakelockControl");
        this.mWakeLockControlThread.start();
        this.mWakeLockControlHandler = new WakeLockControlHandler(this.mWakeLockControlThread.getLooper());
        this.mDumpTimeoutHandler = new DumpTimeoutHandler(IoThread.getHandler().getLooper());
        this.mProductName = FtBuild.getProductName();
    }

    public void isDebugAllow() {
        PowerManagerService.DEBUG = DEBUG;
        PowerManagerService.DEBUG_SPEW = DEBUG;
    }

    private final class PowerManagerHandler extends Handler {
        public PowerManagerHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 11:
                    if (VivoPowerManagerServiceImpl.this.mButtonLight != null) {
                        VivoPowerManagerServiceImpl.this.mButtonLight.setBrightness(255.0f);
                        VSlog.d(VivoPowerManagerServiceImpl.TAG, "handleMessage MSG_BUTTON_LIGHT_ON");
                        break;
                    }
                    break;
                case 99:
                    VivoPowerManagerServiceImpl.this.isButtonNeedReflectGlobal = false;
                    break;
            }
        }
    }

    private final class ShutDownReceiver extends BroadcastReceiver {
        private ShutDownReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            synchronized (VivoPowerManagerServiceImpl.this.mPowerManagerService.mLock) {
                VSlog.d(VivoPowerManagerServiceImpl.TAG, "receive shutdown broadcast,turn off button light.");
                VivoPowerManagerServiceImpl.this.mButtonLightOn = false;
                VivoPowerManagerServiceImpl.this.mButtonLightAlwaysOn = false;
                VivoPowerManagerServiceImpl.this.mHandler.removeMessages(11);
                if (VivoPowerManagerServiceImpl.this.mButtonLight != null) {
                    VivoPowerManagerServiceImpl.this.mButtonLight.turnOff();
                    VSlog.d(VivoPowerManagerServiceImpl.TAG, "receive shutdown broadcast, button light turn off");
                }
            }
        }
    }

    public void systemReady_step1() throws PackageManager.NameNotFoundException {
        this.mHandler = new PowerManagerHandler(this.mPowerManagerService.mHandlerThread.getLooper());
        this.mSensorManager = new SystemSensorManager(this.mContext, this.mHandler.getLooper());
        this.mPowerManagerService.mWirelessChargerDetector = this.mPowerManagerService.mInjector.createWirelessChargerDetector(this.mSensorManager, this.mPowerManagerService.mInjector.createSuspendBlocker(this.mPowerManagerService, "PowerManagerService.WirelessChargerDetector"), this.mHandler);
        this.mPowerManagerService.mDisplayManagerInternal.initPowerManagement(this.mPowerManagerService.mDisplayPowerCallbacks, this.mHandler, this.mSensorManager);
        this.mActivityManagerInternal = (ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class);
        if ("tablet".equals(FtDeviceInfo.getDeviceType())) {
            PowerManagerService.DEFAULT_SCREEN_OFF_TIMEOUT = 120000;
        } else {
            PowerManagerService.DEFAULT_SCREEN_OFF_TIMEOUT = 30000;
        }
        this.mButtonLight = this.mPowerManagerService.mLightsManager.getLight(2);
        this.mBacklight = this.mPowerManagerService.mLightsManager.getLight(0);
        getWhiteUidList();
        this.buttonLightControlMode = Settings.System.getInt(this.mContext.getContentResolver(), "key_button_light_control_mode", 3);
        VLog.d(TAG, "the mode acquired from database  mode = " + this.buttonLightControlMode);
        switch (this.buttonLightControlMode) {
            case 0:
                this.mButtonLightOn = true;
                this.mButtonLightAlwaysOn = false;
                this.mButtonLightSensorControl = false;
                break;
            case 1:
                this.mButtonLightOn = true;
                this.mButtonLightAlwaysOn = false;
                this.mButtonLightSensorControl = false;
                break;
            case 2:
                this.mButtonLightOn = true;
                this.mButtonLightAlwaysOn = true;
                this.mButtonLightSensorControl = false;
                break;
            case 3:
                this.mButtonLightOn = false;
                this.mButtonLightAlwaysOn = false;
                this.mButtonLightSensorControl = false;
                break;
            case 4:
                this.mButtonLightOn = true;
                this.mButtonLightAlwaysOn = false;
                this.mButtonLightSensorControl = true;
                this.mSensorManager.registerListener(this.mLightListenerForButtonLightControl, this.mLightSensorForButtonLightControl, 3);
                this.mButtonLightSensorLastActive = false;
                break;
            default:
                VLog.d(TAG, "the mode acquired from database is not supported yet mode = " + this.buttonLightControlMode);
                break;
        }
        this.mHandler.post(this.mRegisterRunnable);
        FingerprintKeyguardInternal fingerprintUnlockController = getFingerprintUnlockController();
        if (fingerprintUnlockController != null) {
            fingerprintUnlockController.setPowerManagerHandler(this.mHandler);
            fingerprintUnlockController.setFingerprintWakeUpCallback(new FingerprintWakeUpCallback());
        } else {
            VSlog.w(TAG, "fingerprintUnlockController is null!");
        }
        this.mHallSensor = this.mSensorManager.getDefaultSensor(TYPE_HALL_SENSOR, true);
        this.mTelephonyManager = (TelephonyManager) this.mContext.getSystemService("phone");
        this.mAudioManager = (AudioManager) this.mContext.getSystemService("audio");
    }

    public void systemReady_step2() {
        this.mActivityManager = ActivityManager.getService();
        VSlog.d(TAG, "isWakeLockControlOn = " + isWakeLockControlOn);
        if (isWakeLockControlOn) {
            try {
                this.mActivityManager.registerVivoProcessObserver(this.mProcessObserver, 5);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        ContentResolver contentResolver = this.mContext.getContentResolver();
        contentResolver.registerContentObserver(Settings.Global.getUriFor("zen_mode"), false, this.mPowerManagerService.mSettingsObserver, -1);
        contentResolver.registerContentObserver(Settings.System.getUriFor("global_animation_color_fade_style"), false, this.mPowerManagerService.mSettingsObserver, -1);
        contentResolver.registerContentObserver(Settings.System.getUriFor("easy_share_force_brightness_off"), false, this.mPowerManagerService.mSettingsObserver, -1);
        if (this.mIsFlipPhone) {
            contentResolver.registerContentObserver(Settings.System.getUriFor("screen_off_timeout_second"), false, this.mPowerManagerService.mSettingsObserver, -1);
        }
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.ACTION_SHUTDOWN");
        intentFilter.setPriority(1000);
        this.mContext.registerReceiver(new ShutDownReceiver(), intentFilter, null, this.mHandler);
        IntentFilter intentFilter2 = new IntentFilter();
        intentFilter2.addAction("android.media.VOLUME_CHANGED_ACTION");
        this.mContext.registerReceiver(new AudioVolumeRevice(), intentFilter2, null, this.mHandler, 2);
        this.mAudioManager.registerAudioPlaybackCallback(this.myAudioPlayback, this.mHandler);
        this.mDisplayManager = (DisplayManager) this.mContext.getSystemService("display");
        this.mVivoSensorImpl = VivoSensorImpl.getInstance(this.mContext);
        this.mVivoSensorImpl.setPMSCallback(this.mDisplayPowerRequest, this.mVivoSensorCallback);
        if (isHallScreenControlSupport) {
            contentResolver.registerContentObserver(Settings.Global.getUriFor(TouchScreenService.HOLSTER_OPERATION_SWITCH), false, this.mPowerManagerService.mSettingsObserver, -1);
        }
        if (this.mIsProfessionModeSupport) {
            contentResolver.registerContentObserver(Settings.Secure.getUriFor(CareerModeMonitor.SETTINGS_KEY_CAREER_MODE_ENABLED), false, this.mPowerManagerService.mSettingsObserver, -1);
            contentResolver.registerContentObserver(Settings.Secure.getUriFor("vivo_career_mode_extend_auto_lock_screen_time_toggle_state"), false, this.mPowerManagerService.mSettingsObserver, -1);
            contentResolver.registerContentObserver(Settings.Secure.getUriFor("vivo_career_mode_sleeping_state"), false, this.mPowerManagerService.mSettingsObserver, -1);
        }
    }

    public void updateSettingsLocked() {
        this.mZenMode = Settings.Global.getInt(this.mContext.getContentResolver(), "zen_mode", 0);
        this.mColorFadeAnimationOn = getColorFadeAnimationOn();
        if (isHallScreenControlSupport) {
            handleHallScreenControlChanged();
        }
        if (isCoverScreenControlSupport) {
            notifyMachineCovered(0L, this.mLastCovered);
        }
        if (this.mIsFlipPhone) {
            this.mScreenOffTimeoutSettingSecond = Settings.System.getIntForUser(this.mContext.getContentResolver(), "screen_off_timeout_second", 15000, -2);
        }
        professionSettingsChanged();
    }

    public void wakeUp(long eventTime, int reason, String details, int uid, String opPackageName, boolean mSystemReady) {
        VSlog.e(TAG, "wakeUp(Binder call) uid = " + uid + " reason = " + reason + " details = " + details + " pkgName = " + opPackageName + " prox = " + this.mPowerManagerService.mProximityPositive + " useprox = " + this.mPowerManagerService.shouldUseProximitySensorLocked());
        if (details != null && mSystemReady) {
            if (antiMisUseCase(reason, details, opPackageName)) {
                if (!blockWakeOnCall()) {
                    if (this.mVivoSensorImpl != null && this.mVivoSensorImpl.isUseAnti() && blockWakeOnApp(details)) {
                        return;
                    } else {
                        closeAntiMis();
                    }
                } else {
                    return;
                }
            }
            resetIfPowerButtonWake(reason);
        }
        this.mPowerManagerService.wakePowerGroupLocked((PowerGroup) this.mPowerManagerService.mPowerGroups.get(0), eventTime, reason, details, uid, opPackageName, uid);
        onWakeupKeyPressd(details);
        if (this.mSnapshotWin == null) {
            this.mSnapshotWin = SnapshotWindow.getInstance(this.mContext);
        }
        if (this.mSnapshotWin != null) {
            this.mSnapshotWin.notifyWakeUp(details);
        }
    }

    private boolean antiMisUseCase(int reason, String details, String opPackageName) {
        if (reason != 2 && !details.contains("onProximityNegative")) {
            if (opPackageName != null && opPackageName.contains("android.server.telecom")) {
                return true;
            }
            return false;
        }
        return true;
    }

    private boolean blockWakeOnCall() {
        if (this.mPowerManagerService.shouldUseProximitySensorLocked() && this.mPowerManagerService.mProximityPositive) {
            VSlog.d(TAG, "useProximitySensor && proximity Positive , can not wake up! return");
            return true;
        }
        return false;
    }

    private boolean blockWakeOnApp(String details) {
        boolean result = false;
        if (this.mVivoSensorImpl.getAntiEnable() && this.mVivoSensorImpl.isAntiProxPositive() && this.mVivoSensorImpl.isBlockWakeUp(details)) {
            VSlog.d(TAG, "ANTI-MIS: wakeUp BLOCKED!!! return. triggered = " + this.mVivoSensorImpl.getAntiTrigger() + " proximity = " + this.mVivoSensorImpl.isAntiProxPositive());
            result = true;
        }
        this.mVivoSensorImpl.antiBlockWakeup(this.mVivoSensorImpl.getAntiEnable(), result);
        return result;
    }

    private void closeAntiMis() {
        if (this.mVivoSensorImpl.getAntiTrigger() || this.mVivoSensorImpl.getAntiEnable()) {
            VSlog.d(TAG, "ANTI-MIS: wakeUp enableAntiMonitor(false)");
            this.mVivoSensorImpl.enableAntiMonitor(false);
        }
    }

    private void resetIfPowerButtonWake(int reason) {
        if (reason == 1) {
            closeAntiMis();
            if (this.mPowerManagerService.mProximityPositive) {
                VSlog.d(TAG, "reset mProximityPositive for screen on");
                this.mPowerManagerService.mProximityPositive = false;
            }
        }
    }

    public boolean notWakeUpWhenPlugged() {
        if (SensorConfig.getCallingState() != 0 && this.mPowerManagerService.shouldUseProximitySensorLocked() && this.mPowerManagerService.mProximityPositive) {
            VSlog.d(TAG, "Do not react to USB plugging event as ProximityStatus is near when in calling");
            return true;
        }
        return false;
    }

    public void notifyUseProxLock() {
        if (this.mVivoSensorImpl != null) {
            this.mVivoSensorImpl.notifyUseProxLock(this.mDisplayPowerRequest.useProximitySensor);
        }
    }

    public boolean getPolicyWhenThirdMicro() {
        try {
            if (this.mPowerManagerService.mProximityPositive && this.mPhoneCallState != 0) {
                if (this.mPhoneCallState == 1) {
                    if (this.mPhoneCallState == 1) {
                        if (this.mDisplayPowerRequest.useProximitySensor) {
                        }
                    }
                }
                return true;
            }
            return false;
        } catch (Exception e) {
            VSlog.w(TAG, "getPolicyWhenThirdMicro fail:" + e);
            return false;
        }
    }

    public void acquireWakeLockInternal(IBinder lock, int flags, String tag, String packageName, boolean mSystemReady, WorkSource ws, String historyTag, int uid, int pid, int displayId) {
        if (!isFlagPartialLock(flags) || DEBUG_POWER) {
            VSlog.d(TAG, "acquireWakeLockInternal: lock=" + Objects.hashCode(lock) + ", flags=0x" + Integer.toHexString(flags) + ", tag=\"" + tag + "\", ws=" + ws + ", uid=" + uid + ", pid=" + pid + " packageName=" + packageName);
        }
        if (this.mVivoSensorImpl != null && mSystemReady) {
            this.mBlockWakeLock = this.mVivoSensorImpl.onAcquireWakeLock(flags, tag, packageName, ws, uid, pid, Objects.hashCode(lock));
            this.mBlockWakeLock = isBlockWakeLock(flags, this.mBlockWakeLock);
        }
    }

    private boolean isBlockWakeLock(int flags, boolean blockWakeLock) {
        if (this.mPhoneCallState == 0 || !this.mPowerManagerService.mProximityPositive || (268435456 & flags) == 0) {
            return blockWakeLock;
        }
        VSlog.d(TAG, "mBlockWakeLock = " + this.mBlockWakeLock + "; prox =" + this.mPowerManagerService.mProximityPositive);
        return true;
    }

    public void releaseWakeLockInternal(IBinder lock, int flags, PowerManagerService.WakeLock wakeLock) {
        if (!isFlagPartialLock(wakeLock.mFlags) || DEBUG_POWER) {
            VSlog.d(TAG, "releaseWakeLockInternal: lock=" + Objects.hashCode(lock) + " [" + wakeLock.mTag + "], flags=0x" + Integer.toHexString(flags));
        }
        if (PowerManagerService.isScreenLock(wakeLock)) {
            this.mPowerManagerService.userActivityNoUpdateLocked(SystemClock.uptimeMillis(), 0, 1, 1000);
        }
        if (this.mVivoSensorImpl != null) {
            this.mVivoSensorImpl.onReleaseWakeLock(Objects.hashCode(lock), wakeLock.mFlags, wakeLock.mTag);
        }
    }

    public boolean blockAcquireWakeLock() {
        boolean ret = this.mBlockWakeLock;
        if (this.mBlockWakeLock) {
            this.mBlockWakeLock = false;
        }
        return ret;
    }

    public void onWakeupKeyPressd(String who) {
        if (this.mVivoSensorImpl != null) {
            this.mVivoSensorImpl.onWakeupKeyPressd(who);
        }
    }

    public void wakeUpNoUpdateLocked_step1(int groupId, long eventTime, int reason, String details, int reasonUid, String opPackageName, int opUid) {
        if (DEBUG) {
            StackTraceElement[] stack = new Throwable().getStackTrace();
            for (StackTraceElement element : stack) {
                VSlog.d(TAG, "   |----" + element.toString());
            }
        }
        if (DEBUG) {
            VSlog.d(TAG, "wakeUpNoUpdateLocked: eventTime=" + eventTime + ", groupId =" + groupId + ", reason=" + details + ", uid=" + reasonUid);
        }
        if (this.mButtonLightSensorControl) {
            this.mSensorManager.registerListener(this.mLightListenerForButtonLightControl, this.mLightSensorForButtonLightControl, 3);
        }
    }

    public int wakeUpNoUpdateLocked_step2(int reason, String details, int reasonUid, String opPackageName, int opUid, long eventTime, long sleepTimeout) {
        this.mWakeUpReason = getWakeUpReason(reason, details);
        if (this.mVivoSensorImpl != null) {
            this.mVivoSensorImpl.notifyWakeUpReason(this.mWakeUpReason);
        }
        return this.mWakeUpReason;
    }

    public void goToSleepNoUpdateLocked_step1() {
        if (DEBUG) {
            StackTraceElement[] stack = new Throwable().getStackTrace();
            for (StackTraceElement element : stack) {
                VSlog.d(TAG, "   |----" + element.toString());
            }
        }
        if (this.mButtonLightSensorControl) {
            this.mSensorManager.unregisterListener(this.mLightListenerForButtonLightControl);
        }
        this.isButtonNeedReflectGlobal = false;
        if (DEBUG_POWER) {
            VSlog.d(TAG, "set isButtonNeedReflectGlobal false.");
        }
    }

    public void goToSleepNoUpdateLocked_step2(String string) {
        VSlog.d(TAG, "Cleared screen wakelock :" + string);
    }

    public void goToSleepNoUpdateLocked_step3(int wakeLockSummary) {
        dumpWakeLockLocked();
        if (this.mPowerDataReport == null) {
            this.mPowerDataReport = PowerDataReport.getInstance();
        }
        if (!isKeepScreenOnWakeLock(wakeLockSummary)) {
            this.mPowerDataReport.sendUserActivityTime(SystemClock.uptimeMillis(), "event_sleep");
        }
    }

    public void onGotoSleep(int reason) {
        if (this.mVivoSensorImpl != null) {
            this.mVivoSensorImpl.onGotoSleep(reason);
        }
    }

    public long updateUserActivitySummaryLocked_step1(long now, int dirty, long screenDimDuration, long screenOffTimeout, long sleepTimeout) {
        if ("PD2141".equals(this.mProductName) || "PD2145".equals(this.mProductName)) {
            if (screenOffTimeout >= 120000 && screenOffTimeout < TaskRGC.FLESH_TIME_THREDSHOLD) {
                screenDimDuration = 15000;
            }
            if (screenOffTimeout >= TaskRGC.FLESH_TIME_THREDSHOLD) {
                screenDimDuration = 20000;
            }
        }
        if (this.mScreenOffTimeoutInfo != null && this.mScreenOffTimeoutInfo.mPersonalScreenDurationToDim > 0) {
            screenDimDuration = Math.max(screenOffTimeout - this.mScreenOffTimeoutInfo.mPersonalScreenDurationToDim, 0L);
        }
        if (this.isKeyguarActive || this.mIsProfessionModeOpen) {
            return 0L;
        }
        return screenDimDuration;
    }

    public long getScreenOffTimeoutLocked(long sleepTimeout, long timeout) {
        if (this.mIsFlipPhone && this.mCurrentFoldState == 0) {
            timeout = this.mScreenOffTimeoutSettingSecond;
        }
        if (this.mScreenOffTimeoutInfo != null && this.mScreenOffTimeoutInfo.mPersonalScreenOffTimeout > 0) {
            timeout = this.mScreenOffTimeoutInfo.mPersonalScreenOffTimeout;
        }
        if (this.mIsProfessionModeOpen) {
            timeout = 1200000;
        }
        if (isKeyguardOccludedByMusicWindowAndKeepSilent()) {
            timeout = 15000;
        }
        return this.isKeyguarActive ? (int) Math.min(timeout, 7000L) : timeout;
    }

    public boolean isBeingKeptAwakeLocked(boolean mStayOn, boolean mProximityPositive, int mWakeLockSummary, int mUserActivitySummary, boolean mScreenBrightnessBoostInProgress) {
        if (mWindowManagerInternal == null) {
            mWindowManagerInternal = (WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class);
        }
        return mStayOn || mProximityPositive || !(((mWakeLockSummary & 32) == 0 || mWindowManagerInternal.isKeyguardShowingAndNotOccluded()) && (mUserActivitySummary & 3) == 0 && !mScreenBrightnessBoostInProgress);
    }

    public boolean getWakeLockSummaryFlags(PowerManagerService.WakeLock wakeLock) {
        if ("UndimDetectorWakeLock".equals(wakeLock.mTag)) {
            return false;
        }
        return wakeLock.isShouldKeepScreenOn();
    }

    public void dumpInternal(PrintWriter pw) {
        pw.println("  mButtonLightOn=" + this.mButtonLightOn);
        pw.println("  mButtonLightAlwaysOn=" + this.mButtonLightAlwaysOn);
        pw.println("  mButtonLightSensorControl=" + this.mButtonLightSensorControl);
        pw.println("  buttonLightControlMode=" + this.buttonLightControlMode);
        pw.println("  isButtonLightSpecialScene=" + this.isButtonLightSpecialScene);
        pw.println("  isButtonLightSpecialSceneException=" + this.isButtonLightSpecialSceneException);
        pw.println("  isButtonNeedReflectGlobal=" + this.isButtonNeedReflectGlobal);
    }

    private class DumpTimeoutHandler extends Handler {
        DumpTimeoutHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 12:
                    int pid = msg.arg1;
                    int uid = msg.arg2;
                    if (pid != Process.myPid()) {
                        Process.killProcess(pid);
                        VSlog.d(VivoPowerManagerServiceImpl.TAG, "PowerManager kill pid:" + pid + " ,uid:" + uid + " ,reason: do dump take too long time.");
                        break;
                    } else {
                        VSlog.d(VivoPowerManagerServiceImpl.TAG, "oops, system_server do dump take too long time");
                        break;
                    }
            }
        }
    }

    public boolean dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (args == null || args.length < 2) {
            VSlog.d(TAG, "dump called here! DEBUG = " + DEBUG + ", DEBUG_POWER = " + DEBUG_POWER + "Calling PID = " + Binder.getCallingPid());
            Message message = this.mDumpTimeoutHandler.obtainMessage(12);
            message.arg1 = Binder.getCallingPid();
            message.arg2 = Binder.getCallingUid();
            this.mDumpTimeoutHandler.sendMessageDelayed(message, VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
            return false;
        }
        if (args[0].equals("log") && args[1].equals(VivoMultiLandsConstants.CLIENT_ENABLE)) {
            DEBUG = true;
            DEBUG_POWER = true;
            PowerManagerService.DEBUG = true;
            PowerManagerService.DEBUG_SPEW = true;
        } else if (args[0].equals("log") && args[1].equals("disable")) {
            DEBUG = false;
            DEBUG_POWER = false;
            PowerManagerService.DEBUG = false;
            PowerManagerService.DEBUG_SPEW = false;
        }
        VSlog.d(TAG, "DEBUG = " + DEBUG + ", DEBUG_POWER = " + DEBUG_POWER);
        return true;
    }

    public void removeDumpTimeoutMsg() {
        this.mDumpTimeoutHandler.removeMessages(12);
    }

    public int BinderService_getPlugType() {
        long ident = Binder.clearCallingIdentity();
        try {
            return getPlugTypeInternal();
        } finally {
            Binder.restoreCallingIdentity(ident);
        }
    }

    public void BinderService_lockNow() {
        VSlog.d(TAG, "lockNow ! Calling PID = " + Binder.getCallingPid());
        int uid = Binder.getCallingUid();
        PackageManager pm = this.mContext.getPackageManager();
        boolean isSystemSignatures = pm.checkSignatures(uid, 1000) == 0;
        if (!isSystemSignatures) {
            throw new IllegalArgumentException("lockNow caller must be a system signature");
        }
        long ident = Binder.clearCallingIdentity();
        try {
            synchronized (this.mPowerManagerService.mLock) {
                this.mPowerManagerService.sleepPowerGroupLocked((PowerGroup) this.mPowerManagerService.mPowerGroups.get(0), SystemClock.uptimeMillis(), 0, uid);
            }
        } finally {
            Binder.restoreCallingIdentity(ident);
        }
    }

    public void BinderService_lightupNow() {
        VSlog.d(TAG, "lightupNow ! Calling PID = " + Binder.getCallingPid());
        int uid = Binder.getCallingUid();
        PackageManager pm = this.mContext.getPackageManager();
        boolean isSystemSignatures = pm.checkSignatures(uid, 1000) == 0;
        if (!isSystemSignatures) {
            throw new IllegalArgumentException("lightupNow caller must be a system signature");
        }
        long ident = Binder.clearCallingIdentity();
        try {
            synchronized (this.mPowerManagerService.mLock) {
                this.mPowerManagerService.wakePowerGroupLocked((PowerGroup) this.mPowerManagerService.mPowerGroups.get(0), SystemClock.uptimeMillis(), 2, "vivo-app", uid, "vivo-app", uid);
            }
        } finally {
            Binder.restoreCallingIdentity(ident);
        }
    }

    public void BinderService_setButtonLightMode(int buttonLightMode) {
        long ident = Binder.clearCallingIdentity();
        Binder.restoreCallingIdentity(ident);
    }

    public void BinderService_notifyPhoneState(int state) {
        long ident = Binder.clearCallingIdentity();
        try {
            notifyPhoneStateInternal(state);
        } finally {
            Binder.restoreCallingIdentity(ident);
        }
    }

    public void BinderService_notifyKeyguardActive(boolean active) {
        long ident = Binder.clearCallingIdentity();
        try {
            notifyKeyguardActiveInternal(active);
        } finally {
            Binder.restoreCallingIdentity(ident);
        }
    }

    private void dumpWakeLockLocked() {
        int numWakeLocks = this.mPowerManagerService.mWakeLocks.size();
        if (numWakeLocks > 0) {
            VSlog.d(TAG, "wakelock list dump: mLocks.size=" + numWakeLocks + VivoWmsFoldUiUtil.COLON_SEPARATOR);
            for (int i = 0; i < numWakeLocks; i++) {
                PowerManagerService.WakeLock wakeLock = (PowerManagerService.WakeLock) this.mPowerManagerService.mWakeLocks.get(i);
                String type = "";
                switch (wakeLock.mFlags & 65535) {
                    case 1:
                        type = "PARTIAL_WAKE_LOCK";
                        break;
                    case 6:
                        type = "SCREEN_DIM_WAKE_LOCK";
                        break;
                    case 10:
                        type = "SCREEN_BRIGHT_WAKE_LOCK";
                        break;
                    case 26:
                        type = "FULL_WAKE_LOCK";
                        break;
                    case 32:
                        type = "PROXIMITY_SCREEN_OFF_WAKE_LOCK";
                        break;
                    case 64:
                        type = "DOZE_WAKE_LOCK";
                        break;
                }
                long total_time = SystemClock.uptimeMillis() - wakeLock.mAcquireTime;
                VSlog.d(TAG, "No." + i + ": " + type + " '" + wakeLock.mTag + "'activated(flags=" + wakeLock.mFlags + ", uid=" + wakeLock.mOwnerUid + ", pid=" + wakeLock.mOwnerPid + ") during_total=" + total_time + "ms)");
            }
        }
    }

    private class WakeLockControlHandler extends Handler {
        WakeLockControlHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    boolean isSplidMode = VivoPowerManagerServiceImpl.isSplitMode();
                    boolean isPinnedStackExist = VivoPowerManagerServiceImpl.isPinnedStackExist();
                    synchronized (VivoPowerManagerServiceImpl.this.mPowerManagerService.mLock) {
                        int pid = msg.arg1;
                        int i = msg.arg2;
                        boolean foregroundActivity = ((Boolean) msg.obj).booleanValue();
                        int sizePids = VivoPowerManagerServiceImpl.this.mTopPids.size();
                        int newPid = VivoPowerManagerServiceImpl.INVALID_PID;
                        int oldPid = sizePids <= 0 ? VivoPowerManagerServiceImpl.INVALID_PID : ((Integer) VivoPowerManagerServiceImpl.this.mTopPids.get(sizePids - 1)).intValue();
                        if (foregroundActivity) {
                            int index = VivoPowerManagerServiceImpl.this.mTopPids.indexOf(Integer.valueOf(pid));
                            if (-1 == index) {
                                VivoPowerManagerServiceImpl.this.mTopPids.add(Integer.valueOf(pid));
                            } else if (index != sizePids - 1) {
                                VivoPowerManagerServiceImpl.this.mTopPids.remove(index);
                                VivoPowerManagerServiceImpl.this.mTopPids.add(Integer.valueOf(pid));
                            }
                        } else {
                            int rmIndex = VivoPowerManagerServiceImpl.this.mTopPids.indexOf(Integer.valueOf(pid));
                            if (-1 != rmIndex) {
                                VivoPowerManagerServiceImpl.this.mTopPids.remove(rmIndex);
                            }
                        }
                        int newSize = VivoPowerManagerServiceImpl.this.mTopPids.size();
                        if (newSize > 0) {
                            newPid = ((Integer) VivoPowerManagerServiceImpl.this.mTopPids.get(newSize - 1)).intValue();
                        }
                        if (newPid == oldPid) {
                            return;
                        }
                        if (VivoPowerManagerServiceImpl.DEBUG_POWER) {
                            VSlog.d(VivoPowerManagerServiceImpl.TAG, "fgApp changed!");
                        }
                        VivoPowerManagerServiceImpl.this.updateWakeLockScreenLocked(newPid, isSplidMode, isPinnedStackExist);
                        return;
                    }
                default:
                    VSlog.d(VivoPowerManagerServiceImpl.TAG, "unknow message" + msg.what);
                    return;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateWakeLockScreenLocked(int foregroundPid, boolean isSplitMode, boolean isPinnedStackExist) {
        if (foregroundPid == INVALID_PID) {
            return;
        }
        boolean isChange = false;
        int wakeLockCount = this.mPowerManagerService.mWakeLocks.size();
        for (int i = 0; i < wakeLockCount; i++) {
            PowerManagerService.WakeLock wakeLock = (PowerManagerService.WakeLock) this.mPowerManagerService.mWakeLocks.get(i);
            if (PowerManagerService.isScreenLock(wakeLock)) {
                if (foregroundPid == wakeLock.mOwnerPid) {
                    if (!wakeLock.isShouldKeepScreenOn()) {
                        wakeLock.setShouldKeepScreenOn(true);
                        isChange = true;
                    }
                } else if (wakeLock.mOwnerPid != this.myPid && !this.mWhiteUidList.contains(Integer.valueOf(wakeLock.mOwnerUid)) && !isSplitMode && !isPinnedStackExist && wakeLock.isShouldKeepScreenOn()) {
                    wakeLock.setShouldKeepScreenOn(false);
                    isChange = true;
                }
            }
        }
        if (isChange) {
            VSlog.d(TAG, "wake lock shouldKeepScreenOn isChange");
            this.mPowerManagerService.userActivityNoUpdateLocked(SystemClock.uptimeMillis(), 0, 1, 1000);
            PowerManagerService powerManagerService = this.mPowerManagerService;
            powerManagerService.mDirty = 1 | powerManagerService.mDirty;
            this.mPowerManagerService.updatePowerStateLocked();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isPinnedStackExist() {
        if (mWindowManagerInternal == null) {
            mWindowManagerInternal = (WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class);
        }
        return mWindowManagerInternal.isPinnedStackExist();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isSplitMode() {
        return false;
    }

    private boolean isFlagPartialLock(int flags) {
        switch (65535 & flags) {
            case 1:
                return true;
            default:
                return false;
        }
    }

    private void getWhiteUidList() throws PackageManager.NameNotFoundException {
        for (int i = 0; i < this.mWhitePkgList.length; i++) {
            try {
                ApplicationInfo applicationInfo = this.mContext.getPackageManager().getApplicationInfo(this.mWhitePkgList[i], 786432);
                if (applicationInfo != null) {
                    this.mWhiteUidList.add(Integer.valueOf(applicationInfo.uid));
                    this.mWhiteUidList.add(Integer.valueOf(Integer.parseInt("999" + Integer.toString(applicationInfo.uid))));
                    VSlog.d(TAG, "screen wakelock controller white list added uid = " + applicationInfo.uid + ", packageName = " + this.mWhitePkgList[i]);
                }
            } catch (PackageManager.NameNotFoundException e) {
                VSlog.d(TAG, this.mWhitePkgList[i] + " App not found!");
            }
        }
    }

    public int getPlugTypeInternal() {
        return this.mPowerManagerService.mPlugType;
    }

    public void notifyKeyguardActiveInternal(boolean active) {
        synchronized (this.mPowerManagerService.mLock) {
            if (this.isKeyguarActive != active) {
                VSlog.d(TAG, " Received from keyguard isKeyguarActive = " + this.isKeyguarActive);
                this.isKeyguarActive = active;
                long now = SystemClock.uptimeMillis();
                this.mPowerManagerService.userActivityNoUpdateLocked(now, 0, 0, 1000);
                this.mPowerManagerService.mDirty |= 1;
                this.mPowerManagerService.updatePowerStateLocked();
            }
        }
    }

    public void notifyPhoneStateInternal(int state) {
        switch (state) {
            case 0:
            case 1:
            case 2:
            case 3:
                this.mPhoneCallState = state;
                break;
            default:
                VSlog.d(TAG, "notifyPhoneInternal unkown:" + state);
                break;
        }
    }

    public void changeDisplayDozeState() {
        boolean oldPrimaryDisplayDozeRequired = this.mPrimaryDisplayDozeRequired;
        boolean oldSecondaryDisplayDozeRequired = this.mSecondaryDisplayDozeRequired;
        this.mPrimaryDisplayDozeRequired = false;
        this.mSecondaryDisplayDozeRequired = false;
        boolean oldFoldRequestDoze = this.mFoldRequestDoze;
        this.mFoldRequestDoze = false;
        int numWakeLocks = this.mPowerManagerService.mWakeLocks.size();
        for (int i = 0; i < numWakeLocks; i++) {
            PowerManagerService.WakeLock wakeLock = (PowerManagerService.WakeLock) this.mPowerManagerService.mWakeLocks.get(i);
            if ((wakeLock.mFlags & 65535) == 128) {
                if (wakeLock.getDisplayId() == 0) {
                    if ("fold-transition".equals(wakeLock.mTag)) {
                        this.mFoldRequestDoze = true;
                    }
                    this.mPrimaryDisplayDozeRequired = true;
                } else if (wakeLock.getDisplayId() == this.DISPLAY_ID_SECONDARY) {
                    this.mSecondaryDisplayDozeRequired = true;
                }
            }
        }
        if (oldPrimaryDisplayDozeRequired != this.mPrimaryDisplayDozeRequired || oldFoldRequestDoze != this.mFoldRequestDoze) {
            VSlog.d(TAG, "primary-display: pending-doze: " + this.mPrimaryDisplayDozeRequired + " required-doze: " + oldPrimaryDisplayDozeRequired);
            if (this.mPrimaryDisplayDozeRequired && this.mDisplayManager != null) {
                requestDisplayState(0, 3);
            } else if (!this.mPrimaryDisplayDozeRequired && this.mDisplayManager != null) {
                requestDisplayState(0, 4);
            }
        }
        if (oldSecondaryDisplayDozeRequired != this.mSecondaryDisplayDozeRequired) {
            VSlog.d(TAG, "secondary-display: pending-doze: " + this.mSecondaryDisplayDozeRequired + " required-doze: " + oldSecondaryDisplayDozeRequired);
            if (this.mSecondaryDisplayDozeRequired && this.mDisplayManager != null) {
                requestDisplayState(this.DISPLAY_ID_SECONDARY, 3);
            } else if (!this.mSecondaryDisplayDozeRequired && this.mDisplayManager != null) {
                requestDisplayState(this.DISPLAY_ID_SECONDARY, 4);
            }
        }
    }

    private void requestDisplayState(int displayId, int displayState) {
        if (this.mVivoDisplayStateInternal == null) {
            this.mVivoDisplayStateInternal = (VivoDisplayStateInternal) LocalServices.getService(VivoDisplayStateInternal.class);
        }
        if (this.mVivoDisplayStateInternal != null) {
            if (this.mFoldRequestDoze) {
                this.mVivoDisplayStateInternal.requestDisplayState(displayId, -2, displayState, 0);
            } else {
                this.mVivoDisplayStateInternal.requestDisplayState(displayId, -1, displayState, 0);
            }
        }
    }

    public boolean shutdownReturnIfNeeded(boolean confirm, String reason, boolean wait, int pid) {
        VSlog.d(TAG, "shutdown confirm=" + confirm + " ,reason=" + reason + " ,wait=" + wait + " ,callingPid=" + Binder.getCallingPid());
        if (isMonkeyRunning() && !mBatteryLow && !mBatteryHighTemperature) {
            VSlog.d(TAG, "Forbit shutdown while monkey is running");
            return true;
        }
        return false;
    }

    public boolean rebootSafeModeReturnIfNeeded(boolean confirm, boolean wait, int pid) {
        VSlog.d(TAG, "rebootSafeMode confirm=" + confirm + " ,wait=" + wait + " ,callingPid=" + Binder.getCallingPid());
        if (isMonkeyRunning() && !mBatteryLow && !mBatteryHighTemperature) {
            VSlog.d(TAG, "Forbit rebootSafeMode while monkey is running");
            return true;
        }
        return false;
    }

    public boolean rebootReturnIfNeeded(boolean confirm, String reason, boolean wait, int pid) {
        VSlog.d(TAG, "reboot confirm=" + confirm + " ,reason=" + reason + " ,wait=" + wait + " ,callingPid=" + Binder.getCallingPid());
        if (isMonkeyRunning() && !mBatteryLow && !mBatteryHighTemperature) {
            VSlog.d(TAG, "Forbit reboot while monkey is running");
            return true;
        }
        return false;
    }

    private int getWakeUpReason(int reason, String details) {
        if (details == null) {
            return reason;
        }
        if (details.contains(WAKE_UP_FOR_DOUBLE_TAP)) {
            return 51;
        }
        if (details.equals(WAKE_UP_FOR_FLINGERPRINT)) {
            return 52;
        }
        if (details.equals(WAKE_UP_FOR_POCKETMODE)) {
            return 53;
        }
        if (details.equals(WAKE_UP_FOR_RAISEUP)) {
            return 54;
        }
        if (details.equals(WAKE_UP_FOR_WAKEUPKEY)) {
            return 55;
        }
        if (details.equals(WAKE_UP_FOR_SMARTKEY)) {
            return 56;
        }
        if (details.equals(WAKE_UP_FOR_AIKEY)) {
            return 57;
        }
        if (details.equals(WAKE_UP_FOR_SMARTWAKE)) {
            return 58;
        }
        if (details.equals(WAKE_UP_FOR_VIVO_KEYBOARD)) {
            return 60;
        }
        if (details.equals(WAKE_UP_FOR_VIVO_TOUCHPAD)) {
            return 61;
        }
        if (details.equals(WAKE_UP_FOR_VIVO_HALL_SENSOR)) {
            return 62;
        }
        if (details.equals(WAKE_UP_FOR_DEVICEEXPAND)) {
            return 63;
        }
        if (details.equals(WAKE_UP_FOR_HALL)) {
            return 64;
        }
        if (details.equals(WAKE_UP_FOR_TRIGGER_NOTIFICATION)) {
            return 66;
        }
        if (details.contains(WAKE_UP_FOR_UNPlUGED)) {
            return 67;
        }
        if (!details.contains(WAKE_UP_FOR_INPlUGED)) {
            return reason;
        }
        return 68;
    }

    private boolean getColorFadeAnimationOn() {
        int style = Settings.System.getInt(this.mContext.getContentResolver(), "global_animation_color_fade_style", -1);
        return style != -1;
    }

    private boolean isMonkeyRunning() {
        return SystemProperties.get("sys.bsptest.monkey", "0").equals("1");
    }

    public boolean adjustDrawWakeLockSummary(int wakefulness) {
        return (wakefulness == 3 || this.mPowerManagerService.mDisplayManagerInternal.isDozeOrSuspendMode(0) || this.mPowerManagerService.mDisplayManagerInternal.isDozeOrSuspendMode(this.DISPLAY_ID_SECONDARY)) ? false : true;
    }

    public boolean considerColorFade(boolean dozeAfterScreenOff) {
        if (!dozeAfterScreenOff) {
            if (this.mColorFadeAnimationOn && this.mPowerManagerService.mPolicy != null && !this.mPowerManagerService.mPolicy.isKeyguardShowingAndNotOccluded()) {
                return true;
            }
            return false;
        }
        return true;
    }

    public void handleBatteryStateChangedLocked(Context context, Intent intent) {
        mBatteryLow = intent.getIntExtra("level", -1) == 0 || intent.getIntExtra("voltage", -1) < 3300;
        mBatteryHighTemperature = intent.getIntExtra("temperature", -1) > 600;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerLogBroadcast(Context mContext) {
        IntentFilter bbklogFilter = new IntentFilter();
        bbklogFilter.addAction(VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED);
        mContext.registerReceiver(new BroadcastReceiver() { // from class: com.android.server.power.VivoPowerManagerServiceImpl.5
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                boolean status = "on".equals(intent.getStringExtra("adblog_status"));
                VSlog.w(VivoPowerManagerServiceImpl.TAG, "*****SWITCH LOG TO " + status);
                VivoPowerManagerServiceImpl.DEBUG = status;
                PowerManagerService unused = VivoPowerManagerServiceImpl.this.mPowerManagerService;
                PowerManagerService.DEBUG = status;
                PowerManagerService unused2 = VivoPowerManagerServiceImpl.this.mPowerManagerService;
                PowerManagerService.DEBUG_SPEW = status;
                VivoPowerManagerServiceImpl.this.mPowerManagerService.mDisplayManagerInternal.setDPCDebug(status);
            }
        }, bbklogFilter, null, this.mHandler, 2);
        IntentFilter packageAddFilter = new IntentFilter();
        packageAddFilter.addAction("android.intent.action.PACKAGE_ADDED");
        packageAddFilter.addDataScheme("package");
        mContext.registerReceiver(new BroadcastReceiver() { // from class: com.android.server.power.VivoPowerManagerServiceImpl.6
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                int pkgUid;
                Uri uri = intent.getData();
                String pkg = uri != null ? uri.getSchemeSpecificPart() : null;
                if (VivoPowerManagerServiceImpl.this.isWhitePkgList(pkg) && !"true".equals(intent.getStringExtra("vhAction")) && (pkgUid = intent.getIntExtra("android.intent.extra.UID", -1)) != -1) {
                    VivoPowerManagerServiceImpl.this.setWakeLockWhiteUid(pkgUid);
                    VSlog.d(VivoPowerManagerServiceImpl.TAG, "screen wakelock controller white list added uid = " + pkgUid + ", packageName = " + pkg);
                }
            }
        }, packageAddFilter, null, this.mHandler);
        IntentFilter packageRemoveFilter = new IntentFilter();
        packageRemoveFilter.addAction("android.intent.action.PACKAGE_REMOVED");
        packageRemoveFilter.addDataScheme("package");
        mContext.registerReceiver(new BroadcastReceiver() { // from class: com.android.server.power.VivoPowerManagerServiceImpl.7
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                Uri uri = intent.getData();
                String pkg = uri != null ? uri.getSchemeSpecificPart() : null;
                if (!VivoPowerManagerServiceImpl.this.isWhitePkgList(pkg)) {
                    return;
                }
                if (intent.getBooleanExtra("android.intent.extra.DATA_REMOVED", false) || intent.getBooleanExtra("android.intent.extra.REPLACING", false)) {
                    int pkgUid = intent.getIntExtra("android.intent.extra.UID", -1);
                    VivoPowerManagerServiceImpl.this.removeWakeLockWhiteUid(pkgUid);
                    VSlog.d(VivoPowerManagerServiceImpl.TAG, "screen wakelock controller white list removed uid = " + pkgUid + ", packageName = " + pkg);
                }
            }
        }, packageRemoveFilter, null, this.mHandler);
    }

    public void positiveSetOverrideState() {
        if (this.mMultiDisplayManagerInternal == null) {
            this.mMultiDisplayManagerInternal = (MultiDisplayManagerInternal) LocalServices.getService(MultiDisplayManagerInternal.class);
        }
        this.mMultiDisplayManagerInternal.onWakefulnessChanged(0);
    }

    public void negativeSetOverrideState() {
        if (this.mMultiDisplayManagerInternal == null) {
            this.mMultiDisplayManagerInternal = (MultiDisplayManagerInternal) LocalServices.getService(MultiDisplayManagerInternal.class);
        }
        this.mMultiDisplayManagerInternal.onWakefulnessChanged(1);
    }

    public void setWakeLockWhiteUid(int uid) {
        synchronized (this.mPowerManagerService.mLock) {
            this.mWhiteUidList.add(Integer.valueOf(uid));
            this.mWhiteUidList.add(Integer.valueOf(Integer.parseInt("999" + Integer.toString(uid))));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isWhitePkgList(String packageName) {
        for (int i = 0; i < this.mWhitePkgList.length; i++) {
            if (this.mWhitePkgList[i].equals(packageName)) {
                return true;
            }
        }
        return false;
    }

    public void removeWakeLockWhiteUid(int uid) {
        synchronized (this.mPowerManagerService.mLock) {
            int index = this.mWhiteUidList.indexOf(Integer.valueOf(uid));
            if (index >= 0) {
                this.mWhiteUidList.remove(index);
            }
            int indexother = this.mWhiteUidList.indexOf(Integer.valueOf(Integer.parseInt("999" + Integer.toString(uid))));
            if (indexother >= 0) {
                this.mWhiteUidList.remove(indexother);
            }
        }
    }

    public boolean getDesiredScreenPolicyLocked() {
        return ("vos".equals(FtBuild.getOsName()) || (((PowerGroup) this.mPowerManagerService.mPowerGroups.get(0)).getUserActivitySummaryLocked() & 4) == 0 || !this.isKeyguarActive) ? false : true;
    }

    public void onProximityPositive() {
        VSlog.i(TAG, "onProximityPositive");
        long now = SystemClock.uptimeMillis();
        this.mPowerManagerService.mProximityPositive = true;
        this.mPowerManagerService.mDirty |= 512;
        if (this.mPhoneCallState != 0) {
            this.mPowerManagerService.sleepPowerGroupLocked((PowerGroup) this.mPowerManagerService.mPowerGroups.get(0), now, 100, 1000);
        }
        this.mPowerManagerService.updatePowerStateLocked();
    }

    public void onProximityNegative() {
        VSlog.i(TAG, "onProximityNegative");
        long now = SystemClock.uptimeMillis();
        this.mPowerManagerService.mProximityPositive = false;
        this.mPowerManagerService.mInterceptedPowerKeyForProximity = false;
        this.mPowerManagerService.mDirty |= 512;
        this.mPowerManagerService.userActivityNoUpdateLocked(SystemClock.uptimeMillis(), 0, 0, 1000);
        this.mPowerManagerService.wakePowerGroupLocked((PowerGroup) this.mPowerManagerService.mPowerGroups.get(0), now, 0, "android.server.power:onProximityNegative", 1000, this.mContext.getOpPackageName(), 1000);
        this.mPowerManagerService.updatePowerStateLocked();
    }

    public void setPersonalScreenOffTimeout(boolean enable, String moduleName, long screenOffTimeout, long screenDurationToDim, IBinder token) throws RemoteException {
        if (this.mScreenOffTimeoutInfo != null && !this.mScreenOffTimeoutInfo.mToken.equals(token)) {
            VSlog.e(TAG, "PersonalScreenOffTimeout has requested by " + this.mScreenOffTimeoutInfo.mModuleName + ", prohibit other module request");
            return;
        }
        VSlog.d(TAG, "setPersonalScreenOffTimeout enable = " + enable + ", moduleName = " + moduleName + ", screenOffTimeout = " + screenOffTimeout + ", screenDurationToDim = " + screenDurationToDim);
        if (enable) {
            if (this.mScreenOffTimeoutInfo == null) {
                this.mScreenOffTimeoutInfo = new ScreenOffTimeoutInfo(token, moduleName, screenOffTimeout, screenDurationToDim);
                try {
                    token.linkToDeath(this.mScreenOffTimeoutInfo, 0);
                } catch (RemoteException e) {
                    throw new IllegalArgumentException("mScreenOffTimeoutInfo is already dead.");
                }
            } else if (this.mScreenOffTimeoutInfo.hasSameProperties(screenOffTimeout, screenDurationToDim)) {
                return;
            } else {
                this.mScreenOffTimeoutInfo.updateProperties(screenOffTimeout, screenDurationToDim);
            }
        } else if (this.mScreenOffTimeoutInfo != null) {
            token.unlinkToDeath(this.mScreenOffTimeoutInfo, 0);
            this.mScreenOffTimeoutInfo = null;
        } else {
            return;
        }
        this.mPowerManagerService.mDirty |= 4;
        this.mPowerManagerService.updatePowerStateLocked();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleScreenOffTimeoutInfoDeath() {
        synchronized (this.mPowerManagerService.mLock) {
            if (DEBUG) {
                VSlog.d(TAG, "handleScreenOffTimeoutInfoDeath, moduleName = " + this.mScreenOffTimeoutInfo.mModuleName);
            }
            this.mScreenOffTimeoutInfo = null;
            this.mPowerManagerService.mDirty |= 4;
            this.mPowerManagerService.updatePowerStateLocked();
        }
    }

    private final class ScreenOffTimeoutInfo implements IBinder.DeathRecipient {
        public String mModuleName;
        public long mPersonalScreenDurationToDim;
        public long mPersonalScreenOffTimeout;
        public IBinder mToken;

        public ScreenOffTimeoutInfo(IBinder token, String moduleName, long screenOffTimeout, long screenDurationToDim) {
            this.mToken = token;
            this.mModuleName = moduleName;
            this.mPersonalScreenOffTimeout = screenOffTimeout;
            this.mPersonalScreenDurationToDim = screenDurationToDim;
        }

        public boolean hasSameProperties(long screenOffTimeout, long screenDurationToDim) {
            return this.mPersonalScreenOffTimeout == screenOffTimeout && this.mPersonalScreenOffTimeout == screenDurationToDim;
        }

        public void updateProperties(long screenOffTimeout, long screenDurationToDim) {
            this.mPersonalScreenOffTimeout = screenOffTimeout;
            this.mPersonalScreenDurationToDim = screenDurationToDim;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            VivoPowerManagerServiceImpl.this.handleScreenOffTimeoutInfoDeath();
        }
    }

    public void notifyFoldStateChanged(int state) {
        if (this.mCurrentFoldState != state) {
            this.mCurrentFoldState = state;
            handleHallScreenControlChanged();
        }
    }

    private void handleHallScreenControlChanged() {
        if (!isHallScreenControlSupport) {
            return;
        }
        boolean isHallScreenControlOn = Settings.Global.getInt(this.mContext.getContentResolver(), TouchScreenService.HOLSTER_OPERATION_SWITCH, 1) == 1;
        if (this.mIsHallScreenControlOn != isHallScreenControlOn || this.mCurrentFoldState != this.mLastFoldState) {
            if (!isHallScreenControlOn || this.mCurrentFoldState != 0) {
                VSlog.d(TAG, "the hall screen control function closed");
                if (!IS_IC_INPUT) {
                    this.mSensorManager.unregisterListener(this.mHallSensorListener, this.mHallSensor);
                }
                this.mLastClose = false;
            } else {
                VSlog.d(TAG, "the hall screen control function opened");
                if (!IS_IC_INPUT) {
                    this.mSensorManager.registerListener(this.mHallSensorListener, this.mHallSensor, 3, this.mHandler);
                }
            }
            this.mIsHallScreenControlOn = isHallScreenControlOn;
            this.mLastFoldState = this.mCurrentFoldState;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleHallSensorEvent(boolean close) {
        VSlog.d(TAG, "handleHallSensorEvent:, mLastClose = " + this.mLastClose + ", currentClose = " + close);
        if (close) {
            synchronized (this.mPowerManagerService.mLock) {
                this.mPowerManagerService.sleepPowerGroupLocked((PowerGroup) this.mPowerManagerService.mPowerGroups.get(0), SystemClock.uptimeMillis(), 104, 1000);
            }
        } else {
            synchronized (this.mPowerManagerService.mLock) {
                this.mPowerManagerService.userActivityNoUpdateLocked((PowerGroup) this.mPowerManagerService.mPowerGroups.get(0), SystemClock.uptimeMillis(), 0, 0, 1000);
                this.mPowerManagerService.wakePowerGroupLocked((PowerGroup) this.mPowerManagerService.mPowerGroups.get(0), SystemClock.uptimeMillis(), 64, WAKE_UP_FOR_HALL, 1000, this.mContext.getOpPackageName(), 1000);
            }
        }
        this.mLastClose = close;
    }

    public boolean updateStateForHallClosed(String details) {
        boolean isPhoneCallState = isPhoneCallState();
        if (!this.mLastClose || isPhoneCallState) {
            return details.contains(WAKE_UP_FOR_FORCE_LONG_PRESS);
        }
        if (details.contains(WAKE_UP_FOR_WAKEUPKEY)) {
            this.mHandler.post(this.mStartNightPearlServiceForKey);
            return true;
        }
        if (details.contains(WAKE_UP_FOR_INPlUGED)) {
            if (this.mNeedNotifyNightPearl) {
                this.mHandler.post(this.mStartNightPearlServiceForPlug);
                this.mNeedNotifyNightPearl = false;
            }
            return true;
        }
        if (!details.contains(WAKE_UP_FOR_UNPlUGED)) {
            return details.contains("android.server.am:TURN_ON:");
        }
        this.mHandler.post(this.mStartNightPearlServiceForPlug);
        return true;
    }

    public void setNeedNotifyNightPearl(boolean need) {
        this.mNeedNotifyNightPearl = need;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startNightPearlServiceForHallState(int msg) {
        try {
            VLog.d(TAG, "startNightPearlServiceForHallState, msg = " + msg);
            Intent intent = new Intent();
            intent.setComponent(new ComponentName("com.vivo.daemonService", "com.vivo.services.nightpearl.NightPearlListenerService"));
            intent.putExtra("msg", msg);
            this.mContext.startService(intent);
        } catch (Exception e) {
            VLog.e(TAG, "start nightpearl service failed : " + e);
        }
    }

    public void notifyMachineCovered(final long whenNanos, final boolean covered) {
        if (IS_IC_INPUT) {
            VSlog.i(TAG, "notifyMachineCovered covered:" + covered + ", mLastClose:" + this.mLastClose);
            boolean isHallScreenControlOn = Settings.Global.getInt(this.mContext.getContentResolver(), TouchScreenService.HOLSTER_OPERATION_SWITCH, 1) == 1;
            if (isHallScreenControlOn && this.mCurrentFoldState == 0 && covered != this.mLastClose) {
                handleHallSensorEvent(covered);
                return;
            }
            return;
        }
        boolean isCoverScreenControlOn = Settings.Global.getInt(this.mContext.getContentResolver(), TouchScreenService.HOLSTER_OPERATION_SWITCH, 1) == 1;
        if (!isCoverScreenControlSupport || !isCoverScreenControlOn || !this.mIsInitForCoverSwitch) {
            return;
        }
        this.mHandler.post(new Runnable() { // from class: com.android.server.power.VivoPowerManagerServiceImpl.12
            @Override // java.lang.Runnable
            public void run() {
                VivoPowerManagerServiceImpl.this.coverStateChanged(whenNanos, covered);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void coverStateChanged(long whenNanos, boolean covered) {
        VSlog.d(TAG, "coverStateChanged:, mLastCovered = " + this.mLastCovered + ", currentCovered = " + covered);
        if (this.mLastCovered != covered) {
            if (covered) {
                synchronized (this.mPowerManagerService.mLock) {
                    this.mPowerManagerService.sleepPowerGroupLocked((PowerGroup) this.mPowerManagerService.mPowerGroups.get(0), SystemClock.uptimeMillis(), 104, 1000);
                }
            } else {
                synchronized (this.mPowerManagerService.mLock) {
                    this.mPowerManagerService.wakePowerGroupLocked((PowerGroup) this.mPowerManagerService.mPowerGroups.get(0), SystemClock.uptimeMillis(), 64, WAKE_UP_FOR_HALL, 1000, this.mContext.getOpPackageName(), 1000);
                }
            }
        }
        this.mLastCovered = covered;
    }

    public void setValueForPowerReport(long eventTime, int reason) {
        VSlog.i(TAG, "setValueForPowerReport，eventTime:" + eventTime + ", reason:" + reason);
        if (this.mPowerDataReport == null) {
            this.mPowerDataReport = PowerDataReport.getInstance();
        }
        if (this.mPowerDataReport.getReasonOfScreenOn() != null) {
        }
        if (reason != 55 && reason != 51) {
            this.mPowerDataReport.clearReasonOfScreenOn();
            return;
        }
        switch (reason) {
            case 51:
                this.mPowerDataReport.initSoi();
                this.mPowerDataReport.setStartTimeOfScreenOn(eventTime);
                this.mPowerDataReport.setReasonOfScreenOn("DoubleTap");
                break;
            case 55:
                this.mPowerDataReport.initSoi();
                this.mPowerDataReport.setStartTimeOfScreenOn(eventTime);
                this.mPowerDataReport.setReasonOfScreenOn("PowerKey");
                break;
        }
    }

    public void setStepTime(int stage, long time) {
        if (this.mPowerDataReport == null) {
            this.mPowerDataReport = PowerDataReport.getInstance();
        }
        if (this.mPowerDataReport.getReasonOfScreenOn() == null) {
            return;
        }
        this.mPowerDataReport.setStepTime(stage, time);
    }

    public void updateAndSendLastUserActivityTime(long userActivityTime, int event, int wakeLockSummary) {
        if (this.mPowerDataReport == null) {
            this.mPowerDataReport = PowerDataReport.getInstance();
        }
        if (!isKeepScreenOnWakeLock(wakeLockSummary)) {
            if (event == 1) {
                this.mPowerDataReport.sendUserActivityTime(userActivityTime, "event_button");
                this.mPowerDataReport.setLastUserActivityTime(userActivityTime);
            } else if (event == 2) {
                this.mPowerDataReport.sendUserActivityTime(userActivityTime, "event_touch");
                this.mPowerDataReport.setLastUserActivityTime(userActivityTime);
            }
        }
    }

    private boolean isKeepScreenOnWakeLock(int wakeLockSummary) {
        return ((wakeLockSummary & 2) == 0 && (wakeLockSummary & 4) == 0) ? false : true;
    }

    public void updateLastUserActivityTime(long userActivityTime, int wakeLockSummary, String reason) {
        if (this.mPowerDataReport == null) {
            this.mPowerDataReport = PowerDataReport.getInstance();
        }
        if ((!isKeepScreenOnWakeLock(wakeLockSummary) && isKeepScreenOnWakeLock(this.mLastWakeLockSummary)) || "event_wakeup".equals(reason)) {
            this.mPowerDataReport.setLastUserActivityTime(userActivityTime);
        }
        this.mLastWakeLockSummary = wakeLockSummary;
    }

    private boolean isPhoneCallState() {
        int phoneCallState1 = this.mTelephonyManager.getCallState(SubscriptionManager.getSubscriptionId(0));
        int phoneCallState2 = this.mTelephonyManager.getCallState(SubscriptionManager.getSubscriptionId(1));
        VSlog.d(TAG, "phoneCallState1 = " + phoneCallState1 + ", phoneCallState2 = " + phoneCallState2);
        return phoneCallState1 == 2 || phoneCallState2 == 2 || phoneCallState1 == 1 || phoneCallState2 == 1;
    }

    private FingerprintKeyguardInternal getFingerprintUnlockController() {
        if (this.mFingerprintUnlockController == null) {
            this.mFingerprintUnlockController = (FingerprintKeyguardInternal) LocalServices.getService(FingerprintKeyguardInternal.class);
        }
        return this.mFingerprintUnlockController;
    }

    private class FingerprintWakeUpCallback implements FingerprintKeyguardInternal.WakeUpCallback {
        private FingerprintWakeUpCallback() {
        }

        public void prepareDisplay() {
            synchronized (VivoPowerManagerServiceImpl.this.mPowerManagerService.mLock) {
                if (VivoPowerManagerServiceImpl.this.mPowerManagerService.mDisplayManagerInternal != null) {
                    int displayId = getDisplayId();
                    VSlog.d(VivoPowerManagerServiceImpl.TAG, "prepareDisplay " + displayId);
                    VivoPowerManagerServiceImpl.this.mPowerManagerService.mDisplayManagerInternal.prepareDisplay(displayId);
                } else {
                    VSlog.w(VivoPowerManagerServiceImpl.TAG, "prepareDisplay null");
                }
            }
        }

        public void setDisplayState(int state) {
            synchronized (VivoPowerManagerServiceImpl.this.mPowerManagerService.mLock) {
                if (VivoPowerManagerServiceImpl.this.mPowerManagerService.mDisplayManagerInternal != null) {
                    int displayId = getDisplayId();
                    VSlog.d(VivoPowerManagerServiceImpl.TAG, "setDisplayState: " + displayId + " " + state);
                    VivoPowerManagerServiceImpl.this.mPowerManagerService.mDisplayManagerInternal.setDisplayState(displayId, state);
                } else {
                    VSlog.w(VivoPowerManagerServiceImpl.TAG, "setDisplayState null");
                }
            }
        }

        public void updateDisplay() {
            synchronized (VivoPowerManagerServiceImpl.this.mPowerManagerService.mLock) {
                if (VivoPowerManagerServiceImpl.this.mPowerManagerService.mDisplayManagerInternal != null) {
                    int displayId = getDisplayId();
                    VSlog.d(VivoPowerManagerServiceImpl.TAG, "updateDisplay " + displayId);
                    VivoPowerManagerServiceImpl.this.mPowerManagerService.mDisplayManagerInternal.updateDisplay(displayId);
                } else {
                    VSlog.w(VivoPowerManagerServiceImpl.TAG, "updateDisplay null");
                }
            }
        }

        private int getDisplayId() {
            if (VivoPowerManagerServiceImpl.this.mIsFlipPhone && DeviceStateMonitor.isDeviceFold(VivoPowerManagerServiceImpl.this.mCurrentFoldState)) {
                return VivoPowerManagerServiceImpl.this.DISPLAY_ID_SECONDARY;
            }
            return 0;
        }
    }

    public boolean isOutSizeOfWakelock(int uid) {
        if (!this.mWakelocksForUid.containsKey(Integer.valueOf(uid))) {
            this.mWakelocksForUid.put(Integer.valueOf(uid), 1);
            return false;
        }
        int count = this.mWakelocksForUid.get(Integer.valueOf(uid)).intValue();
        if (count > 100) {
            VSlog.d(TAG, "Non system applications cannot request more than 100 power locks");
            return true;
        }
        this.mWakelocksForUid.put(Integer.valueOf(uid), Integer.valueOf(count + 1));
        return false;
    }

    public void relaseWakelockForUid(int uid) {
        if (this.mWakelocksForUid.containsKey(Integer.valueOf(uid))) {
            int count = this.mWakelocksForUid.get(Integer.valueOf(uid)).intValue();
            if (count <= 1) {
                this.mWakelocksForUid.remove(Integer.valueOf(uid));
            } else {
                this.mWakelocksForUid.put(Integer.valueOf(uid), Integer.valueOf(count - 1));
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:125:0x037f A[Catch: all -> 0x0386, TRY_ENTER, TryCatch #1 {all -> 0x0386, blocks: (B:6:0x000f, B:13:0x002b, B:17:0x0058, B:24:0x0097, B:26:0x009f, B:36:0x0111, B:129:0x0387, B:125:0x037f, B:126:0x0384, B:56:0x01dd, B:57:0x01e5, B:59:0x01eb, B:62:0x01f8, B:64:0x01fc, B:66:0x0200, B:68:0x0208, B:70:0x0211, B:72:0x0219), top: B:133:0x000d }] */
    /* JADX WARN: Type inference failed for: r7v0 */
    /* JADX WARN: Type inference failed for: r7v17, types: [boolean] */
    /* JADX WARN: Type inference failed for: r7v18 */
    /* JADX WARN: Type inference failed for: r7v19 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int onFrozenPackageHoldWakeLockUid(int r34, boolean r35) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 905
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.power.VivoPowerManagerServiceImpl.onFrozenPackageHoldWakeLockUid(int, boolean):int");
    }

    public void handleWakeLockDeathForFrozen(PowerManagerService.WakeLock wakeLock) {
        synchronized (this.mPowerManagerService.mLock) {
            int size = this.mNewFrozenWakelockForSourceWork.size();
            for (int i = size - 1; i >= 0; i--) {
                PowerManagerService.WakeLock wlock = this.mNewFrozenWakelockForSourceWork.get(i);
                if (wlock.mLock == wakeLock.mLock) {
                    VSlog.d(TAG, "unfrozen binder die wake lock : " + wakeLock.toString());
                    try {
                        wlock.unlinkToDeath();
                    } catch (NoSuchElementException e) {
                        VSlog.e(TAG, "this wakelock has been unlink to death, not need repeat unlink");
                    }
                    this.mNewFrozenWakelockForSourceWork.remove(i);
                }
            }
        }
    }

    public void releaseWakelockForFrozen(IBinder lock) {
        synchronized (this.mPowerManagerService.mLock) {
            int size = this.mNewFrozenWakelockForSourceWork.size();
            for (int i = size - 1; i >= 0; i--) {
                PowerManagerService.WakeLock wlock = this.mNewFrozenWakelockForSourceWork.get(i);
                if (wlock.mLock == lock) {
                    VSlog.d(TAG, "unfrozen release wake lock : " + wlock.toString());
                    try {
                        wlock.unlinkToDeath();
                    } catch (NoSuchElementException e) {
                        VSlog.e(TAG, "this wakelock has been unlink to death, not need repeat unlink");
                    }
                    this.mNewFrozenWakelockForSourceWork.remove(i);
                }
            }
        }
    }

    public void dumpFrozenWakelock(PrintWriter pw) {
        pw.println();
        pw.println("Frozen Wake Locks: size=" + this.mNewFrozenWakelockForSourceWork.size());
        Iterator<PowerManagerService.WakeLock> it = this.mNewFrozenWakelockForSourceWork.iterator();
        while (it.hasNext()) {
            PowerManagerService.WakeLock wl = it.next();
            pw.println("  " + wl);
        }
    }

    public int onFrozenPackage(String packageName, int uid, boolean isFrozen) {
        if (Binder.getCallingUid() != 1000 || TextUtils.isEmpty(packageName)) {
            return 0;
        }
        try {
            return onFrozenPackageHoldWakeLockUid(uid, isFrozen);
        } catch (Exception e) {
            VSlog.e(TAG, "onFrozenPackage uid = " + uid + ", isfrozen = " + isFrozen + ", exception : " + e);
            return 0;
        }
    }

    public boolean updateStateForLastmode(String details) {
        if (!details.equals("SosCountdownActivity")) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.power.VivoPowerManagerServiceImpl.13
                @Override // java.lang.Runnable
                public void run() {
                    VivoPowerManagerServiceImpl.this.startLastmodeService();
                }
            });
            return true;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startLastmodeService() {
        try {
            VSlog.d(TAG, "startLastmodeService");
            Intent intent = new Intent();
            intent.setComponent(new ComponentName("com.bbk.SuperPowerSave", "com.vivo.last.LastService"));
            intent.setAction("action_press_power_button");
            intent.putExtra("extra_key_from", "power_key");
            this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            VLog.e(TAG, "start lastmode service failed : " + e);
        }
    }

    private final class AudioVolumeRevice extends BroadcastReceiver {
        private AudioVolumeRevice() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            VivoPowerManagerServiceImpl.this.updateAudioVolume();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAudioVolume() {
        this.mIsMediaVolumeOpen = this.mAudioManager.getStreamVolume(3) > 0;
    }

    private boolean isKeyguardOccludedByMusicWindowAndKeepSilent() {
        if (this.mPowerManagerService.mPolicy == null || !this.mPowerManagerService.mPolicy.isKeyguardOccluded()) {
            return false;
        }
        return !(this.mIsMediaPlaying && this.mIsMediaVolumeOpen) && this.MUSIC_APP_LIST.contains(getOccludedPackageName(0));
    }

    private String getOccludedPackageName(int displayId) {
        if (mWindowManagerInternal == null) {
            mWindowManagerInternal = (WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class);
        }
        return mWindowManagerInternal.getOccludedPackageName(displayId);
    }

    public void goToSleepInternalForGameMemc() {
        if (VivoDisplayEnhanceManagerService.isNovaAvailable() && this.mNovaUsecaseController != null) {
            this.mNovaUsecaseController.goToSleepInternal();
        }
    }

    public boolean getProfessionModeOpen() {
        return this.mIsProfessionModeOpen;
    }

    public boolean getInCareermodeEntry() {
        return this.mIsInCareermodeEntry;
    }

    public void updateProfessionModeOpen() {
        if (!this.mIsProfessionModeSupport) {
            return;
        }
        boolean isProfessionModeOpen = this.mIsProfessionModeStateOpen && this.mIsExtendAutoLockScreenTimeOpen && !this.mIsForegoundOfCamera && !this.mIsKeyguarLocked && (this.mPowerManagerService.mWakeLockSummary & 32) == 0;
        if (isProfessionModeOpen != this.mIsProfessionModeOpen) {
            VSlog.d(TAG, "update profession mode open = " + isProfessionModeOpen);
            this.mIsProfessionModeOpen = isProfessionModeOpen;
            this.mPowerManagerService.notifyProfessionModeOpenChanged(this.mIsProfessionModeOpen);
        }
    }

    public void keyguardLockedChanged(boolean locked) {
        if (this.mIsKeyguarLocked != locked) {
            this.mIsKeyguarLocked = locked;
            updateProfessionModeOpen();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void foregoundOfCameraStateChanged() {
        boolean isForegoundOfCamera = isForegroundOfPackageName("com.android.camera");
        if (this.mIsForegoundOfCamera != isForegoundOfCamera) {
            this.mIsForegoundOfCamera = isForegoundOfCamera;
            updateProfessionModeOpen();
        }
    }

    private void professionSettingsChanged() {
        boolean isProfessionModeStateOpen = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), CareerModeMonitor.SETTINGS_KEY_CAREER_MODE_ENABLED, 0, -2) == 1;
        boolean isExtendAutoLockScreenTimeOpen = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "vivo_career_mode_extend_auto_lock_screen_time_toggle_state", 1, -2) == 1;
        boolean changed = false;
        if (this.mIsProfessionModeStateOpen != isProfessionModeStateOpen) {
            this.mIsProfessionModeStateOpen = isProfessionModeStateOpen;
            changed = true;
        }
        if (this.mIsExtendAutoLockScreenTimeOpen != isExtendAutoLockScreenTimeOpen) {
            this.mIsExtendAutoLockScreenTimeOpen = isExtendAutoLockScreenTimeOpen;
            changed = true;
        }
        if (changed) {
            updateProfessionModeOpen();
        }
        boolean isInCareermodeEntry = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "vivo_career_mode_sleeping_state", 0, -2) == 1;
        if (this.mIsInCareermodeEntry != isInCareermodeEntry) {
            VSlog.d(TAG, "update profession mode entry = " + isInCareermodeEntry);
            this.mIsInCareermodeEntry = isInCareermodeEntry;
            this.mPowerManagerService.userActivityInternal(0, SystemClock.uptimeMillis(), 0, 0, 1000);
        }
    }

    private boolean isForegroundOfPackageName(String packageName) {
        String currentPackageName;
        if (this.mActivityManagerInternal == null || (currentPackageName = this.mActivityManagerInternal.getPackageNameByPid(this.mCurrentActivityPid)) == null) {
            return false;
        }
        return currentPackageName.equals(packageName);
    }

    public void onUpdateGlobalWakefulness(int reason) {
        if (reason == 4) {
            if (this.mSARI == null) {
                this.mSARI = (SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class);
            }
            if (this.mSARI != null) {
                this.mSARI.onKeyguardStateChanged(true);
            }
        }
    }

    public void bootCompleted() {
        if (isCoverScreenControlSupport || IS_IC_INPUT) {
            this.mIsInitForCoverSwitch = true;
            if (this.mInputManagerInternal == null) {
                this.mInputManagerInternal = (InputManagerInternal) LocalServices.getService(InputManagerInternal.class);
            }
            if (this.mInputManagerInternal != null) {
                boolean covered = this.mInputManagerInternal.getLidSwitchState(-1, -256, 11) == 1;
                notifyMachineCovered(0L, covered);
            }
        }
    }

    public void reportPowerSaveWhitelistApps(String callingPkgName, int add, String method, ArrayList<String> pkgNames, ArrayList<String> currentPowerSaveWhitelistUserApps, ArrayList<String> currentPowerSaveWhitelistSystemApps) {
        if (this.mPowerDataReport == null) {
            this.mPowerDataReport = PowerDataReport.getInstance();
        }
        this.mPowerDataReport.reportPowerSaveWhitelistApps(callingPkgName, add, method, pkgNames, currentPowerSaveWhitelistUserApps, currentPowerSaveWhitelistSystemApps);
    }
}
