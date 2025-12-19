package com.vivo.services.touchscreen.touchvcd.cache;

import android.util.Pools;
import java.nio.ByteBuffer;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;

/* loaded from: classes.dex */
public class VtsVcdSynaFwParam extends AbsVtsVcdFwParam {
    private int mBLStatus;
    private int mBLerror;
    private int mCharging;
    private int mClumps;
    private int mClumpsExceed;
    private int mFastRelaxCount;
    private int mFingerThreshold;
    private int mFrequencyPoint;
    private int mNoiseState;
    private int mSensingMode;
    private int mTouchId0;
    private int mTouchId1;
    private int mTouchId2;
    private int mTouchId3;
    private int mTransMax;
    private int mTransMin;
    private static final Pools.SynchronizedPool<VtsVcdSynaFwParam> sPool = new Pools.SynchronizedPool<>(20);
    private static String TAG = "VtsVcdSynaFwParam";

    private VtsVcdSynaFwParam() {
    }

    public static AbsVtsVcdFwParam obtain() {
        VtsVcdSynaFwParam cache = (VtsVcdSynaFwParam) sPool.acquire();
        return cache != null ? cache : new VtsVcdSynaFwParam();
    }

    @Override // com.vivo.services.touchscreen.touchvcd.cache.AbsVtsVcdFwParam
    public void recycle() {
        clear();
        sPool.release(this);
    }

    @Override // com.vivo.services.touchscreen.touchvcd.cache.AbsVtsVcdFwParam
    public void clear() {
        this.mFrequencyPoint = -1;
        this.mNoiseState = -1;
        this.mSensingMode = -1;
        this.mCharging = -1;
        this.mTouchId0 = -1;
        this.mTouchId1 = -1;
        this.mTouchId2 = -1;
        this.mTouchId3 = -1;
        this.mClumpsExceed = -1;
        this.mClumps = -1;
        this.mTransMax = -1;
        this.mTransMin = -1;
        this.mFastRelaxCount = -1;
        this.mBLerror = -1;
        this.mBLStatus = -1;
        this.mFingerThreshold = -1;
    }

    @Override // com.vivo.services.touchscreen.touchvcd.cache.AbsVtsVcdFwParam
    public void fillFwParam(ByteBuffer response) {
        int maxLen = response.getInt();
        int len = response.getInt();
        if (checkBorder(response, maxLen, len, 0)) {
            return;
        }
        int value = response.get() & UnsignedBytes.MAX_VALUE;
        int count = 0 + 1;
        if (checkBorder(response, maxLen, len, count)) {
            return;
        }
        int value2 = value | ((response.get() & UnsignedBytes.MAX_VALUE) << 8);
        this.mCharging = value2 / 10000;
        int mold = value2 % 10000;
        this.mSensingMode = mold / 1000;
        int mold2 = mold % 1000;
        this.mNoiseState = mold2 / 100;
        this.mFrequencyPoint = mold2 % 100;
        int count2 = count + 1;
        if (checkBorder(response, maxLen, len, count2)) {
            return;
        }
        int value3 = response.get() & UnsignedBytes.MAX_VALUE;
        int count3 = count2 + 1;
        if (checkBorder(response, maxLen, len, count3)) {
            return;
        }
        int value4 = value3 | ((response.get() & UnsignedBytes.MAX_VALUE) << 8);
        this.mTouchId0 = value4 / 1000;
        int mold3 = value4 % 1000;
        this.mTouchId1 = mold3 / 100;
        int mold4 = mold3 % 100;
        this.mTouchId2 = mold4 / 10;
        this.mTouchId3 = mold4 % 10;
        int count4 = count3 + 1;
        if (checkBorder(response, maxLen, len, count4)) {
            return;
        }
        int value5 = response.get() & UnsignedBytes.MAX_VALUE;
        int count5 = count4 + 1;
        if (checkBorder(response, maxLen, len, count5)) {
            return;
        }
        int value6 = value5 | ((response.get() & UnsignedBytes.MAX_VALUE) << 8);
        this.mClumps = value6 / 100;
        this.mClumpsExceed = value6 % 100;
        int count6 = count5 + 1;
        if (checkBorder(response, maxLen, len, count6)) {
            return;
        }
        int value7 = response.get() & UnsignedBytes.MAX_VALUE;
        int count7 = count6 + 1;
        if (checkBorder(response, maxLen, len, count7)) {
            return;
        }
        this.mTransMax = value7 | ((response.get() & UnsignedBytes.MAX_VALUE) << 8);
        int count8 = count7 + 1;
        if (checkBorder(response, maxLen, len, count8)) {
            return;
        }
        int value8 = response.get() & UnsignedBytes.MAX_VALUE;
        int count9 = count8 + 1;
        if (checkBorder(response, maxLen, len, count9)) {
            return;
        }
        this.mTransMin = value8 | ((response.get() & UnsignedBytes.MAX_VALUE) << 8);
        int count10 = count9 + 1;
        if (checkBorder(response, maxLen, len, count10)) {
            return;
        }
        int value9 = response.get() & UnsignedBytes.MAX_VALUE;
        int count11 = count10 + 1;
        if (checkBorder(response, maxLen, len, count11)) {
            return;
        }
        int value10 = value9 | ((response.get() & UnsignedBytes.MAX_VALUE) << 8);
        this.mBLStatus = value10 / 10000;
        int mold5 = value10 % 10000;
        this.mBLerror = mold5 / 1000;
        this.mFastRelaxCount = mold5 % 1000;
        int count12 = count11 + 1;
        if (checkBorder(response, maxLen, len, count12)) {
            return;
        }
        int value11 = response.get() & UnsignedBytes.MAX_VALUE;
        int count13 = count12 + 1;
        if (checkBorder(response, maxLen, len, count13)) {
            return;
        }
        this.mFingerThreshold = value11 | ((response.get() & UnsignedBytes.MAX_VALUE) << 8);
        checkBorder(response, maxLen, len, count13 + 1);
    }

    @Override // com.vivo.services.touchscreen.touchvcd.cache.AbsVtsVcdFwParam
    public void initialize(AbsVtsVcdFwParam absFwParam) {
        VtsVcdSynaFwParam fwParam = (VtsVcdSynaFwParam) absFwParam;
        this.mFrequencyPoint = fwParam.mFrequencyPoint;
        this.mNoiseState = fwParam.mNoiseState;
        this.mSensingMode = fwParam.mSensingMode;
        this.mCharging = fwParam.mCharging;
        this.mTouchId0 = fwParam.mTouchId0;
        this.mTouchId1 = fwParam.mTouchId1;
        this.mTouchId2 = fwParam.mTouchId2;
        this.mTouchId3 = fwParam.mTouchId3;
        this.mClumpsExceed = fwParam.mClumpsExceed;
        this.mClumps = fwParam.mClumps;
        this.mTransMax = fwParam.mTransMax;
        this.mTransMin = fwParam.mTransMin;
        this.mFastRelaxCount = fwParam.mFastRelaxCount;
        this.mBLerror = fwParam.mBLerror;
        this.mBLStatus = fwParam.mBLStatus;
        this.mFingerThreshold = fwParam.mFingerThreshold;
    }

    public int getFwParam1() {
        return this.mFrequencyPoint;
    }

    public int getFwParam2() {
        return this.mNoiseState;
    }

    public int getFwParam3() {
        return this.mSensingMode;
    }

    public int getFwParam4() {
        return this.mCharging;
    }

    public int getFwParam5() {
        return this.mTouchId0;
    }

    public int getFwParam6() {
        return this.mTouchId1;
    }

    public int getFwParam7() {
        return this.mTouchId2;
    }

    public int getFwParam8() {
        return this.mTouchId3;
    }

    public int getFwParam9() {
        return this.mClumpsExceed;
    }

    public int getFwParam10() {
        return this.mClumps;
    }

    public int getFwParam11() {
        return this.mTransMax;
    }

    public int getFwParam12() {
        return this.mTransMin;
    }

    public int getFwParam13() {
        return this.mFastRelaxCount;
    }

    public int getFwParam14() {
        return this.mBLerror;
    }

    public int getFwParam15() {
        return this.mBLStatus;
    }

    public int getFwParam16() {
        return this.mFingerThreshold;
    }

    public int[] getSecondPart() {
        int[] secondPard = {getFwParam1(), getFwParam2(), getFwParam3(), getFwParam4(), getFwParam5(), getFwParam6(), getFwParam7(), getFwParam8(), getFwParam9(), getFwParam10(), getFwParam11(), getFwParam12(), getFwParam13(), getFwParam14(), getFwParam15(), getFwParam16()};
        return secondPard;
    }
}
