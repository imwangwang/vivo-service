package com.android.server.location;

import android.app.ActivityManager;
import android.app.ActivityManagerNative;
import android.app.IVivoProcessObserver;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.TaskStackBuilder;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import com.android.internal.content.PackageMonitor;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.location.VivoLocConf;
import com.vivo.common.utils.VLog;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class VivoMockLocationRecoveryNotify {
    private static final String ACTION_DEBUG_DUMP = "com.android.server.VivoMockLocationNotifyRecovery.debug.dump";
    private static final String ACTION_DEBUG_SET_MODE = "com.android.server.VivoMockLocationNotifyRecovery.debug.setMode";
    private static final String ACTION_STOP_MOCKING = "vivo.intent.action.STOP_MOCK_LOCATION";
    private static final int MOCK_LOC_NOTIFY_ID = 51250264;
    private static final int MODE_DEFAULT = 1;
    private static final int MODE_DO_NOTHING = 0;
    private static final int MODE_NOTIFY = 2;
    private static final int MODE_REMOVE_IMPLICITLY = 1;
    public static final int MSG_ADD_TEST_PROVIDER = 4;
    public static final int MSG_PKG_REMOVED = 2;
    public static final int MSG_POP_NOTIFICATION = 0;
    public static final int MSG_PROCESS_DIED = 1;
    public static final int MSG_SET_MODE = 3;
    public static final int MSG_STOP_MOCKING = 5;
    private static final String NOTIFICATION_CHANNEL_ID = "vivo_mock_location_recovery_notify_channel_id";
    private static final int RECOVERY_NOTIFY_ID = 51250264;
    private static final String SETTING_MOCK_LOCATION_RECOVERY_MODE = "setting_mock_location_recovery_mode";
    private static Context mContext;
    private VivoLocationManagerServiceCallback mCallback;
    private MockLocationNotifyHandler mMockLocationNotifyHandler;
    private Notification.Builder mNotificationBuilder;
    private NotificationManager mNotificationManager;
    private Resources mResources;
    private BroadcastReceiver mVivoBroadcastReceiver;
    private IntentFilter mVivoIntentFilter;
    public static boolean DBG = true;
    private static String TAG = VivoLocConf.MOCK_LOCATION_RECOVERY_NOTIFY;
    private Set<PackageProvider> runningLocationManagerApps = new HashSet();
    private ArrayList<Integer> mNotifications = new ArrayList<>();
    private volatile boolean mIsMocking = false;
    private boolean mNotifyEnabled = true;
    private final Object mLock = new Object();
    private int mMode = 1;
    private IVivoProcessObserver mVivoProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.android.server.location.VivoMockLocationRecoveryNotify.1
        public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
        }

        public void onProcessDied(int pid, int uid, String packageName, String processName) {
            Message msg = VivoMockLocationRecoveryNotify.this.mMockLocationNotifyHandler.obtainMessage(1);
            msg.arg1 = pid;
            msg.arg2 = uid;
            msg.obj = packageName;
            VivoMockLocationRecoveryNotify.this.mMockLocationNotifyHandler.sendMessage(msg);
        }

        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
        }
    };
    private final PackageMonitor mPackageMonitor = new PackageMonitor() { // from class: com.android.server.location.VivoMockLocationRecoveryNotify.2
        public void onPackageUpdateFinished(String packageName, int uid) {
        }

        public void onPackageAdded(String packageName, int uid) {
        }

        public void onPackageRemoved(String packageName, int uid) {
            if (VivoMockLocationRecoveryNotify.DBG) {
                VLog.d(VivoMockLocationRecoveryNotify.TAG, "onPackageRemoved " + packageName);
            }
            try {
                Message msg = VivoMockLocationRecoveryNotify.this.mMockLocationNotifyHandler.obtainMessage(2, packageName);
                VivoMockLocationRecoveryNotify.this.mMockLocationNotifyHandler.sendMessage(msg);
            } catch (Exception e) {
                VLog.e(VivoMockLocationRecoveryNotify.TAG, Log.getStackTraceString(e));
            }
        }

        public boolean onPackageChanged(String packageName, int uid, String[] components) {
            return super.onPackageChanged(packageName, uid, components);
        }
    };

    public VivoMockLocationRecoveryNotify(Context context) {
        mContext = context;
        this.mCallback = VivoLocationManagerServiceCallback.getInstance();
        VivoLocConf conf = VivoLocConf.getInstance();
        conf.registerListener(VivoLocConf.MOCK_LOCATION_RECOVERY_NOTIFY, new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.VivoMockLocationRecoveryNotify$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) {
                this.f$0.updateVivoMockLocationRecoveryNotifyApp(contentValuesList);
            }
        });
        this.mNotificationManager = (NotificationManager) mContext.getSystemService("notification");
        this.mResources = mContext.getResources();
        this.mMockLocationNotifyHandler = new MockLocationNotifyHandler(VivoLocThread.getInstance().getLocationServiceLooper());
        setupVivoReceiver();
        registerProcessObserver();
        this.mPackageMonitor.register(mContext, (Looper) null, UserHandle.ALL, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVivoMockLocationRecoveryNotifyApp(ContentValuesList list) {
        if (DBG) {
            VLog.d(TAG, "updateVivoMockLocationRecoveryNotifyApp start");
        }
        if (list == null) {
            return;
        }
        int mode = Integer.valueOf(list.getValue("mode")).intValue();
        if (mode == -1) {
            mode = 1;
            if (DBG) {
                VLog.e(TAG, "failed to load mode from configuration (mode: -1)");
            }
        }
        this.mMode = mode;
        if (DBG) {
            dumpState();
            VLog.d(TAG, "updateVivoLocationNotifyApp end");
        }
    }

    private boolean isLocationEnabled() {
        return Settings.Secure.getInt(mContext.getContentResolver(), "location_mode", 3) != 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public PackageProvider isContainPackageInfo(String pk) {
        if (pk != null && !pk.equals("") && !this.runningLocationManagerApps.isEmpty()) {
            for (PackageProvider currPk : this.runningLocationManagerApps) {
                if (currPk.packageName.equals(pk)) {
                    return currPk;
                }
            }
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean hasMockProvider() {
        List<String> providers = this.mCallback.getProviders();
        for (String curr : providers) {
            if (this.mCallback.isMock(curr)) {
                return true;
            }
        }
        return false;
    }

    public void addTestProviderNotify(String pk, String provider) {
        if (DBG) {
            VLog.d(TAG, "addTestProviderNotify  " + pk + "  " + provider);
        }
        PackageProvider packageProvider = isContainPackageInfo(pk);
        if (packageProvider != null) {
            packageProvider.addProvider(provider);
            return;
        }
        PackageProvider packageProvider2 = new PackageProvider(pk);
        packageProvider2.addProvider(provider);
        this.runningLocationManagerApps.add(packageProvider2);
        if (this.mMode == 2) {
            this.mMockLocationNotifyHandler.sendEmptyMessage(0);
        }
        if ("android.accessmicrophoneapplocationprovider".equals(pk)) {
            VLog.d(TAG, "skip pop notification when cts mock");
            return;
        }
        Message msg = this.mMockLocationNotifyHandler.obtainMessage(4);
        Bundle data = new Bundle();
        data.putString("appName", getAppNameByPackageName(pk));
        msg.setData(data);
        this.mMockLocationNotifyHandler.sendMessage(msg);
    }

    public void removeTestProviderNotify(String pk, String provider) {
        if (DBG) {
            VLog.d(TAG, "removeTestProviderNotify  " + pk + "  " + provider);
        }
        PackageProvider packageProvider = isContainPackageInfo(pk);
        if (packageProvider != null) {
            if (DBG) {
                VLog.d(TAG, "packageProvider not null");
            }
            packageProvider.removeProvider(provider);
            if (!packageProvider.hasProvider()) {
                if (DBG) {
                    VLog.d(TAG, "there are no mock providers");
                }
                this.runningLocationManagerApps.remove(packageProvider);
                if (this.runningLocationManagerApps.isEmpty()) {
                    this.mMockLocationNotifyHandler.sendEmptyMessage(5);
                }
            }
        }
        this.mIsMocking = false;
    }

    public void setTestProviderNotify() {
        this.mIsMocking = true;
    }

    public boolean isEnableVivoMockLocationRecoveryNotify() {
        return this.mMode != 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String getPackageName(int pid, int uid) {
        try {
            String pk = mContext.getPackageManager().getNameForUid(uid);
            return pk;
        } catch (Exception e) {
            VLog.e(TAG, Log.getStackTraceString(e));
            return "";
        }
    }

    private static String getAppNameByPackageName(String pk) {
        if (pk.equals("android.uid.system:1000")) {
            VLog.d(TAG, "getAppNameByPackageName  android.uid.system : null");
            return "";
        }
        if (DBG) {
            VLog.d(TAG, "getAppNameByPackageName  " + pk);
        }
        try {
            PackageManager packageManager = mContext.getPackageManager();
            CharSequence appName = packageManager.getApplicationLabel(packageManager.getApplicationInfo(pk, 128));
            VLog.d(TAG, "getAppNameByPackageName  " + pk + " : " + ((Object) appName));
            return new StringBuilder().append(appName).toString();
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    public static boolean isAppDied(String pk) throws PackageManager.NameNotFoundException {
        boolean died = true;
        if (pk.equals("android.uid.system:1000")) {
            return false;
        }
        try {
            ApplicationInfo applicationInfo = mContext.getPackageManager().getApplicationInfo(pk, 1);
            ActivityManager mActivityManager = (ActivityManager) mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
            List<ActivityManager.RunningAppProcessInfo> runTasks = mActivityManager.getRunningAppProcesses();
            Iterator<ActivityManager.RunningAppProcessInfo> it = runTasks.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                ActivityManager.RunningAppProcessInfo runAppInfo = it.next();
                if (applicationInfo.uid == runAppInfo.uid) {
                    died = false;
                    break;
                }
            }
        } catch (Exception e) {
        }
        if (DBG) {
            VLog.d(TAG, "isAppDied " + pk + ", died :" + died);
        }
        return died;
    }

    private void setupVivoReceiver() {
        this.mVivoBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.location.VivoMockLocationRecoveryNotify.3
            /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
            /* JADX WARN: Removed duplicated region for block: B:9:0x002e  */
            @Override // android.content.BroadcastReceiver
            /*
                Code decompiled incorrectly, please refer to instructions dump.
                To view partially-correct code enable 'Show inconsistent code' option in preferences
            */
            public void onReceive(android.content.Context r5, android.content.Intent r6) {
                /*
                    r4 = this;
                    java.lang.String r0 = r6.getAction()     // Catch: java.lang.Exception -> L6d
                    boolean r1 = com.android.server.location.VivoMockLocationRecoveryNotify.DBG     // Catch: java.lang.Exception -> L6d
                    if (r1 == 0) goto L23
                    java.lang.String r1 = com.android.server.location.VivoMockLocationRecoveryNotify.m2000$$Nest$sfgetTAG()     // Catch: java.lang.Exception -> L6d
                    java.lang.StringBuilder r2 = new java.lang.StringBuilder     // Catch: java.lang.Exception -> L6d
                    r2.<init>()     // Catch: java.lang.Exception -> L6d
                    java.lang.String r3 = "setupVivoReceiver action:"
                    java.lang.StringBuilder r2 = r2.append(r3)     // Catch: java.lang.Exception -> L6d
                    java.lang.StringBuilder r2 = r2.append(r0)     // Catch: java.lang.Exception -> L6d
                    java.lang.String r2 = r2.toString()     // Catch: java.lang.Exception -> L6d
                    com.vivo.common.utils.VLog.d(r1, r2)     // Catch: java.lang.Exception -> L6d
                L23:
                    if (r0 != 0) goto L26
                    return
                L26:
                    int r1 = r0.hashCode()     // Catch: java.lang.Exception -> L6d
                    r2 = 0
                    switch(r1) {
                        case -964851659: goto L43;
                        case -357307292: goto L39;
                        case 1472108309: goto L2f;
                        default: goto L2e;
                    }     // Catch: java.lang.Exception -> L6d
                L2e:
                    goto L4e
                L2f:
                    java.lang.String r1 = "com.android.server.VivoMockLocationNotifyRecovery.debug.dump"
                    boolean r1 = r0.equals(r1)     // Catch: java.lang.Exception -> L6d
                    if (r1 == 0) goto L2e
                    r1 = r2
                    goto L4f
                L39:
                    java.lang.String r1 = "com.android.server.VivoMockLocationNotifyRecovery.debug.setMode"
                    boolean r1 = r0.equals(r1)     // Catch: java.lang.Exception -> L6d
                    if (r1 == 0) goto L2e
                    r1 = 1
                    goto L4f
                L43:
                    java.lang.String r1 = "vivo.intent.action.STOP_MOCK_LOCATION"
                    boolean r1 = r0.equals(r1)     // Catch: java.lang.Exception -> L6d
                    if (r1 == 0) goto L2e
                    r1 = 2
                    goto L4f
                L4e:
                    r1 = -1
                L4f:
                    switch(r1) {
                        case 0: goto L66;
                        case 1: goto L5e;
                        case 2: goto L53;
                        default: goto L52;
                    }     // Catch: java.lang.Exception -> L6d
                L52:
                    goto L6c
                L53:
                    com.android.server.location.VivoMockLocationRecoveryNotify r1 = com.android.server.location.VivoMockLocationRecoveryNotify.this     // Catch: java.lang.Exception -> L6d
                    com.android.server.location.VivoMockLocationRecoveryNotify$MockLocationNotifyHandler r1 = com.android.server.location.VivoMockLocationRecoveryNotify.m1982$$Nest$fgetmMockLocationNotifyHandler(r1)     // Catch: java.lang.Exception -> L6d
                    r2 = 5
                    r1.sendEmptyMessage(r2)     // Catch: java.lang.Exception -> L6d
                    goto L6c
                L5e:
                    java.lang.String r1 = "setting_mock_location_recovery_mode"
                    r3 = 3
                    r4.repostBroadcastMessage(r3, r6, r1, r2)     // Catch: java.lang.Exception -> L6d
                    goto L6c
                L66:
                    com.android.server.location.VivoMockLocationRecoveryNotify r1 = com.android.server.location.VivoMockLocationRecoveryNotify.this     // Catch: java.lang.Exception -> L6d
                    com.android.server.location.VivoMockLocationRecoveryNotify.m1997$$Nest$mdumpState(r1)     // Catch: java.lang.Exception -> L6d
                L6c:
                    goto L79
                L6d:
                    r0 = move-exception
                    java.lang.String r1 = com.android.server.location.VivoMockLocationRecoveryNotify.m2000$$Nest$sfgetTAG()
                    java.lang.String r2 = android.util.Log.getStackTraceString(r0)
                    com.vivo.common.utils.VLog.e(r1, r2)
                L79:
                    return
                */
                throw new UnsupportedOperationException("Method not decompiled: com.android.server.location.VivoMockLocationRecoveryNotify.AnonymousClass3.onReceive(android.content.Context, android.content.Intent):void");
            }

            private void repostBroadcastMessage(int what, Intent intent, String key, int type) {
                Message msg = null;
                switch (type) {
                    case 0:
                        int intVal = ((Integer) intent.getExtra(key, -1)).intValue();
                        msg = VivoMockLocationRecoveryNotify.this.mMockLocationNotifyHandler.obtainMessage(what, Integer.valueOf(intVal));
                        break;
                    case 1:
                        boolean boolVal = ((Boolean) intent.getExtra(key, true)).booleanValue();
                        msg = VivoMockLocationRecoveryNotify.this.mMockLocationNotifyHandler.obtainMessage(what, Boolean.valueOf(boolVal));
                        break;
                }
                if (msg == null) {
                    return;
                }
                VivoMockLocationRecoveryNotify.this.mMockLocationNotifyHandler.sendMessage(msg);
            }
        };
        this.mMockLocationNotifyHandler.post(new Runnable() { // from class: com.android.server.location.VivoMockLocationRecoveryNotify.4
            @Override // java.lang.Runnable
            public void run() {
                VivoMockLocationRecoveryNotify.this.mVivoIntentFilter = new IntentFilter();
                VivoMockLocationRecoveryNotify.this.mVivoIntentFilter.addAction(VivoMockLocationRecoveryNotify.ACTION_DEBUG_DUMP);
                VivoMockLocationRecoveryNotify.this.mVivoIntentFilter.addAction(VivoMockLocationRecoveryNotify.ACTION_DEBUG_SET_MODE);
                VivoMockLocationRecoveryNotify.this.mVivoIntentFilter.addAction(VivoMockLocationRecoveryNotify.ACTION_STOP_MOCKING);
                VivoMockLocationRecoveryNotify.mContext.registerReceiver(VivoMockLocationRecoveryNotify.this.mVivoBroadcastReceiver, VivoMockLocationRecoveryNotify.this.mVivoIntentFilter, 2);
            }
        });
    }

    public void registerProcessObserver() {
        try {
            if (DBG) {
                VLog.d(TAG, "registerProcessObserver");
            }
            ActivityManagerNative.getDefault().registerVivoProcessObserver(this.mVivoProcessObserver, 4);
        } catch (Exception e) {
            VLog.e(TAG, "error registerProcessObserver " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dumpState() {
        try {
            VLog.d(TAG, "-------------------------dumpState begin-------------------------");
            VLog.d(TAG, "mMode: " + this.mMode);
            VLog.d(TAG, "mNotifyEnabled: " + this.mNotifyEnabled);
            VLog.d(TAG, "mIsMocking: " + this.mIsMocking);
            VLog.d(TAG, "-------------------------dumpState end---------------------------");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void enableVerboseLogging(int verbose) {
        DBG = verbose > 0;
    }

    private class PackageProvider {
        private String packageName;
        private Set<String> providers = new CopyOnWriteArraySet();

        public PackageProvider(String pk) {
            this.packageName = pk;
        }

        public String getPackageName() {
            return this.packageName;
        }

        public boolean hasProvider() {
            return !this.providers.isEmpty();
        }

        public void addProvider(String provider) {
            this.providers.add(provider);
        }

        public void removeProvider(String provider) {
            this.providers.remove(provider);
        }
    }

    private class MockLocationNotifyHandler extends Handler {
        public MockLocationNotifyHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            if (VivoMockLocationRecoveryNotify.DBG) {
                VLog.d(VivoMockLocationRecoveryNotify.TAG, "handleMessage " + msg.what);
            }
            try {
                switch (msg.what) {
                    case 0:
                        handlePopNotification(msg);
                        break;
                    case 1:
                        handleProcessDied(msg);
                        break;
                    case 2:
                        handlePackageRemoved(msg);
                        break;
                    case 3:
                        handleSetMode(msg);
                        break;
                    case 4:
                        handleAddTestProvider(msg);
                        break;
                    case 5:
                        handleStopMocking(msg);
                        break;
                }
            } catch (Exception e) {
                VLog.e(VivoMockLocationRecoveryNotify.TAG, Log.getStackTraceString(e));
            }
        }

        private void handlePopNotification(Message msg) throws Resources.NotFoundException, NumberFormatException {
            if (VivoMockLocationRecoveryNotify.DBG) {
                VivoMockLocationRecoveryNotify.this.dumpState();
            }
            if (VivoMockLocationRecoveryNotify.this.mNotifyEnabled && VivoMockLocationRecoveryNotify.this.mMode == 2) {
                setRecoverNotificationVisible();
            }
            VivoMockLocationRecoveryNotify.this.mNotifyEnabled = false;
        }

        private void handleProcessDied(Message msg) {
            String appName = (String) msg.obj;
            if (TextUtils.isEmpty(appName)) {
                appName = VivoMockLocationRecoveryNotify.getPackageName(msg.arg1, msg.arg2);
            }
            if (appName == null || appName.equals("")) {
                return;
            }
            whenDiedOrRemoved(appName, true);
        }

        private void handlePackageRemoved(Message msg) {
            String appName = (String) msg.obj;
            if (appName == null || appName.equals("")) {
                return;
            }
            whenDiedOrRemoved(appName, false);
        }

        private void whenDiedOrRemoved(String appName, boolean isDied) {
            PackageProvider packageProvider = VivoMockLocationRecoveryNotify.this.isContainPackageInfo(appName);
            if ((!isDied || (packageProvider != null && VivoMockLocationRecoveryNotify.isAppDied(appName))) && packageProvider != null) {
                synchronized (VivoMockLocationRecoveryNotify.this.runningLocationManagerApps) {
                    VivoMockLocationRecoveryNotify.this.runningLocationManagerApps.remove(packageProvider);
                    if (VivoMockLocationRecoveryNotify.DBG) {
                        VLog.d(VivoMockLocationRecoveryNotify.TAG, String.format("%s  %s  mMode: %d", isDied ? "MSG_PROCESS_DIED " : "MSG_PKG_REMOVED ", appName, Integer.valueOf(VivoMockLocationRecoveryNotify.this.mMode)));
                    }
                    VivoMockLocationRecoveryNotify.this.mNotifyEnabled = true;
                    VivoMockLocationRecoveryNotify.this.mIsMocking = false;
                    if ((VivoMockLocationRecoveryNotify.this.mMode == 1 || VivoMockLocationRecoveryNotify.this.mMode == 2) && VivoMockLocationRecoveryNotify.this.hasMockProvider()) {
                        if (VivoMockLocationRecoveryNotify.DBG) {
                            VLog.d(VivoMockLocationRecoveryNotify.TAG, "has mock provider");
                        }
                        if (!VivoMockLocationRecoveryNotify.this.runningLocationManagerApps.isEmpty()) {
                            if (VivoMockLocationRecoveryNotify.DBG) {
                                VLog.d(VivoMockLocationRecoveryNotify.TAG, "has running mock location APP, mIsMocking: " + VivoMockLocationRecoveryNotify.this.mIsMocking);
                            }
                            if (!VivoMockLocationRecoveryNotify.this.mIsMocking) {
                                removeTestProvider();
                            }
                        } else {
                            removeTestProvider();
                        }
                    }
                }
            }
        }

        private void handleSetMode(Message msg) {
            if (VivoMockLocationRecoveryNotify.DBG) {
                cancelNotification();
                int mode = ((Integer) msg.obj).intValue();
                if (mode != 0 && mode != 1 && mode != 2) {
                    return;
                }
                VivoMockLocationRecoveryNotify.this.mMode = mode;
                VLog.d(VivoMockLocationRecoveryNotify.TAG, "SETTING_MOCK_LOCATION_RECOVERY_MODE: " + VivoMockLocationRecoveryNotify.this.mMode);
            }
        }

        private void handleAddTestProvider(Message msg) throws Resources.NotFoundException, NumberFormatException {
            setMockLocNotificationVisible(msg.getData().getString("appName"));
        }

        private void handleStopMocking(Message msg) {
            if (VivoMockLocationRecoveryNotify.this.runningLocationManagerApps != null && !VivoMockLocationRecoveryNotify.this.runningLocationManagerApps.isEmpty()) {
                try {
                    ActivityManager am = (ActivityManager) VivoMockLocationRecoveryNotify.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
                    if (am != null) {
                        synchronized (VivoMockLocationRecoveryNotify.this.mLock) {
                            for (PackageProvider currpp : VivoMockLocationRecoveryNotify.this.runningLocationManagerApps) {
                                am.forceStopPackage(currpp.packageName);
                                VLog.d(VivoMockLocationRecoveryNotify.TAG, "handleStopMocking: kill " + currpp.packageName);
                            }
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                removeTestProvider();
                if (VivoMockLocationRecoveryNotify.DBG) {
                    VLog.d(VivoMockLocationRecoveryNotify.TAG, "handleStopMocking");
                }
            }
            if (VivoMockLocationRecoveryNotify.this.runningLocationManagerApps.isEmpty()) {
                cancelNotification();
                VLog.d(VivoMockLocationRecoveryNotify.TAG, "handleStopMocking: cancelNotification");
            }
        }

        private void removeTestProvider() {
            try {
                List<String> providers = VivoMockLocationRecoveryNotify.this.mCallback.getProviders();
                if (providers != null) {
                    for (String curr : providers) {
                        VLog.d(VivoMockLocationRecoveryNotify.TAG, "removeTestProvider: " + curr + "  isMock: " + VivoMockLocationRecoveryNotify.this.mCallback.isMock(curr));
                        if (VivoMockLocationRecoveryNotify.this.mCallback.isMock(curr)) {
                            VivoMockLocationRecoveryNotify.this.mCallback.removeTestProvider(curr, VivoMockLocationRecoveryNotify.TAG);
                        }
                    }
                    VivoMockLocationRecoveryNotify.this.runningLocationManagerApps.clear();
                }
            } catch (Exception e) {
                VLog.e(VivoMockLocationRecoveryNotify.TAG, Log.getStackTraceString(e));
            }
            VivoMockLocationRecoveryNotify.this.mNotifyEnabled = true;
            cancelNotification();
        }

        private void setMockLocNotificationVisible(String appName) throws Resources.NotFoundException, NumberFormatException {
            int offset = 0;
            while (offset < 500) {
                String tmpStr = String.valueOf(new Date().getTime());
                offset = Integer.parseInt(tmpStr.substring(tmpStr.length() - 5));
            }
            int currNotifyId = 51250264 + offset;
            try {
                Bundle bundle = new Bundle();
                bundle.putInt("vivo.summaryIconRes", 50465611);
                NotificationChannel channel = new NotificationChannel(VivoMockLocationRecoveryNotify.NOTIFICATION_CHANNEL_ID, "vivo_mock_location_notification", 4);
                VivoMockLocationRecoveryNotify.this.mNotificationManager.createNotificationChannel(channel);
                VivoMockLocationRecoveryNotify.this.mNotificationBuilder = new Notification.Builder(VivoMockLocationRecoveryNotify.mContext, VivoMockLocationRecoveryNotify.NOTIFICATION_CHANNEL_ID).setWhen(0L).setSmallIcon(50465612).setExtras(bundle).setAutoCancel(false).setVisibility(0).setColor(VivoMockLocationRecoveryNotify.this.mResources.getColor(50856050)).setOngoing(true).setContentIntent(TaskStackBuilder.create(VivoMockLocationRecoveryNotify.mContext).addNextIntentWithParentStack(new Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS")).getPendingIntent(0, 201326592, null, UserHandle.CURRENT));
                CharSequence title = VivoMockLocationRecoveryNotify.this.mResources.getString(51249492, appName);
                CharSequence details = VivoMockLocationRecoveryNotify.this.mResources.getString(51249491);
                VLog.d(VivoMockLocationRecoveryNotify.TAG, "title: " + ((Object) title));
                VivoMockLocationRecoveryNotify.this.mNotificationBuilder.setTicker(title).setContentTitle(title).setContentText(details);
                Notification.Action stopMocking = new Notification.Action.Builder((Icon) null, VivoMockLocationRecoveryNotify.this.mResources.getText(51249871), getPrivateBroadcast(VivoMockLocationRecoveryNotify.ACTION_STOP_MOCKING)).build();
                VivoMockLocationRecoveryNotify.this.mNotificationBuilder.addAction(stopMocking);
                VivoMockLocationRecoveryNotify.this.mNotificationManager.notifyAsUser(null, currNotifyId, VivoMockLocationRecoveryNotify.this.mNotificationBuilder.build(), UserHandle.ALL);
                VivoMockLocationRecoveryNotify.this.mNotifications.add(Integer.valueOf(currNotifyId));
                if (VivoMockLocationRecoveryNotify.DBG) {
                    VLog.d(VivoMockLocationRecoveryNotify.TAG, "setMockLocNotificationVisible: " + appName);
                }
            } catch (Exception e) {
                VLog.e(VivoMockLocationRecoveryNotify.TAG, "setMockLocNotificationVisible: \n" + Log.getStackTraceString(e));
            }
        }

        private void setRecoverNotificationVisible() throws Resources.NotFoundException, NumberFormatException {
            int offset = 0;
            while (offset < 500) {
                String tmpStr = String.valueOf(new Date().getTime());
                offset = Integer.parseInt(tmpStr.substring(tmpStr.length() - 5));
            }
            int currNotifyId = offset + 51250264;
            try {
                Bundle bundle = new Bundle();
                bundle.putInt("vivo.summaryIconRes", 50465611);
                NotificationChannel channel = new NotificationChannel(VivoMockLocationRecoveryNotify.NOTIFICATION_CHANNEL_ID, "vivo_mock_location_recovery_notification", 4);
                VivoMockLocationRecoveryNotify.this.mNotificationManager.createNotificationChannel(channel);
                VivoMockLocationRecoveryNotify.this.mNotificationBuilder = new Notification.Builder(VivoMockLocationRecoveryNotify.mContext, VivoMockLocationRecoveryNotify.NOTIFICATION_CHANNEL_ID).setWhen(0L).setSmallIcon(50465612).setExtras(bundle).setAutoCancel(false).setVisibility(0).setColor(VivoMockLocationRecoveryNotify.this.mResources.getColor(50856050)).setContentIntent(TaskStackBuilder.create(VivoMockLocationRecoveryNotify.mContext).addNextIntentWithParentStack(new Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS")).getPendingIntent(0, 201326592, null, UserHandle.CURRENT));
                CharSequence title = VivoMockLocationRecoveryNotify.this.mResources.getText(51250264);
                CharSequence details = VivoMockLocationRecoveryNotify.this.mResources.getText(51250263);
                VivoMockLocationRecoveryNotify.this.mNotificationBuilder.setTicker(title).setContentTitle(title).setStyle(new Notification.BigTextStyle().bigText(details));
                VivoMockLocationRecoveryNotify.this.mNotificationManager.notifyAsUser(null, currNotifyId, VivoMockLocationRecoveryNotify.this.mNotificationBuilder.build(), UserHandle.ALL);
                VivoMockLocationRecoveryNotify.this.mNotifications.add(Integer.valueOf(currNotifyId));
                if (VivoMockLocationRecoveryNotify.DBG) {
                    VLog.d(VivoMockLocationRecoveryNotify.TAG, "setRecoverNotificationVisible");
                }
            } catch (Exception e) {
                VLog.e(VivoMockLocationRecoveryNotify.TAG, "setRecoverNotificationVisible: \n" + Log.getStackTraceString(e));
            }
        }

        private PendingIntent getPrivateBroadcast(String action) {
            Intent intent = new Intent(action).setPackage(VivoPermissionUtils.OS_PKG);
            return PendingIntent.getBroadcast(VivoMockLocationRecoveryNotify.mContext, 0, intent, 201326592);
        }

        private void cancelNotification() {
            if (VivoMockLocationRecoveryNotify.DBG) {
                VLog.d(VivoMockLocationRecoveryNotify.TAG, "cancelNotification");
            }
            Iterator it = VivoMockLocationRecoveryNotify.this.mNotifications.iterator();
            while (it.hasNext()) {
                int currNotifyId = ((Integer) it.next()).intValue();
                VivoMockLocationRecoveryNotify.this.mNotificationManager.cancelAsUser(null, currNotifyId, UserHandle.ALL);
            }
            VivoMockLocationRecoveryNotify.this.mNotifications.clear();
        }
    }
}
