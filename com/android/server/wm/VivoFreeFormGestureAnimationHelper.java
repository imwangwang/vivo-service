package com.android.server.wm;

import android.animation.Animator;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.MathUtils;
import android.util.VivoFreeformUtil;
import android.view.Surface;
import android.view.SurfaceControl;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;
import com.android.server.wm.VivoFreeFormGestureAnimationController;
import java.util.Objects;
import vivo.app.springkit.google.DynamicAnimation;
import vivo.app.springkit.google.FloatPropertyCompat;
import vivo.app.springkit.google.SpringAnimation;
import vivo.app.springkit.google.SpringForce;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeFormGestureAnimationHelper {

    static final class FullScreenLineFadeInAnimator extends ValueAnimator {
        private static final String TAG = "FullScreenLineFadeInAnimator";
        private final int mCornerRadius;
        VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType mCurrentAnimType;
        private final Paint mFillPaint;
        boolean mFreeFormStarted;
        boolean mGrow;
        private final int mLineWidth;
        private final Rect mResizeFrame;
        private final Paint mStrokePaint;
        private final Surface mTarget;
        private final Rect mStartFrame = new Rect();
        private final Rect mEndFrame = new Rect();
        private final Rect mTempResizeFrame = new Rect();
        private final RectF mTemp = new RectF();
        private final PorterDuffXfermode mClearPorterDuffXfermode = new PorterDuffXfermode(PorterDuff.Mode.CLEAR);
        private final PorterDuffXfermode mSrcPorterDuffXfermode = new PorterDuffXfermode(PorterDuff.Mode.SRC);
        private final PathInterpolator lineFadeInInterpolator = new PathInterpolator(0.28f, 0.4f, 0.2f, 1.0f);
        private final PathInterpolator maskFadeInInterpolator = new PathInterpolator(0.33f, 0.0f, 0.67f, 1.0f);
        private Rect mReturnBounds = new Rect();
        private float mCurrentFillPaintAlpha = 1.0f;
        private long mCurrentPlayTime = 0;
        private final ValueAnimator.AnimatorUpdateListener mAnimatorUpdateListener = new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.wm.VivoFreeFormGestureAnimationHelper.FullScreenLineFadeInAnimator.1
            float cornerRadius;
            int halfLineWidth;
            float lineWidth;
            float resizeRadio = 1.0f;

            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public void onAnimationUpdate(ValueAnimator animation) {
                float lineFraction;
                if (FullScreenLineFadeInAnimator.this.mTarget == null || !FullScreenLineFadeInAnimator.this.mTarget.isValid()) {
                    return;
                }
                Canvas canvas = null;
                try {
                    try {
                        try {
                            canvas = FullScreenLineFadeInAnimator.this.mTarget.lockCanvas(null);
                            if (canvas != null) {
                                FullScreenLineFadeInAnimator.this.mStrokePaint.setXfermode(FullScreenLineFadeInAnimator.this.mClearPorterDuffXfermode);
                                canvas.drawPaint(FullScreenLineFadeInAnimator.this.mStrokePaint);
                                FullScreenLineFadeInAnimator.this.mStrokePaint.setXfermode(FullScreenLineFadeInAnimator.this.mSrcPorterDuffXfermode);
                                float maskFraction = FullScreenLineFadeInAnimator.this.maskFadeInInterpolator.getInterpolation((float) (animation.getAnimatedFraction() / 0.57143d));
                                int maskAlpha = (int) (77.0f * maskFraction);
                                if (FullScreenLineFadeInAnimator.this.mCurrentAnimType == VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MAXIMIZE_LINE_SUCCESS) {
                                    if (FullScreenLineFadeInAnimator.this.mGrow) {
                                        maskAlpha = 77 - maskAlpha;
                                        lineFraction = 1.0f;
                                    } else {
                                        lineFraction = FullScreenLineFadeInAnimator.this.lineFadeInInterpolator.getInterpolation(animation.getAnimatedFraction());
                                        maskAlpha = (int) MathUtils.lerp(FullScreenLineFadeInAnimator.this.mCurrentFillPaintAlpha, 0.0f, (animation.getCurrentPlayTime() - FullScreenLineFadeInAnimator.this.mCurrentPlayTime) / (animation.getDuration() - FullScreenLineFadeInAnimator.this.mCurrentPlayTime));
                                    }
                                } else if (FullScreenLineFadeInAnimator.this.mCurrentAnimType == VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MAXIMIZE_LINE_DISMISS) {
                                    lineFraction = 1.0f - FullScreenLineFadeInAnimator.this.lineFadeInInterpolator.getInterpolation(1.0f - animation.getAnimatedFraction());
                                } else {
                                    lineFraction = FullScreenLineFadeInAnimator.this.lineFadeInInterpolator.getInterpolation(animation.getAnimatedFraction());
                                }
                                FullScreenLineFadeInAnimator.this.mFillPaint.setAlpha(MathUtils.constrain(maskAlpha, 0, 77));
                                if (FullScreenLineFadeInAnimator.this.mResizeFrame.isValid() && FullScreenLineFadeInAnimator.this.mStartFrame.isValid()) {
                                    this.resizeRadio = FullScreenLineFadeInAnimator.this.mResizeFrame.width() / FullScreenLineFadeInAnimator.this.mStartFrame.width();
                                }
                                this.lineWidth = FullScreenLineFadeInAnimator.this.mLineWidth * this.resizeRadio;
                                this.halfLineWidth = Math.round(this.lineWidth / 2.0f);
                                this.cornerRadius = FullScreenLineFadeInAnimator.this.mCornerRadius * this.resizeRadio;
                                FullScreenLineFadeInAnimator.this.mStrokePaint.setStrokeWidth(this.lineWidth);
                                FullScreenLineFadeInAnimator.this.mTempResizeFrame.set(FullScreenLineFadeInAnimator.this.mResizeFrame);
                                FullScreenLineFadeInAnimator.this.mTempResizeFrame.inset(this.halfLineWidth, this.halfLineWidth);
                                updateDrawRect(FullScreenLineFadeInAnimator.this.mTemp, FullScreenLineFadeInAnimator.this.mTempResizeFrame, FullScreenLineFadeInAnimator.this.mEndFrame, lineFraction);
                                canvas.drawRoundRect(FullScreenLineFadeInAnimator.this.mTemp, this.cornerRadius, this.cornerRadius, FullScreenLineFadeInAnimator.this.mFillPaint);
                                if (FullScreenLineFadeInAnimator.this.mCurrentAnimType != VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType.MAXIMIZE_LINE_DISMISS) {
                                    this.halfLineWidth = (int) (this.halfLineWidth * lineFraction);
                                    FullScreenLineFadeInAnimator.this.mTemp.inset(-this.halfLineWidth, -this.halfLineWidth);
                                }
                                canvas.drawRoundRect(FullScreenLineFadeInAnimator.this.mTemp, this.cornerRadius, this.cornerRadius, FullScreenLineFadeInAnimator.this.mStrokePaint);
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                            if (canvas != null) {
                                FullScreenLineFadeInAnimator.this.mTarget.unlockCanvasAndPost(canvas);
                            } else {
                                return;
                            }
                        }
                        if (canvas != null) {
                            FullScreenLineFadeInAnimator.this.mTarget.unlockCanvasAndPost(canvas);
                        }
                    } catch (Throwable th) {
                        if (canvas != null) {
                            try {
                                FullScreenLineFadeInAnimator.this.mTarget.unlockCanvasAndPost(canvas);
                            } catch (Exception e2) {
                                e2.printStackTrace();
                            }
                        }
                        throw th;
                    }
                } catch (Exception e3) {
                    e3.printStackTrace();
                }
            }

            private void updateDrawRect(RectF out, Rect start, Rect end, float amount) {
                out.left = MathUtils.lerp(start.left, end.left, amount);
                out.right = MathUtils.lerp(start.right, end.right, amount);
                out.top = MathUtils.lerp(start.top, end.top, amount);
                out.bottom = MathUtils.lerp(start.bottom, end.bottom, amount);
            }
        };

        public FullScreenLineFadeInAnimator(float startValue, float endValue, long duration, Interpolator interpolator, Surface target, Rect endFrame, VivoFreeformGesturesPointerEventListener pointerEventListener, boolean grow, VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType type) {
            this.mTarget = target;
            this.mStartFrame.set(pointerEventListener.mScaledBound);
            this.mEndFrame.set(endFrame);
            this.mResizeFrame = pointerEventListener.mScaleRealtimeRect;
            this.mCornerRadius = Math.round(pointerEventListener.helper.mRadius * pointerEventListener.mFreeFormScale * 0.75f);
            this.mLineWidth = Math.round(pointerEventListener.helper.mDecorResizeBorderWidth * pointerEventListener.mFreeFormScale);
            this.mGrow = grow;
            this.mCurrentAnimType = type;
            this.mStrokePaint = new Paint();
            this.mStrokePaint.setAntiAlias(true);
            this.mStrokePaint.setStrokeWidth(this.mLineWidth);
            this.mStrokePaint.setStyle(Paint.Style.STROKE);
            this.mFillPaint = new Paint();
            this.mFillPaint.setStyle(Paint.Style.FILL);
            if (VivoFreeformUtils.isNightMode(pointerEventListener.getFreeformTask() != null ? pointerEventListener.getFreeformTask().getConfiguration() : null)) {
                Paint paint = this.mStrokePaint;
                Objects.requireNonNull(pointerEventListener.helper);
                paint.setColor(2590207);
                Paint paint2 = this.mFillPaint;
                Objects.requireNonNull(pointerEventListener.helper);
                paint2.setColor(2590207);
            } else {
                Paint paint3 = this.mStrokePaint;
                Objects.requireNonNull(pointerEventListener.helper);
                paint3.setColor(1013759);
                Paint paint4 = this.mFillPaint;
                Objects.requireNonNull(pointerEventListener.helper);
                paint4.setColor(1013759);
            }
            setAnimatorProperties(startValue, endValue, 0L, duration, interpolator);
        }

        public void recordCurrentAnimatorStatus() {
            this.mCurrentFillPaintAlpha = this.mFillPaint.getAlpha();
            this.mCurrentPlayTime = getCurrentPlayTime();
        }

        public Rect getRealtimeStrokeBound() {
            this.mReturnBounds.set((int) this.mTemp.left, (int) this.mTemp.top, (int) this.mTemp.right, (int) this.mTemp.bottom);
            return this.mReturnBounds;
        }

        public void updateStrokeBoundDirectly() {
            this.mAnimatorUpdateListener.onAnimationUpdate(this);
        }

        private void setAnimatorProperties(float startValue, float endValue, long startDelay, long duration, Interpolator interpolator) {
            addUpdateListener(this.mAnimatorUpdateListener);
            if (interpolator != null) {
                setInterpolator(interpolator);
            }
            setFloatValues(startValue, endValue);
            setStartDelay(startDelay);
            setDuration(duration);
        }
    }

    static final class FullScreenIndicatorAlphaAnimator extends ValueAnimator {
        private final ValueAnimator.AnimatorUpdateListener mAnimatorUpdateListener = new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.wm.VivoFreeFormGestureAnimationHelper.FullScreenIndicatorAlphaAnimator.1
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public void onAnimationUpdate(ValueAnimator animation) {
                if (FullScreenIndicatorAlphaAnimator.this.mTarget == null || !FullScreenIndicatorAlphaAnimator.this.mTarget.isValid()) {
                    return;
                }
                float fraction = animation.getAnimatedFraction();
                try {
                    SurfaceControl.Transaction transaction = new SurfaceControl.Transaction();
                    try {
                        if (FullScreenIndicatorAlphaAnimator.this.mGrow) {
                            transaction.setAlpha(FullScreenIndicatorAlphaAnimator.this.mTarget, fraction);
                        } else {
                            transaction.setAlpha(FullScreenIndicatorAlphaAnimator.this.mTarget, 1.0f - fraction);
                        }
                        transaction.setVisibility(FullScreenIndicatorAlphaAnimator.this.mTarget, true);
                        transaction.apply();
                        transaction.close();
                    } finally {
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        };
        public VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType mCurrentAnimType;
        public boolean mFreeFormStarted;
        public boolean mGrow;
        SurfaceControl mTarget;

        public FullScreenIndicatorAlphaAnimator(float startValue, float endValue, long duration, Interpolator interpolator, SurfaceControl target, boolean grow, VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType animType) {
            this.mTarget = target;
            this.mGrow = grow;
            this.mCurrentAnimType = animType;
            setAnimatorProperties(startValue, endValue, duration, interpolator);
        }

        private void setAnimatorProperties(float startValue, float endValue, long duration, Interpolator interpolator) {
            addUpdateListener(this.mAnimatorUpdateListener);
            if (interpolator != null) {
                setInterpolator(interpolator);
            }
            setFloatValues(startValue, endValue);
            setDuration(duration);
        }
    }

    static final class MiniFreeformShowAnimator extends ValueAnimator {
        private static final String TAG = "MiniFreeformShowAnimator";
        boolean isMiniFreeformShowAnimatorRunning;
        VivoFreeFormGestureAnimationController.MiniFreeFormShowAction mAction;
        private final ValueAnimator.AnimatorUpdateListener mAnimatorUpdateListener = new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.wm.VivoFreeFormGestureAnimationHelper.MiniFreeformShowAnimator.1
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public void onAnimationUpdate(ValueAnimator animation) {
                float fractionY;
                float fractionX;
                SurfaceControl.Transaction transaction;
                if (MiniFreeformShowAnimator.this.mTarget == null || !MiniFreeformShowAnimator.this.mTarget.isValid()) {
                    return;
                }
                float fraction = animation.getAnimatedFraction();
                float scale = 1.0f;
                if (!VivoFreeformGesturesHelper.isTwoFloatNumberEqual(MiniFreeformShowAnimator.this.mStartRect.left, MiniFreeformShowAnimator.this.mEndRect.left)) {
                    fractionX = MiniFreeformShowAnimator.this.mStartRect.left + ((MiniFreeformShowAnimator.this.mEndRect.left - MiniFreeformShowAnimator.this.mStartRect.left) * fraction);
                    fractionY = MiniFreeformShowAnimator.this.mStartRect.top + (((fractionX - MiniFreeformShowAnimator.this.mStartRect.left) * (MiniFreeformShowAnimator.this.mEndRect.top - MiniFreeformShowAnimator.this.mStartRect.top)) / (MiniFreeformShowAnimator.this.mEndRect.left - MiniFreeformShowAnimator.this.mStartRect.left));
                } else {
                    fractionY = ((MiniFreeformShowAnimator.this.mEndRect.top - MiniFreeformShowAnimator.this.mStartRect.top) * fraction) + MiniFreeformShowAnimator.this.mStartRect.top;
                    fractionX = MiniFreeformShowAnimator.this.mStartRect.left + (((fractionY - MiniFreeformShowAnimator.this.mStartRect.top) * (MiniFreeformShowAnimator.this.mEndRect.left - MiniFreeformShowAnimator.this.mStartRect.left)) / (MiniFreeformShowAnimator.this.mEndRect.top - MiniFreeformShowAnimator.this.mStartRect.top));
                }
                if (MiniFreeformShowAnimator.this.mIsNeedScale) {
                    scale = 1.0f - ((1.0f - MiniFreeformShowAnimator.this.mScale) * fraction);
                }
                VSlog.d(MiniFreeformShowAnimator.TAG, "update position:(" + fractionX + VivoWmsFoldUiUtil.COMMA_SEPARATOR + fractionY + "), scale:" + scale);
                WindowManagerGlobalLock windowManagerGlobalLock = MiniFreeformShowAnimator.this.mWmService.mGlobalLock;
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (windowManagerGlobalLock) {
                    try {
                        try {
                            transaction = new SurfaceControl.Transaction();
                        } catch (Exception e) {
                            VSlog.e(MiniFreeformShowAnimator.TAG, "MiniFreeformShowAnimator update:", e);
                        }
                        try {
                            transaction.setPosition(MiniFreeformShowAnimator.this.mTarget, fractionX, fractionY);
                            if (MiniFreeformShowAnimator.this.mIsNeedScale) {
                                transaction.setMatrix(MiniFreeformShowAnimator.this.mTarget, scale, 0.0f, 0.0f, scale);
                            }
                            transaction.apply();
                            transaction.close();
                        } catch (Throwable th) {
                            try {
                                transaction.close();
                            } catch (Throwable th2) {
                                th.addSuppressed(th2);
                            }
                            throw th;
                        }
                    } catch (Throwable th3) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th3;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            }
        };
        public VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType mCurrentAnimType;
        public Rect mEndRect;
        boolean mIsNeedScale;
        public float mScale;
        public Rect mStartRect;
        SurfaceControl mTarget;
        public Task mTask;
        WindowManagerService mWmService;

        public MiniFreeformShowAnimator(Rect startRect, Rect endRect, long duration, Task task, Interpolator interpolator, SurfaceControl target, float scale, VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType type, VivoFreeFormGestureAnimationController.MiniFreeFormShowAction action, WindowManagerService service) {
            this.mTarget = target;
            this.mStartRect = new Rect(startRect);
            this.mEndRect = new Rect(endRect);
            this.mTask = task;
            this.mScale = scale;
            this.mCurrentAnimType = type;
            this.mAction = action;
            this.mIsNeedScale = !VivoFreeformGesturesHelper.isTwoFloatNumberEqual(this.mScale, 1.0f);
            setAnimatorProperties(0.0f, 1.0f, duration, interpolator);
            this.isMiniFreeformShowAnimatorRunning = false;
            this.mWmService = service;
        }

        private void setAnimatorProperties(float startValue, float endValue, long duration, Interpolator interpolator) {
            addUpdateListener(this.mAnimatorUpdateListener);
            if (interpolator != null) {
                setInterpolator(interpolator);
            }
            setFloatValues(startValue, endValue);
            setDuration(duration);
        }
    }

    static final class MiniFreeformScaleAnimator extends ValueAnimator {
        private static final String TAG = "MiniFreeformScaleAnimator";
        private final ValueAnimator.AnimatorUpdateListener mAnimatorUpdateListener = new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.wm.VivoFreeFormGestureAnimationHelper.MiniFreeformScaleAnimator.1
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public void onAnimationUpdate(ValueAnimator animation) {
                if (MiniFreeformScaleAnimator.this.mTarget == null || !MiniFreeformScaleAnimator.this.mTarget.isValid()) {
                    if (VivoFreeformUtil.DEBUG) {
                        VSlog.d(MiniFreeformScaleAnimator.TAG, "mTarget is null or inValid?" + (MiniFreeformScaleAnimator.this.mTarget == null));
                        return;
                    }
                    return;
                }
                float fraction = animation.getAnimatedFraction();
                float scale = 1.0f - ((1.0f - MiniFreeformScaleAnimator.this.mScale) * fraction);
                if (VivoFreeformUtil.DEBUG) {
                    VSlog.d(MiniFreeformScaleAnimator.TAG, "update scale:" + scale);
                }
                try {
                    SurfaceControl.Transaction transaction = new SurfaceControl.Transaction();
                    try {
                        transaction.setMatrix(MiniFreeformScaleAnimator.this.mTarget, scale, 0.0f, 0.0f, scale);
                        transaction.apply();
                        transaction.close();
                    } finally {
                    }
                } catch (Exception e) {
                    VSlog.e(MiniFreeformScaleAnimator.TAG, "MiniFreeformScaleAnimator update:", e);
                }
            }
        };
        public VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType mCurrentAnimType;
        public float mScale;
        SurfaceControl mTarget;
        public Task mTask;

        public MiniFreeformScaleAnimator(float scale, long duration, Task task, Interpolator interpolator, SurfaceControl target, VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType type) {
            this.mTarget = target;
            this.mTask = task;
            this.mScale = scale;
            this.mCurrentAnimType = type;
            setAnimatorProperties(0.0f, 1.0f, duration, interpolator);
        }

        private void setAnimatorProperties(float startValue, float endValue, long duration, Interpolator interpolator) {
            addUpdateListener(this.mAnimatorUpdateListener);
            if (interpolator != null) {
                setInterpolator(interpolator);
            }
            setFloatValues(startValue, endValue);
            setDuration(duration);
        }
    }

    static final class DampReboundSpringAnimation extends Animator {
        private static final float DAMPING_RATIO = 1.5f;
        private static final float START_VELOCITY = 0.0f;
        private static final float STIFFNESS = 900.0f;
        private static final String TAG = "DampReboundSpringAnimation";
        private final boolean mMaxRebound;
        private final VivoFreeformGesturesPointerEventListener mPointerEventListener;
        final SpringAnimation mSpringAnimation;
        private final Point mStartEndValue = new Point();
        final SpringForce mSpringForce = new SpringForce();
        float mStartVelocity = 0.0f;

        public DampReboundSpringAnimation(final VivoFreeformGesturesPointerEventListener pointerEventListener, boolean maxRebound) {
            this.mPointerEventListener = pointerEventListener;
            this.mMaxRebound = maxRebound;
            this.mSpringForce.setDampingRatio(DAMPING_RATIO).setStiffness(STIFFNESS);
            this.mSpringAnimation = new SpringAnimation(pointerEventListener, new DampReboundPropertyCompat(TAG));
            this.mSpringAnimation.setSpring(this.mSpringForce);
            this.mSpringAnimation.addEndListener(new DynamicAnimation.OnAnimationEndListener() { // from class: com.android.server.wm.VivoFreeFormGestureAnimationHelper$DampReboundSpringAnimation$$ExternalSyntheticLambda0
                public final void onAnimationEnd(DynamicAnimation dynamicAnimation, boolean z, float f, float f2) {
                    this.f$0.lambda$new$0(pointerEventListener, dynamicAnimation, z, f, f2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$new$0(VivoFreeformGesturesPointerEventListener pointerEventListener, DynamicAnimation animation, boolean cancel, float value, float velocity) {
            pointerEventListener.onDampReboundAnimationEnd(this.mMaxRebound, cancel);
        }

        @Override // android.animation.Animator
        public void start() {
            int i;
            int i2;
            this.mPointerEventListener.getReboundValue(this.mStartEndValue, this.mMaxRebound);
            float f = this.mStartVelocity;
            if (this.mMaxRebound) {
                i = this.mStartEndValue.y;
                i2 = this.mStartEndValue.x;
            } else {
                i = this.mStartEndValue.x;
                i2 = this.mStartEndValue.y;
            }
            this.mStartVelocity = f * Math.signum(i - i2);
            try {
                this.mSpringAnimation.setStartVelocity(this.mStartVelocity).setStartValue(this.mStartEndValue.x).animateToFinalPosition(this.mStartEndValue.y);
            } catch (Exception e) {
                VSlog.e(TAG, "start(): mMaxRebound:" + this.mMaxRebound + ", mStartEndValue:" + this.mStartEndValue, e);
            }
        }

        @Override // android.animation.Animator
        public void cancel() {
            try {
                this.mSpringAnimation.cancel();
            } catch (Exception e) {
                VSlog.e(TAG, "cancel(): mMaxRebound:" + this.mMaxRebound + ", mStartEndValue:" + this.mStartEndValue, e);
            }
        }

        @Override // android.animation.Animator
        public long getStartDelay() {
            return 0L;
        }

        @Override // android.animation.Animator
        public void setStartDelay(long startDelay) {
        }

        @Override // android.animation.Animator
        public Animator setDuration(long duration) {
            return this;
        }

        @Override // android.animation.Animator
        public long getDuration() {
            return 0L;
        }

        @Override // android.animation.Animator
        public void setInterpolator(TimeInterpolator value) {
        }

        @Override // android.animation.Animator
        public boolean isRunning() {
            return this.mSpringAnimation.isRunning();
        }

        private final class DampReboundPropertyCompat extends FloatPropertyCompat<VivoFreeformGesturesPointerEventListener> {
            DampReboundPropertyCompat(String name) {
                super(name);
            }

            public float getValue(VivoFreeformGesturesPointerEventListener listener) {
                listener.getReboundValue(DampReboundSpringAnimation.this.mStartEndValue, DampReboundSpringAnimation.this.mMaxRebound);
                return DampReboundSpringAnimation.this.mStartEndValue.x;
            }

            public void setValue(VivoFreeformGesturesPointerEventListener listener, float value) {
                listener.updateDampReboundAnimation(value, DampReboundSpringAnimation.this.mMaxRebound);
            }
        }
    }

    static final class VivoFreeformOrientationChangeAnimator extends ValueAnimator {
        private static final String TAG = "VivoFreeformOrientationChangeAnimator";
        private final ValueAnimator.AnimatorUpdateListener mAnimatorUpdateListener = new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.wm.VivoFreeFormGestureAnimationHelper.VivoFreeformOrientationChangeAnimator.1
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public void onAnimationUpdate(ValueAnimator animation) {
                if (VivoFreeformOrientationChangeAnimator.this.mTarget == null || !VivoFreeformOrientationChangeAnimator.this.mTarget.isValid()) {
                    return;
                }
                float fraction = animation.getAnimatedFraction();
                try {
                    SurfaceControl.Transaction transaction = new SurfaceControl.Transaction();
                    try {
                        if (VivoFreeformOrientationChangeAnimator.this.mGrow) {
                            transaction.setAlpha(VivoFreeformOrientationChangeAnimator.this.mTarget, fraction);
                        } else {
                            transaction.setAlpha(VivoFreeformOrientationChangeAnimator.this.mTarget, 1.0f - fraction);
                        }
                        transaction.apply();
                        transaction.close();
                    } finally {
                    }
                } catch (Exception e) {
                    VSlog.e(VivoFreeformOrientationChangeAnimator.TAG, "VivoFreeformOrientationChangeAnimator update:", e);
                }
            }
        };
        public boolean mGrow;
        public Interpolator mInterpolator;
        public float mScale;
        SurfaceControl mTarget;
        public Task mTask;

        public VivoFreeformOrientationChangeAnimator(long duration, long startDuration, Interpolator interpolator, SurfaceControl target, boolean grow) {
            this.mTarget = target;
            this.mInterpolator = interpolator;
            this.mGrow = grow;
            setAnimatorProperties(duration, startDuration, this.mInterpolator, 1.0f, 0.0f);
        }

        private void setAnimatorProperties(long duration, long startDuration, Interpolator interpolator, float startValue, float endValue) {
            addUpdateListener(this.mAnimatorUpdateListener);
            if (this.mInterpolator != null) {
                setInterpolator(interpolator);
            }
            setDuration(duration);
            if (this.mGrow) {
                setStartDelay(startDuration);
            }
            setFloatValues(startValue, endValue);
        }
    }
}
