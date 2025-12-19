package com.android.server.display.sensor.nit.step;

import com.android.server.display.sensor.RampConfig;
import com.android.server.display.sensor.nit.animate.RampAnimatorNitImpl;
import com.vivo.sensor.brightness.info.BrightnessInfo;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.implement.SensorConfig;

/* loaded from: classes.dex */
public class QuickStep {
    private RampAnimatorNitImpl mAnimateNit;
    private float mQuickSlope = 0.0f;
    private float mQuickInit = 0.0f;
    private float mQuickInterval = -1.0f;
    private int mQuickTotalTime = 1;

    public QuickStep(RampAnimatorNitImpl animateNit) {
        this.mAnimateNit = null;
        this.mAnimateNit = animateNit;
    }

    public void calcLcmQuickStep(float currentNit, float targetNit) {
        double startNit = SensorConfig.nitFloat2Nit(currentNit);
        double endNit = SensorConfig.nitFloat2Nit(targetNit);
        float initialLevel = (float) (Math.log(startNit) / Math.log(2.0d));
        float targetLevel = (float) (Math.log(endNit) / Math.log(2.0d));
        SElog.i(this.mAnimateNit.getTag(), "calcLcmQuickStep initialLevel = " + initialLevel + " targetLevel = " + targetLevel);
        setQuickTotalTime(startNit, endNit);
        this.mQuickSlope = (targetLevel - initialLevel) / this.mQuickTotalTime;
        this.mQuickInit = initialLevel;
        this.mQuickInterval = -1.0f;
        SElog.i(this.mAnimateNit.getTag(), "calcLcmQuickStep mQuickSlope = " + this.mQuickSlope + " mQuickInit = " + this.mQuickInit);
    }

    private void setQuickTotalTime(double startNit, double endNit) {
        double time;
        RampConfig rampConfig = this.mAnimateNit.getRampConfig();
        this.mQuickTotalTime = rampConfig.quickUpTotalTime;
        if (startNit > endNit) {
            int m = 0;
            while (m < rampConfig.quickNitPoint.size() && startNit <= rampConfig.quickNitPoint.get(m).floatValue()) {
                m++;
            }
            int n = m;
            while (n < rampConfig.quickNitPoint.size() && endNit <= rampConfig.quickNitPoint.get(n).floatValue()) {
                n++;
            }
            double time2 = 0.0d;
            double start = m > 0 ? rampConfig.quickNitPoint.get(m - 1).floatValue() : SensorConfig.nitFloat2Nit(1.0f);
            double end = n < rampConfig.quickNitPoint.size() ? rampConfig.quickNitPoint.get(n).floatValue() : 0.0d;
            if (n - m > 1) {
                for (int k = m + 1; k < n; k++) {
                    time2 += rampConfig.quickDownTime.get(k).intValue();
                }
                time = time2 + ((rampConfig.quickDownTime.get(m).intValue() * (startNit - rampConfig.quickNitPoint.get(m).floatValue())) / (start - rampConfig.quickNitPoint.get(m).floatValue())) + ((rampConfig.quickDownTime.get(n).intValue() * (rampConfig.quickNitPoint.get(n - 1).floatValue() - endNit)) / (rampConfig.quickNitPoint.get(n - 1).floatValue() - end));
            } else if (n - m == 1) {
                double time3 = 0.0d + ((rampConfig.quickDownTime.get(m).intValue() * (startNit - rampConfig.quickNitPoint.get(m).floatValue())) / (start - rampConfig.quickNitPoint.get(m).floatValue()));
                time = time3 + ((rampConfig.quickDownTime.get(n).intValue() * (rampConfig.quickNitPoint.get(n - 1).floatValue() - endNit)) / (rampConfig.quickNitPoint.get(n - 1).floatValue() - end));
            } else {
                time = (rampConfig.quickDownTime.get(m).intValue() * (startNit - endNit)) / (start - end);
            }
            this.mQuickTotalTime = (int) time;
            if (this.mQuickTotalTime <= 0) {
                this.mQuickTotalTime = 1;
            }
            SElog.i(this.mAnimateNit.getTag(), "setQuickTotalTime start = " + m + " end = " + n + " mQuickTotalTime = " + this.mQuickTotalTime);
        }
    }

    public int getQuickTotalTime() {
        return this.mQuickTotalTime;
    }

    public float getLcmQuickStep(float animateNit) {
        if (this.mQuickInterval < 0.0f) {
            this.mQuickInterval = 0.0f;
        }
        float interval = 1000.0f / BrightnessInfo.getDisplayRefreshRate();
        this.mQuickInterval += interval;
        float currentLevel = (this.mQuickSlope * this.mQuickInterval) + this.mQuickInit;
        float currentNit = (float) Math.pow(2.0d, currentLevel);
        float step = Math.abs(animateNit - SensorConfig.nit2NitFloat(currentNit));
        if (BrightnessInfo.getSensorLogDebug() == 1) {
            SElog.i(this.mAnimateNit.getTag(), "getLcmQuickStep mQuickInterval = " + this.mQuickInterval + " interval = " + interval + " currentLevel = " + currentLevel + " currentNit = " + currentNit + " step = " + step);
        }
        return step;
    }

    public float calcApparentQuickStep(float currentNit, float targetNit) {
        int totalCount = (this.mQuickTotalTime * this.mAnimateNit.getInitDisplayRefreshRate()) / 1000;
        if (totalCount <= 0) {
            totalCount = 1;
        }
        float deltaNit = Math.abs(targetNit - currentNit);
        float step = deltaNit / totalCount;
        SElog.i(this.mAnimateNit.getTag(), "calcApparentQuickStep step = " + step + ", targetNit " + targetNit + ", currentNit " + currentNit);
        return step;
    }
}
