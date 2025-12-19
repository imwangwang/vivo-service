package com.android.server.wm;

import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.Rect;
import android.hardware.HardwareBuffer;
import android.os.Debug;
import android.os.IRemoteCallback;
import android.os.SystemProperties;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;
import android.view.animation.ScaleAnimation;
import android.window.TransitionInfo;
import com.android.internal.policy.TransitionAnimation;
import com.android.internal.util.function.pooled.PooledLambda;
import java.util.function.Consumer;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoAppTransitionImpl implements IVivoAppTransition {
    static final boolean ENABLE_EXIT = SystemProperties.getBoolean("persist.debug.transition.exit", false);
    private static final int NEXT_TRANSIT_TYPE_THUMBNAIL_SCALE_DOWN_VIVO = 1010;
    private static final int NEXT_TRANSIT_TYPE_THUMBNAIL_SCALE_UP_VIVO = 1009;
    private static final String TAG = "VivoAppTransitionImpl";
    private static final int TRANSITION_ENTER_APP_ALPHA_DURATION = 50;
    private static final int TRANSITION_ENTER_APP_ALPHA_OFFSET = 0;
    private static final int TRANSITION_ENTER_DURATION_TOTAL = 250;
    private static final int TRANSITION_ENTER_ICON_ALPHA_DURATION = 50;
    private static final int TRANSITION_ENTER_ICON_ALPHA_OFFSET = 29;
    private static final int TRANSITION_EXIT_APP_ALPHA_DURATION = 180;
    private static final int TRANSITION_EXIT_APP_ALPHA_OFFSET = 0;
    private static final int TRANSITION_EXIT_APP_CENTER_ALPHA_DURATION = 230;
    private static final int TRANSITION_EXIT_APP_CENTER_ALPHA_OFFSET = 120;
    private static final float TRANSITION_EXIT_APP_SCALE = 0.5f;
    private static final int TRANSITION_EXIT_DURATION_TOTAL = 250;
    private static final int TRANSITION_EXIT_ICON_ALPHA_DURATION = 45;
    private static final int TRANSITION_LAUNCHER_DURATION = 250;
    private static final float TRANSITION_LAUNCHER_SCALE = 0.9f;
    private boolean mAnimateExit;
    private IRemoteCallback mAnimateTransitionCallback;
    private AppTransition mAppTransition;
    private final Rect mTmpRect = new Rect();
    long delayAnimate = Long.parseLong(SystemProperties.get("persist.sys.delayAnimate", "0"));
    float widthScale = Float.parseFloat(SystemProperties.get("persist.sys.widthScale", "1"));
    float heightScale = Float.parseFloat(SystemProperties.get("persist.sys.heightScale", "0.75"));
    Animation.AnimationListener mLlistener = new Animation.AnimationListener() { // from class: com.android.server.wm.VivoAppTransitionImpl.1
        @Override // android.view.animation.Animation.AnimationListener
        public void onAnimationStart(Animation animation) {
            if (WindowManagerDebugConfig.DEBUG_ANIM) {
                VSlog.d("xindonghua", "onAnimationStart!");
            }
            if (VivoAppTransitionImpl.this.mAnimateTransitionCallback != null) {
                VivoAppTransitionImpl.this.mAppTransition.mService.mH.sendMessageDelayed(PooledLambda.obtainMessage(new Consumer() { // from class: com.android.server.wm.VivoAppTransitionImpl$1$$ExternalSyntheticLambda0
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        AppTransition.doAnimationCallback((IRemoteCallback) obj);
                    }
                }, VivoAppTransitionImpl.this.mAnimateTransitionCallback), VivoAppTransitionImpl.this.delayAnimate);
                VivoAppTransitionImpl.this.mAnimateTransitionCallback = null;
            }
        }

        @Override // android.view.animation.Animation.AnimationListener
        public void onAnimationEnd(Animation animation) {
        }

        @Override // android.view.animation.Animation.AnimationListener
        public void onAnimationRepeat(Animation animation) {
        }
    };
    private Interpolator mThumbnailBezierVivoInterpolator = createBezierInterpolator(new PointF(0.16f, 0.17f), new PointF(0.13f, 1.0f));
    private Interpolator mSecThumbnailBezierVivoInterpolator = createBezierInterpolator(new PointF(0.0f, 0.5f), new PointF(0.0f, 1.0f));

    public Animation createNullAnimation(boolean enter) {
        float alpha = enter ? 0.0f : 1.0f;
        Animation a = new AlphaAnimation(alpha, alpha);
        if (alpha > 0.0f) {
            a.setZAdjustment(1);
        }
        a.setDuration(800L);
        a.setFillAfter(true);
        return a;
    }

    public VivoAppTransitionImpl(AppTransition appTransition) {
        this.mAppTransition = appTransition;
    }

    public Interpolator createBezierInterpolator(PointF... points) {
        Path bezierPath = VivoBezierUtil.buildPath(points[0], points[1]);
        Interpolator bezierVivoInterpolator = new PathInterpolator(bezierPath);
        return bezierVivoInterpolator;
    }

    public void overridePendingAppTransitionThumbFromLauncher(HardwareBuffer srcThumb, int startX, int startY, boolean scaleUp, boolean animateExit, IRemoteCallback animateCallback) {
        if (WindowManagerDebugConfig.DEBUG_ANIM) {
            VSlog.i("xindonghua", "overridePendingAppTransitionThumbFromLauncher  : srcThumb = " + srcThumb + ", bmpWidth = " + (srcThumb != null ? Integer.valueOf(srcThumb.getWidth()) : "null") + ", bmpHeight = " + (srcThumb != null ? Integer.valueOf(srcThumb.getHeight()) : "null") + ", startX = " + startX + ", startY = " + startY + ", scaleUp = " + scaleUp + ", animateExit = " + animateExit + ", animateCallback = " + animateCallback + ", isTransitionSet() = " + this.mAppTransition.isTransitionSet());
        }
        if (WindowManagerService.sEnableShellTransitions) {
            TransitionController transitionController = this.mAppTransition.mDisplayContent.mTransitionController;
            Transition collectingTransition = transitionController.getCollectingTransition();
            if (collectingTransition != null) {
                transitionController.setOverrideAnimation(TransitionInfo.AnimationOptions.makeVivoThumbnailAnimOptions(srcThumb, startX, startY, scaleUp, animateExit, animateCallback), (IRemoteCallback) null, (IRemoteCallback) null);
            } else {
                VSlog.d("xindonghua", "ERROR : NULL collectingTransition");
            }
        }
        if (this.mAppTransition.isTransitionSet()) {
            this.mAppTransition.mNextAppTransitionType = scaleUp ? 1009 : 1010;
            this.mAppTransition.mNextAppTransitionScaleUp = scaleUp;
            this.mAnimateExit = animateExit;
            int srcWidth = srcThumb != null ? srcThumb.getWidth() : 0;
            int srcHeight = srcThumb != null ? srcThumb.getHeight() : 0;
            this.mAppTransition.putDefaultNextAppTransitionCoordinates(startX, startY, srcWidth, srcHeight, srcThumb);
            this.mAppTransition.postAnimationCallback();
            this.mAnimateTransitionCallback = animateCallback;
        }
    }

    public Animation createThumbnailEnterExitAnimationVivoLocked(int nextAppTransitionType, int thumbTransitState, Rect containingFrame, int transit, WindowContainer container) {
        boolean z;
        Animation a;
        Animation scale;
        if (nextAppTransitionType != 1009 && nextAppTransitionType != 1010) {
            return null;
        }
        this.mAppTransition.mNextAppTransitionScaleUp = nextAppTransitionType == 1009;
        int appWidth = containingFrame.width();
        int appHeight = containingFrame.height();
        HardwareBuffer thumbnailHeader = this.mAppTransition.getAppTransitionThumbnailHeader(container);
        this.mAppTransition.getDefaultNextAppTransitionStartRect(this.mTmpRect);
        int thumbWidthI = thumbnailHeader != null ? thumbnailHeader.getWidth() : 0;
        float thumbWidth = thumbWidthI > 0 ? thumbWidthI : 1.0f;
        int thumbHeightI = thumbnailHeader != null ? thumbnailHeader.getHeight() : 0;
        float thumbHeight = thumbHeightI > 0 ? thumbHeightI : 1.0f;
        switch (thumbTransitState) {
            case 0:
                float scaleW = thumbWidth / appWidth;
                float scaleH = thumbHeight / appHeight;
                Animation scale2 = new ScaleAnimation(scaleW, 1.0f, scaleH, 1.0f, TransitionAnimation.computePivot(this.mTmpRect.left, scaleW), TransitionAnimation.computePivot(this.mTmpRect.top, scaleH));
                scale2.setInterpolator(this.mSecThumbnailBezierVivoInterpolator);
                scale2.setDuration(250L);
                Animation alpha = new AlphaAnimation(0.0f, 1.0f);
                alpha.setDuration(50L);
                AnimationSet set = new AnimationSet(false);
                z = true;
                set.setZAdjustment(1);
                set.addAnimation(scale2);
                set.addAnimation(alpha);
                a = set;
                break;
            case 1:
                if (!this.mAnimateExit) {
                    a = new AlphaAnimation(1.0f, 1.0f);
                    a.setDuration(250L);
                    z = true;
                    break;
                } else if (transit == 14) {
                    a = new AlphaAnimation(1.0f, 0.0f);
                    z = true;
                    break;
                } else {
                    a = new ScaleAnimation(1.0f, TRANSITION_LAUNCHER_SCALE, 1.0f, TRANSITION_LAUNCHER_SCALE, appWidth / 2, appHeight / 2);
                    a.setInterpolator(this.mThumbnailBezierVivoInterpolator);
                    a.setDuration(250L);
                    z = true;
                    break;
                }
            case 2:
                if (!this.mAnimateExit) {
                    a = new AlphaAnimation(1.0f, 1.0f);
                    a.setDuration(250L);
                    z = true;
                    break;
                } else {
                    a = new ScaleAnimation(TRANSITION_LAUNCHER_SCALE, 1.0f, TRANSITION_LAUNCHER_SCALE, 1.0f, appWidth / 2, appHeight / 2);
                    a.setInterpolator(this.mThumbnailBezierVivoInterpolator);
                    a.setDuration(250L);
                    z = true;
                    break;
                }
            case 3:
                if (!ENABLE_EXIT) {
                    this.mTmpRect.left = (int) ((appWidth * 0.5f) / 2.0f);
                    this.mTmpRect.top = (int) ((appHeight * 0.5f) / 2.0f);
                    scale = new ScaleAnimation(1.0f, 0.5f, 1.0f, 0.5f, TransitionAnimation.computePivot(this.mTmpRect.left, 0.5f), TransitionAnimation.computePivot(this.mTmpRect.top, 0.5f));
                } else {
                    float scaleW2 = (this.widthScale * thumbWidth) / appWidth;
                    float scaleH2 = (this.heightScale * thumbHeight) / appHeight;
                    float widthOffset = ((1.0f - this.widthScale) * thumbWidth) / 2.0f;
                    float heightOffset = ((1.0f - this.heightScale) * thumbHeight) / 2.0f;
                    float pivotX = TransitionAnimation.computePivot(this.mTmpRect.left + ((int) widthOffset), scaleW2);
                    float pivotY = TransitionAnimation.computePivot(this.mTmpRect.top + ((int) heightOffset), scaleH2);
                    scale = new ScaleAnimation(1.0f, scaleW2, 1.0f, scaleH2, pivotX, pivotY);
                }
                scale.setInterpolator(this.mThumbnailBezierVivoInterpolator);
                scale.setDuration(250L);
                Animation alpha2 = new AlphaAnimation(1.0f, 0.0f);
                if (!ENABLE_EXIT) {
                    alpha2.setDuration(180L);
                    alpha2.setStartOffset(0L);
                    alpha2.setAnimationListener(this.mLlistener);
                } else {
                    alpha2.setDuration(230L);
                    alpha2.setAnimationListener(this.mLlistener);
                }
                AnimationSet set2 = new AnimationSet(false);
                set2.addAnimation(scale);
                set2.addAnimation(alpha2);
                set2.setZAdjustment(1);
                a = set2;
                z = true;
                break;
            default:
                throw new RuntimeException("Invalid thumbnail transition state");
        }
        a.setFillAfter(z);
        a.initialize(appWidth, appHeight, appWidth, appHeight);
        if (WindowManagerDebugConfig.DEBUG_ANIM) {
            String animName = this.mAppTransition.mNextAppTransitionScaleUp ? "ANIM_THUMBNAIL_SCALE_UP_VIVO" : "ANIM_THUMBNAIL_SCALE_DOWN_VIVO";
            VSlog.v(TAG, "applyAnimation: anim=" + a + " nextAppTransition=" + animName + " transit=" + AppTransition.appTransitionToString(transit) + " thumbTransitState=" + thumbTransitState + " Callers=" + Debug.getCallers(3));
        }
        return a;
    }

    Animation createThumbnailScaleAnimationVivoLocked(int appWidth, int appHeight, int transit, HardwareBuffer thumbnailHeader) {
        Animation alpha;
        this.mAppTransition.getDefaultNextAppTransitionStartRect(this.mTmpRect);
        int thumbWidthI = thumbnailHeader != null ? thumbnailHeader.getWidth() : 0;
        float thumbWidth = thumbWidthI > 0 ? thumbWidthI : 1.0f;
        int thumbHeightI = thumbnailHeader != null ? thumbnailHeader.getHeight() : 0;
        float thumbHeight = thumbHeightI > 0 ? thumbHeightI : 1.0f;
        float scaleW = appWidth / thumbWidth;
        float scaleH = appHeight / thumbHeight;
        if (this.mAppTransition.mNextAppTransitionScaleUp) {
            Animation scale = new ScaleAnimation(1.0f, scaleW, 1.0f, scaleH, TransitionAnimation.computePivot(this.mTmpRect.left, 1.0f / scaleW), TransitionAnimation.computePivot(this.mTmpRect.top, 1.0f / scaleH));
            scale.setInterpolator(this.mThumbnailBezierVivoInterpolator);
            scale.setDuration(250L);
            Animation alpha2 = new AlphaAnimation(1.0f, 0.0f);
            alpha2.setDuration(50L);
            alpha2.setStartOffset(29L);
            AnimationSet set = new AnimationSet(false);
            set.addAnimation(scale);
            set.addAnimation(alpha2);
            alpha = set;
        } else {
            Animation scale2 = new ScaleAnimation(scaleW, 1.0f, scaleH, 1.0f, TransitionAnimation.computePivot(this.mTmpRect.left, 1.0f / scaleW), TransitionAnimation.computePivot(this.mTmpRect.top, 1.0f / scaleH));
            scale2.setInterpolator(this.mThumbnailBezierVivoInterpolator);
            scale2.setDuration(250L);
            Animation alpha3 = new AlphaAnimation(0.0f, 1.0f);
            alpha3.setDuration(45L);
            AnimationSet set2 = new AnimationSet(false);
            set2.addAnimation(scale2);
            set2.addAnimation(alpha3);
            alpha = set2;
        }
        alpha.setFillAfter(true);
        alpha.initialize(appWidth, appHeight, appWidth, appHeight);
        return alpha;
    }

    Animation createThumbnailScrimScaleAnimationVivoLocked(int appWidth, int appHeight, int transit, HardwareBuffer thumbnailHeader) {
        Animation alpha;
        this.mAppTransition.getDefaultNextAppTransitionStartRect(this.mTmpRect);
        int thumbWidthI = thumbnailHeader != null ? thumbnailHeader.getWidth() : 0;
        float thumbWidth = thumbWidthI > 0 ? thumbWidthI : 1.0f;
        int thumbHeightI = thumbnailHeader != null ? thumbnailHeader.getHeight() : 0;
        float thumbHeight = thumbHeightI > 0 ? thumbHeightI : 1.0f;
        float scaleW = appWidth / thumbWidth;
        float scaleH = appHeight / thumbHeight;
        if (this.mAppTransition.mNextAppTransitionScaleUp) {
            Animation scale = new ScaleAnimation(1.0f, scaleW, 1.0f, scaleH, TransitionAnimation.computePivot(this.mTmpRect.left, 1.0f / scaleW), TransitionAnimation.computePivot(this.mTmpRect.top, 1.0f / scaleH));
            scale.setInterpolator(this.mThumbnailBezierVivoInterpolator);
            scale.setDuration(250L);
            Animation alpha2 = new AlphaAnimation(0.0f, 1.0f);
            alpha2.setDuration(50L);
            AnimationSet set = new AnimationSet(false);
            set.addAnimation(scale);
            set.addAnimation(alpha2);
            alpha = set;
        } else {
            Animation scale2 = new ScaleAnimation(scaleW, 1.0f, scaleH, 1.0f, TransitionAnimation.computePivot(this.mTmpRect.left, 1.0f / scaleW), TransitionAnimation.computePivot(this.mTmpRect.top, 1.0f / scaleH));
            scale2.setInterpolator(this.mThumbnailBezierVivoInterpolator);
            scale2.setDuration(250L);
            Animation alpha3 = new AlphaAnimation(1.0f, 0.0f);
            if (thumbnailHeader != null || !ENABLE_EXIT) {
                alpha3.setDuration(180L);
                alpha3.setStartOffset(0L);
            } else {
                alpha3.setDuration(230L);
                alpha3.setStartOffset(120L);
            }
            AnimationSet set2 = new AnimationSet(false);
            set2.addAnimation(scale2);
            set2.addAnimation(alpha3);
            alpha = set2;
        }
        alpha.setFillAfter(true);
        alpha.initialize(appWidth, appHeight, appWidth, appHeight);
        return alpha;
    }

    boolean isNextThumbnailTransitionScaleUpVivo() {
        return this.mAppTransition.mNextAppTransitionType == 1009 || this.mAppTransition.mNextAppTransitionType == 1010;
    }
}
