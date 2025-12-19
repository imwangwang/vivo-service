package com.android.server.display.sensor;

import com.vivo.sensor.implement.SensorConfig;

/* loaded from: classes.dex */
public class RampStep {
    private static final int DEVICE_STATE_UNFOLD = 1;
    private static final int MAX_SMOOTH_BRIGHTNESS = 16383;
    private static final int MIN_SMOOTH_BRIGHTNESS_STEP = 8;
    private static final String TAG = "VRampAnimator";
    private static final RampStep instance = new RampStep();
    private int minStep = 1;
    private RampConfig mRampConfig = RampConfigDefault.getInstance();

    public static RampStep getInstance() {
        return instance;
    }

    private RampStep() {
        setMinStep();
    }

    public int getRampStep(int rate, int animatedValue, int targetValue, int gap, int step) {
        if (rate == this.mRampConfig.pemRate) {
            return getPemStep(animatedValue, targetValue, step);
        }
        if (rate == 200) {
            return getQuickStep(animatedValue, targetValue);
        }
        if (rate == 600) {
            return getDimStep(animatedValue, targetValue, step);
        }
        if (rate == 550) {
            return getWindowStep(animatedValue, targetValue, step);
        }
        return getAutoStep(animatedValue, targetValue, step);
    }

    private int getPemStep(int animatedValue, int targetValue, int step) {
        return Math.max(this.minStep, step);
    }

    private int getWindowStep(int animatedValue, int targetValue, int step) {
        return Math.max(this.minStep, step);
    }

    private int getQuickStep(int animatedValue, int targetValue) {
        if (targetValue >= animatedValue) {
            int step = getQuickUpStep(animatedValue, targetValue);
            return step;
        }
        int step2 = getQuickDownStep(animatedValue, targetValue);
        return step2;
    }

    private int getQuickUpStep(int animatedValue, int targetValue) {
        if (animatedValue >= this.mRampConfig.quickPoint.get(0).intValue()) {
            int upStep = this.mRampConfig.quickUpStep.get(2).intValue();
            return upStep;
        }
        if (animatedValue >= this.mRampConfig.quickPoint.get(2).intValue()) {
            int upStep2 = this.mRampConfig.quickUpStep.get(1).intValue();
            return upStep2;
        }
        if (animatedValue < this.mRampConfig.quickPoint.get(3).intValue()) {
            return 20;
        }
        int upStep3 = this.mRampConfig.quickUpStep.get(0).intValue();
        return upStep3;
    }

    private int getQuickDownStep(int animatedValue, int targetValue) {
        int downStep = 1;
        if (animatedValue >= this.mRampConfig.quickPoint.get(0).intValue()) {
            downStep = this.mRampConfig.quickDownStep.get(3).intValue();
        } else if (animatedValue >= this.mRampConfig.quickPoint.get(1).intValue()) {
            downStep = this.mRampConfig.quickDownStep.get(2).intValue();
        } else if (animatedValue >= this.mRampConfig.quickPoint.get(2).intValue()) {
            downStep = this.mRampConfig.quickDownStep.get(1).intValue();
        } else if (animatedValue >= this.mRampConfig.quickPoint.get(3).intValue()) {
            downStep = this.mRampConfig.quickDownStep.get(0).intValue();
        }
        return slowQuickDownStep(animatedValue, targetValue, downStep);
    }

    private int slowQuickDownStep(int animatedValue, int targetValue, int downStep) {
        int diff = Math.abs(animatedValue - targetValue);
        if (animatedValue >= this.mRampConfig.quickPoint.get(2).intValue()) {
            if (diff <= 20 || diff <= downStep) {
                return Math.min(downStep, Math.max(this.minStep, downStep / 20));
            }
            return downStep;
        }
        if (diff <= 5 || diff <= downStep) {
            return Math.min(downStep, Math.max(this.minStep, downStep / 5));
        }
        return downStep;
    }

    private int getDimStep(int animatedValue, int targetValue, int step) {
        int diff = Math.abs(animatedValue - targetValue);
        float scale = (diff - step) / diff;
        if (step > 0) {
            return Math.max(this.minStep, (int) (step * scale));
        }
        return 10;
    }

    private int getAutoStep(int animatedValue, int targetValue, int step) {
        if (targetValue >= animatedValue) {
            return getAutoUpStep(animatedValue, targetValue, step);
        }
        int step2 = getAutoDownStep(animatedValue, targetValue);
        return step2;
    }

    private int getAutoUpStep(int animatedLcm, int targetLcm, int step) {
        if (!SensorConfig.supportNit()) {
            return step;
        }
        double animatedNit = SensorConfig.lcm2nit(animatedLcm);
        int nextLcm = SensorConfig.nit2Lcm(step + animatedNit);
        return Math.abs(nextLcm - animatedLcm);
    }

    private int getAutoDownStep(int animatedLcm, int targetLcm) {
        int pos = getAutoDownBrPos(animatedLcm);
        if (pos == -1) {
            return 2;
        }
        int step = this.mRampConfig.downStep.get(pos).intValue();
        return step;
    }

    private int getAutoDownBrPos(int lcm) {
        for (int i = 0; i < this.mRampConfig.downPoint.size(); i++) {
            if (lcm > this.mRampConfig.downPoint.get(i).intValue() && i < this.mRampConfig.downStep.size() && i < this.mRampConfig.downSec.size()) {
                return i;
            }
        }
        return -1;
    }

    private void setMinStep() {
        if (SensorConfig.maxLcmBrightness() == MAX_SMOOTH_BRIGHTNESS) {
            this.minStep = 8;
        } else {
            this.minStep = 1;
        }
    }

    public void setDeviceState(int deviceState) {
        if (deviceState == 1) {
            this.mRampConfig = RampConfigUnfold.getInstance();
        } else {
            this.mRampConfig = RampConfigDefault.getInstance();
        }
        setMinStep();
    }
}
