package com.android.server.wm;

import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Binder;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.IBinder;
import android.os.RemoteException;
import android.view.IRecentsAnimationRunner;
import android.view.KeyEvent;
import android.view.SurfaceControl;
import android.window.WindowContainerToken;
import android.window.WindowContainerTransaction;
import com.android.server.LockStatsInformer;
import com.android.server.wm.IVivoActivityTaskManagerService;
import com.android.server.wm.Transition;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;
import vivo.app.vivofreeform.VivoFreeformDebugConfig;
import vivo.app.vivofreeform.VivoFreeformTaskInfo;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoWOCImpl implements IVivoWOC {
    private final String TAG = "VivoWOCImpl";
    private IRecentsAnimationRunner mRecentsRunner = null;
    private ActivityTaskManagerService mService;

    public VivoWOCImpl(ActivityTaskManagerService service) {
        this.mService = service;
    }

    public void setTransitionRecentsFromRemote(IBinder transitionToken, boolean forBackOrHome) {
        long ident = Binder.clearCallingIdentity();
        try {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    Transition transition = Transition.fromBinder(transitionToken);
                    if (transition != null) {
                        transition.setRecentsFromRemote(forBackOrHome);
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        } finally {
            Binder.restoreCallingIdentity(ident);
        }
    }

    public void setTransitionRunningOnRemoteTransitionHandler(IBinder transitionToken) {
        long ident = Binder.clearCallingIdentity();
        try {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    Transition transition = Transition.fromBinder(transitionToken);
                    if (transition != null) {
                        transition.setIsRunningOnRemoteTransitionHandler(true);
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        } finally {
            Binder.restoreCallingIdentity(ident);
        }
    }

    public void notifyTransitionMerged(IBinder playing, IBinder merged) {
        long ident = Binder.clearCallingIdentity();
        try {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    Transition playingT = Transition.fromBinder(playing);
                    Transition mergedT = Transition.fromBinder(merged);
                    if (playingT != null && mergedT != null) {
                        mergedT.addRecentsFlagForTransition(playingT);
                        playingT.recordMergedTransition(mergedT);
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        } finally {
            Binder.restoreCallingIdentity(ident);
        }
    }

    public void notifyStartFinished(WindowContainerToken openingTaskToken, long endTime, boolean abort) {
        Task openingTask = Task.fromWindowContainerToken(openingTaskToken);
        ActivityRecord topOpeningAr = openingTask != null ? openingTask.getActivity(new Predicate() { // from class: com.android.server.wm.VivoWOCImpl$$ExternalSyntheticLambda4
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoWOCImpl.lambda$notifyStartFinished$0((ActivityRecord) obj);
            }
        }) : null;
        if (topOpeningAr != null) {
            if (abort) {
                LockStatsInformer.getInstance().notifyStartActivityOver(this.mService, openingTask.getDisplayId(), topOpeningAr.mActivityComponent, 1, endTime, false);
                return;
            } else {
                LockStatsInformer.getInstance().notifyStartActivityOver(this.mService, openingTask.getDisplayId(), topOpeningAr.mActivityComponent, 1, endTime, true);
                return;
            }
        }
        LockStatsInformer.getInstance().notifyStartActivityOver((IVivoActivityTaskManagerService.IVivoActivityTaskManagerServiceExport) null, -1, (ComponentName) null, -1, 0L, false);
    }

    static /* synthetic */ boolean lambda$notifyStartFinished$0(ActivityRecord r) {
        return r.isVisibleRequested() && !r.finishing;
    }

    public boolean interceptKeyeventToLauncherLocked(KeyEvent keyEvent) {
        if (this.mRecentsRunner != null) {
            try {
                this.mRecentsRunner.notifyInterceptKeyEvent(keyEvent);
                return true;
            } catch (RemoteException e) {
                VSlog.e("VivoWOCImpl", "Failed to notifyInterceptKeyEvent", e);
                return false;
            }
        }
        return false;
    }

    public void setRecentsRunner(IRecentsAnimationRunner runner) {
        if (runner != null) {
            this.mRecentsRunner = runner;
        }
    }

    public boolean hasRecentsRunner() {
        return this.mRecentsRunner != null;
    }

    public void notifyRecentsAnimationFinished() {
        if (this.mRecentsRunner != null) {
            try {
                this.mRecentsRunner.onAnimationFinished();
            } catch (RemoteException e) {
                VSlog.e("VivoWOCImpl", "Failed to call onAnimationFinished", e);
            }
        }
    }

    public boolean moveTaskLeash(boolean toTop, ActivityManager.RunningTaskInfo taskInfo, Intent startIntent, int action) {
        if (this.mRecentsRunner != null) {
            try {
                this.mRecentsRunner.moveTaskLeash(toTop, taskInfo, startIntent, action);
                return true;
            } catch (RemoteException e) {
                VSlog.e("VivoWOCImpl", "Failed to call moveTaskLeash", e);
                return false;
            }
        }
        return false;
    }

    public void notifyActivityStarting(Intent intent) {
        if (this.mRecentsRunner != null) {
            try {
                this.mRecentsRunner.activityStarting(intent);
            } catch (RemoteException e) {
                VSlog.e("VivoWOCImpl", "Failed to call activityStarting", e);
            }
        }
    }

    public void notifyTaskLeashNotComing(Intent intent, boolean forceEndWaiting) {
        if (this.mRecentsRunner != null) {
            try {
                this.mRecentsRunner.notifyTaskLeashNotComing(intent, forceEndWaiting);
            } catch (RemoteException e) {
                VSlog.e("VivoWOCImpl", "Failed to call notifyTaskLeashNotComing", e);
            }
        }
    }

    public void updateFoldRadioForRecentsStart(WindowContainerToken windowToken) {
        DisplayContent dc = this.mService.mRootWindowContainer.getDisplayContent(0);
        Task task = Task.fromWindowContainerToken(windowToken);
        if (IVivoWmsFoldUiUtil.FUNCENABLED && !dc.isDefaultDisplaySecondScreen()) {
            long ident = Binder.clearCallingIdentity();
            if (task != null) {
                try {
                    if (task.topRunningActivity() != null) {
                        this.mService.mWindowManager.updateSurfaceForFoldRatio(task, task.topRunningActivity().packageName, true, task.getPendingTransaction());
                        this.mService.mWindowManager.notifyRatioPosChanged(task, task.topRunningActivity().packageName, false, -1);
                        VSlog.i("VivoWOCImpl", " startRecentsAnimation pkg:" + task.topRunningActivity().packageName);
                    }
                } finally {
                    Binder.restoreCallingIdentity(ident);
                }
            }
        }
    }

    public void updateFoldRadioForRecentsFinish(WindowContainerToken windowToken, boolean toHome) {
        ActivityRecord top;
        DisplayContent dc = this.mService.mRootWindowContainer.getDisplayContent(0);
        Task task = Task.fromWindowContainerToken(windowToken);
        if (IVivoWmsFoldUiUtil.FUNCENABLED && !dc.isDefaultDisplaySecondScreen()) {
            long ident = Binder.clearCallingIdentity();
            try {
                if (toHome) {
                    this.mService.mWindowManager.updateSurfaceForFoldRatio((Task) null, (String) null, false, (SurfaceControl.Transaction) null);
                    VSlog.i("VivoWOCImpl", "recentsanimationcontroller cleanuphide");
                } else {
                    if (task != null) {
                        if (task.topRunningActivity() != null && (top = task.topRunningActivity()) != null && top.inFoldRatioWindowingMode()) {
                            int orien = top.getConfiguration().orientation;
                            this.mService.mWindowManager.notifyRatioPosChanged(task, top.packageName, true, orien);
                            VSlog.i("VivoWOCImpl", "recentsanimationcontroller cleanup task:" + task + " topactivity=" + top + " orien=" + orien);
                        }
                    }
                    Binder.restoreCallingIdentity(ident);
                }
                Binder.restoreCallingIdentity(ident);
            } catch (Throwable th) {
                Binder.restoreCallingIdentity(ident);
                throw th;
            }
        }
    }

    public void onVivoFreeformTransitionFinished(Transition transition, WindowContainer container) {
        VSlog.d("VivoWOCImpl", "call freeform transition finished. " + transition);
        int mType = transition.mType;
        Task task = container.asTask();
        switch (mType) {
            case 1:
            case 1511:
                onToggleToMiniFreeformEnd(task, mType);
                break;
            case 1500:
            case 1507:
                onFreeformOpenEnd(task);
                break;
            case VivoSplitScreenManagerService.VIVO_RESTRICTION_LIST_APP_DISABLED_APP /* 1501 */:
                onFreeformExitEnd(task);
                break;
            case 1503:
            case 1504:
            case 1505:
                onMaximizeEnd(task);
                break;
            case 1508:
                onFreeformMiniFreeformChangeEnd(task);
                break;
            case 1509:
                onFreeformOrationChangeEnd(task);
                break;
            case 1510:
                onFreeformResizeEnd(task);
                break;
        }
        if (task != null && task.mDisplayContent != null) {
            task.mDisplayContent.triggerFloatWindowConfigurationChanged(task, "onVivoFreeformTransitionFinished");
        }
    }

    private void onMinimizeEnd(Task task) {
        final ActivityRecord target = (task == null || !task.inVivoFreeformWindowingMode()) ? null : task.getTopNonFinishingActivity();
        if (target == null) {
            return;
        }
        VivoFreeformUtils.postWmsRunLocked(new Runnable() { // from class: com.android.server.wm.VivoWOCImpl$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onMinimizeEnd$1(target);
            }
        }, this.mService.mWindowManager);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onMinimizeEnd$1(ActivityRecord target) {
        if (this.mService.mWindowManager.getVivoInjectInstance() != null) {
            this.mService.mWindowManager.getVivoInjectInstance().notifyMinimizeFreeFormAnimStatus(target.appToken, "end1", -1L);
        }
    }

    private void onMaximizeEnd(Task task) {
        final Task root = task != null ? task.getRootTask() : null;
        if (root != null) {
            VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Maximize_Key", "onMaximizeEnd vivofreeform task:" + root);
            root.setDoubleTapFreeformToFullScreen(false);
            root.setFreeformExitToFullscreenWithGesture(false);
            if (FtBuild.getRomVersion() >= 14.0f || VivoFreeformUtils.isFos15()) {
                VivoFreeformUtils.postWmsRunLocked(new Runnable() { // from class: com.android.server.wm.VivoWOCImpl$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$onMaximizeEnd$2(root);
                    }
                }, this.mService.mWindowManager);
            }
            clearShellState(root);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onMaximizeEnd$2(Task root) {
        this.mService.mWindowManager.removeShowingFreeformResizeGuide(root);
    }

    private void onFreeformOpenEnd(Task task) {
        final Task root = task != null ? task.getRootTask() : null;
        if (root != null) {
            IVivoTask injectInstance = root.getVivoInjectInstance();
            if (root.getWindowingMode() == 1 && root.isClosingFreeform()) {
                onFreeformExitEnd(task);
                return;
            }
            if (injectInstance != null) {
                Bundle startInfo = injectInstance.getVivoFreeformStartInfo();
                if (startInfo != null && "recent_task_gesture".equals(startInfo.getString("entrance_way")) && root.getTaskDisplayArea() != null && root.getTaskDisplayArea().isVivoFreeformMiniWindowMode(root)) {
                    VivoFreeformWindowManager.getInstance().changeFocusToTopFullScreenWindow();
                }
                injectInstance.setVivoFreeformStartInfo((Bundle) null);
            }
            if (root.inVivoFreeformWindowingMode()) {
                changeFocusToFullScreenWhenAppLockClosing();
                VivoFreeformTaskInfo info = new VivoFreeformTaskInfo();
                info.mPkg = root.getBasePackageName();
                VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Start_Key", "onFreeformOpenEnd vivofreeform open end root:" + root);
                VivoFreeformWindowManager.getInstance().onVivoFreeformStateChanged(1, info);
                if (FtBuild.getRomVersion() >= 14.0f || VivoFreeformUtils.isFos15()) {
                    VivoFreeformUtils.postWmsRunLocked(new Runnable() { // from class: com.android.server.wm.VivoWOCImpl$$ExternalSyntheticLambda2
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$onFreeformOpenEnd$3(root);
                        }
                    }, this.mService.mWindowManager);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onFreeformOpenEnd$3(Task root) {
        this.mService.mWindowManager.showFreeformResizeGuideWhenVisible(root);
    }

    private void onToggleToMiniFreeformEnd(Task task, int type) {
        Task root = task != null ? task.getRootTask() : null;
        if (root != null && root.isVivoFreeformMiniWindowMode()) {
            boolean showMiniGuide = false;
            if (type == 1511) {
                showMiniGuide = true;
                VivoFreeformWindowManager.getInstance().changeFocusToTopFullScreenWindow();
            }
            if (root.getVivoInjectInstance() != null && type == 1) {
                Bundle info = root.getVivoInjectInstance().getVivoFreeformStartInfo();
                if (info != null && info.getBoolean("toMiniOnRotationChange")) {
                    showMiniGuide = true;
                }
                root.getVivoInjectInstance().setVivoFreeformStartInfo((Bundle) null);
            }
            if (!showMiniGuide) {
                return;
            }
            VivoFreeformTaskInfo info2 = new VivoFreeformTaskInfo();
            info2.mPkg = root.getBasePackageName();
            Rect bound = new Rect(VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTaskDisplayBounds(task));
            info2.mExtra.putParcelable("displayBound", bound);
            info2.mExtra.putInt("transitionType", type);
            VivoFreeformWindowManager.getInstance().onVivoFreeformStateChanged(1, info2);
        }
    }

    private void changeFocusToFullScreenWhenAppLockClosing() {
        ActivityRecord activityRecord;
        Task rootTask;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                TaskDisplayArea taskDisplayArea = this.mService.mWindowManager.getDefaultDisplayContentLocked().getDefaultTaskDisplayArea();
                if (taskDisplayArea == null) {
                    activityRecord = null;
                } else {
                    activityRecord = taskDisplayArea.getTopRootTaskInWindowingMode(1).getTopMostActivity();
                }
                Task lastFocusTask = taskDisplayArea != null ? taskDisplayArea.mLastFocusedRootTask : null;
                if (activityRecord != null && ((activityRecord.isPasswordActivity() || activityRecord.isPasswordAuthenActivity()) && activityRecord.finishing)) {
                    Task rootTask2 = taskDisplayArea.getTaskBelow(activityRecord.getRootTask());
                    if (rootTask2 != null && rootTask2.isVisible()) {
                        VSlog.d("VivoWOCImpl", "change focus to " + rootTask2);
                        this.mService.setFocusedTask(rootTask2.mTaskId, rootTask2.getTopVisibleActivity());
                        this.mService.mWindowManager.updateFocusedWindowLocked(0, true);
                    }
                } else if (lastFocusTask != null && lastFocusTask.isVivoFreeformMiniWindowMode() && activityRecord != null && (rootTask = activityRecord.getRootTask()) != null && rootTask.isVisible()) {
                    VSlog.d("VivoWOCImpl", "change focus to " + rootTask);
                    this.mService.setFocusedTask(rootTask.mTaskId, rootTask.getTopVisibleActivity());
                    this.mService.mWindowManager.updateFocusedWindowLocked(0, true);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private void onFreeformExitEnd(Task task) {
        Task root = task != null ? task.getRootTask() : null;
        VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Exit_Key", "onFreeformExitEnd vivofreeform exit end task:" + task);
        if (root != null) {
            root.setClosingFreeform(false);
            ActivityRecord target = root.getTopNonFinishingActivity();
            if (target != null) {
                target.setIsFromFreeform(false);
            }
            clearShellState(root);
        }
        if (task != null && task.getTopMostActivity() != null && needRemoveTask(task.getTopMostActivity().shortComponentName, task.mCallingPackage)) {
            VSlog.d("VivoWOCImpl", "onFreeformExitEnd vivofreeform need remove!" + task);
            this.mService.removeTask(task.mTaskId);
        }
    }

    private void onFreeformResizeEnd(Task task) {
        if (task != null && task.getTaskDisplayArea() != null && task.getTaskDisplayArea().isVivoFreeformMiniWindowMode(task)) {
            VivoFreeformWindowManager.getInstance().changeFocusToTopFullScreenWindow();
        }
    }

    private void onFreeformMiniFreeformChangeEnd(final Task task) {
        TaskDisplayArea taskDisplayArea;
        List<Task> visibleFreeformTasks;
        if (task != null && task.getTaskDisplayArea() != null && task.getTaskDisplayArea().isVivoFreeformMiniWindowMode(task)) {
            VivoFreeformWindowManager.getInstance().changeFocusToTopFullScreenWindow();
            task.setIsMovingToDefaultMiniFreeformRect(false);
        }
        VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Mini_Key", "onFreeformMiniFreeformChangeEnd TRANSIT_VIVO_MINI_FREEFORM_CHANGE end task:" + task);
        if ((FtBuild.getRomVersion() >= 14.0f || VivoFreeformUtils.isFos15()) && task != null && task.inVivoFreeformWindowingMode() && !task.getTaskDisplayArea().isVivoFreeformMiniWindowMode(task)) {
            VivoFreeformUtils.postWmsRunLocked(new Runnable() { // from class: com.android.server.wm.VivoWOCImpl$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onFreeformMiniFreeformChangeEnd$4(task);
                }
            }, this.mService.mWindowManager);
        }
        if (task != null && (taskDisplayArea = task.getTaskDisplayArea()) != null && taskDisplayArea.getVivoInjectInstance() != null && (visibleFreeformTasks = taskDisplayArea.getVivoInjectInstance().getTaskVisibleFreeformTasks()) != null && !visibleFreeformTasks.isEmpty()) {
            for (Task visibleFreeformTask : visibleFreeformTasks) {
                if (visibleFreeformTask != null) {
                    visibleFreeformTask.setIsMovingToDefaultMiniFreeformRect(false);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onFreeformMiniFreeformChangeEnd$4(Task task) {
        this.mService.mWindowManager.showFreeformResizeGuideWhenVisible(task);
    }

    private void clearShellState(Task root) {
        IVivoTask injectInstance;
        if (root != null && (injectInstance = root.getVivoInjectInstance()) != null) {
            injectInstance.setFreeformShellState((Bundle) null, true);
        }
    }

    public void setMlandsAssoState(int taskId, int state) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Task task = this.mService.mRootWindowContainer.anyTaskForId(taskId);
                if (task != null && VivoMultiLandsWindowService.getInstance(task.getDisplayId()) != null) {
                    VivoMultiLandsWindowService mlandsService = VivoMultiLandsWindowService.getInstance(task.getDisplayId());
                    mlandsService.setMlandsAssoState(taskId, state);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public int getMlandsAssoState(int taskId) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Task task = this.mService.mRootWindowContainer.anyTaskForId(taskId);
                if (task != null && VivoMultiLandsWindowService.getInstance(task.getDisplayId()) != null) {
                    VivoMultiLandsWindowService mlandsService = VivoMultiLandsWindowService.getInstance(task.getDisplayId());
                    int mlandsAssoState = mlandsService.getMlandsAssoState(taskId);
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return mlandsAssoState;
                }
                WindowManagerService.resetPriorityAfterLockedSection();
                return 0;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public void handleTransitionFromShell(Transition transition, WindowContainer container, WindowContainerTransaction.Change value) {
        if (container == null) {
        }
        String pendingReason = "";
        if (value != null && value.getFreeformState() != null) {
            pendingReason = value.getFreeformState().getString("pending_freeform_reason", "");
        }
        boolean z = true;
        boolean shellToFreeform = "split_to_freeform".equals(pendingReason) || "dock_to_freeform".equals(pendingReason);
        boolean mergeTransition = (value == null || value.getFreeformState() == null || !value.getFreeformState().getBoolean("desired_merge_transition", false)) ? false : true;
        if (transition == null && mergeTransition) {
            onFreeFormOrientationChangeStart(container.asTask(), value, true);
            return;
        }
        if (transition == null || shellToFreeform) {
            Task task = container.asTask();
            if (!shellToFreeform && !mergeTransition) {
                z = false;
            }
            updateVivoFreeFormTaskInfoIfNeeded(task, value, z);
            return;
        }
        int mType = transition.mType;
        Task task2 = container.asTask();
        switch (mType) {
            case 6:
                onOrientationChangeStart(task2, value);
                break;
            case VivoSplitScreenManagerService.VIVO_RESTRICTION_LIST_APP_DISABLED_APP /* 1501 */:
                onFreeformExitStart(task2, transition, value);
                break;
            case 1502:
                onMinimizeStart(task2, transition, value);
                break;
            case 1509:
                onFreeFormOrientationChangeStart(task2, value, false);
                break;
            case 1511:
                onSlideChangeStart(task2, value);
                break;
        }
    }

    private void onFreeformExitStart(Task task, Transition transition, WindowContainerTransaction.Change value) {
        if (task == null) {
            return;
        }
        task.mNeedsZBoost = true;
        Bundle freeformState = value != null ? value.getFreeformState() : null;
        setAlwaysOnTop(freeformState, task, false);
        task.startPausing(false, false, (ActivityRecord) null, "FreeformExitStart");
        final Task root = task != null ? task.getRootTask() : null;
        if (root != null) {
            if (FtBuild.getRomVersion() >= 14.0f || VivoFreeformUtils.isFos15()) {
                VivoFreeformUtils.postWmsRunLocked(new Runnable() { // from class: com.android.server.wm.VivoWOCImpl$$ExternalSyntheticLambda3
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$onFreeformExitStart$5(root);
                    }
                }, this.mService.mWindowManager);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onFreeformExitStart$5(Task root) {
        this.mService.mWindowManager.removeShowingFreeformResizeGuide(root);
    }

    private void onMinimizeStart(Task task, Transition transition, WindowContainerTransaction.Change value) {
        if (task == null) {
            return;
        }
        VSlog.d("VivoWOCImpl", "onMinimizeStart " + task);
        ActivityRecord activity = task.getTopNonFinishingActivity();
        if (activity != null && activity.appToken != null) {
            task.setIsFreeformAndMinimized(true);
            task.mNeedsZBoost = true;
            task.setClosingFreeform(false);
            Bundle freeformState = value != null ? value.getFreeformState() : null;
            setAlwaysOnTop(freeformState, task, false);
            task.startPausing(false, false, (ActivityRecord) null, "FreeformToBack");
            Rect finalBounds = task.getDisplayArea().getVivoFreeformTaskDisplayBounds(task);
            Rect finalMovingBound = new Rect(finalBounds);
            boolean moveOut = false;
            if (freeformState != null) {
                Rect temp = (Rect) freeformState.getParcelable("freeform_bounds", Rect.class);
                if (temp != null && !temp.isEmpty()) {
                    finalMovingBound.set(temp);
                }
                moveOut = freeformState.getBoolean("move_out", false);
            }
            Bundle bundle = null;
            if (moveOut) {
                bundle = getMinimizeVivoFreeFormInfo(finalMovingBound, finalMovingBound, task, true);
            }
            if (task.isVivoFreeformMiniWindowMode()) {
                VivoFreeformTaskBoundsUtils.updateMiniFreeformTaskBounds(task, finalBounds, true);
            } else {
                VivoFreeformTaskBoundsUtils.updateRegularFreeformTaskBounds(task, finalBounds, true);
            }
            this.mService.mWindowManager.setMinimizeFreeFormAnimInfo(activity.appToken, bundle);
        }
    }

    private void setAlwaysOnTop(Bundle freeformState, Task task, boolean onTop) {
        if (freeformState != null && task != null && freeformState.getBoolean("from_shell_transition", false)) {
            task.setAlwaysOnTop(onTop);
        }
    }

    private void onFreeFormOrientationChangeStart(Task task, WindowContainerTransaction.Change value, boolean mergeAnimation) {
        if (task == null || value == null || value.getFreeformState() == null) {
            return;
        }
        Bundle state = value.getFreeformState();
        VivoFreeformTaskInfo freeformTaskInfo = new VivoFreeformTaskInfo();
        freeformTaskInfo.mTaskId = task.mTaskId;
        Rect rect = (Rect) state.getParcelable("desired_freeform_display_bound", Rect.class);
        if (rect != null) {
            freeformTaskInfo.mDisplayBounds.set(rect);
        }
        freeformTaskInfo.freeformScale = state.getFloat("desired_freeform_scale");
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().updateVivoFreeformTaskInfo(task.getRootTask(), freeformTaskInfo);
        IVivoTask instance = task.getVivoInjectInstance();
        if (instance != null && !mergeAnimation) {
            instance.setOrientationChange(true);
        }
    }

    private void onSlideChangeStart(Task task, WindowContainerTransaction.Change value) {
        if (task == null || value == null || value.getFreeformState() == null) {
            return;
        }
        Bundle state = value.getFreeformState();
        VivoFreeformTaskInfo freeformTaskInfo = new VivoFreeformTaskInfo();
        freeformTaskInfo.mTaskId = task.mTaskId;
        Rect rect = (Rect) state.getParcelable("endDisplayBound", Rect.class);
        if (rect != null) {
            freeformTaskInfo.mDisplayBounds.set(rect);
        }
        freeformTaskInfo.freeformScale = state.getFloat("pendingScale");
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().updateVivoFreeformTaskInfo(task.getRootTask(), freeformTaskInfo);
        if (state.getBoolean("minimize_visible_vivofreeform", false) && task.getTaskDisplayArea() != null) {
            VivoFreeformUtils.changeFocusToVisibleTaskExFreeform(this.mService);
            task.getTaskDisplayArea().minimizeCurrentVisibleFreeformTaskIfNeed(true, task.getBasePackageName(), task);
        }
    }

    private void onOrientationChangeStart(Task task, WindowContainerTransaction.Change value) {
        if (task == null || !task.inVivoFreeformWindowingMode() || value == null || value.getFreeformState() == null) {
            return;
        }
        Bundle state = value.getFreeformState();
        VivoFreeformTaskInfo freeformTaskInfo = new VivoFreeformTaskInfo();
        freeformTaskInfo.mTaskId = task.mTaskId;
        Rect rect = (Rect) state.getParcelable("freeform_display_bound", Rect.class);
        if (rect != null) {
            freeformTaskInfo.mDisplayBounds.set(rect);
        }
        freeformTaskInfo.freeformScale = state.getFloat("pendingScale");
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().updateVivoFreeformTaskInfo(task.getRootTask(), freeformTaskInfo);
        VivoFreeformWindowManager.getInstance().updateVivoFreeformGuide(task, freeformTaskInfo);
    }

    private void updateVivoFreeFormTaskInfoIfNeeded(Task task, WindowContainerTransaction.Change value, boolean force) {
        TaskDisplayArea displayArea;
        if (task == null || !task.inVivoFreeformWindowingMode() || value == null || value.getFreeformState() == null) {
            return;
        }
        Bundle state = value.getFreeformState();
        boolean changeToFold = state.getBoolean("changeToFold", false);
        boolean orientationChange = state.getBoolean("orientationChange", false);
        boolean change = changeToFold || orientationChange;
        if (!change && !force) {
            return;
        }
        VivoFreeformTaskInfo freeformTaskInfo = new VivoFreeformTaskInfo();
        freeformTaskInfo.mTaskId = task.mTaskId;
        Rect rect = (Rect) state.getParcelable("freeform_display_bound", Rect.class);
        if (rect != null) {
            freeformTaskInfo.mDisplayBounds.set(rect);
        }
        freeformTaskInfo.freeformScale = state.getFloat("pendingScale");
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().updateVivoFreeformTaskInfo(task.getRootTask(), freeformTaskInfo);
        if (state.getBoolean("pending_land_mode", false) && (displayArea = task.getDisplayArea()) != null) {
            displayArea.setVivoFreeformLandscapeMode(task, true);
        }
        if (changeToFold || (VivoFreeformUtils.isFos15() && orientationChange)) {
            VivoFreeformWindowManager.getInstance().updateVivoFreeformGuide(task, freeformTaskInfo);
        }
    }

    public Bundle getMinimizeVivoFreeFormInfo(Rect scaleRealtimeRect, Rect scaledBound, Task freeFormTask, boolean moveOutScreen) {
        List<Bundle> bundles = this.mService.mWindowManager.getVivoFreeformTasks();
        boolean repetitive = false;
        if (bundles != null) {
            for (Bundle bundle : bundles) {
                boolean z = bundle.getBoolean("is_minimized", false);
                repetitive = z;
                if (z) {
                    break;
                }
            }
        }
        ActivityRecord topRealVisibleActivity = freeFormTask.getTopRealVisibleActivity();
        if (topRealVisibleActivity == null) {
            return null;
        }
        boolean miniState = this.mService.mWindowManager.isVivoFreeformMiniWindowMode(topRealVisibleActivity.appToken);
        return VivoFreeFormMinimizeHelper.getMinimizeVivoFreeFormInfo(this.mService.mWindowManager, scaleRealtimeRect, scaledBound, freeFormTask != null ? freeFormTask.getDisplayArea().getVivoFreeformTaskScale(freeFormTask.getRootTask()) : 1.0f, repetitive, miniState, moveOutScreen);
    }

    public void handleAppLockCloseForFreeform(Transition transition, ActivityTaskManagerService atms) {
        if (transition != null && transition.mType == 2) {
            Iterator it = transition.mTargets.iterator();
            while (it.hasNext()) {
                Transition.ChangeInfo target = (Transition.ChangeInfo) it.next();
                if (target != null && (target.mContainer instanceof ActivityRecord)) {
                    ActivityRecord record = target.mContainer;
                    if (record.isPasswordActivity() || record.isPasswordAuthenActivity()) {
                        if (record.isFinishing() && record.getTaskDisplayArea() != null && record.getTaskDisplayArea().hasVisibleVivoFreeformTask()) {
                            VivoFreeformUtils.changeFocusToVisibleTaskExFreeform(this.mService);
                        }
                    }
                }
            }
        }
        if (transition != null && transition.mType == 4 && (transition.getFlags() & 4) != 0 && this.mService.mWindowManager.isInVivoFreeform()) {
            Iterator it2 = transition.mTargets.iterator();
            while (it2.hasNext()) {
                Transition.ChangeInfo target2 = (Transition.ChangeInfo) it2.next();
                if (target2 != null && (target2.mContainer instanceof Task)) {
                    Task task = target2.mContainer;
                    ActivityRecord record2 = task != null ? task.getTopResumedActivity() : null;
                    if (record2 != null && task.inVivoFreeformWindowingMode() && record2.getTaskDisplayArea() != null && record2.getTaskDisplayArea().hasVisibleVivoFreeformTask()) {
                        VivoFreeformUtils.changeFocusToVisibleTaskExFreeform(this.mService);
                        VSlog.d("VivoWOCImpl", "change focus to fullscreen when TRANSIT_TO_BACK for task");
                    }
                }
            }
        }
    }

    private void onFreeformOrationChangeEnd(final Task task) {
        if ((FtBuild.getRomVersion() >= 14.0f || VivoFreeformUtils.isFos15()) && task != null && task.inVivoFreeformWindowingMode() && !task.getTaskDisplayArea().isVivoFreeformMiniWindowMode(task)) {
            VivoFreeformUtils.postWmsRunLocked(new Runnable() { // from class: com.android.server.wm.VivoWOCImpl$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onFreeformOrationChangeEnd$6(task);
                }
            }, this.mService.mWindowManager);
            IVivoTask instance = task.getVivoInjectInstance();
            if (instance != null) {
                instance.setOrientationChange(false);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onFreeformOrationChangeEnd$6(Task task) {
        this.mService.mWindowManager.showFreeformResizeGuideWhenVisible(task);
    }

    private boolean needRemoveTask(String shortComponentName, String callingPkg) {
        return (shortComponentName == null || callingPkg == null || shortComponentName.isEmpty() || callingPkg.isEmpty() || !VivoFreeformUtils.SPECIAL_AUTHORIZED_ACTIVITY_NEED_REMOVE_TASK.contains(shortComponentName) || !VivoFreeformUtils.SPECIAL_AUTHORIZED_CALLING_PACKAGENAME_NEED_REMOVE_TASK.contains(callingPkg)) ? false : true;
    }
}
