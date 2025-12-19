package com.vivo.services.game.vaa;

import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;
import com.vivo.services.game.CommonConfig;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VAAPackageConfig {
    private static final String PKG_PUBGMHD = "com.tencent.tmgp.pubgmhd";
    private static final String TAG = "VAAPackageConfig";
    private static final HashSet<String> SUPPORT_VAA_GLES_PACKAGES = new HashSet<>();
    private static final HashSet<String> SUPPORT_VAA_VULKAN_PACKAGES = new HashSet<>();
    private static final HashSet<String> SUPPORT_VAA_TIPS_PACKAGES = new HashSet<>();

    static {
        Map<String, HashSet<String>> maps = new HashMap<>();
        HashSet<String> packages = new HashSet<>();
        packages.add("com.tencent.tmgp.pubgmhd");
        maps.put("PD2408", packages);
        maps.put("PD2425", packages);
        maps.put("PD2426", packages);
        HashSet<String> packages2 = maps.get(CommonConfig.MODEL);
        if (packages2 != null) {
            synchronized (SUPPORT_VAA_GLES_PACKAGES) {
                SUPPORT_VAA_GLES_PACKAGES.addAll(packages2);
            }
        }
        maps.clear();
        Map<String, HashSet<String>> maps2 = new HashMap<>();
        HashSet<String> packages3 = maps2.get(CommonConfig.MODEL);
        if (packages3 != null) {
            synchronized (SUPPORT_VAA_VULKAN_PACKAGES) {
                SUPPORT_VAA_VULKAN_PACKAGES.addAll(packages3);
            }
        }
        maps2.clear();
        synchronized (SUPPORT_VAA_TIPS_PACKAGES) {
            SUPPORT_VAA_TIPS_PACKAGES.add("com.tencent.tmgp.pubgmhd");
        }
    }

    public static void systemReady(Context context) {
        HashSet<String> packages = new HashSet<>();
        synchronized (SUPPORT_VAA_GLES_PACKAGES) {
            packages.addAll(SUPPORT_VAA_GLES_PACKAGES);
            writeWhitelistAppsToSettings(context, VAAController.KEY_VAA_GLES_WHITELIST_APPS, SUPPORT_VAA_GLES_PACKAGES);
        }
        synchronized (SUPPORT_VAA_VULKAN_PACKAGES) {
            packages.addAll(SUPPORT_VAA_VULKAN_PACKAGES);
            writeWhitelistAppsToSettings(context, VAAController.KEY_VAA_VULKAN_WHITELIST_APPS, SUPPORT_VAA_VULKAN_PACKAGES);
        }
        writeWhitelistAppsToSettings(context, VAAController.KEY_VAA_WHITELIST_APPS, packages);
        synchronized (SUPPORT_VAA_TIPS_PACKAGES) {
            packages.retainAll(SUPPORT_VAA_TIPS_PACKAGES);
        }
        writeWhitelistAppsToSettings(context, VAAController.KEY_VAA_TIPS_WHITELIST_APPS, packages);
    }

    public static void writeWhitelistAppsToSettings(Context context, String name, Set<String> packages) {
        try {
            Settings.Global.putString(context.getContentResolver(), name, packages.size() > 0 ? String.join(";", packages) : null);
        } catch (Exception ex) {
            VSlog.e(TAG, "writeWhitelistAppsToSettings", ex);
        }
    }

    public static boolean supportVAAGles() {
        boolean z;
        synchronized (SUPPORT_VAA_GLES_PACKAGES) {
            z = SUPPORT_VAA_GLES_PACKAGES.size() > 0;
        }
        return z;
    }

    public static boolean supportVAAGlesForCurrentModel(String pkgName) {
        boolean zContains;
        if (TextUtils.isEmpty(pkgName)) {
            return false;
        }
        synchronized (SUPPORT_VAA_GLES_PACKAGES) {
            zContains = SUPPORT_VAA_GLES_PACKAGES.contains(pkgName);
        }
        return zContains;
    }

    public static boolean supportVAAVulkan() {
        boolean z;
        synchronized (SUPPORT_VAA_VULKAN_PACKAGES) {
            z = SUPPORT_VAA_VULKAN_PACKAGES.size() > 0;
        }
        return z;
    }

    public static boolean supportVAAVulkanForCurrentModel(String pkgName) {
        boolean zContains;
        if (TextUtils.isEmpty(pkgName)) {
            return false;
        }
        synchronized (SUPPORT_VAA_VULKAN_PACKAGES) {
            zContains = SUPPORT_VAA_VULKAN_PACKAGES.contains(pkgName);
        }
        return zContains;
    }

    public static int getEnabledValue(int type, int valueFromGameWatch, String pkgName, int VSRRunning) {
        if (type != 1) {
            return valueFromGameWatch > 0 ? 1 : 0;
        }
        if (valueFromGameWatch > 0) {
            return VSRRunning > 0 ? 2 : 3;
        }
        return 0;
    }
}
