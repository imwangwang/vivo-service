package com.vivo.services.nps.statistics;

import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class WatchdogHungInfo extends FwNpsStatsInfo {
    private static final int EXCEPTION_TYPE = 201;
    private static final int SUB_TYPE = 3;
    private static final String TAG_AUTO_TEST_STATUS = "test_status";
    private static final int VERSION = 1;
    private boolean mAutoTesting;

    public WatchdogHungInfo() {
        this.mVersion = 1;
        this.mExceptionSubType = 3;
        this.mExceptionType = 201;
    }

    public void setAutoTestStatus(boolean autoTesting) {
        this.mAutoTesting = autoTesting;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put(TAG_AUTO_TEST_STATUS, this.mAutoTesting);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "WatchdogHungInfo{mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + "', mVersion=" + this.mVersion + ", mAutoTesting=" + this.mAutoTesting + '}';
    }
}
