package com.vivo.services.nps.statistics;

import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class AppLauncherTimeoutExceptionInfo extends FwNpsStatsInfo {
    private static final int EXCEPTION_TYPE = 601;
    private static final int SUB_TYPE = 7;
    private static final String TAG_DELAY_TIME = "delay";
    private static final String TAG_EXCEPTION_ACTIVITY = "exp_component";
    private static final int VERSION = 1;
    private long mDelayTime;
    private String mExceptionActivity;

    public AppLauncherTimeoutExceptionInfo() {
        this.mVersion = 1;
        this.mExceptionSubType = 7;
        this.mExceptionType = EXCEPTION_TYPE;
    }

    public void setExceptionActivity(String exceptionActivity) {
        this.mExceptionActivity = exceptionActivity;
    }

    public void setDelayTime(long delayTime) {
        this.mDelayTime = delayTime;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put(TAG_EXCEPTION_ACTIVITY, this.mExceptionActivity);
        jsonObject.put("delay", this.mDelayTime);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "AppLauncherTimeoutExceptionInfo{mExceptionActivity='" + this.mExceptionActivity + "', mDelayTime=" + this.mDelayTime + ", mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mVersion=" + this.mVersion + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + "'}";
    }
}
