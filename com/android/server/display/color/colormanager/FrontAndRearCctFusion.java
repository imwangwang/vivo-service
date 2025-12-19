package com.android.server.display.color.colormanager;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.camera2.CameraManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FrontAndRearCctFusion {
    private static final int FRONT_LUX_THRESHOLD = 50;
    private static final String KEY_VIVO_LOG_CTRL = "persist.sys.log.ctrl";
    private static final int MSG_REGISTER_TORCH = 1;
    private static final int MSG_TORCH_TURN_OFF = 2;
    private static final int REAR_LUX_THRESHOLD = 20;
    static final String TAG = "FrontAndRearCctFusion";
    private static final int VIVO_FRONT_CCT_SENSOR_TYPE = 66607;
    private static final int VIVO_REAR_LIGHT_SENSOR_TYPE = 66606;
    private final Context mContext;
    private Sensor mFrontCctSensor;
    private Sensor mFrontLightSensor;
    private IntentFilter mIntentFilter;
    private Sensor mRearLightSensor;
    private SensorManager mSensorManager;
    private TorchHandler mTorchHandler;
    protected static boolean DEBUG = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static boolean mIsCctFusion = false;
    private FrontAndRearCctFusionListener mFrontAndRearCctFusionListener = null;
    private float mFrontLux = -1.0f;
    private float mRearCct = -1.0f;
    private float mRearLux = -1.0f;
    private float mLastCct = -1.0f;
    private float mFrontCct = -1.0f;
    private boolean mIsFirstData = true;
    private boolean mLastIsLowLux = false;
    private boolean mTorchEnabled = false;
    private boolean mTorchUnavailable = false;
    private boolean mTorchCallbackRegisterd = false;
    private int mRatio = -1;
    private int mOrientation = -1;
    private final BroadcastReceiver mBroadcastReceiver = new CctFusionBroadcastReceiver();
    private SensorEventListener mSensorEventListener = new SensorEventListener() { // from class: com.android.server.display.color.colormanager.FrontAndRearCctFusion.1
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            float cct;
            switch (event.sensor.getType()) {
                case 5:
                    FrontAndRearCctFusion.this.mFrontLux = event.values[0];
                    break;
                case FrontAndRearCctFusion.VIVO_REAR_LIGHT_SENSOR_TYPE /* 66606 */:
                    FrontAndRearCctFusion.this.mRearLux = event.values[0];
                    FrontAndRearCctFusion.this.mRearCct = event.values[1];
                    FrontAndRearCctFusion.this.mRatio = (int) event.values[2];
                    break;
                case FrontAndRearCctFusion.VIVO_FRONT_CCT_SENSOR_TYPE /* 66607 */:
                    FrontAndRearCctFusion.this.mFrontCct = event.values[0];
                    float x = event.values[1];
                    float y = event.values[2];
                    float z = event.values[3];
                    if (FrontAndRearCctFusion.mIsCctFusion) {
                        if (FrontAndRearCctFusion.this.mTorchEnabled || FrontAndRearCctFusion.this.mTorchUnavailable || FrontAndRearCctFusion.this.mOrientation == 0 || FrontAndRearCctFusion.this.mRatio == 0) {
                            cct = FrontAndRearCctFusion.this.mFrontCct;
                        } else if (FrontAndRearCctFusion.this.mFrontLux > 50.0f) {
                            cct = FrontAndRearCctFusion.this.logic1();
                            FrontAndRearCctFusion.this.mLastIsLowLux = false;
                        } else if (FrontAndRearCctFusion.this.mFrontLux >= 45.0f && FrontAndRearCctFusion.this.mFrontLux <= 50.0f) {
                            if (FrontAndRearCctFusion.this.mIsFirstData || !FrontAndRearCctFusion.this.mLastIsLowLux) {
                                cct = FrontAndRearCctFusion.this.logic1();
                            } else {
                                cct = FrontAndRearCctFusion.this.logic2();
                            }
                        } else {
                            float cct2 = FrontAndRearCctFusion.this.logic2();
                            FrontAndRearCctFusion.this.mLastIsLowLux = true;
                            cct = cct2;
                        }
                        FrontAndRearCctFusion.this.mLastCct = cct;
                        if (FrontAndRearCctFusion.this.mIsFirstData) {
                            FrontAndRearCctFusion.this.mIsFirstData = false;
                        }
                        if (FrontAndRearCctFusion.this.mFrontAndRearCctFusionListener != null) {
                            FrontAndRearCctFusion.this.mFrontAndRearCctFusionListener.onCctChanged(cct, x, y, z);
                        }
                        if (FrontAndRearCctFusion.DEBUG) {
                            VSlog.d(FrontAndRearCctFusion.TAG, "cct = " + cct + " , mFrontCct = " + FrontAndRearCctFusion.this.mFrontCct + " , mRearCct = " + FrontAndRearCctFusion.this.mRearCct + " , mLastCct = " + FrontAndRearCctFusion.this.mLastCct + " , frontLux = " + FrontAndRearCctFusion.this.mFrontLux + " , mRearLux = " + FrontAndRearCctFusion.this.mRearLux + " , mTorchEnabled = " + FrontAndRearCctFusion.this.mTorchEnabled + " , mTorchUnavailable = " + FrontAndRearCctFusion.this.mTorchUnavailable + " , mOrientation = " + FrontAndRearCctFusion.this.mOrientation + " , mRatio = " + FrontAndRearCctFusion.this.mRatio + " , mIsFirstData = " + FrontAndRearCctFusion.this.mIsFirstData + " , mLastIsLowLux = " + FrontAndRearCctFusion.this.mLastIsLowLux);
                            break;
                        }
                    } else {
                        if (FrontAndRearCctFusion.this.mFrontAndRearCctFusionListener != null) {
                            FrontAndRearCctFusion.this.mFrontAndRearCctFusionListener.onCctChanged(FrontAndRearCctFusion.this.mFrontCct, x, y, z);
                        }
                        if (FrontAndRearCctFusion.DEBUG) {
                            VSlog.d(FrontAndRearCctFusion.TAG, "cct = " + FrontAndRearCctFusion.this.mFrontCct + " , x = " + x + " , y = " + y + " , z = " + z);
                            break;
                        }
                    }
                    break;
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };
    private CameraManager.TorchCallback mTorchCallback = new CameraManager.TorchCallback() { // from class: com.android.server.display.color.colormanager.FrontAndRearCctFusion.2
        @Override // android.hardware.camera2.CameraManager.TorchCallback
        public void onTorchModeChanged(String cameraId, boolean enabled) {
            if (String.valueOf(0).equals(cameraId)) {
                FrontAndRearCctFusion.this.mTorchHandler.removeMessages(2);
                if (enabled) {
                    FrontAndRearCctFusion.this.mTorchEnabled = enabled;
                } else if (!FrontAndRearCctFusion.this.mTorchEnabled) {
                    FrontAndRearCctFusion.this.mTorchEnabled = false;
                } else {
                    FrontAndRearCctFusion.this.mTorchHandler.sendEmptyMessageDelayed(2, VivoNetEvolve.RETRY_INTERVAL_UNIT);
                }
                if (!enabled) {
                    FrontAndRearCctFusion.this.mTorchUnavailable = false;
                }
            }
            VSlog.d(FrontAndRearCctFusion.TAG, "onTorchModeChanged " + cameraId + ", torchEnabled: " + enabled + " , mTorchUnavailable: " + FrontAndRearCctFusion.this.mTorchUnavailable);
        }

        @Override // android.hardware.camera2.CameraManager.TorchCallback
        public void onTorchModeUnavailable(String cameraId) {
            if (String.valueOf(0).equals(cameraId)) {
                FrontAndRearCctFusion.this.mTorchUnavailable = true;
            }
            VSlog.d(FrontAndRearCctFusion.TAG, "onTorchModeUnavailable " + cameraId + " , mTorchUnavailable: " + FrontAndRearCctFusion.this.mTorchUnavailable);
        }
    };

    public interface FrontAndRearCctFusionListener {
        void onCctChanged(float f, float f2, float f3, float f4);
    }

    public FrontAndRearCctFusion(Context context, SensorManager sensorManager, HandlerThread handlerThread) {
        this.mSensorManager = null;
        this.mFrontLightSensor = null;
        this.mFrontCctSensor = null;
        this.mRearLightSensor = null;
        this.mTorchHandler = null;
        this.mContext = context;
        this.mSensorManager = sensorManager;
        this.mFrontLightSensor = this.mSensorManager.getDefaultSensor(5);
        this.mFrontCctSensor = this.mSensorManager.getDefaultSensor(VIVO_FRONT_CCT_SENSOR_TYPE);
        this.mRearLightSensor = this.mSensorManager.getDefaultSensor(VIVO_REAR_LIGHT_SENSOR_TYPE);
        if (this.mRearLightSensor != null) {
            mIsCctFusion = true;
            if (handlerThread != null) {
                this.mTorchHandler = new TorchHandler(handlerThread.getLooper());
                this.mTorchHandler.sendEmptyMessageDelayed(1, 1000L);
            }
            registerBroadCast();
            VSlog.d(TAG, "mIsCctFusion = " + mIsCctFusion);
        }
    }

    public void registerFrontAndRearCctFusionListener(FrontAndRearCctFusionListener listener) {
        this.mFrontAndRearCctFusionListener = listener;
        enableSensors();
    }

    public void unregisterFrontAndRearCctFusionListener() {
        this.mFrontAndRearCctFusionListener = null;
        disableSensors();
    }

    public int getFrontLuxThreshold() {
        return 50;
    }

    public int getRearLuxThreshold() {
        return 20;
    }

    public boolean isCctFusion() {
        return mIsCctFusion;
    }

    private void enableSensors() {
        if (mIsCctFusion) {
            this.mIsFirstData = true;
            this.mSensorManager.registerListener(this.mSensorEventListener, this.mFrontLightSensor, 2);
            this.mSensorManager.registerListener(this.mSensorEventListener, this.mRearLightSensor, 2);
        }
        this.mSensorManager.registerListener(this.mSensorEventListener, this.mFrontCctSensor, 2);
    }

    private void disableSensors() {
        this.mSensorManager.unregisterListener(this.mSensorEventListener);
    }

    private class TorchHandler extends Handler {
        public TorchHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    FrontAndRearCctFusion.this.registerTorchCallback(true);
                    break;
                case 2:
                    FrontAndRearCctFusion.this.mTorchEnabled = false;
                    VSlog.d(FrontAndRearCctFusion.TAG, "handle torch off.");
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerTorchCallback(boolean enabled) {
        if (this.mTorchCallbackRegisterd != enabled) {
            this.mTorchCallbackRegisterd = enabled;
            CameraManager mCameraManager = (CameraManager) this.mContext.getSystemService("camera");
            try {
                if (enabled) {
                    mCameraManager.registerTorchCallback(this.mTorchCallback, this.mTorchHandler);
                } else {
                    mCameraManager.unregisterTorchCallback(this.mTorchCallback);
                }
            } catch (Exception e) {
            }
            VSlog.d(TAG, "registerTorchCallback " + enabled + " done.");
        }
    }

    private void registerBroadCast() {
        this.mIntentFilter = new IntentFilter();
        this.mIntentFilter.addAction("android.intent.action.CONFIGURATION_CHANGED");
        this.mContext.registerReceiver(this.mBroadcastReceiver, this.mIntentFilter, 2);
    }

    private final class CctFusionBroadcastReceiver extends BroadcastReceiver {
        private CctFusionBroadcastReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            String action = intent.getAction();
            if (action.equals("android.intent.action.CONFIGURATION_CHANGED")) {
                FrontAndRearCctFusion.this.oritationChanged();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void oritationChanged() {
        int orientation;
        if (this.mContext.getResources().getConfiguration().orientation == 2) {
            orientation = 0;
        } else {
            orientation = 1;
        }
        VSlog.d(TAG, "orientation = " + orientation);
        if (orientation != this.mOrientation) {
            this.mOrientation = orientation;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public float logic1() {
        if (this.mRearLux / this.mFrontLux >= 10.0f) {
            float cct = this.mRearCct;
            return cct;
        }
        float cct2 = this.mFrontCct;
        return cct2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public float logic2() {
        if (this.mRearLux > 20.0f) {
            float cct = this.mRearCct;
            return cct;
        }
        if (this.mIsFirstData) {
            float cct2 = this.mFrontCct;
            return cct2;
        }
        float cct3 = this.mLastCct;
        return cct3;
    }
}
