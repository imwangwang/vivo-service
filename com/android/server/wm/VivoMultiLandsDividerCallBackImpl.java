package com.android.server.wm;

import android.graphics.Rect;
import android.provider.Settings;
import com.android.server.LocalServices;
import com.android.server.inputmethod.InputMethodManagerInternal;
import com.vivo.multilands.ui.IDividerCallBack;

/* loaded from: classes.dex */
public class VivoMultiLandsDividerCallBackImpl implements IDividerCallBack {
    private final Task mTask;

    public VivoMultiLandsDividerCallBackImpl(Task task) {
        this.mTask = task;
    }

    public void setBubbleTipAttachedTask(boolean isAttached) {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            service.getUI().setBubbleTipAttachedTask(isAttached ? getBubbleTipAttachedTaskInfo(this.mTask) : null);
        }
    }

    private String getBubbleTipAttachedTaskInfo(Task task) {
        if (task == null) {
            return null;
        }
        return task.mTaskId + VivoWmsFoldUiUtil.COLON_SEPARATOR + task.mUserId + VivoWmsFoldUiUtil.COLON_SEPARATOR + this.mTask.getDisplayId();
    }

    public void setMlandsAssoState(int state) {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            service.setMlandsAssoState(this.mTask.mTaskId, state);
        }
    }

    public void showAssoTip(int state) {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            service.getUI().showAssoTip(state);
        }
    }

    public void resetTaskToFullScreenByDrag(boolean isPrimaryMax) {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            service.getModeSwitcher().resetTaskToFullScreenByDrag(this.mTask, isPrimaryMax);
        }
    }

    public void changeTaskDragFullSide(boolean isPrimaryMax, String floatingKey) {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            service.getModeSwitcher().changeTaskDragFullSide(this.mTask, isPrimaryMax, service.getConfig().getFloatingManager().getConfig(floatingKey));
        }
    }

    public void backToMultiLandsFromDragFull(int dividerMiddleX, boolean fromClickFloatBtn) throws Throwable {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            if (fromClickFloatBtn) {
                service.getModeSwitcher().resizeToMultiLandsByClick(this.mTask, dividerMiddleX);
            } else {
                service.getModeSwitcher().resizeToMultiLandsByDrag(this.mTask, dividerMiddleX, false);
            }
        }
    }

    public void resizeMagicWindowBounds(Rect leftBounds, Rect rightBounds) {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            service.resizeMagicWindowBounds(this.mTask, leftBounds, rightBounds);
        }
    }

    public void hideSoftInputMethod() {
        InputMethodManagerInternal inputMethodManagerInternal = (InputMethodManagerInternal) LocalServices.getService(InputMethodManagerInternal.class);
        if (inputMethodManagerInternal != null) {
            inputMethodManagerInternal.hideAllInputMethods(4, 0);
        }
    }

    public void updateAppAllBoundsConfigByPos(int dividerMiddleX) {
        if (this.mTask.getMultiLandsBoundsProvider() != null) {
            this.mTask.getMultiLandsBoundsProvider().updateRatioByPos(dividerMiddleX);
        }
    }

    public void recordTipCount(String key, int count) {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            Settings.Global.putInt(service.getDividerContext().getContentResolver(), key, count);
        }
    }

    public void setFocusTask() {
        this.mTask.mAtmService.setFocusedTask(this.mTask.mTaskId);
    }
}
