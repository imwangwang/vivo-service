package com.android.server.twilight;

import android.content.Context;
import android.icu.util.Calendar;
import android.location.Location;
import android.os.SystemProperties;
import android.provider.Settings;
import java.text.SimpleDateFormat;
import java.util.Date;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoTwilightServiceImpl implements IVivoTwilightService {
    public static final int DEFAULT_SUNRISE_HOUR = 7;
    public static final int DEFAULT_SUNSET_HOUR = 20;
    static final String TAG = "VivoTwilightServiceImpl";
    private static final String VIVO_SUNRISE_TIME_MILLIS = "vivo_sunrise_time_millis";
    private static final String VIVO_SUNSET_TIME_MILLIS = "vivo_sunset_time_millis";
    private final Context mContext;

    public VivoTwilightServiceImpl(TwilightService twilightService, Context context) {
        this.mContext = context;
    }

    private long getSunsetTimeMillisSetting() {
        return Settings.System.getLongForUser(this.mContext.getContentResolver(), VIVO_SUNSET_TIME_MILLIS, 0L, -2);
    }

    private long getSunriseTimeMillisSetting() {
        return Settings.System.getLongForUser(this.mContext.getContentResolver(), VIVO_SUNRISE_TIME_MILLIS, 0L, -2);
    }

    private void setCalendar(Calendar calendar, int hour, int minute, int second, int milliSecond) {
        calendar.set(11, hour);
        calendar.set(12, minute);
        calendar.set(13, second);
        calendar.set(14, milliSecond);
    }

    private String getDateToString(long milSecond, String pattern) {
        Date date = new Date(milSecond);
        SimpleDateFormat format = new SimpleDateFormat(pattern);
        return format.format(date);
    }

    private static boolean isModifyLatitude() {
        String isModify = SystemProperties.get("dev.weather.modifylatitude", "");
        if (!"yes".equals(isModify)) {
            return false;
        }
        return true;
    }

    public double[] updateLongitudeAndLatitude(Location location) {
        double[] locationData = new double[2];
        if (isModifyLatitude()) {
            String latitudeString = SystemProperties.get("dev.localtest.latitude", "");
            String longitudeString = SystemProperties.get("dev.localtest.longitude", "");
            if ("".equals(latitudeString)) {
                locationData[0] = location.getLatitude();
            } else {
                try {
                    locationData[0] = Double.parseDouble(latitudeString);
                } catch (Exception e) {
                    locationData[0] = location.getLatitude();
                }
            }
            if ("".equals(longitudeString)) {
                locationData[1] = location.getLongitude();
            } else {
                try {
                    locationData[1] = Double.parseDouble(longitudeString);
                } catch (Exception e2) {
                    locationData[1] = location.getLongitude();
                }
            }
        } else {
            locationData[0] = location.getLatitude();
            locationData[1] = location.getLongitude();
        }
        return locationData;
    }

    public TwilightState calculateTwilightState(long timeMillis) {
        int sunriseMinute;
        int sunsetSecond;
        int sunriseMilliSecond;
        int sunsetMilliSecond;
        int sunriseHour;
        int sunsetHour;
        int sunriseHour2;
        int sunsetHour2;
        long sunriseTimeMillis = getSunriseTimeMillisSetting();
        long sunsetTimeMillis = getSunsetTimeMillisSetting();
        if (sunriseTimeMillis == 0 || sunsetTimeMillis == 0) {
            sunriseMinute = 0;
            sunsetSecond = 0;
            sunriseMilliSecond = 0;
            sunsetMilliSecond = 0;
            sunriseHour = 7;
            sunsetHour = 20;
            sunriseHour2 = 0;
            sunsetHour2 = 0;
        } else {
            Calendar calendar = Calendar.getInstance();
            calendar.setTimeInMillis(sunriseTimeMillis);
            int sunriseHour3 = calendar.get(11);
            sunriseMinute = calendar.get(12);
            int sunriseSecond = calendar.get(13);
            int sunriseMilliSecond2 = calendar.get(14);
            calendar.setTimeInMillis(sunsetTimeMillis);
            int sunsetHour3 = calendar.get(11);
            int sunsetMinute = calendar.get(12);
            int sunsetSecond2 = calendar.get(13);
            int sunsetMilliSecond2 = calendar.get(14);
            sunsetSecond = sunsetSecond2;
            sunriseMilliSecond = sunriseMilliSecond2;
            sunsetMilliSecond = sunsetMilliSecond2;
            sunriseHour = sunriseHour3;
            sunsetHour = sunsetHour3;
            sunriseHour2 = sunsetMinute;
            sunsetHour2 = sunriseSecond;
        }
        Calendar sunrise = Calendar.getInstance();
        sunrise.setTimeInMillis(timeMillis);
        setCalendar(sunrise, sunriseHour, sunriseMinute, sunsetHour2, sunriseMilliSecond);
        long sunriseTimeMillis2 = sunrise.getTimeInMillis();
        Calendar sunset = Calendar.getInstance();
        sunset.setTimeInMillis(timeMillis);
        setCalendar(sunset, sunsetHour, sunriseHour2, sunsetSecond, sunsetMilliSecond);
        long sunsetTimeMillis2 = sunset.getTimeInMillis();
        if (sunsetTimeMillis2 < timeMillis) {
            sunrise.add(5, 1);
            sunriseTimeMillis2 = sunrise.getTimeInMillis();
        } else if (sunriseTimeMillis2 > timeMillis) {
            sunset.add(5, -1);
            sunsetTimeMillis2 = sunset.getTimeInMillis();
        }
        VSlog.d(TAG, "Location not obtained, now=" + getDateToString(timeMillis, "yyyy-MM-dd HH:mm:ss") + " sunrise=" + getDateToString(sunriseTimeMillis2, "yyyy-MM-dd HH:mm:ss") + " sunset=" + getDateToString(sunsetTimeMillis2, "yyyy-MM-dd HH:mm:ss"));
        return new TwilightState(sunriseTimeMillis2, sunsetTimeMillis2);
    }

    public void saveSunRiseSetTimeMillis(long sunriseTimeMillis, long sunsetTimeMillis) {
        VSlog.d(TAG, "saveSunRiseSetTimeMillis, sunrise=" + getDateToString(sunriseTimeMillis, "yyyy-MM-dd HH:mm:ss") + " sunset=" + getDateToString(sunsetTimeMillis, "yyyy-MM-dd HH:mm:ss"));
        Settings.System.putLongForUser(this.mContext.getContentResolver(), VIVO_SUNSET_TIME_MILLIS, sunsetTimeMillis, -2);
        Settings.System.putLongForUser(this.mContext.getContentResolver(), VIVO_SUNRISE_TIME_MILLIS, sunriseTimeMillis, -2);
    }
}
