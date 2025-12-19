package com.android.server.location;

import android.app.AppOpsManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.location.Location;
import android.location.VIVORsaForLocation;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.PowerManager;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import com.android.server.am.frozen.FrozenUtils;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.android.server.location.VivoIVgnssService;
import com.android.server.location.VivoIVgnssService.ApScanWifiResult;
import com.android.server.location.VivoIVgnssService.GeofencePoint;
import com.android.server.location.VivoIVgnssService.GeofenceWifiList;
import com.android.server.location.VivoLocConf;
import com.android.server.location.VivoLocationDebugPanel;
import com.android.server.location.sdk.IVivoLocationDramManagerCallback;
import com.android.server.location.sdk.IVivoLocationGeofenceCallback;
import com.android.server.location.sdk.IVivoLocationGeofenceListenerCallback;
import com.android.server.location.vcode.TaskLowPowerEngine;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class VivoLowPowerGeofenceManager {
    private static final int AP_LOC_TYPE_CELL = 2;
    private static final int AP_LOC_TYPE_GPS = 0;
    private static final int AP_LOC_TYPE_WIFI = 1;
    private static final int MAX_WIFI_COUNT = 50;
    private static final int MSG_SEND_AP_LOC = 0;
    private static final int MSG_SEND_AP_SCAN_RESULT = 1;
    private static final int MSG_UPDATE_AP_STATE_ENABLE = 3;
    private static final int MSG_UPDATE_P2P_ENABLE = 4;
    private static final int MSG_UPDATE_WIFI_CONN_STATUS = 2;
    private static final String PROP_LOC_DEBUG = "persist.sys.vivo.location.debug";
    private static final String PROP_LOW_POWER_ENGINE_SUPPORT = "persist.sys.vivo.location.lowpower.support";
    private static final int SCAN_ENABLE_FLAG_AIE_DISABLE = 8;
    private static final int SCAN_ENABLE_FLAG_AP_ENABLED = 64;
    private static final int SCAN_ENABLE_FLAG_BATERY_LOW = 1;
    private static final int SCAN_ENABLE_FLAG_NONE = 0;
    private static final int SCAN_ENABLE_FLAG_P2P_ENABLE = 128;
    private static final int SCAN_ENABLE_FLAG_SAVE_POWER_MODE = 2;
    private static final int SCAN_ENABLE_FLAG_SUPER_SAVE_POWER_MODE = 4;
    private static final int SCAN_ENABLE_FLAG_SUPPORT_5G = 32;
    private static final int SCAN_ENABLE_FLAG_WIFI_CONNECTED = 16;
    private static final String TAG = "vivo_fence";
    private static final long WAKELOCK_TIMEOUT_MS = 30000;
    private static VivoLowPowerGeofenceManager sInstance;
    private AppOpsManager mAppOps;
    private Context mContext;
    private String mDramStatus;
    private Location mLastAPLocation;
    private int mLastAPLocationProvider;
    private List<ScanResult> mLastScanResults;
    private final PowerManager.WakeLock mWakeLock;
    public static boolean D = true;
    private static VivoLocationLogger VLog = VivoLocationLogger.getInstance();
    private int mCurrentScanEnableFlag = 0;
    public int mCurrentScpStatus = 1;
    private int mScpResetCnt = 0;
    private int mGlobalFenceIndex = 0;
    public List<CycleFenceRequest> mCycleFenceRequestList = new ArrayList();
    public List<PolygonFenceRequest> mPolygonFenceRequestList = new ArrayList();
    public List<WifiFenceRequest> mWifiFenceRequestList = new ArrayList();
    private IVivoLocationDramManagerCallback mAieCallback = null;
    private VivoGnssLocationProviderExtCallback mReportLocCallback = null;
    private boolean mLowPowerAlwaysOnEnable = false;
    private boolean mLowPowerEnable = false;
    private List<String> mLowPowerClients = new ArrayList();
    private int mScanInterval = 0;
    private boolean mStaticDetect = false;
    private List<String> mLowPowerLocWhitelist = new ArrayList();
    private boolean mScpReportLocationEnable = false;
    private IVivoLocationGeofenceCallback mAlwayOnCallback = new IVivoLocationGeofenceCallback.Stub() { // from class: com.android.server.location.VivoLowPowerGeofenceManager.1
        @Override // com.android.server.location.sdk.IVivoLocationGeofenceCallback
        public void onGeofenceChange(String id, int state, double lat, double lng, IVivoLocationGeofenceListenerCallback onCompleteCallback) throws RemoteException {
            VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "always on callback received geofence:" + state);
        }

        @Override // com.android.server.location.sdk.IVivoLocationGeofenceCallback
        public void onWifiFenceChange(String id, List<String> matchWifiLists, IVivoLocationGeofenceListenerCallback onCompleteCallback) throws RemoteException {
            VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "always on callback received wifi:" + matchWifiLists.size());
        }
    };
    private boolean mStartEnvListener = false;
    private BroadcastReceiver mWifiScanReceiver = null;
    private boolean mListenWifiChanged = false;
    private WifiManager mWifiManager = null;
    private BroadcastReceiver mVivoLPLocBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.location.VivoLowPowerGeofenceManager.3
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action.equals("android.intent.action.BATTERY_CHANGED")) {
                intent.getIntExtra(MTKMFRCController.CALLBACK_TAG_STATUS, 0);
                intent.getIntExtra("plugged", 0);
                int batteryLevel = intent.getIntExtra("level", 0);
                intent.getIntExtra("scale", 0);
                intent.getIntExtra("temperature", 0);
                if (batteryLevel < 15) {
                    if ((VivoLowPowerGeofenceManager.this.mCurrentScanEnableFlag & 1) == 0) {
                        VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "battery level low, disable scp wifi scan.");
                        VivoLowPowerGeofenceManager.this.mCurrentScanEnableFlag |= 1;
                        VivoLowPowerGeofenceManager.this.setScpScanEnableStatus(VivoLowPowerGeofenceManager.this.mCurrentScanEnableFlag);
                        return;
                    }
                    return;
                }
                if ((VivoLowPowerGeofenceManager.this.mCurrentScanEnableFlag & 1) == 1) {
                    VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "battery level not low, enable scp wifi scan.");
                    VivoLowPowerGeofenceManager.this.mCurrentScanEnableFlag &= -2;
                    VivoLowPowerGeofenceManager.this.setScpScanEnableStatus(VivoLowPowerGeofenceManager.this.mCurrentScanEnableFlag);
                    return;
                }
                return;
            }
            if (action.equals("vivo.intent.action.LOW_POWER_DEBUG_CMD") && SystemProperties.get(VivoLowPowerGeofenceManager.PROP_LOC_DEBUG, "").equals("1")) {
                int cmd = intent.getIntExtra("cmd", 0);
                VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "received debug cmd:" + cmd);
                VivoLowPowerGeofenceManager.this.getGnss();
                if (VivoLowPowerGeofenceManager.this.mGnss.isEnable()) {
                    try {
                        VivoLowPowerGeofenceManager.this.mGnss.setDebugCmd(cmd);
                    } catch (Exception e) {
                        VivoLowPowerGeofenceManager.VLog.e(VivoLowPowerGeofenceManager.TAG, e.toString());
                    }
                }
            }
        }
    };
    private boolean mBroadcastReceiverRegisted = false;
    private Handler mHandler = new LowPowerWorkerHandler(VivoLocThread.getInstance().getLowPowerLooper());
    ContentObserver mContentObserver = new ContentObserver(this.mHandler) { // from class: com.android.server.location.VivoLowPowerGeofenceManager.5
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            int type = Settings.System.getInt(VivoLowPowerGeofenceManager.this.mContext.getContentResolver(), "power_save_type", 0);
            if (VivoLowPowerGeofenceManager.D) {
                VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "powersavemode change type " + type);
            }
            if (2 == type) {
                if ((VivoLowPowerGeofenceManager.this.mCurrentScanEnableFlag & 2) == 0) {
                    VivoLowPowerGeofenceManager vivoLowPowerGeofenceManager = VivoLowPowerGeofenceManager.this;
                    vivoLowPowerGeofenceManager.mCurrentScanEnableFlag = 2 | vivoLowPowerGeofenceManager.mCurrentScanEnableFlag;
                    VivoLowPowerGeofenceManager.this.setScpScanEnableStatus(VivoLowPowerGeofenceManager.this.mCurrentScanEnableFlag);
                    return;
                }
                return;
            }
            if (3 != type) {
                if ((VivoLowPowerGeofenceManager.this.mCurrentScanEnableFlag & 2) == 2 || (VivoLowPowerGeofenceManager.this.mCurrentScanEnableFlag & 4) == 4) {
                    VivoLowPowerGeofenceManager.this.mCurrentScanEnableFlag &= -3;
                    VivoLowPowerGeofenceManager.this.mCurrentScanEnableFlag &= -5;
                    VivoLowPowerGeofenceManager.this.setScpScanEnableStatus(VivoLowPowerGeofenceManager.this.mCurrentScanEnableFlag);
                    return;
                }
                return;
            }
            if ((VivoLowPowerGeofenceManager.this.mCurrentScanEnableFlag & 4) == 0) {
                VivoLowPowerGeofenceManager.this.mCurrentScanEnableFlag |= 4;
                VivoLowPowerGeofenceManager.this.setScpScanEnableStatus(VivoLowPowerGeofenceManager.this.mCurrentScanEnableFlag);
            }
        }
    };
    private boolean mListenContentSettings = false;
    Runnable mSetEncryptInfoRunnable = new Runnable() { // from class: com.android.server.location.VivoLowPowerGeofenceManager.6
        @Override // java.lang.Runnable
        public void run() {
            double lat = VIVORsaForLocation.getInstance().getInitLat();
            double lng = VIVORsaForLocation.getInstance().getInitLng();
            if ((lat == 0.0d && lng == 0.0d) || !VivoLowPowerGeofenceManager.this.mGnss.isEnable()) {
                VivoLowPowerGeofenceManager.this.mHandler.postDelayed(this, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
            } else {
                VivoLowPowerGeofenceManager.VLog.i(VivoLowPowerGeofenceManager.TAG, "set loc encrypt info to hal.");
                VivoLowPowerGeofenceManager.this.mGnss.setInitialEncryptLocation(lat, lng);
            }
        }
    };
    private VivoIVgnssService mGnss = VivoIVgnssService.getInstance();

    public interface VivoGnssLocationProviderExtCallback {
        void reportScpLocation(Location location);
    }

    private static class ListenerCallbackReceiver extends IVivoLocationGeofenceListenerCallback.Stub {
        private ListenerCallbackReceiver() {
        }

        @Override // com.android.server.location.sdk.IVivoLocationGeofenceListenerCallback
        public void sendResult(Bundle data) {
            VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "report to listener finished.");
        }
    }

    abstract class FenceRequest implements IBinder.DeathRecipient {
        public final int mUid = Binder.getCallingUid();
        public final int mPid = Binder.getCallingPid();

        public abstract void register();

        public abstract void remove();

        public FenceRequest() {
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            try {
                VivoLowPowerGeofenceManager.VLog.e(VivoLowPowerGeofenceManager.TAG, "binderDied, remove registration");
                remove();
            } catch (RuntimeException e) {
                throw new AssertionError(e);
            }
        }

        public boolean isEnable() {
            return VivoLowPowerGeofenceManager.this.isLowPowerEnableForClient(this.mUid);
        }
    }

    class CycleFenceRequest extends FenceRequest {
        IVivoLocationGeofenceCallback callback;
        public long expiration;
        public String id;
        public int index;
        public double latitude;
        public double longitude;
        ListenerCallbackReceiver mListenerCallbackReceiver;
        public float radius;

        public CycleFenceRequest(double lat, double lng, float radius, long expiration, String id, IVivoLocationGeofenceCallback callback) {
            super();
            int i = VivoLowPowerGeofenceManager.this.mGlobalFenceIndex;
            VivoLowPowerGeofenceManager.this.mGlobalFenceIndex = i + 1;
            this.index = i;
            this.id = id;
            this.latitude = lat;
            this.longitude = lng;
            this.radius = radius;
            this.expiration = expiration;
            this.callback = callback;
            this.mListenerCallbackReceiver = new ListenerCallbackReceiver();
            VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "new CycleFenceRequest, index:" + this.index + " id:" + this.id + " uid:" + this.mUid);
        }

        @Override // com.android.server.location.VivoLowPowerGeofenceManager.FenceRequest
        public void register() throws RemoteException {
            VivoLowPowerGeofenceManager.this.mCycleFenceRequestList.add(this);
            IBinder binder = this.callback.asBinder();
            try {
                binder.linkToDeath(this, 0);
            } catch (RemoteException e) {
                remove();
            }
        }

        @Override // com.android.server.location.VivoLowPowerGeofenceManager.FenceRequest
        public void remove() {
            VivoLowPowerGeofenceManager.this.mCycleFenceRequestList.remove(this);
        }

        public void reportGeofence(int state, double lat, double lng) {
            VivoLowPowerGeofenceManager.this.mWakeLock.acquire(30000L);
            try {
                this.callback.onGeofenceChange(this.id, state, lat, lng, this.mListenerCallbackReceiver);
            } catch (RemoteException e) {
                VivoLowPowerGeofenceManager.this.mCycleFenceRequestList.remove(this);
            }
            VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "report fence finished.");
            VivoLowPowerGeofenceManager.this.mWakeLock.release();
        }

        public VivoIVgnssService.GeofencePoint getHalObject() {
            VivoIVgnssService vivoIVgnssService = VivoLowPowerGeofenceManager.this.mGnss;
            Objects.requireNonNull(vivoIVgnssService);
            VivoIVgnssService.GeofencePoint object = vivoIVgnssService.new GeofencePoint();
            object.id = this.index;
            object.lat = this.latitude;
            object.lng = this.longitude;
            object.radius = this.radius;
            return object;
        }

        public String toString() {
            return "CycleFenceRequest, id:" + this.id + " radius:" + this.radius + " expiration:" + this.expiration;
        }
    }

    class PolygonFenceRequest extends FenceRequest {
        IVivoLocationGeofenceCallback callback;
        public long expiration;
        public String id;
        public int index;
        public double latitude;
        public double longitude;
        ListenerCallbackReceiver mListenerCallbackReceiver;
        public float radius;

        public PolygonFenceRequest(double lat, double lng, float radius, long expiration, String id, IVivoLocationGeofenceCallback callback) {
            super();
            int i = VivoLowPowerGeofenceManager.this.mGlobalFenceIndex;
            VivoLowPowerGeofenceManager.this.mGlobalFenceIndex = i + 1;
            this.index = i;
            this.id = id;
            this.latitude = lat;
            this.longitude = lng;
            this.radius = radius;
            this.expiration = expiration;
            this.callback = callback;
            this.mListenerCallbackReceiver = new ListenerCallbackReceiver();
            VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "new PolygonFenceRequest, index:" + this.index + " id:" + this.id + " uid:" + this.mUid);
        }

        @Override // com.android.server.location.VivoLowPowerGeofenceManager.FenceRequest
        public void register() throws RemoteException {
            VivoLowPowerGeofenceManager.this.mPolygonFenceRequestList.add(this);
            IBinder binder = this.callback.asBinder();
            try {
                binder.linkToDeath(this, 0);
            } catch (RemoteException e) {
                remove();
            }
        }

        @Override // com.android.server.location.VivoLowPowerGeofenceManager.FenceRequest
        public void remove() {
            VivoLowPowerGeofenceManager.this.mPolygonFenceRequestList.remove(this);
        }

        public void reportGeofence(int state, double lat, double lng) {
            VivoLowPowerGeofenceManager.this.mWakeLock.acquire(30000L);
            try {
                this.callback.onGeofenceChange(this.id, state, lat, lng, this.mListenerCallbackReceiver);
            } catch (RemoteException e) {
                VivoLowPowerGeofenceManager.this.mPolygonFenceRequestList.remove(this);
            }
            VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "report fence finished.");
            VivoLowPowerGeofenceManager.this.mWakeLock.release();
        }

        public String toString() {
            return "PolygonFenceRequest, id:" + this.id + " radius:" + this.radius + " expiration:" + this.expiration;
        }
    }

    class WifiFenceRequest extends FenceRequest {
        public List<String> bssids;
        IVivoLocationGeofenceCallback callback;
        public long expiration;
        public String id;
        public int index;
        public int[] level;
        ListenerCallbackReceiver mListenerCallbackReceiver;

        public WifiFenceRequest(List<String> bssids, int[] level, long expiration, String id, IVivoLocationGeofenceCallback callback) {
            super();
            int i = VivoLowPowerGeofenceManager.this.mGlobalFenceIndex;
            VivoLowPowerGeofenceManager.this.mGlobalFenceIndex = i + 1;
            this.index = i;
            this.id = id;
            this.bssids = bssids;
            this.level = level;
            this.expiration = expiration;
            this.callback = callback;
            this.mListenerCallbackReceiver = new ListenerCallbackReceiver();
            VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "new WifiFenceRequest, index:" + this.index + " id:" + this.id + " uid:" + this.mUid);
        }

        @Override // com.android.server.location.VivoLowPowerGeofenceManager.FenceRequest
        public void register() throws RemoteException {
            VivoLowPowerGeofenceManager.this.mWifiFenceRequestList.add(this);
            IBinder binder = this.callback.asBinder();
            try {
                binder.linkToDeath(this, 0);
            } catch (RemoteException e) {
                remove();
            }
        }

        @Override // com.android.server.location.VivoLowPowerGeofenceManager.FenceRequest
        public void remove() {
            VivoLowPowerGeofenceManager.this.mWifiFenceRequestList.remove(this);
        }

        public VivoIVgnssService.GeofenceWifiList getHalObject() {
            VivoIVgnssService vivoIVgnssService = VivoLowPowerGeofenceManager.this.mGnss;
            Objects.requireNonNull(vivoIVgnssService);
            VivoIVgnssService.GeofenceWifiList object = vivoIVgnssService.new GeofenceWifiList();
            object.id = this.index;
            object.count = this.bssids.size() > 50 ? 50 : this.bssids.size();
            object.level = new int[64];
            object.wifiLists = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, 64, 6);
            int i = 0;
            while (i < this.bssids.size() && i < 50) {
                String bssid = this.bssids.get(i);
                String bssidInt = "";
                String[] bssidArray = bssid.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                for (int j = 0; j < 6; j++) {
                    object.wifiLists[i][j] = Integer.valueOf(bssidArray[j], 16).intValue();
                    bssidInt = bssidInt + object.wifiLists[i][j];
                }
                object.level[i] = i < this.level.length ? this.level[i] : 0;
                i++;
            }
            return object;
        }

        public void reportGeofence(ArrayList<String> wifiLists) {
            VivoLowPowerGeofenceManager.this.mWakeLock.acquire(30000L);
            try {
                this.callback.onWifiFenceChange(this.id, wifiLists, this.mListenerCallbackReceiver);
            } catch (RemoteException e) {
                VivoLowPowerGeofenceManager.this.mWifiFenceRequestList.remove(this);
            }
            VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "report fence finished.");
            VivoLowPowerGeofenceManager.this.mWakeLock.release();
        }

        public String toString() {
            return "WifiFenceRequest, id:" + this.id + " expiration:" + this.expiration;
        }
    }

    public static synchronized VivoLowPowerGeofenceManager getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new VivoLowPowerGeofenceManager(context);
        }
        return sInstance;
    }

    private VivoLowPowerGeofenceManager(Context context) throws RemoteException {
        this.mDramStatus = "";
        this.mContext = context;
        VivoLocationDebugPanel.getInstance().addDebugStringCallback("Vivo LowPower Engine", new VivoLocationDebugPanel.DebugStringCallback() { // from class: com.android.server.location.VivoLowPowerGeofenceManager$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocationDebugPanel.DebugStringCallback
            public final String getDebugString() {
                return this.f$0.getDebugString();
            }
        });
        VivoLocConf.getInstance().registerListener(VivoLocConf.LOW_POWER_ENGINE_CONFIG, new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.VivoLowPowerGeofenceManager$$ExternalSyntheticLambda1
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) throws RemoteException {
                this.f$0.parseLowPowerConfig(contentValuesList);
            }
        });
        initDefaultConfig();
        TaskLowPowerEngine.getInstance().setReportVCodeCallback(new TaskLowPowerEngine.ReportVCodeInterface() { // from class: com.android.server.location.VivoLowPowerGeofenceManager$$ExternalSyntheticLambda2
            @Override // com.android.server.location.vcode.TaskLowPowerEngine.ReportVCodeInterface
            public final void requestReportVCode() {
                this.f$0.requestReportVCode();
            }
        });
        this.mWakeLock = ((PowerManager) Objects.requireNonNull((PowerManager) this.mContext.getSystemService(PowerManager.class))).newWakeLock(1, TAG);
        this.mDramStatus = "boot_not_init";
        this.mAppOps = (AppOpsManager) Objects.requireNonNull((AppOpsManager) this.mContext.getSystemService(AppOpsManager.class));
    }

    private void initDefaultConfig() throws RemoteException {
        VLog.d(TAG, "initDefaultConfig");
        this.mLowPowerClients.clear();
        this.mLowPowerClients.add("com.vivo.aiengine");
        this.mLowPowerClients.add("com.android.nfc");
        this.mLowPowerClients.add("system");
        if (SystemProperties.get(PROP_LOC_DEBUG, "").equals("1")) {
            this.mLowPowerClients.add("com.vivo.location.geofencetest");
        }
        this.mLowPowerLocWhitelist.clear();
        this.mLowPowerLocWhitelist.add("com.vivo.location.geofencetest");
        this.mScanInterval = FrozenUtils.ONE_MIN;
        this.mStaticDetect = true;
        String[] defaultOpenProducts = {"TD2204", "PD2242"};
        String curModel = SystemProperties.get("ro.vivo.product.model", "");
        for (String model : defaultOpenProducts) {
            if (model.equals(curModel)) {
                break;
            }
        }
        if (this.mLowPowerEnable && this.mLowPowerAlwaysOnEnable) {
            addProximityAlertRound(22.570484d, 114.055114d, 500.0f, -1L, "system", this.mAlwayOnCallback);
        }
        setLowpowerProp(this.mLowPowerEnable);
    }

    public void parseLowPowerConfig(ContentValuesList list) throws RemoteException {
        if (list == null) {
            return;
        }
        this.mLowPowerClients.clear();
        String pkgList = list.getValue("clientList");
        if (pkgList != null && !pkgList.isEmpty()) {
            String[] maps = pkgList.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            for (String map : maps) {
                this.mLowPowerClients.add(map);
            }
        }
        String pkgList2 = list.getValue("packagesList");
        if (pkgList2 != null && !pkgList2.isEmpty()) {
            String[] maps2 = pkgList2.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            for (String map2 : maps2) {
                this.mLowPowerClients.add(map2);
            }
        }
        if (SystemProperties.get(PROP_LOC_DEBUG, "").equals("1")) {
            this.mLowPowerClients.add("com.vivo.location.geofencetest");
        }
        this.mLowPowerLocWhitelist.clear();
        String pkgList3 = list.getValue("powerOptList");
        if (pkgList3 != null && !pkgList3.isEmpty()) {
            String[] maps3 = pkgList3.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            for (String map3 : maps3) {
                this.mLowPowerLocWhitelist.add(map3);
            }
        }
        this.mLowPowerLocWhitelist.add("com.vivo.location.geofencetest");
        if (list.getValue("ScanInterval") != null) {
            this.mScanInterval = Integer.parseInt(list.getValue("ScanInterval"));
        }
        if (list.getValue("StaticDetect") != null) {
            this.mStaticDetect = "on".equals(list.getValue("StaticDetect"));
        }
        boolean enable = "on".equals(list.getValue("switchState"));
        setLowpowerProp(enable);
        if (this.mLowPowerEnable && !enable) {
            deinitEnvAndScp();
            removeProximityAlert();
            this.mLowPowerEnable = enable;
        } else if (!this.mLowPowerEnable && enable) {
            this.mLowPowerEnable = enable;
            initEnvAndScp();
            if (this.mLowPowerAlwaysOnEnable) {
                addProximityAlertRound(22.570484d, 114.055114d, 500.0f, -1L, "system", this.mAlwayOnCallback);
            }
        }
        boolean support5GScan = true;
        if (list.getValue("Support5GScan") != null) {
            support5GScan = "on".equals(list.getValue("Support5GScan"));
        }
        if (support5GScan) {
            if ((this.mCurrentScanEnableFlag & 32) == 0) {
                VLog.d(TAG, "set support 5g scan.");
                this.mCurrentScanEnableFlag |= 32;
                setScpScanEnableStatus(this.mCurrentScanEnableFlag);
                return;
            }
            return;
        }
        if ((this.mCurrentScanEnableFlag & 32) == 32) {
            VLog.d(TAG, "set not support 5g scan.");
            this.mCurrentScanEnableFlag &= -33;
            setScpScanEnableStatus(this.mCurrentScanEnableFlag);
        }
    }

    private void setLowpowerProp(boolean support) {
        boolean curSupport = SystemProperties.getBoolean(PROP_LOW_POWER_ENGINE_SUPPORT, false);
        if (curSupport != support) {
            SystemProperties.set(PROP_LOW_POWER_ENGINE_SUPPORT, support ? "1" : "0");
        }
    }

    public String getDebugString() {
        StringBuffer sbuf = new StringBuffer();
        sbuf.append("mLowPowerEnable:").append(this.mLowPowerEnable).append("\n");
        sbuf.append("ScanIntervalConfig:").append(this.mScanInterval).append("\n");
        sbuf.append("StaticDetectConfig:").append(this.mStaticDetect).append("\n");
        sbuf.append("clientListConfig:").append(this.mLowPowerClients.toString()).append("\n");
        sbuf.append("mDramStatus:").append(this.mDramStatus).append("\n");
        sbuf.append("SCP reset count: ").append(this.mScpResetCnt).append("\n");
        return sbuf.toString();
    }

    public void initEnvAndScp() {
        if (!this.mStartEnvListener) {
            listenWifi();
            registerBroadcastReceiver();
            listenSavePowerMode();
            this.mStartEnvListener = true;
        }
    }

    public void deinitEnvAndScp() {
        if (this.mStartEnvListener) {
            unlistenWifi();
            unregisterBroadcastReceiver();
            unlistenSavePowerMode();
            this.mStartEnvListener = false;
        }
        removeProximityAlert();
        this.mCycleFenceRequestList.clear();
        this.mWifiFenceRequestList.clear();
        this.mPolygonFenceRequestList.clear();
    }

    public boolean isLowPowerEnableForClient() {
        int uid = Binder.getCallingUid();
        return isLowPowerEnableForClient(uid);
    }

    public boolean isLowPowerEnableForClient(int uid) throws PackageManager.NameNotFoundException {
        long identity = Binder.clearCallingIdentity();
        try {
            if (Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "location_mode", 0, UserHandle.getUserId(uid)) == 0) {
                VLog.i(TAG, "location_mode off.");
                return false;
            }
            Binder.restoreCallingIdentity(identity);
            for (String client : this.mLowPowerClients) {
                PackageManager packageManager = this.mContext.getPackageManager();
                ApplicationInfo applicationInfo = null;
                try {
                    applicationInfo = packageManager.getApplicationInfo(client, 0);
                } catch (Exception e) {
                    VLog.e(TAG, e.toString());
                }
                if (applicationInfo != null && uid == applicationInfo.uid) {
                    if (this.mAppOps.checkOpNoThrow(1, applicationInfo.uid, applicationInfo.packageName) == 0) {
                        return true;
                    }
                    VLog.i(TAG, "fine loc permission deniel: " + applicationInfo.uid + " " + applicationInfo.packageName);
                }
            }
            VLog.i(TAG, "not in whitelist");
            return false;
        } catch (Exception e2) {
            VLog.e(TAG, "get location_mode fail");
            return false;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public boolean isPowerOptimizeWhitelist(String pkg) {
        if (pkg == null || pkg.isEmpty() || !this.mLowPowerEnable) {
            return false;
        }
        for (String client : this.mLowPowerLocWhitelist) {
            if (pkg.equals(client)) {
                return true;
            }
        }
        return false;
    }

    public void setReportLocCallback(VivoGnssLocationProviderExtCallback p) {
        this.mReportLocCallback = p;
    }

    public void enableReportScpLocation(boolean z) throws RemoteException {
        if (this.mScpReportLocationEnable == z) {
            return;
        }
        VLog.d(TAG, "enableReportScpLocation:" + z);
        this.mScpReportLocationEnable = z;
        getGnss();
        if (this.mGnss.isEnable()) {
            this.mGnss.setReportLocEnable(z ? 1 : 0);
        }
        if (z) {
            addProximityAlertRound(22.570484d, 114.055114d, 500.0f, -1L, "system", this.mAlwayOnCallback);
        } else {
            removeProximityAlertById("system");
        }
    }

    public void apLocationChanged(String provider, Location location) {
        int type;
        if (location == null || !this.mLowPowerEnable || location.isMock()) {
            return;
        }
        Bundle bundle = location.getExtras();
        if (bundle == null) {
            VLog.d(TAG, "loc bundle empty.");
        } else {
            if (bundle.getBoolean("cc", false)) {
                return;
            }
            if ("cl".equals(bundle.getString("netType")) || "3".equals(bundle.getString("reType"))) {
                VLog.d(TAG, "cell network location, drop. netType:" + bundle.getString("netType"));
                return;
            }
        }
        if ("gps".equals(provider)) {
            type = 0;
        } else if ("network".equals(provider)) {
            type = 1;
        } else {
            return;
        }
        if (location.equals(this.mLastAPLocation)) {
            return;
        }
        this.mLastAPLocation = location;
        this.mLastAPLocationProvider = type;
        VLog.d(TAG, "report to scp, type:" + type);
        if (!this.mHandler.hasMessages(0)) {
            this.mHandler.obtainMessage(0).sendToTarget();
        }
    }

    public void setLowPowerCallbackForAie(IVivoLocationDramManagerCallback callback) {
        VLog.d(TAG, "setLowPowerCallbackForAie, callback:" + callback);
        this.mAieCallback = callback;
    }

    public boolean isLowPowerValid() {
        return this.mLowPowerEnable;
    }

    public void aieRequestDramUpdate() {
        if (this.mLowPowerEnable) {
            VLog.d(TAG, "aieRequestDramUpdate");
            this.mDramStatus = "RequestUpdating";
            TaskLowPowerEngine.getInstance().recordDramWriteOp(100);
            getGnss();
            if (this.mGnss.isEnable() && this.mCurrentScpStatus == 1) {
                this.mGnss.requestDramUpdate();
            } else {
                TaskLowPowerEngine.getInstance().recordDramWriteStatus(2);
                VLog.d(TAG, "sensorhub not support.");
            }
        }
    }

    public void aieEnableScp(boolean enable, String reason) {
        if (this.mLowPowerEnable) {
            VLog.d(TAG, "aieEnableScp, enable:" + enable + " reason:" + reason);
            if (enable) {
                if ((this.mCurrentScanEnableFlag & 8) == 8) {
                    VLog.d(TAG, "enable scp wifi scan.");
                    this.mCurrentScanEnableFlag &= -9;
                    setScpScanEnableStatus(this.mCurrentScanEnableFlag);
                    return;
                }
                return;
            }
            if ((this.mCurrentScanEnableFlag & 8) == 0) {
                VLog.d(TAG, "disable scp wifi scan.");
                this.mCurrentScanEnableFlag = 8 | this.mCurrentScanEnableFlag;
                setScpScanEnableStatus(this.mCurrentScanEnableFlag);
            }
        }
    }

    public void updateDramFinish(boolean success, String cause) {
        VLog.d(TAG, "updateDramFinish, success:" + success + " cause:" + cause);
        this.mDramStatus = "success[" + success + "]cause[" + cause + "]";
        TaskLowPowerEngine.getInstance().recordDramWriteStatus(success ? 3 : 4);
        getGnss();
        if (this.mGnss.isEnable() && this.mCurrentScpStatus == 1) {
            this.mGnss.updateDramFinish();
        }
    }

    public void setScpScanEnableStatus(int status) {
        getGnss();
        if (this.mGnss.isEnable() && this.mCurrentScpStatus == 1) {
            this.mGnss.setScanEnableStatus(status);
        }
    }

    class LowPowerWorkerHandler extends Handler {
        public LowPowerWorkerHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "handleMessage " + msg.what);
            switch (msg.what) {
                case 0:
                    VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "report ap location to scp");
                    VivoLowPowerGeofenceManager.this.getGnss();
                    if (VivoLowPowerGeofenceManager.this.mGnss.isEnable()) {
                        VivoLowPowerGeofenceManager.this.mGnss.sendApLocation((int) (SystemClock.elapsedRealtime() - VivoLowPowerGeofenceManager.this.mLastAPLocation.getElapsedRealtimeMillis()), VivoLowPowerGeofenceManager.this.mLastAPLocation.getLatitude(), VivoLowPowerGeofenceManager.this.mLastAPLocation.getLongitude(), VivoLowPowerGeofenceManager.this.mLastAPLocationProvider);
                        break;
                    }
                    break;
                case 1:
                    VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "report ap scan result to scp");
                    VivoLowPowerGeofenceManager.this.sendWifiScanResultToScp();
                    break;
                case 2:
                    VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "update wifi connect status");
                    VivoLowPowerGeofenceManager.this.updateWifiConnectStatus();
                    break;
                case 3:
                    int state = ((Integer) msg.obj).intValue();
                    VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "update ap state:" + state);
                    VivoLowPowerGeofenceManager.this.updateApState(state);
                    break;
                case 4:
                    boolean enable = ((Boolean) msg.obj).booleanValue();
                    VivoLowPowerGeofenceManager.VLog.d(VivoLowPowerGeofenceManager.TAG, "update p2p enable:" + enable);
                    VivoLowPowerGeofenceManager.this.updateP2pState(enable);
                    break;
            }
        }
    }

    public void addProximityAlertRound(double latitude, double longitude, float radius, long expiration, String id, IVivoLocationGeofenceCallback callback) throws RemoteException {
        if (!this.mLowPowerEnable || callback == null || !isLowPowerEnableForClient()) {
            return;
        }
        VLog.d(TAG, "addProximityAlertRound");
        CycleFenceRequest request = new CycleFenceRequest(latitude, longitude, radius, expiration, id, callback);
        request.register();
        getGnss();
        if (this.mGnss.isEnable() && this.mCurrentScpStatus == 1) {
            this.mGnss.setGeofenceCycle(request.getHalObject());
        }
        TaskLowPowerEngine.getInstance().recordFenceRequest(System.currentTimeMillis(), "cycle", String.valueOf(radius));
    }

    public void addProximityAlertPolygon(List<Location> points, long expiration, String id, IVivoLocationGeofenceCallback callback) {
        if (!this.mLowPowerEnable || callback == null || !isLowPowerEnableForClient()) {
            return;
        }
        VLog.d(TAG, "addProximityAlertPolygon");
        TaskLowPowerEngine.getInstance().recordFenceRequest(System.currentTimeMillis(), "polygon", String.valueOf(points.size()));
    }

    public void addProximityAlertWifi(List<String> bssids, int[] levels, long expiration, String id, IVivoLocationGeofenceCallback callback) throws RemoteException {
        if (!this.mLowPowerEnable || callback == null || !isLowPowerEnableForClient()) {
            return;
        }
        VLog.d(TAG, "addProximityAlertWifi");
        if (callback == null) {
            return;
        }
        WifiFenceRequest request = new WifiFenceRequest(bssids, levels, expiration, id, callback);
        request.register();
        getGnss();
        if (this.mGnss.isEnable() && this.mCurrentScpStatus == 1) {
            this.mGnss.setGeofenceWifi(request.getHalObject());
        }
        TaskLowPowerEngine.getInstance().recordFenceRequest(System.currentTimeMillis(), "wifi", String.valueOf(bssids.size()));
    }

    public void removeProximityAlertById(String id) {
        VLog.d(TAG, "removeProximityAlertVivo");
        if (id != null && !id.isEmpty() && this.mGnss.isEnable() && this.mCurrentScpStatus == 1) {
            int pid = Binder.getCallingPid();
            int uid = Binder.getCallingUid();
            Iterator<CycleFenceRequest> iteratorCycle = this.mCycleFenceRequestList.iterator();
            while (iteratorCycle.hasNext()) {
                CycleFenceRequest request = iteratorCycle.next();
                if (request != null && id.equals(request.id) && pid == request.mPid && uid == request.mUid) {
                    VLog.d(TAG, "clear cycle " + request.index + " id " + id + " for " + uid);
                    this.mGnss.clearGeofenceCycle(request.index);
                    iteratorCycle.remove();
                }
            }
            Iterator<PolygonFenceRequest> iteratorPolygon = this.mPolygonFenceRequestList.iterator();
            while (iteratorPolygon.hasNext()) {
                PolygonFenceRequest request2 = iteratorPolygon.next();
                if (request2 != null && id.equals(request2.id) && pid == request2.mPid && uid == request2.mUid) {
                    VLog.d(TAG, "clear polygon " + request2.index + " id " + id + " for " + uid);
                    this.mGnss.clearGeofencePolygon(request2.index);
                    iteratorPolygon.remove();
                }
            }
            Iterator<WifiFenceRequest> iteratorWifi = this.mWifiFenceRequestList.iterator();
            while (iteratorWifi.hasNext()) {
                WifiFenceRequest request3 = iteratorWifi.next();
                if (request3 != null && id.equals(request3.id) && pid == request3.mPid && uid == request3.mUid) {
                    VLog.d(TAG, "clear wifi " + request3.index + " id " + id + " for " + uid);
                    this.mGnss.clearGeofenceWifi(request3.index);
                    iteratorWifi.remove();
                }
            }
        }
    }

    public void removeProximityAlert() {
        VLog.d(TAG, "removeProximityAlertVivo");
        if (!this.mGnss.isEnable() || this.mCurrentScpStatus != 1) {
            return;
        }
        int pid = Binder.getCallingPid();
        int uid = Binder.getCallingUid();
        Iterator<CycleFenceRequest> iteratorCycle = this.mCycleFenceRequestList.iterator();
        while (iteratorCycle.hasNext()) {
            CycleFenceRequest request = iteratorCycle.next();
            if (request != null && pid == request.mPid && uid == request.mUid) {
                VLog.d(TAG, "clear cycle " + request.index + " id " + request.id + " for " + uid);
                this.mGnss.clearGeofenceCycle(request.index);
                iteratorCycle.remove();
            }
        }
        Iterator<PolygonFenceRequest> iteratorPolygon = this.mPolygonFenceRequestList.iterator();
        while (iteratorPolygon.hasNext()) {
            PolygonFenceRequest request2 = iteratorPolygon.next();
            if (request2 != null && pid == request2.mPid && uid == request2.mUid) {
                VLog.d(TAG, "clear polygon " + request2.index + " id " + request2.id + " for " + uid);
                this.mGnss.clearGeofencePolygon(request2.index);
                iteratorPolygon.remove();
            }
        }
        Iterator<WifiFenceRequest> iteratorWifi = this.mWifiFenceRequestList.iterator();
        while (iteratorWifi.hasNext()) {
            WifiFenceRequest request3 = iteratorWifi.next();
            if (request3 != null && pid == request3.mPid && uid == request3.mUid) {
                VLog.d(TAG, "clear wifi " + request3.index + " id " + request3.id + " for " + uid);
                this.mGnss.clearGeofenceWifi(request3.index);
                iteratorWifi.remove();
            }
        }
    }

    private void listenWifi() {
        if (this.mContext == null) {
            return;
        }
        if (this.mWifiManager == null) {
            this.mWifiManager = (WifiManager) this.mContext.getSystemService("wifi");
        }
        if (this.mWifiScanReceiver == null) {
            this.mWifiScanReceiver = new BroadcastReceiver() { // from class: com.android.server.location.VivoLowPowerGeofenceManager.2
                @Override // android.content.BroadcastReceiver
                public void onReceive(Context c, Intent intent) {
                    String action = intent.getAction();
                    boolean isP2pEnabled = false;
                    if ("android.net.wifi.SCAN_RESULTS".equals(action)) {
                        boolean success = intent.getBooleanExtra("resultsUpdated", false);
                        if (success && VivoLowPowerGeofenceManager.this.mLowPowerEnable) {
                            VivoLowPowerGeofenceManager.this.mLastScanResults = VivoLowPowerGeofenceManager.this.mWifiManager.getScanResults();
                            if (!VivoLowPowerGeofenceManager.this.mHandler.hasMessages(1)) {
                                VivoLowPowerGeofenceManager.this.mHandler.obtainMessage(1).sendToTarget();
                                return;
                            }
                            return;
                        }
                        return;
                    }
                    if ("android.net.conn.CONNECTIVITY_CHANGE".equals(action)) {
                        if (!VivoLowPowerGeofenceManager.this.mHandler.hasMessages(2)) {
                            VivoLowPowerGeofenceManager.this.mHandler.obtainMessage(2).sendToTarget();
                            return;
                        }
                        return;
                    }
                    if ("android.net.wifi.WIFI_AP_STATE_CHANGED".equals(action)) {
                        int wifiApState = intent.getIntExtra("wifi_state", 11);
                        if (VivoLowPowerGeofenceManager.this.mHandler.hasMessages(3)) {
                            VivoLowPowerGeofenceManager.this.mHandler.removeMessages(3);
                        }
                        VivoLowPowerGeofenceManager.this.mHandler.obtainMessage(3, Integer.valueOf(wifiApState)).sendToTarget();
                        return;
                    }
                    if ("android.net.wifi.p2p.CONNECTION_STATE_CHANGE".equals(action)) {
                        NetworkInfo networkInfo = (NetworkInfo) intent.getParcelableExtra("networkInfo");
                        if (networkInfo != null && networkInfo.isConnected()) {
                            isP2pEnabled = true;
                        }
                        if (VivoLowPowerGeofenceManager.this.mHandler.hasMessages(4)) {
                            VivoLowPowerGeofenceManager.this.mHandler.removeMessages(4);
                        }
                        VivoLowPowerGeofenceManager.this.mHandler.obtainMessage(4, Boolean.valueOf(isP2pEnabled)).sendToTarget();
                    }
                }
            };
        }
        if (!this.mListenWifiChanged) {
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction("android.net.wifi.SCAN_RESULTS");
            intentFilter.addAction("android.net.conn.CONNECTIVITY_CHANGE");
            intentFilter.addAction("android.net.wifi.WIFI_AP_STATE_CHANGED");
            intentFilter.addAction("android.net.wifi.p2p.CONNECTION_STATE_CHANGE");
            this.mContext.registerReceiver(this.mWifiScanReceiver, intentFilter, 2);
            this.mListenWifiChanged = true;
        }
    }

    private void unlistenWifi() {
        if (this.mListenWifiChanged && this.mContext != null) {
            this.mContext.unregisterReceiver(this.mWifiScanReceiver);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateWifiConnectStatus() {
        ConnectivityManager connectivityManager = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        NetworkInfo wifiInfo = connectivityManager.getNetworkInfo(1);
        boolean wifiConnected = wifiInfo != null && wifiInfo.isConnected();
        if (wifiConnected) {
            if ((this.mCurrentScanEnableFlag & 16) == 0) {
                VLog.d(TAG, "wifi is connected, disable scp wifi scan.");
                this.mCurrentScanEnableFlag |= 16;
                setScpScanEnableStatus(this.mCurrentScanEnableFlag);
                return;
            }
            return;
        }
        if ((this.mCurrentScanEnableFlag & 16) == 16) {
            VLog.d(TAG, "wifi is disconneted, enable scp wifi scan.");
            this.mCurrentScanEnableFlag &= -17;
            setScpScanEnableStatus(this.mCurrentScanEnableFlag);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateApState(int state) {
        if (state == 13) {
            if ((this.mCurrentScanEnableFlag & 64) == 0) {
                VLog.d(TAG, "ap state is enabled, disable scp wifi scan.");
                this.mCurrentScanEnableFlag |= 64;
                setScpScanEnableStatus(this.mCurrentScanEnableFlag);
                return;
            }
            return;
        }
        if (state == 11 && (this.mCurrentScanEnableFlag & 64) == 64) {
            VLog.d(TAG, "ap state is disabled, enable scp wifi scan.");
            this.mCurrentScanEnableFlag &= -65;
            setScpScanEnableStatus(this.mCurrentScanEnableFlag);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateP2pState(boolean enable) {
        if (enable) {
            if ((this.mCurrentScanEnableFlag & 128) == 0) {
                VLog.d(TAG, "p2p state is enabled, disable scp wifi scan.");
                this.mCurrentScanEnableFlag |= 128;
                setScpScanEnableStatus(this.mCurrentScanEnableFlag);
                return;
            }
            return;
        }
        if ((this.mCurrentScanEnableFlag & 128) == 128) {
            VLog.d(TAG, "p2p state is disabled, enable scp wifi scan.");
            this.mCurrentScanEnableFlag &= -129;
            setScpScanEnableStatus(this.mCurrentScanEnableFlag);
        }
    }

    private void registerBroadcastReceiver() {
        if (this.mContext != null) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.location.VivoLowPowerGeofenceManager.4
                @Override // java.lang.Runnable
                public void run() {
                    if (!VivoLowPowerGeofenceManager.this.mBroadcastReceiverRegisted) {
                        IntentFilter filter = new IntentFilter();
                        filter.addAction("android.intent.action.BATTERY_CHANGED");
                        filter.addAction("vivo.intent.action.LOW_POWER_DEBUG_CMD");
                        VivoLowPowerGeofenceManager.this.mContext.registerReceiver(VivoLowPowerGeofenceManager.this.mVivoLPLocBroadcastReceiver, filter, null, VivoLowPowerGeofenceManager.this.mHandler, 2);
                        VivoLowPowerGeofenceManager.this.mBroadcastReceiverRegisted = true;
                    }
                }
            });
        }
    }

    private void unregisterBroadcastReceiver() {
        if (this.mBroadcastReceiverRegisted && this.mContext != null) {
            this.mContext.unregisterReceiver(this.mVivoLPLocBroadcastReceiver);
            this.mBroadcastReceiverRegisted = false;
        }
    }

    private void listenSavePowerMode() {
        if (!this.mListenContentSettings) {
            this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("power_save_type"), false, this.mContentObserver);
            this.mListenContentSettings = true;
        }
    }

    private void unlistenSavePowerMode() {
        if (this.mListenContentSettings) {
            this.mContext.getContentResolver().unregisterContentObserver(this.mContentObserver);
            this.mListenContentSettings = false;
        }
    }

    public void sendWifiScanResultToScp() {
        if (this.mLastScanResults != null && this.mLastScanResults.size() > 0) {
            VivoIVgnssService vivoIVgnssService = this.mGnss;
            Objects.requireNonNull(vivoIVgnssService);
            VivoIVgnssService.ApScanWifiResult object = vivoIVgnssService.new ApScanWifiResult();
            object.count = 0;
            object.bssid = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, 64, 6);
            object.rssi = new int[64];
            object.age = new int[64];
            for (ScanResult result : this.mLastScanResults) {
                if (object.count < 50 && result != null && result.BSSID != null) {
                    object.rssi[object.count] = result.level;
                    object.age[object.count] = (int) (SystemClock.elapsedRealtime() - result.timestamp);
                    String bssidInt = "";
                    String[] bssidArray = result.BSSID.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                    for (int j = 0; j < 6; j++) {
                        object.bssid[object.count][j] = Integer.valueOf(bssidArray[j], 16).intValue();
                        bssidInt = bssidInt + object.bssid[object.count][j];
                    }
                    int j2 = object.count;
                    object.count = j2 + 1;
                }
            }
            if (object.count > 0) {
                getGnss();
                if (this.mGnss.isEnable()) {
                    this.mGnss.sendApScanWifiList(object);
                }
            }
        }
        getGnss();
        if (this.mGnss.isEnable()) {
            this.mGnss.sendUtcTimeToScp(System.currentTimeMillis());
        }
    }

    public void requestReportVCode() {
        VLog.d(TAG, "requestReportVCode");
        getGnss();
        if (this.mGnss.isEnable()) {
            this.mGnss.requestScpUpdateVCode();
        }
    }

    public void reportFenceCycleFromNative(int id, int state, double lat, double lon) {
        for (CycleFenceRequest request : this.mCycleFenceRequestList) {
            if (request.index == id && request.isEnable()) {
                request.reportGeofence(state, lat, lon);
            }
        }
    }

    public void reportFencePolygonFromNative(int id, int state, double lat, double lon) {
        for (PolygonFenceRequest request : this.mPolygonFenceRequestList) {
            if (request.index == id && request.isEnable()) {
                request.reportGeofence(state, lat, lon);
            }
        }
    }

    public void reportFenceWifiFromNative(int id, ArrayList<String> wifiLists) {
        for (WifiFenceRequest request : this.mWifiFenceRequestList) {
            if (request.index == id && request.isEnable()) {
                request.reportGeofence(wifiLists);
            }
        }
    }

    public void scpRequestUpdatesFromNative(int row, int col, int zoom, int row2, int col2, int zoom2) {
        TaskLowPowerEngine.getInstance().recordDramWriteOp(6);
        if (this.mAieCallback != null) {
            try {
                this.mAieCallback.needUpdateOutOfZoom(row, col, zoom, row2, col2, zoom2);
                return;
            } catch (RemoteException e) {
                TaskLowPowerEngine.getInstance().recordDramWriteStatus(0);
                VLog.e(TAG, e.toString());
                return;
            }
        }
        TaskLowPowerEngine.getInstance().recordDramWriteStatus(1);
        VLog.e(TAG, "aie callback is null");
    }

    public void scpLocFailRequestUpdatesFromNative(int reason) {
        TaskLowPowerEngine.getInstance().recordDramWriteOp(reason);
        if (this.mAieCallback != null) {
            try {
                this.mAieCallback.needUpdateLocFail(reason);
                return;
            } catch (RemoteException e) {
                TaskLowPowerEngine.getInstance().recordDramWriteStatus(0);
                VLog.e(TAG, e.toString());
                return;
            }
        }
        TaskLowPowerEngine.getInstance().recordDramWriteStatus(1);
        VLog.e(TAG, "aie callback is null");
    }

    public void scpDramReadyFromNative(boolean ready) {
        if (this.mAieCallback != null) {
            try {
                this.mAieCallback.dramReady(ready);
                return;
            } catch (RemoteException e) {
                VLog.e(TAG, e.toString());
                return;
            }
        }
        VLog.e(TAG, "aie callback is null");
    }

    public void reportScpLocationFromNative(int age, int type, double lat, double lon) {
        VLog.d(TAG, "report scp location");
        Location location = new Location("gps");
        location.setTime(System.currentTimeMillis());
        location.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
        location.setAccuracy(100.0f);
        location.setLatitude(lat);
        location.setLongitude(lon);
        if (this.mReportLocCallback != null) {
            this.mReportLocCallback.reportScpLocation(location);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getGnss() {
        if (this.mGnss.isEnable()) {
            this.mGnss.setGeofenceCallback(this.mContext);
            this.mHandler.post(this.mSetEncryptInfoRunnable);
        }
    }
}
