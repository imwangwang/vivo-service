package com.android.server.location.sdk;

import android.content.Context;
import android.location.Location;
import android.os.Bundle;
import android.os.RemoteException;
import com.android.server.location.VivoLocationLogger;
import com.android.server.location.VivoLowPowerGeofenceManager;
import com.android.server.location.sdk.IVivoLocationManager;
import java.util.List;

/* loaded from: classes.dex */
public class VivoLocationManager extends IVivoLocationManager.Stub {
    public static final String TAG = "VivoLocationManager";
    private static VivoLocationLogger VLog = VivoLocationLogger.getInstance();
    private static VivoLocationManager sInstance;
    private Context mContext;
    private VivoLowPowerGeofenceManager mVivoGeofenceService;

    public static VivoLocationManager getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new VivoLocationManager(context);
        }
        return sInstance;
    }

    private VivoLocationManager(Context context) {
        this.mVivoGeofenceService = null;
        this.mContext = context;
        this.mVivoGeofenceService = VivoLowPowerGeofenceManager.getInstance(this.mContext);
    }

    public void sendExtraCommand(String provider, String command, Bundle extras) {
        VLog.d(TAG, "sendExtraCommand, command:" + command);
        if ("get_vivo_manager".equals(command)) {
            if (this.mVivoGeofenceService.isLowPowerEnableForClient()) {
                extras.putBinder("vivo_location_manager", sInstance);
            } else {
                VLog.d(TAG, "is not low power client");
            }
        }
    }

    @Override // com.android.server.location.sdk.IVivoLocationManager
    public void setLowPowerCallbackForAie(IVivoLocationDramManagerCallback callback) {
        this.mVivoGeofenceService.setLowPowerCallbackForAie(callback);
    }

    @Override // com.android.server.location.sdk.IVivoLocationManager
    public boolean isLowPowerValid() {
        return this.mVivoGeofenceService.isLowPowerValid();
    }

    @Override // com.android.server.location.sdk.IVivoLocationManager
    public void aieRequestDramUpdate() {
        this.mVivoGeofenceService.aieRequestDramUpdate();
    }

    @Override // com.android.server.location.sdk.IVivoLocationManager
    public void updateDramFinish(boolean success, String cause) {
        this.mVivoGeofenceService.updateDramFinish(success, cause);
    }

    @Override // com.android.server.location.sdk.IVivoLocationManager
    public void aieEnableScp(boolean enable, String reason) {
        this.mVivoGeofenceService.aieEnableScp(enable, reason);
    }

    @Override // com.android.server.location.sdk.IVivoLocationManager
    public void addProximityAlertRound(double latitude, double longitude, float radius, long expiration, String id, IVivoLocationGeofenceCallback callback) throws RemoteException {
        this.mVivoGeofenceService.addProximityAlertRound(latitude, longitude, radius, expiration, id, callback);
    }

    @Override // com.android.server.location.sdk.IVivoLocationManager
    public void addProximityAlertPolygon(List<Location> points, long expiration, String id, IVivoLocationGeofenceCallback callback) {
        this.mVivoGeofenceService.addProximityAlertPolygon(points, expiration, id, callback);
    }

    @Override // com.android.server.location.sdk.IVivoLocationManager
    public void addProximityAlertWifi(List<String> bssids, int[] levels, long expiration, String id, IVivoLocationGeofenceCallback callback) throws RemoteException {
        this.mVivoGeofenceService.addProximityAlertWifi(bssids, levels, expiration, id, callback);
    }

    @Override // com.android.server.location.sdk.IVivoLocationManager
    public void removeProximityAlertById(String id) {
        this.mVivoGeofenceService.removeProximityAlertById(id);
    }

    @Override // com.android.server.location.sdk.IVivoLocationManager
    public void removeProximityAlert() {
        this.mVivoGeofenceService.removeProximityAlert();
    }
}
