package com.android.server.display.common.utils;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import com.android.server.display.common.callback.IAccelerometerSensorCallback;
import com.android.server.display.common.callback.ILightSensorCallback;
import com.android.server.display.common.callback.IProximitySensorCallback;
import com.vivo.sensor.implement.SensorConfig;
import java.lang.reflect.Field;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class LcmSensorManager {
    private static final int SENSOR_TYPE_LCM_ESDCHECK = 66567;
    static final String TAG = "LcmSensorManager";
    private static final float TYPICAL_ACCELEROMETER_THRESHOLD = -5.0f;
    private static final float TYPICAL_PROXIMITY_THRESHOLD = 5.0f;
    private float mAccelerometerThreshold;
    private final Context mContext;
    private int mInitResult;
    private float mProximityThreshold;
    private static volatile LcmSensorManager mLcmSensorManager = null;
    private static final ArrayList<ILightSensorCallback> mLightSensorListeners = new ArrayList<>();
    private static final ArrayList<IProximitySensorCallback> mProximityListeners = new ArrayList<>();
    private static final ArrayList<IAccelerometerSensorCallback> mAccelerometerListeners = new ArrayList<>();
    private final boolean DEBUG = true;
    private SensorManager mSensorManager = null;
    SensorType mCurSensorType = SensorType.AMBLIENT_SENSOR;
    private Sensor mLightSensor = null;
    private Sensor mProximitySensor = null;
    private Sensor mAccelerometerSensor = null;
    private boolean mEnableLightSensor = false;
    private boolean mEnableProximity = false;
    private boolean mEnableAccelerometer = false;
    private boolean mIsLimitAcc = false;
    private SensorEvent mLastLightSensorEvent = null;
    private SensorEventListener mLightSensorEventListener = new SensorEventListener() { // from class: com.android.server.display.common.utils.LcmSensorManager.1
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            synchronized (LcmSensorManager.mLightSensorListeners) {
                LcmSensorManager.this.mLastLightSensorEvent = event;
                for (int i = LcmSensorManager.mLightSensorListeners.size() - 1; i >= 0; i--) {
                    ILightSensorCallback listener = (ILightSensorCallback) LcmSensorManager.mLightSensorListeners.get(i);
                    listener.onLightSensorChanged(event);
                }
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };
    private SensorEventListener mProximityListener = new SensorEventListener() { // from class: com.android.server.display.common.utils.LcmSensorManager.2
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            synchronized (LcmSensorManager.mProximityListeners) {
                for (int i = LcmSensorManager.mProximityListeners.size() - 1; i >= 0; i--) {
                    IProximitySensorCallback listener = (IProximitySensorCallback) LcmSensorManager.mProximityListeners.get(i);
                    listener.onProximitySensorChanged(event);
                }
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };
    private SensorEventListener mAccelerometerListener = new SensorEventListener() { // from class: com.android.server.display.common.utils.LcmSensorManager.3
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            synchronized (LcmSensorManager.mAccelerometerListeners) {
                for (int i = LcmSensorManager.mAccelerometerListeners.size() - 1; i >= 0; i--) {
                    IAccelerometerSensorCallback listener = (IAccelerometerSensorCallback) LcmSensorManager.mAccelerometerListeners.get(i);
                    listener.onAccelerometerSensorChanged(event);
                }
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };

    public enum SensorType {
        TYPE_LIGHT_SENSOR("TYPE_LIGHT_TYPE", 0),
        AMBLIENT_SENSOR("AMBLIENT_TYPE", 1);

        private int index;
        private String name;

        SensorType(String name, int index) {
            this.name = name;
            this.index = index;
        }

        @Override // java.lang.Enum
        public String toString() {
            return this.index + "_" + this.name;
        }
    }

    private LcmSensorManager(Context context) {
        this.mInitResult = 0;
        this.mContext = context;
        this.mInitResult = initSensors();
        if (this.mInitResult != 0) {
            VSlog.e(TAG, "LcmSensorManager init failed");
        }
    }

    public static LcmSensorManager getInstance(Context context) {
        if (mLcmSensorManager == null) {
            synchronized (LcmSensorManager.class) {
                if (mLcmSensorManager == null) {
                    mLcmSensorManager = new LcmSensorManager(context);
                }
            }
        }
        return mLcmSensorManager;
    }

    private int initSensors() {
        if (this.mContext == null) {
            return -1;
        }
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        if (this.mSensorManager == null) {
            VSlog.e(TAG, "mSensorManager is null");
            return -2;
        }
        this.mLightSensor = getLightSensor();
        if (this.mLightSensor == null) {
            VSlog.e(TAG, "light sensor not support");
            return -2;
        }
        this.mProximitySensor = this.mSensorManager.getDefaultSensor(8);
        if (this.mProximitySensor != null) {
            this.mProximityThreshold = Math.min(this.mProximitySensor.getMaximumRange(), TYPICAL_PROXIMITY_THRESHOLD);
            VSlog.d(TAG, "mProximityThreshold = " + this.mProximityThreshold);
        } else {
            VSlog.e(TAG, "mProximitySensor is null");
        }
        this.mAccelerometerSensor = this.mSensorManager.getDefaultSensor(SENSOR_TYPE_LCM_ESDCHECK);
        if (this.mAccelerometerSensor != null) {
            this.mIsLimitAcc = true;
        } else {
            this.mIsLimitAcc = false;
            this.mAccelerometerSensor = this.mSensorManager.getDefaultSensor(1);
        }
        if (this.mAccelerometerSensor == null) {
            VSlog.e(TAG, "mAccelerometerSensor is null");
            return -2;
        }
        this.mAccelerometerThreshold = TYPICAL_ACCELEROMETER_THRESHOLD;
        VSlog.d(TAG, "mIsLimitAcc=" + this.mIsLimitAcc + " mAccelerometerThreshold = " + this.mAccelerometerThreshold);
        return 0;
    }

    public void registerLightSensorListener(ILightSensorCallback listener) {
        registerLightSensorListener(listener, false);
    }

    public void registerLightSensorListener(ILightSensorCallback listener, boolean needLastLightEvent) {
        synchronized (mLightSensorListeners) {
            if (!mLightSensorListeners.contains(listener)) {
                mLightSensorListeners.add(listener);
                VSlog.d(TAG, "registerLightSensorListener:  " + listener);
            }
            if (mLightSensorListeners.size() > 0) {
                enableLightSensor();
            }
            if (needLastLightEvent && this.mLastLightSensorEvent != null) {
                listener.onLightSensorChanged(this.mLastLightSensorEvent);
            }
        }
    }

    public void unregisterLightSensorListener(ILightSensorCallback listener) {
        synchronized (mLightSensorListeners) {
            if (mLightSensorListeners.contains(listener)) {
                mLightSensorListeners.remove(listener);
                VSlog.d(TAG, "unregisterLightSensorListener:  " + listener);
            }
            if (mLightSensorListeners.size() == 0) {
                disableLightSensor();
            }
        }
    }

    private void enableLightSensor() {
        if (!this.mEnableLightSensor) {
            if (this.mSensorManager != null) {
                this.mSensorManager.registerListener(this.mLightSensorEventListener, this.mLightSensor, 2);
            }
            this.mEnableLightSensor = true;
        }
    }

    private void disableLightSensor() {
        if (this.mEnableLightSensor) {
            if (this.mSensorManager != null) {
                this.mSensorManager.unregisterListener(this.mLightSensorEventListener);
            }
            this.mEnableLightSensor = false;
            this.mLastLightSensorEvent = null;
        }
    }

    private Sensor getLightSensor() {
        switch (this.mCurSensorType.ordinal()) {
            case 1:
                return getAmbientSensor();
            default:
                return this.mSensorManager.getDefaultSensor(5);
        }
    }

    public Sensor getAmbientSensor() {
        if (this.mSensorManager == null) {
            VSlog.e(TAG, "getAmbientSensor mSensorManager is null");
            return null;
        }
        Sensor target = this.mSensorManager.getDefaultSensor(getAmbientLightSceneType(), true);
        return target;
    }

    public Sensor getTypeLightSensor() {
        if (this.mSensorManager == null) {
            VSlog.e(TAG, "getTypeLightSensor mSensorManager is null");
            return null;
        }
        Sensor target = this.mSensorManager.getDefaultSensor(5);
        return target;
    }

    public boolean isAmbientSensor() {
        return this.mCurSensorType == SensorType.AMBLIENT_SENSOR;
    }

    private int getAmbientLightSceneType() throws IllegalAccessException, NoSuchFieldException, ClassNotFoundException, IllegalArgumentException {
        VSlog.d(TAG, "Start get new SENSOR_TYPE_AMBIENT_LIGHT_SCENE");
        try {
            Class<?> sensorClass = Class.forName("android.hardware.Sensor");
            Field field = sensorClass.getDeclaredField("SENSOR_TYPE_AMBIENT_LIGHT_SCENE");
            int sensor_type = field.getInt(sensorClass);
            VSlog.d(TAG, "getAmbientLightSceneType sensor_type=" + sensor_type);
            return sensor_type;
        } catch (Exception e) {
            VSlog.d(TAG, "getAmbientLightSceneType get default sensor_type = 66544");
            VivoLcmUtils.printStackTrace(e);
            return 66544;
        }
    }

    public boolean isSupportProximitySensor() {
        if (this.mProximitySensor != null) {
            return true;
        }
        return false;
    }

    public void registerProximityListener(IProximitySensorCallback listener) {
        synchronized (mProximityListeners) {
            if (this.mProximitySensor == null) {
                VSlog.d(TAG, "registerProximityListener: mProximitySensor is null");
                return;
            }
            if (!mProximityListeners.contains(listener)) {
                mProximityListeners.add(listener);
                VSlog.d(TAG, "registerProximityListener:  " + listener);
            }
            if (mProximityListeners.size() > 0) {
                enableProximitySensor();
            }
        }
    }

    public void unregisterProximityListener(IProximitySensorCallback listener) {
        synchronized (mProximityListeners) {
            if (this.mProximitySensor == null) {
                VSlog.d(TAG, "unregisterProximityListener: mProximitySensor is null");
                return;
            }
            if (mProximityListeners.contains(listener)) {
                mProximityListeners.remove(listener);
                VSlog.d(TAG, "unregisterProximityListener:  " + listener);
            }
            if (mProximityListeners.size() == 0) {
                disableProximitySensor();
            }
        }
    }

    private void enableProximitySensor() {
        if (!this.mEnableProximity) {
            if (this.mSensorManager != null) {
                this.mSensorManager.registerListener(this.mProximityListener, this.mProximitySensor, 1000000);
            }
            this.mEnableProximity = true;
        }
    }

    private void disableProximitySensor() {
        if (this.mEnableProximity) {
            if (this.mSensorManager != null) {
                this.mSensorManager.unregisterListener(this.mProximityListener);
            }
            this.mEnableProximity = false;
        }
    }

    public void registerAccelerometerListener(IAccelerometerSensorCallback listener) {
        synchronized (mAccelerometerListeners) {
            if (!mAccelerometerListeners.contains(listener)) {
                mAccelerometerListeners.add(listener);
                VSlog.d(TAG, "registerAccelerometerListener:  " + listener);
            }
            if (mAccelerometerListeners.size() > 0) {
                enableAccelerometerSensor();
            }
        }
    }

    public void unregisterAccelerometerListener(IAccelerometerSensorCallback listener) {
        synchronized (mAccelerometerListeners) {
            if (mAccelerometerListeners.contains(listener)) {
                mAccelerometerListeners.remove(listener);
                VSlog.d(TAG, "unregisterAccelerometerListener:  " + listener);
            }
            if (mAccelerometerListeners.size() == 0) {
                disableAccelerometerSensor();
            }
        }
    }

    private void enableAccelerometerSensor() {
        if (!this.mEnableAccelerometer) {
            if (this.mSensorManager != null) {
                this.mSensorManager.registerListener(this.mAccelerometerListener, this.mAccelerometerSensor, 1000000);
            }
            this.mEnableAccelerometer = true;
        }
    }

    private void disableAccelerometerSensor() {
        if (this.mEnableAccelerometer) {
            if (this.mSensorManager != null) {
                this.mSensorManager.unregisterListener(this.mAccelerometerListener);
            }
            this.mEnableAccelerometer = false;
        }
    }

    public float getProximityThreshold() {
        return this.mProximityThreshold;
    }

    public float getAccelerometerThreshold() {
        return this.mAccelerometerThreshold;
    }

    public boolean isLimitAcc() {
        return this.mIsLimitAcc;
    }

    public static int algo2Lcm4Light(float algo) {
        return SensorConfig.algo2Lcm4Light(algo);
    }

    public static float lcm2Algo(int brightInt) {
        return SensorConfig.lcm2Algo(brightInt);
    }

    public static int algoFloatMap255(float algo) {
        return SensorConfig.algoFloatMap255(algo);
    }

    public static int algo2Lcm(float brightFloat) {
        return SensorConfig.algo2Lcm(brightFloat);
    }

    public static int lcm2nit(int lcm) {
        return (int) SensorConfig.lcm2nit(lcm);
    }

    public static double lcm2NitDouble(int lcm) {
        return SensorConfig.lcm2nit(lcm);
    }

    public static int algoMap255(float algo) {
        return SensorConfig.algoMap255(algo);
    }

    public static int lcmFloat2LcmInt(float lcmFloat) {
        return SensorConfig.lcmFloat2LcmInt(lcmFloat);
    }

    public static void notifyHBMState(boolean state) {
        SensorConfig.notifyHBMState(state);
    }
}
