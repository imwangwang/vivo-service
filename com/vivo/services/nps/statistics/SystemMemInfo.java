package com.vivo.services.nps.statistics;

import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class SystemMemInfo extends FwNpsStatsInfo {
    private static final int EXCEPTION_TYPE = 1501;
    private static final int SUB_TYPE = 16;
    private static final String TAG_INFO_SYSTEM_MEM = "system_mem";
    private static final String TAG_INFO_ZYGOTE64_MEM1 = "zygote64_mem1";
    private static final String TAG_INFO_ZYGOTE64_MEM2 = "zygote64_mem2";
    private static final String TAG_INFO_ZYGOTE_MEM = "zygote_mem";
    private static final int VERSION = 1;
    String mSystemMem;
    String mZygote64MemFirst;
    String mZygote64MemSecond;
    String mZygoteMem;

    public SystemMemInfo() {
        this.mVersion = 1;
        this.mExceptionSubType = 16;
        this.mExceptionType = 1501;
    }

    public void setZygote64Mem(String zygote64Mem, int i) {
        if (i == 0) {
            this.mZygote64MemFirst = zygote64Mem;
        } else if (i == 1) {
            this.mZygote64MemSecond = zygote64Mem;
        }
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put(TAG_INFO_SYSTEM_MEM, this.mSystemMem);
        jsonObject.put(TAG_INFO_ZYGOTE_MEM, this.mZygoteMem);
        jsonObject.put(TAG_INFO_ZYGOTE64_MEM1, this.mZygote64MemFirst);
        jsonObject.put(TAG_INFO_ZYGOTE64_MEM2, this.mZygote64MemSecond);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "SystemMemInfo{mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mVersion=" + this.mVersion + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + "', system_mem=" + this.mSystemMem + ", zygote_mem=" + this.mZygoteMem + ", zygote64_mem1=" + this.mZygote64MemFirst + ", zygote64_mem2=" + this.mZygote64MemSecond + '}';
    }
}
