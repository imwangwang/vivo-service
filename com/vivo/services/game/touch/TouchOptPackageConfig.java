package com.vivo.services.game.touch;

import android.text.TextUtils;
import com.vivo.services.game.CommonConfig;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

/* loaded from: classes.dex */
public class TouchOptPackageConfig {
    static final String PKG_PUBGMHD = "com.tencent.tmgp.pubgmhd";
    static final String PKG_SGAME = "com.tencent.tmgp.sgame";
    static final String SETTINGS_NAME_PUBGMHD = "pubgmhd_small_map";
    static final String SETTINGS_NAME_SGAME = "sgame_small_map";
    private static final String TAG = "TouchOptPackageConfig";
    private static final HashSet<String> SUPPORT_TOUCH_OPT_PACKAGES = new HashSet<>();
    private static final HashMap<String, String> PACKAGES_TO_SETTINGS_NAMES = new HashMap<>();

    static {
        Map<String, HashSet<String>> maps = new HashMap<>();
        HashSet<String> packages = new HashSet<>();
        packages.add("com.tencent.tmgp.sgame");
        maps.put("PD2339F", packages);
        maps.put("PD2366", packages);
        HashSet<String> packages2 = new HashSet<>();
        packages2.add("com.tencent.tmgp.pubgmhd");
        maps.put("PD2405", packages2);
        maps.put("PD2408", packages2);
        maps.put("PD2415", packages2);
        maps.put("PD2419", packages2);
        maps.put("PD2425", packages2);
        maps.put("PD2426", packages2);
        HashSet<String> packages3 = maps.get(CommonConfig.MODEL);
        if (packages3 != null) {
            synchronized (SUPPORT_TOUCH_OPT_PACKAGES) {
                SUPPORT_TOUCH_OPT_PACKAGES.addAll(packages3);
            }
        }
        maps.clear();
        synchronized (PACKAGES_TO_SETTINGS_NAMES) {
            PACKAGES_TO_SETTINGS_NAMES.put("com.tencent.tmgp.sgame", "sgame_small_map");
            PACKAGES_TO_SETTINGS_NAMES.put("com.tencent.tmgp.pubgmhd", SETTINGS_NAME_PUBGMHD);
        }
    }

    public static boolean supportTouchOpt() {
        boolean z;
        synchronized (SUPPORT_TOUCH_OPT_PACKAGES) {
            z = SUPPORT_TOUCH_OPT_PACKAGES.size() > 0;
        }
        return z;
    }

    public static boolean supportTouchOptForCurrentModel(String pkgName) {
        boolean zContains;
        if (TextUtils.isEmpty(pkgName)) {
            return false;
        }
        synchronized (SUPPORT_TOUCH_OPT_PACKAGES) {
            zContains = SUPPORT_TOUCH_OPT_PACKAGES.contains(pkgName);
        }
        return zContains;
    }

    public static HashMap<String, String> getPackagesToSettingsNames() {
        HashMap<String, String> packagesToSettingsNames = new HashMap<>();
        synchronized (PACKAGES_TO_SETTINGS_NAMES) {
            packagesToSettingsNames.putAll(PACKAGES_TO_SETTINGS_NAMES);
        }
        return packagesToSettingsNames;
    }

    public static String getSettingsNameForPackage(String pkg) {
        String str;
        synchronized (PACKAGES_TO_SETTINGS_NAMES) {
            str = PACKAGES_TO_SETTINGS_NAMES.get(pkg);
        }
        return str;
    }
}
