package com.vivo.services.nps.statistics;

import android.os.SystemProperties;
import android.text.TextUtils;
import com.android.server.LocalServices;
import com.vivo.common.utils.VLog;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import java.io.File;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class FwNpsStatsInfo {
    private static final int MAX_INFO_LENGTH = 524288;
    public static final String TAG = "FwNpsStatistics";
    private static final String TAG_APP_VERSION = "app_version";
    private static final String TAG_CDS_FLAG = "cdsFlag";
    private static final String TAG_EXCEPTION_REASON = "reason";
    private static final String TAG_EXCEPTION_TIME = "otime";
    private static final String TAG_EXCEPTION_TIMES = "times";
    private static final String TAG_EXCEPTION_TYPE = "extype";
    private static final String TAG_PANIC_STATE = "panicstate";
    private static final String TAG_SARS_VERSION = "version";
    private static final String TAG_SUB_TYPE = "subtype";
    private static final String TAG_SYS_VERSION = "osysversion";
    private static final String VALUE_OSYS_VERSION = SystemProperties.get("ro.build.version.bbk");
    protected int mExceptionSubType;
    protected int mExceptionType;
    protected String mExtraInfo;
    private String mExtraLogcat;
    private File mFile;
    protected String mPanicState;
    protected String mReason;
    protected int mVersion;
    protected int mTimes = 1;
    protected String mAppVersion = "unknown";
    protected long mOccurredTime = System.currentTimeMillis();

    public void setExceptionType(int type) {
        this.mExceptionType = type;
    }

    public void setOccurredTime(long occurredTime) {
        this.mOccurredTime = occurredTime;
    }

    public long getOccurredTime() {
        return this.mOccurredTime;
    }

    public void updateOccurredTime() {
        this.mOccurredTime = System.currentTimeMillis();
    }

    public void addTimes() {
        this.mTimes++;
    }

    public void setTimes(int times) {
        this.mTimes = times;
    }

    public void setReason(String reason) {
        this.mReason = reason;
    }

    public void setPanicState(String panicState) {
        this.mPanicState = panicState;
    }

    public void setAppVersion(String appVersion) {
        this.mAppVersion = appVersion;
    }

    public JSONObject toJsonObject() throws JSONException {
        JSONObject jsonObject = new JSONObject();
        appendCommonInfo(jsonObject);
        appendPrivateInfo(jsonObject);
        return jsonObject;
    }

    private void appendCommonInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put("extype", this.mExceptionType);
        jsonObject.put("subtype", this.mExceptionSubType);
        jsonObject.put(TAG_SYS_VERSION, VALUE_OSYS_VERSION);
        jsonObject.put(TAG_EXCEPTION_TIME, this.mOccurredTime);
        jsonObject.put(TAG_EXCEPTION_TIMES, this.mTimes);
        jsonObject.put("reason", this.mReason);
        jsonObject.put("version", this.mVersion);
        jsonObject.put(TAG_CDS_FLAG, "1");
        jsonObject.put(TAG_PANIC_STATE, this.mPanicState);
        jsonObject.put(TAG_APP_VERSION, this.mAppVersion);
    }

    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        VLog.e(TAG, "Must not be called, should be override!!! Class: " + getClass());
    }

    public void report() {
        try {
            ((SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class)).scheduleFwNpsInfo(this);
        } catch (Exception e) {
            VLog.d(TAG, "scheduleFwNpsInfo cause exception: " + e);
        }
    }

    public String toString() {
        return "ExceptionInfo{mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + "', mVersion=" + this.mVersion + '}';
    }

    public boolean isSameException(FwNpsStatsInfo o) {
        return false;
    }

    public final void appendExtraInfo(String debugInfo) {
        this.mExtraInfo = fixInfo(debugInfo);
    }

    public final void appendExtraFile(File f) {
        this.mFile = f;
    }

    public final File getExtraFile() {
        return this.mFile;
    }

    public final String getExtraInfo() {
        return this.mExtraInfo;
    }

    public final void appendExtraLogcat(String logcat) {
        if (!TextUtils.isEmpty(logcat)) {
            this.mExtraLogcat = logcat;
        }
    }

    public final String getExtraLogcat() {
        return this.mExtraLogcat;
    }

    public void onReportedAction() {
    }

    private String fixInfo(String debugInfo) {
        int length;
        if (!TextUtils.isEmpty(debugInfo) && (length = debugInfo.length()) > 524288) {
            return debugInfo.substring(length - 524288, length - 1);
        }
        return debugInfo;
    }

    public int getExceptionType() {
        return this.mExceptionType;
    }

    public int getExceptionSubType() {
        return this.mExceptionSubType;
    }

    public String getHashString() {
        if (!TextUtils.isEmpty(this.mExtraInfo)) {
            return this.mExtraInfo;
        }
        return null;
    }
}
