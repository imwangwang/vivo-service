package com.vivo.services.touchscreen.touchvcd.cache;

import android.util.Pools;
import java.nio.ByteBuffer;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;

/* loaded from: classes.dex */
public class VtsVcdGoodixFwParam extends AbsVtsVcdFwParam {
    private static final Pools.SynchronizedPool<VtsVcdGoodixFwParam> sPool = new Pools.SynchronizedPool<>(20);
    private int mDebugInfo0;
    private int mDebugInfo1;
    private int mDebugInfo10;
    private int mDebugInfo11;
    private int mDebugInfo12;
    private int mDebugInfo13;
    private int mDebugInfo14;
    private int mDebugInfo15;
    private int mDebugInfo16;
    private int mDebugInfo17;
    private int mDebugInfo18;
    private int mDebugInfo19;
    private int mDebugInfo2;
    private int mDebugInfo3;
    private int mDebugInfo4;
    private int mDebugInfo5;
    private int mDebugInfo6;
    private int mDebugInfo7;
    private int mDebugInfo8;
    private int mDebugInfo9;

    private VtsVcdGoodixFwParam() {
    }

    public static AbsVtsVcdFwParam obtain() {
        VtsVcdGoodixFwParam cache = (VtsVcdGoodixFwParam) sPool.acquire();
        return cache != null ? cache : new VtsVcdGoodixFwParam();
    }

    @Override // com.vivo.services.touchscreen.touchvcd.cache.AbsVtsVcdFwParam
    public void recycle() {
        clear();
        sPool.release(this);
    }

    @Override // com.vivo.services.touchscreen.touchvcd.cache.AbsVtsVcdFwParam
    public void clear() {
        this.mDebugInfo0 = -1;
        this.mDebugInfo1 = -1;
        this.mDebugInfo2 = -1;
        this.mDebugInfo3 = -1;
        this.mDebugInfo4 = -1;
        this.mDebugInfo5 = -1;
        this.mDebugInfo6 = -1;
        this.mDebugInfo7 = -1;
        this.mDebugInfo8 = -1;
        this.mDebugInfo9 = -1;
        this.mDebugInfo10 = -1;
        this.mDebugInfo11 = -1;
        this.mDebugInfo12 = -1;
        this.mDebugInfo13 = -1;
        this.mDebugInfo14 = -1;
        this.mDebugInfo15 = -1;
        this.mDebugInfo16 = -1;
        this.mDebugInfo17 = -1;
        this.mDebugInfo18 = -1;
        this.mDebugInfo19 = -1;
    }

    @Override // com.vivo.services.touchscreen.touchvcd.cache.AbsVtsVcdFwParam
    public void fillFwParam(ByteBuffer response) {
        int maxLen = response.getInt();
        int len = response.getInt();
        if (checkBorder(response, maxLen, len, 0)) {
            return;
        }
        this.mDebugInfo0 = response.get() & UnsignedBytes.MAX_VALUE;
        int count = 0 + 1;
        if (checkBorder(response, maxLen, len, count)) {
            return;
        }
        this.mDebugInfo1 = response.get() & UnsignedBytes.MAX_VALUE;
        int count2 = count + 1;
        if (checkBorder(response, maxLen, len, count2)) {
            return;
        }
        this.mDebugInfo2 = response.get() & UnsignedBytes.MAX_VALUE;
        int count3 = count2 + 1;
        if (checkBorder(response, maxLen, len, count3)) {
            return;
        }
        this.mDebugInfo3 = response.get() & UnsignedBytes.MAX_VALUE;
        int count4 = count3 + 1;
        if (checkBorder(response, maxLen, len, count4)) {
            return;
        }
        this.mDebugInfo4 = response.get() & UnsignedBytes.MAX_VALUE;
        int count5 = count4 + 1;
        if (checkBorder(response, maxLen, len, count5)) {
            return;
        }
        this.mDebugInfo5 = response.get() & UnsignedBytes.MAX_VALUE;
        int count6 = count5 + 1;
        if (checkBorder(response, maxLen, len, count6)) {
            return;
        }
        this.mDebugInfo6 = response.get() & UnsignedBytes.MAX_VALUE;
        int count7 = count6 + 1;
        if (checkBorder(response, maxLen, len, count7)) {
            return;
        }
        this.mDebugInfo7 = response.get() & UnsignedBytes.MAX_VALUE;
        int count8 = count7 + 1;
        if (checkBorder(response, maxLen, len, count8)) {
            return;
        }
        this.mDebugInfo8 = response.get() & UnsignedBytes.MAX_VALUE;
        int count9 = count8 + 1;
        if (checkBorder(response, maxLen, len, count9)) {
            return;
        }
        this.mDebugInfo9 = response.get() & UnsignedBytes.MAX_VALUE;
        int count10 = count9 + 1;
        if (checkBorder(response, maxLen, len, count10)) {
            return;
        }
        this.mDebugInfo10 = response.get() & UnsignedBytes.MAX_VALUE;
        int count11 = count10 + 1;
        if (checkBorder(response, maxLen, len, count11)) {
            return;
        }
        this.mDebugInfo11 = response.get() & UnsignedBytes.MAX_VALUE;
        int count12 = count11 + 1;
        if (checkBorder(response, maxLen, len, count12)) {
            return;
        }
        this.mDebugInfo12 = response.get() & UnsignedBytes.MAX_VALUE;
        int count13 = count12 + 1;
        if (checkBorder(response, maxLen, len, count13)) {
            return;
        }
        this.mDebugInfo13 = response.get() & UnsignedBytes.MAX_VALUE;
        int count14 = count13 + 1;
        if (checkBorder(response, maxLen, len, count14)) {
            return;
        }
        this.mDebugInfo14 = response.get() & UnsignedBytes.MAX_VALUE;
        int count15 = count14 + 1;
        if (checkBorder(response, maxLen, len, count15)) {
            return;
        }
        this.mDebugInfo15 = response.get() & UnsignedBytes.MAX_VALUE;
        int count16 = count15 + 1;
        if (checkBorder(response, maxLen, len, count16)) {
            return;
        }
        this.mDebugInfo16 = response.get() & UnsignedBytes.MAX_VALUE;
        int count17 = count16 + 1;
        if (checkBorder(response, maxLen, len, count17)) {
            return;
        }
        this.mDebugInfo17 = response.get() & UnsignedBytes.MAX_VALUE;
        int count18 = count17 + 1;
        if (checkBorder(response, maxLen, len, count18)) {
            return;
        }
        this.mDebugInfo18 = response.get() & UnsignedBytes.MAX_VALUE;
        int count19 = count18 + 1;
        if (checkBorder(response, maxLen, len, count19)) {
            return;
        }
        this.mDebugInfo19 = response.get() & UnsignedBytes.MAX_VALUE;
        checkBorder(response, maxLen, len, count19 + 1);
    }

    @Override // com.vivo.services.touchscreen.touchvcd.cache.AbsVtsVcdFwParam
    public void initialize(AbsVtsVcdFwParam absFwParam) {
        VtsVcdGoodixFwParam fwParam = (VtsVcdGoodixFwParam) absFwParam;
        this.mDebugInfo0 = fwParam.mDebugInfo0;
        this.mDebugInfo1 = fwParam.mDebugInfo1;
        this.mDebugInfo2 = fwParam.mDebugInfo2;
        this.mDebugInfo3 = fwParam.mDebugInfo3;
        this.mDebugInfo4 = fwParam.mDebugInfo4;
        this.mDebugInfo5 = fwParam.mDebugInfo5;
        this.mDebugInfo6 = fwParam.mDebugInfo6;
        this.mDebugInfo7 = fwParam.mDebugInfo7;
        this.mDebugInfo8 = fwParam.mDebugInfo8;
        this.mDebugInfo9 = fwParam.mDebugInfo9;
        this.mDebugInfo10 = fwParam.mDebugInfo10;
        this.mDebugInfo11 = fwParam.mDebugInfo11;
        this.mDebugInfo12 = fwParam.mDebugInfo12;
        this.mDebugInfo13 = fwParam.mDebugInfo13;
        this.mDebugInfo14 = fwParam.mDebugInfo14;
        this.mDebugInfo15 = fwParam.mDebugInfo15;
        this.mDebugInfo16 = fwParam.mDebugInfo16;
        this.mDebugInfo17 = fwParam.mDebugInfo17;
        this.mDebugInfo18 = fwParam.mDebugInfo18;
        this.mDebugInfo19 = fwParam.mDebugInfo19;
    }

    public int getLowTemperature() {
        return (this.mDebugInfo0 & 64) >> 6;
    }

    public int getBaseError() {
        return (this.mDebugInfo0 & 32) >> 5;
    }

    public int getWaterMode() {
        return (this.mDebugInfo0 & 4) >> 2;
    }

    public int getCharging() {
        return (this.mDebugInfo0 & 2) >> 1;
    }

    public int getFrequency() {
        return (this.mDebugInfo2 & 240) >> 4;
    }

    public int getNoiseValue() {
        return this.mDebugInfo2 & 15;
    }

    public int getBaseUpdateType() {
        return (this.mDebugInfo4 & 240) >> 4;
    }

    public int getBaseUpdateTimes() {
        return this.mDebugInfo4 & 15;
    }

    public int getFilterBox() {
        return this.mDebugInfo7;
    }

    public int getDiffMax() {
        return this.mDebugInfo12;
    }

    public int[] getDebugInfo() {
        int[] info = {this.mDebugInfo0, this.mDebugInfo1, this.mDebugInfo2, this.mDebugInfo3, this.mDebugInfo4, this.mDebugInfo5, this.mDebugInfo6, this.mDebugInfo7, this.mDebugInfo8, this.mDebugInfo9, this.mDebugInfo10, this.mDebugInfo11, this.mDebugInfo12, this.mDebugInfo13, this.mDebugInfo14, this.mDebugInfo15, this.mDebugInfo16, this.mDebugInfo17, this.mDebugInfo18, this.mDebugInfo19};
        return info;
    }
}
