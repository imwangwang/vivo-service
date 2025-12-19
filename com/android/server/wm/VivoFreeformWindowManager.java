package com.android.server.wm;

import android.app.ActivityOptions;
import android.app.ActivityTaskManager;
import android.app.WindowConfiguration;
import android.content.ComponentName;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Point;
import android.graphics.Rect;
import android.os.Binder;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.IBinder;
import android.os.Parcelable;
import android.os.RemoteCallbackList;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.Pair;
import android.util.VivoFreeformUtil;
import android.view.IVivoFreeformSettingsStateCallback;
import android.view.InputWindowHandle;
import android.view.InsetsState;
import android.view.MotionEvent;
import android.view.SurfaceControl;
import android.view.WindowInsets;
import android.window.RemoteTransition;
import android.window.TransitionRequestInfo;
import android.window.WindowContainerToken;
import com.android.server.LocalServices;
import com.android.server.inputmethod.InputMethodManagerInternal;
import com.android.server.wm.SurfaceAnimator;
import com.android.server.wm.Transition;
import com.android.server.wm.TransitionController;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;
import vivo.app.vivofreeform.IVivoFreeformCallback;
import vivo.app.vivofreeform.VivoFreeFormMinimizeAnimInfo;
import vivo.app.vivofreeform.VivoFreeformDebugConfig;
import vivo.app.vivofreeform.VivoFreeformTaskInfo;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeformWindowManager {
    public static final int STATE_IDLE = 0;
    public static final int STATE_LANDSCAPE_MINI = 3;
    public static final int STATE_LANDSCAPE_REGULAR = 1;
    public static final int STATE_PORTRAIT_MINI = 4;
    public static final int STATE_PORTRAIT_REGULAR = 2;
    private static final String TAG = "VivoFreeformWindowManager";
    private boolean enteringFreeform;
    private boolean isAdjustedForLeftNavBar;
    private boolean isFreeformExitToTop;
    private boolean isFreeformMiniStateChanged;
    private boolean isFreeformResizing;
    private boolean isMovingFreeformTaskToSecondDisplay;
    private boolean isResizingTask;
    private boolean isVivoFreeformListValid;
    private ArrayList<String> mForceFullScreenActivityListFreeform;
    private boolean mFreeformDragResizeGuideIsShown;
    private VivoFreeformGesturesPointerEventListener mGesturesPointerEventListener;
    private Task mGuideTask;
    private boolean mIsDirectFreeformFinishingResizing;
    private boolean mIsDoubleTapFreeformToFullScreen;
    private boolean mIsDuringFreeformExitToFullScreen;
    private boolean mIsShowingFreeformCornerResizeGuide;
    private boolean mIsShowingFreeformIndicatorMoveGuide;
    private boolean mIsShowingFreeformSideResizeGuide;
    private boolean mIsShowingFreeformUpSlideCloseGuide;
    private float mLastPendingFreeformScale;
    private final Object mLock;
    private Rect mPendingBounds;
    private boolean mPendingFreeformMiniWindowMode;
    private float mPendingFreeformScale;
    private boolean mPendingLandscapeFreeformMode;
    private Runnable mShowResizeGuideRunnable;
    private WindowState mShowingFreeformGuideMainWindow;
    private Task mShowingFreeformGuideTask;
    private boolean mStartingRecent;
    private boolean mStartingRecentBreakAdjust;
    private Runnable mStopFreezingRunnable;
    private VivoFreeformTaskBoundsHelper mTaskBoundsHelper;
    private boolean mTopFullscreenIsTranslucency;
    private VivoFreeFormMinimizeAnimHelper mVivoFreeFormMinimizeAnimHelper;
    private final RemoteCallbackList<IVivoFreeformCallback> mVivoFreeformCallbacks;
    private final RemoteCallbackList<IVivoFreeformSettingsStateCallback> mVivoFreeformSettingsStateCallbacks;
    private VivoFreeformTaskController mVivoFreeformTaskController;
    private WindowManagerService mWmService;
    private boolean removingFreeform;
    private boolean settingFreeformTaskFocused;

    private VivoFreeformWindowManager() {
        this.removingFreeform = false;
        this.enteringFreeform = false;
        this.isFreeformResizing = false;
        this.isResizingTask = false;
        this.isFreeformExitToTop = false;
        this.mIsDirectFreeformFinishingResizing = false;
        this.mStartingRecent = false;
        this.mStartingRecentBreakAdjust = false;
        this.mTopFullscreenIsTranslucency = false;
        this.mForceFullScreenActivityListFreeform = new ArrayList<>();
        this.isVivoFreeformListValid = true;
        this.settingFreeformTaskFocused = false;
        this.isAdjustedForLeftNavBar = false;
        this.isMovingFreeformTaskToSecondDisplay = false;
        this.isFreeformMiniStateChanged = false;
        this.mPendingFreeformScale = 1.0f;
        this.mLastPendingFreeformScale = 1.0f;
        this.mPendingLandscapeFreeformMode = false;
        this.mIsDoubleTapFreeformToFullScreen = false;
        this.mLock = new Object();
        this.mVivoFreeformSettingsStateCallbacks = new RemoteCallbackList<>();
        this.mPendingBounds = new Rect();
        this.mStopFreezingRunnable = new Runnable() { // from class: com.android.server.wm.VivoFreeformWindowManager.2
            @Override // java.lang.Runnable
            public void run() {
                VivoFreeformWindowManager.this.mWmService.stopFreezingScreen();
            }
        };
        this.mFreeformDragResizeGuideIsShown = false;
        this.mPendingFreeformMiniWindowMode = false;
        this.mIsDuringFreeformExitToFullScreen = false;
        this.mIsShowingFreeformCornerResizeGuide = false;
        this.mIsShowingFreeformSideResizeGuide = false;
        this.mIsShowingFreeformIndicatorMoveGuide = false;
        this.mShowingFreeformGuideMainWindow = null;
        this.mShowingFreeformGuideTask = null;
        this.mIsShowingFreeformUpSlideCloseGuide = false;
        this.mShowResizeGuideRunnable = new AnonymousClass4();
        this.mVivoFreeformCallbacks = new RemoteCallbackList<IVivoFreeformCallback>() { // from class: com.android.server.wm.VivoFreeformWindowManager.1
            @Override // android.os.RemoteCallbackList
            public void onCallbackDied(IVivoFreeformCallback callback, Object cookie) {
                super.onCallbackDied((AnonymousClass1) callback, cookie);
                if ("com.vivo.smartmultiwindow".equals(cookie)) {
                    VSlog.d(VivoFreeformWindowManager.TAG, "smart multi-window module is dead.");
                    VivoFreeformWindowManager.this.resetVivoFreeFormMinimizeStatus();
                }
            }
        };
    }

    private static class VivoFreeformWindowManagerHolder {
        private static final VivoFreeformWindowManager sVivoFreeformWindowManager = new VivoFreeformWindowManager();

        private VivoFreeformWindowManagerHolder() {
        }
    }

    public static VivoFreeformWindowManager getInstance() {
        return VivoFreeformWindowManagerHolder.sVivoFreeformWindowManager;
    }

    void init(WindowManagerService wm) {
        this.mWmService = wm;
        this.mVivoFreeFormMinimizeAnimHelper = new VivoFreeFormMinimizeAnimHelper(this, this.mWmService);
        this.mVivoFreeformTaskController = new VivoFreeformTaskController(this.mWmService, this);
    }

    public void systemReady() {
        this.mGesturesPointerEventListener = new VivoFreeformGesturesPointerEventListener(this.mWmService);
        this.mTaskBoundsHelper = new VivoFreeformTaskBoundsHelper(this.mWmService, this.mGesturesPointerEventListener.helper);
        registerConfigurationChangeListener();
        this.mVivoFreeformTaskController.systemReady();
    }

    public boolean isRemovingFreeform() {
        return this.removingFreeform;
    }

    public void setRemovingFreeform(boolean removingFreeform) {
        this.removingFreeform = removingFreeform;
    }

    public boolean isEnteringFreeform() {
        return this.enteringFreeform;
    }

    public void setEnteringFreeform(boolean enteringFreeform) {
        this.enteringFreeform = enteringFreeform;
    }

    public boolean isResizingTask() {
        return this.isResizingTask;
    }

    public void setResizingTask(boolean resizingTask) {
        this.isResizingTask = resizingTask;
    }

    public boolean isDirectFreeformFinishingResizing() {
        return this.mIsDirectFreeformFinishingResizing;
    }

    public void setIsDirectFreeformFinishingResizing(boolean isDirectFreeformFinishingResizing) {
        this.mIsDirectFreeformFinishingResizing = isDirectFreeformFinishingResizing;
    }

    public boolean isStartingRecent() {
        return this.mStartingRecent;
    }

    public void setStartingRecent(boolean startingRecent) {
        this.mStartingRecent = startingRecent;
    }

    public boolean isStartingRecentBreakAdjust() {
        return this.mStartingRecentBreakAdjust;
    }

    public void setStartingRecentBreakAdjust(boolean startingRecentBreakAdjust) {
        this.mStartingRecentBreakAdjust = startingRecentBreakAdjust;
    }

    public boolean isSettingFreeformTaskFocused() {
        return this.settingFreeformTaskFocused;
    }

    public void setSettingFreeformTaskFocused(boolean settingFreeformTaskFocused) {
        this.settingFreeformTaskFocused = settingFreeformTaskFocused;
    }

    void updateFreeformForceList(ArrayList<String> forceFullScreenActivitylist) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mForceFullScreenActivityListFreeform = forceFullScreenActivitylist;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void setVivoFreeformWhiteListSwitchValue(boolean switchValue) {
        this.isVivoFreeformListValid = switchValue;
    }

    public boolean isVivoFreeformFeatureSupport() {
        return VivoFreeformMultiWindowConfig.IS_VIVO_FREEFORM_SUPPORT;
    }

    public boolean isVivoFreeformValid() {
        return VivoFreeformMultiWindowConfig.IS_VIVO_FREEFORM_SUPPORT;
    }

    public boolean isInVivoFreeform() {
        return this.mWmService.mRoot.hasVivoFreeformTask();
    }

    Rect getCurFocusWindowVisibleFrame() {
        int navHeight;
        ActivityRecord focusedApp = this.mWmService.mRoot.getTopFocusedApp();
        if (focusedApp == null || focusedApp.findMainWindow() == null || focusedApp.getTask() == null) {
            VSlog.e(TAG, "getCurFocusWindowVisibleFrame mCurrentFocus is null");
            return null;
        }
        focusedApp.getTask().getTopFullscreenActivity();
        WindowState topFullscreenOpaqueWindow = null;
        if (focusedApp.getTask().inVivoFreeformWindowingMode() && 0 != 0) {
            this.isAdjustedForLeftNavBar = false;
            Rect frame = new Rect();
            DisplayContent dc = this.mWmService.mRoot.getTopFocusedDisplayContent();
            InsetsState state = dc.getInsetsStateController().getRawInsetsState();
            topFullscreenOpaqueWindow.getVisibleBounds(frame);
            Rect content = topFullscreenOpaqueWindow.mTmpRect;
            content.inset(state.calculateInsets(content, WindowInsets.Type.systemBars() | WindowInsets.Type.ime(), false));
            int rotation = dc.getRotation();
            DisplayPolicy dp = dc.getDisplayPolicy();
            WindowState navigationBar = dp.getNavigationBar();
            if (rotation == 3 && navigationBar != null && navigationBar.isVisible() && dp.mNavigationBarPosition == 1 && content.left == (navHeight = navigationBar.getAttrs().height)) {
                frame.set(frame.left - navHeight, frame.top, frame.right - navHeight, frame.bottom);
                this.isAdjustedForLeftNavBar = true;
            }
            return frame;
        }
        return null;
    }

    public void scaleToDisplayBounds(Rect frame, Task task) {
        float scale;
        if (task == null) {
            scale = getPendingFreeformScale();
        } else {
            scale = task.getDisplayArea() != null ? task.getDisplayArea().getVivoFreeformTaskScale(task) : getPendingFreeformScale();
        }
        VivoFreeformUtils.scaleToDisplayBounds(frame, scale);
    }

    public void scaleToTaskBounds(Rect frame, Task task) {
        float scale;
        if (task == null) {
            scale = getPendingFreeformScale();
        } else {
            scale = task.getDisplayArea() != null ? task.getDisplayArea().getVivoFreeformTaskScale(task) : getPendingFreeformScale();
        }
        VivoFreeformUtils.scaleToTaskBounds(frame, scale);
    }

    boolean getIsAdjustedForLeftNavBar() {
        return this.isAdjustedForLeftNavBar;
    }

    public boolean isNavigationbarVisible() {
        DisplayContent focusedDisplayContent = this.mWmService.mRoot.getTopFocusedDisplayContent();
        DisplayPolicy displayPolicy = null;
        if (focusedDisplayContent != null) {
            displayPolicy = focusedDisplayContent.getDisplayPolicy();
        }
        return (displayPolicy == null || displayPolicy.getNavigationBar() == null || !displayPolicy.getNavigationBar().isVisible()) ? false : true;
    }

    public void updateFreeformTaskSnapshot(Task freeformTaskRecord) {
    }

    public int getPortraitLimitedTop() {
        DisplayContent dc = this.mWmService.getDefaultDisplayContentLocked();
        InsetsState state = dc.getInsetsStateController().getRawInsetsState();
        Rect content = new Rect();
        content.set(state.getDisplayFrame());
        content.inset(state.calculateInsets(content, WindowInsets.Type.systemBars() | WindowInsets.Type.ime(), false));
        DisplayMetrics displayMetrics = dc.getDisplayMetrics();
        int minVisibleHeight = WindowManagerService.dipToPixel(50, displayMetrics);
        return content.bottom - minVisibleHeight;
    }

    public int getLandLimitedLeft(int rotation) {
        DisplayContent dc = this.mWmService.getDefaultDisplayContentLocked();
        InsetsState state = dc.getInsetsStateController().getRawInsetsState();
        Rect stable = new Rect();
        stable.set(state.getDisplayFrame());
        stable.inset(state.calculateInsets(stable, WindowInsets.Type.systemBars(), true));
        int limitedLeft = stable.right;
        DisplayMetrics displayMetrics = dc.getDisplayMetrics();
        int minVisibleWidth = WindowManagerService.dipToPixel(80, displayMetrics);
        if (rotation == 1) {
            if (this.mWmService.isNavigationBarGestureOff()) {
                return stable.right - minVisibleWidth;
            }
            if (dc.mDisplayFrames.mDisplayCutoutSafe.left != Integer.MIN_VALUE) {
                return (stable.right - dc.mDisplayFrames.mDisplayCutoutSafe.left) - minVisibleWidth;
            }
            return limitedLeft;
        }
        if (rotation == 3) {
            if (this.mWmService.isNavigationBarGestureOff()) {
                return (stable.right - stable.left) - minVisibleWidth;
            }
            if (dc.mDisplayFrames.mDisplayCutoutSafe.right != Integer.MAX_VALUE) {
                return dc.mDisplayFrames.mDisplayCutoutSafe.right - minVisibleWidth;
            }
            return limitedLeft;
        }
        return limitedLeft;
    }

    public boolean isImeTarget(IBinder appToken, DisplayContent displayContent) {
        if (displayContent == null) {
            return false;
        }
        ActivityRecord imeTargetActivity = displayContent.getImeTarget(0) != null ? displayContent.getImeTarget(0).getWindow().getTopMostActivity() : null;
        return (imeTargetActivity == null || imeTargetActivity.appToken == null || imeTargetActivity.appToken != appToken || displayContent.mInputMethodWindow == null || !displayContent.mInputMethodWindow.isVisible()) ? false : true;
    }

    public boolean isNavigationBarGestureOff() {
        try {
            boolean isNavGestureOff = Settings.Secure.getInt(this.mWmService.mContext.getContentResolver(), "navigation_gesture_on") == 0;
            return isNavGestureOff;
        } catch (Exception e) {
            VSlog.w(TAG, "Get navigation bar settings error : SettingNotFoundException");
            return true;
        }
    }

    public boolean isNavigationBarLandRight() {
        try {
            boolean isNavBarLandRight = Settings.Secure.getInt(this.mWmService.mContext.getContentResolver(), "nav_bar_landscape_position") == 1;
            return isNavBarLandRight;
        } catch (Exception e) {
            VSlog.w(TAG, "Get navigation bar position error : SettingNotFoundException");
            return true;
        }
    }

    public void sendResizeFreeformTaskForIme(Rect rect, int taskId) {
        VSlog.d(TAG, "sendResizeFreeformTaskForIme taskId:" + taskId + " rect:" + rect);
        this.mWmService.getHandler().obtainMessage(105, taskId, 1, rect).sendToTarget();
    }

    public void setFreeformRotateWhenResize() {
        Settings.System.putIntForUser(this.mWmService.mContext.getContentResolver(), "freeform_rotate_when_resize", 1, this.mWmService.mCurrentUserId);
    }

    public void setFreeformAdjustForImeWhenResize() {
        Settings.System.putIntForUser(this.mWmService.mContext.getContentResolver(), "freeform_adjustforime_when_resize", 1, this.mWmService.mCurrentUserId);
    }

    void setFreeformMovedToSecondDisplay() {
        this.isMovingFreeformTaskToSecondDisplay = true;
        Settings.System.putIntForUser(this.mWmService.mContext.getContentResolver(), "freeform_moved_to_second_display", 1, this.mWmService.mCurrentUserId);
    }

    void setTaskUnderFreeformFocusedIfNeeded() {
        DisplayContent dc = this.mWmService.mRoot.getTopFocusedDisplayContent();
        WindowState focusWin = this.mWmService.mRoot.getTopFocusedDisplayContent().mCurrentFocus;
        if (dc != null && focusWin != null && focusWin.inVivoFreeformWindowingMode() && focusWin.isVisibleNow()) {
            Task topFullcreenTask = dc.getRootTask(1, 0);
            Task topFullscreenTask = topFullcreenTask != null ? topFullcreenTask.getTopMostTask() : null;
            if (topFullscreenTask != null && topFullscreenTask.isFocusableAndVisible()) {
                try {
                    this.mWmService.mAtmService.setFocusedRootTask(topFullscreenTask.mTaskId);
                } catch (Exception e) {
                }
            }
        }
    }

    public boolean isScreenRotating(DisplayContent displayContent) {
        ScreenRotationAnimation screenRotationAnimation = displayContent != null ? displayContent.getRotationAnimation() : null;
        return screenRotationAnimation != null && screenRotationAnimation.isAnimating();
    }

    public boolean isFreeformResizing() {
        return this.isFreeformResizing;
    }

    public void setFreeformResizing(boolean resize) {
        this.isFreeformResizing = resize;
    }

    public void freezingMultiWindow(int during) {
        this.mWmService.startFreezingScreen(0, 0);
        this.mWmService.mH.postDelayed(this.mStopFreezingRunnable, SystemProperties.getInt("persist.debug.freeze.timeout", during));
    }

    public int getSensorOrientation(int displayId) {
        DisplayContent displayContent = this.mWmService.mRoot.getDisplayContent(displayId);
        DisplayRotation displayRotation = null;
        if (displayContent != null) {
            displayRotation = displayContent.getDisplayRotation();
        }
        if (displayRotation != null) {
            return displayRotation.getSensorOrientation();
        }
        return this.mWmService.getDefaultDisplayContentLocked().getDisplayRotation().getSensorOrientation();
    }

    public void getCurLogicalDisplayRect(Rect out, int displayId) {
        DisplayContent displayContent = this.mWmService.mRoot.getDisplayContent(displayId);
        if (displayContent != null) {
            displayContent.getBounds(out);
        }
    }

    public boolean isTopFullscreenIsTranslucency() {
        return this.mTopFullscreenIsTranslucency;
    }

    public void setTopFullscreenIsTranslucency(boolean topFullscreenIsTranslucency) {
        this.mTopFullscreenIsTranslucency = topFullscreenIsTranslucency;
    }

    public void setIsFreeformExitToTop(boolean toTop) {
        this.isFreeformExitToTop = toTop;
    }

    public boolean ignoreStopFreezingWhenHaveChangingApps(DisplayContent displayContent) {
        int numChangingApps = displayContent != null ? displayContent.mChangingContainers.size() : 0;
        if (isVivoFreeformFeatureSupport() && this.isFreeformExitToTop && isScreenRotating(displayContent) && numChangingApps > 0) {
            return true;
        }
        if (this.isFreeformExitToTop) {
            this.isFreeformExitToTop = false;
        }
        return false;
    }

    public int getIndicatorWidthForVivoFreeform(Task task) throws Resources.NotFoundException {
        if ((!VivoFreeformUtils.sIsPadDevice && FtBuild.getRomVersion() < 13.0f && !VivoFreeformUtils.isFos14()) || !isVivoFreeformValid() || !isInVivoFreeform() || !task.inVivoFreeformWindowingMode()) {
            return 0;
        }
        int freeformIndicatorWidth = this.mWmService.mContext.getResources().getDimensionPixelSize(51118703);
        if (VivoFreeformUtils.sIsPadDevice) {
            int freeformIndicatorWidth2 = this.mWmService.mContext.getResources().getDimensionPixelSize(51118704);
            return freeformIndicatorWidth2;
        }
        if (FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14()) {
            int freeformIndicatorWidth3 = this.mWmService.mContext.getResources().getDimensionPixelSize(51118705);
            return freeformIndicatorWidth3;
        }
        return freeformIndicatorWidth;
    }

    public int getMinimumVisibleWidthForVivoFreeform(Task task, Rect freeformBounds, int fullMinWidth) throws Resources.NotFoundException {
        if ((VivoFreeformUtils.sIsPadDevice || FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14()) && isVivoFreeformValid() && isInVivoFreeform() && task.inVivoFreeformWindowingMode()) {
            int freeformIndicatorWidth = this.mWmService.mContext.getResources().getDimensionPixelSize(51118703);
            if (VivoFreeformUtils.sIsPadDevice) {
                freeformIndicatorWidth = this.mWmService.mContext.getResources().getDimensionPixelSize(51118704);
            } else if (FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14()) {
                freeformIndicatorWidth = this.mWmService.mContext.getResources().getDimensionPixelSize(51118705);
            }
            int freeformMinWidth = (int) (((freeformBounds.width() + freeformIndicatorWidth) / 2) + 0.5f);
            if (fullMinWidth < freeformMinWidth) {
                return freeformMinWidth;
            }
        }
        return fullMinWidth;
    }

    public int getMinimumVisibleHeightForVivoFreeform(Task task, Rect freeformBounds, int fullMinHeight) throws Resources.NotFoundException {
        if ((VivoFreeformUtils.sIsPadDevice || FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14()) && isVivoFreeformValid() && isInVivoFreeform() && task.inVivoFreeformWindowingMode()) {
            int freeformCaptionHeight = this.mWmService.mContext.getResources().getDimensionPixelSize(51118685);
            if (VivoFreeformUtils.sIsPadDevice) {
                freeformCaptionHeight = this.mWmService.mContext.getResources().getDimensionPixelSize(51118687);
            } else if (FtBuild.getRomVersion() >= 13.0f) {
                freeformCaptionHeight = this.mWmService.mContext.getResources().getDimensionPixelSize(51118688);
            } else if (VivoFreeformUtils.isFos14()) {
                freeformCaptionHeight = this.mWmService.mContext.getResources().getDimensionPixelSize(51118686);
            }
            int freeformMinHeight = freeformCaptionHeight;
            if (fullMinHeight < freeformMinHeight) {
                return freeformMinHeight;
            }
        }
        return fullMinHeight;
    }

    public void onFreeformMovingAction(Task task, MotionEvent motionEvent) {
        if (this.mGesturesPointerEventListener != null) {
            this.mGesturesPointerEventListener.helper.onFreeformMovingAction(task, motionEvent);
        }
    }

    public boolean needRemoveFreeformWhenActionUp(int x, int y) {
        if (this.mGesturesPointerEventListener != null) {
            return this.mGesturesPointerEventListener.helper.needRemoveFreeformWhenActionUp(x, y);
        }
        return false;
    }

    public boolean isFreeFromRemoveForDraggingToDeleteArea() {
        if (this.mGesturesPointerEventListener != null) {
            return this.mGesturesPointerEventListener.helper.isFreeFromRemoveForDraggingToDeleteArea();
        }
        return false;
    }

    protected Rect getFreeFormDragStartPositionRect() {
        return this.mGesturesPointerEventListener.helper.getFreeFormDragStartPositionRect();
    }

    protected void setFreeFromRemoveForDraggingToDeleteArea(boolean isUserDrag) {
        if (this.mGesturesPointerEventListener != null) {
            this.mGesturesPointerEventListener.helper.setFreeFromRemoveForDraggingToDeleteArea(isUserDrag);
        }
    }

    protected boolean getFreeFromRemoveForDraggingToDeleteArea() {
        if (this.mGesturesPointerEventListener != null) {
            return this.mGesturesPointerEventListener.helper.isFreeFromRemoveForDraggingToDeleteArea();
        }
        return false;
    }

    public void notifyHasEnterSplitState() {
        if (this.mGesturesPointerEventListener != null) {
            this.mGesturesPointerEventListener.helper.notifyHasEnterSplitState();
        }
    }

    public void limitWindowDragBoundsForVivoFreeform(Task task, Rect windowDragBounds, InputWindowHandle dragWindowHandle, int minWidth, int minHeight) throws Resources.NotFoundException {
        if (isVivoFreeformValid() && isInVivoFreeform()) {
            Rect freeformDragBounds = new Rect(windowDragBounds);
            scaleToDisplayBounds(freeformDragBounds, task);
            int left = freeformDragBounds.left;
            int top = freeformDragBounds.top;
            int right = freeformDragBounds.right;
            int bottom = freeformDragBounds.bottom;
            int minWidth2 = getMinimumVisibleWidthForVivoFreeform(task, freeformDragBounds, minWidth);
            int minHeight2 = getMinimumVisibleHeightForVivoFreeform(task, freeformDragBounds, minHeight);
            if (left > dragWindowHandle.frame.right - minWidth2) {
                left = dragWindowHandle.frame.right - minWidth2;
                right = left + freeformDragBounds.width();
            }
            if (right < minWidth2) {
                right = minWidth2;
                left = right - freeformDragBounds.width();
            }
            if (top < 0) {
                top = 0;
                bottom = 0 + freeformDragBounds.height();
            }
            if (top > dragWindowHandle.frame.bottom - minHeight2) {
                top = dragWindowHandle.frame.bottom - minHeight2;
                bottom = top + freeformDragBounds.height();
            }
            DisplayContent dc = task.getDisplayContent();
            int rot = dc != null ? dc.getRotation() : -1;
            if (rot == 0 && top > getPortraitLimitedTop() && getPortraitLimitedTop() != -1) {
                top = getPortraitLimitedTop();
                bottom = top + freeformDragBounds.height();
            } else if ((rot == 1 || rot == 3) && left > getLandLimitedLeft(rot) && getLandLimitedLeft(rot) != -1) {
                left = getLandLimitedLeft(rot);
                right = left + freeformDragBounds.width();
            }
            freeformDragBounds.set(left, top, right, bottom);
            scaleToTaskBounds(freeformDragBounds, task);
            if (dc != null) {
                dc.adjustDragBoundsForIme(task, freeformDragBounds);
            }
            windowDragBounds.set(freeformDragBounds);
        }
    }

    public void VCD_FF_MOVE(WindowState windowState) {
        if ((FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14()) && isVivoFreeformValid() && isInVivoFreeform() && windowState.inVivoFreeformWindowingMode()) {
            int rotation = this.mWmService.mRoot.getTopFocusedDisplayContent().getRotation();
            VCD_FF_1.VCD_FF_5(windowState.getOwningPackage(), "1", rotation);
        }
    }

    public boolean isFreeformMiniStateChanged() {
        return this.isFreeformMiniStateChanged;
    }

    public void setFreeformMiniStateChanged(boolean freeformMiniStateChanged) {
        this.isFreeformMiniStateChanged = freeformMiniStateChanged;
    }

    public float getPendingFreeformScale() {
        return this.mPendingFreeformScale;
    }

    public void setPendingFreeformScale(float freeformScale) {
        VSlog.d(TAG, "setPendingFreeformScale freeformScale:" + freeformScale + " last:" + this.mPendingFreeformScale);
        this.mLastPendingFreeformScale = this.mPendingFreeformScale;
        this.mPendingFreeformScale = freeformScale;
    }

    public float getLastPendingFreeformScale() {
        return this.mLastPendingFreeformScale;
    }

    public boolean getPendingLandscapeFreeformMode() {
        return this.mPendingLandscapeFreeformMode;
    }

    public void setPendingLandscapeFreeformMode(boolean pendingLandscapeFreeformMode) {
        VSlog.d(TAG, "setPendingLandscapeFreeformMode pendingLandscapeFreeformMode:" + pendingLandscapeFreeformMode);
        this.mPendingLandscapeFreeformMode = pendingLandscapeFreeformMode;
    }

    public void registerFreeformPointEventListener(DisplayContent displayContent) {
        if (this.mGesturesPointerEventListener == null || displayContent == null) {
            return;
        }
        synchronized (this.mLock) {
            try {
                VSlog.d(TAG, "registerFreeformPointEventListener displayContent id:" + displayContent.getDisplayId());
                unRegisterFreeformPointEventListener(displayContent);
                displayContent.registerPointerEventListener(this.mGesturesPointerEventListener);
            } catch (Exception e) {
                VSlog.e(TAG, "registerFreeformPointEventListener failed ! e : " + e.getMessage());
            }
        }
    }

    public void unRegisterFreeformPointEventListener(DisplayContent displayContent) {
        if (displayContent == null || this.mGesturesPointerEventListener == null) {
            return;
        }
        synchronized (this.mLock) {
            try {
                VSlog.d(TAG, "unRegisterFreeformPointEventListener displayContent id:" + displayContent.getDisplayId());
                displayContent.unregisterPointerEventListener(this.mGesturesPointerEventListener);
            } catch (Exception e) {
                VSlog.e(TAG, "unRegisterFreeformPointEventListener failed ! e : " + e.getMessage());
            }
        }
    }

    public void scaleForFreeformWindow(Rect outBounds) {
        if (this.mGesturesPointerEventListener != null) {
            this.mGesturesPointerEventListener.scaleForFreeformWindow(outBounds, true);
        }
    }

    public void scaleForFreeformWindow(Rect outBounds, Rect bound, ActivityRecord activity, boolean record) {
        if (this.mGesturesPointerEventListener != null) {
            this.mGesturesPointerEventListener.scaleForFreeformWindow(outBounds, bound, activity, record);
        }
    }

    public Rect getFreeFormScaleRealtimeRect() {
        if (this.mGesturesPointerEventListener != null) {
            return this.mGesturesPointerEventListener.getScaleRealtimeRect();
        }
        return null;
    }

    public SurfaceControl getScaleIndicatorSurfaceControl() {
        if (this.mGesturesPointerEventListener != null) {
            return this.mGesturesPointerEventListener.getScaleIndicatorSurfaceControl();
        }
        return null;
    }

    public void setFreeformDragResizeGuideState(boolean shown) {
        this.mFreeformDragResizeGuideIsShown = shown;
    }

    public boolean isFreeformDragResizeGuideShown() {
        return this.mFreeformDragResizeGuideIsShown;
    }

    public boolean isFreeformWindowVisible() {
        Task freeformTask;
        WindowState freeformMainWindow;
        if (!isVivoFreeformValid() || this.mWmService == null || (freeformTask = this.mVivoFreeformTaskController.getTopVivoFreeformRootTask()) == null) {
            return false;
        }
        ArrayList<ActivityRecord> activities = freeformTask.getAllActivities(true);
        for (int i = 0; i < activities.size(); i++) {
            ActivityRecord activityRecord = activities.get(i);
            if (activityRecord != null && activityRecord.isVisible() && (freeformMainWindow = activityRecord.findMainWindow()) != null) {
                return freeformMainWindow.isVisible();
            }
        }
        return false;
    }

    public boolean getPendingFreeformMiniWindowMode() {
        return this.mPendingFreeformMiniWindowMode;
    }

    public void setPendingFreeformMiniWindowMode(boolean pendingFreeformMiniWindowMode) {
        VSlog.d(TAG, "setPendingFreeformMiniWindowMode pendingFreeformMiniWindowMode: " + pendingFreeformMiniWindowMode);
        this.mPendingFreeformMiniWindowMode = pendingFreeformMiniWindowMode;
    }

    public boolean isVivoFreeformMiniWindowMode(IBinder token) {
        ActivityRecord activityRecord = ActivityRecord.forTokenLocked(token);
        if (activityRecord == null) {
            VSlog.e(TAG, "isVivoFreeformMiniWindowMode: No activity record matching");
            return false;
        }
        if (activityRecord.getRootTask() == null) {
            return false;
        }
        if (VivoFreeformUtil.DEBUG) {
            VSlog.d(TAG, "isVivoFreeformMiniWindowMode: mini window task: " + activityRecord.getRootTask());
        }
        return activityRecord.getRootTask().isVivoFreeformMiniWindowMode();
    }

    public void setVivoFreeformMiniWindowMode(IBinder token, String activityName, String packageName, boolean freeformMiniWindowMode) {
        VSlog.d(TAG, "setVivoFreeformMiniWindowMode freeformMiniWindowMode: " + freeformMiniWindowMode);
        if (token == null) {
            Task freeformTask = this.mWmService.mAtmService.mRootWindowContainer.getTopVivoFreeformTask();
            if (freeformTask == null) {
                VSlog.d(TAG, "setVivoFreeformMiniWindowMode: No freeform task matching");
                return;
            }
            ActivityRecord freeformTaskTopActivity = freeformTask.getTopMostActivity();
            if (freeformTaskTopActivity == null) {
                VSlog.d(TAG, "setVivoFreeformMiniWindowMode: No freeform top activity matching");
                return;
            }
            token = freeformTaskTopActivity.appToken;
            if (token == null) {
                VSlog.d(TAG, "setVivoFreeformMiniWindowMode: No freeform top activity token matching");
                return;
            }
        }
        ActivityRecord activityRecord = ActivityRecord.forTokenLocked(token);
        if (activityRecord == null) {
            VSlog.e(TAG, "setVivoFreeformMiniWindowMode: No activity record matching");
        } else if (activityRecord.getRootTask() != null) {
            VSlog.d(TAG, "setVivoFreeformMiniWindowMode set mini window task: " + activityRecord.getRootTask());
            activityRecord.getRootTask().setVivoFreeformMiniWindowMode(freeformMiniWindowMode);
        }
    }

    public boolean isLessThanFreeformMiniWindowCritical(Task freeformTask) {
        return this.mGesturesPointerEventListener.isLessThanFreeformMiniWindowCritical(freeformTask);
    }

    public boolean isLessThanFreeformMiniWindowCritical(Rect ScaledBound, int rotation, boolean isLandscapeFreeformMode) {
        return this.mGesturesPointerEventListener.isLessThanFreeformMiniWindowCritical(ScaledBound, rotation, isLandscapeFreeformMode);
    }

    public boolean isDragResizeAnimRunning(Task freeformTask) {
        if (this.mGesturesPointerEventListener != null) {
            return this.mGesturesPointerEventListener.isDragResizeAnimRunning(freeformTask);
        }
        return false;
    }

    public boolean isFreeformGetMaxRegion() {
        return this.mGesturesPointerEventListener.isFreeformGetMaxRegion();
    }

    public boolean isDuringFreeformExitToFullScreen() {
        return this.mIsDuringFreeformExitToFullScreen;
    }

    public void setDuringFreeformExitToFullScreen(boolean freeformExitToFullscreen) {
        this.mIsDuringFreeformExitToFullScreen = freeformExitToFullscreen;
    }

    public void registerVivoFreeformCallback(IVivoFreeformCallback callback, int callingPid, int callingUid) {
        if (callback == null) {
            return;
        }
        String cookie = this.mWmService.mAtmService.getPackageNameIfUnique(callingUid, callingPid);
        VSlog.d(TAG, "registerVivoFreeformCallback callingPid:" + callingPid + " callingUid:" + callingUid + " cookie:" + cookie);
        synchronized (this.mVivoFreeformCallbacks) {
            this.mVivoFreeformCallbacks.register(callback, cookie);
        }
    }

    public void dumpVivoFreeformCallbackList(PrintWriter pw) {
        try {
            synchronized (this.mVivoFreeformCallbacks) {
                int size = this.mVivoFreeformCallbacks.beginBroadcast();
                try {
                    pw.println("\n  mVivoFreeformCallbacks(from bottom to top):");
                    for (int i = 0; i < size; i++) {
                        IVivoFreeformCallback callback = this.mVivoFreeformCallbacks.getBroadcastItem(i);
                        String cookie = (String) this.mVivoFreeformCallbacks.getBroadcastCookie(i);
                        if (callback != null) {
                            pw.print("    callback: ");
                            pw.print(callback.asBinder().toString());
                            pw.println(" pkg:" + cookie);
                        }
                    }
                } finally {
                    this.mVivoFreeformCallbacks.finishBroadcast();
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "e:" + e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void resetVivoFreeFormMinimizeStatus() {
        if (this.mVivoFreeFormMinimizeAnimHelper != null) {
            this.mVivoFreeFormMinimizeAnimHelper.resetVivoFreeFormMinimizeStatus();
        }
    }

    public void unRegisterVivoFreeformCallback(IVivoFreeformCallback callback) {
        if (callback != null) {
            synchronized (this.mVivoFreeformCallbacks) {
                this.mVivoFreeformCallbacks.unregister(callback);
            }
        }
    }

    public void registerVivoFreeformSettingsStateCallback(IVivoFreeformSettingsStateCallback callback) {
        if (callback != null) {
            synchronized (this.mVivoFreeformSettingsStateCallbacks) {
                this.mVivoFreeformSettingsStateCallbacks.register(callback);
            }
        }
    }

    public void unRegisterVivoFreeformSettingsStateCallback(IVivoFreeformSettingsStateCallback callback) {
        if (callback != null) {
            synchronized (this.mVivoFreeformSettingsStateCallbacks) {
                this.mVivoFreeformSettingsStateCallbacks.unregister(callback);
            }
        }
    }

    public void onVivoFreeformSettingsState(int settingState) {
        try {
            VSlog.d(TAG, "onVivoFreeformSettingsState settingState: " + settingState);
            synchronized (this.mVivoFreeformSettingsStateCallbacks) {
                int count = this.mVivoFreeformSettingsStateCallbacks.beginBroadcast();
                while (count > 0) {
                    count--;
                    IVivoFreeformSettingsStateCallback callback = this.mVivoFreeformSettingsStateCallbacks.getBroadcastItem(count);
                    try {
                        callback.onVivoFreeformSettingsState(settingState);
                    } catch (Exception e) {
                        VSlog.d(TAG, "exception occur during onVivoFreeformSettingsState, remove callback: " + callback);
                        this.mVivoFreeformSettingsStateCallbacks.unregister(callback);
                    }
                }
                this.mVivoFreeformSettingsStateCallbacks.finishBroadcast();
            }
        } catch (Exception e2) {
            VSlog.e(TAG, "e:" + e2.getMessage());
        }
    }

    public List<Bundle> getVivoFreeformTasks() {
        return this.mVivoFreeformTaskController.getVivoFreeformTasks();
    }

    public void exitInVisibleVivoFreeformTasks(boolean traverseTopToBottom, int... taskIds) {
        DisplayContent displayContent = this.mWmService.getDefaultDisplayContentLocked();
        TaskDisplayArea taskDisplayArea = displayContent.getDefaultTaskDisplayArea();
        if (taskDisplayArea != null) {
            taskDisplayArea.exitInVisibleVivoFreeformTasks(traverseTopToBottom, taskIds);
        }
    }

    public void exitVisibleVivoFreeformTasks(boolean traverseTopToBottom) {
        DisplayContent displayContent = this.mWmService.getDefaultDisplayContentLocked();
        TaskDisplayArea taskDisplayArea = displayContent.getDefaultTaskDisplayArea();
        if (taskDisplayArea != null) {
            taskDisplayArea.exitAllVisibleVivoFreeformTasks(traverseTopToBottom);
        }
    }

    public void exitAllPipVivoFreeformTasks(boolean top) {
        DisplayContent displayContent = this.mWmService.getDefaultDisplayContentLocked();
        TaskDisplayArea taskDisplayArea = displayContent.getDefaultTaskDisplayArea();
        if (taskDisplayArea != null) {
            taskDisplayArea.exitAllPipVivoFreeformTasks(top);
        }
    }

    public void exitAllVivoFreeformTasks(boolean top) {
        DisplayContent displayContent = this.mWmService.getDefaultDisplayContentLocked();
        TaskDisplayArea taskDisplayArea = displayContent.getDefaultTaskDisplayArea();
        if (taskDisplayArea != null) {
            this.mVivoFreeformTaskController.exitAllVivoFreeformTasks(top);
        }
    }

    public int getVivoFreeFormTaskSize(boolean excludeInvisible) {
        DisplayContent displayContent = this.mWmService.getDefaultDisplayContentLocked();
        TaskDisplayArea taskDisplayArea = displayContent.getDefaultTaskDisplayArea();
        if (taskDisplayArea != null) {
            return this.mVivoFreeformTaskController.getVivoFreeFormTaskSize(excludeInvisible);
        }
        return 0;
    }

    public void onVivoFreeformTaskMinimized(ComponentName realActivity, int taskId, int userId) {
        try {
            VSlog.d(TAG, "call onVivoFreeformMinimized realActivity:" + realActivity + " taskId:" + taskId + " userId:" + userId);
            synchronized (this.mVivoFreeformCallbacks) {
                int count = this.mVivoFreeformCallbacks.beginBroadcast();
                while (count > 0) {
                    count--;
                    IVivoFreeformCallback callback = this.mVivoFreeformCallbacks.getBroadcastItem(count);
                    try {
                        callback.onVivoFreeformMinimized(realActivity, taskId, userId);
                    } catch (Exception e) {
                        VSlog.d(TAG, "exception occur during onVivoFreeformTaskMinimized, remove callback: " + callback);
                        this.mVivoFreeformCallbacks.unregister(callback);
                    }
                }
                this.mVivoFreeformCallbacks.finishBroadcast();
            }
        } catch (Exception e2) {
            VSlog.e(TAG, "e:" + e2.getMessage());
        }
    }

    public void onVivoFreeformTaskUnMinimized(int i) {
        int i2;
        String str;
        try {
            VSlog.d(TAG, "call onVivoFreeformTaskUnMinimized taskId:" + i);
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    int i3 = 0;
                    i3 = 0;
                    Task taskAnyTaskForId = this.mWmService.mRoot.anyTaskForId(i, 0);
                    if (taskAnyTaskForId != null && taskAnyTaskForId.mTransitionController.inCollectingOrPlaying(taskAnyTaskForId, 16777216)) {
                        i3 = 1;
                    }
                    i2 = i3;
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
            synchronized (this.mVivoFreeformCallbacks) {
                int iBeginBroadcast = this.mVivoFreeformCallbacks.beginBroadcast();
                while (iBeginBroadcast > 0) {
                    iBeginBroadcast--;
                    IVivoFreeformCallback broadcastItem = this.mVivoFreeformCallbacks.getBroadcastItem(iBeginBroadcast);
                    try {
                        str = (String) this.mVivoFreeformCallbacks.getBroadcastCookie(iBeginBroadcast);
                    } catch (Exception e) {
                        VSlog.d(TAG, "exception occur during onVivoFreeformTaskUnMinimized, remove callback: " + broadcastItem);
                        this.mVivoFreeformCallbacks.unregister(broadcastItem);
                    }
                    if (i2 != null && "com.android.systemui".equals(str)) {
                        VSlog.d(TAG, "Shell will process by onVivoFreeformToFront: " + i);
                    } else {
                        broadcastItem.onVivoFreeformUnMinimized(i);
                    }
                }
                this.mVivoFreeformCallbacks.finishBroadcast();
            }
        } catch (Exception e2) {
            VSlog.e(TAG, "e:" + e2.getMessage());
        }
    }

    public void onVivoFreeformToFront(Task task, Bundle params) {
        String packageName;
        try {
            VSlog.d(TAG, "call onVivoFreeformToFront task: " + task);
            synchronized (this.mVivoFreeformCallbacks) {
                int count = this.mVivoFreeformCallbacks.beginBroadcast();
                while (count > 0) {
                    count--;
                    IVivoFreeformCallback callback = this.mVivoFreeformCallbacks.getBroadcastItem(count);
                    try {
                        packageName = (String) this.mVivoFreeformCallbacks.getBroadcastCookie(count);
                    } catch (Exception e) {
                        VSlog.d(TAG, "exception occur during onVivoFreeformToFront, remove callback: " + callback);
                        this.mVivoFreeformCallbacks.unregister(callback);
                    }
                    if ("com.android.systemui".equals(packageName)) {
                        VSlog.d(TAG, "Only notify to Shell: " + task);
                        callback.onVivoFreeformToFront(task.mTaskId, params);
                    }
                }
                this.mVivoFreeformCallbacks.finishBroadcast();
            }
        } catch (Exception e2) {
            VSlog.e(TAG, "Failed notify on vivofreeform to front: " + e2.getMessage());
        }
    }

    public void getMaxVivoFreeformNum() {
        try {
            VSlog.d(TAG, "getMaxVivoFreeformNum");
            synchronized (this.mVivoFreeformCallbacks) {
                int count = this.mVivoFreeformCallbacks.beginBroadcast();
                while (count > 0) {
                    count--;
                    IVivoFreeformCallback callback = this.mVivoFreeformCallbacks.getBroadcastItem(count);
                    try {
                        callback.getMaxVivoFreeformNum(12);
                    } catch (Exception e) {
                        VSlog.d(TAG, "exception occur during getMaxVivoFreeformNum, remove callback: " + callback);
                        this.mVivoFreeformCallbacks.unregister(callback);
                    }
                }
                this.mVivoFreeformCallbacks.finishBroadcast();
            }
        } catch (Exception e2) {
            VSlog.e(TAG, "e:" + e2.getMessage());
        }
    }

    public void onVivoFreeformAdded(boolean create, int taskId) {
        try {
            VSlog.d(TAG, "onVivoFreeformAdded");
            synchronized (this.mVivoFreeformCallbacks) {
                int count = this.mVivoFreeformCallbacks.beginBroadcast();
                while (count > 0) {
                    count--;
                    IVivoFreeformCallback callback = this.mVivoFreeformCallbacks.getBroadcastItem(count);
                    try {
                        callback.onVivoFreeformAdded(create, taskId);
                    } catch (Exception e) {
                        VSlog.d(TAG, "exception occur during onVivoFreeformAdded, remove callback: " + callback);
                        this.mVivoFreeformCallbacks.unregister(callback);
                    }
                }
                this.mVivoFreeformCallbacks.finishBroadcast();
            }
        } catch (Exception e2) {
            VSlog.e(TAG, "e:" + e2.getMessage());
        }
    }

    public void onVivoFreeformRemoved(boolean finish, int taskId) {
        try {
            VSlog.d(TAG, "onVivoFreeformRemoved");
            synchronized (this.mVivoFreeformCallbacks) {
                int count = this.mVivoFreeformCallbacks.beginBroadcast();
                while (count > 0) {
                    count--;
                    IVivoFreeformCallback callback = this.mVivoFreeformCallbacks.getBroadcastItem(count);
                    try {
                        callback.onVivoFreeformRemoved(finish, taskId);
                    } catch (Exception e) {
                        VSlog.d(TAG, "exception occur during onVivoFreeformRemoved, remove callback: " + callback);
                        this.mVivoFreeformCallbacks.unregister(callback);
                    }
                }
                this.mVivoFreeformCallbacks.finishBroadcast();
            }
        } catch (Exception e2) {
            VSlog.e(TAG, "e:" + e2.getMessage());
        }
    }

    public void updateFreeformMiniIconVisibility(boolean hide) {
        try {
            VSlog.d(TAG, "updateFreeformMiniIconVisibility hide: " + hide);
            synchronized (this.mVivoFreeformCallbacks) {
                int count = this.mVivoFreeformCallbacks.beginBroadcast();
                while (count > 0) {
                    count--;
                    IVivoFreeformCallback callback = this.mVivoFreeformCallbacks.getBroadcastItem(count);
                    try {
                        callback.onMovableIconShowOrHideDescriptions(hide);
                    } catch (Exception e) {
                        VSlog.d(TAG, "exception occur during onMovableIconShowOrHideDescriptions, remove callback: " + callback);
                        this.mVivoFreeformCallbacks.unregister(callback);
                    }
                }
                this.mVivoFreeformCallbacks.finishBroadcast();
            }
        } catch (Exception e2) {
            VSlog.e(TAG, "e:" + e2.getMessage());
        }
    }

    public void onVivoFreeformFocusChanged(int newFocusTaskId) {
        try {
            VSlog.d(TAG, "onVivoFreeformFocusChanged newFocusTaskId: " + newFocusTaskId);
            synchronized (this.mVivoFreeformCallbacks) {
                int count = this.mVivoFreeformCallbacks.beginBroadcast();
                while (count > 0) {
                    count--;
                    IVivoFreeformCallback callback = this.mVivoFreeformCallbacks.getBroadcastItem(count);
                    try {
                        callback.onVivoFreeformFocusChanged(newFocusTaskId);
                    } catch (Exception e) {
                        VSlog.d(TAG, "exception occur during onVivoFreeformFocusChanged, remove callback: " + callback);
                        this.mVivoFreeformCallbacks.unregister(callback);
                    }
                }
                this.mVivoFreeformCallbacks.finishBroadcast();
            }
        } catch (Exception e2) {
            VSlog.e(TAG, "e:" + e2.getMessage());
        }
    }

    public void onVivoFreeformStateChanged(int action, VivoFreeformTaskInfo info) {
        try {
            VSlog.d(TAG, "onVivoFreeformStateChanged action: " + action + " info:" + info);
            synchronized (this.mVivoFreeformCallbacks) {
                int count = this.mVivoFreeformCallbacks.beginBroadcast();
                while (count > 0) {
                    count--;
                    IVivoFreeformCallback callback = this.mVivoFreeformCallbacks.getBroadcastItem(count);
                    try {
                        callback.onVivoFreeformStateChanged(action, info);
                    } catch (Exception e) {
                        VSlog.d(TAG, "exception occur during onVivoFreeformStateChanged, remove callback: " + callback);
                        this.mVivoFreeformCallbacks.unregister(callback);
                    }
                }
                this.mVivoFreeformCallbacks.finishBroadcast();
            }
        } catch (Exception e2) {
            VSlog.e(TAG, "e:" + e2.getMessage());
        }
    }

    public void onVivoFreeformPersistenceMapChanged(List<Bundle> bundleList) {
        try {
            VSlog.d(TAG, "onVivoFreeformPersistenceMapChanged bundleList: " + bundleList);
            synchronized (this.mVivoFreeformCallbacks) {
                int count = this.mVivoFreeformCallbacks.beginBroadcast();
                while (count > 0) {
                    count--;
                    IVivoFreeformCallback callback = this.mVivoFreeformCallbacks.getBroadcastItem(count);
                    try {
                        callback.onVivoFreeformPersistenceMapChanged(bundleList);
                    } catch (Exception e) {
                        VSlog.d(TAG, "exception occur during onVivoFreeformPersistenceMapChanged, remove callback: " + callback);
                        this.mVivoFreeformCallbacks.unregister(callback);
                    }
                }
                this.mVivoFreeformCallbacks.finishBroadcast();
            }
        } catch (Exception e2) {
            VSlog.e(TAG, "e:" + e2.getMessage());
        }
    }

    public void cancelGestureSlideResizeIfNeed(Task currentFocus, Task lastFocus) {
        if (isVivoFreeformValid() && isInVivoFreeform() && currentFocus != null && currentFocus.inVivoFreeformWindowingMode() && lastFocus != null && lastFocus.inVivoFreeformWindowingMode() && this.mGesturesPointerEventListener != null) {
            this.mGesturesPointerEventListener.cancelGestureSlideResize(true);
        }
    }

    void notifyVivoFreeFormMinimizeStatus(Bundle bundle) {
        try {
            synchronized (this.mVivoFreeformCallbacks) {
                int count = this.mVivoFreeformCallbacks.beginBroadcast();
                while (count > 0) {
                    count--;
                    IVivoFreeformCallback callback = this.mVivoFreeformCallbacks.getBroadcastItem(count);
                    try {
                        callback.notifyVivoFreeFormMinimizeStatus(bundle);
                    } catch (Exception e) {
                        VSlog.d(TAG, "exception occur during notifyVivoFreeFormMinimizeStatus, remove callback: " + callback);
                        this.mVivoFreeformCallbacks.unregister(callback);
                    }
                }
                this.mVivoFreeformCallbacks.finishBroadcast();
            }
        } catch (Exception e2) {
            VSlog.e(TAG, "Notify freeform minize status: " + e2.getMessage());
        }
    }

    public void updateMinimizeFreeFormIconPos(Point position) {
        if (this.mVivoFreeFormMinimizeAnimHelper != null) {
            this.mVivoFreeFormMinimizeAnimHelper.updateMinimizeFreeFormIconPos(position);
        }
    }

    public Point getMinimizeFreeFormIconPos() {
        if (this.mVivoFreeFormMinimizeAnimHelper != null) {
            return this.mVivoFreeFormMinimizeAnimHelper.getMinimizeFreeFormIconPos();
        }
        return null;
    }

    public Point getStoredMinimizeFreeformToPoint() {
        if (this.mVivoFreeFormMinimizeAnimHelper != null) {
            return this.mVivoFreeFormMinimizeAnimHelper.getStoredMinimizeFreeformToPoint();
        }
        return null;
    }

    public void updateStoredMinimizeFreeformToPoint(Point point) {
        if (this.mVivoFreeFormMinimizeAnimHelper != null) {
            this.mVivoFreeFormMinimizeAnimHelper.updateStoredMinimizeFreeformToPoint(point);
        }
    }

    public void setMinimizeFreeFormAnimInfo(IBinder windowToken, Bundle bundle) {
        if (this.mVivoFreeFormMinimizeAnimHelper != null) {
            this.mVivoFreeFormMinimizeAnimHelper.setMinimizeFreeFormAnimInfo(windowToken, bundle);
        }
    }

    public Bundle getMinimizeFreeFormAnimInfo(IBinder windowToken, Rect outFromClipBound, Rect outToClipBound, Point outTranslate) {
        if (this.mVivoFreeFormMinimizeAnimHelper != null) {
            return this.mVivoFreeFormMinimizeAnimHelper.getMinimizeFreeFormAnimInfo(windowToken, outFromClipBound, outToClipBound, outTranslate);
        }
        return null;
    }

    public VivoFreeFormMinimizeAnimInfo getMinimizeFreeFormShellTransitionInfo(int taskId) {
        if (this.mVivoFreeFormMinimizeAnimHelper != null) {
            return this.mVivoFreeFormMinimizeAnimHelper.getMinimizeFreeFormShellTransitionInfo(taskId);
        }
        return null;
    }

    public void fillFreeFormMinimizeTransitionInfo(Task task, VivoFreeformTaskInfo freeformTaskInfo) {
        if (this.mVivoFreeFormMinimizeAnimHelper != null) {
            this.mVivoFreeFormMinimizeAnimHelper.fillFreeFormMinimizeTransitionInfo(task, freeformTaskInfo);
        }
    }

    public Bundle getMinimizeFreeFormAnimIconInfo(int taskId) {
        if (this.mVivoFreeFormMinimizeAnimHelper != null) {
            return this.mVivoFreeFormMinimizeAnimHelper.getMinimizeFreeFormAnimIconInfo(taskId);
        }
        return null;
    }

    public void notifyMinimizeFreeFormAnimStatus(IBinder windowToken, String status, long endTime) {
        if (this.mVivoFreeFormMinimizeAnimHelper != null) {
            this.mVivoFreeFormMinimizeAnimHelper.notifyMinimizeFreeFormAnimStatus(windowToken, status, endTime);
        }
    }

    public boolean needWaitAnimationFinish(WindowState win) {
        return true;
    }

    public void onAppTransitionFinishedLocked(IBinder token) {
        ActivityRecord visibleChild;
        final ActivityRecord atoken = ActivityRecord.forTokenLocked(token);
        if (atoken == null) {
            return;
        }
        Task task = atoken.getRootTask();
        if (task != null) {
            task.mFreeFormNeedHangUp = true;
            task.mFreeFormLayerBoost = true;
            if (isVivoFreeformValid() && task.inVivoFreeformWindowingMode() && (visibleChild = task.getTopRealVisibleActivity()) != null && !visibleChild.nowVisible && visibleChild.findMainWindow() != null && visibleChild.findMainWindow().isVisibleNow()) {
                visibleChild.updateReportedVisibilityLocked();
            }
        }
        if (task != null && task.mTransitionController.inFinishingTransition(task) && (task.mTransitionController.mFinishingTransition.getFlags() & 128) != 0 && task.mTransitionController.getCollectingTransitionType() == 1511) {
            VSlog.d(TAG, "waiting for slide change transition end.");
            return;
        }
        final TaskDisplayArea taskDisplayArea = atoken.getDisplayArea();
        if (taskDisplayArea != null) {
            this.mWmService.getHandler().postDelayed(new Runnable() { // from class: com.android.server.wm.VivoFreeformWindowManager.3
                @Override // java.lang.Runnable
                public void run() {
                    WindowManagerGlobalLock windowManagerGlobalLock = VivoFreeformWindowManager.this.mWmService.mGlobalLock;
                    WindowManagerService.boostPriorityForLockedSection();
                    synchronized (windowManagerGlobalLock) {
                        try {
                            VSlog.d(VivoFreeformWindowManager.TAG, "onAppTransitionFinishedLocked minimizeCurrentVisibleFreeformTaskIfNeed runnable posted");
                            if (FtBuild.isOverSeas() && FtBuild.getRomVersion() < 5.0f) {
                                taskDisplayArea.exitVivoFreeformTasks(atoken.getRootTask());
                            } else {
                                taskDisplayArea.minimizeCurrentVisibleFreeformTaskIfNeed();
                            }
                        } catch (Throwable th) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            throw th;
                        }
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                }
            }, 200L);
        }
    }

    public int getFreeformCornerRadius() {
        if (this.mGesturesPointerEventListener != null) {
            return this.mGesturesPointerEventListener.getHelper().mRadius;
        }
        return 0;
    }

    public void sendPointerEventForFreeformWindow(MotionEvent event) {
        if (this.mGesturesPointerEventListener != null && isVivoFreeformValid()) {
            this.mGesturesPointerEventListener.onPointerEvent(event);
        }
    }

    public void moveMiniFreeformPosition(Task miniFreeformTask, int operationType) {
        if (this.mGesturesPointerEventListener != null && miniFreeformTask != null) {
            this.mGesturesPointerEventListener.moveMiniFreeformPosition(miniFreeformTask, operationType);
        }
    }

    public void checkStartRecentActivity(Task miniFreeformTask, ActivityRecord startActivity) {
        if (this.mGesturesPointerEventListener != null && miniFreeformTask != null) {
            this.mGesturesPointerEventListener.checkStartRecentActivity(miniFreeformTask, startActivity);
        }
    }

    public void resizeTaskWhenFreeFormUnMinimizedIfNeeded(Task task) {
        if (this.mGesturesPointerEventListener != null && task != null) {
            this.mGesturesPointerEventListener.resizeTaskWhenFreeFormUnMinimizedIfNeeded(task);
        }
    }

    public boolean cancelDampReboundResizeOrSkipMoveToMini() {
        if (this.mGesturesPointerEventListener != null) {
            return this.mGesturesPointerEventListener.cancelDampReboundResizeOrSkipMoveToMini();
        }
        return false;
    }

    public boolean isDoubleTapFreeformToFullScreen() {
        return this.mIsDoubleTapFreeformToFullScreen;
    }

    public void setDoubleTapFreeformToFullScreen(boolean doubleTapFreeformToFullScreen) {
        this.mIsDoubleTapFreeformToFullScreen = doubleTapFreeformToFullScreen;
    }

    public void adjustPositionForVivoFreeformMiniMode(WindowState targetWin) {
        if (targetWin.mActivityRecord != null && isVivoFreeformMiniWindowMode(targetWin.mActivityRecord.appToken)) {
            Task task = targetWin.mActivityRecord.getRootTask();
            TaskDisplayArea taskDisplayArea = targetWin.getTaskDisplayArea();
            if (task != null && taskDisplayArea != null) {
                VSlog.d(TAG, "onPointerDownOutsideFocusLocked move current mini freeform to top");
                taskDisplayArea.positionChildAt(Integer.MAX_VALUE, task, true);
            }
        }
    }

    public Rect hasOtherMiniFreeformInDefaultBounds() {
        if (this.mGesturesPointerEventListener != null) {
            return this.mGesturesPointerEventListener.hasOtherMiniFreeformInDefaultBounds();
        }
        return null;
    }

    public void setSlidingTargetActvity(ActivityRecord slidingTarget) {
        if (this.mGesturesPointerEventListener != null) {
            this.mGesturesPointerEventListener.setSlidingTargetActvity(slidingTarget);
        }
    }

    public boolean isInResizeMode() {
        boolean isResizeMode = false;
        if (this.mGesturesPointerEventListener != null) {
            isResizeMode = this.mGesturesPointerEventListener.isInResizeMode();
        }
        VSlog.d(TAG, "isInResizeMode: " + isResizeMode);
        return isResizeMode;
    }

    private float getDefaultWidthHeightRatio(boolean isLandscapeMode, int rotation) {
        int width;
        int height;
        if (this.mGesturesPointerEventListener != null && this.mGesturesPointerEventListener.helper != null) {
            if (!isLandscapeMode) {
                width = this.mGesturesPointerEventListener.helper.mFreeformPortScrnPortWinDefWidth;
                height = this.mGesturesPointerEventListener.helper.mFreeformPortScrnPortWinDefHeight;
            } else {
                width = this.mGesturesPointerEventListener.helper.mFreeformLandScrnLandWinDefWidth;
                height = this.mGesturesPointerEventListener.helper.mFreeformLandScrnLandWinDefHeight;
            }
            if (width != 0 && height != 0) {
                return width / height;
            }
            return -1.0f;
        }
        return -1.0f;
    }

    private void getFreeFormLimitSize(int[] out, int rotation, boolean landscapeFreeformMode) {
        if (this.mGesturesPointerEventListener != null && this.mGesturesPointerEventListener.helper != null) {
            this.mGesturesPointerEventListener.helper.getFreeFormLimitSize(out, rotation, landscapeFreeformMode, 0);
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:100:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:92:0x03b1  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void limitBoundsForException(com.android.server.wm.Task r26, android.graphics.Rect r27) throws android.content.res.Resources.NotFoundException {
        /*
            Method dump skipped, instructions count: 1011
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoFreeformWindowManager.limitBoundsForException(com.android.server.wm.Task, android.graphics.Rect):void");
    }

    public Rect getFreeformDefaultBounds(boolean isLandscapeFreeformMode, boolean isMiniFreeform, int skipTaskId, int specialModeType) {
        return getFreeformDefaultBounds(isLandscapeFreeformMode, isMiniFreeform, false, skipTaskId, specialModeType);
    }

    public Rect getFreeformDefaultBounds(boolean isLandscapeFreeformMode, boolean isMiniFreeform, boolean isGameApp, int skipTaskId, int specialModeType) {
        if (this.mTaskBoundsHelper != null) {
            return this.mTaskBoundsHelper.getFreeformDefaultBounds(isLandscapeFreeformMode, isMiniFreeform, isGameApp, skipTaskId, specialModeType);
        }
        return null;
    }

    public Rect getMiniFreeformDefaultBounds(boolean isLandscape, boolean isLandscapeFreeformMode, Rect screenSize, int specialModeType) {
        return this.mTaskBoundsHelper.getMiniFreeformDefaultBounds(isLandscape, isLandscapeFreeformMode, screenSize, specialModeType);
    }

    public Rect getFreeformDefaultBoundsWhenSlipInside(boolean isLandscapeFreeformMode) {
        return this.mTaskBoundsHelper.getFreeformDefaultBoundsWhenSlipInside(isLandscapeFreeformMode);
    }

    public Rect getFreeformLandscapeModeChangeBounds(boolean isPortraitToLandscape, boolean isMiniFreeform, Rect originBounds) {
        return this.mTaskBoundsHelper.getFreeformLandscapeModeChangeBounds(isPortraitToLandscape, isMiniFreeform, originBounds);
    }

    public Rect getFreeformBoundsForNotificationPull(boolean isLandscapeFreeformMode) {
        return this.mTaskBoundsHelper.getFreeformBoundsForNotificationPull(isLandscapeFreeformMode);
    }

    public List<Bundle> getFreeformDefaultBoundsWhenOrientationChange() {
        return this.mTaskBoundsHelper.getFreeformDefaultBoundsWhenOrientationChange();
    }

    public Rect getPersistencePackageBounds(String pkgName, int userId, int displayId, boolean isLandscapeMode, int density) {
        return this.mTaskBoundsHelper.getPersistencePackageBounds(pkgName, userId, displayId, isLandscapeMode, density);
    }

    public Rect getPersistencePackageBounds(String pkgName, int userId, boolean isLandscapeMode) {
        return this.mTaskBoundsHelper.getPersistencePackageBounds(pkgName, userId, isLandscapeMode);
    }

    public void updatePersistencePackageBounds(Bundle persistenceBounds) {
        this.mTaskBoundsHelper.updatePersistencePackageBounds(persistenceBounds);
    }

    public void updatePersistencePackageBounds(Bundle persistenceBounds, int displayId) {
        this.mTaskBoundsHelper.updatePersistencePackageBounds(persistenceBounds, displayId);
    }

    public void updatePersistencePackageBounds(List<Bundle> persistenceBoundsList) {
        this.mTaskBoundsHelper.updatePersistencePackageBounds(persistenceBoundsList);
    }

    public void updatePersistencePackageBounds(List<Bundle> persistenceBoundsList, int displayId) {
        this.mTaskBoundsHelper.updatePersistencePackageBounds(persistenceBoundsList, displayId);
    }

    public void setVivoFreeformBoundsMap(List<Bundle> bundleList) {
        this.mTaskBoundsHelper.setVivoFreeformBoundsMap(bundleList);
    }

    public void registerConfigurationChangeListener() {
        try {
            DisplayContent content = this.mWmService.getDefaultDisplayContentLocked();
            content.unregisterConfigurationChangeListener(this.mGesturesPointerEventListener.helper);
            content.registerConfigurationChangeListener(this.mGesturesPointerEventListener.helper);
        } catch (Exception e) {
            VSlog.e(TAG, "registerConfigurationChangeListener failed!", e);
        }
    }

    public void setIsGestureToMaximize(boolean isGestureToMaximize) {
        if (this.mGesturesPointerEventListener != null) {
            this.mGesturesPointerEventListener.helper.setIsGestureToMaximize(isGestureToMaximize);
        }
    }

    public boolean isGestureToMaximize() {
        if (this.mGesturesPointerEventListener != null) {
            return this.mGesturesPointerEventListener.helper.isGestureToMaximize();
        }
        return false;
    }

    public void setPendingFreeformBounds(Rect bounds) {
        this.mPendingBounds.set(bounds);
    }

    public Rect getPendingFreeformBounds() {
        return this.mPendingBounds;
    }

    public boolean isNeedSkipMoveToMini(Task task, int operationType) {
        if (this.mGesturesPointerEventListener != null && task != null) {
            return this.mGesturesPointerEventListener.isNeedSkipMoveToMini(task, operationType);
        }
        return false;
    }

    public void associateAnimationStartConsumerIfNeed(Transition transition, Task task, int mixedType) {
        TransitionController controller = task.mTransitionController;
        if (VivoFreeformTransitionAnimStartConsumer.shouldConsume(transition.mType, mixedType)) {
            controller.mTransitionMetricsReporter.associate(transition.getToken(), new VivoFreeformTransitionAnimStartConsumer(transition, task, mixedType));
        }
    }

    public void changeFocusToTopFullScreenWindow() {
        if (this.mGesturesPointerEventListener != null && this.mGesturesPointerEventListener.mMiniFreeformGestureHelper != null) {
            this.mGesturesPointerEventListener.mMiniFreeformGestureHelper.changeFocusToTopFullScreenWindow();
        }
    }

    public void calculateFreeFormChangeInfo(ArrayList<Transition.ChangeInfo> arrayList, int i, boolean z) {
        Iterator<Transition.ChangeInfo> it;
        Rect rect;
        boolean z2;
        if (arrayList == null || arrayList.isEmpty()) {
            return;
        }
        Iterator<Transition.ChangeInfo> it2 = arrayList.iterator();
        while (it2.hasNext()) {
            Transition.ChangeInfo next = it2.next();
            WindowContainer windowContainer = next.mContainer;
            if (windowContainer != null) {
                boolean zInVivoFreeformWindowingMode = windowContainer.inVivoFreeformWindowingMode();
                boolean z3 = VivoFreeformUtil.isMaximizeTransition(i) || WindowConfiguration.isVivoFreeformWindowingMode(next.mWindowingMode);
                if (zInVivoFreeformWindowingMode || z3) {
                    TaskDisplayArea taskDisplayArea = windowContainer.getTaskDisplayArea();
                    if (taskDisplayArea != null) {
                        Task taskAsTask = null;
                        Bundle vivoFreeformState = next.getVivoFreeformState();
                        vivoFreeformState.putBoolean("is_vivo_freeform_state", true);
                        float vivoFreeformTaskScale = 1.0f;
                        ActivityRecord activityRecordAsActivityRecord = windowContainer.asActivityRecord();
                        if (activityRecordAsActivityRecord != null && activityRecordAsActivityRecord.inVivoFreeformWindowingMode()) {
                            taskAsTask = activityRecordAsActivityRecord.getRootTask();
                            vivoFreeformTaskScale = taskDisplayArea.getVivoFreeformTaskScale(taskAsTask);
                            next.setFreeFormScale(vivoFreeformTaskScale);
                        }
                        if (taskAsTask == null) {
                            taskAsTask = windowContainer.asTask();
                        }
                        Task rootTask = (taskAsTask == null || taskAsTask.inSplitScreenWindowingMode()) ? taskAsTask : taskAsTask.getRootTask();
                        if (rootTask == null) {
                            it = it2;
                        } else {
                            boolean zInVivoFreeformWindowingMode2 = rootTask.inVivoFreeformWindowingMode();
                            if (!zInVivoFreeformWindowingMode2) {
                                it = it2;
                            } else {
                                DisplayContent displayContent = rootTask.getDisplayContent();
                                if (i != 6 || displayContent == null || !z || next.getTransitMode(windowContainer) != 3) {
                                    it = it2;
                                } else {
                                    int rotation = displayContent.getDisplayRotation().getRotation();
                                    it = it2;
                                    rootTask.getVivoInjectInstance().adjustVivoFreeformBoundsForRotationChange(rotation, rotation, true);
                                    vivoFreeformState.putBoolean("freeform_in_rotation", true);
                                }
                                float vivoFreeformTaskScale2 = taskDisplayArea.getVivoFreeformTaskScale(rootTask);
                                next.setFreeFormScale(vivoFreeformTaskScale2);
                                vivoFreeformState.putBoolean("in_mini_mode", rootTask.isVivoFreeformMiniWindowMode());
                                vivoFreeformState.putBoolean("in_land_mode", taskDisplayArea.isVivoLandscapeFreeformMode(rootTask));
                                boolean zIsFreeformAndMinimized = rootTask.isFreeformAndMinimized();
                                vivoFreeformState.putInt("special_freeform_mode", rootTask.mBindedWithGptMaskLayer ? 1 : 0);
                                if (zIsFreeformAndMinimized && rootTask.mTransitionController.inTransition(rootTask.getTopMostActivity())) {
                                    IVivoWms vivoInjectInstance = rootTask.mWmService.getVivoInjectInstance();
                                    vivoFreeformState.putParcelable("minimize_anim_info", vivoInjectInstance != null ? vivoInjectInstance.getMinimizeFreeFormShellTransitionInfo(rootTask.mTaskId) : null);
                                }
                                if (rootTask.isClosingFreeform()) {
                                    vivoFreeformState.putBoolean("freeform_exiting", true);
                                }
                                if ((i == 1500 || i == 1502) && next.getTransitMode(windowContainer) == 4) {
                                    ActivityRecord topMostActivity = rootTask.getTopMostActivity();
                                    ActivityRecord topNonFinishingActivity = rootTask.getTopNonFinishingActivity();
                                    if (topMostActivity != null && topMostActivity.isPasswordActivity()) {
                                        if (topMostActivity.finishing && topNonFinishingActivity == null) {
                                            z2 = true;
                                        } else {
                                            z2 = true;
                                            if (rootTask.getChildCount() == 1) {
                                            }
                                        }
                                        vivoFreeformState.putBoolean("freeform_exiting", z2);
                                        VSlog.d(TAG, "set exiting state: " + next);
                                    }
                                }
                                vivoFreeformTaskScale = vivoFreeformTaskScale2;
                            }
                            IVivoTask vivoInjectInstance2 = rootTask.getVivoInjectInstance();
                            if (vivoInjectInstance2 != null) {
                                if (zInVivoFreeformWindowingMode2) {
                                    Pair animChangeBounds = vivoInjectInstance2.getAnimChangeBounds();
                                    if (animChangeBounds != null) {
                                        vivoFreeformState.putParcelable("mini_change_start_bounds", new Rect((Rect) animChangeBounds.first));
                                        vivoFreeformState.putParcelable("mini_change_end_bounds", new Rect((Rect) animChangeBounds.second));
                                    }
                                    Bundle vivoFreeformStartInfo = vivoInjectInstance2.getVivoFreeformStartInfo();
                                    if (vivoFreeformStartInfo != null) {
                                        vivoFreeformState.putString("start_way", vivoFreeformStartInfo.getString("entrance_way"));
                                    }
                                    if (i == 1511 && zInVivoFreeformWindowingMode && (rect = (Rect) vivoInjectInstance2.getFreeformShellState().getParcelable("startCropBound", Rect.class)) != null && rect.isValid()) {
                                        next.mAbsoluteBounds.set(rect);
                                    }
                                    if (i == 1508) {
                                        vivoFreeformState.putInt("mini_change_amin_op_type", vivoInjectInstance2.getAnimOperationType());
                                    }
                                    vivoFreeformState.putBoolean("in_vivo_freeform_mode", true);
                                } else if (z3) {
                                    vivoFreeformState.putParcelable("start_change_bounds", new Rect(vivoInjectInstance2.getStartChangeBounds()));
                                }
                            }
                        }
                        if (vivoFreeformTaskScale != 1.0f) {
                            vivoFreeformState.putFloat("freeform_scale", vivoFreeformTaskScale);
                        }
                        next.setVivoFreeformState(vivoFreeformState);
                        it2 = it;
                    }
                }
            }
        }
    }

    public boolean skipMarkRedrawReportedForFreeformSlide(WindowState win, DisplayContent displayContent) {
        if (isVivoFreeformValid() && displayContent.isRotationChanging() && displayContent.getAsyncRotationController() != null && win.getName().contains("com.bbk.launcher2") && win.isDrawn() && win.mSyncState == 1 && win.mTransitionController.inCollectingTransition(win) && win.mTransitionController.getCollectingTransition().mType == 1507) {
            VSlog.d(TAG, "skipMarkRedrawReportedForFreeformSlide win:" + win);
            return true;
        }
        return false;
    }

    public void showFreeformResizeGuide(IBinder token, int type) {
        if (FtBuild.getRomVersion() < 14.0f && !VivoFreeformUtils.isFos15()) {
            return;
        }
        ActivityRecord activityRecord = ActivityRecord.forTokenLocked(token);
        if (activityRecord == null) {
            VSlog.e(TAG, "showFreeformResizeGuide: No activity record matching");
            return;
        }
        Task task = activityRecord.getRootTask();
        if (task != null && task.inVivoFreeformWindowingMode() && !task.isFreeformAndMinimized() && task.isVisible()) {
            float scale = task.getDisplayArea().getVivoFreeformTaskScale(task);
            Rect currentBounds = task.getDisplayArea().getVivoFreeformTaskDisplayBounds(task);
            VSlog.d(TAG, "showFreeformResizeGuide: task: " + task + ", currentBounds = " + currentBounds + ", type = " + type);
            VivoFreeformTaskInfo info = new VivoFreeformTaskInfo();
            Bundle data = new Bundle();
            data.putParcelable("key_freeform_bounds", currentBounds);
            data.putInt("key_freeform_resize_guide_type", type);
            data.putFloat("key_freeform_resize_guide_scale", scale);
            data.putInt("key_freeform_resize_guide_taskId", task.mTaskId);
            info.mExtra = data;
            getInstance().onVivoFreeformStateChanged(3, info);
            if (type == 0) {
                this.mIsShowingFreeformCornerResizeGuide = true;
                return;
            }
            if (type == 1) {
                this.mIsShowingFreeformSideResizeGuide = true;
            } else if (type == 2) {
                this.mIsShowingFreeformIndicatorMoveGuide = true;
            } else if (type == 4) {
                this.mIsShowingFreeformUpSlideCloseGuide = true;
            }
        }
    }

    private void dismissFreeformResizeGuide(Task task, int type) {
        VSlog.d(TAG, "[dismissFreeformResizeGuide] type = " + type + ", task = " + task + ", mShowingFreeformGuideMainWindow = " + this.mShowingFreeformGuideMainWindow);
        try {
            if (this.mShowingFreeformGuideMainWindow != null && task != null) {
                if (task.inVivoFreeformWindowingMode()) {
                    dispatchResizeGuideMode(143, task);
                }
                this.mShowingFreeformGuideMainWindow = null;
            }
        } catch (Exception e) {
            VSlog.e(TAG, "dismissFreeformResizeGuide e:" + e.getMessage());
        }
        VivoFreeformTaskInfo info = new VivoFreeformTaskInfo();
        Bundle bundle = new Bundle();
        bundle.putInt("key_freeform_dismiss_resize_guide_type", type);
        info.mExtra = bundle;
        getInstance().onVivoFreeformStateChanged(4, info);
        if (this.mShowingFreeformGuideTask == this.mGuideTask) {
            this.mGuideTask = null;
        }
        this.mShowingFreeformGuideTask = null;
        if (type == 0) {
            Settings.System.putIntForUser(this.mWmService.mContext.getContentResolver(), "freeform_corner_resize_guide_disabled", 1, this.mWmService.mCurrentUserId);
            this.mIsShowingFreeformCornerResizeGuide = false;
            return;
        }
        if (type == 1) {
            Settings.System.putIntForUser(this.mWmService.mContext.getContentResolver(), "freeform_side_resize_guide_disabled", 1, this.mWmService.mCurrentUserId);
            this.mIsShowingFreeformSideResizeGuide = false;
        } else if (type == 2) {
            Settings.System.putIntForUser(this.mWmService.mContext.getContentResolver(), "freeform_indicator_move_guide_disabled", 1, this.mWmService.mCurrentUserId);
            this.mIsShowingFreeformIndicatorMoveGuide = false;
        } else if (type == 4) {
            Settings.System.putIntForUser(this.mWmService.mContext.getContentResolver(), "freeform_up_slide_close_guide_disabled", 1, this.mWmService.mCurrentUserId);
            this.mIsShowingFreeformUpSlideCloseGuide = false;
        }
    }

    public void removeShowingFreeformResizeGuide(Task task) {
        if (FtBuild.getRomVersion() < 14.0f && !VivoFreeformUtils.isFos15()) {
            return;
        }
        VSlog.d(TAG, "[removeShowingFreeformResizeGuide] mIsShowingFreeformCornerResizeGuide = " + this.mIsShowingFreeformCornerResizeGuide + ", mIsShowingFreeformSideResizeGuide = " + this.mIsShowingFreeformSideResizeGuide + ", mIsShowingFreeformIndicatorMoveGuide = " + this.mIsShowingFreeformIndicatorMoveGuide + ", mIsShowingFreeformUpSlideCloseGuide =" + this.mIsShowingFreeformUpSlideCloseGuide + ", task = " + task + ", mShowingFreeformGuideMainWindow = " + this.mShowingFreeformGuideMainWindow);
        if (task != null && task.getTopMostActivity() != null && VivoFreeformUtils.isFreeformMiniLauncherActivity(task.getTopMostActivity())) {
            VSlog.d(TAG, "removeShowingFreeformResizeGuide: isFreeformMiniLauncherActivity, and return!");
            return;
        }
        Handler handler = this.mWmService.getHandler();
        if (handler != null && handler.hasCallbacks(this.mShowResizeGuideRunnable)) {
            handler.removeCallbacks(this.mShowResizeGuideRunnable);
        }
        DisplayContent displayContent = this.mWmService.getDefaultDisplayContentLocked();
        if (VivoFreeformUtils.sIsPadDevice || (VivoFreeformUtils.isFoldDev() && displayContent != null && !"local:secondary".equals(displayContent.getDisplayInfo().uniqueId))) {
            TaskDisplayArea taskDisplayArea = displayContent.getDefaultTaskDisplayArea();
            List<Task> visibleFreeformTasks = taskDisplayArea != null ? taskDisplayArea.getVisibleFreeformTasks() : null;
            if (visibleFreeformTasks != null && visibleFreeformTasks.size() > 0) {
                for (int i = 0; i < visibleFreeformTasks.size(); i++) {
                    Task freeformVisibleTask = visibleFreeformTasks.get(i);
                    VSlog.d(TAG, "[removeShowingFreeformResizeGuide]  freeformVisibleTask = " + freeformVisibleTask);
                    if (freeformVisibleTask != null && freeformVisibleTask != task) {
                        WindowState freeformMainWindow = null;
                        if (freeformVisibleTask.inVivoFreeformWindowingMode()) {
                            ActivityRecord topRealVisibleActivity = freeformVisibleTask.getActivity(new Predicate() { // from class: com.android.server.wm.VivoFreeformWindowManager$$ExternalSyntheticLambda3
                                @Override // java.util.function.Predicate
                                public final boolean test(Object obj) {
                                    return VivoFreeformWindowManager.lambda$removeShowingFreeformResizeGuide$0((ActivityRecord) obj);
                                }
                            });
                            WindowState freeformMainWindow2 = topRealVisibleActivity != null ? topRealVisibleActivity.findMainWindow() : null;
                            freeformMainWindow = getBelowMainWindowIfNeeded(task, topRealVisibleActivity, freeformMainWindow2);
                        }
                        VSlog.d(TAG, "[removeShowingFreeformResizeGuide]  freeformVisibleTask = " + freeformVisibleTask + ", freeformMainWindow = " + freeformMainWindow);
                        try {
                            dispatchResizeGuideMode(143, freeformVisibleTask);
                        } catch (Exception e) {
                            VSlog.e(TAG, "removeShowingFreeformResizeGuide e:" + e.getMessage());
                        }
                    }
                }
            }
        }
        if (this.mIsShowingFreeformCornerResizeGuide) {
            dismissFreeformResizeGuide(task, 0);
            return;
        }
        if (this.mIsShowingFreeformSideResizeGuide) {
            dismissFreeformResizeGuide(task, 1);
        } else if (this.mIsShowingFreeformIndicatorMoveGuide) {
            dismissFreeformResizeGuide(task, 2);
        } else if (this.mIsShowingFreeformUpSlideCloseGuide) {
            dismissFreeformResizeGuide(task, 4);
        }
    }

    static /* synthetic */ boolean lambda$removeShowingFreeformResizeGuide$0(ActivityRecord r) {
        return !r.mIsExiting && r.isClientVisible() && r.isVisible() && !r.finishing;
    }

    public void showFreeformResizeGuideWhenVisible(Task task) {
        if ((FtBuild.getRomVersion() >= 14.0f || VivoFreeformUtils.isFos15()) && task != null && task.inVivoFreeformWindowingMode() && task.isVisible() && !task.isVivoFreeformMiniWindowMode() && !task.isFreeformAndMinimized()) {
            this.mGuideTask = task;
            this.mWmService.getHandler().postDelayed(this.mShowResizeGuideRunnable, 300L);
        }
    }

    /* renamed from: com.android.server.wm.VivoFreeformWindowManager$4, reason: invalid class name */
    class AnonymousClass4 implements Runnable {
        AnonymousClass4() {
        }

        /* JADX WARN: Removed duplicated region for block: B:105:0x02dd  */
        /* JADX WARN: Removed duplicated region for block: B:106:0x02df  */
        /* JADX WARN: Removed duplicated region for block: B:116:0x031f  */
        /* JADX WARN: Removed duplicated region for block: B:120:0x0385 A[ADDED_TO_REGION] */
        /* JADX WARN: Removed duplicated region for block: B:127:0x03be A[ADDED_TO_REGION] */
        /* JADX WARN: Removed duplicated region for block: B:135:0x03f9 A[ADDED_TO_REGION] */
        /* JADX WARN: Removed duplicated region for block: B:139:0x041e A[ADDED_TO_REGION] */
        @Override // java.lang.Runnable
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void run() {
            /*
                Method dump skipped, instructions count: 1142
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoFreeformWindowManager.AnonymousClass4.run():void");
        }

        static /* synthetic */ boolean lambda$run$0(ActivityRecord r) {
            return !r.mIsExiting && r.isClientVisible() && r.isVisible() && !r.finishing;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public WindowState getBelowMainWindowIfNeeded(Task task, ActivityRecord topRealVisibleActivity, WindowState freeformMainWindow) {
        ActivityRecord belowActivity = null;
        boolean isSpecalActivity = (topRealVisibleActivity == null || topRealVisibleActivity.mActivityComponent == null || topRealVisibleActivity.mActivityComponent.flattenToShortString() == null || !"com.android.bbkmusic".equals(topRealVisibleActivity.packageName) || !topRealVisibleActivity.mActivityComponent.flattenToShortString().endsWith("WidgetToTrackActivity")) ? false : true;
        if (isSpecalActivity) {
            belowActivity = topRealVisibleActivity;
        } else if (topRealVisibleActivity != null && topRealVisibleActivity.mActivityComponent != null && topRealVisibleActivity.mActivityComponent.flattenToShortString() != null && VivoFreeformUtils.SPECIAL_ACTIVITY_FOR_SHOW_GUIDE_FREEFORM.contains(topRealVisibleActivity.mActivityComponent.flattenToShortString())) {
            belowActivity = task.getActivityBelow(topRealVisibleActivity);
        }
        if (belowActivity != null && belowActivity.isVisible()) {
            WindowState window = findFullScreenApplicationMainWindow(belowActivity);
            if (window != null && window.isVisibleNow()) {
                return window;
            }
            WindowState candidate = belowActivity.findMainWindow(false);
            return candidate;
        }
        return freeformMainWindow;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dispatchResizeGuideMode(int mode, Task task) {
        IVivoTask instance;
        if (task != null && (instance = task.getVivoInjectInstance()) != null) {
            Bundle freeformShellState = instance.getFreeformShellState();
            int lastMode = freeformShellState.getInt("resize_guide_action", -1);
            if (lastMode != mode) {
                Bundle bundle = new Bundle();
                bundle.putInt("resize_guide_action", mode);
                instance.setFreeformShellState(bundle, true);
                VSlog.d(TAG, "dispatchResizeGuideMode " + mode + "   " + task);
                task.dispatchTaskInfoChangedIfNeeded(true);
                if (mode == 143) {
                    freeformShellState.remove("resize_guide_action");
                }
            }
        }
    }

    private WindowState findFullScreenApplicationMainWindow(ActivityRecord activity) {
        WindowState candidate = null;
        if (activity == null) {
            return null;
        }
        for (int i = activity.mChildren.size() - 1; i >= 0; i--) {
            WindowState win = (WindowState) activity.mChildren.get(i);
            int type = win.mAttrs.type;
            if (type == 2 && win.mAttrs.isFullscreen()) {
                if (win.mAnimatingExit) {
                    candidate = win;
                } else {
                    return win;
                }
            }
        }
        return candidate;
    }

    public void updateVivoFreeformGuide(Task task, VivoFreeformTaskInfo info) {
        Bundle bundle = new Bundle();
        bundle.putBoolean("key_vivofreeform_is_mini_mode", task.isVivoFreeformMiniWindowMode());
        bundle.putParcelable("key_vivofreeform_display_bounds", new Rect(info.mDisplayBounds));
        info.mExtra = bundle;
        onVivoFreeformStateChanged(5, info);
    }

    public void notifyVivoMiniFreeformChangeStatus(Task freeformTask, int operationType) {
        if (this.mGesturesPointerEventListener != null && freeformTask != null) {
            this.mGesturesPointerEventListener.notifyVivoMiniFreeformChangeStatus(freeformTask, operationType);
        }
    }

    public void dismissFreeformResizeGuideWhenTopChanged(WindowState freeformWindow) {
        VSlog.d(TAG, "[dismissFreeformResizeGuideWhenTopChanged] , freeformWindow = " + freeformWindow + ", mShowingFreeformGuideMainWindow = " + this.mShowingFreeformGuideMainWindow);
        try {
            dispatchResizeGuideMode(143, this.mShowingFreeformGuideMainWindow.getRootTask());
            this.mShowingFreeformGuideMainWindow = null;
        } catch (Exception e) {
            VSlog.e(TAG, "dismissFreeformResizeGuideWhenTopChanged e:" + e.getMessage());
        }
    }

    public List<Bundle> getVisibleFreeFormDefaultInfo(Bundle in) {
        if (in == null) {
            return null;
        }
        if (in.getBoolean("rotationChange")) {
            return this.mTaskBoundsHelper.getFreeformDefaultBoundsWhenOrientationChange(true, in.getInt("fromRotation"), in.getInt("toRotation"));
        }
        List<Bundle> results = new ArrayList<>();
        List<Bundle> bundles = this.mWmService.getVivoFreeformTasks();
        for (Bundle bundle : bundles) {
            ActivityTaskManager.RootTaskInfo rootTaskInfo = (ActivityTaskManager.RootTaskInfo) bundle.getParcelable("vivo_freeform_task_info", ActivityTaskManager.RootTaskInfo.class);
            if (rootTaskInfo != null && rootTaskInfo.visible) {
                Task rootTask = Task.fromWindowContainerToken(rootTaskInfo.token);
                int specialModeType = 0;
                if (rootTask != null && rootTask.mBindedWithGptMaskLayer) {
                    specialModeType = 1;
                }
                Rect displayBound = getFreeformDefaultBounds(bundle.getBoolean("is_freeform_landscape_mode"), bundle.getBoolean("is_freeform_mini_window_mode"), -1, specialModeType);
                Rect realBound = new Rect(displayBound);
                Bundle info = new Bundle();
                convertToRealBound(rootTaskInfo.token, displayBound, realBound, info);
                info.putParcelable("freeform_root_taskinfo", rootTaskInfo);
                results.add(info);
            }
        }
        return results;
    }

    void convertToRealBound(WindowContainerToken token, Rect displayBound, Rect outRealBound, Bundle bundle) {
        Task task = Task.fromWindowContainerToken(token);
        if (task == null || displayBound == null || outRealBound == null || displayBound.isEmpty()) {
            return;
        }
        outRealBound.set(displayBound);
        boolean isUnFoldStatus = VivoFreeformUtils.isFoldDev() && !"local:secondary".equals(this.mWmService.getDefaultDisplayContentLocked().getDisplayInfo().uniqueId);
        float scale = VivoFreeformUtils.updateFreeformScale(this.mWmService, null, outRealBound, new Rect(), isUnFoldStatus, task.getTopMostActivity(), false, false);
        if (bundle != null) {
            bundle.putFloat("pendingScale", scale);
            bundle.putParcelable("freeform_real_bound", outRealBound);
            bundle.putParcelable("freeform_display_bound", displayBound);
        }
        if (task.getVivoInjectInstance() == null) {
            return;
        }
        outRealBound.offsetTo(0, 0);
        task.getVivoInjectInstance().updateVivoFreeformTaskScaleIfNeed(outRealBound);
        boolean lessThanMiniFreeForm = this.mGesturesPointerEventListener.getHelper().isLessThanFreeformMiniWindowCritical(displayBound, this.mWmService.getDefaultDisplayRotation(), VivoFreeformUtils.isLandscapeFreeformMode(task.getTopRealVisibleActivity()));
        if (lessThanMiniFreeForm) {
            VivoFreeformTaskBoundsUtils.updateMiniFreeformTaskBounds(task, displayBound, false);
        } else {
            VivoFreeformTaskBoundsUtils.updateRegularFreeformTaskBounds(task, displayBound, false);
        }
    }

    public Rect getFreeformDefaultBoundsWhenOrientationChange(Task task, int fromRotation, int toRotation) {
        return this.mTaskBoundsHelper.getFreeformDefaultBoundsWhenOrientationChange(task, fromRotation, toRotation);
    }

    public void removeRotateTempBounds(Task task) {
        if (this.mTaskBoundsHelper != null) {
            this.mTaskBoundsHelper.removeRotateTempBounds(task);
        }
    }

    public void setVivoFreeFormPendingInfo(WindowContainerToken token, Bundle bundle) {
        Task task = Task.fromWindowContainerToken(token);
        if (task == null || task.getVivoInjectInstance() == null) {
            return;
        }
        this.mWmService.setPendingFreeformScale(bundle.getFloat("pendingScale", 0.75f));
        setPendingLandscapeFreeformMode(bundle.getBoolean("pendingLandscapeFreeForm", false));
        setPendingFreeformMiniWindowMode(bundle.getBoolean("pendingMiniFreeForm", false));
        Bundle newBundle = new Bundle();
        newBundle.putParcelable("startCropBound", (Parcelable) bundle.getParcelable("startCropBound", Rect.class));
        newBundle.putFloat("startDisplayRadius", bundle.getFloat("startDisplayRadius", task.getVivoInjectInstance().getFreeformCornerRadius() * getPendingFreeformScale()));
        newBundle.putFloat("startFrameScale", bundle.getFloat("startFrameScale"));
        newBundle.putParcelable("endRealBound", (Parcelable) bundle.getParcelable("endRealBound", Rect.class));
        newBundle.putParcelable("endDisplayBound", (Parcelable) bundle.getParcelable("endDisplayBound", Rect.class));
        VSlog.d(TAG, "set pending animation info, newBundle: " + newBundle);
        task.getVivoInjectInstance().setFreeformShellState(newBundle, true);
    }

    public void getVivoFreeFormPendingInfo(Bundle out) {
        if (out == null) {
            VSlog.d(TAG, "out bundle is invalid.");
            return;
        }
        WindowContainerToken token = (WindowContainerToken) out.getParcelable("token", WindowContainerToken.class);
        Task task = Task.fromWindowContainerToken(token);
        if (task == null || task.getVivoInjectInstance() == null) {
            VSlog.d(TAG, "task is invalid.");
            return;
        }
        Bundle state = task.getVivoInjectInstance().getFreeformShellState();
        out.clear();
        out.putAll(state);
        out.putFloat("pendingScale", this.mWmService.getPendingFreeformScale());
        VSlog.d(TAG, "get pending info: " + out);
    }

    public void toggleVivoFreeformMode(ActivityRecord activityRecord) {
        toggleVivoFreeformMode((IBinder) activityRecord.appToken);
    }

    public void toggleVivoFreeformMode(IBinder token) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                ActivityRecord r = ActivityRecord.forTokenLocked(token);
                if (r == null) {
                    VSlog.e(TAG, "toggleVivoFreeformMode: No activity record matching token=" + token);
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return;
                }
                Task rootTask = r.getRootTask();
                if (rootTask == null) {
                    VSlog.e(TAG, "toggleVivoFreeformMode: the activity doesn't have a root task : " + r);
                    WindowManagerService.resetPriorityAfterLockedSection();
                } else {
                    toggleVivoFreeformMode(rootTask, null, null);
                    WindowManagerService.resetPriorityAfterLockedSection();
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public void toggleToVivoFreeformMode(final ActivityOptions activityOptions) {
        final Task rootTask;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                final Bundle startInfo = activityOptions.getVivoFreeformStartInfo();
                if (startInfo != null && !startInfo.isEmpty()) {
                    int launchTaskId = startInfo.getInt("pending_task_id", -1);
                    if (launchTaskId != -1) {
                        rootTask = this.mWmService.mAtmService.mRootWindowContainer.anyTaskForId(launchTaskId, 0);
                    } else {
                        rootTask = null;
                    }
                    if (rootTask == null) {
                        VSlog.e(TAG, "toggleToVivoFreeformMode: doesn't have a root task : " + startInfo);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    } else if (!rootTask.isVisible()) {
                        this.mWmService.mAtmService.startActivityFromRecents(launchTaskId, activityOptions.toBundle());
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    } else {
                        rootTask.mLastNonFullscreenBounds = activityOptions.getLaunchBounds();
                        Runnable startCallBack = new Runnable() { // from class: com.android.server.wm.VivoFreeformWindowManager$$ExternalSyntheticLambda2
                            @Override // java.lang.Runnable
                            public final void run() {
                                VivoFreeformWindowManager.lambda$toggleToVivoFreeformMode$1(rootTask, activityOptions, startInfo);
                            }
                        };
                        toggleVivoFreeformMode(rootTask, startInfo, startCallBack);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                }
                VSlog.e(TAG, "toggleToVivoFreeformMode start info is empty");
                WindowManagerService.resetPriorityAfterLockedSection();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    static /* synthetic */ void lambda$toggleToVivoFreeformMode$1(Task rootTask, ActivityOptions activityOptions, Bundle startInfo) {
        rootTask.resize(activityOptions.getLaunchBounds(), 2, false);
        TaskDisplayArea taskDisplayArea = rootTask.getTaskDisplayArea();
        if (taskDisplayArea != null) {
            taskDisplayArea.updateVivoFreeformTaskInfo(rootTask, startInfo);
        }
    }

    public void toggleVivoFreeformMode(final Task rootTask, Bundle startInfo, final Runnable startCallback) throws Throwable {
        Bundle startInfo2;
        int targetWindowingMode;
        int type;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                try {
                    if (rootTask == null) {
                        VSlog.e(TAG, "toggleVivoFreeformMode: task is null ");
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                    if (!rootTask.inVivoFreeformWindowingMode() && rootTask.getWindowingMode() != 1 && !rootTask.inVivoMagicWindowingMode()) {
                        VSlog.e(TAG, "toggleVivoFreeformMode: You can only toggle between fullscreen and vivofreeform: " + rootTask);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                    if (rootTask.getTopResumedActivity() != null && rootTask.getTopResumedActivity().mActivityComponent.flattenToShortString().equals("com.vivo.smartmultiwindow/.floatlauncher.FreeFormFloatLauncherMain")) {
                        this.mWmService.mH.postDelayed(new Runnable() { // from class: com.android.server.wm.VivoFreeformWindowManager$$ExternalSyntheticLambda0
                            @Override // java.lang.Runnable
                            public final void run() {
                                this.f$0.lambda$toggleVivoFreeformMode$2();
                            }
                        }, 600L);
                        VSlog.d(TAG, "smartmultiwindow don't start to fullscreen.");
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                    Bundle startInfo3 = null;
                    if (rootTask.getTopVisibleActivity() == null) {
                        if (rootTask.inVivoFreeformWindowingMode() && (this.mVivoFreeformTaskController.getVivoFreeFormTaskSize(false) == 12 || !rootTask.isVisible())) {
                            rootTask.setWindowingMode(1);
                            rootTask.setBounds((Rect) null);
                        }
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                    VSlog.d(TAG, "toggleVivoFreeformMode rootTask:" + rootTask);
                    TransitionController controller = rootTask.mTransitionController;
                    Binder.getCallingPid();
                    if (rootTask.inVivoFreeformWindowingMode()) {
                        VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Maximize_Key", "toggleVivoFreeformMode maximize to fullscreen task:" + rootTask);
                        if (rootTask.isFreeformExitToFullscreenWithGesture()) {
                            startInfo2 = startInfo;
                            targetWindowingMode = 1;
                            type = 1504;
                        } else if (rootTask.isDoubleTapFreeformToFullScreen()) {
                            startInfo2 = startInfo;
                            targetWindowingMode = 1;
                            type = 1505;
                        } else {
                            startInfo2 = startInfo;
                            targetWindowingMode = 1;
                            type = 1503;
                        }
                    } else {
                        if (rootTask.getParent().inVivoFreeformWindowingMode()) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return;
                        }
                        if (startInfo != null) {
                            startInfo3 = startInfo;
                        } else if (rootTask.getVivoInjectInstance() != null) {
                            startInfo3 = rootTask.getVivoInjectInstance().getVivoFreeformStartInfo();
                        }
                        String entrance = startInfo3 != null ? startInfo3.getString("entrance_way") : "";
                        if (VivoFreeformTaskInfo.fromInsideSlide(entrance)) {
                            startInfo2 = startInfo3;
                            targetWindowingMode = 106;
                            type = 1507;
                        } else {
                            int type2 = 1506;
                            if (rootTask.getWindowingMode() == 1 && rootTask.isVisible()) {
                                type2 = 1500;
                            } else if (!VivoFreeformUtils.notSupportMultiVisibleFreeform(rootTask.getDisplayArea()) && "game_side_bar".equals(entrance)) {
                                type2 = 1500;
                            }
                            VSlog.d(TAG, "[toggleVivoFreeformMode] type = " + type2);
                            startInfo2 = startInfo3;
                            targetWindowingMode = 106;
                            type = type2;
                        }
                    }
                    try {
                        int collectingType = controller.getCollectingTransitionType();
                        if (controller.isCollecting() && (collectingType == 1103 || (collectingType == 1 && targetWindowingMode == 1 && rootTask.topRunningActivityLocked() != null && "com.android.camera/.CameraActivity".equals(rootTask.topRunningActivityLocked().mActivityComponent.flattenToShortString())))) {
                            controller.collect(rootTask);
                            rootTask.setWindowingMode(targetWindowingMode);
                        } else {
                            final Transition transition = new Transition(type, 0, controller, this.mWmService.mSyncEngine);
                            final int i = targetWindowingMode;
                            controller.startCollectOrQueue(transition, new TransitionController.OnStartCollect() { // from class: com.android.server.wm.VivoFreeformWindowManager$$ExternalSyntheticLambda1
                                public final void onCollectStarted(boolean z) {
                                    this.f$0.lambda$toggleVivoFreeformMode$3(rootTask, transition, i, startCallback, z);
                                }
                            });
                        }
                        WindowManagerService.resetPriorityAfterLockedSection();
                    } catch (Throwable th) {
                        th = th;
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                } catch (Throwable th2) {
                    th = th2;
                }
            } catch (Throwable th3) {
                th = th3;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$toggleVivoFreeformMode$2() {
        this.mWmService.mContext.sendBroadcast(new Intent("receiver_action_finish_self"));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$toggleVivoFreeformMode$3(Task rootTask, Transition transition, int targetWindowingMode, Runnable startCallback, boolean deferred) {
        requestToggleVivofreeformTransition(rootTask, transition, targetWindowingMode, startCallback);
    }

    private void requestToggleVivofreeformTransition(Task rootTask, Transition transition, int targetWindowingMode, Runnable startCallback) {
        if (rootTask.getWindowingMode() == targetWindowingMode) {
            VSlog.w(TAG, rootTask + " already in " + targetWindowingMode + ", so abort this transition: " + transition);
            transition.abort();
            return;
        }
        if (transition.mType == 1507) {
            rootTask.mTransitionController.collect(rootTask);
            rootTask.setWindowingMode(targetWindowingMode);
            if (startCallback != null) {
                startCallback.run();
            }
            RecentsAnimationController recentsAnimationController = rootTask.mWmService.getRecentsAnimationController();
            if (recentsAnimationController != null) {
                recentsAnimationController.addTaskToTargets(rootTask, (SurfaceAnimator.OnAnimationFinishedCallback) null);
                recentsAnimationController.setRequestFreeformTask(rootTask);
                return;
            } else {
                if (!transition.isStarted()) {
                    rootTask.mTransitionController.requestStartTransition(transition, rootTask, (RemoteTransition) null, (TransitionRequestInfo.DisplayChange) null);
                    transition.setReady(rootTask, true);
                    return;
                }
                return;
            }
        }
        rootTask.mTransitionController.requestStartTransition(transition, rootTask, (RemoteTransition) null, (TransitionRequestInfo.DisplayChange) null);
        rootTask.mTransitionController.collect(rootTask);
        if (transition.mType == 1503 || transition.mType == 1505 || transition.mType == 1504) {
            Task task = rootTask.getTaskDisplayArea() != null ? rootTask.getTaskDisplayArea().getTopRootTaskInWindowingMode(1) : null;
            if (task != null && task.isVisible() && !task.isActivityTypeHome()) {
                this.mWmService.mTaskSnapshotController.recordSnapshot(task);
            }
        }
        rootTask.setWindowingMode(targetWindowingMode);
        if (targetWindowingMode == 1) {
            rootTask.setBounds((Rect) null);
        } else if (WindowConfiguration.isVivoFreeformWindowingMode(targetWindowingMode) && startCallback != null) {
            startCallback.run();
        }
        transition.setReady(rootTask, true);
    }

    public void resizeTaskForVivoFreeform(int taskId, Rect taskBounds) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                int offsetX = taskBounds.left;
                int offsetY = taskBounds.top;
                Rect bounds = new Rect(taskBounds);
                bounds.offset(offsetX, offsetY);
                VSlog.d(TAG, "resizeTaskForVivoFreeform:taskId = " + taskId + ", taskBounds = " + taskBounds);
                this.mWmService.mAtmService.resizeTask(taskId, taskBounds, 1);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public boolean isUnFoldableState() {
        return this.mGesturesPointerEventListener.helper.mUnFoldableState;
    }

    public VivoFreeformTaskController getVivoFreeformTaskController() {
        return this.mVivoFreeformTaskController;
    }

    /* JADX WARN: Removed duplicated region for block: B:289:0x05ab  */
    /* JADX WARN: Removed duplicated region for block: B:310:0x062f  */
    /* JADX WARN: Removed duplicated region for block: B:318:0x0672 A[ADDED_TO_REGION] */
    /* JADX WARN: Removed duplicated region for block: B:331:0x06cb  */
    /* JADX WARN: Removed duplicated region for block: B:456:0x05db A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:465:0x0670 A[ADDED_TO_REGION, REMOVE, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:469:0x06c8 A[ADDED_TO_REGION, REMOVE, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:473:0x0766 A[ADDED_TO_REGION, REMOVE, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    java.util.ArrayList<com.android.server.wm.Transition.ChangeInfo> calculateTargetsForVivoFreeform(java.util.ArrayList<com.android.server.wm.Transition.ChangeInfo> r22, com.android.server.wm.Transition r23) {
        /*
            Method dump skipped, instructions count: 1974
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoFreeformWindowManager.calculateTargetsForVivoFreeform(java.util.ArrayList, com.android.server.wm.Transition):java.util.ArrayList");
    }

    public Rect getScreenSize(int fromRotation, int toRotation) {
        return this.mTaskBoundsHelper.getScreenSize(fromRotation, toRotation);
    }

    public void dismissResizeGuideIfNeed() {
        if (this.mShowingFreeformGuideTask != null) {
            if (this.mIsShowingFreeformCornerResizeGuide || this.mIsShowingFreeformSideResizeGuide || this.mIsShowingFreeformIndicatorMoveGuide || this.mIsShowingFreeformUpSlideCloseGuide) {
                VSlog.d(TAG, "dismissResizeGuideIfNeed " + this.mShowingFreeformGuideTask);
                removeShowingFreeformResizeGuide(this.mShowingFreeformGuideTask);
            }
        }
    }

    public void notifyUserSwitchComplete() {
        if (this.mGesturesPointerEventListener != null && this.mGesturesPointerEventListener.mMiniFreeformGestureHelper != null) {
            this.mGesturesPointerEventListener.mMiniFreeformGestureHelper.notifyUserSwitchComplete();
        }
    }

    private void hideInputMethodForMultiWindow(String reason) {
        InputMethodManagerInternal inputMethodManagerInternal;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                DisplayContent displayContent = this.mWmService.getDefaultDisplayContentLocked();
                if (displayContent != null && displayContent.mImeLayeringTarget != null && displayContent.mInputMethodWindow != null && displayContent.mInputMethodWindow.isVisible() && (inputMethodManagerInternal = (InputMethodManagerInternal) LocalServices.getService(InputMethodManagerInternal.class)) != null) {
                    inputMethodManagerInternal.hideAllInputMethods(12, 0);
                    VSlog.d(TAG, "hideInputMethodForMultiWindow for " + reason);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public boolean isInMiniFreeformDraggingMode() {
        return this.mGesturesPointerEventListener.mMiniFreeformGestureHelper.mIsDragging;
    }
}
