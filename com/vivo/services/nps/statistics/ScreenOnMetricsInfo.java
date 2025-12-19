package com.vivo.services.nps.statistics;

import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ScreenOnMetricsInfo extends FwNpsStatsInfo {
    private String mExpSrc;
    private long mSpendTime;
    private long mStageTimeFifth;
    private long mStageTimeFirst;
    private long mStageTimeFourth;
    private long mStageTimeSecond;
    private long mStageTimeThird;
    private long mStartTimeOfScreenOn;
    private final String TAG = "ScreenOnMetricsInfo";
    private final boolean DEBUG = true;
    private final int VERSION = 1;
    private final int SUB_TYPE = 19;
    private final int EXCEPTION_TYPE = 1901;
    private final String TAG_SPEND_TIME = "spend_time";
    private final String TAG_STEP_1 = "step_1";
    private final String TAG_STEP_2 = "step_2";
    private final String TAG_STEP_3 = "step_3";
    private final String TAG_STEP_4 = "step_4";
    private final String TAG_STEP_5 = "step_5";
    private final String TAG_EXP_SRC = "expsrc";

    public ScreenOnMetricsInfo() {
        VSlog.i("ScreenOnMetricsInfo", "ScreenOnMetricsInfo created");
        this.mVersion = 1;
        this.mExceptionSubType = 19;
        this.mExceptionType = 1901;
    }

    public void setStartTimeOfScreenOn(long time) {
        VSlog.i("ScreenOnMetricsInfo", "setStartTimeOfScreenOn:" + time);
        this.mStartTimeOfScreenOn = time;
    }

    public void setSpendTime(long time) {
        VSlog.i("ScreenOnMetricsInfo", "setSpendTime:" + time);
        this.mSpendTime = time;
    }

    public void setStepTime(int step, long time) {
        VSlog.i("ScreenOnMetricsInfo", "setStepTime, step:" + step + ", time:" + time);
        switch (step) {
            case 1:
                this.mStageTimeFirst = time - this.mStartTimeOfScreenOn;
                break;
            case 2:
                this.mStageTimeSecond = (time - this.mStageTimeFirst) - this.mStartTimeOfScreenOn;
                break;
            case 3:
                this.mStageTimeThird = ((time - this.mStageTimeSecond) - this.mStageTimeFirst) - this.mStartTimeOfScreenOn;
                break;
            case 4:
                this.mStageTimeFourth = (((time - this.mStageTimeThird) - this.mStageTimeSecond) - this.mStageTimeFirst) - this.mStartTimeOfScreenOn;
                break;
            case 5:
                this.mStageTimeFifth = ((((time - this.mStageTimeFourth) - this.mStageTimeThird) - this.mStageTimeSecond) - this.mStageTimeFirst) - this.mStartTimeOfScreenOn;
                break;
            default:
                VSlog.i("ScreenOnMetricsInfo", "stage not supported");
                break;
        }
    }

    public void setExpSrc(String expSrc) {
        VSlog.i("ScreenOnMetricsInfo", "setExpSrc:" + expSrc);
        this.mExpSrc = expSrc;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put("spend_time", clampPositive(this.mSpendTime));
        jsonObject.put("step_1", clampPositive(this.mStageTimeFirst));
        jsonObject.put("step_2", clampPositive(this.mStageTimeSecond));
        jsonObject.put("step_3", clampPositive(this.mStageTimeThird));
        jsonObject.put("step_4", clampPositive(this.mStageTimeFourth));
        jsonObject.put("step_5", clampPositive(this.mStageTimeFifth));
        if (this.mExpSrc != null) {
            jsonObject.put("expsrc", this.mExpSrc);
        }
    }

    private long clampPositive(long time) {
        if (time > 0) {
            return time;
        }
        return 0L;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "ScreenOnMetricsInfo{spend_time='" + this.mSpendTime + "',step_1='" + this.mStageTimeFirst + "',step_2='" + this.mStageTimeSecond + "',step_3='" + this.mStageTimeThird + "',step_4='" + this.mStageTimeFourth + "',step_5='" + this.mStageTimeFifth + "'}";
    }
}
