package com.android.server.display.sensor;

import com.vivo.sensor.common.DriverNodeOperate;

/* loaded from: classes.dex */
public class RampConfigDefault extends RampConfig {
    private static final String TAG = "RampConfigDefault";
    private static final RampConfigDefault instance = new RampConfigDefault();

    public static RampConfigDefault getInstance() {
        return instance;
    }

    @Override // com.android.server.display.sensor.RampConfig
    public boolean isNormalConfig() {
        return this.isJsonExist;
    }

    private RampConfigDefault() {
    }

    @Override // com.android.server.display.sensor.RampConfig
    protected String getRampPath(String id) {
        String jsonPath = "/system/etc/SensorConfig/RampAnimatorParam_" + id + ".json";
        if (id != null && DriverNodeOperate.isPathExist(jsonPath)) {
            return jsonPath;
        }
        return "/system/etc/SensorConfig/RampAnimatorParam.json";
    }
}
