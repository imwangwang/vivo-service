package com.android.server.display.sensor.nit.animate;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.view.Choreographer;
import com.android.internal.display.BrightnessSynchronizer;
import com.android.server.display.RampAnimator;
import com.android.server.display.brightness.VivoFrameCallbackManager;
import com.android.server.display.sensor.AbsRampAnimatorImpl;
import com.android.server.display.sensor.RampConfig;
import com.android.server.display.sensor.nit.step.AutoDownStep;
import com.android.server.display.sensor.nit.step.AutoUpStep;
import com.android.server.display.sensor.nit.step.QuickStep;
import com.android.server.display.sensor.nit.step.SmoothStep;
import com.android.server.display.sensor.nit.step.UniformStep;
import com.vivo.sensor.brightness.curve.GameSceneThreshold;
import com.vivo.sensor.brightness.info.BrightnessInfo;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.sensor.info.InfoManager;

/* loaded from: classes.dex */
public class RampAnimatorNitImpl extends AbsRampAnimatorImpl {
    private static final int MSG_CHECK_CALLBACK = 4;
    private static final int MSG_DIRECT_SET_BRIGHTNESS = 1;
    private static final int MSG_DO_CALLBACK_FRAME = 5;
    private static final int MSG_DYNAMIC_ADJUST_BRIGHTNESS = 2;
    private static final int MSG_REGISTER_REFRESH_CALLBACK = 3;
    private static final int MSG_RELEASE_REFRESH_RATE = 6;
    private int PEM_RATE;
    private int WINDOW_RATE;
    private int frameEqualCount;
    private ApparentBrightness mApparentBrightness;
    private AutoDownStep mAutoDownStep;
    private AutoUpStep mAutoUpStep;
    private boolean mForceSmooth;
    private Choreographer.FrameCallback mFrameCallback;
    private GameSceneThreshold mGameSceneThreshold;
    private int mInitDisplayRefreshRate;
    private long mLastAnimateTime;
    private long mLastFrameTimeNanos;
    private boolean mLastUseLcmSpeed;
    private LcmBrightness mLcmBrightness;
    private final Object mLock;
    private QuickStep mQuickStep;
    private RefreshHandler mRefreshHandler;
    private SmoothStep mSmoothStep;
    private String mTag;
    private UniformStep mUniformStep;
    private boolean mUseLcmSpeed;
    private Runnable mVivoAnimationCallback;
    private VivoFrameCallbackManager.VivoFrameCallback mVivoFrameCallback;
    private float mXdrDimmingRatio;
    private boolean mloopRunning;

    public RampAnimatorNitImpl(RampAnimator rampanimator, Context context) {
        super(rampanimator, context);
        this.mTag = "VRampAnimator";
        this.WINDOW_RATE = 550;
        this.PEM_RATE = 20;
        this.mLock = new Object();
        this.mloopRunning = false;
        this.mLastFrameTimeNanos = -1L;
        this.frameEqualCount = 0;
        this.mRefreshHandler = null;
        this.mInitDisplayRefreshRate = 60;
        this.mForceSmooth = false;
        this.mLastAnimateTime = -1L;
        this.mLastUseLcmSpeed = false;
        this.mUseLcmSpeed = false;
        this.mXdrDimmingRatio = 1.0f;
        this.mAutoDownStep = null;
        this.mQuickStep = null;
        this.mSmoothStep = null;
        this.mUniformStep = null;
        this.mAutoUpStep = null;
        this.mLcmBrightness = null;
        this.mApparentBrightness = null;
        this.mGameSceneThreshold = null;
        this.mVivoAnimationCallback = new Runnable() { // from class: com.android.server.display.sensor.nit.animate.RampAnimatorNitImpl.3
            @Override // java.lang.Runnable
            public void run() {
                RampAnimatorNitImpl.this.doCallbackFrame(SystemClock.elapsedRealtimeNanos());
            }
        };
        initClass(rampanimator);
        this.mGameSceneThreshold = GameSceneThreshold.getInstance(context);
    }

    private void initClass(RampAnimator rampanimator) {
        this.mAutoDownStep = new AutoDownStep(this);
        this.mQuickStep = new QuickStep(this);
        this.mSmoothStep = new SmoothStep(this);
        this.mUniformStep = new UniformStep(this);
        this.mAutoUpStep = new AutoUpStep(this);
        this.mLcmBrightness = new LcmBrightness(this, rampanimator, this.mContext);
        this.mApparentBrightness = new ApparentBrightness(this, rampanimator, this.mContext);
    }

    @Override // com.android.server.display.sensor.AbsRampAnimatorImpl
    public boolean animateTo(float f, float f2) {
        this.mTag = "VRampAnimator[" + (!this.mRampAnimator.isHdrAnimate() ? 1 : 0) + "]";
        if (this.mRefreshHandler == null) {
            this.mRefreshHandler = new RefreshHandler(InfoManager.getThread().getLooper());
        }
        if (this.mRampAnimator.isUseHbmAdjust() && !this.mRampAnimator.isUseLcmSpeed() && !this.mRampAnimator.isXdrMode() && f2 != this.mRampConfig.dimRate) {
            f2 = this.mRampConfig.slowRate;
        }
        if (isFoldableDevice && this.mVivoSensorImpl != null) {
            setRampConfig(this.mVivoSensorImpl.getDeviceState());
        }
        if ((this.mFirstTime || f2 <= 0.0f || getCurRealBrightness() <= 0.0f || f <= 0.0f) && !needSmooth() && !isPemAdjust()) {
            this.mForceSmooth = false;
            if (!this.mFirstTime && f == getCurRealBrightness() && ((f != getCurRealBrightness() || !this.mRampAnimator.getAnimating()) && this.mCurrentApparentTarget > 0.0f && (this.mLastApparentTarget > 0.0f || this.mCurrentApparentTarget <= 0.0f))) {
                return false;
            }
            Message messageObtainMessage = this.mRefreshHandler.obtainMessage(1);
            messageObtainMessage.obj = Float.valueOf(f);
            this.mRefreshHandler.sendMessage(messageObtainMessage);
            return true;
        }
        boolean zIsTargetChanged = this.mLcmBrightness.isTargetChanged(f);
        handleDynamicAdjustBrightness(f, zIsTargetChanged, f2);
        return zIsTargetChanged;
    }

    private void handleDynamicAdjustBrightness(float target, boolean realChanged, float rate) {
        boolean apparentChanged = !BrightnessSynchronizer.floatEquals(this.mLastApparentTarget, this.mCurrentApparentTarget);
        if (apparentChanged || realChanged || this.mRampAnimator.isUseLcmSpeed()) {
            Message msg = this.mRefreshHandler.obtainMessage(2);
            msg.arg1 = (int) rate;
            msg.arg2 = apparentChanged ? 1 : 0;
            msg.obj = Float.valueOf(target);
            this.mRefreshHandler.sendMessage(msg);
        }
    }

    private class RefreshHandler extends Handler {
        public RefreshHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    RampAnimatorNitImpl.this.directSetBrightness(((Float) msg.obj).floatValue());
                    break;
                case 2:
                    RampAnimatorNitImpl.this.dynamicAdjustBrightness(((Float) msg.obj).floatValue(), msg.arg1, msg.arg2 == 1);
                    break;
                case 3:
                    RampAnimatorNitImpl.this.registerRefreshCallBack();
                    break;
                case 4:
                    SElog.d(RampAnimatorNitImpl.this.mTag, "postFrameCallback Enter");
                    RampAnimatorNitImpl.this.postFrameCallback();
                    break;
                case 5:
                    RampAnimatorNitImpl.this.doCallbackFrame(((Long) msg.obj).longValue());
                    break;
                case 6:
                    RefreshRate.getInstance().releaseRefreshRate();
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void directSetBrightness(float target) {
        this.mFirstTime = false;
        this.mRate = 0.0f;
        this.mApparentBrightness.directSetBrightness(getCurRealBrightness() <= 0.0f && target > 0.0f);
        this.mLcmBrightness.directSetBrightness(target);
        this.mRampAnimator.setAnimating(false);
        setLoopRunningFlag(false);
        if (target <= 0.0f) {
            RefreshRate.getInstance().releaseRefreshRate();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dynamicAdjustBrightness(float target, int rate, boolean apparentChanged) {
        adjustRate(target, rate, apparentChanged);
        boolean needUpdate = this.mLcmBrightness.isUpdateTimeOutThresh() && this.mApparentBrightness.isUpdateTimeOutThresh();
        if (!getLoopRunningFlag() || needUpdate) {
            if (needUpdate) {
                SElog.d(this.mTag, "dynamicAdjustBrightness Enter");
            }
            Message msg = this.mRefreshHandler.obtainMessage(3);
            this.mRefreshHandler.sendMessageAtFrontOfQueue(msg);
        }
        if (apparentChanged && (!this.mForceSmooth || ((int) this.mRate) != this.mRampConfig.dragRate)) {
            this.mRampAnimator.setAnimating(true);
        }
        this.mInitDisplayRefreshRate = BrightnessInfo.getDisplayRefreshRate();
        this.mLcmBrightness.initLcmStep(target, (int) this.mRate);
        this.mApparentBrightness.initApparentStep(apparentChanged, (int) this.mRate, target < getCurRealBrightness());
    }

    private void adjustRate(float target, int rate, boolean apparentChanged) {
        long interval = this.mLastAnimateTime > 0 ? SystemClock.elapsedRealtime() - this.mLastAnimateTime : this.mLastAnimateTime;
        this.mLastAnimateTime = SystemClock.elapsedRealtime();
        this.mForceSmooth = false;
        this.mUseLcmSpeed = this.mRampAnimator.isUseLcmSpeed();
        if (this.mUseLcmSpeed) {
            this.mRate = rate;
            this.mXdrDimmingRatio = this.mRampAnimator.getDimmingRatio();
            this.mLastUseLcmSpeed = true;
            return;
        }
        useBigRate(rate, apparentChanged, interval);
        resetLcmSpeed(rate);
        handleInvisableBrightness(apparentChanged, target, rate);
        if (needSmooth() && rate <= 0.0f && apparentChanged) {
            this.mForceSmooth = true;
            this.mRate = this.mRampConfig.smoothRate;
        }
        if (((int) this.mRate) == this.mRampConfig.smoothRate) {
            this.mForceSmooth = true;
        }
    }

    private void useBigRate(int rate, boolean apparentChanged, long intervalTime) {
        if (!this.mRampAnimator.getAnimating() || rate > this.mRate || this.mApparentBrightness.needChangeRate()) {
            boolean smooth = ((int) this.mRate) == this.mRampConfig.smoothRate && getLoopRunningFlag();
            boolean smooth2 = smooth && intervalTime > 0 && intervalTime < 30;
            if ((!apparentChanged || smooth2) && !this.mRampAnimator.isUseHbmAdjust()) {
                return;
            }
            this.mRate = rate;
        }
    }

    private void resetLcmSpeed(int rate) {
        if (this.mLastUseLcmSpeed) {
            this.mLastUseLcmSpeed = false;
            this.mRate = rate;
            if (rate <= 0 && needSmooth()) {
                this.mForceSmooth = true;
                this.mRate = this.mRampConfig.smoothRate;
            }
        }
    }

    private void handleInvisableBrightness(boolean apparentChanged, float target, int rate) {
        if (!apparentChanged && !this.mRampAnimator.getAnimating() && !this.mRampAnimator.isUseHbmAdjust()) {
            if (this.mLcmBrightness.isTargetChanged(target) && !getLoopRunningFlag() && !this.mForceSmooth) {
                this.mRate = this.PEM_RATE;
            }
            if (SensorConfig.getMaxNormalNitFloat() > 0.0f && (target > SensorConfig.getMaxNormalNitFloat() || getCurRealBrightness() > SensorConfig.getMaxNormalNitFloat())) {
                this.mRate = this.mRampConfig.slowRate;
            }
            if (rate == this.WINDOW_RATE) {
                this.mRate = rate;
            }
            if (BrightnessInfo.getPemRate() == 1) {
                if (needSmooth()) {
                    this.mForceSmooth = true;
                    this.mRate = this.mRampConfig.smoothRate;
                } else {
                    this.mRate = this.mRampConfig.directRate;
                }
            }
        }
    }

    private boolean needSmooth() {
        if (getCurRealBrightness() > 0.0f && this.mCurrentApparentTarget > 0.0f && ((this.mLastApparentTarget > 0.0f || this.mCurrentApparentTarget <= 0.0f) && BrightnessInfo.isSurpportVivoSmoothBrightness())) {
            return this.mDisplayId == 0 || this.mRampConfig.secondSupportDimming.intValue() != 0;
        }
        return false;
    }

    private boolean isPemAdjust() {
        return getCurRealBrightness() > 0.0f && this.mCurrentApparentTarget > 0.0f && (this.mLastApparentTarget > 0.0f || this.mCurrentApparentTarget <= 0.0f) && !BrightnessInfo.isSurpportVivoSmoothBrightness() && BrightnessSynchronizer.floatEquals(this.mLastApparentTarget, this.mCurrentApparentTarget);
    }

    public void registerRefreshCallBack() {
        SElog.d(this.mTag, "registerRefreshCallBack Enter");
        if (this.mRampConfig.useDoFrame.intValue() == 1) {
            createNewFrameCallback();
        }
        boolean needUpdate = this.mLcmBrightness.isUpdateTimeOutThresh() && this.mApparentBrightness.isUpdateTimeOutThresh();
        if (!getLoopRunningFlag() || needUpdate) {
            setLoopRunningFlag(true);
            if (this.mRampConfig.useDoFrame.intValue() == 0) {
                this.mChoreographer.postCallback(1, this.mVivoAnimationCallback, null);
            } else if (VivoFrameCallbackManager.getInstance().isFrameCallbackAvailable(this.mDisplayId)) {
                VivoFrameCallbackManager.getInstance().registerFrameCallback(this.mDisplayId, this.mDisplayToken, this.mVivoFrameCallback);
            } else {
                Choreographer.getInstance().postFrameCallback(this.mFrameCallback);
            }
        }
    }

    private void createNewFrameCallback() {
        if (this.mVivoFrameCallback == null && VivoFrameCallbackManager.getInstance().isFrameCallbackAvailable(this.mDisplayId)) {
            this.mVivoFrameCallback = new VivoFrameCallbackManager.VivoFrameCallback() { // from class: com.android.server.display.sensor.nit.animate.RampAnimatorNitImpl.1
                @Override // com.android.server.display.brightness.VivoFrameCallbackManager.VivoFrameCallback
                public void doFrame(long frameTimeNanos, int fps) {
                    BrightnessInfo.setDisplayRefreshRate(fps);
                    Message msg = RampAnimatorNitImpl.this.mRefreshHandler.obtainMessage(5);
                    msg.obj = Long.valueOf(frameTimeNanos);
                    RampAnimatorNitImpl.this.mRefreshHandler.sendMessage(msg);
                }
            };
        } else if (this.mFrameCallback == null) {
            this.mFrameCallback = new Choreographer.FrameCallback() { // from class: com.android.server.display.sensor.nit.animate.RampAnimatorNitImpl.2
                @Override // android.view.Choreographer.FrameCallback
                public void doFrame(long frameTimeNanos) {
                    RampAnimatorNitImpl.this.doCallbackFrame(frameTimeNanos);
                }
            };
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void doCallbackFrame(long frameTimeNanos) {
        if (this.mLastFrameTimeNanos != frameTimeNanos) {
            if (!this.mApparentBrightness.isBrightnessFloatEnd() || !this.mApparentBrightness.isAdjEnd() || !this.mLcmBrightness.isTargetEnd()) {
                postFrameCallback();
                if (!this.mLcmBrightness.needWaitRampScenes()) {
                    reallyAnimate(frameTimeNanos);
                }
            } else {
                this.mApparentBrightness.notifyAnimateEnd();
                this.mLcmBrightness.notifyAnimateEnd((int) this.mRate);
                setLoopRunningFlag(false);
            }
            this.mLastFrameTimeNanos = frameTimeNanos;
            this.frameEqualCount = 0;
        } else {
            int i = this.frameEqualCount;
            this.frameEqualCount = i + 1;
            if (i <= 3) {
                postFrameCallback();
                SElog.d(this.mTag, "doCallbackFrame equal, post again " + this.frameEqualCount);
                if (this.frameEqualCount == 3) {
                    this.mLcmBrightness.notifyAnimateStatus(false, (int) this.mRate);
                }
            }
        }
        if (this.mRampAnimator.getAnimating() && this.mApparentBrightness.isAdjEnd()) {
            this.mRampAnimator.setAnimating(false);
            this.mVivoSensorImpl.notifyAutoAdjustEnd();
            SElog.d(this.mTag, "Adj equal, setAnimating false.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void postFrameCallback() {
        if (getLoopRunningFlag()) {
            if (this.mRampConfig.useDoFrame.intValue() == 0) {
                this.mChoreographer.postCallbackDelayed(1, this.mVivoAnimationCallback, null, Math.round(1000.0f / BrightnessInfo.getDisplayRefreshRate()));
                return;
            }
            if (VivoFrameCallbackManager.getInstance().isFrameCallbackAvailable(this.mDisplayId)) {
                VivoFrameCallbackManager.getInstance().registerFrameCallback(this.mDisplayId, this.mDisplayToken, this.mVivoFrameCallback);
            } else if (this.mFrameCallback != null) {
                Choreographer.getInstance().postFrameCallback(this.mFrameCallback);
            } else {
                SElog.d(this.mTag, "postFrameCallback mFrameCallback null");
            }
            this.mRefreshHandler.removeMessages(4);
            Message msg = this.mRefreshHandler.obtainMessage(4);
            this.mRefreshHandler.sendMessageDelayed(msg, 30L);
        }
    }

    private boolean getLoopRunningFlag() {
        boolean z;
        synchronized (this.mLock) {
            z = this.mloopRunning;
        }
        return z;
    }

    private void setLoopRunningFlag(boolean flag) {
        synchronized (this.mLock) {
            this.mloopRunning = flag;
            BrightnessInfo.setLoopRunningFlag(flag);
        }
    }

    private void reallyAnimate(long time) {
        int rate = (int) this.mRate;
        if (!this.mRampConfig.isNormalConfig()) {
            cancelAnimate(0.0f);
        } else {
            this.mApparentBrightness.apparentBrightnessAnimate(rate, this.mLcmBrightness.getCurRealBrightness());
            this.mLcmBrightness.lcmBrightnessAnimate(rate, time);
        }
    }

    private void cancelAnimate(float scale) {
        SElog.d(this.mTag, "cancelAnimate scale = " + scale);
        this.mApparentBrightness.cancelAnimate();
        this.mLcmBrightness.cancelAnimate();
    }

    @Override // com.android.server.display.sensor.AbsRampAnimatorImpl
    public void notifyLcmParamLoadSuccess() {
        if (SensorConfig.supportUnifiedMapping()) {
            this.mCurrentApparentTarget = SensorConfig.nit2NitFloat(SensorConfig.lcm2nit(SensorConfig.algo2Lcm(SensorConfig.getBootBrightness())));
            SElog.d(this.mTag, "notifyLcmParamLoadSuccess before " + SensorConfig.getBootBrightness() + "after " + this.mCurrentApparentTarget);
            this.mLcmBrightness.notifyLcmParamLoadSuccess(this.mCurrentApparentTarget);
            this.mApparentBrightness.notifyLcmParamLoadSuccess(this.mCurrentApparentTarget);
        }
    }

    @Override // com.android.server.display.sensor.AbsRampAnimatorImpl
    public void restoreBrightnessForFinger(float fingerUnlockBrightness) {
        if (SensorConfig.supportUnifiedMapping() && getCurRealBrightness() <= 0.0f && !BrightnessSynchronizer.floatEquals(fingerUnlockBrightness, -1.0f)) {
            SElog.d(this.mTag, "restoreBrightnessForFinger " + fingerUnlockBrightness);
            this.mLcmBrightness.notifyLcmParamLoadSuccess(fingerUnlockBrightness);
            this.mApparentBrightness.notifyLcmParamLoadSuccess(fingerUnlockBrightness);
        }
    }

    public void acquireRefreshRate(int delay) {
        if (this.mRampConfig.useFixedRefreshRate.intValue() != 0) {
            if (BrightnessInfo.getWindowStatus() && BrightnessInfo.isEnterWindowBrightness()) {
                return;
            }
            RefreshRate.getInstance().acquireRefreshRate(120);
            this.mRefreshHandler.removeMessages(6);
            this.mRefreshHandler.sendEmptyMessageDelayed(6, delay);
        }
    }

    public boolean isForceSmooth() {
        return this.mForceSmooth;
    }

    public long getLastFrameTimeNanos() {
        return this.mLastFrameTimeNanos;
    }

    @Override // com.android.server.display.sensor.AbsRampAnimatorImpl
    public float getCurRealBrightness() {
        return this.mLcmBrightness.getCurRealBrightness();
    }

    public boolean isLcmBrightnessEnd() {
        return this.mLcmBrightness.isLcmBrightnessEnd();
    }

    public RampConfig getRampConfig() {
        return this.mRampConfig;
    }

    public int getInitDisplayRefreshRate() {
        return this.mInitDisplayRefreshRate;
    }

    public String getTag() {
        return this.mTag;
    }

    public boolean isUseLcmSpeed() {
        return this.mUseLcmSpeed;
    }

    public float getDimmingRatio() {
        return this.mXdrDimmingRatio;
    }

    public AutoDownStep getAutoDownStepObj() {
        return this.mAutoDownStep;
    }

    public QuickStep getQuickStepObj() {
        return this.mQuickStep;
    }

    public SmoothStep getSmoothStepObj() {
        return this.mSmoothStep;
    }

    public UniformStep getUniformStepObj() {
        return this.mUniformStep;
    }

    public AutoUpStep getAutoUpStepObj() {
        return this.mAutoUpStep;
    }
}
