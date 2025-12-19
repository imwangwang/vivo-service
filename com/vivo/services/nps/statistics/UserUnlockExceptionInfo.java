package com.vivo.services.nps.statistics;

import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class UserUnlockExceptionInfo extends FwNpsStatsInfo {
    private static final int EXCEPTION_TYPE = 801;
    private static final int SUB_TYPE = 9;
    private static final String TAG_PW_STATUS = "pwd_status";
    private static final int VERSION = 1;
    private String mPWStatus;

    public UserUnlockExceptionInfo() {
        this.mVersion = 1;
        this.mExceptionSubType = 9;
        this.mExceptionType = EXCEPTION_TYPE;
    }

    public void setPWStatus(String pWStatus) {
        this.mPWStatus = pWStatus;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put(TAG_PW_STATUS, this.mPWStatus);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "UserUnlockExceptionInfo{mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mVersion=" + this.mVersion + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + "', mPWStatus='" + this.mPWStatus + "'}";
    }
}
