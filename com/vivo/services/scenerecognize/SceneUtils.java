package com.vivo.services.scenerecognize;

import android.hardware.SensorEvent;

/* loaded from: classes.dex */
public class SceneUtils {
    private static final String TAG = "SceneSensorService";
    public static final int VIVO_ACTIVITY_CMD_DISABLE = 1;
    public static final int VIVO_ACTIVITY_CMD_ENABLE = 2;
    public static final int VIVO_ACTIVITY_CMD_GET_ALGO_INFO = 3;
    public static final int VIVO_ACTIVITY_CMD_SET_ADDITIONAL_PARAMS = 5;
    public static final int VIVO_ACTIVITY_CMD_SET_PARAMS = 4;

    public static float[] convertArrayValues(SensorEvent event) {
        float[] values = new float[event.values.length + 10000];
        for (int index = 0; index < event.values.length; index++) {
            if (index != event.values.length - 1) {
                values[index] = event.values[index + 1];
            } else {
                values[index] = 0.0f;
            }
        }
        for (int other = event.values.length; other < values.length; other++) {
            values[other] = 0.0f;
        }
        return values;
    }

    public static int getDelay(int rate) {
        switch (rate) {
            case 0:
                return 0;
            case 1:
                return 20000;
            case 2:
                return 66667;
            case 3:
                return 200000;
            default:
                return rate;
        }
    }

    public static String getSceneStr(int type) {
        String.valueOf(type);
        switch (type) {
            case 3:
                return "on foot";
            case 4:
                return "pocket";
            case 5:
                return "prox check";
            case 6:
                return "pocket fusion";
            case 7:
                return "raise hand";
            case 8:
                return "vehicle";
            case 9:
                return "still";
            case 10:
                return "walking";
            case 11:
                return "running";
            case 12:
                return "bicycle";
            case 13:
                return "high speed rail";
            case 14:
                return "elevator";
            case 15:
                return "on foot fast";
            case 16:
                return "airplane track";
            case 17:
                return "call hold side";
            case 18:
                return "activity state";
            default:
                String result = String.valueOf(type);
                return result;
        }
    }
}
