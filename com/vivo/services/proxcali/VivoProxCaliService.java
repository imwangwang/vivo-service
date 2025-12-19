package com.vivo.services.proxcali;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.display.DisplayManager;
import android.hardware.display.VivoDisplayModule;
import android.hardware.display.VivoDisplayStateManager;
import android.multidisplay.MultiDisplayManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.PowerManager;
import android.os.SystemProperties;
import android.telephony.TelephonyManager;
import android.view.Display;
import android.view.DisplayEventReceiver;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.sensor.nit.animate.Common;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.sensor.implement.VivoSensorImpl;
import com.vivo.sensor.info.SensorDataRotation;
import com.vivo.sensor.sensoroperate.DeviceParaProvideService;
import com.vivo.sensor.sensoroperate.SensorTestResult;
import com.vivo.sensor.sensoroperate.VivoSensorOperationResult;
import com.vivo.sensor.sensoroperate.VivoSensorOperationUtils;
import com.vivo.sensor.sensoroperate.VivoSensorTest;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.rms.display.GlobalConfigs;
import com.vivo.services.rms.display.PhysicalDisplay;
import com.vivo.services.rms.display.PhysicalDisplayManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import vivo.app.proxcali.IVivoProxCali;

/* loaded from: classes.dex */
public class VivoProxCaliService extends IVivoProxCali.Stub {
    private static final String ACTION_BBK_LOG_CHANGE = "android.vivo.bbklog.action.CHANGED";
    private static final String ACTION_DAY_START_CLOCK_TIMER = "android.intent.action.auto_bright.day.start";
    private static final String ACTION_PHONE_STATE_CHANGE = "android.intent.action.PHONE_STATE";
    private static final String ACTION_WECHAT_OPEN = "android.intent.action.open";
    private static final String ACTION_WECHAT_QUIT = "android.intent.action.quit";
    private static final int APDS9960_PROXIMITY_RAW_MARGIN = 10;
    private static final String BASE_THRESHOLD_SENSOR = "persist.sys.base_threshold_prox";
    private static final String BASE_THRESHOLD_SENSOR_B = "persist.sys.base_threshold_prox_b";
    private static final int CALL_PHONE_CALLING = 9;
    private static final int CALL_PHONE_OFFHOOK = 10;
    private static final int CALL_STATE_DIALING = 2;
    private static final int CALL_STATE_IDLE = 0;
    private static final int CALL_STATE_OFFHOOK = 3;
    private static final int CALL_STATE_RINGING = 1;
    private static final int EM_ACC_BIAS_FILE_CREATE = 1285;
    private static final int ENHANCE_PROXIMITY_POWER = 1;
    private static final String FINGER_MODULE_NAME = "UDFingerprint";
    private static final int GP2AP052A_PROXIMITY_RAW_MARGIN = 400;
    private static final String KEY_BOOL_IS_GLOBAL_VISIBLE = "key_bool_is_global_visible";
    private static final String KEY_BOOL_IS_MODULE_VISIBLE = "key_bool_is_module_visible";
    private static final String KEY_INT_DISPLAY_ID = "key_int_display_id";
    private static final String KEY_STRING_MODULE = "key_string_module";
    private static final int LIGHT_TIMES_LIMIT = 12;
    private static final int MAX_CALI_RETRY_TIMES = 5;
    private static final int MSG_BOOT_COMPLETE = 12288;
    private static final int MSG_CREATE_ACC_FILE_ON_BOOT = 4101;
    private static final int MSG_DISPLAY_CHANGED = 8193;
    private static final int MSG_DISPLAY_CONTENT_CHANGED = 8192;
    private static final int MSG_SHOW_DIALOG_BY_ACC = 4102;
    private static final int MSG_VIVONOTIFY_PHONESTATE = 4100;
    private static final int MSG_VIVONOTIFY_WECHAT_OPEN = 4103;
    private static final int MSG_VIVONOTIFY_WECHAT_QUIT = 4104;
    private static final int MSG_VIVOSENSORTEST_ONBOOT_EVENT = 4096;
    private static final int MSG_VIVOSENSORTEST_ONSCREENON_EVENT = 4097;
    private static final String NEED_CHANGE_PROXIMITY_PULSE = "persist.sys.need_change_pulse";
    private static final String PROP_ACC_CALI_DATA = "persist.sys.gsensor_cal_xyz";
    private static final String PROP_SENSOR_DUMP_KEY = "debug.sensor.dump";
    public static final int PROXIMITY_BOOTUP_CALI = 0;
    public static final int PROXIMITY_PHONE_CALI = 2;
    public static final int PROXIMITY_POWERKEY_CALI = 1;
    private static final int PROXIMITY_TIMES_LIMIT = 12;
    public static final int PROXIMITY_UNKNOWN_CALI = -1;
    private static final int PROX_B_SET_CALI_OFFSET_DATA = 837;
    private static final String PS_CALI_FLAG = "persist.sys.ps_cali_flag";
    private static final String PS_CALI_OFFSET_DATA_B = "persist.sys.ps_cali_offset_data_b";
    private static final String PS_CALI_OFFSET_FLAG = "persist.sys.ps_offset";
    private static final String PS_CALI_OFFSET_FLAG_B = "persist.sys.ps_offset_b";
    private static final int PS_DRIVER_TEMP_CALI = 527;
    private static final int PS_DRIVER_TEMP_CALI_BACK = 839;
    private static final int PS_NOTIFY_ENG_MODE = 530;
    private static final int PS_SET_CALI_OFFSET_DATA = 524;
    private static final int PS_SET_ENG_CALI_DATA = 520;
    private static final int PS_SET_ENG_CALI_DATA_BACK = 834;
    private static final int PS_SET_ENG_CALI_DATA_FRONT_LOW = 529;
    private static final int SENSOR_COMMAND_PROXIMITY_ENG_MODE = 2063;
    private static final int SENSOR_COMMAND_SET_PS_CALI_DATA = 22;
    private static final int SENSOR_COMMAND_SET_PS_CALI_OFFSET_DATA = 24;
    private static final int SENSOR_COMMAND_SET_PS_DRIVER_TEMP_CALI = 25;
    private static final int SENSOR_COMMAND_SET_PS_PARA_INDEX = 9;
    private static final String SENSOR_DUMP_DISABLED = "disabled";
    private static final String SENSOR_DUMP_ENABLED = "enabled";
    private static final int STATE_PHONE_CALLING = 32;
    private static final int STATE_PHONE_UNDER_FLAT = 64;
    private static final int STATE_PROXIMITY_SCREEN_OFF_WAKE_LOCK = 16;
    private static final String TAG = "ProxCaliService";
    private static final int TMD2772_PROXIMITY_RAW_MARGIN = 50;
    private static final String TMP_BASE_THRESHOLD_SENSOR = "persist.sys.tmp_base_thres_prox";
    private static final String Under_TEMP_BASE_THRESHOLD_SENSOR = "persist.sys.tmp_base_thres_prox_under";
    private static final int VIVO_MAIN_SCREEN_ID = 0;
    private static final int VIVO_SECOND_SCREEN_ID = 4096;
    private static HandlerThread mVivoSensortThread;
    private FilterAppShake filterAppShake;
    private int mBackDisplayState;
    private final IntentFilter mBootCompleteFilter;
    private final BroadcastReceiver mBootPsCaliReceiver;
    private final IntentFilter mBrightDayFilter;
    private int mCallNewState;
    private int mCallOldeState;
    private Context mContext;
    private DeviceParaProvideService mDeviceParaProvideService;
    private long mDirectCallTime;
    private Display mDisplayBack;
    private DisplayConfigListener mDisplayConfigListener;
    private VivoDisplayStateManager.DisplayContentListener mDisplayContentListener;
    private Display mDisplayFront;
    private DisplayHandler mDisplayHandler;
    private HandlerThread mDisplayHandlerThread;
    private DisplayManager mDisplayManager;
    private DreGrayStateMonitor mDreGrayStateMonitor;
    private boolean mFingerIconVisable;
    private int mFrontDisplayState;
    private boolean mIsCrystalAnim;
    private int mLastBackDisplayState;
    private int mLastFrontDisplayState;
    private float mLightCaliValue;
    private int mLightCounts;
    private Sensor mLightSensor;
    private SensorEventListener mLightSensorListener;
    private float mLightThreshould;
    private final IntentFilter mLogSwtichFilter;
    private final IntentFilter mPhoneFilter;
    private int mPhoneFlag;
    private long mPhoneStateOffHookTs;
    private PhysicalDisplayManager mPhysicalDisplayManager;
    private MultiDisplayManager mProiximityDisplayManager;
    private HandlerThread mProxCaliThread;
    private int mProximityDisplayId;
    private MultiDisplayManager.FocusDisplayListener mProximityFocusDisplayListener;
    private Sensor mProximitySensor;
    private SensorEventListener mProximitySensorListenerVST;
    private int mResetSensorHubCommand;
    private SarCalibration mSarCalibration;
    private final IntentFilter mScreenOffFilter;
    private final IntentFilter mScreenOnFilter;
    private final BroadcastReceiver mSensorBroadReceiver;
    private SensorDataRotation mSensorDataRotation;
    private SensorDump mSensorDump;
    private SensorManager mSensorManager;
    private SmoothDimmingMonitor mSmoothDimmingMonitor;
    private Runnable mStartCaliRunnable;
    private Handler mStartHandler;
    private Runnable mStopCaliRunnable;
    private Handler mStopHandler;
    private int[] mTestArg;
    private SensorTestResult mTestResult;
    private String mVideoPhoneCallId;
    private int mVideoState;
    private DisplayManager.DisplayListener mVivoDisplayListener;
    private VivoDisplayStateManager mVivoDisplayStateManager;
    private VivoSensorImpl mVivoSensorImpl;
    private VivoSensorOperationUtils mVivoSensorOperationUtils;
    private VivoSensorTest mVivoSensorTest;
    private VivoSensorTestHandler mVivoSensorTestHandler;
    private PowerManager.WakeLock mWakeLock;
    private PowerManager pm;
    private static boolean mIsCalibrationing = false;
    private static boolean mNeedStopCali = false;
    private static boolean mIsVerifying = false;
    private static boolean mIsUseVST = true;
    private static boolean isNormalProx = false;
    private static boolean isUnderProx = SensorConfig.isUnderProx();
    private static boolean isDoubleScreen = SensorConfig.isDoubleScreen();
    private static boolean mScreenOnProxTempCali = SensorConfig.isScreenOnProxTempCali();
    private static boolean mIsDriverProxTempCali = SensorConfig.isDriverProxTempCali();
    private static boolean mChangeProxParam = false;
    private static boolean mIsSupportCreateAccFile = false;
    private static boolean mLightLeak = false;
    private static boolean mDecreaseProxBaseValue = SensorConfig.decreaseProxBaseValue();
    private static int mCaliStartBy = -1;
    private static int mLastTmpThreshHold = -1;
    private static int mCurrentTmpThreshHold = -1;
    private static final String mOpEntry = SystemProperties.get("ro.vivo.op.entry", LcmProperty.DEFAULT_SYS_LOG_CTRL);
    private static int mPhoneState = 0;

    private static boolean isOpEntry() {
        return mOpEntry.equals("CMCC") || mOpEntry.contains("_RW");
    }

    public int camera_record() {
        return -1;
    }

    private void doPsCaliUseVST(SensorTestResult mRes) {
        if (this.mVivoSensorTest != null) {
            this.mVivoSensorTest.vivoSensorTest(36, mRes, this.mTestArg, 0);
            if (this.mLightCaliValue > 5000.0f) {
                mRes.mSuccess = 0;
                VLog.d(TAG, "mLightCaliValue =" + this.mLightCaliValue);
            }
            if (mRes.mSuccess == 1) {
                String strVal = Integer.toString(Math.round(mRes.mTestVal[0]));
                int defBase = Math.round(mRes.mDefBase[0]);
                if (mLightLeak) {
                    mCurrentTmpThreshHold = Math.round(mRes.mTestVal[0]);
                    if (mLastTmpThreshHold == -1) {
                        mLastTmpThreshHold = mCurrentTmpThreshHold;
                    }
                    TelephonyManager tpManager = (TelephonyManager) this.mContext.getSystemService("phone");
                    if (tpManager != null) {
                        VLog.d(TAG, "mLastTmpThreshHold = " + mLastTmpThreshHold + " mCurrentTmpThreshHold = " + mCurrentTmpThreshHold + " mCaliStartBy = " + mCaliStartBy + " isRinging = " + tpManager.isRinging());
                    }
                    if (tpManager != null && tpManager.isRinging() && mCaliStartBy == 2) {
                        if (mCurrentTmpThreshHold < mLastTmpThreshHold + 1000) {
                            VLog.d(TAG, "Allow Prox temp cali when Ringing within the range");
                        } else {
                            VLog.d(TAG, "Forbit Prox temp cali when Ringing out of the range");
                            return;
                        }
                    }
                    mLastTmpThreshHold = mCurrentTmpThreshHold;
                }
                try {
                    SystemProperties.set(TMP_BASE_THRESHOLD_SENSOR, strVal);
                } catch (Exception e) {
                    VLog.d(TAG, "setprop persist.sys.tmp_base_thres_prox failed");
                }
                VLog.d(TAG, "setprop persist.sys.tmp_base_thres_prox " + strVal);
                VLog.d(TAG, "doPsCaliUseVST success: " + mRes.dumpString());
                this.mTestArg[0] = Math.min(255, SystemProperties.getInt(BASE_THRESHOLD_SENSOR, 0));
                this.mTestArg[1] = 0;
                if (SystemProperties.getInt(BASE_THRESHOLD_SENSOR, defBase) >= 65535) {
                    this.mTestArg[2] = Math.round(mRes.mTestVal[0]);
                } else if (mDecreaseProxBaseValue) {
                    this.mTestArg[2] = Math.max(Math.round(mRes.mTestVal[0]), (int) mRes.mMinBase[0]);
                    VLog.d(TAG, "delta temp cali vla[0]:" + mRes.mTestVal[0] + "-----Arg[2]:" + this.mTestArg[2] + ";  minbase:" + mRes.mMinBase[0] + "maxbase:" + mRes.mMaxBase[0] + "\n");
                } else {
                    this.mTestArg[2] = Math.max(Math.round(mRes.mTestVal[0]), SystemProperties.getInt(BASE_THRESHOLD_SENSOR, defBase));
                }
                this.mVivoSensorTest.vivoSensorTest(34, mRes, this.mTestArg, this.mTestArg.length);
                return;
            }
            DeviceParaProvideService dpService = (DeviceParaProvideService) this.mContext.getSystemService("device_para_provide_service");
            this.mTestArg[0] = Math.min(255, SystemProperties.getInt(BASE_THRESHOLD_SENSOR, 0));
            if (mCaliStartBy == 2) {
                this.mTestArg[1] = 1;
            } else {
                this.mTestArg[1] = 0;
            }
            if (dpService != null) {
                this.mTestArg[2] = Math.max(SystemProperties.getInt(TMP_BASE_THRESHOLD_SENSOR, dpService.getPsBaseValue()), SystemProperties.getInt(BASE_THRESHOLD_SENSOR, dpService.getPsBaseValue()));
            } else {
                this.mTestArg[2] = Math.max(SystemProperties.getInt(TMP_BASE_THRESHOLD_SENSOR, 500), SystemProperties.getInt(BASE_THRESHOLD_SENSOR, 500));
            }
            this.mVivoSensorTest.vivoSensorTest(34, mRes, this.mTestArg, this.mTestArg.length);
            VLog.d(TAG, "doPsCaliUseVST fail: " + mRes.dumpString() + " set caldata as" + this.mTestArg[2]);
        }
    }

    public void setPhoneVideoCallState(String callId, int videoState, int callOldState, int callNewState) {
        this.mVideoPhoneCallId = callId;
        this.mVideoState = videoState;
        this.mCallOldeState = callOldState;
        this.mCallNewState = callNewState;
    }

    private void enableBackProximityDriverCali(boolean enable) {
        if (enable) {
            new SensorTestResult();
            int mBaseValue = SystemProperties.getInt(BASE_THRESHOLD_SENSOR_B, -1);
            mIsCalibrationing = true;
            mNeedStopCali = false;
            int[] mTempTestArg = {25, mBaseValue, 0};
            mIsCalibrationing = false;
            mNeedStopCali = false;
            return;
        }
        if (!mNeedStopCali) {
            mNeedStopCali = true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void enabledrivercali(boolean enable) {
        if (mIsCalibrationing && enable) {
            VLog.d(TAG, "enabledrivercali,return,as mIsCalibrationing=" + mIsCalibrationing + " enable=" + enable);
            return;
        }
        if (SensorConfig.isDoubleScreen()) {
            enableBackProximityDriverCali(enable);
            return;
        }
        if (enable) {
            SensorTestResult mTempRes = new SensorTestResult();
            int mBaseValue = SystemProperties.getInt(BASE_THRESHOLD_SENSOR, -1);
            mIsCalibrationing = true;
            mNeedStopCali = false;
            int[] mTempTestArg = {25, mBaseValue, 0};
            if (this.mVivoSensorTest != null) {
                this.mVivoSensorTest.vivoSensorTest(527, mTempRes, mTempTestArg, mTempTestArg.length);
                VLog.d(TAG, "enabledrivercali cali_data: data[0]" + mTempTestArg[0] + " cali_data " + mTempTestArg[1]);
            }
            mIsCalibrationing = false;
            mNeedStopCali = false;
            return;
        }
        if (!mNeedStopCali) {
            mNeedStopCali = true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void enableCalibrationUseVST(boolean enable) {
        if (mIsCalibrationing && enable) {
            VLog.d(TAG, "WIRED,return,as mIsCalibrationing=" + mIsCalibrationing + " enable=" + enable);
            return;
        }
        if (enable) {
            mIsCalibrationing = true;
            mNeedStopCali = false;
            this.mSensorManager.registerListener(this.mProximitySensorListenerVST, this.mProximitySensor, 1);
            this.mLightCounts = 0;
            this.mLightCaliValue = 0.0f;
            this.mSensorManager.registerListener(this.mLightSensorListener, this.mLightSensor, 1);
            doPsCaliUseVST(this.mTestResult);
            if (this.mTestResult.mSuccess == 1 || mCaliStartBy != 2) {
                if (this.mTestResult.mSuccess != 1 && (mCaliStartBy == 0 || mCaliStartBy == 1)) {
                    for (int i = 0; i < 5 && !mNeedStopCali; i++) {
                        doPsCaliUseVST(this.mTestResult);
                        if (this.mTestResult.mSuccess == 1) {
                            break;
                        }
                    }
                } else {
                    VLog.d(TAG, "finish prox temp cali");
                }
            } else {
                TelephonyManager tpManager = (TelephonyManager) this.mContext.getSystemService("phone");
                if (tpManager != null) {
                    while (this.mTestResult.mSuccess != 1 && tpManager.isRinging() && !mNeedStopCali) {
                        doPsCaliUseVST(this.mTestResult);
                        if (this.mTestResult.mSuccess == 1) {
                            break;
                        }
                    }
                }
            }
            new SensorTestResult();
            int[] iArr = new int[3];
            this.mSensorManager.unregisterListener(this.mProximitySensorListenerVST);
            this.mSensorManager.unregisterListener(this.mLightSensorListener);
            mIsCalibrationing = false;
            mNeedStopCali = false;
            return;
        }
        if (!mNeedStopCali) {
            mNeedStopCali = true;
        }
        this.mSensorManager.unregisterListener(this.mLightSensorListener);
    }

    public static String sss(String myString) {
        Pattern CRLF = Pattern.compile("(\r\n|\r|\n|\n\r)");
        Matcher m = CRLF.matcher(myString);
        if (!m.find()) {
            return null;
        }
        String newString = m.replaceAll("");
        return newString;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void runDisplayContentChanged(int displayId, boolean globalVisible, String module, boolean moduleVisible) {
        if (SensorConfig.logOpened()) {
            VLog.d(TAG, "display :" + displayId + " globalVisible:" + globalVisible + " module:" + module + " moduleVisible:" + moduleVisible);
        }
        if (displayId == 0 && "UDFingerprint".equals(module)) {
            this.mFingerIconVisable = moduleVisible;
            this.mVivoSensorImpl.notifyFingerIconChange(this.mFingerIconVisable);
        }
    }

    class DisplayHandler extends Handler {
        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 8192:
                    Bundle bundle = msg.getData();
                    int displayId = bundle.getInt(VivoProxCaliService.KEY_INT_DISPLAY_ID);
                    boolean globalVisible = bundle.getBoolean(VivoProxCaliService.KEY_BOOL_IS_GLOBAL_VISIBLE);
                    String module = bundle.getString(VivoProxCaliService.KEY_STRING_MODULE);
                    boolean moduleVisible = bundle.getBoolean(VivoProxCaliService.KEY_BOOL_IS_MODULE_VISIBLE);
                    VivoProxCaliService.this.runDisplayContentChanged(displayId, globalVisible, module, moduleVisible);
                    break;
                case VivoProxCaliService.MSG_DISPLAY_CHANGED /* 8193 */:
                    int displayId2 = msg.arg1;
                    VivoProxCaliService.this.runDisplayChanged(displayId2);
                    break;
            }
        }

        public DisplayHandler(Looper looper) {
            super(looper);
        }
    }

    class VivoSensorTestHandler extends Handler {
        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 4096:
                    VivoProxCaliService.this.handlerOnBootVivoSensorTestEvent();
                    break;
                case 4097:
                    VivoProxCaliService.this.handlerVivoSensorTestOnScreenOnEvent();
                    break;
                case VivoProxCaliService.MSG_VIVONOTIFY_PHONESTATE /* 4100 */:
                    VivoProxCaliService.mPhoneState = VivoProxCaliService.this.getPhoneCallState();
                    if (VivoProxCaliService.mPhoneState == 0) {
                        VivoProxCaliService.this.mPhoneStateOffHookTs = System.currentTimeMillis();
                    }
                    if (VivoProxCaliService.mPhoneState == 1 || VivoProxCaliService.mPhoneState == 2) {
                        VivoProxCaliService.this.notifyProxmitySwitchThres(9);
                        break;
                    } else {
                        VivoProxCaliService.this.notifyProxmitySwitchThres(10);
                        break;
                    }
                case VivoProxCaliService.MSG_CREATE_ACC_FILE_ON_BOOT /* 4101 */:
                    VivoProxCaliService.this.handleCreateAccFile();
                    break;
                case VivoProxCaliService.MSG_VIVONOTIFY_WECHAT_OPEN /* 4103 */:
                    VivoProxCaliService.this.notifyProxmitySwitchThres(9);
                    break;
                case VivoProxCaliService.MSG_VIVONOTIFY_WECHAT_QUIT /* 4104 */:
                    VivoProxCaliService.this.notifyProxmitySwitchThres(10);
                    break;
                case VivoProxCaliService.MSG_BOOT_COMPLETE /* 12288 */:
                    VivoProxCaliService.this.filterAppShake.handleBootComplete();
                    break;
            }
        }

        VivoSensorTestHandler(Looper looper) {
            super(looper);
        }
    }

    public VivoProxCaliService() {
        this.mResetSensorHubCommand = 201;
        this.mLightCounts = 0;
        this.mLightCaliValue = 0.0f;
        this.mLightThreshould = 500.0f;
        this.mBrightDayFilter = new IntentFilter(ACTION_DAY_START_CLOCK_TIMER);
        this.mLogSwtichFilter = new IntentFilter("android.vivo.bbklog.action.CHANGED");
        this.mProximitySensor = null;
        this.mLightSensor = null;
        this.pm = null;
        this.mWakeLock = null;
        this.mStartHandler = null;
        this.mStopHandler = null;
        this.mDisplayHandler = null;
        this.mVivoSensorTestHandler = null;
        this.mProximitySensorListenerVST = null;
        this.mLightSensorListener = null;
        this.mStartCaliRunnable = null;
        this.mStopCaliRunnable = null;
        this.mDeviceParaProvideService = null;
        this.mBootPsCaliReceiver = new BootcompleteReceiverForPsCali();
        this.mScreenOnFilter = new IntentFilter("android.intent.action.SCREEN_ON");
        this.mScreenOffFilter = new IntentFilter("android.intent.action.SCREEN_OFF");
        this.mPhoneFilter = new IntentFilter();
        this.mSensorBroadReceiver = new SensorBroadReceiver();
        this.mBootCompleteFilter = new IntentFilter("android.intent.action.BOOT_COMPLETED");
        this.mVivoSensorTest = VivoSensorTest.getInstance();
        this.mTestResult = new SensorTestResult();
        this.mTestArg = new int[3];
        this.mSensorDump = null;
        this.mIsCrystalAnim = false;
        this.mDirectCallTime = 0L;
        this.mProiximityDisplayManager = null;
        this.mProximityDisplayId = -1;
        this.mVivoSensorImpl = null;
        this.mFingerIconVisable = false;
        this.mDisplayManager = null;
        this.mFrontDisplayState = 2;
        this.mBackDisplayState = 1;
        this.mLastFrontDisplayState = 2;
        this.mLastBackDisplayState = 1;
        this.mPhoneFlag = 0;
        this.mDisplayFront = null;
        this.mDisplayBack = null;
        this.mVideoPhoneCallId = null;
        this.mVideoState = -1;
        this.mCallOldeState = -1;
        this.mCallNewState = -1;
        this.mVivoSensorOperationUtils = null;
        this.mPhoneStateOffHookTs = -1L;
        this.mSarCalibration = null;
        this.mPhysicalDisplayManager = null;
        this.mDisplayConfigListener = null;
        this.mDisplayContentListener = new VivoDisplayStateManager.DisplayContentListener() { // from class: com.vivo.services.proxcali.VivoProxCaliService.1
            public void onDisplayContentChanged(int displayId, boolean globalVisible, String module, boolean moduleVisible) {
                if (VivoProxCaliService.this.mDisplayHandler != null) {
                    Message msg = Message.obtain();
                    msg.what = 8192;
                    Bundle bundle = msg.getData();
                    bundle.putInt(VivoProxCaliService.KEY_INT_DISPLAY_ID, displayId);
                    bundle.putBoolean(VivoProxCaliService.KEY_BOOL_IS_GLOBAL_VISIBLE, globalVisible);
                    bundle.putString(VivoProxCaliService.KEY_STRING_MODULE, module);
                    bundle.putBoolean(VivoProxCaliService.KEY_BOOL_IS_MODULE_VISIBLE, moduleVisible);
                    VivoProxCaliService.this.mDisplayHandler.sendMessage(msg);
                }
            }

            public void onListenerRegistered(List<VivoDisplayModule> primaryDisplayContent, List<VivoDisplayModule> secondaryDisplayContent) {
            }
        };
        this.mVivoDisplayListener = new DisplayManager.DisplayListener() { // from class: com.vivo.services.proxcali.VivoProxCaliService.6
            @Override // android.hardware.display.DisplayManager.DisplayListener
            public void onDisplayAdded(int displayId) {
            }

            @Override // android.hardware.display.DisplayManager.DisplayListener
            public void onDisplayRemoved(int displayId) {
            }

            @Override // android.hardware.display.DisplayManager.DisplayListener
            public void onDisplayChanged(int displayId) {
                if (VivoProxCaliService.this.mDisplayHandler != null) {
                    Message msg = Message.obtain();
                    msg.what = VivoProxCaliService.MSG_DISPLAY_CHANGED;
                    msg.arg1 = displayId;
                    VivoProxCaliService.this.mDisplayHandler.sendMessage(msg);
                }
            }
        };
        this.mProximityFocusDisplayListener = new MultiDisplayManager.FocusDisplayListener() { // from class: com.vivo.services.proxcali.VivoProxCaliService.7
            public void onFocusDisplayChanged(int displayId) {
                if (SensorConfig.logOpened()) {
                    VLog.d(VivoProxCaliService.TAG, "onFocusDisplayChanged display=" + displayId);
                }
                VivoProxCaliService.this.mProximityDisplayId = displayId;
                VivoProxCaliService.this.mVivoSensorImpl.notifyScreenChange(VivoProxCaliService.this.mProximityDisplayId);
            }
        };
    }

    public VivoProxCaliService(Context context) {
        this.mResetSensorHubCommand = 201;
        this.mLightCounts = 0;
        this.mLightCaliValue = 0.0f;
        this.mLightThreshould = 500.0f;
        this.mBrightDayFilter = new IntentFilter(ACTION_DAY_START_CLOCK_TIMER);
        this.mLogSwtichFilter = new IntentFilter("android.vivo.bbklog.action.CHANGED");
        this.mProximitySensor = null;
        this.mLightSensor = null;
        this.pm = null;
        this.mWakeLock = null;
        this.mStartHandler = null;
        this.mStopHandler = null;
        this.mDisplayHandler = null;
        this.mVivoSensorTestHandler = null;
        this.mProximitySensorListenerVST = null;
        this.mLightSensorListener = null;
        this.mStartCaliRunnable = null;
        this.mStopCaliRunnable = null;
        this.mDeviceParaProvideService = null;
        this.mBootPsCaliReceiver = new BootcompleteReceiverForPsCali();
        this.mScreenOnFilter = new IntentFilter("android.intent.action.SCREEN_ON");
        this.mScreenOffFilter = new IntentFilter("android.intent.action.SCREEN_OFF");
        this.mPhoneFilter = new IntentFilter();
        this.mSensorBroadReceiver = new SensorBroadReceiver();
        this.mBootCompleteFilter = new IntentFilter("android.intent.action.BOOT_COMPLETED");
        this.mVivoSensorTest = VivoSensorTest.getInstance();
        this.mTestResult = new SensorTestResult();
        this.mTestArg = new int[3];
        this.mSensorDump = null;
        this.mIsCrystalAnim = false;
        this.mDirectCallTime = 0L;
        this.mProiximityDisplayManager = null;
        this.mProximityDisplayId = -1;
        this.mVivoSensorImpl = null;
        this.mFingerIconVisable = false;
        this.mDisplayManager = null;
        this.mFrontDisplayState = 2;
        this.mBackDisplayState = 1;
        this.mLastFrontDisplayState = 2;
        this.mLastBackDisplayState = 1;
        this.mPhoneFlag = 0;
        this.mDisplayFront = null;
        this.mDisplayBack = null;
        this.mVideoPhoneCallId = null;
        this.mVideoState = -1;
        this.mCallOldeState = -1;
        this.mCallNewState = -1;
        this.mVivoSensorOperationUtils = null;
        this.mPhoneStateOffHookTs = -1L;
        this.mSarCalibration = null;
        this.mPhysicalDisplayManager = null;
        this.mDisplayConfigListener = null;
        this.mDisplayContentListener = new VivoDisplayStateManager.DisplayContentListener() { // from class: com.vivo.services.proxcali.VivoProxCaliService.1
            public void onDisplayContentChanged(int displayId, boolean globalVisible, String module, boolean moduleVisible) {
                if (VivoProxCaliService.this.mDisplayHandler != null) {
                    Message msg = Message.obtain();
                    msg.what = 8192;
                    Bundle bundle = msg.getData();
                    bundle.putInt(VivoProxCaliService.KEY_INT_DISPLAY_ID, displayId);
                    bundle.putBoolean(VivoProxCaliService.KEY_BOOL_IS_GLOBAL_VISIBLE, globalVisible);
                    bundle.putString(VivoProxCaliService.KEY_STRING_MODULE, module);
                    bundle.putBoolean(VivoProxCaliService.KEY_BOOL_IS_MODULE_VISIBLE, moduleVisible);
                    VivoProxCaliService.this.mDisplayHandler.sendMessage(msg);
                }
            }

            public void onListenerRegistered(List<VivoDisplayModule> primaryDisplayContent, List<VivoDisplayModule> secondaryDisplayContent) {
            }
        };
        this.mVivoDisplayListener = new DisplayManager.DisplayListener() { // from class: com.vivo.services.proxcali.VivoProxCaliService.6
            @Override // android.hardware.display.DisplayManager.DisplayListener
            public void onDisplayAdded(int displayId) {
            }

            @Override // android.hardware.display.DisplayManager.DisplayListener
            public void onDisplayRemoved(int displayId) {
            }

            @Override // android.hardware.display.DisplayManager.DisplayListener
            public void onDisplayChanged(int displayId) {
                if (VivoProxCaliService.this.mDisplayHandler != null) {
                    Message msg = Message.obtain();
                    msg.what = VivoProxCaliService.MSG_DISPLAY_CHANGED;
                    msg.arg1 = displayId;
                    VivoProxCaliService.this.mDisplayHandler.sendMessage(msg);
                }
            }
        };
        this.mProximityFocusDisplayListener = new MultiDisplayManager.FocusDisplayListener() { // from class: com.vivo.services.proxcali.VivoProxCaliService.7
            public void onFocusDisplayChanged(int displayId) {
                if (SensorConfig.logOpened()) {
                    VLog.d(VivoProxCaliService.TAG, "onFocusDisplayChanged display=" + displayId);
                }
                VivoProxCaliService.this.mProximityDisplayId = displayId;
                VivoProxCaliService.this.mVivoSensorImpl.notifyScreenChange(VivoProxCaliService.this.mProximityDisplayId);
            }
        };
        this.mContext = context;
        this.mProxCaliThread = new HandlerThread("ProxCaliThread");
        this.mProxCaliThread.start();
        VLog.d(TAG, "call VivoProxCaliService constructor.");
        this.mStartHandler = new Handler(this.mProxCaliThread.getLooper());
        this.mStopHandler = new Handler(this.mProxCaliThread.getLooper());
        mVivoSensortThread = new HandlerThread("VivoSensorTestThread");
        if (mVivoSensortThread != null) {
            mVivoSensortThread.start();
            this.mVivoSensorTestHandler = new VivoSensorTestHandler(mVivoSensortThread.getLooper());
        }
        this.mDisplayHandlerThread = new HandlerThread("DisplayHandlerThread");
        if (this.mDisplayHandlerThread != null) {
            this.mDisplayHandlerThread.start();
            this.mDisplayHandler = new DisplayHandler(this.mDisplayHandlerThread.getLooper());
        }
        this.pm = (PowerManager) this.mContext.getSystemService("power");
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mProximitySensor = this.mSensorManager.getDefaultSensor(8);
        this.mVivoSensorImpl = VivoSensorImpl.getInstance(this.mContext);
        if (SensorConfig.isDoubleScreen()) {
            this.mProiximityDisplayManager = (MultiDisplayManager) this.mContext.getSystemService("multidisplay");
            if (this.mProiximityDisplayManager != null) {
                this.mProiximityDisplayManager.registerFocusDisplayListener(this.mProximityFocusDisplayListener);
                this.mProximityDisplayId = this.mProiximityDisplayManager.getFocusedDisplayId();
            }
            this.mVivoSensorImpl.notifyScreenChange(this.mProximityDisplayId);
        }
        this.mDisplayManager = (DisplayManager) this.mContext.getSystemService("display");
        if (this.mDisplayManager != null) {
            this.mDisplayManager.registerDisplayListener(this.mVivoDisplayListener, this.mStartHandler);
            this.mDisplayFront = this.mDisplayManager.getDisplay(0);
            this.mDisplayBack = this.mDisplayManager.getDisplay(4096);
            if (this.mDisplayBack != null) {
                this.mBackDisplayState = this.mDisplayBack.getState();
                this.mLastBackDisplayState = this.mBackDisplayState;
            }
            if (this.mDisplayFront != null) {
                this.mFrontDisplayState = this.mDisplayFront.getState();
                this.mLastFrontDisplayState = this.mFrontDisplayState;
            }
            this.mVivoSensorImpl.notifyDisplayState(this.mFrontDisplayState, this.mBackDisplayState);
        }
        if (SensorConfig.isUnderProx()) {
            this.mVivoDisplayStateManager = (VivoDisplayStateManager) this.mContext.getSystemService("vivo_display_state");
            this.mVivoDisplayStateManager.registerDisplayContentListener(this.mDisplayContentListener);
        }
        if (this.mProximitySensor != null) {
            this.mProximitySensor.getName();
        }
        this.mResetSensorHubCommand = 201;
        this.mLightSensor = this.mSensorManager.getDefaultSensor(5);
        this.mWakeLock = this.pm.newWakeLock(1, TAG);
        this.mSensorDump = new SensorDump(this.mContext);
        this.mProximitySensorListenerVST = new SensorEventListener() { // from class: com.vivo.services.proxcali.VivoProxCaliService.2
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) {
                VLog.d(VivoProxCaliService.TAG, "mProximitySensorListenerVST get ps data" + event.values[0]);
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
        this.mLightSensorListener = new SensorEventListener() { // from class: com.vivo.services.proxcali.VivoProxCaliService.3
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) {
                if (VivoProxCaliService.this.mLightCounts < 12) {
                    VivoProxCaliService.this.mLightCounts++;
                    float lightValue = (event.values[0] * 500.0f) / VivoProxCaliService.this.mLightThreshould;
                    VivoProxCaliService.this.mLightCaliValue += lightValue / 12.0f;
                }
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
        this.mStartCaliRunnable = new Runnable() { // from class: com.vivo.services.proxcali.VivoProxCaliService.4
            @Override // java.lang.Runnable
            public void run() {
                if (VivoProxCaliService.mPhoneState == 1 || VivoProxCaliService.mPhoneState == 2) {
                    VLog.d(VivoProxCaliService.TAG, "calling, not cali.");
                    return;
                }
                VLog.d(VivoProxCaliService.TAG, "Start calibration");
                if (VivoProxCaliService.mIsDriverProxTempCali) {
                    VivoProxCaliService.this.enabledrivercali(true);
                } else {
                    VivoProxCaliService.this.enableCalibrationUseVST(true);
                }
            }
        };
        this.mStopCaliRunnable = new Runnable() { // from class: com.vivo.services.proxcali.VivoProxCaliService.5
            @Override // java.lang.Runnable
            public void run() {
                VLog.d(VivoProxCaliService.TAG, "Stop calibration");
                if (VivoProxCaliService.mIsDriverProxTempCali) {
                    VivoProxCaliService.this.enabledrivercali(false);
                } else {
                    VivoProxCaliService.this.enableCalibrationUseVST(false);
                }
            }
        };
        this.mSarCalibration = new SarCalibration(this.mContext);
        this.mPhoneFilter.addAction(ACTION_PHONE_STATE_CHANGE);
        this.mPhoneFilter.addAction(ACTION_WECHAT_OPEN);
        this.mPhoneFilter.addAction(ACTION_WECHAT_QUIT);
        this.mContext.registerReceiver(this.mBootPsCaliReceiver, this.mScreenOnFilter, 2);
        this.mContext.registerReceiver(this.mBootPsCaliReceiver, this.mScreenOffFilter, 2);
        this.mContext.registerReceiver(this.mBootPsCaliReceiver, this.mPhoneFilter, 2);
        this.mContext.registerReceiver(this.mSensorBroadReceiver, this.mBootCompleteFilter, 2);
        this.mContext.registerReceiver(this.mSensorBroadReceiver, this.mBrightDayFilter, 2);
        this.mContext.registerReceiver(this.mSensorBroadReceiver, this.mLogSwtichFilter, 2);
        this.mVivoSensorTestHandler.post(new Runnable() { // from class: com.vivo.services.proxcali.VivoProxCaliService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$new$0();
            }
        });
        this.mVivoSensorOperationUtils = VivoSensorOperationUtils.getInstance();
        Message messageObtain = Message.obtain();
        messageObtain.what = 4096;
        this.mVivoSensorTestHandler.sendMessageDelayed(messageObtain, 4000L);
        this.mSmoothDimmingMonitor = new SmoothDimmingMonitor(context);
        TouchEventListener.getInstance(context);
        GameSdkInfoListener.getInstance(context);
        this.filterAppShake = new FilterAppShake(this.mContext);
        this.mDreGrayStateMonitor = DreGrayStateMonitor.getInstance();
        this.mSensorDataRotation = new SensorDataRotation(this.mContext, this.mDisplayHandler);
        this.mPhysicalDisplayManager = PhysicalDisplayManager.getInstance();
        this.mDisplayConfigListener = new DisplayConfigListener(this.mDisplayHandler.getLooper());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        this.mVivoSensorTest.vivoSensorTest(47, this.mTestResult, this.mTestArg, this.mTestArg.length);
        VLog.d(TAG, "get temp para " + this.mTestResult.dumpString());
    }

    public static HandlerThread getVivoSensorTestThread() {
        return mVivoSensortThread;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void runDisplayChanged(int displayId) {
        if (this.mDisplayFront != null) {
            this.mFrontDisplayState = this.mDisplayFront.getState();
        }
        if (this.mDisplayBack != null) {
            this.mBackDisplayState = this.mDisplayBack.getState();
        }
        if (this.mFrontDisplayState == this.mLastFrontDisplayState && this.mBackDisplayState == this.mLastBackDisplayState) {
            return;
        }
        this.mLastFrontDisplayState = this.mFrontDisplayState;
        this.mLastBackDisplayState = this.mBackDisplayState;
        VLog.d(TAG, "onDisplayChanged display = " + displayId + "; Frontstate = " + this.mFrontDisplayState);
        this.mVivoSensorImpl.notifyDisplayState(this.mFrontDisplayState, this.mBackDisplayState);
    }

    public void startCalibration(int type) {
        if (isUnderProx && !isDoubleScreen) {
            VLog.d(TAG, "underdisplay prox don't need to do calibration");
            return;
        }
        if (mIsCalibrationing) {
            VLog.d(TAG, "Being Calibrationing, return");
            return;
        }
        if (this.mProximitySensor == null) {
            VLog.d(TAG, "Proximity sensor is null,return");
            return;
        }
        if (isNormalProx && type != 2 && type != 0 && !mScreenOnProxTempCali) {
            VLog.d(TAG, "Mikoto Int cali, do not need to do temp cali except phone call or boot complete cali");
            return;
        }
        long now = System.currentTimeMillis();
        if (type == 2 && now - this.mDirectCallTime < VivoNetEvolve.RETRY_INTERVAL_UNIT) {
            VLog.d(TAG, "direct calling, not cali. now:" + now + " call:" + this.mDirectCallTime);
            return;
        }
        if (type == 2 && now - this.mPhoneStateOffHookTs < VivoBackupCommonUtil.RETRY_BIND_INTERVAL) {
            VLog.d(TAG, "short after idle, not cali. now:" + now + " call:" + this.mPhoneStateOffHookTs);
            return;
        }
        if (mPhoneState == 1 || mPhoneState == 2) {
            VLog.d(TAG, "calling, not cali.");
            return;
        }
        VLog.d(TAG, "Start Calibration...., type: " + type);
        mCaliStartBy = type;
        this.mStartHandler.removeCallbacks(this.mStartCaliRunnable);
        this.mStartHandler.postDelayed(this.mStartCaliRunnable, 400L);
        this.mStopHandler.removeCallbacks(this.mStopCaliRunnable);
        this.mStopHandler.postDelayed(this.mStopCaliRunnable, 10000L);
    }

    public void changeProximityParam(boolean change, int state) {
        if (mChangeProxParam) {
            SensorTestResult mTempRes = new SensorTestResult();
            int[] mTempTestArg = new int[3];
            mTempTestArg[0] = 9;
            if (change) {
                mTempTestArg[1] = 1;
            } else {
                mTempTestArg[1] = 0;
            }
            mTempTestArg[2] = state;
            if (this.mVivoSensorTest != null) {
                VLog.d(TAG, "proximity status = " + change + " ps_para: data[0]" + mTempTestArg[0] + " data[1]=" + mTempTestArg[1] + "data[2]=" + mTempTestArg[2]);
                this.mVivoSensorTest.vivoSensorTest(45, mTempRes, mTempTestArg, mTempTestArg.length);
            }
            VLog.d(TAG, "0ops change param in proxcaliservice");
        }
    }

    public void onDirectCall(long timestamp) {
        this.mDirectCallTime = timestamp;
    }

    public void setCrystalAnimStatus(boolean isCrystalAnim) {
        VLog.d(TAG, "set crystal animation : " + isCrystalAnim);
        this.mIsCrystalAnim = isCrystalAnim;
    }

    public void setVersion(int version) {
        this.filterAppShake.setVersion(version);
    }

    public void setNormalFilterValue(float filterValue) {
        this.filterAppShake.setNormalFilterValue(filterValue);
    }

    public void setAccFilterDuration(int filterDuration) {
        this.filterAppShake.setAccFilterDuration(filterDuration);
    }

    public void setAccWhiteList(List<String> list) {
        this.filterAppShake.setAccWhiteList(list);
    }

    public void setAccBlackMap(Map<String, String> map) {
        this.filterAppShake.setAccBlackMap(map);
    }

    public int getAccFilterDuration() {
        return this.filterAppShake.getAccFilterDuration();
    }

    public float getFilterCoef(String pkg) {
        return this.filterAppShake.getFilterCoef(pkg);
    }

    public boolean getIsNeedFilter(String pkg) {
        return this.filterAppShake.getIsNeedFilter(pkg);
    }

    public double get255ToNit(int br) {
        return SensorConfig.br255ToNit(br);
    }

    public int nit2Lcm(double br) {
        return SensorConfig.nit2Lcm(br);
    }

    public float lcm2Algo(int brightInt) {
        return SensorConfig.lcm2Algo(brightInt);
    }

    public double getMaxNit() {
        return SensorConfig.maxNit();
    }

    public float getNitToAlgo(double nit) {
        return SensorConfig.nit2Algo(nit);
    }

    public int getNitToRealLcm(double nit) {
        return SensorConfig.nit2RealLcm(nit);
    }

    public boolean getIsGravityNeedRotation() {
        return this.mSensorDataRotation.getIsGravityNeedRotation();
    }

    public void setDeviceStateCallback(IVivoProxCali.IDeviceStateCallback callback) {
        this.mSensorDataRotation.setDeviceStateCallback(callback);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getPhoneCallState() {
        TelephonyManager tm = (TelephonyManager) this.mContext.getSystemService("phone");
        if (tm != null) {
            VLog.d(TAG, "getCallState: " + tm.getCallState());
            return tm.getCallState();
        }
        VLog.e(TAG, "TelephonyManager is Null");
        return 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlerOnBootVivoSensorTestEvent() {
        startCalibration(0);
        if (this.mProximitySensor != null) {
            this.mProximitySensor.getName();
        }
        VLog.d(TAG, "startCalibration type 0 when bootcompleted...");
        String prop = SystemProperties.get(LcmProperty.VIVO_PRODUCT_MODEL_BBK, (String) null);
        int psCaliFlag = SystemProperties.getInt(PS_CALI_FLAG, 0);
        SensorTestResult mTempRes = new SensorTestResult();
        int[] mTempTestArg = new int[3];
        if (psCaliFlag == 1 && prop != null && prop.toLowerCase().startsWith("pd1913")) {
            int offsetFlag = SystemProperties.getInt(PS_CALI_OFFSET_FLAG, 0);
            if (offsetFlag == 1 || offsetFlag == 2) {
                mTempTestArg[0] = 24;
                mTempTestArg[1] = offsetFlag;
                mTempTestArg[2] = 0;
                if (this.mVivoSensorTest != null) {
                    this.mVivoSensorTest.vivoSensorTest(524, mTempRes, mTempTestArg, mTempTestArg.length);
                    VLog.d(TAG, "proximity cali_off_data: data[0]" + mTempTestArg[0] + " offsetFlag " + mTempTestArg[1]);
                    return;
                }
                return;
            }
            VLog.d(TAG, "proximity no need to send cali type to driver");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleCreateAccFile() {
        int[] mTempTestArg = {0, 0, 0};
        String caliOffsetDataStr = SystemProperties.get(PROP_ACC_CALI_DATA, "unknown");
        if (caliOffsetDataStr != null && !caliOffsetDataStr.equals("unknown")) {
            String[] strs = caliOffsetDataStr.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            if (strs.length == 3) {
                mTempTestArg[0] = Integer.parseInt(strs[0].trim());
                mTempTestArg[1] = Integer.parseInt(strs[1].trim());
                mTempTestArg[2] = Integer.parseInt(strs[2].trim());
            }
        }
        SensorTestResult result = new SensorTestResult();
        if (this.mVivoSensorTest != null) {
            if (SensorConfig.logOpened()) {
                VLog.d(TAG, "handle create acc file on boot, data_x: " + mTempTestArg[0] + ", data_y: " + mTempTestArg[1] + ", data_z: " + mTempTestArg[2]);
            }
            this.mVivoSensorTest.vivoSensorTest(EM_ACC_BIAS_FILE_CREATE, result, mTempTestArg, mTempTestArg.length);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlerVivoSensorTestOnScreenOnEvent() {
        if (this.mIsCrystalAnim || getPhoneCallState() != 0) {
            VLog.d(TAG, "use proximity lock or cystal animation in screen on,return");
            return;
        }
        int[] mTempTestArg = {0, 0, 0};
        SensorTestResult result = new SensorTestResult();
        if (this.mVivoSensorTest != null) {
            this.mVivoSensorTest.vivoSensorTest(513, result, mTempTestArg, mTempTestArg.length);
        }
        if (result.mSuccess == 1) {
            VLog.d(TAG, "startCalibration when screen on...");
            startCalibration(1);
        } else {
            VLog.d(TAG, "not configured ps tolerance,not do calibration when screen on...");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean notifyProxmitySwitchThres(int thresState) {
        if (this.mProximitySensor == null) {
            return false;
        }
        VivoSensorOperationResult operationRes = new VivoSensorOperationResult();
        int[] mOperationArgs = {200, thresState, 0};
        if (this.mVivoSensorOperationUtils != null) {
            try {
                this.mVivoSensorOperationUtils.executeCommand(mOperationArgs[0], operationRes, mOperationArgs, mOperationArgs.length);
            } catch (Exception e) {
                VLog.i(TAG, "Fail to notify the sensors");
            }
        }
        VLog.i(TAG, "notifyProxmitySwitchThres, thresState = " + thresState);
        return true;
    }

    private final class BootcompleteReceiverForPsCali extends BroadcastReceiver {
        private BootcompleteReceiverForPsCali() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            String action = intent.getAction();
            VLog.d(VivoProxCaliService.TAG, "receive action = " + action);
            if (action.equals("android.intent.action.SCREEN_ON")) {
                VivoProxCaliService.this.mVivoSensorTestHandler.removeMessages(4097);
                VivoProxCaliService.this.mVivoSensorTestHandler.sendEmptyMessage(4097);
                return;
            }
            if (action.equals("android.intent.action.SCREEN_OFF") || VivoProxCaliService.this.mIsCrystalAnim) {
                if (!VivoProxCaliService.mNeedStopCali) {
                    VLog.d(VivoProxCaliService.TAG, "Stop calibration coz screen off broadcast");
                    VivoProxCaliService.this.mStopHandler.removeCallbacks(VivoProxCaliService.this.mStopCaliRunnable);
                    VivoProxCaliService.this.mStopHandler.post(VivoProxCaliService.this.mStopCaliRunnable);
                    return;
                }
                return;
            }
            if (action.equals(VivoProxCaliService.ACTION_PHONE_STATE_CHANGE)) {
                VivoProxCaliService.this.mVivoSensorTestHandler.removeMessages(VivoProxCaliService.MSG_VIVONOTIFY_PHONESTATE);
                VivoProxCaliService.this.mVivoSensorTestHandler.sendEmptyMessage(VivoProxCaliService.MSG_VIVONOTIFY_PHONESTATE);
            } else if (action.equals(VivoProxCaliService.ACTION_WECHAT_OPEN) && !SensorConfig.isUnderProx()) {
                VivoProxCaliService.this.mVivoSensorTestHandler.removeMessages(VivoProxCaliService.MSG_VIVONOTIFY_WECHAT_OPEN);
                VivoProxCaliService.this.mVivoSensorTestHandler.sendEmptyMessage(VivoProxCaliService.MSG_VIVONOTIFY_WECHAT_OPEN);
            } else if (action.equals(VivoProxCaliService.ACTION_WECHAT_QUIT) && !SensorConfig.isUnderProx()) {
                VivoProxCaliService.this.mVivoSensorTestHandler.removeMessages(VivoProxCaliService.MSG_VIVONOTIFY_WECHAT_QUIT);
                VivoProxCaliService.this.mVivoSensorTestHandler.sendEmptyMessage(VivoProxCaliService.MSG_VIVONOTIFY_WECHAT_QUIT);
            }
        }
    }

    private final class SensorBroadReceiver extends BroadcastReceiver {
        private SensorBroadReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            String action = intent.getAction();
            VLog.d(VivoProxCaliService.TAG, "sensor receive action = " + action);
            if (action.equals("android.intent.action.BOOT_COMPLETED")) {
                if (VivoProxCaliService.mIsSupportCreateAccFile) {
                    VivoProxCaliService.this.mVivoSensorTestHandler.removeMessages(VivoProxCaliService.MSG_CREATE_ACC_FILE_ON_BOOT);
                    VivoProxCaliService.this.mVivoSensorTestHandler.sendEmptyMessage(VivoProxCaliService.MSG_CREATE_ACC_FILE_ON_BOOT);
                }
                if (action.equals("android.intent.action.BOOT_COMPLETED")) {
                    VivoProxCaliService.this.mVivoSensorTestHandler.removeMessages(VivoProxCaliService.MSG_BOOT_COMPLETE);
                    VivoProxCaliService.this.mVivoSensorTestHandler.sendEmptyMessageDelayed(VivoProxCaliService.MSG_BOOT_COMPLETE, 0L);
                    return;
                }
                return;
            }
            if (action.equals(VivoProxCaliService.ACTION_DAY_START_CLOCK_TIMER)) {
                VivoProxCaliService.this.camera_record();
            } else if (action.equals("android.vivo.bbklog.action.CHANGED")) {
                boolean status = "on".equals(intent.getStringExtra("adblog_status"));
                Common.notifyLogSwitch(status);
            }
        }
    }

    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        String enableDump = SystemProperties.get(PROP_SENSOR_DUMP_KEY, SENSOR_DUMP_DISABLED);
        if ("enabled".contentEquals(enableDump)) {
            if (this.mSensorDump != null) {
                this.mSensorDump.handleCommand(fd, pw, args);
                return;
            } else {
                pw.println("Error__NULL");
                return;
            }
        }
        pw.print("Permission Denial, android.permission.DUMP\r\n");
    }

    public void notifyEMState(boolean state) {
        try {
            VLog.d(TAG, "notifyEMState " + state);
            if (this.mVivoSensorImpl == null) {
                VLog.e(TAG, "mVivoSensorImpl is null.");
                return;
            }
            SensorTestResult tempRes = new SensorTestResult();
            int[] tempTestArg = new int[3];
            tempTestArg[0] = SENSOR_COMMAND_PROXIMITY_ENG_MODE;
            tempTestArg[1] = state ? 1 : 0;
            tempTestArg[2] = 0;
            this.mVivoSensorImpl.vivoSensorTest(530, tempRes, tempTestArg, 0L);
        } catch (Exception e) {
            VLog.e(TAG, "notifyEMState error ：" + e);
        }
    }

    private final class DisplayConfigListener extends DisplayEventReceiver {
        public DisplayConfigListener(Looper looper) {
            super(looper, 0, 3);
        }

        public void onModeChanged(long timestampNanos, long physicalDisplayId, int modeId, long renderPeriod) {
            PhysicalDisplay display;
            int fps = -1;
            int configBits = -1;
            if (VivoProxCaliService.this.mPhysicalDisplayManager == null) {
                return;
            }
            if (GlobalConfigs.IS_SUPPORTED && (display = VivoProxCaliService.this.mPhysicalDisplayManager.getPhysicalDisplay(physicalDisplayId)) != null && display.isMultiConfig()) {
                fps = display.getSupportedConfigs().get(modeId).fps;
                configBits = display.getSupportedConfigs().get(modeId).configBits;
            }
            SElog.d(VivoProxCaliService.TAG, "onModeChanged fps = " + fps + ", configBits = " + configBits);
            VivoProxCaliService.this.mVivoSensorImpl.notifyDisplayConfigChange(fps, configBits);
        }
    }
}
