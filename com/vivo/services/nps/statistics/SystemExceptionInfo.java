package com.vivo.services.nps.statistics;

import org.json.JSONException;
import org.json.JSONObject;
import vivo.app.autorecover.VivoParcelableException;

/* loaded from: classes.dex */
public class SystemExceptionInfo extends FwNpsStatsInfo {
    private static final int EXCEPTION_TYPE = 2001;
    private static final int SUB_TYPE = 20;
    private static final String TAG_INFO_DESCRIPTOR = "descriptor";
    private static final String TAG_INFO_EMSG = "e_msg";
    private static final String TAG_INFO_ENAME = "e_name";
    private static final String TAG_INFO_ESTACK = "e_stack";
    private static final String TAG_INFO_ONEWAY = "oneway";
    private static final String TAG_INFO_PKNAME = "pk_name";
    private static final String TAG_INFO_TRANSACTION_CODE = "tr_code";
    private static final int VERSION = 1;
    String mDescriptor;
    String mExceptionMsg;
    String mExceptionName;
    String mExceptionStack;
    int mOneway;
    String mPKName;
    int mTransactionCode;

    public SystemExceptionInfo(VivoParcelableException exp) {
        this.mVersion = 1;
        this.mExceptionSubType = 20;
        this.mExceptionType = 2001;
        this.mExceptionName = exp.getThrowable().getClass().getName();
        this.mExceptionMsg = exp.getThrowable().getMessage();
        StringBuilder sb = new StringBuilder();
        StackTraceElement[] stackTrace = exp.getThrowable().getStackTrace();
        for (StackTraceElement element : stackTrace) {
            sb.append(element.toString()).append(" ");
        }
        this.mExceptionStack = sb.toString();
    }

    public void setPackageName(String pkName) {
        this.mPKName = pkName;
    }

    public void setDescriptor(String descriptor) {
        this.mDescriptor = descriptor;
    }

    public void setTransactionCode(int transactionCode) {
        this.mTransactionCode = transactionCode;
    }

    public void setOneway(int oneway) {
        this.mOneway = oneway;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        jsonObject.put(TAG_INFO_PKNAME, this.mPKName);
        jsonObject.put(TAG_INFO_ENAME, this.mExceptionName);
        jsonObject.put(TAG_INFO_EMSG, this.mExceptionMsg);
        jsonObject.put(TAG_INFO_ESTACK, this.mExceptionStack);
        jsonObject.put(TAG_INFO_DESCRIPTOR, this.mDescriptor);
        jsonObject.put(TAG_INFO_TRANSACTION_CODE, this.mTransactionCode);
        jsonObject.put(TAG_INFO_ONEWAY, this.mOneway);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return "SystemExceptionInfo{mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mVersion=" + this.mVersion + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + "', pk_name=" + this.mPKName + ", e_name=" + this.mExceptionName + ", e_msg=" + this.mExceptionMsg + ", e_stack=" + this.mExceptionStack + ", descriptor=" + this.mDescriptor + ", tr_code=" + this.mTransactionCode + ", oneway=" + this.mOneway + '}';
    }
}
