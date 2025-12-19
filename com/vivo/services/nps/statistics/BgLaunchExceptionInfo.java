package com.vivo.services.nps.statistics;

import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class BgLaunchExceptionInfo extends FwNpsStatsInfo {
    private static final int EXCEPTION_TYPE = 901;
    private static final int SUB_TYPE = 10;
    private static final String TAG_BRING_UP_PACKAGE = "bring_up_package";
    private static final String TAG_INTENT = "launch_intent";
    private static final String TAG_IS_PENDING_INTENT = "pending_intent_status";
    private static final String TAG_LAUNCH_COMPONENT = "bring_up_component";
    private static final String TAG_LAUNCH_PACKAGE = "launch_package";
    private static final String TAG_SCREEN_STATUS = "screen_status";
    private static final String TAG_TOP_COMPONENT = "top_component";
    private static final int VERSION = 1;
    private String mBringUpPackage;
    private boolean mIsPendingIntent;
    private boolean mIsSleeping;
    private String mLaunchComponent;
    private String mLaunchIntent;
    private String mLaunchPackage;
    private String mTopComponent;

    public BgLaunchExceptionInfo() {
        this.mVersion = 1;
        this.mExceptionSubType = 10;
        this.mExceptionType = EXCEPTION_TYPE;
    }

    public void setBringUpPackage(String bringUpPackage) {
        this.mBringUpPackage = bringUpPackage;
    }

    public void setLaunchPackage(String launchPackage) {
        this.mLaunchPackage = launchPackage;
    }

    public void setLaunchIntent(String launchIntent) {
        this.mLaunchIntent = launchIntent;
    }

    public void setLaunchComponent(String launchComponent) {
        this.mLaunchComponent = launchComponent;
    }

    public void setScreenStatus(boolean isSleeping) {
        this.mIsSleeping = isSleeping;
    }

    public void setPendingIntentStatus(boolean isPendingIntent) {
        this.mIsPendingIntent = isPendingIntent;
    }

    public void setTopComponent(String topComponent) {
        this.mTopComponent = topComponent;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put(TAG_BRING_UP_PACKAGE, this.mBringUpPackage);
        jsonObject.put(TAG_LAUNCH_PACKAGE, this.mLaunchPackage);
        jsonObject.put(TAG_INTENT, this.mLaunchIntent);
        jsonObject.put(TAG_LAUNCH_COMPONENT, this.mLaunchComponent);
        jsonObject.put(TAG_SCREEN_STATUS, this.mIsSleeping);
        jsonObject.put(TAG_IS_PENDING_INTENT, this.mIsPendingIntent);
        jsonObject.put(TAG_TOP_COMPONENT, this.mTopComponent);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "BgLaunchExceptionInfo{mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + "', mVersion=" + this.mVersion + ", mBringUpPackage='" + this.mBringUpPackage + "', mLaunchPackage='" + this.mLaunchPackage + "', mLaunchIntent='" + this.mLaunchIntent + "', mLaunchComponent='" + this.mLaunchComponent + "', mIsSleeping='" + this.mIsSleeping + "', mIsPendingIntent='" + this.mIsPendingIntent + "', mTopComponent='" + this.mTopComponent + "'}";
    }
}
