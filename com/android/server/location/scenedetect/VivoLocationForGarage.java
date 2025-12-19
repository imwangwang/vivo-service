package com.android.server.location.scenedetect;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.GnssStatus;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.UserHandle;
import com.android.server.am.frozen.FrozenUtils;
import com.android.server.audio.VivoAudioServiceImpl;
import com.android.server.display.color.colormanager.VivoColorModeController;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.android.server.location.VivoIVgnssService;
import com.android.server.location.VivoIVgnssService.VendorGarageUtil;
import com.android.server.location.VivoLocThread;
import com.android.server.location.vcode.TaskRGC;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.QoSConstants;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/* loaded from: classes.dex */
public class VivoLocationForGarage {
    private static final String TAG = "VivoLocationForGarage";
    private static volatile VivoLocationForGarage mVivoLocationForGarage = null;
    private BluetoothAdapter mBluetoothAdapter;
    private BluetoothManager mBluetoothManager;
    private Context mContext;
    private VivoIVgnssService mGnss;
    private VivoLocationForGarageHandler mHandler;
    private LocationManager mLocationManager;
    private SensorManager mSensorManager;
    private Sensor mStepDetector;
    private WifiManager mWifiManager;
    private final String DebugAction = "com.vivo.GarageLocation.action.Debug";
    private final String FoolAction = "vivo.intent.action.location.GarageDetect";
    private final String BootCompleted = "android.intent.action.BOOT_COMPLETED";
    private final Object mLock = new Object();
    private boolean DEBUG = false;
    private final long GPS_VALID_TIME = 259200000;
    private final long NET_VALID_TIME = TaskRGC.FLESH_TIME_THREDSHOLD;
    private final int CN0SaveLimit = 10;
    private final int CN0MaxLimit = 5;
    private final int CNOLowLimit = 15;
    private final long CN0LostLimit = VivoBackupCommonUtil.RETRY_BIND_INTERVAL;
    private final int LOW_CN0 = 0;
    private final int HIGH_CN0 = 1;
    private final int DEFAULT_CN0 = -1;
    private final long INTERVAL = VivoBackupCommonUtil.RETRY_BIND_INTERVAL;
    private final int WIFI_SAVED_ENOUGH = 10;
    private final int WIFI_SCAN_NEW_BANNED = -1;
    private final int WIFI_SCAN_NEW_START = 1;
    private final int WIFI_SCAN_NEW_PASSIVE = 2;
    private final int DEFAULT_SCAN = -1;
    private final int SCAN_OK = 1;
    private final int SCAN_ERROR = 0;
    private final int ScanCount = 3;
    private final int WifiMinLevel = -80;
    private final double SameAPPercent = 0.4d;
    private final int BLUETOOTH_NEW = 1;
    private final int BLUETOOTH_BACK = 2;
    private final long STEP_EXPIRED_TIME = 10000;
    private final String AI_KEY = "108535799254914070";
    private final String Ability_Id = "1000-FF020001";
    private final int AI_DEFAULT = -1;
    private final int AI_INIT = 0;
    private final int AI_START = 1;
    private final int AI_SUCCESS = 2;
    private final int AI_TIMEOUT = 3;
    private final int AI_STOP = 4;
    private final int MSG_GNSS_REQUIRED = 101;
    private final int MSG_WIFI_REQUIRED = 201;
    private final int MSG_BLUETOOTH_REQUIRED = VivoAudioServiceImpl.MSG.MSG_ON_VAPC_STARTBTSCO_EVENT;
    private final int MSG_SENSOR_REQUIRED = 401;
    private final int MSG_SET_REQUEST_ON = 501;
    private final int MSG_SET_REQUEST_OFF = 502;
    private final int MSG_SET_REQUEST_OFF_SENSOR = 503;
    private final int MSG_AI_UNREGISTER = 504;
    private final int MSG_REPEAT_LOCATION_REPORT = 505;
    private final int MSG_REMOVE_NETWORK_LOCATION_REQUEST = 506;
    private final int MSG_BOOT_COMPLETED = 507;
    private final int MSG_GARAGE_TIMEOUT = VivoColorModeController.VIVO_COLOR_MODE_AOD;
    private final int MSG_GARAGE_OUT_RESET = VivoColorModeController.VIVO_COLOR_MODE_FINGERPRINT;
    private final int HANDLER_UNREGISTERED_AI_DELAY = 10000;
    private final int HANDLER_SET_REQUEST_ON_DELAY = 10000;
    private final int HANDLER_SET_REQUEST_OFF_DELAY = 10000;
    private final int HANDLER_SET_REQUEST_OFF_SENSOR_DELAY = 180000;
    private final int HANDLER_REMOVE_REQUEST_NETWORK_DELAY = 20000;
    private final int HANDLER_AI_UNREGISTER_DELAY = 300000;
    private final int HANDLER_REPORT_LOCATION_DELAY = 1000;
    private final int HANDLER_GARAGE_TIMEOUT_DELAY = FrozenUtils.ONE_MIN_10;
    private final int IN_CHECK_TIMEOUT = FrozenUtils.ONE_MIN_10;
    private HashMap<String, String> mVCodeParams = new HashMap<>();
    private String mCuid = "";
    private String mAdiu = "";
    private ArrayList<OnGarageStatusChanged> mOnGarageStatusChangeds = new ArrayList<>();
    private VivoGarageUtil mVivoGarageUtil = new VivoGarageUtil();
    private boolean mDebugMode = false;
    private boolean mGNSSDebugMode = false;
    private boolean mIsMapSetRequested = false;
    private Runnable mRunnable = new Runnable() { // from class: com.android.server.location.scenedetect.VivoLocationForGarage.1
        @Override // java.lang.Runnable
        public void run() {
            VLog.d(VivoLocationForGarage.TAG, "start New Scan: " + VivoLocationForGarage.this.mVivoGarageUtil.startNewScan + "|" + VivoLocationForGarage.this.mVivoGarageUtil.scanCountForNew + ", start Old Scan " + VivoLocationForGarage.this.mVivoGarageUtil.startOldScan + "|" + VivoLocationForGarage.this.mVivoGarageUtil.scanCountForOld);
            if (VivoLocationForGarage.this.mWifiManager != null) {
                if (VivoLocationForGarage.this.mVivoGarageUtil.startNewScan == 1 || VivoLocationForGarage.this.mVivoGarageUtil.startOldScan) {
                    if (VivoLocationForGarage.this.mVivoGarageUtil.startNewScan == 1) {
                        VivoLocationForGarage.this.mVivoGarageUtil.scanCountForNew++;
                        if (VivoLocationForGarage.this.mVivoGarageUtil.scanCountForNew <= 3) {
                            VivoLocationForGarage.this.mWifiManager.startScan();
                            VivoLocationForGarage.this.mHandler.postDelayed(VivoLocationForGarage.this.mRunnable, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                        }
                    }
                    if (VivoLocationForGarage.this.mVivoGarageUtil.startOldScan) {
                        VivoLocationForGarage.this.mVivoGarageUtil.scanCountForOld++;
                        if (VivoLocationForGarage.this.mVivoGarageUtil.scanCountForOld <= 3) {
                            VivoLocationForGarage.this.mWifiManager.startScan();
                            VivoLocationForGarage.this.mHandler.postDelayed(VivoLocationForGarage.this.mRunnable, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                        }
                    }
                }
            }
        }
    };
    private LocationListener mLocationListener = new LocationListener() { // from class: com.android.server.location.scenedetect.VivoLocationForGarage.2
        @Override // android.location.LocationListener
        public void onLocationChanged(Location location) {
            if ((VivoLocationForGarage.this.mVivoGarageUtil.mInGarage == 1 || VivoLocationForGarage.this.mVivoGarageUtil.mAiStatus == 2) && location != null && "network".equals(location.getProvider())) {
                Bundle mBundle = location.getExtras();
                if (mBundle != null && mBundle.getInt("VFL", 0) != 1) {
                    VLog.d(VivoLocationForGarage.TAG, "received the new network location and saved it");
                    VivoLocationForGarage.this.mVivoGarageUtil.mNewNetLocation = new Location(location);
                    VivoLocationForGarage.this.mVivoGarageUtil.mNewNetLocation.setExtras(new Bundle());
                    VivoLocationForGarage.this.mVivoGarageUtil.mNewNetLocationTime = System.currentTimeMillis();
                    if (VivoLocationForGarage.this.mHandler.hasMessages(506)) {
                        VivoLocationForGarage.this.mHandler.removeMessages(506);
                    }
                    VivoLocationForGarage.this.mHandler.sendEmptyMessage(506);
                    synchronized (VivoLocationForGarage.this.mLock) {
                        VivoLocationForGarage.this.mVCodeParams.put("net_new", location.getLatitude() + "_" + location.getLongitude());
                    }
                    return;
                }
                VLog.e(VivoLocationForGarage.TAG, "Bundle error: " + (mBundle != null ? Integer.valueOf(mBundle.getInt("VFL", 0)) : "null"));
                return;
            }
            VLog.e(VivoLocationForGarage.TAG, "location error: " + location);
        }
    };
    private GnssStatus.Callback mGNSSCallback = new GnssStatus.Callback() { // from class: com.android.server.location.scenedetect.VivoLocationForGarage.3
        @Override // android.location.GnssStatus.Callback
        public void onStarted() {
            VLog.d(VivoLocationForGarage.TAG, "GNSS Started");
        }

        @Override // android.location.GnssStatus.Callback
        public void onStopped() {
            VLog.d(VivoLocationForGarage.TAG, "GNSS Stopped");
        }

        @Override // android.location.GnssStatus.Callback
        public void onFirstFix(int ttffMillis) {
            VLog.d(VivoLocationForGarage.TAG, "GNSS First Fix");
        }

        @Override // android.location.GnssStatus.Callback
        public void onSatelliteStatusChanged(GnssStatus gnssStatus) {
            double avg = 0.0d;
            int count = 0;
            long time = System.currentTimeMillis();
            for (int i = 0; i < gnssStatus.getSatelliteCount() && gnssStatus.getCn0DbHz(i) > 0.0f; i++) {
                int type = gnssStatus.getConstellationType(i);
                if (type == 1 || type == 5 || type == 3 || type == 6) {
                    avg += gnssStatus.getCn0DbHz(i);
                    count++;
                }
            }
            if (count != 0) {
                avg /= count;
            }
            if (!VivoLocationForGarage.this.mVivoGarageUtil.mCn0AvgEnough && VivoLocationForGarage.this.mVivoGarageUtil.mCn0AvgCount == 8) {
                VivoLocationForGarage.this.mVivoGarageUtil.mCn0AvgEnough = true;
            }
            VivoLocationForGarage.this.mVivoGarageUtil.mCn0AvgCount = (VivoLocationForGarage.this.mVivoGarageUtil.mCn0AvgCount + 1) % 10;
            VivoLocationForGarage.this.mVivoGarageUtil.mCn0Avg[VivoLocationForGarage.this.mVivoGarageUtil.mCn0AvgCount] = avg;
            if (count > 4 && avg > 15.0d) {
                VivoLocationForGarage.this.mVivoGarageUtil.mIsLowCn0 = false;
                if (VivoLocationForGarage.this.mVivoGarageUtil.mMapRequestedTime < time) {
                    VivoLocationForGarage.this.mVivoGarageUtil.mIsNotLowCn0StopTime = time;
                }
            } else if (VivoLocationForGarage.this.mVivoGarageUtil.mCn0AvgEnough && VivoLocationForGarage.this.getCn0Avg() < 5.0d) {
                VivoLocationForGarage.this.mVivoGarageUtil.mIsLowCn0 = true;
            }
            if (VivoLocationForGarage.this.mGNSSDebugMode) {
                VivoLocationForGarage.this.mVivoGarageUtil.mGNSSIsLow = 1;
                if (VivoLocationForGarage.this.mVivoGarageUtil.mMapRequestedTime < time) {
                    VivoLocationForGarage.this.mVivoGarageUtil.mIsNotLowCn0StopTime = time;
                }
                VivoLocationForGarage.this.mHandler.sendMessage(Message.obtain(VivoLocationForGarage.this.mHandler, 101, 0, 0));
            } else if (VivoLocationForGarage.this.mVivoGarageUtil.mIsLowCn0 && time - VivoLocationForGarage.this.mVivoGarageUtil.mLastGNSSLocationTime > VivoBackupCommonUtil.RETRY_BIND_INTERVAL) {
                VivoLocationForGarage.this.mVivoGarageUtil.mGNSSIsLow = 0;
                VivoLocationForGarage.this.mVivoGarageUtil.mGNSSIsLowTime = time;
                VivoLocationForGarage.this.mHandler.sendMessage(Message.obtain(VivoLocationForGarage.this.mHandler, 101, 1, 0));
            } else if (!VivoLocationForGarage.this.mVivoGarageUtil.mIsLowCn0) {
                VivoLocationForGarage.this.mVivoGarageUtil.mGNSSIsLow = 1;
                VivoLocationForGarage.this.mHandler.sendMessage(Message.obtain(VivoLocationForGarage.this.mHandler, 101, 0, 0));
            }
            VLog.d(VivoLocationForGarage.TAG, "CN0 Avg: " + avg + ", Low " + VivoLocationForGarage.this.mVivoGarageUtil.mIsLowCn0 + ", Time " + (time - VivoLocationForGarage.this.mVivoGarageUtil.mLastGNSSLocationTime) + ", Count " + VivoLocationForGarage.this.mVivoGarageUtil.mCn0AvgCount + ", mGNSSDebugMode " + VivoLocationForGarage.this.mGNSSDebugMode);
        }
    };
    private SensorEventListener mSensorEventListener = new SensorEventListener() { // from class: com.android.server.location.scenedetect.VivoLocationForGarage.4
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            switch (event.sensor.getType()) {
                case 18:
                    long time = System.currentTimeMillis();
                    VivoLocationForGarage.this.mVivoGarageUtil.mStepDetectedTime = time;
                    VivoLocationForGarage.this.mVivoGarageUtil.mStepDetected = true;
                    VivoLocationForGarage.this.mVivoGarageUtil.mStepDetectArrayList.add(Long.valueOf(time));
                    VLog.d(VivoLocationForGarage.TAG, "SENSOR_TYPE_STEP_DETECTOR: " + event.values[0] + ", size " + VivoLocationForGarage.this.mVivoGarageUtil.mStepDetectArrayList.size());
                    for (int index = 0; index < VivoLocationForGarage.this.mVivoGarageUtil.mStepDetectArrayList.size(); index++) {
                        if (Math.abs(((Long) VivoLocationForGarage.this.mVivoGarageUtil.mStepDetectArrayList.get(index)).longValue() - time) > 10000) {
                            VivoLocationForGarage.this.mVivoGarageUtil.mStepDetectArrayList.remove(index);
                            VLog.d(VivoLocationForGarage.TAG, "remove the timeout step " + VivoLocationForGarage.this.mVivoGarageUtil.mStepDetectArrayList.size());
                        }
                    }
                    if (VivoLocationForGarage.this.mHandler != null) {
                        VivoLocationForGarage.this.mHandler.sendMessage(Message.obtain(VivoLocationForGarage.this.mHandler, 401, 1, 0));
                        break;
                    }
                    break;
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
            if (sensor.getType() == 18) {
                VLog.d(VivoLocationForGarage.TAG, "SENSOR_TYPE_STEP_DETECTOR ACC Changed: " + accuracy);
            }
        }
    };
    private final BroadcastReceiver mBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.location.scenedetect.VivoLocationForGarage.5
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            List<ScanResult> scanResults;
            boolean enoughWifi;
            try {
                String action = intent.getAction();
                VLog.d(VivoLocationForGarage.TAG, "received broadcast " + action);
                if ("android.intent.action.BOOT_COMPLETED".equals(action)) {
                    VivoLocationForGarage.this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.location.scenedetect.VivoLocationForGarage.5.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoLocationForGarage.this.mGnss.isEnable();
                        }
                    }, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                    return;
                }
                if (!"android.net.wifi.SCAN_RESULTS".equals(action)) {
                    if ("android.bluetooth.adapter.action.STATE_CHANGED".equals(intent.getAction())) {
                        VLog.d(VivoLocationForGarage.TAG, "bluetooth ACTION_STATE_CHANGED " + VivoLocationForGarage.this.typeToString(intent.getIntExtra("android.bluetooth.adapter.extra.STATE", 0), "BluetoothAdapter"));
                        return;
                    }
                    if ("android.bluetooth.adapter.action.CONNECTION_STATE_CHANGED".equals(intent.getAction())) {
                        int state = intent.getIntExtra("android.bluetooth.adapter.extra.CONNECTION_STATE", -1);
                        BluetoothDevice device = (BluetoothDevice) intent.getParcelableExtra("android.bluetooth.device.extra.DEVICE");
                        VLog.d(VivoLocationForGarage.TAG, "bluetooth ACTION_CONNECTION_STATE_CHANGED : " + VivoLocationForGarage.this.typeToString(state, "BluetoothDevice") + "|" + device.getName() + "|" + device.getType());
                        switch (state) {
                            case 0:
                                if (VivoLocationForGarage.this.getIsCarKitDevice(device)) {
                                    VivoLocationForGarage.this.carDisconnected(device);
                                    return;
                                }
                                return;
                            case 1:
                            default:
                                return;
                            case 2:
                                if (VivoLocationForGarage.this.getIsCarKitDevice(device)) {
                                    VivoLocationForGarage.this.carConnected(device);
                                    return;
                                }
                                return;
                        }
                    }
                    if ("com.vivo.GarageLocation.action.Debug".equals(intent.getAction())) {
                        VivoLocationForGarage.this.mDebugMode = intent.getBooleanExtra("GarageDebug", false);
                        if (VivoLocationForGarage.this.mDebugMode) {
                            VivoLocationForGarage.this.DEBUG = true;
                        }
                        VLog.d(VivoLocationForGarage.TAG, "DEBUG " + VivoLocationForGarage.this.mDebugMode);
                        VLog.d(VivoLocationForGarage.TAG, "DEBUG " + VivoLocationForGarage.this.mVivoGarageUtil.toString());
                        VivoLocationForGarage.this.mGNSSDebugMode = intent.getBooleanExtra("GarageGNSSDebug", false);
                        VLog.d(VivoLocationForGarage.TAG, "DEBUG " + VivoLocationForGarage.this.mDebugMode + ",mGNSSDebugMode " + VivoLocationForGarage.this.mGNSSDebugMode);
                        return;
                    }
                    return;
                }
                boolean success = intent.getBooleanExtra("resultsUpdated", false);
                if (success && (scanResults = VivoLocationForGarage.this.mWifiManager.getScanResults()) != null && !scanResults.isEmpty()) {
                    ArrayList<String> arrayList = new ArrayList<>();
                    for (int i = 0; i < scanResults.size(); i++) {
                        ScanResult scanResult = scanResults.get(i);
                        if (scanResult.level > -80) {
                            arrayList.add(scanResult.BSSID);
                        }
                    }
                    VLog.d(VivoLocationForGarage.TAG, "scanned for pre-wifi: " + VivoLocationForGarage.this.mVivoGarageUtil.startOldScan + ",scanned for cur-wifi: " + VivoLocationForGarage.this.mVivoGarageUtil.startNewScan + ", cur-wifi scanned : " + VivoLocationForGarage.this.mVivoGarageUtil.newScanCount + ", current count: " + arrayList.size() + ", pre-wifi scanned: " + VivoLocationForGarage.this.mVivoGarageUtil.mOldScanResults.size());
                    if (VivoLocationForGarage.this.mVivoGarageUtil.startOldScan && !arrayList.isEmpty() && VivoLocationForGarage.this.mVivoGarageUtil.mOldScanResults.size() < 3) {
                        VivoLocationForGarage.this.mVivoGarageUtil.mOldScanResults.add(arrayList);
                    }
                    if (VivoLocationForGarage.this.mVivoGarageUtil.startOldScan && VivoLocationForGarage.this.mVivoGarageUtil.mOldScanResults.size() >= 3) {
                        VivoLocationForGarage.this.mVivoGarageUtil.startOldScan = false;
                        Iterator it = VivoLocationForGarage.this.mVivoGarageUtil.mOldScanResults.iterator();
                        while (true) {
                            if (!it.hasNext()) {
                                enoughWifi = false;
                                break;
                            }
                            ArrayList<String> tempList = (ArrayList) it.next();
                            if (tempList.size() > 10) {
                                enoughWifi = true;
                                break;
                            }
                        }
                        VivoLocationForGarage.this.mVivoGarageUtil.wifiOldScanStart = false;
                        VivoLocationForGarage.this.mVivoGarageUtil.wifiSavedEnough = enoughWifi;
                        if (!enoughWifi) {
                            VLog.e(VivoLocationForGarage.TAG, "the cached wifi is not enough, use the non-wifi mode, maybe not accurate");
                        }
                        StringBuilder wifiCount = new StringBuilder();
                        int index = 0;
                        while (index < VivoLocationForGarage.this.mVivoGarageUtil.mOldScanResults.size()) {
                            wifiCount.append(((ArrayList) VivoLocationForGarage.this.mVivoGarageUtil.mOldScanResults.get(index)).size()).append(index < VivoLocationForGarage.this.mVivoGarageUtil.mOldScanResults.size() - 1 ? "_" : "");
                            index++;
                        }
                        synchronized (VivoLocationForGarage.this.mLock) {
                            VivoLocationForGarage.this.mVCodeParams.put("wifi_in", wifiCount.toString());
                        }
                    }
                    if (VivoLocationForGarage.this.mVivoGarageUtil.startNewScan > 0 && !arrayList.isEmpty() && !VivoLocationForGarage.this.mVivoGarageUtil.mOldScanResults.isEmpty()) {
                        if (VivoLocationForGarage.this.checkSameAPs(arrayList)) {
                            VivoLocationForGarage.this.mVivoGarageUtil.startNewScan = -1;
                            VivoLocationForGarage.this.mVivoGarageUtil.newScanCount = 0;
                            VivoLocationForGarage.this.mVivoGarageUtil.wifiNewScanStart = false;
                            VivoLocationForGarage.this.mVivoGarageUtil.wifiScanIsSame = 1;
                        } else {
                            VivoLocationForGarage.this.mVivoGarageUtil.newScanCount++;
                        }
                    }
                    if (VivoLocationForGarage.this.mVivoGarageUtil.startNewScan > 0 && VivoLocationForGarage.this.mVivoGarageUtil.newScanCount >= 3) {
                        VivoLocationForGarage.this.mVivoGarageUtil.startNewScan = 2;
                        VivoLocationForGarage.this.mVivoGarageUtil.wifiNewScanStart = false;
                        VivoLocationForGarage.this.mVivoGarageUtil.wifiScanIsSame = 0;
                    }
                    if (VivoLocationForGarage.this.mHandler != null && VivoLocationForGarage.this.mVivoGarageUtil.startNewScan > 0) {
                        VivoLocationForGarage.this.mHandler.sendMessage(Message.obtain(VivoLocationForGarage.this.mHandler, 201, 1, 0));
                    }
                }
            } catch (Exception e) {
                VLog.e(VivoLocationForGarage.TAG, e.toString());
            }
        }
    };

    public interface OnGarageStatusChanged {
        void backGarage();

        void inGarage();

        void outGarage();

        void outGarageTimeout();
    }

    public static final VivoLocationForGarage getInstance(Context context) {
        if (mVivoLocationForGarage == null) {
            synchronized (VivoLocationForGarage.class) {
                if (mVivoLocationForGarage == null) {
                    mVivoLocationForGarage = new VivoLocationForGarage(context);
                }
            }
        }
        return mVivoLocationForGarage;
    }

    public static final VivoLocationForGarage getInstance() {
        return mVivoLocationForGarage;
    }

    private VivoLocationForGarage(Context context) {
        VLog.d(TAG, "VivoLocationForGarage Init");
        this.mContext = context;
        this.mHandler = new VivoLocationForGarageHandler(VivoLocThread.getInstance().getGnssProviderLooper());
        this.mLocationManager = (LocationManager) this.mContext.getSystemService("location");
        this.mWifiManager = (WifiManager) this.mContext.getSystemService("wifi");
        this.mBluetoothManager = (BluetoothManager) this.mContext.getSystemService("bluetooth");
        this.mBluetoothAdapter = this.mBluetoothManager.getAdapter();
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mStepDetector = this.mSensorManager.getDefaultSensor(18);
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.net.wifi.SCAN_RESULTS");
        intentFilter.addAction("android.net.wifi.STATE_CHANGE");
        intentFilter.addAction("android.bluetooth.adapter.action.STATE_CHANGED");
        intentFilter.addAction("android.bluetooth.adapter.action.CONNECTION_STATE_CHANGED");
        intentFilter.addAction("com.vivo.GarageLocation.action.Debug");
        intentFilter.addAction("android.intent.action.BOOT_COMPLETED");
        if (this.mHandler != null) {
            this.mContext.registerReceiver(this.mBroadcastReceiver, intentFilter, null, this.mHandler, 2);
        }
        this.mVivoGarageUtil.mInGarage = -1;
        this.mGnss = VivoIVgnssService.getInstance();
    }

    public int addListener(OnGarageStatusChanged mOnGarageStatusChanged) {
        if (mOnGarageStatusChanged == null) {
            return -1;
        }
        if (this.mOnGarageStatusChangeds.contains(mOnGarageStatusChanged)) {
            return 0;
        }
        this.mOnGarageStatusChangeds.add(mOnGarageStatusChanged);
        VLog.d(TAG, "listener " + mOnGarageStatusChanged + " added, currently size " + this.mOnGarageStatusChangeds.size());
        return 1;
    }

    public int removeListener(OnGarageStatusChanged mOnGarageStatusChanged) {
        if (mOnGarageStatusChanged == null) {
            return -1;
        }
        if (!this.mOnGarageStatusChangeds.contains(mOnGarageStatusChanged)) {
            return 0;
        }
        this.mOnGarageStatusChangeds.remove(mOnGarageStatusChanged);
        VLog.d(TAG, "listener " + mOnGarageStatusChanged + " removed, currently size " + this.mOnGarageStatusChangeds.size());
        return 1;
    }

    public void setMapId(Location mLocation) {
        if (mLocation == null || mLocation.getExtras() == null) {
            return;
        }
        if (this.mCuid != null && !this.mCuid.isEmpty() && this.mAdiu != null && !this.mAdiu.isEmpty()) {
            return;
        }
        Bundle mBundle = mLocation.getExtras();
        if ("com.amap.android.location".equals(mBundle.getString(QoSConstants.BUNDLE_KEY_COMPILE_SOURCE))) {
            this.mAdiu = mBundle.getString("adiu");
        }
        if ("com.baidu.map.location".equals(mBundle.getString(QoSConstants.BUNDLE_KEY_COMPILE_SOURCE))) {
            this.mCuid = mBundle.getString("cuid");
        }
    }

    public void setRequest(boolean requested, String pkg) {
        VLog.d(TAG, "map has setRequested " + requested + "|" + this.mIsMapSetRequested);
        if (this.mHandler != null) {
            synchronized (this.mLock) {
                if (requested) {
                    this.mIsMapSetRequested = true;
                    if (this.mHandler.hasMessages(502)) {
                        this.mHandler.removeMessages(502);
                    }
                    if (!this.mHandler.hasMessages(501)) {
                        if (this.mVivoGarageUtil.mAiStatus == -1) {
                            VLog.d(TAG, "AieAbilityManager create and init");
                            this.mVivoGarageUtil.mAiStatus = 0;
                        }
                        this.mHandler.sendEmptyMessageDelayed(501, 10000L);
                    }
                    this.mVCodeParams.put("pkg", pkg);
                    this.mVCodeParams.put("navi_start", String.valueOf(System.currentTimeMillis()));
                } else {
                    this.mIsMapSetRequested = false;
                    if (this.mVivoGarageUtil.mInGarage == 2) {
                        VLog.d(TAG, "reset the util because of check comleted");
                        this.mVivoGarageUtil = new VivoGarageUtil();
                    }
                    if (this.mHandler.hasMessages(501)) {
                        this.mHandler.removeMessages(501);
                    }
                    if (this.mHandler.hasMessages(502)) {
                        this.mHandler.removeMessages(502);
                    }
                    this.mHandler.sendEmptyMessageDelayed(502, 10000L);
                    synchronized (this.mLock) {
                        this.mVCodeParams.put("navi_stop", String.valueOf(System.currentTimeMillis()));
                    }
                }
            }
        }
    }

    public boolean getRequest() {
        return this.mIsMapSetRequested;
    }

    public void onGNSSLocationChanged(Location mLocation) {
        if (mLocation != null) {
            if (this.mVivoGarageUtil.mIsMapRequested && this.mVivoGarageUtil.mInGarage == -1) {
                this.mVivoGarageUtil.mLastGNSSLocation = new Location(mLocation);
                this.mVivoGarageUtil.mLastGNSSLocation.setExtras(new Bundle());
                this.mVivoGarageUtil.mLastGNSSLocationTime = System.currentTimeMillis();
                VLog.i(TAG, "GNSS Location Changed");
                synchronized (this.mLock) {
                    this.mVCodeParams.put("gps_cache", mLocation.getLatitude() + "_" + mLocation.getLongitude());
                }
            }
            synchronized (this.mLock) {
                if (this.mVivoGarageUtil.mIsMapRequested && ((this.mVivoGarageUtil.mInGarage == 2 || this.mVivoGarageUtil.mAiStatus == 2) && !this.mVCodeParams.containsKey("gps_new"))) {
                    this.mVCodeParams.put("gps_new", mLocation.getLatitude() + "_" + mLocation.getLongitude());
                    this.mVCodeParams.put("ttff_out", String.valueOf(System.currentTimeMillis() - this.mVivoGarageUtil.mIsNotLowCn0StopTime));
                    StringBuilder mStringBuilder = new StringBuilder();
                    if (this.mVivoGarageUtil.mLastGNSSLocation != null) {
                        mStringBuilder.append(mLocation.distanceTo(this.mVivoGarageUtil.mLastGNSSLocation)).append("_");
                    }
                    if (this.mVivoGarageUtil.mNewNetLocation != null) {
                        mStringBuilder.append(mLocation.distanceTo(this.mVivoGarageUtil.mNewNetLocation));
                    }
                    this.mVCodeParams.put("dis_out", mStringBuilder.toString());
                }
            }
        }
    }

    private Location getLastLocation(boolean isLocation) {
        long netPastTime = Math.abs(this.mVivoGarageUtil.mNewNetLocationTime - System.currentTimeMillis());
        long gpsPastTime = Math.abs(this.mVivoGarageUtil.mLastGNSSLocationTime - System.currentTimeMillis());
        VLog.d(TAG, "netPastTime " + netPastTime + ", gpsPastTime " + gpsPastTime);
        if (isLocation && ((this.mVivoGarageUtil.mNewNetLocation == null || netPastTime > TaskRGC.FLESH_TIME_THREDSHOLD) && gpsPastTime <= 259200000)) {
            VLog.d(TAG, "report the gps because of no net");
            return this.mVivoGarageUtil.mLastGNSSLocation;
        }
        if (this.mVivoGarageUtil.mNewNetLocation != null && netPastTime < TaskRGC.FLESH_TIME_THREDSHOLD) {
            Bundle mBundle = this.mVivoGarageUtil.mNewNetLocation.getExtras();
            if (!checkCellLocation(mBundle)) {
                VLog.d(TAG, "report the net because of wf type");
                return this.mVivoGarageUtil.mNewNetLocation;
            }
        }
        if (isLocation && gpsPastTime <= 259200000) {
            VLog.d(TAG, "report the gps because of not too long");
            return this.mVivoGarageUtil.mLastGNSSLocation;
        }
        VLog.d(TAG, "report the null");
        return null;
    }

    public VivoIVgnssService.VendorGarageUtil getHalObject(VivoGarageUtil mVivoGarageUtil, boolean mIsSensorRegistered, long mCurrentTime) {
        VivoIVgnssService vivoIVgnssService = this.mGnss;
        Objects.requireNonNull(vivoIVgnssService);
        VivoIVgnssService.VendorGarageUtil object = vivoIVgnssService.new VendorGarageUtil();
        object.valid = true;
        object.mIsSensorRegistered = mIsSensorRegistered;
        object.mCurrentTime = mCurrentTime;
        object.mInGarage = mVivoGarageUtil.mInGarage;
        object.mInGarageTime = mVivoGarageUtil.mInGarageTime;
        object.mIsMapRequested = mVivoGarageUtil.mIsMapRequested;
        object.mGNSSIsLow = mVivoGarageUtil.mGNSSIsLow;
        object.mMapRequestedTime = mVivoGarageUtil.mMapRequestedTime;
        object.mLastGNSSLocationTime = mVivoGarageUtil.mLastGNSSLocationTime;
        object.mNewNetLocationTime = mVivoGarageUtil.mNewNetLocationTime;
        object.mLastGNSSLocation = mVivoGarageUtil.mLastGNSSLocation == null ? "" : mVivoGarageUtil.mLastGNSSLocation.toString();
        object.mNewNetLocation = mVivoGarageUtil.mNewNetLocation != null ? mVivoGarageUtil.mNewNetLocation.toString() : "";
        object.mCn0AvgEnough = mVivoGarageUtil.mCn0AvgEnough;
        object.mIsLowCn0 = mVivoGarageUtil.mIsLowCn0;
        object.mCn0AvgCount = mVivoGarageUtil.mCn0AvgCount;
        object.mIsNotLowCn0StopTime = mVivoGarageUtil.mIsNotLowCn0StopTime;
        object.mCn0Avg = mVivoGarageUtil.mCn0Avg;
        object.newScanCount = mVivoGarageUtil.newScanCount;
        object.scanCountForNew = mVivoGarageUtil.scanCountForNew;
        object.scanCountForOld = mVivoGarageUtil.scanCountForOld;
        object.startNewScan = mVivoGarageUtil.startNewScan;
        object.wifiScanIsSame = mVivoGarageUtil.wifiScanIsSame;
        object.startOldScan = mVivoGarageUtil.startOldScan;
        object.wifiOldScanStart = mVivoGarageUtil.wifiOldScanStart;
        object.wifiNewScanStart = mVivoGarageUtil.wifiNewScanStart;
        object.wifiSavedEnough = mVivoGarageUtil.wifiSavedEnough;
        object.mBluetoothConnected = mVivoGarageUtil.mBluetoothConnected;
        object.mBluetoothConnectedTime = mVivoGarageUtil.mBluetoothConnectedTime;
        object.mBluetoothType = mVivoGarageUtil.mBluetoothType;
        object.mBluetoothMac = mVivoGarageUtil.mBluetoothMac;
        object.mStepDetected = mVivoGarageUtil.mStepDetected;
        object.mStepDetectedTime = mVivoGarageUtil.mStepDetectedTime;
        object.mStepDetectArrayListSize = mVivoGarageUtil.mStepDetectArrayList.size();
        return object;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void requestAiDetect() {
        VLog.d(TAG, "request Ai Detect " + this.mVivoGarageUtil.mAiStatus);
        if (this.mVivoGarageUtil.mGNSSIsLow == 0 && this.mVivoGarageUtil.mAiStatus == 0) {
            this.mVivoGarageUtil.mAiStartTime = System.currentTimeMillis();
            this.mVivoGarageUtil.mAiStatus = 1;
            synchronized (this.mLock) {
                this.mVCodeParams.put("ai_trriger", String.valueOf(this.mVivoGarageUtil.mAiStartTime));
            }
            this.mHandler.sendMessageDelayed(Message.obtain(this.mHandler, 504, 3, 0), TaskRGC.FLESH_TIME_THREDSHOLD);
        }
    }

    private boolean checkCellLocation(Bundle mBundle) {
        if (mBundle == null || "cl".equals(mBundle.getString("netType")) || "3".equals(mBundle.getString("reType"))) {
            return true;
        }
        if ("vivo_nlp".equals(mBundle.getString(QoSConstants.BUNDLE_KEY_COMPILE_SOURCE))) {
            if ("2".equals(mBundle.getString("type")) || "3".equals(mBundle.getString("type")) || !"new".equals(mBundle.getString("fuse_type"))) {
                return true;
            }
            return false;
        }
        return false;
    }

    public void doCheck() {
        if (this.DEBUG) {
            VLog.d(TAG, "DEBUG: " + this.mVivoGarageUtil.toString());
        }
        if (this.mGnss.isEnable()) {
            VivoIVgnssService.VendorGarageUtil object = getHalObject(this.mVivoGarageUtil, this.mHandler.hasMessages(503), System.currentTimeMillis());
            int result = this.mGnss.get_garage_process(object);
            if (this.DEBUG) {
                VLog.d(TAG, "checked completed : " + result);
            }
            if (result == 0) {
                this.mVivoGarageUtil.mInGarage = 0;
                this.mVivoGarageUtil.mInGarageTime = System.currentTimeMillis();
                VLog.d(TAG, "checked completed : in");
                startScan(true);
                Iterator<OnGarageStatusChanged> it = this.mOnGarageStatusChangeds.iterator();
                while (it.hasNext()) {
                    OnGarageStatusChanged mOnGarageStatusChanged = it.next();
                    mOnGarageStatusChanged.inGarage();
                }
                synchronized (this.mLock) {
                    this.mVCodeParams.put("navi_in", String.valueOf(this.mVivoGarageUtil.mInGarageTime));
                    this.mVCodeParams.put("in_cost", String.valueOf(this.mVivoGarageUtil.mInGarageTime - Math.max(this.mVivoGarageUtil.mLastGNSSLocationTime, this.mVivoGarageUtil.mGNSSIsLowTime)));
                }
                return;
            }
            if (result != 21 && result != 22 && result != 23 && result != 24) {
                if (result == 31 || result == 32) {
                    if (result == 31) {
                        this.mVivoGarageUtil.mInGarage = 2;
                        VLog.d(TAG, "checked completed : OUT");
                        this.mHandler.sendEmptyMessageDelayed(VivoColorModeController.VIVO_COLOR_MODE_FINGERPRINT, 600000L);
                        synchronized (this.mLock) {
                            this.mVCodeParams.put("navi_out", String.valueOf(System.currentTimeMillis()));
                        }
                    }
                    if (result == 32) {
                        VLog.d(TAG, "checked completed : NOT GOT BACK");
                        this.mHandler.sendEmptyMessage(VivoColorModeController.VIVO_COLOR_MODE_FINGERPRINT);
                        synchronized (this.mLock) {
                            this.mVCodeParams.put("navi_err", "noBack");
                        }
                        return;
                    }
                    return;
                }
                return;
            }
            if (System.currentTimeMillis() - this.mVivoGarageUtil.mInGarageTime < 600000) {
                VLog.e(TAG, "Check Garage Interval Is Too Short, Reset All");
                this.mVivoGarageUtil = new VivoGarageUtil();
                synchronized (this.mLock) {
                    this.mVCodeParams.put("navi_err", "tooShort");
                }
                return;
            }
            if (result == 21) {
                this.mVivoGarageUtil.wifiNewScanStart = true;
                startScan(false);
                VLog.d(TAG, "Check Garage : start scan for back");
            }
            if (result == 22) {
                this.mVivoGarageUtil.mInGarage = 1;
                VLog.d(TAG, "Check Garage : NO WIFI AND BACK");
                startNetLoc();
                reportLocation(true);
                synchronized (this.mLock) {
                    this.mVCodeParams.put("back_cost", String.valueOf(System.currentTimeMillis() - this.mVivoGarageUtil.mMapRequestedTime));
                    this.mVCodeParams.put("navi_back", String.valueOf(System.currentTimeMillis()));
                }
                return;
            }
            if (result == 23) {
                this.mVivoGarageUtil.mInGarage = 1;
                VLog.d(TAG, "Check Garage : WITH WIFI AND BACK");
                startNetLoc();
                reportLocation(true);
                synchronized (this.mLock) {
                    this.mVCodeParams.put("back_cost", String.valueOf(System.currentTimeMillis() - this.mVivoGarageUtil.mMapRequestedTime));
                    this.mVCodeParams.put("navi_back", String.valueOf(System.currentTimeMillis()));
                }
                return;
            }
            if (result == 24) {
                VLog.d(TAG, "Check Garage : Wait AP Scan");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reportLocation(boolean z) {
        if (this.mVivoGarageUtil.mInGarage == 1 || this.mVivoGarageUtil.mAiStatus == 2) {
            VLog.d(TAG, "report the location for Loc: " + this.mVivoGarageUtil.mInGarage + ", AI: " + this.mVivoGarageUtil.mAiStatus + ", GNSS: " + this.mVivoGarageUtil.mGNSSIsLow);
            if (this.mVivoGarageUtil.mGarageReportStartedTime == 0) {
                VLog.d(TAG, "notify on in-garage");
                this.mVivoGarageUtil.mGarageReportStartedTime = System.currentTimeMillis();
                if (this.mHandler.hasMessages(VivoColorModeController.VIVO_COLOR_MODE_AOD)) {
                    this.mHandler.removeMessages(VivoColorModeController.VIVO_COLOR_MODE_AOD);
                }
                this.mHandler.sendEmptyMessageDelayed(VivoColorModeController.VIVO_COLOR_MODE_AOD, 600000L);
                Location lastLocation = getLastLocation(z);
                Intent intent = new Intent("vivo.intent.action.location.GarageDetect");
                intent.putExtra("time", System.currentTimeMillis());
                intent.putExtra(MTKMFRCController.CALLBACK_TAG_STATUS, "in");
                intent.putExtra("src", z);
                if (lastLocation != null) {
                    VLog.d(TAG, "report the garage location to broadcast");
                    intent.putExtra("loc", lastLocation.getLatitude() + VivoWmsFoldUiUtil.COMMA_SEPARATOR + lastLocation.getLongitude());
                }
                this.mContext.sendBroadcastAsUser(new Intent("vivo.intent.action.location.GarageDetect"), UserHandle.ALL, "com.vivo.permission.location.GARAGE_RESULT_ACCESS");
                Iterator<OnGarageStatusChanged> it = this.mOnGarageStatusChangeds.iterator();
                while (it.hasNext()) {
                    it.next().backGarage();
                }
            }
            if (!this.mHandler.hasMessages(505) && this.mVivoGarageUtil.mGNSSIsLow == 0 && this.mIsMapSetRequested && this.mVivoGarageUtil.mGarageReportStartedTime > 0 && this.mVivoGarageUtil.mGarageReportStartedTime < Long.MAX_VALUE) {
                this.mHandler.sendMessageDelayed(Message.obtain(this.mHandler, 505, z ? 1 : 0, 0), 1000L);
            }
        }
        if ((this.mVivoGarageUtil.mGNSSIsLow == 1 || this.mVivoGarageUtil.mInGarage == 2) && this.mVivoGarageUtil.mGarageReportStartedTime > 0 && this.mVivoGarageUtil.mGarageReportStartedTime < Long.MAX_VALUE) {
            if (this.mHandler.hasMessages(VivoColorModeController.VIVO_COLOR_MODE_AOD)) {
                this.mHandler.removeMessages(VivoColorModeController.VIVO_COLOR_MODE_AOD);
            }
            VLog.d(TAG, "notify on out-garage");
            Intent intent2 = new Intent("vivo.intent.action.location.GarageDetect");
            intent2.putExtra("time", System.currentTimeMillis());
            intent2.putExtra(MTKMFRCController.CALLBACK_TAG_STATUS, "out");
            this.mContext.sendBroadcastAsUser(new Intent("vivo.intent.action.location.GarageDetect"), UserHandle.ALL, "com.vivo.permission.location.GARAGE_RESULT_ACCESS");
            Iterator<OnGarageStatusChanged> it2 = this.mOnGarageStatusChangeds.iterator();
            while (it2.hasNext()) {
                it2.next().outGarage();
            }
        }
    }

    private void startNetLoc() {
        if (this.mLocationManager != null) {
            this.mLocationManager.requestLocationUpdates("network", 0L, 0.0f, this.mLocationListener);
            VLog.d(TAG, "start net loc and remove it after 20000");
            if (this.mHandler.hasMessages(506)) {
                this.mHandler.removeMessages(506);
            }
            this.mHandler.sendEmptyMessageDelayed(506, 20000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public double getCn0Avg() {
        double avg = 0.0d;
        for (double value : this.mVivoGarageUtil.mCn0Avg) {
            avg += value;
        }
        return avg / 10.0d;
    }

    private void startScan(boolean old) {
        VLog.d(TAG, "WIFI startScan is old : " + old);
        if (old) {
            this.mVivoGarageUtil.startOldScan = true;
        } else {
            this.mVivoGarageUtil.startNewScan = 1;
        }
        this.mHandler.removeCallbacks(this.mRunnable);
        this.mHandler.post(this.mRunnable);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean checkSameAPs(ArrayList<String> arrayList) {
        for (int i = 0; i < this.mVivoGarageUtil.mOldScanResults.size(); i++) {
            double count = 0.0d;
            ArrayList<String> list = (ArrayList) this.mVivoGarageUtil.mOldScanResults.get(i);
            Iterator<String> it = arrayList.iterator();
            while (it.hasNext()) {
                String bssid = it.next();
                if (list.contains(bssid)) {
                    count += 1.0d;
                }
            }
            double contactRatio = 0.0d;
            if (list.size() > 0) {
                contactRatio = count / list.size();
            }
            synchronized (this.mLock) {
                this.mVCodeParams.put("wifi_back", String.valueOf(contactRatio));
            }
            VLog.d(TAG, "check the wifi contact ratio " + String.format(Locale.ROOT, "%.2f", Double.valueOf(contactRatio)));
            if (contactRatio > 0.4d) {
                return true;
            }
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getBoundDevices() {
        if (this.mBluetoothAdapter != null) {
            Set<BluetoothDevice> pairedDevices = this.mBluetoothAdapter.getBondedDevices();
            if (pairedDevices.size() > 0) {
                for (BluetoothDevice bluetoothDevice : pairedDevices) {
                    if (isConnectedDevice(bluetoothDevice)) {
                        boolean isCarBluetooth = getIsCarKitDevice(bluetoothDevice);
                        VLog.d(TAG, "Bluetooth is already bounded, is car: " + isCarBluetooth + "|" + bluetoothDevice.getName() + "|" + (this.DEBUG ? bluetoothDevice.getAddress() : "") + "|" + bluetoothDevice.getType());
                        if (isCarBluetooth) {
                            carConnected(bluetoothDevice);
                        }
                    }
                }
            }
        }
    }

    private boolean isConnectedDevice(BluetoothDevice device) {
        boolean isConnected = false;
        if (device != null) {
            isConnected = device.isConnected();
            VLog.w(TAG, device.getName() + "|" + (this.DEBUG ? device.getAddress() : "") + " is Connected " + isConnected);
        }
        return isConnected;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean getIsCarKitDevice(BluetoothDevice device) {
        boolean isCarKitDevice = false;
        if (device != null) {
            isCarKitDevice = device.isCarKitDevice();
            VLog.w(TAG, device.getName() + "|" + (this.DEBUG ? device.getAddress() : "") + " is carKit " + isCarKitDevice);
            if (this.mDebugMode) {
                VLog.w(TAG, "DEBUG : SET ALL BLUETOOTH TO CAR " + device.getName() + "|" + device.getAddress());
                return true;
            }
        }
        return isCarKitDevice;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void carConnected(BluetoothDevice bluetoothDevice) {
        if (bluetoothDevice != null && this.mHandler != null) {
            boolean isBackCar = false;
            if (this.mVivoGarageUtil.mBluetoothMac != null && !this.mVivoGarageUtil.mBluetoothMac.isEmpty() && this.mVivoGarageUtil.mBluetoothMac.equals(bluetoothDevice.getAddress())) {
                this.mVivoGarageUtil.mBluetoothConnected = true;
                this.mVivoGarageUtil.mBluetoothConnectedTime = System.currentTimeMillis();
                isBackCar = true;
                this.mHandler.sendMessage(Message.obtain(this.mHandler, VivoAudioServiceImpl.MSG.MSG_ON_VAPC_STARTBTSCO_EVENT, 1, 2));
            } else {
                VLog.e(TAG, "reset the util because of different car bluetooth");
                this.mVivoGarageUtil.mInGarage = -1;
                this.mVivoGarageUtil.mInGarageTime = 0L;
                this.mVivoGarageUtil.mBluetoothMac = bluetoothDevice.getAddress();
                this.mVivoGarageUtil.mBluetoothType = bluetoothDevice.getType();
                this.mVivoGarageUtil.mBluetoothConnectedTime = System.currentTimeMillis();
                this.mVivoGarageUtil.mBluetoothConnected = true;
                this.mHandler.sendMessage(Message.obtain(this.mHandler, VivoAudioServiceImpl.MSG.MSG_ON_VAPC_STARTBTSCO_EVENT, 1, 1));
                synchronized (this.mLock) {
                    this.mVCodeParams.put("navi_err", "newBlue");
                }
            }
            VLog.w(TAG, "CAR CONNECTED " + isBackCar + " " + bluetoothDevice.getName() + ", " + (this.DEBUG ? bluetoothDevice.getAddress() : "") + ", " + typeToString(bluetoothDevice.getType(), "BluetoothDevice"));
        }
        synchronized (this.mLock) {
            this.mVCodeParams.put("bt_mac", "true");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void carDisconnected(BluetoothDevice bluetoothDevice) {
        if (bluetoothDevice != null && this.mVivoGarageUtil.mBluetoothMac != null && this.mVivoGarageUtil.mBluetoothMac.equals(bluetoothDevice.getAddress())) {
            this.mVivoGarageUtil.mBluetoothConnected = false;
            if (this.mHandler != null) {
                this.mHandler.sendMessage(Message.obtain(this.mHandler, VivoAudioServiceImpl.MSG.MSG_ON_VAPC_STARTBTSCO_EVENT, 0, 0));
            }
            VLog.d(TAG, "CAR Disconnected, device name " + bluetoothDevice.getName() + ", " + (this.DEBUG ? bluetoothDevice.getAddress() : "") + ", " + typeToString(bluetoothDevice.getType(), "BluetoothDevice"));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String typeToString(int state, String type) {
        if ("BluetoothDevice".equals(type)) {
            switch (state) {
                case 0:
                    return "BluetoothDevice.DEVICE_TYPE_UNKNOWN";
                case 1:
                    return "BluetoothDevice.DEVICE_TYPE_CLASSIC";
                case 2:
                    return "BluetoothDevice.DEVICE_TYPE_LE";
                case 3:
                    return "BluetoothDevice.DEVICE_TYPE_DUAL";
                default:
                    return "BluetoothDevice.UNKNOWN[" + state + "]";
            }
        }
        if ("BluetoothAdapter".equals(type)) {
            switch (state) {
                case 0:
                    return "BluetoothAdapter.STATE_DISCONNECTED";
                case 1:
                    return "BluetoothAdapter.STATE_CONNECTING";
                case 2:
                    return "BluetoothAdapter.STATE_CONNECTED";
                case 3:
                    return "BluetoothAdapter.STATE_DISCONNECTING";
                case 4:
                case 5:
                case 6:
                case 7:
                case 8:
                case 9:
                default:
                    return "BluetoothAdapter.UNKNOWN[" + state + "]";
                case 10:
                    return "BluetoothAdapter.STATE_OFF";
                case 11:
                    return "BluetoothAdapter.STATE_TURNING_ON";
                case 12:
                    return "BluetoothAdapter.STATE_ON";
                case 13:
                    return "BluetoothAdapter.STATE_TURNING_OFF";
            }
        }
        return "ERROR";
    }

    class VivoLocationForGarageHandler extends Handler {
        public VivoLocationForGarageHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            VLog.d(VivoLocationForGarage.TAG, "message " + getMessageName(msg) + " received");
            switch (msg.what) {
                case 101:
                    if (msg.arg1 == 0) {
                        if (VivoLocationForGarage.this.mVivoGarageUtil.startNewScan == 2) {
                            VivoLocationForGarage.this.mVivoGarageUtil.startNewScan = -1;
                        }
                        if (VivoLocationForGarage.this.mVivoGarageUtil.mAiStatus > -1 && VivoLocationForGarage.this.mVivoGarageUtil.mAiStatus != 2 && !VivoLocationForGarage.this.mHandler.hasMessages(504)) {
                            VivoLocationForGarage.this.mHandler.sendMessageDelayed(Message.obtain(VivoLocationForGarage.this.mHandler, 504, 4, 0), 10000L);
                        }
                    }
                    if (msg.arg1 == 1 && VivoLocationForGarage.this.mVivoGarageUtil.mAiStatus == 0) {
                        if (VivoLocationForGarage.this.mHandler.hasMessages(504)) {
                            VivoLocationForGarage.this.mHandler.removeMessages(504);
                        }
                        VivoLocationForGarage.this.requestAiDetect();
                        break;
                    }
                    break;
                case 201:
                case VivoAudioServiceImpl.MSG.MSG_ON_VAPC_STARTBTSCO_EVENT /* 301 */:
                case 401:
                    break;
                case 501:
                    VivoLocationForGarage.this.getBoundDevices();
                    VivoLocationForGarage.this.mVivoGarageUtil.mIsMapRequested = true;
                    VivoLocationForGarage.this.mVivoGarageUtil.mMapRequestedTime = System.currentTimeMillis();
                    if (VivoLocationForGarage.this.mLocationManager != null) {
                        VivoLocationForGarage.this.mLocationManager.registerGnssStatusCallback(VivoLocationForGarage.this.mGNSSCallback, VivoLocationForGarage.this.mHandler);
                    }
                    if (VivoLocationForGarage.this.mSensorManager != null) {
                        if (!VivoLocationForGarage.this.mHandler.hasMessages(503)) {
                            VivoLocationForGarage.this.mSensorManager.registerListener(VivoLocationForGarage.this.mSensorEventListener, VivoLocationForGarage.this.mStepDetector, 3, VivoLocationForGarage.this.mHandler);
                            return;
                        } else {
                            VivoLocationForGarage.this.mHandler.removeMessages(503);
                            return;
                        }
                    }
                    return;
                case 502:
                    VivoLocationForGarage.this.mVivoGarageUtil.mIsMapRequested = false;
                    if (VivoLocationForGarage.this.mLocationManager != null) {
                        VivoLocationForGarage.this.mLocationManager.unregisterGnssStatusCallback(VivoLocationForGarage.this.mGNSSCallback);
                    }
                    if (VivoLocationForGarage.this.mVivoGarageUtil.mAiStatus == 2) {
                        VivoLocationForGarage.this.mVivoGarageUtil.mAiStatus = -1;
                    }
                    if (VivoLocationForGarage.this.mVivoGarageUtil.mInGarage == -1) {
                        VivoLocationForGarage.this.mHandler.sendEmptyMessageDelayed(503, 180000L);
                    } else {
                        VivoLocationForGarage.this.mHandler.sendEmptyMessage(503);
                    }
                    if (VivoLocationForGarage.this.mVivoGarageUtil.mInGarage == 1) {
                        VivoLocationForGarage.this.mVivoGarageUtil = VivoLocationForGarage.this.new VivoGarageUtil();
                        synchronized (VivoLocationForGarage.this.mLock) {
                            VivoLocationForGarage.this.mVCodeParams.put("navi_err", "noOut");
                        }
                        VLog.e(VivoLocationForGarage.TAG, "reset the util because of with back but without out");
                        return;
                    }
                    return;
                case 503:
                    if (VivoLocationForGarage.this.mVivoGarageUtil.mInGarage != -1 || VivoLocationForGarage.this.mVivoGarageUtil.mAiStatus > 0) {
                        synchronized (VivoLocationForGarage.this.mLock) {
                            VivoLocationForGarage.this.mVCodeParams.put("map_id", VivoLocationForGarage.this.mCuid + "_" + VivoLocationForGarage.this.mAdiu);
                            VLog.d(VivoLocationForGarage.TAG, "VCODE: " + VivoLocationForGarage.this.mVCodeParams);
                            EventTransfer.getInstance().singleEvent("F500", "F500|10034", System.currentTimeMillis(), 0L, VivoLocationForGarage.this.mVCodeParams);
                            VivoLocationForGarage.this.mVCodeParams.clear();
                        }
                    }
                    VivoLocationForGarage.this.mVivoGarageUtil.mGNSSIsLow = -1;
                    if (VivoLocationForGarage.this.mSensorManager != null) {
                        VivoLocationForGarage.this.mSensorManager.unregisterListener(VivoLocationForGarage.this.mSensorEventListener);
                        return;
                    }
                    return;
                case 504:
                    VLog.d(VivoLocationForGarage.TAG, "unregister AbilityManager because of " + msg.arg1 + ", " + VivoLocationForGarage.this.mVivoGarageUtil.mAiStatus);
                    if (VivoLocationForGarage.this.mVivoGarageUtil.mAiStatus != 2) {
                        VivoLocationForGarage.this.mVivoGarageUtil.mAiStatus = -1;
                        synchronized (VivoLocationForGarage.this.mLock) {
                            VivoLocationForGarage.this.mVCodeParams.put("ai_error", String.valueOf(msg.arg1));
                        }
                        return;
                    }
                    return;
                case 505:
                    VivoLocationForGarage.this.reportLocation(msg.arg1 == 1);
                    return;
                case 506:
                    if (VivoLocationForGarage.this.mLocationManager != null) {
                        VivoLocationForGarage.this.mLocationManager.removeUpdates(VivoLocationForGarage.this.mLocationListener);
                        VLog.d(VivoLocationForGarage.TAG, "remove the network location");
                        return;
                    }
                    return;
                case VivoColorModeController.VIVO_COLOR_MODE_AOD /* 508 */:
                    if (VivoLocationForGarage.this.mVivoGarageUtil.mGarageReportStartedTime > 0 && VivoLocationForGarage.this.mVivoGarageUtil.mGarageReportStartedTime < Long.MAX_VALUE) {
                        VLog.d(VivoLocationForGarage.TAG, "notify on timeout-garage");
                        VivoLocationForGarage.this.mVivoGarageUtil.mGarageReportStartedTime = Long.MAX_VALUE;
                        Intent mIntent = new Intent("vivo.intent.action.location.GarageDetect");
                        mIntent.putExtra("time", System.currentTimeMillis());
                        mIntent.putExtra(MTKMFRCController.CALLBACK_TAG_STATUS, "timeout");
                        VivoLocationForGarage.this.mContext.sendBroadcastAsUser(new Intent("vivo.intent.action.location.GarageDetect"), UserHandle.ALL, "com.vivo.permission.location.GARAGE_RESULT_ACCESS");
                        Iterator it = VivoLocationForGarage.this.mOnGarageStatusChangeds.iterator();
                        while (it.hasNext()) {
                            OnGarageStatusChanged mOnGarageStatusChanged = (OnGarageStatusChanged) it.next();
                            mOnGarageStatusChanged.outGarageTimeout();
                        }
                        return;
                    }
                    return;
                case VivoColorModeController.VIVO_COLOR_MODE_FINGERPRINT /* 509 */:
                    if (VivoLocationForGarage.this.mVivoGarageUtil.mInGarage == 2 || VivoLocationForGarage.this.mVivoGarageUtil.mInGarage == 1) {
                        synchronized (VivoLocationForGarage.this.mLock) {
                            VivoLocationForGarage.this.mVCodeParams.put("map_id", VivoLocationForGarage.this.mCuid + "_" + VivoLocationForGarage.this.mAdiu);
                            VLog.d(VivoLocationForGarage.TAG, "VCODE: " + VivoLocationForGarage.this.mVCodeParams);
                            EventTransfer.getInstance().singleEvent("F500", "F500|10034", System.currentTimeMillis(), 0L, VivoLocationForGarage.this.mVCodeParams);
                            VivoLocationForGarage.this.mVCodeParams.clear();
                        }
                        VLog.d(VivoLocationForGarage.TAG, "out is timeout " + VivoLocationForGarage.this.mVivoGarageUtil.mInGarage);
                        VivoGarageUtil temp = VivoLocationForGarage.this.new VivoGarageUtil();
                        temp.mInGarage = -1;
                        temp.mIsMapRequested = VivoLocationForGarage.this.mVivoGarageUtil.mIsMapRequested;
                        temp.mGNSSIsLow = VivoLocationForGarage.this.mVivoGarageUtil.mGNSSIsLow;
                        temp.mGNSSIsLowTime = VivoLocationForGarage.this.mVivoGarageUtil.mGNSSIsLowTime;
                        temp.mMapRequestedTime = VivoLocationForGarage.this.mVivoGarageUtil.mMapRequestedTime;
                        temp.mLastGNSSLocationTime = VivoLocationForGarage.this.mVivoGarageUtil.mLastGNSSLocationTime;
                        temp.mLastGNSSLocation = VivoLocationForGarage.this.mVivoGarageUtil.mLastGNSSLocation;
                        temp.mCn0AvgEnough = VivoLocationForGarage.this.mVivoGarageUtil.mCn0AvgEnough;
                        temp.mIsLowCn0 = VivoLocationForGarage.this.mVivoGarageUtil.mIsLowCn0;
                        temp.mCn0AvgCount = VivoLocationForGarage.this.mVivoGarageUtil.mCn0AvgCount;
                        temp.mIsNotLowCn0StopTime = VivoLocationForGarage.this.mVivoGarageUtil.mIsNotLowCn0StopTime;
                        temp.mCn0Avg = VivoLocationForGarage.this.mVivoGarageUtil.mCn0Avg;
                        temp.mBluetoothConnected = VivoLocationForGarage.this.mVivoGarageUtil.mBluetoothConnected;
                        temp.mBluetoothConnectedTime = VivoLocationForGarage.this.mVivoGarageUtil.mBluetoothConnectedTime;
                        temp.mBluetoothType = VivoLocationForGarage.this.mVivoGarageUtil.mBluetoothType;
                        temp.mBluetoothMac = VivoLocationForGarage.this.mVivoGarageUtil.mBluetoothMac;
                        temp.mAiStatus = VivoLocationForGarage.this.mVivoGarageUtil.mAiStatus;
                        temp.mAiStartTime = VivoLocationForGarage.this.mVivoGarageUtil.mAiStartTime;
                        temp.mAiSuccessTime = VivoLocationForGarage.this.mVivoGarageUtil.mAiSuccessTime;
                        VivoLocationForGarage.this.mVivoGarageUtil = temp;
                        return;
                    }
                    return;
                default:
                    return;
            }
            VivoLocationForGarage.this.doCheck();
            if (VivoLocationForGarage.this.mVivoGarageUtil.mInGarage == 0 && VivoLocationForGarage.this.mHandler.hasMessages(503)) {
                VLog.d(VivoLocationForGarage.TAG, "in garage check completed, unregister the sensor");
                VivoLocationForGarage.this.mHandler.removeMessages(503);
                VivoLocationForGarage.this.mHandler.sendEmptyMessage(503);
            }
        }

        @Override // android.os.Handler
        public String getMessageName(Message message) {
            switch (message.what) {
                case 101:
                    return "MSG_GNSS_REQUIRED";
                case 201:
                    return "MSG_WIFI_REQUIRED";
                case VivoAudioServiceImpl.MSG.MSG_ON_VAPC_STARTBTSCO_EVENT /* 301 */:
                    return "MSG_BLUETOOTH_REQUIRED";
                case 401:
                    return "MSG_SENSOR_REQUIRED";
                case 501:
                    return "MSG_SET_REQUEST_ON";
                case 502:
                    return "MSG_SET_REQUEST_OFF";
                case 503:
                    return "MSG_SET_REQUEST_OFF_SENSOR";
                case 504:
                    return "MSG_AI_UNREGISTER";
                case 505:
                    return "MSG_REPEAT_LOCATION_REPORT";
                case 506:
                    return "MSG_REMOVE_NETWORK_LOCATION_REQUEST";
                case 507:
                    return "MSG_BOOT_COMPLETED";
                case VivoColorModeController.VIVO_COLOR_MODE_AOD /* 508 */:
                    return "MSG_GARAGE_TIMEOUT";
                case VivoColorModeController.VIVO_COLOR_MODE_FINGERPRINT /* 509 */:
                    return "MSG_GARAGE_OUT_RESET";
                default:
                    return super.getMessageName(message);
            }
        }
    }

    class VivoGarageUtil {
        private static final int BACK_GARAGE = 1;
        private static final int DEFAULT_GARAGE = -1;
        private static final int IN_GARAGE = 0;
        private static final int OUT_GARAGE = 2;
        private int mInGarage = -1;
        private long mInGarageTime = 0;
        private long mGarageReportStartedTime = 0;
        private boolean mIsMapRequested = false;
        private int mGNSSIsLow = -1;
        private long mGNSSIsLowTime = 0;
        private long mMapRequestedTime = 0;
        private long mLastGNSSLocationTime = 0;
        private long mNewNetLocationTime = 0;
        private Location mLastGNSSLocation = null;
        private Location mNewNetLocation = null;
        private boolean mCn0AvgEnough = false;
        private boolean mIsLowCn0 = false;
        private int mCn0AvgCount = 0;
        private long mIsNotLowCn0StopTime = 0;
        private double[] mCn0Avg = new double[10];
        private int newScanCount = 0;
        private int scanCountForNew = 0;
        private int scanCountForOld = 0;
        private int startNewScan = -1;
        private int wifiScanIsSame = -1;
        private boolean startOldScan = false;
        private boolean wifiOldScanStart = false;
        private boolean wifiNewScanStart = false;
        private boolean wifiSavedEnough = false;
        private ArrayList<ArrayList<String>> mOldScanResults = new ArrayList<>();
        private boolean mBluetoothConnected = false;
        private long mBluetoothConnectedTime = 0;
        private int mBluetoothType = Integer.MIN_VALUE;
        private String mBluetoothMac = "";
        private boolean mStepDetected = false;
        private long mStepDetectedTime = 0;
        private ArrayList<Long> mStepDetectArrayList = new ArrayList<>();
        private int mAiStatus = -1;
        private long mAiStartTime = 0;
        private long mAiSuccessTime = 0;

        VivoGarageUtil() {
        }

        public String toString() {
            return "VivoGarageUtil{mInGarage=" + this.mInGarage + ", mInGarageTime=" + this.mInGarageTime + ", mIsMapRequested=" + this.mIsMapRequested + ", mGNSSIsLow=" + this.mGNSSIsLow + ", mMapRequestedTime=" + this.mMapRequestedTime + ", mLastGNSSLocationTime=" + this.mLastGNSSLocationTime + ", mNewNetLocationTime=" + this.mNewNetLocationTime + ", mLastGNSSLocation=" + this.mLastGNSSLocation + ", mNewNetLocation=" + this.mNewNetLocation + ", mCn0AvgEnough=" + this.mCn0AvgEnough + ", mIsLowCn0=" + this.mIsLowCn0 + ", mCn0AvgCount=" + this.mCn0AvgCount + ", mIsNotLowCn0StopTime=" + this.mIsNotLowCn0StopTime + ", mCn0Avg=" + Arrays.toString(this.mCn0Avg) + ", newScanCount=" + this.newScanCount + ", scanCountForNew=" + this.scanCountForNew + ", scanCountForOld=" + this.scanCountForOld + ", startNewScan=" + this.startNewScan + ", wifiScanIsSame=" + this.wifiScanIsSame + ", startOldScan=" + this.startOldScan + ", wifiOldScanStart=" + this.wifiOldScanStart + ", wifiNewScanStart=" + this.wifiNewScanStart + ", wifiSavedEnough=" + this.wifiSavedEnough + ", mOldScanResults=" + this.mOldScanResults + ", mBluetoothConnected=" + this.mBluetoothConnected + ", mBluetoothConnectedTime=" + this.mBluetoothConnectedTime + ", mBluetoothType=" + this.mBluetoothType + ", mBluetoothMac='" + this.mBluetoothMac + "', mStepDetected=" + this.mStepDetected + ", mStepDetectedTime=" + this.mStepDetectedTime + ", mStepDetectArrayList=" + this.mStepDetectArrayList + ", mAiStatus=" + this.mAiStatus + ", mAiStartTime=" + this.mAiStartTime + ", mAiSuccessTime=" + this.mAiSuccessTime + '}';
        }
    }
}
