package com.android.server.am.firewall;

import android.app.ActivityManager;
import android.app.AppGlobals;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.ComponentInfo;
import android.content.pm.IPackageManager;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.telecom.DefaultDialerManager;
import android.text.TextUtils;
import com.android.internal.telecom.ITelecomService;
import com.android.internal.telephony.VivoTelephonyApiParams;
import com.android.server.LocalServices;
import com.android.server.UnifiedConfigThread;
import com.android.server.am.firewall.VivoBgDataManager;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.gamemodeIndicator.AnimationUtils;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.notification.NotificationBadBehaviorManager;
import com.android.server.notification.NotificationManagerInternal;
import com.android.server.wm.VivoDragDropReport;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.scene.SceneConstants;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.appmng.namelist.WidgetList;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoBackgroundActivityController {
    static final String ACTION_APP_QUICK_START = "com.vivo.statusbar.QUICK_START_APP";
    static final String ACTION_PM_UPDATE_WHITELIST = "com.vivo.permissionmanger.BG_ACTIVITY_LOAD_DB";
    static final String ACTION_UCS_UPDATE_BLACK_COMPONENT = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_BackgroundActivityBlack";
    static final String ACTION_UCS_UPDATE_WHITE_COMPONENT = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_BackgroundActivityWhite";
    private static final String BG_ACTIVITY_FEATURE_ENABLE = "enable_bg_activity_feature";
    private static final String BG_ACTIVITY_FEATURE_VERSION = "bg_activity_feature_version";
    private static final String BLACK_COMP_NAME_ACCOUNT = "android/android.accounts.ChooseTypeAndAccountActivity";
    private static final String KEYWORD_ACTIVITY_EVENT_TIMEOUT = "activity_event_timeout";
    private static final String KEYWORD_ACTIVITY_FINISH_PERIOD = "activity_finish_grace_period";
    private static final String KEYWORD_BG_ACTIVITY_SWITCH = "bg_activity_switch";
    private static final String KEYWORD_BG_DATA_SWITCH = "bg_data_switch";
    private static final String KEYWORD_DISABLE_BG_ACTIVITY = "disable_bg_activity_v2";
    private static final String KEYWORD_ENABLE_BG_ACTIVITY = "enable_bg_activity";
    private static final String KEYWORD_EVENT_TIMEOUT = "event_timeout";
    private static final String KEYWORD_FLOAT_WINDOW_SWITCH = "float_window_switch";
    private static final String KEYWORD_NOTIFY_START_SWITCH = "notify_start_switch";
    private static final String KEYWORD_SYSTEM_START_SWITCH = "system_start_switch";
    private static final String REASON_ALLOWED_IN_PERMISSIONLIST = "allowedInlist";
    private static final String REASON_BG_ACTIVITY_DISABLED = "bgActivityDisabled";
    private static final String REASON_DEFAULT = "notInAnyList";
    private static final String REASON_FORBID_IN_PERMISSIONLIST = "fobidInlist";
    private static final String REASON_HAS_EVENT_RECORD = "hasEventRecord";
    private static final String REASON_IN_BLACKLIST = "forbidInBlackCompentlist";
    private static final String REASON_IN_BLACK_APP_LIST = "BlackBgApp";
    private static final String REASON_IN_CALLER_WHITE_APP = "CallerWhiteApp";
    private static final String REASON_IN_FG_BLACKLIST = "forbidInFgBlackCompentlist";
    private static final String REASON_IN_SECURE_BLACK_APP_LIST = "SecureBlackBgApp";
    private static final String REASON_IN_SECURE_CONTROL_APP_LIST = "SecureControlApp";
    private static final String REASON_IN_WHITELIST = "allowInWhiteCompentlist";
    private static final String SECURE_BLACK_APP_FEATURE = "secure_black_app_bg_feature";
    private static final String TAG = "VivoBackgroundActivityController";
    public static final int TYPE_MOVE_TASK = -2;
    private Context mContext;
    private NotificationManagerInternal mNotificationManager;
    private ITelecomService mTelecomService;
    private VivoFirewall mVivoFirewall;
    private VivoXspaceBgStartController mXspaceBgStartCtl;
    private static final boolean IS_OVERSEAS = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static final String[] BLACK_COMPONENT_LIST_SELECTION = {"BackgroundActivityBlack", "1", "1.0"};
    private static final String[] WHITE_COMPONENT_LIST_SELECTION = {"BackgroundActivityWhite", "1", "1.0"};
    private static final String[] WHITE_LIST_SELECTION = {"_id", "pkgname", "currentstate"};
    private static final Uri BACKGROUND_ACTIVITY_WHITE_LIST_URI = Uri.parse("content://com.vivo.permissionmanager.provider.permission/start_bg_activity");
    private static final Uri FLOAT_WINDOW_LIST_URI = Uri.parse("content://com.vivo.permissionmanager.provider.permission/float_window_apps");
    private static final Uri SECURE_BLACK_APP_LIST_URI = Uri.parse("content://com.iqoo.secure.provider.secureprovider/app_forbidden_data_change");
    private static final Uri SECURE_BLACK_APP_QUERY_URI = Uri.parse("content://com.iqoo.secure.provider.secureprovider");
    private static final Uri SECURE_CONTROL_APP_LIST_URI = Uri.parse("content://com.vivo.safecenter.provider.secureprovider/app_forbidden_control_data_change");
    private static final Uri SECURE_CONTROL_APP_QUERY_URI = Uri.parse("content://com.vivo.safecenter.provider.secureprovider");
    private static final Uri BACKGROUND_ACTIVITY_COMPONENT_LIST_URI = Uri.parse(NotificationBadBehaviorManager.CONFIGSYSTEM_URI);
    private boolean mEnabled = true;
    private boolean IS_VOS = FtBuild.getOsName().equals("vos");
    private HashMap<String, Integer> mWhitePackageMap = new HashMap<>();
    private HashMap<String, String> mWhiteAppSigMap = new HashMap<>();
    private HashMap<String, String> mAppSigCacheMap = new HashMap<>();
    private ArrayList<String> mBlackComponentList = new ArrayList<>();
    private ArrayList<String> mWhiteComponentList = new ArrayList<>();
    private ArrayList<String> mFgBlackCompList = new ArrayList<>();
    private HashSet<String> mGlobalBlackAppSet = new HashSet<>();
    private HashSet<String> mCallerAppWhiteSet = new HashSet<>();
    private HashSet<String> mCalledAppWhiteSet = new HashSet<>();
    private HashSet<String> mBgDataAppWhiteSet = new HashSet<>();
    private HashSet<String> mSystemBlackAppSet = new HashSet<>();
    private HashSet<String> mSpecialAdsBlackAppSet = new HashSet<>();
    private HashSet<String> mFloatWindowWhiteSet = new HashSet<>();
    private HashSet<String> mSecureBlackAppSet = new HashSet<>();
    private HashSet<String> mSecureControlAppSet = new HashSet<>();
    private LinkedList<EventRecord> mRecentRecords = new LinkedList<>();
    private long mEventSaveTime = 8000;
    private long mActivityEventSaveTime = VivoBackupCommonUtil.RETRY_BIND_INTERVAL;
    private long mActivityGracePeriod = 1200;
    private long mLastSendBgNotifyTime = 0;
    private boolean mBgDataSwitch = true;
    private boolean mFloatWindowSwitch = true;
    private boolean mBgActivitySwitch = true;
    private boolean mSystemStartSwitch = true;
    private boolean mNotifyStartSwitch = true;
    private String mDefaultDialerPkg = null;
    private Runnable mReadWhiteListRunnable = new Runnable() { // from class: com.android.server.am.firewall.VivoBackgroundActivityController.1
        @Override // java.lang.Runnable
        public void run() {
            VivoBackgroundActivityController.this.log("mReadWhiteListRunnable!");
            VivoBackgroundActivityController.this.getWhiteListFromPermissionManager();
        }
    };
    private Runnable mReadCompentListRunnable = new Runnable() { // from class: com.android.server.am.firewall.VivoBackgroundActivityController.2
        @Override // java.lang.Runnable
        public void run() {
            VivoBackgroundActivityController.this.log("mReadCompentListRunnable!");
            VivoBackgroundActivityController.this.mFgBlackCompList.clear();
            VivoBackgroundActivityController.this.mGlobalBlackAppSet.clear();
            VivoBackgroundActivityController.this.mCallerAppWhiteSet.clear();
            VivoBackgroundActivityController.this.mCalledAppWhiteSet.clear();
            VivoBackgroundActivityController.this.mBgDataAppWhiteSet.clear();
            VivoBackgroundActivityController.this.mSystemBlackAppSet.clear();
            VivoBackgroundActivityController.this.mSpecialAdsBlackAppSet.clear();
            VivoBackgroundActivityController.this.mBlackComponentList.clear();
            VivoBackgroundActivityController.this.mWhiteComponentList.clear();
            VivoBackgroundActivityController.this.getBlackListFromUCS(VivoBackgroundActivityController.BACKGROUND_ACTIVITY_COMPONENT_LIST_URI, VivoBackgroundActivityController.BLACK_COMPONENT_LIST_SELECTION, VivoBackgroundActivityController.this.mBlackComponentList);
            VivoBackgroundActivityController.this.getBlackListFromUCS(VivoBackgroundActivityController.BACKGROUND_ACTIVITY_COMPONENT_LIST_URI, VivoBackgroundActivityController.WHITE_COMPONENT_LIST_SELECTION, VivoBackgroundActivityController.this.mWhiteComponentList);
        }
    };
    BroadcastReceiver mBackgroundControllerReceiver = new BroadcastReceiver() { // from class: com.android.server.am.firewall.VivoBackgroundActivityController.3
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            VivoBackgroundActivityController.this.log("DEBUG_BG_ACTIVITY:PMDBListener onReceive intent=" + intent);
            if (VivoBackgroundActivityController.ACTION_UCS_UPDATE_BLACK_COMPONENT.equals(intent.getAction()) || VivoBackgroundActivityController.ACTION_UCS_UPDATE_WHITE_COMPONENT.equals(intent.getAction())) {
                VivoBackgroundActivityController.this.mHandler.removeCallbacks(VivoBackgroundActivityController.this.mReadCompentListRunnable);
                VivoBackgroundActivityController.this.mHandler.postDelayed(VivoBackgroundActivityController.this.mReadCompentListRunnable, 500L);
                return;
            }
            if (VivoBackgroundActivityController.ACTION_PM_UPDATE_WHITELIST.equals(intent.getAction())) {
                VivoBackgroundActivityController.this.mHandler.removeCallbacks(VivoBackgroundActivityController.this.mReadWhiteListRunnable);
                VivoBackgroundActivityController.this.mHandler.removeCallbacks(VivoBackgroundActivityController.this.mReadCompentListRunnable);
                VivoBackgroundActivityController.this.mHandler.postDelayed(VivoBackgroundActivityController.this.mReadWhiteListRunnable, 500L);
                VivoBackgroundActivityController.this.mHandler.postDelayed(VivoBackgroundActivityController.this.mReadCompentListRunnable, 500L);
                VivoBackgroundActivityController.this.mHandler.postDelayed(VivoBackgroundActivityController.this.mReadFloatWindowListRunnable, 1000L);
                VivoBackgroundActivityController.this.mHandler.postDelayed(VivoBackgroundActivityController.this.mReadSecureBlackListRunnable, 10000L);
                VivoBackgroundActivityController.this.mHandler.postDelayed(VivoBackgroundActivityController.this.mReadControlAppListRunnable, 11000L);
                return;
            }
            if (VivoBackgroundActivityController.ACTION_APP_QUICK_START.equals(intent.getAction())) {
                VivoBackgroundActivityController.this.noteImportantEvent(1, intent.getStringExtra("pkg"));
            } else if ("android.intent.action.USER_SWITCHED".equals(intent.getAction())) {
                VivoBackgroundActivityController.this.mHandler.postDelayed(VivoBackgroundActivityController.this.mReadWhiteListRunnable, 500L);
                VivoBackgroundActivityController.this.mHandler.postDelayed(VivoBackgroundActivityController.this.mReadFloatWindowListRunnable, 1000L);
                VivoBackgroundActivityController.this.mHandler.postDelayed(VivoBackgroundActivityController.this.mReadSecureBlackListRunnable, VivoNetEvolve.RETRY_INTERVAL_UNIT);
                VivoBackgroundActivityController.this.mHandler.postDelayed(VivoBackgroundActivityController.this.mReadControlAppListRunnable, 3000L);
            }
        }
    };
    private Runnable mReadFloatWindowListRunnable = new Runnable() { // from class: com.android.server.am.firewall.VivoBackgroundActivityController.7
        @Override // java.lang.Runnable
        public void run() {
            VivoBackgroundActivityController.this.getFloatWindowWhiteList();
        }
    };
    private Runnable mReadSecureBlackListRunnable = new Runnable() { // from class: com.android.server.am.firewall.VivoBackgroundActivityController.8
        @Override // java.lang.Runnable
        public void run() {
            VivoBackgroundActivityController.this.getBlackAppListFromSecureCenter();
        }
    };
    private Runnable mReadControlAppListRunnable = new Runnable() { // from class: com.android.server.am.firewall.VivoBackgroundActivityController.9
        @Override // java.lang.Runnable
        public void run() {
            VivoBackgroundActivityController.this.getControlAppListFromSafeCenter();
        }
    };
    private Handler mHandler = UnifiedConfigThread.getHandler();
    private ContentObserver mContentObserver = new WhiteListObserver(this.mHandler);
    private VivoBgDataManager mVivoBgDataManager = VivoBgDataManager.getInstance();

    public VivoBackgroundActivityController(Context context, VivoFirewall vivoFirewall) {
        this.mContext = context;
        this.mVivoFirewall = vivoFirewall;
        this.mXspaceBgStartCtl = new VivoXspaceBgStartController(this.mContext, this.mHandler);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getWhiteListFromPermissionManager() {
        boolean moveToNext;
        log("getWhiteListFromPermissionManager START");
        HashMap<String, Integer> itemInfoMap = new HashMap<>();
        ContentResolver resolver = this.mContext.getContentResolver();
        try {
            Cursor cursor = resolver.query(ContentProvider.maybeAddUserId(BACKGROUND_ACTIVITY_WHITE_LIST_URI, ActivityManager.getCurrentUser()), WHITE_LIST_SELECTION, null, null, null);
            if (cursor != null) {
                try {
                    boolean moveToNext2 = cursor.moveToFirst();
                    if (moveToNext2) {
                        do {
                            String pkgName = cursor.getString(1);
                            int currentState = cursor.getInt(2);
                            itemInfoMap.put(pkgName, Integer.valueOf(currentState));
                            moveToNext = cursor.moveToNext();
                        } while (moveToNext);
                    }
                } finally {
                }
            }
            if (cursor != null) {
                cursor.close();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        this.mWhiteAppSigMap.put("com.tencent.mm", "CC:80:D7:6A:A9:FE:94:EC:20:5E:F0:C3:36:BF:C4:24:59:6D:A2:90:");
        this.mWhiteAppSigMap.put("com.tencent.mobileqq", "5A:C2:D1:00:2F:2B:BA:C8:7C:A0:EC:10:02:5C:6C:A0:3C:F5:87:4D:");
        log("getWhiteListFromPermissionManager END itemInfoMap=" + itemInfoMap);
        this.mWhitePackageMap = itemInfoMap;
    }

    private boolean allowWhiteSigAppStart(String pkgName) {
        if (!this.mAppSigCacheMap.containsKey(pkgName)) {
            this.mAppSigCacheMap.put(pkgName, VivoFirewallUtils.getApkSha1Signature(this.mContext, pkgName));
        }
        String pkgSig = this.mAppSigCacheMap.get(pkgName);
        if (TextUtils.isEmpty(pkgSig) || TextUtils.equals(pkgSig, this.mWhiteAppSigMap.get(pkgName))) {
            return true;
        }
        log("sig not match, pkg:" + pkgName + ", sig:" + pkgSig);
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getBlackListFromUCS(Uri uri, String[] selectionArgs, ArrayList<String> dstList) {
        log("start getListFromUCS " + selectionArgs[0]);
        ContentResolver resolver = this.mContext.getContentResolver();
        try {
            Cursor cursor = resolver.query(uri, null, null, selectionArgs, null);
            if (cursor != null) {
                try {
                    cursor.moveToFirst();
                    if (cursor.getCount() > 0) {
                        if (!cursor.isAfterLast()) {
                            cursor.getString(cursor.getColumnIndex(VivoDragDropReport.REPORT_ID_KEY));
                            cursor.getString(cursor.getColumnIndex("identifier"));
                            cursor.getString(cursor.getColumnIndex("fileversion"));
                            byte[] filecontent = cursor.getBlob(cursor.getColumnIndex("filecontent"));
                            String contents = new String(filecontent, "UTF-8");
                            StringReader reader = new StringReader(contents);
                            parseAndAddContent(reader, dstList);
                            cursor.moveToNext();
                        }
                    } else {
                        log("NO DATA in DB!");
                    }
                } finally {
                }
            }
            if (cursor != null) {
                cursor.close();
            }
        } catch (Exception e) {
            log("ERROR OPEN DB!!! e=" + e);
        }
        if (IS_OVERSEAS && "BackgroundActivityBlack".equals(selectionArgs[0])) {
            log("add bg comp list for overseas");
            if (dstList.size() > 0) {
                dstList.remove("com.tencent.karaoke.module.splash.ui.SplashBaseActivity");
            }
            if (!dstList.contains("in.inmobi.sdk.SoloActivity")) {
                dstList.add("in.inmobi.sdk.SoloActivity");
                dstList.add("in.inmobi.sdk.CounterActivity");
                dstList.add("com.mopub.mobileads.MoPubActivity");
            }
            dstList.add("com.fanjun.keeplive.activity.OnePixelActivity");
            dstList.add("com.android.settings.Settings$AvailableVirtualKeyboardActivity");
            return;
        }
        if (!IS_OVERSEAS && "BackgroundActivityBlack".equals(selectionArgs[0])) {
            if (!dstList.contains(BLACK_COMP_NAME_ACCOUNT)) {
                dstList.add(BLACK_COMP_NAME_ACCOUNT);
            }
            this.mCallerAppWhiteSet.add("com.android.shell");
            this.mCallerAppWhiteSet.add(PivotConstant.PKG_AI_COPILOT);
            this.mCallerAppWhiteSet.add("com.vivo.ai.gptagent");
            return;
        }
        if (!IS_OVERSEAS && "BackgroundActivityWhite".equals(selectionArgs[0])) {
            addBgComponentWhiteList(dstList);
        }
    }

    private void parseAndAddContent(StringReader reader, ArrayList<String> dstList) throws IOException {
        log("parseAndAddContent start");
        if (dstList == null) {
            dstList = new ArrayList<>();
        } else {
            dstList.clear();
        }
        try {
            BufferedReader bufferedReader = new BufferedReader(reader);
            try {
                for (String decreptedLine = bufferedReader.readLine(); decreptedLine != null; decreptedLine = bufferedReader.readLine()) {
                    if (!TextUtils.isEmpty(decreptedLine)) {
                        if (KEYWORD_DISABLE_BG_ACTIVITY.equals(decreptedLine)) {
                            this.mEnabled = false;
                            Settings.Secure.putInt(this.mContext.getContentResolver(), BG_ACTIVITY_FEATURE_ENABLE, 0);
                            log("disable bg_activity!");
                        } else if (KEYWORD_ENABLE_BG_ACTIVITY.equals(decreptedLine)) {
                            this.mEnabled = true;
                            Settings.Secure.putInt(this.mContext.getContentResolver(), BG_ACTIVITY_FEATURE_ENABLE, 1);
                            log("enable bg_activity!");
                        } else if (decreptedLine.startsWith(KEYWORD_EVENT_TIMEOUT)) {
                            this.mEventSaveTime = parseConfigLineInt(decreptedLine, this.mEventSaveTime);
                        } else if (decreptedLine.startsWith(KEYWORD_ACTIVITY_EVENT_TIMEOUT)) {
                            this.mActivityEventSaveTime = parseConfigLineInt(decreptedLine, this.mActivityEventSaveTime);
                        } else if (decreptedLine.startsWith(KEYWORD_ACTIVITY_FINISH_PERIOD)) {
                            this.mActivityGracePeriod = parseConfigLineInt(decreptedLine, this.mActivityGracePeriod);
                        } else if (decreptedLine.startsWith(KEYWORD_BG_DATA_SWITCH)) {
                            this.mBgDataSwitch = parseConfigLineInt(decreptedLine, 1L) == 1;
                        } else if (decreptedLine.startsWith(KEYWORD_FLOAT_WINDOW_SWITCH)) {
                            this.mFloatWindowSwitch = parseConfigLineInt(decreptedLine, 1L) == 1;
                        } else if (decreptedLine.startsWith(KEYWORD_BG_ACTIVITY_SWITCH)) {
                            this.mBgActivitySwitch = parseConfigLineInt(decreptedLine, 0L) == 1;
                            log("mBgActivitySwitch " + this.mBgActivitySwitch);
                        } else if (decreptedLine.startsWith(KEYWORD_SYSTEM_START_SWITCH)) {
                            this.mSystemStartSwitch = parseConfigLineInt(decreptedLine, 0L) == 1;
                            log("mSystemStartSwitch " + this.mSystemStartSwitch);
                        } else if (decreptedLine.startsWith(KEYWORD_NOTIFY_START_SWITCH)) {
                            this.mNotifyStartSwitch = parseConfigLineInt(decreptedLine, 0L) == 1;
                            log("mNotifyStartSwitch " + this.mNotifyStartSwitch);
                        } else if (decreptedLine.startsWith("fg#")) {
                            String fgBlackCmp = decreptedLine.substring(3);
                            if (!TextUtils.isEmpty(fgBlackCmp) && !this.mFgBlackCompList.contains(fgBlackCmp)) {
                                this.mFgBlackCompList.add(fgBlackCmp);
                            }
                        } else if (decreptedLine.startsWith("pkg#")) {
                            String globalBlackApp = decreptedLine.substring(4);
                            if (!TextUtils.isEmpty(globalBlackApp) && !this.mGlobalBlackAppSet.contains(globalBlackApp)) {
                                this.mGlobalBlackAppSet.add(globalBlackApp);
                            }
                        } else if (decreptedLine.startsWith("callerWhite#")) {
                            String pkgName = decreptedLine.substring(12);
                            if (isSystemPackage(pkgName)) {
                                this.mCallerAppWhiteSet.add(pkgName);
                            }
                        } else if (decreptedLine.startsWith("calledWhite#")) {
                            this.mCalledAppWhiteSet.add(decreptedLine.substring(12));
                        } else if (decreptedLine.startsWith("bgdataWhite#")) {
                            this.mBgDataAppWhiteSet.add(decreptedLine.substring(12));
                        } else if (decreptedLine.startsWith("adsBlack#")) {
                            this.mSpecialAdsBlackAppSet.add(decreptedLine.substring(9));
                            this.mGlobalBlackAppSet.add(decreptedLine.substring(9));
                        } else if (decreptedLine.startsWith("systemBlack#")) {
                            this.mSystemBlackAppSet.add(decreptedLine.substring(12));
                        } else if (!dstList.contains(decreptedLine)) {
                            dstList.add(decreptedLine);
                        }
                    }
                }
                bufferedReader.close();
            } finally {
            }
        } catch (Exception e) {
            log("parseAndAddContent error e=" + e);
        }
        log("parseAndAddContent end, blacksize: " + this.mGlobalBlackAppSet.size() + ", dstListSize: " + dstList.size() + ", activityTimeout: " + this.mActivityEventSaveTime);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyBgActivityStart(Bundle bundle) {
        try {
            Intent intent = new Intent("com.vivo.bgstart.NOTIFY_BG_ACTIVITY_START");
            intent.putExtras(bundle);
            this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL, "com.vivo.permission.NOTIFY_BG_ACTIVITY_START");
        } catch (Exception e) {
            log("notifyBgActivityStart FAILED!!!! " + e);
        }
    }

    private void sendMessageToPermissionManager(String packageName, int callerPid, int callerUid, int realCallUid, String componentName, boolean result, String reason) {
        if (!IS_OVERSEAS && componentName != null && componentName.contains("/")) {
            String[] pkgComp = componentName.split("/");
            ComponentInfo componentInfo = new ComponentInfo();
            componentInfo.packageName = pkgComp[0];
            componentInfo.name = pkgComp[1];
            reportBgStartActivityEvent(packageName, componentInfo, callerPid, callerUid, realCallUid, null, false, !result, reason);
        }
    }

    public void startMonitor() {
        enableFeatureDefault();
        registerBroadcast();
        registerObserver();
        this.mXspaceBgStartCtl.registerObserver();
    }

    private void registerBroadcast() {
        log("registerBroadcast");
        this.mHandler.post(new Runnable() { // from class: com.android.server.am.firewall.VivoBackgroundActivityController.4
            @Override // java.lang.Runnable
            public void run() {
                IntentFilter backgroundActivityFilter = new IntentFilter();
                backgroundActivityFilter.addAction(VivoBackgroundActivityController.ACTION_UCS_UPDATE_BLACK_COMPONENT);
                backgroundActivityFilter.addAction(VivoBackgroundActivityController.ACTION_UCS_UPDATE_WHITE_COMPONENT);
                backgroundActivityFilter.addAction(VivoBackgroundActivityController.ACTION_PM_UPDATE_WHITELIST);
                backgroundActivityFilter.addAction(VivoBackgroundActivityController.ACTION_APP_QUICK_START);
                backgroundActivityFilter.addAction("android.intent.action.USER_SWITCHED");
                VivoBackgroundActivityController.this.mContext.registerReceiver(VivoBackgroundActivityController.this.mBackgroundControllerReceiver, backgroundActivityFilter, 2);
            }
        });
    }

    private void registerObserver() {
        log("registerObserver");
        this.mHandler.post(new Runnable() { // from class: com.android.server.am.firewall.VivoBackgroundActivityController.5
            @Override // java.lang.Runnable
            public void run() {
                ContentResolver resolver = VivoBackgroundActivityController.this.mContext.getContentResolver();
                resolver.registerContentObserver(VivoBackgroundActivityController.BACKGROUND_ACTIVITY_WHITE_LIST_URI, true, VivoBackgroundActivityController.this.mContentObserver, -1);
                resolver.registerContentObserver(VivoBackgroundActivityController.FLOAT_WINDOW_LIST_URI, true, VivoBackgroundActivityController.this.mContentObserver, -1);
                resolver.registerContentObserver(VivoBackgroundActivityController.SECURE_BLACK_APP_LIST_URI, true, VivoBackgroundActivityController.this.mContentObserver, -1);
                resolver.registerContentObserver(VivoBackgroundActivityController.SECURE_CONTROL_APP_LIST_URI, true, VivoBackgroundActivityController.this.mContentObserver, -1);
            }
        });
        if (IS_OVERSEAS) {
            this.mHandler.postDelayed(this.mReadCompentListRunnable, AnimationUtils.DURATION_AUTO_SHALLOW);
        }
    }

    public boolean shouldPreventBlackActivityStart(boolean callerVisible, String callerPackage, ComponentInfo bringupSide, int callerPid, int callerUid, int realCallingUid, Intent intent, boolean skipFirewall) {
        boolean bgInputStart;
        String callerPackage2;
        boolean z;
        if (!this.mEnabled) {
            log(" activity prevent disabled, allow to start");
            return false;
        }
        if (callerVisible) {
            return false;
        }
        boolean bgInputStart2 = false;
        String callerPackage3 = callerPackage;
        if (VivoPermissionUtils.OS_PKG.equals(callerPackage3) && callerUid != realCallingUid && realCallingUid > 1000) {
            String pkg = getPackageNameByUid(realCallingUid);
            if (!TextUtils.isEmpty(pkg)) {
                callerPackage3 = pkg;
            } else if (realCallingUid >= 99000 && realCallingUid <= 99999) {
                bgInputStart2 = true;
            }
            bgInputStart = bgInputStart2;
            callerPackage2 = callerPackage3;
        } else if (TextUtils.isEmpty(callerPackage) && callerUid > 1000) {
            bgInputStart = false;
            callerPackage2 = getPackageNameByUid(callerUid);
        } else {
            bgInputStart = false;
            callerPackage2 = callerPackage3;
        }
        if (TextUtils.isEmpty(callerPackage2)) {
            log("callerPackage is null, callerUid:" + callerUid + " realUid:" + realCallingUid);
            return false;
        }
        String bringUpComp = bringupSide == null ? "null" : bringupSide.packageName + "/" + bringupSide.name;
        String calledPkg = bringupSide == null ? "null" : bringupSide.packageName;
        ComponentName topcomp = this.mVivoFirewall.getTopAppComponentName();
        String topAppComp = topcomp == null ? "null" : topcomp.getPackageName() + "/" + topcomp.getClassName();
        String topPkg = topcomp != null ? topcomp.getPackageName() : "null";
        if (TextUtils.equals(topPkg, callerPackage2)) {
            return false;
        }
        boolean isUnLock = !isScreenLock();
        log("top component:" + topAppComp + ", pkgName:" + callerPackage2 + ", unlock:" + isUnLock);
        if (!bgInputStart && this.mCallerAppWhiteSet.contains(callerPackage2) && !this.mSpecialAdsBlackAppSet.contains(calledPkg)) {
            log("caller app in white list " + callerPackage2);
            return false;
        }
        if ((this.mCalledAppWhiteSet.contains(calledPkg) || this.mCalledAppWhiteSet.contains(bringUpComp)) && !this.mSpecialAdsBlackAppSet.contains(callerPackage2)) {
            log("called app in white list " + bringUpComp);
            return false;
        }
        if (this.mNotifyStartSwitch && isUnLock && !this.mSpecialAdsBlackAppSet.contains(callerPackage2) && (((intent == null || intent.getIsVivoWidget()) && this.mVivoFirewall.isSystemUiUid(realCallingUid)) || this.mVivoFirewall.isLauncherUid(realCallingUid) || checkNotifyEvents(callerPackage2))) {
            log("notify or widget click start, caller:" + callerPackage2 + ", uid:" + callerUid + ", realUid:" + realCallingUid);
            return false;
        }
        if (this.mNotifyStartSwitch && isUnLock && realCallingUid != callerUid && !this.mSpecialAdsBlackAppSet.contains(callerPackage2) && ((UserHandle.getAppId(realCallingUid) == 1000 && VivoPermissionUtils.OS_PKG.equals(topPkg)) || "com.android.intentresolver".equals(topPkg))) {
            log("system share start, caller:" + callerPackage2 + ", uid:" + callerUid + ", topComp:" + topcomp);
            return false;
        }
        if (!this.mSpecialAdsBlackAppSet.contains(callerPackage2) && isDefaultDialer(callerPackage2) && isVivoInCall(callerPackage2)) {
            log("is in call " + callerPackage2 + " comp:" + bringUpComp);
            return false;
        }
        if (VivoPermissionUtils.OS_PKG.equals(callerPackage2) && UserHandle.getAppId(realCallingUid) == 1000 && "com.bbk.launcher2".equals(topPkg)) {
            log("xspace start allow");
            return false;
        }
        if (!this.mSpecialAdsBlackAppSet.contains(callerPackage2) && this.mVivoFirewall.checkDefaultIMEPackage(callerPackage2)) {
            log("is default input method " + callerPackage2 + " comp:" + bringUpComp);
            return false;
        }
        if (callerPid == -2) {
            if (this.mWhitePackageMap.get(callerPackage2) == null) {
                z = true;
            } else {
                if (this.mWhitePackageMap.get(callerPackage2).intValue() == 1 && !this.mFloatWindowWhiteSet.contains(callerPackage2) && !this.mWhiteComponentList.contains(bringUpComp)) {
                    sendMessageToPermissionManager(callerPackage2, callerPid, callerUid, realCallingUid, bringUpComp, false, REASON_FORBID_IN_PERMISSIONLIST);
                    return true;
                }
                z = true;
            }
            if (isMeditationMode()) {
                sendMessageToPermissionManager(callerPackage2, callerPid, callerUid, realCallingUid, bringUpComp, false, "MeditationMode");
                return z;
            }
        } else {
            z = true;
        }
        if (this.mSecureBlackAppSet.isEmpty() && (this.mGlobalBlackAppSet.contains(callerPackage2) || (bringupSide != null && this.mGlobalBlackAppSet.contains(bringupSide.packageName)))) {
            sendMessageToPermissionManager(callerPackage2, callerPid, callerUid, realCallingUid, bringUpComp, false, REASON_IN_BLACK_APP_LIST);
            return z;
        }
        Iterator<String> it = this.mBlackComponentList.iterator();
        while (it.hasNext()) {
            String blackComp = it.next();
            if (bringUpComp.endsWith(blackComp)) {
                sendMessageToPermissionManager(callerPackage2, callerPid, callerUid, realCallingUid, bringUpComp, false, REASON_IN_BLACKLIST);
                return z;
            }
        }
        if (!skipFirewall && (this.mSecureControlAppSet.contains(callerPackage2) || (bringupSide != null && this.mSecureControlAppSet.contains(bringupSide.packageName)))) {
            sendMessageToPermissionManager(callerPackage2, callerPid, callerUid, realCallingUid, bringUpComp, false, REASON_IN_SECURE_CONTROL_APP_LIST);
            return z;
        }
        if (!appBgStartRuleCheck(callerPackage2, bringupSide)) {
            sendMessageToPermissionManager(callerPackage2, callerPid, callerUid, realCallingUid, bringUpComp, false, REASON_IN_SECURE_BLACK_APP_LIST);
            return z;
        }
        if (callerPid == -2) {
            reportBgStartActivityEvent(callerPackage2, bringupSide, callerPid, callerUid, realCallingUid, "moveTaskToFront", false, false, REASON_DEFAULT);
            return false;
        }
        return false;
    }

    public boolean isScreenLock() {
        return this.mVivoFirewall.isScreenOff();
    }

    public boolean shouldPreventActivityStart(boolean callerVisible, String callerPackage, ComponentInfo bringupSide, String type, int callerPid, int callerUid, int realCallingUid) {
        String callerPackage2;
        if (!this.mEnabled || IS_OVERSEAS) {
            log(" activity prevent disabled, allow to start");
            return false;
        }
        if (!TextUtils.isEmpty(callerPackage)) {
            callerPackage2 = callerPackage;
        } else {
            String callerPackage3 = getNonSystemPackageName(callerUid);
            if (!TextUtils.isEmpty(callerPackage3)) {
                callerPackage2 = callerPackage3;
            } else {
                log(" callerPackage is null, callerUid:" + callerUid);
                return false;
            }
        }
        ComponentName cmpName = (bringupSide == null || bringupSide.packageName == null || bringupSide.name == null) ? null : bringupSide.getComponentName();
        String blockType = "";
        if (!allowStart(callerPackage2, callerPid, callerUid, cmpName)) {
            blockType = "fg";
        } else if (!allowStartFromBackground(callerPackage2, callerPid, callerUid, cmpName, callerVisible, realCallingUid)) {
            blockType = "bg";
        }
        return !TextUtils.isEmpty(blockType);
    }

    public boolean allowStart(String callerPackage, int callerPid, int callerUid, ComponentName cmp) {
        if (cmp == null) {
            return true;
        }
        String cmpName = cmp.getPackageName() + "/" + cmp.getClassName();
        Iterator<String> it = this.mFgBlackCompList.iterator();
        while (it.hasNext()) {
            String fgBlackCmp = it.next();
            if (cmpName.endsWith(fgBlackCmp)) {
                log("start cmp in black list, cmp: " + cmpName + ", fgBlackList: " + this.mFgBlackCompList);
                sendMessageToPermissionManager(callerPackage, callerPid, callerUid, callerUid, cmpName, false, REASON_IN_FG_BLACKLIST);
                return false;
            }
        }
        return true;
    }

    public boolean checkBgActivityInWhiteList(ComponentInfo bringupSide, String callingPackage, int callingUid) {
        if (bringupSide == null || TextUtils.isEmpty(callingPackage)) {
            return false;
        }
        if (!this.mEnabled) {
            log("bgactivity feature disabled!");
            return false;
        }
        ComponentName cmpName = bringupSide.getComponentName();
        String compName = cmpName == null ? "" : cmpName.getPackageName() + "/" + cmpName.getClassName();
        if (!TextUtils.isEmpty(compName) && this.mWhiteComponentList.contains(compName)) {
            log("bringup component in bg white list " + compName);
            return true;
        }
        if (this.mVivoFirewall.mWidgetAppController.allowWidgetStartMainApp(callingPackage, bringupSide.applicationInfo.packageName)) {
            log("bringup component in widget maps:" + cmpName);
            return true;
        }
        if (!checkNotifyEvents(callingPackage)) {
            return false;
        }
        log("has notify events:" + cmpName);
        return true;
    }

    public boolean checkBgActivityInGracePeriod(String callingPackage, long activityFinishTime) {
        if (TextUtils.isEmpty(callingPackage) || !this.mEnabled) {
            return true;
        }
        long now = SystemClock.uptimeMillis();
        Integer state = this.mWhitePackageMap.get(callingPackage);
        if (state == null || state.intValue() != 1 || now - activityFinishTime <= this.mActivityGracePeriod) {
            return true;
        }
        log("caller pkg start not in grace period " + callingPackage);
        return false;
    }

    public boolean allowStartFromBackground(String callerPackage, int callerPid, int callerUid, ComponentName bringUpCompenent, boolean callerVisible, int realCallingUid) {
        String reason;
        boolean allow;
        String reason2;
        boolean allow2;
        if (bringUpCompenent == null) {
            return true;
        }
        boolean isScreenLock = isScreenLock();
        if (!isScreenLock && (callerVisible || isAppRunningTop(callerPackage))) {
            return true;
        }
        String bringUpCompentName = bringUpCompenent.getPackageName() + "/" + bringUpCompenent.getClassName();
        if (this.mWhitePackageMap.isEmpty()) {
            this.mHandler.removeCallbacks(this.mReadWhiteListRunnable);
            this.mHandler.postDelayed(this.mReadWhiteListRunnable, 500L);
        }
        Integer state = this.mWhitePackageMap.get(callerPackage);
        log("state for " + callerPackage + " is " + state);
        if (state == null) {
            reason = REASON_DEFAULT;
            allow = true;
        } else if (state.intValue() == 0) {
            reason = REASON_ALLOWED_IN_PERMISSIONLIST;
            allow = true;
        } else {
            reason = REASON_FORBID_IN_PERMISSIONLIST;
            allow = false;
        }
        if (this.mWhiteAppSigMap.containsKey(callerPackage)) {
            allow = allowWhiteSigAppStart(callerPackage);
        }
        if (!allow && !isScreenLock && (this.mFloatWindowWhiteSet.contains(callerPackage) || this.mVivoFirewall.hasForegroundWindow(callerPackage))) {
            log("app has foreground window");
            reason = "forewindow";
            allow = true;
        }
        if (!allow && this.mWhiteComponentList.contains(bringUpCompentName)) {
            reason = REASON_IN_WHITELIST;
            allow = true;
        }
        if (!allow && ((!isScreenLock || callerPid > 0) && checkAllEvents(bringUpCompenent.getPackageName()))) {
            log(REASON_HAS_EVENT_RECORD);
            reason = REASON_HAS_EVENT_RECORD;
            allow = true;
        }
        if (!allow && !isScreenLock && callerUid != realCallingUid && !this.mVivoFirewall.isSystemUiUid(realCallingUid) && this.mVivoFirewall.isUidForeground(realCallingUid)) {
            log("realcallinguid is top app");
            reason = "foreRealUid";
            allow = true;
        }
        if (!allow && isVivoInCall(callerPackage)) {
            log("caller app is dialer and in/out call");
            reason = "DialerInCall";
            allow = true;
        }
        if (!allow && this.mVivoFirewall.checkDefaultIMEPackage(callerPackage)) {
            log("caller app is default input");
            reason = "DefaultInput";
            allow = true;
        }
        if (allow && isMeditationMode()) {
            log("isMeditationMode, not allow bg start");
            reason2 = "MeditationMode";
            allow2 = false;
        } else if (allow && !this.mXspaceBgStartCtl.isAllowXSpaceAppBgStart(callerPackage, callerUid)) {
            log("is Xspace app, not allow bg start");
            reason2 = "XspaceStart";
            allow2 = false;
        } else {
            reason2 = reason;
            allow2 = allow;
        }
        sendMessageToPermissionManager(callerPackage, callerPid, callerUid, realCallingUid, bringUpCompentName, allow2, reason2);
        return allow2;
    }

    class WhiteListObserver extends ContentObserver {
        public WhiteListObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            VivoBackgroundActivityController.this.log("PMDBListener onChange uri=" + uri);
            if (VivoBackgroundActivityController.BACKGROUND_ACTIVITY_WHITE_LIST_URI.equals(uri)) {
                VivoBackgroundActivityController.this.mHandler.removeCallbacks(VivoBackgroundActivityController.this.mReadWhiteListRunnable);
                VivoBackgroundActivityController.this.mHandler.postDelayed(VivoBackgroundActivityController.this.mReadWhiteListRunnable, 500L);
                return;
            }
            if (VivoBackgroundActivityController.FLOAT_WINDOW_LIST_URI.equals(uri)) {
                VivoBackgroundActivityController.this.mHandler.removeCallbacks(VivoBackgroundActivityController.this.mReadFloatWindowListRunnable);
                VivoBackgroundActivityController.this.mHandler.postDelayed(VivoBackgroundActivityController.this.mReadFloatWindowListRunnable, 1000L);
            } else if (VivoBackgroundActivityController.SECURE_BLACK_APP_LIST_URI.equals(uri)) {
                VivoBackgroundActivityController.this.mHandler.removeCallbacks(VivoBackgroundActivityController.this.mReadSecureBlackListRunnable);
                VivoBackgroundActivityController.this.mHandler.postDelayed(VivoBackgroundActivityController.this.mReadSecureBlackListRunnable, 1000L);
            } else if (VivoBackgroundActivityController.SECURE_CONTROL_APP_LIST_URI.equals(uri)) {
                VivoBackgroundActivityController.this.mHandler.removeCallbacks(VivoBackgroundActivityController.this.mReadControlAppListRunnable);
                VivoBackgroundActivityController.this.mHandler.postDelayed(VivoBackgroundActivityController.this.mReadControlAppListRunnable, 1000L);
            }
        }
    }

    private void enableFeatureDefault() {
        int enable = Settings.Secure.getInt(this.mContext.getContentResolver(), BG_ACTIVITY_FEATURE_ENABLE, -1);
        if (enable == -1) {
            this.mEnabled = true;
            Settings.Secure.putInt(this.mContext.getContentResolver(), BG_ACTIVITY_FEATURE_ENABLE, 1);
        } else if (enable == 0) {
            this.mEnabled = false;
        }
        int black_app_enable = Settings.Secure.getInt(this.mContext.getContentResolver(), SECURE_BLACK_APP_FEATURE, -1);
        if (black_app_enable == -1) {
            Settings.Secure.putInt(this.mContext.getContentResolver(), SECURE_BLACK_APP_FEATURE, 1);
        }
        int bg_activity_version = Settings.Secure.getInt(this.mContext.getContentResolver(), BG_ACTIVITY_FEATURE_VERSION, -1);
        if (bg_activity_version <= 1) {
            Settings.Secure.putInt(this.mContext.getContentResolver(), BG_ACTIVITY_FEATURE_VERSION, 2);
        }
    }

    private boolean isAppRunningTop(String pkgName) {
        ComponentName topcomp = this.mVivoFirewall.getTopAppComponentName();
        String topPkgName = "";
        if (topcomp != null) {
            topPkgName = topcomp.getPackageName();
        }
        log("top component:" + topcomp + " pkgName:" + pkgName);
        return TextUtils.equals(pkgName, topPkgName);
    }

    private boolean isMeditationMode() {
        if (this.mNotificationManager == null) {
            this.mNotificationManager = (NotificationManagerInternal) LocalServices.getService(NotificationManagerInternal.class);
        }
        return this.mNotificationManager.isMeditationMode();
    }

    private String getNonSystemPackageName(int uid) {
        ApplicationInfo apinfo;
        try {
            IPackageManager pm = AppGlobals.getPackageManager();
            String[] packageNames = pm.getPackagesForUid(uid);
            if (packageNames != null && (apinfo = pm.getApplicationInfo(packageNames[0], 0L, 0)) != null && (apinfo.flags & 129) == 0) {
                log("getNonSystemPackageName=" + packageNames[0]);
                return packageNames[0];
            }
            log("getNonSystemPackageName null");
            return null;
        } catch (Exception e) {
            log("fail to get package");
            return null;
        }
    }

    private String getPackageNameByUid(int uid) {
        try {
            String[] packageNames = AppGlobals.getPackageManager().getPackagesForUid(uid);
            if (packageNames != null) {
                log("getPackageNameByUid=" + packageNames[0]);
                return packageNames[0];
            }
            return null;
        } catch (Exception e) {
            log("fail to get package " + e);
            return null;
        }
    }

    public boolean isSystemPackage(String pkgName) {
        try {
            ApplicationInfo apinfo = AppGlobals.getPackageManager().getApplicationInfo(pkgName, 0L, 0);
            if (apinfo != null) {
                if ((apinfo.flags & 129) != 0) {
                    return true;
                }
            }
        } catch (Exception e) {
            log("fail to check is system package " + pkgName + " e:" + e);
        }
        return false;
    }

    public void noteImportantEvent(int eventType, String packageName) {
        if (TextUtils.isEmpty(packageName) || this.IS_VOS) {
            return;
        }
        synchronized (this.mRecentRecords) {
            verifyEventRecords();
            this.mRecentRecords.add(new EventRecord(eventType, packageName));
        }
        log("noteImportantEvent: type=" + eventType + ",package=" + packageName);
    }

    private long parseConfigLineInt(String info, long defValue) {
        try {
            String[] arr = info.split("=");
            String timeout = arr[arr.length - 1].trim();
            long result = Integer.parseInt(timeout);
            return result;
        } catch (Exception e) {
            e.printStackTrace();
            return defValue;
        }
    }

    private boolean checkNotifyEvents(String packageName) {
        Iterator<EventRecord> it = this.mRecentRecords.iterator();
        while (it.hasNext()) {
            EventRecord record = it.next();
            if (record.packageName.equals(packageName) && (record.eventType == 1 || record.eventType == 2)) {
                log("has notify event");
                return true;
            }
        }
        return false;
    }

    private boolean checkAllEvents(String packageName) {
        log("checkAllEvents " + packageName);
        verifyEventRecords();
        Iterator<EventRecord> it = this.mRecentRecords.iterator();
        while (it.hasNext()) {
            EventRecord record = it.next();
            if (record.packageName.equals(packageName) && (record.eventType == 1 || record.eventType == 2 || record.eventType == 3)) {
                return true;
            }
        }
        return false;
    }

    private void verifyEventRecords() {
        long nowTime = System.currentTimeMillis();
        synchronized (this.mRecentRecords) {
            Iterator<EventRecord> iterator = this.mRecentRecords.iterator();
            while (iterator.hasNext()) {
                EventRecord temp = iterator.next();
                if (nowTime < temp.time) {
                    iterator.remove();
                } else if (temp.eventType == 3) {
                    if (nowTime - temp.time > this.mActivityEventSaveTime) {
                        iterator.remove();
                    }
                } else if (nowTime - temp.time > this.mEventSaveTime) {
                    iterator.remove();
                }
            }
        }
    }

    private boolean isDefaultDialer(String pkgName) {
        if (this.mDefaultDialerPkg == null) {
            this.mDefaultDialerPkg = DefaultDialerManager.getDefaultDialerApplication(this.mContext);
            log("default dialer " + this.mDefaultDialerPkg);
        }
        return TextUtils.equals(this.mDefaultDialerPkg, pkgName);
    }

    private boolean isVivoInCall(String pkgName) {
        try {
            if (this.mTelecomService == null) {
                this.mTelecomService = ITelecomService.Stub.asInterface(ServiceManager.getService("telecom"));
            }
            VivoTelephonyApiParams params = new VivoTelephonyApiParams("API_TAG_isVivoInCall");
            params.put("app_packageName", pkgName);
            boolean isInCall = this.mTelecomService.vivoTelephonyApi(params).getAsBoolean("isVivoInCall").booleanValue();
            return isInCall;
        } catch (Exception e) {
            log("isVivoInCall exception " + e);
            return false;
        }
    }

    public void reportBgStartActivityEvent(String callerPackage, ComponentInfo bringupSide, int callPid, int callUid, int realCallUid, String startReason, boolean vivoWidget, boolean block, String reason) {
        String str;
        boolean screenLock;
        String startReason2;
        String str2;
        if (this.mBgDataSwitch && !IS_OVERSEAS) {
            ComponentName topcomp = this.mVivoFirewall.getTopAppComponentName();
            String bringUpActivity = bringupSide == null ? "" : bringupSide.name;
            String calledPkg = bringupSide == null ? "" : bringupSide.packageName;
            String topPkg = topcomp == null ? "" : topcomp.getPackageName();
            if (!TextUtils.equals(topPkg, calledPkg) && !TextUtils.equals(topPkg, callerPackage)) {
                if (!TextUtils.equals("com.bbk.launcher2", calledPkg) && !TextUtils.equals("com.vivo.upslide", calledPkg)) {
                    if (!this.mBgDataAppWhiteSet.contains(callerPackage)) {
                        if (startReason != null && startReason.startsWith("startHomeActivity")) {
                            return;
                        }
                        boolean isSystemApp = isSystemPackage(calledPkg);
                        if ((TextUtils.equals(callerPackage, calledPkg) || TextUtils.isEmpty(callerPackage)) && isSystemApp) {
                            return;
                        }
                        boolean screenLock2 = isScreenLock();
                        String widget = "";
                        if (vivoWidget) {
                            str = "";
                            if (!this.mVivoFirewall.isSystemUiUid(realCallUid)) {
                                str2 = this.mVivoFirewall.isLauncherUid(realCallUid) ? WidgetList.LIST_NAME : SceneConstants.CameraModuleId.FAKE_ID;
                            } else {
                                str2 = "notification";
                            }
                            widget = str2;
                        } else {
                            str = "";
                            if (!block && checkNotifyEvents(callerPackage)) {
                                widget = "notifyevent";
                            }
                        }
                        String topActivity = topcomp == null ? str : topcomp.flattenToString();
                        if (!block && !screenLock2) {
                            screenLock = screenLock2;
                            if (VivoPermissionUtils.OS_PKG.equals(topPkg) || "notification".equals(widget) || WidgetList.LIST_NAME.equals(widget) || "com.android.systemui/com.android.systemui.chooser.ChooserActivity".equals(topActivity)) {
                                return;
                            }
                        } else {
                            screenLock = screenLock2;
                        }
                        if (startReason != null) {
                            startReason2 = startReason;
                        } else {
                            startReason2 = callPid == -2 ? "moveTaskToFront" : callPid == -1 ? "pendingIntentRecord" : "startActivityAsUser";
                        }
                        String widget2 = widget;
                        boolean screenLock3 = screenLock;
                        String startReason3 = startReason2;
                        VivoBgDataManager.BgStartRecord bsr = new VivoBgDataManager.BgStartRecord(callerPackage, calledPkg, bringUpActivity, callUid, realCallUid, topPkg, startReason3, widget2, screenLock3, block, reason, VivoFirewall.TYPE_ACTIVITY, 1);
                        this.mVivoBgDataManager.reportBgStartEvent(bsr);
                        log("bgStartActivityEvent, callerPackage:" + callerPackage + " calledPkg:" + calledPkg + " calledActivity:" + bringUpActivity + " callPid:" + callPid + " callUid:" + callUid + " realCallUid:" + realCallUid + " topPkg:" + topPkg + " startReason:" + startReason3 + " widget:" + widget2 + " screenLock:" + screenLock3 + " block:" + block + " reason:" + reason);
                        if (!block && SystemClock.uptimeMillis() - this.mLastSendBgNotifyTime > VivoBackupCommonUtil.RETRY_BIND_INTERVAL && !isSystemApp && !"VivoDisplay".equals(reason)) {
                            this.mLastSendBgNotifyTime = SystemClock.uptimeMillis();
                            final Bundle bundle = new Bundle();
                            bundle.putString("callerPkg", callerPackage);
                            bundle.putString("calledPkg", calledPkg);
                            bundle.putString("calledActivity", bringUpActivity);
                            bundle.putString("allowReason", reason);
                            bundle.putString("topPkg", topPkg);
                            bundle.putString(WidgetList.LIST_NAME, widget2);
                            this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.am.firewall.VivoBackgroundActivityController.6
                                @Override // java.lang.Runnable
                                public void run() {
                                    VivoBackgroundActivityController.this.notifyBgActivityStart(bundle);
                                }
                            }, 50L);
                        }
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void log(String info) {
        VSlog.d(TAG, info);
    }

    private static class EventRecord {
        int eventType;
        String packageName;
        long time = System.currentTimeMillis();

        EventRecord(int type, String packageName) {
            this.eventType = type;
            this.packageName = packageName;
        }
    }

    private boolean appBgStartRuleCheck(String callingPackage, ComponentInfo bringupSide) {
        Integer bgSwitch = this.mWhitePackageMap.get(callingPackage);
        String calledPkg = bringupSide == null ? "null" : bringupSide.packageName;
        if (this.mFloatWindowSwitch && this.mFloatWindowWhiteSet.contains(callingPackage)) {
            log("float window white list");
            return true;
        }
        if (this.mBgActivitySwitch && bgSwitch != null && bgSwitch.intValue() == 0) {
            log("bg activity white list");
            return true;
        }
        if (this.mSecureBlackAppSet.contains(callingPackage) || this.mSecureBlackAppSet.contains(calledPkg)) {
            if (this.mSystemStartSwitch && ((!this.mSystemBlackAppSet.contains(callingPackage) && isSystemPackage(callingPackage)) || (!this.mSystemBlackAppSet.contains(calledPkg) && isSystemPackage(calledPkg)))) {
                log("system app start");
                return true;
            }
            log("in secure app black list");
            return false;
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getFloatWindowWhiteList() {
        boolean moveToNext;
        log("getFloatWindowWhiteList START");
        try {
            Cursor cursor = this.mContext.getContentResolver().query(ContentProvider.maybeAddUserId(FLOAT_WINDOW_LIST_URI, ActivityManager.getCurrentUser()), new String[]{"pkgname"}, "currentmode=0", null, null);
            if (cursor != null) {
                try {
                    boolean moveToNext2 = cursor.moveToFirst();
                    this.mFloatWindowWhiteSet.clear();
                    if (moveToNext2) {
                        do {
                            this.mFloatWindowWhiteSet.add(cursor.getString(0));
                            moveToNext = cursor.moveToNext();
                        } while (moveToNext);
                    }
                } finally {
                }
            }
            if (cursor != null) {
                cursor.close();
            }
        } catch (Exception e) {
            log("query floatwindow e " + e.toString());
        }
        log("query floatwindow result is " + this.mFloatWindowWhiteSet);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getBlackAppListFromSecureCenter() {
        try {
            Uri secureUri = ContentProvider.maybeAddUserId(SECURE_BLACK_APP_QUERY_URI, ActivityManager.getCurrentUser());
            Bundle bundle = this.mContext.getContentResolver().call(secureUri, "method_get_app_forbidden_list", (String) null, (Bundle) null);
            ArrayList<String> appBlackList = bundle != null ? bundle.getStringArrayList("app_forbidden_list") : null;
            if (appBlackList != null) {
                this.mSecureBlackAppSet.clear();
                this.mSecureBlackAppSet.addAll(appBlackList);
            }
            log("query secure black app result is " + appBlackList);
        } catch (Exception e) {
            log("query secure black app e " + e.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getControlAppListFromSafeCenter() {
        try {
            Uri secureUri = ContentProvider.maybeAddUserId(SECURE_CONTROL_APP_QUERY_URI, ActivityManager.getCurrentUser());
            Bundle bundle = this.mContext.getContentResolver().call(secureUri, "method_get_app_forbidden_control_list", (String) null, (Bundle) null);
            ArrayList<String> appControlList = bundle != null ? bundle.getStringArrayList("app_forbidden_control_list") : null;
            if (appControlList != null) {
                this.mSecureControlAppSet.clear();
                this.mSecureControlAppSet.addAll(appControlList);
            }
            log("query secure control app result is " + appControlList);
        } catch (Exception e) {
            log("query secure control app e " + e.toString());
        }
    }

    private void addBgComponentWhiteList(ArrayList<String> list) {
        if (list.size() == 0) {
            list.add("com.tencent.qqmusic/com.tencent.qqmusic.business.lockscreennew.LockScreenActivity");
            list.add("com.netease.cloudmusic/com.netease.cloudmusic.activity.LockScreenActivity");
            list.add("com.ximalaya.ting.android/com.ximalaya.ting.android.host.activity.LockScreenActivity");
            list.add("com.gotokeep.keep/com.gotokeep.keep.rt.business.screenlock.activity.OutdoorScreenLockActivity");
            list.add("com.taobao.taobao/com.taobao.taolive.sdk.permisson.PermissionActivity");
            list.add("com.kugou.android.lite/com.kugou.android.app.lockscreen.LockScreenActivity");
            list.add("com.tencent.karaoke/com.tencent.karaoke.module.lockscreen.LockScreenActivity");
            list.add("com.netease.cloudmusic/com.netease.cloudmusic.activity.RedirectActivity");
            list.add("com.sdu.didi.psnger/com.didi.onecar.component.lockscreen.newstyle.view.NewLockScreenActivity");
            list.add("com.xtc.watch/com.xtc.watch.MainActivity");
            list.add("com.baidu.carlife/com.baidu.carlife.CarlifeActivity");
            list.add("com.tencent.mobileqq/com.tencent.av.ui.VChatActivity");
            list.add("com.tencent.mobileqq/com.tencent.av.ui.VideoInviteActivity");
            list.add("com.tencent.mm/com.tencent.mm.plugin.voip.ui.VideoActivity");
            list.add("cn.com.omronhealthcare.omronplus.vivo/cn.com.omronhealthcare.omronplus.vivo.ui.activity.FastBindActivity");
        }
        list.add("com.tencent.mobileqq/com.tencent.av.ui.VideoInviteFull");
        list.add("com.tencent.mobileqq/com.tencent.av.ui.MultiIncomingCallsActivity");
        list.add("com.tencent.mobileqq/com.tencent.av.gaudio.GaInviteDialogActivity");
        list.add("com.tencent.mobileqq/com.tencent.av.gaudio.GaInviteLockActivity");
        list.add("com.tencent.mm/com.tencent.mm.plugin.multitalk.ui.MultiTalkMainUI");
    }
}
