package com.vivo.services.game;

import android.app.ActivityManager;
import android.app.ActivityTaskManager;
import android.app.IApplicationThread;
import android.app.IVivoProcessObserver;
import android.app.WindowConfiguration;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.database.ContentObserver;
import android.graphics.Point;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.PackageUtils;
import android.util.SparseArray;
import android.view.Display;
import android.view.IWindowManager;
import android.view.KeyEvent;
import com.android.server.SystemService;
import com.android.server.am.ProcessRecord;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.game.IGameManager;
import com.vivo.game.IGameManagerCallback;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.game.db.DbManager;
import com.vivo.services.game.memc.MEMCController;
import com.vivo.services.game.sr.VSRController;
import com.vivo.services.game.touch.TouchOptimizer;
import com.vivo.services.game.vaa.VAAController;
import com.vivo.services.rms.GameOptManager;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.display.scene.InteractionScene;
import java.io.BufferedReader;
import java.io.FileDescriptor;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Locale;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class GameManagerService extends IGameManager.Stub implements ProcessInfo.StateChangeListener, GameOptManager.GameSdkInfoListener {
    private static final String ACTION_BBKLOG_CHANGED = "android.vivo.bbklog.action.CHANGED";
    private static final String ACTION_OS_SEC_STATE_CHANGE = "vivo.action.kmirror.OS_SEC_STATE_CHANGE";
    private static final String CMDLINE_ADBD = "/apex/com.android.adbd/bin/adbd";
    private static final String CMDLINE_VUSBD = "/system/bin/vusbd";
    private static final int DEFAULT_DISPLAY_DENSITY = 480;
    private static final int DEFAULT_DISPLAY_HEIGHT = 2400;
    private static final int DEFAULT_DISPLAY_WIDTH = 1080;
    private static final String DEFAULT_GAME_LIB_PATH = "/system/app/GameLib/GameLib.apk";
    private static final int FUNCTION_MEMC = 2;
    private static final int FUNCTION_VAA = 3;
    private static final int FUNCTION_VSR = 1;
    private static final String GAME_LIB_PACKAGE_NAME = "com.vivo.gamelib";
    private static final String GAME_PLUS_MODE_KEY = "game_plus_mode_key";
    private static final String IN_MULTI_WINDOW = "in_multi_window";
    private static final String IRISKMONITORSERVICE_DESCRIPTOR = "com.vivo.vms.services.IRiskMonitorService";
    private static final String SDK_GAME_TARGET_FPS = "sdk_game_target_fps";
    private static final String SERVICE_NAME = "game_manager";
    private static final String TAG = "GameManagerService";
    private static final int TRANSACTION_commandInvoke = 1;
    private static final String VMS_PACKAGE_NAME = "com.vivo.vms";
    private static final String VMS_RISK_MONITOR_SERVICE_ACTION = "com.vivo.intent.action.VMS_RISK_MONITOR_SERVICE";
    private final Context mContext;
    private final DbManager mDbManager;
    private DisplayManager mDisplayManager;
    private final H mH;
    private final Handler mH_Async;
    private final MEMCController mMEMCController;
    private final MonsterPlusModeObserver mMonsterPlusModeObserver;
    private final MultiWindowObserver mMultiWindowObserver;
    private IBinder mRiskMonitorBinder;
    private final SdkGameTargetFpsObserver mSdkGameTargetFpsObserver;
    private final TouchOptimizer mTouchOptimizer;
    private final VAAController mVAAController;
    private final VSRController mVSRController;
    private IWindowManager mWindowManager;
    public static boolean DEBUG = "yes".equals(SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private static final boolean DEBUG_GAME_SDK_INFO = SystemProperties.getBoolean("persist.game.debug.game_sdk_info", false);
    public static final boolean SUPPORT_MONSTER_PLUS_MODE = SystemProperties.getBoolean("ro.vivo.support_monster_plus", false);
    public static final boolean SUPPORT_MONSTER_PLUS_MODE_COMBINE = SystemProperties.getBoolean("ro.vivo.support_monster_plus_combine", false);
    private static final boolean CHECK_DEVICE_SECURITY = MEMCController.SUPPORT_MEMC_VIVO;
    private boolean mSystemReady = false;
    private final SparseArray<CallbackRecord> mCallbacks = new SparseArray<>();
    private String mGameLibPath = DEFAULT_GAME_LIB_PATH;
    private Display mDefaultDisplay = null;
    public int mScreenState = 2;
    public int mRefreshRate = 120;
    public String mTopFullScreenApp = null;
    public String mTopFullScreenActivity = null;
    public int mTopFullscreenAppUserId = -1;
    private ProcessInfo mTopFreeformApp = null;
    private int mTopFreeformAppPid = -1;
    private final SparseArray<String> mHasOverlayUiProcesses = new SparseArray<>();
    public boolean mInMultiWindow = false;
    public boolean mInFreeform = false;
    public boolean mHasOverlayUi = false;
    public boolean mMonsterPlusMode = false;
    public boolean mScreenRecordByMediaProjection = false;
    public boolean mScreenRecordByShell = false;
    public boolean mScreenRecord = false;
    public boolean mDeviceSecure = false;
    private boolean mUsbConfigured = false;
    public boolean mDeviceRoot = false;
    private int mPidOfVusbdOrAdbd = -1;
    public boolean mRiskMonitorServiceConnected = false;
    public String mRiskMonitorResult = null;
    public boolean mRiskCheckout = false;
    private final Runnable mBindRiskMonitorServiceRunnable = new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda5
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.lambda$new$0();
        }
    };
    private final IVivoProcessObserver mVivoProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.vivo.services.game.GameManagerService.1
        public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
        }

        public void onProcessDied(int pid, int uid, String packageName, String processName) {
            GameManagerService.this.onProcessDied(pid, uid, packageName, processName);
            GameManagerService.this.mVSRController.onProcessDied(pid, uid, packageName, processName);
            GameManagerService.this.mTouchOptimizer.onProcessDied(pid, uid, packageName, processName);
            GameManagerService.this.mMEMCController.onProcessDied(pid, uid, packageName, processName);
        }

        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
        }
    };
    private final ServiceConnection mRiskMonitorConnection = new ServiceConnection() { // from class: com.vivo.services.game.GameManagerService.2
        @Override // android.content.ServiceConnection
        public void onServiceConnected(ComponentName name, IBinder binder) {
            VSlog.i(GameManagerService.TAG, "onServiceConnected: name=" + name + ", binder=" + binder);
            GameManagerService.this.handleRiskMonitorServiceConnectedAsync(binder);
        }

        @Override // android.content.ServiceConnection
        public void onServiceDisconnected(ComponentName name) {
            VSlog.i(GameManagerService.TAG, "onServiceDisconnected: name=" + name);
            GameManagerService.this.handleRiskMonitorServiceConnectedAsync(null);
        }
    };

    public static native void nativeSetOverrideFrameRate(int i, float f);

    public static class Lifecycle extends SystemService {
        private final GameManagerService mService;

        public Lifecycle(Context context) {
            super(context);
            this.mService = new GameManagerService(context);
        }

        public void onStart() {
            publishBinderService(GameManagerService.SERVICE_NAME, this.mService);
        }
    }

    public GameManagerService(Context context) {
        this.mContext = context;
        HandlerThread thread = new HandlerThread("GameManager");
        thread.start();
        Looper looper = thread.getLooper();
        TemperatureHelper.getInstance().init(context, looper);
        this.mH = new H(looper);
        this.mMultiWindowObserver = new MultiWindowObserver(this.mH);
        this.mMonsterPlusModeObserver = new MonsterPlusModeObserver(this.mH);
        this.mSdkGameTargetFpsObserver = new SdkGameTargetFpsObserver(this.mH);
        HandlerThread threadAsync = new HandlerThread("GameManagerAsync");
        threadAsync.start();
        this.mH_Async = new Handler(threadAsync.getLooper());
        this.mVSRController = new VSRController(this, context, looper);
        this.mTouchOptimizer = new TouchOptimizer(this, context, looper);
        this.mMEMCController = new MEMCController(this, context, looper);
        this.mVAAController = new VAAController(this, context, looper);
        this.mDbManager = new DbManager(this, context, looper, this.mVSRController, this.mTouchOptimizer, this.mMEMCController, this.mVAAController);
        GameInjectorImpl.getInstance().initService(this);
    }

    public void systemReady() {
        this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() throws PackageManager.NameNotFoundException {
                this.f$0.lambda$systemReady$1();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$systemReady$1() throws PackageManager.NameNotFoundException {
        if (this.mSystemReady) {
            return;
        }
        this.mSystemReady = true;
        registerReceiver();
        updateGameLibPath();
        registerVivoProcessObserver();
        registerDisplayListener();
        updateMultiWindowState();
        registerMultiWindowObserver();
        if (SUPPORT_MONSTER_PLUS_MODE) {
            updateMonsterPlusMode();
            registerMonsterPlusModeObserver();
        }
        registerSdkGameTargetFpsObserver();
        addGameSdkInfoListener();
        if (CHECK_DEVICE_SECURITY) {
            updateDeviceRootStatusAsync();
        }
        if (CHECK_DEVICE_SECURITY) {
            bindRiskMonitorServiceAsync(0L);
        }
        this.mVSRController.systemReady();
        this.mDbManager.systemReady();
        this.mTouchOptimizer.systemReady();
        this.mMEMCController.systemReady();
        this.mVAAController.systemReady();
    }

    private void registerReceiver() {
        GameReceiver gameReceiver = new GameReceiver();
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.vivo.bbklog.action.CHANGED");
        intentFilter.addAction("android.hardware.usb.action.USB_STATE");
        intentFilter.addAction(ACTION_OS_SEC_STATE_CHANGE);
        this.mContext.registerReceiver(gameReceiver, intentFilter, null, this.mH, 2);
        IntentFilter intentFilter2 = new IntentFilter();
        intentFilter2.addDataScheme("package");
        intentFilter2.addAction("android.intent.action.PACKAGE_ADDED");
        intentFilter2.addAction("android.intent.action.PACKAGE_REMOVED");
        this.mContext.registerReceiver(gameReceiver, intentFilter2, null, this.mH, 2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateGameLibPath() throws PackageManager.NameNotFoundException {
        try {
            ApplicationInfo info = this.mContext.getPackageManager().getApplicationInfo(GAME_LIB_PACKAGE_NAME, 0);
            if (info != null) {
                this.mGameLibPath = info.sourceDir;
                VSlog.i(TAG, "updateGameLibPath: mGameLibPath=" + this.mGameLibPath);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "updateGameLibPath: msg=" + e.getMessage());
        }
    }

    private void registerVivoProcessObserver() {
        try {
            ActivityManager.getService().registerVivoProcessObserver(this.mVivoProcessObserver, 4);
        } catch (Exception e) {
            VSlog.e(TAG, "registerVivoProcessObserver: msg=" + e.getMessage());
        }
    }

    private void registerDisplayListener() {
        try {
            if (this.mDisplayManager == null) {
                this.mDisplayManager = (DisplayManager) this.mContext.getSystemService(DisplayManager.class);
            }
            if (this.mDisplayManager != null) {
                this.mDisplayManager.registerDisplayListener(new DisplayListenerImpl(), this.mH);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "registerDisplayListener: msg=" + e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateMultiWindowState() {
        boolean inMultiWindow = Settings.System.getInt(this.mContext.getContentResolver(), IN_MULTI_WINDOW, 0) == 1;
        if (inMultiWindow == this.mInMultiWindow) {
            return;
        }
        this.mInMultiWindow = inMultiWindow;
        if (DEBUG) {
            VSlog.i(TAG, "updateMultiWindowState: mInMultiWindow=" + this.mInMultiWindow);
        }
        if (this.mInMultiWindow) {
            this.mTopFullScreenApp = null;
            this.mTopFullScreenActivity = null;
            this.mTopFullscreenAppUserId = -1;
            onTopFullScreenAppChanged();
        } else {
            lambda$updateTopFullscreenAppAsync$3();
        }
        this.mTouchOptimizer.onMultiWindowStateChanged();
    }

    private void registerMultiWindowObserver() {
        ContentResolver cr = this.mContext.getContentResolver();
        if (cr != null) {
            cr.registerContentObserver(Settings.System.getUriFor(IN_MULTI_WINDOW), false, this.mMultiWindowObserver);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateMonsterPlusMode() {
        boolean monsterPlusMode = Settings.System.getInt(this.mContext.getContentResolver(), GAME_PLUS_MODE_KEY, 0) == 1;
        if (this.mMonsterPlusMode == monsterPlusMode) {
            return;
        }
        this.mMonsterPlusMode = monsterPlusMode;
        this.mVSRController.onMonsterPlusModeChanged(monsterPlusMode);
        this.mMEMCController.onMonsterPlusModeChanged(monsterPlusMode);
        if (DEBUG) {
            VSlog.i(TAG, "updateMonsterPlusMode: mMonsterPlusMode=" + this.mMonsterPlusMode);
        }
    }

    private void registerMonsterPlusModeObserver() {
        ContentResolver cr = this.mContext.getContentResolver();
        if (cr != null) {
            cr.registerContentObserver(Settings.System.getUriFor(GAME_PLUS_MODE_KEY), false, this.mMonsterPlusModeObserver);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSdkGameTargetFps() throws NumberFormatException {
        String[] values;
        String sdkGameTargetFpsValue = Settings.System.getString(this.mContext.getContentResolver(), SDK_GAME_TARGET_FPS);
        VSlog.i(TAG, "updateSdkGameTargetFps: value=" + sdkGameTargetFpsValue);
        if (TextUtils.isEmpty(sdkGameTargetFpsValue) || (values = sdkGameTargetFpsValue.split("_")) == null || values.length < 3) {
            return;
        }
        String pkgName = values[0];
        String pidStr = values[1];
        String fpsStr = values[2];
        if (TextUtils.isEmpty(pkgName) || TextUtils.isEmpty(pidStr) || TextUtils.isEmpty(fpsStr)) {
            return;
        }
        try {
            int pid = Integer.parseInt(pidStr);
            int targetFps = Integer.parseInt(fpsStr);
            if (pid <= 0 || targetFps <= 0) {
                return;
            }
            ProcessInfo proc = AppManager.getInstance().getProcessInfo(pid);
            String pkg = proc != null ? proc.mPkgName : null;
            int uid = proc != null ? proc.mUid : -1;
            int userId = uid > 0 ? UserHandle.getUserId(uid) : -1;
            if (pkgName.equals(pkg) && userId >= 0) {
                this.mMEMCController.onSdkGameTargetFps(pkgName, userId, targetFps);
            }
        } catch (Exception e) {
        }
    }

    private void registerSdkGameTargetFpsObserver() {
        ContentResolver cr = this.mContext.getContentResolver();
        if (cr != null) {
            cr.registerContentObserver(Settings.System.getUriFor(SDK_GAME_TARGET_FPS), false, this.mSdkGameTargetFpsObserver);
        }
    }

    private void addGameSdkInfoListener() {
        GameOptManager.addGameSdkInfoListener(this);
    }

    @Override // com.vivo.services.rms.GameOptManager.GameSdkInfoListener
    public void onGameSdkInfoChange(final String pkg, final int pid, final int event, final String value) {
        if (DEBUG_GAME_SDK_INFO) {
            VSlog.i(TAG, "onGameSdkInfoChange: pkg=" + pkg + ", pid=" + pid + ", event=" + event + ", value=" + value);
        }
        this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda15
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onGameSdkInfoChange$2(pkg, pid, event, value);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onGameSdkInfoChange$2(String pkg, int pid, int event, String value) {
        this.mMEMCController.onGameSdkInfoChange(pkg, pid, event, value);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: updateTopFullscreenApp, reason: merged with bridge method [inline-methods] */
    public void lambda$updateTopFullscreenAppAsync$3() {
        ActivityTaskManager.RootTaskInfo taskInfo = null;
        try {
            taskInfo = ActivityTaskManager.getService().getRootTaskInfoOnDisplay(1, 0, 0);
        } catch (Exception e) {
        }
        ComponentName topActivity = taskInfo != null ? taskInfo.topActivity : null;
        if (topActivity != null) {
            this.mTopFullScreenApp = topActivity.getPackageName();
            this.mTopFullScreenActivity = topActivity.getClassName();
            this.mTopFullscreenAppUserId = taskInfo.userId;
            onTopFullScreenAppChanged();
        }
        if (DEBUG) {
            VSlog.i(TAG, "updateTopFullscreenApp: mTopFullScreenApp=" + this.mTopFullScreenApp + ", mTopFullScreenActivity=" + this.mTopFullScreenActivity + ", mTopFullscreenAppUserId=" + this.mTopFullscreenAppUserId);
        }
    }

    private void updateTopFullscreenAppAsync() {
        this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$updateTopFullscreenAppAsync$3();
            }
        });
    }

    void notifyActivityResumed(int displayId, String pkgName, String name, int windowingMode, ActivityRecord r) {
        if (DEBUG) {
            VSlog.i(TAG, "notifyActivityResumed: displayId=" + displayId + ", pkgName=" + pkgName + ", name=" + name + ", windowingMode=" + WindowConfiguration.windowingModeToString(windowingMode));
        }
        if (displayId == 0 && windowingMode == 1) {
            this.mTopFullScreenApp = pkgName;
            this.mTopFullScreenActivity = name;
            int uid = (r == null || r.info == null || r.info.applicationInfo == null) ? 0 : r.info.applicationInfo.uid;
            this.mTopFullscreenAppUserId = UserHandle.getUserId(uid);
            onTopFullScreenAppChanged();
        }
        if (displayId == 0 && windowingMode == 106) {
            int pid = r != null ? r.getPidForPublic() : -1;
            if (pid > 0) {
                updateTopFreeformAppAsync(pid, true);
            }
        }
    }

    private void onTopFullScreenAppChanged() {
        this.mMEMCController.onTopFullScreenAppChanged();
    }

    void notifyFreeformStatus(int displayId, ActivityRecord r, boolean begin) {
        if (displayId != 0) {
            VSlog.e(TAG, "notifyFreeformStatus: displayId=" + displayId);
            return;
        }
        if (!begin) {
            updateTopFullscreenAppAsync();
        }
        int pid = r != null ? r.getPidForPublic() : -1;
        if (pid > 0) {
            updateTopFreeformAppAsync(pid, begin);
        }
    }

    private void updateTopFreeformAppAsync(final int pid, final boolean begin) {
        if (pid > 0) {
            this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda13
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$updateTopFreeformAppAsync$4(pid, begin);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: updateTopFreeformApp, reason: merged with bridge method [inline-methods] */
    public void lambda$updateTopFreeformAppAsync$4(int pid, boolean begin) {
        ProcessInfo proc = AppManager.getInstance().getProcessInfo(pid);
        if (proc == null) {
            return;
        }
        if (begin) {
            if (this.mTopFreeformApp != proc) {
                if (this.mTopFreeformApp != null) {
                    this.mTopFreeformApp.removeStateChangedListener(this);
                }
                this.mTopFreeformApp = proc;
                this.mTopFreeformAppPid = proc.mPid;
                this.mTopFreeformApp.addStateChangedListener(this);
                updateFreeformStateAsync();
                return;
            }
            return;
        }
        if (this.mTopFreeformApp != null && this.mTopFreeformApp == proc) {
            this.mTopFreeformApp.removeStateChangedListener(this);
            this.mTopFreeformApp = null;
            this.mTopFreeformAppPid = -1;
            updateFreeformStateAsync();
        }
    }

    private void updateTopFreeformAppForProcessDiedAsync(final int pid) {
        if (pid > 0) {
            this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda11
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$updateTopFreeformAppForProcessDiedAsync$5(pid);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: updateTopFreeformAppForProcessDied, reason: merged with bridge method [inline-methods] */
    public void lambda$updateTopFreeformAppForProcessDiedAsync$5(int pid) {
        if (this.mTopFreeformAppPid == pid && pid > 0 && this.mTopFreeformApp != null) {
            this.mTopFreeformApp.removeStateChangedListener(this);
            this.mTopFreeformApp = null;
            this.mTopFreeformAppPid = -1;
            updateFreeformStateAsync();
        }
    }

    private void updateFreeformStateAsync() {
        this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$updateFreeformStateAsync$6();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: updateFreeformState, reason: merged with bridge method [inline-methods] */
    public void lambda$updateFreeformStateAsync$6() {
        boolean inFreeform = this.mTopFreeformApp != null && this.mTopFreeformApp.isVisible();
        if (this.mInFreeform != inFreeform) {
            this.mInFreeform = inFreeform;
            if (DEBUG) {
                VSlog.i(TAG, String.format("updateFreeformState: mInFreeform=%b", Boolean.valueOf(this.mInFreeform)));
            }
            this.mTouchOptimizer.onFreeformStateChanged();
        }
    }

    @Override // com.vivo.services.rms.ProcessInfo.StateChangeListener
    public void onStateChanged(int state, boolean hasState, ProcessInfo processInfo) {
        if ((state & 8) == 0) {
            return;
        }
        updateFreeformStateAsync();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onProcessDied(int pid, int uid, String packageName, String processName) {
        updateTopFreeformAppForProcessDiedAsync(pid);
        updateHasOverlayUiAsync(pid, processName, false);
    }

    void notifyHasOverlayUi(int pid, String processName, boolean hasOverlayUi) {
        updateHasOverlayUiAsync(pid, processName, hasOverlayUi);
    }

    private void updateHasOverlayUiAsync(final int pid, final String processName, final boolean hasOverlayUi) {
        if (pid > 0 && !TextUtils.isEmpty(processName) && !processName.startsWith("com.vivo.")) {
            this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda17
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$updateHasOverlayUiAsync$7(pid, processName, hasOverlayUi);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: updateHasOverlayUi, reason: merged with bridge method [inline-methods] */
    public void lambda$updateHasOverlayUiAsync$7(int pid, String processName, boolean hasOverlayUi) {
        boolean changed = false;
        if (hasOverlayUi) {
            if (!this.mHasOverlayUiProcesses.contains(pid)) {
                this.mHasOverlayUiProcesses.put(pid, processName);
                changed = true;
            }
        } else if (this.mHasOverlayUiProcesses.contains(pid)) {
            this.mHasOverlayUiProcesses.remove(pid);
            changed = true;
        }
        if (changed) {
            boolean hasOverlayUi2 = this.mHasOverlayUiProcesses.size() > 0;
            if (this.mHasOverlayUi != hasOverlayUi2) {
                this.mHasOverlayUi = hasOverlayUi2;
                if (DEBUG) {
                    VSlog.i(TAG, "updateHasOverlayUi: hasOverlayUi=" + hasOverlayUi2);
                }
                this.mTouchOptimizer.onOverlayUiStateChanged();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: updateScreenRecordStatus, reason: merged with bridge method [inline-methods] */
    public void lambda$notifyScreenRecordStatus$14(boolean begin, boolean byShell) {
        if (byShell) {
            this.mScreenRecordByShell = begin;
        } else {
            this.mScreenRecordByMediaProjection = begin;
        }
        boolean screenRecord = this.mScreenRecordByMediaProjection || this.mScreenRecordByShell;
        if (this.mScreenRecord != screenRecord) {
            this.mScreenRecord = screenRecord;
            if (DEBUG) {
                VSlog.i(TAG, "updateScreenRecordStatus: mScreenRecord=" + screenRecord);
            }
            this.mMEMCController.onScreenRecordStatusChanged();
        }
    }

    public void notifyStartHomeActivity() {
        this.mMEMCController.onStartHomeActivity();
    }

    public void notifyKeyEvent(KeyEvent event) {
        this.mMEMCController.onKeyEvent(event);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateDeviceRootStatusAsync() {
        this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() throws IOException {
                this.f$0.lambda$updateDeviceRootStatusAsync$8();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: updateDeviceRootStatus, reason: merged with bridge method [inline-methods] */
    public void lambda$updateDeviceRootStatusAsync$8() throws IOException {
        int pid;
        boolean deviceRoot = false;
        if (this.mPidOfVusbdOrAdbd > 0) {
            String cmd = getCmdline(this.mPidOfVusbdOrAdbd);
            if (cmd != null && (cmd.startsWith(CMDLINE_VUSBD) || cmd.startsWith(CMDLINE_ADBD))) {
                return;
            } else {
                this.mPidOfVusbdOrAdbd = -1;
            }
        }
        String[] cmds = {CMDLINE_VUSBD, CMDLINE_ADBD};
        int[] pids = Process.getPidsForCommands(cmds);
        if (pids != null && pids.length == 1 && (pid = pids[0]) > 0) {
            int uid = Process.getUidForPid(pid);
            if (uid == 0 || uid == 2000) {
                this.mPidOfVusbdOrAdbd = pid;
            }
            if (uid == 0) {
                deviceRoot = true;
            }
        }
        if (this.mDeviceRoot != deviceRoot) {
            this.mDeviceRoot = deviceRoot;
            VSlog.i(TAG, "updateDeviceRootStatus: mDeviceRoot=" + this.mDeviceRoot);
            updateDeviceSecureStatus();
        }
    }

    private void updateDeviceSecureStatus() {
        boolean deviceSecure = (this.mDeviceRoot || this.mRiskCheckout || !this.mRiskMonitorServiceConnected) ? false : true;
        if (this.mDeviceSecure != deviceSecure) {
            this.mDeviceSecure = deviceSecure;
            VSlog.i(TAG, "updateDeviceSecureStatus: mDeviceSecure=" + this.mDeviceSecure);
            this.mMEMCController.onDeviceSecureStatusChanged();
        }
    }

    public static String getCmdline(int pid) throws IOException {
        BufferedReader reader = null;
        String cmdline = null;
        try {
            try {
                reader = new BufferedReader(new FileReader(String.format(Locale.US, "proc/%s/cmdline", Integer.valueOf(pid))));
                cmdline = reader.readLine();
                if (cmdline != null) {
                    cmdline = cmdline.trim();
                }
                reader.close();
            } catch (Exception e) {
                if (reader != null) {
                    reader.close();
                }
            } catch (Throwable th) {
                if (reader != null) {
                    try {
                        reader.close();
                    } catch (Exception e2) {
                    }
                }
                throw th;
            }
        } catch (Exception e3) {
        }
        return cmdline;
    }

    private void bindRiskMonitorServiceAsync(long delayMillis) {
        this.mH.removeCallbacks(this.mBindRiskMonitorServiceRunnable);
        this.mH.postDelayed(this.mBindRiskMonitorServiceRunnable, delayMillis);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: bindRiskMonitorService, reason: merged with bridge method [inline-methods] */
    public void lambda$new$0() {
        try {
            Intent intent = new Intent();
            intent.setAction(VMS_RISK_MONITOR_SERVICE_ACTION);
            intent.setPackage(VMS_PACKAGE_NAME);
            this.mContext.bindService(intent, this.mRiskMonitorConnection, 1);
            bindRiskMonitorServiceAsync(VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        } catch (Exception ex) {
            VSlog.e(TAG, "bindRiskMonitorService: msg=" + ex.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleRiskMonitorServiceConnectedAsync(final IBinder binder) {
        this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$handleRiskMonitorServiceConnectedAsync$9(binder);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: handleRiskMonitorServiceConnected, reason: merged with bridge method [inline-methods] */
    public void lambda$handleRiskMonitorServiceConnectedAsync$9(IBinder binder) {
        this.mRiskMonitorBinder = binder;
        if (binder != null) {
            this.mH.removeCallbacks(this.mBindRiskMonitorServiceRunnable);
        } else {
            bindRiskMonitorServiceAsync(3000L);
        }
        this.mRiskMonitorServiceConnected = this.mRiskMonitorBinder != null;
        updateDeviceSecureStatus();
        updateRiskMonitorResultAsync();
    }

    public void updateRiskMonitorResultAsync() {
        this.mH_Async.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() throws JSONException {
                this.f$0.lambda$updateRiskMonitorResultAsync$11();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateRiskMonitorResultAsync$11() throws JSONException {
        final String result = getRiskMonitorResult();
        if (TextUtils.isEmpty(result)) {
            return;
        }
        this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda18
            @Override // java.lang.Runnable
            public final void run() throws JSONException {
                this.f$0.lambda$updateRiskMonitorResultAsync$10(result);
            }
        });
    }

    private String getRiskMonitorResult() throws JSONException {
        IBinder binder = this.mRiskMonitorBinder;
        if (binder != null) {
            try {
                JSONObject object = new JSONObject();
                object.put("case", "GPU_MEMC");
                object.put("syncGet", "true");
                String result = commandInvoke(binder, 0, object.toString(), null);
                VSlog.i(TAG, "getRiskMonitorResult: result=" + result);
                return result;
            } catch (Exception ex) {
                VSlog.e(TAG, "getRiskMonitorResult: msg=" + ex.getMessage());
            }
        }
        return null;
    }

    private String commandInvoke(IBinder binder, int cmdId, String param, String token) {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken(IRISKMONITORSERVICE_DESCRIPTOR);
                data.writeInt(cmdId);
                data.writeString(param);
                data.writeString(token);
                if (binder.transact(1, data, reply, 0)) {
                    reply.readException();
                    return reply.readString();
                }
            } catch (Exception ex) {
                VSlog.e(TAG, "commandInvoke: msg=" + ex.getMessage());
            }
            return null;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: updateRiskMonitorResult, reason: merged with bridge method [inline-methods] */
    public void lambda$updateRiskMonitorResultAsync$10(String result) throws JSONException {
        JSONObject dataObject;
        JSONObject checkResultObject;
        boolean riskCheckout = false;
        try {
            JSONObject resultObject = new JSONObject(result);
            if (resultObject.has("retCode")) {
                int retCode = resultObject.getInt("retCode");
                if (retCode == 0 && resultObject.has("data") && (dataObject = resultObject.getJSONObject("data")) != null && dataObject.has("checkResult") && (checkResultObject = dataObject.getJSONObject("checkResult")) != null) {
                    String[] keys = {"0005", "0100", "0103", "0104", "0106", "F000"};
                    int length = keys.length;
                    int i = 0;
                    while (true) {
                        if (i >= length) {
                            break;
                        }
                        String key = keys[i];
                        if (!checkResultObject.has(key) || !"1".equals(checkResultObject.getString(key))) {
                            i++;
                        } else {
                            riskCheckout = true;
                            break;
                        }
                    }
                }
            }
        } catch (Exception ex) {
            VSlog.e(TAG, "updateRiskMonitorResult: msg=" + ex.getMessage());
        }
        this.mRiskMonitorResult = result;
        if (this.mRiskCheckout != riskCheckout) {
            this.mRiskCheckout = riskCheckout;
            VSlog.i(TAG, "updateRiskMonitorResult: mRiskCheckout=" + this.mRiskCheckout);
            updateDeviceSecureStatus();
        }
    }

    public void updateCurrentMEMCPolicy() {
        this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda16
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$updateCurrentMEMCPolicy$12();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateCurrentMEMCPolicy$12() {
        this.mVSRController.onCurrentMEMCPolicyChanged();
    }

    public int getCurrentMEMCPolicy() {
        return this.mMEMCController.getCurrentMEMCPolicy();
    }

    public void updateVSREnabled() {
        this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$updateVSREnabled$13();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateVSREnabled$13() {
        this.mVAAController.onVSREnabled();
        this.mMEMCController.onVSREnabled();
    }

    public int getVSRRunning() {
        return this.mVSRController.getVSRRunning();
    }

    public byte[] readShaderContent(String shaderName) {
        String callingPackage = getCallingPackage();
        VSlog.i(TAG, "readShaderContent: shaderName=" + shaderName + ", callingPackage=" + callingPackage);
        return this.mDbManager.readShaderContent(callingPackage, shaderName);
    }

    public void reportResult(int code, String msg, int type) {
        if (!isVSRWhitelistApp()) {
            return;
        }
        String callingPackage = getCallingPackage();
        VSlog.i(TAG, "reportResult: code=" + code + ", msg=" + msg + ", type=" + type + ", callingPackage=" + callingPackage);
        this.mVSRController.notifyResult(callingPackage, UserHandle.getCallingUserId(), code, msg, type);
    }

    public boolean isVSRWhitelistApp() {
        if (!VSRController.SUPPORT_VSR) {
            return false;
        }
        return this.mVSRController.isVSRWhitelistApp(getCallingPackage());
    }

    public String getPackageName() {
        return getCallingPackage();
    }

    public int getShaderVersion() {
        if (!isVSRWhitelistApp()) {
            return -1;
        }
        String callingPackage = getCallingPackage();
        int version = this.mDbManager.getShaderVersion(callingPackage);
        VSlog.i(TAG, "getShaderVersion: version=" + version + ", callingPackage=" + callingPackage);
        return version;
    }

    public boolean isVSRPostProcessingWhitelistApp() {
        if (!VSRController.SUPPORT_VSR_POST_PROCESSING) {
            return false;
        }
        return this.mVSRController.isVSRPostProcessingWhitelistApp(getCallingPackage());
    }

    public void registerCallback(IGameManagerCallback callback) throws Exception {
        SparseArray<CallbackRecord> sparseArray;
        if (callback == null) {
            return;
        }
        boolean isWhitelistApp = isVSRWhitelistApp() || isVSRPostProcessingWhitelistApp() || isMEMCGlesWhitelistApp() || isMEMCVulkanWhitelistApp() || isVAAGlesWhitelistApp() || isVAAVulkanWhitelistApp();
        if (!isWhitelistApp) {
            return;
        }
        int callingPid = Binder.getCallingPid();
        int callingUid = Binder.getCallingUid();
        int callingUserId = UserHandle.getUserId(callingUid);
        String callingPackage = getPackageForPid(callingPid);
        String callingProcess = getProcessForPid(callingPid);
        IApplicationThread thread = getApplicationThread(callingPid);
        SparseArray<CallbackRecord> sparseArray2 = this.mCallbacks;
        synchronized (sparseArray2) {
            try {
                try {
                    if (this.mCallbacks.get(callingPid) == null) {
                        sparseArray = sparseArray2;
                        try {
                            CallbackRecord record = new CallbackRecord(callingPid, callingUid, callingPackage, callingProcess, callback, thread);
                            try {
                                IBinder binder = callback.asBinder();
                                binder.linkToDeath(record, 0);
                                this.mCallbacks.put(callingPid, record);
                                this.mVSRController.dispatchVSREnabledIfNeeded(callingPackage, callingUserId, callingPid);
                                this.mMEMCController.dispatchMEMCEnabledIfNeeded(callingPackage, callingUserId, callingPid);
                                this.mMEMCController.dispatchMEMCInfoIfNeeded(callingPackage, callingUserId, callingPid);
                                this.mVAAController.dispatchVAAEnabledIfNeeded(callingPackage, callingUserId, callingPid);
                                return;
                            } catch (Exception ex) {
                                ex.printStackTrace();
                                return;
                            }
                        } catch (Throwable th) {
                            ex = th;
                        }
                    } else {
                        try {
                        } catch (Throwable th2) {
                            ex = th2;
                            sparseArray = sparseArray2;
                        }
                    }
                } catch (Throwable th3) {
                    ex = th3;
                    sparseArray = sparseArray2;
                }
            } catch (Throwable th4) {
                ex = th4;
            }
            throw ex;
        }
    }

    public int[] getDefaultDisplayInfo() {
        long token = Binder.clearCallingIdentity();
        try {
            IWindowManager windowManager = getWindowManager();
            int width = DEFAULT_DISPLAY_WIDTH;
            int height = DEFAULT_DISPLAY_HEIGHT;
            int density = 480;
            Point initialSize = new Point();
            int baseDensity = -1;
            if (windowManager != null) {
                try {
                    windowManager.getVivoInitialDisplaySize(0, initialSize);
                    baseDensity = windowManager.getBaseDisplayDensity(0);
                } catch (Exception e) {
                }
            }
            if (initialSize.x > 0 && initialSize.y > 0 && baseDensity > 0) {
                width = initialSize.x;
                height = initialSize.y;
                density = baseDensity;
            }
            return new int[]{width, height, density};
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public void setVSRThread(int tid, boolean boost) {
        if (!isVSRPostProcessingWhitelistApp()) {
            return;
        }
        ThreadPriorityBooster.setSvpForVSRThread(Binder.getCallingPid(), tid, boost);
    }

    public String getGameLibPath() {
        String path = this.mGameLibPath;
        if (TextUtils.isEmpty(path)) {
            return DEFAULT_GAME_LIB_PATH;
        }
        return path;
    }

    public String getResourceLabel(String labelName) {
        String callingPackage = getCallingPackage();
        VSlog.i(TAG, "getResourceLabel: labelName=" + labelName + ", callingPackage=" + callingPackage);
        return this.mDbManager.getResourceLabel(callingPackage, labelName);
    }

    public boolean isTouchOptWhitelistApp() {
        if (!TouchOptimizer.SUPPORT_TOUCH_OPT) {
            return false;
        }
        return this.mTouchOptimizer.isTouchOptWhitelistApp(getCallingPackage());
    }

    public void reportRegions(int[] ids, float[] regions) {
        if (!isTouchOptWhitelistApp()) {
            return;
        }
        VSlog.i(TAG, String.format("reportRegions: callingProcess=%s, callingUserId=%d", getCallingProcess(), Integer.valueOf(UserHandle.getCallingUserId())));
        this.mTouchOptimizer.reportRegions(ids, regions);
    }

    public boolean isMEMCGlesWhitelistApp() {
        if (!MEMCController.SUPPORT_MEMC_GLES) {
            return false;
        }
        return this.mMEMCController.isMEMCGlesWhitelistApp(getCallingPackage());
    }

    public boolean isMEMCVulkanWhitelistApp() {
        if (!MEMCController.SUPPORT_MEMC_VULKAN) {
            return false;
        }
        return this.mMEMCController.isMEMCVulkanWhitelistApp(getCallingPackage());
    }

    public void notifyScreenRecordStatus(final boolean begin, final boolean byShell) {
        if (Binder.getCallingUid() == 1000) {
            this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$notifyScreenRecordStatus$14(begin, byShell);
                }
            });
        }
    }

    public void reportRecognizeTargetFps(int targetFps) {
        boolean isWhitelistApp = isMEMCGlesWhitelistApp() || isMEMCVulkanWhitelistApp();
        if (!isWhitelistApp) {
            return;
        }
        String callingPackage = getCallingPackage();
        int callingUid = Binder.getCallingUid();
        int callingPid = Binder.getCallingPid();
        this.mMEMCController.reportRecognizeTargetFps(targetFps, callingPackage, callingUid, callingPid);
        VSlog.i(TAG, "reportRecognizeTargetFps: targetFps=" + targetFps + ", callingPackage=" + callingPackage + ", callingUserId=" + UserHandle.getCallingUserId());
    }

    public byte[] getMEMCConfig(String memcConfigName) {
        boolean isWhitelistApp = isMEMCGlesWhitelistApp() || isMEMCVulkanWhitelistApp();
        if (!isWhitelistApp) {
            return null;
        }
        String callingPackage = getCallingPackage();
        VSlog.i(TAG, "getMEMCConfig: memcConfigName=" + memcConfigName + ", callingPackage=" + callingPackage + ", callingUserId=" + UserHandle.getCallingUserId());
        return this.mDbManager.getMemcConfig(callingPackage, memcConfigName);
    }

    public String getResourceLabelSet(String labelSetName) {
        String callingPackage = getCallingPackage();
        VSlog.i(TAG, "getResourceLabelSet: labelSetName=" + labelSetName + ", callingPackage=" + callingPackage + ", callingUserId=" + UserHandle.getCallingUserId());
        return this.mDbManager.getResourceLabelSet(callingPackage, labelSetName);
    }

    public byte[] getDebugData(String dataId) {
        boolean isWhitelistApp = isMEMCGlesWhitelistApp() || isMEMCVulkanWhitelistApp();
        if (!isWhitelistApp) {
            return null;
        }
        return this.mDbManager.getDebugData(getCallingPackage(), dataId);
    }

    public long queryHighLevelMipmapBinaryDataSize(String fileName) {
        if (!isVSRWhitelistApp()) {
            return -1L;
        }
        return this.mVSRController.queryHighLevelMipmapBinaryDataSize(fileName, getCallingPackage());
    }

    public byte[] queryHighLevelMipmapBinaryData(String fileName, int offset, int length) {
        if (!isVSRWhitelistApp()) {
            return null;
        }
        return this.mVSRController.queryHighLevelMipmapBinaryData(fileName, offset, length, getCallingPackage());
    }

    public void reportMEMCResult(int code, String msg) {
        boolean isWhitelistApp = isMEMCGlesWhitelistApp() || isMEMCVulkanWhitelistApp();
        if (!isWhitelistApp) {
            return;
        }
        String callingPackage = getCallingPackage();
        String codeHex = "0x" + String.format("%X", Integer.valueOf(code));
        VSlog.i(TAG, "reportMEMCResult: code=" + codeHex + ", msg=" + msg + ", callingPackage=" + callingPackage + ", callingUserId=" + UserHandle.getCallingUserId());
        this.mMEMCController.reportMEMCResult(code, msg, Binder.getCallingPid(), Binder.getCallingUid(), getCallingProcess(), callingPackage);
    }

    public boolean isVAAGlesWhitelistApp() {
        if (!VAAController.SUPPORT_VAA_GLES) {
            return false;
        }
        return this.mVAAController.isVAAGlesWhitelistApp(getCallingPackage());
    }

    public boolean isVAAVulkanWhitelistApp() {
        if (!VAAController.SUPPORT_VAA_VULKAN) {
            return false;
        }
        return this.mVAAController.isVAAVulkanWhitelistApp(getCallingPackage());
    }

    public void reportMEMCBigData(String[] keys, String[] values) {
        boolean isWhitelistApp = isMEMCGlesWhitelistApp() || isMEMCVulkanWhitelistApp();
        if (!isWhitelistApp) {
            return;
        }
        String callingPackage = getCallingPackage();
        int callingUserId = UserHandle.getCallingUserId();
        VSlog.i(TAG, "reportMEMCBigData: callingPackage=" + callingPackage + ", callingUserId=" + callingUserId);
        this.mMEMCController.reportMEMCBigData(callingPackage, callingUserId, keys, values);
    }

    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (this.mContext.checkCallingOrSelfPermission("android.permission.DUMP") != 0) {
            pw.println("Permission Denial: can't dump GameManagerService from from pid=" + Binder.getCallingPid() + ", uid=" + Binder.getCallingUid() + " without permission android.permission.DUMP");
            return;
        }
        if (!"yes".equals(SystemProperties.get("persist.game.allow_dump", LcmProperty.DEFAULT_SYS_LOG_CTRL))) {
            pw.println("-----persist.game.allow_dump is no------");
            return;
        }
        if (args.length >= 1) {
            String cmd = args[0];
            String[] args2 = new String[args.length - 1];
            for (int i = 1; i < args.length; i++) {
                args2[i - 1] = args[i];
            }
            if ("db".equals(cmd)) {
                this.mDbManager.dump(pw, args2);
                return;
            }
            if ("sr".equals(cmd)) {
                this.mVSRController.dump(pw, args2);
                return;
            }
            if (InteractionScene.INPUT_REASON.equals(cmd)) {
                this.mTouchOptimizer.dump(pw, args2);
                return;
            }
            if ("memc".equals(cmd)) {
                this.mMEMCController.dump(pw, args2);
                return;
            }
            if ("vaa".equals(cmd)) {
                this.mVAAController.dump(pw, args2);
                return;
            }
            if ("cb".equals(cmd)) {
                dumpCallbacks(pw, args2);
            } else if ("state".equals(cmd)) {
                dumpState(fd, pw, args2);
            } else if ("path".equals(cmd)) {
                dumpPath(pw, args2);
            }
        }
    }

    public final VSRController getSRController() {
        return this.mVSRController;
    }

    public final MEMCController getMEMCController() {
        return this.mMEMCController;
    }

    public final VAAController getVAAController() {
        return this.mVAAController;
    }

    public final DbManager getDbManager() {
        return this.mDbManager;
    }

    private final IWindowManager getWindowManager() {
        if (this.mWindowManager != null) {
            return this.mWindowManager;
        }
        this.mWindowManager = IWindowManager.Stub.asInterface(ServiceManager.getService("window"));
        return this.mWindowManager;
    }

    public static String getCallingPackage() {
        return getPackageForPid(Binder.getCallingPid());
    }

    public static String getPackageForPid(int pid) {
        ProcessInfo proc = AppManager.getInstance().getProcessInfo(pid);
        if (proc != null) {
            return proc.mPkgName;
        }
        return null;
    }

    public static String getCallingProcess() {
        return getProcessForPid(Binder.getCallingPid());
    }

    public static String getProcessForPid(int pid) {
        ProcessInfo proc = AppManager.getInstance().getProcessInfo(pid);
        if (proc != null) {
            return proc.mProcName;
        }
        return null;
    }

    public static IApplicationThread getApplicationThread(int pid) {
        ProcessRecord pr;
        ProcessInfo proc = AppManager.getInstance().getProcessInfo(pid);
        if (proc != null && (pr = proc.mParent) != null) {
            return pr.mThread;
        }
        return null;
    }

    public String getCallingSignatureDigest(String packageName) throws PackageManager.NameNotFoundException {
        Signature[] signatures;
        try {
            PackageInfo info = this.mContext.getPackageManager().getPackageInfo(packageName, 64);
            if (info != null && (signatures = info.signatures) != null && signatures.length != 0) {
                return Arrays.toString(PackageUtils.computeSignaturesSha256Digests(signatures, VivoWmsFoldUiUtil.COLON_SEPARATOR));
            }
            return null;
        } catch (Exception e) {
            VSlog.e(TAG, "getCallingSignatureDigest: msg=" + e.getMessage());
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$dispatchVSREnabled$15(String packageName, int userId, int pid, int enabled, int type) {
        onEnabled(packageName, userId, pid, 1, enabled, type);
    }

    public void dispatchVSREnabled(final String packageName, final int userId, final int pid, final int enabled, final int type) {
        this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda14
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$dispatchVSREnabled$15(packageName, userId, pid, enabled, type);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$dispatchMEMCEnabled$16(String packageName, int userId, int pid, int enabled, int type) {
        onEnabled(packageName, userId, pid, 2, enabled, type);
    }

    public void dispatchMEMCEnabled(final String packageName, final int userId, final int pid, final int enabled, final int type) {
        this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$dispatchMEMCEnabled$16(packageName, userId, pid, enabled, type);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$dispatchVAAEnabled$17(String packageName, int userId, int pid, int enabled, int type) {
        onEnabled(packageName, userId, pid, 3, enabled, type);
    }

    public void dispatchVAAEnabled(final String packageName, final int userId, final int pid, final int enabled, final int type) {
        this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$dispatchVAAEnabled$17(packageName, userId, pid, enabled, type);
            }
        });
    }

    private void onEnabled(String packageName, int userId, int pid, int function, int enabled, int type) {
        if (VSRController.check(packageName, userId)) {
            synchronized (this.mCallbacks) {
                for (int index = 0; index < this.mCallbacks.size(); index++) {
                    CallbackRecord record = this.mCallbacks.valueAt(index);
                    if (record != null && record.match(packageName, userId, pid)) {
                        record.onEnabled(function, enabled, type);
                    }
                }
            }
        }
    }

    public void dispatchMEMCInfo(final String packageName, final int userId, final int pid, final String key, final String value) {
        this.mH.post(new Runnable() { // from class: com.vivo.services.game.GameManagerService$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$dispatchMEMCInfo$18(packageName, userId, pid, key, value);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: onMEMCInfo, reason: merged with bridge method [inline-methods] */
    public void lambda$dispatchMEMCInfo$18(String packageName, int userId, int pid, String key, String value) {
        if (VSRController.check(packageName, userId)) {
            synchronized (this.mCallbacks) {
                for (int index = 0; index < this.mCallbacks.size(); index++) {
                    CallbackRecord record = this.mCallbacks.valueAt(index);
                    if (record != null && record.match(packageName, userId, pid)) {
                        record.onMEMCInfo(key, value);
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onCallbackDied(CallbackRecord record) {
        synchronized (this.mCallbacks) {
            this.mCallbacks.remove(record.mPid);
        }
    }

    private void dumpCallbacks(PrintWriter pw, String[] args) {
        pw.println("GAME MANAGER CALLBACKS (dumpsys game_manager cb)");
        pw.println();
        synchronized (this.mCallbacks) {
            if (this.mCallbacks.size() > 0) {
                pw.println("Game Manager Callbacks:");
                pw.println();
                for (int index = 0; index < this.mCallbacks.size(); index++) {
                    pw.println(String.format("(%d) %s", Integer.valueOf(index + 1), this.mCallbacks.valueAt(index)));
                }
                pw.println();
            } else {
                pw.println("No Game Manager Callback.");
            }
        }
    }

    private void dumpState(FileDescriptor fd, PrintWriter pw, String[] args) {
        pw.println("GAME STATE (dumpsys game_manager state)");
        pw.println();
        synchronized (this.mCallbacks) {
            if (this.mCallbacks.size() > 0) {
                pw.println("Game State:");
                pw.println();
                pw.flush();
                for (int index = 0; index < this.mCallbacks.size(); index++) {
                    this.mCallbacks.valueAt(index).dumpState(fd, args);
                }
                pw.println();
            } else {
                pw.println("No Game State.");
            }
        }
    }

    private void dumpPath(PrintWriter pw, String[] args) {
        pw.println("GAME MANAGER PATH (dumpsys game_manager path)");
        pw.println();
        pw.println("mGameLibPath=" + this.mGameLibPath);
        pw.println();
    }

    private final class CallbackRecord implements IBinder.DeathRecipient {
        private final IGameManagerCallback mCallback;
        private final String mPackageName;
        private final int mPid;
        private final String mProcessName;
        private final IApplicationThread mThread;
        private final int mUid;
        private final int mUserId;

        private CallbackRecord(int pid, int uid, String packageName, String processName, IGameManagerCallback callback, IApplicationThread thread) {
            this.mPid = pid;
            this.mUid = uid;
            this.mUserId = UserHandle.getUserId(uid);
            this.mPackageName = packageName;
            this.mProcessName = processName;
            this.mCallback = callback;
            this.mThread = thread;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            GameManagerService.this.onCallbackDied(this);
        }

        public String toString() {
            return "CallbackRecord{mPid=" + this.mPid + ", mUid=" + this.mUid + ", mUserId=" + this.mUserId + ", mPackageName='" + this.mPackageName + "', mProcessName='" + this.mProcessName + "'}";
        }

        /* JADX INFO: Access modifiers changed from: private */
        public boolean match(String packageName, int userId, int pid) {
            return VSRController.check(packageName, userId) && this.mUserId == userId && TextUtils.equals(this.mPackageName, packageName) && (pid == -1 || pid == this.mPid);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void onEnabled(int function, int enabled, int type) {
            if (function == 1) {
                onVSREnabled(enabled, type);
            } else if (function == 2) {
                onMEMCEnabled(enabled, type);
            } else if (function == 3) {
                onVAAEnabled(enabled, type);
            }
        }

        private void onVSREnabled(int enabled, int type) {
            try {
                this.mCallback.onVSREnabled(enabled, type);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            if (this.mThread != null) {
                try {
                    this.mThread.onVSREnabled(enabled, type);
                } catch (Exception ex2) {
                    ex2.printStackTrace();
                }
            }
        }

        private void onMEMCEnabled(int enabled, int type) {
            try {
                this.mCallback.onMEMCEnabled(enabled, type);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            if (this.mThread != null) {
                try {
                    this.mThread.onMEMCEnabled(enabled, type);
                } catch (Exception ex2) {
                    ex2.printStackTrace();
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void onMEMCInfo(String key, String value) {
            try {
                this.mCallback.onMEMCInfo(key, value);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            if (this.mThread != null) {
                try {
                    this.mThread.onMEMCInfo(key, value);
                } catch (Exception ex2) {
                    ex2.printStackTrace();
                }
            }
        }

        private void onVAAEnabled(int enabled, int type) {
            try {
                this.mCallback.onVAAEnabled(enabled, type);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void dumpState(FileDescriptor fd, String[] args) throws RemoteException {
            try {
                this.mCallback.asBinder().dump(fd, args);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    private final class GameReceiver extends BroadcastReceiver {
        private GameReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) throws PackageManager.NameNotFoundException {
            if (intent == null) {
                return;
            }
            String action = intent.getAction();
            if ("android.vivo.bbklog.action.CHANGED".equals(action)) {
                GameManagerService.DEBUG = "on".equals(intent.getStringExtra("adblog_status"));
                VSlog.i(GameManagerService.TAG, "onReceive: action=" + action + ", DEBUG=" + GameManagerService.DEBUG);
                return;
            }
            if ("android.intent.action.PACKAGE_ADDED".equals(action) || "android.intent.action.PACKAGE_REMOVED".equals(action)) {
                Uri data = intent.getData();
                String pkgName = data != null ? data.getSchemeSpecificPart() : null;
                VSlog.i(GameManagerService.TAG, "onReceive: action=" + action + ", pkgName=" + pkgName);
                if (GameManagerService.GAME_LIB_PACKAGE_NAME.equals(pkgName)) {
                    GameManagerService.this.updateGameLibPath();
                }
                GameManagerService.this.mDbManager.onPackageAddedOrRemoved(action, pkgName);
                GameManagerService.this.mMEMCController.onPackageAddedOrRemoved(action, pkgName);
                return;
            }
            if ("android.hardware.usb.action.USB_STATE".equals(action)) {
                boolean usbConfigured = intent.getBooleanExtra("configured", false);
                if (GameManagerService.this.mUsbConfigured != usbConfigured) {
                    GameManagerService.this.mUsbConfigured = usbConfigured;
                    VSlog.i(GameManagerService.TAG, "onReceive: action=" + action + ", mUsbConfigured=" + GameManagerService.this.mUsbConfigured);
                    if (GameManagerService.CHECK_DEVICE_SECURITY) {
                        GameManagerService.this.updateDeviceRootStatusAsync();
                        return;
                    }
                    return;
                }
                return;
            }
            if (GameManagerService.ACTION_OS_SEC_STATE_CHANGE.equals(action) && GameManagerService.CHECK_DEVICE_SECURITY) {
                VSlog.i(GameManagerService.TAG, "onReceive: action=" + action);
                GameManagerService.this.updateRiskMonitorResultAsync();
            }
        }
    }

    private final class DisplayListenerImpl implements DisplayManager.DisplayListener {
        private DisplayListenerImpl() {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayAdded(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayRemoved(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayChanged(int displayId) {
            if (GameManagerService.DEBUG) {
                VSlog.i(GameManagerService.TAG, "onDisplayChanged: displayId=" + displayId);
            }
            if (displayId == 0) {
                if (GameManagerService.this.mDefaultDisplay == null) {
                    GameManagerService.this.mDefaultDisplay = GameManagerService.this.mDisplayManager.getDisplay(displayId);
                }
                if (GameManagerService.this.mDefaultDisplay != null) {
                    int newState = GameManagerService.this.mDefaultDisplay.getState();
                    if (GameManagerService.this.mScreenState != newState) {
                        int oldState = GameManagerService.this.mScreenState;
                        GameManagerService.this.mScreenState = newState;
                        onScreenStateChanged(displayId, oldState, newState);
                    }
                    int newRefreshRate = Math.round(GameManagerService.this.mDefaultDisplay.getRefreshRate());
                    if (GameManagerService.this.mRefreshRate != newRefreshRate) {
                        int oldRefreshRate = GameManagerService.this.mRefreshRate;
                        GameManagerService.this.mRefreshRate = newRefreshRate;
                        onRefreshRateChanged(displayId, oldRefreshRate, newRefreshRate);
                    }
                }
            }
        }

        private void onScreenStateChanged(int displayId, int oldState, int newState) {
            if (GameManagerService.DEBUG) {
                VSlog.i(GameManagerService.TAG, String.format("onScreenStateChanged: displayId=%d, %s => %s", Integer.valueOf(displayId), Display.stateToString(oldState), Display.stateToString(newState)));
            }
        }

        private void onRefreshRateChanged(int displayId, int oldRefreshRate, int newRefreshRate) {
            if (GameManagerService.DEBUG) {
                VSlog.i(GameManagerService.TAG, String.format("onRefreshRateChanged: displayId=%d, %dHz => %dHz", Integer.valueOf(displayId), Integer.valueOf(oldRefreshRate), Integer.valueOf(newRefreshRate)));
            }
            GameManagerService.this.mMEMCController.onRefreshRateChanged(displayId, oldRefreshRate, newRefreshRate);
        }
    }

    private final class H extends Handler {
        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            int i = msg.what;
        }
    }

    private final class MultiWindowObserver extends ContentObserver {
        public MultiWindowObserver(Handler h) {
            super(h);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            GameManagerService.this.updateMultiWindowState();
        }
    }

    private final class MonsterPlusModeObserver extends ContentObserver {
        public MonsterPlusModeObserver(Handler h) {
            super(h);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            GameManagerService.this.updateMonsterPlusMode();
        }
    }

    private final class SdkGameTargetFpsObserver extends ContentObserver {
        public SdkGameTargetFpsObserver(Handler h) {
            super(h);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) throws NumberFormatException {
            GameManagerService.this.updateSdkGameTargetFps();
        }
    }
}
