package com.android.server.wm;

import android.graphics.Rect;
import android.os.FtBuild;
import android.os.Handler;
import android.os.Message;
import android.provider.Settings;
import android.util.Singleton;
import android.view.SurfaceControl;
import com.vivo.sensor.implement.VivoSensorImpl;
import com.vivo.smartmultiwindow.IVivoSmartMultiWindowHelper;
import java.util.function.Consumer;
import vivo.app.vivofreeform.VivoFreeformDebugConfig;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeformStateManager {
    public static final int MAX_NUM = 12;
    public static final int MAX_SHOW_NUM = 2;
    public static final int MAX_SHOW_NUM_FOLD = 1;
    private static final String TAG = "VivoFreeformStateManager";
    private static final Singleton<VivoFreeformStateManager> sVivoFreeformStateManagerSingleton = new Singleton<VivoFreeformStateManager>() { // from class: com.android.server.wm.VivoFreeformStateManager.1
        /* JADX INFO: Access modifiers changed from: protected */
        /* renamed from: create, reason: merged with bridge method [inline-methods] */
        public VivoFreeformStateManager m4196create() {
            return new VivoFreeformStateManager();
        }
    };

    private VivoFreeformStateManager() {
    }

    public static VivoFreeformStateManager getInstance() {
        return (VivoFreeformStateManager) sVivoFreeformStateManagerSingleton.get();
    }

    public void initVivoFreeformTaskStatusIfNeed(final Task task, int windowingMode, boolean create) {
        if (task != null && task.mWmService.isVivoFreeformValid() && windowingMode == 106) {
            VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Start_Key", "initVivoFreeformTaskStatusIfNeed vivofreeform status task:" + task + " create:" + create);
            task.setAlwaysOnTop(true);
            ActivityRecord topAr = task.getTopActivity(false, true);
            if (topAr != null) {
                topAr.setBounds((Rect) null);
            }
            logVivoFreeformTaskEnter(task, create);
            if (FtBuild.getRomVersion() >= 13.0f) {
                new Thread(new Runnable() { // from class: com.android.server.wm.VivoFreeformStateManager.2
                    @Override // java.lang.Runnable
                    public void run() {
                        VCD_FF_1.VCD_FF_2(task.mWmService.mContext);
                    }
                }).start();
            }
            Handler handler = task.mWmService.getHandler();
            if (!create || !task.getHasBeenVisible()) {
                task.mWmService.setEnteringFreeform(true);
                if (handler != null) {
                    Message msg = handler.obtainMessage(106);
                    handler.sendMessageDelayed(msg, 300L);
                }
            }
            task.mWmService.notifyVivoFreeformAdded(create, task.getRootTaskId());
            if (create) {
                task.getSyncTransaction().show(task.mSurfaceControl);
            }
            if (topAr != null && topAr.mActivityComponent != null && task.mWmService.mAtmService.isNeedCompatibilityToast(topAr.mActivityComponent.getPackageName())) {
                IVivoSmartMultiWindowHelper.getInstance(task.mWmService.mContext).notifyShowCompatibilityToast(1, topAr.mActivityComponent.getPackageName());
            } else if (handler != null && create) {
                handler.postDelayed(new Runnable() { // from class: com.android.server.wm.VivoFreeformStateManager.3
                    @Override // java.lang.Runnable
                    public void run() {
                        if (task != null) {
                            ActivityRecord topActivityRecord = task.getTopActivity(false, true);
                            String pkg = topActivityRecord == null ? "" : topActivityRecord.packageName;
                            if (task.mWmService.mAtmService.isNeedCompatibilityToast(pkg)) {
                                IVivoSmartMultiWindowHelper.getInstance(task.mWmService.mContext).notifyShowCompatibilityToast(1, pkg);
                            }
                        }
                    }
                }, 400L);
            }
            if (VivoFreeformActivityManager.mIsExport && task.getSyncTransaction() != null && task.mSurfaceControl != null) {
                VSlog.d(TAG, "initFreeformStatusIfNeed freeform setTrustedOverlay true");
                task.getSyncTransaction().setTrustedOverlay(task.mSurfaceControl, true);
            }
        }
    }

    public void resetVivoFreeformTaskStatusIfNeed(ActivityTaskManagerService service, Task task) {
        boolean isInVivoFreeform = service.isVivoFreeformValid() && service.isInVivoFreeform();
        if ((!isInVivoFreeform && !task.inVivoFreeformWindowingMode()) || !task.isRootTask()) {
            return;
        }
        VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Exit_Key", "resetVivoFreeformTaskStatusIfNeed vivofreeform status for exit task:" + task);
        if (task.inVivoFreeformWindowingMode()) {
            if (service.isVivoFreeformTypeNormal(task)) {
                service.setLastExitFromDirectFreeform(true);
            }
            task.setAlwaysOnTop(false);
            if (task.getVivoInjectInstance() != null) {
                task.getVivoInjectInstance().setShellTaskPositioning(false);
            }
            service.mWindowManager.setFreeFromRemoveForDraggingToDeleteArea(false);
            service.mWindowManager.setIsGestureToMaximize(false);
            VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().saveLandscapeBoundsToPersistenceIfNeeded(task);
            if (task.getDisplayArea() != null) {
                task.getDisplayArea().setVivoFreeformMiniWindowMode(task, false);
            }
            VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().unsetIsLandscapeFreeformMode(task);
            ActivityRecord windowTranslucencyChangedActivity = service.mRootWindowContainer.getWindowTranslucencyChangedActivity();
            if (windowTranslucencyChangedActivity != null) {
                if (windowTranslucencyChangedActivity.getTask() != null) {
                    windowTranslucencyChangedActivity.setOccludesParent(false);
                }
                service.mRootWindowContainer.setWindowTranslucencyChangedActivity((ActivityRecord) null);
                service.mRootWindowContainer.setSendProcessChangedForTranslucencyActivity(true);
                service.mWindowManager.setTopFullscreenIsTranslucency(true);
            }
            if (task.getVivoFreeFormTaskStartMode() != -1) {
                task.setVivoFreeFormTaskStartMode(-1);
                task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoFreeformStateManager$$ExternalSyntheticLambda0
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        VivoFreeformStateManager.lambda$resetVivoFreeformTaskStatusIfNeed$0((ActivityRecord) obj);
                    }
                });
            }
            VivoSensorImpl.getInstance(service.mContext).setSmallWindowMode(false);
        }
    }

    static /* synthetic */ void lambda$resetVivoFreeformTaskStatusIfNeed$0(ActivityRecord r) {
        if (r.getVivoFreeFormStartMode() != -1) {
            r.setVivoFreeFormStartMode(-1);
        }
    }

    public void setExitingVivoFreeformIfNeed(ActivityTaskManagerService service, Task task, boolean remove) {
        SurfaceControl.Transaction transaction;
        if (service.mWindowManager.isVivoFreeformFeatureSupport()) {
            if ((task.inVivoFreeformWindowingMode() || !remove) && task.isRootTask()) {
                if (service.mIsOverseas && (transaction = task.getSyncTransaction()) != null && task.getSurfaceControl() != null) {
                    VSlog.d(TAG, "setExitingFreeformStateIfNeed setTrustedOverlay back to false");
                    transaction.setTrustedOverlay(task.getSurfaceControl(), false);
                }
                VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Exit_Key", "setExitingVivoFreeformIfNeed task:" + task + " remove:" + remove);
                if (task.getFreeformPositionForIme() != null) {
                    task.getFreeformPositionForIme().setEmpty();
                }
                task.setFreeformTaskMoveForIme(false);
                service.mWindowManager.setRemovingFreeformTask(true);
                Message msg = service.mWindowManager.getHandler().obtainMessage(104);
                service.mWindowManager.getHandler().sendMessageDelayed(msg, 1000L);
                service.mWindowManager.notifyVivoFreeformRemoved(remove, task.mTaskId);
                VivoFreeformWindowManager.getInstance().removeRotateTempBounds(task);
                logVivoFreeformTaskExit(task, remove);
                service.setCurrentRotationHasResized(false);
                task.setIsMovingToDefaultMiniFreeformRect(false);
                task.mNeedsZBoost = false;
            }
        }
    }

    public void setVivoFreeformStates(WindowManagerService service, Task launchRootTask, int windowingMode, int activityType, int value) {
        if (service.isVivoFreeformFeatureSupport() && windowingMode == 106) {
            if ((activityType == 1 || activityType == 0) && launchRootTask == null) {
                if (VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().isVivoFreeformTasksEmpty()) {
                    try {
                        VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Start_Key", "setVivoFreeformStates first vivofreeform creating, set settings state, register event listener.");
                        service.registerFreeformPointEventListener(service.getDefaultDisplayContentLocked());
                        int currentUserId = service.mAtmService.mAmInternal.getCurrentUserId();
                        Settings.System.putIntForUser(service.mAtmService.mContext.getContentResolver(), "smartmultiwindow_freeform", value, currentUserId);
                        VivoFreeformWindowManager.getInstance().onVivoFreeformSettingsState(value);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                VivoSensorImpl.getInstance(service.mContext).setSmallWindowMode(value == 1);
            }
        }
    }

    public void resetVivoFreeformStates(WindowManagerService service) {
        VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Exit_Key", "resetVivoFreeformStates last vivofreeform exit , reset settings state and unregister event listener");
        service.setPendingLandscapeFreeformMode(false);
        VivoFreeformWindowManager.getInstance().setPendingFreeformMiniWindowMode(false);
        service.unRegisterFreeformPointEventListener(service.getDefaultDisplayContentLocked());
        try {
            int currentUserId = service.mAtmService.mAmInternal.getCurrentUserId();
            Settings.System.putIntForUser(service.mAtmService.mContext.getContentResolver(), "smartmultiwindow_freeform", 0, currentUserId);
            VivoFreeformWindowManager.getInstance().onVivoFreeformSettingsState(0);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void logVivoFreeformTaskEnter(Task task, boolean create) {
        if (create) {
            EventLogTags.writeWmTaskRemoved(task.getRootTaskId(), task.getRootTaskId(), task.getDisplayId(), "vivofreeform task created");
        } else {
            EventLogTags.writeWmTaskRemoved(task.getRootTaskId(), task.getRootTaskId(), task.getDisplayId(), "toggled to vivofreeform task");
        }
    }

    private void logVivoFreeformTaskExit(Task task, boolean remove) {
        if (remove) {
            EventLogTags.writeWmTaskRemoved(task.getRootTaskId(), task.getRootTaskId(), task.getDisplayId(), "vivofreeform task removed");
        } else {
            EventLogTags.writeWmTaskRemoved(task.getRootTaskId(), task.getRootTaskId(), task.getDisplayId(), "vivofreeform task toggled");
        }
    }
}
