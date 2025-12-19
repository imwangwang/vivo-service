package com.android.server.location.scenedetect;

import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public class VivoSceneDetectLib {
    private static final String TAG = "VivoSceneDetectLib";
    private static VivoSceneDetectLib sInstance;
    SceneResultCallback mCallback;

    public interface SceneResultCallback {
        void onSceneChanged(float[] fArr, int i);
    }

    public static class SensorData {
        public float[] sensor_data;
        public int sensor_type;
        public long timestamp;
    }

    public native int MotionDetectForFPIcon(SensorData sensorData);

    public native String ShowFPIcon_Get_Lib_Version();

    public native void new_file_initial_WalkRunVehicle();

    static {
        try {
            System.loadLibrary("scenedetect_jni");
        } catch (UnsatisfiedLinkError e) {
            VLog.e(TAG, "scenedetect_jni not found " + e.toString());
        }
    }

    public static VivoSceneDetectLib getInstance() {
        if (sInstance == null) {
            sInstance = new VivoSceneDetectLib();
        }
        return sInstance;
    }

    private VivoSceneDetectLib() {
    }

    public void setCallback(SceneResultCallback callback) {
        this.mCallback = callback;
    }

    public void onSceneDetectStatusChanged(float[] FeatureArray, int m_status) {
        if (this.mCallback != null) {
            this.mCallback.onSceneChanged(FeatureArray, m_status);
        }
    }
}
