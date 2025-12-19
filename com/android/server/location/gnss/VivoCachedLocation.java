package com.android.server.location.gnss;

import android.app.ActivityManager;
import android.app.IVivoProcessObserver;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.WorkSource;
import android.provider.Settings;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.location.VivoLocConf;
import com.android.server.location.VivoLocThread;
import com.android.server.location.VivoLocationDebugPanel;
import com.android.server.location.vcode.TaskRGC;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.vboost.VBoostConstants;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class VivoCachedLocation {
    private static final int AVERAGE_SPEED_TIME = 5;
    private static final int CUR_MODEL = 100;
    private static final int GNSS_REMOVE_UPDATE = 2;
    private static final int GNSS_REQUEST_UPDATE = 1;
    private static final int MAX_CN0_NUM = 3;
    private static final int MSG_ASSIST_ENABLE = 12;
    private static final int MSG_CONTENT_CHANGED = 10;
    private static final int MSG_REGISTER_LISTENER = 1;
    private static final int MSG_SET_LOCATION = 4;
    private static final int MSG_SET_REQUEST = 3;
    private static final int MSG_START_GPS = 8;
    private static final int MSG_START_NAV = 5;
    private static final int MSG_STOP_GPS = 9;
    private static final int MSG_STOP_NAV = 6;
    private static final int MSG_TRY_SEND_CACHED = 0;
    private static final int MSG_UNREGISTER_LISTENER = 2;
    private static final int MSG_UPDATE_CN0 = 7;
    private static final int MSG_UPDATE_WIFI = 11;
    private static final float STEP_LENGHT = 0.6f;
    public static final String TAG = "VivoCachedLocation";
    private static VivoCachedLocation sInstance;
    private boolean mCachedLocationEnabled;
    private Context mContext;
    private Location mLastCellLocation;
    private Location mLastGpsLocation;
    private Location mLastWifiLocation;
    private PreStartGpsInterface mPreStartGpsCallback;
    private ReportLocationInterface mReportLocationCallback;
    private SensorManager mSensorManager;
    private Sensor mStepCounterSensor;
    private WifiManager mWifiManager;
    private BroadcastReceiver mWifiScanReceiver;
    public static boolean D = false;
    private static boolean sIsAssistEnable = false;
    private int mCachedLocationTTFF = 500;
    private int mCachedLocationInteval = 1000;
    private ArrayList<String> mWhiteList = null;
    private boolean mInWhiteList = false;
    private boolean mWeixinLocControl = false;
    private boolean mIsStepValid = false;
    private boolean mListenWifiChanged = false;
    private float mWifiDiffRate = 0.2f;
    private int mMaxWifiCompNum = 50;
    private boolean mIsWifiListChanged = false;
    private List<ScanResult> mLastScanResults = new ArrayList();
    private List<ScanResult> mCurrentScanResults = new ArrayList();
    private boolean mIsNavigating = false;
    private boolean mIsGpsLocSuccess = false;
    private boolean mIsWifiLocSuccess = false;
    private float[] mSpeeds = new float[5];
    private int mSpeedCounts = 0;
    private int mLastStepCounts = 0;
    private int mCurrentStepCounts = -1;
    private volatile float mTop6Cn0 = 0.0f;
    private boolean mListenForeground = false;
    private int mWechatUid = -1;
    private float mAccuracy = 0.0f;
    private boolean mIsRequestingGps = false;
    private long mLastPreRequestGpsTime = 0;
    boolean mVCodeEnable = false;
    long mLastVcodePreStartTime = 0;
    long mLastVcodeCachedLocTime = 0;
    int mWifiCount = 0;
    float[] mCn0 = new float[3];
    int mCn0Counter = 0;
    float mDistance = 0.0f;
    int mLocType = 0;
    long mLocTTFF = 0;
    long mStartNavTime = 0;
    String mPkgName = "";
    private boolean mAssistServiceEnable = false;
    private String mAssistServices = "";
    private boolean mContentChanging = false;
    private boolean mListenAssistContentSettings = false;
    private boolean mListenContentSettings = false;
    private final String mAutoTestAction = "android.vivo.loc.autotest.cachedLocation";
    private boolean mIsWechat = false;
    private boolean mWeChatEnabled = false;
    private boolean mIsPreStartGps = false;
    private IVivoProcessObserver mVivoProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.android.server.location.gnss.VivoCachedLocation.1
        public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            VivoCachedLocation.this.onForegroundChanged(pid, uid, foregroundActivities, packageName, processName, cpn);
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
        }

        public void onProcessDied(int pid, int uid, String packageName, String processName) {
            VivoCachedLocation.this.onDied(pid, uid, packageName, processName);
        }

        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
        }
    };
    private Handler mHandler = new MyHandler(VivoLocThread.getInstance().getCoreLocationLooper());
    ContentObserver mContentObserver = new ContentObserver(this.mHandler) { // from class: com.android.server.location.gnss.VivoCachedLocation.4
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoCachedLocation.this.mContentObserverOnChange(selfChange);
        }
    };
    ContentObserver mAssistContentObserver = new ContentObserver(this.mHandler) { // from class: com.android.server.location.gnss.VivoCachedLocation.5
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoCachedLocation.this.assistContentObserverOnChange(selfChange);
        }
    };
    ContentObserver mMinSreenContentObserver = new ContentObserver(this.mHandler) { // from class: com.android.server.location.gnss.VivoCachedLocation.6
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            boolean minScreenEnable = Settings.System.getInt(VivoCachedLocation.this.mContext.getContentResolver(), "minscreen_state_switch", 0) == 1;
            if (VivoCachedLocation.D) {
                VLog.d("VivoCachedLocation", "min screen status changed, update assist service status. minScreenEnable:" + minScreenEnable);
            }
            if (minScreenEnable) {
                VivoCachedLocation.this.mHandler.removeMessages(12);
                VivoCachedLocation.this.mHandler.obtainMessage(12, false).sendToTarget();
            }
        }
    };
    BroadcastReceiver mAutoTestReceiver = new BroadcastReceiver() { // from class: com.android.server.location.gnss.VivoCachedLocation.7
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            VLog.d("VivoCachedLocation", "AUTO: receive broadcast intent, action: " + action);
            if ("android.vivo.loc.autotest.cachedLocation".equals(action)) {
                int type = intent.getIntExtra("type", -1);
                switch (type) {
                    case 0:
                        ContentValuesList list = new ContentValuesList(false);
                        ContentValues contentValues = new ContentValues();
                        contentValues.put("switchState", intent.getStringExtra("switchState"));
                        list.addItem("switchState", contentValues);
                        ContentValues contentValues2 = new ContentValues();
                        contentValues2.put("ttff", intent.getStringExtra("ttff"));
                        list.addItem("ttff", contentValues2);
                        ContentValues contentValues3 = new ContentValues();
                        contentValues3.put("WifiDiffRate", intent.getStringExtra("WifiDiffRate"));
                        list.addItem("WifiDiffRate", contentValues3);
                        ContentValues contentValues4 = new ContentValues();
                        contentValues4.put("collectdata", intent.getStringExtra("collectdata"));
                        list.addItem("collectdata", contentValues4);
                        ContentValues contentValues5 = new ContentValues();
                        contentValues5.put("ControlWeixinLoc", intent.getStringExtra("ControlWeixinLoc"));
                        list.addItem("ControlWeixinLoc", contentValues5);
                        VivoCachedLocation.this.parseCachedLocationConfig(list);
                        VLog.d("VivoCachedLocation", "AUTO: receive config " + list);
                        break;
                    case 1:
                        String provider = intent.getStringExtra(VivoFirewall.TYPE_PROVIDER);
                        Location location = new Location(provider);
                        location.setLatitude(intent.getDoubleExtra("latitude", 0.0d));
                        location.setLongitude(intent.getDoubleExtra("longitude", 0.0d));
                        Bundle bundle = new Bundle();
                        bundle.putString("autotest", "true");
                        intent.getStringExtra(VivoFirewall.TYPE_PROVIDER);
                        if ("gps".equals(provider)) {
                            location.setSpeed(intent.getFloatExtra("speed", 0.0f));
                        } else {
                            bundle.putString("netType", "wf");
                        }
                        location.setExtras(bundle);
                        VivoCachedLocation.this.onLocationChanged(location);
                        VLog.d("VivoCachedLocation", "AUTO: receive location " + location);
                        break;
                    case 2:
                        String change = intent.getStringExtra("wx_request_gps");
                        if (change != null && !change.isBlank()) {
                            VivoCachedLocation.this.mContentObserverOnChange("true".equals(change));
                        }
                        VLog.d("VivoCachedLocation", "AUTO: receive wx status " + change);
                        break;
                    case 3:
                        String change2 = intent.getStringExtra("assist_content");
                        if (change2 != null && !change2.isBlank()) {
                            VivoCachedLocation.this.assistContentObserverOnChange("true".equals(change2));
                        }
                        VLog.d("VivoCachedLocation", "AUTO: receive assist_content status " + change2);
                        break;
                    case 4:
                        VivoCachedLocation.this.findWechatUid();
                        boolean foregound = intent.getBooleanExtra("foregound", false);
                        VivoCachedLocation.this.onForegroundChanged(0, VivoCachedLocation.this.mWechatUid, foregound, "com.tencent.mm", "", new ComponentName("", ""));
                        VLog.d("VivoCachedLocation", "AUTO: receive foregound status " + VivoCachedLocation.this.mWechatUid + ", " + foregound);
                        break;
                    case 5:
                        VivoCachedLocation.this.findWechatUid();
                        VivoCachedLocation.this.onDied(0, VivoCachedLocation.this.mWechatUid, "com.tencent.mm", "");
                        VLog.d("VivoCachedLocation", "AUTO: receive died status " + VivoCachedLocation.this.mWechatUid);
                        break;
                }
            }
        }
    };
    private SensorEventListener mSensorEventListener = new SensorListener();

    public interface PreStartGpsInterface {
        void startGps(boolean z);
    }

    public interface ReportLocationInterface {
        void reportLocation(Location location);
    }

    public static synchronized VivoCachedLocation getInstance() {
        if (sInstance == null) {
            sInstance = new VivoCachedLocation();
        }
        return sInstance;
    }

    private VivoCachedLocation() {
        this.mCachedLocationEnabled = false;
        this.mCachedLocationEnabled = "1".equals(SystemProperties.get("persist.vivo.cachedlocationenabled", "0"));
        VivoLocationDebugPanel.getInstance().addDebugStringCallback("Vivo Cached Location", new VivoLocationDebugPanel.DebugStringCallback() { // from class: com.android.server.location.gnss.VivoCachedLocation$$ExternalSyntheticLambda1
            @Override // com.android.server.location.VivoLocationDebugPanel.DebugStringCallback
            public final String getDebugString() {
                return this.f$0.getDebugString();
            }
        });
    }

    public void initCallback(Context context, ReportLocationInterface report, PreStartGpsInterface start) {
        this.mContext = context;
        this.mReportLocationCallback = report;
        this.mPreStartGpsCallback = start;
        if (this.mCachedLocationEnabled) {
            this.mHandler.sendEmptyMessageDelayed(1, 20000L);
        }
        VivoLocConf.getInstance().registerListener("VivoCachedLocation", new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.gnss.VivoCachedLocation$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) {
                this.f$0.parseCachedLocationConfig(contentValuesList);
            }
        });
        if (VivoLocConf.isSupportAutoTest) {
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction("android.vivo.loc.autotest.cachedLocation");
            this.mContext.registerReceiverAsUser(this.mAutoTestReceiver, UserHandle.ALL, intentFilter, null, this.mHandler, 2);
        }
        appForeground();
    }

    public void parseCachedLocationConfig(ContentValuesList list) {
        if (list == null) {
            return;
        }
        boolean enable = "on".equals(list.getValue("switchState"));
        this.mWeChatEnabled = "on".equals(list.getValue("wechatState"));
        if (this.mCachedLocationEnabled && !enable) {
            this.mCachedLocationEnabled = enable;
            this.mHandler.removeMessages(1);
            this.mHandler.sendEmptyMessage(2);
        } else if (!this.mCachedLocationEnabled && enable) {
            this.mCachedLocationEnabled = enable;
            this.mHandler.sendEmptyMessage(1);
        }
        String pkgList = list.getValue("pkgList");
        if (pkgList != null && !pkgList.isEmpty()) {
            this.mWhiteList = new ArrayList<>();
            String[] maps = pkgList.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            for (String map : maps) {
                this.mWhiteList.add(map);
            }
        } else {
            this.mWhiteList = null;
        }
        if (list.getValue("TTFF") != null) {
            this.mCachedLocationTTFF = Integer.parseInt(list.getValue("TTFF"));
        }
        if (list.getValue("WifiDiffRate") != null) {
            this.mWifiDiffRate = Float.parseFloat(list.getValue("WifiDiffRate"));
        }
        if (list.getValue("MaxWifiCompNum") != null) {
            this.mMaxWifiCompNum = Integer.parseInt(list.getValue("MaxWifiCompNum"));
        }
        this.mVCodeEnable = "on".equals(list.getValue("collectdata"));
        this.mWeixinLocControl = "on".equals(list.getValue("ControlWeixinLoc"));
    }

    public boolean needControlWeixinLoc() {
        return this.mWeixinLocControl;
    }

    public Location getLastGpsLocation() {
        return this.mLastGpsLocation;
    }

    public void onLocationChanged(Location location) {
        this.mHandler.obtainMessage(4, location).sendToTarget();
    }

    public void onSetRequest(boolean reportLocation, WorkSource source) {
        this.mHandler.obtainMessage(3, reportLocation ? 1 : 2, 0, source).sendToTarget();
    }

    public void onStartNavigating() {
        if (!this.mCachedLocationEnabled || this.mReportLocationCallback == null || !this.mIsStepValid) {
            return;
        }
        this.mHandler.sendEmptyMessage(5);
    }

    public void onStopNavigating() {
        this.mIsPreStartGps = false;
        this.mHandler.sendEmptyMessage(6);
    }

    public void updateCn0(float cn0) {
        this.mHandler.obtainMessage(7, Float.valueOf(cn0)).sendToTarget();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onForegroundChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
        if (foregroundActivities) {
            String topAppName = cpn != null ? cpn.getPackageName() : "";
            String ForegroundPackageName = packageName != null ? packageName : topAppName;
            if ("com.tencent.mm".equals(ForegroundPackageName)) {
                if (D) {
                    VLog.d("VivoCachedLocation", "wechat foregound.");
                }
                this.mHandler.removeMessages(12);
                this.mHandler.obtainMessage(12, true).sendToTarget();
                this.mIsWechat = true;
                return;
            }
            if (this.mIsWechat) {
                if (D) {
                    VLog.d("VivoCachedLocation", "wechat backgound.");
                }
                this.mHandler.removeMessages(12);
                this.mHandler.obtainMessage(12, false).sendToTarget();
                this.mIsWechat = false;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onDied(int pid, int uid, String packageName, String processName) {
        if (this.mWechatUid != -1 && uid == this.mWechatUid) {
            if (D) {
                VLog.d("VivoCachedLocation", "wechat died:" + packageName);
            }
            this.mHandler.removeMessages(12);
            this.mHandler.obtainMessage(12, false).sendToTarget();
            this.mIsWechat = false;
        }
    }

    private class SensorListener implements SensorEventListener {
        private SensorListener() {
        }

        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent sensorEvent) {
            if (19 == sensorEvent.sensor.getType()) {
                VivoCachedLocation.this.mCurrentStepCounts = (int) sensorEvent.values[0];
                if (VivoCachedLocation.D) {
                    VLog.d("VivoCachedLocation", "steps changed: " + VivoCachedLocation.this.mCurrentStepCounts);
                }
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int i) {
        }
    }

    private class MyHandler extends Handler {
        public MyHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            if (VivoCachedLocation.D) {
                VLog.i("VivoCachedLocation", "--handleMessage " + msg.what);
            }
            switch (msg.what) {
                case 0:
                    VivoCachedLocation.this.trySendCached();
                    break;
                case 1:
                    VivoCachedLocation.this.registerListener();
                    break;
                case 2:
                    VivoCachedLocation.this.unregisterListener();
                    break;
                case 3:
                    VivoCachedLocation.this.handleSetRequest(msg);
                    break;
                case 4:
                    VivoCachedLocation.this.updateLocation((Location) msg.obj);
                    break;
                case 5:
                    VivoCachedLocation.this.startNavigating();
                    break;
                case 6:
                    VivoCachedLocation.this.stopNavigating();
                    break;
                case 7:
                    if (VivoCachedLocation.this.mIsNavigating) {
                        float cn0 = ((Float) msg.obj).floatValue();
                        if (VivoCachedLocation.D) {
                            VLog.d("VivoCachedLocation", "updateCn0:" + cn0);
                        }
                        VivoCachedLocation.this.mTop6Cn0 = cn0;
                        float[] fArr = VivoCachedLocation.this.mCn0;
                        VivoCachedLocation vivoCachedLocation = VivoCachedLocation.this;
                        int i = vivoCachedLocation.mCn0Counter;
                        vivoCachedLocation.mCn0Counter = i + 1;
                        fArr[i % 3] = cn0;
                        break;
                    }
                    break;
                case 8:
                    if (VivoCachedLocation.this.mPreStartGpsCallback != null && !VivoCachedLocation.this.mIsRequestingGps) {
                        VivoCachedLocation.this.mPreStartGpsCallback.startGps(true);
                        VivoCachedLocation.this.mHandler.sendEmptyMessageDelayed(9, 10000L);
                        VivoCachedLocation.this.mIsPreStartGps = true;
                        break;
                    }
                    break;
                case 9:
                    if (VivoCachedLocation.this.mPreStartGpsCallback != null && !VivoCachedLocation.this.mIsRequestingGps) {
                        VivoCachedLocation.this.mPreStartGpsCallback.startGps(false);
                        break;
                    }
                    break;
                case 10:
                    VivoCachedLocation.this.mContentChanging = false;
                    break;
                case 11:
                    VivoCachedLocation.this.scanSuccess();
                    break;
                case 12:
                    boolean enable = ((Boolean) msg.obj).booleanValue();
                    if (enable) {
                        VivoCachedLocation.this.assistWechatEnable();
                        break;
                    } else {
                        VivoCachedLocation.this.assistWechatDisable();
                        break;
                    }
            }
        }
    }

    private void appForeground() {
        findWechatUid();
        try {
            if (D) {
                VLog.d("VivoCachedLocation", "registerProcessObserver");
            }
            if (!this.mListenForeground) {
                ActivityManager.getService().registerVivoProcessObserver(this.mVivoProcessObserver, 5);
                this.mListenForeground = true;
            }
        } catch (Exception e) {
            VLog.e("VivoCachedLocation", "error registerProcessObserver " + e);
        }
        if (!this.mListenAssistContentSettings) {
            this.mAssistServiceEnable = Settings.Secure.getInt(this.mContext.getContentResolver(), "accessibility_enabled", 0) == 1;
            this.mAssistServices = Settings.Secure.getString(this.mContext.getContentResolver(), "enabled_accessibility_services");
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor("accessibility_enabled"), false, this.mAssistContentObserver);
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor("enabled_accessibility_services"), false, this.mAssistContentObserver);
            this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("minscreen_state_switch"), false, this.mMinSreenContentObserver);
            this.mListenAssistContentSettings = true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerListener() {
        if (this.mContext == null) {
            return;
        }
        this.mWifiManager = (WifiManager) this.mContext.getSystemService("wifi");
        if (this.mWifiScanReceiver == null) {
            this.mWifiScanReceiver = new BroadcastReceiver() { // from class: com.android.server.location.gnss.VivoCachedLocation.2
                @Override // android.content.BroadcastReceiver
                public void onReceive(Context c, Intent intent) {
                    boolean success = intent.getBooleanExtra("resultsUpdated", false);
                    if (success) {
                        VivoCachedLocation.this.mHandler.removeMessages(11);
                        VivoCachedLocation.this.mHandler.sendEmptyMessage(11);
                    }
                }
            };
        }
        if (!this.mListenWifiChanged) {
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction("android.net.wifi.SCAN_RESULTS");
            this.mContext.registerReceiver(this.mWifiScanReceiver, intentFilter, 2);
            this.mListenWifiChanged = true;
        }
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mStepCounterSensor = this.mSensorManager.getDefaultSensor(19);
        if (this.mStepCounterSensor != null && !this.mIsStepValid) {
            this.mIsStepValid = this.mSensorManager.registerListener(this.mSensorEventListener, this.mStepCounterSensor, 3, this.mHandler);
        }
        if (D) {
            VLog.d("VivoCachedLocation", "register counter sensor listener, succ:" + this.mIsStepValid);
        }
        if (!this.mListenContentSettings) {
            this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor("wx_request_gps"), false, this.mContentObserver);
            this.mListenContentSettings = true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unregisterListener() {
        if (this.mListenWifiChanged) {
            this.mContext.unregisterReceiver(this.mWifiScanReceiver);
            this.mListenWifiChanged = false;
        }
        if (this.mIsStepValid) {
            this.mSensorManager.unregisterListener(this.mSensorEventListener);
            this.mIsStepValid = false;
        }
        try {
            if (this.mListenForeground) {
                ActivityManager.getService().unregisterVivoProcessObserver(this.mVivoProcessObserver);
                this.mListenForeground = false;
            }
        } catch (Exception e) {
            VLog.e("VivoCachedLocation", "error unregisterProcessObserver " + e);
        }
        if (this.mListenContentSettings) {
            this.mContext.getContentResolver().unregisterContentObserver(this.mContentObserver);
            this.mListenContentSettings = false;
        }
        if (this.mListenAssistContentSettings) {
            this.mContext.getContentResolver().unregisterContentObserver(this.mAssistContentObserver);
            this.mContext.getContentResolver().unregisterContentObserver(this.mMinSreenContentObserver);
            this.mListenAssistContentSettings = false;
            Settings.Secure.putString(this.mContext.getContentResolver(), "enabled_accessibility_services", this.mAssistServices);
            Settings.Secure.putString(this.mContext.getContentResolver(), "accessibility_enabled", this.mAssistServiceEnable ? "1" : "0");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSetRequest(Message msg) {
        WorkSource source = (WorkSource) msg.obj;
        if (!this.mCachedLocationEnabled) {
            this.mInWhiteList = false;
            return;
        }
        if (msg.arg1 == 1) {
            this.mIsRequestingGps = true;
            this.mInWhiteList = false;
            if (this.mIsPreStartGps) {
                VivoGnssStatusProviderImpl.getInstance().reportStatus(true);
            }
            if (source == null || source.size() == 0) {
                return;
            }
            if (this.mPkgName.isEmpty()) {
                this.mPkgName = source.getName(0);
            }
            if (this.mWhiteList == null || this.mWhiteList.size() == 0) {
                this.mInWhiteList = true;
                return;
            }
            for (int i = 0; i < source.size() && !this.mInWhiteList; i++) {
                Iterator<String> it = this.mWhiteList.iterator();
                while (true) {
                    if (it.hasNext()) {
                        String whiteApp = it.next();
                        if (whiteApp.equals(source.getName(i))) {
                            this.mInWhiteList = true;
                            break;
                        }
                    }
                }
            }
            return;
        }
        this.mIsRequestingGps = false;
        this.mInWhiteList = false;
    }

    private boolean isCachedValid() {
        if (!this.mCachedLocationEnabled) {
            return false;
        }
        if (this.mLastGpsLocation == null) {
            if (D) {
                VLog.d("VivoCachedLocation", "last cached is null, skip");
            }
            return false;
        }
        if (getLastSpeed() > 8.0f) {
            if (D) {
                VLog.d("VivoCachedLocation", "speed's of cached location too fast, skip");
            }
            return false;
        }
        long timeDiff = System.currentTimeMillis() - this.mLastGpsLocation.getTime();
        if (timeDiff < 0 || timeDiff > TaskRGC.FLESH_TIME_THREDSHOLD) {
            if (D) {
                VLog.d("VivoCachedLocation", "cached location's date too old:" + timeDiff + ", skip");
            }
            return false;
        }
        this.mAccuracy = this.mLastGpsLocation.getAccuracy() + ((this.mCurrentStepCounts - this.mLastStepCounts) * STEP_LENGHT) + (getLastSpeed() * (timeDiff / 1000));
        if (D) {
            VLog.d("VivoCachedLocation", "accuracy:" + this.mAccuracy + " mCurrentStepCounts:" + this.mCurrentStepCounts + " mLastStepCounts:" + this.mLastStepCounts + " timeDiff:" + timeDiff);
        }
        if (this.mAccuracy > 100.0f) {
            if (D) {
                VLog.d("VivoCachedLocation", "accuracy:" + this.mAccuracy + ", skip");
            }
            return false;
        }
        if (this.mIsWifiListChanged) {
            if (D) {
                VLog.d("VivoCachedLocation", "wifi cond changed, skip");
            }
            return false;
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void trySendCached() {
        if (D) {
            VLog.d("VivoCachedLocation", "trySendCached, mIsGpsLocSuccess:" + this.mIsGpsLocSuccess + " mIsWifiLocSuccess:" + this.mIsWifiLocSuccess + " mTop6Cn0:" + this.mTop6Cn0 + " lastSpeed:" + getLastSpeed() + " mIsWifiListChanged:" + this.mIsWifiListChanged);
        }
        if (VivoLocConf.isSupportAutoTest) {
            if (this.mLastGpsLocation == null) {
                VLog.d("VivoCachedLocation", "last location is null, skip");
                return;
            }
        } else {
            if (this.mIsGpsLocSuccess) {
                if (D) {
                    VLog.d("VivoCachedLocation", "already have real gps loc, skip");
                    return;
                }
                return;
            }
            if (!isCachedValid()) {
                return;
            }
            if (this.mIsWifiLocSuccess && !betterThanWifi()) {
                return;
            }
            if (this.mTop6Cn0 > 30.0f) {
                if (D) {
                    VLog.d("VivoCachedLocation", "gps signal strong, skip");
                    return;
                }
                return;
            } else if (!this.mCachedLocationEnabled || !this.mInWhiteList) {
                if (D) {
                    VLog.d("VivoCachedLocation", "But,,,,do not use cached location, because mCachedLocationEnabled:" + this.mCachedLocationEnabled);
                    return;
                }
                return;
            }
        }
        Location location = new Location(this.mLastGpsLocation);
        location.setTime(System.currentTimeMillis());
        location.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
        location.setAccuracy(this.mAccuracy);
        location.setLongitude((Math.round(this.mLastGpsLocation.getLongitude() * 100000.0d) + (Math.random() * 10.0d)) / 100000.0d);
        location.setLatitude((Math.round(this.mLastGpsLocation.getLatitude() * 100000.0d) + (Math.random() * 10.0d)) / 100000.0d);
        location.setAltitude(location.getAltitude() + Math.random());
        location.setAccuracy(location.getAccuracy() + (((float) Math.random()) * 10.0f));
        location.setBearing((float) Math.random());
        location.setSpeed((float) Math.random());
        Bundle bundle = location.getExtras();
        if (bundle == null) {
            bundle = new Bundle();
            location.setExtras(bundle);
        }
        bundle.putBoolean("cc", true);
        bundle.putInt("meanCn0", bundle.getInt("meanCn0") + ((int) (Math.random() * 5.0d)));
        bundle.putInt("maxCn0", bundle.getInt("maxCn0") + ((int) (Math.random() * 5.0d)));
        if (this.mReportLocationCallback != null) {
            if (this.mLocType == 0) {
                this.mLocType = 3;
                this.mLocTTFF = System.currentTimeMillis() - this.mStartNavTime;
                if (this.mLastWifiLocation == null) {
                    this.mDistance = -1.0f;
                } else {
                    this.mDistance = this.mLastGpsLocation.distanceTo(this.mLastWifiLocation);
                }
            }
            this.mReportLocationCallback.reportLocation(location);
        }
        this.mHandler.sendEmptyMessageDelayed(0, this.mCachedLocationInteval);
    }

    public boolean betterThanWifi() {
        if (!isCachedValid()) {
            if (this.mLocType == 0) {
                this.mLocType = 2;
                this.mLocTTFF = System.currentTimeMillis() - this.mStartNavTime;
                if (this.mLastGpsLocation == null || this.mLastWifiLocation == null) {
                    this.mDistance = -1.0f;
                } else {
                    this.mDistance = this.mLastGpsLocation.distanceTo(this.mLastWifiLocation);
                }
            }
            return false;
        }
        if (this.mLastWifiLocation == null) {
            return true;
        }
        float distance = this.mLastGpsLocation.distanceTo(this.mLastWifiLocation);
        if (D) {
            VLog.d("VivoCachedLocation", "cached gps distance to wifi is:" + distance);
        }
        if (distance >= 150.0f) {
            return true;
        }
        if (this.mLocType == 0) {
            this.mLocType = 2;
            this.mLocTTFF = System.currentTimeMillis() - this.mStartNavTime;
            this.mDistance = distance;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateLocation(Location location) {
        if (D) {
            VLog.d("VivoCachedLocation", "updateLocation, mCachedLocationEnabled:" + this.mCachedLocationEnabled + " " + location.toString());
        }
        Bundle bundle = location.getExtras();
        if (bundle == null) {
            VLog.w("VivoCachedLocation", "loc has no extra.");
            return;
        }
        if (bundle.getString("vivoUid") == null && bundle.getString(QoSConstants.BUNDLE_KEY_COMPILE_SOURCE) == null) {
            if (!this.mIsGpsLocSuccess) {
                this.mIsGpsLocSuccess = true;
                this.mSpeedCounts = 0;
            }
            if (this.mLocType == 0) {
                this.mLocType = 1;
                this.mLocTTFF = System.currentTimeMillis() - this.mStartNavTime;
            }
            float[] fArr = this.mSpeeds;
            int i = this.mSpeedCounts;
            this.mSpeedCounts = i + 1;
            fArr[i % 5] = location.getSpeed();
            this.mLastStepCounts = this.mCurrentStepCounts;
            this.mLastScanResults = this.mCurrentScanResults;
            this.mIsWifiListChanged = false;
            this.mLastGpsLocation = new Location(location);
            return;
        }
        if ("wf".equals(bundle.getString("netType")) || "-1".equals(bundle.getString("reType"))) {
            this.mIsWifiLocSuccess = true;
            this.mLastWifiLocation = new Location(location);
        } else if ("cl".equals(bundle.getString("netType")) || "3".equals(bundle.getString("reType"))) {
            this.mLastCellLocation = new Location(location);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startNavigating() {
        this.mIsNavigating = true;
        this.mIsGpsLocSuccess = false;
        this.mIsWifiLocSuccess = false;
        this.mStartNavTime = System.currentTimeMillis();
        if (this.mCurrentStepCounts == -1) {
            this.mCurrentStepCounts = 0;
        }
        this.mHandler.sendEmptyMessageDelayed(0, this.mCachedLocationTTFF);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopNavigating() {
        saveVcodeCachedLoc();
        this.mLocType = 0;
        this.mLocTTFF = 0L;
        this.mStartNavTime = 0L;
        this.mIsNavigating = false;
        this.mIsGpsLocSuccess = false;
        this.mIsWifiLocSuccess = false;
        this.mTop6Cn0 = 0.0f;
        this.mCn0Counter = 0;
        this.mHandler.removeMessages(0);
    }

    private float getLastSpeed() {
        float speed = getAverageFromArray(this.mSpeeds, this.mSpeedCounts, 5);
        if (D) {
            VLog.d("VivoCachedLocation", "getLastSpeed: " + speed);
        }
        return speed;
    }

    private float getAverageFromArray(float[] array, int num, int maxNum) {
        String arr = "array:";
        for (int i = 0; i < maxNum; i++) {
            arr = arr + array[i] + ";";
        }
        if (D) {
            VLog.d("VivoCachedLocation", "getAverageFromArray, " + arr);
        }
        if (num == 0) {
            return 0.0f;
        }
        if (num < maxNum) {
            float average = 0.0f;
            for (int i2 = 0; i2 < num; i2++) {
                average += array[i2];
            }
            return average / num;
        }
        float average2 = 0.0f;
        for (int i3 = 0; i3 < maxNum; i3++) {
            average2 += array[i3];
        }
        return average2 / maxNum;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void scanSuccess() {
        this.mCurrentScanResults = this.mWifiManager.getScanResults();
        this.mWifiCount = this.mCurrentScanResults.size();
        if (D) {
            VLog.d("VivoCachedLocation", "getScanResults num: " + this.mWifiCount);
        }
        Collections.sort(this.mCurrentScanResults, new Comparator<ScanResult>() { // from class: com.android.server.location.gnss.VivoCachedLocation.3
            @Override // java.util.Comparator
            public int compare(ScanResult u1, ScanResult u2) {
                int diff = u2.level - u1.level;
                if (diff > 0) {
                    return 1;
                }
                if (diff < 0) {
                    return -1;
                }
                return 0;
            }
        });
        int lastSize = this.mLastScanResults.size() > this.mMaxWifiCompNum ? this.mMaxWifiCompNum : this.mLastScanResults.size();
        int newSize = this.mCurrentScanResults.size() > this.mMaxWifiCompNum ? this.mMaxWifiCompNum : this.mCurrentScanResults.size();
        int countSame = 0;
        for (int i = 0; i < lastSize; i++) {
            String bssid = this.mLastScanResults.get(i).BSSID;
            if (bssid != null) {
                int j = 0;
                while (true) {
                    if (j >= newSize) {
                        break;
                    }
                    if (!bssid.equals(this.mCurrentScanResults.get(j).BSSID)) {
                        j++;
                    } else {
                        countSame++;
                        break;
                    }
                }
            }
        }
        if (D) {
            VLog.d("VivoCachedLocation", "same count: " + countSame + " current:" + this.mCurrentScanResults.size() + " last:" + this.mLastScanResults.size());
        }
        boolean z = false;
        if (lastSize < 5 && newSize < 5) {
            this.mIsWifiListChanged = false;
            return;
        }
        if ((lastSize >= 5 && newSize < 5) || (lastSize < 5 && newSize >= 5)) {
            this.mIsWifiListChanged = true;
            return;
        }
        if (countSame * 2 < (lastSize + newSize) * (1.0f - this.mWifiDiffRate)) {
            z = true;
        }
        this.mIsWifiListChanged = z;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void findWechatUid() {
        try {
            this.mWechatUid = this.mContext.getPackageManager().getPackageInfo("com.tencent.mm", 0).applicationInfo.uid;
            if (D) {
                VLog.d("VivoCachedLocation", "wechat uid:" + this.mWechatUid);
            }
        } catch (Exception e) {
            if (D) {
                VLog.e("VivoCachedLocation", e.toString());
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void assistWechatEnable() {
        if (!this.mWeChatEnabled) {
            return;
        }
        boolean minScreenEnable = Settings.System.getInt(this.mContext.getContentResolver(), "minscreen_state_switch", 0) == 1;
        if (D) {
            VLog.d("VivoCachedLocation", "enable AutoTestService Accessibility, ori enable:" + this.mAssistServiceEnable + " ori pkg:" + this.mAssistServices + " minScreenEnable:" + minScreenEnable);
        }
        if (minScreenEnable) {
            return;
        }
        this.mHandler.removeMessages(10);
        this.mContentChanging = true;
        if (!this.mAssistServiceEnable) {
            Settings.Secure.putString(this.mContext.getContentResolver(), "accessibility_enabled", "1");
        }
        if (this.mAssistServices == null || !this.mAssistServices.contains("com.vivo.dr")) {
            String newPackageNames = (this.mAssistServices == null || this.mAssistServices.isEmpty()) ? "com.vivo.dr/.WXAssistService" : this.mAssistServices + ":com.vivo.dr/.WXAssistService";
            Settings.Secure.putString(this.mContext.getContentResolver(), "enabled_accessibility_services", newPackageNames);
        }
        this.mHandler.sendEmptyMessageDelayed(10, VivoNetEvolve.RETRY_INTERVAL_UNIT);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void assistWechatDisable() {
        this.mHandler.removeMessages(10);
        this.mContentChanging = true;
        boolean enable = Settings.Secure.getInt(this.mContext.getContentResolver(), "accessibility_enabled", 0) == 1;
        String packageNames = Settings.Secure.getString(this.mContext.getContentResolver(), "enabled_accessibility_services");
        if (D) {
            VLog.d("VivoCachedLocation", "disable AutoTestService Accessibility, cur enable:" + enable + " cur pkg:" + packageNames);
        }
        String services = this.mAssistServices == null ? "" : this.mAssistServices;
        if (!services.equals(packageNames)) {
            Settings.Secure.putString(this.mContext.getContentResolver(), "enabled_accessibility_services", services);
        }
        if (!this.mAssistServiceEnable && enable) {
            Settings.Secure.putString(this.mContext.getContentResolver(), "accessibility_enabled", "0");
        }
        this.mHandler.sendEmptyMessageDelayed(10, VivoNetEvolve.RETRY_INTERVAL_UNIT);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void mContentObserverOnChange(boolean selfChange) {
        int enable = Settings.Global.getInt(this.mContext.getContentResolver(), "wx_request_gps", 0);
        if (D) {
            VLog.d("VivoCachedLocation", "registerForGpsToggle enable " + enable);
        }
        if (enable != 0 && 1 == enable) {
            needToStartGps();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void assistContentObserverOnChange(boolean selfChange) {
        boolean enable = Settings.Secure.getInt(this.mContext.getContentResolver(), "accessibility_enabled", 0) == 1;
        String packageNames = Settings.Secure.getString(this.mContext.getContentResolver(), "enabled_accessibility_services");
        if (D) {
            VLog.d("VivoCachedLocation", "registerForAssistToggle enable " + enable + " packageNames" + packageNames);
        }
        if (!this.mContentChanging) {
            if (D) {
                VLog.d("VivoCachedLocation", "update assist service status.");
            }
            if (packageNames == null) {
                packageNames = "";
            } else if (packageNames.contains(":com.vivo.dr/.WXAssistService")) {
                packageNames = packageNames.replace(":com.vivo.dr/.WXAssistService", "");
            } else if (packageNames.contains("com.vivo.dr/.WXAssistService:")) {
                packageNames = packageNames.replace("com.vivo.dr/.WXAssistService:", "");
            } else if (packageNames.equals("com.vivo.dr/.WXAssistService")) {
                packageNames = "";
                enable = false;
            }
            this.mAssistServiceEnable = enable;
            this.mAssistServices = packageNames;
        }
    }

    private void needToStartGps() {
        boolean needAssist = false;
        int stepIncrease = this.mCurrentStepCounts - this.mLastStepCounts;
        if (this.mCurrentStepCounts == -1 || stepIncrease > 100) {
            needAssist = true;
        }
        long timeIncrease = System.currentTimeMillis() - this.mLastPreRequestGpsTime;
        if (timeIncrease < TaskRGC.FLESH_TIME_THREDSHOLD) {
            needAssist = false;
        }
        boolean cachedValid = isCachedValid();
        if (cachedValid) {
            needAssist = false;
        }
        saveVcodePreStart(needAssist, cachedValid, timeIncrease, stepIncrease);
        if (VivoLocConf.isSupportAutoTest) {
            needAssist = true;
        }
        if (D) {
            VLog.d("VivoCachedLocation", "pre start gps : " + needAssist);
        }
        if (needAssist) {
            if (D) {
                VLog.d("VivoCachedLocation", "start gps" + needAssist);
            }
            this.mLastPreRequestGpsTime = System.currentTimeMillis();
            this.mHandler.sendEmptyMessage(8);
        }
    }

    private void saveVcodePreStart(boolean preReq, boolean cachedValid, long lastReqTimeDiff, int stepCount) {
        if (!this.mCachedLocationEnabled || !this.mVCodeEnable || System.currentTimeMillis() - this.mLastVcodePreStartTime < TaskRGC.FLESH_TIME_THREDSHOLD) {
            return;
        }
        this.mLastVcodePreStartTime = System.currentTimeMillis();
        HashMap<String, String> params = new HashMap<>(3);
        params.put("uuid", UUID.randomUUID().toString());
        params.put("preReq", preReq ? "1" : "0");
        params.put("cachedValid", cachedValid ? "1" : "0");
        params.put("lastReqTimeDiff", String.valueOf(lastReqTimeDiff));
        params.put("stepCount", String.valueOf(stepCount));
        if (D) {
            VLog.d("VivoCachedLocation", "vcode:F500|10016 " + params);
        }
        EventTransfer.getInstance().singleEvent("F500", "F500|10016", System.currentTimeMillis(), 0L, params);
        VivoLocationDebugPanel.getInstance().reportVCode("F500|10016", params);
    }

    private void saveVcodeCachedLoc() {
        if (!this.mCachedLocationEnabled || !this.mVCodeEnable || System.currentTimeMillis() - this.mLastVcodeCachedLocTime < TaskRGC.FLESH_TIME_THREDSHOLD) {
            return;
        }
        this.mLastVcodeCachedLocTime = System.currentTimeMillis();
        if (this.mPkgName.isEmpty()) {
            this.mPkgName = "CachedLocation";
        }
        HashMap<String, String> params = new HashMap<>(3);
        params.put("uuid", UUID.randomUUID().toString());
        params.put("wifiCnt", String.valueOf(this.mWifiCount));
        params.put("cn0", String.format("%.3f", Float.valueOf(getAverageFromArray(this.mCn0, this.mCn0Counter, 3))));
        params.put("distance", String.format("%.3f", Float.valueOf(this.mDistance)));
        params.put("locType", String.valueOf(this.mLocType));
        params.put("locTtffTime", String.valueOf(this.mLocTTFF));
        params.put(VBoostConstants.BUNDLE_KEY_PKG_NAME, this.mPkgName);
        if (D) {
            VLog.d("VivoCachedLocation", "vcode:F500|10017 " + params);
        }
        EventTransfer.getInstance().singleEvent("F500", "F500|10017", System.currentTimeMillis(), 0L, params);
        VivoLocationDebugPanel.getInstance().reportVCode("F500|10017", params);
        this.mPkgName = "";
    }

    public String locTypeToString(int locType) {
        switch (locType) {
            case 0:
                return "None";
            case 1:
                return "gps";
            case 2:
                return "wifi";
            case 3:
                return "cached";
            default:
                return "unkown";
        }
    }

    public String getDebugString() {
        StringBuffer sbuf = new StringBuffer();
        sbuf.append("mCachedLocationEnabled:").append(this.mCachedLocationEnabled).append("\n");
        sbuf.append("isCachedValid:").append(isCachedValid()).append("\n");
        sbuf.append("提前打开GPS:").append(this.mIsPreStartGps).append("\n");
        sbuf.append("GPS定位成功:").append(this.mIsGpsLocSuccess).append("\n");
        if (this.mIsGpsLocSuccess) {
            sbuf.append("GPS loc Age:").append(System.currentTimeMillis() - this.mLastGpsLocation.getTime()).append("\n");
        }
        sbuf.append("Wifi定位成功:").append(this.mIsWifiLocSuccess).append("\n");
        sbuf.append("上报位置类型:").append(locTypeToString(this.mLocType)).append("\n");
        sbuf.append("Last Speed:").append(getLastSpeed()).append("\n");
        sbuf.append("Step Count:").append(this.mCurrentStepCounts - this.mLastStepCounts).append("\n");
        sbuf.append("mIsWifiListChanged:").append(this.mIsWifiListChanged).append("  wifi count:").append(this.mCurrentScanResults.size()).append("\n");
        return sbuf.toString();
    }
}
