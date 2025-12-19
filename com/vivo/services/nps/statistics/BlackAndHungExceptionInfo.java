package com.vivo.services.nps.statistics;

import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class BlackAndHungExceptionInfo extends FwNpsStatsInfo {
    private static final int SUB_TYPE = 2;
    private static final String TAG_DEBUG_STATE = "data8";
    private static final String TAG_EXCEPTION_PACKAGE_NAME = "data6";
    private static final String TAG_EXCEPTION_SOURCE = "expsrc";
    private static final String TAG_EXCEPTION_WINDOW_RECT = "data2";
    private static final String TAG_EXCEPTION_WINDOW_TYPE = "data1";
    private static final String TAG_FROZEN_STATUS = "frozen_status";
    private static final String TAG_INCALL_STATE = "data7";
    private static final String TAG_MONKEY_STATE = "data3";
    private static final String TAG_PROCESS_START_TIME = "process_start_time";
    private static final String TAG_RECOVERED_DURATION = "data4";
    private static final String TAG_RECOVERED_REASON = "data5";
    private static final int VERSION = 8;
    private String mExceptionPackageName;
    private String mExceptionSource;
    private boolean mIsFrozen;
    private long mProcessStartTime;
    private long mRecoverDuration;
    private String mRecoveredReason;
    private String mWindowRect;
    private String mWindowType;
    private String mMonkeyState = "false";
    private String mIncallState = "false";
    private String mDebugState = "DISABLED";

    public BlackAndHungExceptionInfo() {
        this.mVersion = 8;
        this.mExceptionSubType = 2;
    }

    public void setExceptionSource(String exceptionSource) {
        this.mExceptionSource = exceptionSource;
    }

    public void setWindowType(String windowType) {
        this.mWindowType = windowType;
    }

    public void setWindowRect(String windowRect) {
        this.mWindowRect = windowRect;
    }

    public void setMonkeyState(String monkeyState) {
        this.mMonkeyState = monkeyState;
    }

    public void setRecoverDuration(long recoverDuration) {
        this.mRecoverDuration = recoverDuration;
    }

    public void setRecoveredReason(String recoveredReason) {
        this.mRecoveredReason = recoveredReason;
    }

    public void setExceptionPackageName(String exceptionPackageName) {
        this.mExceptionPackageName = exceptionPackageName;
    }

    public void setIncallState(String incallState) {
        this.mIncallState = incallState;
    }

    public void setDebugState(String debugState) {
        this.mDebugState = debugState;
    }

    public void setProcessStartTime(long startTime) {
        this.mProcessStartTime = startTime;
    }

    public void setFrozenStatus(boolean isFrozen) {
        this.mIsFrozen = isFrozen;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put(TAG_EXCEPTION_SOURCE, this.mExceptionSource);
        jsonObject.put("data1", this.mWindowType);
        jsonObject.put(TAG_EXCEPTION_WINDOW_RECT, this.mWindowRect);
        jsonObject.put(TAG_MONKEY_STATE, this.mMonkeyState);
        jsonObject.put(TAG_RECOVERED_DURATION, this.mRecoverDuration);
        jsonObject.put(TAG_RECOVERED_REASON, this.mRecoveredReason);
        jsonObject.put(TAG_EXCEPTION_PACKAGE_NAME, this.mExceptionPackageName);
        jsonObject.put(TAG_INCALL_STATE, this.mIncallState);
        jsonObject.put(TAG_DEBUG_STATE, this.mDebugState);
        jsonObject.put(TAG_PROCESS_START_TIME, this.mProcessStartTime);
        jsonObject.put(TAG_FROZEN_STATUS, this.mIsFrozen);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "BlackAndHungExceptionInfo{mExceptionSource='" + this.mExceptionSource + "', mWindowType='" + this.mWindowType + "', mWindowRect='" + this.mWindowRect + "', mMonkeyState='" + this.mMonkeyState + "', mRecoverDuration=" + this.mRecoverDuration + ", mRecoveredReason='" + this.mRecoveredReason + "', mExceptionPackageName='" + this.mExceptionPackageName + "', mIncallState='" + this.mIncallState + "', mDebugState='" + this.mDebugState + "', mProcessStartTime=" + this.mProcessStartTime + ", mIsFrozen=" + this.mIsFrozen + ", mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mVersion=" + this.mVersion + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + "', mPanicState='" + this.mPanicState + "', mAppVersion='" + this.mAppVersion + "'}";
    }
}
