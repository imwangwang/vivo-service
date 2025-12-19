package com.android.server.wm;

import android.app.ActivityTaskManager;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.IBinder;
import android.util.Slog;
import android.window.RemoteTransition;
import android.window.TransitionRequestInfo;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.TransitionController;
import com.android.server.wm.VivoFreeformTask;
import com.vivo.gamewatch.common.GameWatchManager;
import com.vivo.services.game.GameInjectorImpl;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.rms.display.SceneManager;
import com.vivo.smartmultiwindow.IVivoSmartMultiWindowHelper;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vivofreeform.VivoFreeformDebugConfig;
import vivo.app.vivofreeform.VivoFreeformTaskInfo;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeformTaskController {
    private static final String TAG = "VivoFreeformTaskController";
    public static final int VIVO_FREEFORM_EVENT_STATE_ADD = 0;
    public static final int VIVO_FREEFORM_EVENT_STATE_EXIT = 6;
    public static final int VIVO_FREEFORM_EVENT_STATE_FOCUS = 4;
    public static final int VIVO_FREEFORM_EVENT_STATE_LOST_FOCUS = 5;
    public static final int VIVO_FREEFORM_EVENT_STATE_MINIMIZED = 2;
    public static final int VIVO_FREEFORM_EVENT_STATE_REMOVE = 1;
    public static final int VIVO_FREEFORM_EVENT_STATE_UNMINIMIZED = 3;
    private VivoFreeformTask mTopVivoFreeformTask;
    private VivoFreeformWindowManager mVivoFreeformWindowManager;
    private WindowManagerService mWmService;
    private WindowList<VivoFreeformTask> mVivoFreeformTasks = new WindowList<>();
    private List<Task> mVisibleGameFreeformTasks = null;
    private List<Task> mVisibleFreeformTasks = null;
    private boolean mSetCheckFocus = false;
    private boolean isNeedUpdateVivoFreeformTasksOrder = true;
    private boolean mIsFoldSecondary = false;
    private boolean mIsFoldDisplayChangeToSecondary = false;
    private long mHandle = -1;
    private List<Integer> mNotifyAddFreeformTaskIds = Collections.synchronizedList(new ArrayList());

    public VivoFreeformTaskController(WindowManagerService service, VivoFreeformWindowManager vivoFreeformWindowManager) {
        this.mWmService = service;
        this.mVivoFreeformWindowManager = vivoFreeformWindowManager;
    }

    public void systemReady() {
        this.mIsFoldSecondary = VivoFreeformUtils.isFoldDev() && "local:secondary".equals(this.mWmService.getDefaultDisplayContentLocked().getDisplayInfo().uniqueId);
    }

    public Task getTopVivoFreeformRootTask() {
        if (this.mTopVivoFreeformTask != null && this.mTopVivoFreeformTask.getTask() != null) {
            return this.mTopVivoFreeformTask.getTask();
        }
        return null;
    }

    public void addVivoFreeformRootTask(Task freeformRootTask) {
        if (VivoFreeformUtils.isXFlipDev && freeformRootTask.getTaskDisplayArea() != null && freeformRootTask.getTaskDisplayArea().getDisplayId() == 1) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        VivoFreeformTask.Type type = VivoFreeformTask.Type.NORMAL;
        Bundle startInfo = freeformRootTask.getVivoInjectInstance() != null ? freeformRootTask.getVivoInjectInstance().getVivoFreeformStartInfo() : null;
        int pendingFreeformType = -1;
        float pendingScale = -1.0f;
        int speciaFreeformMode = 0;
        Rect displayBounds = new Rect();
        if (startInfo != null && !startInfo.isEmpty()) {
            pendingFreeformType = startInfo.getInt("pending_type", -1);
            pendingScale = startInfo.getFloat("pending_scale", -1.0f);
            displayBounds = (Rect) startInfo.getParcelable("vivofreeform_display_bounds");
            speciaFreeformMode = startInfo.getInt("special_freeform_mode", 0);
        }
        if (pendingFreeformType != -1) {
            if (pendingFreeformType == VivoFreeformTask.Type.GAMEPIP.ordinal()) {
                type = VivoFreeformTask.Type.GAMEPIP;
            } else if (pendingFreeformType == VivoFreeformTask.Type.SPECIAL.ordinal()) {
                type = VivoFreeformTask.Type.SPECIAL;
            }
        }
        VivoFreeformTask vivoFreeformTask = new VivoFreeformTask(VivoFreeformWindowManager.getInstance(), freeformRootTask, type);
        vivoFreeformTask.setIsLandscapeFreeformMode(this.mWmService.getPendingLandscapeFreeformMode());
        vivoFreeformTask.setSpecialVivoFreeformMode(speciaFreeformMode);
        if (pendingScale > 0.0f) {
            vivoFreeformTask.setScale(pendingScale);
        }
        if (displayBounds != null && !displayBounds.isEmpty()) {
            vivoFreeformTask.setDisplayBounds(displayBounds);
            if (displayBounds.width() > displayBounds.height() && !vivoFreeformTask.getIsLandscapeFreeformMode()) {
                VSlog.d(TAG, "force set freeform landscape orientation");
                vivoFreeformTask.setIsLandscapeFreeformMode(true);
            } else if (displayBounds.width() < displayBounds.height() && vivoFreeformTask.getIsLandscapeFreeformMode()) {
                VSlog.d(TAG, "force set freeform portrait orientation");
                vivoFreeformTask.setIsLandscapeFreeformMode(true);
            }
        }
        this.mWmService.setPendingLandscapeFreeformMode(false);
        vivoFreeformTask.setIsMiniWindowMode(VivoFreeformWindowManager.getInstance().getPendingFreeformMiniWindowMode());
        VivoFreeformWindowManager.getInstance().setPendingFreeformMiniWindowMode(false);
        Rect bounds = this.mWmService.getPendingFreeformBounds();
        if (bounds != null && !bounds.isEmpty()) {
            DisplayContent displayContent = freeformRootTask.getDisplayContent();
            int rotation = displayContent.getRotation();
            boolean isLandscape = rotation == 1 || rotation == 3;
            if (vivoFreeformTask.getIsMiniWindowMode()) {
                vivoFreeformTask.setMiniFreeformBounds(bounds, isLandscape);
            } else {
                vivoFreeformTask.setRegularFreeformBounds(bounds, isLandscape);
            }
        }
        this.mWmService.setPendingFreeformBounds(new Rect());
        if (count < 12) {
            this.mVivoFreeformTasks.add(vivoFreeformTask);
        } else {
            VivoFreeformTask topInVisible = (VivoFreeformTask) this.mVivoFreeformTasks.get(count - 1);
            if (topInVisible != null && topInVisible.getTask().isVisible()) {
                int i = count - 1;
                while (topInVisible != null && topInVisible.getTask().isVisible()) {
                    i--;
                    topInVisible = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
                }
            }
            if (topInVisible != null) {
                this.mVivoFreeformTasks.remove(topInVisible);
            }
            this.mVivoFreeformTasks.add(vivoFreeformTask);
            this.mWmService.notifyGetMaxVivoFreeformNum();
            VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Start_Key", "Get max num of freeform, remove :" + topInVisible);
            Task task = topInVisible != null ? topInVisible.getTask() : null;
            final ActivityRecord top = task != null ? task.getTopNonFinishingActivity() : null;
            if (top != null) {
                VivoFreeformUtils.postWmsRunLocked(new Runnable() { // from class: com.android.server.wm.VivoFreeformTaskController.1
                    @Override // java.lang.Runnable
                    public void run() {
                        VivoFreeformWindowManager.getInstance().toggleVivoFreeformMode((IBinder) top.appToken);
                    }
                }, this.mWmService);
            }
        }
        VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Start_Key", "addVivoFreeformRootTask freeformRootTask:" + freeformRootTask + " mVivoFreeformTasks count:" + this.mVivoFreeformTasks.size() + " \nmVivoFreeformTasks:" + this.mVivoFreeformTasks);
        this.mTopVivoFreeformTask = vivoFreeformTask;
        if (freeformRootTask != null) {
            notifyVivoFreeformEventForPolicy(0, freeformRootTask, freeformRootTask.getTopMostActivity());
        }
    }

    public void dumpVivoFreeformTasks(PrintWriter pw) {
        if (this.mVivoFreeformTasks.isEmpty() || pw == null) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        pw.println("\n  mVivoFreeformTasks(from bottom to top):");
        for (int i = 0; i < count; i++) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null) {
                pw.print("    ");
                pw.println(temp);
            }
        }
        VivoFreeformWindowManager.getInstance().dumpVivoFreeformCallbackList(pw);
    }

    public void removeVivoFreeformRootTask(Task freeformRootTask) {
        if (this.mWmService.isVivoFreeformFeatureSupport()) {
            if (VivoFreeformUtils.isXFlipDev && freeformRootTask.getTaskDisplayArea() != null && freeformRootTask.getTaskDisplayArea().getDisplayId() == 1) {
                return;
            }
            int count = this.mVivoFreeformTasks.size();
            VivoFreeformTask vivoFreeformTask = null;
            int i = count - 1;
            while (true) {
                if (i >= 0) {
                    VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
                    if (temp == null || temp.getTask() != freeformRootTask) {
                        i--;
                    } else {
                        vivoFreeformTask = temp;
                        break;
                    }
                } else {
                    break;
                }
            }
            if (vivoFreeformTask != null) {
                VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Exit_Key", "removeVivoFreeformRootTask freeformRootTask:" + freeformRootTask + " mVivoFreeformTasks:" + this.mVivoFreeformTasks);
                if (vivoFreeformTask.getTask() != null && getTopVivoFreeformRootTask() != null && getTopVivoFreeformRootTask() == vivoFreeformTask.getTask()) {
                    this.mWmService.removeShowingFreeformResizeGuide(vivoFreeformTask.getTask());
                }
                this.mVivoFreeformTasks.remove(vivoFreeformTask);
                freeformRootTask.setIsFreeformAndMinimized(false);
                VSlog.d(TAG, "removeVivoFreeformRootTask after freeformRootTask:" + freeformRootTask + " mVivoFreeformTasks:" + this.mVivoFreeformTasks);
                if (freeformRootTask != null) {
                    notifyVivoFreeformEventForPolicy(1, freeformRootTask, freeformRootTask.getTopMostActivity());
                }
                if (this.mVivoFreeformTasks.isEmpty()) {
                    VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Exit_Key", "removeVivoFreeformRootTask mVivoFreeformTasks isEmpty, exit vivofreeform state.");
                    this.mTopVivoFreeformTask = null;
                    VivoFreeformStateManager.getInstance().resetVivoFreeformStates(this.mWmService);
                    notifyVivoFreeformEventForPolicy(6, null, null);
                    return;
                }
            }
            if (!this.mVivoFreeformTasks.isEmpty()) {
                this.mTopVivoFreeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(this.mVivoFreeformTasks.size() - 1);
            }
        }
    }

    public void removeVivoFreeformTask(VivoFreeformTask vivoFreeformTask) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return;
        }
        if (vivoFreeformTask != null && this.mVivoFreeformTasks.contains(vivoFreeformTask)) {
            VSlog.d(TAG, "removeVivoFreeformTask vivoFreeformTask:" + vivoFreeformTask + " mVivoFreeformTasks:" + this.mVivoFreeformTasks);
            this.mVivoFreeformTasks.remove(vivoFreeformTask);
            if (vivoFreeformTask.getTask() != null) {
                vivoFreeformTask.getTask().setIsFreeformAndMinimized(false);
            }
            VSlog.d(TAG, "removeVivoFreeformTask after vivoFreeformTask:" + vivoFreeformTask + " mVivoFreeformTasks:" + this.mVivoFreeformTasks);
            if (this.mVivoFreeformTasks.isEmpty()) {
                VSlog.d(TAG, "removeVivoFreeformTask mVivoFreeformTasks isEmpty, exit vivofreeform state.");
                this.mTopVivoFreeformTask = null;
                VivoFreeformStateManager.getInstance().resetVivoFreeformStates(this.mWmService);
                return;
            }
        }
        if (!this.mVivoFreeformTasks.isEmpty()) {
            this.mTopVivoFreeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(this.mVivoFreeformTasks.size() - 1);
        }
    }

    public boolean hasVivoFreeformRootTask() {
        return (this.mVivoFreeformTasks == null || this.mVivoFreeformTasks.isEmpty()) ? false : true;
    }

    public void setNeedUpdateVivoFreeformTasksOrder(boolean needUpdateVivoFreeformTasksOrder) {
        this.isNeedUpdateVivoFreeformTasksOrder = needUpdateVivoFreeformTasksOrder;
    }

    public void updateVivoFreeformTasksOrderIfNeed(Task task) {
        if (this.mWmService.isVivoFreeformFeatureSupport()) {
            if ((!VivoFreeformUtils.isXFlipDev || task.getTaskDisplayArea() == null || task.getTaskDisplayArea().getDisplayId() != 1) && !this.mVivoFreeformTasks.isEmpty() && this.isNeedUpdateVivoFreeformTasksOrder) {
                Collections.sort(this.mVivoFreeformTasks);
                this.mTopVivoFreeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(this.mVivoFreeformTasks.size() - 1);
                float freeformScale = this.mTopVivoFreeformTask.getScale();
                if (task != null && task.mLastPausedActivity != null && task.mLastPausedActivity.getState() == ActivityRecord.State.DESTROYED && task.mLastPausedActivity.mActivityComponent != null && "com.vivo.smartmultiwindow/.floatlauncher.FreeFormFloatLauncherMain".equals(task.mLastPausedActivity.mActivityComponent.flattenToShortString())) {
                    freeformScale = this.mWmService.getPendingFreeformScale();
                }
                VSlog.d(TAG, "updateVivoFreeformTasksOrderIfNeed task:" + task + " mVivoFreeformTasks:" + this.mVivoFreeformTasks + " freeformScale:" + freeformScale);
                this.mWmService.setPendingFreeformScale(freeformScale);
            }
        }
    }

    public void minimizeCurrentVisibleFreeformTaskIfNeed() {
        minimizeCurrentVisibleFreeformTaskIfNeed(false, null, null);
    }

    /* JADX WARN: Removed duplicated region for block: B:29:0x008a A[PHI: r6
      0x008a: PHI (r6v3 'visibleCount' int) = (r6v1 'visibleCount' int), (r6v6 'visibleCount' int) binds: [B:26:0x0083, B:28:0x0088] A[DONT_GENERATE, DONT_INLINE]] */
    /* JADX WARN: Removed duplicated region for block: B:41:0x00b2 A[PHI: r6
      0x00b2: PHI (r6v5 'visibleCount' int) = (r6v4 'visibleCount' int), (r6v6 'visibleCount' int) binds: [B:40:0x00b0, B:28:0x0088] A[DONT_GENERATE, DONT_INLINE]] */
    /* JADX WARN: Removed duplicated region for block: B:53:0x0128 A[PHI: r6
      0x0128: PHI (r6v2 'visibleCount' int) = (r6v1 'visibleCount' int), (r6v3 'visibleCount' int) binds: [B:25:0x0081, B:29:0x008a] A[DONT_GENERATE, DONT_INLINE]] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void minimizeCurrentVisibleFreeformTaskIfNeed(boolean r17, java.lang.String r18, com.android.server.wm.Task r19) {
        /*
            Method dump skipped, instructions count: 302
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoFreeformTaskController.minimizeCurrentVisibleFreeformTaskIfNeed(boolean, java.lang.String, com.android.server.wm.Task):void");
    }

    private boolean filterRepetitiveTaskInSameProcess(Task task) {
        if (task.rootAffinity == null || !task.rootAffinity.contains("com.baidu.netdisk")) {
            return false;
        }
        int taskNum = 0;
        Iterator it = this.mVivoFreeformTasks.iterator();
        while (it.hasNext()) {
            VivoFreeformTask vivoFreeformTask = (VivoFreeformTask) it.next();
            if (vivoFreeformTask != null && vivoFreeformTask.getTask() != null && isVisibleFreeformTask(vivoFreeformTask.getTask()) && vivoFreeformTask.getTask().effectiveUid == task.effectiveUid) {
                if (taskNum != 0) {
                    return true;
                }
                taskNum++;
            }
        }
        return false;
    }

    private boolean minimizeGameFreeformIfNeed(boolean startingFreeform, String startPkgName) {
        if (VivoFreeformUtils.notSupportMultiVisibleFreeform(this.mWmService.mRoot.getDefaultTaskDisplayArea())) {
            return false;
        }
        List<Task> currentVisibleGameFreeformTasks = getVisibleGameFreeformTasks();
        if (this.mVisibleGameFreeformTasks == null || this.mVisibleGameFreeformTasks.isEmpty() || currentVisibleGameFreeformTasks == null || currentVisibleGameFreeformTasks.isEmpty()) {
            this.mVisibleGameFreeformTasks = getVisibleGameFreeformTasks();
            return false;
        }
        Task bottomGameFreeformTask = currentVisibleGameFreeformTasks.get(0);
        VSlog.d(TAG, "minimizeGameFreeformTaskIfNeed " + startingFreeform + " " + startPkgName + "  " + bottomGameFreeformTask);
        if (!VivoFreeformUtils.notSupportMultiVisibleFreeform(this.mWmService.mRoot.getDefaultTaskDisplayArea()) && (((this.mVisibleGameFreeformTasks.size() >= 1 && isGameFreeform(startPkgName)) || currentVisibleGameFreeformTasks.size() >= 2) && bottomGameFreeformTask != null && bottomGameFreeformTask.getTopMostActivity() != null && (startPkgName == null || !startPkgName.equals(bottomGameFreeformTask.getTopMostActivity().packageName)))) {
            VSlog.d(TAG, "minimizeGameFreeformTask ");
            this.mWmService.mAtmService.miniMizeWindowVivoFreeformMode(bottomGameFreeformTask.getTopMostActivity().appToken, true);
            this.mVisibleGameFreeformTasks = getVisibleGameFreeformTasks();
            if (this.mVisibleFreeformTasks != null && this.mVisibleFreeformTasks.size() < 2) {
                IVivoSmartMultiWindowHelper.getInstance(this.mWmService.mContext).showLimitGameFreeformTip();
            }
            return true;
        }
        this.mVisibleGameFreeformTasks = getVisibleGameFreeformTasks();
        this.mVisibleFreeformTasks = getVisibleFreeformTasks();
        return false;
    }

    private List<Task> getVisibleGameFreeformTasks() {
        List<Task> visibleTasks = getVisibleFreeformTasks();
        List<Task> visibleGameTasks = new ArrayList<>();
        if (!hasVisibleVivoFreeformTask() && visibleTasks == null) {
            return null;
        }
        for (Task task : visibleTasks) {
            if (task != null && task.getTopMostActivity() != null && isGameFreeform(task.getTopMostActivity().packageName)) {
                visibleGameTasks.add(task);
            }
        }
        return visibleGameTasks;
    }

    private boolean isGameFreeform(String pkgName) {
        List<String> gameList = this.mWmService.mAtmService.getFreeformGameApp();
        if (gameList != null && pkgName != null) {
            return gameList.contains(pkgName);
        }
        return false;
    }

    public void minimizeAllCurrentFreeformTask(boolean checkVisible) {
        int state;
        WindowList<VivoFreeformTask> tempTasks = new WindowList<>();
        for (int i = 0; i < this.mVivoFreeformTasks.size(); i++) {
            tempTasks.add((VivoFreeformTask) this.mVivoFreeformTasks.get(i));
        }
        int visibleFreeFormTaskCount = 0;
        Iterator it = tempTasks.iterator();
        while (it.hasNext()) {
            VivoFreeformTask temp = (VivoFreeformTask) it.next();
            Task task = temp.getTask();
            if (task != null && ((!checkVisible && !task.isFreeformAndMinimized()) || isVisibleFreeformTask(task))) {
                ActivityRecord freeformTaskTopActivity = task.getTopMostActivity();
                if (freeformTaskTopActivity != null && (!checkVisible || freeformTaskTopActivity.nowVisible)) {
                    int visibleFreeFormTaskCount2 = visibleFreeFormTaskCount + 1;
                    boolean isRotating = false;
                    if (visibleFreeFormTaskCount < 1) {
                        task.mFreeFormLayerBoost = false;
                    }
                    if (this.mIsFoldDisplayChangeToSecondary) {
                        Rect bound = new Rect(temp.getDisplayBounds());
                        boolean isLandscapeScreen = VivoFreeformTaskBoundsUtils.isLandscapeScreen(task);
                        DisplayContent displayContent = this.mWmService.getDefaultDisplayContentLocked();
                        if (displayContent != null && (displayContent.isRotationChanging() || displayContent.getAsyncRotationController() != null)) {
                            isRotating = true;
                        }
                        if (isRotating && !isLandscapeScreen) {
                            isLandscapeScreen = true;
                        }
                        if (temp.getIsMiniWindowMode()) {
                            temp.setMiniFreeformBounds(bound, isLandscapeScreen);
                            state = isLandscapeScreen ? 3 : 4;
                        } else {
                            temp.setRegularFreeformBounds(bound, isLandscapeScreen);
                            state = isLandscapeScreen ? 1 : 2;
                        }
                        temp.setOriginalStateOfMinimized(state);
                        temp.setOriginalDisplayIdOfMinimized(0);
                    }
                    this.mWmService.removeShowingFreeformResizeGuide(task);
                    VSlog.d(TAG, "minimizeAllCurrentFreeformTask freeformTaskTopActivity:" + freeformTaskTopActivity);
                    this.mWmService.mAtmService.miniMizeWindowVivoFreeformMode(freeformTaskTopActivity.appToken, true);
                    visibleFreeFormTaskCount = visibleFreeFormTaskCount2;
                }
            }
        }
    }

    public void miniFreeformAllCurrentFreeformTask(final int operationType) {
        try {
            if (this.mWmService.getRecentsAnimationController() != null && this.mWmService.getRecentsAnimationController().isAnimRunning()) {
                VSlog.d(TAG, "miniFreeformAllCurrentFreeformTask RecentAnimation is Running, just return.");
                return;
            }
        } catch (Exception e) {
            VSlog.w(TAG, "RecentsAnimationController == null", e);
        }
        if (this.mWmService.cancelDampReboundResizeOrSkipMoveToMini()) {
            VSlog.d(TAG, "miniFreeformAllCurrentFreeformTask damp rebound is running, just return");
            return;
        }
        final WindowList<VivoFreeformTask> tempTasks = new WindowList<>();
        for (int i = 0; i < this.mVivoFreeformTasks.size(); i++) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            Task task = temp.getTask();
            if (task.getVivoInjectInstance() != null) {
                if (task.getVivoInjectInstance().isShellTaskPositioning()) {
                    VSlog.d(TAG, "miniFreeformAllCurrentFreeformTask shell task positioning, just return.");
                    return;
                } else if (task.getVivoInjectInstance().isVivoFreeformImeAnimPositioning()) {
                    VSlog.d(TAG, "miniFreeformAllCurrentFreeformTask ime anim positioning, just return.");
                    return;
                }
            }
            if (task != null && !task.isFreeformAndMinimized() && isVisibleFreeformTask(task) && !this.mWmService.isNeedSkipMoveToMini(temp.getTask(), operationType) && !this.mWmService.getDefaultDisplayContentLocked().mTransitionController.isFreeformOpenTransitionPlaying(task) && task.getTopVisibleActivity() != null && task.getTopVisibleActivity().findMainWindow(false) != null) {
                tempTasks.add(temp);
            }
        }
        if (tempTasks.isEmpty()) {
            VSlog.d(TAG, "miniFreeformAllCurrentFreeformTask no valid task, just return.");
            return;
        }
        try {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    final TransitionController controller = this.mWmService.mAtmService.getTransitionController();
                    final Transition transition = new Transition(1508, 0, controller, this.mWmService.mSyncEngine);
                    VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Mini_Key", "miniFreeformAllCurrentFreeformTask create TRANSIT_VIVO_MINI_FREEFORM_CHANGE");
                    controller.startCollectOrQueue(transition, new TransitionController.OnStartCollect() { // from class: com.android.server.wm.VivoFreeformTaskController$$ExternalSyntheticLambda0
                        public final void onCollectStarted(boolean z) {
                            this.f$0.lambda$miniFreeformAllCurrentFreeformTask$0(tempTasks, operationType, transition, controller, z);
                        }
                    });
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        } catch (Exception e2) {
            VSlog.e(TAG, "miniFreeformAllCurrentFreeformTask fail.", e2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$miniFreeformAllCurrentFreeformTask$0(WindowList tempTasks, int operationType, Transition transition, TransitionController controller, boolean deferred) {
        collectCurrentFreeformTaskIfNeeded(tempTasks, operationType, transition, controller);
    }

    public void collectCurrentFreeformTaskIfNeeded(WindowList<VivoFreeformTask> tempTasks, int operationType, Transition transition, TransitionController transitionController) {
        List<Task> collectList = new ArrayList<>();
        int visibleFreeFormTaskCount = 0;
        boolean isTransitionStarted = false;
        Iterator it = tempTasks.iterator();
        while (it.hasNext()) {
            VivoFreeformTask temp = (VivoFreeformTask) it.next();
            Task task = temp.getTask();
            if (task != null) {
                ActivityRecord freeformTaskTopActivity = task.getTopMostActivity();
                if (freeformTaskTopActivity != null) {
                    int visibleFreeFormTaskCount2 = visibleFreeFormTaskCount + 1;
                    if (visibleFreeFormTaskCount < 1) {
                        task.mFreeFormLayerBoost = false;
                    }
                    if (!task.getWindowConfiguration().canResizeTask()) {
                        VSlog.w(TAG, "collectCurrentFreeformTaskIfNeeded: resizeTask not allowed on task=" + task);
                        visibleFreeFormTaskCount = visibleFreeFormTaskCount2;
                    } else {
                        if (!isTransitionStarted) {
                            transitionController.requestStartTransition(transition, task, (RemoteTransition) null, (TransitionRequestInfo.DisplayChange) null);
                            isTransitionStarted = true;
                        }
                        transitionController.collect(task);
                        collectList.add(task);
                        this.mWmService.getVivoInjectInstance().moveMiniFreeformPosition(task, operationType);
                        visibleFreeFormTaskCount = visibleFreeFormTaskCount2;
                    }
                }
            }
        }
        if (collectList.isEmpty()) {
            VSlog.w(TAG, "collectCurrentFreeformTaskIfNeeded: no task collected.");
            transition.abort();
            return;
        }
        for (Task task2 : collectList) {
            transition.setVivoFreeformKnownChange(task2);
            transition.setReady(task2, true);
        }
    }

    public boolean isFoldDisplayChangeToSecondary() {
        return this.mIsFoldDisplayChangeToSecondary;
    }

    public void onDisplayChanged(DisplayContent displayContent, TaskDisplayArea taskDisplayArea) {
        if (displayContent != null && displayContent.getDisplayId() == taskDisplayArea.getDisplayId() && displayContent.isDefaultDisplay) {
            boolean z = VivoFreeformUtils.isFoldDev() && "local:secondary".equals(displayContent.getDisplayInfo().uniqueId);
            if (this.mIsFoldSecondary != z) {
                this.mIsFoldSecondary = z;
                if (this.mIsFoldSecondary) {
                    this.mIsFoldDisplayChangeToSecondary = true;
                    VSlog.d(TAG, "minimizeAllCurrentFreeformTask as state change to fold");
                    IVivoSmartMultiWindowHelper.getInstance(this.mWmService.mContext).dismissMiniFreeformGuide();
                    minimizeAllCurrentFreeformTask(false);
                    this.mIsFoldDisplayChangeToSecondary = false;
                }
                saveLandscapeBoundsToPersistenceWhenDisplayChange(1 ^ (this.mIsFoldSecondary ? 1 : 0));
                if (!this.mIsFoldSecondary) {
                    resetLifeCircleBoundsWhenDisplayChange();
                }
            }
        }
    }

    private void saveLandscapeBoundsToPersistenceWhenDisplayChange(int displayId) {
        VSlog.d(TAG, "update persistence package bounds when display change.");
        List<Bundle> persistenceBoundsList = new ArrayList<>();
        for (int i = 0; i < this.mVivoFreeformTasks.size(); i++) {
            VivoFreeformTask tempTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            Bundle bundle = tempTask.getPersistenceBoundsBundle();
            if (bundle != null) {
                persistenceBoundsList.add(bundle);
            }
        }
        if (!persistenceBoundsList.isEmpty()) {
            this.mWmService.updatePersistencePackageBounds(persistenceBoundsList, displayId);
        }
    }

    private void resetLifeCircleBoundsWhenDisplayChange() {
        VSlog.d(TAG, "update life circle bounds when display change.");
        for (int i = 0; i < this.mVivoFreeformTasks.size(); i++) {
            VivoFreeformTask tempTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            Task task = tempTask.getTask();
            if (task != null && (!task.isFreeformAndMinimized() || isVisibleFreeformTask(task))) {
                tempTask.resetAllRecordBounds();
            }
        }
    }

    public float getVivoFreeformTaskScale(Task task) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return 1.0f;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() == task) {
                return temp.getScale();
            }
        }
        return 1.0f;
    }

    public int getVivoFreeformTaskType(Task task) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return -1;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() == task) {
                return temp.getType().ordinal();
            }
        }
        return -1;
    }

    public VivoFreeformTask getVivoFreeformTask(Task task) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return null;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() == task) {
                return temp;
            }
        }
        return null;
    }

    public void updateVivoFreeformTaskScale(Task task) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() == task) {
                temp.setScale(this.mWmService.getPendingFreeformScale());
                return;
            }
        }
    }

    public void updateVivoFreeformTaskInfo(Task task, Bundle startInfo) {
        if (!this.mWmService.isVivoFreeformFeatureSupport() || startInfo == null || startInfo.isEmpty()) {
            return;
        }
        int startRotation = startInfo.getInt(VivoFreeformUtils.SCREEN_ORIENTATION);
        if (startRotation != task.getWindowConfiguration().getRotation()) {
            Slog.d(TAG, "updateVivoFreeformTaskInfo rotation changed startRotation:" + startRotation + " now:" + task.getWindowConfiguration().getRotation() + " bounds:" + task.getBounds());
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() == task) {
                float pendingScale = startInfo.getFloat("pending_scale", -1.0f);
                int pendingType = startInfo.getInt("pending_type", -1);
                Rect displayBounds = (Rect) startInfo.getParcelable("vivofreeform_display_bounds");
                boolean pendingMiniState = startInfo.getBoolean("pending_mini_state", temp.getIsMiniWindowMode());
                if (pendingScale > 0.0f) {
                    temp.setScale(pendingScale);
                }
                if (pendingType != -1) {
                    VivoFreeformTask.Type type = VivoFreeformTask.Type.NORMAL;
                    if (pendingType == VivoFreeformTask.Type.GAMEPIP.ordinal()) {
                        type = VivoFreeformTask.Type.GAMEPIP;
                    } else if (pendingType == VivoFreeformTask.Type.SPECIAL.ordinal()) {
                        type = VivoFreeformTask.Type.SPECIAL;
                    }
                    temp.setType(type);
                }
                if (displayBounds != null && !displayBounds.isEmpty()) {
                    temp.setDisplayBounds(displayBounds);
                }
                if (pendingMiniState != temp.getIsMiniWindowMode()) {
                    temp.setIsMiniWindowMode(pendingMiniState);
                    return;
                }
                return;
            }
        }
    }

    public void updateVivoFreeformTaskInfo(Task task, VivoFreeformTaskInfo vivoFreeformTaskInfo) {
        if (!this.mWmService.isVivoFreeformFeatureSupport() || vivoFreeformTaskInfo == null) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() != null && temp.getTask() == task && temp.getTask().mTaskId == vivoFreeformTaskInfo.mTaskId) {
                float pendingScale = vivoFreeformTaskInfo.freeformScale;
                Rect displayBounds = vivoFreeformTaskInfo.mDisplayBounds;
                if (pendingScale > 0.0f && pendingScale < 1.0f) {
                    temp.setScale(pendingScale);
                }
                if (displayBounds != null && !displayBounds.isEmpty()) {
                    temp.setDisplayBounds(displayBounds, !this.mWmService.isGestureToMaximize());
                    return;
                }
                return;
            }
        }
    }

    public Rect getVivoFreeformTaskDisplayBounds(Task task) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return null;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() == task) {
                return new Rect(temp.getDisplayBounds());
            }
        }
        return new Rect();
    }

    public void updateVivoFreeformTaskScale(Task task, float scale) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() == task) {
                temp.setScale(scale);
                return;
            }
        }
    }

    public void setVivoFreeformAnimationType(Task task, int type) {
        VSlog.d(TAG, "DisplayArea setVivoFreeformAnimationType:" + type);
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() == task) {
                temp.setAnimationType(type);
                return;
            }
        }
    }

    public int getVivoFreeformAnimationType(Task task) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return 0;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() == task) {
                return temp.getAnimationType();
            }
        }
        return 0;
    }

    public boolean isVivoFreeformTasksEmpty() {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return true;
        }
        return this.mVivoFreeformTasks.isEmpty();
    }

    private boolean isVisibleFreeformTask(Task task) {
        ActivityRecord topVisibleActivity = task.getTopVisibleActivity();
        WindowState mainWindow = topVisibleActivity != null ? topVisibleActivity.findMainWindow() : null;
        boolean nowVisible = mainWindow != null && mainWindow.isVisibleNow();
        return task.inVivoFreeformWindowingMode() && task.isVisible() && nowVisible;
    }

    public boolean hasPipVivoFreeformTask() {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return false;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getType() == VivoFreeformTask.Type.GAMEPIP) {
                return true;
            }
        }
        return false;
    }

    public boolean hasNormalVivoFreeformTask() {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return false;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getType() == VivoFreeformTask.Type.NORMAL) {
                return true;
            }
        }
        return false;
    }

    public boolean hasVisibleVivoFreeformTask() {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return false;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && isVisibleFreeformTask(temp.getTask())) {
                return true;
            }
        }
        return false;
    }

    public List<Task> getVisibleFreeformTasks() {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return null;
        }
        List<Task> visibleVivoFreeformTasks = new ArrayList<>();
        int count = this.mVivoFreeformTasks.size();
        for (int i = 0; i < count; i++) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() != null && temp.getTask().inVivoFreeformWindowingMode() && isVisibleFreeformTask(temp.getTask())) {
                visibleVivoFreeformTasks.add(temp.getTask());
            }
        }
        return visibleVivoFreeformTasks;
    }

    public List<Task> getTaskVisibleFreeformTasks() {
        ActivityTaskManager.RootTaskInfo taskInfo;
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return null;
        }
        List<Task> visibleVivoFreeformTasks = new ArrayList<>();
        int count = this.mVivoFreeformTasks.size();
        for (int i = 0; i < count; i++) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            Task task = temp != null ? temp.getTask() : null;
            if (task != null && task.inVivoFreeformWindowingMode() && (taskInfo = this.mWmService.mRoot.getRootTaskInfo(task.mTaskId)) != null && taskInfo.visible) {
                visibleVivoFreeformTasks.add(task);
            }
        }
        return visibleVivoFreeformTasks;
    }

    public WindowList<VivoFreeformTask> getVisibleVivoFreeformTasks() {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return null;
        }
        WindowList<VivoFreeformTask> visibleVivoFreeformTasks = new WindowList<>();
        int count = this.mVivoFreeformTasks.size();
        for (int i = 0; i < count; i++) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() != null && temp.getTask().inVivoFreeformWindowingMode() && isVisibleFreeformTask(temp.getTask())) {
                visibleVivoFreeformTasks.add(temp);
            }
        }
        return visibleVivoFreeformTasks;
    }

    public void setIsLandscapeFreeformMode(Task task) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() == task) {
                temp.setIsLandscapeFreeformMode(true);
                Rect rect = new Rect(temp.getTask().getBounds());
                int scaledBackWidth = (int) ((rect.width() * temp.getScale()) + 0.5f);
                int scaledBackHeight = (int) ((rect.height() * temp.getScale()) + 0.5f);
                rect.set(rect.left, rect.top, rect.left + scaledBackWidth, rect.top + scaledBackHeight);
                temp.setBeforeLandscapeModeRect(rect);
                return;
            }
        }
    }

    public void unsetIsLandscapeFreeformMode(Task task) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() == task) {
                temp.setIsLandscapeFreeformMode(false);
                Rect rect = new Rect(temp.getTask().getBounds());
                int scaledBackWidth = (int) ((rect.width() * temp.getScale()) + 0.5f);
                int scaledBackHeight = (int) ((rect.height() * temp.getScale()) + 0.5f);
                rect.set(rect.left, rect.top, rect.left + scaledBackWidth, rect.top + scaledBackHeight);
                temp.setLandScapeModeRect(rect);
                return;
            }
        }
    }

    public boolean isVivoLandscapeFreeformMode(Task task) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return false;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() == task) {
                return temp.getIsLandscapeFreeformMode();
            }
        }
        return false;
    }

    public List<Bundle> getVivoFreeformTasks() {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return null;
        }
        List<Bundle> vivofreeformTasksInfo = new ArrayList<>();
        int count = this.mVivoFreeformTasks.size();
        for (int i = 0; i < count; i++) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() != null) {
                vivofreeformTasksInfo.add(temp.toBundle());
            }
        }
        return vivofreeformTasksInfo;
    }

    public boolean isVivoFreeformWindowingMode(int windowingMode) {
        return this.mWmService.isVivoFreeformFeatureSupport() && windowingMode == 106;
    }

    public boolean isVivoFreeformRootTask(Task rootTask) {
        if (!this.mWmService.isVivoFreeformFeatureSupport() || rootTask == null || !rootTask.inVivoFreeformWindowingMode()) {
            return false;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask vivoFreeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (vivoFreeformTask != null && vivoFreeformTask.getTask() == rootTask) {
                return true;
            }
        }
        return false;
    }

    public void checkStartRecentActivityIfNeed(Task task, int windowingMode, ActivityRecord startActivity) {
        if (this.mWmService.isVivoFreeformFeatureSupport() && windowingMode == 106) {
            if (task.isVivoFreeformMiniWindowMode()) {
                this.mWmService.getVivoInjectInstance().checkStartRecentActivity(task, startActivity);
            } else if (task.isFreeformAndMinimized()) {
                this.mWmService.getVivoInjectInstance().resizeTaskWhenFreeFormUnMinimizedIfNeeded(task);
            }
        }
    }

    public boolean forceSupportInVivoFreeform(int windowingMode) {
        if (this.mWmService.isVivoFreeformValid() && windowingMode == 5) {
            return true;
        }
        return false;
    }

    public boolean forceSupportInVivoFreeform() {
        if (this.mWmService.isVivoFreeformValid()) {
            return true;
        }
        return false;
    }

    public int validateWindowingModeForVivoFreeform(ActivityRecord r, Task task, int windowingMode) {
        boolean supportsFreeform = this.mWmService.mAtmService.mSupportsFreeformWindowManagement;
        boolean supportsMultiWindow = this.mWmService.mAtmService.mSupportsMultiWindow;
        if (supportsMultiWindow && r != null) {
            supportsFreeform = r.supportsFreeform();
        }
        if (this.mWmService.isVivoFreeformValid() && r != null && !supportsFreeform && windowingMode == 5) {
            windowingMode = 1;
        }
        if (this.mWmService.isVivoFreeformValid() && r != null && "com.sogou.reader.free/com.tencent.mtt.backstageopen.BackstageTaskActivity".equals(r.mActivityComponent.flattenToShortString()) && supportsFreeform && windowingMode == 5) {
            return 1;
        }
        return windowingMode;
    }

    public int adjustWindowModeForFreeformInSecondDisplay(int windowingMode) {
        if (this.mWmService.mRoot.mService.isMultiDisplayPhone() && this.mWmService.mRoot.mDisplayContent.mDisplayId != 0 && this.mWmService.isVivoFreeformFeatureSupport() && this.mWmService.isInVivoFreeform() && windowingMode == 106) {
            return 0;
        }
        return windowingMode;
    }

    public void setCheckFocusInVivoFreeform(Task currentFocus, Task lastFocus) {
        Task lastTopTask;
        if (this.mWmService.isVivoFreeformValid() && this.mWmService.isInVivoFreeform() && currentFocus != null && currentFocus.inVivoFreeformWindowingMode()) {
            ActivityRecord lastTop = lastFocus != null ? lastFocus.topRunningActivityLocked() : null;
            if (lastTop == null && lastFocus != null && (lastTopTask = lastFocus.getTopMostTask()) != null && lastTopTask.getChildCount() >= 1) {
                WindowContainer childAt = lastTopTask.getChildAt(lastTopTask.getChildCount() - 1);
                if (childAt instanceof ActivityRecord) {
                    lastTop = (ActivityRecord) childAt;
                }
            }
            if (lastTop != null && lastTop.isPasswordActivity()) {
                setCheckFocus(true);
                this.mWmService.mRoot.mService.setIsUnlockingToFreeform(true);
            }
        }
    }

    public boolean hasSetCheckFocus() {
        return this.mSetCheckFocus;
    }

    public void setCheckFocus(boolean checkFocus) {
        this.mSetCheckFocus = checkFocus;
    }

    public boolean skipTaskInVivoFreeform(int currentWindowingMode, Task task) {
        if (!this.mWmService.isVivoFreeformValid() || !this.mWmService.isInVivoFreeform() || !this.mWmService.mAtmService.isVivoFreeformTypeNormal(task)) {
            return false;
        }
        if ((currentWindowingMode != 1 && currentWindowingMode != 106) || !task.inVivoFreeformWindowingMode()) {
            return false;
        }
        return true;
    }

    public void checkAndExitFreeformModeIfNeeded(String reason) {
        Task task = getTopVivoFreeformRootTask();
        if (this.mWmService.isVivoFreeformValid() && this.mWmService.isInVivoFreeform() && task != null && this.mWmService.mRoot.mDisplayContent != null && task.getDisplayId() == this.mWmService.mRoot.mDisplayContent.mDisplayId) {
            Task fullscreenTask = this.mWmService.mRoot.getDefaultTaskDisplayArea().getRootTask(1, 1);
            ActivityRecord fullscreenR = fullscreenTask != null ? fullscreenTask.topRunningActivityLocked() : null;
            Task top = task.getTopMostTask();
            boolean isTopTaskFinishing = top != null && task.isTopFinishingTask(top);
            boolean freeformFinishingOnFullsceenTask = ((task.getResumedActivity() != null && task.getResumedActivity().finishing) || isTopTaskFinishing) && "finishActivity adjustFocus".equals(reason);
            if (fullscreenR == null || !fullscreenR.nowVisible) {
                freeformFinishingOnFullsceenTask = false;
            }
            if (this.mWmService.mRoot.getTaskDisplayArea().getFocusedRootTask() == task && (!this.mWmService.mAtmService.isVivoFreeformTypeNormal(task) || freeformFinishingOnFullsceenTask)) {
                moveFreeformTasksToFullscreenTaskLocked(task, false);
                return;
            }
            if (this.mWmService.mRoot.getTaskDisplayArea().getFocusedRootTask() == task && this.mWmService.mAtmService.isVivoFreeformTypeNormal(task) && isTopTaskFinishing && "finishActivity adjustFocus".equals(reason) && task.getResumedActivity() != null && this.mWmService.isImeTarget(task.getResumedActivity().appToken, this.mWmService.mRoot.getTaskDisplayArea().getDisplayContent())) {
                this.mWmService.setIsDirectFreeformFinishingResizing(true);
                this.mWmService.mRoot.mService.setShortFreezingAnimation(task.getResumedActivity().appToken);
            }
        }
    }

    public void moveVivoFreeformTasksToFullscreenTaskLocked(Task task, boolean onTop) {
        if (task != null) {
            moveFreeformTasksToFullscreenTaskLocked(task, onTop);
        }
    }

    private void moveFreeformTasksToFullscreenTaskLocked(Task fromTask, boolean onTop) {
        ActivityRecord topMostActivity;
        if (fromTask == null || fromTask.getWindowingMode() != 106) {
            VSlog.e(TAG, "moveFreeformTasksToFullscreenTaskLocked don't have freeform task!");
            return;
        }
        TransitionController transitionController = fromTask.mTransitionController;
        if (transitionController != null && transitionController.isShellTransitionsEnabled() && (topMostActivity = fromTask.getTopMostActivity()) != null) {
            if (onTop || !fromTask.isVisible()) {
                VivoFreeformWindowManager.getInstance().toggleVivoFreeformMode((IBinder) topMostActivity.appToken);
            } else {
                this.mWmService.mAtmService.miniMizeWindowVivoFreeformMode(topMostActivity.appToken, false);
            }
        }
    }

    public void exitAllPipVivoFreeformTasks(boolean top) {
        WindowList<VivoFreeformTask> visibleVivoFreeformTasks = getVisibleVivoFreeformTasks();
        WindowList<VivoFreeformTask> used = new WindowList<>();
        if (visibleVivoFreeformTasks != null && !visibleVivoFreeformTasks.isEmpty()) {
            for (int i = 0; i < visibleVivoFreeformTasks.size(); i++) {
                VivoFreeformTask visibleTask = (VivoFreeformTask) visibleVivoFreeformTasks.get(i);
                if (visibleTask != null && visibleTask.getTask() != null && visibleTask.getType() == VivoFreeformTask.Type.GAMEPIP) {
                    ActivityRecord activity = visibleTask.getTask().getTopMostActivity();
                    if (VivoFreeformUtils.isFreeformMiniLauncherActivity(activity)) {
                        Task rootTask = activity.getRootTask();
                        if (rootTask != null) {
                            rootTask.removeIfPossible();
                        }
                    } else {
                        moveFreeformTasksToFullscreenTaskLocked(visibleTask.getTask(), top);
                    }
                    used.add(visibleTask);
                }
            }
        }
        int count = this.mVivoFreeformTasks.size();
        WindowList<VivoFreeformTask> pipFreeformTasks = new WindowList<>();
        for (int i2 = count - 1; i2 >= 0; i2--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i2);
            if (temp != null && temp.getType() == VivoFreeformTask.Type.GAMEPIP) {
                pipFreeformTasks.add(temp);
            }
        }
        pipFreeformTasks.removeAll(used);
        int count2 = pipFreeformTasks.size();
        for (int i3 = 0; i3 < count2; i3++) {
            VivoFreeformTask temp2 = (VivoFreeformTask) pipFreeformTasks.get(i3);
            if (temp2 != null && temp2.getTask() != null && temp2.getTask().inVivoFreeformWindowingMode() && temp2.getTask().getTopNonFinishingActivity() != null) {
                ActivityRecord topA = temp2.getTask().getTopNonFinishingActivity();
                VSlog.d(TAG, "exitAllPipVivoFreeformTask otherPip:" + temp2);
                if (VivoFreeformUtils.isFreeformMiniLauncherActivity(topA)) {
                    this.mWmService.mAtmService.mActivityClientController.finishActivity(topA.appToken, 0, (Intent) null, 2);
                } else {
                    VivoFreeformWindowManager.getInstance().toggleVivoFreeformMode((IBinder) topA.appToken);
                }
            }
        }
    }

    public void exitAllVisibleVivoFreeformTasks(boolean top) {
        int count = this.mVivoFreeformTasks.size();
        WindowList<VivoFreeformTask> visibleFreeformTasks = new WindowList<>();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() != null && temp.getTask().inVivoFreeformWindowingMode() && isVisibleFreeformTask(temp.getTask())) {
                visibleFreeformTasks.add(temp);
            }
        }
        int count2 = visibleFreeformTasks.size();
        if (top) {
            for (int i2 = count2 - 1; i2 >= 0; i2--) {
                VivoFreeformTask temp2 = (VivoFreeformTask) visibleFreeformTasks.get(i2);
                if (temp2 != null && temp2.getTask() != null && temp2.getTask().getTopNonFinishingActivity() != null) {
                    VSlog.d(TAG, "exitAllVisibleVivoFreeformTasks totop temp:" + temp2);
                    ActivityRecord topA = temp2.getTask().getTopNonFinishingActivity();
                    VivoFreeformWindowManager.getInstance().toggleVivoFreeformMode((IBinder) topA.appToken);
                }
            }
            return;
        }
        for (int i3 = 0; i3 < count2; i3++) {
            VivoFreeformTask temp3 = (VivoFreeformTask) visibleFreeformTasks.get(i3);
            if (temp3 != null && temp3.getTask() != null && temp3.getTask().getTopNonFinishingActivity() != null) {
                VSlog.d(TAG, "exitAllVisibleVivoFreeformTasks temp:" + temp3);
                this.mWmService.mAtmService.miniMizeWindowVivoFreeformMode(temp3.getTask().getTopNonFinishingActivity().appToken, false);
            }
        }
    }

    public void exitInVisibleVivoFreeformTasks(boolean traverseTopToBottom, int... taskIds) {
        if (taskIds == null || taskIds.length == 0) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        WindowList<VivoFreeformTask> inVisibleFreeformTasks = new WindowList<>();
        List<Bundle> persistenceBoundsList = new ArrayList<>();
        if (traverseTopToBottom) {
            for (int i = count - 1; i >= 0; i--) {
                VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
                if (temp == null || temp.getTask() == null || !temp.getTask().inVivoFreeformWindowingMode() || !isVisibleFreeformTask(temp.getTask())) {
                    inVisibleFreeformTasks.add(temp);
                    Bundle bundle = temp != null ? temp.getPersistenceBoundsBundle() : null;
                    if (bundle != null) {
                        persistenceBoundsList.add(bundle);
                        temp.resetAllRecordBounds();
                    }
                }
            }
        } else {
            for (int i2 = 0; i2 < count; i2++) {
                VivoFreeformTask temp2 = (VivoFreeformTask) this.mVivoFreeformTasks.get(i2);
                if (temp2 == null || temp2.getTask() == null || !temp2.getTask().inVivoFreeformWindowingMode() || !isVisibleFreeformTask(temp2.getTask())) {
                    inVisibleFreeformTasks.add(temp2);
                    Bundle bundle2 = temp2 != null ? temp2.getPersistenceBoundsBundle() : null;
                    if (bundle2 != null) {
                        persistenceBoundsList.add(bundle2);
                        temp2.resetAllRecordBounds();
                    }
                }
            }
        }
        if (!persistenceBoundsList.isEmpty()) {
            this.mWmService.updatePersistencePackageBounds(persistenceBoundsList);
        }
        List<Integer> taskIdList = (List) Arrays.stream(taskIds).boxed().collect(Collectors.toList());
        VSlog.d(TAG, "taskIdList: " + taskIdList + ", inVisibleFreeformTasks: " + inVisibleFreeformTasks);
        Iterator it = inVisibleFreeformTasks.iterator();
        while (it.hasNext()) {
            VivoFreeformTask temp3 = (VivoFreeformTask) it.next();
            if (temp3 != null && temp3.getTask() != null && temp3.getTask().getTopNonFinishingActivity() != null && taskIdList.contains(Integer.valueOf(temp3.getTask().getRootTaskId()))) {
                VSlog.d(TAG, "exit inVisible freeform tasks temp: " + temp3);
                moveFreeformTasksToFullscreenTaskLocked(temp3.getTask(), false);
            }
        }
    }

    public int getVivoFreeFormTaskSize(boolean excludeInvisible) {
        int ret = 0;
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return 0;
        }
        Iterator it = this.mVivoFreeformTasks.iterator();
        while (it.hasNext()) {
            VivoFreeformTask temp = (VivoFreeformTask) it.next();
            if (temp != null && temp.getTask() != null && temp.getTask().inVivoFreeformWindowingMode() && (!excludeInvisible || isVisibleFreeformTask(temp.getTask()))) {
                ret++;
            }
        }
        VSlog.d(TAG, "getVivoFreeFormTaskSize size: " + ret);
        return ret;
    }

    public void exitAllVivoFreeformTasks(boolean top) {
        int count = this.mVivoFreeformTasks.size();
        WindowList<VivoFreeformTask> vivoFreeformTasks = new WindowList<>();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() != null && temp.getTask().inVivoFreeformWindowingMode()) {
                vivoFreeformTasks.add(temp);
            }
        }
        int count2 = vivoFreeformTasks.size();
        if (top) {
            for (int i2 = count2 - 1; i2 >= 0; i2--) {
                VivoFreeformTask temp2 = (VivoFreeformTask) vivoFreeformTasks.get(i2);
                if (temp2 != null && temp2.getTask() != null && temp2.getTask().getTopNonFinishingActivity() != null) {
                    VSlog.d(TAG, "exitAllVivoFreeformTasks totop temp:" + temp2);
                    ActivityRecord topA = temp2.getTask().getTopNonFinishingActivity();
                    VivoFreeformWindowManager.getInstance().toggleVivoFreeformMode((IBinder) topA.appToken);
                }
            }
            return;
        }
        for (int i3 = 0; i3 < count2; i3++) {
            VivoFreeformTask temp3 = (VivoFreeformTask) vivoFreeformTasks.get(i3);
            if (temp3 != null && temp3.getTask() != null && temp3.getTask().getTopNonFinishingActivity() != null) {
                VSlog.d(TAG, "exitAllVivoFreeformTasks temp:" + temp3);
                moveFreeformTasksToFullscreenTaskLocked(temp3.getTask(), false);
            }
        }
    }

    public void exitVivoFreeformTasks(Task except) {
        VivoFreeformTask temp;
        int count = this.mVivoFreeformTasks.size();
        if (count >= 2 && (temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(0)) != null && temp.getTask() != null) {
            VSlog.d(TAG, "exitVivoFreeformTasks temp: " + temp);
            moveFreeformTasksToFullscreenTaskLocked(temp.getTask(), false);
        }
    }

    public void exitFreeformWhenHomeInFront() {
        if (this.mWmService.isVivoFreeformValid() && this.mWmService.isInVivoFreeform()) {
            exitAllPipVivoFreeformTasks(false);
        }
    }

    public boolean isHomeTaskVisible(TaskDisplayArea taskDisplayArea) {
        ActivityRecord topFullScreenAr;
        if (taskDisplayArea == null || taskDisplayArea.getRootHomeTask() == null || taskDisplayArea.getHomeActivity() == null) {
            return false;
        }
        ActivityRecord homeActivity = taskDisplayArea.getHomeActivity();
        ActivityRecord top = taskDisplayArea.getRootHomeTask().getTopMostActivity();
        Task topFullSrceenTask = taskDisplayArea.getTopRootTaskInWindowingMode(1);
        if (topFullSrceenTask == null) {
            topFullScreenAr = null;
        } else {
            topFullScreenAr = topFullSrceenTask.topRunningActivityLocked();
        }
        if (topFullSrceenTask != null && topFullSrceenTask.shouldBeVisible((ActivityRecord) null) && topFullScreenAr != null && topFullScreenAr.equals(homeActivity)) {
            return true;
        }
        if (top == null) {
            return false;
        }
        if (!top.isVisible() && !top.mVisibleRequested) {
            return false;
        }
        if (!homeActivity.isVisible() && !homeActivity.mVisibleRequested) {
            return false;
        }
        return true;
    }

    private boolean isSpecialEmergentActivityShouldNotGoTop(ActivityRecord activity) {
        if (activity.shortComponentName != null) {
            boolean isSpecial = false | ("com.bbk.launcher2/com.android.quickstep.recents.RecentsNoDisplayActivity".equals(activity.shortComponentName) || "com.android.launcher3/com.android.quickstep.recents.RecentsNoDisplayActivity".equals(activity.shortComponentName));
            return isSpecial;
        }
        return false;
    }

    public boolean adjustMaxPositionInVivoFreeform(Task curr, Task rootTask) {
        if (this.mWmService.mRoot.mService.isVivoFreeformValid() && curr.inVivoFreeformWindowingMode() && curr != rootTask) {
            Task top = rootTask.getTopMostTask();
            boolean moveEmergentActivity = (top != null && top.isEmergentTask()) || this.mWmService.mRoot.mService.isStartingEmergent();
            if (moveEmergentActivity) {
                boolean isSpecialEmergentTask = false;
                ArrayList<ActivityRecord> activities = rootTask.getAllActivities(true);
                Iterator<ActivityRecord> it = activities.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        break;
                    }
                    ActivityRecord activity = it.next();
                    if (isSpecialEmergentActivityShouldNotGoTop(activity)) {
                        isSpecialEmergentTask = true;
                        break;
                    }
                }
                return !isSpecialEmergentTask;
            }
            if (this.mWmService.mRoot.mService.isStartingEmergent()) {
                this.mWmService.mRoot.mService.setIsStartingEmergent(false);
            }
        }
        return false;
    }

    public boolean isVivoFreeformRootTaskAndCanGoBottom(Task rootTask) {
        if (this.mWmService.mRoot.mService.isVivoFreeformValid() && rootTask.inVivoFreeformWindowingMode() && rootTask.isFreeformAndMinimized()) {
            return true;
        }
        return false;
    }

    public void setCheckFocusInVivoFreeform(Task currentFocusedTask, String updateLastFocusedTaskReason) {
        if (this.mWmService.mRoot.mService.isVivoFreeformValid() && this.mWmService.mRoot.mService.isInVivoFreeform() && currentFocusedTask != null) {
            TaskDisplayArea taskDisplayArea = currentFocusedTask.getTaskDisplayArea();
            if (currentFocusedTask.inVivoFreeformWindowingMode() && taskDisplayArea != null) {
                ActivityRecord lastTop = taskDisplayArea.mLastFocusedRootTask != null ? taskDisplayArea.mLastFocusedRootTask.topRunningActivityLocked() : null;
                ActivityRecord focusTop = currentFocusedTask.getTopNonFinishingActivity();
                if (lastTop != null && (lastTop.isPasswordActivity() || (lastTop.getState() == ActivityRecord.State.STOPPED && focusTop != null && (focusTop.getState() == ActivityRecord.State.INITIALIZING || focusTop.getState() == ActivityRecord.State.STOPPED)))) {
                    setCheckFocus(true);
                    return;
                }
                if ("setFocusDisplay".equals(updateLastFocusedTaskReason)) {
                    setCheckFocus(true);
                    return;
                }
                if ("bringingFoundTaskToFront".equals(updateLastFocusedTaskReason) && taskDisplayArea.mLastFocusedRootTask != null) {
                    Task taskBelow = taskDisplayArea.getTaskBelow(taskDisplayArea.mLastFocusedRootTask);
                    ActivityRecord taskBelowTopMostActivity = taskBelow != null ? taskBelow.getTopMostActivity() : null;
                    if (taskBelow != null && taskBelowTopMostActivity != null && taskBelowTopMostActivity.isPasswordActivity() && taskBelowTopMostActivity.finishing) {
                        setCheckFocus(true);
                    }
                }
            }
        }
    }

    public void positionPasswordTaskToBottom() {
        Task taskBehindFreeformTask;
        ActivityRecord topActivity;
        Task freeformTask = getTopVivoFreeformRootTask();
        ActivityRecord freeformTopActivity = freeformTask != null ? freeformTask.topRunningActivityLocked() : null;
        TaskDisplayArea taskDisplayArea = this.mWmService.mRoot.getTaskDisplayArea();
        if (freeformTopActivity != null && freeformTopActivity.isLaunchFromSoftware() && taskDisplayArea.mChildren.indexOf(freeformTask) >= 1) {
            int indexBehind = taskDisplayArea.mChildren.indexOf(freeformTask) - 1;
            if (taskDisplayArea.mChildren.get(indexBehind) != null && (taskBehindFreeformTask = ((WindowContainer) taskDisplayArea.mChildren.get(indexBehind)).asTask()) != null && (topActivity = taskBehindFreeformTask.topRunningActivityLocked()) != null && topActivity.isPasswordActivity() && !taskBehindFreeformTask.inVivoFreeformWindowingMode()) {
                if (ActivityTaskManagerDebugConfig.DEBUG_ROOT_TASK) {
                    VSlog.d(TAG, "positionPasswordTaskToBottom mTasks = " + taskDisplayArea.mChildren);
                }
                Task lastFocusedTask = taskDisplayArea.getFocusedRootTask();
                taskDisplayArea.positionChildAt(Integer.MIN_VALUE, taskBehindFreeformTask, false);
                taskDisplayArea.updateLastFocusedRootTask(lastFocusedTask, "movePasswordToBottom");
            }
        }
    }

    public void onVivoFreeformFocusChanged(Task currentFocusedTask, Task lastFocusedTask) {
        if (currentFocusedTask != null && this.mWmService.isVivoFreeformValid() && currentFocusedTask.inVivoFreeformWindowingMode() && isVivoFreeformRootTask(currentFocusedTask)) {
            VSlog.d(TAG, "onVivoFreeformFocusChanged currentFocusedTask:" + currentFocusedTask + " lastfocus:" + lastFocusedTask);
            this.mWmService.setPendingFreeformScale(getVivoFreeformTaskScale(currentFocusedTask));
            this.mWmService.onVivoFreeformFocusChanged(currentFocusedTask.mTaskId);
            this.mWmService.cancelGestureSlideResizeIfNeed(currentFocusedTask, lastFocusedTask);
        }
    }

    public void onVivoFreeformSettingState(int settingState) {
        VSlog.d(TAG, "onVivoFreeformSettingState settingState:" + settingState);
        this.mWmService.onVivoFreeformSettingState(settingState);
    }

    public boolean isVivoFreeformMiniWindowMode(Task task) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return false;
        }
        Iterator it = this.mVivoFreeformTasks.iterator();
        while (it.hasNext()) {
            VivoFreeformTask freeformTask = (VivoFreeformTask) it.next();
            if (freeformTask != null && freeformTask.getTask() == task) {
                return freeformTask.getIsMiniWindowMode();
            }
        }
        return false;
    }

    public void setVivoFreeformMiniWindowMode(Task task, boolean freeformMiniWindowMode) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask freeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (freeformTask != null && freeformTask.getTask() == task) {
                freeformTask.setIsMiniWindowMode(freeformMiniWindowMode);
                return;
            }
        }
    }

    public boolean isUnMinimizedVivoFreeformFromLauncher(Task task) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return false;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask freeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (freeformTask != null && freeformTask.getTask() == task) {
                return freeformTask.isUnMinimizedVivoFreeformFromLauncher();
            }
        }
        return false;
    }

    public void setUnMinimizedVivoFreeformFromLauncher(Task task, boolean isFromLauncher) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask freeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (freeformTask != null && freeformTask.getTask() == task) {
                freeformTask.setUnMinimizedVivoFreeformFromLauncher(isFromLauncher);
                return;
            }
        }
    }

    public Task getOnScreenAvoidFreeformTask(boolean isGameApp, int taskId) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return null;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask freeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (freeformTask != null && freeformTask.getTask() != null && ((!isGameApp || VivoFreeformUtils.notSupportMultiVisibleFreeform(this.mWmService.mRoot.getDefaultTaskDisplayArea()) || !freeformTask.getTask().isVisible() || freeformTask.getTask().getTopMostActivity() == null || !isGameFreeform(freeformTask.getTask().getTopMostActivity().packageName)) && ((!freeformTask.getTask().mBindedWithGptMaskLayer || !freeformTask.getTask().isVisible() || freeformTask.getTask().mTaskId != taskId) && freeformTask.getTask().isVisible() && freeformTask.getTask().mTaskId != taskId))) {
                return freeformTask.getTask();
            }
        }
        return null;
    }

    public List<Bundle> getFreeformTaskLandscapeBoundsList() {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return null;
        }
        List<Bundle> freeformTaskPersistenceBoundsList = new ArrayList<>();
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask freeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            Bundle bundle = freeformTask.getPersistenceBoundsBundle();
            if (bundle != null) {
                freeformTaskPersistenceBoundsList.add(bundle);
            }
        }
        return freeformTaskPersistenceBoundsList;
    }

    public Bundle getFreeformTaskLandscapeBounds(int taskId) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return null;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask freeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (freeformTask != null && freeformTask.getTask() != null && freeformTask.getTask().mTaskId != taskId) {
                return freeformTask.getPersistenceBoundsBundle();
            }
        }
        return null;
    }

    public void setRegularFreeformBounds(Task task, Rect bounds, boolean isLandscape) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask freeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (freeformTask != null && freeformTask.getTask() != null && freeformTask.getTask() == task) {
                freeformTask.setRegularFreeformBounds(bounds, isLandscape);
            }
        }
    }

    public void setMiniFreeformBounds(Task task, Rect bounds, boolean isLandscape) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask freeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (freeformTask != null && freeformTask.getTask() != null && freeformTask.getTask() == task) {
                freeformTask.setMiniFreeformBounds(bounds, isLandscape);
            }
        }
    }

    public void setFreeformBoundsWhenRegularToMini(Task task, Rect bounds, boolean isLandscape) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask freeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (freeformTask != null && freeformTask.getTask() != null && freeformTask.getTask() == task) {
                freeformTask.setRegularFreeformBounds(bounds, isLandscape);
                int state = isLandscape ? 1 : 2;
                freeformTask.setOriginalStateOfMiniFreeform(state);
            }
        }
    }

    public void setFreeformBoundsWhenRegularToMinimized(Task task, Rect bounds, boolean isLandscape, int displayId) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask freeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (freeformTask != null && freeformTask.getTask() != null && freeformTask.getTask() == task && !this.mIsFoldDisplayChangeToSecondary) {
                freeformTask.setRegularFreeformBounds(bounds, isLandscape);
                int state = isLandscape ? 1 : 2;
                freeformTask.setOriginalStateOfMinimized(state);
                freeformTask.setOriginalDisplayIdOfMinimized(displayId);
            }
        }
    }

    public void setFreeformBoundsWhenMiniToMinimized(Task task, Rect bounds, boolean isLandscape, int displayId) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask freeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (freeformTask != null && freeformTask.getTask() != null && freeformTask.getTask() == task && !this.mIsFoldDisplayChangeToSecondary) {
                freeformTask.setMiniFreeformBounds(bounds, isLandscape);
                int state = isLandscape ? 3 : 4;
                freeformTask.setOriginalStateOfMinimized(state);
                freeformTask.setOriginalDisplayIdOfMinimized(displayId);
            }
        }
    }

    public Rect getFreeformBoundsWhenMiniToRegular(Task task, boolean z) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return null;
        }
        for (int size = this.mVivoFreeformTasks.size() - 1; size >= 0; size--) {
            VivoFreeformTask vivoFreeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(size);
            if (vivoFreeformTask != null && vivoFreeformTask.getTask() != null && vivoFreeformTask.getTask() == task) {
                if (z) {
                    Rect regularFreeformBounds = vivoFreeformTask.getRegularFreeformBounds(true);
                    if (regularFreeformBounds.isEmpty() || !VivoFreeformUtils.isBoundsMatchingLandscapeMode(vivoFreeformTask.getIsLandscapeFreeformMode(), regularFreeformBounds)) {
                        return this.mWmService.getPersistencePackageBounds(VivoFreeformTaskBoundsUtils.getPackageNameFromTask(task), task.mUserId, vivoFreeformTask.getIsLandscapeFreeformMode());
                    }
                    return regularFreeformBounds;
                }
                boolean z2 = task.mBindedWithGptMaskLayer;
                if (vivoFreeformTask.getOriginalStateOfMiniFreeform() == 2) {
                    Rect regularFreeformBounds2 = vivoFreeformTask.getRegularFreeformBounds(false);
                    if (regularFreeformBounds2.isEmpty() || !VivoFreeformUtils.isBoundsMatchingLandscapeMode(vivoFreeformTask.getIsLandscapeFreeformMode(), regularFreeformBounds2)) {
                        return this.mWmService.getFreeformDefaultBounds(vivoFreeformTask.getIsLandscapeFreeformMode(), false, task.mTaskId, z2 ? 1 : 0);
                    }
                    return regularFreeformBounds2;
                }
                return this.mWmService.getFreeformDefaultBounds(vivoFreeformTask.getIsLandscapeFreeformMode(), false, task.mTaskId, z2 ? 1 : 0);
            }
        }
        return null;
    }

    private Rect getFreeformBoundsWhenMinimizedToRegular(VivoFreeformTask vivoFreeformTask, boolean z, int i) {
        VSlog.d(TAG, "getFreeformBoundsWhenMinimizedToRegular.");
        Task task = vivoFreeformTask.getTask();
        boolean z2 = task.mBindedWithGptMaskLayer;
        if (i != vivoFreeformTask.getOriginalDisplayIdOfMinimized()) {
            vivoFreeformTask.resetAllRecordBounds();
            if (z) {
                return this.mWmService.getPersistencePackageBounds(VivoFreeformTaskBoundsUtils.getPackageNameFromTask(task), task.mUserId, vivoFreeformTask.getIsLandscapeFreeformMode());
            }
            return this.mWmService.getFreeformDefaultBounds(vivoFreeformTask.getIsLandscapeFreeformMode(), false, task.mTaskId, z2 ? 1 : 0);
        }
        if (z) {
            Rect regularFreeformBounds = vivoFreeformTask.getRegularFreeformBounds(true);
            if (regularFreeformBounds.isEmpty()) {
                return this.mWmService.getPersistencePackageBounds(VivoFreeformTaskBoundsUtils.getPackageNameFromTask(task), task.mUserId, vivoFreeformTask.getIsLandscapeFreeformMode());
            }
            return regularFreeformBounds;
        }
        if (vivoFreeformTask.getOriginalStateOfMinimized() == 2 || ((vivoFreeformTask.getOriginalStateOfMinimized() == 4 || vivoFreeformTask.getOriginalStateOfMinimized() == 3) && vivoFreeformTask.getOriginalStateOfMiniFreeform() == 2)) {
            Rect regularFreeformBounds2 = vivoFreeformTask.getRegularFreeformBounds(false);
            if (regularFreeformBounds2.isEmpty()) {
                return this.mWmService.getFreeformDefaultBounds(vivoFreeformTask.getIsLandscapeFreeformMode(), false, task.mTaskId, z2 ? 1 : 0);
            }
            return regularFreeformBounds2;
        }
        return this.mWmService.getFreeformDefaultBounds(vivoFreeformTask.getIsLandscapeFreeformMode(), false, task.mTaskId, z2 ? 1 : 0);
    }

    private Rect getFreeformBoundsWhenMinimizedToMini(VivoFreeformTask vivoFreeformTask, boolean z, int i) {
        VSlog.d(TAG, "getFreeformBoundsWhenMinimizedToMini.");
        Task task = vivoFreeformTask.getTask();
        boolean z2 = task.mBindedWithGptMaskLayer;
        if (i != vivoFreeformTask.getOriginalDisplayIdOfMinimized()) {
            vivoFreeformTask.resetAllRecordBounds();
            return this.mWmService.getFreeformDefaultBounds(vivoFreeformTask.getIsLandscapeFreeformMode(), true, task.mTaskId, z2 ? 1 : 0);
        }
        if (z) {
            Rect miniFreeformBounds = vivoFreeformTask.getMiniFreeformBounds(true);
            if (miniFreeformBounds.isEmpty()) {
                return this.mWmService.getFreeformDefaultBounds(vivoFreeformTask.getIsLandscapeFreeformMode(), true, task.mTaskId, z2 ? 1 : 0);
            }
            return miniFreeformBounds;
        }
        if (vivoFreeformTask.getOriginalStateOfMinimized() == 4) {
            Rect miniFreeformBounds2 = vivoFreeformTask.getMiniFreeformBounds(false);
            if (miniFreeformBounds2.isEmpty()) {
                return this.mWmService.getFreeformDefaultBounds(vivoFreeformTask.getIsLandscapeFreeformMode(), true, task.mTaskId, z2 ? 1 : 0);
            }
            return miniFreeformBounds2;
        }
        return this.mWmService.getFreeformDefaultBounds(vivoFreeformTask.getIsLandscapeFreeformMode(), true, task.mTaskId, z2 ? 1 : 0);
    }

    public Rect getFreeformBoundsWhenUnMinimize(Task task, boolean isLandscape, int displayId, boolean forceRegular) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return null;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask freeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (freeformTask != null && freeformTask.getTask() != null && freeformTask.getTask() == task) {
                int state = freeformTask.getOriginalStateOfMinimized();
                if (!forceRegular && (state == 3 || state == 4)) {
                    return getFreeformBoundsWhenMinimizedToMini(freeformTask, isLandscape, displayId);
                }
                return getFreeformBoundsWhenMinimizedToRegular(freeformTask, isLandscape, displayId);
            }
        }
        return null;
    }

    public void saveLandscapeBoundsToPersistenceIfNeeded(Task task) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask freeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (freeformTask != null && freeformTask.getTask() != null && freeformTask.getTask() == task) {
                freeformTask.saveLandscapeBoundsToPersistenceIfNeeded();
            }
        }
    }

    public void resetAllFreeFormRecordBounds() {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null) {
                temp.resetAllRecordBounds();
            }
        }
    }

    public void resetFreeFormRecordBounds(Task task) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return;
        }
        int count = this.mVivoFreeformTasks.size();
        for (int i = count - 1; i >= 0; i--) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() == task) {
                temp.resetAllRecordBounds();
            }
        }
    }

    public void exitVivoFreeformTaskForKeyguard(String pkgName, String freeformAction) {
        int count = this.mVivoFreeformTasks.size();
        for (int i = 0; i < count; i++) {
            VivoFreeformTask temp = (VivoFreeformTask) this.mVivoFreeformTasks.get(i);
            if (temp != null && temp.getTask() != null && temp.getTask().getTopNonFinishingActivity() != null && pkgName.equals(temp.getTask().getTopNonFinishingActivity().packageName)) {
                VSlog.d(TAG, "exitVivoFreeformTaskForKeyguard temp:" + temp + ",  pkgName" + pkgName + ", freeformAction = " + freeformAction);
                if ("exit_freeform".equals(freeformAction)) {
                    moveFreeformTasksToFullscreenTaskLocked(temp.getTask(), true);
                    return;
                } else {
                    moveFreeformTasksToFullscreenTaskLocked(temp.getTask(), false);
                    return;
                }
            }
        }
    }

    public void onVivoFreeformTaskFocusChanged(boolean isFocus, Task task) {
        if (this.mWmService.isVivoFreeformValid() && task != null && task.inVivoFreeformWindowingMode() && isVivoFreeformRootTask(task) && task.getTopMostActivity() != null && task.getTopMostActivity().mActivityComponent != null) {
            int eventState = isFocus ? 4 : 5;
            notifyVivoFreeformEventForPolicy(eventState, task, task.getTopMostActivity());
        }
    }

    public void notifyAddVivoFreeform(Task task, ActivityRecord record) {
        notifyVivoFreeformEventForPolicy(0, task, record);
    }

    public void notifyVivoFreeformEventForPolicy(int eventState, Task freeformRootTask, ActivityRecord freeformActivityRecord) {
        VSlog.d(TAG, "notifyVivoFreeformEventForPolicy eventState = " + eventState + " " + freeformRootTask);
        switch (eventState) {
            case 0:
                if (freeformRootTask != null && freeformActivityRecord != null && isVivoFreeformRootTask(freeformRootTask)) {
                    if (this.mNotifyAddFreeformTaskIds.contains(Integer.valueOf(freeformRootTask.mTaskId))) {
                        VSlog.d(TAG, "notifyVivoFreeformEventForPolicy task is added " + freeformRootTask.mTaskId);
                        break;
                    } else {
                        this.mNotifyAddFreeformTaskIds.add(Integer.valueOf(freeformRootTask.mTaskId));
                        VSlog.d(TAG, "notifyVivoFreeformEventForPolicy addFreeformTask: freeformTask = " + freeformRootTask + " freeformActivityRecord= " + freeformActivityRecord);
                        QoSInjectorImpl.getInstance().notifySmartWindowStatus(freeformActivityRecord, 106, true, freeformRootTask.isVisible());
                        VivoStatsInServerImpl.getInstance().noteFreeformStatus(freeformActivityRecord, true);
                        GameInjectorImpl.getInstance().notifyFreeformStatus(freeformRootTask.getDisplayId(), freeformActivityRecord, true);
                        if (freeformActivityRecord.mActivityComponent != null) {
                            GameWatchManager.getInstance().gather("freefoorm", new Object[]{freeformActivityRecord.packageName, freeformActivityRecord.mActivityComponent.getClassName(), Integer.valueOf(eventState)});
                        }
                        if (isGameFreeform(freeformActivityRecord.packageName)) {
                            this.mHandle = VivoFreeformPerformanceManager.acquireRefreshRate(this.mHandle, SceneManager.POWER_SCENE, VivoFreeformPerformanceManager.REASON_FREEFORM_GAME, 60, 1024, 0, 1800000, freeformActivityRecord.getPid(), 4096);
                        }
                        if (freeformRootTask != null) {
                            VivoFrameworkFactory.getFrameworkFactoryImpl().getTouchScreenManager().touchScreenPhoneStateSet("smartWindow:" + freeformRootTask.getDisplayId() + ":1");
                            break;
                        }
                    }
                }
                break;
            case 1:
                if (this.mNotifyAddFreeformTaskIds.contains(Integer.valueOf(freeformRootTask.mTaskId))) {
                    this.mNotifyAddFreeformTaskIds.remove(Integer.valueOf(freeformRootTask.mTaskId));
                }
                this.mHandle = VivoFreeformPerformanceManager.releaseRefreshRate(this.mHandle);
                QoSInjectorImpl.getInstance().notifySmartWindowStatus(freeformRootTask.getTopMostActivity(), 106, false, freeformRootTask.isVisible());
                VivoStatsInServerImpl.getInstance().noteFreeformStatus(freeformRootTask.getTopMostActivity(), false);
                if (freeformRootTask.getTopMostActivity() != null && freeformRootTask.getTopMostActivity().mActivityComponent != null) {
                    GameWatchManager.getInstance().gather("freefoorm", new Object[]{freeformRootTask.getTopMostActivity().packageName, freeformRootTask.getTopMostActivity().mActivityComponent.getClassName(), Integer.valueOf(eventState)});
                }
                GameInjectorImpl.getInstance().notifyFreeformStatus(freeformRootTask.getDisplayId(), freeformRootTask.getTopMostActivity(), false);
                if (freeformRootTask != null && this.mNotifyAddFreeformTaskIds.size() == 0) {
                    VivoFrameworkFactory.getFrameworkFactoryImpl().getTouchScreenManager().touchScreenPhoneStateSet("smartWindow:" + freeformRootTask.getDisplayId() + ":0");
                    break;
                }
                break;
            case 2:
                if (freeformRootTask.getTopMostActivity() != null && freeformRootTask.getTopMostActivity().mActivityComponent != null) {
                    GameWatchManager.getInstance().gather("freefoorm", new Object[]{freeformRootTask.getTopMostActivity().packageName, freeformRootTask.getTopMostActivity().mActivityComponent.getClassName(), Integer.valueOf(eventState)});
                }
                QoSInjectorImpl.getInstance().notifySmartWindowStatus(freeformRootTask.getTopMostActivity(), 106, false, freeformRootTask.isVisible());
                break;
            case 3:
                if (freeformRootTask.getTopMostActivity() != null && freeformRootTask.getTopMostActivity().mActivityComponent != null) {
                    GameWatchManager.getInstance().gather("freefoorm", new Object[]{freeformRootTask.getTopMostActivity().packageName, freeformRootTask.getTopMostActivity().mActivityComponent.getClassName(), Integer.valueOf(eventState)});
                }
                QoSInjectorImpl.getInstance().notifySmartWindowStatus(freeformRootTask.getTopMostActivity(), 106, true, freeformRootTask.isVisible());
                break;
            case 4:
            case 5:
                if (freeformRootTask.getTopMostActivity() != null && freeformRootTask.getTopMostActivity().mActivityComponent != null) {
                    GameWatchManager.getInstance().gather("freefoorm", new Object[]{freeformRootTask.getTopMostActivity().packageName, freeformRootTask.getTopMostActivity().mActivityComponent.getClassName(), Integer.valueOf(eventState)});
                    break;
                }
                break;
            case 6:
                this.mNotifyAddFreeformTaskIds.clear();
                break;
        }
    }

    public int getSpecialVivoFreeformMode(Task task) {
        if (!this.mWmService.isVivoFreeformFeatureSupport()) {
            return -1;
        }
        for (int size = this.mVivoFreeformTasks.size() - 1; size >= 0; size--) {
            VivoFreeformTask vivoFreeformTask = (VivoFreeformTask) this.mVivoFreeformTasks.get(size);
            if (vivoFreeformTask != null && vivoFreeformTask.getTask() == task) {
                return vivoFreeformTask.getTask().mBindedWithGptMaskLayer ? 1 : 0;
            }
        }
        return 0;
    }
}
