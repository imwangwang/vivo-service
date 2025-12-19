package com.android.server.wm;

import android.animation.Animator;
import android.animation.ValueAnimator;
import android.app.ActivityManager;
import android.app.ActivityTaskManager;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Point;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Message;
import android.os.SystemProperties;
import android.os.Trace;
import android.os.UserManager;
import android.provider.Settings;
import android.util.Pair;
import android.util.VivoFreeformUtil;
import android.view.Choreographer;
import android.view.GestureDetector;
import android.view.InsetsSource;
import android.view.InsetsState;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.SurfaceControl;
import android.view.VelocityTracker;
import android.view.WindowInsets;
import android.view.WindowManagerPolicyConstants;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.PathInterpolator;
import android.view.animation.ScaleAnimation;
import android.view.animation.Transformation;
import com.android.server.LocalServices;
import com.android.server.inputmethod.InputMethodManagerInternal;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.SurfaceAnimator;
import com.android.server.wm.VivoFreeFormGestureAnimationController;
import com.android.server.wm.VivoFreeFormGestureAnimationHelper;
import com.vivo.services.proxcali.GameSdkInfoListener;
import com.vivo.services.rms.display.SceneManager;
import com.vivo.smartmultiwindow.IVivoSmartMultiWindowHelper;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import vivo.app.springkit.waterslide.listener.WaterSlideAnimHandler;
import vivo.app.vivofreeform.VivoFreeformDebugConfig;
import vivo.app.vivofreeform.VivoFreeformJankManager;
import vivo.app.vivofreeform.VivoFreeformTaskInfo;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeformGesturesPointerEventListener implements WindowManagerPolicyConstants.PointerEventListener, Handler.Callback {
    private static final int DRAW_MESSAGE = 0;
    private static final int FILL_IN_AND_START_ANIM_MESSAGE = 1;
    private static final int FREEFORM_ANIMATION_MINI_SCALE_TO_REGULAR = 2;
    private static final int FREEFORM_ANIMATION_NONE = 0;
    private static final int FREEFORM_ANIMATION_REGULAR_SCALE_TO_MINI = 1;
    private static final int FREEFORM_CANCEL_TIPS_SHOW = 0;
    private static final int FREEFORM_CLEAR_RESIZE_BORDER = 2;
    private static final int FREEFORM_CLEAR_RESIZE_BORDER_NO_ANIM = 8;
    public static final int FREEFORM_MAX_WINDOW_MODE_TIPS_SHOW = 3;
    public static final int FREEFORM_MINI_WINDOW_MODE_TIPS_SHOW = 7;
    public static final int FREEFORM_REGULAR_WINDOW_MODE_TIPS_SHOW = 6;
    private static final int FREEFORM_SHOW_LIMIT_BORDER = 12;
    private static final int FREEFORM_SHOW_RESIZE_BORDER = 1;
    private static final int FREEFORM_SHOW_RESIZE_BORDER_NO_ANIM = 5;
    public static final int FREEFORM_WINDOW_MODE_TIPS_HIDE = 4;
    public static final int FREEFORM_WINDOW_MODE_TIPS_HIDE_NO_ANIM = 5;
    private static final int FREE_FORM_MAX_GUIDE_MODE_TOTAL_TIMES = 3;
    private static final String FREE_FORM_MAX_WINDOW_GUIDE_TIMES_KEY = "freeform_max_window_guide_times";
    private static final boolean IS_FREE_RESIZE_ENABLED = SystemProperties.getBoolean("persist.wm.debug.vivofreeform_free_resizing", false);
    private static final String REBOUND_ANIMATION_END_TAG = "reboundAnimationEnd";
    private static final String TAG = "VivoFreeformGesturesPointerEventListener";
    public VivoFreeformGesturesHelper helper;
    private Task mBelowFreeFormTask;
    private Handler mBgHandler;
    private HandlerThread mBgThread;
    private float mCurrentX;
    private float mCurrentY;
    private final VivoFreeFormDragIndicatorHelper mDragIndicatorHelper;
    private boolean mFinalInFullscreenRegion;
    private Task mFreeFormTask;
    VivoFreeFormAnimationAdapter mGestureAnimAdapter;
    VivoFreeFormGestureAnimationController mGestureAnimationController;
    VivoFreeFormGestureController mGestureController;
    private float mLastX;
    private float mLastY;
    private Surface mMaximizeIndicatorSurface;
    private SurfaceControl mMaximizeIndicatorSurfaceControl;
    private boolean mMaximizeIndicatorSurfaceDrawn;
    private Surface mMaximizeLineSurface;
    private SurfaceControl mMaximizeLineSurfaceControl;
    private boolean mMaximizeLineSurfaceDrawn;
    private GestureDetector mMiniFreeformGestureDetector;
    VivoMiniFreeformGestureHelper mMiniFreeformGestureHelper;
    private Surface mMinimizeIndicatorSurface;
    private SurfaceControl mMinimizeIndicatorSurfaceControl;
    private boolean mMinimizeIndicatorSurfaceDrawn;
    private final PackageManager mPackageManager;
    int mRotation;
    private ActivityRecord mSlidingTargetActvity;
    private boolean mTouchDownFreeFormMinimizeView;
    private final UserManager mUserManager;
    private VelocityTracker mVelocityTracker;
    private float mWidthHeightRatio;
    private final WindowManagerService mWmService;
    private boolean mCanCount = false;
    private boolean mIsFreeFormGuideShowing = false;
    private int mCurrentMaxWindowTimes = -1;
    final Rect mBound = new Rect();
    public final Rect mScaledBound = new Rect();
    public final Rect mResizedBound = new Rect();
    protected final Rect mScaleRealtimeRect = new Rect();
    private final Rect mResizedEndRect = new Rect();
    private final Rect mMaximizeDampSizeRect = new Rect();
    private final Rect mMinimizeDampSizeRect = new Rect();
    public float mFreeFormScale = 1.0f;
    private final SurfaceControl.Transaction mGestureTransaction = new SurfaceControl.Transaction();
    private boolean mInResizeMode = false;
    private boolean mExitResizeModeToResize = false;
    private boolean mAttainMaximum = false;
    private boolean mAttainMinimum = false;
    private boolean mAttainMinRebound = false;
    protected ActivityRecord mFreeformTopActivity = null;
    private ActivityRecord mFullscreenActivity = null;
    private final Rect mDisplayFrame = new Rect();
    private final Rect mDisplayContentFrame = new Rect();
    private final int[] mTmpFreeFormLimitSize = new int[4];
    private Direction mResizeDirection = null;
    boolean mInClearState = false;
    private Rect mStoredStartDragBound = new Rect();
    private boolean mFullScreenAnimationHasShow = false;
    private boolean mIsLandscapeFreeformInResize = false;
    private int mFreeformTipShowCount = 0;
    private String mFreeformState = "";
    private long mResizeHandle = -1;
    private boolean mIsFreeformInDragMode = false;
    private boolean mIsCancelDampReboundResize = false;
    public boolean mIsDragResizeAnimRunning = false;
    private boolean hasDismissMiniGuide = false;
    private boolean mInBottomBarRect = false;
    private boolean mUpSlideFastDelete = false;
    public boolean mIsDragDeleteUpSlide = false;
    private float mDownY = 0.0f;
    private float mDownX = 0.0f;
    private float mGestureScale = 1.0f;
    private boolean mIsUpSlideDeleting = false;
    private boolean mIsImeTargetFreeform = false;
    private boolean mIsUserAMonkey = false;
    private boolean mIsNeedShowFreeformGuideWhenActionUp = false;

    enum Direction {
        LEFT,
        BOTTOM,
        RIGHT,
        LEFTBOTTOM,
        RIGHTBOTTOM
    }

    public void setDragResizeAnimStatus(boolean isRunning) {
        this.mIsDragResizeAnimRunning = isRunning;
    }

    public boolean isDragResizeAnimRunning(Task freeformTask) {
        if (freeformTask == null || this.mFreeFormTask == null || freeformTask.mTaskId != this.mFreeFormTask.mTaskId) {
            VSlog.d(TAG, "isDragResizeAnimRunning:" + freeformTask + " is not the same as " + this.mFreeFormTask);
            this.mIsDragResizeAnimRunning = false;
        }
        return this.mIsDragResizeAnimRunning;
    }

    VivoFreeformGesturesPointerEventListener(WindowManagerService service) {
        this.mWmService = service;
        this.mPackageManager = this.mWmService.mContext.getPackageManager();
        this.mUserManager = (UserManager) this.mWmService.mContext.getSystemService("user");
        this.mGestureController = new VivoFreeFormGestureController(this.mWmService, this);
        this.mDragIndicatorHelper = new VivoFreeFormDragIndicatorHelper(this, this.mWmService);
        this.mGestureAnimationController = new VivoFreeFormGestureAnimationController(this, this.mWmService);
        this.mMiniFreeformGestureHelper = new VivoMiniFreeformGestureHelper(this.mWmService, this, this.mGestureAnimationController);
        this.mMiniFreeformGestureDetector = new GestureDetector(this.mWmService.mContext, this.mMiniFreeformGestureHelper.mGestureListener);
        this.helper = new VivoFreeformGesturesHelper(this.mWmService, this, this.mMiniFreeformGestureHelper);
        this.helper.initializeDimensionValuesIfNeeded();
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    @Override // android.os.Handler.Callback
    public boolean handleMessage(Message message) {
        switch (message.what) {
            case 0:
                synchronized (this) {
                    if (this.mBgHandler != null) {
                        this.mBgHandler.removeMessages(0);
                    }
                    fillInMaximizeIndicatorSurface();
                }
                return true;
            case 1:
                synchronized (this) {
                    if (this.mBgHandler != null) {
                        this.mBgHandler.removeMessages(1);
                    }
                    fillInMaximizeIndicatorSurface();
                    startMaximizeIndicatorAndLineAnimation();
                }
                return true;
            default:
                return true;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:36:0x00e9  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean isValidGestureResizeMode(android.graphics.Rect r23, android.view.MotionEvent r24, com.android.server.wm.WindowState r25) {
        /*
            Method dump skipped, instructions count: 879
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoFreeformGesturesPointerEventListener.isValidGestureResizeMode(android.graphics.Rect, android.view.MotionEvent, com.android.server.wm.WindowState):boolean");
    }

    private void setFreeformResizeBorder(Direction resizeDirection, WindowState windowState) {
        setFreeformResizeBorder(resizeDirection, windowState, true);
    }

    private void setFreeformResizeBorder(Direction resizeDirection, WindowState windowState, boolean showAnim) {
        try {
            this.helper.showResizeBorder(showAnim, this.mFreeFormTask);
        } catch (Exception e) {
            VSlog.e(TAG, "setFreeformResizeBorder e:" + e.getMessage());
        }
        this.mInResizeMode = true;
        this.mResizeDirection = resizeDirection;
        if (windowState != null && windowState.getTask() != null && windowState.getTask().getVivoInjectInstance() != null) {
            windowState.getTask().getVivoInjectInstance().setFreeformDragResizing(true);
        }
        this.mAttainMinimum = false;
        this.mAttainMaximum = false;
        this.mAttainMinRebound = false;
    }

    public void setFreeformResizeLimitedBorder(boolean minLimited) {
        try {
            ActivityRecord freeformTopActivity = this.mFreeformTopActivity;
            if (VivoFreeformUtil.DEBUG) {
                VSlog.d(TAG, "draw limited border minLimited: " + minLimited);
            }
            if ((FtBuild.getRomVersion() >= 13.0f && VivoFreeformUtils.isFreeformMiniLauncherActivity(freeformTopActivity)) || FtBuild.isOverSeas()) {
                this.helper.showLimitedResizeBorder(this.mFreeFormTask);
                return;
            }
            this.mAttainMinimum = minLimited;
            this.mAttainMaximum = !minLimited;
            this.mAttainMinRebound = false;
        } catch (Exception e) {
            VSlog.e(TAG, "setFreeformResizeLimitedBorder e:" + e.getMessage());
        }
    }

    private void clearFreeformResizeBorderAndGestureLeash() {
        clearFreeformResizeBorderAndGestureLeash("");
    }

    private void clearFreeformResizeBorderAndGestureLeash(String where) {
        clearFreeformResizeBorder(!this.mUpSlideFastDelete);
        this.mInResizeMode = false;
        this.mResizeDirection = null;
        ActivityRecord freeformTopActivity = this.mFreeformTopActivity;
        WindowState windowState = freeformTopActivity != null ? freeformTopActivity.findMainWindow() : null;
        if (windowState != null && windowState.getTask() != null && windowState.getTask().getVivoInjectInstance() != null) {
            windowState.getTask().getVivoInjectInstance().setFreeformDragResizing(false);
        }
        VSlog.d(TAG, "Clear freeform resize border and gesture leash.");
        Task rootTask = freeformTopActivity != null ? freeformTopActivity.getRootTask() : null;
        if ((this.mAttainMinimum && (VivoFreeformUtils.sIsPadDevice || FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14())) || freeformTopActivity == null || rootTask == null || rootTask.getAnimationLeash() == null || rootTask.mSurfaceAnimator.getAnimationType() != 32768) {
            return;
        }
        VSlog.d(TAG, "clearFreeformResizeBorderAndGestureLeash where:" + where + "mUpSlideFastDelete:" + this.mUpSlideFastDelete);
        if (this.mIsFreeformInDragMode) {
            if (!this.mUpSlideFastDelete || where == null || !"normalGestureUp".equals(where)) {
                clearGestureAnimLeash(rootTask);
                this.mIsFreeformInDragMode = false;
            }
        }
    }

    private void clearGestureAnimLeash(Task rootTask) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                VSlog.d(TAG, "onFreeFormGestureAnimationFinished is called.");
                if (rootTask.mSurfaceAnimator.getAnimationType() == 32768 && (rootTask.mSurfaceAnimator.getAnimation() instanceof VivoFreeFormAnimationAdapter)) {
                    rootTask.updateShadowsRadiusForVivoFreeform(rootTask.mSurfaceAnimator.mAnimatable.getSyncTransaction());
                    ((VivoFreeFormAnimationAdapter) rootTask.mSurfaceAnimator.getAnimation()).onFreeFormGestureAnimationFinished();
                    rootTask.forAllWindows(new Consumer() { // from class: com.android.server.wm.VivoFreeformGesturesPointerEventListener$$ExternalSyntheticLambda1
                        @Override // java.util.function.Consumer
                        public final void accept(Object obj) {
                            ((WindowState) obj).onExitAnimationDone();
                        }
                    }, true);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void clearLeashForAnim(Task rootTask) {
        clearGestureAnimLeash(rootTask);
    }

    private Task updateTargetFreeformTaskIfNeed(MotionEvent motionEvent) {
        List<VivoFreeformTask> visibleFreeformTasks = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVisibleVivoFreeformTasks();
        Task currentVivoFreeformTask = this.mFreeFormTask;
        while (true) {
            if (!visibleFreeformTasks.isEmpty()) {
                VivoFreeformTask temp = visibleFreeformTasks.get(visibleFreeformTasks.size() - 1);
                visibleFreeformTasks.remove(temp);
                if (temp.getTask() != currentVivoFreeformTask && currentVivoFreeformTask != null && currentVivoFreeformTask.getDisplayArea() != null) {
                    Rect currentTaskDisplayBounds = new Rect();
                    Rect nextTaskDisplayBounds = new Rect();
                    int x = (int) motionEvent.getX();
                    int y = (int) motionEvent.getY();
                    currentTaskDisplayBounds.set(VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTaskDisplayBounds(currentVivoFreeformTask));
                    nextTaskDisplayBounds.set(temp.getDisplayBounds());
                    if (!currentTaskDisplayBounds.contains(x, y) && nextTaskDisplayBounds.contains(x, y) && temp.getTask().isVivoFreeformMiniWindowMode()) {
                        Task task = temp.getTask();
                        currentVivoFreeformTask = task;
                        this.mFreeFormTask = task;
                        break;
                    }
                    if (currentVivoFreeformTask.isVivoFreeformMiniWindowMode() && !currentTaskDisplayBounds.contains(x, y) && nextTaskDisplayBounds.contains(x, y) && currentVivoFreeformTask.getDisplayArea().getFocusedRootTask() == temp.getTask()) {
                        currentVivoFreeformTask.getDisplayArea().positionChildAt(Integer.MAX_VALUE, temp.getTask(), true);
                    }
                }
            } else {
                break;
            }
        }
        VSlog.d(TAG, "updateTargetFreeformTaskIfNeed freeFormTask:" + currentVivoFreeformTask);
        return currentVivoFreeformTask;
    }

    private void updateFreeformWindowInfo(MotionEvent motionEvent, int x, int y) {
        if (this.mWmService.isVivoFreeformFeatureSupport() && this.mWmService.mRoot.hasVivoFreeformTask()) {
            this.mTouchDownFreeFormMinimizeView = this.helper.hasOtherWinOverlay(x, y, "FreeFormMinimizeView");
            if (this.mGestureAnimationController.isDampReboundSpringAnimationRunning()) {
                VSlog.d(TAG, "damp rebound spring animation is running");
                this.mInResizeMode = false;
                return;
            }
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    DisplayContent dc = this.mWmService.getDefaultDisplayContentLocked();
                    WindowContainer animatingContainer = dc.getAnimatingContainer(4, -1);
                    boolean noNeedSkip = (animatingContainer == null || animatingContainer.mSurfaceAnimator == null || animatingContainer.mSurfaceAnimator.getAnimationType() != 32768) ? false : true;
                    boolean isMiniFreeformShowAnimating = this.mGestureAnimationController.isMiniFreeformShowAnimatorRunning(animatingContainer);
                    if (!isMiniFreeformShowAnimating && !this.mMiniFreeformGestureHelper.mIsSlideAnimationFlingRunning && !this.mIsUpSlideDeleting) {
                        if (noNeedSkip) {
                            VSlog.d(TAG, "scale animating   " + animatingContainer);
                            if ((animatingContainer instanceof Task) && animatingContainer.inVivoFreeformWindowingMode()) {
                                TaskDisplayArea displayArea = animatingContainer.getTaskDisplayArea();
                                Rect displayBounds = displayArea != null ? displayArea.getVivoFreeformTaskDisplayBounds(animatingContainer.asTask()) : new Rect();
                                if (displayBounds != null && !displayBounds.isEmpty()) {
                                    VSlog.d(TAG, "updateFreeformWindowInfo  update position " + displayBounds);
                                    animatingContainer.getSyncTransaction().setPosition(animatingContainer.getSurfaceControl(), displayBounds.left, displayBounds.top);
                                }
                            }
                            animatingContainer.cancelAnimation();
                        } else if (animatingContainer != null && animatingContainer.inVivoFreeformWindowingMode() && (animatingContainer instanceof Task)) {
                            VSlog.d(TAG, "App is transition animating: " + animatingContainer);
                            this.mInResizeMode = false;
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return;
                        }
                        WindowManagerService.resetPriorityAfterLockedSection();
                        Task freeFormTask = this.mWmService.mRoot.getTopVivoFreeformTask();
                        this.mFreeFormTask = freeFormTask;
                        if (freeFormTask != null && freeFormTask.getVivoInjectInstance() != null) {
                            if (freeFormTask.getVivoInjectInstance().isShellTaskPositioning()) {
                                VSlog.d(TAG, "shell positioning, cancel scale for task : #" + freeFormTask.mTaskId);
                                return;
                            } else if (freeFormTask.getVivoInjectInstance().isVivoFreeformImeAnimPositioning()) {
                                VSlog.d(TAG, "ime anim positioning, cancel scale for task : #" + freeFormTask.mTaskId);
                                return;
                            }
                        }
                        try {
                            VSlog.d(TAG, "updateFreeformWindowInfo freeformTask: " + freeFormTask);
                        } catch (Exception e) {
                            VSlog.e(TAG, "updateFreeformWindowInfo", e);
                        }
                        if (freeFormTask != null && freeFormTask.getDisplayArea() != null) {
                            TransitionController transitionController = this.mWmService.mAtmService.getTransitionController();
                            if (transitionController.inTransition(freeFormTask)) {
                                VSlog.d(TAG, "App is in transition:" + freeFormTask);
                                return;
                            }
                            Task freeFormTask2 = updateTargetFreeformTaskIfNeed(motionEvent);
                            this.mFreeFormTask = freeFormTask2;
                            ActivityRecord topRealVisibleActivity = freeFormTask2.getTopRealVisibleActivity();
                            WindowState freeformMainWindow = topRealVisibleActivity != null ? topRealVisibleActivity.findMainWindow() : null;
                            this.mBound.setEmpty();
                            freeFormTask2.getBounds(this.mBound);
                            this.mScaledBound.set(freeFormTask2.getTaskDisplayArea().getVivoFreeformTaskDisplayBounds(freeFormTask2));
                            this.mStoredStartDragBound.set(this.mScaledBound);
                            this.mResizedBound.set(this.mScaledBound);
                            this.mScaleRealtimeRect.set(this.mScaledBound);
                            this.mWidthHeightRatio = this.mScaledBound.width() / this.mScaledBound.height();
                            this.mFreeFormScale = freeFormTask2.getDisplayArea().getVivoFreeformTaskScale(freeFormTask2);
                            if (VivoFreeformUtil.DEBUG) {
                                VSlog.d(TAG, "updateFreeformWindowInfo taskBounds: " + this.mBound + "  mFreeFormScale " + this.mFreeFormScale + "  displayBounds = " + this.mScaledBound);
                            }
                            addFreeformMainWindow(freeformMainWindow, motionEvent, new Rect(this.mScaledBound));
                            if (FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14()) {
                                this.mMiniFreeformGestureHelper.updateMiniFreeformWindowInfo(freeformMainWindow, motionEvent, new Rect(this.mScaledBound));
                            }
                            this.mMaximizeDampSizeRect.set(this.mScaledBound.right - this.mTmpFreeFormLimitSize[2], this.mScaledBound.top, this.mScaledBound.left + this.mTmpFreeFormLimitSize[2], this.mScaledBound.top + this.mTmpFreeFormLimitSize[3]);
                            this.mMinimizeDampSizeRect.set(this.mScaledBound.right - this.mTmpFreeFormLimitSize[0], this.mScaledBound.top, this.mScaledBound.left + this.mTmpFreeFormLimitSize[0], this.mScaledBound.top + this.mTmpFreeFormLimitSize[1]);
                            if (freeformMainWindow != null && freeformMainWindow.mActivityRecord != null) {
                                boolean inMiniFreeform = this.mWmService.isVivoFreeformMiniWindowMode(freeformMainWindow.mActivityRecord.appToken);
                                this.mGestureController.setInMiniFreeformOnActionDown(inMiniFreeform);
                            }
                            this.mGestureController.resetDampVectorRecord();
                            return;
                        }
                        return;
                    }
                    VSlog.d(TAG, "mini freeform animation running:" + isMiniFreeformShowAnimating + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.mMiniFreeformGestureHelper.mIsSlideAnimationFlingRunning + ", mIsUpSlideDeleting:" + this.mIsUpSlideDeleting);
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return;
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        }
        this.mInResizeMode = false;
    }

    private void addFreeformMainWindow(WindowState freeformMainWindow, MotionEvent motionEvent, Rect scaledBound) {
        if (freeformMainWindow != null && freeformMainWindow.isVisibleNow() && freeformMainWindow.mActivityRecord != null) {
            if (freeformMainWindow.getDisplayContent() != null) {
                this.mRotation = freeformMainWindow.getDisplayContent().getRotation();
            }
            this.mFreeformTopActivity = freeformMainWindow.mActivityRecord;
            ActivityRecord freeformTopActivity = this.mFreeformTopActivity;
            int specialMode = (freeformMainWindow.getRootTask() == null || !freeformMainWindow.getRootTask().mBindedWithGptMaskLayer) ? 0 : 1;
            VSlog.d(TAG, "set freeformTopActivity: " + freeformTopActivity + "  specialMode = " + specialMode);
            if (!isValidGestureResizeMode(new Rect(scaledBound), motionEvent, freeformMainWindow)) {
                return;
            }
            this.mGestureController.populateDisplayContentFrame(freeformTopActivity.getDisplayContent(), this.mDisplayFrame, this.mDisplayContentFrame);
            this.mBelowFreeFormTask = this.mGestureController.getCurrentBelowFreeFormTask(freeformTopActivity.getDisplayArea());
            this.mFullscreenActivity = this.mBelowFreeFormTask != null ? this.mBelowFreeFormTask.topRunningActivity() : null;
            this.helper.getFreeFormLimitSize(this.mTmpFreeFormLimitSize, this.mRotation, VivoFreeformUtils.isLandscapeFreeformMode(freeformTopActivity), specialMode);
            this.mIsLandscapeFreeformInResize = (freeformTopActivity.getRootTask() == null || freeformTopActivity.getTaskDisplayArea() == null || !freeformTopActivity.getTaskDisplayArea().isVivoLandscapeFreeformMode(freeformTopActivity.getRootTask())) ? false : true;
        }
        if (FtBuild.getRomVersion() >= 13.0f || this.mWmService.isPadDevice() || VivoFreeformUtils.isFos14()) {
            this.helper.updateFreeFormTaskBoundInfoWhenDown(this.mBound);
        }
    }

    private void createGestureLeash() {
        ActivityRecord fullscreenActivity;
        createGestureLeashLocked(this.mFreeFormTask);
        if (this.mFreeformTopActivity != null) {
            if ((VivoFreeformUtils.sIsPadDevice || FtBuild.getRomVersion() >= 13.0f) && (fullscreenActivity = this.mFullscreenActivity) != null) {
                if (fullscreenActivity.getParent() != null) {
                    createFullscreenIndicatorSurface();
                } else {
                    String msg = fullscreenActivity.shortComponentName != null ? "got a orphaned activity when createLeash: " + fullscreenActivity.shortComponentName : "got a orphaned activity when createLeash: ";
                    VSlog.d(TAG, msg);
                }
            }
        }
    }

    public void createLeashForAnim(Task freeformTask, Point position) {
        createGestureLeashLocked(freeformTask, position);
    }

    private void createGestureLeashLocked(Task freeformTask) {
        createGestureLeashLocked(freeformTask, null);
    }

    private void createGestureLeashLocked(Task freeformTask, Point position) {
        if (freeformTask == null) {
            return;
        }
        VivoFreeFormAnimationAdapter vivoFreeFormAnimationAdapter = new VivoFreeFormAnimationAdapter(this, freeformTask.getPendingTransaction());
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Task root = freeformTask.getRootTask();
                if (root == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return;
                }
                root.startAnimation(root.getPendingTransaction(), vivoFreeFormAnimationAdapter, false, 32768, (SurfaceAnimator.OnAnimationFinishedCallback) null);
                if (root.getAnimationLeash() != null && root.getAnimationLeash().isValid()) {
                    if (position == null) {
                        position = new Point();
                        if (root.getTaskDisplayArea() != null) {
                            Rect displayBounds = root.getTaskDisplayArea().getVivoFreeformTaskDisplayBounds(root);
                            position.set(displayBounds.left, displayBounds.top);
                        }
                    }
                    root.getPendingTransaction().setPosition(root.getAnimationLeash(), position.x, position.y);
                    root.getPendingTransaction().apply();
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    private void createIndicatorSurface() {
        SurfaceControl minimizeIndicatorSurfaceControl = this.mMinimizeIndicatorSurfaceControl;
        if (minimizeIndicatorSurfaceControl != null && minimizeIndicatorSurfaceControl.isValid()) {
            this.mGestureTransaction.remove(minimizeIndicatorSurfaceControl);
            applyTransaction();
            this.mMinimizeIndicatorSurfaceControl = null;
            VSlog.d(TAG, "try to createIndicatorSurface and mMinimizeIndicatorSurfaceControl isn't null");
        }
        Task freeFormTask = this.mFreeFormTask;
        if (freeFormTask == null) {
            VSlog.e(TAG, "createIndicatorSurface(): mFreeFormTask is null");
            return;
        }
        try {
            Pair<SurfaceControl, Surface> indicators = this.mDragIndicatorHelper.createFreeFormGestureIndicator(freeFormTask.getDisplayContent(), freeFormTask.getSurfaceControl(), false, "FreeformScaleIndicator", "Freeform.ScaleIndicator", new Point(this.mBound.width(), this.mBound.height()));
            if (indicators != null) {
                this.mMinimizeIndicatorSurfaceControl = (SurfaceControl) indicators.first;
                this.mMinimizeIndicatorSurface = (Surface) indicators.second;
                this.mGestureTransaction.setLayer(this.mMinimizeIndicatorSurfaceControl, Integer.MAX_VALUE).setMatrix(this.mMinimizeIndicatorSurfaceControl, this.mFreeFormScale, 0.0f, 0.0f, this.mFreeFormScale);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "createIndicatorSurface(): ", e);
        }
    }

    private void createFullscreenIndicatorSurface() {
        SurfaceControl maximizeIndicatorSurfaceControl = this.mMaximizeIndicatorSurfaceControl;
        if (maximizeIndicatorSurfaceControl != null && maximizeIndicatorSurfaceControl.isValid()) {
            this.mGestureTransaction.remove(maximizeIndicatorSurfaceControl);
            applyTransaction();
            this.mMaximizeIndicatorSurfaceControl = null;
            VSlog.d(TAG, "try to reCreateFullscreenIndicatorSurface and mMaximizeIndicatorSurfaceControl isn't null");
        }
        Task belowFreeFormTask = this.mBelowFreeFormTask;
        Task freeFormTask = this.mFreeFormTask;
        if (belowFreeFormTask == null || freeFormTask == null) {
            return;
        }
        try {
            DisplayContent belowTaskDisplayContent = belowFreeFormTask.getDisplayContent();
            SurfaceControl taskParentSurfaceControl = freeFormTask.getParentSurfaceControl();
            SurfaceControl taskSurfaceControl = freeFormTask.getSurfaceControl();
            Pair<SurfaceControl, Surface> fullScreenIndicators = this.mDragIndicatorHelper.createFreeFormGestureIndicator(belowTaskDisplayContent, taskParentSurfaceControl, true, "FreeformFullscreenIndicator", "Freeform.FullscreenIndicator", new Point(this.mDisplayFrame.width(), this.mDisplayFrame.height()));
            if (fullScreenIndicators != null) {
                this.mMaximizeIndicatorSurfaceControl = (SurfaceControl) fullScreenIndicators.first;
                this.mMaximizeIndicatorSurface = (Surface) fullScreenIndicators.second;
                this.mGestureTransaction.setRelativeLayer(this.mMaximizeIndicatorSurfaceControl, taskSurfaceControl, -1000).show(this.mMaximizeIndicatorSurfaceControl);
            }
            SurfaceControl maximizeLineSurfaceControl = this.mMaximizeLineSurfaceControl;
            if (maximizeLineSurfaceControl != null && maximizeLineSurfaceControl.isValid()) {
                this.mGestureTransaction.remove(maximizeLineSurfaceControl);
                applyTransaction();
                this.mMaximizeLineSurfaceControl = null;
                VSlog.d(TAG, "try to createFullscreenLineSurface and mMaximizeLineSurfaceControl isn't null");
            }
            Pair<SurfaceControl, Surface> fullScreenLineIndicators = this.mDragIndicatorHelper.createFreeFormGestureIndicator(belowTaskDisplayContent, taskParentSurfaceControl, false, "FreeformFullscreenLineIndicator", "Freeform.FullscreenLineIndicator", new Point(this.mDisplayFrame.width(), this.mDisplayFrame.height()));
            if (fullScreenLineIndicators != null) {
                this.mMaximizeLineSurfaceControl = (SurfaceControl) fullScreenLineIndicators.first;
                this.mMaximizeLineSurface = (Surface) fullScreenLineIndicators.second;
                this.mGestureTransaction.setLayer(this.mMaximizeLineSurfaceControl, freeFormTask.getLastLayer() + 1).show(this.mMaximizeLineSurfaceControl);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "createIndicatorSurface(): ", e);
        }
    }

    private void applyTransaction() {
        synchronized (this) {
            this.mGestureTransaction.apply();
        }
    }

    public void onPointerEvent(MotionEvent motionEvent) {
        if ((motionEvent.getAction() & 255) == 0) {
            this.mIsUserAMonkey = this.helper.isUserAMonkey();
        }
        if (this.mIsUserAMonkey) {
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                onPointerEventLocked(motionEvent);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private void onPointerEventLocked(MotionEvent motionEvent) throws Resources.NotFoundException {
        MotionEvent motionEvent2;
        String str;
        double distance;
        try {
        } catch (Exception e) {
            VSlog.w(TAG, "onPointerEvent(): ", e);
        }
        if (WaterSlideAnimHandler.getInstance().isStartUpdate()) {
            VSlog.w(TAG, "onPointerEvent(): WaterSlideAnimHandler.getInstance().isStartUpdate(). ev:" + motionEvent);
            return;
        }
        TransitionController transitionController = this.mWmService.mAtmService.getTransitionController();
        if (transitionController != null && (transitionController.isRecentTransitionCollecting() || transitionController.isRecentTransitionPlaying())) {
            VSlog.w(TAG, "onPointerEvent(): recent transition is collecting or playing");
            return;
        }
        if (IS_FREE_RESIZE_ENABLED) {
            VSlog.w(TAG, "onPointerEvent(): shell resize is enabled!");
            return;
        }
        if (this.mIsDragDeleteUpSlide) {
            if (this.mVelocityTracker == null) {
                this.mVelocityTracker = VelocityTracker.obtain();
            }
            this.mVelocityTracker.addMovement(motionEvent);
        }
        if (VivoFreeformUtil.DEBUG) {
            VSlog.d(TAG, "onPointerEvent ev:" + motionEvent + "  deviceId = " + motionEvent.getDeviceId());
        }
        int x = (int) motionEvent.getX();
        int y = (int) motionEvent.getY();
        switch (motionEvent.getAction() & 255) {
            case 0:
                this.mDownX = motionEvent.getX();
                this.mDownY = motionEvent.getY();
                this.mIsDragDeleteUpSlide = this.mWmService.mAtmService.isDragDeleteUpSlide();
                this.mUpSlideFastDelete = false;
                motionEvent2 = motionEvent;
                updateFreeformWindowInfo(motionEvent2, x, y);
                if ((this.mRotation == 1 || this.mRotation == 3) && ((this.mScaledBound.contains(x, y) || this.mInResizeMode) && !this.helper.hasOtherWinOverlay(x, y, null))) {
                    int displayId = this.mFreeFormTask == null ? 0 : this.mFreeFormTask.getDisplayId();
                    this.mWmService.hideTransientBars(displayId);
                }
                if ((FtBuild.getRomVersion() >= 14.0f || VivoFreeformUtils.isFos15()) && !this.helper.hasOtherWinOverlay(x, y, null)) {
                    dismissFreeformResizeGuide(x, y, this.mInResizeMode);
                }
                if (this.mInResizeMode) {
                    createGestureLeash();
                    onActionDown(motionEvent);
                    if (this.mFreeformTopActivity != null) {
                        this.mResizeHandle = VivoFreeformPerformanceManager.acquireRefreshRate(this.mResizeHandle, SceneManager.ANIMATION_SCENE, VivoFreeformPerformanceManager.REASON_FREEFORM_RESIZE, 0, 8, 0, 0, this.mFreeformTopActivity.getPid());
                        VivoFreeformJankManager.getInstance().traceBegin("304710");
                    }
                }
                if (isNeedCheckMiniFreeformGesture() && !this.helper.hasOtherWinOverlay(x, y, null)) {
                    this.mMiniFreeformGestureHelper.onActionDown(motionEvent2);
                }
                this.hasDismissMiniGuide = false;
                break;
            case 1:
            case 3:
                this.mCurrentX = motionEvent.getX();
                this.mCurrentY = motionEvent.getY();
                VSlog.d(TAG, "mCurrentX:" + this.mCurrentX + "mCurrentY:" + this.mCurrentY + "mDownX:" + this.mDownX + "mDownY:" + this.mDownY);
                VivoFreeformJankManager.getInstance().traceEnd("304710");
                if (this.mFreeformTipShowCount != 0 && (FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14())) {
                    tipVcode();
                    if (this.mFreeformTipShowCount % 2 != 0) {
                        int mode = (this.mFreeFormTask == null || !this.mFreeFormTask.mBindedWithGptMaskLayer) ? 0 : 1;
                        freeformStateChangeVcode(mode);
                    }
                    this.mFreeformTipShowCount = 0;
                }
                if ((FtBuild.getRomVersion() >= 14.0f || VivoFreeformUtils.isFos15()) && !VivoFreeformUtils.isFreeformMiniLauncherActivity(this.mFreeformTopActivity)) {
                    showResizeGuideWhenActionUp(motionEvent);
                }
                if (!this.mInResizeMode && !this.mMiniFreeformGestureHelper.mIsDragging) {
                    miniGameFreeformIfNeed(x, y);
                }
                if (isNeedCheckMiniFreeformGesture()) {
                    this.mMiniFreeformGestureHelper.onActionUpOrCancel(motionEvent);
                }
                VSlog.d(TAG, "mInBottomBarRect:" + this.mInBottomBarRect + "mCurrentY:" + this.mCurrentY + "mDownY:" + this.mDownY);
                if (this.mInBottomBarRect && isSlideFast()) {
                    double distance2 = Math.sqrt(Math.pow(this.mCurrentX - this.mDownX, 2.0d) + Math.pow(this.mCurrentY - this.mDownY, 2.0d));
                    if (this.mCurrentY < this.mDownY && distance2 >= this.helper.mFastDeleteDis) {
                        double d = this.mCurrentX;
                        double d2 = this.mCurrentY;
                        double d3 = this.mDownX;
                        double d4 = this.mDownY;
                        str = TAG;
                        distance = distance2;
                        if (calculateAngle(d, d2, d3, d4) <= 60.0d) {
                            this.mUpSlideFastDelete = true;
                            if (this.mIsImeTargetFreeform && this.mUpSlideFastDelete && this.mFreeFormTask != null) {
                                exitFreeformAnimation(this.mFreeFormTask, this.mScaledBound);
                                hideImeForVivoFreeformIfNeed(this.mFreeFormTask);
                            }
                        }
                    } else {
                        str = TAG;
                        distance = distance2;
                    }
                    VSlog.d(str, "distance:" + distance + "minFastDeleteDis:" + this.helper.mFastDeleteDis + "mUpSlideFastDelete:" + this.mUpSlideFastDelete);
                }
                onActionUpOrCancel(motionEvent);
                this.mWmService.mH.postDelayed(new Runnable() { // from class: com.android.server.wm.VivoFreeformGesturesPointerEventListener.1
                    @Override // java.lang.Runnable
                    public void run() {
                        VivoFreeformGesturesPointerEventListener.this.mResizeHandle = VivoFreeformPerformanceManager.releaseRefreshRate(VivoFreeformGesturesPointerEventListener.this.mResizeHandle);
                    }
                }, this.mUpSlideFastDelete ? 300L : 0L);
                if (this.hasDismissMiniGuide) {
                    motionEvent2 = motionEvent;
                    break;
                } else {
                    this.mMiniFreeformGestureHelper.notifyDismissMiniFreeformGuide();
                    this.hasDismissMiniGuide = true;
                    motionEvent2 = motionEvent;
                    break;
                }
                break;
            case 2:
                if (this.mInResizeMode) {
                    if (!this.mIsFreeformInDragMode) {
                        this.mIsFreeformInDragMode = true;
                    }
                    onActionMove(motionEvent);
                }
                if (isNeedCheckMiniFreeformGesture()) {
                    this.mMiniFreeformGestureHelper.onActionMove(motionEvent);
                }
                if (this.hasDismissMiniGuide) {
                    motionEvent2 = motionEvent;
                    break;
                } else {
                    this.mMiniFreeformGestureHelper.notifyDismissMiniFreeformGuide();
                    this.hasDismissMiniGuide = true;
                    motionEvent2 = motionEvent;
                    break;
                }
            case 4:
            default:
                motionEvent2 = motionEvent;
                break;
            case 5:
                if (!isNeedCheckMiniFreeformGesture()) {
                    motionEvent2 = motionEvent;
                    break;
                } else {
                    this.mMiniFreeformGestureHelper.onActionUpOrCancel(motionEvent);
                    motionEvent2 = motionEvent;
                    break;
                }
        }
        if (isNeedCheckMiniFreeformGesture() && !this.mMiniFreeformGestureHelper.mRootTask.isFreeformAndMinimized() && this.mMiniFreeformGestureHelper.mRootTask.isVivoFreeformMiniWindowMode() && !this.helper.hasOtherWinOverlay(x, y, null) && !this.mMiniFreeformGestureHelper.mRootTask.mBindedWithGptMaskLayer) {
            this.mMiniFreeformGestureDetector.onTouchEvent(motionEvent2);
        }
    }

    private void miniGameFreeformIfNeed(int x, int y) {
        List<Task> visibleFreeformTasks;
        Task fullScreenTask;
        ActivityRecord fullScreenActivity;
        try {
            if (this.mWmService.getDefaultDisplayContentLocked().mInputMethodWindow.isVisible()) {
                return;
            }
            List<Task> visibleFreeformTasks2 = this.mWmService.getDefaultDisplayContentLocked().getDefaultTaskDisplayArea().getVisibleFreeformTasks();
            Task visibleHighLoadGameFreeformTask = null;
            if (visibleFreeformTasks2 != null && !visibleFreeformTasks2.isEmpty()) {
                for (Task task : visibleFreeformTasks2) {
                    if (task != null && task.getTopMostActivity() != null && this.mWmService.mAtmService.isHighLoadGameApp(task.getTopMostActivity().packageName)) {
                        visibleHighLoadGameFreeformTask = task;
                    }
                }
                if (visibleHighLoadGameFreeformTask == null) {
                    return;
                }
                Task fullScreenTask2 = this.mWmService.getDefaultDisplayContentLocked().getDefaultTaskDisplayArea().getTopRootTaskInWindowingMode(1);
                ActivityRecord fullScreenActivity2 = fullScreenTask2 != null ? fullScreenTask2.getTopMostActivity() : null;
                if (fullScreenTask2 != null && fullScreenActivity2 != null) {
                    if (fullScreenTask2.isVisible() && this.mWmService.mAtmService.isHighLoadGameApp(fullScreenActivity2.packageName)) {
                        boolean isOutVisibleFreeformBounds = true;
                        int margin = WindowManagerService.dipToPixel(30, this.mWmService.getDefaultDisplayContentLocked().getDisplayMetrics());
                        Iterator<Task> it = visibleFreeformTasks2.iterator();
                        while (true) {
                            if (!it.hasNext()) {
                                break;
                            }
                            Task task2 = it.next();
                            Rect freeformBounds = new Rect();
                            if (task2 == null) {
                                visibleFreeformTasks = visibleFreeformTasks2;
                                fullScreenTask = fullScreenTask2;
                                fullScreenActivity = fullScreenActivity2;
                            } else {
                                Rect displayBounds = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTaskDisplayBounds(task2);
                                freeformBounds.set(displayBounds);
                                visibleFreeformTasks = visibleFreeformTasks2;
                                fullScreenTask = fullScreenTask2;
                                fullScreenActivity = fullScreenActivity2;
                                Rect adjustBound = new Rect(freeformBounds.left - margin, freeformBounds.top - margin, freeformBounds.right + margin, freeformBounds.bottom + margin);
                                if (adjustBound.contains(x, y)) {
                                    isOutVisibleFreeformBounds = false;
                                    break;
                                }
                            }
                            visibleFreeformTasks2 = visibleFreeformTasks;
                            fullScreenTask2 = fullScreenTask;
                            fullScreenActivity2 = fullScreenActivity;
                        }
                        if (isOutVisibleFreeformBounds && !VivoFreeformUtils.getMinimizeFreeFormIconRect(this.mWmService).contains(x, y) && visibleHighLoadGameFreeformTask.getTopMostActivity() != null && !this.mTouchDownFreeFormMinimizeView && !this.helper.hasOtherWinOverlay(x, y, "FreeFormMinimizeView") && !visibleHighLoadGameFreeformTask.isFocused()) {
                            VSlog.i(TAG, "miniGameFreeformIfNeed");
                            this.mWmService.mAtmService.miniMizeWindowVivoFreeformMode(visibleHighLoadGameFreeformTask.getTopMostActivity().appToken, true);
                            IVivoSmartMultiWindowHelper.getInstance(this.mWmService.mContext).showHighPowerConsumptionTip(this.mFreeformTopActivity.packageName);
                        }
                    }
                }
            }
        } catch (Exception e) {
            VSlog.i(TAG, "miniGameFreeformIfNeed failed");
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:24:0x009d  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void onActionUpOrCancel(android.view.MotionEvent r25) {
        /*
            Method dump skipped, instructions count: 830
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoFreeformGesturesPointerEventListener.onActionUpOrCancel(android.view.MotionEvent):void");
    }

    public void clearFreeformResizeBorder(boolean showAnim) {
        if (this.mFreeFormTask != null && this.mFreeFormTask.mTransitionController.isShellTransitionsEnabled()) {
            this.helper.dismissResizeBorder(showAnim, this.mFreeFormTask);
        }
    }

    private void clearGestureLeashAndResizeToTargetBound(String where, boolean resizeTask) {
        if (this.mIsFreeformInDragMode && resizeTask) {
            resizeToFinalRect(where);
        }
        clearFreeformResizeBorderAndGestureLeash(where);
    }

    private void resizeToFinalRect(String where) {
        this.mResizedEndRect.set(this.mResizedBound);
        Task freeFormTask = this.mFreeFormTask;
        if (freeFormTask != null) {
            scaleForFreeformWindow(this.mResizedEndRect, false);
            this.helper.limitedBounds(this.mResizedBound, freeFormTask);
            try {
                VSlog.d(TAG, "resizeToFinalRect freeformTask: " + freeFormTask);
            } catch (Exception e) {
                VSlog.e(TAG, "resizeToFinalRect", e);
            }
            int freeformWidth = this.mResizedBound.width();
            boolean isLandscapeFreeform = false;
            if (freeFormTask.getDisplayArea() != null) {
                isLandscapeFreeform = freeFormTask.getDisplayArea().isVivoLandscapeFreeformMode(freeFormTask);
            }
            int startBoundWidth = this.mStoredStartDragBound.width();
            if ((FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14()) && !REBOUND_ANIMATION_END_TAG.equals(where) && !VivoFreeformUtils.isFreeformMiniLauncherActivity(this.mFreeformTopActivity) && this.helper.isRegularWindowToMiniWindowWhenResize(isLandscapeFreeform, this.mRotation, freeformWidth, startBoundWidth) && !this.mUpSlideFastDelete) {
                VivoFreeformTaskBoundsUtils.updateRegularFreeformTaskBoundsWhenToMini(freeFormTask, this.mStoredStartDragBound);
                this.mMiniFreeformGestureHelper.moveToMiniFreeformDefaultPosition(freeFormTask, new Rect(this.mResizedBound), freeformWidth, 21);
                return;
            }
            if (freeFormTask.getTaskDisplayArea() != null) {
                VivoFreeformTaskInfo vivoFreeformTaskInfo = new VivoFreeformTaskInfo();
                vivoFreeformTaskInfo.mTaskId = freeFormTask.mTaskId;
                if (this.mUpSlideFastDelete && "normalGestureUp".equals(where)) {
                    vivoFreeformTaskInfo.mDisplayBounds.set(this.mScaledBound);
                } else {
                    vivoFreeformTaskInfo.mDisplayBounds.set(this.mResizedBound);
                }
                vivoFreeformTaskInfo.freeformScale = this.mWmService.getPendingFreeformScale();
                freeFormTask.getTaskDisplayArea().updateVivoFreeformTaskInfo(freeFormTask, vivoFreeformTaskInfo);
                freeFormTask.dispatchTaskInfoChangedIfNeeded(true);
            }
        }
    }

    private void resizeToFinalRect() {
        resizeToFinalRect("");
    }

    public void clearGestureState() {
        synchronized (this) {
            if (this.mInResizeMode) {
                VSlog.d(TAG, "clearGestureState mInResizeMode return");
                return;
            }
            this.mInClearState = true;
            if (VivoFreeformUtils.sIsPadDevice || FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14()) {
                cancelMinimizeAnimation();
                cancelMaximizeIndicatorAnimation();
                startMaximizeLineToFullScreenAnimation();
                if (this.mGestureAnimationController.isAnimatorRunning()) {
                    return;
                }
            }
            this.mAttainMinimum = false;
            this.mAttainMaximum = false;
            this.mFreeformTopActivity = null;
            this.mMinimizeIndicatorSurfaceDrawn = false;
            this.mFinalInFullscreenRegion = false;
            if (this.mMinimizeIndicatorSurface != null) {
                this.mMinimizeIndicatorSurface.release();
                this.mMinimizeIndicatorSurface = null;
            }
            SurfaceControl minimizeIndicatorSurfaceControl = this.mMinimizeIndicatorSurfaceControl;
            if (minimizeIndicatorSurfaceControl != null && minimizeIndicatorSurfaceControl.isValid()) {
                this.mGestureTransaction.remove(minimizeIndicatorSurfaceControl);
                applyTransaction();
                this.mMinimizeIndicatorSurfaceControl = null;
            }
            if (this.mMaximizeIndicatorSurface != null) {
                this.mMaximizeIndicatorSurface.release();
                this.mMaximizeIndicatorSurface = null;
            }
            VSlog.d(TAG, "clearGestureState mMaximizeIndicatorSurfaceControl: " + this.mMaximizeIndicatorSurfaceControl);
            SurfaceControl maximizeIndicatorSurfaceControl = this.mMaximizeIndicatorSurfaceControl;
            if (maximizeIndicatorSurfaceControl != null && maximizeIndicatorSurfaceControl.isValid()) {
                this.mGestureTransaction.remove(maximizeIndicatorSurfaceControl);
                applyTransaction();
                this.mMaximizeIndicatorSurfaceControl = null;
            }
            if (this.mMaximizeLineSurface != null) {
                this.mMaximizeLineSurface.release();
                this.mMaximizeLineSurface = null;
            }
            SurfaceControl maximizeLineSurfaceControl = this.mMaximizeLineSurfaceControl;
            if (maximizeLineSurfaceControl != null && maximizeLineSurfaceControl.isValid()) {
                this.mGestureTransaction.remove(maximizeLineSurfaceControl);
                applyTransaction();
                this.mMaximizeLineSurfaceControl = null;
            }
            this.mGestureAnimationController.release();
            this.mDragIndicatorHelper.release();
            this.mMaximizeIndicatorSurfaceDrawn = false;
            this.mMaximizeLineSurfaceDrawn = false;
            this.mScaleRealtimeRect.setEmpty();
            this.mBound.setEmpty();
            this.mScaledBound.setEmpty();
            this.mResizedBound.setEmpty();
            this.mResizedEndRect.setEmpty();
            this.mMaximizeDampSizeRect.setEmpty();
            this.mMinimizeDampSizeRect.setEmpty();
            this.mFreeFormScale = 1.0f;
            this.mFullscreenActivity = null;
            this.mFreeFormTask = null;
            this.mBelowFreeFormTask = null;
            this.mIsLandscapeFreeformInResize = false;
            this.mTouchDownFreeFormMinimizeView = false;
            if (this.mBgHandler != null) {
                this.mBgHandler.removeCallbacksAndMessages(null);
                this.mBgHandler = null;
            }
            if (this.mBgThread != null) {
                this.mBgThread.quit();
                this.mBgThread = null;
            }
            this.mInClearState = false;
            clearDeleteState();
        }
    }

    public void scaleForFreeformWindow(Rect outBounds, boolean outCall) {
        this.mGestureController.scaleForFreeformWindow(outBounds, this.mBound, this.helper.mUnFoldableState, this.mFreeformTopActivity, (this.mAttainMaximum || this.mAttainMinimum || this.mFinalInFullscreenRegion) ? false : true, outCall);
    }

    public void scaleForFreeformWindow(Rect outBounds, Rect bound, ActivityRecord activity, boolean record) {
        this.mGestureController.scaleForFreeformWindow(outBounds, bound, this.helper.mUnFoldableState, activity, record, false);
    }

    /* JADX WARN: Removed duplicated region for block: B:101:0x01f7  */
    /* JADX WARN: Removed duplicated region for block: B:104:0x0228  */
    /* JADX WARN: Removed duplicated region for block: B:108:0x0241  */
    /* JADX WARN: Removed duplicated region for block: B:116:0x0273  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void onActionMove(android.view.MotionEvent r23) {
        /*
            Method dump skipped, instructions count: 642
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoFreeformGesturesPointerEventListener.onActionMove(android.view.MotionEvent):void");
    }

    private void scaleFreeformLeash(Rect newRect, boolean timeOut) {
        float extraScale = (newRect.width() * 1.0f) / this.mScaledBound.width();
        this.mGestureScale = extraScale;
        ActivityRecord freeformTopActivity = this.mFreeformTopActivity;
        int displayId = freeformTopActivity == null ? 0 : freeformTopActivity.getDisplayId();
        this.helper.checkIfNeedCancelEvents(newRect, this.mScaledBound, displayId);
        synchronized (this) {
            Task task = this.mFreeFormTask;
            SurfaceControl leash = (task == null || task.getAnimationLeash() == null || task.mSurfaceAnimator.getAnimationType() != 32768) ? null : task.getAnimationLeash();
            if (leash != null && leash.isValid()) {
                if (VivoFreeformUtil.DEBUG) {
                    VSlog.d(TAG, "scaleFreeformLeash new rect: " + newRect + ", mScaledBound: " + this.mScaledBound);
                }
                this.mGestureTransaction.setPosition(leash, newRect.left * 1.0f, newRect.top * 1.0f);
                this.mGestureTransaction.setMatrix(leash, extraScale, 0.0f, 0.0f, extraScale);
                this.mScaleRealtimeRect.set(newRect);
                Rect strokeBound = this.mGestureAnimationController.getFullScreenLineAnimatorStrokeBound();
                if ((VivoFreeformUtils.sIsPadDevice || (VivoFreeformUtils.isFoldDev() && this.helper.mUnFoldableState)) && this.mAttainMaximum && this.mGestureAnimationController.isAnimatorRunning(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MAXIMIZE_LINE_SHOW) && strokeBound != null && (newRect.width() - strokeBound.width() >= this.helper.mDecorResizeBorderWidth || newRect.height() - strokeBound.height() >= this.helper.mDecorResizeBorderWidth)) {
                    VSlog.d(TAG, "update fullscreen line animator stroke bound newRect: " + newRect + ", strokeBound: " + strokeBound);
                    this.mGestureAnimationController.updateFullScreenLineAnimatorStrokeBoundDirectly();
                }
                Trace.traceBegin(32L, "wm.FreeformGesture.resizeTask.resize");
                applyTransaction();
                Trace.traceEnd(32L);
            }
        }
        if ((this.mAttainMaximum || this.mFinalInFullscreenRegion) && (VivoFreeformUtils.sIsPadDevice || FtBuild.getRomVersion() >= 13.0f)) {
            VSlog.i(TAG, "mMaximizeIndicatorSurfaceDrawn: " + this.mMaximizeIndicatorSurfaceDrawn);
            if (!this.mMaximizeLineSurfaceDrawn) {
                if (this.mBgThread == null) {
                    this.mBgThread = new HandlerThread("FreeForm Gesture Indicator");
                    this.mBgThread.start();
                    this.mBgHandler = new Handler(this.mBgThread.getLooper(), this);
                }
                if (timeOut) {
                    this.mBgHandler.sendEmptyMessage(1);
                    return;
                }
                if (!this.mMaximizeIndicatorSurfaceDrawn) {
                    this.mBgHandler.sendEmptyMessage(0);
                    return;
                }
                startMaximizeIndicatorAndLineAnimation();
                this.mFullScreenAnimationHasShow = true;
                String pkg = "";
                if (freeformTopActivity != null) {
                    pkg = freeformTopActivity.packageName;
                }
                VCD_FF_1.VCD_FF_9(pkg, this.mMiniFreeformGestureHelper.getBackgroundPackageName());
                return;
            }
            return;
        }
        if (this.mAttainMinimum || VivoFreeformUtils.sIsPadDevice) {
            return;
        }
        FtBuild.getRomVersion();
    }

    private void onActionDown(MotionEvent motionEvent) {
        this.mCanCount = true;
        this.mCurrentX = motionEvent.getX();
        this.mCurrentY = motionEvent.getY();
        this.mLastX = this.mCurrentX;
        this.mLastY = this.mCurrentY;
        this.helper.updateFreeFormTaskBoundInfoWhenDown(this.mResizedBound);
        this.helper.mShouldCheckCancelEvents = true;
    }

    private void fillInMaximizeIndicatorSurface() {
        if (!VivoFreeformUtils.sIsPadDevice && FtBuild.getRomVersion() < 13.0f) {
            return;
        }
        VSlog.d(TAG, "fillInMaximizeIndicatorSurface fullscreenActivity:" + this.mFullscreenActivity + " mMaximizeIndicatorSurfaceDrawn:" + this.mMaximizeIndicatorSurfaceDrawn + " mMaximizeIndicatorSurface:" + this.mMaximizeIndicatorSurface);
        ActivityRecord fullscreenActivity = this.mFullscreenActivity;
        if (fullscreenActivity == null || this.mMaximizeIndicatorSurfaceDrawn || this.mMaximizeIndicatorSurface == null || fullscreenActivity.getSurfaceControl() == null || this.mGestureAnimationController.isAnimatorRunning(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MAXIMIZE_INDICATOR_SHOW)) {
            return;
        }
        this.helper.vibrator();
        this.mDragIndicatorHelper.drawFullscreenIndicatorSurface(this.mBelowFreeFormTask, this.mDisplayFrame, this.mMaximizeIndicatorSurface);
        SurfaceControl maximizeIndicatorSurfaceControl = this.mMaximizeIndicatorSurfaceControl;
        if (maximizeIndicatorSurfaceControl != null && maximizeIndicatorSurfaceControl.isValid()) {
            this.mGestureTransaction.setAlpha(maximizeIndicatorSurfaceControl, 0.0f);
            applyTransaction();
        }
        this.mMaximizeIndicatorSurfaceDrawn = true;
    }

    private void startMinimizeIndicatorAnimation() {
        if ((!VivoFreeformUtils.sIsPadDevice && FtBuild.getRomVersion() < 13.0f) || this.mMinimizeIndicatorSurface == null || this.mMinimizeIndicatorSurfaceControl == null) {
            return;
        }
        VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator animator = (VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator) this.mGestureAnimationController.getFreeFormIndicatorAnim(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MINIMIZE_SHOW);
        if (animator != null) {
            if (animator.isRunning()) {
                return;
            }
            if (animator.mCurrentAnimType == VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MINIMIZE_SHOW && animator.mFreeFormStarted) {
                return;
            }
        }
        if (animator == null || (animator.mCurrentAnimType == VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.IDLE && !animator.mFreeFormStarted)) {
            this.mDragIndicatorHelper.drawMinimizeIndicatorSurface(this.mFreeformTopActivity, this.mPackageManager, this.mUserManager, this.mMinimizeIndicatorSurface, this.mMinimizeIndicatorSurfaceControl.getWidth(), this.mMinimizeIndicatorSurfaceControl.getHeight(), this.mFreeFormTask, this.mFreeFormScale, this.mScaledBound);
            this.mMinimizeIndicatorSurfaceDrawn = true;
        }
        this.helper.vibrator();
        this.mGestureAnimationController.startAnimation(new VivoFreeFormGestureAnimationController.FreeFormGestureAnimInfo(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MINIMIZE_SHOW, this.mMinimizeIndicatorSurfaceControl, null, new Rect(this.mDisplayContentFrame)));
    }

    private void cancelMinimizeAnimation() {
        this.mGestureAnimationController.cancelAnimation(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MINIMIZE_DISMISS);
    }

    public void clearMinimizeIndicatorSurface() {
        if ((!VivoFreeformUtils.sIsPadDevice && FtBuild.getRomVersion() < 13.0f) || this.mMinimizeIndicatorSurface == null) {
            return;
        }
        Canvas canvas = null;
        try {
        } catch (Exception e) {
            e.printStackTrace();
        }
        try {
            try {
                canvas = this.mMinimizeIndicatorSurface.lockCanvas(null);
                if (canvas != null) {
                    canvas.drawColor(0, PorterDuff.Mode.CLEAR);
                }
            } catch (Exception e2) {
                e2.printStackTrace();
                if (canvas != null) {
                    this.mMinimizeIndicatorSurface.unlockCanvasAndPost(canvas);
                }
            }
            if (canvas != null) {
                this.mMinimizeIndicatorSurface.unlockCanvasAndPost(canvas);
            }
            this.mMinimizeIndicatorSurfaceDrawn = false;
        } catch (Throwable th) {
            if (canvas != null) {
                try {
                    this.mMinimizeIndicatorSurface.unlockCanvasAndPost(canvas);
                } catch (Exception e3) {
                    e3.printStackTrace();
                }
            }
            throw th;
        }
    }

    private void startMaxDampReboundAnimation() {
        this.mGestureAnimationController.startAnimation(new VivoFreeFormGestureAnimationController.FreeFormGestureAnimInfo(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MAX_DAMP_REBOUND, null, null, null));
    }

    private void startMinDampReboundAnimation() {
        this.mGestureAnimationController.startAnimation(new VivoFreeFormGestureAnimationController.FreeFormGestureAnimInfo(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MIN_DAMP_REBOUND, null, null, null));
    }

    private void cancelDampReboundAnimation() {
        this.mGestureAnimationController.cancelAnimation(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MAX_DAMP_REBOUND);
        this.mGestureAnimationController.cancelAnimation(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MIN_DAMP_REBOUND);
    }

    public boolean cancelDampReboundResizeOrSkipMoveToMini() {
        if (this.mGestureAnimationController.isDampReboundSpringAnimationRunning() && this.mFreeFormTask != null && !this.mFreeFormTask.isVivoFreeformMiniWindowMode()) {
            Rect bounds = new Rect(VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTaskDisplayBounds(this.mFreeFormTask));
            boolean isLandscapeFreeform = false;
            if (this.mFreeFormTask.getDisplayArea() != null) {
                isLandscapeFreeform = this.mFreeFormTask.getDisplayArea().isVivoLandscapeFreeformMode(this.mFreeFormTask);
            }
            if (isLessThanFreeformMiniWindowCritical(bounds, this.mRotation, isLandscapeFreeform)) {
                notifyVivoMiniFreeformChangeStatus(this.mFreeFormTask, 22);
                this.mIsCancelDampReboundResize = true;
                VSlog.d(TAG, "cancelDampReboundResizeOrSkipMoveToMini skip move.");
                return true;
            }
            VSlog.d(TAG, "cancelDampReboundResizeOrSkipMoveToMini cancel damp.");
            this.mIsCancelDampReboundResize = true;
            return false;
        }
        return false;
    }

    private void cancelMaximizeIndicatorAnimation() {
        this.mGestureAnimationController.cancelAnimation(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MAXIMIZE_INDICATOR_DISMISS);
    }

    private void cancelMaximizeLineAnimation() {
        this.mGestureAnimationController.cancelAnimation(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MAXIMIZE_LINE_DISMISS);
    }

    private void startMaximizeLineToFullScreenAnimation() {
        try {
            this.mGestureAnimationController.startAnimation(new VivoFreeFormGestureAnimationController.FreeFormGestureAnimInfo(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MAXIMIZE_LINE_SUCCESS, null, null, null));
        } catch (Exception e) {
            VSlog.e(TAG, "startMaximizeLineToFullScreenAnimation(): ", e);
        }
    }

    private void startMaximizeIndicatorAndLineAnimation() {
        SurfaceControl maximizeIndicatorSurfaceControl = this.mMaximizeIndicatorSurfaceControl;
        SurfaceControl maximizeLineSurfaceControl = this.mMaximizeLineSurfaceControl;
        Surface mMaximizeLineSurface = this.mMaximizeLineSurface;
        if (maximizeIndicatorSurfaceControl == null || maximizeLineSurfaceControl == null || mMaximizeLineSurface == null) {
            return;
        }
        try {
            this.mGestureAnimationController.startAnimation(new VivoFreeFormGestureAnimationController.FreeFormGestureAnimInfo(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MAXIMIZE_INDICATOR_SHOW, maximizeIndicatorSurfaceControl, null, new Rect(this.mDisplayContentFrame)));
            if (this.mWmService.getVivoFreeFormTaskSize(false) <= 1) {
                this.mWmService.updateFreeformMiniIconVisibility(true);
            }
            this.mGestureAnimationController.startAnimation(new VivoFreeFormGestureAnimationController.FreeFormGestureAnimInfo(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MAXIMIZE_LINE_SHOW, maximizeLineSurfaceControl, mMaximizeLineSurface, new Rect(this.mDisplayFrame)));
            this.mMaximizeLineSurfaceDrawn = true;
        } catch (Exception e) {
            VSlog.e(TAG, "startMaximizeIndicatorAndLineAnimation(): ", e);
        }
    }

    public void onMaximizeLineDismissAnimationEnd() {
        ActivityRecord freeformTopActivity = this.mFreeformTopActivity;
        if (freeformTopActivity != null && this.mInResizeMode) {
            setFreeformResizeBorder(this.mResizeDirection, freeformTopActivity.findMainWindow(), false);
        }
    }

    public void clearMaximizeIndicatorSurface() {
        this.mMaximizeIndicatorSurfaceDrawn = false;
    }

    public void clearFullscreenLineSurface() {
        synchronized (this) {
            VSlog.d(TAG, "clearFullscreenLineSurface mMaximizeLineSurface:" + this.mMaximizeLineSurface + ", mMaximizeLineSurfaceDrawn: " + this.mMaximizeLineSurfaceDrawn);
            Canvas canvas = null;
            try {
                try {
                    canvas = this.mMaximizeLineSurface.lockCanvas(null);
                    if (canvas != null) {
                        canvas.drawColor(0, PorterDuff.Mode.CLEAR);
                    }
                    if (canvas != null) {
                        try {
                            this.mMaximizeLineSurface.unlockCanvasAndPost(canvas);
                        } catch (Exception e) {
                            e = e;
                            e.printStackTrace();
                            this.mMaximizeLineSurfaceDrawn = false;
                        }
                    }
                } catch (Exception e2) {
                    e2.printStackTrace();
                    if (canvas != null) {
                        try {
                            this.mMaximizeLineSurface.unlockCanvasAndPost(canvas);
                        } catch (Exception e3) {
                            e = e3;
                            e.printStackTrace();
                            this.mMaximizeLineSurfaceDrawn = false;
                        }
                    }
                }
                this.mMaximizeLineSurfaceDrawn = false;
            } finally {
            }
        }
    }

    public Rect getScaleRealtimeRect() {
        return new Rect(this.mInResizeMode ? this.mScaleRealtimeRect : this.mScaledBound);
    }

    public SurfaceControl getScaleIndicatorSurfaceControl() {
        return this.mMinimizeIndicatorSurfaceControl;
    }

    public void getReboundValue(Point startEndValue, boolean maxRebound) {
        int reboundStartValue;
        int reboundEndValue;
        VSlog.d(TAG, "getReboundValue(): maxRebound:" + maxRebound + ", mMaximizeDampSizeRect:" + this.mMaximizeDampSizeRect + ", mMinimizeDampSizeRect:" + this.mMinimizeDampSizeRect);
        try {
            Direction resizeDirection = this.mResizeDirection;
            if (resizeDirection != null && this.mResizedBound.isValid()) {
                if (resizeDirection == Direction.LEFT) {
                    reboundStartValue = this.mResizedBound.left;
                    reboundEndValue = (maxRebound ? this.mMaximizeDampSizeRect : this.mMinimizeDampSizeRect).left;
                } else if (resizeDirection == Direction.RIGHT) {
                    reboundStartValue = this.mResizedBound.right;
                    reboundEndValue = (maxRebound ? this.mMaximizeDampSizeRect : this.mMinimizeDampSizeRect).right;
                } else {
                    reboundStartValue = this.mResizedBound.bottom;
                    reboundEndValue = (maxRebound ? this.mMaximizeDampSizeRect : this.mMinimizeDampSizeRect).bottom;
                }
                startEndValue.x = reboundStartValue;
                startEndValue.y = reboundEndValue;
                return;
            }
            cancelDampReboundAnimation();
            VSlog.e(TAG, "getReboundValue(): error return. resizeDirection:" + resizeDirection + ", mResizedBound:" + this.mResizedBound);
        } catch (Exception e) {
            VSlog.e(TAG, "getReboundValue maxRebound:" + maxRebound + ", mResizedBound:" + this.mResizedBound + ", startEndValue:" + startEndValue, e);
        }
    }

    public void updateDampReboundAnimation(float reboundValue, boolean maxRebound) {
        try {
            Direction resizeDirection = this.mResizeDirection;
            if (resizeDirection != null && this.mResizedBound.isValid()) {
                this.mGestureController.dampRebound(this.mResizedBound, reboundValue, resizeDirection, this.mWidthHeightRatio);
                scaleFreeformLeash(this.mResizedBound, false);
                return;
            }
            cancelDampReboundAnimation();
            VSlog.e(TAG, "updateDampReboundAnimation(): error return. resizeDirection:" + resizeDirection + ", mResizedBound:" + this.mResizedBound);
        } catch (Exception e) {
            VSlog.e(TAG, "updateDampReboundAnimation maxRebound:" + maxRebound + ", reboundValue:" + reboundValue, e);
        }
    }

    public void onDampReboundAnimationEnd(boolean maxRebound, boolean canceled) {
        VSlog.d(TAG, "onDampReboundAnimationEnd maxRebound: " + maxRebound + ", canceled: " + canceled);
        try {
            boolean z = true;
            boolean canceled2 = canceled & (this.mFreeFormTask != null && this.mFreeFormTask.mTransitionController.getCollectingTransitionType() == 1508 && this.mFreeFormTask.mTransitionController.isCollecting(this.mFreeFormTask));
            if (!this.mResizedBound.isEmpty() && (this.mResizedBound.width() > this.mTmpFreeFormLimitSize[2] || this.mResizedBound.height() > this.mTmpFreeFormLimitSize[3])) {
                Rect tempResizeBound = new Rect(this.mResizedBound);
                int newLeft = Math.round(tempResizeBound.centerX() - (this.mTmpFreeFormLimitSize[2] / 2.0f));
                tempResizeBound.set(newLeft, tempResizeBound.top, this.mTmpFreeFormLimitSize[2] + newLeft, tempResizeBound.top + this.mTmpFreeFormLimitSize[3]);
                this.mResizedBound.set(tempResizeBound);
                scaleFreeformLeash(this.mResizedBound, false);
            }
            if (canceled2 || this.mIsCancelDampReboundResize) {
                z = false;
            }
            clearGestureLeashAndResizeToTargetBound(REBOUND_ANIMATION_END_TAG, z);
            this.mIsCancelDampReboundResize = false;
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    this.mWmService.scheduleAnimationLocked();
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
            clearGestureState();
        } catch (Exception e) {
            VSlog.e(TAG, "onDampReboundAnimationEnd maxRebound:" + maxRebound, e);
        }
    }

    public boolean isFreeformGetMaxRegion() {
        return this.mFinalInFullscreenRegion || this.mAttainMaximum;
    }

    public boolean isLessThanFreeformMiniWindowCritical(Task freeformTask) {
        return freeformTask != null && this.helper.isLessThanFreeformMiniWindowCritical(freeformTask, VivoFreeformUtils.isLandscapeFreeformMode(freeformTask.getTopRealVisibleActivity()));
    }

    public boolean isLessThanFreeformMiniWindowCritical(Rect ScaledBound, int rotation, boolean isLandscapeFreeformMode) {
        return this.helper.isLessThanFreeformMiniWindowCritical(ScaledBound, rotation, isLandscapeFreeformMode);
    }

    public boolean isLessThanFreeformMiniWindowCritical(Rect ScaledBound, int rotation) {
        return this.helper.isLessThanFreeformMiniWindowCritical(ScaledBound, rotation, VivoFreeformUtils.isLandscapeFreeformMode(this.mFreeformTopActivity));
    }

    public VivoFreeformGesturesHelper getHelper() {
        return this.helper;
    }

    public void cancelGestureSlideResize(boolean freeformFocusChange) {
        ActivityRecord newFreeformTopActivity;
        if (this.mInResizeMode && !this.mExitResizeModeToResize) {
            VSlog.d(TAG, "cancelGestureSlideResize freeformFocusChange: " + freeformFocusChange);
            this.mExitResizeModeToResize = true;
            clearFreeformResizeBorderAndGestureLeash();
            ActivityRecord freeformTopActivity = this.mFreeformTopActivity;
            VSlog.d(TAG, "ACTION_POINTER_DOWN mAttainMinimum:" + this.mAttainMinimum + ", mAttainMaximum: " + this.mAttainMaximum + ", mFinalInFullscreenRegion: " + this.mFinalInFullscreenRegion);
            if (this.mAttainMinimum && (VivoFreeformUtils.sIsPadDevice || FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14())) {
                resizeToFinalRect();
                if (freeformTopActivity != null && freeformTopActivity.getRootTask() != null && !freeformTopActivity.getRootTask().isFreeformMinimizing() && !freeformTopActivity.getRootTask().isFreeformAndMinimized()) {
                    this.mWmService.mAtmService.miniMizeWindowVivoFreeformMode(freeformTopActivity.appToken, true);
                    this.mGestureController.setFreeformMinimizeOnce();
                }
            } else if ((this.mAttainMaximum || this.mFinalInFullscreenRegion) && (VivoFreeformUtils.sIsPadDevice || FtBuild.getRomVersion() >= 13.0f)) {
                resizeToFinalRect();
                if (freeformTopActivity != null && freeformTopActivity.getRootTask() != null) {
                    VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Maximize_Key", "cancelGestureSlideResize scale maximize vivofreeform task:" + this.mFreeFormTask);
                    freeformTopActivity.getRootTask().setFreeformExitToFullscreenWithGesture(true);
                    if (freeformTopActivity.getState() == ActivityRecord.State.RESUMED) {
                        try {
                            Task rootTask = freeformTopActivity.getRootTask();
                            if (rootTask != null && rootTask.inVivoFreeformWindowingMode()) {
                                VivoFreeformWindowManager.getInstance().toggleVivoFreeformMode((IBinder) freeformTopActivity.appToken);
                            }
                        } catch (IllegalArgumentException | IllegalStateException e) {
                            e.printStackTrace();
                        }
                    } else {
                        VSlog.d(TAG, "The top freeform activity has been changed from down to up!");
                        Task topVivoFreeformTask = this.mWmService.mRoot.getTopVivoFreeformTask();
                        if (topVivoFreeformTask != null && (newFreeformTopActivity = topVivoFreeformTask.getTopMostActivity()) != null && newFreeformTopActivity.getRootTask() != null && newFreeformTopActivity.getState() == ActivityRecord.State.RESUMED) {
                            try {
                                Task rootTask2 = newFreeformTopActivity.getRootTask();
                                if (rootTask2 != null && rootTask2.inVivoFreeformWindowingMode()) {
                                    VivoFreeformWindowManager.getInstance().toggleVivoFreeformMode((IBinder) newFreeformTopActivity.appToken);
                                }
                            } catch (IllegalArgumentException | IllegalStateException e2) {
                                e2.printStackTrace();
                            }
                        }
                    }
                }
            } else {
                VSlog.d(TAG, "resizeToFinaleRect");
                resizeToFinalRect();
            }
            clearGestureState();
        }
    }

    public void onMiniFreeformShowAnimationEnd(Task task, Rect finalRect) {
        VSlog.d(TAG, "onMiniFreeformShowAnimationEnd: finalRect=" + finalRect + ",task = " + task);
        try {
            VivoFreeformTaskInfo taskInfo = new VivoFreeformTaskInfo();
            taskInfo.mTaskId = task.mTaskId;
            if (finalRect != null) {
                taskInfo.mDisplayBounds.set(finalRect);
            }
            task.getDisplayArea().updateVivoFreeformTaskInfo(task, taskInfo);
            clearLeashForAnim(task);
            task.setVivoFreeformAnimationType(0);
        } catch (Exception e) {
            VSlog.d(TAG, "onMiniFreeformShowAnimationEnd", e);
        }
    }

    public Rect getMiniFreeformDefaultBounds(Task miniFreeformTask) {
        int specialModeType = 0;
        if (miniFreeformTask != null && miniFreeformTask.mBindedWithGptMaskLayer) {
            specialModeType = 1;
        }
        return new Rect(this.mWmService.getFreeformDefaultBounds(VivoFreeformUtils.isLandscapeFreeformMode(miniFreeformTask.getTopRealVisibleActivity()), true, miniFreeformTask.mTaskId, specialModeType));
    }

    public Rect getRelativeMiniFreeformDefaultBounds(Task miniFreeformTask, Task otherVisibleFreeformTask) {
        Rect otherDefaultBounds = getMiniFreeformDefaultBounds(otherVisibleFreeformTask);
        Rect miniFreeformDefaultBounds = getMiniFreeformDefaultBounds(miniFreeformTask);
        VSlog.d(TAG, "getRelativeMiniFreeformDefaultBounds miniFreeformTask :" + miniFreeformTask + " other:" + otherVisibleFreeformTask);
        if (this.helper.isNeedOffsetDefaultBounds(otherVisibleFreeformTask, otherDefaultBounds)) {
            VSlog.d(TAG, "getRelativeMiniFreeformDefaultBounds isNeedOffsetDefaultBounds task:" + miniFreeformTask);
            miniFreeformDefaultBounds.offset(0, otherDefaultBounds.height() + this.helper.mMiniFreeformDefaultGapHeightBetween);
        }
        return miniFreeformDefaultBounds;
    }

    private boolean isNeedOffsetDefaultBounds(Task otherVisibleFreeformTask, Rect otherDefaultBounds) {
        if (otherVisibleFreeformTask.isVivoFreeformMiniWindowMode()) {
            Rect intersectRect = new Rect();
            Rect otherCurrentBounds = new Rect();
            otherVisibleFreeformTask.getBounds(otherCurrentBounds);
            this.mWmService.scaleToDisplayBounds(otherCurrentBounds, otherVisibleFreeformTask);
            if (intersectRect.setIntersect(otherCurrentBounds, otherDefaultBounds)) {
                return intersectRect.height() > otherDefaultBounds.height() / 2 && intersectRect.width() > otherDefaultBounds.width() / 3;
            }
        }
        return otherVisibleFreeformTask.isMovingToDefaultMiniFreeformRect();
    }

    public Rect hasOtherMiniFreeformInDefaultBounds() {
        TaskDisplayArea taskDisplayArea = this.mWmService.mRoot.getDefaultTaskDisplayArea();
        List<Task> visibleFreeformTask = taskDisplayArea.getVisibleFreeformTasks();
        if (visibleFreeformTask.isEmpty()) {
            return null;
        }
        int size = visibleFreeformTask.size();
        Task task = visibleFreeformTask.get(size - 1);
        int rotation = this.mWmService.getDefaultDisplayRotation();
        int specialVivoFreeformMode = (task == null || !task.mBindedWithGptMaskLayer) ? 0 : 1;
        Rect miniFreeformDefaultBounds = this.mWmService.getMiniFreeformDefaultBounds(rotation == 1 || rotation == 3, taskDisplayArea.isVivoLandscapeFreeformMode(task), (Rect) null, specialVivoFreeformMode);
        if (this.helper.isNeedOffsetDefaultBounds(task, miniFreeformDefaultBounds)) {
            return miniFreeformDefaultBounds;
        }
        return null;
    }

    public void moveMiniFreeformPosition(Task miniFreeformTask, int operationType) {
        if (this.mInResizeMode) {
            VSlog.e(TAG, "moveMiniFreeformPosition return. mInResizeMode = true, miniFreeformTask = " + miniFreeformTask + ", type = " + operationType);
            return;
        }
        Rect taskBounds = miniFreeformTask.getDisplayArea().getVivoFreeformTaskDisplayBounds(miniFreeformTask);
        boolean isLandscapeFreeform = miniFreeformTask.getTaskDisplayArea() != null && miniFreeformTask.getTaskDisplayArea().isVivoLandscapeFreeformMode(miniFreeformTask);
        if (isLessThanFreeformMiniWindowCritical(taskBounds, this.mRotation, isLandscapeFreeform)) {
            if (operationType == 23) {
                this.mMiniFreeformGestureHelper.moveToMiniFreeformDefaultPosition(miniFreeformTask, taskBounds, taskBounds.width(), operationType);
            }
        } else {
            VivoFreeformTaskBoundsUtils.updateRegularFreeformTaskBoundsWhenToMini(miniFreeformTask, taskBounds);
            this.mMiniFreeformGestureHelper.moveToMiniFreeformDefaultPosition(miniFreeformTask, taskBounds, taskBounds.width(), operationType);
        }
    }

    public boolean isNeedSkipMoveToMini(Task task, int operationType) {
        if ((FtBuild.getRomVersion() < 13.0f && !VivoFreeformUtils.isFos14()) || (task.getTopRealVisibleActivity() != null && VivoFreeformUtils.isFreeformMiniLauncherActivity(task.getTopRealVisibleActivity()))) {
            VSlog.d(TAG, "SkipMoveToMini: skip mimi launcher activity");
            return true;
        }
        DisplayContent displayContent = this.mWmService.getDefaultDisplayContentLocked();
        int rotation = displayContent != null ? displayContent.getRotation() : -1;
        boolean isRotating = displayContent != null && (displayContent.isRotationChanging() || displayContent.getAsyncRotationController() != null || (operationType == 22 && !((rotation != 1 && rotation != 3) || VivoFreeformUtils.sIsPadDevice || this.helper.mUnFoldableState)));
        boolean isInLandscapeScreen = (this.helper.mUnFoldableState || VivoFreeformUtils.sIsPadDevice || !VivoFreeformTaskBoundsUtils.isLandscapeScreen(task)) ? false : true;
        if (operationType == 22 && (isRotating || isInLandscapeScreen)) {
            VSlog.d(TAG, "SkipMoveToMini: isRotationChanging = " + displayContent.isRotationChanging() + ", getAsyncRotationController = " + displayContent.getAsyncRotationController() + ", isInLandscapeScreen = " + isInLandscapeScreen);
            if (!task.isVivoFreeformMiniWindowMode()) {
                this.mWmService.getVivoInjectInstance().moveMiniFreeformPosition(task, operationType);
                task.setVivoFreeformMiniWindowMode(true);
                if (VivoFreeformUtils.isFos14() && VivoFreeformUtils.isFoldDev() && task.getVivoInjectInstance() != null) {
                    Bundle info = new Bundle();
                    info.putBoolean("toMiniOnRotationChange", true);
                    task.getVivoInjectInstance().setVivoFreeformStartInfo(info);
                }
            }
            return true;
        }
        Rect taskBounds = new Rect(VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTaskDisplayBounds(task.getRootTask()));
        boolean isLandscapeFreeform = task.getTaskDisplayArea() != null && task.getTaskDisplayArea().isVivoLandscapeFreeformMode(task);
        if (isLessThanFreeformMiniWindowCritical(taskBounds, this.mRotation, isLandscapeFreeform)) {
            if (operationType == 22 || operationType == 40) {
                VSlog.d(TAG, "SkipMoveToMini: taskBounds = " + taskBounds);
                return true;
            }
            Rect defaultMiniFreeformBounds = getMiniFreeformDefaultBounds(task);
            Rect checkBounds = new Rect(taskBounds);
            float endX = (this.mMiniFreeformGestureHelper.getDisplaySizeWidth() - taskBounds.width()) - this.helper.mMiniFreeformDefaultGapWidth;
            if (this.mWmService.getDefaultDisplayRotation() == 1 && !this.mMiniFreeformGestureHelper.isFullScreenApp()) {
                endX -= VivoBaseFreeformGestureHelper.getNavigationHeight(this.mWmService.mContext);
            }
            float endY = defaultMiniFreeformBounds.top;
            checkBounds.offsetTo((int) endX, (int) endY);
            if (operationType == 23) {
                if ((taskBounds.equals(checkBounds) || this.helper.isInDefaultMiniFreeform(taskBounds, isLandscapeFreeform)) && task.isVivoFreeformMiniWindowMode()) {
                    VSlog.d(TAG, "SkipMoveToMini: taskBounds = " + taskBounds + ", defaultMiniFreeformBounds = " + checkBounds);
                    return true;
                }
                return false;
            }
            return false;
        }
        return false;
    }

    public void checkStartRecentActivity(Task miniFreeformTask, ActivityRecord startActivity) {
        Task rootTask;
        if (FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14()) {
            if ((miniFreeformTask.getTopRealVisibleActivity() == null || !VivoFreeformUtils.isFreeformMiniLauncherActivity(miniFreeformTask.getTopRealVisibleActivity())) && (rootTask = miniFreeformTask.getRootTask()) != null) {
                if ((this.mMiniFreeformGestureHelper.mIsDragging || this.mMiniFreeformGestureHelper.mIsMoveOutDelete) && this.mMiniFreeformGestureHelper.mRootTask.mTaskId == rootTask.mTaskId) {
                    return;
                }
                ActivityRecord topMostActivity = rootTask.getTopMostActivity();
                if (topMostActivity == null || !topMostActivity.attachedToProcess()) {
                    VSlog.w(TAG, "checkStartRecentActivity no process: " + rootTask);
                    return;
                }
                boolean isFreeformAndMinimized = rootTask.isFreeformAndMinimized();
                boolean isStartPasswordActivity = false;
                if (isFreeformAndMinimized) {
                    Rect bounds = VivoFreeformTaskBoundsUtils.getFreeformBoundsWhenUnMinimized(rootTask, true);
                    VSlog.d(TAG, "checkStartRecentActivity minimized2regular: bounds=" + bounds + ", task=" + miniFreeformTask);
                    if (bounds != null) {
                        rootTask.setUnMinimizedVivoFreeformFromLauncher(true);
                        this.mMiniFreeformGestureHelper.startResizeTaskTransitionIfNeeded(bounds, rootTask);
                        this.mMiniFreeformGestureHelper.notifyEnterFreeformFromMiniFreeform(rootTask, false);
                        return;
                    }
                    return;
                }
                if (rootTask.isVisible()) {
                    Rect lastBounds = VivoFreeformTaskBoundsUtils.getFreeformBoundsWhenMiniToRegular(rootTask);
                    if (startActivity != null && startActivity.isPasswordActivity()) {
                        isStartPasswordActivity = true;
                    }
                    if (lastBounds != null && !isStartPasswordActivity) {
                        VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Mini_Key", "checkStartRecentActivity vivofreeform mini2regular: bounds=" + lastBounds + ", task=" + miniFreeformTask);
                        this.mMiniFreeformGestureHelper.moveMiniFreeformPositionToFreeform(rootTask, lastBounds, 3);
                    }
                }
            }
        }
    }

    public void resizeTaskWhenFreeFormUnMinimizedIfNeeded(Task task) {
        Task rootTask;
        if (FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14()) {
            if ((task.getTopRealVisibleActivity() == null || !VivoFreeformUtils.isFreeformMiniLauncherActivity(task.getTopRealVisibleActivity())) && (rootTask = task.getRootTask()) != null) {
                Rect bounds = VivoFreeformTaskBoundsUtils.getFreeformBoundsWhenUnMinimized(rootTask, true);
                if (bounds == null) {
                    VSlog.e(TAG, "resizeTaskWhenFreeFormUnMinimizedIfNeeded bounds is null!");
                } else {
                    this.mMiniFreeformGestureHelper.startResizeTaskTransitionIfNeeded(bounds, rootTask);
                }
            }
        }
    }

    public boolean isNeedCheckMiniFreeformGesture() {
        return (this.mInResizeMode || this.mMiniFreeformGestureHelper.mIsSlideAnimationFlingRunning || this.mGestureAnimationController.isMiniFreeformShowAnimatorRunning() || (FtBuild.getRomVersion() < 13.0f && !VivoFreeformUtils.isFos14()) || this.mMiniFreeformGestureHelper.mRootTask == null || VivoFreeformUtils.isFreeformMiniLauncherActivity(this.mMiniFreeformGestureHelper.mRootTask.getTopRealVisibleActivity()) || this.mWmService.getRecentsAnimationController() != null || this.mWmService.mAtmService.getTransitionController().inTransition(this.mMiniFreeformGestureHelper.mRootTask) || this.mGestureAnimationController.isDampReboundSpringAnimationRunning()) ? false : true;
    }

    private void dispatchVivoFreeformModeChange(int mode, boolean enterFullScreen) {
        int mode2;
        if (VivoFreeformUtil.DEBUG) {
            VSlog.d(TAG, "dispatchVivoFreeformModeChange:mode=" + mode + ",enterFullScreen=" + enterFullScreen);
        }
        try {
            if (VivoFreeformUtils.isFreeformMiniLauncherActivity(this.mFreeformTopActivity)) {
                return;
            }
            if ((mode != 3 || !VivoFreeformUtils.isFos14()) && (mode2 = verifyAndCountMaxWindowGuideLimit(mode, enterFullScreen)) != 0) {
                this.helper.dispatchWindowGuideMode(mode2, this.mFreeFormTask);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "dispatchVivoFreeformModeChange e: " + e.getMessage());
        }
    }

    private int verifyAndCountMaxWindowGuideLimit(int mode, boolean enterFullScreen) {
        if (3 == mode) {
            if (this.mCurrentMaxWindowTimes == -1) {
                this.mCurrentMaxWindowTimes = Settings.System.getInt(this.mWmService.mContext.getContentResolver(), FREE_FORM_MAX_WINDOW_GUIDE_TIMES_KEY, 0);
            }
            if (this.mCurrentMaxWindowTimes < 3) {
                this.mIsFreeFormGuideShowing = true;
                if (this.mCanCount) {
                    Settings.System.putInt(this.mWmService.mContext.getContentResolver(), FREE_FORM_MAX_WINDOW_GUIDE_TIMES_KEY, this.mCurrentMaxWindowTimes + 1);
                    this.mCanCount = false;
                }
                return mode;
            }
            if (this.mIsFreeFormGuideShowing) {
                this.mIsFreeFormGuideShowing = false;
                return 4;
            }
            this.mIsFreeFormGuideShowing = false;
            return 0;
        }
        if (6 == mode || 7 == mode) {
            this.mIsFreeFormGuideShowing = true;
        }
        if (4 == mode || 5 == mode) {
            if (!this.mIsFreeFormGuideShowing) {
                return 0;
            }
            if (enterFullScreen) {
                Settings.System.putInt(this.mWmService.mContext.getContentResolver(), FREE_FORM_MAX_WINDOW_GUIDE_TIMES_KEY, 3);
            }
            this.mIsFreeFormGuideShowing = false;
        }
        return mode;
    }

    private void maxVcode() {
        String exposure;
        String freeformState;
        String pkg;
        int specialMode;
        String bgPkg = "";
        String windowState = "";
        List<ActivityManager.RunningTaskInfo> tasks = this.mWmService.mAtmService.getTasks(4, true, false);
        if (tasks != null && tasks.size() > 1) {
            for (ActivityManager.RunningTaskInfo backgroundTask : tasks) {
                if (backgroundTask == null || backgroundTask.configuration.windowConfiguration.getWindowingMode() != 106) {
                    if (backgroundTask == null || backgroundTask.isVisible) {
                        int windowMode = backgroundTask.configuration.windowConfiguration.getWindowingMode();
                        if (windowMode != 6) {
                            if (backgroundTask.topActivity != null) {
                                bgPkg = backgroundTask.topActivity.getPackageName();
                            }
                            if (windowMode == 86) {
                                windowState = "2";
                            }
                        } else {
                            ActivityTaskManager.RootTaskInfo mainStageRootTaskInfo = this.mWmService.mAtmService.getMainStageRootTaskInfo();
                            ActivityTaskManager.RootTaskInfo sideStageRootTaskInfo = this.mWmService.mAtmService.getSideStageRootTaskInfo();
                            if (mainStageRootTaskInfo != null && sideStageRootTaskInfo != null && mainStageRootTaskInfo.topActivity != null && sideStageRootTaskInfo.topActivity != null) {
                                bgPkg = mainStageRootTaskInfo.topActivity.getPackageName() + VivoWmsFoldUiUtil.COMMA_SEPARATOR + sideStageRootTaskInfo.topActivity.getPackageName();
                            }
                            if (this.mWmService.isInVivoSplitHoverMode()) {
                                windowState = "3";
                            } else {
                                windowState = "1";
                            }
                        }
                    }
                }
            }
        }
        if (this.mFullScreenAnimationHasShow) {
            exposure = "1";
        } else {
            exposure = "0";
        }
        Boolean isMini = Boolean.valueOf(isLessThanFreeformMiniWindowCritical(this.mScaledBound, this.mRotation));
        if (isMini.booleanValue()) {
            freeformState = "2";
        } else {
            freeformState = "1";
        }
        ActivityRecord freeformTopActivity = this.mFreeformTopActivity;
        if (freeformTopActivity == null) {
            pkg = "";
            specialMode = 0;
        } else {
            String pkg2 = freeformTopActivity.packageName;
            int specialMode2 = (this.mFreeFormTask == null || !this.mFreeFormTask.mBindedWithGptMaskLayer) ? 0 : 1;
            pkg = pkg2;
            specialMode = specialMode2;
        }
        int specialMode3 = this.mRotation;
        VCD_FF_1.VCD_FF_3(pkg, specialMode3, bgPkg, windowState, freeformState, exposure, specialMode);
    }

    private void tipVcode() {
        String crossType = getCrossType();
        String pkg = getFreeformPackageName();
        String bkg = this.mMiniFreeformGestureHelper.getBackgroundPackageName();
        VCD_FF_1.VCD_FF_12(crossType, pkg, bkg, this.mFreeformState);
    }

    private void freeformStateChangeVcode(int specialmode) {
        String crossType = getCrossType();
        String pkg = getFreeformPackageName();
        String bkg = this.mMiniFreeformGestureHelper.getBackgroundPackageName();
        String size = this.mResizedBound.height() + "*" + this.mResizedBound.width();
        VCD_FF_1.VCD_FF_13(crossType, pkg, bkg, this.mFreeformState, this.mRotation, size, specialmode);
    }

    private String getCrossType() {
        int height = this.mResizedBound.height();
        int width = this.mResizedBound.width();
        if (height < width) {
            return "0";
        }
        return "1";
    }

    private String getFreeformPackageName() {
        ActivityRecord activityRecord;
        Task freeFormTask = this.mFreeFormTask;
        if (freeFormTask == null || freeFormTask.getTopRealVisibleActivity() == null) {
            freeFormTask = this.mWmService.mRoot.getTopVivoFreeformTask();
        }
        if (freeFormTask == null || (activityRecord = freeFormTask.getTopRealVisibleActivity()) == null) {
            return "";
        }
        String pkg = activityRecord.packageName;
        return pkg;
    }

    public void setSlidingTargetActvity(ActivityRecord slidingTargetActvity) {
        this.mSlidingTargetActvity = slidingTargetActvity;
    }

    public boolean isInResizeMode() {
        return this.mInResizeMode;
    }

    public Task getFreeformTask() {
        return this.mFreeFormTask;
    }

    public void dismissFreeformResizeGuide(int x, int y, boolean isResizeMode) throws Resources.NotFoundException {
        Task freeFormTask = this.mFreeFormTask;
        Rect freeformBound = new Rect();
        this.mIsNeedShowFreeformGuideWhenActionUp = false;
        if (freeFormTask != null && freeFormTask.getDisplayArea() != null && !freeFormTask.isFreeformAndMinimized() && !freeFormTask.isVivoFreeformMiniWindowMode() && freeFormTask.getTopVisibleActivity() != null && !VivoFreeformUtils.isFreeformMiniLauncherActivity(freeFormTask.getTopVisibleActivity())) {
            freeformBound.setEmpty();
            freeformBound.set(VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTaskDisplayBounds(freeFormTask));
            List<Task> visibleFreeformTasks = freeFormTask.getDisplayArea().getVisibleFreeformTasks();
            boolean touchedOtherVivoFreeform = false;
            if (visibleFreeformTasks != null && visibleFreeformTasks.size() > 0) {
                for (int i = 0; i < visibleFreeformTasks.size(); i++) {
                    Task otherVivoFreeformVisibleTask = visibleFreeformTasks.get(i);
                    if (otherVivoFreeformVisibleTask != null && otherVivoFreeformVisibleTask != freeFormTask && VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTaskDisplayBounds(otherVivoFreeformVisibleTask).contains(x, y)) {
                        touchedOtherVivoFreeform = true;
                    }
                }
            }
            int indicatorHotRegionTop = this.mWmService.mContext.getResources().getDimensionPixelSize(51118636);
            Rect freeformHotBound = new Rect(freeformBound.left - this.helper.mGestureDetectWidthOutter, freeformBound.top - indicatorHotRegionTop, freeformBound.right + this.helper.mGestureDetectWidthOutter, freeformBound.bottom + this.helper.mGestureDetectWidthOutter);
            VSlog.d(TAG, "dismissFreeformResizeGuide action down  freeformBound = " + freeformBound + ", x = " + x + ", y = " + y + ", isResizeMode = " + isResizeMode + "freeformHotBound:" + freeformHotBound + "Outter:" + this.helper.mGestureDetectWidthOutter);
            if (freeformHotBound.contains(x, y) || isResizeMode || touchedOtherVivoFreeform) {
                this.mWmService.removeShowingFreeformResizeGuide(freeFormTask);
                this.mIsNeedShowFreeformGuideWhenActionUp = true;
            }
        }
    }

    private void showResizeGuideWhenActionUp(MotionEvent e) {
        int x = (int) e.getX();
        int y = (int) e.getY();
        if (e.getActionMasked() == 1) {
            boolean isOtherWin = this.helper.hasOtherWinOverlay(x, y, null);
            final Task freeFormTask = this.mWmService.mRoot.getTopVivoFreeformTask();
            Rect freeformBound = new Rect();
            Rect freeformBoundWithoutCaption = new Rect();
            if (freeFormTask != null && freeFormTask.getDisplayArea() != null && !freeFormTask.isFreeformAndMinimized() && !freeFormTask.isVivoFreeformMiniWindowMode()) {
                freeformBound.setEmpty();
                freeformBound.set(VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTaskDisplayBounds(freeFormTask));
                freeformBoundWithoutCaption.setEmpty();
                freeformBoundWithoutCaption.set(freeformBound.left, freeformBound.top + this.helper.mDecorCaptionHeight, freeformBound.right, freeformBound.bottom);
                VSlog.d(TAG, "showResizeGuideWhenActionUp action up  freeformBound = " + freeformBound + ", freeformBoundWithoutCaption = " + freeformBoundWithoutCaption + ", helper.mDecorCaptionHeight = " + this.helper.mDecorCaptionHeight + ", x = " + x + ", y = " + y + ", isOtherWin = " + isOtherWin + ", mIsNeedShowFreeformGuideWhenActionUp = " + this.mIsNeedShowFreeformGuideWhenActionUp + ", mInResizeMode = " + this.mInResizeMode);
                if ((freeformBoundWithoutCaption.contains(x, y) && !isOtherWin) || this.mIsNeedShowFreeformGuideWhenActionUp) {
                    this.mWmService.mH.postDelayed(new Runnable() { // from class: com.android.server.wm.VivoFreeformGesturesPointerEventListener.3
                        @Override // java.lang.Runnable
                        public void run() {
                            WindowManagerGlobalLock windowManagerGlobalLock = VivoFreeformGesturesPointerEventListener.this.mWmService.mGlobalLock;
                            WindowManagerService.boostPriorityForLockedSection();
                            synchronized (windowManagerGlobalLock) {
                                try {
                                    VivoFreeformGesturesPointerEventListener.this.mWmService.showFreeformResizeGuideWhenVisible(freeFormTask);
                                } catch (Throwable th) {
                                    WindowManagerService.resetPriorityAfterLockedSection();
                                    throw th;
                                }
                            }
                            WindowManagerService.resetPriorityAfterLockedSection();
                        }
                    }, 200L);
                    this.mIsNeedShowFreeformGuideWhenActionUp = false;
                }
            }
        }
    }

    public void notifyVivoMiniFreeformChangeStatus(Task freeformTask, int operationType) {
        boolean isNeedNotifyChange = false;
        if (operationType == 3 && freeformTask.getTopMostActivity() != null && GameSdkInfoListener.GAME_PUBG_PKG.equals(freeformTask.getTopMostActivity().packageName)) {
            isNeedNotifyChange = true;
        }
        if (freeformTask.getTopVisibleActivity() == null && !isNeedNotifyChange) {
            return;
        }
        Rect miniFreeformTaskBounds = new Rect(VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTaskDisplayBounds(freeformTask.getRootTask()));
        VSlog.d(TAG, "notifyVivoMiniFreeformChangeStatus task = " + freeformTask + ", bounds is = " + miniFreeformTaskBounds + ", type = " + operationType + ", freeformTask.getTopVisibleActivity() = " + freeformTask.getTopVisibleActivity() + ", isNeedNotifyChange = " + isNeedNotifyChange);
        boolean update = false;
        if (VivoFreeformUtil.isSwitchFreeformToMiniFreeformType(operationType)) {
            this.mMiniFreeformGestureHelper.notifyEnterMiniFreeformFromFreeform(freeformTask.getTopVisibleActivity(), null, 1.0f, miniFreeformTaskBounds, operationType);
            update = true;
        } else if (VivoFreeformUtil.isSwitchMiniFreeformToFreeformType(operationType)) {
            this.mMiniFreeformGestureHelper.notifyEnterFreeformFromMiniFreeform(freeformTask, true);
            update = true;
        }
        if (update) {
            freeformTask.dispatchTaskInfoChangedIfNeeded(true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void exitFreeform(Task freeformTask) {
        VSlog.d(TAG, "fastDelete exitFreeform : freeformTask.taskId = " + freeformTask.getRootTaskId());
        ActivityRecord activityRecord = freeformTask.getTopRealVisibleActivity();
        if (activityRecord == null) {
            activityRecord = freeformTask.topRunningActivity();
        }
        if (activityRecord != null) {
            this.mWmService.mAtmService.miniMizeWindowVivoFreeformMode(activityRecord.token, false, true);
            VSlog.d(TAG, "exitFreeform end");
        }
    }

    private void exitFreeformAnimation(final Task freeformTask, final Rect bound) {
        VSlog.d(TAG, "fastDelete exitFreeformAnimation bound:" + bound);
        Animation scale = new ScaleAnimation(1.0f, 0.2f, 1.0f, 0.2f, (bound.width() * 1.0f) / 2.0f, (bound.width() * 1.0f) / 2.0f);
        Animation alpha = new AlphaAnimation(1.0f, 0.0f);
        scale.setDuration(300L);
        alpha.setDuration(300L);
        PathInterpolator interpolator = new PathInterpolator(0.33f, 0.0f, 0.67f, 1.0f);
        scale.setInterpolator(interpolator);
        alpha.setInterpolator(interpolator);
        if (freeformTask.getAnimationLeash() == null || !freeformTask.getAnimationLeash().isValid() || freeformTask.mSurfaceAnimator.getAnimationType() != 32768) {
            createGestureLeashLocked(freeformTask, null);
        }
        final SurfaceControl leash = freeformTask.getAnimationLeash();
        final AnimationSet set = new AnimationSet(false);
        set.addAnimation(scale);
        set.addAnimation(alpha);
        final ValueAnimator vAnimator = ValueAnimator.ofFloat(0.0f, 1.0f);
        final Transformation transformation = new Transformation();
        final float[] matrix = new float[9];
        vAnimator.overrideDurationScale(1.0f);
        vAnimator.setDuration(set.computeDurationHint());
        final SurfaceControl.Transaction sft = new SurfaceControl.Transaction();
        ValueAnimator.AnimatorUpdateListener updateListener = new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.wm.VivoFreeformGesturesPointerEventListener$$ExternalSyntheticLambda0
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator) {
                this.f$0.lambda$exitFreeformAnimation$0(vAnimator, set, transformation, bound, sft, leash, matrix, valueAnimator);
            }
        };
        vAnimator.addUpdateListener(updateListener);
        vAnimator.addListener(new Animator.AnimatorListener() { // from class: com.android.server.wm.VivoFreeformGesturesPointerEventListener.4
            @Override // android.animation.Animator.AnimatorListener
            public void onAnimationStart(Animator animation) {
                VivoFreeformGesturesPointerEventListener.this.mIsUpSlideDeleting = true;
                freeformTask.setFreeformTaskAnimating(true);
            }

            @Override // android.animation.Animator.AnimatorListener
            public void onAnimationEnd(Animator animation) {
                try {
                    WindowManagerGlobalLock windowManagerGlobalLock = VivoFreeformGesturesPointerEventListener.this.mWmService.mGlobalLock;
                    WindowManagerService.boostPriorityForLockedSection();
                    synchronized (windowManagerGlobalLock) {
                        try {
                            VivoFreeformGesturesPointerEventListener.this.clearLeashForAnim(freeformTask);
                            freeformTask.cancelAnimation();
                            VivoFreeformGesturesPointerEventListener.this.exitFreeform(freeformTask);
                        } catch (Throwable th) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            throw th;
                        }
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                } catch (Exception e) {
                    VSlog.e(VivoFreeformGesturesPointerEventListener.TAG, "exitFreeformAnimation error", e);
                }
                VivoFreeformGesturesPointerEventListener.this.mIsUpSlideDeleting = false;
                freeformTask.setFreeformTaskAnimating(false);
            }

            @Override // android.animation.Animator.AnimatorListener
            public void onAnimationCancel(Animator animation) {
                VivoFreeformGesturesPointerEventListener.this.mIsUpSlideDeleting = false;
                freeformTask.setFreeformTaskAnimating(false);
                VivoFreeformGesturesPointerEventListener.this.clearLeashForAnim(freeformTask);
            }

            @Override // android.animation.Animator.AnimatorListener
            public void onAnimationRepeat(Animator animation) {
            }
        });
        vAnimator.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$exitFreeformAnimation$0(ValueAnimator vAnimator, Animation anim, Transformation transformation, Rect bound, SurfaceControl.Transaction sft, SurfaceControl leash, float[] matrix, ValueAnimator animation) {
        long currentPlayTime = Math.min(vAnimator.getDuration(), vAnimator.getCurrentPlayTime());
        anim.getTransformation(currentPlayTime, transformation);
        if (!this.mIsImeTargetFreeform) {
            transformation.getMatrix().preScale(this.mGestureScale, this.mGestureScale);
        }
        transformation.getMatrix().postTranslate(bound.left, bound.top);
        try {
            sft.setMatrix(leash, transformation.getMatrix(), matrix);
            sft.setAlpha(leash, transformation.getAlpha());
            sft.setFrameTimelineVsync(Choreographer.getInstance().getVsyncId());
            sft.apply();
        } catch (Exception e) {
            VSlog.e(TAG, "exitFreeformAnimation  e: ", e);
        }
    }

    public boolean isSlideFast() {
        if (!this.mIsDragDeleteUpSlide) {
            return false;
        }
        this.mVelocityTracker.computeCurrentVelocity(1000);
        double velocity = Math.sqrt(Math.pow(this.mVelocityTracker.getXVelocity(), 2.0d) + Math.pow(this.mVelocityTracker.getYVelocity(), 2.0d));
        boolean isSlideFast = velocity > ((double) this.helper.mMinSpeed);
        VSlog.d(TAG, "is SlideFast " + isSlideFast + ", velocity = " + velocity);
        return isSlideFast;
    }

    private double calculateAngle(double x1, double y1, double x2, double y2) {
        if (x2 == x1) {
            return 0.0d;
        }
        double slope = Math.abs(y2 - y1) / Math.abs(x2 - x1);
        double angleInRadians = Math.atan(slope);
        double angleInDegrees = Math.toDegrees(angleInRadians);
        double angleToVerticalLine = Math.abs(90.0d - angleInDegrees);
        VSlog.i(TAG, "fastDelete calculateAngle :" + angleToVerticalLine + " angleInDegrees:" + angleInDegrees);
        return angleToVerticalLine;
    }

    private void hideImeForVivoFreeformIfNeed(Task freeformTask) {
        InputTarget imeInputTarget = this.mWmService.getDefaultDisplayContentLocked().getImeInputTarget();
        Task imeTarget = (imeInputTarget == null || imeInputTarget.getWindowState() == null) ? null : imeInputTarget.getWindowState().getRootTask();
        if (imeTarget != null && imeTarget == freeformTask) {
            VSlog.d(TAG, "hide ime for freeform ");
            InputMethodManagerInternal inputMethodManagerInternal = (InputMethodManagerInternal) LocalServices.getService(InputMethodManagerInternal.class);
            if (inputMethodManagerInternal != null) {
                inputMethodManagerInternal.hideAllInputMethods(4, freeformTask.getDisplayId());
            }
        }
    }

    private int getShrinkHeightForIme(WindowState windowstate) {
        InsetsState state = windowstate.getInsetsState();
        InsetsSource freeformImeSource = state.getSource(WindowInsets.Type.vivoFreeformIme());
        int shirkImeHeight = (freeformImeSource == null || freeformImeSource.getFrame() == null) ? 0 : freeformImeSource.getFrame().bottom;
        VSlog.d(TAG, "getShrinkHeightForIme:" + shirkImeHeight);
        return shirkImeHeight;
    }

    private void clearDeleteState() {
        this.mInBottomBarRect = false;
        if (this.mVelocityTracker != null) {
            this.mVelocityTracker.recycle();
            this.mVelocityTracker.clear();
            this.mVelocityTracker = null;
        }
    }
}
