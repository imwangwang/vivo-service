package com.android.server.location.vcode;

import android.app.ActivityManager;
import android.app.ActivityManagerNative;
import android.app.IVivoProcessObserver;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.telephony.CellInfo;
import android.telephony.PhoneStateListener;
import android.telephony.TelephonyManager;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.vivo.common.utils.VLog;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;

/* loaded from: classes.dex */
public class SystemInfoHelper {
    private static final String TAG = "VivoLocationVCodeSystemInfoHelper";
    private ConnectivityManager mConnectivityManager;
    public static boolean D = VivoLocationVCodeManager.D;
    private static volatile SystemInfoHelper sInstance = null;
    private Context mContext = null;
    private Handler mHandler = null;
    private ArrayList<WifiListener> mWifiListener = new ArrayList<>();
    private ArrayList<CellListener> mCellListener = new ArrayList<>();
    private ArrayList<ForeGroundListener> mForeGroundListener = new ArrayList<>();
    private ArrayList<StepListener> mStepListener = new ArrayList<>();
    private ArrayList<OrientationListener> mOrientationListener = new ArrayList<>();
    private ArrayList<MagneticListener> mMagneticListener = new ArrayList<>();
    private ArrayList<AccelerometerListener> mAccelerometerListener = new ArrayList<>();
    private ArrayList<GyroscopeListener> mGyroscopeListener = new ArrayList<>();
    private ArrayList<BatteryListener> mBatteryListener = new ArrayList<>();
    private ArrayList<ScreenListener> mScreenListener = new ArrayList<>();
    private WifiManager mWifiManager = null;
    private BroadcastReceiver mWifiScanReceiver = null;
    private boolean mListenWifiChanged = false;
    private List<ScanResult> mLastScanResults = null;
    private String mLastScanPackage = "";
    private long mLastStartScanTime = 0;
    private long mLastScanSpendTime = 0;
    private TelephonyManager mTelephonyManager = null;
    private PhoneStateListener mPhoneStateListener = null;
    private boolean mListenCellChanged = false;
    private int mLastRecordCellCount = 0;
    private boolean mListenForeground = false;
    private int mCurrentRegisterFlag = 0;
    private SensorManager mSensorManager = null;
    private Sensor mStepCounterSensor = null;
    private boolean mIsStepValid = false;
    private int mCurrentStepCounts = 0;
    private Sensor mOrientationSensor = null;
    private long mLastOrientationReportTime = 0;
    private boolean mIsOrientationValid = false;
    private Sensor mMagneticSensor = null;
    private long mLastMagneticReportTime = 0;
    private boolean mIsMagneticValid = false;
    private Sensor mAccelerometerSensor = null;
    private long mLastAccelerometerReportTime = 0;
    private boolean mIsAccelerometerValid = false;
    private Sensor mGyroscopeSensor = null;
    private long mLastGyroscopeReportTime = 0;
    private boolean mIsGyroscopeValid = false;
    private boolean mListenBatteryChanged = false;
    private long mVerUpdateTime = 0;
    private HashMap<String, String> mPackageVerMaps = new HashMap<>();
    private IVivoProcessObserver mVivoProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.android.server.location.vcode.SystemInfoHelper.6
        public void onForegroundActivitiesChanged(final int pid, final int uid, final boolean foregroundActivities, final String packageName, final String processName, final ComponentName cpn) {
            SystemInfoHelper.this.mHandler.post(new Runnable() { // from class: com.android.server.location.vcode.SystemInfoHelper.6.1
                @Override // java.lang.Runnable
                public void run() {
                    Iterator it = SystemInfoHelper.this.mForeGroundListener.iterator();
                    while (it.hasNext()) {
                        ForeGroundListener listener = (ForeGroundListener) it.next();
                        listener.onForegroundActivitiesChanged(pid, uid, foregroundActivities, packageName, processName, cpn);
                    }
                }
            });
        }

        public void onForegroundServicesChanged(final int pid, final int uid, final int serviceTypes, final String packageName, final String processName) {
            SystemInfoHelper.this.mHandler.post(new Runnable() { // from class: com.android.server.location.vcode.SystemInfoHelper.6.2
                @Override // java.lang.Runnable
                public void run() {
                    Iterator it = SystemInfoHelper.this.mForeGroundListener.iterator();
                    while (it.hasNext()) {
                        ForeGroundListener listener = (ForeGroundListener) it.next();
                        listener.onForegroundServicesChanged(pid, uid, serviceTypes, packageName, processName);
                    }
                }
            });
        }

        public void onProcessDied(final int pid, final int uid, final String packageName, final String processName) {
            if (SystemInfoHelper.D) {
                VLog.d(SystemInfoHelper.TAG, "onProcessDied: pid=" + pid + ", uid=" + uid + ", packageName = " + packageName + ", processName = " + processName);
            }
            SystemInfoHelper.this.mHandler.post(new Runnable() { // from class: com.android.server.location.vcode.SystemInfoHelper.6.3
                @Override // java.lang.Runnable
                public void run() {
                    Iterator it = SystemInfoHelper.this.mForeGroundListener.iterator();
                    while (it.hasNext()) {
                        ForeGroundListener listener = (ForeGroundListener) it.next();
                        listener.onProcessDied(pid, uid, packageName, processName);
                    }
                }
            });
        }

        public void onProcessCreated(final int pid, final int uid, final String packageName, final String processName) {
            SystemInfoHelper.this.mHandler.post(new Runnable() { // from class: com.android.server.location.vcode.SystemInfoHelper.6.4
                @Override // java.lang.Runnable
                public void run() {
                    Iterator it = SystemInfoHelper.this.mForeGroundListener.iterator();
                    while (it.hasNext()) {
                        ForeGroundListener listener = (ForeGroundListener) it.next();
                        listener.onProcessCreated(pid, uid, packageName, processName);
                    }
                }
            });
        }
    };
    private SensorEventListener mStepSensorEventListener = new SensorEventListener() { // from class: com.android.server.location.vcode.SystemInfoHelper.7
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent sensorEvent) {
            if (19 == sensorEvent.sensor.getType()) {
                SystemInfoHelper.this.mCurrentStepCounts = (int) sensorEvent.values[0];
                if (SystemInfoHelper.D) {
                    VLog.d(SystemInfoHelper.TAG, "steps changed: " + SystemInfoHelper.this.mCurrentStepCounts);
                }
                Iterator it = SystemInfoHelper.this.mStepListener.iterator();
                while (it.hasNext()) {
                    StepListener listener = (StepListener) it.next();
                    listener.onStepChanged(SystemInfoHelper.this.mCurrentStepCounts);
                }
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int i) {
        }
    };
    private SensorEventListener mOrientationSensorEventListener = new SensorEventListener() { // from class: com.android.server.location.vcode.SystemInfoHelper.8
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            if (Math.abs(System.currentTimeMillis() - SystemInfoHelper.this.mLastOrientationReportTime) > 1000) {
                SystemInfoHelper.this.mLastOrientationReportTime = System.currentTimeMillis();
                VLog.d(SystemInfoHelper.TAG, "Orientation: " + event.values[0] + " " + event.values[1] + " " + event.values[2]);
                Iterator it = SystemInfoHelper.this.mOrientationListener.iterator();
                while (it.hasNext()) {
                    OrientationListener listener = (OrientationListener) it.next();
                    listener.onOrientationChanged(event.values[0], event.values[1], event.values[2]);
                }
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int i) {
        }
    };
    private SensorEventListener mMagneticSensorEventListener = new SensorEventListener() { // from class: com.android.server.location.vcode.SystemInfoHelper.9
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            if (Math.abs(System.currentTimeMillis() - SystemInfoHelper.this.mLastMagneticReportTime) > 1000) {
                SystemInfoHelper.this.mLastMagneticReportTime = System.currentTimeMillis();
                VLog.d(SystemInfoHelper.TAG, "Magnetic: " + event.values[0] + " " + event.values[1] + " " + event.values[2]);
                Iterator it = SystemInfoHelper.this.mMagneticListener.iterator();
                while (it.hasNext()) {
                    MagneticListener listener = (MagneticListener) it.next();
                    listener.onMagneticChanged(event.values[0], event.values[1], event.values[2]);
                }
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int i) {
        }
    };
    private SensorEventListener mAccelerometerSensorEventListener = new SensorEventListener() { // from class: com.android.server.location.vcode.SystemInfoHelper.10
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            if (Math.abs(System.currentTimeMillis() - SystemInfoHelper.this.mLastAccelerometerReportTime) > 1000) {
                SystemInfoHelper.this.mLastAccelerometerReportTime = System.currentTimeMillis();
                VLog.d(SystemInfoHelper.TAG, "Accelerometer: " + event.values[0] + " " + event.values[1] + " " + event.values[2]);
                Iterator it = SystemInfoHelper.this.mAccelerometerListener.iterator();
                while (it.hasNext()) {
                    AccelerometerListener listener = (AccelerometerListener) it.next();
                    listener.onAccelerometerChanged(event.values[0], event.values[1], event.values[2]);
                }
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int i) {
        }
    };
    private SensorEventListener mGyroscopeSensorEventListener = new SensorEventListener() { // from class: com.android.server.location.vcode.SystemInfoHelper.11
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            if (Math.abs(System.currentTimeMillis() - SystemInfoHelper.this.mLastGyroscopeReportTime) > 1000) {
                SystemInfoHelper.this.mLastGyroscopeReportTime = System.currentTimeMillis();
                VLog.d(SystemInfoHelper.TAG, "Gyroscope: " + event.values[0] + " " + event.values[1] + " " + event.values[2]);
                Iterator it = SystemInfoHelper.this.mGyroscopeListener.iterator();
                while (it.hasNext()) {
                    GyroscopeListener listener = (GyroscopeListener) it.next();
                    listener.onGyroscopeChanged(event.values[0], event.values[1], event.values[2]);
                }
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int i) {
        }
    };
    private BroadcastReceiver mBatteryBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.location.vcode.SystemInfoHelper.12
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action.equals("android.intent.action.BATTERY_CHANGED")) {
                int batteryStatus = intent.getIntExtra(MTKMFRCController.CALLBACK_TAG_STATUS, 0);
                int batteryPlugged = intent.getIntExtra("plugged", 0);
                int batteryLevel = intent.getIntExtra("level", 0);
                int batteryScale = intent.getIntExtra("scale", 0);
                int batteryTemperature = intent.getIntExtra("temperature", 0);
                VLog.d(SystemInfoHelper.TAG, "received baterry changed. batteryStatus:" + batteryStatus + " batteryPlugged:" + batteryPlugged + " batteryLevel:" + batteryLevel + " batteryScale:" + batteryScale);
                Iterator it = SystemInfoHelper.this.mBatteryListener.iterator();
                while (it.hasNext()) {
                    BatteryListener listener = (BatteryListener) it.next();
                    listener.onBatteryStatusChanged(batteryLevel, batteryScale, batteryStatus, batteryPlugged, batteryTemperature);
                }
                Bundle bundle = intent.getExtras();
                if (bundle != null) {
                    for (String key : bundle.keySet()) {
                        VLog.d(SystemInfoHelper.TAG, "battery intent bundle, key=" + key + " value=" + String.valueOf(bundle.get(key)));
                    }
                }
            }
        }
    };
    private boolean mListenScreenChanged = false;
    private BroadcastReceiver mScreenBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.location.vcode.SystemInfoHelper.13
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action.equals("android.intent.action.SCREEN_ON")) {
                VLog.d(SystemInfoHelper.TAG, "received screen on.");
                Iterator it = SystemInfoHelper.this.mScreenListener.iterator();
                while (it.hasNext()) {
                    ScreenListener listener = (ScreenListener) it.next();
                    listener.onScreenActiveChanged(true);
                }
                return;
            }
            if (action.equals("android.intent.action.SCREEN_OFF")) {
                VLog.d(SystemInfoHelper.TAG, "received screen off.");
                Iterator it2 = SystemInfoHelper.this.mScreenListener.iterator();
                while (it2.hasNext()) {
                    ScreenListener listener2 = (ScreenListener) it2.next();
                    listener2.onScreenActiveChanged(false);
                }
            }
        }
    };

    public interface AccelerometerListener {
        void onAccelerometerChanged(float f, float f2, float f3);
    }

    public interface BatteryListener {
        public static final int STATUS_CHARGING = 2;
        public static final int STATUS_DISCHARGING = 3;
        public static final int STATUS_FULL = 5;
        public static final int STATUS_NOT_CHARGING = 4;
        public static final int STATUS_UNKOWN = 1;

        void onBatteryStatusChanged(int i, int i2, int i3, int i4, int i5);
    }

    public interface CellListener {
        void onCellInfoUpdated(List<CellInfo> list);
    }

    public interface ForeGroundListener {
        public static final int TYPE_ACTIVITY = 1;
        public static final int TYPE_CREATED = 8;
        public static final int TYPE_DIE = 4;
        public static final int TYPE_SERVICE = 2;

        int getFlag();

        void onForegroundActivitiesChanged(int i, int i2, boolean z, String str, String str2, ComponentName componentName);

        void onForegroundServicesChanged(int i, int i2, int i3, String str, String str2);

        void onProcessCreated(int i, int i2, String str, String str2);

        void onProcessDied(int i, int i2, String str, String str2);
    }

    public interface GyroscopeListener {
        void onGyroscopeChanged(float f, float f2, float f3);
    }

    public interface MagneticListener {
        void onMagneticChanged(float f, float f2, float f3);
    }

    public interface OrientationListener {
        void onOrientationChanged(float f, float f2, float f3);
    }

    public interface ScreenListener {
        void onScreenActiveChanged(boolean z);
    }

    public interface StepListener {
        void onStepChanged(int i);
    }

    public interface WifiListener {
        void onScanResultUpdated(List<ScanResult> list);
    }

    public static SystemInfoHelper getInstance() {
        if (sInstance == null) {
            synchronized (SystemInfoHelper.class) {
                if (sInstance == null) {
                    sInstance = new SystemInfoHelper();
                }
            }
        }
        return sInstance;
    }

    private SystemInfoHelper() {
    }

    public boolean getLocationEnable() {
        return (this.mContext == null || Settings.Secure.getInt(this.mContext.getContentResolver(), "location_mode", 3) == 0) ? false : true;
    }

    public String getPackageName() {
        return this.mContext == null ? "" : this.mContext.getPackageManager().getPackagesForUid(Binder.getCallingUid())[0];
    }

    public synchronized String getPackageVersion(String packageName) {
        if (this.mContext == null) {
            return "";
        }
        if (Math.abs(System.currentTimeMillis() - this.mVerUpdateTime) > 86400000) {
            this.mPackageVerMaps.clear();
            this.mVerUpdateTime = System.currentTimeMillis();
        }
        if (this.mPackageVerMaps.get(packageName) != null) {
            return this.mPackageVerMaps.get(packageName);
        }
        String ver = "";
        try {
            ver = this.mContext.getPackageManager().getPackageInfo(packageName, 0).versionName;
            this.mPackageVerMaps.put(packageName, ver);
        } catch (Exception e) {
            VLog.e(TAG, "get app ver fail: " + e.toString());
        }
        return ver;
    }

    public boolean isAppForeground(int uid) {
        return this.mContext == null || ((ActivityManager) this.mContext.getSystemService(ActivityManager.class)).getUidImportance(uid) <= 125;
    }

    public long getLastScanSpendTime() {
        return this.mLastScanSpendTime;
    }

    public void startScan(String packageName) {
        if (D) {
            VLog.d(TAG, "startScan");
        }
        this.mLastScanPackage = packageName;
        this.mLastStartScanTime = System.currentTimeMillis();
        addListener(new WifiListener() { // from class: com.android.server.location.vcode.SystemInfoHelper.1
            @Override // com.android.server.location.vcode.SystemInfoHelper.WifiListener
            public void onScanResultUpdated(List<ScanResult> results) {
                if (SystemInfoHelper.D) {
                    VLog.d(SystemInfoHelper.TAG, "onScanResultUpdated, size:" + results.size());
                }
                SystemInfoHelper.this.mLastScanSpendTime = Math.abs(System.currentTimeMillis() - SystemInfoHelper.this.mLastStartScanTime);
                SystemInfoHelper.this.removeListener(this);
            }
        });
    }

    public int getCurrentWifiCnt() {
        if (this.mContext == null) {
            return -1;
        }
        return this.mWifiManager.getScanResults().size();
    }

    public boolean getNetworkAvailable() {
        Network network;
        NetworkCapabilities networkCapabilities;
        if (this.mConnectivityManager == null || (network = this.mConnectivityManager.getActiveNetwork()) == null || (networkCapabilities = this.mConnectivityManager.getNetworkCapabilities(network)) == null) {
            return false;
        }
        boolean validated = networkCapabilities.hasCapability(16);
        boolean partial = networkCapabilities.hasCapability(24);
        boolean isNetworkAvailable = validated || partial;
        VLog.d(TAG, "isNetworkAvailable: " + isNetworkAvailable + ", validated: " + validated + ", partial: " + partial);
        return isNetworkAvailable;
    }

    public void addListener(final Object listener) {
        if (this.mHandler == null) {
            return;
        }
        this.mHandler.post(new Runnable() { // from class: com.android.server.location.vcode.SystemInfoHelper.2
            @Override // java.lang.Runnable
            public void run() {
                if (listener instanceof WifiListener) {
                    if (SystemInfoHelper.this.mWifiListener.size() == 0) {
                        SystemInfoHelper.this.listenWifi();
                    }
                    SystemInfoHelper.this.mWifiListener.add((WifiListener) listener);
                    return;
                }
                if (listener instanceof CellListener) {
                    if (SystemInfoHelper.this.mCellListener.size() == 0) {
                        SystemInfoHelper.this.listenCell();
                    }
                    SystemInfoHelper.this.mCellListener.add((CellListener) listener);
                    return;
                }
                if (listener instanceof ForeGroundListener) {
                    SystemInfoHelper.this.mForeGroundListener.add((ForeGroundListener) listener);
                    SystemInfoHelper.this.listenForeground();
                    return;
                }
                if (listener instanceof StepListener) {
                    if (SystemInfoHelper.this.mStepListener.size() == 0) {
                        SystemInfoHelper.this.listenStep();
                    }
                    SystemInfoHelper.this.mStepListener.add((StepListener) listener);
                    return;
                }
                if (listener instanceof OrientationListener) {
                    if (SystemInfoHelper.this.mOrientationListener.size() == 0) {
                        SystemInfoHelper.this.listenOritation();
                    }
                    SystemInfoHelper.this.mOrientationListener.add((OrientationListener) listener);
                    return;
                }
                if (listener instanceof MagneticListener) {
                    if (SystemInfoHelper.this.mMagneticListener.size() == 0) {
                        SystemInfoHelper.this.listenMagnetic();
                    }
                    SystemInfoHelper.this.mMagneticListener.add((MagneticListener) listener);
                    return;
                }
                if (listener instanceof AccelerometerListener) {
                    if (SystemInfoHelper.this.mAccelerometerListener.size() == 0) {
                        SystemInfoHelper.this.listenAccelerometer();
                    }
                    SystemInfoHelper.this.mAccelerometerListener.add((AccelerometerListener) listener);
                    return;
                }
                if (listener instanceof GyroscopeListener) {
                    if (SystemInfoHelper.this.mGyroscopeListener.size() == 0) {
                        SystemInfoHelper.this.listenGyroscope();
                    }
                    SystemInfoHelper.this.mGyroscopeListener.add((GyroscopeListener) listener);
                } else if (listener instanceof BatteryListener) {
                    if (SystemInfoHelper.this.mBatteryListener.size() == 0) {
                        SystemInfoHelper.this.listenBattery();
                    }
                    SystemInfoHelper.this.mBatteryListener.add((BatteryListener) listener);
                } else if (listener instanceof ScreenListener) {
                    if (SystemInfoHelper.this.mScreenListener.size() == 0) {
                        SystemInfoHelper.this.listenScreen();
                    }
                    SystemInfoHelper.this.mScreenListener.add((ScreenListener) listener);
                }
            }
        });
    }

    public void removeListener(final Object listener) {
        if (this.mHandler == null) {
            return;
        }
        this.mHandler.post(new Runnable() { // from class: com.android.server.location.vcode.SystemInfoHelper.3
            @Override // java.lang.Runnable
            public void run() {
                if (listener instanceof WifiListener) {
                    SystemInfoHelper.this.mWifiListener.remove((WifiListener) listener);
                    if (SystemInfoHelper.this.mWifiListener.size() == 0) {
                        SystemInfoHelper.this.unlistenWifi();
                        return;
                    }
                    return;
                }
                if (listener instanceof CellListener) {
                    SystemInfoHelper.this.mCellListener.remove((CellListener) listener);
                    if (SystemInfoHelper.this.mCellListener.size() == 0) {
                        SystemInfoHelper.this.unlistenCell();
                        return;
                    }
                    return;
                }
                if (listener instanceof ForeGroundListener) {
                    SystemInfoHelper.this.mForeGroundListener.remove((ForeGroundListener) listener);
                    SystemInfoHelper.this.listenForeground();
                    return;
                }
                if (listener instanceof StepListener) {
                    SystemInfoHelper.this.mStepListener.remove((StepListener) listener);
                    if (SystemInfoHelper.this.mStepListener.size() == 0) {
                        SystemInfoHelper.this.unlistenStep();
                        return;
                    }
                    return;
                }
                if (listener instanceof OrientationListener) {
                    SystemInfoHelper.this.mOrientationListener.remove((OrientationListener) listener);
                    if (SystemInfoHelper.this.mOrientationListener.size() == 0) {
                        SystemInfoHelper.this.unlistenOritation();
                        return;
                    }
                    return;
                }
                if (listener instanceof MagneticListener) {
                    SystemInfoHelper.this.mMagneticListener.remove((MagneticListener) listener);
                    if (SystemInfoHelper.this.mMagneticListener.size() == 0) {
                        SystemInfoHelper.this.unlistenMagnetic();
                        return;
                    }
                    return;
                }
                if (listener instanceof AccelerometerListener) {
                    SystemInfoHelper.this.mAccelerometerListener.remove((AccelerometerListener) listener);
                    if (SystemInfoHelper.this.mAccelerometerListener.size() == 0) {
                        SystemInfoHelper.this.unlistenAccelerometer();
                        return;
                    }
                    return;
                }
                if (listener instanceof GyroscopeListener) {
                    SystemInfoHelper.this.mGyroscopeListener.remove((GyroscopeListener) listener);
                    if (SystemInfoHelper.this.mGyroscopeListener.size() == 0) {
                        SystemInfoHelper.this.unlistenGyroscope();
                        return;
                    }
                    return;
                }
                if (listener instanceof BatteryListener) {
                    SystemInfoHelper.this.mBatteryListener.remove((BatteryListener) listener);
                    if (SystemInfoHelper.this.mBatteryListener.size() == 0) {
                        SystemInfoHelper.this.unlistenBattery();
                        return;
                    }
                    return;
                }
                if (listener instanceof ScreenListener) {
                    SystemInfoHelper.this.mScreenListener.remove((ScreenListener) listener);
                    if (SystemInfoHelper.this.mScreenListener.size() == 0) {
                        SystemInfoHelper.this.unlistenScreen();
                    }
                }
            }
        });
    }

    public void init(Context context, Handler handler) {
        this.mContext = context;
        this.mHandler = handler;
        this.mConnectivityManager = (ConnectivityManager) context.getSystemService("connectivity");
        this.mWifiManager = (WifiManager) this.mContext.getSystemService("wifi");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void listenWifi() {
        if (this.mContext == null) {
            return;
        }
        if (this.mWifiScanReceiver == null) {
            this.mWifiScanReceiver = new BroadcastReceiver() { // from class: com.android.server.location.vcode.SystemInfoHelper.4
                @Override // android.content.BroadcastReceiver
                public void onReceive(Context c, Intent intent) {
                    boolean success = intent.getBooleanExtra("resultsUpdated", false);
                    if (success) {
                        SystemInfoHelper.this.mHandler.post(new Runnable() { // from class: com.android.server.location.vcode.SystemInfoHelper.4.1
                            @Override // java.lang.Runnable
                            public void run() {
                                SystemInfoHelper.this.mLastScanResults = SystemInfoHelper.this.mWifiManager.getScanResults();
                                Iterator it = SystemInfoHelper.this.mWifiListener.iterator();
                                while (it.hasNext()) {
                                    WifiListener listener = (WifiListener) it.next();
                                    listener.onScanResultUpdated(SystemInfoHelper.this.mLastScanResults);
                                }
                            }
                        });
                    }
                }
            };
        }
        if (!this.mListenWifiChanged) {
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction("android.net.wifi.SCAN_RESULTS");
            this.mContext.registerReceiver(this.mWifiScanReceiver, intentFilter, null, this.mHandler, 2);
            this.mListenWifiChanged = true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unlistenWifi() {
        if (this.mListenWifiChanged && this.mContext != null) {
            this.mContext.unregisterReceiver(this.mWifiScanReceiver);
            this.mListenWifiChanged = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void listenCell() {
        if (this.mContext == null) {
            return;
        }
        this.mTelephonyManager = (TelephonyManager) this.mContext.getSystemService("phone");
        if (this.mPhoneStateListener == null) {
            this.mPhoneStateListener = new PhoneStateListener() { // from class: com.android.server.location.vcode.SystemInfoHelper.5
                @Override // android.telephony.PhoneStateListener
                public void onCellInfoChanged(final List<CellInfo> cellInfo) {
                    if (cellInfo == null) {
                        if (SystemInfoHelper.D) {
                            VLog.d(SystemInfoHelper.TAG, "update cellinfo null");
                        }
                        SystemInfoHelper.this.mLastRecordCellCount = 0;
                    } else {
                        if (SystemInfoHelper.D) {
                            VLog.d(SystemInfoHelper.TAG, "update cellinfo, count:" + cellInfo.size());
                        }
                        SystemInfoHelper.this.mLastRecordCellCount = cellInfo.size();
                    }
                    SystemInfoHelper.this.mHandler.post(new Runnable() { // from class: com.android.server.location.vcode.SystemInfoHelper.5.1
                        @Override // java.lang.Runnable
                        public void run() {
                            Iterator it = SystemInfoHelper.this.mCellListener.iterator();
                            while (it.hasNext()) {
                                CellListener listener = (CellListener) it.next();
                                listener.onCellInfoUpdated(cellInfo);
                            }
                        }
                    });
                }
            };
        }
        if (!this.mListenCellChanged) {
            VLog.d(TAG, "add cell listener.");
            this.mTelephonyManager.listen(this.mPhoneStateListener, 1024);
            this.mListenCellChanged = true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unlistenCell() {
        if (this.mListenCellChanged && this.mContext != null) {
            VLog.d(TAG, "remove cell listener.");
            this.mTelephonyManager.listen(this.mPhoneStateListener, 0);
            this.mListenCellChanged = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void listenForeground() {
        try {
            if (D) {
                VLog.d(TAG, "registerProcessObserver");
            }
            int flag = 0;
            Iterator<ForeGroundListener> it = this.mForeGroundListener.iterator();
            while (it.hasNext()) {
                ForeGroundListener listener = it.next();
                flag |= listener.getFlag();
            }
            if (this.mCurrentRegisterFlag != flag) {
                unlistenForeground();
                if (!this.mListenForeground && flag != 0) {
                    ActivityManagerNative.getDefault().registerVivoProcessObserver(this.mVivoProcessObserver, flag);
                    this.mCurrentRegisterFlag = flag;
                    this.mListenForeground = true;
                }
            }
        } catch (Exception e) {
            VLog.e(TAG, "error registerProcessObserver " + e);
        }
    }

    private void unlistenForeground() {
        try {
            if (this.mListenForeground) {
                ActivityManagerNative.getDefault().unregisterVivoProcessObserver(this.mVivoProcessObserver);
                this.mListenForeground = false;
            }
        } catch (Exception e) {
            VLog.e(TAG, "error unregisterProcessObserver " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void listenStep() {
        if (this.mContext == null) {
            return;
        }
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mStepCounterSensor = this.mSensorManager.getDefaultSensor(19);
        if (this.mStepCounterSensor != null && !this.mIsStepValid) {
            this.mIsStepValid = this.mSensorManager.registerListener(this.mStepSensorEventListener, this.mStepCounterSensor, 3, this.mHandler);
        }
        if (D) {
            VLog.d(TAG, "register counter sensor listener, succ:" + this.mIsStepValid);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unlistenStep() {
        if (this.mIsStepValid && this.mContext != null) {
            this.mSensorManager.unregisterListener(this.mStepSensorEventListener);
            this.mIsStepValid = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void listenOritation() {
        if (this.mContext == null) {
            return;
        }
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mOrientationSensor = this.mSensorManager.getDefaultSensor(3);
        if (this.mOrientationSensor != null && !this.mIsOrientationValid) {
            this.mIsOrientationValid = this.mSensorManager.registerListener(this.mOrientationSensorEventListener, this.mOrientationSensor, 3, this.mHandler);
        }
        if (D) {
            VLog.d(TAG, "register orientation sensor listener, succ:" + this.mIsOrientationValid);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unlistenOritation() {
        if (this.mIsOrientationValid && this.mContext != null) {
            this.mSensorManager.unregisterListener(this.mOrientationSensorEventListener);
            this.mIsOrientationValid = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void listenMagnetic() {
        if (this.mContext == null) {
            return;
        }
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mMagneticSensor = this.mSensorManager.getDefaultSensor(2);
        if (this.mMagneticSensor != null && !this.mIsMagneticValid) {
            this.mIsMagneticValid = this.mSensorManager.registerListener(this.mMagneticSensorEventListener, this.mMagneticSensor, 3, this.mHandler);
        }
        if (D) {
            VLog.d(TAG, "register magnetic sensor listener, succ:" + this.mIsMagneticValid);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unlistenMagnetic() {
        if (this.mIsMagneticValid && this.mContext != null) {
            this.mSensorManager.unregisterListener(this.mMagneticSensorEventListener);
            this.mIsMagneticValid = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void listenAccelerometer() {
        if (this.mContext == null) {
            return;
        }
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mAccelerometerSensor = this.mSensorManager.getDefaultSensor(1);
        if (this.mAccelerometerSensor != null && !this.mIsAccelerometerValid) {
            this.mIsAccelerometerValid = this.mSensorManager.registerListener(this.mAccelerometerSensorEventListener, this.mAccelerometerSensor, 3, this.mHandler);
        }
        if (D) {
            VLog.d(TAG, "register Accelerometer sensor listener, succ:" + this.mIsAccelerometerValid);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unlistenAccelerometer() {
        if (this.mIsAccelerometerValid && this.mContext != null) {
            this.mSensorManager.unregisterListener(this.mAccelerometerSensorEventListener);
            this.mIsAccelerometerValid = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void listenGyroscope() {
        if (this.mContext == null) {
            return;
        }
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mGyroscopeSensor = this.mSensorManager.getDefaultSensor(4);
        if (this.mGyroscopeSensor != null && !this.mIsGyroscopeValid) {
            this.mIsGyroscopeValid = this.mSensorManager.registerListener(this.mGyroscopeSensorEventListener, this.mGyroscopeSensor, 3, this.mHandler);
        }
        if (D) {
            VLog.d(TAG, "register Gyroscope sensor listener, succ:" + this.mIsGyroscopeValid);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unlistenGyroscope() {
        if (this.mIsGyroscopeValid && this.mContext != null) {
            this.mSensorManager.unregisterListener(this.mGyroscopeSensorEventListener);
            this.mIsGyroscopeValid = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void listenBattery() {
        if (!this.mListenBatteryChanged && this.mContext != null) {
            IntentFilter filter = new IntentFilter();
            filter.addAction("android.intent.action.BATTERY_CHANGED");
            this.mContext.registerReceiver(this.mBatteryBroadcastReceiver, filter, null, this.mHandler, 2);
            this.mListenBatteryChanged = true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unlistenBattery() {
        if (this.mListenBatteryChanged && this.mContext != null) {
            this.mContext.unregisterReceiver(this.mBatteryBroadcastReceiver);
            this.mListenBatteryChanged = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void listenScreen() {
        if (!this.mListenScreenChanged && this.mContext != null) {
            IntentFilter filter = new IntentFilter();
            filter.addAction("android.intent.action.SCREEN_ON");
            filter.addAction("android.intent.action.SCREEN_OFF");
            this.mContext.registerReceiver(this.mScreenBroadcastReceiver, filter, null, this.mHandler, 2);
            this.mListenScreenChanged = true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unlistenScreen() {
        if (this.mListenScreenChanged && this.mContext != null) {
            this.mContext.unregisterReceiver(this.mScreenBroadcastReceiver);
            this.mListenScreenChanged = false;
        }
    }
}
