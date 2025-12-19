package com.android.server.display.sensor.nit.step;

import com.android.server.display.sensor.RampConfig;
import com.android.server.display.sensor.nit.animate.RampAnimatorNitImpl;
import com.vivo.sensor.brightness.info.BrightnessInfo;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.implement.SensorConfig;
import java.util.ArrayList;
import java.util.Vector;

/* loaded from: classes.dex */
public class SmoothStep {
    private RampAnimatorNitImpl mAnimateNit;
    private float mSmoothSlope = 0.0f;
    private float mSmoothInit = 0.0f;
    private float mSmoothInterval = -1.0f;
    private int mSmoothTotalTime = 0;
    private Vector<Float> mSectionSlope = new Vector<>();
    private Vector<Float> mSectionInitialLevel = new Vector<>();
    private ArrayList<Float> mSectionTime = new ArrayList<>();
    private boolean mDescSmoothSection = false;
    private float mSmoothSectionTotalTime = 0.0f;

    public SmoothStep(RampAnimatorNitImpl animateNit) {
        this.mAnimateNit = null;
        this.mAnimateNit = animateNit;
    }

    public void calcSmoothStep(float currentNit, float targetNit, int rate) {
        if (calcSmoothSectionStep(SensorConfig.nitFloat2Nit(currentNit), SensorConfig.nitFloat2Nit(targetNit), rate)) {
            this.mSmoothInterval = -1.0f;
            this.mSmoothTotalTime = (int) this.mSmoothSectionTotalTime;
            return;
        }
        float initialLevel = (float) (Math.log(SensorConfig.nitFloat2Nit(currentNit)) / Math.log(2.0d));
        float targetLevel = (float) (Math.log(SensorConfig.nitFloat2Nit(targetNit)) / Math.log(2.0d));
        RampConfig rampConfig = this.mAnimateNit.getRampConfig();
        if (currentNit < targetNit && rate != rampConfig.slowRate) {
            initialLevel = (float) Math.pow(2.0d, SensorConfig.nitFloat2Nit(currentNit) / rampConfig.dragUpRadio.intValue());
            targetLevel = (float) Math.pow(2.0d, SensorConfig.nitFloat2Nit(targetNit) / rampConfig.dragUpRadio.intValue());
        }
        SElog.d(this.mAnimateNit.getTag(), "calcSmoothStep initialLevel = " + initialLevel + " targetLevel = " + targetLevel + " targetNit = " + SensorConfig.nitFloat2Nit(targetNit));
        int total = getSmoothTotalTime(rampConfig, currentNit, rate);
        this.mSmoothSlope = (targetLevel - initialLevel) / total;
        this.mSmoothInit = initialLevel;
        this.mSmoothTotalTime = total;
        this.mSmoothInterval = -1.0f;
        SElog.d(this.mAnimateNit.getTag(), "calcSmoothStep mSmoothSlope = " + this.mSmoothSlope + " mSmoothInit = " + this.mSmoothInit);
    }

    private int getSmoothTotalTime(RampConfig rampConfig, float currentNit, int rate) {
        int total = rate == rampConfig.dimRate ? rampConfig.dimTotalTime : 1200;
        if (BrightnessInfo.isSurpportVivoSmoothBrightness()) {
            if (rate == rampConfig.dimRate) {
                total = rampConfig.dimSmoothTotalTime;
            }
            if (rate == rampConfig.smoothRate) {
                total = rampConfig.dragTotalTime;
            }
        }
        if (rate == rampConfig.slowRate) {
            int total2 = rampConfig.upTotalTime.intValue();
            if (SensorConfig.isRiderMode()) {
                total2 = rampConfig.riderModeUpTotalTime.intValue();
            }
            float maxNormalNitFloat = SensorConfig.getMaxNormalNitFloat();
            if (maxNormalNitFloat > 0.0f && currentNit >= maxNormalNitFloat) {
                return rampConfig.hbmTotalTime.intValue();
            }
            return total2;
        }
        return total;
    }

    private boolean calcSmoothSectionStep(double currentNit, double targetNit, int rate) {
        this.mSectionSlope.clear();
        this.mSectionInitialLevel.clear();
        this.mSectionTime.clear();
        this.mDescSmoothSection = false;
        if (BrightnessInfo.isSurpportVivoSmoothBrightness()) {
            RampConfig rampConfig = this.mAnimateNit.getRampConfig();
            if (rate == rampConfig.dimRate && !rampConfig.dimSmoothNitPoint.isEmpty() && rampConfig.dimSmoothTime.size() == rampConfig.dimSmoothNitPoint.size() + 1) {
                calcSmoothSectionSlope(currentNit, targetNit, rampConfig.dimSmoothNitPoint, rampConfig.dimSmoothTime);
                return true;
            }
            if (rate == rampConfig.smoothRate && !rampConfig.dragSmoothNitPoint.isEmpty() && rampConfig.dragSmoothTime.size() == rampConfig.dragSmoothNitPoint.size() + 1) {
                calcSmoothSectionSlope(currentNit, targetNit, rampConfig.dragSmoothNitPoint, rampConfig.dragSmoothTime);
                return true;
            }
            if (rate == rampConfig.slowRate && !rampConfig.upSmoothNitPoint.isEmpty() && rampConfig.upSmoothTime.size() == rampConfig.upSmoothNitPoint.size() + 1) {
                calcSmoothSectionSlope(currentNit, targetNit, rampConfig.upSmoothNitPoint, rampConfig.upSmoothTime);
                return true;
            }
        }
        return false;
    }

    private void calcSmoothSectionSlope(double currentNit, double targetNit, Vector<Float> smoothNitPoint, Vector<Integer> smoothTime) {
        int m = 0;
        while (m < smoothNitPoint.size()) {
            if (smoothNitPoint.get(m).floatValue() > (currentNit < targetNit ? currentNit : targetNit)) {
                break;
            } else {
                m++;
            }
        }
        int n = m;
        while (n < smoothNitPoint.size()) {
            if ((currentNit < targetNit ? targetNit : currentNit) < smoothNitPoint.get(n).floatValue()) {
                break;
            } else {
                n++;
            }
        }
        this.mSmoothSectionTotalTime = 0.0f;
        if (currentNit < targetNit) {
            int k = 0;
            while (k < smoothTime.size()) {
                boolean needCalcSlopeAndTime = k >= m && k <= n;
                calcSlopeAndTime(currentNit, targetNit, smoothNitPoint, smoothTime, k, needCalcSlopeAndTime);
                k++;
            }
            return;
        }
        int k2 = smoothTime.size() - 1;
        while (k2 >= 0) {
            boolean needCalcSlopeAndTime2 = k2 >= m && k2 <= n;
            calcSlopeAndTime(currentNit, targetNit, smoothNitPoint, smoothTime, k2, needCalcSlopeAndTime2);
            k2--;
        }
    }

    private void calcSlopeAndTime(double currentNit, double targetNit, Vector<Float> smoothNitPoint, Vector<Integer> smoothTime, int index, boolean needCalcSlopeAndTime) {
        double dFloatValue;
        float initialLevel;
        float targetLevel;
        if (needCalcSlopeAndTime) {
            double startNit = currentNit < targetNit ? currentNit : targetNit;
            double endNit = currentNit < targetNit ? targetNit : currentNit;
            if ((index < 1 ? 2.0f : smoothNitPoint.get(index - 1).floatValue()) < startNit) {
                dFloatValue = startNit;
            } else {
                dFloatValue = index >= 1 ? smoothNitPoint.get(index - 1).floatValue() : 2.0f;
            }
            float initialLevel2 = (float) (Math.log(dFloatValue) / Math.log(2.0d));
            float targetLevel2 = (float) (Math.log((index >= smoothNitPoint.size() ? SensorConfig.nitFloat2Nit(1.0f) : (double) smoothNitPoint.get(index).floatValue()) > endNit ? endNit : index >= smoothNitPoint.size() ? SensorConfig.nitFloat2Nit(1.0f) : smoothNitPoint.get(index).floatValue()) / Math.log(2.0d));
            if (currentNit < targetNit) {
                initialLevel = initialLevel2;
                targetLevel = targetLevel2;
            } else {
                initialLevel = targetLevel2;
                targetLevel = initialLevel2;
            }
            float time = getSmoothSectionTime(initialLevel, targetLevel, smoothNitPoint, smoothTime, index);
            float slope = (targetLevel - initialLevel) / time;
            this.mSmoothSectionTotalTime += time;
            addScetionVector(slope, initialLevel, this.mSmoothSectionTotalTime);
            SElog.d(this.mAnimateNit.getTag(), "calcSmoothSectionSlope slope = " + slope + " initialLevel = " + initialLevel + " targetLevel = " + targetLevel + " index = " + index + " mSmoothSectionTotalTime = " + this.mSmoothSectionTotalTime);
            return;
        }
        addScetionVector(0.0f, 0.0f, 0.0f);
    }

    private float getSmoothSectionTime(float initialLevel, float targetLevel, Vector<Float> smoothNitPoint, Vector<Integer> smoothTime, int index) {
        float start = (float) (Math.log(index < 1 ? 2.0d : smoothNitPoint.get(index - 1).floatValue()) / Math.log(2.0d));
        float end = (float) (Math.log(index >= smoothNitPoint.size() ? SensorConfig.nitFloat2Nit(1.0f) : smoothNitPoint.get(index).floatValue()) / Math.log(2.0d));
        float time = ((targetLevel - initialLevel) / (end - start)) * smoothTime.get(index).intValue();
        if (initialLevel > targetLevel) {
            float time2 = ((initialLevel - targetLevel) / (end - start)) * smoothTime.get(index).intValue();
            return time2;
        }
        return time;
    }

    private void addScetionVector(float slope, float initialLevel, float time) {
        this.mSectionSlope.add(Float.valueOf(slope));
        this.mSectionInitialLevel.add(Float.valueOf(initialLevel));
        this.mSectionTime.add(Float.valueOf(time));
    }

    public int getSmoothTotalTime() {
        return this.mSmoothTotalTime;
    }

    public float getSmoothStep(float animateNit, int rate) {
        if (this.mSmoothInterval < 0.0f) {
            this.mSmoothInterval = 0.0f;
        }
        float interval = 1000.0f / BrightnessInfo.getDisplayRefreshRate();
        this.mSmoothInterval += interval;
        if (!this.mSectionSlope.isEmpty()) {
            return getSmoothSectionStep(animateNit);
        }
        float currentLevel = (this.mSmoothSlope * this.mSmoothInterval) + this.mSmoothInit;
        float currentNit = (float) Math.pow(2.0d, currentLevel);
        if (rate != this.mAnimateNit.getRampConfig().slowRate && this.mSmoothSlope > 0.0f) {
            currentNit = (float) ((this.mAnimateNit.getRampConfig().dragUpRadio.intValue() * Math.log(currentLevel)) / Math.log(2.0d));
        }
        float step = Math.abs(animateNit - SensorConfig.nit2NitFloat(currentNit));
        if (BrightnessInfo.getSensorLogDebug() == 1) {
            SElog.d(this.mAnimateNit.getTag(), "getSmoothStep mSmoothInterval = " + this.mSmoothInterval + " interval = " + interval + " currentLevel = " + currentLevel + " currentNit = " + currentNit + " step = " + step);
        }
        return step;
    }

    public float getSmoothSectionStep(float animateNit) {
        float currentLevel = 0.0f;
        if (this.mDescSmoothSection) {
            int index = this.mSectionTime.size() - 1;
            while (index >= 0 && this.mSectionTime.get(index).floatValue() <= this.mSmoothInterval) {
                index--;
            }
            if (index >= 0) {
                currentLevel = (this.mSectionSlope.get(index).floatValue() * (this.mSmoothInterval - (index < this.mSectionTime.size() - 1 ? this.mSectionTime.get(index + 1).floatValue() : 0.0f))) + this.mSectionInitialLevel.get(index).floatValue();
            }
        } else {
            int index2 = 0;
            while (index2 < this.mSectionTime.size() && this.mSectionTime.get(index2).floatValue() <= this.mSmoothInterval) {
                index2++;
            }
            if (index2 < this.mSectionTime.size()) {
                currentLevel = (this.mSectionSlope.get(index2).floatValue() * (this.mSmoothInterval - (index2 > 0 ? this.mSectionTime.get(index2 - 1).floatValue() : 0.0f))) + this.mSectionInitialLevel.get(index2).floatValue();
            }
        }
        float currentNit = (float) Math.pow(2.0d, currentLevel);
        SensorConfig.nit2NitFloat(currentNit);
        float step = Math.abs(animateNit - SensorConfig.nit2NitFloat(currentNit));
        if (BrightnessInfo.getSensorLogDebug() == 1) {
            SElog.d(this.mAnimateNit.getTag(), "getSmoothSectionStep mSmoothInterval = " + this.mSmoothInterval + " currentLevel = " + currentLevel + " currentNit = " + currentNit + " step = " + step);
        }
        return step;
    }

    public float calcAutoUpApparentStep(float currentNit, float targetNit, float curRealBrightness, boolean slowDown, double totalTime) {
        float deltaNit = Math.abs(targetNit - currentNit);
        RampConfig rampConfig = this.mAnimateNit.getRampConfig();
        int deltaTs = rampConfig.upTotalTime.intValue();
        if (!rampConfig.upSmoothNitPoint.isEmpty() && rampConfig.upSmoothTime.size() == rampConfig.upSmoothNitPoint.size() + 1) {
            deltaTs = (int) this.mSmoothSectionTotalTime;
        }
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
