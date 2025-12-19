package com.android.server.wm;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.graphics.Insets;
import android.graphics.Point;
import android.graphics.Rect;
import android.hardware.HardwareBuffer;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Debug;
import android.os.FtBuild;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.DisplayMetrics;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import android.util.Slog;
import android.util.VivoMwUtils;
import android.view.IVivoFloatWindowListener;
import android.view.IVivoFreeformSettingsStateCallback;
import android.view.IWindow;
import android.view.InputWindowHandle;
import android.view.InsetsState;
import android.view.MotionEvent;
import android.view.SurfaceControl;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.view.animation.Interpolator;
import android.widget.Toast;
import android.window.ScreenCapture;
import android.window.WindowAnimBoostManager;
import com.android.internal.os.IResultReceiver;
import com.android.internal.os.SomeArgs;
import com.android.internal.policy.NavigationBarPolicy;
import com.android.server.LocalServices;
import com.android.server.UiThread;
import com.android.server.am.FreezeStateHelperImpl;
import com.android.server.am.firewall.VivoXspaceBgStartController;
import com.android.server.display.layout.Layout;
import com.android.server.gamemodeIndicator.IndicatorController;
import com.android.server.input.InputManagerService;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.multilandswin.VivoMultiLandsWinAnimation;
import com.android.server.multilandswin.config.VivoMultiLandsSpecialListManager;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.policy.DeviceStateProviderImpl;
import com.android.server.policy.IVivoRatioControllerUtils;
import com.android.server.policy.VivoKeyguardOverlayController;
import com.android.server.policy.key.VivoAIKeyExtend;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.Transition;
import com.android.server.wm.WindowManagerInternal;
import com.vivo.common.utils.VLog;
import com.vivo.fastunlock.SnapshotConfig;
import com.vivo.fingerprint.keyguard.FingerprintKeyguardInternal;
import com.vivo.multilands.IVivoMlDividerTaskStateListener;
import com.vivo.multilands.NotifyMlDividerType;
import com.vivo.services.rms.RMWms;
import java.io.PrintWriter;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vivofreeform.VivoFreeFormMinimizeAnimInfo;
import vivo.app.vivofreeform.VivoFreeformTaskInfo;
import vivo.app.vivoscreenshot.IVivoScreenshotManager;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoWmsImpl implements IVivoWms {
    static final String TAG = "VivoWmsImpl";
    public static final int UPDATA_ENTER_EXIT_APP_ANIMATION = 210;
    public static final int UPDATA_GAME_MODE = 204;
    public static final int UPDATA_SYSTEMUI_COLOR = 201;
    public static final int UPDATA_SYSTEMUI_GESTURE_STYLE = 207;
    public static final int UPDATA_XSPACE_PROCESS_LIST = 208;
    public static final int UPDATA_XSPACE_STATUS = 209;
    private static final int WHITE_STYLE_GRAY_VALUE_THRESHOLD_FOR_COLOR = 194;
    private boolean DEBUG_FETCH;
    private final ArrayList<WeakReference<WindowState>> incomingFloatWindows;
    private AlertWindowNotificationController mAlertWindowNotificationController;
    private Context mContext;
    private boolean mDeviceFolding;
    int mEnterExitAppAnimation;
    private FingerprintKeyguardInternal mFingerprintUnlockController;
    WindowState mFirstTopAppWin;
    private final ArrayMap<IBinder, IBinder.DeathRecipient> mForceWpInVisibleTokens;
    private FreezeStateHelperImpl mFreezeStateHelper;
    boolean mHasFreeformWinCover;
    private Runnable mHideIndicatorRunnable;
    IndicatorController mIndicatorController;
    private final boolean mIsSupportIncomingFloat;
    VivoKeyguardOverlayController mKeyguardOverlayController;
    private final Map<Integer, IVivoMlDividerTaskStateListener> mMlDividerTaskStateListener;
    int mNavGestureMode;
    int mNavGestureStyle;
    private Toast mNotSupportSplitScreenToast;
    final Runnable mResetDeviceFoldingRunnable;
    private SettingsObserver mSettingsObserver;
    SnapshotWindow mSnapshotWindow;
    SplashStoreUtils mSplashStoreUtils;
    WindowState mTopRunningAppWinForSreenshot;
    VivoFloatWindowManager mVivoFloatWindowManager;
    private VivoFreeformWindowManager mVivoFreeformWindowManager;
    int mVivoNavBarMode;
    private VivoStartingSurfaceController mVivoStartingSurfaceController;
    VivoWindowPolicyControllerImpl mVivoWindowPolicyController;
    VivoWmsFoldUiUtil mVivoWmsFoldUiUtil;
    private WindowManagerService mWms;
    private final ArrayMap<Integer, ArrayList<IBinder>> mWpInVisibleTokensInDisplays;
    int mXSpaceStatus;
    private static boolean sIsVosProduct = "vos".equals(FtBuild.getOsName());
    private static int sFreeformInputNotiTimes = 0;
    private static final boolean sIsSupportIndependentRotation = FtFeature.isFeatureSupport("vivo.software.independentrotation");
    String mStatusbarSettingColor = "#ffededed";
    String mNavigationSettingColor = "#fff5f5f5";
    private VivoMultiLandsWindowService mDefaultVivoMLService = null;
    private HashMap<Integer, Interpolator> mMagicWindowMoveInterpolator = null;
    private Animation[] mActivityFinishAnimations = new Animation[2];
    private Animation[] mActivityStartAnimations = new Animation[2];
    private Animation[] mActivityFinishAnimationsForVirtual = new Animation[2];
    private Animation[] mActivityStartAnimationsForVirtual = new Animation[2];
    private AbsVivoPerfManager mPerf = null;
    private final BroadcastReceiver mBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.wm.VivoWmsImpl.1
        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        /* JADX WARN: Removed duplicated region for block: B:14:0x002a  */
        @Override // android.content.BroadcastReceiver
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void onReceive(android.content.Context r6, android.content.Intent r7) {
            /*
                Method dump skipped, instructions count: 386
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoWmsImpl.AnonymousClass1.onReceive(android.content.Context, android.content.Intent):void");
        }
    };
    WindowState mTmpVivoTaskTopFullOpaqueWindow = null;
    WindowState mTmpVivoTaskTopFullOpaqueOrDimmingWindow = null;
    private Handler mHandler = new Handler() { // from class: com.android.server.wm.VivoWmsImpl.2
        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 103:
                    WindowManagerGlobalLock windowManagerGlobalLock = VivoWmsImpl.this.mWms.mGlobalLock;
                    WindowManagerService.boostPriorityForLockedSection();
                    synchronized (windowManagerGlobalLock) {
                        try {
                            int lastFreeformTaskId = msg.arg1;
                            if (VivoWmsImpl.this.mWms.mRoot.hasVivoFreeformTask() && VivoWmsImpl.this.mWms.mRoot.getTopVivoFreeformTask().mTaskId == lastFreeformTaskId && !VivoWmsImpl.this.mWms.mRoot.getTopVivoFreeformTask().isVisible()) {
                                VivoWmsImpl.this.mWms.mRoot.getDefaultTaskDisplayArea().moveVivoFreeformTasksToFullscreenTaskLocked(VivoWmsImpl.this.mWms.mRoot.getTopVivoFreeformTask(), false);
                            }
                        } finally {
                        }
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return;
                case 104:
                    if (VivoWmsImpl.this.isVivoFreeformFeatureSupport()) {
                        VivoWmsImpl.this.setRemovingFreeformTask(false);
                        if (VivoWmsImpl.this.mWms.mDisplayFrozen) {
                            VivoWmsImpl.this.mWms.stopFreezingDisplayLocked();
                            return;
                        }
                        return;
                    }
                    return;
                case 106:
                    if (VivoWmsImpl.this.isVivoFreeformValid() && VivoWmsImpl.this.isInVivoFreeform()) {
                        VivoWmsImpl.this.setEnteringFreeform(false);
                        return;
                    }
                    return;
                case 107:
                    SomeArgs args = (SomeArgs) msg.obj;
                    ComponentName realActivity = (ComponentName) args.arg1;
                    int taskId = args.argi1;
                    int userId = args.argi2;
                    VivoWmsImpl.this.mVivoFreeformWindowManager.onVivoFreeformTaskMinimized(realActivity, taskId, userId);
                    return;
                case 108:
                    int taskId2 = ((SomeArgs) msg.obj).argi1;
                    VivoWmsImpl.this.mVivoFreeformWindowManager.onVivoFreeformTaskUnMinimized(taskId2);
                    return;
                case 109:
                    VivoWmsImpl.this.mVivoFreeformWindowManager.getMaxVivoFreeformNum();
                    return;
                case 110:
                    boolean create = ((Boolean) msg.obj).booleanValue();
                    VivoWmsImpl.this.mVivoFreeformWindowManager.onVivoFreeformAdded(create, msg.arg1);
                    return;
                case 111:
                    boolean finish = ((Boolean) msg.obj).booleanValue();
                    VivoWmsImpl.this.mVivoFreeformWindowManager.onVivoFreeformRemoved(finish, msg.arg1);
                    return;
                case 112:
                    boolean hide = ((Boolean) msg.obj).booleanValue();
                    VivoWmsImpl.this.mVivoFreeformWindowManager.updateFreeformMiniIconVisibility(hide);
                    return;
                case 201:
                    VivoWmsImpl.this.mStatusbarSettingColor = Settings.Secure.getStringForUser(VivoWmsImpl.this.mContext.getContentResolver(), "statusbar_color", -2);
                    VivoWmsImpl.this.mNavigationSettingColor = Settings.Secure.getStringForUser(VivoWmsImpl.this.mContext.getContentResolver(), "navigation_color", -2);
                    return;
                case 204:
                    if (VivoWmsImpl.this.mIsSupportIncomingFloat) {
                        boolean isGameMode = 1 == Settings.System.getIntForUser(VivoWmsImpl.this.mContext.getContentResolver(), VivoAIKeyExtend.GAME_DISTURB_ENABLED, 1, -2) && "1".equals(Settings.System.getStringForUser(VivoWmsImpl.this.mContext.getContentResolver(), "is_game_mode", -2));
                        WindowManagerGlobalLock windowManagerGlobalLock2 = VivoWmsImpl.this.mWms.mGlobalLock;
                        WindowManagerService.boostPriorityForLockedSection();
                        synchronized (windowManagerGlobalLock2) {
                            try {
                                Iterator<WeakReference<WindowState>> it = VivoWmsImpl.this.incomingFloatWindows.iterator();
                                WindowState curFocus = VivoWmsImpl.this.mWms.getFocusedWindowLocked();
                                while (it.hasNext()) {
                                    WindowState w = it.next().get();
                                    if (w == null) {
                                        it.remove();
                                    } else {
                                        VSlog.v(VivoWmsImpl.TAG, "change state " + w + " " + isGameMode + " mCurrentFocus = " + curFocus);
                                        if (isGameMode && (curFocus == null || !w.mAttrs.packageName.equals(curFocus.mAttrs.packageName))) {
                                            w.setForceHide(true);
                                        } else {
                                            w.setForceHide(false);
                                        }
                                    }
                                }
                            } finally {
                            }
                        }
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                    return;
                case 207:
                    VivoWmsImpl.this.mNavGestureStyle = Settings.Secure.getIntForUser(VivoWmsImpl.this.mContext.getContentResolver(), "navigation_home_indicator_icon_style", 10, -2);
                    VivoWmsImpl.this.mNavGestureMode = Settings.Secure.getIntForUser(VivoWmsImpl.this.mContext.getContentResolver(), "navigation_gesture_mode", 0, -2);
                    VivoWmsImpl.this.mVivoNavBarMode = Settings.Secure.getIntForUser(VivoWmsImpl.this.mContext.getContentResolver(), "navigation_gesture_on", 0, -2);
                    return;
                case 208:
                    String list = Settings.Secure.getStringForUser(VivoWmsImpl.this.mContext.getContentResolver(), VivoXspaceBgStartController.SETTINGS_XSPACE_PKGS_KEY, -2);
                    if (VivoWmsImpl.this.mVivoFloatWindowManager != null) {
                        VivoWmsImpl.this.mVivoFloatWindowManager.updatePrivacyForceHiddenProcessInfoList(list);
                        return;
                    }
                    return;
                case 209:
                    try {
                        VivoWmsImpl.this.mXSpaceStatus = Settings.Secure.getIntForUser(VivoWmsImpl.this.mContext.getContentResolver(), "xspace_launcher_status", -2);
                        return;
                    } catch (Settings.SettingNotFoundException e) {
                        VSlog.d(VivoWmsImpl.TAG, "xspace_launcher_status not found");
                        return;
                    }
                case 210:
                    try {
                        VivoWmsImpl.this.mEnterExitAppAnimation = Settings.System.getInt(VivoWmsImpl.this.mContext.getContentResolver(), "enter_exit_app_animation", -2);
                        return;
                    } catch (Exception e2) {
                        VSlog.d(VivoWmsImpl.TAG, "enter_exit_app_animation not found");
                        return;
                    }
                default:
                    return;
            }
        }
    };
    private Runnable mBgStartAllowTimeout = new Runnable() { // from class: com.android.server.wm.VivoWmsImpl.3
        @Override // java.lang.Runnable
        public void run() {
            VivoWmsImpl.this.mWms.mVivoBgStartAllow = false;
        }
    };

    private final class SettingsObserver extends ContentObserver {
        private final Uri mEnterExitAppAnimationUri;
        private final Uri mIsHomeIndicatorBlankUri;
        private final Uri mIsModeSideSlideUri;
        private final Uri mNavigationbarColorSettingUri;
        private final Uri mStatusbarColorSettingUri;
        private final Uri mVivoNavBarModeUri;
        private final Uri mVivoXspaceProcessUri;
        private final Uri mXspaceStatusUri;

        public SettingsObserver() {
            super(new Handler());
            this.mStatusbarColorSettingUri = Settings.Secure.getUriFor("statusbar_color");
            this.mNavigationbarColorSettingUri = Settings.Secure.getUriFor("navigation_color");
            this.mIsHomeIndicatorBlankUri = Settings.Secure.getUriFor("navigation_home_indicator_icon_style");
            this.mIsModeSideSlideUri = Settings.Secure.getUriFor("navigation_gesture_mode");
            this.mVivoNavBarModeUri = Settings.Secure.getUriFor("navigation_gesture_on");
            this.mVivoXspaceProcessUri = Settings.Secure.getUriFor(VivoXspaceBgStartController.SETTINGS_XSPACE_PKGS_KEY);
            this.mXspaceStatusUri = Settings.Secure.getUriFor("xspace_launcher_status");
            this.mEnterExitAppAnimationUri = Settings.System.getUriFor("enter_exit_app_animation");
            ContentResolver resolver = VivoWmsImpl.this.mContext.getContentResolver();
            resolver.registerContentObserver(this.mStatusbarColorSettingUri, false, this, -1);
            resolver.registerContentObserver(this.mNavigationbarColorSettingUri, false, this, -1);
            resolver.registerContentObserver(this.mIsHomeIndicatorBlankUri, false, this, -1);
            resolver.registerContentObserver(this.mIsModeSideSlideUri, false, this, -1);
            resolver.registerContentObserver(this.mVivoNavBarModeUri, false, this, -1);
            resolver.registerContentObserver(this.mVivoXspaceProcessUri, false, this, -1);
            resolver.registerContentObserver(this.mXspaceStatusUri, false, this, -1);
            resolver.registerContentObserver(this.mEnterExitAppAnimationUri, false, this, -1);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (uri == null) {
                return;
            }
            if (this.mStatusbarColorSettingUri.equals(uri) || this.mNavigationbarColorSettingUri.equals(uri)) {
                Message msg = VivoWmsImpl.this.mHandler.obtainMessage(201);
                VivoWmsImpl.this.mHandler.sendMessage(msg);
                return;
            }
            if (this.mIsHomeIndicatorBlankUri.equals(uri) || this.mIsModeSideSlideUri.equals(uri) || this.mVivoNavBarModeUri.equals(uri)) {
                Message msg2 = VivoWmsImpl.this.mHandler.obtainMessage(207);
                VivoWmsImpl.this.mHandler.sendMessage(msg2);
                return;
            }
            if (this.mVivoXspaceProcessUri.equals(uri)) {
                Message msg3 = VivoWmsImpl.this.mHandler.obtainMessage(208);
                VivoWmsImpl.this.mHandler.sendMessage(msg3);
            } else if (this.mXspaceStatusUri.equals(uri)) {
                Message msg4 = VivoWmsImpl.this.mHandler.obtainMessage(209);
                VivoWmsImpl.this.mHandler.sendMessage(msg4);
            } else if (this.mEnterExitAppAnimationUri.equals(uri)) {
                Message msg5 = VivoWmsImpl.this.mHandler.obtainMessage(210);
                VivoWmsImpl.this.mHandler.sendMessage(msg5);
            }
        }
    }

    private void init(Context context) throws Throwable {
        this.mStatusbarSettingColor = Settings.Secure.getStringForUser(context.getContentResolver(), "statusbar_color", -2);
        this.mNavigationSettingColor = Settings.Secure.getStringForUser(context.getContentResolver(), "navigation_color", -2);
        this.mNavGestureStyle = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "navigation_home_indicator_icon_style", 10, -2);
        this.mNavGestureMode = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "navigation_gesture_mode", 0, -2);
        this.mVivoNavBarMode = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "navigation_gesture_on", 0, -2);
        IntentFilter filter = new IntentFilter();
        filter.addAction("com.vivo.daemonService.unifiedconfig.update_finish_broadcast_WindowPolicy");
        this.mKeyguardOverlayController = new VivoKeyguardOverlayController(context);
        filter.addAction("com.vivo.upslide.intent.action.GESTURE_END");
        filter.addAction("android.intent.action.CLOSE_SYSTEM_DIALOGS");
        this.mContext.registerReceiverAsUser(this.mBroadcastReceiver, UserHandle.ALL, filter, null, null, 2);
        this.mSettingsObserver = new SettingsObserver();
        this.mSnapshotWindow = SnapshotWindow.getInstance(this.mContext);
        if (this.mSnapshotWindow != null) {
            this.mSnapshotWindow.setWindowManagerService(this.mWms);
        }
        this.mVivoWindowPolicyController = VivoWindowPolicyControllerImpl.getInstance(context);
        if (this.mVivoWindowPolicyController != null) {
            this.mVivoWindowPolicyController.init();
        }
        VivoWmsConfigManager.getInstance().init(context);
        if (WindowAnimBoostManager.TRANSITION_STARTING_SURFACE_ENABLE) {
            this.mVivoStartingSurfaceController = VivoStartingSurfaceController.getInstance();
        }
    }

    public void onUserSwitched() {
        this.mStatusbarSettingColor = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "statusbar_color", -2);
        this.mNavigationSettingColor = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "navigation_color", -2);
        this.mNavGestureStyle = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "navigation_home_indicator_icon_style", 10, -2);
        this.mNavGestureMode = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "navigation_gesture_mode", 0, -2);
        this.mVivoNavBarMode = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "navigation_gesture_on", 0, -2);
        if (this.mWms != null && WindowManagerService.SUPPORT_AP_RESOLUTION_SWITCH) {
            this.mWms.updateApResolution();
        }
        if (IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT || VivoMwUtils.IS_TABLET) {
            this.mVivoWmsFoldUiUtil.onUserSwitched();
        }
    }

    public int getVivoNavBarMode() {
        return this.mVivoNavBarMode;
    }

    public VivoWmsImpl(WindowManagerService wms) throws Throwable {
        this.mIsSupportIncomingFloat = FtFeature.isFeatureSupport("vivo.software.tpincomingfloat") && !"vos".equals(FtBuild.getOsName());
        this.incomingFloatWindows = new ArrayList<>();
        this.mTopRunningAppWinForSreenshot = null;
        this.mFirstTopAppWin = null;
        this.mHasFreeformWinCover = false;
        this.mForceWpInVisibleTokens = new ArrayMap<>();
        this.mWpInVisibleTokensInDisplays = new ArrayMap<>();
        this.DEBUG_FETCH = false;
        this.mDeviceFolding = false;
        this.mResetDeviceFoldingRunnable = new Runnable() { // from class: com.android.server.wm.VivoWmsImpl.5
            @Override // java.lang.Runnable
            public void run() {
                VSlog.d("WindowManager", "setDeviceFolding false because of timeout!");
                VivoWmsImpl.this.mDeviceFolding = false;
            }
        };
        this.mMlDividerTaskStateListener = new ArrayMap();
        this.mHideIndicatorRunnable = new Runnable() { // from class: com.android.server.wm.VivoWmsImpl.6
            @Override // java.lang.Runnable
            public void run() {
                VivoWmsImpl.this.mIndicatorController.onIndicatorStateChanged(false);
            }
        };
        if (wms == null) {
            Slog.i(TAG, "container is " + wms);
        }
        this.mContext = wms.mContext;
        this.mWms = wms;
        init(this.mContext);
        this.mAlertWindowNotificationController = new AlertWindowNotificationController(wms.mContext);
        this.mVivoFreeformWindowManager = VivoFreeformWindowManager.getInstance();
        if (this.mVivoFreeformWindowManager != null) {
            this.mVivoFreeformWindowManager.init(wms);
        }
        this.mFreezeStateHelper = FreezeStateHelperImpl.getInstance();
        this.mSplashStoreUtils = new SplashStoreUtils(this.mWms);
        RMWms.getInstance().initialize(this);
        this.mVivoFloatWindowManager = VivoFloatWindowManager.getInstance();
        this.mVivoFloatWindowManager.init(this.mWms);
        if (IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT || VivoMwUtils.IS_TABLET) {
            this.mVivoWmsFoldUiUtil = VivoWmsFoldUiUtil.getInstance();
            this.mVivoWmsFoldUiUtil.init(this.mContext, wms);
        }
        this.mIndicatorController = IndicatorController.getInstance();
        this.mIndicatorController.initIndicators(this.mContext);
    }

    public void dummy() {
        Slog.i(TAG, "dummy, this=" + this);
    }

    public boolean hasForegroundWindow(final String packageName) {
        final boolean[] hasForegroundWindow = new boolean[1];
        this.mWms.mRoot.forAllWindows(new Consumer() { // from class: com.android.server.wm.VivoWmsImpl$$ExternalSyntheticLambda1
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                VivoWmsImpl.lambda$hasForegroundWindow$0(packageName, hasForegroundWindow, (WindowState) obj);
            }
        }, true);
        return hasForegroundWindow[0];
    }

    static /* synthetic */ void lambda$hasForegroundWindow$0(String packageName, boolean[] hasForegroundWindow, WindowState w) {
        if (packageName.equals(w.mAttrs.packageName) && w.mWinAnimator.getShown() && w.isVisibleNow() && w.mAttrs.type != 2005 && w.mAttrs.type != 2013 && w.mAttrs.type != 2030 && w.mAttrs.type != 2037) {
            hasForegroundWindow[0] = true;
            VSlog.d(TAG, packageName + " has foreground window " + w + ", type: " + w.mAttrs.type + ", attrs:" + w.mAttrs);
        }
    }

    public boolean getIsVosProduct() {
        return sIsVosProduct;
    }

    public int getVivoBarAppearance(Task task) {
        return 0;
    }

    private boolean isWhiteStyle(int grayVal) {
        return grayVal >= 194;
    }

    private static int getGrayValue(int color) {
        int r = (color >> 16) & 255;
        int g = (color >> 8) & 255;
        int b = color & 255;
        int gray = (int) ((r * 0.299f) + (g * 0.587f) + (b * 0.114f));
        return gray;
    }

    public void registerVivoFloatWindowListener(IVivoFloatWindowListener listener, int minWidth, int minHeight) {
        if (this.mVivoFloatWindowManager != null) {
            this.mVivoFloatWindowManager.registerVivoFloatWindowListener(listener, minWidth, minHeight);
        }
    }

    public void unregisterVivoFloatWindowListener(IVivoFloatWindowListener listener) {
        if (this.mVivoFloatWindowManager != null) {
            this.mVivoFloatWindowManager.unregisterVivoFloatWindowListener(listener);
        }
    }

    public String[] getVivoCurrentFloatWindowPackageNames(int minWidth, int minHeight) {
        if (this.mVivoFloatWindowManager != null) {
            return this.mVivoFloatWindowManager.getVivoCurrentFloatWindowPackageNames(minWidth, minHeight);
        }
        return null;
    }

    public String[] getVivoCurrentFloatWindowNames() {
        if (this.mVivoFloatWindowManager != null) {
            return this.mVivoFloatWindowManager.getVivoCurrentFloatWindowNames();
        }
        return null;
    }

    public Handler getHandler() {
        return this.mHandler;
    }

    public void notifyUpEventStarted() {
        this.mWms.mVivoBgStartAllow = true;
        this.mWms.mH.postDelayed(this.mBgStartAllowTimeout, VivoNetEvolve.RETRY_INTERVAL_UNIT);
    }

    public void notifyUpEventConsumed() {
        this.mWms.mVivoBgStartAllow = false;
        this.mWms.mH.removeCallbacks(this.mBgStartAllowTimeout);
    }

    public boolean shouldShowNotification(String pkg) {
        return this.mAlertWindowNotificationController.shouldShowNotification(pkg);
    }

    public void recordIncomingFloatWin(WindowState win) {
        if (!this.mIsSupportIncomingFloat) {
            return;
        }
        if ("jp.naver.line.android".equals(win.mAttrs.packageName) || "com.facebook.orca".equals(win.mAttrs.packageName)) {
            if (win.mAttrs.type == 2002 || win.mAttrs.type == 2038) {
                this.incomingFloatWindows.add(new WeakReference<>(win));
                VSlog.v(TAG, "record third-party incoming float window " + win);
                Message msg = this.mHandler.obtainMessage(204);
                this.mHandler.sendMessage(msg);
            }
        }
    }

    public void removeIncomingFloatWinRecord(WindowState win) {
        if (!this.mIsSupportIncomingFloat) {
            return;
        }
        Iterator<WeakReference<WindowState>> it = this.incomingFloatWindows.iterator();
        while (it.hasNext()) {
            WindowState w = it.next().get();
            if (w == null) {
                it.remove();
            } else if (w == win) {
                VSlog.v(TAG, "remove record third-party incoming float window " + win);
                it.remove();
            }
        }
    }

    public void updateIncomingFloatWinRecord() {
        this.mHandler.sendEmptyMessage(204);
    }

    public IVivoScreenshotManager getForegroundAppScreeshotManager() {
        ApplicationInfo appInfo;
        VSlog.w(TAG, "getScreenshotManager starting");
        WindowProcessController process = this.mWms.mAtmService.mProcessMap.getProcess(Binder.getCallingPid());
        PackageManager packageManager = this.mContext.getPackageManager();
        if (process != null) {
            try {
                appInfo = packageManager.getApplicationInfoAsUser(process.mName, 0, process.mUserId);
            } catch (Exception e) {
                e.printStackTrace();
            }
            if (appInfo != null && (appInfo.flags & 1) != 0) {
                WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (windowManagerGlobalLock) {
                    String topPkg = null;
                    try {
                        Task focusedTask = this.mWms.mRoot.getTopDisplayFocusedRootTask();
                        ActivityRecord r = focusedTask != null ? focusedTask.topRunningActivity() : null;
                        if (r != null && r.app != null) {
                            topPkg = r.packageName;
                        }
                        VSlog.d(TAG, "getForegroundAppScreeshotManager topRunningPkg : " + topPkg);
                        if (topPkg == null) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return null;
                        }
                        final String topRunningPkg = topPkg;
                        DisplayContent dc = this.mWms.mRoot.getDisplayContent(0);
                        if (dc.mInputMethodWindow != null && dc.mInputMethodWindow.isVisible()) {
                            VSlog.w(TAG, "getScreenshotManager not support as ime window is showing");
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return null;
                        }
                        this.mTopRunningAppWinForSreenshot = null;
                        this.mFirstTopAppWin = null;
                        this.mHasFreeformWinCover = false;
                        final ArrayList<Rect> availableWindows = new ArrayList<>();
                        final Rect coverdRect = new Rect();
                        dc.forAllWindows(new Consumer() { // from class: com.android.server.wm.VivoWmsImpl$$ExternalSyntheticLambda6
                            @Override // java.util.function.Consumer
                            public final void accept(Object obj) {
                                this.f$0.lambda$getForegroundAppScreeshotManager$1(coverdRect, availableWindows, topRunningPkg, (WindowState) obj);
                            }
                        }, true);
                        VSlog.d(TAG, "mFirstTopAppWin = " + this.mFirstTopAppWin + " mHasFreeformWinCover = " + this.mHasFreeformWinCover);
                        if (this.mFirstTopAppWin == null || this.mFirstTopAppWin.mSession == null) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return null;
                        }
                        IVivoScreenshotManager screenshotManager = this.mFirstTopAppWin.mSession.getVivoScreenshotManager();
                        Rect[] rects = (Rect[]) availableWindows.toArray(new Rect[availableWindows.size()]);
                        try {
                            screenshotManager.deliverWindows(rects);
                        } catch (Exception e2) {
                            e2.printStackTrace();
                        }
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return screenshotManager;
                    } catch (Throwable th) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
            }
            VSlog.w(TAG, "getScreenshotManager calling not system uid");
            return null;
        }
        VSlog.w(TAG, "getScreenshotManager process null");
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$getForegroundAppScreeshotManager$1(Rect coverdRect, ArrayList availableWindows, String topRunningPkg, WindowState w) {
        if ((this.mTopRunningAppWinForSreenshot != null && this.mTopRunningAppWinForSreenshot.mWinAnimator.mAlpha != 0.0d) || this.mHasFreeformWinCover) {
            if (this.mTopRunningAppWinForSreenshot != null) {
                if (isWinVisibleRectSuitable(this.mTopRunningAppWinForSreenshot, false)) {
                    Rect tmpFrame = this.mTopRunningAppWinForSreenshot.getFrame();
                    if (!coverdRect.contains(tmpFrame)) {
                        availableWindows.add(tmpFrame);
                        coverdRect.union(tmpFrame);
                    }
                }
            }
            if (this.mHasFreeformWinCover) {
                return;
            }
        }
        if (w.mActivityRecord != null && topRunningPkg.equals(w.mActivityRecord.packageName) && w.mActivityRecord.mVisibleRequested && w.isVisible() && isWinVisibleRectSuitable(w, true)) {
            this.mTopRunningAppWinForSreenshot = w;
            if (this.mFirstTopAppWin == null || this.mFirstTopAppWin.mWinAnimator.mAlpha == 0.0d) {
                this.mFirstTopAppWin = w;
            }
        }
        if (w.isVisible() && w.inVivoFreeformWindowingMode()) {
            this.mHasFreeformWinCover = true;
        }
    }

    private boolean isWinVisibleRectSuitable(WindowState win, boolean ignoreHeight) {
        int dw = win.getDisplayInfo().logicalWidth;
        int dh = win.getDisplayInfo().logicalHeight;
        if (win.getFrame().isEmpty() || !win.getFrame().intersect(0, 0, dw, dh)) {
            return false;
        }
        return win.getFrame().height() > dh / 2 || ignoreHeight;
    }

    public void updateWallpaperClientVisibility(IBinder token, boolean visible, int displayId) {
        if (token == null) {
            VSlog.w(TAG, "updateWallpaperClientVisibility with token is null");
            return;
        }
        int pid = Binder.getCallingPid();
        VSlog.d(TAG, "updateWallpaperClientVisibility " + visible + " form pid = " + pid + " token = " + token + " displayId =" + displayId);
        updateMapAndWpVis(token, visible, displayId);
    }

    public void clearWallpaperClientForcedVisibility(String reason, int displayId) {
        VSlog.d(TAG, "clearWallpaperClientForcedVisibility, reason:" + reason + " displayId =" + displayId);
        ArrayList<IBinder> inVisibleTokensInDisplay = this.mWpInVisibleTokensInDisplays.get(Integer.valueOf(displayId));
        if (inVisibleTokensInDisplay != null) {
            Iterator<IBinder> it = inVisibleTokensInDisplay.iterator();
            while (it.hasNext()) {
                IBinder token = it.next();
                try {
                    IBinder.DeathRecipient deathRecipient = this.mForceWpInVisibleTokens.get(token);
                    if (deathRecipient != null) {
                        token.unlinkToDeath(deathRecipient, 0);
                    }
                } finally {
                    this.mForceWpInVisibleTokens.remove(token);
                }
            }
        }
        if (inVisibleTokensInDisplay != null && inVisibleTokensInDisplay.size() != 0) {
            inVisibleTokensInDisplay.clear();
            this.mWpInVisibleTokensInDisplays.remove(Integer.valueOf(displayId));
            updateWallpaperClientVisibility(displayId);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:32:0x00a2  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void updateMapAndWpVis(final android.os.IBinder r7, boolean r8, final int r9) {
        /*
            r6 = this;
            com.android.server.wm.WindowManagerService r0 = r6.mWms
            com.android.server.wm.WindowManagerGlobalLock r0 = r0.mGlobalLock
            com.android.server.wm.WindowManagerService.boostPriorityForLockedSection()
            monitor-enter(r0)
            android.util.ArrayMap<android.os.IBinder, android.os.IBinder$DeathRecipient> r1 = r6.mForceWpInVisibleTokens     // Catch: java.lang.Throwable -> Leb
            boolean r1 = r1.containsKey(r7)     // Catch: java.lang.Throwable -> Leb
            r1 = r1 ^ 1
            r2 = 0
            if (r8 == 0) goto La2
            if (r1 != 0) goto La2
            android.util.ArrayMap<android.os.IBinder, android.os.IBinder$DeathRecipient> r3 = r6.mForceWpInVisibleTokens     // Catch: java.lang.Throwable -> L46 java.lang.Exception -> L48
            java.lang.Object r3 = r3.get(r7)     // Catch: java.lang.Throwable -> L46 java.lang.Exception -> L48
            android.os.IBinder$DeathRecipient r3 = (android.os.IBinder.DeathRecipient) r3     // Catch: java.lang.Throwable -> L46 java.lang.Exception -> L48
            r7.unlinkToDeath(r3, r2)     // Catch: java.lang.Throwable -> L46 java.lang.Exception -> L48
            android.util.ArrayMap<android.os.IBinder, android.os.IBinder$DeathRecipient> r2 = r6.mForceWpInVisibleTokens     // Catch: java.lang.Throwable -> Leb
            r2.remove(r7)     // Catch: java.lang.Throwable -> Leb
            android.util.ArrayMap<java.lang.Integer, java.util.ArrayList<android.os.IBinder>> r2 = r6.mWpInVisibleTokensInDisplays     // Catch: java.lang.Throwable -> Leb
            java.lang.Integer r3 = java.lang.Integer.valueOf(r9)     // Catch: java.lang.Throwable -> Leb
            java.lang.Object r2 = r2.get(r3)     // Catch: java.lang.Throwable -> Leb
            java.util.ArrayList r2 = (java.util.ArrayList) r2     // Catch: java.lang.Throwable -> Leb
            if (r2 == 0) goto L45
            r2.remove(r7)     // Catch: java.lang.Throwable -> Leb
            int r3 = r2.size()     // Catch: java.lang.Throwable -> Leb
            if (r3 != 0) goto L45
            android.util.ArrayMap<java.lang.Integer, java.util.ArrayList<android.os.IBinder>> r3 = r6.mWpInVisibleTokensInDisplays     // Catch: java.lang.Throwable -> Leb
            java.lang.Integer r4 = java.lang.Integer.valueOf(r9)     // Catch: java.lang.Throwable -> Leb
            r3.remove(r4)     // Catch: java.lang.Throwable -> Leb
        L45:
            goto L77
        L46:
            r2 = move-exception
            goto L7b
        L48:
            r2 = move-exception
            java.lang.String r3 = "VivoWmsImpl"
            java.lang.String r4 = "updateWallpaperClientVisibility: given caller IBinder is already removed."
            vivo.util.VSlog.w(r3, r4)     // Catch: java.lang.Throwable -> L46
            android.util.ArrayMap<android.os.IBinder, android.os.IBinder$DeathRecipient> r2 = r6.mForceWpInVisibleTokens     // Catch: java.lang.Throwable -> Leb
            r2.remove(r7)     // Catch: java.lang.Throwable -> Leb
            android.util.ArrayMap<java.lang.Integer, java.util.ArrayList<android.os.IBinder>> r2 = r6.mWpInVisibleTokensInDisplays     // Catch: java.lang.Throwable -> Leb
            java.lang.Integer r3 = java.lang.Integer.valueOf(r9)     // Catch: java.lang.Throwable -> Leb
            java.lang.Object r2 = r2.get(r3)     // Catch: java.lang.Throwable -> Leb
            java.util.ArrayList r2 = (java.util.ArrayList) r2     // Catch: java.lang.Throwable -> Leb
            if (r2 == 0) goto L45
            r2.remove(r7)     // Catch: java.lang.Throwable -> Leb
            int r3 = r2.size()     // Catch: java.lang.Throwable -> Leb
            if (r3 != 0) goto L45
            android.util.ArrayMap<java.lang.Integer, java.util.ArrayList<android.os.IBinder>> r3 = r6.mWpInVisibleTokensInDisplays     // Catch: java.lang.Throwable -> Leb
            java.lang.Integer r4 = java.lang.Integer.valueOf(r9)     // Catch: java.lang.Throwable -> Leb
            r3.remove(r4)     // Catch: java.lang.Throwable -> Leb
            goto L45
        L77:
            r6.updateWallpaperClientVisibility(r9)     // Catch: java.lang.Throwable -> Leb
            goto Le6
        L7b:
            android.util.ArrayMap<android.os.IBinder, android.os.IBinder$DeathRecipient> r3 = r6.mForceWpInVisibleTokens     // Catch: java.lang.Throwable -> Leb
            r3.remove(r7)     // Catch: java.lang.Throwable -> Leb
            android.util.ArrayMap<java.lang.Integer, java.util.ArrayList<android.os.IBinder>> r3 = r6.mWpInVisibleTokensInDisplays     // Catch: java.lang.Throwable -> Leb
            java.lang.Integer r4 = java.lang.Integer.valueOf(r9)     // Catch: java.lang.Throwable -> Leb
            java.lang.Object r3 = r3.get(r4)     // Catch: java.lang.Throwable -> Leb
            java.util.ArrayList r3 = (java.util.ArrayList) r3     // Catch: java.lang.Throwable -> Leb
            if (r3 == 0) goto La0
            r3.remove(r7)     // Catch: java.lang.Throwable -> Leb
            int r4 = r3.size()     // Catch: java.lang.Throwable -> Leb
            if (r4 != 0) goto La0
            android.util.ArrayMap<java.lang.Integer, java.util.ArrayList<android.os.IBinder>> r4 = r6.mWpInVisibleTokensInDisplays     // Catch: java.lang.Throwable -> Leb
            java.lang.Integer r5 = java.lang.Integer.valueOf(r9)     // Catch: java.lang.Throwable -> Leb
            r4.remove(r5)     // Catch: java.lang.Throwable -> Leb
        La0:
            throw r2     // Catch: java.lang.Throwable -> Leb
        La2:
            if (r8 != 0) goto Le6
            if (r1 == 0) goto Le6
            com.android.server.wm.VivoWmsImpl$4 r3 = new com.android.server.wm.VivoWmsImpl$4     // Catch: android.os.RemoteException -> Ld8 java.lang.Throwable -> Leb
            r3.<init>()     // Catch: android.os.RemoteException -> Ld8 java.lang.Throwable -> Leb
            r7.linkToDeath(r3, r2)     // Catch: android.os.RemoteException -> Ld8 java.lang.Throwable -> Leb
            android.util.ArrayMap<android.os.IBinder, android.os.IBinder$DeathRecipient> r2 = r6.mForceWpInVisibleTokens     // Catch: android.os.RemoteException -> Ld8 java.lang.Throwable -> Leb
            r2.put(r7, r3)     // Catch: android.os.RemoteException -> Ld8 java.lang.Throwable -> Leb
            android.util.ArrayMap<java.lang.Integer, java.util.ArrayList<android.os.IBinder>> r2 = r6.mWpInVisibleTokensInDisplays     // Catch: android.os.RemoteException -> Ld8 java.lang.Throwable -> Leb
            java.lang.Integer r4 = java.lang.Integer.valueOf(r9)     // Catch: android.os.RemoteException -> Ld8 java.lang.Throwable -> Leb
            java.lang.Object r2 = r2.get(r4)     // Catch: android.os.RemoteException -> Ld8 java.lang.Throwable -> Leb
            java.util.ArrayList r2 = (java.util.ArrayList) r2     // Catch: android.os.RemoteException -> Ld8 java.lang.Throwable -> Leb
            if (r2 != 0) goto Lc7
            java.util.ArrayList r4 = new java.util.ArrayList     // Catch: android.os.RemoteException -> Ld8 java.lang.Throwable -> Leb
            r4.<init>()     // Catch: android.os.RemoteException -> Ld8 java.lang.Throwable -> Leb
            r2 = r4
        Lc7:
            r2.add(r7)     // Catch: android.os.RemoteException -> Ld8 java.lang.Throwable -> Leb
            android.util.ArrayMap<java.lang.Integer, java.util.ArrayList<android.os.IBinder>> r4 = r6.mWpInVisibleTokensInDisplays     // Catch: android.os.RemoteException -> Ld8 java.lang.Throwable -> Leb
            java.lang.Integer r5 = java.lang.Integer.valueOf(r9)     // Catch: android.os.RemoteException -> Ld8 java.lang.Throwable -> Leb
            r4.put(r5, r2)     // Catch: android.os.RemoteException -> Ld8 java.lang.Throwable -> Leb
            r6.updateWallpaperClientVisibility(r9)     // Catch: java.lang.Throwable -> Leb
            goto Le6
        Ld8:
            r2 = move-exception
            java.lang.String r3 = "VivoWmsImpl"
            java.lang.String r4 = "updateWallpaperClientVisibility: given caller IBinder is already dead."
            vivo.util.VSlog.w(r3, r4)     // Catch: java.lang.Throwable -> Leb
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Leb
            com.android.server.wm.WindowManagerService.resetPriorityAfterLockedSection()
            return
        Le6:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Leb
            com.android.server.wm.WindowManagerService.resetPriorityAfterLockedSection()
            return
        Leb:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Leb
            com.android.server.wm.WindowManagerService.resetPriorityAfterLockedSection()
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoWmsImpl.updateMapAndWpVis(android.os.IBinder, boolean, int):void");
    }

    private void updateWallpaperClientVisibility(int displayId) {
        DisplayContent dc = this.mWms.mRoot.getDisplayContent(displayId);
        ArrayList<IBinder> inVisibleTokensInDisplay = this.mWpInVisibleTokensInDisplays.get(Integer.valueOf(displayId));
        int size = inVisibleTokensInDisplay == null ? 0 : inVisibleTokensInDisplay.size();
        VSlog.v(TAG, "updateWallpaperClientVisibility mForceWpInVisibleTokens size = " + size);
        if (dc == null) {
            dc = this.mWms.getDefaultDisplayContentLocked();
        }
        dc.updateWallpaperClientVisibility(size == 0);
    }

    public String getNavigationBarPolicy(IWindow window) {
        String res;
        String navColorPolicy = getNavigationBarPolicyInner(window);
        String navColorPolicyV2 = getNavigationBarPolicyInner(window, true);
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                String paddingColorPolicy = "";
                String navFixColor = "";
                WindowState win = this.mWms.windowForClientLocked((Session) null, window, false);
                if (win != null) {
                    String title = win.getWindowTag().toString();
                    String navFixColorfetchString = "WindowPolicy-FIXCOLOR," + win.mAttrs.packageName + VivoWmsFoldUiUtil.COMMA_SEPARATOR + title;
                    navFixColor = fetchSystemSetting(navFixColorfetchString);
                    String paddingColorfetchString = "WindowPolicy-PADDINGCOLOR," + win.mAttrs.packageName + VivoWmsFoldUiUtil.COMMA_SEPARATOR + title;
                    paddingColorPolicy = fetchSystemSetting(paddingColorfetchString);
                }
                res = navColorPolicyV2 + "/" + navColorPolicy + "/" + navFixColor + "/" + paddingColorPolicy;
                if (WindowManagerDebugConfig.DEBUG) {
                    VSlog.i(TAG, "getNavigationBarPolicy, win = " + win + ", result = " + res);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return res;
    }

    private String getNavigationBarPolicyInner(IWindow window) {
        return getNavigationBarPolicyInner(window, false);
    }

    private String getNavigationBarPolicyInner(IWindow window, boolean forImmerseV2) {
        String navColorfetchString;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                WindowState win = this.mWms.windowForClientLocked((Session) null, window, false);
                if (win != null && NavigationBarPolicy.hasNavigationBarWindow(win, win.mAttrs)) {
                    if (win.mAttrs.type == 2012) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return "#00000000";
                    }
                    if (NavigationBarPolicy.forceImmersive(win.mAttrs)) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return "NONE";
                    }
                    ActivityRecord activityRecord = win.mActivityRecord;
                    String title = win.getWindowTag().toString();
                    if (forImmerseV2) {
                        navColorfetchString = "WindowPolicy-NAVCOLORV2," + win.mAttrs.packageName + VivoWmsFoldUiUtil.COMMA_SEPARATOR + title;
                    } else {
                        navColorfetchString = "WindowPolicy-NAVCOLOR," + win.mAttrs.packageName + VivoWmsFoldUiUtil.COMMA_SEPARATOR + title;
                    }
                    if (win.mAttrs.type != 1) {
                        navColorfetchString = navColorfetchString + VivoWmsFoldUiUtil.COMMA_SEPARATOR + win.mAttrs.type;
                    }
                    String navColorPolicy = fetchSystemSetting(navColorfetchString);
                    if (TextUtils.isEmpty(navColorPolicy)) {
                        try {
                            ApplicationInfo appInfo = this.mWms.mContext.getPackageManager().getApplicationInfoAsUser(win.mAttrs.packageName, 0, UserHandle.getUserId(Binder.getCallingUid()));
                            if ((1 & appInfo.flags) != 0) {
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return "IMMERSE";
                            }
                        } catch (Exception e) {
                        }
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return navColorPolicy;
                }
                if (WindowManagerDebugConfig.DEBUG) {
                    VSlog.i(TAG, "getNavigationBarPolicy, win = " + win);
                }
                WindowManagerService.resetPriorityAfterLockedSection();
                return "NONE";
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    private WindowState findMainWindow(ActivityRecord activityRecord) {
        int j = activityRecord.mChildren.size();
        while (j > 0) {
            j--;
            WindowState win = (WindowState) activityRecord.mChildren.get(j);
            if (win.mAttrs.type == 1) {
                return win;
            }
        }
        return null;
    }

    public void applyNavColorForWindow(IWindow window, int color, int chinbarType) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                WindowState win = this.mWms.windowForClientLocked((Session) null, window, false);
                if (win == null) {
                    VSlog.w(TAG, "applyNavColorForWindow, win = " + win);
                    WindowManagerService.resetPriorityAfterLockedSection();
                } else {
                    VSlog.d(TAG, "applyNavColorForWindow, win = " + win + " color = " + Integer.toHexString(color) + " chinbarType = " + chinbarType);
                    win.applyNavColor(color, chinbarType);
                    this.mWms.mWindowPlacerLocked.requestTraversal();
                    WindowManagerService.resetPriorityAfterLockedSection();
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public boolean isAspectRestricted(IWindow window) {
        boolean zIsAspectRestricted;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                zIsAspectRestricted = false;
                WindowState win = this.mWms.windowForClientLocked((Session) null, window, false);
                if (win != null) {
                    zIsAspectRestricted = win.isAspectRestricted();
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return zIsAspectRestricted;
    }

    /* JADX WARN: Removed duplicated region for block: B:125:0x02c9  */
    /* JADX WARN: Removed duplicated region for block: B:127:0x02cf  */
    /* JADX WARN: Removed duplicated region for block: B:131:0x02db  */
    /* JADX WARN: Removed duplicated region for block: B:139:0x0306  */
    /* JADX WARN: Removed duplicated region for block: B:144:0x0314  */
    /* JADX WARN: Removed duplicated region for block: B:159:0x0376 A[Catch: Exception -> 0x038f, TRY_LEAVE, TryCatch #2 {Exception -> 0x038f, blocks: (B:142:0x0310, B:145:0x0316, B:147:0x031c, B:149:0x0326, B:152:0x0345, B:154:0x034b, B:156:0x0356, B:157:0x0372, B:159:0x0376), top: B:364:0x0310 }] */
    /* JADX WARN: Removed duplicated region for block: B:162:0x038d  */
    /* JADX WARN: Removed duplicated region for block: B:170:0x0399  */
    /* JADX WARN: Removed duplicated region for block: B:174:0x03a5  */
    /* JADX WARN: Removed duplicated region for block: B:182:0x03d0  */
    /* JADX WARN: Removed duplicated region for block: B:187:0x03de  */
    /* JADX WARN: Removed duplicated region for block: B:202:0x0440 A[Catch: Exception -> 0x047b, TryCatch #13 {Exception -> 0x047b, blocks: (B:185:0x03da, B:188:0x03e0, B:190:0x03e6, B:192:0x03f0, B:195:0x040f, B:197:0x0415, B:199:0x0420, B:200:0x043c, B:202:0x0440, B:205:0x046b, B:209:0x0474), top: B:386:0x03da }] */
    /* JADX WARN: Removed duplicated region for block: B:203:0x0467  */
    /* JADX WARN: Removed duplicated region for block: B:217:0x0485  */
    /* JADX WARN: Removed duplicated region for block: B:221:0x0491  */
    /* JADX WARN: Removed duplicated region for block: B:229:0x04bc  */
    /* JADX WARN: Removed duplicated region for block: B:234:0x04ca  */
    /* JADX WARN: Removed duplicated region for block: B:249:0x052c A[Catch: Exception -> 0x0545, TRY_LEAVE, TryCatch #19 {Exception -> 0x0545, blocks: (B:232:0x04c6, B:235:0x04cc, B:237:0x04d2, B:239:0x04dc, B:242:0x04fb, B:244:0x0501, B:246:0x050c, B:247:0x0528, B:249:0x052c), top: B:398:0x04c6 }] */
    /* JADX WARN: Removed duplicated region for block: B:252:0x0543  */
    /* JADX WARN: Removed duplicated region for block: B:260:0x054f  */
    /* JADX WARN: Removed duplicated region for block: B:264:0x055b  */
    /* JADX WARN: Removed duplicated region for block: B:272:0x0586  */
    /* JADX WARN: Removed duplicated region for block: B:277:0x0594  */
    /* JADX WARN: Removed duplicated region for block: B:292:0x05f6 A[Catch: Exception -> 0x060f, TRY_LEAVE, TryCatch #1 {Exception -> 0x060f, blocks: (B:275:0x0590, B:278:0x0596, B:280:0x059c, B:282:0x05a6, B:285:0x05c5, B:287:0x05cb, B:289:0x05d6, B:290:0x05f2, B:292:0x05f6), top: B:362:0x0590 }] */
    /* JADX WARN: Removed duplicated region for block: B:295:0x060d  */
    /* JADX WARN: Removed duplicated region for block: B:303:0x0619  */
    /* JADX WARN: Removed duplicated region for block: B:307:0x0625  */
    /* JADX WARN: Removed duplicated region for block: B:311:0x0633 A[Catch: Exception -> 0x06d0, TryCatch #0 {Exception -> 0x06d0, blocks: (B:309:0x062f, B:311:0x0633, B:312:0x064a, B:315:0x0657, B:317:0x065d, B:319:0x0667, B:322:0x0686, B:324:0x068c, B:326:0x0697, B:327:0x06b3, B:329:0x06b7), top: B:360:0x062f }] */
    /* JADX WARN: Removed duplicated region for block: B:314:0x0655  */
    /* JADX WARN: Removed duplicated region for block: B:329:0x06b7 A[Catch: Exception -> 0x06d0, TRY_LEAVE, TryCatch #0 {Exception -> 0x06d0, blocks: (B:309:0x062f, B:311:0x0633, B:312:0x064a, B:315:0x0657, B:317:0x065d, B:319:0x0667, B:322:0x0686, B:324:0x068c, B:326:0x0697, B:327:0x06b3, B:329:0x06b7), top: B:360:0x062f }] */
    /* JADX WARN: Removed duplicated region for block: B:332:0x06ce  */
    /* JADX WARN: Removed duplicated region for block: B:338:0x06dd  */
    /* JADX WARN: Removed duplicated region for block: B:340:0x06e0  */
    /* JADX WARN: Removed duplicated region for block: B:368:0x03b3 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:370:0x049f A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:402:0x0569 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:404:0x02e9 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:408:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:410:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:411:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:412:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:42:0x00f3  */
    /* JADX WARN: Removed duplicated region for block: B:49:0x0149  */
    /* JADX WARN: Removed duplicated region for block: B:75:0x01f0  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public java.lang.String fetchSystemSetting(java.lang.String r22) {
        /*
            Method dump skipped, instructions count: 1848
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoWmsImpl.fetchSystemSetting(java.lang.String):java.lang.String");
    }

    private boolean isHomeIndicatorOn() {
        String navBarOverride = SystemProperties.get("qemu.hw.mainkeys", "1");
        if (WindowManagerDebugConfig.DEBUG) {
            VSlog.d(TAG, "DEBUG_ALIENSCREEN:isHomeIndicatorOn=" + navBarOverride);
        }
        return !"0".equals(navBarOverride);
    }

    public boolean hasBottomGestureBarSource() {
        DisplayContent dc = this.mWms.mRoot.getDisplayContent(0);
        return (dc == null || dc.getDisplayPolicy() == null || dc.getDisplayPolicy().getBottomGestureBarSource() == null) ? false : true;
    }

    public boolean isLayoutBottom(IWindow window) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                WindowState win = this.mWms.windowForClientLocked((Session) null, window, false);
                if (win == null) {
                    VSlog.w(TAG, "isLayoutBottom, win = " + win);
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return false;
                }
                InsetsState state = win.getInsetsState();
                Rect bounds = win.getBounds();
                Insets insets = state.calculateInsets(bounds, WindowInsets.Type.navigationBars(), win.getAttrs().isFitInsetsIgnoringVisibility());
                if (win.getFrame().bottom + insets.bottom >= bounds.bottom) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return true;
                }
                WindowManagerService.resetPriorityAfterLockedSection();
                return false;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public int getNavGestureStyle() {
        return this.mNavGestureStyle;
    }

    public boolean hasTaskBarAndVisible() {
        DisplayContent dc = this.mWms.mRoot.getDisplayContent(0);
        return (dc == null || dc.getDisplayPolicy() == null || dc.getDisplayPolicy().getTaskBarSource() == null || !dc.getDisplayPolicy().getTaskBarSource().isVisible()) ? false : true;
    }

    public void registerAppTransitionListener(WindowManagerInternal.AppTransitionListener listener) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mWms.getDefaultDisplayContentLocked().mAppTransition.registerListenerLocked(listener);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public int getRotation(WindowState w) {
        DisplayContent dc = w.getDisplayContent();
        if (dc == null) {
            return 0;
        }
        return dc.getRotation();
    }

    public WindowManager.LayoutParams getAttrs(WindowState w) {
        return w.mAttrs;
    }

    public int getOwnerPid(WindowState w) {
        return w.mSession.mPid;
    }

    public int getWidth(WindowState w) {
        return w.mRequestedWidth;
    }

    public void deleteSplash(String packageName, boolean exceptAppUsePicAsSplash) {
        if (this.mSplashStoreUtils != null) {
            this.mSplashStoreUtils.deleteSplash(packageName, exceptAppUsePicAsSplash);
        }
    }

    public void clearAllCapFiles(boolean exceptAppUsePicAsSplash, boolean includeWechat) {
        if (this.mSplashStoreUtils != null) {
            this.mSplashStoreUtils.clearAllCapFiles(exceptAppUsePicAsSplash, includeWechat);
        }
    }

    public void saveSplash(String packageName, int orientation, int bufferWidth, int bufferHeight, HardwareBuffer hardwareBuffer, int tabId, int foldState, String clssName, String sourcePkg, String intentForCaller, boolean isCaptureEnabled, int userId) {
        if (this.mSplashStoreUtils != null) {
            this.mSplashStoreUtils.saveSplash(packageName, orientation, bufferWidth, bufferHeight, hardwareBuffer, tabId, foldState, clssName, sourcePkg, intentForCaller, isCaptureEnabled, userId);
        }
    }

    public Bitmap loadBitmap(String packageName, int orientation, int tabId, int foldState, String clssName, String sourcePkg, String intentForCaller, boolean isCaptureEnabled, int userId) {
        if (this.mSplashStoreUtils != null) {
            return this.mSplashStoreUtils.loadBitmap(packageName, orientation, tabId, foldState, clssName, sourcePkg, intentForCaller, isCaptureEnabled, userId);
        }
        return null;
    }

    public boolean loadExistBitmap(String packageName, int orientation, int tabId, int foldState, String clssName, String sourcePkg, String intentForCaller, boolean isCaptureEnabled, int userId) {
        if (this.mSplashStoreUtils != null) {
            return this.mSplashStoreUtils.loadExistBitmap(packageName, orientation, tabId, foldState, clssName, sourcePkg, intentForCaller, isCaptureEnabled, userId);
        }
        return false;
    }

    public boolean isSplashSwitchOn() {
        if (this.mSplashStoreUtils != null) {
            return this.mSplashStoreUtils.isSplashSwitchOn();
        }
        return false;
    }

    public ArrayList<String> getWhiteSplashList() {
        if (this.mSplashStoreUtils != null) {
            return this.mSplashStoreUtils.getWhiteSplashList();
        }
        return null;
    }

    public ArrayList<String> getBlackSplashList() {
        if (this.mSplashStoreUtils != null) {
            return this.mSplashStoreUtils.getBlackSplashList();
        }
        return null;
    }

    public void setColdStartCurrentTab(String packageName, String className, int currentTabIndex) {
        if (this.mSplashStoreUtils != null) {
            this.mSplashStoreUtils.setColdStartCurrentTab(packageName, className, currentTabIndex);
        }
    }

    public int getTabIdForPackage(String packageName) {
        if (this.mSplashStoreUtils != null) {
            return this.mSplashStoreUtils.getTabIdForPackage(packageName);
        }
        return -1;
    }

    public boolean ifPackageHasPic(String packageName) {
        if (this.mSplashStoreUtils != null) {
            return this.mSplashStoreUtils.ifPackageHasPic(packageName);
        }
        return false;
    }

    public void updateSurfaceForFoldRatio(Task focus, String pkg, boolean show, SurfaceControl.Transaction t) {
        if (IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT || VivoMwUtils.IS_TABLET) {
            this.mVivoWmsFoldUiUtil.updateSurfaceForFoldRatio(focus, pkg, show, t);
        }
    }

    public void notifyRatioPosChanged(Task focus, String pkg, boolean show, int orien) {
        if (IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT || VivoMwUtils.IS_TABLET) {
            this.mVivoWmsFoldUiUtil.notifyRatioPosChanged(focus, pkg, show, orien);
        }
    }

    public void deleteFromSettings(String pkg) {
        this.mVivoWmsFoldUiUtil.deleteFromSettings(pkg);
    }

    public void writeMap2Settings() {
        this.mVivoWmsFoldUiUtil.writeMap2Settings();
    }

    public int getMapPos(String pkg) {
        return this.mVivoWmsFoldUiUtil.getMapPos(pkg);
    }

    public boolean containPosPkg(String pkg) {
        return this.mVivoWmsFoldUiUtil.containPosPkg(pkg);
    }

    public void updatePosAndVis(boolean show) {
        this.mVivoWmsFoldUiUtil.updatePosAndVis(show);
    }

    public int getHeight(WindowState w) {
        return w.mRequestedHeight;
    }

    public boolean isAnimating(WindowState w) {
        boolean zIsAnimating;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                zIsAnimating = w.isAnimating(3, -1);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return zIsAnimating;
    }

    public int getLayer(WindowState w) {
        return w.mBaseLayer + w.mSubLayer;
    }

    public boolean allowOverlayKeyguard(String packageName) {
        if (this.mKeyguardOverlayController == null) {
            return true;
        }
        return this.mKeyguardOverlayController.allowOverlayKeyguard(packageName);
    }

    public boolean allowOverlayKeyguard(String packageName, String componentName, int callerUid) {
        if (this.mKeyguardOverlayController == null) {
            return true;
        }
        return this.mKeyguardOverlayController.allowOverlayKeyguard(packageName, componentName, callerUid);
    }

    public boolean allowDisableKeyguard(int callingUid, String tag, IBinder token) {
        VSlog.d(TAG, "callingUid = " + callingUid + ", tag = " + tag + ", token = " + token);
        VSlog.d(TAG, "disableKeyguard Callers : " + Debug.getCallers(10));
        return true;
    }

    public WindowState getVisibleStartingWindow() {
        try {
            WindowState windowState = this.mWms.mRoot.getWindow(new Predicate() { // from class: com.android.server.wm.VivoWmsImpl$$ExternalSyntheticLambda5
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoWmsImpl.lambda$getVisibleStartingWindow$2((WindowState) obj);
                }
            });
            return windowState;
        } catch (Exception e) {
            VSlog.d(TAG, "getVisibleStartingWindow cause exception: " + e);
            return null;
        }
    }

    static /* synthetic */ boolean lambda$getVisibleStartingWindow$2(WindowState w) {
        return w.mAttrs.type == 3 && w.isVisible() && w.getAttrs().getTitle().toString().contains("Splash Screen") && w.mToken.asActivityRecord() != null && "com.bbk.launcher2".equals(w.mToken.asActivityRecord().launchedFromPackage);
    }

    public WindowState getInputMethodWindow() {
        return this.mWms.mRoot.getCurrentInputMethodWindow();
    }

    public WindowState windowForCLienLockForPublic(IWindow window) {
        WindowState windowStateWindowForClientLocked;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                windowStateWindowForClientLocked = this.mWms.windowForClientLocked((Session) null, window, false);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return windowStateWindowForClientLocked;
    }

    public WindowState getLargeVisibleTopWindow() {
        WindowState windowState = null;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                try {
                    windowState = this.mWms.mRoot.getWindow(new Predicate() { // from class: com.android.server.wm.VivoWmsImpl$$ExternalSyntheticLambda11
                        @Override // java.util.function.Predicate
                        public final boolean test(Object obj) {
                            return ((WindowState) obj).isLargeEnoughToEffectUserTouch();
                        }
                    });
                } catch (Exception e) {
                    VSlog.d(TAG, "getVisibleStartingWindow cause exception: " + e);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return windowState;
    }

    public ScreenCapture.ScreenshotHardwareBuffer captureLayers(SurfaceControl layer, Rect sourceCrop, float frameScale) {
        ScreenCapture.ScreenshotHardwareBuffer screenshotHardwareBufferCaptureLayers;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                ScreenCapture.LayerCaptureArgs captureArgs = new ScreenCapture.LayerCaptureArgs.Builder(layer).setSourceCrop(sourceCrop).setFrameScale(frameScale).setPixelFormat(1).build();
                screenshotHardwareBufferCaptureLayers = ScreenCapture.captureLayers(captureArgs);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return screenshotHardwareBufferCaptureLayers;
    }

    public void unFreezeWaitingToDraw(WindowContainer container) {
        try {
            ArrayList<String> vfpsUnfrozenList = new ArrayList<>();
            ArrayList<Integer> vfpsUnfrozenUidList = new ArrayList<>();
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    for (int j = container.mWaitingForDrawn.size() - 1; j >= 0; j--) {
                        WindowState w = (WindowState) container.mWaitingForDrawn.get(j);
                        String pkgName = null;
                        if (w != null) {
                            pkgName = this.mContext.getPackageManager().getNameForUid(w.mOwnerUid);
                        }
                        if (pkgName != null) {
                            vfpsUnfrozenList.add(pkgName);
                            vfpsUnfrozenUidList.add(Integer.valueOf(w.mOwnerUid));
                        }
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
            for (int j2 = vfpsUnfrozenList.size() - 1; j2 >= 0; j2--) {
                String packageName = vfpsUnfrozenList.get(j2);
                int uid = vfpsUnfrozenUidList.get(j2).intValue();
                if (packageName != null) {
                    this.mFreezeStateHelper.isKeepFrozen(packageName, uid, null, -1, 100, true, "to finish win draw");
                    VSlog.w(TAG, "WAITING_FOR_DRAWN_TIMEOUT: for unfrozen  " + packageName);
                }
            }
        } catch (Exception e) {
            VSlog.w(TAG, "WAITING_FOR_DRAWN_TIMEOUT: for unfrozen  ", e);
        }
    }

    public Map<Integer, String> getForegroundApp() {
        Map<Integer, String> apps = new HashMap<>();
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                TaskDisplayArea taskDisplayArea = this.mWms.mRoot.getDefaultTaskDisplayArea();
                if (taskDisplayArea != null) {
                    ArrayList<Task> tasks = new ArrayList<>();
                    if (this.mWms.mAtmService != null) {
                        boolean inSplitScreen = this.mWms.mAtmService.isSplitScreenModeActivated();
                        if (inSplitScreen) {
                            Task primaryTask = this.mWms.mAtmService.getVivoSplitScreenManager().getMainStageTask();
                            if (primaryTask != null) {
                                tasks.add(primaryTask);
                            }
                            Task secondaryTask = this.mWms.mAtmService.getVivoSplitScreenManager().getSideStageTask();
                            if (secondaryTask != null) {
                                tasks.add(secondaryTask);
                            }
                        } else {
                            Task topFullScreenTask = taskDisplayArea.getTopRootTaskInWindowingMode(1);
                            if (topFullScreenTask != null) {
                                tasks.add(topFullScreenTask);
                            }
                        }
                    }
                    final List<ActivityRecord> activities = new ArrayList<>();
                    Iterator<Task> it = tasks.iterator();
                    while (it.hasNext()) {
                        Task task = it.next();
                        Task topTask = task.getTopMostTask();
                        if (topTask != null) {
                            Objects.requireNonNull(activities);
                            topTask.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoWmsImpl$$ExternalSyntheticLambda12
                                @Override // java.util.function.Consumer
                                public final void accept(Object obj) {
                                    activities.add((ActivityRecord) obj);
                                }
                            });
                        }
                    }
                    for (int index = 0; index < activities.size(); index++) {
                        ActivityRecord r = activities.get(index);
                        if (r != null && r.info != null && r.info.applicationInfo != null) {
                            int uid = r.info.applicationInfo.uid;
                            String packageName = r.info.applicationInfo.packageName;
                            if (!apps.containsKey(Integer.valueOf(uid))) {
                                apps.put(Integer.valueOf(uid), packageName);
                            }
                        }
                    }
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return apps;
    }

    public InputManagerService getInputManager() {
        return this.mWms.mInputManager;
    }

    public void setPendingFreeformScale(float freeformScale) {
        this.mVivoFreeformWindowManager.setPendingFreeformScale(freeformScale);
    }

    public boolean isVivoFreeformFeatureSupport() {
        return this.mVivoFreeformWindowManager.isVivoFreeformFeatureSupport();
    }

    public boolean isVivoFreeformValid() {
        return this.mVivoFreeformWindowManager.isVivoFreeformValid();
    }

    public boolean isFreeformResizing() {
        return this.mVivoFreeformWindowManager.isFreeformResizing();
    }

    public void setFreeformResizing(boolean resize) {
        this.mVivoFreeformWindowManager.setFreeformResizing(resize);
    }

    public boolean isResizingTask() {
        return this.mVivoFreeformWindowManager.isResizingTask();
    }

    public void setResizingTask(boolean resizingTask) {
        this.mVivoFreeformWindowManager.setResizingTask(resizingTask);
    }

    public boolean isEnteringFreeform() {
        return this.mVivoFreeformWindowManager.isEnteringFreeform();
    }

    public void setEnteringFreeform(boolean enteringFreeform) {
        this.mVivoFreeformWindowManager.setEnteringFreeform(enteringFreeform);
    }

    public boolean isRemovingFreeform() {
        return this.mVivoFreeformWindowManager.isRemovingFreeform();
    }

    public void setRemovingFreeformTask(boolean removingFreeform) {
        this.mVivoFreeformWindowManager.setRemovingFreeform(removingFreeform);
    }

    public boolean isInVivoFreeform() {
        return this.mVivoFreeformWindowManager.isInVivoFreeform();
    }

    public boolean isTopFullscreenIsTranslucency() {
        return this.mVivoFreeformWindowManager.isTopFullscreenIsTranslucency();
    }

    public void setTopFullscreenIsTranslucency(boolean topFullscreenIsTranslucency) {
        this.mVivoFreeformWindowManager.setTopFullscreenIsTranslucency(topFullscreenIsTranslucency);
    }

    public boolean isStartingRecentBreakAdjust() {
        return this.mVivoFreeformWindowManager.isStartingRecentBreakAdjust();
    }

    public void setStartingRecentBreakAdjust(boolean startingRecentBreakAdjust) {
        this.mVivoFreeformWindowManager.setStartingRecentBreakAdjust(startingRecentBreakAdjust);
    }

    public void setFreeformAdjustForImeWhenResize() {
        this.mVivoFreeformWindowManager.setFreeformAdjustForImeWhenResize();
    }

    public boolean isStartingRecent() {
        return this.mVivoFreeformWindowManager.isStartingRecent();
    }

    public void setStartingRecent(boolean startingRecent) {
        this.mVivoFreeformWindowManager.setStartingRecent(startingRecent);
    }

    public boolean isDirectFreeformFinishingResizing() {
        return this.mVivoFreeformWindowManager.isDirectFreeformFinishingResizing();
    }

    public void setIsDirectFreeformFinishingResizing(boolean isDirectFreeformFinishingResizing) {
        this.mVivoFreeformWindowManager.setIsDirectFreeformFinishingResizing(isDirectFreeformFinishingResizing);
    }

    public boolean isScreenRotating(DisplayContent displayContent) {
        return this.mVivoFreeformWindowManager.isScreenRotating(displayContent);
    }

    public void updateFreeformForceList(ArrayList<String> forceFullScreenActivityList) {
        this.mVivoFreeformWindowManager.updateFreeformForceList(forceFullScreenActivityList);
    }

    public void setVivoFreeformWhiteListSwitchValue(boolean switchValue) {
        this.mVivoFreeformWindowManager.setVivoFreeformWhiteListSwitchValue(switchValue);
    }

    public boolean isImeTarget(IBinder appToken, DisplayContent displayContent) {
        return this.mVivoFreeformWindowManager.isImeTarget(appToken, displayContent);
    }

    public boolean ignoreAddOpeningAppsInVivoFreeform() {
        if (!isVivoFreeformValid()) {
            return false;
        }
        if (isInVivoFreeform() || isRemovingFreeform()) {
            return true;
        }
        return false;
    }

    public void changeSystemUIVisibilityInFreeform(WindowState win) {
        if (isVivoFreeformValid() && win.getTask() != null && win.inVivoFreeformWindowingMode() && "com.tencent.mm/com.tencent.mm.ui.LauncherUI".equals(win.getWindowTag().toString())) {
            win.mDisableFlags &= -257;
        }
    }

    public boolean ignoreReturnWhenStopFreezingInFreeform(int numOpeningApps) {
        if (!isVivoFreeformValid()) {
            return false;
        }
        if ((isInVivoFreeform() || isRemovingFreeform()) && numOpeningApps != 0 && this.mWms.mRoot.mOrientationChangeComplete) {
            return true;
        }
        return false;
    }

    public void setIsFreeformExitToTop(boolean toTop) {
        this.mVivoFreeformWindowManager.setIsFreeformExitToTop(toTop);
    }

    public boolean ignoreStopFreezingWhenHaveChangingApps(DisplayContent displayContent) {
        return this.mVivoFreeformWindowManager.ignoreStopFreezingWhenHaveChangingApps(displayContent);
    }

    public void setFreeformMovedToSecondDisplay() {
        this.mVivoFreeformWindowManager.setFreeformMovedToSecondDisplay();
    }

    public void freezingMultiWindow(int during) {
        this.mVivoFreeformWindowManager.freezingMultiWindow(during);
    }

    public boolean isSettingFreeformTaskFocused() {
        return this.mVivoFreeformWindowManager.isSettingFreeformTaskFocused();
    }

    public void setSettingFreeformTaskFocused(boolean settingFreeformTaskFocused) {
        this.mVivoFreeformWindowManager.setSettingFreeformTaskFocused(settingFreeformTaskFocused);
    }

    public void getCurLogicalDisplayRect(Rect out, int displayId) {
        this.mVivoFreeformWindowManager.getCurLogicalDisplayRect(out, displayId);
    }

    public int getSensorOrientation(int displayId) {
        return this.mVivoFreeformWindowManager.getSensorOrientation(displayId);
    }

    public void setTaskUnderFreeformFocusedIfNeeded() {
        this.mVivoFreeformWindowManager.setTaskUnderFreeformFocusedIfNeeded();
    }

    public void sendResizeFreeformTaskForIme(Rect rect, int taskId) {
        this.mVivoFreeformWindowManager.sendResizeFreeformTaskForIme(rect, taskId);
    }

    public void setFreeformRotateWhenResize() {
        this.mVivoFreeformWindowManager.setFreeformRotateWhenResize();
    }

    public boolean isNavigationBarGestureOff() {
        return this.mVivoFreeformWindowManager.isNavigationBarGestureOff();
    }

    public int getPortraitLimitedTop() {
        return this.mVivoFreeformWindowManager.getPortraitLimitedTop();
    }

    public int getLandLimitedLeft(int rotation) {
        return this.mVivoFreeformWindowManager.getLandLimitedLeft(rotation);
    }

    public void updateFreeformTaskSnapshot(Task freeformTaskRecord) {
        this.mVivoFreeformWindowManager.updateFreeformTaskSnapshot(freeformTaskRecord);
    }

    public int getIndicatorWidthForVivoFreeform(Task task) {
        return this.mVivoFreeformWindowManager.getIndicatorWidthForVivoFreeform(task);
    }

    public int getMinimumVisibleWidthForVivoFreeform(Task task, Rect freeformBounds, int fullMinWidth) {
        return this.mVivoFreeformWindowManager.getMinimumVisibleWidthForVivoFreeform(task, freeformBounds, fullMinWidth);
    }

    public int getMinimumVisibleHeightForVivoFreeform(Task task, Rect freeformBounds, int fullMinHeight) {
        return this.mVivoFreeformWindowManager.getMinimumVisibleHeightForVivoFreeform(task, freeformBounds, fullMinHeight);
    }

    public void onFreeformMovingAction(Task task, MotionEvent motionEvent) {
        this.mVivoFreeformWindowManager.onFreeformMovingAction(task, motionEvent);
    }

    public boolean needRemoveFreeformWhenActionUp(int x, int y) {
        return this.mVivoFreeformWindowManager.needRemoveFreeformWhenActionUp(x, y);
    }

    public void setFreeFromRemoveForDraggingToDeleteArea(boolean isUserDrag) {
        this.mVivoFreeformWindowManager.setFreeFromRemoveForDraggingToDeleteArea(isUserDrag);
    }

    public boolean getFreeFromRemoveForDraggingToDeleteArea() {
        return this.mVivoFreeformWindowManager.getFreeFromRemoveForDraggingToDeleteArea();
    }

    public void limitWindowDragBoundsForVivoFreeform(Task task, Rect windowDragBounds, InputWindowHandle dragWindowHandle, int minWidth, int minHeight) throws Resources.NotFoundException {
        this.mVivoFreeformWindowManager.limitWindowDragBoundsForVivoFreeform(task, windowDragBounds, dragWindowHandle, minWidth, minHeight);
    }

    public void VCD_FF_MOVE(WindowState windowState) {
        this.mVivoFreeformWindowManager.VCD_FF_MOVE(windowState);
    }

    public boolean isFreeformMiniStateChanged() {
        return this.mVivoFreeformWindowManager.isFreeformMiniStateChanged();
    }

    public void setFreeformMiniStateChanged(boolean freeformMiniStateChanged) {
        this.mVivoFreeformWindowManager.setFreeformMiniStateChanged(freeformMiniStateChanged);
    }

    public float getPendingFreeformScale() {
        return this.mVivoFreeformWindowManager.getPendingFreeformScale();
    }

    public void scaleToDisplayBounds(Rect frame, Task task) {
        this.mVivoFreeformWindowManager.scaleToDisplayBounds(frame, task);
    }

    public void scaleToTaskBounds(Rect frame, Task task) {
        this.mVivoFreeformWindowManager.scaleToTaskBounds(frame, task);
    }

    public float getLastPendingFreeformScale() {
        return this.mVivoFreeformWindowManager.getLastPendingFreeformScale();
    }

    public boolean getLayoutHintForVivoFreeformLw(WindowState win, WindowToken windowToken, InsetsState outInsetsState) {
        float compatScale;
        boolean hasCompatScale = false;
        if (outInsetsState == null || win.getDisplayContent() == null || win.getDisplayContent().getInsetsPolicy() == null) {
            return false;
        }
        ActivityRecord activity = windowToken != null ? windowToken.asActivityRecord() : null;
        Task task = activity != null ? activity.getTask() : null;
        InsetsState state = new InsetsState();
        win.getDisplayContent().getInsetsPolicy().getInsetsForWindowMetrics(win.mToken, state);
        WindowState windowState = activity != null ? activity.findMainWindow() : null;
        if (windowState != null && windowState.hasCompatScale()) {
            hasCompatScale = true;
        }
        if (task == null || !task.inVivoFreeformWindowingMode() || !isVivoFreeformValid() || !isInVivoFreeform()) {
            return false;
        }
        outInsetsState.set(state, true);
        if (hasCompatScale) {
            if (windowToken != null) {
                compatScale = windowToken.getCompatScale();
            } else {
                compatScale = win.getDisplayContent().mCompatibleScreenScale;
            }
            outInsetsState.scale(1.0f / compatScale);
        }
        return true;
    }

    public void registerFreeformPointEventListener(DisplayContent displayContent) {
        this.mVivoFreeformWindowManager.registerFreeformPointEventListener(displayContent);
    }

    public void unRegisterFreeformPointEventListener(DisplayContent displayContent) {
        this.mVivoFreeformWindowManager.unRegisterFreeformPointEventListener(displayContent);
    }

    public void registerVivoFreeformSettingsStateCallback(IVivoFreeformSettingsStateCallback callback) {
        this.mVivoFreeformWindowManager.registerVivoFreeformSettingsStateCallback(callback);
    }

    public void unRegisterVivoFreeformSettingsStateCallback(IVivoFreeformSettingsStateCallback callback) {
        this.mVivoFreeformWindowManager.unRegisterVivoFreeformSettingsStateCallback(callback);
    }

    public void onVivoFreeformSettingsState(int settingState) {
        this.mVivoFreeformWindowManager.onVivoFreeformSettingsState(settingState);
    }

    public void scaleForFreeformWindow(Rect outBounds) {
        this.mVivoFreeformWindowManager.scaleForFreeformWindow(outBounds);
    }

    public Rect getFreeFormScaleRealtimeRect() {
        return this.mVivoFreeformWindowManager.getFreeFormScaleRealtimeRect();
    }

    public SurfaceControl getScaleIndicatorSurfaceControl() {
        return this.mVivoFreeformWindowManager.getScaleIndicatorSurfaceControl();
    }

    public boolean isPadDevice() {
        return VivoFreeformUtils.sIsPadDevice;
    }

    public boolean isRom13() {
        return VivoFreeformUtils.isRom13();
    }

    public boolean isFos14() {
        return VivoFreeformUtils.isFos14();
    }

    public boolean isFreeformGetMaxRegion() {
        return this.mVivoFreeformWindowManager.isFreeformGetMaxRegion();
    }

    public boolean isInVivoMultiWindowConsiderVisibility() {
        return this.mWms.mAtmService.isSplitScreenModeActivated();
    }

    public boolean isExitFreeformToMultiLandscape(WindowContainer windowContainer, boolean enter) {
        if (windowContainer == null) {
            return false;
        }
        if (windowContainer.asActivityRecord() != null) {
            windowContainer.asActivityRecord().findMainWindow();
        } else if (windowContainer.asTask() != null && windowContainer.asTask().getTopMostActivity() != null) {
            windowContainer.asTask().getTopMostActivity().findMainWindow();
        }
        return false;
    }

    public List<Bundle> getVivoFreeformTasks() {
        return this.mVivoFreeformWindowManager.getVivoFreeformTasks();
    }

    public int getVivoFreeFormTaskSize(boolean excludeInvisible) {
        return this.mVivoFreeformWindowManager.getVivoFreeFormTaskSize(excludeInvisible);
    }

    public void notifyVivoFreeformTaskMiniStateChange(Task task, boolean isMinimized) {
        int message = isMinimized ? 107 : 108;
        SomeArgs args = SomeArgs.obtain();
        args.arg1 = task.realActivity;
        args.argi1 = task.mTaskId;
        args.argi2 = task.mUserId;
        this.mHandler.obtainMessage(message, args).sendToTarget();
    }

    public void notifyGetMaxVivoFreeformNum() {
        this.mHandler.sendEmptyMessage(109);
    }

    public void notifyVivoFreeformAdded(boolean create, int taskId) {
        this.mHandler.obtainMessage(110, taskId, -1, Boolean.valueOf(create)).sendToTarget();
    }

    public void notifyVivoFreeformRemoved(boolean finish, int taskId) {
        this.mHandler.obtainMessage(111, taskId, -1, Boolean.valueOf(finish)).sendToTarget();
    }

    public void updateMinimizeFreeFormIconPos(Point position) {
        this.mVivoFreeformWindowManager.updateMinimizeFreeFormIconPos(position);
    }

    public void setMinimizeFreeFormAnimInfo(IBinder windowToken, Bundle bundle) {
        this.mVivoFreeformWindowManager.setMinimizeFreeFormAnimInfo(windowToken, bundle);
    }

    public Bundle getMinimizeFreeFormAnimInfo(IBinder windowToken, Rect outFromClipBound, Rect outToClipBound, Point outPosition) {
        return this.mVivoFreeformWindowManager.getMinimizeFreeFormAnimInfo(windowToken, outFromClipBound, outToClipBound, outPosition);
    }

    public Bundle getMinimizeFreeFormAnimIconInfo(int taskId) {
        return this.mVivoFreeformWindowManager.getMinimizeFreeFormAnimIconInfo(taskId);
    }

    public VivoFreeFormMinimizeAnimInfo getMinimizeFreeFormShellTransitionInfo(int taskId) {
        return this.mVivoFreeformWindowManager.getMinimizeFreeFormShellTransitionInfo(taskId);
    }

    public void fillFreeFormMinimizeTransitionInfo(Task task, VivoFreeformTaskInfo freeformTaskInfo) {
        this.mVivoFreeformWindowManager.fillFreeFormMinimizeTransitionInfo(task, freeformTaskInfo);
    }

    public void notifyMinimizeFreeFormAnimStatus(IBinder windowToken, String status, long endTime) {
        this.mVivoFreeformWindowManager.notifyMinimizeFreeFormAnimStatus(windowToken, status, endTime);
    }

    public Point getMinimizeFreeFormIconPos() {
        return this.mVivoFreeformWindowManager.getMinimizeFreeFormIconPos();
    }

    public Point getStoredMinimizeFreeformToPoint() {
        return this.mVivoFreeformWindowManager.getStoredMinimizeFreeformToPoint();
    }

    public void updateStoredMinimizeFreeformToPoint(Point point) {
        this.mVivoFreeformWindowManager.updateStoredMinimizeFreeformToPoint(point);
    }

    public void updateFreeformMiniIconVisibility(boolean hide) {
        this.mHandler.obtainMessage(112, Boolean.valueOf(hide)).sendToTarget();
    }

    public boolean getPendingLandscapeFreeformMode() {
        return this.mVivoFreeformWindowManager.getPendingLandscapeFreeformMode();
    }

    public void setPendingLandscapeFreeformMode(boolean pendingLandscapeFreeformMode) {
        this.mVivoFreeformWindowManager.setPendingLandscapeFreeformMode(pendingLandscapeFreeformMode);
    }

    public void onVivoFreeformFocusChanged(int newFocusTaskId) {
        this.mVivoFreeformWindowManager.onVivoFreeformFocusChanged(newFocusTaskId);
    }

    public void onVivoFreeformPersistenceMapChanged(List<Bundle> bundleList) {
        this.mVivoFreeformWindowManager.onVivoFreeformPersistenceMapChanged(bundleList);
    }

    public void cancelGestureSlideResizeIfNeed(Task currentFocus, Task lastFocus) {
        this.mVivoFreeformWindowManager.cancelGestureSlideResizeIfNeed(currentFocus, lastFocus);
    }

    public boolean isVivoFreeformMiniWindowMode(IBinder token) {
        return this.mVivoFreeformWindowManager.isVivoFreeformMiniWindowMode(token);
    }

    public void setVivoFreeformMiniWindowMode(IBinder token, String activityName, String packageName, boolean freeformMiniWindowMode) {
        this.mVivoFreeformWindowManager.setVivoFreeformMiniWindowMode(token, activityName, packageName, freeformMiniWindowMode);
    }

    public boolean isLessThanFreeformMiniWindowCritical(Task freeformTask) {
        return this.mVivoFreeformWindowManager.isLessThanFreeformMiniWindowCritical(freeformTask);
    }

    public boolean needWaitAnimationFinish(WindowState win) {
        return this.mVivoFreeformWindowManager.needWaitAnimationFinish(win);
    }

    public void onAppTransitionFinishedLocked(IBinder token) {
        if (this.mVivoFreeformWindowManager != null) {
            this.mVivoFreeformWindowManager.onAppTransitionFinishedLocked(token);
        }
    }

    public int getFreeformCornerRadius() {
        return this.mVivoFreeformWindowManager.getFreeformCornerRadius();
    }

    public void moveMiniFreeformPosition(Task miniFreeformTask, int operationType) {
        this.mVivoFreeformWindowManager.moveMiniFreeformPosition(miniFreeformTask, operationType);
    }

    public void checkStartRecentActivity(Task miniFreeformTask, ActivityRecord startActivity) {
        this.mVivoFreeformWindowManager.checkStartRecentActivity(miniFreeformTask, startActivity);
    }

    public void resizeTaskWhenFreeFormUnMinimizedIfNeeded(Task task) {
        this.mVivoFreeformWindowManager.resizeTaskWhenFreeFormUnMinimizedIfNeeded(task);
    }

    public boolean cancelDampReboundResizeOrSkipMoveToMini() {
        return this.mVivoFreeformWindowManager.cancelDampReboundResizeOrSkipMoveToMini();
    }

    public void checkStartRecentActivity(int miniFreeformTaskId) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Task miniFreeformTask = this.mWms.mRoot.anyTaskForId(miniFreeformTaskId, 0);
                checkStartRecentActivity(miniFreeformTask, null);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void adjustPositionForVivoFreeformMiniMode(WindowState targetWin) {
        this.mVivoFreeformWindowManager.adjustPositionForVivoFreeformMiniMode(targetWin);
    }

    public Rect hasOtherMiniFreeformInDefaultBounds() {
        return this.mVivoFreeformWindowManager.hasOtherMiniFreeformInDefaultBounds();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void minimizeAllFreeformTask(DisplayContent dc, int operationType) {
        if (dc != null && dc.getDefaultTaskDisplayArea() != null) {
            VSlog.d(TAG, "minimizeAllCurrentFreeformTask when received recents/home broadcast");
            if (FtBuild.isOverSeas() && !VivoFreeformUtils.isFos14()) {
                dc.getDefaultTaskDisplayArea().minimizeAllCurrentFreeformTask(true);
            } else {
                dc.getDefaultTaskDisplayArea().miniFreeformAllCurrentFreeformTask(operationType);
            }
        }
    }

    public void limitFreeformBoundsForException(Task task, Rect bounds) throws Resources.NotFoundException {
        this.mVivoFreeformWindowManager.limitBoundsForException(task, bounds);
    }

    public void setVivoFreeformBoundsMap(List<Bundle> bundleList) {
        this.mVivoFreeformWindowManager.setVivoFreeformBoundsMap(bundleList);
    }

    public Rect getFreeformDefaultBounds(boolean isLandscapeFreeformMode, boolean isMiniFreeform, boolean isGameApp, int skipTaskId, int specialModeType) {
        return this.mVivoFreeformWindowManager.getFreeformDefaultBounds(isLandscapeFreeformMode, isMiniFreeform, isGameApp, skipTaskId, specialModeType);
    }

    public Rect getMiniFreeformDefaultBounds(boolean isLandscape, boolean isLandscapeFreeformMode, Rect screenSize, int specialModeType) {
        return this.mVivoFreeformWindowManager.getMiniFreeformDefaultBounds(isLandscape, isLandscapeFreeformMode, screenSize, specialModeType);
    }

    public Rect getFreeformDefaultBoundsWhenSlipInside(boolean isLandscapeFreeformMode) {
        return this.mVivoFreeformWindowManager.getFreeformDefaultBoundsWhenSlipInside(isLandscapeFreeformMode);
    }

    public Rect getFreeformBoundsForNotificationPull(boolean isLandscapeFreeformMode) {
        return this.mVivoFreeformWindowManager.getFreeformBoundsForNotificationPull(isLandscapeFreeformMode);
    }

    public List<Bundle> getFreeformDefaultBoundsWhenOrientationChange() {
        return this.mVivoFreeformWindowManager.getFreeformDefaultBoundsWhenOrientationChange();
    }

    public Rect getPersistencePackageBounds(String pkgName, int userId, boolean isLandscapeMode) {
        return this.mVivoFreeformWindowManager.getPersistencePackageBounds(pkgName, userId, isLandscapeMode);
    }

    public Rect getFreeformBoundsWhenUnMinimized(int taskId, boolean isForceToRegular) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Task task = this.mWms.mRoot.anyTaskForId(taskId, 0);
                if (task != null) {
                    Rect freeformBoundsWhenUnMinimized = VivoFreeformTaskBoundsUtils.getFreeformBoundsWhenUnMinimized(task, isForceToRegular);
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return freeformBoundsWhenUnMinimized;
                }
                WindowManagerService.resetPriorityAfterLockedSection();
                return null;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public boolean isFreeFromRemoveForDraggingToDeleteArea() {
        return this.mVivoFreeformWindowManager.isFreeFromRemoveForDraggingToDeleteArea();
    }

    public Rect getFreeformLandscapeModeChangeBounds(boolean isPortraitToLandscape, boolean isMiniFreeform, Rect originBounds) {
        return this.mVivoFreeformWindowManager.getFreeformLandscapeModeChangeBounds(isPortraitToLandscape, isMiniFreeform, originBounds);
    }

    public void setIsGestureToMaximize(boolean isGestureToMaximize) {
        this.mVivoFreeformWindowManager.setIsGestureToMaximize(isGestureToMaximize);
    }

    public boolean isGestureToMaximize() {
        return this.mVivoFreeformWindowManager.isGestureToMaximize();
    }

    public void setPendingFreeformBounds(Rect bounds) {
        this.mVivoFreeformWindowManager.setPendingFreeformBounds(bounds);
    }

    public Rect getPendingFreeformBounds() {
        return this.mVivoFreeformWindowManager.getPendingFreeformBounds();
    }

    public void updatePersistencePackageBounds(List<Bundle> persistenceBoundsList) {
        this.mVivoFreeformWindowManager.updatePersistencePackageBounds(persistenceBoundsList);
    }

    public void updatePersistencePackageBounds(List<Bundle> persistenceBoundsList, int displayId) {
        this.mVivoFreeformWindowManager.updatePersistencePackageBounds(persistenceBoundsList, displayId);
    }

    public boolean isNeedSkipMoveToMini(Task task, int operationType) {
        return this.mVivoFreeformWindowManager.isNeedSkipMoveToMini(task, operationType);
    }

    public void associateAnimationStartConsumerIfNeed(Transition transition, Task task, int mixedType) {
        if (this.mVivoFreeformWindowManager != null) {
            this.mVivoFreeformWindowManager.associateAnimationStartConsumerIfNeed(transition, task, mixedType);
        }
    }

    public void remindForFreeformImeToDefault(boolean z) {
        if (sFreeformInputNotiTimes < 3) {
            sFreeformInputNotiTimes = Settings.System.getIntForUser(this.mContext.getContentResolver(), VivoFreeformUtils.VIVO_SETTINGS_IME_FREEFORM_REMIND_TIME, 0, -2);
            VSlog.d(TAG, "remindForFreeformImeToDefault sFreeformInputNotiTimes = " + sFreeformInputNotiTimes);
        }
        if (sFreeformInputNotiTimes < 3 && isInVivoFreeform()) {
            VSlog.d(TAG, "remindForFreeformImeToDefault show = " + z);
            Settings.System.putIntForUser(this.mContext.getContentResolver(), VivoFreeformUtils.VIVO_FREEFORM_IME_SETTINGS_STATE, z ? 1 : 0, -2);
        }
    }

    public boolean isLandOrientationFreeform(int taskId) {
        Task task;
        if (taskId == -1 || (task = this.mWms.mRoot.anyTaskForId(taskId, 0)) == null || task.getTopMostActivity() == null) {
            return false;
        }
        int orientation = task.getTopMostActivity().getRequestedOrientation();
        boolean isLandOrientation = orientation == 0 || orientation == 6 || orientation == 8 || orientation == 11;
        if ((VivoFreeformUtils.sIsPadDevice || VivoFreeformUtils.isFoldDev()) && !isLandOrientation && task.getTopMostActivity().mActivityComponent != null && !VivoFreeformTaskBoundsUtils.isStatusBarVisible(this.mContext) && "com.tencent.qqlive/.ona.activity.VideoDetailActivity".equals(task.getTopMostActivity().mActivityComponent.flattenToShortString())) {
            isLandOrientation = true;
        }
        VSlog.d(TAG, "[isLandOrientationFreeform] isLandOrientation = " + isLandOrientation + ", orientation = " + orientation + ", task = " + task + ", activity = " + task.getTopMostActivity());
        return isLandOrientation;
    }

    public void calculateFreeFormChangeInfo(ArrayList<Transition.ChangeInfo> infos, int type, boolean isRotation) {
        if (this.mVivoFreeformWindowManager != null) {
            this.mVivoFreeformWindowManager.calculateFreeFormChangeInfo(infos, type, isRotation);
        }
    }

    public ArrayList<Transition.ChangeInfo> calculateTargetsForVivoFreeform(ArrayList<Transition.ChangeInfo> targets, Transition transition) {
        if (this.mVivoFreeformWindowManager != null) {
            return this.mVivoFreeformWindowManager.calculateTargetsForVivoFreeform(targets, transition);
        }
        return targets;
    }

    public boolean skipMarkRedrawReportedForFreeformSlide(WindowState win, DisplayContent displayContent) {
        return this.mVivoFreeformWindowManager.skipMarkRedrawReportedForFreeformSlide(win, displayContent);
    }

    public void showFreeformResizeGuide(IBinder token, int type) {
        if (this.mVivoFreeformWindowManager != null) {
            this.mVivoFreeformWindowManager.showFreeformResizeGuide(token, type);
        }
    }

    public void removeShowingFreeformResizeGuide(Task task) {
        if (this.mVivoFreeformWindowManager != null) {
            this.mVivoFreeformWindowManager.removeShowingFreeformResizeGuide(task);
        }
    }

    public void showFreeformResizeGuideWhenVisible(Task task) {
        if (this.mVivoFreeformWindowManager != null) {
            this.mVivoFreeformWindowManager.showFreeformResizeGuideWhenVisible(task);
        }
    }

    public int useSnapshotState(int module) {
        if (this.mSnapshotWindow == null) {
            return 0;
        }
        return this.mSnapshotWindow.useSnapshotState(module);
    }

    public void createSnapshotWindow(int module) {
        if (this.mSnapshotWindow != null) {
            this.mSnapshotWindow.createSnapshotWindow(module);
        }
    }

    public void setSnapshotVisibility(int module, boolean show) throws InterruptedException {
        if (this.mSnapshotWindow != null) {
            this.mSnapshotWindow.setSnapshotVisibility(module, show);
        }
    }

    public void setUnlockWay(boolean googleUnlock, int module) {
        if (this.mSnapshotWindow != null) {
            this.mSnapshotWindow.setUnlockWay(googleUnlock, module);
        }
    }

    public void setUnlockFlags(int module, int flags) {
        if (this.mSnapshotWindow != null) {
            this.mSnapshotWindow.setUnlockFlags(module, flags);
        }
    }

    public void hideNightClock(int module, boolean hide) {
        if (this.mSnapshotWindow != null) {
            this.mSnapshotWindow.hideNightClock(module, hide);
        }
    }

    public void setDialogInKeyguard(boolean inKeyguard) {
        if (this.mSnapshotWindow != null) {
            this.mSnapshotWindow.setDialogInKeyguard(inKeyguard);
        }
    }

    public void addSnapshotWinLocked(WindowState win) throws InterruptedException {
        if (this.mSnapshotWindow != null) {
            this.mSnapshotWindow.addSnapshotWinLocked(win);
        }
    }

    public void removeSnapshotWinLocked(WindowState win) {
        if (this.mSnapshotWindow != null) {
            this.mSnapshotWindow.removeSnapshotWinLocked(win);
        }
    }

    public boolean transitionAnimIsClosed() {
        return this.mSnapshotWindow != null && this.mSnapshotWindow.transitionAnimIsClosed();
    }

    public boolean needCancleAnim() {
        return this.mSnapshotWindow != null && this.mSnapshotWindow.needCancleAnim();
    }

    public boolean snapshotWinIsVisible() {
        return this.mSnapshotWindow != null && this.mSnapshotWindow.snapshotWinIsVisible();
    }

    public boolean notShowStartingWindows() {
        return this.mSnapshotWindow != null && this.mSnapshotWindow.notShowStartingWindows();
    }

    public void onFreezingDisplay(boolean start, int frozenDisplayId, long startFreezeTime) {
        if (this.mSnapshotWindow != null) {
            this.mSnapshotWindow.onFreezingDisplay(start, frozenDisplayId, startFreezeTime);
        }
    }

    public float showDimLayerGetForceAlpha(WindowState win, WindowContainer host, float alpha) {
        if (this.mSnapshotWindow != null) {
            return this.mSnapshotWindow.showDimLayerGetForceAlpha(win, host, alpha);
        }
        return alpha;
    }

    public boolean fastUnlockForceShowDimLayer(WindowState win) {
        return this.mSnapshotWindow != null && this.mSnapshotWindow.fastUnlockForceShowDimLayer(win);
    }

    public boolean isSnapshotWindow(WindowState wallpaperTargetWindow) {
        if (wallpaperTargetWindow != null && wallpaperTargetWindow.mAttrs != null) {
            String title = "" + ((Object) wallpaperTargetWindow.mAttrs.getTitle());
            if (SnapshotConfig.SNAPSHOT_WINDOW_TITLE.equals(title)) {
                return true;
            }
            return false;
        }
        return false;
    }

    public void notifyRotationChanged(int rotation) {
        if (this.mSnapshotWindow != null) {
            this.mSnapshotWindow.notifyRotationChanged(rotation);
        }
    }

    public void systemReady() {
        if (this.mSnapshotWindow != null) {
            this.mSnapshotWindow.systemReady();
        }
        if (this.mVivoFreeformWindowManager != null) {
            this.mVivoFreeformWindowManager.systemReady();
        }
        if (this.mVivoStartingSurfaceController != null) {
            this.mVivoStartingSurfaceController.systemReady(this.mWms);
        }
    }

    public boolean isGoogleUnlock() {
        return this.mSnapshotWindow != null && this.mSnapshotWindow.isGoogleUnlock();
    }

    public boolean needWaitingForDrawn(WindowState win) {
        boolean needWaiting = false;
        try {
            if (isGoogleUnlock() && win != null && !win.mRemoved && win.mActivityRecord != null && (win.mActivityRecord.isState(ActivityRecord.State.RESUMED) || win.mActivityRecord.isState(ActivityRecord.State.STARTED) || win.mActivityRecord.isTopRunningActivity())) {
                needWaiting = true;
            }
            if (win != null && !win.mRemoved && (win.mAttrs.flags & 524288) != 0 && this.mWms.mPolicy.isKeyguardOccluded() && win.mActivityRecord != null && win.mActivityRecord.isTopRunningActivity()) {
                needWaiting = true;
            }
            if ("foldable".equals(FtDeviceInfo.getDeviceType()) && win != null && this.mWms.mShouldWaitForKeyguard && this.mWms.mPolicy.isKeyguardHostWindow(win.mAttrs) && !this.mWms.mIsTransitioning && !this.mWms.mPolicy.isKeyguardOccluded() && this.mWms.mAtmService.mKeyguardController.isKeyguardLocked(0)) {
                VSlog.d(TAG, "fold phone need to wait for NotificationShade here!");
                return true;
            }
            return needWaiting;
        } catch (Exception e) {
            VSlog.w(TAG, "Exception: ", e);
            return needWaiting;
        }
    }

    public void focusAppHasDrawn(WindowState win, SurfaceControl.Transaction t) {
        if (this.mSnapshotWindow != null) {
            this.mSnapshotWindow.focusAppHasDrawn(win, t);
        }
    }

    public boolean isHideByBiometric(WindowState win, float shownAlpha) {
        return this.mSnapshotWindow != null && this.mSnapshotWindow.isHideByBiometric(win, shownAlpha);
    }

    public void vivoOnWindowFocusChanged(int displayId, WindowState oldFocus, WindowState newFocus) {
        if (this.mSnapshotWindow != null) {
            this.mSnapshotWindow.vivoOnWindowFocusChanged(displayId, oldFocus, newFocus);
        }
    }

    public void recentsAnimHideFocusActivity(Task restoreTargetBehindRootTask) {
        if (this.mSnapshotWindow != null) {
            this.mSnapshotWindow.recentsAnimHideFocusActivity(restoreTargetBehindRootTask);
        }
    }

    public void updateHasSurfaceView(Session session, IWindow window, boolean attached) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                WindowState windowState = this.mWms.windowForClientLocked(session, window, false);
                if (windowState != null) {
                    VSlog.i(TAG, "updateHasSurfaceView: attached = " + attached + ", " + windowState);
                    if (attached) {
                        windowState.surfaceViewAttached();
                    } else {
                        windowState.surfaceViewDetached();
                    }
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void notifyFingerprintUiMotionEventIfNeeded(MotionEvent event) {
        if (this.mWms.isKeyguardLocked()) {
            FingerprintKeyguardInternal fingerprintUnlockController = getFingerprintUnlockController();
            int action = event.getAction();
            if (fingerprintUnlockController != null) {
                if (action == 0 || action == 1 || action == 3) {
                    VLog.d(TAG, "notifyFingerprintUiMotionEventIfNeeded, action = " + action);
                    boolean isDown = action == 0;
                    fingerprintUnlockController.onMotionEventAction(isDown);
                    return;
                }
            }
            VLog.d(TAG, "fingerprintUnlockController is null!");
        }
    }

    private FingerprintKeyguardInternal getFingerprintUnlockController() {
        if (this.mFingerprintUnlockController == null) {
            this.mFingerprintUnlockController = (FingerprintKeyguardInternal) LocalServices.getService(FingerprintKeyguardInternal.class);
        }
        return this.mFingerprintUnlockController;
    }

    public void startFreezingDisplayLockedBoost() {
        if (this.mPerf == null) {
            this.mPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        }
        if (this.mPerf != null) {
            this.mPerf.perfHint(4233, (String) null);
        }
    }

    public void stopFreezingDisplayLockedBoostRelease() {
        if (this.mPerf != null) {
            this.mPerf.perfLockRelease();
        }
    }

    public Interpolator getMagicWindowMoveInterpolator(int displayId) {
        return this.mMagicWindowMoveInterpolator.get(Integer.valueOf(displayId));
    }

    public void setMagicWindowMoveInterpolator(int displayId, Interpolator interpolator) {
        if (this.mMagicWindowMoveInterpolator == null) {
            this.mMagicWindowMoveInterpolator = new HashMap<>();
        }
        this.mMagicWindowMoveInterpolator.put(Integer.valueOf(displayId), interpolator);
    }

    public void setMagicWindowAnimation(int displayId, boolean isStart, Animation enter, Animation exit) {
        if (displayId == 0) {
            if (isStart) {
                this.mActivityStartAnimations[0] = enter;
                this.mActivityStartAnimations[1] = exit;
                return;
            } else {
                this.mActivityFinishAnimations[0] = enter;
                this.mActivityFinishAnimations[1] = exit;
                return;
            }
        }
        if (isStart) {
            this.mActivityStartAnimationsForVirtual[0] = enter;
            this.mActivityStartAnimationsForVirtual[1] = exit;
        } else {
            this.mActivityFinishAnimationsForVirtual[0] = enter;
            this.mActivityFinishAnimationsForVirtual[1] = exit;
        }
    }

    public Animation getMagicWindowAnimation(Animation animation, boolean enter, int transit, ActivityRecord ar, Rect frame) {
        VivoMultiLandsWindowService vivoMLService = VivoMultiLandsWindowService.getInstance(ar.getDisplayId());
        if (!VivoMwUtils.isEnabled(ar.getDisplayId()) || vivoMLService == null) {
            return animation;
        }
        if (!ar.inVivoMagicWindowingMode()) {
            Task topFocusTask = vivoMLService.getFocusedTopTask();
            if (!enter && ar.isActivityTypeHome() && transit == 12 && topFocusTask != null && topFocusTask.inVivoMagicWindowingMode()) {
                return VivoMultiLandsWinAnimation.getMwWallpaperCloseAnimation();
            }
            return animation;
        }
        if (vivoMLService.getConfig().isSupportAppTaskSplitScreen(vivoMLService.getRealPkgName(ar))) {
            return null;
        }
        if (VivoMultiLandsConstants.KEEP_BOTTOM_ACTIVITY_STATE_WHEN_TOP.contains(vivoMLService.getClassName(ar))) {
            VSlog.i(TAG, "getMagicWindowAnimation, translucent, use origin animation, ar=" + ar);
            return animation;
        }
        if (vivoMLService.clearAnimationForMultiLandscape(ar, enter, transit)) {
            return null;
        }
        WindowState windowState = ar.findMainWindow();
        if (ar.inVivoMagicWindowingMode() && windowState != null) {
            frame.set(0, 0, (int) (ar.getBounds().width() * windowState.mMwUsedScaleFactor), (int) (ar.getBounds().height() * windowState.mMwUsedScaleFactor));
        }
        if (!isMagicWindowAnimation(transit)) {
            return animation;
        }
        if ((transit == 12 && enter) || vivoMLService.isFullScreenActivity(ar)) {
            return animation;
        }
        boolean isStart = (transit == 9 || transit == 7 || transit == 25) ? false : true;
        if (transit == 34) {
            isStart = isStart && enter;
        }
        return ar.getDisplayId() == 0 ? isStart ? enter ? this.mActivityStartAnimations[0] : this.mActivityStartAnimations[1] : enter ? this.mActivityFinishAnimations[0] : this.mActivityFinishAnimations[1] : isStart ? enter ? this.mActivityStartAnimationsForVirtual[0] : this.mActivityStartAnimationsForVirtual[1] : enter ? this.mActivityFinishAnimationsForVirtual[0] : this.mActivityFinishAnimationsForVirtual[1];
    }

    public void calculateTargetsForMultiLands(ArrayList<Transition.ChangeInfo> infos, int type) {
        if (infos.size() == 0) {
            return;
        }
        HashMap<DisplayContent, ArrayList<Transition.ChangeInfo>> transitionMaps = new HashMap<>();
        Iterator<Transition.ChangeInfo> it = infos.iterator();
        while (it.hasNext()) {
            Transition.ChangeInfo info = it.next();
            DisplayContent dc = info.mContainer.getDisplayContent();
            if (dc != null) {
                if (!transitionMaps.containsKey(dc)) {
                    transitionMaps.put(dc, new ArrayList<>());
                }
                transitionMaps.get(dc).add(info);
            }
        }
        for (DisplayContent dc2 : transitionMaps.keySet()) {
            VivoMultiLandsWindowService vivoMLService = VivoMultiLandsWindowService.getInstance(dc2.getDisplayId());
            if (VivoMwUtils.isEnabled(dc2.getDisplayId()) && vivoMLService != null) {
                vivoMLService.calculateTargetsForMultiLands(transitionMaps.get(dc2), type, infos);
            }
        }
    }

    public void handleDisplayChangeEndToApp(DisplayContent dc) {
        VivoMultiLandsWindowService vivoMLService = VivoMultiLandsWindowService.getInstance(dc.getDisplayId());
        if (!VivoMwUtils.isEnabled(dc.getDisplayId()) || vivoMLService == null) {
            return;
        }
        vivoMLService.handleDisplayChangeEndToApp();
    }

    private boolean isMagicWindowAnimation(int transit) {
        return (transit == 13 || transit == 20 || transit == 10 || transit == 0) ? false : true;
    }

    public boolean isOverrideConfigForMultiLandscape(Configuration config) {
        if (!VivoMwUtils.ENABLED || this.mDefaultVivoMLService == null) {
            return false;
        }
        boolean isNormalScreenLand = config.orientation == 2;
        if (isNormalScreenLand || VivoMwUtils.IS_FOLD_SCREEN_DEVICE) {
            return this.mDefaultVivoMLService.isOverrideConfigForMultiLandscape(config);
        }
        return false;
    }

    public void setMultiLandsServiceInit() {
        this.mDefaultVivoMLService = VivoMultiLandsWindowService.getInstance();
    }

    public boolean needDetect(int displayId, String packageName) {
        if (!VivoMwUtils.isEnabled(displayId) || VivoMultiLandsWindowService.getInstance(displayId) == null) {
            return false;
        }
        boolean isNeedDetect = VivoMultiLandsWindowService.getInstance(displayId).isNeedDect(packageName);
        VSlog.i(TAG, "needDetect, pkg:" + packageName + " isNeedDetect:" + isNeedDetect);
        return isNeedDetect;
    }

    public boolean setMainWindow(IBinder token) {
        VivoMultiLandsWindowService vivoMLService;
        ActivityRecord detectedActivity = ActivityRecord.forTokenLocked(token);
        VSlog.i(TAG, "setMainWindow, detectedActivity:" + detectedActivity);
        if (detectedActivity == null || detectedActivity.finishing || !VivoMwUtils.isEnabled(detectedActivity.getDisplayId()) || (vivoMLService = VivoMultiLandsWindowService.getInstance(detectedActivity.getDisplayId())) == null) {
            return false;
        }
        String pkgName = detectedActivity.packageName;
        if (!vivoMLService.isNeedDect(pkgName)) {
            return false;
        }
        if (!pkgName.equals(detectedActivity.processName)) {
            VSlog.i(TAG, "setMainWindow,  processName=" + detectedActivity.processName + " Activity =" + detectedActivity);
            return true;
        }
        if (vivoMLService.isSupportMainAttachedMode(pkgName) && vivoMLService.hasAnalysisMains(pkgName) && vivoMLService.isTaskHasAnalysisMain(detectedActivity)) {
            VSlog.i(TAG, "setMainWindow,  already has main");
            return true;
        }
        VSlog.i(TAG, "setMainWindow, putDetectedResult, host: " + detectedActivity);
        String homeName = vivoMLService.getClassName(detectedActivity);
        vivoMLService.setAnalysisMains(pkgName, homeName);
        return true;
    }

    public boolean getDeviceFolding() {
        return this.mDeviceFolding;
    }

    public void setDeviceFolding(boolean folding) {
        if (!VivoMultiLandsWindowFeature.IS_VIVO_DEVICE_FOLDING_CONFIG || this.mDeviceFolding == folding) {
            return;
        }
        if (this.mHandler.hasCallbacks(this.mResetDeviceFoldingRunnable)) {
            this.mHandler.removeCallbacks(this.mResetDeviceFoldingRunnable);
        }
        if (folding) {
            this.mHandler.postDelayed(this.mResetDeviceFoldingRunnable, 1500L);
        }
        VSlog.d("WindowManager", "setDeviceFolding folding" + folding);
        this.mDeviceFolding = folding;
    }

    public boolean isPackageEnableMultiLands(int displayId, String pkg) {
        if (pkg == null || VivoMultiLandsWindowService.getInstance(displayId) == null) {
            return false;
        }
        return VivoMultiLandsWindowService.getInstance(displayId).isPackageEnableMultiLands(pkg);
    }

    public void replaceAttachPage(String pkgName, String attachPage, Bundle bundle) {
        ArrayList<VivoMultiLandsWindowService> serviceList = VivoMultiLandsWindowService.getServiceList();
        if (!serviceList.isEmpty()) {
            Iterator<VivoMultiLandsWindowService> it = serviceList.iterator();
            while (it.hasNext()) {
                VivoMultiLandsWindowService service = it.next();
                service.replaceAttachPage(pkgName, attachPage, bundle);
            }
        }
    }

    public boolean isVideoFullScreenForMultiLands(int displayId) {
        if (VivoMultiLandsWindowService.getInstance(displayId) == null) {
            return false;
        }
        return VivoMultiLandsWindowService.getInstance(displayId).isTopInVideoFullScreen();
    }

    public boolean isNeedStartByNewTaskActivity(ActivityRecord ar) {
        if (ar == null || VivoMultiLandsWindowService.getInstance(ar.getDisplayId()) == null) {
            return false;
        }
        return VivoMultiLandsWindowService.getInstance(ar.getDisplayId()).isNeedStartByNewTaskActivity(ar);
    }

    public boolean isPkgEnableMultiLandsForEmbedding(int displayId, String pkg) {
        if (pkg == null || VivoMultiLandsWindowService.getInstance(displayId) == null) {
            return false;
        }
        return VivoMultiLandsWindowService.getInstance(displayId).isPackageEnableForEmbedding(pkg);
    }

    public boolean hasMultiLandsConfig(String pkg) {
        if (pkg == null || this.mDefaultVivoMLService == null) {
            return false;
        }
        return this.mDefaultVivoMLService.hasMultiLandsConfig(pkg);
    }

    public Bundle getMultiLandsPackageInfoForEmbedding(String pkg) {
        if (pkg == null) {
            return null;
        }
        int displayId = findRealDisplayIdForMultiLands(pkg);
        VivoMultiLandsWindowService mws = VivoMultiLandsWindowService.getInstance(displayId);
        if (mws == null) {
            return null;
        }
        return mws.getMultiLandsPackageInfoForEmbedding(pkg);
    }

    private int findRealDisplayIdForMultiLands(String pkgName) {
        int displayId = 0;
        for (int i = 0; i < this.mWms.mAtmService.mRootWindowContainer.getChildCount(); i++) {
            try {
                ActivityRecord rootAr = (ActivityRecord) Optional.ofNullable(this.mWms.mAtmService.mRootWindowContainer.getChildAt(i)).map(new Function() { // from class: com.android.server.wm.VivoWmsImpl$$ExternalSyntheticLambda2
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return ((DisplayContent) obj).getDefaultTaskDisplayArea();
                    }
                }).map(new Function() { // from class: com.android.server.wm.VivoWmsImpl$$ExternalSyntheticLambda3
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return ((TaskDisplayArea) obj).getTopRootTask();
                    }
                }).map(new Function() { // from class: com.android.server.wm.VivoWmsImpl$$ExternalSyntheticLambda4
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return ((Task) obj).getRootActivity();
                    }
                }).orElse(null);
                if (rootAr != null && !rootAr.isFinishing() && rootAr.intent != null && rootAr.intent.getComponent() != null && pkgName.equals(rootAr.intent.getComponent().getPackageName())) {
                    displayId = rootAr.getDisplayId();
                    VSlog.i(TAG, "findRealDisplayIdForMultiLands find root activity:" + rootAr + " displayId = " + displayId);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "findRealDisplayIdForMultiLands find root fail : " + e.getMessage());
            }
        }
        return displayId;
    }

    public void updateFocusActivityForMultiLandscape(WindowState focusedWindow, WindowState touchedWindow) {
        if (focusedWindow != null && touchedWindow != null && VivoMwUtils.isEnabled(touchedWindow.getDisplayId()) && VivoMultiLandsWindowService.getInstance(touchedWindow.getDisplayId()) != null && focusedWindow.inVivoMagicWindowingMode() && touchedWindow.getTask() != null && focusedWindow.getTask() == touchedWindow.getTask()) {
            if (VivoMwUtils.LOG_SWITCH) {
                VSlog.d(TAG, "updateFocusActivityForMultiLandscape, middle onPointerDownOutsideFocusLocked, for focus :" + focusedWindow + ",touchedWindow is " + touchedWindow);
            }
            if (touchedWindow.getAppToken() != null) {
                VivoMultiLandsWindowService.getInstance(touchedWindow.getDisplayId()).updateFocusActivityForMultiLandscape(ActivityRecord.forTokenLocked(touchedWindow.getAppToken()));
            }
        }
    }

    public Task getTopFocusedTaskForMultiLands(Task focusedRoot) {
        if (focusedRoot != null) {
            return VivoMultiLandsWindowService.getInstance(focusedRoot.getDisplayId()).getFocusedTopTask();
        }
        return null;
    }

    public Bundle invokeSync(String packageName, String method, String params, Bundle objects) {
        if (VivoMwUtils.ENABLED && this.mDefaultVivoMLService != null) {
            return this.mDefaultVivoMLService.invokeSync(packageName, method, params, objects);
        }
        return null;
    }

    public boolean startDoubleWpsSplitScrean(Intent intent) {
        if (intent != null && this.mWms.mAtmService.getVivoSplitScreenManager() != null) {
            Bundle data = new Bundle();
            data.putParcelable("wpsIntent", intent);
            this.mWms.mAtmService.getVivoSplitScreenManager().enterSplitScreenByWps(data);
            return false;
        }
        return false;
    }

    public Rect getWpsSplitScreanHotArea() {
        DisplayMetrics dm = new DisplayMetrics();
        Rect backRect = null;
        try {
            this.mContext.getDisplay().getRealMetrics(dm);
            backRect = new Rect();
            int screenWidth = dm.widthPixels;
            int screenHeight = dm.heightPixels;
            float ratio = screenHeight > screenWidth ? screenHeight / screenWidth : screenWidth / screenHeight;
            if (ratio > 1.67f) {
                if (dm.widthPixels > dm.heightPixels) {
                    backRect.set(new Rect(300, 0, dm.widthPixels - 300, dm.heightPixels));
                } else {
                    backRect.set(new Rect(0, 300, dm.widthPixels, dm.heightPixels - 300));
                }
            } else {
                backRect.set(new Rect(400, 200, dm.widthPixels - 400, dm.heightPixels - 200));
            }
        } catch (Exception e) {
            VSlog.e(TAG, "initMultiLandsDisplayMetrics DisplayMetrics e:" + e);
            e.printStackTrace();
        }
        return backRect;
    }

    public IBinder getCustomEmbeddingFocusedTFToken(int taskId) {
        Task task = this.mWms.mRoot.anyTaskForId(taskId, 0);
        if (task == null) {
            return null;
        }
        return task.getCustomEmbeddingFocusedTFToken();
    }

    public int[] getMultiLandsSystemConfig() {
        int[] config = new int[3];
        if (VivoMwUtils.ENABLED && this.mDefaultVivoMLService != null) {
            config[0] = this.mDefaultVivoMLService.getConfig().getDragMiddlePadding();
            config[1] = this.mDefaultVivoMLService.getConfig().getLeftPadding();
            config[2] = this.mDefaultVivoMLService.getConfig().getRightPadding();
        }
        return config;
    }

    private WindowState getAdjacentWindowState(WindowState win) {
        ActivityRecord adjacentAr;
        if (win.mActivityRecord == null || win.mActivityRecord.getTaskFragment() == null || win.mActivityRecord.getTaskFragment().getAdjacentTaskFragment() == null || (adjacentAr = win.mActivityRecord.getTaskFragment().getAdjacentTaskFragment().topRunningActivity()) == null) {
            return null;
        }
        WindowState adjacentWs = adjacentAr.findMainWindow();
        return adjacentWs;
    }

    public boolean needWaitingForDrawnInEmbeddingWhenScreenOn(WindowState win) {
        WindowState adjacentWs;
        if (!VivoMwUtils.IS_TABLET || this.mWms.isKeyguardShowingAndNotOccluded() || win.mAttrs.type == 3 || win.mActivityRecord == null || win.mActivityRecord.mStartingWindow != null || (adjacentWs = getAdjacentWindowState(win)) == null || adjacentWs.mActivityRecord == null || adjacentWs.mActivityRecord.mStartingWindow != null) {
            return false;
        }
        if (!win.mActivityRecord.isTopRunningActivity() && !adjacentWs.mActivityRecord.isTopRunningActivity()) {
            return false;
        }
        VSlog.d(TAG, "needWaitingForDrawnInEmbeddingWhenScreenOn ws = " + win);
        return true;
    }

    public Configuration getTargetConfigFromDa(DisplayArea<?> da, String pkg) {
        if (da == null || da.getDisplayContent() == null || VivoMultiLandsWindowService.getInstance(da.getDisplayContent().mDisplayId) == null) {
            return null;
        }
        return VivoMultiLandsWindowService.getInstance(da.getDisplayContent().mDisplayId).getTargetConfigFromDa(da, pkg);
    }

    public Bitmap[] getEmbeddingBitmaps(IBinder leftAr, IBinder rightAr) {
        VivoMultiLandsWindowService service;
        ActivityRecord leftSideAr = ActivityRecord.forTokenLocked(leftAr);
        ActivityRecord rightSideAr = ActivityRecord.forTokenLocked(rightAr);
        if (leftSideAr != null && rightSideAr != null && (service = VivoMultiLandsWindowService.getInstance(leftSideAr.getDisplayId())) != null) {
            Bitmap leftSideArBm = service.getUI().getMultiLandsScreenshot(leftSideAr, service.getNavHeight(), 0.1f);
            Bitmap rightSideArBm = service.getUI().getMultiLandsScreenshot(rightSideAr, service.getNavHeight(), 0.1f);
            return new Bitmap[]{leftSideArBm, rightSideArBm};
        }
        return null;
    }

    public void updateVivoMultiLandsOnlineConfig(Bundle data) throws NumberFormatException {
        VivoMultiLandsSpecialListManager.getInstance(this.mContext).updateVivoMultiLandsOnlineConfig(data);
    }

    public boolean isInVivoMultiLandsConfig(String key, String packageName) {
        int displayId = findRealDisplayIdForMultiLands(packageName);
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(displayId);
        if (service != null) {
            return service.isInVivoMultiLandsConfig(key, packageName);
        }
        return false;
    }

    public void saveMultiLandsDialogFirstKey() {
        VivoMultiLandsWindowService vivoMLService = VivoMultiLandsWindowService.getInstance();
        if (vivoMLService != null) {
            vivoMLService.saveFirstKey();
        }
    }

    public boolean inDragFullscreenMode(WindowState windowState) {
        VivoMultiLandsWindowService mws;
        if (windowState == null || windowState.mActivityRecord == null || (mws = VivoMultiLandsWindowService.getInstance(windowState.getDisplayId())) == null) {
            return false;
        }
        return mws.inDragFullscreenMode(windowState.mActivityRecord.getTask());
    }

    public Bundle getTaskInfoForDivider(IBinder leftAr) {
        Bundle result = new Bundle();
        ActivityRecord leftSideAr = ActivityRecord.forTokenLocked(leftAr);
        if (leftSideAr == null || leftSideAr.getTask() == null) {
            return result;
        }
        result.putObject("taskSurface", new SurfaceControl(leftSideAr.getTask().getSurfaceControl(), "MultiLandsDivider.getTaskSurface"));
        VivoMultiLandsWindowService mws = VivoMultiLandsWindowService.getInstance(leftSideAr.getDisplayId());
        if (mws != null) {
            result.putBoolean("isNavVisible", mws.isNavigationBarVisible(leftSideAr.getDisplayId()));
            result.putInt("navPosition", mws.getNavigationBarPos(leftSideAr.getDisplayId()));
            result.putInt("navHeight", mws.getNavHeight());
            result.putInt("leftNavMargin", mws.getLeftNavMargin(mws.getNavigationBarPos(leftSideAr.getDisplayId())));
            result.putInt("navOccupyColor", mws.getUI().getMlDividerNavOccupyColor(mws.getPackageName(leftSideAr), mws.isNightMode(leftSideAr)));
        }
        return result;
    }

    public void recordTipCount(String key, int count) {
        Settings.Global.putInt(this.mContext.getContentResolver(), key, count);
    }

    public int[] getTipCount(List<String> keyList) {
        int[] results = new int[2];
        for (int i = 0; i < keyList.size(); i++) {
            results[i] = Settings.Global.getInt(this.mContext.getContentResolver(), keyList.get(i), 0);
        }
        return results;
    }

    public void registerVivoMlDividerTaskStateListener(final int taskId, IBinder token) throws RemoteException {
        VSlog.d(TAG, "registerVivoMlDividerTaskStateListener taskId: " + taskId);
        final IVivoMlDividerTaskStateListener listener = IVivoMlDividerTaskStateListener.Stub.asInterface(token);
        if (token != null) {
            try {
                token.linkToDeath(new IBinder.DeathRecipient() { // from class: com.android.server.wm.VivoWmsImpl$$ExternalSyntheticLambda9
                    @Override // android.os.IBinder.DeathRecipient
                    public final void binderDied() {
                        this.f$0.lambda$registerVivoMlDividerTaskStateListener$3(taskId);
                    }
                }, 0);
            } catch (RemoteException e) {
                VSlog.e(TAG, "registerVivoMlDividerTaskStateListener: linkToDeath failed, taskId: " + taskId);
            }
        }
        if (listener != null) {
            this.mWms.mH.post(new Runnable() { // from class: com.android.server.wm.VivoWmsImpl$$ExternalSyntheticLambda10
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerVivoMlDividerTaskStateListener$4(taskId, listener);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$registerVivoMlDividerTaskStateListener$4(int taskId, IVivoMlDividerTaskStateListener listener) {
        this.mMlDividerTaskStateListener.put(Integer.valueOf(taskId), listener);
    }

    /* renamed from: unRegisterVivoMlDividerTaskStateListener, reason: merged with bridge method [inline-methods] */
    public void lambda$registerVivoMlDividerTaskStateListener$3(final int taskId) {
        VSlog.d(TAG, "unRegisterVivoMlDividerTaskStateListener taskId: " + taskId);
        this.mWms.mH.post(new Runnable() { // from class: com.android.server.wm.VivoWmsImpl$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$unRegisterVivoMlDividerTaskStateListener$5(taskId);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$unRegisterVivoMlDividerTaskStateListener$5(int taskId) {
        this.mMlDividerTaskStateListener.remove(Integer.valueOf(taskId));
    }

    public void notifyMlDividerTaskState(final int taskId, final NotifyMlDividerType type, final Bundle data) {
        this.mWms.mH.post(new Runnable() { // from class: com.android.server.wm.VivoWmsImpl$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyMlDividerTaskState$6(taskId, data, type);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyMlDividerTaskState$6(int taskId, Bundle data, NotifyMlDividerType type) {
        IVivoMlDividerTaskStateListener listener = this.mMlDividerTaskStateListener.get(Integer.valueOf(taskId));
        if (listener == null || data == null) {
            return;
        }
        try {
            switch (AnonymousClass7.$SwitchMap$com$vivo$multilands$NotifyMlDividerType[type.ordinal()]) {
                case 1:
                    listener.onTaskFragmentTransitionStarted(data.getInt("transType"));
                    break;
                case 2:
                    listener.onTaskFragmentTransitionFinished(data.getInt("transType"));
                    break;
                case 3:
                    listener.onTaskFragmentsAllDrawn();
                    break;
                case 4:
                    int navHeight = data.getInt("navHeight");
                    int navPos = data.getInt("navPos");
                    boolean navVisible = data.getBoolean("navVisible");
                    listener.onNavHeightChanged(navHeight, navPos, navVisible);
                    break;
                case 5:
                    listener.onPermissionActivityStarted(data.getBoolean("permissionActivityStarted"));
                    break;
            }
        } catch (RemoteException e) {
            VSlog.e(TAG, "notify task state failed, taskId: " + taskId + ", type: " + type);
        }
    }

    /* renamed from: com.android.server.wm.VivoWmsImpl$7, reason: invalid class name */
    static /* synthetic */ class AnonymousClass7 {
        static final /* synthetic */ int[] $SwitchMap$com$vivo$multilands$NotifyMlDividerType = new int[NotifyMlDividerType.values().length];

        static {
            try {
                $SwitchMap$com$vivo$multilands$NotifyMlDividerType[NotifyMlDividerType.TYPE_TASK_FRAGMENT_TRANSITION_STARTED.ordinal()] = 1;
            } catch (NoSuchFieldError e) {
            }
            try {
                $SwitchMap$com$vivo$multilands$NotifyMlDividerType[NotifyMlDividerType.TYPE_TASK_FRAGMENT_TRANSITION_FINISHED.ordinal()] = 2;
            } catch (NoSuchFieldError e2) {
            }
            try {
                $SwitchMap$com$vivo$multilands$NotifyMlDividerType[NotifyMlDividerType.TYPE_TASK_FRAGMENT_ALL_DRAWN.ordinal()] = 3;
            } catch (NoSuchFieldError e3) {
            }
            try {
                $SwitchMap$com$vivo$multilands$NotifyMlDividerType[NotifyMlDividerType.TYPE_NAV_HEIGHT_CHANGED.ordinal()] = 4;
            } catch (NoSuchFieldError e4) {
            }
            try {
                $SwitchMap$com$vivo$multilands$NotifyMlDividerType[NotifyMlDividerType.TYPE_PERMISSION_ACTIVITY_STARTED.ordinal()] = 5;
            } catch (NoSuchFieldError e5) {
            }
        }
    }

    public boolean getIsVivoIndependentRotationEnabled() {
        if (!sIsSupportIndependentRotation) {
            return false;
        }
        boolean disable = this.mVivoWindowPolicyController != null ? this.mVivoWindowPolicyController.getDisableVivoIndependentRotation() : false;
        return !disable;
    }

    public int getVivoRotatePolicy(String name) {
        if (this.mVivoWindowPolicyController != null) {
            return this.mVivoWindowPolicyController.getVivoRotatePolicy(name);
        }
        return 0;
    }

    public void dumpWmsDataHistory(PrintWriter pw) {
        VivoWmsDataManager.getInstance().dumpWmsDataHistory(pw);
    }

    public boolean isPinnedStackExistImpl() {
        boolean z;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Task pinnedStack = this.mWms.mRoot.getDefaultTaskDisplayArea().getRootPinnedTask();
                z = pinnedStack != null;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return z;
    }

    public void calculateAnimBoostChangeInfo(Transition t, ArrayList<Transition.ChangeInfo> infos) {
        if (this.mVivoStartingSurfaceController != null) {
            this.mVivoStartingSurfaceController.calculateAnimBoostChangeInfo(t, infos);
        }
    }

    public void informActivityCreated(IBinder token, WindowAnimBoostManager.WindowAnimBoostInfo animBoostInfo) {
        if (this.mVivoStartingSurfaceController != null) {
            this.mVivoStartingSurfaceController.informActivityCreated(token, animBoostInfo);
        }
    }

    public void reportMainColor(WindowState w, int mainColor) {
        if (this.mVivoStartingSurfaceController != null) {
            this.mVivoStartingSurfaceController.reportMainColor(w, mainColor);
        }
    }

    public void resolveMainColorForAnimBoost(ActivityRecord r) {
        if (this.mVivoStartingSurfaceController != null) {
            this.mVivoStartingSurfaceController.resolveMainColorForAnimBoost(r);
        }
    }

    public void onOpenTransitionSetReady(Transition t, ArrayMap<WindowContainer, Transition.ChangeInfo> changes) {
        if (this.mVivoStartingSurfaceController != null) {
            this.mVivoStartingSurfaceController.onOpenTransitionSetReady(t, changes);
        }
    }

    public void notifyStartingSurfaceDrawn(WindowState windowState) {
        if (this.mVivoStartingSurfaceController != null) {
            this.mVivoStartingSurfaceController.notifyStartingSurfaceDrawn(windowState);
        }
    }

    public void notifyTopResumedActivityChanged(ActivityRecord r, boolean onTop) {
        if (this.mVivoStartingSurfaceController != null) {
            this.mVivoStartingSurfaceController.notifyTopResumedActivityChanged(r, onTop);
        }
    }

    public void informNightModeChangedByUserSwitch() {
        if (this.mVivoStartingSurfaceController != null) {
            this.mVivoStartingSurfaceController.informNightModeChangedByUserSwitch();
        }
    }

    public void informActivityAnimationResult(String activityName, boolean hasAnimation) {
        if (this.mVivoStartingSurfaceController != null) {
            this.mVivoStartingSurfaceController.informActivityAnimationResult(activityName, hasAnimation);
        }
    }

    public void removeRatioView() {
        if (this.mVivoWmsFoldUiUtil != null) {
            this.mVivoWmsFoldUiUtil.removeRatioViewForMultiWindow();
        }
    }

    public int adjustDisplayIdForWindow(WindowManager.LayoutParams attrs, int displayId, int pid) {
        if (!DeviceStateProviderImpl.mIsFlipPhone || ((displayId != Layout.sDisplayLayoutNonDefaultDisplayId && displayId != 0) || this.mWms.mVivoGfxDisplayWms == null || !this.mWms.mVivoGfxDisplayWms.isSupperAppPkg(pid))) {
            return displayId;
        }
        WindowState parentWindow = this.mWms.windowForClientLocked((Session) null, attrs.token, false);
        WindowToken token = null;
        int count = this.mWms.mRoot.mChildren.size();
        int j = 0;
        while (true) {
            if (j >= count) {
                break;
            }
            DisplayContent dc = (DisplayContent) this.mWms.mRoot.mChildren.get(j);
            token = dc.getWindowToken(parentWindow != null ? parentWindow.mAttrs.token : attrs.token);
            if (token == null) {
                j++;
            } else {
                VSlog.d("TAG", "addWindow : find token in WindowToken=" + token + " ,displayId=" + displayId);
                break;
            }
        }
        if (token != null && token.getDisplayContent() != null) {
            return token.getDisplayContent().getDisplayId();
        }
        return getPreferredDisplayId(displayId, attrs);
    }

    private int getPreferredDisplayId(int displayId, final WindowManager.LayoutParams attrs) {
        DisplayContent focusDc;
        if (displayId == this.mWms.mFocusDisplayId || attrs.type < 2000 || attrs.type > 2999 || (focusDc = this.mWms.mRoot.getDisplayContent(this.mWms.mFocusDisplayId)) == null) {
            return displayId;
        }
        boolean hasSamePackgaeActivity = focusDc.forAllActivities(new Predicate() { // from class: com.android.server.wm.VivoWmsImpl$$ExternalSyntheticLambda0
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoWmsImpl.lambda$getPreferredDisplayId$7(attrs, (ActivityRecord) obj);
            }
        });
        if (hasSamePackgaeActivity) {
            VSlog.d(TAG, "getPreferredDisplayId=" + this.mWms.mFocusDisplayId + " hasSamePackgaeActivity");
            return this.mWms.mFocusDisplayId;
        }
        return displayId;
    }

    static /* synthetic */ boolean lambda$getPreferredDisplayId$7(WindowManager.LayoutParams attrs, ActivityRecord r) {
        if (attrs.packageName.equals(r.packageName)) {
            return true;
        }
        return false;
    }

    public void showIndicator() {
        if (this.mIndicatorController != null) {
            this.mIndicatorController.onIndicatorStateChanged(true);
            UiThread.getHandler().removeCallbacks(this.mHideIndicatorRunnable);
            UiThread.getHandler().postDelayed(this.mHideIndicatorRunnable, 3000L);
        }
    }

    public boolean isMotionEventFromStylus() {
        DisplayContent displayContent = this.mWms.mRoot.getTopFocusedDisplayContent();
        if (displayContent == null) {
            return false;
        }
        return displayContent.isMotionEventFromStylus();
    }

    public long getLastMotionEventTime() {
        DisplayContent displayContent = this.mWms.mRoot.getTopFocusedDisplayContent();
        if (displayContent == null) {
            return 0L;
        }
        return displayContent.getLastMotionEventTime();
    }

    public void requestAppKeyboardShortcutsForPADLocked(IResultReceiver receiver, int deviceId) {
        ActivityRecord focusedApp = this.mWms.getDefaultDisplayContentLocked().mFocusedApp;
        VLog.d(TAG, "requestAppKeyboardShortcutsForPADLocked focusedAPP:" + focusedApp + " callingPid:" + Binder.getCallingPid());
        if (focusedApp != null) {
            if ("com.android.permissioncontroller".equals(focusedApp.packageName)) {
                focusedApp = focusedApp.getTask().getActivityBelow(focusedApp);
                VLog.d(TAG, "focus is permission dialog, find the next Activity:" + focusedApp);
            }
            WindowState window = focusedApp != null ? focusedApp.findMainWindow() : null;
            VLog.d(TAG, "requestAppKeyboardShortcutsForPADLocked window:" + window);
            if (window != null && window.mClient != null) {
                try {
                    window.mClient.requestAppKeyboardShortcuts(receiver, deviceId);
                } catch (RemoteException e) {
                    VLog.e(TAG, "requestAppKeyboardShortcuts fail", e);
                }
            }
        }
    }
}
