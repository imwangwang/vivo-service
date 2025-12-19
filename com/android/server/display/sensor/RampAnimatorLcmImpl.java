package com.android.server.display.sensor;

import android.app.ActivityManager;
import android.content.Context;
import android.os.SystemClock;
import android.provider.Settings;
import com.android.internal.display.BrightnessSynchronizer;
import com.android.server.display.RampAnimator;
import com.vivo.sensor.brightness.info.BrightnessInfo;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.implement.SensorConfig;

/* loaded from: classes.dex */
public class RampAnimatorLcmImpl extends AbsRampAnimatorImpl {
    private static final int DIM_RATE = 600;
    private static final String TAG = "VRampAnimator";
    private int initGap;
    private double initStep;
    private int mAnimateLcm;
    private float mAnimatedValue;
    private int mCurrentLcm;
    private float mCurrentValue;
    private RampGap mRampGap;
    private RampStep mRampStep;
    private int mTargetLcm;
    private float mTargetValue;
    private Runnable mVivoAnimationCallback;
    private static int mLastDeviceState = -1;
    private static float DIM_EPSILON = 0.001f;

    public RampAnimatorLcmImpl(RampAnimator rampanimator, Context context) {
        super(rampanimator, context);
        this.initStep = 0.0d;
        this.initGap = 0;
        this.mCurrentLcm = -1;
        this.mTargetLcm = -1;
        this.mAnimateLcm = -1;
        this.mVivoAnimationCallback = new Runnable() { // from class: com.android.server.display.sensor.RampAnimatorLcmImpl.1
            @Override // java.lang.Runnable
            public void run() {
                float currentFloat;
                int rate = (int) RampAnimatorLcmImpl.this.mRate;
                int gap = RampAnimatorLcmImpl.this.initGap;
                int step = (int) RampAnimatorLcmImpl.this.initStep;
                if (!RampAnimatorLcmImpl.this.mRampConfig.isNormalConfig()) {
                    RampAnimatorLcmImpl.this.mAnimateLcm = RampAnimatorLcmImpl.this.mTargetLcm;
                } else {
                    gap = RampAnimatorLcmImpl.this.mRampGap.getRampGap(rate, RampAnimatorLcmImpl.this.mAnimateLcm, RampAnimatorLcmImpl.this.mTargetLcm, gap, step);
                    step = RampAnimatorLcmImpl.this.mRampStep.getRampStep(rate, RampAnimatorLcmImpl.this.mAnimateLcm, RampAnimatorLcmImpl.this.mTargetLcm, gap, step);
                    RampAnimatorLcmImpl.this.mAnimateLcm = RampAnimatorLcmImpl.this.getAnimateLcm(RampAnimatorLcmImpl.this.mAnimateLcm, RampAnimatorLcmImpl.this.mTargetLcm, step);
                }
                int oldCurrent = RampAnimatorLcmImpl.this.mCurrentLcm;
                RampAnimatorLcmImpl.this.mCurrentLcm = RampAnimatorLcmImpl.this.mAnimateLcm;
                if (SensorConfig.isMultilevel()) {
                    currentFloat = SensorConfig.lcm2Algo(RampAnimatorLcmImpl.this.mCurrentLcm);
                } else {
                    currentFloat = SensorConfig.lcmInt2LcmFloat(RampAnimatorLcmImpl.this.mCurrentLcm);
                }
                RampAnimatorLcmImpl.this.mAnimatedValue = currentFloat;
                RampAnimatorLcmImpl.this.mCurrentValue = currentFloat;
                if (RampAnimatorLcmImpl.this.mCurrentLcm != RampAnimatorLcmImpl.this.mTargetLcm) {
                    SElog.i(RampAnimatorLcmImpl.TAG, "oldCurrent = " + oldCurrent + "; current = " + RampAnimatorLcmImpl.this.mCurrentLcm + "; currentFloat = " + currentFloat + "; target = " + RampAnimatorLcmImpl.this.mTargetLcm + "; animate = " + RampAnimatorLcmImpl.this.mAnimateLcm + "; rate = " + rate + "; gap = " + gap + "; step = " + step);
                }
                if (oldCurrent != RampAnimatorLcmImpl.this.mAnimateLcm) {
                    RampAnimatorLcmImpl.this.setValue(currentFloat);
                }
                if (RampAnimatorLcmImpl.this.mCurrentLcm != RampAnimatorLcmImpl.this.mTargetLcm) {
                    RampAnimatorLcmImpl.this.postAnimationCallbackDelayed(gap);
                    return;
                }
                RampAnimatorLcmImpl.this.mRampAnimator.setAnimating(false);
                RampAnimatorLcmImpl.this.mRampConfig.isAnimatingUp = false;
                RampAnimatorLcmImpl.this.mVivoSensorImpl.notifyAutoAdjustEnd();
                RampAnimatorLcmImpl.this.mVivoSensorImpl.notifyAnimateStatus(RampAnimatorLcmImpl.this.mRampAnimator.getAnimating(), (int) RampAnimatorLcmImpl.this.mRate, RampAnimatorLcmImpl.this.mTargetValue, RampAnimatorLcmImpl.this.mCurrentValue);
                if (RampAnimatorLcmImpl.this.mRampAnimator.getListener() != null) {
                    RampAnimatorLcmImpl.this.mRampAnimator.getListener().onAnimationEnd();
                }
                if (!SensorConfig.isMultilevel()) {
                    float realFloat = SensorConfig.lcmInt2LcmFloat(RampAnimatorLcmImpl.this.mCurrentLcm);
                    RampAnimatorLcmImpl.this.mAnimatedValue = realFloat;
                    RampAnimatorLcmImpl.this.mCurrentValue = realFloat;
                }
            }
        };
        this.mRampGap = RampGap.getInstance();
        this.mRampStep = RampStep.getInstance();
    }

    @Override // com.android.server.display.sensor.AbsRampAnimatorImpl
    public boolean animateTo(float target, float rate) {
        boolean isEquals;
        if (!SensorConfig.isMultilevel()) {
            target = SensorConfig.lcmInt2LcmFloat(SensorConfig.algo2Lcm(target));
        }
        if (this.mFirstTime || rate <= 0.0f) {
            boolean changed = this.mFirstTime;
            if (!changed && target == this.mCurrentValue && (target != this.mCurrentValue || !this.mRampAnimator.getAnimating())) {
                return false;
            }
            this.mFirstTime = false;
            this.mRate = 0.0f;
            if (this.mCurrentValue <= 0.0f && target > 0.0f) {
                this.mVivoSensorImpl.notifyScreenOnAdj(this.mVivoSensorImpl.float2Adj(target));
            }
            this.mTargetValue = target;
            this.mCurrentValue = target;
            this.mRampAnimator.setPropertyValue(target);
            if (this.mRampAnimator.getAnimating()) {
                this.mRampAnimator.setAnimating(false);
                cancelAnimationCallback();
            }
            if (this.mRampAnimator.getListener() != null) {
                this.mRampAnimator.getListener().onAnimationEnd();
            }
            setValue(target);
            this.mVivoSensorImpl.notifyAnimateStatus(this.mRampAnimator.getAnimating(), (int) this.mRate, this.mTargetValue, this.mCurrentValue);
            return true;
        }
        if (!this.mRampAnimator.getAnimating() || rate > this.mRate || ((target <= this.mCurrentValue && this.mCurrentValue <= this.mTargetValue) || (this.mTargetValue <= this.mCurrentValue && this.mCurrentValue <= target))) {
            this.mRate = rate;
        }
        boolean changed2 = this.mTargetValue != target;
        this.mTargetValue = target;
        if (((int) rate) == 600) {
            isEquals = BrightnessSynchronizer.floatEquals(target, this.mCurrentValue, DIM_EPSILON);
        } else {
            isEquals = BrightnessSynchronizer.floatEquals(target, this.mCurrentValue);
        }
        if ((!this.mRampAnimator.getAnimating() || SensorConfig.isNewLuxBrightness()) && !isEquals) {
            this.mRampAnimator.setAnimating(true);
            this.mVivoSensorImpl.notifyAnimateStatus(this.mRampAnimator.getAnimating(), (int) this.mRate, this.mTargetValue, this.mCurrentValue);
            this.mAnimatedValue = this.mCurrentValue;
            calcTotalStepGap();
            if (SensorConfig.isNewLuxBrightness()) {
                SensorConfig.setNewLuxBrighness(false);
                cancelAnimationCallback();
            }
            postAnimationCallback();
        }
        return changed2;
    }

    private void postAnimationCallback() {
        this.mChoreographer.postCallback(1, this.mVivoAnimationCallback, null);
    }

    public void cancelAnimationCallback() {
        this.mChoreographer.removeCallbacks(1, this.mVivoAnimationCallback, null);
    }

    public void calcTotalStepGap() {
        if (isFoldableDevice && this.mVivoSensorImpl != null) {
            switchRampConfig(this.mVivoSensorImpl.getDeviceState());
        }
        if (this.mRampConfig.isNormalConfig()) {
            if (SensorConfig.isMultilevel()) {
                this.mCurrentLcm = SensorConfig.algo2Lcm(this.mCurrentValue);
                this.mAnimateLcm = SensorConfig.algo2Lcm(this.mAnimatedValue);
                this.mTargetLcm = SensorConfig.algo2Lcm(this.mTargetValue);
            } else {
                this.mCurrentLcm = SensorConfig.lcmFloat2LcmInt(this.mCurrentValue);
                this.mAnimateLcm = SensorConfig.lcmFloat2LcmInt(this.mAnimatedValue);
                this.mTargetLcm = SensorConfig.lcmFloat2LcmInt(this.mTargetValue);
            }
            if (this.mTargetLcm == this.mCurrentLcm) {
                return;
            }
            if (this.mRate == this.mRampConfig.pemRate) {
                calcPemStepGap(this.mCurrentLcm, this.mTargetLcm);
                return;
            }
            if (this.mRate == this.mRampConfig.dimRate) {
                calcDimStepGap(this.mCurrentLcm, this.mTargetLcm);
            } else if (this.mRate == this.mRampConfig.slowRate && this.mTargetLcm > this.mCurrentLcm) {
                calcAutoUpStepGap(this.mCurrentLcm, this.mTargetLcm);
            }
        }
    }

    private void calcPemStepGap(int currentValue, int targetValue) {
        int diff = Math.abs(currentValue - targetValue);
        int gap = Math.min(500, Math.max(20, this.mRampConfig.pemTotalTime.intValue() / diff));
        int count = this.mRampConfig.pemTotalTime.intValue() / gap;
        int step = diff / count;
        this.initStep = step;
        this.initGap = gap;
    }

    private void calcDimStepGap(int currentValue, int targetValue) {
        int diff = Math.abs(currentValue - targetValue);
        int count = Math.max(2, this.mRampConfig.dimTotalTime / this.mRampConfig.dimGap.intValue());
        int step = diff / count;
        this.initStep = step;
        this.initGap = this.mRampConfig.dimGap.intValue();
    }

    private void calcAutoUpStepGap(int currentLcm, int targetLcm) {
        double currentNit = SensorConfig.lcm2nit(currentLcm);
        double targetNit = SensorConfig.lcm2nit(targetLcm);
        int limitCount = this.mRampConfig.upLimitCount.intValue();
        if (!SensorConfig.supportNit()) {
            currentNit = currentLcm;
            targetNit = targetLcm;
            limitCount = 15;
        }
        int deltaNit = (int) Math.abs(targetNit - currentNit);
        if (this.mRampConfig.upPoint.size() < 1) {
            return;
        }
        if (!this.mRampConfig.isAnimatingUp) {
            this.mRampConfig.upStartTs = SystemClock.elapsedRealtime();
            this.mRampConfig.upEndTs = this.mRampConfig.upStartTs + this.mRampConfig.upTotalTime.intValue();
            if (SensorConfig.isRiderMode()) {
                this.mRampConfig.upEndTs = this.mRampConfig.upStartTs + this.mRampConfig.riderModeUpTotalTime.intValue();
            }
        }
        int deltaTs = (int) Math.max(1000L, this.mRampConfig.upEndTs - this.mRampConfig.upStartTs);
        int upGap = deltaTs / limitCount;
        this.initStep = deltaNit / limitCount;
        this.initGap = upGap;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getAnimateLcm(int animatedValue, int targetValue, int step) {
        if (step <= 0) {
            step = 1;
        }
        if (targetValue >= animatedValue) {
            return Math.min(targetValue, animatedValue + step);
        }
        this.mRampConfig.isAnimatingUp = false;
        return Math.max(targetValue, animatedValue - step);
    }

    public void setValue(float brightnessFloat) {
        this.mRampAnimator.getProperty().setValue(this.mRampAnimator.getObject(), brightnessFloat);
        if (!SensorConfig.isMultilevel()) {
            brightnessFloat = SensorConfig.lcm2Algo(SensorConfig.lcmFloat2LcmInt(brightnessFloat));
        }
        if (!this.mRampAnimator.getProperty().getName().equals("sdrScreenBrightnessFloat") && brightnessFloat > 0.0f && this.mRate != this.mRampConfig.dimRate && BrightnessInfo.getAutoEnabledInfo() && this.mRate != this.mRampConfig.pemRate) {
            float adj = this.mVivoSensorImpl.float2Adj(brightnessFloat);
            Settings.System.putFloatForUser(this.mContentResolver, "vivo_screen_auto_brightness_adj", adj, ActivityManager.getCurrentUser());
            Settings.System.putFloatForUser(this.mContentResolver, "screen_brightness_float", brightnessFloat, ActivityManager.getCurrentUser());
            this.mVivoSensorImpl.notifySystemBrightnessBarAdj(adj, (int) this.mRate);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void postAnimationCallbackDelayed(int delayTime) {
        this.mChoreographer.postCallbackDelayed(1, this.mVivoAnimationCallback, null, delayTime);
    }

    private void switchRampConfig(int deviceState) {
        if (mLastDeviceState != deviceState) {
            setRampConfig(deviceState);
            this.mRampGap.setDeviceState(deviceState);
            this.mRampStep.setDeviceState(deviceState);
            SElog.i(TAG, "switch Current RampConfig = " + deviceState);
            mLastDeviceState = deviceState;
        }
    }
}
