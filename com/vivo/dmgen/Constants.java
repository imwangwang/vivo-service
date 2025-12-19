package com.vivo.dmgen;

import android.os.Build;
import android.os.SystemProperties;
import android.system.Os;
import com.android.server.wm.VivoWmsFoldUiUtil;

/* loaded from: classes.dex */
public class Constants {
    private Constants() {
    }

    public static String getPreferredAbi() {
        return Build.SUPPORTED_ABIS[0];
    }

    public static String getNative64BitAbi() {
        if (Build.SUPPORTED_64_BIT_ABIS.length > 0) {
            return Build.SUPPORTED_64_BIT_ABIS[0];
        }
        return null;
    }

    public static String getNative32BitAbi() {
        if (Build.SUPPORTED_32_BIT_ABIS.length > 0) {
            return Build.SUPPORTED_32_BIT_ABIS[0];
        }
        if (SystemProperties.getBoolean("ro.product.vivo.32_bit_support", false)) {
            return "armeabi-v7a,armeabi".split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)[0];
        }
        boolean hbt_support = SystemProperties.getBoolean("ro.vendor.mtk.hbt_binfmt_misc_support", false);
        if (!hbt_support) {
            return null;
        }
        String value = SystemProperties.get("ro.system.product.cpu.abilist32");
        if (value.isEmpty()) {
            return null;
        }
        return value.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)[0];
    }

    public static String getenv(String name) {
        return Os.getenv(name);
    }

    public static boolean isBootImageProfilingEnabled() {
        boolean profileBootClassPath = SystemProperties.getBoolean("persist.device_config.runtime_native_boot.profilebootclasspath", SystemProperties.getBoolean("dalvik.vm.profilebootclasspath", false));
        return Build.isDebuggable() && profileBootClassPath;
    }
}
