package com.android.server.location.gnss;

import android.content.Context;
import android.location.Location;
import android.os.Bundle;
import android.os.HandlerThread;
import android.os.SystemProperties;
import android.os.WorkSource;
import android.provider.Settings;
import com.android.server.location.VivoLocConf;
import com.android.server.location.VivoLocThread;
import com.android.server.location.VivoLocationDebugPanel;
import com.android.server.location.gnss.VivoCachedLocation;
import com.android.server.location.gnss.VivoFuzzyLocationStatus;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.services.qos.QoSConstants;
import java.util.ArrayList;
import java.util.HashMap;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class VivoCoreLocationManager {
    private static final String KEY_DATE = "date";
    private static final String KEY_FAKE_GPS = "fakeGps";
    private static final String KEY_FAKE_GPS_MAP_LIST = "mapList";
    private static final String KEY_FAKE_GPS_SUPPORT = "support";
    private static final String KEY_FUSED_GPS = "fusedGps";
    private static final String KEY_FUSED_GPS_MAP_LIST = "mapList";
    private static final String KEY_FUSED_GPS_SUPPORT = "support";
    private static final String KEY_VERSION = "version";
    private static final String TAG = "VivoCoreLocationManager";
    private VivoCachedLocation mCachedLocation;
    private Context mContext;
    private VivoCoreLocationManagerCallback mGnssLocationProvider;
    private VivoFakeGpsProvider mVivoFakeGpsProvider;
    private VivoGpsStateMachine mVivoGpsStateMachine;
    private VivoFuzzyLocationStatus vivoFuzzyLocationStatus;
    private VivoFuzzyLocationManager vivoFuzzyLocationmanager;
    public static boolean isFusedLocationSupported = false;
    public static boolean isFakeLocationSupported = false;
    private static String mConfigDate = "unkown";
    private static double mVersion = 1.0d;
    private HandlerThread mThread = null;
    private boolean DEBUG = false;
    private boolean isFakeGpsProviderStarted = false;
    private boolean mReportLocation = false;
    private WorkSource mSource = null;
    private FakeGpsConfig mFakeGpsConfig = null;
    private FusedGpsConfig mFusedGpsConfig = null;

    public interface VivoCoreLocationManagerCallback {
        /* renamed from: enableGps */
        void lambda$initialize$0(boolean z);

        void enableGps(boolean z, boolean z2);

        /* renamed from: reportFusedLocation */
        void lambda$initialize$3(Location location);
    }

    public VivoCoreLocationManager(Context context, VivoCoreLocationManagerCallback gnssProvider) {
        this.mVivoGpsStateMachine = null;
        this.mVivoFakeGpsProvider = null;
        this.mGnssLocationProvider = null;
        this.mCachedLocation = null;
        this.mContext = context;
        this.mGnssLocationProvider = gnssProvider;
        this.mVivoGpsStateMachine = new VivoGpsStateMachine(context, this, VivoLocThread.getInstance().getCoreLocationLooper());
        this.mVivoFakeGpsProvider = new VivoFakeGpsProvider(context, this, VivoLocThread.getInstance().getCoreLocationLooper());
        VivoLocConf config = VivoLocConf.getInstance();
        config.registerListener("fakeGps", new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.gnss.VivoCoreLocationManager$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) {
                this.f$0.parseFakeGpsConfig(contentValuesList);
            }
        });
        config.registerListener("fusedGps", new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.gnss.VivoCoreLocationManager$$ExternalSyntheticLambda1
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) {
                this.f$0.parseFusedGpsConfig(contentValuesList);
            }
        });
        this.vivoFuzzyLocationStatus = VivoFuzzyLocationStatus.getInstance();
        this.vivoFuzzyLocationStatus.registerFuzzyAppListener(new VivoFuzzyLocationStatus.FuzzyAppsListener() { // from class: com.android.server.location.gnss.VivoCoreLocationManager$$ExternalSyntheticLambda2
            @Override // com.android.server.location.gnss.VivoFuzzyLocationStatus.FuzzyAppsListener
            public final void onSettingsChanged(HashMap map) {
                this.f$0.onFuzzySettingsChanged(map);
            }
        });
        this.mCachedLocation = VivoCachedLocation.getInstance();
        this.mCachedLocation.initCallback(context, new VivoCachedLocation.ReportLocationInterface() { // from class: com.android.server.location.gnss.VivoCoreLocationManager$$ExternalSyntheticLambda3
            @Override // com.android.server.location.gnss.VivoCachedLocation.ReportLocationInterface
            public final void reportLocation(Location location) {
                this.f$0.reportCachedLocation(location);
            }
        }, new VivoCachedLocation.PreStartGpsInterface() { // from class: com.android.server.location.gnss.VivoCoreLocationManager$$ExternalSyntheticLambda4
            @Override // com.android.server.location.gnss.VivoCachedLocation.PreStartGpsInterface
            public final void startGps(boolean z) {
                this.f$0.preStartGps(z);
            }
        });
        VivoLocationDebugPanel.getInstance().addDebugStringCallback(TAG, new VivoLocationDebugPanel.DebugStringCallback() { // from class: com.android.server.location.gnss.VivoCoreLocationManager$$ExternalSyntheticLambda5
            @Override // com.android.server.location.VivoLocationDebugPanel.DebugStringCallback
            public final String getDebugString() {
                return this.f$0.getDebugString();
            }
        });
    }

    public void onStartNavigating() {
        if (isFusedLocationSupported) {
            this.mVivoGpsStateMachine.onStartNavigating();
            if (this.DEBUG) {
                VLog.d(TAG, "Fused:onStartNavigating");
            }
        } else if (isFakeLocationSupported) {
            this.mVivoFakeGpsProvider.onStartNavigating();
            this.isFakeGpsProviderStarted = true;
            if (this.DEBUG) {
                VLog.d(TAG, "Fake:onStartNavigating");
            }
        }
        this.mCachedLocation.onStartNavigating();
    }

    public void onStopNavigating() {
        if (isFusedLocationSupported) {
            this.mVivoGpsStateMachine.onStopNavigating();
            if (this.DEBUG) {
                VLog.d(TAG, "Fused:onStopNavigating");
            }
        } else if (isFakeLocationSupported) {
            this.mVivoFakeGpsProvider.onStopNavigating();
            this.isFakeGpsProviderStarted = false;
            if (this.DEBUG) {
                VLog.d(TAG, "Fake:onStopNavigating");
            }
        }
        this.mCachedLocation.onStopNavigating();
    }

    public void onReportGpsLocation(Location location) {
        if (isFusedLocationSupported) {
            this.mVivoGpsStateMachine.onReportGpsLocation(location);
            if (this.DEBUG) {
                VLog.d(TAG, "Fused:onReportGpsLocation");
            }
        } else if (isFakeLocationSupported) {
            this.mVivoFakeGpsProvider.onReportGpsLocation(location);
            if (this.DEBUG) {
                VLog.d(TAG, "Fake:onReportGpsLocation");
            }
        } else {
            reportFusedLocation(location, false);
        }
        this.mCachedLocation.onLocationChanged(location);
    }

    public void onSetRequest(boolean reportLocation, WorkSource source) {
        this.mReportLocation = reportLocation;
        this.mSource = source;
        if (isFusedLocationSupported) {
            this.mVivoGpsStateMachine.onSetRequest(this.mReportLocation, source);
            if (this.DEBUG) {
                VLog.d(TAG, "Fused:onSetRequest");
            }
        } else if (isFakeLocationSupported) {
            this.mVivoFakeGpsProvider.onSetRequest(this.mReportLocation, source);
            if (this.DEBUG) {
                VLog.d(TAG, "Fake:onSetRequest");
            }
        }
        this.mCachedLocation.onSetRequest(this.mReportLocation, source);
    }

    public int[] onReportSvStatus(int svCount, float[] mCn0s, float[] mSvElevations, float[] mSvAzimuths) {
        if (isFusedLocationSupported) {
            if (this.DEBUG) {
                VLog.d(TAG, "Fused:onReportSvStatus");
            }
            return this.mVivoGpsStateMachine.onReportSvStatus(svCount, mCn0s, mSvElevations, mSvAzimuths);
        }
        return new int[]{0, 0};
    }

    public void reportCachedLocation(Location location) {
        reportFusedLocation(location, false);
    }

    public void reportFusedLocation(Location location) {
        reportFusedLocation(location, true);
    }

    public void reportFusedLocation(Location location, boolean isFused) {
        if (!isFused) {
            this.mGnssLocationProvider.lambda$initialize$3(location);
            return;
        }
        String dbProp = SystemProperties.get("persist.sys.FusedGpsDebug", "none");
        if ("dg".equals(dbProp)) {
            VLog.d(TAG, "Fused: fake dg location.");
            location.setLatitude(22.774855d);
            location.setLongitude(113.761268d);
        } else if ("sz".equals(dbProp)) {
            VLog.d(TAG, "Fused: fake sz location.");
            location.setLatitude(22.577355d);
            location.setLongitude(114.00654d);
        }
        if (isFused && !location.hasBearing()) {
            location.setBearing((float) Math.random());
        }
        if (isFused && !location.hasSpeed()) {
            location.setSpeed((float) Math.random());
        }
        Bundle bundle = location.getExtras();
        if (bundle == null) {
            bundle = new Bundle();
            location.setExtras(bundle);
        }
        if (bundle.getInt("satellites") == 0) {
            bundle.putInt("satellites", 31);
        }
        if (bundle.getInt("meanCn0") == 0) {
            bundle.putInt("meanCn0", ((int) (Math.random() * 5.0d)) + 27);
        }
        if (bundle.getInt("maxCn0") == 0) {
            bundle.putInt("maxCn0", 41);
        }
        boolean z = false;
        if (!bundle.getBoolean("cc", false)) {
            this.mCachedLocation.onLocationChanged(location);
        }
        if (this.mCachedLocation.needControlWeixinLoc() && Settings.Global.getInt(this.mContext.getContentResolver(), "vivo_requesting_gps", 0) == 1) {
            z = true;
        }
        boolean enable = z;
        if (enable && needDrop(bundle)) {
            VLog.d(TAG, "wechat requesting gps and we get a cell network location, drop. netType:" + bundle.getString("netType"));
        } else if (enable && this.mCachedLocation.betterThanWifi()) {
            VLog.d(TAG, "wechat requesting gps but wifi loc quatity is worse, drop wifi. netType:" + bundle.getString("netType"));
        } else {
            VLog.d(TAG, "report fused.");
            this.mGnssLocationProvider.lambda$initialize$3(location);
        }
    }

    private boolean needDrop(Bundle bundle) {
        if (bundle == null || "cl".equals(bundle.getString("netType")) || "3".equals(bundle.getString("reType"))) {
            return true;
        }
        if ("vivo_nlp".equals(bundle.getString(QoSConstants.BUNDLE_KEY_COMPILE_SOURCE))) {
            if ("2".equals(bundle.getString("type")) || "3".equals(bundle.getString("type")) || !"new".equals(bundle.getString("fuse_type"))) {
                return true;
            }
            return false;
        }
        return false;
    }

    public void enableGps(boolean enable) {
        this.mGnssLocationProvider.lambda$initialize$0(enable);
    }

    public void preStartGps(boolean enable) {
        this.mGnssLocationProvider.enableGps(enable, true);
    }

    public static class FakeGpsConfig {
        public boolean support;
        public String[] whiteList;

        public FakeGpsConfig(boolean support, String[] list) {
            this.support = false;
            this.whiteList = new String[0];
            this.support = support;
            if (list != null) {
                this.whiteList = list;
            }
        }
    }

    public static class FusedGpsConfig {
        public HashMap<String, Integer> parameterHashmap;
        public boolean support;
        public String[] whiteList;

        public FusedGpsConfig(boolean support, String[] list, HashMap<String, Integer> hashmap) {
            this.support = false;
            this.whiteList = new String[0];
            this.parameterHashmap = new HashMap<>();
            this.support = support;
            if (list != null) {
                this.whiteList = list;
            }
            if (hashmap != null) {
                this.parameterHashmap = hashmap;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void parseFakeGpsConfig(ContentValuesList list) {
        String[] maps;
        if (list == null) {
            return;
        }
        isFakeLocationSupported = Boolean.parseBoolean(list.getValue("support"));
        String mapList = list.getValue("mapList");
        if (mapList != null) {
            maps = mapList.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        } else {
            maps = new String[0];
        }
        this.mFakeGpsConfig = new FakeGpsConfig(isFakeLocationSupported, maps);
        if (this.mVivoFakeGpsProvider != null) {
            this.mVivoFakeGpsProvider.onFakeGpsConfigChanged(this.mFakeGpsConfig);
        } else if (this.DEBUG) {
            VLog.d(TAG, "parseFakeGpsConfig mVivoFakeGpsProvider is null.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void parseFusedGpsConfig(ContentValuesList list) {
        String[] maps;
        if (list == null) {
            return;
        }
        boolean support = Boolean.parseBoolean(list.getValue("support"));
        VLog.d(TAG, "VivoFusedLocation support: " + support);
        String mapList = list.getValue("mapList");
        if (mapList != null) {
            maps = mapList.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        } else {
            maps = new String[0];
        }
        HashMap<String, Integer> hashmaps = new HashMap<>();
        hashmaps.put("GpsScoreThreshold", Integer.valueOf(Integer.parseInt(list.getValue("GpsScoreThreshold"))));
        hashmaps.put("L4WifiCount", Integer.valueOf(Integer.parseInt(list.getValue("L4WifiCount"))));
        hashmaps.put("L3WifiCount", Integer.valueOf(Integer.parseInt(list.getValue("L3WifiCount"))));
        hashmaps.put("L4WifiScore", Integer.valueOf(Integer.parseInt(list.getValue("L4WifiScore"))));
        hashmaps.put("L3WifiScore", Integer.valueOf(Integer.parseInt(list.getValue("L3WifiScore"))));
        this.mFusedGpsConfig = new FusedGpsConfig(support, maps, hashmaps);
        if (this.mVivoGpsStateMachine != null) {
            this.mVivoGpsStateMachine.onFusedGpsConfigChanged(this.mFusedGpsConfig);
            isFusedLocationSupported = true;
            if (this.mSource != null) {
                this.mVivoGpsStateMachine.onSetRequest(this.mReportLocation, this.mSource);
            }
            if (this.isFakeGpsProviderStarted) {
                this.mVivoFakeGpsProvider.onStopNavigating();
                this.mVivoGpsStateMachine.onStartNavigating();
                this.isFakeGpsProviderStarted = false;
                return;
            }
            return;
        }
        if (this.DEBUG) {
            VLog.d(TAG, "parseFusedGpsConfig mVivoGpsStateMachine is null.");
        }
    }

    public void addWhitePackage(ArrayList<String> enabledList) {
        if (isFusedLocationSupported) {
            this.mVivoGpsStateMachine.addWhitePackage(enabledList);
        } else if (isFakeLocationSupported) {
            this.mVivoFakeGpsProvider.addWhitePackage(enabledList);
        }
    }

    public void removeWhitePackage(ArrayList<String> disabledList) {
        if (isFusedLocationSupported) {
            this.mVivoGpsStateMachine.removeWhitePackage(disabledList);
        } else if (isFakeLocationSupported) {
            this.mVivoFakeGpsProvider.removeWhitePackage(disabledList);
        }
    }

    public void onFuzzySettingsChanged(HashMap<Integer, ArrayList<String>> fuzzyAppsMap) {
        ArrayList<String> enabledList = fuzzyAppsMap.get(1);
        if (enabledList != null && !enabledList.isEmpty()) {
            addWhitePackage(enabledList);
        }
        ArrayList<String> disabledList = fuzzyAppsMap.get(0);
        if (disabledList != null && !disabledList.isEmpty()) {
            removeWhitePackage(disabledList);
        }
    }

    public void setDebug(boolean debug) {
        this.DEBUG = debug;
        this.mVivoGpsStateMachine.setDebug(debug);
        this.mVivoFakeGpsProvider.setDebug(debug);
        VivoCachedLocation.D = debug;
        if (this.DEBUG) {
            VLog.d(TAG, "setDebug");
        }
    }

    public String getDebugString() {
        StringBuffer sbuf = new StringBuffer();
        sbuf.append("当前使用:");
        if (isFusedLocationSupported) {
            sbuf.append("混合定位").append("\n");
            sbuf.append(this.mVivoGpsStateMachine.getDebugString());
        } else if (isFakeLocationSupported) {
            sbuf.append("Fake GPS").append("\n");
            sbuf.append(this.mVivoFakeGpsProvider.getDebugString());
        } else {
            sbuf.append("原生GPS").append("\n");
        }
        return sbuf.toString();
    }
}
