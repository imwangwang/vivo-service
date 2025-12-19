package com.android.server.wm;

import android.R;
import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.app.ActivityTaskManager;
import android.app.AppGlobals;
import android.app.EventLogTags;
import android.app.PendingIntent;
import android.app.admin.DevicePolicyManager;
import android.app.admin.IVivoPolicyManagerCallback;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.Region;
import android.hardware.graphics.common.V1_0.Dataspace;
import android.os.Binder;
import android.os.Bundle;
import android.os.Debug;
import android.os.Handler;
import android.os.IBinder;
import android.os.InputConstants;
import android.os.Process;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArraySet;
import android.util.FtDeviceInfo;
import android.util.MergedConfiguration;
import android.util.Pair;
import android.util.SparseArray;
import android.util.VivoMwUtils;
import android.view.Display;
import android.view.DisplayInfo;
import android.view.IVivoProposedRotationChangeListener;
import android.view.IVivoSplitStashStateListener;
import android.view.IVivoWindowFocusListener;
import android.view.InputApplicationHandle;
import android.view.InputChannel;
import android.view.InputWindowHandle;
import android.view.InsetsSource;
import android.view.InsetsState;
import android.view.MotionEvent;
import android.view.SurfaceControl;
import android.view.SurfaceSession;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.WindowManagerPolicyConstants;
import android.window.InputTransferToken;
import android.window.TaskSnapshot;
import android.window.WindowContainerToken;
import android.window.WindowContainerTransaction;
import com.android.internal.os.BackgroundThread;
import com.android.server.LocalServices;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.inputmethod.InputMethodManagerInternal;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.EmbeddedWindowController;
import com.android.server.wm.Task;
import com.vivo.services.proxcali.GameSdkInfoListener;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.rms.sdk.RmsSceneType;
import com.vivo.services.vpivot.utils.PivotConstant;
import com.vivo.smartmultiwindow.IVivoSplitWMShell;
import com.vivo.smartmultiwindow.VivoSplitRequest;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Predicate;
import vivo.util.CastLog;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoSplitScreenManagerService implements IVivoSplitScreenManager {
    private static final boolean DEBUG_LOG = true;
    private static final List<String> FORBIDDEN_FIXED_ROTATION_APP = Arrays.asList(PivotConstant.PKG_DOUYIN);
    private static final String TAG = "VivoSplitScreenManagerService";
    public static final int TYPE_MULTIWINDOW_SWITCH_DRAGGING = 1;
    public static final int TYPE_MULTIWINDOW_SWITCH_GUIDE = 3;
    public static final int TYPE_MULTIWINDOW_SWITCH_RELATED = 2;
    public static final int VIVO_RESTRICTION_LIST_APP_DISABLED_APP = 1501;
    final boolean DEBUG_MULTIWIN;
    private final ArraySet<String> M_LAUNCHER_PKG;
    private final ArraySet<String> M_NOT_SKIP_NEWTRANSITION_PKG;
    private Runnable TransientMultiWindowEntered;
    private Runnable TransientMultiWindowExited;
    ActivityTaskManagerService mAtmService;
    private Handler mBackgroundHandler;
    private Runnable mClearDeferChangeRotation;
    VivoSplitCompatMode mCompat;
    private Context mContext;
    private boolean mDeferChangeRotationWhenRotateSplit;
    InputWindowHandle mDragWindowHandle;
    final Runnable mForceUpdateVivoPauseRotationFlagRunnableAvoidErr;
    int mGlobalChangesForOrientRelaunch;
    int mGlobalChangesForRelaunch;
    boolean mHasPointerEventListenerResiter;
    private VivoSplitHoverController mHoverController;
    WindowState mImeAnimEndWindowState;
    final Runnable mImeAnimStateRunnable;
    boolean mImeAnimWithOffsetChange;
    private boolean mInActivityStartingForSplit;
    InputChannel mInputChannel;
    SurfaceControl mInputSurface;
    private boolean mIsNeedSkipNewTransitionForGlobalSearch;
    int mLastState;
    SparseArray<LayerRoot> mLayerRoots;
    private Task mMainStageTask;
    final int mMaxForceUpdateVivoPauseRotationFlagDurationAvoidErr;
    private Task mMiniLauncherTask;
    WindowManagerPolicyConstants.PointerEventListener mPointerEventListener;
    private int mRelatedSwitchLayer;
    final Runnable mResetSplittingStateRunnable;
    private boolean mRestrictingSplitScreen;
    private Task mRootStageTask;
    private Task mSideStageTask;
    private List<String> mSkipExitSplitFinishedActivities;
    private Task mSplitFakeTask;
    SplitScreenStatusBarController mStatusBarController;
    private VivoHoverStateManager mVivoHoverStateManager;
    private VivoMultiWindowConfig mVivoMultiWindowConfig;
    private IVivoPolicyManagerCallback mVivoPolicyManagerCallback;
    private IVivoSplitWMShell mWMShell;
    WindowManagerService mWmService;
    IBinder.DeathRecipient mWmShellDeathRecipient;
    int maxAngle;
    long t1;
    long t2;
    long t3;
    long t4;
    private String wpsCmp;
    private int SPLIT_PAIR_LAUNCH_POSITION_TOP_LEFT = 3;
    private int SPLIT_PAIR_LAUNCH_POSITION_BOTTOM_RIGHT = 4;
    private int SPLIT_PAIR_LAUNCH_POSITION_TOP = 5;
    private int SPLIT_PAIR_LAUNCH_POSITION_BOTTOM = 6;
    private int SPLIT_PAIR_LAUNCH_POSITION_LEFT = 7;
    private int SPLIT_PAIR_LAUNCH_POSITION_RIGHT = 8;
    private volatile boolean isValidSplitMultiWindow = false;
    private boolean isMultiWindowAfterEnteredJust = false;
    private boolean isVivoMultiWindowAfterExitedJust = false;
    private boolean moveHomeToFrontWhenDismissSplit = false;
    private boolean isFinishPassWordActivityAfterDismissed = false;
    private ActivityRecord mStartActivity = null;
    private ActivityRecord mNeedFinishActivityAfterReparetToDisplayArea = null;
    private final RemoteCallbackList<IVivoWindowFocusListener> mVivoWindowFocusListeners = new RemoteCallbackList<>();
    private final RemoteCallbackList<IVivoProposedRotationChangeListener> mVivoProposedRotationChangeListeners = new RemoteCallbackList<>();
    private final RemoteCallbackList<IVivoSplitStashStateListener> mVivoSplitStashStateListeners = new RemoteCallbackList<>();
    private final Object mLock = new Object();
    boolean mVivoDockedDividerResizing = false;
    boolean mVivoPauseRotationFlag = false;
    boolean mForceNonResizeableForSplit = false;
    private boolean mIsMinimizedSplitScreen = false;
    private boolean mSplittingScreenByVivo = false;
    private boolean mSplittingState = false;
    final int mIdent = 100;
    final String MultiWindow_TAG = "SplitMultiwindow";

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        unRegisetDockInputChanel();
        releaseMultiWindowSwitchLayer();
        VSlog.e(TAG, "WmShellDeath binder die");
    }

    public VivoSplitScreenManagerService(ActivityTaskManagerService atmService) {
        this.DEBUG_MULTIWIN = SystemProperties.getBoolean("persist.vivo.multiwindow_debug_displaypolicy", false) || VivoMultiWindowConfig.isDebugAllPrivateInfo();
        this.mWmShellDeathRecipient = new IBinder.DeathRecipient() { // from class: com.android.server.wm.VivoSplitScreenManagerService$$ExternalSyntheticLambda5
            @Override // android.os.IBinder.DeathRecipient
            public final void binderDied() {
                this.f$0.lambda$new$0();
            }
        };
        this.mLayerRoots = new SparseArray<>();
        this.wpsCmp = null;
        this.mLastState = -1;
        this.TransientMultiWindowEntered = new Runnable() { // from class: com.android.server.wm.VivoSplitScreenManagerService.1
            @Override // java.lang.Runnable
            public void run() {
                WindowManagerGlobalLock globalLock = VivoSplitScreenManagerService.this.mAtmService.getGlobalLock();
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (globalLock) {
                    try {
                        VivoSplitScreenManagerService.this.isMultiWindowAfterEnteredJust = false;
                        Transition recentsTransition = VivoMwUtils.IS_SUPPORT_MINIMIZED_SPLITSCREEN ? null : VivoSplitScreenManagerService.this.mAtmService.getTransitionController().getRecentsTransition();
                        if (recentsTransition == null) {
                            VivoSplitScreenManagerService.this.mAtmService.mMainTaskIdFromUpSlide = -1;
                        }
                        VivoSplitScreenManagerService.this.mAtmService.getTransitionController().mEnterSplitTransition = null;
                        VivoSplitScreenManagerService.this.mAtmService.getTransitionController().mExitSplitTransition = null;
                        VSlog.d(VivoSplitScreenManagerService.TAG, "TransientMultiWindowEntered mEnterSplitTransition/mExitSplitTransition = null mMainTaskIdFromUpSlide:" + VivoSplitScreenManagerService.this.mAtmService.mMainTaskIdFromUpSlide);
                    } catch (Throwable th) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            }
        };
        this.TransientMultiWindowExited = new Runnable() { // from class: com.android.server.wm.VivoSplitScreenManagerService.2
            @Override // java.lang.Runnable
            public void run() {
                VivoSplitScreenManagerService.this.isVivoMultiWindowAfterExitedJust = false;
                VivoSplitScreenManagerService.this.setMoveHomeToFrontWhenDismissSplit(false);
                VivoSplitScreenManagerService.this.isFinishPassWordActivityAfterDismissed = false;
                if (VivoSplitScreenManagerService.this.mIsMinimizedSplitScreen) {
                    VivoSplitScreenManagerService.this.mIsMinimizedSplitScreen = false;
                    VivoSplitScreenManagerService.this.onSplitStashStateChanged(VivoSplitScreenManagerService.this.mIsMinimizedSplitScreen);
                }
                VivoSplitScreenManagerService.this.mWmService.mTaskSnapshotController.clearSkipSnapshotTasksForExitingSplit();
                if (VivoSplitScreenManagerService.this.mAtmService.getTransitionController() != null) {
                    VivoSplitScreenManagerService.this.mAtmService.getTransitionController().mEnterSplitTransition = null;
                    VivoSplitScreenManagerService.this.mAtmService.getTransitionController().mExitSplitTransition = null;
                    VSlog.d(VivoSplitScreenManagerService.TAG, "TransientMultiWindowExited mEnterSplitTransition/mExitSplitTransition = null");
                }
            }
        };
        this.mDeferChangeRotationWhenRotateSplit = false;
        this.mClearDeferChangeRotation = new Runnable() { // from class: com.android.server.wm.VivoSplitScreenManagerService.3
            @Override // java.lang.Runnable
            public void run() {
                VivoSplitScreenManagerService.this.mDeferChangeRotationWhenRotateSplit = false;
                VSlog.d(VivoSplitScreenManagerService.TAG, "ClearDeferChangeRotation mDeferChangeRotationWhenRotateSplit: " + VivoSplitScreenManagerService.this.mDeferChangeRotationWhenRotateSplit);
            }
        };
        this.mHasPointerEventListenerResiter = false;
        this.mPointerEventListener = new WindowManagerPolicyConstants.PointerEventListener() { // from class: com.android.server.wm.VivoSplitScreenManagerService$$ExternalSyntheticLambda6
            public final void onPointerEvent(MotionEvent motionEvent) {
                this.f$0.lambda$new$4(motionEvent);
            }
        };
        this.mInputSurface = null;
        this.mInputChannel = null;
        this.mDragWindowHandle = null;
        this.mMaxForceUpdateVivoPauseRotationFlagDurationAvoidErr = SystemProperties.getInt("persist.vivo.force_update_rotation_flag.timeout", 5000);
        this.mForceUpdateVivoPauseRotationFlagRunnableAvoidErr = new Runnable() { // from class: com.android.server.wm.VivoSplitScreenManagerService.4
            @Override // java.lang.Runnable
            public void run() {
                WindowManagerGlobalLock windowManagerGlobalLock = VivoSplitScreenManagerService.this.mWmService.mGlobalLock;
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (windowManagerGlobalLock) {
                    try {
                        if (VivoSplitScreenManagerService.this.mVivoPauseRotationFlag) {
                            VSlog.e(VivoSplitScreenManagerService.TAG, "mForceUpdateVivoPauseRotationFlagRunnableAvoidErr:resumeRotationLocked,  mDeferredRotationPauseCount=" + VivoSplitScreenManagerService.this.mWmService.getDefaultDisplayContentLocked().getDisplayRotation().getDeferredRotationPauseCount());
                            VivoSplitScreenManagerService.this.mVivoPauseRotationFlag = false;
                            VivoSplitScreenManagerService.this.mWmService.getDefaultDisplayContentLocked().getDisplayRotation().resume();
                        }
                    } catch (Throwable th) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            }
        };
        this.mResetSplittingStateRunnable = new Runnable() { // from class: com.android.server.wm.VivoSplitScreenManagerService.5
            @Override // java.lang.Runnable
            public void run() {
                VivoSplitScreenManagerService.this.mSplittingState = false;
            }
        };
        this.mSkipExitSplitFinishedActivities = Arrays.asList("com.netease.mc.vivo/com.netease.ntunisdk.external.protocol.ProtocolLauncher", "com.tencent.tmgp.supercell.clashofclans/com.supercell.titan.tencent.GameAppTencent", "com.tencent.tmgp.cf/.AFMainActivity", "com.netease.dwrg5.vivo/com.netease.ntunisdk.external.protocol.ProtocolLauncher", "cn.wps.moffice_eng/cn.wps.moffice.documentmanager.PreStartActivity", "com.vivo.familycare.local/.view.AppTimeControlActivityMultiWindow", "com.vivo.ai.copilot/.transfer.DeepLinkActivity", "com.vivo.screenagent/.caption.activity.CaptionSplitActivity", "com.bbk.appstore/.flutter.core.StoreFlutterActivity", "com.vivo.ai.copilot/.newchat.activity.card.CopilotMsgListActivity", "com.garena.game.kgtw/.SGameActivity", "com.vivo.xspace/.ui.settings.SecuritySettingsActivity", "android/com.android.internal.app.ShutdownActivity");
        this.M_NOT_SKIP_NEWTRANSITION_PKG = new ArraySet<>(Arrays.asList("com.vivo.familycare.local/.view.AppTimeControlActivityMultiWindow", FingerprintIconWindow.STR_APP_ENCRYPTION_MULTI));
        this.M_LAUNCHER_PKG = new ArraySet<>(Arrays.asList("com.bbk.launcher2", "com.android.launcher3", "com.vivo.privacylauncher"));
        this.mVivoPolicyManagerCallback = new IVivoPolicyManagerCallback.Stub() { // from class: com.android.server.wm.VivoSplitScreenManagerService.6
            public void onVivoPolicyChanged(int poId) {
                if (poId == 1501) {
                    VivoSplitScreenManagerService.this.updateRestrictingSplitScreen(false);
                }
            }
        };
        this.mImeAnimWithOffsetChange = false;
        this.mImeAnimEndWindowState = null;
        this.mImeAnimStateRunnable = new Runnable() { // from class: com.android.server.wm.VivoSplitScreenManagerService.7
            @Override // java.lang.Runnable
            public void run() {
                VivoSplitScreenManagerService.this.mImeAnimWithOffsetChange = false;
                if (VivoSplitScreenManagerService.this.mImeAnimEndWindowState != null) {
                    VivoSplitScreenManagerService.this.mImeAnimEndWindowState.handleWindowMovedIfNeeded();
                    VivoSplitScreenManagerService.this.mImeAnimEndWindowState = null;
                }
            }
        };
        this.mAtmService = atmService;
        this.mContext = this.mAtmService.mContext;
        this.mBackgroundHandler = new Handler(BackgroundThread.get().getLooper());
        if (VivoMwUtils.HOVERMODE_FEATURE_ENABLED) {
            this.mHoverController = new VivoSplitHoverController(atmService, this);
            this.mVivoHoverStateManager = VivoHoverStateManager.getInstance();
        }
        this.mVivoMultiWindowConfig = VivoMultiWindowConfig.getInstance();
        if (VivoMwUtils.IS_VIVO_SPLIT_COMPAT_MODE_ENABLE) {
            this.mCompat = new VivoSplitCompatMode(this, this.mVivoMultiWindowConfig);
        }
        this.mStatusBarController = new SplitScreenStatusBarController();
    }

    public void setWindowManager(WindowManagerService windowManager) {
        this.mWmService = windowManager;
    }

    public void onSystemReady() {
        if (isSupportSplitHover()) {
            this.mHoverController.onSystemReady();
            this.mVivoHoverStateManager.onSystemReady(this.mWmService, this.mHoverController);
        }
        if (this.mCompat != null) {
            this.mCompat.onSystemReady();
        }
        updateRestrictingSplitScreen(true);
    }

    public class SplitScreenStatusBarController {
        private static final String SPLIT_CONTROL_STATUSBAR_WINDOW_TITLE = "SplitScreenStatusBarControl";
        private View mSplitScreenStatusBarControl = null;

        public SplitScreenStatusBarController() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void addSplitScreenBarControlWindow() {
            VivoSplitScreenManagerService.this.mWmService.mH.post(new Runnable() { // from class: com.android.server.wm.VivoSplitScreenManagerService$SplitScreenStatusBarController$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$addSplitScreenBarControlWindow$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$addSplitScreenBarControlWindow$0() {
            if (this.mSplitScreenStatusBarControl == null) {
                View view = new View(VivoSplitScreenManagerService.this.mContext);
                this.mSplitScreenStatusBarControl = view;
                view.setSystemUiVisibility(4100);
                WindowManager.LayoutParams params = new WindowManager.LayoutParams();
                params.flags = 1304;
                params.privateFlags |= 16;
                params.format = -3;
                params.setTrustedOverlay();
                params.width = 1;
                params.height = 1;
                params.type = 2038;
                params.inputFeatures = 1 | params.inputFeatures;
                params.setTitle(SPLIT_CONTROL_STATUSBAR_WINDOW_TITLE);
                WindowManager mWindowManager = (WindowManager) VivoSplitScreenManagerService.this.mContext.getSystemService(WindowManager.class);
                mWindowManager.addView(this.mSplitScreenStatusBarControl, params);
                VSlog.i(VivoSplitScreenManagerService.TAG, "addSplitScreenStatusBarControlWindow");
            }
        }

        public void removeSplitScreenBarControlWindow() {
            VivoSplitScreenManagerService.this.mWmService.mH.post(new Runnable() { // from class: com.android.server.wm.VivoSplitScreenManagerService$SplitScreenStatusBarController$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$removeSplitScreenBarControlWindow$1();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$removeSplitScreenBarControlWindow$1() {
            if (this.mSplitScreenStatusBarControl != null) {
                WindowManager mWindowManager = (WindowManager) VivoSplitScreenManagerService.this.mContext.getSystemService(WindowManager.class);
                mWindowManager.removeView(this.mSplitScreenStatusBarControl);
                this.mSplitScreenStatusBarControl = null;
                VSlog.i(VivoSplitScreenManagerService.TAG, "removeSplitScreenStatusBarControlWindow");
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        /* renamed from: isSplitScreenControlWindow, reason: merged with bridge method [inline-methods] and merged with bridge method [inline-methods] */
        public boolean lambda$getStatusControlTargetInSplit$3(WindowState w) {
            int myPid = Process.myPid();
            return myPid == w.mSession.mPid && SPLIT_CONTROL_STATUSBAR_WINDOW_TITLE.contentEquals(w.mAttrs.getTitle());
        }

        private boolean useSplitScreenStatusControl() {
            return this.mSplitScreenStatusBarControl != null && VivoSplitScreenManagerService.this.getRootStageTask() != null && VivoSplitScreenManagerService.this.getRootStageTask().isVisible() && (isLandscape() || VivoSplitScreenManagerService.this.isFoldableExtended() || VivoSplitScreenManagerService.this.isInMinimizedSplitScreen());
        }

        private boolean isLandscape() {
            DisplayContent displayContent = VivoSplitScreenManagerService.this.mWmService.getDefaultDisplayContentLocked();
            int rotation = displayContent.getRotation();
            return rotation == 1 || rotation == 3;
        }

        public WindowState getStatusControlTargetInSplit(WindowState focusedWin) {
            Task rootMainStage;
            if (VivoSplitScreenManagerService.this.mWmService.mAtmService.mMainTaskIdFromUpSlide != -1) {
                try {
                    WindowState immersiveControl = VivoSplitScreenManagerService.this.mAtmService.mWindowManager.getDefaultDisplayContentLocked().getWindow(new Predicate() { // from class: com.android.server.wm.VivoSplitScreenManagerService$SplitScreenStatusBarController$$ExternalSyntheticLambda0
                        @Override // java.util.function.Predicate
                        public final boolean test(Object obj) {
                            return this.f$0.lambda$getStatusControlTargetInSplit$2((WindowState) obj);
                        }
                    });
                    if (immersiveControl != null) {
                        return immersiveControl;
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            if (!useSplitScreenStatusControl()) {
                return null;
            }
            try {
                WindowState immersiveControl2 = VivoSplitScreenManagerService.this.mAtmService.mWindowManager.getDefaultDisplayContentLocked().getWindow(new Predicate() { // from class: com.android.server.wm.VivoSplitScreenManagerService$SplitScreenStatusBarController$$ExternalSyntheticLambda1
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return this.f$0.lambda$getStatusControlTargetInSplit$3((WindowState) obj);
                    }
                });
                if (immersiveControl2 != null) {
                    return immersiveControl2;
                }
            } catch (Exception e2) {
                e2.printStackTrace();
            }
            if (!VivoSplitScreenManagerService.this.mAtmService.isSplitScreenModeActivated() || focusedWin == null || focusedWin.getRootTask() == null || !focusedWin.getRootTask().inSplitScreenWindowingMode() || (rootMainStage = VivoSplitScreenManagerService.this.getMainStageTask()) == null) {
                return null;
            }
            return rootMainStage.getTopVisibleAppMainWindow();
        }
    }

    public void createMultiWindowSwitchLayer(Bundle outResult) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                LayerRoot layerRoot = this.mLayerRoots.get(1);
                if (layerRoot != null) {
                    VSlog.d(TAG, "createMultiWindowSwitchLayer layerRoot1=" + layerRoot);
                    this.mLayerRoots.remove(1);
                    layerRoot.remove();
                }
                LayerRoot layerRoot2 = new LayerRoot(this.mAtmService.mRootWindowContainer.getDefaultDisplay(), 1);
                SurfaceControl outSurface1 = new SurfaceControl(layerRoot2.getSurfaceControl(), "LayerRoot.createMultiWindowSwitchLayer");
                this.mLayerRoots.put(1, layerRoot2);
                LayerRoot layerRoot3 = this.mLayerRoots.get(2);
                if (layerRoot3 != null) {
                    VSlog.d(TAG, "createMultiWindowSwitchLayer layerRoot2=" + layerRoot3);
                    this.mLayerRoots.remove(2);
                    layerRoot3.remove();
                }
                LayerRoot layerRoot4 = new LayerRoot(this.mAtmService.mRootWindowContainer.getDefaultTaskDisplayArea(), 2);
                this.mLayerRoots.put(2, layerRoot4);
                SurfaceControl outSurface2 = new SurfaceControl(layerRoot4.getSurfaceControl(), "LayerRoot.createMultiWindowSwitchLayer");
                LayerRoot layerRoot5 = this.mLayerRoots.get(3);
                if (layerRoot5 != null) {
                    VSlog.d(TAG, "createMultiWindowSwitchLayer layerRoot3=" + layerRoot5);
                    this.mLayerRoots.remove(3);
                    layerRoot5.remove();
                }
                LayerRoot layerRoot6 = new LayerRoot(this.mAtmService.mRootWindowContainer.getDefaultDisplay(), 3);
                this.mLayerRoots.put(3, layerRoot6);
                SurfaceControl outSurface3 = new SurfaceControl(layerRoot6.getSurfaceControl(), "LayerRoot.createMultiWindowSwitchLayer");
                outResult.putParcelableArray("result_data", new SurfaceControl[]{outSurface1, outSurface2, outSurface3});
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void releaseMultiWindowSwitchLayer() {
        VSlog.d(TAG, "releaseMultiWindowSwitchLayer size=" + this.mLayerRoots.size());
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (this.mLayerRoots.size() > 0) {
                    for (int index = 0; index < this.mLayerRoots.size(); index++) {
                        LayerRoot layerRoot = this.mLayerRoots.valueAt(index);
                        if (layerRoot != null) {
                            layerRoot.remove();
                        }
                    }
                    this.mLayerRoots.remove(1);
                    this.mLayerRoots.remove(2);
                    this.mLayerRoots.remove(3);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public class LayerRoot {
        WindowContainer mParentContainer;
        SurfaceControl mSurfaceControl;
        int mType;
        SurfaceControl.Transaction t = new SurfaceControl.Transaction();

        LayerRoot(WindowContainer container, int type) {
            this.mType = 0;
            this.mSurfaceControl = null;
            this.mParentContainer = container;
            this.mType = type;
            this.mSurfaceControl = VivoSplitScreenManagerService.this.mWmService.makeSurfaceBuilder((SurfaceSession) null).setContainerLayer().setParent(container.getSurfaceControl()).setName("Layer Root Leash " + type).setCallsite("LayerRoot").build();
            if (this.mType == 2) {
                VSlog.d(VivoSplitScreenManagerService.TAG, "LayerRoot getFreeFormSwitchLayer=" + VivoSplitScreenManagerService.this.mRelatedSwitchLayer);
                this.t.setLayer(this.mSurfaceControl, VivoSplitScreenManagerService.this.mRelatedSwitchLayer);
            }
            this.t.show(this.mSurfaceControl);
            this.t.apply();
        }

        void remove() {
            VSlog.d(VivoSplitScreenManagerService.TAG, "LayerRoot remove type=" + this.mType);
            if (this.mSurfaceControl != null) {
                this.t.hide(this.mSurfaceControl);
                this.t.remove(this.mSurfaceControl);
                this.t.apply();
                this.mSurfaceControl = null;
            }
        }

        SurfaceControl getSurfaceControl() {
            return this.mSurfaceControl;
        }
    }

    public void adjustRelatedRootLayer(SurfaceControl.Transaction t, int layer) {
        SurfaceControl surfaceControl;
        this.mRelatedSwitchLayer = layer;
        LayerRoot layerRoot = this.mLayerRoots.get(2);
        if (layerRoot != null && (surfaceControl = layerRoot.getSurfaceControl()) != null && surfaceControl.isValid()) {
            VSlog.d(TAG, "adjustRelatedRootLayer layer=" + this.mRelatedSwitchLayer);
            t.setLayer(surfaceControl, this.mRelatedSwitchLayer);
        }
    }

    public void addSplitScreenBarControlWindow() {
        this.mStatusBarController.addSplitScreenBarControlWindow();
    }

    public Handler getBackgroundHandler() {
        return this.mBackgroundHandler;
    }

    public boolean startSplitPairShortcutIfNeed(String packageName, String featureId, Intent[] intents, Bundle options, int userId, int callerPid, int callerUid) throws Throwable {
        if (!"com.vivo.smartmultiwindow".equals(packageName) || intents == null || intents.length != 1) {
            return false;
        }
        Intent intent = intents[0];
        if (intent == null) {
            return false;
        }
        ComponentName cls = intent.getComponent();
        VSlog.d(TAG, "startSplitPairShortcutIfNeed cls=" + cls);
        if (cls == null || !"com.vivo.smartmultiwindow.appgroup.LaunchAppGroup".equals(cls.getClassName())) {
            boolean z = false;
            VSlog.d(TAG, "startSplitPairShortcutIfNeed not splitscreen shortcut");
            return z;
        }
        String packageName1 = intent.getStringExtra("group_shortcut_primary");
        int userId1 = intent.getIntExtra("group_shortcut_user_id_primary", 0);
        String packageName2 = intent.getStringExtra("group_shortcut_secondary");
        int userId2 = intent.getIntExtra("group_shortcut_user_id_secondary", 0);
        VSlog.d(TAG, "startSplitPairShortcutIfNeed packageName1=" + packageName1 + VivoWmsFoldUiUtil.COLON_SEPARATOR + userId1 + ", packageName2=" + packageName2 + VivoWmsFoldUiUtil.COLON_SEPARATOR + userId2);
        if (!TextUtils.isEmpty(packageName1) && !TextUtils.isEmpty(packageName2)) {
            Pair<Intent, Boolean> ir1 = getLaunchIntentForPackage(packageName1, userId1);
            Pair<Intent, Boolean> ir2 = getLaunchIntentForPackage(packageName2, userId2);
            if (ir1 == null || ir2 == null) {
                VSlog.d(TAG, "intent is null, intent1 = " + ir1 + ", intent2 = " + ir2);
                return false;
            }
            boolean intent1_Resizeable = ((Boolean) ir1.second).booleanValue();
            boolean intent2_Resizeable = ((Boolean) ir2.second).booleanValue();
            if (!intent1_Resizeable || !intent2_Resizeable) {
                boolean intent2_Resizeable2 = intent2_Resizeable;
                boolean intent1_Resizeable2 = intent1_Resizeable;
                VSlog.w(TAG, "startSplitPairShortcutIfNeed: intent1_Resizeable=" + intent1_Resizeable2 + ", intent2_Resizeable = " + intent2_Resizeable2);
                return false;
            }
            PackageManager packageManager = this.mContext.getPackageManager();
            if (packageManager.getVHiddenApplicaiton(packageName1, userId1) != 1) {
                packageManager.setVHiddenApplicaiton(packageName1, 4, userId1);
                VSlog.d(TAG, "startActivityInTask " + packageName + " is hidden app , user is=" + userId);
            }
            if (packageManager.getVHiddenApplicaiton(packageName2, userId2) != 1) {
                packageManager.setVHiddenApplicaiton(packageName2, 4, userId2);
                VSlog.d(TAG, "startActivityInTask " + packageName + " is hidden app , user is=" + userId);
            }
            Intent intent1 = (Intent) ir1.first;
            Intent intent2 = (Intent) ir2.first;
            exitFreeFormModeIfNeed(intent1, userId1, intent2, userId2);
            Intent[] intents2 = {intent1, intent2};
            int[] userIds = {userId1, userId2};
            int splitOrientation = intent.getIntExtra("group_shortcut_orientation", -1);
            return startActivitiesToSplitInWMShell(intents2, userIds, splitOrientation, 5);
        }
        return false;
    }

    private boolean startActivitiesToSplitInWMShell(Intent[] intents, int[] userIds, int splitOrientation, int enterSplitWay) {
        if (intents == null || intents.length < 2) {
            VSlog.w(TAG, "startActivitiesAsSplitPair intents is empty.");
            return false;
        }
        Intent intent1 = intents[0];
        int userId1 = userIds[0];
        Intent intent2 = intents[1];
        int userId2 = userIds[1];
        VivoSplitRequest request = VivoSplitRequest.createBuilder().setRequestCode(1).setRequestWay(enterSplitWay).setIntent1(intent1).setIntent2(intent2).setUserId1(userId1).setUserId2(userId2).setSplitOrientation(splitOrientation).build();
        runInWMShell(0, request.toBundle());
        return true;
    }

    public void enterSplitScreenFromAppMenu(Task left, Task right, ComponentName componentName, int splitOrientation) {
        this.mAtmService.mEnterSplitScreenFromAppMenu = true;
        VivoSplitRequest.Builder build = VivoSplitRequest.createBuilder().setRequestCode(1).setRequestWay(50).setSplitOrientation(2);
        if (left != null) {
            build.setTaskInfo1(left.getTaskInfo());
        } else if (componentName != null) {
            Intent intent = new Intent();
            intent.setComponent(componentName);
            int userId = right.mUserId;
            build.setPendingIntent1(PendingIntent.getActivityAsUser(this.mContext, 0, intent, 33554432, null, UserHandle.of(userId)));
        }
        build.setTaskInfo2(right.getTaskInfo());
        VivoSplitRequest request = build.build();
        runInWMShell(0, request.toBundle());
    }

    private Pair<Intent, Boolean> getLaunchIntentForPackage(String packageName, int userId) {
        PackageManager packageManager = this.mAtmService.mContext.getPackageManager();
        if (packageManager == null) {
            return null;
        }
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.addCategory("android.intent.category.LAUNCHER");
        intent.setPackage(packageName);
        List<ResolveInfo> resolveInfos = packageManager.queryIntentActivities(intent, 256);
        VSlog.d(TAG, "initIntentForPackage: resolveInfos = " + resolveInfos);
        boolean isResizeable = false;
        Intent resultIntent = null;
        if (resolveInfos != null && resolveInfos.size() > 0) {
            Iterator<ResolveInfo> it = resolveInfos.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                ResolveInfo resolveInfo = it.next();
                if (resolveInfo != null && resolveInfo.activityInfo != null) {
                    resultIntent = new Intent("android.intent.action.MAIN");
                    resultIntent.addCategory("android.intent.category.LAUNCHER");
                    resultIntent.setClassName(packageName, resolveInfo.activityInfo.name);
                    isResizeable = isResizeableApp(resolveInfo);
                    VSlog.d(TAG, "initIntentForPackage: packageName is resizeable = " + isResizeable);
                    break;
                }
            }
        }
        if (resultIntent == null) {
            return null;
        }
        resultIntent.addFlags(268435456);
        if (VivoMwUtils.IS_OVERSEAS && "com.vivo.calculator".equals(packageName)) {
            resultIntent.addFlags(131072);
        }
        return new Pair<>(resultIntent, Boolean.valueOf(isResizeable));
    }

    private boolean isResizeableApp(ResolveInfo info) {
        if (info == null || info.activityInfo == null || info.activityInfo.packageName == null) {
            VSlog.w(TAG, "isResizeableApp: get one of apps info failed");
            return false;
        }
        ActivityInfo actInfo = info.activityInfo;
        ApplicationInfo appInfo = info.activityInfo.applicationInfo;
        String packageName = info.activityInfo.packageName;
        if (isAllowSplitApp(packageName)) {
            return true;
        }
        if (isNotAllowSplitApp(packageName)) {
            return false;
        }
        if ((appInfo.privateFlags & 1024) == 0 && (appInfo.privateFlags & 4096) == 0) {
            return false;
        }
        return actInfo.resizeMode == 2 || actInfo.resizeMode == 1;
    }

    public void dismissSplitTasks(WindowContainerToken token, String reason) {
        VivoSplitRequest splitRequest = VivoSplitRequest.createBuilder().setCallerPackage("system_server").setCallerReason(reason).setRequestCode(2).setRequestWay(getExitSplitWayByReason(reason)).setExitTaskToken(token).build();
        runInWMShell(0, splitRequest.toBundle());
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:14:0x002a  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int getExitSplitWayByReason(java.lang.String r3) {
        /*
            r2 = this;
            int r0 = r3.hashCode()
            r1 = 0
            switch(r0) {
                case -2059743274: goto L1f;
                case -969181728: goto L14;
                case 1366275236: goto L9;
                default: goto L8;
            }
        L8:
            goto L2a
        L9:
            java.lang.String r0 = "vivoBackForSplit"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L8
            r0 = 1
            goto L2b
        L14:
            java.lang.String r0 = "vivoStackFinishForSplit"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L8
            r0 = 2
            goto L2b
        L1f:
            java.lang.String r0 = "skipnewtransition"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L8
            r0 = r1
            goto L2b
        L2a:
            r0 = -1
        L2b:
            switch(r0) {
                case 0: goto L31;
                case 1: goto L2f;
                case 2: goto L2f;
                default: goto L2e;
            }
        L2e:
            return r1
        L2f:
            r0 = 4
            return r0
        L31:
            r0 = 12
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoSplitScreenManagerService.getExitSplitWayByReason(java.lang.String):int");
    }

    public void onActivityStateUpdated(IBinder token, String type) {
        ActivityRecord ar;
        if (token != null && (ar = ActivityRecord.forTokenLocked(token)) != null && "resume".equals(type) && isSupportSplitHover()) {
            this.mHoverController.onActivityResumed(ar);
        }
    }

    public String getWpsSplitGuideComponent() {
        return this.wpsCmp;
    }

    public void enterSplitScreenByWps(Bundle data) {
        PackageManager packageManager = this.mContext.getPackageManager();
        String[] packageNames = packageManager.getPackagesForUid(Binder.getCallingUid());
        if (packageNames == null) {
            VSlog.w(TAG, "enterSplitScreenByWps: can't find Calling package!");
            return;
        }
        boolean isWps = false;
        int length = packageNames.length;
        int i = 0;
        while (true) {
            if (i >= length) {
                break;
            }
            String packageName = packageNames[i];
            if (!"cn.wps.moffice_eng".equals(packageName)) {
                i++;
            } else {
                isWps = true;
                break;
            }
        }
        if (!isWps) {
            VSlog.w(TAG, "enterSplitScreenByWps: not calling from wps, bad calling!");
            return;
        }
        if (data == null) {
            VSlog.w(TAG, "enterSplitScreenByWps: para data error!");
            return;
        }
        Intent wpsIntent = (Intent) data.getParcelable("wpsIntent");
        if (wpsIntent == null) {
            VSlog.w(TAG, "enterSplitScreenByWps: para wpsIntent error!");
            return;
        }
        List<ResolveInfo> resolveInfos = packageManager.queryIntentActivitiesAsUser(wpsIntent, 256, UserHandle.getUserId(Binder.getCallingUid()));
        boolean isWpsRf = false;
        if (resolveInfos != null && resolveInfos.size() > 0) {
            Iterator<ResolveInfo> it = resolveInfos.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                ResolveInfo resolveInfo = it.next();
                if (resolveInfo != null && resolveInfo.activityInfo != null && "cn.wps.moffice_eng".equals(resolveInfo.activityInfo.packageName)) {
                    isWpsRf = true;
                    break;
                }
            }
        }
        if (!isWpsRf) {
            VSlog.w(TAG, "enterSplitScreenByWps: resolveInfo is not belong to wps, bad calling!");
            return;
        }
        this.wpsCmp = wpsIntent.getComponent().toString();
        VSlog.w(TAG, "enterSplitScreenByWps, wpsIntent component:" + wpsIntent.getComponent() + " call userid:" + UserHandle.getUserId(Binder.getCallingUid()));
        int position = 1;
        if (!wpsIntent.getBooleanExtra("startToRightorBottom", true)) {
            position = 0;
        }
        wpsIntent.addFlags(268435456);
        VivoSplitRequest request = VivoSplitRequest.createBuilder().setCallerReason("WPS_DRAG_SPLITSCREEN").setRequestCode(1).setRequestWay(12).setIntent2(wpsIntent).setUserId2(UserHandle.getUserId(Binder.getCallingUid())).setSplitPosition(position).build();
        runInWMShell(110, request.toBundle());
    }

    void runInWMShell(int type, Bundle data) {
        try {
            if (this.mWMShell != null) {
                this.mWMShell.execute(type, data);
            }
        } catch (RemoteException e) {
            VSlog.w(TAG, "can not dispatch state changed type=" + type, e);
        }
    }

    private void exitFreeFormModeIfNeed(Intent primaryIntent, int primaryUserId, Intent secondaryIntent, int secondaryUserId) throws Throwable {
        if (primaryIntent != null && secondaryIntent != null) {
            long origId = Binder.clearCallingIdentity();
            try {
                List<Bundle> freeformTasks = this.mAtmService.mWindowManager.getVivoFreeformTasks();
                if (freeformTasks == null || freeformTasks.size() <= 0) {
                    Binder.restoreCallingIdentity(origId);
                    return;
                }
                String primaryPkg = getPkgNameFromIntent(primaryIntent);
                String secondaryPkg = getPkgNameFromIntent(secondaryIntent);
                for (Bundle b : freeformTasks) {
                    ActivityTaskManager.RootTaskInfo ti = (ActivityTaskManager.RootTaskInfo) b.getParcelable("vivo_freeform_task_info");
                    if (ti != null && ti.topActivity != null) {
                        String pgkName = ti.topActivity.getPackageName();
                        if (!TextUtils.isEmpty(pgkName)) {
                            VSlog.w(TAG, "freeformTasks: pgkName = " + pgkName + ", ti.userId = " + ti.userId + ", ti.taskId = " + ti.taskId);
                            if (!pgkName.equals(primaryPkg) || ti.userId != primaryUserId) {
                                try {
                                    if (pgkName.equals(secondaryPkg) && ti.userId == secondaryUserId) {
                                    }
                                } catch (Throwable th) {
                                    th = th;
                                    Binder.restoreCallingIdentity(origId);
                                    throw th;
                                }
                            }
                            try {
                                exitFreeFormMode(ti);
                            } catch (Throwable th2) {
                                th = th2;
                                Binder.restoreCallingIdentity(origId);
                                throw th;
                            }
                        }
                    }
                }
                Binder.restoreCallingIdentity(origId);
            } catch (Throwable th3) {
                th = th3;
            }
        }
    }

    public void exitFreeFormMode(ActivityTaskManager.RootTaskInfo ti) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Task freeformTask = this.mAtmService.mRootWindowContainer.anyTaskForId(ti.taskId);
                if (freeformTask != null && freeformTask.inVivoFreeformWindowingMode()) {
                    ActivityRecord freeformAr = freeformTask.getTopMostActivity();
                    if (freeformAr == null) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                    VSlog.w(TAG, "exitFreeFormMode: ti.userId = " + ti.userId + ", ti.taskId = " + ti.taskId);
                    if (freeformTask.isRootTask()) {
                        freeformTask.setBounds((Rect) null);
                        freeformTask.mNeedsZBoost = false;
                        freeformTask.setAlwaysOnTop(false);
                        freeformTask.setIsFreeformAndMinimized(false);
                        freeformTask.moveToBack("exitFreeformToBack", (Task) null);
                    }
                    WindowContainerTransaction transaction = new WindowContainerTransaction();
                    transaction.setWindowingMode(ti.token, 0);
                    this.mAtmService.mWindowOrganizerController.applyTransaction(transaction);
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return;
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    private String getPkgNameFromIntent(Intent intent) {
        List<ResolveInfo> resolveInfos;
        String pkgName = intent.getComponent() != null ? intent.getComponent().getPackageName() : null;
        if (pkgName != null) {
            return pkgName;
        }
        PackageManager pm = this.mAtmService.mContext.getPackageManager();
        if (pm != null && (resolveInfos = pm.queryIntentActivities(intent, 0)) != null && resolveInfos.size() > 0) {
            for (ResolveInfo resolveInfo : resolveInfos) {
                if (resolveInfo != null && resolveInfo.activityInfo != null) {
                    return resolveInfo.activityInfo.packageName;
                }
            }
        }
        return null;
    }

    public boolean setVivoSplitWMShell(IBinder token) throws RemoteException {
        if (token == null) {
            return false;
        }
        this.mWMShell = IVivoSplitWMShell.Stub.asInterface(token);
        try {
            this.mWMShell.asBinder().linkToDeath(this.mWmShellDeathRecipient, 0);
            return true;
        } catch (RemoteException e) {
            e.printStackTrace();
            return true;
        }
    }

    private void notifyMinimizedSplitScreenChanged(int status) {
        if (!VivoMwUtils.IS_SUPPORT_MINIMIZED_SPLITSCREEN) {
            return;
        }
        boolean isMinimizedSplitScreen = status != 0;
        VSlog.d(TAG, "notifyMinimizedSplitScreenChanged status=" + status + " isMinimizedSplitScreen=" + isMinimizedSplitScreen);
        if (this.mIsMinimizedSplitScreen == isMinimizedSplitScreen) {
            return;
        }
        this.mIsMinimizedSplitScreen = isMinimizedSplitScreen;
        onSplitStashStateChanged(isMinimizedSplitScreen);
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                TaskDisplayArea defaultTaskDisplayArea = this.mWmService.getDefaultDisplayContentLocked() != null ? this.mWmService.getDefaultDisplayContentLocked().getDefaultTaskDisplayArea() : null;
                if (isMinimizedSplitScreen && defaultTaskDisplayArea != null) {
                    VSlog.d(TAG, "notifyMinimizedSplitScreenChanged minimize freeform task as start minimizing split screen.");
                    defaultTaskDisplayArea.miniFreeformAllCurrentFreeformTask(40);
                }
                if (isInMinimizedSplitScreen() && defaultTaskDisplayArea != null) {
                    Task homeTask = defaultTaskDisplayArea.getRootHomeTask();
                    ActivityRecord topHomeActivity = homeTask != null ? homeTask.getTopMostActivity() : null;
                    if (topHomeActivity != null) {
                        this.mWmService.mAtmService.setFocusedTask(homeTask.mTaskId, topHomeActivity);
                        this.mWmService.updateFocusedWindowLocked(0, true);
                    }
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public boolean isInMinimizedSplitScreen() {
        return VivoMwUtils.IS_SUPPORT_MINIMIZED_SPLITSCREEN && this.mIsMinimizedSplitScreen && isMinimizedSplitScreenReady();
    }

    public boolean isInMinimizedSplitScreenFromShell() {
        if (!VivoMwUtils.IS_SUPPORT_MINIMIZED_SPLITSCREEN) {
            return false;
        }
        return this.mIsMinimizedSplitScreen;
    }

    public boolean isMinimizedSplitScreenReady() {
        return (!VivoMwUtils.IS_SUPPORT_MINIMIZED_SPLITSCREEN || this.mMainStageTask == null || this.mSideStageTask == null || !this.mMainStageTask.hasChild() || this.mSideStageTask.hasChild()) ? false : true;
    }

    private void notifySplitAnimationFinished() {
        int size = this.mVivoSplitStashStateListeners.beginBroadcast();
        for (int i = 0; i < size; i++) {
            IVivoSplitStashStateListener listener = this.mVivoSplitStashStateListeners.getBroadcastItem(i);
            VSlog.d(TAG, "onSplitAnimFinished listener = " + listener);
            try {
                listener.onSplitAnimFinished();
            } catch (RemoteException e) {
                VSlog.e(TAG, "Error delivering stash state changed event.", e);
            }
        }
        this.mVivoSplitStashStateListeners.finishBroadcast();
    }

    private boolean isSupportSplitHover() {
        return this.mHoverController != null;
    }

    public boolean isInSplitHoverMode() {
        return isSupportSplitHover() && this.mHoverController.isInSplitHoverMode();
    }

    public void updateSplitHoverConfig(Bundle data) {
        if (isSupportSplitHover()) {
            this.mHoverController.updateSplitHoverConfig(data);
        }
    }

    public void checkIfEnterHoverAfterAnimationFinished() {
        if (isSupportSplitHover()) {
            this.mHoverController.checkIfEnterHoverAfterAnimationFinished();
        }
    }

    public boolean canAppStartInSplitHover(String packageName, int userId) {
        return isSupportSplitHover() && this.mHoverController.canAppStartInSplitHover(packageName, userId);
    }

    public boolean canAppDirectEnterSplitHover(String packageName, int taskId, int userId) {
        return isSupportSplitHover() && this.mHoverController.canAppDirectEnterSplitHover(packageName, taskId, userId);
    }

    public Task getLaunchRootTaskInSplitHover() {
        if (this.mStartActivity == null) {
            return null;
        }
        if (this.mAtmService.getTransitionController().getRecentsTransition() != null) {
            VSlog.i(TAG, "getLaunchRootTaskInSplitHover, return null for RecentTransition is Running");
            return null;
        }
        if (canAppStartInSplitHover(this.mStartActivity.packageName, this.mStartActivity.mUserId)) {
            return this.mMainStageTask;
        }
        return null;
    }

    public boolean isActivityVivoHoverEnabled(String packageName, String shortComponentName) {
        return isSupportSplitHover() && this.mHoverController.isActivityVivoHoverEnabled(packageName, shortComponentName);
    }

    public void trackForRequestDeviceFoldingFeature(String packageName, String shortComponentName) {
        if (isSupportSplitHover()) {
            this.mHoverController.trackForRequestDeviceFoldingFeature(packageName, shortComponentName);
        }
    }

    public boolean isExitSplitHoverJust() {
        return isSupportSplitHover() && this.mHoverController.mInExitHoverJust;
    }

    public boolean isNeedDeferUpdateRotationForHover() {
        return isSupportSplitHover() && this.mHoverController.isNeedDeferUpdateRotationForHover();
    }

    public void notifyHoverAnimFinished(boolean isEnter) {
        if (isSupportSplitHover()) {
            this.mHoverController.notifyHoverAnimFinished(isEnter);
        }
    }

    public int getSuggestRotationForHover() {
        if (!isSupportSplitHover()) {
            return 0;
        }
        return this.mHoverController.getRotationSuggestInHover();
    }

    public void updateProposedSensorRotation(int rotation) {
        if (VivoMwUtils.IS_FOLD_SCREEN_DEVICE && this.mVivoHoverStateManager != null) {
            this.mVivoHoverStateManager.updateProposedRotationForHover(rotation);
        }
    }

    public void enterVivoSplitHoverIfNeed() {
        if (isSupportSplitHover()) {
            this.mHoverController.enterSplitHoverIfNeed(false);
        }
    }

    public boolean isNeedHoverRotation() {
        if (isSupportSplitHover()) {
            return this.mHoverController.isNeedHoverRotation();
        }
        return false;
    }

    public void onDisplayChangedForHoverMode() {
        if (isSupportSplitHover() && this.mVivoHoverStateManager != null) {
            this.mVivoHoverStateManager.onDisplayChangedLw();
        }
    }

    public void updateLastSystemRotationForHoverModeLw(DisplayContent dc, int rotation) {
        if (isSupportSplitHover() && this.mVivoHoverStateManager != null) {
            this.mVivoHoverStateManager.updateLastSystemRotationForHoverModeLw(dc, rotation);
        }
    }

    public void setHoverPanelResumeState(boolean visible) {
        if (isSupportSplitHover()) {
            this.mHoverController.setHoverPanelResumeState(visible);
        }
    }

    public void finishForRequestedOrientationInHoverIfNeed(int orientation, ActivityRecord activity) {
        if (isInSplitHoverMode()) {
            this.mHoverController.finishForRequestedOrientationInHoverIfNeed(orientation, activity);
        }
    }

    public boolean showUpdateLaunchModeForHover(Task candidateTask) {
        if (isSupportSplitHover()) {
            return this.mHoverController.showUpdateLaunchModeForHover(candidateTask);
        }
        return false;
    }

    public void exitVivoSplitHover(boolean activeExit) {
        if (isSupportSplitHover()) {
            this.mHoverController.exitSplitHoverIfNeed(activeExit);
        }
    }

    public void changedAppWindowScreenBrightnessForSplitHoverIfNeed(WindowState win) {
        if (isSupportSplitHover()) {
            this.mHoverController.changedAppWindowScreenBrightnessForSplitHoverIfNeed(win);
        }
    }

    public void onFoldAngleSensorChanged(int angle, int state1) {
        boolean isTransitioning = false;
        boolean goOrNot = false;
        VSlog.i(TAG, "onFoldAngleSensorChanged state1=" + state1 + ", lastState=" + this.mLastState);
        if (state1 == 6) {
            this.t4 = 0L;
            this.t3 = 0L;
            this.t2 = 0L;
            this.t1 = 0L;
            this.t1 = System.currentTimeMillis() - 60;
        } else if (state1 == 7) {
            this.t2 = System.currentTimeMillis() - 100;
            this.maxAngle = angle;
        } else if (state1 == 8) {
            this.t3 = System.currentTimeMillis() - 60;
        } else if (state1 == 1) {
            this.t4 = System.currentTimeMillis();
        }
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            if (state1 == 1) {
                try {
                    if (this.mLastState != -1 && this.mLastState != state1) {
                        DisplayContent displayContent = this.mWmService.getDefaultDisplayContentLocked();
                        boolean isRotating = displayContent != null && (displayContent.isRotationChanging() || displayContent.getAsyncRotationController() != null || displayContent.inTransition());
                        if (this.mAtmService.getTransitionController() != null) {
                            isTransitioning = (this.mAtmService.getTransitionController().mEnterSplitTransition == null && this.mAtmService.getTransitionController().mExitSplitTransition == null) ? false : true;
                        }
                        VSlog.i(TAG, "onFoldAngleSensorChanged isRotating=" + isRotating + ", isTransitioning=" + isTransitioning);
                        if (!isRotating && !isTransitioning) {
                            goOrNot = true;
                        }
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            if (goOrNot) {
                VivoSplitRequest.Builder builder = VivoSplitRequest.createBuilder().setCallerPackage("system_server").setCallerReason("fold_quick");
                if (this.mAtmService.isSplitScreenModeActivated()) {
                    VSlog.d(TAG, "onFoldAngleSensorChanged  exit");
                    builder.setRequestCode(2).setRequestWay(14).setExitPosition(isInMinimizedSplitScreen() ? 3 : 4);
                } else {
                    VSlog.d(TAG, "onFoldAngleSensorChanged  enter");
                    builder.setRequestCode(1).setRequestWay(14).putStringExtra("bend_duration", String.valueOf(this.t4 - this.t1)).putStringExtra("bend_angle", String.valueOf(this.maxAngle));
                }
                VivoSplitRequest request = builder.build();
                runInWMShell(0, request.toBundle());
            }
            this.mLastState = state1;
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private void enableTracksTransientMultiWindowEnter() {
        Handler handler = this.mWmService != null ? this.mWmService.getHandler() : null;
        if (handler != null) {
            handler.removeCallbacks(this.TransientMultiWindowEntered);
            handler.postDelayed(this.TransientMultiWindowEntered, SystemProperties.getInt("persist.vivo.split_entered_transient_timeout", 600));
            this.isMultiWindowAfterEnteredJust = true;
        }
    }

    private void disableTracksTransientMultiWindowEnter() {
        Handler handler = this.mWmService != null ? this.mWmService.getHandler() : null;
        if (handler != null) {
            handler.removeCallbacks(this.TransientMultiWindowEntered);
            this.isMultiWindowAfterEnteredJust = false;
            this.mAtmService.mMainTaskIdFromUpSlide = -1;
        }
    }

    public boolean isMultiWindowEnterJustWithDisplay() {
        return this.isMultiWindowAfterEnteredJust;
    }

    public void enableVivoTracksTransientMultiWindowExited() {
        if (this.mWmService != null && this.mWmService.mH != null) {
            this.mWmService.mH.removeCallbacks(this.TransientMultiWindowExited);
            this.mWmService.mH.postDelayed(this.TransientMultiWindowExited, SystemProperties.getInt("persist.vivo.split_exited_transient_timeout", ProcessList.SERVICE_B_ADJ));
            this.isVivoMultiWindowAfterExitedJust = true;
        }
    }

    public void disableVivoTracksTransientMultiWindowExited() {
        if (this.mWmService != null && this.mWmService.mH != null) {
            this.mWmService.mH.removeCallbacks(this.TransientMultiWindowExited);
            this.mWmService.mTaskSnapshotController.clearSkipSnapshotTasksForExitingSplit();
            this.isVivoMultiWindowAfterExitedJust = false;
            setMoveHomeToFrontWhenDismissSplit(false);
            this.isFinishPassWordActivityAfterDismissed = false;
        }
    }

    public boolean isVivoMultiWindowExitedJustWithDisplay() {
        return this.isVivoMultiWindowAfterExitedJust;
    }

    private void onSplitScreenModeActivated(TaskDisplayArea ta) {
        EventLogTags.writeWmOnTopResumedGainedCalled(100, "SplitMultiwindow", "onSplitScreenModeActivated");
        debugSplitModeState("onSplitScreenModeActivated");
        enableTracksTransientMultiWindowEnter();
        if (this.mWmService.isRotationFrozen()) {
            freezeCurrentRotationEnterSplit(ta.mDisplayContent.getRotation());
        }
        disableVivoTracksTransientMultiWindowExited();
        this.mWmService.removeRatioView();
    }

    private void onSplitScreenModeDismissed() {
        EventLogTags.writeWmOnTopResumedLostCalled(100, "SplitMultiwindow", "onSplitScreenModeDismissed");
        debugSplitModeState("onSplitScreenModeDismissed");
        disableTracksTransientMultiWindowEnter();
        this.mAtmService.mEnterSplitScreenFromAppMenu = false;
        if (this.mWmService.isRotationFrozen()) {
            freezeRotation0LeaveSplit();
        }
        enableVivoTracksTransientMultiWindowExited();
        resetSplitInterfaceCaller();
        if (this.mNeedFinishActivityAfterReparetToDisplayArea != null) {
            this.mAtmService.mH.post(new Runnable() { // from class: com.android.server.wm.VivoSplitScreenManagerService$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onSplitScreenModeDismissed$1();
                }
            });
        }
        if (this.mCompat != null) {
            this.mCompat.removeAllSplitCompatBackground();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onSplitScreenModeDismissed$1() {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mNeedFinishActivityAfterReparetToDisplayArea.finishIfPossible("onSplitScreenModeDismissed", false);
                this.mNeedFinishActivityAfterReparetToDisplayArea = null;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private void debugSplitModeState(String action) {
        if (VivoMultiWindowConfig.DEBUG) {
            VSlog.i(TAG, "vivo_multiwindow_fmk multistack state " + action + " " + Debug.getCallers(10));
        }
    }

    private void freezeCurrentRotationEnterSplit(int rotation) {
        if (VivoMultiWindowConfig.IS_VIVO_ROTATE_SUGGESTION && isMultiWindowSupport() && !VivoMwUtils.IS_TABLET && rotation != 0) {
            this.mWmService.freezeRotationWithReason(rotation, "dockedstack");
            VSlog.d(TAG, "addStackReferenceIfNeeded freezeRotation Rotation is " + rotation);
        }
    }

    public void freezeRotation0LeaveSplit() {
        if (VivoMultiWindowConfig.IS_VIVO_ROTATE_SUGGESTION && isMultiWindowSupport() && !VivoMwUtils.IS_TABLET) {
            int userRotation = Settings.System.getIntForUser(this.mWmService.mContext.getContentResolver(), "user_rotation", 0, -2);
            if (userRotation != 0) {
                this.mWmService.freezeRotation(0, "split");
                VSlog.d(TAG, "removeStackReferenceIfNeeded freezeRotation ROTATION_0");
            }
        }
    }

    public boolean isInMultiWindowDefaultDisplay() {
        return this.isValidSplitMultiWindow;
    }

    public void onParentChangedOfChild(final Task child, ConfigurationContainer newParent, ConfigurationContainer oldParent, boolean displayChanged) {
        Task mainTask;
        if (displayChanged) {
            return;
        }
        if (this.mMainStageTask == null || this.mSideStageTask == null) {
            VSlog.d(TAG, "onParentChangedOfChild with null, mMainStageTask:" + this.mMainStageTask + " mSideStageTask:" + this.mSideStageTask);
            return;
        }
        if (oldParent != null && (oldParent instanceof Task) && oldParent.getWindowingMode() == 6 && newParent != null && (newParent instanceof TaskDisplayArea)) {
            ActivityRecord r = child != null ? child.topRunningActivity() : null;
            CastLog.d(TAG, "onParentChanged r: " + r);
            if (r != null && r.isState(ActivityRecord.State.RESUMED)) {
                VivoCastManagerInternal.get().updateVivoActivityState(r, 0);
            }
        }
        parentSplitMessage(child, newParent, oldParent);
        if (isSupportSplitHover()) {
            this.mHoverController.dealParentChangedForHover(child, oldParent);
        }
        TaskDisplayArea taskDisplayArea = child != null ? child.getDisplayArea() : null;
        if (newParent == null || newParent == oldParent) {
            return;
        }
        if (((newParent instanceof Task) || (oldParent != null && (oldParent instanceof Task))) && child != null && child.isAttached() && taskDisplayArea != null) {
            if ((newParent instanceof Task) && !newParent.isActivityTypeHome() && newParent.getWindowingMode() == 6) {
                Task parent = (Task) newParent;
                if ((parent == this.mMainStageTask || parent == this.mSideStageTask) && parent.getChildCount() == 1 && !this.isValidSplitMultiWindow) {
                    VSlog.i(TAG, taskDisplayArea + " really enter split multiwindow");
                    this.isValidSplitMultiWindow = true;
                    onSplitScreenModeActivated(taskDisplayArea);
                    this.mStatusBarController.addSplitScreenBarControlWindow();
                }
            } else if (this.isValidSplitMultiWindow && oldParent != null && (oldParent instanceof Task) && oldParent.getWindowingMode() == 6) {
                boolean isEmptyOfMainStageTask = (this.mMainStageTask == null || this.mMainStageTask.hasChild()) ? false : true;
                boolean isEmptyOfSideStageTask = (this.mSideStageTask == null || this.mSideStageTask.hasChild()) ? false : true;
                if (isEmptyOfMainStageTask && isEmptyOfSideStageTask && this.isValidSplitMultiWindow) {
                    VSlog.i(TAG, taskDisplayArea + " really drop out split multiwindow");
                    taskDisplayArea.tryEnterMultilandsWhenSplitDismissed(child);
                    this.isValidSplitMultiWindow = false;
                    ActivityRecord ar = taskDisplayArea.mDisplayContent != null ? taskDisplayArea.mDisplayContent.topRunningActivity() : null;
                    if (ar != null) {
                        taskDisplayArea.mDisplayContent.setFocusedApp(ar);
                    }
                    this.mAtmService.mH.post(new Runnable() { // from class: com.android.server.wm.VivoSplitScreenManagerService$$ExternalSyntheticLambda7
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$onParentChangedOfChild$2(child);
                        }
                    });
                    onSplitScreenModeDismissed();
                    if ((VivoMwUtils.IS_FOLD_SCREEN_DEVICE || VivoMwUtils.IS_TABLET) && child.isMwNewTaskSplitStack) {
                        VivoMultiLandsWindowService mlService = VivoMultiLandsWindowService.getInstance(child.getDisplayId());
                        VivoMultiLandsWinSplitManager winSplitManager = mlService != null ? mlService.getWinSplitMng() : null;
                        ActivityRecord childTopActivity = child.getTopActivity(false, true);
                        if (winSplitManager != null && childTopActivity != null && (mainTask = winSplitManager.getMainActivityStack(childTopActivity)) != null && mainTask.getParent() != null) {
                            mainTask.getParent().positionChildAt(mainTask.getParent().getChildCount() - 2, mainTask, false);
                        }
                    }
                    this.mStatusBarController.removeSplitScreenBarControlWindow();
                }
            }
            if (this.mMainStageTask != null && this.mSideStageTask != null) {
                if ((newParent == this.mMainStageTask || newParent == this.mSideStageTask) && oldParent != this.mMainStageTask && oldParent != this.mSideStageTask) {
                    onTaskEnterSplit(child, this.mMainStageTask, this.mSideStageTask);
                } else if ((oldParent == this.mMainStageTask || oldParent == this.mSideStageTask) && newParent != this.mMainStageTask && newParent != this.mSideStageTask) {
                    onTaskExitSplit(child);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onParentChangedOfChild$2(Task child) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Task recentTask = this.mWmService.getDefaultDisplayContentLocked() != null ? this.mWmService.getDefaultDisplayContentLocked().getRootTask(1, 3) : null;
                if (recentTask != null && (!recentTask.isVisible() || child.isVisible())) {
                    recentTask.moveToBack("onSplitScreenModeDismissed", (Task) null);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private void onTaskEnterSplit(Task child, Task main, Task side) {
        Configuration taskOverrideConfig;
        if (child != null && (taskOverrideConfig = child.getRequestedOverrideConfiguration()) != null && taskOverrideConfig.windowConfiguration != null && taskOverrideConfig.windowConfiguration.getWindowingMode() == 1) {
            VSlog.d(TAG, "onTaskEnterSplit reset task windowingmode, task:" + child);
            taskOverrideConfig.windowConfiguration.setWindowingMode(0);
        }
        child.getRequestedOverrideConfiguration().windowConfiguration.setInSplitScreenMode(true);
        if (main != null && side != null && child != null) {
            ActivityRecord targetActivity = child.getTopMostActivity();
            if (targetActivity == main.getTopMostActivity() || targetActivity == side.getTopMostActivity()) {
                QoSInjectorImpl.getInstance().notifySmartWindowStatus(targetActivity != null ? targetActivity : this.mStartActivity, 6, true, child.isVisible());
            }
        }
    }

    private void onTaskExitSplit(Task task) {
        task.getRequestedOverrideConfiguration().windowConfiguration.setInSplitScreenMode(false);
        if (task != null) {
            QoSInjectorImpl.getInstance().notifySmartWindowStatus(task.getTopMostActivity(), 6, false, task.isVisible());
        }
    }

    public void setSplitRootTask(Task mainStageTask, Task sideStageTask) {
        if (this.mMainStageTask != null && this.mMainStageTask != mainStageTask && this.isValidSplitMultiWindow) {
            this.isValidSplitMultiWindow = false;
            VSlog.d(TAG, "setSplitRootTask isValidSplitMultiWindow exception!");
        }
        this.mMainStageTask = mainStageTask;
        this.mSideStageTask = sideStageTask;
        VSlog.d(TAG, "setSplitRootTask mMainStageTask:" + this.mMainStageTask + " mSideStageTask:" + this.mSideStageTask + " TaskDisplayArea:" + (mainStageTask != null ? mainStageTask.getDisplayArea() : "N"));
    }

    public Task getSplitScreenStageTask(WindowContainer container) {
        if (container == null || container.getWindowingMode() != 6) {
            return null;
        }
        if (container == this.mMainStageTask || container.isDescendantOf(this.mMainStageTask)) {
            return this.mMainStageTask;
        }
        if (container != this.mSideStageTask && !container.isDescendantOf(this.mSideStageTask)) {
            return null;
        }
        return this.mSideStageTask;
    }

    public void clearSplitRootTask() {
        VSlog.d(TAG, "clearSplitRootTask ");
        this.mMainStageTask = null;
        this.mSideStageTask = null;
        this.mRootStageTask = null;
        this.isValidSplitMultiWindow = false;
        if (this.mSplitFakeTask != null) {
            this.mSplitFakeTask.removeImmediately();
        }
    }

    public void setMiniLauncherTask(Task task) {
        this.mMiniLauncherTask = task;
        VSlog.d(TAG, "setMiniLauncherTask mMiniLauncherTask:" + task + " TaskDisplayArea:" + (task != null ? task.getDisplayArea() : "N"));
    }

    public Task getMiniLauncherTask() {
        return this.mMiniLauncherTask;
    }

    public Task getMainStageTask() {
        return this.mMainStageTask;
    }

    public Task getSideStageTask() {
        return this.mSideStageTask;
    }

    public Task getRootStageTask() {
        if (this.mRootStageTask == null && this.mMainStageTask != null) {
            this.mRootStageTask = this.mMainStageTask.getParent() != null ? this.mMainStageTask.getParent().asTask() : null;
        }
        return this.mRootStageTask;
    }

    public boolean getSkipGlobalSearch() {
        return this.mIsNeedSkipNewTransitionForGlobalSearch;
    }

    public void setSkipGlobalSearch() {
        this.mIsNeedSkipNewTransitionForGlobalSearch = false;
    }

    public boolean isSplitRootStageTask(Task task) {
        return task != null && getRootStageTask() == task;
    }

    public boolean isSplitMainStageTask(Task task) {
        return task != null && getMainStageTask() == task;
    }

    public boolean isSplitSideStageTask(Task task) {
        return task != null && getSideStageTask() == task;
    }

    private void parentSplitMessage(Task child, ConfigurationContainer newParent, ConfigurationContainer oldParent) {
        if ((newParent == null && oldParent == null) || newParent == oldParent) {
            return;
        }
        TaskDisplayArea targetArea = null;
        if (newParent != null && (newParent instanceof Task)) {
            if (oldParent != null && (oldParent instanceof TaskDisplayArea)) {
                targetArea = (TaskDisplayArea) oldParent;
            }
            if (((Task) newParent) == this.mMainStageTask) {
                VSlog.d(TAG, " onParentChange child:" + child + " to mMainStageTask,oldParent is " + (targetArea != null ? targetArea : "null"));
            } else if (((Task) newParent) == this.mSideStageTask) {
                VSlog.d(TAG, " onParentChange child:" + child + " to mSideStageTask,oldParent is " + (targetArea != null ? targetArea : "null"));
            }
        }
        if (oldParent != null && (oldParent instanceof Task)) {
            if (newParent != null && (newParent instanceof TaskDisplayArea)) {
                targetArea = (TaskDisplayArea) newParent;
            }
            if (((Task) oldParent) != this.mMainStageTask) {
                if (((Task) oldParent) == this.mSideStageTask) {
                    VSlog.d(TAG, " onParentChange child:" + child + " out mSideStageTask,newParent is " + (targetArea != null ? targetArea : ""));
                    return;
                }
                return;
            }
            VSlog.d(TAG, " onParentChange child:" + child + " out mMainStageTask,newParent is " + (targetArea != null ? targetArea : "") + "  " + Debug.getCallers(10));
        }
    }

    public Task getSplitScreenTaskFromActivity(IBinder atoken) {
        ActivityRecord ar = ActivityRecord.forTokenLocked(atoken);
        VSlog.d(TAG, "getSplitScreenTaskFromActivity ar=" + ar);
        if (ar == null || ar.getParent() == null) {
            return null;
        }
        if (this.mMainStageTask != null && ar.getParent().isDescendantOf(this.mMainStageTask)) {
            return this.mMainStageTask;
        }
        if (this.mSideStageTask == null || !ar.getParent().isDescendantOf(this.mSideStageTask)) {
            return null;
        }
        return this.mSideStageTask;
    }

    public boolean isSplitScreenStageTask(Task task) {
        if (task == null || !task.inSplitScreenWindowingMode()) {
            return false;
        }
        if (this.mMainStageTask != task && this.mSideStageTask != task) {
            return false;
        }
        return true;
    }

    public boolean isAppSupportVerticalSplitUnFold(String packageName) {
        return this.mVivoMultiWindowConfig.isAppSupportVerticalSplitUnFold(packageName) || this.mCompat.isSplitCompatApp(packageName);
    }

    public void setMoveHomeToFrontWhenDismissSplit(boolean state) {
        this.moveHomeToFrontWhenDismissSplit = state;
    }

    public boolean fillScreenWindowingMode(int windowmode) {
        return windowmode == 1 || windowmode == 90;
    }

    public boolean getMoveHomeToFrontWhenDismissSplit() {
        return this.moveHomeToFrontWhenDismissSplit;
    }

    public boolean shouldSkipAdjacentTask(int activityType, Task adjacentTask) {
        if (activityType == 1 && adjacentTask != null && adjacentTask.inSplitScreenWindowingMode()) {
            if (this.mStartActivity != null && this.mStartActivity.info != null && !ActivityInfo.isResizeableMode(this.mStartActivity.info.resizeMode)) {
                VSlog.d(TAG, "shouldSkipAdjacentTask  unresizemode, mStartActivity:" + this.mStartActivity + ", adjacentTask :" + adjacentTask);
                return true;
            }
            if (this.mStartActivity != null && this.mStartActivity.getTask() != null && !this.mStartActivity.getTask().supportsSplitScreenMultiWindowInDisplayArea(this.mStartActivity.getTaskDisplayArea())) {
                VSlog.d(TAG, "shouldSkipAdjacentTask unSupportsSplitScreenMultiWindow, mStartActivity:" + this.mStartActivity + ", adjacentTask :" + adjacentTask);
                return true;
            }
            return false;
        }
        return false;
    }

    public boolean shouldSkipMultiWindowRootTaskOrNot(ActivityOptions options, int windowingMode, int activityType, Task sourceTask, Task launchRootTask, Task candidateTask) {
        if (options != null && options.isSkipMultiWindowRootTask()) {
            return true;
        }
        if (sourceTask == null || !fillScreenWindowingMode(sourceTask.getWindowingMode()) || getRootStageTask().isVisibleRequested()) {
            if (activityType == 1 && launchRootTask != null && launchRootTask.getWindowingMode() == 6 && windowingMode != 6) {
                if (this.mStartActivity != null && this.mStartActivity.info != null && !ActivityInfo.isResizeableMode(this.mStartActivity.info.resizeMode)) {
                    VSlog.d(TAG, "skip unResizeable activity launch in MultiWindow RootTask, launchRootTask :" + launchRootTask);
                    return true;
                }
                if (this.mStartActivity != null && this.mStartActivity.getTask() != null && !this.mStartActivity.getTask().supportsSplitScreenMultiWindowInDisplayArea(this.mStartActivity.getTaskDisplayArea())) {
                    VSlog.d(TAG, "skip unResizeable activity's task launch in MultiWindow RootTask, launchRootTask :" + launchRootTask);
                    return true;
                }
                if (candidateTask != null && !candidateTask.supportsSplitScreenMultiWindowInDisplayArea(candidateTask.getTaskDisplayArea()) && !isActivityStartForClearTop()) {
                    VSlog.d(TAG, "skip unResizeable task launch in MultiWindow RootTask, candidateTask :" + candidateTask);
                    return true;
                }
                if (sourceTask != null && sourceTask.isActivityTypeHomeOrRecents() && !isInMinimizedSplitScreen() && this.mWmService.mAtmService.mMainTaskIdFromUpSlide == -1) {
                    VSlog.d(TAG, "skip home or recents launch normal activity in MultiWindow RootTask, launchRootTask :" + launchRootTask);
                    return true;
                }
                if (isInMinimizedSplitScreen() && this.mStartActivity != null && this.mStartActivity.mActivityComponent != null && "com.vivo.settings.secret.PasswordActivity".equals(this.mStartActivity.mActivityComponent.getClassName())) {
                    VSlog.d(TAG, "skip PasswordActivity activity in MultiWindow RootTask when isInMinimizedSplitScreen");
                    return true;
                }
                if (this.mAtmService.mKeyguardController != null && this.mAtmService.mKeyguardController.isKeyguardShowing(0) && !getRootStageTask().isVisibleRequested()) {
                    VSlog.d(TAG, "skip MultiWindow RootTask when isKeyguardShowing is true and split not request visible, launchRootTask :" + launchRootTask);
                    return true;
                }
                if (this.mStartActivity != null && isGrantPermissionsActivity(this.mStartActivity.mActivityComponent) && sourceTask != null && sourceTask.getWindowingMode() == 1) {
                    VSlog.d(TAG, "skip MultiWindow RootTask for grantpermissionsactivity when sourceTask is fullscreen, sourceTask :" + sourceTask);
                    return true;
                }
            }
            return false;
        }
        VSlog.d(TAG, "skip fullscreen task when splitscreen rootTask inVisible");
        return true;
    }

    private boolean isActivityStartForClearTop() {
        if (this.mStartActivity == null) {
            return false;
        }
        if (this.mStartActivity.launchMode == 3 || this.mStartActivity.launchMode == 2 || this.mStartActivity.launchMode == 4) {
            return true;
        }
        return false;
    }

    public void setStartActivity(ActivityRecord r) {
        this.mStartActivity = r;
    }

    public WindowState getStatusControlTargetInSplit(WindowState focusedWin) {
        if (isSupportSplitHover() && (this.mHoverController.isInSplitHoverModeInner() || isExitSplitHoverJust())) {
            return this.mHoverController.getStatusControlTargetInSplitHover(focusedWin);
        }
        return this.mStatusBarController.getStatusControlTargetInSplit(focusedWin);
    }

    public WindowState getNavControlTargetInSplit(WindowState focusedWin) {
        if (!isSupportSplitHover()) {
            return null;
        }
        if (this.mHoverController.isInSplitHoverModeInner() || isExitSplitHoverJust()) {
            return this.mHoverController.getNavControlTargetInSplitHover(focusedWin);
        }
        return null;
    }

    public boolean changeForceUpdateValueForSplit(int req, int mLastOrientation, boolean forceUpdate, int displayId) {
        boolean bVivoForceUpdateValid = true;
        boolean update = forceUpdate;
        if (isMultiWindowSupport() && isInMultiWindowDefaultDisplay() && ((getVivoPauseRotationFlag() || this.mDeferChangeRotationWhenRotateSplit) && displayId == 0)) {
            bVivoForceUpdateValid = false;
        }
        if (isMultiWindowSupport() && forceUpdate && !bVivoForceUpdateValid) {
            update = false;
            if (VivoMultiWindowConfig.DEBUG) {
                VSlog.v(TAG, "updateOrientationFromAppTokensLocked:forceUpdate=" + forceUpdate + " displayId=" + displayId + " req=" + req + " dc.getLastOrientation()=" + mLastOrientation + " isInMultiWindowDefaultDisplay()=" + isInMultiWindowDefaultDisplay() + " mVivoPauseRotationFlag=" + getVivoPauseRotationFlag() + " mDeferChangeRotationWhenRotateSplit=" + this.mDeferChangeRotationWhenRotateSplit + " mDeferredRotationPauseCount=" + this.mWmService.getDefaultDisplayContentLocked().getDisplayRotation().getDeferredRotationPauseCount() + " bVivoForceUpdateValid=" + bVivoForceUpdateValid);
            }
        }
        return update;
    }

    public void rotateSplitIfNeed() {
        Bundle data = new Bundle();
        this.mDeferChangeRotationWhenRotateSplit = true;
        VSlog.d(TAG, "rotateSplitIfNeed mDeferChangeRotationWhenRotateSplit: " + this.mDeferChangeRotationWhenRotateSplit);
        this.mBackgroundHandler.postDelayed(this.mClearDeferChangeRotation, 1000L);
        runInWMShell(119, data);
    }

    public void clearDeferChangeRotationForRotateSplit() {
        this.mBackgroundHandler.removeCallbacks(this.mClearDeferChangeRotation);
        this.mDeferChangeRotationWhenRotateSplit = false;
        VSlog.d(TAG, "clearDeferChangeRotationForRotateSplit mDeferChangeRotationWhenRotateSplit: " + this.mDeferChangeRotationWhenRotateSplit);
    }

    public void performTaskFeedbackAnimForMultiWindow(int taskid, float scale, int duration, float corner, boolean needborder) {
        Task animTask;
        if (this.mAtmService.getTransitionController().inTransition() || (animTask = this.mWmService.mRoot.anyTaskForId(taskid)) == null || !animTask.isVisible() || scale <= 0.0f || duration <= 0) {
            return;
        }
        if (animTask.getDisplayArea() != null && isSplitScreenStageTask(animTask) && this.mAtmService.isSplitScreenModeActivated()) {
            animTask = animTask.getTopMostTask();
        }
        if (animTask.getVivoInjectInstance() != null && animTask.getVivoInjectInstance().isFreeformTaskAnimating()) {
            VSlog.d(TAG, "performTaskFeedbackAnimForMultiWindow isFreeformTaskAnimating");
            return;
        }
        Bundle data = new Bundle();
        ActivityManager.RunningTaskInfo taskInfo = animTask.getTaskInfo();
        data.putParcelable("taskinfo", taskInfo);
        data.putFloat("scale", scale);
        data.putInt("duration", duration);
        data.putBoolean("border", needborder);
        runInWMShell(115, data);
    }

    public boolean startDockDragging(IBinder windowToken, final Bundle bundle, final IBinder binder) {
        if (this.mInputChannel != null) {
            VSlog.e(TAG, "startDockDragging repeat Call,Error");
            return false;
        }
        final WindowState win = this.mWmService.windowForClientLocked((Session) null, windowToken, false);
        if (win == null) {
            VSlog.d(TAG, "startDockDragging  win is null");
            return false;
        }
        int soureType = bundle.getInt("drag-type", 0);
        VSlog.d(TAG, "startDockDragging sourceType=" + soureType);
        if (soureType == 10) {
            SurfaceControl surfaceControl = new SurfaceControl(win.getSurfaceControl(), "Copilot_Window");
            bundle.putParcelable("surfaceControl", surfaceControl);
            bundle.putParcelable("windowFrame", win.getFrame());
            runInWMShell(116, bundle);
            registerCopilotPointerEventListener();
            return true;
        }
        int displayId = win.getDisplayId();
        this.mInputChannel = new InputChannel();
        final InputTransferToken inputTransferToken = new InputTransferToken();
        EmbeddedWindowController.EmbeddedWindow embeddedWin = new EmbeddedWindowController.EmbeddedWindow((Session) null, this.mWmService, windowToken, win, Binder.getCallingUid(), Binder.getCallingPid(), 2038, displayId, inputTransferToken, "dock_to_Multiwindow", false);
        embeddedWin.openInputChannel(this.mInputChannel);
        this.mWmService.mEmbeddedWindowController.add(this.mInputChannel.getToken(), embeddedWin);
        InputApplicationHandle dragApplicationHandle = new InputApplicationHandle(new Binder(), TAG, InputConstants.DEFAULT_DISPATCHING_TIMEOUT_MILLIS);
        this.mDragWindowHandle = new InputWindowHandle(dragApplicationHandle, displayId);
        this.mDragWindowHandle.name = TAG;
        this.mDragWindowHandle.token = this.mInputChannel.getToken();
        this.mDragWindowHandle.layoutParamsType = 2016;
        this.mDragWindowHandle.dispatchingTimeoutMillis = InputConstants.DEFAULT_DISPATCHING_TIMEOUT_MILLIS;
        this.mDragWindowHandle.ownerPid = WindowManagerService.MY_PID;
        this.mDragWindowHandle.ownerUid = WindowManagerService.MY_UID;
        this.mDragWindowHandle.scaleFactor = 1.0f;
        this.mDragWindowHandle.inputConfig = 4;
        this.mDragWindowHandle.touchableRegion.setEmpty();
        showInputSurface(displayId, this.mDragWindowHandle).thenApply(new Function() { // from class: com.android.server.wm.VivoSplitScreenManagerService$$ExternalSyntheticLambda0
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return this.f$0.lambda$startDockDragging$3(bundle, inputTransferToken, win, binder, (Void) obj);
            }
        });
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Boolean lambda$startDockDragging$3(Bundle bundle, InputTransferToken inputTransferToken, WindowState win, IBinder binder, Void unused) {
        bundle.putParcelable("transfer_input", this.mInputChannel);
        bundle.putParcelable("transfer_token", inputTransferToken);
        bundle.putParcelable("from_token", new InputTransferToken(win.mInputChannelToken));
        bundle.putBinder("dockbarlistener", binder);
        runInWMShell(114, bundle);
        return true;
    }

    public boolean isDockDraggingEmbeddedWindow(EmbeddedWindowController.EmbeddedWindow ew) {
        EmbeddedWindowController.EmbeddedWindow dockDraggingEmbeddedWindow;
        if (this.mInputChannel == null || ew == null || (dockDraggingEmbeddedWindow = this.mWmService.mEmbeddedWindowController.get(this.mInputChannel.getToken())) == null) {
            return false;
        }
        return dockDraggingEmbeddedWindow.equals(ew);
    }

    private void unRegisetDockInputChanel() {
        if (this.mInputChannel == null) {
            return;
        }
        VSlog.d(TAG, "unRegisetDockInputChanel");
        this.mWmService.mEmbeddedWindowController.remove(this.mInputChannel.getToken());
        SurfaceControl.Transaction t = new SurfaceControl.Transaction();
        t.hide(this.mInputSurface);
        t.remove(this.mInputSurface);
        this.mInputChannel.dispose();
        this.mInputSurface = null;
        this.mInputChannel = null;
        this.mDragWindowHandle = null;
        t.apply();
    }

    private void registerCopilotPointerEventListener() {
        if (!this.mHasPointerEventListenerResiter) {
            DisplayContent displayContent = this.mWmService.getDefaultDisplayContentLocked();
            displayContent.registerPointerEventListener(this.mPointerEventListener);
            this.mHasPointerEventListenerResiter = true;
        }
    }

    private void unRegisterColpilotPointerEventListener() {
        if (this.mHasPointerEventListenerResiter) {
            DisplayContent displayContent = this.mWmService.getDefaultDisplayContentLocked();
            displayContent.unregisterPointerEventListener(this.mPointerEventListener);
            this.mHasPointerEventListenerResiter = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$4(MotionEvent motionEvent) {
        float newX = motionEvent.getRawX();
        float newY = motionEvent.getRawY();
        int action = motionEvent.getAction();
        boolean z = true;
        if (action != 3 && action != 1) {
            z = false;
        }
        boolean endDragging = z;
        if (endDragging) {
            unRegisterColpilotPointerEventListener();
        }
        Bundle bundle = new Bundle();
        bundle.putFloat("event_x", newX);
        bundle.putFloat("event_y", newY);
        bundle.putInt("event_action", action);
        runInWMShell(117, bundle);
        VSlog.d(TAG, "INPUT_ACTION: " + MotionEvent.actionToString(motionEvent.getAction()) + " {" + newX + ", " + newY + "}");
    }

    public CompletableFuture<Void> showInputSurface(int displayId, InputWindowHandle handle) {
        DisplayContent dc = this.mWmService.mRoot.getDisplayContent(displayId);
        if (this.mInputSurface == null) {
            this.mInputSurface = this.mWmService.makeSurfaceBuilder(dc.getSession()).setContainerLayer().setName("Drag and Drop MultiWindow").setCallsite("VivoMultiWindowDragingService.showInputSurface").setParent(this.mWmService.getDefaultDisplayContentLocked().getOverlayLayer()).build();
        }
        if (handle == null) {
            VSlog.w(TAG, "Drag is in progress but there is no drag window handle.");
            return CompletableFuture.completedFuture(null);
        }
        Display display = dc.getDisplay();
        Point p = new Point();
        display.getRealSize(p);
        Rect rect = new Rect(0, 0, p.x, p.y);
        final CompletableFuture<Void> result = new CompletableFuture<>();
        SurfaceControl.Transaction t = new SurfaceControl.Transaction();
        t.show(this.mInputSurface).setInputWindowInfo(this.mInputSurface, handle).setLayer(this.mInputSurface, Integer.MAX_VALUE).setPosition(this.mInputSurface, 0.0f, 0.0f).setCrop(this.mInputSurface, rect).addWindowInfosReportedListener(new Runnable() { // from class: com.android.server.wm.VivoSplitScreenManagerService$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                result.complete(null);
            }
        }).apply();
        return result;
    }

    public void notifyVivoWindowFocusChanged() {
        if (!isMultiWindowSupport() || this.mWmService == null) {
            return;
        }
        WindowState mCurrentFocus = this.mWmService.getCurrentFocusedWindowLocked();
        Task task = mCurrentFocus != null ? mCurrentFocus.getRootTask() : null;
        if (task == null) {
            return;
        }
        int focusTaskId = task.mTaskId;
        synchronized (this.mLock) {
            int size = this.mVivoWindowFocusListeners.beginBroadcast();
            for (int i = 0; i < size; i++) {
                IVivoWindowFocusListener listener = this.mVivoWindowFocusListeners.getBroadcastItem(i);
                try {
                    listener.onWindowFocusChanged(focusTaskId);
                } catch (RemoteException e) {
                    VSlog.e(TAG, "Error delivering divider visibility changed event.", e);
                }
            }
            this.mVivoWindowFocusListeners.finishBroadcast();
        }
    }

    public void registerVivoWindowFocusListener(IVivoWindowFocusListener listener) {
        if (!this.mWmService.checkCallingPermission("android.permission.REGISTER_WINDOW_MANAGER_LISTENERS", "registerWindowFocusListener()")) {
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mVivoWindowFocusListeners.register(listener);
                notifyVivoWindowFocusChanged();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void unregisterVivoWindowFocusListener(IVivoWindowFocusListener listener) {
        if (!this.mWmService.checkCallingPermission("android.permission.REGISTER_WINDOW_MANAGER_LISTENERS", "unregisterVivoWindowFocusListener()")) {
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mVivoWindowFocusListeners.unregister(listener);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public int freezeRotationWhenSplit(int rotation, String reason) {
        if (!VivoMultiWindowConfig.IS_VIVO_ROTATE_SUGGESTION || !VivoMultiWindowConfig.KEY_DEFAULT.equals(reason)) {
            return rotation;
        }
        int rt = this.mWmService.getDefaultDisplayRotation();
        VSlog.d(TAG, "freezeRotation reason:default, Rotation:" + rt);
        return rt;
    }

    public void sendProposedRotationChangeToDockedDivider(int rotation, boolean isValid) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                notifyVivoProposedRotationChange(rotation, isValid);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private void notifyVivoProposedRotationChange(int rotation, boolean isValid) {
        if (isMultiWindowSupport()) {
            int size = this.mVivoProposedRotationChangeListeners.beginBroadcast();
            for (int i = 0; i < size; i++) {
                IVivoProposedRotationChangeListener listener = this.mVivoProposedRotationChangeListeners.getBroadcastItem(i);
                try {
                    listener.onProposedRotationChange(rotation, isValid);
                } catch (RemoteException e) {
                    VSlog.e(TAG, "Error delivering divider visibility changed event.", e);
                }
            }
            this.mVivoProposedRotationChangeListeners.finishBroadcast();
        }
    }

    public void registerVivoProposedRotationChangeListener(IVivoProposedRotationChangeListener listener) {
        if (!this.mWmService.checkCallingPermission("android.permission.REGISTER_WINDOW_MANAGER_LISTENERS", "registerVivoProposedRotationChangeListener()")) {
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mVivoProposedRotationChangeListeners.register(listener);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void unregisterVivoProposedRotationChangeListener(IVivoProposedRotationChangeListener listener) {
        if (!this.mWmService.checkCallingPermission("android.permission.REGISTER_WINDOW_MANAGER_LISTENERS", "unregisterVivoProposedRotationChangeListener()")) {
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mVivoProposedRotationChangeListeners.unregister(listener);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public boolean registerVivoSplitStashStateListener(IVivoSplitStashStateListener listener) {
        boolean zRegister;
        if (!this.mWmService.checkCallingPermission("android.permission.REGISTER_WINDOW_MANAGER_LISTENERS", "registerVivoSplitStashStateListener()")) {
            return false;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                zRegister = this.mVivoSplitStashStateListeners.register(listener);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return zRegister;
    }

    public void unregisterVivoSplitStashStateListener(IVivoSplitStashStateListener listener) {
        if (!this.mWmService.checkCallingPermission("android.permission.REGISTER_WINDOW_MANAGER_LISTENERS", "unregisterVivoSplitStashStateListener()")) {
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mVivoSplitStashStateListeners.unregister(listener);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSplitStashStateChanged(boolean isInSplitStashState) {
        int size = this.mVivoSplitStashStateListeners.beginBroadcast();
        for (int i = 0; i < size; i++) {
            IVivoSplitStashStateListener listener = this.mVivoSplitStashStateListeners.getBroadcastItem(i);
            VSlog.d(TAG, "onSplitStashStateChanged listener = " + listener + " ,isInSplitStashState = " + isInSplitStashState);
            try {
                listener.onSplitStashStateChanged(isInSplitStashState);
            } catch (RemoteException e) {
                VSlog.e(TAG, "Error delivering stash state changed event.", e);
            }
        }
        this.mVivoSplitStashStateListeners.finishBroadcast();
    }

    public void setVivoDockedDividerResizing(boolean resizing) {
        VSlog.e(TAG, "setResizing:" + resizing);
        this.mVivoDockedDividerResizing = resizing;
    }

    public boolean isVivoDockedDividerResizing() {
        return this.mVivoDockedDividerResizing;
    }

    public void setVivoPauseRotationFlag(boolean pause) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (isMultiWindowSupport()) {
                    VSlog.e(TAG, "setVivoPauseRotationFlag:pause=" + pause + " mVivoPauseRotationFlag=" + this.mVivoPauseRotationFlag + " mDeferredRotationPauseCount=" + this.mWmService.getDefaultDisplayContentLocked().getDisplayRotation().getDeferredRotationPauseCount());
                    if (pause) {
                        if (this.mVivoPauseRotationFlag) {
                            VSlog.e(TAG, "setVivoPauseRotationFlag:mVivoPauseRotationFlag already true");
                        } else {
                            this.mVivoPauseRotationFlag = true;
                            VSlog.e(TAG, "setVivoPauseRotationFlag:pauseRotationLocked");
                            this.mWmService.getDefaultDisplayContentLocked().getDisplayRotation().pause();
                            if (this.mAtmService.mH.hasCallbacks(this.mForceUpdateVivoPauseRotationFlagRunnableAvoidErr)) {
                                this.mAtmService.mH.removeCallbacks(this.mForceUpdateVivoPauseRotationFlagRunnableAvoidErr);
                            }
                            this.mAtmService.mH.postDelayed(this.mForceUpdateVivoPauseRotationFlagRunnableAvoidErr, this.mMaxForceUpdateVivoPauseRotationFlagDurationAvoidErr);
                        }
                    } else if (this.mVivoPauseRotationFlag) {
                        this.mVivoPauseRotationFlag = false;
                        VSlog.e(TAG, "setVivoPauseRotationFlag:resumeRotationLocked,  mDeferredRotationPauseCount=" + this.mWmService.getDefaultDisplayContentLocked().getDisplayRotation().getDeferredRotationPauseCount());
                        this.mWmService.getDefaultDisplayContentLocked().getDisplayRotation().resume();
                    }
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public boolean getVivoPauseRotationFlag() {
        return this.mVivoPauseRotationFlag;
    }

    public boolean skipEnterPipIfNeeded(ActivityRecord r) {
        if (isMultiWindowSupport() && r != null && r.getDisplayId() == 0) {
            if (isMultiWindowEnterJustWithDisplay() || isInSplittingState() || isVivoMultiWindowExitedJustWithDisplay() || r.mTransitionController.mStartHomeUntillExitSplitState || r.mTransitionController.mExitSplitTransition != null || r.mTransitionController.mEnterSplitTransition != null) {
                VSlog.i(TAG, " skipEnterPipIfNeeded in split of " + r + " isMultiWindowEnterJustWithDisplay:" + isMultiWindowEnterJustWithDisplay() + " isVivoMultiWindowExitedJustWithDisplay:" + isVivoMultiWindowExitedJustWithDisplay() + " isInSplittingState:" + isInSplittingState() + " mStartHomeUntillExitSplitState:" + r.mTransitionController.mStartHomeUntillExitSplitState + " r.mTransitionController.mEnterSplitTransition:" + r.mTransitionController.mEnterSplitTransition + " r.mTransitionController.mExitSplitTransition:" + r.mTransitionController.mExitSplitTransition);
                return true;
            }
            return false;
        }
        return false;
    }

    private void updateMultiWindowConfig(Map configsMap) {
        Object splitCompatApps;
        WindowManagerGlobalLock globalLock = this.mAtmService.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                VSlog.i(TAG, "updateMultiWindowConfig new configs");
                this.mVivoMultiWindowConfig.setMultiWindowConfig(configsMap);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        if (this.mCompat != null && (splitCompatApps = configsMap.get(VivoSplitCompatMode.TAG_SPLIT_COMPAT_APPS)) != null) {
            this.mCompat.updateCompatConfig((ArrayList) splitCompatApps);
        }
    }

    public boolean isVivoMultiWindowSupport() {
        if (VivoMultiWindowConfig.IS_VIVO_SUPPORT_MULTIWINDOW_DEBUG_PROPERTY) {
            String tmp = SystemProperties.get("persist.vivo.multiwindow_force", "none");
            if ("true".equals(tmp) || "false".equals(tmp)) {
                return "true".equals(tmp);
            }
        }
        return this.mVivoMultiWindowConfig.isMultiWindowSupport();
    }

    public boolean isVivoResizeableActivity(String shortComponentName, int userid) {
        if (shortComponentName == null) {
            return false;
        }
        try {
            Binder.getCallingUid();
            ComponentName comp = ComponentName.unflattenFromString(shortComponentName);
            String packageName = comp.getPackageName();
            boolean forceFullscreenActivity = isForceFullscreenActivity(shortComponentName);
            boolean forceResizeableActivity = isForceResizableActivity(shortComponentName);
            boolean forceUnResizeApp = isForceUnResizeApp(packageName);
            boolean forceResizeableApp = isForceResizeApp(packageName);
            ActivityInfo info = AppGlobals.getPackageManager().getActivityInfo(comp, RmsSceneType.TYPE_RMS_FLING, userid);
            if (VivoMultiWindowConfig.IS_VIVO_AM_RESIZABLE_PROPERTY) {
                if (forceFullscreenActivity) {
                    return false;
                }
                if (forceResizeableActivity) {
                    return true;
                }
                if (forceUnResizeApp) {
                    return false;
                }
                if (forceResizeableApp) {
                    return true;
                }
            }
            if (info != null) {
                return ActivityInfo.isResizeableMode(info.resizeMode);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "getActivityInfo Exception in AMS");
            e.printStackTrace();
        }
        return false;
    }

    private boolean isInMultiWindowConfigListByType(int type, String str) {
        return this.mVivoMultiWindowConfig.isInListByType(type, str);
    }

    public boolean isForceResizeApp(String packageName) {
        if (VivoMultiWindowConfig.IS_VIVO_SUPPORT_MULTIWINDOW_DEBUG_PROPERTY) {
            String forceResizeApp = SystemProperties.get("persist.vivo.forceresize_app", "null");
            if (packageName != null && packageName.contains(forceResizeApp)) {
                return true;
            }
        }
        return isAllowSplitApp(packageName);
    }

    public boolean isForceUnResizeApp(String packageName) {
        if (VivoMultiWindowConfig.IS_VIVO_SUPPORT_MULTIWINDOW_DEBUG_PROPERTY) {
            String forceUnResizeApp = SystemProperties.get("persist.vivo.forceunresize_app", "null");
            if (packageName != null && packageName.contains(forceUnResizeApp)) {
                return true;
            }
        }
        return isNotAllowSplitApp(packageName);
    }

    public boolean isForceFullscreenActivity(String fullActivityName) {
        if (VivoMultiWindowConfig.IS_VIVO_SUPPORT_MULTIWINDOW_DEBUG_PROPERTY) {
            String forceFullscreenActivity = SystemProperties.get("persist.vivo.forcefullscreen_activity", "null");
            if (fullActivityName != null && fullActivityName.contains(forceFullscreenActivity)) {
                return true;
            }
        }
        return this.mVivoMultiWindowConfig.isForceFullscreenActivity(fullActivityName);
    }

    public boolean isForceResizableActivity(String fullActivityName) {
        if (VivoMultiWindowConfig.IS_VIVO_SUPPORT_MULTIWINDOW_DEBUG_PROPERTY) {
            String forceResizableActivity = SystemProperties.get("persist.vivo.forceresizable_activity", "null");
            if (fullActivityName != null && fullActivityName.contains(forceResizableActivity)) {
                return true;
            }
        }
        return this.mVivoMultiWindowConfig.isForceResizableActivity(fullActivityName);
    }

    public boolean isAllowSplitApp(String packageName) {
        if (this.mCompat != null && this.mCompat.isSplitCompatApp(packageName)) {
            return true;
        }
        return this.mVivoMultiWindowConfig.isAllowSplitApp(packageName);
    }

    public boolean isNotAllowSplitApp(String packageName) {
        if (this.mCompat != null && this.mCompat.isSplitCompatApp(packageName)) {
            return false;
        }
        return this.mVivoMultiWindowConfig.isNotAllowSplitApp(packageName);
    }

    public boolean isNeedRelaunchApp(String packageName) {
        return this.mVivoMultiWindowConfig.isNeedRelaunchApp(packageName);
    }

    public boolean isNeedRelaunchActivity(String fullActivityName) {
        return this.mVivoMultiWindowConfig.isNeedRelaunchActivity(fullActivityName);
    }

    public boolean isIgnoreRelaunchApp(String packageName) {
        return this.mVivoMultiWindowConfig.isIgnoreRelaunchApp(packageName);
    }

    public boolean isIgnoreRelaunchActivity(String fullActivityName) {
        return this.mVivoMultiWindowConfig.isIgnoreRelaunchActivity(fullActivityName);
    }

    public boolean isIgnoreRelaunchActivityAlreadySplit(String fullActivityName) {
        return this.mVivoMultiWindowConfig.isIgnoreRelaunchActivityAlreadySplit(fullActivityName);
    }

    public boolean isNeedRelaunchOrientationActivity(String fullActivityName) {
        return this.mVivoMultiWindowConfig.isNeedRelaunchOrientationActivity(fullActivityName);
    }

    public boolean isIgnoreRelaunchOrientationActivity(String fullActivityName) {
        return this.mVivoMultiWindowConfig.isIgnoreRelaunchOrientationActivity(fullActivityName);
    }

    public boolean isInSplittingState() {
        return this.mSplittingState;
    }

    public boolean isSplittingScreenByVivo() {
        return this.mSplittingScreenByVivo;
    }

    public void initSplitInterfaceCaller(int callingUid, int callingPid, int taskId, boolean isSplittingScreenByVivo) {
        this.mSplittingScreenByVivo = false;
        if (isMultiWindowSupport()) {
            if (isSplittingScreenByVivo) {
                this.mSplittingScreenByVivo = true;
            } else {
                this.mSplittingScreenByVivo = false;
            }
            this.mSplittingState = true;
            if (this.mAtmService.mH.hasCallbacks(this.mResetSplittingStateRunnable)) {
                this.mAtmService.mH.removeCallbacks(this.mResetSplittingStateRunnable);
            }
            this.mAtmService.mH.postDelayed(this.mResetSplittingStateRunnable, 300L);
            VSlog.d(TAG, "setTaskWindowingModeSplitScreenPrimary: moving task=" + taskId + " mSplittingScreenByVivo=" + this.mSplittingScreenByVivo + " isSplittingScreenByVivo=" + isSplittingScreenByVivo);
        }
    }

    public void resetSplitInterfaceCaller() {
        this.mSplittingScreenByVivo = false;
        VSlog.d(TAG, "setTaskWindowingModeSplitScreenPrimary: resetSplitInterfaceCaller mSplittingScreenByVivo=" + this.mSplittingScreenByVivo);
    }

    public boolean isMultiWindowSupport() {
        if (VivoMultiWindowConfig.IS_VIVO_SUPPORT_MULTIWINDOW_DEBUG_PROPERTY) {
            String tmp = SystemProperties.get("persist.vivo.multiwindow_force", "none");
            if ("true".equals(tmp) || "false".equals(tmp)) {
                return "true".equals(tmp);
            }
        }
        return this.mVivoMultiWindowConfig.isMultiWindowSupport();
    }

    public boolean isGrantPermissionsActivity(ComponentName activityComponent) {
        if (activityComponent == null || activityComponent.getClassName() == null) {
            return false;
        }
        return activityComponent.getClassName().equals(VivoMultiLandsConstants.PERMISSION_ACTIVITY);
    }

    public boolean isMultiwindowPasswrdActivity(ComponentName activityComponent) {
        if (activityComponent == null || activityComponent.getClassName() == null) {
            return false;
        }
        return activityComponent.getClassName().contains("com.vivo.settings.secret.PasswordActivityMultiWindow");
    }

    public boolean isSpecialStartActivity(ComponentName activityComponent) {
        if (activityComponent == null || activityComponent.getClassName() == null) {
            return false;
        }
        return activityComponent.getClassName().equals("cn.wps.moffice.documentmanager.PreStartActivity") || activityComponent.getClassName().equals("com.google.android.googlequicksearchbox.SearchActivity");
    }

    public boolean isSplitHoverPanelActivity(ComponentName activityComponent) {
        if (activityComponent == null || activityComponent.getClassName() == null) {
            return false;
        }
        return activityComponent.getClassName().equals(IVivoMultiWindowConfig.VIVO_SPLIT_HOVER_PANEL_ACTIVITY);
    }

    public boolean isMatchSnapShotSizeIfNeeded(TaskSnapshot snapshot, ActivityRecord ar) {
        int dw;
        int dh;
        boolean mSizeMismatch = false;
        if (!isMultiWindowSupport()) {
            return true;
        }
        if (snapshot != null && ar.getTask() != null && ar.getDisplayId() == 0 && !isInMultiWindowDefaultDisplay()) {
            DisplayContent displayContent = ar.getDisplayContent();
            if (snapshot.getOrientation() == 1) {
                if (displayContent.getDisplayInfo().logicalWidth > displayContent.getDisplayInfo().logicalHeight) {
                    dw = displayContent.getDisplayInfo().logicalHeight;
                    dh = displayContent.getDisplayInfo().logicalWidth;
                } else {
                    dw = displayContent.getDisplayInfo().logicalWidth;
                    dh = displayContent.getDisplayInfo().logicalHeight;
                }
            } else if (displayContent.getDisplayInfo().logicalWidth > displayContent.getDisplayInfo().logicalHeight) {
                dw = displayContent.getDisplayInfo().logicalWidth;
                dh = displayContent.getDisplayInfo().logicalHeight;
            } else {
                dw = displayContent.getDisplayInfo().logicalHeight;
                dh = displayContent.getDisplayInfo().logicalWidth;
            }
            mSizeMismatch = Math.abs(dw - snapshot.getSnapshot().getWidth()) > dw / 3 || Math.abs(dh - snapshot.getSnapshot().getHeight()) > dh / 3;
            if (mSizeMismatch) {
                VSlog.v(TAG, "isMatchSnapShotSize of dw:" + dw + " dh: " + dh + " snapshot.getSnapshot().getWidth(): " + snapshot.getSnapshot().getWidth() + " snapshot.getSnapshot().getHeight(): " + snapshot.getSnapshot().getHeight());
            }
        }
        return !mSizeMismatch;
    }

    public boolean onSwipeFromTopInSplit(SystemGesturesPointerEventListener systemGestures) throws Resources.NotFoundException {
        if (!this.mAtmService.isSplitScreenModeActivated()) {
            return false;
        }
        int dockside = getDockSide(getMainStageTask());
        boolean isLeftRightSplit = dockside == 1 || dockside == 3;
        if (isFoldableExtended()) {
            isLeftRightSplit = isLeftRightSplit || dockside == 2;
        }
        if (isInMinimizedSplitScreen()) {
            if (dockside == 2) {
                Region region = regionscalculateGestureExclusionInMinimizeSplit();
                if (systemGestures.currentGestureStartedInRegion(region)) {
                    VSlog.d(TAG, "onSwipeFromTopInSplit isInMinimizedSplitScreen.");
                    return true;
                }
            }
            return false;
        }
        if (!isLeftRightSplit) {
            return false;
        }
        Region[] excludeRegions = new Region[2];
        calculateGestureExclusionInSplit(excludeRegions);
        boolean needExclude = false;
        for (Region excludeRegion : excludeRegions) {
            if (excludeRegion != null) {
                if (systemGestures.currentGestureStartedInRegion(excludeRegion)) {
                    needExclude = true;
                    VSlog.d(TAG, "onSwipeFromTopInSplit needExclude=true excludeRegion=" + excludeRegion);
                }
                excludeRegion.recycle();
            }
        }
        return needExclude;
    }

    public Region regionscalculateGestureExclusionInMinimizeSplit() throws Resources.NotFoundException {
        Rect rootRect = new Rect(this.mRootStageTask.getBounds());
        int statusHeight = this.mContext.getResources().getDimensionPixelSize(R.dimen.text_size_body_2_material);
        int width = this.mContext.getResources().getDimensionPixelSize(51118311) * 2;
        Region region = Region.obtain();
        region.set((rootRect.width() / 2) - (width / 2), rootRect.top, (rootRect.width() / 2) + width, statusHeight);
        return region;
    }

    public void calculateGestureExclusionInSplit(Region[] regions) throws Resources.NotFoundException {
        Rect mainStageRect = new Rect(this.mMainStageTask.getBounds());
        Rect sideStageRect = new Rect(this.mSideStageTask.getBounds());
        int statusHeight = this.mContext.getResources().getDimensionPixelSize(R.dimen.text_size_body_2_material);
        int width = this.mContext.getResources().getDimensionPixelSize(51119141);
        Region primaryBarRegion = Region.obtain();
        primaryBarRegion.set(mainStageRect.centerX() - (width / 2), mainStageRect.top, mainStageRect.centerX() + (width / 2), statusHeight);
        regions[0] = primaryBarRegion;
        Region secondaryBarRegion = Region.obtain();
        secondaryBarRegion.set(sideStageRect.centerX() - (width / 2), sideStageRect.top, sideStageRect.centerX() + (width / 2), statusHeight);
        regions[1] = secondaryBarRegion;
    }

    public void changeResizeModeForSplit(String packageName, Intent intent, ActivityInfo info, ComponentName ac) {
        boolean forceFullscreenActivity = isForceFullscreenActivity(ac.flattenToShortString());
        boolean forceResizeableActivity = isForceResizableActivity(ac.flattenToShortString());
        boolean forceUnResizeApp = isForceUnResizeApp(packageName);
        boolean forceResizeableApp = isForceResizeApp(packageName);
        int oldResizeMode = info.resizeMode;
        if (isMultiWindowSupport() && VivoMultiWindowConfig.IS_VIVO_AM_RESIZABLE_PROPERTY) {
            if (forceFullscreenActivity) {
                info.resizeMode = 0;
                this.mForceNonResizeableForSplit = true;
                if (VivoMultiWindowConfig.DEBUG) {
                    VSlog.v(TAG, "changeResizeModeForSplit " + this + " force info.resizeMode to RESIZE_MODE_UNRESIZEABLE:packageName=" + packageName + " mActivityComponent=" + ac.flattenToShortString());
                }
            } else if (forceResizeableActivity) {
                info.resizeMode = 2;
                if (VivoMultiWindowConfig.DEBUG) {
                    VSlog.v(TAG, "changeResizeModeForSplit " + this + " force info.resizeMode to RESIZE_MODE_RESIZEABLE:packageName=" + packageName + " mActivityComponent=" + ac.flattenToShortString());
                }
            } else if (forceUnResizeApp) {
                info.resizeMode = 0;
                this.mForceNonResizeableForSplit = true;
                if (VivoMultiWindowConfig.DEBUG) {
                    VSlog.v(TAG, "changeResizeModeForSplit " + this + " force info.resizeMode to RESIZE_MODE_UNRESIZEABLE:packageName=" + packageName + " mActivityComponent=" + ac.flattenToShortString());
                }
            } else if (forceResizeableApp) {
                info.resizeMode = 2;
                if (VivoMultiWindowConfig.DEBUG) {
                    VSlog.v(TAG, "changeResizeModeForSplit " + this + " force info.resizeMode to RESIZE_MODE_RESIZEABLE:packageName=" + packageName + " mActivityComponent=" + ac.flattenToShortString());
                }
            }
        }
        if (ActivityInfo.isResizeableMode(info.resizeMode) && intent != null && ActivityRecord.isMainIntent(intent) && ActivityInfo.isFixedOrientationLandscape(info.screenOrientation)) {
            this.mVivoMultiWindowConfig.addAppSupportVerticalSplitUnFold(packageName);
        }
        if (VivoMultiWindowConfig.DEBUG) {
            VSlog.v(TAG, "changeResizeModeForSplit " + this + " packageName=" + packageName + " mActivityComponent=" + ac.flattenToShortString() + " info.resizeMode=" + info.resizeMode + " oldResizeMode=" + oldResizeMode);
        }
    }

    public boolean isforceNonResizeableForSplit() {
        return this.mForceNonResizeableForSplit;
    }

    public int initGlobalChanges(MergedConfiguration lastReportedConfiguration, int changes, ComponentName ac) {
        if (!isMultiWindowSupport() || !VivoMultiWindowConfig.IS_VIVO_AM_RELAUNCH_PROPERTY) {
            return changes;
        }
        if (!isInMultiWindowDefaultDisplay() && !isVivoDockedDividerResizing()) {
            return changes;
        }
        Configuration currentGlobalConfig = this.mAtmService.getGlobalConfiguration();
        Configuration lastGlobalConfig = lastReportedConfiguration.getGlobalConfiguration();
        String fullActivityName = ac.flattenToShortString();
        this.mGlobalChangesForOrientRelaunch = 0;
        if (currentGlobalConfig != null && lastGlobalConfig != null && isIgnoreRelaunchOrientationActivity(fullActivityName)) {
            this.mGlobalChangesForOrientRelaunch = lastGlobalConfig.diff(currentGlobalConfig);
        }
        this.mGlobalChangesForRelaunch = 0;
        if (currentGlobalConfig == null || lastGlobalConfig == null || !isNeedRelaunchOrientationActivity(fullActivityName)) {
            return changes;
        }
        int globalChangesNow = lastGlobalConfig.diff(currentGlobalConfig);
        this.mGlobalChangesForRelaunch = globalChangesNow;
        if ((globalChangesNow & 128) == 0) {
            return changes;
        }
        int change = changes | 128;
        return change;
    }

    public int relaunchActivityForSplit(int configChanged, int displayId, ComponentName ac, int windowingMode) {
        int config = configChanged;
        String fullActivityName = ac.flattenToShortString();
        boolean isExitedJust = isVivoMultiWindowExitedJustWithDisplay();
        if (!isMultiWindowSupport() || !VivoMultiWindowConfig.IS_VIVO_AM_RELAUNCH_PROPERTY) {
            return config;
        }
        if (isInMultiWindowDefaultDisplay() || (displayId == 0 && isExitedJust)) {
            if (128 == (this.mGlobalChangesForRelaunch & 128) && isNeedRelaunchOrientationActivity(fullActivityName)) {
                if (VivoMultiWindowConfig.DEBUG) {
                    VSlog.v(TAG, "Need Relaunching(orientation) for " + fullActivityName);
                }
                config &= -129;
            }
            if (isNeedRelaunchActivity(fullActivityName)) {
                VSlog.v(TAG, "Need Relaunching  for split : " + fullActivityName);
                return config & (-1025);
            }
            return config;
        }
        return config;
    }

    public boolean shouldSkipRelaunchForSplit(int changes, int windowingMode, int displayId, ComponentName ac) {
        boolean bSkipRelaunch = false;
        String pkgName = ac.getPackageName();
        String fullActivityName = ac.flattenToShortString();
        boolean isExitedJustSplit = displayId == 0 && isVivoMultiWindowExitedJustWithDisplay();
        if (isMultiWindowSupport() && VivoMultiWindowConfig.IS_VIVO_AM_RELAUNCH_PROPERTY && (isInMultiWindowDefaultDisplay() || isExitedJustSplit)) {
            if (128 == (this.mGlobalChangesForRelaunch & 128) && isNeedRelaunchOrientationActivity(fullActivityName)) {
                if (VivoMultiWindowConfig.DEBUG) {
                    VSlog.v(TAG, "Need Relaunching(orientation) for " + fullActivityName);
                }
            } else if (isNeedRelaunchApp(pkgName) || isNeedRelaunchActivity(fullActivityName)) {
                if (VivoMultiWindowConfig.DEBUG) {
                    VSlog.v(TAG, "Need Relaunching for " + fullActivityName);
                }
            } else if (128 == (this.mGlobalChangesForOrientRelaunch & 128) && 4 != (changes & 4) && 512 != (changes & 512) && isIgnoreRelaunchOrientationActivity(fullActivityName)) {
                if (VivoMultiWindowConfig.DEBUG) {
                    VSlog.v(TAG, "skip orientation Relaunching for " + fullActivityName);
                }
                bSkipRelaunch = true;
            } else if ((isIgnoreRelaunchApp(pkgName) || isIgnoreRelaunchActivity(fullActivityName)) && 4 != (changes & 4) && 512 != (changes & 512)) {
                if (isIgnoreRelaunchActivityAlreadySplit(fullActivityName) && !isExitedJustSplit) {
                    if (VivoMultiWindowConfig.DEBUG) {
                        VSlog.v(TAG, "Ignore Relaunching: " + this + " after split and fullActivityName=" + fullActivityName);
                    }
                    bSkipRelaunch = true;
                } else {
                    if (VivoMultiWindowConfig.DEBUG) {
                        VSlog.v(TAG, "Skip Relaunching for " + fullActivityName);
                    }
                    bSkipRelaunch = true;
                }
            }
            if (bSkipRelaunch && VivoMultiWindowConfig.DEBUG) {
                VSlog.v(TAG, "Skip Relaunching: " + this + " fullActivityName=" + fullActivityName + " configChange=" + Configuration.configurationDiffToString(changes) + " isVivoMultiWindowExitedJustWithDisplay() = " + isExitedJustSplit + " mStackSupervisor.mService.isInMultiWindowFocusedDisplay()=" + isInMultiWindowDefaultDisplay() + " mStackSupervisor.mWindowManager.isVivoDockedDividerResizing()=" + isVivoDockedDividerResizing());
            }
        }
        return bSkipRelaunch;
    }

    public void setActivityStarting(boolean inStarting) {
        this.mInActivityStartingForSplit = inStarting;
    }

    public boolean inActivityStarting() {
        return this.mInActivityStartingForSplit;
    }

    public void debugSplitBoundsIfNeeded(Task task, int prevWinMode, int windowingMode, Rect prevBounds, Rect bounds, int taskId, int rootTaskId) {
        if (VivoMultiWindowConfig.DEBUG && (prevWinMode == 2 || prevWinMode == 6 || windowingMode == 2 || windowingMode == 106 || windowingMode == 6 || isInMultiWindowDefaultDisplay() || isVivoMultiWindowExitedJustWithDisplay() || VivoMultiWindowConfig.IS_VIVO_FORCE_DEBUG_TASK_BOUNDS)) {
            Task parentTask = task.getParent() != null ? task.getParent().asTask() : null;
            if (parentTask == null || parentTask.mTaskId == rootTaskId) {
                VSlog.d(TAG, "debugSplitBoundsIfNeeded windowingMode:" + prevWinMode + " ==> " + windowingMode + " bounds:" + prevBounds + " ==> " + bounds + " taskId:" + taskId + " rootTaskId:" + rootTaskId, new Throwable("onConfigurationChanged"));
            } else {
                VSlog.d(TAG, "debugSplitBoundsIfNeeded windowingMode:" + prevWinMode + " ==> " + windowingMode + " bounds:" + prevBounds + " ==> " + bounds + " taskId:" + taskId + " parentTaskId:" + parentTask.mTaskId + " rootTaskId:" + rootTaskId, new Throwable("onConfigurationChanged"));
            }
        }
        if (this.mCompat != null) {
            this.mCompat.onTaskConfigurationChanged(task, prevWinMode, windowingMode, prevBounds, bounds);
        }
    }

    private boolean useTaskBackForTransitionActivity(ActivityRecord r) {
        if (r.mActivityComponent == null || r.mActivityComponent.getClassName() == null) {
            return false;
        }
        return r.mActivityComponent.getClassName().equals("com.tencent.mobileqq.activity.SplashActivity") || r.mActivityComponent.getClassName().equals("com.xingin.xhs.index.v2.IndexActivityV2");
    }

    public boolean vivoStackFinishForSplit(Task task, ActivityRecord r, int displayId, String reason) {
        if (this.mAtmService.getTransitionController().getRecentsTransition() != null) {
            VSlog.i(TAG, "vivo_multiwindow_fmk skip vivoStackFinishForSplit,beacuse RecentTransition is Running");
            return false;
        }
        if (this.isValidSplitMultiWindow && this.isFinishPassWordActivityAfterDismissed && r != null && isMultiwindowPasswrdActivity(r.mActivityComponent)) {
            this.mNeedFinishActivityAfterReparetToDisplayArea = r;
            this.isFinishPassWordActivityAfterDismissed = false;
            return true;
        }
        if (isMultiWindowSupport() && VivoMultiWindowConfig.IS_VIVO_SPLIT_BACK_PROCESS && displayId == 0 && isInMultiWindowDefaultDisplay() && r != null && task != null && !isMultiwindowPasswrdActivity(r.mActivityComponent)) {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    if (!task.getDisplayContent().isKeyguardLocked() && !task.getDisplayContent().isKeyguardGoingAway()) {
                        Task mainStageTask = getMainStageTask();
                        Task sideStageTask = getSideStageTask();
                        Task parentTask = task.getParent() != null ? task.getParent().asTask() : null;
                        if (this.mWmService.isInVivoSplitHoverMode()) {
                            if (r.mIsSplitHoverControlPanel) {
                                VSlog.i(TAG, "vivo_multiwindow_fmk finishActivityLocked return to home for splitHoverPanelActivity" + task + ", reason=" + reason);
                                this.mAtmService.mRootWindowContainer.startHomeOnDisplay(this.mAtmService.getCurrentUserId(), "split_hover_back", task.mDisplayContent.mDisplayId);
                            } else if (mainStageTask != null && sideStageTask != null && parentTask != null && !"request-affinity".equals(reason) && ((mainStageTask == parentTask || sideStageTask == parentTask) && task.getChildCount() <= 1 && parentTask.getChildCount() <= 1)) {
                                VSlog.i(TAG, "vivo_multiwindow_fmk finishActivityLocked return to home for splitHover" + task + ", reason=" + reason);
                                this.mAtmService.mRootWindowContainer.startHomeOnDisplay(this.mAtmService.getCurrentUserId(), "split_hover_back", task.mDisplayContent.mDisplayId);
                            }
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return false;
                        }
                        if (!"clear-task-all".equals(reason) && !"clear-task-top".equals(reason)) {
                            if (mainStageTask != null && sideStageTask != null && parentTask != null && ((mainStageTask == parentTask || sideStageTask == parentTask) && task.getChildCount() <= 1 && parentTask.getChildCount() <= 1)) {
                                ActivityRecord sideStateRecord = mainStageTask == parentTask ? sideStageTask.getTopMostActivity() : mainStageTask.getTopMostActivity();
                                if (VivoMultiWindowConfig.DEBUG) {
                                    VSlog.i(TAG, "vivo_multiwindow_fmk finishActivityLocked finish exit split for finishActivity: " + r + " task: " + task + " task.getChildCount(): " + task.getChildCount() + " sideStateRecord: " + sideStateRecord + " parentTask: " + parentTask + "  " + Debug.getCallers(6));
                                }
                                if (this.mSkipExitSplitFinishedActivities.contains(r.mActivityComponent.flattenToShortString())) {
                                    WindowManagerService.resetPriorityAfterLockedSection();
                                    return false;
                                }
                                if (r.getActivityComponent() != null && r.getActivityComponent().toString().equals(getWpsSplitGuideComponent())) {
                                    VSlog.w(TAG, "vivo_multiwindow_fmk finishActivityLocked finish will not exit split :" + r.getActivityComponent());
                                    WindowManagerService.resetPriorityAfterLockedSection();
                                    return false;
                                }
                                if (task.getTopActivity(false, true) != null && r != null && r != task.getTopActivity(false, true)) {
                                    VSlog.w(TAG, "vivo_multiwindow_fmk finishActivityLocked wps will not exit split, because finish activity had bean removed from task");
                                    WindowManagerService.resetPriorityAfterLockedSection();
                                    return false;
                                }
                                this.mVivoMultiWindowConfig.splitBackEventThreadRun(this.mWmService.mContext);
                                this.mNeedFinishActivityAfterReparetToDisplayArea = r;
                                dismissSplitTasks(parentTask.mRemoteToken.toWindowContainerToken(), "vivoStackFinishForSplit");
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return true;
                            }
                            WindowManagerService.resetPriorityAfterLockedSection();
                        }
                        VSlog.i(TAG, "vivo_multiwindow_fmk finishActivityLocked for reason:" + reason + " ,ignore exit split ...");
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return false;
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return false;
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        }
        return false;
    }

    public boolean vivoStackMoveTaskBackForSplit(Task task, Task tr, int displayId) {
        if (this.mAtmService.getTransitionController().getRecentsTransition() != null) {
            VSlog.i(TAG, "vivo_multiwindow_fmk skip vivoStackMoveTaskBackForSplit,beacuse RecentTransition is Running");
            return false;
        }
        boolean z = VivoMultiWindowConfig.IS_VIVO_SPLIT_SOFTLOCK_SPECIAL;
        if (isMultiWindowSupport() && VivoMultiWindowConfig.IS_VIVO_SPLIT_BACK_PROCESS && displayId == 0 && tr != null && isInMultiWindowDefaultDisplay()) {
            Task mainStageTask = getMainStageTask();
            Task sideStageTask = getSideStageTask();
            Task parentTask = tr.getParent() != null ? tr.getParent().asTask() : null;
            ActivityRecord topActivityRecord = tr.getTopMostActivity();
            if (this.mWmService.isInVivoSplitHoverMode()) {
                ActivityRecord topActivity = tr.getTopActivity(false, false);
                if (topActivity != null && topActivity.mIsSplitHoverControlPanel) {
                    VSlog.i(TAG, "vivo_multiwindow_fmk vivoStackMoveTaskBackForSplit return to home for splitHoverPanelActivity" + task);
                    this.mAtmService.mRootWindowContainer.startHomeOnDisplay(this.mAtmService.getCurrentUserId(), "split_hover_back", task.mDisplayContent.mDisplayId);
                    return true;
                }
                if (mainStageTask != null && sideStageTask != null && parentTask != null && ((mainStageTask == parentTask || sideStageTask == parentTask) && parentTask.getChildCount() <= 1)) {
                    VSlog.i(TAG, "vivo_multiwindow_fmk vivoStackMoveTaskBackForSplit return to home for splitHover" + task);
                    this.mAtmService.mRootWindowContainer.startHomeOnDisplay(this.mAtmService.getCurrentUserId(), "split_hover_back", task.mDisplayContent.mDisplayId);
                    return true;
                }
            }
            if (mainStageTask != null && sideStageTask != null && parentTask != null && ((mainStageTask == parentTask || sideStageTask == parentTask) && (parentTask.getChildCount() <= 1 || parentTask.getNonFinishingActivityCount() <= 1 || (topActivityRecord != null && isMultiwindowPasswrdActivity(topActivityRecord.mActivityComponent))))) {
                ActivityRecord sideStateRecord = mainStageTask == parentTask ? sideStageTask.getTopMostActivity() : mainStageTask.getTopMostActivity();
                if (VivoMultiWindowConfig.DEBUG) {
                    VSlog.i(TAG, "vivo_multiwindow_fmk vivoStackMoveTaskBackForSplit  tr: " + tr + " sideStateRecord: " + sideStateRecord + " parentTask: " + parentTask + "  " + Debug.getCallers(6));
                }
                if (topActivityRecord != null && isMultiwindowPasswrdActivity(topActivityRecord.mActivityComponent)) {
                    this.mVivoMultiWindowConfig.splitBackEventThreadRun(this.mWmService.mContext);
                    if (isInMinimizedSplitScreen() && topActivityRecord != null && isMultiwindowPasswrdActivity(topActivityRecord.mActivityComponent)) {
                        if (mainStageTask != null && parentTask == mainStageTask && mainStageTask.getChildCount() > 0) {
                            dismissSplitTasks(mainStageTask.mRemoteToken.toWindowContainerToken(), "minimizeToHome");
                            return true;
                        }
                        if (sideStageTask != null && sideStageTask.getChildCount() > 0) {
                            dismissSplitTasks(sideStageTask.mRemoteToken.toWindowContainerToken(), "minimizeToHome");
                            return true;
                        }
                    }
                    if (sideStateRecord != null && isMultiwindowPasswrdActivity(sideStateRecord.mActivityComponent)) {
                        this.mAtmService.mRootWindowContainer.startHomeOnDisplay(this.mAtmService.getCurrentUserId(), "vivoBackPasswordTaskForSplit", task.mDisplayContent.mDisplayId);
                        return true;
                    }
                    if (topActivityRecord != null && isMultiwindowPasswrdActivity(topActivityRecord.mActivityComponent)) {
                        this.isFinishPassWordActivityAfterDismissed = true;
                    }
                    dismissSplitTasks(parentTask.mRemoteToken.toWindowContainerToken(), "vivoBackForSplit");
                    return true;
                }
                this.mVivoMultiWindowConfig.splitBackEventThreadRun(this.mWmService.mContext);
                dismissSplitTasks(parentTask.mRemoteToken.toWindowContainerToken(), "vivoBackForSplit");
                return true;
            }
        }
        return false;
    }

    public int getDockSide(Task task, Configuration parentConfig, Rect bounds) {
        if (parentConfig != null && bounds != null && !bounds.isEmpty()) {
            return getDockSide(task, bounds, parentConfig.windowConfiguration.getBounds(), parentConfig.orientation, parentConfig.windowConfiguration.getRotation());
        }
        return -1;
    }

    public int getDockSide(Task task) {
        Task targetTask;
        if (task != null && task.getDisplayContent() != null && task.inSplitScreenWindowingMode()) {
            if (task.isDescendantOf(this.mMainStageTask)) {
                targetTask = this.mMainStageTask;
            } else if (task.isDescendantOf(this.mSideStageTask)) {
                targetTask = this.mSideStageTask;
            } else {
                targetTask = task;
            }
            return getDockSide(targetTask, targetTask.getDisplayContent().getConfiguration(), targetTask.getBounds());
        }
        return -1;
    }

    private int getDockSide(Task task, Rect bounds, Rect displayRect, int orientation, int rotation) {
        if (VivoMwUtils.IS_FOLD_SCREEN_DEVICE && !task.getDisplayContent().isDefaultDisplaySecondScreen()) {
            if (bounds.width() == displayRect.width()) {
                int diff = (displayRect.bottom - bounds.bottom) - (bounds.top - displayRect.top);
                if (diff > 0) {
                    return 2;
                }
                if (diff <= 0) {
                    return 4;
                }
            } else {
                int diff2 = (displayRect.right - bounds.right) - (bounds.left - displayRect.left);
                if (diff2 > 0) {
                    return 1;
                }
                if (diff2 < 0) {
                    return 3;
                }
            }
        } else {
            if (orientation == 1) {
                int diff3 = (displayRect.bottom - bounds.bottom) - (bounds.top - displayRect.top);
                if (diff3 > 0) {
                    return 2;
                }
                return diff3 <= 0 ? 4 : -1;
            }
            if (orientation == 2) {
                int diff4 = (displayRect.right - bounds.right) - (bounds.left - displayRect.left);
                if (diff4 > 0) {
                    return 1;
                }
                return diff4 < 0 ? 3 : -1;
            }
        }
        return -1;
    }

    public boolean isMatchDockNavPos(WindowState win) {
        DisplayInfo displayInfo;
        if (win == null || win.getTask() == null || (displayInfo = win.getDisplayInfo()) == null) {
            return false;
        }
        int dockSide = getDockSide(win.getTask());
        int navPos = win.getDisplayContent().getDisplayPolicy().getNavBarPosition();
        if (displayInfo.logicalWidth > displayInfo.logicalHeight) {
            if (1 == dockSide && navPos == 1) {
                return true;
            }
            if (3 == dockSide && navPos == 2) {
                return true;
            }
        } else if (4 == dockSide && navPos == 4) {
            return true;
        }
        return false;
    }

    public boolean needSensorRunningForSuggestion() {
        if (isMultiWindowSupport() && isInMultiWindowDefaultDisplay() && VivoMultiWindowConfig.IS_VIVO_ROTATE_SUGGESTION) {
            return true;
        }
        return false;
    }

    public void sendProposedRotationChangeToMultiWindowInternal(int rotation, int currentRotation, boolean isValid) {
        if (VivoMultiWindowConfig.IS_VIVO_ROTATE_SUGGESTION && !isInSplitHoverMode()) {
            sendProposedRotationChangeToDockedDivider(rotation, isValid);
            if (VivoMultiWindowConfig.DEBUG) {
                VSlog.d(TAG, "sendProposedRotationChangeToDockedDivider, mRotation=" + rotation + " mCurrentAppOrientation=" + currentRotation + " isValid=" + isValid);
            }
        }
    }

    public boolean deferUpdateRotationForSplit(WindowState focus, int userRotationMode, int lastOrientation) {
        if (VivoMultiWindowConfig.IS_VIVO_ROTATE_SUGGESTION && focus != null && focus.getTask() != null && userRotationMode == 1 && isVivoMultiWindowExitedJustWithDisplay()) {
            int currentFocusOrientation = focus.getTask().getOrientation();
            if (ActivityInfo.isFixedOrientationLandscape(currentFocusOrientation) && currentFocusOrientation != lastOrientation) {
                VSlog.d(TAG, "Deferring rotation, CurrentFocus =" + focus + " LandScape.");
                return true;
            }
        }
        if (this.mDeferChangeRotationWhenRotateSplit) {
            VSlog.d(TAG, "Deferring rotation when RotateSplit!");
            return true;
        }
        return false;
    }

    boolean isHomeOrRecentWindow(WindowState win) {
        return (win == null || win.mActivityRecord == null || (win.mActivityRecord.getActivityType() != 2 && win.mActivityRecord.getActivityType() != 3)) ? false : true;
    }

    public boolean ignoreForceShowSystemBarsInSplit(boolean multiWindowTaskVisible) {
        if (isInSplitHoverMode() || isExitSplitHoverJust()) {
            return true;
        }
        int rotation = this.mWmService.getDefaultDisplayRotation();
        if (multiWindowTaskVisible) {
            return rotation == 1 || rotation == 3 || isInMinimizedSplitScreen() || ("foldable".equals(FtDeviceInfo.getDeviceType()) && !this.mWmService.getDefaultDisplayContentLocked().isDefaultDisplaySecondScreen());
        }
        return false;
    }

    public InsetsState adjustInsetsStateForSplitIfNeed(InsetsState insetsState, WindowState windowState) {
        if (VivoMwUtils.IS_FOLD_SCREEN_DEVICE && windowState != null && ((isInSplitHoverMode() && windowState.inSplitScreenWindowingMode()) || ((isExitSplitHoverJust() && windowState.getWindowingMode() != 106) || (windowState.getActivityRecord() != null && windowState.getActivityRecord().mIsSplitHoverControlPanel)))) {
            if (VivoMwUtils.LIST_REMOVE_STATUSBAR_HOVER_PKG.contains(windowState.mAttrs.packageName)) {
                return this.mHoverController.adjustInsetsStateForHover(insetsState, windowState);
            }
            for (int i = insetsState.sourceSize() - 1; i >= 0; i--) {
                if (insetsState.sourceAt(i).getType() == WindowInsets.Type.statusBars() && insetsState.sourceAt(i).isVisible()) {
                    insetsState.sourceAt(i).setVisible(false);
                }
            }
        }
        int rotation = (windowState == null || windowState.getDisplayContent() == null) ? -1 : windowState.getDisplayContent().getRotation();
        InsetsState result = new InsetsState(insetsState, true);
        InsetsSource copyStatusbarSource = result.getSource(WindowInsets.Type.statusBars());
        InsetsSource copyDisplayCutoutSource = result.getSource(WindowInsets.Type.displayCutout());
        if (rotation == -1 || !windowState.inSplitScreenWindowingMode()) {
            return insetsState;
        }
        if (windowState.mActivityRecord != null && windowState.mActivityRecord.mActivityComponent != null && this.mVivoMultiWindowConfig.isRemoveStatusBarActivity(windowState.mActivityRecord.mActivityComponent.flattenToShortString()) && this.mVivoMultiWindowConfig.isRemoveDisplayCutoutActivity(windowState.mActivityRecord.mActivityComponent.flattenToShortString())) {
            if (copyStatusbarSource != null) {
                result.removeSource(copyStatusbarSource.getId());
            }
            if (copyDisplayCutoutSource != null) {
                result.removeSource(copyDisplayCutoutSource.getId());
            }
            return result;
        }
        if (this.mCompat != null && this.mCompat.adjustInsetsStateForSplitCompat(result, windowState)) {
            return result;
        }
        if (copyDisplayCutoutSource != null && (this.mVivoMultiWindowConfig.isRemoveDisplayCutoutApp(windowState.getOwningPackage()) || rotation == 1 || rotation == 3)) {
            result.removeSource(copyDisplayCutoutSource.getId());
        }
        if (copyStatusbarSource == null || (windowState.mAttrs.flags & 1024) != 0 || (windowState.mAttrs.systemUiVisibility & 4) != 0 || (windowState.mAttrs.subtreeSystemUiVisibility & 4) != 0) {
            if (copyStatusbarSource != null && windowState.mActivityRecord != null && windowState.mActivityRecord.mActivityComponent != null && this.mVivoMultiWindowConfig.isRemoveStatusBarActivity(windowState.mActivityRecord.mActivityComponent.flattenToShortString()) && (isFoldableExtended() || rotation == 1 || rotation == 3)) {
                result.removeSource(copyStatusbarSource.getId());
                return result;
            }
            if (copyStatusbarSource != null && (isFoldableExtended() || rotation == 1 || rotation == 3)) {
                copyStatusbarSource.setVisible(false);
            }
            return result;
        }
        if (isFoldableExtended() || rotation == 1 || rotation == 3) {
            if (windowState.mActivityRecord != null && windowState.mActivityRecord.mActivityComponent != null && this.mVivoMultiWindowConfig.isRemoveStatusBarActivity(windowState.mActivityRecord.mActivityComponent.flattenToShortString())) {
                result.removeSource(copyStatusbarSource.getId());
            } else {
                copyStatusbarSource.setVisible(true);
            }
        }
        if (isFoldableExtended() && windowState.mActivityRecord != null && windowState.mActivityRecord.mActivityComponent != null && getDockSide(windowState.getTask()) == 2 && VivoMultiWindowConfig.getInstance().isUnfoldEnterSplitTopActivity(windowState.mActivityRecord.mActivityComponent.flattenToShortString())) {
            if (copyDisplayCutoutSource != null) {
                result.removeSource(copyDisplayCutoutSource.getId());
            }
            if (copyStatusbarSource != null) {
                result.removeSource(copyStatusbarSource.getId());
            }
            return result;
        }
        return result;
    }

    public boolean isFoldableExtended() {
        return VivoMwUtils.IS_FOLD_SCREEN_DEVICE && !this.mWmService.getDefaultDisplayContentLocked().isDefaultDisplaySecondScreen();
    }

    public void changeFocusToTopFullScreenActivity() {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                DisplayContent dc = this.mWmService.getDefaultDisplayContentLocked();
                if (dc == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return;
                }
                TaskDisplayArea taskDisplayArea = this.mAtmService.mRootWindowContainer.getDefaultTaskDisplayArea();
                if (taskDisplayArea == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return;
                }
                Task focusedTask = taskDisplayArea.getFocusedRootTask();
                if (focusedTask != null && focusedTask.getWindowingMode() != 106) {
                    VSlog.d(TAG, "changeFocusToTopFullScreenActivity: topFocusTask is fullscreenTask.");
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return;
                }
                Task topFullscreenTask = taskDisplayArea.getRootTask(new Predicate() { // from class: com.android.server.wm.VivoSplitScreenManagerService$$ExternalSyntheticLambda4
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return VivoSplitScreenManagerService.lambda$changeFocusToTopFullScreenActivity$6((Task) obj);
                    }
                });
                if (topFullscreenTask == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return;
                }
                ActivityRecord topActivity = topFullscreenTask.getTopMostActivity();
                if (topActivity == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return;
                }
                if ("com.miHoYo.Yuanshen".equals(topActivity.packageName)) {
                    this.mWmService.mAtmService.setFocusedTask(topFullscreenTask.mTaskId, topActivity);
                    this.mWmService.updateFocusedWindowLocked(0, true);
                    VSlog.d(TAG, "changeFocusToTopFullScreenActivity: " + topActivity);
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    static /* synthetic */ boolean lambda$changeFocusToTopFullScreenActivity$6(Task task) {
        return (task == null || task.getWindowingMode() == 106 || !task.isVisible()) ? false : true;
    }

    public int getEnterSplitOrientation(Task task) {
        if (task != null) {
            ActivityRecord ar = task.getTopNonFinishingActivity();
            if (ar != null && "com.vivo.sdkplugin".equals(ar.packageName)) {
                ar = task.getBottomMostActivity();
            }
            if (ar == null || (ar.getWindowingMode() == 86 && !ar.isFullScreenActivityForMultiLandscape(ar))) {
                return 2;
            }
            if (this.mVivoMultiWindowConfig.isUnfoldEnterSplitTopActivity(ar.mActivityComponent.flattenToShortString())) {
                return 1;
            }
            ActivityRecord topActivity = task.getTopActivity(false, true);
            if (topActivity != null && isAppSupportVerticalSplitUnFold(topActivity.packageName) && ActivityInfo.isFixedOrientationLandscape(topActivity.getOrientation())) {
                return 1;
            }
            if (this.mCompat != null) {
                return this.mCompat.getEnterSplitOrientation(ar.packageName, ar.getBounds());
            }
        }
        return 2;
    }

    public float getActivitySplitCompatScale(ActivityRecord ar, Rect scaleBounds) {
        if (this.mCompat != null) {
            return this.mCompat.getActivitySplitCompatScale(ar, scaleBounds);
        }
        return 1.0f;
    }

    public int overrideSplitCompatScaleConfig(Rect scaleBounds, Configuration outConfig, Configuration newParentConfig, ActivityRecord ar) {
        if (this.mCompat != null) {
            return this.mCompat.overrideSplitCompatScaleConfig(scaleBounds, outConfig, newParentConfig, ar);
        }
        return 0;
    }

    public void updateSplitCompatInsets(WindowState win, InsetsState state) {
        if (this.mCompat != null) {
            this.mCompat.updateSplitCompatInsets(win, state);
        }
    }

    public void onActivitySplitCompatModeChanged(ActivityRecord ar) {
        if (this.mCompat != null) {
            this.mCompat.onActivitySplitCompatModeChanged(ar);
        }
    }

    public void onTaskRemoved(Task task) {
        if (this.mCompat != null) {
            this.mCompat.onTaskRemoved(task);
        }
        if (task.inSplitScreenWindowingMode() && task.getParent() != null && !task.mTransitionController.isCollecting() && !task.mTransitionController.isPlaying()) {
            WindowContainer mainStageTask = getMainStageTask();
            WindowContainer sideStageTask = getSideStageTask();
            if (task.getParent() == mainStageTask && mainStageTask.getChildCount() == 1) {
                dismissSplitTasks(((Task) mainStageTask).mRemoteToken.toWindowContainerToken(), "remove-last-task-no-transition");
            } else if (task.getParent() == sideStageTask && sideStageTask.getChildCount() == 1) {
                dismissSplitTasks(((Task) sideStageTask).mRemoteToken.toWindowContainerToken(), "remove-last-task-no-transition");
            }
        }
    }

    public boolean ignoreSupportsActivityMinWidthHeightMultiWindow(ActivityRecord rootActivity) {
        if (rootActivity == null || this.mCompat == null) {
            return false;
        }
        return this.mCompat.isSplitCompatApp(rootActivity.packageName);
    }

    public int runSplitConfigCommands(PrintWriter pw, String command, String name, String argsString) {
        ActivityRecord topAct;
        String packageName = null;
        String activityName = null;
        if ("xxx".equals(name)) {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mAtmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    Task topFocusedTask = this.mAtmService.mRootWindowContainer.getTopFocusedTask();
                    if (topFocusedTask != null && (topAct = topFocusedTask.getTopNonFinishingActivity()) != null) {
                        packageName = topAct.packageName;
                        activityName = topAct.mActivityComponent.flattenToShortString();
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        } else {
            packageName = name;
            activityName = name;
        }
        if (VivoMultiWindowConfig.ADB_DEBUG_DUMP.equals(command)) {
            pw.println(this.mVivoMultiWindowConfig.debugDumpMultiWindowConfigWithType(packageName, activityName));
            if (this.mCompat != null) {
                pw.println(this.mCompat.debugDumpSplitCompatApp(packageName));
                return 0;
            }
            return 0;
        }
        String[] args = argsString.split("-");
        for (String arg : args) {
            if (this.mCompat != null && arg.contains("c:")) {
                int compatIndex = argsString.indexOf("c:");
                if (compatIndex > 0) {
                    String compatConfig = argsString.substring(compatIndex + 2);
                    if ("add".equals(command)) {
                        pw.println(this.mCompat.debugAddSplitCompatApp(packageName, compatConfig));
                    } else if ("remove".equals(command)) {
                        pw.println(this.mCompat.debugRemoveSplitCompatApp(packageName));
                    }
                }
            } else if ("add".equals(command)) {
                pw.println(this.mVivoMultiWindowConfig.debugAddMultiWindowConfigWithType(arg, packageName, activityName));
            } else if ("remove".equals(command)) {
                pw.println(this.mVivoMultiWindowConfig.debugRemoveMultiWindowConfigWithType(arg, packageName, activityName));
            }
        }
        return 0;
    }

    public boolean isNeedSkipNewTransitionForTaskInSplit(Task task, ActivityRecord started) {
        Task targetTask;
        if (!isInMinimizedSplitScreen()) {
            return false;
        }
        Task mainStageTask = getMainStageTask();
        Task sideStageTask = getSideStageTask();
        ActivityRecord topMostActivity = null;
        if (task == null) {
            targetTask = started == null ? null : started.getTask();
        } else {
            targetTask = task;
        }
        Task parentTask = (targetTask == null || targetTask.getParent() == null) ? null : targetTask.getParent().asTask();
        if (started != null) {
            topMostActivity = started;
        } else if (task != null) {
            topMostActivity = task.getTopMostActivity();
        }
        if (isNotSkipNewTransitionPkg(topMostActivity) || parentTask == null || mainStageTask == null || sideStageTask == null || !((parentTask == mainStageTask && mainStageTask.getTopMostTask() != null && mainStageTask.getTopMostTask().mTaskId == targetTask.mTaskId) || (parentTask == sideStageTask && sideStageTask.getTopMostTask() != null && sideStageTask.getTopMostTask().mTaskId == targetTask.mTaskId))) {
            return false;
        }
        dismissSplitTasks(parentTask == sideStageTask ? mainStageTask.mRemoteToken.toWindowContainerToken() : sideStageTask.mRemoteToken.toWindowContainerToken(), "skipnewtransition");
        return true;
    }

    public boolean isNeedSkipNewTransitionForTaskInSplit(Transition newTransition, ActivityRecord started, ActivityRecord sourceRecord, Task task, String callingPackage) {
        this.mIsNeedSkipNewTransitionForGlobalSearch = false;
        if (newTransition != null && isInMinimizedSplitScreen()) {
            boolean sameApplication = false;
            if (sourceRecord != null && sourceRecord.isDescendantOf(task)) {
                sameApplication = true;
            } else if (callingPackage != null && callingPackage.equals(started.packageName)) {
                sameApplication = true;
            }
            if (!sameApplication && isNeedSkipNewTransitionForTaskInSplit(task, started) && (sourceRecord == null || (sourceRecord != null && !sourceRecord.inSplitScreenWindowingMode()))) {
                VSlog.d(TAG, "isNeedSkipNewTransitionForTaskInSplit skip newTransition for minimized split. started:" + started);
                return true;
            }
            if (sourceRecord != null && started.mActivityComponent != null && sourceRecord.mActivityComponent != null && (("com.bbk.launcher2.Launcher".equals(started.mActivityComponent.getClassName()) || "com.android.launcher3.Launcher".equals(started.mActivityComponent.getClassName())) && "com.vivo.globalsearch.SearchActivity".equals(sourceRecord.mActivityComponent.getClassName()))) {
                VSlog.d(TAG, "isNeedSkipNewTransitionForTaskInSplit skip newTransition for SearchActivity. started:" + started);
                this.mIsNeedSkipNewTransitionForGlobalSearch = true;
                return true;
            }
            if (sameApplication && started.inSplitScreenWindowingMode()) {
                VSlog.d(TAG, "isNeedSkipNewTransitionForTaskInSplit skip newTransition for started:" + started);
                return true;
            }
            if (newTransition.isCollecting() && !started.inSplitScreenWindowingMode()) {
                newTransition.collect(getRootStageTask());
            }
        } else if (newTransition != null && isInMinimizedSplitScreenFromShell() && PivotConstant.PKG_AI_COPILOT.equals(started.packageName) && getSideStageTask() != null && started.isDescendantOf(getSideStageTask()) && getMainStageTask() != null && getMainStageTask().getTopMostActivity() != null && PivotConstant.PKG_AI_COPILOT.equals(getMainStageTask().getTopMostActivity().packageName)) {
            VSlog.d(TAG, "isNeedSkipNewTransitionForTaskInSplit dismissSplitTasks for copilot minimized split. started:" + started);
            dismissSplitTasks(getSideStageTask().mRemoteToken.toWindowContainerToken(), "skipnewtransition");
        } else if (newTransition != null && "com.android.camera".equals(started.packageName) && !started.supportsMultiWindow() && task != null && task.inSplitScreenWindowingMode()) {
            VSlog.d(TAG, "isNeedSkipNewTransitionForTaskInSplit skip newTransition for started:" + started);
            return true;
        }
        return false;
    }

    public boolean isNotSkipNewTransitionPkg(ActivityRecord activityRecord) {
        if (activityRecord != null && activityRecord.mActivityComponent != null && this.M_NOT_SKIP_NEWTRANSITION_PKG.contains(activityRecord.mActivityComponent.flattenToShortString())) {
            VSlog.d(TAG, "isNotSkipNewTransitionPkg activityRecord =" + activityRecord);
            return true;
        }
        return false;
    }

    public boolean goToMultiWindowMultiInstance(Intent intentCall, String callingPackage, int userid) {
        ActivityManager.RecentTaskInfo tmpInfo;
        ActivityManager.RecentTaskInfo tmpInfo2;
        List<ActivityManager.RecentTaskInfo> recentTasks;
        Iterator<ResolveInfo> it;
        if (!VivoMwUtils.IS_SUPPORT_MINIMIZED_SPLITSCREEN) {
            return false;
        }
        if (!"com.bbk.launcher2".equals(callingPackage) && !"com.android.launcher3".equals(callingPackage)) {
            return false;
        }
        if (intentCall == null || intentCall.getComponent() == null || callingPackage == null) {
            VSlog.d(TAG, "goToMultiWindowMultiInstance false back, intentCall:" + intentCall);
            return false;
        }
        Task mainTask = getMainStageTask();
        ActivityRecord topActivity = mainTask != null ? mainTask.getTopVisibleActivity() : null;
        if (topActivity == null) {
            VSlog.d(TAG, "goToMultiWindowMultiInstance, not in multiWindow split mode");
            return false;
        }
        if (isInMinimizedSplitScreen() && intentCall != null && intentCall.getComponent() != null && "com.vivo.ai.copilot/.transfer.EmptyLauncherActivity".equals(intentCall.getComponent().flattenToShortString())) {
            try {
                if (Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "floating_window_show_info", 0, -2) == 1) {
                    ActivityManager mActivityManager = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
                    for (ActivityManager.RunningAppProcessInfo appProcess : mActivityManager.getRunningAppProcesses()) {
                        if (PivotConstant.PKG_AI_COPILOT.equals(appProcess.processName)) {
                            VSlog.d(TAG, "copilot V floatstatus, split multi open, back");
                            return true;
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (topActivity.mUserId != userid) {
            VSlog.d(TAG, "goToMultiWindowMultiInstance, diff userid back");
            return false;
        }
        Intent intent = null;
        int taskId = -1;
        String pkgName = intentCall.getComponent().getPackageName();
        String targetActivity = null;
        String dockedPkg = topActivity.packageName;
        if (VivoMwUtils.IS_OVERSEAS && "cn.wps.moffice_eng".equals(dockedPkg) && "cn.wps.moffice_eng".equals(pkgName)) {
            VSlog.d(TAG, "goToMultiWindowMultiInstance oversea multi open wps exit");
            dismissSplitTasks(getSideStageTask().mRemoteToken.toWindowContainerToken(), "skipnewtransition");
            return true;
        }
        PackageManager packageManager = this.mAtmService.mContext.getPackageManager();
        if (pkgName != null && packageManager != null) {
            try {
                Intent intentToResolve = new Intent("android.intent.action.MAIN");
                intentToResolve.addCategory("android.intent.category.INFO");
                intentToResolve.setPackage(dockedPkg);
                try {
                    List<ResolveInfo> ris = packageManager.queryIntentActivitiesAsUser(intentToResolve, 129, userid);
                    if (ris == null || ris.size() <= 0) {
                        intentToResolve.removeCategory("android.intent.category.INFO");
                        intentToResolve.addCategory("android.intent.category.LAUNCHER");
                        intentToResolve.setPackage(dockedPkg);
                        ris = packageManager.queryIntentActivitiesAsUser(intentToResolve, 129, userid);
                    }
                    if (ris != null && ris.size() > 0) {
                        Iterator<ResolveInfo> it2 = ris.iterator();
                        while (it2.hasNext()) {
                            ResolveInfo resolveInfo = it2.next();
                            Intent intentToResolve2 = intentToResolve;
                            if (resolveInfo.activityInfo == null || resolveInfo.activityInfo.metaData == null) {
                                it = it2;
                            } else {
                                it = it2;
                                targetActivity = resolveInfo.activityInfo.metaData.getString("com.vivo.android.multiwindow.multiinstance.targetactivity");
                                if (targetActivity != null) {
                                    break;
                                }
                            }
                            intentToResolve = intentToResolve2;
                            it2 = it;
                        }
                    }
                } catch (Exception e2) {
                    e = e2;
                    VSlog.e(TAG, "goToMultiWindowMultiInstance, e:" + e);
                    e.printStackTrace();
                    if (targetActivity == null) {
                    }
                    return false;
                }
            } catch (Exception e3) {
                e = e3;
            }
        }
        if (targetActivity == null && pkgName != null && pkgName.equals(dockedPkg)) {
            if (!"".equals(targetActivity)) {
                ActivityManager.RecentTaskInfo tmpInfo3 = null;
                List<ActivityManager.RecentTaskInfo> recentTasks2 = this.mAtmService.getRecentTasks(100, 1, userid).getList();
                if (recentTasks2 == null) {
                    tmpInfo = null;
                } else {
                    for (ActivityManager.RecentTaskInfo info : recentTasks2) {
                        ActivityManager.RecentTaskInfo tmpInfo4 = tmpInfo3;
                        if (info.baseIntent == null || info.baseIntent.getComponent() == null) {
                            recentTasks = recentTasks2;
                        } else if (!info.baseIntent.getComponent().getClassName().contains(targetActivity)) {
                            recentTasks = recentTasks2;
                        } else {
                            recentTasks = recentTasks2;
                            if (info.taskId != topActivity.getTaskId()) {
                                tmpInfo2 = info;
                                break;
                            }
                        }
                        tmpInfo3 = tmpInfo4;
                        recentTasks2 = recentTasks;
                    }
                    tmpInfo = tmpInfo3;
                }
                tmpInfo2 = tmpInfo;
                if (tmpInfo2 == null) {
                    intent = new Intent();
                    intent.setAction("android.intent.action.MAIN");
                    intent.addCategory("android.intent.category.LAUNCHER");
                    intent.addFlags(268435456);
                    intent.addFlags(Dataspace.RANGE_FULL);
                    intent.setComponent(new ComponentName(dockedPkg, targetActivity));
                    VSlog.d(TAG, "goToMultiWindowMultiInstance, new multi instance intent:" + intent);
                } else {
                    taskId = tmpInfo2.taskId;
                    VSlog.d(TAG, "goToMultiWindowMultiInstance, start multi instance from recent:" + tmpInfo2);
                }
                startActivityForMultiInstanceFromLauncher(intent, taskId, userid);
                return true;
            }
            return false;
        }
        return false;
    }

    public void startActivityForMultiInstanceFromLauncher(Intent intent, int taskId, int userid) {
        Bundle data = new Bundle();
        if (intent != null) {
            data.putParcelable("mutlInstanceIntent", intent);
        } else {
            data.putInt("mutlInstanceTaskId", taskId);
        }
        data.putInt("mutlInstanceUserId", userid);
        runInWMShell(113, data);
    }

    public void handleHighLoadGameAppsInSplitScreenIfNeed(Task task) {
    }

    ActivityRecord isHighLoadGameAppsPendingFullScreen(ComponentName activity, Task fullscreenTask) {
        return null;
    }

    ActivityRecord isHighLoadGameAppInTargetTask(Task targetTask) {
        return null;
    }

    void postShowHighLoadGameAppTipsInSplit(final ComponentName cmp0, final ActivityInfo activityInfo0, final ComponentName cmp1, final ActivityInfo activityInfo1, long delayTime) {
        this.mBackgroundHandler.postDelayed(new Runnable() { // from class: com.android.server.wm.VivoSplitScreenManagerService$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() throws PackageManager.NameNotFoundException {
                this.f$0.lambda$postShowHighLoadGameAppTipsInSplit$7(cmp0, activityInfo0, cmp1, activityInfo1);
            }
        }, delayTime);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: showHighLoadGameAppTipsInSplit, reason: merged with bridge method [inline-methods] */
    public void lambda$postShowHighLoadGameAppTipsInSplit$7(ComponentName cmp0, ActivityInfo activityInfo0, ComponentName cmp1, ActivityInfo activityInfo1) throws PackageManager.NameNotFoundException {
        String appName0;
        if (activityInfo0 == null) {
            try {
                activityInfo0 = this.mContext.getPackageManager().getActivityInfo(cmp0, 64);
            } catch (PackageManager.NameNotFoundException e) {
                VSlog.e(TAG, "showHighLoadGameAppTipsInSplit cannot get actInfo for " + cmp0);
            }
        }
        if (activityInfo1 == null) {
            try {
                activityInfo1 = this.mContext.getPackageManager().getActivityInfo(cmp1, 64);
            } catch (PackageManager.NameNotFoundException e2) {
                VSlog.e(TAG, "showHighLoadGameAppTipsInSplit cannot get actInfo for " + cmp1);
            }
        }
        if (activityInfo0 == null) {
            appName0 = null;
        } else {
            try {
                appName0 = activityInfo0.loadLabel(this.mContext.getPackageManager()).toString();
            } catch (Exception e3) {
                VSlog.e(TAG, "showHighLoadGameAppTipsInSplit cannot get app name. ", e3);
                return;
            }
        }
        String appName1 = activityInfo1 != null ? activityInfo1.loadLabel(this.mContext.getPackageManager()).toString() : null;
        Bundle data = new Bundle();
        data.putString("reason", "high_load_game_app_tips");
        data.putString("app0", appName0);
        data.putString("app1", appName1);
        runInWMShell(111, data);
        VSlog.d(TAG, "showHighLoadGameAppTipsInSplit show toast tips");
    }

    public void overriderConfigForSpecAppsInSplitIfNeed(ActivityRecord ar, Configuration newParentConfiguration, Configuration resolvedConfig) {
        WindowState mainWin;
        WindowState mainWin2;
        if (ar == null || ar.getDisplayContent() == null || !ar.inSplitScreenWindowingMode() || ar.inSplitScreenCompatMode()) {
            return;
        }
        if (this.mVivoMultiWindowConfig.isAdjustMaxBoundsApp(ar.packageName)) {
            resolvedConfig.windowConfiguration.setMaxBounds(newParentConfiguration.windowConfiguration.getBounds());
        }
        if ((!VivoMwUtils.IS_FOLD_SCREEN_DEVICE || ar.getDisplayContent().isDefaultDisplaySecondScreen()) && newParentConfiguration.windowConfiguration.getRotation() == 0 && GameSdkInfoListener.GAME_PUBG_PKG.equals(ar.packageName) && !ar.inSplitScreenCompatMode() && (mainWin = ar.findMainWindow()) != null) {
            InsetsState insetsState = mainWin.getInsetsState();
            InsetsSource statusBar = insetsState.getSource(WindowInsets.Type.statusBars());
            if (statusBar != null && resolvedConfig.windowConfiguration.getBounds().isEmpty() && statusBar.getFrame().bottom > newParentConfiguration.windowConfiguration.getBounds().top) {
                resolvedConfig.windowConfiguration.setBounds(newParentConfiguration.windowConfiguration.getBounds());
                resolvedConfig.windowConfiguration.getBounds().top = statusBar.getFrame().bottom;
                if (newParentConfiguration.windowConfiguration.getAppBounds() != null && newParentConfiguration.windowConfiguration.getAppBounds().top < resolvedConfig.windowConfiguration.getBounds().top) {
                    resolvedConfig.windowConfiguration.setAppBounds(newParentConfiguration.windowConfiguration.getAppBounds());
                    resolvedConfig.windowConfiguration.getAppBounds().top = resolvedConfig.windowConfiguration.getBounds().top;
                }
            }
        }
        if (VivoMwUtils.IS_FOLD_SCREEN_DEVICE && !ar.getDisplayContent().isDefaultDisplaySecondScreen() && ar.getDisplayContent().getDisplayPolicy().getBottomGestureBar() == null && getDockSide(ar.getTask()) == 4 && PivotConstant.PKG_KING_HONOR.equals(ar.packageName) && !ar.inSplitScreenCompatMode() && (mainWin2 = ar.findMainWindow()) != null) {
            InsetsState insetsState2 = mainWin2.getInsetsState();
            InsetsSource naviBar = insetsState2.getSource(WindowInsets.Type.navigationBars());
            if (naviBar != null && resolvedConfig.windowConfiguration.getBounds().isEmpty() && naviBar.getFrame().top < newParentConfiguration.windowConfiguration.getBounds().bottom) {
                resolvedConfig.windowConfiguration.setBounds(newParentConfiguration.windowConfiguration.getBounds());
                resolvedConfig.windowConfiguration.getBounds().bottom = naviBar.getFrame().top;
                if (newParentConfiguration.windowConfiguration.getAppBounds() != null && newParentConfiguration.windowConfiguration.getAppBounds().bottom > resolvedConfig.windowConfiguration.getBounds().bottom) {
                    resolvedConfig.windowConfiguration.setAppBounds(newParentConfiguration.windowConfiguration.getAppBounds());
                    resolvedConfig.windowConfiguration.getAppBounds().bottom = resolvedConfig.windowConfiguration.getBounds().bottom;
                }
            }
        }
    }

    private Rect[] getSplitBounds() {
        Rect[] rects = null;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (this.mAtmService.isSplitScreenModeActivated()) {
                    Task mainTask = getMainStageTask();
                    Task sideTask = getSideStageTask();
                    rects = new Rect[2];
                    if (mainTask != null && sideTask != null) {
                        if (getDockSide(mainTask) == 2 || getDockSide(mainTask) == 1) {
                            rects[0] = new Rect(mainTask.getBounds());
                            rects[1] = new Rect(sideTask.getBounds());
                        } else {
                            rects[1] = new Rect(mainTask.getBounds());
                            rects[0] = new Rect(sideTask.getBounds());
                        }
                    }
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        if (rects != null) {
            VSlog.d(TAG, "getSplitBounds rects[0]:" + rects[0] + " rects[1]:" + rects[1]);
        }
        return rects;
    }

    private void setSplitRootTask(WindowContainerToken mainStageToken, WindowContainerToken sideStageToken) {
        ActivityTaskManagerService.enforceTaskPermission("setSplitRootTask()");
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                WindowContainer mainStage = WindowContainer.fromBinder(mainStageToken.asBinder());
                if (mainStage == null) {
                    throw new IllegalArgumentException("Attempt to set split main window container not created!");
                }
                Task mainStageTask = mainStage.asTask();
                if (mainStageTask == null) {
                    throw new IllegalArgumentException("Attempt to set split main window container is not task!");
                }
                if (!mainStageTask.mCreatedByOrganizer) {
                    throw new IllegalArgumentException("Attempt to set split main task not created by organizer task=" + mainStageTask);
                }
                WindowContainer sideStage = WindowContainer.fromBinder(sideStageToken.asBinder());
                if (sideStage == null) {
                    throw new IllegalArgumentException("Attempt to set split side window container not created!");
                }
                Task sideStageTask = sideStage.asTask();
                if (sideStageTask == null) {
                    throw new IllegalArgumentException("Attempt to set split side window container is not task!");
                }
                if (!sideStageTask.mCreatedByOrganizer) {
                    throw new IllegalArgumentException("Attempt to set split side task not created by organizer task=" + sideStageTask);
                }
                setSplitRootTask(mainStageTask, sideStageTask);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private boolean isTaskSupportMultiLands(IBinder token) {
        return false;
    }

    void hideInputMethodForMultiWindow(String reason) {
        InputMethodManagerInternal inputMethodManagerInternal;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                DisplayContent displayContent = this.mWmService.getDefaultDisplayContentLocked();
                if (displayContent != null && displayContent.mImeLayeringTarget != null && displayContent.mInputMethodWindow != null && displayContent.mInputMethodWindow.isVisible() && (inputMethodManagerInternal = (InputMethodManagerInternal) LocalServices.getService(InputMethodManagerInternal.class)) != null) {
                    inputMethodManagerInternal.hideAllInputMethods(12, 0);
                    VSlog.d(TAG, "hideInputMethodForMultiWindow for " + reason);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private SurfaceControl getTaskSurfaceControl(WindowContainerToken token) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                WindowContainer wc = WindowContainer.fromBinder(token.asBinder());
                if (wc != null && wc.asTask() != null) {
                    SurfaceControl sc = new SurfaceControl(wc.getSurfaceControl(), "getTaskSurfaceControl");
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return sc;
                }
                WindowManagerService.resetPriorityAfterLockedSection();
                return null;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    private IBinder createSplitFakeTask(int displayId) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                DisplayContent display = this.mAtmService.mRootWindowContainer.getDisplayContent(displayId);
                if (display == null) {
                    VSlog.e("TaskOrganizerController", "createSplitFakeTask unknown displayId=" + displayId);
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return null;
                }
                this.mSplitFakeTask = new Task.Builder(this.mAtmService).setWindowingMode(1).setIntent(new Intent()).setParent(display.getDefaultTaskDisplayArea()).setRemoveWithTaskOrganizer(false).build();
                this.mSplitFakeTask.addChild(new TaskFragment(this.mAtmService, new Binder(), false), Integer.MAX_VALUE);
                IBinder iBinderAsBinder = this.mSplitFakeTask.mRemoteToken.toWindowContainerToken().asBinder();
                WindowManagerService.resetPriorityAfterLockedSection();
                return iBinderAsBinder;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    private ActivityManager.RunningTaskInfo getSplitFakeTaskInfo(IBinder binder) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                WindowContainer wc = WindowContainer.fromBinder(binder);
                if (wc != null && wc.asTask() != null) {
                    ActivityManager.RunningTaskInfo taskInfo = wc.asTask().getTaskInfo();
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return taskInfo;
                }
                WindowManagerService.resetPriorityAfterLockedSection();
                return null;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public void handleTopActivityLaunchingInDifferentOrientationWhenExitSplit() {
        DisplayContent uDc = this.mAtmService.mRootWindowContainer.getDefaultDisplay();
        if (uDc != null) {
            Task rootTask = uDc.getDefaultTaskDisplayArea().getTopRootTask();
            if (!rootTask.inSplitScreenWindowingMode() && !rootTask.isHomeOrRecentsRootTask() && rootTask.matchParentBounds()) {
                ActivityRecord topActivity = rootTask.topRunningActivity();
                boolean embeddedAndNotExpand = (topActivity == null || !topActivity.isEmbedded() || topActivity.getTaskFragment().mIsExpand) ? false : true;
                if (topActivity == null || !topActivity.matchParentBounds() || embeddedAndNotExpand || FORBIDDEN_FIXED_ROTATION_APP.contains(topActivity.packageName)) {
                    return;
                }
                topActivity.setUseFixedRotationForSplitScreen(true);
                uDc.handleTopActivityLaunchingInDifferentOrientation(topActivity, false);
                topActivity.setUseFixedRotationForSplitScreen(false);
            }
        }
    }

    private String splitPolicyToString(int policy) {
        switch (policy) {
            case 1:
                return "getSplitBounds";
            case 2:
                return "isTaskSupportMultiLands";
            case 3:
                return "setSplitRootTask";
            case 4:
                return "setVivoPauseRotationFlag";
            case 5:
                return "freezeRotationWithReason";
            case 6:
                return "getEnterSplitOrientation";
            case 7:
                return "hideInputMethodForMultiWindowPopMenu";
            case 8:
            case 18:
            default:
                return "undefined";
            case 9:
                return "createSplitFakeTask";
            case 10:
                return "getSplitFakeTaskInfo";
            case 11:
                return "updateMultiWindowConfig";
            case 12:
                return "isInMultiWindowConfigListByType";
            case 13:
                return "isVivoResizeableActivity";
            case 14:
                return "notifyMinimizedSplitScreenChanged";
            case 15:
                return "notifySplitAnimationFinished";
            case 16:
                return "startSplitScreenRequest";
            case 17:
                return "unregisterDockInputChannel";
            case 19:
                return "createMultiWindowSwitchLayer";
            case 20:
                return "releaseMultiWindowSwitchLayer";
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:44:0x01db A[Catch: all -> 0x01e7, TryCatch #0 {all -> 0x01e7, blocks: (B:35:0x01ab, B:37:0x01b3, B:39:0x01bf, B:41:0x01c5, B:45:0x01e1, B:42:0x01d4, B:44:0x01db), top: B:76:0x01ab }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public android.os.Bundle performSplitPolicy(int r14, android.os.Bundle r15) {
        /*
            Method dump skipped, instructions count: 782
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoSplitScreenManagerService.performSplitPolicy(int, android.os.Bundle):android.os.Bundle");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateRestrictingSplitScreen(boolean reg) {
        try {
            DevicePolicyManager mDpm = (DevicePolicyManager) this.mContext.getSystemService("device_policy");
            if (reg) {
                mDpm.registerPolicyCallback(this.mVivoPolicyManagerCallback);
            }
            List<String> pkgs = mDpm.getRestrictionInfoList(null, VIVO_RESTRICTION_LIST_APP_DISABLED_APP, this.mAtmService.getCurrentUserId());
            boolean restrictingSplit = pkgs != null && pkgs.contains("com.vivo.smartmultiwindow");
            VSlog.i(TAG, "updateRestrictingSplitScreen " + restrictingSplit);
            WindowManagerGlobalLock windowManagerGlobalLock = this.mAtmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    this.mRestrictingSplitScreen = restrictingSplit;
                } finally {
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        } catch (Exception e) {
            WindowManagerGlobalLock windowManagerGlobalLock2 = this.mAtmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock2) {
                try {
                    this.mRestrictingSplitScreen = false;
                    WindowManagerService.resetPriorityAfterLockedSection();
                } finally {
                }
            }
        }
    }

    public boolean isRestrictingSplitScreen() {
        return this.mRestrictingSplitScreen;
    }

    public void performMultiWindowKeyBoardEvent(Bundle bundle) {
        runInWMShell(120, bundle);
    }

    public boolean getImeAnimAndOffset(WindowState ws) {
        if ((this.mImeAnimEndWindowState == null || this.mImeAnimEndWindowState == ws) && this.mImeAnimWithOffsetChange) {
            this.mImeAnimEndWindowState = ws;
            return true;
        }
        return false;
    }

    public void imeAnimStateChanged(boolean show, boolean animState, boolean offsetChange) {
        VSlog.i(TAG, "imeAnimStateChanged show:" + show + " animState:" + animState + " offsetChange:" + offsetChange);
        if (animState) {
            this.mAtmService.mH.postDelayed(this.mImeAnimStateRunnable, 800L);
        } else {
            if (this.mAtmService.mH.hasCallbacks(this.mImeAnimStateRunnable)) {
                this.mAtmService.mH.removeCallbacks(this.mImeAnimStateRunnable);
            }
            if (this.mImeAnimEndWindowState != null) {
                this.mImeAnimEndWindowState.handleWindowMovedIfNeeded();
                this.mImeAnimEndWindowState = null;
            }
        }
        this.mImeAnimWithOffsetChange = animState && offsetChange;
    }
}
