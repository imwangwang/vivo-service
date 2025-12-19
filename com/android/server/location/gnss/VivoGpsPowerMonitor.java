package com.android.server.location.gnss;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.ILocationManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import com.android.server.location.VivoLocationDebugPanel;
import com.android.server.location.VivoLocationDiagnosticManager;
import com.vivo.common.utils.VLog;
import com.vivo.services.aod.Constants;
import com.vivo.services.autorecover.HomeKeyTracker;

/* loaded from: classes.dex */
public class VivoGpsPowerMonitor {
    private static final boolean DBG = true;
    private static final int ENTRY_POWER_SAVE_DELAY = 60000;
    public static final String GPM = "GPM";
    public static final int GPS_STRONG_SIGNAL = 10;
    public static final int GPS_WEAK_SIGNAL = 11;
    private static final int MSG_ENTRY_POWER_SAVE_MODE = 3;
    private static final int MSG_EXIT_POWER_SAVE_MODE = 4;
    private static final int MSG_GPS_SIGNAL_CHANGED = 2;
    private static final int MSG_SENSOR_STATUS_CHANGED = 1;
    public static final int SENSOR_MOTIONLESS = 1;
    public static final int SENSOR_MOVING = 2;
    private static final int SENSOR_TYPE_AMD = 33171006;
    private static final String TAG = "VivoGpsPowerMonitor";
    public static final boolean vivoGpsPowerMonitorEnabled = true;
    private Sensor mAmdSensor;
    private Context mContext;
    private GnssLocationProviderCallback mGnssLocationProvider;
    private VivoMonitorHandler mHandler;
    private SensorManager mSensorManager;
    private boolean mIsRegistered = false;
    private boolean mGpsDisableByGPM = false;
    private boolean mIsScreenOn = true;
    private ILocationManager mILocationManager = null;
    private Location mLastGpsLocation = null;
    private LocationManager mLocationManager = null;
    private int mSensorStatus = 2;
    private int mGpsSignalStatus = 10;
    private int mEnterCount = 0;
    SensorEventListener mAmdListener = new SensorEventListener() { // from class: com.android.server.location.gnss.VivoGpsPowerMonitor.1
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            try {
                float result = event.values[0];
                int status = 2;
                if (result == 1.0f) {
                    status = 1;
                }
                VivoGpsPowerMonitor.LogD_GPM(VivoGpsPowerMonitor.TAG, "Sensor lister get event " + VivoGpsPowerMonitor.eventToString(status));
                VivoGpsPowerMonitor.this.mHandler.sendMessage(VivoGpsPowerMonitor.this.mHandler.obtainMessage(1, status, 0));
            } catch (Exception ex) {
                VivoGpsPowerMonitor.LogE_GPM(VivoGpsPowerMonitor.TAG, VLog.getStackTraceString(ex));
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };
    private LocationListener mDistanceListener = new LocationListener() { // from class: com.android.server.location.gnss.VivoGpsPowerMonitor.2
        @Override // android.location.LocationListener
        public void onLocationChanged(Location location) {
            if (!VivoGpsPowerMonitor.this.resistStartGps() && location != null && location.getProvider().equals("gps")) {
                VivoGpsPowerMonitor.this.mLastGpsLocation = location;
                return;
            }
            if (VivoGpsPowerMonitor.this.resistStartGps()) {
                if (VivoGpsPowerMonitor.this.mLastGpsLocation == null) {
                    VivoGpsPowerMonitor.this.mLastGpsLocation = location;
                    return;
                }
                if (VivoGpsPowerMonitor.this.mLastGpsLocation.distanceTo(location) > 200.0d) {
                    VivoGpsPowerMonitor.LogW_GPM(VivoGpsPowerMonitor.TAG, "distance listener triggered, last " + VivoGpsPowerMonitor.this.mLastGpsLocation + " now " + location);
                    VivoGpsPowerMonitor.this.mSensorStatus = 2;
                    VivoGpsPowerMonitor.this.mHandler.removeMessages(3);
                    VivoGpsPowerMonitor.this.mHandler.sendEmptyMessage(4);
                    if ("1".equals(SystemProperties.get("sys.location.gpslpm.test", "0"))) {
                        VivoGpsPowerMonitor.this.mSensorManager.registerListener(VivoGpsPowerMonitor.this.mAmdListener, VivoGpsPowerMonitor.this.mAmdSensor, 3);
                        return;
                    }
                    return;
                }
                VivoGpsPowerMonitor.LogW_GPM(VivoGpsPowerMonitor.TAG, "distance dog listening ...");
            }
        }

        @Override // android.location.LocationListener
        public void onProviderDisabled(String provider) {
        }

        @Override // android.location.LocationListener
        public void onProviderEnabled(String provider) {
        }

        @Override // android.location.LocationListener
        public void onStatusChanged(String provider, int status, Bundle extras) {
        }
    };

    public interface GnssLocationProviderCallback {
        void enableGps(boolean z);
    }

    public VivoGpsPowerMonitor(Context context, GnssLocationProviderCallback provider, Looper looper) {
        this.mContext = context;
        this.mGnssLocationProvider = provider;
        this.mHandler = new VivoMonitorHandler(looper);
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mAmdSensor = this.mSensorManager.getDefaultSensor(33171006);
        VivoLocationDebugPanel.getInstance().addDebugStringCallback("GPS Power Monitor", new VivoLocationDebugPanel.DebugStringCallback() { // from class: com.android.server.location.gnss.VivoGpsPowerMonitor$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocationDebugPanel.DebugStringCallback
            public final String getDebugString() {
                return this.f$0.getDebugString();
            }
        });
    }

    public void startGpsPowerMonitor() {
        try {
            clearUp();
            if (!this.mIsRegistered) {
                LogD_GPM(TAG, "register distance listener");
                if (this.mLocationManager == null) {
                    this.mLocationManager = (LocationManager) this.mContext.getSystemService("location");
                }
                this.mLocationManager.requestLocationUpdates("passive", 1000L, 0.0f, this.mDistanceListener, this.mHandler.getLooper());
                LogD_GPM(TAG, "register Sensor listener");
                if (this.mAmdSensor == null) {
                    LogW_GPM(TAG, "AmdSensor is not available.");
                } else {
                    this.mSensorManager.registerListener(this.mAmdListener, this.mAmdSensor, 3);
                    this.mIsRegistered = true;
                }
            }
        } catch (Exception ex) {
            LogE_GPM(TAG, VLog.getStackTraceString(ex));
        }
    }

    public boolean isRegistered() {
        return this.mIsRegistered;
    }

    public void stopGpsPowerMonitor() {
        try {
            if (this.mIsRegistered) {
                LogD_GPM(TAG, "unregister distance listener");
                if (this.mLocationManager != null) {
                    this.mLocationManager.removeUpdates(this.mDistanceListener);
                }
                LogD_GPM(TAG, "unregister Sensor listener");
                clearUp();
                if (this.mAmdSensor != null) {
                    this.mSensorManager.unregisterListener(this.mAmdListener, this.mAmdSensor);
                }
                this.mIsRegistered = false;
            }
        } catch (Exception ex) {
            LogE_GPM(TAG, VLog.getStackTraceString(ex));
        }
    }

    public void reportSvStatus(int svCount, float[] cn0s) {
        LogD_GPM(TAG, "reportSvStatus");
        if (this.mIsRegistered) {
            int status = isStrongSignal(svCount, cn0s);
            this.mHandler.sendMessage(this.mHandler.obtainMessage(2, status, 0));
        }
    }

    private int isStrongSignal(int svCount, float[] cn0s) {
        int ret = 10;
        int count = 0;
        for (int i = 0; i < svCount; i++) {
            try {
                if (cn0s[i] > 8.0d) {
                    count++;
                }
            } catch (Exception ex) {
                LogE_GPM(TAG, VLog.getStackTraceString(ex));
            }
        }
        if (count < 4) {
            ret = 11;
        }
        LogD_GPM(TAG, "isStrongSignal:" + eventToString(ret) + ", count:" + count + ", svCount:" + svCount);
        return ret;
    }

    public static String eventToString(int event) {
        switch (event) {
            case 1:
                return "SENSOR_MOTIONLESS";
            case 2:
                return "SENSOR_MOVING";
            case 10:
                return "GPS_STRONG_SIGNAL";
            case 11:
                return "GPS_WEAK_SIGNAL";
            default:
                return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void exitPowerSaveMode() {
        VivoLocationDiagnosticManager.getInstance().Log("GPSPowerMonitor: exitLPM");
        if (this.mGnssLocationProvider != null) {
            this.mGpsDisableByGPM = false;
            this.mGnssLocationProvider.enableGps(true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void entryPowerSaveMode() {
        if ("1".equals(SystemProperties.get("sys.bsptest.gps", "0"))) {
            LogD_GPM(TAG, "In BSP Test, do not entry power save mode");
            return;
        }
        if (this.mIsScreenOn) {
            LogD_GPM(TAG, "Screen on, no need to entry power save mode");
            return;
        }
        VivoLocationDiagnosticManager.getInstance().Log("GPSPowerMonitor: enterLPM");
        if (this.mGnssLocationProvider != null) {
            if ("1".equals(SystemProperties.get("sys.location.gpslpm.test", "0"))) {
                this.mSensorManager.unregisterListener(this.mAmdListener, this.mAmdSensor);
            }
            this.mGpsDisableByGPM = true;
            this.mGnssLocationProvider.enableGps(false);
            this.mEnterCount++;
        }
    }

    public boolean resistStartGps() {
        LogD_GPM(TAG, "resistStartGps " + this.mGpsDisableByGPM + " " + this.mIsRegistered);
        return this.mIsRegistered && this.mGpsDisableByGPM;
    }

    private class VivoMonitorHandler extends Handler {
        public VivoMonitorHandler(Looper looper) {
            super(looper);
        }

        public String msgToString(int msg) {
            switch (msg) {
                case 1:
                    return "MSG_SENSOR_STATUS_CHANGED";
                case 2:
                    return "MSG_GPS_SIGNAL_CHANGED";
                case 3:
                    return "MSG_ENTRY_POWER_SAVE_MODE";
                case 4:
                    return "MSG_EXIT_POWER_SAVE_MODE";
                default:
                    return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
            }
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            try {
                if (msg == null) {
                    VivoGpsPowerMonitor.LogE_GPM(VivoGpsPowerMonitor.TAG, "msg error");
                }
                VivoGpsPowerMonitor.LogD_GPM(VivoGpsPowerMonitor.TAG, "handleMessage " + msgToString(msg.what));
                switch (msg.what) {
                    case 1:
                        int signalStatus = msg.arg1;
                        if (signalStatus != VivoGpsPowerMonitor.this.mSensorStatus) {
                            VivoGpsPowerMonitor.LogD_GPM(VivoGpsPowerMonitor.TAG, "MSG_SENSOR_STATUS_CHANGED new:" + VivoGpsPowerMonitor.eventToString(signalStatus) + ", old:" + VivoGpsPowerMonitor.eventToString(VivoGpsPowerMonitor.this.mSensorStatus) + ", mGpsSignalStatus:" + VivoGpsPowerMonitor.eventToString(VivoGpsPowerMonitor.this.mGpsSignalStatus));
                            VivoGpsPowerMonitor.this.mSensorStatus = signalStatus;
                            VivoGpsPowerMonitor.this.mHandler.removeMessages(3);
                            if (VivoGpsPowerMonitor.this.mSensorStatus == 1 && VivoGpsPowerMonitor.this.mGpsSignalStatus == 11) {
                                VivoGpsPowerMonitor.this.mHandler.sendEmptyMessageDelayed(3, 60000L);
                            }
                        }
                        if (VivoGpsPowerMonitor.this.mSensorStatus == 2) {
                            VivoGpsPowerMonitor.this.mHandler.sendEmptyMessage(4);
                            break;
                        }
                        break;
                    case 2:
                        int signalStatus2 = msg.arg1;
                        if (signalStatus2 != VivoGpsPowerMonitor.this.mGpsSignalStatus) {
                            VivoGpsPowerMonitor.LogD_GPM(VivoGpsPowerMonitor.TAG, "MSG_GPS_SIGNAL_CHANGED new:" + VivoGpsPowerMonitor.eventToString(signalStatus2) + ", old:" + VivoGpsPowerMonitor.eventToString(VivoGpsPowerMonitor.this.mGpsSignalStatus) + ", mSensorStatus:" + VivoGpsPowerMonitor.eventToString(VivoGpsPowerMonitor.this.mSensorStatus));
                            VivoGpsPowerMonitor.this.mGpsSignalStatus = signalStatus2;
                            VivoGpsPowerMonitor.this.mHandler.removeMessages(3);
                            if (VivoGpsPowerMonitor.this.mGpsSignalStatus == 11 && VivoGpsPowerMonitor.this.mSensorStatus == 1) {
                                VivoGpsPowerMonitor.this.mHandler.sendEmptyMessageDelayed(3, 60000L);
                            }
                        }
                        if (VivoGpsPowerMonitor.this.mGpsSignalStatus == 10) {
                            VivoGpsPowerMonitor.this.mHandler.sendEmptyMessage(4);
                            break;
                        }
                        break;
                    case 3:
                        VivoGpsPowerMonitor.this.entryPowerSaveMode();
                        break;
                    case 4:
                        if (VivoGpsPowerMonitor.this.mGpsDisableByGPM) {
                            VivoGpsPowerMonitor.this.exitPowerSaveMode();
                            break;
                        }
                        break;
                }
            } catch (Exception ex) {
                VivoGpsPowerMonitor.LogE_GPM(VivoGpsPowerMonitor.TAG, VLog.getStackTraceString(ex));
            }
        }
    }

    private void removeAllMessages() {
        this.mHandler.removeMessages(1);
        this.mHandler.removeMessages(2);
        this.mHandler.removeMessages(3);
        this.mHandler.removeMessages(4);
    }

    private void clearUp() {
        LogD_GPM(TAG, "clearUp");
        try {
            removeAllMessages();
            this.mGpsDisableByGPM = false;
            this.mSensorStatus = 2;
            this.mGpsSignalStatus = 10;
            this.mLastGpsLocation = null;
        } catch (Exception ex) {
            LogE_GPM(TAG, VLog.getStackTraceString(ex));
        }
    }

    public static void LogD_GPM(String tag, String info) {
        VLog.d(tag, "GPM " + info);
    }

    public static void LogW_GPM(String tag, String info) {
        VLog.w(tag, "GPM " + info);
    }

    public static void LogE_GPM(String tag, String info) {
        VLog.e(tag, "GPM " + info);
    }

    public void setIsScreenOn(boolean screenOn) {
        this.mIsScreenOn = screenOn;
        if (screenOn) {
            this.mHandler.sendEmptyMessage(4);
            LogW_GPM(TAG, "Screen on, exit power save mode");
        }
    }

    public String getDebugString() {
        StringBuffer sb = new StringBuffer();
        sb.append("GPM Status: ").append(this.mGpsDisableByGPM ? Constants.Metadata.ENABLED : "disabled").append("\n");
        sb.append("Sensor: ").append(this.mSensorStatus == 1 ? "motionless" : "moving").append("\n");
        sb.append("Signal: ").append(this.mGpsSignalStatus == 11 ? "weak" : "strong").append("\n");
        sb.append("mEnterCount: ").append(this.mEnterCount).append("\n");
        return sb.toString();
    }
}
