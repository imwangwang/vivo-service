package com.android.server.location;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.SystemProperties;
import com.vivo.common.utils.VLog;
import com.vivo.framework.configuration.ConfigurationManager;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import java.util.ArrayList;
import java.util.Iterator;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public final class VivoLocConf {
    private static final String AGPS_CONF_FILE = "/data/bbkcore/GpsConfiguration_VivoAGPSConfig_v2.0.xml";
    public static final String API_CONTROL = "ApiControl";
    public static final String APP_FILTER = "APPFilter";
    public static final String CACHED_LOCATION = "VivoCachedLocation";
    private static final String CACHED_LOCATION_FILE = "/data/bbkcore/VivoLocationFeatureConfig_VivoCachedLocation_v1.0.xml";
    public static final String CLK_PARAMS = "clkParams";
    public static final String CN0_STRENGTH = "cn0Strength";
    public static final String CN0_WEAK = "cn0Weak";
    public static final String FAKE_GPS = "fakeGps";
    public static final String FAKE_LOC_STATE = "FakeLocState";
    public static final String FUSED_GPS = "fusedGps";
    public static final String FUZZY_CONFIG = "FuzzyConfig";
    public static final String FUZZY_LOCATION = "FuzzyLocation";
    private static final String FUZZY_LOCATION_CONFIGURATION_FILE = "/data/bbkcore/FuzzyLocationConfiguration_FuzzyLocationConfiguration_V12.0.xml";
    public static final String GARAGE_CONFIG = "GarageDetect";
    private static final String GPS_CONFIGURATION_FILE = "/data/bbkcore/GpsConfiguration_vivo_gps_configuration_4.0.xml";
    private static final String INTENT_DEVICE_BOOT = "android.intent.action.BOOT_COMPLETED";
    private static final String INTENT_DUMP_INFO = "com.android.server.VivoLocConf.debug.dump";
    private static final String INTENT_GET_CONFIG = "com.android.server.VivoLocConf.debug.update";
    private static final String LOCATION_APP_FILTER = "/data/bbkcore/VivoLocationAppFilter_VivoLocationAppFilter_v2.0.xml";
    public static final String LOCATION_DIAGNOSTIC = "VivoLocationDiagnostic";
    private static final String LOCATION_DIAGNOSTIC_FILE = "/data/bbkcore/VivoLocationFeatureConfig_VivoLocationDiagnostic_v2.0.xml";
    private static final String LOCATION_FEATURE_CONFIG_FILE = "/data/bbkcore/VivoLocationFeatureConfig_VivoLocationFeatureConfig_v2.0.xml";
    public static final String LOCATION_NOTIFY = "VivoLocationNotify";
    private static final String LOCATION_NOTIFY_FILE = "/data/bbkcore/VivoLocationNotify_vivoLocationNotify_v2.0.xml";
    private static final String LOCATION_VCODE_FILE = "/data/bbkcore/VivoLocationFeatureConfig_VivoLocationVCD_v1.0.xml";
    private static final String LOWPOWER_LOCATION_ENGINE_FILE = "/data/bbkcore/VivoLocationFeatureConfig_VivoLowPowerLocationEngine_v1.0.xml";
    public static final String LOW_POWER_ENGINE_CONFIG = "LowPowerEngine";
    public static final String MAPS_DATA_TRANS = "MapsDataTrans";
    public static final String MAP_POINTER_CONFIG = "MapPointerVCode";
    public static final String MOCK_LOCATION_RECOVERY_NOTIFY = "VivoMockLocationRecoveryNotify";
    private static final String MOCK_LOCATION_RECOVERY_NOTIFY_FILE = "/data/bbkcore/VivoMockLocationRecoveryNotify_VivoMockLocationRecoveryNotify_v2.0.xml";
    public static final String NETWORK_LOCATION_PROVIDER = "NetworkLocationProvider";
    private static final String NETWORK_LOCATION_PROVIDER_FILE = "/data/bbkcore/NetworkLocationProvider_NetworkLocationProvider_2.0.xml";
    public static final String OTHERS = "Others";
    public static final String RTK_CONFIG = "RTKConfig";
    private static final String RTK_LOCATION_CONFIGURATION_FILE = "/data/bbkcore/VivoHighAccLocation_VivoHighAccLocation_v1.0.xml";
    private static final String TAG = "VivoLocConf";
    public static final String VCODE_CONFIG = "LocationVCode";
    public static final String VPDR_CONFIG = "VPDRConfig";
    public static final String WEAK_SIGNAL_SCENE_DETECT_CONFIG = "WeakSigSceneDetect";
    private static ConfigurationManager mConfigurationManager;
    public static boolean D = false;
    public static boolean isSupportAutoTest = "true".equals(SystemProperties.get("persist.vivo.loc.autotest.support", "0"));
    public static final String AGPS_CONFIG = "AGPS-" + SystemProperties.get(ISystemPropKey.PRODUCT_SOLUTION, "unknow");
    private static VivoLocConf sVivoLocConf = null;
    private ArrayList<MyConfig> mConfigList = new ArrayList<>();
    private Context mContext = null;
    private Object mLock = new Object();
    private Handler mHandler = null;
    private final BroadcastReceiver mBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.location.VivoLocConf.3
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            VLog.d(VivoLocConf.TAG, "receive broadcast intent, action: " + action);
            if (action == null) {
                return;
            }
            if (action.equals(VivoLocConf.INTENT_DUMP_INFO)) {
                VivoLocConf.this.dumpAll();
            } else if (action.equals(VivoLocConf.INTENT_GET_CONFIG) || action.equals(VivoLocConf.INTENT_DEVICE_BOOT)) {
                VivoLocConf.this.freshAllConfig();
            }
        }
    };

    public interface ContentValuesListChangedListener {
        void onConfigChanged(ContentValuesList contentValuesList);
    }

    public static synchronized VivoLocConf getInstance() {
        if (sVivoLocConf == null) {
            sVivoLocConf = new VivoLocConf();
        }
        return sVivoLocConf;
    }

    private VivoLocConf() {
    }

    public void init(Context context, Handler handler) {
        this.mContext = context;
        this.mHandler = handler;
        if (mConfigurationManager == null) {
            mConfigurationManager = ConfigurationManager.getInstance();
        }
        this.mConfigList.clear();
        this.mConfigList.add(new MyConfig(GPS_CONFIGURATION_FILE, FAKE_GPS));
        this.mConfigList.add(new MyConfig(GPS_CONFIGURATION_FILE, FUSED_GPS));
        this.mConfigList.add(new MyConfig(GPS_CONFIGURATION_FILE, CN0_WEAK));
        this.mConfigList.add(new MyConfig(GPS_CONFIGURATION_FILE, CLK_PARAMS));
        this.mConfigList.add(new MyConfig(GPS_CONFIGURATION_FILE, CN0_STRENGTH));
        this.mConfigList.add(new MyConfig(NETWORK_LOCATION_PROVIDER_FILE, NETWORK_LOCATION_PROVIDER));
        this.mConfigList.add(new MyConfig(LOCATION_NOTIFY_FILE, LOCATION_NOTIFY));
        this.mConfigList.add(new MyConfig(MOCK_LOCATION_RECOVERY_NOTIFY_FILE, MOCK_LOCATION_RECOVERY_NOTIFY));
        this.mConfigList.add(new MyConfig(LOCATION_FEATURE_CONFIG_FILE, FAKE_LOC_STATE));
        this.mConfigList.add(new MyConfig(LOCATION_FEATURE_CONFIG_FILE, VPDR_CONFIG));
        this.mConfigList.add(new MyConfig(LOCATION_FEATURE_CONFIG_FILE, API_CONTROL));
        this.mConfigList.add(new MyConfig(LOCATION_FEATURE_CONFIG_FILE, OTHERS));
        this.mConfigList.add(new MyConfig(LOCATION_APP_FILTER, APP_FILTER));
        this.mConfigList.add(new MyConfig(LOCATION_DIAGNOSTIC_FILE, LOCATION_DIAGNOSTIC));
        this.mConfigList.add(new MyConfig(FUZZY_LOCATION_CONFIGURATION_FILE, FUZZY_LOCATION));
        this.mConfigList.add(new MyConfig(FUZZY_LOCATION_CONFIGURATION_FILE, FUZZY_CONFIG));
        this.mConfigList.add(new MyConfig(RTK_LOCATION_CONFIGURATION_FILE, RTK_CONFIG));
        this.mConfigList.add(new MyConfig(CACHED_LOCATION_FILE, "VivoCachedLocation"));
        this.mConfigList.add(new MyConfig(AGPS_CONF_FILE, AGPS_CONFIG));
        this.mConfigList.add(new MyConfig(LOCATION_VCODE_FILE, VCODE_CONFIG));
        this.mConfigList.add(new MyConfig(GPS_CONFIGURATION_FILE, LOW_POWER_ENGINE_CONFIG));
        this.mConfigList.add(new MyConfig(LOCATION_VCODE_FILE, MAP_POINTER_CONFIG));
        this.mConfigList.add(new MyConfig(LOCATION_FEATURE_CONFIG_FILE, WEAK_SIGNAL_SCENE_DETECT_CONFIG));
        this.mConfigList.add(new MyConfig(GPS_CONFIGURATION_FILE, MAPS_DATA_TRANS));
        this.mConfigList.add(new MyConfig(LOCATION_FEATURE_CONFIG_FILE, GARAGE_CONFIG));
        if (handler != null) {
            handler.post(new Runnable() { // from class: com.android.server.location.VivoLocConf.1
                @Override // java.lang.Runnable
                public void run() {
                    Iterator it = VivoLocConf.this.mConfigList.iterator();
                    while (it.hasNext()) {
                        MyConfig config = (MyConfig) it.next();
                        config.register();
                    }
                    IntentFilter intentFilter = new IntentFilter();
                    intentFilter.addAction(VivoLocConf.INTENT_DUMP_INFO);
                    intentFilter.addAction(VivoLocConf.INTENT_GET_CONFIG);
                    intentFilter.addAction(VivoLocConf.INTENT_DEVICE_BOOT);
                    VivoLocConf.this.mContext.registerReceiver(VivoLocConf.this.mBroadcastReceiver, intentFilter, 2);
                }
            });
        } else {
            VLog.e(TAG, "no thread for dbg operation!!!");
        }
    }

    public void registerListener(final String name, final ContentValuesListChangedListener listener) {
        if (this.mHandler == null || name == null || name.isEmpty() || listener == null) {
            return;
        }
        this.mHandler.post(new Runnable() { // from class: com.android.server.location.VivoLocConf.2
            @Override // java.lang.Runnable
            public void run() {
                Iterator it = VivoLocConf.this.mConfigList.iterator();
                while (it.hasNext()) {
                    MyConfig config = (MyConfig) it.next();
                    if (name.equals(config.getName())) {
                        config.addListener(listener);
                    }
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dumpAll() {
        VLog.d(TAG, "******************************* Dump VivoLocConf begin *************************\n");
        Iterator<MyConfig> it = this.mConfigList.iterator();
        while (it.hasNext()) {
            MyConfig config = it.next();
            config.dump();
        }
        VLog.d(TAG, "******************************* Dump VivoLocConf end ***************************\n");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void freshAllConfig() {
        Iterator<MyConfig> it = this.mConfigList.iterator();
        while (it.hasNext()) {
            MyConfig config = it.next();
            config.updateList();
        }
    }

    private class MyConfig extends ConfigurationObserver {
        private String mFile;
        private ContentValuesList mList;
        private ArrayList<ContentValuesListChangedListener> mListener = new ArrayList<>();
        private String mName;

        public MyConfig(String file, String name) {
            this.mFile = file;
            this.mName = name;
        }

        public void register() {
            this.mList = VivoLocConf.mConfigurationManager.getContentValuesList(this.mFile, this.mName);
            VivoLocConf.mConfigurationManager.registerObserver(this.mList, this);
        }

        public void onConfigChange(String file, String name) {
            VLog.d(VivoLocConf.TAG, "config update,module:" + this.mName + " file:" + file + " name:" + name);
            updateList();
        }

        public void updateList() {
            synchronized (VivoLocConf.this.mLock) {
                this.mList = VivoLocConf.mConfigurationManager.getContentValuesList(this.mFile, this.mName);
                if (this.mList != null) {
                    Iterator<ContentValuesListChangedListener> it = this.mListener.iterator();
                    while (it.hasNext()) {
                        ContentValuesListChangedListener listener = it.next();
                        inform(listener);
                    }
                }
            }
        }

        public void addListener(ContentValuesListChangedListener listener) {
            synchronized (VivoLocConf.this.mLock) {
                VLog.d(VivoLocConf.TAG, "addListener " + this.mName);
                this.mListener.add(listener);
                inform(listener);
            }
        }

        private void inform(ContentValuesListChangedListener listener) {
            if (this.mList != null && this.mList.getValues() != null && this.mList.getValues().size() != 0) {
                if (VivoLocConf.D) {
                    VLog.d(VivoLocConf.TAG, "notify Listener " + this.mName + " changed, content:" + this.mList);
                }
                try {
                    listener.onConfigChanged(this.mList);
                    return;
                } catch (Exception e) {
                    VLog.e(VivoLocConf.TAG, e.toString());
                    return;
                }
            }
            VLog.d(VivoLocConf.TAG, "Config is empty, name:" + this.mName);
        }

        public String getName() {
            return this.mName;
        }

        public ContentValuesList getList() {
            return this.mList;
        }

        public void dump() {
            VLog.d(VivoLocConf.TAG, "-------" + this.mName + "-----------" + this.mFile + "----------");
            VLog.d(VivoLocConf.TAG, this.mList == null ? "Empty" : this.mList.toString());
        }
    }
}
