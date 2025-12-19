package com.android.server.location;

import android.app.ActivityManagerNative;
import android.app.IProcessObserver;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.database.ContentObserver;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.VIVORsaForLocation;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Binder;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.telephony.CellInfo;
import android.telephony.PhoneStateListener;
import android.telephony.TelephonyManager;
import com.android.server.location.vcode.VivoLocationVCodeManager;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.dr.IDMClient;
import com.vivo.dr.IDMService;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;

/* loaded from: classes.dex */
public class VivoLocationDiagnosticManager {
    private static final int CUR_MODEL = 100;
    private static final String DIAGNOSTIC_DEBUG_PROPERTIES = "persist.sys.LocDiagDbg";
    private static final int EVENT_TYPE_EXCEPTION = 2;
    private static final int EVENT_TYPE_FIX = 0;
    public static final int EVENT_TYPE_SLOW_TFFF = 4;
    private static final int EVENT_TYPE_XTRA = 1;
    private static final int FLAG_ALL = 31;
    private static final int FLAG_REF_LOC = 3;
    private static final int FLAG_REF_TIME = 4;
    private static final int FLAG_SV_COUNT = 1;
    private static final int FLAG_SV_STRONG = 0;
    private static final int FLAG_XTRA_VALID = 2;
    private static final int LOOP_LOG_VERSION = 1;
    private static final String MAP_AMAP = "com.autonavi.minimap";
    private static final String MAP_BAIDU = "com.baidu.BaiduMap";
    private static final String MAP_TENCENT = "com.tencent.map";
    private static final int MAX_CACHED_LEN = 10240;
    private static final int MAX_CACHED_SIZE = 20;
    private static final int MAX_MAP_CACHED = 2;
    private static final int MAX_MAP_SIZE = 20;
    private static final int MSG_ADD_KET_VALUE = 7;
    private static final int MSG_CHECK_CLIENT = 3;
    private static final int MSG_CHECK_PACKAGE = 9;
    private static final int MSG_FINISHED = 2;
    private static final int MSG_FLUSH = 1;
    private static final int MSG_LOG = 0;
    private static final int MSG_REPORT_EVENT = 5;
    private static final int MSG_SERVICE_CONNECTED = 8;
    private static final int MSG_UPDATE_CONFIG = 6;
    private static final int UNBIND_DELAY_TIME_MS = 180000;
    private VivoLocationFeatureConfig mConfig;
    private ConnectivityManager mConnMgr;
    private Context mContext;
    private IDMService mDMService;
    private VivoIVgnssService mGnss;
    private Handler mHandler;
    private TelephonyManager mTelephonyManager;
    private WifiManager mWifiManager;
    private ContentObserver settingsChangedObserver;
    private static final String TAG = "VivoLocationDiagnosticManager";
    public static boolean D = VLog.isLoggable(TAG, 3);
    private static VivoLocationDiagnosticManager sDiagnosticManager = null;
    private final String DR_PKG_NAME = "com.vivo.dr";
    private final String CLS_NAME = "com.vivo.dr.LocationDiagnosticService";
    private ComponentName mComponentName = new ComponentName("com.vivo.dr", "com.vivo.dr.LocationDiagnosticService");
    private boolean inited = false;
    private boolean mDMPkgInstalled = false;
    private Object mLock = new Object();
    private StringBuffer sb = null;
    private HashMap<String, String> mKeyMaps = new HashMap<>();
    private List<String> mLogCached = new ArrayList();
    private SimpleDateFormat formatter = new SimpleDateFormat("MM-dd HH:mm:ss.SSS ");
    private Date mDate = new Date(System.currentTimeMillis());
    private boolean mEnableByServer = false;
    private String platformLogSizeLimit = "120";
    private HashMap<String, String> mConfigs = new HashMap<>();
    private HashMap<String, String> mMaps = new HashMap<>();
    private int mEventType = -1;
    private String mEventStack = "";
    private boolean bConfigPendding = false;
    private boolean bLogPendding = false;
    private boolean bKeyPendding = false;
    private boolean bEventPendding = false;
    private boolean mIsSvStrong = false;
    private int mSvCount = 0;
    private boolean mXtraStatus = false;
    private long mXtraUpdateTime = 0;
    private Location mRefLoc = null;
    private long mRefLocUpdateTime = 0;
    private String mRefTimeType = "";
    private long mRefTimeUpdateTime = 0;
    private boolean mRefTimeValid = false;
    private boolean mAlreadyRecordEncryptedStr = false;
    private HashMap<String, Location> mLocations = new HashMap<>();
    private String mAdiu = "";
    private SensorManager mSensorManager = null;
    private Sensor mSensor = null;
    private SensorEventListener mSensorEventListener = null;
    private int mSpeedLevel = 0;
    private boolean mSensorStart = false;
    private long mLastOrientationReportTime = 0;
    private boolean mNavigating = false;
    private BroadcastReceiver mWifiScanReceiver = null;
    private boolean mListenWifiChanged = false;
    private long mLastRecordWifiTime = 0;
    private int mLastRecordWifiCount = 0;
    private long mLastScanTime = 0;
    private PhoneStateListener mCellListener = null;
    private boolean mListenCellChanged = false;
    private int mLastRecordCellCount = 0;
    private boolean mListenProcessChanged = false;
    private IProcessObserver mProcessObserver = null;
    private Sensor mAccelerometerSensor = null;
    private Sensor mMagneticSensor = null;
    private Sensor mGyroscopeSensor = null;
    private Sensor mOrientationSensor = null;
    private SensorEventListener sSensorEventListener = null;
    private SensorEventListener mAccSensorEventListener = null;
    private SensorEventListener mMagSensorEventListener = null;
    private long preTime = 0;
    private float acc_x = 0.0f;
    private float acc_y = 0.0f;
    private float acc_z = 0.0f;
    private float mag_x = 0.0f;
    private float mag_y = 0.0f;
    private float mag_z = 0.0f;
    private int mag_accuracy = 0;
    private float gyo_x = 0.0f;
    private float gyo_y = 0.0f;
    private float gyo_z = 0.0f;
    private float ori_x = 0.0f;
    private float ori_y = 0.0f;
    private float ori_z = 0.0f;
    private boolean sensor_flag = false;
    private long mOrientationTime = 0;
    private String mOrientationData = "";
    private final String mAutoTestAction = "android.vivo.loc.autotest.diagnostic";
    private boolean mNetworkImprovePlanEnabled = false;
    private ServiceConnection mDiagClientConnection = new ServiceConnection() { // from class: com.android.server.location.VivoLocationDiagnosticManager.5
        @Override // android.content.ServiceConnection
        public void onServiceConnected(ComponentName name, IBinder service) {
            if (VivoLocationDiagnosticManager.D) {
                VLog.d(VivoLocationDiagnosticManager.TAG, "onServiceConnected " + name);
            }
            if (service != null) {
                try {
                    VivoLocationDiagnosticManager.this.mDMService = IDMService.Stub.asInterface(service);
                    if (VivoLocationDiagnosticManager.this.mDMService != null) {
                        VivoLocationDiagnosticManager.this.mDMService.setCallback(VivoLocationDiagnosticManager.this.mDMClient);
                        VivoLocationDiagnosticManager.this.mHandler.sendEmptyMessage(8);
                    }
                } catch (Exception e) {
                    VLog.e(VivoLocationDiagnosticManager.TAG, e.toString());
                }
            }
        }

        @Override // android.content.ServiceConnection
        public void onServiceDisconnected(ComponentName name) {
            VLog.d(VivoLocationDiagnosticManager.TAG, "onServiceDisconnected " + name);
            VivoLocationDiagnosticManager.this.mDMService = null;
        }
    };
    private final IDMClient mDMClient = new IDMClient.Stub() { // from class: com.android.server.location.VivoLocationDiagnosticManager.6
        @Override // com.vivo.dr.IDMClient
        public void callbackFinished(boolean success) {
            if (VivoLocationDiagnosticManager.D) {
                VLog.d(VivoLocationDiagnosticManager.TAG, "callbackFinished success:" + success);
            }
            VivoLocationDiagnosticManager.this.mHandler.removeMessages(2);
            VivoLocationDiagnosticManager.this.mHandler.sendEmptyMessageDelayed(2, 180000L);
        }
    };
    BroadcastReceiver mAutoTestReceiver = new BroadcastReceiver() { // from class: com.android.server.location.VivoLocationDiagnosticManager.7
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            VLog.d(VivoLocationDiagnosticManager.TAG, "receive broadcast intent, action: " + action);
            if ("android.vivo.loc.autotest.diagnostic".equals(action)) {
                int type = intent.getIntExtra("type", -1);
                switch (type) {
                    case 1:
                        HashMap<String, String> configMaps = new HashMap<>();
                        configMaps.put("switchState", intent.getStringExtra("switchState"));
                        configMaps.put("ReportEvents", intent.getStringExtra("ReportEvents"));
                        configMaps.put("ReportIntervals", intent.getStringExtra("ReportIntervals"));
                        configMaps.put("ReportContents", intent.getStringExtra("ReportContents"));
                        configMaps.put("ServerTrigger", intent.getStringExtra("ServerTrigger"));
                        configMaps.put("ServerTriggerType", intent.getStringExtra("ServerTriggerType"));
                        configMaps.put("ServerTriggerDelay", intent.getStringExtra("ServerTriggerDelay"));
                        VivoLocationDiagnosticManager.this.onConfigChange(configMaps);
                        break;
                    case 2:
                        int expType = intent.getIntExtra("expType", -1);
                        String stack = intent.getStringExtra("stack");
                        VLog.d(VivoLocationDiagnosticManager.TAG, "AUTO: receive report " + type + ", " + stack);
                        if (type >= 0) {
                            VivoLocationDiagnosticManager.this.reportEvent(expType, stack);
                            break;
                        }
                        break;
                }
            }
        }
    };

    public static synchronized VivoLocationDiagnosticManager getInstance() {
        if (sDiagnosticManager == null) {
            sDiagnosticManager = new VivoLocationDiagnosticManager();
        }
        return sDiagnosticManager;
    }

    private VivoLocationDiagnosticManager() {
    }

    public void init(Context context) {
        if (context == null) {
            return;
        }
        this.mContext = context;
        this.sb = new StringBuffer(MAX_CACHED_LEN);
        this.mHandler = new MyHandler(VivoLocThread.getInstance().getDiagnosticThreadHandler().getLooper());
        if (FtBuild.isOverSeas()) {
            VLog.d(TAG, "detect the network improve plan because of overseas");
            registerNetworkImprovePlanChangeListener();
        }
        this.mHandler.sendEmptyMessageDelayed(9, 3000L);
        this.mConnMgr = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        this.mWifiManager = (WifiManager) this.mContext.getSystemService("wifi");
        if (this.mWifiScanReceiver == null) {
            this.mWifiScanReceiver = new BroadcastReceiver() { // from class: com.android.server.location.VivoLocationDiagnosticManager.1
                @Override // android.content.BroadcastReceiver
                public void onReceive(Context c, Intent intent) {
                    boolean success = intent.getBooleanExtra("resultsUpdated", false);
                    VivoLocationDiagnosticManager.this.mLastRecordWifiTime = System.currentTimeMillis();
                    long scanTime = VivoLocationDiagnosticManager.this.mLastRecordWifiTime - VivoLocationDiagnosticManager.this.mLastScanTime;
                    VivoLocationDiagnosticManager.this.mLastRecordWifiCount = VivoLocationDiagnosticManager.this.mWifiManager.getScanResults().size();
                    if (VivoLocationDiagnosticManager.this.mLastScanTime != 0) {
                        VivoLocationDiagnosticManager.this.Log("scan_succ:" + success + " wifi_count:" + VivoLocationDiagnosticManager.this.mLastRecordWifiCount + " scan_time:" + scanTime);
                    }
                    if (VivoLocationDiagnosticManager.D) {
                        VLog.d(VivoLocationDiagnosticManager.TAG, "scan_succ:" + success + " wifi_count:" + VivoLocationDiagnosticManager.this.mLastRecordWifiCount + " scan_time:" + scanTime);
                    }
                    VivoLocationDiagnosticManager.this.mLastScanTime = 0L;
                }
            };
        }
        this.mTelephonyManager = (TelephonyManager) this.mContext.getSystemService("phone");
        if (this.mCellListener == null) {
            this.mCellListener = new PhoneStateListener() { // from class: com.android.server.location.VivoLocationDiagnosticManager.2
                @Override // android.telephony.PhoneStateListener
                public void onCellInfoChanged(List<CellInfo> cellInfo) {
                    if (cellInfo == null) {
                        if (VivoLocationDiagnosticManager.D) {
                            VLog.d(VivoLocationDiagnosticManager.TAG, "update cellinfo null");
                        }
                        VivoLocationDiagnosticManager.this.Log("updateCellInfo:0");
                        VivoLocationDiagnosticManager.this.mLastRecordCellCount = 0;
                        return;
                    }
                    if (VivoLocationDiagnosticManager.D) {
                        VLog.d(VivoLocationDiagnosticManager.TAG, "update cellinfo, count:" + cellInfo.size());
                    }
                    VivoLocationDiagnosticManager.this.Log("updateCellInfo:" + cellInfo.toString());
                    VivoLocationDiagnosticManager.this.mLastRecordCellCount = cellInfo.size();
                }
            };
        }
        this.mProcessObserver = new IProcessObserver.Stub() { // from class: com.android.server.location.VivoLocationDiagnosticManager.3
            public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities) {
                VivoLocationDiagnosticManager.this.Log("foreground: " + foregroundActivities + ", pkg:" + VivoLocationDiagnosticManager.this.mContext.getPackageManager().getNameForUid(uid));
            }

            public void onForegroundServicesChanged(int pid, int uid, int serviceTypes) {
            }

            public void onProcessDied(int pid, int uid) {
                if (uid != 1000) {
                    VivoLocationDiagnosticManager.this.Log("processDied: " + VivoLocationDiagnosticManager.this.mContext.getPackageManager().getNameForUid(uid));
                }
            }

            public void onProcessStarted(int pid, int processUid, int packageUid, String packageName, String processName) throws RemoteException {
            }
        };
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mSensorEventListener = new SensorEventListener() { // from class: com.android.server.location.VivoLocationDiagnosticManager.4
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) {
                if (System.currentTimeMillis() - VivoLocationDiagnosticManager.this.mLastOrientationReportTime > 1000) {
                    VivoLocationDiagnosticManager.this.mLastOrientationReportTime = System.currentTimeMillis();
                    VivoLocationDiagnosticManager.this.Log("Orientation: " + event.values[0] + " " + event.values[1] + " " + event.values[2]);
                }
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int i) {
            }
        };
        this.mSensor = this.mSensorManager.getDefaultSensor(3);
        this.mConfig = VivoLocationFeatureConfig.getInstance();
        this.inited = true;
        this.sSensorEventListener = new MySensorEventListener();
        this.mAccelerometerSensor = this.mSensorManager.getDefaultSensor(1);
        this.mMagneticSensor = this.mSensorManager.getDefaultSensor(2);
        this.mGyroscopeSensor = this.mSensorManager.getDefaultSensor(4);
        this.mOrientationSensor = this.mSensorManager.getDefaultSensor(3);
        if (VivoLocConf.isSupportAutoTest) {
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction("android.vivo.loc.autotest.diagnostic");
            this.mContext.registerReceiverAsUser(this.mAutoTestReceiver, UserHandle.ALL, intentFilter, null, this.mHandler, 2);
        }
    }

    class MySensorEventListener implements SensorEventListener {
        MySensorEventListener() {
        }

        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            if (Math.abs(System.currentTimeMillis() - VivoLocationDiagnosticManager.this.preTime) > 3000) {
                VivoLocationDiagnosticManager.this.sensor_flag = true;
                if (event.sensor.getType() == 1) {
                    VivoLocationDiagnosticManager.this.acc_x = event.values[0];
                    VivoLocationDiagnosticManager.this.acc_y = event.values[1];
                    VivoLocationDiagnosticManager.this.acc_z = event.values[2];
                    VLog.d(VivoLocationDiagnosticManager.TAG, "ACCELEROMETER:" + event.values[0] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[1] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[2]);
                    return;
                }
                if (event.sensor.getType() == 2) {
                    VivoLocationDiagnosticManager.this.mag_x = event.values[0];
                    VivoLocationDiagnosticManager.this.mag_y = event.values[1];
                    VivoLocationDiagnosticManager.this.mag_z = event.values[2];
                    VivoLocationDiagnosticManager.this.mag_accuracy = event.accuracy;
                    VLog.d(VivoLocationDiagnosticManager.TAG, "MAGNETIC:" + event.values[0] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[1] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[2] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.accuracy);
                    return;
                }
                if (event.sensor.getType() == 4) {
                    VivoLocationDiagnosticManager.this.gyo_x = event.values[0];
                    VivoLocationDiagnosticManager.this.gyo_y = event.values[1];
                    VivoLocationDiagnosticManager.this.gyo_z = event.values[2];
                    VLog.d(VivoLocationDiagnosticManager.TAG, "GYROSCOPE:" + event.values[0] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[1] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[2]);
                    return;
                }
                if (event.sensor.getType() == 3) {
                    VivoLocationDiagnosticManager.this.ori_x = event.values[0];
                    VivoLocationDiagnosticManager.this.ori_y = event.values[1];
                    VivoLocationDiagnosticManager.this.ori_z = event.values[2];
                    VLog.d(VivoLocationDiagnosticManager.TAG, "ORIENTATION:" + event.values[0] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[1] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[2]);
                    return;
                }
                return;
            }
            if (event.sensor.getType() == 1) {
                VLog.d(VivoLocationDiagnosticManager.TAG, "ACCELEROMETER:" + event.values[0] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[1] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[2]);
                VivoLocationDiagnosticManager.this.Log("MAP ACCELEROMETER:" + event.values[0] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[1] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[2]);
                return;
            }
            if (event.sensor.getType() == 2) {
                VLog.d(VivoLocationDiagnosticManager.TAG, "MAGNETIC:" + event.values[0] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[1] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[2] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.accuracy);
                VivoLocationDiagnosticManager.this.Log("MAP MAGNETIC:" + event.values[0] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[1] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[2] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.accuracy);
                VivoLocationDiagnosticManager.this.Log("MAP MAGNETIC SUM:" + Math.sqrt((event.values[0] * event.values[0]) + (event.values[1] * event.values[1]) + (event.values[2] * event.values[2])));
                VLog.d(VivoLocationDiagnosticManager.TAG, "MAGNETIC SUM:" + Math.sqrt((event.values[0] * event.values[0]) + (event.values[1] * event.values[1]) + (event.values[2] * event.values[2])));
                return;
            }
            if (event.sensor.getType() == 4) {
                VLog.d(VivoLocationDiagnosticManager.TAG, "GYROSCOPE:" + event.values[0] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[1] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[2]);
                VivoLocationDiagnosticManager.this.Log("MAP GYROSCOPE:" + event.values[0] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[1] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[2]);
            } else if (event.sensor.getType() == 3) {
                VLog.d(VivoLocationDiagnosticManager.TAG, "ORIENTATION:" + event.values[0] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[1] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[2]);
                VivoLocationDiagnosticManager.this.Log("MAP ORIENTATION:" + event.values[0] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[1] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + event.values[2]);
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    }

    public void startNetworkLocating(boolean start) {
        if (!start) {
            Log("onStopNetworkLocation.");
            return;
        }
        long token = Binder.clearCallingIdentity();
        try {
            try {
                boolean isApEnabled = this.mWifiManager.isWifiApEnabled();
                NetworkInfo wifiInfo = this.mConnMgr.getNetworkInfo(1);
                boolean data = false;
                NetworkInfo mobileInfo = this.mConnMgr.getNetworkInfo(0);
                boolean wifi = wifiInfo == null ? false : wifiInfo.isConnected();
                if (mobileInfo != null) {
                    data = mobileInfo.isConnected();
                }
                long wifiAge = this.mLastRecordWifiTime == 0 ? 0L : System.currentTimeMillis() - this.mLastRecordWifiTime;
                Log("onStartNetworkLocation, wifi_conn:" + wifi + " data_conn:" + data + " ap_enabled:" + isApEnabled + " wifi_count:" + this.mLastRecordWifiCount + " wifi_age:" + wifiAge);
                if (D) {
                    VLog.d(TAG, "onStartNetworkLocation, wifi_conn:" + wifi + " data_conn:" + data + " ap_enabled:" + isApEnabled + " wifi_count:" + this.mLastRecordWifiCount + " wifi_age:" + wifiAge);
                }
            } catch (Exception e) {
                VLog.d(TAG, "get network status error : " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public void startScan(String packageName) {
        if (this.mLastScanTime == 0) {
            this.mLastScanTime = System.currentTimeMillis();
            Log("startScan:" + packageName);
        }
        if (D) {
            VLog.d(TAG, "startScan:" + packageName + " Time:" + this.mLastScanTime);
        }
        VivoLocationVCodeManager.getInstance().startScan(packageName);
    }

    public void startNavigation(int interval) {
        if (this.inited) {
            Log("onStartNavigating, interval:" + interval);
            this.mIsSvStrong = false;
            this.mSvCount = 0;
            this.mXtraStatus = false;
            this.mRefLoc = null;
            this.mRefTimeValid = false;
            this.mNavigating = true;
        }
    }

    public void stopNavigating() {
        this.mNavigating = false;
        recordOrientation(false);
    }

    public void Log(String tag, String log, String level) {
        if (this.inited) {
            StringBuilder formatLog = new StringBuilder();
            formatLog.append(String.valueOf(System.currentTimeMillis())).append(" ").append(Process.myPid()).append(" ").append(Process.myTid()).append(" ").append(level).append(" ").append(tag).append(" ").append(log).append("\n");
            this.sb.append((CharSequence) formatLog);
            if (this.sb.length() > MAX_CACHED_LEN) {
                flushLog();
            }
        }
    }

    public void Log(String log) {
        if (this.inited) {
            StringBuilder formatLog = new StringBuilder();
            formatLog.append(String.valueOf(System.currentTimeMillis())).append(" ").append(Process.myPid()).append(" ").append(Process.myTid()).append(" ").append(log).append("\n");
            this.sb.append((CharSequence) formatLog);
            if (this.sb.length() > MAX_CACHED_LEN) {
                flushLog();
            }
        }
    }

    public int getLastWifiCount() {
        return this.mLastRecordWifiCount;
    }

    public int getLastCellCount() {
        return this.mLastRecordCellCount;
    }

    private void flushLog() {
        this.mHandler.obtainMessage(1, this.sb.toString()).sendToTarget();
        this.sb.delete(0, this.sb.length());
    }

    public void addKeyValue(String key, String value) {
        if (D) {
            VLog.d(TAG, "key:" + key + ", value:" + value);
        }
        this.mKeyMaps.put(key, value);
        if (this.mKeyMaps.size() > 20) {
            if (this.inited) {
                this.mHandler.obtainMessage(7, new HashMap(this.mKeyMaps)).sendToTarget();
            }
            this.mKeyMaps.clear();
        }
    }

    public void reportEvent(int type, String stack) {
        if (this.inited) {
            if (D) {
                VLog.d(TAG, "report event:" + type + " stack:" + stack);
            }
            Log("report event:" + type + " stack:" + stack);
            addKeyValue("loopLogVersion", "1");
            this.mHandler.obtainMessage(5, type, 0, stack).sendToTarget();
        }
    }

    public void reportLocation(String provider, Location location) {
        if (this.inited) {
            if (!this.mAlreadyRecordEncryptedStr) {
                addKeyValue("encrypted", VIVORsaForLocation.getInstance().getEncodedStr());
                Log("encrypted:" + VIVORsaForLocation.getInstance().getEncodedStr());
                this.mAlreadyRecordEncryptedStr = true;
            }
            if (this.mLocations.get(provider) != location && !"passive".equals(provider)) {
                this.mLocations.put(provider, location);
                Log("data flag");
                Log("incoming " + provider + " " + location.toString());
                if (D) {
                    VLog.d(TAG, "incoming " + provider);
                }
                if (provider.equals("gps") && this.sensor_flag) {
                    VLog.d(TAG, "sensor_flag: " + this.sensor_flag);
                    Log("MAP ACCELEROMETER:" + this.acc_x + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.acc_y + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.acc_z);
                    Log("MAP MAGNETIC:" + this.mag_x + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.mag_y + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.mag_z + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.mag_accuracy);
                    Log("MAP MAGNETIC SUM:" + Math.sqrt((this.mag_x * this.mag_x) + (this.mag_y * this.mag_y) + (this.mag_z * this.mag_z)));
                    Log("MAP GYROSCOPE:" + this.gyo_x + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.gyo_y + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.gyo_z);
                    Log("MAP ORIENTATION:" + this.ori_x + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.ori_y + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.ori_z);
                    Log("MAP BEARING:" + location.getBearing());
                    Log("MAP SPEED:" + location.getSpeed());
                }
            }
            Bundle extras = location.getExtras();
            if (extras == null) {
                VLog.w(TAG, "report net loc with no extras.");
            } else if (extras.getString("reType") != null && extras.getString("adiu") != null) {
                this.mAdiu = extras.getString("adiu");
                addKeyValue("adiu", this.mAdiu);
            } else if (extras.getString("netType") != null && extras.getString("adiu") != null) {
                this.mAdiu = extras.getString("adiu");
                addKeyValue("adiu", this.mAdiu);
            }
            if ("gps".equals(provider)) {
                if (location.getSpeed() > 10.0f) {
                    recordOrientation(true);
                } else {
                    recordOrientation(false);
                }
            }
        }
    }

    private void recordOrientation(boolean enable) {
        int i = this.mSpeedLevel;
        this.mSpeedLevel = enable ? i + 1 : i - 1;
        if (this.mSpeedLevel >= 3) {
            this.mSpeedLevel = 3;
            if (!this.mSensorStart) {
                this.mSensorManager.registerListener(this.mSensorEventListener, this.mSensor, 3, this.mHandler);
                this.mSensorStart = true;
                return;
            }
            return;
        }
        if (!this.mNavigating || this.mSpeedLevel <= 0) {
            this.mSpeedLevel = 0;
            if (this.mSensorStart) {
                this.mSensorManager.unregisterListener(this.mSensorEventListener);
                this.mSensorStart = false;
            }
        }
    }

    public void updateSvStatus(int count, int topCn0) {
        if (this.inited) {
            Log("report sv, counts:" + count + " top6 cn0:" + topCn0);
            if (topCn0 > 30) {
                this.mIsSvStrong = true;
            } else {
                this.mIsSvStrong = false;
            }
            this.mSvCount = count;
        }
    }

    public void updateXtraStatus(boolean valid, long updateTime) {
        Log("update xtra:" + valid + " updateTime:" + updateTime);
        this.mXtraStatus = valid;
        this.mXtraUpdateTime = updateTime;
    }

    public void updateRefLocStatus(Location refLoc, long updateTime) {
        Log("update ref loc:" + refLoc + " updateTime:" + updateTime);
        this.mRefLoc = refLoc;
        this.mRefLocUpdateTime = updateTime;
    }

    public void updateRefTimeStatus(boolean valid, String type, long updateTime) {
        Log("update ref time, valid:" + valid + " type:" + type + " updateTime:" + updateTime);
        this.mRefTimeValid = valid;
        this.mRefTimeType = type;
        this.mRefTimeUpdateTime = updateTime;
    }

    public void onConfigChange(HashMap<String, String> maps) {
        if (D) {
            VLog.d(TAG, "Diagnoster config changed, config:" + maps.toString());
        }
        this.mConfigs = maps;
        this.mEnableByServer = this.mConfigs.get("switchState") == null ? false : this.mConfigs.get("switchState").equals("on");
        if (!this.mEnableByServer) {
            SystemProperties.set("persist.vivo.location.llog", SystemAutoRecoverService.VALUE_SWITCH_OFF);
            this.mHandler.sendEmptyMessageDelayed(2, 180000L);
            if (this.mListenWifiChanged) {
                VLog.d(TAG, "remove wifi listener.");
                this.mContext.unregisterReceiver(this.mWifiScanReceiver);
                this.mListenWifiChanged = false;
            }
            if (this.mListenCellChanged) {
                VLog.d(TAG, "remove cell listener.");
                this.mTelephonyManager.listen(this.mCellListener, 0);
                this.mListenCellChanged = false;
            }
            if (this.mListenProcessChanged) {
                try {
                    VLog.d(TAG, "unregisterProcessObserver");
                    ActivityManagerNative.getDefault().unregisterProcessObserver(this.mProcessObserver);
                    this.mListenProcessChanged = false;
                } catch (Exception e) {
                    VLog.e(TAG, "error unregisterProcessObserver " + e);
                }
            }
        } else {
            SystemProperties.set("persist.vivo.location.llog", "on");
            if (!this.mListenWifiChanged) {
                VLog.d(TAG, "add wifi listener.");
                IntentFilter intentFilter = new IntentFilter();
                intentFilter.addAction("android.net.wifi.SCAN_RESULTS");
                this.mContext.registerReceiver(this.mWifiScanReceiver, intentFilter, 2);
                this.mListenWifiChanged = true;
            }
            if (!this.mListenCellChanged) {
                VLog.d(TAG, "add cell listener.");
                this.mTelephonyManager.listen(this.mCellListener, 1024);
                this.mListenCellChanged = true;
            }
            if (!this.mListenProcessChanged) {
                try {
                    VLog.d(TAG, "registerProcessObserver");
                    ActivityManagerNative.getDefault().registerProcessObserver(this.mProcessObserver);
                    this.mListenProcessChanged = true;
                } catch (Exception e2) {
                    VLog.e(TAG, "error registerProcessObserver " + e2);
                }
            }
        }
        if (this.inited) {
            flushLog();
        }
        this.mHandler.obtainMessage(6).sendToTarget();
    }

    class MyHandler extends Handler {
        MyHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            if (VivoLocationDiagnosticManager.D) {
                VLog.d(VivoLocationDiagnosticManager.TAG, "handleMessage " + msg.what);
            }
            try {
                switch (msg.what) {
                    case 1:
                        VivoLocationDiagnosticManager.this.flush((String) msg.obj);
                        break;
                    case 2:
                        VivoLocationDiagnosticManager.this.releaseClient();
                        break;
                    case 3:
                        VivoLocationDiagnosticManager.this.serverReady();
                        break;
                    case 5:
                        VivoLocationDiagnosticManager.this.checkAndReportEvent(msg.arg1, (String) msg.obj);
                        break;
                    case 6:
                        VivoLocationDiagnosticManager.this.sendConfig();
                        break;
                    case 7:
                        VivoLocationDiagnosticManager.this.sendMaps((HashMap) msg.obj);
                        break;
                    case 8:
                        VivoLocationDiagnosticManager.this.dealWithService();
                        break;
                    case 9:
                        VivoLocationDiagnosticManager.this.mDMPkgInstalled = VivoLocationDiagnosticManager.this.checkPackageExists("com.vivo.dr");
                        break;
                }
            } catch (Exception e) {
                VLog.e(VivoLocationDiagnosticManager.TAG, e.toString());
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void flush(String log) {
        if (!this.mEnableByServer) {
            return;
        }
        if (log != null && !log.isEmpty()) {
            this.mLogCached.add(log);
        }
        try {
            if (this.mLogCached.size() >= 16.0d) {
                if (!serverReady()) {
                    VLog.w(TAG, "not flush log because current not bind DMService.");
                    this.bLogPendding = true;
                } else {
                    if (D) {
                        VLog.d(TAG, "start flushing log to DMService.");
                    }
                    Iterator<String> iterator = this.mLogCached.iterator();
                    while (iterator.hasNext()) {
                        String l = iterator.next();
                        this.mDMService.recordLoopLog(l);
                        iterator.remove();
                    }
                    this.bLogPendding = false;
                    this.mAlreadyRecordEncryptedStr = false;
                }
            }
        } catch (Exception e) {
            VLog.e(TAG, e.toString());
        }
        while (this.mLogCached.size() > 20) {
            this.mLogCached.remove(0);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendMaps(HashMap<String, String> maps) {
        if (!this.mEnableByServer) {
            return;
        }
        if (maps != null) {
            this.mMaps.putAll(maps);
            int size = this.mMaps.size();
            if (size > 2) {
                Iterator<Map.Entry<String, String>> it = this.mMaps.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<String, String> item = it.next();
                    if (D) {
                        VLog.d(TAG, "not save key:" + item.getKey() + ", value:" + item.getValue());
                    }
                    it.remove();
                    size--;
                    if (size > 2) {
                    }
                }
            }
        }
        try {
            if (!serverReady()) {
                VLog.w(TAG, "not send keymaps because current not bind DMService.");
                this.bKeyPendding = true;
                return;
            }
            if (D) {
                VLog.d(TAG, "start send keymaps to DMService.");
            }
            if (this.mMaps.size() > 0) {
                this.mDMService.recordKeyInfo(this.mMaps);
            }
            this.mMaps.clear();
            this.bKeyPendding = false;
        } catch (Exception e) {
            VLog.e(TAG, e.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkAndReportEvent(int type, String stack) {
        int checkFlag = 65535;
        if (!this.mIsSvStrong) {
            Log("sv signal is weak, maybe can't get fix is normal case.");
            checkFlag = 65535 & (-2);
        }
        if (this.mSvCount < 5) {
            Log("too few SVs:" + this.mSvCount + ", maybe can't get fix is normal case.");
            checkFlag &= -3;
        }
        if (!this.mXtraStatus) {
            Log("lack of xtra data, maybe can't get fix is normal case.");
            checkFlag &= -5;
        }
        if (this.mRefLoc == null) {
            Log("lack of ref loc, maybe can't get fix is normal case.");
            checkFlag &= -9;
        }
        if (!this.mRefTimeValid) {
            Log("lack of ref time, maybe can't get fix is normal case.");
            checkFlag &= -17;
        }
        if (SystemProperties.getInt(DIAGNOSTIC_DEBUG_PROPERTIES, 0) != 0) {
            VLog.d(TAG, "location diagnostic set debug flag:" + (checkFlag | SystemProperties.getInt(DIAGNOSTIC_DEBUG_PROPERTIES, 0)));
        }
        triggerCloudDiagnostic(type, stack);
    }

    private void triggerCloudDiagnostic(int type, String stack) {
        this.mEventType = type;
        this.mEventStack = stack;
        try {
            if (!serverReady()) {
                VLog.w(TAG, "report fail because current not bind DMService, event:" + type);
                this.bEventPendding = true;
                return;
            }
            flush("");
            sendMaps(null);
            if (D) {
                VLog.d(TAG, "reportLocationEvent");
            }
            this.mDMService.reportLocationEvent(this.mEventType, this.mEventStack);
            this.bEventPendding = false;
        } catch (Exception e) {
            VLog.e(TAG, e.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r2v1 */
    /* JADX WARN: Type inference failed for: r2v2 */
    /* JADX WARN: Type inference failed for: r2v3 */
    /* JADX WARN: Type inference failed for: r2v4 */
    /* JADX WARN: Type inference failed for: r2v5, types: [boolean, int] */
    /* JADX WARN: Type inference failed for: r2v6 */
    public void sendConfig() throws NumberFormatException {
        int i = 0;
        try {
            if (!serverReady()) {
                VLog.w(TAG, "sendConfig fail because current not bind DMService");
                this.bConfigPendding = true;
            } else {
                if (D) {
                    VLog.d(TAG, "updateConfig");
                }
                this.mDMService.updateConfig(this.mConfigs);
                this.bConfigPendding = false;
            }
        } catch (Exception e) {
            VLog.e(TAG, e.toString());
        }
        ?? r2 = 0;
        String matchRule = this.mConfigs.get("DeviceMatchRule") == null ? "" : this.mConfigs.get("DeviceMatchRule");
        String imei = ((TelephonyManager) this.mContext.getSystemService("phone")).getImei(0);
        if (matchRule.isEmpty() || imei == null || imei.isEmpty()) {
            r2 = 0;
        } else if ("*".equals(matchRule)) {
            r2 = 1;
        } else {
            String[] matchLists = matchRule.split("-");
            int length = matchLists.length;
            while (true) {
                if (i >= length) {
                    break;
                }
                String matchStr = matchLists[i];
                if (!matchStr.chars().allMatch(new IntPredicate() { // from class: com.android.server.location.VivoLocationDiagnosticManager$$ExternalSyntheticLambda0
                    @Override // java.util.function.IntPredicate
                    public final boolean test(int i2) {
                        return Character.isDigit(i2);
                    }
                }) || matchStr.length() > imei.length() || !matchStr.equals(imei.substring(imei.length() - matchStr.length()))) {
                    i++;
                } else {
                    r2 = 1;
                    break;
                }
            }
        }
        this.platformLogSizeLimit = this.mConfigs.get("PlatformLogSizeLimit") == null ? "120" : this.mConfigs.get("PlatformLogSizeLimit");
        if (this.platformLogSizeLimit != null && !this.platformLogSizeLimit.isEmpty()) {
            try {
                int limit = Integer.parseInt(this.platformLogSizeLimit);
                if (limit > 0 && limit < 3000) {
                    SystemProperties.set("persist.vivo.location.platllog.size", this.platformLogSizeLimit);
                }
            } catch (Exception e2) {
                VLog.e(TAG, "platformLogSizeLimit parse err: " + e2.toString());
            }
        }
        VLog.w(TAG, "sendConfig llog:" + ((boolean) r2));
        this.mGnss = VivoIVgnssService.getInstance();
        if (this.mGnss.isEnable()) {
            this.mGnss.setLoopLopEnable(r2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dealWithService() throws NumberFormatException {
        if (this.bConfigPendding) {
            sendConfig();
        }
        if (this.bLogPendding) {
            flush("");
        }
        if (this.bKeyPendding) {
            sendMaps(null);
        }
        if (this.bEventPendding) {
            triggerCloudDiagnostic(this.mEventType, this.mEventStack);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean serverReady() {
        if (!this.mEnableByServer) {
            if (D) {
                VLog.d(TAG, "location diagnostic disabled.");
            }
            return false;
        }
        if (FtBuild.isOverSeas() && !this.mNetworkImprovePlanEnabled) {
            VLog.d(TAG, "location diagnostic disabled by network improve plan");
            return false;
        }
        this.mHandler.removeMessages(2);
        if (this.mDMService == null) {
            if (this.mDMPkgInstalled) {
                bindVivoDMService(false);
            }
            return false;
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void releaseClient() {
        if (this.mDMService != null) {
            unbindVivoDMService();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:14:0x0024  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean checkPackageExists(java.lang.String r6) {
        /*
            r5 = this;
            r0 = 1
            r1 = 0
            if (r6 == 0) goto Lc
            boolean r2 = r6.isEmpty()
            if (r2 != 0) goto Lc
            r2 = r0
            goto Ld
        Lc:
            r2 = r1
        Ld:
            if (r2 == 0) goto L29
            android.content.Context r3 = r5.mContext     // Catch: java.lang.Exception -> L27
            android.content.pm.PackageManager r3 = r3.getPackageManager()     // Catch: java.lang.Exception -> L27
            android.content.pm.PackageInfo r3 = r3.getPackageInfo(r6, r1)     // Catch: java.lang.Exception -> L27
            java.lang.String r3 = r3.versionName     // Catch: java.lang.Exception -> L27
            if (r3 == 0) goto L24
            boolean r4 = r3.isEmpty()     // Catch: java.lang.Exception -> L27
            if (r4 != 0) goto L24
            goto L25
        L24:
            r0 = r1
        L25:
            r2 = r0
            goto L29
        L27:
            r0 = move-exception
            r2 = 0
        L29:
            boolean r0 = com.android.server.location.VivoLocationDiagnosticManager.D
            if (r0 == 0) goto L45
            java.lang.StringBuilder r0 = new java.lang.StringBuilder
            r0.<init>()
            java.lang.String r1 = "checkPackageExists "
            java.lang.StringBuilder r0 = r0.append(r1)
            java.lang.StringBuilder r0 = r0.append(r2)
            java.lang.String r0 = r0.toString()
            java.lang.String r1 = "VivoLocationDiagnosticManager"
            com.vivo.common.utils.VLog.d(r1, r0)
        L45:
            return r2
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.location.VivoLocationDiagnosticManager.checkPackageExists(java.lang.String):boolean");
    }

    private void bindVivoDMService(boolean force) {
        if (D) {
            VLog.d(TAG, "bindVivoDMService force:" + force + ", mDMPkgInstalled:" + this.mDMPkgInstalled + ", mDMService:" + this.mDMService);
        }
        try {
            if (this.mDMPkgInstalled) {
                if (this.mDMService == null || force) {
                    Intent intent = new Intent();
                    intent.setComponent(this.mComponentName);
                    this.mContext.bindServiceAsUser(intent, this.mDiagClientConnection, 1, UserHandle.SYSTEM);
                }
            }
        } catch (Exception e) {
            VLog.e(TAG, e.toString());
        }
    }

    private void unbindVivoDMService() {
        if (D) {
            VLog.d(TAG, "unbindVivoDMService");
        }
        try {
            if (this.mDMService != null) {
                this.mContext.unbindService(this.mDiagClientConnection);
                this.mDMService = null;
            }
        } catch (Exception e) {
            VLog.e(TAG, e.toString());
        }
    }

    public void openSensor() {
        VLog.d(TAG, "openSensor");
        Log("SensorManager register");
        this.preTime = System.currentTimeMillis();
        this.sensor_flag = false;
        if (this.mAccelerometerSensor != null) {
            this.mSensorManager.registerListener(this.sSensorEventListener, this.mAccelerometerSensor, 3);
        } else {
            VLog.d(TAG, "accelerometerSensor error");
        }
        if (this.mMagneticSensor != null) {
            this.mSensorManager.registerListener(this.sSensorEventListener, this.mMagneticSensor, 3);
        } else {
            VLog.d(TAG, "magneticSensor error");
        }
        if (this.mGyroscopeSensor != null) {
            this.mSensorManager.registerListener(this.sSensorEventListener, this.mGyroscopeSensor, 3);
        } else {
            VLog.d(TAG, "gyroscopeSensor error");
        }
        if (this.mOrientationSensor != null) {
            this.mSensorManager.registerListener(this.sSensorEventListener, this.mOrientationSensor, 3);
        } else {
            VLog.d(TAG, "orientationSensor error");
        }
        VLog.d(TAG, "registerListener success");
    }

    public void closeSensor() {
        VLog.d(TAG, "closeSensor, sSensorEventListener:" + this.sSensorEventListener);
        this.mSensorManager.unregisterListener(this.sSensorEventListener);
        Log("SensorManager unregister");
    }

    public void sendExtraCommand(String[] packageNames, String provider, String command, Bundle extras) {
        if (extras == null) {
            return;
        }
        for (String packageName : packageNames) {
            if (MAP_AMAP.equals(packageName) && "gps".equals(provider) && "orientation_feedback".equals(command)) {
                if (extras.containsKey("orientation_data")) {
                    this.mOrientationData = extras.getString("orientation_data");
                }
                if (extras.containsKey("orientation_time")) {
                    this.mOrientationTime = extras.getLong("orientation_time");
                }
                VLog.d(TAG, "orientation_feedback orientation_time:" + this.mOrientationTime);
                VLog.d(TAG, "orientation_feedback orientation_data:" + this.mOrientationData);
                Log("orientation_feedback orientation_time:" + this.mOrientationTime);
                Log("orientation_feedback orientation_data:" + this.mOrientationData);
            }
        }
    }

    private void registerNetworkImprovePlanChangeListener() {
        if (this.settingsChangedObserver == null && this.mContext != null && this.mHandler != null) {
            try {
                Uri SETTINGS_URI = Settings.Secure.getUriFor("network_improve_plan");
                this.settingsChangedObserver = new NetworkSettingChangedObserver(this.mHandler);
                this.mContext.getContentResolver().registerContentObserver(SETTINGS_URI, true, this.settingsChangedObserver);
                this.mNetworkImprovePlanEnabled = getNetworkImprovePlan();
                VLog.d(TAG, "init the network improve plan to " + this.mNetworkImprovePlanEnabled);
            } catch (Exception e) {
                VLog.d(TAG, "network_improve_plan cannot be found ", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean getNetworkImprovePlan() {
        try {
            return Settings.Secure.getInt(this.mContext.getContentResolver(), "network_improve_plan", -1) == 1;
        } catch (Exception e) {
            VLog.d(TAG, "network_improve_plan cannot be detected ", e);
            return false;
        }
    }

    private class NetworkSettingChangedObserver extends ContentObserver {
        public NetworkSettingChangedObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public boolean deliverSelfNotifications() {
            return false;
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoLocationDiagnosticManager.this.mNetworkImprovePlanEnabled = VivoLocationDiagnosticManager.this.getNetworkImprovePlan();
            VLog.d(VivoLocationDiagnosticManager.TAG, "update the network improve plan to " + VivoLocationDiagnosticManager.this.mNetworkImprovePlanEnabled);
        }
    }
}
