package com.vivo.services.touchscreen.touchvcd.cache;

import android.util.Pools;
import java.nio.ByteBuffer;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;

/* loaded from: classes.dex */
public class VtsVcdStFwParam extends AbsVtsVcdFwParam {
    private static final Pools.SynchronizedPool<VtsVcdStFwParam> sPool = new Pools.SynchronizedPool<>(20);
    private int mEvtleft;
    private int mHighReportRate;
    private int mNoiseMode;
    private int mPeakStrength;
    private int mTouchType;

    private VtsVcdStFwParam() {
    }

    public static AbsVtsVcdFwParam obtain() {
        VtsVcdStFwParam cache = (VtsVcdStFwParam) sPool.acquire();
        return cache != null ? cache : new VtsVcdStFwParam();
    }

    @Override // com.vivo.services.touchscreen.touchvcd.cache.AbsVtsVcdFwParam
    public void recycle() {
        clear();
        sPool.release(this);
    }

    @Override // com.vivo.services.touchscreen.touchvcd.cache.AbsVtsVcdFwParam
    public void clear() {
        this.mTouchType = -1;
        this.mPeakStrength = -1;
        this.mHighReportRate = -1;
        this.mNoiseMode = -1;
        this.mEvtleft = -1;
    }

    @Override // com.vivo.services.touchscreen.touchvcd.cache.AbsVtsVcdFwParam
    public void fillFwParam(ByteBuffer response) {
        int maxLen = response.getInt();
        int len = response.getInt();
        if (checkBorder(response, maxLen, len, 0)) {
            return;
        }
        int value = response.get() & 255;
        int count = 0 + 1;
        if (checkBorder(response, maxLen, len, count)) {
            return;
        }
        int value2 = response.get() & UnsignedBytes.MAX_VALUE;
        this.mTouchType = value2 & 15;
        int count2 = count + 1;
        if (checkBorder(response, maxLen, len, count2)) {
            return;
        }
        int value3 = response.get() & 255;
        int count3 = count2 + 1;
        if (checkBorder(response, maxLen, len, count3)) {
            return;
        }
        int value4 = response.get() & 255;
        int count4 = count3 + 1;
        if (checkBorder(response, maxLen, len, count4)) {
            return;
        }
        int value5 = response.get() & 255;
        int count5 = count4 + 1;
        if (checkBorder(response, maxLen, len, count5)) {
            return;
        }
        int value6 = response.get() & UnsignedBytes.MAX_VALUE;
        int count6 = count5 + 1;
        if (checkBorder(response, maxLen, len, count6)) {
            return;
        }
        this.mPeakStrength = ((response.get() & UnsignedBytes.MAX_VALUE) << 8) | value6;
        int count7 = count6 + 1;
        if (checkBorder(response, maxLen, len, count7)) {
            return;
        }
        int value7 = response.get() & UnsignedBytes.MAX_VALUE;
        this.mHighReportRate = (value7 & 128) >> 7;
        this.mNoiseMode = (value7 & 64) >> 6;
        this.mEvtleft = value7 & 63;
        checkBorder(response, maxLen, len, count7 + 1);
    }

    @Override // com.vivo.services.touchscreen.touchvcd.cache.AbsVtsVcdFwParam
    public void initialize(AbsVtsVcdFwParam absFwParam) {
        VtsVcdStFwParam fwParam = (VtsVcdStFwParam) absFwParam;
        this.mTouchType = fwParam.mTouchType;
        this.mPeakStrength = fwParam.mPeakStrength;
        this.mHighReportRate = fwParam.mHighReportRate;
        this.mNoiseMode = fwParam.mNoiseMode;
        this.mEvtleft = fwParam.mEvtleft;
    }

    public int getFwParam1() {
        return this.mTouchType;
    }

    public int getFwParam2() {
        return this.mPeakStrength;
    }

    public int getFwParam3() {
        return this.mHighReportRate;
    }

    public int getFwParam4() {
        return this.mNoiseMode;
    }

    public int getFwParam5() {
        return this.mEvtleft;
    }

    public int[] getSecondPart() {
        int[] secondPard = {getFwParam1(), getFwParam2(), getFwParam3(), getFwParam4(), getFwParam5()};
        return secondPard;
    }
}
