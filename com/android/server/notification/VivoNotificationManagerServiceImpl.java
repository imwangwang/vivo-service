package com.android.server.notification;

import android.R;
import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.AppGlobals;
import android.app.AutomaticZenRule;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.UriMatcher;
import android.content.pm.ApplicationInfo;
import android.content.pm.IPackageManager;
import android.content.pm.PackageManager;
import android.content.pm.PackageManagerInternal;
import android.content.pm.ParceledListSlice;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.database.Cursor;
import android.media.AudioAttributes;
import android.media.IRingtonePlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Message;
import android.os.PowerManager;
import android.os.Process;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.service.notification.INotificationListener;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.ArraySet;
import com.android.internal.os.BackgroundThread;
import com.android.internal.util.ArrayUtils;
import com.android.internal.util.Preconditions;
import com.android.server.LocalServices;
import com.android.server.am.FreezeStateHelperImpl;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.am.firewall.VivoXspaceBgStartController;
import com.android.server.am.frozen.FrozenInjectorImpl;
import com.android.server.am.frozen.netdata.FrozenDataInfo;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.notification.ManagedServices;
import com.android.server.notification.NotificationManagerService;
import com.android.server.notification.PreferencesHelper;
import com.android.server.pm.UserManagerInternal;
import com.android.server.policy.VivoPolicyConstant;
import com.android.server.wm.VivoDragDropReport;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VibrationUtils;
import com.vivo.server.pem.usage.URMessenger;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.rms.RmsInjectorImpl;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorService;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vgc.AbsVivoVgcManager;
import vivo.app.vivolight.AbsVivoLightManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNotificationManagerServiceImpl implements IVivoNotificationManagerService {
    static final String ABE_DATA_COLLECT_ACTION = "com.vivo.abe.thirdapp.lifecontrol_framework_data_collect";
    static final String ABE_DATA_COLLECT_EVENT_ID = "110";
    static final String ABE_DATA_COLLECT_LABEL_ID = "1103";
    private static final int FLAG_NOTICE = 2;
    private static final int FLAG_RECORD = 1;
    private static final int HASTE_DEGREE_MAX = 100;
    private static final int HASTE_DEGREE_MIN = 0;
    private static final int HASTE_DEGREE_TRIGGER = 50;
    private static final int INTERNAL_NOTIFICATION_TYPE_NORMAL = 0;
    private static final int INTERNAL_NOTIFICATION_TYPE_PUSH = 1;
    public static boolean IS_VOS = false;
    static final int MAX_RETRY_TIMES = 10;
    private static final String MMS_SLOT0_CHANNEL_ID = "mms_slot0_channel";
    private static final String MMS_SLOT1_CHANNEL_ID = "mms_slot1_channel";
    static final int NEED_PREVENT_FORM_NOTIFICATION = 1;
    private static final String NOTIFICATION_DEFAULT_THIRD_LISTENER_VGC = "notification_default_third_listeners_apps";
    private static final String NOTIFICATION_OVERLOAD_EVENT_ID = "F751";
    private static final String NOTIFICATION_OVERLOAD_EVENT_LABEL = "F751|10001";
    private static final int NO_HASTE_MODE_DELAY_MS = 15;
    private static final int NO_HASTE_MODE_RESET_MS = 1000;
    public static final String PKG_LAUNCHER = "com.android.launcher3";
    static final int RETRY_INTERVAL = 10000;
    private static final boolean SUPPORTED_DYNAMIC_VIBRATION;
    private static final int SYSTEM_NOTIFICATION_CODE = 1;
    private static final int SYSTEM_SOUND_CODE = 2;
    private static final String TAG = "NotificationService";
    private static final int VIBRATE_DYNAMIC = 2;
    private static final int VIBRATE_NONE = 0;
    private static final int VIBRATE_STANDARD = 1;
    private String[] SUPPRESS_SENSITIVE_MECHANISM_PKGS;
    private List<Integer> mAIEAllowReasonList;
    AbeProviderObserver mAbeProviderObserver;
    private ActivityManager mActivityManager;
    private AlarmManager mAlarmManager;
    private NotificationAttentionHelper mAttentionHelper;
    private int mCurrentUserId;
    private int mDefaultNotificationLedOff;
    private int mDefaultNotificationLedOn;
    private Handler mHandler;
    private Handler mInternalAbeHandler;
    private PendingIntent mInternalAbePendingIntent;
    private HandlerThread mInternalAbeThread;
    private boolean mIsSupportPhysicalMute;
    private NotificationRecord mLedNotification;
    private NotificationManagerService.NotificationListeners mListeners;
    private NotificationBadBehaviorManager mNotificationBadBehaviorManager;
    private NotificationBlackListManager mNotificationBlackListManager;
    private NotificationClassifyManager mNotificationClassifyManager;
    private Handler mNotificationHandler;
    private NotificationManagerService mNotificationManagerService;
    private boolean mNotificationNoticeStates;
    private boolean mNotificationVideoStates;
    private PowerManager.WakeLock mNotificationWakeLock;
    NotificationWhiteListManager mNotificationWhiteListManager;
    private VivoSettingObserver mObserver;
    private IPackageManager mPackageManager;
    private PackageManager mPackageManagerClient;
    private BroadcastReceiver mPartialVHiddenReceiver;
    private PowerManager mPowerManager;
    private PreferencesHelper mPreferencesHelper;
    private RankingHandler mRankingHandler;
    private Handler mSoundTitleHandler;
    private String mSoundUri;
    private VivoSuperXNotificationManager mSuperXNotificationManager;
    private List<String> mThirdAppListenerList;
    private UserManagerInternal mUserManagerInternal;
    private VivoFirewall mVivoFirewall;
    private AbsVivoLightManager mVlight;
    private ZenModeHelper mZenModeHelper;
    private static final int MAX_NOTIFICATIONS = SystemProperties.getInt("persist.sys.notification.max", 120);
    private static final String[] GRANTED_APPS = {"com.android.systemui", "com.vivo.pushservice", "com.vivo.vmcs", "com.vivo.abe"};
    private static final int MY_UID = Process.myUid();
    private static final int MY_PID = Process.myPid();
    private static final int DEBUG_VIVO_NMSLEDS = SystemProperties.getInt("persist.sys.debug.nmsleds", 1);
    public static String INDICATOR_CONFIG = SystemProperties.get("persist.vivo.phone.indicator", "No_indicator");
    final Object mBindFailedLock = new Object();
    BindFailedRunnable mBindFailedRunnable = null;
    boolean mIsBindFailedRunnableEnqueue = false;
    private Runnable mStopNotificationSoundRunnable = new Runnable() { // from class: com.android.server.notification.VivoNotificationManagerServiceImpl.1
        @Override // java.lang.Runnable
        public void run() {
            VivoNotificationManagerServiceImpl.this.stopNotificationSound();
        }
    };
    private int mHasteDegree = 0;
    private long mLastPostTime = 0;
    private Object mHasteLock = new Object();
    HashMap<String, Integer> mAbeNotificationMap = new HashMap<>();
    HashMap<String, String> mAbeNotificationCountsMap = new HashMap<>();
    private final Uri THIRD_APP = Uri.parse("content://com.vivo.abe.thirdapp.lifecontrol.provider/ThirdApp");
    String[] appProjection = {VivoDragDropReport.REPORT_ID_KEY, "pkg", "bgLifeCycleSwitchOn", "bgNotificationSwitchOn", "bgLifeCycleInterval", "sysCallerList", "rxData", "txData", "notifyState"};
    boolean hasSetAlarm = false;
    private int mNotificationVibrate = 2;
    private int mMessageVibrateSim1 = 2;
    private int mMessageVibrateSim2 = 2;
    private int mCalendarVibrate = 2;
    private final ArrayMap<Uri, String> mCacheSoundTitle = new ArrayMap<>(20);
    private int mNotificationVibrateIntensity = 2;
    private final ArrayMap<String, Integer> mSpecialGrantedAppUids = new ArrayMap<>(4);
    private final List<String> mRequestedTimeoutNotificationKeys = new ArrayList();
    private final BroadcastReceiver mReceiver = new BroadcastReceiver() { // from class: com.android.server.notification.VivoNotificationManagerServiceImpl.2
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action.equals(VivoNotificationManagerServiceImpl.ABE_DATA_COLLECT_ACTION)) {
                VSlog.d(VivoNotificationManagerServiceImpl.TAG, "receive ABE_DATA_COLLECT_ACTION");
                VivoNotificationManagerServiceImpl.this.mInternalAbeHandler.post(VivoNotificationManagerServiceImpl.this.mAbeInternalTask);
            }
        }
    };
    private boolean mHasInsistentVibration = false;
    private int mSystemUiUID = -1000;
    private ArrayMap<String, Integer> mAppNeedRecord = new ArrayMap<>();
    private boolean mIsAllowLight = true;
    private boolean mLightFlag = true;
    private ArrayList<String> mVLightPackageList = new ArrayList<>();
    private final String LIGHT_SETTING_MAIN_TOGGLE = "vivo_breathing_light_remind_toggle_state";
    private final String LIGHT_SETTING_NOTIFICATION_TOGGLE = "vivo_breathing_light_remind_notification_toggle_state";
    private ArraySet<String> mVlightNotiList = new ArraySet<>();
    private ArrayList<String> mSecretSystemAppList = new ArrayList<>();
    private ArrayMap<String, SuperXBinder> mSuperXBinderMap = new ArrayMap<>();
    private Object mSuperXLock = new Object();
    private int[] mAIEAllowList = {VivoSuperXNotificationManager.SCENE_CLOSE_REASON, VivoSuperXNotificationManager.USERREMOVE_REASON, VivoSuperXNotificationManager.NOTINLIST_REASON, 65536};
    private ArrayMap<String, PendingIntent> mScheduleNotiList = new ArrayMap<>();
    private Runnable mAbeInternalTask = new Runnable() { // from class: com.android.server.notification.VivoNotificationManagerServiceImpl.8
        @Override // java.lang.Runnable
        public void run() {
            if (NotificationManagerService.DBG) {
                VSlog.d(VivoNotificationManagerServiceImpl.TAG, "Its time to run task...");
            }
            VivoNotificationManagerServiceImpl.this.mAlarmManager.set(0, System.currentTimeMillis() + 86400000, VivoNotificationManagerServiceImpl.this.mInternalAbePendingIntent);
        }
    };
    private final HandlerThread mGetSoundTitleThread = new HandlerThread("notification_sound_title");
    private String mAudioTitleForVibrate = "";
    private boolean mBlockHappened = false;
    private UriMatcher mSoundUriMatcher = new UriMatcher(-1);
    private boolean mIsCtsVInstalled = false;
    private String[] mSupportCustomFunPkgs = {VivoSuperXNotificationManager.ASSIST_PKG, "com.vivo.aiengine", "com.vivo.pushservice"};

    static {
        SUPPORTED_DYNAMIC_VIBRATION = SystemProperties.getInt(Vivo4DGameVibratorService.PROP_DEVICE_SUPPORT_GAME_EFFECT, 0) == 1 && SystemProperties.getInt("persist.vivo.support.sound.vibrate", 0) == 1;
        IS_VOS = FtBuild.getOsName().equals("vos");
    }

    public VivoNotificationManagerServiceImpl(NotificationManagerService notificationManagerService, Handler handler, PreferencesHelper preferencesHelper, PackageManager packageManagerClient, IPackageManager packageManager, NotificationManagerService.NotificationListeners listeners, AlarmManager alarmManager, RankingHelper rankingHelper, RankingHandler rankingHandler, ZenModeHelper zenModeHelper, NotificationAttentionHelper attentionHelper) {
        this.mAIEAllowReasonList = new ArrayList();
        this.SUPPRESS_SENSITIVE_MECHANISM_PKGS = null;
        this.mNotificationManagerService = notificationManagerService;
        this.mPackageManagerClient = packageManagerClient;
        this.mHandler = handler;
        this.mPreferencesHelper = preferencesHelper;
        this.mListeners = listeners;
        this.mAlarmManager = alarmManager;
        this.mPackageManager = packageManager;
        this.mNotificationWhiteListManager = new NotificationWhiteListManager(this.mNotificationManagerService.getContext(), this.mNotificationManagerService, preferencesHelper);
        this.mNotificationBlackListManager = new NotificationBlackListManager(this.mNotificationManagerService.getContext(), this.mNotificationManagerService);
        this.mNotificationBadBehaviorManager = new NotificationBadBehaviorManager(this.mNotificationManagerService.getContext(), this.mNotificationManagerService);
        this.mNotificationClassifyManager = new NotificationClassifyManager(packageManagerClient, this.mNotificationManagerService.getContext(), this.mHandler, this.mNotificationManagerService, this.mGetSoundTitleThread);
        VivoRankingHelperImpl impl = (VivoRankingHelperImpl) rankingHelper.getVivoInjectInstance();
        impl.setClassifyManager(this.mNotificationClassifyManager);
        Resources resources = this.mNotificationManagerService.getContext().getResources();
        this.mDefaultNotificationLedOn = resources.getInteger(R.integer.config_defaultPictureInPictureGravity);
        this.mDefaultNotificationLedOff = resources.getInteger(R.integer.config_defaultPeakRefreshRate);
        this.mObserver = new VivoSettingObserver(this.mHandler);
        this.mCurrentUserId = UserHandle.myUserId();
        this.mNotificationHandler = new Handler(BackgroundThread.get().getLooper()) { // from class: com.android.server.notification.VivoNotificationManagerServiceImpl.3
            @Override // android.os.Handler
            public void handleMessage(Message msg) {
                VivoNotificationManagerServiceImpl.this.collectNotificationData(msg.obj.toString());
            }
        };
        this.mZenModeHelper = zenModeHelper;
        this.mRankingHandler = rankingHandler;
        this.mPowerManager = (PowerManager) this.mNotificationManagerService.getContext().getSystemService("power");
        this.mSuperXNotificationManager = new VivoSuperXNotificationManager(this, this.mNotificationManagerService.getContext(), this.mHandler);
        this.mIsSupportPhysicalMute = SystemProperties.getBoolean("persist.vivo.sensor.silencekey.support", false);
        this.mUserManagerInternal = (UserManagerInternal) LocalServices.getService(UserManagerInternal.class);
        this.mAttentionHelper = attentionHelper;
        this.mAIEAllowReasonList = getAIEAllowReason();
        this.SUPPRESS_SENSITIVE_MECHANISM_PKGS = this.mNotificationManagerService.getContext().getResources().getStringArray(50726678);
    }

    public void setHandler(Handler handler) {
        this.mHandler = handler;
    }

    public void onStart(PermissionHelper helper) {
        regiterBroadcastReceiver();
        this.mGetSoundTitleThread.start();
        this.mNotificationWhiteListManager.onStart(helper);
        this.mNotificationBlackListManager.onStart();
        this.mNotificationBadBehaviorManager.onStart();
        this.mNotificationClassifyManager.onStart();
        readSystemVibrationMode();
        this.mSoundTitleHandler = this.mGetSoundTitleThread.getThreadHandler();
        this.mSoundUriMatcher.addURI("media", "internal/audio/media/#", 2);
        this.mSoundUriMatcher.addURI("settings", "system/notification_sound", 1);
        initWakeLock();
        initAllowBreath();
    }

    public void loadVGCData() {
        if (this.mListeners == null) {
            return;
        }
        this.mThirdAppListenerList = new ArrayList();
        AbsVivoVgcManager vgcManager = null;
        if (VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
            vgcManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoVgcManager();
        }
        if (vgcManager != null) {
            ContentValues cv = vgcManager.getContentValues(NOTIFICATION_DEFAULT_THIRD_LISTENER_VGC, (ContentValues) null);
            if (cv == null || cv.isEmpty()) {
                return;
            }
            ArrayMap<String, Object> mVGCData = cv.getValues();
            for (Map.Entry<String, Object> entry : mVGCData.entrySet()) {
                String values = (String) entry.getValue();
                if ("TRUE".equalsIgnoreCase(values)) {
                    this.mThirdAppListenerList.add(entry.getKey());
                }
            }
        }
        for (String appName : this.mThirdAppListenerList) {
            ArraySet<ComponentName> approvedListeners = this.mListeners.queryPackageForServices(appName, 786432, 0);
            for (int k = 0; k < approvedListeners.size(); k++) {
                ComponentName cn = approvedListeners.valueAt(k);
                this.mListeners.addDefaultComponentOrPackage(cn.flattenToString());
            }
            ArraySet<ComponentName> defaultListeners = this.mListeners.getDefaultComponents();
            for (int i = 0; i < defaultListeners.size(); i++) {
                try {
                    ComponentName cn2 = defaultListeners.valueAt(i);
                    this.mNotificationManagerService.getBinderService().setNotificationListenerAccessGrantedForUser(cn2, 0, true, true);
                } catch (RemoteException ex) {
                    VSlog.d(TAG, "loadVGC error ", ex);
                }
            }
        }
    }

    public void onSystemReady() {
        this.mVlight = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoLightManager();
        this.mNotificationWhiteListManager.onSystemReady();
        this.mVivoFirewall = VivoFirewall.getInstance(this.mNotificationManagerService.getContext());
    }

    private void regiterBroadcastReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(ABE_DATA_COLLECT_ACTION);
        IntentFilter bbklogFilter = new IntentFilter();
        bbklogFilter.addAction(VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED);
        this.mNotificationManagerService.getContext().registerReceiver(new BroadcastReceiver() { // from class: com.android.server.notification.VivoNotificationManagerServiceImpl.4
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                boolean status = "on".equals(intent.getStringExtra("adblog_status"));
                NotificationManagerService.DBG = status;
                ZenModeHelper.DEBUG = status;
            }
        }, bbklogFilter, 2);
        IntentFilter partialFilter = new IntentFilter();
        partialFilter.addAction("android.intent.action.PACKAGE_CHANGED");
        partialFilter.addDataScheme("package");
        this.mPartialVHiddenReceiver = new BroadcastReceiver() { // from class: com.android.server.notification.VivoNotificationManagerServiceImpl.5
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                if ("vPartialHiding pkg".equals(intent.getStringExtra("android.intent.extra.REASON"))) {
                    VivoNotificationManagerServiceImpl.this.mZenModeHelper.setPartialApplications();
                    VivoNotificationManagerServiceImpl.this.mRankingHandler.requestSort();
                }
            }
        };
        this.mNotificationManagerService.getContext().registerReceiverAsUser(this.mPartialVHiddenReceiver, UserHandle.ALL, partialFilter, null, null, 2);
        IntentFilter vgc_filter = new IntentFilter();
        vgc_filter.addAction("vivo.intent.action.CBS_UPDATE_RES");
        this.mNotificationManagerService.getContext().registerReceiver(new BroadcastReceiver() { // from class: com.android.server.notification.VivoNotificationManagerServiceImpl.6
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                VivoNotificationManagerServiceImpl.this.loadVGCData();
            }
        }, vgc_filter, 2);
    }

    public void checkStopNotificationSound(Uri soundUri, boolean looping, NotificationRecord record) {
        String soundScheme = "";
        if (soundUri != null) {
            if (RingtoneManager.isDefault(soundUri) && (soundUri = getActualSoundUri(soundUri, record)) == null) {
                return;
            }
            List<String> path = soundUri.getPathSegments();
            if (path != null && path.size() > 0) {
                soundScheme = path.get(0);
            }
        }
        if (!looping && "external".equals(soundScheme)) {
            this.mHandler.removeCallbacks(this.mStopNotificationSoundRunnable);
            this.mHandler.postDelayed(this.mStopNotificationSoundRunnable, 10000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopNotificationSound() {
        this.mAttentionHelper.mSoundNotificationKey = null;
        long identity = Binder.clearCallingIdentity();
        try {
            try {
                IRingtonePlayer player = this.mAttentionHelper.mAudioManager.getRingtonePlayer();
                if (player != null) {
                    player.stopAsync();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public void cancelEarliestNotificationLocked(NotificationRecord goingToEnqueue) {
        synchronized (this.mNotificationManagerService.mNotificationLock) {
            cancelEarliestNotification(goingToEnqueue);
        }
    }

    private void cancelEarliestNotification(NotificationRecord goingToEnqueue) {
        NotificationRecord goingToCancel;
        int count = this.mNotificationManagerService.mNotificationList.size() + this.mNotificationManagerService.mEnqueuedNotifications.size();
        if (count >= MAX_NOTIFICATIONS) {
            NotificationRecord earliestNotification = null;
            NotificationRecord earliestPushNotification = null;
            int N = this.mNotificationManagerService.mNotificationList.size();
            for (int i = 0; i < N; i++) {
                NotificationRecord record = (NotificationRecord) this.mNotificationManagerService.mNotificationList.get(i);
                if (!shouldNotCancel(record, goingToEnqueue)) {
                    earliestNotification = getEarlierNotification(earliestNotification, record);
                    if (isPush(record.getNotification())) {
                        earliestPushNotification = getEarlierNotification(earliestPushNotification, record);
                    }
                }
            }
            if (earliestPushNotification != null) {
                goingToCancel = earliestPushNotification;
            } else {
                goingToCancel = earliestNotification;
            }
            if (goingToCancel != null && !isGroupHasOnlyOneChild(goingToCancel.getSbn())) {
                VSlog.e(TAG, "All notifications have reached the limit:" + MAX_NOTIFICATIONS + ". So we need cancel the earliest notification: " + goingToCancel);
                cancelNotificationInternal(goingToCancel);
            }
        }
    }

    private NotificationRecord getEarlierNotification(NotificationRecord current, NotificationRecord next) {
        if (current == null || next.getRankingTimeMs() < current.getRankingTimeMs()) {
            return next;
        }
        return current;
    }

    private boolean shouldNotCancel(NotificationRecord r, NotificationRecord goingToEnqueue) {
        boolean isOngoingOrForeGroundService = (r.getNotification().flags & 66) != 0;
        if (isOngoingOrForeGroundService) {
            VSlog.d(TAG, "Skip notification because it has FLAG_ONGOING_EVENT or FLAG_FOREGROUND_SERVICE flag . record: " + r);
        }
        return isOngoingOrForeGroundService || isGroupSummaryAndHasChildren(r) || isSummaryOfGoiongToEnqueue(r, goingToEnqueue) || isSuperXNotification(r);
    }

    private boolean isGroupSummaryAndHasChildren(NotificationRecord r) {
        if (r.getSbn().getNotification().isGroupSummary()) {
            List<NotificationRecord> groupNotifications = this.mNotificationManagerService.findGroupNotificationsLocked(r.getSbn().getPackageName(), r.getSbn().getGroupKey(), r.getSbn().getUserId());
            if (groupNotifications.size() > 1) {
                VSlog.d(TAG, "Skip notification because it is summary and has children. record: " + r);
                return true;
            }
            return false;
        }
        return false;
    }

    private boolean isSummaryOfGoiongToEnqueue(NotificationRecord r, NotificationRecord goingToEnqueue) {
        if (r.getNotification().isGroupSummary() && goingToEnqueue.getNotification().isGroupChild() && r.getSbn().getGroupKey().equals(goingToEnqueue.getSbn().getGroupKey())) {
            VSlog.d(TAG, "Skip notification because it is summary of notification going to enqueue. record: " + r);
            return true;
        }
        return false;
    }

    private boolean isGroupHasOnlyOneChild(StatusBarNotification sbn) {
        if (sbn.getNotification().isGroupChild() && !sbn.getGroupKey().contains("ranker_group")) {
            List<NotificationRecord> groupNotifications = this.mNotificationManagerService.findGroupNotificationsLocked(sbn.getPackageName(), sbn.getGroupKey(), sbn.getUserId());
            if (groupNotifications.size() == 2) {
                for (int i = 0; i < groupNotifications.size(); i++) {
                    if (groupNotifications.get(i).getSbn().getNotification().isGroupSummary()) {
                        VSlog.e(TAG, "Notification is group and it's summary has only one child. We remove both!");
                        cancelNotificationInternal(groupNotifications.get(0));
                        cancelNotificationInternal(groupNotifications.get(1));
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public void cancelNotificationInternal(NotificationRecord goingToCancel) {
        cancelNotificationInternal(goingToCancel, 2);
    }

    public void cancelNotificationInternal(final NotificationRecord goingToCancel, final int reason) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.notification.VivoNotificationManagerServiceImpl$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$cancelNotificationInternal$0(goingToCancel, reason);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$cancelNotificationInternal$0(NotificationRecord goingToCancel, int reason) {
        synchronized (this.mNotificationManagerService.mNotificationLock) {
            boolean successRemove = this.mNotificationManagerService.removeFromNotificationListsLocked(goingToCancel);
            this.mNotificationManagerService.cancelNotificationLocked(goingToCancel, true, reason, true, (String) null, SystemClock.elapsedRealtime());
            VSlog.d(TAG, "The Record " + goingToCancel.getSbn().getKey() + " has remove " + successRemove);
        }
    }

    private boolean isPush(Notification notification) {
        return notification.internalType == 1;
    }

    public boolean isPushSummary(StatusBarNotification sbn) {
        return isPush(sbn.getNotification()) && sbn.getNotification().isGroupSummary() && sbn.getGroupKey().contains("om.vivo.pushservice.notification.lessimportant");
    }

    private void enqueueClassified(final StatusBarNotification statusBarNotification) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.notification.VivoNotificationManagerServiceImpl.7
            @Override // java.lang.Runnable
            public void run() {
                boolean isNeedClassify = true;
                synchronized (VivoNotificationManagerServiceImpl.this.mNotificationManagerService.mNotificationLock) {
                    NotificationRecord old = (NotificationRecord) VivoNotificationManagerServiceImpl.this.mNotificationManagerService.mNotificationsByKey.get(statusBarNotification.getKey());
                    if (old != null) {
                        isNeedClassify = false;
                    }
                }
                if (isNeedClassify) {
                    VivoNotificationManagerServiceImpl.this.mNotificationClassifyManager.enqueueClassified(statusBarNotification);
                } else {
                    VSlog.d(VivoNotificationManagerServiceImpl.TAG, "already existed. key=" + statusBarNotification.getKey());
                }
            }
        });
    }

    public void beforeEnqueue(int callingUid, String pkg, StatusBarNotification statusBarNotification) throws InterruptedException {
        checkHaste(callingUid, pkg);
        enqueueClassified(statusBarNotification);
    }

    private void checkHaste(int callingUid, String pkg) throws InterruptedException {
        boolean isSystemNotification = this.mNotificationManagerService.isUidSystemOrPhone(callingUid) || VivoPermissionUtils.OS_PKG.equals(pkg);
        if (!isSystemNotification || pkg.equals("com.android.providers.downloads")) {
            checkHasteInternal();
        }
    }

    private void checkHasteInternal() throws InterruptedException {
        synchronized (this.mHasteLock) {
            long now = System.currentTimeMillis();
            long freshness = now - this.mLastPostTime;
            this.mLastPostTime = now;
            if (freshness <= 20) {
                this.mHasteDegree += 2;
            } else if (freshness <= 40) {
                this.mHasteDegree++;
            }
            if (freshness >= 1000) {
                this.mHasteDegree = 0;
            } else if (freshness >= 200) {
                this.mHasteDegree -= 10;
            }
            if (this.mHasteDegree > 100) {
                this.mHasteDegree = 100;
            }
            if (this.mHasteDegree < 0) {
                this.mHasteDegree = 0;
            }
        }
        if (this.mHasteDegree >= 50) {
            VSlog.d(TAG, "no haste mode!");
            try {
                Thread.sleep(15L);
            } catch (Exception e) {
            }
        }
    }

    public boolean isCallerSystemOrGrantedApp() {
        if (this.mNotificationManagerService.isCallerSystemOrPhone() || enforceHasZenModePermission(Binder.getCallingUid())) {
            return true;
        }
        return isCallerSpecialGrantedApp();
    }

    public boolean isCallerSpecialGrantedApp() {
        int uid = Binder.getCallingUid();
        Binder.getCallingPid();
        return isSpecialGrantedApp(uid);
    }

    private boolean isSpecialGrantedApp(int uid) {
        int uid2 = UserHandle.getAppId(uid);
        loadSpecialGrantedAppUid();
        int size = this.mSpecialGrantedAppUids.size();
        for (int i = 0; i < size; i++) {
            Integer stashedUid = this.mSpecialGrantedAppUids.valueAt(i);
            if (stashedUid != null && uid2 == stashedUid.intValue()) {
                return true;
            }
        }
        return false;
    }

    private void loadSpecialGrantedAppUid() {
        if (this.mSpecialGrantedAppUids.isEmpty()) {
            for (String app : GRANTED_APPS) {
                try {
                    ApplicationInfo grantedApp = AppGlobals.getPackageManager().getApplicationInfo(app, 0L, UserHandle.getCallingUserId());
                    if (grantedApp != null) {
                        this.mSpecialGrantedAppUids.put(app, Integer.valueOf(grantedApp.uid));
                    }
                } catch (Exception e) {
                    VSlog.d(TAG, "getApplication cause exception: " + e);
                }
            }
        }
    }

    public void enqueueNotificationWithTag(String pkg, String opPkg, String tag, int id, Notification notification, int userId) {
        VSlog.d(TAG, "DEBUG_OVERRIDE_NOTIFY:enqueueNotificationWithTag pkg=" + pkg + " opPkg=" + opPkg + "tag=" + tag + " notification=" + notification + " userId =" + userId);
        if (this.mNotificationClassifyManager.isLuckyMoneyNoti(notification, pkg)) {
            notification.extras.putString("com.vivo.luckyMoney", "true");
        }
        notification.internalType = 0;
        if (("com.vivo.abe".equals(pkg) || "com.vivo.abetest".equals(pkg) || "com.vivo.pushservice".equals(pkg)) && isCallerSystemOrGrantedApp()) {
            enqueueOverrideNotification(pkg, opPkg, tag, id, notification, userId);
        } else {
            this.mNotificationManagerService.enqueueNotificationInternal(pkg, opPkg, Binder.getCallingUid(), Binder.getCallingPid(), tag, id, notification, userId, false);
        }
    }

    public boolean isLatestModeOpen() {
        if (this.mPowerManager == null) {
            return false;
        }
        boolean result = this.mPowerManager.getLastModeStatus() == 1;
        return result;
    }

    private void enqueueOverrideNotification(String pkg, String opPkg, String tag, int id, Notification notification, int userId) {
        int overrideUid;
        boolean isOverrideNotification;
        int overrideUid2 = -1;
        PackageManager pm = this.mNotificationManagerService.getContext().getPackageManager();
        String overridePkg = notification.extras.getCharSequence("override_pkgname", pkg).toString();
        VSlog.d(TAG, "DEBUG_OVERRIDE_NOTIFY: OVERRIDE notification:" + notification + " BY " + pkg + " got overridePkg=" + overridePkg);
        if (pkg.equals(overridePkg)) {
            overrideUid = -1;
            isOverrideNotification = false;
        } else {
            try {
                overrideUid2 = pm.getPackageUidAsUser(overridePkg, userId);
                notification.internalType = 1;
                String overrideChannelId = notification.extras.getCharSequence("channel_id", notification.getChannelId()).toString();
                if (!overrideChannelId.equals(notification.getChannelId())) {
                    notification.setChannel(overrideChannelId);
                }
                VSlog.d(TAG, "DEBUG_OVERRIDE_NOTIFY: OVERRIDE notification:" + notification + " BY " + pkg + " got overrideUid=" + overrideUid2);
                overrideUid = overrideUid2;
                isOverrideNotification = true;
            } catch (Exception e) {
                VSlog.d(TAG, "DEBUG_OVERRIDE_NOTIFY: e= " + e);
                overrideUid = overrideUid2;
                isOverrideNotification = false;
            }
        }
        this.mNotificationManagerService.enqueueNotificationInternal(isOverrideNotification ? overridePkg : pkg, isOverrideNotification ? overridePkg : opPkg, isOverrideNotification ? overrideUid : Binder.getCallingUid(), Binder.getCallingPid(), tag, id, notification, userId, false, false, isOverrideNotification, isOverrideNotification ? pkg : null, isOverrideNotification ? Binder.getCallingUid() : -1);
    }

    public void onClearAllIgnoreFlags() {
        synchronized (this.mNotificationManagerService.mNotificationList) {
            int N = this.mNotificationManagerService.mNotificationList.size();
            for (int i = N - 1; i >= 0; i--) {
                NotificationRecord r = (NotificationRecord) this.mNotificationManagerService.mNotificationList.get(i);
                if (!amnesty(r.getSbn().getPackageName(), r.getSbn().getId())) {
                    this.mNotificationManagerService.mNotificationList.remove(i);
                    this.mNotificationManagerService.cancelNotificationLocked(r, true, 2, true, (String) null, SystemClock.elapsedRealtime());
                }
            }
            this.mAttentionHelper.updateLightsLocked();
        }
    }

    private boolean amnesty(String pkg, int id) {
        if (QoSConstants.PKG_CALLER_UI.equals(pkg) && 10002 == id) {
            return true;
        }
        if ((QoSConfigConstants.TAG_PHONE.equals(pkg) && 2 == id) || "com.android.bbksoundrecorder".equals(pkg) || "com.android.bbkmusic".equals(pkg)) {
            return true;
        }
        return "com.vivo.daemonService".equals(pkg) && 10100 == id;
    }

    public void onClearIgnoreFlags(String pkg) {
        synchronized (this.mNotificationManagerService.mNotificationList) {
            int N = this.mNotificationManagerService.mNotificationList.size();
            for (int i = N - 1; i >= 0; i--) {
                NotificationRecord r = (NotificationRecord) this.mNotificationManagerService.mNotificationList.get(i);
                if (r.getSbn().getPackageName().equals(pkg)) {
                    this.mNotificationManagerService.mNotificationList.remove(i);
                    this.mNotificationManagerService.cancelNotificationLocked(r, true, 2, true, (String) null, SystemClock.elapsedRealtime());
                }
            }
            this.mAttentionHelper.updateLightsLocked();
        }
    }

    public void checkWhenPackageChanged(Intent intent, int changeUserId, boolean removingPackage) {
        this.mNotificationWhiteListManager.checkWhenAppInstalled(intent);
        if ("android.intent.action.PACKAGE_ADDED".equals(intent.getAction())) {
            this.mNotificationClassifyManager.listenAppInstall(intent);
        }
        if (removingPackage) {
            this.mNotificationWhiteListManager.checkWhenAppUninstalled(intent, changeUserId);
            this.mNotificationClassifyManager.checkWhenAppUnInstalled(intent, changeUserId);
        }
        mayHandleHiddenPackageInfo(intent, changeUserId);
    }

    public int checkWhenPackageChangedReason(Intent intent, int reason) {
        String action = intent.getAction();
        if (action != null && action.equals("android.intent.action.PACKAGE_RESTARTED") && !intent.getBooleanExtra("vivo.intent.extra.cancel_notification", true)) {
            return 100;
        }
        return reason;
    }

    public void saveWhiteManualList(String pkg, int uid) {
        this.mNotificationWhiteListManager.saveSwitchedManualItem(pkg, uid);
    }

    public boolean areMoreNotificationsEnabledForPackage(String pkg, int uid) {
        this.mNotificationManagerService.checkCallerIsSystemOrSameApp(pkg);
        return this.mPreferencesHelper.areMoreNotificationsEnabled(pkg, uid);
    }

    public void setMoreNotificationsEnabledForPackage(String pkg, int uid, boolean enabled) {
        this.mNotificationManagerService.checkCallerIsSystem();
        this.mNotificationWhiteListManager.saveAllowMoreManualItem(pkg, uid);
        this.mPreferencesHelper.setMoreNotificationEnabled(pkg, uid, enabled, false);
        if (!enabled) {
            this.mNotificationManagerService.cancelAllNotificationsInt(MY_UID, MY_PID, pkg, "miscellaneous", 0, 0, UserHandle.getUserId(uid), 7);
        }
        this.mNotificationManagerService.handleSavePolicyFile();
    }

    public boolean enqueueNotificationInternal(String pkg, String opPkg, int callingUid, int callingPid, String tag, int id, Notification notification, int incomingUserId, boolean isOverrideNotification, String pushServicePkg, int pushServiceUid) {
        if (this.mNotificationBlackListManager.isIntercept(pkg, notification, tag, id)) {
            if (NotificationManagerService.DBG) {
                VSlog.v(TAG, "notification intercepted: pkg=" + pkg + " id=" + id + " notification=" + notification);
            }
            return true;
        }
        if (this.mNotificationBadBehaviorManager.isNeed2Modify(pkg)) {
            if (NotificationManagerService.DBG) {
                VSlog.v(TAG, "notification is bad in badBehaviorList: pkg=" + pkg + " id=" + id + " notification=" + notification);
            }
            this.mNotificationBadBehaviorManager.modifyNotification(notification);
            Bundle extras = notification.extras;
            if (notification.internalType != 1 && !notification.isCustomNotification().booleanValue() && extras != null && TextUtils.isEmpty(extras.getCharSequence("android.title")) && TextUtils.isEmpty(extras.getCharSequence("android.text"))) {
                if (NotificationManagerService.DBG) {
                    VSlog.v(TAG, "notification is bad behavior and is blank notification.pkg=" + pkg + " id=" + id);
                }
                if (!notification.isForegroundService()) {
                    return true;
                }
                handleBadAppEmptyNoti(notification, pkg);
                return false;
            }
            return false;
        }
        return false;
    }

    private Notification handleBadAppEmptyNoti(Notification notification, String pkg) {
        Notification.Builder builder = Notification.Builder.recoverBuilder(this.mNotificationManagerService.getContext(), notification);
        try {
            ApplicationInfo ai = this.mPackageManager.getApplicationInfo(pkg, 0L, UserHandle.getCallingUserId());
            if (ai != null) {
                CharSequence appName = ai.loadLabel(this.mNotificationManagerService.getContext().getPackageManager());
                return builder.setContentTitle(this.mNotificationManagerService.getContext().getString(R.string.auto_data_switch_content, appName)).setContentText(this.mNotificationManagerService.getContext().getString(R.string.as_app_forced_to_restricted_bucket, appName)).build();
            }
            return notification;
        } catch (Exception e) {
            VSlog.d(TAG, "handle bad App error");
            return notification;
        }
    }

    public boolean areVivoCustomNotificationEnabled() {
        this.mNotificationManagerService.checkCallerIsSystem();
        return this.mNotificationClassifyManager.areVivoCustomNotificationEnabled();
    }

    public boolean areVivoCustomNotificationEnabledForPackage(String pkg, int uid) {
        this.mNotificationManagerService.checkCallerIsSystem();
        return this.mNotificationClassifyManager.areVivoCustomNotificationEnabledForPackage(pkg, uid);
    }

    public void setVivoCustomNotificationEnabled(boolean enabled) {
        this.mNotificationManagerService.checkCallerIsSystem();
        this.mNotificationClassifyManager.setVivoCustomNotificationEnabled(enabled);
    }

    public void setVivoCustomNotificationEnabledForPackage(String pkg, int uid, boolean enabled) {
        this.mNotificationManagerService.checkCallerIsSystem();
        this.mNotificationClassifyManager.setVivoCustomNotificationEnabledForPackage(pkg, uid, enabled);
    }

    public int getNotificationClassifiedResult(String key, long postTime) {
        return this.mNotificationClassifyManager.getNotificationClassifiedResult(key, postTime);
    }

    public void removeNotificationClassifiedResult(String key, long postTime) {
        this.mNotificationClassifyManager.removeNotificationClassifiedResult(key, postTime);
    }

    public boolean isBlocked(NotificationRecord r, String pkg, int callingUid, boolean isBlocked) {
        Notification no = r.getNotification();
        if (no == null || isPush(no)) {
            return false;
        }
        return (r.getSbn().getOverrideGroupKey() == null || !no.isGroupSummary()) && RmsInjectorImpl.getInstance().needKeepQuiet(pkg, UserHandle.getUserId(callingUid), callingUid, 1);
    }

    public boolean shouldIgnoredSnooze(NotificationRecord r) {
        if (r.getNotification().isGroupSummary() && r.getSbn().getGroupKey().contains("ranker_group")) {
            if (NotificationManagerService.DBG) {
                VSlog.d(TAG, "snooze skip " + r);
                return true;
            }
            return true;
        }
        return false;
    }

    public void toNotifyBindFailed(ManagedServices.ManagedServiceInfo info, String operation) {
        synchronized (this.mBindFailedLock) {
            if ("com.android.systemui".equals(info.component.getPackageName())) {
                VSlog.d(TAG, "notify failed operation " + operation + " isInEnqueue " + this.mIsBindFailedRunnableEnqueue);
                if (this.mBindFailedRunnable == null) {
                    this.mBindFailedRunnable = new BindFailedRunnable(0, operation);
                }
                if (!this.mIsBindFailedRunnableEnqueue) {
                    this.mBindFailedRunnable.index = 0;
                    this.mBindFailedRunnable.operation = operation;
                    this.mHandler.postDelayed(this.mBindFailedRunnable, 10000L);
                    this.mIsBindFailedRunnableEnqueue = true;
                }
            }
        }
    }

    public void resetBindFailed(ComponentName component) {
        synchronized (this.mBindFailedLock) {
            if ("com.android.systemui".equals(component.getPackageName()) && this.mBindFailedRunnable != null) {
                VSlog.d(TAG, "register listener pkg = " + component.getPackageName());
                this.mHandler.removeCallbacks(this.mBindFailedRunnable);
                this.mIsBindFailedRunnableEnqueue = false;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean notifyBindFailed() {
        boolean result = false;
        for (ManagedServices.ManagedServiceInfo info : this.mListeners.getServices()) {
            if ("com.android.systemui".equals(info.component.getPackageName())) {
                INotificationListener listener = info.service;
                try {
                    listener.onNotificationNotifyBindFailed();
                    result = true;
                } catch (RemoteException ex) {
                    VSlog.e(TAG, "notify bind failed:" + listener, ex);
                    result = false;
                }
            }
        }
        return result;
    }

    public boolean shouldMuteNotificationByClassify(NotificationRecord record) {
        boolean result = false;
        if (record == null) {
            return false;
        }
        StatusBarNotification sbn = record.getSbn();
        int classifyImportance = sbn.getClassifyImportance();
        if (1 == classifyImportance) {
            if (NotificationManagerService.DBG) {
                VSlog.v(TAG, "mute notification because of notification classify.");
            }
            result = true;
        }
        if (sbn.getNotification().internalType == 1 && record.getChannel() != null && "vivo_push_channel".equals(record.getChannel().getId()) && sbn.getNotification().internalPriority < 0) {
            if (NotificationManagerService.DBG) {
                VSlog.v(TAG, "mute notification because of low priority push.");
            }
            return true;
        }
        return result;
    }

    public void setInterruptionFilter(ZenModeHelper zenModeHelper, int zenMode, Uri conditionId, int origin, String reason, String caller, int callingUid) throws InterruptedException {
        if (!this.mVivoFirewall.isCtsPackage(caller)) {
            zenModeHelper.setManualZenMode(zenMode, conditionId, origin, "setInterruptionFilter", caller, callingUid);
        } else {
            zenModeHelper.setManualZenMode(zenMode, conditionId, origin, "setInterruptionFilterC", caller, callingUid);
            checkForCtsTest(caller);
        }
    }

    private void checkForCtsTest(String pkg) throws InterruptedException {
        if (isGMSApk(pkg)) {
            int mSleepMs = SystemProperties.getInt("debug.zenmode.sleep.ms", 400);
            if (NotificationManagerService.DBG) {
                VSlog.v(TAG, "setInterruptionFilter+++ pkg:" + pkg + " mSleepMs:" + mSleepMs);
            }
            try {
                Thread.sleep(mSleepMs);
            } catch (InterruptedException e) {
            }
            if (NotificationManagerService.DBG) {
                VSlog.v(TAG, "setInterruptionFilter--- pkg:" + pkg + " mSleepMs:" + mSleepMs);
            }
        }
    }

    private boolean isGMSApk(String packageName) {
        if ((packageName != null && ((packageName.contains("cts") || packageName.contains("gts") || packageName.contains("com.android.frameworks")) && packageName.contains(VivoPermissionUtils.OS_PKG))) || "android.app.stubs".equals(packageName)) {
            return true;
        }
        return false;
    }

    public boolean isCallerSystemApp(String pkg) {
        try {
            ApplicationInfo ai = this.mPackageManager.getApplicationInfo(pkg, 0L, UserHandle.getCallingUserId());
            if (ai == null) {
                throw new SecurityException("Unknown package " + pkg);
            }
            if ((ai.flags & 129) != 0) {
                return true;
            }
            return false;
        } catch (RemoteException e) {
            throw new SecurityException("Unknown package " + pkg);
        }
    }

    public boolean isVibrateSettingOnForFos(boolean originRingerModeState) {
        return this.mAttentionHelper.mAudioManager.getVibrateSetting(0) == 1;
    }

    public boolean shouldIgnoreCancel(String channelId, NotificationRecord r, int reason) {
        if (channelId != null && r.getNotification().isGroupSummary() && r.getGroupKey().contains("ranker_group")) {
            return true;
        }
        if (reason == 100 && r.getNotification().internalType == 1) {
            return true;
        }
        return false;
    }

    public boolean isUidSystemUI(int uid) {
        PackageManagerInternal pmi;
        if (this.mSystemUiUID < 0 && (pmi = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class)) != null) {
            String key = "android.uid.systemui:" + uid;
            if (key.equals(pmi.getNameForUid(uid))) {
                this.mSystemUiUID = UserHandle.getAppId(uid);
                return true;
            }
        }
        return UserHandle.getAppId(uid) == this.mSystemUiUID;
    }

    public boolean isSpeciallyAllowCancel(int reason, int callingUid) {
        if (reason == 2 && isUidSystemUI(callingUid)) {
            return true;
        }
        return false;
    }

    protected class BindFailedRunnable implements Runnable {
        int index;
        String operation;

        public BindFailedRunnable(int index, String operation) {
            this.index = 0;
            this.index = index;
            this.operation = operation;
        }

        @Override // java.lang.Runnable
        public void run() {
            synchronized (VivoNotificationManagerServiceImpl.this.mBindFailedLock) {
                VivoNotificationManagerServiceImpl.this.mIsBindFailedRunnableEnqueue = false;
                if (VivoNotificationManagerServiceImpl.this.mBindFailedRunnable == null) {
                    VivoNotificationManagerServiceImpl.this.mBindFailedRunnable = this;
                    VSlog.e(VivoNotificationManagerServiceImpl.TAG, "mBindFailedRunnable is null");
                }
                boolean isSuccess = VivoNotificationManagerServiceImpl.this.notifyBindFailed();
                if (isSuccess) {
                    VivoNotificationManagerServiceImpl.this.mHandler.removeCallbacks(VivoNotificationManagerServiceImpl.this.mBindFailedRunnable);
                    VivoNotificationManagerServiceImpl.this.mIsBindFailedRunnableEnqueue = false;
                    VSlog.d(VivoNotificationManagerServiceImpl.TAG, "notify failed event success, index=" + this.index);
                } else {
                    VivoNotificationManagerServiceImpl.this.mBindFailedRunnable.index = this.index + 1;
                    VSlog.d(VivoNotificationManagerServiceImpl.TAG, "notify failed event to be retried, index=" + VivoNotificationManagerServiceImpl.this.mBindFailedRunnable.index);
                    if (VivoNotificationManagerServiceImpl.this.mBindFailedRunnable.index < 10) {
                        VivoNotificationManagerServiceImpl.this.mHandler.postDelayed(VivoNotificationManagerServiceImpl.this.mBindFailedRunnable, 10000L);
                        VivoNotificationManagerServiceImpl.this.mIsBindFailedRunnableEnqueue = true;
                    }
                }
            }
        }
    }

    public void updateLightsLocked() {
        if (this.mAttentionHelper.mNotificationLight == null) {
            return;
        }
        int ledARGB = 0;
        int flag_red = 0;
        int flag_green = 0;
        int n = this.mAttentionHelper.mLights.size();
        getLightMenuSet();
        for (int i = 0; i < n; i++) {
            this.mLedNotification = (NotificationRecord) this.mNotificationManagerService.mNotificationsByKey.get(this.mAttentionHelper.mLights.get(i));
            if (this.mLedNotification != null) {
                if (this.mLedNotification.getNotification().ledARGB == -65536 && ((String) this.mAttentionHelper.mLights.get(i)).contains("bbksoundrecorder")) {
                    flag_red = 1;
                } else if ((this.mLedNotification.getNotification().defaults & 4) != 0 || (this.mLedNotification.getNotification().ledARGB & (-1)) != 0) {
                    flag_green = 1;
                }
                printfLedInfoLevel3("=== defaults=" + Integer.toHexString(this.mLedNotification.getNotification().defaults) + " ledARGB=" + Integer.toHexString(this.mLedNotification.getNotification().ledARGB) + " flag_red=" + flag_red + " flag_green=" + flag_green);
            }
        }
        if (flag_red == 1) {
            ledARGB = 0 | URMessenger.MSG_MAIN_MASK;
        }
        if (flag_green == 1) {
            ledARGB |= -16711936;
        }
        printfLedInfoLevel1("===VNOILNMS n=" + n + " VideoStates=" + this.mNotificationVideoStates + " NoticeStates=" + this.mNotificationNoticeStates + " flag_red=" + flag_red + " flag_green=" + flag_green + " mScreenOn=" + this.mAttentionHelper.mScreenOn + " mNotificationPulseEnabled=" + this.mAttentionHelper.mNotificationPulseEnabled);
        if (this.mLedNotification == null || this.mAttentionHelper.isInCall() || this.mAttentionHelper.mScreenOn || ledARGB == 0) {
            printfLedInfoLevel2("===turnOff");
            this.mAttentionHelper.mNotificationLight.turnOff();
            return;
        }
        int ledOnMS = this.mDefaultNotificationLedOn;
        int ledOffMS = this.mDefaultNotificationLedOff;
        if ((65280 & ledARGB) != 0 && this.mNotificationNoticeStates && this.mAttentionHelper.mNotificationPulseEnabled) {
            printfLedInfoLevel2("===setFlashing notification green");
            this.mAttentionHelper.mNotificationLight.setFlashing(-16711936, 1, ledOnMS, ledOffMS);
        } else if ((16711680 & ledARGB) != 0 && this.mNotificationVideoStates && this.mAttentionHelper.mNotificationPulseEnabled) {
            printfLedInfoLevel2("===setColor Sound recording red");
            this.mAttentionHelper.mNotificationLight.setColor(URMessenger.MSG_MAIN_MASK);
        }
    }

    public void clearLightsLocked() {
        int noticeCount = this.mAttentionHelper.mLights.size();
        printfLedInfoLevel3("noticeCount:" + noticeCount);
        String soundRecorderNotification = null;
        int i = 0;
        while (true) {
            if (i >= noticeCount) {
                break;
            }
            printfLedInfoLevel3("find a light: " + ((String) this.mAttentionHelper.mLights.get(i)));
            if (!((String) this.mAttentionHelper.mLights.get(i)).contains("bbksoundrecorder")) {
                i++;
            } else {
                printfLedInfoLevel3("find goal:" + ((String) this.mAttentionHelper.mLights.get(i)));
                soundRecorderNotification = (String) this.mAttentionHelper.mLights.get(i);
                break;
            }
        }
        this.mAttentionHelper.mLights.clear();
        if (soundRecorderNotification != null) {
            ActivityManager activityManager = (ActivityManager) this.mNotificationManagerService.getContext().getSystemService(VivoFirewall.TYPE_ACTIVITY);
            List<ActivityManager.RunningAppProcessInfo> runningProcesses = activityManager.getRunningAppProcesses();
            int processNumber = runningProcesses.size();
            boolean recorderIsOn = false;
            for (int j = 0; j < processNumber; j++) {
                String[] pkgList = runningProcesses.get(j).pkgList;
                int packageNumber = pkgList.length;
                int k = 0;
                while (true) {
                    if (k >= packageNumber) {
                        break;
                    }
                    String packageName = pkgList[k];
                    if (!packageName.contains("bbksoundrecorder")) {
                        k++;
                    } else {
                        recorderIsOn = true;
                        this.mAttentionHelper.mLights.add(soundRecorderNotification);
                        printfLedInfoLevel3("add SoundRecorder to notification list");
                        break;
                    }
                }
                if (recorderIsOn) {
                    break;
                }
            }
        }
        updateLightsLocked();
    }

    private void getLightMenuSet() {
        if ("No_indicator".equals(INDICATOR_CONFIG)) {
            this.mNotificationVideoStates = false;
            this.mNotificationNoticeStates = false;
            return;
        }
        if ("Have_indicator_green".equals(INDICATOR_CONFIG)) {
            int notification_light_on = Settings.System.getInt(this.mNotificationManagerService.getContext().getContentResolver(), "notification_light", 15);
            this.mNotificationVideoStates = false;
            if ((notification_light_on & 1) == 1) {
                this.mNotificationNoticeStates = true;
                return;
            } else {
                this.mNotificationNoticeStates = false;
                return;
            }
        }
        int notification_light_on2 = Settings.System.getInt(this.mNotificationManagerService.getContext().getContentResolver(), "notification_light", 14);
        if ((notification_light_on2 & 1) == 1) {
            this.mNotificationVideoStates = true;
        } else {
            this.mNotificationVideoStates = false;
        }
        if ((notification_light_on2 & 2) == 2) {
            this.mNotificationNoticeStates = true;
        } else {
            this.mNotificationNoticeStates = false;
        }
    }

    public void printfLedInfoLevel1(String msg) {
        if (DEBUG_VIVO_NMSLEDS == 1 || DEBUG_VIVO_NMSLEDS > 5) {
            VSlog.i("VNOILNMS", msg);
        }
    }

    public void printfLedInfoLevel2(String msg) {
        if (DEBUG_VIVO_NMSLEDS == 2 || DEBUG_VIVO_NMSLEDS > 5) {
            VSlog.i("VNOILNMS", msg);
        }
    }

    public void printfLedInfoLevel3(String msg) {
        if (DEBUG_VIVO_NMSLEDS == 3 || DEBUG_VIVO_NMSLEDS > 7) {
            VSlog.i("VNOILNMS", msg);
        }
    }

    public void cancelAllNotificationsForFrozen(String pkg, int userId) {
        this.mNotificationManagerService.checkCallerIsSystemOrSameApp(pkg);
        this.mNotificationManagerService.cancelAllNotificationsInt(Binder.getCallingUid(), Binder.getCallingPid(), pkg, (String) null, 0, 0, ActivityManager.handleIncomingUser(Binder.getCallingPid(), Binder.getCallingUid(), userId, true, false, "cancelAllNotifications", pkg), 100);
        if (NotificationManagerService.DBG) {
            VSlog.d(TAG, "cancelAllNotificationsForFrozen pkg = " + pkg);
        }
    }

    public void dumpImpl(PrintWriter pw) {
        this.mNotificationWhiteListManager.dump(pw);
        if (this.mSuperXNotificationManager != null) {
            this.mSuperXNotificationManager.dump(pw);
        }
    }

    private final class AbeProviderObserver extends ContentObserver {
        public AbeProviderObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (NotificationManagerService.DBG) {
                VSlog.d(VivoNotificationManagerServiceImpl.TAG, "AbeProviderObserver onChange...");
            }
            VivoNotificationManagerServiceImpl.this.updateAbeNotificationInfo();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAbeNotificationInfo() {
        if (NotificationManagerService.DBG) {
            VSlog.d(TAG, "updateAbeNotificationInfo...");
        }
        HashMap<String, Integer> tempMap = new HashMap<>();
        ContentResolver cr = this.mNotificationManagerService.getContext().getContentResolver();
        Cursor cursor = null;
        boolean catchException = false;
        try {
            try {
                cursor = cr.query(this.THIRD_APP, this.appProjection, null, null, null);
                if (cursor != null) {
                    cursor.moveToFirst();
                    if (cursor.getCount() > 0) {
                        while (!cursor.isAfterLast()) {
                            cursor.getInt(cursor.getColumnIndex("bgLifeCycleSwitchOn"));
                            cursor.getInt(cursor.getColumnIndex("bgNotificationSwitchOn"));
                            cursor.getInt(cursor.getColumnIndex("bgLifeCycleInterval"));
                            cursor.getString(cursor.getColumnIndex("sysCallerList"));
                            cursor.getInt(cursor.getColumnIndex("rxData"));
                            cursor.getInt(cursor.getColumnIndex("txData"));
                            int id = cursor.getInt(cursor.getColumnIndex(VivoDragDropReport.REPORT_ID_KEY));
                            String pkg = cursor.getString(cursor.getColumnIndex("pkg"));
                            int notifyState = cursor.getInt(cursor.getColumnIndex("notifyState"));
                            if (NotificationManagerService.DBG) {
                                VSlog.d(TAG, "cursor.id = " + id);
                                VSlog.d(TAG, "cursor.pkg = " + pkg);
                                VSlog.d(TAG, "cursor.notifyState = " + notifyState);
                            }
                            tempMap.put(pkg, Integer.valueOf(notifyState));
                            cursor.moveToNext();
                        }
                    }
                }
            } catch (Exception e) {
                catchException = true;
                e.printStackTrace();
                VSlog.e(TAG, "updateAbeNotificationInfo!!! e=" + e);
                if (cursor != null) {
                }
            }
            if (catchException || tempMap.size() <= 0) {
                return;
            }
            this.mAbeNotificationMap = (HashMap) tempMap.clone();
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    private void thirdLifeControlOnStart() {
        this.mInternalAbeThread = new HandlerThread("InternalAbe");
        this.mInternalAbeThread.start();
        this.mInternalAbeHandler = new Handler(this.mInternalAbeThread.getLooper());
        this.mAbeProviderObserver = new AbeProviderObserver(this.mInternalAbeHandler);
        ContentResolver cr = this.mNotificationManagerService.getContext().getContentResolver();
        cr.registerContentObserver(this.THIRD_APP, true, this.mAbeProviderObserver);
        Intent tmp = new Intent(ABE_DATA_COLLECT_ACTION);
        tmp.setPackage(this.mNotificationManagerService.getContext().getPackageName());
        this.mInternalAbePendingIntent = PendingIntent.getBroadcast(this.mNotificationManagerService.getContext(), 0, tmp, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
    }

    private boolean enqueueNotificationForThirdLifeControl(String pkg) throws NumberFormatException {
        Integer notNeedNotify;
        if (this.mAbeNotificationMap == null || this.mAbeNotificationMap.size() <= 0 || (notNeedNotify = this.mAbeNotificationMap.get(pkg)) == null || notNeedNotify.intValue() != 1) {
            return false;
        }
        VSlog.d(TAG, "return because of thirdlife control.");
        int count = 1;
        String countStr = this.mAbeNotificationCountsMap.get(pkg);
        if (countStr != null) {
            int count2 = Integer.parseInt(countStr);
            count = count2 + 1;
        }
        this.mAbeNotificationCountsMap.put(pkg, String.valueOf(count));
        if (!this.hasSetAlarm) {
            if (NotificationManagerService.DBG) {
                VSlog.d(TAG, "mAlarmManager.setRepeating.");
            }
            this.hasSetAlarm = true;
            long origId = Binder.clearCallingIdentity();
            this.mAlarmManager.set(0, System.currentTimeMillis() + 86400000, this.mInternalAbePendingIntent);
            Binder.restoreCallingIdentity(origId);
        }
        return true;
    }

    public void copyingRecordClassifyResult(NotificationRecord newOne, NotificationRecord oldOne) {
        NotificationChannel channel = newOne.getChannel();
        boolean isSystemClassifyEnabled = this.mNotificationClassifyManager.areVivoCustomNotificationEnabled();
        boolean isPkgClassifyEnabled = this.mNotificationClassifyManager.areVivoCustomNotificationEnabledForPackage(newOne.getSbn().getPackageName(), newOne.getUid());
        boolean isChannelClassifyEnabled = channel.isAcceptNotificationClassifyManage();
        if (isSystemClassifyEnabled && isPkgClassifyEnabled && isChannelClassifyEnabled) {
            newOne.getSbn().setClassifyImportance(oldOne.getSbn().getClassifyImportance());
        } else {
            newOne.getSbn().setClassifyImportance(Integer.MIN_VALUE);
        }
    }

    public boolean isActionRemoveOrHide(Intent intent, boolean removingPackage) {
        if ("android.intent.action.PACKAGE_REMOVED".equals(intent.getAction())) {
            if (intent.getBooleanExtra("android.intent.extra.REMOVED_FOR_ALL_USERS", false)) {
                return intent.getBooleanExtra("android.intent.extra.DATA_REMOVED", false) && !intent.hasExtra("android.intent.extra.REPLACING");
            }
            String packageName = null;
            Uri packageData = intent.getData();
            if (packageData != null) {
                packageName = packageData.getSchemeSpecificPart();
            }
            if (!TextUtils.isEmpty(packageName)) {
                int userHandle = intent.getIntExtra("android.intent.extra.user_handle", this.mNotificationManagerService.getContext().getUserId());
                try {
                    ApplicationInfo ai = this.mPackageManager.getApplicationInfo(packageName, 131328L, userHandle);
                    if (ai != null) {
                        return false;
                    }
                    return removingPackage;
                } catch (RemoteException e) {
                    return removingPackage;
                }
            }
        }
        return removingPackage;
    }

    public boolean vivoPlayVibration(NotificationRecord record, VibrationEffect vibration, boolean hasValidSound, Uri soundUri) {
        String pkg = record.getSbn().getPackageName();
        if ("com.android.mms.service".equals(pkg) || (IS_VOS && "com.android.mms".equals(pkg))) {
            String channelId = record.getChannel().getId();
            if (MMS_SLOT0_CHANNEL_ID.equals(channelId)) {
                return vibrateByState(record, vibration, hasValidSound, soundUri, this.mMessageVibrateSim1);
            }
            if (MMS_SLOT1_CHANNEL_ID.equals(channelId)) {
                return vibrateByState(record, vibration, hasValidSound, soundUri, this.mMessageVibrateSim2);
            }
        }
        if ("com.bbk.calendar".equals(pkg)) {
            return vibrateByState(record, vibration, hasValidSound, soundUri, this.mCalendarVibrate);
        }
        return vibrateByState(record, vibration, hasValidSound, soundUri, this.mNotificationVibrate);
    }

    private boolean vibrateByState(NotificationRecord record, VibrationEffect vibration, boolean hasValidSound, Uri soundUri, int vibrateState) throws InterruptedException, NoSuchMethodException, SecurityException {
        if (vibrateState != 0) {
            boolean isVibrateWithSoundSuccess = false;
            if (vibrateState == 2 && SUPPORTED_DYNAMIC_VIBRATION && !this.mAttentionHelper.mAudioManager.isAudioFocusExclusive()) {
                isVibrateWithSoundSuccess = isVibrateWithTheSound(soundUri, record);
            } else if (vibrateState != 1 || !SUPPORTED_DYNAMIC_VIBRATION) {
                isVibrateWithSoundSuccess = playVibrationFromInternalSetting(vibrateState);
            }
            if (!isVibrateWithSoundSuccess) {
                boolean buzz = this.mAttentionHelper.playVibration(record, vibration, hasValidSound);
                return buzz;
            }
            return true;
        }
        VSlog.d(TAG, "none vibration");
        return false;
    }

    private boolean playVibrationFromInternalSetting(int vibrateState) {
        boolean playSuccessful = false;
        long[] vibrationTime = VibrationUtils.getVibrationTime(vibrateState);
        int[] vibrationAmplitude = VibrationUtils.getVibrationAmplitude(vibrateState);
        if (vibrationTime != null && vibrationAmplitude != null && vibrationTime.length > 0 && vibrationAmplitude.length > 0) {
            VibrationEffect vibrationEffect = VibrationEffect.createWaveform(vibrationTime, vibrationAmplitude, -1);
            Vibrator vibrator = (Vibrator) this.mNotificationManagerService.getContext().getSystemService(Vibrator.class);
            if (vibrator != null) {
                AudioAttributes audioAttributes = new AudioAttributes.Builder().setContentType(4).setUsage(5).build();
                vibrator.vibrate(vibrationEffect, audioAttributes);
                playSuccessful = true;
                if (NotificationManagerService.DBG) {
                    VSlog.d(TAG, "playing vibration from internal setting with state =" + vibrateState);
                }
            }
        }
        if (!playSuccessful) {
            VSlog.d(TAG, "play vibration from internal setting error with time or amplitude or vibrator is empty, vibrateState = " + vibrateState);
        }
        return playSuccessful;
    }

    private boolean isVibrateWithTheSound(final Uri soundUri, final NotificationRecord record) throws InterruptedException, NoSuchMethodException, SecurityException {
        boolean isValidSound = (soundUri == null || Uri.EMPTY.equals(soundUri) || !isSystemSoundUri(soundUri)) ? false : true;
        boolean isCustomVibration = isRecordCustomVibration(record);
        boolean noVibrate = this.mNotificationVibrateIntensity == 0;
        if (isValidSound && !isCustomVibration && !noVibrate) {
            this.mAudioTitleForVibrate = "";
            if (this.mBlockHappened && !this.mSoundTitleHandler.getLooper().getQueue().isPolling()) {
                VSlog.d(TAG, "getting sound title already blocked");
                return false;
            }
            final CountDownLatch countDown = new CountDownLatch(1);
            Runnable findTitle = new Runnable() { // from class: com.android.server.notification.VivoNotificationManagerServiceImpl$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$isVibrateWithTheSound$1(soundUri, record, countDown);
                }
            };
            this.mSoundTitleHandler.post(findTitle);
            boolean inTime = false;
            try {
                inTime = countDown.await(1L, TimeUnit.SECONDS);
            } catch (Exception e) {
                VSlog.e(TAG, "error awaiting");
            }
            if (!inTime) {
                VSlog.d(TAG, "getting sound title overtime");
                this.mSoundTitleHandler.removeCallbacks(findTitle);
                this.mBlockHappened = true;
                return false;
            }
            String soundTitle = this.mAudioTitleForVibrate;
            this.mBlockHappened = false;
            if (soundTitle == null || (soundTitle != null && soundTitle.isEmpty())) {
                if (NotificationManagerService.DBG) {
                    VSlog.d(TAG, "sound title is null or empty");
                    return false;
                }
                return false;
            }
            long vibrateMillis = -1;
            Vibrator vibrator = (Vibrator) this.mNotificationManagerService.getContext().getSystemService(Vibrator.class);
            Class clazz = vibrator.getClass();
            try {
                Method method = clazz.getDeclaredMethod("ringVibrate", String.class, Boolean.TYPE);
                if (method != null) {
                    vibrateMillis = ((Long) method.invoke(vibrator, soundTitle, false)).longValue();
                }
            } catch (Exception e2) {
                VSlog.d(TAG, "vibrate with sound failed" + e2.fillInStackTrace());
                vibrateMillis = -1;
            }
            if (vibrateMillis >= 0) {
                VSlog.d(TAG, "vibrate with sound " + vibrateMillis + " ms");
                return true;
            }
            if (NotificationManagerService.DBG) {
                VSlog.d(TAG, "dynamic vibration fail");
                return false;
            }
            return false;
        }
        if (NotificationManagerService.DBG) {
            VSlog.d(TAG, "valid sound or custom vibration.");
            return false;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$isVibrateWithTheSound$1(Uri soundUri, NotificationRecord record, CountDownLatch countDown) {
        long startTime = System.currentTimeMillis();
        Uri actualSoundUri = soundUri;
        if (RingtoneManager.isDefault(soundUri)) {
            actualSoundUri = getActualSoundUri(soundUri, record);
        }
        String title = getSoundTitleFromRingtone(actualSoundUri);
        if (System.currentTimeMillis() - startTime < 1000) {
            this.mAudioTitleForVibrate = title;
            this.mBlockHappened = false;
            countDown.countDown();
        }
    }

    private Uri getActualSoundUri(Uri soundUri, NotificationRecord record) {
        Notification n = record.getNotification();
        ApplicationInfo applicationInfo = (ApplicationInfo) n.extras.getParcelable("android.appInfo");
        Context builderContext = this.mNotificationManagerService.getContext();
        if (applicationInfo != null) {
            try {
                builderContext = builderContext.createApplicationContext(applicationInfo, 4);
            } catch (PackageManager.NameNotFoundException e) {
                VSlog.e(TAG, "ApplicationInfo " + applicationInfo + " not found");
                builderContext = this.mNotificationManagerService.getContext();
            }
        }
        Uri actualSoundUri = RingtoneManager.getActualDefaultRingtoneUri(builderContext, RingtoneManager.getDefaultType(soundUri));
        return actualSoundUri;
    }

    private String getSoundTitleFromRingtone(Uri actualSoundUri) {
        String soundTitle = null;
        if (actualSoundUri != null) {
            String authority = actualSoundUri.getAuthority();
            if (!TextUtils.isEmpty(authority) && "settings".equals(authority)) {
                VSlog.e(TAG, "illegal uri with settings authority, uri is " + actualSoundUri);
                return null;
            }
        }
        if (actualSoundUri == null) {
            return null;
        }
        boolean hasCachedTitle = this.mCacheSoundTitle.containsKey(actualSoundUri) && !TextUtils.isEmpty(this.mCacheSoundTitle.get(actualSoundUri));
        Cursor cursor = null;
        if (hasCachedTitle) {
            return this.mCacheSoundTitle.get(actualSoundUri);
        }
        ContentResolver resolver = this.mNotificationManagerService.getContext().getContentResolver();
        try {
            try {
                cursor = resolver.query(actualSoundUri, new String[]{"_display_name"}, null, null, null, null);
                if (cursor != null && cursor.getCount() == 1) {
                    cursor.moveToFirst();
                    int index = cursor.getColumnIndex("_display_name");
                    soundTitle = cursor.getString(index);
                    if (!TextUtils.isEmpty(soundTitle)) {
                        this.mCacheSoundTitle.put(actualSoundUri, soundTitle);
                    }
                }
                if (cursor == null || cursor.isClosed()) {
                    return soundTitle;
                }
            } catch (IllegalArgumentException e) {
                VSlog.e(TAG, "failed to get sound title, source uri = " + actualSoundUri + " e: " + e.toString());
                if (cursor == null || cursor.isClosed()) {
                    return soundTitle;
                }
            }
            cursor.close();
            return soundTitle;
        } catch (Throwable th) {
            if (cursor != null && !cursor.isClosed()) {
                cursor.close();
            }
            throw th;
        }
    }

    private boolean isSystemSoundUri(Uri soundUri) {
        if (soundUri.getScheme() == null || !soundUri.getScheme().equals("content")) {
            return false;
        }
        switch (this.mSoundUriMatcher.match(soundUri)) {
        }
        return false;
    }

    private boolean isRecordCustomVibration(NotificationRecord record) {
        boolean isPreChannelsNotification = "miscellaneous".equals(record.getChannel().getId()) && record.mTargetSdkVersion < 26;
        if (isPreChannelsNotification) {
            boolean useDefaultVibrate = (record.getNotification().defaults & 2) != 0;
            if (useDefaultVibrate) {
                return false;
            }
            boolean isCustom = record.getNotification().vibrate != null;
            return isCustom;
        }
        boolean isCustom2 = record.getChannel().getVibrationPattern() != null;
        return isCustom2;
    }

    public void observeSetting() {
        this.mObserver.observe();
    }

    private class VivoSettingObserver extends ContentObserver {
        private final Uri ALL_BREATH_TOGGLE;
        private final Uri CALENDAR_VIBRATE_STATE_URI;
        private final Uri MESSAGE_SIM1_VIBRATE_STATE_URI;
        private final Uri MESSAGE_SIM2_VIBRATE_STATE_URI;
        private final Uri NOTIFICATION_VIBRATE_INTENSITY;
        private final Uri NOTIFICATION_VIBRATE_STATE_URI;
        private final Uri NOTI_BREATH_TOGGLE;
        private final Uri SAVE_POWER_DEFAULT_APP;
        private final Uri SAVE_POWER_LAUNCHER_APP;
        private final Uri SAVE_POWER_RECOMMEND_APP;
        private final Uri SAVE_POWER_SAVE_TYPE;
        private final Uri XSPACE_PROCESS_KEEP_LIST;

        public VivoSettingObserver(Handler handler) {
            super(handler);
            this.NOTIFICATION_VIBRATE_STATE_URI = Settings.System.getUriFor("vibration_mode_notification");
            this.MESSAGE_SIM1_VIBRATE_STATE_URI = Settings.System.getUriFor("vibration_mode_message_sim1");
            this.MESSAGE_SIM2_VIBRATE_STATE_URI = Settings.System.getUriFor("vibration_mode_message_sim2");
            this.CALENDAR_VIBRATE_STATE_URI = Settings.System.getUriFor("vibration_mode_calendar");
            this.NOTIFICATION_VIBRATE_INTENSITY = Settings.System.getUriFor("notification_vibration_intensity");
            this.XSPACE_PROCESS_KEEP_LIST = Settings.Secure.getUriFor(VivoXspaceBgStartController.SETTINGS_XSPACE_PKGS_KEY);
            this.SAVE_POWER_SAVE_TYPE = Settings.Secure.getUriFor(SystemState.POWER_SAVE_STATE_TYPE);
            this.SAVE_POWER_LAUNCHER_APP = Settings.Secure.getUriFor("sps_launcher_apps");
            this.SAVE_POWER_RECOMMEND_APP = Settings.Secure.getUriFor("sps_recommend_apps");
            this.SAVE_POWER_DEFAULT_APP = Settings.Secure.getUriFor("sps_default_white_apps");
            this.ALL_BREATH_TOGGLE = Settings.Secure.getUriFor("vivo_breathing_light_remind_toggle_state");
            this.NOTI_BREATH_TOGGLE = Settings.Secure.getUriFor("vivo_breathing_light_remind_notification_toggle_state");
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            super.onChange(selfChange, uri);
            ContentResolver resolver = VivoNotificationManagerServiceImpl.this.mNotificationManagerService.getContext().getContentResolver();
            if (uri == null || this.NOTIFICATION_VIBRATE_STATE_URI.equals(uri)) {
                VivoNotificationManagerServiceImpl.this.mNotificationVibrate = Settings.System.getIntForUser(resolver, "vibration_mode_notification", VivoNotificationManagerServiceImpl.this.mNotificationVibrate, -2);
            }
            if (uri == null || this.MESSAGE_SIM1_VIBRATE_STATE_URI.equals(uri)) {
                VivoNotificationManagerServiceImpl.this.mMessageVibrateSim1 = Settings.System.getIntForUser(resolver, "vibration_mode_message_sim1", VivoNotificationManagerServiceImpl.this.mMessageVibrateSim1, -2);
            }
            if (uri == null || this.MESSAGE_SIM2_VIBRATE_STATE_URI.equals(uri)) {
                VivoNotificationManagerServiceImpl.this.mMessageVibrateSim2 = Settings.System.getIntForUser(resolver, "vibration_mode_message_sim2", VivoNotificationManagerServiceImpl.this.mMessageVibrateSim2, -2);
            }
            if (uri == null || this.CALENDAR_VIBRATE_STATE_URI.equals(uri)) {
                VivoNotificationManagerServiceImpl.this.mCalendarVibrate = Settings.System.getIntForUser(resolver, "vibration_mode_calendar", VivoNotificationManagerServiceImpl.this.mCalendarVibrate, -2);
            }
            if (uri == null || this.NOTIFICATION_VIBRATE_INTENSITY.equals(uri)) {
                VivoNotificationManagerServiceImpl.this.mNotificationVibrateIntensity = Settings.System.getIntForUser(resolver, "notification_vibration_intensity", 2, -2);
            }
            if (uri == null || this.XSPACE_PROCESS_KEEP_LIST.equals(uri) || this.SAVE_POWER_SAVE_TYPE.equals(uri) || this.SAVE_POWER_LAUNCHER_APP.equals(uri) || this.SAVE_POWER_RECOMMEND_APP.equals(uri) || this.SAVE_POWER_DEFAULT_APP.equals(uri)) {
                VivoNotificationManagerServiceImpl.this.mZenModeHelper.updateSecretSystemList(uri);
                VivoNotificationManagerServiceImpl.this.mRankingHandler.requestSort();
            }
            if (this.ALL_BREATH_TOGGLE.equals(uri) || this.NOTI_BREATH_TOGGLE.equals(uri)) {
                VivoNotificationManagerServiceImpl.this.initAllowBreath();
            }
        }

        public void observe() {
            ContentResolver resolver = VivoNotificationManagerServiceImpl.this.mNotificationManagerService.getContext().getContentResolver();
            resolver.registerContentObserver(this.NOTIFICATION_VIBRATE_STATE_URI, false, VivoNotificationManagerServiceImpl.this.mObserver, -1);
            resolver.registerContentObserver(this.MESSAGE_SIM1_VIBRATE_STATE_URI, false, VivoNotificationManagerServiceImpl.this.mObserver, -1);
            resolver.registerContentObserver(this.MESSAGE_SIM2_VIBRATE_STATE_URI, false, VivoNotificationManagerServiceImpl.this.mObserver, -1);
            resolver.registerContentObserver(this.CALENDAR_VIBRATE_STATE_URI, false, VivoNotificationManagerServiceImpl.this.mObserver, -1);
            resolver.registerContentObserver(this.NOTIFICATION_VIBRATE_INTENSITY, false, VivoNotificationManagerServiceImpl.this.mObserver, -1);
            resolver.registerContentObserver(this.XSPACE_PROCESS_KEEP_LIST, false, this, -1);
            resolver.registerContentObserver(this.SAVE_POWER_SAVE_TYPE, false, this, -1);
            resolver.registerContentObserver(this.SAVE_POWER_LAUNCHER_APP, false, this, -1);
            resolver.registerContentObserver(this.SAVE_POWER_RECOMMEND_APP, false, this, -1);
            resolver.registerContentObserver(this.SAVE_POWER_DEFAULT_APP, false, this, -1);
            resolver.registerContentObserver(this.ALL_BREATH_TOGGLE, false, this, -1);
            resolver.registerContentObserver(this.NOTI_BREATH_TOGGLE, false, this, -1);
        }
    }

    private boolean isTwoSbnCustom(StatusBarNotification oldSbn, StatusBarNotification newSbn) {
        return oldSbn != null && oldSbn.getNotification().isCustomNotification().booleanValue() && oldSbn.getOverrideGroupKey() == null && newSbn.getNotification().isCustomNotification().booleanValue();
    }

    private void readSystemVibrationMode() {
        ContentResolver resolver = this.mNotificationManagerService.getContext().getContentResolver();
        this.mNotificationVibrate = Settings.System.getIntForUser(resolver, "vibration_mode_notification", this.mNotificationVibrate, -2);
        this.mMessageVibrateSim1 = Settings.System.getIntForUser(resolver, "vibration_mode_message_sim1", this.mMessageVibrateSim1, -2);
        this.mMessageVibrateSim2 = Settings.System.getIntForUser(resolver, "vibration_mode_message_sim2", this.mMessageVibrateSim2, -2);
        this.mCalendarVibrate = Settings.System.getIntForUser(resolver, "vibration_mode_calendar", this.mCalendarVibrate, -2);
        this.mNotificationVibrateIntensity = Settings.System.getIntForUser(resolver, "notification_vibration_intensity", 2, -2);
    }

    public boolean shouldCancelForeground(NotificationRecord r, int callingUid) {
        return r.getSbn().getOverrideGroupKey() != null && r.getNotification().isCustomNotification().booleanValue() && isUidSystemUI(callingUid);
    }

    public boolean isNeedCancelGroupSummary(int reason, NotificationRecord r) {
        if (reason != 100 || !r.getNotification().isGroupSummary() || !r.getGroupKey().contains("ranker_group")) {
            return true;
        }
        List<NotificationRecord> autoGroupList = this.mNotificationManagerService.findGroupNotificationsLocked(r.getSbn().getPackageName(), r.getSbn().getGroupKey(), r.getSbn().getUserId());
        for (NotificationRecord temp : autoGroupList) {
            if (temp.getNotification().internalType == 1) {
                return false;
            }
        }
        return true;
    }

    public void maybeUpdateGroupTime(NotificationRecord child) {
        NotificationRecord summary;
        if (child.getNotification().isGroupSummary()) {
            return;
        }
        if (child.getSbn().isAppGroup()) {
            List<NotificationRecord> groupNotifications = this.mNotificationManagerService.findGroupNotificationsLocked(child.getSbn().getPackageName(), child.getGroupKey(), child.getUserId());
            for (NotificationRecord groupedNo : groupNotifications) {
                if (groupedNo.getNotification().isGroupSummary() && TextUtils.equals(groupedNo.getNotification().getGroup(), child.getNotification().getGroup())) {
                    updateGroupSummaryWhenChildComing(groupedNo, child);
                    return;
                }
            }
            return;
        }
        if (this.mNotificationManagerService.mAutobundledSummaries.get(Integer.valueOf(child.getSbn().getUserId())) != null && ((ArrayMap) this.mNotificationManagerService.mAutobundledSummaries.get(Integer.valueOf(child.getSbn().getUserId()))).containsKey(child.getSbn().getPackageName())) {
            ArrayMap<String, String> summaries = (ArrayMap) this.mNotificationManagerService.mAutobundledSummaries.get(Integer.valueOf(child.getSbn().getUserId()));
            String key = summaries.get(child.getSbn().getPackageName());
            if (key != null && (summary = findNotificationByKey(key)) != null) {
                updateGroupSummaryWhenChildComing(summary, child);
            }
        }
    }

    private NotificationRecord findNotificationByKey(String key) {
        int N = this.mNotificationManagerService.mNotificationList.size();
        for (int i = 0; i < N; i++) {
            if (key.equals(((NotificationRecord) this.mNotificationManagerService.mNotificationList.get(i)).getKey())) {
                return (NotificationRecord) this.mNotificationManagerService.mNotificationList.get(i);
            }
        }
        int M = this.mNotificationManagerService.mEnqueuedNotifications.size();
        for (int i2 = 0; i2 < M; i2++) {
            if (key.equals(((NotificationRecord) this.mNotificationManagerService.mEnqueuedNotifications.get(i2)).getKey())) {
                return (NotificationRecord) this.mNotificationManagerService.mEnqueuedNotifications.get(i2);
            }
        }
        return null;
    }

    private void updateGroupSummaryWhenChildComing(final NotificationRecord groupSummary, NotificationRecord child) {
        final long newTime = child.getRankingTimeMs();
        if (newTime != groupSummary.getRankingTimeMs()) {
            groupSummary.resetRakingTimeMs(newTime);
            groupSummary.getSbn().getNotification().when = newTime;
            if (NotificationManagerService.DBG) {
                VSlog.d(TAG, "updating summary time pkg=" + groupSummary.getSbn().getPackageName() + " time = " + (System.currentTimeMillis() - newTime));
            }
            for (final ManagedServices.ManagedServiceInfo info : this.mListeners.getServices()) {
                if (info.component.getPackageName().equals("com.android.systemui")) {
                    this.mHandler.post(new Runnable() { // from class: com.android.server.notification.VivoNotificationManagerServiceImpl$$ExternalSyntheticLambda1
                        @Override // java.lang.Runnable
                        public final void run() {
                            VivoNotificationManagerServiceImpl.lambda$updateGroupSummaryWhenChildComing$2(info, groupSummary, newTime);
                        }
                    });
                }
            }
        }
    }

    static /* synthetic */ void lambda$updateGroupSummaryWhenChildComing$2(ManagedServices.ManagedServiceInfo info, NotificationRecord groupSummary, long newTime) {
        INotificationListener listener = info.service;
        try {
            listener.onNotificationGroupSummaryTimeUpdate(groupSummary.getKey(), newTime);
        } catch (RemoteException ex) {
            VSlog.e(TAG, "unable to notify listener (updateGroupSummaryWhenChildComing): " + listener, ex);
        }
    }

    public void setProperTimeForSummary(StatusBarNotification summary, List<NotificationRecord> notificationRecords) {
        long properTime = 0;
        for (NotificationRecord r : notificationRecords) {
            if (summary.getPackageName().equals(r.getSbn().getPackageName()) && r.getRankingTimeMs() > properTime) {
                properTime = r.getRankingTimeMs();
            }
        }
        summary.getNotification().when = properTime;
    }

    public boolean isPushServiceCalling(int uid, String pkg) {
        int callingPid = Binder.getCallingPid();
        int uid2 = UserHandle.getAppId(uid);
        if (uid2 == 1000 && callingPid == NotificationManagerService.MY_PID) {
            return false;
        }
        if (uid2 == 1000 && UserHandle.getAppId(findPkgUid(pkg)) == 1000) {
            return false;
        }
        boolean isSelf = false;
        String[] strArr = GRANTED_APPS;
        int length = strArr.length;
        int i = 0;
        while (true) {
            if (i >= length) {
                break;
            }
            String app = strArr[i];
            if (!app.equals(pkg)) {
                i++;
            } else {
                isSelf = true;
                break;
            }
        }
        return !isSelf && isSpecialGrantedApp(uid2);
    }

    public int findPkgUid(String pkg) {
        long id = Binder.clearCallingIdentity();
        int uid = Integer.MIN_VALUE;
        try {
            PackageManagerInternal packageManagerInternal = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
            uid = packageManagerInternal.getPackageUid(pkg, 4202496L, this.mCurrentUserId);
        } catch (Exception e) {
            VSlog.e(TAG, "find uidAsUser error :" + e.fillInStackTrace());
        }
        Binder.restoreCallingIdentity(id);
        return uid;
    }

    public void notifyBadgeStateChange(String pkg, boolean enabled, int uid, boolean fromBadgeMenu) {
        if (IS_VOS) {
            int i = 1;
            if (!fromBadgeMenu) {
                enabled = enabled && this.mPreferencesHelper.canShowBadge(pkg, uid);
            }
            try {
                Intent launcherIntent = this.mNotificationManagerService.getContext().getPackageManager().getLaunchIntentForPackage(pkg);
                String mainClass = launcherIntent != null ? launcherIntent.getComponent().getClassName() : null;
                if (NotificationManagerService.DBG) {
                    VSlog.d(TAG, "notify badge state change");
                }
                Context context = this.mNotificationManagerService.getContext();
                Intent intent = new Intent("android.app.action.APP_BADGE_STATE_CHANGE");
                if (!enabled) {
                    i = 0;
                }
                context.sendBroadcastAsUser(intent.putExtra("APP_BADGE_ENABLE_STATE", i).putExtra("APP_BADGE_ENABLE_PKG", pkg).putExtra("APP_BADGE_ENABLE_CLASS", mainClass).putExtra("APP_BADGE_ENABLE_UID", UserHandle.of(UserHandle.getUserId(uid))).setPackage("com.android.launcher3"), UserHandle.of(UserHandle.getUserId(uid)), null);
            } catch (Exception e) {
                VSlog.e(TAG, "notify badge state change error");
            }
        }
    }

    public void recordDismissalState(int dismissalSurface, int dismissalSentiment, NotificationRecord r, int reason) {
        if (reason == 2) {
            r.recordDismissalSurface(dismissalSurface);
            r.recordDismissalSentiment(dismissalSentiment);
        }
    }

    public void requestNotificationPermission(String pkg) {
        int uid = Binder.getCallingUid();
        int userid = UserHandle.getUserId(uid);
        long identity = Binder.clearCallingIdentity();
        PackageManager pm = this.mNotificationManagerService.getContext().getPackageManager();
        try {
            try {
                String appName = pm.getApplicationLabel(pm.getApplicationInfoAsUser(pkg, 0, userid)).toString();
                Intent requestPermissionIntent = new Intent("com.android.notification.permission.action.FRONT");
                requestPermissionIntent.putExtra("pkg", pkg).putExtra("label", appName).putExtra("uid", uid).setFlags(268435456);
                this.mNotificationManagerService.getContext().startActivity(requestPermissionIntent);
            } catch (PackageManager.NameNotFoundException e) {
                VSlog.e(TAG, "can not find this application info", e);
            }
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public AudioAttributes fixAttributesInZenMode(int currentZenMode, NotificationRecord record) {
        if (currentZenMode != 0 && !record.isIntercepted()) {
            if (NotificationManagerService.DBG) {
                VSlog.d(TAG, "fixing bypass dnd flag for attributes");
            }
            AudioAttributes.Builder builder = new AudioAttributes.Builder(record.getAudioAttributes());
            builder.setFlags(64);
            return builder.build();
        }
        return record.getAudioAttributes();
    }

    public void setZenMode(ZenModeHelper zenModeHelper, int zenMode, Uri conditionId, int origin, String reason, String caller, int callingUid) {
        if (this.mIsCtsVInstalled) {
            zenModeHelper.setManualZenMode(zenMode, conditionId, origin, "setInterruptionFilterC", caller, callingUid);
        } else {
            zenModeHelper.setManualZenMode(zenMode, conditionId, origin, reason, caller, callingUid);
        }
    }

    public void updateCtsVInstallState(ZenModeHelper zenModeHelper, Intent intent, boolean removingPackage) {
        String action = intent.getAction();
        Uri uri = intent.getData();
        if (uri != null) {
            String pkgName = uri.getSchemeSpecificPart();
            if (!TextUtils.isEmpty(pkgName) && "com.android.cts.verifier".equals(pkgName)) {
                if (removingPackage) {
                    this.mIsCtsVInstalled = false;
                } else if ("android.intent.action.PACKAGE_ADDED".equals(action)) {
                    this.mIsCtsVInstalled = true;
                }
            }
        }
        zenModeHelper.getVivoInjectInstance().updateCtsVInstallState(this.mIsCtsVInstalled);
    }

    public boolean doNotDeleteVPushChannel(String channelId, String pkg) {
        int callingUid = Binder.getCallingUid();
        boolean fromPush = isPushServiceCalling(callingUid, pkg);
        if (fromPush) {
            return false;
        }
        NotificationChannel channel = this.mPreferencesHelper.getNotificationChannel(pkg, callingUid, channelId, true);
        return "vivo_push_channel".equals(channelId) || (channel != null && channel.isCreatedByPushService());
    }

    public void onUserSwitched(int userId) {
        this.mNotificationWhiteListManager.onUserSwitched(userId);
        this.mNotificationClassifyManager.onUserSwitch(userId);
        this.mCurrentUserId = userId;
        readSystemVibrationMode();
    }

    public void onUserChanged(int userId, boolean added) {
        this.mNotificationWhiteListManager.onUserChanged(userId, added);
        this.mNotificationClassifyManager.onUserChange(userId, added);
        if (userId == 666) {
            synchronized (this.mNotificationManagerService.mNotificationLock) {
                if (!added) {
                    this.mSecretSystemAppList.clear();
                }
            }
        }
    }

    public int resolveTargetUidForVivoAre(PendingIntent pi, int userId, int defaultUid, String notificationPkg, boolean isOverrideNotification) {
        if (isOverrideNotification && "com.vivo.are".equals(notificationPkg) && pi != null) {
            try {
                String targetPkg = pi.getIntent().getPackage();
                if (!TextUtils.isEmpty(targetPkg)) {
                    return this.mPackageManager.getPackageUid(targetPkg, 0L, userId);
                }
            } catch (Exception e) {
                VSlog.d(TAG, "can not find pkg");
            }
        }
        return defaultUid;
    }

    public boolean canNotificationBeep(NotificationRecord r) {
        return (this.mAttentionHelper.mAudioManager.isAudioFocusExclusive() || this.mAttentionHelper.mAudioManager.getStreamVolume(AudioAttributes.toLegacyStreamType(r.getAudioAttributes())) == 0) ? false : true;
    }

    private void initWakeLock() {
        PowerManager powerManager = (PowerManager) this.mNotificationManagerService.getContext().getSystemService("power");
        if (powerManager != null) {
            this.mNotificationWakeLock = powerManager.newWakeLock(1, "notification_wake_lock");
        }
    }

    public void acquireWake(boolean assistantEnabled) {
        if (this.mNotificationWakeLock != null) {
            this.mNotificationWakeLock.acquire(assistantEnabled ? 300L : 200L);
        } else {
            initWakeLock();
        }
    }

    public boolean checkNotificationHasCanceled(NotificationRecord r) {
        return ((r.getSbn().getNotification().flags & 1024) == 0 || r.getStats().getDismissalSurface() == -1 || r.getStats().getDismissalSentiment() == -1000) ? false : true;
    }

    public void fixAutobundledSummariesState(NotificationRecord r) {
        if ((r.getNotification().flags & 1024) != 0) {
            ArrayMap<String, String> summaries = (ArrayMap) this.mNotificationManagerService.mAutobundledSummaries.get(Integer.valueOf(r.getSbn().getUserId()));
            String pkg = r.getSbn().getPackageName();
            if (summaries != null && !summaries.containsKey(pkg)) {
                summaries.put(pkg, r.getKey());
            }
        }
    }

    public boolean createNotificationChannelsImpl(String pkg, int uid, int callingUid, NotificationChannel channel) {
        int uid2;
        int uid3;
        boolean fromPush = isPushServiceCalling(callingUid, pkg);
        if (!fromPush) {
            uid2 = uid;
        } else {
            uid2 = uid;
            if (uid2 == callingUid) {
                uid3 = findPkgUid(pkg);
            }
            return this.mPreferencesHelper.createNotificationChannel(pkg, uid3, channel, !fromPush, this.mNotificationManagerService.mConditionProviders.isPackageOrComponentAllowed(pkg, UserHandle.getUserId(uid3)), Binder.getCallingUid(), this.mNotificationManagerService.isCallerSystemOrSystemUi(), false, fromPush);
        }
        uid3 = uid2;
        return this.mPreferencesHelper.createNotificationChannel(pkg, uid3, channel, !fromPush, this.mNotificationManagerService.mConditionProviders.isPackageOrComponentAllowed(pkg, UserHandle.getUserId(uid3)), Binder.getCallingUid(), this.mNotificationManagerService.isCallerSystemOrSystemUi(), false, fromPush);
    }

    public void mayUpdateTimeOutAlarmLocked(String key, boolean removed, int reason) {
        PendingIntent pi;
        if (!TextUtils.isEmpty(key)) {
            if (removed && this.mRequestedTimeoutNotificationKeys.contains(key)) {
                if (reason != 19 && (pi = PendingIntent.getBroadcast(this.mNotificationManagerService.getContext(), 1, new Intent(NotificationManagerService.ACTION_NOTIFICATION_TIMEOUT).setPackage(VivoPermissionUtils.OS_PKG).setData(new Uri.Builder().scheme("timeout").appendPath(key).build()).addFlags(268435456).putExtra("key", key), 201326592)) != null) {
                    this.mAlarmManager.cancel(pi);
                }
                this.mRequestedTimeoutNotificationKeys.remove(key);
                return;
            }
            this.mRequestedTimeoutNotificationKeys.add(key);
        }
    }

    public String addAutomaticZenRuleGranted(ZenModeHelper helper, AutomaticZenRule zenRule) {
        Preconditions.checkNotNull(zenRule, "automaticZenRule is null");
        Preconditions.checkNotNull(zenRule.getName(), "Name is null");
        if (zenRule.getOwner() == null && zenRule.getConfigurationActivity() == null) {
            throw new NullPointerException("Rule must have a conditionproviderservice and/or configuration activity");
        }
        Preconditions.checkNotNull(zenRule.getConditionId(), "ConditionId is null");
        if (zenRule.getZenPolicy() != null && zenRule.getInterruptionFilter() != 2) {
            throw new IllegalArgumentException("ZenPolicy is only applicable to INTERRUPTION_FILTER_PRIORITY filters");
        }
        if (!enforceHasZenModePermission(Binder.getCallingUid())) {
            return null;
        }
        long identity = Binder.clearCallingIdentity();
        try {
            String id = helper.addAutomaticZenRule(zenRule.getPackageName(), zenRule, 3, "addAutomaticZenRule", Binder.getCallingUid());
            return id;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public boolean updateAutomaticZenRuleGranted(ZenModeHelper helper, String id, AutomaticZenRule zenRule) {
        Preconditions.checkNotNull(zenRule, "automaticZenRule is null");
        Preconditions.checkNotNull(zenRule.getName(), "Name is null");
        if (zenRule.getOwner() == null && zenRule.getConfigurationActivity() == null) {
            throw new NullPointerException("Rule must have a conditionproviderservice and/or configuration activity");
        }
        Preconditions.checkNotNull(zenRule.getConditionId(), "ConditionId is null");
        if (!enforceHasZenModePermission(Binder.getCallingUid())) {
            return false;
        }
        long identity = Binder.clearCallingIdentity();
        try {
            boolean result = helper.updateAutomaticZenRule(id, zenRule, 5, "updateAutomaticZenRule", Binder.getCallingUid());
            return result;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public boolean removeAutomaticZenRuleGranted(ZenModeHelper helper, String id) {
        Preconditions.checkNotNull(id, "Id is null");
        if (!enforceHasZenModePermission(Binder.getCallingUid())) {
            return false;
        }
        long identity = Binder.clearCallingIdentity();
        try {
            boolean result = helper.removeAutomaticZenRule(id, 3, "removeAutomaticZenRule", Binder.getCallingUid());
            return result;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public AutomaticZenRule getAutomaticZenRuleGranted(ZenModeHelper helper, String id) {
        Preconditions.checkNotNull(id, "Id is null");
        if (!enforceHasZenModePermission(Binder.getCallingUid())) {
            return null;
        }
        long identity = Binder.clearCallingIdentity();
        try {
            AutomaticZenRule result = helper.getAutomaticZenRule(id);
            return result;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public List<AutomaticZenRule> getZenRulesGranted(ZenModeHelper mZenModeHelper) {
        if (!enforceHasZenModePermission(Binder.getCallingUid())) {
            return null;
        }
        long identity = Binder.clearCallingIdentity();
        try {
            List<AutomaticZenRule> result = mZenModeHelper.getZenModeAutomaticZenRules();
            return result;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public List<AutomaticZenRule> getFocusRulesGranted(ZenModeHelper zenModeHelper) {
        if (!enforceHasZenModePermission(Binder.getCallingUid())) {
            return null;
        }
        long identity = Binder.clearCallingIdentity();
        try {
            List<AutomaticZenRule> result = zenModeHelper.getAllAutomaticZenRules();
            return result;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public boolean enforceHasZenModePermission(int callingUid) {
        int res = this.mNotificationManagerService.getContext().checkPermission("com.vivo.notification.MANAGE_ZEN_POLICY", Binder.getCallingPid(), callingUid);
        return callingUid != Process.myUid() && res == 0;
    }

    public boolean checkStateForVibrate(boolean incomingInsistent) {
        if (!incomingInsistent) {
            return true ^ this.mHasInsistentVibration;
        }
        if (!this.mHasInsistentVibration) {
            this.mHasInsistentVibration = true;
        }
        return true;
    }

    public void resetVibrationState() {
        this.mHasInsistentVibration = false;
    }

    public boolean hasOngoingNotification(String pkgName, int uid) {
        Notification n;
        if (TextUtils.isEmpty(pkgName)) {
            return false;
        }
        synchronized (this.mNotificationManagerService.mNotificationLock) {
            int N = this.mNotificationManagerService.mNotificationList.size();
            for (int i = 0; i < N; i++) {
                NotificationRecord nr = (NotificationRecord) this.mNotificationManagerService.mNotificationList.get(i);
                StatusBarNotification sbn = nr.getSbn();
                if (sbn.getUid() == uid && pkgName.equals(sbn.getPackageName()) && (n = sbn.getNotification()) != null && (n.flags & 2) != 0) {
                    return true;
                }
            }
            return false;
        }
    }

    public void updateNotification(String pkgName, int uid) {
        FrozenInjectorImpl.getInstance().updateNotification(pkgName, uid);
    }

    public boolean isSystemApp(String pkg, int callingUid) {
        try {
            ApplicationInfo applicationInfo = this.mPackageManager.getApplicationInfo(pkg, 0L, UserHandle.getUserId(callingUid));
            if (applicationInfo == null) {
                VSlog.d(TAG, "Unknown package " + pkg);
                return true;
            }
            boolean z = true;
            if ((applicationInfo.flags & 1) == 0 && (applicationInfo.flags & 128) == 0 && !UserHandle.isCore(applicationInfo.uid)) {
                z = false;
            }
            boolean result = z;
            return result;
        } catch (RemoteException e) {
            return true;
        }
    }

    public boolean isProcessDead(NotificationRecord r) {
        if (r.getNotification().internalType == 1 || !UserHandle.isApp(r.getUid()) || !TextUtils.equals(r.getSbn().getOpPkg(), r.getSbn().getPackageName()) || (r.getNotification().flags & 1024) != 0) {
            return false;
        }
        if (this.mActivityManager == null) {
            this.mActivityManager = (ActivityManager) this.mNotificationManagerService.getContext().getSystemService(VivoFirewall.TYPE_ACTIVITY);
        }
        if (this.mActivityManager == null) {
            return false;
        }
        boolean isProcessDied = this.mActivityManager.getUidImportance(r.getUid()) == 1000;
        if (isProcessDied) {
            VSlog.w(TAG, "do not post notification when it's process is dead, key = " + r.getKey());
        }
        return isProcessDied;
    }

    public boolean requestSecondlyInquiry(String pkg, int uid, long messageId) {
        if (!isCallerSystemOrGrantedApp()) {
            return false;
        }
        if (this.mPreferencesHelper.reachedMaxTimes(pkg, uid)) {
            if (NotificationManagerService.DBG) {
                VSlog.d(TAG, "reachedMaxTimes pkg = " + pkg + " uid = " + uid);
            }
            return false;
        }
        for (ManagedServices.ManagedServiceInfo info : this.mListeners.getServices()) {
            if (info.component.getPackageName().equals("com.android.systemui")) {
                INotificationListener listener = info.service;
                try {
                    listener.onRequestSecondlyInquiry(pkg, uid, messageId);
                } catch (RemoteException ex) {
                    VSlog.e(TAG, "unable to notify listener (requestSecondlyInquiry): " + listener, ex);
                }
            }
        }
        return this.mPreferencesHelper.markApplicationRequestSecondlyInquiry(pkg, uid, 1);
    }

    public void setSecondlyInquirySettled(String pkg, int uid) {
        if (!isCallerSystemOrGrantedApp()) {
            return;
        }
        this.mPreferencesHelper.markApplicationRequestSecondlyInquiry(pkg, uid, 15);
    }

    public boolean grantNotificationPermissionIfNeed(String pkg, int uid) {
        long callingIdentity = Binder.clearCallingIdentity();
        try {
            boolean granted = this.mNotificationWhiteListManager.grantNotificationPermissionIfNeed(pkg, uid);
            return granted;
        } finally {
            Binder.restoreCallingIdentity(callingIdentity);
        }
    }

    public boolean setNotificationsEnabledForPackageLegacy(String pkg, int uid, boolean enabled) {
        boolean changed = false;
        if (UserHandle.isCore(uid)) {
            if (NotificationManagerService.DBG) {
                VSlog.d(TAG, "setNotificationsEnabledForPackageLegacy pkg = " + pkg + " uid = " + uid + " enabled = " + enabled);
            }
            synchronized (this.mPreferencesHelper.mLock) {
                PreferencesHelper.PackagePreferences p = this.mPreferencesHelper.getOrCreatePackagePreferencesLocked(pkg, uid);
                boolean currentEnabled = p.importance != 0;
                if (enabled != currentEnabled) {
                    p.importance = enabled ? -1000 : 0;
                    changed = true;
                }
            }
            saveWhiteManualList(pkg, uid);
        }
        return changed;
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r2v1 */
    /* JADX WARN: Type inference failed for: r2v2 */
    /* JADX WARN: Type inference failed for: r2v3 */
    public boolean areNotificationsEnabledForPackageInt(PermissionHelper helper, String pkg, int uid) {
        PreferencesHelper.PackagePreferences p;
        if (UserHandle.isCore(uid)) {
            synchronized (this.mPreferencesHelper.mLock) {
                PreferencesHelper.PackagePreferences p2 = this.mPreferencesHelper.getOrCreatePackagePreferencesLocked(pkg, uid);
                p = p2.importance != 0 ? 1 : 0;
            }
            if (p != null) {
                return helper.hasPermission(uid);
            }
            return false;
        }
        return helper.hasPermission(uid);
    }

    public void waitForValidatePeopleIfNeed(RankingHelper rankingHelper, NotificationRecord r) throws InterruptedException {
        if (rankingHelper.extractSignals(r)) {
            try {
                this.mNotificationManagerService.mNotificationLock.wait(100L);
            } catch (InterruptedException e) {
                VSlog.e(TAG, "waitForValidatePeople error");
            }
        }
    }

    public boolean shouldBlockToast(int uid, String text) {
        return false;
    }

    public void countPackageNumberAndTime(String pkg) {
        synchronized (this.mAppNeedRecord) {
            if (this.mAppNeedRecord.containsKey(pkg)) {
                this.mNotificationHandler.removeMessages(1, this.mAppNeedRecord.keyAt(this.mAppNeedRecord.indexOfKey(pkg)));
                this.mAppNeedRecord.put(pkg, Integer.valueOf(this.mAppNeedRecord.get(pkg).intValue() + 1));
            } else {
                this.mAppNeedRecord.put(pkg, 1);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void collectNotificationData(String pkg) {
        synchronized (this.mAppNeedRecord) {
            if (this.mAppNeedRecord.containsKey(pkg)) {
                HashMap<String, String> params = new HashMap<>();
                params.put("app", pkg);
                params.put("num", String.valueOf(this.mAppNeedRecord.get(pkg)));
                try {
                    EventTransfer.getInstance().singleEvent(NOTIFICATION_OVERLOAD_EVENT_ID, NOTIFICATION_OVERLOAD_EVENT_LABEL, System.currentTimeMillis(), 0L, params);
                } catch (Exception e) {
                    VSlog.d(TAG, "Upload data Wrong");
                }
                this.mAppNeedRecord.remove(pkg);
            }
        }
    }

    public void readyToUpload(String pkg) {
        synchronized (this.mAppNeedRecord) {
            if (this.mAppNeedRecord.containsKey(pkg)) {
                Message msg = Message.obtain();
                msg.what = 1;
                msg.obj = this.mAppNeedRecord.keyAt(this.mAppNeedRecord.indexOfKey(pkg));
                if (!this.mNotificationHandler.hasMessages(msg.what)) {
                    this.mNotificationHandler.sendMessageDelayed(msg, 10000L);
                }
            }
        }
    }

    public void removeAppEarliestNotification(NotificationRecord r) {
        synchronized (this.mNotificationManagerService.mNotificationLock) {
            NotificationRecord earliestAppNotification = null;
            int N = this.mNotificationManagerService.mNotificationList.size();
            for (int i = 0; i < N; i++) {
                NotificationRecord record = (NotificationRecord) this.mNotificationManagerService.mNotificationList.get(i);
                if ((r == null || record.getSbn().getPackageName().equals(r.getSbn().getPackageName())) && !shouldNotCancel(record, r)) {
                    earliestAppNotification = getEarlierNotification(earliestAppNotification, record);
                }
            }
            if (earliestAppNotification != null && !isGroupHasOnlyOneChild(earliestAppNotification.getSbn())) {
                cancelNotificationInternal(earliestAppNotification);
            }
        }
    }

    public StatusBarNotification resetPushPendingIntent(Context context, StatusBarNotification sbnToPost, ManagedServices.ManagedServiceInfo info, boolean fromApp) {
        if (sbnToPost == null || !isPush(sbnToPost.getNotification())) {
            return sbnToPost;
        }
        try {
            if (this.mPackageManager.isSystemApp(Binder.getCallingUid())) {
                return sbnToPost;
            }
            if (fromApp) {
                if (info == null) {
                    return changePushIntent(sbnToPost, context, null);
                }
                if (info != null && TextUtils.equals(sbnToPost.getPackageName(), info.component.getPackageName())) {
                    return changePushIntent(sbnToPost, context, info);
                }
            } else if (!info.isSystem && TextUtils.equals(sbnToPost.getPackageName(), info.component.getPackageName())) {
                return changePushIntent(sbnToPost, context, info);
            }
            return sbnToPost;
        } catch (Exception e) {
            return sbnToPost;
        }
    }

    private StatusBarNotification changePushIntent(StatusBarNotification sbn, Context context, ManagedServices.ManagedServiceInfo info) {
        StatusBarNotification result;
        long identity = Binder.clearCallingIdentity();
        try {
            if (info != null) {
                result = this.mListeners.getOnNotificationPostedTrim(info) == 1 ? sbn.cloneLight() : sbn.clone();
            } else {
                result = sbn.clone();
            }
            Intent intent = new Intent("emptyIntent");
            Notification notification = result.getNotification();
            notification.contentIntent = PendingIntent.getBroadcast(context, -1, intent, 201326592);
            return result;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public boolean isVisibleForListener(StatusBarNotification sbn, String pkg, int uid, ManagedServices.ManagedServiceInfo info) {
        return this.mZenModeHelper.isNotShowInSpecialStatus(pkg, uid) ? "com.android.systemui".equals(info.component.getPackageName()) || "com.vivo.pushservice".equals(info.component.getPackageName()) : !isSuperXNotification(sbn) || info.isSystem;
    }

    public void handlePushSummary(Notification summaryNotification, Notification targetNotification) {
        if (isPush(targetNotification)) {
            summaryNotification.internalType = 1;
        }
    }

    public void noteEvent(int userId, String packageName, String key) {
        this.mSuperXNotificationManager.noteEvent(userId, packageName, key);
    }

    public boolean isSuperXNotification(NotificationRecord notificationRecord) {
        return this.mSuperXNotificationManager.isSuperXNotification(notificationRecord);
    }

    public boolean isSuperXNotification(StatusBarNotification sbn) {
        return this.mSuperXNotificationManager.isSuperXNotification(sbn);
    }

    public int isValidSuperXNotification(NotificationRecord notificationRecord, boolean isSystemApp) {
        return this.mSuperXNotificationManager.isValidSuperXNotification(notificationRecord, isSystemApp);
    }

    public void handleRemove(int userId, String packageName, NotificationRecord notificationRecord, int reason) throws Throwable {
        this.mSuperXNotificationManager.handleRemove(userId, packageName, notificationRecord, reason);
    }

    public void onSuperXNotifiError(StatusBarNotification sbn, int reason) {
        for (ManagedServices.ManagedServiceInfo info : this.mListeners.getServices()) {
            INotificationListener listener = info.service;
            try {
                listener.onSuperXNotifiError(sbn, reason);
            } catch (RemoteException ex) {
                VSlog.e(TAG, "unable to notify listener (requestSecondlyInquiry): " + listener, ex);
            }
        }
    }

    public void onClearInfo(NotificationRecord r) {
        if (r == null) {
            return;
        }
        onClearInfo(r.getSbn());
    }

    public void onClearInfo(StatusBarNotification sbn) {
        this.mSuperXNotificationManager.onClearInfo(sbn);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$reSendSuperX$3(StatusBarNotification sbn) {
        this.mNotificationManagerService.enqueueNotificationInternal(sbn.getPackageName(), sbn.getPackageName(), sbn.getUid(), sbn.getInitialPid(), (String) null, sbn.getId(), sbn.getNotification(), sbn.getUserId(), false);
    }

    private void reSendSuperX(final StatusBarNotification sbn) {
        this.mNotificationHandler.postDelayed(new Runnable() { // from class: com.android.server.notification.VivoNotificationManagerServiceImpl$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$reSendSuperX$3(sbn);
            }
        }, 50L);
    }

    public boolean isRemoveDueTimeout(NotificationRecord record, long currentTime) {
        return this.mSuperXNotificationManager.isRemoveDueTimeout(record, currentTime);
    }

    public ArrayList<String> getActiveSuperXKeys() {
        return this.mSuperXNotificationManager.getActiveSuperXKeys();
    }

    public StatusBarNotification getHandleSuperXNoti(StatusBarNotification sbn, ManagedServices.ManagedServiceInfo info) {
        if (!isSuperXNotification(sbn)) {
            return sbn;
        }
        if (info != null) {
            if (info.isSystem()) {
                return sbn;
            }
            StatusBarNotification result = this.mListeners.getOnNotificationPostedTrim(info) == 1 ? sbn.cloneLight() : sbn.clone();
            onClearInfo(result);
            return result;
        }
        if (!isSystemApp(sbn.getPackageName(), sbn.getUid())) {
            onClearInfo(sbn);
            return sbn;
        }
        return sbn;
    }

    public StatusBarNotification[] getActiveSuperXNoti() {
        ArrayList<StatusBarNotification> result = new ArrayList<>();
        ArrayList<String> keys = getActiveSuperXKeys();
        synchronized (this.mNotificationManagerService.mNotificationLock) {
            int numListSize = this.mNotificationManagerService.mNotificationList.size();
            for (int i = 0; i < numListSize; i++) {
                NotificationRecord r = (NotificationRecord) this.mNotificationManagerService.mNotificationList.get(i);
                StatusBarNotification sbn = r.getSbn();
                if (keys.contains(sbn.getKey())) {
                    result.add(sbn);
                }
            }
        }
        return (StatusBarNotification[]) result.toArray(new StatusBarNotification[result.size()]);
    }

    private boolean isRemoveDirect(NotificationRecord r, int result) {
        Notification notification = r.getNotification();
        Bundle extras = notification.extras;
        boolean isRemoveDirect = this.mSuperXNotificationManager.isRemoveDirect(extras, result);
        if (result != 65536) {
            onSuperXNotifiError(r.getSbn(), result);
        }
        return isRemoveDirect;
    }

    public boolean isOriginSuperX(StatusBarNotification sbn) {
        Notification notification = sbn.getNotification();
        return "com.vivo.systemuiplugin".equals(sbn.getPackageName()) && "fake_superx_channel".equals(notification.getChannelId());
    }

    public boolean isInternalSound(Uri uri) throws InterruptedException {
        if (uri == null) {
            return false;
        }
        boolean inTime = true;
        this.mSoundUri = uri.toString();
        if (RingtoneManager.getDefaultType(uri) == 2) {
            final CountDownLatch countDown = new CountDownLatch(1);
            this.mSoundTitleHandler.post(new Runnable() { // from class: com.android.server.notification.VivoNotificationManagerServiceImpl$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$isInternalSound$4(countDown);
                }
            });
            try {
                inTime = countDown.await(500L, TimeUnit.MILLISECONDS);
            } catch (Exception e) {
                VSlog.e(TAG, "error awaiting");
            }
        }
        if (!inTime) {
            VSlog.e(TAG, "getting notification sound overtime, the sound is customized");
            return false;
        }
        return this.mSoundUri.startsWith("content://media/internal/audio");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$isInternalSound$4(CountDownLatch countDown) {
        Uri noti_sound = RingtoneManager.getActualDefaultRingtoneUri(this.mNotificationManagerService.getContext(), 2);
        if (noti_sound != null) {
            this.mSoundUri = noti_sound.toString();
        }
        countDown.countDown();
    }

    public void maybeLight(NotificationRecord nr, boolean fromSystemUI) {
        synchronized (this.mNotificationManagerService.mNotificationLock) {
            String lightKey = nr.getSbn().getPackageName() + VivoWmsFoldUiUtil.COLON_SEPARATOR + nr.getUid();
            if (((IS_VOS && this.mIsAllowLight && (this.mLightFlag || this.mVLightPackageList.contains(lightKey))) || (!IS_VOS && fromSystemUI)) && this.mNotificationManagerService.mNotificationsByKey.containsKey(nr.getSbn().getKey())) {
                this.mVlight.startLight(400, lightKey);
                this.mVlightNotiList.add(nr.getSbn().getKey());
            }
        }
    }

    public void maybeDirectFinishLight(int reason, String key) {
        boolean isStopLight;
        synchronized (this.mNotificationManagerService.mNotificationLock) {
            this.mVlightNotiList.remove(key);
            if (key == null) {
                isStopLight = true;
            } else if (reason == 2 || reason == 12) {
                this.mVlightNotiList.clear();
                isStopLight = true;
            } else {
                isStopLight = this.mVlightNotiList.isEmpty();
            }
            if (isStopLight) {
                this.mVlight.stopLightByLightType(400, (String) null);
            }
        }
    }

    private void mayHandleHiddenPackageInfo(Intent intent, int userId) {
        synchronized (this.mNotificationManagerService.mNotificationLock) {
            String action = intent.getAction();
            boolean isAdded = false;
            boolean isRemoved = "android.intent.action.PACKAGE_ADDED".equals(action) && intent.hasExtra("vhAction") && "true".equals(intent.getStringExtra("vhAction")) && !intent.hasExtra("android.intent.extra.REPLACING");
            if ("android.intent.action.PACKAGE_REMOVED".equals(action) && !intent.getBooleanExtra("android.intent.extra.DATA_REMOVED", true) && !intent.hasExtra("android.intent.extra.REPLACING")) {
                isAdded = true;
            }
            VSlog.d(TAG, "The updateList value isAdded " + isAdded + " isRemoved " + isRemoved);
            if (isAdded || isRemoved) {
                Uri uri = intent.getData();
                if (uri == null) {
                    return;
                }
                String pkgName = uri.getSchemeSpecificPart();
                if (pkgName == null) {
                    return;
                }
                int uid = intent.getIntExtra("android.intent.extra.UID", -1);
                if (uid == -1) {
                    return;
                }
                String info = pkgName + "-" + uid;
                VSlog.d(TAG, "findPackageInfo " + pkgName + " uid " + uid + " userId " + userId);
                initSecretListIfNeeded();
                if (isAdded) {
                    this.mSecretSystemAppList.add(info);
                } else if (this.mSecretSystemAppList.contains(pkgName + "-" + uid)) {
                    for (int index = this.mSecretSystemAppList.size() - 1; index >= 0; index--) {
                        if (info.equals(this.mSecretSystemAppList.get(index))) {
                            this.mSecretSystemAppList.remove(info);
                        }
                    }
                }
            }
        }
    }

    private void handleHiddenPackageInfo() {
        ArrayList<String> res = new ArrayList<>();
        synchronized (this.mNotificationManagerService.mNotificationLock) {
            try {
                ParceledListSlice<ApplicationInfo> cloneList = this.mPackageManager.getAllHiddenApplications(786446, 999);
                for (ApplicationInfo appInfo : cloneList.getList()) {
                    if (appInfo != null) {
                        res.add(appInfo.packageName + "-" + appInfo.uid);
                    }
                }
                List<ApplicationInfo> xSpaceList = this.mPackageManagerClient.getInstalledApplicationsAsUser(786688, 666);
                for (ApplicationInfo appInfo2 : xSpaceList) {
                    if (appInfo2 != null) {
                        res.add(appInfo2.packageName + "-" + appInfo2.uid);
                    }
                }
                this.mSecretSystemAppList.addAll(res);
            } catch (RemoteException e) {
                VSlog.d(TAG, "update SecretSystemAppList error");
            }
            if (this.mSecretSystemAppList != null && this.mSecretSystemAppList.size() == 0) {
                VSlog.d(TAG, "The secretSystemAppList update empty");
            }
        }
    }

    public void setLightPackageList(int setLightPackageList, List<String> pkgList) {
        synchronized (this.mNotificationManagerService.mNotificationLock) {
            if (setLightPackageList == 1) {
                this.mLightFlag = true;
                return;
            }
            this.mLightFlag = false;
            if (pkgList != null) {
                this.mVLightPackageList = (ArrayList) pkgList;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initAllowBreath() {
        synchronized (this.mNotificationManagerService.mNotificationLock) {
            boolean z = true;
            boolean isAllToggle = Settings.Secure.getIntForUser(this.mNotificationManagerService.getContext().getContentResolver(), "vivo_breathing_light_remind_toggle_state", 1, -2) == 1;
            boolean isNotiToggle = Settings.Secure.getIntForUser(this.mNotificationManagerService.getContext().getContentResolver(), "vivo_breathing_light_remind_notification_toggle_state", 1, -2) == 1;
            if (!isAllToggle || !isNotiToggle) {
                z = false;
            }
            this.mIsAllowLight = z;
        }
    }

    private void maySendSuperXResultBroadcast(String pkg, int uid, Bundle extras, boolean success) {
        this.mSuperXNotificationManager.maySendSuperXResultBroadcast(pkg, uid, extras, success);
    }

    public boolean shouldSuperxMakeSound(NotificationRecord r) {
        return this.mSuperXNotificationManager.shouldSuperxMakeSound(r);
    }

    public Uri getSuperXSoundUri() {
        return this.mSuperXNotificationManager.getSuperXSoundUri();
    }

    public void setSuperXInfosSceneStatus(String scene, String value) {
        if (this.mNotificationManagerService.isCallerSystemOrPhone()) {
            this.mSuperXNotificationManager.setSuperXInfosSceneStatus(scene, value);
        }
    }

    public void setSuperXInfosSceneList(List<String> sceneList, List<String> switchList, List<String> pkgInfosList, List<String> pkgSwitchList) {
        if (this.mNotificationManagerService.isCallerSystemOrPhone()) {
            this.mSuperXNotificationManager.setSuperXInfosSceneList(sceneList, switchList, pkgInfosList, pkgSwitchList);
        }
    }

    public boolean getSceneStatus(String pkgName, String scene, int switch_type) {
        PackageManagerInternal packageManagerInternal = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
        if (packageManagerInternal.isSameApp(pkgName, Binder.getCallingUid(), UserHandle.getCallingUserId())) {
            return this.mSuperXNotificationManager.getSceneStatus(pkgName, scene, switch_type);
        }
        return false;
    }

    public void mayShowSecretIcon(String pkg, int uid, Notification notification) {
        if (this.mSecretSystemAppList.contains(pkg + "-" + uid)) {
            Bundle extras = notification.extras;
            extras.putString("secret_key", "true");
            notification.extras = extras;
        }
    }

    private void initSecretListIfNeeded() {
        if (this.mSecretSystemAppList.size() == 0 && this.mUserManagerInternal.exists(666)) {
            handleHiddenPackageInfo();
        }
    }

    public void reapplyWhiteListWhilePolicyCorrupted() {
        this.mNotificationWhiteListManager.forceReapplyWhiteList();
    }

    public void maybeUpdateGroupTimeWhenChildRemove(NotificationRecord groupSummary, NotificationRecord child) {
        if (IS_VOS || child.getNotification().isGroupSummary()) {
            return;
        }
        NotificationRecord lastChild = null;
        long maxTime = 0;
        if (child.getGroupKey() != null && groupSummary != null) {
            List<NotificationRecord> groupNotifications = this.mNotificationManagerService.findGroupNotificationByListLocked(this.mNotificationManagerService.mNotificationList, child.getSbn().getPackageName(), child.getGroupKey(), child.getUserId());
            for (NotificationRecord groupedNo : groupNotifications) {
                if (!groupedNo.getNotification().isGroupSummary() && TextUtils.equals(groupedNo.getNotification().getGroup(), child.getNotification().getGroup()) && groupedNo.getRankingTimeMs() > maxTime) {
                    maxTime = groupedNo.getRankingTimeMs();
                    lastChild = groupedNo;
                }
            }
            if (lastChild != null) {
                updateGroupSummaryWhenChildComing(groupSummary, lastChild);
            }
        }
    }

    class SuperXBinder implements IBinder.DeathRecipient {
        public IBinder mToken;
        public String pkgName;
        public ArrayList<String> superXNotiList = new ArrayList<>();

        public SuperXBinder(IBinder token, String key, String pkgName) {
            synchronized (VivoNotificationManagerServiceImpl.this.mSuperXLock) {
                this.mToken = token;
                this.superXNotiList.add(key);
                this.pkgName = pkgName;
                linkToDeath();
            }
        }

        public void addSuperXKey(String key) {
            synchronized (VivoNotificationManagerServiceImpl.this.mSuperXLock) {
                this.superXNotiList.add(key);
            }
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            synchronized (VivoNotificationManagerServiceImpl.this.mSuperXLock) {
                unlinkToDeath();
                Iterator<String> it = this.superXNotiList.iterator();
                while (it.hasNext()) {
                    String key = it.next();
                    VSlog.d(VivoNotificationManagerServiceImpl.TAG, "process killed superXremove " + key);
                    NotificationRecord nr = VivoNotificationManagerServiceImpl.this.mNotificationManagerService.findNotificationByKeyLocked(key);
                    if (nr != null) {
                        VivoNotificationManagerServiceImpl.this.cancelNotificationInternal(nr);
                    }
                }
                this.superXNotiList.clear();
                VivoNotificationManagerServiceImpl.this.mSuperXBinderMap.remove(this.pkgName);
            }
        }

        private void linkToDeath() throws RemoteException {
            try {
                VSlog.d(VivoNotificationManagerServiceImpl.TAG, "SUCCESS link to Death");
                this.mToken.linkToDeath(this, 0);
            } catch (RemoteException e) {
                throw new IllegalArgumentException("SuperXLock.mToken is already dead.");
            }
        }

        void unlinkToDeath() {
            try {
                this.mToken.unlinkToDeath(this, 0);
            } catch (NoSuchElementException e) {
                VSlog.d(VivoNotificationManagerServiceImpl.TAG, "Failed to unlink SuperXLock.mToken", e);
            }
        }
    }

    public void bindSuperXNoti(IBinder token, NotificationRecord notificationRecord) {
        synchronized (this.mSuperXLock) {
            String pkgName = notificationRecord.getSbn().getPackageName();
            String key = notificationRecord.getKey();
            if (!this.mSuperXBinderMap.containsKey(pkgName)) {
                this.mSuperXBinderMap.put(pkgName, new SuperXBinder(token, key, pkgName));
            } else {
                SuperXBinder wake = this.mSuperXBinderMap.get(pkgName);
                if (wake != null) {
                    wake.addSuperXKey(key);
                }
            }
        }
    }

    public boolean shouldRemoveSuperXNoti(NotificationRecord r) {
        Bundle extras = r.getNotification().extras;
        return extras == null || extras.getBoolean("notification.superx.dismissWhenKill", false);
    }

    private void onSuperXNotiInfo(StatusBarNotification sbn, int resaon) {
        if (resaon != 2210) {
            for (ManagedServices.ManagedServiceInfo info : this.mListeners.getServices()) {
                if (info.component.getPackageName().equals("com.vivo.aiengine") || info.isSystem) {
                    INotificationListener listener = info.service;
                    try {
                        listener.onSuperXNotiInfo(sbn);
                    } catch (RemoteException ex) {
                        VSlog.e(TAG, "provide Noti error" + listener, ex);
                    }
                }
            }
        }
    }

    public ArrayList<Integer> getAIEAllowReason() {
        ArrayList<Integer> result = new ArrayList<>();
        for (int value : this.mAIEAllowList) {
            result.add(Integer.valueOf(value));
        }
        return result;
    }

    public boolean isSuperXNotiRemove(NotificationRecord r, Notification n, String pkg, int uid) {
        if (!isSuperXNotification(r)) {
            return false;
        }
        boolean isSystemApp = isSystemApp(pkg, Binder.getCallingUid());
        int result = isValidSuperXNotification(r, isSystemApp);
        if (result == 1024) {
            onSuperXNotiInfo(r.getSbn(), result);
            return true;
        }
        boolean isValidSuperXNoti = result == 0;
        r.setSuperXNoti(isValidSuperXNoti);
        Bundle extras = n.extras;
        extras.putString("SUPERX_VALUE", "" + result);
        n.extras = extras;
        VSlog.d(TAG, "superx handle result " + isValidSuperXNoti + " value " + result);
        maySendSuperXResultBroadcast(pkg, uid, extras, isValidSuperXNoti);
        if (isValidSuperXNoti || this.mAIEAllowReasonList.contains(Integer.valueOf(result))) {
            onSuperXNotiInfo(r.getSbn(), result);
        }
        if (isValidSuperXNoti) {
            return false;
        }
        boolean isRemoveDirect = isRemoveDirect(r, result);
        if (!isRemoveDirect) {
            onClearInfo(r);
            reSendSuperX(r.getSbn());
        }
        return true;
    }

    public void updateScheduleList(String key, PendingIntent pi, boolean isAdd) {
        synchronized (this.mScheduleNotiList) {
            if (isAdd) {
                this.mScheduleNotiList.put(key, pi);
            } else {
                this.mScheduleNotiList.remove(key);
            }
        }
    }

    public void handleScheduleNoti(String key) {
        synchronized (this.mScheduleNotiList) {
            if (this.mScheduleNotiList.containsKey(key)) {
                this.mAlarmManager.cancel(this.mScheduleNotiList.get(key));
            }
        }
    }

    public void setIslandInform(List<String> islandPkgs) {
        if (this.mSuperXNotificationManager != null) {
            this.mSuperXNotificationManager.setIslandInform(islandPkgs);
        }
    }

    public void setSuperXSwitchStatus(boolean status) {
        this.mZenModeHelper.setSuperXSwitchStatus(status);
    }

    public void onNotificationEventFor(String packageName, int uid) {
        FreezeStateHelperImpl.getInstance().isKeepFrozen(packageName, uid, this.mNotificationManagerService.getContext().getPackageName(), Process.myUid(), 100, true, FrozenDataInfo.convertUnfrozenReason(9));
    }

    public void handleSuperXNotiList(NotificationRecord nr) {
        this.mSuperXNotificationManager.handleSuperXNotiList(nr);
    }

    public boolean checkInterceptSensitivemechanism(String packageName) {
        if (this.SUPPRESS_SENSITIVE_MECHANISM_PKGS != null && this.SUPPRESS_SENSITIVE_MECHANISM_PKGS.length != 0) {
            return ArrayUtils.contains(this.SUPPRESS_SENSITIVE_MECHANISM_PKGS, packageName);
        }
        return false;
    }

    /* JADX WARN: Removed duplicated region for block: B:14:0x0062  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean isSupportCustomFun(java.lang.String r11, java.lang.String r12) throws android.content.pm.PackageManager.NameNotFoundException {
        /*
            r10 = this;
            java.lang.String r0 = "NotificationService"
            r1 = 1
            java.lang.String r2 = "com.sdu.didi.psnger"
            boolean r2 = r2.equals(r11)
            r3 = 0
            if (r2 == 0) goto L85
            java.lang.String r2 = "TAXI"
            boolean r2 = r2.equals(r12)
            if (r2 == 0) goto L85
            r2 = 0
        L15:
            java.lang.String[] r4 = r10.mSupportCustomFunPkgs
            int r4 = r4.length
            if (r2 >= r4) goto L84
            com.android.server.notification.NotificationManagerService r4 = r10.mNotificationManagerService     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            android.content.Context r4 = r4.getContext()     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            android.content.pm.PackageManager r4 = r4.getPackageManager()     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            java.lang.String[] r5 = r10.mSupportCustomFunPkgs     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            r5 = r5[r2]     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            r6 = 128(0x80, float:1.794E-43)
            android.content.pm.ApplicationInfo r5 = r4.getApplicationInfo(r5, r6)     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            android.os.Bundle r6 = r5.metaData     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            java.lang.String r7 = "support_new_didi_superx_state"
            int r7 = r6.getInt(r7, r3)     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            java.lang.StringBuilder r8 = new java.lang.StringBuilder     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            r8.<init>()     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            java.lang.String r9 = "getPkgMetaData "
            java.lang.StringBuilder r8 = r8.append(r9)     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            java.lang.String[] r9 = r10.mSupportCustomFunPkgs     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            r9 = r9[r2]     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            java.lang.StringBuilder r8 = r8.append(r9)     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            java.lang.String r9 = " the value is "
            java.lang.StringBuilder r8 = r8.append(r9)     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            java.lang.StringBuilder r8 = r8.append(r7)     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            java.lang.String r8 = r8.toString()     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            vivo.util.VSlog.d(r0, r8)     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L65
            if (r1 == 0) goto L62
            r8 = 1
            if (r7 != r8) goto L62
            goto L63
        L62:
            r8 = r3
        L63:
            r1 = r8
            goto L81
        L65:
            r4 = move-exception
            java.lang.StringBuilder r5 = new java.lang.StringBuilder
            r5.<init>()
            java.lang.String r6 = "The phone not have "
            java.lang.StringBuilder r5 = r5.append(r6)
            java.lang.String[] r6 = r10.mSupportCustomFunPkgs
            r6 = r6[r2]
            java.lang.StringBuilder r5 = r5.append(r6)
            java.lang.String r5 = r5.toString()
            vivo.util.VSlog.d(r0, r5)
            r1 = 0
        L81:
            int r2 = r2 + 1
            goto L15
        L84:
            return r1
        L85:
            return r3
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.notification.VivoNotificationManagerServiceImpl.isSupportCustomFun(java.lang.String, java.lang.String):boolean");
    }

    public boolean needRepeatNotificationPosted(NotificationRecord oldN, NotificationRecord newN) {
        if (oldN == null) {
            return false;
        }
        if (isTwoSbnCustom(oldN.getSbn(), newN.getSbn())) {
            return true;
        }
        if (newN.getNotification().isGroupSummary() || newN.getSbn().getOverrideGroupKey() != null || newN.hasAdjustment("key_group_key")) {
            return false;
        }
        if (oldN.getSbn().getOverrideGroupKey() != null || oldN.hasAdjustment("key_group_key")) {
            return !newN.getSbn().isAppGroup() || (newN.getSbn().isAppGroup() && newN.getNotification().isCustomNotification().booleanValue());
        }
        return false;
    }
}
