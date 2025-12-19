package com.android.server.alarm;

import android.text.TextUtils;
import com.vivo.services.nps.statistics.FwNpsMetricsInfo;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class KeyProcessInfo extends FwNpsMetricsInfo {
    private static final int EXCEPTION_TYPE = 2101;
    private static final int SUB_TYPE = 21;
    private static final int VERSION = 1;
    public final String action;
    public long alarmAvgTime;
    public long alarmLastTriggerTime;
    public int count;
    public boolean isKeyProcess = false;
    public final String packageName;
    public final String procName;

    public KeyProcessInfo(String packageName, String procName, String action) {
        this.packageName = packageName;
        this.procName = procName;
        this.action = action;
        this.mVersion = 1;
        this.mExceptionSubType = 21;
        this.mExceptionType = EXCEPTION_TYPE;
    }

    public boolean equals(Object obj) {
        return obj != null && (obj instanceof KeyProcessInfo) && TextUtils.equals(this.packageName, ((KeyProcessInfo) obj).packageName) && TextUtils.equals(this.procName, ((KeyProcessInfo) obj).procName) && TextUtils.equals(this.action, ((KeyProcessInfo) obj).action);
    }

    public int hashCode() {
        return this.packageName.hashCode() + this.procName.hashCode() + this.action.hashCode();
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        super.appendPrivateInfo(jsonObject);
        jsonObject.put("package_name", this.packageName);
        jsonObject.put("process_name", this.procName);
        jsonObject.put("alarm_action", this.action);
        jsonObject.put("avg_time", this.alarmAvgTime);
        jsonObject.put("alarm_count", this.count);
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        return KeyProcessInfo.class.getSimpleName() + ":[pkg: " + this.packageName + " process: " + this.procName + " action: " + this.action + " avg_time: " + this.alarmAvgTime + " count:" + this.count + " is_key:" + this.isKeyProcess + "]";
    }
}
