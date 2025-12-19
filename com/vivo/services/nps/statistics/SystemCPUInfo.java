package com.vivo.services.nps.statistics;

import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class SystemCPUInfo extends FwNpsStatsInfo {
    private static final int EXCEPTION_TYPE = 1601;
    private static final int SUB_TYPE = 17;
    private static final String TAG_INFO_KERNEL_CPU = "kernel_cpu";
    private static final String TAG_INFO_TOTAL_CPU = "total_cpu";
    private static final String TAG_INFO_USER_CPU = "user_cpu";
    private static final int VERSION = 1;
    String mKernelCPU;
    String mTotalCPU;
    String mUserCPU;

    public SystemCPUInfo() {
        this.mVersion = 1;
        this.mExceptionSubType = 17;
        this.mExceptionType = EXCEPTION_TYPE;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put(TAG_INFO_TOTAL_CPU, this.mTotalCPU);
        jsonObject.put(TAG_INFO_USER_CPU, this.mUserCPU);
        jsonObject.put(TAG_INFO_KERNEL_CPU, this.mKernelCPU);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "SystemCPUInfo{mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mVersion=" + this.mVersion + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + "', total_cpu=" + this.mTotalCPU + ", user_cpu=" + this.mUserCPU + ", kernel_cpu=" + this.mKernelCPU + '}';
    }
}
