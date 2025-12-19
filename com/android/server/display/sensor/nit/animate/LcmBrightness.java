package com.android.server.display.sensor.nit.animate;

import android.content.Context;
import android.os.SystemClock;
import com.android.internal.display.BrightnessSynchronizer;
import com.android.server.display.DisplayPowerState;
import com.android.server.display.RampAnimator;
import com.android.server.display.sensor.RampConfig;
import com.android.server.display.sensor.nit.step.AutoDownStep;
import com.android.server.display.sensor.nit.step.AutoUpStep;
import com.android.server.display.sensor.nit.step.QuickStep;
import com.android.server.display.sensor.nit.step.SmoothStep;
import com.android.server.display.sensor.nit.step.UniformStep;
import com.vivo.sensor.brightness.info.BrightnessConfig;
import com.vivo.sensor.brightness.info.BrightnessInfo;
import com.vivo.sensor.brightness.modules.FlipIndependentBrightness;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.sensor.implement.VivoSensorImpl;
import com.vivo.sensor.info.InfoManager;

/* loaded from: classes.dex */
public class LcmBrightness {
    private RampAnimatorNitImpl mAnimateNit;
    private AutoDownStep mAutoDownStep;
    private AutoUpStep mAutoUpStep;
    private Context mContext;
    private QuickStep mQuickStep;
    private RampAnimator mRampAnimator;
    private SmoothStep mSmoothStep;
    private UniformStep mUniformStep;
    private VivoSensorImpl mVivoSensorImpl;
    private float currentApparentTarget = SensorConfig.nit2NitFloat(SensorConfig.lcm2nit(SensorConfig.algo2Lcm(SensorConfig.getBootBrightness())));
    private float mLcmCurrentValue = this.currentApparentTarget;
    private float mLcmTargetValue = this.currentApparentTarget;
    private float mLcmAnimatedValue = this.currentApparentTarget;
    private float mLcmStep = 0.0f;
    private int mLastXdrBrightness = -1;
    private long mStartWaitRampTs = -1;
    private long mLastUpdateLcmTime = -1;

    public LcmBrightness(RampAnimatorNitImpl animateNit, RampAnimator rampanimator, Context context) {
        this.mAnimateNit = null;
        this.mRampAnimator = null;
        this.mVivoSensorImpl = null;
        this.mAutoDownStep = null;
        this.mAutoUpStep = null;
        this.mQuickStep = null;
        this.mSmoothStep = null;
        this.mUniformStep = null;
        this.mContext = null;
        this.mAnimateNit = animateNit;
        this.mRampAnimator = rampanimator;
        this.mContext = context;
        this.mVivoSensorImpl = VivoSensorImpl.getInstance(context);
        this.mAutoDownStep = animateNit.getAutoDownStepObj();
        this.mQuickStep = animateNit.getQuickStepObj();
        this.mSmoothStep = animateNit.getSmoothStepObj();
        this.mUniformStep = animateNit.getUniformStepObj();
        this.mAutoUpStep = animateNit.getAutoUpStepObj();
    }

    public void directSetBrightness(float target) {
        this.mLcmTargetValue = target;
        this.mLcmCurrentValue = target;
        this.mLcmAnimatedValue = target;
        setBrightnessToDPS(target, -1L);
        notifyAnimateStatus(false, 0);
        SElog.d(this.mAnimateNit.getTag(), "directSetBrightness mLcmAnimatedValue = " + this.mLcmAnimatedValue);
    }

    public void initLcmStep(float target, int rate) {
        this.mLcmTargetValue = target;
        notifyAnimateStatus(this.mRampAnimator.getAnimating(), rate);
        this.mLcmAnimatedValue = this.mLcmCurrentValue;
        this.mStartWaitRampTs = -1L;
        this.mAutoDownStep.updateWaitRampTime(-1L);
        RampConfig rampConfig = this.mAnimateNit.getRampConfig();
        if (!rampConfig.isNormalConfig() || BrightnessSynchronizer.floatEquals(this.mLcmTargetValue, this.mLcmCurrentValue)) {
            return;
        }
        if (rate == rampConfig.lowPowerRate || rate == rampConfig.pemRate || rate == rampConfig.directRate || rate == rampConfig.windowRate) {
            this.mLcmStep = this.mUniformStep.calcUniformNitStep(this.mLcmCurrentValue, this.mLcmTargetValue, rate);
        } else if (rate == rampConfig.slowRate) {
            if (this.mLcmTargetValue > this.mLcmCurrentValue) {
                this.mAutoUpStep.calcAutoUpTotalTime(this.mLcmCurrentValue, this.mLcmTargetValue, rate);
            } else {
                this.mAutoDownStep.calcRampCurve(SensorConfig.nitFloat2Nit(this.mLcmCurrentValue), SensorConfig.nitFloat2Nit(this.mLcmTargetValue), SystemClock.elapsedRealtime());
            }
        } else if (this.mAnimateNit.isForceSmooth() || rate == rampConfig.dimRate) {
            this.mSmoothStep.calcSmoothStep(this.mLcmCurrentValue, this.mLcmTargetValue, rate);
            if (rate == rampConfig.dimRate || BrightnessInfo.getWindowStatus() || BrightnessInfo.getBrightnessBarDrag()) {
                this.mAnimateNit.acquireRefreshRate(this.mSmoothStep.getSmoothTotalTime());
            }
        } else if (rate == rampConfig.fastRate) {
            this.mQuickStep.calcLcmQuickStep(this.mLcmCurrentValue, this.mLcmTargetValue);
        }
        SElog.d(this.mAnimateNit.getTag(), "initLcmStep step = " + this.mLcmStep + ", mLcmTargetValue " + this.mLcmTargetValue + ", mLcmCurrentValue " + this.mLcmCurrentValue + ", mLcmAnimatedValue " + this.mLcmAnimatedValue + ", rate " + rate);
    }

    public boolean isTargetChanged(float target) {
        return !BrightnessSynchronizer.floatEquals(this.mLcmTargetValue, target);
    }

    public boolean isTargetEnd() {
        return BrightnessSynchronizer.floatEquals(this.mLcmTargetValue, this.mLcmCurrentValue);
    }

    public void cancelAnimate() {
        this.mLcmAnimatedValue = this.mLcmTargetValue;
        this.mLcmCurrentValue = this.mLcmAnimatedValue;
        setBrightnessToDPS(this.mLcmTargetValue, -1L);
    }

    public void lcmBrightnessAnimate(int rate, long time) {
        if (BrightnessSynchronizer.floatEquals(this.mLcmAnimatedValue, this.mLcmTargetValue)) {
            return;
        }
        float step = this.mLcmStep;
        RampConfig rampConfig = this.mAnimateNit.getRampConfig();
        if (rate == rampConfig.slowRate && this.mLcmAnimatedValue > this.mLcmTargetValue) {
            step = this.mAutoDownStep.getAutoDownLcmStep(this.mLcmAnimatedValue, SystemClock.elapsedRealtime());
        }
        if (rate == rampConfig.slowRate && this.mLcmAnimatedValue <= this.mLcmTargetValue) {
            step = 0.0f;
            if (needUpdateBrightness(time)) {
                step = this.mAutoUpStep.getAutoUpStep(this.mLcmAnimatedValue, rate);
            }
        }
        if (this.mAnimateNit.isForceSmooth() || rate == rampConfig.dimRate) {
            step = 0.0f;
            if (needUpdateBrightness(time)) {
                step = this.mSmoothStep.getSmoothStep(this.mLcmAnimatedValue, rate);
            }
        }
        if (rate == rampConfig.fastRate) {
            step = 0.0f;
            if (needUpdateBrightness(time)) {
                step = this.mQuickStep.getLcmQuickStep(this.mLcmAnimatedValue);
            }
        }
        if (BrightnessInfo.getDimmingDisableSwitch() == 1) {
            step = Math.abs(this.mLcmTargetValue - this.mLcmCurrentValue);
        }
        if (this.mAnimateNit.isUseLcmSpeed()) {
            step = getLcmSpeedStep(rate);
        }
        checkStepValid(rampConfig, rate, step, time);
        this.mLcmCurrentValue = this.mLcmAnimatedValue;
    }

    private float getLcmSpeedStep(int rate) {
        if (rate == 1) {
            float step = Math.abs(this.mLcmTargetValue - this.mLcmCurrentValue);
            return step;
        }
        if (this.mLcmAnimatedValue < this.mLcmTargetValue) {
            float step2 = Math.abs((1.0f - this.mAnimateNit.getDimmingRatio()) * this.mLcmCurrentValue);
            return step2;
        }
        float step3 = Math.abs((1.0f - (1.0f / this.mAnimateNit.getDimmingRatio())) * this.mLcmCurrentValue);
        return step3;
    }

    private void checkStepValid(RampConfig rampConfig, int rate, float step, long time) {
        float useStep = step;
        if (step > 0.0f) {
            float finalStep = step;
            if (rate == rampConfig.pemRate || rate == rampConfig.windowRate) {
                finalStep = Common.getFinalStep(this.mAnimateNit.getInitDisplayRefreshRate(), step);
            }
            useStep = this.mAnimateNit.isUseLcmSpeed() ? step : finalStep;
            this.mLcmAnimatedValue = Common.getAnimateNit(this.mAnimateNit.getTag(), this.mLcmAnimatedValue, this.mLcmTargetValue, useStep, true);
            setBrightnessToDPS(this.mLcmAnimatedValue, time);
        }
        SElog.d(this.mAnimateNit.getTag(), "lcmBrightnessAnimate mLcmAnimatedValue = " + this.mLcmAnimatedValue + " mLcmCurrentValue = " + this.mLcmCurrentValue + " mLcmTargetValue = " + this.mLcmTargetValue + " rate = " + rate + " step = " + step + " useStep = " + useStep + " forceSmooth = " + this.mAnimateNit.isForceSmooth() + " isUseLcmSpeed = " + this.mAnimateNit.isUseLcmSpeed() + " switch = " + BrightnessInfo.getDimmingDisableSwitch());
    }

    private void setBrightnessToDPS(float brightnessFloat, long time) {
        if (!SensorConfig.supportUnifiedMapping()) {
            brightnessFloat = SensorConfig.nitFloat2Algo(brightnessFloat);
            if (brightnessFloat > 1.0f) {
                brightnessFloat = 1.0f;
            }
        }
        if (Common.isFlipPhone && InfoManager.getDeviceState() == 0 && !SensorConfig.supportUnifiedMapping()) {
            brightnessFloat = FlipIndependentBrightness.getInstance(this.mContext).getFlipFixedBrightness(brightnessFloat);
        }
        if (needUpdateBrightness(time)) {
            if (this.mRampAnimator.isHdrAnimate() || this.mRampAnimator.isXdrMode()) {
                if (Common.DEBUG) {
                    SElog.d(this.mAnimateNit.getTag(), "setBrightnessToDPS " + brightnessFloat + " lcmInt = " + SensorConfig.nit2Lcm(SensorConfig.nitFloat2Nit(brightnessFloat)));
                }
                if (this.mRampAnimator.isHdrAnimate() && !this.mRampAnimator.isXdrMode() && SensorConfig.supportUnifiedMapping()) {
                    if (Common.DEBUG) {
                        SElog.d(this.mAnimateNit.getTag(), "setBrightnessToDPS sdr: " + brightnessFloat);
                    }
                    brightnessFloat *= 100000.0f;
                }
                if (this.mRampAnimator.isHdrAnimate()) {
                    calcXdrBrightness(brightnessFloat);
                }
                this.mRampAnimator.getProperty().setValue(this.mRampAnimator.getObject(), brightnessFloat);
            }
            this.mLastUpdateLcmTime = SystemClock.elapsedRealtime();
        }
    }

    private boolean needUpdateBrightness(long time) {
        if (BrightnessInfo.getSensorLogDebug() == 1) {
            SElog.i(this.mAnimateNit.getTag(), "needUpdateBrightness time = " + time + " mLastFrameTimeNanos = " + this.mAnimateNit.getLastFrameTimeNanos() + " curTime = " + SystemClock.elapsedRealtime() + " mLastUpdateLcmTime = " + this.mLastUpdateLcmTime);
        }
        return SensorConfig.supportUnifiedMapping() || time < 0 || this.mLastUpdateLcmTime < 0 || SystemClock.elapsedRealtime() - this.mLastUpdateLcmTime >= (time - this.mAnimateNit.getLastFrameTimeNanos()) / 1100000 || BrightnessSynchronizer.floatEquals(this.mLcmAnimatedValue, this.mLcmTargetValue);
    }

    private void calcXdrBrightness(float brightnessFloat) {
        int realXdrBrightness = -1;
        if (this.mRampAnimator.isXdrMode() && SensorConfig.supportUnifiedMapping()) {
            double xdrNit = SensorConfig.nitFloat2Nit(brightnessFloat);
            realXdrBrightness = SensorConfig.nit2Lcm(xdrNit);
            if (brightnessFloat > SensorConfig.getMaxNormalNitFloat()) {
                int maxNormalRealLcm = SensorConfig.nit2RealLcm(SensorConfig.nitFloat2Nit(SensorConfig.getMaxNormalNitFloat()));
                realXdrBrightness += SensorConfig.nit2RealLcm(xdrNit) - maxNormalRealLcm;
            }
        }
        if (realXdrBrightness != this.mLastXdrBrightness) {
            this.mVivoSensorImpl.notifyXdrRealBrightness(realXdrBrightness);
            this.mLastXdrBrightness = realXdrBrightness;
        }
    }

    public boolean needWaitRampScenes() {
        if (!BrightnessConfig.isFingerprintHBMStopRamp()) {
            return false;
        }
        if (BrightnessInfo.isHBMWhenScreenOn() && this.mStartWaitRampTs < 0) {
            this.mStartWaitRampTs = SystemClock.elapsedRealtime();
            SElog.d(this.mAnimateNit.getTag(), "needWaitRampScenes. mStartWaitRampTs = " + this.mStartWaitRampTs);
        } else if (!BrightnessInfo.isHBMWhenScreenOn() && this.mStartWaitRampTs > 0) {
            long waitDuration = SystemClock.elapsedRealtime() - this.mStartWaitRampTs;
            this.mAutoDownStep.updateWaitRampTime(waitDuration);
            this.mStartWaitRampTs = -1L;
            SElog.d(this.mAnimateNit.getTag(), "no needWaitRampScenes anymore. waitDuration = " + waitDuration + "; mStartWaitRampTs = " + this.mStartWaitRampTs);
        }
        return this.mStartWaitRampTs > 0;
    }

    public void notifyAnimateEnd(int rate) {
        notifyAnimateStatus(false, rate);
        SElog.d(this.mAnimateNit.getTag(), "RefeshCallBack loop stop! mLcmTargetValue = " + this.mLcmTargetValue + "; mLcmCurrentValue = " + this.mLcmCurrentValue);
        try {
            DisplayPowerState dps = (DisplayPowerState) this.mRampAnimator.getObject();
            if (BrightnessSynchronizer.floatEquals(dps.getSdrScreenBrightness(), dps.getScreenBrightness()) && this.mLastXdrBrightness != -1) {
                this.mLastXdrBrightness = -1;
                this.mVivoSensorImpl.notifyXdrRealBrightness(this.mLastXdrBrightness);
            }
        } catch (Exception e) {
            SElog.e(this.mAnimateNit.getTag(), "notifyAnimateEnd fail : " + e);
        }
    }

    public void notifyAnimateStatus(boolean animating, int rate) {
        if (this.mRampAnimator.isHdrAnimate()) {
            this.mVivoSensorImpl.notifyAnimateStatus(animating, rate, this.mLcmTargetValue, this.mLcmCurrentValue);
        }
    }

    public float getCurRealBrightness() {
        return this.mLcmCurrentValue;
    }

    public boolean isLcmBrightnessEnd() {
        return BrightnessSynchronizer.floatEquals(this.mLcmCurrentValue, this.mLcmTargetValue);
    }

    public boolean isUpdateTimeOutThresh() {
        return SystemClock.elapsedRealtime() - this.mLastUpdateLcmTime > 30;
    }

    public void notifyLcmParamLoadSuccess(float target) {
        this.mLcmCurrentValue = target;
        this.mLcmTargetValue = target;
        this.mLcmAnimatedValue = target;
    }
}
