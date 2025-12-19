package com.vivo.services.sarpower;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.input.InputManager;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.FtDeviceInfo;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.sarpower.VivoSarPowerStateController;
import com.vivo.services.backup.util.VivoBackupCommonUtil;

/* loaded from: classes.dex */
public class VivoHallStateController {
    private static final int FOLDSTATUS_FOLD = 2;
    private static final int FOLDSTATUS_FOR_SAR = 66591;
    private static final int FOLDSTATUS_UNFOLD = 1;
    private static final int FORCE_SAR_NEAR_TS = 5000;
    private static final int LIDHALL = 15;
    private static final int MSG_FORCE_SAR_NEAR_BY_LID_CLOSE = 1;
    private static final int MSG_REMOVE_FORCE_SAR_NEAR_BY_LID_CLOSE = 2;
    private static final int MSG_SAR_POWER_CHANGE = 0;
    private static final int MSG_UPDATE_DSI = 3;
    private static final int SAR_A = 4;
    private static final int SAR_A_CS0 = 5;
    private static final int SAR_A_CS1 = 6;
    private static final int SAR_A_CS2 = 7;
    private static final int SAR_B = 8;
    private static final int SAR_B_CS0 = 9;
    private static final int SAR_B_CS1 = 10;
    private static final int SAR_B_CS2 = 11;
    private static final String TAG = "SarPowerStateService";
    private static Context mContext;
    private static boolean mForceSarNearByLid = false;
    private HallStateHandler mHallStateHandler;
    private InputManager mInputManager;
    private Sensor mSarSensor_A;
    private Sensor mSarSensor_B;
    private SensorManager mSensorManager;
    private VivoSarPowerStateController mVivoSarPowerStateController;
    private Sensor mFoldStatusSensor = null;
    public InputManager.OnLidModeChangedListener mLidModeChangedListener = new InputManager.OnLidModeChangedListener() { // from class: com.vivo.services.sarpower.VivoHallStateController.1
        public void onLidSwitchChanged(long j, boolean z) {
            SElog.d(VivoHallStateController.TAG, "lid switch open:" + z + ", time: " + j);
            if (VivoHallStateController.this.mVivoSarPowerStateController != null) {
                VivoHallStateController.this.mVivoSarPowerStateController.notifyStateChange(!z ? 1 : 0, 15);
                if (!z) {
                    VivoHallStateController.this.mHallStateHandler.removeMessages(1);
                    VivoHallStateController.this.mHallStateHandler.sendEmptyMessage(1);
                    VivoHallStateController.this.registerFoldStatusForSarSensor();
                } else {
                    VivoHallStateController.this.mHallStateHandler.sendEmptyMessage(2);
                    SElog.d(VivoHallStateController.TAG, "unregister FOLDSTATUS_FOR_SAR sensor");
                    VivoHallStateController.this.mSensorManager.unregisterListener(VivoHallStateController.this.mFoldStatusListener);
                }
                VivoHallStateController.this.mHallStateHandler.sendEmptyMessage(3);
            }
        }
    };
    private SensorEventListener mFoldStatusListener = new SensorEventListener() { // from class: com.vivo.services.sarpower.VivoHallStateController.2
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            int currentFoldStatus = (int) event.values[0];
            SElog.d(VivoHallStateController.TAG, "currentFoldStatus = " + currentFoldStatus);
            if ((currentFoldStatus == 1 || currentFoldStatus == 2) && VivoHallStateController.this.mVivoSarPowerStateController != null && currentFoldStatus == 1) {
                VivoHallStateController.this.mVivoSarPowerStateController.notifyStateChange(0, 15);
                VivoHallStateController.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                VivoHallStateController.this.mSensorManager.unregisterListener(VivoHallStateController.this.mFoldStatusListener);
                SElog.d(VivoHallStateController.TAG, "unregister FOLDSTATUS_FOR_SAR sensor");
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };

    public VivoHallStateController(Context context, VivoSarPowerStateController vivoSarPowerStateController, Looper looper) {
        this.mVivoSarPowerStateController = null;
        this.mInputManager = null;
        this.mHallStateHandler = null;
        this.mSarSensor_A = null;
        this.mSarSensor_B = null;
        mContext = context;
        this.mVivoSarPowerStateController = vivoSarPowerStateController;
        this.mHallStateHandler = new HallStateHandler(looper);
        this.mSensorManager = (SensorManager) mContext.getSystemService("sensor");
        this.mSarSensor_A = this.mSensorManager.getDefaultSensor(66559, true);
        this.mSarSensor_B = this.mSensorManager.getDefaultSensor(66560, true);
        if ("foldable".equals(FtDeviceInfo.getDeviceType()) || "flip".equals(FtDeviceInfo.getDeviceType())) {
            this.mInputManager = (InputManager) mContext.getSystemService("input");
            if (this.mInputManager != null) {
                this.mInputManager.registerLidModeChangedListener(this.mLidModeChangedListener, this.mHallStateHandler);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerFoldStatusForSarSensor() {
        this.mFoldStatusSensor = this.mSensorManager.getDefaultSensor(FOLDSTATUS_FOR_SAR, true);
        if (this.mFoldStatusSensor != null) {
            SElog.d(TAG, "register FOLDSTATUS_FOR_SAR sensor success");
            this.mSensorManager.registerListener(this.mFoldStatusListener, this.mFoldStatusSensor, 0);
        } else {
            SElog.d(TAG, "register FOLDSTATUS_FOR_SAR sensor failed");
        }
    }

    private class HallStateHandler extends Handler {
        public HallStateHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    VivoHallStateController.this.forceSarNearByLidClose();
                    break;
                case 2:
                    VivoHallStateController.mForceSarNearByLid = false;
                    SElog.d(VivoHallStateController.TAG, "remove forceSarNearByLidClose mForceSarNearByLid = " + VivoHallStateController.mForceSarNearByLid);
                    break;
                case 3:
                    VivoHallStateController.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void forceSarNearByLidClose() {
        mForceSarNearByLid = true;
        SElog.d(TAG, "forceSarNearByLidClose mForceSarNearByLid = " + mForceSarNearByLid);
        float[] forceSarValues = {0.0f, 0.0f, 0.0f, 0.0f};
        notifySarStateChange(66559, forceSarValues);
        notifySarStateChange(66560, forceSarValues);
        this.mHallStateHandler.removeMessages(2);
        this.mHallStateHandler.sendEmptyMessageDelayed(2, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
    }

    private void notifySarStateChange(int sarType, float[] values) {
        if (this.mSarSensor_A != null && sarType == 66559) {
            this.mVivoSarPowerStateController.notifyStateChange((int) values[0], 4);
            this.mVivoSarPowerStateController.notifyStateChange((int) values[1], 5);
            this.mVivoSarPowerStateController.notifyStateChange((int) values[2], 6);
            this.mVivoSarPowerStateController.notifyStateChange((int) values[3], 7);
            return;
        }
        if (this.mSarSensor_B != null && sarType == 66560) {
            this.mVivoSarPowerStateController.notifyStateChange((int) values[0], 8);
            this.mVivoSarPowerStateController.notifyStateChange((int) values[1], 9);
            this.mVivoSarPowerStateController.notifyStateChange((int) values[2], 10);
            this.mVivoSarPowerStateController.notifyStateChange((int) values[3], 11);
        }
    }

    public static boolean isForceSarNearByLid() {
        return mForceSarNearByLid;
    }

    public static void cancelForceSarNear() {
        mForceSarNearByLid = false;
    }
}
