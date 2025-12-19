package com.vivo.services.touchscreen;

import com.vivo.services.vboost.VBoostConstants;
import java.io.UnsupportedEncodingException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VtsVcdWaterModeTime {
    private static final String TAG = "BBKTouchScreenServiceServiceWaterModeTime";
    private TouchTimesBaseClass mCurTimes = new TouchTimesBaseClass();
    private TouchTimesBaseClass mLastTimes = new TouchTimesBaseClass();
    private long mCurEnterTimes = 0;
    private long mLastEnterTimes = 0;
    Queue<DataItem> queue = new LinkedList();
    private String pkg = null;
    private long interFirstTimeReal = 0;
    private long interFirstTime = 0;
    private long interLastTime = 0;
    private long intervalTime = 0;
    private long intervalSleepTime = 0;
    private long interWaterModeTimes = 0;
    private long interWaterModeCounts = 0;
    private boolean is_recording = false;
    TouchTimesBaseClass mTouchTimes = new TouchTimesBaseClass();

    public class DataItem {
        public byte[] data;
        public long index;
        public String pkgName;
        public long timeStamp;

        public DataItem(byte[] data, long index, long timeStamp, String pkgName) {
            this.data = data;
            this.index = index;
            this.timeStamp = timeStamp;
            this.pkgName = pkgName;
        }
    }

    public void setEnterInfo(String pkg, long interFirstTime, long interFirstTimeReal) {
        this.pkg = pkg;
        this.interFirstTime = interFirstTime;
        this.interFirstTimeReal = interFirstTimeReal;
    }

    public void setOutInfo(long interLastTime) {
        this.interLastTime = interLastTime;
    }

    public void updateInterWaterModeCounts(long counts) {
        this.interWaterModeCounts += counts;
    }

    public void startRecordTime(long interTimes, int index) throws ExecutionException, InterruptedException, TimeoutException {
        this.mCurEnterTimes = interTimes;
        this.mCurTimes.updateTimeValues(index);
        this.is_recording = true;
        this.mCurTimes.copyTo(this.mLastTimes);
        this.mLastEnterTimes = this.mCurEnterTimes;
    }

    public void addDiffData(byte[] data, long index, long timeStamp, String pkgName) {
        DataItem dataItem = new DataItem(data, index, timeStamp, pkgName);
        this.queue.add(dataItem);
    }

    public void endRecordTime(long outTimes, int index, long intervalSleepTime) throws ExecutionException, InterruptedException, TimeoutException {
        this.is_recording = false;
        this.intervalSleepTime = intervalSleepTime;
        this.mCurEnterTimes = outTimes;
        this.mCurTimes.updateTimeValues(index);
    }

    public void updateTimeValues() {
        long ValidTimesDelta = this.mCurEnterTimes - this.mLastEnterTimes;
        this.interWaterModeTimes += ValidTimesDelta - this.intervalSleepTime;
        TouchTimesBaseClass timesDelta = this.mCurTimes.subTract(this.mLastTimes);
        this.mTouchTimes.increaseValues(timesDelta.getIdleTimes(), timesDelta.getActiveNoTouchTimes(), timesDelta.getOneFingerTimes(), timesDelta.getTwoFingerTimes(), timesDelta.getThreeFingerTimes(), timesDelta.getPenClickCount(), timesDelta.getClickCount());
    }

    public void cleanInfo() {
        while (!this.queue.isEmpty()) {
            DataItem dataItem = this.queue.poll();
            Arrays.fill(dataItem.data, (byte) 0);
            dataItem.timeStamp = 0L;
            dataItem.pkgName = null;
        }
        this.pkg = null;
        this.interFirstTimeReal = 0L;
        this.intervalTime = 0L;
        this.intervalSleepTime = 0L;
        this.interFirstTime = 0L;
        this.interWaterModeTimes = 0L;
        this.mTouchTimes.cleanValues();
        this.interWaterModeCounts = 0L;
    }

    public long getInterFirstTime() {
        return this.interFirstTimeReal;
    }

    public String getPkg() {
        return this.pkg;
    }

    public long getInterWaterModeTimes() {
        return this.interWaterModeTimes;
    }

    public boolean getIsRecording() {
        return this.is_recording;
    }

    public long getInterWaterModeCounts() {
        return this.interWaterModeCounts;
    }

    public long getIntervalTime() {
        return this.interLastTime - this.interFirstTime;
    }

    public void dumpValues() {
        VSlog.e(TAG, "interFirstTime is: " + this.interFirstTime);
        VSlog.e(TAG, "interWaterModeTimes is: " + this.interWaterModeTimes);
        VSlog.e(TAG, "interWaterModeCounts is: " + this.interWaterModeCounts);
    }

    public void setInterWaterModeCounts(long interWaterModeCounts) {
        this.interWaterModeCounts = interWaterModeCounts;
    }

    public void setLastEnterTimes(long mLastEnterTimes) {
        this.mLastEnterTimes = mLastEnterTimes;
    }

    public void setIsRecording(boolean is_recording) {
        this.is_recording = is_recording;
    }

    public String getDiffData() throws JSONException {
        JSONArray jsonArray = new JSONArray();
        long data_len = 0;
        while (!this.queue.isEmpty()) {
            DataItem dataItem = this.queue.poll();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < dataItem.data.length; i++) {
                sb.append(String.format("%02x", Byte.valueOf(dataItem.data[i])));
            }
            String data_to_str = sb.toString();
            try {
                int count = data_to_str.getBytes("UTF-8").length;
                data_len += count;
            } catch (UnsupportedEncodingException e) {
                e.printStackTrace();
            }
            JSONObject jsonObject = new JSONObject();
            try {
                jsonObject.put("index", Long.toString(dataItem.index));
                jsonObject.put("timeStamp", Long.toString(dataItem.timeStamp));
                jsonObject.put(VBoostConstants.BUNDLE_KEY_PKG_NAME, dataItem.pkgName);
                jsonObject.put("data", data_to_str);
                if (data_len < 18432) {
                    jsonArray.put(jsonObject);
                }
            } catch (JSONException e2) {
                e2.printStackTrace();
            }
        }
        String result = jsonArray.toString();
        VSlog.e(TAG, "result is: " + result);
        return result;
    }

    public Map<String, String> dumpMapApp() {
        Map<String, String> mapData = new HashMap<>();
        mapData.put("pkg", this.pkg);
        mapData.put("idle", Long.toString(this.mTouchTimes.getIdleTimes()));
        mapData.put("0Active", Long.toString(this.mTouchTimes.getActiveNoTouchTimes()));
        mapData.put("1f", Long.toString(this.mTouchTimes.getOneFingerTimes()));
        mapData.put("2f", Long.toString(this.mTouchTimes.getTwoFingerTimes()));
        mapData.put("3f", Long.toString(this.mTouchTimes.getThreeFingerTimes()));
        mapData.put("pen", Long.toString(this.mTouchTimes.getPenClickCount()));
        mapData.put("touchClick", Long.toString(this.mTouchTimes.getClickCount()));
        return mapData;
    }
}
