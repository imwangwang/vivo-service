package com.android.server.location.scenedetect;

import android.location.Location;
import android.text.format.Time;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public class VivoSceneDetectUtil {
    private static final String TAG = "VivoSceneDetectUtil";

    public static int parseIntWithDefaultValue(String str, int defaultValue) {
        if (str == null || "".equals(str)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(str);
        } catch (NumberFormatException e) {
            VLog.e(TAG, "parseIntWithDefaultValue NumberFormatException:" + str);
            return defaultValue;
        }
    }

    public static long parseLongWithDefaultValue(String str, long defaultValue) {
        if (str == null || "".equals(str)) {
            return defaultValue;
        }
        try {
            return Long.parseLong(str);
        } catch (NumberFormatException e) {
            VLog.e(TAG, "parseLongWithDefaultValue NumberFormatException:" + str);
            return defaultValue;
        }
    }

    public static float parseFloatWithDefaultValue(String str, float defaultValue) {
        if (str == null || "".equals(str)) {
            return defaultValue;
        }
        try {
            return Float.parseFloat(str);
        } catch (NumberFormatException e) {
            VLog.e(TAG, "parseFloatWithDefaultValue NumberFormatException:" + str);
            return defaultValue;
        }
    }

    public static double parseDoubleWithDefaultValue(String str, double defaultValue) {
        if (str == null || "".equals(str)) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(str);
        } catch (NumberFormatException e) {
            VLog.e(TAG, "parseDoubleWithDefaultValue NumberFormatException:" + str);
            return defaultValue;
        }
    }

    public static boolean parseBooleanWithDefaultValue(String str, boolean defaultValue) {
        if (str == null || "".equals(str)) {
            return defaultValue;
        }
        try {
            return Boolean.parseBoolean(str);
        } catch (NumberFormatException e) {
            VLog.e(TAG, "parseBooleanWithDefaultValue NumberFormatException:" + str);
            return defaultValue;
        }
    }

    public static boolean isCurrentInTimeScope(int beginHour, int beginMin, int endHour, int endMin) {
        long currentTimeMillis = System.currentTimeMillis();
        Time now = new Time();
        now.set(currentTimeMillis);
        Time startTime = new Time();
        startTime.set(currentTimeMillis);
        startTime.hour = beginHour;
        startTime.minute = beginMin;
        Time endTime = new Time();
        endTime.set(currentTimeMillis);
        endTime.hour = endHour;
        endTime.minute = endMin;
        if (!startTime.before(endTime)) {
            startTime.set(startTime.toMillis(true) - 86400000);
            boolean result = (now.before(startTime) || now.after(endTime)) ? false : true;
            Time startTimeInThisDay = new Time();
            startTimeInThisDay.set(startTime.toMillis(true) + 86400000);
            if (!now.before(startTimeInThisDay)) {
                return true;
            }
            return result;
        }
        boolean z = true;
        if (now.before(startTime) || now.after(endTime)) {
            z = false;
        }
        boolean result2 = z;
        return result2;
    }

    public static float calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        Location loc1 = new Location("passive");
        Location loc2 = new Location("passive");
        loc1.setLatitude(lat1);
        loc1.setLongitude(lon1);
        loc2.setLatitude(lat2);
        loc2.setLongitude(lon2);
        float res = loc1.distanceTo(loc2);
        VLog.d(TAG, "calculateDistance (" + lat1 + VivoWmsFoldUiUtil.COMMA_SEPARATOR + lon1 + ")<->(" + lat2 + VivoWmsFoldUiUtil.COMMA_SEPARATOR + lon2 + "):" + res);
        return res;
    }
}
