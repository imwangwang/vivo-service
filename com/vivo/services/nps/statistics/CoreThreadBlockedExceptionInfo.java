package com.vivo.services.nps.statistics;

import android.text.TextUtils;
import android.util.ArrayMap;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class CoreThreadBlockedExceptionInfo extends FwNpsStatsInfo {
    private static final int EXCEPTION_TYPE = 1001;
    private static final int SUB_TYPE = 11;
    private static final String TAG_EXCEPTION_BLOCKED_TIME = "blocked_time";
    private static final String TAG_EXCEPTION_BOOT_COMPLETE = "boot_complete";
    private static final String TAG_EXCEPTION_THREAD_NAME = "thread_name";
    private static final int VERSION = 2;
    private long mBlockedTime;
    private String mBootcomplete;
    private String mThreadName;

    public CoreThreadBlockedExceptionInfo() {
        this.mVersion = 2;
        this.mExceptionSubType = 11;
        this.mExceptionType = 1001;
    }

    public void setThreadName(String threadName) {
        this.mThreadName = threadName;
    }

    public void setBlockedTime(long blockedTime) {
        this.mBlockedTime = blockedTime;
    }

    public void setBootcomplete(String bootcomplete) {
        this.mBootcomplete = bootcomplete;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put(TAG_EXCEPTION_THREAD_NAME, this.mThreadName);
        jsonObject.put(TAG_EXCEPTION_BLOCKED_TIME, this.mBlockedTime);
        jsonObject.put(TAG_EXCEPTION_BOOT_COMPLETE, this.mBootcomplete);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "CoreThreadBlockedExceptionInfo{mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mVersion=" + this.mVersion + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + "', mThreadName='" + this.mThreadName + "', mBlockedTime=" + this.mBlockedTime + ", mBootcomplete=" + this.mBootcomplete + '}';
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String getHashString() {
        int index;
        if (!TextUtils.isEmpty(this.mExtraInfo)) {
            String[] splitTraces = this.mExtraInfo.split("------------\n");
            ArrayMap<String, Integer> calculator = new ArrayMap<>(splitTraces.length);
            int maxAppearedTimes = 0;
            for (int i = splitTraces.length - 1; i >= 0; i--) {
                if (!TextUtils.isEmpty(splitTraces[i]) && (index = splitTraces[i].indexOf("\n")) != -1) {
                    splitTraces[i] = splitTraces[i].substring(index);
                    int lastTime = calculator.getOrDefault(splitTraces[i], 0).intValue() + 1;
                    calculator.put(splitTraces[i], Integer.valueOf(lastTime));
                    if (maxAppearedTimes < lastTime) {
                        maxAppearedTimes = lastTime;
                    }
                }
            }
            int size = calculator.size();
            if (size > 0) {
                List<String> popularStacks = new ArrayList<>(size);
                for (int i2 = size - 1; i2 >= 0; i2--) {
                    String stack = calculator.keyAt(i2);
                    int times = calculator.get(stack).intValue();
                    if (times == maxAppearedTimes) {
                        popularStacks.add(stack);
                    }
                }
                int i3 = splitTraces.length;
                for (int i4 = i3 - 1; i4 >= 0; i4--) {
                    String latestStack = splitTraces[i4];
                    if (popularStacks.contains(latestStack)) {
                        return latestStack;
                    }
                }
            }
            return super.getHashString();
        }
        return "CoreThreadBlockedExceptionInfo{mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mVersion=" + this.mVersion + ", mThreadName='" + this.mThreadName + "', mBlockedTime=" + this.mBlockedTime + ", mBootcomplete=" + this.mBootcomplete + '}';
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public void onReportedAction() {
        FwNpsLogcatHelper logcatHelper = FwNpsLogcatHelper.getInstance();
        appendExtraLogcat(logcatHelper.requestLogcat(true, this.mBlockedTime * 1000));
    }
}
