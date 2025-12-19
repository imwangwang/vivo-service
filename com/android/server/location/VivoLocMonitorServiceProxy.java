package com.android.server.location;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.ResolveInfo;
import android.location.GnssStatus;
import android.location.Location;
import android.location.provider.ProviderRequest;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.os.WorkSource;
import com.android.server.location.VivoLocConf;
import com.android.server.location.scenedetect.VivoWeakSigSceneDetector;
import com.vivo.common.utils.VLog;
import com.vivo.dr.ILocMonitorCallback;
import com.vivo.dr.ILocMonitorService;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class VivoLocMonitorServiceProxy {
    private static final int CUR_MODEL = 100;
    private static final boolean GARAGE_CONFIG_DEFAULT = true;
    private static final int MSG_CONNECT_SERVICE = 0;
    private static final int MSG_DISCONNECT_SERVICE = 1;
    private static final int MSG_NAV_STATE_CHANGED = 4;
    private static final int MSG_PROVIDER_REQUEST_CHANGE = 5;
    private static final int MSG_SERVICE_CONNECTED = 2;
    private static final int MSG_UPDATE_CONFIG = 3;
    private static final int MSG_UPDATE_WIFI_CONN_STATUS = 6;
    private static final int SERVICE_CONNECTED = 1;
    private static final int SERVICE_CONNECTING = 2;
    private static final int SERVICE_DISCONNECTED = 0;
    private static final int SERVICE_DISCONNECTING = 3;
    private static final String TAG = "VivoLocMonitorServiceProxy";
    private ContentValuesList mConfig;
    private Context mContext;
    private ContentValuesList mGarageConfig;
    private ILocMonitorService mLocMonitorService;
    public static boolean D = true;
    private static VivoLocMonitorServiceProxy sVivoLocMonitorServiceProxy = null;
    private final String DR_PKG_NAME = "com.vivo.dr";
    private final String CLS_NAME = "com.vivo.dr.LocMonitorService";
    private ComponentName mComponentName = new ComponentName("com.vivo.dr", "com.vivo.dr.LocMonitorService");
    private boolean mLocMonitorServicePkgChecked = false;
    private boolean mLocMonitorServicePkgExist = false;
    private int mServiceConnectStatus = 0;
    private Object mLock = new Object();
    private boolean mIsEnableWeakSigSceneDetect = true;
    private boolean mIsEnableGarageDetect = true;
    private boolean mIsNavigating = false;
    private boolean mHasGpsRequest = false;
    private HashMap<String, WorkSource> mProviderRequestList = new HashMap<>();
    private boolean mWifiConnected = false;
    private BroadcastReceiver mBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.location.VivoLocMonitorServiceProxy.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context c, Intent intent) {
            String action = intent.getAction();
            if ("android.net.conn.CONNECTIVITY_CHANGE".equals(action) && !VivoLocMonitorServiceProxy.this.mHandler.hasMessages(6)) {
                VivoLocMonitorServiceProxy.this.mHandler.obtainMessage(6).sendToTarget();
            }
        }
    };
    private ServiceConnection mMonitorServiceConnection = new ServiceConnection() { // from class: com.android.server.location.VivoLocMonitorServiceProxy.6
        @Override // android.content.ServiceConnection
        public void onServiceConnected(ComponentName name, IBinder service) {
            if (VivoLocMonitorServiceProxy.D) {
                VLog.d(VivoLocMonitorServiceProxy.TAG, "onServiceConnected");
            }
            if (service != null) {
                try {
                    VivoLocMonitorServiceProxy.this.mLocMonitorService = ILocMonitorService.Stub.asInterface(service);
                    if (VivoLocMonitorServiceProxy.this.mLocMonitorService != null) {
                        VivoLocMonitorServiceProxy.this.mServiceConnectStatus = 1;
                        VivoLocMonitorServiceProxy.this.mLocMonitorService.setCallback(VivoLocMonitorServiceProxy.this.mLocMonitorCallback);
                        VivoLocMonitorServiceProxy.this.mHandler.obtainMessage(2).sendToTarget();
                    }
                } catch (Exception e) {
                    VLog.e(VivoLocMonitorServiceProxy.TAG, e.toString());
                }
            }
        }

        @Override // android.content.ServiceConnection
        public void onServiceDisconnected(ComponentName name) {
            VLog.d(VivoLocMonitorServiceProxy.TAG, "onServiceDisconnected");
            VivoLocMonitorServiceProxy.this.mLocMonitorService = null;
            VivoLocMonitorServiceProxy.this.mServiceConnectStatus = 0;
        }
    };
    private final ILocMonitorCallback mLocMonitorCallback = new ILocMonitorCallback.Stub() { // from class: com.android.server.location.VivoLocMonitorServiceProxy.7
        @Override // com.vivo.dr.ILocMonitorCallback
        public void singleEvent(String moduleId, String eventId, long startTime, long duration, Map content) {
            if (VivoLocMonitorServiceProxy.D) {
                VLog.d(VivoLocMonitorServiceProxy.TAG, "singleEvent");
            }
            EventTransfer.getInstance().singleEvent(moduleId, eventId, startTime, duration, content);
        }
    };
    private Handler mHandler = new MyHandler(VivoLocThread.getInstance().getBigdataLooper());

    public static synchronized VivoLocMonitorServiceProxy getInstance(Context context) {
        if (sVivoLocMonitorServiceProxy == null) {
            sVivoLocMonitorServiceProxy = new VivoLocMonitorServiceProxy(context);
        }
        return sVivoLocMonitorServiceProxy;
    }

    private VivoLocMonitorServiceProxy(Context context) {
        this.mContext = context;
        VivoLocConf.getInstance().registerListener(VivoLocConf.WEAK_SIGNAL_SCENE_DETECT_CONFIG, new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.VivoLocMonitorServiceProxy$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) {
                this.f$0.updateWeakSigSceneDetectConfig(contentValuesList);
            }
        });
        VivoLocConf.getInstance().registerListener(VivoLocConf.GARAGE_CONFIG, new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.VivoLocMonitorServiceProxy$$ExternalSyntheticLambda1
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) {
                this.f$0.updateGarageDetectConfig(contentValuesList);
            }
        });
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.net.conn.CONNECTIVITY_CHANGE");
        this.mContext.registerReceiver(this.mBroadcastReceiver, intentFilter, 2);
    }

    public void updateWeakSigSceneDetectConfig(ContentValuesList list) {
        if (checkServiceExists()) {
            VLog.d(TAG, "use app monitor");
            if (list == null) {
                this.mIsEnableWeakSigSceneDetect = true;
                return;
            }
            this.mConfig = list;
            String isEnableWeakSigSceneDetectStr = list.getValue("IsEnableWeakSigSceneDetect");
            if (isEnableWeakSigSceneDetectStr == null || "".equals(isEnableWeakSigSceneDetectStr)) {
                this.mIsEnableWeakSigSceneDetect = false;
            } else {
                try {
                    this.mIsEnableWeakSigSceneDetect = Boolean.parseBoolean(isEnableWeakSigSceneDetectStr);
                } catch (NumberFormatException e) {
                    VLog.e(TAG, "parseBooleanWithDefaultValue NumberFormatException:" + isEnableWeakSigSceneDetectStr);
                    this.mIsEnableWeakSigSceneDetect = false;
                }
            }
            this.mHandler.obtainMessage(3).sendToTarget();
            VLog.d(TAG, "updateWeakSigSceneDetectConfig, isEnableWeakSigSceneDetect: " + this.mIsEnableWeakSigSceneDetect);
            return;
        }
        VLog.d(TAG, "use framework monitor");
        VivoWeakSigSceneDetector.getInstance(this.mContext).getConfig().updateWeakSigSceneDetectConfig(list);
    }

    public void updateGarageDetectConfig(ContentValuesList list) {
        if (checkServiceExists()) {
            VLog.d(TAG, "use app monitor");
            if (list == null) {
                return;
            }
            this.mGarageConfig = list;
            String isEnable = list.getValue("Enable");
            if (isEnable == null || "".equals(isEnable)) {
                this.mIsEnableGarageDetect = true;
            } else {
                try {
                    this.mIsEnableGarageDetect = Boolean.parseBoolean(isEnable);
                } catch (NumberFormatException e) {
                    VLog.e(TAG, "parseBooleanWithDefaultValue NumberFormatException:" + isEnable);
                }
            }
            this.mHandler.obtainMessage(3).sendToTarget();
            VLog.d(TAG, "updateGarageDetectConfig, isEnableGarageDetect: " + this.mIsEnableGarageDetect);
            return;
        }
        VLog.d(TAG, "service not exist.");
    }

    public void onProviderRequestChanged(String provider, ProviderRequest request) {
        if (request == null || provider == null || !"gps".equals(provider)) {
            return;
        }
        VLog.d(TAG, "onProviderRequestChanged");
        if (request != ProviderRequest.EMPTY_REQUEST) {
            this.mHasGpsRequest = true;
        } else {
            this.mHasGpsRequest = false;
        }
        WorkSource workSource = request.getWorkSource();
        synchronized (this.mLock) {
            this.mProviderRequestList.put(provider, workSource);
        }
        this.mHandler.obtainMessage(5).sendToTarget();
    }

    public void onNavigatingStatusChanged(boolean nav) {
        VLog.d(TAG, "onNavigatingStatusChanged, nav=" + nav);
        this.mIsNavigating = nav;
        this.mHandler.obtainMessage(4).sendToTarget();
    }

    public void onReportGpsLocation(final boolean started, final Location location) {
        VLog.d(TAG, "onReportGpsLocation, started=" + started);
        if (this.mServiceConnectStatus == 1) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.location.VivoLocMonitorServiceProxy.2
                @Override // java.lang.Runnable
                public void run() {
                    if (VivoLocMonitorServiceProxy.this.mLocMonitorService != null) {
                        try {
                            VivoLocMonitorServiceProxy.this.mLocMonitorService.onReportGpsLocation(started, location);
                        } catch (Exception e) {
                            VLog.e(VivoLocMonitorServiceProxy.TAG, e.toString());
                        }
                    }
                }
            });
        }
    }

    public void onReportLocation(final String provider, final Location location) {
        VLog.d(TAG, "onReportLocation, provider=" + provider);
        if (this.mServiceConnectStatus == 1) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.location.VivoLocMonitorServiceProxy.3
                @Override // java.lang.Runnable
                public void run() {
                    if (VivoLocMonitorServiceProxy.this.mLocMonitorService != null) {
                        try {
                            VivoLocMonitorServiceProxy.this.mLocMonitorService.onReportLocation(provider, location);
                        } catch (Exception e) {
                            VLog.e(VivoLocMonitorServiceProxy.TAG, e.toString());
                        }
                    }
                }
            });
        }
    }

    public void onReportSvStatus(final GnssStatus gnssStatus) {
        VLog.d(TAG, "onReportSvStatus");
        if (this.mServiceConnectStatus == 1) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.location.VivoLocMonitorServiceProxy.4
                @Override // java.lang.Runnable
                public void run() {
                    if (VivoLocMonitorServiceProxy.this.mLocMonitorService != null) {
                        try {
                            VivoLocMonitorServiceProxy.this.mLocMonitorService.onReportSvStatus(gnssStatus);
                        } catch (Exception e) {
                            VLog.e(VivoLocMonitorServiceProxy.TAG, e.toString());
                        }
                    }
                }
            });
        }
    }

    public void onSendExtraCommand(final String[] pkg, final String provider, final String command, final Bundle extras) {
        VLog.d(TAG, "onSendExtraCommand, provider=" + provider + " command=" + command);
        if (this.mServiceConnectStatus == 1) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.location.VivoLocMonitorServiceProxy.5
                @Override // java.lang.Runnable
                public void run() {
                    if (VivoLocMonitorServiceProxy.this.mLocMonitorService != null) {
                        try {
                            VivoLocMonitorServiceProxy.this.mLocMonitorService.onSendExtraCommand(pkg, provider, command, extras);
                        } catch (Exception e) {
                            VLog.e(VivoLocMonitorServiceProxy.TAG, e.toString());
                        }
                    }
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getMsgString(int msg) {
        String ret = "unknwon" + msg;
        switch (msg) {
            case 0:
                return "MSG_CONNECT_SERVICE";
            case 1:
                return "MSG_DISCONNECT_SERVICE";
            case 2:
                return "MSG_SERVICE_CONNECTED";
            case 3:
                return "MSG_UPDATE_CONFIG";
            case 4:
                return "MSG_NAV_STATE_CHANGED";
            case 5:
                return "MSG_PROVIDER_REQUEST_CHANGE";
            case 6:
                return "MSG_UPDATE_WIFI_CONN_STATUS";
            default:
                return ret;
        }
    }

    class MyHandler extends Handler {
        MyHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            if (VivoLocMonitorServiceProxy.D) {
                VLog.d(VivoLocMonitorServiceProxy.TAG, "handleMessage " + VivoLocMonitorServiceProxy.this.getMsgString(msg.what));
            }
            try {
                switch (msg.what) {
                    case 0:
                        VivoLocMonitorServiceProxy.this.bindMonitorService(false);
                        break;
                    case 1:
                        VivoLocMonitorServiceProxy.this.unbindMonitorService();
                        break;
                    case 2:
                        VivoLocMonitorServiceProxy.this.initialMonitorService();
                        break;
                    case 3:
                        if (VivoLocMonitorServiceProxy.this.mServiceConnectStatus == 1) {
                            VivoLocMonitorServiceProxy.this.updateConfig();
                        }
                        VivoLocMonitorServiceProxy.this.checkNeedBindService();
                        break;
                    case 4:
                        if (VivoLocMonitorServiceProxy.this.mServiceConnectStatus == 1) {
                            VivoLocMonitorServiceProxy.this.updateNavState();
                        }
                        VivoLocMonitorServiceProxy.this.checkNeedBindService();
                        break;
                    case 5:
                        if (VivoLocMonitorServiceProxy.this.mServiceConnectStatus == 1) {
                            VivoLocMonitorServiceProxy.this.updateProviderRequest();
                        }
                        VivoLocMonitorServiceProxy.this.checkNeedBindService();
                        break;
                    case 6:
                        VivoLocMonitorServiceProxy.this.checkWifiConnStatus();
                        break;
                }
            } catch (Exception e) {
                VLog.e(VivoLocMonitorServiceProxy.TAG, e.toString());
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initialMonitorService() {
        updateConfig();
        updateProviderRequest();
        updateNavState();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateConfig() {
        if (this.mLocMonitorService != null) {
            try {
                if (this.mConfig != null) {
                    this.mLocMonitorService.updateConfig(this.mConfig.getValues());
                }
                if (this.mGarageConfig != null) {
                    this.mLocMonitorService.updateConfig(this.mGarageConfig.getValues());
                    return;
                }
                return;
            } catch (Exception e) {
                VLog.e(TAG, e.toString());
                return;
            }
        }
        VLog.d(TAG, "not send to loc monitor");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkWifiConnStatus() {
        boolean wifiConnected;
        if (this.mIsEnableGarageDetect && SystemProperties.get("persist.sys.loc.dr.fingerprint.pendding", "").equals("1")) {
            ConnectivityManager connectivityManager = (ConnectivityManager) this.mContext.getSystemService("connectivity");
            NetworkInfo wifiInfo = connectivityManager.getNetworkInfo(1);
            if (wifiInfo != null && wifiInfo.isConnected()) {
                wifiConnected = true;
            } else {
                wifiConnected = false;
            }
            if (this.mWifiConnected != wifiConnected) {
                this.mWifiConnected = wifiConnected;
                if (this.mWifiConnected && this.mLocMonitorService == null && !this.mHandler.hasMessages(0)) {
                    this.mHandler.sendEmptyMessageDelayed(0, 100L);
                    this.mHandler.sendEmptyMessageDelayed(1, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateProviderRequest() {
        if (this.mLocMonitorService != null && this.mProviderRequestList.size() != 0) {
            HashMap<String, WorkSource> providerRequestList = new HashMap<>();
            synchronized (this.mLock) {
                if (this.mProviderRequestList.size() != 0) {
                    providerRequestList.putAll(this.mProviderRequestList);
                    this.mProviderRequestList.clear();
                }
            }
            try {
                for (Map.Entry<String, WorkSource> entry : providerRequestList.entrySet()) {
                    String provider = entry.getKey();
                    WorkSource workSource = entry.getValue();
                    List<String> pkgs = new ArrayList<>();
                    for (int i = 0; i < workSource.size(); i++) {
                        String packageName = workSource.getName(i);
                        if (packageName != null && !"".equals(packageName)) {
                            pkgs.add(packageName);
                        }
                    }
                    int i2 = pkgs.size();
                    String[] pkgArray = i2 != 0 ? (String[]) pkgs.toArray(new String[pkgs.size()]) : null;
                    this.mLocMonitorService.onProviderRequestChanged(provider, pkgArray);
                }
                return;
            } catch (Exception e) {
                VLog.e(TAG, e.toString());
                return;
            }
        }
        VLog.d(TAG, "not send to loc monitor");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateNavState() {
        if (this.mLocMonitorService != null) {
            try {
                this.mLocMonitorService.onNavigatingStatusChanged(this.mIsNavigating);
                return;
            } catch (Exception e) {
                VLog.e(TAG, e.toString());
                return;
            }
        }
        VLog.d(TAG, "not send to loc monitor");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkNeedBindService() {
        VLog.d(TAG, "checkNeedBindService, enable=" + this.mIsEnableWeakSigSceneDetect + this.mIsEnableGarageDetect + ", request=" + this.mHasGpsRequest + ", nav=" + this.mIsNavigating);
        if ((this.mIsEnableWeakSigSceneDetect || this.mIsEnableGarageDetect) && (this.mIsNavigating || this.mHasGpsRequest)) {
            if (this.mHandler.hasMessages(1)) {
                this.mHandler.removeMessages(1);
            }
            if (this.mLocMonitorService == null && !this.mHandler.hasMessages(0)) {
                this.mHandler.sendEmptyMessageDelayed(0, 100L);
                return;
            }
            return;
        }
        if (this.mHandler.hasMessages(1)) {
            this.mHandler.removeMessages(1);
        }
        if (this.mHandler.hasMessages(0)) {
            this.mHandler.removeMessages(0);
        }
        this.mHandler.sendEmptyMessageDelayed(1, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
    }

    private boolean checkServiceExists() {
        boolean z;
        if (this.mLocMonitorServicePkgChecked) {
            return this.mLocMonitorServicePkgExist;
        }
        this.mLocMonitorServicePkgChecked = true;
        try {
            Intent intent = new Intent();
            intent.setAction("com.vivo.dr.LocMonitorService");
            String info = this.mContext.getPackageManager().getPackageInfo("com.vivo.dr", 0).versionName;
            if (info != null && !info.isEmpty()) {
                z = true;
            } else {
                z = false;
            }
            this.mLocMonitorServicePkgExist = z;
            if (info != null && !info.isEmpty()) {
                List<ResolveInfo> resolveInfo = this.mContext.getPackageManager().queryIntentServices(intent, 0);
                if (resolveInfo != null && resolveInfo.size() == 1) {
                    this.mLocMonitorServicePkgExist = true;
                    return this.mLocMonitorServicePkgExist;
                }
                VLog.w(TAG, "loc monitor service not exist.");
                this.mLocMonitorServicePkgExist = true;
                return this.mLocMonitorServicePkgExist;
            }
            VLog.w(TAG, "dr app not exist.");
            return this.mLocMonitorServicePkgExist;
        } catch (Exception e) {
            VLog.e(TAG, "checkServiceExists err:" + e.toString());
            return this.mLocMonitorServicePkgExist;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void bindMonitorService(boolean force) {
        if (D) {
            VLog.d(TAG, "bindMonitorService force:" + force);
        }
        try {
            if ((this.mIsEnableWeakSigSceneDetect || this.mIsEnableGarageDetect) && checkServiceExists()) {
                if (this.mLocMonitorService == null || force) {
                    this.mServiceConnectStatus = 2;
                    Intent intent = new Intent();
                    intent.setComponent(this.mComponentName);
                    intent.setAction("com.vivo.dr.LocMonitorService");
                    this.mContext.bindService(intent, this.mMonitorServiceConnection, 1);
                }
            }
        } catch (Exception e) {
            VLog.e(TAG, e.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unbindMonitorService() {
        if (D) {
            VLog.d(TAG, "unbindMonitorService");
        }
        try {
            if (this.mLocMonitorService != null) {
                this.mContext.unbindService(this.mMonitorServiceConnection);
                this.mLocMonitorService = null;
                this.mServiceConnectStatus = 3;
            }
        } catch (Exception e) {
            VLog.e(TAG, e.toString());
        }
    }
}
