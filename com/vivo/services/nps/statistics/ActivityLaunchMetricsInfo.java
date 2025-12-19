package com.vivo.services.nps.statistics;

import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class ActivityLaunchMetricsInfo extends FwNpsMetricsInfo {
    private static final String TAG_ANIM_TYPE = "anim_type";
    private static final String TAG_CALLER_PACKAGE = "caller_package";
    private static final String TAG_COMPONENT_NAME = "launch_component";
    private static final String TAG_LAUNCH_MODE = "launch_mode";
    private static final String TAG_MAX_LAUNCH_TIME = "max_launch_delay";
    private static final String TAG_MEDIAN_LAUNCH_TIME = "median_launch_delay";
    private static final String TAG_PACKAGE_NAME = "package_name";
    private static final String TAG_RANDOM_LAUNCH_TIME = "random_launch_delay";
    private static final String TAG_REAL_COMPONENT_NAME = "real_component";
    private static final String TAG_RECORDS_NUM = "launch_record_num";
    private static final int VERSION = 3;
    private int mAnimType;
    private String mCallerPackage;
    private String mComponentName;
    private String mLaunchMode;
    private long mMaxLaunchTime;
    private long mMedianLaunchTime;
    private String mPackageName;
    private long mRandomLaunchTime;
    private String mRealComponentName;
    private int mRecordNum;

    public ActivityLaunchMetricsInfo(String caller, String packageName, String componentName, String realComponentName, String launchMode, long maxLaunchTime, long medianLaunchTime, long randomLaunchTime, int animType, int recordNum) {
        this.mVersion = 3;
        this.mCallerPackage = caller;
        this.mPackageName = packageName;
        this.mComponentName = componentName;
        this.mRealComponentName = realComponentName;
        this.mLaunchMode = launchMode;
        this.mMaxLaunchTime = maxLaunchTime;
        this.mMedianLaunchTime = medianLaunchTime;
        this.mRandomLaunchTime = randomLaunchTime;
        this.mAnimType = animType;
        this.mRecordNum = recordNum;
    }

    public String getComponentName() {
        return this.mComponentName;
    }

    public void setComponentName(String componentName) {
        this.mComponentName = componentName;
    }

    public String getLaunchMode() {
        return this.mLaunchMode;
    }

    public void setLaunchMode(String launchMode) {
        this.mLaunchMode = launchMode;
    }

    public String getCallerPackage() {
        return this.mCallerPackage;
    }

    public void setCallerPackage(String callerPackage) {
        this.mCallerPackage = callerPackage;
    }

    public int getAnimType() {
        return this.mAnimType;
    }

    public void setAnimType(int animType) {
        this.mAnimType = animType;
    }

    public long getMaxLaunchTime() {
        return this.mMaxLaunchTime;
    }

    public void setMaxLaunchTime(long maxLaunchTime) {
        this.mMaxLaunchTime = maxLaunchTime;
    }

    public long getMedianLaunchTime() {
        return this.mMedianLaunchTime;
    }

    public void setMedianLaunchTime(long medianLaunchTime) {
        this.mMedianLaunchTime = medianLaunchTime;
    }

    private void setRecordNum(int num) {
        this.mRecordNum = num;
    }

    private int getmRecordNum() {
        return this.mRecordNum;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put(TAG_COMPONENT_NAME, this.mComponentName);
        jsonObject.put(TAG_REAL_COMPONENT_NAME, this.mRealComponentName);
        jsonObject.put(TAG_PACKAGE_NAME, this.mPackageName);
        jsonObject.put(TAG_CALLER_PACKAGE, this.mCallerPackage);
        jsonObject.put(TAG_LAUNCH_MODE, this.mLaunchMode);
        jsonObject.put(TAG_ANIM_TYPE, this.mAnimType);
        jsonObject.put(TAG_MAX_LAUNCH_TIME, this.mRandomLaunchTime);
        jsonObject.put(TAG_MEDIAN_LAUNCH_TIME, this.mMedianLaunchTime);
        jsonObject.put(TAG_RECORDS_NUM, this.mRecordNum);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "ActivityLaunchMetricsInfo{mComponentName=" + this.mComponentName + ", mRealComponentName" + this.mRealComponentName + ", mPackageName=" + this.mPackageName + ", mCallerPackage=" + this.mCallerPackage + ", mLaunchMode='" + this.mLaunchMode + ", mAnimType=" + this.mAnimType + ", mMaxLaunchTime=" + this.mMaxLaunchTime + ", mMedianLaunchTime=" + this.mMedianLaunchTime + ", mRecordNum=" + this.mRecordNum + "}";
    }
}
