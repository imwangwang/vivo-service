package com.vivo.services.proxcali;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.hardware.input.InputManager;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import com.vivo.common.utils.VLog;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.sensor.implement.VivoSensorImpl;
import com.vivo.sensor.sensoroperate.SensorTestResult;
import com.vivo.sensor.sensoroperate.VivoSensorTest;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import java.util.Arrays;

/* loaded from: classes.dex */
public class SarCalibration {
    private static final int BOOT_COMPLETED_CALI = 1;
    private static final int FOLD_STATE_CHANGE_CALI = 5;
    private static final int MSG_FOLD_SCREEN_STATE_CHANGE_EVENT = 2;
    private static final int MSG_SAR_COMPENSATION_CALI = 1;
    private static final int POWER_CONNECTED_CALI = 2;
    private static final int POWER_DISCONNECTED_CALI = 3;
    private static final int SAR_A_COMPENSATION_CALL = 1030;
    private static final int SAR_A_RAW_DATA = 1024;
    private static final int SAR_A_TYPE = 1;
    private static final int SAR_B_COMPENSATION_CALL = 1039;
    private static final int SAR_B_RAW_DATA = 1033;
    private static final int SAR_B_TYPE = 2;
    private static final int SAR_CALI = 1;
    private static final int SAR_LOCK_NEAR = 2;
    private static final String TAG = "ProxCaliService";
    private static final int USER_PRESENT_CALI = 4;
    private Context mContext;
    private InputManager mInputManager;
    private Sensor mSarSensor_A;
    private Sensor mSarSensor_B;
    private SensorManager mSensorManager;
    private VivoSensorImpl mVivoSensorImpl;
    private VivoSensorTestHandler mVivoSensorTestHandler;
    private final BroadcastReceiver mSarSensorCaliReceiver = new SarSensorCaliReceiver();
    private IntentFilter mIntentFilter = null;
    private VivoSensorTest mVivoSensorTest = VivoSensorTest.getInstance();
    private int mPowerConnectDelay = 300;
    private int mPowerDisConnDelay = 300;
    private int mUserUnlockDelay = 300;
    private boolean mCaliSaronUserUnlock = false;
    public InputManager.OnLidModeChangedListener mLidModeChangedListener = new InputManager.OnLidModeChangedListener() { // from class: com.vivo.services.proxcali.SarCalibration.1
        public void onLidSwitchChanged(long whenNanos, boolean lidOpen) {
            VLog.d(SarCalibration.TAG, "lid switch open:" + lidOpen + ", time: " + whenNanos);
            SarCalibration.this.mVivoSensorTestHandler.removeMessages(2);
            Message msg = Message.obtain();
            msg.what = 2;
            msg.arg1 = 2;
            SarCalibration.this.mVivoSensorTestHandler.sendMessage(msg);
            Message msg1 = Message.obtain();
            msg1.what = 2;
            msg1.arg1 = 1;
            SarCalibration.this.mVivoSensorTestHandler.sendMessageDelayed(msg1, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        }
    };

    public SarCalibration(Context context) {
        this.mSensorManager = null;
        this.mVivoSensorTestHandler = null;
        this.mContext = null;
        this.mInputManager = null;
        this.mVivoSensorImpl = null;
        this.mSarSensor_A = null;
        this.mSarSensor_B = null;
        this.mContext = context;
        this.mVivoSensorTestHandler = new VivoSensorTestHandler(VivoProxCaliService.getVivoSensorTestThread().getLooper());
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mSarSensor_A = this.mSensorManager.getDefaultSensor(66559, true);
        this.mSarSensor_B = this.mSensorManager.getDefaultSensor(66560, true);
        this.mVivoSensorImpl = VivoSensorImpl.getInstance(this.mContext);
        initFeature();
        registerBroadCast();
        if ("foldable".equals(FtDeviceInfo.getDeviceType()) || "flip".equals(FtDeviceInfo.getDeviceType())) {
            this.mInputManager = (InputManager) this.mContext.getSystemService("input");
            if (this.mInputManager != null) {
                this.mInputManager.registerLidModeChangedListener(this.mLidModeChangedListener, this.mVivoSensorTestHandler);
            }
        }
    }

    private void initFeature() {
        try {
            this.mPowerConnectDelay = Integer.parseInt(FtFeature.getFeatureAttribute("vivo.hardware.sensorconfig", "powerConnectDelay", "300"));
            this.mPowerDisConnDelay = Integer.parseInt(FtFeature.getFeatureAttribute("vivo.hardware.sensorconfig", "powerDisConnDelay", "300"));
            this.mUserUnlockDelay = Integer.parseInt(FtFeature.getFeatureAttribute("vivo.hardware.sensorconfig", "UserUnlockDelay", "300"));
            this.mCaliSaronUserUnlock = "1".equals(FtFeature.getFeatureAttribute("vivo.hardware.sensorconfig", "CaliSaronUserUnlock", "0"));
        } catch (Exception e) {
            VLog.e(TAG, "initFeature error: " + e);
        }
    }

    private void registerBroadCast() {
        this.mIntentFilter = new IntentFilter();
        this.mIntentFilter.addAction("android.intent.action.ACTION_POWER_CONNECTED");
        this.mIntentFilter.addAction("android.intent.action.ACTION_POWER_DISCONNECTED");
        this.mIntentFilter.addAction("android.intent.action.BOOT_COMPLETED");
        if (this.mCaliSaronUserUnlock) {
            this.mIntentFilter.addAction("android.intent.action.USER_PRESENT");
        }
        this.mContext.registerReceiver(this.mSarSensorCaliReceiver, this.mIntentFilter, 2);
    }

    private final class SarSensorCaliReceiver extends BroadcastReceiver {
        private SarSensorCaliReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action;
            if (intent == null || (action = intent.getAction()) == null) {
                return;
            }
            VLog.d(SarCalibration.TAG, "sar sensor receive action = " + action);
            if (action.equals("android.intent.action.ACTION_POWER_CONNECTED") || action.equals("android.intent.action.ACTION_POWER_DISCONNECTED") || action.equals("android.intent.action.USER_PRESENT") || action.equals("android.intent.action.BOOT_COMPLETED")) {
                SarCalibration.this.sendSarCompensationCali(action);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendSarCompensationCali(String action) {
        int delaytime = 0;
        if (action.equals("android.intent.action.ACTION_POWER_CONNECTED")) {
            delaytime = this.mPowerConnectDelay;
        } else if (action.equals("android.intent.action.ACTION_POWER_DISCONNECTED")) {
            delaytime = this.mPowerDisConnDelay;
        } else if (action.equals("android.intent.action.USER_PRESENT")) {
            delaytime = this.mUserUnlockDelay;
        }
        if (this.mSarSensor_A != null || this.mSarSensor_B != null) {
            this.mVivoSensorTestHandler.removeMessages(1);
            Message msg = this.mVivoSensorTestHandler.obtainMessage(1);
            msg.obj = action;
            this.mVivoSensorTestHandler.sendMessageDelayed(msg, delaytime);
        }
    }

    class VivoSensorTestHandler extends Handler {
        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    SarCalibration.this.handleSarCaliType(msg);
                    break;
                case 2:
                    int[] testArg = {msg.arg1, 0, 0};
                    SarCalibration.this.handleSarCaliAndOffset(5, testArg);
                    break;
            }
        }

        VivoSensorTestHandler(Looper looper) {
            super(looper);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSarCaliType(Message msg) {
        String action = (String) msg.obj;
        int caliType = 1;
        if (action.equals("android.intent.action.BOOT_COMPLETED")) {
            caliType = 1;
        } else if (action.equals("android.intent.action.ACTION_POWER_CONNECTED")) {
            caliType = 2;
        } else if (action.equals("android.intent.action.ACTION_POWER_DISCONNECTED")) {
            caliType = 3;
        } else if (action.equals("android.intent.action.USER_PRESENT")) {
            caliType = 4;
        }
        int[] testArg = {0, 0, 0};
        handleSarCaliAndOffset(caliType, testArg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSarCaliAndOffset(int caliType, int[] testArg) {
        if (this.mSarSensor_A != null) {
            handleSarCompensationCali(1, testArg);
            getSarOffset(1, caliType);
        }
        if (this.mSarSensor_B != null) {
            handleSarCompensationCali(2, testArg);
            getSarOffset(2, caliType);
        }
    }

    private void handleSarCompensationCali(int sartype, int[] testArg) {
        SensorTestResult result = new SensorTestResult();
        if (this.mVivoSensorTest != null) {
            if (SensorConfig.logOpened()) {
                VLog.d(TAG, "handleSarCompensationCali start type: " + sartype + " testArg: " + Arrays.toString(testArg));
            }
            if (sartype == 1) {
                this.mVivoSensorTest.vivoSensorTest(SAR_A_COMPENSATION_CALL, result, testArg, testArg.length);
            } else if (sartype == 2) {
                this.mVivoSensorTest.vivoSensorTest(SAR_B_COMPENSATION_CALL, result, testArg, testArg.length);
            }
        }
    }

    private void getSarOffset(int sartype, int caliType) {
        int offsetCs0Val;
        int offsetCs1Val;
        int offsetCs2Val;
        SensorTestResult result = new SensorTestResult();
        int[] arg = {1};
        float[] testVal = new float[3];
        float[] defBase = new float[3];
        float[] minBase = new float[3];
        float[] maxBase = new float[3];
        if (sartype == 1) {
            this.mVivoSensorTest.vivoSensorTest(1024, result, arg, 1);
        } else if (sartype == 2) {
            this.mVivoSensorTest.vivoSensorTest(SAR_B_RAW_DATA, result, arg, 1);
        }
        int ret = result.getAllTestResult(testVal, defBase, minBase, maxBase);
        if (ret != 1) {
            offsetCs0Val = 0;
            offsetCs1Val = 0;
            offsetCs2Val = 0;
        } else {
            int offsetCs0Val2 = (int) testVal[0];
            int offsetCs1Val2 = (int) testVal[1];
            int offsetCs2Val2 = (int) testVal[2];
            offsetCs0Val = offsetCs0Val2;
            offsetCs1Val = offsetCs1Val2;
            offsetCs2Val = offsetCs2Val2;
        }
        this.mVivoSensorImpl.notifySarCaliOffset(sartype, caliType, offsetCs0Val, offsetCs1Val, offsetCs2Val);
    }
}
