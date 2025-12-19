package com.android.server.display.sensor.nit.step;

import android.os.SystemClock;
import com.android.internal.display.BrightnessSynchronizer;
import com.android.server.display.sensor.RampConfig;
import com.android.server.display.sensor.nit.animate.Common;
import com.android.server.display.sensor.nit.animate.RampAnimatorNitImpl;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.implement.SensorConfig;

/* loaded from: classes.dex */
public class AutoDownStep {
    private RampAnimatorNitImpl mAnimateNit;
    private static double mRampBeginTime = 0.0d;
    private static double mAutoDownStepTime = 0.0d;
    private long mWaitRampTime = 0;
    private double[] mRampDownParams = {0.0d, 0.0d, 0.0d, 0.0d};
    private int mRampCount = 0;
    private double mRampTotalTime = 0.0d;
    private double mApparentDownSlope = 0.0d;
    private float mApparentDownInit = 0.0f;
    private double mAdjDownSlope = 0.0d;
    private float mAdjDownInit = 0.0f;
    private float mHbmSlowDownStep = 0.0f;

    public AutoDownStep(RampAnimatorNitImpl animateNit) {
        this.mAnimateNit = null;
        this.mAnimateNit = animateNit;
    }

    public void calcRampCurve(double initialNit, double targetNit, double curTime) {
        double initialNit2;
        double maxNormalNit = SensorConfig.nitFloat2Nit(SensorConfig.getMaxNormalNitFloat());
        if (maxNormalNit > 0.0d && initialNit > maxNormalNit) {
            int totalCount = (int) Math.ceil((this.mAnimateNit.getRampConfig().hbmTotalTime.intValue() * this.mAnimateNit.getInitDisplayRefreshRate()) / 1000);
            if (targetNit > maxNormalNit) {
                this.mHbmSlowDownStep = (SensorConfig.nit2NitFloat(initialNit) - SensorConfig.nit2NitFloat(targetNit)) / totalCount;
                return;
            } else {
                this.mHbmSlowDownStep = (SensorConfig.nit2NitFloat(initialNit) - SensorConfig.getMaxNormalNitFloat()) / totalCount;
                initialNit2 = maxNormalNit;
            }
        } else {
            initialNit2 = initialNit;
        }
        double initialLevel = Math.log(initialNit2) / Math.log(2.0d);
        double targetLevel = Math.log(targetNit) / Math.log(2.0d);
        this.mRampTotalTime = (initialLevel - targetLevel) * 6.6d;
        this.mRampDownParams[3] = initialLevel;
        this.mRampDownParams[2] = -0.31d;
        this.mRampDownParams[0] = ((this.mRampDownParams[3] - targetLevel) + (this.mRampDownParams[2] * this.mRampTotalTime)) / ((Math.pow(this.mRampTotalTime, 3.0d) * 2.0d) + (Math.pow(this.mRampTotalTime, 2.0d) * 15.0d));
        this.mRampDownParams[1] = (this.mRampTotalTime + 5.0d) * (-3.0d) * this.mRampDownParams[0];
        this.mRampCount = 0;
        if (curTime - mRampBeginTime > 4.0d) {
            mRampBeginTime = curTime;
        }
        getTotalTimeFromConfig((float) initialNit2, (float) targetNit, (float) maxNormalNit);
        SElog.d(this.mAnimateNit.getTag(), "initialNit = " + initialNit2 + ", targetNit = " + targetNit + ", rampTime = " + this.mRampTotalTime + ", mRampBeginTime = " + mRampBeginTime + ", cur " + curTime + ", " + this.mRampDownParams[0] + "t^3 +" + this.mRampDownParams[1] + "t^2" + this.mRampDownParams[2] + "t + " + this.mRampDownParams[3]);
    }

    private void getTotalTimeFromConfig(float currentRealNit, float targetRealNit, float maxNormalNit) {
        RampConfig rampConfig = this.mAnimateNit.getRampConfig();
        if (!rampConfig.downNitPoint.isEmpty() && !rampConfig.downNitStep.isEmpty() && !rampConfig.downNitCount.isEmpty()) {
            int i = 0;
            while (i < rampConfig.downNitPoint.size() && currentRealNit <= rampConfig.downNitPoint.get(i).floatValue()) {
                i++;
            }
            int j = 0;
            while (j < rampConfig.downNitPoint.size() && targetRealNit <= rampConfig.downNitPoint.get(j).floatValue()) {
                j++;
            }
            float coef = 60.0f / (this.mAnimateNit.getInitDisplayRefreshRate() * this.mAnimateNit.getInitDisplayRefreshRate());
            for (int k = i + 1; k <= j - 1; k++) {
                this.mRampTotalTime += rampConfig.downNitCount.get(k).intValue() * coef;
            }
            if (i != j) {
                float bignit = i == 0 ? maxNormalNit : rampConfig.downNitPoint.get(i - 1).floatValue();
                float ratio = ((currentRealNit - rampConfig.downNitPoint.get(i).floatValue()) * 1.0f) / (bignit - rampConfig.downNitPoint.get(i).floatValue());
                this.mRampTotalTime += rampConfig.downNitCount.get(i).intValue() * ratio * coef;
                float ratio2 = ((rampConfig.downNitPoint.get(j - 1).floatValue() - targetRealNit) * 1.0f) / (rampConfig.downNitPoint.get(j - 1).floatValue() - rampConfig.downNitPoint.get(j).floatValue());
                this.mRampTotalTime += rampConfig.downNitCount.get(j).intValue() * ratio2 * coef;
            } else {
                float bignit2 = i == 0 ? maxNormalNit : rampConfig.downNitPoint.get(i - 1).floatValue();
                float ratio3 = ((currentRealNit - targetRealNit) * 1.0f) / (bignit2 - rampConfig.downNitPoint.get(i).floatValue());
                this.mRampTotalTime += rampConfig.downNitCount.get(i).intValue() * ratio3 * coef;
            }
            SElog.d(this.mAnimateNit.getTag(), "getTotalTimeFromConfig mRampTotalTime = " + this.mRampTotalTime);
        }
    }

    public void calcApparentStep(float currentNit, float targetNit, boolean slowDown, int totalTime) {
        if (!slowDown) {
            this.mRampTotalTime = totalTime / 1000.0f;
            mRampBeginTime = SystemClock.elapsedRealtime();
        }
        this.mApparentDownSlope = (targetNit - currentNit) / this.mRampTotalTime;
        this.mApparentDownInit = currentNit;
        SElog.d(this.mAnimateNit.getTag(), "calcApparentStep , rampTime = " + this.mRampTotalTime + ", mApparentDownSlope = " + this.mApparentDownSlope + ", currentNit = " + currentNit + ", targetNit = " + targetNit);
    }

    public void calcAdjStep(float currentNit, float targetNit, boolean slowDown, int totalTime) {
        if (!slowDown) {
            this.mRampTotalTime = totalTime / 1000.0f;
            mRampBeginTime = SystemClock.elapsedRealtime();
        }
        this.mAdjDownSlope = (targetNit - currentNit) / this.mRampTotalTime;
        this.mAdjDownInit = currentNit;
        SElog.d(this.mAnimateNit.getTag(), "calcAdjStep , rampTime = " + this.mRampTotalTime + ", mAdjDownSlope = " + this.mAdjDownSlope + ", currentNit = " + currentNit + ", targetNit = " + targetNit);
    }

    public float getAutoDownLcmStep(float animateNit, double curTime) {
        if (curTime - mAutoDownStepTime > 4.0d) {
            mAutoDownStepTime = curTime;
        }
        boolean equal = BrightnessSynchronizer.floatEquals(animateNit, SensorConfig.getMaxNormalNitFloat());
        if (SensorConfig.getMaxNormalNitFloat() > 0.0f && !equal && animateNit > SensorConfig.getMaxNormalNitFloat()) {
            mRampBeginTime = mAutoDownStepTime;
            return this.mHbmSlowDownStep;
        }
        RampConfig rampConfig = this.mAnimateNit.getRampConfig();
        if (!rampConfig.downNitPoint.isEmpty() && !rampConfig.downNitStep.isEmpty() && !rampConfig.downNitCount.isEmpty()) {
            return getDownStepFromConfig(animateNit);
        }
        double rampTime = (mAutoDownStepTime - mRampBeginTime) / 1000.0d;
        if (rampTime > this.mRampTotalTime) {
            rampTime = this.mRampTotalTime;
        }
        double currentLevel = (this.mRampDownParams[0] * Math.pow(rampTime, 3.0d)) + (this.mRampDownParams[1] * Math.pow(rampTime, 2.0d)) + (this.mRampDownParams[2] * rampTime) + this.mRampDownParams[3];
        float nitStep = animateNit - SensorConfig.nit2NitFloat(Math.pow(2.0d, currentLevel));
        this.mRampCount++;
        if (nitStep < 0.0f && rampTime >= this.mRampTotalTime) {
            nitStep = 1.0E-5f;
        }
        if (Common.DEBUG) {
            SElog.d(this.mAnimateNit.getTag(), "float animateNit = " + animateNit + ", rampTime = " + rampTime + ", nitStep = " + nitStep + ", rampCount = " + this.mRampCount + ", time = " + curTime + ", mAutoDownStepTime = " + mAutoDownStepTime);
        }
        if (Common.DEBUG) {
            SElog.d(this.mAnimateNit.getTag(), "animateNit = " + SensorConfig.nitFloat2Nit(animateNit) + ", currentLevel = " + currentLevel);
        }
        return nitStep;
    }

    private float getDownStepFromConfig(float animateNit) {
        float nit = (float) SensorConfig.nitFloat2Nit(animateNit);
        RampConfig rampConfig = this.mAnimateNit.getRampConfig();
        int index = 0;
        while (index < rampConfig.downNitPoint.size() && nit <= rampConfig.downNitPoint.get(index).floatValue()) {
            index++;
        }
        if (Common.DEBUG) {
            SElog.d(this.mAnimateNit.getTag(), "getDownStepFromConfig animateNit = " + animateNit + ", nit = " + nit + ", index = " + index + ", step = " + rampConfig.downNitStep.get(index));
        }
        return rampConfig.downNitStep.get(index).floatValue();
    }

    public float getAutoDownApparentStep(float realAnimatedNit, float animateNit) {
        boolean equal = BrightnessSynchronizer.floatEquals(realAnimatedNit, SensorConfig.getMaxNormalNitFloat());
        if (SensorConfig.getMaxNormalNitFloat() > 0.0f && !equal && realAnimatedNit > SensorConfig.getMaxNormalNitFloat()) {
            return 0.0f;
        }
        double rampTime = Math.max(0.0d, (SystemClock.elapsedRealtime() - mRampBeginTime) - this.mWaitRampTime) / 1000.0d;
        if (rampTime > this.mRampTotalTime) {
            rampTime = this.mRampTotalTime;
        }
        double currentNit = (this.mApparentDownSlope * rampTime) + this.mApparentDownInit;
        float nitStep = animateNit - ((float) currentNit);
        if (nitStep < 0.0f && rampTime >= this.mRampTotalTime) {
            nitStep = 1.0E-5f;
        }
        if (Common.DEBUG) {
            SElog.d(this.mAnimateNit.getTag(), "getAutoDownApparentStep animateNit = " + animateNit + " currentNit = " + currentNit + " rampTime = " + rampTime + ", nitStep = " + nitStep);
        }
        return nitStep;
    }

    public float getAutoDownAdjStep(float realAnimatedNit, float animateNit) {
        boolean equal = BrightnessSynchronizer.floatEquals(realAnimatedNit, SensorConfig.getMaxNormalNitFloat());
        if (SensorConfig.getMaxNormalNitFloat() > 0.0f && !equal && realAnimatedNit > SensorConfig.getMaxNormalNitFloat()) {
            return 0.0f;
        }
        double rampTime = Math.max(0.0d, (SystemClock.elapsedRealtime() - mRampBeginTime) - this.mWaitRampTime) / 1000.0d;
        if (rampTime > this.mRampTotalTime) {
            rampTime = this.mRampTotalTime;
        }
        double currentNit = (this.mAdjDownSlope * rampTime) + this.mAdjDownInit;
        float nitStep = Math.abs(animateNit - ((float) currentNit));
        if (nitStep < 0.0f && rampTime >= this.mRampTotalTime) {
            nitStep = 1.0E-5f;
        }
        if (Common.DEBUG) {
            SElog.d(this.mAnimateNit.getTag(), "getAutoDownAdjStep animateNit = " + animateNit + " currentNit = " + currentNit + " rampTime = " + rampTime + ", nitStep = " + nitStep);
        }
        return nitStep;
    }

    public void updateWaitRampTime(long time) {
        this.mWaitRampTime = time > 0 ? this.mWaitRampTime + time : 0L;
    }

    public double getSlowDownTotalTime() {
        return this.mRampTotalTime;
    }
}
