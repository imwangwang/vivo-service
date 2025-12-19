package com.vivo.services.nps.statistics;

import android.content.ComponentName;
import com.vivo.services.autorecover.HomeKeyTracker;
import java.util.Objects;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class BackKeyExceptionInfo extends FwNpsStatsInfo {
    private static final int EXCEPTION_TYPE = 301;
    public static final String REASON_APP_NOT_HANDLED = "app_not_handled";
    public static final String REASON_APP_PROCESS_TIMEOUT = "app_process_timeout";
    public static final String REASON_BACK_KEY_CANCELED = "back_key_canceled";
    public static final String REASON_IME_CONSUMED = "ime_consumed";
    public static final String REASON_IME_TIMEOUT = "ime_timeout";
    private static final int SUB_TYPE = 4;
    private static final String TAG_DEBUG_STATUS = "debug_status";
    private static final String TAG_EXCEPTION_INPUT_METHOD = "exp_input_method";
    private static final String TAG_EXCEPTION_PACKAGE = "exp_package";
    private static final String TAG_EXCEPTION_WINDOW = "exp_window";
    private static final String TAG_EXCEPTION_WINDOW_SIZE = "exp_window_size";
    private static final String TAG_EXCEPTION_WINDOW_TYPE = "exp_window_type";
    private static final String TAG_MONKEY_STATUS = "monkey_status";
    private static final String TAG_NAVIGATION_MODE = "navigation_mode";
    private static final int VERSION = 4;
    protected String mDebugStatus;
    protected String mExceptionInputMethod;
    protected String mExceptionPackage;
    protected String mExceptionWindow;
    protected String mExceptionWindowSize;
    protected String mExceptionWindowType;
    protected boolean mMonkeyStatus;
    private int mNavigationMode;

    public BackKeyExceptionInfo() {
        this.mVersion = 4;
        this.mExceptionSubType = 4;
        this.mExceptionType = 301;
    }

    public void setExceptionPackage(String exceptionPackage) {
        this.mExceptionPackage = exceptionPackage;
    }

    public String getExceptionPackageName() {
        if (REASON_IME_CONSUMED.equals(this.mReason) || REASON_IME_TIMEOUT.equals(this.mReason)) {
            ComponentName componentName = ComponentName.unflattenFromString(this.mExceptionInputMethod);
            if (componentName != null) {
                return componentName.getPackageName();
            }
            return null;
        }
        return this.mExceptionPackage;
    }

    public void setExceptionWindow(String exceptionWindow) {
        this.mExceptionWindow = exceptionWindow;
    }

    public void setExceptionWindowType(String exceptionWindowType) {
        this.mExceptionWindowType = exceptionWindowType;
    }

    public void setExceptionWindowSize(String exceptionWindowSize) {
        this.mExceptionWindowSize = exceptionWindowSize;
    }

    public void setExceptionInputMethod(String inputMethodId) {
        this.mExceptionInputMethod = inputMethodId;
    }

    public void setMonkeyStatus(boolean monkeyStatus) {
        this.mMonkeyStatus = monkeyStatus;
    }

    public void setDebugStatus(String debugStatus) {
        this.mDebugStatus = debugStatus;
    }

    public void setNavigationMode(int navigationMode) {
        this.mNavigationMode = navigationMode;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put(TAG_EXCEPTION_PACKAGE, this.mExceptionPackage);
        jsonObject.put(TAG_EXCEPTION_WINDOW, this.mExceptionWindow);
        jsonObject.put(TAG_EXCEPTION_WINDOW_TYPE, this.mExceptionWindowType);
        jsonObject.put(TAG_EXCEPTION_WINDOW_SIZE, this.mExceptionWindowSize);
        jsonObject.put(TAG_EXCEPTION_INPUT_METHOD, this.mExceptionInputMethod);
        jsonObject.put(TAG_MONKEY_STATUS, this.mMonkeyStatus);
        jsonObject.put(TAG_DEBUG_STATUS, this.mDebugStatus);
        jsonObject.put(TAG_NAVIGATION_MODE, this.mNavigationMode);
    }

    public static String exceptionTypeToReason(int type) {
        switch (type) {
            case 2:
                return REASON_APP_NOT_HANDLED;
            case 3:
                return REASON_IME_CONSUMED;
            case 4:
                return REASON_IME_TIMEOUT;
            case 5:
                return REASON_BACK_KEY_CANCELED;
            default:
                return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
        }
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "BackKeyExceptionInfo{mExceptionPackage='" + this.mExceptionPackage + "', mExceptionWindow='" + this.mExceptionWindow + "', mExceptionWindowType='" + this.mExceptionWindowType + "', mExceptionWindowSize='" + this.mExceptionWindowSize + "', mExceptionInputMehtod='" + this.mExceptionInputMethod + "', mMonkeyStatus=" + this.mMonkeyStatus + ", mDebugStatus='" + this.mDebugStatus + "', mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mVersion=" + this.mVersion + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + "', mNavigationMode='" + this.mNavigationMode + "', mAppVersion='" + this.mAppVersion + "'}";
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public boolean isSameException(FwNpsStatsInfo o) {
        if (o instanceof BackKeyExceptionInfo) {
            BackKeyExceptionInfo that = (BackKeyExceptionInfo) o;
            if (Objects.equals(this.mReason, that.mReason)) {
                if (REASON_APP_NOT_HANDLED.equals(this.mReason) || REASON_APP_PROCESS_TIMEOUT.equals(this.mReason) || REASON_BACK_KEY_CANCELED.equals(this.mReason)) {
                    return Objects.equals(this.mExceptionWindow, that.mExceptionWindow) && Objects.equals(this.mExceptionPackage, that.mExceptionPackage);
                }
                if (REASON_IME_TIMEOUT.equals(this.mReason) || REASON_IME_CONSUMED.equals(this.mReason)) {
                    return Objects.equals(this.mExceptionInputMethod, that.mExceptionInputMethod);
                }
            }
        }
        return false;
    }
}
