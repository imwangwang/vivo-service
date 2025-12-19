package com.android.server.wm;

import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Debug;
import android.util.VivoMwUtils;
import com.android.server.am.ActivityManagerService;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.multilandswin.config.VivoMultiLandsConfigManager;
import com.android.server.wm.ActivityRecord;
import com.vivo.multilands.ui.AppFullscreenFloatingConfig;
import com.vivo.multilands.util.VivoMultiLandsVCodeTracker;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoMultiLandsModeSwitcher {
    private static final String DEF_TAG = "VivoMultiLandsModeSwitcher";
    private ActivityManagerService mAms;
    private ActivityTaskManagerService mAtms;
    boolean mDragFullSideChanging;
    private EnterPolicy mEnterPolicy;
    private VivoMultiLandsWindowService mService;
    private String TAG = DEF_TAG;
    private Set<Integer> mStackIdsLastInMultiLandsWindow = new HashSet();
    public boolean mIsEnableStartMoveAnimWithFullScreen = true;
    public boolean mOtherModeToMultiLands = false;
    private boolean inRotating = false;
    public boolean mIsBackFoldFull = false;
    private Comparator<WindowContainer> mComputor = new Comparator<WindowContainer>() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher.1
        @Override // java.util.Comparator
        public int compare(WindowContainer activity1, WindowContainer activity2) {
            if ((activity1 instanceof ActivityRecord) && (activity2 instanceof ActivityRecord)) {
                ActivityRecord ar1 = (ActivityRecord) activity1;
                return (ar1.createTime <= ((ActivityRecord) activity2).createTime || VivoMultiLandsModeSwitcher.this.mService.isAttachedPage(ar1)) ? -1 : 1;
            }
            return -1;
        }
    };

    public void init(VivoMultiLandsWindowService service, ActivityManagerService ams) {
        this.mService = service;
        this.mEnterPolicy = new EnterPolicy();
        this.mAms = ams;
        this.mAtms = ams.mActivityTaskManager;
        this.TAG = "VivoMultiLandsModeSwitcher:" + service.mDisplayID;
    }

    public void moveAppToMagicWinWhenFinishingFullscreen(ActivityRecord finishActivity) {
        VSlog.i(this.TAG, "moveAppToMagicWinWhenFinishingFullscreen");
        if (finishActivity == null || finishActivity.getTask() == null) {
            VSlog.i(this.TAG, "finish activity or task is null");
            return;
        }
        Task task = finishActivity.getTask();
        String pkgName = this.mService.getRealPkgName(finishActivity);
        task.setDeferEnsuringVisibility(true);
        setTaskWindowingMode(task, 86, false);
        ArrayList<ActivityRecord> tempActivityList = this.mService.getAllActivities(task);
        tempActivityList.remove(finishActivity);
        this.mService.getMLScene().setActivityBoundByMode(tempActivityList, pkgName, this.mService.getAppSupportMode(pkgName));
    }

    private void setMagicActivityBound(Task stack, String pkgName) {
        setMagicActivityBound(stack, pkgName, false);
    }

    private void setMagicActivityBound(Task task, String pkgName, boolean exitFromSplit) {
        ArrayList<ActivityRecord> tempActivityList = this.mService.getAllActivities(task);
        if (tempActivityList.size() < 1) {
            VSlog.d(this.TAG, "there is not any activity in the list, return");
            return;
        }
        ActivityRecord bottomActivity = tempActivityList.get(0);
        if (VivoMultiLandsConstants.PERMISSION_ACTIVITY.equals(this.mService.getClassName(bottomActivity))) {
            VSlog.d(this.TAG, "setMagicActivityBound, bottomActivity:" + bottomActivity + " Bounds: null");
            bottomActivity.setBounds((Rect) null);
            tempActivityList.remove(bottomActivity);
        }
        if (tempActivityList.size() == 2 && VivoMultiLandsConstants.SPECIAL_INDEX_ACTIVITIES.contains(this.mService.getClassName(tempActivityList.get(1)))) {
            tempActivityList.remove(tempActivityList.get(1));
        }
        if (!this.inRotating && (tempActivityList.size() == 1 || task.isMwNewTaskSplitStack)) {
            if (this.mService.isFoldableDevice()) {
                boolean multiwindowChangingToFullscreen = exitFromSplit && task != null && task.getWindowingMode() == 6 && task.isMwNewTaskSplitStack;
                if (this.mService.getConfig().isSupportAppTaskSplitScreen(pkgName) && ((this.mService.isNormalFullscreenMode(task) || multiwindowChangingToFullscreen) && !this.mService.isMainPage(tempActivityList.get(0)))) {
                    if (task.isMwNewTaskSplitStack) {
                        setTaskWindowingMode(task, 86, true);
                        return;
                    }
                    setTaskWindowingMode(task, 86, true);
                    Rect bounds = this.mService.getBounds(task, 5);
                    VSlog.d(this.TAG, "setMagicActivityBound, tempActivityList:" + tempActivityList.get(0) + ", Bounds:" + bounds);
                    tempActivityList.get(0).setBounds(bounds);
                    return;
                }
                setTaskWindowingMode(task, 0, true);
            }
            this.mService.getMLScene().setActivityBoundByMode(tempActivityList, pkgName, 0);
            return;
        }
        this.mService.getMLScene().setActivityBoundByMode(tempActivityList, pkgName, this.mService.getAppSupportMode(pkgName));
    }

    void setTaskWindowingMode(Task task, int newWindowingMode, boolean useSingle) {
        task.mIsSettingWinModeByMultiLands = true;
        if (useSingle) {
            task.setWindowingMode(newWindowingMode);
        } else {
            task.setWindowingMode(newWindowingMode, false);
        }
        task.mIsSettingWinModeByMultiLands = false;
    }

    private boolean taskVisibleOrSoon(Task task) {
        boolean isInCollecting = task.mTransitionController.isCollecting() && task.mTransitionController.getCollectingTransition().mParticipants.contains(task);
        boolean isFreeFormRootInCollecting = getPolicy().isSupportFreeFormContext(task) && task.getRootTask().mTransitionController.isCollecting() && task.getRootTask().mTransitionController.getCollectingTransition().mParticipants.contains(task.getRootTask());
        return task.isVisible() || isInCollecting || isFreeFormRootInCollecting;
    }

    void resizeBoundsForNavPosChange(final Task task, final HashMap<ActivityRecord, Integer> tempPositionMap) {
        task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda13
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$resizeBoundsForNavPosChange$0(tempPositionMap, task, (ActivityRecord) obj);
            }
        });
        if (taskVisibleOrSoon(task)) {
            task.ensureActivitiesVisible((ActivityRecord) null);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resizeBoundsForNavPosChange$0(HashMap tempPositionMap, Task task, ActivityRecord ar) {
        int pos = ((Integer) tempPositionMap.getOrDefault(ar, 0)).intValue();
        if (pos != 0 && ar != null && !ar.isFinishing()) {
            ar.setBounds(this.mService.getBounds(task, pos));
        }
    }

    void resizeActivityOnTaskSizeChanged(final Task task) {
        if (taskVisibleOrSoon(task)) {
            resizeActivityOnTaskSizeChangedInner(task);
        } else {
            task.mAtmService.mH.post(new Runnable() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$resizeActivityOnTaskSizeChanged$1(task);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resizeActivityOnTaskSizeChanged$1(Task task) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                VSlog.d(this.TAG, "resizeActivityOnTaskSizeChanged, async, task=" + task);
                resizeActivityOnTaskSizeChangedInner(task);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private void resizeActivityOnTaskSizeChangedInner(Task task) {
        if (task == null) {
            return;
        }
        this.mIsEnableStartMoveAnimWithFullScreen = false;
        final IVivoMultiLandsBoundsProvider boundsProvider = task.getMultiLandsBoundsProvider();
        task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda8
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$resizeActivityOnTaskSizeChangedInner$2(boundsProvider, (ActivityRecord) obj);
            }
        });
        boundsProvider.resetLastFlags();
        this.mService.sendMessageForSetMultiWinCameraProp(this.mService.isNeedRotateCamera());
        this.mIsEnableStartMoveAnimWithFullScreen = true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resizeActivityOnTaskSizeChangedInner$2(IVivoMultiLandsBoundsProvider boundsProvider, ActivityRecord r) {
        if (r.finishing) {
            return;
        }
        int lastPos = boundsProvider.getPositionLasted(r.getRequestedOverrideBounds());
        Rect newBounds = boundsProvider.getBounds(lastPos);
        VSlog.d(this.TAG, "resizeActivityOnTaskSizeChanged, lastPos = " + lastPos + ",r=" + r + ", newBounds=" + newBounds);
        r.setBounds(newBounds);
        ActivityRecord topMaster = this.mService.getActvityByPosition(r, 1, 0);
        ActivityRecord topSlave = this.mService.getActvityByPosition(r, 2, 0);
        VSlog.d(this.TAG, "resizeActivityOnTaskSizeChanged topMaster:" + topMaster + ", topSlave:" + topSlave);
        if (VivoMultiLandsConstants.FOLD_CHANGE_RELAUNCH_PACKAGE.contains(r.packageName) && r.isVisible()) {
            if (topMaster == r || topSlave == r) {
                VSlog.d(this.TAG, "resizeActivityOnTaskSizeChanged r:" + r + ", force relaunch, = " + isForceNewConfig(r));
                r.mForceNewConfigForMultilands = isForceNewConfig(r);
                r.ensureActivityConfiguration(true);
            }
        }
    }

    void enterMultiLandsModeIfNeeded(final Task task) {
        if (taskVisibleOrSoon(task)) {
            enterMultiLandsModeIfNeededInner(task);
        } else {
            task.mAtmService.mH.post(new Runnable() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda12
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$enterMultiLandsModeIfNeeded$3(task);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$enterMultiLandsModeIfNeeded$3(Task task) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                VSlog.d(this.TAG, "enterMultiLandsModeIfNeededInner, async, task=" + task);
                enterMultiLandsModeIfNeededInner(task);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private void enterMultiLandsModeIfNeededInner(Task task) {
        if (task == null) {
            return;
        }
        this.mIsEnableStartMoveAnimWithFullScreen = false;
        ActivityRecord topAr = task.getTopActivity(false, true);
        String pkgName = this.mService.getRealPkgName(task);
        if (topAr != null) {
            if (!task.mInDragBackToMultiLands && (ActivityInfo.isFixedOrientationLandscape(topAr.getRequestedOrientation()) || topAr.mRestoreFullScreenVideoInLandscape)) {
                topAr.mIsFullScreenVideoInLandscape = true;
                VSlog.d(this.TAG, "enterMultiLandsModeIfNeededInner set mIsFullScreenVideoInLandscape true, topAr:" + topAr);
            }
            topAr.mRestoreFullScreenVideoInLandscape = false;
        }
        if (this.mService.isVirtualDevice()) {
            this.mService.setAnalysisMainIfNeeded(topAr);
        }
        if (this.mService.isInPadMode() || !this.mService.isSupportOpenMode(pkgName)) {
            if (!task.getRequestedOverrideBounds().isEmpty()) {
                task.getRequestedOverrideConfiguration().windowConfiguration.setBounds((Rect) null);
            }
            task.setDeferEnsuringVisibility(true);
            setTaskWindowingMode(task, 86, false);
        }
        setMagicActivityBound(task, pkgName);
        if (topAr != null && topAr.mIsFullScreenVideoInLandscape && task.inVivoMagicWindowingMode()) {
            topAr.setBounds(this.mService.getBounds(topAr, 5));
            topAr.mLastPosInMultiLands = 5;
        }
        task.ensureActivitiesVisible((ActivityRecord) null);
        this.mService.updateMultiLandscapeUI(topAr, false, false);
        startAttachForTopTranslucent(topAr, task, false);
        if (this.mService.isNeedRotateCamera() != this.mService.mLastRotateCamera) {
            this.mService.sendMessageForSetMultiWinCameraProp(this.mService.isNeedRotateCamera());
        }
        this.mIsEnableStartMoveAnimWithFullScreen = true;
    }

    void preExitMultiLandsMode(final Task task) {
        if (task == null || !task.inVivoMagicWindowingMode()) {
            return;
        }
        task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda9
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$preExitMultiLandsMode$4(task, (ActivityRecord) obj);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$preExitMultiLandsMode$4(Task task, ActivityRecord r) {
        if (!r.finishing && !r.getRequestedOverrideBounds().isEmpty()) {
            VSlog.d(this.TAG, "preExitMultiLandsMode, t=" + task + ", r=" + r + ", reqBounds=" + r.getRequestedOverrideBounds());
            r.getRequestedOverrideConfiguration().windowConfiguration.setBounds((Rect) null);
        }
    }

    void exitMultiLandsMode(final Task task) {
        if (taskVisibleOrSoon(task)) {
            exitMultiLandsModeInner(task);
        } else {
            task.mAtmService.mH.post(new Runnable() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda7
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$exitMultiLandsMode$5(task);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$exitMultiLandsMode$5(Task task) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                VSlog.d(this.TAG, "exitMultiLandsMode, async, task=" + task);
                exitMultiLandsModeInner(task);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private void exitMultiLandsModeInner(Task task) {
        if (task == null || !task.inVivoMagicWindowingMode()) {
            return;
        }
        ActivityRecord topAr = task.getTopActivity(false, true);
        if (topAr == null) {
            if (task.inVivoMagicWindowingMode()) {
                setTaskWindowingMode(task, 0, false);
                return;
            }
            return;
        }
        VSlog.d(this.TAG, "exitMultiLandsMode, task=" + task + ", visible=" + task.isVisible());
        this.mIsEnableStartMoveAnimWithFullScreen = false;
        String pkgName = this.mService.getRealPkgName(topAr);
        sortActivities(task);
        ActivityRecord latestActivity = task.getActivity(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda4
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return this.f$0.lambda$exitMultiLandsModeInner$6((ActivityRecord) obj);
            }
        });
        resetTaskMode(task, latestActivity, true);
        if (this.mService.getConfig().isSupportMainAttachedMode(pkgName) && this.mService.hasAttachedPage(task)) {
            if (taskVisibleOrSoon(task) && task.mTransitionController.isCollecting()) {
                VSlog.d(this.TAG, "exitMultiLandsMode, mPendingRemoveAttachedPage task=" + task);
                task.mPendingRemoveAttachedPage = true;
            } else {
                this.mService.removeAttachedActivity(task, true, true);
            }
        }
        this.mService.hideIme(task);
        if (this.mService.isNeedRotateCamera() != this.mService.mLastRotateCamera) {
            this.mService.sendMessageForSetMultiWinCameraProp(false);
        }
        this.mIsEnableStartMoveAnimWithFullScreen = true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$exitMultiLandsModeInner$6(ActivityRecord r) {
        return (r.finishing || this.mService.isAttachedPage(r)) ? false : true;
    }

    private void cleanRelatedActivityIfExist(TaskDisplayArea tda) {
        tda.forAllLeafTasks(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda16
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$cleanRelatedActivityIfExist$7((Task) obj);
            }
        }, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$cleanRelatedActivityIfExist$7(Task task) {
        if (this.mService.getConfig().isSupportMainAttachedMode(this.mService.getPackageName(task.getTopActivity(false, true)))) {
            this.mService.removeAttachedActivity(task);
        }
    }

    private boolean isStayInOtherWinMode(ActivityRecord activityRecord) {
        return isStayInOtherWinMode(activityRecord, false);
    }

    private boolean isStayInOtherWinMode(ActivityRecord activityRecord, boolean exitFromSplit) {
        if (activityRecord == null) {
            return false;
        }
        if (this.mService.inDragFullscreenMode(activityRecord.getTask(), false, exitFromSplit)) {
            return true;
        }
        return this.mService.isPkgInLogoffStatus(this.mService.getPackageName(activityRecord), activityRecord.mUserId);
    }

    private boolean isForceNewConfig(ActivityRecord ar) {
        return (ar.info.configChanges & 3328) != 3328;
    }

    public void resetTaskToFullscreenByDrag(Task task, boolean isPrimaryMax) {
        WindowManagerGlobalLock windowManagerGlobalLock = VivoMultiLandsWindowService.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                VSlog.i(this.TAG, "resetTaskToFullscreenByDrag, task " + task + " isPrimaryMax: " + isPrimaryMax);
                if (!task.inVivoMagicWindowingMode()) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return;
                }
                int frontPos = isPrimaryMax ? 1 : 2;
                int bottomPos = isPrimaryMax ? 2 : 1;
                ActivityRecord top = this.mService.getActvityByPosition(task.getTopActivity(false, true), frontPos, 0);
                if (top == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return;
                }
                VSlog.i(this.TAG, "resetTaskToFullscreenByDrag, task " + task + " top: " + top);
                List<ActivityRecord> frontFullActivities = this.mService.getActivitiesByPosition(task, frontPos);
                List<ActivityRecord> bottomActivities = this.mService.getActivitiesByPosition(task, bottomPos);
                if (frontFullActivities != null && frontFullActivities.size() >= 1 && bottomActivities != null && bottomActivities.size() >= 1) {
                    int bottomIndex = task.mChildren.indexOf(frontFullActivities.get(0));
                    VSlog.i(this.TAG, "resetTaskToFullscreenByDrag, bottomIndex " + bottomIndex + ", boundary ar=" + frontFullActivities.get(0));
                    for (int i = 0; i < bottomActivities.size() - 1; i++) {
                        task.positionChildAt(0, bottomActivities.get(i), false);
                    }
                    task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda10
                        @Override // java.util.function.Consumer
                        public final void accept(Object obj) {
                            this.f$0.lambda$resetTaskToFullscreenByDrag$8((ActivityRecord) obj);
                        }
                    });
                    task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda11
                        @Override // java.util.function.Consumer
                        public final void accept(Object obj) {
                            ((ActivityRecord) obj).mIsFullScreenVideoInLandscape = false;
                        }
                    });
                    try {
                        task.mInDragToFullForMultiLands = true;
                        this.mService.recordPositionForMlands(task);
                        resetTaskMode(task, top, true);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    } finally {
                        task.mInDragToFullForMultiLands = false;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resetTaskToFullscreenByDrag$8(ActivityRecord r) {
        VSlog.d(this.TAG, "resetTaskToFullscreenByDrag, sorted activity=" + r);
    }

    public void changeTaskDragFullSide(Task task, boolean isPrimaryMax) {
        WindowManagerGlobalLock windowManagerGlobalLock = VivoMultiLandsWindowService.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (!this.mService.inDragFullscreenMode(task)) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return;
                }
                VSlog.i(this.TAG, "resetTaskDragFullSide, task " + task + " isPrimaryMax: " + isPrimaryMax);
                int frontPos = isPrimaryMax ? 1 : 2;
                final List<ActivityRecord> lastPrimaryActivities = new ArrayList<>();
                final List<ActivityRecord> lastSecondaryActivities = new ArrayList<>();
                task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda17
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        VivoMultiLandsModeSwitcher.lambda$changeTaskDragFullSide$10(lastPrimaryActivities, lastSecondaryActivities, (ActivityRecord) obj);
                    }
                }, true);
                if (lastPrimaryActivities.size() >= 1 && lastSecondaryActivities.size() >= 1) {
                    this.mDragFullSideChanging = true;
                    List<ActivityRecord> frontFullActivities = frontPos == 1 ? lastPrimaryActivities : lastSecondaryActivities;
                    List<ActivityRecord> bottomActivities = frontPos == 1 ? lastSecondaryActivities : lastPrimaryActivities;
                    int bottomIndex = task.mChildren.indexOf(frontFullActivities.get(0));
                    VSlog.i(this.TAG, "resetTaskDragFullSide, bottomIndex " + bottomIndex + ", boundary ar=" + frontFullActivities.get(0));
                    for (int i = 0; i < bottomActivities.size(); i++) {
                        task.positionChildAt(0, (WindowContainer) bottomActivities.get(i), false);
                    }
                    task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda18
                        @Override // java.util.function.Consumer
                        public final void accept(Object obj) {
                            this.f$0.lambda$changeTaskDragFullSide$11((ActivityRecord) obj);
                        }
                    });
                    ActivityRecord top = task.getTopNonFinishingActivity();
                    task.moveActivityToFront(top);
                    if (task.getTopResumedActivity() != top) {
                        task.setResumedActivity(top, " resetTask dragFullSide");
                    }
                    this.mAtms.mRootWindowContainer.resumeFocusedTasksTopActivities();
                    this.mDragFullSideChanging = false;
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

    static /* synthetic */ void lambda$changeTaskDragFullSide$10(List lastPrimaryActivities, List lastSecondaryActivities, ActivityRecord r) {
        if (r.finishing) {
            return;
        }
        if (r.mLPosition == 1) {
            lastPrimaryActivities.add(r);
        } else {
            lastSecondaryActivities.add(r);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$changeTaskDragFullSide$11(ActivityRecord r) {
        VSlog.d(this.TAG, "resetTaskDragFullSide, sorted activity=" + r + ", r.mLPosition=" + r.mLPosition);
    }

    public void resetTaskMode(Task task, ActivityRecord latestActivity, boolean isNeedClearBounds) {
        task.mIsSettingWinModeByMultiLands = true;
        resetTaskMode(task, latestActivity, isNeedClearBounds, true);
        task.mIsSettingWinModeByMultiLands = false;
    }

    public void resetTaskMode(Task task, ActivityRecord latestActivity, boolean isNeedClearBounds, boolean resumeTasksTopActs) {
        if (latestActivity == null || !task.inVivoMagicWindowingMode()) {
            return;
        }
        task.moveActivityToFront(latestActivity);
        boolean taskIsRealVisible = task.isVisible() && task.getTopResumedActivity() != null;
        VSlog.d(this.TAG, "resetTaskMode, task=" + task + ", latestActivity=" + latestActivity + ", state=" + latestActivity.getState() + ", task Visible=" + taskIsRealVisible);
        if (taskIsRealVisible) {
            if (!latestActivity.isState(ActivityRecord.State.INITIALIZING) && task.getTopResumedActivity() != latestActivity) {
                task.setResumedActivity(latestActivity, " resetTaskMode multiLands");
            }
            ActivityRecord belowLatestActivity = task.getActivityBelow(latestActivity);
            if (belowLatestActivity != null && belowLatestActivity.isVisible() && !belowLatestActivity.finishing && belowLatestActivity.isState(ActivityRecord.State.RESUMED)) {
                this.mService.setMultiLandsWindowToPauseInner(belowLatestActivity);
            }
        }
        if (taskIsRealVisible) {
            try {
                this.mAtms.deferWindowLayout();
            } finally {
                if (taskIsRealVisible) {
                    this.mAtms.continueWindowLayout();
                }
            }
        }
        task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda1
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                VivoMultiLandsModeSwitcher.lambda$resetTaskMode$12((ActivityRecord) obj);
            }
        });
        task.setDeferEnsuringVisibility(true);
        setTaskWindowingMode(task, 0, true);
        task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda2
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                VivoMultiLandsModeSwitcher.lambda$resetTaskMode$13((ActivityRecord) obj);
            }
        });
        if (latestActivity.mIsFullScreenVideoInLandscape) {
            latestActivity.mIsFullScreenVideoInLandscape = false;
            latestActivity.mRestoreFullScreenVideoInLandscape = true;
            VSlog.d(this.TAG, "resetTaskMode, set mIsFullScreenVideoInLandscape false, latestActivity:" + latestActivity);
        }
        resetActivityBoundForTask(task, null);
        if (resumeTasksTopActs && taskIsRealVisible) {
            this.mAtms.mRootWindowContainer.resumeFocusedTasksTopActivities();
        }
    }

    static /* synthetic */ void lambda$resetTaskMode$12(ActivityRecord r) {
        if (r.app != null) {
            r.app.pauseConfigurationDispatch();
        }
    }

    static /* synthetic */ void lambda$resetTaskMode$13(ActivityRecord r) {
        if (r.app != null) {
            r.app.resumeConfigurationDispatch();
        }
    }

    private void resetActivityBoundForTask(Task task, Rect bounds) {
        List<ActivityRecord> list;
        boolean split = false;
        String pkgName = this.mService.getPackageName(task.getTopNonFinishingActivity());
        if ((this.mService.isInPadMode() || pkgName == null) && !task.mInDragToFullForMultiLands) {
            list = getActivitiesFocusToRight(task);
        } else {
            list = this.mService.getAllActivities(task);
        }
        VSlog.d(this.TAG, "setActivityBoundForTask size:" + list.size() + " Bounds:" + bounds);
        for (int i = list.size() - 1; i >= 0; i--) {
            ActivityRecord ar = list.get(i);
            if ((this.mService.isFoldableDevice() && pkgName != null) || !this.mService.getConfig().isSupportAppTaskSplitScreen(this.mService.getPackageName(ar))) {
                split = true;
            }
            if (bounds == null && split) {
                ar.mLastBound = new Rect(ar.getRequestedOverrideBounds());
            }
            VSlog.d(this.TAG, "resetActivityBoundForTask a:" + ar + ", Bounds:" + bounds + ", requestbounds is " + ar.getRequestedOverrideBounds() + ", callers:" + Debug.getCallers(5));
            Configuration initialConfig = new Configuration();
            if (this.mService.isVirtualDevice()) {
                ar.ensureActivityConfiguration(true);
            }
            initialConfig.windowConfiguration.setActivityType(ar.getActivityType());
            ar.onRequestedOverrideConfigurationChanged(initialConfig);
        }
    }

    private ArrayList<ActivityRecord> getActivitiesFocusToRight(Task task) {
        VSlog.d(this.TAG, "getActivitiesFocusToRight, task: " + task);
        ArrayList<ActivityRecord> tempActivityList = this.mService.getAllActivities(task);
        boolean isSlaveTopAttached = false;
        ActivityRecord topActivity = task.getTopActivity(false, true);
        if (topActivity != null) {
            ActivityRecord masterTop = this.mService.getActvityByPosition(topActivity, 1, 0);
            ActivityRecord slaveTop = this.mService.getActvityByPosition(topActivity, 2, 0);
            if (slaveTop != null && this.mService.getConfig().isSupportMainAttachedMode(this.mService.getPackageName(slaveTop)) && this.mService.isAttachedPage(slaveTop)) {
                isSlaveTopAttached = true;
            }
            if (masterTop != null && !this.mService.getConfig().isSupportAppTaskSplitScreen(this.mService.getPackageName(masterTop)) && !isSlaveTopAttached) {
                this.mService.setMultiLandsWindowToPause(masterTop);
            }
            int topActivityPosition = this.mService.getBoundsPosition(topActivity, topActivity.getRequestedOverrideBounds());
            ActivityRecord bottomActivity = null;
            if (!tempActivityList.isEmpty()) {
                ActivityRecord bottomActivity2 = tempActivityList.get(tempActivityList.size() - 1);
                bottomActivity = bottomActivity2;
            }
            if (masterTop != null && slaveTop != null && (tempActivityList.indexOf(masterTop) < tempActivityList.indexOf(slaveTop) || this.mService.isSlave(bottomActivity))) {
                adjustActivitiesOrder(masterTop, tempActivityList);
                if (topActivityPosition == 5) {
                    return tempActivityList;
                }
                this.mAtms.mRootWindowContainer.resumeFocusedTasksTopActivities();
                if (slaveTop.getTask().getResumedActivity() != slaveTop && slaveTop.isState(ActivityRecord.State.RESUMED)) {
                    slaveTop.getTask().onActivityStateChanged(slaveTop, ActivityRecord.State.RESUMED, "moveActivityToFullScreen");
                }
            }
            return tempActivityList;
        }
        return tempActivityList;
    }

    public void adjustActivitiesOrder(ActivityRecord left, ArrayList<ActivityRecord> activities) {
        if (left == null || left.getTask() == null || activities == null) {
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            int rightIndex = -1;
            ActivityRecord right = null;
            try {
                Iterator<ActivityRecord> it = activities.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        break;
                    }
                    ActivityRecord next = it.next();
                    if (this.mService.isSlave(next) && next.createTime > left.createTime) {
                        rightIndex = left.getTask().mChildren.indexOf(next);
                        right = next;
                        break;
                    }
                }
                if (rightIndex >= 0) {
                    moveActivityToIndex(left, right, rightIndex);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private void moveActivityToIndex(ActivityRecord activity, ActivityRecord right, int index) {
        if (activity != null && activity.getTask() != null && index < activity.getTask().getChildCount()) {
            Task task = activity.getTask();
            task.positionChildAt(index, activity, false);
            task.updateEffectiveIntent();
        }
    }

    private void updateActivityMode(ActivityRecord activityRecord, int windowMode) {
        VSlog.i(this.TAG, "updateActivityMode, activityRecord: " + activityRecord + " windowMode: " + windowMode);
        Task task = activityRecord.getTask();
        if (task == null || task.getWindowingMode() == windowMode) {
            return;
        }
        if (isUpdatePackageName(activityRecord)) {
            task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda5
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    VivoMultiLandsModeSwitcher.lambda$updateActivityMode$14((ActivityRecord) obj);
                }
            });
        }
        task.setDeferEnsuringVisibility(true);
        setTaskWindowingMode(task, windowMode, false);
        if (isUpdatePackageName(activityRecord)) {
            task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda6
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    VivoMultiLandsModeSwitcher.lambda$updateActivityMode$15((ActivityRecord) obj);
                }
            });
        }
    }

    static /* synthetic */ void lambda$updateActivityMode$14(ActivityRecord r) {
        if (r.app != null) {
            r.app.pauseConfigurationDispatch();
        }
    }

    static /* synthetic */ void lambda$updateActivityMode$15(ActivityRecord r) {
        if (r.app != null) {
            r.app.resumeConfigurationDispatch();
        }
    }

    private boolean isUpdatePackageName(ActivityRecord activityRecord) {
        return "com.taobao.idlefish".equals(activityRecord.packageName) || "com.taobao.litetao".equals(activityRecord.packageName) || "com.alibaba.wireless".equals(activityRecord.packageName) || "com.jingdong.app.mall".equals(activityRecord.packageName) || "com.jd.jdhealth".equals(activityRecord.packageName);
    }

    private void updateActivityBounds(ActivityRecord activityRecord, Rect bounds) {
        if (!activityRecord.finishing) {
            if (VivoMwUtils.LOG_SWITCH) {
                VSlog.d(this.TAG, "updateActivityModeAndBounds activityRecord:" + activityRecord + " Bounds:" + bounds + " callers:" + Debug.getCallers(5));
            }
            activityRecord.setBounds(bounds);
        }
    }

    private void updateActivityModeAndBounds(ActivityRecord activityRecord, Rect bounds, int windowMode) {
        if (windowMode == 86) {
            updateActivityMode(activityRecord, windowMode);
            updateActivityBounds(activityRecord, bounds);
        } else {
            updateActivityBounds(activityRecord, bounds);
            updateActivityMode(activityRecord, windowMode);
            adjustFocusWindow(activityRecord, bounds, windowMode);
        }
    }

    private void adjustFocusWindow(ActivityRecord currentAr, Rect bounds, int windowMode) {
        Task task;
        ActivityRecord focusAr;
        if (this.mService.isFoldableDevice() && bounds == null && windowMode == 0 && (task = currentAr.getRootTask()) != null && task.getDisplayArea() != null && (focusAr = task.getDisplayArea().getFocusedActivity()) != null && task.mDisplayContent != null && currentAr.isVisible() && currentAr.mIsFromMagicToFull && focusAr != currentAr && currentAr.isState(ActivityRecord.State.RESUMED)) {
            task.mDisplayContent.setFocusedApp(currentAr);
        }
    }

    public void updateActivityToFullScreenConfiguration(ActivityRecord activityRecord) {
        VSlog.i(this.TAG, "updateActivityToFullScreenConfiguration, r: " + activityRecord);
        if (activityRecord == null || this.mService.isMainPage(activityRecord)) {
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                activityRecord.mIsFromMagicToFull = true;
                Rect bounds = this.mService.isFoldableDevice() ? null : this.mService.getBounds(activityRecord, 5);
                updateActivityModeAndBounds(activityRecord, bounds, 0);
                activityRecord.mForceNewConfigForMultilands = this.mService.getConfig().isRelaunchWhenResizing(this.mService.getPackageName(activityRecord));
                activityRecord.ensureActivityConfiguration(true);
                activityRecord.mIsFromMagicToFull = false;
                if (this.mService.isSupportMultiResume(this.mService.getPackageName(activityRecord)) && activityRecord.getTask() != null) {
                    activityRecord.getTask().moveActivityToFront(activityRecord);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void moveToMagicWinFromFullscreenForTah(ActivityRecord focus, ActivityRecord next) {
        if (focus == null || next == null || focus.getTask() == null) {
            return;
        }
        VSlog.i(this.TAG, "moveToMagicWinFromFullscreenForTah, focus: " + focus + " next: " + next);
        String nextPkg = this.mService.getPackageName(next);
        if (!this.mService.isPkgInLogoffStatus(nextPkg, next.mUserId) && this.mService.getMLScene().shouldEnterMagicWinForTah(focus, next, this.mService.getAppSupportMode(this.mService.getPackageName(focus)))) {
            ActivityRecord origin = ActivityRecord.forTokenLocked(this.mService.getMLScene().mOrigActivityToken);
            if (origin != null && this.mService.getAppSupportMode(this.mService.getPackageName(focus)) == 3 && this.mService.isSpecTransActivityPreDefined(focus)) {
                focus = origin;
            }
            focus.mLastIsReadyToMagicPrimary = true;
            if (this.mService.isSupportRemoveMlandsAsso(this.mService.getPackageName(focus))) {
                focus.getTask().setDeferTaskAppear(false);
            }
            final ActivityRecord finalFocus = focus;
            focus.getTask().forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda3
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$moveToMagicWinFromFullscreenForTah$16(finalFocus, (ActivityRecord) obj);
                }
            });
            next.setLastActivityHash(System.identityHashCode(focus));
            focus.mLastIsReadyToMagicPrimary = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$moveToMagicWinFromFullscreenForTah$16(ActivityRecord finalFocus, ActivityRecord r) {
        if (finalFocus == r) {
            updateActivityModeAndBounds(finalFocus, this.mService.getBounds(finalFocus, 1), 86);
            finalFocus.mForceNewConfigForMultilands = this.mService.getConfig().isRelaunchWhenResizing(this.mService.getPackageName(finalFocus));
            finalFocus.ensureActivityConfiguration(true);
            return;
        }
        updateActivityModeAndBounds(r, this.mService.getBounds(r, 2), 86);
    }

    public void moveToMagicWinFromFullscreenForMain(ActivityRecord focus, ActivityRecord next) {
        if (focus == null || next == null) {
            return;
        }
        VSlog.i(this.TAG, "moveToMagicWinFromFullscreenForMain, focus: " + focus + " next: " + next);
        String nextPkg = this.mService.getPackageName(next);
        if (this.mService.isPkgInLogoffStatus(nextPkg, next.mUserId)) {
            return;
        }
        next.mLastIsReadyToMagicPrimary = true;
        updateActivityModeAndBounds(next, this.mService.getBounds(next, 1), 86);
        next.setLastActivityHash(System.identityHashCode(focus));
        next.mForceNewConfigForMultilands = this.mService.getConfig().isRelaunchWhenResizing(this.mService.getPackageName(next));
        next.ensureActivityConfiguration(true);
        next.mLastIsReadyToMagicPrimary = false;
    }

    private void startAttachForTopTranslucent(ActivityRecord topActivity, Task task, boolean exitFromSplit) {
        if (topActivity == null || this.mService.isFullScreenActivity(topActivity)) {
            return;
        }
        if (exitFromSplit && task != this.mService.getFocusedTopTask()) {
            return;
        }
        ActivityRecord slaveTop = this.mService.getActvityByPosition(topActivity, 2, 0);
        ActivityRecord mainPage = this.mService.getMainPage(task);
        String packageName = this.mService.getRealPkgName(topActivity);
        if (mainPage != null && !this.mService.hasAttachedPage(task) && slaveTop == null && mainPage.isVisibleRequested() && this.mService.getConfig().isSupportMainAttachedMode(this.mService.getRealPkgName(topActivity))) {
            VSlog.i(this.TAG, "startAttachForTopTranslucent " + this.mService.getConfig().getAttachedPage(packageName));
            String reason = (task.getRootTask() == null || !task.getRootTask().inVivoFreeformWindowingMode()) ? VivoMultiLandsConstants.A0_REASON_ABORT_TO_FRONT : null;
            this.mService.scheduleStartMainsAttachedPage(packageName, this.mService.getConfig().getAttachedPage(packageName), topActivity, reason, false, false);
        }
    }

    void sortActivities(Task rootTask) {
        if (!rootTask.isLeafTask()) {
            for (int taskNdx = rootTask.getChildCount() - 1; taskNdx >= 0; taskNdx--) {
                Task mTask = rootTask.getChildAt(taskNdx).asTask();
                if (mTask != null) {
                    mTask.mChildren.sort(this.mComputor);
                }
            }
            return;
        }
        rootTask.mChildren.sort(this.mComputor);
    }

    public void changeLayoutDirection(boolean isRtl) {
        TaskDisplayArea tda = this.mService.getDisplayContent().getDefaultTaskDisplayArea();
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                tda.forAllLeafTasks(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda14
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        this.f$0.lambda$changeLayoutDirection$17((Task) obj);
                    }
                }, true);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$changeLayoutDirection$17(Task task) {
        String packageName;
        if (!task.inVivoMagicWindowingMode() || (packageName = this.mService.getRealPkgName(task.getTopActivity(false, true))) == null) {
            return;
        }
        if (this.mService.getConfig().isSupportAppTaskSplitScreen(packageName)) {
            this.mService.scheduleForceStopPackage(packageName);
        } else if (this.mService.isVirtualDevice()) {
            this.mService.scheduleForceStopPackage(packageName);
        }
    }

    public void resetTaskToFullScreenByDrag(Task task, boolean isPrimaryMax) {
        ActivityRecord top;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            if (task != null) {
                try {
                    top = task.getTopActivity(false, true);
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            } else {
                top = null;
            }
            if (top != null) {
                AppFullscreenFloatingConfig config = VivoMultiLandsConfigManager.FullScreenFloatingConfigManager.createNewConfig(task.mTaskId, this.mService.getRealPkgName(top), top.mUserId, task.getDisplayId());
                config.updateConfig(isPrimaryMax);
                this.mService.getConfig().getFloatingManager().addNewConfig(config);
            }
            if (task != null) {
                resetTaskToFullscreenByDrag(task, isPrimaryMax);
                if (task.getMlDivider() != null) {
                    task.getMlDivider().updateDividerDragFullKey(this.mService.genDragFullscreenKeyByTask(task));
                }
                task.mDragFullStartTime = System.currentTimeMillis();
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void changeTaskDragFullSide(Task task, boolean isPrimaryMax, AppFullscreenFloatingConfig config) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            if (task != null) {
                try {
                    config.isPrimaryMax = isPrimaryMax;
                    changeTaskDragFullSide(task, isPrimaryMax);
                    if (task.getMlDivider() != null) {
                        task.getMlDivider().updateDividerDragFullKey(this.mService.genDragFullscreenKeyByTask(task));
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void resizeToMultiLandsByClick(final Task task, final int mapPos) {
        this.mAtms.mWindowManager.mH.post(new Runnable() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda19
            @Override // java.lang.Runnable
            public final void run() throws Throwable {
                this.f$0.lambda$resizeToMultiLandsByClick$18(task, mapPos);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resizeToMultiLandsByClick$18(Task task, int mapPos) throws Throwable {
        resizeToMultiLandsByDrag(task, mapPos, true);
    }

    public void resizeToMultiLandsByDrag(Task task, int dividerMiddleX, boolean fromClickFloatBtn) throws Throwable {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (task != null) {
                    try {
                        if (this.mService.inDragFullscreenMode(task)) {
                            ActivityRecord topNonF = task.getTopNonFinishingActivity();
                            if (topNonF == null) {
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return;
                            }
                            this.mService.getConfig().getFloatingManager().onBackToMultiLands(this.mService.genDragFullscreenKeyByTask(task));
                            if (task.getMlDivider() != null) {
                                task.getMlDivider().updateDividerDragFullKey((String) null);
                            }
                            task.getMultiLandsBoundsProvider().updateRatioByPos(dividerMiddleX);
                            sortActivities(task);
                            task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsModeSwitcher$$ExternalSyntheticLambda15
                                @Override // java.util.function.Consumer
                                public final void accept(Object obj) {
                                    this.f$0.lambda$resizeToMultiLandsByDrag$19((ActivityRecord) obj);
                                }
                            });
                            if (task.getMlTaskBgController() != null) {
                                task.getMlTaskBgController().setWallpaperBackgroundVisibility(true);
                            }
                            ActivityRecord sortedAr = task.getTopMostActivity();
                            VSlog.d(this.TAG, "resizeToMultiLandsByDrag, sortedAr=" + sortedAr);
                            if (sortedAr != null) {
                                task.moveActivityToFront(sortedAr);
                                if (task.getTopResumedActivity() != sortedAr) {
                                    task.setResumedActivity(sortedAr, " resizeToMultiLandsByDrag");
                                }
                            }
                            task.mExitDragFullTime = System.currentTimeMillis();
                            task.mInDragBackToMultiLands = true;
                            enterMultiLandsModeIfNeeded(task);
                            task.mInDragBackToMultiLands = false;
                            task.dispatchTaskInfoChangedIfNeeded(true);
                            if (task.mDragFullStartTime != 0) {
                                task.mTotalDragFullModeDuration += System.currentTimeMillis() - task.mDragFullStartTime;
                            }
                            VivoMultiLandsVCodeTracker.getInstance().trackExitDragFull(this.mService.getRealPkgName(topNonF), this.mService.isVirtualDevice(), fromClickFloatBtn ? VivoMultiLandsVCodeTracker.ExitDragFullWay.CLICK_DRAGFULL_FLOAT_BUTTON : VivoMultiLandsVCodeTracker.ExitDragFullWay.DRAG_DIVIDER, task.mTotalDragFullModeDuration, this.mService.getMultiLandsTaskScene(task));
                            task.mTotalDragFullModeDuration = 0L;
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return;
                        }
                    } catch (Throwable th) {
                        th = th;
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            } catch (Throwable th2) {
                th = th2;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resizeToMultiLandsByDrag$19(ActivityRecord r) {
        VSlog.d(this.TAG, "resizeToMultiLandsByDrag, activity=" + r);
    }

    EnterPolicy getPolicy() {
        return this.mEnterPolicy;
    }

    public class EnterPolicy {
        private static final String TAG = "EnterPolicy";
        public int ACTION_NONE = 0;
        public int ACTION_ENTER = 1;
        public int ACTION_EXIT = 2;
        public int ACTION_UPDATE_SIZE = 4;

        public EnterPolicy() {
        }

        public int getPolicyWhenConfigChanged(Task task, Configuration newConfig, Rect prevBounds, int prevWinMode, int prevOrientation, int prevLayoutDirection) {
            if (!task.isLeafTask()) {
                return this.ACTION_NONE;
            }
            VSlog.d(TAG, "getPolicyWhenConfigChanged, task=" + task + ", haschild=" + task.hasChild());
            if (!task.hasChild()) {
                return this.ACTION_NONE;
            }
            boolean isPackageEnableMultiLands = VivoMultiLandsModeSwitcher.this.mService.isPackageEnableMultiLands(task);
            if (!isPackageEnableMultiLands && !task.inVivoMagicWindowingMode()) {
                VSlog.d(TAG, "getPolicyWhenConfigChanged, isPackageEnableMultiLands false");
                return this.ACTION_NONE;
            }
            if (VivoMultiLandsModeSwitcher.this.mService.isPkgInLogoffStatus(VivoMultiLandsModeSwitcher.this.mService.getRealPkgName(task), task.mUserId)) {
                return this.ACTION_NONE;
            }
            int nowOrientation = newConfig.orientation;
            int nowWindowingMode = newConfig.windowConfiguration.getWindowingMode();
            int nowLayoutDirection = newConfig.getLayoutDirection();
            Rect nowBounds = newConfig.windowConfiguration.getBounds();
            if (prevBounds.equals(nowBounds) && prevWinMode == nowWindowingMode && prevOrientation == nowOrientation && prevLayoutDirection == nowLayoutDirection) {
                VSlog.d(TAG, "getPolicyWhenConfigChanged, ignore for no diff config");
                return this.ACTION_NONE;
            }
            if (task.inVivoMagicWindowingMode() && !isPackageEnableMultiLands) {
                return this.ACTION_EXIT;
            }
            if (task.inVivoMagicWindowingMode() && prevWinMode != 86) {
                return this.ACTION_NONE;
            }
            if (VivoMultiLandsModeSwitcher.this.mService.isPadDevice() || VivoMultiLandsModeSwitcher.this.mService.isFoldableDevice() || VivoMultiLandsModeSwitcher.this.mService.isVirtualDevice()) {
                if (!task.inVivoMagicWindowingMode() && checkWindowingModeContext(task)) {
                    return this.ACTION_ENTER;
                }
                if (task.inVivoMagicWindowingMode() && !checkWindowingModeContext(task)) {
                    return this.ACTION_EXIT;
                }
                if (task.inVivoMagicWindowingMode() && checkWindowingModeContext(task) && (!nowBounds.equals(prevBounds) || nowLayoutDirection != prevLayoutDirection)) {
                    return this.ACTION_UPDATE_SIZE;
                }
            }
            return this.ACTION_NONE;
        }

        public boolean checkWindowingModeContext(Task task) {
            if (task.getRootTask() == null || task.getDisplayContent() == null) {
                return false;
            }
            Task taskRoot = task.getRootTask();
            if (VivoMultiLandsModeSwitcher.this.mService.isInFloatingManagerConfig(task)) {
                VSlog.d(TAG, "checkWindowingModeContext, task in dragFull, " + task);
                return false;
            }
            if (task.getActivityType() == 2) {
                VSlog.d(TAG, "checkWindowingModeContext, task is home, " + task);
                return false;
            }
            if (VivoMultiLandsModeSwitcher.this.mService.isFoldableDevice() && VivoMultiLandsModeSwitcher.this.mService.isFoldedState()) {
                VSlog.d(TAG, "checkWindowingModeContext, device folded, " + task);
                return false;
            }
            if (task.isRootTask()) {
                if (VivoMultiLandsModeSwitcher.this.mService.isVirtualDevice()) {
                    boolean isSizeReady = VivoMultiLandsModeSwitcher.this.mService.isVirtualDisplaySizeReady();
                    return isSizeReady && isSupportFullTaskContext(task);
                }
                return isSupportFullTaskContext(task);
            }
            if (inSupportMultiWindowContext(task)) {
                return true;
            }
            if (taskRoot.inVivoMultiTaskWindowingMode()) {
                VSlog.d(TAG, "inVivoMultiTaskWindowingMode, task=" + task);
                return task.inVivoMultiTaskWindowingMode();
            }
            if (isSupportFreeFormContext(task)) {
                return true;
            }
            if (!taskRoot.mTransitionController.inFreeformExitingTransition(taskRoot) || !isSupportFullTaskContext(taskRoot)) {
                return false;
            }
            VSlog.d(TAG, "checkWindowingModeContext, inFreeformExitingTransition, task=" + task + ", taskRoot=" + taskRoot);
            return true;
        }

        private boolean isSupportFullTaskContext(Task task) {
            boolean z = false;
            if ((task.getWindowingMode() == 1 || task.getWindowingMode() == 0 || task.getWindowingMode() == 86) && (VivoMultiLandsModeSwitcher.this.mService.isFoldableDevice() || VivoMultiLandsModeSwitcher.this.mService.isLandScapeOrientation(task))) {
                z = true;
            }
            boolean taskInDefaultFull = z;
            VSlog.d(TAG, "isDefaultFullTask=" + taskInDefaultFull + ", task=" + task + ", mService.isLandScapeOrientation()=" + VivoMultiLandsModeSwitcher.this.mService.isLandScapeOrientation(task));
            return taskInDefaultFull;
        }

        boolean inSupportMultiWindowContext(Task task) {
            return false;
        }

        boolean isSupportFreeFormContext(Task task) {
            return false;
        }
    }
}
