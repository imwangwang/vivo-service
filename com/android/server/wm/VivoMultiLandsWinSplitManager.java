package com.android.server.wm;

import android.app.ActivityOptions;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Rect;
import android.os.UserHandle;
import com.android.internal.os.PerfThread;
import com.android.server.am.ActivityManagerService;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.uri.NeededUriGrants;
import java.util.Iterator;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoMultiLandsWinSplitManager {
    private static final String MAGIC_WINDOW_FINISH_EVENT = "activity finish for magicwindow";
    private static final String TAG = "VivoMultiLandsWinSplitManager";
    private ActivityManagerService mAms;
    public Task SplitStack = null;
    private VivoMultiLandsWindowService mService = null;
    private ConcurrentHashMap<String, Integer> mMainActivityStackList = new ConcurrentHashMap<>();

    public void init(ActivityManagerService ams, VivoMultiLandsWindowService service) {
        this.mService = service;
        this.mAms = ams;
    }

    private Task createTaskForSplit(ActivityRecord activity, Task task) {
        Task newTask;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAms.mActivityTaskManager.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                TaskDisplayArea tda = this.mService.getDisplayContent().getDefaultTaskDisplayArea();
                newTask = tda.getOrCreateRootTask(1, activity.getActivityType(), true);
                if (newTask != null && newTask != task) {
                    if (activity.inVivoMagicWindowingMode()) {
                        activity.getRequestedOverrideConfiguration().windowConfiguration.setBounds((Rect) null);
                        activity.getRequestedOverrideConfiguration().windowConfiguration.setAppBounds((Rect) null);
                    }
                    activity.reparent(newTask, 0, "magicwin move activity to new task for split mode");
                    newTask.isMwNewTaskSplitStack = true;
                    newTask.affinity += ".mw_split_task" + newTask.mTaskId;
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return newTask;
    }

    private boolean dismissSplitTasks(String pkg, int taskId) {
        Task task = this.mAms.mActivityTaskManager.mVivoSplitScreenManager.getRootStageTask().getTopMostTask();
        final Task parentTask = task.getParent() != null ? task.getParent().asTask() : null;
        final Task mainStageTask = this.mAms.mActivityTaskManager.mVivoSplitScreenManager.getMainStageTask();
        final Task sideStageTask = this.mAms.mActivityTaskManager.mVivoSplitScreenManager.getSideStageTask();
        VSlog.i(TAG, "dismissSplitStacks : task = " + task + ", pkg = " + pkg + ", taskId = " + taskId);
        if (taskId != task.mTaskId) {
            return false;
        }
        if (parentTask == mainStageTask || parentTask == sideStageTask) {
            PerfThread.getHandler().postDelayed(new Runnable() { // from class: com.android.server.wm.VivoMultiLandsWinSplitManager$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$dismissSplitTasks$0(parentTask, sideStageTask, mainStageTask);
                }
            }, 150L);
            this.SplitStack = null;
            return true;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$dismissSplitTasks$0(Task parentTask, Task sideStageTask, Task mainStageTask) {
        this.mAms.mActivityTaskManager.getVivoSplitScreenManager().dismissSplitTasks((parentTask == sideStageTask ? mainStageTask.mRemoteToken : sideStageTask.mRemoteToken).toWindowContainerToken(), VivoMultiLandsConstants.FUNC_SET_TASK_POS);
    }

    private Task findTaskByTaskId(final int mainTaskId, final int userId, Task mainStageTask, Task sideStageTask) {
        TaskDisplayArea tda = this.mService.getDisplayContent().getDefaultTaskDisplayArea();
        Task task = tda.getTask(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWinSplitManager$$ExternalSyntheticLambda0
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoMultiLandsWinSplitManager.lambda$findTaskByTaskId$1(mainTaskId, userId, (Task) obj);
            }
        });
        if (task == null) {
            task = mainStageTask.getTask(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWinSplitManager$$ExternalSyntheticLambda1
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoMultiLandsWinSplitManager.lambda$findTaskByTaskId$2(mainTaskId, userId, (Task) obj);
                }
            });
        }
        if (task == null) {
            return sideStageTask.getTask(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWinSplitManager$$ExternalSyntheticLambda2
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoMultiLandsWinSplitManager.lambda$findTaskByTaskId$3(mainTaskId, userId, (Task) obj);
                }
            });
        }
        return task;
    }

    static /* synthetic */ boolean lambda$findTaskByTaskId$1(int mainTaskId, int userId, Task t) {
        return t.isLeafTask() && t.mTaskId == mainTaskId && t.mUserId == userId;
    }

    static /* synthetic */ boolean lambda$findTaskByTaskId$2(int mainTaskId, int userId, Task t) {
        return t.isLeafTask() && t.mTaskId == mainTaskId && t.mUserId == userId;
    }

    static /* synthetic */ boolean lambda$findTaskByTaskId$3(int mainTaskId, int userId, Task t) {
        return t.isLeafTask() && t.mTaskId == mainTaskId && t.mUserId == userId;
    }

    private Task findMwNewTask(final int userId, Task stageTask) {
        TaskDisplayArea tda = this.mService.getDisplayContent().getDefaultTaskDisplayArea();
        Task found = tda.getTask(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWinSplitManager$$ExternalSyntheticLambda8
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoMultiLandsWinSplitManager.lambda$findMwNewTask$4(userId, (Task) obj);
            }
        });
        if (found == null) {
            return stageTask.getTask(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWinSplitManager$$ExternalSyntheticLambda9
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoMultiLandsWinSplitManager.lambda$findMwNewTask$5(userId, (Task) obj);
                }
            });
        }
        return found;
    }

    static /* synthetic */ boolean lambda$findMwNewTask$4(int userId, Task t) {
        return t.isLeafTask() && t.isMwNewTaskSplitStack && t.mUserId == userId;
    }

    static /* synthetic */ boolean lambda$findMwNewTask$5(int userId, Task t) {
        return t.isLeafTask() && t.isMwNewTaskSplitStack && t.mUserId == userId;
    }

    private void startMainActivity(int userId, Task stageTask) {
        Intent intent = new Intent();
        intent.setClassName("com.tencent.mm", "com.tencent.mm.ui.LauncherUI");
        intent.setFlags(268435456);
        ActivityOptions options = ActivityOptions.makeBasic();
        options.setLaunchWindowingMode(6);
        options.setLaunchRootTask(stageTask.mRemoteToken.toWindowContainerToken());
        VivoMultiLandsWindowService.mContext.startActivityAsUser(intent, options.toBundle(), UserHandle.of(userId));
    }

    private void adjustActivityPositionInSplit(String pkg, final int taskId) {
        PerfThread.getHandler().postDelayed(new Runnable() { // from class: com.android.server.wm.VivoMultiLandsWinSplitManager$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$adjustActivityPositionInSplit$7(taskId);
            }
        }, 150L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$adjustActivityPositionInSplit$7(int taskId) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAms.mActivityTaskManager.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Task task = this.mAms.mActivityTaskManager.mVivoSplitScreenManager.getRootStageTask().getTopMostTask();
                Task parentTask = task.getParent() != null ? task.getParent().asTask() : null;
                Task mainStageTask = this.mAms.mActivityTaskManager.mVivoSplitScreenManager.getMainStageTask();
                Task sideStageTask = this.mAms.mActivityTaskManager.mVivoSplitScreenManager.getSideStageTask();
                VSlog.i(TAG, "adjustActivityPositionInSplit : task = " + task + " taskId:" + taskId + " to right task ");
                int freezeDuration = 150;
                if (taskId == task.mTaskId && task.inSplitScreenWindowingMode()) {
                    this.mAms.mActivityTaskManager.deferWindowLayout();
                    this.mAms.mActivityTaskManager.mWindowManager.startFreezingScreen(0, 0);
                    this.mAms.mActivityTaskManager.mInAdjustActivityPositionInSplit = true;
                    try {
                        ActivityRecord topActivity = task.getTopActivity(false, true);
                        VSlog.i(TAG, "setTaskPosition : topActivity = " + topActivity + " parentTask: " + parentTask);
                        if (topActivity != null && parentTask == sideStageTask) {
                            Task mainStageTop = mainStageTask.getTopMostTask();
                            if (task.isMwNewTaskSplitStack || isNewTaskActivityTask(task)) {
                                int mainTaskId = getMainActivityTaskId(topActivity);
                                if (mainTaskId != -1) {
                                    Task mainTask = findTaskByTaskId(mainTaskId, task.mUserId, mainStageTask, sideStageTask);
                                    if (mainTask == null) {
                                        startMainActivity(task.mUserId, sideStageTask);
                                        task.reparent(mainStageTask, mainStageTask.getChildCount());
                                        freezeDuration = 400;
                                    } else {
                                        task.reparent(mainStageTask, mainStageTask.getChildCount());
                                        if (mainTask.isDescendantOf(sideStageTask)) {
                                            mainTask.moveToFront("moveSplitStackToFront");
                                        } else {
                                            mainTask.reparent(sideStageTask, sideStageTask.getChildCount());
                                        }
                                    }
                                }
                            } else if (mainStageTop == null || !mainStageTop.isMwNewTaskSplitStack || topActivity.mUserId != mainStageTop.mUserId) {
                                Task found = findMwNewTask(task.mUserId, mainStageTask);
                                if (found == null) {
                                    found = this.mService.getDisplayContent().getDefaultTaskDisplayArea().getOrCreateRootTask(1, topActivity.getActivityType(), true);
                                    found.isMwNewTaskSplitStack = true;
                                    found.affinity += ".mw_split_task" + found.mTaskId;
                                }
                                ActivityRecord rightTopActivity = found.getTopActivity(false, true);
                                if (!found.inSplitScreenWindowingMode()) {
                                    found.reparent(mainStageTask, mainStageTask.getChildCount(), false, "magicwin move activity to new task for split mode");
                                }
                                if (topActivity.inVivoMagicWindowingMode()) {
                                    topActivity.getRequestedOverrideConfiguration().windowConfiguration.setBounds((Rect) null);
                                    topActivity.getRequestedOverrideConfiguration().windowConfiguration.setAppBounds((Rect) null);
                                }
                                topActivity.reparent(found, found.getChildCount(), "magicwin move activity to new task for split mode");
                                if (rightTopActivity != null && isNeedDestroyWhenReplaceOnRight(rightTopActivity)) {
                                    rightTopActivity.finishIfPossible(0, (Intent) null, (NeededUriGrants) null, MAGIC_WINDOW_FINISH_EVENT, true);
                                }
                                found.moveToFront("moveSplitStackToFront");
                            } else {
                                ActivityRecord rightTopActivity2 = mainStageTop.getTopActivity(false, true);
                                VSlog.i(TAG, "setTaskPosition : topActivity = " + topActivity + " to mainStageTop: " + mainStageTop + " isNeedDestroyWhenReplaceOnRight:" + isNeedDestroyWhenReplaceOnRight(rightTopActivity2));
                                topActivity.reparent(mainStageTop, mainStageTop.getChildCount(), "moveLeftSplitActivityToRight");
                                if (rightTopActivity2 != null) {
                                    mainStageTop.setPendingPauseRecord(rightTopActivity2);
                                }
                                mainStageTop.startPausing(false, (ActivityRecord) null, "moveLeftSplitActivityToRight");
                                mainStageTop.setPendingPauseRecord((ActivityRecord) null);
                                if (rightTopActivity2 != null && isNeedDestroyWhenReplaceOnRight(rightTopActivity2)) {
                                    rightTopActivity2.finishIfPossible(0, (Intent) null, (NeededUriGrants) null, MAGIC_WINDOW_FINISH_EVENT, true);
                                }
                            }
                        } else {
                            if (topActivity != null && parentTask == mainStageTask) {
                                Task sideStageTop = sideStageTask.getTopMostTask();
                                if (task.isMwNewTaskSplitStack || isNewTaskActivityTask(task)) {
                                    int mainTaskId2 = getMainActivityTaskId(topActivity);
                                    if (mainTaskId2 != -1) {
                                        Task mainTask2 = findTaskByTaskId(mainTaskId2, task.mUserId, mainStageTask, sideStageTask);
                                        if (mainTask2 == null) {
                                            startMainActivity(task.mUserId, mainStageTask);
                                            task.reparent(sideStageTask, sideStageTask.getChildCount());
                                            freezeDuration = 400;
                                        } else {
                                            task.reparent(sideStageTask, sideStageTask.getChildCount());
                                            if (mainTask2.isDescendantOf(mainStageTask)) {
                                                mainTask2.moveToFront("moveSplitStackToFront");
                                            } else {
                                                mainTask2.reparent(mainStageTask, mainStageTask.getChildCount(), false, "moveMainTaskToSplit");
                                            }
                                        }
                                    }
                                } else if (sideStageTop == null || !sideStageTop.isMwNewTaskSplitStack || topActivity.mUserId != sideStageTop.mUserId) {
                                    Task found2 = findMwNewTask(task.mUserId, sideStageTask);
                                    if (found2 == null) {
                                        found2 = this.mService.getDisplayContent().getDefaultTaskDisplayArea().getOrCreateRootTask(1, topActivity.getActivityType(), true);
                                        found2.isMwNewTaskSplitStack = true;
                                        found2.affinity += ".mw_split_task" + found2.mTaskId;
                                    }
                                    ActivityRecord rightTopActivity3 = found2.getTopActivity(false, true);
                                    if (!found2.inSplitScreenWindowingMode()) {
                                        found2.reparent(sideStageTask, sideStageTask.getChildCount(), false, "magicwin move activity to new task for split mode");
                                    }
                                    if (topActivity.inVivoMagicWindowingMode()) {
                                        topActivity.getRequestedOverrideConfiguration().windowConfiguration.setBounds((Rect) null);
                                        topActivity.getRequestedOverrideConfiguration().windowConfiguration.setAppBounds((Rect) null);
                                    }
                                    topActivity.reparent(found2, found2.getChildCount(), "magicwin move activity to new task for split mode");
                                    if (rightTopActivity3 != null && isNeedDestroyWhenReplaceOnRight(rightTopActivity3)) {
                                        rightTopActivity3.finishIfPossible(0, (Intent) null, (NeededUriGrants) null, MAGIC_WINDOW_FINISH_EVENT, true);
                                    }
                                    found2.moveToFront("moveSplitStackToFront");
                                } else {
                                    ActivityRecord rightTopActivity4 = sideStageTop.getTopActivity(false, true);
                                    VSlog.i(TAG, "setTaskPosition : topActivity = " + topActivity + " to sideStageTop: " + sideStageTop + " isNeedDestroyWhenReplaceOnRight:" + isNeedDestroyWhenReplaceOnRight(rightTopActivity4));
                                    topActivity.reparent(sideStageTop, sideStageTop.getChildCount(), "moveLeftSplitActivityToRight");
                                    if (rightTopActivity4 != null) {
                                        sideStageTop.setPendingPauseRecord(rightTopActivity4);
                                    }
                                    sideStageTop.startPausing(false, (ActivityRecord) null, "moveLeftSplitActivityToRight");
                                    sideStageTop.setPendingPauseRecord((ActivityRecord) null);
                                    if (rightTopActivity4 != null && isNeedDestroyWhenReplaceOnRight(rightTopActivity4)) {
                                        rightTopActivity4.finishIfPossible(0, (Intent) null, (NeededUriGrants) null, MAGIC_WINDOW_FINISH_EVENT, true);
                                    }
                                }
                            }
                            this.mAms.mActivityTaskManager.mRootWindowContainer.ensureActivitiesVisible();
                            this.mAms.mActivityTaskManager.mRootWindowContainer.resumeFocusedTasksTopActivities();
                            this.mAms.mActivityTaskManager.mInAdjustActivityPositionInSplit = false;
                            this.mAms.mActivityTaskManager.continueWindowLayout();
                            PerfThread.getHandler().postDelayed(new Runnable() { // from class: com.android.server.wm.VivoMultiLandsWinSplitManager$$ExternalSyntheticLambda7
                                @Override // java.lang.Runnable
                                public final void run() {
                                    this.f$0.lambda$adjustActivityPositionInSplit$6();
                                }
                            }, freezeDuration);
                        }
                        this.mAms.mActivityTaskManager.mRootWindowContainer.ensureActivitiesVisible();
                        this.mAms.mActivityTaskManager.mRootWindowContainer.resumeFocusedTasksTopActivities();
                        this.mAms.mActivityTaskManager.mInAdjustActivityPositionInSplit = false;
                        this.mAms.mActivityTaskManager.continueWindowLayout();
                        PerfThread.getHandler().postDelayed(new Runnable() { // from class: com.android.server.wm.VivoMultiLandsWinSplitManager$$ExternalSyntheticLambda7
                            @Override // java.lang.Runnable
                            public final void run() {
                                this.f$0.lambda$adjustActivityPositionInSplit$6();
                            }
                        }, freezeDuration);
                    } catch (Throwable th) {
                        this.mAms.mActivityTaskManager.mInAdjustActivityPositionInSplit = false;
                        this.mAms.mActivityTaskManager.continueWindowLayout();
                        PerfThread.getHandler().postDelayed(new Runnable() { // from class: com.android.server.wm.VivoMultiLandsWinSplitManager$$ExternalSyntheticLambda7
                            @Override // java.lang.Runnable
                            public final void run() {
                                this.f$0.lambda$adjustActivityPositionInSplit$6();
                            }
                        }, freezeDuration);
                        throw th;
                    }
                }
            } catch (Throwable th2) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th2;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$adjustActivityPositionInSplit$6() {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAms.mActivityTaskManager.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mAms.mActivityTaskManager.mWindowManager.stopFreezingScreen();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void setTaskPosition(String pkg, int taskId, int targetPosition) {
        Task focusTask = this.mService.getFocusedTopTask();
        if (focusTask == null || pkg == null || !this.mService.getConfig().isSupportAppTaskSplitScreen(pkg)) {
            return;
        }
        if (targetPosition == 0 && focusTask == this.mAms.mActivityTaskManager.mVivoSplitScreenManager.getRootStageTask() && dismissSplitTasks(pkg, taskId)) {
            return;
        }
        if (this.mAms.mActivityTaskManager.isSplitScreenModeActivated() && targetPosition == 2) {
            adjustActivityPositionInSplit(pkg, taskId);
            return;
        }
        int position = this.mService.getBoundsPosition(focusTask, focusTask.getTopActivity(false, true).getRequestedOverrideBounds());
        final Task mainTask = getMainActivityStack(focusTask.getTopActivity(false, true));
        VSlog.i(TAG, "setTaskPosition : focusTask = " + focusTask + ", pkg = " + pkg + ", taskId = " + taskId + ", targetPosition = " + targetPosition + ", mainTask = " + mainTask + ", position = " + position);
        if (mainTask == null || !mainTask.inVivoMagicWindowingMode()) {
            if (mainTask == null && focusTask.inVivoMagicWindowingMode() && taskId == focusTask.mTaskId) {
                this.mAms.mActivityTaskManager.mVivoSplitScreenManager.enterSplitScreenFromAppMenu((Task) null, focusTask, new ComponentName("com.tencent.mm", "com.tencent.mm.ui.LauncherUI"), 1);
                return;
            }
            return;
        }
        if (targetPosition == 1 || position == targetPosition) {
            return;
        }
        if (mainTask != focusTask) {
            VSlog.i(TAG, "setTaskPosition mainTask:" + mainTask + " focusTask:" + focusTask);
            if (targetPosition == 2) {
                this.SplitStack = focusTask;
                this.SplitStack.isMwNewTaskSplitStack = true;
                this.mAms.mActivityTaskManager.mVivoSplitScreenManager.enterSplitScreenFromAppMenu(mainTask, focusTask, (ComponentName) null, 1);
                return;
            }
            return;
        }
        this.mAms.mActivityTaskManager.deferWindowLayout();
        this.mAms.mActivityTaskManager.mWindowManager.startFreezingScreen(0, 0);
        try {
            ActivityRecord top = focusTask.getTopActivity(false, true);
            if (this.mService.getConfig().isNeedStartByNewTaskActivity(pkg, this.mService.getClassName(top))) {
                Task focusTask2 = createTaskForSplit(top, focusTask);
                if (focusTask2 == null) {
                    return;
                }
                if (this.SplitStack != null && this.SplitStack != focusTask2 && isNeedDestroyWhenReplaceOnRightTask(this.SplitStack)) {
                    if (this.SplitStack.mUserId == focusTask2.mUserId) {
                        this.mAms.mActivityTaskManager.removeTask(this.SplitStack.mTaskId);
                    } else {
                        TaskDisplayArea tda = this.mService.getDisplayContent().getDefaultTaskDisplayArea();
                        Task found = tda.getTask(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWinSplitManager$$ExternalSyntheticLambda3
                            @Override // java.util.function.Predicate
                            public final boolean test(Object obj) {
                                return this.f$0.lambda$setTaskPosition$8((Task) obj);
                            }
                        });
                        if (found != null && isNeedDestroyWhenReplaceOnRightTask(found)) {
                            this.mAms.mActivityTaskManager.removeTask(found.mTaskId);
                            this.mAms.mActivityTaskManager.getRecentTasks().remove(found);
                        }
                    }
                }
                this.SplitStack = focusTask2;
                this.mAms.mActivityTaskManager.mRootWindowContainer.ensureActivitiesVisible((ActivityRecord) null);
                this.mAms.mActivityTaskManager.mRootWindowContainer.resumeFocusedTasksTopActivities();
                this.mAms.mActivityTaskManager.getRecentTasks().add(focusTask2);
                this.mAms.mActivityTaskManager.continueWindowLayout();
                this.mAms.mActivityTaskManager.mWindowManager.stopFreezingScreen();
                PerfThread.getHandler().postDelayed(new Runnable() { // from class: com.android.server.wm.VivoMultiLandsWinSplitManager$$ExternalSyntheticLambda4
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$setTaskPosition$9(mainTask);
                    }
                }, 150L);
            }
        } finally {
            this.mAms.mActivityTaskManager.continueWindowLayout();
            this.mAms.mActivityTaskManager.mWindowManager.stopFreezingScreen();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$setTaskPosition$8(Task t) {
        return t.isLeafTask() && t.isMwNewTaskSplitStack && t.mUserId == this.SplitStack.mUserId;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setTaskPosition$9(Task mainTask) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAms.mActivityTaskManager.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mAms.mActivityTaskManager.mVivoSplitScreenManager.enterSplitScreenFromAppMenu(mainTask, this.SplitStack, (ComponentName) null, 1);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private boolean isNeedDestroyWhenReplaceOnRightTask(Task task) {
        Iterator<ActivityRecord> it = this.mService.getAllActivities(task).iterator();
        while (it.hasNext()) {
            if (isNeedDestroyWhenReplaceOnRight(it.next())) {
                return true;
            }
        }
        return false;
    }

    private boolean isNewTaskActivityTask(Task task) {
        Iterator<ActivityRecord> it = this.mService.getAllActivities(task).iterator();
        while (it.hasNext()) {
            if (!isNeedNewTaskActivity(it.next(), true)) {
                return false;
            }
        }
        return true;
    }

    private boolean isNeedDestroyWhenReplaceOnRight(ActivityRecord activity) {
        return activity != null && this.mService.getConfig().isNeedDestroyWhenReplaceOnRight(this.mService.getPackageName(activity), this.mService.getClassName(activity));
    }

    private boolean isNeedNewTaskActivity(ActivityRecord activity, boolean checkSpecial) {
        if (checkSpecial && activity != null && "com.tencent.mm.plugin.finder.ui.FinderHomeAffinityUI".equals(this.mService.getClassName(activity))) {
            return true;
        }
        return this.mService.getConfig().isNeedStartByNewTaskActivity(this.mService.getPackageName(activity), this.mService.getClassName(activity));
    }

    public void addOrUpdateMainActivityStat(ActivityRecord ar) {
        if (this.mService.isMainPage(ar) || this.mService.isAttachedPage(ar)) {
            int taskId = ar.getTask() != null ? ar.getTask().mTaskId : -1;
            VSlog.i(TAG, "addOrUpdateMainActivityStat ar.mUserId:" + ar.mUserId + " ar.getTaskId():" + taskId);
            this.mMainActivityStackList.put(this.mService.getJoinStr(this.mService.getPackageName(ar), ar.mUserId), Integer.valueOf(taskId));
        }
    }

    public boolean isMainStack(String pkg, Task task) {
        Task mainTask = getMainActivityStack(task.getTopActivity(false, true));
        return this.mService.getConfig().isSupportAppTaskSplitScreen(pkg) && task != null && mainTask != null && mainTask.mTaskId == task.mTaskId;
    }

    public Task getMainActivityStack(ActivityRecord ar) {
        String pkg = this.mService.getRealPkgName(ar);
        if (pkg == null) {
            return null;
        }
        return getMainActivityStack(pkg, ar.mUserId);
    }

    public int getMainActivityTaskId(ActivityRecord ar) {
        String pkg = this.mService.getRealPkgName(ar);
        if (pkg == null) {
            return -1;
        }
        Integer taskId = this.mMainActivityStackList.get(this.mService.getJoinStr(pkg, ar.mUserId));
        return taskId.intValue();
    }

    public Task getMainActivityStack(String pkgName, int userId) {
        Integer taskId = this.mMainActivityStackList.get(this.mService.getJoinStr(pkgName, userId));
        if (taskId == null) {
            return null;
        }
        return this.mService.getDisplayContent().getRootTask(taskId.intValue());
    }
}
