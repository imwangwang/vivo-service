package com.vivo.services.net;

import android.app.ActivityManagerNative;
import android.app.IVivoProcessObserver;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.UserHandle;
import android.provider.Settings;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoXspaceNotifier extends Handler {
    private static final String ACTION_ENABLE_XSPACE_NETWORK = "com.android.server.net.action_enable_xspace_network";
    private static final String ACTION_ENTER_XSPACE_VERIFY_PAGE = "com.android.server.net.action_enter_xspace_verify_page";
    private static final String ACTION_NO_MORE_NOTI = "com.android.server.net.action_no_more_noti";
    static final boolean DBG = true;
    private static final int MSG_X_SAPCE_APPS_TO_FOREGROUND = 1003;
    private static final int MSG_X_SPACE_ENABLE_NETWORK = 1005;
    private static final int MSG_X_SPACE_ENTER_XSPACE = 1006;
    private static final int MSG_X_SPACE_MOBILE_STATUS_CHANGE = 1001;
    private static final int MSG_X_SPACE_NO_MORE_NOTI = 1004;
    private static final int MSG_X_SPACE_PACKAGE_CHANGE = 1008;
    private static final int MSG_X_SPACE_PROCESS_NETWORK_SWITCH_CHANGE = 1007;
    private static final int MSG_X_SPACE_WIFI_STATUS_CHANGE = 1002;
    private static final String NO_MORE_NOTI_FOR_MOBILE = "mobile";
    private static final String NO_MORE_NOTI_FOR_WIFI = "wifi";
    private static final String SETTINGS_GLOBAL_VHIDDEN_APPS_MOBILE_ACCESS = "vhidden_apps_mobile_access";
    private static final String SETTINGS_GLOBAL_VHIDDEN_APPS_WLAN_ACCESS = "vhidden_apps_wlan_access";
    private static final String SOURCE_CODE_TO_ENTER_XSPACE = "7";
    static final String TAG = "VivoXspaceNotifier";
    private static final int XSPACE_NETWORK_SWITH_DELAY = 1000;
    private ConnectivityManager cm;
    private NotificationChannel mChannel;
    private Context mContext;
    private BroadcastReceiver mPackageReceiver;
    private IVivoProcessObserver mProcessObserver;
    private Resources mResources;
    private SettingsObserver mSettingsObserver;
    private SharedPreferences mSp;
    private File mSpFile;
    private boolean mXspaceMobileEnabled;
    private String mXspaceName;
    private BroadcastReceiver mXspaceReceiver;
    private boolean mXspaceWifiEnabled;

    private enum NetworkSwitch {
        MOBILE_ENABLE,
        MOBILE_DISABLE,
        WIFI_ENABLE,
        WIFI_DISABLE,
        NONE
    }

    private enum Operate {
        ADD,
        REMOVE,
        UPDATE_LIST
    }

    private class SettingsObserver extends ContentObserver {
        private final Map<Uri, Integer> mUriEventMap;

        public SettingsObserver() {
            super(null);
            this.mUriEventMap = new HashMap();
        }

        public void observe(Uri uri, int what) {
            this.mUriEventMap.put(uri, Integer.valueOf(what));
            ContentResolver resolver = VivoXspaceNotifier.this.mContext.getContentResolver();
            resolver.registerContentObserver(uri, false, this);
        }

        public void unobserve() {
            ContentResolver resolver = VivoXspaceNotifier.this.mContext.getContentResolver();
            resolver.unregisterContentObserver(this);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VSlog.e(VivoXspaceNotifier.TAG, "Should never be reached.");
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            Integer what = this.mUriEventMap.get(uri);
            if (what != null) {
                VSlog.d(VivoXspaceNotifier.TAG, "selfChange:" + selfChange + ",Uri =" + uri);
                Message message = VivoXspaceNotifier.this.obtainMessage(what.intValue());
                VivoXspaceNotifier.this.sendMessage(message);
                return;
            }
            VSlog.e(VivoXspaceNotifier.TAG, "No matching event to send for URI=" + uri);
        }
    }

    private void registerProcessObserver() {
        try {
            VSlog.d(TAG, "registerProcessObserver");
            ActivityManagerNative.getDefault().registerVivoProcessObserver(this.mProcessObserver, 1);
        } catch (Exception e) {
            VSlog.d(TAG, "error registerProcessObserver " + e);
        }
    }

    private void unregisterProcessObserver() {
        try {
            VSlog.d(TAG, "unregisterProcessObserver");
            ActivityManagerNative.getDefault().unregisterVivoProcessObserver(this.mProcessObserver);
        } catch (Exception e) {
            VSlog.d(TAG, "error unregisterProcessObserver " + e);
        }
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) throws PackageManager.NameNotFoundException {
        NetworkSwitch networkSwitch = NetworkSwitch.NONE;
        switch (msg.what) {
            case 1001:
                boolean newXspaceMobileEnabled = Settings.Global.getInt(this.mContext.getContentResolver(), SETTINGS_GLOBAL_VHIDDEN_APPS_MOBILE_ACCESS, 1) == 1;
                if (newXspaceMobileEnabled == this.mXspaceMobileEnabled) {
                    VSlog.d(TAG, "mXspaceMobileEnabled no change, return");
                    break;
                } else {
                    if (!this.mXspaceMobileEnabled && newXspaceMobileEnabled) {
                        networkSwitch = NetworkSwitch.MOBILE_ENABLE;
                    } else if (this.mXspaceMobileEnabled && !newXspaceMobileEnabled) {
                        networkSwitch = NetworkSwitch.MOBILE_DISABLE;
                    }
                    this.mXspaceMobileEnabled = newXspaceMobileEnabled;
                    processNetworkSwitchChange(networkSwitch);
                    break;
                }
            case 1002:
                boolean newXspaceWifiEnabled = Settings.Global.getInt(this.mContext.getContentResolver(), SETTINGS_GLOBAL_VHIDDEN_APPS_WLAN_ACCESS, 1) == 1;
                if (newXspaceWifiEnabled == this.mXspaceWifiEnabled) {
                    VSlog.d(TAG, "mXspaceWifiEnabled no change, return");
                    break;
                } else {
                    if (!this.mXspaceWifiEnabled && newXspaceWifiEnabled) {
                        networkSwitch = NetworkSwitch.WIFI_ENABLE;
                    } else if (this.mXspaceWifiEnabled && !newXspaceWifiEnabled) {
                        networkSwitch = NetworkSwitch.WIFI_DISABLE;
                    }
                    this.mXspaceWifiEnabled = newXspaceWifiEnabled;
                    processNetworkSwitchChange(networkSwitch);
                    break;
                }
            case 1003:
                int networktype = msg.arg1;
                String forgroundAppName = (String) msg.obj;
                VSlog.d(TAG, "forgroundAppName=" + forgroundAppName + ";uid=" + networktype);
                int networktype2 = getCurrentDefaultNetworkType();
                if (networktype2 != -1) {
                    if (networktype2 == 0 && !this.mXspaceMobileEnabled && !isNoMoreNoti(0)) {
                        if (!inXpace(forgroundAppName, networktype)) {
                            VSlog.d(TAG, "normal uid, return;");
                            break;
                        } else {
                            showOrCancelXspaceNotify(true, networktype2, networktype);
                            break;
                        }
                    } else if (networktype2 == 1 && !this.mXspaceWifiEnabled && !isNoMoreNoti(1)) {
                        if (!inXpace(forgroundAppName, networktype)) {
                            VSlog.d(TAG, "normal uid, return;");
                            break;
                        } else {
                            showOrCancelXspaceNotify(true, networktype2, networktype);
                            break;
                        }
                    }
                } else {
                    VSlog.d(TAG, "network not active, return;");
                    break;
                }
                break;
            case 1004:
                int networktype3 = msg.arg1;
                showOrCancelXspaceNotify(false, networktype3, 0);
                int i = msg.arg2;
                updateSp(networktype3, true);
                break;
            case 1005:
                int networktype4 = msg.arg1;
                showOrCancelXspaceNotify(false, networktype4, 0);
                if (networktype4 == 0) {
                    Settings.Global.putInt(this.mContext.getContentResolver(), SETTINGS_GLOBAL_VHIDDEN_APPS_MOBILE_ACCESS, 1);
                    notifyXspace(networktype4, true);
                    break;
                } else if (networktype4 == 1) {
                    Settings.Global.putInt(this.mContext.getContentResolver(), SETTINGS_GLOBAL_VHIDDEN_APPS_WLAN_ACCESS, 1);
                    notifyXspace(networktype4, true);
                    break;
                } else {
                    VSlog.e(TAG, "mXspaceReceiver: unexpected network type! return. ");
                    break;
                }
            case 1006:
                enterXspace();
                break;
            case 1007:
                NetworkSwitch finalNetworkSwitch = (NetworkSwitch) msg.obj;
                VSlog.d(TAG, "receive MSG_X_SPACE_PROCESS_NETWORK_SWITCH_CHANGE: " + finalNetworkSwitch);
                if (finalNetworkSwitch == NetworkSwitch.MOBILE_ENABLE) {
                    if (this.mXspaceWifiEnabled) {
                        unregisterProcessObserver();
                    }
                    showOrCancelXspaceNotify(false, 0, 0);
                    break;
                } else if (finalNetworkSwitch == NetworkSwitch.MOBILE_DISABLE) {
                    updateSp(0, false);
                    registerProcessObserver();
                    break;
                } else if (finalNetworkSwitch == NetworkSwitch.WIFI_ENABLE) {
                    if (this.mXspaceMobileEnabled) {
                        unregisterProcessObserver();
                    }
                    showOrCancelXspaceNotify(false, 1, 0);
                    break;
                } else if (finalNetworkSwitch == NetworkSwitch.WIFI_DISABLE) {
                    updateSp(1, false);
                    registerProcessObserver();
                    break;
                }
                break;
            case 1008:
                break;
            default:
                VSlog.d(TAG, "XspaceHandler handleMessage: unexpected msg" + msg.what);
                break;
        }
    }

    private boolean inXpace(String forgroundAppName, int uid) {
        int userId = UserHandle.getUserId(uid);
        int hidden = this.mContext.getPackageManager().getVHiddenApplicaiton(forgroundAppName, userId);
        if (hidden != 1 || 666 == userId) {
            return true;
        }
        return false;
    }

    private void showOrCancelXspaceNotify(boolean show, int networktype, int uid) throws PackageManager.NameNotFoundException {
        String title;
        String summary;
        if (this.mChannel == null) {
            this.mChannel = new NotificationChannel("xspace_network_noti", "xspace", 4);
            ((NotificationManager) this.mContext.getSystemService(NotificationManager.class)).createNotificationChannel(this.mChannel);
        }
        if (this.mXspaceName == null) {
            getXspaceName();
        }
        if (show) {
            VSlog.d(TAG, "show noti for uid:" + uid + "; networktype:" + networktype);
            Notification.Builder builder = new Notification.Builder(this.mContext, "xspace_network_noti");
            builder.setSmallIcon(50465620);
            if (networktype == 1) {
                title = this.mContext.getString(51250534);
                summary = this.mContext.getString(51250533);
            } else {
                title = this.mContext.getString(51250530);
                summary = this.mContext.getString(51250529);
            }
            Intent noMoreNotiIntent = new Intent();
            noMoreNotiIntent.setAction(ACTION_NO_MORE_NOTI);
            Intent openNetworkIntent = new Intent();
            openNetworkIntent.setAction(ACTION_ENABLE_XSPACE_NETWORK);
            noMoreNotiIntent.putExtra("network_type", networktype);
            noMoreNotiIntent.putExtra("uid", uid);
            openNetworkIntent.putExtra("network_type", networktype);
            PendingIntent noMoreNotiPendingIntent = PendingIntent.getBroadcast(this.mContext, 0, noMoreNotiIntent, 201326592);
            PendingIntent openNetworkPendingIntent = PendingIntent.getBroadcast(this.mContext, 0, openNetworkIntent, 201326592);
            Intent bodyIntent = new Intent();
            bodyIntent.setAction(ACTION_ENTER_XSPACE_VERIFY_PAGE);
            bodyIntent.putExtra("network_type", networktype);
            PendingIntent bodyPendingIntent = PendingIntent.getBroadcast(this.mContext, 0, bodyIntent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
            builder.setContentTitle(title).setContentText(summary).addAction(0, this.mContext.getString(51250532), noMoreNotiPendingIntent).addAction(0, this.mContext.getString(51250531), openNetworkPendingIntent).setContentIntent(bodyPendingIntent).setColor(this.mResources.getColor(50856050)).setAutoCancel(true);
            Notification noti = builder.build();
            ((NotificationManager) this.mContext.getSystemService(NotificationManager.class)).notifyAsUser(TAG, networktype, noti, UserHandle.ALL);
            return;
        }
        VSlog.d(TAG, "cancel noti for networktype:" + networktype);
        ((NotificationManager) this.mContext.getSystemService(NotificationManager.class)).cancelAsUser(TAG, networktype, UserHandle.ALL);
    }

    private int getCurrentDefaultNetworkType() {
        if (this.cm == null) {
            this.cm = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        }
        NetworkInfo currentNetworkInfo = this.cm.getActiveNetworkInfo();
        if (currentNetworkInfo == null) {
            return -1;
        }
        VSlog.d(TAG, "currentDefaultnetwork:" + currentNetworkInfo);
        if (currentNetworkInfo.getType() == 0) {
            return 0;
        }
        return currentNetworkInfo.getType() == 1 ? 1 : -1;
    }

    public VivoXspaceNotifier(Looper looper, Context context) {
        super(looper);
        this.mSettingsObserver = null;
        this.mXspaceMobileEnabled = false;
        this.mXspaceWifiEnabled = false;
        this.mSpFile = new File(Environment.getDataSystemDirectory(), "vivo_xspace_no_more_noti_uids.xml");
        this.mXspaceReceiver = new BroadcastReceiver() { // from class: com.vivo.services.net.VivoXspaceNotifier.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                String action = intent.getAction();
                int networktype = intent.getIntExtra("network_type", -1);
                VSlog.d(VivoXspaceNotifier.TAG, "receive " + intent.toString() + ";networktype:" + networktype);
                if (action.equalsIgnoreCase(VivoXspaceNotifier.ACTION_NO_MORE_NOTI)) {
                    int uid = intent.getIntExtra("uid", 0);
                    VivoXspaceNotifier.this.obtainMessage(1004, networktype, uid).sendToTarget();
                } else if (action.equalsIgnoreCase(VivoXspaceNotifier.ACTION_ENABLE_XSPACE_NETWORK)) {
                    Message message = VivoXspaceNotifier.this.obtainMessage(1005);
                    message.arg1 = networktype;
                    message.sendToTarget();
                } else if (action.equalsIgnoreCase(VivoXspaceNotifier.ACTION_ENTER_XSPACE_VERIFY_PAGE)) {
                    VivoXspaceNotifier.this.obtainMessage(1006).sendToTarget();
                }
            }
        };
        this.mPackageReceiver = new BroadcastReceiver() { // from class: com.vivo.services.net.VivoXspaceNotifier.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                String action = intent.getAction();
                Bundle bundle = intent.getExtras();
                VSlog.d(VivoXspaceNotifier.TAG, "receive:" + intent.toString());
                if (action == "android.intent.action.PACKAGE_ADDED" && bundle.getBoolean("vhAction")) {
                    Message message = VivoXspaceNotifier.this.obtainMessage(1008);
                    message.sendToTarget();
                }
            }
        };
        this.mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.vivo.services.net.VivoXspaceNotifier.3
            public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
                VSlog.d(VivoXspaceNotifier.TAG, "onForegroundActivitiesChanged pid=" + pid + ",uid=" + uid + ",foregroundActivities=" + foregroundActivities + ",packageName=" + packageName + ",processName=" + processName + ",cpn=" + cpn);
                if (foregroundActivities) {
                    Message message = VivoXspaceNotifier.this.obtainMessage(1003);
                    message.arg1 = uid;
                    message.obj = packageName;
                    message.sendToTarget();
                }
            }

            public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
                VSlog.d(VivoXspaceNotifier.TAG, "onForegroundServicesChanged pid=" + pid + ",uid=" + uid + ",serviceTypes=" + serviceTypes + ",packageName=" + packageName + ",processName=" + processName);
            }

            public void onProcessDied(int pid, int uid, String packageName, String processName) {
                VSlog.d(VivoXspaceNotifier.TAG, "onProcessDied pid=" + pid + ",uid=" + uid + ",packageName=" + packageName + ",processName=" + processName);
            }

            public void onProcessCreated(int pid, int uid, String packageName, String processName) {
                VSlog.d(VivoXspaceNotifier.TAG, "onProcessCreated pid=" + pid + ",uid=" + uid + ",packageName=" + packageName + ",processName=" + processName);
            }
        };
        this.mContext = context;
        this.mResources = this.mContext.getResources();
        this.mXspaceMobileEnabled = Settings.Global.getInt(this.mContext.getContentResolver(), SETTINGS_GLOBAL_VHIDDEN_APPS_MOBILE_ACCESS, 1) == 1;
        this.mXspaceWifiEnabled = Settings.Global.getInt(this.mContext.getContentResolver(), SETTINGS_GLOBAL_VHIDDEN_APPS_WLAN_ACCESS, 1) == 1;
        this.mSettingsObserver = new SettingsObserver();
        this.mSettingsObserver.observe(Settings.Global.getUriFor(SETTINGS_GLOBAL_VHIDDEN_APPS_MOBILE_ACCESS), 1001);
        this.mSettingsObserver.observe(Settings.Global.getUriFor(SETTINGS_GLOBAL_VHIDDEN_APPS_WLAN_ACCESS), 1002);
        if (!this.mXspaceWifiEnabled || !this.mXspaceMobileEnabled) {
            registerProcessObserver();
        }
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(ACTION_NO_MORE_NOTI);
        intentFilter.addAction(ACTION_ENABLE_XSPACE_NETWORK);
        intentFilter.addAction(ACTION_ENTER_XSPACE_VERIFY_PAGE);
        this.mContext.registerReceiver(this.mXspaceReceiver, intentFilter, 4);
    }

    private void processNetworkSwitchChange(NetworkSwitch networkSwitch) {
        if (hasMessages(1007)) {
            removeMessages(1007);
        }
        Message message = obtainMessage(1007, networkSwitch);
        sendMessageDelayed(message, 1000L);
    }

    private void updateSp(int network_type, boolean nomorenoti) {
        String key;
        String otherKey;
        if (this.mSp == null) {
            try {
                this.mSp = this.mContext.getSharedPreferences(this.mSpFile, 0);
            } catch (Exception e) {
                VSlog.e(TAG, "getSharedPreferences error: " + e.getMessage());
                return;
            }
        }
        SharedPreferences.Editor editor = this.mSp.edit();
        if (network_type == 0) {
            key = NO_MORE_NOTI_FOR_MOBILE;
            otherKey = NO_MORE_NOTI_FOR_WIFI;
        } else if (network_type == 1) {
            key = NO_MORE_NOTI_FOR_WIFI;
            otherKey = NO_MORE_NOTI_FOR_MOBILE;
        } else {
            VSlog.e(TAG, "updateSp: unexpected network! return!");
            return;
        }
        editor.putBoolean(key, nomorenoti);
        editor.apply();
        if (nomorenoti && this.mSp.getBoolean(otherKey, false)) {
            unregisterProcessObserver();
        }
    }

    private boolean isNoMoreNoti(int network_type) {
        String key;
        if (this.mSp == null) {
            try {
                this.mSp = this.mContext.getSharedPreferences(this.mSpFile, 0);
            } catch (Exception e) {
                VSlog.e(TAG, "getSharedPreferences error: " + e.getMessage());
                return true;
            }
        }
        if (network_type == 0) {
            key = NO_MORE_NOTI_FOR_MOBILE;
        } else if (network_type == 1) {
            key = NO_MORE_NOTI_FOR_WIFI;
        } else {
            VSlog.e(TAG, "isNoMoreNoti: unexpected network! return!");
            return true;
        }
        boolean ret = this.mSp.getBoolean(key, false);
        VSlog.d(TAG, "isNoMoreNoti? " + key + (ret ? " true" : " false"));
        return ret;
    }

    private void enterXspace() {
        Intent intent = new Intent();
        intent.addFlags(268435456);
        intent.setAction("com.vivo.xspace.action.VERIFY_PAGE");
        intent.setPackage("com.vivo.xspace");
        intent.putExtra("from_source", SOURCE_CODE_TO_ENTER_XSPACE);
        intent.putExtra("func_switch_check", true);
        VSlog.d(TAG, "start xspace activity");
        try {
            this.mContext.startActivity(intent);
        } catch (Exception e) {
            VSlog.e(TAG, "enter XSPACE error! " + e.getMessage());
        }
    }

    private void notifyXspace(int networktype, boolean on) {
        Intent broadcast = new Intent("com.vivo.xspace.action.PERMISSION_CHECK_NETWORK");
        String switch_on = "unknown";
        if (networktype == 0) {
            switch_on = "data_switch_on";
        } else if (networktype == 1) {
            switch_on = "wifi_switch_on";
        } else {
            VSlog.e(TAG, "notifyXspace: unexpected network type, return.");
        }
        broadcast.putExtra(switch_on, on);
        broadcast.setPackage("com.vivo.xspace");
        this.mContext.sendBroadcastAsUser(broadcast, UserHandle.ALL, "com.vivo.xspace.permission.PERMISSION_CHECK");
    }

    private void getXspaceName() throws PackageManager.NameNotFoundException {
        try {
            PackageManager pm = this.mContext.getPackageManager();
            PackageInfo info = pm.getPackageInfo("com.vivo.xspace", 1);
            this.mXspaceName = info.applicationInfo.loadLabel(pm).toString();
        } catch (Exception e) {
            VSlog.d(TAG, "can not get Xspace Name: " + e.getMessage());
            this.mXspaceName = "原子隐私系统";
        }
    }
}
