package com.android.server.wm;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Point;
import android.graphics.Rect;
import android.provider.Settings;
import com.android.internal.policy.SystemBarUtils;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.smartmultiwindow.IVivoSmartMultiWindowHelper;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeformTaskBoundsUtils {
    public static final int DISPLAY_PRIMARY_ID = 0;
    public static final int DISPLAY_SECONDARY_ID = 1;
    public static final int FREEFORM_LAUNCH_FROM_DEFAULT_SOURCE = 0;
    public static final int FREEFORM_LAUNCH_FROM_GESTURE = 3;
    public static final int FREEFORM_LAUNCH_FROM_MINI_SOURCE = 2;
    public static final int FREEFORM_LAUNCH_FROM_NOTIFICATION = 1;
    private static final String TAG = "VivoFreeformTaskBoundsUtils";

    public static String getPackageNameFromTask(Task task) {
        ComponentName componentName;
        if (task == null) {
            return null;
        }
        ActivityRecord activityRecord = task.getTopNonFinishingActivity();
        if (activityRecord != null) {
            return activityRecord.packageName;
        }
        Intent intent = task.getBaseIntent();
        if (intent == null || (componentName = intent.getComponent()) == null) {
            return null;
        }
        return componentName.getPackageName();
    }

    public static int getCurrentDisplayId(DisplayContent displayContent) {
        if (displayContent != null && VivoFreeformUtils.isFoldDev() && "local:secondary".equals(displayContent.getDisplayInfo().uniqueId)) {
            return 1;
        }
        return 0;
    }

    public static boolean isLandscapeScreen(Task task) {
        int rotation = 0;
        DisplayContent displayContent = task.getDisplayContent();
        if (displayContent != null) {
            rotation = displayContent.getRotation();
        }
        return rotation == 1 || rotation == 3;
    }

    public static void updateRegularFreeformTaskBounds(Task task, Rect bounds, boolean isMinimizing) {
        TaskDisplayArea displayArea = task == null ? null : task.getDisplayArea();
        if (task == null || displayArea == null) {
            VSlog.w(TAG, "updateRegularFreeformTaskBounds: task or displayArea is null, just return.");
            return;
        }
        boolean isLandscape = isLandscapeScreen(task);
        VSlog.d(TAG, "updateRegularFreeformTaskBounds bounds = " + bounds + ", isLandscapeScreen = " + isLandscape + ", isMinimizing = " + isMinimizing + ", task = " + task);
        if (isMinimizing) {
            VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().setFreeformBoundsWhenRegularToMinimized(task, bounds, isLandscape, getCurrentDisplayId(task.getDisplayContent()));
        } else {
            VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().setRegularFreeformBounds(task, bounds, isLandscape);
        }
    }

    public static void updateMiniFreeformTaskBounds(Task task, Rect bounds, boolean isMinimizing) {
        TaskDisplayArea displayArea = task == null ? null : task.getDisplayArea();
        if (task == null || displayArea == null) {
            VSlog.w(TAG, "updateMiniFreeformTaskBounds: task or displayArea is null, just return.");
            return;
        }
        boolean isLandscape = isLandscapeScreen(task);
        VSlog.d(TAG, "updateMiniFreeformTaskBounds bounds = " + bounds + ", isLandscapeScreen = " + isLandscape + ", isMinimizing = " + isMinimizing + ", task = " + task);
        if (isMinimizing) {
            VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().setFreeformBoundsWhenMiniToMinimized(task, bounds, isLandscape, getCurrentDisplayId(task.getDisplayContent()));
            if (VivoFreeformUtils.isFos14()) {
                IVivoSmartMultiWindowHelper.getInstance(displayArea.mWmService.mContext).dismissMiniFreeformGuide();
                return;
            }
            return;
        }
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().setMiniFreeformBounds(task, bounds, isLandscape);
    }

    public static void updateRegularFreeformTaskBoundsWhenToMini(Task task, Rect bounds) {
        TaskDisplayArea displayArea = task == null ? null : task.getDisplayArea();
        if (task == null || displayArea == null) {
            VSlog.w(TAG, "updateRegularFreeformTaskBoundsWhenToMini: task or displayArea is null, just return.");
            return;
        }
        boolean isLandscape = isLandscapeScreen(task);
        if (VivoFreeformUtils.sIsVosProduct) {
            DisplayContent displayContent = displayArea.getDisplayContent();
            boolean isRotating = displayContent != null && (displayContent.isRotationChanging() || displayContent.getAsyncRotationController() != null);
            if (isRotating && !isLandscape) {
                isLandscape = true;
            }
        }
        VSlog.d(TAG, "updateRegularFreeformTaskBoundsWhenToMini: bounds = " + bounds + ", isLandscapeScreen = " + isLandscape + ", task = " + task);
        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().setFreeformBoundsWhenRegularToMini(task, bounds, isLandscape);
    }

    public static Rect getFreeformBoundsWhenMiniToRegular(Task task) {
        TaskDisplayArea displayArea = task == null ? null : task.getDisplayArea();
        if (task == null || displayArea == null) {
            VSlog.w(TAG, "getFreeformBoundsWhenMiniToRegular: task or displayArea is null, just return.");
            return new Rect();
        }
        boolean isLandscape = isLandscapeScreen(task);
        Rect bounds = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getFreeformBoundsWhenMiniToRegular(task, isLandscape);
        VSlog.d(TAG, "getFreeformBoundsWhenMiniToRegular: bounds = " + bounds + ", isLandscapeScreen = " + isLandscape + ", task = " + task);
        bounds.set(adjustFreeformBoundsWhenUnMinimized(task, bounds, "miniToRegular"));
        return bounds;
    }

    public static Rect getFreeformBoundsWhenUnMinimized(Task task, boolean isForceToRegular) {
        TaskDisplayArea displayArea = task == null ? null : task.getDisplayArea();
        if (task == null || displayArea == null) {
            VSlog.w(TAG, "getFreeformBoundsWhenUnMinimized: task or displayArea is null, just return.");
            return new Rect();
        }
        boolean isLandscape = isLandscapeScreen(task);
        int displayId = getCurrentDisplayId(task.getDisplayContent());
        Rect bounds = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getFreeformBoundsWhenUnMinimize(task, isLandscape, displayId, isForceToRegular);
        VSlog.d(TAG, "getFreeformBoundsWhenUnMinimized: bounds = " + bounds + ", isLandscapeScreen = " + isLandscape + ", displayId = " + displayId + ", isForceToRegular = " + isForceToRegular + ", task = " + task);
        VSlog.d(TAG, task.getDisplayContent().getDisplayInfo().uniqueId);
        if (bounds != null) {
            bounds.set(adjustFreeformBoundsWhenUnMinimized(task, bounds, "unMinimize"));
        }
        return bounds;
    }

    public static Rect adjustFreeformBoundsWhenStart(WindowManagerService wmService, Rect originBounds) {
        DisplayContent displayContent = wmService.getDefaultDisplayContentLocked();
        TaskDisplayArea taskDisplayArea = displayContent != null ? displayContent.getDefaultTaskDisplayArea() : null;
        if (taskDisplayArea == null) {
            return originBounds;
        }
        return adjustFreeformBoundsWhenUnMinimized(taskDisplayArea.getTopVivoFreeformRootTask(), originBounds, "newStart");
    }

    public static boolean isStatusBarVisible(Context ctx) {
        return Settings.System.getInt(ctx.getContentResolver(), "vivo_fullscreen_flag", 0) == 0;
    }

    public static Rect adjustFreeformBoundsWhenUnMinimized(Task task, Rect originBounds, String way) throws Resources.NotFoundException {
        float f;
        TaskDisplayArea displayArea;
        int yOffset;
        if (task == null || task.getDisplayArea() == null || originBounds == null || way == null) {
            return originBounds;
        }
        TaskDisplayArea displayArea2 = task.getDisplayArea();
        int statusBarHeight = SystemBarUtils.getStatusBarHeight(displayArea2.mWmService.mContext);
        if (originBounds.top < statusBarHeight && isStatusBarVisible(displayArea2.mWmService.mContext)) {
            originBounds.offsetTo(originBounds.left, statusBarHeight);
            VSlog.d(TAG, "adjustFreeformBoundsWhenUnMinimized avoid navigationBar: " + statusBarHeight + ", offsetTo: " + originBounds);
        }
        if (!VivoFreeformUtils.sIsPadDevice && (!VivoFreeformUtils.isFoldDev() || task.getDisplayContent() == null || task.getDisplayContent().getDisplayInfo() == null || "local:secondary".equals(task.getDisplayContent().getDisplayInfo().uniqueId))) {
            return originBounds;
        }
        Rect outBounds = new Rect(originBounds);
        Point displaySize = new Point();
        displayArea2.mWmService.getBaseDisplaySize(getCurrentDisplayId(task.getDisplayContent()), displaySize);
        Rect topBounds = null;
        Task topFreeformTask = null;
        List<Task> visibleFreeformTasks = displayArea2.getVisibleFreeformTasks();
        if (visibleFreeformTasks.size() == 0) {
            return originBounds;
        }
        boolean isGameFreeformStarted = isGameFreeform(task);
        for (int i = visibleFreeformTasks.size() - 1; i >= 0; i--) {
            Task tempTask = visibleFreeformTasks.get(i);
            if ((!tempTask.equals(task) || "newStart".equals(way)) && (!isGameFreeformStarted || !isGameFreeform(tempTask))) {
                Task topFreeformTask2 = visibleFreeformTasks.get(i);
                topFreeformTask = topFreeformTask2;
                break;
            }
        }
        VSlog.d(TAG, "adjustCurrentVisibleFreeformWhenUnMinimized topFreeformTask: " + topFreeformTask + ", task: " + task);
        if (topFreeformTask != null && topFreeformTask.isVisible()) {
            topBounds = displayArea2.getVivoFreeformTaskDisplayBounds(topFreeformTask);
        }
        if (topFreeformTask == null || topBounds == null || !originBounds.intersect(outBounds)) {
            return originBounds;
        }
        Rect interRect = new Rect();
        interRect.setIntersect(originBounds, topBounds);
        boolean isMiniFreeform = topFreeformTask.isVivoFreeformMiniWindowMode();
        boolean isLandscape = topBounds.width() > topBounds.height();
        int topWidth = topBounds.width();
        int topHeight = topBounds.height();
        float f2 = 0.9f;
        if (isMiniFreeform) {
            f = isLandscape ? 0.667f : 0.333f;
        } else {
            f = isLandscape ? 0.9f : 0.833f;
        }
        float overlapRatioHor = f;
        if (isMiniFreeform) {
            f2 = 0.5f;
        } else if (isLandscape) {
            f2 = 0.833f;
        }
        float overlapRatioPor = f2;
        int maxOverlapWidth = (int) ((topWidth * overlapRatioHor) + 0.5f);
        int maxOverlapHeight = (int) ((topHeight * overlapRatioPor) + 0.5f);
        int adjustWidth = topWidth - maxOverlapWidth;
        int topWidth2 = topHeight - maxOverlapHeight;
        VSlog.d(TAG, "adjustCurrentVisibleFreeformWhenUnMinimized displaySize: " + displaySize + ", originBounds = " + originBounds + " topFreeformTask: " + topFreeformTask + ", topBounds: " + topBounds + ", interRect: " + interRect + ", isMiniFreeform: " + isMiniFreeform + ", isLandscape: " + isLandscape + ", overlapRatioHor: " + overlapRatioHor + ", overlapRatioPor: " + overlapRatioPor + " maxOverlapWidth: " + maxOverlapWidth + ", maxOverlapHeight: " + maxOverlapHeight);
        if (interRect.width() <= maxOverlapWidth && interRect.height() <= maxOverlapHeight) {
            VSlog.d(TAG, "adjustCurrentVisibleFreeformWhenUnMinimized no need adjust interRect : " + interRect);
            return originBounds;
        }
        boolean isNeedLeftOffset = topBounds.left + (topBounds.width() / 2) >= displaySize.x / 2;
        int xOffset = 0;
        if (interRect.width() > maxOverlapWidth) {
            xOffset = isNeedLeftOffset ? (topBounds.right - adjustWidth) - originBounds.right : (topBounds.left + adjustWidth) - originBounds.left;
        }
        if ("regularToMini".equals(way) || (isMiniFreeform && task.isVivoFreeformMiniWindowMode() && !"miniToRegular".equals(way))) {
            VSlog.d(TAG, "adjustCurrentVisibleFreeformWhenUnMinimized no need adjust way: " + way);
            xOffset = 0;
        }
        if (Math.abs(originBounds.top - topBounds.top) >= topWidth2 || Math.abs(originBounds.bottom - topBounds.bottom) >= topWidth2 || interRect.height() <= maxOverlapHeight) {
            displayArea = displayArea2;
            yOffset = 0;
            outBounds.offset(xOffset, yOffset);
            VSlog.d(TAG, "adjustCurrentVisibleFreeformWhenUnMinimized originBounds: " + originBounds + ", outBounds: " + outBounds + ", xOffset: " + xOffset + ", yOffset: " + yOffset);
            return outBounds;
        }
        if (!isMiniFreeform || !task.isVivoFreeformMiniWindowMode() || "newStart".equals(way)) {
            displayArea = displayArea2;
            int yOffset2 = (topBounds.top + topWidth2) - originBounds.top;
            int navigationHeight = getNavigationBarHeight(displayArea.mWmService.mContext);
            if ((displaySize.y - originBounds.bottom) - yOffset2 >= navigationHeight) {
                yOffset = yOffset2;
            } else {
                VSlog.d(TAG, "adjustCurrentVisibleFreeformWhenUnMinimized need avoid navigation bar : " + navigationHeight);
                int yOffset3 = (topBounds.bottom - topWidth2) - originBounds.bottom;
                if (originBounds.top + yOffset3 >= SystemBarUtils.getStatusBarHeight(displayArea.mWmService.mContext)) {
                    yOffset = yOffset3;
                } else {
                    VSlog.d(TAG, "space not enough, not offset");
                    yOffset = 0;
                }
            }
        } else {
            displayArea = displayArea2;
            int adjustHeight = displayArea.mWmService.mContext.getResources().getDimensionPixelSize(51118257);
            int yOffset4 = (topBounds.top - adjustHeight) - originBounds.bottom;
            if (originBounds.top + yOffset4 < SystemBarUtils.getStatusBarHeight(displayArea.mWmService.mContext)) {
                int yOffset5 = (topBounds.bottom + adjustHeight) - originBounds.top;
                yOffset = yOffset5;
            } else {
                yOffset = yOffset4;
            }
        }
        outBounds.offset(xOffset, yOffset);
        VSlog.d(TAG, "adjustCurrentVisibleFreeformWhenUnMinimized originBounds: " + originBounds + ", outBounds: " + outBounds + ", xOffset: " + xOffset + ", yOffset: " + yOffset);
        return outBounds;
    }

    public static boolean isGameFreeform(Task task) {
        List<String> gameList;
        if (task == null || task.getDisplayArea() == null || (gameList = task.getDisplayArea().mWmService.mAtmService.getFreeformGameApp()) == null || task.getBasePackageName() == null) {
            return false;
        }
        return gameList.contains(task.getBasePackageName());
    }

    public static int getNavigationBarHeight(Context context) {
        int resourceId;
        if (Settings.Secure.getInt(context.getContentResolver(), "navigation_gesture_on", 0) != 0 || (resourceId = context.getResources().getIdentifier("navigation_bar_height", "dimen", VivoPermissionUtils.OS_PKG)) <= 0) {
            return 0;
        }
        return context.getResources().getDimensionPixelSize(resourceId);
    }
}
