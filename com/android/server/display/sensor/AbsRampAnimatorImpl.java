package com.android.server.display.sensor;

import android.content.ContentResolver;
import android.content.Context;
import android.os.IBinder;
import android.util.FtDeviceInfo;
import android.view.Choreographer;
import com.android.server.display.RampAnimator;
import com.android.server.display.common.utils.VivoDisplayEvent;
import com.android.server.display.sensor.nit.animate.RampAnimatorNitImpl;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.sensor.implement.VivoSensorImpl;

/* loaded from: classes.dex */
public abstract class AbsRampAnimatorImpl {
    protected static final int DEVICE_STATE_DEFAULT = 0;
    protected static final int DEVICE_STATE_UNFOLD = 1;
    protected static boolean isFoldableDevice;
    private static AbsRampAnimatorImpl mInstance = null;
    protected Choreographer mChoreographer;
    protected ContentResolver mContentResolver;
    protected Context mContext;
    protected IBinder mDisplayToken;
    protected RampAnimator mRampAnimator;
    protected RampConfig mRampConfig;
    protected float mRate;
    protected VivoSensorImpl mVivoSensorImpl;
    protected boolean mFirstTime = true;
    protected float mCurrentApparentTarget = SensorConfig.nit2NitFloat(SensorConfig.lcm2nit(SensorConfig.algo2Lcm(SensorConfig.getBootBrightness())));
    protected float mLastApparentTarget = 2.0f;
    protected int mDisplayId = 0;

    static {
        isFoldableDevice = "foldable".equals(FtDeviceInfo.getDeviceType()) || "flip".equals(FtDeviceInfo.getDeviceType());
    }

    public static AbsRampAnimatorImpl getRampAnimatorImpl(RampAnimator rampanimator, Context context) {
        if (SensorConfig.supportNit() && !SensorConfig.useLcmSmooth()) {
            return new RampAnimatorNitImpl(rampanimator, context);
        }
        return new RampAnimatorLcmImpl(rampanimator, context);
    }

    public AbsRampAnimatorImpl(RampAnimator rampanimator, Context context) {
        this.mContext = null;
        this.mContentResolver = null;
        this.mChoreographer = null;
        this.mRampAnimator = null;
        this.mVivoSensorImpl = null;
        this.mRampAnimator = rampanimator;
        this.mContext = context;
        this.mContentResolver = context.getContentResolver();
        this.mChoreographer = Choreographer.getInstance();
        this.mVivoSensorImpl = VivoSensorImpl.getInstance(context);
        setRampConfig(0);
    }

    protected void setRampConfig(int deviceState) {
        if (deviceState == 1) {
            this.mRampConfig = RampConfigUnfold.getInstance();
        } else {
            this.mRampConfig = RampConfigDefault.getInstance();
        }
    }

    public boolean animateTo(float target, float rate) {
        return false;
    }

    public void setApparentTarget(float apparentTarget) {
        this.mLastApparentTarget = this.mCurrentApparentTarget;
        this.mCurrentApparentTarget = apparentTarget;
    }

    public void onDisplayChanged(IBinder displayToken) {
        if (this.mDisplayToken != displayToken) {
            this.mDisplayToken = displayToken;
            this.mDisplayId = VivoDisplayEvent.getDisplayIdByToken(displayToken);
        }
    }

    public float getCurRealBrightness() {
        return -1.0f;
    }

    public boolean isRealAnimateEnd() {
        return true;
    }

    public float getCurrentApparentTarget() {
        return this.mCurrentApparentTarget;
    }

    public void notifyLcmParamLoadSuccess() {
    }

    public void restoreBrightnessForFinger(float fingerUnlockBrightness) {
    }
}
