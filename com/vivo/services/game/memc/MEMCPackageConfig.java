package com.vivo.services.game.memc;

import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;
import com.vivo.services.game.CommonConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class MEMCPackageConfig {
    private static final String PKG_GI_BILIBILI = "com.miHoYo.ys.bilibili";
    private static final String PKG_GI_OFFICIAL = "com.miHoYo.Yuanshen";
    private static final String PKG_GI_OVERSEAS = "com.miHoYo.GenshinImpact";
    private static final String PKG_GI_TESTSERVER = "com.miHoYo.yuanshencb";
    private static final String TAG = "MEMCPackageConfig";
    private static final HashSet<String> SUPPORT_MEMC_GLES_PACKAGES = new HashSet<>();
    private static final HashSet<String> SUPPORT_MEMC_VULKAN_PACKAGES = new HashSet<>();
    private static final HashSet<String> SUPPORT_MEMC_TIPS_PACKAGES = new HashSet<>();
    private static final HashMap<String, MEMCPackageFpsConfig> MEMC_PACKAGE_FPS_CONFIGS = new HashMap<>();

    static {
        MEMCPackageFpsConfig config;
        Map<String, HashSet<String>> maps = new HashMap<>();
        HashSet<String> packages = new HashSet<>();
        packages.add(PKG_GI_BILIBILI);
        packages.add(PKG_GI_OFFICIAL);
        packages.add(PKG_GI_TESTSERVER);
        maps.put("PD2408", packages);
        maps.put("PD2425", packages);
        maps.put("PD2426", packages);
        maps.put("DPD2429", packages);
        HashSet<String> packages2 = maps.get(CommonConfig.MODEL);
        if (packages2 != null) {
            synchronized (SUPPORT_MEMC_GLES_PACKAGES) {
                SUPPORT_MEMC_GLES_PACKAGES.addAll(packages2);
            }
        }
        maps.clear();
        Map<String, HashSet<String>> maps2 = new HashMap<>();
        HashSet<String> packages3 = maps2.get(CommonConfig.MODEL);
        if (packages3 != null) {
            synchronized (SUPPORT_MEMC_VULKAN_PACKAGES) {
                SUPPORT_MEMC_VULKAN_PACKAGES.addAll(packages3);
            }
        }
        maps2.clear();
        synchronized (SUPPORT_MEMC_TIPS_PACKAGES) {
            SUPPORT_MEMC_TIPS_PACKAGES.add(PKG_GI_BILIBILI);
            SUPPORT_MEMC_TIPS_PACKAGES.add(PKG_GI_OFFICIAL);
            SUPPORT_MEMC_TIPS_PACKAGES.add(PKG_GI_TESTSERVER);
            SUPPORT_MEMC_TIPS_PACKAGES.add(PKG_GI_OVERSEAS);
        }
        HashSet<String> packages4 = new HashSet<>();
        synchronized (SUPPORT_MEMC_GLES_PACKAGES) {
            packages4.addAll(SUPPORT_MEMC_GLES_PACKAGES);
        }
        synchronized (SUPPORT_MEMC_VULKAN_PACKAGES) {
            packages4.addAll(SUPPORT_MEMC_VULKAN_PACKAGES);
        }
        Iterator<String> it = packages4.iterator();
        while (it.hasNext()) {
            String pkg = it.next();
            if (!TextUtils.isEmpty(pkg) && (config = createMEMCPackageFpsConfig(pkg)) != null) {
                synchronized (MEMC_PACKAGE_FPS_CONFIGS) {
                    MEMC_PACKAGE_FPS_CONFIGS.put(pkg, config);
                }
            }
        }
    }

    private static MEMCPackageFpsConfig createMEMCPackageFpsConfig(String pkgName) {
        if (TextUtils.isEmpty(pkgName)) {
            return null;
        }
        MEMCPackageFpsConfig config = new MEMCPackageFpsConfig(pkgName);
        if (isGenshinImpact(pkgName)) {
            initFpsConfigForGI(config);
        }
        return config;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:20:0x0039  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static boolean isGenshinImpact(java.lang.String r3) {
        /*
            boolean r0 = android.text.TextUtils.isEmpty(r3)
            r1 = 0
            if (r0 == 0) goto L8
            return r1
        L8:
            int r0 = r3.hashCode()
            r2 = 1
            switch(r0) {
                case -2002924620: goto L2f;
                case 1071943503: goto L25;
                case 1530968744: goto L1b;
                case 1647060942: goto L11;
                default: goto L10;
            }
        L10:
            goto L39
        L11:
            java.lang.String r0 = "com.miHoYo.yuanshencb"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L10
            r0 = 3
            goto L3a
        L1b:
            java.lang.String r0 = "com.miHoYo.GenshinImpact"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L10
            r0 = 2
            goto L3a
        L25:
            java.lang.String r0 = "com.miHoYo.Yuanshen"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L10
            r0 = r1
            goto L3a
        L2f:
            java.lang.String r0 = "com.miHoYo.ys.bilibili"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L10
            r0 = r2
            goto L3a
        L39:
            r0 = -1
        L3a:
            switch(r0) {
                case 0: goto L3e;
                case 1: goto L3e;
                case 2: goto L3e;
                case 3: goto L3e;
                default: goto L3d;
            }
        L3d:
            return r1
        L3e:
            return r2
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.game.memc.MEMCPackageConfig.isGenshinImpact(java.lang.String):boolean");
    }

    private static void initFpsConfigForGI(MEMCPackageFpsConfig config) {
        boolean use144fps = "PD2408".equals(CommonConfig.MODEL) || "PD2426".equals(CommonConfig.MODEL);
        int fps = use144fps ? 144 : 120;
        config.addFpsConfig(24, 1, 48, 144);
        config.addFpsConfig(30, 1, 60, 120);
        config.addFpsConfig(45, 1, 90, 90);
        config.addFpsConfig(60, 1, fps, fps);
        config.addFpsConfig(72, 1, fps, fps);
        config.addFpsConfig(90, 1, fps, fps);
        config.addFpsConfig(120, 1, fps, fps);
        config.addFpsConfig(60, 2, 60, 120);
        config.addFpsConfig(72, 2, 72, 144);
        config.addFpsConfig(90, 2, 90, 90);
        config.addFpsConfig(120, 2, 120, 120);
        config.addFpsConfig(45, 3, 60, 120);
        config.addFpsConfig(60, 3, 60, 120, 0);
        config.addFpsConfig(72, 3, 60, 120);
        config.addFpsConfig(90, 3, 60, 120);
        config.addFpsConfig(120, 3, 60, 120);
        config.addFpsConfig(45, 13, 90, 90, 1);
        config.addFpsConfig(60, 13, 90, 90, 1);
        config.addFpsConfig(72, 13, 90, 90, 1);
        config.addFpsConfig(90, 13, 90, 90, 1);
        config.addFpsConfig(120, 13, 90, 90, 1);
        config.addFpsConfig(60, 23, -1, -1, 1);
        if (use144fps) {
            config.addTempFpsConfig(48000, 47750, 48, 144, 47700, 47250, 60, 120, 47200, 46750, 72, 144, 46700, 45200, 90, 90, 45000, 42500, 120, 120);
        } else {
            config.addTempFpsConfig(48000, 47750, 48, 144, 47700, 47250, 60, 120, 47200, 46750, 72, 144, 46700, 44700, 90, 90);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String createKey(int i, int i2, boolean z) {
        return String.format(Locale.US, "%d_%d_%d", Integer.valueOf(i), Integer.valueOf(i2), Integer.valueOf(z ? 1 : 0));
    }

    public static void systemReady(Context context) {
        HashSet<String> packages = new HashSet<>();
        synchronized (SUPPORT_MEMC_GLES_PACKAGES) {
            packages.addAll(SUPPORT_MEMC_GLES_PACKAGES);
            writeWhitelistAppsToSettings(context, MEMCController.KEY_GPU_MEMC_GLES_WHITELIST_APPS, SUPPORT_MEMC_GLES_PACKAGES);
        }
        synchronized (SUPPORT_MEMC_VULKAN_PACKAGES) {
            packages.addAll(SUPPORT_MEMC_VULKAN_PACKAGES);
            writeWhitelistAppsToSettings(context, MEMCController.KEY_GPU_MEMC_VULKAN_WHITELIST_APPS, SUPPORT_MEMC_VULKAN_PACKAGES);
        }
        writeWhitelistAppsToSettings(context, MEMCController.KEY_GPU_MEMC_WHITELIST_APPS, packages);
        synchronized (SUPPORT_MEMC_TIPS_PACKAGES) {
            packages.retainAll(SUPPORT_MEMC_TIPS_PACKAGES);
        }
        writeWhitelistAppsToSettings(context, MEMCController.KEY_GPU_MEMC_TIPS_WHITELIST_APPS, packages);
    }

    public static void writeWhitelistAppsToSettings(Context context, String name, Set<String> packages) {
        try {
            Settings.Global.putString(context.getContentResolver(), name, packages.size() > 0 ? String.join(";", packages) : null);
        } catch (Exception ex) {
            VSlog.e(TAG, "writeWhitelistAppsToSettings", ex);
        }
    }

    public static boolean supportMEMCGles() {
        boolean z;
        synchronized (SUPPORT_MEMC_GLES_PACKAGES) {
            z = SUPPORT_MEMC_GLES_PACKAGES.size() > 0;
        }
        return z;
    }

    public static boolean supportMEMCGlesForCurrentModel(String pkgName) {
        boolean zContains;
        if (TextUtils.isEmpty(pkgName)) {
            return false;
        }
        synchronized (SUPPORT_MEMC_GLES_PACKAGES) {
            zContains = SUPPORT_MEMC_GLES_PACKAGES.contains(pkgName);
        }
        return zContains;
    }

    public static boolean supportMEMCVulkan() {
        boolean z;
        synchronized (SUPPORT_MEMC_VULKAN_PACKAGES) {
            z = SUPPORT_MEMC_VULKAN_PACKAGES.size() > 0;
        }
        return z;
    }

    public static boolean supportMEMCVulkanForCurrentModel(String pkgName) {
        boolean zContains;
        if (TextUtils.isEmpty(pkgName)) {
            return false;
        }
        synchronized (SUPPORT_MEMC_VULKAN_PACKAGES) {
            zContains = SUPPORT_MEMC_VULKAN_PACKAGES.contains(pkgName);
        }
        return zContains;
    }

    public static MEMCFps getMEMCFpsForPackage(String pkgName, int appFps, int policy, double temperature, boolean useMonsterPlusMode) {
        synchronized (MEMC_PACKAGE_FPS_CONFIGS) {
            MEMCPackageFpsConfig config = MEMC_PACKAGE_FPS_CONFIGS.get(pkgName);
            if (config == null) {
                return null;
            }
            int[] fps = (int[]) config.mConfigs.get(createKey(appFps, policy, useMonsterPlusMode));
            if (fps != null && fps.length >= 2) {
                int frameRate = fps[0];
                int refreshRate = fps[1];
                MEMCTempFpsConfig tempFpsConfig = getMEMCTempFpsConfigLocked(config, temperature);
                if (tempFpsConfig != null && tempFpsConfig.mFrameRate > 0 && tempFpsConfig.mFrameRate < frameRate) {
                    return new MEMCFps(tempFpsConfig.mFrameRate, tempFpsConfig.mRefreshRate);
                }
                return new MEMCFps(frameRate, refreshRate);
            }
            return null;
        }
    }

    private static MEMCTempFpsConfig getMEMCTempFpsConfigLocked(MEMCPackageFpsConfig config, double temperature) {
        for (int index = 0; index < config.mTempConfigs.size(); index++) {
            MEMCTempFpsConfig tempFpsConfig = (MEMCTempFpsConfig) config.mTempConfigs.get(index);
            if (tempFpsConfig != null && temperature >= tempFpsConfig.mTemperature) {
                if (tempFpsConfig.mFrameRate > 0) {
                    config.mLastIndex = index;
                    config.mLastTempFpsConfig = tempFpsConfig;
                    return tempFpsConfig;
                }
                if (config.mLastIndex >= 0 && Math.abs(config.mLastIndex - index) == 1) {
                    return config.mLastTempFpsConfig;
                }
            }
        }
        config.mLastIndex = -1;
        config.mLastTempFpsConfig = null;
        return null;
    }

    public static int getEnabledValue(int type, int valueFromGameWatch, String pkgName) {
        return type == 1 ? valueFromGameWatch > 0 ? 17 : 0 : valueFromGameWatch > 0 ? 1 : 0;
    }

    public static final class MEMCFps {
        public final int mFrameRate;
        public final int mRefreshRate;

        public MEMCFps(int frameRate, int refreshRate) {
            this.mFrameRate = frameRate;
            this.mRefreshRate = refreshRate;
        }
    }

    private static final class MEMCPackageFpsConfig {
        private final HashMap<String, int[]> mConfigs;
        private int mLastIndex;
        private MEMCTempFpsConfig mLastTempFpsConfig;
        private final String mPkgName;
        private final ArrayList<MEMCTempFpsConfig> mTempConfigs;

        private MEMCPackageFpsConfig(String pkgName) {
            this.mConfigs = new HashMap<>();
            this.mTempConfigs = new ArrayList<>();
            this.mLastIndex = -1;
            this.mLastTempFpsConfig = null;
            this.mPkgName = pkgName != null ? pkgName : "";
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void addFpsConfig(int... values) {
            if (values != null && values.length >= 4) {
                boolean z = false;
                int appFps = values[0];
                int policy = values[1];
                int frameRate = values[2];
                int refreshRate = values[3];
                if (values.length == 4) {
                    this.mConfigs.put(MEMCPackageConfig.createKey(appFps, policy, true), new int[]{frameRate, refreshRate});
                    this.mConfigs.put(MEMCPackageConfig.createKey(appFps, policy, false), new int[]{frameRate, refreshRate});
                } else {
                    HashMap<String, int[]> map = this.mConfigs;
                    if (values[4] > 0) {
                        z = true;
                    }
                    map.put(MEMCPackageConfig.createKey(appFps, policy, z), new int[]{frameRate, refreshRate});
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void addTempFpsConfig(int... values) {
            if (values != null && values.length > 0 && values.length % 4 == 0) {
                for (int index = 0; index < values.length / 4; index++) {
                    double limitTemp = values[index * 4] / 1000.0d;
                    double restoreTemp = values[(index * 4) + 1] / 1000.0d;
                    int frameRate = values[(index * 4) + 2];
                    int refreshRate = values[(index * 4) + 3];
                    this.mTempConfigs.add(new MEMCTempFpsConfig(limitTemp, frameRate, refreshRate));
                    this.mTempConfigs.add(new MEMCTempFpsConfig(restoreTemp, -1, -1));
                }
            }
        }
    }

    private static final class MEMCTempFpsConfig {
        private final int mFrameRate;
        private final int mRefreshRate;
        private final double mTemperature;

        private MEMCTempFpsConfig(double temperature, int frameRate, int refreshRate) {
            this.mTemperature = temperature;
            this.mFrameRate = frameRate;
            this.mRefreshRate = refreshRate;
        }
    }
}
