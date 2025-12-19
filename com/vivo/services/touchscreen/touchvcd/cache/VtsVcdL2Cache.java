package com.vivo.services.touchscreen.touchvcd.cache;

import android.util.Pools;

/* loaded from: classes.dex */
public class VtsVcdL2Cache {
    private static final Pools.SynchronizedPool<VtsVcdL2Cache> sPool = new Pools.SynchronizedPool<>(10);
    private int mChargingDuration = 0;
    private int mWaterModeTimes = 0;
    private int mWaterModeDuration = 0;
    private int mMaxNoiseValue = 0;
    private int mAverageNoiseValue = 0;
    private int mBaseErrorTimes = 0;
    private int mLowTemperatureTimes = 0;
    private int mHoppingFrequencyTimes = 0;
    private int mFilterBoxTimes = 0;
    private int mBaseUpdateTimes = 0;
    private int mTotalNoiseValue = 0;
    private int mParseCount = 0;
    private int mOldFrequency = 0;
    private long mLastWaterTime = 0;
    private long mLastChargingTime = 0;

    private VtsVcdL2Cache() {
    }

    public static VtsVcdL2Cache obtain() {
        VtsVcdL2Cache cache = (VtsVcdL2Cache) sPool.acquire();
        return cache != null ? cache : new VtsVcdL2Cache();
    }

    public void recycle() {
        clear();
        sPool.release(this);
    }

    private void clear() {
        this.mChargingDuration = 0;
        this.mWaterModeTimes = 0;
        this.mWaterModeDuration = 0;
        this.mMaxNoiseValue = 0;
        this.mAverageNoiseValue = 0;
        this.mBaseErrorTimes = 0;
        this.mLowTemperatureTimes = 0;
        this.mHoppingFrequencyTimes = 0;
        this.mFilterBoxTimes = 0;
        this.mBaseUpdateTimes = 0;
        this.mTotalNoiseValue = 0;
        this.mParseCount = 0;
        this.mOldFrequency = 0;
        this.mLastWaterTime = 0L;
        this.mLastChargingTime = 0L;
    }

    public void updateFirmwareInfo(VtsVcdL1Cache vcdL1Cache) {
        this.mParseCount++;
        if (vcdL1Cache.getWaterMode() > 0) {
            this.mWaterModeTimes++;
            long tmpCurrentWaterTime = System.currentTimeMillis();
            if (this.mLastWaterTime != 0) {
                this.mWaterModeDuration = (int) (this.mWaterModeDuration + (tmpCurrentWaterTime - this.mLastWaterTime));
            }
            this.mLastWaterTime = tmpCurrentWaterTime;
        } else if (this.mLastWaterTime > 0) {
            this.mWaterModeDuration = (int) (this.mWaterModeDuration + (System.currentTimeMillis() - this.mLastWaterTime));
            this.mLastWaterTime = 0L;
        }
        this.mTotalNoiseValue += vcdL1Cache.getNoiseValue();
        if (vcdL1Cache.getNoiseValue() > this.mMaxNoiseValue) {
            this.mMaxNoiseValue = vcdL1Cache.getNoiseValue();
        }
        if (this.mParseCount > 0) {
            this.mAverageNoiseValue = this.mTotalNoiseValue / this.mParseCount;
        }
        if (vcdL1Cache.getBaseError() > 0) {
            this.mBaseErrorTimes++;
        }
        if (vcdL1Cache.getLowTemperature() > 0) {
            this.mLowTemperatureTimes++;
        }
        if (this.mOldFrequency != vcdL1Cache.getFrequency() && this.mOldFrequency != 0) {
            this.mHoppingFrequencyTimes++;
        }
        this.mOldFrequency = vcdL1Cache.getFrequency();
        this.mFilterBoxTimes += vcdL1Cache.getFilterBox();
        this.mBaseUpdateTimes += vcdL1Cache.getBaseUpdateTimes();
        if (vcdL1Cache.getChargingMode() > 0) {
            long tmpCurrentChargingTime = System.currentTimeMillis();
            if (this.mLastChargingTime != 0) {
                this.mChargingDuration = (int) (this.mChargingDuration + (tmpCurrentChargingTime - this.mLastChargingTime));
            }
            this.mLastChargingTime = tmpCurrentChargingTime;
            return;
        }
        if (this.mLastChargingTime > 0) {
            this.mChargingDuration = (int) (this.mChargingDuration + (System.currentTimeMillis() - this.mLastChargingTime));
            this.mLastChargingTime = 0L;
        }
    }

    public int getChargingDuration() {
        return this.mChargingDuration;
    }

    public int getWaterModeTimes() {
        return this.mWaterModeTimes;
    }

    public int getWaterModeDuration() {
        return this.mWaterModeDuration;
    }

    public int getMaxNoiseValue() {
        return this.mMaxNoiseValue;
    }

    public int getAverageNoiseValue() {
        return this.mAverageNoiseValue;
    }

    public int getBaseErrorTimes() {
        return this.mBaseErrorTimes;
    }

    public int getLowTemperatureTimes() {
        return this.mLowTemperatureTimes;
    }

    public int getHoppingFrequencyTimes() {
        return this.mHoppingFrequencyTimes;
    }

    public int getFilterBoxTimes() {
        return this.mFilterBoxTimes;
    }

    public int getBaseUpdateTimes() {
        return this.mBaseUpdateTimes;
    }
}
