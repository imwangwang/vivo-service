package com.android.server.wm;

import android.app.ActivityOptions;
import android.app.ActivityTaskManager;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.VivoFreeformUtil;
import android.util.VivoMwUtils;
import android.view.Display;
import com.android.internal.os.PerfHintThread;
import com.android.internal.os.PerfThread;
import com.android.server.wm.ActivityRecord;
import com.vivo.framework.vperf.VPerfControl;
import com.vivo.services.rms.RmsInjectorImpl;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vivocast.VivoCastManager;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoRootWindowContainerImpl implements IVivoRootWindowContainer {
    private RootWindowContainer mRoot;
    private WindowManagerService mWmService;
    public static boolean mPerfSendTapHint = false;
    public static boolean mIsPerfBoostAcquired = false;
    public static int mPerfHandle = -1;
    public static final List<String> SPECIAL_PACKAGE_LIST_FREEFORM = new ArrayList(Arrays.asList("com.youku.phone", PivotConstant.PKG_IQIYI, PivotConstant.PKG_QQ_LIVE, "com.hunantv.imgo.activity"));
    private String TAG = "VivoRootWindowContainerImpl";
    public AbsVivoPerfManager mPerfBoost = null;
    public AbsVivoPerfManager mUxPerf = null;
    private ActivityRecord mWindowTranslucencyChangedActivity = null;
    private boolean mSendProcessChangedForTranslucencyActivity = false;

    public VivoRootWindowContainerImpl(RootWindowContainer root, WindowManagerService wms) {
        this.mRoot = null;
        this.mWmService = null;
        this.mRoot = root;
        this.mWmService = wms;
    }

    public void magicWindowinitForVirtual(Context context, Display display) {
        if (display == null) {
            return;
        }
        int displayId = display.getDisplayId();
        VSlog.d(this.TAG, "magicWindowinitForVirtual display:" + display + " name:" + display.getName());
        boolean isSupportDisplayName = VivoMwUtils.isSurpportMultiLandsVirtualDisplay(display.getName());
        if (isSupportDisplayName && VivoCastManager.isVivoDisplay(displayId)) {
            VSlog.d(this.TAG, "magicWindowinitForVirtual, displayId:" + displayId + " displayName:" + display.getName() + ", let us gooo");
            if (VivoMultiLandsWindowService.getInstance(displayId) == null && this.mRoot.mService.mWindowManager.mActivityManager != null) {
                new VivoMultiLandsWindowService(context, this.mRoot.mService.mWindowManager.mActivityManager, displayId, display.getName());
            }
        }
    }

    public void magicWindowDeinitForVirtual(int displayId) {
        VSlog.d(this.TAG, "magicWindowDeinitForVirtual displayId:" + displayId);
        VivoMultiLandsWindowService mlService = VivoMultiLandsWindowService.getInstance(displayId);
        if (mlService != null) {
            VivoMultiLandsWindowService.removeVirtualDisplay(displayId);
            mlService.Deinit();
        }
    }

    public void adjustBoundsForMultiLandsMoveActivityToPinned(Task task) {
        VivoMultiLandsWindowService mlService = VivoMultiLandsWindowService.getInstance(task.getDisplayId());
        if (mlService != null) {
            mlService.adjustBoundsForMultiLandsMoveActivityToPinned(task);
        }
    }

    public void attachApplication(WindowProcessController app, boolean didSomething, boolean exitPreload) {
        if (exitPreload && app != null && app.mInfo != null) {
            RmsInjectorImpl.getInstance().setRmsPreload(app.mInfo.packageName, app.mUid, false, false);
        }
    }

    public void dummy() {
        VSlog.i(this.TAG, "dummy, this=" + this);
    }

    public Task getTopVivoFreeformTask() {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getTopVivoFreeformRootTask();
    }

    public boolean hasVivoFreeformTask() {
        return VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().hasVivoFreeformRootTask();
    }

    public TaskDisplayArea changeTargetDisplayAreaForVivoFreeform(TaskDisplayArea taskDisplayArea, int displayId, ActivityOptions options) {
        if (this.mRoot.mService.isMultiDisplayPhone() && this.mWmService.isVivoFreeformFeatureSupport() && options != null && options.getLaunchWindowingMode() == 106) {
            if (taskDisplayArea != null && taskDisplayArea.getDisplayId() != 0) {
                return this.mRoot.getDefaultTaskDisplayArea();
            }
            if (taskDisplayArea == null && displayId != 0) {
                return this.mRoot.getDefaultTaskDisplayArea();
            }
            return taskDisplayArea;
        }
        return taskDisplayArea;
    }

    public TaskDisplayArea changeDisplayForVivoFreeform(TaskDisplayArea taskDisplayArea, ActivityOptions options) {
        if (this.mRoot.mService.isMultiDisplayPhone() && this.mWmService.isVivoFreeformFeatureSupport() && taskDisplayArea != null && taskDisplayArea.getDisplayId() != 0 && options != null && options.getLaunchWindowingMode() == 106) {
            return null;
        }
        return taskDisplayArea;
    }

    public ActivityRecord getWindowTranslucencyChangedActivity() {
        return this.mWindowTranslucencyChangedActivity;
    }

    public void setWindowTranslucencyChangedActivity(ActivityRecord windowTranslucencyChangedActivity) {
        this.mWindowTranslucencyChangedActivity = windowTranslucencyChangedActivity;
    }

    public boolean needSendProcessChangedForTranslucencyActivity() {
        return this.mSendProcessChangedForTranslucencyActivity;
    }

    public void setSendProcessChangedForTranslucencyActivity(boolean sendProcessChangedForTranslucencyActivity) {
        this.mSendProcessChangedForTranslucencyActivity = sendProcessChangedForTranslucencyActivity;
    }

    public void exitFreeformWhenStartHomeActivity(TaskDisplayArea taskDisplayArea) {
        Task freeformTask;
        if (this.mRoot.mService.isVivoFreeformValid() && this.mRoot.mService.isInVivoFreeform() && taskDisplayArea.hasPipVivoFreeformTask() && (freeformTask = this.mRoot.getTopVivoFreeformTask()) != null && freeformTask.getDisplayArea() == taskDisplayArea) {
            taskDisplayArea.exitAllPipVivoFreeformTasks(false);
        }
    }

    public boolean exitFreeformWhenResumeHome(TaskDisplayArea taskDisplayArea) {
        Task freeformTask = this.mRoot.getTopVivoFreeformTask();
        if (!this.mRoot.mService.isVivoFreeformValid() || !this.mRoot.mService.isInVivoFreeform() || freeformTask == null || freeformTask.getDisplayArea() == null || freeformTask.getDisplayArea() != taskDisplayArea || this.mRoot.getTopDisplayFocusedRootTask() != freeformTask || !taskDisplayArea.hasPipVivoFreeformTask()) {
            return false;
        }
        freeformTask.getDisplayArea().exitAllPipVivoFreeformTasks(false);
        return true;
    }

    public void exitFreeformWhenMoveHomeToTop(TaskDisplayArea taskDisplayArea) {
        Task freeformTask = this.mRoot.getTopVivoFreeformTask();
        if (this.mRoot.mService.isVivoFreeformValid() && this.mRoot.mService.isInVivoFreeform() && freeformTask != null && freeformTask.getDisplayArea() != null && freeformTask.getDisplayArea() == taskDisplayArea && taskDisplayArea.hasPipVivoFreeformTask()) {
            freeformTask.getDisplayArea().exitAllPipVivoFreeformTasks(false);
        }
    }

    public void resumeFreeformTaskAgain(ActivityRecord target, Task targetTask, ActivityOptions targetOptions) {
        if (this.mRoot.mService.isVivoFreeformValid() && this.mRoot.mService.isInVivoFreeform() && target != null) {
            Task rootTask = target.getRootTask();
            ActivityRecord topRunning = rootTask != null ? rootTask.topRunningActivityLocked() : null;
            if (topRunning != null && rootTask != targetTask && rootTask.inVivoFreeformWindowingMode() && !rootTask.isFreeformAndMinimized() && target.getState() == ActivityRecord.State.DESTROYING && topRunning.isVisible() && topRunning.getState() == ActivityRecord.State.STOPPED && rootTask.shouldBeVisible((ActivityRecord) null) && targetTask.getResumedActivity() != null) {
                VSlog.i(this.TAG, "Resume freeform root task again");
                rootTask.resumeTopActivityUncheckedLocked(target, targetOptions);
            }
        }
    }

    public boolean skipAppTransitionIfNeed(Task rootTask, Task targetRootTask) {
        if (this.mRoot.mService.isVivoFreeformValid() && rootTask.inVivoFreeformWindowingMode() && targetRootTask != null && !targetRootTask.inVivoFreeformWindowingMode()) {
            if (targetRootTask.getTopMostActivity() == null || !"com.tencent.mm".equals(targetRootTask.getTopMostActivity().packageName)) {
                return VivoFreeformUtil.IS_FOLD_SCREEN_DEVICE && targetRootTask.rootAffinity != null && targetRootTask.rootAffinity.endsWith("com.android.settings.root");
            }
            return true;
        }
        return false;
    }

    public void setCheckFocusIfNeed(Task currentFocus, TaskDisplayArea display) {
        if (currentFocus != null && display != null && this.mRoot.mService.isVivoFreeformValid() && this.mRoot.mService.isInVivoFreeform() && currentFocus.inVivoFreeformWindowingMode() && currentFocus.isFocusableAndVisible()) {
            VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().setCheckFocus(true);
        }
    }

    public boolean skipReuseTaskInVivoFreeform(ActivityOptions options) {
        if (!this.mRoot.mService.isVivoFreeformValid() || options == null || options.getLaunchWindowingMode() != 106) {
            return false;
        }
        return true;
    }

    public boolean isTopFocusedDisplay(DisplayContent displayContent) {
        DisplayContent focusedDisplayContent;
        return (displayContent == null || (focusedDisplayContent = this.mRoot.getTopFocusedDisplayContent()) == null || displayContent != focusedDisplayContent) ? false : true;
    }

    public DisplayContent getTopFocusedDisplay() {
        DisplayContent focusedDisplayContent = this.mRoot.getTopFocusedDisplayContent();
        return focusedDisplayContent;
    }

    public Task getTopFocusedDisplayTask(int windowingMode, int activityType) {
        DisplayContent displayContent = getTopFocusedDisplay();
        if (displayContent == null) {
            return null;
        }
        Task rootTask = displayContent.getRootTask(windowingMode, activityType);
        return rootTask;
    }

    public void setDisplayOverrideConfigInFreeform(Configuration newConfiguration, DisplayContent displayContent, Configuration currentConfig, boolean configChanged) {
        if (displayContent == null || displayContent.getDisplayRotation() == null) {
            return;
        }
        String configDiff = Configuration.configurationDiffToString(currentConfig.diff(newConfiguration));
        if (displayContent.getDisplayRotation().isRotationChanging() && configChanged && !configDiff.contains("CONFIG_ORIENTATION")) {
            displayContent.getDisplayRotation().setRotationChanging(false);
            if (this.mRoot.mWmService.isVivoFreeformValid() && this.mRoot.mWmService.isInVivoFreeform() && this.mRoot.mWmService.isFreeformResizing()) {
                this.mRoot.mWmService.setFreeformRotateWhenResize();
            }
        }
        if (displayContent.getDisplayRotation().isRotationChanging()) {
            boolean hasSetCheckFocus = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().hasSetCheckFocus();
            Task freeformTask = this.mRoot.getTopVivoFreeformTask();
            if (this.mRoot.mWmService.isVivoFreeformValid() && this.mRoot.mWmService.isInVivoFreeform() && !hasSetCheckFocus && freeformTask != null && freeformTask.getDisplayContent() == displayContent && !freeformTask.mTransitionController.isVivoFreeformOpenTransitionCollecting(freeformTask)) {
                this.mRoot.mWmService.setTaskUnderFreeformFocusedIfNeeded();
            }
            displayContent.getDisplayRotation().setRotationChanging(false);
        }
    }

    public ActivityRecord getTopFocusedApp() {
        DisplayContent focusedDisplayContent = this.mRoot.getTopFocusedDisplayContent();
        if (focusedDisplayContent != null) {
            return focusedDisplayContent.mFocusedApp;
        }
        return null;
    }

    public void checkRecentTaskIfNeedChangeWinModeWhenStart(Task task) {
        if (task != null && task.inVivoFreeformWindowingMode()) {
            if ((this.mWmService.isVivoFreeformValid() && this.mWmService.isInVivoFreeform() && this.mRoot.getTopVivoFreeformTask() != null && task != this.mRoot.getTopVivoFreeformTask()) || task.getTopActivity(true, true) == null) {
                task.setWindowingMode(1);
            }
        }
    }

    public void notifyActivityPipModeChangedFreeform(Task task) {
        List<Bundle> tasksBundle;
        ActivityTaskManager.RootTaskInfo taskInfo;
        ActivityTaskManager.RootTaskInfo freeformTaskInfo = null;
        if (this.mWmService.isVivoFreeformValid() && hasVivoFreeformTask() && task != null && task.getTaskDisplayArea() != null && (tasksBundle = VivoFreeformWindowManager.getInstance().getVivoFreeformTasks()) != null) {
            Iterator<Bundle> it = tasksBundle.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                Bundle taskBundle = it.next();
                if (taskBundle.getParcelable("vivo_freeform_task_info") != null && (taskInfo = (ActivityTaskManager.RootTaskInfo) taskBundle.getParcelable("vivo_freeform_task_info")) != null && taskInfo.realActivity != null && task.topRunningActivity() != null && task.topRunningActivity().packageName.equals(taskInfo.realActivity.getPackageName())) {
                    freeformTaskInfo = taskInfo;
                    break;
                }
            }
        }
        VSlog.d(this.TAG, "[notifyActivityPipModeChangedFreeform] task = " + task + ", freeformTaskInfo = " + freeformTaskInfo);
        if (task != null && task.getWindowingMode() == 2 && task.topRunningActivity() != null && freeformTaskInfo != null && freeformTaskInfo.userId == task.mUserId && SPECIAL_PACKAGE_LIST_FREEFORM.contains(task.topRunningActivity().packageName)) {
            int requestOrientation = task.topRunningActivity().getRequestedOrientation();
            if (task.topRunningActivity().mActivityComponent != null && "com.tencent.qqlive/.universal.wtoe.immersive.page.WTOEImmersivePlayActivity".equals(task.topRunningActivity().mActivityComponent.flattenToShortString())) {
                VSlog.d(this.TAG, "[notifyActivityPipModeChangedFreeform]  topRunningActivity = " + task.topRunningActivity() + " , cancel setOrientation for freeform");
                return;
            }
            VSlog.d(this.TAG, "[notifyActivityPipModeChangedFreeform] requestOrientation = " + requestOrientation + ", topRunningActivity = " + task.topRunningActivity());
            if (requestOrientation == 0 || requestOrientation == 6 || requestOrientation == 8 || requestOrientation == 11) {
                if (VivoFreeformUtils.sIsPadDevice) {
                    task.topRunningActivity().setOrientation(0);
                } else {
                    task.topRunningActivity().setOrientation(1);
                }
            }
        }
    }

    public boolean isSpecialWindowAbove(WindowState win) {
        return win.toString().contains("SideSlideGestureBar-") || win.toString().contains("SideSlideDisplayPanel");
    }

    public void acquireAppLaunchPerfLock(final ActivityRecord r) {
        PerfHintThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoRootWindowContainerImpl$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$acquireAppLaunchPerfLock$0(r);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$acquireAppLaunchPerfLock$0(ActivityRecord r) {
        if (this.mPerfBoost == null) {
            this.mPerfBoost = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        }
        if (this.mPerfBoost != null) {
            boolean isInBenchMarkMode = ActivityRecord.sQosInjector != null && ActivityRecord.sQosInjector.isInBenchMarkMode();
            if (r.isAppInfoGame() == 1 && !isInBenchMarkMode && this.mPerfBoost.perfGetFeedback(5633, r.packageName) == 2) {
                mPerfHandle = this.mPerfBoost.perfHint(4225, r.packageName, -1, 4);
            }
            if (mPerfHandle > 0) {
                mIsPerfBoostAcquired = true;
            }
        }
    }

    public void acquireUxPerfLock(final int opcode, final String packageName) {
        PerfThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoRootWindowContainerImpl$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$acquireUxPerfLock$1(opcode, packageName);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$acquireUxPerfLock$1(int opcode, String packageName) {
        this.mUxPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        if (this.mUxPerf != null) {
            if (VPerfControl.isLessAndoidT()) {
                this.mUxPerf.perfUXEngine_events(opcode, 0, packageName, 0);
            } else {
                this.mUxPerf.perfEvent(4257, packageName, 2, new int[]{0, 0});
            }
        }
    }
}
