package com.vivo.services.touchscreen.touchvcd;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;

/* loaded from: classes.dex */
public abstract class AbsVtsVcdEvent {
    protected static final String KEY_TIMESTAMP = "TimeStamp";
    public static final String KEY_UUID = "uuid";
    private final long mDuration;
    private String mEventName;
    private HashMap<String, String> mHashMap = new HashMap<>();
    private long mStartTime;
    private String mVcodeLabel;

    public AbsVtsVcdEvent(long startTime, long duration, String eventName, String vcodeLabel) {
        this.mStartTime = startTime;
        this.mDuration = duration;
        this.mEventName = eventName;
        this.mVcodeLabel = vcodeLabel;
        if (startTime != 0) {
            this.mHashMap.put(KEY_TIMESTAMP, getTimeStr(this.mStartTime));
        }
    }

    public static String getTimeStr(long time) {
        SimpleDateFormat SDF = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
        return SDF.format(new Date(time));
    }

    public String getVcodeLabel() {
        return this.mVcodeLabel;
    }

    public long getDuration() {
        return this.mDuration;
    }

    public long getStartTime() {
        return this.mStartTime;
    }

    public String getEventName() {
        return this.mEventName;
    }

    public void put(String key, String val) {
        this.mHashMap.put(key, val);
    }

    public String get(String key) {
        return this.mHashMap.get(key);
    }

    public void putHashMap(HashMap<String, String> val) {
        this.mHashMap.putAll(val);
    }

    public HashMap<String, String> getHashMap() {
        return this.mHashMap;
    }

    public String toString() {
        return this.mHashMap.toString();
    }
}
