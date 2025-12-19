package com.android.server.wm;

import android.app.ActivityOptions;
import android.content.Context;
import android.graphics.Point;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Message;
import com.android.server.wm.VivoFreeformTask;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoActivityTaskSupervisorImpl implements IVivoActivityTaskSupervisor {
    static final String TAG = "VivoActivityStackSupervisorImpl";
    private ActivityTaskManagerService mService;
    private ActivityTaskSupervisor mSuperVisor;
    public static boolean mPerfSendTapHint = false;
    public static boolean mIsPerfBoostAcquired = false;
    public static int mPerfHandle = -1;
    public AbsVivoPerfManager mPerfBoost = null;
    private int oldRotation = -1;
    private Rect mLastFocusedTaskRectInFreeform = new Rect();
    private boolean mFreeformForceFullScreen = false;
    private int forceFullscreenTaskId = -1;
    private boolean mIsRemovingFreeformTaskDirect = false;
    private boolean mHomeVisible = false;
    private Task mTaskNeedCheckStartRecent = null;

    public VivoActivityTaskSupervisorImpl(ActivityTaskSupervisor supervisor, ActivityTaskManagerService service) {
        if (supervisor == null) {
            VSlog.i(TAG, "container is " + supervisor);
        }
        this.mSuperVisor = supervisor;
        this.mService = service;
    }

    public boolean canUseActivityOptionBoundsForVivoFreeform(ActivityOptions options) {
        return (this.mService.mSupportsPictureInPicture && options.getLaunchWindowingMode() == 2) || this.mService.mSupportsFreeformWindowManagement || this.mService.isVivoFreeformValid();
    }

    public void resetVivoFreeformMaxmizeState() {
        if (this.mFreeformForceFullScreen) {
            this.mFreeformForceFullScreen = false;
        }
    }

    public boolean setContinueResumeForVivoFreeform(Task task, boolean andResume) {
        if (this.mService.mWindowManager.isVivoFreeformFeatureSupport() && this.mService.isInVivoFreeform() && this.mService.isVivoFreeformTypeNormal(task) && task.getWindowingMode() == 106 && this.mService.isFirstTimeUnlock() && this.mSuperVisor.readyToResume()) {
            this.mService.setIsFirstTimeUnlock(false);
            return true;
        }
        return andResume;
    }

    public void setIsRemovingFreeformDirectIfNeed(Task task) {
        if (this.mService.isVivoFreeformValid() && task.inVivoFreeformWindowingMode()) {
            VSlog.d(TAG, "setIsRemovingFreeformDirectIfNeed task:" + task);
            task.setClosingFreeform(true);
            this.mIsRemovingFreeformTaskDirect = true;
        }
    }

    public void ensureFreeformTaskRemoved(Task task) {
        VSlog.d(TAG, "ensureFreeformTaskRemoved task:" + task);
        if (task.getParent() != null && task.inVivoFreeformWindowingMode() && this.mIsRemovingFreeformTaskDirect && this.mService.isInVivoFreeform()) {
            this.mIsRemovingFreeformTaskDirect = false;
            VSlog.d(TAG, "ensureFreeformTaskRemoved child count:" + task.getChildCount());
            if (task.getChildCount() == 0) {
                task.removeIfPossible();
                return;
            }
            this.mService.mWindowManager.getHandler().removeMessages(103);
            Message message = this.mService.mWindowManager.getHandler().obtainMessage(103, task.mTaskId, 0);
            this.mService.mWindowManager.getHandler().sendMessageDelayed(message, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        }
    }

    public Task restoreFreeformTaskToFullscreenTask(Task task, boolean onTop) {
        if (!this.mService.isVivoFreeformValid() || !this.mService.isVivoFreeformTypeNormal(task) || !this.mService.isInVivoFreeform() || !task.inVivoFreeformWindowingMode() || task.getParent() != null || !this.mService.isSplitScreenModeActivated()) {
            return null;
        }
        Task fullscreenTask = this.mSuperVisor.mRootWindowContainer.getDefaultTaskDisplayArea().getOrCreateRootTask(1, 1, onTop);
        return fullscreenTask;
    }

    public boolean moveFreeformToSecondDisplayFromRecentsIfNeeded(ActivityOptions activityOptions, int taskId) {
        Task taskTemp;
        if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && this.mService.isMultiDisplayPhone() && activityOptions != null && (taskTemp = this.mSuperVisor.mRootWindowContainer.anyTaskForId(taskId)) != null && taskTemp.inVivoFreeformWindowingMode() && activityOptions.getLaunchDisplayId() == 4096) {
            this.mService.moveFreeformTaskToSecondDisplay(taskTemp.topRunningActivityLocked().appToken);
            return true;
        }
        return false;
    }

    public ActivityRecord getFullscreenTaskTopRunningInVivoFreeform() {
        if (!this.mService.isVivoFreeformValid()) {
            return null;
        }
        Task fullscreenTask = this.mService.mRootWindowContainer.getTopFocusedDisplayTask(1, 1);
        ActivityRecord fullscreenTaskTopRunningActivity = fullscreenTask == null ? null : fullscreenTask.topRunningActivityLocked();
        return fullscreenTaskTopRunningActivity;
    }

    public Task getTaskToLaunchForVivoFreeform(int taskId, ActivityOptions activityOptions) {
        Task freeformTask;
        Task taskToLaunch = null;
        int pendingType = (activityOptions == null || activityOptions.getVivoFreeformStartInfo() == null) ? -1 : activityOptions.getVivoFreeformStartInfo().getInt("pending_type", -1);
        if (this.mService.isVivoFreeformValid() && pendingType == VivoFreeformTask.Type.NORMAL.ordinal() && (freeformTask = this.mService.mRootWindowContainer.getTopVivoFreeformTask()) != null) {
            ActivityRecord freeformTaskTopRuningActivity = freeformTask.topRunningActivityLocked();
            taskToLaunch = this.mService.mRootWindowContainer.anyTaskForId(taskId, 2, activityOptions, true);
            TaskDisplayArea taskDisplayArea = freeformTask.getDisplayArea();
            if (taskToLaunch != null && freeformTaskTopRuningActivity != null && !freeformTaskTopRuningActivity.nowVisible && taskToLaunch.getTopMostActivity() == freeformTaskTopRuningActivity && taskDisplayArea != null) {
                int freeformIndex = taskDisplayArea.mChildren.indexOf(freeformTask);
                Task taskUnderFreeform = freeformIndex >= 1 ? taskDisplayArea.getChildAt(freeformIndex - 1).asTask() : null;
                if (this.mService.isStartingRecentOnHome() && taskUnderFreeform != null && !taskUnderFreeform.isActivityTypeHome()) {
                    taskUnderFreeform = taskDisplayArea.getRootHomeTask();
                    this.mService.setIsStartingRecentOnHome(false);
                }
                if (taskUnderFreeform != null && !taskUnderFreeform.isLeafTask() && taskUnderFreeform.getTopChild() != null && (activityOptions == null || activityOptions.getLaunchWindowingMode() == 0)) {
                    taskToLaunch = (Task) taskUnderFreeform.getTopChild();
                }
            }
        }
        if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform()) {
            int launchDisplayId = activityOptions != null ? activityOptions.getLaunchDisplayId() : -1;
            if (activityOptions != null && launchDisplayId == 0) {
                activityOptions.setLaunchDisplayId(-1);
            }
        }
        return taskToLaunch;
    }

    public void checkAndSendResizeFreeformTaskForIme() {
        Task freeformTask;
        Task freeformTopTask;
        if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && (freeformTask = this.mService.mRootWindowContainer.getTopVivoFreeformTask()) != null) {
            ActivityRecord freeformTaskTopRuningActivity = freeformTask.topRunningActivityLocked();
            if (freeformTask.getFreeformPositionForIme() != null && !freeformTask.getFreeformPositionForIme().isEmpty() && freeformTask.isFreeformTaskMoveForIme() && freeformTaskTopRuningActivity != null && (freeformTopTask = freeformTaskTopRuningActivity.getTask()) != null) {
                this.mService.mWindowManager.sendResizeFreeformTaskForIme(freeformTask.getFreeformPositionForIme(), freeformTopTask.mTaskId);
            }
        }
    }

    public void checkAndExitFreeform(Task task, ActivityRecord fullscreenTaskTopRunningActivity) {
        Task freeformTask;
        if (this.mService.isVivoFreeformValid() && task != null && task.getRootTask() != null && task.getRootTask().getDisplayId() == 0 && (freeformTask = this.mService.mRootWindowContainer.getTopVivoFreeformTask()) != null && fullscreenTaskTopRunningActivity != null && freeformTask.getDisplayArea() != null) {
            ActivityRecord freeformTaskTopRunningActivity = freeformTask.topRunningActivityLocked();
            if (task.getTopMostActivity() != freeformTaskTopRunningActivity && task.getTopMostActivity() != fullscreenTaskTopRunningActivity && freeformTask.getDisplayArea().hasPipVivoFreeformTask()) {
                freeformTask.getDisplayArea().exitAllPipVivoFreeformTasks(freeformTask.mTaskId == task.getRootTaskId());
            }
        }
    }

    public boolean ignoreMoveHomeToFrontWhenStartVivoFreeformTask(Task task, ActivityOptions options) {
        if (!task.inVivoFreeformWindowingMode()) {
            if (options != null && options.getLaunchWindowingMode() == 106) {
                return true;
            }
            return false;
        }
        return true;
    }

    public void moveFreeformToTopAndSetFocusIfNeed(Task task, ActivityRecord targetActivity) {
        Task freeformTask;
        if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform()) {
            if (task.getWindowingMode() == 1 && task.getActivityType() == 1 && task.getDisplayArea().hasVisibleVivoFreeformTask() && (freeformTask = this.mService.mRootWindowContainer.getTopVivoFreeformTask()) != null) {
                freeformTask.moveFreeformWindowStateToTop();
            }
            if (targetActivity != null && targetActivity.getRootTask().getDisplayContent() != null && targetActivity.getRootTask().getDisplayContent().setFocusedApp(targetActivity)) {
                this.mService.mWindowManager.updateFocusedWindowLocked(0, true);
            }
        }
    }

    public void handleNonResizableActivityIfNeededForFreeform(ActivityRecord topActivity) {
        Task freeformTask = this.mService.mRootWindowContainer.getTopVivoFreeformTask();
        if (freeformTask == null || topActivity == null) {
            this.mFreeformForceFullScreen = false;
            return;
        }
        if (!topActivity.getTask().isActivityTypeHome() && topActivity.getTask().getRootTask() == freeformTask && topActivity.getTask().mTaskId == this.forceFullscreenTaskId && this.mFreeformForceFullScreen) {
            this.mFreeformForceFullScreen = false;
            this.forceFullscreenTaskId = -1;
            this.mService.setNormalFreezingAnimation(topActivity.appToken);
            int newRotation = this.mService.getDisplayRotation(topActivity.mDisplayContent);
            rotateBounds(this.oldRotation, newRotation, this.mLastFocusedTaskRectInFreeform, topActivity.getDisplayId());
            if (topActivity.getDisplayArea() != null && !this.mHomeVisible) {
                VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().setCheckFocus(true);
            }
            this.mHomeVisible = false;
            this.mService.resizeTask(topActivity.getTask().mTaskId, this.mLastFocusedTaskRectInFreeform, 1);
        }
    }

    private void rotateBounds(int oldRotation, int newRotation, Rect bounds, int displayId) {
        if (newRotation == oldRotation) {
            return;
        }
        Point size = new Point();
        this.mService.mWindowManager.getBaseDisplaySize(displayId, size);
        int baseDisplayHeight = size.y;
        int baseDisplayWidth = size.x;
        if (oldRotation == 3 && newRotation == 0) {
            bounds.set(bounds.top, baseDisplayHeight - bounds.right, bounds.bottom, baseDisplayHeight - bounds.left);
        } else if (oldRotation == 1 && newRotation == 0) {
            bounds.set(baseDisplayWidth - bounds.bottom, bounds.left, baseDisplayWidth - bounds.top, bounds.right);
        } else {
            bounds.set(bounds.top, bounds.left, bounds.bottom, bounds.right);
        }
    }

    public ActivityRecord getFreeformTopActivity() {
        Task freeformTask = this.mSuperVisor.mRootWindowContainer.getTopVivoFreeformTask();
        if (freeformTask != null) {
            return freeformTask.topRunningActivityLocked();
        }
        return null;
    }

    public void initialFreeformForRecentStart(Task task, ActivityOptions options) {
        this.mService.mWindowManager.setEnteringFreeform(true);
        Handler handler = this.mService.mWindowManager.getHandler();
        if (handler != null) {
            Message msg = handler.obtainMessage(106);
            handler.sendMessageDelayed(msg, 300L);
        }
        task.mLastNonFullscreenBounds = new Rect(options.getLaunchBounds());
    }

    public void checkStartRecentActivityIfNeed(Task task, boolean isMoveToFront) {
        if (!isMoveToFront) {
            this.mTaskNeedCheckStartRecent = null;
            if (task != null && task.getWindowingMode() == 106 && task.getRootTask() != null) {
                this.mTaskNeedCheckStartRecent = task.getRootTask();
                return;
            }
            return;
        }
        if (task != null && this.mTaskNeedCheckStartRecent != null && this.mTaskNeedCheckStartRecent.mTaskId == task.mTaskId && task.getWindowingMode() == 106 && task.getRootTask() != null && task.getRootTask().getDisplayArea() != null) {
            VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().checkStartRecentActivityIfNeed(task.getRootTask(), task.getRootTask().getWindowingMode(), null);
            this.mTaskNeedCheckStartRecent = null;
        }
    }

    public void acquireRecentAppLaunchPerfLock(ActivityRecord r) {
        WindowProcessController wpc;
        if (this.mPerfBoost == null) {
            this.mPerfBoost = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        }
        if (this.mPerfBoost != null) {
            this.mPerfBoost.perfHintAsync(4225, r.packageName, -1, 1);
            mPerfSendTapHint = true;
            this.mPerfBoost.perfHintAsync(4225, r.packageName, -1, 2);
            if (this.mService != null && r != null && r.info != null && r.info.applicationInfo != null && (wpc = this.mService.getProcessController(r.processName, r.info.applicationInfo.uid)) != null && wpc.hasThread()) {
                this.mPerfBoost.perfHintAsync(4225, r.packageName, wpc.getPid(), 103);
            }
            if (this.mPerfBoost.perfGetFeedback(5633, r.packageName) == 2) {
                mPerfHandle = this.mPerfBoost.perfHint(4225, r.packageName, -1, 4);
            } else {
                mPerfHandle = this.mPerfBoost.perfHint(4225, r.packageName, -1, 3);
            }
            if (mPerfHandle > 0) {
                mIsPerfBoostAcquired = true;
            }
            if (r.info.applicationInfo != null && r.info.applicationInfo.sourceDir != null) {
                this.mPerfBoost.perfIOPrefetchStart(-1, r.packageName, r.info.applicationInfo.sourceDir.substring(0, r.info.applicationInfo.sourceDir.lastIndexOf(47)));
            }
        }
    }

    public void startSpecificActivityBoost(String packageName, int pid) {
        if (this.mPerfBoost != null) {
            VSlog.i(TAG, "The Process " + packageName + " Already Exists in BG. So sending its PID: " + pid);
            this.mPerfBoost.perfHintAsync(4225, packageName, pid, 102);
        }
    }

    public void reportActivityLaunchedLockedBoost(long totalTime, ActivityRecord r) {
        if (totalTime > 0 && this.mPerfBoost != null && r.app != null) {
            this.mPerfBoost.perfHintAsync(4162, r.packageName, r.app.getPid(), 1);
        }
    }
}
