package com.android.server.wm;

import android.app.ActivityOptions;
import android.graphics.Point;
import android.graphics.Rect;
import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.text.TextUtils;
import android.util.VivoFreeformUtil;
import android.window.WindowContainerToken;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.event.VBoostEventConstants;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import vivo.app.vivofreeform.IVivoFreeformCallback;
import vivo.app.vivofreeform.IVivoFreeformManager;
import vivo.app.vivofreeform.VivoFreeformEventInfo;
import vivo.app.vivofreeform.VivoFreeformTaskInfo;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class VivoFreeformManagerService extends IVivoFreeformManager.Stub {
    private static final String TAG = "VivoFreeformManagerService";
    ActivityTaskManagerService mAtm;

    public VivoFreeformManagerService(ActivityTaskManagerService activityTaskManagerService) {
        this.mAtm = activityTaskManagerService;
    }

    public void onVivoFreeformEvent(VivoFreeformEventInfo eventInfo) {
        ActivityOptions options;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long origId = Binder.clearCallingIdentity();
                try {
                    int action = eventInfo.mAction;
                    VSlog.d(TAG, "onVivoFreeformEvent eventInfo :" + eventInfo);
                    switch (action) {
                        case 1:
                            int taskId = eventInfo.mExtra.getInt("task_id", -1);
                            if (taskId != -1) {
                                Task task = this.mAtm.mRootWindowContainer.anyTaskForId(taskId, 0);
                                if (task != null && task.getTopNonFinishingActivity() != null && task.getTopNonFinishingActivity().appToken != null) {
                                    VivoFreeformActivityManager.getInstance().miniMizeWindowVivoFreeformMode(task.getTopNonFinishingActivity().appToken, false);
                                }
                                break;
                            } else {
                                VivoFreeformActivityManager.getInstance().miniMizeWindowVivoFreeformMode(eventInfo.mToken, false);
                                break;
                            }
                            break;
                        case 2:
                            VivoFreeformActivityManager.getInstance().miniMizeWindowVivoFreeformMode(eventInfo.mToken, true);
                            VivoFreeformActivityManager.getInstance().removeShowingFreeformGuideWhenMinimize();
                            break;
                        case 3:
                            String way = eventInfo.mExtra.getString(VCD_FF_1.KEY_WAY);
                            IBinder binder = VivoFreeformActivityManager.getInstance().maxiMizeWindowVivoFreeformMode(eventInfo.mToken, true, way);
                            IBinder temp = eventInfo.mToken != null ? eventInfo.mToken : binder;
                            if (temp != null) {
                                VivoFreeformWindowManager.getInstance().toggleVivoFreeformMode(temp);
                                break;
                            }
                            break;
                        case 4:
                            VivoFreeformActivityManager.getInstance().moveFreeformTaskToSecondDisplay(eventInfo.mToken);
                            break;
                        case 5:
                            boolean primary = eventInfo.mExtra.getBoolean(VivoMultiLandsConstants.LOCK_SIDE_PRIMARY);
                            VivoFreeformActivityManager.getInstance().moveFreeFormToSplitScreenMode(eventInfo.mToken, primary);
                            break;
                        case 6:
                            int taskId2 = eventInfo.mExtra.getInt("task_id", -1);
                            boolean startingFreeform = eventInfo.mExtra.getBoolean("starting_freeform");
                            if (taskId2 == -1) {
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return;
                            }
                            VivoFreeformActivityManager.getInstance().removeShowingFreeformGuideWhenMinimize();
                            Task task2 = this.mAtm.mRootWindowContainer.anyTaskForId(taskId2, 0);
                            if (task2 != null && task2.getDisplayArea() != null) {
                                task2.getDisplayArea().minimizeCurrentVisibleFreeformTaskIfNeed(startingFreeform, task2.getTopMostActivity() != null ? task2.getTopMostActivity().packageName : null, (Task) null);
                            } else if (task2 == null && this.mAtm.mRootWindowContainer.getDefaultTaskDisplayArea() != null) {
                                this.mAtm.mRootWindowContainer.getDefaultTaskDisplayArea().minimizeCurrentVisibleFreeformTaskIfNeed(startingFreeform, (String) null, (Task) null);
                            }
                            break;
                            break;
                        case 7:
                            int taskId3 = eventInfo.mExtra.getInt("task_id", -1);
                            String pkgName = eventInfo.mExtra.getString("minimize_pkg");
                            boolean startingFreeform2 = eventInfo.mExtra.getBoolean("starting_freeform");
                            VSlog.d(TAG, "[onVivoFreeformEvent] taskId = " + taskId3 + ", pkgName = " + pkgName + ", startingFreeform = " + startingFreeform2);
                            if (!"com.vivo.smartmultiwindow".equals(pkgName)) {
                                VivoFreeformActivityManager.getInstance().removeShowingFreeformGuideWhenMinimize();
                            }
                            if (taskId3 == -1) {
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return;
                            }
                            Task task3 = this.mAtm.mRootWindowContainer.anyTaskForId(taskId3, 0);
                            if (task3 != null && task3.getDisplayArea() != null) {
                                task3.getDisplayArea().minimizeCurrentVisibleFreeformTaskIfNeed(startingFreeform2, pkgName, (Task) null);
                            } else if (task3 == null && this.mAtm.mRootWindowContainer.getDefaultTaskDisplayArea() != null) {
                                this.mAtm.mRootWindowContainer.getDefaultTaskDisplayArea().minimizeCurrentVisibleFreeformTaskIfNeed(startingFreeform2, pkgName, (Task) null);
                            }
                            break;
                            break;
                        case 8:
                            int taskId4 = eventInfo.mExtra.getInt("task_id", -1);
                            if (taskId4 == -1) {
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return;
                            }
                            Task task4 = this.mAtm.mRootWindowContainer.anyTaskForId(taskId4, 0);
                            if (task4 != null && task4.getTopNonFinishingActivity() != null && task4.getTopNonFinishingActivity().appToken != null) {
                                VivoFreeformActivityManager.getInstance().miniMizeWindowVivoFreeformMode(task4.getTopNonFinishingActivity().appToken, true);
                            }
                            break;
                        case 9:
                            VivoFreeformActivityManager.getInstance().removeShowingFreeformGuideWhenMinimize();
                            int[] taskIds = eventInfo.mExtra.getIntArray("task_ids");
                            for (int i : taskIds) {
                                Task task5 = this.mAtm.mRootWindowContainer.anyTaskForId(i, 0);
                                if (task5 != null && task5.getTopNonFinishingActivity() != null && task5.getTopNonFinishingActivity().appToken != null) {
                                    VivoFreeformActivityManager.getInstance().miniMizeWindowVivoFreeformMode(task5.getTopNonFinishingActivity().appToken, true);
                                }
                            }
                            break;
                        case 10:
                            boolean toTop = eventInfo.mExtra.getBoolean("exit_to_top");
                            VivoFreeformWindowManager.getInstance().exitAllVivoFreeformTasks(toTop);
                            break;
                        case 11:
                            boolean traverseTopToBottom = eventInfo.mExtra.getBoolean("traverse_top_to_bottom");
                            VivoFreeformWindowManager.getInstance().exitVisibleVivoFreeformTasks(traverseTopToBottom);
                            break;
                        case 12:
                            boolean traverseTopToBottom2 = eventInfo.mExtra.getBoolean("traverse_top_to_bottom");
                            VivoFreeformWindowManager.getInstance().exitInVisibleVivoFreeformTasks(traverseTopToBottom2, eventInfo.mExtra.getIntArray("task_ids"));
                            break;
                        case 13:
                            boolean toTop2 = eventInfo.mExtra.getBoolean("exit_to_top");
                            VivoFreeformWindowManager.getInstance().exitAllPipVivoFreeformTasks(toTop2);
                            break;
                        case 15:
                            VivoFreeformTaskInfo info = new VivoFreeformTaskInfo();
                            info.mExtra = eventInfo.mExtra;
                            VivoFreeformWindowManager.getInstance().onVivoFreeformStateChanged(2, info);
                            break;
                        case 16:
                            boolean begin = eventInfo.mExtra.getBoolean("begin", false);
                            int tid = eventInfo.mExtra.getInt("tid", 0);
                            int qosLevel = eventInfo.mExtra.getInt("qosLevel", 3);
                            QoSInjectorImpl.getInstance().notifySmartWindowTransitionAnim(begin, tid, 106, qosLevel);
                            break;
                        case 17:
                            VivoFreeformActivityManager.getInstance().indicatorClickVcode(eventInfo.mToken);
                            break;
                        case 18:
                            int type = eventInfo.mExtra.getInt("key_freeform_resize_guide_tip_type", -1);
                            VivoFreeformActivityManager.getInstance().showFreeformResizeGuideTip(eventInfo.mToken, type);
                            break;
                        case 19:
                            int taskId5 = eventInfo.mExtra.getInt("task_id", -1);
                            int operationType = eventInfo.mExtra.getInt("freeform_change_operation_type", 1);
                            VivoFreeformActivityManager.getInstance().notifyVivoMiniFreeformChangeStatus(taskId5, operationType);
                            break;
                        case 20:
                            int x = eventInfo.mExtra.getInt("minimize_point_x");
                            int y = eventInfo.mExtra.getInt("minimize_point_y");
                            VivoFreeformWindowManager.getInstance().updateStoredMinimizeFreeformToPoint(new Point(x, y));
                            break;
                        case 21:
                            int taskId6 = eventInfo.mExtra.getInt("task_id", -1);
                            if (taskId6 == -1) {
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return;
                            }
                            Task task6 = this.mAtm.mRootWindowContainer.anyTaskForId(taskId6, 0);
                            ActivityRecord activity = task6 != null ? task6.getTopNonFinishingActivity() : null;
                            if (activity != null && activity.appToken != null) {
                                task6.setIsFreeformAndMinimized(true);
                                this.mAtm.mWindowManager.setMinimizeFreeFormAnimInfo(activity.appToken, (Bundle) null);
                            }
                            break;
                            break;
                        case 22:
                            int taskId7 = eventInfo.mExtra.getInt("task_id", -1);
                            if (taskId7 == -1) {
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return;
                            }
                            Task task7 = this.mAtm.mRootWindowContainer.anyTaskForId(taskId7, 0);
                            if (task7 != null && task7.getVivoInjectInstance() != null) {
                                task7.getVivoInjectInstance().setShellTaskPositioning(eventInfo.mExtra.getBoolean("positioning", false));
                            }
                            break;
                        case 23:
                            VivoFreeformTaskInfo vivoFreeformTaskInfo = (VivoFreeformTaskInfo) eventInfo.mExtra.getParcelable("vivofreeform_task_info", VivoFreeformTaskInfo.class);
                            if (vivoFreeformTaskInfo == null) {
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return;
                            }
                            Task task8 = this.mAtm.mRootWindowContainer.anyTaskForId(vivoFreeformTaskInfo.mTaskId, 0);
                            if (task8 != null && task8.getTaskDisplayArea() != null) {
                                task8.getTaskDisplayArea().updateVivoFreeformTaskInfo(task8, vivoFreeformTaskInfo);
                            }
                            break;
                            break;
                        case 24:
                            Bundle mExtra = eventInfo.mExtra;
                            if (mExtra != null && !mExtra.isEmpty() && (options = ActivityOptions.fromBundle(mExtra)) != null) {
                                VSlog.d(TAG, "EVENT_TOGGLE_TO_VIVO_FREEFORM " + mExtra);
                                VivoFreeformWindowManager.getInstance().toggleToVivoFreeformMode(options);
                            }
                            break;
                        case 25:
                            Rect taskBounds = (Rect) eventInfo.mExtra.getParcelable("task_bounds", Rect.class);
                            Rect displayBounds = (Rect) eventInfo.mExtra.getParcelable("task_display_bounds", Rect.class);
                            VivoFreeformTaskInfo vivoFreeformTaskInfo2 = new VivoFreeformTaskInfo();
                            vivoFreeformTaskInfo2.mTaskId = eventInfo.mExtra.getInt("task_id");
                            vivoFreeformTaskInfo2.freeformScale = eventInfo.mExtra.getFloat("task_scale");
                            vivoFreeformTaskInfo2.mDisplayBounds.set(new Rect(displayBounds));
                            Task task9 = this.mAtm.mRootWindowContainer.anyTaskForId(vivoFreeformTaskInfo2.mTaskId, 0);
                            if (task9 != null && task9.getTaskDisplayArea() != null) {
                                task9.getTaskDisplayArea().updateVivoFreeformTaskInfo(task9, vivoFreeformTaskInfo2);
                                if (taskBounds != null && task9.getBounds() != null && !taskBounds.equals(task9.getBounds())) {
                                    this.mAtm.resizeTask(task9.mTaskId, taskBounds, 1);
                                }
                            }
                            break;
                        case 27:
                            WindowContainerToken token = (WindowContainerToken) eventInfo.mExtra.getParcelable("token", WindowContainerToken.class);
                            VivoFreeformWindowManager.getInstance().setVivoFreeFormPendingInfo(token, eventInfo.mExtra.getBundle("info"));
                            break;
                        case 28:
                            int taskId8 = eventInfo.mExtra.getInt("taskId", -1);
                            String pkg = eventInfo.mExtra.getString(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, "");
                            WindowList<VivoFreeformTask> visibleVivoFreeformTasks = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVisibleVivoFreeformTasks();
                            VSlog.d(TAG, new StringBuilder().append("showFreeformResizeGuide,taskId:").append(taskId8).append(",visibleVivoFreeformTasks:").append(visibleVivoFreeformTasks).toString() == null ? "null" : visibleVivoFreeformTasks.toString());
                            if (visibleVivoFreeformTasks != null && !visibleVivoFreeformTasks.isEmpty()) {
                                if (taskId8 != -1) {
                                    Iterator it = visibleVivoFreeformTasks.iterator();
                                    while (true) {
                                        if (it.hasNext()) {
                                            VivoFreeformTask visibleVivoFreeformTask = (VivoFreeformTask) it.next();
                                            if (visibleVivoFreeformTask != null && visibleVivoFreeformTask.getTask() != null && visibleVivoFreeformTask.getTask().getTaskInfo() != null && visibleVivoFreeformTask.getTask().getTaskInfo().taskId == taskId8) {
                                                VivoFreeformWindowManager.getInstance().showFreeformResizeGuideWhenVisible(visibleVivoFreeformTask.getTask());
                                            }
                                        }
                                    }
                                } else if (!TextUtils.isEmpty(pkg)) {
                                    Iterator it2 = visibleVivoFreeformTasks.iterator();
                                    while (true) {
                                        if (it2.hasNext()) {
                                            VivoFreeformTask visibleVivoFreeformTask2 = (VivoFreeformTask) it2.next();
                                            if (visibleVivoFreeformTask2 != null && visibleVivoFreeformTask2.getTask() != null && visibleVivoFreeformTask2.getTask().getTaskInfo() != null && visibleVivoFreeformTask2.getTask().getTaskInfo().topActivity.getPackageName().equals(pkg)) {
                                                VivoFreeformWindowManager.getInstance().showFreeformResizeGuideWhenVisible(visibleVivoFreeformTask2.getTask());
                                            }
                                        }
                                    }
                                }
                            }
                            break;
                        case 30:
                            int taskId9 = eventInfo.mExtra.getInt("task_id", -1);
                            if (taskId9 == -1) {
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return;
                            }
                            Task task10 = this.mAtm.mRootWindowContainer.anyTaskForId(taskId9, 0);
                            if (task10 != null && task10.getVivoInjectInstance() != null) {
                                boolean positioning = eventInfo.mExtra.getBoolean("ime_anim_positioning", false);
                                VSlog.d(TAG, "EVENT_IME_ANIM_POSITIONING " + positioning);
                                task10.getVivoInjectInstance().setVivoFreeformImeAnimPositioning(positioning);
                            }
                            break;
                            break;
                        case 31:
                            int taskId10 = eventInfo.mExtra.getInt("task_id", -1);
                            if (taskId10 == -1) {
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return;
                            }
                            Task task11 = this.mAtm.mRootWindowContainer.anyTaskForId(taskId10, 0);
                            if (task11 != null && task11.getVivoInjectInstance() != null) {
                                String reason = eventInfo.mExtra.getString("hide_ime_reason");
                                VSlog.d(TAG, "EVENT_HIDE_IME_FOR_VIVO_FREEFORM " + reason);
                                task11.getVivoInjectInstance().hideImeForVivoFreeformIfNeed(reason);
                            }
                            break;
                        case 35:
                            Iterator it3 = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVisibleVivoFreeformTasks().iterator();
                            while (it3.hasNext()) {
                                VivoFreeformTask visibleVivoFreeformTask3 = (VivoFreeformTask) it3.next();
                                Task task12 = visibleVivoFreeformTask3 != null ? visibleVivoFreeformTask3.getTask() : null;
                                if (task12 != null && task12.inVivoFreeformWindowingMode()) {
                                    task12.getVivoInjectInstance().setFreeformInsetsChanged(true);
                                    task12.forAllWindows(new Consumer() { // from class: com.android.server.wm.VivoFreeformManagerService$$ExternalSyntheticLambda0
                                        @Override // java.util.function.Consumer
                                        public final void accept(Object obj) {
                                            ((WindowState) obj).reportResized();
                                        }
                                    }, true);
                                    task12.getVivoInjectInstance().setFreeformInsetsChanged(false);
                                }
                            }
                            break;
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                } finally {
                    Binder.restoreCallingIdentity(origId);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public void registerVivoFreeformCallback(IVivoFreeformCallback callback) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                int callingPid = Binder.getCallingPid();
                int callingUid = Binder.getCallingUid();
                long origId = Binder.clearCallingIdentity();
                try {
                    VSlog.d(TAG, "registerVivoFreeformCallback callback: " + callback + ", callingPid: " + callingPid + ", callingUid: " + callingUid);
                    VivoFreeformWindowManager.getInstance().registerVivoFreeformCallback(callback, callingPid, callingUid);
                } finally {
                    Binder.restoreCallingIdentity(origId);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void unRegisterVivoFreeformCallback(IVivoFreeformCallback callback) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long origId = Binder.clearCallingIdentity();
                try {
                    VSlog.d(TAG, "unRegisterVivoFreeformCallback callback: " + callback);
                    VivoFreeformWindowManager.getInstance().unRegisterVivoFreeformCallback(callback);
                } finally {
                    Binder.restoreCallingIdentity(origId);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public List<String> getVivoFreeformConfigList(int type) {
        ArrayList<String> configList;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long origId = Binder.clearCallingIdentity();
                try {
                    VSlog.d(TAG, "getVivoFreeformConfigList type :" + type);
                    configList = VivoFreeformMultiWindowConfig.getInstance().getMultiWindowConfig(type);
                } finally {
                    Binder.restoreCallingIdentity(origId);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return configList;
    }

    public boolean isInVivoFreeformMode(IBinder token) {
        boolean zIsInVivoFreeformMode;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long origId = Binder.clearCallingIdentity();
                try {
                    if (VivoFreeformUtil.DEBUG) {
                        VSlog.d(TAG, "isInVivoFreeformMode token: " + token);
                    }
                    zIsInVivoFreeformMode = VivoFreeformActivityManager.getInstance().isInVivoFreeformMode(token);
                } finally {
                    Binder.restoreCallingIdentity(origId);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return zIsInVivoFreeformMode;
    }

    public void updateVivoFreeformConfig(Map configsMap) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long origId = Binder.clearCallingIdentity();
                try {
                    VSlog.d(TAG, "updateVivoFreeformConfig");
                    VivoFreeformActivityManager.getInstance().updateVivoFreeformConfig(configsMap);
                } finally {
                    Binder.restoreCallingIdentity(origId);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void enableVivoFreeformRuntime(boolean enable, int pendingType, float pendingFreeformScale) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long origId = Binder.clearCallingIdentity();
                int callingPid = Binder.getCallingPid();
                try {
                    VSlog.d(TAG, "enableVivoFreeformRuntime enable:" + enable + " pendingType:" + pendingType + " pendingFreeformScale:" + pendingFreeformScale + " callingPid : " + callingPid);
                } finally {
                    Binder.restoreCallingIdentity(origId);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public boolean isVivoFreeformSupportBlackList() {
        boolean zIsVivoFreeformSupportBlackList;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long ident = Binder.clearCallingIdentity();
                try {
                    zIsVivoFreeformSupportBlackList = VivoFreeformActivityManager.getInstance().isVivoFreeformSupportBlackList();
                } finally {
                    Binder.restoreCallingIdentity(ident);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return zIsVivoFreeformSupportBlackList;
    }

    public boolean isOverlayLandscapeAppWithoutChanel(String packageName) {
        boolean zIsOverlayLandscapeAppWithoutChanel;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long identity = Binder.clearCallingIdentity();
                try {
                    zIsOverlayLandscapeAppWithoutChanel = VivoFreeformActivityManager.getInstance().isOverlayLandscapeAppWithoutChanel(packageName);
                } finally {
                    Binder.restoreCallingIdentity(identity);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return zIsOverlayLandscapeAppWithoutChanel;
    }

    public boolean isVivoFreeformMiniWindowMode(IBinder token) {
        boolean zIsVivoFreeformMiniWindowMode;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long identity = Binder.clearCallingIdentity();
                try {
                    zIsVivoFreeformMiniWindowMode = VivoFreeformActivityManager.getInstance().isVivoFreeformMiniWindowMode(token);
                } finally {
                    Binder.restoreCallingIdentity(identity);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return zIsVivoFreeformMiniWindowMode;
    }

    public void setVivoFreeformMiniWindowMode(IBinder token, String activityName, String packageName, int taskId, boolean freeformMiniWindowMode) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long identity = Binder.clearCallingIdentity();
                try {
                    VivoFreeformActivityManager.getInstance().setVivoFreeformMiniWindowMode(token, activityName, packageName, taskId, freeformMiniWindowMode);
                } finally {
                    Binder.restoreCallingIdentity(identity);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public Bundle getVivoFreeformMiniWindowGuideInfo(IBinder token) {
        Bundle vivoFreeformMiniWindowGuideInfo;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long ident = Binder.clearCallingIdentity();
                try {
                    vivoFreeformMiniWindowGuideInfo = VivoFreeformActivityManager.getInstance().getVivoFreeformMiniWindowGuideInfo(token);
                } finally {
                    Binder.restoreCallingIdentity(ident);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return vivoFreeformMiniWindowGuideInfo;
    }

    public void setVivoFreeformMiniWindowGuideInfo(IBinder token, Bundle bundle) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long ident = Binder.clearCallingIdentity();
                try {
                    VivoFreeformActivityManager.getInstance().setVivoFreeformMiniWindowGuideInfo(token, bundle);
                } finally {
                    Binder.restoreCallingIdentity(ident);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void updateFreeFormScaleFromPending(int taskId) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long ident = Binder.clearCallingIdentity();
                try {
                    Task task = this.mAtm.mRootWindowContainer.anyTaskForId(taskId, 0);
                    if (task != null && task.getDisplayArea() != null) {
                        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().updateVivoFreeformTaskScale(task);
                    }
                } finally {
                    Binder.restoreCallingIdentity(ident);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public boolean isPinnedTaskExists() {
        boolean zHasPinnedTask;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long identity = Binder.clearCallingIdentity();
                try {
                    zHasPinnedTask = this.mAtm.mRootWindowContainer.getDefaultTaskDisplayArea().hasPinnedTask();
                } finally {
                    Binder.restoreCallingIdentity(identity);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return zHasPinnedTask;
    }

    public boolean isVivoFreeFormSupportsApp(String packageName) {
        boolean zIsVivoFreeFormSupportsApp;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long identity = Binder.clearCallingIdentity();
                try {
                    zIsVivoFreeFormSupportsApp = VivoFreeformActivityManager.getInstance().isVivoFreeFormSupportsApp(packageName);
                } finally {
                    Binder.restoreCallingIdentity(identity);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return zIsVivoFreeFormSupportsApp;
    }

    public boolean isUnMinimizedVivoFreeformFromLauncher(int taskId) {
        boolean result;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long identity = Binder.clearCallingIdentity();
                result = false;
                try {
                    Task task = this.mAtm.mRootWindowContainer.anyTaskForId(taskId, 0);
                    if (task != null) {
                        result = task.isUnMinimizedVivoFreeformFromLauncher();
                    } else {
                        VSlog.d(TAG, "isUnMinimizedVivoFreeformFromLauncher: task is null!");
                    }
                } finally {
                    Binder.restoreCallingIdentity(identity);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return result;
    }

    public void setUnMinimizedVivoFreeformFromLauncher(int taskId, boolean isFromLauncher) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long identity = Binder.clearCallingIdentity();
                try {
                    Task task = this.mAtm.mRootWindowContainer.anyTaskForId(taskId, 0);
                    if (task != null) {
                        task.setUnMinimizedVivoFreeformFromLauncher(isFromLauncher);
                    } else {
                        VSlog.d(TAG, "setUnMinimizedVivoFreeformFromLauncher: task is null!");
                    }
                } finally {
                    Binder.restoreCallingIdentity(identity);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public Rect getCurFocusWindowVisibleFrame() {
        Rect curFocusWindowVisibleFrame;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long identity = Binder.clearCallingIdentity();
                try {
                    curFocusWindowVisibleFrame = VivoFreeformWindowManager.getInstance().getCurFocusWindowVisibleFrame();
                } finally {
                    Binder.restoreCallingIdentity(identity);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return curFocusWindowVisibleFrame;
    }

    public boolean isAdjustedForLeftNavBar() {
        boolean isAdjustedForLeftNavBar;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long identity = Binder.clearCallingIdentity();
                try {
                    isAdjustedForLeftNavBar = VivoFreeformWindowManager.getInstance().getIsAdjustedForLeftNavBar();
                } finally {
                    Binder.restoreCallingIdentity(identity);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return isAdjustedForLeftNavBar;
    }

    public boolean isNavigationbarVisible() {
        boolean zIsNavigationbarVisible;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long identity = Binder.clearCallingIdentity();
                try {
                    zIsNavigationbarVisible = VivoFreeformWindowManager.getInstance().isNavigationbarVisible();
                } finally {
                    Binder.restoreCallingIdentity(identity);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return zIsNavigationbarVisible;
    }

    public void setFreeformDragResizeGuideState(boolean shown) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long identity = Binder.clearCallingIdentity();
                try {
                    VivoFreeformWindowManager.getInstance().setFreeformDragResizeGuideState(shown);
                } finally {
                    Binder.restoreCallingIdentity(identity);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void setPendingMiniWindowMode(boolean miniWindowMode) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long origId = Binder.clearCallingIdentity();
                try {
                    VivoFreeformWindowManager.getInstance().setPendingFreeformMiniWindowMode(miniWindowMode);
                } finally {
                    Binder.restoreCallingIdentity(origId);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public boolean isFreeformWindowVisible() {
        boolean zIsFreeformWindowVisible;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long identity = Binder.clearCallingIdentity();
                try {
                    zIsFreeformWindowVisible = VivoFreeformWindowManager.getInstance().isFreeformWindowVisible();
                } finally {
                    Binder.restoreCallingIdentity(identity);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return zIsFreeformWindowVisible;
    }

    public void updateGameCubeDataFreeform(List<String> gameCubeList) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long origId = Binder.clearCallingIdentity();
                try {
                    VSlog.d(TAG, "updateGameCubeDataFreeform");
                    VivoFreeformActivityManager.getInstance().updateGameCubeDataFreeform(gameCubeList);
                } finally {
                    Binder.restoreCallingIdentity(origId);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public Bundle getVivoFreeformStatus(VivoFreeformEventInfo eventInfo) {
        Bundle bundle;
        Task task;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long ident = Binder.clearCallingIdentity();
                try {
                    int action = eventInfo.mAction;
                    bundle = new Bundle();
                    if (VivoFreeformUtil.DEBUG) {
                        VSlog.d(TAG, "getVivoFreeformStatus eventInfo :" + eventInfo);
                    }
                    switch (action) {
                        case 1:
                            break;
                        case 26:
                            int taskId = eventInfo.mExtra.getInt("task_id", -1);
                            if (taskId != -1 && (task = this.mAtm.mRootWindowContainer.anyTaskForId(taskId, 0)) != null && task.getTaskDisplayArea() != null) {
                                float freeformScale = task.getTaskDisplayArea().getVivoFreeformTaskScale(task);
                                Rect freeformDisplayBounds = task.getDisplayArea().getVivoFreeformTaskDisplayBounds(task);
                                boolean isDragResizeAnimRunning = VivoFreeformWindowManager.getInstance().isDragResizeAnimRunning(task);
                                VSlog.d(TAG, "isDragResizeAnimRunning " + isDragResizeAnimRunning);
                                bundle.putInt("task_id", taskId);
                                bundle.putFloat("task_scale", freeformScale);
                                bundle.putParcelable("task_bounds", new Rect(task.getConfiguration().windowConfiguration.getBounds()));
                                bundle.putParcelable("task_display_bounds", new Rect(freeformDisplayBounds));
                                bundle.putBoolean("drag_resize_anim_running", isDragResizeAnimRunning);
                                break;
                            }
                            break;
                        case 29:
                            int density = this.mAtm.mWindowManager.getBaseDisplayDensity(0);
                            bundle.putInt("system_density", density);
                            break;
                    }
                } finally {
                    Binder.restoreCallingIdentity(ident);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return bundle;
    }

    public boolean isVivoFreeFormSupportsTask(int taskId) {
        boolean zIsVivoFreeFormSupportsTask;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long identity = Binder.clearCallingIdentity();
                try {
                    zIsVivoFreeFormSupportsTask = VivoFreeformActivityManager.getInstance().isVivoFreeFormSupportsTask(taskId);
                } finally {
                    Binder.restoreCallingIdentity(identity);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return zIsVivoFreeFormSupportsTask;
    }

    public void getVivoFreeFormPendingInfo(Bundle bundle) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long identity = Binder.clearCallingIdentity();
                try {
                    VivoFreeformWindowManager.getInstance().getVivoFreeFormPendingInfo(bundle);
                } finally {
                    Binder.restoreCallingIdentity(identity);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public List<Bundle> getVisibleFreeFormDefaultInfo(Bundle bundle) {
        List<Bundle> visibleFreeFormDefaultInfo;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAtm.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                long identity = Binder.clearCallingIdentity();
                try {
                    visibleFreeFormDefaultInfo = VivoFreeformWindowManager.getInstance().getVisibleFreeFormDefaultInfo(bundle);
                } finally {
                    Binder.restoreCallingIdentity(identity);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return visibleFreeFormDefaultInfo;
    }
}
