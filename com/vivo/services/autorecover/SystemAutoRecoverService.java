package com.vivo.services.autorecover;

import android.app.ActivityManagerInternal;
import android.app.AppGlobals;
import android.app.IActivityController;
import android.app.IVivoProcessObserver;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.hardware.graphics.common.V1_0.BufferUsage;
import android.hardware.input.InputManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.DropBoxManager;
import android.os.FileUtils;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.PowerManagerInternal;
import android.os.Process;
import android.os.RemoteException;
import android.os.ResultReceiver;
import android.os.ServiceManager;
import android.os.ShellCallback;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.ArraySet;
import android.util.FtFeature;
import android.util.Log;
import android.util.SparseArray;
import android.util.SparseBooleanArray;
import android.view.Display;
import android.view.IWindow;
import android.view.KeyEvent;
import android.view.SurfaceControl;
import android.view.ViewDebug;
import android.view.WindowManager;
import android.window.ScreenCapture;
import com.android.internal.policy.KeyInterceptionInfo;
import com.android.internal.util.DumpUtils;
import com.android.internal.widget.LockPatternUtils;
import com.android.server.LocalServices;
import com.android.server.SystemService;
import com.android.server.am.ActivityManagerService;
import com.android.server.am.frozen.FrozenUtils;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.policy.InputExceptionReport;
import com.android.server.policy.VivoPolicyUtil;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.android.server.wm.WindowManagerInternal;
import com.android.server.wm.WindowState;
import com.vivo.common.utils.VLog;
import com.vivo.framework.autorecover.SystemAutoRecoverManager;
import com.vivo.sars.VivoDisplayFrozenChecker;
import com.vivo.services.autorecover.PanicChecker;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.daemon.VivoDmServiceProxy;
import com.vivo.services.nps.statistics.AppLauncherTimeoutExceptionInfo;
import com.vivo.services.nps.statistics.BackKeyExceptionInfo;
import com.vivo.services.nps.statistics.BgLaunchExceptionInfo;
import com.vivo.services.nps.statistics.DeadSystemExceptionInfo;
import com.vivo.services.nps.statistics.FwNpsMetricsInfo;
import com.vivo.services.nps.statistics.FwNpsStatsInfo;
import com.vivo.services.nps.statistics.HomeExceptionInfo;
import com.vivo.services.nps.statistics.SystemExceptionInfo;
import com.vivo.services.nps.statistics.WatchdogHungInfo;
import com.vivo.services.qos.event.VBoostEventConstants;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import vivo.app.VivoFrameworkFactory;
import vivo.app.autorecover.ISystemAutoRecoverManager;
import vivo.app.autorecover.VivoParcelableException;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.ContentValuesList;
import vivo.app.vivocast.VivoCastUtils;

/* loaded from: classes.dex */
public class SystemAutoRecoverService extends SystemService {
    private static final String DEBUG_STATUS_ADB_DEBUG_ENABLED = "ADB_DEBUG_ENABLED";
    private static final String DEBUG_STATUS_APP_DEBUG_ENABLED = "APP_DEBUG_ENABLED";
    private static final String DEBUG_STATUS_DEBUGGING = "DEBUGGING";
    private static final String DEBUG_STATUS_DISABLED = "DISABLED";
    private static final String DEBUG_STATUS_IGNORED = "IGNORED";
    private static final String DEBUG_STATUS_MAYBE_DEBUGGING = "MAYBE_DEBUGGING";
    private static final int DEFAULT_INVALID_SIZE_WINDOW_CHECK_DELAY = 3000;
    public static final String DYNAMIC_CONFIG_FILE = "/data/bbkcore/SystemAutoRecover_AutoRecoverPolicy_2.0.xml";
    private static final int MSG_CHECK_FROM_FOCUS_CHANGE = 5;
    private static final int MSG_CHECK_FROM_INPUT_TOUCH = 1;
    private static final int MSG_CHECK_HOME_EXCEPTION = 11;
    private static final int MSG_CHECK_NO_FOCUS_WINDOW = 4;
    private static final int MSG_EXCEPTION_HANDLED_BY_APPS = 12;
    private static final int MSG_FORCE_RECOVER = 7;
    private static final int MSG_INIT_POLICY_CONFIG = 2;
    private static final int MSG_MARK_IMPORTANT_INTERACTIVE = 8;
    private static final int MSG_REPORT_BATCH_EXCEPTION = 10;
    private static final int MSG_REPORT_EXCEPTION = 6;
    private static final int MSG_REPORT_FRAMEWORKS_NPS = 9;
    private static final int MSG_UPDATE_POLICY_CONFIG = 3;
    public static final String NAVIGATION_GESTURE = "navigation_gesture_on";
    public static final int NAVIGATION_GESTURE_FULL_SCREEN = 2;
    public static final int NAVIGATION_GESTURE_THREE = 1;
    public static final int NAVIGATION_KEY = 0;
    private static final String PERSIST_VIVO_REBOOT_WATCHDOG = "persist.vivo.reboot.watch";
    private static final String POLICY_EXCEPTION_CATCHER = "policy_exception_catcher";
    private static final String PRELOAD_CONFIG_FILE = "/system/etc/SystemAutoRecover_AutoRecoverPolicy_2.0.xml";
    public static final String PROP_SARS_DUMP = "persist.vivo.sars.dump";
    private static long REPORT_DELAY = 0;
    private static final String SETTINGS_IS_GAME_MODE = "is_game_mode";
    private static final int STATUS_NOT_WATCHDOG_TIMEOUT = 0;
    private static final int STATUS_WATCHDOG_TIMEOUT_IN_TEST = 1;
    private static final int STATUS_WATCHDOG_TIMEOUT_NOT_IN_TEST = 2;
    public static final String TAG = "SystemAutoRecoverService";
    private static final String TAG_BLACK_LIST = "transparent_black_list";
    private static final String TAG_BLACK_POLICY = "_black";
    private static final String TAG_BLACK_WINDOW_CHECK_FROM_INPUT = "black_window_check_from_input";
    private static final String TAG_BLACK_WINDOW_CHECK_FROM_NO_FOCUS_TIME_OUT = "black_window_check_from_no_focus_time_out";
    private static final String TAG_DEBUG = "debug";
    private static final String TAG_DETAIL_POLICY = "_policy";
    private static final String[] TAG_DYNAMIC_POLICY_NAME;
    private static final String TAG_INVALID_WINDOW_SIZE_CHECK_FROM_FOCUS_CHANGE = "invalid_window_size_check_from_focus_change";
    private static final String TAG_INVALID_WINDOW_SIZE_CHECK_FROM_INPUT = "invalid_window_size_check_from_input";
    private static final String[] TAG_POLICY_TYPE_NAME;
    private static final String TAG_SWITCH_FOCUS_CHANGE_CHECK = "focus_change_check_switch";
    private static final String TAG_SWITCH_FORCE_STOP_FREEZING = "force_stop_freezing";
    private static final String TAG_SWITCH_INPUT_CHECK = "input_check_switch";
    private static final String TAG_SWITCH_LIST = "policy_switches";
    private static final String TAG_SWITCH_PUNISH = "punish_switch";
    private static final String TAG_SWITCH_STARTING_WINDOW_BACK_KEY_OPT = "starting_window_back_key_opt";
    private static final String TAG_TRANSPARENT_ACTIVITY_CHECK_FROM_INPUT = "transparent_activity_check_from_input";
    private static final String TAG_TRANSPARENT_WINDOW_CHECK_FROM_INPUT = "transparent_window_check_from_input";
    private static final String TAG_WHITE_LIST = "transparent_white_list";
    private static final String TAG_WHITE_POLICY = "_white";
    public static final String VALUE_SWITCH_OFF = "off";
    private static final String VALUE_SWITCH_ON = "on";
    private static final boolean bEnableSystemReverse;
    private boolean mActivityControllerIsMonkey;
    private ActivityManagerInternal mActivityManagerInternal;
    private ActivityManagerService mActivityManagerService;
    private AudioManager mAudioManager;
    private final IVivoProcessObserver mAutoRecoverProcessObserver;
    private ContentValuesList mBlackList;
    private ContentValuesList mBlackWindowCheckFromNoFocusTimeDetailPolicy;
    private final BroadcastReceiver mBroadcastReceiver;
    private String mCheckThreadPackage;
    private AbsConfigurationManager mConfigurationManager;
    Context mContext;
    String mCurrentForegroundPackage;
    int mCurrentForegroundPid;
    String mCurrentForegroundProcess;
    private int mCurrentUser;
    private ContentValuesList mDebugPolicy;
    private String mDefaultIme;
    private DisplayManager mDisplayManager;
    private DropBoxManager mDropBoxManager;
    private final ArrayMap<String, ArrayList<WindowItem>> mDynamicConfigItemList;
    private final ArrayMap<String, ContentValuesList> mDynamicConfigMap;
    private SystemExceptionHandler mExceptionHandler;
    private boolean mFocusChangeCheckEnabled;
    private final SparseArray<ActivityRecord> mFocusedApps;
    private final SparseArray<Long> mFocusedAppsSwitchTs;
    private int mFocusedDisplay;
    private final SparseArray<WindowState> mFocusedWindows;
    private ForceBackManager mForceBackManager;
    private boolean mForceStopFreezingEnabled;
    private Handler mHandler;
    private boolean mHasActivityController;
    private boolean mInCallStateOffHook;
    private boolean mInputCheckEnabled;
    private boolean mIsGameMode;
    private final SparseBooleanArray mKeyguardEnabled;
    private volatile boolean mKeyguardShowing;
    private long mLastCheckHomeExceptionTime;
    private long mLastFocusChangeTIme;
    private final Object mLock;
    private final LockPatternUtils mLockUtils;
    private int mNavigationMode;
    private NpsStatsCache mNpsStatsCache;
    private final PackageEventHistory mPackageKilledHistory;
    private PanicChecker mPanicChecker;
    private boolean mPasswordMode;
    private final ArraySet<InvalidWindowRecord> mPendingReportExceptions;
    private PowerManagerInternal mPowerManagerInternal;
    private boolean mPunishAll;
    private boolean mPunishEnabled;
    private int mRebootStatus;
    private final PackageEventHistory mShowToastHistory;
    private boolean mShuttingDown;
    private boolean mSimulatedBackKey;
    private boolean mStartingWindowBackKeyOptEnabled;
    private boolean mSuppressCheck;
    private ContentValuesList mSwitchList;
    private String[] mThreadsNeedCheck;
    private ThreeFingerConfigManager mThreeFingerConfigManager;
    private final ArrayList<WindowItem> mTransparentWindowBlackList;
    private final ArrayList<WindowItem> mTransparentWindowWhiteList;
    private boolean mUserIsMonkey;
    private VivoDmServiceProxy mVivoDmSrvProxy;
    private Handler mWatchdogHandler;
    private HandlerThread mWatchdogHandlerThread;
    private ContentValuesList mWhiteList;
    private WindowManagerInternal mWindowManagerInternal;
    private static final String PROP_SARS_DEBUG = "persist.vivo.sars.debug";
    public static final boolean DEBUG = SystemProperties.getBoolean(PROP_SARS_DEBUG, false);
    private static final String PROP_SARS_HOME_EXCEPTION_INTERVAL = "persist.vivo.sars.homeexception";
    private static final int HOME_EXCEPTION_CHECK_INTERVAL = SystemProperties.getInt(PROP_SARS_HOME_EXCEPTION_INTERVAL, 10000);
    private static final String PROP_SARS_REPORT_IMMEDIATELY = "persist.vivo.sars.reportimmediately";
    private static boolean sReportImmediately = SystemProperties.getBoolean(PROP_SARS_REPORT_IMMEDIATELY, false);
    private static final String PROP_SARS_IGNORED_DEBUG = "persist.vivo.sars.ignoredebug";
    private static boolean sIgnoreDebug = SystemProperties.getBoolean(PROP_SARS_IGNORED_DEBUG, false);
    private static final String PROP_SARS_NOFOCUS_TIMEOUT = "persist.vivo.sars.nofocustimeout";
    private static int sNoFocusedWindowCheckDelay = Math.max(SystemProperties.getInt(PROP_SARS_NOFOCUS_TIMEOUT, 6000), 6000);
    private static final String PROP_SARS_HOME_TIMEOUT = "persist.vivo.sars.hometimeout";
    private static int sHomeTimeout = SystemProperties.getInt(PROP_SARS_HOME_TIMEOUT, 2000);

    static {
        bEnableSystemReverse = FtFeature.isFeatureSupport("vivo.software.systemreverse") || SystemProperties.getBoolean("persist.vivo.systemreverse", false);
        REPORT_DELAY = 60000L;
        TAG_POLICY_TYPE_NAME = new String[]{TAG_BLACK_POLICY, TAG_WHITE_POLICY};
        TAG_DYNAMIC_POLICY_NAME = new String[]{TAG_BLACK_WINDOW_CHECK_FROM_INPUT, TAG_BLACK_WINDOW_CHECK_FROM_NO_FOCUS_TIME_OUT, TAG_INVALID_WINDOW_SIZE_CHECK_FROM_FOCUS_CHANGE, TAG_INVALID_WINDOW_SIZE_CHECK_FROM_INPUT, TAG_TRANSPARENT_ACTIVITY_CHECK_FROM_INPUT, TAG_TRANSPARENT_WINDOW_CHECK_FROM_INPUT};
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onForegroundActivityChanged(String packageName, String processName, int pid, boolean isForeground) {
        synchronized (this.mLock) {
            if (isForeground) {
                this.mCurrentForegroundPackage = packageName;
                this.mCurrentForegroundPid = pid;
                this.mCurrentForegroundProcess = processName;
            } else if (TextUtils.equals(this.mCurrentForegroundPackage, packageName)) {
                this.mCurrentForegroundPackage = null;
                this.mCurrentForegroundProcess = null;
                this.mCurrentForegroundPid = -1;
            }
        }
    }

    public SystemAutoRecoverService(Context context) {
        super(context);
        this.mRebootStatus = 0;
        this.mLock = new Object();
        this.mActivityManagerService = null;
        this.mDynamicConfigMap = new ArrayMap<>();
        this.mTransparentWindowWhiteList = new ArrayList<>();
        this.mTransparentWindowBlackList = new ArrayList<>();
        this.mDynamicConfigItemList = new ArrayMap<>();
        this.mPendingReportExceptions = new ArraySet<>();
        this.mInputCheckEnabled = false;
        this.mFocusChangeCheckEnabled = false;
        this.mPunishEnabled = false;
        this.mForceStopFreezingEnabled = false;
        this.mStartingWindowBackKeyOptEnabled = false;
        this.mPunishAll = false;
        this.mUserIsMonkey = false;
        this.mHasActivityController = false;
        this.mActivityControllerIsMonkey = false;
        this.mShuttingDown = false;
        this.mPasswordMode = false;
        this.mInCallStateOffHook = false;
        this.mIsGameMode = false;
        this.mNavigationMode = 0;
        this.mSimulatedBackKey = false;
        this.mLastFocusChangeTIme = SystemClock.elapsedRealtime();
        this.mLastCheckHomeExceptionTime = SystemClock.elapsedRealtime();
        this.mFocusedDisplay = 0;
        this.mFocusedWindows = new SparseArray<>();
        this.mFocusedApps = new SparseArray<>();
        this.mFocusedAppsSwitchTs = new SparseArray<>();
        this.mPackageKilledHistory = new PackageEventHistory(20, FrozenUtils.ONE_MIN_10);
        this.mShowToastHistory = new PackageEventHistory(20, 5000);
        this.mKeyguardShowing = false;
        this.mCurrentForegroundPackage = null;
        this.mCurrentForegroundProcess = null;
        this.mCurrentForegroundPid = -1;
        this.mAutoRecoverProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.vivo.services.autorecover.SystemAutoRecoverService.1
            public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
                if (foregroundActivities && VivoPolicyUtil.IS_LOG_OPEN) {
                    VLog.d(SystemAutoRecoverService.TAG, "Foreground activity changed to " + packageName + VivoWmsFoldUiUtil.COLON_SEPARATOR + uid);
                }
                SystemAutoRecoverService.this.onForegroundActivityChanged(packageName, processName, pid, foregroundActivities);
            }

            public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
            }

            public void onProcessDied(int pid, int uid, String packageName, String processName) {
            }

            public void onProcessCreated(int pid, int uid, String packageName, String processName) {
            }
        };
        this.mBroadcastReceiver = new BroadcastReceiver() { // from class: com.vivo.services.autorecover.SystemAutoRecoverService.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                String action = intent.getAction();
                if (action != null && action.equals("android.intent.action.PHONE_STATE")) {
                    SystemAutoRecoverService.this.mInCallStateOffHook = TelephonyManager.EXTRA_STATE_OFFHOOK.equals(intent.getStringExtra("state"));
                }
            }
        };
        this.mCurrentUser = 0;
        this.mCheckThreadPackage = null;
        this.mThreadsNeedCheck = null;
        this.mContext = context;
        this.mLockUtils = new LockPatternUtils(context);
        boolean lockscreenEnabled = !this.mLockUtils.isLockScreenDisabled(0);
        this.mKeyguardEnabled = new SparseBooleanArray(4);
        this.mKeyguardEnabled.put(0, lockscreenEnabled);
        this.mSuppressCheck = lockscreenEnabled;
    }

    public void onStart() {
        this.mHandler = new InvalidWindowWatcherHandler(SarsThread.getHandler().getLooper());
        boolean z = true;
        Looper.setIsSystemServerProcess(true);
        this.mExceptionHandler = new SystemExceptionHandler();
        this.mExceptionHandler.onStart();
        this.mConfigurationManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getConfigurationManager();
        this.mHandler.sendMessage(this.mHandler.obtainMessage(2));
        publishBinderService("system_auto_recover_service", new BinderService(), true);
        publishLocalService(SystemAutoRecoverManagerInternal.class, new LocalService());
        SystemAutoRecoverManager.getInstance();
        this.mWindowManagerInternal = (WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class);
        this.mPowerManagerInternal = (PowerManagerInternal) LocalServices.getService(PowerManagerInternal.class);
        this.mAudioManager = (AudioManager) getContext().getSystemService("audio");
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.PHONE_STATE");
        this.mContext.registerReceiverAsUser(this.mBroadcastReceiver, UserHandle.ALL, intentFilter, null, this.mHandler);
        GameModeObserver gameModeObserver = new GameModeObserver(this.mHandler);
        gameModeObserver.observe();
        NavigationModeObserver navigationModeObserver = new NavigationModeObserver(this.mHandler);
        navigationModeObserver.observe();
        DefaultImeObserver defaultImeObserver = new DefaultImeObserver(this.mHandler);
        defaultImeObserver.observe();
        this.mThreeFingerConfigManager = new ThreeFingerConfigManager(this);
        this.mThreeFingerConfigManager.systemReady();
        this.mForceBackManager = new ForceBackManager(this);
        this.mForceBackManager.systemReady();
        this.mDropBoxManager = (DropBoxManager) getContext().getSystemService("dropbox");
        this.mVivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
        this.mWatchdogHandlerThread = new HandlerThread("check_watchdog", 10);
        this.mWatchdogHandlerThread.start();
        this.mWatchdogHandler = this.mWatchdogHandlerThread.getThreadHandler();
        reportWatchdogTimeoutIfNeeded();
        guaranteeDisplayManager();
        this.mDisplayManager.registerDisplayListener(new DisplayListener(), this.mHandler, 4L);
        this.mNpsStatsCache = new NpsStatsCache(this.mContext);
        try {
            if (!this.mSuppressCheck || Settings.Secure.getInt(this.mContext.getContentResolver(), "user_setup_complete") != 1) {
                z = false;
            }
            this.mSuppressCheck = z;
        } catch (Settings.SettingNotFoundException e) {
            this.mSuppressCheck = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void guaranteeDisplayManager() {
        if (this.mDisplayManager == null) {
            this.mDisplayManager = (DisplayManager) getContext().getSystemService("display");
        }
    }

    public void onUserSwitching(SystemService.TargetUser from, SystemService.TargetUser to) {
        if (!to.isProfile() && !to.isManagedProfile()) {
            this.mCurrentUser = to.getUserIdentifier();
            if (this.mKeyguardEnabled.indexOfKey(this.mCurrentUser) < 0) {
                this.mKeyguardEnabled.put(this.mCurrentUser, !this.mLockUtils.isLockScreenDisabled(this.mCurrentUser));
            }
            this.mSuppressCheck = false;
        }
    }

    final class AutoRecoverPolicyObserver extends ConfigurationObserver {
        AutoRecoverPolicyObserver() {
        }

        public void onConfigChange(String file, String name) {
            VLog.i(SystemAutoRecoverService.TAG, "onConfigChange file:" + file + ",name=" + name);
            if (SystemAutoRecoverService.this.mConfigurationManager == null) {
                VLog.i(SystemAutoRecoverService.TAG, "mConfigurationManager is null");
            } else {
                SystemAutoRecoverService.this.updatePolicyConfig();
            }
        }
    }

    public void setAms(ActivityManagerService activityManagerService) {
        this.mActivityManagerService = activityManagerService;
        this.mPanicChecker = new PanicChecker(this);
        this.mActivityManagerService.mWindowManager.registerPointerEventListener(this.mPanicChecker, 0);
        this.mPanicChecker.setOnSwipeUpListener(new ImportantUserInteractiveListener());
        this.mActivityManagerService.registerVivoProcessObserver(this.mAutoRecoverProcessObserver, 1);
    }

    final class BinderService extends ISystemAutoRecoverManager.Stub {
        BinderService() {
        }

        public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
            if (DumpUtils.checkDumpPermission(SystemAutoRecoverService.this.mContext, SystemAutoRecoverService.TAG, pw)) {
                boolean dumpEnable = SystemProperties.getBoolean(SystemAutoRecoverService.PROP_SARS_DUMP, false);
                if (!dumpEnable) {
                    return;
                }
                if (args != null && args.length > 0) {
                    if ("force_enable".equals(args[0])) {
                        SystemAutoRecoverService.this.forceEnable(true);
                        return;
                    }
                    if ("force_disable".equals(args[0])) {
                        SystemAutoRecoverService.this.forceEnable(false);
                        return;
                    }
                    if ("print_timer_stack".equals(args[0]) && args.length == 5) {
                        SystemAutoRecoverService.this.mCheckThreadPackage = null;
                        SystemAutoRecoverService.this.mThreadsNeedCheck = null;
                        String[] tempThread = null;
                        int i = 1;
                        while (i < args.length) {
                            if (("--package".equals(args[i]) || "-p".equals(args[i]) || "-pkg".equals(args[i])) && SystemAutoRecoverService.this.mCheckThreadPackage == null) {
                                i++;
                                SystemAutoRecoverService.this.mCheckThreadPackage = args[i];
                                if (TextUtils.isEmpty(SystemAutoRecoverService.this.mCheckThreadPackage) || SystemAutoRecoverService.this.mCheckThreadPackage.length() > 60) {
                                    Log.e("TimerTest", "invalid package, return");
                                    SystemAutoRecoverService.this.mCheckThreadPackage = null;
                                    SystemAutoRecoverService.this.mThreadsNeedCheck = null;
                                    return;
                                }
                            } else if (("--thread".equals(args[i]) || VivoMultiLandsConstants.DUMP_TOP_APP_CONFIGS_ARGS.equals(args[i])) && tempThread == null) {
                                i++;
                                String threadString = args[i];
                                if (threadString.length() > 150) {
                                    Log.e("TimerTest", "invalid threads, return");
                                }
                                tempThread = threadString.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                                List<String> finalThreadName = new ArrayList<>(tempThread.length);
                                for (String s : tempThread) {
                                    if (!TextUtils.isEmpty(s)) {
                                        finalThreadName.add(s);
                                    }
                                }
                                if (finalThreadName.size() > 0) {
                                    SystemAutoRecoverService.this.mThreadsNeedCheck = (String[]) finalThreadName.toArray(new String[0]);
                                } else {
                                    SystemAutoRecoverService.this.mCheckThreadPackage = null;
                                    SystemAutoRecoverService.this.mThreadsNeedCheck = null;
                                }
                            }
                            i++;
                        }
                        if (TextUtils.isEmpty(SystemAutoRecoverService.this.mCheckThreadPackage) || SystemAutoRecoverService.this.mCheckThreadPackage == null) {
                            SystemAutoRecoverService.this.mCheckThreadPackage = null;
                            SystemAutoRecoverService.this.mThreadsNeedCheck = null;
                            return;
                        } else {
                            Log.e("TimerTest", "checking package: " + SystemAutoRecoverService.this.mCheckThreadPackage + " threads: " + Arrays.toString(SystemAutoRecoverService.this.mThreadsNeedCheck));
                            return;
                        }
                    }
                    return;
                }
                SystemAutoRecoverService.this.dump("", pw);
            }
        }

        public boolean ignoreExceptionIfNeed(VivoParcelableException exception) {
            return SystemAutoRecoverService.this.mExceptionHandler.matchException(exception.getThrowable());
        }

        public void requestCheckForInputException(IWindow window, boolean isOpaque) {
            if (window != null) {
                if (SystemAutoRecoverService.this.mPowerManagerInternal != null && !SystemAutoRecoverService.this.mPowerManagerInternal.isInteractiveWithProximityState()) {
                    VLog.d(SystemAutoRecoverService.TAG, "Ignore input check when screen off");
                    return;
                }
                if (SystemAutoRecoverService.this.mInputCheckEnabled) {
                    WindowState win = SystemAutoRecoverService.this.mActivityManagerService.mWindowManager.windowForCLienLockForPublic(window);
                    if (VivoPolicyUtil.IS_LOG_OPEN) {
                        VLog.d(SystemAutoRecoverService.TAG, "requestCheckForInputException win = " + win + " isOpaque = " + isOpaque);
                    }
                    if (SystemAutoRecoverService.this.mHandler != null) {
                        Bundle data = new Bundle();
                        data.putBoolean("isOpaque", isOpaque);
                        Message message = SystemAutoRecoverService.this.mHandler.obtainMessage(1);
                        message.obj = win;
                        message.setData(data);
                        SystemAutoRecoverService.this.mHandler.sendMessageAtFrontOfQueue(message);
                    }
                }
            }
        }

        public void reportBackKeyException(IWindow window, int exceptionType) {
            WindowState win;
            long now = SystemClock.elapsedRealtime();
            if (window != null && exceptionType != 0 && now - SystemAutoRecoverService.this.mLastFocusChangeTIme > VivoDisplayFrozenChecker.BACK_KEY_WAIT_FOR_DRAW_TIME_THRESHOLD && (win = SystemAutoRecoverService.this.mActivityManagerService.mWindowManager.windowForCLienLockForPublic(window)) != null) {
                if (win.isActivityTypeHome()) {
                    VLog.d(SystemAutoRecoverService.TAG, "Ignored back key exception for home activity");
                    return;
                }
                if (exceptionType == 2 && SystemAutoRecoverService.this.mShowToastHistory.isWithinMinInterval(win.getOwningPackage())) {
                    VLog.d(SystemAutoRecoverService.TAG, "Ignored back key exception when toast shown in 5 seconds");
                    return;
                }
                VLog.d(SystemAutoRecoverService.TAG, "reportBackKeyException window = " + win + " exceptionType = " + VivoDisplayFrozenChecker.DisplayFrozenStatus.statusToString(exceptionType));
                BackKeyExceptionInfo backKeyExceptionInfo = new BackKeyExceptionInfo();
                backKeyExceptionInfo.setExceptionPackage(win.getOwningPackage());
                backKeyExceptionInfo.setExceptionWindow(win.getAttrs().getTitle().toString());
                backKeyExceptionInfo.setExceptionWindowType(ViewDebug.intToString(WindowManager.LayoutParams.class, "type", win.getAttrs().type));
                backKeyExceptionInfo.setExceptionWindowSize(win.getFrameForPublic().toShortString());
                backKeyExceptionInfo.setReason(BackKeyExceptionInfo.exceptionTypeToReason(exceptionType));
                backKeyExceptionInfo.setNavigationMode(SystemAutoRecoverService.this.mNavigationMode);
                SystemAutoRecoverService.this.sendFwNpsExceptionMsg(backKeyExceptionInfo);
            }
        }

        public void reportImeBackKeyException(String inputMethodId, int exceptionType, String packageName) {
            if (exceptionType == 3 || exceptionType == 4) {
                VLog.d(SystemAutoRecoverService.TAG, "reportImeBackKeyException inputMethodId = " + inputMethodId + " exceptionType = " + VivoDisplayFrozenChecker.DisplayFrozenStatus.statusToString(exceptionType) + " packageName = " + packageName);
                BackKeyExceptionInfo backKeyExceptionInfo = new BackKeyExceptionInfo();
                backKeyExceptionInfo.setExceptionPackage(packageName);
                String reason = null;
                if (exceptionType == 3) {
                    reason = BackKeyExceptionInfo.REASON_IME_CONSUMED;
                } else if (exceptionType == 4) {
                    reason = BackKeyExceptionInfo.REASON_IME_TIMEOUT;
                }
                backKeyExceptionInfo.setReason(reason);
                backKeyExceptionInfo.setExceptionInputMethod(inputMethodId != null ? inputMethodId : SystemAutoRecoverService.this.mDefaultIme);
                backKeyExceptionInfo.setNavigationMode(SystemAutoRecoverService.this.mNavigationMode);
                SystemAutoRecoverService.this.sendFwNpsExceptionMsg(backKeyExceptionInfo);
            }
        }

        public void reportDeadSystemException() {
            int uid = Binder.getCallingUid();
            DeadSystemExceptionInfo deadSystemExceptionInfo = new DeadSystemExceptionInfo(SystemAutoRecoverService.this.mContext);
            deadSystemExceptionInfo.setUid(uid);
            deadSystemExceptionInfo.setRebootingStatus(SystemAutoRecoverService.this.mShuttingDown);
            VLog.d(SystemAutoRecoverService.TAG, "reportDeadSystemException uid = " + uid);
            SystemAutoRecoverService.this.sendFwNpsExceptionMsg(deadSystemExceptionInfo);
        }

        public void reportTransparentWindowExceptionHandled(IWindow window, int seq) {
            VLog.d(SystemAutoRecoverService.TAG, "Transparent window exception handled, exception seq: " + seq);
            SystemAutoRecoverService.this.sendAppHandledException(seq);
        }

        public void reportSystemException(int callingUid, String descriptor, int transactionCode, int oneway, VivoParcelableException exp) {
            SystemExceptionInfo systemExceptionInfo = new SystemExceptionInfo(exp);
            systemExceptionInfo.setDescriptor(descriptor);
            systemExceptionInfo.setTransactionCode(transactionCode);
            systemExceptionInfo.setOneway(oneway);
            PackageManager packageManager = SystemAutoRecoverService.this.mContext.getPackageManager();
            try {
                String pkName = packageManager.getNameForUid(callingUid);
                if (pkName == null) {
                    pkName = String.valueOf(callingUid);
                }
                systemExceptionInfo.setPackageName(pkName);
                VLog.d(SystemAutoRecoverService.TAG, "reportSystemException " + systemExceptionInfo.toString());
            } catch (Exception e) {
                VLog.w(SystemAutoRecoverService.TAG, "getNameForUid " + e.toString());
            }
            SystemAutoRecoverService.this.sendFwNpsExceptionMsg(systemExceptionInfo);
        }

        /* JADX WARN: Multi-variable type inference failed */
        public void onShellCommand(FileDescriptor in, FileDescriptor out, FileDescriptor err, String[] args, ShellCallback callback, ResultReceiver resultReceiver) {
            new SystemAutoRecoverShellCommand(SystemAutoRecoverService.this).exec(this, in, out, err, args, callback, resultReceiver);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void forceEnable(boolean enabled) {
        this.mInputCheckEnabled = enabled;
        this.mFocusChangeCheckEnabled = enabled;
        this.mPunishEnabled = enabled;
        this.mForceStopFreezingEnabled = enabled;
        this.mStartingWindowBackKeyOptEnabled = enabled;
        this.mPunishAll = enabled;
        NoFocusWindowRecord.forceEnabled(enabled);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:35:0x0078  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void forceEnable(java.lang.String r2, boolean r3) {
        /*
            r1 = this;
            int r0 = r2.hashCode()
            switch(r0) {
                case -1409887931: goto L6d;
                case -1378572017: goto L62;
                case -1261111424: goto L57;
                case -1029400407: goto L4c;
                case -977068843: goto L41;
                case -293400624: goto L36;
                case 96673: goto L2b;
                case 492653396: goto L20;
                case 654192958: goto L14;
                case 1087139741: goto L9;
                default: goto L7;
            }
        L7:
            goto L78
        L9:
            java.lang.String r0 = "force-stop-freezing"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 3
            goto L79
        L14:
            java.lang.String r0 = "try_simulate_back_key"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 8
            goto L79
        L20:
            java.lang.String r0 = "nofocus-force-bg-recover"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 6
            goto L79
        L2b:
            java.lang.String r0 = "all"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 9
            goto L79
        L36:
            java.lang.String r0 = "nofocus-force-fg-recover"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 7
            goto L79
        L41:
            java.lang.String r0 = "punish"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 2
            goto L79
        L4c:
            java.lang.String r0 = "punish-all"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 5
            goto L79
        L57:
            java.lang.String r0 = "focus-change-check"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 1
            goto L79
        L62:
            java.lang.String r0 = "starting-window-back-key-opt"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 4
            goto L79
        L6d:
            java.lang.String r0 = "input-check"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 0
            goto L79
        L78:
            r0 = -1
        L79:
            switch(r0) {
                case 0: goto L98;
                case 1: goto L95;
                case 2: goto L92;
                case 3: goto L8f;
                case 4: goto L8c;
                case 5: goto L89;
                case 6: goto L85;
                case 7: goto L85;
                case 8: goto L81;
                case 9: goto L7d;
                default: goto L7c;
            }
        L7c:
            goto L9b
        L7d:
            r1.forceEnable(r3)
            goto L9b
        L81:
            com.vivo.services.autorecover.InvalidWindowRecord.forceEnabled(r2, r3)
            goto L9b
        L85:
            com.vivo.services.autorecover.NoFocusWindowRecord.forceEnabled(r2, r3)
            goto L9b
        L89:
            r1.mPunishAll = r3
            goto L9b
        L8c:
            r1.mStartingWindowBackKeyOptEnabled = r3
            goto L9b
        L8f:
            r1.mForceStopFreezingEnabled = r3
            goto L9b
        L92:
            r1.mPunishEnabled = r3
            goto L9b
        L95:
            r1.mFocusChangeCheckEnabled = r3
            goto L9b
        L98:
            r1.mInputCheckEnabled = r3
        L9b:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.autorecover.SystemAutoRecoverService.forceEnable(java.lang.String, boolean):void");
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:11:0x001e  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void setParam(java.lang.String r2, java.lang.String r3) {
        /*
            r1 = this;
            int r0 = r2.hashCode()
            switch(r0) {
                case -293400624: goto L13;
                case 492653396: goto L8;
                default: goto L7;
            }
        L7:
            goto L1e
        L8:
            java.lang.String r0 = "nofocus-force-bg-recover"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 0
            goto L1f
        L13:
            java.lang.String r0 = "nofocus-force-fg-recover"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 1
            goto L1f
        L1e:
            r0 = -1
        L1f:
            switch(r0) {
                case 0: goto L23;
                case 1: goto L23;
                default: goto L22;
            }
        L22:
            goto L26
        L23:
            com.vivo.services.autorecover.NoFocusWindowRecord.setParam(r2, r3)
        L26:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.autorecover.SystemAutoRecoverService.setParam(java.lang.String, java.lang.String):void");
    }

    boolean isInputCheckEnabled() {
        return this.mInputCheckEnabled;
    }

    boolean isFocusChangeCheckEnabled() {
        return this.mFocusChangeCheckEnabled;
    }

    boolean isPunishEnabled() {
        return this.mPunishEnabled;
    }

    Display getDisplay(int displayId) {
        guaranteeDisplayManager();
        return this.mDisplayManager.getDisplay(displayId);
    }

    void getStableInsets(int displayId, Rect outInsets) throws RemoteException {
        this.mActivityManagerService.mWindowManager.getOverrideConfigInset(displayId, outInsets);
    }

    boolean isUserAMonkey() {
        return this.mUserIsMonkey || (this.mHasActivityController && this.mActivityControllerIsMonkey);
    }

    boolean isPasswordMode() {
        return this.mPasswordMode;
    }

    boolean isIncall() {
        int audioMode;
        return this.mInCallStateOffHook || (audioMode = this.mAudioManager.getMode()) == 2 || audioMode == 3;
    }

    boolean isGameMode() {
        return this.mIsGameMode;
    }

    void reportException(InvalidWindowRecord exception, int delay) {
        VLog.d(TAG, "reportException :" + exception + " delay = " + delay);
        this.mHandler.removeCallbacksAndMessages(exception);
        Message message = Message.obtain(this.mHandler, 6, exception);
        Bundle data = new Bundle();
        boolean shouldForceRecover = (delay == 0 || (exception.recoverWay() & 8) == 0) ? false : true;
        data.putBoolean("shouldForceRecover", shouldForceRecover);
        message.setData(data);
        this.mHandler.sendMessageDelayed(message, sReportImmediately ? 0L : delay);
        synchronized (this.mPendingReportExceptions) {
            this.mPendingReportExceptions.add(exception);
        }
    }

    WindowState getInputMethodWindow() {
        return this.mActivityManagerService.mWindowManager.getInputMethodWindow();
    }

    boolean inConfigList(String reason, String packageName, String componentName) {
        String reasonLowerCase = reason.toLowerCase();
        synchronized (this.mDynamicConfigItemList) {
            boolean recoverSwitchOn = this.mPunishAll || VALUE_SWITCH_ON.equals(this.mSwitchList.getValue(reasonLowerCase));
            if (recoverSwitchOn) {
                return inPunishList(this.mDynamicConfigItemList.get(new StringBuilder().append(reasonLowerCase).append(TAG_WHITE_POLICY).toString()), packageName, componentName) ? false : true;
            }
            return inPunishList(this.mDynamicConfigItemList.get(reasonLowerCase + TAG_BLACK_POLICY), packageName, componentName);
        }
    }

    ScreenCapture.ScreenshotHardwareBuffer captureLayers(SurfaceControl layer, Rect sourceCrop, float frameScale) {
        return this.mActivityManagerService.mWindowManager.captureLayers(layer, sourceCrop, frameScale);
    }

    void addToDropBox(String tag, String data) {
        this.mDropBoxManager.addText(tag, data);
    }

    void appendCurrentCpuState(StringBuilder sb) {
        this.mActivityManagerService.appendCurrentCpuState(sb);
    }

    void runShellCommand(String cmd) {
        try {
            this.mVivoDmSrvProxy.runShell(cmd);
        } catch (Exception e) {
            VLog.d(TAG, "runShellCommand cause exception: " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    final class LocalService extends SystemAutoRecoverManagerInternal {
        private LocalService() {
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void setFocusedWindow(int displayId, WindowState oldFocus, WindowState newFocus) {
            SystemAutoRecoverService.this.setFocusedWindow(displayId, oldFocus, newFocus);
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void setFocusedApps(int displayId, ActivityRecord oldFocus, ActivityRecord newFocus) {
            SystemAutoRecoverService.this.setFocusedApps(displayId, oldFocus, newFocus);
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public boolean forceStopFreezingEnabled() {
            return SystemAutoRecoverService.this.mForceStopFreezingEnabled;
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void reportImportantKey(KeyEvent keyevent, KeyInterceptionInfo keyInterceptionInfo) {
            int keycode = keyevent.getKeyCode();
            if (4 == keycode) {
                SystemAutoRecoverService.this.handleBackKey(keyevent, keyInterceptionInfo);
            }
            if (SystemAutoRecoverService.this.mSimulatedBackKey && 4 == keycode) {
                VLog.d(SystemAutoRecoverService.TAG, "back key was simulate by us, ignore counting");
                SystemAutoRecoverService.this.mSimulatedBackKey = false;
            } else if (SystemAutoRecoverService.this.mPanicChecker != null) {
                SystemAutoRecoverService.this.mPanicChecker.reportImportantKey(keyevent);
            }
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void setUserIsMonkey(boolean userIsMonkey) {
            SystemAutoRecoverService.this.mUserIsMonkey = userIsMonkey;
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void setActivityController(IActivityController controller, boolean imAMonkey) {
            SystemAutoRecoverService.this.mHasActivityController = controller != null;
            SystemAutoRecoverService.this.mActivityControllerIsMonkey = imAMonkey;
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void notifyAppDied(String processName, int pid, int reason, String description, int user) {
            if (VivoPolicyUtil.IS_LOG_OPEN) {
                VLog.d(SystemAutoRecoverService.TAG, processName + "(" + pid + ") died because of " + ExceptionInfo.diedReasonCodeToString(reason) + (description != null ? ", description: " + description : ""));
            }
            SystemAutoRecoverService.this.markExceptionRecoveredFromAppDied(pid, reason);
            if ("com.android.systemui".equals(processName) && SystemAutoRecoverService.this.mKeyguardEnabled.get(SystemAutoRecoverService.this.mCurrentUser, false) && user == 0) {
                SystemAutoRecoverService.this.mHandler.removeMessages(4);
                SystemAutoRecoverService.this.mSuppressCheck = true;
            }
            if (SystemAutoRecoverService.this.mPanicChecker != null && reason == 10 && SystemAutoRecoverService.this.killedByManual(description)) {
                SystemAutoRecoverService.this.mPanicChecker.reportManualKilled(pid, processName, description);
            }
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void notifyShutDown() {
            SystemAutoRecoverService.this.mShuttingDown = true;
            SystemAutoRecoverService.this.mHandler.removeMessages(4);
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public boolean shouldDisablePilferPointers(String opPackageName) {
            return SystemAutoRecoverService.this.mThreeFingerConfigManager.shouldDisablePilferPointers(opPackageName, (WindowState) SystemAutoRecoverService.this.mFocusedWindows.get(0));
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void notifyPasswordMode(boolean isPasswordMode) {
            if (VivoPolicyUtil.IS_LOG_OPEN) {
                VLog.d(SystemAutoRecoverService.TAG, "notifyPasswordMode password mode = " + isPasswordMode);
            }
            SystemAutoRecoverService.this.mPasswordMode = isPasswordMode;
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void onScreenTurnOff() {
            if (VivoPolicyUtil.IS_LOG_OPEN) {
                VLog.d(SystemAutoRecoverService.TAG, "onScreenTurnOff");
            }
            SystemAutoRecoverService.this.markExceptionRecoveredFromScreenOff();
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void postRebootDelayed(long delayMillis, final boolean isInTest) {
            VLog.d(SystemAutoRecoverService.TAG, "postRebootDelayed, delayMillis:" + delayMillis + ", isInTest:" + isInTest);
            SystemAutoRecoverService.this.mWatchdogHandler.removeCallbacksAndMessages(null);
            long delayRebootSystem = VivoBackupCommonUtil.RETRY_BIND_INTERVAL + delayMillis;
            SystemAutoRecoverService.this.mWatchdogHandler.postDelayed(new Runnable() { // from class: com.vivo.services.autorecover.SystemAutoRecoverService$LocalService$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$postRebootDelayed$1(isInTest);
                }
            }, delayMillis);
            SystemAutoRecoverService.this.mWatchdogHandler.postDelayed(new Runnable() { // from class: com.vivo.services.autorecover.SystemAutoRecoverService$LocalService$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$postRebootDelayed$2();
                }
            }, delayRebootSystem);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$postRebootDelayed$1(final boolean isInTest) {
            new Thread(new Runnable() { // from class: com.vivo.services.autorecover.SystemAutoRecoverService$LocalService$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$postRebootDelayed$0(isInTest);
                }
            }).start();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$postRebootDelayed$0(boolean isInTest) {
            int status = isInTest ? 2 : 1;
            setRebootStatus(status);
            SystemProperties.set(SystemAutoRecoverService.PERSIST_VIVO_REBOOT_WATCHDOG, Integer.toString(SystemAutoRecoverService.this.mRebootStatus));
            VLog.d(SystemAutoRecoverService.TAG, "set property to:" + SystemAutoRecoverService.this.mRebootStatus);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$postRebootDelayed$2() {
            SystemAutoRecoverService.this.rebootSystem("SWT happened and watchdog took too long");
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void cancelReboot(String reason) {
            VLog.i(SystemAutoRecoverService.TAG, "cancelReboot, reason:" + reason);
            SystemAutoRecoverService.this.mWatchdogHandler.removeCallbacksAndMessages(null);
            SystemAutoRecoverService.this.mRebootStatus = 0;
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void setRebootStatus(int status) {
            VLog.i(SystemAutoRecoverService.TAG, "setRebootStatus:" + status);
            if (status == 0) {
                SystemAutoRecoverService.this.mRebootStatus = 0;
            } else {
                SystemAutoRecoverService.this.mRebootStatus |= status;
            }
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void reportBackKeyTimeout(String packageName, String windowName) {
            if (VivoPolicyUtil.IS_LOG_OPEN) {
                VLog.d(SystemAutoRecoverService.TAG, "reportBackKeyTimeout packageName = " + packageName + " windowName = " + windowName);
            }
            BackKeyExceptionInfo backKeyExceptionInfo = new BackKeyExceptionInfo();
            backKeyExceptionInfo.setExceptionPackage(packageName);
            String[] windowNameSeparated = windowName.split(" ");
            backKeyExceptionInfo.setExceptionWindow(windowNameSeparated.length > 1 ? windowNameSeparated[1] : windowName);
            backKeyExceptionInfo.setReason(BackKeyExceptionInfo.REASON_APP_PROCESS_TIMEOUT);
            backKeyExceptionInfo.setNavigationMode(SystemAutoRecoverService.this.mNavigationMode);
            SystemAutoRecoverService.this.sendFwNpsExceptionMsg(backKeyExceptionInfo);
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public boolean needToCheckHomeActivity() {
            return SystemAutoRecoverService.this.mHandler.hasMessages(11);
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void reportHomeActivityVisibleAndOnTop(ActivityRecord homeActivity) {
            SystemAutoRecoverService.this.mHandler.removeMessages(11);
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void reportAppStartDelay(int displayId, String componentName) {
            SystemAutoRecoverService.this.reportAppStartDelay(displayId, componentName);
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void scheduleFwNpsInfo(FwNpsStatsInfo fwNpsStatsInfo) {
            SystemAutoRecoverService.this.sendFwNpsExceptionMsg(fwNpsStatsInfo);
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void scheduleFwNpsMetrics(ArrayList<FwNpsMetricsInfo> metrics) {
            SystemAutoRecoverService.this.mergeStats(metrics);
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void reportActivityBgstart(String bringUpPackage, String launchPackage, String launchComponent, String topComponent, String launchIntent, boolean screenStatus, boolean isPendingintent, String allowedBgActivityReason) {
            SystemAutoRecoverService.this.reportActivityBgstart(bringUpPackage, launchPackage, launchComponent, topComponent, launchIntent, screenStatus, isPendingintent, allowedBgActivityReason);
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void setFocusedDisplay(int displayId) {
            SystemAutoRecoverService.this.mFocusedDisplay = displayId;
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void showToast(String packageName) {
            SystemAutoRecoverService.this.mShowToastHistory.noteEvent(packageName);
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public String[] getCheckedThreads(String packageName) {
            if (TextUtils.equals(packageName, SystemAutoRecoverService.this.mCheckThreadPackage)) {
                return SystemAutoRecoverService.this.mThreadsNeedCheck;
            }
            return null;
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void onKeyguardStateChanged(boolean shown) {
            SystemAutoRecoverService.this.mKeyguardShowing = shown;
        }

        @Override // com.vivo.services.autorecover.SystemAutoRecoverManagerInternal
        public void notifyLockscreenState(boolean disabled, int userId) {
            SystemAutoRecoverService.this.mKeyguardEnabled.put(userId, !disabled);
            if (userId == SystemAutoRecoverService.this.mCurrentUser) {
                SystemAutoRecoverService.this.mSuppressCheck = SystemAutoRecoverService.this.mSuppressCheck && !disabled;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void rebootSystem(String reason) {
        VLog.e(TAG, "Rebooting system, reason:" + reason);
        Process.killProcess(Process.myPid());
        System.exit(10);
    }

    private void reportWatchdogReboot(int isRebootByWatchdog) {
        VLog.d(TAG, "report begin");
        try {
            WatchdogHungInfo whi = new WatchdogHungInfo();
            boolean z = true;
            if ((isRebootByWatchdog & 2) <= 1) {
                z = false;
            }
            boolean isInTest = z;
            whi.setAutoTestStatus(isInTest);
            whi.setReason(String.valueOf(isRebootByWatchdog));
            VLog.d(TAG, "sendData begin");
            whi.report();
            VLog.d(TAG, "sendData end");
        } catch (Exception e) {
            VLog.e(TAG, "report failed", e);
        }
        VLog.d(TAG, "report end");
    }

    private boolean isWatchdogTimeout(int status) {
        return (status & 1) > 0 || (status & 2) > 0;
    }

    private void reportWatchdogTimeoutIfNeeded() {
        final int status = SystemProperties.getInt(PERSIST_VIVO_REBOOT_WATCHDOG, 0);
        VLog.i(TAG, "Watchdog timeout status:" + status);
        if (isWatchdogTimeout(status)) {
            this.mWatchdogHandler.removeCallbacksAndMessages(null);
            this.mWatchdogHandler.postDelayed(new Runnable() { // from class: com.vivo.services.autorecover.SystemAutoRecoverService$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$reportWatchdogTimeoutIfNeeded$0(status);
                }
            }, REPORT_DELAY);
        } else if (status > 0) {
            SystemProperties.set(PERSIST_VIVO_REBOOT_WATCHDOG, Integer.toString(0));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$reportWatchdogTimeoutIfNeeded$0(int status) {
        reportWatchdogReboot(status);
        SystemProperties.set(PERSIST_VIVO_REBOOT_WATCHDOG, Integer.toString(0));
    }

    public void reportAppStartDelay(int displayId, String componentName) {
        if (this.mPowerManagerInternal != null && !this.mPowerManagerInternal.isInteractiveWithProximityState()) {
            return;
        }
        AppLauncherTimeoutExceptionInfo ateInfo = new AppLauncherTimeoutExceptionInfo();
        ateInfo.setDelayTime(VivoNetEvolve.RETRY_INTERVAL_UNIT);
        ateInfo.setExceptionActivity(componentName);
        ateInfo.report();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean killedByManual(String description) {
        return !TextUtils.isEmpty(description) && (description.contains("stop by com.bbk.launcher2") || description.contains("remove task") || description.contains("stop by com.android.settings") || description.contains("stop by com.android.launcher3"));
    }

    public void reportActivityBgstart(String bringUpPackage, String launchPackage, String launchComponent, String topComponent, String launchIntent, boolean screenStatus, boolean isPendingintent, String allowedBgActivityReason) {
        BgLaunchExceptionInfo bgLaunchExceptionInfo = new BgLaunchExceptionInfo();
        bgLaunchExceptionInfo.setBringUpPackage(bringUpPackage);
        bgLaunchExceptionInfo.setLaunchPackage(launchPackage);
        bgLaunchExceptionInfo.setLaunchIntent(launchIntent);
        bgLaunchExceptionInfo.setLaunchComponent(launchComponent);
        bgLaunchExceptionInfo.setTopComponent(topComponent);
        bgLaunchExceptionInfo.setScreenStatus(screenStatus);
        bgLaunchExceptionInfo.setPendingIntentStatus(isPendingintent);
        bgLaunchExceptionInfo.setReason(allowedBgActivityReason);
        bgLaunchExceptionInfo.report();
    }

    private class InvalidWindowWatcherHandler extends Handler {
        InvalidWindowWatcherHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            switch (msg.what) {
                case 1:
                    Bundle data = msg.getData();
                    WindowState win = (WindowState) msg.obj;
                    boolean isOpaque = data.getBoolean("isOpaque");
                    try {
                        SystemAutoRecoverService.this.checkInputExceptionInternal(win, isOpaque);
                        return;
                    } catch (Exception e) {
                        VLog.d(SystemAutoRecoverService.TAG, "checkInputExceptionInternal cause exception: " + e);
                        return;
                    }
                case 2:
                    SystemAutoRecoverService.this.checkIfNeedToCreatePolicyConfigFile();
                    SystemAutoRecoverService.this.updatePolicyConfig();
                    SystemAutoRecoverService.this.registerPolicyConfigCallback();
                    return;
                case 3:
                default:
                    return;
                case 4:
                    SystemAutoRecoverService.this.punishForNoFocusedWindowTimeOut(msg.arg1, (NoFocusWindowCheckRequest) msg.obj);
                    return;
                case 5:
                    InvalidWindowRecord invalidWindowRecord = (InvalidWindowRecord) msg.obj;
                    invalidWindowRecord.checkException();
                    return;
                case 6:
                    InvalidWindowRecord exception = (InvalidWindowRecord) msg.obj;
                    Bundle data2 = msg.getData();
                    boolean shouldForceRecover = data2.getBoolean("shouldForceRecover");
                    if (shouldForceRecover && exception.canRecover(true, false, 8, SystemClock.elapsedRealtime())) {
                        VLog.d(SystemAutoRecoverService.TAG, "Going to recover exception due to time out : " + exception);
                        exception.recover(false);
                    }
                    if (!exception.needReconfirm()) {
                        exception.report();
                    }
                    synchronized (SystemAutoRecoverService.this.mPendingReportExceptions) {
                        SystemAutoRecoverService.this.mPendingReportExceptions.remove(exception);
                    }
                    return;
                case 7:
                    InvalidWindowRecord exception2 = (InvalidWindowRecord) msg.obj;
                    Bundle data3 = msg.getData();
                    boolean background = data3.getBoolean("isBackground");
                    exception2.recover(background);
                    exception2.report();
                    synchronized (SystemAutoRecoverService.this.mPendingReportExceptions) {
                        SystemAutoRecoverService.this.mPendingReportExceptions.remove(exception2);
                    }
                    return;
                case 8:
                    PanicChecker.ImportantUserInteractive importantUserInteractive = (PanicChecker.ImportantUserInteractive) msg.obj;
                    SystemAutoRecoverService.this.markImportantInteractive(importantUserInteractive);
                    return;
                case 9:
                    FwNpsStatsInfo fwNpsStatsInfo = (FwNpsStatsInfo) msg.obj;
                    fwNpsStatsInfo.onReportedAction();
                    SystemAutoRecoverService.this.dealWithExceptionInfo(fwNpsStatsInfo);
                    return;
                case 10:
                    SystemAutoRecoverService.this.mNpsStatsCache.reportException();
                    if (!SystemAutoRecoverService.this.mNpsStatsCache.isExceptionsEmpty()) {
                        SystemAutoRecoverService.this.scheduleReportNpsException();
                        return;
                    }
                    return;
                case 11:
                    HomeExceptionInfo homeKeyException = (HomeExceptionInfo) msg.obj;
                    SystemAutoRecoverService.this.dealWithExceptionInfo(homeKeyException);
                    return;
                case 12:
                    int seq = msg.arg1;
                    SystemAutoRecoverService.this.markExceptionRecoveredByAppHandled(seq);
                    return;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerPolicyConfigCallback() {
        this.mConfigurationManager.registerObserver(this.mWhiteList, new AutoRecoverPolicyObserver());
        this.mConfigurationManager.registerObserver(this.mSwitchList, new AutoRecoverPolicyObserver());
        this.mConfigurationManager.registerObserver(this.mBlackList, new AutoRecoverPolicyObserver());
        this.mConfigurationManager.registerObserver(this.mExceptionHandler.getCurrentList(), new AutoRecoverPolicyObserver());
        this.mConfigurationManager.registerObserver(this.mBlackWindowCheckFromNoFocusTimeDetailPolicy, new AutoRecoverPolicyObserver());
        this.mConfigurationManager.registerObserver(this.mDebugPolicy, new AutoRecoverPolicyObserver());
        registerDynamicConfigCallback();
    }

    private void registerDynamicConfigCallback() {
        for (Map.Entry<String, ContentValuesList> entry : this.mDynamicConfigMap.entrySet()) {
            this.mConfigurationManager.registerObserver(entry.getValue(), new AutoRecoverPolicyObserver());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkIfNeedToCreatePolicyConfigFile() {
        File dynamicConfigFile = new File(DYNAMIC_CONFIG_FILE);
        boolean dynamicFileExist = dynamicConfigFile.exists() && dynamicConfigFile.isFile() && dynamicConfigFile.canRead() && dynamicConfigFile.length() > 10;
        if (!dynamicFileExist) {
            File preloadConfigFile = new File(PRELOAD_CONFIG_FILE);
            boolean preloadFileExist = preloadConfigFile.exists();
            VLog.d(TAG, "preloadFileExist = " + preloadFileExist + " dynamicFileExist = " + dynamicFileExist);
            if (preloadFileExist) {
                try {
                    VLog.d(TAG, "Copying preload config");
                    FileUtils.copy(preloadConfigFile, dynamicConfigFile);
                } catch (IOException e) {
                    VLog.d(TAG, "Copying preload config cause exception : " + e);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePolicyConfig() {
        this.mSwitchList = this.mConfigurationManager.getContentValuesList(DYNAMIC_CONFIG_FILE, TAG_SWITCH_LIST);
        this.mWhiteList = this.mConfigurationManager.getContentValuesList(DYNAMIC_CONFIG_FILE, TAG_WHITE_LIST);
        this.mBlackList = this.mConfigurationManager.getContentValuesList(DYNAMIC_CONFIG_FILE, TAG_BLACK_LIST);
        this.mBlackWindowCheckFromNoFocusTimeDetailPolicy = this.mConfigurationManager.getContentValuesList(DYNAMIC_CONFIG_FILE, "black_window_check_from_no_focus_time_out_policy");
        if (this.mBlackWindowCheckFromNoFocusTimeDetailPolicy == null) {
            this.mBlackList = new ContentValuesList("black_window_check_from_no_focus_time_out_policy", DYNAMIC_CONFIG_FILE, true);
        }
        NoFocusWindowRecord.setConfig(this.mBlackWindowCheckFromNoFocusTimeDetailPolicy);
        if (this.mSwitchList == null) {
            this.mSwitchList = new ContentValuesList(TAG_SWITCH_LIST, DYNAMIC_CONFIG_FILE, true);
        }
        if (this.mWhiteList == null) {
            this.mWhiteList = new ContentValuesList(TAG_WHITE_LIST, DYNAMIC_CONFIG_FILE, true);
        }
        if (this.mBlackList == null) {
            this.mBlackList = new ContentValuesList(TAG_BLACK_LIST, DYNAMIC_CONFIG_FILE, true);
        }
        this.mDebugPolicy = this.mConfigurationManager.getContentValuesList(DYNAMIC_CONFIG_FILE, "debug_policy");
        InvalidWindowRecord.setDebugConfig(this.mDebugPolicy);
        InvalidWindowRecord.setRecoverConfig(this.mSwitchList);
        this.mInputCheckEnabled = "true".equals(FtFeature.getFeatureAttribute("vivo.opt.atypicalhang", "check_input", "true")) && VALUE_SWITCH_ON.equals(this.mSwitchList.getValue(TAG_SWITCH_INPUT_CHECK));
        this.mPunishEnabled = VALUE_SWITCH_ON.equals(this.mSwitchList.getValue(TAG_SWITCH_PUNISH));
        this.mForceStopFreezingEnabled = FtFeature.isFeatureSupport("vivo.software.forcestopfreezing") && !VALUE_SWITCH_OFF.equals(this.mSwitchList.getValue(TAG_SWITCH_FORCE_STOP_FREEZING));
        this.mStartingWindowBackKeyOptEnabled = (bEnableSystemReverse || !FtFeature.isFeatureSupport("vivo.software.startingwindowbackkeyopt") || VALUE_SWITCH_OFF.equals(this.mSwitchList.getValue(TAG_SWITCH_STARTING_WINDOW_BACK_KEY_OPT))) ? false : true;
        this.mFocusChangeCheckEnabled = "true".equals(FtFeature.getFeatureAttribute("vivo.opt.atypicalhang", "check_focus_change", "false")) && !VALUE_SWITCH_OFF.equals(this.mSwitchList.getValue(TAG_SWITCH_FOCUS_CHANGE_CHECK));
        ArrayList<WindowItem> tempWhiteList = buildList(this.mWhiteList);
        if (tempWhiteList != null) {
            synchronized (this.mTransparentWindowWhiteList) {
                this.mTransparentWindowWhiteList.clear();
                this.mTransparentWindowWhiteList.addAll(tempWhiteList);
            }
        }
        ArrayList<WindowItem> tempBlackList = buildList(this.mBlackList);
        if (tempBlackList != null) {
            synchronized (this.mTransparentWindowBlackList) {
                this.mTransparentWindowBlackList.clear();
                this.mTransparentWindowBlackList.addAll(tempBlackList);
            }
        }
        updateDynamicConfig();
        this.mExceptionHandler.updateExceptionMatcher(this.mConfigurationManager.getContentValuesList(DYNAMIC_CONFIG_FILE, POLICY_EXCEPTION_CATCHER));
    }

    private void updateDynamicConfig() {
        synchronized (this.mDynamicConfigItemList) {
            for (String policyName : TAG_DYNAMIC_POLICY_NAME) {
                for (String policyType : TAG_POLICY_TYPE_NAME) {
                    String name = policyName + policyType;
                    ContentValuesList contentValuesList = this.mConfigurationManager.getContentValuesList(DYNAMIC_CONFIG_FILE, name);
                    VLog.d(TAG, "getContentValuesList contentValuesList = " + contentValuesList);
                    this.mDynamicConfigMap.put(name, contentValuesList);
                    ArrayList<WindowItem> policyItemList = buildList(contentValuesList);
                    this.mDynamicConfigItemList.put(name, policyItemList);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkInputExceptionInternal(WindowState win, boolean isOpaque) {
        InvalidWindowRecord record = null;
        synchronized (this.mPendingReportExceptions) {
            Iterator<InvalidWindowRecord> it = this.mPendingReportExceptions.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                InvalidWindowRecord invalidWindowRecord = it.next();
                if (invalidWindowRecord.mWin == win && invalidWindowRecord.getCheckingSource() == 1) {
                    record = invalidWindowRecord;
                    VLog.d(TAG, "check display frozen one more time: " + record);
                    break;
                }
            }
        }
        if (record != null) {
            record.checkException();
            return;
        }
        InvalidWindowRecord record2 = new InvalidSizeWindowRecord(this, win, 1);
        if (!record2.checkException()) {
            InvalidWindowRecord record3 = new InvalidColorSpaceWindowRecord(this, win, 1, isOpaque);
            record3.checkException();
        }
    }

    private void requestCheckForFocusChanged(WindowState win) {
        if (this.mFocusChangeCheckEnabled) {
            this.mHandler.removeMessages(5);
            if (win != null) {
                InvalidWindowRecord invalidWindowRecord = new InvalidSizeWindowRecord(this, win, 3);
                if (VivoPolicyUtil.IS_LOG_OPEN) {
                    VLog.d(TAG, "requestCheckForFocusChanged win = " + invalidWindowRecord.mWin + " isOpaque = " + invalidWindowRecord.mIsOpaque + " scene = " + invalidWindowRecord.mScene);
                }
                if (this.mHandler != null) {
                    Message message = this.mHandler.obtainMessage(5);
                    message.obj = invalidWindowRecord;
                    this.mHandler.sendMessageDelayed(message, 3000L);
                }
            }
        }
    }

    private void checkNoFocusedWindow(int displayId, WindowState windowState, WindowState oldFocus) {
        this.mHandler.removeMessages(4);
        if (windowState != null || this.mShuttingDown || this.mPowerManagerInternal == null || !this.mPowerManagerInternal.isInteractiveWithProximityState() || VivoCastUtils.isCarDisplayRunning()) {
            return;
        }
        if (!this.mSuppressCheck || !this.mKeyguardEnabled.get(this.mCurrentUser, false)) {
            Message message = this.mHandler.obtainMessage(4);
            NoFocusWindowCheckRequest request = new NoFocusWindowCheckRequest();
            synchronized (this.mLock) {
                request.currentFocusedApp = this.mFocusedApps.get(displayId);
                request.currentFocusedAppTs = this.mFocusedAppsSwitchTs.get(displayId).longValue();
                request.currentResumedApp = this.mCurrentForegroundPackage;
                request.lastFocusedWindowPackage = oldFocus.getOwningPackage();
            }
            message.obj = request;
            message.arg1 = displayId;
            this.mHandler.sendMessageDelayed(message, sNoFocusedWindowCheckDelay);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void punishForNoFocusedWindowTimeOut(int displayId, NoFocusWindowCheckRequest request) {
        ActivityRecord focusedApp;
        Long switchTs;
        String suspects;
        if ((this.mPowerManagerInternal != null && !this.mPowerManagerInternal.isInteractiveWithProximityState()) || displayId != this.mFocusedDisplay) {
            return;
        }
        synchronized (this.mLock) {
            focusedApp = this.mFocusedApps.get(displayId);
            switchTs = this.mFocusedAppsSwitchTs.get(displayId);
        }
        if (focusedApp != null && focusedApp.getApp() != null) {
            boolean isFocusedLauncherNotResumed = isFocusedLauncherNotResumed(focusedApp, null, this.mCurrentForegroundPackage, request);
            boolean isFocusedOnAnotherAppShortly = isFocusedOnAnotherAppShortly(request, focusedApp, switchTs);
            if (!isFocusedLauncherNotResumed && !isFocusedOnAnotherAppShortly) {
                suspects = null;
            } else {
                String suspects2 = request.currentResumedApp;
                suspects = suspects2;
            }
            InvalidWindowRecord invalidWindowRecord = new NoFocusWindowRecord(this, 4, true, focusedApp, displayId, this.mKeyguardShowing, suspects);
            invalidWindowRecord.checkException();
        }
    }

    private boolean isFocusedLauncherNotResumed(ActivityRecord currentFocused, ActivityRecord lastFocused, String resumedPackage, NoFocusWindowCheckRequest request) {
        return currentFocused != null && !TextUtils.equals(currentFocused.packageName, resumedPackage) && isLauncher(currentFocused.packageName) && isLauncher(request.lastFocusedWindowPackage);
    }

    private boolean isFocusedOnAnotherAppShortly(NoFocusWindowCheckRequest request, ActivityRecord focusedApp, Long switchTs) {
        if (focusedApp == null || request.currentFocusedApp == null || TextUtils.equals(focusedApp.packageName, request.currentFocusedApp.packageName) || !isLauncher(focusedApp.packageName)) {
            return false;
        }
        long currentTime = SystemClock.elapsedRealtime();
        if (currentTime - switchTs.longValue() >= 1000) {
            return false;
        }
        return true;
    }

    private boolean isLauncher(String pkg) {
        return TextUtils.equals(pkg, "com.bbk.launcher2") || TextUtils.equals(pkg, "com.android.launcher3");
    }

    public void setFocusedWindow(int displayId, WindowState oldFocus, WindowState newFocus) {
        this.mLastFocusChangeTIme = SystemClock.elapsedRealtime();
        synchronized (this.mLock) {
            this.mFocusedWindows.put(displayId, newFocus);
        }
        if (newFocus != null && newFocus.getOwningPackage().equals("com.android.systemui") && this.mSuppressCheck) {
            this.mSuppressCheck = false;
        }
        requestCheckForFocusChanged(newFocus);
        checkNoFocusedWindow(displayId, newFocus, oldFocus);
        markExceptionRecoveredFromFocusChanged(oldFocus, newFocus);
    }

    public void setFocusedApps(int displayId, ActivityRecord oldFocus, ActivityRecord newFocus) {
        synchronized (this.mLock) {
            this.mFocusedApps.put(displayId, newFocus);
            this.mFocusedAppsSwitchTs.put(displayId, Long.valueOf(SystemClock.elapsedRealtime()));
        }
    }

    void finishActivity(IBinder token, String reason) {
        boolean finished = this.mActivityManagerService.finishActivity(token, 0, (Intent) null, 0);
        VLog.d(TAG, (finished ? "Success" : "Failed") + " to finish invalid activity: " + token + " because of " + reason);
    }

    void forceStopPackage(String packageName, int userId, String reason) {
        VLog.d(TAG, "stopApp: " + packageName + " userId: " + userId + " because of " + reason);
        if (this.mActivityManagerInternal == null) {
            this.mActivityManagerInternal = (ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class);
        }
        if (this.mActivityManagerInternal != null) {
            this.mActivityManagerInternal.stopAppForUser(packageName, userId);
        }
    }

    void killProcess(WindowState state, String reason) {
        if (this.mActivityManagerInternal == null) {
            this.mActivityManagerInternal = (ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class);
        }
        if (this.mActivityManagerInternal != null) {
            this.mActivityManagerInternal.killProcess(this.mActivityManagerService.getProcNameByPid(state.mVivoWindowState.getCurrentSessionPid()), state.mVivoWindowState.getOwningUidForPublic(), reason);
        }
    }

    public boolean isSystemApp(int uid) {
        PackageManager pm = this.mContext.getPackageManager();
        return pm.isSystemApp(UserHandle.getAppId(uid));
    }

    public boolean isPackageForeground(String pkg) {
        boolean zEquals;
        synchronized (this.mLock) {
            zEquals = TextUtils.equals(this.mCurrentForegroundPackage, pkg);
        }
        return zEquals;
    }

    void goHome() {
        Intent intent = new Intent("android.intent.action.MAIN", (Uri) null);
        intent.addCategory("android.intent.category.HOME");
        intent.addFlags(270532608);
        if (isUserSetupComplete()) {
            VLog.d(TAG, "Force go home due to back key trigger when starting window shown!");
            this.mContext.startActivityAsUser(intent, UserHandle.CURRENT);
        } else {
            VLog.i(TAG, "Not starting activity because user setup is in progress: " + intent);
        }
    }

    void sendBackKey(int displayId) {
        long now = SystemClock.uptimeMillis();
        KeyEvent event = new KeyEvent(now, now, 0, 4, 0, 0, -1, 0, 0, 257);
        event.setDisplayId(displayId);
        InputManager.getInstance().injectInputEvent(event, 0);
        InputManager.getInstance().injectInputEvent(KeyEvent.changeAction(event, 1), 0);
        this.mSimulatedBackKey = true;
    }

    private boolean isUserSetupComplete() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "user_setup_complete", 0, -2) != 0;
    }

    private ArrayList<WindowItem> buildList(ContentValuesList list) {
        if (list != null) {
            ArrayList<WindowItem> tempList = new ArrayList<>();
            HashMap<String, ContentValues> values = list.getValues();
            values.keySet();
            for (String title : values.keySet()) {
                tempList.add(new WindowItem(title, list.getValue(title)));
            }
            return tempList;
        }
        return null;
    }

    private boolean inPunishList(ArrayList<WindowItem> list, String packageName, String componentName) {
        if (list == null) {
            return false;
        }
        WindowItem windowItem = new WindowItem(componentName, packageName);
        synchronized (this.mDynamicConfigItemList) {
            Iterator<WindowItem> it = list.iterator();
            while (it.hasNext()) {
                WindowItem item = it.next();
                if ((!windowItem.mPackageName.equals(item.mPackageName) && !WindowItem.COMMON_COMPONENT_TAG.equals(item.mPackageName)) || (!windowItem.mTitle.contains(item.mTitle) && (!TextUtils.isEmpty(windowItem.mTitle) || !WindowItem.ALL_WINDOW_TAG.equals(item.mTitle)))) {
                }
                return true;
            }
            return false;
        }
    }

    boolean inTransparentWhiteList(WindowState win) {
        String title = win.getAttrs().getTitle().toString();
        String packageName = win.getAttrs().packageName;
        synchronized (this.mTransparentWindowWhiteList) {
            Iterator<WindowItem> it = this.mTransparentWindowWhiteList.iterator();
            while (it.hasNext()) {
                WindowItem item = it.next();
                if ((!packageName.equals(item.mPackageName) && !WindowItem.COMMON_COMPONENT_TAG.equals(item.mPackageName)) || (!title.contains(item.mTitle) && (!TextUtils.isEmpty(title) || !WindowItem.ALL_WINDOW_TAG.equals(item.mTitle)))) {
                }
                VLog.d(TAG, "Ignore white list window: " + win);
                return true;
            }
            return false;
        }
    }

    private void markExceptionRecoveredFromFocusChanged(WindowState oldFocus, WindowState newFocus) {
        if (newFocus != null) {
            final boolean isNewFocusHome = newFocus.isActivityTypeHome();
            final String owningPackage = newFocus.getOwningPackage();
            final String title = newFocus.getAttrs().getTitle().toString();
            final long now = SystemClock.elapsedRealtime();
            this.mHandler.post(new Runnable() { // from class: com.vivo.services.autorecover.SystemAutoRecoverService$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$markExceptionRecoveredFromFocusChanged$1(isNewFocusHome, owningPackage, now, title);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$markExceptionRecoveredFromFocusChanged$1(boolean isNewFocusHome, String owningPackage, long now, String title) {
        synchronized (this.mPendingReportExceptions) {
            Iterator<InvalidWindowRecord> it = this.mPendingReportExceptions.iterator();
            while (it.hasNext()) {
                InvalidWindowRecord exception = it.next();
                if (isNewFocusHome && !owningPackage.equals(exception.getExceptionPackage()) && exception.canRecover(true, true, 1, now)) {
                    VLog.d(TAG, "Going to recover exception due to policy: " + exception);
                    forceRecoverPendingException(exception);
                } else {
                    markExceptionRecovered(exception, 1, title);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void markExceptionRecoveredFromAppDied(int pid, int reason) {
        if (pid > 0) {
            synchronized (this.mPendingReportExceptions) {
                Iterator<InvalidWindowRecord> it = this.mPendingReportExceptions.iterator();
                while (it.hasNext()) {
                    InvalidWindowRecord exception = it.next();
                    if (exception.getExceptionInfo().getPid() == pid) {
                        markExceptionRecovered(exception, 2, ExceptionInfo.diedReasonCodeToString(reason));
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void markExceptionRecoveredFromScreenOff() {
        long now = SystemClock.elapsedRealtime();
        synchronized (this.mPendingReportExceptions) {
            Iterator<InvalidWindowRecord> it = this.mPendingReportExceptions.iterator();
            while (it.hasNext()) {
                InvalidWindowRecord exception = it.next();
                if (exception.canRecover(true, true, 16, now)) {
                    forceRecoverPendingException(exception);
                } else {
                    markExceptionRecovered(exception, 16, null);
                }
            }
        }
    }

    private void markExceptionRecovered(InvalidWindowRecord exception, int recoverWay, String recoverReason) {
        long now = SystemClock.elapsedRealtime();
        if (exception.canRecover(false, false, recoverWay, now)) {
            String recoveredReason = InvalidWindowRecord.recoverWayToString(recoverWay, recoverReason);
            exception.getExceptionInfo().setRecoveredTime(now);
            exception.getExceptionInfo().setRecoveredReason(recoveredReason);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void markExceptionRecoveredByAppHandled(int seq) {
        long now = SystemClock.elapsedRealtime();
        synchronized (this.mPendingReportExceptions) {
            Iterator<InvalidWindowRecord> it = this.mPendingReportExceptions.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                InvalidWindowRecord exception = it.next();
                if (exception.getSequence() == seq) {
                    exception.getExceptionInfo().setRecoveredTime(now);
                    exception.getExceptionInfo().setRecoveredReason(InvalidWindowRecord.recoverWayToString(64, null));
                    break;
                }
            }
        }
    }

    private void forceRecoverPendingException(InvalidWindowRecord exception) {
        if (this.mHandler.hasMessages(6, exception)) {
            this.mHandler.removeCallbacksAndMessages(exception);
            Message message = Message.obtain(this.mHandler, 7, exception);
            Bundle data = new Bundle();
            data.putBoolean("isBackground", true);
            message.setData(data);
            this.mHandler.sendMessage(message);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleBackKey(KeyEvent keyevent, KeyInterceptionInfo keyInterceptionInfo) {
        WindowState visibleStaringWindow;
        if (this.mStartingWindowBackKeyOptEnabled && keyInterceptionInfo == null && keyevent.getAction() == 0 && (visibleStaringWindow = this.mWindowManagerInternal.getVisibleStartingWindow()) != null) {
            goHome();
            ActivityRecord activityRecord = visibleStaringWindow.getActivityRecord();
            if (activityRecord != null && activityRecord.getActivityComponent() != null) {
                InputExceptionReport.getInstance().reportEventToEpm(activityRecord.getActivityComponent().toShortString(), 10, activityRecord.getActivityComponent().getPackageName(), InvalidWindowRecord.reasonToString(5), "1", "1", String.valueOf(isUserAMonkey()));
            }
        }
        if (keyInterceptionInfo != null) {
            this.mForceBackManager.countingBackEvent(keyInterceptionInfo, keyevent);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendMarkImportantInteractiveMsg(PanicChecker.ImportantUserInteractive importantUserInteractive) {
        Message message = this.mHandler.obtainMessage(8);
        message.obj = importantUserInteractive;
        this.mHandler.sendMessage(message);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendFwNpsExceptionMsg(FwNpsStatsInfo fwNpsStatsInfo) {
        Message message = this.mHandler.obtainMessage(9);
        message.obj = fwNpsStatsInfo;
        this.mHandler.sendMessage(message);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendAppHandledException(int seq) {
        Message message = this.mHandler.obtainMessage(12);
        message.arg1 = seq;
        this.mHandler.sendMessage(message);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dealWithExceptionInfo(FwNpsStatsInfo fwNpsStatsInfo) {
        if (fwNpsStatsInfo instanceof BackKeyExceptionInfo) {
            BackKeyExceptionInfo backKeyExceptionInfo = (BackKeyExceptionInfo) fwNpsStatsInfo;
            backKeyExceptionInfo.setPanicState(this.mPanicChecker != null ? this.mPanicChecker.getUserPanicToString() : "");
            backKeyExceptionInfo.setAppVersion(backKeyExceptionInfo.getExceptionPackageName() != null ? getAppVersion(backKeyExceptionInfo.getExceptionPackageName()) : null);
            mergeException(backKeyExceptionInfo);
            return;
        }
        if (fwNpsStatsInfo instanceof HomeExceptionInfo) {
            checkHomeKeyException((HomeExceptionInfo) fwNpsStatsInfo);
        } else {
            mergeException(fwNpsStatsInfo);
        }
    }

    private void checkHomeKeyException(HomeExceptionInfo homeExceptionInfo) {
        this.mLastCheckHomeExceptionTime = SystemClock.elapsedRealtime();
        WindowState largeVisibleTopWin = this.mActivityManagerService.mWindowManager.getLargeVisibleTopWindow();
        if (largeVisibleTopWin == null || !largeVisibleTopWin.isActivityTypeHome()) {
            String strIntToString = "NO_WINDOW";
            homeExceptionInfo.setExceptionPackage(largeVisibleTopWin != null ? largeVisibleTopWin.getOwningPackage() : "NO_WINDOW");
            homeExceptionInfo.setExceptionWindow(largeVisibleTopWin != null ? largeVisibleTopWin.getAttrs().getTitle().toString() : "NO_WINDOW");
            homeExceptionInfo.setExceptionWindowSize(largeVisibleTopWin != null ? largeVisibleTopWin.getFrameForPublic().toShortString() : "NO_WINDOW");
            if (largeVisibleTopWin != null) {
                strIntToString = ViewDebug.intToString(WindowManager.LayoutParams.class, "type", largeVisibleTopWin.getAttrs().type);
            }
            homeExceptionInfo.setExceptionWindowType(strIntToString);
            homeExceptionInfo.setPanicState(this.mPanicChecker != null ? this.mPanicChecker.getUserPanicToString() : "");
            homeExceptionInfo.setNavigationMode(this.mNavigationMode);
            mergeException(homeExceptionInfo);
            VLog.d(TAG, "HOME exception occurred: " + homeExceptionInfo);
        }
    }

    private void mergeException(FwNpsStatsInfo fwNpsStatsInfo) {
        if (this.mNpsStatsCache != null) {
            this.mNpsStatsCache.mergeException(fwNpsStatsInfo);
            scheduleReportNpsException();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void mergeStats(ArrayList<FwNpsMetricsInfo> launchMetrics) {
        if (this.mNpsStatsCache != null) {
            this.mNpsStatsCache.mergeException(launchMetrics);
            scheduleReportNpsException();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void scheduleReportNpsException() {
        if (!this.mHandler.hasMessages(10)) {
            Message message = this.mHandler.obtainMessage(10);
            this.mHandler.sendMessageDelayed(message, 660000L);
        }
    }

    private void scheduleHomeException(String reason) {
        WindowState largeVisibleTopWin = this.mActivityManagerService.mWindowManager.getLargeVisibleTopWindow();
        if (largeVisibleTopWin != null && largeVisibleTopWin.isActivityTypeHome()) {
            VLog.d(TAG, "Frequently home key when home display");
            this.mLastCheckHomeExceptionTime = SystemClock.elapsedRealtime();
        } else if (!this.mHandler.hasMessages(11)) {
            Message message = this.mHandler.obtainMessage(11);
            HomeExceptionInfo homeExceptionInfo = new HomeExceptionInfo();
            message.obj = homeExceptionInfo;
            homeExceptionInfo.setReason(reason);
            this.mHandler.sendMessageDelayed(message, reason != null ? 0L : sHomeTimeout);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void markImportantInteractive(PanicChecker.ImportantUserInteractive importantUserInteractive) {
        if (importantUserInteractive.mType == 3) {
            long now = SystemClock.elapsedRealtime();
            if (importantUserInteractive.mPanic && now - this.mLastCheckHomeExceptionTime > HOME_EXCEPTION_CHECK_INTERVAL) {
                scheduleHomeException(importantUserInteractive.mKeyIntercepted ? importantUserInteractive.mKeyInterceptedReason : null);
            }
        }
        synchronized (this.mPendingReportExceptions) {
            Iterator<InvalidWindowRecord> it = this.mPendingReportExceptions.iterator();
            while (it.hasNext()) {
                InvalidWindowRecord exception = it.next();
                if (importantUserInteractive.mType != 5 || exception.getExceptionPid() == importantUserInteractive.mPid) {
                    exception.getExceptionInfo().markImportantInteractive(importantUserInteractive.mType, importantUserInteractive.mPanic);
                }
            }
        }
    }

    private static final class NoFocusWindowCheckRequest {
        ActivityRecord currentFocusedApp;
        public long currentFocusedAppTs;
        String currentResumedApp;
        String lastFocusedWindowPackage;

        private NoFocusWindowCheckRequest() {
        }
    }

    class GameModeObserver extends ContentObserver {
        public GameModeObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = SystemAutoRecoverService.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.System.getUriFor("is_game_mode"), false, this, -1);
            SystemAutoRecoverService.this.updateGameMode();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            SystemAutoRecoverService.this.updateGameMode();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateGameMode() {
        this.mIsGameMode = Settings.System.getIntForUser(this.mContext.getContentResolver(), "is_game_mode", 0, -2) == 1;
        if (VivoPolicyUtil.IS_LOG_OPEN) {
            VLog.d(TAG, "updateGameMode mIsGameMode = " + this.mIsGameMode);
        }
    }

    class NavigationModeObserver extends ContentObserver {
        public NavigationModeObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = SystemAutoRecoverService.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.Secure.getUriFor("navigation_gesture_on"), false, this, -1);
            SystemAutoRecoverService.this.updateNavigationMode();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            SystemAutoRecoverService.this.updateNavigationMode();
        }
    }

    boolean isGestureMode() {
        return this.mNavigationMode == 2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateNavigationMode() {
        this.mNavigationMode = Settings.Secure.getInt(this.mContext.getContentResolver(), "navigation_gesture_on", 0);
    }

    class DefaultImeObserver extends ContentObserver {
        public DefaultImeObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = SystemAutoRecoverService.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.Secure.getUriFor("default_input_method"), false, this, -1);
            SystemAutoRecoverService.this.updateDefaultIme();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            SystemAutoRecoverService.this.updateDefaultIme();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateDefaultIme() {
        this.mDefaultIme = Settings.Secure.getString(this.mContext.getContentResolver(), "default_input_method");
    }

    static class WindowItem {
        public static final String ALL_WINDOW_TAG = "ALL";
        public static final String COMMON_COMPONENT_TAG = "COMMON_COMPONENT";
        String mPackageName;
        String mTitle;

        WindowItem(String title, String packageName) {
            this.mTitle = title;
            this.mPackageName = packageName;
        }

        public String toString() {
            return "WindowItem{mTitle='" + this.mTitle + "', mPackageName='" + this.mPackageName + "'}";
        }
    }

    private static void reloadConfig() {
        ColorSpaceChecker.reloadThreshold();
        InvalidWindowRecord.reloadConfig();
        sNoFocusedWindowCheckDelay = Math.max(SystemProperties.getInt(PROP_SARS_NOFOCUS_TIMEOUT, 6000), 6000);
        sReportImmediately = "true".equals(SystemProperties.get(PROP_SARS_REPORT_IMMEDIATELY, "false"));
        sIgnoreDebug = "true".equals(SystemProperties.get(PROP_SARS_IGNORED_DEBUG, "false"));
        sHomeTimeout = SystemProperties.getInt(PROP_SARS_HOME_TIMEOUT, 2000);
    }

    boolean isAutoTesting(String packageName) {
        return !TextUtils.isEmpty(packageName) && (packageName.contains(".cts") || packageName.contains(".gts") || packageName.contains(".test") || packageName.endsWith(VBoostEventConstants.BUNDLE_KEY_TEST));
    }

    boolean isDebugEnabled(String debugStatus) {
        return DEBUG_STATUS_DEBUGGING.equals(debugStatus) || DEBUG_STATUS_MAYBE_DEBUGGING.equals(debugStatus);
    }

    String getDebugState(String packageName, int userId, boolean debugging) {
        if (sIgnoreDebug) {
            return DEBUG_STATUS_IGNORED;
        }
        if (debugging) {
            return DEBUG_STATUS_DEBUGGING;
        }
        boolean isAdbDebugEnabled = isAdbDebugEnabled();
        boolean isAppDebugEnabled = packageName != null && isAppDebugEnabled(packageName, userId);
        if (isAdbDebugEnabled && isAppDebugEnabled) {
            return DEBUG_STATUS_MAYBE_DEBUGGING;
        }
        if (isAdbDebugEnabled) {
            return DEBUG_STATUS_ADB_DEBUG_ENABLED;
        }
        if (isAppDebugEnabled) {
            return DEBUG_STATUS_APP_DEBUG_ENABLED;
        }
        return DEBUG_STATUS_DISABLED;
    }

    boolean isAppDebugEnabled(String packageName, int userId) {
        try {
            ApplicationInfo ai = AppGlobals.getPackageManager().getApplicationInfo(packageName, BufferUsage.CAMERA_OUTPUT, userId);
            if (ai == null) {
                return false;
            }
            boolean isDebuggable = (ai.flags & 2) != 0;
            return isDebuggable;
        } catch (Exception e) {
            return false;
        }
    }

    String getAppVersion(String packageName) throws PackageManager.NameNotFoundException {
        PackageManager packageManager = this.mContext.getPackageManager();
        try {
            PackageInfo pkgInfo = packageManager.getPackageInfo(packageName, 0);
            if (pkgInfo == null) {
                return "unknown";
            }
            String versionName = pkgInfo.versionName;
            return versionName;
        } catch (Exception e) {
            VLog.w(TAG, "getPackageInfo " + e.toString());
            return "unknown";
        }
    }

    PackageInfo getPackageInfo(String packageName) throws PackageManager.NameNotFoundException {
        PackageManager packageManager = this.mContext.getPackageManager();
        try {
            PackageInfo pkgInfo = packageManager.getPackageInfo(packageName, 0);
            return pkgInfo;
        } catch (Exception e) {
            VLog.w(TAG, "getPackageInfo " + e.toString());
            return null;
        }
    }

    ProcessInfoLite getProcessInfo(int pid) {
        if (this.mActivityManagerService != null) {
            try {
                return (ProcessInfoLite) this.mActivityManagerService.getProcessInfoLite(pid);
            } catch (Exception e) {
                VLog.d(TAG, "getProcessInfoLite cause exception: " + e);
                return null;
            }
        }
        return null;
    }

    boolean isAdbDebugEnabled() {
        return Settings.Global.getInt(this.mContext.getContentResolver(), "adb_enabled", 0) == 1;
    }

    int getPanicFlag(String packageName) {
        if (this.mPanicChecker != null) {
            return this.mPanicChecker.getUserPanicFlag(packageName);
        }
        return 0;
    }

    boolean reconfirmTouchPanic(long now) {
        if (this.mPanicChecker != null) {
            return this.mPanicChecker.reconfirmForTouchPanic(now);
        }
        return false;
    }

    void noteForegroundKilled(String packageName) {
        this.mPackageKilledHistory.noteEvent(packageName);
    }

    boolean isForegoundKilledTooFrequently(String packageName) {
        return !sIgnoreDebug && this.mPackageKilledHistory.isWithinMinInterval(packageName);
    }

    final class DisplayListener implements DisplayManager.DisplayListener {
        DisplayListener() {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayAdded(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayRemoved(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayChanged(int displayId) {
            if (displayId == 0) {
                SystemAutoRecoverService.this.guaranteeDisplayManager();
                Display display = SystemAutoRecoverService.this.mDisplayManager.getDisplay(displayId);
                if (SystemAutoRecoverService.this.mPanicChecker != null) {
                    SystemAutoRecoverService.this.mPanicChecker.notifyRotationChange(display.getRotation());
                }
            }
        }
    }

    class ImportantUserInteractiveListener implements PanicChecker.OnImportantUserInteractiveListener {
        ImportantUserInteractiveListener() {
        }

        @Override // com.vivo.services.autorecover.PanicChecker.OnImportantUserInteractiveListener
        public void onTouchPanic() {
            VLog.d(SystemAutoRecoverService.TAG, "Frequently touch screen!");
        }

        @Override // com.vivo.services.autorecover.PanicChecker.OnImportantUserInteractiveListener
        public void onSwipeUp(boolean panic) {
            PanicChecker.ImportantUserInteractive importantUserInteractive = new PanicChecker.ImportantUserInteractive(1, -1, panic);
            SystemAutoRecoverService.this.sendMarkImportantInteractiveMsg(importantUserInteractive);
            if (panic) {
                VLog.d(SystemAutoRecoverService.TAG, "Frequently swipe up triggered!");
            }
        }

        @Override // com.vivo.services.autorecover.PanicChecker.OnImportantUserInteractiveListener
        public void onUserPressBack(boolean panic) {
            PanicChecker.ImportantUserInteractive importantUserInteractive = new PanicChecker.ImportantUserInteractive(2, -1, panic);
            SystemAutoRecoverService.this.sendMarkImportantInteractiveMsg(importantUserInteractive);
            if (panic) {
                VLog.d(SystemAutoRecoverService.TAG, "Frequently back key triggered!");
            }
        }

        @Override // com.vivo.services.autorecover.PanicChecker.OnImportantUserInteractiveListener
        public void onUserPressHome(boolean panic, boolean homeKeyIntercepted, String interceptReason) {
            PanicChecker.ImportantUserInteractive importantUserInteractive = new PanicChecker.ImportantUserInteractive(3, -1, panic, homeKeyIntercepted, interceptReason);
            SystemAutoRecoverService.this.sendMarkImportantInteractiveMsg(importantUserInteractive);
            if (panic) {
                VLog.d(SystemAutoRecoverService.TAG, "Frequently home key triggered!");
            }
        }

        @Override // com.vivo.services.autorecover.PanicChecker.OnImportantUserInteractiveListener
        public void onUserPressPower(boolean panic) {
            PanicChecker.ImportantUserInteractive importantUserInteractive = new PanicChecker.ImportantUserInteractive(4, -1, panic);
            SystemAutoRecoverService.this.sendMarkImportantInteractiveMsg(importantUserInteractive);
            if (panic) {
                VLog.d(SystemAutoRecoverService.TAG, "Frequently power key triggered!");
            }
        }

        @Override // com.vivo.services.autorecover.PanicChecker.OnImportantUserInteractiveListener
        public void onUserKill(int pid, boolean panic) {
            PanicChecker.ImportantUserInteractive importantUserInteractive = new PanicChecker.ImportantUserInteractive(5, pid, panic);
            SystemAutoRecoverService.this.sendMarkImportantInteractiveMsg(importantUserInteractive);
            if (panic) {
                VLog.d(SystemAutoRecoverService.TAG, "Frequently user killing triggered!");
            }
        }
    }

    public void dump(String prefix, PrintWriter pw) {
        reloadConfig();
        pw.println(prefix + TAG);
        String prefix2 = prefix + "    ";
        pw.println(prefix2 + "INVALID_WINDOW_SIZE_THRESHOLD = " + InvalidSizeWindowRecord.INVALID_WINDOW_SIZE_THRESHOLD);
        pw.println(prefix2 + "sNoFocusedWindowCheckDelay = " + sNoFocusedWindowCheckDelay);
        pw.println(prefix2 + "sHomeTimeout = " + sHomeTimeout);
        pw.println(prefix2 + "sIgnoreDebug = " + sIgnoreDebug);
        pw.println(prefix2 + "mInputCheckEnabled = " + this.mInputCheckEnabled);
        pw.println(prefix2 + "mFocusChangeCheckEnabled = " + this.mFocusChangeCheckEnabled);
        pw.println(prefix2 + "mPunishEnabled = " + this.mPunishEnabled);
        pw.println(prefix2 + "mForceStopFreezingEnabled = " + this.mForceStopFreezingEnabled);
        pw.println(prefix2 + "mStartingWindowBackKeyOptEnabled = " + this.mStartingWindowBackKeyOptEnabled);
        pw.println(prefix2 + "mPasswordMode = " + this.mPasswordMode);
        pw.println(prefix2 + "mPunishAll = " + this.mPunishAll);
        pw.println(prefix2 + "mIsGameMode = " + this.mIsGameMode);
        pw.println(prefix2 + "mNavigationMode = " + this.mNavigationMode);
        pw.println();
        ColorSpaceChecker.dump(prefix2, pw);
        pw.println();
        NoFocusWindowRecord.dump(prefix2, pw);
        this.mPackageKilledHistory.dump("ForegroundKilledHistory", prefix2, pw);
        this.mPackageKilledHistory.dump("ShowToastHistory", prefix2, pw);
        pw.println();
        InvalidWindowRecord.dump(prefix2, pw);
        pw.println();
        synchronized (this.mTransparentWindowWhiteList) {
            if (!this.mTransparentWindowWhiteList.isEmpty()) {
                pw.println(prefix2 + "TransparentWhiteList:");
                Iterator<WindowItem> it = this.mTransparentWindowWhiteList.iterator();
                while (it.hasNext()) {
                    WindowItem item = it.next();
                    pw.println(prefix2 + prefix2 + item);
                }
                pw.println();
            }
        }
        synchronized (this.mTransparentWindowBlackList) {
            if (!this.mTransparentWindowBlackList.isEmpty()) {
                pw.println(prefix2 + "TransparentBlackList:");
                Iterator<WindowItem> it2 = this.mTransparentWindowBlackList.iterator();
                while (it2.hasNext()) {
                    WindowItem item2 = it2.next();
                    pw.println(prefix2 + prefix2 + item2);
                }
                pw.println();
            }
        }
        synchronized (this.mDynamicConfigItemList) {
            pw.println(prefix2 + "Switches:");
            pw.println(this.mSwitchList.toString());
            pw.println();
            for (Map.Entry<String, ArrayList<WindowItem>> entry : this.mDynamicConfigItemList.entrySet()) {
                if (!entry.getValue().isEmpty()) {
                    pw.println(prefix2 + entry.getKey() + " List:");
                    Iterator<WindowItem> it3 = entry.getValue().iterator();
                    while (it3.hasNext()) {
                        WindowItem item3 = it3.next();
                        pw.println(prefix2 + prefix2 + item3);
                    }
                    pw.println();
                }
            }
        }
        synchronized (this.mPendingReportExceptions) {
            if (!this.mPendingReportExceptions.isEmpty()) {
                pw.println(prefix2 + "PendingReportExceptions:");
                Iterator<InvalidWindowRecord> it4 = this.mPendingReportExceptions.iterator();
                while (it4.hasNext()) {
                    InvalidWindowRecord item4 = it4.next();
                    pw.println(prefix2 + item4);
                }
            }
        }
        this.mThreeFingerConfigManager.dump(prefix2, pw);
        this.mForceBackManager.dump(prefix2, pw);
        if (this.mPanicChecker != null) {
            this.mPanicChecker.dump(prefix2, pw);
        }
        if (this.mNpsStatsCache != null) {
            this.mNpsStatsCache.dump(prefix2, pw);
        }
    }
}
