package com.vivo.services.nps.statistics;

import java.util.ArrayList;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DeviceIdleStatsInfo extends FwNpsStatsInfo {
    private final String TAG = "DeviceIdleStatsInfo";
    private final boolean DEBUG = true;
    private final int VERSION = 1;
    private final int SUB_TYPE = 22;
    private final int EXCEPTION_TYPE = 2201;
    private String mListCallingPkgName = "";
    private int mListEvent = -1;
    private String mListCallingMethod = "";
    private ArrayList<String> mPowerSaveWhitelistUserApps = new ArrayList<>();
    private ArrayList<String> mPowerSaveWhitelistSystemApps = new ArrayList<>();
    private ArrayList<String> mChangedPowerSaveWhitelistApps = new ArrayList<>();
    private final String TAG_LIST_CALLING_PACKAGE = "list_call_package";
    private final String TAG_LIST_EVENT = "list_event";
    private final String TAG_LIST_CALLING_METHOD = "list_calling_method";
    private final String TAG_CHANGED_WHITE_LIST = "changed_white_list";
    private final String TAG_CURRENT_USER_WHITE_LIST = "current_user_white_list";
    private final String TAG_CURRENT_SYSTEM_WHITE_LIST = "current_system_white_list";

    public DeviceIdleStatsInfo() {
        VSlog.i("DeviceIdleStatsInfo", "DeviceIdleStatsInfo created");
        this.mVersion = 1;
        this.mExceptionSubType = 22;
        this.mExceptionType = 2201;
    }

    public void updatePowerSaveWhitelistApps(String callingPkgName, int add, String method, ArrayList<String> pkgNames, ArrayList<String> currentPowerSaveWhitelistUserApps, ArrayList<String> currentPowerSaveWhitelistSystemApps) {
        this.mListCallingPkgName = callingPkgName;
        this.mListEvent = add;
        this.mListCallingMethod = method;
        this.mChangedPowerSaveWhitelistApps.clear();
        this.mChangedPowerSaveWhitelistApps.addAll(pkgNames);
        this.mPowerSaveWhitelistUserApps.clear();
        this.mPowerSaveWhitelistUserApps.addAll(currentPowerSaveWhitelistUserApps);
        this.mPowerSaveWhitelistSystemApps.clear();
        this.mPowerSaveWhitelistSystemApps.addAll(currentPowerSaveWhitelistSystemApps);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put("list_call_package", this.mListCallingPkgName);
        jsonObject.put("list_event", this.mListEvent);
        jsonObject.put("list_calling_method", this.mListCallingMethod);
        jsonObject.put("changed_white_list", this.mChangedPowerSaveWhitelistApps);
        jsonObject.put("current_user_white_list", this.mPowerSaveWhitelistUserApps);
        jsonObject.put("current_system_white_list", this.mPowerSaveWhitelistSystemApps);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "DeviceIdleStatsInfo{mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + ", mVersion=" + this.mVersion + ", list_call_package= " + this.mListCallingPkgName + ", list_event= " + this.mListEvent + ", list_calling_method= " + this.mListCallingMethod + ", changed_white_list= " + this.mChangedPowerSaveWhitelistApps + ", current_user_white_list= " + this.mPowerSaveWhitelistUserApps + ", current_system_white_list= " + this.mPowerSaveWhitelistSystemApps + '}';
    }
}
