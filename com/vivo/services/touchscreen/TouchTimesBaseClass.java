package com.vivo.services.touchscreen;

import java.util.LinkedList;
import java.util.Queue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class TouchTimesBaseClass {
    private static final String TAG = "BBKTouchTimesBaseClass";
    private long activeNoTouchTimes;
    private long click_count;
    private long idleTimes;
    private long oneFingerTimes;
    private long pen_click_count;
    private Queue<AppDataItem> queue = new LinkedList();
    private long threeFingerTimes;
    private long twoFingerTimes;

    public class AppDataItem {
        public long appUseDuration;
        public long timeStamp;

        public AppDataItem(long timeStamp, long appUseDuration) {
            this.timeStamp = timeStamp;
            this.appUseDuration = appUseDuration;
        }
    }

    public void copyTo(TouchTimesBaseClass dis) {
        dis.oneFingerTimes = this.oneFingerTimes;
        dis.twoFingerTimes = this.twoFingerTimes;
        dis.threeFingerTimes = this.threeFingerTimes;
        dis.activeNoTouchTimes = this.activeNoTouchTimes;
        dis.idleTimes = this.idleTimes;
        dis.pen_click_count = this.pen_click_count;
        dis.click_count = this.click_count;
    }

    public TouchTimesBaseClass subTract(TouchTimesBaseClass other) {
        TouchTimesBaseClass result = new TouchTimesBaseClass();
        result.oneFingerTimes = this.oneFingerTimes - other.oneFingerTimes;
        result.twoFingerTimes = this.twoFingerTimes - other.twoFingerTimes;
        result.threeFingerTimes = this.threeFingerTimes - other.threeFingerTimes;
        result.activeNoTouchTimes = this.activeNoTouchTimes - other.activeNoTouchTimes;
        result.idleTimes = this.idleTimes - other.idleTimes;
        result.pen_click_count = this.pen_click_count - other.pen_click_count;
        result.click_count = this.click_count - other.click_count;
        return result;
    }

    private void setValues(long idletimes, long activeTimes, long onefinger, long twofinger, long threefinger, long pen_click_count, long click_count) {
        this.idleTimes = idletimes;
        this.activeNoTouchTimes = activeTimes;
        this.oneFingerTimes = onefinger;
        this.twoFingerTimes = twofinger;
        this.threeFingerTimes = threefinger;
        this.pen_click_count = pen_click_count;
        this.click_count = click_count;
    }

    public void increaseValues(long idletimes, long activeTimes, long onefinger, long twofinger, long threefinger, long pen_click_count, long click_count) {
        this.idleTimes += idletimes;
        this.activeNoTouchTimes += activeTimes;
        this.oneFingerTimes += onefinger;
        this.twoFingerTimes += twofinger;
        this.threeFingerTimes += threefinger;
        this.pen_click_count += pen_click_count;
        this.click_count += click_count;
    }

    public void cleanValues() {
        this.idleTimes = 0L;
        this.activeNoTouchTimes = 0L;
        this.oneFingerTimes = 0L;
        this.twoFingerTimes = 0L;
        this.threeFingerTimes = 0L;
        this.pen_click_count = 0L;
        this.click_count = 0L;
    }

    public void recordAppUseDuration(long timeStamp, long appUseDuration) {
        AppDataItem appDataItem = new AppDataItem(timeStamp, appUseDuration);
        this.queue.add(appDataItem);
    }

    public long getIdleTimes() {
        return this.idleTimes;
    }

    public long getActiveNoTouchTimes() {
        return this.activeNoTouchTimes;
    }

    public long getOneFingerTimes() {
        return this.oneFingerTimes;
    }

    public long getTwoFingerTimes() {
        return this.twoFingerTimes;
    }

    public long getThreeFingerTimes() {
        return this.threeFingerTimes;
    }

    public long getPenClickCount() {
        return this.pen_click_count;
    }

    public long getClickCount() {
        return this.click_count;
    }

    public String getAppUseDuration() throws JSONException {
        int i = 0;
        JSONArray jsonArray = new JSONArray();
        while (!this.queue.isEmpty()) {
            i++;
            AppDataItem appDataItem = this.queue.poll();
            if (appDataItem != null) {
                JSONObject jsonObject = new JSONObject();
                try {
                    jsonObject.put("timeStamp", Long.toString(appDataItem.timeStamp));
                    jsonObject.put("appUseDuration", appDataItem.appUseDuration);
                    if (i < 50) {
                        jsonArray.put(jsonObject);
                    }
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
        }
        String result = jsonArray.toString();
        VSlog.e(TAG, "getAppUseDuration result is: " + result);
        return result;
    }

    private long[] splitStringToNumbers(String str) {
        String[] strArray = str.split(" ");
        if (strArray.length < 1) {
            VSlog.e(TAG, "strArray lenth error len = " + strArray.length);
            return null;
        }
        long[] numArray = new long[strArray.length - 1];
        for (int i = 0; i < strArray.length - 1; i++) {
            try {
                numArray[i] = Long.parseLong(strArray[i]);
                VSlog.i(TAG, "time value from driver:" + numArray[i] + "\n");
            } catch (NumberFormatException e) {
                VSlog.i(TAG, "format long err:" + e);
            }
        }
        VSlog.i(TAG, "numArray lenth:" + numArray.length + "\n");
        return numArray;
    }

    public void updateTimeValues(int index) throws ExecutionException, InterruptedException, TimeoutException {
        String str = TouchScreenHalInterface.vtsSysFileRead(index, "touch_times");
        long[] numArray = splitStringToNumbers(str);
        if (numArray != null && numArray.length >= 7) {
            setValues(numArray[0], numArray[1], numArray[2], numArray[3], numArray[4], numArray[5], numArray[6]);
            return;
        }
        if (numArray != null && numArray.length == 6) {
            setValues(numArray[0], numArray[1], numArray[2], numArray[3], numArray[4], numArray[5], 0L);
        } else if (numArray != null && numArray.length == 5) {
            setValues(numArray[0], numArray[1], numArray[2], numArray[3], numArray[4], 0L, 0L);
        } else {
            VSlog.i(TAG, "numArray data invalid !");
        }
    }
}
