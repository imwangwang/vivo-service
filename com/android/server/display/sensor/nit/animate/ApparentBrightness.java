package com.android.server.display.sensor.nit.animate;

import android.app.ActivityManager;
import android.content.ContentResolver;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.provider.Settings;
import com.android.internal.display.BrightnessSynchronizer;
import com.android.server.display.RampAnimator;
import com.android.server.display.sensor.RampConfig;
import com.android.server.display.sensor.nit.step.AutoDownStep;
import com.android.server.display.sensor.nit.step.AutoUpStep;
import com.android.server.display.sensor.nit.step.QuickStep;
import com.android.server.display.sensor.nit.step.SmoothStep;
import com.android.server.display.sensor.nit.step.UniformStep;
import com.vivo.sensor.brightness.AutomaticBrightnessController;
import com.vivo.sensor.brightness.info.BrightnessInfo;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.sensor.implement.VivoSensorImpl;

/* loaded from: classes.dex */
public class ApparentBrightness {
    private static final int MSG_UPDATE_FLOAT_SETTING = 1;
    private RampAnimatorNitImpl mAnimateNit;
    private AutoDownStep mAutoDownStep;
    private AutoUpStep mAutoUpStep;
    protected ContentResolver mContentResolver;
    protected Context mContext;
    private OverLoadHandler mOverLoadHandler;
    private QuickStep mQuickStep;
    private RampAnimator mRampAnimator;
    private SmoothStep mSmoothStep;
    private UniformStep mUniformStep;
    private VivoSensorImpl mVivoSensorImpl;
    private float currentApparentTarget = SensorConfig.nit2NitFloat(SensorConfig.lcm2nit(SensorConfig.algo2Lcm(SensorConfig.getBootBrightness())));
    private float mCurrentValue = this.currentApparentTarget;
    private float mTargetValue = this.currentApparentTarget;
    private float mAnimatedValue = this.currentApparentTarget;
    private float mCurrentAdj = -1.0f;
    private float mTargetAdj = -1.0f;
    private float mAnimateAdj = -1.0f;
    private float mBrightnessFloatStep = 0.0f;
    private float mAdjStep = 0.0f;
    private long mLastUpdateSettingsTime = -1;
    private int mLastInitDisplayRefreshRate = 60;

    public ApparentBrightness(RampAnimatorNitImpl animateNit, RampAnimator rampanimator, Context context) {
        this.mAnimateNit = null;
        this.mRampAnimator = null;
        this.mVivoSensorImpl = null;
        this.mAutoDownStep = null;
        this.mQuickStep = null;
        this.mSmoothStep = null;
        this.mUniformStep = null;
        this.mAutoUpStep = null;
        this.mContext = null;
        this.mContentResolver = null;
        this.mOverLoadHandler = null;
        this.mAnimateNit = animateNit;
        this.mRampAnimator = rampanimator;
        this.mContext = context;
        this.mContentResolver = context.getContentResolver();
        this.mVivoSensorImpl = VivoSensorImpl.getInstance(context);
        this.mAutoDownStep = animateNit.getAutoDownStepObj();
        this.mQuickStep = animateNit.getQuickStepObj();
        this.mSmoothStep = animateNit.getSmoothStepObj();
        this.mUniformStep = animateNit.getUniformStepObj();
        this.mAutoUpStep = animateNit.getAutoUpStepObj();
        this.mOverLoadHandler = new OverLoadHandler(AutomaticBrightnessController.getInfoThread().getLooper());
    }

    public void directSetBrightness(boolean screenOn) {
        this.mTargetAdj = Math.min(1.0f, this.mVivoSensorImpl.float2Adj(SensorConfig.nitFloat2Algo(this.mTargetValue)));
        directAssignValue();
        if (this.mRampAnimator.isHdrAnimate()) {
            updateFloatSetting(0, this.mTargetValue);
            if (screenOn) {
                this.mVivoSensorImpl.notifyScreenOnAdj(this.mTargetAdj);
            }
        }
        SElog.d(this.mAnimateNit.getTag(), "directSetBrightness mAnimateAdj = " + this.mAnimateAdj + ", mAnimatedValue = " + this.mAnimatedValue);
    }

    public void initApparentStep(boolean apparentChanged, int rate, boolean slowDown) {
        this.mTargetValue = this.mAnimateNit.getCurrentApparentTarget();
        this.mAnimatedValue = this.mCurrentValue;
        if (this.mCurrentValue != this.mTargetValue) {
            initStep(rate, slowDown);
            initAdj();
            initAdjStep(rate, slowDown);
        } else if (this.mAnimateNit.getInitDisplayRefreshRate() != 0) {
            this.mBrightnessFloatStep = (this.mLastInitDisplayRefreshRate * this.mBrightnessFloatStep) / this.mAnimateNit.getInitDisplayRefreshRate();
            this.mAdjStep = (this.mLastInitDisplayRefreshRate * this.mAdjStep) / this.mAnimateNit.getInitDisplayRefreshRate();
        }
        this.mLastInitDisplayRefreshRate = this.mAnimateNit.getInitDisplayRefreshRate();
    }

    private void initStep(int rate, boolean slowDown) {
        RampConfig rampConfig = this.mAnimateNit.getRampConfig();
        if (rampConfig.isNormalConfig() && !BrightnessSynchronizer.floatEquals(this.mCurrentValue, this.mTargetValue)) {
            if (rate == rampConfig.lowPowerRate || rate == rampConfig.pemRate || rate == rampConfig.dimRate || rate == rampConfig.windowRate) {
                this.mBrightnessFloatStep = this.mUniformStep.calcUniformNitStep(this.mCurrentValue, this.mTargetValue, rate);
            } else if (rate == rampConfig.fastRate) {
                this.mBrightnessFloatStep = this.mQuickStep.calcApparentQuickStep(this.mCurrentValue, this.mTargetValue);
            } else if (rate == rampConfig.slowRate) {
                if (this.mTargetValue > this.mCurrentValue) {
                    this.mBrightnessFloatStep = this.mAutoUpStep.calcAutoUpApparentStep(this.mCurrentValue, this.mTargetValue, this.mAnimateNit.getCurRealBrightness(), slowDown, this.mAutoDownStep.getSlowDownTotalTime());
                } else {
                    this.mAutoDownStep.calcApparentStep(this.mCurrentValue, this.mTargetValue, slowDown, this.mSmoothStep.getSmoothTotalTime());
                }
            } else if (this.mAnimateNit.isForceSmooth()) {
                this.mBrightnessFloatStep = Math.abs(this.mCurrentValue - this.mTargetValue);
            }
            SElog.d(this.mAnimateNit.getTag(), "initStep step = " + this.mBrightnessFloatStep + ", mTargetValue " + this.mTargetValue + ", mCurrentValue " + this.mCurrentValue + ", rate " + rate);
        }
    }

    private void initAdj() {
        try {
            this.mCurrentAdj = Settings.System.getFloatForUser(this.mContentResolver, "vivo_screen_auto_brightness_adj", ActivityManager.getCurrentUser());
        } catch (Exception e) {
            this.mCurrentAdj = 0.0f;
        }
        this.mAnimateAdj = this.mCurrentAdj;
        this.mTargetAdj = Math.min(1.0f, this.mVivoSensorImpl.float2Adj(SensorConfig.nitFloat2Algo(this.mTargetValue)));
    }

    private void initAdjStep(int rate, boolean slowDown) {
        RampConfig rampConfig = this.mAnimateNit.getRampConfig();
        if (rampConfig.isNormalConfig() && !BrightnessSynchronizer.floatEquals(this.mCurrentAdj, this.mTargetAdj)) {
            if (rate == rampConfig.lowPowerRate || rate == rampConfig.pemRate || rate == rampConfig.dimRate || rate == rampConfig.windowRate) {
                this.mAdjStep = this.mUniformStep.calcUniformNitStep(this.mCurrentAdj, this.mTargetAdj, rate);
            } else if (rate == rampConfig.fastRate) {
                this.mAdjStep = this.mQuickStep.calcApparentQuickStep(this.mCurrentAdj, this.mTargetAdj);
            } else if (rate == rampConfig.slowRate) {
                if (this.mTargetAdj > this.mCurrentAdj && this.mTargetValue > this.mCurrentValue) {
                    this.mAdjStep = this.mSmoothStep.calcAutoUpApparentStep(this.mCurrentAdj, this.mTargetAdj, this.mAnimateNit.getCurRealBrightness(), slowDown, this.mAutoDownStep.getSlowDownTotalTime());
                } else {
                    this.mAutoDownStep.calcAdjStep(this.mCurrentAdj, this.mTargetAdj, slowDown, this.mSmoothStep.getSmoothTotalTime());
                }
            } else if (this.mAnimateNit.isForceSmooth()) {
                this.mAdjStep = Math.abs(this.mCurrentAdj - this.mTargetAdj);
            }
            SElog.d(this.mAnimateNit.getTag(), "initAdjStep step = " + this.mAdjStep + ", mTargetAdj " + this.mTargetAdj + ", mCurrentAdj " + this.mCurrentAdj + ", rate " + rate);
        }
    }

    public void cancelAnimate() {
        this.mAnimatedValue = this.mTargetValue;
        this.mAnimateAdj = this.mTargetAdj;
        this.mCurrentValue = this.mAnimatedValue;
        this.mCurrentAdj = this.mAnimateAdj;
        this.mOverLoadHandler.removeMessages(1);
        Message msg = this.mOverLoadHandler.obtainMessage(1);
        msg.obj = Float.valueOf(this.mAnimatedValue);
        this.mOverLoadHandler.sendMessage(msg);
    }

    public void apparentBrightnessAnimate(int rate, float realAnimatedValue) {
        if (BrightnessSynchronizer.floatEquals(this.mAnimatedValue, this.mTargetValue) && BrightnessSynchronizer.floatEquals(this.mAnimateAdj, this.mTargetAdj)) {
            return;
        }
        if (!this.mRampAnimator.isHdrAnimate()) {
            directAssignValue();
            return;
        }
        boolean slowDown = rate == this.mAnimateNit.getRampConfig().slowRate && this.mAnimatedValue > this.mTargetValue;
        if (slowDown) {
            this.mBrightnessFloatStep = this.mAutoDownStep.getAutoDownApparentStep(realAnimatedValue, this.mAnimatedValue);
            this.mAdjStep = this.mAutoDownStep.getAutoDownAdjStep(realAnimatedValue, this.mAnimateAdj);
        }
        if (Float.isNaN(this.mBrightnessFloatStep)) {
            this.mBrightnessFloatStep = Math.abs(this.mCurrentValue - this.mTargetValue);
        }
        if (Float.isNaN(this.mAdjStep)) {
            this.mAdjStep = Math.abs(this.mCurrentAdj - this.mTargetAdj);
        }
        if (this.mBrightnessFloatStep > 0.0f || this.mAdjStep > 0.0f) {
            SElog.d(this.mAnimateNit.getTag(), "reallyAnimate mAnimateAdj = " + this.mAnimateAdj + ", mTargetAdj = " + this.mTargetAdj + " ,mAdjStep = " + this.mAdjStep);
            this.mAnimateAdj = Common.getAnimateNit(this.mAnimateNit.getTag(), this.mAnimateAdj, this.mTargetAdj, slowDown ? this.mAdjStep : Common.getFinalStep(this.mAnimateNit.getInitDisplayRefreshRate(), this.mAdjStep), false);
            this.mAnimatedValue = Common.getAnimateNit(this.mAnimateNit.getTag(), this.mAnimatedValue, this.mTargetValue, slowDown ? this.mBrightnessFloatStep : Common.getFinalStep(this.mAnimateNit.getInitDisplayRefreshRate(), this.mBrightnessFloatStep), false);
            this.mOverLoadHandler.removeMessages(1);
            Message msg = this.mOverLoadHandler.obtainMessage(1);
            msg.arg1 = rate;
            msg.obj = Float.valueOf(this.mAnimatedValue);
            this.mOverLoadHandler.sendMessage(msg);
        }
        this.mCurrentValue = this.mAnimatedValue;
        this.mCurrentAdj = this.mAnimateAdj;
    }

    private void directAssignValue() {
        float currentApparent = this.mAnimateNit.getCurrentApparentTarget();
        this.mCurrentValue = currentApparent;
        this.mTargetValue = currentApparent;
        this.mAnimatedValue = currentApparent;
        this.mAnimateAdj = this.mTargetAdj;
        this.mCurrentAdj = this.mTargetAdj;
    }

    private class OverLoadHandler extends Handler {
        public OverLoadHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    ApparentBrightness.this.updateFloatSetting(msg.arg1, ((Float) msg.obj).floatValue());
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFloatSetting(int rate, float nitFloat) {
        float adj;
        float algoFloat = SensorConfig.nitFloat2Algo(nitFloat);
        long time = SystemClock.elapsedRealtime();
        if (Common.DEBUG) {
            SElog.d(this.mAnimateNit.getTag(), "nitFloat " + nitFloat + " ,algoFloat " + algoFloat + " ,mLastUpdateSettingsTime " + this.mLastUpdateSettingsTime + ", time - mLastUpdateSettingsTime " + (time - this.mLastUpdateSettingsTime) + ", rate = " + rate);
        }
        if ((this.mLastUpdateSettingsTime < 0 || time - this.mLastUpdateSettingsTime > 30 || BrightnessSynchronizer.floatEquals(this.mAnimatedValue, this.mTargetValue)) && algoFloat > 0.0f && BrightnessInfo.getAutoEnabledInfo() && shouldUpdateSettings(rate)) {
            if (rate == 0) {
                adj = Math.min(1.0f, this.mVivoSensorImpl.float2Adj(algoFloat));
            } else {
                adj = this.mAnimateAdj;
            }
            Settings.System.putFloatForUser(this.mContentResolver, "vivo_screen_auto_brightness_adj", adj, ActivityManager.getCurrentUser());
            Settings.System.putFloatForUser(this.mContentResolver, "screen_brightness_float", this.mVivoSensorImpl.adj2Float(adj), ActivityManager.getCurrentUser());
            this.mVivoSensorImpl.notifySystemBrightnessBarAdj(adj, rate);
            this.mLastUpdateSettingsTime = time;
        }
    }

    private boolean shouldUpdateSettings(int rate) {
        RampConfig rampConfig = this.mAnimateNit.getRampConfig();
        return (rate == rampConfig.dimRate || rate == rampConfig.windowRate || rate == rampConfig.pemRate || BrightnessInfo.getBrightnessBarDrag()) ? false : true;
    }

    public void notifyAnimateEnd() {
        SElog.d(this.mAnimateNit.getTag(), "RefeshCallBack loop stop! mTargetValue " + this.mTargetValue + ", mCurrentValue " + this.mCurrentValue + ", mTargetAdj " + this.mTargetAdj + ", mCurrentAdj " + this.mCurrentAdj);
    }

    public boolean needChangeRate() {
        float currentApparentTarget = this.mAnimateNit.getCurrentApparentTarget();
        return (currentApparentTarget <= this.mCurrentValue && this.mCurrentValue <= this.mTargetValue) || (this.mTargetValue <= this.mCurrentValue && this.mCurrentValue <= currentApparentTarget);
    }

    public boolean isUpdateTimeOutThresh() {
        return SystemClock.elapsedRealtime() - this.mLastUpdateSettingsTime > 30;
    }

    public boolean isBrightnessFloatEnd() {
        return BrightnessSynchronizer.floatEquals(this.mCurrentValue, this.mTargetValue);
    }

    public boolean isAdjEnd() {
        return BrightnessSynchronizer.floatEquals(this.mCurrentAdj, this.mTargetAdj);
    }

    public void notifyLcmParamLoadSuccess(float target) {
        this.mCurrentValue = target;
        this.mTargetValue = target;
        this.mAnimatedValue = target;
    }
}
