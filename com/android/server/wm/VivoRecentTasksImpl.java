package com.android.server.wm;

import android.app.ActivityTaskManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import com.vivo.framework.vperf.VPerfControl;
import com.vivo.services.qos.QoSConstants;
import java.util.ArrayList;
import java.util.function.Consumer;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoRecentTasksImpl implements IVivoRecentTasks {
    static final String TAG = "VivoRecentTasksImpl";
    static final int mMaxOldTwinStackNum = 9;
    private final AbsVivoPerfManager mUxPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
    final ArrayList<String> NON_TRIMMABLE_WHITELIST = new ArrayList<String>() { // from class: com.android.server.wm.VivoRecentTasksImpl.1
        {
            add("com.vivo.simplelauncher");
            add(QoSConstants.PKG_CALLER_UI);
            add("com.vivo.bsptest");
            add(QoSConstants.PKG_NAME_GLOBAL_SEARCH);
            add("com.vivo.gallery");
            add("com.android.filemanager");
        }
    };

    public void dummy() {
        VSlog.i(TAG, "dummy, this=" + this);
    }

    public void removeOldTwinStacks(Task removedTask, Task newTaskRecord) {
        Task removedRootTask;
        TaskDisplayArea taskDisplayArea;
        if (removedTask != null && newTaskRecord != null && removedTask.mAtmService.mAmInternal.isInActivityNumControl() && removedTask.getRootTask() != newTaskRecord.getRootTask() && (removedRootTask = removedTask.getRootTask()) != null && (taskDisplayArea = removedTask.getDisplayArea()) != null && taskDisplayArea.getRootTaskCount() > ActivityTaskManager.getMaxRecentTasksStatic()) {
            int activityCount = removedTask.getChildCount();
            ActivityRecord topActivityInRemovedTask = activityCount >= 1 ? removedTask.getChildAt(activityCount - 1).asActivityRecord() : null;
            VSlog.i(TAG, "removeOldTwinStacks topActivityInRemovedTask=" + topActivityInRemovedTask + ",taskDisplayArea.getStackCount=" + taskDisplayArea.getRootTaskCount());
            if (topActivityInRemovedTask == null) {
                return;
            }
            ComponentName topActivityComponentNameOfRemovedTask = topActivityInRemovedTask.mActivityComponent;
            int userIdofRemovedTask = topActivityInRemovedTask.mUserId;
            ArrayList<Task> activityStacks = new ArrayList<>();
            final ArrayList<Task> rootTasks = new ArrayList<>();
            taskDisplayArea.forAllRootTasks(new Consumer() { // from class: com.android.server.wm.VivoRecentTasksImpl$$ExternalSyntheticLambda0
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    rootTasks.add((Task) obj);
                }
            });
            boolean foundRemovedRootTask = false;
            for (int i = 0; i < rootTasks.size(); i++) {
                Task rootTask = rootTasks.get(i);
                if (rootTask == removedRootTask) {
                    foundRemovedRootTask = true;
                }
                if (foundRemovedRootTask) {
                    if (rootTask.getWindowingMode() != removedRootTask.getWindowingMode()) {
                        VSlog.d(TAG, "windowmode of removedStack: " + removedRootTask.getWindowingMode() + " windowmode of me:" + rootTask.getWindowingMode());
                    } else {
                        ActivityRecord topActivityRecord = rootTask.getTopActivity(true, true);
                        if (topActivityRecord != null && topActivityRecord.getTask() != null && !topActivityRecord.getTask().inRecents && topActivityRecord.mUserId == userIdofRemovedTask && topActivityRecord.mActivityComponent != null && topActivityRecord.mActivityComponent.equals(topActivityComponentNameOfRemovedTask)) {
                            activityStacks.add(rootTask);
                        }
                    }
                }
            }
            int i2 = activityStacks.size();
            if (i2 > 9) {
                for (int i3 = activityStacks.size() - 1; i3 >= 9; i3--) {
                    VSlog.d(TAG, "finish stack " + activityStacks.get(i3).getRootTaskId() + " because there are too many activity:" + topActivityComponentNameOfRemovedTask);
                    Task currentTask = activityStacks.get(i3);
                    if (!currentTask.hasChild()) {
                        currentTask.removeIfPossible("finishActivityImmediately");
                    } else {
                        currentTask.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoRecentTasksImpl$$ExternalSyntheticLambda1
                            @Override // java.util.function.Consumer
                            public final void accept(Object obj) {
                                VivoRecentTasksImpl.lambda$removeOldTwinStacks$1((ActivityRecord) obj);
                            }
                        });
                    }
                }
            }
        }
    }

    static /* synthetic */ void lambda$removeOldTwinStacks$1(ActivityRecord r) {
        VSlog.d(TAG, "finishActivityImmediatelyLocked: finishing " + r);
        r.destroyIfPossible("finishActivityImmediately");
    }

    public boolean isSimilarForInvalidTaskInFreeform(ActivityTaskManagerService mService, Task task, Task other) {
        if (mService != null && mService.mWindowManager != null && mService.mWindowManager.isVivoFreeformFeatureSupport() && task != null && other != null && task.getWindowingMode() != other.getWindowingMode()) {
            int activityType = task.getActivityType();
            boolean isUndefinedType = activityType == 0;
            int otherActivityType = other.getActivityType();
            boolean isOtherUndefinedType = otherActivityType == 0;
            boolean isCompatibleType = activityType == otherActivityType || isUndefinedType || isOtherUndefinedType;
            if (!isCompatibleType) {
                return false;
            }
            if ((task.inVivoFreeformWindowingMode() && mService.isVivoFreeformValid()) || (other.inVivoFreeformWindowingMode() && !mService.isVivoFreeformValid())) {
                Intent intent = task.intent;
                Intent trIntent = other.intent;
                boolean sameAffinity = task.affinity != null && task.affinity.equals(other.affinity);
                boolean sameIntent = intent != null && intent.filterEquals(trIntent);
                VSlog.d(TAG, "similarForInvalidTaskInSplit with task = " + task + ",other task = " + other + ",sameAffinity is " + sameAffinity + ",sameIntent is " + sameIntent);
                return sameIntent || sameAffinity;
            }
        }
        return false;
    }

    public boolean containsFrozenActivities(Task tr) {
        if (tr != null && tr.getParent() != null) {
            for (int i = tr.getChildCount() - 1; i >= 0; i--) {
                ActivityRecord r = tr.getChildAt(i).asActivityRecord();
                if (r != null && r.app != null && r.app.isFrozen()) {
                    VSlog.d(TAG, "find a frozen activity: " + r);
                    return true;
                }
            }
        }
        return false;
    }

    public void removeBoost(Task task) {
        Intent intent;
        ComponentName componentName;
        if (task == null || (intent = task.getBaseIntent()) == null || (componentName = intent.getComponent()) == null) {
            return;
        }
        String taskPkgName = componentName.getPackageName();
        if (this.mUxPerf != null) {
            if (VPerfControl.isLessAndoidT()) {
                this.mUxPerf.perfUXEngine_events(4, 0, taskPkgName, 0);
            } else {
                this.mUxPerf.perfEvent(4243, taskPkgName, 2, new int[]{0, 0});
            }
        }
    }

    public boolean isTrimmableIfNeed(Task task) {
        if (task.realActivity != null && this.NON_TRIMMABLE_WHITELIST.contains(task.realActivity.getPackageName())) {
            VSlog.i(TAG, "Prevent task: " + task + " from removing by onRecentTaskRemoved");
            return false;
        }
        return true;
    }
}
