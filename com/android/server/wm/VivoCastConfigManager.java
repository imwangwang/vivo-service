package com.android.server.wm;

import android.os.Bundle;
import android.os.FtBuild;
import android.os.SystemProperties;
import android.util.ArrayMap;
import android.util.FtDeviceInfo;
import android.util.SparseArray;
import java.util.ArrayList;
import java.util.List;
import vivo.app.vivocast.VivoCastManager;
import vivo.app.vivocast.VivoCastUtils;
import vivo.util.CastLog;

/* loaded from: classes.dex */
public class VivoCastConfigManager {
    private static final String TAG = "CastConfig";
    public static final String VIVO_SYNC_ARD_MIRROR = "android_mirror";
    public static final String VIVO_SYNC_DRAWN_NOTIFY = "drawn_notify";
    public static final String VIVO_SYNC_MEETING_CAST = "meeting_cast";
    public static final String VIVO_SYNC_RECENT_TASK = "recent_task";
    public static final String VIVO_SYNC_SEC_IMETHOD = "unhide_sec_imethod";
    public static final String VIVO_SYNC_SETTINGS_PROVIDER = "settings_provider";
    public static final String VIVO_SYNC_SOFTBOARD = "soft_keyboard";
    private static final boolean DEBUG = SystemProperties.getBoolean("persist.castconfig.log", false);
    private static VivoCastConfigManager sInstance = null;
    private SparseArray<List<String>> mTypeValues = new SparseArray<>();
    private final ArrayMap<String, Boolean> mFeatureMap = new ArrayMap<>();
    private int mGptVersionCode = -1;
    private String mSupportFeatures = "";
    private final Object mLock = new Object();
    private SparseArray<List<String>> mSupportApps = new SparseArray<>();

    public static VivoCastConfigManager getInstance() {
        if (sInstance == null) {
            synchronized (VivoCastConfigManager.class) {
                if (sInstance == null) {
                    sInstance = new VivoCastConfigManager();
                }
            }
        }
        return sInstance;
    }

    private VivoCastConfigManager() {
        CastLog.D(TAG, "VivoCastConfigManager.");
        addFeature(VIVO_SYNC_RECENT_TASK);
        addFeature(VIVO_SYNC_SOFTBOARD);
        addFeature(VIVO_SYNC_SETTINGS_PROVIDER);
        addFeature(VIVO_SYNC_DRAWN_NOTIFY);
        addFeature(VIVO_SYNC_MEETING_CAST);
        addFeature(VIVO_SYNC_SEC_IMETHOD);
        addFeature(VIVO_SYNC_ARD_MIRROR);
        initFeatureMap();
    }

    public void setCustomConfig(Bundle config) {
    }

    public void clear(int type) {
        synchronized (VivoCastConfigManager.class) {
            this.mTypeValues.remove(type);
        }
    }

    public void clearAll() {
        synchronized (VivoCastConfigManager.class) {
            this.mTypeValues.clear();
        }
    }

    public void updateConfigs(int type, List<String> list) {
        synchronized (VivoCastConfigManager.class) {
            if (list == null) {
                this.mTypeValues.remove(type);
                return;
            }
            this.mTypeValues.put(type, list);
            if (DEBUG || CastLog.DEBUG) {
                for (int i = 0; i < this.mTypeValues.size(); i++) {
                    CastLog.D(TAG, "---------------key: " + this.mTypeValues.keyAt(i));
                    List<String> values = this.mTypeValues.valueAt(i);
                    if (values != null) {
                        for (String value : values) {
                            CastLog.D(TAG, "value= " + value);
                        }
                    }
                }
            }
            VivoCastUtils.onCastConfigUpdated(type, list);
        }
    }

    public List<String> getConfig(int type) {
        List<String> list;
        synchronized (VivoCastConfigManager.class) {
            list = this.mTypeValues.get(type);
        }
        return list;
    }

    public void dumpConfig() {
        synchronized (VivoCastConfigManager.class) {
            CastLog.D(TAG, "---------------DUMP CONFIG----------------");
            for (int i = 0; i < this.mTypeValues.size(); i++) {
                CastLog.D(TAG, "---------------key: " + this.mTypeValues.keyAt(i));
                List<String> values = this.mTypeValues.valueAt(i);
                if (values != null) {
                    for (String value : values) {
                        CastLog.D(TAG, "value= " + value);
                    }
                }
            }
            CastLog.D(TAG, "\n------------------");
            ArrayList<Integer> ids = VivoCastManager.getSpecialMeetingIds();
            CastLog.D(TAG, "meetingIds: " + ids);
            CastLog.D(TAG, "supportfeature: " + this.mSupportFeatures);
            CastLog.D(TAG, "---------------DUMP CONFIG END----------------");
        }
    }

    public void addFeature(String feature) {
        this.mSupportFeatures += VivoWmsFoldUiUtil.COMMA_SEPARATOR + feature;
    }

    public boolean isFeatureSupport(String feature) {
        return this.mSupportFeatures.contains(feature);
    }

    public void setSupportApps(int displayId, List<String> apps) {
        synchronized (this.mLock) {
            this.mSupportApps.put(displayId, apps);
        }
    }

    public List<String> getSupportApps(int displayId) {
        List<String> list;
        synchronized (this.mLock) {
            list = this.mSupportApps.get(displayId);
        }
        return list;
    }

    public void clearSupportApps(int displayId) {
        synchronized (this.mLock) {
            this.mSupportApps.remove(displayId);
        }
    }

    public boolean supportFeature(String name) {
        if (name != null && name.startsWith("GPT")) {
            return supportFeatureForGpt(name);
        }
        try {
            synchronized (this.mFeatureMap) {
                if (name != null) {
                    if (this.mFeatureMap.get(name) != null) {
                        return this.mFeatureMap.get(name).booleanValue();
                    }
                }
                return false;
            }
        } catch (Exception e) {
            CastLog.E(TAG, "supportFeature exception", e);
            return false;
        }
    }

    public void setFeature(String name, boolean enable) {
        synchronized (this.mFeatureMap) {
            this.mFeatureMap.put(name, Boolean.valueOf(enable));
            CastLog.D(TAG, "setFeature name=" + name + " enable=" + enable);
            if ("car_anim".equals(name)) {
                VivoCastUtils.enableAnim(enable);
                VivoSystemEventHelper.getInstance().notifyAnimFeature(enable);
            }
        }
    }

    private boolean supportFeatureForGpt(String name) throws NumberFormatException {
        int versionCode = -1;
        try {
            String[] strs = name.split("_");
            versionCode = Integer.parseInt(strs[1]);
        } catch (Exception e) {
            CastLog.W(TAG, "supportFeatureForGpt exception", e);
        }
        if (versionCode >= 0 && versionCode <= this.mGptVersionCode) {
            return true;
        }
        return false;
    }

    private void initFeatureMap() {
        this.mFeatureMap.put("fixed_ime", true);
        this.mFeatureMap.put("car_anim", false);
        this.mFeatureMap.put("fps_limit", true);
        this.mFeatureMap.put("ui_preload", true);
        this.mFeatureMap.put("wifi_conn", true);
        this.mFeatureMap.put("car_mode", true);
        this.mGptVersionCode = 1;
    }

    private boolean isFeatureForOS3_1() throws NumberFormatException {
        boolean isFolder = "foldable".equals(FtDeviceInfo.getDeviceType());
        if (isFolder) {
            return true;
        }
        boolean isTablet = "tablet".equals(FtDeviceInfo.getDeviceType());
        if (isTablet) {
            return true;
        }
        Float featureVer = Float.valueOf(1.0f);
        String featureVerStr = SystemProperties.get("ro.vivo.os.feature_version", "unknown");
        if (featureVerStr != null && !"unknown".equals(featureVerStr)) {
            try {
                featureVer = Float.valueOf(featureVerStr);
            } catch (NumberFormatException e) {
                CastLog.W(TAG, "NumberFormatException " + e);
            }
        }
        if (FtBuild.getRomVersion() > 13.5f || featureVer.floatValue() >= 3.1f) {
            return true;
        }
        return false;
    }
}
