package com.android.server.am.firewall;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import com.android.server.display.common.config.LcmContext;
import com.android.server.gamemodeIndicator.AnimationUtils;
import com.vivo.services.vboost.VBoostConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoWidgetAppController {
    public static final String SUPER_POWER_ACTION = "intent.action.super_power_save_send";
    public static final String TAG = "VivoWidgetAppControllx";
    private static final Uri WIDGET_START_APP_URI = Uri.parse("content://com.bbk.launcher2.settings/widgets");
    public static final String WIDGET_START_SWITCH_KEY = "current_origin_widget_associate_switch";
    public static final String WIDGET_STATUS = "BBKLauncher2.WidgetAppStatus";
    public static final int WIDGET_STATUS_ACTIVE = 1;
    public static final int WIDGET_STATUS_DORMANT = 2;
    private Context mContext;
    private Handler mHandler;
    private boolean mWidgetStartSwitch;
    private Runnable mReadWidgetStartAppRunnable = new Runnable() { // from class: com.android.server.am.firewall.VivoWidgetAppController.1
        @Override // java.lang.Runnable
        public void run() {
            VivoWidgetAppController.this.loadWidgetStartAppFromDb();
        }
    };
    private Runnable mReadAccessibilityAppRunnable = new Runnable() { // from class: com.android.server.am.firewall.VivoWidgetAppController.2
        @Override // java.lang.Runnable
        public void run() {
            try {
                VivoWidgetAppController.this.getAccessibilityServicesPkg();
            } catch (Exception e) {
                VivoWidgetAppController.this.log("getAccessibilityServicesPkg e " + e);
            }
        }
    };
    private Runnable mSpsRecommendAppRunnable = new Runnable() { // from class: com.android.server.am.firewall.VivoWidgetAppController.3
        @Override // java.lang.Runnable
        public void run() {
            try {
                VivoWidgetAppController.this.getSpsRecommendApps();
            } catch (Exception e) {
                VivoWidgetAppController.this.log("mSpsRecommendAppRunnable e " + e);
            }
        }
    };
    private HashMap<String, List<String>> mWidgetAppStartMap = new HashMap<>();
    private HashSet<String> mAccessibilitySet = new HashSet<>();
    private HashSet<String> mSpsRecommendAppSet = new HashSet<>();
    private boolean mIsSpsStatus = false;

    public boolean allowWidgetStartMainApp(String widgetApp, String mainApp) {
        if (!this.mWidgetStartSwitch) {
            log("mWidgetStartSwitch is false");
            return false;
        }
        if (this.mWidgetAppStartMap.containsKey(mainApp) && this.mWidgetAppStartMap.get(mainApp).contains(widgetApp)) {
            int value = Settings.System.getInt(this.mContext.getContentResolver(), WIDGET_STATUS + widgetApp, 2);
            log("widget start main app allowed, widgetApp:" + widgetApp + " mainApp:" + mainApp + " Settings.System.getInt " + value);
            if (value == 1) {
                return true;
            }
        }
        return false;
    }

    public boolean isWidgetStartMainApp(String widgetApp, String mainApp) {
        if (this.mWidgetAppStartMap.containsKey(mainApp) && this.mWidgetAppStartMap.get(mainApp).contains(widgetApp)) {
            return true;
        }
        return false;
    }

    public boolean allowMainAppSendToWidget(String widgetApp, String mainApp) {
        if (!this.mWidgetStartSwitch) {
            log("mWidgetStartSwitch is false");
            return false;
        }
        if (!this.mWidgetAppStartMap.containsKey(mainApp) || !this.mWidgetAppStartMap.get(mainApp).contains(widgetApp)) {
            return false;
        }
        log("main app send br to widget allowed, widgetApp:" + widgetApp + " mainApp:" + mainApp);
        return true;
    }

    public boolean isAccessibliktyPkg(String pkg) {
        boolean value = this.mAccessibilitySet.contains(pkg);
        if (value) {
            log("isAccessibliktyPkg " + pkg);
        }
        return value;
    }

    public boolean isSpsForbidStartApp(String pkg) {
        return this.mIsSpsStatus && !this.mSpsRecommendAppSet.contains(pkg);
    }

    public VivoWidgetAppController(Context context, Looper looper) {
        this.mContext = context;
        this.mHandler = new Handler(looper);
    }

    public void start() {
        registerObserver();
        registerBroadcast();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getAccessibilityServicesPkg() {
        ComponentName enabledService;
        String settingValue = Settings.Secure.getString(this.mContext.getContentResolver(), "enabled_accessibility_services");
        log("getAccessibilityServicesPkg value=" + settingValue);
        this.mAccessibilitySet.clear();
        if (settingValue != null) {
            TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
            splitter.setString(settingValue);
            while (splitter.hasNext()) {
                String str = splitter.next();
                if (str != null && str.length() > 0 && (enabledService = ComponentName.unflattenFromString(str)) != null) {
                    this.mAccessibilitySet.add(enabledService.getPackageName());
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getSpsRecommendApps() {
        String settingValue = Settings.Secure.getString(this.mContext.getContentResolver(), "sps_launcher_apps");
        log("getSpsRecommendApps value=" + settingValue);
        this.mSpsRecommendAppSet.clear();
        if (!TextUtils.isEmpty(settingValue)) {
            TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter('#');
            splitter.setString(settingValue);
            while (splitter.hasNext()) {
                String str = splitter.next();
                if (str != null && str.length() > 0) {
                    this.mSpsRecommendAppSet.add(str);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadWidgetStartAppFromDb() {
        this.mWidgetAppStartMap.clear();
        Cursor cursor = null;
        try {
            try {
                ContentResolver contentResolver = this.mContext.getContentResolver();
                cursor = contentResolver.query(WIDGET_START_APP_URI, new String[]{VBoostConstants.BUNDLE_KEY_PKG_NAME, "appPkgName"}, null, null, null);
                if (cursor == null || !cursor.moveToFirst()) {
                    log("cursor " + (cursor != null ? Integer.valueOf(cursor.getCount()) : "null"));
                } else {
                    log("loadWidgetStartAppFromDb count " + cursor.getCount());
                    do {
                        String widgetName = cursor.getString(0);
                        String appName = cursor.getString(1);
                        if (this.mWidgetAppStartMap.containsKey(appName)) {
                            this.mWidgetAppStartMap.get(appName).add(widgetName);
                        } else {
                            ArrayList<String> widgetList = new ArrayList<>();
                            widgetList.add(widgetName);
                            this.mWidgetAppStartMap.put(appName, widgetList);
                        }
                        log("widget start app item, widgetName:" + widgetName + ", appName:" + appName);
                    } while (cursor.moveToNext());
                }
            } catch (Exception e) {
                log("loadWidgetStart e " + e);
            }
        } finally {
            closeCursor(null);
        }
    }

    private void registerObserver() {
        this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.am.firewall.VivoWidgetAppController.4
            @Override // java.lang.Runnable
            public void run() {
                try {
                    VivoWidgetAppController.this.log("start registerObserver");
                    boolean z = true;
                    VivoWidgetAppController.this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(VivoWidgetAppController.WIDGET_START_SWITCH_KEY), true, VivoWidgetAppController.this.new SettingsDBObserver(VivoWidgetAppController.this.mHandler));
                    VivoWidgetAppController.this.mContext.getContentResolver().registerContentObserver(VivoWidgetAppController.WIDGET_START_APP_URI, true, VivoWidgetAppController.this.new WidgetStartDBObserver(VivoWidgetAppController.this.mHandler));
                    VivoWidgetAppController.this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor("enabled_accessibility_services"), true, VivoWidgetAppController.this.new AccessibilityServicesObserver(VivoWidgetAppController.this.mHandler));
                    VivoWidgetAppController.this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor("sps_launcher_apps"), true, VivoWidgetAppController.this.new SpsRecommendAppsObserver(VivoWidgetAppController.this.mHandler));
                    VivoWidgetAppController vivoWidgetAppController = VivoWidgetAppController.this;
                    if (Settings.System.getInt(VivoWidgetAppController.this.mContext.getContentResolver(), VivoWidgetAppController.WIDGET_START_SWITCH_KEY, 0) != 1) {
                        z = false;
                    }
                    vivoWidgetAppController.mWidgetStartSwitch = z;
                } catch (Exception e) {
                    VivoWidgetAppController.this.log("registerObserver exp " + e.toString());
                }
            }
        }, AnimationUtils.DURATION_AUTO_SHALLOW);
        this.mHandler.postDelayed(this.mReadWidgetStartAppRunnable, 3500L);
        this.mHandler.postDelayed(this.mReadAccessibilityAppRunnable, AnimationUtils.DURATION_AUTO_SHALLOW);
        this.mHandler.postDelayed(this.mSpsRecommendAppRunnable, 3500L);
    }

    private void registerBroadcast() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(SUPER_POWER_ACTION);
        this.mContext.registerReceiver(new BroadcastReceiver() { // from class: com.android.server.am.firewall.VivoWidgetAppController.5
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                if (intent != null && VivoWidgetAppController.SUPER_POWER_ACTION.equals(intent.getAction())) {
                    String sps_action = intent.getStringExtra(LcmContext.SPS_KEY_ACTION);
                    VivoWidgetAppController.this.mIsSpsStatus = LcmContext.SPS_ACTION_ENTER.equals(sps_action);
                    VivoWidgetAppController.this.log("sps_action: " + sps_action);
                }
            }
        }, filter, 2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void log(String info) {
        VSlog.d(TAG, info);
    }

    private void closeCursor(Cursor cursor) {
        if (cursor != null) {
            try {
                cursor.close();
            } catch (Exception e) {
            }
        }
    }

    class SettingsDBObserver extends ContentObserver {
        public SettingsDBObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            VivoWidgetAppController.this.mWidgetStartSwitch = Settings.System.getInt(VivoWidgetAppController.this.mContext.getContentResolver(), VivoWidgetAppController.WIDGET_START_SWITCH_KEY, 1) == 1;
            VivoWidgetAppController.this.log("widget start changed to: " + VivoWidgetAppController.this.mWidgetStartSwitch);
        }
    }

    class WidgetStartDBObserver extends ContentObserver {
        public WidgetStartDBObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            VivoWidgetAppController.this.log("WidgetStartDBObserver onChange uri=" + uri);
            VivoWidgetAppController.this.mHandler.removeCallbacks(VivoWidgetAppController.this.mReadWidgetStartAppRunnable);
            VivoWidgetAppController.this.mHandler.postDelayed(VivoWidgetAppController.this.mReadWidgetStartAppRunnable, 1500L);
        }
    }

    class AccessibilityServicesObserver extends ContentObserver {
        public AccessibilityServicesObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            VivoWidgetAppController.this.mHandler.removeCallbacks(VivoWidgetAppController.this.mReadAccessibilityAppRunnable);
            VivoWidgetAppController.this.mHandler.postDelayed(VivoWidgetAppController.this.mReadAccessibilityAppRunnable, 1500L);
        }
    }

    class SpsRecommendAppsObserver extends ContentObserver {
        public SpsRecommendAppsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            VivoWidgetAppController.this.mHandler.removeCallbacks(VivoWidgetAppController.this.mSpsRecommendAppRunnable);
            VivoWidgetAppController.this.mHandler.postDelayed(VivoWidgetAppController.this.mSpsRecommendAppRunnable, 10L);
        }
    }
}
