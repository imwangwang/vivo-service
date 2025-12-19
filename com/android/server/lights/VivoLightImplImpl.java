package com.android.server.lights;

import android.content.Context;
import com.android.server.lights.LightsService;
import com.vivo.sensor.implement.SensorConfig;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoLightImplImpl implements IVivoLightImpl {
    static final String TAG = "VivoLightsService";
    private LightsService.LightImpl mLightImpl;

    public VivoLightImplImpl(Context context, LightsService.LightImpl lightImpl) {
        this.mLightImpl = lightImpl;
    }

    public void setHardwareBrightness(int display, float bright, int brightnessMode) {
        float brightness = bright > 0.0f ? bright : 0.0f;
        int HardwareBrightness = SensorConfig.lcmFloat2LcmInt(brightness);
        int color = 65535 & HardwareBrightness;
        VSlog.i(TAG, "lcmFloat = " + bright + "; setBrightness = " + color);
        try {
            this.mLightImpl.setLightLocked(color, 0, 0, 0, brightnessMode);
        } catch (Exception e) {
            VSlog.w(TAG, "Failed setLightLocked.");
        }
    }
}
