package com.android.server.pm;

import android.R;
import android.content.Context;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.pm.pkg.PackageUserStateImpl;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.util.ArrayList;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
final class VivoCoreAppsGuard {
    private static final String DEVICE_LOCK_CONTROLLER = "com.android.devicelockcontroller";
    private static final String TAG = "CoreAppsG";
    private static final boolean mIsOverseas = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private static final List<String> CORE_APPS = new ArrayList();

    VivoCoreAppsGuard() {
    }

    static {
        CORE_APPS.add(VivoPermissionUtils.OS_PKG);
        CORE_APPS.add("com.android.systemui");
        CORE_APPS.add("com.vivo.daemonService");
        CORE_APPS.add("com.android.providers.settings");
        CORE_APPS.add("com.android.location.fused");
        CORE_APPS.add(DEVICE_LOCK_CONTROLLER);
        CORE_APPS.add("com.android.wifi.resources");
        if (mIsOverseas) {
            CORE_APPS.add("com.google.android.permissioncontroller");
            CORE_APPS.add("com.google.android.packageinstaller");
            CORE_APPS.add("com.google.android.sdksandbox");
            CORE_APPS.add("com.google.android.wifi.resources");
            CORE_APPS.add("com.google.android.connectivity.resources");
            return;
        }
        CORE_APPS.add("com.android.packageinstaller");
        CORE_APPS.add("com.android.permissioncontroller");
        CORE_APPS.add("com.android.sdksandbox");
        CORE_APPS.add("com.android.connectivity.resources");
    }

    private static void addConfigPackage(Context context) {
        CORE_APPS.add(context.getString(R.string.date_picker_decrement_day_button));
        CORE_APPS.add(context.getString(R.string.config_mms_user_agent));
    }

    static void checkAndRestoreCoreApps(Context context, Settings pkgSettings) {
        VSlog.d(TAG, "checkAndRestoreCoreApps!");
        addConfigPackage(context);
        for (String pkg : CORE_APPS) {
            PackageSetting setting = pkgSettings.getPackageLPr(pkg);
            if (setting != null) {
                PackageUserStateImpl ps = setting.getOrCreateUserState(0);
                if (!ps.isInstalled()) {
                    ps.setInstalled(true);
                    VSlog.d(TAG, "restore install for " + pkg);
                }
                if (ps.isHidden()) {
                    ps.setHidden(false);
                    VSlog.d(TAG, "unhidden " + pkg);
                }
                if (ps.getvHidden() != 1) {
                    ps.setvHidden(1);
                    VSlog.d(TAG, "normal pkg :" + pkg);
                }
                if (!DEVICE_LOCK_CONTROLLER.equals(pkg) && ps.getEnabledState() > 1) {
                    ps.setEnabledState(0);
                    VSlog.d(TAG, "default state pkg " + pkg);
                }
            } else {
                VSlog.e(TAG, "lost core app:" + pkg);
            }
        }
    }
}
