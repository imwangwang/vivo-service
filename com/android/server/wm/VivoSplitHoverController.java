package com.android.server.wm;

import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Debug;
import android.os.Handler;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.SparseArray;
import android.util.VivoMwUtils;
import android.view.InsetsState;
import android.view.WindowInsets;
import android.window.TaskSnapshot;
import com.android.internal.policy.IKeyguardLockedStateListener;
import com.android.server.display.color.displayenhance.DataReportNova;
import com.android.server.wm.VivoSplitHoverController;
import com.vivo.smartmultiwindow.VivoSplitRequest;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.UUID;
import java.util.function.Predicate;
import vivo.app.hovermode.IVivoAppHoverModeManager;
import vivo.app.hovermode.IVivoHoverModeListener;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoSplitHoverController {
    private static final boolean DEBUG = true;
    private static final int HOVER_FLOD_ANGLE_MAX = 150;
    private static final String SETTINGS_DEVICES_HOVER_STATUS_FOR_SPLIT = "split_device_hover_state";
    private static final boolean SUPPORT_DOUBLE_APP_ENABLE = SystemProperties.getBoolean("persist.vivo.splithover.support_double_app", false);
    private static final String TAG = "VivoSplitHoverController";
    public static final String URL_SPLIT_HOVER = "com.vivo.smartmultiwindow.vivohover";
    private Context mContext;
    private ActivityRecord mHoverActivity;
    HoverVcodeHelper mHoverVcodeHelper;
    private boolean mInDeviceHoverStatus;
    private ActivityTaskManagerService mService;
    private boolean mSplitHoverEnable;
    private ContentObserver mSplitHoverSwitchObserver;
    private VivoSplitScreenManagerService mSplitScreenManager;
    private int mSuggestRotation = VivoMwUtils.IS_FOLD_SCREEN_DEVICE ? 1 : 0;
    public boolean mInExitHoverJust = false;
    public boolean mInExitHoverWithAnimJust = false;
    private HashSet mDeferEnterSplitHoverApp = new HashSet();
    private boolean mLastReportHoverState = false;
    private boolean mHasUpdateRotationSettings = false;
    private boolean mIsHoverPanelPreResume = false;
    private boolean mIsNeedDelayRotation = false;
    SplitHoverConfig mConfig = new SplitHoverConfig();
    private Runnable mEnterVivoSplitHoverIfNeedRunnable = new Runnable() { // from class: com.android.server.wm.VivoSplitHoverController$$ExternalSyntheticLambda3
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.lambda$new$3();
        }
    };
    private Runnable mUpdateRotationExitAnimFinishedIfNeedRunnable = new Runnable() { // from class: com.android.server.wm.VivoSplitHoverController$$ExternalSyntheticLambda4
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.lambda$new$4();
        }
    };
    private final IKeyguardLockedStateListener mIKeyguardLockedStateListener = new IKeyguardLockedStateListener.Stub() { // from class: com.android.server.wm.VivoSplitHoverController.2
        public void onKeyguardLockedStateChanged(boolean isKeyguardLocked) {
            if (VivoSplitHoverController.this.isInSplitHoverMode()) {
                VivoSplitHoverController.this.dealHoverOnKeyguardStatechanged(isKeyguardLocked);
            }
        }
    };
    private final SparseArray<RemoteListener> mListeners = new SparseArray<>();
    private final ArrayList<RemoteListener> mTempListeners = new ArrayList<>();

    VivoSplitHoverController(ActivityTaskManagerService activityTaskManagerService, VivoSplitScreenManagerService vivoSplitScreenManagerService) {
        this.mService = activityTaskManagerService;
        this.mContext = activityTaskManagerService.mContext;
        this.mSplitScreenManager = vivoSplitScreenManagerService;
    }

    void onSystemReady() {
        VSlog.d(TAG, "onSystemReady.");
        this.mService.mWindowManager.addKeyguardLockedStateListener(this.mIKeyguardLockedStateListener);
        this.mHoverVcodeHelper = new HoverVcodeHelper();
        this.mSplitScreenManager.getBackgroundHandler().post(new Runnable() { // from class: com.android.server.wm.VivoSplitHoverController$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onSystemReady$0();
            }
        });
        int doubleAppUserId = this.mService.getUserManager().getDoubleAppUserId();
        this.mConfig.updateDoubleAppUserId(doubleAppUserId);
        try {
            ServiceManager.addService("vivo_hovermode_service", new InnerService());
        } catch (Throwable e) {
            VSlog.e(TAG, "error: starting VIVO_HOVERMODE_SERVICE", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onSystemReady$0() {
        Settings.Global.putInt(this.mService.mContext.getContentResolver(), SETTINGS_DEVICES_HOVER_STATUS_FOR_SPLIT, this.mInDeviceHoverStatus ? 1 : 0);
        registerSplitHoverSwitchObserver();
    }

    private void registerSplitHoverSwitchObserver() {
        if (this.mSplitHoverSwitchObserver == null) {
            this.mSplitHoverSwitchObserver = new ContentObserver(this.mSplitScreenManager.getBackgroundHandler()) { // from class: com.android.server.wm.VivoSplitHoverController.1
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange, Uri uri) {
                    if (uri != null && uri.equals(Settings.System.getUriFor(VivoSplitHoverController.URL_SPLIT_HOVER))) {
                        int value = Settings.System.getIntForUser(VivoSplitHoverController.this.mContext.getContentResolver(), VivoSplitHoverController.URL_SPLIT_HOVER, 0, -2);
                        VivoSplitHoverController.this.mSplitHoverEnable = value == 1;
                        VSlog.d(VivoSplitHoverController.TAG, "split hover enable change to " + VivoSplitHoverController.this.mSplitHoverEnable);
                    }
                }
            };
            this.mContext.getContentResolver().registerContentObserverAsUser(Settings.System.getUriFor(URL_SPLIT_HOVER), true, this.mSplitHoverSwitchObserver, UserHandle.ALL);
            int value = Settings.System.getInt(this.mContext.getContentResolver(), URL_SPLIT_HOVER, 0);
            this.mSplitHoverEnable = value == 1;
        }
    }

    private void unregisterSplitHoverSwitchObserver() {
        if (this.mSplitHoverSwitchObserver != null) {
            this.mContext.getContentResolver().unregisterContentObserver(this.mSplitHoverSwitchObserver);
            this.mSplitHoverSwitchObserver = null;
        }
    }

    void reset() {
        reset(false);
    }

    void reset(boolean withAnim) {
        VSlog.d(TAG, "reset. mLastReportHoverState = " + this.mLastReportHoverState + " from " + Debug.getCallers(2));
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (this.mHoverActivity != null) {
                    dispatchSplitHoverStatusToSplitTopWindow(this.mHoverActivity, false, false);
                    this.mHoverVcodeHelper.reportAppVcodeData();
                    WindowState mainWin = this.mHoverActivity.findMainWindow();
                    if (mainWin != null && !Float.isNaN(mainWin.mAttrs.screenBrightness) && mainWin.mAttrs.screenBrightness >= 0.0f) {
                        mainWin.mAttrs.screenBrightness = -1.0f;
                    }
                    this.mHoverActivity = null;
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        this.mIsHoverPanelPreResume = false;
        this.mIsNeedDelayRotation = false;
        if (this.mLastReportHoverState) {
            this.mLastReportHoverState = false;
            scheduleListenerHoverVisibleChanged(false);
            scheduleListenerHoverStateChanged(false);
            this.mInExitHoverJust = true;
            if (withAnim) {
                this.mInExitHoverWithAnimJust = true;
            }
            this.mSplitScreenManager.getBackgroundHandler().removeCallbacks(this.mUpdateRotationExitAnimFinishedIfNeedRunnable);
            this.mSplitScreenManager.getBackgroundHandler().postDelayed(this.mUpdateRotationExitAnimFinishedIfNeedRunnable, withAnim ? 3000L : 800L);
        }
        if (this.mHasUpdateRotationSettings) {
            this.mHasUpdateRotationSettings = false;
            Settings.System.putInt(this.mService.mContext.getContentResolver(), "accelerometer_rotation", 0);
        }
    }

    void onHoverStateChanged(boolean z) {
        VSlog.d(TAG, "onHoverStateChanged, hover=" + z);
        this.mInDeviceHoverStatus = z;
        if (this.mSplitHoverEnable && z) {
            enterSplitHoverIfNeed(true);
        } else {
            if (!z) {
                clearDeferEnterSplitHoverApp();
            }
            exitSplitHoverIfNeed(false, true);
            reset();
        }
        Settings.Global.putInt(this.mService.mContext.getContentResolver(), SETTINGS_DEVICES_HOVER_STATUS_FOR_SPLIT, z ? 1 : 0);
        this.mHoverVcodeHelper.onHoverStateChanged(z);
    }

    void setRotationInHover(int rotation, boolean isForceUpdate) {
        if (rotation == this.mSuggestRotation) {
            return;
        }
        if (!isForceUpdate && (isInSplitHoverModeInner() || this.mInExitHoverJust)) {
            return;
        }
        this.mSuggestRotation = rotation;
    }

    int getRotationSuggestInHover() {
        return this.mSuggestRotation;
    }

    boolean isNeedHoverRotation() {
        boolean needHoverRotation = false;
        if (!isFoldDevicePrimaryScreen() || !this.mService.mWindowManager.mPolicy.isScreenOn()) {
            return false;
        }
        boolean isKeyguardShow = this.mService.mWindowManager.mPolicy.isKeyguardShowing();
        if (((!isKeyguardShow || this.mIsHoverPanelPreResume) && isInSplitHoverModeInner()) || (this.mInExitHoverWithAnimJust && !isKeyguardShow)) {
            needHoverRotation = true;
        }
        if (needHoverRotation) {
            VSlog.d(TAG, "isNeedHoverRotation, isKeyguardShow = " + isKeyguardShow + ", mIsHoverPanelPreResume = " + this.mIsHoverPanelPreResume + ", mInExitHoverWithAnimJust = " + this.mInExitHoverWithAnimJust);
        }
        return needHoverRotation;
    }

    public void setHoverPanelResumeState(boolean visible) {
        if (!VivoMwUtils.IS_FOLD_SCREEN_DEVICE) {
            return;
        }
        if (!visible) {
            this.mIsHoverPanelPreResume = false;
        } else if (isInSplitHoverMode()) {
            this.mIsHoverPanelPreResume = true;
        }
    }

    public boolean isNeedDeferUpdateRotationForHover() {
        if (this.mIsNeedDelayRotation) {
            if (isInSplitHoverMode()) {
                this.mIsNeedDelayRotation = false;
                return false;
            }
            return true;
        }
        return this.mInExitHoverWithAnimJust;
    }

    void enterSplitHoverIfNeed(boolean isFold) {
        if (!this.mSplitHoverEnable || !this.mInDeviceHoverStatus || !VivoHoverStateManager.getInstance().isInSensorState() || !isFoldDevicePrimaryScreen()) {
            VSlog.d(TAG, "skip enter splitHover when is not onHoverState, mSplitHoverEnable=" + this.mSplitHoverEnable);
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mService.deferWindowLayout();
                this.mService.mTaskSupervisor.setDeferRootVisibilityUpdate(true);
                try {
                    if (this.mService.isSplitScreenModeActivated() && this.mSplitScreenManager.getSideStageTask().hasChild() && !isInSplitHoverMode()) {
                        VSlog.d(TAG, "skip enter splitHover when is in splitscreen.");
                        if (this.mService.getTransitionController().mRotationChangingTransition != null) {
                            this.mService.getTransitionController().mRotateSplitWhenRotationChanged = true;
                        } else {
                            this.mSplitScreenManager.rotateSplitIfNeed();
                        }
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                    TaskDisplayArea taskDisplayArea = this.mService.mRootWindowContainer.getDefaultTaskDisplayArea();
                    int rotation = taskDisplayArea.getDisplayContent().getDisplayRotation().getRotation();
                    if (taskDisplayArea != null && (VivoMwUtils.IS_FOLD_SCREEN_DEVICE || rotation == getRotationSuggestInHover())) {
                        VSlog.d(TAG, "enterSplitHoverIfNeed , rotation=" + rotation);
                        if (this.mService.mWindowManager.mPolicy.isScreenOn() && !this.mService.mWindowManager.mPolicy.isKeyguardShowing()) {
                            if (!this.mService.getTransitionController().inTransition() && !taskDisplayArea.getDisplayContent().inTransition()) {
                                Task topFullscreenTask = taskDisplayArea.getTask(new Predicate() { // from class: com.android.server.wm.VivoSplitHoverController$$ExternalSyntheticLambda13
                                    @Override // java.util.function.Predicate
                                    public final boolean test(Object obj) {
                                        return VivoSplitHoverController.lambda$enterSplitHoverIfNeed$1((Task) obj);
                                    }
                                });
                                if (topFullscreenTask != null && topFullscreenTask.getDisplayId() == 0 && topFullscreenTask.isVisible() && !topFullscreenTask.inSplitScreenWindowingMode() && topFullscreenTask.supportsSplitScreenMultiWindowInDisplayArea(taskDisplayArea)) {
                                    ActivityRecord topAr = topFullscreenTask.getTopMostActivity();
                                    if (topAr != null && !topAr.mIsSplitHoverControlPanel && topAr.supportsMultiWindow() && !topAr.isFinishing() && canAppStartInSplitHover(topAr.packageName, topAr.mUserId) && !this.mConfig.isNotSuppoortHoverActivity(topAr.shortComponentName)) {
                                        this.mSplitScreenManager.getBackgroundHandler().removeCallbacks(this.mUpdateRotationExitAnimFinishedIfNeedRunnable);
                                        topFullscreenTask.getRequestedOverrideConfiguration().windowConfiguration.setInSplitHoverMode(true);
                                        VSlog.d(TAG, "enterSplitHoverIfNeed, start hover! topAct=" + topAr);
                                        VivoSplitRequest request = VivoSplitRequest.createBuilder().setCallerPackage("system_server").setCallerReason("fold_to_hover").setRequestCode(1).setRequestWay(30).setHoverTaskInfo(topFullscreenTask.getTaskInfo()).build();
                                        this.mSplitScreenManager.runInWMShell(0, request.toBundle());
                                        if (taskDisplayArea.getDisplayContent().getDisplayRotation().getRotation() != getRotationSuggestInHover()) {
                                            this.mIsNeedDelayRotation = true;
                                        }
                                        this.mSplitScreenManager.hideInputMethodForMultiWindow("enter_hover");
                                        WindowManagerService.resetPriorityAfterLockedSection();
                                        return;
                                    }
                                    VSlog.d(TAG, "enterSplitHoverIfNeed topAr is null or didn't support splithover " + topAr);
                                    WindowManagerService.resetPriorityAfterLockedSection();
                                    return;
                                }
                                VSlog.d(TAG, "enterSplitHoverIfNeed topFullscreenTask is not available " + topFullscreenTask);
                                if (topFullscreenTask != null) {
                                    VSlog.d(TAG, "enterSplitHoverIfNeed topFullscreenTask is not available ar " + topFullscreenTask.getTopNonFinishingActivity() + " visible " + topFullscreenTask.isVisible());
                                }
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return;
                            }
                            VSlog.d(TAG, "enterSplitHoverIfNeed, is inTransition: " + this.mService.getTransitionController().inTransition());
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return;
                        }
                        VSlog.d(TAG, "skip enter splitHover when screenOff or keyguardShowing");
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                    VSlog.d(TAG, "skip enter splitHover when is not rot.");
                    WindowManagerService.resetPriorityAfterLockedSection();
                } finally {
                    this.mService.mTaskSupervisor.setDeferRootVisibilityUpdate(false);
                    this.mService.continueWindowLayout();
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    static /* synthetic */ boolean lambda$enterSplitHoverIfNeed$1(Task task) {
        return task.isRootTask() && !task.isActivityTypeHomeOrRecents() && (task.getWindowingMode() == 1 || task.getWindowingMode() == 86);
    }

    void exitSplitHoverIfNeed(boolean activeExit) {
        exitSplitHoverIfNeed(activeExit, false);
    }

    void exitSplitHoverIfNeed(boolean activeExit, boolean isFold) {
        VSlog.d(TAG, " exitSplitHoverIfNeed " + Debug.getCallers(5));
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mService.deferWindowLayout();
                this.mService.mTaskSupervisor.setDeferRootVisibilityUpdate(true);
                try {
                    if (!isInSplitHoverMode()) {
                        reset();
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                    if (this.mService.mWindowManager.mPolicy.isScreenOn() && !this.mService.mWindowManager.mPolicy.isKeyguardShowing()) {
                        TaskDisplayArea displayArea = this.mService.mRootWindowContainer.getDefaultTaskDisplayArea();
                        if (displayArea == null) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return;
                        }
                        if (!this.mService.getTransitionController().inTransition() && !displayArea.getDisplayContent().inTransition()) {
                            Task splitMainTask = this.mSplitScreenManager.getMainStageTask();
                            Task splitSideTask = this.mSplitScreenManager.getSideStageTask();
                            if (splitMainTask != null && splitSideTask != null) {
                                Task topTask = displayArea.getTask(new Predicate() { // from class: com.android.server.wm.VivoSplitHoverController$$ExternalSyntheticLambda2
                                    @Override // java.util.function.Predicate
                                    public final boolean test(Object obj) {
                                        return VivoSplitHoverController.lambda$exitSplitHoverIfNeed$2((Task) obj);
                                    }
                                });
                                if (this.mSplitScreenManager.getRootStageTask() != topTask) {
                                    VSlog.d(TAG, "exitSplitHoverIfNeed is not ontop, topTask=" + topTask);
                                    WindowManagerService.resetPriorityAfterLockedSection();
                                    return;
                                }
                                if (activeExit) {
                                    this.mHoverVcodeHelper.quitWay = "3";
                                } else if (isFold) {
                                    this.mHoverVcodeHelper.quitWay = "2";
                                }
                                reset(true);
                                VivoSplitRequest splitRequest = VivoSplitRequest.createBuilder().setCallerPackage("system_server").setCallerReason("exit_hover").setRequestCode(2).setRequestWay(30).setExitTaskToken(splitSideTask.mRemoteToken.toWindowContainerToken()).build();
                                this.mSplitScreenManager.runInWMShell(0, splitRequest.toBundle());
                                if (activeExit) {
                                    addDeferEnterSplitHoverApp(splitMainTask);
                                }
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return;
                            }
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return;
                        }
                        VSlog.d(TAG, "exitSplitHoverIfNeed displaycontent is playing " + this.mService.getTransitionController().inTransition());
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                    VSlog.d(TAG, "skip exit splitHover when screenOff or keyguardShowing");
                    WindowManagerService.resetPriorityAfterLockedSection();
                } finally {
                    this.mService.mTaskSupervisor.setDeferRootVisibilityUpdate(false);
                    this.mService.continueWindowLayout();
                    VSlog.d(TAG, "exitSplitHoverIfNeed done");
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    static /* synthetic */ boolean lambda$exitSplitHoverIfNeed$2(Task task) {
        return task.isRootTask() && task.isVisible() && task.getWindowingMode() == 1;
    }

    boolean isInSplitHoverMode() {
        return this.mService.isSplitScreenModeActivated() && isInSplitHoverModeInner();
    }

    boolean isInSplitHoverModeInner() {
        ActivityRecord sideTopActivity = getSplitSideStageTopActivity();
        return sideTopActivity != null && sideTopActivity.mIsSplitHoverControlPanel && (sideTopActivity.isVisible() || sideTopActivity.isVisibleRequested());
    }

    private ActivityRecord getSplitSideStageTopActivity() {
        Task sideTask = this.mSplitScreenManager.getSideStageTask();
        if (sideTask != null) {
            return sideTask.getTopActivity(false, false);
        }
        return null;
    }

    void changedAppWindowScreenBrightnessForSplitHoverIfNeed(WindowState win) {
        ActivityRecord sideTopActivity;
        WindowState hoverWin;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (win.mActivityRecord != null && win.mAttrs.screenBrightness > 0.0f && isInSplitHoverMode()) {
                    if (win.mActivityRecord.mIsSplitHoverControlPanel) {
                        if (this.mHoverActivity != null) {
                            WindowState mainWin = this.mHoverActivity.findMainWindow();
                            if (mainWin != null && !Float.isNaN(mainWin.mAttrs.screenBrightness)) {
                                mainWin.mAttrs.screenBrightness = win.mAttrs.screenBrightness;
                                VSlog.d(TAG, "changedAppWindowScreenBrightnessForSplitHoverIfNeed, panel to hoverapp: " + this.mHoverActivity + win.mAttrs.screenBrightness);
                            }
                        }
                    } else if (win.mActivityRecord == this.mHoverActivity && (sideTopActivity = getSplitSideStageTopActivity()) != null && sideTopActivity.mIsSplitHoverControlPanel && (hoverWin = sideTopActivity.findMainWindow()) != null && !Float.isNaN(hoverWin.mAttrs.screenBrightness)) {
                        hoverWin.mAttrs.screenBrightness = win.mAttrs.screenBrightness;
                        VSlog.d(TAG, "changedAppWindowScreenBrightnessForSplitHoverIfNeed, hoverapp to panel: " + this.mHoverActivity + win.mAttrs.screenBrightness);
                    }
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    void checkIfEnterHoverAfterAnimationFinished() {
        if ((!this.mSplitHoverEnable || !this.mInDeviceHoverStatus) && isInSplitHoverMode()) {
            exitSplitHoverIfNeed(false, true);
            return;
        }
        VSlog.d(TAG, "checkIfEnterHoverAfterAnimationFinished");
        if (this.mService.isSplitScreenModeActivated()) {
            return;
        }
        prepareEnterHoverMode();
    }

    public void prepareEnterHoverMode() {
        VSlog.d(TAG, "prepareEnterHoverMode, from=" + Debug.getCallers(2));
        this.mSplitScreenManager.getBackgroundHandler().removeCallbacks(this.mEnterVivoSplitHoverIfNeedRunnable);
        this.mSplitScreenManager.getBackgroundHandler().postDelayed(this.mEnterVivoSplitHoverIfNeedRunnable, 150L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$3() {
        enterSplitHoverIfNeed(false);
    }

    public void notifyHoverAnimFinished(boolean isEnter) {
        VSlog.i(TAG, "notifyHoverAnimFinished, isEnter=" + isEnter);
        if (!isEnter) {
            this.mSplitScreenManager.getBackgroundHandler().removeCallbacks(this.mUpdateRotationExitAnimFinishedIfNeedRunnable);
            lambda$new$4();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: updateRotationWhenExitAnimFinished, reason: merged with bridge method [inline-methods] */
    public void lambda$new$4() {
        this.mInExitHoverJust = false;
        if (this.mInExitHoverWithAnimJust) {
            this.mInExitHoverWithAnimJust = false;
            WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mWindowManager.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    if (this.mService.mWindowManager.getDefaultDisplayContentLocked() != null) {
                        VSlog.i(TAG, "after exit splithover anim: updateRotationUnchecked.");
                        this.mService.mWindowManager.getDefaultDisplayContentLocked().updateRotationUnchecked();
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }
    }

    void dispatchSplitHoverStatusToSplitTopWindow(ActivityRecord ar, boolean isActivityHover, boolean inSplitHover) {
        VSlog.i(TAG, "dispatchSplitHoverStatusToSplitTopWindow ar=" + ar + ", activityHover=" + isActivityHover + ", hover=" + inSplitHover);
        WindowManagerGlobalLock globalLock = this.mService.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            if (ar != null) {
                try {
                    WindowState mainWindow = ar.findMainWindow();
                    if (mainWindow != null) {
                        try {
                            mainWindow.mClient.onSplitHoverStatusChanged(ar.shortComponentName, isActivityHover, inSplitHover);
                        } catch (Exception e) {
                        }
                    }
                    if (!inSplitHover && ar.getTask() != null) {
                        ar.getTask().getRequestedOverrideConfiguration().windowConfiguration.setInSplitHoverMode(false);
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public WindowState getStatusControlTargetInSplitHover(WindowState focusedWin) {
        ActivityRecord sideTopActivity;
        WindowState hoverWin;
        if (focusedWin == null || !focusedWin.inSplitScreenWindowingMode() || (sideTopActivity = getSplitSideStageTopActivity()) == null || !sideTopActivity.mIsSplitHoverControlPanel || !sideTopActivity.isVisibleRequested() || (hoverWin = sideTopActivity.findMainWindow()) == null) {
            return null;
        }
        return hoverWin;
    }

    public WindowState getNavControlTargetInSplitHover(WindowState focusedWin) {
        WindowState hoverWin;
        ActivityRecord sideTopActivity = getSplitSideStageTopActivity();
        if (sideTopActivity != null && sideTopActivity.mIsSplitHoverControlPanel && sideTopActivity.isVisibleRequested() && (hoverWin = sideTopActivity.findMainWindow()) != null) {
            return hoverWin;
        }
        return null;
    }

    public InsetsState adjustInsetsStateForHover(InsetsState insetsState, WindowState windowState) {
        insetsState.removeSourceByType(WindowInsets.Type.statusBars());
        insetsState.removeSourceByType(WindowInsets.Type.navigationBars());
        insetsState.removeSource(DisplayFrames.ID_DISPLAY_CUTOUT_LEFT);
        insetsState.removeSource(DisplayFrames.ID_DISPLAY_CUTOUT_RIGHT);
        return insetsState;
    }

    public void onDisplayChanged(boolean isPrimary) {
        VSlog.i(TAG, "onDisplayChanged isprimary " + isPrimary);
        if (!isPrimary) {
            this.mInDeviceHoverStatus = false;
            clearDeferEnterSplitHoverApp();
            if (isInSplitHoverMode()) {
                exitSplitHoverIfNeed(false);
            }
            this.mHoverVcodeHelper.onDisplayChanged();
        }
    }

    void onHoverControlPanelResumed(final ActivityRecord ar) {
        if (!isFoldDevicePrimaryScreen()) {
            this.mInDeviceHoverStatus = false;
        }
        this.mIsHoverPanelPreResume = false;
        if (this.mSplitHoverEnable && this.mInDeviceHoverStatus && (isInSplitHoverMode() || this.mHoverActivity != null)) {
            if (VivoMwUtils.IS_FOLD_SCREEN_DEVICE && !this.mHasUpdateRotationSettings) {
                int rotationSettings = Settings.System.getInt(this.mService.mContext.getContentResolver(), "accelerometer_rotation", 0);
                if (rotationSettings == 0) {
                    Settings.System.putInt(this.mService.mContext.getContentResolver(), "accelerometer_rotation", 1);
                    this.mHasUpdateRotationSettings = true;
                }
            }
            if (this.mHoverActivity == null) {
                Task mainStage = this.mSplitScreenManager.getMainStageTask();
                ActivityRecord topAr = mainStage != null ? mainStage.getTopNonFinishingActivity() : null;
                if (topAr != null) {
                    this.mHoverActivity = topAr;
                    this.mHoverVcodeHelper.setEnterHoverData(false);
                    this.mHoverActivity.getTask().getRequestedOverrideConfiguration().windowConfiguration.setInSplitHoverMode(true);
                }
            }
            dispatchSplitHoverStatusToSplitTopWindow(this.mHoverActivity, true, true);
            if (!this.mLastReportHoverState) {
                scheduleListenerHoverVisibleChanged(true);
                scheduleListenerHoverStateChanged(true);
                this.mLastReportHoverState = true;
                Bundle data = new Bundle();
                data.putBoolean("hover", true);
                this.mSplitScreenManager.runInWMShell(118, data);
                return;
            }
            return;
        }
        if (isInSplitHoverMode()) {
            VSlog.w(TAG, "hover panel resumed in splithover but devices is not allow start to hover!");
            this.mSplitScreenManager.getBackgroundHandler().postDelayed(new Runnable() { // from class: com.android.server.wm.VivoSplitHoverController$$ExternalSyntheticLambda8
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onHoverControlPanelResumed$5();
                }
            }, 150L);
        } else {
            this.mSplitScreenManager.getBackgroundHandler().post(new Runnable() { // from class: com.android.server.wm.VivoSplitHoverController$$ExternalSyntheticLambda9
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onHoverControlPanelResumed$6(ar);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onHoverControlPanelResumed$5() {
        exitSplitHoverIfNeed(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onHoverControlPanelResumed$6(ActivityRecord ar) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mWindowManager.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            if (ar != null) {
                try {
                    if (!ar.isFinishing() && (!this.mSplitHoverEnable || !this.mInDeviceHoverStatus || !isInSplitHoverMode())) {
                        VSlog.w(TAG, "finish hover panel for unexpected resumed, mSplitHoverEnable " + this.mSplitHoverEnable + ", mInDeviceHoverStatus " + this.mInDeviceHoverStatus);
                        ar.finishIfPossible("exit_split_hover", false);
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    void onActivityResumed(ActivityRecord ar) {
        if (ar == null) {
            return;
        }
        VSlog.d(TAG, "  onActivityResumed " + ar);
        if (ar.mIsSplitHoverControlPanel) {
            onHoverControlPanelResumed(ar);
            return;
        }
        if (isInSplitHoverMode() && VivoMwUtils.IS_FOLD_SCREEN_DEVICE) {
            Task mainStage = this.mSplitScreenManager.getMainStageTask();
            ActivityRecord topAr = mainStage != null ? mainStage.getTopNonFinishingActivity() : null;
            if (topAr != null && topAr == ar && this.mHoverActivity != ar) {
                if (this.mConfig.isNotSuppoortHoverActivity(ar.shortComponentName)) {
                    this.mSplitScreenManager.getBackgroundHandler().post(new Runnable() { // from class: com.android.server.wm.VivoSplitHoverController$$ExternalSyntheticLambda5
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$onActivityResumed$7();
                        }
                    });
                    return;
                }
                VSlog.d(TAG, "hoverActivity changed, from " + this.mHoverActivity + " to " + ar);
                this.mLastReportHoverState = true;
                dispatchSplitHoverStatusToSplitTopWindow(this.mHoverActivity, false, true);
                dispatchSplitHoverStatusToSplitTopWindow(ar, true, true);
                if (this.mHoverActivity == null) {
                    this.mHoverVcodeHelper.setEnterHoverData(false);
                } else {
                    WindowState mainWin = this.mHoverActivity.findMainWindow();
                    if (mainWin != null && !Float.isNaN(mainWin.mAttrs.screenBrightness) && mainWin.mAttrs.screenBrightness >= 0.0f) {
                        mainWin.mAttrs.screenBrightness = -1.0f;
                    }
                }
                this.mHoverActivity = ar;
                this.mHoverActivity.getTask().getRequestedOverrideConfiguration().windowConfiguration.setInSplitHoverMode(true);
                scheduleListenerHoverStateChanged(true);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityResumed$7() {
        exitSplitHoverIfNeed(false);
    }

    public boolean showUpdateLaunchModeForHover(Task candidateTask) {
        TaskSnapshot snapshot;
        if (candidateTask == null || (snapshot = this.mService.mWindowManager.mTaskSnapshotController.getSnapshot(candidateTask.mTaskId, candidateTask.mUserId, false, false)) == null || !snapshot.isVivoSplitHoverSnapshot()) {
            return false;
        }
        return true;
    }

    void onExitHoverSplit() {
        if (!isInSplitHoverMode()) {
            reset();
        }
        Bundle data = new Bundle();
        data.putBoolean("hover", false);
        this.mSplitScreenManager.runInWMShell(118, data);
        VSlog.d(TAG, "onExitHoverSplit, mSplitHoverEnable " + this.mSplitHoverEnable + " mInDeviceHoverStatus " + this.mInDeviceHoverStatus);
        final Task mainStage = this.mSplitScreenManager.getMainStageTask();
        final Task sideStage = this.mSplitScreenManager.getSideStageTask();
        if (mainStage == null || sideStage == null) {
            return;
        }
        if (mainStage.hasChild()) {
            mainStage.forAllTasks(new Predicate() { // from class: com.android.server.wm.VivoSplitHoverController$$ExternalSyntheticLambda11
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoSplitHoverController.lambda$onExitHoverSplit$8(mainStage, (Task) obj);
                }
            });
        }
        if (sideStage.hasChild()) {
            sideStage.forAllTasks(new Predicate() { // from class: com.android.server.wm.VivoSplitHoverController$$ExternalSyntheticLambda12
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoSplitHoverController.lambda$onExitHoverSplit$9(sideStage, (Task) obj);
                }
            });
        }
        if (VivoMwUtils.IS_FLIP_DEVICE) {
            return;
        }
        if (this.mService.isSplitScreenModeActivated() && !isInSplitHoverMode() && this.mService.mWindowManager.isRotationFrozen()) {
            int currentRotation = this.mService.mWindowManager.getDefaultDisplayContentLocked().getRotation();
            if (currentRotation != 0) {
                this.mService.mWindowManager.freezeRotationWithReason(currentRotation, "dockedstack");
                VSlog.d(TAG, "onExitHoverSplit freezeRotation Rotation is " + currentRotation);
                return;
            }
            return;
        }
        if (!this.mInExitHoverWithAnimJust && !this.mService.mWindowManager.mPolicy.isKeyguardShowing()) {
            TaskDisplayArea taskDisplayArea = this.mService.mRootWindowContainer.getDefaultTaskDisplayArea();
            if (taskDisplayArea == null) {
                return;
            }
            WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mWindowManager.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    if (this.mService.mWindowManager.getDefaultDisplayContentLocked() != null && this.mService.mWindowManager.getDefaultDisplayContentLocked().getRotation() == this.mSuggestRotation) {
                        VSlog.i(TAG, "onExitHoverSplit: updateRotationUnchecked.");
                        this.mService.mWindowManager.getDefaultDisplayContentLocked().updateRotationUnchecked();
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }
    }

    static /* synthetic */ boolean lambda$onExitHoverSplit$8(Task mainStage, Task task) {
        if (task.getParent() != mainStage) {
            return false;
        }
        task.getRequestedOverrideConfiguration().windowConfiguration.setInSplitHoverMode(false);
        return false;
    }

    static /* synthetic */ boolean lambda$onExitHoverSplit$9(Task sideStage, Task task) {
        if (task.getParent() != sideStage) {
            return false;
        }
        task.getRequestedOverrideConfiguration().windowConfiguration.setInSplitHoverMode(false);
        return false;
    }

    public void onScreenStateChanged(boolean screenOn) {
        if (!screenOn) {
            reset();
            clearDeferEnterSplitHoverApp();
            this.mHoverVcodeHelper.onScreenOff();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dealHoverOnKeyguardStatechanged(boolean isKeyguardLocked) {
        VSlog.d(TAG, "onKeyguardunLocked, isKeyguardLocked = " + isKeyguardLocked);
        if (isKeyguardLocked) {
            setHoverPanelResumeState(false);
            Task mainStage = this.mSplitScreenManager.getMainStageTask();
            if (mainStage != null) {
                VSlog.d(TAG, " onKeyguardLocked, move mainstage to front");
                this.mSplitScreenManager.mAtmService.setFocusedTask(mainStage.mTaskId);
                return;
            }
            return;
        }
        if (this.mInDeviceHoverStatus) {
            this.mHoverVcodeHelper.onKeyguardUnlocked();
        }
        this.mSplitScreenManager.getBackgroundHandler().postDelayed(new Runnable() { // from class: com.android.server.wm.VivoSplitHoverController$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$dealHoverOnKeyguardStatechanged$10();
            }
        }, 800L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$dealHoverOnKeyguardStatechanged$10() {
        if (!this.mInDeviceHoverStatus) {
            VSlog.d(TAG, "exitVivoSplitHoverOnKeyguardUnlocked ");
            exitSplitHoverIfNeed(false);
        }
    }

    void finishForRequestedOrientationInHoverIfNeed(int orientation, ActivityRecord activity) {
        if (activity != null && activity == this.mHoverActivity && orientation == 1 && this.mConfig.isFinishRequestPortHoverActivity(activity.shortComponentName)) {
            activity.finishIfPossible("finish_for_hover", false);
        }
    }

    void dealParentChangedForHover(Task child, ConfigurationContainer oldParent) {
        if (child != null && oldParent != null && (oldParent instanceof Task)) {
            Task mainStage = this.mSplitScreenManager.getMainStageTask();
            Task sideStage = this.mSplitScreenManager.getSideStageTask();
            if (mainStage == null || sideStage == null) {
                return;
            }
            if (((Task) oldParent) == mainStage) {
                ActivityRecord ar = child.getTopActivity(false, false);
                if (ar != null && ar.getTask() != null) {
                    ar.getTask().getRequestedOverrideConfiguration().windowConfiguration.setInSplitHoverMode(false);
                }
            } else if (((Task) oldParent) == sideStage) {
                ActivityRecord ar2 = child.getTopMostActivity();
                VSlog.d(TAG, "dealParentChangedForHover,ar= " + ar2 + ", realActivity= " + child.realActivity);
                if ((ar2 != null && ar2.mIsSplitHoverControlPanel) || (ar2 == null && this.mSplitScreenManager.isSplitHoverPanelActivity(child.realActivity))) {
                    onExitHoverSplit();
                }
            }
            if (!mainStage.hasChild() && sideStage.hasChild() && isInSplitHoverModeInner()) {
                VSlog.d(TAG, "dealParentChangedForHover, finish hoverpanel for hoverAr is killed");
                ActivityRecord ar3 = getSplitSideStageTopActivity();
                if (ar3.mIsSplitHoverControlPanel) {
                    if ((ar3.isVisible() || ar3.isVisibleRequested()) && !ar3.isFinishing()) {
                        ar3.finishIfPossible("finish_hover_panel", false);
                        onExitHoverSplit();
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isFoldDevicePrimaryScreen() {
        boolean z = true;
        if (!VivoMwUtils.IS_FOLD_SCREEN_DEVICE) {
            return true;
        }
        if (this.mService.mWindowManager == null) {
            return false;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mWindowManager.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                DisplayContent dc = this.mService.mWindowManager.getDefaultDisplayContentLocked();
                if (!VivoMwUtils.HOVERMODE_FEATURE_ENABLED || dc == null || !dc.isDefaultDisplay || dc.isDefaultDisplaySecondScreen()) {
                    z = false;
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return z;
    }

    void addDeferEnterSplitHoverApp(Task topTask) {
        ActivityRecord topActivity = topTask.getTopNonFinishingActivity();
        if (topActivity == null) {
            VSlog.d(TAG, "can not get topActivity ");
        } else {
            this.mDeferEnterSplitHoverApp.add(this.mConfig.getConfigSwitchMapKey(topActivity.packageName, topActivity.mUserId));
            VSlog.d(TAG, "addDeferEnterSplitHoverApp " + topActivity.packageName);
        }
    }

    void clearDeferEnterSplitHoverApp() {
        this.mDeferEnterSplitHoverApp.clear();
    }

    boolean isDeferEnterSplitHoverApp(String packageName, int userId) {
        return this.mDeferEnterSplitHoverApp.contains(this.mConfig.getConfigSwitchMapKey(packageName, userId));
    }

    boolean canAppStartInSplitHover(String packageName, int userId) {
        return this.mSplitHoverEnable && this.mInDeviceHoverStatus && this.mConfig.isSupportSplitHover(packageName, userId) && !isDeferEnterSplitHoverApp(packageName, userId);
    }

    boolean canAppDirectEnterSplitHover(String packageName, int taskId, int userId) {
        DisplayContent dc = this.mService.mWindowManager.getDefaultDisplayContentLocked();
        if ((dc == null || dc.getRotation() == getRotationSuggestInHover()) && isFoldDevicePrimaryScreen()) {
            TaskSnapshot snapshot = this.mService.mWindowManager.mTaskSnapshotController.getSnapshot(taskId, userId, false, false);
            return ((snapshot != null && snapshot.isVivoSplitHoverSnapshot()) || isInSplitHoverMode()) && this.mSplitHoverEnable && this.mInDeviceHoverStatus && this.mConfig.isSupportSplitHover(packageName, userId) && !isDeferEnterSplitHoverApp(packageName, userId);
        }
        return false;
    }

    boolean isActivityVivoHoverEnabled(String packageName, String shortComponentName) {
        return this.mSplitHoverEnable && this.mConfig.isSupportSplitHover(packageName, 0) && !this.mConfig.isNotSuppoortHoverActivity(shortComponentName);
    }

    void trackForRequestDeviceFoldingFeature(String packageName, String shortComponentName) {
        HashMap<String, String> params = new HashMap<>();
        params.put("uuid", UUID.randomUUID().toString());
        params.put("app", packageName);
        params.put("activity_name", shortComponentName);
        params.put("type", isActivityVivoHoverEnabled(packageName, shortComponentName) ? "1" : "2");
        EventTransfer.getInstance().singleEvent("A330", "A330|10136", System.currentTimeMillis(), 0L, params);
    }

    void updateSplitHoverConfig(Bundle data) {
        VSlog.d(TAG, "updateSplitHoverConfig, data = " + data);
        if (data == null) {
            return;
        }
        synchronized (this.mConfig) {
            this.mConfig.updateSplitHoverConfig(data);
        }
    }

    class SplitHoverConfig {
        private static final String KET_USER_ID = "userId";
        private static final String KEY_OPTIONS = "opt";
        private static final String KEY_PACKAGE_LIST = "pkg_list";
        private static final int OPTIONS_LOAD = 1;
        private static final int OPTIONS_UPDATE_ENABLE = 2;
        private static final int OPTIONS_UPDATE_NOT_SUPPORT = 3;
        private static final String[] NOT_SUPPORT_HOVER_ACTIVITY = {"com.cmcc.cmvideo/com.cmcc.migusso.sdk.activity.QRCodeScanActivity"};
        private static final String[] FINISH_ACTIVITY_REQUEST_PORT = {"com.youku.phone/com.youku.ui.activity.DetailActivity", "com.cmcc.cmvideo/com.cmvideo.capability.mglivependant.palyerdetail.service.SingleTaskActivity", "com.cmcc.cmvideo/.playdetail.widget.PlayLiveActivity", "com.qiyi.video/org.qiyi.pluginlibrary.component.InstrActivityProxy1", "com.qiyi.video/org.qiyi.pluginlibrary.component.InstrActivityProxyBebind1"};
        private int mDoubleAppUserId = 999;
        private HashMap<String, Boolean> mConfigSwitchMap = new HashMap<>();
        private HashSet<String> mNotSupportHoverMap = new HashSet<>();

        SplitHoverConfig() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void updateSplitHoverConfig(Bundle data) {
            if (data == null) {
                return;
            }
            int opts = data.getInt(KEY_OPTIONS);
            if (opts == 1) {
                setAllConfigs(data);
            } else if (opts == 2) {
                updateConfigsEnable(data);
            } else if (opts == 3) {
                updateConfigsNotSupport(data);
            }
        }

        private void setAllConfigs(Bundle data) {
            int userId = data.getInt(KET_USER_ID, 0);
            if (userId != VivoSplitHoverController.this.mService.getCurrentUserId()) {
                VSlog.w(VivoSplitHoverController.TAG, "setAllConfigs no match user: " + userId + ", current: " + VivoSplitHoverController.this.mService.getCurrentUserId());
                return;
            }
            ArrayList<String> pkgsList = data.getStringArrayList(KEY_PACKAGE_LIST);
            this.mConfigSwitchMap.clear();
            int unEnableApp = 0;
            Iterator<String> it = pkgsList.iterator();
            while (it.hasNext()) {
                String pkg = it.next();
                boolean enable = data.getBoolean(pkg);
                if (!enable) {
                    unEnableApp++;
                }
                this.mConfigSwitchMap.put(pkg, Boolean.valueOf(enable));
            }
            VSlog.d(VivoSplitHoverController.TAG, "loadAllConfigs size=" + this.mConfigSwitchMap.size() + ",  unenables=" + unEnableApp);
        }

        private void updateConfigsEnable(Bundle data) {
            int userId = data.getInt(KET_USER_ID, -1);
            if (userId == -1 || userId != VivoSplitHoverController.this.mService.getCurrentUserId()) {
                VSlog.w(VivoSplitHoverController.TAG, "updateConfigsEnable no match user");
                return;
            }
            ArrayList<String> pkgsList = data.getStringArrayList(KEY_PACKAGE_LIST);
            if (pkgsList == null || pkgsList.isEmpty()) {
                return;
            }
            Iterator<String> it = pkgsList.iterator();
            while (it.hasNext()) {
                String pkg = it.next();
                boolean oldEnable = this.mConfigSwitchMap.getOrDefault(pkg, false).booleanValue();
                boolean enable = data.getBoolean(pkg, false);
                VSlog.d(VivoSplitHoverController.TAG, "updateConfigsEnable pkg=" + pkg + ", enable=" + enable + ", oldEnable=" + oldEnable);
                this.mConfigSwitchMap.put(pkg, Boolean.valueOf(enable));
            }
        }

        private void updateConfigsNotSupport(Bundle data) {
            ArrayList<String> pkgsList = data.getStringArrayList(KEY_PACKAGE_LIST);
            if (pkgsList == null || pkgsList.isEmpty()) {
                return;
            }
            this.mNotSupportHoverMap.clear();
            Iterator<String> it = pkgsList.iterator();
            while (it.hasNext()) {
                String pkg = it.next();
                VSlog.d(VivoSplitHoverController.TAG, "updateConfigsNotSupport pkg=" + pkg);
                this.mNotSupportHoverMap.add(pkg);
            }
        }

        boolean isSupportSplitHover(String packageName, int userId) {
            boolean supportSplitHover;
            if (packageName == null) {
                return false;
            }
            if (VivoMwUtils.IS_FOLD_SCREEN_DEVICE && isNotSuppoortHoverPkg(packageName)) {
                return false;
            }
            synchronized (this.mConfigSwitchMap) {
                String appKey = getConfigSwitchMapKey(packageName, userId);
                if (VivoMwUtils.IS_FLIP_DEVICE || this.mConfigSwitchMap.containsKey(appKey)) {
                    supportSplitHover = this.mConfigSwitchMap.getOrDefault(appKey, false).booleanValue();
                } else {
                    supportSplitHover = VivoSplitHoverController.this.mSplitScreenManager.isAppSupportVerticalSplitUnFold(packageName);
                }
                VSlog.i(VivoSplitHoverController.TAG, "isSupportSplitHover dual userId=" + this.mDoubleAppUserId + ", appKey=" + appKey + ", userId=" + userId + ", s=" + supportSplitHover + ", MapContains=" + this.mConfigSwitchMap.containsKey(appKey));
            }
            return supportSplitHover;
        }

        boolean isInSplitHoverAppList(String packageName, int userId) {
            boolean z = false;
            if (packageName == null) {
                return false;
            }
            if (VivoMwUtils.IS_FOLD_SCREEN_DEVICE && isNotSuppoortHoverPkg(packageName)) {
                return false;
            }
            synchronized (this.mConfigSwitchMap) {
                String appKey = getConfigSwitchMapKey(packageName, userId);
                if (this.mConfigSwitchMap.containsKey(appKey) || (VivoSplitHoverController.this.mSplitScreenManager.isAppSupportVerticalSplitUnFold(packageName) && VivoMwUtils.IS_FOLD_SCREEN_DEVICE)) {
                    z = true;
                }
            }
            return z;
        }

        boolean isNotSuppoortHoverPkg(String packageName) {
            boolean zContains;
            if (packageName == null) {
                return false;
            }
            synchronized (this.mNotSupportHoverMap) {
                zContains = this.mNotSupportHoverMap.contains(packageName);
            }
            return zContains;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public String getConfigSwitchMapKey(String packageName, int userId) {
            if (VivoSplitHoverController.SUPPORT_DOUBLE_APP_ENABLE && userId == this.mDoubleAppUserId) {
                return packageName + VivoWmsFoldUiUtil.COLON_SEPARATOR + 1;
            }
            return packageName + VivoWmsFoldUiUtil.COLON_SEPARATOR + 0;
        }

        void updateDoubleAppUserId(int doubleAppUserId) {
            this.mDoubleAppUserId = doubleAppUserId;
        }

        boolean isNotSuppoortHoverActivity(String activityName) {
            if (activityName == null) {
                return false;
            }
            return Arrays.asList(NOT_SUPPORT_HOVER_ACTIVITY).contains(activityName);
        }

        boolean isFinishRequestPortHoverActivity(String activityName) {
            if (activityName == null) {
                return false;
            }
            return Arrays.asList(FINISH_ACTIVITY_REQUEST_PORT).contains(activityName);
        }
    }

    public boolean tryExitHoverModeWhenAppRequested(int callingPid) {
        if (!isInSplitHoverMode() || this.mHoverActivity == null) {
            VSlog.w(TAG, "tryExit: not in hovermode:" + callingPid);
            return false;
        }
        if (this.mHoverActivity.getPid() != callingPid) {
            VSlog.w(TAG, "tryExit: you are not in hovermode:" + callingPid);
            return false;
        }
        this.mSplitScreenManager.getBackgroundHandler().postDelayed(new Runnable() { // from class: com.android.server.wm.VivoSplitHoverController$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$tryExitHoverModeWhenAppRequested$11();
            }
        }, 150L);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$tryExitHoverModeWhenAppRequested$11() {
        exitSplitHoverIfNeed(false);
    }

    private void scheduleListenerHoverVisibleChanged(final boolean visible) {
        this.mSplitScreenManager.getBackgroundHandler().post(new Runnable() { // from class: com.android.server.wm.VivoSplitHoverController$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$scheduleListenerHoverVisibleChanged$12(visible);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: dispatchListenerHoverVisibleChanged, reason: merged with bridge method [inline-methods] */
    public void lambda$scheduleListenerHoverVisibleChanged$12(boolean visible) {
        int numListeners;
        VSlog.d(TAG, "dispatchListenerHoverModeVisibleChanged start: visible = " + visible);
        synchronized (this) {
            numListeners = this.mListeners.size();
            this.mTempListeners.clear();
            for (int i = 0; i < numListeners; i++) {
                this.mTempListeners.add(this.mListeners.valueAt(i));
            }
        }
        for (int i2 = 0; i2 < numListeners; i2++) {
            this.mTempListeners.get(i2).notifyVisibleChangedAsync(visible);
        }
        this.mTempListeners.clear();
        VSlog.d(TAG, "dispatchListenerHoverModeVisibleChanged end: visible = " + visible);
    }

    private void scheduleListenerHoverStateChanged(final boolean hover) {
        this.mSplitScreenManager.getBackgroundHandler().post(new Runnable() { // from class: com.android.server.wm.VivoSplitHoverController$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$scheduleListenerHoverStateChanged$13(hover);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: dispatchListenerHoverStateChanged, reason: merged with bridge method [inline-methods] */
    public void lambda$scheduleListenerHoverStateChanged$13(boolean hover) {
        int numListeners;
        VSlog.d(TAG, "dispatchListenerHoverStateChanged start: hover = " + hover);
        String packageName = null;
        String activityName = null;
        if (this.mHoverActivity != null && this.mHoverActivity.mActivityComponent != null) {
            packageName = this.mHoverActivity.mActivityComponent.getPackageName();
            activityName = this.mHoverActivity.mActivityComponent.getClassName();
        }
        synchronized (this) {
            numListeners = this.mListeners.size();
            this.mTempListeners.clear();
            for (int i = 0; i < numListeners; i++) {
                this.mTempListeners.add(this.mListeners.valueAt(i));
            }
        }
        for (int i2 = 0; i2 < numListeners; i2++) {
            this.mTempListeners.get(i2).notifyStateChangedAsync(hover, packageName, activityName);
        }
        this.mTempListeners.clear();
        VSlog.d(TAG, "dispatchListenerHoverStateChanged end: hover = " + hover);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerListenerInternal(IVivoHoverModeListener l, int callingPid) throws RemoteException {
        RemoteListener record = new RemoteListener(l, callingPid);
        try {
            IBinder binder = l.asBinder();
            binder.linkToDeath(record, 0);
            this.mListeners.put(callingPid, record);
        } catch (RemoteException ex) {
            throw new RuntimeException(ex);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onListenerDied(RemoteListener listener) {
        synchronized (this) {
            this.mListeners.remove(listener.pid);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    final class InnerService extends IVivoAppHoverModeManager.Stub {
        private InnerService() {
        }

        public void registerListener(final IVivoHoverModeListener listener) {
            final int callingPid = Binder.getCallingPid();
            if (listener == null) {
                throw new IllegalArgumentException("listener must not be null");
            }
            if (VivoSplitHoverController.this.mListeners.get(callingPid) != null) {
                throw new SecurityException("The calling process has already registered an IVivoHoverModeListener.");
            }
            VSlog.d(VivoSplitHoverController.TAG, "registerListener listener for pid " + callingPid);
            Handler handler = VivoSplitHoverController.this.mService.mWindowManager != null ? VivoSplitHoverController.this.mService.mWindowManager.getHandler() : null;
            if (handler != null) {
                handler.post(new Runnable() { // from class: com.android.server.wm.VivoSplitHoverController$InnerService$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() throws RemoteException {
                        this.f$0.lambda$registerListener$0(listener, callingPid);
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$registerListener$0(IVivoHoverModeListener listener, int callingPid) throws RemoteException {
            VivoSplitHoverController.this.registerListenerInternal(listener, callingPid);
        }

        public boolean isVisible() {
            int callingPid = Binder.getCallingPid();
            boolean visible = VivoSplitHoverController.this.isInSplitHoverMode();
            VSlog.d(VivoSplitHoverController.TAG, "isShowingHoverMode, from = " + callingPid + ", isVisible = " + visible);
            return visible;
        }

        public boolean exit() {
            int callingPid = Binder.getCallingPid();
            VSlog.d(VivoSplitHoverController.TAG, "try exit, from = " + callingPid);
            return VivoSplitHoverController.this.tryExitHoverModeWhenAppRequested(callingPid);
        }
    }

    private final class RemoteListener implements IBinder.DeathRecipient {
        private final IVivoHoverModeListener listener;
        public final int pid;

        public RemoteListener(IVivoHoverModeListener listener, int pid) {
            this.listener = listener;
            this.pid = pid;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            VSlog.d(VivoSplitHoverController.TAG, "Hover Mode listener for pid " + this.pid + " died.");
            VivoSplitHoverController.this.onListenerDied(this);
        }

        public void notifyVisibleChangedAsync(boolean visible) {
            if (this.listener == null) {
                VSlog.w(VivoSplitHoverController.TAG, "notifyVisibleChangedAsync denied/invalid listener");
                return;
            }
            try {
                this.listener.onGlobalVisibleChanged(visible);
            } catch (RemoteException ex) {
                VSlog.e(VivoSplitHoverController.TAG, "Failed to notify process " + this.pid + " hover visible changed, assuming it died.", ex);
                binderDied();
            }
        }

        public void notifyStateChangedAsync(boolean hover, String packageName, String activityName) {
            if (this.listener == null) {
                VSlog.w(VivoSplitHoverController.TAG, "notifyStateChangedAsync denied/invalid listener");
                return;
            }
            try {
                this.listener.onStateChanged(hover, packageName, activityName);
            } catch (RemoteException ex) {
                VSlog.e(VivoSplitHoverController.TAG, "Failed to notify process " + this.pid + " hover mode changed, assuming it died.", ex);
                binderDied();
            }
        }
    }

    class HoverVcodeHelper {
        private int mLastFoldAngleLevel;
        private long mLastRecordTime;
        private String packageName;
        private long startTime;
        private String quitWay = null;
        private String inWay = null;
        private String startFoldAngle = null;
        private long[] angleInfo = new long[15];
        private boolean mInRecord = false;
        private String startFoldTime = null;
        private String endFoldTime = null;
        private String durationFoldTime = null;
        private String startHoverFoldAngle = null;
        private String startFoldApp = null;
        private String endFoldApp = null;
        private String appInfo = null;
        private String exitReason = null;
        private String enterReason = null;
        private boolean hasHover = false;

        HoverVcodeHelper() {
            initVcodeAppSettings();
            initVcodeHoverSettings();
        }

        private void initVcodeAppSettings() {
            this.startTime = System.currentTimeMillis();
            this.inWay = "1";
            this.quitWay = "1";
            Arrays.fill(this.angleInfo, 0L);
            this.mInRecord = false;
        }

        public void setEnterHoverData(boolean isFold) {
            this.mInRecord = true;
            this.startTime = System.currentTimeMillis();
            if (VivoSplitHoverController.this.mHoverActivity != null) {
                this.packageName = VivoSplitHoverController.this.mHoverActivity.packageName;
            }
            if (isFold) {
                this.inWay = "2";
            }
            int angle = VivoHoverStateManager.getInstance().getFoldAngle();
            this.mLastFoldAngleLevel = angle / 10;
            this.mLastRecordTime = this.startTime;
            this.startFoldAngle = String.valueOf(angle);
        }

        public void dealFoldAngleForVcode(int angle) {
            int level;
            if (!this.mInRecord || (level = angle / 10) == this.mLastFoldAngleLevel) {
                return;
            }
            if (this.mLastFoldAngleLevel < 15) {
                long[] jArr = this.angleInfo;
                int i = this.mLastFoldAngleLevel;
                jArr[i] = jArr[i] + (System.currentTimeMillis() - this.mLastRecordTime);
            }
            this.mLastRecordTime = System.currentTimeMillis();
            this.mLastFoldAngleLevel = level;
        }

        public void reportAppVcodeData() {
            String duringTime = String.valueOf(System.currentTimeMillis() - this.startTime);
            if (this.packageName == null && VivoSplitHoverController.this.mHoverActivity != null) {
                this.packageName = VivoSplitHoverController.this.mHoverActivity.packageName;
            }
            updateAppinfo(this.packageName, duringTime);
            if (this.mLastFoldAngleLevel < 15) {
                long[] jArr = this.angleInfo;
                int i = this.mLastFoldAngleLevel;
                jArr[i] = jArr[i] + (System.currentTimeMillis() - this.mLastRecordTime);
            }
            String info = "";
            for (int i2 = 2; i2 < 15; i2++) {
                if (this.angleInfo[i2] > 0) {
                    info = info + String.valueOf(i2 * 10) + "_" + String.valueOf(this.angleInfo[i2]) + VivoWmsFoldUiUtil.COMMA_SEPARATOR;
                }
            }
            HashMap<String, String> params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            params.put("quit_way", this.quitWay);
            params.put("app", this.packageName);
            params.put("duration", duringTime);
            params.put("in_angle", this.startFoldAngle);
            params.put("in_way", this.inWay);
            params.put("angle_info", info);
            EventTransfer.getInstance().singleEvent("A330", "A330|10130", System.currentTimeMillis(), 0L, params);
            initVcodeAppSettings();
        }

        private void initVcodeHoverSettings() {
            this.hasHover = false;
            this.startFoldTime = String.valueOf(System.currentTimeMillis());
            this.endFoldTime = String.valueOf(System.currentTimeMillis());
            this.durationFoldTime = "0";
            this.startHoverFoldAngle = String.valueOf(VivoHoverStateManager.getInstance().getFoldAngle());
            this.startFoldApp = VivoMwUtils.IS_OVERSEAS ? "com.android.launcher3_0" : "com.bbk.launcher2_0";
            this.endFoldApp = VivoMwUtils.IS_OVERSEAS ? "com.android.launcher3_0" : "com.bbk.launcher2_0";
            this.appInfo = "{\"app_info\":\"";
            this.exitReason = "1";
            this.enterReason = VivoSplitHoverController.this.isFoldDevicePrimaryScreen() ? "3" : "2";
        }

        private void updateAppinfo(String packageName, String time) {
            if (this.appInfo == "{\"app_info\":\"") {
                this.appInfo += "{\"app\":\"" + packageName + "\",\"time\":\"" + time + "\"}";
            } else {
                this.appInfo += ",{\"app\":\"" + packageName + "\",\"time\":\"" + time + "\"}";
            }
        }

        public void onHoverStateChanged(boolean hover) throws NumberFormatException {
            Task topTask;
            ActivityRecord ar;
            Task topTask2;
            ActivityRecord ar2;
            if (hover) {
                this.hasHover = true;
                this.startFoldTime = String.valueOf(System.currentTimeMillis());
                this.startHoverFoldAngle = String.valueOf(VivoHoverStateManager.getInstance().getFoldAngle());
                if (VivoSplitHoverController.this.mHoverActivity != null) {
                    this.startFoldApp = VivoSplitHoverController.this.mHoverActivity.packageName + "_1";
                    return;
                }
                TaskDisplayArea displayArea = VivoSplitHoverController.this.mService.mRootWindowContainer.getDefaultTaskDisplayArea();
                if (displayArea != null && (topTask2 = displayArea.getTask(new Predicate() { // from class: com.android.server.wm.VivoSplitHoverController$HoverVcodeHelper$$ExternalSyntheticLambda0
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return VivoSplitHoverController.HoverVcodeHelper.lambda$onHoverStateChanged$0((Task) obj);
                    }
                })) != null && topTask2.isVisible() && (ar2 = topTask2.getTopMostActivity()) != null) {
                    if (!VivoSplitHoverController.this.mConfig.isInSplitHoverAppList(ar2.packageName, ar2.mUserId)) {
                        this.startFoldApp = ar2.packageName + "_0";
                        return;
                    } else {
                        this.startFoldApp = ar2.packageName + "_1";
                        return;
                    }
                }
                return;
            }
            this.endFoldTime = String.valueOf(System.currentTimeMillis());
            long startTime = Long.parseLong(this.startFoldTime);
            this.durationFoldTime = String.valueOf(System.currentTimeMillis() - startTime);
            if (VivoSplitHoverController.this.mHoverActivity != null) {
                this.endFoldApp = VivoSplitHoverController.this.mHoverActivity.packageName + "_1";
            } else {
                TaskDisplayArea displayArea2 = VivoSplitHoverController.this.mService.mRootWindowContainer.getDefaultTaskDisplayArea();
                if (displayArea2 != null && (topTask = displayArea2.getTask(new Predicate() { // from class: com.android.server.wm.VivoSplitHoverController$HoverVcodeHelper$$ExternalSyntheticLambda1
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return VivoSplitHoverController.HoverVcodeHelper.lambda$onHoverStateChanged$1((Task) obj);
                    }
                })) != null && topTask.isVisible() && (ar = topTask.getTopMostActivity()) != null) {
                    if (!VivoSplitHoverController.this.mConfig.isInSplitHoverAppList(ar.packageName, ar.mUserId)) {
                        this.endFoldApp = ar.packageName + "_0";
                    } else {
                        this.endFoldApp = ar.packageName + "_1";
                    }
                }
            }
            if (VivoHoverStateManager.getInstance().getFoldAngle() > 150) {
                this.exitReason = "1";
            } else {
                this.exitReason = "0";
            }
            reportHoverVcodeData();
        }

        static /* synthetic */ boolean lambda$onHoverStateChanged$0(Task task) {
            return task.isRootTask() && (task.getWindowingMode() == 1 || task.getWindowingMode() == 86 || task.getWindowingMode() == 6);
        }

        static /* synthetic */ boolean lambda$onHoverStateChanged$1(Task task) {
            return task.isRootTask() && (task.getWindowingMode() == 1 || task.getWindowingMode() == 86 || task.getWindowingMode() == 6);
        }

        public void onScreenOff() throws NumberFormatException {
            this.exitReason = "2";
            this.endFoldTime = String.valueOf(System.currentTimeMillis());
            long startTime = Long.parseLong(this.startFoldTime);
            this.durationFoldTime = String.valueOf(System.currentTimeMillis() - startTime);
            reportHoverVcodeData();
        }

        public void onDisplayChanged() throws NumberFormatException {
            this.exitReason = "0";
            this.endFoldTime = String.valueOf(System.currentTimeMillis());
            long startTime = Long.parseLong(this.startFoldTime);
            this.durationFoldTime = String.valueOf(System.currentTimeMillis() - startTime);
            reportHoverVcodeData();
        }

        public void onKeyguardUnlocked() {
            this.hasHover = true;
            this.startFoldTime = String.valueOf(System.currentTimeMillis());
            this.startHoverFoldAngle = String.valueOf(VivoHoverStateManager.getInstance().getFoldAngle());
            this.enterReason = "1";
        }

        public void ensureStartAngleCorrect(int angle, boolean enable) {
            if (this.startHoverFoldAngle == null || this.startHoverFoldAngle.equals("-1")) {
                this.startHoverFoldAngle = String.valueOf(angle);
                if (enable && !"2".equals(this.enterReason)) {
                    this.enterReason = "1";
                }
            }
        }

        private void reportHoverVcodeData() {
            if (!this.hasHover) {
                return;
            }
            this.appInfo += "\"}";
            HashMap<String, String> params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            params.put(DataReportNova.REPORT_APP_START_TIME_KEY, this.startFoldTime);
            params.put(DataReportNova.REPORT_APP_END_TIME_KEY, this.endFoldTime);
            params.put("s_app", this.startFoldApp);
            params.put("e_app", this.endFoldApp);
            params.put("app_info", this.appInfo);
            params.put("angle", this.startHoverFoldAngle);
            params.put("exit", this.exitReason);
            params.put("enter", this.enterReason);
            params.put("duration", this.durationFoldTime);
            EventTransfer.getInstance().singleEvent("F773", "F773|10001", System.currentTimeMillis(), 0L, params);
            initVcodeHoverSettings();
        }
    }
}
