package com.android.server.display;

import android.content.Context;
import android.os.IBinder;
import com.android.server.display.sensor.AbsRampAnimatorImpl;

/* loaded from: classes.dex */
public class VivoRampAnimatorImpl implements IVivoRampAnimator {
    private AbsRampAnimatorImpl mRampAnimatorImpl;

    public VivoRampAnimatorImpl(RampAnimator rampanimator, Context context) {
        this.mRampAnimatorImpl = null;
        this.mRampAnimatorImpl = AbsRampAnimatorImpl.getRampAnimatorImpl(rampanimator, context);
    }

    public boolean animateTo(float target, float rate) {
        if (this.mRampAnimatorImpl != null) {
            return this.mRampAnimatorImpl.animateTo(target, rate);
        }
        return false;
    }

    public void setApparentTarget(float apparentTarget) {
        if (this.mRampAnimatorImpl != null) {
            this.mRampAnimatorImpl.setApparentTarget(apparentTarget);
        }
    }

    public void onDisplayChanged(IBinder displayToken) {
        if (this.mRampAnimatorImpl != null) {
            this.mRampAnimatorImpl.onDisplayChanged(displayToken);
        }
    }

    public float getCurRealBrightness() {
        if (this.mRampAnimatorImpl != null) {
            return this.mRampAnimatorImpl.getCurRealBrightness();
        }
        return -1.0f;
    }

    public boolean isRealAnimateEnd() {
        if (this.mRampAnimatorImpl != null) {
            return this.mRampAnimatorImpl.isRealAnimateEnd();
        }
        return true;
    }

    public void notifyLcmParamLoadSuccess() {
        if (this.mRampAnimatorImpl != null) {
            this.mRampAnimatorImpl.notifyLcmParamLoadSuccess();
        }
    }

    public void restoreBrightnessForFinger(float fingerUnlockBrightness) {
        if (this.mRampAnimatorImpl != null) {
            this.mRampAnimatorImpl.restoreBrightnessForFinger(fingerUnlockBrightness);
        }
    }
}
