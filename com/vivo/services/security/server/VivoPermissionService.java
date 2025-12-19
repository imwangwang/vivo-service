package com.vivo.services.security.server;

import android.app.ActivityManager;
import android.app.ActivityManagerInternal;
import android.app.AlarmManager;
import android.app.AppOpsManager;
import android.app.AppOpsManagerInternal;
import android.app.IActivityManager;
import android.app.KeyguardManager;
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
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManagerInternal;
import android.content.pm.PermissionInfo;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.drawable.Icon;
import android.hardware.SensorPrivacyManager;
import android.hardware.devicestate.DeviceState;
import android.hardware.devicestate.DeviceStateManager;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IPermissionController;
import android.os.Looper;
import android.os.Message;
import android.os.PowerManager;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.DeviceConfig;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.ArraySet;
import android.util.SparseArray;
import com.android.internal.util.DumpUtils;
import com.android.internal.util.function.pooled.PooledLambda;
import com.android.server.LocalServices;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.notification.NotificationBadBehaviorManager;
import com.android.server.pm.permission.VivoOneTimePermissionUserManager;
import com.android.server.pm.pkg.AndroidPackage;
import com.android.server.policy.InputExceptionReport;
import com.vivo.framework.security.VivoPermissionManager;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.security.client.IVivoPermissionCallback;
import com.vivo.services.security.client.VivoPermissionInfo;
import com.vivo.services.security.client.VivoPermissionType;
import com.vivo.services.security.client.permissionRecord.PermissionRecordInfo;
import com.vivo.services.security.server.SensorPrivacyRecord.db.SensorPrivacyRecordEntry;
import com.vivo.services.security.server.permissionRecord.AppPermissionRecordListener;
import com.vivo.services.security.server.permissionRecord.PackageOpInfo;
import com.vivo.services.security.server.permissionRecord.PackageOpInfoPool;
import com.vivo.services.security.server.permissionRecord.database.PermissionRecordDataBaseOperation;
import java.io.ByteArrayInputStream;
import java.io.FileDescriptor;
import java.io.InputStream;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlPullParserFactory;
import vivo.app.security.IVivoPermissionService;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoPermissionService extends IVivoPermissionService.Stub {
    private static final String ACTION_DO_NOT_POP_AGAIN = "ACTION_DO_NOT_POP_AGAIN";
    private static final String ACTION_ENABLE_FUNC = "ACTION_ENABLE_FUNC";
    public static final int APP_UID_STATE_BACKGROUND = 2;
    public static final int APP_UID_STATE_FOREGROUND = 1;
    private static final long CHECK_DELETE_TIME = 300000;
    private static final boolean DEBUG_CTS_TEST_23;
    public static final int DEFAULT_REMAINING_TIME = 3;
    private static final int EXPANDED_STATE = 1;
    private static final int FILP_DEFAULT_DISPLAY = 0;
    private static final int FILP_SECONDARY_DISPLAY = 1;
    private static final int FLIP_STATE = 0;
    public static final String INTENT_KEY_LAN = "com.vivo.permissionmanager.LOCAL_NETWORK_NOTIFY";
    public static final String INTENT_KEY_PKGNAME = "pkgname";
    public static final String INTENT_KEY_READ_CLIPBOARD = "com.vivo.permissionmanager.CLIPBOARD_ACCESS_NOTIFY";
    public static final String INTENT_KEY_UID = "uid";
    public static final String INTENT_KEY_WRITE_CLIPBOARD = "com.vivo.permissionmanager.CLIPBOARD_WRITE_NOTIFY";
    public static final String INTENT_PERMISSION_MANAGER = "com.vivo.permissionmanager";
    private static final int IS_XSPACE = 1;
    private static final String KILL_APP_REASON_PERMISSIONS_REVOKED = "permissions revoked";
    private static final Intent LAUNCHER_INTENT;
    public static final int MSG_CONFIG_LOADER = 3;
    public static final int MSG_DELETE_FILE_BROADCAST = 5;
    public static final int MSG_DELETE_MEDIA_SCAN_BROADCAST = 6;
    public static final int MSG_INSTALL_SOURCE_SETS = 4;
    private static final int NOTIFY_AUDIO = 51249569;
    private static final int NOTIFY_CAMERA = 51249572;
    private static final int NOTIFY_LOCATOIN = 51249621;
    private static final int ONE_TIME_PACKAGE_IMPORTANCE_LEVEL_TO_KEEP_SESSION_ALIVE = 125;
    private static final int ONE_TIME_PACKAGE_IMPORTANCE_LEVEL_TO_RESET_TIMER = 100;
    public static final long ONE_TIME_PERMISSIONS_TIMEOUT_MILLIS = 60000;
    private static final int OP_ALLOW = 0;
    private static final int OP_IGNORE = 1;
    private static final int OP_VISIT_LAN = 201;
    private static final String PERMISSION_RECORD_ALARM_ACION = "com.vivo.PERMISSION_RECORD_ALARM";
    public static final int PERM_FG_ACTIVITY_CHANGED = 2;
    public static final int PERM_PROCESS_DIED = 1;
    private static boolean PRINTF_DEBUG = false;
    public static final String PROPERTY_AUTO_REVOKE_UNUSED_THRESHOLD_MILLIS = "auto_revoke_unused_threshold_millis2";
    private static final String PROPERTY_ONE_TIME_PERMISSIONS_TIMEOUT_MILLIS = "one_time_permissions_timeout_millis";
    private static final String PROP_SUPER_SAVER = "sys.super_power_save";
    public static final int SENSOR_GRANTED = 2;
    public static final int SENSOR_IGNORE = 1;
    public static final int SENSOR_TEMPORARY_DENIED = 3;
    private static final String TAG = "VPS";
    private static final int TIMEOUT_SECONDS = 5;
    private static final int TIME_DELAY = 1000;
    private static final int VERSION_1 = 1;
    private static final int VERSION_2 = 2;
    private static final int VERSION_3 = 3;
    private static final int XSPACE_USERID = 666;
    private static ArraySet<String> installtrustSets;
    private static ArraySet<Integer> mPmsCheckingPermission;
    private static VivoPermHandler mVivoPermHandler;
    private static int xSpaceStatus;
    private final int MAX_LOCATION_BINDER_CHECK_TIME;
    ActivityManagerInternal amInternal;
    private DeviceStateManager.DeviceStateCallback mCallback;
    private NotificationChannel mChannel;
    private ArrayMap<String, ArrayMap<String, CheckDeleteState>> mCheckDeleteState;
    private HashMap<String, Integer> mCheckLocationBinderTimes;
    private int mDeletePictureCriticalNumber;
    private DeviceStateManager mDeviceStateManager;
    private int mDisplayId;
    private DisplayManager mDisplayManager;
    private final ConcurrentHashMap<String, Boolean> mFirstDeniedPkgMap;
    private boolean mIsStartWatching;
    private KeyguardManager mKeyguardManager;
    private LanTimer mLanTimer;
    public ArraySet<String> mLauncherPkgs;
    private final Object mLock;
    private Notification.Builder mNotificationBuilder;
    private NotificationManager mNotificationManager;
    private boolean mNotify;
    private final Object mOpLock;
    private PermissionRecordDataBaseOperation mOperation;
    private HashMap<String, PermissionVDialog> mPVDMap;
    PackageManagerInternal mPackageManagerInt;
    private PackageOpInfoPool mPackageOpInfoPool;
    private final ConcurrentHashMap<PackageOpInfo, Integer> mPackageOpTimesMap;
    private final SparseArray<String> mPackageUid;
    private VivoPermissionRecordReceiver mPermissionRecordReceiver;
    private final SparseArray<String> mPkgLabelUid;
    private int mRecentlyAddTime;
    private Resources mResources;
    private SensorPrivacyManager mSensorPrivacyManager;
    private final ConcurrentHashMap<PackageOpInfo, Long> mSingleUploadTimeMap;
    private boolean mSupportIsolationAppBox;
    private boolean mSupportIsolationBox;
    private boolean mSupportNewBlankPermission;
    public boolean mSupportPermissionRecord;
    private Timer mTimer;
    private Handler mUiHandler;
    private VivoAppFilter mVAF;
    private HashMap<String, VivoDeleteDialog> mVDDMap;
    private VivoPermissionConfig mVPC;
    private HashMap<String, VivoPermissionDialog> mVPDMap;
    private HashMap<String, VivoPermissionDeniedDialogModeOne> mVPDMap1;
    private HashMap<String, VivoPermissionDeniedDialogModeTwo> mVPDMap2;
    private HashMap<String, VivoPermissionDeniedDialogModeThree> mVPDMap3;
    private VivoPermissionReceiver mVPR;
    private boolean mVisitLan;
    private int mVisitLanResult;
    HashSet<Integer> mVisitPidSet;
    private final SparseArray<VivoOneTimePermissionUserManager> mVivoOneTimePermissionUserManagers;
    private final ConcurrentHashMap<String, Boolean> mXspacePackageMap;
    public HandlerThread permThread;
    private int retryCount;
    private final ContentObserver secureSettingsObserver;
    private int showIMIEOneTipsLimit;
    private int showIMIETwoTipsLimit;
    private ArraySet<String> vivoImeiSets;
    private static final boolean DEBUG_VPS = SystemProperties.get("persist.sys.debug.vps", "yes").equals("yes");
    private static Context mContext = null;
    private static byte[] mVPSLock = new byte[0];
    private static final int DEBUG_CTS_TEST = SystemProperties.getInt("persist.debug.c_test", 0);

    static {
        DEBUG_CTS_TEST_23 = "1".equals(SystemProperties.get("ro.build.g_test", "0")) || "1".equals(SystemProperties.get("ro.build.aia", "0"));
        installtrustSets = new ArraySet<>();
        installtrustSets.add("com.bbk.appstore");
        installtrustSets.add("com.vivo.browser");
        installtrustSets.add(QoSConstants.PKG_VIVO_GAME);
        installtrustSets.add("com.vivo.easyshare");
        installtrustSets.add("com.vivo.sharezone");
        PRINTF_DEBUG = false;
        LAUNCHER_INTENT = new Intent("android.intent.action.MAIN", (Uri) null).addCategory("android.intent.category.LAUNCHER");
        mPmsCheckingPermission = new ArraySet<>();
        xSpaceStatus = 0;
    }

    public VivoPermissionService() {
        this.mUiHandler = null;
        this.mVPC = null;
        this.mVPR = null;
        this.mVPDMap = null;
        this.mPVDMap = null;
        this.mVDDMap = null;
        this.mVPDMap1 = null;
        this.mVPDMap2 = null;
        this.mVPDMap3 = null;
        this.mCheckLocationBinderTimes = null;
        this.MAX_LOCATION_BINDER_CHECK_TIME = 3;
        this.mCheckDeleteState = new ArrayMap<>();
        this.mPackageUid = new SparseArray<>();
        this.mPkgLabelUid = new SparseArray<>();
        this.vivoImeiSets = new ArraySet<>();
        this.retryCount = 0;
        this.showIMIEOneTipsLimit = 3;
        this.showIMIETwoTipsLimit = 1;
        this.mSupportPermissionRecord = false;
        this.mVivoOneTimePermissionUserManagers = new SparseArray<>();
        this.mLock = new Object();
        this.mOpLock = new Object();
        this.mVisitLan = true;
        this.mVisitLanResult = 1;
        this.mVisitPidSet = new HashSet<>();
        this.mLauncherPkgs = new ArraySet<>();
        this.mXspacePackageMap = new ConcurrentHashMap<>();
        this.mChannel = null;
        this.mRecentlyAddTime = -1;
        this.mDeletePictureCriticalNumber = 200;
        this.mKeyguardManager = null;
        this.mDisplayId = 0;
        this.mCallback = new DeviceStateManager.DeviceStateCallback() { // from class: com.vivo.services.security.server.VivoPermissionService.1
            public void onStateChanged(int state) {
                if (state != 1) {
                    VivoPermissionService.this.mDisplayId = 1;
                } else {
                    VivoPermissionService.this.mDisplayId = 0;
                }
            }

            public void onDeviceStateChanged(DeviceState state) {
            }
        };
        this.mSupportIsolationAppBox = false;
        this.mSupportIsolationBox = false;
        this.mSupportNewBlankPermission = false;
        this.mPackageOpInfoPool = null;
        this.mSingleUploadTimeMap = new ConcurrentHashMap<>();
        this.mPackageOpTimesMap = new ConcurrentHashMap<>();
        this.secureSettingsObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.security.server.VivoPermissionService.2
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange, Uri uri) {
                super.onChange(selfChange, uri);
                if (uri.equals(Settings.Secure.getUriFor("xspace_launcher_status"))) {
                    VivoPermissionService.xSpaceStatus = Settings.Secure.getInt(VivoPermissionService.mContext.getContentResolver(), "xspace_launcher_status", 0);
                    VivoPermissionService.printfInfo("xspace status change xSpaceStatus:" + VivoPermissionService.xSpaceStatus);
                }
            }
        };
        this.mFirstDeniedPkgMap = new ConcurrentHashMap<>();
        this.mVAF = null;
        this.amInternal = (ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class);
        this.mIsStartWatching = false;
        this.mPermissionRecordReceiver = null;
        this.mNotify = false;
    }

    public VivoPermissionService(Context context, Handler uiHandler) {
        this.mUiHandler = null;
        this.mVPC = null;
        this.mVPR = null;
        this.mVPDMap = null;
        this.mPVDMap = null;
        this.mVDDMap = null;
        this.mVPDMap1 = null;
        this.mVPDMap2 = null;
        this.mVPDMap3 = null;
        this.mCheckLocationBinderTimes = null;
        this.MAX_LOCATION_BINDER_CHECK_TIME = 3;
        this.mCheckDeleteState = new ArrayMap<>();
        this.mPackageUid = new SparseArray<>();
        this.mPkgLabelUid = new SparseArray<>();
        this.vivoImeiSets = new ArraySet<>();
        this.retryCount = 0;
        this.showIMIEOneTipsLimit = 3;
        this.showIMIETwoTipsLimit = 1;
        this.mSupportPermissionRecord = false;
        this.mVivoOneTimePermissionUserManagers = new SparseArray<>();
        this.mLock = new Object();
        this.mOpLock = new Object();
        this.mVisitLan = true;
        this.mVisitLanResult = 1;
        this.mVisitPidSet = new HashSet<>();
        this.mLauncherPkgs = new ArraySet<>();
        this.mXspacePackageMap = new ConcurrentHashMap<>();
        this.mChannel = null;
        this.mRecentlyAddTime = -1;
        this.mDeletePictureCriticalNumber = 200;
        this.mKeyguardManager = null;
        this.mDisplayId = 0;
        this.mCallback = new DeviceStateManager.DeviceStateCallback() { // from class: com.vivo.services.security.server.VivoPermissionService.1
            public void onStateChanged(int state) {
                if (state != 1) {
                    VivoPermissionService.this.mDisplayId = 1;
                } else {
                    VivoPermissionService.this.mDisplayId = 0;
                }
            }

            public void onDeviceStateChanged(DeviceState state) {
            }
        };
        this.mSupportIsolationAppBox = false;
        this.mSupportIsolationBox = false;
        this.mSupportNewBlankPermission = false;
        this.mPackageOpInfoPool = null;
        this.mSingleUploadTimeMap = new ConcurrentHashMap<>();
        this.mPackageOpTimesMap = new ConcurrentHashMap<>();
        this.secureSettingsObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.security.server.VivoPermissionService.2
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange, Uri uri) {
                super.onChange(selfChange, uri);
                if (uri.equals(Settings.Secure.getUriFor("xspace_launcher_status"))) {
                    VivoPermissionService.xSpaceStatus = Settings.Secure.getInt(VivoPermissionService.mContext.getContentResolver(), "xspace_launcher_status", 0);
                    VivoPermissionService.printfInfo("xspace status change xSpaceStatus:" + VivoPermissionService.xSpaceStatus);
                }
            }
        };
        this.mFirstDeniedPkgMap = new ConcurrentHashMap<>();
        this.mVAF = null;
        this.amInternal = (ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class);
        this.mIsStartWatching = false;
        this.mPermissionRecordReceiver = null;
        this.mNotify = false;
        printfInfo("Start:VivoPermissionService");
        mContext = context;
        this.mUiHandler = uiHandler;
        this.mVPDMap = new HashMap<>();
        this.mPVDMap = new HashMap<>();
        this.mVDDMap = new HashMap<>();
        this.mVPDMap1 = new HashMap<>();
        this.mVPDMap2 = new HashMap<>();
        this.mVPDMap3 = new HashMap<>();
        this.mCheckLocationBinderTimes = new HashMap<>();
        this.mNotificationManager = (NotificationManager) mContext.getSystemService("notification");
        this.mResources = mContext.getResources();
        this.permThread = new HandlerThread("VivoPermission");
        this.permThread.start();
        mVivoPermHandler = new VivoPermHandler(this.permThread.getLooper());
        printfInfo("support new blank permission, framework: " + getNewBlankPermissionConfig() + ", permission manager: " + getPermissionManagerConfig() + ", settings: " + getSettingsConfig());
        this.mSupportNewBlankPermission = getNewBlankPermissionConfig() && getPermissionManagerConfig() && getSettingsConfig();
        this.mVPC = new VivoPermissionConfig(this, context, mVivoPermHandler);
        this.mVAF = new VivoAppFilter(mContext, mVivoPermHandler);
        registerBroadcastReceiver();
        this.mOperation = PermissionRecordDataBaseOperation.getInstance(mContext, uiHandler);
        this.mSensorPrivacyManager = SensorPrivacyManager.getInstance(mContext);
        this.mPackageOpInfoPool = PackageOpInfoPool.getInstance();
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("com.vivo.daemonService.unifiedconfig.update_finish_broadcast_vivoimei");
        intentFilter.addAction("com.vivo.daemonService.unifiedconfig.update_finish_broadcast_VivoImeiApps");
        intentFilter.addAction("com.vivo.daemonService.unifiedconfig.update_finish_broadcast_appdeletewarn");
        intentFilter.addAction("android.intent.action.BOOT_COMPLETED");
        intentFilter.addAction("android.intent.action.LOCALE_CHANGED");
        mContext.registerReceiver(new BroadcastReceiver() { // from class: com.vivo.services.security.server.VivoPermissionService.3
            /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
            /* JADX WARN: Removed duplicated region for block: B:17:0x002b  */
            @Override // android.content.BroadcastReceiver
            /*
                Code decompiled incorrectly, please refer to instructions dump.
                To view partially-correct code enable 'Show inconsistent code' option in preferences
            */
            public void onReceive(android.content.Context r4, android.content.Intent r5) {
                /*
                    r3 = this;
                    com.vivo.services.security.server.VivoPermissionService r0 = com.vivo.services.security.server.VivoPermissionService.this
                    r1 = 0
                    com.vivo.services.security.server.VivoPermissionService.m5741$$Nest$fputretryCount(r0, r1)
                    if (r5 != 0) goto L9
                    return
                L9:
                    java.lang.String r0 = r5.getAction()
                    if (r0 != 0) goto L10
                    return
                L10:
                    int r2 = r0.hashCode()
                    switch(r2) {
                        case -19011148: goto L21;
                        case 798292259: goto L18;
                        default: goto L17;
                    }
                L17:
                    goto L2b
                L18:
                    java.lang.String r2 = "android.intent.action.BOOT_COMPLETED"
                    boolean r2 = r0.equals(r2)
                    if (r2 == 0) goto L17
                    goto L2c
                L21:
                    java.lang.String r1 = "android.intent.action.LOCALE_CHANGED"
                    boolean r1 = r0.equals(r1)
                    if (r1 == 0) goto L17
                    r1 = 1
                    goto L2c
                L2b:
                    r1 = -1
                L2c:
                    switch(r1) {
                        case 0: goto L3a;
                        case 1: goto L30;
                        default: goto L2f;
                    }
                L2f:
                    goto L4d
                L30:
                    com.vivo.services.security.server.VivoPermissionService r1 = com.vivo.services.security.server.VivoPermissionService.this
                    android.util.SparseArray r1 = com.vivo.services.security.server.VivoPermissionService.m5731$$Nest$fgetmPkgLabelUid(r1)
                    r1.clear()
                    goto L4d
                L3a:
                    com.vivo.services.security.server.VivoPermissionService r1 = com.vivo.services.security.server.VivoPermissionService.this
                    com.vivo.services.security.server.VivoPermissionService.m5747$$Nest$msetDeleteForOldDataAlarm(r1)
                    com.vivo.services.security.server.VivoPermissionService r1 = com.vivo.services.security.server.VivoPermissionService.this
                    android.content.Context r2 = com.vivo.services.security.server.VivoPermissionService.m5749$$Nest$sfgetmContext()
                    boolean r2 = com.vivo.services.security.server.VivoPermissionService.m5752$$Nest$smisSupportIsolationBox(r2)
                    com.vivo.services.security.server.VivoPermissionService.m5739$$Nest$fputmSupportIsolationBox(r1, r2)
                L4d:
                    return
                */
                throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.security.server.VivoPermissionService.AnonymousClass3.onReceive(android.content.Context, android.content.Intent):void");
            }
        }, intentFilter, 2);
        ServiceManager.addService("vivo_permission", new PermissionController(this));
        this.mSupportPermissionRecord = mContext.getPackageManager().hasSystemFeature("com.vivo.software.support.permission.record");
        this.mSupportIsolationAppBox = mContext.getPackageManager().hasSystemFeature("com.vivo.software.support.permission.isolationappbox");
        setLauncherApp();
        startWatching();
        if (this.mDeviceStateManager == null) {
            this.mDeviceStateManager = (DeviceStateManager) mContext.getSystemService(DeviceStateManager.class);
            this.mDeviceStateManager.registerCallback(mContext.getMainExecutor(), this.mCallback);
        }
        this.mDisplayManager = (DisplayManager) mContext.getSystemService("display");
        setLauncherApp();
        xSpaceStatus = Settings.Secure.getInt(mContext.getContentResolver(), "xspace_launcher_status", 0);
        mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor("xspace_launcher_status"), false, this.secureSettingsObserver);
        printfInfo("Finish:VivoPermissionService");
    }

    static class PermissionController extends IPermissionController.Stub {
        private VivoPermissionService mVPS;

        PermissionController(VivoPermissionService vps) {
            this.mVPS = null;
            this.mVPS = vps;
        }

        public boolean checkPermission(String permission, int pid, int uid) throws Throwable {
            if (permission == null) {
                VivoPermissionService.printfQuatitiesLog("permission is null pid: " + pid + ", uid: " + uid);
                return false;
            }
            if (FtBuild.isOverSeas()) {
                VivoPermissionService.printfInfo("PermissionController-->checkPermission (" + permission + "), pid:" + pid + ", uid:" + uid + " is over seas");
                return true;
            }
            int result = this.mVPS.checkPermission(permission, pid, uid, null);
            VivoPermissionService.printfInfo("PermissionController-->checkPermission (" + permission + "), pid:" + pid + ", uid:" + uid + ", result: " + result);
            return result == 1 || result == 5;
        }

        public String[] getPackagesForUid(int uid) {
            if (VivoPermissionService.mContext != null) {
                return VivoPermissionService.mContext.getPackageManager().getPackagesForUid(uid);
            }
            VivoPermissionService.printfQuatitiesLog("PermissionController-->getPackagesForUid mContext is null");
            return null;
        }

        public boolean isRuntimePermission(String permission) throws PackageManager.NameNotFoundException {
            if (permission != null && VivoPermissionService.mContext != null) {
                try {
                    PermissionInfo info = VivoPermissionService.mContext.getPackageManager().getPermissionInfo(permission, 0);
                    return info.protectionLevel == 1;
                } catch (PackageManager.NameNotFoundException nnfe) {
                    VSlog.e(VivoPermissionService.TAG, "PermissionController-->isRuntimePermission No such permission: " + permission, nnfe);
                }
            }
            return false;
        }

        public int getPackageUid(String packageName, int flags) {
            if (packageName != null && VivoPermissionService.mContext != null) {
                try {
                    return VivoPermissionService.mContext.getPackageManager().getPackageUid(packageName, flags);
                } catch (PackageManager.NameNotFoundException nnfe) {
                    VSlog.e(VivoPermissionService.TAG, "PermissionController-->getPackageUid : " + packageName, nnfe);
                    return -1;
                }
            }
            return -1;
        }

        public int noteOp(String op, int uid, String packageName) {
            return 0;
        }

        public int getPermissionType(String permission, int uid) throws Throwable {
            if (permission == null) {
                VivoPermissionService.printfQuatitiesLog("permission is null  uid: " + uid);
                return 2;
            }
            if (FtBuild.isOverSeas()) {
                VivoPermissionService.printfInfo("PermissionController-->checkPermission (" + permission + "), uid:" + uid + " is over seas");
                return 2;
            }
            int result = this.mVPS.checkPermission(permission, 0, uid, null);
            VivoPermissionService.printfInfo("PermissionController-->checkPermission (" + permission + "), uid:" + uid + ", result: " + result);
            if (result == 1) {
                return 2;
            }
            if (result == 2 || result == 3) {
                return 1;
            }
            if (result == 8) {
                return 3;
            }
            return 2;
        }

        public int getRemainingTime(int uid) {
            if (FtBuild.isOverSeas()) {
                VivoPermissionService.printfInfo("PermissionController-->getRemainingTime  uid:" + uid + " is over seas");
                return 3;
            }
            int remainingTime = ((AppOpsManagerInternal) LocalServices.getService(AppOpsManagerInternal.class)).getAppIsTopAndElapsedTime(uid);
            VivoPermissionService.printfInfo("PermissionController-->getRemainingTime  uid:" + uid + ", remainingTime: " + remainingTime);
            if (remainingTime < 0) {
                return 0;
            }
            return remainingTime;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:50:0x016d  */
    /* JADX WARN: Removed duplicated region for block: B:56:0x019c  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int checkPermission(java.lang.String r23, int r24, int r25, com.vivo.services.security.client.IVivoPermissionCallback r26) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 1033
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.security.server.VivoPermissionService.checkPermission(java.lang.String, int, int, com.vivo.services.security.client.IVivoPermissionCallback):int");
    }

    public String checkAppFilter(int userId, String sourceApp, String toApp) {
        enforcePermission();
        return this.mVAF.checkAppFilter(userId, sourceApp, toApp);
    }

    public void saveAppFilterRole(int userId, String sourceApp, String toApp, String role) {
        enforcePermission();
        this.mVAF.saveAppFilterRole(userId, sourceApp, toApp, role);
    }

    public void shutdownVivoAppFilter() {
        enforcePermission();
        this.mVAF.shutdownVivoAppFilter();
    }

    public void readAppFilterRole() {
        enforcePermission();
        this.mVAF.readAppFilterRole();
    }

    public void doForClearRole(int userId, String sourceApp) {
        enforcePermission();
        this.mVAF.doForClearRole(userId, sourceApp);
    }

    private void handleClipboard(String permission, int uid, String packageName, int configResult, PackageInfo appInfo) throws Throwable {
        long identity;
        if ("com.vivo.permission.clipboard.CLIPBOARD_WRITE".equals(permission)) {
            identity = Binder.clearCallingIdentity();
            try {
                try {
                    synchronized (this.mOpLock) {
                        try {
                            postDeniedNotification(permission, uid, packageName, configResult);
                            if (!needCheckPkg(appInfo)) {
                                printfQuatitiesLog("onOpNoted, op: 30, pkg: " + packageName + " is system app then return");
                                return;
                            }
                            if (isAppRecordPermissionAllow(packageName, uid)) {
                                printfQuatitiesLog("onOpNoted, op: 30, pkg: " + packageName + " is denied by user then return");
                                return;
                            }
                            int userId = UserHandle.getUserId(uid);
                            HashMap<Integer, Integer> permissionConfigMap = m5753getPermissionConfig(userId);
                            if (permissionConfigMap != null && permissionConfigMap.get(AppPermissionRecordListener.sOpRecordMap.get(30)) != null && permissionConfigMap.get(AppPermissionRecordListener.sOpRecordMap.get(30)).intValue() != 0) {
                                printfQuatitiesLog("onOpNoted, op: 30, pkg: " + packageName + " is denied by user permission config then return");
                                return;
                            }
                            if (!this.mLauncherPkgs.contains(packageName)) {
                                printfQuatitiesLog("onOpNoted, op: 30, pkg: " + packageName + " is denied by no launcher icon");
                                return;
                            }
                            long time = System.currentTimeMillis();
                            PackageOpInfo packageOpInfo = this.mPackageOpInfoPool.acquirePackageOpInfo(30, uid, packageName);
                            if (this.mSingleUploadTimeMap.containsKey(packageOpInfo) && this.mPackageOpTimesMap.containsKey(packageOpInfo)) {
                                long value = this.mSingleUploadTimeMap.get(packageOpInfo).longValue();
                                if (time - value <= 60000) {
                                    return;
                                }
                                this.mSingleUploadTimeMap.put(packageOpInfo, Long.valueOf(time));
                                this.mPackageOpTimesMap.put(packageOpInfo, 1);
                            } else {
                                this.mSingleUploadTimeMap.put(packageOpInfo, Long.valueOf(time));
                                this.mPackageOpTimesMap.put(packageOpInfo, 1);
                            }
                            printfQuatitiesLog("sync for pkg, code: 30, uid: " + uid + ", pkg: " + packageName + ", result: " + configResult + ", time: " + time + ", value: " + this.mSingleUploadTimeMap.get(packageOpInfo) + ", times: " + this.mPackageOpTimesMap.get(packageOpInfo));
                            this.mUiHandler.sendMessageDelayed(PooledLambda.obtainMessage(new VivoPermissionService$$ExternalSyntheticLambda0(), this, 30, Integer.valueOf(uid), packageName, Integer.valueOf(configResult), Long.valueOf(time), this.mPackageOpTimesMap.get(packageOpInfo)), 1000L);
                            return;
                        } catch (Throwable th) {
                            th = th;
                        }
                    }
                } catch (Throwable th2) {
                    th = th2;
                }
                throw th;
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }
        if (!"com.vivo.permission.clipboard.CLIPBOARD_READ".equals(permission)) {
            return;
        }
        identity = Binder.clearCallingIdentity();
        try {
            try {
                synchronized (this.mOpLock) {
                    try {
                        postDeniedNotification(permission, uid, packageName, configResult);
                        if (!needCheckPkg(appInfo)) {
                            try {
                            } catch (Throwable th3) {
                                th = th3;
                            }
                            try {
                                printfQuatitiesLog("onOpStarted, op: 29, pkg: " + packageName + " is system app then return");
                                return;
                            } catch (Throwable th4) {
                                th = th4;
                                throw th;
                            }
                        }
                        if (isAppRecordPermissionAllow(packageName, uid)) {
                            printfQuatitiesLog("onOpStarted, op: 29, pkg: " + packageName + " is denied by user then return");
                            return;
                        }
                        int userId2 = UserHandle.getUserId(uid);
                        HashMap<Integer, Integer> permissionConfigMap2 = m5753getPermissionConfig(userId2);
                        if (permissionConfigMap2 != null && permissionConfigMap2.get(AppPermissionRecordListener.sOpRecordMap.get(29)) != null && permissionConfigMap2.get(AppPermissionRecordListener.sOpRecordMap.get(29)).intValue() != 0) {
                            printfQuatitiesLog("onOpStarted, op: 29, pkg: " + packageName + " is denied by user permission config then return");
                            return;
                        }
                        if (!this.mLauncherPkgs.contains(packageName)) {
                            printfQuatitiesLog("onOpStarted, op: 29, pkg: " + packageName + " is denied by no launcher icon");
                            return;
                        }
                        long time2 = System.currentTimeMillis();
                        PackageOpInfo packageOpInfo2 = this.mPackageOpInfoPool.acquirePackageOpInfo(29, uid, packageName);
                        if (this.mSingleUploadTimeMap.containsKey(packageOpInfo2) && this.mPackageOpTimesMap.containsKey(packageOpInfo2)) {
                            long value2 = this.mSingleUploadTimeMap.get(packageOpInfo2).longValue();
                            if (time2 - value2 <= 60000) {
                                return;
                            }
                            this.mSingleUploadTimeMap.put(packageOpInfo2, Long.valueOf(time2));
                            this.mPackageOpTimesMap.put(packageOpInfo2, 1);
                        } else {
                            this.mSingleUploadTimeMap.put(packageOpInfo2, Long.valueOf(time2));
                            this.mPackageOpTimesMap.put(packageOpInfo2, 1);
                        }
                        printfQuatitiesLog("sync for pkg, code: 29, uid: " + uid + ", pkg: " + packageName + ", result: " + configResult + ", time: " + time2 + ", value: " + this.mSingleUploadTimeMap.get(packageOpInfo2) + ", times: " + this.mPackageOpTimesMap.get(packageOpInfo2));
                        this.mUiHandler.sendMessageDelayed(PooledLambda.obtainMessage(new VivoPermissionService$$ExternalSyntheticLambda0(), this, 29, Integer.valueOf(uid), packageName, Integer.valueOf(configResult), Long.valueOf(time2), this.mPackageOpTimesMap.get(packageOpInfo2)), 1000L);
                        return;
                    } catch (Throwable th5) {
                        th = th5;
                    }
                }
            } catch (Throwable th6) {
                th = th6;
            }
            try {
                throw th;
            } catch (Throwable th7) {
                th = th7;
                throw th;
            }
        } catch (Throwable th8) {
            th = th8;
        }
    }

    public int checkBlankPermission(String permission, int pid, int uid, IVivoPermissionCallback cb) {
        int userId = verifyIncomingUserId(UserHandle.getUserId(uid));
        long identity = Binder.clearCallingIdentity();
        try {
            PackageInfo appInfo = VivoPermissionManager.getInstance().getCallingPackageInfo(mContext, uid);
            Binder.restoreCallingIdentity(identity);
            if (appInfo == null || appInfo.applicationInfo == null) {
                printfQuatitiesLog("getCallingPackageInfo == null, then PERMISSION_GRANTED! uid:" + uid + " pid:" + pid);
                return 1;
            }
            printfDebug("start checkBlankPermission packageName=" + appInfo.packageName + " (" + permission + ") ;pid=" + pid + ";uid=" + uid);
            boolean isMonitorSystemApp = VivoPermissionManager.getInstance().needMonitorSystemApp();
            boolean isMonitorSystemUid = VivoPermissionManager.getInstance().needMonitorSystemUid();
            if (1 == DEBUG_CTS_TEST) {
                printfQuatitiesLog("debug mode,then PERMISSION_GRANTED");
                return 1;
            }
            if (uid == 0) {
                printfQuatitiesLog("root then PERMISSION_GRANTED!");
                return 1;
            }
            if (uid == 1000 && !isMonitorSystemUid) {
                printfQuatitiesLog("SYSTEM_UID then PERMISSION_GRANTED!");
                return 1;
            }
            if (isTestApp(appInfo.packageName)) {
                printfQuatitiesLog("test: " + appInfo.packageName + "; (" + permission + ") then PERMISSION_GRANTED!");
                return 1;
            }
            if (!needCheckPkg(appInfo) && !isMonitorSystemApp) {
                printfQuatitiesLog("no need Check: " + appInfo.packageName + "; (" + permission + ") then PERMISSION_GRANTED!");
                return 1;
            }
            boolean isIsolationedApp = getIsIsolationedApp(mContext.createContextAsUser(UserHandle.of(userId), 0), appInfo.packageName, userId);
            printfQuatitiesLog("checkBlankPermission() isIsolationedApp: " + isIsolationedApp);
            if (isIsolationedApp) {
                return 7;
            }
            return this.mVPC.checkConfigPermission(appInfo.packageName, permission, userId);
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(identity);
            throw th;
        }
    }

    public int checkCallingVivoNewBlankPermission(String permission, int pid, int uid) {
        int userId = UserHandle.getUserId(uid);
        long identity = Binder.clearCallingIdentity();
        try {
            PackageInfo appInfo = VivoPermissionManager.getInstance().getCallingPackageInfo(mContext, uid);
            if (appInfo != null && appInfo.applicationInfo != null) {
                printfDebug("start check calling blank permission packageName=" + appInfo.packageName + " (" + permission + "); pid=" + pid + "; uid=" + uid);
                if (UserHandle.getAppId(uid) != 0 && UserHandle.getAppId(uid) != 1000 && !VivoPermissionWhitelist.mNewBlankWhitePkgs.contains(appInfo.packageName)) {
                    if (VivoPermissionUtils.isFixedPermission(permission, appInfo.packageName, userId, mContext.getPackageManager())) {
                        printfQuatitiesLog("packageName=" + appInfo.packageName + " (" + permission + " is fixed permission); pid=" + pid + "; uid=" + uid);
                        return 2097152;
                    }
                    Binder.restoreCallingIdentity(identity);
                    if (isTestApp(appInfo.packageName)) {
                        printfQuatitiesLog("test: " + appInfo.packageName + "; (" + permission + ") then return real!");
                        return 2097152;
                    }
                    boolean isIsolationedApp = getIsIsolationedApp(mContext.createContextAsUser(UserHandle.of(userId), 0), appInfo.packageName, userId);
                    printfQuatitiesLog("check calling blank permission, is isolationed app? result: " + isIsolationedApp);
                    if (isIsolationedApp) {
                        return 1048576;
                    }
                    return this.mVPC.getBlankPermissionMode(appInfo.packageName, permission, userId);
                }
                printfQuatitiesLog("Special package: " + appInfo.packageName + " or uid:" + uid + " calling return real info!");
                return 2097152;
            }
            printfQuatitiesLog("getCallingPackageInfo == null, then return real! uid:" + uid);
            return 2097152;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public boolean checkNewBlankPermission(String permission, String packageName, int userId) {
        int appId = VivoPermissionUtils.getAppId(packageName);
        printfDebug("start check new blank permission packageName=" + packageName + ", appId: " + appId + " (" + permission + "); userId=" + userId);
        if (appId == 0 || appId == 1000 || VivoPermissionWhitelist.mNewBlankWhitePkgs.contains(packageName)) {
            printfQuatitiesLog("Special package: " + packageName + " or uid:" + appId + " check return real info!");
            return false;
        }
        long identity = Binder.clearCallingIdentity();
        try {
            if (VivoPermissionUtils.isFixedPermission(permission, packageName, userId, mContext.getPackageManager())) {
                printfQuatitiesLog("packageName=" + packageName + " (" + permission + " is fixed permission); userId=" + userId);
                return false;
            }
            Binder.restoreCallingIdentity(identity);
            boolean isIsolationedApp = getIsIsolationedApp(mContext.createContextAsUser(UserHandle.of(userId), 0), packageName, userId);
            printfQuatitiesLog("check new blank permission, is isolationed app? result: " + isIsolationedApp);
            if (!isIsolationedApp && this.mVPC.getBlankPermissionMode(packageName, permission, userId) != 1048576) {
                return false;
            }
            return true;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public synchronized int checkLANPermission(String permission, int pid, int uid, IVivoPermissionCallback cb) throws NoSuchFieldException {
        int uid2;
        boolean isMonitorSystemApp = VivoPermissionManager.getInstance().needMonitorSystemApp();
        boolean isMonitorSystemUid = VivoPermissionManager.getInstance().needMonitorSystemUid();
        long identity = Binder.clearCallingIdentity();
        try {
            PackageInfo appInfo = VivoPermissionManager.getInstance().getCallingPackageInfo(mContext, uid);
            Binder.restoreCallingIdentity(identity);
            if (appInfo != null && appInfo.applicationInfo != null) {
                if (isTestApp(appInfo.packageName)) {
                    printfQuatitiesLog("test: " + appInfo.packageName + "; (" + permission + ") then PERMISSION_GRANTED!");
                    return 1;
                }
                if (!this.mVisitLan && this.mVisitPidSet.contains(Integer.valueOf(pid))) {
                    printfQuatitiesLog("mVisitLan: " + this.mVisitLan + ", pid: " + pid + ", mVisitPidSet is contains pid(" + this.mVisitPidSet.contains(Integer.valueOf(pid)) + ")");
                    return this.mVisitLanResult;
                }
                if (this.mTimer == null) {
                    this.mTimer = new Timer();
                }
                if (1 == DEBUG_CTS_TEST) {
                    printfQuatitiesLog("debug mode,then PERMISSION_GRANTED");
                    return 1;
                }
                if (uid == 0) {
                    printfQuatitiesLog("root then PERMISSION_GRANTED!");
                    return 1;
                }
                if (uid == 1000 && !isMonitorSystemUid) {
                    printfQuatitiesLog("SYSTEM_UID then PERMISSION_GRANTED!");
                    return 1;
                }
                VivoPermissionType vpType = VivoPermissionType.getVPType(permission);
                if (vpType == VivoPermissionType.LAST) {
                    printfQuatitiesLog("permission=" + permission + "; It's VivoPermissionType.LAST, then PERMISSION_GRANTED!");
                    return 1;
                }
                if (vpType.getVPCategory() == VivoPermissionType.VivoPermissionCategory.OTHERS && vpType.getVPTypeId() != VivoPermissionType.RW_FILE.getVPTypeId()) {
                    printfQuatitiesLog("permission=" + permission + "; It's VivoPermissionCategory.OTHERS, then PERMISSION_GRANTED!");
                    return 1;
                }
                if (!needCheckPkg(appInfo) && !isMonitorSystemApp) {
                    printfQuatitiesLog("no need Check: " + appInfo.packageName + "; (" + permission + ") then PERMISSION_GRANTED!");
                    return 1;
                }
                if (!checkDoubleAppUserid(UserHandle.getUserId(uid))) {
                    uid2 = uid;
                } else {
                    printfQuatitiesLog("uid=" + uid + " is not owner user,adjust to owner user :" + UserHandle.getAppId(uid));
                    uid2 = UserHandle.getAppId(uid);
                }
                String packageName = appInfo.packageName;
                printfDebug("start checkPermission packageName=" + packageName + " (" + permission + ") ;pid=" + pid + ";uid=" + uid2);
                int uid3 = uid2;
                int configResult = waitConfirmPermission(pid, packageName, permission, cb, uid3);
                if (this.mLanTimer == null) {
                    this.mLanTimer = new LanTimer();
                }
                Field field = null;
                try {
                    field = TimerTask.class.getDeclaredField("state");
                } catch (NoSuchFieldException e) {
                    e.printStackTrace();
                }
                field.setAccessible(true);
                try {
                    field.set(this.mLanTimer, 0);
                } catch (IllegalAccessException e2) {
                    e2.printStackTrace();
                }
                this.mLanTimer.setmLanPid(pid);
                this.mLanTimer.setmVisitLan(false);
                this.mTimer.schedule(this.mLanTimer, 20000L);
                if (configResult == 1 || configResult == 5) {
                    this.mVisitLanResult = 1;
                } else if (configResult == 3) {
                    this.mVisitLanResult = 3;
                } else if (configResult == 6) {
                    this.mVisitLanResult = 1;
                } else {
                    this.mVisitLanResult = 2;
                }
                handleLAN(uid3, appInfo.packageName, this.mVisitLanResult);
                return this.mVisitLanResult;
            }
            printfQuatitiesLog("getCallingPackageInfo == null, then PERMISSION_GRANTED! uid:" + uid + " pid:" + pid);
            return 1;
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(identity);
            throw th;
        }
    }

    private void handleLAN(int uid, String packageName, int visitLanResult) {
        long identity = Binder.clearCallingIdentity();
        try {
            synchronized (this.mOpLock) {
                postDeniedNotification("android.permission.VISIT_LAN", uid, packageName, visitLanResult);
                if (isAppRecordPermissionAllow(packageName, uid)) {
                    printfQuatitiesLog("onOpNoted, op: " + AppOpsManager.getOpStrs()[201] + ", pkg: " + packageName + " is denied by user then return");
                    return;
                }
                if (getAppPermission(packageName).getPermissionResult(44) != 1) {
                    printfQuatitiesLog("onOpNoted, op: 201, pkg: " + packageName + " is denied by user then return");
                    return;
                }
                int userId = UserHandle.getUserId(uid);
                HashMap<Integer, Integer> permissionConfigMap = m5753getPermissionConfig(userId);
                if (permissionConfigMap != null && permissionConfigMap.get(AppPermissionRecordListener.sOpRecordMap.get(201)) != null && permissionConfigMap.get(AppPermissionRecordListener.sOpRecordMap.get(201)).intValue() != 0) {
                    printfQuatitiesLog("onOpNoted, op: 201, pkg: " + packageName + " is denied by user permission config then return");
                    return;
                }
                if (!this.mLauncherPkgs.contains(packageName)) {
                    printfQuatitiesLog("onOpNoted, op: 201, pkg: " + packageName + " is denied by no launcher icon");
                    return;
                }
                long time = System.currentTimeMillis();
                PackageOpInfo packageOpInfo = this.mPackageOpInfoPool.acquirePackageOpInfo(201, uid, packageName);
                if (this.mSingleUploadTimeMap.containsKey(packageOpInfo) && this.mPackageOpTimesMap.containsKey(packageOpInfo)) {
                    long value = this.mSingleUploadTimeMap.get(packageOpInfo).longValue();
                    if (time - value <= 60000) {
                        return;
                    }
                    this.mSingleUploadTimeMap.put(packageOpInfo, Long.valueOf(time));
                    this.mPackageOpTimesMap.put(packageOpInfo, 1);
                } else {
                    this.mSingleUploadTimeMap.put(packageOpInfo, Long.valueOf(time));
                    this.mPackageOpTimesMap.put(packageOpInfo, 1);
                }
                printfQuatitiesLog("sync for pkg, code: 201, uid: " + uid + ", pkg: " + packageName + ", result: " + visitLanResult + ", time: " + time + ", value: " + this.mSingleUploadTimeMap.get(packageOpInfo) + ", times: " + this.mPackageOpTimesMap.get(packageOpInfo));
                this.mUiHandler.sendMessageDelayed(PooledLambda.obtainMessage(new VivoPermissionService$$ExternalSyntheticLambda0(), this, 201, Integer.valueOf(uid), packageName, Integer.valueOf(visitLanResult), Long.valueOf(time), this.mPackageOpTimesMap.get(packageOpInfo)), 1000L);
            }
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    private class LanTimer extends TimerTask {
        private int lanPid;

        public LanTimer() {
        }

        public void setmLanPid(int pid) {
            this.lanPid = pid;
            VivoPermissionService.this.mVisitPidSet.add(Integer.valueOf(pid));
        }

        public void setmVisitLan(boolean visitLan) {
            VivoPermissionService.this.mVisitLan = visitLan;
        }

        @Override // java.util.TimerTask, java.lang.Runnable
        public void run() {
            VivoPermissionService.this.mVisitLan = true;
            VivoPermissionService.this.mVisitPidSet.remove(Integer.valueOf(this.lanPid));
        }
    }

    public List<VivoPermissionInfo> getSpecifiedPermAppList(int vpTypeId) {
        enforcePermission();
        int userId = verifyIncomingUserId(UserHandle.getUserId(Binder.getCallingUid()));
        printfQuatitiesLog("getSpecifiedPermAppList userId = " + userId);
        List<VivoPermissionInfo> vpiList = this.mVPC.getSpecifiedPermAppList(vpTypeId, userId);
        long identity = Binder.clearCallingIdentity();
        try {
            for (VivoPermissionInfo vpi : vpiList) {
                this.mVPC.handleRuntimePermission(vpi.getPackageName(), false, userId);
            }
            return vpiList;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public List<VivoPermissionInfo> getTrustedAppList() {
        int userId = verifyIncomingUserId(UserHandle.getUserId(Binder.getCallingUid()));
        printfQuatitiesLog("getTrustedAppList userId = " + userId);
        return this.mVPC.getTrustedAppList(userId);
    }

    public List<VivoPermissionInfo> getMonitorAppList() {
        enforcePermission();
        int userId = verifyIncomingUserId(UserHandle.getUserId(Binder.getCallingUid()));
        printfQuatitiesLog("getMonitorAppList userId = " + userId);
        return this.mVPC.getMonitorAppList(userId);
    }

    public List<VivoPermissionInfo> getTrustedAppListForUserId(int userId) {
        enforcePermission();
        printfQuatitiesLog("getTrustedAppList userId = " + userId);
        return this.mVPC.getTrustedAppList(userId);
    }

    public List<VivoPermissionInfo> getMonitorAppListForUserId(int userId) {
        enforcePermission();
        printfQuatitiesLog("getMonitorAppList userId = " + userId);
        return this.mVPC.getMonitorAppList(userId);
    }

    public VivoPermissionInfo getAppPermission(String packageName) {
        int userId = verifyIncomingUserId(UserHandle.getUserId(Binder.getCallingUid()));
        printfDebug("getAppPermission userId = " + userId + ", pkg: " + packageName + ", callingUid: " + Binder.getCallingUid());
        long identity = Binder.clearCallingIdentity();
        try {
            this.mVPC.handleRuntimePermission(packageName, false, userId);
            Binder.restoreCallingIdentity(identity);
            return this.mVPC.getAppPermission(packageName, userId);
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(identity);
            throw th;
        }
    }

    public VivoPermissionInfo getAppPermission(String packageName, int uid) {
        int userId = verifyIncomingUserId(UserHandle.getUserId(uid));
        printfDebug("getAppPermission userId = " + userId + ", uid: " + uid + ", packageName: " + packageName);
        long identity = Binder.clearCallingIdentity();
        try {
            this.mVPC.handleRuntimePermission(packageName, false, userId);
            Binder.restoreCallingIdentity(identity);
            return this.mVPC.getAppPermission(packageName, userId);
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(identity);
            throw th;
        }
    }

    public VivoPermissionInfo getAppPermissionForUserId(String packageName, int userId) {
        printfDebug("getAppPermissionForUserId userId = " + userId + ", pkg: " + packageName);
        long identity = Binder.clearCallingIdentity();
        try {
            this.mVPC.handleRuntimePermission(packageName, false, userId);
            Binder.restoreCallingIdentity(identity);
            return this.mVPC.getAppPermission(packageName, userId);
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(identity);
            throw th;
        }
    }

    public boolean isAppRecordPermissionAllow(String packageName) {
        int userId = verifyIncomingUserId(UserHandle.getUserId(Binder.getCallingUid()));
        printfQuatitiesLog("isAppRecordPermissionAllow userId = " + userId + ", pkg: " + packageName + ", callinguid: " + Binder.getCallingUid());
        VivoPermissionInfo vpi = this.mVPC.getAppRecordPermission(packageName, userId);
        return (vpi == null || vpi.getPermissionResult(44) == 1) ? false : true;
    }

    public boolean isAppRecordPermissionAllow(String packageName, int uid) {
        int userId = verifyIncomingUserId(UserHandle.getUserId(uid));
        printfQuatitiesLog("isAppRecordPermissionAllow userId = " + userId + ", pkg: " + packageName + ", uid: " + uid);
        VivoPermissionInfo vpi = this.mVPC.getAppRecordPermission(packageName, userId);
        return (vpi == null || vpi.getPermissionResult(44) == 1) ? false : true;
    }

    public void setAppPermissionExt(VivoPermissionInfo vpi) {
        enforcePermission();
        int userId = verifyIncomingUserId(UserHandle.getUserId(Binder.getCallingUid()));
        printfQuatitiesLog("setAppPermissionExt userId = " + userId);
        this.mVPC.saveAppPermission(vpi, userId);
    }

    public void setAppPermissionExtForUserId(VivoPermissionInfo vpi, int userId) {
        enforcePermission();
        printfDebug("setAppPermissionExtForUserId userId = " + userId);
        this.mVPC.saveAppPermission(vpi, userId);
    }

    public void setAppPermission(String packageName, int vpTypeId, int result) {
        enforcePermission();
        int userId = UserHandle.getUserId(Binder.getCallingUid());
        printfDebug("setAppPermission packageName =" + packageName + " vpTypeId =" + vpTypeId + " result =" + result + ", userId = " + userId + ", callingUid: = " + Binder.getCallingUid());
        setAppPermissionForUserId(packageName, vpTypeId, result, userId);
    }

    public void setAppPermissionForUserId(String packageName, int vpTypeId, int result, final int userId) {
        enforcePermission();
        printfDebug("setAppPermissionForUserId packageName =" + packageName + " vpTypeId = " + vpTypeId + " result =" + result + ", userId = " + userId);
        if (vpTypeId == 8 || vpTypeId == 4 || vpTypeId == 10 || vpTypeId == 26) {
            this.mVPC.saveAppPermission(packageName, vpTypeId, result, userId);
        }
        this.mVPC.doForRuntimePermission(packageName, vpTypeId, result, userId);
        this.mVPC.saveAppPermission(packageName, vpTypeId, result, userId);
        AndroidPackage pkg = getPackageManagerInternalLocked().getPackage(packageName);
        if (pkg == null) {
            return;
        }
        if (result != 2) {
            this.mVPC.setOptionMode(packageName, vpTypeId, userId);
        }
        final int appId = UserHandle.getAppId(pkg.getUid());
        if (isVivoRuntimePermission(vpTypeId)) {
            if (result == 1 || result == 6 || result == 5) {
                getAppPermissionForUserId(packageName, userId).setIsFirst(true, vpTypeId);
            }
            if (result == 6) {
                this.mVPC.setIsOnetime(packageName, true, userId, vpTypeId);
                startVivoOneTimePermissionSession(packageName, userId, getOneTimePermissionsTimeout(), 100, 125, vpTypeId);
                this.mPackageManagerInt.writeSettings(false);
                this.mUiHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionService$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        VivoPermissionService.killUid(appId, userId, VivoPermissionService.KILL_APP_REASON_PERMISSIONS_REVOKED);
                    }
                });
            } else if (result == 3) {
                this.mPackageManagerInt.writeSettings(false);
                this.mUiHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionService$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        VivoPermissionService.killUid(appId, userId, VivoPermissionService.KILL_APP_REASON_PERMISSIONS_REVOKED);
                    }
                });
                this.mVPC.setIsOnetime(packageName, false, userId, vpTypeId);
            } else {
                this.mVPC.setIsOnetime(packageName, false, userId, vpTypeId);
            }
        }
        if (vpTypeId == 50) {
            killUid(appId, userId, "sensor permission changed to " + result);
        }
    }

    public static void killUid(int appId, int userId, String reason) {
        long identity = Binder.clearCallingIdentity();
        try {
            IActivityManager am = ActivityManager.getService();
            if (am != null) {
                try {
                    am.killUidForPermissionChange(appId, userId, reason);
                } catch (RemoteException e) {
                }
            }
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public void setAppPermission(String packageName, int vpTypeId, int result, int uid) {
        setAppPermission(packageName, vpTypeId, result, uid, true);
    }

    public void setAppPermission(String packageName, int vpTypeId, int result, int uid, boolean needRemenber) {
        enforcePermission();
        int userId = UserHandle.getUserId(uid);
        printfDebug("setAppPermission packageName =" + packageName + " vpTypeId =" + vpTypeId + " result =" + result + ", userId = " + userId + ", uid: = " + uid + ", needRemenber = " + needRemenber);
        this.mVPC.doForRuntimePermission(packageName, vpTypeId, result, userId);
        if (needRemenber) {
            this.mVPC.saveAppPermission(packageName, vpTypeId, result, userId);
        }
        if (isVivoRuntimePermission(vpTypeId)) {
            if (result == 1 || result == 6 || result == 5) {
                getAppPermission(packageName, uid).setIsFirst(true, vpTypeId);
            }
            if (result == 6) {
                this.mVPC.setIsOnetime(packageName, true, userId, vpTypeId);
                startVivoOneTimePermissionSession(packageName, userId, getOneTimePermissionsTimeout(), 100, 125, vpTypeId);
            } else if (result == 3) {
                this.mVPC.setIsOnetime(packageName, false, userId, vpTypeId);
            } else {
                this.mVPC.setIsOnetime(packageName, false, userId, vpTypeId);
            }
        }
    }

    private boolean isVivoRuntimePermission(int vpTypeId) {
        switch (vpTypeId) {
            case 33:
                return true;
            case 34:
                return true;
            case 35:
            default:
                return false;
            case 36:
                return true;
        }
    }

    public void setWhiteListApp(String packageName, boolean enable) {
        enforcePermission();
        int userId = verifyIncomingUserId(UserHandle.getUserId(Binder.getCallingUid()));
        printfQuatitiesLog("setWhiteListApp userId = " + userId + ", pkg: " + packageName + ", enable: " + enable);
        this.mVPC.grantAllRuntimePermissions(packageName, enable, userId);
        this.mVPC.setWhiteListApp(packageName, enable, userId);
    }

    public void setBlackListApp(String packageName, boolean enable) {
        enforcePermission();
        int userId = verifyIncomingUserId(UserHandle.getUserId(Binder.getCallingUid()));
        printfQuatitiesLog("setBlackListApp userId = " + userId + ", pkg: " + packageName + ", enable: " + enable);
        this.mVPC.setBlackListApp(packageName, enable, userId);
    }

    public void noteStartActivityProcess(String packageName) {
    }

    public boolean isBuildInThirdPartApp(String packageName) {
        int userId = verifyIncomingUserId(UserHandle.getUserId(Binder.getCallingUid()));
        printfQuatitiesLog("isBuildInThirdPartApp userId = " + userId);
        return this.mVPC.isBuildInThirdPartApp(packageName, userId);
    }

    public int getVPMVersion() {
        return 3;
    }

    public int getVPMDataBaseState() {
        int userId = verifyIncomingUserId(UserHandle.getUserId(Binder.getCallingUid()));
        printfQuatitiesLog("getVPMDataBaseState userId = " + userId);
        return this.mVPC.getDataBaseState(userId);
    }

    private void enforcePermission() {
        if (Binder.getCallingPid() == Process.myPid()) {
            return;
        }
        mContext.enforcePermission("android.permission.WRITE_SECURE_SETTINGS", Binder.getCallingPid(), Binder.getCallingUid(), null);
    }

    public boolean isCheckingPermission(int pid) {
        int uid = Process.getUidForPid(pid);
        synchronized (mPmsCheckingPermission) {
            if (mPmsCheckingPermission.contains(Integer.valueOf(pid))) {
                printfQuatitiesLog("isCheckingPermission pid=" + pid + " uid=" + uid + " pms checking");
                return true;
            }
            synchronized (this.mVPDMap) {
                int size = this.mVPDMap.size();
                printfInfo("isCheckingPermission pid=" + pid + " uid=" + uid + " size=" + size);
                if (size > 0) {
                    for (Map.Entry<String, VivoPermissionDialog> entry : this.mVPDMap.entrySet()) {
                        VivoPermissionDialog vpd = entry.getValue();
                        int callingUid = vpd.getCallingUid();
                        printfDebug("isCheckingPermission pid=" + pid + " uid=" + uid + " callingUid=" + callingUid);
                        if (callingUid == uid) {
                            return true;
                        }
                    }
                }
                synchronized (this.mPVDMap) {
                    int sizePVDMap = this.mPVDMap.size();
                    printfDebug("isCheckingPermission pid=" + pid + " uid=" + uid + " mPVDMap size=" + sizePVDMap);
                    if (sizePVDMap > 0) {
                        for (Map.Entry<String, PermissionVDialog> entryPVDMap : this.mPVDMap.entrySet()) {
                            PermissionVDialog pvd = entryPVDMap.getValue();
                            printfDebug("isCheckingPermission pid=" + pid + " uid=" + uid + " callingUid=" + pvd.getCallingUid());
                            if (pvd.getCallingUid() == uid) {
                                return true;
                            }
                        }
                    }
                    synchronized (this.mVPDMap3) {
                        int sizeThree = this.mVPDMap3.size();
                        if (sizeThree > 0) {
                            for (Map.Entry<String, VivoPermissionDeniedDialogModeThree> entryThree : this.mVPDMap3.entrySet()) {
                                VivoPermissionDeniedDialogModeThree vpdThree = entryThree.getValue();
                                printfQuatitiesLog("3isCheckingPermission pid=" + pid + " vpdThree.getCallingUid()=" + vpdThree.getCallingUid());
                                if (vpdThree.getCallingUid() == uid) {
                                    return true;
                                }
                            }
                        }
                        synchronized (this.mVDDMap) {
                            int sizeDelete = this.mVDDMap.size();
                            if (sizeDelete > 0) {
                                for (Map.Entry<String, VivoDeleteDialog> entryDelete : this.mVDDMap.entrySet()) {
                                    VivoDeleteDialog vdd = entryDelete.getValue();
                                    printfQuatitiesLog("delete isCheckingPermission uid=" + uid + " vdd.getCallingUid()=" + vdd.getCallingUid());
                                    if (vdd.getCallingUid() == uid) {
                                        return true;
                                    }
                                }
                            }
                            return false;
                        }
                    }
                }
            }
        }
    }

    public void setCheckPermission(int pid) {
        enforcePermission();
        synchronized (mPmsCheckingPermission) {
            mPmsCheckingPermission.add(Integer.valueOf(pid));
        }
    }

    public void removeCheckPermission(int pid) {
        enforcePermission();
        synchronized (mPmsCheckingPermission) {
            mPmsCheckingPermission.remove(Integer.valueOf(pid));
        }
    }

    public static boolean isScreenOn(Context context) {
        PowerManager powerManager = (PowerManager) context.getSystemService("power");
        boolean isScreenOn = powerManager.isScreenOn();
        return isScreenOn;
    }

    public boolean isKeyguardLocked() {
        if (this.mKeyguardManager == null) {
            this.mKeyguardManager = (KeyguardManager) mContext.getSystemService("keyguard");
        }
        return this.mKeyguardManager.isKeyguardLocked();
    }

    public static boolean isSuperPowerSaveOn() {
        return SystemProperties.getBoolean("sys.super_power_save", false);
    }

    private boolean isProcessForeground(int uid) {
        if (this.amInternal == null) {
            printfDebug("amInternal is null then return true");
            return true;
        }
        int processState = this.amInternal.getUidProcessState(uid);
        printfDebug("process state is " + processState);
        return processState >= 0 && processState <= 4;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isRunningForeground(String packageName) {
        long origId = Binder.clearCallingIdentity();
        ActivityManager am = (ActivityManager) mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        try {
            try {
                ComponentName cn = am.getRunningTasks(1).get(0).topActivity;
                Binder.restoreCallingIdentity(origId);
                String currentPackageName = cn.getPackageName();
                return !TextUtils.isEmpty(currentPackageName) && currentPackageName.equals(packageName);
            } catch (SecurityException e) {
                printfError(packageName + " requires android.permission.GET_TASKS fail,so consider isRunningForeground");
                e.printStackTrace();
                Binder.restoreCallingIdentity(origId);
                return true;
            }
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(origId);
            throw th;
        }
    }

    private String getVPDMapKey(String packageName, VivoPermissionType vpType) {
        String key = packageName + vpType;
        return key;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getVPDMapKey(String packageName, String permName) {
        String key = packageName + VivoPermissionType.getVPType(permName);
        return key;
    }

    private int waitConfirmPermission(int pid, String packageName, String permName, IVivoPermissionCallback cb, int uid) throws Throwable {
        int vpType;
        boolean isConfigResultDenied;
        int userId = verifyIncomingUserId(UserHandle.getUserId(uid));
        printfQuatitiesLog("waitConfirmPermission userId = " + userId);
        String currVPDMapKey = getVPDMapKey(packageName, permName);
        synchronized (mVPSLock) {
            try {
                try {
                    int configResult = this.mVPC.checkConfigPermission(packageName, permName, userId);
                    if (configResult == 2) {
                        isConfigResultDenied = true;
                    } else {
                        if (configResult == 1 || configResult == 7) {
                            printfInfo(permName + " of " + packageName + " was set GRANTED");
                            if (VivoPermissionType.getVPType(permName).getVPTypeId() == 30) {
                                VCD_VC_1(packageName, "1", "-1");
                            }
                            return 1;
                        }
                        if (configResult == 0) {
                            printfInfo(packageName + " has UNKNOWN PERMISSION:" + permName + ", but GRANTED");
                            return 1;
                        }
                        if (configResult == 6) {
                            if (this.mVPC.checkIsOneTime(packageName, permName, userId)) {
                                return 1;
                            }
                        } else if (configResult == 3 && (((vpType = VivoPermissionType.getVPType(permName).getVPTypeId()) == 33 || vpType == 34 || vpType == 36) && !isRunningForeground(packageName) && !VivoPermissionUtils.isDefaultInputMethodPkgRunning(mContext, packageName, userId))) {
                            printfInfo(packageName + " is requesting " + permName + ", but is not RunningForeground, just return WARNING");
                            return 3;
                        }
                        isConfigResultDenied = false;
                    }
                    try {
                        if (VivoPermissionType.getVPType(permName).getVPTypeId() == 30) {
                            if (isConfigResultDenied) {
                                VCD_VC_1(packageName, "2", "-1");
                                return 2;
                            }
                            if (isRunningForeground(packageName)) {
                                if (configResult == 5) {
                                    VCD_VC_1(packageName, InputExceptionReport.LEVEL_VERY_LOW, "1");
                                    return 1;
                                }
                            } else {
                                if (configResult == 3) {
                                    VCD_VC_1(packageName, "3", "0");
                                } else if (configResult == 5) {
                                    VCD_VC_1(packageName, InputExceptionReport.LEVEL_VERY_LOW, "0");
                                }
                                return 2;
                            }
                        }
                        if (configResult == 3 && VivoPermissionType.getVPType(permName).getVPTypeId() == 50) {
                            return 3;
                        }
                        if (configResult == 8 && VivoPermissionType.getVPType(permName).getVPTypeId() == 50) {
                            return 8;
                        }
                        if (isKeyguardLocked()) {
                            printfInfo(packageName + " is requesting " + permName + ", but KeyguardLocked11, so DENIED");
                            return 2;
                        }
                        if (isSuperPowerSaveOn()) {
                            printfInfo(packageName + " is requesting " + permName + ", but SuperPowerSaveOn, so DENIED");
                            return 2;
                        }
                        try {
                            if (configResult == 5) {
                                if (isProcessForeground(uid)) {
                                    return 1;
                                }
                                if ("android.permission.RECORD_AUDIO".equals(permName)) {
                                    return 1;
                                }
                                return VivoPermissionUtils.isDefaultInputMethodPkgRunning(mContext, packageName, userId) ? 1 : 2;
                            }
                            if (isConfigResultDenied) {
                                if (!isRunningForeground(packageName)) {
                                    printfInfo(packageName + " is requesting " + permName + ", but is not RunningForeground, just return DENIED");
                                    return 2;
                                }
                                printfInfo(permName + " of " + packageName + " was set DENIED");
                                return 2;
                            }
                            return showNewWarningDialogToChoose(packageName, permName, pid, uid, currVPDMapKey, cb);
                        } catch (Throwable th) {
                            th = th;
                            throw th;
                        }
                    } catch (Throwable th2) {
                        th = th2;
                    }
                } catch (Throwable th3) {
                    th = th3;
                }
            } catch (Throwable th4) {
                th = th4;
            }
        }
    }

    public void removeVPD(String key) {
        synchronized (this.mVPDMap) {
            if (this.mVPDMap.containsKey(key)) {
                this.mVPDMap.remove(key);
            }
        }
    }

    public void removePVD(String key) {
        VSlog.d(TAG, "removePVD, key: " + key);
        synchronized (this.mPVDMap) {
            if (this.mPVDMap.containsKey(key)) {
                this.mPVDMap.remove(key);
            }
        }
    }

    public void removeVDD(String key) {
        synchronized (this.mVDDMap) {
            if (this.mVDDMap.containsKey(key)) {
                this.mVDDMap.remove(key);
            }
        }
    }

    public void removeVPD1(String key) {
        synchronized (this.mVPDMap1) {
            if (this.mVPDMap1.containsKey(key)) {
                this.mVPDMap1.remove(key);
            }
        }
    }

    public void removeVPD2(String key) {
        synchronized (this.mVPDMap2) {
            if (this.mVPDMap2.containsKey(key)) {
                this.mVPDMap2.remove(key);
            }
        }
    }

    public void removeVPD3(String key) {
        synchronized (this.mVPDMap3) {
            if (this.mVPDMap3.containsKey(key)) {
                this.mVPDMap3.remove(key);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:108:0x01cd A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:18:0x0065 A[Catch: all -> 0x012c, TryCatch #4 {all -> 0x012c, blocks: (B:7:0x0030, B:16:0x0058, B:18:0x0065, B:20:0x0069), top: B:111:0x0030 }] */
    /* JADX WARN: Removed duplicated region for block: B:30:0x00dd A[Catch: all -> 0x0123, TRY_LEAVE, TryCatch #0 {all -> 0x0123, blocks: (B:22:0x0082, B:23:0x008a, B:25:0x0095, B:27:0x0099, B:28:0x00c1, B:30:0x00dd), top: B:104:0x0063 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int showWarningDialogToChoose(final java.lang.String r24, final java.lang.String r25, int r26, int r27, java.lang.String r28, com.vivo.services.security.client.IVivoPermissionCallback r29) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 651
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.security.server.VivoPermissionService.showWarningDialogToChoose(java.lang.String, java.lang.String, int, int, java.lang.String, com.vivo.services.security.client.IVivoPermissionCallback):int");
    }

    /* JADX WARN: Removed duplicated region for block: B:96:0x0145 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int showNewWarningDialogToChoose(final java.lang.String r22, final java.lang.String r23, int r24, int r25, java.lang.String r26, com.vivo.services.security.client.IVivoPermissionCallback r27) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 514
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.security.server.VivoPermissionService.showNewWarningDialogToChoose(java.lang.String, java.lang.String, int, int, java.lang.String, com.vivo.services.security.client.IVivoPermissionCallback):int");
    }

    private void showDeniedDialogToSetting(final String packageName, final String permName, int uid, String currVPDMapKey) throws Throwable {
        VivoPermissionType.getVPType(permName);
        synchronized (this.mVPDMap1) {
            try {
                try {
                    if (this.mVPDMap1.get(currVPDMapKey) == null) {
                        try {
                            final VivoPermissionDeniedDialogModeOne vpd = new VivoPermissionDeniedDialogModeOne(this, mContext, this.mUiHandler, packageName, permName, uid, currVPDMapKey);
                            this.mVPDMap1.put(currVPDMapKey, vpd);
                            this.mUiHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionService.6
                                @Override // java.lang.Runnable
                                public void run() {
                                    VivoPermissionService.printfQuatitiesLog("1 Showing VivoPermissionDeniedDialogModeOne: " + packageName + "; " + permName);
                                    vpd.show();
                                }
                            });
                        } catch (Throwable th) {
                            th = th;
                            throw th;
                        }
                    }
                } catch (Throwable th2) {
                    th = th2;
                }
            } catch (Throwable th3) {
                th = th3;
            }
        }
    }

    private void showDeniedDialogToChoose(final String packageName, final String permName, int uid, String currVPDMapKey) throws Throwable {
        VivoPermissionType.getVPType(permName);
        synchronized (this.mVPDMap2) {
            try {
                try {
                    if (this.mVPDMap2.get(currVPDMapKey) == null) {
                        try {
                            final VivoPermissionDeniedDialogModeTwo vpd = new VivoPermissionDeniedDialogModeTwo(this, mContext, this.mUiHandler, packageName, permName, uid, currVPDMapKey);
                            this.mVPDMap2.put(currVPDMapKey, vpd);
                            this.mUiHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionService.7
                                @Override // java.lang.Runnable
                                public void run() {
                                    VivoPermissionService.printfQuatitiesLog("2 Showing VivoPermissionDeniedDialogModeTwo: " + packageName + "; " + permName);
                                    vpd.show();
                                }
                            });
                        } catch (Throwable th) {
                            th = th;
                            throw th;
                        }
                    }
                } catch (Throwable th2) {
                    th = th2;
                }
            } catch (Throwable th3) {
                th = th3;
            }
        }
    }

    private int showDeniedDialogToChooseAndCountDown(final String packageName, final String permName, int uid, String currVPDMapKey, IVivoPermissionCallback cb) throws Throwable {
        final VivoPermissionDeniedDialogModeThree vpd;
        VivoPermissionType vpType = VivoPermissionType.getVPType(permName);
        synchronized (this.mVPDMap3) {
            try {
                VivoPermissionDeniedDialogModeThree vpd2 = this.mVPDMap3.get(currVPDMapKey);
                try {
                    if (vpd2 == null) {
                        if (vpType == VivoPermissionType.ACCESS_LOCATION) {
                            if (this.mCheckLocationBinderTimes.containsKey(currVPDMapKey)) {
                                this.mCheckLocationBinderTimes.remove(currVPDMapKey);
                            }
                            this.mCheckLocationBinderTimes.put(currVPDMapKey, 0);
                        }
                        vpd = new VivoPermissionDeniedDialogModeThree(this, mContext, this.mUiHandler, packageName, permName, uid, currVPDMapKey);
                        this.mVPDMap3.put(currVPDMapKey, vpd);
                        this.mUiHandler.post(new Runnable() { // from class: com.vivo.services.security.server.VivoPermissionService.8
                            @Override // java.lang.Runnable
                            public void run() {
                                VivoPermissionService.printfQuatitiesLog("3 Showing VivoPermissionDeniedDialogModeThree: " + packageName + "; " + permName);
                                vpd.show();
                            }
                        });
                    } else {
                        if (vpType == VivoPermissionType.ACCESS_LOCATION) {
                            if (this.mCheckLocationBinderTimes.containsKey(currVPDMapKey)) {
                                int binderCheckTimes = this.mCheckLocationBinderTimes.get(currVPDMapKey).intValue();
                                if (binderCheckTimes >= 3) {
                                    return 2;
                                }
                                this.mCheckLocationBinderTimes.remove(currVPDMapKey);
                                int binderCheckTimesAdd = binderCheckTimes + 1;
                                this.mCheckLocationBinderTimes.put(currVPDMapKey, Integer.valueOf(binderCheckTimesAdd));
                            } else {
                                printfError("3 check package:" + packageName + " location perm,but not have record");
                            }
                        }
                        vpd = vpd2;
                    }
                    String curThreadInfo = Thread.currentThread().toString();
                    synchronized (vpd) {
                        if (!vpd.isPermissionConfirmed()) {
                            if (cb != null) {
                                vpd.registerCallback(cb);
                                printfQuatitiesLog("3 AsyncModeConfirm: return WARNING to Client!");
                                return 3;
                            }
                            try {
                                printfQuatitiesLog("3 Waiting ThreadInfo: " + curThreadInfo + "; " + packageName + "; " + permName);
                                vpd.wait(25000L);
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }
                            if (!vpd.isPermissionConfirmed()) {
                                printfQuatitiesLog("3 wait 25s timeout");
                                vpd.handleWaitTimeOut();
                            }
                        }
                        int result = vpd.getPermissionResult(permName);
                        printfQuatitiesLog("3 Finishing ThreadInfo: " + curThreadInfo + "; " + packageName + "; " + permName + "=" + result);
                        return result;
                    }
                } catch (Throwable th) {
                    th = th;
                    throw th;
                }
            } catch (Throwable th2) {
                th = th2;
            }
        }
    }

    private void registerBroadcastReceiver() {
        if (this.mVPR == null) {
            this.mVPR = new VivoPermissionReceiver(this);
        }
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.PACKAGE_ADDED");
        intentFilter.addAction("android.intent.action.PACKAGE_REMOVED");
        intentFilter.addAction("android.intent.action.PACKAGE_REPLACED");
        intentFilter.addAction("android.intent.action.PACKAGE_DATA_CLEARED");
        intentFilter.addDataScheme("package");
        mContext.registerReceiverAsUser(this.mVPR, UserHandle.ALL, intentFilter, null, mVivoPermHandler);
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.intent.action.USER_ADDED");
        filter.addAction("android.intent.action.USER_REMOVED");
        filter.addAction(ACTION_DO_NOT_POP_AGAIN);
        filter.addAction(ACTION_ENABLE_FUNC);
        filter.addAction("android.intent.action.USER_SWITCHED");
        mContext.registerReceiverAsUser(new BroadcastReceiver() { // from class: com.vivo.services.security.server.VivoPermissionService.9
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                VivoPermissionService.printfDebug("add onReceive = " + intent);
                if (action.equals("android.intent.action.USER_ADDED")) {
                    VivoPermissionService.this.mVPC.doForUserInit(intent.getIntExtra("android.intent.extra.user_handle", ProcessList.INVALID_ADJ));
                    return;
                }
                if (action.equals("android.intent.action.USER_REMOVED")) {
                    int user = intent.getIntExtra("android.intent.extra.user_handle", ProcessList.INVALID_ADJ);
                    VivoPermissionService.this.mVPC.doForUserRemoved(user);
                    VivoPermissionService.this.mVAF.doForUserRemoved(user);
                    return;
                }
                if (action.equals(VivoPermissionService.ACTION_ENABLE_FUNC)) {
                    int serverUid = intent.getIntExtra(SensorPrivacyRecordEntry.COLUMN_FUNC, ProcessList.INVALID_ADJ);
                    switch (serverUid) {
                        case 1041:
                            if (VivoPermissionService.this.mSensorPrivacyManager != null) {
                                VivoPermissionService.this.mSensorPrivacyManager.setSensorPrivacyForProfileGroup(5, 1, false);
                            }
                            VivoPermissionService.this.setXspacePrivacy("audio", true);
                            VivoPermissionService.this.cancelNotification("audio");
                            break;
                        case 1047:
                            if (VivoPermissionService.this.mSensorPrivacyManager != null) {
                                VivoPermissionService.this.mSensorPrivacyManager.setSensorPrivacyForProfileGroup(5, 2, false);
                            }
                            VivoPermissionService.this.setXspacePrivacy("camera", true);
                            VivoPermissionService.this.cancelNotification("camera");
                            break;
                        default:
                            VivoPermissionService.this.setXspacePrivacy("location", true);
                            VivoPermissionService.this.cancelNotification("location");
                            break;
                    }
                    return;
                }
                if (action.equals(VivoPermissionService.ACTION_DO_NOT_POP_AGAIN)) {
                    int serverUid2 = intent.getIntExtra(SensorPrivacyRecordEntry.COLUMN_FUNC, ProcessList.INVALID_ADJ);
                    intent.getStringExtra("package");
                    switch (serverUid2) {
                        case 1041:
                            VivoPermissionService.this.mXspacePackageMap.put("audio", false);
                            VivoPermissionService.this.cancelNotification("audio");
                            break;
                        case 1047:
                            VivoPermissionService.this.mXspacePackageMap.put("camera", false);
                            VivoPermissionService.this.cancelNotification("camera");
                            break;
                        default:
                            VivoPermissionService.this.mXspacePackageMap.put("location", false);
                            VivoPermissionService.this.cancelNotification("location");
                            break;
                    }
                    return;
                }
                if (action.equals("android.intent.action.USER_SWITCHED")) {
                    VivoPermissionService.this.mVPC.systemColorWheelChangeObserverInit(intent.getIntExtra("android.intent.extra.user_handle", ProcessList.INVALID_ADJ));
                }
            }
        }, UserHandle.ALL, filter, null, mVivoPermHandler, 4);
    }

    private void unregisterBroadcastReceiver() {
        if (this.mVPR != null) {
            mContext.unregisterReceiver(this.mVPR);
            this.mVPR = null;
        }
    }

    public void dismissAllDialog() {
        int sizePvdMap = this.mPVDMap.size();
        if (sizePvdMap > 0) {
            HashMap<String, PermissionVDialog> pvdMapBackUp = (HashMap) this.mPVDMap.clone();
            for (Map.Entry<String, PermissionVDialog> entryPvdMap : pvdMapBackUp.entrySet()) {
                PermissionVDialog pvd = entryPvdMap.getValue();
                pvd.dismiss();
            }
            pvdMapBackUp.clear();
        }
        int size = this.mVPDMap.size();
        if (size > 0) {
            HashMap<String, VivoPermissionDialog> vpdMapBackUp = (HashMap) this.mVPDMap.clone();
            for (Map.Entry<String, VivoPermissionDialog> entry : vpdMapBackUp.entrySet()) {
                VivoPermissionDialog vpd = entry.getValue();
                vpd.dismiss();
            }
            vpdMapBackUp.clear();
        }
    }

    public int checkConfigDeniedMode(String packageName, String permName) {
        int userId = verifyIncomingUserId(UserHandle.getUserId(Binder.getCallingUid()));
        printfQuatitiesLog("checkConfigDeniedMode userId = " + userId);
        return this.mVPC.checkConfigDeniedMode(packageName, permName, userId);
    }

    public void setConfigDeniedMode(String packageName, String permName, int deniedMode) {
        int userId = verifyIncomingUserId(UserHandle.getUserId(Binder.getCallingUid()));
        printfQuatitiesLog("setConfigDeniedMode userId = " + userId);
        this.mVPC.setConfigDeniedMode(packageName, permName, deniedMode, userId);
    }

    public void setConfigDeniedMode(String packageName, String permName, int deniedMode, int uid) {
        int userId = verifyIncomingUserId(UserHandle.getUserId(uid));
        printfQuatitiesLog("setConfigDeniedMode userId = " + userId);
        this.mVPC.setConfigDeniedMode(packageName, permName, deniedMode, userId);
    }

    public void updateForPackageReplaced(String packageName, int userId) {
        int userId2 = verifyIncomingUserId(userId);
        printfQuatitiesLog("updateForPackageReplaced userId = " + userId2);
        this.mVPC.updateForPackageReplaced(packageName, userId2);
    }

    public void updateForPackageRemoved(String packageName, int userId) {
        int userId2 = verifyIncomingUserId(userId);
        printfQuatitiesLog("updateForPackageRemoved userId = " + userId2);
        this.mVPC.updateForPackageRemoved(packageName, userId2);
        setLauncherApp();
    }

    public void updateForPackageAdded(String packageName, boolean grantPermissions, int userId) {
        int userId2 = verifyIncomingUserId(userId);
        printfQuatitiesLog("updateForPackageAdded userId = " + userId2);
        this.mVPC.updateForPackageAdded(packageName, grantPermissions, userId2);
        setLauncherApp();
    }

    public static void printfDebug(String msg) {
        if (DEBUG_VPS) {
            if (VivoPermissionManager.ENG || VivoPermissionManager.IS_LOG_CTRL_OPEN || PRINTF_DEBUG) {
                VSlog.d(TAG, msg);
            }
        }
    }

    public static void printfInfo(String msg) {
        if (DEBUG_VPS) {
            VSlog.i(TAG, msg);
        }
    }

    public static void printfError(String msg) {
        if (DEBUG_VPS) {
            VSlog.e(TAG, msg);
        }
    }

    public static void printfQuatitiesLog(String msg) {
        if (PRINTF_DEBUG) {
            VSlog.d(TAG, msg);
        }
    }

    public int checkOnePermission(String packageName, String perm, int uid) {
        return this.mVPC.checkOnePermission(packageName, perm, uid);
    }

    public boolean setOnePermission(String packageName, String perm, int uid, boolean granted) {
        enforcePermission();
        return this.mVPC.setOnePermission(packageName, perm, uid, granted);
    }

    public boolean setOnePermissionExt(String packageName, String perm, int uid, int result) {
        printfQuatitiesLog("setOnePermissionExt,packageName: " + packageName + ", perm: " + perm + ", result: " + result);
        enforcePermission();
        return this.mVPC.setOnePermissionExt(packageName, perm, uid, result);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:23:0x0046  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static boolean needHandleGroup(java.lang.String r3) {
        /*
            int r0 = r3.hashCode()
            r1 = 0
            r2 = 1
            switch(r0) {
                case -1674700861: goto L3c;
                case 441496538: goto L32;
                case 784519842: goto L28;
                case 952819282: goto L1e;
                case 958655846: goto L14;
                case 2133799037: goto La;
                default: goto L9;
            }
        L9:
            goto L46
        La:
            java.lang.String r0 = "com.android.voicemail.permission.ADD_VOICEMAIL"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = r2
            goto L47
        L14:
            java.lang.String r0 = "android.permission.READ_CELL_BROADCASTS"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = r1
            goto L47
        L1e:
            java.lang.String r0 = "android.permission.PROCESS_OUTGOING_CALLS"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 3
            goto L47
        L28:
            java.lang.String r0 = "android.permission.USE_SIP"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 2
            goto L47
        L32:
            java.lang.String r0 = "android.permission.ACCEPT_HANDOVER"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 5
            goto L47
        L3c:
            java.lang.String r0 = "android.permission.ANSWER_PHONE_CALLS"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L9
            r0 = 4
            goto L47
        L46:
            r0 = -1
        L47:
            switch(r0) {
                case 0: goto L4b;
                case 1: goto L4b;
                case 2: goto L4b;
                case 3: goto L4b;
                case 4: goto L4b;
                case 5: goto L4b;
                default: goto L4a;
            }
        L4a:
            return r1
        L4b:
            return r2
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.security.server.VivoPermissionService.needHandleGroup(java.lang.String):boolean");
    }

    PackageManagerInternal getPackageManagerInternalLocked() {
        if (this.mPackageManagerInt == null) {
            this.mPackageManagerInt = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
        }
        return this.mPackageManagerInt;
    }

    public boolean isTestApp(String pkg) {
        try {
            PackageManagerInternal pmil = getPackageManagerInternalLocked();
            boolean isTest = pmil.isTestApp(pkg);
            return isTest;
        } catch (Exception e) {
            printfError("errors " + e);
            return false;
        }
    }

    public boolean isHiddenApplication(String pkgName, int userId) throws NoSuchMethodException, SecurityException {
        try {
            PackageManager pm = mContext.getPackageManager();
            if (pm.getClass() == null) {
                return false;
            }
            Method mtd = pm.getClass().getMethod("getVHiddenApplicaiton", String.class, Integer.TYPE);
            int result = ((Integer) mtd.invoke(pm, pkgName, Integer.valueOf(userId))).intValue();
            if (result == 1) {
                return false;
            }
            return true;
        } catch (Exception e) {
            printfError("errors " + e);
            return false;
        }
    }

    public void systemReady() {
    }

    public int verifyIncomingUserId(int userId) {
        return userId;
    }

    public boolean checkDoubleAppUserid(int userId) {
        return false;
    }

    public boolean needCheckPkg(PackageInfo pi) {
        if (pi != null && pi.applicationInfo != null) {
            if (pi.applicationInfo.isSystemApp() || pi.applicationInfo.isUpdatedSystemApp() || pi.applicationInfo.isPrivilegedApp()) {
                return false;
            }
            return true;
        }
        return true;
    }

    class VivoPermHandler extends Handler {
        public VivoPermHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws Exception {
            super.handleMessage(msg);
            switch (msg.what) {
                case 1:
                    synchronized (VivoPermissionService.this.mCheckDeleteState) {
                        VivoPermissionService.this.mCheckDeleteState.remove(msg.arg1 + "");
                    }
                    return;
                case 2:
                    int uid = msg.arg2;
                    if (uid > 10000) {
                        long identity = Binder.clearCallingIdentity();
                        try {
                            PackageInfo appInfo = VivoPermissionManager.getInstance().getCallingPackageInfo(VivoPermissionService.mContext, uid);
                            if (appInfo == null || appInfo.packageName == null) {
                                VivoPermissionService.printfQuatitiesLog("getCallingPackageInfo == null");
                                return;
                            }
                            if (appInfo.applicationInfo.targetSdkVersion >= 23) {
                                String packageName = appInfo.packageName;
                                if (VivoPermissionService.this.isTestApp(packageName)) {
                                    VivoPermissionService.printfQuatitiesLog("test: " + packageName);
                                    return;
                                }
                                if (!VivoPermissionService.this.needCheckPkg(appInfo)) {
                                    VivoPermissionService.printfQuatitiesLog("vivo App: " + packageName);
                                    return;
                                }
                                if (VivoPermissionService.this.checkOnePermission(packageName, "android.permission.READ_PHONE_STATE", uid) == 2) {
                                    if (!VivoPermissionService.this.isVivoImeiPkg(packageName)) {
                                        VivoPermissionService.printfQuatitiesLog("no need: " + packageName);
                                        return;
                                    }
                                    VivoPermissionInfo vpi = VivoPermissionService.this.getAppPermission(packageName, uid);
                                    int vpid = VivoPermissionType.getVPType("android.permission.READ_PHONE_STATE").getVPTypeId();
                                    if ((VivoPermissionService.this.needShowImeiTipsDialogOne(vpi, vpid) || VivoPermissionService.this.needShowImeiTipsDialogTwo(vpi, vpid)) && VivoPermissionService.this.isRunningForeground(packageName)) {
                                        VivoPermissionService.this.showWarningDialogToChoose(packageName, "android.permission.READ_PHONE_STATE", msg.arg1, uid, VivoPermissionService.this.getVPDMapKey(packageName, "android.permission.READ_PHONE_STATE"), null);
                                        return;
                                    }
                                    return;
                                }
                                return;
                            }
                            return;
                        } finally {
                            Binder.restoreCallingIdentity(identity);
                        }
                    }
                    return;
                case 3:
                    VivoPermissionService.this.getconfig();
                    VivoPermissionService.this.retryCount++;
                    return;
                default:
                    return;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getconfig() throws Exception {
        ContentResolver resolver = mContext.getContentResolver();
        String[] selectionArgs = {"VivoImeiApps", "2", "2.5"};
        Cursor cursor = null;
        try {
            try {
                cursor = resolver.query(Uri.parse(NotificationBadBehaviorManager.CONFIGSYSTEM_URI), null, null, selectionArgs, null);
                if (cursor != null) {
                    cursor.moveToFirst();
                    if (cursor.getCount() > 0) {
                        while (!cursor.isAfterLast()) {
                            byte[] filecontent = cursor.getBlob(3);
                            loadPkgs(filecontent);
                            cursor.moveToNext();
                        }
                    }
                } else if (this.retryCount < 4) {
                    if (mVivoPermHandler.hasMessages(3)) {
                        mVivoPermHandler.removeMessages(3);
                    }
                    mVivoPermHandler.sendEmptyMessageDelayed(3, 300000L);
                }
            } catch (Exception e) {
                printfError("getconfig = " + e);
            }
            closeQuietly(cursor);
            cursor = cursor;
            String[] selectionArgs1 = {"vivoimei", "1", "1.0"};
            try {
                try {
                    Cursor cursor2 = resolver.query(Uri.parse(NotificationBadBehaviorManager.CONFIGSYSTEM_URI), null, null, selectionArgs1, null);
                    if (cursor2 != null) {
                        cursor2.moveToFirst();
                        if (cursor2.getCount() > 0) {
                            while (!cursor2.isAfterLast()) {
                                byte[] filecontent2 = cursor2.getBlob(3);
                                loadConfig(filecontent2);
                                cursor2.moveToNext();
                            }
                        }
                    } else if (this.retryCount < 4) {
                        if (mVivoPermHandler.hasMessages(3)) {
                            mVivoPermHandler.removeMessages(3);
                        }
                        mVivoPermHandler.sendEmptyMessageDelayed(3, 300000L);
                    }
                } catch (Exception e2) {
                    printfError("getconfig = " + e2);
                }
            } finally {
            }
        } finally {
        }
    }

    private void loadPkgs(byte[] bytes) throws Exception {
        InputStream inputStream = null;
        ArraySet<String> tempSets = new ArraySet<>();
        try {
            if (bytes == null) {
                return;
            }
            try {
                try {
                    XmlPullParserFactory pullFactory = XmlPullParserFactory.newInstance();
                    XmlPullParser parser = pullFactory.newPullParser();
                    inputStream = new ByteArrayInputStream(bytes);
                    parser.setInput(inputStream, "utf-8");
                    tempSets.clear();
                    for (int eventCode = parser.getEventType(); eventCode != 1; eventCode = parser.next()) {
                        switch (eventCode) {
                            case 2:
                                String name = parser.getName();
                                if (TextUtils.equals(name, "package")) {
                                    String pkgName = parser.nextText();
                                    if (!TextUtils.isEmpty(pkgName)) {
                                        tempSets.add(pkgName);
                                    }
                                    break;
                                } else {
                                    break;
                                }
                        }
                    }
                    synchronized (this.vivoImeiSets) {
                        this.vivoImeiSets.clear();
                        this.vivoImeiSets.addAll((ArraySet<? extends String>) tempSets);
                    }
                } catch (Exception e) {
                    printfError("loadPkgs = " + e);
                }
            } catch (XmlPullParserException xmle) {
                printfError("XmlPullParserException = " + xmle);
            }
        } finally {
            closeQuietly(inputStream);
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    private void loadConfig(byte[] bytes) throws Exception {
        InputStream inputStream = null;
        try {
            if (bytes == null) {
                return;
            }
            try {
                XmlPullParserFactory pullFactory = XmlPullParserFactory.newInstance();
                XmlPullParser parser = pullFactory.newPullParser();
                inputStream = new ByteArrayInputStream(bytes);
                parser.setInput(inputStream, "utf-8");
                for (int eventCode = parser.getEventType(); eventCode != 1; eventCode = parser.next()) {
                    switch (eventCode) {
                        case 0:
                        case 1:
                        default:
                        case 2:
                            String name = parser.getName();
                            if (TextUtils.equals(name, "shwo-dialog-one")) {
                                String count = parser.getAttributeValue(null, "counts");
                                if (!TextUtils.isEmpty(count)) {
                                    this.showIMIEOneTipsLimit = Integer.parseInt(count);
                                }
                            } else {
                                if (TextUtils.equals(name, "shwo-dialog-two")) {
                                    String count2 = parser.getAttributeValue(null, "counts");
                                    if (!TextUtils.isEmpty(count2)) {
                                        this.showIMIETwoTipsLimit = Integer.parseInt(count2);
                                    }
                                }
                            }
                    }
                }
            } catch (XmlPullParserException xmle) {
                printfError("XmlPullParserException = " + xmle);
            } catch (Exception e) {
                printfError("loadPkgs = " + e);
            }
        } finally {
            closeQuietly(inputStream);
        }
    }

    public boolean isVivoImeiPkg(String pkg) {
        if (TextUtils.isEmpty(pkg)) {
            return false;
        }
        if (isBuildInThirdPartApp(pkg)) {
            return true;
        }
        synchronized (this.vivoImeiSets) {
            return isInstallTrustPkgs(pkg) && this.vivoImeiSets.contains(pkg);
        }
    }

    public boolean isInstallTrustPkgs(String pkg) {
        String installResource = "";
        try {
            installResource = mContext.getPackageManager().getInstallerPackageName(pkg);
        } catch (IllegalArgumentException e) {
            printfError("error-->" + e);
        }
        return !TextUtils.isEmpty(installResource) && installtrustSets.contains(installResource);
    }

    public boolean needShowImeiTipsDialogOne(VivoPermissionInfo vpi, int typeId) {
        return false;
    }

    public boolean needShowImeiTipsDialogTwo(VivoPermissionInfo vpi, int typeId) {
        return false;
    }

    private class CheckDeleteState {
        private long checkTime;
        private boolean grant;

        public CheckDeleteState(boolean grant, long time) {
            this.grant = grant;
            this.checkTime = time;
        }

        public boolean isDeleteGrant() {
            return this.grant;
        }

        public boolean isNeedCheck() {
            if (SystemClock.elapsedRealtime() - this.checkTime > 300000) {
                return true;
            }
            return false;
        }

        public void setDeleteGrant(boolean grant, long time) {
            this.grant = grant;
            this.checkTime = time;
        }
    }

    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (DumpUtils.checkDumpAndUsageStatsPermission(mContext, TAG, pw)) {
            pw.println("VPS dump:");
            pw.println("showIMIEOneTipsLimit = " + this.showIMIEOneTipsLimit);
            pw.println("showIMIETwoTipsLimit = " + this.showIMIETwoTipsLimit);
            int opti = 0;
            while (opti < args.length) {
                String opt = args[opti];
                opti++;
                if ("-p".equals(opt) || "package".equals(opt)) {
                    if (opti < args.length) {
                        String pkg = args[opti];
                        opti++;
                        pw.println("pkg = " + pkg);
                        pw.println("isTestApp = " + isTestApp(pkg));
                        if (opti < args.length) {
                            String perm = args[opti];
                            pw.println("checkConfigPermission = " + this.mVPC.checkConfigPermission(pkg, perm, 0));
                        }
                    }
                } else if ("log".equals(opt)) {
                    configLogTag(pw, args, opti);
                } else if ("startwatch".equals(opt)) {
                    pw.println("start watch");
                    startWatching();
                } else if ("stopwatch".equals(opt)) {
                    pw.println("stop watch");
                    stopWatching();
                }
            }
        }
    }

    private void configLogTag(PrintWriter pw, String[] args, int opti) {
        if (args.length <= opti) {
            if (pw != null) {
                pw.println("  Invalid argument!");
                return;
            }
            return;
        }
        String type = args[opti];
        String zone = "";
        if (VivoMultiLandsConstants.CLIENT_ENABLE.equals(type) || "disable".equals(type)) {
            if (args.length <= opti + 1) {
                if (pw != null) {
                    pw.println("  Invalid argument!");
                    return;
                }
                return;
            }
            zone = args[opti + 1];
        }
        boolean on = false;
        if ("disable".equals(type)) {
            on = false;
        } else if (VivoMultiLandsConstants.CLIENT_ENABLE.equals(type)) {
            on = true;
        } else if ("list".equals(type)) {
            pw.print(" 1 . PRINTF_DEBUG = ");
            pw.println(PRINTF_DEBUG);
        }
        if ("1".equals(zone)) {
            PRINTF_DEBUG = on;
            pw.print("PRINTF_DEBUG = ");
            pw.println(PRINTF_DEBUG);
            VivoSensorPrivacyService.DEBUG = on;
            pw.print("VivoSensorPrivacyService.DEBUG = ");
            pw.println(VivoSensorPrivacyService.DEBUG);
        }
    }

    private void VCD_VC_1(String pkg, String type, String isFg) {
    }

    public List<PermissionRecordInfo> queryByUid(int uid, String pkgName, long startTime, int limit, int offset) {
        if (!this.mSupportPermissionRecord) {
            return new ArrayList(0);
        }
        printfQuatitiesLog("begin to query by uid: " + uid + ", starttime: " + startTime + ", limit: " + limit + ", offset: " + offset);
        enforcePermission();
        return this.mVPC.queryByUid(uid, pkgName, startTime, limit, offset);
    }

    public List<PermissionRecordInfo> queryLimit(long startTime, int limit, int offset) {
        if (!this.mSupportPermissionRecord) {
            return new ArrayList(0);
        }
        enforcePermission();
        return this.mVPC.queryLimit(startTime, limit, offset);
    }

    public List<PermissionRecordInfo> queryByOps(int[] ops, long startTime, int limit, int offset) {
        if (!this.mSupportPermissionRecord) {
            return new ArrayList(0);
        }
        enforcePermission();
        return this.mVPC.queryByOps(ops, startTime, limit, offset);
    }

    public void deleteRecord(int op, String packageName, int userId) {
        enforcePermission();
        this.mVPC.deleteRecord(op, packageName, userId);
    }

    public void noteScreenShot(int uid, String packageName, int result) {
        if (!this.mSupportPermissionRecord) {
            return;
        }
        enforcePermission();
        this.mVPC.noteScreenShot(uid, packageName, result);
    }

    public void notePermissionRecord(int uid, String packageName, int result, int code) {
        if (!this.mSupportPermissionRecord) {
            return;
        }
        enforcePermission();
        this.mVPC.notePermissionRecord(uid, packageName, result, code);
    }

    public void setPermissionConfig(int op, int result, int userId) {
        enforcePermission();
        this.mVPC.setPermissionConfig(op, result, userId);
    }

    private void setLauncherApp() {
        List<ResolveInfo> launcherList = mContext.getPackageManager().queryIntentActivities(LAUNCHER_INTENT, 786432);
        for (ResolveInfo info : launcherList) {
            this.mLauncherPkgs.add(info.activityInfo.packageName);
        }
    }

    public ArraySet<String> getLauncherPackages() {
        enforcePermission();
        return this.mLauncherPkgs;
    }

    public boolean isLauncherIconApp(String packageName) {
        enforcePermission();
        if (this.mLauncherPkgs == null || this.mLauncherPkgs.isEmpty() || packageName == null) {
            return false;
        }
        return this.mLauncherPkgs.contains(packageName);
    }

    /* renamed from: getPermissionConfig, reason: merged with bridge method [inline-methods] */
    public HashMap<Integer, Integer> m5753getPermissionConfig(int userId) {
        enforcePermission();
        return this.mVPC.getPermissionConfig(userId);
    }

    public List<String> getPermissionWhiteList(int vpTypeId) {
        enforcePermission();
        if (vpTypeId == 33 || vpTypeId == 34) {
            return VivoPermissionWhitelist.mClipboardWhitePkgs;
        }
        if (vpTypeId == 45) {
            return VivoPermissionWhitelist.mInstallWhitePkgs;
        }
        return null;
    }

    public void startWatching() {
        if (!this.mSupportPermissionRecord) {
            printfQuatitiesLog("start watching but do not have the feature, then return");
            return;
        }
        if (this.mIsStartWatching) {
            return;
        }
        enforcePermission();
        printfQuatitiesLog("begin to start watching");
        this.mVPC.startWatchingOpStarted();
        this.mVPC.startWatchingNote();
        registerPermissionRecordReceiver();
        this.mIsStartWatching = true;
    }

    public void stopWatching() {
        if (!this.mSupportPermissionRecord) {
            printfQuatitiesLog("stop watching but do not have the feature, then return");
            return;
        }
        if (!this.mIsStartWatching) {
            return;
        }
        enforcePermission();
        printfQuatitiesLog("begin to stop watching");
        this.mVPC.stopWatchingOpStarted();
        this.mVPC.stoptWatchingNote();
        unRegisterPermissionRecordReceiver();
        this.mIsStartWatching = false;
    }

    public void deletePermissionRecordForUid(int uid) {
        if (!this.mSupportPermissionRecord) {
            printfQuatitiesLog("begin to delete permission record for uid but do not have the feature, then return");
        } else {
            printfQuatitiesLog("begin to delete permission record for uid: " + uid);
            this.mVPC.deletePermissionRecordForUid(uid);
        }
    }

    public void deletePermissionRecordForPackageName(String packageName) {
        if (!this.mSupportPermissionRecord) {
            printfQuatitiesLog("begin to delete permission record for packageName but do not have the feature, then return");
        } else {
            printfQuatitiesLog("begin to delete permission record for packageName: " + packageName);
            this.mVPC.deletePermissionRecordForPackageName(packageName);
        }
    }

    public int countByUid(int uid, String pkgName, long startTime) {
        if (!this.mSupportPermissionRecord) {
            printfQuatitiesLog("begin to count by uid but do not have the feature, then return -1");
            return -1;
        }
        printfQuatitiesLog("begin to get count by uid:  uid, starttime: " + startTime);
        return this.mVPC.countByUid(uid, pkgName, startTime);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setDeleteForOldDataAlarm() {
        printfQuatitiesLog("begin to set alarm");
        AlarmManager alarmManager = (AlarmManager) mContext.getSystemService("alarm");
        Intent intent = new Intent(PERMISSION_RECORD_ALARM_ACION);
        PendingIntent alarmIntent = PendingIntent.getBroadcast(mContext, 0, intent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        alarmManager.setRepeating(1, 60000 + System.currentTimeMillis(), 86400000L, alarmIntent);
    }

    private void registerPermissionRecordReceiver() {
        if (this.mPermissionRecordReceiver == null) {
            this.mPermissionRecordReceiver = new VivoPermissionRecordReceiver();
        }
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(PERMISSION_RECORD_ALARM_ACION);
        mContext.registerReceiver(this.mPermissionRecordReceiver, intentFilter, "android.permission.WRITE_SECURE_SETTINGS", mVivoPermHandler, 4);
    }

    private void unRegisterPermissionRecordReceiver() {
        if (this.mPermissionRecordReceiver == null) {
            return;
        }
        mContext.unregisterReceiver(this.mPermissionRecordReceiver);
    }

    private class VivoPermissionRecordReceiver extends BroadcastReceiver {
        private VivoPermissionRecordReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action;
            char c;
            VivoPermissionService.printfQuatitiesLog("PermissionRecordReceiver onReceive");
            if (intent == null || (action = intent.getAction()) == null) {
                return;
            }
            switch (action.hashCode()) {
                case -1188973762:
                    if (action.equals(VivoPermissionService.PERMISSION_RECORD_ALARM_ACION)) {
                        c = 0;
                        break;
                    }
                default:
                    c = 65535;
                    break;
            }
            switch (c) {
                case 0:
                    VivoPermissionService.printfQuatitiesLog("receive permission record alarm action, then we begin to delete for old data");
                    VivoPermissionService.this.mVPC.deleteForOldData();
                    break;
            }
        }
    }

    private static void closeQuietly(AutoCloseable closeable) throws Exception {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (RuntimeException rethrown) {
                throw rethrown;
            } catch (Exception e) {
            }
        }
    }

    public void notifyOneTimePermissionSessionTimeout(String mPackageName, int mUid, int typeId, int userId) {
        this.mVPC.removeOneTimePermission(mPackageName, mUid, typeId, userId);
    }

    private VivoOneTimePermissionUserManager getVivoOneTimePermissionUserManager(int userId, int typeId) {
        synchronized (this.mLock) {
            VivoOneTimePermissionUserManager vivoOneTimePermissionUserManager = this.mVivoOneTimePermissionUserManagers.get(typeId);
            if (vivoOneTimePermissionUserManager != null) {
                return vivoOneTimePermissionUserManager;
            }
            VivoOneTimePermissionUserManager vivoOneTimePermissionUserManager2 = new VivoOneTimePermissionUserManager(mContext.createContextAsUser(UserHandle.of(userId), 0), this);
            this.mVivoOneTimePermissionUserManagers.put(typeId, vivoOneTimePermissionUserManager2);
            vivoOneTimePermissionUserManager2.registerUninstallListener();
            return vivoOneTimePermissionUserManager2;
        }
    }

    private void startVivoOneTimePermissionSession(String packageName, int userId, long timeoutMillis, int importanceToResetTimer, int importanceToKeepSessionAlive, int typeId) {
        Objects.requireNonNull(packageName);
        PermissionController pc = new PermissionController(this);
        int uid = pc.getPackageUid(packageName, 0);
        long token = Binder.clearCallingIdentity();
        printfInfo("startVivoOneTimePermissionSession packageName = " + packageName + " typeId = " + typeId);
        try {
            getVivoOneTimePermissionUserManager(userId, typeId).startPackageOneTimeSession(packageName, timeoutMillis, -1L, typeId, userId, uid);
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private static long getOneTimePermissionsTimeout() {
        return DeviceConfig.getLong("permissions", PROPERTY_ONE_TIME_PERMISSIONS_TIMEOUT_MILLIS, 60000L);
    }

    public void stopOneTimePermissionSession(String packageName, int typeId) {
        Objects.requireNonNull(packageName);
        PermissionController pc = new PermissionController(this);
        int uid = pc.getPackageUid(packageName, 0);
        printfInfo("stopOneTimePermissionSession packageName = " + packageName + " typeId = " + typeId);
        long token = Binder.clearCallingIdentity();
        try {
            getVivoOneTimePermissionUserManager(UserHandle.getUserId(uid), typeId).stopPackageOneTimeSession(packageName, uid);
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void doSaveOp(int op, int uid, String packageName, int result, long time, int times) throws Throwable {
        Object obj;
        int result2;
        Object obj2 = this.mOpLock;
        synchronized (obj2) {
            try {
                try {
                    if (!isAppRecordPermissionAllow(packageName, uid)) {
                        switch (result) {
                            case 1:
                                result2 = 0;
                                break;
                            default:
                                result2 = 1;
                                break;
                        }
                        try {
                            int userId = UserHandle.getUserId(uid);
                            int uidState = ((AppOpsManagerInternal) LocalServices.getService(AppOpsManagerInternal.class)).getUidState(uid);
                            PermissionRecordInfo info = new PermissionRecordInfo(op, result2, time, uid, packageName, times, userId, uidState <= 500 ? 1 : 2, AppPermissionRecordListener.sOpRecordMap.get(Integer.valueOf(op)).intValue(), isLauncherIconApp(packageName), isKeyguardLocked());
                            this.mOperation.save(info);
                            return;
                        } catch (Throwable th) {
                            th = th;
                            obj = obj2;
                        }
                    } else {
                        try {
                            return;
                        } catch (Throwable th2) {
                            th = th2;
                            obj = obj2;
                        }
                    }
                } catch (Throwable th3) {
                    th = th3;
                    obj = obj2;
                }
            } catch (Throwable th4) {
                th = th4;
            }
            throw th;
        }
    }

    public void setXspacePrivacy(String func, boolean enable) {
        enforcePermission();
        this.mVPC.setXspacePrivacy(func, enable);
        cancelNotification(func);
    }

    public void setMainSpacePrivacy(String func, boolean enable) {
        enforcePermission();
        this.mVPC.setMainSpacePrivacy(func, enable);
    }

    public boolean isSensorPrivacyEnabled(int callingUid, String packageName) {
        if (callingUid == 0) {
            printfQuatitiesLog("root then PERMISSION_GRANTED!");
            return true;
        }
        if (callingUid <= 10000 && !VivoPermissionManager.getInstance().needMonitorSystemUid()) {
            printfQuatitiesLog("FIRST_APPLICATION_UID then PERMISSION_GRANTED!");
            return true;
        }
        long identity = Binder.clearCallingIdentity();
        boolean isLauncherIconApp = false;
        try {
            PackageInfo appInfo = VivoPermissionManager.getInstance().getCallingPackageInfo(mContext, callingUid);
            if (appInfo != null) {
                isLauncherIconApp = isLauncherIconApp(appInfo.packageName);
            }
            if (appInfo == null || appInfo.applicationInfo == null || isTestApp(appInfo.packageName)) {
                return true;
            }
            if (!needCheckPkg(appInfo) && !isLauncherIconApp && !VivoPermissionManager.getInstance().needMonitorSystemUid()) {
                return true;
            }
            return this.mVPC.isSensorPrivacyEnabled(callingUid, packageName);
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public boolean isXspaceSensorPrivacyEnabled(String func) {
        if (("camera".equals(func) || "audio".equals(func) || "location".equals(func)) && this.mVPC.isXspaceSensorPrivacyEnabled(func)) {
            this.mXspacePackageMap.put(func, true);
        }
        return this.mVPC.isXspaceSensorPrivacyEnabled(func);
    }

    public boolean isMainSpaceSensorPrivacyEnabled(String func) {
        return this.mVPC.isMainSpaceSensorPrivacyEnabled(func);
    }

    public void NotifyNotification(String packageName, int serverUid, boolean xEnabled, boolean mainEnabled) {
        String contentText;
        if (this.mNotify) {
            return;
        }
        String contentTitle = " ";
        switch (serverUid) {
            case 1041:
                if (this.mXspacePackageMap.containsKey("audio") && !this.mXspacePackageMap.get("audio").booleanValue()) {
                    printfQuatitiesLog("NotifyNotification audio return");
                    return;
                }
                if (!mainEnabled) {
                    contentTitle = String.format(mContext.getString(51250528), mContext.getString(51249623));
                } else if (mainEnabled && !xEnabled) {
                    contentTitle = String.format(mContext.getString(51250528), mContext.getString(51249705));
                }
                contentText = String.format(mContext.getString(51250527), getAppName(packageName, serverUid));
                break;
            case 1047:
                if (this.mXspacePackageMap.containsKey("camera") && !this.mXspacePackageMap.get("camera").booleanValue()) {
                    printfQuatitiesLog("NotifyNotificatiom camera return");
                    return;
                }
                if (!mainEnabled) {
                    contentTitle = String.format(mContext.getString(51250524), mContext.getString(51249623));
                } else if (mainEnabled && !xEnabled) {
                    contentTitle = String.format(mContext.getString(51250524), mContext.getString(51249705));
                }
                contentText = String.format(mContext.getString(51250523), getAppName(packageName, serverUid));
                break;
            default:
                if (this.mXspacePackageMap.containsKey("location") && !this.mXspacePackageMap.get("location").booleanValue()) {
                    printfQuatitiesLog("NotifyNotification location return");
                    return;
                }
                if (!mainEnabled) {
                    contentTitle = String.format(mContext.getString(51250526), mContext.getString(51249623));
                } else if (mainEnabled && !xEnabled) {
                    contentTitle = String.format(mContext.getString(51250526), mContext.getString(51249705));
                }
                contentText = String.format(mContext.getString(51250525), getAppName(packageName, serverUid));
                break;
                break;
        }
        if (this.mChannel == null) {
            this.mChannel = new NotificationChannel("xspace_perm_vps", "VivoPermissionService", 4);
            this.mNotificationManager.createNotificationChannel(this.mChannel);
        }
        this.mNotificationBuilder = new Notification.Builder(mContext, "xspace_perm_vps").setWhen(0L).setAutoCancel(true).setContentTitle(contentTitle).setContentText(contentText).setSmallIcon(50465620).setColor(this.mResources.getColor(50856050)).setContentIntent(getPrivateActivity());
        Notification.Action donotPopAgain = new Notification.Action.Builder((Icon) null, this.mResources.getText(51250255), getPrivateBroadcast(ACTION_DO_NOT_POP_AGAIN, serverUid, packageName)).build();
        Notification.Action enable = new Notification.Action.Builder((Icon) null, this.mResources.getText(51250256), getPrivateEnableBroadcast(ACTION_ENABLE_FUNC, serverUid)).build();
        this.mNotificationBuilder.addAction(donotPopAgain).addAction(enable);
        Notification notification = this.mNotificationBuilder.build();
        switch (serverUid) {
            case 1041:
                this.mNotificationManager.notifyAsUser("xspace_perm_vps", NOTIFY_AUDIO, notification, UserHandle.ALL);
                break;
            case 1047:
                this.mNotificationManager.notifyAsUser("xspace_perm_vps", NOTIFY_CAMERA, notification, UserHandle.ALL);
                break;
            default:
                this.mNotificationManager.notifyAsUser("xspace_perm_vps", NOTIFY_LOCATOIN, notification, UserHandle.ALL);
                break;
        }
        this.mNotify = true;
        Timer timer = new Timer();
        NotifyTimer notifyTimer = new NotifyTimer();
        printfQuatitiesLog("notification notify");
        timer.schedule(notifyTimer, 10000L);
    }

    private class NotifyTimer extends TimerTask {
        public NotifyTimer() {
        }

        @Override // java.util.TimerTask, java.lang.Runnable
        public void run() {
            VivoPermissionService.this.mNotify = false;
        }
    }

    private PendingIntent getPrivateActivity() {
        Intent intent = new Intent();
        intent.setAction("com.vivo.xspace.action.VERIFY_PAGE");
        intent.setPackage("com.vivo.xspace");
        intent.putExtra("func_switch_check", true);
        intent.putExtra("from_source", "7");
        intent.addFlags(268435456);
        return getActivity(mContext, 0, intent, 201326592);
    }

    private PendingIntent getActivity(Context context, int requestCode, Intent intent, int flags) {
        return PendingIntent.getActivityAsUser(context, requestCode, intent, flags, null, UserHandle.CURRENT);
    }

    private PendingIntent getPrivateBroadcast(String action, int serverUid, String packageName) {
        Intent intent = new Intent(action).setPackage(VivoPermissionUtils.OS_PKG);
        intent.putExtra(SensorPrivacyRecordEntry.COLUMN_FUNC, serverUid);
        intent.putExtra("package", packageName);
        return getBroadcast(mContext, 0, intent, 201326592);
    }

    private PendingIntent getPrivateEnableBroadcast(String action, int serverUid) {
        Intent intent = new Intent(action).setPackage(VivoPermissionUtils.OS_PKG);
        intent.putExtra(SensorPrivacyRecordEntry.COLUMN_FUNC, serverUid);
        return getBroadcast(mContext, 0, intent, 201326592);
    }

    private PendingIntent getBroadcast(Context context, int requestCode, Intent intent, int flags) {
        return PendingIntent.getBroadcast(context, requestCode, intent, flags);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cancelNotification(String func) {
        this.mNotify = false;
        long identity = Binder.clearCallingIdentity();
        Binder.getCallingUid();
        Binder.getCallingPid();
        try {
            if (func.equals("camera")) {
                this.mNotificationManager.cancelAsUser("xspace_perm_vps", NOTIFY_CAMERA, UserHandle.ALL);
            } else if (func.equals("audio")) {
                this.mNotificationManager.cancelAsUser("xspace_perm_vps", NOTIFY_AUDIO, UserHandle.ALL);
            } else {
                this.mNotificationManager.cancelAsUser("xspace_perm_vps", NOTIFY_LOCATOIN, UserHandle.ALL);
            }
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    private String getAppName(String packageName, int serverUid) {
        try {
            PackageInfo pi = mContext.getPackageManager().getPackageInfoAsUser(packageName, 64, UserHandle.getUserId(serverUid));
            return pi.applicationInfo.loadLabel(mContext.getPackageManager()).toString();
        } catch (PackageManager.NameNotFoundException e) {
            printfError("Can't get calling app package info");
            e.printStackTrace();
            return packageName;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isSupportIsolationBox(Context context) {
        boolean isSupportIsolationBox = false;
        long identity = Binder.clearCallingIdentity();
        try {
            Bundle bundle = context.getContentResolver().call(Uri.parse("content://com.vivo.safecenter.provider.secureprovider"), "isIsolationSupport", (String) null, (Bundle) null);
            if (bundle != null) {
                isSupportIsolationBox = bundle.getBoolean("vivo.settings.support");
            }
        } catch (Exception e) {
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(identity);
            throw th;
        }
        Binder.restoreCallingIdentity(identity);
        return isSupportIsolationBox;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isIsolationedApp(Context context, String pkgName, int userId) {
        Bundle extra = new Bundle();
        extra.putString("safecenter_is_isolationed_pkgname", pkgName);
        if (userId == 999) {
            extra.putBoolean("app_is_clone", true);
        } else {
            extra.putBoolean("app_is_clone", false);
        }
        boolean isAppIsolationed = false;
        long identity = Binder.clearCallingIdentity();
        try {
            Bundle bundle = context.getContentResolver().call(Uri.parse("content://com.vivo.safecenter.provider.secureprovider"), "method_is_isolationed_app", (String) null, extra);
            if (bundle != null) {
                isAppIsolationed = bundle.getBoolean("app_isolationed_status");
            }
        } catch (Exception e) {
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(identity);
            throw th;
        }
        Binder.restoreCallingIdentity(identity);
        return isAppIsolationed;
    }

    private boolean getIsIsolationedApp(final Context context, final String pkgName, final int userId) {
        if (!this.mSupportIsolationAppBox || !this.mSupportIsolationBox) {
            return false;
        }
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Callable<Boolean> callable = new Callable<Boolean>() { // from class: com.vivo.services.security.server.VivoPermissionService.10
            /* JADX WARN: Can't rename method to resolve collision */
            @Override // java.util.concurrent.Callable
            public Boolean call() throws Exception {
                boolean result = VivoPermissionService.this.isIsolationedApp(context, pkgName, userId);
                VivoPermissionService.printfQuatitiesLog("getIsIsolationedApp(), packageName: " + pkgName + ", userId: " + userId + ", Callable result: " + result);
                return Boolean.valueOf(result);
            }
        };
        FutureTask<Boolean> task = new FutureTask<>(callable);
        executor.execute(task);
        try {
            return task.get(5L, TimeUnit.SECONDS).booleanValue();
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            e.printStackTrace();
            return false;
        } finally {
            executor.shutdown();
        }
    }

    public int getSystemColorMode(boolean isNightMode) {
        return this.mVPC.getSystemColorMode(isNightMode);
    }

    private void postDeniedNotification(String permission, int uid, String packageName, int configResult) {
        StringBuffer pkgKey = new StringBuffer();
        pkgKey.append(permission);
        pkgKey.append("_");
        pkgKey.append(packageName);
        String pkgPermission = pkgKey.toString();
        if (this.mFirstDeniedPkgMap.containsKey(pkgPermission)) {
            if (configResult == 2 && this.mFirstDeniedPkgMap.get(pkgPermission).booleanValue()) {
                Intent service = new Intent(getPermissionIntentType(permission));
                service.putExtra("pkgname", packageName);
                service.putExtra("uid", uid);
                service.setPackage(INTENT_PERMISSION_MANAGER);
                mContext.startServiceAsUser(service, UserHandle.CURRENT);
                return;
            }
            if (configResult == 2) {
                this.mFirstDeniedPkgMap.put(pkgPermission, true);
                return;
            }
            return;
        }
        if (configResult == 2) {
            Intent service2 = new Intent(getPermissionIntentType(permission));
            service2.putExtra("pkgname", packageName);
            service2.putExtra("uid", uid);
            service2.setPackage(INTENT_PERMISSION_MANAGER);
            mContext.startServiceAsUser(service2, UserHandle.CURRENT);
            this.mFirstDeniedPkgMap.put(pkgPermission, true);
            return;
        }
        this.mFirstDeniedPkgMap.put(pkgPermission, false);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:14:0x0028  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private java.lang.String getPermissionIntentType(java.lang.String r3) {
        /*
            r2 = this;
            java.lang.String r0 = ""
            int r1 = r3.hashCode()
            switch(r1) {
                case -839511771: goto L1e;
                case -254464287: goto L14;
                case 706554836: goto La;
                default: goto L9;
            }
        L9:
            goto L28
        La:
            java.lang.String r1 = "com.vivo.permission.clipboard.CLIPBOARD_WRITE"
            boolean r1 = r3.equals(r1)
            if (r1 == 0) goto L9
            r1 = 0
            goto L29
        L14:
            java.lang.String r1 = "com.vivo.permission.clipboard.CLIPBOARD_READ"
            boolean r1 = r3.equals(r1)
            if (r1 == 0) goto L9
            r1 = 1
            goto L29
        L1e:
            java.lang.String r1 = "android.permission.VISIT_LAN"
            boolean r1 = r3.equals(r1)
            if (r1 == 0) goto L9
            r1 = 2
            goto L29
        L28:
            r1 = -1
        L29:
            switch(r1) {
                case 0: goto L33;
                case 1: goto L30;
                case 2: goto L2d;
                default: goto L2c;
            }
        L2c:
            goto L36
        L2d:
            java.lang.String r0 = "com.vivo.permissionmanager.LOCAL_NETWORK_NOTIFY"
            goto L36
        L30:
            java.lang.String r0 = "com.vivo.permissionmanager.CLIPBOARD_ACCESS_NOTIFY"
            goto L36
        L33:
            java.lang.String r0 = "com.vivo.permissionmanager.CLIPBOARD_WRITE_NOTIFY"
        L36:
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.security.server.VivoPermissionService.getPermissionIntentType(java.lang.String):java.lang.String");
    }

    protected boolean isSecondaryDisplay() {
        return this.mDisplayId == 1;
    }

    public void updateForPackageDataCleared(String packageName, int userId) {
        int userId2 = verifyIncomingUserId(userId);
        printfQuatitiesLog("updateForPackageDataCleared userId = " + userId2);
        this.mVPC.updateForPackageDataCleared(packageName, userId2);
    }

    public void enableNewBlankPermission(String packageName, String permission, boolean result, int userId) {
        enforcePermission();
        int appId = VivoPermissionUtils.getAppId(packageName);
        printfDebug("enable new blank permission, packageName =" + packageName + "(" + appId + ") permission = " + permission + " result =" + result + ", userId = " + userId);
        if (appId == 0 || appId == 1000 || VivoPermissionWhitelist.mNewBlankWhitePkgs.contains(packageName)) {
            printfQuatitiesLog("Special package: " + packageName + " or uid:" + appId + " don't need to enable new blank permission");
            return;
        }
        long identity = Binder.clearCallingIdentity();
        try {
            if (VivoPermissionUtils.isFixedPermission(permission, packageName, userId, mContext.getPackageManager())) {
                printfQuatitiesLog("packageName=" + packageName + " (" + permission + " is fixed permission) don't need to enable new blank permission; userId=" + userId);
                return;
            }
            Binder.restoreCallingIdentity(identity);
            int vpTypeId = VivoPermissionType.getVPType(permission).getVPTypeId();
            int resultMode = result ? 1048576 : 2097152;
            this.mVPC.saveBlankPermission(packageName, vpTypeId, resultMode, userId);
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public boolean isSupportNewBlankPermission() {
        return this.mSupportNewBlankPermission;
    }

    private boolean getNewBlankPermissionConfig() throws Resources.NotFoundException {
        try {
            boolean result = mContext.getResources().getBoolean(Resources.getSystem().getIdentifier("config_new_blank_permission", "bool", "vivo"));
            return result;
        } catch (Resources.NotFoundException e) {
            return false;
        }
    }

    private boolean getPermissionManagerConfig() throws PackageManager.NameNotFoundException {
        try {
            PackageManager packageManager = mContext.getPackageManager();
            ApplicationInfo permissionControllerAppInfo = packageManager.getApplicationInfo("com.android.permissioncontroller", 128);
            ApplicationInfo permissionManagerAppInfo = packageManager.getApplicationInfo(INTENT_PERMISSION_MANAGER, 128);
            Bundle permissionControllerMetaData = permissionControllerAppInfo.metaData;
            Bundle permissionManagerMetaData = permissionManagerAppInfo.metaData;
            if (permissionControllerMetaData == null || permissionManagerMetaData == null || !permissionControllerMetaData.getBoolean("vivo.support.permission_shallowing", false)) {
                return false;
            }
            return permissionManagerMetaData.getBoolean("vivo.support.permission_shallowing", false);
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }
        return false;
    }

    private boolean getSettingsConfig() throws PackageManager.NameNotFoundException {
        try {
            PackageManager packageManager = mContext.getPackageManager();
            ApplicationInfo settingsAppInfo = packageManager.getApplicationInfo("com.android.settings", 128);
            Bundle settingsAppInfoMetaData = settingsAppInfo.metaData;
            if (settingsAppInfoMetaData != null) {
                return settingsAppInfoMetaData.getBoolean("vivo.support.permission_shallowing", false);
            }
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }
        return false;
    }
}
