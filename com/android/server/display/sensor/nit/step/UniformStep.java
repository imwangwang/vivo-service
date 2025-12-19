package com.android.server.display.sensor.nit.step;

import com.android.server.display.sensor.RampConfig;
import com.android.server.display.sensor.nit.animate.RampAnimatorNitImpl;
import com.vivo.sensor.common.SElog;

/* loaded from: classes.dex */
public class UniformStep {
    private RampAnimatorNitImpl mAnimateNit;

    public UniformStep(RampAnimatorNitImpl animateNit) {
        this.mAnimateNit = null;
        this.mAnimateNit = animateNit;
    }

    public float calcUniformNitStep(float currentNit, float targetNit, int rate) {
        int totalCount = 10;
        RampConfig rampConfig = this.mAnimateNit.getRampConfig();
        int refreshRate = this.mAnimateNit.getInitDisplayRefreshRate();
        if (rate == rampConfig.lowPowerRate) {
            totalCount = refreshRate;
        } else if (rate == rampConfig.pemRate) {
            totalCount = (rampConfig.pemTotalTime.intValue() * refreshRate) / 1000;
        } else if (rate == rampConfig.windowRate) {
            totalCount = (rampConfig.windowTotalTime * refreshRate) / 1000;
        } else if (rate == rampConfig.directRate) {
            totalCount = 1;
        }
        float deltaNit = Math.abs(targetNit - currentNit);
        float step = deltaNit / totalCount;
        SElog.i(this.mAnimateNit.getTag(), "calcUniformNitStep step = " + step + ", targetNit " + targetNit + ", currentNit " + currentNit);
        return step;
    }
}
