package com.vivo.services.timezone;

import android.content.Context;
import android.os.HandlerThread;
import android.os.SystemProperties;
import android.util.FtFeature;
import com.vivo.common.utils.VLog;
import com.vivo.framework.configuration.ConfigurationManager;
import java.util.List;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.StringList;
import vivo.app.timezone.ITZManager;

/* loaded from: classes.dex */
public class TZManagerService extends ITZManager.Stub {
    private static final String ATTRIBUTION_ID = "TZManagerService";
    private static final String LIST_ONLINE_CONFIGURATION_DATA = "online_configuration_data";
    private static final String PUSH_FILE = "/data/bbkcore/combined_timezone_list_timezone_data_push_1.0.xml";
    private static final String TAG = "TZManagerService";
    private static ConfigurationManager configurationManager;
    private static StringList items;
    private static TZManagerService sInstance = null;
    private LocationUpdateHelper mLocationUpdateHelper;
    HandlerThread mHandlerThread = new HandlerThread("time-zone-moniter");
    private ConfigurationObserver configurationObserver = new ConfigurationObserver() { // from class: com.vivo.services.timezone.TZManagerService.2
        public void onConfigChange(String file, String name) {
            if (TZManagerService.configurationManager == null) {
                TZManagerService.configurationManager = ConfigurationManager.getInstance();
            }
            TZManagerService.items = TZManagerService.configurationManager.getStringList(TZManagerService.PUSH_FILE, TZManagerService.LIST_ONLINE_CONFIGURATION_DATA);
        }
    };

    private TZManagerService(final Context context) {
        this.mHandlerThread.start();
        this.mHandlerThread.getThreadHandler().post(new Runnable() { // from class: com.vivo.services.timezone.TZManagerService.1
            @Override // java.lang.Runnable
            public void run() {
                VLog.d("TZManagerService", "start init TZManagerService");
                long interval = Integer.parseInt(SystemProperties.get("temp.timezone.check.interval", "45")) * 60 * 1000;
                LocationUpdateHelper.makeDefaultUpdater(context.createAttributionContext("TZManagerService"), TZManagerService.this, TZManagerService.this.mHandlerThread.getLooper(), interval);
                TZManagerService.this.mLocationUpdateHelper = LocationUpdateHelper.getInstance();
                VLog.d("TZManagerService", "end init TZManagerService");
            }
        });
        if (configurationManager == null) {
            configurationManager = ConfigurationManager.getInstance();
        }
        items = configurationManager.getStringList(PUSH_FILE, LIST_ONLINE_CONFIGURATION_DATA);
        configurationManager.registerObserver(items, this.configurationObserver);
    }

    public static TZManagerService getInstance(Context context) {
        if (!FtFeature.isFeatureSupport("vivo.software.timezonecorrection")) {
            return null;
        }
        if (sInstance == null) {
            sInstance = new TZManagerService(context);
        }
        return sInstance;
    }

    public void plmnUpdateTimeZone(String timeZone) {
    }

    public String locationToTimeZone(double lat, double lon) {
        return "";
    }

    public List<String> getOnlineConfigurationData() {
        try {
            if (items != null && items.getValues().size() != 0) {
                return items.getValues();
            }
            return null;
        } catch (Exception e) {
            VLog.e("TZManagerService", "getOnlineConfigurationData list dead", e);
            e.printStackTrace();
            return null;
        }
    }

    public boolean shouldInterceptNITZ() {
        return this.mLocationUpdateHelper.shouldInterceptNITZ();
    }
}
