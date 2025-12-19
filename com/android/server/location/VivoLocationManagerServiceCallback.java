package com.android.server.location;

import android.location.Criteria;
import android.location.Location;
import android.location.LocationResult;
import android.os.Binder;
import com.android.server.location.IVivoLocationManagerService;
import com.android.server.location.provider.IVivoLocationProviderManager;
import com.vivo.common.utils.VLog;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.util.HashMap;
import java.util.List;

/* loaded from: classes.dex */
public class VivoLocationManagerServiceCallback {
    public static final String TAG = "VivoLocationManagerServiceCallback";
    private static VivoLocationManagerServiceCallback sInstance;
    IVivoLocationManagerService.IntfGetProviders mGetProvidersCallback;
    HashMap<String, IVivoLocationProviderManager.IntfIsMockCallback> mIsMockCallbacks = new HashMap<>();
    IVivoLocationManagerService.IntfRemoveTestProvider mRemoveTestProviderCallback;
    IVivoLocationManagerService.IntfReportLocation mReportLocationCallback;

    public static synchronized VivoLocationManagerServiceCallback getInstance() {
        if (sInstance == null) {
            sInstance = new VivoLocationManagerServiceCallback();
        }
        return sInstance;
    }

    private VivoLocationManagerServiceCallback() {
    }

    public void setGetProvidersCallback(IVivoLocationManagerService.IntfGetProviders callback) {
        this.mGetProvidersCallback = callback;
    }

    public void setRemoveTestProviderCallback(IVivoLocationManagerService.IntfRemoveTestProvider callback) {
        this.mRemoveTestProviderCallback = callback;
    }

    public void setReportLocationCallback(IVivoLocationManagerService.IntfReportLocation callback) {
        this.mReportLocationCallback = callback;
    }

    public void setIsMockCallback(String providerName, IVivoLocationProviderManager.IntfIsMockCallback callback) {
        this.mIsMockCallbacks.put(providerName, callback);
    }

    public void reportLocation(String provider, Location location) {
        reportLocation(provider, LocationResult.wrap(new Location[]{location}));
    }

    public void reportLocation(String provider, LocationResult result) {
        if (this.mReportLocationCallback != null) {
            this.mReportLocationCallback.reportLocation(provider, result);
        }
    }

    public List<String> getProviders() {
        return getProviders(null, true);
    }

    public List<String> getProviders(Criteria criteria, boolean enabledOnly) {
        if (this.mGetProvidersCallback != null) {
            return this.mGetProvidersCallback.getProviders(criteria, enabledOnly);
        }
        return null;
    }

    public void removeTestProvider(String provider, String tag) {
        try {
            removeTestProvider(provider, VivoPermissionUtils.OS_PKG, "0");
            VLog.d(tag, "removeTestProvider: uid: " + Binder.getCallingUid() + "  provider:" + provider + " successfully");
        } catch (SecurityException e) {
            VLog.d(tag, e.toString());
            VLog.d(tag, "removeTestProvider: uid: " + Binder.getCallingUid() + "  provider:" + provider + " failed");
        }
    }

    public void removeTestProvider(String provider, String packageName, String attributionTag) {
        if (this.mRemoveTestProviderCallback != null) {
            this.mRemoveTestProviderCallback.removeTestProvider(provider, packageName, attributionTag);
        }
    }

    public boolean isMock(String provider) {
        if (this.mIsMockCallbacks.get(provider) != null) {
            return this.mIsMockCallbacks.get(provider).isMock();
        }
        VLog.d(TAG, "isMock: mIsMockCallbacks is null: " + provider);
        return false;
    }
}
