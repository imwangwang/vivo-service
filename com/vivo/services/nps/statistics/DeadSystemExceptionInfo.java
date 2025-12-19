package com.vivo.services.nps.statistics;

import android.content.Context;
import java.util.Objects;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class DeadSystemExceptionInfo extends FwNpsStatsInfo {
    private static final int EXCEPTION_TYPE = 501;
    private static final int SUB_TYPE = 6;
    private static final String TAG_BINDER_MEMORY_COST = "exp_binder_mem_cost";
    private static final String TAG_BINDER_MEMORY_TOTAL = "exp_binder_mem_total";
    private static final String TAG_EXCEPTION_PACKAGE = "exp_package";
    private static final String TAG_EXCEPTION_PROCESS = "exp_process";
    private static final String TAG_REBOOTING_STATUS = "exp_reboot_status";
    private static final int VERSION = 1;
    private long mBinderMemoryCost;
    private long mBinderMemoryTotal;
    private final Context mContext;
    private String mExceptionPackage;
    private String mExceptionProcess;
    private boolean mRebooting;
    private int mUid;

    public DeadSystemExceptionInfo(Context context) {
        this.mContext = context;
        this.mVersion = 1;
        this.mExceptionSubType = 6;
        this.mExceptionType = EXCEPTION_TYPE;
    }

    public void setExceptionPackage(String exceptionPackage) {
        this.mExceptionPackage = exceptionPackage;
    }

    public void setExceptionProcess(String exceptionProcess) {
        this.mExceptionProcess = exceptionProcess;
    }

    public void setRebootingStatus(boolean rebooting) {
        this.mRebooting = rebooting;
    }

    public void setBinderMemoryCost(long binderMemoryCost) {
        this.mBinderMemoryCost = binderMemoryCost;
    }

    public void setBinderMemoryTotal(long binderMemoryTotal) {
        this.mBinderMemoryTotal = binderMemoryTotal;
    }

    public void setUid(int uid) {
        this.mUid = uid;
    }

    public int getUid() {
        return this.mUid;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        String nameForUid = this.mContext.getPackageManager().getNameForUid(this.mUid);
        this.mExceptionPackage = nameForUid;
        this.mExceptionProcess = nameForUid;
        jsonObject.put(TAG_EXCEPTION_PACKAGE, this.mExceptionPackage);
        jsonObject.put(TAG_EXCEPTION_PROCESS, this.mExceptionProcess);
        jsonObject.put(TAG_REBOOTING_STATUS, this.mRebooting);
        jsonObject.put(TAG_BINDER_MEMORY_COST, this.mBinderMemoryCost);
        jsonObject.put(TAG_BINDER_MEMORY_TOTAL, this.mBinderMemoryTotal);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public boolean isSameException(FwNpsStatsInfo o) {
        if (o instanceof DeadSystemExceptionInfo) {
            DeadSystemExceptionInfo that = (DeadSystemExceptionInfo) o;
            return Objects.equals(Integer.valueOf(this.mUid), Integer.valueOf(that.mUid));
        }
        return false;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "DeadSystemExceptionInfo{mUid='" + this.mUid + "' mExceptionPackage='" + this.mExceptionPackage + "', mExceptionProcess='" + this.mExceptionProcess + "', mRebooting=" + this.mRebooting + ", mBinderMemoryStatus='" + this.mBinderMemoryCost + "', mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mVersion=" + this.mVersion + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + "'}";
    }
}
