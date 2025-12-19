package com.android.server.wm;

import android.content.Context;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.util.VivoMwUtils;
import java.io.PrintWriter;
import java.util.List;
import java.util.function.Consumer;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vivofreeform.VivoFreeformTaskInfo;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoTaskDisplayAreaImpl implements IVivoTaskDisplayArea {
    static final String TAG = "VivoTaskDisplayAreaImpl";
    private TaskDisplayArea mTaskDisplayArea;
    private WindowManagerService mWmService;
    public static boolean mPerfSendTapHint = false;
    public static boolean mIsPerfBoostAcquired = false;
    public static int mPerfHandle = -1;
    public AbsVivoPerfManager mPerfBoost = null;
    public AbsVivoPerfManager mUxPerf = null;
    public AbsVivoPerfManager mPerfHome = null;

    public VivoTaskDisplayAreaImpl(TaskDisplayArea taskDisplayArea, WindowManagerService wmService) {
        this.mTaskDisplayArea = taskDisplayArea;
        this.mWmService = wmService;
    }

    public void dummy() {
        VSlog.i(TAG, "dummy, this=" + this);
    }

    public Task getTopVivoFreeformRootTask() {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getTopVivoFreeformRootTask();
    }

    public void addVivoFreeformRootTask(Task freeformRootTask) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().addVivoFreeformRootTask(freeformRootTask);
    }

    public void dumpVivoFreeformTasks(PrintWriter pw) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().dumpVivoFreeformTasks(pw);
    }

    public void removeVivoFreeformRootTask(Task freeformRootTask) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().removeVivoFreeformRootTask(freeformRootTask);
    }

    public void updateVivoFreeformTasksOrderIfNeed(Task task) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().updateVivoFreeformTasksOrderIfNeed(task);
    }

    public void minimizeCurrentVisibleFreeformTaskIfNeed() {
        minimizeCurrentVisibleFreeformTaskIfNeed(false, null, null);
    }

    public void minimizeCurrentVisibleFreeformTaskIfNeed(boolean startingFreeform, String startPkgName, Task starting) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().minimizeCurrentVisibleFreeformTaskIfNeed(startingFreeform, startPkgName, starting);
    }

    public void minimizeAllCurrentFreeformTask(boolean checkVisible) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().minimizeAllCurrentFreeformTask(checkVisible);
    }

    public void miniFreeformAllCurrentFreeformTask(int operationType) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().miniFreeformAllCurrentFreeformTask(operationType);
    }

    public boolean isFoldDisplayChangeToSecondary() {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().isFoldDisplayChangeToSecondary();
    }

    public void onDisplayChanged(DisplayContent dc) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().onDisplayChanged(dc, this.mTaskDisplayArea);
    }

    public float getVivoFreeformTaskScale(Task task) {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTaskScale(task);
    }

    public void updateVivoFreeformTaskInfo(Task task, Bundle startInfo) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().updateVivoFreeformTaskInfo(task, startInfo);
    }

    public void updateVivoFreeformTaskInfo(Task task, VivoFreeformTaskInfo vivoFreeformTaskInfo) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().updateVivoFreeformTaskInfo(task, vivoFreeformTaskInfo);
    }

    public Rect getVivoFreeformTaskDisplayBounds(Task task) {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTaskDisplayBounds(task);
    }

    public boolean hasPipVivoFreeformTask() {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().hasPipVivoFreeformTask();
    }

    public boolean hasNormalVivoFreeformTask() {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().hasNormalVivoFreeformTask();
    }

    public boolean hasVisibleVivoFreeformTask() {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().hasVisibleVivoFreeformTask();
    }

    public List<Task> getVisibleFreeformTasks() {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVisibleFreeformTasks();
    }

    public List<Task> getTaskVisibleFreeformTasks() {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getTaskVisibleFreeformTasks();
    }

    public boolean isVivoLandscapeFreeformMode(Task task) {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().isVivoLandscapeFreeformMode(task);
    }

    public void setVivoFreeformLandscapeMode(Task task, boolean landMode) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().setIsLandscapeFreeformMode(task);
    }

    public boolean isVivoFreeformRootTask(Task rootTask) {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().isVivoFreeformRootTask(rootTask);
    }

    public void setVivoFreeformStates(Task launchRootTask, int windowingMode, int activityType, int value) {
        VivoFreeformStateManager.getInstance().setVivoFreeformStates(this.mWmService, launchRootTask, windowingMode, activityType, value);
    }

    public void initVivoFreeformTaskStatusIfNeed(Task task, int windowingMode, boolean create) {
        VivoFreeformStateManager.getInstance().initVivoFreeformTaskStatusIfNeed(task, windowingMode, create);
    }

    public boolean forceSupportInVivoFreeform(int windowingMode) {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().forceSupportInVivoFreeform(windowingMode);
    }

    public boolean forceSupportInVivoFreeform() {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().forceSupportInVivoFreeform();
    }

    public int validateWindowingModeForVivoFreeform(ActivityRecord r, Task task, int windowingMode) {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().validateWindowingModeForVivoFreeform(r, task, windowingMode);
    }

    public int adjustWindowModeForFreeformInSecondDisplay(int windowingMode) {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().adjustWindowModeForFreeformInSecondDisplay(windowingMode);
    }

    public void setCheckFocusInVivoFreeform(Task currentFocus, Task lastFocus) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().setCheckFocusInVivoFreeform(currentFocus, lastFocus);
    }

    public boolean skipTaskInVivoFreeform(int currentWindowingMode, Task task) {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().skipTaskInVivoFreeform(currentWindowingMode, task);
    }

    public void checkAndExitFreeformModeIfNeeded(String reason) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().checkAndExitFreeformModeIfNeeded(reason);
    }

    public void moveVivoFreeformTasksToFullscreenTaskLocked(Task task, boolean onTop) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().moveVivoFreeformTasksToFullscreenTaskLocked(task, onTop);
    }

    public void exitAllPipVivoFreeformTasks(boolean top) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().exitAllPipVivoFreeformTasks(top);
    }

    public void exitAllVisibleVivoFreeformTasks(boolean top) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().exitAllVisibleVivoFreeformTasks(top);
    }

    public void exitInVisibleVivoFreeformTasks(boolean traverseTopToBottom, int... taskIds) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().exitInVisibleVivoFreeformTasks(traverseTopToBottom, taskIds);
    }

    public void exitVivoFreeformTasks(Task except) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().exitVivoFreeformTasks(except);
    }

    public void exitVivoFreeformTaskForKeyguard(String pkgName, String freeformAction) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().exitVivoFreeformTaskForKeyguard(pkgName, freeformAction);
    }

    public void exitFreeformWhenHomeInFront() {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().exitFreeformWhenHomeInFront();
    }

    public boolean adjustMaxPositionInVivoFreeform(Task curr, Task rootTask) {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().adjustMaxPositionInVivoFreeform(curr, rootTask);
    }

    public boolean isVivoFreeformRootTaskAndCanGoBottom(Task rootTask) {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().isVivoFreeformRootTaskAndCanGoBottom(rootTask);
    }

    public void setCheckFocusInVivoFreeform(Task currentFocusedTask, String updateLastFocusedTaskReason) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().setCheckFocusInVivoFreeform(currentFocusedTask, updateLastFocusedTaskReason);
    }

    public void positionPasswordTaskToBottom() {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().positionPasswordTaskToBottom();
    }

    public void onVivoFreeformFocusChanged(Task currentFocusedTask, Task lastFocusedTask) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().onVivoFreeformFocusChanged(currentFocusedTask, lastFocusedTask);
    }

    public boolean isVivoFreeformMiniWindowMode(Task task) {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().isVivoFreeformMiniWindowMode(task);
    }

    public void setVivoFreeformMiniWindowMode(Task task, boolean freeformMiniWindowMode) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().setVivoFreeformMiniWindowMode(task, freeformMiniWindowMode);
    }

    public void notifyAddVivoFreeform(Task task, ActivityRecord record) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().notifyAddVivoFreeform(task, record);
    }

    public void onVivoFreeformTaskFocusChanged(boolean isFocus, Task task) {
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().onVivoFreeformTaskFocusChanged(isFocus, task);
    }

    public int getSpecialVivoFreeformMode(Task task) {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getSpecialVivoFreeformMode(task);
    }

    public void moveHomeActivityToTopBoost() {
        if (this.mPerfHome == null) {
            this.mPerfHome = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        }
        if (this.mPerfHome != null) {
            this.mPerfHome.perfHint(4228, "", -1, 2);
        }
    }

    public void tryEnterMultilandsWhenSplitDismissed(final Task target) {
        if (target == null || !VivoMwUtils.isEnabled(target.getDisplayId())) {
            return;
        }
        VivoMultiLandsWindowService mlService = VivoMultiLandsWindowService.getInstance(target.getDisplayId());
        ActivityRecord topAr = target.getTopActivity(false, true);
        boolean freeze = false;
        if (!VivoMwUtils.IS_SUPPORT_MINIMIZED_SPLITSCREEN && topAr != null && mlService != null && mlService.isPackageEnableMultiLands(topAr.packageName) && ((this.mWmService.getRecentsAnimationController() == null || !this.mWmService.getRecentsAnimationController().isAnimRunning()) && ((this.mTaskDisplayArea.mDisplayContent == null || this.mTaskDisplayArea.mDisplayContent.mAppTransition.mRemoteAnimationController == null) && topAr.isVisible()))) {
            boolean unfoldState = VivoMwUtils.IS_FOLD_SCREEN_DEVICE && mlService.getFoldMode() == 1;
            if (unfoldState || VivoMwUtils.IS_TABLET) {
                freeze = true;
            }
        }
        if (freeze) {
            this.mWmService.startFreezingScreen(0, 0);
        }
        target.inVivoFreeformWindowingMode();
        Handler handler = this.mWmService != null ? this.mWmService.getHandler() : null;
        if (handler != null) {
            handler.post(new Runnable() { // from class: com.android.server.wm.VivoTaskDisplayAreaImpl$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$tryEnterMultilandsWhenSplitDismissed$1(target);
                }
            });
        }
        if (freeze) {
            this.mWmService.stopFreezingScreen();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$tryEnterMultilandsWhenSplitDismissed$1(final Task target) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mTaskDisplayArea.forAllRootTasks(new Consumer() { // from class: com.android.server.wm.VivoTaskDisplayAreaImpl$$ExternalSyntheticLambda0
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        this.f$0.lambda$tryEnterMultilandsWhenSplitDismissed$0(target, (Task) obj);
                    }
                });
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$tryEnterMultilandsWhenSplitDismissed$0(Task target, Task rootTask) {
        if (rootTask.getWindowingMode() != 2 && rootTask.getWindowingMode() != 106) {
            this.mWmService.getAtmService().getVivoSplitScreenManager().getRootStageTask();
        }
    }

    public Task getFocusedTopTaskForMultiLands() {
        if (VivoMwUtils.isEnabled(this.mTaskDisplayArea.getDisplayId()) && VivoMultiLandsWindowService.getInstance(this.mTaskDisplayArea.getDisplayId()) != null) {
            return VivoMultiLandsWindowService.getInstance(this.mTaskDisplayArea.getDisplayId()).getFocusedTopTask();
        }
        return null;
    }

    public void onTaskPositionToTop(Task topRootTask) {
        if (VivoMwUtils.ENABLED && VivoMultiLandsWindowService.getInstance(topRootTask.getDisplayId()) != null) {
            VivoMultiLandsWindowService.getInstance(topRootTask.getDisplayId()).onTaskPositionToTop(topRootTask);
        }
    }
}
