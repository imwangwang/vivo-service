package com.vivo.services.nps.statistics;

import android.text.TextUtils;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class InputLatencyExceptionInfo extends FwNpsStatsInfo {
    private static final int EXCEPTION_TYPE = 1401;
    private static final Pattern MATCH_HASH_FOR_WINDOW_NAME = Pattern.compile("^([0-9]|[a-f]){1,} ");
    private static final int SUB_TYPE = 15;
    private static final String TAG = "InputLatencyExceptionInfo";
    private static final String TAG_CONSUME_TO_FINISH = "consumeToFinish";
    private static final String TAG_CONSUME_TO_GPU_COMPLETE = "consumeToGpuComplete";
    private static final String TAG_DATA_SAMPLING_RULE = "dataSamplingRule";
    private static final String TAG_DELIVER_TO_CONSUME = "deliverToConsume";
    private static final String TAG_END_TO_END_LATENCY = "endToEndLatency";
    private static final String TAG_EVENT_ACTION = "eventAction";
    private static final String TAG_EVENT_TO_READ = "eventToRead";
    private static final String TAG_GPU_COMPLETE_TO_PRESENT = "gpuCompleteToPresent";
    private static final String TAG_IS_CONTAIN_GPU_DATA = "is_contain_gpu_data";
    private static final String TAG_NUM_SKIPPED_SLOW_EVENTS = "numSkippedSlowEvents";
    private static final String TAG_PACKAGE_NAME = "packageName";
    private static final String TAG_READ_TO_DELIVER = "readToDeliver";
    private static final int VERSION = 4;
    private long mConsumeToFinish;
    private long mConsumeToGpuComplete;
    private boolean mContainGpuData;
    private long mDeliverToConsume;
    private long mEndToEndLatency;
    private String mEventAction;
    private long mEventToRead;
    private long mGpuCompleteToPresent;
    private int mNumSkippedSlowEvents;
    private String mPackage;
    private long mReadToDeliver;
    private String mSampleMode;
    private String mWindowName;

    public InputLatencyExceptionInfo() {
        this.mVersion = 4;
        this.mExceptionSubType = 15;
        this.mExceptionType = EXCEPTION_TYPE;
    }

    public void setLatencyInfo(String pkg, String window, long eventToRead, long readToDeliver, long deliverToConsume, long consumeToFinish, long consumeToGpuComplete, long gpuCompleteToPresent, long endToEndLatency, int numSkippedSlowEvents, String eventAction, String sampleMode) {
        this.mPackage = pkg;
        this.mWindowName = window;
        this.mEventToRead = eventToRead;
        this.mReadToDeliver = readToDeliver;
        this.mDeliverToConsume = deliverToConsume;
        this.mConsumeToFinish = consumeToFinish;
        this.mConsumeToGpuComplete = consumeToGpuComplete;
        this.mGpuCompleteToPresent = gpuCompleteToPresent;
        this.mEndToEndLatency = endToEndLatency;
        this.mNumSkippedSlowEvents = numSkippedSlowEvents;
        this.mEventAction = eventAction;
        this.mSampleMode = sampleMode;
        this.mContainGpuData = gpuCompleteToPresent > 0 && consumeToGpuComplete > 0;
        StringBuilder sb = new StringBuilder();
        sb.append(this.mPackage).append(";").append(simplifiedStringIfNeed(this.mWindowName));
        setReason(sb.toString());
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put(TAG_EVENT_TO_READ, this.mEventToRead);
        jsonObject.put(TAG_READ_TO_DELIVER, this.mReadToDeliver);
        jsonObject.put(TAG_DELIVER_TO_CONSUME, this.mDeliverToConsume);
        jsonObject.put(TAG_CONSUME_TO_FINISH, this.mConsumeToFinish);
        jsonObject.put(TAG_CONSUME_TO_GPU_COMPLETE, this.mConsumeToGpuComplete);
        jsonObject.put(TAG_GPU_COMPLETE_TO_PRESENT, this.mGpuCompleteToPresent);
        jsonObject.put(TAG_END_TO_END_LATENCY, this.mEndToEndLatency);
        jsonObject.put(TAG_NUM_SKIPPED_SLOW_EVENTS, this.mNumSkippedSlowEvents);
        jsonObject.put(TAG_EVENT_ACTION, this.mEventAction);
        jsonObject.put("packageName", this.mPackage);
        jsonObject.put(TAG_DATA_SAMPLING_RULE, this.mSampleMode);
        jsonObject.put(TAG_IS_CONTAIN_GPU_DATA, this.mContainGpuData);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "InputLatencyExceptionInfo{mPackage='" + this.mPackage + "', mWindowName='" + this.mWindowName + "', mEventToRead='" + this.mEventToRead + "us, mReadToDeliver='" + this.mReadToDeliver + "us, mDeliverToConsume='" + this.mDeliverToConsume + "us, mConsumeToFinish='" + this.mConsumeToFinish + "us, mConsumeToGpuComplete='" + this.mConsumeToGpuComplete + "us, mGpuCompleteToPresent='" + this.mGpuCompleteToPresent + "us, mEndToEndLatency=" + this.mEndToEndLatency + "us, mNumSkippedSlowEvents=" + this.mNumSkippedSlowEvents + ", mEventAction=" + this.mEventAction + ", mSampleMode=" + this.mSampleMode + ", mContainGpuData=" + this.mContainGpuData + "}";
    }

    public static String simplifiedStringIfNeed(String source) {
        if (TextUtils.isEmpty(source)) {
            return source;
        }
        try {
            Matcher matcher = MATCH_HASH_FOR_WINDOW_NAME.matcher(source);
            return matcher.replaceAll("_hash_");
        } catch (Exception e) {
            e.printStackTrace();
            return source;
        }
    }
}
