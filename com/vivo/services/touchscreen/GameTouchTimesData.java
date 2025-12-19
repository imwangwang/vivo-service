package com.vivo.services.touchscreen;

import java.util.HashMap;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class GameTouchTimesData {
    private static final String TAG = "BBKTouchGameinfo";
    private int gear;
    private String pkg;
    private long validTimes = 0;
    TouchTimesBaseClass mTouchTimes = new TouchTimesBaseClass();

    public GameTouchTimesData(String pkg, int gear) {
        this.pkg = pkg;
        this.gear = gear;
    }

    public void increaseTimesValue(long validtimes, long oneFinger, long twoFinger, long threeFinger, long activeNoTouch, long idle, long penClickCount, long clickCount) {
        String result = String.format("increaseTimesValue : validTimes:%d,idle:%d,0Active:%d,1f:%d,2f:%d,3f:%d,pen:%d,touchClick:%d", Long.valueOf(validtimes), Long.valueOf(idle), Long.valueOf(activeNoTouch), Long.valueOf(oneFinger), Long.valueOf(twoFinger), Long.valueOf(threeFinger), Long.valueOf(penClickCount), Long.valueOf(clickCount));
        VSlog.i(TAG, result);
        this.validTimes += validtimes;
        this.mTouchTimes.increaseValues(idle, activeNoTouch, oneFinger, twoFinger, threeFinger, penClickCount, clickCount);
    }

    public void increaseTimesValue(long validtimes, TouchTimesBaseClass timeClass) {
        String result = String.format("increaseTimesValue : validTimes:%d,idle:%d,0Active:%d,1f:%d,2f:%d,3f:%d,pen:%d,touchClick:%d", Long.valueOf(validtimes), Long.valueOf(timeClass.getIdleTimes()), Long.valueOf(timeClass.getActiveNoTouchTimes()), Long.valueOf(timeClass.getOneFingerTimes()), Long.valueOf(timeClass.getTwoFingerTimes()), Long.valueOf(timeClass.getThreeFingerTimes()), Long.valueOf(timeClass.getPenClickCount()), Long.valueOf(timeClass.getClickCount()));
        VSlog.i(TAG, result);
        this.validTimes += validtimes;
        this.mTouchTimes.increaseValues(timeClass.getIdleTimes(), timeClass.getActiveNoTouchTimes(), timeClass.getOneFingerTimes(), timeClass.getTwoFingerTimes(), timeClass.getThreeFingerTimes(), timeClass.getPenClickCount(), timeClass.getClickCount());
    }

    public void updateAppUseDuration(long timeStamp, long appUseDuration) {
        if (appUseDuration < 60000 || timeStamp < 1695225600) {
            return;
        }
        VSlog.i(TAG, "timeStamp: " + timeStamp + " appUseDuration " + appUseDuration);
        this.mTouchTimes.recordAppUseDuration(timeStamp, appUseDuration);
    }

    public Map<String, String> dumpMap() {
        Map<String, String> mapData = new HashMap<>();
        mapData.put("pkg", this.pkg);
        mapData.put("grear", Integer.toString(this.gear));
        mapData.put("validTimes", Long.toString(this.validTimes));
        mapData.put("idle", Long.toString(this.mTouchTimes.getIdleTimes()));
        mapData.put("0Active", Long.toString(this.mTouchTimes.getActiveNoTouchTimes()));
        mapData.put("1f", Long.toString(this.mTouchTimes.getOneFingerTimes()));
        mapData.put("2f", Long.toString(this.mTouchTimes.getTwoFingerTimes()));
        mapData.put("3f", Long.toString(this.mTouchTimes.getThreeFingerTimes()));
        return mapData;
    }

    public Map<String, String> dumpMapApp() {
        Map<String, String> mapData = new HashMap<>();
        mapData.put("pkg", this.pkg);
        mapData.put("validTimes", Long.toString(this.validTimes));
        mapData.put("idle", Long.toString(this.mTouchTimes.getIdleTimes()));
        mapData.put("0Active", Long.toString(this.mTouchTimes.getActiveNoTouchTimes()));
        mapData.put("1f", Long.toString(this.mTouchTimes.getOneFingerTimes()));
        mapData.put("2f", Long.toString(this.mTouchTimes.getTwoFingerTimes()));
        mapData.put("3f", Long.toString(this.mTouchTimes.getThreeFingerTimes()));
        mapData.put("pen", Long.toString(this.mTouchTimes.getPenClickCount()));
        mapData.put("touchClick", Long.toString(this.mTouchTimes.getClickCount()));
        mapData.put("appUseDuration", this.mTouchTimes.getAppUseDuration());
        return mapData;
    }
}
