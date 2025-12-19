package com.android.server.display.sensor.nit.step;

import com.android.server.display.sensor.RampConfig;
import com.android.server.display.sensor.nit.animate.RampAnimatorNitImpl;
import com.vivo.sensor.brightness.info.BrightnessInfo;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.implement.SensorConfig;

/* loaded from: classes.dex */
public class AutoUpStep {
    private RampAnimatorNitImpl mAnimateNit;
    private RamperUpV3 mRamperUp;
    private float mSmoothInterval = -1.0f;
    private int mSmoothTotalTime = 0;

    public AutoUpStep(RampAnimatorNitImpl animateNit) {
        this.mAnimateNit = null;
        this.mRamperUp = null;
        this.mAnimateNit = animateNit;
        this.mRamperUp = new RamperUpV3(this.mAnimateNit);
    }

    public float calcAutoUpTotalTime(float currentNitfloat, float targetNitfloat, int rate) {
        float startNit = (float) SensorConfig.nitFloat2Nit(currentNitfloat);
        float targetNit = (float) SensorConfig.nitFloat2Nit(targetNitfloat);
        this.mRamperUp.setEndNit(targetNit);
        this.mRamperUp.setStartNit(startNit);
        this.mRamperUp.setSectionOneNit(startNit);
        this.mRamperUp.setCurrentNit(startNit);
        float maxNormalNit = (float) SensorConfig.nitFloat2Nit(SensorConfig.getMaxNormalNitFloat());
        this.mRamperUp.setMaxNormalNit(maxNormalNit);
        float timeConsnstant = this.mRamperUp.calcTimeConstant(startNit, targetNit);
        this.mRamperUp.calcNitConstantScale(startNit, targetNit, timeConsnstant);
        float totalTime = this.mRamperUp.calcAjdjustTime(startNit, targetNit, timeConsnstant);
        SElog.d(this.mAnimateNit.getTag(), "calcAutoUpTotalTime startNit " + startNit + " targetNit " + targetNit + " totalTime " + totalTime + " maxNormalNit " + maxNormalNit);
        this.mSmoothInterval = -1.0f;
        this.mSmoothTotalTime = Math.round(totalTime);
        return totalTime;
    }

    public int getSmoothTotalTime() {
        return this.mSmoothTotalTime;
    }

    public float getAutoUpStep(float animateNit, int rate) {
        float interval = 1000.0f / BrightnessInfo.getDisplayRefreshRate();
        this.mSmoothInterval += interval;
        float lastNit = (float) SensorConfig.nitFloat2Nit(animateNit);
        this.mRamperUp.setCurrentTime(this.mSmoothInterval);
        this.mRamperUp.setCurrentNit(lastNit);
        float currentNit = this.mRamperUp.calcUpCurve(this.mSmoothInterval, lastNit);
        float step = SensorConfig.nit2NitFloat(currentNit) - animateNit;
        if (step <= 0.0f) {
            step = 1.0E-5f;
        }
        float tempNit = (float) SensorConfig.nitFloat2Nit(animateNit);
        this.mRamperUp.setSensorDebugFlag(BrightnessInfo.getSensorLogDebug());
        if (BrightnessInfo.getSensorLogDebug() == 1) {
            SElog.d(this.mAnimateNit.getTag(), "getAutoUpStep currentNit " + currentNit + " tempNit " + tempNit + " animateNit " + animateNit + " mSmoothInterval " + this.mSmoothInterval);
        }
        return step;
    }

    public float calcAutoUpApparentStep(float currentNit, float targetNit, float curRealBrightness, boolean slowDown, double totalTime) {
        float deltaNit = Math.abs(targetNit - currentNit);
        RampConfig rampConfig = this.mAnimateNit.getRampConfig();
        int deltaTs = getSmoothTotalTime();
        float maxNormalNitFloat = SensorConfig.getMaxNormalNitFloat();
        if (maxNormalNitFloat > 0.0f && curRealBrightness >= maxNormalNitFloat) {
            deltaTs = rampConfig.hbmTotalTime.intValue();
        }
        if (slowDown) {
            deltaTs = (int) Math.round(1000.0d * totalTime);
        }
        int totalCount = (int) Math.ceil((this.mAnimateNit.getInitDisplayRefreshRate() * deltaTs) / 1000);
        if (totalCount <= 0) {
            totalCount = 1;
        }
        float step = deltaNit / totalCount;
        SElog.d(this.mAnimateNit.getTag(), "calcAutoUpApparentStep step = " + step + ", targetNit " + targetNit + ", currentNit " + currentNit + "deltaTs = " + deltaTs);
        return step;
    }
}
