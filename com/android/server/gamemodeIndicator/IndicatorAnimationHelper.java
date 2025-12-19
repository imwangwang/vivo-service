package com.android.server.gamemodeIndicator;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ValueAnimator;
import android.content.Context;
import android.os.Handler;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class IndicatorAnimationHelper {
    private static final String TAG = "GameModeAnimationHelper";
    private Indicator mAnimationIndicator;
    private Context mContext;
    private float mDensity;
    private Handler mHandler;
    private ValueAnimator mHideIndicatorAnimator;
    private Indicator mIndicator;
    private ValueAnimator mLightValueAnimator;
    private int mMaxAnimationDistance;
    private ValueAnimator mShallowValueAnimator;
    private AnimatorSet mShowIndicatorAnimationSet;
    private boolean mHighLight = false;
    private Runnable mAutoShallowRunnable = new Runnable() { // from class: com.android.server.gamemodeIndicator.IndicatorAnimationHelper$$ExternalSyntheticLambda3
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.startAlphaShallowAnimation();
        }
    };

    public IndicatorAnimationHelper(Context context, Handler handler, Indicator indicator) {
        this.mContext = context;
        this.mIndicator = indicator;
        this.mHandler = handler;
        loadRes();
    }

    private void loadRes() {
        this.mDensity = this.mContext.getResources().getDisplayMetrics().density;
        this.mMaxAnimationDistance = (int) (this.mDensity * 2.0f);
    }

    void showIndicator() {
        VSlog.d(TAG, "will show gamemode indicator");
        if (isShowIndicatorAnimRunning()) {
            VSlog.d(TAG, "show indicator anim is running so return");
            return;
        }
        if (isHideIndicatorAnimRunning()) {
            VSlog.d(TAG, "hide indicator anim is running so return");
            cancelAnimationSafely(this.mHideIndicatorAnimator);
        }
        if (isOffsetAnimationRunning()) {
            VSlog.d(TAG, "offset anim is running so return");
            return;
        }
        this.mShowIndicatorAnimationSet = new AnimatorSet();
        final float startOffset = 1.0f;
        final float maxOffset = 20.0f;
        ValueAnimator upAnimator = ValueAnimator.ofFloat(0.0f, 1.0f);
        upAnimator.setDuration(300L);
        upAnimator.setInterpolator(AnimationUtils.INDICATOR_SHOW_UP_INTERPOLATOR);
        upAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.gamemodeIndicator.IndicatorAnimationHelper$$ExternalSyntheticLambda1
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator) {
                this.f$0.lambda$showIndicator$0(startOffset, maxOffset, valueAnimator);
            }
        });
        ValueAnimator alphaAnimator = ValueAnimator.ofFloat(0.0f, 1.0f);
        alphaAnimator.setDuration(365L);
        alphaAnimator.setInterpolator(AnimationUtils.INDICATOR_SHOW_ALPHA_INTERPOLATOR);
        alphaAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.gamemodeIndicator.IndicatorAnimationHelper$$ExternalSyntheticLambda2
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator) {
                this.f$0.lambda$showIndicator$1(valueAnimator);
            }
        });
        this.mShowIndicatorAnimationSet.addListener(new AnimatorListenerAdapter() { // from class: com.android.server.gamemodeIndicator.IndicatorAnimationHelper.1
            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationCancel(Animator animation) {
                VSlog.d(IndicatorAnimationHelper.TAG, "cancel showIndicatorAnim");
                IndicatorAnimationHelper.this.resetOffsetAndAlphaDirectly();
            }
        });
        this.mShowIndicatorAnimationSet.play(upAnimator).with(alphaAnimator);
        this.mShowIndicatorAnimationSet.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showIndicator$0(float startOffset, float maxOffset, ValueAnimator animation) {
        float value = ((Float) animation.getAnimatedValue()).floatValue();
        float offset = ((maxOffset - startOffset) * value) + startOffset;
        this.mIndicator.setParentOffset(offset);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showIndicator$1(ValueAnimator animation) {
        float value = ((Float) animation.getAnimatedValue()).floatValue();
        this.mIndicator.setAlpha(Indicator.FULL_SCREEN_ALPHA * value);
    }

    void hideIndicator() {
        VSlog.d(TAG, "will hide gamemode indicator");
        if (isHideIndicatorAnimRunning()) {
            VSlog.d(TAG, "hide indicator will return because hide animation is running");
            return;
        }
        if (isShowIndicatorAnimRunning()) {
            VSlog.d(TAG, "hide indicator will return because show animation is running");
            cancelAnimationSafely(this.mShowIndicatorAnimationSet);
        }
        final float startOffset = 1.0f;
        final float maxOffset = 20.0f;
        float f = this.mDensity * 7.0f;
        final float alpha = this.mIndicator.getAlpha();
        this.mHideIndicatorAnimator = ValueAnimator.ofFloat(0.0f, 1.0f);
        this.mHideIndicatorAnimator.setDuration(250L);
        this.mHideIndicatorAnimator.setInterpolator(AnimationUtils.INDICATOR_HIDE_DOWN_INTERPOLATOR);
        this.mHideIndicatorAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.gamemodeIndicator.IndicatorAnimationHelper$$ExternalSyntheticLambda0
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator) {
                this.f$0.lambda$hideIndicator$2(maxOffset, startOffset, alpha, valueAnimator);
            }
        });
        this.mHideIndicatorAnimator.addListener(new AnimatorListenerAdapter() { // from class: com.android.server.gamemodeIndicator.IndicatorAnimationHelper.2
            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationCancel(Animator animation) {
                VSlog.d(IndicatorAnimationHelper.TAG, "cancel hideIndicatorAnim");
                IndicatorAnimationHelper.this.resetOffsetAndAlphaDirectly();
            }

            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationEnd(Animator animation) {
                IndicatorAnimationHelper.this.resetOffsetAndAlphaDirectly();
            }
        });
        this.mHideIndicatorAnimator.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$hideIndicator$2(float maxOffset, float startOffset, float alpha, ValueAnimator animation) {
        float value = ((Float) animation.getAnimatedValue()).floatValue();
        float offset = maxOffset - ((maxOffset - startOffset) * value);
        this.mIndicator.setParentOffset(offset);
        float fraction = getOtherAnimationFraction(animation.getCurrentPlayTime(), 0.0f, 250.0f);
        this.mIndicator.setAlpha((1.0f - AnimationUtils.INDICATOR_HIDE_ALPHA_INTERPOLATOR.getInterpolation(fraction)) * alpha);
    }

    private void onAutoShallow(long delay) {
        this.mHandler.removeCallbacks(this.mAutoShallowRunnable);
        this.mHandler.postDelayed(this.mAutoShallowRunnable, delay);
    }

    private boolean isShowIndicatorAnimRunning() {
        return this.mShowIndicatorAnimationSet != null && this.mShowIndicatorAnimationSet.isRunning();
    }

    private boolean isHideIndicatorAnimRunning() {
        return this.mHideIndicatorAnimator != null && this.mHideIndicatorAnimator.isRunning();
    }

    private float getOtherAnimationFraction(long currentPlayTime, float startDelay, float duration) {
        if (currentPlayTime < startDelay) {
            return 0.0f;
        }
        float fraction = (currentPlayTime - startDelay) / duration;
        if (fraction >= 1.0f) {
            return 1.0f;
        }
        return fraction;
    }

    private void cancelAnimationSafely(Animator animator) {
        if (animator != null) {
            if (animator.isRunning()) {
                animator.cancel();
            }
            animator.removeAllListeners();
        }
    }

    private void stopLightAnimation() {
        cancelAnimationSafely(this.mLightValueAnimator);
    }

    private void stopShallowAnimation() {
        cancelAnimationSafely(this.mShallowValueAnimator);
    }

    public void startAlphaShallowAnimation() {
        if (isAlphaShallowAnimationRunning() || isAlphaLightAnimationRunning()) {
            VSlog.d(TAG, "startAlphaShallowAnimation= " + isAlphaShallowAnimationRunning() + ",AlphaLightAnimation" + isAlphaLightAnimationRunning());
            return;
        }
        if (this.mHighLight) {
            this.mHighLight = false;
            this.mShallowValueAnimator = ValueAnimator.ofFloat(1.0f, 0.0f);
            this.mShallowValueAnimator.addUpdateListener(new AlphaAnimatorUpdateListener(false));
            this.mShallowValueAnimator.setInterpolator(AnimationUtils.SHALLOW_ALPHA_INTERPOLATOR);
            this.mShallowValueAnimator.setDuration(600L);
            this.mShallowValueAnimator.addListener(new AnimatorListenerAdapter() { // from class: com.android.server.gamemodeIndicator.IndicatorAnimationHelper.3
                @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
                public void onAnimationEnd(Animator animation) {
                    IndicatorAnimationHelper.this.updateIndicatorsAlpha(0.0f, false);
                }

                @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
                public void onAnimationCancel(Animator animation) {
                    IndicatorAnimationHelper.this.updateIndicatorsAlpha(0.0f, false);
                }
            });
            this.mShallowValueAnimator.start();
            VSlog.d(TAG, "startAlphaShallowAnimation");
        }
    }

    private boolean isAlphaLightAnimationRunning() {
        return this.mLightValueAnimator != null && this.mLightValueAnimator.isRunning();
    }

    private boolean isAlphaShallowAnimationRunning() {
        return this.mShallowValueAnimator != null && this.mShallowValueAnimator.isRunning();
    }

    private boolean isAnimating() {
        return isShowIndicatorAnimRunning() || isHideIndicatorAnimRunning() || isOffsetAnimationRunning();
    }

    public boolean isOffsetAnimationRunning() {
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void resetOffsetAndAlphaDirectly() {
        this.mIndicator.resetOffset();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateIndicatorAlpha(float relativeAlpha, boolean light) {
        float alpha = Indicator.NORMAL_SHALLOW_ALPHA + ((0.5f - Indicator.NORMAL_SHALLOW_ALPHA) * relativeAlpha);
        this.mIndicator.setAlpha(alpha);
    }

    private float getAnimationIndicatorAlpha(boolean normalState, float relativeAlpha, boolean light) {
        float start = normalState ? light ? 0.5f : Indicator.NORMAL_SHALLOW_ALPHA : Indicator.FULL_SCREEN_ALPHA;
        float dest = normalState ? 0.2f : Indicator.FULL_SCREEN_DIM_ALPHA;
        return ((dest - start) * relativeAlpha) + start;
    }

    class AlphaAnimatorUpdateListener implements ValueAnimator.AnimatorUpdateListener {
        private boolean mLight;

        AlphaAnimatorUpdateListener(boolean light) {
            this.mLight = false;
            this.mLight = light;
        }

        @Override // android.animation.ValueAnimator.AnimatorUpdateListener
        public void onAnimationUpdate(ValueAnimator animation) {
            IndicatorAnimationHelper.this.updateIndicatorAlpha(((Float) animation.getAnimatedValue()).floatValue(), this.mLight);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateIndicatorsAlpha(float relativeAlpha, boolean light) {
        float alpha = Indicator.NORMAL_SHALLOW_ALPHA + ((0.5f - Indicator.NORMAL_SHALLOW_ALPHA) * relativeAlpha);
        this.mIndicator.setAlpha(alpha);
    }
}
