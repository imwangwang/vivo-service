package com.vivo.sensor.brightness.curve;

import android.content.Context;
import com.vivo.framework.scenerecognize.SceneEvent;
import com.vivo.framework.scenerecognize.SceneEventListener;
import com.vivo.framework.scenerecognize.SceneParams;
import com.vivo.framework.scenerecognize.SceneRecognizeManager;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.common.SensorSceneManager;
import com.vivo.sensor.implement.VivoSensorImpl;
import com.vivo.sensor.info.VivoSensorCallback;

/* loaded from: classes.dex */
public class GameSceneThreshold {
    private static final String TAG = "GameSceneThreshold";
    private static GameSceneThreshold mInstance = null;
    private Context mContext;
    private VivoSensorImpl mVivoSensorImpl;
    private final int MOVE = 0;
    private final int STAY = 1;
    private SceneRecognizeManager mSceneRecognizeManager = null;
    private SceneEventListener mSceneListener = new SceneEventListener() { // from class: com.vivo.sensor.brightness.curve.GameSceneThreshold.1
        public void onSceneStatusChanged(int sceneType, SceneEvent event) {
            SElog.d(GameSceneThreshold.TAG, "sceneType = " + sceneType + ", data = " + event.values[0]);
            SensorSceneManager.getInstance(GameSceneThreshold.this.mContext).notifySceneStateChanged(sceneType, event.values);
            if (sceneType == 3) {
                if (event.values[0] == 0.0f) {
                    SElog.d(GameSceneThreshold.TAG, "move");
                } else if (event.values[0] == 1.0f) {
                    SElog.d(GameSceneThreshold.TAG, "stay");
                }
            }
        }

        public void onAccuracyChanged(int type, int accuracy) {
        }
    };
    public VivoSensorCallback.SceneCallback mSceneCallback = new VivoSensorCallback.SceneCallback() { // from class: com.vivo.sensor.brightness.curve.GameSceneThreshold.2
        public boolean registerSceneListener(int sceneType, boolean wakeUp) {
            return GameSceneThreshold.this.registerSensorSceneListener(sceneType, wakeUp);
        }

        public void unregisterSceneListener(int sceneType, boolean wakeUp) {
            GameSceneThreshold.this.unregisterSensorSceneListener(sceneType, wakeUp);
        }
    };

    public static synchronized GameSceneThreshold getInstance(Context context) {
        if (mInstance == null) {
            mInstance = new GameSceneThreshold(context);
        }
        return mInstance;
    }

    private GameSceneThreshold(Context context) {
        this.mContext = null;
        this.mContext = context;
        this.mVivoSensorImpl = VivoSensorImpl.getInstance(context);
        this.mVivoSensorImpl.setSceneCallback(this.mSceneCallback);
        initialize();
    }

    private void initialize() {
        this.mSceneRecognizeManager = (SceneRecognizeManager) this.mContext.getSystemService("vivo_scene_recognize");
        if (this.mSceneRecognizeManager != null) {
            SElog.e(TAG, "SceneRecognizeManager is not null");
        } else {
            SElog.e(TAG, "SceneRecognizeManager is null");
        }
    }

    public boolean registerSensorSceneListener(int sceneType, boolean wakeUp) {
        boolean result = false;
        if (this.mSceneRecognizeManager != null) {
            SceneParams sceneParams = new SceneParams(sceneType, 2, 0);
            result = this.mSceneRecognizeManager.registerSceneListener(this.mSceneListener, sceneParams, false);
            if (result) {
                SElog.d(TAG, "register successfully");
            } else {
                SElog.d(TAG, "register failed");
            }
        }
        return result;
    }

    public void unregisterSensorSceneListener() {
        if (this.mSceneRecognizeManager != null) {
            this.mSceneRecognizeManager.unregisterSceneListener(this.mSceneListener);
        }
    }

    public void unregisterSensorSceneListener(int sceneType, boolean wakeUp) {
        if (this.mSceneRecognizeManager != null) {
            this.mSceneRecognizeManager.unregisterSceneListener(this.mSceneListener, sceneType, wakeUp);
        }
    }
}
