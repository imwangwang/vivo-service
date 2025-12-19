package com.android.server.pm;

import android.content.ContentResolver;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.ArrayMap;
import com.android.internal.util.ArrayUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class VivoAreaPreinstallHelper {
    private static final String KEY_DEFAULT = "default";
    private static final String KEY_DISABLE = "disable";
    private static final String KEY_ENABLE = "enable";
    private static final String KEY_SPLIT = "-";
    private static final String PRODUCT_CUST = "persist.sys.vivo.product.cust";
    private static final String TAG = "VAPH";
    private static final String VALUE_SPLIT = ",";
    private PackageManagerService mPms;
    private ArrayMap<String, String[]> mEnableMap = new ArrayMap<>();
    private ArrayMap<String, String[]> mDisableMap = new ArrayMap<>();
    private ArrayMap<String, Boolean> mDefaultState = new ArrayMap<>();

    VivoAreaPreinstallHelper(PackageManagerService pms, Handler handler) {
        this.mPms = pms;
        initConfig(handler);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:26:0x0068  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void initConfig(android.os.Handler r13) {
        /*
            Method dump skipped, instructions count: 300
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.pm.VivoAreaPreinstallHelper.initConfig(android.os.Handler):void");
    }

    private void initObserver(Handler handler) {
        ContentObserver observer = new ContentObserver(handler) { // from class: com.android.server.pm.VivoAreaPreinstallHelper.1
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                String countryCode = SystemProperties.get(VivoAreaPreinstallHelper.PRODUCT_CUST, "N").toUpperCase();
                VivoAreaPreinstallHelper.this.setAppsEnableSettings(countryCode, SystemProperties.getInt("persist.sys.currentuser", 0));
                if (PackageManagerService.DEBUG_FOR_ALL) {
                    VSlog.d(VivoAreaPreinstallHelper.TAG, "current_area changed:" + countryCode);
                }
            }
        };
        ContentResolver resolver = this.mPms.mContext.getContentResolver();
        resolver.registerContentObserver(Settings.Secure.getUriFor("user_setup_complete"), false, observer, -1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setAppsEnableSettings(String countryCode, int userId) {
        for (String pkgName : this.mDefaultState.keySet()) {
            String[] enableCountries = this.mEnableMap.get(pkgName);
            if (ArrayUtils.contains(enableCountries, countryCode)) {
                setApplicationEnableSettings(pkgName, 1, userId);
            } else {
                String[] disableCountries = this.mDisableMap.get(pkgName);
                if (ArrayUtils.contains(disableCountries, countryCode)) {
                    setApplicationEnableSettings(pkgName, 2, userId);
                } else {
                    Boolean defaultState = this.mDefaultState.get(pkgName);
                    if (defaultState != null && defaultState.booleanValue()) {
                        setApplicationEnableSettings(pkgName, 1, userId);
                    } else {
                        setApplicationEnableSettings(pkgName, 2, userId);
                    }
                }
            }
        }
    }

    private void setApplicationEnableSettings(String pkgName, int newState, int userId) {
        try {
            this.mPms.mIPackageManager.setApplicationEnabledSetting(pkgName, newState, 0, userId, "android-VAPH");
        } catch (Exception e) {
            VSlog.e(TAG, "setenable app failed:" + e.getMessage());
        }
    }
}
