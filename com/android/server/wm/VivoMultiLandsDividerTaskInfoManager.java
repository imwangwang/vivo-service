package com.android.server.wm;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Looper;
import android.provider.Settings;
import com.android.server.UiThread;
import com.vivo.multilands.ui.AppFullscreenFloatingConfig;
import com.vivo.multilands.ui.DividerConfiguration;
import com.vivo.multilands.ui.DividerTaskInfoManager;
import java.util.List;
import java.util.function.Predicate;

/* loaded from: classes.dex */
public class VivoMultiLandsDividerTaskInfoManager extends DividerTaskInfoManager {
    private final Task mTask;

    public VivoMultiLandsDividerTaskInfoManager(Task task) {
        this.mTask = task;
    }

    public DividerConfiguration getNewDividerConfiguration(String floatingKey) {
        boolean zIsNightModeActive;
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service == null || !service.isPackageEnableMultiLands(service.getRealPkgName(this.mTask))) {
            return null;
        }
        int navPos = service.isNavigationBarVisible(this.mTask.getDisplayId()) ? service.getNavigationBarPos(this.mTask.getDisplayId()) : -1;
        int leftNavMargin = service.getLeftNavMargin(navPos);
        ActivityRecord topActivity = this.mTask.getTopActivity(false, true);
        String packageName = service.getPackageName(topActivity);
        if (topActivity == null) {
            zIsNightModeActive = this.mTask.getConfiguration().isNightModeActive();
        } else {
            zIsNightModeActive = service.isNightMode(topActivity);
        }
        boolean isNightMode = zIsNightModeActive;
        int dragMiddlePadding = service.getConfig().getDragMiddlePadding();
        int leftPadding = service.getConfig().getLeftPadding();
        int rightPadding = service.getConfig().getRightPadding();
        int navOccupyColor = service.getUI().getMlDividerNavOccupyColor(packageName, isNightMode);
        return new DividerConfiguration(floatingKey, packageName, service.getMultiLandsTaskScene(this.mTask), getSplitTaskPosition(), getOrientation(), isNightMode, this.mTask.getBounds(), getLeftBounds(), this.mTask.mUserId, service.mDisplayName, !service.isUnAssociation(topActivity), this.mTask.isSupportRemoveMlandsAsso(), this.mTask.getDisplayId(), service.getConfig().isDraggable(packageName), leftNavMargin, service.isRtl(), service.getConfig().isSupportDragToFullscreen(packageName), this.mTask.mTaskId, this.mTask.getSurfaceControl(), service.getNavHeight(), service.getNavigationBarPos(this.mTask.getDisplayId()), service.isNavigationBarVisible(this.mTask.getDisplayId()), dragMiddlePadding, leftPadding, rightPadding, navOccupyColor, this.mTask.isVisible());
    }

    private DividerConfiguration.SplitTaskPosition getSplitTaskPosition() {
        if (this.mTask.mAtmService.getVivoSplitScreenManager() == null) {
            return DividerConfiguration.SplitTaskPosition.POS_DEFAULT;
        }
        int dockSide = this.mTask.mAtmService.getVivoSplitScreenManager().getDockSide(this.mTask);
        if (dockSide == 2) {
            return DividerConfiguration.SplitTaskPosition.POS_TOP;
        }
        if (dockSide == 4) {
            return DividerConfiguration.SplitTaskPosition.POS_BOTTOM;
        }
        return DividerConfiguration.SplitTaskPosition.POS_DEFAULT;
    }

    private int getOrientation() {
        if (this.mTask.getDisplayId() >= 90000) {
            return 2;
        }
        return this.mTask.mAtmService.getGlobalConfiguration().orientation;
    }

    public Looper getHandlerLooper() {
        return UiThread.get().getLooper();
    }

    public Rect getLeftBounds() {
        Task task;
        int i;
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            if (service.isRtl()) {
                task = this.mTask;
                i = 2;
            } else {
                task = this.mTask;
                i = 1;
            }
            return service.getBounds(task, i);
        }
        return new Rect();
    }

    public boolean isAnyArInTransition() {
        return this.mTask.forAllActivities(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsDividerTaskInfoManager$$ExternalSyntheticLambda0
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return ((ActivityRecord) obj).inTransition();
            }
        });
    }

    public Bitmap[] getMultiLandsScreenshots(float scale) {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            return service.getUI().getMultiLandsScreenshots(this.mTask, this.mTask.getDisplayId(), service.getNavHeight(), scale);
        }
        return new Bitmap[2];
    }

    public Bitmap getDragFullScreenshots(float scale) {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            return service.getUI().getDragFullScreenshots(this.mTask, this.mTask.getDisplayId(), service.getNavHeight(), scale);
        }
        return null;
    }

    public boolean isBubbleTipAttached() {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            return service.getUI().isBubbleTipAttached();
        }
        return false;
    }

    public boolean isTaskShowingBubbleTip() {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            return service.getUI().isTaskShowingBubbleTip(getBubbleTipAttachedTaskInfo(this.mTask));
        }
        return false;
    }

    private String getBubbleTipAttachedTaskInfo(Task task) {
        if (task == null) {
            return null;
        }
        return task.mTaskId + VivoWmsFoldUiUtil.COLON_SEPARATOR + task.mUserId + VivoWmsFoldUiUtil.COLON_SEPARATOR + this.mTask.getDisplayId();
    }

    public boolean shouldForceInVisible() {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            return service.shouldForceDividerInVisible(this.mTask);
        }
        return false;
    }

    public AppFullscreenFloatingConfig getCurrentFloatingConfig(String floatingKey) {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            return service.getConfig().getFloatingManager().getConfig(floatingKey);
        }
        return null;
    }

    public List<Rect> getFreeDragBoundsByPos(int dividerMiddleX) {
        if (this.mTask.getMultiLandsBoundsProvider() != null) {
            return this.mTask.getMultiLandsBoundsProvider().getFreeDragBoundsByPos(dividerMiddleX);
        }
        return null;
    }

    public Rect getPositionBounds(int position) {
        if (this.mTask.getMultiLandsBoundsProvider() != null) {
            return this.mTask.getMultiLandsBoundsProvider().getBounds(position);
        }
        return new Rect();
    }

    public int[] getTipCount(List<String> keyList) {
        int[] results = new int[2];
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayId());
        if (service != null) {
            for (int i = 0; i < keyList.size(); i++) {
                results[i] = Settings.Global.getInt(service.getDividerContext().getContentResolver(), keyList.get(i), 0);
            }
        }
        return results;
    }
}
