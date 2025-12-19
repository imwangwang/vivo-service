package com.vivo.services.nps.statistics;

import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class RecentsAnimationExceptionInfo extends FwNpsStatsInfo {
    private static final int EXCEPTION_TYPE = 701;
    private static final int SUB_TYPE = 8;
    private static final String TAG_ANIM_CANCEL_REASON = "anim_cancel_reason";
    private static final String TAG_ANIM_END_TIME = "anim_finish_time";
    private static final String TAG_ANIM_START_TIME = "anim_start_time";
    private static final String TAG_EXCEPTION_WINDOW = "exp_window";
    private static final int VERSION = 2;
    private String mAnimationCancelReason;
    private long mAnimationEndTime;
    private long mAnimationStartTime;
    private String mExceptionWindow;

    public RecentsAnimationExceptionInfo() {
        this.mVersion = 2;
        this.mExceptionSubType = 8;
        this.mExceptionType = EXCEPTION_TYPE;
    }

    public void setExceptionWindow(String exceptionWindow) {
        this.mExceptionWindow = exceptionWindow;
    }

    public void setAnimationStartTime(long animationStartTime) {
        this.mAnimationStartTime = animationStartTime;
    }

    public void setAnimationEndTime(long animationEndTime) {
        this.mAnimationEndTime = animationEndTime;
    }

    public void setAnimationCancelReason(String animationCancelReason) {
        this.mAnimationCancelReason = animationCancelReason;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put(TAG_EXCEPTION_WINDOW, this.mExceptionWindow);
        jsonObject.put(TAG_ANIM_START_TIME, this.mAnimationStartTime);
        jsonObject.put(TAG_ANIM_END_TIME, this.mAnimationEndTime);
        jsonObject.put(TAG_ANIM_CANCEL_REASON, this.mAnimationCancelReason);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "RecentsAnimationExceptionInfo{mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mVersion=" + this.mVersion + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + "', mExceptionWindow='" + this.mExceptionWindow + "', mAnimationStartTime=" + this.mAnimationStartTime + ", mAnimationEndTime=" + this.mAnimationEndTime + ", mAnimationCancelReason='" + this.mAnimationCancelReason + "'}";
    }
}
