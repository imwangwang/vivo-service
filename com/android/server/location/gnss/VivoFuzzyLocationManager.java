package com.android.server.location.gnss;

import android.app.ActivityManagerNative;
import android.app.IVivoProcessObserver;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.StatusBarManager;
import android.app.TaskStackBuilder;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PermissionInfo;
import android.content.res.Resources;
import android.graphics.drawable.Icon;
import android.hardware.graphics.common.V1_0.Dataspace;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.location.VivoLocConf;
import com.android.server.location.VivoLocThread;
import com.android.server.location.VivoLocationDebugPanel;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.fuzzylocationservice.FuzzyLocationReport;
import com.vivo.fuzzylocationservice.IFuzzyLocationCallback;
import com.vivo.fuzzylocationservice.IFuzzyLocationService;
import com.vivo.services.aod.Constants;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.security.server.VivoPermissionService;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Random;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class VivoFuzzyLocationManager {
    public static final String FuzzyAPP = "com.vivo.fuzzylocationmanager";
    public static final String FuzzySupport = "persist.vivo.fuzzy.support";
    public static final String FuzzySupportClone = "persist.vivo.fuzzy.support.clone";
    public static boolean hasFuzzyApp = false;
    private static final Object lock = new Object();
    private static final String vCodeAPPs = "F500|10013";
    private static final String vCodeBind = "F500|10012";
    private static final String vCodeModel = "F500";
    private static final String vCodeReport = "F500|10014";
    private static final String vCodeServer = "F500|10015";
    private static VivoFuzzyLocationManager vivoFuzzyLocationManager;
    private Context context;
    private FuzzyCache fuzzyCache;
    private HashMap<String, String> fuzzyConfiguration;
    private FuzzyLocationNofityHandler handler;
    private HandlerThread handlerThread;
    private IntentFilter intentFilter;
    private Resources mResources;
    private NotificationManager notificationManager;
    private HashMap<Integer, Long> notifyHashMap;
    private PackageManager packageManager;
    private StatusBarManager statusBarManager;
    private UsageStatsManager usageStatsManager;
    private final String TAG = "VivoFuzzyLocationManager";
    public volatile Boolean isBind = false;
    private final int MSG_REQUEST_LOCATION = 1;
    private final int MSG_PROCESS_DIED = 2;
    private final int MSG_REBIND = 3;
    private final int MSG_ENABLE_FUZZY = 4;
    private final int MSG_DISABLE_FUZZY = 5;
    private final int MSG_PKG_REMOVED = 6;
    private final int MSG_WIFI_SCAN = 7;
    private final int RESET_REBIND_COUNT_DELAY = 21600000;
    private final int REBIND_DELAY = 5000;
    private final String NOTIFICATION_CHANNEL_ID = "vivo_fuzzy_location_notify";
    private final String PERMISSION_ACTION = "com.vivo.location.ACTION_FUZZY_PERMISSION";
    private final String SETTINGS_FUZZY_LOCATION = "fuzzy_location_";
    private int notifyId = 51250247;
    private long bindTimeLimit = 86400000;
    private long[] bindLimit = new long[10];
    private IFuzzyLocationService fuzzyLocationService = null;
    private boolean fuzzyLocationEnabled = false;
    private long OUTOFDATE_NON_WHITE = 604800000;
    private long OUTOFDATE_WHITE = 86400000;
    private ArrayList<String> notificationWhiteList = new ArrayList<>();
    private final int MSG_REPORT_PARAMS = 101;
    private final int MSG_APP_PARAMS = 102;
    private final long REPORT_DELAY = 86400000;
    private boolean rebind = false;
    private boolean enabledForVcode = false;
    private double lastFuzzyLatitude = 0.0d;
    private double lastFuzzyLongitude = 0.0d;
    HashMap<String, String> bindParams = new HashMap<>();
    HashMap<Integer, HashMap<String, String>> appParams = new HashMap<>();
    HashMap<String, HashMap<String, String>> reportParams = new HashMap<>();
    private String mForegroundAppName = "";
    private int mForegroundAppUid = -1;
    private ServiceConnection serviceConnection = new ServiceConnection() { // from class: com.android.server.location.gnss.VivoFuzzyLocationManager.1
        @Override // android.content.ServiceConnection
        public void onServiceConnected(ComponentName name, IBinder service) {
            VLog.d("VivoFuzzyLocationManager", "onServiceConnected");
            VivoFuzzyLocationManager.this.fuzzyLocationService = IFuzzyLocationService.Stub.asInterface(service);
            try {
                if (VivoFuzzyLocationManager.this.fuzzyLocationService != null) {
                    VivoFuzzyLocationManager.this.fuzzyLocationService.addListener(VivoFuzzyLocationManager.this.fuzzyLocationCallback);
                    if (VivoFuzzyLocationManager.this.fuzzyConfiguration != null && !VivoFuzzyLocationManager.this.fuzzyConfiguration.isEmpty()) {
                        VivoFuzzyLocationManager.this.fuzzyLocationService.onConfigurationUpdated(VivoFuzzyLocationManager.this.fuzzyConfiguration);
                    }
                }
                if (VivoFuzzyLocationManager.this.rebind) {
                    VivoFuzzyLocationManager.this.bindParams.put("rebindTime", String.valueOf(System.currentTimeMillis()));
                    VivoFuzzyLocationManager.this.bindParams.put("versionAfterRebind", VivoFuzzyLocationManager.this.getAPPVersion(VivoFuzzyLocationManager.this.context, VivoFuzzyLocationManager.FuzzyAPP));
                    VivoFuzzyLocationManager.this.rebind = false;
                    VivoFuzzyLocationManager.this.updateVCodeBind(VivoFuzzyLocationManager.this.bindParams);
                    VivoFuzzyLocationManager.this.bindParams.put("versionBeforeRebind", VivoFuzzyLocationManager.this.getAPPVersion(VivoFuzzyLocationManager.this.context, VivoFuzzyLocationManager.FuzzyAPP));
                    return;
                }
                VivoFuzzyLocationManager.this.bindParams.put("versionBeforeRebind", VivoFuzzyLocationManager.this.getAPPVersion(VivoFuzzyLocationManager.this.context, VivoFuzzyLocationManager.FuzzyAPP));
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }

        @Override // android.content.ServiceConnection
        public void onServiceDisconnected(ComponentName name) {
            VLog.d("VivoFuzzyLocationManager", "onServiceDisconnected");
            VivoFuzzyLocationManager.this.fuzzyLocationService = null;
            VivoFuzzyLocationManager.this.unBindService(VivoFuzzyLocationManager.this.serviceConnection);
            VivoFuzzyLocationManager.this.bindParams.put("unbindTime", String.valueOf(System.currentTimeMillis()));
        }

        @Override // android.content.ServiceConnection
        public void onBindingDied(ComponentName name) {
            VLog.d("VivoFuzzyLocationManager", "onBindingDied");
            if (!VivoFuzzyLocationManager.this.handler.hasMessages(3)) {
                VivoFuzzyLocationManager.this.handler.sendEmptyMessageDelayed(3, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
            }
        }
    };
    private BroadcastReceiver broadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.location.gnss.VivoFuzzyLocationManager.2
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            VLog.d("VivoFuzzyLocationManager", "receive broadcast: " + intent.getAction());
            if ("com.vivo.location.ACTION_FUZZY_PERMISSION".equals(intent.getAction())) {
                String notifyPackage = String.valueOf(intent.getExtra("fuzzy_package_name"));
                int uid = intent.getIntExtra("fuzzy_package_uid", -1);
                if (notifyPackage != null && uid != -1) {
                    VLog.d("VivoFuzzyLocationManager", "turn into permission settings for " + notifyPackage);
                    context.startActivity(VivoFuzzyLocationManager.this.turnToSettings(notifyPackage, uid));
                    VivoFuzzyLocationManager.this.cancelAllNotification();
                    VivoFuzzyLocationManager.this.statusBarManager.collapsePanels();
                }
            }
        }
    };
    private IFuzzyLocationCallback fuzzyLocationCallback = new IFuzzyLocationCallback.Stub() { // from class: com.android.server.location.gnss.VivoFuzzyLocationManager.3
        @Override // com.vivo.fuzzylocationservice.IFuzzyLocationCallback
        public void onFuzzyLocationAvailable(Bundle fuzzyLocationReport) throws RemoteException {
            fuzzyLocationReport.setClassLoader(FuzzyLocationReport.class.getClassLoader());
            FuzzyLocationReport fuzzyReport = (FuzzyLocationReport) fuzzyLocationReport.getParcelable(FuzzyLocationReport.DATA_KEY);
            VLog.d("VivoFuzzyLocationManager", "fuzzyLocationCallback: " + fuzzyReport.toString());
            VivoFuzzyLocationManager.this.fuzzyCache = VivoFuzzyLocationManager.this.new FuzzyCache(fuzzyReport.getRealMcc(), fuzzyReport.getRealMnc(), fuzzyReport.getRealCid(), fuzzyReport.getRealLac(), fuzzyReport.getRealUpdateTime(), fuzzyReport.getFuzzyLatitude(), fuzzyReport.getFuzzyLongitude(), fuzzyReport.getFuzzyMcc(), fuzzyReport.getFuzzyMnc(), fuzzyReport.getFuzzyCid(), fuzzyReport.getFuzzyLac(), fuzzyReport.getFuzzyUpdateTime());
            VivoFuzzyLocationManager.this.fuzzyCache.distance = fuzzyReport.getDistance();
            VivoFuzzyLocationManager.this.fuzzyCache.locType = fuzzyReport.getLocationSource();
            VivoFuzzyLocationManager.this.fuzzyCache.fuzzyVersion = fuzzyReport.getFuzzyVersion();
            if (VivoFuzzyLocationManager.this.lastFuzzyLongitude != fuzzyReport.getFuzzyLongitude() && VivoFuzzyLocationManager.this.lastFuzzyLatitude != fuzzyReport.getFuzzyLatitude()) {
                VivoFuzzyLocationManager.this.updateVCodeServer(fuzzyReport);
            }
        }
    };
    private IVivoProcessObserver mVivoProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.android.server.location.gnss.VivoFuzzyLocationManager.4
        public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            if (foregroundActivities) {
                if (TextUtils.isEmpty(packageName)) {
                    packageName = VivoFuzzyLocationManager.this.getAppName(pid, uid);
                }
                VivoFuzzyLocationManager.this.mForegroundAppName = packageName;
                VivoFuzzyLocationManager.this.mForegroundAppUid = uid;
            }
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
        }

        public void onProcessDied(int pid, int uid, String packageName, String processName) {
            String[] packageNames;
            if (TextUtils.isEmpty(packageName)) {
                packageName = VivoFuzzyLocationManager.this.getAppName(pid, uid);
            }
            if (packageName == null) {
                return;
            }
            if (packageName.contains(VivoWmsFoldUiUtil.COLON_SEPARATOR) && (packageNames = packageName.split(VivoWmsFoldUiUtil.COLON_SEPARATOR)) != null && packageNames.length > 0 && packageNames[0] != null) {
                packageName = packageNames[0];
            }
            if (VivoFuzzyLocationManager.this.notifyHashMap.containsKey(Integer.valueOf(uid))) {
                Message message = new Message();
                message.what = 2;
                message.arg1 = pid;
                message.arg2 = uid;
                message.obj = packageName;
                VivoFuzzyLocationManager.this.handler.sendMessageDelayed(message, 1000L);
                if (((Long) VivoFuzzyLocationManager.this.notifyHashMap.get(Integer.valueOf(uid))).longValue() == 1) {
                    VivoFuzzyLocationManager.this.notifyHashMap.put(Integer.valueOf(uid), 2L);
                    Settings.Global.putLong(VivoFuzzyLocationManager.this.context.getContentResolver(), "fuzzy_location_" + uid, 2L);
                    VLog.d("VivoFuzzyLocationManager", packageName + " died, allow to show notification when next launch");
                }
            }
        }

        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
        }
    };
    private VivoFuzzyLocationStatus vivoFuzzyLocationStatus = VivoFuzzyLocationStatus.getInstance();

    public static synchronized VivoFuzzyLocationManager getInstance(Context context) {
        if (vivoFuzzyLocationManager == null && context != null) {
            vivoFuzzyLocationManager = new VivoFuzzyLocationManager(context);
        }
        return vivoFuzzyLocationManager;
    }

    private VivoFuzzyLocationManager(Context context) {
        this.packageManager = null;
        this.context = context;
        initConfiguration();
        this.notifyHashMap = new HashMap<>();
        this.handler = new FuzzyLocationNofityHandler(VivoLocThread.getInstance().getLocationServiceLooper());
        this.mResources = context.getResources();
        this.packageManager = context.getPackageManager();
        SystemProperties.set(FuzzySupport, "true");
        SystemProperties.set(FuzzySupportClone, "true");
        readyForEnable();
    }

    private void readyForEnable() {
        registerProcessObserver();
        this.usageStatsManager = (UsageStatsManager) this.context.getSystemService("usagestats");
        this.statusBarManager = (StatusBarManager) this.context.getSystemService("statusbar");
        this.intentFilter = new IntentFilter();
        this.intentFilter.addAction("com.vivo.location.ACTION_FUZZY_PERMISSION");
        this.context.registerReceiver(this.broadcastReceiver, this.intentFilter, 2);
    }

    private void readyForDisable() {
        unRegisterProcessObserver();
        this.context.unregisterReceiver(this.broadcastReceiver);
        if (this.isBind.booleanValue()) {
            unBindService(this.serviceConnection);
        }
    }

    public void recoardTheCoarseData(HashMap<String, String> params, String packageName) {
        synchronized (lock) {
            if (!this.reportParams.containsKey(packageName)) {
                this.reportParams.put(packageName, params);
            }
            if (this.reportParams.size() > 200) {
                this.handler.sendEmptyMessage(101);
            } else if (!this.handler.hasMessages(101)) {
                this.handler.sendEmptyMessageDelayed(101, 86400000L);
            }
        }
    }

    public Location getFuzzyLocation(Location location, String provider, String packageName) {
        HashMap<String, String> params = new HashMap<>();
        params.put(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, packageName);
        params.put(VivoFirewall.TYPE_PROVIDER, provider);
        params.put("time", String.valueOf(System.currentTimeMillis()));
        if (location != null && this.fuzzyCache != null && (this.fuzzyCache.isValidForLocal() || this.fuzzyCache.isValidForNet())) {
            location.setLatitude(this.fuzzyCache.fuzzyLatitude);
            location.setLongitude(this.fuzzyCache.fuzzyLongitude);
            Bundle extras = location.getExtras();
            if (extras == null) {
                location.setExtras(new Bundle());
                extras = location.getExtras();
            }
            extras.putBoolean("FLM", true);
            extras.putString("flAcc", this.fuzzyCache.distance);
            params.put("distance", this.fuzzyCache.distance);
            params.put("locType", this.fuzzyCache.locType);
            params.put("fuzzyVersion", this.fuzzyCache.fuzzyVersion);
        } else {
            VLog.d("VivoFuzzyLocationManager", "get an empty fuzzy result");
            params.put("distance", "null");
            params.put("locType", "null");
            params.put("fuzzyVersion", "null");
        }
        recoardTheCoarseData(params, packageName);
        return location;
    }

    public String getFuzzyCell() {
        if (this.fuzzyCache == null) {
            return null;
        }
        if (this.fuzzyCache.isValidForLocal() || this.fuzzyCache.isValidForNet()) {
            String fuzzyCell = this.fuzzyCache.fuzzyMcc + "_" + this.fuzzyCache.fuzzyMnc + "_" + this.fuzzyCache.fuzzyCid + "_" + this.fuzzyCache.fuzzyLac + "_" + this.fuzzyCache.fuzzyUpdateTime;
            return fuzzyCell;
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void bindService(ServiceConnection serviceConnection) {
        synchronized (lock) {
            Arrays.sort(this.bindLimit);
            long currentTime = System.currentTimeMillis();
            if (this.bindLimit[0] < currentTime - this.bindTimeLimit) {
                Intent intent = new Intent();
                intent.setClassName(FuzzyAPP, "com.vivo.fuzzylocationmanager.service.FuzzyLocationServiceStub");
                this.isBind = Boolean.valueOf(this.context.bindService(intent, serviceConnection, 1));
                this.bindLimit[0] = currentTime;
            } else {
                long waitTime = ((this.bindTimeLimit - (currentTime - this.bindLimit[0])) / 1000) + 60;
                this.handler.sendEmptyMessageDelayed(3, 1000 * waitTime);
                VLog.d("VivoFuzzyLocationManager", "wait " + waitTime + " seconds to rebind");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unBindService(ServiceConnection serviceConnection) {
        synchronized (lock) {
            if (this.isBind.booleanValue()) {
                VLog.d("VivoFuzzyLocationManager", "unBind " + this.isBind);
                this.isBind = false;
                if (!this.handler.hasMessages(3) && hasFuzzyApp) {
                    this.handler.sendEmptyMessageDelayed(3, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                }
                this.context.unbindService(serviceConnection);
            }
        }
    }

    public static boolean checkAppInstalled(Context context, String packageName) {
        if (packageName == null || packageName.isEmpty()) {
            return false;
        }
        PackageManager packageManager = context.getPackageManager();
        List<PackageInfo> info = packageManager.getInstalledPackages(0);
        if (info == null || info.isEmpty()) {
            return false;
        }
        for (int i = 0; i < info.size(); i++) {
            if (packageName.equals(info.get(i).packageName)) {
                return true;
            }
        }
        return false;
    }

    class FuzzyCache {
        private long fuzzyCid;
        private int fuzzyLac;
        private double fuzzyLatitude;
        private double fuzzyLongitude;
        private String fuzzyMcc;
        private String fuzzyMnc;
        private long fuzzyUpdateTime;
        private long realCid;
        private int realLac;
        private String realMcc;
        private String realMnc;
        private long realUpdateTime;
        private String distance = "null";
        private String locType = "null";
        private String fuzzyVersion = "null";

        public FuzzyCache(String realMcc, String realMnc, long realCid, int realLac, long realUpdateTime, double fuzzyLatitude, double fuzzyLongitude, String fuzzyMcc, String fuzzyMnc, long fuzzyCid, int fuzzyLac, long fuzzyUpdateTime) {
            this.realMcc = realMcc;
            this.realMnc = realMnc;
            this.realCid = realCid;
            this.realLac = realLac;
            this.realUpdateTime = realUpdateTime;
            this.fuzzyLatitude = fuzzyLatitude;
            this.fuzzyLongitude = fuzzyLongitude;
            this.fuzzyMcc = fuzzyMcc;
            this.fuzzyMnc = fuzzyMnc;
            this.fuzzyCid = fuzzyCid;
            this.fuzzyLac = fuzzyLac;
            this.fuzzyUpdateTime = fuzzyUpdateTime;
        }

        public boolean isValidForNet() {
            if (this.realMcc != null && !this.realMcc.isEmpty() && this.realMnc != null && !this.realMnc.isEmpty() && this.realCid != 0 && this.realLac != 0 && this.realUpdateTime != 0 && this.fuzzyMcc != null && !this.fuzzyMcc.isEmpty() && this.fuzzyMnc != null && !this.fuzzyMnc.isEmpty() && this.fuzzyCid != 0 && this.fuzzyLac != 0 && this.fuzzyUpdateTime != 0 && this.fuzzyLatitude >= -90.0d && this.fuzzyLatitude <= 90.0d && this.fuzzyLongitude >= -180.0d && this.fuzzyLongitude <= 180.0d) {
                VLog.d("VivoFuzzyLocationManager", "get a network fuzzy result");
                return true;
            }
            return false;
        }

        public boolean isValidForLocal() {
            if (this.fuzzyLatitude >= -90.0d && this.fuzzyLatitude <= 90.0d && this.fuzzyLongitude >= -180.0d && this.fuzzyLongitude <= 180.0d) {
                VLog.d("VivoFuzzyLocationManager", "get a local fuzzy result");
                return true;
            }
            return false;
        }
    }

    public void requestLocation(int uid, String provider, boolean enabled, int userId) {
        synchronized (lock) {
            if (this.appParams.size() > 200) {
                this.handler.sendEmptyMessage(102);
            } else if (!this.handler.hasMessages(102)) {
                this.handler.sendEmptyMessageDelayed(102, 86400000L);
            }
            if (!this.appParams.containsKey(Integer.valueOf(uid))) {
                HashMap<String, String> appParam = new HashMap<>();
                appParam.put(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, getUidPackageName(uid));
                if (!enabled) {
                    appParam.put(Constants.Metadata.ENABLED, this.enabledForVcode ? "1" : "0");
                    appParam.put("appEnabled", "0");
                    this.appParams.put(Integer.valueOf(uid), appParam);
                    return;
                } else {
                    appParam.put("popSuccess", "0");
                    appParam.put("goToSettings", "0");
                    appParam.put("died", "0");
                    appParam.put(Constants.Metadata.ENABLED, this.enabledForVcode ? "1" : "0");
                    appParam.put("appEnabled", "1");
                    this.appParams.put(Integer.valueOf(uid), appParam);
                }
            }
            if (enabled) {
                this.handler.obtainMessage(1, userId, uid, getUidPackageName(uid)).sendToTarget();
            }
        }
    }

    public void removeLocation(String packageName) {
    }

    private void showNotification(String packageName, int userId, int uid, int msg) throws Resources.NotFoundException {
        boolean isWifiScan = false;
        String notificationText = this.mResources.getString(51250246);
        if (msg == 7) {
            notificationText = this.mResources.getString(51250249);
            isWifiScan = true;
        }
        NotificationChannel notificationChannel = new NotificationChannel("vivo_fuzzy_location_notify", "FUZZY_LOCATION", 4);
        this.notificationManager = (NotificationManager) this.context.getSystemService(NotificationManager.class);
        this.notificationManager.createNotificationChannel(notificationChannel);
        Notification.Action turnToSettings = new Notification.Action.Builder((Icon) null, this.mResources.getString(51250248), PendingIntent.getBroadcast(this.context, 0, getPrivateBroadcast(packageName, uid), 201326592)).build();
        Bundle bundle = new Bundle();
        bundle.putInt("vivo.summaryIconRes", 50465611);
        Notification.Builder notificationBuilder = new Notification.Builder(this.context, "vivo_fuzzy_location_notify").setSmallIcon(50465612).setContentTitle(this.mResources.getString(51250247, getAppName(this.context, packageName, userId))).setContentText(notificationText).setPriority(0).addAction(turnToSettings).setAutoCancel(true).setContentIntent(TaskStackBuilder.create(this.context).addNextIntentWithParentStack(turnToSettings(packageName, uid)).getPendingIntent(0, 201326592, null, UserHandle.CURRENT)).setExtras(bundle);
        if (this.notificationManager != null) {
            this.notificationManager.notify(this.notifyId, notificationBuilder.build());
        }
        if (this.appParams.containsKey(Integer.valueOf(uid))) {
            HashMap<String, String> appParam = this.appParams.get(Integer.valueOf(uid));
            appParam.put("popSuccess", "1");
            this.appParams.put(Integer.valueOf(uid), appParam);
        }
        VLog.d("VivoFuzzyLocationManager", "show Notification: " + packageName + " ,type:" + (isWifiScan ? "wifiScan" : "requestLocation"));
    }

    private Intent getPrivateBroadcast(String packageName, int uid) {
        Intent intent = new Intent("com.vivo.location.ACTION_FUZZY_PERMISSION").setPackage(VivoPermissionUtils.OS_PKG);
        intent.putExtra("fuzzy_package_name", packageName);
        intent.putExtra("fuzzy_package_uid", uid);
        return intent;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cancelNotification(int id) {
        if (this.notificationManager != null) {
            VLog.d("VivoFuzzyLocationManager", "cancel Notification: " + id);
            this.notificationManager.cancel(id);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cancelAllNotification() {
        if (this.notificationManager != null) {
            VLog.d("VivoFuzzyLocationManager", "cancel ALl Notification");
            this.notificationManager.cancelAll();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public Intent turnToSettings(String packageName, int uid) {
        Intent manageAppPermission = new Intent("android.intent.action.MANAGE_APP_PERMISSION");
        manageAppPermission.setPackage("com.android.permissioncontroller");
        manageAppPermission.addFlags(Dataspace.RANGE_EXTENDED);
        manageAppPermission.putExtra("android.intent.extra.PERMISSION_GROUP_NAME", "android.permission-group.LOCATION");
        manageAppPermission.putExtra("android.intent.extra.PACKAGE_NAME", packageName);
        manageAppPermission.putExtra("com.android.permissioncontroller.extra.SESSION_ID", new Random().nextLong());
        manageAppPermission.putExtra("android.intent.extra.USER", UserHandle.SYSTEM);
        manageAppPermission.putExtra("android.intent.extra.USER", UserHandle.getUserHandleForUid(uid));
        synchronized (lock) {
            if (this.appParams.containsKey(Integer.valueOf(uid))) {
                HashMap<String, String> appParam = this.appParams.get(Integer.valueOf(uid));
                appParam.put("goToSettings", "1");
                this.appParams.put(Integer.valueOf(uid), appParam);
            }
        }
        return manageAppPermission;
    }

    public String getAppName(Context context, String packageName, int userId) {
        if (context == null) {
            return null;
        }
        try {
            PackageManager packageManager = context.getPackageManager();
            ApplicationInfo applicationInfo = packageManager.getApplicationInfoAsUser(packageName, 0, userId);
            CharSequence label = packageManager.getApplicationLabel(applicationInfo);
            if (userId == 999) {
                return String.valueOf(packageManager.getUserBadgedLabel(label, UserHandle.getUserHandleForUid(applicationInfo.uid)));
            }
            return String.valueOf(label);
        } catch (Throwable e) {
            VLog.d("VivoFuzzyLocationManager", "getAppName >> e:" + e.toString());
            return null;
        }
    }

    public String getAppName(int pid, int uid) {
        try {
            String packageName = this.context.getPackageManager().getNameForUid(uid);
            return packageName;
        } catch (Exception e) {
            VLog.e("VivoFuzzyLocationManager", VLog.getStackTraceString(e));
            return "";
        }
    }

    private void registerProcessObserver() {
        try {
            VLog.d("VivoFuzzyLocationManager", "registerProcessObserver");
            ActivityManagerNative.getDefault().registerVivoProcessObserver(this.mVivoProcessObserver, 5);
        } catch (Exception e) {
            VLog.e("VivoFuzzyLocationManager", "error registerProcessObserver " + e);
        }
    }

    private void unRegisterProcessObserver() {
        try {
            VLog.d("VivoFuzzyLocationManager", "unRegisterProcessObserver");
            ActivityManagerNative.getDefault().unregisterVivoProcessObserver(this.mVivoProcessObserver);
        } catch (Exception e) {
            VLog.e("VivoFuzzyLocationManager", "error unRegisterProcessObserver " + e);
        }
    }

    public void fuzzySettingsChanged(String packageName, int status) {
        fuzzySettingsChanged(getPackageUid(packageName), status);
    }

    public void fuzzySettingsChanged(int uid, int status) {
        if (status == 0 && this.notifyHashMap.containsKey(Integer.valueOf(uid))) {
            VLog.d("VivoFuzzyLocationManager", "fuzzy setting changed for " + uid + ", dismiss it!");
            cancelNotification(this.notifyId);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean onRunningApps(String packageName) {
        if (this.usageStatsManager != null) {
            long currentTime = System.currentTimeMillis();
            List<UsageStats> appList = this.usageStatsManager.queryUsageStats(4, currentTime - 200, currentTime);
            if (appList != null && !appList.isEmpty()) {
                int flag = 0;
                for (int index = 1; index < appList.size(); index++) {
                    if (packageName.equals(appList.get(index).getPackageName())) {
                        VLog.d("VivoFuzzyLocationManager", "onRunningApps " + System.currentTimeMillis() + " : " + appList.get(index).getPackageName() + " : " + appList.get(index).getLastTimeUsed());
                    }
                    if (appList.get(flag).getLastTimeUsed() < appList.get(index).getLastTimeUsed()) {
                        flag = index;
                    }
                }
                if (packageName.equals(appList.get(flag).getPackageName())) {
                    return true;
                }
                return false;
            }
            return false;
        }
        return false;
    }

    class FuzzyLocationNofityHandler extends Handler {
        public FuzzyLocationNofityHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            VLog.d("VivoFuzzyLocationManager", "handleMessage " + msg.what + ", notify count: " + VivoFuzzyLocationManager.this.notifyHashMap.size());
            switch (msg.what) {
                case 1:
                    String packageName = (String) msg.obj;
                    int userId = msg.arg1;
                    int uid = msg.arg2;
                    boolean isOnlyCoarse = VivoFuzzyLocationManager.this.onlyRequestedCoarsePermission(packageName, userId);
                    VivoFuzzyLocationManager.this.showNotificationIfNeeded(uid, userId, isOnlyCoarse, 1);
                    return;
                case 2:
                    String packageName2 = (String) msg.obj;
                    int uid2 = msg.arg2;
                    if (packageName2 != null && !packageName2.isEmpty() && VivoFuzzyLocationManager.this.notifyHashMap.containsKey(Integer.valueOf(msg.arg2))) {
                        if (!VivoFuzzyLocationManager.this.onRunningApps(packageName2)) {
                            synchronized (VivoFuzzyLocationManager.lock) {
                                if (VivoFuzzyLocationManager.this.appParams.containsKey(Integer.valueOf(uid2))) {
                                    HashMap<String, String> appParam = VivoFuzzyLocationManager.this.appParams.get(Integer.valueOf(uid2));
                                    appParam.put("died", "1");
                                    VivoFuzzyLocationManager.this.appParams.put(Integer.valueOf(uid2), appParam);
                                }
                            }
                            VLog.d("VivoFuzzyLocationManager", "MSG_PROCESS_DIED : pid=" + msg.arg1 + ", uid=" + msg.arg2 + ", packageName" + packageName2);
                            VivoFuzzyLocationManager.this.cancelNotification(VivoFuzzyLocationManager.this.notifyId);
                            return;
                        }
                        VLog.d("VivoFuzzyLocationManager", "MSG_PROCESS_DIED : packageName" + packageName2 + " is on running.");
                        return;
                    }
                    return;
                case 3:
                    if (!VivoFuzzyLocationManager.this.isBind.booleanValue() && VivoFuzzyLocationManager.this.fuzzyLocationEnabled && VivoFuzzyLocationManager.hasFuzzyApp) {
                        VivoFuzzyLocationManager.this.rebind = true;
                        VivoFuzzyLocationManager.this.bindService(VivoFuzzyLocationManager.this.serviceConnection);
                        return;
                    }
                    return;
                case 7:
                    String packageName3 = (String) msg.obj;
                    int userId2 = msg.arg1;
                    int uid3 = msg.arg2;
                    boolean isOnlyCoarse2 = VivoFuzzyLocationManager.this.onlyRequestedCoarsePermission(packageName3, userId2);
                    VivoFuzzyLocationManager.this.showNotificationIfNeeded(uid3, userId2, isOnlyCoarse2, 7);
                    return;
                case 101:
                    synchronized (VivoFuzzyLocationManager.lock) {
                        VivoFuzzyLocationManager.this.updateVCodeReport(VivoFuzzyLocationManager.this.reportParams);
                        VivoFuzzyLocationManager.this.reportParams.clear();
                    }
                    return;
                case 102:
                    synchronized (VivoFuzzyLocationManager.lock) {
                        VivoFuzzyLocationManager.this.updateVCodeAPPs(VivoFuzzyLocationManager.this.appParams);
                        VivoFuzzyLocationManager.this.appParams.clear();
                    }
                    return;
                default:
                    return;
            }
        }
    }

    public boolean isBind() {
        return this.isBind.booleanValue();
    }

    public void unBindFromFramework() {
        this.enabledForVcode = false;
        unBindService(this.serviceConnection);
        this.handler.removeCallbacksAndMessages(null);
    }

    public void bindFromFramework() {
        if (!this.isBind.booleanValue()) {
            this.enabledForVcode = true;
            bindService(this.serviceConnection);
        }
    }

    private void initConfiguration() {
        VLog.d("VivoFuzzyLocationManager", "initConfiguration");
        this.notificationWhiteList.add("com.baidu.BaiduMap");
        this.notificationWhiteList.add("com.autonavi.minimap");
        this.notificationWhiteList.add("com.tencent.map");
        this.fuzzyConfiguration = new HashMap<>();
        VivoLocConf config = VivoLocConf.getInstance();
        config.registerListener(VivoLocConf.FUZZY_LOCATION, new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.gnss.VivoFuzzyLocationManager$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) {
                this.f$0.updateFuzzyEnabled(contentValuesList);
            }
        });
        config.registerListener(VivoLocConf.FUZZY_CONFIG, new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.gnss.VivoFuzzyLocationManager$$ExternalSyntheticLambda1
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) {
                this.f$0.updateFuzzyConfig(contentValuesList);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFuzzyEnabled(ContentValuesList list) {
        String[] config;
        String enabled = list.getValue("Enabled");
        this.fuzzyLocationEnabled = "true".equals(enabled);
        String currentModel = SystemProperties.get("ro.vivo.product.model", "");
        String itemConfig = list.getValue("DisabledProject_" + currentModel);
        String notifyWhitePackageName = list.getValue("NotifyWhitePackageName");
        VLog.d("VivoFuzzyLocationManager", "configuration: " + this.fuzzyLocationEnabled + ", currentModel: " + currentModel + ", item: " + itemConfig + ", notifyWhitePackageName: " + notifyWhitePackageName);
        String notifyWhiteInterval = list.getValue("NotifyWhiteInterval");
        String notifyBlackInterval = list.getValue("NotifyBlackInterval");
        try {
            this.OUTOFDATE_WHITE = Long.parseLong(notifyWhiteInterval);
            this.OUTOFDATE_NON_WHITE = Long.parseLong(notifyBlackInterval);
            VLog.d("VivoFuzzyLocationManager", "Interval updated: " + this.OUTOFDATE_WHITE + ", " + this.OUTOFDATE_NON_WHITE);
        } catch (NumberFormatException e) {
            VLog.d("VivoFuzzyLocationManager", "NumberFormatException when decode the white list " + notifyWhiteInterval + " , " + notifyBlackInterval);
        }
        if (itemConfig != null && (config = itemConfig.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)) != null && config.length == 3) {
            this.fuzzyLocationEnabled = config[0] != null && "true".equals(config[0]);
            if (this.fuzzyConfiguration != null) {
                this.fuzzyConfiguration.put("server_enabled", (config[1] == null || !"true".equals(config[1])) ? "false" : "true");
                this.fuzzyConfiguration.put("sql_enabled", (config[2] == null || !"true".equals(config[2])) ? "false" : "true");
                if (this.fuzzyLocationService != null && this.isBind.booleanValue()) {
                    try {
                        this.fuzzyLocationService.onConfigurationUpdated(this.fuzzyConfiguration);
                    } catch (RemoteException e2) {
                        e2.printStackTrace();
                    }
                }
            }
        }
        if (this.fuzzyLocationEnabled) {
            readyForEnable();
            if (!this.isBind.booleanValue()) {
                bindService(this.serviceConnection);
            }
        } else {
            readyForDisable();
        }
        VLog.d("VivoFuzzyLocationManager", "enabled: " + this.fuzzyLocationEnabled);
        if (notifyWhitePackageName != null && !notifyWhitePackageName.isEmpty()) {
            String[] whiteList = notifyWhitePackageName.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            for (String pkg : whiteList) {
                if (pkg != null && !pkg.isEmpty() && !this.notificationWhiteList.contains(pkg)) {
                    this.notificationWhiteList.add(pkg);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFuzzyConfig(ContentValuesList list) {
        if (this.fuzzyConfiguration != null) {
            this.fuzzyConfiguration.put("domain", list.getValue("domain"));
            this.fuzzyConfiguration.put("method", list.getValue("method"));
            this.fuzzyConfiguration.put("url", list.getValue("url"));
            this.fuzzyConfiguration.put("canonical", list.getValue("canonical"));
            this.fuzzyConfiguration.put("apiKey", list.getValue("apiKey"));
            this.fuzzyConfiguration.put("apiId", list.getValue("apiId"));
            this.fuzzyConfiguration.put("locTime", list.getValue("locTime"));
            this.fuzzyConfiguration.put("ioTime", list.getValue("ioTime"));
            this.fuzzyConfiguration.put("signKey", list.getValue("signKey"));
            this.fuzzyConfiguration.put("keyLength", list.getValue("keyLength"));
            this.fuzzyConfiguration.put("listenInterval", list.getValue("listenInterval"));
            this.fuzzyConfiguration.put("distanceInterval", list.getValue("distanceInterval"));
            if (this.fuzzyLocationService != null && this.isBind.booleanValue()) {
                try {
                    this.fuzzyLocationService.onConfigurationUpdated(this.fuzzyConfiguration);
                } catch (RemoteException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public boolean isFuzzyLocationEnabled() {
        if (!this.fuzzyLocationEnabled) {
            VLog.d("VivoFuzzyLocationManager", "fuzzyLocationEnabled " + this.fuzzyLocationEnabled);
        }
        return this.fuzzyLocationEnabled;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVCodeBind(HashMap<String, String> params) {
        EventTransfer.getInstance().singleEvent(vCodeModel, vCodeBind, System.currentTimeMillis(), 0L, params);
        VivoLocationDebugPanel.getInstance().reportVCode(vCodeBind, params);
        params.clear();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVCodeAPPs(HashMap<Integer, HashMap<String, String>> params) {
        for (HashMap<String, String> param : params.values()) {
            EventTransfer.getInstance().singleEvent(vCodeModel, vCodeAPPs, System.currentTimeMillis(), 0L, param);
            VivoLocationDebugPanel.getInstance().reportVCode(vCodeAPPs, param);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVCodeReport(HashMap<String, HashMap<String, String>> params) {
        for (HashMap<String, String> param : params.values()) {
            EventTransfer.getInstance().singleEvent(vCodeModel, vCodeReport, System.currentTimeMillis(), 0L, param);
            VivoLocationDebugPanel.getInstance().reportVCode(vCodeReport, param);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVCodeServer(FuzzyLocationReport fuzzyReport) {
        HashMap<String, String> params = new HashMap<>();
        params.put("time", String.valueOf(fuzzyReport.getFuzzyUpdateTime()));
        params.put("updateCellSuccess", fuzzyReport.getUpdateCellSuccess());
        params.put("locationSource", fuzzyReport.getLocationSource());
        params.put("distance", fuzzyReport.getDistance());
        params.put("sqliteSize", fuzzyReport.getSqliteSize());
        params.put("sqliteVersion", fuzzyReport.getSqliteVersion());
        params.put("networkStatus", fuzzyReport.getNetworkStatus());
        params.put("requestSign", fuzzyReport.getRequestSign());
        params.put("requestSuccess", fuzzyReport.getRequestSuccess());
        params.put("responseCode", fuzzyReport.getResponseCode());
        params.put("ServerCode", fuzzyReport.getServerCode());
        params.put("errorCode", fuzzyReport.getErrorCode());
        if ("4".equals(fuzzyReport.getLocationSource())) {
            params.put("serverVersion", "null");
            params.put("localVersion", fuzzyReport.getFuzzyVersion());
        } else {
            params.put("serverVersion", fuzzyReport.getFuzzyVersion());
            params.put("localVersion", "null");
        }
        EventTransfer.getInstance().singleEvent(vCodeModel, vCodeServer, System.currentTimeMillis(), 0L, params);
        VivoLocationDebugPanel.getInstance().reportVCode(vCodeServer, params);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getAPPVersion(Context context, String packageName) throws PackageManager.NameNotFoundException {
        if (packageName == null || packageName.isEmpty()) {
            return "null";
        }
        PackageManager packageManager = context.getPackageManager();
        try {
            PackageInfo packageInfo = packageManager.getPackageInfo(packageName, 0);
            if (packageInfo != null) {
                String version = packageInfo.versionName + VivoWmsFoldUiUtil.COLON_SEPARATOR + packageInfo.getLongVersionCode();
                VLog.d("VivoFuzzyLocationManager", "bind com.vivo.fuzzylocationmanager, version " + version);
                return version;
            }
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }
        return "null";
    }

    public boolean onlyRequestedCoarsePermission(String packageName, int userId) {
        PackageInfo packageInfo;
        if (this.packageManager != null && (packageInfo = getPackageInfo(packageName, userId)) != null && packageInfo.applicationInfo != null && packageInfo.requestedPermissions != null) {
            boolean supportsRuntimePermissions = packageInfo.applicationInfo.targetSdkVersion > 22;
            if (!supportsRuntimePermissions) {
                VLog.d("VivoFuzzyLocationManager", packageName + " is not supported the runtime permissions");
            } else {
                int permissionCount = packageInfo.requestedPermissions.length;
                boolean fineRequested = false;
                boolean fineGranted = false;
                boolean coarseRequested = false;
                boolean coarseGranted = false;
                for (int i = 0; i < permissionCount; i++) {
                    String requestedPermission = packageInfo.requestedPermissions[i];
                    if (requestedPermission != null && "android.permission.ACCESS_FINE_LOCATION".equals(requestedPermission)) {
                        fineRequested = true;
                        fineGranted = this.packageManager.checkPermission("android.permission.ACCESS_FINE_LOCATION", packageName) == 0;
                    }
                    if (requestedPermission != null && "android.permission.ACCESS_COARSE_LOCATION".equals(requestedPermission)) {
                        coarseRequested = true;
                        coarseGranted = this.packageManager.checkPermission("android.permission.ACCESS_COARSE_LOCATION", packageName) == 0;
                    }
                }
                VLog.d("VivoFuzzyLocationManager", packageName + " fineRequested:" + fineRequested + ", coarseRequested:" + coarseRequested + ", fineGranted:" + fineGranted + ", coarseGranted:" + coarseGranted);
                if (!fineRequested && coarseRequested && coarseGranted) {
                    return true;
                }
            }
        }
        return false;
    }

    private PackageInfo getPackageInfo(String packageName, int userId) {
        if (this.packageManager == null) {
            return null;
        }
        try {
            return this.packageManager.getPackageInfoAsUser(packageName, 4096, userId);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    public PermissionInfo getPermissionInfo(String permission) {
        if (permission != null && this.packageManager != null) {
            try {
                return this.packageManager.getPermissionInfo(permission, 0);
            } catch (PackageManager.NameNotFoundException e) {
                return null;
            }
        }
        return null;
    }

    private boolean isForeground(int uid) {
        return uid != -1 && uid == this.mForegroundAppUid;
    }

    public boolean getFuzzyLocStatus(String packageName) {
        if (this.vivoFuzzyLocationStatus != null) {
            return this.vivoFuzzyLocationStatus.getFuzzyLocStatus(packageName);
        }
        return false;
    }

    public boolean getFuzzyLocStatus(int uid) {
        if (this.vivoFuzzyLocationStatus != null) {
            return this.vivoFuzzyLocationStatus.getFuzzyLocStatus(uid);
        }
        return false;
    }

    public void getScanResults(String packageName, int userId) {
        int uid = getPackageUidAsUser(packageName, userId);
        boolean isForeground = isForeground(uid);
        boolean isPkgFuzzyEnable = getFuzzyLocStatus(uid);
        VLog.d("VivoFuzzyLocationManager", "getScanResults: packageName:" + packageName + ", uid" + userId + ", foregroundAppName:" + this.mForegroundAppName + ", isForeground:" + isForeground + ", isPkgFuzzyEnable:" + isPkgFuzzyEnable);
        if (isForeground && isPkgFuzzyEnable) {
            VLog.d("VivoFuzzyLocationManager", "getScanResults: " + packageName);
            this.handler.obtainMessage(7, userId, uid, packageName).sendToTarget();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showNotificationIfNeeded(int uid, int userId, boolean isOnlyCoarse, int msg) {
        long outOfDateTime;
        long lastShowTime;
        long elapsedTime;
        String packageName = getUidPackageName(uid);
        if (packageName != null && !packageName.isEmpty() && !isOnlyCoarse) {
            synchronized (lock) {
                long currentTime = System.currentTimeMillis();
                if (this.notificationWhiteList.contains(packageName)) {
                    outOfDateTime = this.OUTOFDATE_WHITE;
                } else {
                    outOfDateTime = this.OUTOFDATE_NON_WHITE;
                }
                if (this.notifyHashMap.containsKey(Integer.valueOf(uid))) {
                    lastShowTime = this.notifyHashMap.get(Integer.valueOf(uid)).longValue();
                    elapsedTime = Math.abs(currentTime - lastShowTime);
                } else {
                    lastShowTime = Settings.Global.getLong(this.context.getContentResolver(), "fuzzy_location_" + uid, 0L);
                    elapsedTime = Math.abs(currentTime - lastShowTime);
                }
                if (lastShowTime == 0) {
                    if (msg == 7) {
                        VLog.d("VivoFuzzyLocationManager", packageName + " ShowNotification is allowed because wifi scan after first boot");
                        showNotification(packageName, userId, uid, msg);
                        this.notifyHashMap.put(Integer.valueOf(uid), Long.valueOf(currentTime));
                        Settings.Global.putLong(this.context.getContentResolver(), "fuzzy_location_" + uid, currentTime);
                    } else {
                        VLog.d("VivoFuzzyLocationManager", packageName + " ShowNotification is not allowed because of the first boot");
                        this.notifyHashMap.put(Integer.valueOf(uid), 1L);
                        Settings.Global.putLong(this.context.getContentResolver(), "fuzzy_location_" + uid, 1L);
                    }
                } else if (lastShowTime == 1) {
                    VLog.d("VivoFuzzyLocationManager", packageName + " ShowNotification is not allowed because of abnormal exit");
                    this.notifyHashMap.put(Integer.valueOf(uid), 1L);
                } else {
                    long elapsedTime2 = elapsedTime;
                    if (elapsedTime2 >= outOfDateTime) {
                        VLog.d("VivoFuzzyLocationManager", packageName + " ShowNotification is allowed. Elapsed time:" + elapsedTime2 + ", last show:" + lastShowTime);
                        showNotification(packageName, userId, uid, msg);
                        this.notifyHashMap.put(Integer.valueOf(uid), Long.valueOf(currentTime));
                        Settings.Global.putLong(this.context.getContentResolver(), "fuzzy_location_" + uid, currentTime);
                    } else {
                        VLog.d("VivoFuzzyLocationManager", packageName + " ShowNotification is not allowed. Elapsed time:" + elapsedTime2 + ", last show:" + lastShowTime);
                    }
                }
            }
        }
    }

    public int getPackageUid(String packageName) throws PackageManager.NameNotFoundException {
        PackageManager packageManager = this.context.getPackageManager();
        try {
            int uid = packageManager.getPackageUid(packageName, 0);
            return uid;
        } catch (Exception e) {
            VLog.d("VivoFuzzyLocationManager", "getPackageUid:" + e.toString());
            return -1;
        }
    }

    public int getPackageUidAsUser(String packageName, int userId) {
        PackageManager packageManager = this.context.getPackageManager();
        try {
            int uid = packageManager.getPackageUidAsUser(packageName, 0, userId);
            return uid;
        } catch (Exception e) {
            VLog.d("VivoFuzzyLocationManager", "getPackageUid:" + e.toString());
            return -1;
        }
    }

    public String getUidPackageName(int uid) {
        PackageManager packageManager = this.context.getPackageManager();
        String[] packageNames = packageManager.getPackagesForUid(uid);
        if (packageNames != null && packageNames.length > 0) {
            return packageNames[0];
        }
        VLog.d("VivoFuzzyLocationManager", "No package found by uid " + uid);
        return "";
    }

    public boolean isSupportFuzzyClone() throws PackageManager.NameNotFoundException {
        if (!SystemProperties.getBoolean(FuzzySupportClone, false)) {
            return false;
        }
        try {
            PackageManager packageManager = this.context.getPackageManager();
            ApplicationInfo manager = packageManager.getApplicationInfo(VivoPermissionService.INTENT_PERMISSION_MANAGER, 128);
            Bundle managerMeta = manager.metaData;
            ApplicationInfo controller = packageManager.getApplicationInfo("com.android.permissioncontroller", 128);
            Bundle controllerMeta = controller.metaData;
            if (managerMeta == null || controllerMeta == null) {
                return false;
            }
            if (managerMeta.getBoolean("vivo.support.manage.clone") && controllerMeta.getBoolean("vivo.support.manage.clone")) {
                return true;
            }
            VLog.d("VivoFuzzyLocationManager", "no support for fuzzy clone");
            return false;
        } catch (Exception e) {
            VLog.d("VivoFuzzyLocationManager", "isSupportFuzzyClone:" + e);
            return false;
        }
    }
}
