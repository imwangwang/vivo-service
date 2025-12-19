package com.android.server.location;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.location.Address;
import android.location.Location;
import android.location.VIVORsaForLocation;
import android.location.provider.ForwardGeocodeRequest;
import android.location.provider.IGeocodeCallback;
import android.location.provider.ReverseGeocodeRequest;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.IndentingPrintWriter;
import com.android.internal.util.ArrayUtils;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.location.IVivoLocationManagerService;
import com.android.server.location.gnss.GnssConfiguration;
import com.android.server.location.gnss.GnssManagerService;
import com.android.server.location.gnss.VivoCn0WeakManager;
import com.android.server.location.gnss.VivoFuzzyLocationManager;
import com.android.server.location.gnss.VivoFuzzyLocationStatus;
import com.android.server.location.gnss.VivoGnssConfiguration;
import com.android.server.location.gnss.VivoGnssStatusProviderImpl;
import com.android.server.location.provider.LocationProviderManager;
import com.android.server.location.provider.VivoLocationProviderManagerImpl;
import com.android.server.location.scenedetect.VivoWeakSigSceneDetector;
import com.android.server.location.sdk.VivoLocationManager;
import com.android.server.location.vcode.VivoLocationVCodeManager;
import com.android.server.policy.VivoPolicyConstant;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.security.client.VivoPermissionManager;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.io.FileDescriptor;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vgc.AbsVivoVgcManager;

/* loaded from: classes.dex */
public class VivoLocationManagerServiceImpl implements IVivoLocationManagerService {
    private static final String ANDROID_LOCATION_CTS = "android.location.cts";
    private static final String APP_ACTIVITY = "com.vivo.carrierlocation.MainActivity";
    private static final String APP_PKG = "com.vivo.carrierlocation";
    private static final int CUR_MODEL = 100;
    private static final String TAG = "VivoLocationManagerServiceExt";
    private static VivoLocationManagerServiceImpl sInstance;
    private ContentResolver contentResolver;
    private int isSetupComplete;
    private Context mContext;
    private Handler mLocationHandler;
    private Resources mResources;
    private final LocationManagerService mService;
    private VivoLocConf mVivoConfig;
    private VivoLocationFeatureConfig mVivoLocationFeatureConfig;
    private VivoLocationManager mVivoLocationManager;
    VivoLocationManagerServiceUtils mVivoLocationUtils;
    private VivoMapsDataTransManager mVivoMapsDataTransManager;
    private VivoMockLocationRecoveryNotify mVivoMockLocationRecoveryNotify;
    private VivoNlpPowerMonitor mVivoNlpPowerMonitor;
    private VivoRequestRecordData mVivoRequestData;
    private AbsVivoVgcManager mVivoVgcManager;
    private VivoFuzzyLocationManager vivoFuzzyLocationManager;
    private VivoFuzzyLocationStatus vivoFuzzyLocationStatus;
    private VivoHighAccLocation vivoHighAccLocation;
    public static boolean D = false;
    private static final boolean ISOverseas = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private static VivoLocationLogger VLog = VivoLocationLogger.getInstance();
    private VivoLocationManagerServiceCallback mCallback = VivoLocationManagerServiceCallback.getInstance();
    private VivoLocationVCodeManager mVCodeManager = VivoLocationVCodeManager.getInstance();
    private VivoLocMonitorServiceProxy mVivoLocMonitorServiceProxy = null;
    private final BroadcastReceiver mBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.location.VivoLocationManagerServiceImpl.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            VivoLocationManagerServiceImpl.VLog.d(VivoLocationManagerServiceImpl.TAG, "receive broadcast intent, action: " + action);
            if (action == null) {
                return;
            }
            if (action.equals(VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED)) {
                String adbStatus = intent.getStringExtra("adblog_status");
                VivoLocationManagerServiceImpl.VLog.d(VivoLocationManagerServiceImpl.TAG, "mBroadcastReceiver adb:" + adbStatus);
                if ("on".equals(adbStatus)) {
                    LocationManagerService.D = true;
                    VivoLocationManagerServiceImpl.D = true;
                    VivoNetworkLocationData.DEBUG = true;
                    VivoRequestRecordData.DEBUG = true;
                    VivoLocConf.D = true;
                    VivoCn0WeakManager.DEBUG = true;
                    VivoLocationFeatureConfig.DBG = true;
                    VivoLocationDiagnosticManager.D = true;
                    VivoLocationDebugPanel.DBG = true;
                    VivoLocationProviderManagerImpl.D = true;
                    GnssConfiguration.DEBUG = true;
                    VivoGnssConfiguration.DBG = true;
                    VivoLocationVCodeManager.D = true;
                    VivoWeakSigSceneDetector.DBG = true;
                    VivoGnssStatusProviderImpl.D = true;
                } else {
                    VivoLocationLogger vivoLocationLogger = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationLogger unused = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationManagerServiceImpl.D = vivoLocationLogger.isLoggable(VivoLocationManagerServiceImpl.TAG, 3);
                    VivoLocationLogger vivoLocationLogger2 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationLogger unused2 = VivoLocationManagerServiceImpl.VLog;
                    LocationManagerService.D = vivoLocationLogger2.isLoggable(VivoLocationManagerServiceImpl.TAG, 3);
                    VivoLocationLogger vivoLocationLogger3 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationLogger unused3 = VivoLocationManagerServiceImpl.VLog;
                    VivoNetworkLocationData.DEBUG = vivoLocationLogger3.isLoggable(VivoLocationManagerServiceImpl.TAG, 3);
                    VivoLocationLogger vivoLocationLogger4 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationLogger unused4 = VivoLocationManagerServiceImpl.VLog;
                    VivoRequestRecordData.DEBUG = vivoLocationLogger4.isLoggable(VivoLocationManagerServiceImpl.TAG, 3);
                    VivoLocationLogger vivoLocationLogger5 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationLogger unused5 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocConf.D = vivoLocationLogger5.isLoggable(VivoLocationManagerServiceImpl.TAG, 3);
                    VivoLocationLogger vivoLocationLogger6 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationLogger unused6 = VivoLocationManagerServiceImpl.VLog;
                    VivoCn0WeakManager.DEBUG = vivoLocationLogger6.isLoggable(VivoLocationManagerServiceImpl.TAG, 3);
                    VivoLocationLogger vivoLocationLogger7 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationLogger unused7 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationFeatureConfig.DBG = vivoLocationLogger7.isLoggable(VivoLocationManagerServiceImpl.TAG, 3);
                    VivoLocationLogger vivoLocationLogger8 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationLogger unused8 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationDiagnosticManager.D = vivoLocationLogger8.isLoggable(VivoLocationManagerServiceImpl.TAG, 3);
                    VivoLocationLogger vivoLocationLogger9 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationLogger unused9 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationDebugPanel.DBG = vivoLocationLogger9.isLoggable(VivoLocationManagerServiceImpl.TAG, 3);
                    VivoLocationLogger vivoLocationLogger10 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationLogger unused10 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationProviderManagerImpl.D = vivoLocationLogger10.isLoggable(VivoLocationManagerServiceImpl.TAG, 3);
                    VivoLocationLogger vivoLocationLogger11 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationLogger unused11 = VivoLocationManagerServiceImpl.VLog;
                    GnssConfiguration.DEBUG = vivoLocationLogger11.isLoggable(VivoLocationManagerServiceImpl.TAG, 3);
                    VivoLocationLogger vivoLocationLogger12 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationLogger unused12 = VivoLocationManagerServiceImpl.VLog;
                    VivoGnssConfiguration.DBG = vivoLocationLogger12.isLoggable(VivoLocationManagerServiceImpl.TAG, 3);
                    VivoLocationLogger vivoLocationLogger13 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationLogger unused13 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationVCodeManager.D = vivoLocationLogger13.isLoggable(VivoLocationManagerServiceImpl.TAG, 3);
                    VivoLocationLogger vivoLocationLogger14 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationLogger unused14 = VivoLocationManagerServiceImpl.VLog;
                    VivoWeakSigSceneDetector.DBG = vivoLocationLogger14.isLoggable(VivoLocationManagerServiceImpl.TAG, 3);
                    VivoLocationLogger vivoLocationLogger15 = VivoLocationManagerServiceImpl.VLog;
                    VivoLocationLogger unused15 = VivoLocationManagerServiceImpl.VLog;
                    VivoGnssStatusProviderImpl.D = vivoLocationLogger15.isLoggable(VivoLocationManagerServiceImpl.TAG, 3);
                }
            }
            if (action.equals("com.android.server.vcode.debug.report")) {
                String eventId = String.valueOf(intent.getExtra(VivoMediaMetricsHWContent.EVENTID));
                VivoLocationManagerServiceImpl.this.mVCodeManager.debugReportEvent(eventId);
            }
        }
    };
    private ContentObserver contentObserver = new ContentObserver(new Handler()) { // from class: com.android.server.location.VivoLocationManagerServiceImpl.3
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            super.onChange(selfChange, uri);
            VivoLocationManagerServiceImpl.VLog.d(VivoLocationManagerServiceImpl.TAG, "onChange enter");
            if (VivoLocationManagerServiceImpl.this.mVivoVgcManager == null || !VivoLocationManagerServiceImpl.this.mVivoVgcManager.isVgcActivated() || !VivoLocationManagerServiceImpl.this.mVivoVgcManager.getBool("carrier_location_vgc_control", false)) {
                try {
                    VivoLocationManagerServiceImpl.this.isSetupComplete = Settings.Global.getInt(VivoLocationManagerServiceImpl.this.mContext.getContentResolver(), "device_provisioned");
                } catch (Settings.SettingNotFoundException e) {
                    e.printStackTrace();
                }
                if (VivoLocationManagerServiceImpl.this.isSetupComplete == 1) {
                    VivoLocationManagerServiceImpl.VLog.d(VivoLocationManagerServiceImpl.TAG, "isSetupComplete display");
                    PackageManager packageManager = VivoLocationManagerServiceImpl.this.mContext.getPackageManager();
                    List<PackageInfo> packageInfos = packageManager.getInstalledPackages(0);
                    List<String> packageNames = new ArrayList<>();
                    if (packageInfos != null) {
                        for (int i = 0; i < packageInfos.size(); i++) {
                            String packName = packageInfos.get(i).packageName;
                            packageNames.add(packName);
                        }
                    }
                    if (packageNames.contains(VivoLocationManagerServiceImpl.APP_PKG)) {
                        if (packageManager.checkPermission("android.permission.ACCESS_FINE_LOCATION", VivoLocationManagerServiceImpl.APP_PKG) == 0) {
                            VivoLocationManagerServiceImpl.VLog.d(VivoLocationManagerServiceImpl.TAG, "have permission");
                            return;
                        }
                        Intent mainIntent = new Intent();
                        ComponentName cn = new ComponentName(VivoLocationManagerServiceImpl.APP_PKG, VivoLocationManagerServiceImpl.APP_ACTIVITY);
                        mainIntent.setComponent(cn);
                        mainIntent.setFlags(268468224);
                        PendingIntent mainPendingIntent = PendingIntent.getActivity(VivoLocationManagerServiceImpl.this.mContext, 0, mainIntent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
                        NotificationManager manager = (NotificationManager) VivoLocationManagerServiceImpl.this.mContext.getSystemService("notification");
                        NotificationChannel channel = new NotificationChannel(String.valueOf(1), "name", 4);
                        manager.createNotificationChannel(channel);
                        Notification.Builder builder = new Notification.Builder(VivoLocationManagerServiceImpl.this.mContext, String.valueOf(1));
                        Bundle bundle = new Bundle();
                        bundle.putInt("vivo.summaryIconRes", 50464072);
                        bundle.putString("android.substName", VivoLocationManagerServiceImpl.this.mContext.getString(51249473));
                        builder.setAutoCancel(true);
                        builder.setContentTitle(VivoLocationManagerServiceImpl.this.mResources.getText(51249470));
                        builder.setContentText(VivoLocationManagerServiceImpl.this.mResources.getText(51249471));
                        builder.setSmallIcon(50464072);
                        builder.setExtras(bundle);
                        builder.setOngoing(true);
                        builder.setContentIntent(mainPendingIntent);
                        Notification notification = builder.build();
                        manager.notify(1, notification);
                    }
                }
            }
        }
    };

    private class VivoGeocodeCallback extends IGeocodeCallback.Stub {
        public static final int GET_FROM_LOCATION = 0;
        public static final int GET_FROM_LOCATION_NAME = 1;
        private IGeocodeCallback mCallback;
        private double mLatitude;
        private Locale mLocale;
        private String mLocationName;
        private double mLongitude;
        private double mLowerLeftLatitude;
        private double mLowerLeftLongitude;
        private String mPkgName;
        private int mType = 1;
        private double mUpperRightLatitude;
        private double mUpperRightLongitude;

        VivoGeocodeCallback(ForwardGeocodeRequest request, IGeocodeCallback callback) {
            this.mPkgName = request.getCallingPackage();
            this.mCallback = callback;
            this.mLocationName = request.getLocationName();
            this.mLowerLeftLatitude = request.getLowerLeftLatitude();
            this.mLowerLeftLongitude = request.getLowerLeftLongitude();
            this.mUpperRightLatitude = request.getUpperRightLatitude();
            this.mUpperRightLongitude = request.getUpperRightLongitude();
        }

        VivoGeocodeCallback(ReverseGeocodeRequest request, IGeocodeCallback callback) {
            this.mPkgName = request.getCallingPackage();
            this.mCallback = callback;
            this.mLatitude = request.getLatitude();
            this.mLongitude = request.getLongitude();
            this.mLocale = request.getLocale();
            String mAttr = request.getCallingAttributionTag();
            if (VivoPermissionUtils.OS_PKG.equals(this.mPkgName)) {
                this.mPkgName += "_" + mAttr;
            }
        }

        public void onResults(List<Address> results) {
            boolean succ = false;
            Address address = (results == null || results.size() <= 0) ? null : results.get(0);
            if (address != null && address.getAddressLine(0) != null) {
                succ = true;
            }
            if (this.mType == 0) {
                if (VivoLocationManagerServiceImpl.this.mVivoNlpPowerMonitor != null && results != null && results.size() > 0) {
                    Location loc = new Location("network");
                    loc.setLatitude(this.mLatitude);
                    loc.setLongitude(this.mLongitude);
                    VivoLocationManagerServiceImpl.this.mVivoNlpPowerMonitor.updateRgcNode(loc, results, this.mLocale);
                }
                VivoLocationManagerServiceImpl.this.mVivoRequestData.getFromLocation(this.mPkgName, succ);
                VivoLocationManagerServiceImpl.this.mVCodeManager.getFromLocation(this.mPkgName, this.mLatitude, this.mLongitude, results);
                VivoLocationManagerServiceImpl.VLog.loopLog(VivoLocationManagerServiceImpl.TAG, "rgc: real, lat:" + this.mLatitude + " lon:" + this.mLongitude + " addrs:" + results);
            } else if (this.mType == 1) {
                VivoLocationManagerServiceImpl.this.mVivoRequestData.getFromLocationName(this.mPkgName, succ, this.mLocationName);
                VivoLocationManagerServiceImpl.VLog.loopLog(VivoLocationManagerServiceImpl.TAG, "rgc: real2, locName:" + this.mLocationName + " lowleftlat:" + this.mLowerLeftLatitude + " lowleftlon:" + this.mLowerLeftLongitude + " uprightlat:" + this.mUpperRightLatitude + " uprightlon:" + this.mUpperRightLongitude + " addrs:" + results);
            }
            try {
                this.mCallback.onResults(results);
            } catch (RemoteException e) {
                VivoLocationManagerServiceImpl.VLog.e(VivoLocationManagerServiceImpl.TAG, "Geocoder failed ", e);
            }
        }

        public void onError(String error) {
            VivoLocationManagerServiceImpl.VLog.loopLog(VivoLocationManagerServiceImpl.TAG, "error: " + error);
            try {
                this.mCallback.onError(error);
            } catch (RemoteException mE) {
                VivoLocationManagerServiceImpl.VLog.e(VivoLocationManagerServiceImpl.TAG, "Geocoder failed ", mE);
            }
        }
    }

    public static synchronized VivoLocationManagerServiceImpl getInstance(Context context, LocationManagerService service) {
        if (sInstance == null) {
            sInstance = new VivoLocationManagerServiceImpl(context, service);
        }
        return sInstance;
    }

    private VivoLocationManagerServiceImpl(final Context context, LocationManagerService service) {
        this.mContext = null;
        this.mVivoLocationFeatureConfig = null;
        this.mVivoConfig = null;
        this.mVivoVgcManager = null;
        this.mVivoLocationManager = null;
        this.mContext = context;
        this.mService = service;
        VivoLocThread.getInstance().setLocationMainContext(this.mContext);
        this.mLocationHandler = new Handler(VivoLocThread.getInstance().getLocationServiceLooper());
        this.mVivoConfig = VivoLocConf.getInstance();
        this.mVivoConfig.init(this.mContext, this.mLocationHandler);
        VivoLocationDiagnosticManager.getInstance().init(this.mContext);
        this.mVCodeManager.init(this.mContext);
        this.mVivoLocationManager = VivoLocationManager.getInstance(this.mContext);
        this.mVivoMapsDataTransManager = VivoMapsDataTransManager.getInstance();
        this.mVivoMapsDataTransManager.init(this.mContext);
        this.mVivoMockLocationRecoveryNotify = new VivoMockLocationRecoveryNotify(context);
        this.mVivoLocationFeatureConfig = VivoLocationFeatureConfig.getInstance();
        this.mVivoLocationUtils = VivoLocationManagerServiceUtils.getInstance();
        this.mVivoLocationUtils.initialize(context);
        if (!ISOverseas) {
            this.vivoFuzzyLocationManager = VivoFuzzyLocationManager.getInstance(this.mContext);
            this.vivoFuzzyLocationStatus = VivoFuzzyLocationStatus.getInstance();
            this.vivoFuzzyLocationStatus.init(this.mContext, this.mLocationHandler);
            VLog.d(TAG, "FUZZY INIT");
        }
        String device = Build.DEVICE;
        if ("PD2178".toLowerCase().equals(device != null ? device.toLowerCase() : device) && this.vivoHighAccLocation == null) {
            this.vivoHighAccLocation = new VivoHighAccLocation(this.mContext, VivoLocThread.getInstance().getLocationServiceLooper());
        }
        this.mLocationHandler.post(new Runnable() { // from class: com.android.server.location.VivoLocationManagerServiceImpl.2
            @Override // java.lang.Runnable
            public void run() {
                IntentFilter intentFilter = new IntentFilter();
                intentFilter.addAction(VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED);
                intentFilter.addAction("com.android.server.vcode.debug.report");
                context.registerReceiverAsUser(VivoLocationManagerServiceImpl.this.mBroadcastReceiver, UserHandle.ALL, intentFilter, null, VivoLocationManagerServiceImpl.this.mLocationHandler, 2);
            }
        });
        this.mVivoRequestData = VivoRequestRecordData.getInstance(context);
        VIVORsaForLocation vivoRsaForLocation = VIVORsaForLocation.getInstance();
        vivoRsaForLocation.setEnvironment(this.mLocationHandler, this.mContext);
        this.mVivoNlpPowerMonitor = VivoNlpPowerMonitor.getInstance();
        this.mResources = this.mContext.getResources();
        this.contentResolver = this.mContext.getContentResolver();
        if (VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
            this.mVivoVgcManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoVgcManager();
        }
    }

    private void registerContentObserver() {
        if (this.contentResolver != null) {
            VLog.d(TAG, "registerContentObserver enter");
            this.contentResolver.registerContentObserver(Settings.Global.getUriFor("device_provisioned"), false, this.contentObserver);
        }
    }

    public void loopLog(String log) {
        VLog.i(TAG, log, true);
    }

    public void setReportLocationCallback(IVivoLocationManagerService.IntfReportLocation callback) {
        this.mCallback.setReportLocationCallback(callback);
    }

    public void setGetProvidersCallback(IVivoLocationManagerService.IntfGetProviders callback) {
        this.mCallback.setGetProvidersCallback(callback);
    }

    public void setRemoveTestProviderCallback(IVivoLocationManagerService.IntfRemoveTestProvider callback) {
        this.mCallback.setRemoveTestProviderCallback(callback);
    }

    public IGeocodeCallback reverseGeocode(ReverseGeocodeRequest request, IGeocodeCallback callback) {
        String pkgName;
        Locale rgcLocale = request.getLocale();
        String pkgName2 = request.getCallingPackage();
        double latitude = request.getLatitude();
        double longitude = request.getLongitude();
        String mAttr = request.getCallingAttributionTag();
        if (!VivoPermissionUtils.OS_PKG.equals(pkgName2)) {
            pkgName = pkgName2;
        } else {
            if (mAttr == null) {
                VLog.e(TAG, "android calling should be with AttributionTag ", new Throwable());
            }
            pkgName = pkgName2 + "_" + mAttr;
        }
        VLog.d(TAG, "getFromLocation, uid: " + Binder.getCallingUid() + ", pid: " + Binder.getCallingPid() + ", local: " + rgcLocale.toString());
        if (this.mVivoNlpPowerMonitor == null) {
            this.mVivoNlpPowerMonitor = VivoNlpPowerMonitor.getInstance();
        }
        if (this.mVivoNlpPowerMonitor != null) {
            String mAttr2 = pkgName;
            List<Address> temp = this.mVivoNlpPowerMonitor.checkDistanceForGeocoder(latitude, longitude, rgcLocale);
            if (temp != null && temp.size() > 0) {
                if (this.mVivoRequestData != null) {
                    this.mVivoRequestData.getFromLocationFromCache(mAttr2, true);
                }
                VLog.d(TAG, "VNPM: report RGC");
                VLog.loopLog(TAG, "rgc: cached, lat:" + latitude + " lon:" + longitude + " addrs:" + temp);
                try {
                    callback.onResults(temp);
                    return null;
                } catch (RemoteException e) {
                    VLog.e(TAG, e.toString());
                    return null;
                }
            }
        }
        return new VivoGeocodeCallback(request, callback);
    }

    public IGeocodeCallback forwardGeocode(ForwardGeocodeRequest request, IGeocodeCallback callback) {
        return new VivoGeocodeCallback(request, callback);
    }

    public Handler getVivoThreadHandler() {
        return this.mLocationHandler;
    }

    public boolean checkApiAllowed(String api, String packageName) {
        int satelliteState;
        int satelliteSupport = SystemProperties.getInt("ro.boot.vivo.satellite.support", 0);
        if (satelliteSupport > 0 && (satelliteState = Settings.Global.getInt(this.mContext.getContentResolver(), "vivo_satellite_state", 0)) > 0) {
            VLog.d(TAG, "on satellite_mode:" + satelliteSupport + VivoWmsFoldUiUtil.COMMA_SEPARATOR + satelliteState + " skip " + api + " by packageName", true);
            return false;
        }
        if (!this.mVivoLocationFeatureConfig.getApiControlStatus()) {
            return true;
        }
        if (packageName == null || packageName.isEmpty()) {
            packageName = this.mContext.getPackageManager().getNameForUid(Binder.getCallingUid());
        }
        boolean allow = this.mVivoLocationFeatureConfig.getApiAllowedState(api, packageName);
        boolean isCts = ArrayUtils.contains(this.mContext.getPackageManager().getPackagesForUid(Binder.getCallingUid()), ANDROID_LOCATION_CTS);
        VLog.d(TAG, "LocApi " + api + " called by " + packageName + ", allow:" + allow + " isCts:" + isCts);
        return allow || isCts;
    }

    public String onGetFuzzyCell() {
        if (this.vivoFuzzyLocationManager != null && this.vivoFuzzyLocationManager.isFuzzyLocationEnabled()) {
            return this.vivoFuzzyLocationManager.getFuzzyCell();
        }
        return null;
    }

    public boolean getFuzzyLocStatus(String packageName) {
        if (this.vivoFuzzyLocationStatus != null) {
            return this.vivoFuzzyLocationStatus.getFuzzyLocStatus(packageName);
        }
        return false;
    }

    public boolean getFuzzyLocStatusUid(int uid) {
        if (this.vivoFuzzyLocationStatus != null) {
            return this.vivoFuzzyLocationStatus.getFuzzyLocStatus(uid);
        }
        return false;
    }

    public void addTestProviderNotify(String pk, String provider) {
        if (this.mVivoMockLocationRecoveryNotify.isEnableVivoMockLocationRecoveryNotify()) {
            this.mVivoMockLocationRecoveryNotify.addTestProviderNotify(pk, provider);
        }
    }

    public void removeTestProviderNotify(String pk, String provider) {
        if (this.mVivoMockLocationRecoveryNotify.isEnableVivoMockLocationRecoveryNotify()) {
            this.mVivoMockLocationRecoveryNotify.removeTestProviderNotify(pk, provider);
        }
    }

    public void setTestProviderNotify() {
        if (this.mVivoMockLocationRecoveryNotify.isEnableVivoMockLocationRecoveryNotify()) {
            this.mVivoMockLocationRecoveryNotify.setTestProviderNotify();
        }
    }

    public int onFrozenPackage(String packageName, int uid, boolean isFrozen, GnssManagerService gnssManagerService) {
        int count = 0;
        if (TextUtils.isEmpty(packageName)) {
            return 0;
        }
        Iterator it = this.mService.mProviderManagers.iterator();
        while (it.hasNext()) {
            LocationProviderManager manager = (LocationProviderManager) it.next();
            count += manager.onFrozenPackage(packageName, uid, isFrozen);
        }
        if (gnssManagerService != null) {
            return count + gnssManagerService.onFrozenPackage(packageName, uid, isFrozen);
        }
        return count;
    }

    public void dumpForFrozen(FileDescriptor fd, IndentingPrintWriter ipw, String[] args) {
        ipw.println("Frozen Location Providers:");
        ipw.increaseIndent();
        Iterator it = this.mService.mProviderManagers.iterator();
        while (it.hasNext()) {
            LocationProviderManager manager = (LocationProviderManager) it.next();
            manager.dumpFrozenRegistrations(fd, ipw, args);
        }
        ipw.decreaseIndent();
    }

    public boolean checkVivoLocationPermission() {
        return VivoPermissionManager.checkCallingVivoPermission("android.permission.ACCESS_FINE_LOCATION");
    }

    public void sendExtraCommand(String provider, String command, Bundle extras, LocationProviderManager.Registration registration) throws Throwable {
        String[] packageNames = this.mContext.getPackageManager().getPackagesForUid(Binder.getCallingUid());
        StringBuffer description = new StringBuffer();
        description.append(packageNames[0]).append("-").append(provider).append("-").append(command);
        if (extras != null) {
            for (String key : extras.keySet()) {
                description.append("-").append(key).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(String.valueOf(extras.get(key)));
            }
        }
        if (D) {
            VLog.w(TAG, "sendExtraCommand: " + description.toString());
        }
        VivoLocationManager.getInstance(this.mContext).sendExtraCommand(provider, command, extras);
        if (this.mVCodeManager != null) {
            this.mVCodeManager.sendExtraCommand(packageNames, provider, command, extras);
        }
        VivoLocationDiagnosticManager.getInstance().sendExtraCommand(packageNames, provider, command, extras);
        VivoWeakSigSceneDetector vivoWeakSigSceneDetector = VivoWeakSigSceneDetector.getInstance(this.mContext);
        if (vivoWeakSigSceneDetector != null) {
            vivoWeakSigSceneDetector.sendExtraCommand(packageNames, provider, command, extras);
        }
        if (this.mVivoLocMonitorServiceProxy == null) {
            this.mVivoLocMonitorServiceProxy = VivoLocMonitorServiceProxy.getInstance(this.mContext);
        }
        this.mVivoLocMonitorServiceProxy.onSendExtraCommand(packageNames, provider, command, extras);
        if (this.mVivoMapsDataTransManager != null) {
            this.mVivoMapsDataTransManager.sendExtraCommand(packageNames, provider, command, extras, registration);
        }
    }

    public void onLocationModeChanged(boolean enable, int userId) {
        VLog.d(TAG, "LocationMode: " + enable + ", userId:" + userId, true);
        if (this.mVCodeManager != null) {
            this.mVCodeManager.onLocationModeChanged(enable, userId);
        }
    }

    public void setLocationMode(boolean enable, int userId) {
        if (this.mVCodeManager != null) {
            this.mVCodeManager.setLocationMode(enable, userId);
        }
    }

    public void logLocationIntfCall(String packageName, String type, String desc) {
        if (this.mVCodeManager != null) {
            if (packageName == null) {
                packageName = this.mContext.getPackageManager().getNameForUid(Binder.getCallingUid());
            }
            this.mVCodeManager.logLocationIntfCall(packageName, type, desc);
        }
    }

    public boolean isMapsDataTransEnable() {
        if (this.mVivoMapsDataTransManager != null) {
            return this.mVivoMapsDataTransManager.isEnable();
        }
        return false;
    }
}
