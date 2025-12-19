package com.vivo.services.nps.statistics;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class VivoBootTimeInfo extends FwNpsStatsInfo {
    private static final int EXCEPTION_TYPE = 1801;
    private static final int SUB_TYPE = 19;
    private static final int VERSION = 1;
    private HashMap<String, String> mUploadEventMap;

    public VivoBootTimeInfo(HashMap<String, String> map) {
        this.mUploadEventMap = new LinkedHashMap();
        this.mVersion = 1;
        this.mExceptionSubType = 19;
        this.mExceptionType = EXCEPTION_TYPE;
        this.mUploadEventMap = map;
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
        Set<Map.Entry<String, String>> set = this.mUploadEventMap.entrySet();
        for (Map.Entry<String, String> entry : set) {
            jsonObject.put(entry.getKey(), entry.getValue());
        }
    }

    @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
    public String toString() {
        StringBuilder s = new StringBuilder();
        String head = "BootTimeInfo{mExceptionType=" + this.mExceptionType + ", mExceptionSubType=" + this.mExceptionSubType + ", mVersion=" + this.mVersion + ", mOccurredTime=" + this.mOccurredTime + ", mTimes=" + this.mTimes + ", mReason='" + this.mReason + '\'';
        s.append(head);
        Set<Map.Entry<String, String>> set = this.mUploadEventMap.entrySet();
        for (Map.Entry<String, String> entry : set) {
            s.append(", ").append(entry.getKey()).append("=").append(entry.getValue());
        }
        s.append("}");
        return s.toString();
    }
}
