package com.android.server.policy.key;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.PowerManager;
import android.os.SystemClock;
import android.os.UserHandle;
import android.util.FtFeature;
import android.view.KeyEvent;
import com.android.server.policy.AVivoInterceptKeyCallback;
import com.vivo.common.utils.VLog;
import com.vivo.services.qos.QoSConstants;

/* loaded from: classes.dex */
public class VivoScreenClockKeyHandler extends AVivoInterceptKeyCallback {
    private static final int SENSOR_CHANGED_COUNT = 3;
    private static final String TAG = "VivoScreenClockKeyHandler";
    private Context mContext;
    private boolean mIsFeatureSupport;
    private SensorManager mSensorManager;
    private PowerManager.WakeLock mWakeLock;
    private boolean mIsSensorRegistered = false;
    private boolean mIsPhoneHeadStand = false;
    private volatile boolean mHasGdataRefresh = false;
    private volatile int mGDataCount = 0;
    private Runnable mStartNightPearlService = new Runnable() { // from class: com.android.server.policy.key.VivoScreenClockKeyHandler.1
        @Override // java.lang.Runnable
        public void run() {
            VivoScreenClockKeyHandler.this.startNightPearlService();
        }
    };
    private Runnable mStartServiceForClick = new Runnable() { // from class: com.android.server.policy.key.VivoScreenClockKeyHandler.2
        @Override // java.lang.Runnable
        public void run() {
            VivoScreenClockKeyHandler.this.startNightPearlServiceForClick();
        }
    };
    private Runnable mStartLastService = new Runnable() { // from class: com.android.server.policy.key.VivoScreenClockKeyHandler.3
        @Override // java.lang.Runnable
        public void run() {
            VivoScreenClockKeyHandler.this.startNightPearlLastService();
        }
    };
    private SensorEventListener mACCListener = new SensorEventListener() { // from class: com.android.server.policy.key.VivoScreenClockKeyHandler.4
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];
            if (VivoScreenClockKeyHandler.this.mGDataCount < 3) {
                VivoScreenClockKeyHandler.this.mGDataCount++;
            }
            if (!VivoScreenClockKeyHandler.this.mHasGdataRefresh && VivoScreenClockKeyHandler.this.mGDataCount == 3) {
                VLog.d(VivoScreenClockKeyHandler.TAG, "x:" + x + " y:" + y + "z:" + z);
                if (y < -6.0f) {
                    VivoScreenClockKeyHandler.this.mIsPhoneHeadStand = true;
                } else {
                    VivoScreenClockKeyHandler.this.mIsPhoneHeadStand = false;
                }
                VivoScreenClockKeyHandler.this.mHasGdataRefresh = true;
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
            VLog.d(VivoScreenClockKeyHandler.TAG, "accuracy changed " + accuracy);
        }
    };
    private Handler mHandler = new Handler();

    public VivoScreenClockKeyHandler(Context context) {
        this.mIsFeatureSupport = false;
        this.mContext = context;
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        PowerManager pm = (PowerManager) context.getSystemService("power");
        this.mWakeLock = pm.newWakeLock(1, TAG);
        this.mIsFeatureSupport = FtFeature.isFeatureSupport("vivo.software.nightpearl");
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public boolean onCheckForward(int keyCode, KeyEvent event) {
        return false;
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyDown(int keyCode, KeyEvent event) {
        switch (this.mState) {
            case 0:
                if (!this.mIsFeatureSupport) {
                    VLog.d(TAG, "feature not support");
                    break;
                } else {
                    this.mHasGdataRefresh = false;
                    this.mWakeLock.acquire();
                    registerAccSensor();
                    int waitCount = 0;
                    while (!this.mHasGdataRefresh && waitCount < 40) {
                        waitCount++;
                        SystemClock.sleep(5L);
                    }
                    this.mWakeLock.release();
                    unregisterAccSensor();
                    if (waitCount == 40) {
                        VLog.d(TAG, "wait sensor data timeout");
                    }
                    if (this.mIsPhoneHeadStand) {
                        VLog.d(TAG, "Phone is headstand, drop key");
                        break;
                    } else if (keyCode == 512) {
                        this.mHandler.post(this.mStartNightPearlService);
                        break;
                    } else if (keyCode == 519) {
                        this.mHandler.post(this.mStartServiceForClick);
                        break;
                    } else if (keyCode == 534) {
                        this.mHandler.post(this.mStartLastService);
                        break;
                    }
                }
                break;
        }
        return -1;
    }

    /* JADX WARN: Failed to find 'out' block for switch in B:3:0x0003. Please report as an issue. */
    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyUp(int keyCode, KeyEvent event) {
        switch (this.mState) {
        }
        return -1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startNightPearlService() {
        try {
            VLog.d(TAG, "startNightPearlService");
            Intent intent = new Intent();
            intent.setComponent(new ComponentName(QoSConstants.PKG_VIVO_NIGHT_PEARL, "com.vivo.nightpearl.NightPearlShowService"));
            intent.putExtra("msg", 5);
            this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            VLog.e(TAG, "start nightpearl service failed : " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startNightPearlServiceForClick() {
        try {
            VLog.d(TAG, "startNightPearlServiceForClick");
            Intent intent = new Intent();
            intent.setComponent(new ComponentName("com.vivo.daemonService", "com.vivo.services.nightpearl.NightPearlListenerService"));
            intent.putExtra("msg", 1);
            this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            VLog.e(TAG, "start nightpearl service failed : " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startNightPearlLastService() {
        try {
            VLog.i(TAG, "start NightPearlLastService");
            Intent intent = new Intent();
            intent.setComponent(new ComponentName("com.bbk.SuperPowerSave", "com.vivo.last.LastService"));
            intent.setAction("action_last_phone_gesture_succeed");
            this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            VLog.e(TAG, "start startNightPearlLastService service failed : " + e);
        }
    }

    private void registerAccSensor() {
        if (this.mSensorManager == null) {
            return;
        }
        Sensor accSensor = this.mSensorManager.getDefaultSensor(1);
        if (accSensor == null) {
            VLog.d(TAG, "no accelerometer sensor");
            return;
        }
        this.mIsSensorRegistered = true;
        this.mGDataCount = 0;
        VLog.d(TAG, "register sensor");
        this.mSensorManager.registerListener(this.mACCListener, accSensor, 5000);
    }

    private void unregisterAccSensor() {
        if (this.mSensorManager == null || !this.mIsSensorRegistered) {
            VLog.d(TAG, "no sensor registered");
        } else {
            this.mSensorManager.unregisterListener(this.mACCListener);
            this.mIsSensorRegistered = false;
        }
    }
}
