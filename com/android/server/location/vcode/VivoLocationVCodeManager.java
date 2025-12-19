package com.android.server.location.vcode;

import android.content.Context;
import android.location.Address;
import android.location.GnssStatus;
import android.location.Location;
import android.location.LocationResult;
import android.location.provider.ProviderRequest;
import android.os.Bundle;
import android.os.Handler;
import com.android.server.location.VivoLocConf;
import com.android.server.location.VivoLocThread;
import com.android.server.location.gnss.VivoGnssLocationProviderImpl;
import com.android.server.location.provider.LocationProviderManager;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import java.util.List;
import java.util.Locale;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class VivoLocationVCodeManager {
    private static final int CUR_MODEL = 100;
    public static final String TAG = "VivoLocationVCodeManager";
    private Handler mHandler;
    private SlowTTFFConfigCallback mSlowTTFFConfigCallback;
    private VivoGnssLocationProviderImpl mVivoGnssLocationProviderImpl;
    public static boolean D = false;
    private static volatile VivoLocationVCodeManager sInstance = null;
    private boolean mVCodeEnable = false;
    private Context mContext = null;
    private boolean mSlowTTFFEnabled = true;
    private boolean mSlowTTFFEnabledCDS = false;
    private boolean mSlowRecEnabled = false;

    public interface SlowTTFFConfigCallback {
        void configChanged(boolean z, boolean z2, boolean z3);
    }

    public static VivoLocationVCodeManager getInstance() {
        if (sInstance == null) {
            synchronized (VivoLocationVCodeManager.class) {
                if (sInstance == null) {
                    sInstance = new VivoLocationVCodeManager();
                }
            }
        }
        return sInstance;
    }

    private VivoLocationVCodeManager() {
        this.mHandler = null;
        this.mHandler = new Handler(VivoLocThread.getInstance().getBigdataLooper());
    }

    public void init(Context context) {
        this.mContext = context;
        SystemInfoHelper.getInstance().init(context, this.mHandler);
        this.mVivoGnssLocationProviderImpl = VivoGnssLocationProviderImpl.getInstance();
        VivoLocConf.getInstance().registerListener(VivoLocConf.VCODE_CONFIG, new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.vcode.VivoLocationVCodeManager$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) {
                this.f$0.updateVCodeConfig(contentValuesList);
            }
        });
        if (this.mHandler != null) {
            this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.location.vcode.VivoLocationVCodeManager.1
                @Override // java.lang.Runnable
                public void run() {
                    VLog.d("VivoLocationVCodeManager", "updateVCodeConfig, CUR_MODEL:100");
                }
            }, 60000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVCodeConfig(ContentValuesList list) {
        this.mVCodeEnable = "on".equals(list.getValue("switchState"));
        VLog.d("VivoLocationVCodeManager", "updateVCodeConfig, mVCodeEnable:" + this.mVCodeEnable);
        if (this.mVivoGnssLocationProviderImpl != null) {
            this.mVivoGnssLocationProviderImpl.updateVCodeConfig(this.mVCodeEnable);
        }
        String slowTTFFConfig = list.getValue("SlowTTFFConfig");
        String slowTTFFCDSConfig = list.getValue("SlowTTFFCDSConfig");
        if (slowTTFFConfig == null || slowTTFFConfig.isBlank()) {
            VLog.d("VivoLocationVCodeManager", "updateVCodeConfig, slowTTFFConfig is null");
            return;
        }
        this.mSlowTTFFEnabled = "on".equals(slowTTFFConfig);
        this.mSlowTTFFEnabledCDS = "on".equals(slowTTFFCDSConfig);
        this.mSlowRecEnabled = "on".equals(list.getValue("SlowRECConfig"));
        VLog.d("VivoLocationVCodeManager", "updateVCodeConfig, mVCodeEnable:" + this.mVCodeEnable + ", ttff's config " + this.mSlowTTFFEnabled + " | " + this.mSlowTTFFEnabledCDS + ", because of " + slowTTFFConfig + " | " + slowTTFFCDSConfig + " | " + this.mSlowRecEnabled);
        if (this.mSlowTTFFEnabledCDS) {
            this.mSlowTTFFEnabled = true;
        }
        if (this.mSlowTTFFConfigCallback != null) {
            this.mSlowTTFFConfigCallback.configChanged(this.mSlowTTFFEnabled, this.mSlowTTFFEnabledCDS, this.mSlowRecEnabled);
        }
    }

    private boolean checkProductConfig(String product, String srcStr) {
        if (product == null || product.isBlank() || srcStr == null || srcStr.isBlank()) {
            return false;
        }
        String product2 = product.toLowerCase(Locale.ENGLISH);
        String[] strArray = srcStr.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        if (strArray == null || strArray.length == 0) {
            return false;
        }
        for (String str : strArray) {
            if (!str.isBlank() && product2.equals(str.trim().toLowerCase(Locale.ENGLISH))) {
                return true;
            }
        }
        return false;
    }

    public void addSlowTTFFConfigCallback(SlowTTFFConfigCallback mCallback) {
        this.mSlowTTFFConfigCallback = mCallback;
        if (this.mSlowTTFFConfigCallback != null) {
            this.mSlowTTFFConfigCallback.configChanged(this.mSlowTTFFEnabled, this.mSlowTTFFEnabledCDS, this.mSlowRecEnabled);
        }
    }

    public Context getContext() {
        return this.mContext;
    }

    public Handler getHandler() {
        return this.mHandler;
    }

    public void onRemovableListenerRegister(String packageName, String providerName, int uid) {
    }

    public void putRegistration(LocationProviderManager.Registration registration, String provider) {
        if (this.mVCodeEnable) {
            TaskAppRequest.getInstance().putRegistration(registration, provider);
        }
    }

    public void removeRegistration(LocationProviderManager.Registration registration) {
        if (this.mVCodeEnable) {
            TaskAppRequest.getInstance().removeRegistration(registration);
        }
    }

    public void onLocationModeChanged(boolean enable, int userId) {
        if (this.mVCodeEnable) {
            TaskLocationSwitch.getInstance().onLocationModeChanged(enable, userId);
        }
    }

    public void setLocationMode(boolean enable, int userId) {
        if (this.mVCodeEnable) {
            TaskLocationSwitch.getInstance().setLocationMode(enable, userId);
        }
    }

    public void logLocationIntfCall(String packageName, String type, String desc) {
        if (this.mVCodeEnable) {
            TaskAppRequest.getInstance().logLocationIntfCall(packageName, type, desc);
        }
    }

    public void updateProviderRequests(String providerName, ProviderRequest request) {
        if (this.mVCodeEnable && "network".equals(providerName)) {
            if (request != ProviderRequest.EMPTY_REQUEST) {
                TaskNetworkSession.getInstance().startLocating(request);
            } else {
                TaskNetworkSession.getInstance().stopLocating();
            }
        }
    }

    public void onReportLocation(String providerName, LocationResult locationResult) {
        if (this.mVCodeEnable) {
            if ("network".equals(providerName)) {
                TaskNetworkSession.getInstance().onReportLocation(locationResult);
            } else if ("gps".equals(providerName)) {
                TaskGpsSession.getInstance().onReportLocation(locationResult);
                TaskMaps.getInstance().onReportLocation(locationResult);
            }
            TaskAppRequest.getInstance().onReportLocation(providerName);
            TaskRGC.getInstance().onReportLocation(providerName, locationResult);
        }
    }

    public void onLocationSendComplete(boolean success, LocationProviderManager.Registration registration) {
        if (this.mVCodeEnable) {
            TaskAppRequest.getInstance().onLocationSendComplete(success, registration);
        }
    }

    public void getFromLocation(String packageName, double lat, double lon, List<Address> results) {
        if (this.mVCodeEnable) {
            TaskRGC.getInstance().getFromLocation(packageName, lat, lon, results);
        }
    }

    public void recordTTFFHistory(String json) {
        if (this.mVCodeEnable) {
            TaskGpsSession.getInstance().recordTTFFHistory(json);
        }
    }

    public void startNavigating() {
        if (this.mVCodeEnable) {
            TaskGpsSession.getInstance().startNavigating();
        }
    }

    public void stopNavigating() {
        if (this.mVCodeEnable) {
            TaskGpsSession.getInstance().stopNavigating();
        }
    }

    public void onReportSvStatus(GnssStatus gnssStatus) {
        if (this.mVCodeEnable) {
            TaskGpsSession.getInstance().onReportSvStatus(gnssStatus);
            TaskMaps.getInstance().onReportSvStatus(gnssStatus);
        }
    }

    public void updatePgaGain(int pgaGainL1, int pgaGainL5) {
        if (this.mVCodeEnable) {
            TaskGpsSession.getInstance().updatePgaGain(pgaGainL1, pgaGainL5);
        }
    }

    public void updateJammedSignalsMask(long jammedSignalsMask) {
        if (this.mVCodeEnable) {
            TaskGpsSession.getInstance().updateJammedSignalsMask(jammedSignalsMask);
        }
    }

    public void hasNoSvOrFix() {
        if (this.mVCodeEnable) {
            TaskGpsSession.getInstance().hasNoSvOrFix();
        }
    }

    public void updateXtraStatus(boolean valid, long updateTime) {
        if (this.mVCodeEnable) {
            TaskGpsSession.getInstance().updateXtraStatus(valid);
        }
    }

    public void updateRefTimeStatus(boolean valid, String type, long updateTime, String bootType) {
        if (this.mVCodeEnable) {
            TaskGpsSession.getInstance().updateRefTimeStatus(valid, bootType);
        }
    }

    public void updateRefLocStatus(Location refLoc, long updateTime) {
        if (this.mVCodeEnable) {
            TaskGpsSession.getInstance().injectLocation();
        }
    }

    public void injectLocation() {
        if (this.mVCodeEnable) {
            TaskGpsSession.getInstance().injectLocation();
        }
    }

    public void sendExtraCommand(String[] packageNames, String provider, String command, Bundle extras) {
        if (!this.mVCodeEnable || packageNames == null) {
            return;
        }
        TaskMaps.getInstance().sendExtraCommand(packageNames, provider, command, extras);
    }

    public void reportNfwNotification(String proxyAppPackageName, byte protocolStack, String otherProtocolStackName, byte requestor, String requestorId, byte responseType, boolean inEmergencyMode, boolean isCachedLocation) {
        if (this.mVCodeEnable) {
            TaskNonFramework.getInstance().reportNfwNotification(proxyAppPackageName, protocolStack, otherProtocolStackName, requestor, requestorId, responseType, inEmergencyMode, isCachedLocation);
        }
    }

    public void putFrozenRegistration(String provider, LocationProviderManager.Registration registration) {
        if (this.mVCodeEnable) {
            TaskAppRequest.getInstance().putFrozenRegistration(provider, registration);
        }
    }

    public void removeFrozenRegistration(String provider, LocationProviderManager.Registration registration) {
        if (this.mVCodeEnable) {
            TaskAppRequest.getInstance().removeFrozenRegistration(provider, registration);
        }
    }

    public void onNoActive(String provider, LocationProviderManager.Registration registration, String desc) {
        if (this.mVCodeEnable) {
            TaskAppRequest.getInstance().onNoActive(provider, registration, desc);
        }
    }

    public void startScan(String packageName) {
        if (this.mVCodeEnable) {
            SystemInfoHelper.getInstance().startScan(packageName);
        }
    }

    public void debugReportEvent(String eventId) {
        VLog.d("VivoLocationVCodeManager", "debugReportEvent " + eventId);
        TaskAppRequest.getInstance().debugReportEvent(eventId);
        TaskGpsSession.getInstance().debugReportEvent(eventId);
        TaskNetworkSession.getInstance().debugReportEvent(eventId);
        TaskMaps.getInstance().debugReportEvent(eventId);
        TaskLocationSwitch.getInstance().debugReportEvent(eventId);
        TaskNonFramework.getInstance().debugReportEvent(eventId);
        TaskLowPowerEngine.getInstance().debugReportEvent(eventId);
    }
}
