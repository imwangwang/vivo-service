package com.android.server.wm;

import android.R;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Rect;
import android.graphics.Region;
import android.os.FtBuild;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.Trace;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import android.view.DisplayInfo;
import android.view.IRotationWatcher;
import android.view.InsetsState;
import android.view.RemoteAnimationTarget;
import android.view.SurfaceControl;
import android.view.WindowInsets;
import android.view.blur.IVivoBlurRender;
import android.window.WindowContainerTransaction;
import com.android.server.FgThread;
import com.android.server.LocalServices;
import com.android.server.am.AmsConfigManager;
import com.android.server.inputmethod.InputMethodManagerInternal;
import com.android.server.policy.IVivoRatioControllerUtils;
import com.android.server.wm.ActivityRecord;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.nps.statistics.DisplayRotationExceptionInfo;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoDisplayContentImpl implements IVivoDisplayContent {
    public static final boolean FOLDABLE = "foldable".equals(FtDeviceInfo.getDeviceType());
    static final String TAG = "VivoDisplayContentImpl";
    BarAnimController mBarAnimController;
    private boolean mChangingToSecond;
    private DisplayContent mDisplayContent;
    private int mFoldState;
    private boolean mIsRotating;
    private boolean mLastImeShowing;
    private boolean mLastKeepScreenOnAfterFold;
    private int mRotatingSyncId;
    private String mRotationChanged;
    private long mRotationPendingStartTime;
    private SnapshotWindow mSnapshotWin;
    VivoFloatWindowManager mVivoFloatWindowManager;
    private WindowManagerService mWmService;
    private boolean tryResetingRotataion;
    private int mLastImeHeight = 0;
    private ActivityRecord mUpdateOrientationToken = null;
    private boolean mWpClientForcedInvisible = false;
    private final int[] mActivityTransitionMwMode = {0, 0};
    final Runnable mOnePixelActivityCheckRunnable = new Runnable() { // from class: com.android.server.wm.VivoDisplayContentImpl.1
        @Override // java.lang.Runnable
        public void run() {
            WindowManagerGlobalLock windowManagerGlobalLock = VivoDisplayContentImpl.this.mWmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    if (!AmsConfigManager.getInstance().isActivityOptEnabled()) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                    if (VivoDisplayContentImpl.this.mDisplayContent.mCurrentFocus == null) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                    ActivityRecord ar = VivoDisplayContentImpl.this.mDisplayContent.mCurrentFocus.getActivityRecord();
                    if (ar != null && "zmsoft.rest.phone".equals(ar.info.packageName)) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                    if (ar != null && (ar.info.applicationInfo.flags & 129) != 0 && !"com.microsoft.appmanager".equals(ar.info.packageName)) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                    try {
                        if (VivoDisplayContentImpl.this.mDisplayContent.mCurrentFocus.isVisible() && VivoDisplayContentImpl.this.mDisplayContent.mCurrentFocus.mViewVisibility == 0 && VivoDisplayContentImpl.this.mDisplayContent.mCurrentFocus.mAttrs.type == 1 && VivoDisplayContentImpl.this.mDisplayContent.mCurrentFocus.mRequestedHeight >= 0 && VivoDisplayContentImpl.this.mDisplayContent.mCurrentFocus.mRequestedHeight <= 1 && VivoDisplayContentImpl.this.mDisplayContent.mCurrentFocus.mRequestedWidth >= 0 && VivoDisplayContentImpl.this.mDisplayContent.mCurrentFocus.mRequestedWidth <= 1 && VivoDisplayContentImpl.this.mDisplayContent.mCurrentFocus.isFocused() && ar != null && ar == VivoDisplayContentImpl.this.mDisplayContent.mAtmService.mTopActivityRecord) {
                            VSlog.d(VivoDisplayContentImpl.TAG, "finish OnePixelActivity on top:" + ar);
                            VivoDisplayContentImpl.this.mWmService.mActivityManager.finishActivity(ar.getActivityToken(), 0, (Intent) null, 0);
                        }
                    } catch (Exception e) {
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        }
    };
    private DisplayInfo mLastInitDisplayInfo = new DisplayInfo();
    private final Runnable mClearRotationInformAction = new Runnable() { // from class: com.android.server.wm.VivoDisplayContentImpl$$ExternalSyntheticLambda0
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.clearRotationInform();
        }
    };
    private boolean mLastWindowShowWithUseCamera = false;
    private boolean mLastWallpaperValid = false;
    private SurfaceControl mLastWallPaperSurface = null;
    private final Rect mLastWallpaperFrame = new Rect();
    private final Rect mOutWallpaperFrame = new Rect();

    public VivoDisplayContentImpl(DisplayContent displayContent, WindowManagerService wmService) {
        this.mDisplayContent = displayContent;
        this.mWmService = wmService;
    }

    public void init() {
        if (this.mDisplayContent.isDefaultDisplay && FtFeature.isFeatureSupport("vivo.software.baranim")) {
            String osName = FtBuild.getOsName();
            float romVersion = FtBuild.getRomVersion();
            if (romVersion >= 12.0f || ("vos".equals(osName) && romVersion >= 3.0f)) {
                this.mBarAnimController = new BarAnimController(this.mDisplayContent);
            }
        }
        this.mVivoFloatWindowManager = VivoFloatWindowManager.getInstance();
    }

    public void unRegisterContentDetection() {
        DisplayPolicy displayPolicy = this.mDisplayContent.getDisplayPolicy();
        if (displayPolicy != null) {
            displayPolicy.unRegisterContentDetection();
        }
    }

    public int getFoldState() {
        return this.mFoldState;
    }

    public void vivoOnWindowFocusChanged(int displayId, WindowState oldFocus, WindowState newFocus) {
        if (this.mWmService != null) {
            this.mWmService.vivoOnWindowFocusChanged(displayId, oldFocus, newFocus);
        }
    }

    public boolean skipStartFreezingDisplay() {
        if (this.mSnapshotWin == null) {
            this.mSnapshotWin = SnapshotWindow.getInstance(this.mWmService.mContext);
        }
        return this.mSnapshotWin != null && this.mSnapshotWin.skipStartFreezingDisplay();
    }

    public boolean isFingerprintUnlock() {
        SnapshotWindow snapshotWindow = SnapshotWindow.getInstance(this.mWmService.mContext);
        return snapshotWindow != null && snapshotWindow.isFingerprintUnlock();
    }

    public boolean findFocusedWindowInFreeform(ActivityRecord activityRecord, ActivityRecord focusApp) {
        if (this.mWmService.isVivoFreeformValid() && this.mWmService.isInVivoFreeform() && activityRecord != null && focusApp != activityRecord && activityRecord.inVivoFreeformWindowingMode()) {
            return true;
        }
        return false;
    }

    public ActivityRecord getUpdateOrientationToken() {
        return this.mUpdateOrientationToken;
    }

    public void setUpdateOrientationToken(ActivityRecord activityRecord) {
        this.mUpdateOrientationToken = activityRecord;
    }

    public void unRegisterSogouImeObserver() {
        DisplayPolicy displayPolicy = this.mDisplayContent.getDisplayPolicy();
        if (displayPolicy != null) {
            displayPolicy.unRegisterSogouImeObserver();
        }
    }

    public void hideInputMethodForVivoFreeformIfNeed(boolean forceHide) {
        if (this.mWmService.isVivoFreeformValid() && this.mWmService.isInVivoFreeform() && this.mDisplayContent.mCurrentFocus != null && this.mDisplayContent.mCurrentFocus.inVivoFreeformWindowingMode() && this.mDisplayContent.getImeTarget(0) != null && this.mDisplayContent.mInputMethodWindow != null && this.mDisplayContent.mInputMethodWindow.isVisible() && this.mDisplayContent.getImeTarget(0).getWindow().inVivoFreeformWindowingMode()) {
            if (this.mDisplayContent.mCurrentFocus != this.mDisplayContent.getImeTarget(0).getWindow() || this.mWmService.isEnteringFreeform() || forceHide) {
                VSlog.d(TAG, "hideInputMethodForVivoFreeformIfNeed");
                InputMethodManagerInternal inputMethodManagerInternal = (InputMethodManagerInternal) LocalServices.getService(InputMethodManagerInternal.class);
                if (inputMethodManagerInternal != null) {
                    inputMethodManagerInternal.hideAllInputMethods(12, this.mDisplayContent.mDisplayId);
                }
            }
        }
    }

    public void adjustFreeformTaskForIme(boolean imeVisible, int imeHeight, WindowState imeWin) throws Resources.NotFoundException {
        WindowState imeTarget;
        boolean imeVisible2;
        int imeHeight2;
        Task freeformTask;
        TransitionController transitionController = this.mWmService.mAtmService.getTransitionController();
        Transition collectingTransition = transitionController.getCollectingTransition();
        if (collectingTransition != null && collectingTransition.mType == 1507) {
            VSlog.d(TAG, "in freeform slide show, ignore adjust ime.");
            return;
        }
        InputTarget imeInputTarget = this.mDisplayContent.getImeInputTarget();
        WindowState mFocusedWindow = null;
        if (imeInputTarget == null || imeInputTarget.getWindowState() == null) {
            imeTarget = null;
        } else {
            imeTarget = imeInputTarget.getWindowState();
        }
        if (imeWin != null && imeWin.mViewVisibility == 8) {
            imeVisible2 = false;
            imeHeight2 = 0;
        } else {
            imeVisible2 = imeVisible;
            imeHeight2 = imeHeight;
        }
        if (imeWin != null && !imeWin.mIsSecImeWindow) {
            imeVisible2 |= this.mDisplayContent.getInsetsStateController().getImeSourceProvider().isImeShowing();
        }
        boolean imeShowing = imeVisible2 && imeHeight2 > 0;
        int imeHeight3 = imeShowing ? imeHeight2 : 0;
        if (imeShowing == this.mLastImeShowing && imeHeight3 == this.mLastImeHeight) {
            return;
        }
        this.mLastImeShowing = imeShowing;
        boolean imeHeightChanged = false;
        if (this.mLastImeHeight != imeHeight3) {
            this.mLastImeHeight = imeHeight3;
            imeHeightChanged = true;
        }
        if (this.mDisplayContent.mFocusedApp != null) {
            mFocusedWindow = this.mDisplayContent.mFocusedApp.findMainWindow();
        }
        boolean isUnFoldState = VivoFreeformUtils.isFoldDev() && !"local:secondary".equals(this.mDisplayContent.getDisplay().getUniqueId());
        boolean isPadDevice = VivoFreeformUtils.sIsPadDevice;
        VSlog.d(TAG, "adjustFreeformTaskForIme " + imeVisible2 + "  " + imeHeight3 + "  " + isUnFoldState + "   " + imeTarget + "   " + mFocusedWindow);
        if (this.mWmService.isVivoFreeformValid() && this.mWmService.isInVivoFreeform() && (this.mDisplayContent.getRotation() == 0 || this.mDisplayContent.getRotation() == 2 || isUnFoldState || isPadDevice)) {
            if (imeVisible2 && imeTarget != null && imeTarget.getTask() != null && imeTarget.getTask().inVivoFreeformWindowingMode() && (mFocusedWindow == imeTarget || (mFocusedWindow != null && mFocusedWindow.getRootTask() == imeTarget.getRootTask()))) {
                resizeFreeformTaskForImeVisible(imeHeight3, imeHeightChanged, imeTarget.getTask());
                return;
            } else {
                resizeFreeformTaskBackForIme();
                return;
            }
        }
        if (this.mWmService.isVivoFreeformValid() && this.mWmService.isInVivoFreeform() && !isUnFoldState && (freeformTask = this.mWmService.mRoot.getTopVivoFreeformTask()) != null) {
            freeformTask.setFreeformTaskMoveForIme(false);
        }
    }

    private void resizeFreeformTaskForImeVisible(int imeHeight, boolean imeHeightChanged, Task task) throws Resources.NotFoundException {
        InsetsState state;
        if (imeHeight > 0) {
            if ((!task.isFreeformTaskMoveForIme() || imeHeightChanged) && task.getFreeformPositionForIme() != null) {
                Rect tmpRect = new Rect();
                if (task.getFreeformPositionForIme().isEmpty() && !task.isFreeformTaskMoveForIme()) {
                    task.getBounds(task.getFreeformPositionForIme());
                }
                tmpRect.set(task.getFreeformPositionForIme());
                int scaleBottom = tmpRect.top + ((int) (tmpRect.height() * task.getDisplayArea().getVivoFreeformTaskScale(task)));
                if (this.mDisplayContent.getInsetsStateController() == null || (state = this.mDisplayContent.getInsetsStateController().getRawInsetsState()) == null) {
                    return;
                }
                Rect dockFrame = this.mWmService.mTmpRect;
                dockFrame.set(state.getDisplayFrame());
                dockFrame.inset(state.calculateInsets(dockFrame, WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout(), false));
                int dockHeight = dockFrame.height();
                if (scaleBottom <= dockHeight - imeHeight) {
                    if (!task.getFreeformPositionForIme().isEmpty()) {
                        task.getFreeformPositionForIme().setEmpty();
                    }
                    if (task.isFreeformTaskMoveForIme()) {
                        task.setFreeformTaskMoveForIme(false);
                        return;
                    }
                    return;
                }
                int marginWithIME = WindowManagerService.dipToPixel(4, this.mDisplayContent.getDisplayMetrics());
                int statusBarHeight = 0;
                WindowState statusBarWindow = null;
                DisplayPolicy displayPolicy = this.mDisplayContent != null ? this.mDisplayContent.getDisplayPolicy() : null;
                if (displayPolicy != null && displayPolicy.hasStatusBar()) {
                    statusBarWindow = displayPolicy.getStatusBar();
                }
                if (statusBarWindow != null && statusBarWindow.isVisibleNow()) {
                    statusBarHeight = this.mWmService.mContext.getResources().getDimensionPixelSize(R.dimen.text_size_body_2_material);
                }
                int offsetY = (Math.round(dockHeight - imeHeight) - scaleBottom) - marginWithIME;
                int offsetTop = tmpRect.top + offsetY;
                if (tmpRect.top + offsetY < statusBarHeight) {
                    offsetY = (offsetY + statusBarHeight) - offsetTop;
                }
                tmpRect.offset(0, offsetY);
                if (tmpRect.isEmpty()) {
                    return;
                }
                VSlog.d(TAG, "resizeFreeformTaskForImeVisible send resize task message task:" + task.mTaskId);
                this.mWmService.getHandler().removeMessages(105);
                this.mWmService.getHandler().obtainMessage(105, task.mTaskId, 0, tmpRect).sendToTarget();
            }
        }
    }

    private void resizeFreeformTaskBackForIme() {
        List<Task> visibleFreeformTasks = this.mDisplayContent.getDefaultTaskDisplayArea().getVisibleFreeformTasks();
        if (visibleFreeformTasks == null || visibleFreeformTasks.size() <= 0) {
            VSlog.d(TAG, "resizeFreeformTaskBackForIme visibleFreeformTasks == null");
            Task candidate = this.mDisplayContent.getDefaultTaskDisplayArea().getTopVivoFreeformRootTask();
            if (candidate == null || !candidate.isVisible()) {
                if (candidate != null && candidate.isFreeformTaskMoveForIme()) {
                    visibleFreeformTasks.add(candidate);
                } else {
                    return;
                }
            }
            boolean visible = candidate.forAllActivities(new Predicate() { // from class: com.android.server.wm.VivoDisplayContentImpl$$ExternalSyntheticLambda1
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoDisplayContentImpl.lambda$resizeFreeformTaskBackForIme$0((ActivityRecord) obj);
                }
            });
            if (visible) {
                visibleFreeformTasks = Collections.singletonList(candidate);
            }
        }
        for (int i = 0; i < visibleFreeformTasks.size(); i++) {
            Task freeformTopTask = visibleFreeformTasks.get(i);
            if (freeformTopTask != null && freeformTopTask.isFreeformTaskMoveForIme() && freeformTopTask.getFreeformPositionForIme() != null && !freeformTopTask.getFreeformPositionForIme().isEmpty() && !this.mWmService.isStartingRecentBreakAdjust()) {
                if (this.mDisplayContent.mFocusedApp != null && this.mDisplayContent.mFocusedApp.getTask() != null) {
                    Rect newFreeformPosition = new Rect();
                    freeformTopTask.getBounds(newFreeformPosition);
                    int width = newFreeformPosition.width();
                    int height = newFreeformPosition.height();
                    if (WindowManagerDebugConfig.DEBUG_INPUT_METHOD) {
                        VSlog.i(TAG, "adjustForImeIfNeeded newFreeformPosition = " + newFreeformPosition + " mService.mFreeformPosition = " + freeformTopTask.getFreeformPositionForIme());
                    }
                    if (width != freeformTopTask.getFreeformPositionForIme().width() || height != freeformTopTask.getFreeformPositionForIme().height()) {
                        freeformTopTask.getFreeformPositionForIme().right = freeformTopTask.getFreeformPositionForIme().left + width;
                        freeformTopTask.getFreeformPositionForIme().bottom = freeformTopTask.getFreeformPositionForIme().top + height;
                    }
                }
                VSlog.d(TAG, "resizeFreeformTaskBackForIme send resize task message task:" + freeformTopTask.mTaskId);
                this.mWmService.getHandler().removeMessages(105);
                this.mWmService.getHandler().obtainMessage(105, freeformTopTask.mTaskId, 1, freeformTopTask.getFreeformPositionForIme()).sendToTarget();
            }
        }
    }

    static /* synthetic */ boolean lambda$resizeFreeformTaskBackForIme$0(ActivityRecord r) {
        return !r.finishing && r.mVisibleRequested && r.getState() == ActivityRecord.State.RESUMED && r.findMainWindow(false) != null;
    }

    public boolean adjustDragBoundsForIme(Task task, Rect windowDragBounds) {
        WindowState imeWin;
        InsetsState state;
        DisplayContent displayContent = task.getDisplayContent();
        if (displayContent != null && (imeWin = displayContent.mInputMethodWindow) != null && imeWin.isVisible() && task.inVivoFreeformWindowingMode()) {
            int imeHeight = displayContent.getInputMethodWindowVisibleHeight();
            int scaleBottom = windowDragBounds.top + ((int) (windowDragBounds.height() * task.getDisplayArea().getVivoFreeformTaskScale(task)));
            if (displayContent.getInsetsStateController() == null || (state = displayContent.getInsetsStateController().getRawInsetsState()) == null) {
                return false;
            }
            Rect dockFrame = this.mWmService.mTmpRect;
            dockFrame.set(state.getDisplayFrame());
            dockFrame.inset(state.calculateInsets(dockFrame, WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout(), false));
            int dockHeight = dockFrame.height();
            if (scaleBottom > dockHeight - imeHeight) {
                int marginWithIME = WindowManagerService.dipToPixel(4, this.mDisplayContent.getDisplayMetrics());
                windowDragBounds.offset(0, (Math.round(dockHeight - imeHeight) - scaleBottom) - marginWithIME);
                return true;
            }
        }
        return false;
    }

    public void notifyRecentsAnimationStatusForVivoFreeform(boolean start, int reorderMode, boolean forRemote, boolean finishedBySideBack) {
        if (!start && !finishedBySideBack && reorderMode != 2) {
            String callerPkgName = this.mDisplayContent.mAtmService.getRecentsAnimCallerPkgName();
            if ((callerPkgName == null || !"com.vivo.smartmultiwindow".equals(callerPkgName)) && this.mDisplayContent.isDefaultDisplay && this.mDisplayContent.getDefaultTaskDisplayArea() != null) {
                VSlog.d(TAG, "miniFreeformAllCurrentFreeformTask when recents animation finished");
                if (FtBuild.isOverSeas() && FtBuild.getRomVersion() < 5.0f) {
                    this.mDisplayContent.getDefaultTaskDisplayArea().minimizeAllCurrentFreeformTask(true);
                } else if (!VivoFreeformWindowManager.getInstance().isInResizeMode()) {
                    this.mDisplayContent.getDefaultTaskDisplayArea().miniFreeformAllCurrentFreeformTask(23);
                }
            }
        }
    }

    public void notifyRecentsAnimationStatusForVivoFreeform(boolean start, int reorderMode, boolean forRemote, boolean finishedBySideBack, int behavMode) {
        if (!start && !finishedBySideBack && reorderMode != 2 && this.mDisplayContent.isDefaultDisplay && this.mDisplayContent.getDefaultTaskDisplayArea() != null && !VivoFreeformWindowManager.getInstance().isInResizeMode()) {
            VSlog.d(TAG, "miniFreeformAllCurrentFreeformTask when recents animation finished");
            int operationType = 0;
            if (behavMode == 2) {
                operationType = 23;
            } else if (behavMode == 0) {
                operationType = 22;
            }
            this.mDisplayContent.getDefaultTaskDisplayArea().miniFreeformAllCurrentFreeformTask(operationType);
        }
    }

    public boolean isNeedRunVivoFreeformMiniAnim() {
        if (this.mDisplayContent.mClosingApps.isEmpty()) {
            return false;
        }
        for (int i = 0; i < this.mDisplayContent.mClosingApps.size(); i++) {
            ActivityRecord r = (ActivityRecord) this.mDisplayContent.mClosingApps.valueAtUnchecked(i);
            if (r != null && r.inVivoFreeformWindowingMode() && r.getTask() != null && r.getTask().isFreeformAndMinimized()) {
                return true;
            }
        }
        return false;
    }

    public void notifyRecentsAnimationStatusForMultiLands(boolean start, boolean isToHomeOrRecentCard) {
        if (VivoMultiLandsWindowService.getInstance(this.mDisplayContent.mDisplayId) != null) {
            VivoMultiLandsWindowService.getInstance(this.mDisplayContent.mDisplayId).notifyRecentsAnimationStatus(start, isToHomeOrRecentCard);
        }
    }

    public SurfaceControl getMultiLandsAppAnimationLayer(ActivityRecord activity) {
        if (VivoMultiLandsWindowService.getInstance(this.mDisplayContent.mDisplayId) != null) {
            return VivoMultiLandsWindowService.getInstance(this.mDisplayContent.mDisplayId).getMultiLandsAppAnimationLayer(activity);
        }
        return null;
    }

    public boolean isTaskSupportMultiLands(IBinder token) {
        return VivoMultiLandsWindowService.getInstance(this.mDisplayContent.mDisplayId) != null && VivoMultiLandsWindowService.getInstance(this.mDisplayContent.mDisplayId).isTaskSupportMultiLands(token);
    }

    public void setFocusedPackageName(final String packagename) {
        if (VivoMultiLandsWindowService.getInstance(this.mDisplayContent.mDisplayId) == null) {
            return;
        }
        final boolean enable = VivoMultiLandsWindowService.getInstance(this.mDisplayContent.mDisplayId).isPackageEnableMultiLands(packagename);
        FgThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoDisplayContentImpl$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                VivoDisplayContentImpl.lambda$setFocusedPackageName$1(enable, packagename);
            }
        });
    }

    static /* synthetic */ void lambda$setFocusedPackageName$1(boolean enable, String packagename) {
        try {
            SystemProperties.set("sys.multiwin_focused_app", enable ? packagename : null);
        } catch (Exception e) {
            VSlog.e(TAG, "failed to set up sys.multiwin_focused_app: " + e);
        }
    }

    public void updateConfigurationForMultiLandscape(int oldOrientation, Configuration newConfig, IBinder token) {
        if (VivoMultiLandsWindowService.getInstance(this.mDisplayContent.mDisplayId) != null) {
            VivoMultiLandsWindowService.getInstance(this.mDisplayContent.mDisplayId).updateConfigurationForMultiLandscape(oldOrientation, newConfig, token);
        }
        this.mWmService.mAtmService.mInMagicToFullState = false;
    }

    public void setFocusedWindow(int displayId, WindowState oldFocus, WindowState newFocus) {
        try {
            ((SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class)).setFocusedWindow(displayId, oldFocus, newFocus);
        } catch (Exception e) {
            VSlog.d(TAG, "SystemAutoRecoverService not start yet~");
        }
    }

    public void setFocusedApps(int displayId, ActivityRecord oldFocus, ActivityRecord newFocus) {
        try {
            ((SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class)).setFocusedApps(displayId, oldFocus, newFocus);
        } catch (Exception e) {
            VSlog.d(TAG, "SystemAutoRecoverService not start yet~");
        }
    }

    public void updateWallpaperClientVisibility(boolean visible) {
        VSlog.v(TAG, "updateWallpaperClientVisibility " + visible + "displayId =" + this.mDisplayContent.mDisplayId + " lastForceVis = " + (!this.mWpClientForcedInvisible));
        if (this.mWpClientForcedInvisible != visible) {
            return;
        }
        this.mWpClientForcedInvisible = !visible;
        WallpaperController wallpaperController = this.mDisplayContent.mWallpaperController;
        for (int curTokenNdx = wallpaperController.mWallpaperTokens.size() - 1; curTokenNdx >= 0; curTokenNdx--) {
            WallpaperWindowToken token = (WallpaperWindowToken) wallpaperController.mWallpaperTokens.get(curTokenNdx);
            for (int ndx = token.mChildren.size() - 1; ndx >= 0; ndx--) {
                WindowState windowState = (WindowState) token.mChildren.get(ndx);
                windowState.dispatchWallpaperClientVisibility(visible);
            }
        }
    }

    public boolean getWpClientForcedInvisible() {
        return this.mWpClientForcedInvisible;
    }

    public void updateChangingToSecondState(boolean state) {
        this.mChangingToSecond = state;
    }

    public boolean isChangingToSecond() {
        return this.mChangingToSecond;
    }

    public boolean hasBarAnimController() {
        return this.mBarAnimController != null;
    }

    public void notifyStartActivity(Intent intent, ActivityRecord sourceRecord) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.notifyStartActivity(intent, sourceRecord);
        }
    }

    public void notifyStartActivityFromRecents(Task task, String callingPkg) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.notifyStartActivityFromRecents(task, callingPkg);
        }
    }

    public void prepareTransition() {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.prepareTransition();
        }
    }

    public void transitionStateReadyOrTimeout() {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.transitionStateReadyOrTimeout();
        }
    }

    public void setRecentsAnimationStateForBar() {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.setRecentsAnimationStateForBar();
        }
    }

    public void handleTransitionReady(int transit, Transition transition) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.handleTransitionReady(transit, transition);
        }
    }

    public void setActivityVisibilityBeforeCommit() {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.setActivityVisibilityBeforeCommit();
        }
    }

    public void transferStartingWindow(ActivityRecord toActivity) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.transferStartingWindow(toActivity);
        }
    }

    public void transferStartingWindow(ActivityRecord fromActivity, ActivityRecord toActivity) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.transferStartingWindow(fromActivity, toActivity);
        }
    }

    public void transitionFinished(Transition transition) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.transitionFinished(transition);
        }
    }

    public DisplayFrames getFixedDisplayFrames(WindowContainer win, DisplayFrames displayFrames) {
        if (this.mBarAnimController != null) {
            return this.mBarAnimController.getFixedDisplayFrames(win, displayFrames);
        }
        return displayFrames;
    }

    public InsetsState mayFixedState(InsetsState state, int type) {
        if (this.mBarAnimController != null) {
            return this.mBarAnimController.mayFixedState(state, type);
        }
        return state;
    }

    public void notifyTokenFixedRotationStateChanged(WindowToken token, boolean isFixedRotation) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.notifyTokenFixedRotationStateChanged(token, isFixedRotation);
        }
    }

    public void notifyWindowRemoved(WindowState win) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.notifyWindowRemoved(win);
        }
        if (this.mVivoFloatWindowManager != null) {
            this.mVivoFloatWindowManager.notifyWindowRemoved(win);
        }
    }

    public WindowState getWindowContainerForSysControl() {
        if (this.mBarAnimController != null) {
            return this.mBarAnimController.getWindowContainerForSysControl();
        }
        return null;
    }

    public WindowState getWindowContainerForStatus(WindowState wc, boolean ignoreBarAnim) {
        if (this.mBarAnimController != null) {
            return this.mBarAnimController.getWindowContainerForStatus(wc, ignoreBarAnim);
        }
        return wc;
    }

    public WindowState getWindowContainerForGesture(WindowState wc) {
        if (this.mBarAnimController != null) {
            return this.mBarAnimController.getWindowContainerForGesture(wc);
        }
        return wc;
    }

    public WindowState getWindowContainerForNavigation(WindowState wc) {
        if (this.mBarAnimController != null) {
            return this.mBarAnimController.getWindowContainerForNavigation(wc);
        }
        return wc;
    }

    public void changeSmartIslandVisibility() {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.changeSmartIslandVisibility();
        }
    }

    public boolean shouldWinApplyRotation(WindowState win) {
        if (this.mBarAnimController != null) {
            return !this.mBarAnimController.isInBarAnim(win);
        }
        return true;
    }

    public void notifyAppRemoved(ActivityRecord token) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.notifyAppRemoved(token);
        }
    }

    public void notifyRemoteAnimationInitial(ArrayList<Task> visibleTasks, ActivityRecord homeApp, boolean isFromRemote, boolean isLandscapeGesture) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.notifyRemoteAnimationInitial(visibleTasks, homeApp, isFromRemote, isLandscapeGesture);
        }
    }

    public void setRecentsFromRemote(Transition transition, boolean forBackOrHome) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.setRecentsFromRemote(transition, forBackOrHome);
        }
    }

    public void notifyRemoteAnimationStart() {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.notifyRemoteAnimationStart();
        }
    }

    public void notifyRemoteAnimationFinished(int reorderMode, int behavMode) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.notifyRemoteAnimationFinished(reorderMode, behavMode);
        }
    }

    public void notifyRemoteAnimationFinished(Transition transition, WindowContainerTransaction t) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.notifyRemoteAnimationFinished(transition, t);
        }
    }

    public void onRotationChanged(SurfaceControl.Transaction transaction, int rotation) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.onRotationChanged(transaction, rotation);
        }
    }

    public boolean shouldChangeDrawState(WindowState win) {
        if (this.mBarAnimController != null) {
            return this.mBarAnimController.shouldChangeDrawState(win);
        }
        return true;
    }

    public boolean isInBarAnim(WindowContainer wc) {
        if (this.mBarAnimController != null) {
            return this.mBarAnimController.isInBarAnim(wc);
        }
        return false;
    }

    public void setActivityTransitionMwMode(int mode, boolean enter) {
        if (enter) {
            this.mActivityTransitionMwMode[0] = mode;
        } else {
            this.mActivityTransitionMwMode[1] = mode;
        }
    }

    public int getActivityTransitionMwMode(boolean enter) {
        int[] iArr = this.mActivityTransitionMwMode;
        return enter ? iArr[0] : iArr[1];
    }

    public boolean topArLaunchInDiffOrientationForMultiLands(ActivityRecord r) {
        if (VivoMultiLandsWindowService.getInstance(this.mDisplayContent.mDisplayId) != null) {
            return VivoMultiLandsWindowService.getInstance(this.mDisplayContent.mDisplayId).topArLaunchInDiffOrientationForMultiLands(r, this.mDisplayContent.getOrientation());
        }
        return false;
    }

    public boolean isDefaultScreenChangedInTransitionForMwLands(Transition transition) {
        VivoMultiLandsWindowService mws = VivoMultiLandsWindowService.getInstance(this.mDisplayContent.mDisplayId);
        if (mws != null) {
            return mws.isDefaultDisplayScreenChanged(transition);
        }
        return false;
    }

    public void onDisplayChangedForForMultiLands(int displayId) {
        VivoMultiLandsWindowService mLands = VivoMultiLandsWindowService.getInstance(displayId);
        if (mLands != null) {
            mLands.onDisplayChangedForForMultiLands();
        }
    }

    public SurfaceControl getParentSurfaceControlForToken(WindowToken token) {
        SurfaceControl resultSc = null;
        if (this.mBarAnimController != null) {
            resultSc = this.mBarAnimController.getParentSurfaceControlForToken(token);
        }
        if (resultSc == null && this.mVivoFloatWindowManager != null) {
            SurfaceControl resultSc2 = this.mVivoFloatWindowManager.getFloatBindParentSc(token);
            return resultSc2;
        }
        return resultSc;
    }

    public RemoteAnimationTarget[] startRemoteAnimationForBars(long durationHint, long statusBarTransitionDelay, Consumer<AnimationAdapter> animationCanceledRunnable, ArrayList<AnimationAdapter> adaptersOut) {
        if (this.mBarAnimController != null) {
            return this.mBarAnimController.startRemoteAnimationForBars(durationHint, statusBarTransitionDelay, animationCanceledRunnable, adaptersOut);
        }
        return null;
    }

    public boolean shouldAssignLayerForWindowContainer(SurfaceControl.Transaction t, WindowContainer wc) {
        boolean shouldAssignLayers = true;
        if (this.mBarAnimController != null) {
            shouldAssignLayers = this.mBarAnimController.shouldAssignLayerForWindowContainer(wc);
        }
        if (shouldAssignLayers && this.mVivoFloatWindowManager != null) {
            boolean shouldAssignLayers2 = this.mVivoFloatWindowManager.shouldAssignLayerForWindowContainer(t, wc);
            return shouldAssignLayers2;
        }
        return shouldAssignLayers;
    }

    public SurfaceControl[] getBarsLayers() {
        if (this.mBarAnimController != null) {
            return this.mBarAnimController.getBarsLayers();
        }
        return null;
    }

    public void notifyRotationWatcher(IRotationWatcher watcher, int pid) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.notifyRotationWatcher(watcher, pid);
        }
    }

    public void notifyRotationWatcherRemoved(IRotationWatcher watcher) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.notifyRotationWatcherRemoved(watcher);
        }
    }

    public boolean isBarAnimReady() {
        if (this.mBarAnimController != null) {
            return this.mBarAnimController.isBarAnimReady();
        }
        return true;
    }

    public boolean shouldFadeRotationAnimateForBar() {
        if (this.mBarAnimController != null) {
            return this.mBarAnimController.shouldFadeRotationAnimateForBar();
        }
        VSlog.d(TAG, "shouldFadeRotationAnimateForBar true");
        return true;
    }

    public boolean isInFakeBarCapture(WindowState wc) {
        if (this.mBarAnimController != null) {
            return this.mBarAnimController.isInFakeBarCapture(wc);
        }
        return false;
    }

    public void updateRecentsAnimInputConsumer(SurfaceControl.Transaction t, SurfaceControl sc, boolean show) {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.updateRecentsAnimInputConsumer(t, sc, show);
        }
        if (this.mVivoFloatWindowManager != null) {
            this.mVivoFloatWindowManager.updateRecentsAnimInputConsumer(t, sc, show);
        }
    }

    public void beginLayoutLw() {
        if (this.mBarAnimController != null) {
            this.mBarAnimController.beginLayoutLw();
        }
        if (this.mVivoFloatWindowManager != null) {
            this.mVivoFloatWindowManager.onBeginLayout(this.mDisplayContent);
        }
    }

    public Transition getPlayingTransition() {
        if (this.mBarAnimController != null) {
            return this.mBarAnimController.getPlayingTransition();
        }
        return null;
    }

    public Transition getLastTransition() {
        if (this.mBarAnimController != null) {
            return this.mBarAnimController.getLastTransition();
        }
        return null;
    }

    public void bindWindowToActivityRecordIfNeeded(WindowState win) {
        if (this.mVivoFloatWindowManager != null) {
            this.mVivoFloatWindowManager.bindWindowToActivityRecordIfNeeded(win);
        }
    }

    public void onTaskRemoved(Task task) {
        if (this.mVivoFloatWindowManager != null) {
            this.mVivoFloatWindowManager.onTaskRemoved(task);
        }
        if (this.mBarAnimController != null) {
            this.mBarAnimController.onTaskRemoved(task);
        }
    }

    public void onTokenRemoved(WindowToken token) {
        if (this.mVivoFloatWindowManager != null) {
            this.mVivoFloatWindowManager.onTokenRemoved(token);
        }
    }

    public void childDisplayChanged(WindowContainer wc) {
        if (this.mVivoFloatWindowManager != null) {
            this.mVivoFloatWindowManager.childDisplayChanged(wc);
        }
        if (this.mBarAnimController != null) {
            this.mBarAnimController.childDisplayChanged(wc);
        }
    }

    public SurfaceControl[] getFloatWindowLayers() {
        if (this.mVivoFloatWindowManager != null) {
            return this.mVivoFloatWindowManager.getFloatWindowLayers();
        }
        return null;
    }

    public void onTaskPrepareSurfaces(Task task) {
        if (this.mVivoFloatWindowManager != null) {
            this.mVivoFloatWindowManager.onTaskPrepareSurfaces(task);
        }
        if (this.mBarAnimController != null) {
            this.mBarAnimController.onTaskPrepareSurfaces(task);
        }
    }

    public void onTaskMergedOverrideConfigurationChanged(Task task) {
        if (this.mVivoFloatWindowManager != null) {
            this.mVivoFloatWindowManager.onTaskMergedOverrideConfigurationChanged(task);
        }
    }

    public Task getVivoFloatBindTask(WindowToken token) {
        if (this.mVivoFloatWindowManager != null) {
            return this.mVivoFloatWindowManager.getVivoFloatBindTask(token);
        }
        return null;
    }

    public ArrayList<WindowToken> getBindingWindowTokens(Task task) {
        if (this.mVivoFloatWindowManager != null) {
            return this.mVivoFloatWindowManager.getBindingWindowTokens(task);
        }
        return null;
    }

    public boolean isFloatForceHidden(WindowToken token) {
        if (this.mVivoFloatWindowManager != null) {
            return this.mVivoFloatWindowManager.isFloatForceHidden(token);
        }
        return false;
    }

    public void triggerFloatWindowConfigurationChanged(Task task, String reason) {
        if (this.mVivoFloatWindowManager != null) {
            this.mVivoFloatWindowManager.triggerFloatWindowConfigurationChanged(task, reason);
        }
    }

    public void resolveFloatWindowOverrideConfiguration(WindowToken token) {
        if (this.mVivoFloatWindowManager != null) {
            this.mVivoFloatWindowManager.resolveFloatWindowOverrideConfiguration(token);
        }
    }

    public void adjustFloatWindowSurfaceTouchableRegion(Region region, WindowState win) {
        if (this.mVivoFloatWindowManager != null) {
            this.mVivoFloatWindowManager.adjustFloatWindowSurfaceTouchableRegion(region, win);
        }
    }

    public boolean adjustDimBounds(Task task, Rect dimBounds) {
        if (this.mVivoFloatWindowManager != null) {
            return this.mVivoFloatWindowManager.adjustDimBounds(task, dimBounds);
        }
        return false;
    }

    public void checkOnePixelActivity() {
        this.mWmService.mH.removeCallbacks(this.mOnePixelActivityCheckRunnable);
        this.mWmService.mH.postDelayed(this.mOnePixelActivityCheckRunnable, 10000L);
    }

    public boolean isFlipSecondScreen() {
        return "flip".equals(FtDeviceInfo.getDeviceType()) && "local:secondary".equals(this.mDisplayContent.mCurrentUniqueDisplayId);
    }

    public void tryResetRotationInFlipSecondScreen() {
        this.tryResetingRotataion = true;
        this.mDisplayContent.getDisplayRotation().updateRotationUnchecked(true);
        this.tryResetingRotataion = false;
    }

    public boolean inTryResetingRotation() {
        return this.tryResetingRotataion;
    }

    public void updateLastDisplayInfo() {
        Task task;
        ActivityRecord activity;
        ActivityRecord topRunningActivity = this.mDisplayContent.topRunningActivity();
        this.mLastInitDisplayInfo.logicalDensityDpi = this.mDisplayContent.mInitialDisplayDensity;
        this.mLastInitDisplayInfo.logicalHeight = this.mDisplayContent.mInitialDisplayHeight;
        this.mLastInitDisplayInfo.logicalWidth = this.mDisplayContent.mInitialDisplayWidth;
        this.mLastInitDisplayInfo.uniqueId = this.mDisplayContent.mCurrentUniqueDisplayId;
        if (IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT) {
            int lastFoldState = this.mFoldState;
            this.mFoldState = isDefaultDisplaySecondScreen() ? 1 : 2;
            VSlog.i(TAG, "updateLastDisplayInfo complete mFoldState:" + this.mFoldState + "  displayId = " + this.mDisplayContent.getDisplayId() + " lastFoldState " + lastFoldState);
            if (lastFoldState != this.mFoldState && topRunningActivity != null) {
                topRunningActivity.foldStateChangeRebootIfNeeded(topRunningActivity, "updateLastDisplayInfo");
            }
            if (lastFoldState != this.mFoldState && lastFoldState != 0 && (task = this.mWmService.mRoot.getDefaultTaskDisplayArea().getTopVisbleTaskExceptFreeform()) != null && (activity = task.topRunningActivity()) != null) {
                if (this.mFoldState == 2 && activity.inFoldRatioWindowingMode()) {
                    this.mWmService.updateSurfaceForFoldRatio(task, activity.packageName, true, activity.getPendingTransaction());
                    this.mWmService.notifyRatioPosChanged(task, activity.packageName, true, activity.getConfiguration().orientation);
                } else {
                    this.mWmService.updateSurfaceForFoldRatio(task, activity.packageName, false, activity.getPendingTransaction());
                    this.mWmService.notifyRatioPosChanged(task, activity.packageName, false, activity.getConfiguration().orientation);
                }
            }
        }
    }

    public boolean isScreenResolutionChanged() {
        if (this.mLastInitDisplayInfo.logicalWidth != this.mDisplayContent.mInitialDisplayWidth && this.mLastInitDisplayInfo.logicalHeight != this.mDisplayContent.mInitialDisplayHeight && this.mLastInitDisplayInfo.uniqueId == this.mDisplayContent.mCurrentUniqueDisplayId) {
            return true;
        }
        return false;
    }

    public boolean isDefaultDisplayPhysScreenChanged() {
        if (this.mLastInitDisplayInfo.uniqueId != null && this.mDisplayContent.mCurrentUniqueDisplayId != null && !this.mLastInitDisplayInfo.uniqueId.equals(this.mDisplayContent.mCurrentUniqueDisplayId) && this.mDisplayContent.isDefaultDisplay) {
            return true;
        }
        return false;
    }

    public boolean isDefaultDisplaySecondScreen() {
        return FOLDABLE && this.mDisplayContent.isDefaultDisplay && this.mDisplayContent.mCurrentUniqueDisplayId != null && "local:secondary".equals(this.mDisplayContent.mCurrentUniqueDisplayId);
    }

    public void reportRotationInfo() {
        VivoWmsDataManager.getInstance().reportRotationDataToNPS();
    }

    public void notifyScreenRotationPendingStart(int syncId, int oldRotation, int newRotation) {
        if (!this.mDisplayContent.isDefaultDisplay) {
            return;
        }
        synchronized (VivoDisplayContentImpl.class) {
            if (this.mIsRotating) {
                Trace.asyncTraceEnd(32L, "vivo-rotation", (int) this.mRotationPendingStartTime);
            }
            this.mIsRotating = true;
            this.mRotatingSyncId = syncId;
            this.mRotationPendingStartTime = System.currentTimeMillis();
            this.mRotationChanged = newRotation + " from " + oldRotation;
            this.mWmService.mH.removeCallbacks(this.mClearRotationInformAction);
            this.mWmService.mH.postDelayed(this.mClearRotationInformAction, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
            Trace.asyncTraceBegin(32L, "vivo-rotation", (int) this.mRotationPendingStartTime);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void clearRotationInform() {
        synchronized (VivoDisplayContentImpl.class) {
            if (this.mIsRotating) {
                this.mWmService.mH.removeCallbacks(this.mClearRotationInformAction);
                Trace.asyncTraceEnd(32L, "vivo-rotation", (int) this.mRotationPendingStartTime);
                this.mIsRotating = false;
                this.mRotationPendingStartTime = 0L;
                this.mRotationChanged = null;
            }
        }
    }

    public void notifyScreenRotationActuallyStart(int syncId, String sb) {
        if (!this.mDisplayContent.isDefaultDisplay || !this.mIsRotating || this.mRotatingSyncId != syncId) {
            return;
        }
        synchronized (VivoDisplayContentImpl.class) {
            this.mRotatingSyncId = -1;
            ActivityRecord topRunningActivity = this.mDisplayContent.topRunningActivity(true);
            if (topRunningActivity != null && !topRunningActivity.inMultiWindowMode()) {
                long now = System.currentTimeMillis();
                ComponentName topActivity = topRunningActivity.mActivityComponent;
                VivoWmsDataManager.getInstance().addDisplayRotationInfoToHistory(now, topRunningActivity.packageName, sb, topActivity, this.mRotationChanged, now - this.mRotationPendingStartTime);
                clearRotationInform();
                return;
            }
            clearRotationInform();
        }
    }

    public void checkIsExpectedRotation(WindowContainer source) {
        if (!this.mDisplayContent.isDefaultDisplay) {
            return;
        }
        boolean actuallyPortrait = true;
        ActivityRecord topRunningActivity = this.mDisplayContent.topRunningActivity(true);
        if (topRunningActivity == null || topRunningActivity.inMultiWindowMode() || topRunningActivity == source || this.mDisplayContent.mClosingApps.contains(topRunningActivity)) {
            return;
        }
        if (!topRunningActivity.isVisibleRequested() && !this.mDisplayContent.mOpeningApps.contains(topRunningActivity)) {
            return;
        }
        String topActivity = topRunningActivity.mActivityComponent.flattenToShortString();
        boolean pendingLandscape = ActivityInfo.isFixedOrientationLandscape(topRunningActivity.getOverrideOrientation());
        boolean pendingPortrait = ActivityInfo.isFixedOrientationPortrait(topRunningActivity.getOverrideOrientation());
        boolean actuallyLandscape = this.mDisplayContent.getRotation() == 1 || this.mDisplayContent.getRotation() == 3;
        if (this.mDisplayContent.getRotation() != 0 && this.mDisplayContent.getRotation() != 2) {
            actuallyPortrait = false;
        }
        if ((pendingLandscape && actuallyPortrait) || (pendingPortrait && actuallyLandscape)) {
            StringBuilder sb = new StringBuilder(128);
            if (pendingLandscape) {
                sb.append("pending landscape but actually portrait,");
            }
            if (pendingPortrait) {
                sb.append("pending portrait but actually landscape,");
            }
            if (source != null) {
                sb.append("source=" + source + " ori=" + ActivityInfo.screenOrientationToString(source.getOverrideOrientation()));
            }
            sb.append(" topActivity=" + topActivity + " ori=" + ActivityInfo.screenOrientationToString(topRunningActivity.getOverrideOrientation()));
            DisplayRotationExceptionInfo exceptionInfo = new DisplayRotationExceptionInfo();
            exceptionInfo.setAbnormalRotate(sb.toString());
            exceptionInfo.setExceptionTopRunningActivity(topActivity);
            exceptionInfo.setLockState(this.mDisplayContent.getDisplayRotation().getUserRotationMode());
            exceptionInfo.setReason(DisplayRotationExceptionInfo.ABNORMAL_ROTATE);
            if (this.mDisplayContent.getDisplayRotation().getOrientationListener() != null) {
                exceptionInfo.setSensorRotation(this.mDisplayContent.getDisplayRotation().getOrientationListener().getProposedRotation());
            }
            exceptionInfo.report();
        }
    }

    public void updateWindowShowWithUseCamera(boolean showUseCamera) {
        if (this.mLastWindowShowWithUseCamera == showUseCamera) {
            return;
        }
        this.mLastWindowShowWithUseCamera = showUseCamera;
        VSlog.d(TAG, "updateWindowShowWithUseCamera display=" + this.mDisplayContent + " ,showUseCamera=" + showUseCamera);
        if (this.mDisplayContent.isDefaultDisplay) {
            this.mDisplayContent.mWmService.mDisplayManagerInternal.setWindowShowWithUseCameraStatus(showUseCamera);
        }
    }

    public void updateKeepScreenOnAfterFold(boolean keepScreenOnAfterFold) {
        if (this.mLastKeepScreenOnAfterFold != keepScreenOnAfterFold) {
            this.mLastKeepScreenOnAfterFold = keepScreenOnAfterFold;
            VSlog.d(TAG, "updateKeepScreenOnAfterFold display=" + this.mDisplayContent + " ,keepScreenOnAfterFold=" + keepScreenOnAfterFold);
            if (this.mDisplayContent.isDefaultDisplay) {
                this.mDisplayContent.mWmService.mDisplayManagerInternal.updateKeepScreenOnAfterFold(keepScreenOnAfterFold);
            }
        }
    }

    public void handleWallPaperChangeForFloatingLR(boolean visible, WallpaperController wallpaperController) {
        boolean shouldSwap;
        Trace.traceBegin(32L, "WallpaperVisibilityChanged - visible:" + visible);
        if (!visible && this.mLastWallpaperValid) {
            this.mLastWallpaperValid = false;
            this.mLastWallpaperFrame.setEmpty();
            if (this.mWmService.mAtmService != null && this.mWmService.mAtmService.getVivoInjectInstance() != null) {
                this.mWmService.mAtmService.getVivoInjectInstance().notifyWallpaperVisibilityChangedToFloatingLR(false, (SurfaceControl) null, (Rect) null);
            }
        }
        if (visible) {
            WindowState wallpaperWindow = wallpaperController.getTopVisibleWallpaper();
            SurfaceControl wallpaperSurfaceControl = wallpaperWindow != null ? wallpaperWindow.getBlastSurfaceControl() : null;
            Rect realWallpaperFrame = wallpaperWindow != null ? wallpaperWindow.getFrame() : null;
            if (wallpaperSurfaceControl != null && wallpaperSurfaceControl.isValid() && realWallpaperFrame != null && realWallpaperFrame.isValid() && !realWallpaperFrame.isEmpty()) {
                DisplayInfo displayInfo = this.mDisplayContent.getDisplayInfo();
                int transformHint = SurfaceControl.rotationToBufferTransform(displayInfo.rotation);
                boolean isUnFoldState = FOLDABLE && !"local:secondary".equals(this.mDisplayContent.getDisplay().getUniqueId());
                this.mOutWallpaperFrame.set(0, 0, displayInfo.logicalWidth, displayInfo.logicalHeight);
                if (FOLDABLE && isUnFoldState) {
                    shouldSwap = (transformHint & 4) == 0;
                } else {
                    shouldSwap = (transformHint & 4) != 0;
                }
                if (shouldSwap) {
                    this.mOutWallpaperFrame.set(0, 0, this.mOutWallpaperFrame.height(), this.mOutWallpaperFrame.width());
                }
                if (!this.mLastWallpaperValid) {
                    this.mLastWallpaperValid = true;
                    this.mWmService.mAtmService.getVivoInjectInstance().notifyWallpaperVisibilityChangedToFloatingLR(true, wallpaperSurfaceControl, this.mOutWallpaperFrame);
                } else if (this.mLastWallPaperSurface == null || !this.mLastWallPaperSurface.isValid() || wallpaperSurfaceControl.getTransformHint() != this.mLastWallPaperSurface.getTransformHint() || !this.mLastWallpaperFrame.equals(realWallpaperFrame) || !this.mLastWallPaperSurface.isSameSurface(wallpaperSurfaceControl)) {
                    this.mWmService.mAtmService.getVivoInjectInstance().notifyWallpaperVisibilityChangedToFloatingLR(true, wallpaperSurfaceControl, this.mOutWallpaperFrame);
                }
                this.mLastWallPaperSurface = wallpaperSurfaceControl;
                this.mLastWallpaperFrame.set(realWallpaperFrame);
            }
        }
        Trace.traceEnd(32L);
    }

    public void notifyScreenRotationAnimState(int state) {
        if (this.mDisplayContent.isDefaultDisplay && this.mDisplayContent.mWmService != null && this.mDisplayContent.mWmService.getVivoInjectInstance() != null) {
            this.mDisplayContent.mWmService.notifyScreenRotationAnimState(state);
        }
    }

    public void notifyIMELayeringTargetChanged(WindowState inputWindow, WindowState layeringTarget) {
        ActivityRecord topActivity;
        if (inputWindow != null && layeringTarget != null) {
            String packageName = inputWindow.getOwningPackage();
            String vriTitle = inputWindow.getWindowTitle();
            if (packageName != null && vriTitle != null && vriTitle.equals(IVivoBlurRender.sIMEWindowsMap.get(packageName))) {
                WindowState target = layeringTarget;
                WindowState topWindow = null;
                boolean toHome = false;
                if (target != null && target.getTask() != null && (topActivity = target.getTask().getTopVisibleActivity()) != null) {
                    topWindow = topActivity.findMainWindow(false);
                }
                if (topWindow != null && topWindow != target) {
                    target = topWindow;
                }
                if (target.isChildWindow() && target.mActivityRecord != null) {
                    target = target.mActivityRecord.findMainWindow();
                }
                if (target != null && target.mStartingData != null && target.mActivityRecord != null) {
                    target = target.mActivityRecord.findMainWindow(false);
                }
                if (target == null) {
                    return;
                }
                if (target.getWindowingMode() != 1) {
                    VSlog.d(TAG, "notifyIMELayeringTargetChanged on a non fullscreen window: " + target);
                    return;
                }
                if (target.isActivityTypeHomeOrRecents() && target.mWinAnimator.mDrawState <= 1 && inputWindow.mHasSurface && !inputWindow.mHidden) {
                    toHome = true;
                }
                try {
                    if (target.mWinAnimator != null && target.mWinAnimator.getSurfaceControl() != null) {
                        inputWindow.mClient.notifyIMELayeringTargetChanged(target.mWinAnimator.getSurfaceControl(), toHome);
                    }
                } catch (RemoteException e) {
                    VSlog.e(TAG, "notifyIMELayeringTargetChanged, error:" + e);
                }
            }
        }
    }

    public boolean isMotionEventFromStylus() {
        if (this.mDisplayContent != null && this.mDisplayContent.mPointerEventDispatcher != null) {
            return this.mDisplayContent.mPointerEventDispatcher.isMotionEventFromStylus();
        }
        return false;
    }

    public long getLastMotionEventTime() {
        if (this.mDisplayContent != null && this.mDisplayContent.mPointerEventDispatcher != null) {
            return this.mDisplayContent.mPointerEventDispatcher.getLastMotionEventTime();
        }
        return 0L;
    }
}
