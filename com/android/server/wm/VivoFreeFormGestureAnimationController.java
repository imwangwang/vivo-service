package com.android.server.wm;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.graphics.Rect;
import android.view.Surface;
import android.view.SurfaceControl;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;
import com.android.server.wm.VivoFreeFormGestureAnimationHelper;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeFormGestureAnimationController {
    private static final String TAG = "VivoFreeFormGestureAnimationController";
    private static final Map<FreeFormGestureSubAnimType, Animator> mFreeFormIndicatorAnim = new ConcurrentHashMap(6);
    private final VivoFreeformGesturesPointerEventListener mPointerEventListener;
    private final WindowManagerService mWmService;
    private final AnimatorListenerAdapter mMinimizeIndicatorListenerAdapter = new AnimatorListenerAdapter() { // from class: com.android.server.wm.VivoFreeFormGestureAnimationController.1
        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public void onAnimationCancel(Animator animation) {
            super.onAnimationCancel(animation);
        }

        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public void onAnimationEnd(Animator animation) {
            super.onAnimationEnd(animation);
            if (((VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator) animation).mCurrentAnimType == FreeFormGestureSubAnimType.MINIMIZE_DISMISS) {
                VivoFreeFormGestureAnimationController.this.mPointerEventListener.clearMinimizeIndicatorSurface();
                ((VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator) animation).mCurrentAnimType = FreeFormGestureSubAnimType.IDLE;
                ((VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator) animation).mFreeFormStarted = false;
                if (VivoFreeFormGestureAnimationController.this.mPointerEventListener.mInClearState && !VivoFreeFormGestureAnimationController.this.isAnimatorRunning()) {
                    VivoFreeFormGestureAnimationController.this.mPointerEventListener.clearGestureState();
                }
            }
        }

        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public void onAnimationStart(Animator animation) {
            super.onAnimationStart(animation);
        }
    };
    private final AnimatorListenerAdapter mMaximizeIndicatorAnimatorListenerAdapter = new AnimatorListenerAdapter() { // from class: com.android.server.wm.VivoFreeFormGestureAnimationController.2
        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public void onAnimationCancel(Animator animation) {
            super.onAnimationCancel(animation);
        }

        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public void onAnimationEnd(Animator animation) {
            super.onAnimationEnd(animation);
            if (((VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator) animation).mCurrentAnimType == FreeFormGestureSubAnimType.MAXIMIZE_INDICATOR_DISMISS) {
                VivoFreeFormGestureAnimationController.this.mPointerEventListener.clearMaximizeIndicatorSurface();
                ((VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator) animation).mCurrentAnimType = FreeFormGestureSubAnimType.IDLE;
                ((VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator) animation).mFreeFormStarted = false;
                if (VivoFreeFormGestureAnimationController.this.mPointerEventListener.mInClearState && !VivoFreeFormGestureAnimationController.this.isAnimatorRunning()) {
                    VivoFreeFormGestureAnimationController.this.mPointerEventListener.clearGestureState();
                }
                VivoFreeFormGestureAnimationController.this.mWmService.updateFreeformMiniIconVisibility(false);
            }
        }

        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public void onAnimationStart(Animator animation) {
            super.onAnimationStart(animation);
        }
    };
    private final AnimatorListenerAdapter mMaximizeLineAnimatorListenerAdapter = new AnimatorListenerAdapter() { // from class: com.android.server.wm.VivoFreeFormGestureAnimationController.3
        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public void onAnimationStart(Animator animation) {
            super.onAnimationStart(animation);
            VivoFreeFormGestureAnimationHelper.FullScreenLineFadeInAnimator animator = (VivoFreeFormGestureAnimationHelper.FullScreenLineFadeInAnimator) animation;
            if (animator.mCurrentAnimType == FreeFormGestureSubAnimType.MAXIMIZE_LINE_SHOW) {
                VivoFreeFormGestureAnimationController.this.mPointerEventListener.setFreeformResizeLimitedBorder(false);
                VivoFreeFormGestureAnimationController.this.mPointerEventListener.clearFreeformResizeBorder(false);
            }
        }

        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public void onAnimationEnd(Animator animation) {
            super.onAnimationEnd(animation);
            VivoFreeFormGestureAnimationHelper.FullScreenLineFadeInAnimator animator = (VivoFreeFormGestureAnimationHelper.FullScreenLineFadeInAnimator) animation;
            if (animator.mCurrentAnimType == FreeFormGestureSubAnimType.MAXIMIZE_LINE_DISMISS) {
                VivoFreeFormGestureAnimationController.this.mPointerEventListener.onMaximizeLineDismissAnimationEnd();
            }
            if (animator.mCurrentAnimType != FreeFormGestureSubAnimType.MAXIMIZE_LINE_SHOW) {
                VivoFreeFormGestureAnimationController.this.mPointerEventListener.clearFullscreenLineSurface();
                animator.mCurrentAnimType = FreeFormGestureSubAnimType.IDLE;
                animator.mFreeFormStarted = false;
                if (VivoFreeFormGestureAnimationController.this.mPointerEventListener.mInClearState && !VivoFreeFormGestureAnimationController.this.isAnimatorRunning()) {
                    VivoFreeFormGestureAnimationController.this.mPointerEventListener.clearGestureState();
                }
            }
        }
    };

    enum FreeFormGestureSubAnimType {
        MINIMIZE_SHOW,
        MINIMIZE_DISMISS,
        MAXIMIZE_INDICATOR_SHOW,
        MAXIMIZE_INDICATOR_DISMISS,
        MAXIMIZE_LINE_SHOW,
        MAXIMIZE_LINE_DISMISS,
        MAXIMIZE_LINE_SUCCESS,
        MINI_FREEFORM_SHOW,
        MAX_DAMP_REBOUND,
        MIN_DAMP_REBOUND,
        MINI_FREEFORM_DELETE_SCALE,
        MINI_FREEFORM_DELETE_SCALE_BACK,
        IDLE
    }

    enum MiniFreeFormShowAction {
        SCALE_DEFAULT,
        MOVE_OUT
    }

    public VivoFreeFormGestureAnimationController(VivoFreeformGesturesPointerEventListener listener, WindowManagerService service) {
        this.mPointerEventListener = listener;
        this.mWmService = service;
    }

    public Animator getFreeFormIndicatorAnim(FreeFormGestureSubAnimType type) {
        return mFreeFormIndicatorAnim.get(type);
    }

    public void startAnimation(FreeFormGestureAnimInfo animInfo) {
        VivoFreeFormAnimationAdapter vivoFreeFormAnimationAdapter;
        switch (animInfo.mType) {
            case MINIMIZE_SHOW:
                VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator minimizeIndicatorAnimator = (VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator) mFreeFormIndicatorAnim.get(animInfo.mType);
                if (minimizeIndicatorAnimator == null) {
                    minimizeIndicatorAnimator = new VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator(0.0f, 1.0f, 200L, new PathInterpolator(0.4f, 0.0f, 0.6f, 1.0f), animInfo.mSurfaceControl, true, FreeFormGestureSubAnimType.MINIMIZE_SHOW);
                    minimizeIndicatorAnimator.addListener(this.mMinimizeIndicatorListenerAdapter);
                    mFreeFormIndicatorAnim.put(animInfo.mType, minimizeIndicatorAnimator);
                }
                if (minimizeIndicatorAnimator.mCurrentAnimType == FreeFormGestureSubAnimType.IDLE && !minimizeIndicatorAnimator.mFreeFormStarted) {
                    minimizeIndicatorAnimator.mCurrentAnimType = FreeFormGestureSubAnimType.MINIMIZE_SHOW;
                    minimizeIndicatorAnimator.mFreeFormStarted = true;
                    minimizeIndicatorAnimator.start();
                    break;
                } else if (minimizeIndicatorAnimator.mCurrentAnimType == FreeFormGestureSubAnimType.MINIMIZE_DISMISS) {
                    minimizeIndicatorAnimator.mCurrentAnimType = FreeFormGestureSubAnimType.MINIMIZE_SHOW;
                    minimizeIndicatorAnimator.reverse();
                    break;
                } else if (!minimizeIndicatorAnimator.isRunning() && !minimizeIndicatorAnimator.mFreeFormStarted) {
                    minimizeIndicatorAnimator.mFreeFormStarted = true;
                    minimizeIndicatorAnimator.start();
                    break;
                }
                break;
            case MAXIMIZE_INDICATOR_SHOW:
                VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator maximizeIndicatorAnimator = (VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator) mFreeFormIndicatorAnim.get(animInfo.mType);
                if (maximizeIndicatorAnimator == null) {
                    maximizeIndicatorAnimator = new VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator(0.0f, 1.0f, 200L, new PathInterpolator(0.33f, 0.0f, 0.67f, 1.0f), animInfo.mSurfaceControl, true, animInfo.mType);
                    maximizeIndicatorAnimator.addListener(this.mMaximizeIndicatorAnimatorListenerAdapter);
                    mFreeFormIndicatorAnim.put(animInfo.mType, maximizeIndicatorAnimator);
                }
                if (maximizeIndicatorAnimator.mCurrentAnimType == FreeFormGestureSubAnimType.IDLE && !maximizeIndicatorAnimator.mFreeFormStarted) {
                    maximizeIndicatorAnimator.mCurrentAnimType = FreeFormGestureSubAnimType.MAXIMIZE_INDICATOR_SHOW;
                    maximizeIndicatorAnimator.mFreeFormStarted = true;
                    maximizeIndicatorAnimator.setDuration(200L);
                    maximizeIndicatorAnimator.start();
                    break;
                } else if (maximizeIndicatorAnimator.mCurrentAnimType == FreeFormGestureSubAnimType.MAXIMIZE_INDICATOR_DISMISS) {
                    maximizeIndicatorAnimator.mCurrentAnimType = FreeFormGestureSubAnimType.MAXIMIZE_INDICATOR_SHOW;
                    maximizeIndicatorAnimator.setDuration(200L);
                    maximizeIndicatorAnimator.reverse();
                    break;
                } else if (!maximizeIndicatorAnimator.isRunning() && !maximizeIndicatorAnimator.mFreeFormStarted) {
                    maximizeIndicatorAnimator.mFreeFormStarted = true;
                    maximizeIndicatorAnimator.setStartDelay(0L);
                    maximizeIndicatorAnimator.start();
                    break;
                }
                break;
            case MAXIMIZE_LINE_SHOW:
                VivoFreeFormGestureAnimationHelper.FullScreenLineFadeInAnimator lineShowAnimator = (VivoFreeFormGestureAnimationHelper.FullScreenLineFadeInAnimator) mFreeFormIndicatorAnim.get(animInfo.mType);
                if (lineShowAnimator == null) {
                    lineShowAnimator = new VivoFreeFormGestureAnimationHelper.FullScreenLineFadeInAnimator(0.0f, 1.0f, 350L, new LinearInterpolator(), animInfo.mSurface, new Rect(animInfo.mDisplayContentFrame), this.mPointerEventListener, false, FreeFormGestureSubAnimType.MAXIMIZE_LINE_SHOW);
                    lineShowAnimator.addListener(this.mMaximizeLineAnimatorListenerAdapter);
                    mFreeFormIndicatorAnim.put(animInfo.mType, lineShowAnimator);
                }
                if (lineShowAnimator.mCurrentAnimType == FreeFormGestureSubAnimType.IDLE && !lineShowAnimator.mFreeFormStarted) {
                    lineShowAnimator.mCurrentAnimType = FreeFormGestureSubAnimType.MAXIMIZE_LINE_SHOW;
                    lineShowAnimator.mFreeFormStarted = true;
                    lineShowAnimator.mGrow = false;
                    lineShowAnimator.start();
                    break;
                } else if (lineShowAnimator.mCurrentAnimType == FreeFormGestureSubAnimType.MAXIMIZE_LINE_DISMISS) {
                    lineShowAnimator.mCurrentAnimType = FreeFormGestureSubAnimType.MAXIMIZE_LINE_SHOW;
                    lineShowAnimator.reverse();
                    break;
                } else if (!lineShowAnimator.isRunning() && !lineShowAnimator.mFreeFormStarted) {
                    lineShowAnimator.mFreeFormStarted = true;
                    lineShowAnimator.start();
                    break;
                }
                break;
            case MAXIMIZE_LINE_SUCCESS:
                VivoFreeFormGestureAnimationHelper.FullScreenLineFadeInAnimator lineSuccessAnimator = (VivoFreeFormGestureAnimationHelper.FullScreenLineFadeInAnimator) mFreeFormIndicatorAnim.get(FreeFormGestureSubAnimType.MAXIMIZE_LINE_SHOW);
                if (lineSuccessAnimator != null) {
                    if (!lineSuccessAnimator.isRunning() || lineSuccessAnimator.mCurrentAnimType != FreeFormGestureSubAnimType.MAXIMIZE_LINE_SUCCESS) {
                        if (lineSuccessAnimator.mFreeFormStarted || lineSuccessAnimator.mCurrentAnimType != FreeFormGestureSubAnimType.IDLE) {
                            if (lineSuccessAnimator.isRunning() && lineSuccessAnimator.mCurrentAnimType == FreeFormGestureSubAnimType.MAXIMIZE_LINE_SHOW) {
                                lineSuccessAnimator.mGrow = false;
                                lineSuccessAnimator.mFreeFormStarted = true;
                                lineSuccessAnimator.mCurrentAnimType = animInfo.mType;
                                lineSuccessAnimator.recordCurrentAnimatorStatus();
                            }
                            if (!lineSuccessAnimator.isRunning() && lineSuccessAnimator.mCurrentAnimType == FreeFormGestureSubAnimType.MAXIMIZE_LINE_SHOW && lineSuccessAnimator.mFreeFormStarted) {
                                lineSuccessAnimator.mGrow = true;
                                lineSuccessAnimator.mFreeFormStarted = true;
                                lineSuccessAnimator.mCurrentAnimType = animInfo.mType;
                                lineSuccessAnimator.start();
                                break;
                            }
                        }
                    }
                }
                break;
            case MINI_FREEFORM_SHOW:
                if (animInfo.mTask != null && animInfo.mTask.mSurfaceAnimator.hasLeash() && animInfo.mTask.mSurfaceAnimator.getAnimationType() == 32768 && (vivoFreeFormAnimationAdapter = (VivoFreeFormAnimationAdapter) animInfo.mTask.getAnimation()) != null) {
                    if (vivoFreeFormAnimationAdapter.getSubAnimator() != null && vivoFreeFormAnimationAdapter.getSubAnimator().isRunning()) {
                        vivoFreeFormAnimationAdapter.getSubAnimator().cancel();
                    }
                    PathInterpolator pathInterpolator = animInfo.mPathInterpolator != null ? animInfo.mPathInterpolator : new PathInterpolator(0.28f, 0.4f, 0.2f, 1.0f);
                    Animator miniFreeformShowAnimator = new VivoFreeFormGestureAnimationHelper.MiniFreeformShowAnimator(animInfo.mMiniFreeformStartBounds, animInfo.mMiniFreeformEndBounds, animInfo.mDuration, animInfo.mTask, pathInterpolator, animInfo.mSurfaceControl, animInfo.mScale, animInfo.mType, animInfo.mAction, this.mWmService);
                    miniFreeformShowAnimator.addListener(new MiniFreeformShowAnimatorListenerAdapter());
                    vivoFreeFormAnimationAdapter.updateSubAnimType(animInfo.mType, miniFreeformShowAnimator);
                    miniFreeformShowAnimator.start();
                    break;
                }
                break;
            case MAX_DAMP_REBOUND:
            case MIN_DAMP_REBOUND:
                VivoFreeFormGestureAnimationHelper.DampReboundSpringAnimation springAnimation = (VivoFreeFormGestureAnimationHelper.DampReboundSpringAnimation) mFreeFormIndicatorAnim.get(animInfo.mType);
                if (springAnimation == null) {
                    boolean maxRebound = animInfo.mType == FreeFormGestureSubAnimType.MAX_DAMP_REBOUND;
                    springAnimation = new VivoFreeFormGestureAnimationHelper.DampReboundSpringAnimation(this.mPointerEventListener, maxRebound);
                    mFreeFormIndicatorAnim.put(animInfo.mType, springAnimation);
                }
                boolean maxRebound2 = springAnimation.isRunning();
                if (!maxRebound2) {
                    springAnimation.start();
                    break;
                }
                break;
            case MINI_FREEFORM_DELETE_SCALE:
                VivoFreeFormGestureAnimationHelper.MiniFreeformScaleAnimator miniFreeformDeleteScaleAnimator = (VivoFreeFormGestureAnimationHelper.MiniFreeformScaleAnimator) mFreeFormIndicatorAnim.get(animInfo.mType);
                if (miniFreeformDeleteScaleAnimator == null) {
                    miniFreeformDeleteScaleAnimator = new VivoFreeFormGestureAnimationHelper.MiniFreeformScaleAnimator(animInfo.mScale, animInfo.mDuration, animInfo.mTask, new PathInterpolator(0.28f, 0.4f, 0.2f, 1.0f), animInfo.mSurfaceControl, animInfo.mType);
                    mFreeFormIndicatorAnim.put(animInfo.mType, miniFreeformDeleteScaleAnimator);
                } else if ((animInfo.mTask != null && !animInfo.mTask.getName().equals(miniFreeformDeleteScaleAnimator.mTask.getName())) || (miniFreeformDeleteScaleAnimator.mTarget != null && !miniFreeformDeleteScaleAnimator.mTarget.isValid())) {
                    miniFreeformDeleteScaleAnimator.mTask = animInfo.mTask;
                    miniFreeformDeleteScaleAnimator.mTarget = animInfo.mSurfaceControl;
                }
                if (miniFreeformDeleteScaleAnimator.mCurrentAnimType == FreeFormGestureSubAnimType.MINI_FREEFORM_DELETE_SCALE_BACK) {
                    miniFreeformDeleteScaleAnimator.mCurrentAnimType = FreeFormGestureSubAnimType.MINI_FREEFORM_DELETE_SCALE;
                    miniFreeformDeleteScaleAnimator.start();
                    break;
                } else if (!miniFreeformDeleteScaleAnimator.isRunning()) {
                    miniFreeformDeleteScaleAnimator.start();
                    break;
                }
                break;
        }
    }

    public boolean isDampReboundSpringAnimationRunning() {
        VivoFreeFormGestureAnimationHelper.DampReboundSpringAnimation minAnimation = (VivoFreeFormGestureAnimationHelper.DampReboundSpringAnimation) mFreeFormIndicatorAnim.get(FreeFormGestureSubAnimType.MIN_DAMP_REBOUND);
        VivoFreeFormGestureAnimationHelper.DampReboundSpringAnimation maxAnimation = (VivoFreeFormGestureAnimationHelper.DampReboundSpringAnimation) mFreeFormIndicatorAnim.get(FreeFormGestureSubAnimType.MAX_DAMP_REBOUND);
        return (minAnimation != null && minAnimation.isRunning()) || (maxAnimation != null && maxAnimation.isRunning());
    }

    /* JADX INFO: Access modifiers changed from: private */
    class MiniFreeformShowAnimatorListenerAdapter extends AnimatorListenerAdapter {
        private MiniFreeformShowAnimatorListenerAdapter() {
        }

        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public void onAnimationEnd(Animator animation) {
            super.onAnimationEnd(animation);
            VivoFreeFormGestureAnimationController.this.mWmService.mH.post(new OnAnimationEndRepetition(animation));
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationStart(Animator animation, boolean isReverse) {
            super.onAnimationStart(animation, isReverse);
            WindowManagerGlobalLock windowManagerGlobalLock = VivoFreeFormGestureAnimationController.this.mWmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    if (animation instanceof VivoFreeFormGestureAnimationHelper.MiniFreeformShowAnimator) {
                        final VivoFreeFormGestureAnimationHelper.MiniFreeformShowAnimator miniFreeformShowAnimator = (VivoFreeFormGestureAnimationHelper.MiniFreeformShowAnimator) animation;
                        miniFreeformShowAnimator.isMiniFreeformShowAnimatorRunning = true;
                        final Task task = miniFreeformShowAnimator.mTask;
                        final float scale = miniFreeformShowAnimator.mScale;
                        if (!VivoFreeformGesturesHelper.isTwoFloatNumberEqual(scale, 1.0f) && miniFreeformShowAnimator.mAction != MiniFreeFormShowAction.SCALE_DEFAULT) {
                            Rect taskBounds = new Rect();
                            task.getBounds(taskBounds);
                            VivoFreeFormGestureAnimationController.this.mWmService.scaleToDisplayBounds(taskBounds, task);
                            task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoFreeFormGestureAnimationController$MiniFreeformShowAnimatorListenerAdapter$$ExternalSyntheticLambda0
                                @Override // java.util.function.Consumer
                                public final void accept(Object obj) {
                                    this.f$0.lambda$onAnimationStart$0(scale, miniFreeformShowAnimator, task, (ActivityRecord) obj);
                                }
                            });
                        }
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onAnimationStart$0(float scale, VivoFreeFormGestureAnimationHelper.MiniFreeformShowAnimator miniFreeformShowAnimator, Task task, ActivityRecord r) {
            if (!r.mIsExiting && r.isClientVisible() && r.mVisibleRequested) {
                if (scale < 1.0f) {
                    Rect finalRect = miniFreeformShowAnimator.mEndRect;
                    Rect miniBounds = VivoFreeFormGestureAnimationController.this.mPointerEventListener.mMiniFreeformGestureHelper.getRightCornerMiniFreeformBoundsAfterCalculate(finalRect, task, scale);
                    VivoFreeFormGestureAnimationController.this.mPointerEventListener.mMiniFreeformGestureHelper.notifyEnterMiniFreeformFromFreeform(r, null, 1.0f, miniBounds, 23);
                    return;
                }
                VivoFreeFormGestureAnimationController.this.mPointerEventListener.mMiniFreeformGestureHelper.notifyEnterFreeformFromMiniFreeform(task, false);
            }
        }

        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public void onAnimationCancel(Animator animation) {
            super.onAnimationCancel(animation);
            if (animation instanceof VivoFreeFormGestureAnimationHelper.MiniFreeformShowAnimator) {
                VivoFreeFormGestureAnimationHelper.MiniFreeformShowAnimator miniFreeformShowAnimator = (VivoFreeFormGestureAnimationHelper.MiniFreeformShowAnimator) animation;
                Task task = miniFreeformShowAnimator.mTask;
                VivoFreeFormGestureAnimationController.this.mPointerEventListener.clearLeashForAnim(task);
                miniFreeformShowAnimator.isMiniFreeformShowAnimatorRunning = false;
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void onMiniFreeformShowAnimationEnd(Animator animator) {
            if (animator instanceof VivoFreeFormGestureAnimationHelper.MiniFreeformShowAnimator) {
                VivoFreeFormGestureAnimationHelper.MiniFreeformShowAnimator miniFreeformShowAnimator = (VivoFreeFormGestureAnimationHelper.MiniFreeformShowAnimator) animator;
                Rect finalRect = miniFreeformShowAnimator.mEndRect;
                if (miniFreeformShowAnimator.mAction == MiniFreeFormShowAction.MOVE_OUT) {
                    VivoFreeFormGestureAnimationController.this.mPointerEventListener.mMiniFreeformGestureHelper.onMoveToMiniFreeformOutScreenEnd(finalRect);
                    miniFreeformShowAnimator.isMiniFreeformShowAnimatorRunning = false;
                    return;
                }
                Task task = miniFreeformShowAnimator.mTask;
                float scale = miniFreeformShowAnimator.mScale;
                if (!VivoFreeformGesturesHelper.isTwoFloatNumberEqual(scale, 1.0f)) {
                    Rect scaledStartRect = new Rect(miniFreeformShowAnimator.mStartRect);
                    VivoFreeFormGestureAnimationController.this.mWmService.scaleToDisplayBounds(scaledStartRect, task);
                    int scaledWidth = (int) ((scaledStartRect.width() * scale) + 0.5f);
                    int scaledHeight = (int) ((scaledStartRect.height() * scale) + 0.5f);
                    finalRect.set(finalRect.left, finalRect.top, finalRect.left + scaledWidth, finalRect.top + scaledHeight);
                    VivoFreeFormGestureAnimationController.this.mPointerEventListener.scaleForFreeformWindow(finalRect, new Rect(), task.getTopVisibleActivity(), true);
                } else if (task != null && task.getTaskDisplayArea() != null) {
                    VivoFreeFormGestureAnimationController.this.mWmService.setPendingFreeformScale(task.getTaskDisplayArea().getVivoFreeformTaskScale(task));
                }
                VivoFreeFormGestureAnimationController.this.mPointerEventListener.onMiniFreeformShowAnimationEnd(task, finalRect);
                miniFreeformShowAnimator.isMiniFreeformShowAnimatorRunning = false;
            }
        }

        private class OnAnimationEndRepetition implements Runnable {
            private static final int RETRY_INTERVAL = 100;
            private static final int RETRY_TIMES = 6;
            private final Animator mAnimator;
            private int mCurrentRetryCount = 0;

            public OnAnimationEndRepetition(Animator animator) {
                this.mAnimator = animator;
            }

            @Override // java.lang.Runnable
            public void run() {
                WindowManagerGlobalLock windowManagerGlobalLock = VivoFreeFormGestureAnimationController.this.mWmService.mGlobalLock;
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (windowManagerGlobalLock) {
                    try {
                        boolean hasRecentAnimation = VivoFreeFormGestureAnimationController.this.mWmService.hasRecentAnimation();
                        if (hasRecentAnimation && this.mCurrentRetryCount < 6) {
                            VivoFreeFormGestureAnimationController.this.mWmService.mH.postDelayed(this, 100L);
                            this.mCurrentRetryCount++;
                            WindowManagerService.resetPriorityAfterLockedSection();
                        } else {
                            VSlog.d(VivoFreeFormGestureAnimationController.TAG, "MiniFreeformShowAnimator OnAnimationEndRepetition: Retry time - " + this.mCurrentRetryCount + ", Max retry time - 6");
                            MiniFreeformShowAnimatorListenerAdapter.this.onMiniFreeformShowAnimationEnd(this.mAnimator);
                            WindowManagerService.resetPriorityAfterLockedSection();
                        }
                    } catch (Throwable th) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
            }
        }
    }

    public boolean isAnimatorRunning() {
        return mFreeFormIndicatorAnim.values().stream().anyMatch(new Predicate<Animator>() { // from class: com.android.server.wm.VivoFreeFormGestureAnimationController.4
            @Override // java.util.function.Predicate
            public boolean test(Animator animator) {
                return animator.isRunning();
            }
        });
    }

    public boolean isAnimatorRunning(FreeFormGestureSubAnimType type) {
        return mFreeFormIndicatorAnim.get(type) != null && mFreeFormIndicatorAnim.get(type).isRunning();
    }

    public boolean isMiniFreeformShowAnimatorRunning() {
        boolean zIsMiniFreeformShowAnimatorRunning;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                DisplayContent dc = this.mWmService.getDefaultDisplayContentLocked();
                WindowContainer animatingContainer = dc.getAnimatingContainer(4, -1);
                zIsMiniFreeformShowAnimatorRunning = isMiniFreeformShowAnimatorRunning(animatingContainer);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return zIsMiniFreeformShowAnimatorRunning;
    }

    public boolean isMiniFreeformShowAnimatorRunning(WindowContainer animatingContainer) {
        VivoFreeFormGestureAnimationHelper.MiniFreeformShowAnimator miniFreeformShowAnimator;
        boolean isRunningFreeformGestureAnim = (animatingContainer == null || animatingContainer.mSurfaceAnimator == null || animatingContainer.mSurfaceAnimator.getAnimationType() != 32768) ? false : true;
        if (isRunningFreeformGestureAnim && animatingContainer.inVivoFreeformWindowingMode() && (animatingContainer.mSurfaceAnimator.getAnimation() instanceof VivoFreeFormAnimationAdapter)) {
            VivoFreeFormAnimationAdapter vivoFreeFormAnimationAdapter = (VivoFreeFormAnimationAdapter) animatingContainer.mSurfaceAnimator.getAnimation();
            if (vivoFreeFormAnimationAdapter.getSubAnimType() == FreeFormGestureSubAnimType.MINI_FREEFORM_SHOW && (miniFreeformShowAnimator = (VivoFreeFormGestureAnimationHelper.MiniFreeformShowAnimator) vivoFreeFormAnimationAdapter.getSubAnimator()) != null) {
                return miniFreeformShowAnimator.isMiniFreeformShowAnimatorRunning;
            }
        }
        return false;
    }

    public Rect getFullScreenLineAnimatorStrokeBound() {
        if (isAnimatorRunning(FreeFormGestureSubAnimType.MAXIMIZE_LINE_SHOW)) {
            return ((VivoFreeFormGestureAnimationHelper.FullScreenLineFadeInAnimator) mFreeFormIndicatorAnim.get(FreeFormGestureSubAnimType.MAXIMIZE_LINE_SHOW)).getRealtimeStrokeBound();
        }
        return null;
    }

    public void updateFullScreenLineAnimatorStrokeBoundDirectly() {
        if (isAnimatorRunning(FreeFormGestureSubAnimType.MAXIMIZE_LINE_SHOW)) {
            ((VivoFreeFormGestureAnimationHelper.FullScreenLineFadeInAnimator) mFreeFormIndicatorAnim.get(FreeFormGestureSubAnimType.MAXIMIZE_LINE_SHOW)).updateStrokeBoundDirectly();
        }
    }

    public void cancelAnimation(FreeFormGestureSubAnimType type) {
        switch (type.ordinal()) {
            case 1:
                VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator minimizeIndicatorAnimator = (VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator) mFreeFormIndicatorAnim.get(FreeFormGestureSubAnimType.MINIMIZE_SHOW);
                if (minimizeIndicatorAnimator != null) {
                    if (!minimizeIndicatorAnimator.isRunning() || !minimizeIndicatorAnimator.mFreeFormStarted || minimizeIndicatorAnimator.mCurrentAnimType != type) {
                        if (minimizeIndicatorAnimator.isRunning() || (minimizeIndicatorAnimator.mFreeFormStarted && minimizeIndicatorAnimator.mCurrentAnimType == FreeFormGestureSubAnimType.MINIMIZE_SHOW)) {
                            minimizeIndicatorAnimator.mCurrentAnimType = FreeFormGestureSubAnimType.MINIMIZE_DISMISS;
                            minimizeIndicatorAnimator.reverse();
                            break;
                        }
                    }
                }
                break;
            case 3:
                VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator maximizeIndicatorAnimator = (VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator) mFreeFormIndicatorAnim.get(FreeFormGestureSubAnimType.MAXIMIZE_INDICATOR_SHOW);
                if (maximizeIndicatorAnimator != null) {
                    if (!maximizeIndicatorAnimator.isRunning() || !maximizeIndicatorAnimator.mFreeFormStarted || maximizeIndicatorAnimator.mCurrentAnimType != type) {
                        if (maximizeIndicatorAnimator.isRunning() || (maximizeIndicatorAnimator.mFreeFormStarted && maximizeIndicatorAnimator.mCurrentAnimType == FreeFormGestureSubAnimType.MAXIMIZE_INDICATOR_SHOW)) {
                            maximizeIndicatorAnimator.mCurrentAnimType = FreeFormGestureSubAnimType.MAXIMIZE_INDICATOR_DISMISS;
                            maximizeIndicatorAnimator.reverse();
                            break;
                        }
                    }
                }
                break;
            case 5:
                VivoFreeFormGestureAnimationHelper.FullScreenLineFadeInAnimator lineDismissAnimator = (VivoFreeFormGestureAnimationHelper.FullScreenLineFadeInAnimator) mFreeFormIndicatorAnim.get(FreeFormGestureSubAnimType.MAXIMIZE_LINE_SHOW);
                if (lineDismissAnimator != null) {
                    lineDismissAnimator.mGrow = false;
                    if (!lineDismissAnimator.isRunning() || !lineDismissAnimator.mFreeFormStarted || lineDismissAnimator.mCurrentAnimType != type) {
                        if (lineDismissAnimator.isRunning() || (lineDismissAnimator.mFreeFormStarted && lineDismissAnimator.mCurrentAnimType == FreeFormGestureSubAnimType.MAXIMIZE_LINE_SHOW)) {
                            lineDismissAnimator.mCurrentAnimType = FreeFormGestureSubAnimType.MAXIMIZE_LINE_DISMISS;
                            lineDismissAnimator.reverse();
                            break;
                        }
                    }
                }
                break;
            case 7:
                VivoFreeFormGestureAnimationHelper.MiniFreeformShowAnimator miniFreeformShowAnimator = (VivoFreeFormGestureAnimationHelper.MiniFreeformShowAnimator) mFreeFormIndicatorAnim.get(type);
                if (miniFreeformShowAnimator != null && miniFreeformShowAnimator.isRunning()) {
                    miniFreeformShowAnimator.cancel();
                    break;
                }
                break;
            case 8:
            case 9:
                VivoFreeFormGestureAnimationHelper.DampReboundSpringAnimation maxSpringAnimation = (VivoFreeFormGestureAnimationHelper.DampReboundSpringAnimation) getFreeFormIndicatorAnim(type);
                if (maxSpringAnimation != null && maxSpringAnimation.isRunning()) {
                    maxSpringAnimation.cancel();
                    break;
                }
                break;
            case 11:
                VivoFreeFormGestureAnimationHelper.MiniFreeformScaleAnimator miniFreeformDeleteScaleAnimator = (VivoFreeFormGestureAnimationHelper.MiniFreeformScaleAnimator) mFreeFormIndicatorAnim.get(FreeFormGestureSubAnimType.MINI_FREEFORM_DELETE_SCALE);
                if (miniFreeformDeleteScaleAnimator != null) {
                    if (miniFreeformDeleteScaleAnimator.mCurrentAnimType == FreeFormGestureSubAnimType.MINI_FREEFORM_DELETE_SCALE) {
                        miniFreeformDeleteScaleAnimator.mCurrentAnimType = FreeFormGestureSubAnimType.MINI_FREEFORM_DELETE_SCALE_BACK;
                        miniFreeformDeleteScaleAnimator.reverse();
                        break;
                    } else {
                        miniFreeformDeleteScaleAnimator.isRunning();
                        break;
                    }
                }
                break;
        }
    }

    public void release() {
        mFreeFormIndicatorAnim.clear();
    }

    public static class FreeFormGestureAnimInfo {
        final MiniFreeFormShowAction mAction;
        final Rect mDisplayContentFrame;
        final int mDuration;
        final Rect mMiniFreeformEndBounds;
        final Rect mMiniFreeformStartBounds;
        final PathInterpolator mPathInterpolator;
        final float mScale;
        final Surface mSurface;
        final SurfaceControl mSurfaceControl;
        final Task mTask;
        final FreeFormGestureSubAnimType mType;

        public FreeFormGestureAnimInfo(FreeFormGestureSubAnimType type, SurfaceControl surfaceControl, Surface surface, Rect displayContentFrame) {
            this.mType = type;
            this.mSurfaceControl = surfaceControl;
            this.mSurface = surface;
            this.mDisplayContentFrame = displayContentFrame;
            this.mMiniFreeformStartBounds = null;
            this.mMiniFreeformEndBounds = null;
            this.mTask = null;
            this.mScale = 1.0f;
            this.mPathInterpolator = null;
            this.mDuration = VivoDragStateImpl.VIEW_DURATION;
            this.mAction = null;
        }

        public FreeFormGestureAnimInfo(FreeFormGestureSubAnimType type, SurfaceControl surfaceControl, Task task, Rect miniFreeformStartBounds, Rect miniFreeformEndBounds, float scale, int duration, PathInterpolator pathInterpolator, MiniFreeFormShowAction action) {
            this.mType = type;
            this.mSurfaceControl = surfaceControl;
            this.mSurface = null;
            this.mDisplayContentFrame = null;
            this.mMiniFreeformStartBounds = miniFreeformStartBounds;
            this.mMiniFreeformEndBounds = miniFreeformEndBounds;
            this.mTask = task;
            this.mScale = scale;
            this.mPathInterpolator = pathInterpolator;
            this.mDuration = duration;
            this.mAction = action;
        }
    }
}
