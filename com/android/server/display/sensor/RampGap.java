package com.android.server.display.sensor;

import android.os.SystemClock;
import com.vivo.sensor.implement.SensorConfig;
import java.util.Vector;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class RampGap {
    private static final int DEVICE_STATE_UNFOLD = 1;
    private static final String TAG = "VRampAnimator";
    private static final RampGap instance = new RampGap();
    private RampConfig mRampConfig = RampConfigDefault.getInstance();

    public static RampGap getInstance() {
        return instance;
    }

    private RampGap() {
    }

    public int getRampGap(int rate, int animatedValue, int targetValue, int gap, int step) {
        if (rate == this.mRampConfig.pemRate) {
            return getPemGap(animatedValue, targetValue, gap);
        }
        if (rate == 200) {
            return getQuickGap(animatedValue, targetValue);
        }
        if (rate == 600) {
            return getDimGap(animatedValue, targetValue);
        }
        if (rate == 550) {
            return getWindowGap(animatedValue, targetValue, gap);
        }
        return getAutoGap(animatedValue, targetValue, step, gap);
    }

    private int getPemGap(int animatedValue, int targetValue, int gap) {
        return gap;
    }

    private int getQuickGap(int animatedValue, int targetValue) {
        if (targetValue >= animatedValue) {
            int gap = getQuickUpGap(animatedValue, targetValue);
            return gap;
        }
        int gap2 = getQuickDownGap(animatedValue, targetValue);
        return gap2;
    }

    private int getQuickUpGap(int animatedValue, int targetValue) {
        if (animatedValue >= this.mRampConfig.quickPoint.get(0).intValue()) {
            int gap = this.mRampConfig.quickUpGap.get(2).intValue();
            return gap;
        }
        if (animatedValue >= this.mRampConfig.quickPoint.get(2).intValue()) {
            int gap2 = this.mRampConfig.quickUpGap.get(1).intValue();
            return gap2;
        }
        if (animatedValue < this.mRampConfig.quickPoint.get(3).intValue()) {
            return 0;
        }
        int gap3 = this.mRampConfig.quickUpGap.get(0).intValue();
        return gap3;
    }

    private int getQuickDownGap(int animatedValue, int targetValue) {
        int gap = 20;
        if (animatedValue >= this.mRampConfig.quickPoint.get(0).intValue()) {
            gap = this.mRampConfig.quickDownGap.get(3).intValue();
        } else if (animatedValue >= this.mRampConfig.quickPoint.get(1).intValue()) {
            gap = this.mRampConfig.quickDownGap.get(2).intValue();
        } else if (animatedValue >= this.mRampConfig.quickPoint.get(2).intValue()) {
            gap = this.mRampConfig.quickDownGap.get(1).intValue();
        } else if (animatedValue >= this.mRampConfig.quickPoint.get(3).intValue()) {
            gap = this.mRampConfig.quickDownGap.get(0).intValue();
        }
        return slowQuickDownGap(animatedValue, targetValue, gap);
    }

    private int slowQuickDownGap(int animatedValue, int targetValue, int gap) {
        int diff = Math.abs(animatedValue - targetValue);
        if (diff <= 20 || diff <= 5) {
            return 40;
        }
        return gap;
    }

    private int getDimGap(int animatedValue, int targetValue) {
        return this.mRampConfig.dimGap.intValue();
    }

    private int getWindowGap(int animatedValue, int targetValue, int gap) {
        return gap;
    }

    private int getAutoGap(int animatedValue, int targetValue, int step, int initGap) {
        if (targetValue >= animatedValue) {
            int gap = getAutoUpGap(animatedValue, targetValue, step);
            return gap;
        }
        int gap2 = getAutoDownGap(animatedValue, targetValue);
        return gap2;
    }

    private int getAutoUpGap(int animatedLcm, int targetLcm, int step) {
        int count;
        double animatedNit = animatedLcm;
        double targetNit = targetLcm;
        int limitCount = 15;
        if (SensorConfig.supportNit()) {
            animatedNit = SensorConfig.lcm2nit(animatedLcm);
            targetNit = SensorConfig.lcm2nit(targetLcm);
            limitCount = this.mRampConfig.upLimitCount.intValue();
        }
        this.mRampConfig.isAnimatingUp = true;
        this.mRampConfig.upStartTs = SystemClock.elapsedRealtime();
        long deltaTs = this.mRampConfig.upEndTs - this.mRampConfig.upStartTs;
        if (deltaTs <= 0 || (count = (int) (Math.abs(targetNit - animatedNit) / step)) <= 0) {
            return 0;
        }
        int upGap = (int) Math.max(50L, Math.min(this.mRampConfig.upTotalTime.intValue() / limitCount, deltaTs / count));
        return upGap;
    }

    private int getAutoDownGap(int animatedLcm, int targetLcm) {
        int downCount;
        int pos = getAutoDownBrPos(animatedLcm);
        int gap = 20;
        if (pos == -1) {
            return 20;
        }
        int downPointLcm = this.mRampConfig.downPoint.get(pos).intValue();
        int deltaLcm = Math.abs(animatedLcm - downPointLcm);
        long currentTs = calcDownBrightnessTs(animatedLcm, this.mRampConfig.downSec.get(pos));
        long downSecTs = calcDownBrightnessTs(downPointLcm, this.mRampConfig.downSec.get(pos));
        long deltaTs = Math.abs(currentTs - downSecTs);
        int step = this.mRampConfig.downStep.get(pos).intValue();
        if (deltaLcm > 0 && (downCount = deltaLcm / step) > 0) {
            gap = (int) (deltaTs / downCount);
        }
        if (animatedLcm > this.mRampConfig.downKeyBr.intValue()) {
            return Math.max(this.mRampConfig.downGap1.intValue(), gap);
        }
        return Math.max(this.mRampConfig.downGap2.intValue(), gap);
    }

    private int getAutoDownBrPos(int lcm) {
        for (int i = 0; i < this.mRampConfig.downPoint.size(); i++) {
            if (lcm > this.mRampConfig.downPoint.get(i).intValue() && i < this.mRampConfig.downStep.size() && i < this.mRampConfig.downSec.size()) {
                return i;
            }
        }
        VSlog.i(TAG, "downPoint.size = " + this.mRampConfig.downPoint.size() + "; downStep.size = " + this.mRampConfig.downStep.size() + "; downSec = " + this.mRampConfig.downSec.size());
        return -1;
    }

    private long calcDownBrightnessTs(int brightness, Vector<Double> v) {
        long ts = 0;
        if (v == null) {
            return 0L;
        }
        if (v.size() > 0) {
            int count = v.size() - 1;
            for (int i = 0; i < v.size(); i++) {
                ts += (long) (v.get(i).doubleValue() * Math.pow(brightness, count));
                count--;
            }
        }
        return ts;
    }

    public void setDeviceState(int deviceState) {
        if (deviceState == 1) {
            this.mRampConfig = RampConfigUnfold.getInstance();
        } else {
            this.mRampConfig = RampConfigDefault.getInstance();
        }
    }
}
