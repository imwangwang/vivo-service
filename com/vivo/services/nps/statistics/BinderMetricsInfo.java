package com.vivo.services.nps.statistics;

import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class BinderMetricsInfo extends FwNpsMetricsInfo {
    private static final int EXCEPTION_TYPE = 1701;
    private static final int SUB_TYPE = 18;
    private static final String TAG_CLASS_NAME = "class_name";
    private static final String TAG_COST_TIME = "transact_time";
    private static final String TAG_FOREGROUND = "foreground";
    private static final String TAG_METHOD_NAME = "method_name";
    private static final int VERSION = 1;
    private String mClassName;
    private long mCostTime;
    private boolean mForeground;
    private String mMethodName;

    public BinderMetricsInfo(String className, String methodName, long costTime, boolean foreground) {
        this.mVersion = 1;
        this.mExceptionSubType = 18;
        this.mExceptionType = EXCEPTION_TYPE;
        this.mClassName = className;
        this.mMethodName = methodName;
        this.mCostTime = costTime;
        this.mForeground = foreground;
    }

    public String getClassName() {
        return this.mClassName;
    }

    public String getMethodName() {
        return this.mMethodName;
    }

    public long getCostTime() {
        return this.mCostTime;
    }

    public boolean getForeground() {
        return this.mForeground;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put(TAG_CLASS_NAME, this.mClassName);
        jsonObject.put(TAG_METHOD_NAME, this.mMethodName);
        jsonObject.put(TAG_COST_TIME, this.mCostTime);
        jsonObject.put(TAG_FOREGROUND, this.mForeground);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "BinderMetricsInfo{mClassName='" + this.mClassName + "', mMethodName=" + this.mMethodName + ", mCostTime=" + this.mCostTime + ", mForeground=" + this.mForeground;
    }
}
