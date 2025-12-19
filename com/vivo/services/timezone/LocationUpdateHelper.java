package com.vivo.services.timezone;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.database.Cursor;
import android.icu.util.TimeZone;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.provider.Settings;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.util.Xml;
import com.android.i18n.timezone.CountryTimeZones;
import com.android.i18n.timezone.TimeZoneFinder;
import com.android.i18n.timezone.ZoneInfoDb;
import com.android.server.alarm.VivoAlarmMgrServiceImpl;
import com.android.server.wm.VivoDragDropReport;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.android.timezone.location.lookup.GeoTimeZonesFinder;
import com.vivo.common.utils.VLog;
import java.io.File;
import java.io.StringReader;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import org.xmlpull.v1.XmlPullParser;

/* loaded from: classes.dex */
public class LocationUpdateHelper extends Handler {
    private static final String ACTION_BOOT_COMPLETED = "android.intent.action.BOOT_COMPLETED";
    private static final String ACTION_COUNTRY_CHANGED = "vivo.intent.action.USER_COUNTRY_CHANGE";
    private static final String ACTION_NETWORK_SET_TIMEZONE = "android.intent.action.NETWORK_SET_TIMEZONE";
    private static final String ACTION_SCREEN_ON = "android.intent.action.SCREEN_ON";
    private static final String ACTION_SIGNAL_CHANGED = "android.intent.action.SERVICE_STATE";
    private static final String ACTION_TZDB_INTENT_CONFIG = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_TZDBConfig";
    private static final String ACTION_TZ_INTENT_CONFIG = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_TZConfig";
    private static final String ACTION_WEATHER_BROADCAST = "com.vivo.weather.ACTION_SEND_LOCAL_INFO";
    private static final String CONFIG_ENGINE_VERSION = "v2.0";
    private static final String CONFIG_TYPE = "1";
    private static final String CONFIG_URI = "content://com.vivo.abe.unifiedconfig.provider/configs";
    private static final String DEFAULT_ENUMLAT_COUNTRY = "false";
    private static final String DEFAULT_ENUMLAT_LOATION = "false";
    private static final String DEFAULT_ENUMLAT_PLMN = "false";
    private static final long DELAY_SWITCH_ON_TIME = 120000;
    private static final String INTENT_PREFIX = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_";
    private static final long JUST_BOOT_PERIOD = 300000;
    private static final long LOCATION_CACHE_VALID_TIME = 1800000000000L;
    private static final int LOCAT_GPS = 1;
    private static final int LOCAT_NET = 0;
    private static final int LOCAT_NO_LISTENER = -1;
    private static final int MSG_AUTO_TIME_SWITCH_CHANGE = 0;
    private static final int MSG_EMULATE_LOCATION = 4;
    private static final int MSG_GPS_LOCATION_RESULT_RET = 2;
    private static final int MSG_LOCATION_TIMEOUT = 3;
    private static final int MSG_NET_LOCATION_RESULT_RET = 1;
    private static final int MSG_START_CORRECTION_DELAY = 5;
    private static final String[] MSG_STRING = {"MSG_AUTO_TIME_SWITCH_CHANGE", "MSG_NET_LOCATION_RESULT_RET", "MSG_GPS_LOCATION_RESULT_RET", "MSG_LOCATION_TIMEOUT", "MSG_EMULATE_LOCATION", "MSG_START_CORRECTION_DELAY"};
    private static final String TAG = "LocationUpdateHelper";
    private static final String TZDB_CONFIG_MODULE = "TZDBConfig";
    private static final String TZ_CONFIG_IDENTIFY = "vivo_tz_configuration";
    private static final String TZ_CONFIG_MODULE = "TZConfig";
    private static LocationUpdateHelper mLocationUpdateHelper;
    private long DEFAULT_CORRECTION_INTERVAL;
    private ContentObserver mAutoTimeObserver;
    private ConnectivityManager mConnectivityManager;
    private Context mContext;
    private String mCurrentCountry;
    private int mCurrentLocatListener;
    private String mCurrentTimeZone;
    private boolean mEnableRetry;
    private boolean mEumlateCountry;
    private boolean mEumlateLocation;
    private boolean mEumlatePlmn;
    private final LocationListener mGPSLocationListener;
    private GeoTimeZonesFinder mGeoTimeZonesFinder;
    private boolean mIsAutoTimeZone;
    private long mLastTimeScreenOnToCorrect;
    private LocationManager mLocationManager;
    private final LocationListener mNetworkLocationListener;
    private final BroadcastReceiver mReceiver;
    private boolean[] mSimStatus;
    private final BroadcastReceiver mStableReceiver;
    private TZManagerService mTZManagerService;
    private final String mTZS2Path;
    private TelephonyManager mTelephonyManager;
    private HashMap<String, CountryInfo> mTimeZoneConfig;
    private boolean mTimeZoneOfflineEnable;
    private boolean mTimezoneCorrectionOn;
    private long mUpdateTime;
    private VivoAlarmMgrServiceImpl mVivoAlarmMgrService;

    public static void makeDefaultUpdater(Context context, TZManagerService service, Looper looper, long repeatTime) {
        if (mLocationUpdateHelper == null) {
            mLocationUpdateHelper = new LocationUpdateHelper(context, service, looper, repeatTime);
        }
    }

    public static LocationUpdateHelper getInstance() {
        return mLocationUpdateHelper;
    }

    public LocationUpdateHelper(Context context, TZManagerService service, Looper looper, long repeatTime) {
        super(looper);
        this.mTZS2Path = "/system/usr/offlinetz/tzs2.dat";
        this.mCurrentLocatListener = -1;
        this.DEFAULT_CORRECTION_INTERVAL = 2700000L;
        this.mEumlateLocation = false;
        this.mEumlatePlmn = false;
        this.mEumlateCountry = false;
        this.mTimezoneCorrectionOn = false;
        this.mIsAutoTimeZone = false;
        this.mTimeZoneOfflineEnable = true;
        this.mEnableRetry = true;
        this.mSimStatus = new boolean[2];
        this.mUpdateTime = 0L;
        this.mLastTimeScreenOnToCorrect = 0L;
        this.mCurrentTimeZone = "invalid";
        this.mTimeZoneConfig = new HashMap<>();
        this.mTelephonyManager = null;
        this.mAutoTimeObserver = new ContentObserver(this) { // from class: com.vivo.services.timezone.LocationUpdateHelper.1
            @Override // android.database.ContentObserver
            public void onChange(boolean z) {
                VLog.d(LocationUpdateHelper.TAG, "Auto TimeZone state change");
                Message message = new Message();
                message.what = 0;
                message.arg1 = LocationUpdateHelper.this.isAutoTimeZone() ? 1 : 0;
                LocationUpdateHelper.this.sendMessage(message);
            }
        };
        this.mNetworkLocationListener = new LocationListener() { // from class: com.vivo.services.timezone.LocationUpdateHelper.2
            @Override // android.location.LocationListener
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }

            @Override // android.location.LocationListener
            public void onProviderEnabled(String provider) {
            }

            @Override // android.location.LocationListener
            public void onProviderDisabled(String provider) {
            }

            @Override // android.location.LocationListener
            public void onLocationChanged(Location location) {
                VLog.d(LocationUpdateHelper.TAG, "Net onChanged ");
                double latitude = location.getLatitude();
                double longitude = location.getLongitude();
                LocationUpdateHelper.this.removeMessages(3);
                Message msg = new Message();
                msg.what = 1;
                msg.obj = "" + latitude + "/" + longitude;
                LocationUpdateHelper.this.sendMessage(msg);
            }
        };
        this.mGPSLocationListener = new LocationListener() { // from class: com.vivo.services.timezone.LocationUpdateHelper.3
            @Override // android.location.LocationListener
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }

            @Override // android.location.LocationListener
            public void onProviderEnabled(String provider) {
            }

            @Override // android.location.LocationListener
            public void onProviderDisabled(String provider) {
            }

            @Override // android.location.LocationListener
            public void onLocationChanged(Location location) {
                VLog.d(LocationUpdateHelper.TAG, "G onChanged ");
                double latitude = location.getLatitude();
                double longitude = location.getLongitude();
                LocationUpdateHelper.this.removeMessages(3);
                Message msg = new Message();
                msg.what = 2;
                msg.obj = "" + latitude + "/" + longitude;
                LocationUpdateHelper.this.sendMessage(msg);
            }
        };
        this.mStableReceiver = new BroadcastReceiver() { // from class: com.vivo.services.timezone.LocationUpdateHelper.4
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                VLog.d(LocationUpdateHelper.TAG, "mStableReceiver:" + intent.getAction());
                if (LocationUpdateHelper.ACTION_COUNTRY_CHANGED.equals(intent.getAction())) {
                    String country = LocationUpdateHelper.this.getCurrentCountry();
                    if (LocationUpdateHelper.this.mCurrentCountry.equalsIgnoreCase(country)) {
                        VLog.d(LocationUpdateHelper.TAG, "country is not changed");
                        return;
                    } else if (LocationUpdateHelper.this.mIsAutoTimeZone) {
                        LocationUpdateHelper.this.updateCountry("received the ACTION_COUNTRY_CHANGED", country);
                        return;
                    } else {
                        LocationUpdateHelper.this.mCurrentCountry = country;
                        VLog.d(LocationUpdateHelper.TAG, "AutoTimeZone is closed! ignore this ACTION_COUNTRY_CHANGED.");
                        return;
                    }
                }
                if (LocationUpdateHelper.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
                    LocationUpdateHelper.this.loadTimeZoneConfig();
                    if (LocationUpdateHelper.this.mIsAutoTimeZone && !LocationUpdateHelper.this.isSingleTimeZoneCountry(LocationUpdateHelper.this.mCurrentCountry)) {
                        LocationUpdateHelper.this.onTimeZoneConfigChange();
                        return;
                    }
                    return;
                }
                if (LocationUpdateHelper.ACTION_TZ_INTENT_CONFIG.equals(intent.getAction())) {
                    LocationUpdateHelper.this.loadTimeZoneConfig();
                    if (LocationUpdateHelper.this.mIsAutoTimeZone && !LocationUpdateHelper.this.isSingleTimeZoneCountry(LocationUpdateHelper.this.mCurrentCountry)) {
                        LocationUpdateHelper.this.onTimeZoneConfigChange();
                        return;
                    }
                    return;
                }
                if (LocationUpdateHelper.ACTION_SIGNAL_CHANGED.equals(intent.getAction())) {
                    Bundle bundle = intent.getExtras();
                    int voiceRegState = bundle.getInt("voiceRegState");
                    boolean signal = voiceRegState == 0;
                    int num = intent.getIntExtra("slot", -1);
                    VLog.d(LocationUpdateHelper.TAG, "Num:" + num + "--signal:" + signal);
                    if (LocationUpdateHelper.this.isSingleTimeZoneCountry(LocationUpdateHelper.this.mCurrentCountry) || !LocationUpdateHelper.this.isAllCountryDispatchNitz(LocationUpdateHelper.this.mCurrentCountry)) {
                        LocationUpdateHelper.this.recordSignal(signal, num);
                        return;
                    } else {
                        LocationUpdateHelper.this.handleSignalChanged(signal, num);
                        return;
                    }
                }
                if (LocationUpdateHelper.this.isEmulateCountry() && LocationUpdateHelper.ACTION_SCREEN_ON.equals(intent.getAction()) && !LocationUpdateHelper.this.getCurrentCountry().equals(LocationUpdateHelper.this.mCurrentCountry)) {
                    LocationUpdateHelper.this.updateCountry("in emulate testing, find emulate country code changed", LocationUpdateHelper.this.getCurrentCountry());
                    LocationUpdateHelper.this.trigerUpdateTimeZone("updateCountry");
                }
            }
        };
        this.mReceiver = new BroadcastReceiver() { // from class: com.vivo.services.timezone.LocationUpdateHelper.5
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                String action = intent.getAction();
                VLog.d(LocationUpdateHelper.TAG, "mReceiver:" + action);
                if (action != null) {
                    if (LocationUpdateHelper.ACTION_WEATHER_BROADCAST.equals(action)) {
                        if (!LocationUpdateHelper.this.isEmulateLocation()) {
                            try {
                                LocationUpdateHelper.this.processWeatherBroadcast(intent);
                                return;
                            } catch (Exception e) {
                                VLog.d(LocationUpdateHelper.TAG, "processWeatherBroadcast error:" + e.toString());
                                return;
                            }
                        }
                        return;
                    }
                    if (LocationUpdateHelper.ACTION_SCREEN_ON.equals(action)) {
                        LocationUpdateHelper.this.processScreenOnEvent();
                    }
                }
            }
        };
        this.mContext = context;
        this.DEFAULT_CORRECTION_INTERVAL = repeatTime;
        this.mTZManagerService = service;
        try {
            File geoDataFile = new File("/system/usr/offlinetz/tzs2.dat");
            this.mGeoTimeZonesFinder = GeoTimeZonesFinder.create(geoDataFile);
            VLog.d(TAG, "tzs2 open success");
        } catch (Exception e) {
            VLog.d(TAG, "tzs2 open failed" + e.toString());
            e.printStackTrace();
        }
        this.mEumlateLocation = "true".equals(SystemProperties.get("temp.timezone.check.emulatelocation", "false"));
        this.mEumlatePlmn = "true".equals(SystemProperties.get("temp.timezone.check.emulateplmn", "false"));
        this.mEumlateCountry = "true".equals(SystemProperties.get("temp.timezone.check.emulatecountry", "false"));
        this.mConnectivityManager = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        this.mLocationManager = (LocationManager) this.mContext.getSystemService("location");
        this.mVivoAlarmMgrService = VivoAlarmMgrServiceImpl.getInstance();
        this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor("auto_time_zone"), true, this.mAutoTimeObserver);
        this.mIsAutoTimeZone = isAutoTimeZone();
        this.mCurrentCountry = getCurrentCountry();
        IntentFilter filter = new IntentFilter();
        filter.addAction(ACTION_COUNTRY_CHANGED);
        filter.addAction(ACTION_BOOT_COMPLETED);
        filter.addAction(ACTION_TZ_INTENT_CONFIG);
        filter.addAction(ACTION_TZDB_INTENT_CONFIG);
        filter.addAction(ACTION_SIGNAL_CHANGED);
        if (isEmulateCountry() && isEmulateLocation()) {
            filter.addAction(ACTION_SCREEN_ON);
        }
        context.registerReceiver(this.mStableReceiver, filter, null, this, 2);
        initDefaultTimeZoneConfig();
        this.mSimStatus[0] = false;
        this.mSimStatus[1] = false;
        this.mLastTimeScreenOnToCorrect = SystemClock.elapsedRealtime();
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        if (msg != null) {
            VLog.d(TAG, "handleMessage what = " + getMessageAction(msg.what));
            switch (msg.what) {
                case 0:
                    processAutoTimeSwitchEvent(msg.arg1 == 1);
                    break;
                case 1:
                    handleLocationResult((String) msg.obj, 0);
                    break;
                case 2:
                    handleLocationResult((String) msg.obj, 1);
                    break;
                case 3:
                    if (msg.arg1 == 1) {
                        VLog.d(TAG, "Timeout!  remove G linstner mEnableRetry:" + this.mEnableRetry);
                        if (!isEmulateLocation()) {
                            this.mLocationManager.removeUpdates(this.mGPSLocationListener);
                            this.mCurrentLocatListener = -1;
                        }
                        if (isNetworkConnected() && this.mEnableRetry) {
                            trigerUpdateTimeZone("gps location failed,force net");
                            this.mEnableRetry = false;
                            break;
                        }
                    } else {
                        VLog.d(TAG, "Timeout!  remove NET linstner mEnableRetry:" + this.mEnableRetry);
                        if (!isEmulateLocation()) {
                            this.mLocationManager.removeUpdates(this.mNetworkLocationListener);
                            this.mCurrentLocatListener = -1;
                        }
                        if (this.mEnableRetry) {
                            trigerUpdateTimeZone("net location failed,force gps");
                            this.mEnableRetry = false;
                            break;
                        }
                    }
                    break;
                case 4:
                    Location location = getEmulateLocation(msg.arg1);
                    if (location != null) {
                        if (msg.arg1 == 1) {
                            this.mGPSLocationListener.onLocationChanged(location);
                            break;
                        } else {
                            this.mNetworkLocationListener.onLocationChanged(location);
                            break;
                        }
                    }
                    break;
                case 5:
                    switchOnTimezoneCorrection(this.mCurrentCountry);
                    this.mEnableRetry = true;
                    trigerUpdateTimeZone("lost signal");
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void processScreenOnEvent() {
        long thisTimeScreenOn = SystemClock.elapsedRealtime();
        if (thisTimeScreenOn - this.mLastTimeScreenOnToCorrect > this.DEFAULT_CORRECTION_INTERVAL) {
            this.mEnableRetry = true;
            trigerUpdateTimeZone("screen on leads correction");
            this.mLastTimeScreenOnToCorrect = thisTimeScreenOn;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void trigerUpdateTimeZone(String reason) {
        VLog.d(TAG, "trigerUpdateTimeZone ---" + reason);
        if (!isEmulateCountry() && !isEmulateLocation()) {
            String plmn = getPlmnByCardNum(0);
            if (plmn != null && isSupportNitz(plmn)) {
                if (this.mSimStatus[0]) {
                    VLog.d(TAG, "1st has signal and support nitz, do nothing");
                    return;
                }
                VLog.d(TAG, "1st support NITZ but now it can not get the signal");
            }
            String plmn2 = getPlmnByCardNum(1);
            if (plmn2 != null && isSupportNitz(plmn2)) {
                if (this.mSimStatus[1]) {
                    VLog.d(TAG, "2nd has signal and support nitz, do nothing");
                    return;
                }
                VLog.d(TAG, "2nd support NITZ but now it can not get the signal");
            }
        }
        if (reason.indexOf("force gps") != -1) {
            startLocation(1);
            return;
        }
        if (reason.indexOf("force net") != -1) {
            startLocation(0);
            return;
        }
        if ("updateCountry".equals(reason)) {
            LaunchNewRoundLocate();
            return;
        }
        Location location = getLastLocation();
        if (location != null) {
            long v = SystemClock.elapsedRealtimeNanos() - location.getElapsedRealtimeNanos();
            VLog.d(TAG, "diff:" + v);
            if (Math.abs(v) < LOCATION_CACHE_VALID_TIME) {
                VLog.d(TAG, "use last info");
                updateTimeZone("" + location.getLatitude(), "" + location.getLongitude());
                return;
            } else {
                LaunchNewRoundLocate();
                return;
            }
        }
        LaunchNewRoundLocate();
    }

    private void LaunchNewRoundLocate() {
        this.mEnableRetry = true;
        if (isNetworkConnected()) {
            startLocation(0);
        } else {
            startLocation(1);
        }
    }

    private void updateTimeZone(String latitude, String longitude) {
        String timeZone = getTimeZone(latitude, longitude);
        if ("America/SitkaAmerica/Metlakatla".equals(timeZone)) {
            timeZone = "America/Metlakatla";
        }
        updateTimeZone(timeZone);
    }

    private void updateTimeZone(String timeZone) {
        VLog.d(TAG, "updateTimeZone  zone:" + timeZone + " old timezone is=" + this.mCurrentTimeZone);
        if (timeZone == null) {
            VLog.d(TAG, "Invalid timezone id " + timeZone);
            return;
        }
        if (timeZone.equals(this.mCurrentTimeZone)) {
            VLog.d(TAG, "no need update timezone,no change!");
            return;
        }
        if (TextUtils.isEmpty(timeZone) || !checkTimeZoneIdAvailable(timeZone)) {
            VLog.d(TAG, "Invalid timezone id " + timeZone);
            return;
        }
        this.mVivoAlarmMgrService.setTimeZoneImpl(timeZone);
        this.mCurrentTimeZone = timeZone;
        this.mUpdateTime = SystemClock.elapsedRealtime();
        if (timeZone != null && timeZone.length() <= 91) {
            SystemProperties.set("persist.radio.vivo.zone", timeZone);
        }
    }

    private void startLocation(int type) {
        if (hasMessages(3)) {
            VLog.d(TAG, "... ,cancle this !");
            return;
        }
        if (isEmulateLocation()) {
            Message msg = new Message();
            msg.arg1 = type;
            msg.what = 4;
            sendMessage(msg);
        } else if (type == 0) {
            this.mLocationManager.requestLocationUpdates("network", 0L, 0.0f, this.mNetworkLocationListener);
            this.mCurrentLocatListener = 0;
        } else {
            this.mLocationManager.requestLocationUpdates("gps", 0L, 0.0f, this.mGPSLocationListener);
            this.mCurrentLocatListener = 1;
        }
        VLog.d(TAG, "start with type=" + type);
        setLocationTimeoutCheck(type);
    }

    private void handleLocationResult(String location, int locatType) {
        VLog.d(TAG, "handleResult Type=" + locatType);
        String[] l = location.split("/");
        updateTimeZone(l[0], l[1]);
        if (locatType == 0) {
            this.mLocationManager.removeUpdates(this.mNetworkLocationListener);
            this.mCurrentLocatListener = -1;
            removeMessages(1);
        } else {
            this.mLocationManager.removeUpdates(this.mGPSLocationListener);
            this.mCurrentLocatListener = -1;
            removeMessages(2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void processWeatherBroadcast(Intent intent) {
        HashMap<String, String> info = (HashMap) intent.getSerializableExtra("local_info");
        if (info == null) {
            return;
        }
        String latitude = info.get("latitude");
        String longitude = info.get("longitude");
        info.get("locality");
        info.get("countryCode");
        info.get("province");
        String plmn = getPlmnByCardNum(0);
        if (plmn != null && isSupportNitz(plmn)) {
            if (this.mSimStatus[0]) {
                VLog.d(TAG, "1st has signal and support nitz, do nothing");
                return;
            }
            VLog.d(TAG, "processWeatherBroadcast 1st support NITZ but now it can not get the signal");
        }
        String plmn2 = getPlmnByCardNum(1);
        if (plmn2 != null && isSupportNitz(plmn2)) {
            if (this.mSimStatus[1]) {
                VLog.d(TAG, "2nd has signal and support nitz, do nothing");
                return;
            }
            VLog.d(TAG, "processWeatherBroadcast 2nd support NITZ but now it can not get the signal");
        }
        if (SystemClock.elapsedRealtime() - this.mUpdateTime <= this.DEFAULT_CORRECTION_INTERVAL) {
            VLog.d(TAG, "processWeatherBroadcast not match the condition, ignore update timezone");
        } else {
            updateTimeZone(latitude, longitude);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateCountry(String reason, String country) {
        VLog.d(TAG, "updateCountry:" + country + ",reason:" + reason);
        this.mCurrentCountry = country;
        if (isSingleTimeZoneCountry(this.mCurrentCountry)) {
            if (isTimezoneCorrectionOn()) {
                switchOffTimezoneCorrection("now in single timezone country, switch off timezone correction");
                return;
            }
            return;
        }
        if (isAllCountryDispatchNitz(this.mCurrentCountry)) {
            if (isDeviceHasSignal() && isTimezoneCorrectionOn()) {
                switchOffTimezoneCorrection("current country support nitz and the device has signal");
                return;
            }
            if (!isDeviceHasSignal() && !isTimezoneCorrectionOn() && !hasMessages(5)) {
                VLog.d(TAG, "the country support nitz but now there is no signal");
                switchOnTimezoneCorrection(this.mCurrentCountry);
                this.mEnableRetry = true;
                trigerUpdateTimeZone("updateCountry");
                return;
            }
            return;
        }
        VLog.d(TAG, "current country does not support nitz");
        if (!isTimezoneCorrectionOn()) {
            switchOnTimezoneCorrection(this.mCurrentCountry);
            this.mEnableRetry = true;
            trigerUpdateTimeZone("updateCountry");
        }
    }

    private void processAutoTimeSwitchEvent(boolean isAutoTimeZone) {
        VLog.d(TAG, "processAutoTimeSwitchEvent " + isAutoTimeZone);
        this.mIsAutoTimeZone = isAutoTimeZone;
        if (isAutoTimeZone) {
            updateCountry("auto time zone start", getCurrentCountry());
            return;
        }
        if (hasMessages(5)) {
            VLog.d(TAG, "cancel autotime zone when delay period");
            removeMessages(5);
        }
        if (isTimezoneCorrectionOn()) {
            switchOffTimezoneCorrection("auto time zone closed");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void recordSignal(boolean signal, int num) {
        if (num != 0 && num != 1) {
            return;
        }
        this.mSimStatus[num] = signal;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSignalChanged(boolean signal, int num) {
        VLog.d(TAG, "handleSignalChanged --signal=" + signal + " --Num=" + num);
        if (num != 0 && num != 1) {
            return;
        }
        this.mSimStatus[num] = signal;
        if (signal) {
            if (hasMessages(5)) {
                removeMessages(5);
                return;
            } else {
                if (isTimezoneCorrectionOn()) {
                    switchOffTimezoneCorrection("the current country --" + this.mCurrentCountry + " support NITZ and the signal recovery");
                    return;
                }
                return;
            }
        }
        if (this.mIsAutoTimeZone && !isDeviceHasSignal() && !isTimezoneCorrectionOn() && !hasMessages(5)) {
            maybeSwitchOnCorrection();
        }
    }

    private void maybeSwitchOnCorrection() {
        VLog.d(TAG, "send the MSG_START_CORRECTION_DELAY msg in a NITZable country");
        delaySwitchOnCorrection();
        if (SystemClock.elapsedRealtime() < 300000) {
            this.mEnableRetry = true;
            trigerUpdateTimeZone("the device need to check its timezone once after boot in us-like country");
        }
    }

    private void delaySwitchOnCorrection() {
        if (hasMessages(5)) {
            VLog.d(TAG, "the delay starting msg already exists in the queue");
            return;
        }
        Message msg = new Message();
        msg.what = 5;
        sendMessageDelayed(msg, DELAY_SWITCH_ON_TIME);
    }

    private void switchOnTimezoneCorrection(String country) {
        VLog.d(TAG, "switchOnTimezoneCorrection in:" + country);
        if (isTimezoneCorrectionOn()) {
            VLog.d(TAG, "correction already switch on");
            return;
        }
        clearMessage();
        IntentFilter filter = new IntentFilter();
        filter.addAction(ACTION_WEATHER_BROADCAST);
        filter.addAction(ACTION_SCREEN_ON);
        this.mContext.registerReceiver(this.mReceiver, filter, null, this, 2);
        setTimezoneCorrectionStatus(true);
    }

    private void switchOffTimezoneCorrection(String reason) {
        VLog.d(TAG, "switchOffTimezoneCorrection reason:" + reason + " isTimezoneCorrectionOn:" + isTimezoneCorrectionOn());
        if (!isTimezoneCorrectionOn()) {
            return;
        }
        clearMessage();
        this.mContext.unregisterReceiver(this.mReceiver);
        setTimezoneCorrectionStatus(false);
        this.mCurrentTimeZone = "invalid";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isSingleTimeZoneCountry(String countryCode) {
        if (countryCode == null || "".equals(countryCode)) {
            return false;
        }
        if ("cn".equalsIgnoreCase(countryCode)) {
            return true;
        }
        CountryTimeZones countryTimeZones = TimeZoneFinder.getInstance().lookupCountryTimeZones(countryCode);
        if (countryTimeZones != null) {
            List<CountryTimeZones.TimeZoneMapping> timeZoneMappings = countryTimeZones.getTimeZoneMappings();
            TimeZone defaultTimeZone = countryTimeZones.getDefaultTimeZone();
            return true ^ countryUsesDifferentOffsets(timeZoneMappings, defaultTimeZone);
        }
        VLog.d(TAG, "current country " + countryCode + " is invalid, as default, it is not a single tz country");
        return false;
    }

    private boolean countryUsesDifferentOffsets(List<CountryTimeZones.TimeZoneMapping> timezoneMappings, TimeZone defaultTimeZone) {
        if (timezoneMappings == null || timezoneMappings.isEmpty() || defaultTimeZone == null) {
            VLog.d(TAG, "should not happened, no timezone data for this country");
            return false;
        }
        if (timezoneMappings.size() == 1) {
            return false;
        }
        long whenMillis = System.currentTimeMillis();
        String countryDefaultTZID = defaultTimeZone.getID();
        int countryDefaultOffset = defaultTimeZone.getOffset(whenMillis);
        for (CountryTimeZones.TimeZoneMapping timezoneMapping : timezoneMappings) {
            if (!timezoneMapping.getTimeZoneId().equals(countryDefaultTZID)) {
                TimeZone timezone = timezoneMapping.getTimeZone();
                int candidateOffset = timezone.getOffset(whenMillis);
                if (countryDefaultOffset != candidateOffset) {
                    VLog.d(TAG, "in multiple timezone country");
                    return true;
                }
            }
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isAllCountryDispatchNitz(String country) {
        if (country == null || "".equals(country)) {
            return false;
        }
        CountryInfo countryInfo = this.mTimeZoneConfig.get(country);
        if (countryInfo != null && "true".equals(countryInfo.mEnableNITZ)) {
            return true;
        }
        VLog.d(TAG, "the current country " + country + " is invalid, as default, all country not dispatch nitz");
        return false;
    }

    private boolean isSupportNitz(String plmn) {
        if (plmn == null || "".equals(plmn)) {
            return false;
        }
        if (isAllCountryDispatchNitz(this.mCurrentCountry)) {
            return true;
        }
        CountryInfo countryInfo = this.mTimeZoneConfig.get(this.mCurrentCountry);
        if (countryInfo == null) {
            return false;
        }
        VLog.d(TAG, "config nitz data!");
        Boolean v = countryInfo.mPlmnInfo.get(plmn);
        if (v != null) {
            return v.booleanValue();
        }
        return countryInfo.mDefaultPlmnNITZ;
    }

    private boolean isNetworkConnected() {
        NetworkInfo activeInfo = this.mConnectivityManager.getActiveNetworkInfo();
        if (activeInfo == null || !activeInfo.isConnected()) {
            VLog.d(TAG, "isNeworkConnected false");
            return false;
        }
        VLog.d(TAG, "isNeworkConnected true");
        return true;
    }

    private boolean isTimezoneCorrectionOn() {
        return this.mTimezoneCorrectionOn;
    }

    private boolean isDeviceHasSignal() {
        return this.mSimStatus[0] || this.mSimStatus[1];
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isAutoTimeZone() {
        try {
            return Settings.Global.getInt(this.mContext.getContentResolver(), "auto_time_zone") > 0;
        } catch (Exception e) {
            VLog.v(TAG, e.toString());
            return false;
        }
    }

    public boolean shouldInterceptNITZ() {
        if (isEmulateCountry() && isEmulateLocation()) {
            return true;
        }
        return (!isTimezoneCorrectionOn() || "invalid".equals(this.mCurrentTimeZone) || "".equals(this.mCurrentTimeZone) || this.mCurrentTimeZone == null) ? false : true;
    }

    Location getLastLocation() {
        if (isEmulateLocation()) {
            return null;
        }
        Location loc1 = this.mLocationManager.getLastKnownLocation("network");
        Location loc2 = this.mLocationManager.getLastKnownLocation("gps");
        if (loc1 == null && loc2 == null) {
            return null;
        }
        if (loc1 == null || loc2 == null) {
            return loc1 == null ? loc2 : loc1;
        }
        if (loc1.getElapsedRealtimeNanos() - loc2.getElapsedRealtimeNanos() > 0) {
            return loc1;
        }
        return loc2;
    }

    private String getTimeZone(String latitude, String longitude) {
        String timeZone = null;
        if (this.mTimeZoneOfflineEnable && (((timeZone = queryTimeZoneOffline(latitude, longitude)) == null || "".equals(timeZone) || timeZone.contains("error")) && isNetworkConnected())) {
            VLog.d(TAG, "queryTimeZoneOffline failed:");
        }
        return timeZone;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getCurrentCountry() {
        if (isEmulateCountry()) {
            VLog.d(TAG, "use EmulateCountry");
            return SystemProperties.get("temp.timezone.check.emulatecountrycode", "us");
        }
        String mcc = SystemProperties.get("persist.radio.vivo.mcc", "");
        VLog.d(TAG, "mcc=" + mcc);
        if (!"".equals(mcc)) {
            try {
                return MccTable.countryCodeForMcc(Integer.parseInt(mcc));
            } catch (Exception e) {
                VLog.d(TAG, "mcc convert countrycode failed! mcc=" + mcc + " exception:" + e.toString());
            }
        }
        VLog.d(TAG, "can not get a valid country");
        return "";
    }

    private String getPlmn() {
        if (isEmulatePlmn()) {
            String plmn = getEmulatePlmn();
            return plmn;
        }
        String plmn2 = getRealPlmn();
        return plmn2;
    }

    private String getRealPlmn() {
        String plmn = getPhonePlmn(0);
        if (plmn == null) {
            return getPhonePlmn(1);
        }
        return plmn;
    }

    private String getPhonePlmn(int index) {
        if (this.mTelephonyManager == null) {
            this.mTelephonyManager = (TelephonyManager) this.mContext.getSystemService("phone");
        }
        if (this.mTelephonyManager == null) {
            VLog.d(TAG, "Can't get TelephonyManager service,may be the service is not init!");
            return null;
        }
        int subId = getSubId(0);
        if (subId == -1) {
            VLog.d(TAG, "Can't get 0 subID");
            subId = getSubId(1);
            if (subId == -1) {
                VLog.d(TAG, "Can't get 1st subID");
                return null;
            }
        }
        return this.mTelephonyManager.getNetworkOperator(subId);
    }

    private int getSubId(int num) {
        int[] subIds = SubscriptionManager.getSubId(num);
        if (subIds == null || subIds.length < 1) {
            return -1;
        }
        int subId = subIds[0];
        return subId;
    }

    private String getPlmnByCardNum(int num) {
        if (isEmulatePlmn()) {
            return getEmulatePlmn();
        }
        if (this.mTelephonyManager == null) {
            this.mTelephonyManager = (TelephonyManager) this.mContext.getSystemService("phone");
        }
        if (this.mTelephonyManager == null) {
            VLog.d(TAG, "Can't get TelephonyManager service,may be the service is not init!");
            return null;
        }
        int subId = getSubId(num);
        if (subId == -1) {
            return null;
        }
        return this.mTelephonyManager.getNetworkOperator(subId);
    }

    String getMessageAction(int action) {
        if (action < MSG_STRING.length) {
            return MSG_STRING[action];
        }
        return String.valueOf(action);
    }

    private void setLocationTimeoutCheck(int type) {
        Message msg = new Message();
        msg.what = 3;
        msg.arg1 = type;
        sendMessageDelayed(msg, 10000L);
    }

    private void setTimezoneCorrectionStatus(boolean value) {
        this.mTimezoneCorrectionOn = value;
    }

    private String queryTimeZoneOffline(String lat, String lon) {
        if (this.mGeoTimeZonesFinder == null) {
            VLog.d(TAG, "SHOULD NOT happen, tzs2 is not exists.");
            return "";
        }
        String timeZone = null;
        try {
            List<String> timezones = this.mGeoTimeZonesFinder.findTimeZonesForLatLng(Double.parseDouble(lat), Double.parseDouble(lon));
            VLog.d(TAG, "query results:" + timezones);
            if (timezones.size() == 1) {
                timeZone = timezones.get(0);
            } else if (timezones.size() > 1) {
                timeZone = timezones.get(0);
                if ("Asia/Pyongyang".equals(timezones.get(0)) && "Asia/Shanghai".equals(timezones.get(1))) {
                    timeZone = timezones.get(1);
                }
            }
            VLog.d(TAG, "query result:" + timeZone);
        } catch (Exception e) {
            VLog.d(TAG, "tzs2 query failed" + e.toString());
            e.printStackTrace();
        }
        return timeZone;
    }

    private void clearMessage() {
        if (hasMessages(3)) {
            if (this.mCurrentLocatListener == 0) {
                this.mLocationManager.removeUpdates(this.mNetworkLocationListener);
            } else if (this.mCurrentLocatListener == 1) {
                this.mLocationManager.removeUpdates(this.mGPSLocationListener);
            }
            removeMessages(3);
        }
        removeMessages(1);
        removeMessages(2);
        removeMessages(4);
        removeMessages(5);
    }

    private boolean checkTimeZoneIdAvailable(String zoneId) {
        if (TextUtils.isEmpty(zoneId)) {
            return false;
        }
        try {
            return ZoneInfoDb.getInstance().hasTimeZone(zoneId);
        } catch (Exception e) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isEmulateCountry() {
        return this.mEumlateCountry;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isEmulateLocation() {
        return this.mEumlateLocation;
    }

    private boolean isEmulatePlmn() {
        return this.mEumlatePlmn;
    }

    private Location getEmulateLocation(int locatType) {
        VLog.d(TAG, "use EmulateLocation");
        Location location = new Location(locatType == 0 ? "network" : "gps");
        location.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
        String value = SystemProperties.get("temp.timezone.check.emulatepos", "");
        String[] ls = value.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        if (ls.length == 2) {
            try {
                location.setLatitude(Double.valueOf(ls[0]).doubleValue());
                location.setLongitude(Double.valueOf(ls[1]).doubleValue());
                return location;
            } catch (Exception e) {
                VLog.d(TAG, "invalid");
                return null;
            }
        }
        VLog.d(TAG, "can't get emulate");
        return null;
    }

    private String getEmulatePlmn() {
        return SystemProperties.get("temp.timezone.check.emulateplmnid", "");
    }

    static class CountryInfo {
        public String mCountryCode;
        public boolean mDefaultPlmnNITZ;
        public String mEnableNITZ;
        public HashMap<String, Boolean> mPlmnInfo = new HashMap<>();

        CountryInfo() {
        }
    }

    private void initDefaultTimeZoneConfig() {
        String[] enableNITZCountries = {"cn", "us", VivoDragDropReport.REPORT_ID_KEY};
        String[] disableNITZCountries = {"aq", "au", "br", "ca", "cd", "cl", "ec", "es", "fm", "gl", "ki", "kz", "mn", "mx", "nz", "pf", "pg", "pt", "ru", "ua", "um"};
        for (String countryCode : enableNITZCountries) {
            CountryInfo ci = new CountryInfo();
            ci.mEnableNITZ = "true";
            ci.mCountryCode = countryCode;
            this.mTimeZoneConfig.put(countryCode, ci);
        }
        for (String countryCode2 : disableNITZCountries) {
            CountryInfo ci2 = new CountryInfo();
            ci2.mEnableNITZ = "false";
            ci2.mCountryCode = countryCode2;
            this.mTimeZoneConfig.put(countryCode2, ci2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadTimeZoneConfig() {
        VLog.d(TAG, "loadTimeZoneConfig");
        try {
            readConfig("content://com.vivo.abe.unifiedconfig.provider/configs", TZ_CONFIG_MODULE, "1", CONFIG_ENGINE_VERSION, TZ_CONFIG_IDENTIFY);
        } catch (Exception e) {
            VLog.d(TAG, "loadTimeZoneConfig:" + e.toString());
        }
        dumpTimeZoneConfig();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onTimeZoneConfigChange() {
        VLog.d(TAG, "onTimeZoneConfigChange current country is " + this.mCurrentCountry);
        if (isSingleTimeZoneCountry(this.mCurrentCountry)) {
            if (isTimezoneCorrectionOn()) {
                switchOffTimezoneCorrection("now in single timezone country, switch off timezone correction");
                return;
            }
            return;
        }
        if (isAllCountryDispatchNitz(this.mCurrentCountry)) {
            if (isDeviceHasSignal() && isTimezoneCorrectionOn()) {
                switchOffTimezoneCorrection("current country support nitz and the device has signal");
                return;
            }
            if (!isDeviceHasSignal() && !isTimezoneCorrectionOn() && !hasMessages(5)) {
                VLog.d(TAG, "the country support nitz but now there is no signal");
                switchOnTimezoneCorrection(this.mCurrentCountry);
                this.mEnableRetry = true;
                trigerUpdateTimeZone("the country support nitz but now there is no signal");
                return;
            }
            return;
        }
        VLog.d(TAG, "current country does not support nitz");
        if (!isTimezoneCorrectionOn()) {
            switchOnTimezoneCorrection(this.mCurrentCountry);
            this.mEnableRetry = true;
            trigerUpdateTimeZone("the country does not support nitz");
        }
    }

    private void readConfig(String uri, String moduleName, String type, String version, String identifier) {
        ContentResolver resolver = this.mContext.getContentResolver();
        String[] selectionArgs = {moduleName, type, version, identifier};
        Cursor cursor = null;
        try {
            try {
                cursor = resolver.query(Uri.parse(uri), null, null, selectionArgs, null);
                if (cursor != null) {
                    cursor.moveToFirst();
                    if (cursor.getCount() > 0) {
                        while (!cursor.isAfterLast()) {
                            cursor.getString(cursor.getColumnIndex(VivoDragDropReport.REPORT_ID_KEY));
                            cursor.getString(cursor.getColumnIndex("identifier"));
                            cursor.getString(cursor.getColumnIndex("fileversion"));
                            byte[] filecontent = cursor.getBlob(cursor.getColumnIndex("filecontent"));
                            String applists = new String(filecontent, "UTF-8");
                            VLog.d(TAG, "getConfig Notify.xml:\n  " + applists);
                            StringReader reader = new StringReader(applists);
                            parseTZConfig(reader);
                            cursor.moveToNext();
                        }
                    } else {
                        VLog.e(TAG, "no TimeZone config data");
                    }
                }
                if (cursor == null) {
                    return;
                }
            } catch (Exception e) {
                VLog.e(TAG, "read TimeZone Config error:" + e);
                if (0 == 0) {
                    return;
                }
            }
            cursor.close();
        } catch (Throwable th) {
            if (0 != 0) {
                cursor.close();
            }
            throw th;
        }
    }

    private void parseTZConfig(StringReader reader) throws Exception {
        HashMap<String, CountryInfo> info = new HashMap<>();
        try {
            XmlPullParser parser = Xml.newPullParser();
            parser.setInput(reader);
            for (int eventType = parser.getEventType(); eventType != 1; eventType = parser.next()) {
                switch (eventType) {
                    case 2:
                        String name = parser.getName();
                        VLog.d(TAG, "parseTZConfig tag:" + name);
                        if ("country".equals(name)) {
                            CountryInfo countryInfo = parseCountry(parser);
                            if (countryInfo == null) {
                                throw new Exception("parse country info error");
                            }
                            info.put(countryInfo.mCountryCode, countryInfo);
                            break;
                        } else if ("offlineswitch".equals(name)) {
                            String v = parser.getText();
                            if (v != null) {
                                this.mTimeZoneOfflineEnable = "on".equals(v);
                            }
                            break;
                        } else {
                            break;
                        }
                }
            }
            this.mTimeZoneConfig = info;
        } catch (Exception e) {
            VLog.d(TAG, "----error:parseTZConfig " + e.toString());
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:34:0x00cc A[Catch: Exception -> 0x00d4, TRY_LEAVE, TryCatch #0 {Exception -> 0x00d4, blocks: (B:16:0x0074, B:19:0x007b, B:21:0x007f, B:24:0x008e, B:26:0x00b6, B:29:0x00bf, B:30:0x00c7, B:34:0x00cc), top: B:41:0x0074 }] */
    /* JADX WARN: Removed duplicated region for block: B:48:0x00cb A[SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private com.vivo.services.timezone.LocationUpdateHelper.CountryInfo parseCountry(org.xmlpull.v1.XmlPullParser r8) throws java.lang.Exception {
        /*
            r7 = this;
            com.vivo.services.timezone.LocationUpdateHelper$CountryInfo r0 = new com.vivo.services.timezone.LocationUpdateHelper$CountryInfo
            r0.<init>()
            r1 = 0
            r0.mDefaultPlmnNITZ = r1
            int r1 = r8.getAttributeCount()
            r2 = 0
        Ld:
            java.lang.String r3 = "LocationUpdateHelper"
            if (r2 >= r1) goto L73
            java.lang.String r4 = r8.getAttributeName(r2)
            java.lang.StringBuilder r5 = new java.lang.StringBuilder
            r5.<init>()
            java.lang.String r6 = "country-----attr:"
            java.lang.StringBuilder r5 = r5.append(r6)
            java.lang.StringBuilder r5 = r5.append(r4)
            java.lang.String r6 = " value:"
            java.lang.StringBuilder r5 = r5.append(r6)
            java.lang.String r6 = r8.getAttributeValue(r2)
            java.lang.StringBuilder r5 = r5.append(r6)
            java.lang.String r5 = r5.toString()
            com.vivo.common.utils.VLog.d(r3, r5)
            java.lang.String r3 = "countryCode"
            boolean r3 = r3.equals(r4)
            if (r3 == 0) goto L4a
            java.lang.String r3 = r8.getAttributeValue(r2)
            r0.mCountryCode = r3
            goto L70
        L4a:
            java.lang.String r3 = "enableNITZ"
            boolean r3 = r3.equals(r4)
            if (r3 == 0) goto L5a
            java.lang.String r3 = r8.getAttributeValue(r2)
            r0.mEnableNITZ = r3
            goto L70
        L5a:
            java.lang.String r3 = "defaultPlmnNITZ"
            boolean r3 = r3.equals(r4)
            if (r3 == 0) goto L70
            java.lang.String r3 = "true"
            java.lang.String r5 = r8.getAttributeValue(r2)
            boolean r3 = r3.equals(r5)
            r0.mDefaultPlmnNITZ = r3
        L70:
            int r2 = r2 + 1
            goto Ld
        L73:
            r2 = 0
            int r4 = r8.next()     // Catch: java.lang.Exception -> Ld4
        L78:
            r5 = 1
            if (r4 == r5) goto Ld2
            switch(r4) {
                case 0: goto Lc8;
                case 1: goto L7e;
                case 2: goto L8e;
                case 3: goto L7f;
                default: goto L7e;
            }     // Catch: java.lang.Exception -> Ld4
        L7e:
            goto Lc9
        L7f:
            java.lang.String r5 = "country"
            java.lang.String r6 = r8.getName()     // Catch: java.lang.Exception -> Ld4
            boolean r5 = r5.equals(r6)     // Catch: java.lang.Exception -> Ld4
            if (r5 == 0) goto Lc9
            r2 = 1
            goto Lc9
        L8e:
            java.lang.StringBuilder r5 = new java.lang.StringBuilder     // Catch: java.lang.Exception -> Ld4
            r5.<init>()     // Catch: java.lang.Exception -> Ld4
            java.lang.String r6 = "parseCountry tag:"
            java.lang.StringBuilder r5 = r5.append(r6)     // Catch: java.lang.Exception -> Ld4
            java.lang.String r6 = r8.getName()     // Catch: java.lang.Exception -> Ld4
            java.lang.StringBuilder r5 = r5.append(r6)     // Catch: java.lang.Exception -> Ld4
            java.lang.String r5 = r5.toString()     // Catch: java.lang.Exception -> Ld4
            com.vivo.common.utils.VLog.d(r3, r5)     // Catch: java.lang.Exception -> Ld4
            java.lang.String r5 = "plmn"
            java.lang.String r6 = r8.getName()     // Catch: java.lang.Exception -> Ld4
            boolean r5 = r5.equals(r6)     // Catch: java.lang.Exception -> Ld4
            if (r5 == 0) goto Lc9
            java.util.HashMap<java.lang.String, java.lang.Boolean> r5 = r0.mPlmnInfo     // Catch: java.lang.Exception -> Ld4
            boolean r5 = r7.parsePlmn(r8, r5)     // Catch: java.lang.Exception -> Ld4
            if (r5 == 0) goto Lbf
            goto Lc9
        Lbf:
            java.lang.Exception r5 = new java.lang.Exception     // Catch: java.lang.Exception -> Ld4
            java.lang.String r6 = "parse plmn error!"
            r5.<init>(r6)     // Catch: java.lang.Exception -> Ld4
            throw r5     // Catch: java.lang.Exception -> Ld4
        Lc8:
        Lc9:
            if (r2 == 0) goto Lcc
            goto Ld2
        Lcc:
            int r5 = r8.next()     // Catch: java.lang.Exception -> Ld4
            r4 = r5
            goto L78
        Ld2:
            return r0
        Ld4:
            r4 = move-exception
            java.lang.StringBuilder r5 = new java.lang.StringBuilder
            r5.<init>()
            java.lang.String r6 = "-----error:parseCountry "
            java.lang.StringBuilder r5 = r5.append(r6)
            java.lang.String r6 = r4.toString()
            java.lang.StringBuilder r5 = r5.append(r6)
            java.lang.String r5 = r5.toString()
            com.vivo.common.utils.VLog.d(r3, r5)
            r3 = 0
            return r3
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.timezone.LocationUpdateHelper.parseCountry(org.xmlpull.v1.XmlPullParser):com.vivo.services.timezone.LocationUpdateHelper$CountryInfo");
    }

    private boolean parsePlmn(XmlPullParser parser, HashMap<String, Boolean> plmnInfo) {
        if (parser.getAttributeCount() == 2) {
            String n = parser.getAttributeName(0);
            if ("plmnID".equals(n)) {
                String plmnID = parser.getAttributeValue(0);
                String n2 = parser.getAttributeName(1);
                if ("enableNITZ".equals(n2)) {
                    String enableNITZ = parser.getAttributeValue(1);
                    VLog.d(TAG, "enableNITZ:" + enableNITZ);
                    plmnInfo.put(plmnID, Boolean.valueOf("true".equals(enableNITZ)));
                    return true;
                }
            }
        }
        return false;
    }

    private void dumpTimeZoneConfig() {
        Set<String> keys = this.mTimeZoneConfig.keySet();
        for (String key : keys) {
            CountryInfo countryInfo = this.mTimeZoneConfig.get(key);
            VLog.d(TAG, "------------country:" + countryInfo.mCountryCode + " enableNITZ:" + countryInfo.mEnableNITZ);
            for (String plmnKey : countryInfo.mPlmnInfo.keySet()) {
                VLog.d(TAG, "enableNITZ:" + countryInfo.mPlmnInfo.get(plmnKey));
            }
        }
        VLog.d(TAG, "------------mTimeZoneOfflineEnable:" + this.mTimeZoneOfflineEnable);
    }
}
