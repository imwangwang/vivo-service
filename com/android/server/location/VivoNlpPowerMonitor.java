package com.android.server.location;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Address;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.provider.Settings;
import android.util.Log;
import com.android.server.location.VivoLocationDebugPanel;
import com.android.server.location.VivoLocationNetworkMonitor;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.services.autorecover.HomeKeyTracker;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.qos.event.VBoostEventConstants;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/* loaded from: classes.dex */
public class VivoNlpPowerMonitor {
    private static final int CUR_MODEL = 100;
    private static final int ENTRY_POWER_SAVE_DELAY = 10000;
    private static final int EXIT_POWER_SAVE_DELAY = 2000;
    public static final String FINGER_TYPE = "udfp_show_dialog_screen_off";
    public static final String FINGER_UNLOCK = "finger_unlock_open";
    public static final String MOVE_WAKE = "udfp_move_wake";
    private static final int MSG_EXIT_POWER_SAVE_MODE = 3;
    private static final int MSG_GET_LAST_LOCATION = 2;
    private static final int MSG_NETWORK_LOST_DELAY = 4;
    private static final int MSG_SENSOR_STATUS_CHANGED = 1;
    private static final int NETWORK_LOST_DELAY = 60000;
    private static final int RGC_DISTANCE = 10;
    private static final int RGC_SAVE_COUNT = 50;
    private static final int SENSOR_MOTIONLESS = 1;
    private static final int SENSOR_MOVING = 2;
    private static final String TAG = "VivoNlpPowerMonitor";
    private static int TYPE_MOTION_DETECT = 91;
    private static Context mContext;
    private static VivoNlpPowerMonitor sInstance;
    private VivoNlpPowerMonitorHandler mHandler;
    private final Object mLock;
    protected List<String> mNlpSaveFilterList;
    private SensorManager mSensorManager;
    private VivoLocationManagerServiceExtCallback mVivoLocationManagerServiceExt;
    private Sensor mVivoMotionSensor;
    private VivoNlpPowerMonitorBroadcastReceiver mVivoNlpPowerMonitorBroadcastReceiver;
    private VivoLocationNetworkMonitor vivoLocationNetworkMonitor;
    protected boolean mIsProvisioned = true;
    protected int mSensorStatus = 2;
    protected boolean mIsRegistered = false;
    public boolean mIsNetworkAvailable = true;
    protected LocationManager mlocationmanager = null;
    private Location mLastLocation = null;
    public boolean bPowerSaveMode = false;
    protected boolean bStopNlpPowerSave = false;
    protected boolean bNlpPowerSaveTestMode = false;
    protected boolean bNlpPowerSaveStopMode = false;
    protected boolean bScreenOff = false;
    protected int mSaveProcess = 0;
    protected RgcNode[] mRgcSaves = new RgcNode[50];
    protected int flagForQueue = 0;
    private SensorEventListener mVivoMotionListener = new SensorEventListener() { // from class: com.android.server.location.VivoNlpPowerMonitor.1
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            try {
                float result = event.values[0];
                int status = 2;
                if (((int) result) == 1) {
                    status = 1;
                }
                VLog.d(VivoNlpPowerMonitor.TAG, "VivoMotionSensor lister get event " + VivoNlpPowerMonitor.eventToString(status));
                VivoNlpPowerMonitor.this.mHandler.sendMessage(VivoNlpPowerMonitor.this.mHandler.obtainMessage(1, status, 0));
            } catch (Exception ex) {
                VLog.e(VivoNlpPowerMonitor.TAG, Log.getStackTraceString(ex));
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };
    private final LocationListener locationListener = new LocationListener() { // from class: com.android.server.location.VivoNlpPowerMonitor.2
        @Override // android.location.LocationListener
        public void onLocationChanged(Location location) {
            VivoNlpPowerMonitor.this.mLastLocation = location;
            VivoNlpPowerMonitor.this.gotLastLocation();
        }
    };

    public interface VivoLocationManagerServiceExtCallback {
        void setPowerSaveStatus(boolean z);
    }

    public static VivoNlpPowerMonitor getInstance() {
        return sInstance;
    }

    public static synchronized VivoNlpPowerMonitor getInstance(Context context, VivoLocationManagerServiceExtCallback callback) {
        if (sInstance == null) {
            sInstance = new VivoNlpPowerMonitor(context, callback);
        }
        return sInstance;
    }

    private VivoNlpPowerMonitor(Context context, VivoLocationManagerServiceExtCallback callback) {
        mContext = context;
        this.mNlpSaveFilterList = new ArrayList();
        this.mNlpSaveFilterList.add("com.qualcomm.location");
        this.mNlpSaveFilterList.add("com.vivo.aiengine");
        this.mLock = new Object();
        this.mVivoLocationManagerServiceExt = callback;
        initListener(context);
        this.mHandler = new VivoNlpPowerMonitorHandler(VivoLocThread.getInstance().getLocationServiceLooper());
        this.mVivoNlpPowerMonitorBroadcastReceiver = new VivoNlpPowerMonitorBroadcastReceiver();
        this.mSensorManager = (SensorManager) mContext.getSystemService("sensor");
        TYPE_MOTION_DETECT = getSensorType();
        this.mVivoMotionSensor = this.mSensorManager.getDefaultSensor(TYPE_MOTION_DETECT);
        VivoLocationDebugPanel.getInstance().addDebugStringCallback("NLP Power Monitor", new VivoLocationDebugPanel.DebugStringCallback() { // from class: com.android.server.location.VivoNlpPowerMonitor$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocationDebugPanel.DebugStringCallback
            public final String getDebugString() {
                return this.f$0.getDebugString();
            }
        });
    }

    private void initListener(Context context) {
        if (this.vivoLocationNetworkMonitor == null) {
            this.vivoLocationNetworkMonitor = VivoLocationNetworkMonitor.getInstance(context);
        }
        if (this.vivoLocationNetworkMonitor != null) {
            this.vivoLocationNetworkMonitor.addListener(TAG, new VivoLocationNetworkMonitor.NetworkMonitorListener() { // from class: com.android.server.location.VivoNlpPowerMonitor$$ExternalSyntheticLambda1
                @Override // com.android.server.location.VivoLocationNetworkMonitor.NetworkMonitorListener
                public final void onNetworkChanged(boolean z) {
                    this.f$0.NetworkMonitorCallback(z);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void NetworkMonitorCallback(boolean available) {
        VLog.d(TAG, "Network Monitor Callback " + available);
        if (!available) {
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(4, 0, 0), 60000L);
            return;
        }
        if (this.mHandler.hasMessages(4)) {
            VLog.d(TAG, "Network Monitor Callback TRUE Before Lost Dealed");
            this.mHandler.removeMessages(4);
        }
        this.mHandler.sendMessage(this.mHandler.obtainMessage(4, 1, 0));
    }

    public void startNlpPowerMonitor() {
        try {
            clearUp();
            if (!this.mIsRegistered && this.bScreenOff && isFingerUnlock(mContext) && this.mIsNetworkAvailable && !this.bNlpPowerSaveStopMode) {
                VLog.d(TAG, "register VivoMotionSensor listener");
                if (this.mVivoMotionSensor == null) {
                    VLog.d(TAG, "VivoMotionSensor is not available.");
                } else {
                    this.mSensorManager.registerListener(this.mVivoMotionListener, this.mVivoMotionSensor, 3);
                    this.mIsRegistered = true;
                }
            }
        } catch (Exception ex) {
            VLog.e(TAG, Log.getStackTraceString(ex));
        }
    }

    public boolean isRegistered() {
        return this.mIsRegistered;
    }

    public void stopNlpPowerMonitor() {
        try {
            if (this.mIsRegistered) {
                VLog.d(TAG, "unregister VivoMotionSensor listener");
                clearUp();
                if (this.mVivoMotionSensor != null) {
                    this.mSensorManager.unregisterListener(this.mVivoMotionListener, this.mVivoMotionSensor);
                }
                this.mIsRegistered = false;
            }
            if (this.mlocationmanager != null) {
                this.mlocationmanager.removeUpdates(this.locationListener);
            }
        } catch (Exception ex) {
            VLog.e(TAG, Log.getStackTraceString(ex));
        }
    }

    private void clearUp() {
        VLog.d(TAG, "clearUp");
        try {
            removeAllMessages();
            this.mSensorStatus = 2;
        } catch (Exception ex) {
            VLog.e(TAG, Log.getStackTraceString(ex));
        }
    }

    public static String eventToString(int event) {
        switch (event) {
            case 1:
                return "SENSOR_MOTIONLESS";
            case 2:
                return "SENSOR_MOVING";
            default:
                return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
        }
    }

    private int getSensorType() throws NoSuchFieldException, ClassNotFoundException {
        try {
            Class<?> sensorClass = Class.forName("android.hardware.Sensor");
            Field field = sensorClass.getDeclaredField("TYPE_VIVOMOTION_DETECT");
            return field.getInt(sensorClass);
        } catch (Exception e) {
            e.printStackTrace();
            return 91;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getLastLocation() {
        if (this.mlocationmanager == null) {
            this.mlocationmanager = (LocationManager) mContext.getSystemService("location");
        }
        if (mContext.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") != 0 && mContext.checkSelfPermission("android.permission.ACCESS_COARSE_LOCATION") != 0) {
            VLog.d(TAG, "No location permission!");
        } else {
            this.mlocationmanager.requestLocationUpdates("passive", 0L, 0.0f, this.locationListener);
            this.mSaveProcess = 2;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void gotLastLocation() {
        VLog.d(TAG, "got the last location after MOTIONLESS, ready to save");
        if (this.mlocationmanager != null) {
            this.mlocationmanager.removeUpdates(this.locationListener);
        }
        synchronized (this.mLock) {
            if (this.mSensorStatus == 1 && this.mLastLocation != null) {
                if (this.bNlpPowerSaveTestMode) {
                    this.mLastLocation.setLatitude(39.907375d);
                    this.mLastLocation.setLongitude(116.391349d);
                }
                this.bPowerSaveMode = true;
                Bundle extras = this.mLastLocation.getExtras();
                if (extras == null) {
                    this.mLastLocation.setExtras(new Bundle());
                    extras = this.mLastLocation.getExtras();
                }
                extras.putBoolean("NPS", true);
                this.mVivoLocationManagerServiceExt.setPowerSaveStatus(true);
                VLog.d(TAG, "The last location " + this.mLastLocation);
                this.mSaveProcess = 3;
            }
        }
    }

    protected List<Address> checkDistanceForGeocoder(double latitude, double longitude, Locale locale) {
        Location location = new Location("network");
        location.setLatitude(latitude);
        location.setLongitude(longitude);
        String mRgcLanguage = locale.getLanguage();
        for (int i = 0; i < this.mRgcSaves.length; i++) {
            if (this.mRgcSaves[i] != null) {
                int distance = (int) this.mRgcSaves[i].location.distanceTo(location);
                String mCurrentLanguage = this.mRgcSaves[i].locale != null ? this.mRgcSaves[i].locale.getLanguage() : "";
                if (distance < 10 && this.mRgcSaves[i].result.size() > 0 && mRgcLanguage.equals(mCurrentLanguage)) {
                    VLog.d(TAG, "RGC distance " + distance + " to " + i + ": " + this.mRgcSaves[i].location.toString() + ", request " + mRgcLanguage + ", check " + mCurrentLanguage);
                    return this.mRgcSaves[i].result;
                }
            }
        }
        return null;
    }

    protected void updateRgcNode(Location loc, List<Address> res, Locale locale) {
        this.flagForQueue = (this.flagForQueue + 1) % 50;
        RgcNode rgcNode = new RgcNode(loc, res, locale);
        this.mRgcSaves[this.flagForQueue] = rgcNode;
        locale.getLanguage();
        VLog.d(TAG, "RGC update [" + this.flagForQueue + "]" + loc.toString() + ", " + locale.toString());
    }

    public boolean inNlpSaveWhiteList(String packageName) {
        return this.mNlpSaveFilterList.contains(packageName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void exitPowerSaveMode() {
        this.mHandler.removeMessages(2);
        if (this.mlocationmanager != null) {
            this.mlocationmanager.removeUpdates(this.locationListener);
        }
        synchronized (this.mLock) {
            this.mLastLocation = null;
        }
        this.bPowerSaveMode = false;
        this.mVivoLocationManagerServiceExt.setPowerSaveStatus(false);
        VLog.d(TAG, "exit PowerSaveMode done");
        this.mSaveProcess = 0;
    }

    private static boolean isProvisioned(Context context) {
        return Settings.Global.getInt(context.getContentResolver(), "device_provisioned", 0) == 1;
    }

    private static boolean isFingerUnlock(Context context) {
        boolean fingerUnlock = Settings.System.getInt(context.getContentResolver(), FINGER_UNLOCK, 0) > 0;
        if (Settings.System.getInt(context.getContentResolver(), MOVE_WAKE, 0) > 0) {
        }
        boolean fingerType = Settings.System.getInt(context.getContentResolver(), FINGER_TYPE, 0) == 1;
        return fingerUnlock && fingerType;
    }

    class RgcNode {
        Locale locale;
        Location location;
        List<Address> result;

        RgcNode(Location loc, List<Address> res, Locale mlocale) {
            this.location = null;
            this.result = new ArrayList();
            this.locale = null;
            this.location = loc;
            this.result = res;
            this.locale = mlocale;
        }
    }

    class VivoNlpPowerMonitorHandler extends Handler {
        public VivoNlpPowerMonitorHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            try {
                if (msg == null) {
                    VLog.e(VivoNlpPowerMonitor.TAG, "msg error");
                }
                VLog.d(VivoNlpPowerMonitor.TAG, "handleMessage " + msgToString(msg.what));
                switch (msg.what) {
                    case 1:
                        int status = msg.arg1;
                        if (status != VivoNlpPowerMonitor.this.mSensorStatus) {
                            VLog.d(VivoNlpPowerMonitor.TAG, "MSG_SENSOR_STATUS_CHANGED new:" + VivoNlpPowerMonitor.eventToString(status) + ", old:" + VivoNlpPowerMonitor.eventToString(VivoNlpPowerMonitor.this.mSensorStatus));
                            VivoNlpPowerMonitor.this.mSensorStatus = status;
                            VivoNlpPowerMonitor.this.mHandler.removeMessages(3);
                            if (VivoNlpPowerMonitor.this.mSensorStatus == 1 && VivoNlpPowerMonitor.this.bScreenOff && VivoNlpPowerMonitor.this.mIsNetworkAvailable) {
                                VivoNlpPowerMonitor.this.mHandler.removeMessages(2);
                                VivoNlpPowerMonitor.this.mHandler.sendEmptyMessageDelayed(2, 10000L);
                                VivoNlpPowerMonitor.this.mSaveProcess = 1;
                            }
                        }
                        if (VivoNlpPowerMonitor.this.mSensorStatus == 2 && VivoNlpPowerMonitor.this.mIsNetworkAvailable) {
                            VivoNlpPowerMonitor.this.mHandler.sendEmptyMessageDelayed(3, VivoNetEvolve.RETRY_INTERVAL_UNIT);
                            break;
                        }
                        break;
                    case 2:
                        VivoNlpPowerMonitor.this.getLastLocation();
                        break;
                    case 3:
                        VivoNlpPowerMonitor.this.exitPowerSaveMode();
                        break;
                    case 4:
                        VivoNlpPowerMonitor.this.mIsNetworkAvailable = msg.arg1 == 1;
                        VivoLocationDiagnosticManager.getInstance().Log("VNPM: checkNet, available:" + VivoNlpPowerMonitor.this.mIsNetworkAvailable);
                        VLog.d(VivoNlpPowerMonitor.TAG, "netowrk is " + VivoNlpPowerMonitor.this.mIsNetworkAvailable);
                        if (VivoNlpPowerMonitor.this.mIsNetworkAvailable) {
                            VivoLocationDiagnosticManager.getInstance().Log("VNPM: onCapabilitiesChanged");
                            VivoNlpPowerMonitor.this.mVivoLocationManagerServiceExt.setPowerSaveStatus(false);
                            break;
                        } else {
                            VivoLocationDiagnosticManager.getInstance().Log("VNPM: onLost");
                            VivoNlpPowerMonitor.this.mVivoLocationManagerServiceExt.setPowerSaveStatus(true);
                            break;
                        }
                }
            } catch (Exception ex) {
                VLog.e(VivoNlpPowerMonitor.TAG, Log.getStackTraceString(ex));
            }
        }

        public String msgToString(int what) {
            switch (what) {
                case 1:
                    return "MSG_SENSOR_STATUS_CHANGED";
                case 2:
                    return "MSG_GET_LAST_LOCATION";
                case 3:
                    return "MSG_EXIT_POWER_SAVE_MODE";
                case 4:
                    return "MSG_NETWORK_LOST_DELAY";
                default:
                    return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
            }
        }
    }

    private void removeAllMessages() {
    }

    class VivoNlpPowerMonitorBroadcastReceiver extends BroadcastReceiver {
        public VivoNlpPowerMonitorBroadcastReceiver() {
            IntentFilter filter = new IntentFilter();
            filter.addAction("com.vivo.NLP_DEBUG");
            filter.addAction("android.intent.action.BOOT_COMPLETED");
            filter.addAction("android.intent.action.SCREEN_OFF");
            filter.addAction("android.intent.action.USER_PRESENT");
            filter.addAction("android.intent.action.LOCALE_CHANGED");
            VivoNlpPowerMonitor.mContext.registerReceiver(this, filter, 2);
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            VLog.d(VivoNlpPowerMonitor.TAG, "receive broadcast intent, action: " + action);
            if (action == null) {
                return;
            }
            if (action.equals("android.intent.action.BOOT_COMPLETED")) {
                if (VivoNlpPowerMonitor.this.vivoLocationNetworkMonitor != null && !VivoNlpPowerMonitor.this.vivoLocationNetworkMonitor.checkNetworkCapabilities()) {
                    VivoNlpPowerMonitor.this.mIsNetworkAvailable = false;
                }
                if (VivoNlpPowerMonitor.this.mIsNetworkAvailable) {
                    VivoNlpPowerMonitor.this.mVivoLocationManagerServiceExt.setPowerSaveStatus(false);
                } else {
                    VivoNlpPowerMonitor.this.mVivoLocationManagerServiceExt.setPowerSaveStatus(true);
                }
                VLog.d(VivoNlpPowerMonitor.TAG, "mIsNetworkAvailable: " + VivoNlpPowerMonitor.this.mIsNetworkAvailable);
            }
            if (action.equals("com.vivo.NLP_DEBUG")) {
                if (intent.getBooleanExtra(SystemAutoRecoverService.VALUE_SWITCH_OFF, false)) {
                    VivoNlpPowerMonitor.this.mHandler.sendEmptyMessage(3);
                    VivoNlpPowerMonitor.this.stopNlpPowerMonitor();
                    VivoNlpPowerMonitor.this.bNlpPowerSaveStopMode = true;
                    VLog.d(VivoNlpPowerMonitor.TAG, "turn off the power save");
                }
                VivoNlpPowerMonitor.this.bStopNlpPowerSave = intent.getBooleanExtra("stop", false);
                if (VivoNlpPowerMonitor.this.bStopNlpPowerSave) {
                    VivoNlpPowerMonitor.this.mHandler.sendEmptyMessage(3);
                    VLog.d(VivoNlpPowerMonitor.TAG, "in test , ready to exit");
                }
                String tempWhiteList = intent.getStringExtra("white");
                if (tempWhiteList != null && tempWhiteList.length() > 0) {
                    VivoNlpPowerMonitor.this.mNlpSaveFilterList.add(tempWhiteList);
                    VLog.d(VivoNlpPowerMonitor.TAG, "in test , add white list: " + tempWhiteList);
                }
                VivoNlpPowerMonitor.this.bNlpPowerSaveTestMode = intent.getBooleanExtra(VBoostEventConstants.BUNDLE_KEY_TEST, false);
                if (VivoNlpPowerMonitor.this.bNlpPowerSaveTestMode) {
                    VivoNlpPowerMonitor.this.bScreenOff = true;
                }
                VLog.d(VivoNlpPowerMonitor.TAG, "in test , ignore screen off status: " + VivoNlpPowerMonitor.this.bNlpPowerSaveTestMode);
            }
            if ("android.intent.action.USER_PRESENT".equals(intent.getAction())) {
                VivoNlpPowerMonitor.this.bScreenOff = false;
                VLog.d(VivoNlpPowerMonitor.TAG, "ScreenOff: " + VivoNlpPowerMonitor.this.bScreenOff + ", bNlpPowerSaveTestMode: " + VivoNlpPowerMonitor.this.bNlpPowerSaveTestMode);
                VivoNlpPowerMonitor.this.bScreenOff = VivoNlpPowerMonitor.this.bScreenOff || VivoNlpPowerMonitor.this.bNlpPowerSaveTestMode;
                if (!VivoNlpPowerMonitor.this.bScreenOff) {
                    VivoNlpPowerMonitor.this.exitPowerSaveMode();
                    VivoNlpPowerMonitor.this.stopNlpPowerMonitor();
                }
            }
            if ("android.intent.action.SCREEN_OFF".equals(intent.getAction())) {
                VivoNlpPowerMonitor.this.bScreenOff = true;
                VivoNlpPowerMonitor.this.startNlpPowerMonitor();
                VLog.d(VivoNlpPowerMonitor.TAG, "ScreenOff: " + VivoNlpPowerMonitor.this.bScreenOff);
            }
            if ("android.intent.action.LOCALE_CHANGED".equals(intent.getAction())) {
                VLog.d(VivoNlpPowerMonitor.TAG, "language change, clear cache");
                synchronized (VivoNlpPowerMonitor.this.mLock) {
                    VivoNlpPowerMonitor.this.mRgcSaves = new RgcNode[50];
                    VivoNlpPowerMonitor.this.flagForQueue = 0;
                }
            }
        }
    }

    public Location getNlpPowerLocation() {
        synchronized (this.mLock) {
            if (this.mLastLocation == null) {
                return null;
            }
            return new Location(this.mLastLocation);
        }
    }

    public String getDebugString() {
        StringBuffer sbuf = new StringBuffer();
        sbuf.append("SvaeMode[").append(this.mIsRegistered ? "Sensor" : "Network").append("]").append("\n");
        sbuf.append("TestMode[").append(this.bNlpPowerSaveTestMode).append("]").append("\n");
        sbuf.append("SensorStatus[").append(this.mSensorStatus == 1 ? "Static" : "Moving").append("]").append("\n");
        sbuf.append("NetworkStatus[").append(this.mIsNetworkAvailable).append("]").append("\n");
        sbuf.append("ScreenStatus[").append(this.bScreenOff).append("]").append("\n");
        sbuf.append("Waiting[").append(this.mSaveProcess).append("]").append("\n");
        sbuf.append("Ready[").append(this.bPowerSaveMode).append("]").append("\n");
        sbuf.append("Location[").append(this.mLastLocation == null ? "" : this.mLastLocation.getLatitude() + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.mLastLocation.getLongitude()).append("]").append("\n");
        sbuf.append("RGCCount[").append(this.flagForQueue).append("]").append("\n");
        StringBuilder sb = new StringBuilder();
        for (String s : this.mNlpSaveFilterList) {
            sb.append(s + ",\n");
        }
        sbuf.append("WhiteList[").append(sb.toString()).append("]").append("\n");
        VLog.d(TAG, "getDebugString\n" + ((Object) sbuf));
        return sbuf.toString();
    }
}
