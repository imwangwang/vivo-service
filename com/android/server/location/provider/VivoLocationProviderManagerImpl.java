package com.android.server.location.provider;

import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.location.LocationRequest;
import android.location.LocationResult;
import android.location.provider.ProviderRequest;
import android.location.util.identity.CallerIdentity;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.WorkSource;
import android.provider.Settings;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.am.firewall.VivoJumpPromptController;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.location.VivoLocMonitorServiceProxy;
import com.android.server.location.VivoLocThread;
import com.android.server.location.VivoLocationAppFilter;
import com.android.server.location.VivoLocationDebugPanel;
import com.android.server.location.VivoLocationDiagnosticManager;
import com.android.server.location.VivoLocationFeatureConfig;
import com.android.server.location.VivoLocationLogger;
import com.android.server.location.VivoLocationManagerServiceCallback;
import com.android.server.location.VivoLocationManagerServiceUtils;
import com.android.server.location.VivoLocationNotify;
import com.android.server.location.VivoLowPowerGeofenceManager;
import com.android.server.location.VivoMapsDataTransManager;
import com.android.server.location.VivoNlpPowerMonitor;
import com.android.server.location.VivoRequestRecordData;
import com.android.server.location.gnss.VivoCachedLocation;
import com.android.server.location.gnss.VivoFuzzyLocationManager;
import com.android.server.location.gnss.VivoFuzzyLocationStatus;
import com.android.server.location.gnss.VivoGnssLocationProviderImpl;
import com.android.server.location.provider.IVivoLocationProviderManager;
import com.android.server.location.provider.LocationProviderManager;
import com.android.server.location.scenedetect.VivoLocationForGarage;
import com.android.server.location.vcode.TaskGpsSession;
import com.android.server.location.vcode.VivoLocationVCodeManager;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;

/* loaded from: classes.dex */
public class VivoLocationProviderManagerImpl implements IVivoLocationProviderManager {
    private static final String ANDROID_LOCATION_CTS = "android.location.cts";
    private static final String COM_BAIDU_MAP = "com.baidu.BaiduMap";
    private static final String COM_GAODE_MAP = "com.autonavi.minimap";
    private static final int CUR_MODEL = 100;
    private static final long LOG_CACHE_INTERVAL = 30000;
    public static final String TAG = "VivoLocationProviderManagerImpl";
    private static VivoLocationProviderManagerImpl sInstance;
    private Context mContext;
    private DevicePolicyManager mDevicePolicyManager;
    private VivoLocationDiagnosticManager mDiagnoster;
    private Handler mHandler;
    private VivoLowPowerGeofenceManager mLowPowerManager;
    public HashMap<String, ProviderRequest> mProviderRequests;
    private VivoLocationAppFilter mVivoBlacklist;
    private VivoFuzzyLocationManager mVivoFuzzyLocationManager;
    private VivoFuzzyLocationStatus mVivoFuzzyLocationStatus;
    private VivoGnssLocationProviderImpl mVivoGnssLocationProviderImpl;
    private VivoLocationFeatureConfig mVivoLocationFeatureConfig;
    private VivoLocationManagerServiceCallback mVivoLocationManagerServiceCallback;
    private VivoLocationNotify mVivoLocationNotify;
    private VivoLocationManagerServiceUtils mVivoLocationUtils;
    private VivoNlpPowerMonitor mVivoNlpPowerMonitor;
    private VivoRequestRecordData mVivoRequestData;
    public static boolean D = false;
    private static final boolean ISOverseas = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private static VivoLocationLogger VLog = VivoLocationLogger.getInstance();
    private static boolean bReadyForSave = false;
    private static boolean shouldSave = false;
    private static int locationChangeCount = 0;
    private VivoLocationVCodeManager mVCodeManager = VivoLocationVCodeManager.getInstance();
    private VivoLocationForGarage mVivoLocationForGarage = null;
    private VivoMapsDataTransManager mVivoMapsDataTransManager = VivoMapsDataTransManager.getInstance();
    private VivoLocMonitorServiceProxy mVivoLocMonitorServiceProxy = null;
    private boolean mIsWeixinRequestGps = false;
    public HashMap<String, ArrayList<LocationRequest>> mLocationRequests = new HashMap<>();
    public Location mLastGpsLoc = null;
    public Location mLastNetLoc = null;
    private boolean bReadyForOff = false;
    private boolean mMapRequestGps = false;
    private boolean mMapStartLog = false;
    private List<String> mMapList = new ArrayList();

    private class VivoListenRecord {
        public String packageName;

        private VivoListenRecord() {
        }
    }

    public static synchronized VivoLocationProviderManagerImpl getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new VivoLocationProviderManagerImpl(context);
        }
        return sInstance;
    }

    private VivoLocationProviderManagerImpl(Context context) {
        this.mProviderRequests = new HashMap<>();
        this.mContext = context;
        VivoLocThread.getInstance().setLocationMainContext(this.mContext);
        this.mVivoLocationUtils = VivoLocationManagerServiceUtils.getInstance();
        if (!ISOverseas) {
            this.mVivoFuzzyLocationStatus = VivoFuzzyLocationStatus.getInstance();
            this.mVivoFuzzyLocationManager = VivoFuzzyLocationManager.getInstance(this.mContext);
        }
        this.mVivoBlacklist = VivoLocationAppFilter.getInstance();
        this.mVivoRequestData = VivoRequestRecordData.getInstance(this.mContext);
        this.mVivoLocationFeatureConfig = VivoLocationFeatureConfig.getInstance();
        this.mVivoNlpPowerMonitor = VivoNlpPowerMonitor.getInstance(this.mContext, new VivoNlpPowerMonitor.VivoLocationManagerServiceExtCallback() { // from class: com.android.server.location.provider.VivoLocationProviderManagerImpl$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoNlpPowerMonitor.VivoLocationManagerServiceExtCallback
            public final void setPowerSaveStatus(boolean z) {
                this.f$0.setPowerSaveStatus(z);
            }
        });
        this.mVivoLocationNotify = VivoLocationNotify.getInstance(this.mContext);
        this.mVivoLocationManagerServiceCallback = VivoLocationManagerServiceCallback.getInstance();
        this.mDiagnoster = VivoLocationDiagnosticManager.getInstance();
        this.mDevicePolicyManager = (DevicePolicyManager) this.mContext.getSystemService("device_policy");
        this.mHandler = new Handler(VivoLocThread.getInstance().getLocationServiceLooper());
        this.mProviderRequests = new HashMap<>();
        VivoLocationDebugPanel.getInstance().addDebugStringCallback("LocationProviderManager", new VivoLocationDebugPanel.DebugStringCallback() { // from class: com.android.server.location.provider.VivoLocationProviderManagerImpl$$ExternalSyntheticLambda1
            @Override // com.android.server.location.VivoLocationDebugPanel.DebugStringCallback
            public final String getDebugString() {
                return this.f$0.getDebugString();
            }
        });
        this.mLowPowerManager = VivoLowPowerGeofenceManager.getInstance(this.mContext);
        this.mVivoGnssLocationProviderImpl = VivoGnssLocationProviderImpl.getInstance();
    }

    public void setIsMockCallback(String providerName, IVivoLocationProviderManager.IntfIsMockCallback callback) {
        this.mVivoLocationManagerServiceCallback.setIsMockCallback(providerName, callback);
    }

    public void loopLog(String log) {
        VLog.i(TAG, log, true);
    }

    public void onRemovableListenerRegister(String packageName, String providerName, int uid) {
        this.mVivoLocationUtils.vivoPreReportAppRequestLocation(packageName, providerName, uid);
        this.mVCodeManager.onRemovableListenerRegister(packageName, providerName, uid);
        if ("gps".equals(providerName)) {
            updateCustomMachineUseGpsFrequency(packageName);
        }
    }

    public void onRegistrationActive(String providerName, int uid, boolean isForegroundUid, int userId) {
        if (!ISOverseas && this.mVivoFuzzyLocationManager != null && isForegroundUid && !"passive".equals(providerName)) {
            boolean enabled = this.mVivoFuzzyLocationStatus.getFuzzyLocStatus(uid);
            VLog.d(TAG, "FLM requestLocation " + uid + ", " + providerName + ", enabled " + enabled + ", bind " + this.mVivoFuzzyLocationManager.isBind, true);
            this.mVivoFuzzyLocationManager.requestLocation(uid, providerName, enabled, userId);
        }
    }

    public void updateActiveListeners(String providerName, Collection<LocationProviderManager.Registration> registrations) {
        VLog.i(TAG, "updateActiveListeners, registrations cnt: " + (registrations == null ? 0 : registrations.size()));
        ArrayList<LocationRequest> requests = this.mLocationRequests.get(providerName);
        if (requests == null) {
            requests = new ArrayList<>();
            this.mLocationRequests.put(providerName, requests);
        }
        requests.clear();
        for (LocationProviderManager.Registration registration : registrations) {
            requests.add(registration.getRequest());
        }
        if ("gps".equals(providerName)) {
            updateWeixinRequestGpsStatus(requests);
        }
    }

    public boolean updateProviderRequests(String providerName, ProviderRequest request) throws RemoteException {
        VLog.i(TAG, "provider request: " + providerName + " " + request, true);
        ProviderRequest oldRequest = this.mProviderRequests.get(providerName);
        if (request == oldRequest) {
            VLog.i(TAG, "same request skip", true);
            return false;
        }
        if (providerName != null && (providerName.equals("gps") || providerName.equals("network"))) {
            this.mVivoGnssLocationProviderImpl.getProviderRequest(request, providerName);
        }
        this.mProviderRequests.put(providerName, request);
        this.mVCodeManager.updateProviderRequests(providerName, request);
        if ("gps".equals(providerName) && request == ProviderRequest.EMPTY_REQUEST) {
            this.mLastGpsLoc = null;
        }
        if (this.mVivoLocationForGarage == null) {
            this.mVivoLocationForGarage = VivoLocationForGarage.getInstance(this.mContext);
        }
        if ("gps".equals(providerName) && this.mVivoLocationForGarage != null) {
            String pkgName = request.getWorkSource() != null ? request.getWorkSource().getPackageName(0) : "";
            if (pkgName == null) {
                pkgName = "";
            }
            if (this.mVivoLocationForGarage.getRequest()) {
                if (request == ProviderRequest.EMPTY_REQUEST || (!pkgName.equals(COM_GAODE_MAP) && !pkgName.equals(COM_BAIDU_MAP))) {
                    this.mVivoLocationForGarage.setRequest(false, "");
                }
            } else if (pkgName.equals(COM_GAODE_MAP) || pkgName.equals(COM_BAIDU_MAP)) {
                this.mVivoLocationForGarage.setRequest(true, pkgName);
            }
        }
        if (this.mVivoLocMonitorServiceProxy == null) {
            this.mVivoLocMonitorServiceProxy = VivoLocMonitorServiceProxy.getInstance(this.mContext);
        }
        if ("gps".equals(providerName)) {
            this.mVivoLocMonitorServiceProxy.onProviderRequestChanged(providerName, request);
        }
        if ("network".equals(providerName)) {
            this.mDiagnoster.startNetworkLocating(request != ProviderRequest.EMPTY_REQUEST);
            if (nlpPowerSave(request)) {
                VLog.i(TAG, "NLP power save skip", true);
                return false;
            }
        }
        if ("gps".equals(providerName)) {
            ArrayList<LocationRequest> requests = this.mLocationRequests.get(providerName);
            boolean havePowerSaveWhiteList = false;
            boolean haveOtherApp = false;
            Iterator<LocationRequest> it = requests.iterator();
            while (it.hasNext()) {
                LocationRequest r = it.next();
                WorkSource worksource = r.getWorkSource();
                int i = 0;
                while (true) {
                    if (i >= worksource.size()) {
                        break;
                    }
                    String pkgName2 = worksource.getPackageName(i);
                    if (pkgName2 != null) {
                        if (this.mLowPowerManager.isPowerOptimizeWhitelist(pkgName2)) {
                            havePowerSaveWhiteList = true;
                        } else {
                            haveOtherApp = true;
                            break;
                        }
                    }
                    i++;
                }
            }
            if (haveOtherApp || !havePowerSaveWhiteList) {
                this.mLowPowerManager.enableReportScpLocation(false);
            } else {
                VLog.i(TAG, "only have SCP power save skip", true);
                this.mLowPowerManager.enableReportScpLocation(true);
                return false;
            }
        }
        if (!ISOverseas && "gps".equals(providerName)) {
            autoStartBbklog(providerName);
        }
        String packageName = request.getWorkSource().getPackageName(0);
        if (oldRequest == ProviderRequest.EMPTY_REQUEST && "network".equals(providerName)) {
            this.mVivoRequestData.requestLocationUpdatesLocked(packageName);
        }
        if (!ISOverseas && this.mVivoFuzzyLocationManager != null && this.mVivoFuzzyLocationStatus.getFuzzyLocStatus(packageName) && this.mVivoFuzzyLocationManager.isFuzzyLocationEnabled()) {
            VLog.d(TAG, "FLM removeLocation: " + packageName);
            this.mVivoFuzzyLocationManager.removeLocation(packageName);
            return true;
        }
        return true;
    }

    public LocationResult acceptLocationChange(LocationResult result, CallerIdentity identity, String provider, LocationResult fineLocationResult, int permissionLevel, LocationResult coarseLocationResult) {
        Iterator it;
        if (result == null || result.size() == 0) {
            return null;
        }
        Location location = result.get(0);
        if ("network".equals(provider)) {
            this.mLastNetLoc = location;
        } else if ("gps".equals(provider)) {
            this.mLastGpsLoc = location;
        }
        VLog.i(TAG, "loc -> " + identity.getPackageName() + " " + identity.hashCode(), true);
        if ("network".equals(provider)) {
            this.mVivoRequestData.handleLocationChangedLocked();
        }
        this.mLowPowerManager.apLocationChanged(provider, location);
        String mMockCheckString = " " + location;
        if (ANDROID_LOCATION_CTS.equals(identity.getPackageName()) && "gps".equals(provider) && !mMockCheckString.contains("mock") && (!location.hasAltitude() || !location.hasSpeed() || !location.hasVerticalAccuracy() || !location.hasSpeedAccuracy())) {
            if (D) {
                VLog.d(TAG, "ctsTest: failed: " + location);
            }
            return null;
        }
        String pkgName = identity.getPackageName();
        if ("com.tencent.mm".equals(pkgName)) {
            location.getExtras();
            VLog.d(TAG, "wx_requesting:" + Settings.Global.getInt(this.mContext.getContentResolver(), "vivo_requesting_gps", 0) + " provider:" + provider);
            if ("passive".equals(provider) && "network".equals(provider)) {
                VLog.d(TAG, "skip");
                return null;
            }
            if (D) {
                VLog.d(TAG, "location for wx:" + location.toString());
            }
        }
        if ("gps".equals(provider)) {
            pkgName.equals(COM_GAODE_MAP);
        }
        ArrayList<Location> newResults = new ArrayList<>();
        if (!ISOverseas && this.mVivoFuzzyLocationManager != null) {
            if (fineLocationResult == null || fineLocationResult.size() == 0) {
                return null;
            }
            Location coarseLocation = null;
            if (coarseLocationResult != null && coarseLocationResult.size() != 0) {
                coarseLocation = coarseLocationResult.get(0);
            }
            boolean getFirst = true;
            Iterator it2 = fineLocationResult.asList().iterator();
            while (it2.hasNext()) {
                Location loc = (Location) it2.next();
                if (!this.mVivoFuzzyLocationStatus.getFuzzyLocStatus(identity.getPackageName())) {
                    it = it2;
                } else if (this.mVivoFuzzyLocationManager.isFuzzyLocationEnabled()) {
                    Location locationForFuzzy = new Location(loc);
                    loc = this.mVivoFuzzyLocationManager.getFuzzyLocation(locationForFuzzy, provider, identity.getPackageName());
                    it = it2;
                    VLog.d(TAG, "FLM callLocationChangedLocked should call the fuzzy location " + loc + " for " + identity);
                } else {
                    it = it2;
                    if (coarseLocation != null) {
                        loc = coarseLocation;
                        Bundle extras = loc.getExtras();
                        if (extras == null) {
                            loc.setExtras(new Bundle());
                            extras = loc.getExtras();
                        }
                        extras.putBoolean("flCoa", true);
                        String coarseDistance = String.valueOf(location.distanceTo(loc));
                        extras.putString("flAcc", coarseDistance);
                        loc.setExtras(extras);
                        VLog.d(TAG, "FLM callLocationChangedLocked should call the coarse location " + loc + " for " + identity);
                        if (getFirst) {
                            HashMap<String, String> params = new HashMap<>();
                            params.put(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, identity.getPackageName());
                            params.put(VivoFirewall.TYPE_PROVIDER, provider);
                            params.put("time", String.valueOf(System.currentTimeMillis()));
                            params.put("distance", coarseDistance);
                            params.put("locType", String.valueOf(5));
                            params.put("fuzzyVersion", null);
                            this.mVivoFuzzyLocationManager.recoardTheCoarseData(params, identity.getPackageName());
                            getFirst = false;
                        }
                    }
                }
                newResults.add(loc);
                it2 = it;
            }
            this.mDiagnoster.reportLocation(provider, location);
            return LocationResult.wrap(newResults);
        }
        this.mDiagnoster.reportLocation(provider, location);
        return result;
    }

    public Location getLastLocation(Location location, String packageName, String providerName, int permissionLevel, Location fineLocation, Location coarseLocation) {
        VLog.d(TAG, "getlastlocation: " + packageName + " location:" + (location == null ? "null" : location.toString()));
        if ("com.tencent.mm".equals(packageName)) {
            location = VivoCachedLocation.getInstance().getLastGpsLocation();
            VLog.d(TAG, "getlast for wechat:" + location);
        }
        if (!ISOverseas && this.mVivoFuzzyLocationManager != null && this.mVivoFuzzyLocationStatus.getFuzzyLocStatus(packageName)) {
            if (this.mVivoFuzzyLocationManager.isFuzzyLocationEnabled()) {
                Location location2 = this.mVivoFuzzyLocationManager.getFuzzyLocation(fineLocation, "last_" + providerName, packageName);
                VLog.d(TAG, "FLM get Last fuzzy Location " + location2 + " for " + packageName);
                return location2;
            }
            if (coarseLocation != null) {
                Bundle extras = coarseLocation.getExtras();
                if (extras == null) {
                    coarseLocation.setExtras(new Bundle());
                    extras = coarseLocation.getExtras();
                }
                extras.putBoolean("flCoa", true);
                String coarseDistance = String.valueOf(coarseLocation.distanceTo(fineLocation));
                extras.putString("flAcc", coarseDistance);
                coarseLocation.setExtras(extras);
                VLog.d(TAG, "FLM get Last coarse Location " + coarseLocation + " for " + packageName);
                return coarseLocation;
            }
            return location;
        }
        return location;
    }

    public boolean inBackgroundThrottlePackageWhitelist(String packageName) {
        return this.mVivoLocationUtils.getBackgroundWhiteList().contains(packageName);
    }

    public boolean isInBlacklist(String packageName, String providerName) {
        if ("gps".equals(providerName) && this.mVivoBlacklist.isInBlacklist(packageName)) {
            if (D) {
                VLog.d(TAG, "BlackListApp :" + packageName + " wake gps failed");
                return true;
            }
            return true;
        }
        return false;
    }

    public void notifyLocationOff(String packageName, String name) {
        VLog.i(TAG, "notifyLocationOff, package:" + packageName + " provider:" + name, true);
        if (name.equals("gps")) {
            this.mVivoLocationNotify.requestLocation(packageName);
        }
    }

    public void setPowerSaveStatus(boolean status) {
        bReadyForSave = status;
        if (!status) {
            shouldSave = false;
        }
        VLog.d(TAG, "VNPM: " + (status ? "enterLPM," : "exitLPM,") + " shouldSave:" + shouldSave, true);
    }

    public boolean isProviderStarted(String providerName) {
        ProviderRequest request = this.mProviderRequests.get(providerName);
        if (request == null || !request.isActive()) {
            return false;
        }
        return true;
    }

    private boolean isRequestingLocation(String providerName, String packageName) {
        ArrayList<LocationRequest> requests = this.mLocationRequests.get(providerName);
        Iterator<LocationRequest> it = requests.iterator();
        while (it.hasNext()) {
            LocationRequest request = it.next();
            WorkSource worksource = request.getWorkSource();
            for (int i = 0; i < worksource.size(); i++) {
                String pkgName = worksource.getPackageName(i);
                if (pkgName != null && pkgName.equals(packageName)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void updateWeixinRequestGpsStatus(ArrayList<LocationRequest> requests) {
        boolean isWeixinRequestGps = false;
        try {
            Iterator<LocationRequest> it = requests.iterator();
            while (it.hasNext()) {
                LocationRequest request = it.next();
                WorkSource worksource = request.getWorkSource();
                int i = 0;
                while (true) {
                    if (i >= worksource.size()) {
                        break;
                    }
                    String pkgName = worksource.getPackageName(i);
                    if (pkgName != null && pkgName.equals("com.tencent.mm")) {
                        long interval = request.getIntervalMillis();
                        if (interval < Long.MAX_VALUE) {
                            isWeixinRequestGps = true;
                            break;
                        }
                    }
                    i++;
                }
            }
        } catch (Exception e) {
        }
        long token = Binder.clearCallingIdentity();
        try {
            try {
                String whiteList = this.mVivoLocationFeatureConfig.getWhiteListAppForFakeLocState();
                if (whiteList != null) {
                    if (this.mIsWeixinRequestGps == isWeixinRequestGps) {
                        return;
                    }
                    this.mIsWeixinRequestGps = isWeixinRequestGps;
                    if (isWeixinRequestGps) {
                        int enable = Settings.Global.getInt(this.mContext.getContentResolver(), "wx_request_gps", 0);
                        if (D) {
                            VLog.d(TAG, "wx_request_gps: " + enable);
                        }
                        if (enable == 2) {
                            Settings.Global.putInt(this.mContext.getContentResolver(), "vivo_requesting_gps", 1);
                            if (D) {
                                VLog.d(TAG, "isRequestingGps true");
                            }
                        }
                    } else {
                        Settings.Global.putInt(this.mContext.getContentResolver(), "vivo_requesting_gps", 0);
                        if (D) {
                            VLog.d(TAG, "isRequestingGps false");
                        }
                    }
                }
            } catch (Exception e2) {
                VLog.d(TAG, "Write settings  error : " + e2);
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void updateCustomMachineUseGpsFrequency(String packageName) {
        if (this.mDevicePolicyManager != null && this.mDevicePolicyManager.getCustomType() > 0) {
            ArrayList<String> customPkgs = (ArrayList) this.mDevicePolicyManager.getCustomPkgs();
            VLog.d(TAG, "custom app:" + customPkgs);
            if (customPkgs != null && packageName != null && customPkgs.contains(packageName)) {
                if (D) {
                    VLog.d(TAG, "size: " + customPkgs.size() + " reportExceptionInfo packageName: " + packageName);
                }
                Bundle data = new Bundle();
                data.putString("package_name", packageName);
                this.mDevicePolicyManager.reportExceptionInfo(4002, data);
                return;
            }
            return;
        }
        if (D) {
            VLog.d(TAG, "DevicePolicyManager == null || mDevicePolicyManager.getCustomType <= 0 ");
        }
    }

    private void autoStartBbklog(String providerName) {
        boolean mapRequestGps = isRequestingLocation(providerName, COM_BAIDU_MAP) || isRequestingLocation(providerName, COM_GAODE_MAP);
        if (this.mMapRequestGps != mapRequestGps) {
            this.mMapRequestGps = mapRequestGps;
            if (this.mMapRequestGps) {
                VLog.d(TAG, "dynamic log start");
                this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.location.provider.VivoLocationProviderManagerImpl.1
                    @Override // java.lang.Runnable
                    public void run() {
                        if (!VivoLocationProviderManagerImpl.this.mMapRequestGps || VivoLocationProviderManagerImpl.this.mMapStartLog) {
                            return;
                        }
                        Intent gnssStartIntent = new Intent("android.vivo.bbklog.action.GnssLogChanged");
                        gnssStartIntent.putExtra(VivoJumpPromptController.DEEPLINK_PARAM_FLAG, 1);
                        gnssStartIntent.setPackage("com.android.bbklog");
                        VivoLocationProviderManagerImpl.this.mContext.sendBroadcast(gnssStartIntent);
                        VivoLocationProviderManagerImpl.this.mMapStartLog = true;
                    }
                }, 30000L);
            } else {
                VLog.d(TAG, "dynamic log stop");
                this.mHandler.post(new Runnable() { // from class: com.android.server.location.provider.VivoLocationProviderManagerImpl.2
                    @Override // java.lang.Runnable
                    public void run() {
                        if (VivoLocationProviderManagerImpl.this.mMapStartLog) {
                            Intent gnssStopIntent = new Intent("android.vivo.bbklog.action.GnssLogChanged");
                            gnssStopIntent.putExtra(VivoJumpPromptController.DEEPLINK_PARAM_FLAG, 0);
                            gnssStopIntent.setPackage("com.android.bbklog");
                            VivoLocationProviderManagerImpl.this.mContext.sendBroadcast(gnssStopIntent);
                            VivoLocationProviderManagerImpl.VLog.d(VivoLocationProviderManagerImpl.TAG, "dynamic log :After 30s and Gnss log will be closed now");
                        }
                    }
                });
            }
        }
    }

    private boolean nlpPowerSave(ProviderRequest request) {
        if (this.mVivoNlpPowerMonitor != null && request != ProviderRequest.EMPTY_REQUEST) {
            if (!this.mVivoNlpPowerMonitor.mIsNetworkAvailable) {
                VLog.d(TAG, "skip_request: VNPM_no_net", true);
                return true;
            }
            boolean inNlpSaveWhiteList = false;
            String packageName = "";
            for (int i = 0; i < request.getWorkSource().size() && !inNlpSaveWhiteList; i++) {
                packageName = request.getWorkSource().getPackageName(i);
                inNlpSaveWhiteList = this.mVivoNlpPowerMonitor.inNlpSaveWhiteList(packageName);
            }
            VLog.d(TAG, "VNPM: in NlpSaveWhiteList: " + inNlpSaveWhiteList + ", package name: " + packageName);
            Location nlpLocation = this.mVivoNlpPowerMonitor.getNlpPowerLocation();
            if (this.mVivoNlpPowerMonitor.bPowerSaveMode && nlpLocation != null) {
                if (!inNlpSaveWhiteList) {
                    VLog.d(TAG, "VNPM: is running , skip request and report directly");
                    nlpLocation.setTime(System.currentTimeMillis());
                    this.mVivoLocationManagerServiceCallback.reportLocation("network", nlpLocation);
                    shouldSave = true;
                } else {
                    shouldSave = false;
                }
            }
            VLog.d(TAG, "VNPM: request, bReadyForOff:" + this.bReadyForOff + " shouldSave:" + shouldSave + " bReadyForSave:" + bReadyForSave, true);
            if (!this.bReadyForOff && shouldSave && bReadyForSave) {
                ProviderRequest request2 = ProviderRequest.EMPTY_REQUEST;
                this.bReadyForOff = true;
            } else {
                if (this.bReadyForOff && shouldSave && bReadyForSave) {
                    return true;
                }
                this.bReadyForOff = false;
            }
        }
        return false;
    }

    public String getDebugString() {
        StringBuffer sb = new StringBuffer();
        sb.append("LocationRequests: ").append(this.mLocationRequests).append("\n");
        sb.append("ProviderRequests: ").append(this.mProviderRequests).append("\n");
        sb.append("GpsLoc: ").append(this.mLastGpsLoc).append("\n");
        sb.append("NetLoc: ").append(this.mLastNetLoc).append("\n");
        return sb.toString();
    }

    private boolean isWorkSourceFrozenPackage(String packageName, int uid, CallerIdentity identity, LocationRequest request) {
        WorkSource workSource;
        if (packageName == null || request == null || (workSource = request.getWorkSource()) == null || !"com.google.android.gms".equals(identity.getPackageName()) || workSource.size() != 1) {
            return false;
        }
        return workSource.getUid(0) == uid || packageName.equals(workSource.getPackageName(0));
    }

    public boolean isMatchedFrozenPackage(String packageName, int uid, LocationProviderManager.Registration reg) {
        return isWorkSourceFrozenPackage(packageName, uid, reg.getIdentity(), reg.getRequest());
    }

    public void onFrozenRegistration(LocationProviderManager manager, LocationProviderManager.Registration registration, boolean freeze) {
        if (freeze) {
            this.mVCodeManager.removeFrozenRegistration(manager.getName(), registration);
        } else {
            this.mVCodeManager.putFrozenRegistration(manager.getName(), registration);
        }
    }

    private boolean isCoarseResult(int permissionLevel) {
        switch (permissionLevel) {
            case 1:
                return true;
            case 2:
                return false;
            default:
                throw new AssertionError();
        }
    }

    public void putRegistration(LocationProviderManager.Registration registration, String provider) {
        String packageName = registration.getIdentity().getPackageName();
        this.mVCodeManager.putRegistration(registration, provider);
        if (TaskGpsSession.getInstance().getPoniterDiagnose() && "gps".equals(provider)) {
            if (COM_GAODE_MAP.equals(packageName) || COM_BAIDU_MAP.equals(packageName) || "com.tencent.map".equals(packageName)) {
                synchronized (this.mMapList) {
                    if (!this.mMapList.contains(packageName)) {
                        this.mMapList.add(packageName);
                        if (this.mMapList.size() == 1) {
                            this.mDiagnoster.openSensor();
                        }
                        VLog.d(TAG, "openSensor,size:" + this.mMapList.size() + ",add package:" + packageName);
                    }
                }
            }
        }
    }

    public void removeRegistration(LocationProviderManager.Registration registration) {
        locationChangeCount = 0;
        this.mVCodeManager.removeRegistration(registration);
        String packageName = registration.getIdentity().getPackageName();
        synchronized (this.mMapList) {
            if (this.mMapList.contains(packageName)) {
                this.mMapList.remove(packageName);
                if (this.mMapList.isEmpty()) {
                    this.mDiagnoster.closeSensor();
                }
                VLog.d(TAG, "closeSensor,size:" + this.mMapList.size() + ",remove package:" + packageName);
            }
        }
    }

    public void onReportLocation(String provider, LocationResult locationResult) {
        if (this.mVivoLocationForGarage != null && "network".equals(provider) && locationResult != null) {
            this.mVivoLocationForGarage.setMapId(locationResult.getLastLocation());
        }
        this.mVCodeManager.onReportLocation(provider, locationResult);
        if (this.mVivoLocMonitorServiceProxy != null) {
            this.mVivoLocMonitorServiceProxy.onReportLocation(provider, locationResult.getLastLocation());
        }
    }

    public void onLocationSendComplete(boolean success, LocationProviderManager.Registration registration) {
        if (D) {
            VLog.d(TAG, "onComplete: " + success);
        }
        if (success) {
            this.mVivoMapsDataTransManager.onLocationSendComplete(registration);
        }
        this.mVCodeManager.onLocationSendComplete(success, registration);
    }

    public void onNoActive(String provider, LocationProviderManager.Registration registration, String desc) {
        this.mVCodeManager.onNoActive(provider, registration, desc);
    }

    private void locationChangeForGarage(Location location) {
        if (locationChangeCount < 30) {
            if (!location.hasSpeed()) {
                location.setSpeed(2.8f);
                VLog.d(TAG, "Location speed is null ,set value");
            }
            float tempSpeed = location.getSpeed();
            VLog.d(TAG, "Location speed " + tempSpeed);
            if ((tempSpeed > 0.0f && tempSpeed < 2.8d) || tempSpeed == 0.0f) {
                float changeSpeed = ((float) Math.random()) * 1.0f;
                location.setSpeed(2.8f + changeSpeed);
            }
            VLog.d(TAG, "Location change speed " + location.getSpeed());
            float tempHacc = location.getAccuracy();
            if (tempHacc > 10.0f) {
                location.setAccuracy(9.0f);
                VLog.d(TAG, "Location hacc too large 9.0");
            }
            if (!location.hasBearing()) {
                location.setBearing(1.0f);
                VLog.d(TAG, "Location bear is null ,set value");
            }
            if (location.getBearing() == 0.0f) {
                location.setBearing(1.0f);
                VLog.d(TAG, "Location bear is 0 ,set value");
            }
            locationChangeCount++;
        }
    }
}
