package com.vivo.services.security.server;

import android.R;
import android.app.ActivityManager;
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
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.hardware.SensorPrivacyManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Process;
import android.os.SystemClock;
import android.os.UserHandle;
import android.provider.Settings;
import com.android.server.LocalServices;
import com.android.server.accessibility.VivoAccessibilityNotificationManagerImpl;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.android.server.pm.UserManagerInternal;
import com.vivo.services.rms.ProcessList;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;
import vivo.app.security.IVivoSensorPrivacyService;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoSensorPrivacyService extends IVivoSensorPrivacyService.Stub {
    public static final int CAMERA_AND_MICROPHONE = 4;
    private static final int NOTIFY_SP_CAMERA = 51249678;
    private static final int NOTIFY_SP_CAMERA_CHANNEL = 51249676;
    private static final int NOTIFY_SP_CAMERA_MIC = 51249675;
    private static final int NOTIFY_SP_CAMERA_MIC_CHANNEL = 51249673;
    private static final int NOTIFY_SP_CAMERA_MIC_SUMMARY = 51249674;
    private static final int NOTIFY_SP_CAMERA_SUMMARY = 51249677;
    private static final int NOTIFY_SP_MIC = 51249682;
    private static final int NOTIFY_SP_MIC_CHANNEL = 51249680;
    private static final int NOTIFY_SP_MIC_SUMMARY = 51249681;
    private static final int NOTIFY_SP_STEALTH = 51249687;
    private static final int NOTIFY_SP_STEALTH_CHANNEL = 51249685;
    private static final int NOTIFY_SP_STEALTH_SUMMARY = 51249686;
    private static final String SENSOR_PRIVACY_CAMERA = "sensor_privacy_camera";
    private static final String SENSOR_PRIVACY_CAMERA_AND_MICROPHONE = "sensor_privacy_camera_and_microphone";
    private static final String SENSOR_PRIVACY_MICROPHONE = "sensor_privacy_microphone";
    private static final String SENSOR_PRIVACY_STEALTH = "sensor_privacy_stealth";
    private static final String STATUS_OFF = "0";
    private static final String STATUS_ON = "1";
    public static final int STEALTHMODE = 3;
    private static final String TAG = "VSPS";
    private static final String UNDERLINE = "_";
    private static Handler mVivoSensorHandler;
    private boolean isSOSOngoing;
    private boolean isSOSStealthModeChange;
    private NotificationChannel mChannel;
    private ContentResolver mContentResolver;
    private ConcurrentHashMap<Integer, SensorPrivacyManager.OnSensorPrivacyChangedListener> mListenerMap;
    private boolean mLocationModeOn;
    private NotificationManager mNotificationManager;
    private ConcurrentHashMap<Integer, VivoContentObserver> mObserverMap;
    private PackageManager mPackageManager;
    private boolean mPermissionFlag;
    private Resources mResources;
    private ConcurrentHashMap<Integer, Boolean> mSealthModeFlagMap;
    private SensorPrivacyManager mSensorPrivacyManager;
    private Notification.Builder mSensorPrivacyNotificationBuilder;
    private long mStartTime;
    private Object mStealthModeLock;
    private boolean mStealthModeOn;
    private Object mUpdateHistoryLock;
    private Object mUserLock;
    private UserManagerInternal mUserManagerInternal;
    public HandlerThread sensorPrivacyThread;
    public static boolean DEBUG = false;
    private static final Uri URI_LOCATION_MODE = Settings.Secure.getUriFor("location_mode");
    private static final Uri URI_STEALTH_MODE = Settings.Secure.getUriFor("stealth_mode");
    private static Context mContext = null;

    public VivoSensorPrivacyService() {
        this.mStealthModeLock = new Object();
        this.mUpdateHistoryLock = new Object();
        this.mUserLock = new Object();
        this.mPermissionFlag = true;
        this.mLocationModeOn = false;
        this.mStealthModeOn = false;
        this.mListenerMap = new ConcurrentHashMap<>();
        this.mObserverMap = new ConcurrentHashMap<>();
        this.mSealthModeFlagMap = new ConcurrentHashMap<>();
        this.mChannel = null;
        this.mUserManagerInternal = null;
        this.mPackageManager = null;
        this.isSOSOngoing = false;
        this.isSOSStealthModeChange = false;
    }

    public VivoSensorPrivacyService(Context context) {
        this.mStealthModeLock = new Object();
        this.mUpdateHistoryLock = new Object();
        this.mUserLock = new Object();
        this.mPermissionFlag = true;
        this.mLocationModeOn = false;
        this.mStealthModeOn = false;
        this.mListenerMap = new ConcurrentHashMap<>();
        this.mObserverMap = new ConcurrentHashMap<>();
        this.mSealthModeFlagMap = new ConcurrentHashMap<>();
        this.mChannel = null;
        this.mUserManagerInternal = null;
        this.mPackageManager = null;
        this.isSOSOngoing = false;
        this.isSOSStealthModeChange = false;
        printfDebug("Start:VivoSensorPrivacyService");
        mContext = context;
        this.sensorPrivacyThread = new HandlerThread("VivoSensorPrivacy");
        this.sensorPrivacyThread.start();
        mVivoSensorHandler = new Handler(this.sensorPrivacyThread.getLooper());
        registerBroadcastReceiver();
        this.mSensorPrivacyManager = SensorPrivacyManager.getInstance(mContext);
        this.mContentResolver = mContext.getContentResolver();
        this.mPackageManager = mContext.getPackageManager();
        this.mStartTime = SystemClock.elapsedRealtime();
        this.mNotificationManager = (NotificationManager) mContext.getSystemService("notification");
        this.mResources = mContext.getResources();
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.BOOT_COMPLETED");
        intentFilter.addAction("android.intent.action.LOCALE_CHANGED");
        mContext.registerReceiver(new BroadcastReceiver() { // from class: com.vivo.services.security.server.VivoSensorPrivacyService.1
            /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
            /* JADX WARN: Removed duplicated region for block: B:16:0x0027  */
            @Override // android.content.BroadcastReceiver
            /*
                Code decompiled incorrectly, please refer to instructions dump.
                To view partially-correct code enable 'Show inconsistent code' option in preferences
            */
            public void onReceive(android.content.Context r5, android.content.Intent r6) {
                /*
                    r4 = this;
                    if (r6 != 0) goto L3
                    return
                L3:
                    java.lang.String r0 = r6.getAction()
                    if (r0 != 0) goto La
                    return
                La:
                    int r1 = r0.hashCode()
                    r2 = 1
                    switch(r1) {
                        case -19011148: goto L1d;
                        case 798292259: goto L13;
                        default: goto L12;
                    }
                L12:
                    goto L27
                L13:
                    java.lang.String r1 = "android.intent.action.BOOT_COMPLETED"
                    boolean r1 = r0.equals(r1)
                    if (r1 == 0) goto L12
                    r1 = 0
                    goto L28
                L1d:
                    java.lang.String r1 = "android.intent.action.LOCALE_CHANGED"
                    boolean r1 = r0.equals(r1)
                    if (r1 == 0) goto L12
                    r1 = r2
                    goto L28
                L27:
                    r1 = -1
                L28:
                    switch(r1) {
                        case 0: goto L2c;
                        case 1: goto L2c;
                        default: goto L2b;
                    }
                L2b:
                    goto L88
                L2c:
                    com.vivo.services.security.server.VivoSensorPrivacyService r1 = com.vivo.services.security.server.VivoSensorPrivacyService.this
                    boolean r1 = r1.checkSensorPrivacyStealth()
                    if (r1 == 0) goto L3b
                    com.vivo.services.security.server.VivoSensorPrivacyService r1 = com.vivo.services.security.server.VivoSensorPrivacyService.this
                    r2 = 3
                    r1.notifySensorPrivacyNotification(r2)
                    goto L88
                L3b:
                    com.vivo.services.security.server.VivoSensorPrivacyService r1 = com.vivo.services.security.server.VivoSensorPrivacyService.this
                    boolean r1 = r1.checkSensorPrivacyMic()
                    if (r1 == 0) goto L51
                    com.vivo.services.security.server.VivoSensorPrivacyService r1 = com.vivo.services.security.server.VivoSensorPrivacyService.this
                    boolean r1 = r1.checkSensorPrivacyCamera()
                    if (r1 != 0) goto L51
                    com.vivo.services.security.server.VivoSensorPrivacyService r1 = com.vivo.services.security.server.VivoSensorPrivacyService.this
                    r1.notifySensorPrivacyNotification(r2)
                    goto L88
                L51:
                    com.vivo.services.security.server.VivoSensorPrivacyService r1 = com.vivo.services.security.server.VivoSensorPrivacyService.this
                    boolean r1 = r1.checkSensorPrivacyCamera()
                    r3 = 2
                    if (r1 == 0) goto L68
                    com.vivo.services.security.server.VivoSensorPrivacyService r1 = com.vivo.services.security.server.VivoSensorPrivacyService.this
                    boolean r1 = r1.checkSensorPrivacyMic()
                    if (r1 != 0) goto L68
                    com.vivo.services.security.server.VivoSensorPrivacyService r1 = com.vivo.services.security.server.VivoSensorPrivacyService.this
                    r1.notifySensorPrivacyNotification(r3)
                    goto L88
                L68:
                    com.vivo.services.security.server.VivoSensorPrivacyService r1 = com.vivo.services.security.server.VivoSensorPrivacyService.this
                    boolean r1 = r1.checkSensorPrivacyCamera()
                    if (r1 == 0) goto L88
                    com.vivo.services.security.server.VivoSensorPrivacyService r1 = com.vivo.services.security.server.VivoSensorPrivacyService.this
                    boolean r1 = r1.checkSensorPrivacyMic()
                    if (r1 == 0) goto L88
                    com.vivo.services.security.server.VivoSensorPrivacyService r1 = com.vivo.services.security.server.VivoSensorPrivacyService.this
                    r1.cancelNotification(r2)
                    com.vivo.services.security.server.VivoSensorPrivacyService r1 = com.vivo.services.security.server.VivoSensorPrivacyService.this
                    r1.cancelNotification(r3)
                    com.vivo.services.security.server.VivoSensorPrivacyService r1 = com.vivo.services.security.server.VivoSensorPrivacyService.this
                    r2 = 4
                    r1.notifySensorPrivacyNotification(r2)
                L88:
                    return
                */
                throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.security.server.VivoSensorPrivacyService.AnonymousClass1.onReceive(android.content.Context, android.content.Intent):void");
            }
        }, intentFilter);
        for (int userId : getUserManagerInternal().getUserIds()) {
            doForUserInit(userId);
        }
        printfDebug("Finish:VivoSensorPrivacyService");
    }

    private UserManagerInternal getUserManagerInternal() {
        if (this.mUserManagerInternal == null) {
            this.mUserManagerInternal = (UserManagerInternal) LocalServices.getService(UserManagerInternal.class);
        }
        return this.mUserManagerInternal;
    }

    private boolean isValidUserId(int userId) {
        if (userId != -1 && userId < 0) {
            printfError("Invalid userId:" + userId);
            return false;
        }
        return true;
    }

    public void doForUserInit(int userId) {
        if (isValidUserId(userId)) {
            synchronized (this.mUserLock) {
                printfInfo("doForUserAdd userId = " + userId);
                VivoContentObserver contentObserver = new VivoContentObserver(mVivoSensorHandler);
                SensorPrivacyManager.OnSensorPrivacyChangedListener listener = new VivoSensorPrivacyChangedListener();
                this.mListenerMap.put(Integer.valueOf(userId), listener);
                this.mObserverMap.put(Integer.valueOf(userId), contentObserver);
                this.mSealthModeFlagMap.put(Integer.valueOf(userId), true);
                this.mSensorPrivacyManager.addSensorPrivacyListener(2, userId, listener);
                this.mSensorPrivacyManager.addSensorPrivacyListener(1, userId, listener);
                this.mContentResolver.registerContentObserver(URI_LOCATION_MODE, false, contentObserver, userId);
                this.mContentResolver.registerContentObserver(URI_STEALTH_MODE, false, contentObserver, userId);
            }
        }
    }

    public void doForUserRemoved(int userId) {
        if (isValidUserId(userId)) {
            synchronized (this.mUserLock) {
                printfInfo("doForUserRemoved userId = " + userId);
                if (this.mObserverMap.get(Integer.valueOf(userId)) != null) {
                    this.mContentResolver.unregisterContentObserver(this.mObserverMap.get(Integer.valueOf(userId)));
                    this.mObserverMap.remove(Integer.valueOf(userId));
                }
                if (this.mListenerMap.get(Integer.valueOf(userId)) != null) {
                    this.mSensorPrivacyManager.removeSensorPrivacyListener(2, this.mListenerMap.get(Integer.valueOf(userId)));
                    this.mSensorPrivacyManager.removeSensorPrivacyListener(1, this.mListenerMap.get(Integer.valueOf(userId)));
                    this.mListenerMap.remove(Integer.valueOf(userId));
                }
                this.mSealthModeFlagMap.remove(Integer.valueOf(userId));
            }
        }
    }

    public PackageInfo getPackageInfo(String packageName, int userId) {
        try {
            return this.mPackageManager.getPackageInfoAsUser(packageName, 4352, userId);
        } catch (PackageManager.NameNotFoundException e) {
            printfError("No package: " + packageName + "  error = " + e);
            return null;
        }
    }

    private void registerBroadcastReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.intent.action.USER_ADDED");
        filter.addAction("android.intent.action.USER_REMOVED");
        filter.addAction("android.intent.action.SCREEN_ON");
        mContext.registerReceiverAsUser(new BroadcastReceiver() { // from class: com.vivo.services.security.server.VivoSensorPrivacyService.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                VivoSensorPrivacyService.printfDebug("add onReceive = " + intent);
                if (action.equals("android.intent.action.USER_ADDED")) {
                    int user = intent.getIntExtra("android.intent.extra.user_handle", ProcessList.INVALID_ADJ);
                    VivoSensorPrivacyService.this.doForUserInit(user);
                    return;
                }
                if (action.equals("android.intent.action.USER_REMOVED")) {
                    int user2 = intent.getIntExtra("android.intent.extra.user_handle", ProcessList.INVALID_ADJ);
                    VivoSensorPrivacyService.this.doForUserRemoved(user2);
                    return;
                }
                if (action.equals("android.intent.action.SCREEN_ON")) {
                    if (VivoSensorPrivacyService.this.checkSensorPrivacyStealth()) {
                        VivoSensorPrivacyService.this.notifySensorPrivacyNotification(3);
                        return;
                    }
                    if (VivoSensorPrivacyService.this.checkSensorPrivacyMic() && !VivoSensorPrivacyService.this.checkSensorPrivacyCamera()) {
                        VivoSensorPrivacyService.this.notifySensorPrivacyNotification(1);
                        return;
                    }
                    if (VivoSensorPrivacyService.this.checkSensorPrivacyCamera() && !VivoSensorPrivacyService.this.checkSensorPrivacyMic()) {
                        VivoSensorPrivacyService.this.notifySensorPrivacyNotification(2);
                    } else if (VivoSensorPrivacyService.this.checkSensorPrivacyCamera() && VivoSensorPrivacyService.this.checkSensorPrivacyMic()) {
                        VivoSensorPrivacyService.this.cancelNotification(1);
                        VivoSensorPrivacyService.this.cancelNotification(2);
                        VivoSensorPrivacyService.this.notifySensorPrivacyNotification(4);
                    }
                }
            }
        }, UserHandle.ALL, filter, null, mVivoSensorHandler);
    }

    public void notifySensorPrivacyNotification(final int sensor) {
        final int userId = ActivityManager.getCurrentUser();
        printfInfo("UserId: " + userId + " notify sensor notification. Sensor: " + sensor);
        mVivoSensorHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoSensorPrivacyService.3
            @Override // java.lang.Runnable
            public void run() {
                String contentTitle = " ";
                String contentText = " ";
                String sensor_privacy = " ";
                String sensor_privacy_channel = " ";
                Bundle bundle_customAndIcon = new Bundle();
                bundle_customAndIcon.putBoolean("custom_force_show_notification_on_keyguard", true);
                bundle_customAndIcon.putInt("vivo.summaryIconRes", 50465613);
                Bundle bundle_substName = new Bundle();
                bundle_substName.putString("android.substName", VivoSensorPrivacyService.mContext.getString(51249683));
                switch (sensor) {
                    case 1:
                        sensor_privacy = VivoSensorPrivacyService.SENSOR_PRIVACY_MICROPHONE;
                        sensor_privacy_channel = VivoSensorPrivacyService.mContext.getString(VivoSensorPrivacyService.NOTIFY_SP_MIC_CHANNEL);
                        contentTitle = VivoSensorPrivacyService.mContext.getString(VivoSensorPrivacyService.NOTIFY_SP_MIC);
                        contentText = VivoSensorPrivacyService.mContext.getString(VivoSensorPrivacyService.NOTIFY_SP_MIC_SUMMARY);
                        break;
                    case 2:
                        sensor_privacy = VivoSensorPrivacyService.SENSOR_PRIVACY_CAMERA;
                        sensor_privacy_channel = VivoSensorPrivacyService.mContext.getString(VivoSensorPrivacyService.NOTIFY_SP_CAMERA_CHANNEL);
                        contentTitle = VivoSensorPrivacyService.mContext.getString(VivoSensorPrivacyService.NOTIFY_SP_CAMERA);
                        contentText = VivoSensorPrivacyService.mContext.getString(VivoSensorPrivacyService.NOTIFY_SP_CAMERA_SUMMARY);
                        break;
                    case 3:
                        sensor_privacy = VivoSensorPrivacyService.SENSOR_PRIVACY_STEALTH;
                        sensor_privacy_channel = VivoSensorPrivacyService.mContext.getString(VivoSensorPrivacyService.NOTIFY_SP_STEALTH_CHANNEL);
                        contentTitle = VivoSensorPrivacyService.mContext.getString(VivoSensorPrivacyService.NOTIFY_SP_STEALTH);
                        contentText = VivoSensorPrivacyService.mContext.getString(VivoSensorPrivacyService.NOTIFY_SP_STEALTH_SUMMARY);
                        break;
                    case 4:
                        sensor_privacy = VivoSensorPrivacyService.SENSOR_PRIVACY_CAMERA_AND_MICROPHONE;
                        sensor_privacy_channel = VivoSensorPrivacyService.mContext.getString(VivoSensorPrivacyService.NOTIFY_SP_CAMERA_MIC_CHANNEL);
                        contentTitle = VivoSensorPrivacyService.mContext.getString(VivoSensorPrivacyService.NOTIFY_SP_CAMERA_MIC);
                        contentText = VivoSensorPrivacyService.mContext.getString(VivoSensorPrivacyService.NOTIFY_SP_CAMERA_MIC_SUMMARY);
                        break;
                }
                VivoSensorPrivacyService.this.mChannel = new NotificationChannel(sensor_privacy, sensor_privacy_channel, 2);
                VivoSensorPrivacyService.this.mNotificationManager.createNotificationChannel(VivoSensorPrivacyService.this.mChannel);
                VivoSensorPrivacyService.this.mSensorPrivacyNotificationBuilder = new Notification.Builder(VivoSensorPrivacyService.mContext, sensor_privacy).setShowWhen(true).setGroupSummary(true).setGroup(VivoSensorPrivacyService.mContext.getString(51249683)).setSmallIcon(50465822).setColor(VivoSensorPrivacyService.this.mResources.getColor(50856050)).setContentIntent(VivoSensorPrivacyService.this.getSettingsPrivacyActivity());
                VivoSensorPrivacyService.this.mSensorPrivacyNotificationBuilder.setWhen(System.currentTimeMillis()).setExtras(bundle_customAndIcon).addExtras(bundle_substName).setOngoing(true).setContentTitle(contentTitle).setContentText(contentText).setColor(VivoSensorPrivacyService.mContext.getColor(R.color.system_notification_accent_color)).setVisibility(1).setCategory(MTKMFRCController.CALLBACK_TAG_STATUS);
                Notification notification = VivoSensorPrivacyService.this.mSensorPrivacyNotificationBuilder.build();
                switch (sensor) {
                    case 1:
                        VivoSensorPrivacyService.this.mNotificationManager.notifyAsUser(sensor_privacy, VivoSensorPrivacyService.NOTIFY_SP_MIC, notification, UserHandle.of(userId));
                        break;
                    case 2:
                        VivoSensorPrivacyService.this.mNotificationManager.notifyAsUser(sensor_privacy, VivoSensorPrivacyService.NOTIFY_SP_CAMERA, notification, UserHandle.of(userId));
                        break;
                    case 3:
                        VivoSensorPrivacyService.this.mNotificationManager.notifyAsUser(sensor_privacy, VivoSensorPrivacyService.NOTIFY_SP_STEALTH, notification, UserHandle.of(userId));
                        break;
                    case 4:
                        VivoSensorPrivacyService.this.mNotificationManager.notifyAsUser(sensor_privacy, VivoSensorPrivacyService.NOTIFY_SP_CAMERA_MIC, notification, UserHandle.of(userId));
                        break;
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public PendingIntent getSettingsPrivacyActivity() {
        Intent intent = new Intent();
        ComponentName componentName = new ComponentName("com.android.settings", "com.android.settings.Settings$VivoPrivacyDemesticActivity");
        intent.setComponent(componentName);
        Bundle args = new Bundle();
        if (checkSensorPrivacyStealth()) {
            intent.putExtra("is_from_notification", "1");
            args.putString(VivoAccessibilityNotificationManagerImpl.EXTRA_SHOW_FRAGMENT_KEY, "stealth_mode");
        } else if (checkSensorPrivacyCamera()) {
            intent.putExtra("is_from_notification", "3");
            args.putString(VivoAccessibilityNotificationManagerImpl.EXTRA_SHOW_FRAGMENT_KEY, "privacy_camera_toggle");
        } else if (checkSensorPrivacyMic()) {
            intent.putExtra("is_from_notification", "2");
            args.putString(VivoAccessibilityNotificationManagerImpl.EXTRA_SHOW_FRAGMENT_KEY, "privacy_mic_toggle");
        }
        intent.putExtra(VivoAccessibilityNotificationManagerImpl.EXTRA_SHOW_FRAGMENT_ARGUMENTS, args);
        return getActivity(mContext, 0, intent, 201326592);
    }

    private PendingIntent getActivity(Context context, int requestCode, Intent intent, int flags) {
        return PendingIntent.getActivityAsUser(context, requestCode, intent, flags, null, UserHandle.CURRENT);
    }

    public void cancelNotification(int sensor) {
        long identity = Binder.clearCallingIdentity();
        int userId = ActivityManager.getCurrentUser();
        printfDebug("UserId: " + userId + " cancel sensor notification. Sensor: " + sensor);
        try {
            switch (sensor) {
                case 1:
                    this.mNotificationManager.cancelAsUser(SENSOR_PRIVACY_MICROPHONE, NOTIFY_SP_MIC, UserHandle.of(userId));
                    break;
                case 2:
                    this.mNotificationManager.cancelAsUser(SENSOR_PRIVACY_CAMERA, NOTIFY_SP_CAMERA, UserHandle.of(userId));
                    break;
                case 3:
                    this.mNotificationManager.cancelAsUser(SENSOR_PRIVACY_STEALTH, NOTIFY_SP_STEALTH, UserHandle.of(userId));
                    break;
                case 4:
                    this.mNotificationManager.cancelAsUser(SENSOR_PRIVACY_CAMERA_AND_MICROPHONE, NOTIFY_SP_CAMERA_MIC, UserHandle.of(userId));
                    break;
                default:
            }
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    class VivoContentObserver extends ContentObserver {
        public VivoContentObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (uri == null) {
                return;
            }
            int userId = ActivityManager.getCurrentUser();
            VivoSensorPrivacyService.printfInfo("observe content change userId: " + userId + ", uri: " + uri + ", selfChange: " + selfChange + ", isSOSOngoing: " + VivoSensorPrivacyService.this.isSOSOngoing);
            synchronized (VivoSensorPrivacyService.this.mStealthModeLock) {
                if (VivoSensorPrivacyService.this.isSOSOngoing) {
                    return;
                }
                if (!selfChange) {
                    boolean z = true;
                    if (uri.equals(VivoSensorPrivacyService.URI_LOCATION_MODE)) {
                        VivoSensorPrivacyService vivoSensorPrivacyService = VivoSensorPrivacyService.this;
                        if (Settings.Secure.getIntForUser(VivoSensorPrivacyService.this.mContentResolver, "location_mode", 0, userId) != 3) {
                            z = false;
                        }
                        vivoSensorPrivacyService.mLocationModeOn = z;
                        VivoSensorPrivacyService.this.handleLocationModeChanged(VivoSensorPrivacyService.this.mLocationModeOn);
                    } else if (uri.equals(VivoSensorPrivacyService.URI_STEALTH_MODE)) {
                        VivoSensorPrivacyService.this.mStealthModeOn = Settings.Secure.getIntForUser(VivoSensorPrivacyService.this.mContentResolver, "stealth_mode", 0, userId) == 1;
                        if (VivoSensorPrivacyService.this.mStealthModeOn) {
                            VivoSensorPrivacyService.this.mSealthModeFlagMap.put(Integer.valueOf(userId), true);
                            VivoSensorPrivacyService.this.notifySensorPrivacyNotification(3);
                            VivoSensorPrivacyService.this.cancelNotification(2);
                            VivoSensorPrivacyService.this.cancelNotification(1);
                            VivoSensorPrivacyService.this.cancelNotification(4);
                            VivoSensorPrivacyService.this.mPermissionFlag = false;
                        } else {
                            VivoSensorPrivacyService.this.cancelNotification(3);
                        }
                        VivoSensorPrivacyService.this.handleStealthModeChanged(VivoSensorPrivacyService.this.mStealthModeOn);
                    }
                }
            }
        }
    }

    class VivoSensorPrivacyChangedListener implements SensorPrivacyManager.OnSensorPrivacyChangedListener {
        public VivoSensorPrivacyChangedListener() {
        }

        public void onSensorPrivacyChanged(int sensor, boolean enabled) {
            VivoSensorPrivacyService.printfInfo("sensor privacy change sensor: " + sensor + ", enabled: " + enabled + ", isSOSOngoing: " + VivoSensorPrivacyService.this.isSOSOngoing);
            synchronized (VivoSensorPrivacyService.this.mStealthModeLock) {
                if (VivoSensorPrivacyService.this.isSOSOngoing) {
                    return;
                }
                if (sensor == 2 || sensor == 1) {
                    if (!enabled) {
                        int userId = ActivityManager.getCurrentUser();
                        VivoSensorPrivacyService.this.mSealthModeFlagMap.put(Integer.valueOf(userId), false);
                        VivoSensorPrivacyService.this.mPermissionFlag = true;
                        if (Settings.Secure.getIntForUser(VivoSensorPrivacyService.this.mContentResolver, "stealth_mode", 0, userId) == 1) {
                            Settings.Secure.putIntForUser(VivoSensorPrivacyService.this.mContentResolver, "stealth_mode", 0, userId);
                            VivoSensorPrivacyService.this.cancelNotification(3);
                            long endTime = SystemClock.elapsedRealtime();
                            if (endTime - VivoSensorPrivacyService.this.mStartTime > 0) {
                                VivoSensorPrivacyService.this.VCD_VC_1(endTime - VivoSensorPrivacyService.this.mStartTime);
                            }
                        }
                        if (sensor == 2 && VivoSensorPrivacyService.this.mSensorPrivacyManager.isSensorPrivacyEnabled(1)) {
                            VivoSensorPrivacyService.this.cancelNotification(4);
                            VivoSensorPrivacyService.this.notifySensorPrivacyNotification(1);
                        } else if (sensor == 1 && VivoSensorPrivacyService.this.mSensorPrivacyManager.isSensorPrivacyEnabled(2)) {
                            VivoSensorPrivacyService.this.cancelNotification(4);
                            VivoSensorPrivacyService.this.notifySensorPrivacyNotification(2);
                        }
                        VivoSensorPrivacyService.this.cancelNotification(sensor);
                    } else {
                        if (Settings.Secure.getIntForUser(VivoSensorPrivacyService.this.mContentResolver, "stealth_mode", 0, ActivityManager.getCurrentUser()) == 0) {
                            if (VivoSensorPrivacyService.this.mSensorPrivacyManager.isSensorPrivacyEnabled(2) && VivoSensorPrivacyService.this.mSensorPrivacyManager.isSensorPrivacyEnabled(1)) {
                                VivoSensorPrivacyService.this.cancelNotification(1);
                                VivoSensorPrivacyService.this.cancelNotification(2);
                                VivoSensorPrivacyService.this.notifySensorPrivacyNotification(4);
                            } else {
                                VivoSensorPrivacyService.this.notifySensorPrivacyNotification(sensor);
                            }
                        }
                    }
                    VivoSensorPrivacyService.this.updateHistory();
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateHistory() {
        synchronized (this.mUpdateHistoryLock) {
            if (this.mPermissionFlag) {
                int userId = ActivityManager.getCurrentUser();
                String camStatus = this.mSensorPrivacyManager.isSensorPrivacyEnabled(2) ? "0" : "1";
                String micStatus = this.mSensorPrivacyManager.isSensorPrivacyEnabled(1) ? "0" : "1";
                int locationStatus = Settings.Secure.getIntForUser(this.mContentResolver, "location_mode", 0, userId);
                StringBuilder history = new StringBuilder(micStatus).append(UNDERLINE).append(camStatus).append(UNDERLINE).append(locationStatus);
                printfInfo("update history: " + history.toString());
                Settings.Secure.putStringForUser(this.mContentResolver, "stealth_mode_function_history", history.toString(), userId);
                if (camStatus.equals("0") && micStatus.equals("0") && locationStatus == 0) {
                    Settings.Secure.putIntForUser(this.mContentResolver, "stealth_mode", 1, userId);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateStealthModeState() {
        int userId = ActivityManager.getCurrentUser();
        String history = Settings.Secure.getStringForUser(this.mContentResolver, "stealth_mode_function_history", userId);
        boolean locationSwitch = Settings.Secure.getIntForUser(this.mContentResolver, "location_mode", 0, userId) == 3;
        if (history == null) {
            return;
        }
        String[] states = history.split(UNDERLINE);
        for (int i = 0; i < states.length; i++) {
            switch (i) {
                case 0:
                    if (states[i].equals("1")) {
                        this.mSensorPrivacyManager.setSensorPrivacyForProfileGroup(5, 1, false, userId);
                        break;
                    } else {
                        this.mSensorPrivacyManager.setSensorPrivacyForProfileGroup(5, 1, true, userId);
                        break;
                    }
                case 1:
                    if (states[i].equals("1")) {
                        this.mSensorPrivacyManager.setSensorPrivacyForProfileGroup(5, 2, false, userId);
                        break;
                    } else {
                        this.mSensorPrivacyManager.setSensorPrivacyForProfileGroup(5, 2, true, userId);
                        break;
                    }
                case 2:
                    if (states[i].equals("0") && locationSwitch) {
                        Settings.Secure.putIntForUser(this.mContentResolver, "location_mode", 0, userId);
                        break;
                    } else if (!states[i].equals("0") && !locationSwitch) {
                        Settings.Secure.putIntForUser(this.mContentResolver, "location_mode", 3, userId);
                        break;
                    } else {
                        break;
                    }
                    break;
            }
        }
        if (!checkSensorPrivacyStealth()) {
            if (checkSensorPrivacyMic() && !checkSensorPrivacyCamera()) {
                notifySensorPrivacyNotification(1);
                return;
            }
            if (checkSensorPrivacyCamera() && !checkSensorPrivacyMic()) {
                notifySensorPrivacyNotification(2);
            } else if (checkSensorPrivacyCamera() && checkSensorPrivacyMic()) {
                cancelNotification(1);
                cancelNotification(2);
                notifySensorPrivacyNotification(4);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleStealthModeChanged(final boolean enabled) {
        mVivoSensorHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoSensorPrivacyService.4
            @Override // java.lang.Runnable
            public void run() {
                int userId = ActivityManager.getCurrentUser();
                if (!((Boolean) VivoSensorPrivacyService.this.mSealthModeFlagMap.get(Integer.valueOf(userId))).booleanValue()) {
                    return;
                }
                VivoSensorPrivacyService.printfInfo("stealth mode change userId: " + userId + ", enabled: " + enabled);
                synchronized (VivoSensorPrivacyService.this.mUpdateHistoryLock) {
                    boolean locationSwitch = Settings.Secure.getIntForUser(VivoSensorPrivacyService.this.mContentResolver, "location_mode", 0, userId) == 3;
                    if (enabled) {
                        if (locationSwitch) {
                            Settings.Secure.putIntForUser(VivoSensorPrivacyService.this.mContentResolver, "location_mode", 0, userId);
                        }
                        VivoSensorPrivacyService.this.mSensorPrivacyManager.setSensorPrivacyForProfileGroup(5, 1, true, userId);
                        VivoSensorPrivacyService.this.mSensorPrivacyManager.setSensorPrivacyForProfileGroup(5, 2, true, userId);
                        VivoSensorPrivacyService.this.mStartTime = SystemClock.elapsedRealtime();
                        VivoSensorPrivacyService.this.VCD_VC_1(0L);
                    } else {
                        if (!locationSwitch) {
                            Settings.Secure.putIntForUser(VivoSensorPrivacyService.this.mContentResolver, "location_mode", 3, userId);
                        }
                        VivoSensorPrivacyService.this.mSensorPrivacyManager.setSensorPrivacyForProfileGroup(5, 1, false, userId);
                        VivoSensorPrivacyService.this.mSensorPrivacyManager.setSensorPrivacyForProfileGroup(5, 2, false, userId);
                        long endTime = SystemClock.elapsedRealtime();
                        if (endTime - VivoSensorPrivacyService.this.mStartTime > 0) {
                            VivoSensorPrivacyService.this.VCD_VC_1(endTime - VivoSensorPrivacyService.this.mStartTime);
                        }
                        VivoSensorPrivacyService.this.updateHistory();
                    }
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleLocationModeChanged(final boolean enabled) {
        mVivoSensorHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoSensorPrivacyService.5
            @Override // java.lang.Runnable
            public void run() {
                synchronized (VivoSensorPrivacyService.this.mStealthModeLock) {
                    VivoSensorPrivacyService.printfInfo("location mode change enabled: " + enabled + ", isSOSOngoing: " + VivoSensorPrivacyService.this.isSOSOngoing);
                    if (VivoSensorPrivacyService.this.isSOSOngoing) {
                        return;
                    }
                    if (enabled) {
                        int userId = ActivityManager.getCurrentUser();
                        VivoSensorPrivacyService.this.mSealthModeFlagMap.put(Integer.valueOf(userId), false);
                        VivoSensorPrivacyService.this.mPermissionFlag = true;
                        if (Settings.Secure.getIntForUser(VivoSensorPrivacyService.this.mContentResolver, "stealth_mode", 0, userId) == 1) {
                            Settings.Secure.putIntForUser(VivoSensorPrivacyService.this.mContentResolver, "stealth_mode", 0, userId);
                            long endTime = SystemClock.elapsedRealtime();
                            if (endTime - VivoSensorPrivacyService.this.mStartTime > 0) {
                                VivoSensorPrivacyService.this.VCD_VC_1(endTime - VivoSensorPrivacyService.this.mStartTime);
                            }
                            VivoSensorPrivacyService.this.cancelNotification(3);
                            if (VivoSensorPrivacyService.this.checkSensorPrivacyMic() && !VivoSensorPrivacyService.this.checkSensorPrivacyCamera()) {
                                VivoSensorPrivacyService.this.notifySensorPrivacyNotification(1);
                            } else if (VivoSensorPrivacyService.this.checkSensorPrivacyCamera() && !VivoSensorPrivacyService.this.checkSensorPrivacyMic()) {
                                VivoSensorPrivacyService.this.notifySensorPrivacyNotification(2);
                            } else if (VivoSensorPrivacyService.this.checkSensorPrivacyCamera() && VivoSensorPrivacyService.this.checkSensorPrivacyMic()) {
                                VivoSensorPrivacyService.this.cancelNotification(1);
                                VivoSensorPrivacyService.this.cancelNotification(2);
                                VivoSensorPrivacyService.this.notifySensorPrivacyNotification(4);
                            }
                        }
                    }
                    VivoSensorPrivacyService.this.updateHistory();
                }
            }
        });
    }

    public boolean checkSensorPrivacyMic() {
        return this.mSensorPrivacyManager.isSensorPrivacyEnabled(1);
    }

    public boolean checkSensorPrivacyCamera() {
        return this.mSensorPrivacyManager.isSensorPrivacyEnabled(2);
    }

    public boolean checkSensorPrivacyStealth() {
        int userId = ActivityManager.getCurrentUser();
        return Settings.Secure.getIntForUser(this.mContentResolver, "stealth_mode", 0, userId) == 1;
    }

    public boolean isStealthModeSensorPrivacyEnabled(int sensor, String packageName) {
        printfInfo("sensor: " + sensor + ", packageName: " + packageName + " get stealth mode sensor privacy enabled");
        if (packageName == null) {
            return false;
        }
        int uid = Binder.getCallingUid();
        int userId = UserHandle.getUserId(uid);
        getPackageInfo(packageName, userId);
        long identity = Binder.clearCallingIdentity();
        try {
            try {
            } catch (IllegalArgumentException e) {
                printfError("error " + e);
            }
            if (sensor == 2) {
                boolean camStatus = this.mSensorPrivacyManager.isSensorPrivacyEnabled(2);
                return camStatus;
            }
            if (sensor == 1) {
                boolean micStatus = this.mSensorPrivacyManager.isSensorPrivacyEnabled(1);
                return micStatus;
            }
            if (sensor == 3) {
                return checkSensorPrivacyStealth();
            }
            return false;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    private void setSOSState(int uid, final boolean state) {
        final int userId = ActivityManager.getCurrentUser();
        mVivoSensorHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoSensorPrivacyService.6
            /* JADX WARN: Not initialized variable reg: 1, insn: 0x010f: INVOKE (r1 I:long A[D('identity' long)]) STATIC call: android.os.Binder.restoreCallingIdentity(long):void A[Catch: all -> 0x0114, MD:(long):void (c)] (LINE:708), block:B:27:0x010f */
            @Override // java.lang.Runnable
            public void run() {
                long identity;
                synchronized (VivoSensorPrivacyService.this.mStealthModeLock) {
                    try {
                        identity = Binder.clearCallingIdentity();
                        try {
                            VivoSensorPrivacyService.printfInfo("set SOS state: " + state + ", userId: " + userId);
                            VivoSensorPrivacyService.this.isSOSOngoing = state;
                            if (state) {
                                if (Settings.Secure.getIntForUser(VivoSensorPrivacyService.this.mContentResolver, "stealth_mode", 0, userId) == 1) {
                                    Settings.Secure.putIntForUser(VivoSensorPrivacyService.this.mContentResolver, "stealth_mode", 0, userId);
                                    VivoSensorPrivacyService.this.isSOSStealthModeChange = true;
                                    long endTime = SystemClock.elapsedRealtime();
                                    if (endTime - VivoSensorPrivacyService.this.mStartTime > 0) {
                                        VivoSensorPrivacyService.this.VCD_VC_1(endTime - VivoSensorPrivacyService.this.mStartTime);
                                    }
                                }
                                Settings.Secure.putIntForUser(VivoSensorPrivacyService.this.mContentResolver, "location_mode", 3, userId);
                                VivoSensorPrivacyService.this.mSensorPrivacyManager.setSensorPrivacyForProfileGroup(5, 1, false, userId);
                                VivoSensorPrivacyService.this.mSensorPrivacyManager.setSensorPrivacyForProfileGroup(5, 2, false, userId);
                                VivoSensorPrivacyService.this.cancelNotification(2);
                                VivoSensorPrivacyService.this.cancelNotification(1);
                                VivoSensorPrivacyService.this.cancelNotification(4);
                                VivoSensorPrivacyService.this.cancelNotification(3);
                            } else {
                                if (VivoSensorPrivacyService.this.isSOSStealthModeChange) {
                                    Settings.Secure.putIntForUser(VivoSensorPrivacyService.this.mContentResolver, "stealth_mode", 1, userId);
                                    VivoSensorPrivacyService.this.mStartTime = SystemClock.elapsedRealtime();
                                    VivoSensorPrivacyService.this.VCD_VC_1(0L);
                                }
                                VivoSensorPrivacyService.this.updateStealthModeState();
                                VivoSensorPrivacyService.this.isSOSStealthModeChange = false;
                            }
                            Binder.restoreCallingIdentity(identity);
                        } catch (IllegalArgumentException e) {
                            VivoSensorPrivacyService.printfError("error " + e);
                        }
                    } finally {
                        Binder.restoreCallingIdentity(identity);
                    }
                }
            }
        });
    }

    public void notifySOSState(int userId, boolean state) {
        printfDebug("notifySOSState, userId: " + userId + ", state: " + state);
        enforcePermission();
        setSOSState(userId, state);
    }

    public void setSensroPrivacyByCar(int sensor, boolean enabled) {
        enforcePermission();
        int uidBinder = Binder.getCallingUid();
        if (UserHandle.getAppId(uidBinder) != 1000) {
            return;
        }
        try {
            int userId = ActivityManager.getCurrentUser();
            this.mSensorPrivacyManager.setSensorPrivacyForProfileGroup(5, sensor, enabled, userId);
        } catch (IllegalArgumentException e) {
            printfError("error " + e);
        }
    }

    public boolean isSOSOngoing() {
        return this.isSOSOngoing;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void VCD_VC_1(long durationTime) {
        try {
            long curTime = System.currentTimeMillis();
            HashMap<String, String> params = new HashMap<>();
            params.put("duration", durationTime + "");
            EventTransfer mVcode = EventTransfer.getInstance();
            if (mVcode != null) {
                mVcode.singleEvent("F736", "F736|10001", curTime, 0L, params);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void printfDebug(String msg) {
        if (DEBUG) {
            VSlog.d(TAG, msg);
        }
    }

    public static void printfInfo(String msg) {
        VSlog.i(TAG, msg);
    }

    public static void printfError(String msg) {
        VSlog.e(TAG, msg);
    }

    private void enforcePermission() {
        if (Binder.getCallingPid() == Process.myPid()) {
            return;
        }
        mContext.enforcePermission("android.permission.WRITE_SECURE_SETTINGS", Binder.getCallingPid(), Binder.getCallingUid(), null);
    }
}
