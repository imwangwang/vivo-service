package com.android.server.am.frozen.policy;

import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.AppGlobals;
import android.app.IVivoProcessObserver;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.admin.DevicePolicyManager;
import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManagerInternal;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.hardware.graphics.common.V1_0.BufferUsage;
import android.media.AudioFeatures;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.telecom.DefaultDialerManager;
import android.text.TextUtils;
import android.util.SparseArray;
import com.android.internal.telephony.SmsApplication;
import com.android.server.IVivoWorkingState;
import com.android.server.LocalServices;
import com.android.server.ServiceThread;
import com.android.server.am.FreezeStateHelperImpl;
import com.android.server.am.ProcessRecord;
import com.android.server.am.RMProcHelper;
import com.android.server.am.frozen.FrozenConfig;
import com.android.server.am.frozen.FrozenUtils;
import com.android.server.am.frozen.netdata.FrozenDataInfo;
import com.android.server.am.frozen.netdata.FrozenDataManager;
import com.android.server.am.frozen.state.AudioState;
import com.android.server.am.frozen.state.DownloadState;
import com.android.server.am.frozen.state.DownloadStateMonitorStrategy;
import com.android.server.am.frozen.state.DownloadStatePollingStrategy;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.am.frozen.state.WorkingStateManager;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.location.vcode.TaskRGC;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.freezer.FreezeAppType;
import com.vivo.services.freezer.FreezeRecord;
import com.vivo.services.freezer.FreezeStateListener;
import com.vivo.services.freezer.FreezerHandle;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.rms.GameOptManager;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.vboost.VBoostConstants;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import vivo.app.vivocast.VivoCastUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FrozenQuicker implements WorkingStateManager.StateChangeListener, ProcessInfo.StateChangeListener, FreezeStateListener {
    private static final String ACTION_BLE_CONNECTION_STATE_CHANGED = "android.bluetooth.gatt.profile.action.CONNECTION_STATE_CHANGED";
    private static final String ACTION_BLE_REGITION_APP = "android.bluetooth.gatt.profile.action.REGITION_APP";
    private static final String ACTION_CASTING_STATUS_CHANGED = "CASTING_STATUS_CHANGED";
    private static final String ACTION_KILL_FROZEN_APP = "vivo.intent.action.KILL_FROZEN_APP";
    private static final String ACTION_NOTIFICATION_EXPANDED = "com.vivo.intent.action.notification_expanded";
    private static final String ACTION_UNFREEZE_SNS = "vivo.intent.action.UNFREEZE_SNS";
    private static final String BLE_CONNECTION_STATUS = "status";
    private static final String BLE_DEVICE_MAC = "bd_addr";
    private static final String BLE_REGITION_APP = "regition_app";
    private static final int BLUETOOTH_CONNECTED = 1;
    private static final int BLUETOOTH_CONNECTING = 2;
    private static final int BLUETOOTH_DISCONNECT = 0;
    private static final String CAST_PKG_NAME = "package_name";
    private static final String CAST_STATUS = "status";
    private static final String CAST_STATUS_ENTER_CASTING = "enter_casting";
    private static final String CAST_STATUS_STOP_CASTING = "stop_casting";
    public static final int FLAG_LONG_FROZEN = 58;
    private static final String FORCE_STOP_REASON_KILL_FROZEN_APP = "kill frozen app";
    private static final String KEY_PKG_NAME = "pkgName";
    private static final String KEY_UID = "uid";
    private static final int MSG_APPLY_STATE = 25;
    public static final int MSG_BEGIN_CHECK = 999;
    private static final int MSG_BLE_CONNECTING_TO_THAW = 22;
    public static final int MSG_CHECK_STATE = 998;
    private static final int MSG_DEVICE_ADMIN_CHANGED = 23;
    public static final int MSG_FINISH_STATE = 997;
    public static final int MSG_FORCE_SKIP_CHECK = 996;
    private static final int MSG_FROZEN_APPWIDGET = 7;
    private static final int MSG_ID_ALLOW_FREEZE_CHANGED = 24;
    private static final int MSG_ID_APP_ANR = 8;
    private static final int MSG_ID_AUDIO_MODE_CHANGED = 28;
    private static final int MSG_ID_BLACK_LIST_OR_WHITE_LIST_CHANGE = 2;
    private static final int MSG_ID_CANCEL_BLUETOOTH_START_APP = 4;
    private static final int MSG_ID_CANCEL_REQUEST_AUDIO_FOCUS = 3;
    private static final int MSG_ID_FG_ACTIVITY_CHANGED = 26;
    private static final int MSG_ID_FREEZE_STATE_CHANGED = 11;
    private static final int MSG_ID_FROZEN_IME_OR_WALLPAPER_AGAIN = 16;
    private static final int MSG_ID_KILL_FROZEN_APP = 13;
    private static final int MSG_ID_NETWORK_CHANGE = 17;
    private static final int MSG_ID_PROC_ADD = 0;
    private static final int MSG_ID_PROC_REMOVE = 1;
    private static final int MSG_ID_SCREEN_OFF_FROZEN = 14;
    private static final int MSG_ID_SCREEN_ON_FROZEN = 15;
    private static final int MSG_ID_TRIGGER_FREEZE_ALL = 29;
    private static final int MSG_ID_UID_BIND_TTS_STATE_CHANGED = 30;
    private static final int MSG_ID_UID_RUNNING_STATE_CHANGED = 27;
    private static final int MSG_ID_UNFREEZE_SNS = 5;
    private static final int MSG_ID_UPDATE_APPWIDGET = 20;
    public static final int MSG_PERIOD_UNFREEZE_APP = 6;
    private static final int MSG_UNFROZEN_APPWIDGET = 19;
    private static final String STASHED_KEY_MODEL = "model";
    private static final String STASHED_KEY_PKG = "pkgName";
    private static final String STASHED_KEY_UID = "uid";
    public static final String TAG = "quickfrozen";
    private static final HashSet<FrozenAppRecord> mUnfreezePeriodFailMap = new HashSet<>();
    private AudioState mAudioState;
    private Context mContext;
    private DownloadState mDownloadState;
    private FreezerHandle mFreezerHandle;
    private final H mHandler;
    private int mHomePid;
    private boolean mHomeVisible;
    private FrozenAppRecord mLastFrozen;
    private Looper mLooper;
    private PackageManagerInternal mPmi;
    private WorkingStateManager mWms;
    private PackageManager mPackageManager = null;
    private AlarmManager mAlarmManager = null;
    private boolean mBootPhasePass = false;
    private final SparseArray<PendingIntent> mUnfreezeAppPendingIntents = new SparseArray<>();
    private final SparseArray<PendingIntent> mKillAppPendingIntents = new SparseArray<>();
    private final HashMap<String, String> mAppNameCache = new HashMap<>();
    private ProcessInfo mHomeProc = null;
    private boolean mInCall = false;
    private boolean mInRinging = false;
    private AppWidgetManager mAppWidgetManager = null;
    private NotificationManager mNotificationManager = null;
    private Map<Integer, String> mWaitingFrozenForegroundApp = null;
    private final SparseArray<ProcessInfo> mProcs = new SparseArray<>(128);
    private final HashMap<String, FrozenAppRecord> mApps = new HashMap<>();
    private final HashMap<String, Bundle> mStashedStates = new HashMap<>(2);
    private List<String> mActiveAdmins = null;
    private String mDefaultDialer = null;
    private int mDefaultDialerUid = -1;
    private String mDefaultSms = null;
    private int mDefaultSmsUid = -1;
    private int mAgentUid = -1;
    private int mAiServiceUid = -1;
    private List<String> mSystemAppWithLauncherInfo = new ArrayList(64);
    private final IVivoProcessObserver mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.android.server.am.frozen.policy.FrozenQuicker.1
        public void onForegroundActivitiesChanged(int i, int i2, boolean z, String str, String str2, ComponentName componentName) {
            FrozenQuicker.this.mHandler.obtainMessage(26, i2, z ? 1 : 0, str).sendToTarget();
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
        }

        public void onProcessDied(int pid, int uid, String packageName, String processName) {
        }

        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
        }
    };

    public void systemReady() {
        this.mHandler.post(new Runnable() { // from class: com.android.server.am.frozen.policy.FrozenQuicker$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.init();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void init() {
        FreezeAppType.getInstance().init(this.mContext);
        registerReceiver();
        try {
            ActivityManager.getService().registerVivoProcessObserver(this.mProcessObserver, 1);
        } catch (Exception e) {
            VSlog.e(TAG, "failed to register process ob", e);
        }
        ((AudioManager) this.mContext.getSystemService("audio")).addOnModeChangedListener(new ThreadPoolExecutor(0, 1, 60L, TimeUnit.SECONDS, new SynchronousQueue()), new AudioModeListener());
        RingTypePlayingListener ringTypePlayingListener = new RingTypePlayingListener(this.mContext);
        ringTypePlayingListener.registerToAudioFeature(this.mContext);
        this.mHandler.post(new Runnable() { // from class: com.android.server.am.frozen.policy.FrozenQuicker$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.initDefaultAndDeviceAdminApp();
            }
        });
        FrozenDataManager.getInstance().init(this.mContext, this.mLooper);
        SystemState.getInstance().initialize(this.mContext);
        SystemState.getInstance().systemReady();
        FrozenImApp.getInstance().systemReady(this.mContext);
        initDefaultAndDeviceAdminApp();
        if (SystemState.IS_OVERSEAS) {
            this.mDownloadState = new DownloadStatePollingStrategy(this.mLooper);
        } else {
            this.mDownloadState = new DownloadStateMonitorStrategy(this.mLooper);
        }
        this.mAudioState = new AudioState(this.mLooper, this.mContext);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initDefaultAndDeviceAdminApp() {
        DevicePolicyManager dpm = (DevicePolicyManager) this.mContext.getSystemService("device_policy");
        List<ComponentName> activeAdmins = dpm.getActiveAdmins();
        if (activeAdmins != null && activeAdmins.size() > 0) {
            this.mActiveAdmins = new ArrayList(activeAdmins.size());
            for (ComponentName cn : activeAdmins) {
                this.mActiveAdmins.add(cn.getPackageName());
            }
        }
        this.mDefaultDialer = DefaultDialerManager.getDefaultDialerApplication(this.mContext);
        this.mDefaultDialerUid = getPackageManager().getPackageUid(this.mDefaultDialer, BufferUsage.CAMERA_OUTPUT, this.mContext.getUserId());
        ComponentName smsComponent = SmsApplication.getDefaultSmsApplication(this.mContext, true);
        if (smsComponent != null) {
            this.mDefaultSms = smsComponent.getPackageName();
            this.mDefaultSmsUid = getPackageManager().getPackageUid(this.mDefaultSms, BufferUsage.CAMERA_OUTPUT, this.mContext.getUserId());
        }
        initLauncherInfos();
    }

    private void initLauncherInfos() {
        if (SystemState.IS_OVERSEAS) {
            Intent launchIntent = new Intent("android.intent.action.MAIN", (Uri) null);
            launchIntent.addCategory("android.intent.category.LAUNCHER");
            List<ResolveInfo> infos = getPackageManager().queryIntentActivities(launchIntent, (String) null, 1835008L, 0, 0);
            for (ResolveInfo info : infos) {
                if (!this.mSystemAppWithLauncherInfo.contains(info.activityInfo.packageName) && UserHandle.isApp(info.activityInfo.applicationInfo.uid) && !info.activityInfo.packageName.startsWith("com.bbk") && !info.activityInfo.packageName.startsWith("com.vivo") && !info.activityInfo.packageName.startsWith("com.android.bbk") && !info.activityInfo.packageName.startsWith("com.android.camera") && !info.activityInfo.packageName.startsWith("com.yozo.vivo.office") && !info.activityInfo.packageName.startsWith("com.android.VideoPlayer")) {
                    this.mSystemAppWithLauncherInfo.add(info.activityInfo.packageName);
                }
            }
        }
    }

    public FrozenQuicker() {
        ServiceThread thread = new ServiceThread("quick_frozen", 0, false);
        thread.start();
        this.mLooper = thread.getLooper();
        this.mHandler = new H(this.mLooper);
        this.mFreezerHandle = new FreezerHandle.Builder(FreezerHandle.Owner.FAST).setListener(this).freezeOnServiceExecuting(false).freezeOnBroadcastReceiving(false).build();
        this.mWms = WorkingStateManager.getInstance();
        this.mWms.registerListener(this);
    }

    public void initialize(Context context) {
        this.mContext = context;
    }

    public Context getContext() {
        return this.mContext;
    }

    public static FrozenQuicker getInstance() {
        return Instance.INSTANCE;
    }

    public void handleThawForSpecialReason(int uid, String pkg, String reason) {
        String key = createKey(uid, pkg);
        FrozenAppRecord r = this.mApps.get(key);
        if (r != null && r.frozen) {
            this.mFreezerHandle.forceThaw(uid, pkg, reason);
        }
    }

    public boolean isManagedSystemApp(String packageName) {
        return this.mSystemAppWithLauncherInfo.contains(packageName);
    }

    public void notifyTTSServicePackage(int requestUid, String ttsServicePkg, boolean bind) {
        if (SystemState.DEBUG) {
            VSlog.d(TAG, requestUid + " request " + (bind ? "bind" : "unbind") + " TTS service: " + ttsServicePkg);
        }
        int ttsServiceUid = -1;
        if (!TextUtils.isEmpty(ttsServicePkg)) {
            List<ProcessInfo> processes = AppManager.getInstance().getProcessInfoListForPkgName(ttsServicePkg);
            if (processes != null && !processes.isEmpty()) {
                ttsServiceUid = ((ProcessInfo) processes.getFirst()).mUid;
            }
            if (ttsServicePkg.equals(QoSConstants.PKG_AGENT)) {
                this.mAgentUid = ttsServiceUid;
            } else if (ttsServicePkg.equals("com.vivo.aiservice")) {
                this.mAiServiceUid = ttsServiceUid;
            }
        }
        this.mHandler.obtainMessage(30, requestUid, bind ? ttsServiceUid : -1).sendToTarget();
    }

    private static class Instance {
        private static final FrozenQuicker INSTANCE = new FrozenQuicker();

        private Instance() {
        }
    }

    public static Looper getLooper() {
        return getInstance().mLooper;
    }

    public FreezerHandle getFreezeHandle() {
        return this.mFreezerHandle;
    }

    @Override // com.vivo.services.freezer.FreezeStateListener
    public void onFreezeStateChanged(FreezeRecord record) {
        if (record == null || !UserHandle.isApp(record.uid) || !FrozenConfig.isFeatureSupport) {
            return;
        }
        this.mHandler.obtainMessage(11, record).sendToTarget();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleFreezeStateChanged(FreezeRecord record) {
        if (record.isFrozen && (record.curOwnerFlag & 58) != 0) {
            VSlog.d(TAG, "onFreezeStateChanged isFrozen : curOwnerFlag " + record.curOwnerFlag + " pkgName:" + record.pkgName);
            synchronized (this) {
                FrozenAppRecord appRecord = this.mApps.get(createKey(record.uid, record.pkgName));
                if (appRecord != null) {
                    appRecord.caller = convertCaller(record.curOwnerFlag);
                    appRecord.callerFlag = record.frozenFlag;
                    appRecord.onFreezeStateChange(true);
                    setUnfreezeAlarm(appRecord);
                    setKillAppAlarmIfNeededLocked(appRecord);
                    if (FrozenConfig.getInstance().isImApp(record.pkgName)) {
                        FrozenImApp.getInstance().notifyFreezeChanged(record.uid, record.pkgName, true, "");
                    }
                    this.mLastFrozen = appRecord;
                }
            }
            return;
        }
        if (!record.isFrozen) {
            synchronized (this) {
                FrozenAppRecord appRecord2 = this.mApps.get(createKey(record.uid, record.pkgName));
                if (appRecord2 != null && appRecord2.frozen) {
                    VSlog.d(TAG, "onFreezeStateChanged unfreeze: curOwnerFlag " + record.curOwnerFlag + " pkgName:" + record.pkgName + " thawReason " + record.thawReason);
                    appRecord2.lastThawReason = record.thawReason;
                    appRecord2.callerFlag = record.frozenFlag;
                    appRecord2.resetAllowUnFreezePeriod();
                    appRecord2.onFreezeStateChange(false);
                    removeUnfreezeAlarmLocked(appRecord2);
                    removeKillAppAlarmLocked(appRecord2);
                    if (FrozenConfig.getInstance().isImApp(record.pkgName)) {
                        FrozenImApp.getInstance().notifyFreezeChanged(record.uid, record.pkgName, false, record.thawReason);
                    }
                    doUpdateAppWidget(appRecord2);
                    if (SystemState.screenOffFrozenEnable && !SystemState.isQuickFrozenPause && (SystemState.getInstance().isCurrentInputMethod(record.pkgName) || SystemState.getInstance().isWallpaperService(record.pkgName))) {
                        this.mHandler.sendMessageDelayed(Message.obtain(this.mHandler, 16, record.uid, 0, record.pkgName), VivoNetEvolve.RETRY_INTERVAL_UNIT);
                    }
                }
            }
        }
    }

    public void setNetflowThreshold(long threshold) {
        if (this.mDownloadState != null) {
            this.mDownloadState.setNetflowThreshold(threshold);
        }
    }

    private void registerReceiver() {
        try {
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction(ACTION_UNFREEZE_SNS);
            intentFilter.addAction(ACTION_KILL_FROZEN_APP);
            intentFilter.addAction(ACTION_BLE_CONNECTION_STATE_CHANGED);
            intentFilter.addAction(ACTION_BLE_REGITION_APP);
            intentFilter.addAction(ACTION_NOTIFICATION_EXPANDED);
            intentFilter.addAction(ACTION_CASTING_STATUS_CHANGED);
            this.mContext.registerReceiver(new Receiver(), intentFilter, null, this.mHandler, 2);
            ApplicationRoleReceiver applicationRoleReceiver = new ApplicationRoleReceiver();
            this.mContext.registerReceiver(applicationRoleReceiver, applicationRoleReceiver.getInterestFilter(), null, this.mHandler, 2);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private final class ApplicationRoleReceiver extends BroadcastReceiver {
        private ApplicationRoleReceiver() {
        }

        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        /* JADX WARN: Removed duplicated region for block: B:11:0x0022  */
        @Override // android.content.BroadcastReceiver
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void onReceive(android.content.Context r11, android.content.Intent r12) {
            /*
                r10 = this;
                java.lang.String r0 = r12.getAction()
                int r1 = r0.hashCode()
                r2 = 0
                r3 = 1
                switch(r1) {
                    case -1627962625: goto L18;
                    case 30791346: goto Le;
                    default: goto Ld;
                }
            Ld:
                goto L22
            Le:
                java.lang.String r1 = "android.telecom.action.DEFAULT_DIALER_CHANGED"
                boolean r1 = r0.equals(r1)
                if (r1 == 0) goto Ld
                r1 = r2
                goto L23
            L18:
                java.lang.String r1 = "android.provider.action.DEFAULT_SMS_PACKAGE_CHANGED_INTERNAL"
                boolean r1 = r0.equals(r1)
                if (r1 == 0) goto Ld
                r1 = r3
                goto L23
            L22:
                r1 = -1
            L23:
                r4 = 131072(0x20000, double:6.47582E-319)
                switch(r1) {
                    case 0: goto L91;
                    case 1: goto L45;
                    default: goto L29;
                }
            L29:
                java.lang.StringBuilder r1 = new java.lang.StringBuilder
                r1.<init>()
                java.lang.String r2 = "receive unknown action: "
                java.lang.StringBuilder r1 = r1.append(r2)
                java.lang.StringBuilder r1 = r1.append(r0)
                java.lang.String r1 = r1.toString()
                java.lang.String r2 = "quickfrozen"
                vivo.util.VSlog.w(r2, r1)
                goto Ld9
            L45:
                android.content.ComponentName r1 = com.android.internal.telephony.SmsApplication.getDefaultSmsApplication(r11, r3)
                if (r1 == 0) goto Ld9
                com.android.server.am.frozen.policy.FrozenQuicker r6 = com.android.server.am.frozen.policy.FrozenQuicker.this
                com.android.server.am.frozen.policy.FrozenQuicker r7 = com.android.server.am.frozen.policy.FrozenQuicker.this
                java.lang.String r7 = com.android.server.am.frozen.policy.FrozenQuicker.m357$$Nest$fgetmDefaultSms(r7)
                com.android.server.am.frozen.policy.FrozenQuicker r8 = com.android.server.am.frozen.policy.FrozenQuicker.this
                int r8 = com.android.server.am.frozen.policy.FrozenQuicker.m358$$Nest$fgetmDefaultSmsUid(r8)
                r9 = 4
                com.android.server.am.frozen.policy.FrozenQuicker.m388$$Nest$mupdateRoleForPackage(r6, r7, r8, r9, r2)
                com.android.server.am.frozen.policy.FrozenQuicker r2 = com.android.server.am.frozen.policy.FrozenQuicker.this
                java.lang.String r6 = r1.getPackageName()
                com.android.server.am.frozen.policy.FrozenQuicker.m365$$Nest$fputmDefaultSms(r2, r6)
                com.android.server.am.frozen.policy.FrozenQuicker r2 = com.android.server.am.frozen.policy.FrozenQuicker.this
                com.android.server.am.frozen.policy.FrozenQuicker r6 = com.android.server.am.frozen.policy.FrozenQuicker.this
                android.content.pm.PackageManagerInternal r6 = com.android.server.am.frozen.policy.FrozenQuicker.m371$$Nest$mgetPackageManager(r6)
                com.android.server.am.frozen.policy.FrozenQuicker r7 = com.android.server.am.frozen.policy.FrozenQuicker.this
                java.lang.String r7 = com.android.server.am.frozen.policy.FrozenQuicker.m357$$Nest$fgetmDefaultSms(r7)
                int r8 = r11.getUserId()
                int r4 = r6.getPackageUid(r7, r4, r8)
                com.android.server.am.frozen.policy.FrozenQuicker.m366$$Nest$fputmDefaultSmsUid(r2, r4)
                com.android.server.am.frozen.policy.FrozenQuicker r2 = com.android.server.am.frozen.policy.FrozenQuicker.this
                com.android.server.am.frozen.policy.FrozenQuicker r4 = com.android.server.am.frozen.policy.FrozenQuicker.this
                java.lang.String r4 = com.android.server.am.frozen.policy.FrozenQuicker.m357$$Nest$fgetmDefaultSms(r4)
                com.android.server.am.frozen.policy.FrozenQuicker r5 = com.android.server.am.frozen.policy.FrozenQuicker.this
                int r5 = com.android.server.am.frozen.policy.FrozenQuicker.m358$$Nest$fgetmDefaultSmsUid(r5)
                com.android.server.am.frozen.policy.FrozenQuicker.m388$$Nest$mupdateRoleForPackage(r2, r4, r5, r9, r3)
                goto Ld9
            L91:
                java.lang.String r1 = "android.telecom.extra.CHANGE_DEFAULT_DIALER_PACKAGE_NAME"
                java.lang.String r1 = r12.getStringExtra(r1)
                com.android.server.am.frozen.policy.FrozenQuicker r6 = com.android.server.am.frozen.policy.FrozenQuicker.this
                com.android.server.am.frozen.policy.FrozenQuicker r7 = com.android.server.am.frozen.policy.FrozenQuicker.this
                java.lang.String r7 = com.android.server.am.frozen.policy.FrozenQuicker.m355$$Nest$fgetmDefaultDialer(r7)
                com.android.server.am.frozen.policy.FrozenQuicker r8 = com.android.server.am.frozen.policy.FrozenQuicker.this
                int r8 = com.android.server.am.frozen.policy.FrozenQuicker.m356$$Nest$fgetmDefaultDialerUid(r8)
                r9 = 2
                com.android.server.am.frozen.policy.FrozenQuicker.m388$$Nest$mupdateRoleForPackage(r6, r7, r8, r9, r2)
                com.android.server.am.frozen.policy.FrozenQuicker r2 = com.android.server.am.frozen.policy.FrozenQuicker.this
                com.android.server.am.frozen.policy.FrozenQuicker.m363$$Nest$fputmDefaultDialer(r2, r1)
                com.android.server.am.frozen.policy.FrozenQuicker r2 = com.android.server.am.frozen.policy.FrozenQuicker.this
                com.android.server.am.frozen.policy.FrozenQuicker r6 = com.android.server.am.frozen.policy.FrozenQuicker.this
                android.content.pm.PackageManagerInternal r6 = com.android.server.am.frozen.policy.FrozenQuicker.m371$$Nest$mgetPackageManager(r6)
                com.android.server.am.frozen.policy.FrozenQuicker r7 = com.android.server.am.frozen.policy.FrozenQuicker.this
                java.lang.String r7 = com.android.server.am.frozen.policy.FrozenQuicker.m355$$Nest$fgetmDefaultDialer(r7)
                int r8 = r11.getUserId()
                int r4 = r6.getPackageUid(r7, r4, r8)
                com.android.server.am.frozen.policy.FrozenQuicker.m364$$Nest$fputmDefaultDialerUid(r2, r4)
                com.android.server.am.frozen.policy.FrozenQuicker r2 = com.android.server.am.frozen.policy.FrozenQuicker.this
                com.android.server.am.frozen.policy.FrozenQuicker r4 = com.android.server.am.frozen.policy.FrozenQuicker.this
                java.lang.String r4 = com.android.server.am.frozen.policy.FrozenQuicker.m355$$Nest$fgetmDefaultDialer(r4)
                com.android.server.am.frozen.policy.FrozenQuicker r5 = com.android.server.am.frozen.policy.FrozenQuicker.this
                int r5 = com.android.server.am.frozen.policy.FrozenQuicker.m356$$Nest$fgetmDefaultDialerUid(r5)
                com.android.server.am.frozen.policy.FrozenQuicker.m388$$Nest$mupdateRoleForPackage(r2, r4, r5, r9, r3)
            Ld9:
                return
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.frozen.policy.FrozenQuicker.ApplicationRoleReceiver.onReceive(android.content.Context, android.content.Intent):void");
        }

        IntentFilter getInterestFilter() {
            IntentFilter filter = new IntentFilter();
            filter.addAction("android.telecom.action.DEFAULT_DIALER_CHANGED");
            filter.addAction("android.provider.action.DEFAULT_SMS_PACKAGE_CHANGED_INTERNAL");
            return filter;
        }
    }

    public void triggerDeviceAdminStateChanged(String str, int i, boolean z) {
        this.mHandler.sendMessage(this.mHandler.obtainMessage(23, i, z ? 1 : 0, str));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleDeviceAdminStateChanged(String packageName, int uid, boolean enabled) {
        if (this.mActiveAdmins == null) {
            this.mActiveAdmins = new ArrayList();
        }
        if (enabled && !this.mActiveAdmins.contains(packageName)) {
            this.mActiveAdmins.add(packageName);
        } else if (!enabled) {
            this.mActiveAdmins.remove(packageName);
        }
        updateRoleForPackage(packageName, uid, 1, enabled);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateRoleForPackage(String pkg, int uid, int role, boolean enabled) {
        FrozenAppRecord appRecord;
        if (!TextUtils.isEmpty(pkg) && (appRecord = this.mApps.get(createKey(uid, pkg))) != null) {
            boolean containsFlag = (appRecord.role & role) != 0;
            if (enabled) {
                appRecord.role |= role;
            } else {
                appRecord.role &= ~role;
            }
            if (!containsFlag && enabled && appRecord.frozen) {
                appRecord.handleThaw("role_changed");
            }
        }
    }

    private final class Receiver extends BroadcastReceiver {
        private Receiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            String action = intent.getAction();
            VSlog.i(FrozenQuicker.TAG, "onReceive: action = " + action);
            if (FrozenQuicker.ACTION_UNFREEZE_SNS.equals(action)) {
                FrozenQuicker.this.handleUnfreezeSNS(intent);
                return;
            }
            if (FrozenQuicker.ACTION_KILL_FROZEN_APP.equals(action)) {
                FrozenQuicker.this.handleKillFrozenApp(intent);
                return;
            }
            if (FrozenQuicker.ACTION_BLE_CONNECTION_STATE_CHANGED.equals(action) || FrozenQuicker.ACTION_BLE_REGITION_APP.equals(action)) {
                FrozenQuicker.this.handleBleStatus(intent);
                return;
            }
            if (FrozenQuicker.ACTION_NOTIFICATION_EXPANDED.equals(action)) {
                int uid = intent.getIntExtra("uid", -1);
                String pkg = intent.getStringExtra(VBoostConstants.BUNDLE_KEY_PKG_NAME);
                FrozenQuicker.this.handleNotification(uid, pkg);
            } else if (FrozenQuicker.ACTION_CASTING_STATUS_CHANGED.equals(action)) {
                String uid2 = intent.getStringExtra("uid");
                String pkgName = intent.getStringExtra(FrozenQuicker.CAST_PKG_NAME);
                String status = intent.getStringExtra(MTKMFRCController.CALLBACK_TAG_STATUS);
                FrozenQuicker.this.handleCastStatus(uid2, pkgName, status);
                VSlog.i(FrozenQuicker.TAG, "ACTION_CASTING_STATUS_CHANGED: uid = " + uid2 + " pkgName = " + pkgName + " status = " + status);
            }
        }
    }

    public void addWindow(String pkgName, int uid) {
        FrozenAppRecord record;
        if (SystemState.DEBUG) {
            VSlog.i(TAG, "addWindow: pkgName = " + pkgName + ", uid = " + uid);
        }
        if (TextUtils.isEmpty(pkgName) || !UserHandle.isApp(uid) || (record = this.mApps.get(createKey(uid, pkgName))) == null || !record.isAppInFrozenList() || record.isSystemApp) {
            return;
        }
        record.addWindow();
    }

    public void addProcess(ProcessInfo proc) {
        Bundle data;
        synchronized (this.mStashedStates) {
            data = this.mStashedStates.remove(proc.mPkgName);
        }
        if (isSystemApp(proc)) {
            if (SystemState.DEBUG) {
                VSlog.d(TAG, "addAppLocked: system app " + proc.mProcName);
            }
            SceneFreezer.getInstance().addProcess(proc);
        } else {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(0, proc));
            if (data != null) {
                data.putString(VBoostConstants.BUNDLE_KEY_PKG_NAME, proc.mPkgName);
                this.mHandler.sendMessage(this.mHandler.obtainMessage(25, data));
            }
        }
    }

    private boolean isSystemApp(ProcessInfo proc) {
        return (proc == null || TextUtils.isEmpty(proc.mPkgName) || !SystemState.isTreatAsSystemApp(proc) || this.mSystemAppWithLauncherInfo.contains(proc.mPkgName)) ? false : true;
    }

    public void checkDownloadStateFor(String pkgName, int uid, boolean hasFgs, boolean start) {
        if (this.mDownloadState != null) {
            if (this.mDownloadState.isInitFailed()) {
                this.mDownloadState = new DownloadStatePollingStrategy(this.mLooper, this.mDownloadState.getActiveApps());
            }
            if (start) {
                this.mDownloadState.addDetectingApp(pkgName, uid, hasFgs);
            } else {
                this.mDownloadState.removeDetectingApp(pkgName, uid);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addAppLocked(ProcessInfo pi) {
        synchronized (this.mProcs) {
            this.mProcs.put(pi.mPid, pi);
        }
        if (UserHandle.isIsolated(pi.mUid)) {
            for (Map.Entry<String, FrozenAppRecord> map : this.mApps.entrySet()) {
                FrozenAppRecord value = map.getValue();
                if (value.pkgName.equals(pi.mPkgName) && UserHandle.getUserId(value.uid) == UserHandle.getUserId(pi.mUid)) {
                    value.addProc(pi);
                    pi.mRecord = value;
                    VSlog.d(TAG, "isIsolated: found " + pi.mProcName + " uid " + pi.mUid);
                    return;
                }
            }
            return;
        }
        if (SystemState.DEBUG) {
            VSlog.d(TAG, "addAppLocked: " + pi.mProcName);
        }
        String key = createKey(pi.mUid, pi.mPkgName);
        FrozenAppRecord appRecord = this.mApps.get(key);
        if (appRecord == null) {
            appRecord = new FrozenAppRecord(pi.mPkgName, pi.mUid, this.mLooper);
            appRecord.isSystemApp = pi.isSystemApp();
            appRecord.isManagedSystemApp = this.mSystemAppWithLauncherInfo.contains(pi.mPkgName);
            appRecord.typeId = FreezeAppType.getInstance().getAppTypeId(appRecord.pkgName);
            appRecord.secondTypeId = FreezeAppType.getInstance().getSubTypeId(appRecord.pkgName);
            if (FreezeAppType.getInstance().isGameApp(appRecord.typeId)) {
                FrozenConfig.getInstance().addGamePackage(pi.mPkgName);
                appRecord.isGameApp = true;
            }
            appRecord.mFreezerHandle = this.mFreezerHandle;
            PackageInfo info = getPackageManager().getPackageInfo(pi.mPkgName, 4194564L, 0, UserHandle.getUserId(pi.mUid));
            if (info != null) {
                appRecord.isSharedName = !TextUtils.isEmpty(info.sharedUserId);
                if (appRecord.isSharedName) {
                    VSlog.d(TAG, "shared name app: " + appRecord.pkgName);
                }
                if (info.services != null) {
                    ServiceInfo[] serviceInfoArr = info.services;
                    int length = serviceInfoArr.length;
                    int i = 0;
                    while (true) {
                        if (i >= length) {
                            break;
                        }
                        ServiceInfo i2 = serviceInfoArr[i];
                        if (!"com.vivo.push.sdk.service.CommandClientService".equals(i2.getComponentName().getClassName())) {
                            i++;
                        } else {
                            appRecord.setHasIntegratedVPush(true);
                            break;
                        }
                    }
                }
            }
            if (this.mActiveAdmins != null && this.mActiveAdmins.contains(appRecord.pkgName)) {
                appRecord.role |= 1;
            }
            if (appRecord.pkgName.equals(this.mDefaultDialer)) {
                appRecord.role |= 2;
            }
            if (appRecord.pkgName.equals(this.mDefaultSms)) {
                appRecord.role |= 4;
            }
            this.mApps.put(key, appRecord);
            setPeriodsIfNeeded(appRecord);
            this.mHandler.obtainMessage(27, pi.mUid, 1, pi.mPkgName).sendToTarget();
            if (FrozenConfig.isBlackListFromPem && !FrozenConfig.getInstance().isPemAllowFrozen(appRecord.pkgName)) {
                appRecord.isInPemBlackList = true;
            } else if (FrozenConfig.isWhiteListFromPem && FrozenConfig.getInstance().isPemAllowFrozen(appRecord.pkgName)) {
                appRecord.isInPemWhiteList = true;
            }
        }
        pi.mRecord = appRecord;
        appRecord.addProc(pi);
        FrozenImApp.getInstance().addProcess(appRecord);
        appRecord.delayToHandleStateChange(10000L, true);
        ProcessRecord proc = pi.mParent;
        if (proc != null) {
            onAllowFreezeChanged(pi, proc.isAllowFreeze(), RMProcHelper.getInt(proc, 2));
        } else {
            VSlog.e(TAG, pi.mProcName + " mParent is null!");
        }
    }

    public void removeProcess(ProcessInfo proc) {
        if (proc.mPid == this.mHomePid && this.mHomePid > 0) {
            removeHomeProcess();
        }
        if (isSystemApp(proc)) {
            SceneFreezer.getInstance().removeProcess(proc);
        } else {
            if (proc.mRecord == null) {
                return;
            }
            synchronized (this.mProcs) {
                this.mProcs.remove(proc.mPid);
            }
            this.mHandler.sendMessage(this.mHandler.obtainMessage(1, proc));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeAppLocked(ProcessInfo pi) {
        FrozenAppRecord appRecord = pi.mRecord;
        if (appRecord != null) {
            appRecord.removeProc(pi);
            if (appRecord.isEmpty()) {
                VSlog.d(TAG, " remove process pi.mPkgName =  " + pi.mPkgName);
                appRecord.stopCheckDownloadStatus();
                this.mApps.remove(appRecord.mKey);
                this.mHandler.obtainMessage(27, pi.mUid, 0, pi.mPkgName).sendToTarget();
                removeUnfreezePeriodFailMap(appRecord);
                appRecord.removeAllMessageForPackageDied();
                appRecord.delayToHandleStateChange(VivoBackupCommonUtil.RETRY_BIND_INTERVAL, false);
                this.mHandler.removeMessages(3, appRecord);
                this.mHandler.removeMessages(6, appRecord);
                removeUnfreezeAlarmLocked(appRecord);
                if (BenchMarkMode.inBenchmarkMode) {
                    BenchMarkMode.getInstance().removeBenchMarkMessage(appRecord);
                }
                if (appRecord.frozen) {
                    packageDiedUnFrozen(appRecord);
                }
                if (this.mDownloadState != null) {
                    this.mDownloadState.removeDetectingApp(appRecord.pkgName, appRecord.uid);
                }
                if (this.mAudioState != null) {
                    this.mAudioState.removeUid(appRecord.uid);
                    return;
                }
                return;
            }
            appRecord.delayToHandleStateChange(VivoBackupCommonUtil.RETRY_BIND_INTERVAL, true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public PackageManagerInternal getPackageManager() {
        if (this.mPmi == null) {
            this.mPmi = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
        }
        return this.mPmi;
    }

    public void packageDiedUnFrozen(FrozenAppRecord appRecord) {
        FrozenDataInfo data = new FrozenDataInfo(appRecord.uid, appRecord.pkgName, appRecord.caller, 0);
        data.setUnfrozenReason(4);
        FrozenDataManager.getInstance().onFreezeStateChanged(data);
    }

    public void setQuickFrozenEnable(boolean frozenEnable) {
        if (!frozenEnable) {
            synchronized (this) {
                for (Map.Entry<String, FrozenAppRecord> map : this.mApps.entrySet()) {
                    FrozenAppRecord value = map.getValue();
                    value.removeStateChangedListener();
                }
                this.mApps.clear();
            }
            synchronized (this.mProcs) {
                this.mProcs.clear();
            }
        }
    }

    public void setHomeProcess(int pid) {
        this.mHomePid = pid;
    }

    public void setKeepUnfreezeApp(String callingPkgName, String unFreezePkgName, int unFreezeUid, boolean start) {
        if (TextUtils.isEmpty(unFreezePkgName) || !UserHandle.isApp(unFreezeUid)) {
            return;
        }
        VSlog.d(TAG, "Keep unfreeze from " + callingPkgName + ", target(" + unFreezePkgName + " ： " + unFreezeUid + ") start:" + start);
        synchronized (this) {
            FrozenAppRecord record = this.mApps.get(createKey(unFreezeUid, unFreezePkgName));
            if (record == null) {
                return;
            }
            boolean changed = record.isKeepAlive != start;
            record.isKeepAlive = start;
            if (start && record.frozen) {
                this.mFreezerHandle.forceThaw(record.uid, record.pkgName, FrozenUtils.UNFREEZE_REASON_KEEP_ALIVE);
            } else if (changed && !start) {
                VSlog.d(TAG, "cancel and trigger to freeze again");
                record.delayToHandleStateChange(VivoBackupCommonUtil.RETRY_BIND_INTERVAL, true);
            }
        }
    }

    public void addHomeStateChange() {
        int homePid = AppManager.getInstance().getHomeProcessPid();
        if (this.mHomePid == homePid) {
            return;
        }
        this.mHomePid = homePid;
        VSlog.d(TAG, "setHomeProcess pid = " + this.mHomePid);
        this.mHomeProc = AppManager.getInstance().getProcessInfo(this.mHomePid);
        if (this.mHomeProc != null) {
            this.mHomeProc.addStateChangedListener(this);
        }
    }

    public int getHomeUid() {
        if (this.mHomeProc != null) {
            return this.mHomeProc.mUid;
        }
        return -1;
    }

    public void removeHomeProcess() {
        VSlog.d(TAG, "removeHomeProcess mHomePid = " + this.mHomePid);
        if (this.mHomeProc != null) {
            this.mHomeProc.removeStateChangedListener(this);
            this.mHomeProc = null;
        }
    }

    private void updateHomeVisible(boolean visible) {
        VSlog.d(TAG, "updateHomeVisible " + visible + " mHomeVisible = " + this.mHomeVisible);
        if (this.mHomeVisible == visible) {
            return;
        }
        this.mHomeVisible = visible;
        if (!visible) {
            this.mHandler.removeMessages(7);
            this.mHandler.removeMessages(19);
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(7), VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        } else {
            this.mHandler.removeMessages(19);
            this.mHandler.removeMessages(7);
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(19), VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        }
    }

    public boolean isHomeVisible() {
        return this.mHomeVisible;
    }

    @Override // com.vivo.services.rms.ProcessInfo.StateChangeListener
    public void onStateChanged(int state, boolean hasState, ProcessInfo processInfo) {
        if (processInfo.mPid == this.mHomePid && this.mHomePid > 0) {
            updateHomeVisible(processInfo.isVisible() && processInfo.isFgActivity() && SystemState.sScreenOn);
        }
    }

    public void reportAnr(ProcessInfo procInfo, String reason) {
        if (FrozenConfig.isFeatureSupport && procInfo != null) {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(8, getAnrReason(reason), 0, procInfo));
        }
    }

    public void handleAppAnrLocked(ProcessInfo procInfo, int anrType) {
        FrozenDataInfo dataInfo;
        FrozenAppRecord appRecord = this.mApps.get(createKey(procInfo.mUid, procInfo.mPkgName));
        if (appRecord == null) {
            return;
        }
        if (appRecord.frozen) {
            dataInfo = new FrozenDataInfo(appRecord.uid, appRecord.pkgName, 6, 1);
            long frozenTime = (System.currentTimeMillis() - appRecord.requestFrozenTime) / 1000;
            dataInfo.setAnrInfo(anrType, appRecord.hasFgActivity(), 0L, frozenTime);
        } else {
            if (System.currentTimeMillis() > appRecord.freezeUnfreezeTime + VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL) {
                return;
            }
            long anrToThawTime = (System.currentTimeMillis() - appRecord.freezeUnfreezeTime) / 1000;
            long frozenTime2 = (appRecord.freezeUnfreezeTime - appRecord.requestFrozenTime) / 1000;
            FrozenDataInfo dataInfo2 = new FrozenDataInfo(appRecord.uid, appRecord.pkgName, 6, 0);
            dataInfo2.setAnrInfo(anrType, appRecord.hasFgActivity(), anrToThawTime, frozenTime2);
            dataInfo = dataInfo2;
        }
        FrozenDataManager.getInstance().onANRException(dataInfo);
    }

    private int getAnrReason(String reason) {
        if (reason == null) {
            return 0;
        }
        if (reason.contains("Input dispatching timed out")) {
            return 1;
        }
        if (reason.contains("Broadcast of Intent")) {
            return 2;
        }
        if (reason.contains("Executing service")) {
            return 3;
        }
        if (!reason.contains("ContentProvider not responding")) {
            return 0;
        }
        return 4;
    }

    public void updateAppWidget(String str, int i, boolean z) {
        if (TextUtils.isEmpty(str) || !UserHandle.isApp(i)) {
            return;
        }
        this.mHandler.sendMessage(this.mHandler.obtainMessage(20, z ? 1 : 0, i, str));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAppWidgetChange(String pkgName, int uid, int addType) {
        FrozenAppRecord appRecord;
        addHomeStateChange();
        synchronized (this) {
            appRecord = this.mApps.get(createKey(uid, pkgName));
        }
        if (appRecord == null || appRecord.isSystemApp) {
            return;
        }
        boolean add = addType == 1;
        if (appRecord.isAppWidgetAdd != add) {
            VSlog.d(TAG, "updateAppWidget: pkgName = " + pkgName + " uid = " + uid + " add = " + add);
            appRecord.isAppWidgetAdd = add;
            if (!appRecord.isAppWidgetAdd && appRecord.isAllowFrozen()) {
                appRecord.delayToHandleStateChange(VivoBackupCommonUtil.RETRY_BIND_INTERVAL, true);
            }
        }
    }

    public void doUpdateAppWidget(FrozenAppRecord appRecord) {
        if (!appRecord.isAppWidgetAdd || !this.mHomeVisible || !FreezeAppType.getInstance().isFinance(appRecord)) {
            return;
        }
        if (this.mAppWidgetManager == null && this.mContext != null) {
            this.mAppWidgetManager = (AppWidgetManager) this.mContext.getSystemService(AppWidgetManager.class);
        }
        if (this.mAppWidgetManager != null) {
            VSlog.d(TAG, "doUpdateAppWidget uid = " + appRecord.uid + " pkgName:" + appRecord.pkgName);
            this.mAppWidgetManager.updateWidgetAfterThaw(appRecord.uid);
        }
    }

    public void handleUnFreezeAppWidgetShow() {
        HashSet<FrozenAppRecord> records = new HashSet<>();
        synchronized (this) {
            records.addAll(this.mApps.values());
        }
        Iterator<FrozenAppRecord> it = records.iterator();
        while (it.hasNext()) {
            FrozenAppRecord appRecord = it.next();
            if (FreezeAppType.getInstance().isFinance(appRecord) && appRecord.isAppWidgetAdd && appRecord.frozen && this.mHomeVisible) {
                VSlog.d(TAG, "thaw Appwidget " + appRecord.uid + " pkgName:" + appRecord.pkgName);
                appRecord.handleThaw(FrozenUtils.UNFREEZE_REASON_HOME_VISIBLE);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleFreezeAppWidget() {
        HashSet<FrozenAppRecord> records = new HashSet<>();
        synchronized (this) {
            records.addAll(this.mApps.values());
        }
        Iterator<FrozenAppRecord> it = records.iterator();
        while (it.hasNext()) {
            FrozenAppRecord appRecord = it.next();
            if (FreezeAppType.getInstance().isFinance(appRecord) && appRecord.isAppWidgetAdd && appRecord.isAllowFrozen()) {
                VSlog.d(TAG, "freeze Appwidget " + appRecord.uid + " pkgName:" + appRecord.pkgName);
                appRecord.delayToHandleStateChange(VivoBackupCommonUtil.RETRY_BIND_INTERVAL, true);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleUnfreezeSNS(Intent intent) {
        FrozenAppRecord appRecord;
        String pkgName = intent.getStringExtra(VBoostConstants.BUNDLE_KEY_PKG_NAME);
        int uid = intent.getIntExtra("uid", -1);
        VSlog.i(TAG, "handleUnfreezeSNS: pkgName = " + pkgName + ", uid = " + uid);
        synchronized (this) {
            appRecord = this.mApps.get(createKey(uid, pkgName));
        }
        if (appRecord != null) {
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(5, appRecord), SystemState.getInstance().isInteractive() ? 0L : 3000L);
        }
    }

    public boolean isAllowUnFreezePeriod(FrozenAppRecord appRecord) {
        if (SystemState.IS_OVERSEAS) {
            VSlog.i(TAG, "IS_OVERSEAS not allow Period unfreeze");
            return false;
        }
        if (!appRecord.isAllowUnFreezePeriod()) {
            VSlog.i(TAG, appRecord.pkgName + " not allow Period unfreeze!! ");
            return false;
        }
        if (appRecord.hasIntegratedVPush()) {
            VSlog.d(TAG, "pkg: " + appRecord.pkgName + " has integrated push sdk, not allowed unfreeze periodically");
            return false;
        }
        if ((appRecord.callerFlag & 16) != 0 && FrozenConfig.getInstance().isInConfigList(FrozenConfig.PACKAGE_LIST_PERIOD_BLACK, appRecord.pkgName)) {
            VSlog.i(TAG, appRecord.pkgName + "freeze by pem and in period unfreezze black list");
            return false;
        }
        if (appRecord.isInPemBlackList && SystemState.getInstance().inNormalMode()) {
            VSlog.i(TAG, "black list!!");
            return true;
        }
        if (FreezeAppType.getInstance().isPeriodBlackApp(appRecord) || appRecord.typeId <= 0) {
            VSlog.i(TAG, appRecord.pkgName + " not period black app!! ");
            return false;
        }
        if (SystemState.getInstance().getBatteryLevel() < 30 && !SystemState.getInstance().isPlugged()) {
            VSlog.i(TAG, "mBatteryLevel = " + SystemState.getInstance().getBatteryLevel() + " pkgName = " + appRecord.pkgName + " isPlugged = " + SystemState.getInstance().isPlugged());
            setDelayPeriodUnFreezeCheck(appRecord);
            return false;
        }
        if (!SystemState.getInstance().inNormalMode()) {
            VSlog.i(TAG, "in sleep mode!!");
            return false;
        }
        if (GameOptManager.isGamePlaying()) {
            VSlog.i(TAG, "game scene!!");
            setDelayPeriodUnFreezeCheck(appRecord);
            return false;
        }
        if (SystemState.getInstance().isNetWorkDisConnect()) {
            VSlog.i(TAG, "network not work!!");
            setDelayPeriodUnFreezeCheck(appRecord);
            return false;
        }
        if (!isNotificationOpen(appRecord.pkgName, appRecord.uid)) {
            VSlog.i(TAG, appRecord.pkgName + " notification control not open!! ");
            return false;
        }
        if (!SystemState.getInstance().isCameraScene()) {
            return true;
        }
        VSlog.i(TAG, appRecord.pkgName + "camera scene!!");
        setDelayPeriodUnFreezeCheck(appRecord);
        return false;
    }

    public void updateUnfreezePeriodListLocked() {
        Iterator<Map.Entry<String, FrozenAppRecord>> it = this.mApps.entrySet().iterator();
        if (it != null) {
            while (it.hasNext()) {
                Map.Entry<String, FrozenAppRecord> entry = it.next();
                if (entry != null) {
                    setPeriodsIfNeeded(entry.getValue());
                }
            }
        }
    }

    private void setDelayPeriodUnFreezeCheck(FrozenAppRecord appRecord) {
        VSlog.i(TAG, "setDelayPeriodUnFreezeCheck: appRecord.name = " + appRecord.pkgName);
        this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(6, appRecord), 6000000L);
    }

    private void removeUnfreezePeriodFailMap(FrozenAppRecord record) {
        synchronized (mUnfreezePeriodFailMap) {
            mUnfreezePeriodFailMap.remove(record);
        }
    }

    public void unFreezePeriodFail() {
        if (SystemState.getInstance().checkIsBootPhase() || BenchMarkMode.getInstance().isInBenchmarkMode()) {
            return;
        }
        VSlog.i(TAG, "start unFreezePeriodFail!!");
        ArrayList<FrozenAppRecord> apps = new ArrayList<>();
        synchronized (mUnfreezePeriodFailMap) {
            if (mUnfreezePeriodFailMap.isEmpty()) {
                return;
            }
            apps.addAll(mUnfreezePeriodFailMap);
            mUnfreezePeriodFailMap.clear();
            Iterator<FrozenAppRecord> it = apps.iterator();
            while (it.hasNext()) {
                FrozenAppRecord appRecord = it.next();
                if (FrozenConfig.isUnFreezePerSupport || (SystemState.getInstance().isPlugged() && FrozenConfig.isUnFreezePerPlugSupport)) {
                    if (isAllowUnFreezePeriod(appRecord)) {
                        appRecord.handleThaw(SystemState.getInstance().isPlugged() ? FrozenUtils.UNFREEZE_REASON_POWER_CONNECT : FrozenUtils.UNFREEZE_REASON_UNFREEZE_SNS);
                    }
                }
            }
        }
    }

    private void setPeriodsIfNeeded(FrozenAppRecord appRecord) {
        if (appRecord == null) {
            return;
        }
        if (FrozenConfig.getInstance().inUnfreezePeriodList(appRecord.pkgName)) {
            appRecord.setPeriods(FrozenConfig.getInstance().getUnfreezePeriod(appRecord.pkgName));
        } else {
            appRecord.setPeriods(FrozenConfig.getInstance().getDefaultUnfreezePeriod());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleBleStatus(Intent intent) {
        ProcessInfo proc;
        int blePid = intent.getIntExtra(BLE_REGITION_APP, -1);
        String bleDeviceMac = intent.getStringExtra(BLE_DEVICE_MAC);
        if (blePid <= 0 || bleDeviceMac == null) {
            return;
        }
        synchronized (this.mProcs) {
            proc = this.mProcs.get(blePid);
        }
        if (proc == null || proc.mRecord == null) {
            return;
        }
        int status = 0;
        boolean bleConnected = false;
        String action = intent.getAction();
        VSlog.d(TAG, "Bluetooth connection state changed for " + proc.mPkgName + " : " + proc.mUid);
        if (ACTION_BLE_REGITION_APP.equals(action)) {
            status = 2;
        } else if (ACTION_BLE_CONNECTION_STATE_CHANGED.equals(action)) {
            status = intent.getIntExtra(MTKMFRCController.CALLBACK_TAG_STATUS, 0);
            if (FrozenConfig.getInstance().isBLEModernUpdateEnabled()) {
                String deviceType = intent.getStringExtra("device_type");
                if (!TextUtils.isEmpty(deviceType) && !TextUtils.equals("socket", deviceType)) {
                    VSlog.d(TAG, "Bluetooth connection type is " + deviceType + ", ignore this state");
                    status = 0;
                    bleConnected = true;
                }
            }
        }
        proc.mRecord.bleConnectStats = status;
        if (status == 1 || status == 2 || bleConnected) {
            proc.mRecord.bleMacAdd = bleDeviceMac;
            if (proc.mRecord.frozen) {
                this.mHandler.sendMessage(this.mHandler.obtainMessage(22, proc.mRecord));
            }
        } else {
            proc.mRecord.bleMacAdd = null;
        }
        int state = (proc.mRecord.bleConnectStats == 2 || proc.mRecord.bleConnectStats == 1) ? 1 : 0;
        onStateChanged(524288, state, proc.mRecord.uid, proc.mRecord.pkgName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleNotification(int uid, String pkgName) {
        if (TextUtils.isEmpty(pkgName) || !UserHandle.isApp(uid)) {
            return;
        }
        synchronized (this) {
            FrozenAppRecord appRecord = this.mApps.get(createKey(uid, pkgName));
            if (appRecord != null) {
                appRecord.mLastMsgClickTime = System.currentTimeMillis();
                if (appRecord.frozen) {
                    appRecord.handleThaw(FrozenUtils.UNFREEZE_REASON_NOTIFICATION_EXPAND);
                }
            }
        }
    }

    public void updateNotification(String pkgName, int uid) {
        FrozenAppRecord appRecord;
        if (!TextUtils.isEmpty(pkgName) && UserHandle.isApp(uid) && (appRecord = this.mApps.get(createKey(uid, pkgName))) != null) {
            appRecord.mLastReceiveMsgTime = System.currentTimeMillis();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:18:0x003c  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void handleCastStatus(java.lang.String r6, java.lang.String r7, java.lang.String r8) {
        /*
            r5 = this;
            boolean r0 = android.text.TextUtils.isEmpty(r6)
            if (r0 != 0) goto L8c
            boolean r0 = android.text.TextUtils.isEmpty(r7)
            if (r0 != 0) goto L8c
            boolean r0 = android.text.TextUtils.isEmpty(r8)
            if (r0 == 0) goto L14
            goto L8c
        L14:
            java.lang.Integer r0 = java.lang.Integer.valueOf(r6)     // Catch: java.lang.Exception -> L62
            int r0 = r0.intValue()     // Catch: java.lang.Exception -> L62
            boolean r1 = android.os.UserHandle.isApp(r0)     // Catch: java.lang.Exception -> L62
            if (r1 != 0) goto L23
            return
        L23:
            monitor-enter(r5)     // Catch: java.lang.Exception -> L62
            java.util.HashMap<java.lang.String, com.android.server.am.frozen.policy.FrozenAppRecord> r1 = r5.mApps     // Catch: java.lang.Throwable -> L5f
            java.lang.String r2 = r5.createKey(r0, r7)     // Catch: java.lang.Throwable -> L5f
            java.lang.Object r1 = r1.get(r2)     // Catch: java.lang.Throwable -> L5f
            com.android.server.am.frozen.policy.FrozenAppRecord r1 = (com.android.server.am.frozen.policy.FrozenAppRecord) r1     // Catch: java.lang.Throwable -> L5f
            monitor-exit(r5)     // Catch: java.lang.Throwable -> L5f
            if (r1 == 0) goto L5e
            int r2 = r8.hashCode()     // Catch: java.lang.Exception -> L62
            r3 = 0
            r4 = 1
            switch(r2) {
                case -188467748: goto L48;
                case 1675652358: goto L3d;
                default: goto L3c;
            }     // Catch: java.lang.Exception -> L62
        L3c:
            goto L53
        L3d:
            java.lang.String r2 = "stop_casting"
            boolean r2 = r8.equals(r2)     // Catch: java.lang.Exception -> L62
            if (r2 == 0) goto L3c
            r2 = r4
            goto L54
        L48:
            java.lang.String r2 = "enter_casting"
            boolean r2 = r8.equals(r2)     // Catch: java.lang.Exception -> L62
            if (r2 == 0) goto L3c
            r2 = r3
            goto L54
        L53:
            r2 = -1
        L54:
            switch(r2) {
                case 0: goto L5b;
                case 1: goto L58;
                default: goto L57;
            }     // Catch: java.lang.Exception -> L62
        L57:
            goto L5e
        L58:
            r1.castStatus = r3     // Catch: java.lang.Exception -> L62
            goto L5e
        L5b:
            r1.castStatus = r4     // Catch: java.lang.Exception -> L62
        L5e:
            goto L8b
        L5f:
            r1 = move-exception
            monitor-exit(r5)     // Catch: java.lang.Throwable -> L5f
            throw r1     // Catch: java.lang.Exception -> L62
        L62:
            r0 = move-exception
            boolean r1 = com.android.server.am.frozen.state.SystemState.DEBUG
            if (r1 == 0) goto L8b
            java.lang.String r1 = "quickfrozen"
            java.lang.StringBuilder r2 = new java.lang.StringBuilder
            r2.<init>()
            java.lang.String r3 = "handleCastStatus exception = "
            java.lang.StringBuilder r2 = r2.append(r3)
            java.lang.StringBuilder r2 = r2.append(r0)
            java.lang.String r3 = " uid = "
            java.lang.StringBuilder r2 = r2.append(r3)
            java.lang.StringBuilder r2 = r2.append(r6)
            java.lang.String r2 = r2.toString()
            vivo.util.VSlog.e(r1, r2)
        L8b:
            return
        L8c:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.frozen.policy.FrozenQuicker.handleCastStatus(java.lang.String, java.lang.String, java.lang.String):void");
    }

    public ArrayList<FrozenAppRecord> getFrozenAppRecordList() {
        ArrayList<FrozenAppRecord> apps;
        synchronized (this) {
            apps = new ArrayList<>();
            apps.addAll(this.mApps.values());
        }
        return apps;
    }

    public String createKey(int uid, String pkgName) {
        return String.format(Locale.US, "%d_%s", Integer.valueOf(uid), pkgName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleKillFrozenApp(Intent intent) {
        FrozenAppRecord appRecord;
        String pkgName = intent.getStringExtra(VBoostConstants.BUNDLE_KEY_PKG_NAME);
        int uid = intent.getIntExtra("uid", -1);
        VSlog.i(TAG, "handleKillFrozenApp: pkgName = " + pkgName + ", uid = " + uid);
        synchronized (this) {
            appRecord = this.mApps.get(createKey(uid, pkgName));
        }
        if (appRecord != null) {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(13, appRecord));
        }
    }

    @Override // com.android.server.am.frozen.state.WorkingStateManager.StateChangeListener
    public void onStateChanged(int model, int state, int uid) {
        if ((IVivoWorkingState.FROZEN_STATE_MASK & model) == 0 || uid < 10000) {
            return;
        }
        synchronized (this) {
            int count = 0;
            for (Map.Entry<String, FrozenAppRecord> map : this.mApps.entrySet()) {
                FrozenAppRecord value = map.getValue();
                if (model == 2 && ((value.isTTSServiceUidMatched(uid) || (uid == this.mAiServiceUid && value.isTTSServiceUidMatched(this.mAgentUid))) && (value.mWorkingState & 1048576) != 0)) {
                    value.setPlayingOnTTS(state == 1);
                }
                if (value.uid == uid && !value.modeRecorded(model, state)) {
                    value.setWorkingState(state == 1 ? model : 0, model);
                    count++;
                    VSlog.d(TAG, "onStateChanged 3: uid " + uid + " model:" + FrozenAppRecord.STATES_NAMES.get(model) + " state:" + FrozenAppRecord.ONOFF_NAMES.get(state) + " count= " + count + " app:" + value.pkgName);
                    value.onWorkingStateChange(model, state);
                }
            }
        }
    }

    @Override // com.android.server.am.frozen.state.WorkingStateManager.StateChangeListener
    public void onPlayingSilentlyStateChanged(int uid, boolean playingSilently) {
        synchronized (this) {
            for (Map.Entry<String, FrozenAppRecord> entry : this.mApps.entrySet()) {
                FrozenAppRecord value = entry.getValue();
                if (value.uid == uid) {
                    value.onPlayingSilently(playingSilently);
                }
            }
        }
    }

    @Override // com.android.server.am.frozen.state.WorkingStateManager.StateChangeListener
    public void onStateChanged(int model, int state, int uid, int pid) {
        ProcessInfo proc;
        if ((model != 16384 && ((IVivoWorkingState.FROZEN_STATE_MASK & model) == 0 || uid < 10000)) || pid <= 0) {
            return;
        }
        synchronized (this.mProcs) {
            proc = this.mProcs.get(pid);
        }
        if (proc == null || proc.mRecord == null) {
            return;
        }
        if (SystemState.DEBUG) {
            VSlog.d(TAG, "onStateChanged : uid " + uid + " model:" + FrozenAppRecord.STATES_NAMES.get(model) + " state: " + FrozenAppRecord.ONOFF_NAMES.get(state) + " pid:" + pid + " proc:" + proc.mProcName);
        }
        proc.mRecord.setWorkingState(state == 1 ? model : 0, model);
        proc.mRecord.onWorkingStateChange(model, state);
    }

    @Override // com.android.server.am.frozen.state.WorkingStateManager.StateChangeListener
    public void onStateChanged(int model, int state, int uid, String pkgName) {
        if ((IVivoWorkingState.FROZEN_STATE_MASK & model) == 0 || uid < 10000) {
            return;
        }
        if ((model == 131072 || model == 262144) && !FrozenConfig.getInstance().isInConfigList(FrozenConfig.PACKAGE_LIST_TYPE_REQUEST_AUDIO_FOCUS, pkgName)) {
            return;
        }
        if (SystemState.DEBUG) {
            VSlog.d(TAG, "onStateChanged  : pkgName " + pkgName + " uid:" + uid + " model:" + FrozenAppRecord.STATES_NAMES.get(model) + " state:" + FrozenAppRecord.ONOFF_NAMES.get(state));
        }
        synchronized (this) {
            FrozenAppRecord appRecord = this.mApps.get(createKey(uid, pkgName));
            if (appRecord == null) {
                VSlog.d(TAG, "onStateChanged not found app error :" + pkgName + uid + " model:" + model + " state:" + FrozenAppRecord.ONOFF_NAMES.get(state));
                mayStashForSpecialServices(model, state, uid, pkgName);
                return;
            }
            appRecord.setWorkingState(state == 1 ? model : 0, model);
            if (model == 131072 && state == 1) {
                this.mHandler.removeMessages(3, appRecord);
                this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(3, appRecord), 10000L);
                VSlog.d(TAG, pkgName + ": will cancel request audio focus after 10s");
            }
            if (model == 262144 && state == 1) {
                this.mHandler.removeMessages(4, appRecord);
                this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(4, appRecord), 15000L);
                VSlog.d(TAG, pkgName + ": will cacel bluetooth start app after 15s");
            }
            appRecord.onWorkingStateChange(model, state);
        }
    }

    private void mayStashForSpecialServices(int model, int state, int uid, String pkgName) {
        int stashedModel;
        if ((276824064 & model) != 0) {
            synchronized (this.mStashedStates) {
                if (!this.mStashedStates.containsKey(pkgName) && state == 1) {
                    Bundle bundle = new Bundle();
                    bundle.putInt(STASHED_KEY_MODEL, model);
                    bundle.putInt("uid", uid);
                    this.mStashedStates.put(pkgName, bundle);
                } else if (this.mStashedStates.containsKey(pkgName)) {
                    Bundle bundle2 = this.mStashedStates.get(pkgName);
                    int stashedModel2 = bundle2.getInt(STASHED_KEY_MODEL);
                    if (state == 1) {
                        stashedModel = stashedModel2 | model;
                    } else {
                        stashedModel = (~model) & stashedModel2;
                    }
                    if (stashedModel == 0) {
                        this.mStashedStates.remove(pkgName);
                    } else {
                        bundle2.putInt(STASHED_KEY_MODEL, stashedModel);
                    }
                }
            }
        }
    }

    public void reportFreezeStatusAsync(String str, int i, boolean z, int i2) {
        ProcessInfo processInfo;
        synchronized (this.mProcs) {
            processInfo = this.mProcs.get(i);
        }
        if (processInfo != null && str.equals(processInfo.mProcName) && !isSystemApp(processInfo)) {
            Message messageObtainMessage = this.mHandler.obtainMessage(24);
            messageObtainMessage.obj = processInfo;
            messageObtainMessage.arg1 = z ? 1 : 0;
            messageObtainMessage.arg2 = i2;
            this.mHandler.sendMessage(messageObtainMessage);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onAllowFreezeChanged(ProcessInfo proc, boolean allowFreeze, int procState) {
        boolean infoInList;
        synchronized (this.mProcs) {
            infoInList = this.mProcs.contains(proc.mPid);
        }
        if (infoInList && proc.mRecord != null) {
            if (SystemState.DEBUG) {
                VSlog.d(TAG, "reportFreezeStatusAsync :" + proc.mProcName + " " + proc.mPid + " " + allowFreeze + " state " + procState);
            }
            proc.allowFreeze = allowFreeze;
            proc.mProcState = procState;
            proc.mRecord.computeFreezeStatus();
            proc.mRecord.onProcessStateChange();
        }
    }

    public void handleNetWorkStateChange(boolean netWorkAllowFreeze, int netType) {
        this.mHandler.removeMessages(17);
        this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(17, netType, -1, Boolean.valueOf(netWorkAllowFreeze)), netWorkAllowFreeze ? VivoBackupCommonUtil.RETRY_BIND_INTERVAL : 0L);
    }

    public void triggerFreezeOrUnfreeze(boolean freeze, int netType) {
        HashSet<String> pkgList = FrozenConfig.getInstance().getConfigListWithType(FrozenConfig.PACKAGE_LIST_TYPE_FROZEN_OFFLINE);
        if (pkgList == null || pkgList.isEmpty()) {
            return;
        }
        HashSet<FrozenAppRecord> apps = new HashSet<>();
        synchronized (this) {
            apps.addAll(this.mApps.values());
        }
        Iterator<FrozenAppRecord> it = apps.iterator();
        while (it.hasNext()) {
            FrozenAppRecord appRecord = it.next();
            if (appRecord != null && pkgList.contains(appRecord.pkgName)) {
                if (freeze) {
                    if (appRecord.frozen && netType == 1) {
                        this.mFreezerHandle.forceThaw(appRecord.uid, appRecord.pkgName, FrozenUtils.UNFREEZE_REASON_CONNECTIVITY_CHANGE);
                        return;
                    }
                    appRecord.handleStateChange();
                } else if (appRecord.frozen) {
                    appRecord.handleThaw(FrozenUtils.UNFREEZE_REASON_CONNECTIVITY_CHANGE);
                }
            }
        }
    }

    public void handleScreenStateChange(boolean isScreenOn) {
        if (isScreenOn) {
            this.mHandler.removeMessages(15);
            this.mHandler.removeMessages(14);
            this.mHandler.sendMessage(this.mHandler.obtainMessage(15));
            this.mHandler.removeMessages(29);
            return;
        }
        this.mHandler.removeMessages(15);
        this.mHandler.removeMessages(14);
        this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(14), VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        this.mHandler.sendEmptyMessageDelayed(29, 20000L);
        updateHomeVisible(false);
    }

    public void handleScreenOffFrozenDisable() {
        unfreezeInputMethod();
        unfreezeWallpaper();
        unfreezeForegroundApp();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleScreenOn() {
        int mScreenState = SystemState.getInstance().getScreenState();
        if (mScreenState != 2 && mScreenState != 6) {
            return;
        }
        unfreezeInputMethod();
        unfreezeWallpaper();
        unfreezeForegroundApp();
        triggerAppScreenStateChange();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleScreenOff() {
        int mScreenState = SystemState.getInstance().getScreenState();
        if (mScreenState == 2 || mScreenState == 6) {
            return;
        }
        freezeInputMethod();
        freezeWallpaper();
        freezeForegroundApp();
        triggerAppScreenStateChange();
    }

    private void triggerAppScreenStateChange() {
        this.mApps.forEach(new BiConsumer() { // from class: com.android.server.am.frozen.policy.FrozenQuicker$$ExternalSyntheticLambda2
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                FrozenQuicker.lambda$triggerAppScreenStateChange$0((String) obj, (FrozenAppRecord) obj2);
            }
        });
    }

    static /* synthetic */ void lambda$triggerAppScreenStateChange$0(String key, FrozenAppRecord record) {
        if ((record.mWorkingState & VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ) != 0 || (!record.frozen && record.isGameApp)) {
            record.onScreenStateChanged();
        }
    }

    private boolean skipSpecialAppAnrWhenScreenOff(ProcessRecord processRecord) {
        ApplicationInfo applicationInfo;
        SystemState systemState = SystemState.getInstance();
        int screenState = systemState.getScreenState();
        if (screenState == 2 || screenState == 6 || (applicationInfo = processRecord.getApplicationInfo()) == null) {
            return false;
        }
        return systemState.isCurrentInputMethod(applicationInfo.packageName) || systemState.isWallpaperService(applicationInfo.packageName);
    }

    public boolean shouldSkipAnr(ProcessRecord processRecord) {
        if (!processRecord.isFrozen()) {
            return false;
        }
        return skipSpecialAppAnrWhenScreenOff(processRecord);
    }

    private void freezeInputMethod() {
        int uid;
        if (VivoCastUtils.isCarDisplayRunning()) {
            VSlog.i(TAG, "carnetworking is running ,skip!");
            return;
        }
        if (SystemState.isQuickFrozenPause) {
            VSlog.i(TAG, "freezeInputMethod isQuickFrozenPause true ,skip!!!");
            return;
        }
        String mCurrentInputMethod = SystemState.getInstance().getInputMethod();
        if (SystemState.getInstance().isPlugged() && FrozenConfig.getInstance().inScreenOffDefaultBlackList(mCurrentInputMethod)) {
            VSlog.i(TAG, "isPlugged is true and " + mCurrentInputMethod + " belong to screen_off_black_list");
            return;
        }
        if (mCurrentInputMethod != null) {
            try {
                uid = AppGlobals.getPackageManager().getPackageUid(mCurrentInputMethod, BufferUsage.CAMERA_OUTPUT, ActivityManager.getCurrentUser());
            } catch (Exception e) {
                uid = -1;
            }
            if (uid > 0) {
                if (SystemState.DEBUG) {
                    VSlog.d(TAG, "freezeInputMethod mCurrentInputMethod = " + mCurrentInputMethod);
                }
                this.mFreezerHandle.freeze(uid, mCurrentInputMethod);
            }
        }
    }

    private void unfreezeInputMethod() {
        int uid;
        String mCurrentInputMethod = SystemState.getInstance().getInputMethod();
        if (SystemState.DEBUG) {
            VSlog.d(TAG, "unfreezeInputMethod mCurrentInputMethod = " + mCurrentInputMethod);
        }
        if (mCurrentInputMethod != null) {
            try {
                uid = AppGlobals.getPackageManager().getPackageUid(mCurrentInputMethod, BufferUsage.CAMERA_OUTPUT, ActivityManager.getCurrentUser());
            } catch (Exception e) {
                uid = -1;
            }
            if (uid > 0) {
                this.mFreezerHandle.forceThaw(uid, mCurrentInputMethod, FrozenUtils.UNFREEZE_REASON_SCREEN_ON);
            }
        }
    }

    private void freezeWallpaper() {
        int uid;
        if (SystemState.isQuickFrozenPause) {
            VSlog.i(TAG, "freezeWallpaper isQuickFrozenPause true ,skip!!!");
            return;
        }
        Set<String> wallPapers = SystemState.getInstance().getWallPapers();
        for (String wallpaperPkg : wallPapers) {
            if (!TextUtils.isEmpty(wallpaperPkg) && !SystemState.getInstance().isSystemApp(wallpaperPkg, -1)) {
                try {
                    uid = AppGlobals.getPackageManager().getPackageUid(wallpaperPkg, BufferUsage.CAMERA_OUTPUT, ActivityManager.getCurrentUser());
                } catch (Exception e) {
                    uid = -1;
                }
                if (uid <= 0) {
                    continue;
                } else {
                    if (isPerceptible(uid)) {
                        VSlog.i(TAG, "mWallPaper hasFgService or hasOngoingNotification, packageName = " + wallpaperPkg + " uid = " + uid);
                        return;
                    }
                    if (SystemState.DEBUG) {
                        VSlog.d(TAG, "freezeWallpaper mWallPaper = " + wallpaperPkg);
                    }
                    if (FrozenConfig.getInstance().isInBlackListFromPemSource(wallpaperPkg)) {
                        VSlog.i(TAG, "mWallPaper isBlackListFromPemSource packageName = " + wallpaperPkg);
                        return;
                    }
                    this.mFreezerHandle.forceFreeze(uid, wallpaperPkg);
                }
            }
        }
    }

    private void unfreezeWallpaper() {
        int uid;
        Set<String> wallPapers = SystemState.getInstance().getWallPapers();
        for (String wallpaperPkg : wallPapers) {
            if (!TextUtils.isEmpty(wallpaperPkg) && !SystemState.getInstance().isSystemApp(wallpaperPkg, -1)) {
                if (SystemState.DEBUG) {
                    VSlog.d(TAG, "unfreezeWallpaper mWallPaper = " + wallpaperPkg);
                }
                try {
                    uid = AppGlobals.getPackageManager().getPackageUid(wallpaperPkg, BufferUsage.CAMERA_OUTPUT, ActivityManager.getCurrentUser());
                } catch (Exception e) {
                    uid = -1;
                }
                if (uid > 0) {
                    this.mFreezerHandle.forceThaw(uid, wallpaperPkg, FrozenUtils.UNFREEZE_REASON_SCREEN_ON);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void frozenIMEOrWallpaperAgain(String pkgName, int uid) {
        int mScreenState = SystemState.getInstance().getScreenState();
        if (mScreenState != 2 && mScreenState != 6) {
            if (SystemState.getInstance().isCurrentInputMethod(pkgName)) {
                freezeInputMethod();
            } else if (SystemState.getInstance().isWallpaperService(pkgName)) {
                freezeWallpaper();
            }
        }
    }

    private void freezeForegroundApp() {
        this.mWaitingFrozenForegroundApp = FreezeStateHelperImpl.getInstance().getForegroundApp();
        if (this.mWaitingFrozenForegroundApp == null || this.mWaitingFrozenForegroundApp.size() <= 0) {
            VSlog.i(TAG, "can't get foreground app!");
            return;
        }
        Iterator<Integer> it = this.mWaitingFrozenForegroundApp.keySet().iterator();
        while (it.hasNext()) {
            int uid = it.next().intValue();
            String pkgName = this.mWaitingFrozenForegroundApp.get(Integer.valueOf(uid));
            String appInfo = "pkgName[" + pkgName + "], uid[" + uid + "]";
            VSlog.i(TAG, "foreground app is " + appInfo);
            if (!FrozenConfig.getInstance().isPemAllowFrozen(pkgName)) {
                VSlog.i(TAG, appInfo + " isn't in freeze white list!");
            } else {
                FrozenAppRecord appRecord = this.mApps.get(createKey(uid, pkgName));
                if (appRecord == null) {
                    VSlog.i(TAG, "appRecord is null!");
                    return;
                }
                appRecord.handleStateChange();
            }
        }
    }

    private void unfreezeForegroundApp() {
        if (this.mWaitingFrozenForegroundApp == null || this.mWaitingFrozenForegroundApp.size() <= 0) {
            return;
        }
        Iterator<Integer> it = this.mWaitingFrozenForegroundApp.keySet().iterator();
        while (it.hasNext()) {
            int uid = it.next().intValue();
            String pkgName = this.mWaitingFrozenForegroundApp.get(Integer.valueOf(uid));
            if (this.mFreezerHandle.isPackageFrozen(uid, pkgName)) {
                this.mFreezerHandle.forceThaw(uid, pkgName, FrozenUtils.UNFREEZE_REASON_SCREEN_ON);
            }
        }
        this.mWaitingFrozenForegroundApp.clear();
    }

    public void handleFreezeAll() {
        synchronized (this) {
            for (FrozenAppRecord appRecord : this.mApps.values()) {
                if (!appRecord.frozen) {
                    appRecord.onScreenStateChanged();
                }
            }
        }
    }

    public void addVirtualDisplay(String pkgName, int uid) {
        FrozenAppRecord appRecord = this.mApps.get(createKey(uid, pkgName));
        if (appRecord != null) {
            appRecord.addVirtualDisplayChange(true);
            if (SystemState.DEBUG) {
                VSlog.d(TAG, "addVirtualDisplay :" + pkgName);
            }
        }
    }

    public void removeVirtualDisplay(String pkgName, int uid) {
        FrozenAppRecord appRecord = this.mApps.get(createKey(uid, pkgName));
        if (appRecord != null) {
            appRecord.addVirtualDisplayChange(false);
            if (SystemState.DEBUG) {
                VSlog.d(TAG, "removeVirtualDisplay :" + pkgName);
            }
        }
    }

    public boolean isAudioOn(int uid, String pkgName) {
        FrozenAppRecord appRecord;
        synchronized (this) {
            appRecord = this.mApps.get(createKey(uid, pkgName));
        }
        if (appRecord != null) {
            boolean isAudioOn = appRecord.isAudioOn();
            VSlog.i(TAG, "isAudioOn: app[" + pkgName + ", " + uid + "], audio : " + (isAudioOn ? "on" : SystemAutoRecoverService.VALUE_SWITCH_OFF));
            return isAudioOn;
        }
        return false;
    }

    public void blackListOrWhiteListChange(boolean isBlackList) {
        this.mHandler.sendMessage(this.mHandler.obtainMessage(2, Boolean.valueOf(isBlackList)));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateBlackListOrWhiteListInformationLocked(boolean isBlackList) {
        for (Map.Entry<String, FrozenAppRecord> map : this.mApps.entrySet()) {
            FrozenAppRecord value = map.getValue();
            if (isBlackList) {
                if (!FrozenConfig.getInstance().isPemAllowFrozen(value.pkgName)) {
                    value.isInPemBlackList = true;
                    if (value.frozen && value.caller == 2 && !SystemState.getInstance().isCurrentInputMethod(value.pkgName) && !SystemState.getInstance().isWallpaperService(value.pkgName) && (!FrozenConfig.getInstance().isImApp(value.pkgName) || !FrozenImApp.getInstance().getImFrozenSupport())) {
                        if (!BenchMarkMode.getInstance().isInBenchmarkMode() && SystemState.getInstance().inNormalMode()) {
                            if (SystemState.DEBUG) {
                                VSlog.i(TAG, value.pkgName + " add to black list, thaw");
                            }
                            value.handleThaw(FrozenUtils.UNFREEZE_REASON_CHANGE_BLACK_LIST);
                        }
                    }
                } else if (value.isInPemBlackList) {
                    if (SystemState.DEBUG) {
                        VSlog.i(TAG, value.pkgName + " remove to black list, try to frozen");
                    }
                    value.isInPemBlackList = false;
                    value.delayToHandleStateChange(VivoBackupCommonUtil.RETRY_BIND_INTERVAL, true);
                }
            } else if (FrozenConfig.getInstance().isPemAllowFrozen(value.pkgName)) {
                value.isInPemWhiteList = true;
                if (!value.frozen && !SystemState.getInstance().isCurrentInputMethod(value.pkgName) && !SystemState.getInstance().isWallpaperService(value.pkgName)) {
                    if (SystemState.DEBUG) {
                        VSlog.i(TAG, value.pkgName + " add to white list, try to frozen");
                    }
                    value.delayToHandleStateChange(10000L, true);
                }
            } else {
                if (value.frozen && value.caller == 2 && !SystemState.getInstance().isCurrentInputMethod(value.pkgName)) {
                    if (SystemState.DEBUG) {
                        VSlog.i(TAG, value.pkgName + " remove to white list, thaw");
                    }
                    value.handleThaw(FrozenUtils.UNFREEZE_REASON_CHANGE_WHITE_LIST);
                }
                value.isInPemWhiteList = false;
            }
        }
    }

    public void handleBinderFull(int uid, String packageName, String reason) {
        if (SystemState.getInstance().isCurrentInputMethod(packageName)) {
            FreezeStateHelperImpl.getInstance().forceStopPackage(packageName, UserHandle.getUserId(uid), reason);
        } else {
            this.mFreezerHandle.forceThaw(uid, packageName, reason);
        }
        FrozenDataInfo data = new FrozenDataInfo(uid, packageName, 5, 1);
        FrozenDataManager.getInstance().onBinderFull(data);
    }

    public void ensureAlarmManagerNonNull() {
        if (this.mAlarmManager == null) {
            this.mAlarmManager = (AlarmManager) this.mContext.getSystemService(AlarmManager.class);
        }
    }

    private void setKillAppAlarmIfNeededLocked(FrozenAppRecord appRecord) {
        if (FreezeAppType.getInstance().isBankApp(appRecord)) {
            if (!checkCaller(appRecord.caller)) {
                VSlog.i(TAG, "caller is " + FrozenDataInfo.convertCaller(appRecord.caller));
                return;
            }
            if (!appRecord.mEverForeground) {
                VSlog.i(TAG, "never open!");
                return;
            }
            ensureAlarmManagerNonNull();
            if (this.mAlarmManager != null) {
                long triggerAtMillis = System.currentTimeMillis() + appRecord.getKillPeriod();
                this.mAlarmManager.setExact(1, triggerAtMillis, getKillAppPendingIntent(appRecord.pkgName, appRecord.uid));
            }
        }
    }

    private void setUnfreezeAlarm(FrozenAppRecord appRecord) {
        long triggerAtMillis;
        if (SystemState.IS_OVERSEAS) {
            VSlog.i(TAG, "IS_OVERSEAS not allow setUnfreezeAlarm");
            return;
        }
        if (FrozenConfig.getInstance().isImApp(appRecord.pkgName)) {
            VSlog.i(TAG, appRecord.pkgName + " is IM App , not allow Period unfreeze!! ");
            return;
        }
        if (!checkCaller(appRecord.caller)) {
            VSlog.i(TAG, "caller is " + FrozenDataInfo.convertCaller(appRecord.caller));
            return;
        }
        if (!SystemState.getInstance().inNormalMode()) {
            VSlog.i(TAG, "in sleep mode.");
            return;
        }
        if (!appRecord.mEverForeground) {
            VSlog.i(TAG, "never open!");
            return;
        }
        if (SystemState.getInstance().isWallpaperService(appRecord.pkgName) || SystemState.getInstance().isCurrentInputMethod(appRecord.pkgName)) {
            VSlog.i(TAG, "package is waller or method");
            return;
        }
        if (!isAllowUnFreezePeriod(appRecord)) {
            VSlog.i(TAG, appRecord.pkgName + " not allow Period unfreeze!! ");
            return;
        }
        ensureAlarmManagerNonNull();
        if (this.mAlarmManager != null) {
            boolean plugged = SystemState.getInstance().isPlugged() && FrozenConfig.isUnFreezePerPlugSupport;
            if (appRecord.isInPemBlackList) {
                if (!isNotificationOpen(appRecord.pkgName, appRecord.uid)) {
                    triggerAtMillis = System.currentTimeMillis() + 600000;
                } else {
                    long triggerAtMillis2 = System.currentTimeMillis();
                    triggerAtMillis = triggerAtMillis2 + TaskRGC.FLESH_TIME_THREDSHOLD;
                }
            } else {
                long triggerAtMillis3 = System.currentTimeMillis();
                triggerAtMillis = triggerAtMillis3 + appRecord.getNextPeriod(plugged);
            }
            VSlog.i(TAG, "triggerAtMillis = " + triggerAtMillis + " pkgName = " + appRecord.pkgName + " plugged = " + plugged + " SystemState.getInstance().isPlugged() = " + SystemState.getInstance().isPlugged() + " FrozenConfig.isUnFreezePerPlugSupport = " + FrozenConfig.isUnFreezePerPlugSupport);
            this.mAlarmManager.setExact(1, triggerAtMillis, getUnfreezeAppPendingIntent(appRecord.pkgName, appRecord.uid));
        }
    }

    public void removeUnfreezeAlarmLocked(FrozenAppRecord appRecord) {
        this.mHandler.removeMessages(6, appRecord);
        PendingIntent pendingIntent = this.mUnfreezeAppPendingIntents.get(appRecord.uid);
        if (pendingIntent == null) {
            return;
        }
        this.mUnfreezeAppPendingIntents.remove(appRecord.uid);
        ensureAlarmManagerNonNull();
        if (this.mAlarmManager != null) {
            this.mAlarmManager.cancel(pendingIntent);
        }
    }

    private void removeKillAppAlarmLocked(FrozenAppRecord appRecord) {
        PendingIntent pendingIntent = this.mKillAppPendingIntents.get(appRecord.uid);
        if (pendingIntent == null) {
            return;
        }
        this.mKillAppPendingIntents.remove(appRecord.uid);
        ensureAlarmManagerNonNull();
        if (this.mAlarmManager != null) {
            this.mAlarmManager.cancel(pendingIntent);
        }
    }

    private PendingIntent getUnfreezeAppPendingIntent(String pkgName, int uid) {
        Intent intent = new Intent(ACTION_UNFREEZE_SNS).putExtra(VBoostConstants.BUNDLE_KEY_PKG_NAME, pkgName).putExtra("uid", uid);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this.mContext, uid, intent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        this.mUnfreezeAppPendingIntents.put(uid, pendingIntent);
        return pendingIntent;
    }

    private PendingIntent getKillAppPendingIntent(String pkgName, int uid) {
        Intent intent = new Intent(ACTION_KILL_FROZEN_APP).putExtra(VBoostConstants.BUNDLE_KEY_PKG_NAME, pkgName).putExtra("uid", uid);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this.mContext, uid, intent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        this.mKillAppPendingIntents.put(uid, pendingIntent);
        return pendingIntent;
    }

    public boolean isPerceptible(int uid) {
        String pkgName = null;
        synchronized (this) {
            Iterator<FrozenAppRecord> it = this.mApps.values().iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                FrozenAppRecord appRecord = it.next();
                if (appRecord.uid == uid) {
                    if (appRecord.hasFgService()) {
                        return true;
                    }
                    pkgName = appRecord.pkgName;
                }
            }
            if (!TextUtils.isEmpty(pkgName)) {
                return hasOngoingNotification(pkgName, uid);
            }
            return false;
        }
    }

    public boolean isPerceptible(FrozenAppRecord appRecord) {
        if (appRecord == null) {
            return false;
        }
        if (!appRecord.hasFgService() && !hasOngoingNotification(appRecord.pkgName, appRecord.uid)) {
            return false;
        }
        return true;
    }

    public boolean isNotificationOpen(String pkgName, int uid) {
        if (this.mNotificationManager == null) {
            this.mNotificationManager = (NotificationManager) this.mContext.getSystemService(NotificationManager.class);
        }
        if (this.mNotificationManager != null) {
            return this.mNotificationManager.isNotificationOpen(pkgName, uid);
        }
        return false;
    }

    public boolean hasNotificationWithin30(FrozenAppRecord appRecord) {
        return System.currentTimeMillis() - appRecord.mLastReceiveMsgTime < VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL;
    }

    public boolean hasOngoingNotification(String pkgName, int uid) {
        if (this.mNotificationManager == null) {
            this.mNotificationManager = (NotificationManager) this.mContext.getSystemService(NotificationManager.class);
        }
        if (this.mNotificationManager != null) {
            return this.mNotificationManager.hasOngoingNotification(pkgName, uid);
        }
        return false;
    }

    public void keepFreezeAwayFor(String pkg, int uid, int reason) {
        synchronized (this) {
            FrozenAppRecord appRecord = this.mApps.get(createKey(uid, pkg));
            if (appRecord != null) {
                appRecord.keepFreezeAwayFor(reason);
            }
        }
    }

    private boolean checkCaller(int caller) {
        return caller == 2 || caller == 0;
    }

    public long getBeginTime(int uid, String pkgName) {
        if (!FrozenConfig.isFeatureSupport) {
            return 0L;
        }
        if (this.mLastFrozen != null && this.mLastFrozen.uid == uid && this.mLastFrozen.pkgName != null && this.mLastFrozen.pkgName.equals(pkgName)) {
            return this.mLastFrozen.enterBgTime;
        }
        synchronized (this) {
            FrozenAppRecord record = this.mApps.get(createKey(uid, pkgName));
            if (record == null) {
                return 0L;
            }
            return record.enterBgTime;
        }
    }

    private int convertCaller(int flag) {
        if (flag == 8) {
            return 2;
        }
        if (flag == 16) {
            return 0;
        }
        if (flag == 32) {
            return 1;
        }
        return 4;
    }

    public ArrayList<FrozenAppRecord> getAppList() {
        ArrayList<FrozenAppRecord> apps;
        synchronized (this) {
            apps = new ArrayList<>();
            apps.addAll(this.mApps.values());
        }
        return apps;
    }

    public FrozenAppRecord getFrozenAppRecord(String pkgName, int uid) {
        FrozenAppRecord frozenAppRecord;
        synchronized (this) {
            frozenAppRecord = this.mApps.get(createKey(uid, pkgName));
        }
        return frozenAppRecord;
    }

    private final class RingTypePlayingListener extends AudioFeatures.AudioFeatureCallback {
        private static final String PLAY_STATE_START = "1";
        private static final String TAG_CALLBACK_TRACKSTATE = "TrackState";
        private static final String TARGET_STREAM_TYPE = String.valueOf(2);

        public RingTypePlayingListener(Context context) {
            super(context, TAG_CALLBACK_TRACKSTATE, (Object) null);
        }

        public String onCallback(String playingState, Object obj) {
            boolean inRinging;
            String streamType = null;
            String state = null;
            if (!TextUtils.isEmpty(playingState)) {
                String[] infos = playingState.split(";");
                for (String info : infos) {
                    String value = String.valueOf(info.charAt(info.length() - 1));
                    if (info.startsWith("streamType")) {
                        streamType = value;
                    } else if (info.startsWith("playState")) {
                        state = value;
                    }
                }
            }
            if (TextUtils.equals(TARGET_STREAM_TYPE, streamType) && !TextUtils.isEmpty(state) && FrozenQuicker.this.mInRinging != (inRinging = TextUtils.equals("1", state))) {
                if (SystemState.DEBUG) {
                    VSlog.d(FrozenQuicker.TAG, "Ringing state changed, now is " + inRinging);
                }
                FrozenQuicker.this.mInRinging = inRinging;
                FrozenQuicker.this.mHandler.removeMessages(28);
                FrozenQuicker.this.mHandler.sendMessageDelayed(FrozenQuicker.this.mHandler.obtainMessage(28), FrozenQuicker.this.mInRinging ? 0L : 1000L);
                return null;
            }
            return null;
        }

        public void registerToAudioFeature(Context context) {
            AudioFeatures audioFeatures = new AudioFeatures(context, TAG_CALLBACK_TRACKSTATE, (Object) null);
            audioFeatures.registerAudioFeatureCallback(this, TAG_CALLBACK_TRACKSTATE, (Object) null);
        }
    }

    private final class AudioModeListener implements AudioManager.OnModeChangedListener {
        private AudioModeListener() {
        }

        @Override // android.media.AudioManager.OnModeChangedListener
        public void onModeChanged(int mode) {
            boolean inCall = mode == 2 || mode == 3;
            if (FrozenQuicker.this.mInCall != inCall) {
                if (SystemState.DEBUG) {
                    VSlog.d(FrozenQuicker.TAG, "InCall state changed, now is " + inCall);
                }
                FrozenQuicker.this.mInCall = inCall;
                FrozenQuicker.this.mHandler.removeMessages(28);
                FrozenQuicker.this.mHandler.sendMessageDelayed(FrozenQuicker.this.mHandler.obtainMessage(28), FrozenQuicker.this.mInCall ? 0L : 1000L);
            }
        }
    }

    public class H extends Handler {
        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 0:
                    synchronized (FrozenQuicker.this) {
                        ProcessInfo pi = (ProcessInfo) msg.obj;
                        FrozenQuicker.this.addAppLocked(pi);
                    }
                    return;
                case 1:
                    synchronized (FrozenQuicker.this) {
                        ProcessInfo pi2 = (ProcessInfo) msg.obj;
                        FrozenQuicker.this.removeAppLocked(pi2);
                    }
                    return;
                case 2:
                    synchronized (FrozenQuicker.this) {
                        FrozenQuicker.this.updateBlackListOrWhiteListInformationLocked(((Boolean) msg.obj).booleanValue());
                    }
                    return;
                case 3:
                    FrozenAppRecord appRecord = (FrozenAppRecord) msg.obj;
                    FrozenQuicker.this.onStateChanged(131072, 0, appRecord.uid, appRecord.pkgName);
                    return;
                case 4:
                    FrozenAppRecord blueToothAppRecord = (FrozenAppRecord) msg.obj;
                    FrozenQuicker.this.onStateChanged(262144, 0, blueToothAppRecord.uid, blueToothAppRecord.pkgName);
                    return;
                case 5:
                    FrozenAppRecord snsAppRecord = (FrozenAppRecord) msg.obj;
                    if (snsAppRecord != null && snsAppRecord.frozen) {
                        if ((FrozenConfig.isUnFreezePerSupport || (SystemState.getInstance().isPlugged() && FrozenConfig.isUnFreezePerPlugSupport)) && !BenchMarkMode.getInstance().isInBenchmarkMode()) {
                            if (FrozenQuicker.this.isAllowUnFreezePeriod(snsAppRecord)) {
                                snsAppRecord.handleThaw(SystemState.getInstance().isPlugged() ? FrozenUtils.UNFREEZE_REASON_POWER_CONNECT : FrozenUtils.UNFREEZE_REASON_UNFREEZE_SNS);
                                return;
                            }
                            return;
                        } else {
                            synchronized (FrozenQuicker.mUnfreezePeriodFailMap) {
                                VSlog.i(FrozenQuicker.TAG, "MSG_ID_UNFREEZE_SNS add pkgName = " + snsAppRecord.pkgName + " uid = " + snsAppRecord.uid);
                                if (!FrozenQuicker.mUnfreezePeriodFailMap.contains(snsAppRecord)) {
                                    FrozenQuicker.mUnfreezePeriodFailMap.add(snsAppRecord);
                                }
                            }
                            return;
                        }
                    }
                    return;
                case 6:
                    FrozenAppRecord periodAppRecord = (FrozenAppRecord) msg.obj;
                    FrozenQuicker.this.mHandler.sendMessageDelayed(FrozenQuicker.this.mHandler.obtainMessage(5, periodAppRecord), SystemState.getInstance().isInteractive() ? 0L : 3000L);
                    return;
                case 7:
                    FrozenQuicker.this.handleFreezeAppWidget();
                    return;
                case 8:
                    ProcessInfo procInfo = (ProcessInfo) msg.obj;
                    synchronized (FrozenQuicker.this) {
                        FrozenQuicker.this.handleAppAnrLocked(procInfo, msg.arg1);
                    }
                    return;
                case 9:
                case 10:
                case 12:
                case 18:
                case 21:
                default:
                    return;
                case 11:
                    FrozenQuicker.this.handleFreezeStateChanged((FreezeRecord) msg.obj);
                    return;
                case 13:
                    FrozenAppRecord killAppRecord = (FrozenAppRecord) msg.obj;
                    synchronized (FrozenQuicker.this) {
                        if (killAppRecord != null) {
                            if (killAppRecord.frozen) {
                                FreezeStateHelperImpl.getInstance().forceStopPackage(killAppRecord.pkgName, UserHandle.getUserId(killAppRecord.uid), FrozenQuicker.FORCE_STOP_REASON_KILL_FROZEN_APP);
                            }
                        }
                    }
                    return;
                case 14:
                    FrozenQuicker.this.handleScreenOff();
                    return;
                case 15:
                    FrozenQuicker.this.handleScreenOn();
                    return;
                case 16:
                    FrozenQuicker.this.frozenIMEOrWallpaperAgain((String) msg.obj, msg.arg1);
                    return;
                case 17:
                    FrozenQuicker.this.triggerFreezeOrUnfreeze(((Boolean) msg.obj).booleanValue(), msg.arg1);
                    return;
                case 19:
                    FrozenQuicker.this.handleUnFreezeAppWidgetShow();
                    return;
                case 20:
                    FrozenQuicker.this.updateAppWidgetChange((String) msg.obj, msg.arg2, msg.arg1);
                    return;
                case 22:
                    FrozenAppRecord bleAppRecord = (FrozenAppRecord) msg.obj;
                    if (bleAppRecord != null) {
                        bleAppRecord.handleThaw(FrozenUtils.UNFREEZE_REASON_BLE_CONNECT);
                        return;
                    }
                    return;
                case 23:
                    FrozenQuicker.this.handleDeviceAdminStateChanged((String) msg.obj, msg.arg1, msg.arg2 == 1);
                    return;
                case 24:
                    FrozenQuicker.this.onAllowFreezeChanged((ProcessInfo) msg.obj, msg.arg1 == 1, msg.arg2);
                    return;
                case 25:
                    Bundle data = (Bundle) msg.obj;
                    String pkg = data.getString(VBoostConstants.BUNDLE_KEY_PKG_NAME);
                    if (SystemState.DEBUG) {
                        VSlog.d(FrozenQuicker.TAG, "reapply state for " + pkg);
                    }
                    FrozenQuicker.this.onStateChanged(data.getInt(FrozenQuicker.STASHED_KEY_MODEL), 1, data.getInt("uid"), pkg);
                    return;
                case 26:
                    FrozenQuicker.this.onFgActivityChanged((String) msg.obj, msg.arg1, msg.arg2);
                    return;
                case 27:
                    if (msg.arg2 == 1) {
                        FrozenQuicker.this.mWms.uidRunning(msg.arg1, (String) msg.obj);
                        return;
                    } else {
                        FrozenQuicker.this.mWms.uidStopped(msg.arg1, (String) msg.obj);
                        return;
                    }
                case 28:
                    FrozenQuicker.this.onAudioModeChanged(FrozenQuicker.this.mInCall || FrozenQuicker.this.mInRinging);
                    return;
                case 29:
                    FrozenQuicker.this.handleFreezeAll();
                    return;
                case 30:
                    synchronized (FrozenQuicker.this) {
                        for (FrozenAppRecord r : FrozenQuicker.this.mApps.values()) {
                            if (r.uid == msg.arg1) {
                                r.setBindTTSServiceUid(msg.arg2);
                            }
                        }
                    }
                    return;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onAudioModeChanged(final boolean inCall) {
        synchronized (this) {
            this.mApps.forEach(new BiConsumer() { // from class: com.android.server.am.frozen.policy.FrozenQuicker$$ExternalSyntheticLambda1
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    FrozenQuicker.lambda$onAudioModeChanged$1(inCall, (String) obj, (FrozenAppRecord) obj2);
                }
            });
        }
    }

    static /* synthetic */ void lambda$onAudioModeChanged$1(boolean inCall, String key, FrozenAppRecord appRecord) {
        if (inCall && appRecord.isAudioOn()) {
            appRecord.setNonFreezeInCall(true);
        } else if (!inCall) {
            appRecord.setNonFreezeInCall(false);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onFgActivityChanged(String pkg, int uid, int fgActivityShown) {
        String key = createKey(uid, pkg);
        synchronized (this) {
            FrozenAppRecord appRecord = this.mApps.get(key);
            if (appRecord != null) {
                appRecord.setHasFgActivity(fgActivityShown != 0);
            }
        }
    }

    public String getDisplayAppName(String pkgName) {
        return "[" + pkgName + "]=[" + getApplicationName(pkgName) + "]";
    }

    public String getApplicationName(String pkgName) throws PackageManager.NameNotFoundException {
        if (TextUtils.isEmpty(pkgName)) {
            return "unknown";
        }
        if (this.mAppNameCache.containsKey(pkgName)) {
            return this.mAppNameCache.get(pkgName);
        }
        try {
            if (this.mPackageManager == null) {
                this.mPackageManager = this.mContext.getPackageManager();
            }
            PackageInfo packageInfo = this.mPackageManager.getPackageInfo(pkgName, 0);
            String appName = packageInfo.applicationInfo.loadLabel(this.mPackageManager).toString();
            if (!TextUtils.isEmpty(appName)) {
                this.mAppNameCache.put(pkgName, appName);
            }
            return appName;
        } catch (Exception e) {
            e.printStackTrace();
            return "unknown";
        }
    }

    public void dumpQuickFrozenInformation(PrintWriter pw, String[] args, int opti) {
        if (!SystemProperties.get("persist.vivo.frozen.allow_dump", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes")) {
            pw.println("-----persist.vivo.frozen.allow_dump is no------");
            return;
        }
        if (args.length >= 2) {
            if ("--IM".equals(args[1])) {
                FrozenImApp.getInstance().dumpImFrozen(pw, args, opti);
                return;
            }
            if ("--addSceneFreezerAppList".equals(args[1])) {
                FrozenConfig.getInstance().addThirdPartyAppBlackList(String.valueOf(args[2]));
                return;
            } else if ("--closeFrozen".equals(args[1])) {
                FrozenConfig.isFeatureSupport = Boolean.parseBoolean(args[2]);
                return;
            } else {
                SceneFreezer.getInstance().dumpSceneFrozenInformation(pw, args, opti);
                return;
            }
        }
        pw.println("-----quick-frozen information------");
        synchronized (this) {
            StringBuilder builderAllApp = new StringBuilder(1024);
            StringBuilder builderaAllow = new StringBuilder(1024);
            StringBuilder builderNotAllow = new StringBuilder(1024);
            StringBuilder builderFrozen = new StringBuilder(1024);
            StringBuilder builderInBlackList = new StringBuilder(1024);
            int allAppSize = 0;
            int allowSize = 0;
            int notAllowSize = 0;
            int frozenSize = 0;
            int inBlackList = 0;
            for (Map.Entry<String, FrozenAppRecord> map : this.mApps.entrySet()) {
                FrozenAppRecord pkgInfo = map.getValue();
                if (pkgInfo.frozen) {
                    int frozenSize2 = frozenSize + 1;
                    builderFrozen.append("#frozen ").append(frozenSize2).append(" ");
                    builderFrozen.append(pkgInfo.toString());
                    frozenSize = frozenSize2;
                } else if (pkgInfo.isInPemBlackList && FrozenConfig.isBlackListFromPem) {
                    int inBlackList2 = inBlackList + 1;
                    builderInBlackList.append("#BlackList ").append(inBlackList2).append(" ");
                    builderInBlackList.append(pkgInfo.toString());
                    inBlackList = inBlackList2;
                } else if (pkgInfo.isAllowFrozen() && !pkgInfo.isSystemApp && ((!pkgInfo.isInPemBlackList && FrozenConfig.isBlackListFromPem) || (FrozenConfig.isWhiteListFromPem && pkgInfo.isInPemWhiteList))) {
                    int allowSize2 = allowSize + 1;
                    builderaAllow.append("#allow ").append(allowSize2).append(" ");
                    builderaAllow.append(pkgInfo.toString());
                    allowSize = allowSize2;
                } else {
                    int notAllowSize2 = notAllowSize + 1;
                    builderNotAllow.append("#unallow ").append(notAllowSize2).append(" ");
                    builderNotAllow.append(pkgInfo.toString());
                    notAllowSize = notAllowSize2;
                }
                allAppSize++;
                builderAllApp.append(pkgInfo.toString());
            }
            pw.println("#frozen -- size " + frozenSize);
            pw.println(builderFrozen.toString());
            pw.println("------------------------------------------\n");
            pw.println("#allow -- size " + allowSize);
            pw.println(builderaAllow.toString());
            pw.println("------------------------------------------\n");
            pw.println("#unallow -- size " + notAllowSize);
            pw.println(builderNotAllow.toString());
            pw.println("------------------------------------------\n");
            pw.println("#builderAllApp -- size " + allAppSize);
            pw.println(builderAllApp.toString());
            if (FrozenConfig.isBlackListFromPem) {
                pw.println("------------------------------------------\n");
                pw.println("#Blacklist -- size " + inBlackList);
                pw.println(builderInBlackList.toString());
                pw.println("------------------------");
                pw.println("------PEM Black List, length = " + FrozenConfig.mBlackListFromPem.size());
                Iterator<String> it = FrozenConfig.mBlackListFromPem.iterator();
                while (it.hasNext()) {
                    String pkgName = it.next();
                    pw.println(getDisplayAppName(pkgName));
                }
                pw.println("------------------------");
            } else if (FrozenConfig.isWhiteListFromPem) {
                pw.println("------------------------");
                pw.println("------PEM White List, length = " + FrozenConfig.mWhiteListFromPem.size());
                Iterator<String> it2 = FrozenConfig.mWhiteListFromPem.iterator();
                while (it2.hasNext()) {
                    String pkgName2 = it2.next();
                    pw.println(getDisplayAppName(pkgName2));
                }
                pw.println("------------------------");
            }
            Iterator<Map.Entry<String, HashSet<String>>> iterator = FrozenConfig.mConfigList.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, HashSet<String>> entry = iterator.next();
                String key = entry.getKey();
                StringBuilder builderAllApp2 = builderAllApp;
                Iterator<Map.Entry<String, HashSet<String>>> iterator2 = iterator;
                pw.println("------" + key + " list ,length = " + entry.getValue().size());
                for (Iterator<String> it3 = entry.getValue().iterator(); it3.hasNext(); it3 = it3) {
                    String pkgName3 = it3.next();
                    pw.println(getDisplayAppName(pkgName3));
                }
                pw.println("------------------------");
                builderAllApp = builderAllApp2;
                iterator = iterator2;
            }
            if (FrozenConfig.sDownloadThresholdAppList.size() > 0) {
                pw.println("------Download Threshold List, length = " + FrozenConfig.sDownloadThresholdAppList.size());
                for (String pkgName4 : FrozenConfig.sDownloadThresholdAppList.keySet()) {
                    pw.println(getDisplayAppName(pkgName4));
                }
                pw.println("------------------------");
            }
            FrozenConfig.getInstance().dumpList(pw);
            pw.println("------mCurrentInputMethod " + getDisplayAppName(SystemState.getInstance().getInputMethod()));
            if (SystemState.getInstance().getWallPapers() != null) {
                Set<String> wallpapers = SystemState.getInstance().getWallPapers();
                for (String wallpaper : wallpapers) {
                    pw.println("------mWallPaper " + getDisplayAppName(wallpaper));
                    wallpapers = wallpapers;
                }
            } else {
                pw.println("------mWallPaper null ");
            }
            if (FrozenConfig.isFeatureSupport) {
                pw.println("---isQuickFrozenSupport " + FrozenConfig.isFeatureSupport);
            }
            if (FrozenConfig.isBlackListFromPem) {
                pw.println("---isBlackListFromPem " + FrozenConfig.isBlackListFromPem);
            }
            if (SystemState.isQuickFrozenPause) {
                pw.println("---isQuickFrozenPause " + SystemState.isQuickFrozenPause);
            }
            if (FrozenConfig.isWhiteListFromPem) {
                pw.println("---isWhiteListFromPem " + FrozenConfig.isWhiteListFromPem);
            }
            if (BenchMarkMode.inBenchmarkMode) {
                pw.println("---inBenchmarkMode " + BenchMarkMode.inBenchmarkMode);
            }
            if (SystemState.screenOffFrozenEnable) {
                pw.println("---screenOffFrozenEnable " + SystemState.screenOffFrozenEnable);
            }
            if (FrozenConfig.isUnFreezePerSupport) {
                pw.println("---isUnFreezePerSupport " + FrozenConfig.isUnFreezePerSupport);
            }
            if (FrozenConfig.isMuteCheckSupport) {
                pw.println("---isMuteCheckSupport " + FrozenConfig.isMuteCheckSupport);
            }
            pw.println("------------------------");
        }
        pw.println("---frozen cts manager---");
        pw.println("mUsbConnected=" + SystemState.mUsbConnected);
        pw.println("mHeadSetPlug=" + SystemState.mHeadSetPlug);
        pw.println("mFingerUnlockOpen=" + SystemState.mFingerUnlockOpen);
        pw.println("mFaceUnlockOpen=" + SystemState.mFaceUnlockOpen);
        pw.println("mSystemLocales=" + SystemState.mSystemLocales);
        pw.println("isVUSBDRunning=" + SystemState.getInstance().isVUSBDRunning());
        pw.println("isADBDRunning=" + SystemState.getInstance().isADBDRunning());
        pw.println("------------------------");
        pw.println("-------finish-----------------");
    }
}
