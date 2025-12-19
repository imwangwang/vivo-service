package com.android.server.biometrics.sensors.fingerprint;

import android.app.ActivityThread;
import android.content.ContentResolver;
import android.content.Context;
import android.content.res.CompatibilityInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.RectF;
import android.hardware.biometrics.ComponentInfoInternal;
import android.hardware.biometrics.SensorLocationInternal;
import android.hardware.display.DisplayManager;
import android.hardware.display.DisplayManagerGlobal;
import android.hardware.display.DisplayManagerInternal;
import android.hardware.fingerprint.FingerprintSensorPropertiesInternal;
import android.os.Binder;
import android.os.FileUtils;
import android.os.Process;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.FtFeature;
import android.util.SparseArray;
import android.view.Display;
import android.view.DisplayInfo;
import com.android.server.LocalServices;
import com.android.server.biometrics.sensors.fingerprint.UdfpsConfig;
import com.vivo.fingerprint.DeviceStateMonitor;
import com.vivo.fingerprint.FingerprintConfig;
import com.vivo.fingerprint.Slog;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/* loaded from: classes.dex */
public final class PropertiesCreator implements FingerprintSensorPropertiesInternal.ICreator {
    private static final File FINGERPRINT_ID_FILE = new File("/sys/fp_id/fp_id");
    private static final String KEY_SETTINGS_FP_MANUFACTURER = "fp_manufacturer";
    private static final String KEY_SETTINGS_FP_MODULE = "fp_module";
    private static final String KEY_SETTINGS_FP_TYPE = "fp_type";
    private static final int MIN_SENSOR_AREA = 300;
    private static final String MODULE_TYPE_COMMON = "common";
    private static final String MODULE_TYPE_OPTICAL = "optical";
    private static final String MODULE_TYPE_SIDEFP = "sidefp";
    private static final String MODULE_TYPE_UDFPS = "udfp";
    private static final String MODULE_TYPE_ULTRASONIC = "ultrasonic";
    private static final String TAG = "PropertiesCreator";
    private static final String WRONG_FP_MANUFACTURER = "xxxx";
    private static final String WRONG_FP_MODULE = "xxxx";
    private static final int WRONG_FP_TYPE = -1;
    private static Info sInfo;
    private static UdfpsConfig sUdfpsConfig;
    private FingerprintSensorPropertiesInternal mCachedSensorProperties;
    private Context mContext;
    private DeviceStateMonitor mDeviceStateMonitor;
    private SparseArray<Sensor> mSensors = new SparseArray<>(1);
    private SparseArray<DisplayCache> mCachedDisplayMetrics = new SparseArray<>();
    private int mCachedFoldState = -1;

    public PropertiesCreator(Context context) {
        this.mContext = context;
        if (sInfo == null || !UdfpsConfig.isModuleValid(sInfo.module)) {
            sInfo = parseConfig();
        }
        if (sInfo != null) {
            if (isAnyUdfpsType(sInfo.type)) {
                if (FingerprintConfig.isFoldableDevice()) {
                    this.mDeviceStateMonitor = DeviceStateMonitor.getInstance(this.mContext);
                }
                if (sUdfpsConfig == null || !sUdfpsConfig.isInitSuccess()) {
                    sUdfpsConfig = UdfpsConfig.get(sInfo.module);
                    if (sUdfpsConfig == null) {
                        Slog.warning(TAG, "udfps config load failed!", new IllegalStateException("invalid fp_config!!!"));
                        return;
                    }
                    return;
                }
                return;
            }
            Slog.info(TAG, "capacitance fingerprint.");
            return;
        }
        Slog.warning(TAG, "config load failed!", new IllegalStateException("missing fp_id!!!"));
    }

    private boolean checkPermission() {
        return Binder.getCallingUid() == 1000 && this.mContext.checkCallingOrSelfPermission("android.permission.MANAGE_FINGERPRINT") == 0;
    }

    private static boolean saveFpIdInfoIfNeeded(ContentResolver cr, Info info) {
        if (info == null || !info.isValid()) {
            Slog.info(TAG, "fpid info not saved.");
            return false;
        }
        Settings.System.putInt(cr, KEY_SETTINGS_FP_TYPE, info.type);
        Settings.System.putString(cr, KEY_SETTINGS_FP_MANUFACTURER, info.manufacturer);
        Settings.System.putString(cr, KEY_SETTINGS_FP_MODULE, info.module);
        Slog.info(TAG, "fpid info saved.");
        return true;
    }

    private static Info loadFpIdInfo(ContentResolver cr) {
        Info info = new Info();
        info.type = Settings.System.getInt(cr, KEY_SETTINGS_FP_TYPE, -1);
        info.manufacturer = Settings.System.getString(cr, KEY_SETTINGS_FP_MANUFACTURER);
        info.module = Settings.System.getString(cr, KEY_SETTINGS_FP_MODULE);
        Slog.info(TAG, (info.isValid() ? "valid" : "invalid") + " fpid info loaded.");
        return info;
    }

    public FingerprintSensorPropertiesInternal create(int sensorId, int strength, int maxEnrollmentsPerUser, List<ComponentInfoInternal> componentInfo, int sensorType, boolean resetLockoutRequiresHardwareAuthToken) {
        FingerprintSensorPropertiesInternal properties;
        updateUdfps();
        Info info = sInfo;
        if (info == null) {
            Slog.warning(TAG, "no config found!!!!!!");
            properties = new FingerprintSensorPropertiesInternal(sensorId, strength, maxEnrollmentsPerUser, componentInfo, sensorType, resetLockoutRequiresHardwareAuthToken);
        } else {
            boolean hasPermission = checkPermission();
            List<SensorLocationInternal> locations = getAllSensorLocation();
            Sensor sensor = getDefaultSensor();
            SensorLocationInternal defaultLocation = (locations == null || locations.size() <= 0) ? SensorLocationInternal.DEFAULT : locations.get(0);
            properties = new FingerprintSensorPropertiesInternal(sensorId, strength, maxEnrollmentsPerUser, componentInfo, convertType(info.type, defaultLocation.sensorWidth, defaultLocation.sensorHeight), false, resetLockoutRequiresHardwareAuthToken, locations, info.module, info.manufacturer, sensor.illuminator, hasPermission ? sensor.illuminatorBitmap : null, sensor.antifake, hasPermission ? sensor.antifakeBitmap : null);
        }
        properties.setCreator(this);
        Slog.info(TAG, "create sensor property{" + properties.toString() + "}");
        this.mCachedSensorProperties = properties;
        return properties;
    }

    private boolean updateUdfps() {
        int[] displayIds;
        int i;
        boolean isExpand;
        int foldState;
        boolean foldStateChanged;
        SparseArray<DisplayCache> metries;
        int i2;
        boolean needUpdate;
        PropertiesCreator propertiesCreator = this;
        int i3 = 0;
        if (sUdfpsConfig == null) {
            Slog.warning(TAG, "udfps no config!!!!!!!!");
            return false;
        }
        int[] displayIds2 = sUdfpsConfig.getDisplayIds();
        if (displayIds2 == null) {
            Slog.warning(TAG, "udfps no config for display!!!!!!!!");
            return false;
        }
        boolean hasPermission = checkPermission();
        boolean isExpand2 = propertiesCreator.mDeviceStateMonitor != null && propertiesCreator.mDeviceStateMonitor.isDeviceExpand();
        int foldState2 = isExpand2 ? 1 : 0;
        boolean foldStateChanged2 = propertiesCreator.mCachedFoldState != foldState2;
        Slog.info(TAG, "updateUdfps, permission granted: " + hasPermission + ", fold state: " + foldState2 + ", fold changed: " + foldStateChanged2);
        SparseArray<DisplayCache> metries2 = propertiesCreator.mapDisplayMetrix(propertiesCreator.mContext);
        if (metries2 == null || metries2.size() <= 0) {
            Slog.warning(TAG, "no metries");
            return false;
        }
        boolean needUpdate2 = false;
        boolean isOptical = sInfo != null && sInfo.isOptical();
        int length = displayIds2.length;
        while (i3 < length) {
            int displayId = displayIds2[i3];
            DisplayCache dc = metries2.get(displayId);
            if (dc == null || dc.metrics == null) {
                displayIds = displayIds2;
                i = i3;
                isExpand = isExpand2;
                foldState = foldState2;
                foldStateChanged = foldStateChanged2;
                metries = metries2;
                i2 = length;
                Slog.debug(TAG, "no metrix found for display " + displayId);
                i3 = i + 1;
                propertiesCreator = this;
                displayIds2 = displayIds;
                isExpand2 = isExpand;
                metries2 = metries;
                length = i2;
                foldState2 = foldState;
                foldStateChanged2 = foldStateChanged;
            } else {
                DisplayCache cachedDc = propertiesCreator.mCachedDisplayMetrics.get(displayId);
                if (cachedDc == null || !cachedDc.displayResolutionEquals(dc)) {
                    displayIds = displayIds2;
                    if (cachedDc != null) {
                        cachedDc.setTo(dc);
                    } else {
                        propertiesCreator.mCachedDisplayMetrics.put(displayId, dc);
                    }
                    Sensor sensor = propertiesCreator.mSensors.get(displayId);
                    if (sensor == null) {
                        needUpdate = true;
                        sensor = new Sensor();
                        propertiesCreator.mSensors.put(displayId, sensor);
                    } else {
                        needUpdate = true;
                    }
                    DisplayMetrics dm = dc.metrics;
                    UdfpsConfig.ConfigInfo config = sUdfpsConfig.getConfig(displayId);
                    int cx = config.getCenterX(dm);
                    int cy = config.getCenterY(dm);
                    isExpand = isExpand2;
                    int w = config.getWidth(dm);
                    metries = metries2;
                    int h = config.getHeight(dm);
                    i2 = length;
                    foldState = foldState2;
                    foldStateChanged = foldStateChanged2;
                    sensor.rectLagecy.set(cx - (w / 2), cy - (h / 2), cx + (w / 2), cy + (h / 2));
                    float cxr = config.getCenterXRatio(dm);
                    float cyr = config.getCenterYRatio(dm);
                    float wr = config.getWidthRatio(dm);
                    float hr = config.getHeightRatio(dm);
                    i = i3;
                    sensor.rect.set(cxr - (wr / 2.0f), cyr - (hr / 2.0f), cxr + (wr / 2.0f), cyr + (hr / 2.0f));
                    Slog.debug(TAG, "do update, displayId: " + displayId + ", dm: " + dc + ", lagecyRect: " + sensor.rectLagecy + ", rect: " + sensor.rect);
                    if (isOptical) {
                        sensor.illuminator = config.getIlluminator();
                        if (hasPermission && displayId == 0) {
                            sensor.illuminatorBitmap = IconPolicy.getIlluminatorBitmap(sensor.illuminator, w, h, sInfo.module);
                        }
                        sensor.antifake = config.getAntiFake();
                        if (hasPermission && displayId == 0) {
                            sensor.antifakeBitmap = IconPolicy.getAntiFakeBitmap(sensor.illuminator, sensor.antifake, w, h);
                        }
                    } else {
                        sensor.illuminator = -1;
                        sensor.antifake = -1;
                    }
                    needUpdate2 = needUpdate;
                } else if (propertiesCreator.mDeviceStateMonitor != null && foldStateChanged2) {
                    Slog.debug(TAG, "only fold state changed, just marked update");
                    needUpdate2 = true;
                    displayIds = displayIds2;
                    i = i3;
                    isExpand = isExpand2;
                    foldState = foldState2;
                    foldStateChanged = foldStateChanged2;
                    metries = metries2;
                    i2 = length;
                } else {
                    displayIds = displayIds2;
                    Slog.debug(TAG, "display " + displayId + " isn't changed, no need to update");
                    i = i3;
                    isExpand = isExpand2;
                    foldState = foldState2;
                    foldStateChanged = foldStateChanged2;
                    metries = metries2;
                    i2 = length;
                }
                i3 = i + 1;
                propertiesCreator = this;
                displayIds2 = displayIds;
                isExpand2 = isExpand;
                metries2 = metries;
                length = i2;
                foldState2 = foldState;
                foldStateChanged2 = foldStateChanged;
            }
        }
        int foldState3 = foldState2;
        boolean foldStateChanged3 = foldStateChanged2;
        if (needUpdate2 && hasPermission && foldStateChanged3) {
            this.mCachedFoldState = foldState3;
        }
        return needUpdate2;
    }

    public FingerprintSensorPropertiesInternal create(FingerprintSensorPropertiesInternal other) {
        boolean needUpdate = Binder.getCallingPid() == Process.myPid() ? updateUdfps() : false;
        if (!needUpdate && this.mCachedSensorProperties != null) {
            return this.mCachedSensorProperties;
        }
        boolean hasPermission = checkPermission();
        Sensor sensor = getDefaultSensor();
        FingerprintSensorPropertiesInternal properties = new FingerprintSensorPropertiesInternal(other.sensorId, other.sensorStrength, other.maxEnrollmentsPerUser, other.componentInfo, other.sensorType, false, other.resetLockoutRequiresHardwareAuthToken, getAllSensorLocation(), other.moduleName, other.manufacturerName, other.illuminator, (sensor == null || !hasPermission) ? null : sensor.illuminatorBitmap, other.antifake, (sensor == null || !hasPermission) ? null : sensor.antifakeBitmap);
        Slog.info(TAG, "create sensor property inter{" + properties.toString() + "}");
        this.mCachedSensorProperties = properties;
        return properties;
    }

    private Sensor getDefaultSensor() {
        Sensor sensor = this.mSensors.get(0);
        return sensor == null ? Sensor.DEFAULT : sensor;
    }

    private List<SensorLocationInternal> getAllSensorLocation() {
        PropertiesCreator propertiesCreator = this;
        ArrayList<SensorLocationInternal> locations = new ArrayList<>();
        int currentDisplayId = (propertiesCreator.mDeviceStateMonitor == null || propertiesCreator.mDeviceStateMonitor.isDeviceExpand()) ? 0 : 2;
        Sensor sensor = propertiesCreator.mSensors.get(currentDisplayId);
        if (sensor != null) {
            locations.add(new SensorLocationInternal("", sensor.rectLagecy.centerX(), sensor.rectLagecy.centerY(), sensor.rectLagecy.width(), sensor.rectLagecy.height(), sensor.rect.centerX(), sensor.rect.centerY(), sensor.rect.width(), sensor.rect.height()));
        } else {
            Slog.warning(TAG, "no location for sensor in display " + currentDisplayId);
        }
        int size = propertiesCreator.mSensors.size();
        int i = 0;
        while (i < size) {
            Sensor sensor2 = propertiesCreator.mSensors.valueAt(i);
            locations.add(new SensorLocationInternal(Integer.toString(propertiesCreator.mSensors.keyAt(i)), sensor2.rectLagecy.centerX(), sensor2.rectLagecy.centerY(), sensor2.rectLagecy.width(), sensor2.rectLagecy.height(), sensor2.rect.centerX(), sensor2.rect.centerY(), sensor2.rect.width(), sensor2.rect.height()));
            i++;
            propertiesCreator = this;
        }
        return locations;
    }

    private SparseArray<DisplayCache> mapDisplayMetrix(Context context) {
        DisplayInfo di;
        DisplayManagerGlobal dmg = DisplayManagerGlobal.getInstance();
        int i = 1;
        int[] ids = dmg.getDisplayIds(true);
        DisplayManagerInternal dmi = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
        DisplayCache smallerSize = null;
        DisplayCache biggerSize = null;
        boolean multiDisplay = this.mDeviceStateMonitor != null;
        int length = ids.length;
        int i2 = 0;
        while (i2 < length) {
            int id = ids[i2];
            if (dmi != null) {
                di = new DisplayInfo();
                dmi.getNonOverrideDisplayInfo(id, di);
            } else {
                di = dmg.getDisplayInfo(id);
            }
            if (di == null || di.type != i) {
                Slog.info(TAG, "invalid display to update upfps properties, id = " + id);
                i2++;
                i = 1;
            } else {
                DisplayMetrics dm = getDisplayMetricsFromDi(context, di);
                int size = dm.widthPixels * dm.heightPixels;
                if (size > 0) {
                    if (biggerSize == null || size > biggerSize.getDisplayResolution()) {
                        biggerSize = DisplayCache.make(dm, di.rotation);
                    }
                    if (multiDisplay && (smallerSize == null || size < smallerSize.getDisplayResolution())) {
                        smallerSize = DisplayCache.make(dm, di.rotation);
                    }
                }
                i2++;
                i = 1;
            }
        }
        SparseArray<DisplayCache> sa = new SparseArray<>();
        if (multiDisplay) {
            if (smallerSize != null && biggerSize != null && !smallerSize.displayResolutionEquals(biggerSize)) {
                sa.put(0, biggerSize);
                sa.put(2, smallerSize);
            } else {
                Slog.debug(TAG, "!!!!!!!!!!! bug found: " + Arrays.toString(ids));
            }
        } else if (biggerSize != null) {
            sa.put(0, biggerSize);
        }
        Slog.debug(TAG, "mapped: " + sa.toString());
        return sa;
    }

    public static DisplayMetrics getDisplayMetricsFromDi(Context context, DisplayInfo di) {
        DisplayMetrics dm = new DisplayMetrics();
        if (isSupportApScaling()) {
            Display display = getDisplay(context, di.displayId);
            if (display != null) {
                display.getRealMetrics(dm);
                adjustDm(display, dm);
            }
        } else {
            di.getLogicalMetrics(dm, CompatibilityInfo.DEFAULT_COMPATIBILITY_INFO, (Configuration) null);
        }
        if (dm.widthPixels <= 0 || dm.heightPixels <= 0) {
            Slog.warning(TAG, "invalid display metrics, retry!");
        }
        return dm;
    }

    private static DisplayMetrics getDisplayMetrics(Context context, int displayId) {
        DisplayMetrics dm = new DisplayMetrics();
        Display display = getDisplay(context, displayId);
        if (display != null) {
            display.getRealMetrics(dm);
            if (isSupportApScaling()) {
                adjustDm(display, dm);
            }
        }
        return dm;
    }

    private static void adjustDm(Display display, DisplayMetrics dm) {
        Display.Mode maxPhysicalMode = getMaxPhysicalMode(display);
        int maxPhysicalWidth = maxPhysicalMode.getPhysicalWidth();
        int maxPhysicalHeight = maxPhysicalMode.getPhysicalHeight();
        if (dm.widthPixels < dm.heightPixels) {
            dm.xdpi = (dm.xdpi * dm.widthPixels) / Math.min(maxPhysicalWidth, maxPhysicalHeight);
            dm.ydpi = (dm.ydpi * dm.heightPixels) / Math.max(maxPhysicalWidth, maxPhysicalHeight);
        } else {
            dm.xdpi = (dm.xdpi * dm.widthPixels) / Math.max(maxPhysicalWidth, maxPhysicalHeight);
            dm.ydpi = (dm.ydpi * dm.heightPixels) / Math.min(maxPhysicalWidth, maxPhysicalHeight);
        }
    }

    private static Display getDisplay(Context context, int displayId) {
        DisplayManager dma = (DisplayManager) context.getSystemService(DisplayManager.class);
        Display display = dma.getDisplay(displayId);
        if (display == null) {
            DisplayManagerGlobal dmg = DisplayManagerGlobal.getInstance();
            display = dmg.getRealDisplay(displayId);
            if (display == null) {
                Slog.warning(TAG, "no display for id = " + displayId);
                return null;
            }
        }
        return display;
    }

    public static boolean isDisplayResolutionChanged(DisplayMetrics a, DisplayMetrics b) {
        if (a != null && a == b) {
            return false;
        }
        if (a == null && b == null) {
            return false;
        }
        return a == null || b == null || a.widthPixels * a.heightPixels != b.widthPixels * b.heightPixels;
    }

    private static boolean isSupportApScaling() {
        String isSupportApScaling = FtFeature.getFeatureAttribute("vivo.software.default.resolution", "ap_scaling_support", "false");
        return TextUtils.equals(isSupportApScaling, "true");
    }

    private static Display.Mode getMaxPhysicalMode(Display display) {
        Display.Mode[] modes = display.getSupportedModes();
        Display.Mode maxMod = null;
        int areaSize = 0;
        for (Display.Mode mode : modes) {
            int width = mode.getPhysicalWidth();
            int height = mode.getPhysicalHeight();
            int tempAreaSize = width * height;
            if (tempAreaSize > areaSize) {
                areaSize = tempAreaSize;
                maxMod = mode;
            }
        }
        return maxMod;
    }

    private static int convertType(int sensorType, int sensorWidth, int sensorHeight) {
        if (sensorType == 2 && sensorWidth > 300 && sensorHeight > 300) {
            return 6;
        }
        return sensorType;
    }

    public static boolean isAnyUdfpsType(int sensorType) {
        switch (sensorType) {
            case 2:
            case 3:
            case 6:
                return true;
            case 4:
            case 5:
            default:
                return false;
        }
    }

    public static int getSensorTypeEarly(Context context) {
        Info info;
        UdfpsConfig udfpsConfig;
        int sensorType = 0;
        if (sInfo == null) {
            info = parseConfig();
            sInfo = info;
        } else {
            info = sInfo;
        }
        if (info != null) {
            sensorType = info.type;
            if (info.type == 2) {
                if (sUdfpsConfig == null) {
                    udfpsConfig = UdfpsConfig.get(info.module);
                    sUdfpsConfig = udfpsConfig;
                } else {
                    udfpsConfig = sUdfpsConfig;
                }
                if (udfpsConfig != null) {
                    UdfpsConfig.ConfigInfo config = udfpsConfig.getConfig();
                    DisplayMetrics dm = getDisplayMetrics(context, 0);
                    int width = config.getWidth(dm);
                    int height = config.getHeight(dm);
                    sensorType = convertType(sensorType, width, height);
                }
            }
        }
        Slog.info(TAG, "Early SensorType = " + sensorType);
        return sensorType;
    }

    public static FingerprintSensorPropertiesInternal getFpSensorPropertiesDefault(Context context) {
        Info info;
        DisplayMetrics dm;
        UdfpsConfig udfpsConfig;
        int sensorType = 0;
        if (sInfo == null) {
            info = parseConfig();
            sInfo = info;
        } else {
            info = sInfo;
        }
        List<ComponentInfoInternal> componentInfo = new ArrayList<>();
        DisplayMetrics dm2 = getDisplayMetrics(context, 0);
        if (info == null) {
            dm = dm2;
        } else {
            if (sUdfpsConfig == null) {
                udfpsConfig = UdfpsConfig.get(info.module);
                sUdfpsConfig = udfpsConfig;
            } else {
                udfpsConfig = sUdfpsConfig;
            }
            UdfpsConfig udfpsConfig2 = udfpsConfig;
            sensorType = info.type;
            if (udfpsConfig2 == null) {
                dm = dm2;
            } else {
                UdfpsConfig.ConfigInfo config = udfpsConfig2.getConfig();
                int width = config.getWidth(dm2);
                int height = config.getHeight(dm2);
                int centorX = config.getCenterX(dm2);
                int centorY = config.getCenterY(dm2);
                return new FingerprintSensorPropertiesInternal(0, 1, 1, componentInfo, convertType(sensorType, width, height), false, false, List.of(new SensorLocationInternal("", centorX, centorY, width, height)), info.module, info.manufacturer, -1, (Bitmap) null, -1, (Bitmap) null);
            }
        }
        Slog.warning(TAG, "fingerprint config parsing failed!");
        return new FingerprintSensorPropertiesInternal(0, 1, 1, componentInfo, sensorType, false, false, List.of(new SensorLocationInternal("", dm.widthPixels / 2, 1636, 190, 190)));
    }

    private static Info parseConfig() {
        String fingerprintId = null;
        try {
            fingerprintId = FileUtils.readTextFile(FINGERPRINT_ID_FILE, 64, null).trim();
        } catch (IOException e) {
            Slog.warning(TAG, "failed to read fingerprint id", e);
        }
        Info info = new Info();
        if (!TextUtils.isEmpty(fingerprintId)) {
            String[] secs = fingerprintId.split("_");
            if (secs.length >= 4) {
                info.setType(secs[1]);
                info.manufacturer = secs[2];
                info.module = secs[3];
            } else if (secs.length >= 3) {
                info.setType(secs[0]);
                info.manufacturer = secs[1];
                info.module = secs[2];
            } else if (secs.length >= 2) {
                info.setType(MODULE_TYPE_COMMON);
                info.manufacturer = secs[0];
                info.module = secs[1];
            }
        }
        ContentResolver contentResolver = ActivityThread.currentApplication().getContentResolver();
        Info cachedInfo = loadFpIdInfo(contentResolver);
        if (TextUtils.isEmpty(fingerprintId)) {
            if (cachedInfo.isValid()) {
                return cachedInfo;
            }
            return null;
        }
        if (info.isValid() && !info.equals(cachedInfo)) {
            saveFpIdInfoIfNeeded(contentResolver, info);
        } else if (!info.isValid() && cachedInfo.isValid()) {
            Slog.info(TAG, "use cached fpid info!!!!!!");
            return cachedInfo;
        }
        return info;
    }

    private static class Info {
        String manufacturer;
        String module;
        int type;

        private Info() {
        }

        boolean isValid() {
            return (TextUtils.isEmpty(this.module) || TextUtils.equals(this.module, "xxxx") || TextUtils.isEmpty(this.manufacturer) || TextUtils.equals(this.manufacturer, "xxxx")) ? false : true;
        }

        public boolean equals(Object object) {
            return object != null && (object instanceof Info) && this.type == ((Info) object).type && TextUtils.equals(this.module, ((Info) object).module) && TextUtils.equals(this.manufacturer, ((Info) object).manufacturer);
        }

        boolean isOptical() {
            return this.type == 3;
        }

        void setType(String types) {
            if (TextUtils.equals(types, PropertiesCreator.MODULE_TYPE_COMMON)) {
                this.type = 1;
                return;
            }
            if (TextUtils.equals(types, PropertiesCreator.MODULE_TYPE_SIDEFP)) {
                this.type = 4;
                return;
            }
            if (TextUtils.equals(types, PropertiesCreator.MODULE_TYPE_ULTRASONIC)) {
                this.type = 2;
            } else if (TextUtils.equals(types, PropertiesCreator.MODULE_TYPE_OPTICAL) || TextUtils.equals(types, PropertiesCreator.MODULE_TYPE_UDFPS)) {
                this.type = 3;
            } else {
                this.type = 0;
            }
        }
    }

    private static class Sensor {
        public static final Sensor DEFAULT = new Sensor();
        int antifake;
        Bitmap antifakeBitmap;
        int illuminator;
        Bitmap illuminatorBitmap;
        RectF rect;
        Rect rectLagecy;

        private Sensor() {
            this.rectLagecy = new Rect();
            this.rect = new RectF();
            this.illuminator = 0;
            this.illuminatorBitmap = null;
            this.antifake = 0;
            this.antifakeBitmap = null;
        }
    }

    private static class DisplayCache {
        DisplayMetrics metrics;
        int rotation;

        public static DisplayCache make(DisplayMetrics dm, int r) {
            return new DisplayCache(dm, r);
        }

        private DisplayCache(DisplayMetrics dm, int r) {
            this.rotation = -1;
            this.metrics = dm;
            this.rotation = r;
        }

        boolean displayResolutionEquals(DisplayCache other) {
            return (other == null || PropertiesCreator.isDisplayResolutionChanged(this.metrics, other.metrics)) ? false : true;
        }

        int getDisplayResolution() {
            return this.metrics.widthPixels * this.metrics.heightPixels;
        }

        void setTo(DisplayCache other) {
            this.rotation = other.rotation;
            if (other.metrics != null) {
                if (this.metrics == null) {
                    this.metrics = other.metrics;
                    return;
                } else {
                    this.metrics.setTo(other.metrics);
                    return;
                }
            }
            this.metrics = null;
        }

        public boolean equals(Object o) {
            return (o instanceof DisplayCache) && equals((DisplayCache) o);
        }

        public boolean equals(DisplayCache other) {
            return other != null && other.rotation == this.rotation && other.metrics != null && other.metrics.equals(this.metrics);
        }

        public String toString() {
            return this.metrics.toString() + ", rotation: " + this.rotation;
        }
    }
}
