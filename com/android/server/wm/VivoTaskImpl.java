package com.android.server.wm;

import android.app.IActivityController;
import android.app.ResultInfo;
import android.app.WindowConfiguration;
import android.app.servertransaction.ActivityResultItem;
import android.app.servertransaction.ClientTransaction;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Point;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Debug;
import android.os.FtBuild;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.RemoteException;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.FtDeviceInfo;
import android.util.Pair;
import android.util.Slog;
import android.util.TypedValue;
import android.util.VivoFreeformUtil;
import android.util.VivoMwUtils;
import android.view.SurfaceControl;
import android.view.WindowManager;
import android.window.ScreenCapture;
import com.android.internal.R;
import com.android.internal.os.PerfThread;
import com.android.server.Watchdog;
import com.android.server.am.VivoAmsUtils;
import com.android.server.multilandswin.ui.BackgroundController;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.VivoFreeFormGestureAnimationController;
import com.android.server.wm.VivoFreeformTask;
import com.vivo.framework.systemdefence.SystemDefenceManager;
import com.vivo.multilands.ui.VivoMultiLandscapeDivider;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.vpivot.utils.PivotConstant;
import com.vivo.smartmultiwindow.IVivoSmartMultiWindowHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import vivo.app.vivofreeform.VivoFreeformDebugConfig;
import vivo.app.vivofreeform.VivoFreeformTaskInfo;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoTaskImpl implements IVivoTask {
    public static final int EXITING_FREEFORM_FROM_DEFAULT = 0;
    public static final int EXITING_FREEFORM_FROM_SHARE_OR_LOGIN = 1;
    private static final String NOTIFICATION_ACTIVITY = "com.vivo.systemui.statusbar.notification.permission.activity.NotificationPermissionDialogActivity";
    private static final String PERMISSION_ACTIVITY = "com.android.permissioncontroller.permission.ui.GrantPermissionsActivity";
    private static int sAmbientShadowAlpha;
    private static int sFreeFormShadowRadiusInDP;
    private static int sFreeformClipCornerRadius;
    private static float sLightRadius;
    private static float sLightY;
    private static float sLightZ;
    private static float sOriginAmbientShadowAlpha;
    private static float sOriginLightRadius;
    private static float sOriginLightY;
    private static float sOriginLightZ;
    private static TypedArray sOriginLightingParams;
    private static float sOriginSpotShadowAlpha;
    private static int sSpotShadowAlpha;
    private boolean enteringFromMultiLands;
    private boolean exitingFreeformToFullScreen;
    private BackgroundController mBgController;
    private boolean mForceReOrder;
    private VivoMultiLandscapeDivider mMlDivider;
    private IVivoMultiLandsBoundsProvider mMultiLandsBoundsProvider;
    public SurfaceControl mRatioBackSurface;
    private ActivityTaskManagerService mService;
    private Task mTask;
    private Bundle mVivoFreeformStartInfo;
    private String TAG = "VivoTaskImpl";
    private boolean inResetFocusToFullscreenTask = false;
    private boolean checkFocus = false;
    private Task mTopTask = null;
    private boolean mIgnoreSurfaceLayoutDefer = false;
    private Rect mLastBounds = null;
    private Configuration mTmpConfig = new Configuration();
    private boolean shouldGoHomeWhenFinish = false;
    private boolean isFreeformExit = false;
    private boolean mIgnoreChangeTransitionForFreeform = false;
    private boolean mIsFreeformAndMinimized = false;
    private int mLastFreeformMinimizedRotation = -1;
    private boolean mIsFreeformMinimizing = false;
    private Rect mFreeformPositionForIme = new Rect();
    private boolean mIsFreeformTaskMoveForIme = false;
    private boolean mIsPendingVivoFreeform = false;
    private boolean isFreeformExitToFullscreen = false;
    private boolean isFreeformExitToFullscreenWithGesture = false;
    private boolean isFreeformExitToFullscreenWithoutGesture = false;
    private ScreenCapture.ScreenshotHardwareBuffer mFreeformSnapShot = null;
    private int mTaskStartMode = -1;
    private Handler mHandler = null;
    private boolean mIsMovingToDefaultMiniFreeformRect = false;
    private boolean mIsFreeformMaximizing = false;
    protected final Point mLastFlingSurfacePosition = new Point();
    private boolean mIsMlandsAsso = true;
    private final Rect mTmpBounds = new Rect();
    private boolean mIsFreeformClipCornerEnabled = false;
    private boolean mIsFreeformShadowEnabled = false;
    private boolean mIsFreeformDragResizing = false;
    private int fromWhich = -1;
    private int mFreeFormSwitchState = -1;
    private float mShadowRadius = 0.0f;
    private final Bundle mFreeformShellState = new Bundle();
    private Rect mFromAnimBound = new Rect();
    private Rect mToAnimBound = new Rect();
    private int mAnimOperationType = 0;
    private Rect mStartChangeBounds = new Rect();
    private boolean isClosingFreeform = false;
    private boolean isFreeformTaskAnimating = false;
    private boolean mIsDoubleTapFreeformToFullScreen = false;
    private Rect mLastRatioBounds = new Rect();
    private Runnable mFillBgForEmbeddingTimeoutRunnable = new Runnable() { // from class: com.android.server.wm.VivoTaskImpl$$ExternalSyntheticLambda8
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.lambda$new$6();
        }
    };
    private boolean isShellTaskPositioning = false;
    private boolean isVivoFreeformImeAnimPositioning = false;
    private boolean isFreeformInsetsChanged = false;
    private boolean isFreeformOrientationChanged = false;

    public VivoTaskImpl(Task task, ActivityTaskManagerService service) {
        this.mTask = null;
        this.mService = null;
        this.mTask = task;
        this.mService = service;
        initFreeFormDecorationParams();
        this.mMultiLandsBoundsProvider = new VivoMultiLandsBoundsProvider(task);
    }

    public void dummy() {
        VSlog.i(this.TAG, "dummy, this=" + this);
    }

    public boolean forbidSettingFocusableApp(ActivityRecord r) {
        return !this.mForceReOrder && isVivoFreeformMiniWindowMode() && r.nowVisible;
    }

    public void setForceReOrderMiniFreeform(boolean force) {
        this.mForceReOrder = force;
    }

    public void resetVivoFreeformTaskStatusIfNeed() {
        VivoFreeformStateManager.getInstance().resetVivoFreeformTaskStatusIfNeed(this.mService, this.mTask);
    }

    public void setExitingVivoFreeformIfNeed(boolean remove) {
        VivoFreeformStateManager.getInstance().setExitingVivoFreeformIfNeed(this.mService, this.mTask, remove);
    }

    public boolean isTopFinishingTask(Task task) {
        if (!this.mTask.isRootTask() || this.mTask.isLeafTask()) {
            return false;
        }
        for (int i = this.mTask.getChildCount() - 1; i >= 0; i--) {
            Task childAt = this.mTask.getChildAt(i);
            if (childAt != null && (childAt instanceof Task)) {
                ActivityRecord r = childAt.topRunningActivityLocked();
                if (r != null) {
                    return false;
                }
                if (childAt == task) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean needIgnoreChangeTransitionForFreeform(int prevWinMode, int newWinMode) {
        if (!this.mTask.mWmService.isVivoFreeformFeatureSupport()) {
            return false;
        }
        if (prevWinMode == 106 || newWinMode == 106) {
            if (this.mService.isInVivoFreeform() && prevWinMode == 106 && newWinMode == 1 && !this.mTask.isForceHidden()) {
                if (isFreeformExitToFullscreenWithGesture() && (VivoFreeformUtils.sIsPadDevice || VivoFreeformUtils.isRom13())) {
                    VSlog.d(this.TAG, "set freeform exit to fullscreen");
                    setFreeformExitToFullscreen(true);
                } else if (!isFreeformExitToFullscreenWithGesture()) {
                    VSlog.d(this.TAG, "set freeform exit to fullscreen without gesture");
                    setFreeformExitToFullscreenWithoutGesture(true);
                }
            }
            if (prevWinMode == 106 && newWinMode == 6 && !this.mTask.isForceHidden()) {
                setFreeFormSwitchingState(1);
            }
            WindowContainer p = this.mTask.getParent();
            return p == null || p.getParent() == null || this.mIgnoreChangeTransitionForFreeform;
        }
        return false;
    }

    public void exitFreeformWhenReparentFullscreenTaskToOtherDisplay(TaskDisplayArea newParent) {
        if (this.mTask.isRootTask() && this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform()) {
            Task topTask = this.mService.mRootWindowContainer.getDefaultDisplay().getTopRootTask();
            Task fullscreenTask = this.mService.mRootWindowContainer.getDefaultDisplay().getRootTask(1, 1);
            if (topTask != null && this.mTask == fullscreenTask && newParent.mDisplayContent.mDisplayId != 0 && this.mService.mRootWindowContainer.getDefaultTaskDisplayArea().hasPipVivoFreeformTask()) {
                this.mService.mRootWindowContainer.getDefaultTaskDisplayArea().exitAllPipVivoFreeformTasks(topTask.inVivoFreeformWindowingMode());
            }
        }
    }

    public void moveToFrontInVivoFreeform(Task task, String reason) {
        if (this.mTask.isRootTask() && this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform()) {
            if (reason == null || !reason.contains("moveFreeformTask")) {
                checkAndResetVivoFreeformMinimizeState(reason);
                checkAndResizeVivoFreeformTask(reason, task);
                checkAndMoveVivoFreeformTaskToFrontFirst();
            }
        }
    }

    private void checkAndResetVivoFreeformMinimizeState(String reason) {
        if (this.mTask.isRootTask() && this.mTask.getWindowConfiguration().canResizeTask() && reason != null && !reason.equals("moveFreeformTask")) {
            try {
                int currentUserId = this.mService.mAmInternal.getCurrentUserId();
                Settings.System.putIntForUser(this.mService.mContext.getContentResolver(), "freeform_minimize", 0, currentUserId);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void checkAndResizeVivoFreeformTask(String reason, Task task) {
        Rect launchBounds;
        if (this.mTask.isRootTask() && task != null) {
            if (("bringingFoundTaskToFront".equals(reason) || "moveTaskToFront findTaskToMoveToFront".equals(reason)) && this.mTask.inVivoFreeformWindowingMode() && (launchBounds = task.getLaunchBounds()) != null && !launchBounds.equals(task.getBounds())) {
                task.resize(launchBounds, 2, false);
            }
        }
    }

    private void checkAndMoveVivoFreeformTaskToFrontFirst() {
        List<Task> freeformRootTasks;
        if (!this.mTask.isRootTask()) {
            return;
        }
        Task topRootTask = this.mTask.getDisplayArea() != null ? this.mTask.getDisplayArea().getTopRootTask() : null;
        if (topRootTask != null && !topRootTask.inVivoFreeformWindowingMode() && !topRootTask.inPinnedWindowingMode()) {
            if (this.mTask.getWindowingMode() == 1 || this.mTask.inVivoMagicWindowingMode() || this.mTask.getActivityType() == 2) {
                ActivityRecord topMostActivity = topRootTask.getTopMostActivity();
                if (topMostActivity != null && (freeformRootTasks = this.mTask.getDisplayArea().getVisibleFreeformTasks()) != null) {
                    for (Task freeformRootTask : freeformRootTasks) {
                        if (freeformRootTask != null && freeformRootTask.isVisible() && !freeformRootTask.isOnTop()) {
                            freeformRootTask.moveToFront("moveFreeformTask");
                        }
                    }
                }
            }
        }
    }

    public void setLaunchFromSoftwareLock(ActivityRecord r) {
        if (this.mTask.isRootTask() && this.mService.isVivoFreeformValid()) {
            r.setLaunchFromSoftware(true);
        }
    }

    public void moveFreeformWindowToTopWhenResumeOtherTask() {
        Task freeformTask;
        if (this.mTask.isRootTask() && this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform()) {
            if (((this.mTask.getWindowingMode() == 1 && this.mTask.getActivityType() == 1) || this.mTask.getActivityType() == 2) && (freeformTask = this.mService.mRootWindowContainer.getTopVivoFreeformTask()) != null && freeformTask.getDisplayContent() != null && !freeformTask.getDisplayContent().isSleeping() && this.mService.isVivoFreeformTypeNormal(freeformTask) && !freeformTask.isFreeformAndMinimized()) {
                freeformTask.moveFreeformWindowStateToTop();
            }
        }
    }

    public void handleNonResizeableActivityInFreeform(ActivityRecord prev, ActivityRecord next) {
        if (this.mService.isStartingEmergent()) {
            this.mService.setIsStartingEmergent(false);
        }
        if (!this.mTask.isRootTask()) {
            return;
        }
        if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform()) {
            Task freeformTask = this.mService.mRootWindowContainer.getTopVivoFreeformTask();
            this.mService.mTaskSupervisor.handleNonResizableActivityIfNeededForFreeform(next);
            if (freeformTask != null && next != null && this.mTask.inVivoFreeformWindowingMode()) {
                boolean needForceFullscreen = this.mService.getForceFullScreenActivityListFreeform().contains(next.mActivityComponent.flattenToShortString());
                if (!this.mService.mIsOverseas && this.mService.isVivoFreeformSupportBlackList()) {
                    ActivityRecord rootR = this.mTask.getRootActivity();
                    if (!needForceFullscreen && rootR != null && ("com.android.settings".equals(rootR.packageName) || "com.vivo.gallery".equals(rootR.packageName))) {
                        needForceFullscreen = !ActivityInfo.isResizeableMode(next.info.resizeMode);
                    }
                }
                if (needForceFullscreen || next.isSpecialFullscreenActivity()) {
                    if (prev != null && next != null && prev.getWindowingMode() == 106 && next.getWindowingMode() == 106 && prev.getName().equals(next.getName())) {
                        return;
                    }
                    TaskDisplayArea taskDisplayArea = this.mTask.getDisplayArea();
                    if (taskDisplayArea != null) {
                        VSlog.d(this.TAG, "handleNonResizeableActivityInFreeform not support activity :" + next);
                        Settings.System.putIntForUser(this.mService.mContext.getContentResolver(), VivoFreeformUtils.VIVO_SETTINGS_NOT_SUPPORT_ACTIVITY, 1, this.mService.mAmInternal.getCurrentUserId());
                        if ("com.bbk.updater/.ui.UpdateTempActivity".equals(next.mActivityComponent.flattenToShortString())) {
                            return;
                        }
                        if (prev != null && "com.android.camera/.CameraActivity".equals(next.mActivityComponent.flattenToShortString())) {
                            adjustFreeformForCamera(taskDisplayArea);
                        }
                        if (FtBuild.isOverSeas() && this.mTask.getTopResumedActivity() != null && this.mTask.getTopResumedActivity().mActivityComponent != null && next.mActivityComponent != null && "com.tencent.mm/.plugin.recordvideo.activity.MMRecordUI".equals(next.mActivityComponent.flattenToShortString()) && ("com.tencent.mm/.ui.chatting.gallery.ImageGalleryUI".equals(this.mTask.getTopResumedActivity().mActivityComponent.flattenToShortString()) || "com.tencent.mm/.ui.LauncherUI".equals(this.mTask.getTopResumedActivity().mActivityComponent.flattenToShortString()))) {
                            this.mTask.startPausing(false, next, "pauseBackFreeformActivity");
                        }
                        taskDisplayArea.moveVivoFreeformTasksToFullscreenTaskLocked(this.mTask, true);
                    }
                }
            }
        }
        if (this.mService.isStartingPassword()) {
            this.mService.setIsStartingPassword(false);
        }
    }

    private void adjustFreeformForCamera(TaskDisplayArea taskDisplayArea) {
        Task fullscreenTask;
        ActivityRecord record;
        if (taskDisplayArea == null) {
            fullscreenTask = null;
        } else {
            fullscreenTask = taskDisplayArea.getTopRootTaskInWindowingMode(1);
        }
        if (fullscreenTask == null) {
            record = null;
        } else {
            record = fullscreenTask.topRunningActivityLocked();
        }
        if (fullscreenTask != null && record != null && !record.isState(ActivityRecord.State.PAUSED, ActivityRecord.State.PAUSING) && "com.android.camera/.CameraActivity".equals(record.mActivityComponent.flattenToShortString())) {
            fullscreenTask.startPausing(false, (ActivityRecord) null, "pauseBackTasks");
        }
    }

    public boolean prepareMinimizingFreeformTransitionIfNeed(ActivityRecord next, ActivityRecord prev) {
        if (!this.mService.isVivoFreeformValid() || !this.mService.isInVivoFreeform() || !prev.inVivoFreeformWindowingMode() || next.getWindowingMode() != 1 || !prev.getTask().isFreeformMinimizing() || this.mTask.getDisplayArea() == null) {
            return false;
        }
        this.mTask.getDisplayArea().mDisplayContent.prepareAppTransition(11, 0);
        return true;
    }

    public boolean shouldBeVisibleInVivoFreeform() {
        if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && this.mTask.shouldBeVisible((ActivityRecord) null)) {
            return true;
        }
        return false;
    }

    public boolean setFocusedAppAndSendProcessChange(Task nextFocusedTask) {
        ActivityRecord top;
        if (!this.mTask.isRootTask() || !this.mService.isVivoFreeformValid() || !this.mTask.inVivoFreeformWindowingMode() || (top = nextFocusedTask.topRunningActivityLocked()) == null || top.getState() != ActivityRecord.State.RESUMED || top.getRootTask().getDisplayContent() == null) {
            return false;
        }
        if (top.getRootTask().getDisplayContent().setFocusedApp(top)) {
            this.mService.mWindowManager.updateFocusedWindowLocked(0, true);
        }
        if (top.app != null) {
            this.mService.mAmInternal.sendProcessActivityChangeMessageOnce(top.app.getPid(), top.info.applicationInfo.uid);
        }
        return true;
    }

    public boolean ignoreMoveTaskToBackForSpecial(Task tr) {
        if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && tr.getChildCount() > 0 && tr.isLeafTask() && !tr.isVivoFreeformMiniWindowMode()) {
            ActivityRecord childAt = tr.getChildAt(tr.getChildCount() - 1);
            ActivityRecord topRunningActivity = childAt instanceof ActivityRecord ? childAt : null;
            String currentClassName = null;
            if (topRunningActivity != null && topRunningActivity.mActivityComponent != null) {
                currentClassName = topRunningActivity.mActivityComponent.flattenToShortString();
                topRunningActivity.mActivityComponent.getPackageName();
            }
            if ("com.tencent.mobileqq/.activity.QQLSActivity".equals(currentClassName) || "com.tencent.mobileqq/.activity.QQLSUnlockActivity".equals(currentClassName)) {
                return true;
            }
            Task topFreeformTask = this.mService.mRootWindowContainer.getTopVivoFreeformTask();
            ActivityRecord freeformTopRunningActivity = topFreeformTask != null ? topFreeformTask.topRunningActivity() : null;
            ActivityRecord trRunningActivity = tr.topRunningActivity();
            return (tr.inVivoFreeformWindowingMode() || trRunningActivity == null || trRunningActivity.mActivityComponent == null || !"com.tencent.mm/.plugin.finder.ui.FinderHomeAffinityUI".equals(trRunningActivity.mActivityComponent.flattenToShortString()) || freeformTopRunningActivity == null || freeformTopRunningActivity.mActivityComponent == null || !topFreeformTask.isVisible() || !"com.tencent.mm/.ui.LauncherUI".equals(freeformTopRunningActivity.mActivityComponent.flattenToShortString())) ? false : true;
        }
        return false;
    }

    public void moveFreeformToFullscreenWhenTaskToBack() {
        TaskDisplayArea taskDisplayArea;
        if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && this.mTask.getWindowingMode() == 1 && this.mTask.isVisible() && !isEmergentTask() && this.mTask.getDisplayArea() != null && this.mTask.getDisplayArea().hasPipVivoFreeformTask()) {
            Task freeformTask = this.mService.mRootWindowContainer.getTopVivoFreeformTask();
            if (freeformTask != null && (taskDisplayArea = freeformTask.getDisplayArea()) != null) {
                taskDisplayArea.exitAllPipVivoFreeformTasks(false);
                return;
            }
            return;
        }
        if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && this.mTask.inVivoFreeformWindowingMode()) {
            int numTasks = this.mTask.getChildCount();
            if (this.mTask.isLeafTask() && numTasks > 1) {
                numTasks = 1;
            }
            if (this.mTask.isRootTask() && numTasks <= 1 && !this.mTask.isFreeformMinimizing() && this.mTask.isVisible()) {
                VSlog.d(this.TAG, "moveFreeformToFullscreenWhenTaskToBack setClosingFreeform true mTask:" + this.mTask);
                this.mTask.setClosingFreeform(true);
                this.mTask.setIsFreeformAndMinimized(false);
            }
        }
    }

    public void setTopTask(Task top) {
        if (this.mService.isVivoFreeformValid()) {
            VSlog.d(this.TAG, "setTopTask is removing task top:" + top + " tasks num:" + this.mTask.getChildCount());
        }
        this.mTopTask = top;
    }

    public void moveFreeformToFullscreenWhenTaskHistoryEmpty(Task task, String reason) {
        Task freeformTask;
        TaskDisplayArea defaultTaskDisplayArea;
        Task topFullTask = null;
        boolean z = true;
        if (this.mTask.getDisplayArea() != null) {
            topFullTask = this.mTask.getDisplayArea().getRootTask(1, 1);
        }
        if (task.realActivity == null || !task.realActivity.toString().contains("PasswordActivity") || (!reason.contains("appDied") && (this.mTask.mLastPausedActivity == null || !this.mTask.mLastPausedActivity.isPasswordActivity()))) {
            z = false;
        }
        boolean isPassWordTask = z;
        if (this.mService.isVivoFreeformValid()) {
            VSlog.d(this.TAG, "moveFreeformToFullscreenWhenTaskHistoryEmpty remove task : " + task + " reason:" + reason + "realactivity = " + task.realActivity + "; mActivityTask.mLastPausedActivity = " + this.mTask.mLastPausedActivity);
        }
        if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && topFullTask == this.mTask && !reason.contains("moveTaskToTask") && !isPassWordTask && topFullTask.getDisplayArea().hasPipVivoFreeformTask() && (freeformTask = this.mService.mRootWindowContainer.getTopVivoFreeformTask()) != null && freeformTask.getDisplayId() == this.mTask.getDisplayId()) {
            VSlog.d(this.TAG, "Move freeform task to fullscreen task when game task is empty. task:" + task + " reason:" + reason);
            if (freeformTask.affinity != null && freeformTask.affinity.contains("smart.multiwindow.main.Settings") && (defaultTaskDisplayArea = this.mService.mRootWindowContainer.getDefaultTaskDisplayArea()) != null) {
                defaultTaskDisplayArea.moveVivoFreeformTasksToFullscreenTaskLocked(freeformTask, false);
            }
        }
    }

    public void moveFreeformToFullscreenWhenTopTaskRemoved(Task task, String reason) {
        Task freeformTask;
        if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform()) {
            TaskDisplayArea taskDisplayArea = this.mTask.getDisplayArea();
            Task topFullscreenTask = taskDisplayArea != null ? taskDisplayArea.getTopRootTaskInWindowingMode(1) : null;
            if (this.mTask.getWindowingMode() == 1 && this.mTask.getActivityType() == 1 && this.mTopTask == topFullscreenTask && reason != null && ((reason.contains("appDied") || reason.contains("finish-idle hadNoApp")) && (freeformTask = this.mService.mRootWindowContainer.getTopVivoFreeformTask()) != null && this.mTopTask == task && this.mTask.getDisplayId() == freeformTask.getDisplayId() && taskDisplayArea != null && taskDisplayArea.hasPipVivoFreeformTask())) {
                VSlog.d(this.TAG, "Move freeform task to fullscreen task when game died. task:" + task + " reason:" + reason);
                taskDisplayArea.exitAllPipVivoFreeformTasks(true);
            }
        }
        this.mTopTask = null;
    }

    public void resumeStateForVivoFreeformInOtherDisplay(Task sourceRootTask, Task toRootTask, String reason, ActivityRecord r) {
        if (reason != null && reason.contains("moveFreeformTaskToSecondDisplay") && this.mTask.getDisplayId() == 4096) {
            boolean wasResumed = r != null && sourceRootTask.getResumedActivity() == r;
            boolean wasPaused = r != null && sourceRootTask.getPausingActivity() == r;
            if (wasResumed) {
                r.setState(ActivityRecord.State.RESUMED, "moveToFrontAndResumeStateIfNeeded");
            }
            if (wasPaused) {
                this.mTask.setPausingActivity(r);
                VSlog.d(this.TAG, "resumeStateForVivoFreeformInOtherDisplay setPausingActivity: " + r);
                r.schedulePauseTimeout();
            }
        }
    }

    public void moveFreeformWindowStateToTop() {
        if (this.mTask.isRootTask() && !this.mTask.isLeafTask()) {
            for (int taskNdx = this.mTask.getChildCount() - 1; taskNdx >= 0; taskNdx--) {
                Task childAt = this.mTask.getChildAt(taskNdx);
                if (childAt != null && (childAt instanceof Task)) {
                    Task freeformTask = childAt;
                    if (this.mTask.inVivoFreeformWindowingMode() && freeformTask.getParent() == this.mTask) {
                        this.mTask.positionChildAtTop(freeformTask);
                    }
                }
            }
        }
    }

    public void setVivoPausingActivity(ActivityRecord r) {
        this.mTask.setPausingActivity(r);
        r.schedulePauseTimeout();
    }

    public void resetCheckFocusState() {
        this.checkFocus = false;
    }

    public Handler getHandler() {
        return this.mHandler;
    }

    public void initFreeformTaskRotationIfNeed() {
        if (this.mService.isVivoFreeformValid() && this.mTask.isLeafTask() && this.mTask.getRootTask().inVivoFreeformWindowingMode()) {
            this.mTask.getRootTask().getDisplayContent();
        }
    }

    public void updateFreeformSurfacePositionIfNeed() {
        if (this.mService != null && this.mService.isVivoFreeformValid() && this.mTask.isLeafTask() && this.mTask.inVivoFreeformWindowingMode()) {
            this.mTask.updateSurfacePosition(this.mTask.getSyncTransaction());
        }
    }

    public boolean ignoreUpdateRotationWhenResizingTask(int newRotation, int boundsChange) {
        if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && this.mTask.isLeafTask() && this.mTask.inVivoFreeformWindowingMode() && this.mService.mWindowManager.isResizingTask() && boundsChange == 0) {
            return true;
        }
        return false;
    }

    public boolean ignoreSurfaceLayoutDefer() {
        if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && this.mService.mWindowManager.isFreeformResizing() && this.mTask.isLeafTask()) {
            this.mIgnoreSurfaceLayoutDefer = true;
            return true;
        }
        return false;
    }

    public void stopFreezingWhenFreeformResize(ActivityRecord r) {
    }

    public boolean hasIgnoreSurfaceLayoutDefer() {
        if (!this.mService.isVivoFreeformValid() || !this.mService.isInVivoFreeform() || !this.mTask.isLeafTask() || !this.mIgnoreSurfaceLayoutDefer) {
            return false;
        }
        this.mIgnoreSurfaceLayoutDefer = false;
        return true;
    }

    public Rect getLastBounds() {
        return this.mLastBounds;
    }

    public void setLastBounds(Rect lastBounds) {
        if (this.mTask.isLeafTask()) {
            this.mLastBounds = lastBounds;
        }
    }

    public void updateLastBoundsWhenUpdateConfig(Rect bounds) {
        if (this.mTask.isLeafTask()) {
            boolean matchParentBounds = bounds == null || bounds.isEmpty();
            if (matchParentBounds) {
                setLastBounds(null);
                return;
            }
            if (getLastBounds() == null) {
                setLastBounds(new Rect(this.mTask.getBounds()));
            } else {
                getLastBounds().set(this.mTask.getBounds());
            }
            if (this.mTask.inVivoFreeformWindowingMode()) {
                if (bounds.width() != getLastBounds().width() || bounds.height() != getLastBounds().height()) {
                    startFreezingWhenFreeformResize();
                }
            }
        }
    }

    private void startFreezingWhenFreeformResize() {
        ActivityRecord top;
        if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && this.mService.mWindowManager.isFreeformResizing() && this.mTask.isLeafTask() && (top = this.mTask.topRunningActivityLocked()) != null) {
            top.startFreezingScreenLocked(top.app, 1024);
        }
    }

    public void limitBoundsForVivoFreeform(Rect bounds) {
    }

    public void setResizingTask(int resizeMode, Task task) {
        if (this.mTask.isLeafTask()) {
            this.mService.setResizeTaskFreeform(false);
            this.mService.mWindowManager.setResizingTask(false);
            this.mTmpConfig.setTo(this.mTask.getRequestedOverrideConfiguration());
            if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && task != null && task.inVivoFreeformWindowingMode() && resizeMode == 1) {
                this.mService.setResizeTaskFreeform(true);
                this.mService.mWindowManager.setResizingTask(true);
            }
        }
    }

    public void resetResizingTask() {
        this.mService.setResizeTaskFreeform(false);
        this.mService.mWindowManager.setResizingTask(false);
    }

    public boolean isShouldGoHomeWhenFinish() {
        return this.shouldGoHomeWhenFinish;
    }

    public void setShouldGoHomeWhenFinish(boolean shouldGoHomeWhenFinish) {
        this.shouldGoHomeWhenFinish = shouldGoHomeWhenFinish;
    }

    public void forceIgnoreRelaunchForSpecial(int sourceTaskWindowingMode, String reason) {
        ActivityRecord r;
        if (this.mTask.isLeafTask() && (r = this.mTask.topRunningActivityLocked()) != null && r.mActivityComponent != null && reason != null && "com.tencent.mm".equals(r.mActivityComponent.getPackageName()) && reason.contains("moveTasksToFullscreenTask") && this.mService.mWindowManager.isRemovingFreeform() && sourceTaskWindowingMode == 106 && r.getDisplayId() != 0) {
            VSlog.d(this.TAG, "forceIgnoreRelaunchForSpecial reason = " + reason + ": sourceTaskWindowingMode = " + sourceTaskWindowingMode);
            r.setIgnoreRelaunch(true);
        }
    }

    public boolean isVivoFreformValid() {
        if (!this.mTask.isLeafTask()) {
            return false;
        }
        return this.mService.isVivoFreeformValid();
    }

    public boolean resizeWhenReparentInFreeform(Task toTask, boolean mightReplaceWindow, boolean deferResume) {
        if (!this.mService.isVivoFreeformValid()) {
            return true;
        }
        boolean kept = this.mTask.resize(toTask.getRequestedOverrideBounds(), mightReplaceWindow ? 2 : 0, !mightReplaceWindow);
        return kept;
    }

    public boolean changeTaskResizeableForVivoFreeform() {
        boolean z = false;
        if (!this.mTask.isLeafTask()) {
            return false;
        }
        if (this.mService.isVivoFreeformValid() && (this.mTask.inVivoFreeformWindowingMode() || (this.mService.mWindowManager.isEnteringFreeform() && isSpecialPackageForFreeform()))) {
            z = true;
        }
        boolean inFreeform = z;
        if (!inFreeform && this.isFreeformExit && isSpecialPackageForFreeform()) {
            return true;
        }
        return inFreeform;
    }

    private boolean isSpecialPackageForFreeform() {
        ActivityRecord root = this.mTask.getRootActivity();
        ActivityRecord top = this.mTask.getTopMostActivity();
        String rootPackage = root != null ? root.packageName : null;
        String topPackage = top != null ? top.packageName : null;
        boolean isResize = VivoFreeformActivityManager.getInstance().isInWhiteListFreeForm(rootPackage) || VivoFreeformActivityManager.getInstance().isInWhiteListFreeForm(topPackage);
        return isResize && !ActivityInfo.isResizeableMode(this.mTask.mResizeMode);
    }

    public boolean skipCheckOrientationForVivoFreeform() {
        if (this.mService.isVivoFreeformValid() && this.mTask.isLeafTask() && this.mTask.getRootTask() != null && this.mTask.getRootTask().inVivoFreeformWindowingMode()) {
            return true;
        }
        return false;
    }

    public boolean isRotationChangingAndMismatch(Configuration newParentConfig, DisplayContent display) {
        if (this.mTask.isLeafTask() && this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && display != null) {
            if (display.getDisplayRotation().isRotationChanging() && display.mDisplayFrames.mRotation != this.mTask.getWindowConfiguration().getRotation()) {
                return true;
            }
            TransitionController transitionController = this.mService.getTransitionController();
            Transition collectingTransition = transitionController.getCollectingTransition();
            if (collectingTransition != null && collectingTransition.mType == 6) {
                VSlog.d(this.TAG, "in change transition: " + collectingTransition);
                return true;
            }
        }
        return false;
    }

    public boolean isEmergentTask() {
        ActivityRecord topRunning;
        return this.mTask.isLeafTask() && (topRunning = this.mTask.topRunningActivityLocked()) != null && topRunning.isEmergentActivity();
    }

    public boolean isFreeformFullScreenApps() {
        return this.mTask.isLeafTask() && this.mTask.realActivity != null && this.mService.getFreeformFullScreenApp().contains(this.mTask.realActivity.getPackageName());
    }

    public boolean isFreeformEnabledApps() {
        return this.mTask.isLeafTask() && this.mTask.realActivity != null && VivoFreeformActivityManager.getInstance().isVivoFreeFormSupportsApp(this.mTask.realActivity.getPackageName());
    }

    public void checkIfToggleFreeform(int targetWindowingMode) {
        if ((this.mService.isVivoFreeformValid() && this.mTask.isRootTask()) || this.mService.mWindowManager.isVivoFreeformFeatureSupport()) {
            if (this.mTask.inVivoFreeformWindowingMode() && targetWindowingMode != 106) {
                VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Exit_Key", "checkIfToggleFreeform vivofreeform mode toggled to other mode targetWindowingMode:" + targetWindowingMode + " task:" + this.mTask);
                this.isFreeformExit = true;
                boolean toFullScreen = targetWindowingMode == 1;
                if (toFullScreen) {
                    setExitingFreeformToFullScreen(true, fromWhichToFullScreen());
                }
                ActivityRecord top = this.mTask.topRunningActivityLocked();
                if (top != null) {
                    top.setIsFromFreeform(true);
                }
                if (this.mTask.isFocusedRootTaskOnDisplay() && this.mTask.getVivoFreeFormTaskStartMode() != 1) {
                    setShouldGoHomeWhenFinish(true);
                    this.mService.mWindowManager.setIsFreeformExitToTop(true);
                }
                resetVivoFreeformTaskStatusIfNeed();
                return;
            }
            if (targetWindowingMode == 106) {
                VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Start_Key", "checkIfToggleFreeform toggle to vivofreeform mode this:" + this.mTask);
                TaskDisplayArea taskDisplayArea = this.mTask.getDisplayArea();
                if (taskDisplayArea != null) {
                    this.mTask.applyToAllActivities(new Consumer() { // from class: com.android.server.wm.VivoTaskImpl$$ExternalSyntheticLambda2
                        @Override // java.util.function.Consumer
                        public final void accept(Object obj) {
                            ((ActivityRecord) obj).exitSizeCompactModeForFreeFormIfNeeded();
                        }
                    }, true);
                    taskDisplayArea.setVivoFreeformStates((Task) null, targetWindowingMode, this.mTask.getActivityType(), 1);
                    this.mService.mWindowManager.setEnteringFreeform(true);
                    Handler handler = this.mService.mWindowManager.getHandler();
                    if (handler != null) {
                        Message msg = handler.obtainMessage(106);
                        handler.sendMessageDelayed(msg, 300L);
                    }
                }
                if (VivoMwUtils.isEnabled(this.mTask.getDisplayId()) && this.mTask.getWindowingMode() == 86) {
                    this.mService.adjustForFreeform = true;
                    this.mService.adjustForFreeform = false;
                }
                ActivityRecord topMostActivity = this.mTask.getTopMostActivity();
                if (topMostActivity != null) {
                    topMostActivity.resetLastConfigForVivofreeform();
                    Configuration requestedOverrideConfiguration = topMostActivity.getRequestedOverrideConfiguration();
                    if (!this.mTask.inVivoMagicWindowingMode() && !requestedOverrideConfiguration.equals(Configuration.EMPTY)) {
                        topMostActivity.updateRequestedOverrideConfiguration(Configuration.EMPTY);
                        VSlog.d(this.TAG, topMostActivity + " enter freeform, reset activity requested configuration");
                    }
                }
            }
        }
    }

    public void resetFreeformOverrideConfig(int targetWindowingMode) {
        if (targetWindowingMode != 106 && targetWindowingMode != 2 && !this.mTask.inVivoMagicWindowingMode()) {
            VSlog.d(this.TAG, "resetFreeformOverrideConfig " + this.mTask + ", targetWindowingMode: " + targetWindowingMode);
            this.mTask.getRequestedOverrideConfiguration().windowConfiguration.setBounds((Rect) null);
            this.mTask.getRequestedOverrideConfiguration().windowConfiguration.setWindowingMode(0);
            this.mTask.getRequestedOverrideConfiguration().windowConfiguration.setAlwaysOnTop(false);
            if (VivoMwUtils.IS_FLIP_DEVICE && this.mTask.mPrevDisplayId == 0 && this.mTask.getDisplayContent() != null && this.mTask.getDisplayContent().getDisplayId() == 1) {
                IVivoSmartMultiWindowHelper.getInstance(this.mService.mContext).dismissMiniFreeformGuide();
            }
        }
    }

    public void processAfterToggledFreeformIfNeed(int targetWindowingMode) {
        if (this.isFreeformExit && this.mService.mWindowManager.isVivoFreeformFeatureSupport()) {
            this.isFreeformExit = false;
            boolean toFullScreen = targetWindowingMode == 1;
            ActivityRecord r = this.mTask.topRunningActivityLocked();
            if (toFullScreen && r != null && r.getState() == ActivityRecord.State.RESUMED && !this.mTask.isForceHidden()) {
                if (r.app != null) {
                    this.mService.mAmInternal.sendProcessActivityChangeMessage(r.app.getPid(), r.info.applicationInfo.uid);
                }
                String component = r.mActivityComponent != null ? r.mActivityComponent.flattenToShortString() : "";
                if (this.mTask.isVisible() && this.mTask.isTranslucent((ActivityRecord) null) && (("com.ucmobile.lite/com.UCMobile.main.UCMobile".equals(component) || "com.tencent.mm/.plugin.voip.ui.VideoActivity".equals(component) || "com.facebook.appmanager/com.facebook.oxygen.appmanager.ui.landing.StubInstallActivity".equals(component) || "com.vivo.gallery/com.vivo.permission.GalleryPermissionActivity".equals(component) || "com.iqiyi.i18n/org.qiyi.android.video.MainActivity".equals(component) || "com.sina.weibo/.composerinde.OriginalComposerActivity".equals(component)) && r.findMainWindow() != null)) {
                    VSlog.d(this.TAG, "processAfterToggledFreeformIfNeed set occludesParent : " + r);
                    r.setOccludesParent(true);
                }
            }
            int transit = this.mTask.mTransitionController.getCollectingTransitionType();
            VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Exit_Key", "processAfterToggledFreeformIfNeed: freeform exit, transit = " + transit + " task: " + this.mTask + " targetWindowingMode: " + targetWindowingMode);
            if (transit == 1503 || transit == 1505 || transit == 1504) {
                Task homeTask = this.mTask.getDisplayArea() != null ? this.mTask.getDisplayArea().getOrCreateRootHomeTask() : null;
                if (homeTask != null && homeTask.getRootTask() != null) {
                    VSlog.i(this.TAG, "processAfterToggledFreeformIfNeed: freeform exit, move HomeTask behind CurrentTask, homeTask: " + homeTask + ", currentTask: " + this.mTask);
                    this.mTask.getDisplayArea().moveRootTaskBehindRootTask(homeTask.getRootTask(), this.mTask.getRootTask());
                }
            }
            setExitingFreeformToFullScreen(false, -1);
            if (r != null && targetWindowingMode != 2) {
                WindowState w = r.findMainWindow();
                if (w != null) {
                    w.mWinAnimator.mDrawState = 1;
                }
                r.clearAllDrawn();
            }
            if (VivoMwUtils.isEnabled(this.mTask.getDisplayId()) && toFullScreen) {
                Handler handler = this.mService.mWindowManager != null ? this.mService.mWindowManager.getHandler() : null;
                if (handler != null && !this.mTask.inMultiWindowMode()) {
                    if (VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()) != null) {
                        String pkgName = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()).getRealPkgName(r);
                        VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()).isPackageEnableMultiLands(pkgName);
                    }
                    Runnable adjustStackForMultiLandscapeRunnable = new Runnable() { // from class: com.android.server.wm.VivoTaskImpl.1
                        @Override // java.lang.Runnable
                        public void run() {
                            WindowManagerGlobalLock windowManagerGlobalLock = VivoTaskImpl.this.mService.mWindowManager.mGlobalLock;
                            WindowManagerService.boostPriorityForLockedSection();
                            synchronized (windowManagerGlobalLock) {
                                try {
                                    ActivityRecord activityRecord = VivoTaskImpl.this.mTask.topRunningActivity(true);
                                    String packageName = (activityRecord == null || activityRecord.mActivityComponent == null) ? "" : activityRecord.mActivityComponent.getPackageName();
                                    if ("com.vivo.minigamecenter".equals(packageName)) {
                                        VivoTaskImpl.this.mTask.getRequestedOverrideConfiguration().windowConfiguration.setBounds((Rect) null);
                                    }
                                } catch (Throwable th) {
                                    WindowManagerService.resetPriorityAfterLockedSection();
                                    throw th;
                                }
                            }
                            WindowManagerService.resetPriorityAfterLockedSection();
                        }
                    };
                    adjustStackForMultiLandscapeRunnable.run();
                }
            }
            setExitingVivoFreeformIfNeed(false);
            resetFreeformOverrideConfig(targetWindowingMode);
            if (this.mTask.isFocusableAndVisible() && !this.mTask.isForceHidden() && this.mTask.getDisplayArea() != null && this.mTask.getDisplayArea().hasPipVivoFreeformTask()) {
                this.mTask.getDisplayArea().exitAllPipVivoFreeformTasks(false);
            }
            if (this.mTask.mSurfaceControl != null && this.mTask.mSurfaceControl.isValid()) {
                SurfaceControl.Transaction syncTransaction = this.mTask.getSyncTransaction();
                syncTransaction.setWindowCrop(this.mTask.mSurfaceControl, -1, -1);
                this.mTask.updateSurfaceSize(syncTransaction);
                if (!this.mTask.isVisible()) {
                    syncTransaction.setCornerRadius(this.mTask.mSurfaceControl, 0.0f);
                    syncTransaction.setPosition(this.mTask.mSurfaceControl, 0.0f, 0.0f);
                    syncTransaction.setMatrix(this.mTask.mSurfaceControl, 1.0f, 0.0f, 0.0f, 1.0f);
                    syncTransaction.setShadowRadius(this.mTask.mSurfaceControl, 0.0f);
                }
            }
            setClosingFreeform(false);
            return;
        }
        if (this.mService.isVivoFreeformValid() && targetWindowingMode == 106 && this.mTask.inVivoFreeformWindowingMode()) {
            VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Start_Key", "processAfterToggledFreeformIfNeed this:" + this.mTask);
            TaskDisplayArea taskDisplayArea = this.mTask.getDisplayArea();
            if (taskDisplayArea != null) {
                taskDisplayArea.initVivoFreeformTaskStatusIfNeed(this.mTask, targetWindowingMode, false);
            }
        }
    }

    public boolean isExitingFreeform() {
        return this.isFreeformExit;
    }

    public void notifyAppRequestOrientation(ActivityRecord activity, int orientation, String reason) {
        if (activity == null || !activity.inVivoFreeformWindowingMode()) {
            return;
        }
        if (activity.finishing || activity.isRelaunching() || activity.findMainWindow() == null) {
            VSlog.d(this.TAG, "The freeform activity in finishing status, activity: " + activity);
            return;
        }
        VSlog.d(this.TAG, "handle request orientation, activity: " + activity + ", orientation: " + ActivityInfo.screenOrientationToString(orientation) + ", reason: " + reason);
        if (orientation == 3 || orientation == -1) {
            orientation = getOrientationBelowTarget(activity);
        }
        if (orientation == -1 || orientation == -2) {
            return;
        }
        Rect displayBound = new Rect(this.mTask.getTaskDisplayArea().getVivoFreeformTaskDisplayBounds(this.mTask));
        boolean inLandscapeMode = displayBound.width() > displayBound.height();
        if (!shouldSwitchToAnotherMode(activity, inLandscapeMode, orientation)) {
            VSlog.d(this.TAG, "we should not switch orientation here.");
        } else {
            notifyInShellTransit(orientation, inLandscapeMode, activity);
        }
    }

    private boolean shouldSwitchToAnotherMode(ActivityRecord activity, boolean inLandscapeMode, int newOrientation) {
        ActivityRecord topRunningActivity = this.mTask.topRunningActivity();
        int topActivityOrientation = topRunningActivity != null ? topRunningActivity.getOrientation() : -1;
        if (topRunningActivity != null && !topRunningActivity.equals(activity) && newOrientation != topActivityOrientation && !inLandscapeMode && inPortraitOrientationMode(topActivityOrientation)) {
            VSlog.d(this.TAG, "[shouldSwitchToAnotherMode] the request orientation is not consistent with the topOrientation, return!topRunningActivity: " + topRunningActivity + ", topActivityOrientation: " + topActivityOrientation + ", orientation: " + newOrientation);
            return false;
        }
        if (!inLandscapeMode && inLandscapeOrientationMode(newOrientation) && !this.mService.inForcedOrientationFreeFormMode(activity.packageName, activity.mActivityComponent.flattenToShortString(), true)) {
            return true;
        }
        if (!inLandscapeMode || inLandscapeOrientationMode(newOrientation) || this.mService.inForcedOrientationFreeFormMode(activity.packageName, activity.mActivityComponent.flattenToShortString(), false)) {
            return false;
        }
        return true;
    }

    private boolean inLandscapeOrientationMode(int orientation) {
        return orientation == 0 || orientation == 6 || orientation == 8 || orientation == 11;
    }

    private boolean inPortraitOrientationMode(int orientation) {
        return orientation == 1 || orientation == 7 || orientation == 9 || orientation == 12;
    }

    private int getOrientationBelowTarget(final ActivityRecord target) {
        final List<Integer> ret = new ArrayList<>(1);
        this.mTask.forAllActivities(new Predicate<ActivityRecord>() { // from class: com.android.server.wm.VivoTaskImpl.2
            boolean equalOrUnderTarget = false;

            @Override // java.util.function.Predicate
            public boolean test(ActivityRecord activity) {
                boolean tmpEqualOrUnderTarget = false;
                if (this.equalOrUnderTarget || activity.equals(target)) {
                    tmpEqualOrUnderTarget = true;
                }
                this.equalOrUnderTarget = tmpEqualOrUnderTarget;
                int orientation = activity.getOrientation();
                if (!this.equalOrUnderTarget || orientation == 3 || orientation == -1) {
                    return false;
                }
                VSlog.d(VivoTaskImpl.this.TAG, "below target activity: " + activity + ", orientation: " + ActivityInfo.screenOrientationToString(orientation));
                ret.add(Integer.valueOf(orientation));
                return true;
            }
        });
        return ret.isEmpty() ? target.getOrientation() : ret.get(0).intValue();
    }

    private void notifyInShellTransit(int orientation, boolean isLanScapeMode, ActivityRecord activity) {
        boolean inLand = false;
        if (orientation == 0 || orientation == 6 || orientation == 8 || orientation == 11) {
            inLand = true;
        } else if (orientation != 1 && orientation != 7 && orientation != 12) {
            VSlog.d(this.TAG, "[notifyInShellTransit] orientation = " + orientation + ", and return!");
            return;
        }
        boolean needChange = false;
        boolean isEnter = false;
        if (inLand && !isLanScapeMode) {
            needChange = true;
            isEnter = true;
            VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().setIsLandscapeFreeformMode(this.mTask);
        } else if (!inLand && isLanScapeMode) {
            needChange = true;
            VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().unsetIsLandscapeFreeformMode(this.mTask);
        }
        boolean toLand = isEnter;
        if (needChange) {
            resizeTaskToLandscapeFreeformMode(toLand, activity);
        }
    }

    public boolean isPlayingOrientationChangeAnimFreeform() {
        return this.mTask.mTransitionController.inPlayingTransition(1509) && this.mTask.mTransitionController.inPlayingTransition(this.mTask);
    }

    private void resizeTaskToLandscapeFreeformMode(boolean isPortraitToLandscape, ActivityRecord activity) {
        TaskDisplayArea displayArea;
        boolean z;
        Task rootTask = this.mTask.getRootTask();
        if (rootTask == null || !rootTask.inVivoFreeformWindowingMode() || (displayArea = rootTask.getDisplayArea()) == null) {
            return;
        }
        Rect originDisplayBounds = displayArea.getVivoFreeformTaskDisplayBounds(rootTask);
        Rect curFreeformSize = new Rect(originDisplayBounds);
        if (curFreeformSize.isEmpty()) {
            return;
        }
        VSlog.d(this.TAG, "[resizeTaskToLandscapeFreeformMode] curFreeformSize = " + curFreeformSize + ", isPortraitToLandscape = " + isPortraitToLandscape);
        boolean isMiniFreeform = rootTask.isVivoFreeformMiniWindowMode();
        WindowManagerService mWindowManager = this.mService.mWindowManager;
        Rect changeBounds = mWindowManager.getVivoInjectInstance().getFreeformLandscapeModeChangeBounds(isPortraitToLandscape, isMiniFreeform, curFreeformSize);
        curFreeformSize.set(changeBounds);
        VSlog.d(this.TAG, "[resizeTaskToLandscapeFreeformMode] after change = " + curFreeformSize);
        boolean isUnFoldState = VivoFreeformUtils.isFoldDev() && !"local:secondary".equals(mWindowManager.mContext.getDisplay().getUniqueId());
        float scale = VivoFreeformUtils.updateFreeformScale(mWindowManager, null, curFreeformSize, new Rect(), isUnFoldState, activity, false, false);
        VivoFreeformTaskController controller = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController();
        Bundle bundle = new Bundle();
        bundle.putParcelable("last_freeform_display_bound", originDisplayBounds);
        bundle.putFloat("last_freeform_scale", controller.getVivoFreeformTaskScale(this.mTask));
        curFreeformSize.offsetTo(0, 0);
        bundle.putParcelable("desired_freeform_real_bound", curFreeformSize);
        bundle.putParcelable("desired_freeform_display_bound", changeBounds);
        bundle.putFloat("desired_freeform_scale", scale);
        bundle.putBoolean("in_land_mode", controller.isVivoLandscapeFreeformMode(this.mTask));
        int type = this.mTask.mTransitionController.getCollectingTransitionType();
        if (type == 1511 && isMiniFreeform) {
            bundle.putParcelable("startCropBound", changeBounds);
        }
        if (this.mTask.mTransitionController.inCollectingTransition(rootTask)) {
            if (type == 1507 || type == 1511 || type == 1500 || type == 6) {
                z = true;
                bundle.putBoolean("desired_merge_transition", true);
            } else {
                z = true;
            }
        } else {
            z = true;
        }
        setFreeformShellState(bundle, z);
        VSlog.d(this.TAG, "resizeTaskToLandscapeFreeformMode bundle: " + bundle);
        if (this.mTask.mTransitionController.inCollectingTransition(rootTask) && !this.mTask.mTaskAppearedSent) {
            rootTask.resize(curFreeformSize, 2, false);
            VivoFreeformTaskInfo freeformTaskInfo = new VivoFreeformTaskInfo();
            freeformTaskInfo.mTaskId = rootTask.mTaskId;
            freeformTaskInfo.mDisplayBounds = changeBounds;
            freeformTaskInfo.freeformScale = scale;
            VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().updateVivoFreeformTaskInfo(rootTask, freeformTaskInfo);
            return;
        }
        rootTask.dispatchTaskInfoChangedIfNeeded(true);
    }

    public boolean isFreeformAndMinimized() {
        return this.mIsFreeformAndMinimized;
    }

    public void setIsFreeformAndMinimized(boolean isFreeformAndMinimized) {
        if (this.mIsFreeformAndMinimized != isFreeformAndMinimized) {
            if (!isFreeformAndMinimized && this.mTask.mTransitionController.inCollectingOrPlaying(this.mTask, 16777216)) {
                Bundle params = new Bundle();
                params.putBoolean("reverseOpen", true);
                VivoFreeformWindowManager.getInstance().onVivoFreeformToFront(this.mTask, params);
                VivoFreeformWindowManager.getInstance().onVivoFreeformTaskUnMinimized(this.mTask.mTaskId);
            } else {
                this.mService.mWindowManager.notifyVivoFreeformTaskMiniStateChange(this.mTask, isFreeformAndMinimized);
            }
            if (this.mTask != null) {
                int eventState = isFreeformAndMinimized ? 2 : 3;
                VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().notifyVivoFreeformEventForPolicy(eventState, this.mTask, this.mTask.getTopMostActivity());
            }
            if (this.mTask != null) {
                QoSInjectorImpl.getInstance().notifySmartWindowStatus(this.mTask.getTopMostActivity(), 106, !isFreeformAndMinimized, this.mTask.isVisible());
            }
        }
        this.mIsFreeformAndMinimized = isFreeformAndMinimized;
        this.mIsFreeformMinimizing = false;
        if (isFreeformAndMinimized) {
            this.mLastFreeformMinimizedRotation = this.mTask.getWindowConfiguration().getRotation();
        } else {
            this.mLastFreeformMinimizedRotation = -1;
        }
        if (isFreeformAndMinimized) {
            setFreeformTaskMoveForIme(false);
            this.mFreeformPositionForIme.setEmpty();
        }
        VSlog.d(this.TAG, "setIsFreeformAndMinimized isFreeformAndMinimized:" + isFreeformAndMinimized + " mLastFreeformMinimizedRotation:" + this.mLastFreeformMinimizedRotation + " task:" + this.mTask);
    }

    public boolean isFreeformMinimizing() {
        return this.mIsFreeformMinimizing;
    }

    public void setFreeformMinimizing(boolean isMinimizing) {
        this.mIsFreeformMinimizing = isMinimizing;
    }

    public void updateVivoFreeformTaskScaleIfNeed(Rect bounds) {
        if (this.mTask.getDisplayArea() != null && this.mTask.inVivoFreeformWindowingMode() && this.mTask.getDisplayArea().isVivoFreeformRootTask(this.mTask)) {
            if (VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getTopVivoFreeformRootTask() == this.mTask || VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeFormTaskSize(false) > 1) {
                VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().updateVivoFreeformTaskScale(this.mTask);
            }
        }
    }

    public Rect getFreeformPositionForIme() {
        return this.mFreeformPositionForIme;
    }

    public boolean isFreeformTaskMoveForIme() {
        return this.mIsFreeformTaskMoveForIme;
    }

    public void setFreeformTaskMoveForIme(boolean freeformTaskMove) {
        this.mIsFreeformTaskMoveForIme = freeformTaskMove;
    }

    public boolean isPendingVivoFreeform() {
        return this.mIsPendingVivoFreeform;
    }

    public void setPendingVivoFreeform(boolean pending) {
        this.mIsPendingVivoFreeform = pending;
    }

    public boolean isVivoFreeformMiniWindowMode() {
        if (this.mTask.getDisplayArea() != null && this.mTask.inVivoFreeformWindowingMode() && this.mTask.getDisplayArea().isVivoFreeformRootTask(this.mTask)) {
            return this.mTask.getDisplayArea().isVivoFreeformMiniWindowMode(this.mTask);
        }
        return false;
    }

    public void setVivoFreeformMiniWindowMode(boolean freeformMiniWindowMode) {
        if (this.mTask.getDisplayArea() != null && this.mTask.inVivoFreeformWindowingMode() && this.mTask.getDisplayArea().isVivoFreeformRootTask(this.mTask)) {
            this.mTask.getDisplayArea().setVivoFreeformMiniWindowMode(this.mTask, freeformMiniWindowMode);
        }
    }

    public void setEnteringFreeformFromMultiLands(boolean entering) {
        this.enteringFromMultiLands = entering;
    }

    public boolean isEnteringFreeformFromMultiLands() {
        return this.enteringFromMultiLands;
    }

    public boolean shouldSkipPausingForMultiLandscape(ActivityRecord resumedActivity, ActivityRecord next) {
        if (resumedActivity == null || next == null || !VivoMwUtils.isEnabled(resumedActivity.getDisplayId()) || !resumedActivity.inVivoMagicWindowingMode() || VivoMultiLandsWindowService.getInstance(resumedActivity.getDisplayId()) == null) {
            return false;
        }
        return VivoMultiLandsWindowService.getInstance(resumedActivity.getDisplayId()).shouldSkipPausingForMultiLandscape(resumedActivity, next);
    }

    public boolean clearTaskForMultiLandscape(ActivityRecord newR, ActivityRecord boundaryActivity, int launchMode, ActivityRecord currentActivity) {
        if (VivoMultiLandsWindowService.getInstance(currentActivity.getDisplayId()) == null) {
            return false;
        }
        return VivoMultiLandsWindowService.getInstance(currentActivity.getDisplayId()).clearTaskForMultiLandscape(newR, boundaryActivity, launchMode, currentActivity);
    }

    public void changeTaskDragFullSideIfNeed(Task task, ActivityRecord boundaryActivity) {
        if (VivoMultiLandsWindowService.getInstance(boundaryActivity.getDisplayId()) == null) {
            return;
        }
        VivoMultiLandsWindowService.getInstance(boundaryActivity.getDisplayId()).changeTaskDragFullSideIfNeed(task, boundaryActivity);
    }

    public boolean isScaleApp(String packageName) {
        if (packageName == null || VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()) == null) {
            return false;
        }
        return VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()).isScaleApp(packageName);
    }

    public boolean isMiddle(ActivityRecord activity, Rect middleRect) {
        if (activity == null || VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()) == null) {
            return false;
        }
        return VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()).isMiddle(activity, middleRect);
    }

    public void changeOrientationForMultiWin(Configuration inOutConfig, float density) {
        if (VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()) != null) {
            VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()).changeOrientationForMultiWin(this.mTask, inOutConfig, density);
        }
    }

    public boolean withSecureWindowInMultiLands() {
        if (VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()) != null && VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()).withSecureWindowInMultiLands(this.mTask)) {
            return true;
        }
        return false;
    }

    public boolean isMWAttachedPage(ActivityRecord activity) {
        if (activity != null && VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()) != null && VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()).isPackageEnableMultiLands(activity.packageName) && VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()).isAttachedPage(activity)) {
            return true;
        }
        return false;
    }

    public void removeAttachedActivityWhenTransitionReady() {
        VSlog.i(this.TAG, "removeAttachedActivityWhenTransitionReady1 mTask: " + this.mTask);
        PerfThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoTaskImpl$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$removeAttachedActivityWhenTransitionReady$0();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$removeAttachedActivityWhenTransitionReady$0() {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()) != null) {
                    VSlog.i(this.TAG, "removeAttachedActivityWhenTransitionReady mTask: " + this.mTask);
                    VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()).removeAttachedActivity(this.mTask, true, true);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public boolean isMiddleMultilandsTask() {
        final VivoMultiLandsWindowService mlService = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        return mlService != null && mlService.isInPadMode() && this.mTask.inVivoMagicWindowingMode() && this.mTask.getActivity(new Predicate() { // from class: com.android.server.wm.VivoTaskImpl$$ExternalSyntheticLambda1
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoTaskImpl.lambda$isMiddleMultilandsTask$1(mlService, (ActivityRecord) obj);
            }
        }) == null;
    }

    static /* synthetic */ boolean lambda$isMiddleMultilandsTask$1(VivoMultiLandsWindowService mlService, ActivityRecord r) {
        return (r.finishing || mlService.isMiddle(r)) ? false : true;
    }

    public void clipRoundCornerForFreeForm(boolean clipCorner, Rect crop, SurfaceControl.Transaction transaction) {
        clipRoundCornerForFreeForm(clipCorner, crop, transaction, false);
    }

    public void clipRoundCornerForFreeForm(boolean clipCorner, Rect crop, SurfaceControl.Transaction transaction, boolean ignoreVisibility) {
        if ((this.mIsFreeformDragResizing && transaction == null && crop == null) || this.mTask.getDisplayArea() == null) {
            return;
        }
        SurfaceControl.Transaction transaction2 = transaction == null ? this.mTask.getSyncTransaction() : transaction;
        if (crop == null || crop.isEmpty()) {
            this.mTmpBounds.set(this.mTask.getBounds());
            this.mTmpBounds.offsetTo(0, 0);
        } else {
            this.mTmpBounds.set(crop);
        }
        if (clipCorner && isVivoFreeformTask() && this.mTask.getSurfaceControl() != null && ((this.mTask.isVisible() || ignoreVisibility) && this.mTask.getDisplayArea() != null && !this.mService.mWindowManager.hasRecentAnimation())) {
            transaction2.setCrop(this.mTask.getSurfaceControl(), this.mTmpBounds);
            if (VivoFreeformUtils.isSpecailProductName() && this.mTask.getTopMostActivity() != null && this.mTask.getTopMostActivity().mActivityComponent != null && VivoFreeformUtils.LIST_NEED_NOT_CROP_CORNER_ACTIVITY_FREEFORM.contains(this.mTask.getTopMostActivity().mActivityComponent.flattenToShortString())) {
                VivoFreeformUtil.setG2CornerRadius(transaction2, this.mTask.getSurfaceControl(), 0.0f);
            } else if (this.mTask.inVivoFreeformWindowingMode()) {
                VivoFreeformUtil.setG2CornerRadius(transaction2, this.mTask.getSurfaceControl(), sFreeformClipCornerRadius);
            } else {
                VivoFreeformUtil.setG2CornerRadius(transaction2, this.mTask.getSurfaceControl(), sFreeformClipCornerRadius * this.mTask.getDisplayArea().getVivoFreeformTaskScale(this.mTask));
            }
            this.mIsFreeformClipCornerEnabled = true;
            VSlog.i(this.TAG, "freeformRoundCorner: showed for task: " + this.mTask + " with radius: " + (sFreeformClipCornerRadius * this.mTask.getDisplayArea().getVivoFreeformTaskScale(this.mTask)) + " rect:" + this.mTmpBounds);
            return;
        }
        if (this.mIsFreeformClipCornerEnabled && this.mTask.getSurfaceControl() != null && !isVivoFreeformTask()) {
            VivoFreeformUtil.setG2CornerRadius(transaction2, this.mTask.getSurfaceControl(), 0.0f);
            this.mIsFreeformClipCornerEnabled = false;
        }
    }

    private void initFreeFormDecorationParams() {
        if (FtBuild.getRomVersion() >= 13.0f && !VivoFreeformUtils.sIsPadDevice) {
            sFreeformClipCornerRadius = this.mService.mContext.getResources().getDimensionPixelSize(51118918);
        } else if (VivoFreeformUtils.sIsPadDevice) {
            sFreeformClipCornerRadius = this.mService.mContext.getResources().getDimensionPixelSize(51118917);
        } else {
            sFreeformClipCornerRadius = this.mService.mContext.getResources().getDimensionPixelSize(51118916);
        }
        sFreeformClipCornerRadius -= 6;
        initGlobalShadowSettingsForFreeform();
        setGlobalShadowSettingsForFreeform(false);
    }

    private void initGlobalShadowSettingsForFreeform() {
        sOriginLightingParams = this.mService.mContext.obtainStyledAttributes(null, R.styleable.Lighting, 0, 0);
        sOriginLightY = sOriginLightingParams.getDimension(3, 0.0f);
        sOriginLightZ = sOriginLightingParams.getDimension(4, 0.0f);
        sOriginLightRadius = sOriginLightingParams.getDimension(2, 0.0f);
        sOriginAmbientShadowAlpha = sOriginLightingParams.getFloat(0, 0.0f);
        sOriginSpotShadowAlpha = sOriginLightingParams.getFloat(1, 0.0f);
        sLightY = this.mService.mContext.getResources().getDimensionPixelSize(51118296);
        sLightZ = this.mService.mContext.getResources().getDimensionPixelSize(51118297);
        sLightRadius = this.mService.mContext.getResources().getDimensionPixelSize(51118295);
        sAmbientShadowAlpha = this.mService.mContext.getResources().getInteger(50987019);
        sSpotShadowAlpha = this.mService.mContext.getResources().getInteger(50987020);
        sFreeFormShadowRadiusInDP = this.mService.mContext.getResources().getInteger(50987018);
    }

    public void setGlobalShadowSettingsForFreeform(boolean force) {
        float[] ambientColor = {0.0f, 0.0f, 0.0f, sAmbientShadowAlpha / 255.0f};
        float[] spotColor = {0.0f, 0.0f, 0.0f, sSpotShadowAlpha / 255.0f};
        SurfaceControl.setGlobalShadowSettings(ambientColor, spotColor, sLightY, sLightZ, sLightRadius);
        VSlog.i(this.TAG, "setGlobalShadowSettingsForFreeform");
    }

    public void resetGlobalShadowSettingsForFreeform(boolean force) {
        if (!force) {
            if (!this.mTask.mWmService.isInVivoFreeform()) {
                if (this.mTask.getVivoInjectInstance() != null && this.mTask.getVivoInjectInstance().isFreeformExitToFullscreenWithoutGesture()) {
                    return;
                }
            } else {
                return;
            }
        }
        float[] ambientColor = {0.0f, 0.0f, 0.0f, sOriginAmbientShadowAlpha};
        float[] spotColor = {0.0f, 0.0f, 0.0f, sOriginSpotShadowAlpha};
        SurfaceControl.setGlobalShadowSettings(ambientColor, spotColor, sOriginLightY, sOriginLightZ, sOriginLightRadius);
        VSlog.i(this.TAG, "resetGlobalShadowSettingsForFreeform");
    }

    private boolean isVivoFreeformTask() {
        return this.mService.mWindowManager.isVivoFreeformValid() && this.mService.mWindowManager.isInVivoFreeform() && this.mTask.inVivoFreeformWindowingMode();
    }

    public boolean shouldEnableFreeformShadow() {
        return true;
    }

    public int getFreeformCornerRadius() {
        return sFreeformClipCornerRadius;
    }

    public int getFreeformCornerRadiusWithScale() {
        if (this.mTask != null && this.mTask.getDisplayArea() != null && isVivoFreeformTask()) {
            return (int) (sFreeformClipCornerRadius * this.mTask.getDisplayArea().getVivoFreeformTaskScale(this.mTask));
        }
        return 0;
    }

    public int getFreeformShadowRadius() {
        if (this.mTask.getDisplayContent() != null && this.mTask.getDisplayContent().getDisplayMetrics() != null) {
            return (int) TypedValue.applyDimension(1, sFreeFormShadowRadiusInDP, this.mTask.getDisplayContent().getDisplayMetrics());
        }
        return 0;
    }

    public int getFreeformShadowRadiusInDP() {
        return sFreeFormShadowRadiusInDP;
    }

    public boolean isFreeformClipCornerEnabled() {
        return this.mIsFreeformClipCornerEnabled;
    }

    public boolean isFreeformShadowEnabled() {
        return this.mIsFreeformShadowEnabled;
    }

    public boolean isFreeformDragResizing() {
        return this.mIsFreeformDragResizing;
    }

    public void setFreeformDragResizing(boolean dragResizing) {
        this.mIsFreeformDragResizing = dragResizing;
    }

    public boolean hasDrawnWindowForVivoFreeform() {
        if (!this.mService.isVivoFreeformValid() || !this.mTask.inVivoFreeformWindowingMode()) {
            return false;
        }
        boolean hasVisibleChildren = this.mTask.getActivity(new Predicate() { // from class: com.android.server.wm.VivoTaskImpl$$ExternalSyntheticLambda5
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return this.f$0.lambda$hasDrawnWindowForVivoFreeform$2((ActivityRecord) obj);
            }
        }) != null;
        return hasVisibleChildren;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$hasDrawnWindowForVivoFreeform$2(ActivityRecord activityRecord) {
        if (activityRecord == null || ((!activityRecord.occludesParent() && this.mTask.getChildCount() > 1) || !activityRecord.isVisible())) {
            return false;
        }
        WindowState window = activityRecord.findMainWindow(false);
        boolean isKeyguardGoingAway = this.mTask.getDisplayContent() != null && this.mTask.getDisplayContent().isKeyguardGoingAway();
        if (window != null) {
            return window.isVisibleNow() || isKeyguardGoingAway;
        }
        return false;
    }

    public boolean isFreeformExitToFullscreen() {
        return this.isFreeformExitToFullscreen;
    }

    public void setFreeformExitToFullscreen(boolean freeformExitToFullscreen) {
        this.isFreeformExitToFullscreen = freeformExitToFullscreen;
    }

    public boolean isFreeformExitToFullscreenWithGesture() {
        return this.isFreeformExitToFullscreenWithGesture;
    }

    public void setFreeformExitToFullscreenWithGesture(boolean freeformExitToFullscreenWithGesture) {
        this.isFreeformExitToFullscreenWithGesture = freeformExitToFullscreenWithGesture;
    }

    public boolean isFreeformExitToFullscreenWithoutGesture() {
        return this.isFreeformExitToFullscreenWithoutGesture;
    }

    public void setFreeformExitToFullscreenWithoutGesture(boolean freeformExitToFullscreenWithoutGesture) {
        this.isFreeformExitToFullscreenWithoutGesture = freeformExitToFullscreenWithoutGesture;
    }

    public void setFreeformSnapShot(ScreenCapture.ScreenshotHardwareBuffer freeformSnapShot) {
        this.mFreeformSnapShot = freeformSnapShot;
    }

    public ScreenCapture.ScreenshotHardwareBuffer getFreeformSnapShot() {
        return this.mFreeformSnapShot;
    }

    public void updateDimsForVivoFreeform() {
    }

    public void setVivoFreeformAnimationType(int type) {
        VSlog.d(this.TAG, "setVivoFreeformAnimationType:" + type);
        if (this.mTask.getDisplayArea() != null && this.mTask.inVivoFreeformWindowingMode() && this.mTask.getDisplayArea().isVivoFreeformRootTask(this.mTask)) {
            VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().setVivoFreeformAnimationType(this.mTask, type);
        }
    }

    public int getVivoFreeformAnimationType() {
        if (this.mTask.getDisplayArea() != null && this.mTask.inVivoFreeformWindowingMode() && this.mTask.getDisplayArea().isVivoFreeformRootTask(this.mTask)) {
            return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformAnimationType(this.mTask);
        }
        return 0;
    }

    public void setExitingFreeformToFullScreen(boolean exiting, int from) {
        this.exitingFreeformToFullScreen = exiting;
        this.fromWhich = from;
    }

    public boolean isExitingFreeformToFullScreen(int from) {
        return this.exitingFreeformToFullScreen && this.fromWhich == from;
    }

    public boolean isExitingFreeformToFullScreen() {
        return this.exitingFreeformToFullScreen;
    }

    public int fromWhichToFullScreen() {
        if (getVivoFreeFormTaskStartMode() != -1) {
            return 1;
        }
        return 0;
    }

    public void setVivoFreeFormTaskStartMode(int mode) {
        this.mTaskStartMode = mode;
    }

    public int getVivoFreeFormTaskStartMode() {
        return this.mTaskStartMode;
    }

    public void sendResults(TaskFragment task, ActivityRecord next) {
        ArrayList<ResultInfo> a = next.results;
        if (a == null || a.isEmpty() || !(a.get(0) instanceof ActivityResult)) {
            return;
        }
        ActivityRecord from = ((ActivityResult) a.get(0)).mFrom;
        if (task.asTask() != null && from != null && !TextUtils.equals(from.packageName, next.packageName) && from.getVivoFreeFormStartMode() == 1 && this.mService.isVivoFreeformValid() && from.finishing && from.inVivoFreeformWindowingMode()) {
            try {
                ClientTransaction transaction = ClientTransaction.obtain(next.app.getThread());
                if (!next.finishing) {
                    VSlog.d(this.TAG, "Delivering results from " + from + " to " + next);
                    transaction.addTransactionItem(ActivityResultItem.obtain(next.token, a));
                }
                task.mAtmService.getLifecycleManager().scheduleTransaction(transaction);
                next.results = null;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public boolean isMovingToDefaultMiniFreeformRect() {
        return this.mIsMovingToDefaultMiniFreeformRect;
    }

    public void setIsMovingToDefaultMiniFreeformRect(boolean isMovingToDefaultMiniFreeformRect) {
        VSlog.d(this.TAG, "setIsMovingToDefaultMiniFreeformRect=" + isMovingToDefaultMiniFreeformRect + ",task=" + this.mTask);
        this.mIsMovingToDefaultMiniFreeformRect = isMovingToDefaultMiniFreeformRect;
    }

    public void cancelMiniFreeformShowAnimIfNeed() {
        this.mService.mWindowManager.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoTaskImpl.3
            @Override // java.lang.Runnable
            public void run() {
                VivoFreeFormAnimationAdapter vivoFreeFormAnimationAdapter;
                WindowManagerGlobalLock windowManagerGlobalLock = VivoTaskImpl.this.mService.mWindowManager.mGlobalLock;
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (windowManagerGlobalLock) {
                    try {
                        if (VivoTaskImpl.this.mTask.mSurfaceAnimator != null && VivoTaskImpl.this.mTask.mSurfaceAnimator.hasLeash() && VivoTaskImpl.this.mTask.mSurfaceAnimator.getAnimationType() == 32768 && (vivoFreeFormAnimationAdapter = (VivoFreeFormAnimationAdapter) VivoTaskImpl.this.mTask.getAnimation()) != null && vivoFreeFormAnimationAdapter.getSubAnimator() != null && vivoFreeFormAnimationAdapter.getSubAnimType() == VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MINI_FREEFORM_SHOW && vivoFreeFormAnimationAdapter.getSubAnimator().isRunning()) {
                            VSlog.d(VivoTaskImpl.this.TAG, "cancel mini show anim");
                            vivoFreeFormAnimationAdapter.getSubAnimator().cancel();
                        }
                    } catch (Throwable th) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            }
        });
    }

    public void setIsFreeformMaximizing(boolean isFreeformMaximizing) {
        this.mIsFreeformMaximizing = isFreeformMaximizing;
        VSlog.d(this.TAG, "setIsFreeformMaximizing isFreeformAndMinimized:" + isFreeformMaximizing + " task:" + this.mTask);
    }

    public boolean isFreeformMaximizing() {
        return this.mIsFreeformMaximizing;
    }

    public void setFreeFormSwitchingState(int state) {
        this.mFreeFormSwitchState = state;
    }

    public int getFreeFormSwitchingState() {
        return this.mFreeFormSwitchState;
    }

    public boolean isUnMinimizedVivoFreeformFromLauncher() {
        if (this.mTask.getDisplayArea() != null && this.mTask.inVivoFreeformWindowingMode() && this.mTask.getDisplayArea().isVivoFreeformRootTask(this.mTask)) {
            return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().isUnMinimizedVivoFreeformFromLauncher(this.mTask);
        }
        return false;
    }

    public void setUnMinimizedVivoFreeformFromLauncher(boolean isFromLauncher) {
        VSlog.d(this.TAG, "setUnMinimizedVivoFreeformFromLauncher: " + isFromLauncher);
        if (this.mTask.getDisplayArea() != null && this.mTask.inVivoFreeformWindowingMode() && this.mTask.getDisplayArea().isVivoFreeformRootTask(this.mTask)) {
            VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().setUnMinimizedVivoFreeformFromLauncher(this.mTask, isFromLauncher);
        }
    }

    public void updateFreeformBoundsWhenResize() {
    }

    public void updateShadowsRadiusForVivoFreeform(SurfaceControl.Transaction pendingTransaction) {
        if (this.mTask == null || !this.mTask.inVivoFreeformWindowingMode() || !this.mTask.isRootTask() || this.mTask.getSurfaceControl() == null || !this.mTask.getSurfaceControl().isValid()) {
            return;
        }
        float newShadowRadius = getShadowRadius();
        SurfaceControl.Transaction t = pendingTransaction == null ? new SurfaceControl.Transaction() : pendingTransaction;
        VSlog.d(this.TAG, "clip corner, radius = " + newShadowRadius + " this:" + this.mTask);
        if (newShadowRadius > 0.0f) {
            clipRoundCornerForFreeForm(true, null, t);
        }
        t.setShadowRadius(this.mTask.getSurfaceControl(), newShadowRadius);
        TransitionController controller = this.mTask.mTransitionController;
        int transitionType = controller.getCollectingTransitionType();
        if (this.mTask.inVivoFreeformWindowingMode() && this.mTask.getTaskDisplayArea() != null && transitionType != 1508) {
            float scale = this.mTask.getTaskDisplayArea().getVivoFreeformTaskScale(this.mTask);
            Rect displayBounds = this.mTask.getTaskDisplayArea().getVivoFreeformTaskDisplayBounds(this.mTask);
            t.setPosition(this.mTask.getSurfaceControl(), displayBounds.left, displayBounds.top);
            t.setMatrix(this.mTask.getSurfaceControl(), scale, 0.0f, 0.0f, scale);
        }
        if (pendingTransaction == null) {
            t.apply();
        }
    }

    private float getShadowRadius() {
        int elevation = 0;
        if (hasDrawnWindowForVivoFreeform()) {
            elevation = getFreeformShadowRadiusInDP();
        }
        return WindowManagerService.dipToPixel(elevation, this.mTask.getDisplayContent().getDisplayMetrics());
    }

    public void scaleToDisplayBounds(Rect out) {
        this.mService.mWindowManager.scaleToDisplayBounds(out, this.mTask);
    }

    public VivoFreeformTaskInfo fillVivoFreeformInfo(VivoFreeformTaskInfo vivoFreeformTaskInfo) {
        Task rootTask = this.mTask.getRootTask();
        if (rootTask == null) {
            return vivoFreeformTaskInfo;
        }
        TaskDisplayArea displayArea = rootTask.getDisplayArea();
        if (rootTask.inVivoFreeformWindowingMode()) {
            vivoFreeformTaskInfo.mTaskId = this.mTask.mTaskId;
            String[] strArrSplit = this.mTask.affinity != null ? this.mTask.affinity.split(VivoWmsFoldUiUtil.COLON_SEPARATOR) : null;
            if (strArrSplit != null && strArrSplit.length > 1) {
                vivoFreeformTaskInfo.mAffinity = strArrSplit[1];
            } else {
                vivoFreeformTaskInfo.mAffinity = "";
            }
            vivoFreeformTaskInfo.freeformScale = displayArea != null ? displayArea.getVivoFreeformTaskScale(rootTask) : 1.0f;
            vivoFreeformTaskInfo.mDisplayBounds = displayArea != null ? displayArea.getVivoFreeformTaskDisplayBounds(rootTask) : new Rect();
            vivoFreeformTaskInfo.mFreeformShellState.putAll(this.mFreeformShellState);
            vivoFreeformTaskInfo.mFreeformShellState.putBoolean("in_mini_mode", this.mTask.isVivoFreeformMiniWindowMode());
            VivoFreeformTaskController vivoFreeformTaskController = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController();
            VivoFreeformTask vivoFreeformTask = vivoFreeformTaskController.getVivoFreeformTask(this.mTask);
            boolean zIsVivoLandscapeFreeformMode = vivoFreeformTaskController.isVivoLandscapeFreeformMode(this.mTask);
            if (vivoFreeformTask == null) {
                zIsVivoLandscapeFreeformMode = this.mService.mWindowManager.getPendingLandscapeFreeformMode();
                VSlog.d(this.TAG, "mTask " + this.mTask + " has not been attached to VivoFreeformTaskController$mVivoFreeformTasks, depend on pending: " + zIsVivoLandscapeFreeformMode);
            }
            vivoFreeformTaskInfo.mFreeformShellState.putBoolean("in_land_mode", zIsVivoLandscapeFreeformMode);
            vivoFreeformTaskInfo.mFreeformShellState.putBoolean("task_appeared_sent", rootTask.mTaskAppearedSent);
            vivoFreeformTaskInfo.mFreeformShellState.putInt("special_freeform_mode", this.mTask.mBindedWithGptMaskLayer ? 1 : 0);
        }
        return vivoFreeformTaskInfo;
    }

    public void setFreeformShellState(Bundle other, boolean clear) {
        if (clear) {
            this.mFreeformShellState.clear();
        }
        if (other != null) {
            this.mFreeformShellState.putAll(other);
        }
    }

    public Bundle getFreeformShellState() {
        return this.mFreeformShellState;
    }

    public void setAnimChangeInfo(Rect fromBound, Rect toBound, int operationType) {
        VSlog.d(this.TAG, "setAnimChangeBound: fromBound = " + fromBound + ", toBound = " + toBound + ", type = " + operationType);
        this.mFromAnimBound = new Rect(fromBound);
        this.mToAnimBound = new Rect(toBound);
        this.mAnimOperationType = operationType;
    }

    public Pair<Rect, Rect> getAnimChangeBounds() {
        return new Pair<>(this.mFromAnimBound, this.mToAnimBound);
    }

    public int getAnimOperationType() {
        return this.mAnimOperationType;
    }

    public void setStartChangeBounds(Rect bounds) {
        this.mStartChangeBounds = new Rect(bounds);
    }

    public Rect getStartChangeBounds() {
        return new Rect(this.mStartChangeBounds);
    }

    public boolean isClosingFreeform() {
        return this.isClosingFreeform;
    }

    public void setClosingFreeform(boolean closing) {
        if (VivoFreeformUtil.DEBUG && this.isClosingFreeform != closing) {
            VSlog.d(this.TAG, this.mTask + " setClosingFreeform < from " + this.isClosingFreeform + "  to " + closing + "  > ", new Throwable("setClosingFreeform"));
        }
        this.isClosingFreeform = closing;
    }

    public boolean isFreeformTaskAnimating() {
        return this.isFreeformTaskAnimating;
    }

    public void setFreeformTaskAnimating(boolean animating) {
        if (VivoFreeformUtil.DEBUG && this.isFreeformTaskAnimating != animating) {
            VSlog.d(this.TAG, this.mTask + " isFreeformTaskAnimating < from " + this.isFreeformTaskAnimating + "  to " + animating + "  > ", new Throwable("setFreeformTaskAnimating"));
        }
        this.isFreeformTaskAnimating = animating;
    }

    public int getVivoFreeformTransitType(String reason, Task task, int pendingWindowingMode) {
        Task rootTask = task != null ? task.getRootTask() : null;
        if (rootTask == null) {
            return -1;
        }
        int type = -1;
        boolean inVivoFreeform = rootTask.inVivoFreeformWindowingMode();
        boolean pendingVivoFreeform = WindowConfiguration.isVivoFreeformWindowingMode(pendingWindowingMode);
        if ("moveTaskToBack".equals(reason)) {
            if (isFreeformMinimizing() && inVivoFreeform) {
                type = 1502;
            } else if (inVivoFreeform) {
                type = VivoSplitScreenManagerService.VIVO_RESTRICTION_LIST_APP_DISABLED_APP;
            }
        } else if ("findTaskToMoveToFront".equals(reason) && ((inVivoFreeform && (!rootTask.isVisible() || rootTask.isFreeformAndMinimized())) || pendingVivoFreeform)) {
            type = 1500;
        }
        if (type != -1) {
            VSlog.d(this.TAG, "getTransitType = " + WindowManager.transitTypeToString(type) + " for " + reason + "  taskId = " + rootTask.mTaskId + " caller = " + Debug.getCallers(5));
        }
        return type;
    }

    public void prepareWhenFreeformToBack(Task task, Transition transition, boolean hasActiveSync) {
        if (task.inVivoFreeformWindowingMode()) {
            if (transition != null && (((transition.getFlags() & 4194304) != 0 || transition.mType == 1506) && task.mNeedsZBoost)) {
                task.mNeedsZBoost = false;
            }
            if (task.isAlwaysOnTop()) {
                task.setAlwaysOnTop(false);
            }
            if (hasActiveSync && transition.mType == 1501) {
                transition.collect(task);
                transition.setVivoFreeformKnownChange(task);
            }
            if (transition != null && transition.mType == 1502) {
                Bundle bundle = task.mWmService.getVivoInjectInstance() != null ? task.mWmService.getVivoInjectInstance().getMinimizeFreeFormAnimIconInfo(task.getRootTaskId()) : null;
                if (bundle != null && bundle.getBoolean("moveOutScreen", false)) {
                    transition.collect(task);
                    transition.setVivoFreeformKnownChange(task);
                }
            }
            task.startPausing(false, false, (ActivityRecord) null, "FreeformToBack");
        }
    }

    public boolean isDoubleTapFreeformToFullScreen() {
        return this.mIsDoubleTapFreeformToFullScreen;
    }

    public void setDoubleTapFreeformToFullScreen(boolean doubleTapFreeformToFullScreen) {
        this.mIsDoubleTapFreeformToFullScreen = doubleTapFreeformToFullScreen;
    }

    public void setVivoFreeformStartInfo(Bundle b) {
        this.mVivoFreeformStartInfo = b;
        if (this.mVivoFreeformStartInfo != null) {
            float pendingScale = this.mVivoFreeformStartInfo.getFloat("pending_scale", -1.0f);
            int pendingType = this.mVivoFreeformStartInfo.getInt("pending_type", -1);
            if (pendingScale != -1.0f) {
                this.mService.mWindowManager.setPendingFreeformScale(pendingScale);
            }
            if (pendingType != VivoFreeformTask.Type.NORMAL.ordinal()) {
                this.mService.setPrevVivoFreeformTask((Task) null);
            }
        }
    }

    public Bundle getVivoFreeformStartInfo() {
        return this.mVivoFreeformStartInfo;
    }

    public Point getLastFlingSurfacePosition() {
        return this.mLastFlingSurfacePosition;
    }

    public ActivityRecord getTopActivityWithNonWindowState() {
        return this.mTask.getActivity(new Predicate() { // from class: com.android.server.wm.VivoTaskImpl$$ExternalSyntheticLambda7
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoTaskImpl.lambda$getTopActivityWithNonWindowState$3((ActivityRecord) obj);
            }
        });
    }

    static /* synthetic */ boolean lambda$getTopActivityWithNonWindowState$3(ActivityRecord r) {
        WindowState win = r.findMainWindow(false);
        return win != null;
    }

    public SurfaceControl getRatioSurface() {
        return this.mRatioBackSurface;
    }

    public void setRatioSurface(SurfaceControl surface) {
        this.mRatioBackSurface = surface;
    }

    public void setLastRatioBounds(Rect bounds) {
        this.mLastRatioBounds.set(bounds);
    }

    public Rect getLastRatioBounds() {
        return this.mLastRatioBounds;
    }

    public void setTFFocusedInCustomEmbedding(final TaskFragment taskFragment, ActivityRecord ar, boolean needFocusAr) {
        if (taskFragment == null || taskFragment.mCustomEmbeddingMode == 0 || !taskFragment.getConfiguration().windowConfiguration.isEmbedding() || !hasChildInCustomEmbeddingMode()) {
            return;
        }
        if (VivoMwUtils.LOG_SWITCH) {
            VSlog.d(this.TAG, "setTFFocusedInCustomEmbedding, tf=" + taskFragment + ", ar=" + ar + " callers:" + Debug.getCallers(8));
        }
        this.mTask.forAllLeafTaskFragments(new Predicate() { // from class: com.android.server.wm.VivoTaskImpl$$ExternalSyntheticLambda6
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return this.f$0.lambda$setTFFocusedInCustomEmbedding$4(taskFragment, (TaskFragment) obj);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$setTFFocusedInCustomEmbedding$4(TaskFragment taskFragment, TaskFragment tf) {
        if (tf != null && tf == taskFragment && this.mTask.getTopChild() != taskFragment) {
            this.mTask.positionTopSlientForCustomEmbedding(tf);
            return true;
        }
        return false;
    }

    public int getChildCustomEmbeddingMode() {
        final TaskFragment[] tmpArray = new TaskFragment[1];
        this.mTask.forAllLeafTaskFragments(new Predicate() { // from class: com.android.server.wm.VivoTaskImpl$$ExternalSyntheticLambda0
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoTaskImpl.lambda$getChildCustomEmbeddingMode$5(tmpArray, (TaskFragment) obj);
            }
        });
        VSlog.d(this.TAG, "getChildCustomEmbeddingMode, task=" + this.mTask + ", tmpArray[0]=" + tmpArray[0]);
        if (tmpArray[0] != null) {
            return tmpArray[0].mCustomEmbeddingMode;
        }
        return 0;
    }

    static /* synthetic */ boolean lambda$getChildCustomEmbeddingMode$5(TaskFragment[] tmpArray, TaskFragment tf) {
        tmpArray[0] = tf.mCustomEmbeddingMode > 0 ? tf : null;
        return tmpArray[0] != null;
    }

    public boolean hasChildInCustomEmbeddingMode() {
        return getChildCustomEmbeddingMode() > 0;
    }

    public IBinder getCustomEmbeddingFocusedTFToken() {
        if (hasChildInCustomEmbeddingMode() && this.mTask.getTopChild() != null && this.mTask.getTopChild().asTaskFragment() != null) {
            VSlog.d(this.TAG, "getCustomEmbeddingFocusedTFToken, task=" + this.mTask + ", top=" + this.mTask.getTopChild());
            return this.mTask.getTopChild().asTaskFragment().getFragmentToken();
        }
        return null;
    }

    public boolean hasChildInEmbeddingMode() {
        for (int i = this.mTask.mChildren.size() - 1; i >= 0; i--) {
            WindowContainer wc = (WindowContainer) this.mTask.mChildren.get(i);
            if (wc.asTaskFragment() != null && wc.getConfiguration().windowConfiguration.isEmbedding()) {
                VSlog.d(this.TAG, "hasChildInEmbeddingMode, task=" + this.mTask + ", wc=" + wc);
                return true;
            }
        }
        return false;
    }

    public void notifyRecentAnimationStatusForEmbedding(boolean start, int reorderMode) {
        if (!hasChildInEmbeddingMode()) {
            return;
        }
        boolean isKeyguardLocked = this.mService.mTaskSupervisor.getKeyguardController().isKeyguardLocked(this.mTask.getDisplayContent() != null ? this.mTask.getDisplayContent().getDisplayId() : 0);
        if (isKeyguardLocked) {
            clearTaskBackgroundForEmbedding();
            return;
        }
        if (start) {
            fillTaskBackgroundForEmbedding();
        } else if (reorderMode != 2) {
            clearTaskBackgroundForEmbedding();
        } else {
            Task topTask = this.mService.mRootWindowContainer.getTopMostTask();
            if (topTask != null && topTask.inVivoFreeformWindowingMode()) {
                topTask = this.mService.mRootWindowContainer.getTaskBelow(topTask);
            }
            if (topTask != this.mTask) {
                clearTaskBackgroundForEmbedding();
            }
        }
        VSlog.d(this.TAG, "notifyRecentAnimationStatusForEmbedding: start =" + start + ", task =" + this.mTask);
    }

    public void notifyRemoteAnimationStatusForEmbedding(boolean start) {
        if (!hasChildInEmbeddingMode()) {
            return;
        }
        if (!start) {
            clearTaskBackgroundForEmbedding();
        }
        VSlog.d(this.TAG, "notifyRemoteAnimationStatusForEmbedding: start =" + start + ", task =" + this.mTask);
    }

    public void fillTaskBackgroundForEmbedding() {
        if (!shouldEnterEmbeddingLogic() || !hasChildInEmbeddingMode() || this.mBgController == null) {
            return;
        }
        this.mBgController.fillTaskBackground();
    }

    public void updateNavDimForEmbbeding() {
        if (!hasChildInEmbeddingMode()) {
            removeNavDimForEmbbeding();
            return;
        }
        ActivityRecord topActivity = this.mTask.getTopActivity(false, true);
        if (topActivity != null && topActivity.getWindowingMode() == 1) {
            removeNavDimForEmbbeding();
        } else if (this.mBgController != null) {
            this.mBgController.updateNavBarDim(this.mTask.getConfiguration().isNightModeActive(), false);
        }
    }

    public boolean hasNavDimForEmbbeding() {
        return this.mBgController != null && this.mBgController.hasNavDim();
    }

    void removeNavDimForEmbbeding() {
        if (this.mBgController != null) {
            this.mBgController.removeNavDim();
        }
    }

    public void clearTaskBackgroundForEmbedding() {
        if (this.mBgController != null) {
            this.mBgController.clearTaskBackground();
        }
    }

    public void fillTaskBackgroundForEmbeddingTimeout() {
        this.mService.mWindowManager.mH.removeCallbacks(this.mFillBgForEmbeddingTimeoutRunnable);
        this.mService.mWindowManager.mH.postDelayed(this.mFillBgForEmbeddingTimeoutRunnable, 0L);
        VSlog.d(this.TAG, "fillTaskBackgroundForEmbeddingTimeout task = " + this.mTask);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$6() {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (hasChildInEmbeddingMode() && (this.mTask.getWindowingMode() == 1 || this.mTask.inVivoMultiTaskWindowingMode())) {
                    VSlog.d(this.TAG, "mFillBgForEmbeddingTimeoutRunnable task = " + this.mTask);
                    fillTaskBackgroundForEmbedding();
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public boolean shouldSkipUnfreezeWhenFromEmbeddingToFreeForm() {
        if (this.mTask.inVivoFreeformWindowingMode() && hasChildInEmbeddingMode()) {
            VSlog.d(this.TAG, "shouldSkipUnfreezeWhenFromEmbeddingToFreeForm task = " + this.mTask);
            return true;
        }
        return false;
    }

    public boolean shouldPauseBackTfFromBottomToTop(final TaskFragment top) {
        if (!shouldEnterEmbeddingLogic()) {
            return false;
        }
        boolean currentIsTop = top == this.mTask.getTopChild() && top.isEmbedded();
        if (!currentIsTop || !hasChildInEmbeddingMode()) {
            return false;
        }
        final int[] count = new int[1];
        final boolean[] bottomToTop = {false};
        this.mTask.forAllLeafTaskFragments(new Consumer() { // from class: com.android.server.wm.VivoTaskImpl$$ExternalSyntheticLambda4
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$shouldPauseBackTfFromBottomToTop$7(top, bottomToTop, count, (TaskFragment) obj);
            }
        }, true);
        VSlog.d(this.TAG, "shouldPauseBackTfFromBottomToTop: task=" + this.mTask + ", bottomToTop=" + bottomToTop[0]);
        return bottomToTop[0];
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$shouldPauseBackTfFromBottomToTop$7(TaskFragment top, boolean[] bottomToTop, int[] count, TaskFragment f) {
        ActivityRecord ar;
        if (top == f || bottomToTop[0] || (ar = f.getTopActivity(true, true)) == null) {
            return;
        }
        if (ar.finishing || ar.mIsEmbeddingTransitionActivity) {
            VSlog.d(this.TAG, "shouldPauseBackTfFromBottomToTop: ar=" + ar + ", f=" + f + ", count=" + count[0]);
            bottomToTop[0] = count[0] == 0;
        }
        count[0] = count[0] + 1;
    }

    public void onTaskFragmentCreated(TaskFragment tf) {
        if (!shouldEnterEmbeddingLogic()) {
            return;
        }
        int customMode = getChildCustomEmbeddingMode();
        if (customMode > 0) {
            tf.mCustomEmbeddingMode = customMode;
        }
        VSlog.d(this.TAG, "onTaskFragmentCreated: hasChildInEmbeddingMode = " + hasChildInEmbeddingMode());
        if (hasChildInEmbeddingMode()) {
            ActivityRecord permissionAr = null;
            int i = this.mTask.getChildCount() - 1;
            while (true) {
                if (i >= 0) {
                    WindowContainer wc = this.mTask.getChildAt(i);
                    ActivityRecord ar = wc != null ? wc.asActivityRecord() : null;
                    VSlog.d(this.TAG, "onTaskFragmentCreated: ar = " + ar + ", per=" + isPermissionActivity(ar));
                    if (ar == null || ar.finishing || !isPermissionActivity(ar)) {
                        i--;
                    } else {
                        permissionAr = ar;
                        break;
                    }
                } else {
                    break;
                }
            }
            if (permissionAr != null) {
                VSlog.d(this.TAG, "onTaskFragmentCreated: task=" + this.mTask + ", permissionAr=" + permissionAr);
                this.mTask.positionChildAt(Integer.MAX_VALUE, permissionAr, false);
            }
        }
    }

    private boolean isPermissionActivity(ActivityRecord r) {
        if (r == null || r.intent == null || r.intent.getComponent() == null) {
            return false;
        }
        return "com.android.permissioncontroller.permission.ui.GrantPermissionsActivity".equals(r.intent.getComponent().getClassName()) || "com.vivo.systemui.statusbar.notification.permission.activity.NotificationPermissionDialogActivity".equals(r.intent.getComponent().getClassName());
    }

    private boolean shouldEnterEmbeddingLogic() {
        ActivityRecord activityRecord = this.mTask.getTopMostActivity();
        if (isPermissionActivity(activityRecord)) {
            activityRecord = this.mTask.getBottomMostActivity();
        }
        if (activityRecord != null && !TextUtils.isEmpty(activityRecord.packageName)) {
            if (activityRecord.packageName.contains("com.alibaba.android.rimet") || activityRecord.packageName.contains("com.ss.android.lark")) {
                return true;
            }
            return false;
        }
        return false;
    }

    public void updateVivoOccludeStatus(ActivityRecord next) {
        if (next != null) {
            Slog.w(this.TAG, "occlude resumeTop canOccclude = " + this.mService.vivoCanOccludeKeyguard(next.packageName, next.isVivoOccludeKeyguard()) + " next.occlude = " + next.isVivoOccludeKeyguard());
            if (this.mService.mKeyguardController.isKeyguardLocked(0) && this.mService.vivoCanOccludeKeyguard(next.packageName, next.isVivoOccludeKeyguard())) {
                next.setVivoOccludeKeyguard(true);
            } else {
                next.setVivoOccludeKeyguard(false);
            }
        }
    }

    public boolean isSupportRemoveMlandsAsso() {
        ActivityRecord topActivity = this.mTask.topRunningActivityLocked();
        VivoMultiLandsWindowService mlService = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (topActivity == null || mlService == null) {
            return false;
        }
        String realPkgName = mlService.getRealPkgName(topActivity);
        if (topActivity.packageName != null && !topActivity.packageName.equals(realPkgName)) {
            VSlog.i(this.TAG, "isSupportRemoveMlandsAsso diff top package name: " + topActivity.packageName + ", real package name: " + realPkgName);
        }
        return mlService.isSupportRemoveMlandsAsso(realPkgName);
    }

    public boolean inMultiLandsDragFullMode() {
        VivoMultiLandsWindowService mlService = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (mlService == null) {
            return false;
        }
        return mlService.inDragFullscreenMode(this.mTask);
    }

    public void onTaskParentChangedForMultiLands(Task child, WindowContainer newParent, WindowContainer oldParent, boolean displayChanged) {
        boolean isSplitRootTask = true;
        if (child.getRootTask() != null && child.hasChildInEmbeddingMode()) {
            boolean enterMultiTask = newParent.inVivoMultiTaskWindowingMode() && !oldParent.inVivoMultiTaskWindowingMode();
            boolean exitMultiTask = !newParent.inVivoMultiTaskWindowingMode() && oldParent.inVivoMultiTaskWindowingMode();
            if (enterMultiTask || exitMultiTask) {
                fillTaskBackgroundForEmbedding();
                updateNavDimForEmbbeding();
            }
        }
        VivoMultiLandsWindowService mlService = VivoMultiLandsWindowService.getInstance(child.getDisplayId());
        VivoMultiLandsWindowService oldMlService = null;
        if (child.inVivoMagicWindowingMode() && oldParent != null && oldParent.getDisplayContent() != null) {
            oldMlService = VivoMultiLandsWindowService.getInstance(oldParent.getDisplayContent().getDisplayId());
        }
        if (mlService == null) {
            if (oldMlService != null) {
                VSlog.w(this.TAG, "onTaskParentChangedForMultiLands ExitMultiLands child=" + child);
                oldMlService.getModeSwitcher().exitMultiLandsMode(child);
                oldMlService.clearUIForTaskReparent(child);
                return;
            }
            return;
        }
        if (oldMlService != null && oldMlService != mlService && newParent != null) {
            oldMlService.clearUIForTaskReparent(child);
        }
        mlService.onTaskParentChangedForMultiLands(child, newParent, oldParent, displayChanged);
        boolean isMultiTaskRootTask = this.mTask.isRootTask() && this.mTask.inVivoMultiTaskWindowingMode();
        IVivoSplitScreenManager ssm = this.mService.getVivoSplitScreenManager();
        if (ssm == null || (!ssm.isSplitRootStageTask(this.mTask) && !ssm.isSplitMainStageTask(this.mTask) && !ssm.isSplitSideStageTask(this.mTask))) {
            isSplitRootTask = false;
        }
        if (this.mBgController == null && newParent != null && !isMultiTaskRootTask && !isSplitRootTask) {
            this.mBgController = new BackgroundController(this.mTask);
        }
        if (this.mMlDivider == null && newParent != null) {
            this.mMlDivider = new VivoMultiLandscapeDivider(mlService.mDisplayID);
            this.mMlDivider.init(new VivoMultiLandsDividerCallBackImpl(this.mTask), new VivoMultiLandsDividerTaskInfoManager(this.mTask));
            this.mMlDivider.updateDividerContext(mlService.getDividerContext());
        } else if (newParent != null && oldParent != newParent && oldMlService != mlService) {
            this.mMlDivider.updateDividerContext(mlService.getDividerContext());
        }
    }

    public void onPostTaskConfigurationChanged(Task task, Rect prevBounds, int prevWinMode, boolean prevNightModeActive, int prevOrientation, int prevLayoutDirection) {
        if (VivoMultiLandsWindowService.getInstance(task.getDisplayId()) != null) {
            VivoMultiLandsWindowService.getInstance(task.getDisplayId()).onPostTaskConfigurationChanged(task, prevBounds, prevWinMode, prevNightModeActive, prevOrientation, prevLayoutDirection);
        }
    }

    public void onPreTaskDispatchConfigurationChanged(Task task, Rect prevBounds, int prevWinMode, boolean prevNightModeActive, int prevOrientation, int prevLayoutDirection) {
        if (VivoMultiLandsWindowService.getInstance(task.getDisplayId()) != null) {
            VivoMultiLandsWindowService.getInstance(task.getDisplayId()).onPreTaskDispatchConfigurationChanged(task, prevBounds, prevWinMode, prevNightModeActive, prevOrientation, prevLayoutDirection);
        }
    }

    public void onPreSetTaskWindowingMode(Task task, int newWindowingMode) {
        if (VivoMultiLandsWindowService.getInstance(task.getDisplayId()) != null) {
            VivoMultiLandsWindowService.getInstance(task.getDisplayId()).onPreSetTaskWindowingMode(task, newWindowingMode);
        }
    }

    public VivoMultiLandscapeDivider getMlDivider() {
        return this.mMlDivider;
    }

    public IVivoMlTaskBgController getMlTaskBgController() {
        return this.mBgController;
    }

    public IVivoMultiLandsBoundsProvider getMultiLandsBoundsProvider() {
        return this.mMultiLandsBoundsProvider;
    }

    public int getDisplayIdForMultiLands() {
        return this.mTask.getDisplayId();
    }

    public boolean isTaskEnableMultiLands() {
        if (VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId()) == null) {
            return false;
        }
        VivoMultiLandsWindowService services = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        ActivityRecord topActivity = this.mTask.topRunningActivityLocked();
        String pkgName = services.getRealPkgName(topActivity);
        return services.isPackageEnableMultiLands(pkgName);
    }

    public boolean isMlandsAsso() {
        if (this.mTask.getTopLeafTask() == this.mTask) {
            return this.mIsMlandsAsso;
        }
        if (this.mTask.getTopLeafTask() != null) {
            return this.mTask.getTopLeafTask().isMlandsAsso();
        }
        return this.mIsMlandsAsso;
    }

    public void setMlandsAssoState(boolean asso) {
        this.mIsMlandsAsso = asso;
    }

    public boolean showRemoveMlandsAssoUi() {
        VivoMultiLandsWindowService service;
        ActivityRecord ar = this.mTask.topRunningActivityLocked();
        if (ar == null || !ar.inVivoMagicWindowingMode() || (service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId())) == null || service.isFullScreenActivity(ar) || service.getActvityByPosition(ar, 1, 0) == null) {
            return false;
        }
        return true;
    }

    public void onTaskRemoved() {
        clearTaskBackgroundForEmbedding();
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            service.onTaskRemoved(this.mTask);
        }
        this.mTask.mWmService.unRegisterVivoMlDividerTaskStateListener(this.mTask.mTaskId);
    }

    public void onStartingSurfaceRemoved() {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            service.getUI().removeTasksHasSplashOrMiddleSnapshot(this.mTask);
        }
    }

    public void setShellTaskPositioning(boolean positioning) {
        this.isShellTaskPositioning = positioning;
    }

    public boolean isShellTaskPositioning() {
        return this.isShellTaskPositioning;
    }

    public void setVivoFreeformImeAnimPositioning(boolean positioning) {
        this.isVivoFreeformImeAnimPositioning = positioning;
    }

    public boolean isVivoFreeformImeAnimPositioning() {
        return this.isVivoFreeformImeAnimPositioning;
    }

    public void adjustVivoFreeformBoundsForRotationChange(int fromRotation, int toRotation, boolean force) {
        if (VivoFreeformUtil.IS_FOS14() && !force) {
            return;
        }
        if (Math.abs(toRotation - fromRotation) % 2 == 0) {
            VSlog.d(this.TAG, "adjustVivoFreeformBoundsForRotationChange: is not landscape portrait change, no need to adjust");
            return;
        }
        Rect newDisplayBounds = VivoFreeformWindowManager.getInstance().getFreeformDefaultBoundsWhenOrientationChange(this.mTask, fromRotation, toRotation);
        if (newDisplayBounds == null || newDisplayBounds.isEmpty()) {
            return;
        }
        Rect tempTaskBounds = new Rect(newDisplayBounds);
        VivoFreeformWindowManager.getInstance().scaleForFreeformWindow(tempTaskBounds, new Rect(), this.mTask.getTopMostActivity(), false);
        tempTaskBounds.offsetTo(0, 0);
        this.mTask.setBounds(tempTaskBounds);
        Slog.d(this.TAG, "adjustVivoFreeformBoundsForRotationChange fromRotation:" + fromRotation + " toRotation:" + toRotation + " tempTaskBounds:" + tempTaskBounds + " newDisplayBounds:" + newDisplayBounds + " scale:" + this.mService.mWindowManager.getPendingFreeformScale() + " mini:" + this.mTask.isVivoFreeformMiniWindowMode() + " this:" + this.mTask);
        VivoFreeformTaskInfo taskInfo = new VivoFreeformTaskInfo();
        taskInfo.mTaskId = this.mTask.mTaskId;
        taskInfo.freeformScale = this.mService.mWindowManager.getPendingFreeformScale();
        taskInfo.mDisplayBounds = newDisplayBounds;
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().updateVivoFreeformTaskInfo(this.mTask, taskInfo);
        VivoFreeformWindowManager.getInstance().updateVivoFreeformGuide(this.mTask, taskInfo);
        if (this.mTask.mDisplayContent != null) {
            this.mTask.mDisplayContent.triggerFloatWindowConfigurationChanged(this.mTask, "adjustVivoFreeformBoundsForRotationChange");
        }
    }

    public boolean isFreeformInsetsChanged() {
        return this.isFreeformInsetsChanged;
    }

    public void setFreeformInsetsChanged(boolean changed) {
        this.isFreeformInsetsChanged = changed;
    }

    public boolean isOrientationChange() {
        return this.isFreeformOrientationChanged;
    }

    public void setOrientationChange(boolean changed) {
        this.isFreeformOrientationChanged = changed;
    }

    public void hideImeForVivoFreeformIfNeed(String reason) {
        if (this.mTask == null || !this.mTask.inVivoFreeformWindowingMode() || !this.mTask.isRootTask()) {
            return;
        }
        VSlog.d(this.TAG, "hideImeForVivoFreeformIfNeed:mTask = " + this.mTask);
        DisplayContent displayContent = this.mTask.getRootTask().getDisplayContent();
        displayContent.hideInputMethodForVivoFreeformIfNeed(true);
    }

    public void computeVivoFreeFormConfigOverrides(Configuration resolvedConfig, Configuration newParentConfig) throws Resources.NotFoundException {
        if (this.mTask.mDisplayContent == null || !this.mTask.isRootTask() || newParentConfig == null) {
            return;
        }
        ActivityRecord topApp = this.mTask.getTopRealVisibleActivity();
        int rotation = newParentConfig.windowConfiguration.getRotation();
        boolean isFoldDev = "foldable".equals(FtDeviceInfo.getDeviceType());
        boolean isPadDev = "tablet".equals(FtDeviceInfo.getDeviceType());
        boolean isFoldSecondary = isFoldDev && "local:secondary".equals(this.mTask.mDisplayContent.mCurrentUniqueDisplayId);
        Transition t = this.mTask.mTransitionController.mFinishingTransition;
        boolean toFullScreen = this.mTask.isExitingFreeformToFullScreen() && this.mTask.isVisibleRequested() && topApp != null && topApp.getState() == ActivityRecord.State.RESUMED && VivoFreeformUtil.isMaximizeTransition(this.mTask.mTransitionController.getCollectingTransitionType());
        if (t == null || t.mType != 1501 || !this.mTask.mTransitionController.inFinishingTransition(this.mTask) || !this.mTask.isVisible() || this.mTask.isVisibleRequested() || topApp == null || topApp.getIsFromFreeform()) {
        }
        if (toFullScreen && this.mTask.getWindowingMode() == 1 && ((rotation == 1 || rotation == 3) && (("com.tencent.mm".equals(topApp.packageName) || PivotConstant.PKG_DOUYIN.equals(topApp.packageName) || "com.android.contacts".equals(topApp.packageName) || "com.vivo.browser".equals(topApp.packageName)) && (((!isFoldDev && !isPadDev) || isFoldSecondary) && ActivityInfo.isFixedOrientationPortrait(topApp.getOverrideOrientation()))))) {
            this.mTask.mDisplayContent.computeScreenConfiguration(resolvedConfig, 0);
            VSlog.d(this.TAG, "Do not resolve rotated config for the activity with fixed portrait orientation.");
        }
        if (toFullScreen && this.mTask.getWindowingMode() == 1 && rotation == 0) {
            if (((!isFoldDev && !isPadDev) || isFoldSecondary) && ActivityInfo.isFixedOrientationLandscape(topApp.getOrientation()) && ActivityInfo.isFixedOrientationLandscape(this.mTask.mDisplayContent.getOrientation()) && !topApp.packageName.equals("com.vivo.gallery") && !topApp.hasFixedRotationTransform()) {
                boolean reverseDefaultRotation = this.mService.mContext.getResources().getBoolean(android.R.bool.config_secondaryBuiltInDisplayIsRound);
                this.mTask.mDisplayContent.computeScreenConfiguration(resolvedConfig, reverseDefaultRotation ? 3 : 1);
                VSlog.d(this.TAG, "Do not resolve rotated config for the activity with fixed landscape orientation.");
            }
        }
    }

    public boolean checkFromActivityController(Task tr) {
        boolean moveOK = true;
        ActivityRecord next = tr.getTopNonFinishingActivity();
        if (next == null) {
            return true;
        }
        try {
            VivoAmsUtils.setActivityControllerTimeout();
            moveOK = this.mService.mController.activityResuming(next.packageName);
            VivoAmsUtils.cancelActivityControllerTimeout();
            return moveOK;
        } catch (RemoteException e) {
            this.mService.mController = null;
            Watchdog.getInstance().setActivityController((IActivityController) null);
            return moveOK;
        }
    }

    public void onSetActivityResumed(String packageName, String recordInfo, int pid, ApplicationInfo appInfo) {
        SystemDefenceManager.getInstance().onSetActivityResumed(packageName, recordInfo, pid, appInfo);
    }
}
