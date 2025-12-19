package com.android.server.wm;

import android.app.ActivityManager;
import android.app.ActivityTaskManager;
import android.graphics.Point;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import android.util.VivoFreeformUtil;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.SurfaceControl;
import android.view.ViewConfiguration;
import android.view.animation.PathInterpolator;
import android.window.RemoteTransition;
import android.window.TransitionRequestInfo;
import com.android.server.UiThread;
import com.android.server.gamemodeIndicator.AnimationUtils;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.TransitionController;
import com.android.server.wm.VivoFreeFormGestureAnimationController;
import com.vivo.services.proxcali.GameSdkInfoListener;
import com.vivo.services.rms.display.SceneManager;
import com.vivo.smartmultiwindow.IVivoSmartMultiWindowHelper;
import java.util.List;
import vivo.app.springkit.utils.VivoUtils;
import vivo.app.springkit.waterslide.MiniFreeFormWaterSlideAnimCallbackHelper;
import vivo.app.springkit.waterslide.listener.MiniFreeFormWaterSlideAnimHandler;
import vivo.app.springkit.waterslide.listener.MiniOnWaterSlideAnimEndListener;
import vivo.app.springkit.waterslide.listener.OnUpdateHandlerListener;
import vivo.app.springkit.waterslide.listener.OnWaterSlideAnimUpdateListener;
import vivo.app.vivofreeform.VivoFreeformDebugConfig;
import vivo.app.vivofreeform.VivoFreeformJankManager;
import vivo.app.vivofreeform.VivoFreeformTaskInfo;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoMiniFreeformGestureHelper extends VivoBaseFreeformGestureHelper {
    private static final int DELETE_GUIDE_MAX_TIMES = 3;
    public static final int FREEFORM_MINI_WINDOW_MODE_ENTER = 1;
    public static final int FREEFORM_MINI_WINDOW_MODE_EXIT = 2;
    private static final String MINI_FREEFORM_DELETE_GUIDE_COUNT = "mini_freeform_delete_guide_count";
    private static final String MINI_FREEFORM_GUIDE_COUNT = "mini_freeform_guide_count";
    private static final int MINI_FREEFORM_GUIDE_MAX_TIMES;
    private static final long MINI_FREEFORM_NOTICE_TIME_GAP = 500;
    private static final String TAG = "VivoMiniFreeformGestureHelper";
    private VivoFreeFormGestureAnimationController mAnimationController;
    private Handler mAnimationHandler;
    private HandlerThread mAnimationThread;
    private int mDeleteGuideCount;
    private int mDragSlop;
    private boolean mIsRemoveTask;
    MiniFreeFormWaterSlideAnimCallbackHelper mMiniFreeFormSlideHelper;
    private int mMiniFreeformGuideCount;
    protected Task mRootTask;
    private VivoMiniFreeformTaskPositioner mVivoMiniFreeformTaskPositioner;
    private Rect mMiniRect = new Rect();
    private Rect mOriginBounds = new Rect();
    private Rect mLastMovingBounds = new Rect();
    private boolean mCheckForDragging = false;
    public boolean mIsDragging = false;
    private int mTouchDownX = 0;
    private int mTouchDownY = 0;
    private int mOffsetX = 0;
    private int mOffsetY = 0;
    private long lastNoticeEnterMiniFreeformTime = 501;
    private int mEndX = 0;
    private int mEndY = 0;
    protected boolean mIsSlideAnimationFlingRunning = false;
    private long mHandle = -1;
    private boolean mBeginMoveTask = false;
    public boolean mIsMoveOutDelete = false;
    public final GestureDetector.OnGestureListener mGestureListener = new GestureDetector.SimpleOnGestureListener() { // from class: com.android.server.wm.VivoMiniFreeformGestureHelper.1
        @Override // android.view.GestureDetector.SimpleOnGestureListener, android.view.GestureDetector.OnDoubleTapListener
        public boolean onSingleTapConfirmed(MotionEvent e) {
            int x = (int) e.getX();
            int y = (int) e.getY();
            int deviceId = e.getDeviceId();
            try {
                if (VivoMiniFreeformGestureHelper.this.mMiniRect.contains(x, y) && VivoMiniFreeformGestureHelper.this.mRootTask != null && VivoMiniFreeformGestureHelper.this.mRootTask.isVisible()) {
                    VSlog.d(VivoMiniFreeformGestureHelper.TAG, "onSingleTapConfirmed: (" + x + VivoWmsFoldUiUtil.COMMA_SEPARATOR + y + "),mMiniRect=" + VivoMiniFreeformGestureHelper.this.mMiniRect + ",task=" + VivoMiniFreeformGestureHelper.this.mRootTask + "  deviceId = " + deviceId);
                    if (!VivoMiniFreeformGestureHelper.this.mListener.mGestureAnimationController.isAnimatorRunning(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MINI_FREEFORM_SHOW) && !VivoMiniFreeformGestureHelper.this.mListener.mGestureAnimationController.isMiniFreeformShowAnimatorRunning(VivoMiniFreeformGestureHelper.this.mRootTask)) {
                        Rect lastBounds = VivoFreeformTaskBoundsUtils.getFreeformBoundsWhenMiniToRegular(VivoMiniFreeformGestureHelper.this.mRootTask);
                        if (!lastBounds.isEmpty()) {
                            int minTop = VivoMiniFreeformGestureHelper.this.mListener.helper.getFreeformMinTop();
                            if (lastBounds.top < minTop) {
                                lastBounds.offsetTo(lastBounds.left, minTop);
                            }
                            VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Mini_Key", "onSingleTapConfirmed vivofreeform mini2regular: bounds=" + lastBounds + ", task=" + VivoMiniFreeformGestureHelper.this.mRootTask);
                            VivoMiniFreeformGestureHelper.this.moveMiniFreeformPositionToFreeform(VivoMiniFreeformGestureHelper.this.mRootTask, lastBounds, 20);
                            return true;
                        }
                    }
                    VSlog.d(VivoMiniFreeformGestureHelper.TAG, "mini freeform is animating for MINI_FREEFORM_SHOW.");
                    return false;
                }
            } catch (Exception exception) {
                VSlog.e(VivoMiniFreeformGestureHelper.TAG, "onSingleTapConfirmed Exception:", exception);
            }
            return false;
        }

        @Override // android.view.GestureDetector.SimpleOnGestureListener, android.view.GestureDetector.OnDoubleTapListener
        public boolean onDoubleTap(MotionEvent e) {
            ActivityRecord activityRecord;
            int x = (int) e.getX();
            int y = (int) e.getY();
            try {
                if (VivoMiniFreeformGestureHelper.this.mMiniRect.contains(x, y) && VivoMiniFreeformGestureHelper.this.mRootTask != null && (activityRecord = VivoMiniFreeformGestureHelper.this.mRootTask.getTopRealVisibleActivity()) != null) {
                    VSlog.d(VivoMiniFreeformGestureHelper.TAG, "onDoubleTap: (" + x + VivoWmsFoldUiUtil.COMMA_SEPARATOR + y + ")");
                    if (FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14()) {
                        VivoMiniFreeformGestureHelper.this.miniDoubleClickVcode(VivoMiniFreeformGestureHelper.this.mRootTask);
                    }
                    VivoMiniFreeformGestureHelper.this.mRootTask.setDoubleTapFreeformToFullScreen(true);
                    VivoFreeformWindowManager.getInstance().toggleVivoFreeformMode(activityRecord.token);
                    VivoMiniFreeformGestureHelper.this.mCheckForDragging = false;
                    return true;
                }
                return false;
            } catch (Exception exception) {
                VSlog.e(VivoMiniFreeformGestureHelper.TAG, "onDoubleTap Exception:", exception);
            }
            return false;
        }
    };

    static {
        MINI_FREEFORM_GUIDE_MAX_TIMES = (VivoFreeformUtils.sIsPadDevice || FtBuild.getRomVersion() < 15.0f) ? 3 : 1;
    }

    public VivoMiniFreeformGestureHelper(WindowManagerService service, VivoFreeformGesturesPointerEventListener listener, VivoFreeFormGestureAnimationController animationController) {
        this.mDragSlop = 0;
        this.mMiniFreeformGuideCount = 0;
        this.mDeleteGuideCount = 3;
        this.mWmService = service;
        this.mListener = listener;
        this.mAnimationController = animationController;
        this.mVivoMiniFreeformTaskPositioner = new VivoMiniFreeformTaskPositioner(this, this.mWmService);
        this.mDragSlop = ViewConfiguration.get(this.mWmService.mContext).getScaledTouchSlop();
        this.mAnimationThread = new HandlerThread("MiniFreeForm Animation");
        this.mAnimationThread.start();
        this.mAnimationHandler = new Handler(this.mAnimationThread.getLooper(), null);
        this.mMiniFreeformGuideCount = Settings.Secure.getIntForUser(this.mWmService.mContext.getContentResolver(), MINI_FREEFORM_GUIDE_COUNT, 0, -2);
        if (FtBuild.getRomVersion() >= 15.0f && !VivoFreeformUtils.sIsPadDevice) {
            this.mDeleteGuideCount = Settings.Secure.getIntForUser(this.mWmService.mContext.getContentResolver(), MINI_FREEFORM_DELETE_GUIDE_COUNT, 0, -2);
        }
        this.mPortraitMiniFreeFromCloseGuideCount = Settings.Secure.getInt(this.mWmService.mContext.getContentResolver(), "portrait_mini_freeform_close_guide_count", 0);
        this.mLandscapeMiniFreeFromCloseGuideCount = Settings.Secure.getInt(this.mWmService.mContext.getContentResolver(), "landscape_mini_freeform_close_guide_count", 0);
        this.windowType = 2;
    }

    public void moveMiniFreeformPositionToFreeform(Task task, Rect lastBounds, int operationType) {
        Rect taskBounds = task.getDisplayArea().getVivoFreeformTaskDisplayBounds(task);
        notifyEnterFreeformFromMiniFreeform(task, true);
        startBoundChangeTransition(taskBounds, lastBounds, task, operationType);
        if (FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14()) {
            miniSingleClickVcode(task);
        }
    }

    public void updateMiniFreeformWindowInfo(WindowState freeformMainWindow, MotionEvent motionEvent, Rect scaledBound) {
        int x = (int) motionEvent.getX();
        int y = (int) motionEvent.getY();
        if (freeformMainWindow != null && freeformMainWindow.isVisibleNow() && freeformMainWindow.mActivityRecord != null) {
            boolean isInMiniFreeform = this.mWmService.isVivoFreeformMiniWindowMode(freeformMainWindow.mActivityRecord.appToken);
            if (isInMiniFreeform && scaledBound.contains(x, y)) {
                this.mMiniRect = new Rect(scaledBound);
                this.mRootTask = freeformMainWindow.getRootTask();
                VSlog.d(TAG, "updateMiniFreeformWindowInfo:mMiniRect=" + scaledBound + ", mRootTask:" + this.mRootTask);
                return;
            }
        }
        this.mMiniRect.setEmpty();
    }

    public void notifyEnterMiniFreeformFromFreeform(ActivityRecord freeformTopActivity, MotionEvent event, float freeformWindowScaleRatio, Rect resizeBound, int operationType) {
        ActivityRecord topActivityWithNonWindowState;
        if (freeformTopActivity != null) {
            Task task = freeformTopActivity.getRootTask();
            if (task != null) {
                int currentRotation = this.mListener.mRotation;
                if (task.getDisplayContent() != null && task.getDisplayContent().getDisplayRotation() != null && !task.getDisplayContent().getDisplayRotation().isRotationChanging()) {
                    currentRotation = task.getDisplayContent().getRotation();
                }
                VSlog.d(TAG, "notifyEnterMiniFreeformFromFreeform:rotation=" + currentRotation + ",Task=" + task);
            }
            try {
                WindowState windowState = freeformTopActivity.findMainWindow(false);
                if (windowState == null && task != null && (topActivityWithNonWindowState = task.getTopActivityWithNonWindowState()) != null) {
                    VSlog.d(TAG, "notifyEnterMiniFreeformFromFreeform: top non activity:" + topActivityWithNonWindowState + ",old activity:" + freeformTopActivity);
                    freeformTopActivity = topActivityWithNonWindowState;
                    freeformTopActivity.findMainWindow(false);
                }
                "com.android.bbkmusic/.WidgetToTrackActivity".equals(freeformTopActivity.mActivityComponent.flattenToShortString());
                task.getRootTask().setVivoFreeformMiniWindowMode(true);
                if (this.mMiniFreeformGuideCount >= MINI_FREEFORM_GUIDE_MAX_TIMES && (this.mDeleteGuideCount >= 3 || !this.mListener.mIsDragDeleteUpSlide)) {
                    VSlog.d(TAG, "notifyEnterMiniFreeformFromFreeform mMiniFreeformGuideCount above 3 times");
                } else {
                    this.mMiniFreeformGuideCount = Settings.Secure.getIntForUser(this.mWmService.mContext.getContentResolver(), MINI_FREEFORM_GUIDE_COUNT, 0, -2);
                    this.mDeleteGuideCount = Settings.Secure.getIntForUser(this.mWmService.mContext.getContentResolver(), MINI_FREEFORM_DELETE_GUIDE_COUNT, 0, -2);
                    VSlog.d(TAG, "notifyEnterMiniFreeformFromFreeform mMiniFreeformGuideCount: " + this.mMiniFreeformGuideCount + ", mDeleteGuideCount: " + this.mDeleteGuideCount + ", mListener.mIsDragDeleteUpSlide: " + this.mListener.mIsDragDeleteUpSlide);
                    if ((this.mMiniFreeformGuideCount < MINI_FREEFORM_GUIDE_MAX_TIMES || this.mDeleteGuideCount < 3) && task != null && resizeBound != null) {
                        Rect miniBound = resizeBound;
                        if (operationType == 21) {
                            miniBound = getRightCornerMiniFreeformBoundsAfterCalculate(resizeBound, task, 1.0f);
                        }
                        long currentTime = System.currentTimeMillis();
                        if (currentTime - this.lastNoticeEnterMiniFreeformTime > 500) {
                            VSlog.d(TAG, "notifyEnterMiniFreeformFromFreeform miniBound: " + miniBound);
                            IVivoSmartMultiWindowHelper.getInstance(this.mWmService.mContext).showMiniFreeformGuideIfNeed(new Rect(miniBound));
                        } else {
                            VSlog.d(TAG, "notifyEnterMiniFreeformFromFreeform in 500ms don't notice show mini freeform guide");
                        }
                        this.lastNoticeEnterMiniFreeformTime = currentTime;
                    }
                }
                if (FtBuild.getRomVersion() >= 14.0f || VivoFreeformUtils.isFos15()) {
                    this.mWmService.removeShowingFreeformResizeGuide(task);
                }
                if ((FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14()) && freeformTopActivity.getActivityComponent() != null && task != null && !VivoFreeformUtils.notSupportMultiVisibleFreeform(task.getDisplayArea())) {
                    twoMiniWindowVcode(freeformTopActivity.getActivityComponent().getPackageName());
                }
            } catch (Exception e) {
                VSlog.e(TAG, "notifyEnterMiniFreeformFromFreeform", e);
            }
        }
    }

    public void notifyEnterFreeformFromMiniFreeform(Task task, boolean withTransition) {
        if (task != null) {
            try {
                VSlog.d(TAG, "notifyEnterFreeformFromMiniFreeform :" + task);
                task.setVivoFreeformMiniWindowMode(false);
                if (!withTransition) {
                    task.dispatchTaskInfoChangedIfNeeded(true);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "notifyEnterFreeformFromMiniFreeform", e);
            }
        }
    }

    public void moveToMiniFreeformDefaultPosition(final Task task, final Rect rect, int i, final int i2) {
        boolean zIsVivoLandscapeFreeformMode;
        int i3;
        if (task == null) {
            VSlog.w(TAG, "moveToMiniFreeformDefaultPosition task is null.");
            return;
        }
        final Rect rect2 = new Rect(rect);
        boolean z = i2 == 21;
        if (task.getDisplayArea() == null) {
            zIsVivoLandscapeFreeformMode = false;
            i3 = 0;
        } else {
            zIsVivoLandscapeFreeformMode = task.getDisplayArea().isVivoLandscapeFreeformMode(task);
            i3 = task.mBindedWithGptMaskLayer ? 1 : 0;
        }
        Rect freeformDefaultBounds = this.mWmService.getFreeformDefaultBounds(zIsVivoLandscapeFreeformMode, true, task.mTaskId, i3);
        if (freeformDefaultBounds == null || freeformDefaultBounds.isEmpty()) {
            VSlog.w(TAG, "moveToMiniFreeformDefaultPosition can not get default bounds.");
            return;
        }
        if (!task.isMovingToDefaultMiniFreeformRect()) {
            int defaultDisplayRotation = this.mWmService.getDefaultDisplayRotation();
            Rect miniFreeformDefaultBounds = this.mWmService.getMiniFreeformDefaultBounds(defaultDisplayRotation == 1 || defaultDisplayRotation == 3, zIsVivoLandscapeFreeformMode, (Rect) null, i3);
            if (miniFreeformDefaultBounds != null && miniFreeformDefaultBounds.left == freeformDefaultBounds.left && miniFreeformDefaultBounds.top == freeformDefaultBounds.top) {
                VSlog.d(TAG, "moveToMiniFreeformDefaultPosition setIsMovingToDefaultMiniFreeformRect true task:" + task);
                task.setIsMovingToDefaultMiniFreeformRect(true);
            }
        }
        VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Mini_Key", "moveToMiniFreeformDefaultPosition vivofreeform regular2mini defaultBounds:" + freeformDefaultBounds + " task:" + task + " isFreeformScaleGesture:" + z);
        if (i != 0 && i < freeformDefaultBounds.width()) {
            rect2.set(freeformDefaultBounds);
        } else if (z || this.mListener.helper.isLessThanFreeformMiniWindowCritical(task, VivoFreeformUtils.isLandscapeFreeformMode(task.getTopResumedActivity()))) {
            float displaySizeWidth = (getDisplaySizeWidth() - i) - this.mListener.helper.mMiniFreeformDefaultGapWidth;
            if (this.mWmService.getDefaultDisplayRotation() == 1 && !isFullScreenApp() && !this.mListener.helper.mUnFoldableState && !VivoFreeformUtils.sIsPadDevice) {
                displaySizeWidth -= getNavigationHeight(this.mWmService.mContext);
            }
            rect2.offsetTo((int) displaySizeWidth, freeformDefaultBounds.top);
        } else {
            rect2.set(freeformDefaultBounds);
        }
        rect2.set(VivoFreeformTaskBoundsUtils.adjustFreeformBoundsWhenUnMinimized(task, rect2, "regularToMini"));
        if (task.getVivoInjectInstance() != null) {
            task.getVivoInjectInstance().limitBoundsForVivoFreeform(rect2);
        }
        if (!z && this.mAnimationController.isAnimatorRunning(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MAX_DAMP_REBOUND)) {
            UiThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoMiniFreeformGestureHelper.2
                @Override // java.lang.Runnable
                public void run() {
                    VivoMiniFreeformGestureHelper.this.mAnimationController.cancelAnimation(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MAX_DAMP_REBOUND);
                    WindowManagerGlobalLock windowManagerGlobalLock = VivoMiniFreeformGestureHelper.this.mWmService.mGlobalLock;
                    WindowManagerService.boostPriorityForLockedSection();
                    synchronized (windowManagerGlobalLock) {
                        try {
                            VivoMiniFreeformGestureHelper.this.startBoundChangeTransition(rect, rect2, task, i2);
                        } catch (Throwable th) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            throw th;
                        }
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                }
            });
        } else {
            startBoundChangeTransition(rect, rect2, task, i2);
        }
    }

    public void startResizeTaskTransitionIfNeeded(Rect bound, Task task) {
        try {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    TransitionController transitionController = this.mWmService.mAtmService.getTransitionController();
                    Transition newTransition = (transitionController.isCollecting() || transitionController.getTransitionPlayer() == null) ? null : transitionController.createTransition(1510);
                    VSlog.d(TAG, "startResizeTaskTransition transition: " + newTransition);
                    VivoFreeformTaskInfo info = new VivoFreeformTaskInfo();
                    info.mTaskId = task.mTaskId;
                    info.mDisplayBounds.set(bound);
                    if (newTransition != null) {
                        transitionController.requestStartTransition(newTransition, task, (RemoteTransition) null, (TransitionRequestInfo.DisplayChange) null);
                        transitionController.collect(task);
                        Rect taskBound = new Rect(bound);
                        this.mListener.scaleForFreeformWindow(taskBound, new Rect(), task.getTopMostActivity(), true);
                        taskBound.offsetTo(0, 0);
                        task.resize(taskBound, 2, false);
                        newTransition.setReady(task, true);
                    } else {
                        transitionController.collect(task);
                        Rect taskBound2 = new Rect(bound);
                        this.mListener.scaleForFreeformWindow(taskBound2, new Rect(), task.getTopMostActivity(), true);
                        taskBound2.offsetTo(0, 0);
                        task.resize(taskBound2, 2, false);
                    }
                    info.freeformScale = this.mWmService.getPendingFreeformScale();
                    task.getTaskDisplayArea().updateVivoFreeformTaskInfo(task, info);
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        } catch (Exception e) {
            VSlog.e(TAG, "startResizeTaskTransition failed.", e);
        }
    }

    public void startBoundChangeTransition(final Rect startBound, final Rect endBound, final Task task, final int operationType) throws Throwable {
        WindowManagerGlobalLock windowManagerGlobalLock;
        if (operationType == 22 || operationType == 23 || operationType == 40) {
            resizeTaskBoundWhenTransition(startBound, endBound, task, operationType);
            return;
        }
        try {
            windowManagerGlobalLock = this.mWmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
        } catch (Exception e) {
            e = e;
        }
        try {
            try {
                synchronized (windowManagerGlobalLock) {
                    try {
                        final TransitionController controller = this.mWmService.mAtmService.getTransitionController();
                        final Transition transition = new Transition(1508, 0, controller, this.mWmService.mSyncEngine);
                        VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Mini_Key", "startBoundChangeTransition create TRANSIT_VIVO_MINI_FREEFORM_CHANGE task:" + task);
                        controller.startCollectOrQueue(transition, new TransitionController.OnStartCollect() { // from class: com.android.server.wm.VivoMiniFreeformGestureHelper$$ExternalSyntheticLambda0
                            public final void onCollectStarted(boolean z) {
                                this.f$0.lambda$startBoundChangeTransition$0(controller, transition, task, startBound, endBound, operationType, z);
                            }
                        });
                        WindowManagerService.resetPriorityAfterLockedSection();
                    } catch (Throwable th) {
                        th = th;
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
            } catch (Throwable th2) {
                th = th2;
            }
        } catch (Exception e2) {
            e = e2;
            VSlog.e(TAG, "resizeTaskBoundWhenTransition failed.", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startBoundChangeTransition$0(TransitionController controller, Transition transition, Task task, Rect startBound, Rect endBound, int operationType, boolean deferred) {
        controller.requestStartTransition(transition, task, (RemoteTransition) null, (TransitionRequestInfo.DisplayChange) null);
        controller.collect(task);
        resizeTaskBoundWhenTransition(startBound, endBound, task, operationType);
        transition.setVivoFreeformKnownChange(task);
        transition.setReady(task, true);
    }

    private void resizeTaskBoundWhenTransition(Rect startBound, Rect endBound, Task task, int operationType) {
        if (task.getDisplayArea() == null) {
            VSlog.d(TAG, task + " has been removed probably.");
            return;
        }
        Rect temp = new Rect(endBound);
        if (task.getTopMostActivity() != null && GameSdkInfoListener.GAME_PUBG_PKG.equals(task.getTopMostActivity().packageName) && operationType == 3) {
            this.mListener.scaleForFreeformWindow(temp, new Rect(), task.getTopMostActivity(), false);
        } else {
            this.mListener.scaleForFreeformWindow(temp, new Rect(), task.getTopResumedActivity(), false);
        }
        this.mListener.helper.limitedBounds(endBound, task);
        Rect finalBound = new Rect(endBound);
        task.setAnimChangeInfo(new Rect(startBound), new Rect(finalBound), operationType);
        if (operationType == 3) {
            Rect realBound = new Rect(temp);
            realBound.offsetTo(0, 0);
            Rect taskBound = new Rect(realBound);
            task.getBounds(taskBound);
            if (taskBound.width() != realBound.width()) {
                task.resize(new Rect(realBound), 2, false);
            }
        }
        VivoFreeformTaskInfo taskInfo = new VivoFreeformTaskInfo();
        taskInfo.mTaskId = task.mTaskId;
        taskInfo.mDisplayBounds = finalBound;
        taskInfo.freeformScale = this.mWmService.getPendingFreeformScale();
        task.getDisplayArea().updateVivoFreeformTaskInfo(task, taskInfo);
        handleFreeformResizeGuide(task);
    }

    public boolean isFullScreenApp() {
        int sysUiFl = -1;
        WindowState windowState = this.mWmService.getDefaultDisplayContentLocked().getDisplayPolicy().mTopFullscreenOpaqueWindowState;
        if (windowState != null && windowState.mAttrs != null) {
            sysUiFl = windowState.mAttrs.systemUiVisibility | windowState.mAttrs.subtreeSystemUiVisibility;
        }
        boolean hideNavBar = (sysUiFl & 2) != 0;
        try {
            return Settings.System.getInt(this.mWmService.mContext.getContentResolver(), "vivo_fullscreen_flag", 0) == 1 && hideNavBar;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public void moveToMiniFreeformInScreen(Task miniFreeformTask, Rect startRect, Rect finalRect) {
        VSlog.d(TAG, "moveToMiniFreeformInScreen(): startRect:" + startRect + ", finalRect:" + finalRect + ", task:" + miniFreeformTask);
        moveMiniFreeformPositionAnimation(miniFreeformTask, startRect, finalRect, 1.0f, VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MINI_FREEFORM_SHOW, VivoDragStateImpl.VIEW_DURATION, new PathInterpolator(0.25f, 0.1f, 0.25f, 1.0f), null);
    }

    public void moveToMiniFreeformOutScreen(Task miniFreeformTask, Rect startRect, Rect finalRect) {
        VSlog.d(TAG, "moveToMiniFreeformOutScreen(): startRect:" + startRect + ", finalRect:" + finalRect + ", task:" + miniFreeformTask);
        moveMiniFreeformPositionAnimation(miniFreeformTask, startRect, finalRect, 1.0f, VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MINI_FREEFORM_SHOW, 200, new PathInterpolator(0.0f, 0.0f, 0.6f, 1.0f), VivoFreeFormGestureAnimationController.MiniFreeFormShowAction.MOVE_OUT);
    }

    public void moveMiniOutScreenDelete(Task miniFreeformTask, Rect startRect, Rect finalRect) {
        VSlog.d(TAG, "moveMiniOutScreenDelete(): startRect:" + startRect + ", finalRect:" + finalRect + ", task:" + miniFreeformTask);
        moveMiniFreeformPositionAnimation(miniFreeformTask, startRect, finalRect, 1.0f, VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MINI_FREEFORM_SHOW, AnimationUtils.INDICATOR_HIDE_DURATION, new PathInterpolator(0.3f, 0.0f, 1.0f, 1.0f), VivoFreeFormGestureAnimationController.MiniFreeFormShowAction.MOVE_OUT);
    }

    public void onMoveToMiniFreeformOutScreenEnd(Rect finalBounds) {
        Task rootTask = this.mRootTask;
        if (rootTask == null) {
            VSlog.e(TAG, "onMoveToMiniFreeformOutScreenEnd(): rootTask is null");
            return;
        }
        if (this.mIsMoveOutDelete) {
            VSlog.d(TAG, "fastDelete  onMoveToMiniFreeformOutScreenEnd(): finalBounds:" + finalBounds);
            this.mListener.onMiniFreeformShowAnimationEnd(rootTask, finalBounds);
            rootTask.setFreeformTaskAnimating(true);
            exitFreeform(rootTask);
            rootTask.setFreeformTaskAnimating(false);
            this.mIsMoveOutDelete = false;
            Settings.Secure.putIntForUser(this.mWmService.mContext.getContentResolver(), MINI_FREEFORM_DELETE_GUIDE_COUNT, 3, -2);
            return;
        }
        ActivityRecord activityRecord = rootTask.getTopRealVisibleActivity();
        if (activityRecord != null) {
            try {
                VSlog.d(TAG, "onMoveToMiniFreeformOutScreenEnd(): finalBounds:" + finalBounds);
                Bundle bundle = getMinimizeVivoFreeFormInfo(finalBounds, finalBounds, rootTask, true);
                this.mListener.clearLeashForAnim(rootTask);
                rootTask.getSyncTransaction().setPosition(rootTask.getSurfaceControl(), finalBounds.left, finalBounds.top);
                this.mWmService.mAtmService.minimizeVivoFreeForm(activityRecord.appToken, activityRecord.packageName, bundle, true);
                int currentUserId = this.mWmService.mAtmService.mAmInternal.getCurrentUserId();
                Settings.System.putIntForUser(this.mWmService.mAtmService.mContext.getContentResolver(), "freeform_minimize", 1, currentUserId);
                return;
            } catch (Exception e) {
                VSlog.e(TAG, "onMoveToMiniFreeformOutScreenEnd():", e);
                return;
            }
        }
        VSlog.e(TAG, "onMoveToMiniFreeformOutScreenEnd(): activityRecord is null. rootTask:" + rootTask);
    }

    public void moveMiniFreeformPositionAnimation(final Task miniFreeformTask, final Rect startRect, final Rect finalRect, final float scale, final VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType type, final int duration, final PathInterpolator pathInterpolator, final VivoFreeFormGestureAnimationController.MiniFreeFormShowAction action) {
        VSlog.d(TAG, "fastDelete moveMiniFreeformPositionAnimation:startRect=" + startRect + ", finalRect=" + finalRect + ", task=" + miniFreeformTask);
        if (!VivoFreeformGesturesHelper.isTwoFloatNumberEqual(finalRect.left, startRect.left) || !VivoFreeformGesturesHelper.isTwoFloatNumberEqual(finalRect.top, startRect.top)) {
            if (miniFreeformTask != null && !miniFreeformTask.isMovingToDefaultMiniFreeformRect()) {
                Rect defaultBounds = this.mListener.getMiniFreeformDefaultBounds(miniFreeformTask);
                if (finalRect.left == defaultBounds.left && finalRect.top == defaultBounds.top) {
                    VSlog.d(TAG, "setIsMovingToDefaultMiniFreeformRect true task:" + miniFreeformTask);
                    miniFreeformTask.setIsMovingToDefaultMiniFreeformRect(true);
                }
            }
            this.mAnimationHandler.post(new Runnable() { // from class: com.android.server.wm.VivoMiniFreeformGestureHelper.3
                @Override // java.lang.Runnable
                public void run() {
                    WindowManagerGlobalLock windowManagerGlobalLock = VivoMiniFreeformGestureHelper.this.mWmService.mGlobalLock;
                    WindowManagerService.boostPriorityForLockedSection();
                    synchronized (windowManagerGlobalLock) {
                        try {
                            if (miniFreeformTask == null) {
                                VSlog.e(VivoMiniFreeformGestureHelper.TAG, "moveMiniFreeformPositionAnimation: run(): miniFreeformTask is null");
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return;
                            }
                            if (miniFreeformTask.getAnimationLeash() == null || !miniFreeformTask.getAnimationLeash().isValid() || miniFreeformTask.mSurfaceAnimator.getAnimationType() != 32768) {
                                VivoMiniFreeformGestureHelper.this.mListener.createLeashForAnim(miniFreeformTask.getRootTask(), new Point(startRect.left, startRect.top));
                            }
                            SurfaceControl animLeash = miniFreeformTask.getAnimationLeash();
                            if (animLeash == null || !animLeash.isValid()) {
                                VSlog.d(VivoMiniFreeformGestureHelper.TAG, "moveMiniFreeformPositionAnimation: mini freeform anim leash is null or invalid.");
                                if (miniFreeformTask.getRootTask() != null && miniFreeformTask.getRootTask().getSurfaceControl() != null && miniFreeformTask.getRootTask().getSurfaceControl().isValid()) {
                                    animLeash = miniFreeformTask.getRootTask().getSurfaceControl();
                                }
                                VSlog.d(VivoMiniFreeformGestureHelper.TAG, "moveMiniFreeformPositionAnimation: mini freeform surface control is null or invalid.");
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return;
                            }
                            VSlog.d(VivoMiniFreeformGestureHelper.TAG, "fastDelete moveMiniFreeformPositionAnimation startrect=" + startRect + ", finalRect=" + finalRect);
                            VivoMiniFreeformGestureHelper.this.mAnimationController.startAnimation(new VivoFreeFormGestureAnimationController.FreeFormGestureAnimInfo(type, animLeash, miniFreeformTask.getRootTask(), startRect, finalRect, scale, duration, pathInterpolator, action));
                            VSlog.d(VivoMiniFreeformGestureHelper.TAG, "setIsMovingToDefaultMiniFreeformRect false task:" + miniFreeformTask);
                            miniFreeformTask.setIsMovingToDefaultMiniFreeformRect(false);
                            WindowManagerService.resetPriorityAfterLockedSection();
                        } catch (Throwable th) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            throw th;
                        }
                    }
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean passedSlop(int x, int y) {
        return Math.abs(x - (this.mTouchDownX - this.mOffsetX)) > this.mDragSlop || Math.abs(y - (this.mTouchDownY - this.mOffsetY)) > this.mDragSlop;
    }

    public void onActionDown(MotionEvent motionEvent) {
        ActivityRecord activityRecord;
        int x = (int) motionEvent.getX();
        int y = (int) motionEvent.getY();
        try {
            if (this.mMiniRect.contains(x, y) && this.mRootTask != null && this.mRootTask.isVivoFreeformMiniWindowMode() && (activityRecord = this.mRootTask.getTopRealVisibleActivity()) != null) {
                VSlog.d(TAG, "onActionDown : (" + x + VivoWmsFoldUiUtil.COMMA_SEPARATOR + y + ")");
                this.mListener.helper.cancelEventsForOthers(activityRecord.getDisplayId());
                boolean z = true;
                this.mCheckForDragging = true;
                this.hasNotifyShowGuideWhenMove = false;
                this.mTouchDownX = x;
                this.mTouchDownY = y;
                this.mRootTask.getBounds(this.mOriginBounds);
                this.mLastMovingBounds.setEmpty();
                resetCheckDetectValueWhenDown(this.mRootTask.getBounds(), x, y);
                initMiniFreeFormWaterSlideAnimHelper();
                this.mOffsetX = (int) (motionEvent.getRawX() - this.mMiniRect.left);
                this.mOffsetY = (int) (motionEvent.getRawY() - this.mMiniRect.top);
                this.mMiniFreeFormSlideHelper.touchListenerInitiator(motionEvent);
                TaskDisplayArea displayArea = this.mRootTask.getDisplayArea();
                MiniFreeFormWaterSlideAnimCallbackHelper miniFreeFormWaterSlideAnimCallbackHelper = this.mMiniFreeFormSlideHelper;
                int iWidth = this.mMiniRect.width();
                int iHeight = this.mMiniRect.height();
                if (displayArea == null || !displayArea.isVivoLandscapeFreeformMode(this.mRootTask)) {
                    z = false;
                }
                miniFreeFormWaterSlideAnimCallbackHelper.setWindowSize(iWidth, iHeight, z);
                this.mMiniFreeFormSlideHelper.setEdgeSize(this.mListener.helper.mMiniFreeformDefaultGapWidth, this.mListener.helper.mMiniFreeformDefaultGapHeight);
                this.mMiniFreeFormSlideHelper.touchListenerActionDown(this.mOffsetX, this.mOffsetY);
            }
        } catch (Exception exception) {
            VSlog.e(TAG, "onActionDown Exception:", exception);
        }
    }

    public void onActionMove(MotionEvent motionEvent) {
        int x = (int) motionEvent.getX();
        int y = (int) motionEvent.getY();
        try {
            if (this.mCheckForDragging && this.mRootTask != null) {
                if (this.mRootTask.isVivoFreeformMiniWindowMode()) {
                    ActivityRecord activityRecord = this.mRootTask.getTopRealVisibleActivity();
                    if (VivoFreeformUtil.DEBUG) {
                        VSlog.d(TAG, "onActionMove : (" + x + VivoWmsFoldUiUtil.COMMA_SEPARATOR + y + "),mCheckForDragging=" + this.mCheckForDragging);
                    }
                    TransitionController transitionController = this.mWmService.mAtmService.getTransitionController();
                    if (!transitionController.canAssignLayers(this.mRootTask)) {
                        VSlog.d(TAG, "onActionMove:isPlaying = " + transitionController.isPlaying() + ", inTransition = " + transitionController.inTransition() + ", isCollecting = " + transitionController.isCollecting());
                        return;
                    }
                    if (this.mIsDragging) {
                        checkIfEnterDeleteDetectAreaWhenMove(x, y);
                    }
                    try {
                        this.mMiniFreeFormSlideHelper.touchListenerInitiator(motionEvent);
                        this.mMiniFreeFormSlideHelper.touchListenerActionMove();
                        if (this.mHandle < 0) {
                            this.mHandle = VivoFreeformPerformanceManager.acquireRefreshRate(this.mHandle, SceneManager.ANIMATION_SCENE, VivoFreeformPerformanceManager.REASON_FREEFORM_DRAG_MINI, 0, 8, 0, 0, activityRecord.getPid());
                        }
                        this.mBeginMoveTask = true;
                    } catch (Exception e) {
                        exception = e;
                        VSlog.e(TAG, "onActionMove Exception:", exception);
                    }
                }
            }
        } catch (Exception e2) {
            exception = e2;
        }
    }

    public void onActionUpOrCancel(MotionEvent motionEvent) {
        int x = (int) motionEvent.getX();
        int y = (int) motionEvent.getY();
        try {
            if (this.mCheckForDragging && this.mRootTask != null && this.mRootTask.isVivoFreeformMiniWindowMode()) {
                boolean isVisible = this.mRootTask.isVisible() && this.mRootTask.isVisibleRequested();
                VSlog.d(TAG, "onActionUpOrCancel : (" + x + VivoWmsFoldUiUtil.COMMA_SEPARATOR + y + "), action = " + motionEvent.getAction() + "  isVisible = " + isVisible + "  " + this.mIsDragging);
                if (this.mIsDragging && (motionEvent.getActionMasked() == 3 || !isVisible)) {
                    VSlog.d(TAG, "onActionUpOrCancel cancel");
                    notifyRemoveDeleteAreaWhenUp();
                    finishMovingTask(x, y, this.mOriginBounds, false, false);
                    if (this.mMiniFreeFormSlideHelper != null) {
                        this.mMiniFreeFormSlideHelper.cancel();
                    }
                    this.mIsDragging = false;
                } else if ((motionEvent.getActionMasked() == 1 || motionEvent.getActionMasked() == 5) && this.mIsDragging) {
                    notifyRemoveDeleteAreaWhenUp();
                    this.mIsRemoveTask = needRemoveFreeformWhenActionUp(x, y);
                    if (this.mMiniFreeFormSlideHelper != null) {
                        this.mIsSlideAnimationFlingRunning = true;
                        this.mMiniFreeFormSlideHelper.touchListenerInitiator(motionEvent);
                        this.mMiniFreeFormSlideHelper.touchListenerActionUp(this.mIsRemoveTask);
                    }
                    this.mIsDragging = false;
                    ActivityRecord activityRecord = this.mRootTask.getTopRealVisibleActivity();
                    if (activityRecord == null) {
                        activityRecord = this.mRootTask.topRunningActivity();
                    }
                    if (this.mIsRemoveTask && activityRecord != null) {
                        VSlog.d(TAG, "notifyRemoveDeleteAreaWhenUp remove mini freeform");
                        this.mWmService.mAtmService.miniMizeWindowVivoFreeformMode(activityRecord.appToken, false);
                        updateCloseGuideCount(true);
                    }
                    if (!this.mIsRemoveTask && activityRecord != null && activityRecord.getActivityComponent() != null) {
                        VCD_FF_1.VCD_FF_5(activityRecord.getActivityComponent().getPackageName(), "2", this.mWmService.getDefaultDisplayRotation());
                    }
                    DisplayContent dc = this.mRootTask.mDisplayContent;
                    if (!this.mIsRemoveTask && dc != null && ((dc.mCurrentFocus != null && dc.mCurrentFocus.isDescendantOf(this.mRootTask)) || (dc.mFocusedApp != null && dc.mFocusedApp.isDescendantOf(this.mRootTask)))) {
                        changeFocusToTopFullScreenWindow();
                    }
                }
                this.mCheckForDragging = false;
                if (this.mAnimationHandler != null) {
                    this.mAnimationHandler.postDelayed(new Runnable() { // from class: com.android.server.wm.VivoMiniFreeformGestureHelper.4
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoMiniFreeformGestureHelper.this.mHandle = VivoFreeformPerformanceManager.releaseRefreshRate(VivoMiniFreeformGestureHelper.this.mHandle);
                        }
                    }, VivoNetEvolve.RETRY_INTERVAL_UNIT);
                }
            }
        } catch (Exception exception) {
            VSlog.e(TAG, "onActionUpOrCancel Exception:", exception);
        }
    }

    private void twoMiniWindowVcode(String cuPkg) {
        List<Bundle> bundles = this.mWmService.getVivoFreeformTasks();
        if (bundles != null && bundles.size() > 1) {
            String prePkg = "";
            String bpkg = getBackgroundPackageName();
            Bundle pre = bundles.get(0);
            bundles.get(1);
            if (pre.getBoolean("is_freeform_mini_window_mode", false)) {
                ActivityTaskManager.RootTaskInfo info = pre.getParcelable("vivo_freeform_task_info");
                if (info != null && info.topActivity != null) {
                    prePkg = info.topActivity.getPackageName();
                }
                String pkg = prePkg + VivoWmsFoldUiUtil.COMMA_SEPARATOR + cuPkg;
                String screenType = "0";
                if (VivoFreeformUtils.isFoldDev() && !this.mWmService.getDefaultDisplayContentLocked().isDefaultDisplaySecondScreen()) {
                    screenType = "1";
                }
                VCD_FF_1.VCD_FF_15(pkg, bpkg, screenType);
            }
        }
    }

    public void startMovingTask(int x, int y, Rect originBounds) {
        Rect currentBounds = new Rect(originBounds);
        currentBounds.offsetTo(x, y);
        Rect tempBounds = new Rect(currentBounds);
        if (this.mRootTask.getAnimationLeash() == null || !this.mRootTask.getAnimationLeash().isValid() || this.mRootTask.mSurfaceAnimator.getAnimationType() != 32768) {
            this.mListener.createLeashForAnim(this.mRootTask.getRootTask(), null);
        }
        this.mVivoMiniFreeformTaskPositioner.startMovingTask(currentBounds, this.mRootTask.getAnimationLeash());
        this.mWmService.scaleToDisplayBounds(tempBounds, this.mRootTask);
        if (!this.mLastMovingBounds.isEmpty() && ((isMiniFreeformToMinimizedCriticalArea(tempBounds) && !isMiniFreeformToMinimizedCriticalArea(this.mLastMovingBounds)) || (this.mListener.mIsDragDeleteUpSlide && isMiniFreeformToUpDeleteCriticalArea(tempBounds) && !isMiniFreeformToUpDeleteCriticalArea(this.mLastMovingBounds)))) {
            this.mListener.helper.vibrator();
        }
        this.mLastMovingBounds.set(tempBounds);
        if (this.mIsDragging && this.mBeginMoveTask) {
            this.mBeginMoveTask = false;
            VivoFreeformJankManager.getInstance().traceBegin("304709");
        }
    }

    public void finishMovingTask(int endX, int endY, Rect originBounds, boolean canceled, boolean needMoveOutAnim) {
        boolean z;
        Rect tempBounds = new Rect(originBounds);
        tempBounds.offsetTo(endX, endY);
        Rect finalBounds = new Rect(tempBounds);
        VSlog.d(TAG, "finishMovingTask:" + tempBounds + " canceled:" + canceled + " needMoveOutAnim:" + needMoveOutAnim);
        this.mWmService.scaleToDisplayBounds(finalBounds, this.mRootTask);
        boolean z2 = false;
        this.mBeginMoveTask = false;
        VivoFreeformJankManager.getInstance().traceEnd("304709");
        if (!canceled || !needMoveOutAnim) {
            z = false;
        } else {
            z = true;
        }
        if (adjustMiniFreeformToMinimizedCriticalArea(finalBounds, z)) {
            if (needMoveOutAnim) {
                if (canceled) {
                    this.mListener.helper.vibrator();
                }
                moveToMiniFreeformOutScreen(this.mRootTask, tempBounds, finalBounds);
                return;
            }
            onMoveToMiniFreeformOutScreenEnd(finalBounds);
            return;
        }
        if (this.mListener.mIsDragDeleteUpSlide) {
            if (canceled && needMoveOutAnim) {
                z2 = true;
            }
            if (needMoveOutScreenDelete(finalBounds, z2)) {
                VSlog.d(TAG, "fastDelete finishMovingTask needMoveOutScreenDelete tempBounds:" + tempBounds + "finalbounds:" + finalBounds);
                this.mIsMoveOutDelete = true;
                moveMiniOutScreenDelete(this.mRootTask, tempBounds, finalBounds);
                return;
            }
        }
        if (!this.mIsRemoveTask && isNeedAdjustMiniFreeformPosition(finalBounds)) {
            VSlog.d(TAG, "adjustMiniFreeformPosition:" + finalBounds);
            moveToMiniFreeformInScreen(this.mRootTask, tempBounds, finalBounds);
            return;
        }
        this.mListener.onMiniFreeformShowAnimationEnd(this.mRootTask, finalBounds);
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (this.mRootTask != null) {
                    this.mRootTask.cancelAnimation();
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public boolean isNeedAdjustMiniFreeformPosition(Rect checkBounds) {
        boolean needAdjustPosition = false;
        int displayWidth = getDisplaySizeWidth();
        int displayHeight = getDisplaySizeHeight();
        VSlog.d(TAG, "displayWidth = " + displayWidth + ", displayHeight = " + displayHeight);
        if (checkBounds.left < this.mListener.helper.mMiniFreeformDefaultGapWidth) {
            checkBounds.offsetTo(this.mListener.helper.mMiniFreeformDefaultGapWidth, checkBounds.top);
            needAdjustPosition = true;
        }
        if (checkBounds.right > displayWidth - this.mListener.helper.mMiniFreeformDefaultGapWidth) {
            checkBounds.offsetTo((displayWidth - this.mListener.helper.mMiniFreeformDefaultGapWidth) - checkBounds.width(), checkBounds.top);
            needAdjustPosition = true;
        }
        if (checkBounds.top < this.mListener.helper.mMiniFreeformDefaultGapHeight) {
            checkBounds.offsetTo(checkBounds.left, this.mListener.helper.mMiniFreeformDefaultGapHeight);
            needAdjustPosition = true;
        }
        if (checkBounds.bottom > displayHeight - this.mListener.helper.mMiniFreeformDefaultGapHeight) {
            checkBounds.offsetTo(checkBounds.left, (displayHeight - this.mListener.helper.mMiniFreeformDefaultGapHeight) - checkBounds.height());
            return true;
        }
        return needAdjustPosition;
    }

    public boolean isMiniFreeformToMinimizedCriticalArea(Rect finalBounds) {
        return ((float) finalBounds.left) < ((float) (-finalBounds.width())) / 3.0f || ((float) finalBounds.left) > ((float) getDisplaySizeWidth()) - ((((float) finalBounds.width()) * 2.0f) / 3.0f);
    }

    public boolean isMiniFreeformToUpDeleteCriticalArea(Rect finalBounds) {
        return ((float) finalBounds.top) <= ((float) (-finalBounds.height())) * 0.3f;
    }

    public boolean adjustMiniFreeformToMinimizedCriticalArea(Rect finalBounds, boolean moveOut) {
        int oneThirdWidth = (int) ((finalBounds.width() / 3.0f) + 0.5f);
        int twoThirdsWidth = (int) (((finalBounds.width() * 2.0f) / 3.0f) + 0.5f);
        if (finalBounds.left < (-oneThirdWidth) || (moveOut && finalBounds.left < 0.5f)) {
            finalBounds.offset(-finalBounds.right, 0);
            return true;
        }
        Point displayFrame = new Point();
        this.mWmService.mContext.getDisplay().getRealSize(displayFrame);
        if (finalBounds.left <= displayFrame.x - twoThirdsWidth && (!moveOut || finalBounds.right <= displayFrame.x - 0.5f)) {
            return false;
        }
        finalBounds.offset(displayFrame.x - finalBounds.left, 0);
        return true;
    }

    public boolean needMoveOutScreenDelete(Rect finalBounds, boolean isSlide) {
        float deleteHeight = finalBounds.height() * 0.3f;
        if ((finalBounds.top < (-deleteHeight) && !isSlide) || (finalBounds.top < 0 && isSlide)) {
            finalBounds.offset(0, -finalBounds.height());
            return true;
        }
        VSlog.d(TAG, "needMoveOutScreenDelete false: finalBounds.top:" + finalBounds.top + "deleteHeight:" + deleteHeight + "isSlide:" + isSlide);
        return false;
    }

    public Bundle getMinimizeVivoFreeFormInfo(Rect scaleRealtimeRect, Rect scaledBound, Task freeFormTask, boolean moveOutScreen) {
        List<Bundle> bundles = this.mWmService.getVivoFreeformTasks();
        boolean repetitive = false;
        if (bundles != null) {
            for (Bundle bundle : bundles) {
                boolean z = bundle.getBoolean("is_minimized", false);
                repetitive = z;
                if (z) {
                    break;
                }
            }
        }
        boolean miniState = false;
        ActivityRecord activityRecord = freeFormTask.getTopRealVisibleActivity();
        if (activityRecord != null) {
            miniState = this.mWmService.isVivoFreeformMiniWindowMode(activityRecord.appToken);
        }
        return VivoFreeFormMinimizeHelper.getMinimizeVivoFreeFormInfo(this.mWmService, scaleRealtimeRect, scaledBound, freeFormTask != null ? freeFormTask.getDisplayArea().getVivoFreeformTaskScale(freeFormTask.getRootTask()) : 1.0f, repetitive, miniState, moveOutScreen);
    }

    public void changeFocusToTopFullScreenWindow() {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                WindowState topFullWindow = getTopFullScreenWindow();
                VSlog.d(TAG, "changeFocusToTopFullScreenWindow: " + topFullWindow);
                if (topFullWindow != null && topFullWindow.mActivityRecord != null) {
                    Task rootTask = topFullWindow.getRootTask();
                    if (rootTask != null && rootTask.isVisible()) {
                        this.mWmService.mAtmService.setFocusedTask(rootTask.mTaskId, topFullWindow.mActivityRecord);
                    } else {
                        VSlog.e(TAG, "changeFocusToTopFullScreenWindow: " + topFullWindow + ", root task is null!! ");
                    }
                }
                this.mWmService.updateFocusedWindowLocked(0, true);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public WindowState getTopFullScreenWindow() {
        try {
            ActivityRecord activityRecord = this.mWmService.getDefaultDisplayContentLocked().getDefaultTaskDisplayArea().getTopRootTaskInWindowingMode(1).getTopVisibleActivity();
            if (activityRecord != null && !activityRecord.isState(ActivityRecord.State.STOPPED)) {
                return activityRecord.findMainWindow(false);
            }
            return null;
        } catch (Exception e) {
            VSlog.d(TAG, "getTopFullScreenWindow:", e);
            return null;
        }
    }

    @Override // com.android.server.wm.VivoBaseFreeformGestureHelper
    protected int getCurrentOrientationShowDeleteCount() {
        return isPortrait() ? this.mPortraitMiniFreeFromCloseGuideCount : this.mLandscapeMiniFreeFromCloseGuideCount;
    }

    @Override // com.android.server.wm.VivoBaseFreeformGestureHelper
    protected void startScaleMinFreeformWhenEnterDeleteArea() {
        SurfaceControl animLeash;
        VSlog.d(TAG, "startScaleMinFreeformWhenEnterDeleteArea:" + this.mRootTask);
        if (this.mRootTask == null) {
            return;
        }
        if (this.mRootTask.getAnimationLeash() == null || !this.mRootTask.getAnimationLeash().isValid() || this.mRootTask.mSurfaceAnimator.getAnimationType() != 32768) {
            this.mListener.createLeashForAnim(this.mRootTask.getRootTask(), null);
        }
        SurfaceControl animLeash2 = this.mRootTask.getAnimationLeash();
        if (animLeash2 == null || !animLeash2.isValid()) {
            VSlog.d(TAG, "startScaleMinFreeformWhenEnterDeleteArea: mini freeform anim leash is null or invalid.");
            if (this.mRootTask.getRootTask() == null || this.mRootTask.getRootTask().getSurfaceControl() == null || !this.mRootTask.getRootTask().getSurfaceControl().isValid()) {
                VSlog.d(TAG, "startScaleMinFreeformWhenEnterDeleteArea: mini freeform surface control is null or invalid.");
                return;
            }
            animLeash = this.mRootTask.getRootTask().getSurfaceControl();
        } else {
            animLeash = animLeash2;
        }
        this.mAnimationController.startAnimation(new VivoFreeFormGestureAnimationController.FreeFormGestureAnimInfo(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MINI_FREEFORM_DELETE_SCALE, animLeash, this.mRootTask.getRootTask(), null, null, 1.0f, 300, null, null));
    }

    @Override // com.android.server.wm.VivoBaseFreeformGestureHelper
    protected void cancelScaleMinFreeformWhenExitDeleteArea() {
        VSlog.d(TAG, "cancelScaleMinFreeformWhenExitDeleteArea");
        this.mAnimationController.cancelAnimation(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MINI_FREEFORM_DELETE_SCALE_BACK);
    }

    public Rect getRightCornerMiniFreeformBoundsAfterCalculate(Rect finalRect, Task task, float scale) {
        float endX;
        float endY;
        if (this.mWmService != null && finalRect != null && task != null) {
            Rect returnRect = new Rect(finalRect);
            if (scale < 1.0f) {
                Rect bounds = new Rect(finalRect);
                this.mWmService.scaleToDisplayBounds(bounds, task);
                int scaleWidth = (int) ((bounds.width() * scale) + 0.5f);
                int scaleHeight = (int) ((bounds.height() * scale) + 0.5f);
                returnRect.set(returnRect.left, returnRect.top, returnRect.left + scaleWidth, returnRect.top + scaleHeight);
                VSlog.i(TAG, "getRightCornerMiniFreeformBoundsAfterCalculate scale < 1.0f , returnRect: " + returnRect);
            } else if (VivoFreeformGesturesHelper.isTwoFloatNumberEqual(scale, 1.0f)) {
                Task otherVisibleFreeformTask = getOtherVisibleFreeformTask(task);
                if (this.mListener != null) {
                    if (otherVisibleFreeformTask == null) {
                        Rect defaultBounds = this.mListener.getMiniFreeformDefaultBounds(task);
                        VSlog.i(TAG, "getRightCornerMiniFreeformBoundsAfterCalculate defaultBounds: " + defaultBounds + "; finalRect: " + finalRect);
                        if (finalRect.width() < defaultBounds.width()) {
                            return defaultBounds;
                        }
                        endX = ((getDisplaySizeWidth() - returnRect.width()) - this.mListener.helper.mMiniFreeformDefaultGapWidth) - adjustNavigationHeightIfNeed();
                        endY = this.mListener.helper.mMiniFreeformDefaultGapHeight;
                        VSlog.i(TAG, "getRightCornerMiniFreeformBoundsAfterCalculate scale = 1.0f , signal mini freeform");
                    } else {
                        Rect defaultBounds2 = this.mListener.getMiniFreeformDefaultBounds(task);
                        VSlog.i(TAG, "getRightCornerMiniFreeformBoundsAfterCalculate scale = 1.0f , dual mini freeform defaultBounds: " + defaultBounds2);
                        if (finalRect.width() < defaultBounds2.width()) {
                            return defaultBounds2;
                        }
                        endX = ((getDisplaySizeWidth() - returnRect.width()) - this.mListener.helper.mMiniFreeformDefaultGapWidth) - adjustNavigationHeightIfNeed();
                        endY = defaultBounds2.top;
                        VSlog.i(TAG, "getRightCornerMiniFreeformBoundsAfterCalculate scale = 1.0f , dual mini freeform");
                    }
                    int width = returnRect.width();
                    int height = returnRect.height();
                    returnRect.offsetTo((int) endX, (int) endY);
                    returnRect.set(returnRect.left, returnRect.top, returnRect.left + width, returnRect.top + height);
                    VSlog.i(TAG, "getRightCornerMiniFreeformBoundsAfterCalculate mini freeform returnRect: " + returnRect);
                }
            }
            return returnRect;
        }
        VSlog.i(TAG, "getRightCornerMiniFreeformBoundsAfterCalculate exception param , return finalRect: " + finalRect);
        return finalRect;
    }

    private int adjustNavigationHeightIfNeed() {
        boolean isUnFoldState = VivoFreeformUtils.isFoldDev() && !"local:secondary".equals(this.mWmService.mContext.getDisplay().getUniqueId());
        if (("phone".equals(FtDeviceInfo.getDeviceType()) || !isUnFoldState) && !VivoFreeformUtils.sIsPadDevice) {
            DisplayContent displayContent = this.mWmService.getDefaultDisplayContentLocked();
            int rotation = displayContent.getRotation();
            if (rotation == 1) {
                return VivoBaseFreeformGestureHelper.getNavigationHeight(this.mWmService.mContext);
            }
        }
        return 0;
    }

    private void miniSingleClickVcode(Task task) {
        String str;
        int i;
        ActivityRecord topRealVisibleActivity;
        String crossType = getCrossType();
        int defaultDisplayRotation = this.mWmService.getDefaultDisplayRotation();
        String centerPostion = getCenterPostion();
        if (task == null || (topRealVisibleActivity = task.getTopRealVisibleActivity()) == null) {
            str = "";
            i = 0;
        } else {
            str = topRealVisibleActivity.packageName;
            i = task.mBindedWithGptMaskLayer ? 1 : 0;
        }
        VCD_FF_1.VCD_FF_10(crossType, str, getBackgroundPackageName(), defaultDisplayRotation, centerPostion, this.mMiniRect, i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void miniDoubleClickVcode(Task task) {
        String str;
        int i;
        ActivityRecord topRealVisibleActivity;
        String crossType = getCrossType();
        int defaultDisplayRotation = this.mWmService.getDefaultDisplayRotation();
        String centerPostion = getCenterPostion();
        if (task == null || (topRealVisibleActivity = task.getTopRealVisibleActivity()) == null) {
            str = "";
            i = 0;
        } else {
            str = topRealVisibleActivity.packageName;
            i = task.mBindedWithGptMaskLayer ? 1 : 0;
        }
        VCD_FF_1.VCD_FF_11(crossType, str, getBackgroundPackageName(), getBackgroundPackageWindowState(), "2", defaultDisplayRotation, centerPostion, this.mMiniRect, this.mWmService.mContext, i);
    }

    private String getCrossType() {
        int height = this.mMiniRect.height();
        int width = this.mMiniRect.width();
        if (height < width) {
            return "0";
        }
        return "1";
    }

    private String getCenterPostion() {
        int screenW = getDisplaySizeWidth();
        int screenH = getDisplaySizeHeight();
        int x = 0;
        int y = 0;
        if (screenW != 0 && screenH != 0) {
            x = (this.mMiniRect.centerX() * 100) / screenW;
            y = (this.mMiniRect.centerY() * 100) / screenH;
        }
        String centerPostion = "X:" + x + "&Y:" + y;
        return centerPostion;
    }

    public String getBackgroundPackageWindowState() {
        ActivityManager.RunningTaskInfo backgroundTask;
        List<ActivityManager.RunningTaskInfo> tasks = this.mWmService.mAtmService.getTasks(2, false, false);
        if (tasks == null || tasks.size() <= 1 || (backgroundTask = tasks.get(0)) == null) {
            return "";
        }
        int windowMode = backgroundTask.configuration.windowConfiguration.getWindowingMode();
        if (windowMode == 6) {
            if (this.mWmService.isInVivoSplitHoverMode()) {
                return "3";
            }
            return "1";
        }
        if (windowMode != 86) {
            return "";
        }
        return "2";
    }

    public String getBackgroundPackageName() {
        String bgPkg = "";
        List<ActivityManager.RunningTaskInfo> tasks = this.mWmService.mAtmService.getTasks(4, true, false);
        if (tasks != null && tasks.size() > 1) {
            for (ActivityManager.RunningTaskInfo backgroundTask : tasks) {
                if (backgroundTask != null && backgroundTask.configuration.windowConfiguration.getWindowingMode() != 106 && backgroundTask.isVisible) {
                    int windowMode = backgroundTask.configuration.windowConfiguration.getWindowingMode();
                    if (windowMode != 6) {
                        if (backgroundTask.topActivity != null) {
                            bgPkg = backgroundTask.topActivity.getPackageName();
                        }
                    } else {
                        ActivityTaskManager.RootTaskInfo mainStageRootTaskInfo = this.mWmService.mAtmService.getMainStageRootTaskInfo();
                        ActivityTaskManager.RootTaskInfo sideStageRootTaskInfo = this.mWmService.mAtmService.getSideStageRootTaskInfo();
                        if (mainStageRootTaskInfo != null && sideStageRootTaskInfo != null && mainStageRootTaskInfo.topActivity != null && sideStageRootTaskInfo.topActivity != null) {
                            bgPkg = mainStageRootTaskInfo.topActivity.getPackageName() + VivoWmsFoldUiUtil.COMMA_SEPARATOR + sideStageRootTaskInfo.topActivity.getPackageName();
                        }
                    }
                }
            }
        }
        return bgPkg;
    }

    private void initMiniFreeFormWaterSlideAnimHelper() {
        if (this.mMiniFreeFormSlideHelper == null) {
            this.mMiniFreeFormSlideHelper = new MiniFreeFormWaterSlideAnimCallbackHelper(this.mWmService.mContext);
            this.mMiniFreeFormSlideHelper.addUpdateListener(new OnWaterSlideAnimUpdateListener() { // from class: com.android.server.wm.VivoMiniFreeformGestureHelper.5
                public void onUpdate(int x, int y, int type) {
                    try {
                        if (type == 2) {
                            if (VivoMiniFreeformGestureHelper.this.passedSlop(x, y)) {
                                if (!VivoMiniFreeformGestureHelper.this.mIsDragging && VivoMiniFreeformGestureHelper.this.mCurrentAreaStatus != 0) {
                                    IVivoSmartMultiWindowHelper.getInstance(VivoMiniFreeformGestureHelper.this.mWmService.mContext).notifyMiniFreeformEnterDeleteArea(VivoMiniFreeformGestureHelper.this.mCurrentAreaStatus, VivoMiniFreeformGestureHelper.this.getCurrentOrientationShowDeleteCount(), 2, 2);
                                }
                                VivoMiniFreeformGestureHelper.this.mIsDragging = true;
                                VivoMiniFreeformGestureHelper.this.startMovingTask(x, y, VivoMiniFreeformGestureHelper.this.mOriginBounds);
                                return;
                            }
                            return;
                        }
                        VivoMiniFreeformGestureHelper.this.mEndX = x;
                        VivoMiniFreeformGestureHelper.this.mEndY = y;
                        MiniFreeFormWaterSlideAnimHandler.getInstance().setValue(x, y, type);
                        MiniFreeFormWaterSlideAnimHandler.getInstance().startUpdate();
                    } catch (Exception exception) {
                        VSlog.e(VivoMiniFreeformGestureHelper.TAG, "onActionMove Exception:", exception);
                    }
                }

                public void setBlockSplitHintArea(boolean blockSplitHintArea) {
                }

                public void triggerVibrator() {
                }
            });
            this.mMiniFreeFormSlideHelper.addEndListener(new MiniOnWaterSlideAnimEndListener() { // from class: com.android.server.wm.VivoMiniFreeformGestureHelper.6
                public void onEnd(boolean canceled, boolean needMoveOutAnim) {
                    VSlog.d(VivoMiniFreeformGestureHelper.TAG, "onEnd canceled:" + canceled + " mEndX:" + VivoMiniFreeformGestureHelper.this.mEndX + " mEndY:" + VivoMiniFreeformGestureHelper.this.mEndY);
                    VivoMiniFreeformGestureHelper.this.finishMovingTask(VivoMiniFreeformGestureHelper.this.mEndX, VivoMiniFreeformGestureHelper.this.mEndY, VivoMiniFreeformGestureHelper.this.mOriginBounds, canceled, needMoveOutAnim);
                    MiniFreeFormWaterSlideAnimHandler.getInstance().endUpdate();
                    VivoMiniFreeformGestureHelper.this.mIsSlideAnimationFlingRunning = false;
                }
            });
            int rate = VivoUtils.getRefreshRate(this.mWmService.mContext);
            MiniFreeFormWaterSlideAnimHandler.getInstance().setProvider(rate);
            MiniFreeFormWaterSlideAnimHandler.getInstance().addUpdateListener(new OnUpdateHandlerListener() { // from class: com.android.server.wm.VivoMiniFreeformGestureHelper.7
                public void onUpdate(int x, int y, int action) {
                    VivoMiniFreeformGestureHelper.this.startMovingTask(x, y, VivoMiniFreeformGestureHelper.this.mOriginBounds);
                }
            });
            MiniFreeFormWaterSlideAnimHandler.getInstance().endUpdate();
        }
    }

    public Task getOtherVisibleFreeformTask(Task current) {
        if (current == null || current.getTaskDisplayArea() == null) {
            return null;
        }
        TaskDisplayArea taskDisplayArea = current.getTaskDisplayArea();
        List<Task> visibleFreeformTask = taskDisplayArea.getVisibleFreeformTasks();
        if (!visibleFreeformTask.isEmpty()) {
            int size = visibleFreeformTask.size();
            for (int i = size - 1; i >= 0; i--) {
                Task task = visibleFreeformTask.get(i);
                if (task != current) {
                    return task;
                }
            }
        }
        return null;
    }

    public void notifyDismissMiniFreeformGuide() {
        if (this.mMiniFreeformGuideCount <= MINI_FREEFORM_GUIDE_MAX_TIMES || (this.mDeleteGuideCount <= 3 && this.mListener.mIsDragDeleteUpSlide)) {
            this.mMiniFreeformGuideCount = Settings.Secure.getIntForUser(this.mWmService.mContext.getContentResolver(), MINI_FREEFORM_GUIDE_COUNT, 0, -2);
            this.mDeleteGuideCount = Settings.Secure.getIntForUser(this.mWmService.mContext.getContentResolver(), MINI_FREEFORM_DELETE_GUIDE_COUNT, 0, -2);
            if (this.mMiniFreeformGuideCount <= MINI_FREEFORM_GUIDE_MAX_TIMES || this.mDeleteGuideCount <= 3) {
                IVivoSmartMultiWindowHelper.getInstance(this.mWmService.mContext).dismissMiniFreeformGuide();
            }
        }
    }

    private void handleFreeformResizeGuide(final Task task) {
        if (task == null) {
            VSlog.d(TAG, "[handleFreeformResizeGuide] task is null, return!");
            return;
        }
        VSlog.d(TAG, "[handleFreeformResizeGuide]: task:" + task + "isMini = " + task.isVivoFreeformMiniWindowMode());
        if (task.isVivoFreeformMiniWindowMode()) {
            DisplayContent displayContent = this.mWmService.getDefaultDisplayContentLocked();
            if (VivoFreeformUtils.sIsPadDevice || (VivoFreeformUtils.isFoldDev() && displayContent != null && !"local:secondary".equals(displayContent.getDisplayInfo().uniqueId))) {
                TaskDisplayArea taskDisplayArea = displayContent.getDefaultTaskDisplayArea();
                List<Task> visibleFreeformTasks = taskDisplayArea != null ? taskDisplayArea.getVisibleFreeformTasks() : null;
                if (visibleFreeformTasks != null && visibleFreeformTasks.size() > 0) {
                    for (int i = 0; i < visibleFreeformTasks.size(); i++) {
                        Task freeformVisibleTask = visibleFreeformTasks.get(i);
                        VSlog.d(TAG, "[resizeTaskBoundWhenTransition]  freeformVisibleTask = " + freeformVisibleTask);
                        if (freeformVisibleTask != null && freeformVisibleTask != task && !freeformVisibleTask.isVivoFreeformMiniWindowMode()) {
                            this.mWmService.removeShowingFreeformResizeGuide(freeformVisibleTask);
                        }
                    }
                }
            }
            this.mWmService.getHandler().postDelayed(new Runnable() { // from class: com.android.server.wm.VivoMiniFreeformGestureHelper.8
                @Override // java.lang.Runnable
                public void run() {
                    VivoMiniFreeformGestureHelper.this.mWmService.showFreeformResizeGuideWhenVisible(task);
                }
            }, 200L);
            return;
        }
        this.mWmService.removeShowingFreeformResizeGuide(task);
    }

    public void notifyUserSwitchComplete() {
        try {
            this.mMiniFreeformGuideCount = Settings.Secure.getIntForUser(this.mWmService.mContext.getContentResolver(), MINI_FREEFORM_GUIDE_COUNT, 0, -2);
            if (FtBuild.getRomVersion() >= 15.0f && !VivoFreeformUtils.sIsPadDevice) {
                this.mDeleteGuideCount = Settings.Secure.getIntForUser(this.mWmService.mContext.getContentResolver(), MINI_FREEFORM_DELETE_GUIDE_COUNT, 0, -2);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "notifyUserSwitchComplete MINI_FREEFORM_GUIDE_COUNT Exception");
        }
    }

    public void exitFreeform(Task freeformTask) {
        VSlog.i(TAG, "fastdelete : freeformTask.taskId = " + freeformTask.getRootTaskId());
        ActivityRecord activityRecord = freeformTask.getTopRealVisibleActivity();
        if (activityRecord == null) {
            activityRecord = freeformTask.topRunningActivity();
        }
        if (activityRecord != null) {
            this.mWmService.mAtmService.miniMizeWindowVivoFreeformMode(activityRecord.token, false, true);
        }
    }
}
