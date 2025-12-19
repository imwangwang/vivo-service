package com.vivo.services.nps.statistics;

import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class HeapSizeTooBigExceptionInfo extends FwNpsStatsInfo {
    private static final int EXCEPTION_TYPE = 1101;
    private static final int SUB_TYPE = 12;
    private static final String TAG_EXCEPTION_HEAP_SIZE = "heap_size";
    private static final int VERSION = 2;
    private String mHeapSize;

    public HeapSizeTooBigExceptionInfo() {
        this.mVersion = 2;
        this.mExceptionSubType = 12;
        this.mExceptionType = EXCEPTION_TYPE;
    }

    public void setHeapSize(String size) {
        this.mHeapSize = size;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put(TAG_EXCEPTION_HEAP_SIZE, this.mHeapSize);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "HeapSizeTooBigExceptionInfo{mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mVersion=" + this.mVersion + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + "', mHeapSize='" + this.mHeapSize + "'}";
    }
}
