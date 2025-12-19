package com.vivo.services.nps.statistics;

import java.text.SimpleDateFormat;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class DisplayRotationExceptionInfo extends FwNpsMetricsInfo {
    public static final String ABNORMAL_ROTATE = "abnormal_rotate";
    private static final int EXCEPTION_TYPE = 1301;
    public static final String ROTATE_DATA_DAILY = "rotation_data_daily";
    private static final int SUB_TYPE = 14;
    private static final String TAG_ABNORMAL_ROTATE = "abnormal_rotate";
    private static final String TAG_ACTUAL_TIME_SEPNT = "actual_time_spent";
    private static final String TAG_EXCEPTION_TOP_RUNNING_ACTIVITY = "exp_top_running_activity";
    private static final String TAG_LOCK_STATE = "lock_state";
    private static final String TAG_LONG_FREEZE_REASON = "long_freeze_reason";
    private static final String TAG_ROTATION_CHANGED = "rotation_changed";
    private static final String TAG_SENSOR_ROTATION = "sensor_rotation";
    private static final String TAG_TOP_PACKAGE_NAME = "top_package_name";
    private static final int VERSION = 2;
    private String mAbnormalRotate;
    private long mActualTimeSpent;
    private String mExceptionTopRunningActivity;
    private int mLockState;
    private String mLongFreezeReason;
    private String mRotationChanged;
    private int mSensorRotation;
    private String mTopPackageName;

    public DisplayRotationExceptionInfo() {
        this.mVersion = 2;
        this.mExceptionSubType = 14;
        this.mExceptionType = EXCEPTION_TYPE;
    }

    public void setExceptionTopRunningActivity(String exceptionTopRunningActivity) {
        this.mExceptionTopRunningActivity = exceptionTopRunningActivity;
    }

    public void setActualTimeSpent(long actualTimeSpent) {
        this.mActualTimeSpent = actualTimeSpent;
    }

    public void setLongFreezeReason(String reason) {
        this.mLongFreezeReason = reason;
    }

    public void setAbnormalRotate(String abnormalRotate) {
        this.mAbnormalRotate = abnormalRotate;
    }

    public String getAbnormalRotate() {
        return this.mAbnormalRotate;
    }

    public void setLockState(int lockState) {
        this.mLockState = lockState;
    }

    public void setSensorRotation(int sensorRotation) {
        this.mSensorRotation = sensorRotation;
    }

    public void setRotationChanged(String rotationChanged) {
        this.mRotationChanged = rotationChanged;
    }

    public void setTopPackageName(String packageName) {
        this.mTopPackageName = packageName;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put(TAG_EXCEPTION_TOP_RUNNING_ACTIVITY, this.mExceptionTopRunningActivity);
        jsonObject.put(TAG_ACTUAL_TIME_SEPNT, this.mActualTimeSpent);
        jsonObject.put(TAG_LONG_FREEZE_REASON, this.mLongFreezeReason);
        jsonObject.put("abnormal_rotate", this.mAbnormalRotate);
        jsonObject.put(TAG_LOCK_STATE, this.mLockState);
        jsonObject.put(TAG_SENSOR_ROTATION, this.mSensorRotation);
        jsonObject.put(TAG_ROTATION_CHANGED, this.mRotationChanged);
        jsonObject.put(TAG_TOP_PACKAGE_NAME, this.mTopPackageName);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "DisplayRotationExceptionInfo{mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mVersion=" + this.mVersion + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + "', mExceptionTopRunningActivity='" + this.mExceptionTopRunningActivity + "', mTopPackageName=" + this.mTopPackageName + ", mActualTimeSpent=" + new SimpleDateFormat("HH:mm:ss.SSS").format(Long.valueOf(this.mActualTimeSpent)) + ", mLockState=" + (this.mLockState == 1 ? "USER_ROTATION_LOCKED" : "") + ", mSensorRotation=" + this.mSensorRotation + ", mLongFreezeReason='" + this.mLongFreezeReason + "', mAbnormalRotate='" + this.mAbnormalRotate + "', mRotationChanged to " + this.mRotationChanged + '}';
    }
}
