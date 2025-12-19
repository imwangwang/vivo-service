package com.android.server.wm;

import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.app.IActivityController;
import android.app.IApplicationThread;
import android.app.IGameModeController;
import android.app.IVivoActivityController;
import android.app.IVivoKeyguardOccludeCallback;
import android.app.WindowConfiguration;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Debug;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.Slog;
import android.util.VivoMwUtils;
import android.view.SurfaceControl;
import android.view.blur.IVivoBlurRender;
import android.widget.Toast;
import com.android.server.LocalServices;
import com.android.server.UnifiedConfigThread;
import com.android.server.am.AmsConfigManager;
import com.android.server.am.AmsDataManager;
import com.android.server.am.ProcessRecord;
import com.android.server.am.VivoAmsUtils;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.am.frozen.policy.BenchMarkMode;
import com.android.server.display.color.colormanager.VivoColorTemperatureController;
import com.android.server.display.color.displayenhance.DisplayEnhanceNovaUsecaseController;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.notification.NotificationManagerInternal;
import com.android.server.policy.key.VivoAIKeyExtend;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.LaunchParamsController;
import com.vivo.aiengine.aiengineserver.AIEngineServer;
import com.vivo.common.utils.VLog;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.rms.Platform;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.RmsInjectorImpl;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.proxy.VivoBinderProxy;
import com.vivo.services.security.client.VivoPermissionManager;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import org.xmlpull.v1.XmlPullParserException;
import vivo.accessibilityenhance.IActivityObserverCompat;
import vivo.app.VivoFrameworkFactory;
import vivo.app.nightmode.NightModeController;
import vivo.app.vgc.AbsVivoVgcManager;
import vivo.app.vivofreeform.IVivoFreeformManager;
import vivo.util.CastLog;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoActivityTaskManagerServiceImpl implements IVivoActivityTaskManagerService {
    private static final ArrayList<String> CONTINUE_PKG = new ArrayList<>();
    private static final int DEFAULT_CHANGE_TIMEOUT_MS = 2000;
    private static final String FUN_FOLD_ADAPTIVE_SCREEN_APP_LIST = "fold_adaptive_screen_app_list";
    private static final String KEY_CALLING_PACKAGE = "callingPackage";
    private static final String KEY_CALLING_PID = "callingPid";
    private static final String KEY_COMPONENT = "component";
    private static final String KEY_DOCK_SIDE = "dockSide";
    private static final String KEY_INTENT = "intent";
    private static final String KEY_PID = "pid";
    private static final String KEY_REASON = "reason";
    private static final String KEY_STATE = "state";
    private static final String KEY_TOP_COMPONENT = "topComponent";
    private static final String KEY_UID = "uid";
    private static final String KEY_USERID = "userId";
    private static final String KEY_VERSION = "version";
    private static final String KEY_WINDOWING_MODE = "windowingMode";
    private static final int LOW_PLATFORM_CHANGE_TIMEOUT_MS = 5000;
    private static final int MIDDLE_PLATFORM_CHANGE_TIMEOUT_MS = 3500;
    static final String TAG = "VivoActivityTaskManagerServiceImpl";
    public static final int VIVO_OCCLUDE_KEYGUARD_APP_DEAD = 1;
    public static final int VIVO_OCCLUDE_KEYGUARD_OTHER_APP = 3;
    public static final int VIVO_OCCLUDE_KEYGUARD_SCREEN_OFF_TIME_OUT = 2;
    public static final int VIVO_OCCLUDE_KEYGUARD_SUCCEE = 0;
    public final int BIT_AUTONAVI;
    public final int BIT_BAIDUMAP;
    private final int DEFAULT_STARTING_SURFACE_SHOW_TIMEOUT;
    private final int DEVICE_STATE_BUCKLE;
    private final int DEVICE_STATE_CLOSE;
    private final int DEVICE_STATE_OPEN;
    private final int DEVICE_STATE_STAND;
    private final long LANDSCAPE_REMOVE_MORE_TIMEOUT;
    private final long LOWPERF_PLATFORM_LANDSCAPE_REMOVE_MORE_TIMEOUT;
    private final int LOWPERF_PLATFORM_STARTING_SURFACE_SHOW_TIMEOUT;
    private final int MIDDLE_PLATFORM_STARTING_SURFACE_SHOW_TIMEOUT;
    private final String STRING_DOWNLOAD_GUIDE_FMK_SUPPORT;
    private final String STRING_DOWNLOAD_GUIDE_SWITCH;
    private final String VIVO_MONKEY_START;
    private boolean isDownloadGuideOpen;
    private boolean isGameModeOpen;
    private boolean isInGame;
    private final boolean isMiddlePerfPlatform;
    private boolean isMonkeyRunning;
    private RemoteCallbackList<IActivityObserverCompat> mActivityObserverCompat;
    HashSet<IBinder> mActivityObserverResumedActivitiesRecord;
    private Bundle mActivityStateInfo;
    private ActivityTaskManagerService mActivityTaskManagerService;
    AutoNaviDataObserver mAutoNaviDataObserver;
    private boolean mAutoNaviEnable;
    private boolean mBlockSplitHintArea;
    private List<String> mBlockedWhiteComponentList;
    private List<String> mBlockedWhitePackageList;
    volatile int mDeviceState;
    private DisplayEnhanceNovaUsecaseController mDisplayEnhanceNovaUsecaseController;
    private DownloadGuideSettingObserver mDownloadGuideSettingObserver;
    private String mFlipSuperLabAppList;
    private FlipSuperLabAppObserver mFlipSuperLabAppObserver;
    final HashMap<String, IApplicationThread> mFloatingLRApplications;
    IGameModeController mGameModeController;
    private GameModeSettingObserver mGameModeSettingsObserver;
    final Runnable mGetVivoMultiWindowRunnable;
    private long mHandle;
    private Handler mHandler;
    private HandlerThread mHandlerThread;
    private int mMapState;
    private MonkeyRunningSettingObserver mMonkeyRunningSettingObserver;
    NotificationManagerInternal mNotificationService;
    private String mRecentsPkgName;
    SpaceSystemDataObserver mSpaceSystemDataObserver;
    private final Runnable mStartContinueRunnable;
    public ThirdPartyIncomingManager mThirdPartyIncomingManager;
    ComponentName mTopComponentName;
    private boolean mUserSetupInactive;
    volatile DisplayContent mVivoCardDisplay;
    private VivoFreeformActivityManager mVivoFreeformActivityManager;
    private VivoFreeformManagerService mVivoFreeformManagerService;
    VivoSplitScreenManagerService mVivoSplitScreenManager;
    private AbsVivoVgcManager mVivoVgcManager;
    ActivityRecord sRecord;
    boolean mIsMonkey = false;
    final ArrayList<String> SKIP_PKG_DEPENDENCY_LIST = new ArrayList<String>() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl.1
        {
            add("com.bbk.launcher2");
            add(QoSConstants.PKG_VIVO_HIBOARD);
            add("com.vivo.health");
            add("com.vivo.systemuiplugin:flip");
            add("com.vivo.systemuiplugin:island");
        }
    };
    HashMap<IBinder, OccludeKeyguardDeathRecipient> mVivoOccludeDeathRecipients = new HashMap<>();
    private final boolean isLowPerfPlatform = Platform.isLowPerfDevice();

    public VivoActivityTaskManagerServiceImpl(ActivityTaskManagerService atm) {
        this.isMiddlePerfPlatform = !Platform.isHighPerfDevice() && Platform.isMiddlePerfDevice();
        this.LOWPERF_PLATFORM_STARTING_SURFACE_SHOW_TIMEOUT = 4000;
        this.MIDDLE_PLATFORM_STARTING_SURFACE_SHOW_TIMEOUT = 3000;
        this.DEFAULT_STARTING_SURFACE_SHOW_TIMEOUT = 2000;
        this.LOWPERF_PLATFORM_LANDSCAPE_REMOVE_MORE_TIMEOUT = 700L;
        this.LANDSCAPE_REMOVE_MORE_TIMEOUT = 500L;
        this.mActivityObserverCompat = new RemoteCallbackList<>();
        this.mHandle = -1L;
        this.mGetVivoMultiWindowRunnable = new Runnable() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl.2
            @Override // java.lang.Runnable
            public void run() {
                if (VivoActivityTaskManagerServiceImpl.this.mVivoFreeformActivityManager != null) {
                    VivoActivityTaskManagerServiceImpl.this.mVivoFreeformActivityManager.getMultiWindowConnection();
                    VivoActivityTaskManagerServiceImpl.this.mVivoFreeformActivityManager.registerFreeformUserSwitchObserver();
                    VSlog.d(VivoActivityTaskManagerServiceImpl.TAG, "mGetVivoMultiWindowRunnable.");
                }
            }
        };
        this.mDeviceState = -1;
        this.DEVICE_STATE_CLOSE = 0;
        this.DEVICE_STATE_OPEN = 1;
        this.DEVICE_STATE_BUCKLE = 104;
        this.DEVICE_STATE_STAND = 105;
        this.sRecord = null;
        this.mStartContinueRunnable = new Runnable() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl.3
            @Override // java.lang.Runnable
            public void run() {
                UnifiedConfigThread.getHandler().removeCallbacks(VivoActivityTaskManagerServiceImpl.this.mStartContinueRunnable);
                WindowProcessController topApp = ((ActivityTaskManagerInternal) LocalServices.getService(ActivityTaskManagerInternal.class)).getTopApp();
                if (topApp != null && "com.autonavi.minimap".equals(topApp.mName)) {
                    ActivityTaskManagerService unused = VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService;
                    if (ActivityTaskManagerService.mIsXflips && VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mRootWindowContainer.getTopFocusedDisplayContent().getDisplayId() == 1) {
                        Intent intent = new Intent();
                        intent.setAction("android.intent.action.MAIN");
                        intent.addCategory("android.intent.category.LAUNCHER");
                        intent.addFlags(270532608);
                        intent.setClassName("com.autonavi.minimap", "com.autonavi.map.activity.SplashActivity");
                        intent.setTargetUserId(UserHandle.getUserId(topApp.mUid));
                        ActivityOptions options = ActivityOptions.makeBasic();
                        options.setLaunchDisplayId(0);
                        Bundle sourceBundle = new Bundle();
                        sourceBundle.putParcelable("flip_source_intent", intent);
                        sourceBundle.putParcelable("flip_source_option", options.toBundle());
                        sourceBundle.putBoolean("flip_dismiss_keyguard", true);
                        Intent sourceIntent = new Intent();
                        sourceIntent.setClassName(QoSConstants.PKG_FLIP_LAUNCHER, "com.vivo.fliplauncher.FlipToContinue");
                        sourceIntent.putExtra("vivo_flip_source_bundle", sourceBundle);
                        sourceIntent.addFlags(268435456);
                        sourceIntent.putExtra("vivo_flip_target_packagename", "com.autonavi.minimap");
                        ActivityOptions options1 = ActivityOptions.makeBasic();
                        options1.setLaunchDisplayId(1);
                        VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mContext.startActivity(sourceIntent, options1.toBundle());
                        if (VivoActivityTaskManagerServiceImpl.this.sRecord != null) {
                            WindowManagerGlobalLock windowManagerGlobalLock = VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mGlobalLock;
                            WindowManagerService.boostPriorityForLockedSection();
                            synchronized (windowManagerGlobalLock) {
                                try {
                                    Task task = VivoActivityTaskManagerServiceImpl.this.sRecord.getTask();
                                    if (task != null) {
                                        VivoActivityTaskManagerServiceImpl.this.sRecord.getRootTask().moveTaskToBack(task);
                                    }
                                    VivoActivityTaskManagerServiceImpl.this.sRecord = null;
                                } catch (Throwable th) {
                                    WindowManagerService.resetPriorityAfterLockedSection();
                                    throw th;
                                }
                            }
                            WindowManagerService.resetPriorityAfterLockedSection();
                        }
                    }
                }
            }
        };
        this.mAutoNaviDataObserver = null;
        this.BIT_AUTONAVI = 1;
        this.BIT_BAIDUMAP = 2;
        this.mMapState = 0;
        this.mVivoCardDisplay = null;
        this.mBlockedWhitePackageList = Collections.emptyList();
        this.mBlockedWhiteComponentList = Collections.emptyList();
        this.mUserSetupInactive = false;
        this.mBlockSplitHintArea = false;
        this.mFlipSuperLabAppList = null;
        this.mActivityObserverResumedActivitiesRecord = new HashSet<>();
        this.mVivoVgcManager = null;
        this.mRecentsPkgName = null;
        this.isGameModeOpen = false;
        this.isInGame = false;
        this.mGameModeController = null;
        this.STRING_DOWNLOAD_GUIDE_SWITCH = "official_download_guide_switch";
        this.STRING_DOWNLOAD_GUIDE_FMK_SUPPORT = "settings_rom_support_official_guide_dialog";
        this.isDownloadGuideOpen = false;
        this.isMonkeyRunning = false;
        this.VIVO_MONKEY_START = "vivo_monkey_test";
        this.mFloatingLRApplications = new HashMap<>();
        this.mSpaceSystemDataObserver = null;
        if (atm == null) {
            VSlog.i(TAG, "container is " + atm);
        }
        this.mActivityTaskManagerService = atm;
        this.mDisplayEnhanceNovaUsecaseController = DisplayEnhanceNovaUsecaseController.getInstance(atm, atm.mContext);
        this.mVivoFreeformActivityManager = VivoFreeformActivityManager.getInstance();
        if (this.mVivoFreeformActivityManager != null) {
            this.mVivoFreeformActivityManager.init(atm);
        }
        this.mVivoSplitScreenManager = new VivoSplitScreenManagerService(atm);
        this.mThirdPartyIncomingManager = new ThirdPartyIncomingManager(atm);
        VivoBinderProxy.getInstance().initialize();
        this.mVivoFreeformManagerService = new VivoFreeformManagerService(atm);
    }

    public void dummy() {
        VSlog.i(TAG, "dummy, this=" + this);
    }

    public void onSystemReady() throws XmlPullParserException, IOException {
        this.mHandlerThread = new HandlerThread("GameMode");
        this.mHandlerThread.start();
        this.mHandler = new Handler(this.mHandlerThread.getLooper());
        this.mDisplayEnhanceNovaUsecaseController.init();
        if (this.mActivityTaskManagerService.mH.hasCallbacks(this.mGetVivoMultiWindowRunnable)) {
            this.mActivityTaskManagerService.mH.removeCallbacks(this.mGetVivoMultiWindowRunnable);
        }
        this.mActivityTaskManagerService.mH.post(this.mGetVivoMultiWindowRunnable);
        this.mVivoSplitScreenManager.onSystemReady();
        this.mThirdPartyIncomingManager.systemReady(this.mHandlerThread.getLooper());
        this.mVivoFreeformActivityManager.onSystemReady();
        this.mFlipSuperLabAppObserver = new FlipSuperLabAppObserver(UnifiedConfigThread.getHandler());
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onSystemReady$0();
            }
        });
        setDownloadGuideSupport();
        this.mDownloadGuideSettingObserver = new DownloadGuideSettingObserver(UnifiedConfigThread.getHandler());
        this.mMonkeyRunningSettingObserver = new MonkeyRunningSettingObserver(UnifiedConfigThread.getHandler());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onSystemReady$0() {
        this.mGameModeSettingsObserver = new GameModeSettingObserver(this.mHandler);
    }

    public void setActivityControllerTimeout() {
        VivoAmsUtils.setActivityControllerTimeout();
    }

    public void cancelActivityControllerTimeout() {
        VivoAmsUtils.cancelActivityControllerTimeout();
    }

    public void onBacklightStateChangedInternal(int displayId, int state, int brightness) {
        if (this.mDisplayEnhanceNovaUsecaseController != null) {
            this.mDisplayEnhanceNovaUsecaseController.onBacklightStateChangedInternal(displayId, state, brightness);
        }
    }

    public void notifySurfaceViewChange(boolean visible, Rect frame, String BlastSc) {
        if (this.mDisplayEnhanceNovaUsecaseController != null) {
            this.mDisplayEnhanceNovaUsecaseController.notifySurfaceViewChange(visible, frame, BlastSc);
        }
    }

    public boolean vivoCanOccludeKeyguard(String packageName, boolean lastOcclude) {
        if (TextUtils.isEmpty(packageName)) {
            return false;
        }
        for (OccludeKeyguardDeathRecipient deathRecipient : this.mVivoOccludeDeathRecipients.values()) {
            if (deathRecipient != null && deathRecipient.mPkgName.equals(packageName)) {
                if (deathRecipient.mCanOcclude) {
                    return true;
                }
                if (lastOcclude && !deathRecipient.mOccludeTimeOut) {
                    return true;
                }
            }
        }
        return false;
    }

    private final class OccludeKeyguardDeathRecipient implements IBinder.DeathRecipient {
        IVivoKeyguardOccludeCallback mCallback;
        IBinder mOccludePkgToken;
        String mPkgName = "";
        boolean mOccludeTimeOut = false;
        boolean mCanOcclude = false;
        boolean mOccluded = false;

        OccludeKeyguardDeathRecipient(IBinder token) {
            VSlog.i(VivoActivityTaskManagerServiceImpl.TAG, "New OccludeKeyguardDeathRecipient " + this + ",token = " + token);
            this.mOccludePkgToken = token;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            WindowManagerGlobalLock globalLock = VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.getGlobalLock();
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (globalLock) {
                try {
                    VSlog.i(VivoActivityTaskManagerServiceImpl.TAG, "OccludeKeyguardDeathRecipient dead " + this + ",token = " + this.mOccludePkgToken);
                    VivoActivityTaskManagerServiceImpl.this.mVivoOccludeDeathRecipients.remove(this.mOccludePkgToken);
                    VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mRootWindowContainer.resumeFocusedTasksTopActivities();
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }

        public String toString() {
            return "OccludeKeyguardDeathRecipient{mOccludePkgToken=" + this.mOccludePkgToken + ", mPkgName='" + this.mPkgName + "', mCallback=" + this.mCallback + ", mOccludeTimeOut=" + this.mOccludeTimeOut + ", mCanOcclude=" + this.mCanOcclude + ", mOccluded=" + this.mOccluded + '}';
        }
    }

    public boolean enableVivoOccludeKeyguardPackage(IBinder token, String packageName, IVivoKeyguardOccludeCallback callback) {
        this.mActivityTaskManagerService.mAmInternal.enforceCallingPermission("com.vivo.permission.START_ACTIVITY_OCCLUDE_KEYGUARD", "enableVivoOccludeKeyguardPackage");
        if (token == null) {
            return false;
        }
        long callingId = Binder.clearCallingIdentity();
        try {
            WindowManagerGlobalLock globalLock = this.mActivityTaskManagerService.getGlobalLock();
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (globalLock) {
                try {
                    OccludeKeyguardDeathRecipient deathRecipient = this.mVivoOccludeDeathRecipients.get(token);
                    if (deathRecipient == null) {
                        deathRecipient = new OccludeKeyguardDeathRecipient(token);
                        try {
                            token.linkToDeath(deathRecipient, 0);
                            this.mVivoOccludeDeathRecipients.put(token, deathRecipient);
                        } catch (RemoteException e) {
                            VSlog.e(TAG, "enableVivoOccludeKeyguardPackage fail add token,token is already dead.");
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return false;
                        }
                    }
                    deathRecipient.mCallback = callback;
                    deathRecipient.mPkgName = packageName;
                    deathRecipient.mCanOcclude = true;
                    deathRecipient.mOccludeTimeOut = false;
                    VSlog.i(TAG, "enableVivoOccludeKeyguardPackage packageName = " + packageName + " token = " + token);
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
            return true;
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    /* JADX WARN: Finally extract failed */
    public boolean disableVivoOccludeKeyguardPackage(IBinder token, String packageName, IVivoKeyguardOccludeCallback callback) {
        this.mActivityTaskManagerService.mAmInternal.enforceCallingPermission("com.vivo.permission.START_ACTIVITY_OCCLUDE_KEYGUARD", "disableVivoOccludeKeyguardPackage");
        if (token == null) {
            return false;
        }
        long callingId = Binder.clearCallingIdentity();
        try {
            WindowManagerGlobalLock globalLock = this.mActivityTaskManagerService.getGlobalLock();
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (globalLock) {
                try {
                    OccludeKeyguardDeathRecipient deathRecipient = this.mVivoOccludeDeathRecipients.get(token);
                    if (deathRecipient != null) {
                        token.unlinkToDeath(deathRecipient, 0);
                        this.mVivoOccludeDeathRecipients.remove(token);
                        VSlog.i(TAG, "disableVivoOccludeKeyguardPackage token = " + token);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        Binder.restoreCallingIdentity(callingId);
                        return true;
                    }
                    VSlog.i(TAG, "disableVivoOccludeKeyguardPackage fail disable token packageName = " + packageName);
                    WindowManagerService.resetPriorityAfterLockedSection();
                    Binder.restoreCallingIdentity(callingId);
                    return false;
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        } catch (Throwable th2) {
            Binder.restoreCallingIdentity(callingId);
            throw th2;
        }
    }

    public void notifyVivoOccludeChange(String pkgName, int reason) {
        WindowManagerGlobalLock globalLock = this.mActivityTaskManagerService.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
            for (IBinder token : this.mVivoOccludeDeathRecipients.keySet()) {
                OccludeKeyguardDeathRecipient deathRecipient = this.mVivoOccludeDeathRecipients.get(token);
                if (deathRecipient != null) {
                    IVivoKeyguardOccludeCallback callback = deathRecipient.mCallback;
                    switch (reason) {
                        case 0:
                            if (pkgName != null) {
                                if (pkgName.equals(deathRecipient.mPkgName)) {
                                    deathRecipient.mOccluded = true;
                                    if (callback != null) {
                                        VSlog.i(TAG, "notifyVivoOccludeChange succee token = " + token + " packageName = " + deathRecipient.mPkgName);
                                        callback.onOccludeChange(deathRecipient.mPkgName, true, reason);
                                        break;
                                    } else {
                                        break;
                                    }
                                } else {
                                    break;
                                }
                            } else {
                                continue;
                            }
                        case 1:
                            if (pkgName != null) {
                                if (pkgName.equals(deathRecipient.mPkgName)) {
                                    deathRecipient.mOccludeTimeOut = true;
                                    deathRecipient.mCanOcclude = false;
                                    deathRecipient.mOccluded = false;
                                    if (callback != null) {
                                        VSlog.i(TAG, "notifyVivoOccludeChange dead token = " + token + " packageName = " + deathRecipient.mPkgName);
                                        callback.onOccludeChange(deathRecipient.mPkgName, true, reason);
                                        break;
                                    } else {
                                        break;
                                    }
                                } else {
                                    break;
                                }
                            } else {
                                continue;
                            }
                        case 2:
                            if (deathRecipient.mOccluded) {
                                deathRecipient.mOccludeTimeOut = true;
                                if (callback != null) {
                                    VSlog.i(TAG, "notifyVivoOccludeChange time out token = " + token + " packageName = " + deathRecipient.mPkgName);
                                    callback.onOccludeChange(deathRecipient.mPkgName, false, reason);
                                    break;
                                } else {
                                    break;
                                }
                            } else {
                                continue;
                            }
                        case 3:
                            if (pkgName != null) {
                                try {
                                    if (pkgName.equals(deathRecipient.mPkgName)) {
                                        deathRecipient.mOccluded = false;
                                        if (callback != null) {
                                            VSlog.i(TAG, "notifyVivoOccludeChange other app token = " + token + " packageName = " + deathRecipient.mPkgName);
                                            callback.onOccludeChange(deathRecipient.mPkgName, false, reason);
                                            break;
                                        } else {
                                            break;
                                        }
                                    } else {
                                        break;
                                    }
                                } catch (RemoteException e) {
                                    e.printStackTrace();
                                    break;
                                }
                            } else {
                                break;
                            }
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void reportAmsTimeoutException(String callerPackage, String ComponentName, String reason, Intent intent) {
        AmsDataManager.getInstance().reportAmsTimeoutException(callerPackage, ComponentName, reason, intent);
    }

    public void notifyActivityLaunched(int displayId, String callerPackage, String packageName, String componentName, String realComponentName, long occurredTime, int animType, int launchMode, long cost) {
        AmsDataManager.getInstance().notifyActivityLaunched(displayId, callerPackage, packageName, componentName, realComponentName, occurredTime, animType, launchMode, cost);
    }

    public boolean skipPackageDependency(ProcessRecord proc, String packageName) {
        boolean skip = ActivityTaskManagerService.mHomeProcess != null && proc.mPid == ActivityTaskManagerService.mHomeProcess.getPid();
        if (!skip) {
            skip = this.SKIP_PKG_DEPENDENCY_LIST.contains(proc.processName);
        }
        if (skip) {
            VSlog.d(TAG, "Skip PackageDependency callingProcess:" + proc.processName + " packageName:" + packageName);
        }
        return skip;
    }

    public List<String> getSplashOptComponentList() {
        return AmsConfigManager.getInstance().getSplashOptComponentList();
    }

    public boolean isSplashOptEnabled() {
        return AmsConfigManager.getInstance().isSplashOptEnabled();
    }

    public List<String> getStartingSurfaceBlackComponentList() {
        return AmsConfigManager.getInstance().getStartingSurfaceBlackComponentList();
    }

    public long getChangeTransitTimeout() {
        if (this.isLowPerfPlatform) {
            return VivoBackupCommonUtil.RETRY_BIND_INTERVAL;
        }
        if (this.isMiddlePerfPlatform) {
            return 3500L;
        }
        return VivoNetEvolve.RETRY_INTERVAL_UNIT;
    }

    public int getShowStartingSurfaceTimeout() {
        if (this.isLowPerfPlatform || BenchMarkMode.getInstance().isInBenchmarkMode()) {
            return 4000;
        }
        if (this.isMiddlePerfPlatform) {
            return 3000;
        }
        return 2000;
    }

    public boolean isLowPerfPlatform() {
        return this.isLowPerfPlatform;
    }

    public long getLandScapeSnapshotRemoveTime() {
        if (this.isLowPerfPlatform) {
            return 700L;
        }
        return 500L;
    }

    public String getWindowingType(int taskId) {
        ActivityRecord topAr;
        Task task = this.mActivityTaskManagerService.mRootWindowContainer.anyTaskForId(taskId);
        if (task != null && (topAr = task.topRunningActivity()) != null && topAr.getTaskFragment() != null && topAr.getTaskFragment().isEmbedded()) {
            return "type_embedded";
        }
        return null;
    }

    public void setEmbeddingType(int type, IBinder activityToken) {
        ActivityRecord activityRecord = ActivityRecord.forTokenLocked(activityToken);
        if (activityRecord != null && activityRecord.getTask() != null) {
            activityRecord.mIsMenuBreak = true;
            if (activityRecord.getTaskFragment() != null) {
                activityRecord.getTaskFragment().mIsMenuTf = true;
            }
            activityRecord.getTask().mEmbeddingType = type;
        }
    }

    public boolean isInDaemon() {
        return VivoSoftwareLock.isInDaemon;
    }

    public ActivityRecord getTopActivityForDisplay(int displayId) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mActivityTaskManagerService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                DisplayContent dc = this.mActivityTaskManagerService.mRootWindowContainer.getDisplayContent(displayId);
                if (dc == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return null;
                }
                Task topTask = dc.getTopRootTask();
                if (topTask == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return null;
                }
                ActivityRecord topNonFinishingActivity = topTask.getTopNonFinishingActivity();
                WindowManagerService.resetPriorityAfterLockedSection();
                return topNonFinishingActivity;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public int getDeviceState() {
        return this.mDeviceState;
    }

    public void shouldMoveTaskToDisplay(final int state) {
        VSlog.d(TAG, "xxs shouldMoveTaskToDisplay top display:" + this.mActivityTaskManagerService.mRootWindowContainer.getTopFocusedDisplayContent() + ",mTopApp:" + this.mActivityTaskManagerService.mTopApp + ",mVivoCardDisplay:" + this.mVivoCardDisplay);
        this.mDeviceState = state;
        String topPackage = this.mActivityTaskManagerService.mTopApp != null ? this.mActivityTaskManagerService.mTopApp.mInfo.packageName : null;
        boolean z = true;
        if (isContinueEnable(topPackage)) {
            UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() throws Throwable {
                    this.f$0.lambda$shouldMoveTaskToDisplay$1(state);
                }
            });
        } else if (state == 1 && this.mVivoCardDisplay != null) {
            UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() throws Throwable {
                    this.f$0.lambda$shouldMoveTaskToDisplay$2();
                }
            });
        } else if (state == 1 && this.mActivityTaskManagerService.mRootWindowContainer.getTopFocusedDisplayContent().getDisplayId() == 1) {
            final ActivityRecord topApp = ((ActivityTaskManagerInternal) LocalServices.getService(ActivityTaskManagerInternal.class)).getTopActivityRecord();
            VSlog.d(TAG, "xxs shouldMoveTaskToDisplay:" + topApp);
            if (topApp != null && (CONTINUE_PKG.contains(topApp.packageName) || (topApp.getTask() != null && topApp.getTask().realActivity != null && CONTINUE_PKG.contains(topApp.getTask().realActivity.getPackageName())))) {
                UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl$$ExternalSyntheticLambda5
                    @Override // java.lang.Runnable
                    public final void run() throws Throwable {
                        this.f$0.lambda$shouldMoveTaskToDisplay$3(topApp);
                    }
                });
            }
        }
        int oldState = this.mActivityTaskManagerService.mWindowManager.mDisplayManagerInternal.getDeviceState();
        if (oldState != 101 && oldState != 102) {
            z = false;
        }
        boolean oldStateIsSelfie = z;
        if (!oldStateIsSelfie && state == 0) {
            UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$shouldMoveTaskToDisplay$4();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$shouldMoveTaskToDisplay$1(int state) throws Throwable {
        try {
            ActivityRecord topComp = getTopActivityForDisplay(state == 0 ? 0 : 1);
            if (topComp != null) {
                VSlog.d(TAG, "xxs isContinueEnable topApp=" + topComp);
                if (state == 1) {
                    moveTaskToDisplay(topComp.getRootTaskId(), 0, 1, true, true);
                }
                if (state == 0) {
                    if ("true".equals(Settings.Secure.getString(this.mActivityTaskManagerService.mContext.getContentResolver(), VivoColorTemperatureController.VIVO_NIGHT_DISPLAY_CHILD_MODE))) {
                        VSlog.d(TAG, "skip continue for child mode!");
                        return;
                    }
                    WindowManagerGlobalLock windowManagerGlobalLock = this.mActivityTaskManagerService.mGlobalLock;
                    WindowManagerService.boostPriorityForLockedSection();
                    synchronized (windowManagerGlobalLock) {
                        try {
                            if (isInVivoFreeform()) {
                                VSlog.d(TAG, "skip continue for free-form mode!");
                                WindowManagerService.resetPriorityAfterLockedSection();
                            } else {
                                WindowManagerService.resetPriorityAfterLockedSection();
                                moveTaskToDisplay(topComp.getRootTaskId(), 1, 0, true, true);
                            }
                        } catch (Throwable th) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            throw th;
                        }
                    }
                }
            }
        } catch (Exception e) {
            VSlog.d(TAG, "xxs transitionToPendingStateLocked moveAppToDisplay error!", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$shouldMoveTaskToDisplay$2() throws Throwable {
        try {
            ActivityRecord topApp = getTopActivityForDisplay(this.mVivoCardDisplay.getDisplayId());
            VSlog.d(TAG, "xxs shouldMoveTaskToDisplay vivo_card:" + topApp);
            if (topApp != null) {
                VSlog.d(TAG, "xxs move Card_pkg:" + topApp + " to DEFAULT_DISPLAY");
                moveTaskToDisplay(topApp.getRootTaskId(), 0, topApp.getDisplayId(), true, true);
                VSlog.d(TAG, "xxs transitionToPendingStateLocked moveCard_pkgToDisplay end");
            }
        } catch (Exception e) {
            VSlog.d(TAG, "xxs transitionToPendingStateLocked moveAppToDisplay error!", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$shouldMoveTaskToDisplay$3(ActivityRecord topApp) throws Throwable {
        try {
            VSlog.d(TAG, "xxs move wechat_pkg:" + topApp + " to DEFAULT_DISPLAY");
            moveTaskToDisplay(topApp.getRootTaskId(), 0, topApp.getDisplayId(), true, true);
        } catch (Exception e) {
            VSlog.d(TAG, "xxs transitionToPendingStateLocked moveAppToDisplay_wechat error!", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$shouldMoveTaskToDisplay$4() {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mActivityTaskManagerService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                DisplayContent flipSecondDisplay = this.mActivityTaskManagerService.mRootWindowContainer.getDisplayContent("local:secondary");
                if (flipSecondDisplay != null && flipSecondDisplay.getDisplayInfo().state != 2 && (flipSecondDisplay.getRotationAnimation() == null || !flipSecondDisplay.getRotationAnimation().isAnimating())) {
                    flipSecondDisplay.tryResetRotationInFlipSecondScreen();
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    static {
        CONTINUE_PKG.add("com.tencent.mm");
        CONTINUE_PKG.add("com.sie.mp");
    }

    public void startContinueActivity(ActivityRecord r) {
        this.sRecord = r;
        UnifiedConfigThread.getHandler().postDelayed(this.mStartContinueRunnable, 1000L);
    }

    public void initAutoNaviData() {
        this.mAutoNaviDataObserver = new AutoNaviDataObserver(UnifiedConfigThread.getHandler(), this.mActivityTaskManagerService.mContext);
        this.mAutoNaviDataObserver.init();
    }

    public boolean isAutoNaviEnable() {
        return this.mAutoNaviEnable;
    }

    class AutoNaviDataObserver extends ContentObserver {
        private final Context mContext;

        public AutoNaviDataObserver(Handler handler, Context context) {
            super(handler);
            this.mContext = context;
        }

        public void init() {
            UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl.AutoNaviDataObserver.1
                @Override // java.lang.Runnable
                public void run() {
                    AutoNaviDataObserver.this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("continue_display"), false, AutoNaviDataObserver.this);
                    AutoNaviDataObserver.this.update();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void update() {
            VivoActivityTaskManagerServiceImpl.this.mMapState = Settings.System.getInt(this.mContext.getContentResolver(), "continue_display", 0);
            WindowProcessController windowProcessController = VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mTopApp;
            ActivityRecord topActivityRecord = VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mTopActivityRecord;
            if (topActivityRecord != null) {
                if (("com.baidu.BaiduMap".equals(topActivityRecord.packageName) || "com.autonavi.minimap".equals(topActivityRecord.packageName)) && VivoActivityTaskManagerServiceImpl.this.isMapStartAbort(topActivityRecord.packageName)) {
                    VivoActivityTaskManagerServiceImpl.this.startMapContinue(topActivityRecord.packageName, topActivityRecord.getTask() != null ? topActivityRecord.getTask().intent : null, topActivityRecord);
                }
            }
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            update();
        }
    }

    public boolean isTaskMoveSupport(int taskId, int displayId) {
        long callingId = Binder.clearCallingIdentity();
        try {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mActivityTaskManagerService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    Task task = this.mActivityTaskManagerService.mRootWindowContainer.getRootTask(taskId);
                    if (task == null) {
                        VSlog.w(TAG, "isTaskMoveSupport: No task with id=" + taskId);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return false;
                    }
                    if (displayId == 0 && task.realActivity != null) {
                        if ("com.tencent.mm".equals(task.realActivity.getPackageName())) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return true;
                        }
                        if (isInFlipSuperLabAppList(task.realActivity.getPackageName())) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return false;
                        }
                    }
                    for (int i = task.mChildren.size() - 1; i >= 0; i--) {
                        if (((WindowContainer) task.mChildren.get(i)).asActivityRecord() == null) {
                            VSlog.w(TAG, task + " has non-activity child:" + task.mChildren.get(i));
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return false;
                        }
                        if (displayId == 0 && (((WindowContainer) task.mChildren.get(i)).asActivityRecord().mScreenSupport & 1) == 0) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return false;
                        }
                        if (displayId == 1 && (((WindowContainer) task.mChildren.get(i)).asActivityRecord().mScreenSupport & 2) == 0) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return false;
                        }
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return true;
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    public boolean moveTaskToDisplay(int taskId, int targetDisplayId, int sourceDisplayId, boolean onTop) {
        return moveTaskToDisplay(taskId, targetDisplayId, sourceDisplayId, onTop, false);
    }

    public boolean moveTaskToDisplay(int taskId, int targetDisplayId, int sourceDisplayId, boolean onTop, boolean isContinue) throws Throwable {
        DisplayContent targetDisplay;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mActivityTaskManagerService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                try {
                    targetDisplay = this.mActivityTaskManagerService.mRootWindowContainer.getDisplayContent(targetDisplayId);
                } catch (Throwable th) {
                    th = th;
                }
                try {
                    DisplayContent sourceDisplay = this.mActivityTaskManagerService.mRootWindowContainer.getDisplayContent(sourceDisplayId);
                    if (targetDisplay == null || sourceDisplay == null) {
                        VSlog.w(TAG, "Couldn't find display : " + targetDisplay + "  ||  " + sourceDisplay);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return false;
                    }
                    Task topTask = sourceDisplay.getTopRootTask();
                    if (topTask == null || topTask.isActivityTypeHome()) {
                        if (topTask == null) {
                            VSlog.w(TAG, "Couldn't find any stack of display : " + sourceDisplay.getDisplayId());
                        } else {
                            VSlog.w(TAG, "Skip movehome task : " + topTask);
                        }
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return false;
                    }
                    ActivityRecord currentTop = topTask.getTopNonFinishingActivity();
                    if (currentTop == null) {
                        VSlog.d(TAG, "Couldn't find running of stack : " + topTask);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return false;
                    }
                    if (topTask.mTaskId != taskId) {
                        VSlog.d(TAG, "the top task: " + topTask + ", not equals taskId:" + taskId);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return false;
                    }
                    long ident = Binder.clearCallingIdentity();
                    this.mActivityTaskManagerService.deferWindowLayout();
                    try {
                        if (isContinue) {
                            try {
                                if ("com.tencent.mm/.plugin.voip.ui.VideoActivity".equals(currentTop.shortComponentName)) {
                                    if (targetDisplayId == 0) {
                                        this.mActivityTaskManagerService.mWindowManager.mPolicy.updateScreenOffSleepToken(false, false);
                                    } else if (targetDisplayId == 1) {
                                        targetDisplay.mOffTokenAcquirer.release(targetDisplayId);
                                    }
                                }
                            } catch (Exception e) {
                                e = e;
                                VSlog.w(TAG, " moveToDisplay expt!", e);
                                this.mActivityTaskManagerService.continueWindowLayout();
                                Binder.restoreCallingIdentity(ident);
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return true;
                            } catch (Throwable th2) {
                                th = th2;
                                this.mActivityTaskManagerService.continueWindowLayout();
                                Binder.restoreCallingIdentity(ident);
                                throw th;
                            }
                        }
                        if (this.mActivityTaskManagerService.mTopApp != null) {
                            String str = this.mActivityTaskManagerService.mTopApp.mInfo.packageName;
                        }
                        try {
                            this.mActivityTaskManagerService.mRootWindowContainer.moveRootTaskToTaskDisplayArea(topTask.getRootTaskId(), targetDisplay.getDefaultTaskDisplayArea(), onTop, true);
                            this.mActivityTaskManagerService.mRootWindowContainer.ensureVisibilityAndConfig(currentTop, currentTop.getDisplayContent(), false);
                            if (currentTop.isInterestingToUserLocked()) {
                                topTask.moveToFront("moveDisplay");
                            }
                            this.mActivityTaskManagerService.continueWindowLayout();
                        } catch (Exception e2) {
                            e = e2;
                            VSlog.w(TAG, " moveToDisplay expt!", e);
                            this.mActivityTaskManagerService.continueWindowLayout();
                            Binder.restoreCallingIdentity(ident);
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return true;
                        }
                        Binder.restoreCallingIdentity(ident);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return true;
                    } catch (Throwable th3) {
                        th = th3;
                    }
                } catch (Throwable th4) {
                    th = th4;
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            } catch (Throwable th5) {
                th = th5;
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public void startMapContinue(String packageName, Intent intent, ActivityRecord ar) {
        startMapContinue(packageName, intent, ar, false, -1);
    }

    public void startMapContinue(final String packageName, final Intent intent, final ActivityRecord ar, final boolean disMissHome, final int userId) {
        UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$startMapContinue$5(intent, ar, userId, packageName, disMissHome);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startMapContinue$5(Intent intent, ActivityRecord ar, int userId, String packageName, boolean disMissHome) {
        try {
            Bundle sourceBundle = new Bundle();
            Intent startIntent = (Intent) intent.clone();
            if (ar != null) {
                startIntent.setTargetUserId(ar.mUserId);
            } else if (userId != -1) {
                startIntent.setTargetUserId(userId);
            }
            sourceBundle.putParcelable("flip_source_intent", startIntent);
            sourceBundle.putBoolean("flip_dismiss_keyguard", true);
            Intent sourceIntent = new Intent();
            sourceIntent.setClassName(QoSConstants.PKG_FLIP_LAUNCHER, "com.vivo.fliplauncher.FlipToContinue");
            sourceIntent.putExtra("vivo_flip_source_bundle", sourceBundle);
            sourceIntent.addFlags(268435456);
            sourceIntent.putExtra("vivo_flip_target_packagename", packageName);
            if (disMissHome) {
                sourceIntent.putExtra("vivo_flip_disMissHome", disMissHome);
            }
            ActivityOptions options1 = ActivityOptions.makeBasic();
            options1.setLaunchDisplayId(1);
            this.mActivityTaskManagerService.mContext.startActivityAsUser(sourceIntent, options1.toBundle(), UserHandle.CURRENT);
            if (ar != null) {
                WindowManagerGlobalLock windowManagerGlobalLock = this.mActivityTaskManagerService.mGlobalLock;
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (windowManagerGlobalLock) {
                    try {
                        Task task = ar.getTask();
                        if (task != null) {
                            ar.getRootTask().moveTaskToBack(task);
                        }
                    } catch (Throwable th) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            }
        } catch (Exception e) {
            VSlog.d(TAG, "xxs update startContinue error:" + intent, e);
        }
    }

    public boolean shouldAbortMapStart(String packageName, Intent intent, boolean fromRecent, int userId) {
        if (packageName == null || intent == null || !isMapStartAbort(packageName)) {
            return false;
        }
        startMapContinue(packageName, intent, null, fromRecent, userId);
        return true;
    }

    public ComponentName getTopAppComponentName() {
        ActivityRecord r;
        Task topstack = this.mActivityTaskManagerService.getTopDisplayFocusedRootTask();
        if (topstack == null || (r = topstack.topRunningActivity(true)) == null) {
            return null;
        }
        ComponentName cn = r.mActivityComponent;
        return cn;
    }

    boolean isMapStartAbort(String packageName) {
        DisplayContent dc = this.mActivityTaskManagerService.mRootWindowContainer.getTopFocusedDisplayContent();
        if (dc == null || dc.getDisplayId() == 1) {
            return ("com.autonavi.minimap".equals(packageName) && (this.mMapState & 1) == 0) || ("com.baidu.BaiduMap".equals(packageName) && (this.mMapState & 2) == 0);
        }
        return false;
    }

    boolean isContinueEnable(String topPackage) {
        if (!"com.autonavi.minimap".equals(topPackage) || (this.mMapState & 1) == 0) {
            return "com.baidu.BaiduMap".equals(topPackage) && (this.mMapState & 2) != 0;
        }
        return true;
    }

    public boolean isContinueEnable() {
        String topPackage = this.mActivityTaskManagerService.mTopApp != null ? this.mActivityTaskManagerService.mTopApp.mInfo.packageName : null;
        return isContinueEnable(topPackage);
    }

    public void setVivoCardDisplay(DisplayContent dc) {
        VSlog.i(TAG, "setVivoCardDisplay:" + dc, new Throwable("setVivoCardDisplay"));
        this.mVivoCardDisplay = dc;
        if (this.mVivoCardDisplay != null) {
            int new_mode = (NightModeController.getInstance().isNightMode() ? 32 : 16) | 1;
            int lastVivoCardUiMode = this.mVivoCardDisplay.getConfiguration().uiMode;
            this.mVivoCardDisplay.setNightMode(new_mode);
            this.mVivoCardDisplay.reconfigureDisplayLocked();
            if (lastVivoCardUiMode != this.mVivoCardDisplay.getConfiguration().uiMode) {
                this.mVivoCardDisplay.sendNewConfiguration();
            }
        }
    }

    public DisplayContent getVivoCardDisplay() {
        return this.mVivoCardDisplay;
    }

    public DisplayContent getDisplayContent(String name) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mActivityTaskManagerService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                for (int i = this.mActivityTaskManagerService.mRootWindowContainer.getChildCount() - 1; i >= 0; i--) {
                    DisplayContent display = this.mActivityTaskManagerService.mRootWindowContainer.getChildAt(i);
                    Slog.d(TAG, "xxs getCardVirtualDisplay:" + display.getDisplayInfo());
                    if (name.equals(display.getDisplayInfo().name)) {
                        VSlog.d(TAG, "xxs setCardVirtualDisplay:" + display);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return display;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
                return null;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public void setVivoBlockedWhitePackageList(List<String> blockedPackageList) {
        this.mBlockedWhitePackageList = blockedPackageList;
    }

    public void setVivoBlockedWhiteComponentList(List<String> blockedComponentList) {
        this.mBlockedWhiteComponentList = blockedComponentList;
    }

    public void setVivoUserSetupInactive(boolean userSetupInactive) {
        this.mUserSetupInactive = userSetupInactive;
    }

    public boolean isUserSetupInactive() {
        if (this.mUserSetupInactive) {
            VSlog.d(TAG, "The account is not activated, only the components in the whitelist can be start");
        }
        return this.mUserSetupInactive;
    }

    public boolean blockByUserSetup(ActivityRecord r) {
        return checkSetupActivityInfo(r, 0);
    }

    public boolean checkSetupActivityInfo(ActivityRecord r, int type) {
        switch (type) {
            case 0:
                return blockedUserSetup(r);
            default:
                return false;
        }
    }

    public boolean checkBlockedWhiteList(String packageName, String component) {
        return this.mBlockedWhitePackageList.contains(packageName) || this.mBlockedWhiteComponentList.contains(component);
    }

    private boolean blockedUserSetup(ActivityRecord r) {
        if (r.intent == null || r.intent.getComponent() == null) {
            return false;
        }
        boolean block = !checkBlockedWhiteList(r.packageName, r.intent.getComponent().flattenToShortString());
        if (block) {
            VSlog.i(TAG, "blockedByUserSetup packageMame=" + r.packageName + " ComponentName=" + r.intent.getComponent().flattenToShortString());
            if (this.mActivityTaskManagerService.mUiHandler != null) {
                this.mActivityTaskManagerService.mUiHandler.post(new Runnable() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl.4
                    @Override // java.lang.Runnable
                    public void run() {
                        Toast.makeText(VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mContext, 51249957, 0).show();
                    }
                });
            }
        }
        return block;
    }

    public boolean isInFlipSuperLabAppList(String pkgName) {
        if (pkgName == null || this.mFlipSuperLabAppList == null) {
            return false;
        }
        return this.mFlipSuperLabAppList.contains(pkgName);
    }

    private final class FlipSuperLabAppObserver extends ContentObserver {
        private final Uri flipSuperLabAppUri;

        public FlipSuperLabAppObserver(Handler handler) {
            super(handler);
            this.flipSuperLabAppUri = Settings.Secure.getUriFor("fold_adaptive_screen_app_list");
            ContentResolver resolver = VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mContext.getContentResolver();
            resolver.registerContentObserver(this.flipSuperLabAppUri, false, this, -1);
            VivoActivityTaskManagerServiceImpl.this.mFlipSuperLabAppList = Settings.Secure.getString(VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mContext.getContentResolver(), "fold_adaptive_screen_app_list");
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri, int userId) {
            if (this.flipSuperLabAppUri.equals(uri)) {
                VivoActivityTaskManagerServiceImpl.this.mFlipSuperLabAppList = Settings.Secure.getString(VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mContext.getContentResolver(), "fold_adaptive_screen_app_list");
            }
        }
    }

    public void setSecureController(IActivityController controller, boolean imAMonkey, WindowProcessControllerMap mProcessMap) {
        VivoSoftwareLock.setSecureController(controller, imAMonkey, mProcessMap);
    }

    public void setVivoActivityController(IVivoActivityController controller, boolean imAMonkey, WindowProcessControllerMap mProcessMap) {
        this.mActivityTaskManagerService.mAmInternal.enforceCallingPermission("android.permission.SET_ACTIVITY_WATCHER", "setVivoActivityController()");
        WindowManagerGlobalLock windowManagerGlobalLock = this.mActivityTaskManagerService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mActivityTaskManagerService.mVivoController = controller;
                VivoSoftwareLock.setVivoControllerPid(controller != null ? Binder.getCallingPid() : 0);
                VivoSoftwareLock.setVivoControllerUid(controller != null ? Binder.getCallingUid() : 0);
                VSlog.i(TAG, "VivoController Pid : " + VivoSoftwareLock.getVivoControllerPid() + " amonkey:" + imAMonkey);
                WindowProcessController processController = mProcessMap.getProcess(VivoSoftwareLock.getVivoControllerPid());
                VivoSoftwareLock.isInDaemon = false;
                this.mActivityTaskManagerService.isSecureControllerForMultiWindow = false;
                if (processController == null || (!processController.mName.startsWith("com.iqoo.secure") && !processController.mName.startsWith("com.vivo.daemonService"))) {
                    this.mActivityTaskManagerService.isSecureControllerForMultiWindow = false;
                    WindowManagerService.resetPriorityAfterLockedSection();
                } else {
                    this.mActivityTaskManagerService.isSecureControllerForMultiWindow = true;
                    if (processController.mName.startsWith("com.vivo.daemonService")) {
                        VivoSoftwareLock.isInDaemon = true;
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public boolean isInVivoMultiLandsWindow(int displayId) {
        if (VivoMwUtils.isEnabled(displayId) && VivoMultiLandsWindowService.getInstance(displayId) != null) {
            return VivoMultiLandsWindowService.getInstance(displayId).isInVivoMultiLandsWindow();
        }
        return false;
    }

    public boolean isInVivoMultiLandsWindow(boolean checkVisible) {
        return false;
    }

    public boolean isSupportAppTaskSplitScreen(int displayId) {
        if (VivoMwUtils.isEnabled(displayId) && VivoMultiLandsWindowService.getInstance(displayId) != null) {
            return VivoMultiLandsWindowService.getInstance(displayId).isSupportAppTaskSplitScreen();
        }
        return false;
    }

    public boolean shouldShowStatusBar(int displayId) {
        if (VivoMwUtils.isEnabled(displayId) && VivoMultiLandsWindowService.getInstance() != null) {
            return VivoMultiLandsWindowService.getInstance(displayId).shouldShowStatusBar();
        }
        return false;
    }

    public boolean isSpecSystemUiActOnTopInMultiLands(int displayId) {
        if (VivoMwUtils.isEnabled(displayId) && VivoMultiLandsWindowService.getInstance(displayId) != null) {
            return VivoMultiLandsWindowService.getInstance(displayId).isSpecSystemUiActOnTopInMultiLands();
        }
        return false;
    }

    public Rect[] getMultiLandsWindowBounds() {
        if (VivoMwUtils.ENABLED && VivoMultiLandsWindowService.getInstance() != null) {
            return VivoMultiLandsWindowService.getInstance().getMultiLandsWindowBounds();
        }
        return null;
    }

    public void miniMizeWindowVivoFreeformMode(IBinder token, boolean mini, boolean upSlideDelete) {
        this.mVivoFreeformActivityManager.miniMizeWindowVivoFreeformMode(token, mini, upSlideDelete);
    }

    public boolean minimizeVivoFreeForm(IBinder token, String packageName, Bundle bundle, boolean nonRoot) {
        return this.mVivoFreeformActivityManager.minimizeVivoFreeForm(token, packageName, bundle, nonRoot);
    }

    public boolean isInVivoFreeformMode(IBinder token) {
        return this.mVivoFreeformActivityManager.isInVivoFreeformMode(token);
    }

    public void moveFreeformTaskToSecondDisplay(IBinder token) {
        this.mVivoFreeformActivityManager.moveFreeformTaskToSecondDisplay(token);
    }

    public void updateVivoFreeformConfig(Map configsMap) {
        this.mVivoFreeformActivityManager.updateVivoFreeformConfig(configsMap);
    }

    public boolean isVivoFreeformValid() {
        return this.mVivoFreeformActivityManager.isVivoFreeformValid();
    }

    public boolean isVivoFreeformTypeNormal(Task task) {
        return this.mVivoFreeformActivityManager.isVivoFreeformTypeNormal(task);
    }

    public boolean isInVivoFreeform() {
        return this.mVivoFreeformActivityManager.isInVivoFreeform();
    }

    public boolean isResizeTaskFreeform() {
        return this.mVivoFreeformActivityManager.isResizeTaskFreeform();
    }

    public void setResizeTaskFreeform(boolean resizeTaskFreeform) {
        this.mVivoFreeformActivityManager.setResizeTaskFreeform(resizeTaskFreeform);
    }

    public boolean ignoreAlwaysCreateRootTaskForVivoFreeform(int windowingMode, int activityType) {
        return this.mVivoFreeformActivityManager.ignoreAlwaysCreateRootTaskForVivoFreeform(windowingMode, activityType);
    }

    public boolean isLastExitFromDirectFreeform() {
        return this.mVivoFreeformActivityManager.isLastExitFromDirectFreeform();
    }

    public void setLastExitFromDirectFreeform(boolean lastExitFromDirectFreeform) {
        this.mVivoFreeformActivityManager.setLastExitFromDirectFreeform(lastExitFromDirectFreeform);
    }

    public boolean isMultiDisplayPhone() {
        return this.mVivoFreeformActivityManager.isMultiDisplayPhone();
    }

    public ArrayList<String> getFreeformEnabledApp() {
        return this.mVivoFreeformActivityManager.getFreeformEnabledApp();
    }

    public ArrayList<String> getFreeformGameApp() {
        return this.mVivoFreeformActivityManager.getFreeformGameApp();
    }

    public ArrayList<String> getFreeformCompatibilityToastApp() {
        return this.mVivoFreeformActivityManager.getFreeformCompatibilityToastApp();
    }

    public boolean isNeedCompatibilityToast(String packageName) {
        return this.mVivoFreeformActivityManager.isNeedCompatibilityToast(packageName);
    }

    public boolean isOverlayLandscapeAppWithoutChanel(String packageName) {
        return this.mVivoFreeformActivityManager.isOverlayLandscapeAppWithoutChanel(packageName);
    }

    public ArrayList<String> getFreeformUnEnabledApp() {
        return this.mVivoFreeformActivityManager.getFreeformUnEnabledApp();
    }

    public ArrayList<String> getFreeformEmergentActivity() {
        return this.mVivoFreeformActivityManager.getFreeformEmergentActivity();
    }

    public ArrayList<String> getFreeformNeedRelaunchApp() {
        return this.mVivoFreeformActivityManager.getFreeformNeedRelaunchApp();
    }

    public ArrayList<String> getFreeformForceRelaunchApp() {
        return this.mVivoFreeformActivityManager.getFreeformForceRelaunchApp();
    }

    public ArrayList<String> getFreeformIgnoreRelaunchActivity() {
        return this.mVivoFreeformActivityManager.getFreeformIgnoreRelaunchActivity();
    }

    public ArrayList<String> getFreeformNotSupportVideoLandscapeModeApp() {
        return this.mVivoFreeformActivityManager.getFreeformNotSupportVideoLandscapeModeApp();
    }

    public ArrayList<String> getFreeformFullScreenApp() {
        return this.mVivoFreeformActivityManager.getFreeformFullScreenApp();
    }

    public ArrayList<String> getForceFullScreenActivityListFreeform() {
        return this.mVivoFreeformActivityManager.getForceFullScreenActivityListFreeform();
    }

    public boolean inForcedOrientationFreeFormMode(String packageName, String componentName, boolean portrait) {
        return this.mVivoFreeformActivityManager.inForcedOrientationFreeFormMode(packageName, componentName, portrait);
    }

    public boolean isInLandscapeWhiteListFreeform(List<String> packageNames) {
        return this.mVivoFreeformActivityManager.isInLandscapeWhiteListFreeform(packageNames);
    }

    public boolean isHighLoadGameApp(String packageName) {
        return this.mVivoFreeformActivityManager.isHighLoadGameApp(packageName);
    }

    public List<String> getFreeformNotApplyCaptionInsetsApp() {
        return this.mVivoFreeformActivityManager.getFreeformNotApplyCaptionInsetsApp();
    }

    public List<String> getFreeformNotApplyCaptionInsetsActivities() {
        return this.mVivoFreeformActivityManager.getFreeformNotApplyCaptionInsetsActivities();
    }

    public List<String> getFreeformNotOverlayAppContentActivity() {
        return this.mVivoFreeformActivityManager.getFreeformNotOverlayAppContentActivity();
    }

    public List<String> getFreeformDarkShadeActivity() {
        return this.mVivoFreeformActivityManager.getFreeformDarkShadeActivity();
    }

    public List<String> getFreeformAlwaysDarkActivity() {
        return this.mVivoFreeformActivityManager.getFreeformAlwaysDarkActivity();
    }

    public List<String> getFreeformAlwaysLightActivity() {
        return this.mVivoFreeformActivityManager.getFreeformAlwaysLightActivity();
    }

    public List<String> getFreeformAlwaysNeedApplyInsetsActivity() {
        return this.mVivoFreeformActivityManager.getFreeformAlwaysNeedApplyInsetsActivity();
    }

    public void registerFreeformMultiWindowObserver() {
        this.mActivityTaskManagerService.mH.post(new Runnable() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$registerFreeformMultiWindowObserver$6();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$registerFreeformMultiWindowObserver$6() {
        if (this.mVivoFreeformActivityManager != null) {
            this.mVivoFreeformActivityManager.registerFreeformMultiWindowObserver();
        }
    }

    public void setNormalFreezingAnimation(IBinder token) {
        this.mVivoFreeformActivityManager.setNormalFreezingAnimation(token);
    }

    public void setShortFreezingAnimation(IBinder token) {
        this.mVivoFreeformActivityManager.setShortFreezingAnimation(token);
    }

    public boolean isUnlockingToFreeform() {
        return this.mVivoFreeformActivityManager.isUnlockingToFreeform();
    }

    public void setIsUnlockingToFreeform(boolean isUnlockingToFreeform) {
        this.mVivoFreeformActivityManager.setIsUnlockingToFreeform(isUnlockingToFreeform);
    }

    public void sendProcessChangeForGame() {
        this.mVivoFreeformActivityManager.sendProcessChangeForGame();
    }

    public void ensureFocusForVivoFreeform(ActivityRecord r) {
        this.mVivoFreeformActivityManager.ensureFocusForVivoFreeform(r);
    }

    public void moveFreeformWindowToTopWhenSetFocusTask(ActivityRecord r) {
        this.mVivoFreeformActivityManager.moveFreeformWindowToTopWhenSetFocusTask(r);
    }

    public void getFreeformPkg() {
        this.mVivoFreeformActivityManager.getFreeformPkg();
    }

    public boolean updateFreeformAppConfig(WindowProcessController app, Configuration tempConfig) {
        return this.mVivoFreeformActivityManager.updateFreeformAppConfig(app, tempConfig);
    }

    public void checkAndExitFreeformWhenSlideToHome(int targetActivityType, ActivityRecord launchedTargetActivity, int reorderMode) {
        this.mVivoFreeformActivityManager.checkAndExitFreeformWhenSlideToHome(targetActivityType, launchedTargetActivity, reorderMode);
    }

    public void exitFreeformWhenLockTask() {
        this.mVivoFreeformActivityManager.exitFreeformWhenLockTask();
    }

    public boolean isFirstTimeUnlock() {
        return this.mVivoFreeformActivityManager.isFirstTimeUnlock();
    }

    public void setIsFirstTimeUnlock(boolean isFirstTimeUnlock) {
        this.mVivoFreeformActivityManager.setIsFirstTimeUnlock(isFirstTimeUnlock);
    }

    public boolean isStartingEmergent() {
        return this.mVivoFreeformActivityManager.isStartingEmergent();
    }

    public void setIsStartingEmergent(boolean isStartingEmergent) {
        this.mVivoFreeformActivityManager.setIsStartingEmergent(isStartingEmergent);
    }

    public boolean isStartingRecentOnHome() {
        return this.mVivoFreeformActivityManager.isStartingRecentOnHome();
    }

    public void setIsStartingRecentOnHome(boolean isStartingRecentOnHome) {
        this.mVivoFreeformActivityManager.setIsStartingRecentOnHome(isStartingRecentOnHome);
    }

    public boolean isStartingPasswordOnHome() {
        return this.mVivoFreeformActivityManager.isStartingPasswordOnHome();
    }

    public void setIsStartingPasswordOnHome(boolean isStartingPasswordOnHome) {
        this.mVivoFreeformActivityManager.setIsStartingPasswordOnHome(isStartingPasswordOnHome);
    }

    public boolean isStartingPassword() {
        return this.mVivoFreeformActivityManager.isStartingPassword();
    }

    public void setIsStartingPassword(boolean isStartingPassword) {
        this.mVivoFreeformActivityManager.setIsStartingPassword(isStartingPassword);
    }

    public int getDisplayRotation(DisplayContent display) {
        return this.mVivoFreeformActivityManager.getDisplayRotation(display);
    }

    public Task getPrevVivoFreeformTask() {
        return this.mVivoFreeformActivityManager.getPrevVivoFreeformTask();
    }

    public void setPrevVivoFreeformTask(Task prevVivoFreeformTask) {
        this.mVivoFreeformActivityManager.setPrevVivoFreeformTask(prevVivoFreeformTask);
    }

    public void exitCurrentFreeformTaskForTransitToNext(ActivityRecord source, Task next, LaunchParamsController.LaunchParams launchParams, Bundle bundle) {
        this.mVivoFreeformActivityManager.exitCurrentFreeformTaskForTransitToNext(source, next, launchParams, bundle);
    }

    public void setFreeformResizedInCurrentRotationIfNeed(Task task) {
        this.mVivoFreeformActivityManager.setFreeformResizedInCurrentRotationIfNeed(task);
    }

    public boolean isCurrentRotationHasResized() {
        return this.mVivoFreeformActivityManager.isCurrentRotationHasResized();
    }

    public void setCurrentRotationHasResized(boolean currentRotationHasResized) {
        this.mVivoFreeformActivityManager.setCurrentRotationHasResized(currentRotationHasResized);
    }

    public Rect getTopVisibleVivoFreeformBounds() {
        return this.mVivoFreeformActivityManager.getTopVisibleVivoFreeformBounds();
    }

    public List<Rect> getVisibleVivoFreeformBounds() {
        return this.mVivoFreeformActivityManager.getVisibleVivoFreeformBounds();
    }

    public boolean isVivoFreeformMiniWindowMode(IBinder token) {
        return this.mVivoFreeformActivityManager.isVivoFreeformMiniWindowMode(token);
    }

    public void setVivoFreeformMiniWindowMode(IBinder token, String activityName, String packageName, int taskId, boolean freeformMiniWindowMode) {
        this.mVivoFreeformActivityManager.setVivoFreeformMiniWindowMode(token, activityName, packageName, taskId, freeformMiniWindowMode);
    }

    public Bundle getVivoFreeformMiniWindowGuideInfo(IBinder token) {
        return this.mVivoFreeformActivityManager.getVivoFreeformMiniWindowGuideInfo(token);
    }

    public void setVivoFreeformMiniWindowGuideInfo(IBinder token, Bundle bundle) {
        this.mVivoFreeformActivityManager.setVivoFreeformMiniWindowGuideInfo(token, bundle);
    }

    public boolean isVivoFreeformSupportBlackList() {
        return this.mVivoFreeformActivityManager.isVivoFreeformSupportBlackList();
    }

    public boolean ignoreResetForAppLock() {
        return this.mVivoFreeformActivityManager.ignoreResetForAppLock();
    }

    public void setIgnoreResetForAppLock(boolean ignore) {
        this.mVivoFreeformActivityManager.setIgnoreResetForAppLock(ignore);
    }

    public boolean isVivoFreeformEnabledApp(String packageName) {
        return this.mVivoFreeformActivityManager.isVivoFreeFormSupportsApp(packageName);
    }

    public boolean isPinnedTaskExists() {
        if (this.mActivityTaskManagerService != null) {
            return this.mActivityTaskManagerService.mRootWindowContainer.getDefaultTaskDisplayArea().hasPinnedTask();
        }
        return false;
    }

    public boolean isSupportSplitScreen(String component, IBinder token) {
        return false;
    }

    public Bitmap loadFreeformTaskThumbnail(int taskId, float scale) {
        return this.mVivoFreeformActivityManager.loadFreeformTaskThumbnail(taskId, scale);
    }

    public Bitmap takeSnapShotForThumbnailBlur(int displayId, Rect rect, float scale) {
        return this.mVivoFreeformActivityManager.takeSnapShotForThumbnailBlur(displayId, rect, scale);
    }

    public boolean shouldStartIncoming(Intent intent, int userId, ActivityRecord sourceRecord, int realCallingPid) {
        if (!this.mThirdPartyIncomingManager.shouldStartIncoming(intent, userId, sourceRecord, realCallingPid)) {
            return false;
        }
        return true;
    }

    public boolean isFreeformTaskTopRun(ActivityRecord activityRecord) {
        Task rootTask = activityRecord.getRootTask();
        ActivityRecord rootTaskTopRun = rootTask != null ? rootTask.topRunningActivityLocked() : null;
        return rootTaskTopRun != null && rootTask.inVivoFreeformWindowingMode() && activityRecord == rootTaskTopRun;
    }

    public boolean isFreeformEnableApps(ActivityRecord activityRecord) {
        boolean isFreeformEnableApps = activityRecord.mActivityComponent != null && this.mActivityTaskManagerService.getFreeformEnabledApp().contains(activityRecord.mActivityComponent.getPackageName());
        Task task = activityRecord.getTask();
        boolean isTaskStartedByFreeformEnableApps = (task == null || task.realActivity == null || !this.mActivityTaskManagerService.getFreeformEnabledApp().contains(task.realActivity.getPackageName())) ? false : true;
        boolean isFreeformTaskTopRun = isFreeformTaskTopRun(activityRecord);
        if (isFreeformEnableApps) {
            return true;
        }
        return isTaskStartedByFreeformEnableApps && (activityRecord.inVivoFreeformWindowingMode() || isFreeformTaskTopRun);
    }

    public boolean isAuthorizedLoginFreeFormEnable() {
        return this.mVivoFreeformActivityManager.isAuthorizedLoginFreeFormEnable();
    }

    public boolean isSystemShareFreeFormEnable() {
        return this.mVivoFreeformActivityManager.isSystemShareFreeFormEnable();
    }

    public boolean isDragDeleteUpSlide() {
        return this.mVivoFreeformActivityManager.isDragDeleteUpSlide();
    }

    public void maxiMizeWindowVivoFreeformMode(IBinder token, boolean maxi, String way) {
        this.mVivoFreeformActivityManager.maxiMizeWindowVivoFreeformMode(token, maxi, way);
    }

    public boolean blockSplitHintArea() {
        return this.mBlockSplitHintArea;
    }

    public void setBlockSplitHintArea(boolean blockSplitHintArea) {
        this.mBlockSplitHintArea = blockSplitHintArea;
    }

    public void startActivityToVivoFreeformTask(String pkgName, Intent intent, String callingPkgName, int uid) throws Resources.NotFoundException, PackageManager.NameNotFoundException {
        this.mVivoFreeformActivityManager.startActivityToVivoFreeformTask(pkgName, intent, callingPkgName, uid);
    }

    public void checkAndLaunchToVivoFreeformIfNeed(String callingPkg, int realCallingPid, Task targetTask) {
        Task topFreeformTask;
        if ("com.vivo.browser".equals(callingPkg) && targetTask != null && (topFreeformTask = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getTopVivoFreeformRootTask()) != null && topFreeformTask.getWindowingMode() == 106 && topFreeformTask.isVisible() && !topFreeformTask.isVivoFreeformMiniWindowMode() && realCallingPid > 0 && topFreeformTask != targetTask) {
            int count = topFreeformTask.getChildCount();
            for (int i = 0; i < count; i++) {
                ActivityRecord activityRecord = topFreeformTask.getChildAt(i).asActivityRecord();
                if (activityRecord != null && activityRecord.getPid() == realCallingPid) {
                    targetTask.setWindowingMode(106);
                    targetTask.mLastNonFullscreenBounds = new Rect(topFreeformTask.getBounds());
                    VSlog.d(TAG, "check and launch to freeform:" + topFreeformTask.getBounds());
                    return;
                }
            }
        }
    }

    public IVivoFreeformManager getVivoFreeformManagerService() {
        return this.mVivoFreeformManagerService;
    }

    public boolean isInOpeningVivoFreeform(String pkgName) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mActivityTaskManagerService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Task topFreeformTask = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getTopVivoFreeformRootTask();
                if (this.mActivityTaskManagerService.getTransitionController() == null || !this.mActivityTaskManagerService.getTransitionController().isInOpeningVivoFreeform(topFreeformTask) || topFreeformTask == null || topFreeformTask.getTopMostActivity() == null || pkgName == null || !pkgName.equals(topFreeformTask.getTopMostActivity().packageName)) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return false;
                }
                VSlog.d(TAG, "isInOpeningVivoFreeform pkgName = " + pkgName + " " + Debug.getCallers(5));
                WindowManagerService.resetPriorityAfterLockedSection();
                return true;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public void onUpdateTopApp(ActivityRecord topResumedActivity) {
        if (this.mNotificationService == null) {
            this.mNotificationService = (NotificationManagerInternal) LocalServices.getService(NotificationManagerInternal.class);
        }
        if (this.mNotificationService != null) {
            this.mNotificationService.onUpdateTopApp(topResumedActivity);
        }
    }

    public String[] overrideArgsForMultiLandsWin(ProcessRecord app, String[] entryPointArgs, String hostingType) {
        if (app == null || app.info == null || app.info.packageName == null) {
            VSlog.e(TAG, "overrideArgsForMultiLandsWin error, null");
            return entryPointArgs;
        }
        if (!VivoMwUtils.ENABLED && !VivoMwUtils.IS_SUPPORT_VIRTUAL_MULTI_LANDSCAPE) {
            return entryPointArgs;
        }
        int displayId = findRealStartDisplayIdForMultiLands(app);
        VivoMultiLandsWindowService mlService = VivoMultiLandsWindowService.getInstance(displayId);
        if (mlService != null) {
            String[] magicWindowEntryPointArgs = {"", "", "", "", "", "", ""};
            mlService.overrideArgsForMultiLandsWin(app.info.packageName, magicWindowEntryPointArgs, hostingType);
            VSlog.i(TAG, "overrideArgsForMultiLandsWin, processName:" + app.processName + ", pkgName:" + app.info.packageName);
            if (magicWindowEntryPointArgs[1].length() > 0) {
                return concat(entryPointArgs, magicWindowEntryPointArgs);
            }
        }
        return entryPointArgs;
    }

    private int findRealStartDisplayIdForMultiLands(ProcessRecord app) {
        int displayId = 0;
        for (int i = 0; i < this.mActivityTaskManagerService.mRootWindowContainer.getChildCount(); i++) {
            try {
                ActivityRecord rootAr = (ActivityRecord) Optional.ofNullable(this.mActivityTaskManagerService.mRootWindowContainer.getChildAt(i)).map(new Function() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl$$ExternalSyntheticLambda10
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return ((DisplayContent) obj).getDefaultTaskDisplayArea();
                    }
                }).map(new Function() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl$$ExternalSyntheticLambda11
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return ((TaskDisplayArea) obj).getTopRootTask();
                    }
                }).map(new Function() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl$$ExternalSyntheticLambda12
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return ((Task) obj).getRootActivity();
                    }
                }).orElse(null);
                if (rootAr != null && rootAr.app == null && !rootAr.isFinishing() && rootAr.intent != null && rootAr.intent.getComponent() != null && app.info.packageName.equals(rootAr.intent.getComponent().getPackageName()) && rootAr.getState() == ActivityRecord.State.INITIALIZING) {
                    displayId = rootAr.getDisplayId();
                    VSlog.i(TAG, "overrideArgsForMultiLandsWin find root activity:" + rootAr + " displayId = " + displayId);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "overrideArgsForMultiLandsWin find root fail : " + e.getMessage());
            }
        }
        return displayId;
    }

    private static String[] concat(String[] first, String[] second) {
        String[] result = new String[first.length + second.length];
        System.arraycopy(first, 0, result, 0, first.length);
        System.arraycopy(second, 0, result, first.length, second.length);
        return result;
    }

    public void setActivityController(IActivityController controller, boolean imAMonkey) {
        try {
            ((SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class)).setActivityController(controller, imAMonkey);
        } catch (Exception e) {
            VLog.d(TAG, "setActivityController cause exception: " + e);
        }
    }

    public boolean checkVivoPermission(Intent intent) {
        String action = intent.getAction();
        if ("android.media.action.VIDEO_CAPTURE".equals(action)) {
            return VivoPermissionManager.checkCallingVivoPermission("android.permission.CAMERA");
        }
        if ("android.media.action.IMAGE_CAPTURE".equals(action)) {
            return VivoPermissionManager.checkCallingVivoPermission("android.permission.CAMERA");
        }
        if ("android.intent.action.CALL".equals(action)) {
            return VivoPermissionManager.checkCallingVivoPermission("android.permission.CALL_PHONE");
        }
        if ("android.bluetooth.adapter.action.REQUEST_ENABLE".equals(action) || "android.bluetooth.adapter.action.REQUEST_DISABLE".equals(action)) {
            return VivoPermissionManager.checkCallingVivoPermission("android.permission.BLUETOOTH_CONNECT");
        }
        return true;
    }

    public void registerActivityObserverCompat(IActivityObserverCompat observer) {
        VSlog.i(TAG, "registerCompat activity observer");
        if (observer == null) {
            VSlog.w(TAG, "registerCompat observer is null");
        } else {
            this.mActivityObserverCompat.register(observer);
        }
    }

    public void unregisterActivityObserverCompat(IActivityObserverCompat observer) {
        VSlog.i(TAG, "unregisterCompat activity observer");
        if (observer == null) {
            VSlog.w(TAG, "unregisterCompat observer is null");
        } else {
            this.mActivityObserverCompat.unregister(observer);
        }
    }

    public boolean isActivityObserverResumedActivities(IBinder token) {
        return this.mActivityObserverResumedActivitiesRecord.contains(token);
    }

    public void removeActivityObserverResumedActivity(IBinder token) {
        this.mActivityObserverResumedActivitiesRecord.remove(token);
    }

    public void onActivityStateChanged(IBinder token, int state) {
        VSlog.i(TAG, "activity state: " + state);
        if (this.mActivityObserverCompat == null) {
            VSlog.i(TAG, "mActivityObserverCompat is null, so return");
            return;
        }
        ActivityRecord record = ActivityRecord.forTokenLocked(token);
        if (record == null) {
            VSlog.i(TAG, "ActivityRecord is null, so return");
            return;
        }
        ComponentName name = record.mActivityComponent;
        if (name == null) {
            VSlog.i(TAG, "record.mActivityComponent is null, so return");
            return;
        }
        ActivityRecord topActivityRecord = this.mActivityTaskManagerService.mTopActivityRecord;
        VSlog.i(TAG, "componentName name: " + name + ", topActivityRecord: " + topActivityRecord);
        traceActivityState(token, state, topActivityRecord);
        if (state == 0 && topActivityRecord != null && !name.equals(topActivityRecord.mActivityComponent)) {
            VSlog.i(TAG, "RESUMED not top, so return");
            return;
        }
        WindowProcessController process = record.app;
        if (process == null) {
            VSlog.i(TAG, "WindowProcessController is null, so return");
            return;
        }
        int pid = process.getPid();
        int uid = process.mUid;
        if (state == 0) {
            this.mActivityObserverResumedActivitiesRecord.add(token);
        } else if (state == 1) {
            this.mActivityObserverResumedActivitiesRecord.remove(token);
        }
        broadcastObserverCompat(state, name, pid, uid);
    }

    private void broadcastObserverCompat(int state, ComponentName name, int pid, int uid) {
        int count = this.mActivityObserverCompat.beginBroadcast();
        for (int i = 0; i < count; i++) {
            IActivityObserverCompat observer = (IActivityObserverCompat) this.mActivityObserverCompat.getBroadcastItem(i);
            if (observer != null) {
                switch (state) {
                    case 0:
                        observer.activityResumed(pid, uid, name);
                        break;
                    case 1:
                        try {
                            observer.activityPaused(pid, uid, name);
                            break;
                        } catch (RemoteException e) {
                            VSlog.e(TAG, "broadcastObserverCompat RemoteException:", e);
                            unregisterActivityObserverCompat(observer);
                            break;
                        }
                }
            }
        }
        this.mActivityObserverCompat.finishBroadcast();
    }

    private ActivityRecord checkCurrentActivity(ComponentName name, ActivityRecord activity) {
        if (name.equals(activity.mActivityComponent)) {
            return activity;
        }
        return null;
    }

    private ActivityRecord checkLastResumedActivity(ComponentName name) {
        if (this.mActivityTaskManagerService.mLastResumedActivity != null && name.equals(this.mActivityTaskManagerService.mLastResumedActivity.mActivityComponent)) {
            return this.mActivityTaskManagerService.mLastResumedActivity;
        }
        return null;
    }

    private ActivityRecord checkLastActivity(ComponentName name) {
        if (this.mActivityTaskManagerService.mLastActivityRecord != null && name.equals(this.mActivityTaskManagerService.mLastActivityRecord.mActivityComponent)) {
            return this.mActivityTaskManagerService.mLastActivityRecord;
        }
        return null;
    }

    private ActivityRecord checkActivityRecord(ComponentName name, Bundle data) {
        if (name == null) {
            VSlog.d(TAG, "[checkActivityRecord] ComponentName is null");
            return null;
        }
        ActivityRecord activity = null;
        int displayId = data.getInt(VBoostEventConstants.BUNDLE_KEY_DISPLAY_ID, -1);
        if (displayId != -1) {
            activity = getTopActivityForDisplay(displayId);
            VSlog.d(TAG, "[checkActivityRecord] top activity for displayId:" + displayId + " activityRecord:" + activity);
        } else if (this.mActivityTaskManagerService.getTopDisplayFocusedRootTask() != null) {
            activity = this.mActivityTaskManagerService.getTopDisplayFocusedRootTask().topRunningActivity();
        }
        if (activity == null) {
            VSlog.d(TAG, "[checkActivityRecord] activity is null");
            return null;
        }
        ActivityRecord activity2 = checkCurrentActivity(name, activity);
        if (activity2 != null) {
            return activity2;
        }
        ActivityRecord activity3 = checkLastResumedActivity(name);
        if (activity3 != null) {
            return activity3;
        }
        ActivityRecord activity4 = checkLastActivity(name);
        if (activity4 != null) {
            return activity4;
        }
        VSlog.d(TAG, "[checkActivityRecord] not find activity");
        return null;
    }

    private IApplicationThread getActivityThread(ActivityRecord activity) {
        if (activity == null || activity.app == null) {
            return null;
        }
        return activity.app.getThread();
    }

    public boolean analyzeActivity(ComponentName name, Bundle data) {
        ActivityRecord displayedRecord = getDisplayActivityRecord(name, data);
        VSlog.d(TAG, "[analyzeActivity] displayedRecord is " + displayedRecord);
        ActivityRecord activityRecord = displayedRecord != null ? displayedRecord : checkActivityRecord(name, data);
        if (activityRecord == null) {
            VSlog.d(TAG, "[analyzeActivity] activityRecord is null, so return!");
            return false;
        }
        IApplicationThread thread = getActivityThread(activityRecord);
        if (thread == null) {
            VSlog.d(TAG, "[analyzeActivity] thread is null, so return!");
            return false;
        }
        if (data != null) {
            boolean vivoMagicWindowingMode = activityRecord.inVivoMagicWindowingMode();
            Rect vivoMagicOverrideBounds = new Rect(activityRecord.getRequestedOverrideBounds());
            data.putBoolean("vivoMagicWindowingMode", vivoMagicWindowingMode);
            data.putParcelable("vivoMagicOverrideBounds", vivoMagicOverrideBounds);
        }
        try {
            thread.analyzeActivity(data, activityRecord.appToken);
            return true;
        } catch (RemoteException e) {
            VSlog.e(TAG, "analyzeActivity RemoteException:", e);
            return false;
        }
    }

    private ActivityRecord getDisplayActivityRecord(ComponentName name, Bundle bundle) {
        boolean supportMultiWindow = bundle != null && bundle.getBoolean("supportMultiWindow");
        if (!supportMultiWindow) {
            return null;
        }
        Map<ComponentName, ActivityRecord> displayedRecordsCA = new ArrayMap<>();
        Map<IBinder, ActivityRecord> displayedRecordsIA = new ArrayMap<>();
        ArrayList<ActivityRecord> arList = getCustomizedTopActivityLocked();
        Iterator<ActivityRecord> it = arList.iterator();
        while (it.hasNext()) {
            ActivityRecord activityRecord = it.next();
            displayedRecordsCA.put(activityRecord.getActivityComponent(), activityRecord);
            displayedRecordsIA.put(activityRecord.appToken, activityRecord);
        }
        IBinder iBinder = bundle.getBinder("appToken");
        if (iBinder != null) {
            return displayedRecordsIA.get(iBinder);
        }
        if (displayedRecordsCA.isEmpty()) {
            return null;
        }
        return displayedRecordsCA.get(name);
    }

    public List<Bundle> getDisplayComponentNamesBundle() {
        List<Bundle> displayRecords = new ArrayList<>();
        ArrayList<ActivityRecord> arList = getCustomizedTopActivityLocked();
        Iterator<ActivityRecord> it = arList.iterator();
        while (it.hasNext()) {
            ActivityRecord activityRecord = it.next();
            Bundle bundle = new Bundle();
            bundle.putBinder("appToken", activityRecord.appToken);
            bundle.putBoolean("isFocusedActivityOnDisplay", activityRecord.isFocusedActivityOnDisplay());
            bundle.putParcelable("ComponentName", activityRecord.getActivityComponent());
            bundle.putParcelable("Bounds", activityRecord.getBounds());
            displayRecords.add(bundle);
        }
        return displayRecords;
    }

    public List<ComponentName> getDisplayComponentNames() {
        Map<ComponentName, ActivityRecord> displayRecords = new ArrayMap<>();
        ArrayList<ActivityRecord> arList = getCustomizedTopActivityLocked();
        Iterator<ActivityRecord> it = arList.iterator();
        while (it.hasNext()) {
            ActivityRecord activityRecord = it.next();
            displayRecords.put(activityRecord.getActivityComponent(), activityRecord);
        }
        return new ArrayList(displayRecords.keySet());
    }

    private ArrayList<ActivityRecord> getCustomizedTopActivityLocked() {
        final ArrayList<ActivityRecord> arList;
        long identity = Binder.clearCallingIdentity();
        try {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mActivityTaskManagerService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    arList = new ArrayList<>();
                    TaskDisplayArea taskDisplayArea = this.mActivityTaskManagerService.mRootWindowContainer.getDefaultTaskDisplayArea();
                    if (taskDisplayArea != null) {
                        taskDisplayArea.forAllTasks(new Consumer() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl$$ExternalSyntheticLambda2
                            @Override // java.util.function.Consumer
                            public final void accept(Object obj) {
                                VivoActivityTaskManagerServiceImpl.lambda$getCustomizedTopActivityLocked$8(arList, (Task) obj);
                            }
                        });
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
            return arList;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    static /* synthetic */ void lambda$getCustomizedTopActivityLocked$8(final ArrayList arList, Task task) {
        if (task.isLeafTask() && task.isVisible()) {
            if (CastLog.DEBUG) {
                CastLog.D("VivoActivity", "customizedTopActivity visibleTask: " + task);
            }
            if (WindowConfiguration.isVivoMagicWindowingMode(task.getWindowingMode())) {
                task.getActivity(new Predicate() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl$$ExternalSyntheticLambda13
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return VivoActivityTaskManagerServiceImpl.lambda$getCustomizedTopActivityLocked$7(arList, (ActivityRecord) obj);
                    }
                });
                return;
            }
            ActivityRecord r = task.getTopVisibleActivity();
            CastLog.D("VivoActivity", "customizedTopActivity found normalactivity: " + r);
            if (r != null) {
                arList.add(r);
            }
        }
    }

    static /* synthetic */ boolean lambda$getCustomizedTopActivityLocked$7(ArrayList arList, ActivityRecord r) {
        if (CastLog.DEBUG) {
            CastLog.D("VivoActivity", "customizedTopActivity r: " + r + " ,isResumed = " + r.isState(ActivityRecord.State.RESUMED) + " ,isExiting = " + r.mIsExiting + " ,isClientVisible = " + r.isClientVisible() + " ,isVisibleRequested = " + r.isVisibleRequested() + " ,isInteresting = " + r.isInterestingToUserLocked());
        }
        if (!r.mIsExiting && r.isClientVisible() && r.isVisibleRequested()) {
            CastLog.D("VivoActivity", "customizedTopActivity add multiactivity: " + r);
            arList.add(r);
            return false;
        }
        return false;
    }

    public void setMonkeyState(boolean isMonkey) {
        if (isMonkey != this.mIsMonkey) {
            RmsInjectorImpl.getInstance().setMonkeyState(isMonkey);
        }
        this.mIsMonkey = isMonkey;
    }

    public boolean isVgcAllow(String packageName) {
        boolean subsidylock = SystemProperties.getInt("persist.vendor.subsidylock", 1) == 0;
        if (subsidylock) {
            VSlog.d(TAG, "isVgcAllow  packageName = " + packageName + " subsidylock =" + subsidylock);
        }
        if (!subsidylock || TextUtils.isEmpty(packageName)) {
            return true;
        }
        if (this.mVivoVgcManager == null && VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
            this.mVivoVgcManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoVgcManager();
        }
        List<String> vgcAppList = this.mVivoVgcManager.getStringList("keyguard_overlay_package_whitelist", (List) null);
        return vgcAppList != null && vgcAppList.contains(packageName);
    }

    private void traceActivityState(final IBinder token, final int state, final ActivityRecord topActivityRecord) {
        if (this.mHandler == null) {
            VSlog.i(TAG, "traceActivityState mHandler is null, so return");
        } else {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$traceActivityState$9(token, state, topActivityRecord);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$traceActivityState$9(IBinder token, int state, ActivityRecord topActivityRecord) {
        WindowProcessController process;
        ActivityRecord record = ActivityRecord.forTokenLocked(token);
        if (record == null || (process = record.app) == null) {
            return;
        }
        if (this.mActivityStateInfo == null) {
            this.mActivityStateInfo = new Bundle();
        } else {
            this.mActivityStateInfo.clear();
        }
        ComponentName name = record.mActivityComponent;
        this.mActivityStateInfo.putInt(KEY_STATE, state);
        this.mActivityStateInfo.putInt("pid", process.getPid());
        this.mActivityStateInfo.putInt("uid", process.mUid);
        this.mActivityStateInfo.putParcelable(KEY_COMPONENT, name);
        this.mActivityStateInfo.putParcelable(KEY_INTENT, record.intent);
        this.mActivityStateInfo.putString(KEY_CALLING_PACKAGE, getCallingPackage(record));
        this.mActivityStateInfo.putInt(KEY_CALLING_PID, record.getCallingPid());
        this.mActivityStateInfo.putInt(KEY_USERID, record.mUserId);
        this.mActivityStateInfo.putInt("version", 2);
        this.mActivityStateInfo.putInt(KEY_WINDOWING_MODE, record.getWindowingMode());
        this.mActivityStateInfo.putString("reason", "onActivityStateChanged");
        ComponentName nameTop = topActivityRecord == null ? null : topActivityRecord.mActivityComponent;
        if (name != null && nameTop != null && !name.equals(nameTop)) {
            this.mActivityStateInfo.putParcelable(KEY_TOP_COMPONENT, nameTop);
        }
        AIEngineServer.getInstance().transfer(1, this.mActivityStateInfo);
    }

    public IVivoSplitScreenManager getVivoSplitScreenManager() {
        return this.mVivoSplitScreenManager;
    }

    public void recordRecentsAnimCaller(int callingPid, int callingUid) {
        WindowProcessController proc = this.mActivityTaskManagerService.mProcessMap.getProcess(callingPid);
        if (proc != null && proc.mUid == callingUid) {
            this.mRecentsPkgName = proc.mInfo.packageName;
        } else {
            this.mRecentsPkgName = null;
        }
    }

    public String getRecentsAnimCallerPkgName() {
        return this.mRecentsPkgName;
    }

    private final class GameModeSettingObserver extends ContentObserver {
        private final Uri isGameModeOpenUri;
        private final Uri isGameStateUri;

        public GameModeSettingObserver(Handler handler) {
            super(handler);
            this.isGameModeOpenUri = Settings.System.getUriFor(VivoAIKeyExtend.GAME_DISTURB_ENABLED);
            this.isGameStateUri = Settings.System.getUriFor("is_game_mode");
            ContentResolver resolver = VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mContext.getContentResolver();
            resolver.registerContentObserver(this.isGameModeOpenUri, false, this, -1);
            int value = Settings.System.getIntForUser(VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mContext.getContentResolver(), VivoAIKeyExtend.GAME_DISTURB_ENABLED, 1, -2);
            VivoActivityTaskManagerServiceImpl.this.isGameModeOpen = value == 1;
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri, int userId) {
            if (this.isGameModeOpenUri.equals(uri)) {
                int value = Settings.System.getIntForUser(VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mContext.getContentResolver(), VivoAIKeyExtend.GAME_DISTURB_ENABLED, 1, -2);
                VivoActivityTaskManagerServiceImpl.this.isGameModeOpen = value == 1;
            }
        }
    }

    public boolean isGameModeOpen() {
        return this.isGameModeOpen;
    }

    public boolean notifyActivityColdStarting(ActivityRecord next) {
        ProcessRecord processRecord;
        boolean isGameModeOpen = this.mActivityTaskManagerService.isGameModeOpen();
        VSlog.d(TAG, "notifyActivityColdStarting next:" + next + " isGameModeOpen:" + isGameModeOpen + " mGameModeController:" + this.mGameModeController);
        if (isGameModeOpen) {
            boolean exist = false;
            boolean isActivityType = false;
            boolean needNotify = false;
            WindowProcessController wpc = this.mActivityTaskManagerService.getProcessController(next.processName, next.info.applicationInfo.uid);
            if (wpc != null && wpc.hasThread()) {
                exist = true;
                ProcessRecord processRecord2 = (ProcessRecord) wpc.mOwner;
                if (processRecord2 != null && processRecord2.getVivoProcessRecord().getHostingRecord() != null && processRecord2.getVivoProcessRecord().getHostingRecord().getType() != null && processRecord2.getVivoProcessRecord().getHostingRecord().getType().contains(VivoFirewall.TYPE_ACTIVITY)) {
                    isActivityType = true;
                }
            }
            if (!this.mActivityTaskManagerService.mControllerIsAMonkey && this.mGameModeController != null) {
                if (!exist) {
                    needNotify = true;
                } else if (exist && !isActivityType && (processRecord = (ProcessRecord) wpc.mOwner) != null && processRecord.getVivoProcessRecord() != null && !processRecord.getVivoProcessRecord().getColdStartAlreadyNotify()) {
                    processRecord.getVivoProcessRecord().setColdStartAlreadyNotify(true);
                    needNotify = true;
                }
                if (needNotify) {
                    try {
                        VSlog.i(TAG, "activityColdStarting processName=" + next.processName);
                        this.mGameModeController.activityColdStarting((Intent) null, next.processName, (Bundle) null);
                    } catch (RemoteException e) {
                    }
                }
            }
            return needNotify;
        }
        return false;
    }

    public void notifyActivityScreenshot(ActivityRecord prev) {
        if (!this.mActivityTaskManagerService.mControllerIsAMonkey && this.mGameModeController != null) {
            try {
                VSlog.i(TAG, "activityScreenshot activity=" + prev.mActivityComponent + " " + Debug.getCaller());
                this.mGameModeController.activityScreenshot(prev.mActivityComponent);
            } catch (RemoteException e) {
            }
        }
    }

    public void setGameModeController(IGameModeController controller) {
        this.mActivityTaskManagerService.mAmInternal.enforceCallingPermission("android.permission.SET_ACTIVITY_WATCHER", "setGameModeController()");
        WindowManagerGlobalLock globalLock = this.mActivityTaskManagerService.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                this.mGameModeController = controller;
                int controllerPid = this.mGameModeController != null ? Binder.getCallingPid() : 0;
                VSlog.i(TAG, "GameModeController pid : " + controllerPid);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public IGameModeController getGameModeController() {
        return this.mGameModeController;
    }

    private final class DownloadGuideSettingObserver extends ContentObserver {
        private final Uri isDownloadGuideOpenUri;

        public DownloadGuideSettingObserver(Handler handler) {
            super(handler);
            this.isDownloadGuideOpenUri = Settings.Global.getUriFor("official_download_guide_switch");
            ContentResolver resolver = VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mContext.getContentResolver();
            resolver.registerContentObserver(this.isDownloadGuideOpenUri, false, this, -1);
            int value = Settings.Global.getInt(VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mContext.getContentResolver(), "official_download_guide_switch", 0);
            VivoActivityTaskManagerServiceImpl.this.isDownloadGuideOpen = value == 1;
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri, int userId) {
            if (this.isDownloadGuideOpenUri.equals(uri)) {
                int value = Settings.Global.getInt(VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mContext.getContentResolver(), "official_download_guide_switch", 0);
                VivoActivityTaskManagerServiceImpl.this.isDownloadGuideOpen = value == 1;
            }
        }
    }

    public boolean isDownloadGuideOpen() {
        return this.isDownloadGuideOpen;
    }

    private void setDownloadGuideSupport() {
        UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$setDownloadGuideSupport$10();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setDownloadGuideSupport$10() {
        if (Settings.Global.getInt(this.mActivityTaskManagerService.mContext.getContentResolver(), "settings_rom_support_official_guide_dialog", -1) == -1) {
            Settings.Global.putInt(this.mActivityTaskManagerService.mContext.getContentResolver(), "settings_rom_support_official_guide_dialog", 1);
        }
    }

    private final class MonkeyRunningSettingObserver extends ContentObserver {
        private final Uri isMonkeyRunningUri;

        public MonkeyRunningSettingObserver(Handler handler) {
            super(handler);
            this.isMonkeyRunningUri = Settings.Secure.getUriFor("vivo_monkey_test");
            ContentResolver resolver = VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mContext.getContentResolver();
            resolver.registerContentObserver(this.isMonkeyRunningUri, false, this, -1);
            int value = Settings.Secure.getIntForUser(VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mContext.getContentResolver(), "vivo_monkey_test", 0, -2);
            VivoActivityTaskManagerServiceImpl.this.isMonkeyRunning = value == 1;
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri, int userId) {
            if (this.isMonkeyRunningUri.equals(uri)) {
                int value = Settings.Secure.getIntForUser(VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mContext.getContentResolver(), "vivo_monkey_test", 0, -2);
                VivoActivityTaskManagerServiceImpl.this.isMonkeyRunning = value == 1;
            }
        }
    }

    public boolean isMonkeyRunning() {
        return this.isMonkeyRunning;
    }

    private String getCallingPackage(ActivityRecord activityRecord) {
        ProcessInfo processInfo;
        int callingPid = activityRecord.getCallingPid();
        String callingPackage = activityRecord.getCallingPackage();
        if (callingPid > 0 && TextUtils.isEmpty(callingPackage) && (processInfo = AppManager.getInstance().getProcessInfo(callingPid)) != null) {
            return processInfo.mPkgName;
        }
        return callingPackage;
    }

    public void addFloatingLRApplication(String processName, IApplicationThread applicationThread) {
        if (IVivoBlurRender.useFloatingLayerRecorder(processName)) {
            this.mFloatingLRApplications.put(processName, applicationThread);
        }
    }

    public IApplicationThread removeFloatingLRApplication(String processName) {
        return this.mFloatingLRApplications.remove(processName);
    }

    public IApplicationThread getFloatingLRApplication(String processName) {
        return this.mFloatingLRApplications.get(processName);
    }

    public void clearFloatingLRApplications() {
        this.mFloatingLRApplications.clear();
    }

    public void notifyWallpaperVisibilityChangedToFloatingLR(boolean visible, SurfaceControl surfaceControl, Rect wallpaperFrame) {
        try {
            for (IApplicationThread applicationThread : this.mFloatingLRApplications.values()) {
                if (applicationThread != null) {
                    applicationThread.onWallpaperVisibilityChanged(visible, surfaceControl, wallpaperFrame);
                }
            }
        } catch (RemoteException e) {
        }
    }

    public void initSpaceSystemData() {
        this.mSpaceSystemDataObserver = new SpaceSystemDataObserver(UnifiedConfigThread.getHandler(), this.mActivityTaskManagerService.mContext);
        this.mSpaceSystemDataObserver.init();
    }

    class SpaceSystemDataObserver extends ContentObserver {
        private final Context mContext;

        public SpaceSystemDataObserver(Handler handler, Context context) {
            super(handler);
            this.mContext = context;
        }

        public void init() {
            UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl.SpaceSystemDataObserver.1
                @Override // java.lang.Runnable
                public void run() {
                    SpaceSystemDataObserver.this.mContext.getContentResolver().registerContentObserverAsUser(Settings.System.getUriFor("realtime_blur_state"), false, SpaceSystemDataObserver.this, UserHandle.ALL);
                }
            });
        }

        private void update() {
            try {
                boolean mode = Settings.System.getIntForUser(this.mContext.getContentResolver(), "realtime_blur_state", ActivityManager.getCurrentUser()) == 1;
                VSlog.d(VivoActivityTaskManagerServiceImpl.TAG, "update ssmode: " + mode + ",CurrentUser:" + ActivityManager.getCurrentUser());
                Configuration tempConfig = new Configuration();
                tempConfig.ssMode = mode ? 2 : 1;
                VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.spaceChaned = true;
                VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.updateConfiguration(tempConfig);
                VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.spaceChaned = false;
            } catch (Exception e) {
                VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.spaceChaned = false;
                VSlog.w(VivoActivityTaskManagerServiceImpl.TAG, "updateSpaceSystemMode: ", e);
            }
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri, int flags) {
            VSlog.d(VivoActivityTaskManagerServiceImpl.TAG, "onChange selfChange: " + selfChange + ",uri:" + uri + ",flags:" + flags);
            if (flags == ActivityManager.getCurrentUser()) {
                update();
            }
        }
    }

    public void onUserSwitching(int from, final int to) {
        UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoActivityTaskManagerServiceImpl.5
            @Override // java.lang.Runnable
            public void run() {
                try {
                    int mCurrentUser = to;
                    int mCurrentUser2 = mCurrentUser == 999 ? 0 : mCurrentUser;
                    boolean mode = Settings.System.getIntForUser(VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.mContext.getContentResolver(), "realtime_blur_state", mCurrentUser2) == 1;
                    VSlog.d(VivoActivityTaskManagerServiceImpl.TAG, "onUserSwitching: update ssmode: " + mode + ",CurrentUser:" + mCurrentUser2);
                    Configuration tempConfig = new Configuration();
                    tempConfig.ssMode = mode ? 2 : 1;
                    VivoActivityTaskManagerServiceImpl.this.mActivityTaskManagerService.updateConfiguration(tempConfig);
                } catch (Exception e) {
                    VSlog.w(VivoActivityTaskManagerServiceImpl.TAG, "updateSpaceSystemMode: ", e);
                }
            }
        });
    }
}
