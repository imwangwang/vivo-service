package com.android.server.display.sensor;

import com.vivo.sensor.common.DriverNodeOperate;

/* loaded from: classes.dex */
public class RampConfigUnfold extends RampConfig {
    private static final String RAMP_CONFIG_PATH_DEFAULT = "/system/etc/SensorConfig/RampAnimatorParam.json";
    private static final String RAMP_CONFIG_PATH_UNFOLD = "/system/etc/SensorConfig/RampAnimatorParamUnFold.json";
    private static final String TAG = "RampConfigFold";
    private static final RampConfigUnfold instance = new RampConfigUnfold();

    public static RampConfigUnfold getInstance() {
        return instance;
    }

    private RampConfigUnfold() {
    }

    @Override // com.android.server.display.sensor.RampConfig
    protected String getRampPath(String id) {
        String jsonPath = "/system/etc/SensorConfig/RampAnimatorParamUnFold_" + id + ".json";
        if (id != null && DriverNodeOperate.isPathExist(jsonPath)) {
            return jsonPath;
        }
        if (DriverNodeOperate.isPathExist(RAMP_CONFIG_PATH_UNFOLD)) {
            return RAMP_CONFIG_PATH_UNFOLD;
        }
        return RAMP_CONFIG_PATH_DEFAULT;
    }
}
